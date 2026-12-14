package com.eldanior.system.social;

/** Resultat d'une action sociale (menu d'interaction, onglet Amis) : reussite et message a montrer au joueur. */
public record Outcome(boolean ok, String message) {
    public static Outcome no(String m) { return new Outcome(false, m); }
    public static Outcome yes(String m) { return new Outcome(true, m); }
}
