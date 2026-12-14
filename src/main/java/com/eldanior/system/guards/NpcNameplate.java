package com.eldanior.system.guards;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.quest.chapitres.ChapterQuests;
import com.eldanior.system.social.plaque.PlaqueNom;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plaque de nom 3D des PNJ de poste (demande du 2026-12-08, « un nameplate un peu comme les joueurs ») : la meme entite decor
 * que les joueurs (social/plaque/PlaqueNom), avec, de haut en bas :
 *   - les icones de ses services (0 a 3, sans medaillon : scripts/social/gen_icones_pnj.py) ;
 *   - son nom (« Kaito Luo »), en blanc ;
 *   - son metier (« &lt;Maitre forgeron> »), couleur Metier.
 * Icones : bourse d'or des qu'il a une boutique, « ! » s'il donne des quetes (demandes de l'utilisateur) ; propositions : coffre
 * du banquier et parchemin scelle de l'intendant / du bailli (a la place de la bourse), enclume (atelier, forgeron legendaire),
 * banniere (maitre de guilde), epees croisees (duel), livre (Guide), bulle (rien d'autre que des repliques).
 * Hors plaque : aventuriers (leur plaque de test, AdventurerNameplate), criminels (deguises), joueurs fictifs (pseudo seul).
 *
 * « ! » propre a chaque joueur (2026-12-08, demande de l'utilisateur : « quete faite et plus rien a proposer : enlever l'icone ;
 * la remettre si une quete est disponible ») : un donneur de quetes a DEUX plaques, avec et sans « ! » ; chaque joueur ne recoit
 * que la sienne (PlaqueNom.visibleTo). « ! » = au moins une quete a prendre (AVAILABLE) ou a rendre (READY) chez ce PNJ ;
 * une quete en cours seulement ne le montre pas. Recalcule a chaque passage lent de GuardManager pour les joueurs a QUEST_RANGE.
 */
final class NpcNameplate {

    /** false : retour au nom du jeu « Prenom - Metier » pour tous les PNJ de poste. */
    static final boolean ENABLED = true;

    private NpcNameplate() {}

    static boolean applies(GuardManager.Post p) {
        return ENABLED && PlaqueNom.enabled() && p.type != GuardType.AVENTURIER && p.type != GuardType.CRIMINEL
                && p.owner == null && !FakePlayers.isFakePost(p);
    }

    /** Joueurs pour qui l'on calcule le « ! » d'un PNJ (blocs). */
    private static final double QUEST_RANGE = 64;
    private static final String QUEST = "Pnj_Quete";
    /** Joueur -> postes ou il a une quete a prendre ou a rendre. */
    private static final Map<UUID, Set<String>> QUEST_FOR = new ConcurrentHashMap<>();

    /** Plaque « avec ! » d'un PNJ : proprietaire tire de son UUID (jamais celui d'une vraie entite). */
    private static UUID questOwner(UUID npc) {
        return new UUID(npc.getMostSignificantBits() ^ 0x5155455354L, ~npc.getLeastSignificantBits());
    }

    static boolean hasQuestFor(UUID player, String postId) {
        Set<String> s = player != null ? QUEST_FOR.get(player) : null;
        return s != null && s.contains(postId);
    }

    /** Pose, met a jour ou retire la plaque du PNJ de ce poste (fil du monde, hors d'un tick de systeme). */
    static void show(GuardManager.Post p, Ref<EntityStore> ref, Store<EntityStore> store) {
        if (p.guard == null) return;
        UUID alt = questOwner(p.guard);
        if (!applies(p)) {
            PlaqueNom.show(ref, p.guard, null, store);
            PlaqueNom.show(ref, alt, null, store);
            return;
        }
        PlaqueNom.Spec base = spec(p, false);
        String giver = NpcServices.chapterGiver(p);
        if (giver == null) {                                                    // pas de quetes : une plaque, vue de tous
            PlaqueNom.show(ref, alt, null, store);
            PlaqueNom.visibleTo(p.guard, null);
            PlaqueNom.show(ref, p.guard, base, store);
            return;
        }
        refreshQuests(p, giver, ref, store);
        String id = p.id;
        PlaqueNom.show(ref, p.guard, base, store);
        PlaqueNom.show(ref, alt, spec(p, true), store);
        PlaqueNom.visibleTo(p.guard, v -> !hasQuestFor(v, id));
        PlaqueNom.visibleTo(alt, v -> hasQuestFor(v, id));
    }

    /** Pour chaque joueur proche : ce PNJ a-t-il une quete a lui donner ou a reprendre ? */
    private static void refreshQuests(GuardManager.Post p, String giver, Ref<EntityStore> npc, Store<EntityStore> store) {
        TransformComponent t = store.getComponent(npc, TransformComponent.getComponentType());
        World world = store.getExternalData().getWorld();
        if (t == null || world == null) return;
        Vector3d at = t.getPosition();
        List<ChapterQuests.Act> acts = ChapterQuests.actsOf(giver, p.id);
        for (PlayerRef pr : world.getPlayerRefs()) {
            Ref<EntityStore> r = pr.getReference();
            if (r == null || !r.isValid() || r.getStore() != store) continue;
            TransformComponent pt = store.getComponent(r, TransformComponent.getComponentType());
            if (pt == null || pt.getPosition().distanceSquared(at) > QUEST_RANGE * QUEST_RANGE) continue;
            UUID me = pr.getUuid();
            boolean has = false;
            try {
                PlayerLevelData data = store.getComponent(r, EldaniorSystem.get().getPlayerLevelDataType());
                Player player = store.getComponent(r, Player.getComponentType());
                for (ChapterQuests.Act a : acts) {
                    ChapterQuests.State st = ChapterQuests.state(me, a, data, player);
                    if (st == ChapterQuests.State.AVAILABLE || st == ChapterQuests.State.READY) { has = true; break; }
                }
            } catch (Exception e) {
                com.eldanior.system.config.EldaniorLogger.error("[Plaque] quetes de " + p.id, e);
            }
            if (has) QUEST_FOR.computeIfAbsent(me, k -> ConcurrentHashMap.newKeySet()).add(p.id);
            else {
                Set<String> s = QUEST_FOR.get(me);
                if (s != null) s.remove(p.id);
            }
        }
    }

    static PlaqueNom.Spec spec(GuardManager.Post p) { return spec(p, false); }

    /** withQuest : la variante « ! » (le « ! » en premier) ; sinon les icones de service seules. */
    static PlaqueNom.Spec spec(GuardManager.Post p, boolean withQuest) {
        String name, metier;
        switch (p.type) {
            case MARCHAND -> {                                                   // « <Armurier · Grand Marchand> »
                name = GuardManager.personName(p);
                metier = LuoMerchants.shopOf(p).trade + " · " + LuoMerchants.rankOf(p).label;
            }
            case AMBULANT -> {
                name = GuardManager.personName(p);
                metier = "Marchand ambulant";
            }
            case LEGENDAIRE -> {
                LegendarySmiths.Smith s = LegendarySmiths.of(p);
                name = s == LegendarySmiths.Smith.HUMAIN ? s.name : s.name + " " + s.epithet;
                metier = "Forgeron légendaire" + NpcStatut.suffix(p);
            }
            default -> {
                name = GuardManager.personName(p);
                metier = GuardManager.roleLabel(p);
            }
        }
        List<String> icons = icons(p);
        if (withQuest) icons.add(0, QUEST);
        if (icons.size() > 3) icons = new ArrayList<>(icons.subList(0, 3));
        return new PlaqueNom.Spec(PlaqueNom.nameLine(name, null), PlaqueNom.metierLine(metier), icons);
    }

    /** Icones de service, de gauche a droite : commerce (ou banque, registre), atelier, guilde, duel, guide ; le « ! » a part. */
    static List<String> icons(GuardManager.Post p) {
        List<NpcServices.Service> sv = NpcServices.services(p);
        List<String> out = new ArrayList<>();
        NpcTrades.Metier m = p.type == GuardType.COMMERCANT ? NpcTrades.metier(p) : null;
        if (m == NpcTrades.Metier.BANQUIER) out.add("Pnj_Banque");
        else if (m == NpcTrades.Metier.INTENDANT || m == NpcTrades.Metier.BAILLI) out.add("Pnj_Sceau");
        else if (sv.contains(NpcServices.Service.COMMERCER)) out.add("Pnj_Bourse");
        if (sv.contains(NpcServices.Service.ATELIER)) out.add("Pnj_Atelier");
        if (sv.contains(NpcServices.Service.GUILDE)) out.add("Pnj_Guilde");
        if (sv.contains(NpcServices.Service.DUEL)) out.add("Pnj_Duel");
        if (sv.contains(NpcServices.Service.TUTORIEL)) out.add("Pnj_Guide");
        if (out.isEmpty() && sv.contains(NpcServices.Service.DISCUTER)) out.add("Pnj_Discuter");
        return out;
    }
}
