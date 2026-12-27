package com.eldanior.system.titles;

import com.eldanior.system.config.Player.PlayerLevelData;

import java.util.Map;

/**
 * Compteurs generiques du joueur (refonte des titres du 2026-12-20) : un nouveau compteur = une ligne Counters.add(data, cle, n),
 * sans nouveau champ sauvegarde. Les titres les lisent par les metrics « counter » (valeur) et « distinct » (nombre de cles qui
 * commencent par un prefixe, ex. « sensei: »). Cles sans « = » ni « ; » (format de sauvegarde).
 *
 * Cles en usage : temps_jeu_s, mains_nues, meditation_s, technique_martiale, manuel_magie, sensei:&lt;poste&gt;, duel_pnj,
 * mannequin_max, elixir, faille:&lt;rang&gt;, coffre_boss, pret_rembourse, pret_defaut, familier_adulte:&lt;espece&gt;,
 * bijoux_legendaires, maledictions_max.
 */
public final class Counters {

    private Counters() {}

    private static String clean(String key) {
        return key == null ? "" : key.replace('=', '_').replace(';', '_').replace('|', '_');
    }

    public static long get(PlayerLevelData data, String key) {
        return data == null ? 0 : data.getCounters().getOrDefault(clean(key), 0L);
    }

    public static void add(PlayerLevelData data, String key, long n) {
        if (data == null || n == 0) return;
        data.getCounters().merge(clean(key), n, Long::sum);
    }

    /** Garde la plus grande valeur vue (record). */
    public static void max(PlayerLevelData data, String key, long value) {
        if (data == null) return;
        String k = clean(key);
        if (value > data.getCounters().getOrDefault(k, 0L)) data.getCounters().put(k, value);
    }

    /** Marque une cle vue une fois (compteurs distincts : sensei:..., familier_adulte:...). */
    public static void mark(PlayerLevelData data, String key) {
        if (data == null) return;
        data.getCounters().putIfAbsent(clean(key), 1L);
    }

    public static int distinct(PlayerLevelData data, String prefix) {
        if (data == null) return 0;
        String p = clean(prefix);
        int n = 0;
        for (Map.Entry<String, Long> e : data.getCounters().entrySet()) if (e.getKey().startsWith(p) && e.getValue() > 0) n++;
        return n;
    }
}
