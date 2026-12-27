package com.eldanior.system.skills.runes.spells;

import java.util.Map;

/**
 * Techniques martiales (2026-12-19, docs/plan-magic-emperor.md ; corrige le 2026-12-20) : toutes les classes de la voie martiale
 * les apprennent dans leur manuel Eldanior_Manuel_Luo_&lt;Id> (LuoManuels), au niveau du personnage indique ici.
 * GENERE par scripts/runes/familles/gen_familles.py new arts (arts.py) : modifier la conception, pas ce fichier.
 */
public final class ArtsMartiaux {
    private ArtsMartiaux() {}

    public static final Map<String, Integer> LEVELS = Map.ofEntries(
            Map.entry("Rune_GriffeDragonSpectral", 40),
            Map.entry("Rune_EnvolDragonDemoniaque", 120),
            Map.entry("Rune_HurlementDragonSpectral", 260),
            Map.entry("Rune_DoigtDeLaMort", 180),
            Map.entry("Rune_OeilDuVide", 300),
            Map.entry("Rune_ToucherDevorant", 600),
            Map.entry("Rune_LamesDeSang", 60),
            Map.entry("Rune_PaumeOmbreSanglante", 140),
            Map.entry("Rune_OmbreDeSang", 100),
            Map.entry("Rune_SangSauvage", 250),
            Map.entry("Rune_MoissonDeSang", 320),
            Map.entry("Rune_GriffeDragonDevorant", 160),
            Map.entry("Rune_PaumeDragonRevenant", 180),
            Map.entry("Rune_RugissementDragonRevenant", 280),
            Map.entry("Rune_EcaillesDOr", 300),
            Map.entry("Rune_FlammeDoreeBruleCiel", 450),
            Map.entry("Rune_LamePerceBarriere", 150),
            Map.entry("Rune_FrappeBriseCiel", 200),
            Map.entry("Rune_NeufFormesFleuve", 280),
            Map.entry("Rune_EnvolExplosif", 320),
            Map.entry("Rune_SceauDeuxLunes", 350),
            Map.entry("Rune_LameVoute", 450),
            Map.entry("Rune_SceauEspace", 650),
            Map.entry("Rune_PiedQilin", 160),
            Map.entry("Rune_PoingQilin", 300),
            Map.entry("Rune_DoigtTonnerre", 50),
            Map.entry("Rune_BalayageDragonTempete", 140),
            Map.entry("Rune_EmbrasementPourpre", 180),
            Map.entry("Rune_FoudrePourpre", 200),
            Map.entry("Rune_PhenixDevoreurCiel", 450),
            Map.entry("Rune_MainFantome", 150),
            Map.entry("Rune_SceauVisageDemon", 420),
            Map.entry("Rune_PasMilleReflets", 120),
            Map.entry("Rune_VoileFleurs", 220),
            Map.entry("Rune_FormationQuatrePoints", 300));

    /** Niveau requis pour apprendre cette technique martiale (0 si ce n'en est pas une). */
    public static int level(String runeId) { return runeId == null ? 0 : LEVELS.getOrDefault(runeId, 0); }

    /** true si cette rune est une technique martiale de cette liste. */
    public static boolean is(String runeId) { return level(runeId) > 0; }

    /**
     * Ecole de chaque technique (2026-12-20, 6e vague) : couleur de la lumiere posee sur le lanceur et des eclairs d'impact
     * (Lumieres.java, modeles Arts_Lueur_/Arts_Eclat_&lt;Ecole>).
     */
    public static final Map<String, String> ECOLES = Map.ofEntries(
            Map.entry("Rune_GriffeDragonSpectral", "ombre"),
            Map.entry("Rune_EnvolDragonDemoniaque", "ombre"),
            Map.entry("Rune_HurlementDragonSpectral", "ombre"),
            Map.entry("Rune_DoigtDeLaMort", "ombre"),
            Map.entry("Rune_OeilDuVide", "ombre"),
            Map.entry("Rune_ToucherDevorant", "ombre"),
            Map.entry("Rune_LamesDeSang", "sang"),
            Map.entry("Rune_PaumeOmbreSanglante", "sang"),
            Map.entry("Rune_OmbreDeSang", "sang"),
            Map.entry("Rune_SangSauvage", "sang"),
            Map.entry("Rune_MoissonDeSang", "sang"),
            Map.entry("Rune_GriffeDragonDevorant", "or"),
            Map.entry("Rune_PaumeDragonRevenant", "or"),
            Map.entry("Rune_RugissementDragonRevenant", "or"),
            Map.entry("Rune_EcaillesDOr", "or"),
            Map.entry("Rune_FlammeDoreeBruleCiel", "or"),
            Map.entry("Rune_LamePerceBarriere", "blanc"),
            Map.entry("Rune_FrappeBriseCiel", "or"),
            Map.entry("Rune_NeufFormesFleuve", "blanc"),
            Map.entry("Rune_EnvolExplosif", "feu"),
            Map.entry("Rune_SceauDeuxLunes", "blanc"),
            Map.entry("Rune_LameVoute", "foudre"),
            Map.entry("Rune_SceauEspace", "ki"),
            Map.entry("Rune_PiedQilin", "feu"),
            Map.entry("Rune_PoingQilin", "feu"),
            Map.entry("Rune_DoigtTonnerre", "foudre"),
            Map.entry("Rune_BalayageDragonTempete", "foudre"),
            Map.entry("Rune_EmbrasementPourpre", "foudre"),
            Map.entry("Rune_FoudrePourpre", "foudre"),
            Map.entry("Rune_PhenixDevoreurCiel", "feu"),
            Map.entry("Rune_MainFantome", "ombre"),
            Map.entry("Rune_SceauVisageDemon", "ombre"),
            Map.entry("Rune_PasMilleReflets", "ki"),
            Map.entry("Rune_VoileFleurs", "fleurs"),
            Map.entry("Rune_FormationQuatrePoints", "ki"));

    /** Ecole de la technique (feu, or, foudre, ki, ombre, sang, fleurs, blanc), null si ce n'est pas une technique martiale. */
    public static String ecole(String runeId) { return runeId == null ? null : ECOLES.get(runeId); }
}
