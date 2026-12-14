package com.eldanior.system.social;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Amis (2026-12-01, demande de l'utilisateur : « si un joueur est notre ami, ajouter dans l'interface une partie ami »).
 *
 * Une amitie est reciproque : demande (menu d'interaction d'un joueur, PlayerMenuPage) puis Accepter / Refuser (cloche du menu
 * systeme, ou onglet Amis). Les demandes vivent en memoire (perdues au redemarrage, expirent apres REQUEST_MS) ; les amities,
 * les pseudos et la derniere connexion sont gardes dans eldanior/amis.txt :
 *   N;uuid;pseudo   F;uuidA;uuidB   S;uuid;millis
 * Un joueur fictif (/es fictif) accepte tout de suite : il sert a essayer l'onglet Amis sans second compte.
 */
public final class Amis {

    private Amis() {}

    public static final int MAX = 60;
    static final long REQUEST_MS = 10 * 60_000L;
    private static final long SEEN_SAVE_MS = 60_000L;

    private static final Map<UUID, Set<UUID>> FRIENDS = new ConcurrentHashMap<>();
    private static final Map<UUID, String> NAMES = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SEEN = new ConcurrentHashMap<>();
    /** destinataire -> (auteur -> heure de la demande), dans l'ordre d'arrivee. */
    private static final Map<UUID, Map<UUID, Long>> REQUESTS = new ConcurrentHashMap<>();
    private static Path file;
    private static volatile long lastSave;

