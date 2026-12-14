package com.eldanior.system.quest.chapitres;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.guards.GuardManager;
import com.eldanior.system.guards.GuardType;
import com.eldanior.system.guards.NpcTrades;
import com.eldanior.system.quest.PlayerQuest;
import com.eldanior.system.quest.QuestManager;
import com.eldanior.system.quest.chapitres.ChapterQuests.Act;
import com.eldanior.system.quest.chapitres.ChapterQuests.Chain;
import com.eldanior.system.quest.chapitres.ChapterQuests.Kind;
import com.eldanior.system.quest.chapitres.ChapterQuests.Objective;
import com.eldanior.system.territory.ParcelData;
import com.eldanior.system.territory.hub.Hub;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import com.eldanior.system.util.Players;

/**
 * Tutoriel du Hub (2026-12-09, idee de l'utilisateur : « a la premiere connexion le joueur doit parler au Guide ; ensuite le Guide
 * lui donne une quete : visiter le Hub (parler aux PNJ, voir les tableaux de quetes, visiter une mine et une foret, une arene ;
 * dans la mine du minerai, dans la foret du bois) ; une fois tout fini, c'est le PNJ pres du portail qui termine la quete et
 * active le portail »).
 *
 * La quete Tutoriel (ChapterQuests.TUTORIEL) a 7 etapes : 1. parler au Guide (donnee d'office apres le choix de classe,
 * TalkQuests.startTutorial), puis 2 a 7 enchainees d'office des que la precedente est validee, sans revenir au Guide :
 * habitants (TALK HUB : 3 PNJ differents du Hub), tableaux (VISIT TABLEAU : F sur un tableau), mine et foret (VISIT d'un lieu
 * du Hub + minerai de cuivre / buches), arene (VISIT), Gardien du portail (TALK PORTAIL : commercant « Gardien du portail »
 * poste dans le Hub). La derniere etape rendue ouvre le portail du Hub (portalOpen, HubSystem).
 *
 * Jamais bloquant : un lieu que l'admin n'a pas pose (/es hub lieu) compte comme visite ; sans Gardien du portail poste dans le
 * Hub, le portail reste ouvert a tous.
 */
public final class TutorielHub {

    private TutorielHub() {}

    /** Cibles propres au tutoriel : PNJ du Hub (TALK), Gardien du portail (TALK), tableau consulte (VISIT). */
    public static final String HUB = "HUB", PORTAIL = "PORTAIL", TABLEAU = "TABLEAU";

    /** Derniere verification (visites, objets) par joueur : une par seconde au plus. */
    private static final Map<UUID, Long> LAST_CHECK = new ConcurrentHashMap<>();
    private static final long CHECK_MS = 1_000;

    public static void forget(UUID uuid) { if (uuid != null) LAST_CHECK.remove(uuid); }

    // ==================== PNJ ====================

    /** Poste dans le Hub. */
    static boolean inHub(GuardManager.Post p) {
        ParcelData hub = Hub.zone();
        return hub != null && p != null && Hub.inside(hub, p.getWorld(), p.position());
    }

    /** Gardien du portail du Hub : commercant de metier PASSEUR poste dans le Hub. */
    public static boolean isKeeper(GuardManager.Post p) {
        return p != null && p.getType() == GuardType.COMMERCANT && NpcTrades.metier(p) == NpcTrades.Metier.PASSEUR && inHub(p);
    }

    /** Un Gardien du portail est poste dans le Hub (sinon le tutoriel ne peut pas finir : portail ouvert a tous). */
    public static boolean keeperPosted() {
        for (GuardManager.Post p : GuardManager.getPosts()) if (isKeeper(p)) return true;
        return false;
    }

    /** Ce PNJ compte-t-il pour la cible TALK `target` ? (nom de GuardType, HUB ou PORTAIL). */
    static boolean talkMatches(String target, GuardManager.Post p) {
        if (target == null || p == null) return false;
        if (HUB.equalsIgnoreCase(target)) return inHub(p) && p.getType() != GuardType.TUTORIEL && !isKeeper(p);
        if (PORTAIL.equalsIgnoreCase(target)) return isKeeper(p);
        return p.getType().name().equalsIgnoreCase(target);
    }

    /** Pour la fleche de suivi (TrackResolver). */
    public static boolean talkTarget(String target, GuardManager.Post p) { return talkMatches(target, p); }

    public static List<String> greetedIds(PlayerQuest pq) { return greeted(pq); }

