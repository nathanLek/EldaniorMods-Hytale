package com.eldanior.system.territory;

public enum ParcelType {
    KINGDOM("Royaume"),
    GRAND_TERRITORY("Grand Territoire"),
    TERRITORY("Territoire"),
    CITY("Ville"),
    PLOT("Parcelle"),
    HOUSING("Logement"),
    ROOM("Chambre"),
    FARM("Zone de Recolte"),
    FOREST("Foret"),
    ARENA("Arene"),
    DUNGEON("Donjon"),
    MINE("Mine"),
    /** Hub de la premiere connexion (2026-12-08) : un seul, mur du royaume autour, sortie par le Portail du Hub (territory/hub). */
    HUB("Hub");

    private final String label;

    ParcelType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
