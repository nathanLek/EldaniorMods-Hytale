package com.eldanior.system.statuts;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Definition d'un effet de statut (remplie par StatutType, genere depuis scripts/statuts/conception.py).
 * Pourcentages par cumul. Aucune reference a StatConfig ici : les stats sont designees par leur nom (piege d'initialisation
 * de StatConfig, voir la memoire statconfig-early-init-trap).
 */
public final class StatutDef {

    public final String nom;
    public final boolean malediction;
    public final int dureeDefaut;
    public final int cumulsMax;
    public final String effectId;
    public final String description;

    /** Nom de StatConfig (ou "ALL") -> % par cumul (negatif = malus). */
    public final Map<String, Float> stats = new LinkedHashMap<>();
    public float recus, infliges, soins, manaRegen, coutRunes, xp, dot, contagion, finPv, enduranceParSeconde;
    public String dotCause = "Physical";
    public float pertesMort = 1f;
    public int gel;
    public boolean silence, sansAttaque, sourceSeule;
    public String[] elements = new String[0];
    public float elementPct;

    public StatutDef(String nom, boolean malediction, int dureeDefaut, int cumulsMax, String effectId, String description) {
        this.nom = nom;
        this.malediction = malediction;
        this.dureeDefaut = dureeDefaut;
        this.cumulsMax = Math.max(1, cumulsMax);
        this.effectId = effectId;
        this.description = description;
    }

    StatutDef stat(String name, float pct) { stats.put(name, pct); return this; }
    StatutDef recus(float v) { recus = v; return this; }
    StatutDef infliges(float v) { infliges = v; return this; }   // appele par le code genere (scripts/statuts/gen_statuts.py)
    StatutDef soins(float v) { soins = v; return this; }
    StatutDef manaRegen(float v) { manaRegen = v; return this; }
    StatutDef coutRunes(float v) { coutRunes = v; return this; }
    StatutDef xp(float v) { xp = v; return this; }
    StatutDef dot(float v) { dot = v; return this; }
    StatutDef dotCause(String c) { dotCause = c; return this; }
    StatutDef contagion(float v) { contagion = v; return this; }
    StatutDef finPv(float v) { finPv = v; return this; }
    StatutDef enduranceParSeconde(float v) { enduranceParSeconde = v; return this; }
    StatutDef pertesMort(float v) { pertesMort = v; return this; }
    StatutDef gel(int v) { gel = v; return this; }
    StatutDef silence() { silence = true; return this; }
    StatutDef sansAttaque() { sansAttaque = true; return this; }
    StatutDef sourceSeule() { sourceSeule = true; return this; }
    StatutDef elements(String[] words, float pct) { elements = words; elementPct = pct; return this; }

    /** Pourcentage par cumul pour cette stat (le malus "ALL" s'ajoute au malus propre a la stat). */
    public float statPct(String statName) {
        float v = stats.getOrDefault("ALL", 0f);
        Float own = stats.get(statName);
        return own != null ? v + own : v;
    }

    static String normalize(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
