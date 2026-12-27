package com.eldanior.system.titles;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.classement.ClassementManager;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.configs.Rarity;
import com.eldanior.system.titles.models.TitleModel;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Titres (refonte du 2026-12-20, docs/plan-titres.md) : catalogue (TitleCatalog, titres.json), rangs atteints, epreuves, titres
 * detenus (1er d'un classement) et « premiers » (un seul joueur du serveur), changement de titre encadre. Seul le titre equipe
 * donne ses effets (TitleBonuses).
 *
 * update() reverifie tous les titres d'un joueur : monte les rangs atteints, retire ou baisse les titres revocables qui ne sont
 * plus merites (stats, statuts, classements), fait avancer les epreuves, previent le joueur et annonce a tout le serveur un
 * titre Legendaire ou Divin. Appele par TitleCheckSystem (toutes les 10 s) et apres les evenements qui comptent (kills...).
 */
public final class TitleManager {

    private TitleManager() {}

    /** Delai entre deux titres equipes (« pas de changement juste avant le boss »). */
    public static final long CHANGE_COOLDOWN_MS = 5 * 60_000L;

    private static volatile Map<String, TitleModel> titles = Map.of();
    private static final Map<String, String> FIRSTS = new ConcurrentHashMap<>();   // cle « premier » -> uuid du joueur
    private static Path firstsFile;

    public static void init(Path dataDir) {
        titles = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(TitleCatalog.load()));
        firstsFile = dataDir != null ? dataDir.resolve("titres_premiers.properties") : null;
        loadFirsts();
        EldaniorLogger.info("" + titles.size() + " titres charges (" + titles.values().stream().mapToInt(TitleModel::maxRank).sum() + " rangs).");
    }

    public static TitleModel get(String id) { return id == null ? null : titles.get(id); }

    /** Tous les titres, dans l'ordre du catalogue. */
    public static Collection<TitleModel> getAll() { return titles.values(); }

    // ================================================================ affichage

    /** Nom affiche du titre d'un joueur (nom de son rang), "" s'il ne l'a pas. */
    public static String nameOf(PlayerLevelData d, String id) {
        TitleModel t = get(id);
        int r = d != null ? d.getTitleRank(id) : 0;
        return t != null && r > 0 ? t.getDisplayName(r) : "";
    }

    /** Rarete du titre d'un joueur (rang atteint, 1er rang s'il ne l'a pas). */
    public static Rarity rarityOf(PlayerLevelData d, String id) {
        TitleModel t = get(id);
        if (t == null) return Rarity.COMMON;
        return t.getRarity(Math.max(1, d != null ? d.getTitleRank(id) : 1));
    }

    // ================================================================ verification

    /** Reverifie tous les titres ; true si quelque chose a change (a ecrire). playerRef peut etre null (pas de message). */
    public static boolean update(PlayerLevelData d, PlayerRef pr) {
        if (d == null || titles.isEmpty()) return false;
        boolean changed = migrate(d);
        UUID uuid = pr != null ? pr.getUuid() : null;
        String name = pr != null ? pr.getUsername() : null;
        for (TitleModel t : titles.values()) {
            if (t.isSpecial() || t.getMetric() == null) continue;
            String id = t.getId();
            int cur = d.getTitleRank(id);
            if (t.getFirst() != null) {
                String owner = FIRSTS.get(t.getFirst());
                if (owner != null && (uuid == null || !owner.equals(uuid.toString()))) {
                    if (cur > 0) { d.setTitleRank(id, 0); changed = true; }   // titre « premier » d'un autre joueur
                    continue;
                }
            }
            int target = reached(t, d, name);
            if (cur == 0 && target > 0 && t.getTrial() != null) {
                Boolean done = trial(t, d);
                if (done == null) { changed = true; target = 0; }            // epreuve commencee ou recommencee
                else if (!done) target = 0;
            }
            if (target > cur) {
                if (t.getFirst() != null) {
                    if (uuid == null) continue;
                    if (FIRSTS.putIfAbsent(t.getFirst(), uuid.toString()) != null) continue;
                    saveFirsts();
                }
                d.setTitleRank(id, target);
                changed = true;
                announce(t, cur, target, d, pr);
            } else if (target < cur && t.isRevocable()) {
                d.setTitleRank(id, target);
                changed = true;
                if (pr != null) {
                    String text = target == 0 ? "Titre perdu : " + t.getDisplayName(cur) + "."
                            : "Rang perdu : " + t.getDisplayName(cur) + " redevient " + t.getDisplayName(target) + ".";
                    pr.sendMessage(Message.raw(text + " La condition n'est plus remplie.").color("#ff8a65"));
                }
            }
        }
        return changed;
    }

    /** Ancienne API : reverifie et ecrit directement (fenetres, commandes ; jamais pendant le tick d'un systeme). */
    public static void checkAndUnlockTitles(Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data, PlayerRef playerRef) {
        if (!update(data, playerRef)) return;
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        store.putComponent(ref, type, data);
    }

    /** Plus haut rang dont la condition (seuil de la metric + conditions en plus) est remplie, 0 sinon. */
    public static int reached(TitleModel t, PlayerLevelData d, String playerName) {
        if (t.getMetric() == null) return 0;
        if (t.getHeld() != null && !isTop(t.getHeld(), playerName)) return 0;
        double v = TitleMetrics.value(t.getMetric(), d);
        int best = 0;
        for (int i = 0; i < t.getRanks().size(); i++) {
            TitleModel.Rank r = t.getRanks().get(i);
            if (t.getMetric().le() ? v > r.n() : v < r.n()) continue;
            boolean ok = true;
            for (TitleModel.Cond q : r.req()) if (!TitleMetrics.ok(q, d)) { ok = false; break; }
            if (ok) best = i + 1;
        }
        return best;
    }

    /** Progression vers le rang suivant : {valeur, seuil} de la metric (seuil du rang 1 si non obtenu). */
    public static double[] progress(TitleModel t, PlayerLevelData d) {
        if (t.getMetric() == null) return new double[]{0, 0};
        int cur = d.getTitleRank(t.getId());
        TitleModel.Rank next = t.rank(Math.min(t.maxRank(), cur + 1));
        return new double[]{TitleMetrics.value(t.getMetric(), d), next.n()};
    }

    private static boolean isTop(String board, String name) {
        if (name == null) return false;
        List<ClassementManager.RankEntry> top = switch (board) {
            case "mobs" -> ClassementManager.getMobRanking(1);
            case "pvp" -> ClassementManager.getPvPRanking(1);
            case "duel" -> ClassementManager.getDuelRanking(1);
            default -> List.of();
        };
        return !top.isEmpty() && name.equalsIgnoreCase(top.get(0).name());
    }

    /** Retire les titres disparus du catalogue (refonte du 2026-12-20) ; le titre equipe disparu est desequipe. */
    private static boolean migrate(PlayerLevelData d) {
        List<String> owned = d.getUnlockedTitles();
        if (owned == null) return false;
        boolean changed = false;
        for (String id : new ArrayList<>(owned)) {
            if (!titles.containsKey(id)) { d.removeTitle(id); changed = true; }
        }
        String cur = d.getCurrentTitle();
        if (cur != null && !cur.isEmpty() && d.getTitleRank(cur) == 0) { d.setCurrentTitle(""); changed = true; }
        return changed;
    }

    // ================================================================ epreuves

    /**
     * Epreuve d'un titre dont la condition est remplie : null si elle commence (ou recommence apres une mort, une defaite...),
     * true si elle est reussie, false si elle est en cours.
     */
    private static Boolean trial(TitleModel t, PlayerLevelData d) {   // silencieuse : le joueur ne sait pas ce qu'il peut debloquer
        TitleModel.Trial tr = t.getTrial();
        double[] now = trialValues(tr, d);
        String saved = d.getTitleTrials().get(t.getId());
        double[] base = parse(saved, now.length);
        if (base == null) {
            d.getTitleTrials().put(t.getId(), join(now));
            return null;
        }
        int nc = tr.conds().size();
        for (int i = nc; i < now.length; i++) {
            if (now[i] > base[i]) {
                d.getTitleTrials().put(t.getId(), join(now));
                return null;
            }
        }
        for (int i = 0; i < nc; i++) if (now[i] - base[i] < tr.conds().get(i).n()) return false;
        return true;
    }

    /** Progression de l'epreuve en cours : {fait, demande} de sa 1re condition, null sans epreuve commencee. */
    public static double[] trialProgress(TitleModel t, PlayerLevelData d) {
        TitleModel.Trial tr = t.getTrial();
        if (tr == null || tr.conds().isEmpty()) return null;
        double[] now = trialValues(tr, d);
        double[] base = parse(d.getTitleTrials().get(t.getId()), now.length);
        if (base == null) return null;
        return new double[]{Math.max(0, now[0] - base[0]), tr.conds().get(0).n()};
    }

    private static double[] trialValues(TitleModel.Trial tr, PlayerLevelData d) {
        double[] v = new double[tr.conds().size() + tr.reset().size()];
        for (int i = 0; i < tr.conds().size(); i++) v[i] = TitleMetrics.value(tr.conds().get(i), d);
        for (int i = 0; i < tr.reset().size(); i++)
            v[tr.conds().size() + i] = TitleMetrics.value(new TitleModel.Cond(tr.reset().get(i), List.of(), 0, false), d);
        return v;
    }

    private static String join(double[] v) {
        StringBuilder sb = new StringBuilder();
        for (double x : v) { if (sb.length() > 0) sb.append('/'); sb.append((long) x); }
        return sb.toString();
    }

    private static double[] parse(String s, int n) {
        if (s == null || s.isEmpty()) return null;
        String[] p = s.split("/");
        if (p.length != n) return null;
        double[] v = new double[n];
        try { for (int i = 0; i < n; i++) v[i] = Long.parseLong(p[i]); } catch (NumberFormatException e) { return null; }
        return v;
    }

    // ================================================================ annonces, titres donnes

    private static void announce(TitleModel t, int oldRank, int newRank, PlayerLevelData d, PlayerRef pr) {
        if (pr == null) return;
        String name = t.getDisplayName(newRank);
        NotificationHelper.showEventTitle(pr, oldRank == 0 ? "TITRE DEBLOQUE" : "NOUVEAU RANG DE TITRE", name, true);
        pr.sendMessage(Message.raw((oldRank == 0 ? "Titre obtenu : " : "Titre amélioré : ") + name
                + ". Équipez-le dans le menu, onglet Titres : seul le titre équipé donne ses effets.").color("#8fe0a0"));
        Rarity r = t.getRarity(newRank);
        if (r.ordinal() >= Rarity.LEGENDARY.ordinal() || t.getFirst() != null) {
            String text = "[Titre] " + pr.getUsername() + " a obtenu le titre " + (r == Rarity.DIVINE ? "divin" : r == Rarity.LEGENDARY ? "légendaire" : "")
                    + " « " + name + " » !";
            String color = r == Rarity.DIVINE ? "#5fe6ff" : "#f2c45e";
            for (PlayerRef other : Universe.get().getPlayers()) other.sendMessage(Message.raw(text.replace("  ", " ")).color(color));
        }
    }

    /** Donne un titre (code ou admin) au rang donne et previent le joueur ; false si deja a ce rang ou titre inconnu. */
    public static boolean grant(PlayerLevelData d, String id, int rank, PlayerRef pr) {
        TitleModel t = get(id);
        if (t == null || d == null) return false;
        int r = Math.max(1, Math.min(t.maxRank(), rank));
        int cur = d.getTitleRank(id);
        if (cur >= r) return false;
        d.setTitleRank(id, r);
        announce(t, cur, r, d, pr);
        return true;
    }

    // ================================================================ changement du titre equipe

    /** Raison qui empeche d'equiper un titre maintenant, null si c'est possible. */
    public static String changeBlocked(PlayerLevelData d, UUID uuid, String worldName) {
        long left = d.getTitleChangedAt() + CHANGE_COOLDOWN_MS - System.currentTimeMillis();
        if (left > 0) {
            long s = (left + 999) / 1000;
            return "Vous pourrez changer de titre dans " + (s >= 60 ? (s / 60) + " min " : "") + (s % 60) + " s.";
        }
        if (uuid != null && com.eldanior.system.hud.CombatState.inCombat(uuid)) return "Impossible de changer de titre en combat.";
        if (uuid != null && com.eldanior.system.duel.DuelManager.isInDuel(uuid)) return "Impossible de changer de titre pendant un duel.";
        if (com.eldanior.system.failles.FailleManager.isRiftWorld(worldName)) return "Impossible de changer de titre dans une faille.";
        return null;
    }

    /** Equipe un titre obtenu (le delai repart). */
    public static boolean equip(PlayerLevelData d, String id) {
        if (d.getTitleRank(id) <= 0) return false;
        d.setCurrentTitle(id);
        d.setTitleChangedAt(System.currentTimeMillis());
        return true;
    }

    // ================================================================ titres « premier »

    /** Joueur (uuid) qui detient un titre « premier », null si personne. */
    public static String firstOwner(String key) { return key == null ? null : FIRSTS.get(key); }

    private static void loadFirsts() {
        FIRSTS.clear();
        if (firstsFile == null || !Files.exists(firstsFile)) return;
        try {
            for (String line : Files.readAllLines(firstsFile, StandardCharsets.UTF_8)) {
                int i = line.indexOf('=');
                if (i > 0) FIRSTS.put(line.substring(0, i).trim(), line.substring(i + 1).trim());
            }
        } catch (IOException e) {
            EldaniorLogger.error("[Titres] lecture de " + firstsFile, e);
        }
    }

    private static void saveFirsts() {
        if (firstsFile == null) return;
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : FIRSTS.entrySet()) sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        try {
            Files.createDirectories(firstsFile.getParent());
            Files.writeString(firstsFile, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            EldaniorLogger.error("[Titres] ecriture de " + firstsFile, e);
        }
    }
}