    public static synchronized void init(Path dataDir) {
        file = dataDir.resolve("amis.txt");
        try {
            if (!Files.exists(file)) return;
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] f = line.split(";", 3);
                if (f.length < 3) continue;
                try {
                    switch (f[0]) {
                        case "N" -> NAMES.put(UUID.fromString(f[1]), f[2]);
                        case "F" -> link(UUID.fromString(f[1]), UUID.fromString(f[2]));
                        case "S" -> SEEN.put(UUID.fromString(f[1]), Long.parseLong(f[2]));
                        default -> { }
                    }
                } catch (Exception ignored) { }
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Amis] lecture de " + file, e);
        }
    }

    private static synchronized void save() {
        if (file == null) return;
        lastSave = System.currentTimeMillis();
        try {
            StringBuilder sb = new StringBuilder();
            Set<UUID> used = new HashSet<>();
            for (Map.Entry<UUID, Set<UUID>> e : FRIENDS.entrySet())
                for (UUID o : e.getValue())
                    if (e.getKey().compareTo(o) < 0) { sb.append("F;").append(e.getKey()).append(';').append(o).append('\n'); used.add(e.getKey()); used.add(o); }
            for (UUID u : used) {
                String n = NAMES.get(u);
                if (n != null) sb.append("N;").append(u).append(';').append(n.replace('\n', ' ')).append('\n');
                Long s = SEEN.get(u);
                if (s != null) sb.append("S;").append(u).append(';').append(s).append('\n');
            }
            Files.createDirectories(file.getParent());
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            EldaniorLogger.error("[Amis] ecriture de " + file, e);
        }
    }

    private static void link(UUID a, UUID b) {
        FRIENDS.computeIfAbsent(a, k -> ConcurrentHashMap.newKeySet()).add(b);
        FRIENDS.computeIfAbsent(b, k -> ConcurrentHashMap.newKeySet()).add(a);
    }

    private static void unlink(UUID a, UUID b) {
        Set<UUID> s = FRIENDS.get(a);
        if (s != null) s.remove(b);
        s = FRIENDS.get(b);
        if (s != null) s.remove(a);
    }

    /** Pseudo et presence d'un joueur connecte (InteractionJoueurSystem, toutes les secondes). */
    public static void touch(UUID u, String name) {
        if (u == null) return;
        long now = System.currentTimeMillis();
        SEEN.put(u, now);
        boolean renamed = name != null && !name.equals(NAMES.put(u, name));
        Set<UUID> f = FRIENDS.get(u);
        if (f != null && !f.isEmpty() && (renamed || now - lastSave > SEEN_SAVE_MS)) save();
    }

    public static boolean areFriends(UUID a, UUID b) {
        Set<UUID> s = a != null ? FRIENDS.get(a) : null;
        return s != null && b != null && s.contains(b);
    }

    public static List<UUID> friendsOf(UUID me) {
        Set<UUID> s = me != null ? FRIENDS.get(me) : null;
        return s != null ? new ArrayList<>(s) : new ArrayList<>();
    }

    /** Pseudo connu (joueur connecte, joueur fictif, ou dernier pseudo vu). */
    public static String name(UUID u) {
        if (u == null) return "?";
        PlayerRef pr = Universe.get().getPlayer(u);
        if (pr != null) return pr.getUsername();
        String fake = com.eldanior.system.guards.FakePlayers.pseudoOf(u);
        if (fake != null) return fake;
        String data = com.eldanior.system.fakedata.FakeData.name(u);              // /es fakedata (essai de l'interface)
        if (data != null) return data;
        return NAMES.getOrDefault(u, "Joueur inconnu");
    }

    public static boolean online(UUID u) {
        PlayerRef pr = u != null ? Universe.get().getPlayer(u) : null;
        if (pr != null && pr.getReference() != null) return true;
        return com.eldanior.system.guards.FakePlayers.isFake(u) || com.eldanior.system.fakedata.FakeData.isOnline(u);
    }

    public static long lastSeen(UUID u) {
        if (com.eldanior.system.fakedata.FakeData.isFake(u)) return com.eldanior.system.fakedata.FakeData.lastSeen(u);
        return SEEN.getOrDefault(u, 0L);
    }

    /** Ami fictif de /es fakedata (essai de l'interface, 2026-12-02) : amitie faite tout de suite. */
    public static void addFake(UUID me, String myName, UUID fake, String fakeName, long seen) {
        if (me == null || fake == null) return;
        link(me, fake);
        if (myName != null) NAMES.put(me, myName);
        NAMES.put(fake, fakeName);
        if (seen > 0) SEEN.put(fake, seen);
        save();
    }

    // ===== demandes =====

    /** Demandes recues encore valables, de la plus ancienne a la plus recente. */
    public static List<UUID> requestsTo(UUID me) {
        Map<UUID, Long> m = me != null ? REQUESTS.get(me) : null;
        if (m == null) return new ArrayList<>();
        long now = System.currentTimeMillis();
        m.entrySet().removeIf(e -> now - e.getValue() > REQUEST_MS);
        List<Map.Entry<UUID, Long>> list = new ArrayList<>(m.entrySet());
        list.sort(Map.Entry.comparingByValue());
        List<UUID> out = new ArrayList<>();
        for (Map.Entry<UUID, Long> e : list) out.add(e.getKey());
        return out;
    }

    public static boolean hasRequest(UUID to, UUID from) {
        return requestsTo(to).contains(from);
    }

    /** Demande d'amitie de from a to (to accepte depuis la cloche). Si to avait deja demande from, l'amitie est faite. */
    public static Outcome request(UUID from, String fromName, UUID to) {
        if (from == null || to == null || from.equals(to)) return Outcome.no("Vous ne pouvez pas vous ajouter vous-même.");
        if (areFriends(from, to)) return Outcome.no(name(to) + " est déjà votre ami.");
        if (friendsOf(from).size() >= MAX) return Outcome.no("Votre liste d'amis est pleine (" + MAX + ").");
        if (fromName != null) NAMES.put(from, fromName);
        if (hasRequest(from, to)) return accept(from, to);                        // il vous avait deja demande : amis
        if (com.eldanior.system.guards.FakePlayers.isFake(to)) {                  // joueur fictif : il accepte aussitot
            link(from, to);
            NAMES.put(to, name(to));
            save();
            return Outcome.yes("(Essai) " + name(to) + " accepte : vous êtes amis.");
        }
        if (hasRequest(to, from)) return Outcome.no("Demande déjà envoyée à " + name(to) + ".");
        REQUESTS.computeIfAbsent(to, k -> new ConcurrentHashMap<>()).put(from, System.currentTimeMillis());
        return Outcome.yes("Demande d'ami envoyée à " + name(to) + ".");
    }

    public static Outcome accept(UUID me, UUID from) {
        Map<UUID, Long> m = REQUESTS.get(me);
        if (m == null || m.remove(from) == null) return Outcome.no("Cette demande n'existe plus.");
        if (friendsOf(me).size() >= MAX) return Outcome.no("Votre liste d'amis est pleine (" + MAX + ").");
        link(me, from);
        NAMES.put(from, name(from));
        NAMES.put(me, name(me));
        save();
        return Outcome.yes("Vous êtes maintenant ami avec " + name(from) + ".");
    }

    public static Outcome decline(UUID me, UUID from) {
        Map<UUID, Long> m = REQUESTS.get(me);
        if (m != null) m.remove(from);
        return Outcome.yes("Demande de " + name(from) + " refusée.");
    }

    public static Outcome remove(UUID me, UUID other) {
        if (!areFriends(me, other)) return Outcome.no(name(other) + " n'est pas dans vos amis.");
        unlink(me, other);
        save();
        return Outcome.yes(name(other) + " a été retiré de vos amis.");
    }
}
