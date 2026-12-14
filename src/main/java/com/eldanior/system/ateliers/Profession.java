package com.eldanior.system.ateliers;

import com.eldanior.system.config.Player.PlayerLevelData;

/**
 * Metiers a niveau des PNJ Artisans (2026-12-06, docs/plan-metiers-artisans.md). Chaque metier a un niveau (1 a MAX_LEVEL) et
 * de l'XP gagnee en fabriquant chez ses artisans ; le niveau debloque les recettes et les emplacements de la file.
 * XP sauvegardee dans PlayerLevelData.professionXp (cle = name()).
 */
public enum Profession {
    CHARPENTERIE("Charpenterie", "Wood_Goldenwood_Planks"),
    FORGE("Forge", "Ingredient_Bar_Iron"),
    CUISINE("Cuisine", "Food_Bread"),
    CUIR("Travail du cuir", "Ingredient_Leather_Medium"),
    COUTURE("Couture", "Ingredient_Bolt_Cotton"),
    // 2026-12-06 (demande de l'utilisateur) : un metier pour chaque famille de blocs
    MACONNERIE("Maçonnerie", "Rock_Stone_Brick"),
    EBENISTERIE("Ébénisterie", "Furniture_Village_Chair"),
    ALCHIMIE("Alchimie", "Potion_Health"),
    JARDINAGE("Jardinage", "Plant_Sapling_Oak"),
    PECHE("Pêche", "Food_Fish_Raw"),
    // 2026-12-06 (demande de l'utilisateur) : Arcaniste, la magie (batons, baguettes, grimoires, totems, portails)
    ARCANES("Arcanes", "Weapon_Staff_Crystal_Flame"),
    // 2026-12-08 (demande de l'utilisateur) : le forgeron legendaire est un metier, la Forge divine (armes et armures divines)
    FORGE_DIVINE("Forge divine", "Ingredient_Bar_Divin");

    public static final int MAX_LEVEL = 50;

    private final String label, icon;

    Profession(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String label() { return label; }
    /** Objet montre comme embleme du metier. */
    public String icon() { return icon; }

    /** XP pour passer du niveau level au suivant : 80 au niveau 1, +7,5 % par niveau. */
    public static int xpToNext(int level) {
        return (int) Math.round(80 * Math.pow(1.075, Math.max(0, level - 1)));
    }

    /** Niveau atteint avec cette XP totale. */
    public static int levelOf(int xp) {
        int level = 1;
        while (level < MAX_LEVEL && xp >= xpToNext(level)) { xp -= xpToNext(level); level++; }
        return level;
    }

    /** XP deja gagnee dans le niveau en cours. */
    public static int xpInLevel(int xp) {
        int level = 1;
        while (level < MAX_LEVEL && xp >= xpToNext(level)) { xp -= xpToNext(level); level++; }
        return xp;
    }

    public int level(PlayerLevelData d) { return d != null ? levelOf(d.getProfessionXp(name())) : 1; }

    /** Emplacements de la file des ateliers a temps : 1, puis 2 au niveau 8, 3 au niveau 20. */
    public static int queueSlots(int level) { return 1 + (level >= 8 ? 1 : 0) + (level >= 20 ? 1 : 0); }

    /** Chance (en %) qu'une fabrication donne le double (hors equipement) : 0,4 % par niveau, 20 % au niveau 50. */
    public static float doubleChance(int level) { return Math.min(20f, 0.4f * Math.max(0, level)); }

    /** Metier a niveau d'un metier a parchemin (Metier.name(), « CRAFT_FONDERIE » -> « FORGE »), null s'il n'en a pas. */
    public static String ofMetier(String metier) {
        if (metier == null) return null;
        return switch (metier) {
            case "CRAFT_SCIERIE" -> CHARPENTERIE.name();
            case "CRAFT_FONDERIE", "CRAFT_ARMURERIE", "CRAFT_FORGE_ARMES", "CRAFT_RECYCLAGE" -> FORGE.name();
            case "CRAFT_CUISINE" -> CUISINE.name();
            case "CRAFT_TANNERIE" -> CUIR.name();
            case "CRAFT_COUTURE" -> COUTURE.name();
            case "CRAFT_ALCHIMIE" -> ALCHIMIE.name();
            case "CRAFT_AGRICULTURE" -> JARDINAGE.name();
            case "CRAFT_MACONNERIE" -> MACONNERIE.name();
            case "CRAFT_EBENISTERIE" -> EBENISTERIE.name();
            case "CRAFT_PECHE" -> PECHE.name();
            case "CRAFT_ARCANES" -> ARCANES.name();
            case "CRAFT_FORGE_DIVINE" -> FORGE_DIVINE.name();
            default -> null;
        };
    }

    /** Niveau qui debloque l'emplacement i de la file (0 : toujours ouvert). */
    public static int slotLevel(int i) { return i == 0 ? 1 : i == 1 ? 8 : 20; }
}
