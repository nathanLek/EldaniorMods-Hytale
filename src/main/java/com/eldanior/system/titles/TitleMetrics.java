package com.eldanior.system.titles;

import com.eldanior.system.ateliers.Profession;
import com.eldanior.system.classes.ClassManager;
import com.eldanior.system.classes.definitions.luo.VoieMartiale;
import com.eldanior.system.classes.models.ClassModel;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.configs.StatConfig;
import com.eldanior.system.titles.church.ChurchRank;
import com.eldanior.system.titles.models.TitleModel;
import com.eldanior.system.titles.nobility.NobilityRank;

import java.util.List;

/**
 * Valeur mesuree d'une condition de titre (types de scripts/titres/gen_titres.py METRICS). Les caracteristiques comptent les
 * points de DEVELOPPEMENT : base + classe + talents + equipement d'artisan, sans le titre lui-meme ni effet temporaire (Arkies
 * Domini, Aura, elixirs, statuts) : un titre de stats ne s'obtient pas sous buff et ne se maintient pas tout seul.
 */
public final class TitleMetrics {

    private TitleMetrics() {}

    private static final String[] STATS = {"FOR", "VIT", "INT", "END", "AGI", "CHA"};

    public static double value(TitleModel.Cond c, PlayerLevelData d) {
        if (c == null || d == null) return 0;
        List<String> k = c.keys();
        return switch (c.type()) {
            case "level" -> d.getLevel();
            case "stat" -> dev(d, c.key());
            case "all_stats" -> minStat(d);
            case "ratio" -> k.size() < 2 ? 0 : dev(d, k.get(0)) / (double) Math.max(1, dev(d, k.get(1)));
            case "balance" -> balance(d);
            case "kills" -> { long n = 0; for (String s : k) n += d.getMobKillCountContaining(s); yield n; }
            case "kills_each" -> { long n = Long.MAX_VALUE; for (String s : k) n = Math.min(n, d.getMobKillCountContaining(s)); yield k.isEmpty() ? 0 : n; }
            case "total_kills" -> d.getTotalMobKills();
            case "pvp_kills" -> d.getPlayerKills();
            case "deaths" -> d.getPlayerDeaths();
            case "best_streak" -> d.getBestKillStreak();
            case "kdr" -> d.getKDR();
            case "duel_wins" -> d.getDuelWins();
            case "duel_streak" -> d.getDuelBestStreak();
            case "duel_losses" -> d.getDuelLosses();
            case "chests" -> d.getChestsDiscovered();
            case "territories" -> d.getTerritoriesDiscovered();
            case "dungeons" -> d.getDungeonsDiscovered();
            case "money" -> d.getMoney();
            case "dignity" -> d.getDignity();
            case "faith" -> d.getFaith();
            case "bounty" -> d.getBounty();
            case "titles" -> d.getUnlockedTitles() != null ? d.getUnlockedTitles().size() : 0;
            case "passives" -> d.countLearnedPassives();
            case "prof" -> profLevel(d, c.key());
            case "prof_min" -> { int n = Integer.MAX_VALUE; for (Profession p : Profession.values()) n = Math.min(n, p.level(d)); yield n; }
            case "class" -> c.key().equalsIgnoreCase(rootOf(d.getPlayerClassId())) ? 1 : 0;
            case "martial" -> VoieMartiale.tier(d);
            case "nobility" -> { NobilityRank r = NobilityRank.fromString(d.getNobilityRank()); yield r != null ? r.ordinal() : 0; }
            case "church" -> { ChurchRank r = ChurchRank.fromString(d.getChurchRank()); yield r != null ? r.ordinal() : 0; }
            case "patriarch" -> d.isPatriarch() ? 1 : 0;
            case "guild" -> guild(d);
            case "counter" -> Counters.get(d, c.key());
            case "distinct" -> Counters.distinct(d, c.key());
            default -> 0;
        };
    }

    /** La condition est-elle remplie ? */
    public static boolean ok(TitleModel.Cond c, PlayerLevelData d) {
        double v = value(c, d);
        return c.le() ? v <= c.n() : v >= c.n();
    }

    /** Points de developpement d'une caracteristique (FOR VIT INT END AGI CHA). */
    public static int dev(PlayerLevelData d, String stat) {
        ClassModel model = ClassManager.get(d.getPlayerClassId());
        StatConfig cfg = switch (stat == null ? "" : stat) {
            case "FOR" -> StatConfig.STRENGTH_DAMAGE;
            case "VIT" -> StatConfig.VITALITY;
            case "INT" -> StatConfig.INTELLIGENCE;
            case "END" -> StatConfig.ENDURANCE;
            case "AGI" -> StatConfig.AGILITY_SPEED;
            case "CHA" -> StatConfig.LUCK_CRITICAL;
            default -> null;
        };
        return cfg != null ? cfg.getDevelopmentPoints(d, model) : 0;
    }

    public static int minStat(PlayerLevelData d) {
        int n = Integer.MAX_VALUE;
        for (String s : STATS) n = Math.min(n, dev(d, s));
        return n;
    }

    /** Equilibre : plus petite caracteristique / plus grande, en %. */
    private static double balance(PlayerLevelData d) {
        int lo = Integer.MAX_VALUE, hi = 1;
        for (String s : STATS) { int v = dev(d, s); lo = Math.min(lo, v); hi = Math.max(hi, v); }
        return 100.0 * lo / hi;
    }

    private static int profLevel(PlayerLevelData d, String key) {
        try { return Profession.valueOf(key).level(d); } catch (Exception e) { return 0; }
    }

    private static int guild(PlayerLevelData d) {
        if (d.getGuildId() == null || d.getGuildId().isEmpty()) return 0;
        String role = d.getGuildRole() != null ? d.getGuildRole().toUpperCase() : "";
        return switch (role) { case "CHEF", "LEADER" -> 3; case "OFFICER" -> 2; default -> 1; };
    }

    /** Classe de base d'une classe (warrior, mage, archer, assassin, merchant), martial pour la voie martiale. */
    public static String rootOf(String classId) {
        if (classId == null || classId.isEmpty()) return "";
        if (VoieMartiale.isMartial(classId)) return "martial";
        String id = classId;
        for (int i = 0; i < 32; i++) {
            String parent = ClassManager.parentOf(id);
            if (parent == null || parent.equals(id)) break;
            id = parent;
        }
        return id.toLowerCase();
    }
}
