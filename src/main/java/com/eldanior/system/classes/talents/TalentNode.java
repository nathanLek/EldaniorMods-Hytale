package com.eldanior.system.classes.talents;

/**
 * Un talent : id unique (famille.branche.nom), effet par rang, rang maximal, branche (0-3 : haut, droite, bas, gauche) et place k dans la branche
 * (palier et colonne : TalentCatalog.ROW / COL), passif donne (effet PASSIVE), parents (places k dans la meme branche).
 */
public record TalentNode(String id, String name, String desc, String icon, TalentEffect effect, float perRank, int maxRank,
                         int branch, int index, String passive, int[] parents) {

    public int tier() { return TalentCatalog.ROW[index]; }
    public int col() { return TalentCatalog.COL[index]; }
    /** Talent ultime (dernier palier) : son parent doit etre au rang maximal. */
    public boolean ultimate() { return tier() == TalentCatalog.TIERS - 1; }
}
