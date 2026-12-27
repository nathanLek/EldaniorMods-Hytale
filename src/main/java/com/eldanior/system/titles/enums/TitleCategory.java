package com.eldanior.system.titles.enums;

/** Categories des titres (refonte du 2026-12-20) : colonne de gauche de l'onglet Titres, dans cet ordre. */
public enum TitleCategory {
    PROGRESSION("Progression"),
    STATS("Développement"),
    COMBAT("Combat"),
    BOSS("Boss"),
    PVP("PvP"),
    DUEL("Duel"),
    ARTS_MARTIAUX("Arts martiaux"),
    EXPLORATION("Exploration"),
    ECONOMIE("Économie"),
    SOCIAL("Social"),
    FOI("Foi"),
    DIGNITE("Dignité"),
    CRAFT("Artisanat"),
    MAGIE("Magie"),
    FAMILIERS("Familiers"),
    CLASSE("Classe"),
    SURVIE("Survie"),
    COLLECTION("Collection"),
    LEGENDAIRE("Légendaire"),
    SPECIAL("Spécial");

    private final String displayName;

    TitleCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }

    public static TitleCategory of(String name) {
        try { return valueOf(name); } catch (Exception e) { return SPECIAL; }
    }
}