    /** PNJ du Hub deja salues pour cette etape (PlayerQuest.extra : identifiants de postes separes par des virgules). */
    static List<String> greeted(PlayerQuest pq) {
        List<String> out = new ArrayList<>();
        String e = pq != null && pq.getExtra() != null ? pq.getExtra() : "";
        for (String id : e.split(",")) if (!id.isBlank()) out.add(id);
        return out;
    }

    /**
     * Avance une etape TALK pour ce PNJ (TalkQuests.complete). HUB : un PNJ ne compte qu'une fois (identifiant sanitise : la
     * sauvegarde retire « : » et « | »). Renvoie true si l'avancement a change.
     */
    static boolean talk(PlayerQuest pq, Objective c, GuardManager.Post p) {
        if (pq.getProgress() >= c.amount()) return false;
        if (HUB.equalsIgnoreCase(c.target())) {
            String id = p.getId().replace(":", "").replace("|", "").replace(",", "");
            List<String> seen = greeted(pq);
            if (seen.contains(id)) return false;
            seen.add(id);
            pq.setExtra(String.join(",", seen));
        }
        pq.addProgress(1);
        return true;
    }

    // ==================== ENCHAINEMENT ====================

    static boolean isTutorial(Act a) { return a != null && ChapterQuests.TUTORIEL.equals(a.chain.id); }

    /**
     * Apres une etape rendue : prend et suit l'etape suivante du tutoriel (sur le thread du monde, hors traitement). Renvoie
     * l'etape donnee, ou null.
     */
    static Act startNext(UUID me, Act done, PlayerRef pr) {
        if (!isTutorial(done) || done.number >= done.chain.acts.size()) return null;
        Act next = done.chain.acts.get(done.number);
        if (ChapterQuests.owned(me, next) != null) return null;
        if (!QuestManager.acceptQuest(me, next.id)) {
            if (pr != null) pr.sendMessage(Message.raw("Le Guide a une suite pour vous (« " + next.name + " »), mais vous avez trop de "
                    + "quêtes en cours : abandonnez-en une, puis reparlez-lui.").color("#f2c45e"));
            return null;
        }
        QuestManager.activateQuest(me, next.id);
        if (pr != null) pr.sendMessage(Message.raw("Tutoriel, étape " + next.number + " / " + next.chain.acts.size() + " : « " + next.name
                + " » — " + next.model.getObjectiveText() + ". Suivez la flèche sous la boussole.").color("#b47be8"));
        return next;
    }

    /**
     * Le joueur parle au Guide (TalkQuests) : s'il a deja rendu une etape mais n'a pas la suivante (fiche d'avant le 2026-12-09,
     * ou quetes pleines a ce moment-la), le Guide la lui donne. Renvoie true si une etape a ete donnee.
     */
    static boolean resume(UUID me, PlayerRef pr) {
        Chain c = ChapterQuests.chain(ChapterQuests.TUTORIEL);
        if (c == null || me == null) return false;
        Act last = null;
        for (Act a : c.acts) {
            PlayerQuest pq = ChapterQuests.owned(me, a);
            if (pq == null) break;
            if (!pq.isCompleted()) return false;                                          // une etape est en cours
            last = a;
        }
        return last != null && startNext(me, last, pr) != null;
    }

    /** Toutes les etapes du tutoriel sont rendues. */
    public static boolean finished(UUID me) {
        Chain c = ChapterQuests.chain(ChapterQuests.TUTORIEL);
        if (c == null || me == null || c.acts.isEmpty()) return false;
        PlayerQuest pq = ChapterQuests.owned(me, c.acts.get(c.acts.size() - 1));
        return pq != null && pq.isCompleted();
    }

    /**
     * Le portail du Hub laisse-t-il passer ce joueur ? Oui s'il est deja sorti (HubDone), s'il a fini le tutoriel, s'il est
     * admin, ou si le tutoriel ne peut pas se finir (pas de Guide ou pas de Gardien du portail dans le Hub).
     */
    public static boolean portalOpen(UUID me, PlayerLevelData d, PlayerRef pr) {
        if (d != null && d.isHubDone()) return true;
        if (pr != null && pr.hasPermission(EldaniorLogger.ADMIN_PERMISSION)) return true;
        if (!TalkQuests.guideExists() || !keeperPosted()) return true;
        return finished(me);
    }

    // ==================== TABLEAUX ====================

