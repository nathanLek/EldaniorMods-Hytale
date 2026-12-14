package com.eldanior.system.guards;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.Frozen;
import com.hypixel.hytale.server.core.modules.entity.component.Invulnerable;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Joueurs fictifs (2026-11-30, demande de l'utilisateur : « cree-moi un joueur PNJ fictif ») : un aventurier (GuardType.AVENTURIER,
 * skin de joueur aleatoire) qui porte un pseudo de joueur. Sert a essayer le groupe, les notifications (il peut inviter), le menu
 * d'interaction (touche F) et l'onglet Amis sans second compte.
 *
 * 2026-12-01 (« quand je le cree il doit etre fixe, sans bouger ») : il n'est plus recrute et ne suit plus personne. Il reste a son
 * poste, fige (composant Frozen du moteur, comme un boss de donjon derriere sa porte) et invulnerable, porte son pseudo au-dessus
 * de la tete et ouvre le menu d'interaction des joueurs a la touche F (social/InteractionJoueurSystem ; son interaction de PNJ,
 * le recrutement, lui est retiree). Il rejoint quand meme le groupe de son createur (HUD du groupe).
 *
 * Registre : fichier eldanior/joueurs_fictifs.txt, une ligne par poste : « idDuPoste=Pseudo|uuidDuCreateur » (ancien format sans
 * createur accepte). Commandes : FictifCommand (/es fictif creer|inviter|retirer, admin).
 */
public final class FakePlayers {

    private FakePlayers() {}

    static final String[] PSEUDOS = {"Kaelor", "Lyssandre", "Brakk_77", "Yumeko", "Thorvald", "Selenya", "Draven_x",
            "Mirelle", "Aldric_42", "Nyxara", "Gorvin", "Sakura_V"};

    private record Entry(String pseudo, UUID creator) {}

    private static final Map<String, Entry> BY_POST = new ConcurrentHashMap<>();
    private static Path file;

    public static synchronized void init(Path dataDir) {
        file = dataDir.resolve("joueurs_fictifs.txt");
        try {
            if (Files.exists(file))
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    int i = line.indexOf('=');
                    if (i <= 0) continue;
                    String value = line.substring(i + 1).trim();
                    int bar = value.lastIndexOf('|');
                    UUID creator = null;
                    if (bar > 0) {
                        try { creator = UUID.fromString(value.substring(bar + 1).trim()); } catch (Exception ignored) { }
                        value = value.substring(0, bar).trim();
                    }
                    BY_POST.put(line.substring(0, i).trim(), new Entry(value, creator));
                }
        } catch (Exception e) {
            EldaniorLogger.error("[Fictifs] lecture de " + file, e);
        }
    }

    private static synchronized void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, BY_POST.entrySet().stream()
                    .map(e -> e.getKey() + "=" + e.getValue().pseudo() + (e.getValue().creator() != null ? "|" + e.getValue().creator() : ""))
                    .collect(Collectors.joining("\n")), StandardCharsets.UTF_8);
        } catch (Exception e) {
            EldaniorLogger.error("[Fictifs] ecriture de " + file, e);
        }
    }

    static void register(GuardManager.Post p, String pseudo, UUID creator) { BY_POST.put(p.getId(), new Entry(pseudo, creator)); save(); }

    static void forget(String postId) { if (BY_POST.remove(postId) != null) save(); }

    /** Pseudo de ce poste, null si ce n'est pas un joueur fictif (GuardManager.nameplate). */
    static String pseudo(GuardManager.Post p) {
        Entry e = p != null ? BY_POST.get(p.getId()) : null;
        return e != null ? e.pseudo() : null;
    }

    static boolean isFakePost(GuardManager.Post p) { return pseudo(p) != null; }

    /** Createur du joueur fictif (ancien registre : le joueur qui l'avait recrute). */
    static UUID creator(GuardManager.Post p) {
        Entry e = p != null ? BY_POST.get(p.getId()) : null;
        return e != null && e.creator() != null ? e.creator() : p != null ? p.owner : null;
    }

    private static GuardManager.Post postOf(UUID npc) {
        if (npc == null) return null;
        for (GuardManager.Post p : GuardManager.getPosts()) if (npc.equals(p.guard)) return p;
        return null;
    }

    /** Pseudo du joueur fictif dont le PNJ porte cet UUID, null sinon (noms des notifications). */
    public static String pseudoOf(UUID npc) { return pseudo(postOf(npc)); }

    public static boolean isFake(UUID npc) { return pseudoOf(npc) != null; }

    /** Niveau du joueur fictif (menu d'interaction). */
    public static int level(UUID npc) {
        GuardManager.Post p = postOf(npc);
        return p != null ? p.level : 0;
    }

    /** Type d'aventurier (« Guerrier »...) du joueur fictif. */
    public static String typeLabel(UUID npc) {
        GuardManager.Post p = postOf(npc);
        return p != null ? AdventurerType.of(p.getSkinSeed()).getLabel() : "";
    }

    /** Pseudo libre (pas deja pris par un autre joueur fictif). */
    static String freePseudo(long seed) {
        for (int k = 0; k < PSEUDOS.length; k++) {
            String s = PSEUDOS[(int) Math.floorMod(seed + k, (long) PSEUDOS.length)];
            if (BY_POST.values().stream().noneMatch(e -> e.pseudo().equals(s))) return s;
        }
        return "Joueur_" + Math.floorMod(seed, 1000L);
    }

    /**
     * Chaque seconde (GuardManager.watchPosts), a la place des deplacements : plus de contrat (un ancien joueur fictif recrute
     * retourne a son poste), fige et invulnerable, sans interaction de PNJ (F = menu des joueurs), membre du groupe de son createur.
     */
    static void hold(GuardManager.Post p, Ref<EntityStore> ref, Store<EntityStore> store) {
        if (p.owner != null) {
            p.owner = null;
            p.contractEnd = 0;
            GuardManager.saveLater();
        }
        if (store.getComponent(ref, Frozen.getComponentType()) == null) store.putComponent(ref, Frozen.getComponentType(), Frozen.get());
        if (store.getComponent(ref, Invulnerable.getComponentType()) == null)
            store.putComponent(ref, Invulnerable.getComponentType(), Invulnerable.INSTANCE);
        var ia = store.getComponent(ref, com.hypixel.hytale.server.core.modules.interaction.Interactions.getComponentType());
        if (ia != null && ia.getInteractionId(com.hypixel.hytale.protocol.InteractionType.Use) != null) {   // pas de recrutement
            var m = new java.util.EnumMap<com.hypixel.hytale.protocol.InteractionType, String>(com.hypixel.hytale.protocol.InteractionType.class);
            if (ia.getInteractions() != null) m.putAll(ia.getInteractions());
            m.remove(com.hypixel.hytale.protocol.InteractionType.Use);
            store.putComponent(ref, com.hypixel.hytale.server.core.modules.interaction.Interactions.getComponentType(),
                    new com.hypixel.hytale.server.core.modules.interaction.Interactions(m));
        }
        UUID creator = creator(p);
        com.eldanior.system.party.Party party = creator != null ? com.eldanior.system.party.PartyManager.getParty(creator) : null;
        if (p.party != null && p.party != party) { p.party.removeMember(p.guard); p.party = null; }
        if (party != null && p.guard != null && !party.isMember(p.guard) && !party.isFull() && party.addMember(p.guard, pseudo(p)))
            p.party = party;
        else if (party != null && p.guard != null && party.isMember(p.guard)) p.party = party;
    }
}
