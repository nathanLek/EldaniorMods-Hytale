package com.eldanior.system.statuts;

/**
 * Effets de statut (malédictions et effets de combat). GÉNÉRÉ par scripts/statuts/gen_statuts.py depuis
 * scripts/statuts/conception.py : ne pas éditer à la main.
 */
public enum StatutType {
    FAIBLESSE(new StatutDef("Malédiction de Faiblesse", true, 1800, 3, "Eld_Statut_Faiblesse", "-10 % sur toutes les stats par cumul (3 au plus).")
            .stat("ALL", -10f)),
    FRAGILITE(new StatutDef("Malédiction de Fragilité", true, 1200, 1, "Eld_Statut_Fragilite", "+15 % de dégâts reçus.")
            .recus(15f)),
    SANG_MAUDIT(new StatutDef("Sang Maudit", true, 1200, 1, "Eld_Statut_SangMaudit", "Régénération de vie et soins des passifs -50 %.")
            .soins(-50f)),
    MANA_FELE(new StatutDef("Mana Fêlé", true, 1200, 1, "Eld_Statut_ManaFele", "Régénération de mana -50 %, les runes coûtent 25 % de mana en plus.")
            .manaRegen(-50f)
            .coutRunes(25f)),
    SILENCE(new StatutDef("Malédiction du Silence", true, 60, 1, "Eld_Statut_Silence", "Impossible de lancer une rune.")
            .silence()),
    OUBLI(new StatutDef("Malédiction de l'Oubli", true, 3600, 1, "Eld_Statut_Oubli", "-30 % d'expérience gagnée.")
            .xp(-30f)),
    MALCHANCE(new StatutDef("Malédiction de Malchance", true, 1800, 1, "Eld_Statut_Malchance", "Chance de critique, esquive automatique et chance de butin divisées par deux.")
            .stat("LUCK_CRITICAL", -50f)
            .stat("DODGE_CHANCE", -50f)
            .stat("LUCK_LOOT", -50f)),
    FARDEAU(new StatutDef("Malédiction du Fardeau", true, 1200, 1, "Eld_Statut_Fardeau", "Vitesse et saut -20 %, l'endurance fond (2 % du maximum par seconde).")
            .stat("AGILITY_SPEED", -20f)
            .stat("AGILITY_JUMP", -20f)
            .enduranceParSeconde(2f)),
    SCEAU_MORT(new StatutDef("Sceau de Mort", true, 120, 1, "Eld_Statut_SceauMort", "À la fin de la durée, dégâts égaux à 50 % de la vie maximale, sauf si le sceau a été levé avant.")
            .finPv(50f)),
    PESTE(new StatutDef("Peste", true, 600, 1, "Eld_Statut_Peste", "Perd 0,5 % de sa vie maximale par seconde et contamine les joueurs à moins de 4 blocs.")
            .dot(0.5f)
            .contagion(4f)
            .dotCause("Poison")),
    PILLARD(new StatutDef("Malédiction du Pillard", true, 3600, 1, "Eld_Statut_Pillard", "À la mort, deux fois plus d'objets laissés dans le corps.")
            .pertesMort(2f)),
    AFFAIBLI(new StatutDef("Affaibli", false, 15, 3, "Eld_Statut_Affaibli", "-10 % de Force par cumul (3 au plus).")
            .stat("STRENGTH_DAMAGE", -10f)),
    RALENTI(new StatutDef("Ralenti", false, 10, 3, "Eld_Statut_Ralenti", "-10 % de vitesse, de saut et d'esquive par cumul (3 au plus).")
            .stat("AGILITY_SPEED", -10f)
            .stat("AGILITY_JUMP", -10f)
            .stat("DODGE_CHANCE", -10f)),
    EPUISE(new StatutDef("Épuisé", false, 15, 3, "Eld_Statut_Epuise", "-10 % d'endurance et de défense par cumul (3 au plus).")
            .stat("ENDURANCE", -10f)
            .stat("ENDURANCE_DEFENSE", -10f)),
    EMBRUME(new StatutDef("Esprit Embrumé", false, 15, 3, "Eld_Statut_Embrume", "-10 % de mana maximal et de régénération de mana par cumul (3 au plus).")
            .stat("INTELLIGENCE", -10f)
            .manaRegen(-10f)),
    ARMURE_BRISEE(new StatutDef("Armure Brisée", false, 12, 3, "Eld_Statut_ArmureBrisee", "+8 % de dégâts reçus par cumul (3 au plus).")
            .recus(8f)),
    SAIGNEMENT(new StatutDef("Saignement", false, 8, 3, "Eld_Statut_Saignement", "Perd 1 % de sa vie maximale par seconde par cumul (3 au plus), soins -25 %.")
            .soins(-25f)
            .dot(1f)
            .dotCause("Physical")),
    GEL(new StatutDef("Gel progressif", false, 6, 5, "Eld_Statut_Gel", "-8 % de vitesse par cumul ; au 5e cumul, gelé 2 secondes.")
            .stat("AGILITY_SPEED", -8f)
            .gel(5)),
    PEUR(new StatutDef("Peur", false, 4, 1, "Eld_Statut_Peur", "Attaque impossible et vitesse -30 %.")
            .stat("AGILITY_SPEED", -30f)
            .sansAttaque()),
    DESARME(new StatutDef("Désarmé", false, 3, 1, "Eld_Statut_Desarme", "L'attaque principale est bloquée.")),
    AVEUGLE(new StatutDef("Aveuglé", false, 6, 1, "Eld_Statut_Aveugle", "La vue s'assombrit.")),
    EXPOSE(new StatutDef("Exposé", false, 10, 1, "Eld_Statut_Expose", "+20 % de dégâts reçus de celui qui a posé l'effet.")
            .recus(20f)
            .sourceSeule()),
    VULN_FEU(new StatutDef("Vulnérable au feu", false, 15, 1, "Eld_Statut_VulnFeu", "+25 % de dégâts de feu reçus.")
            .elements(new String[]{"Fire", "Burn", "Lava", "Flame"}, 25f)),
    VULN_GLACE(new StatutDef("Vulnérable au froid", false, 15, 1, "Eld_Statut_VulnGlace", "+25 % de dégâts de glace reçus.")
            .elements(new String[]{"Ice", "Frost", "Freez", "Cold", "Snow"}, 25f)),
    VULN_FOUDRE(new StatutDef("Vulnérable à la foudre", false, 15, 1, "Eld_Statut_VulnFoudre", "+25 % de dégâts de foudre reçus.")
            .elements(new String[]{"Lightning", "Thunder", "Electric", "Shock"}, 25f));

    private final StatutDef def;

    StatutType(StatutDef def) { this.def = def; }

    public StatutDef def() { return def; }

    public boolean isMalediction() { return def.malediction; }

    /** Statut par son nom d'enum ou son nom affiché (sans tenir compte de la casse ni des accents), null sinon. */
    public static StatutType parse(String s) {
        if (s == null) return null;
        String k = StatutDef.normalize(s);
        for (StatutType t : values())
            if (StatutDef.normalize(t.name()).equals(k) || StatutDef.normalize(t.def.nom).equals(k)) return t;
        return null;
    }
}