    /** F sur un tableau des quetes, de prime ou de guilde (BoardInteractEvent) : valide l'etape « tableaux ». */
    public static void onBoard(Ref<EntityStore> ref, Store<EntityStore> store) {
        World world = store.getExternalData().getWorld();
        if (world == null) return;
        world.execute(() -> {
            try {
                if (!ref.isValid()) return;
                visit(ref, ref.getStore(), TABLEAU);
            } catch (Exception e) {
                EldaniorLogger.error("[Tutoriel] tableau", e);
            }
        });
    }

    // ==================== LIEUX ET OBJETS (HubSystem, 4 fois par seconde) ====================

    /**
     * Joueur dans le Hub, pas encore sorti (HubSystem, pendant le traitement du tick) : une fois par seconde, regarde si son
     * etape en cours (lieu atteint, objets en poche) est remplie ; les ecritures sont differees hors du tick.
     */
    public static void onHubTick(Ref<EntityStore> ref, Store<EntityStore> store, PlayerRef pr, World world, Vector3d pos) {
        UUID me = Players.uuid(pr);
        if (me == null) return;
        long now = System.currentTimeMillis();
        Long last = LAST_CHECK.get(me);
        if (last != null && now - last < CHECK_MS) return;
        LAST_CHECK.put(me, now);
        PlayerQuest pq = current(me);
        if (pq == null) return;
        Act a = ChapterQuests.act(pq.getQuestId());
        Objective c = a != null ? a.counter() : null;
        if (c == null) return;
        boolean reach = false;
        if (c.kind() == Kind.VISIT && pq.getProgress() < c.amount()) {
            Hub.Lieu l = Hub.Lieu.of(c.target());
            if (l == null) return;                                                         // tableau : par BoardInteractEvent
            Hub.Place place = Hub.place(l);
            reach = place == null || place.contains(world.getName(), pos);                 // lieu non pose : compte comme visite
            if (!reach) return;
        } else if (c.kind() != Kind.VISIT || pq.getProgress() < c.amount()) {
            return;                                                                        // TALK : en parlant au PNJ
        }
        final boolean arrived = reach;
        world.execute(() -> {
            try {
                if (!ref.isValid()) return;
                Store<EntityStore> s = ref.getStore();
                if (arrived) visit(ref, s, c.target());
                else check(ref, s);                                                        // lieu deja atteint : objets en poche ?
            } catch (Exception e) {
                EldaniorLogger.error("[Tutoriel] lieu", e);
            }
        });
    }

    /** Etape du tutoriel en cours (prise, pas rendue), ou null. */
    private static PlayerQuest current(UUID me) {
        for (PlayerQuest pq : QuestManager.getPlayerQuests(me)) {
            if (pq.isCompleted()) continue;
            if (isTutorial(ChapterQuests.act(pq.getQuestId()))) return pq;
        }
        return null;
    }

    /** Lieu atteint (ou tableau consulte) : avance l'etape VISIT qui le vise, puis la rend si tout est rempli. */
    private static void visit(Ref<EntityStore> ref, Store<EntityStore> store, String target) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        UUID me = Players.uuid(pr);
        PlayerQuest pq = me != null ? current(me) : null;
        Act a = pq != null ? ChapterQuests.act(pq.getQuestId()) : null;
        Objective c = a != null ? a.counter() : null;
        if (c == null || c.kind() != Kind.VISIT || !c.target().equalsIgnoreCase(target) || pq.getProgress() >= c.amount()) return;
        pq.addProgress(1);
        Hub.Lieu l = Hub.Lieu.of(target);
        if (pr != null) pr.sendMessage(Message.raw(l != null ? "Vous découvrez " + l.label + " du Hub." : "Vous consultez le tableau.").color("#bfe8ff"));
        if (!check(ref, store)) save(ref, store, me);
    }

    /** Rend l'etape en cours si tout est rempli (objets compris, gardes dans le sac). Renvoie true si elle a ete rendue. */
    private static boolean check(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        Player player = store.getComponent(ref, Player.getComponentType());
        var type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        UUID me = Players.uuid(pr);
        if (me == null || player == null || data == null) return false;
        PlayerQuest pq = current(me);
        Act a = pq != null ? ChapterQuests.act(pq.getQuestId()) : null;
        if (a == null || !ChapterQuests.allMet(a, pq, data, player)) return false;
        TalkQuests.finish(ref, store, pr, player, data, a, pq);
        return true;
    }

    private static void save(Ref<EntityStore> ref, Store<EntityStore> store, UUID me) {
        var type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null) return;
        data.setQuestData(QuestManager.serializePlayerQuests(me));
        store.putComponent(ref, type, data);
    }
}
