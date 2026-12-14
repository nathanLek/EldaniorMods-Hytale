package com.eldanior.system.shop;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Éclats : monnaie de la Boutique du menu (2026-12-03, demande « crée la monnaie boutique », captures « Rune Coins »).
 *
 * Les Éclats ne s'obtiennent pas en jeu : on les achète sur la boutique en ligne du serveur, qui les fait créditer par la
 * console (/es eclats donner &lt;joueur&gt; &lt;nombre&gt;). Un joueur hors ligne et inconnu du registre est crédité « en
 * attente » sous son pseudo ; le solde lui revient à sa prochaine lecture (ouverture de la Boutique).
 *
 * Fichiers (eldanior_data/) :
 *  - eclats.properties : &lt;uuid&gt;=solde|pseudo, attente.&lt;pseudo en minuscules&gt;=solde ;
 *  - eclats_journal.log : une ligne par mouvement (date, joueur, +/-, solde, auteur, raison), pour les comptes ;
 *  - boutique.properties : lien de paiement et packs (cree avec des valeurs par defaut s'il manque ; relu a chaque
 *    ouverture de la fenetre de recharge, sans redemarrer).
 */
public final class Eclats {

    private Eclats() {}

    public static final String NAME = "Éclats";

    /**
     * Un pack vendu sur la boutique en ligne : id (dans le lien), Éclats, prix affiche, badge (vide = aucun), description,
     * Éclats offerts en plus (0 = aucun). La boutique en ligne doit crediter {@link #total()}.
     */
    public record Pack(String id, long amount, String price, String badge, String desc, long bonus) {
        public long total() { return amount + bonus; }

        /** Bonus en pourcentage du pack, arrondi. */
        public int bonusPercent() { return amount > 0 ? (int) Math.round(bonus * 100.0 / amount) : 0; }
    }

    private static final Map<UUID, Long> balances = new ConcurrentHashMap<>();
    private static final Map<UUID, String> names = new ConcurrentHashMap<>();
    private static final Map<String, Long> pending = new ConcurrentHashMap<>();
    private static Path file, journal, config;

    private static final String DEFAULT_CONFIG = """
            # Boutique d'Eldanior : packs d'Éclats vendus sur la boutique en ligne du serveur.
            # Relu à chaque ouverture de la fenêtre « Obtenir des Éclats » (pas besoin de redémarrer).
            #
            # lien : adresse de paiement donnée au joueur. Remplacements : {pack} = identifiant du pack (ex. eclats-500),
            #        {joueur} = pseudo du joueur, {uuid} = identifiant du joueur. Vide = « lien pas encore configuré ».
            #        Exemple : lien=https://boutique.mon-serveur.fr/eclats?pack={pack}&joueur={joueur}
            # Après le paiement, la boutique en ligne doit lancer dans la console : es eclats donner <joueur> <total>
            # (total = Éclats + bonus du pack, ex. 1050 pour le pack de 1 000 avec 50 offerts).
            lien=
            #
            # pack.N = Éclats | prix affiché | badge (vide = aucun) | description | Éclats offerts (vide = aucun)   (5 packs au plus)
            pack.1=500|4,99 €|Pack de départ|Une première bourse pour bien commencer.|
            pack.2=1000|9,99 €||Une pile d'Éclats pour votre prochaine trouvaille.|50
            pack.3=2500|24,99 €||Une bourse pleine pour le collectionneur.|250
            pack.4=5000|49,99 €||Un coffre lourd pour une vraie collection.|750
            pack.5=10000|99,99 €|Meilleure valeur|Tout le coffre au trésor.|2000
            """;

