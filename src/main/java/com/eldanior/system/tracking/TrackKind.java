package com.eldanior.system.tracking;

/**
 * Type d'une cible suivie : son icone de carte et de boussole (Common/UI/WorldMap/MapMarkers/Eldanior_Suivi_&lt;image>.png,
 * scripts/system/gen_suivi.py, meme liste que KINDS).
 */
public enum TrackKind {
    /** PNJ de quete : Sensei, adversaire designe, donneur a qui rendre la quete. */
    QUETE("Quete"),
    /** Zone de chasse ou monstre vivant d'un objectif « abattre ». */
    CHASSE("Chasse"),
    /** Monstre etoile (contrat de monstre a etoiles). */
    ETOILE("Etoile"),
    /** Boss de zone, de donjon, mini-boss. */
    BOSS("Boss"),
    /** Prime : derniere ville qui a vu le recherche, repaire d'un criminel. */
    PRIME("Prime"),
    /** Son propre corps (objets perdus a la mort). */
    CORPS("Corps");

    private final String image;

    TrackKind(String image) { this.image = image; }

    /** Image de carte et de boussole. */
    public String image() { return "Eldanior_Suivi_" + image + ".png"; }
}
