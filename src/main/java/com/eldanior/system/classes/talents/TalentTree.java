package com.eldanior.system.classes.talents;

/**
 * Arbre d'une famille de classe parente (guerrier, mage, archer, assassin, marchand) : embleme de la case centrale (objet),
 * 4 branches en croix (0 haut, 1 droite, 2 bas, 3 gauche, v4 du 2026-12-07).
 */
public record TalentTree(String family, String title, String icon, String[] branches, TalentNode[] nodes) {

    /** Talent k de la branche b, null s'il n'existe pas. */
    public TalentNode at(int b, int k) {
        for (TalentNode n : nodes) if (n.branch() == b && n.index() == k) return n;
        return null;
    }
}