    // ------------------------------------------------------------------ cycle de vie
    public static void init(Path pluginDataDir) {
        Path dir = pluginDataDir.resolve("eldanior_data");
        file = dir.resolve("eclats.properties");
        journal = dir.resolve("eclats_journal.log");
        config = dir.resolve("boutique.properties");
        load();
        try {
            if (!Files.exists(config)) {
                Files.createDirectories(dir);
                Files.writeString(config, DEFAULT_CONFIG, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            EldaniorLogger.error("[Eclats] creation de boutique.properties", e);
        }
        EldaniorLogger.info("[Eclats] " + balances.size() + " solde(s), " + pending.size() + " en attente.");
    }

    // ------------------------------------------------------------------ soldes
    /** Solde du joueur ; reprend ce qui l'attendait sous son pseudo. */
    public static synchronized long balance(PlayerRef p) {
        if (p == null) return 0;
        claim(p.getUuid(), p.getUsername());
        return balances.getOrDefault(p.getUuid(), 0L);
    }

    private static void claim(UUID uuid, String name) {
        if (name == null) return;
        boolean dirty = !name.equals(names.get(uuid));
        names.put(uuid, name);
        Long waiting = pending.remove(name.toLowerCase(Locale.ROOT));
        if (waiting != null && waiting > 0) {
            long now = balances.merge(uuid, waiting, Long::sum);
            log(name, waiting, now, "attente", "crédit reçu hors ligne");
            dirty = true;
        }
        if (dirty) save();
    }

    /** Résultat d'un crédit ou d'un débit, pour la commande. */
    public record Result(boolean ok, String player, long balance, boolean waiting, String error) {}

    /**
     * Ajoute (amount &gt; 0) ou retire (amount &lt; 0) des Éclats à un joueur designe par son pseudo : en ligne, connu du
     * registre, ou sinon mis en attente (credit seulement). Un retrait ne descend jamais sous zero.
     */
    public static synchronized Result change(String name, long amount, String by, String reason) {
        if (name == null || name.isBlank() || amount == 0) return new Result(false, name, 0, false, "Pseudo ou nombre invalide.");
        PlayerRef online = Universe.get().getPlayerByUsername(name, NameMatching.EXACT_IGNORE_CASE);
        UUID uuid = online != null ? online.getUuid() : known(name);
        if (online != null) claim(uuid, online.getUsername());
        if (uuid == null) {
            if (amount < 0) return new Result(false, name, 0, false, "Joueur inconnu : rien à retirer.");
            String key = name.toLowerCase(Locale.ROOT);
            long now = pending.merge(key, amount, Long::sum);
            save();
            log(name, amount, now, by, reason + " (en attente)");
            return new Result(true, name, now, true, null);
        }
        long have = balances.getOrDefault(uuid, 0L);
        if (amount < 0 && have + amount < 0) return new Result(false, names.getOrDefault(uuid, name), have, false, "Solde insuffisant (" + have + ").");
        long now = have + amount;
        balances.put(uuid, now);
        save();
        String shown = names.getOrDefault(uuid, name);
        log(shown, amount, now, by, reason);
        if (online != null)
            online.sendMessage(Message.raw((amount > 0 ? "+" : "") + amount + " " + NAME + " · solde : " + now)
                    .color(amount > 0 ? "#8fe07a" : "#f0a35a"));
        return new Result(true, shown, now, false, null);
    }

    /** Solde d'un joueur par son pseudo (en ligne, connu, ou en attente), pour la commande. */
    public static synchronized Result peek(String name) {
        PlayerRef online = Universe.get().getPlayerByUsername(name, NameMatching.EXACT_IGNORE_CASE);
        if (online != null) return new Result(true, online.getUsername(), balance(online), false, null);
        UUID uuid = known(name);
        if (uuid != null) return new Result(true, names.get(uuid), balances.getOrDefault(uuid, 0L), false, null);
        Long w = pending.get(name.toLowerCase(Locale.ROOT));
        return w != null ? new Result(true, name, w, true, null) : new Result(false, name, 0, false, "Joueur inconnu du registre des Éclats.");
    }

    private static UUID known(String name) {
        for (Map.Entry<UUID, String> e : names.entrySet()) if (e.getValue().equalsIgnoreCase(name)) return e.getKey();
        return null;
    }

    // ------------------------------------------------------------------ packs et lien
    public static List<Pack> packs() {
        Properties p = config();
        List<Pack> out = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            String raw = p.getProperty("pack." + i);
            if (raw == null || raw.isBlank()) continue;
            try {
                String[] f = raw.split("\\|", -1);
                long amount = Long.parseLong(f[0].trim().replace(" ", ""));
                long bonus = f.length > 4 && !f[4].isBlank() ? Long.parseLong(f[4].trim().replace(" ", "")) : 0;
                out.add(new Pack("eclats-" + amount, amount, f.length > 1 ? f[1].trim() : "", f.length > 2 ? f[2].trim() : "",
                        f.length > 3 ? f[3].trim() : "", Math.max(0, bonus)));
            } catch (Exception e) {
                EldaniorLogger.warn("[Eclats] pack." + i + " illisible dans boutique.properties : " + raw);
            }
        }
        return out;
    }

    /** Lien de paiement du pack pour ce joueur, ou null si boutique.properties n'a pas de lien. */
    public static String link(Pack pack, PlayerRef p) {
        String base = config().getProperty("lien", "").trim();
        if (base.isEmpty()) return null;
        return base.replace("{pack}", enc(pack.id()))
                .replace("{joueur}", enc(p != null ? p.getUsername() : ""))
                .replace("{uuid}", p != null ? p.getUuid().toString() : "");
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private static Properties config() {
        Properties p = new Properties();
        if (config != null && Files.exists(config)) {
            try (Reader r = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (IOException e) {
                EldaniorLogger.error("[Eclats] lecture de boutique.properties", e);
            }
        }
        if (p.isEmpty()) {
            try { p.load(new java.io.StringReader(DEFAULT_CONFIG)); } catch (IOException ignored) { }
        }
        return p;
    }

    // ------------------------------------------------------------------ fichiers
    private static void load() {
        balances.clear();
        names.clear();
        pending.clear();
        if (file == null || !Files.exists(file)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { p.load(r); }
        catch (IOException e) { EldaniorLogger.error("[Eclats] lecture des soldes", e); return; }
        for (String key : p.stringPropertyNames()) {
            try {
                String v = p.getProperty(key);
                if (key.startsWith("attente.")) { pending.put(key.substring(8), Long.parseLong(v)); continue; }
                String[] f = v.split("\\|", 2);
                UUID u = UUID.fromString(key);
                balances.put(u, Long.parseLong(f[0]));
                if (f.length > 1 && !f[1].isEmpty()) names.put(u, f[1]);
            } catch (Exception e) {
                EldaniorLogger.warn("[Eclats] ligne illisible : " + key);
            }
        }
    }

    private static void save() {
        if (file == null) return;
        Properties p = new Properties();
        java.util.Set<UUID> all = new java.util.HashSet<>(balances.keySet());
        all.addAll(names.keySet());
        for (UUID u : all)
            p.setProperty(u.toString(), balances.getOrDefault(u, 0L) + "|" + names.getOrDefault(u, "").replace("|", " "));
        for (Map.Entry<String, Long> e : pending.entrySet()) p.setProperty("attente." + e.getKey(), String.valueOf(e.getValue()));
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) { p.store(w, "Soldes d'Eclats (Eclats)"); }
        } catch (IOException e) {
            EldaniorLogger.error("[Eclats] sauvegarde des soldes", e);
        }
    }

    private static void log(String player, long delta, long now, String by, String reason) {
        if (journal == null) return;
        String line = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " | " + player + " | "
                + (delta > 0 ? "+" : "") + delta + " | solde " + now + " | par " + (by == null ? "?" : by) + " | "
                + (reason == null ? "" : reason) + System.lineSeparator();
        try {
            Files.createDirectories(journal.getParent());
            Files.writeString(journal, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            EldaniorLogger.error("[Eclats] journal", e);
        }
    }
}
