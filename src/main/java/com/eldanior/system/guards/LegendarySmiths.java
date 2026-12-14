package com.eldanior.system.guards;

import java.util.List;

/**
 * Le forgeron legendaire (GuardType.LEGENDAIRE ; un seul PNJ, Tetsugen Luo, depuis le 2026-12-09), legendes du monde d'Eldanior et seuls PNJ qui forgent le fer divin :
 * armes et armures divines, munitions, pistolets... (jamais les tresors de famille). Poses par un admin seulement (commande ou
 * bloc de poste), un par variante en principe. Meme niveau pour les trois ; chacun sa tenue et ses stocks.
 *
 * Sa forge est une boutique (ShopPage) : chaque objet coute ses materiaux (lingots divins, adamantite...) et beaucoup de
 * pieces, pris dans le sac. Boutiques Eldanior_Forge_Legendaire_&lt;Variante> (scripts/guards/gen_forge_legendaire.py),
 * tenue Armor_Forgeron_Luo_* (scripts/armures/gen_forgeron_luo.py) pour le forgeron du Dragon ; cuir epais pour les autres.
 * Post.shop = "LEGENDE:&lt;VARIANTE>".
 *
 * 2026-12-08 (demande de l'utilisateur) : c'est un METIER, la Forge divine (ateliers/Atelier.FORGE_DIVINE, Profession.FORGE_DIVINE) :
 * service Atelier (recettes de scripts/ateliers/gen_recettes.py, onglets Armes divines / Armures divines / Forge, parchemin
 * CRAFT_FORGE_DIVINE comme cle) en plus de Commercer (sa boutique ci-dessus) ; il est dans la categorie Metiers du bloc de poste.
 */
public final class LegendarySmiths {

    private LegendarySmiths() {}

    /**
     * 2026-11-16 (demande de l'utilisateur) : un seul forgeron legendaire, le forgeron du Dragon (tenue Armor_Forgeron_Luo_*,
     * forge Eldanior_Forge_Legendaire_Humain). 2026-12-09 : Durgrim et Elarion retires, seul Tetsugen Luo reste ; un poste
     * deja enregistre « LEGENDE:NAIN » / « LEGENDE:ELFE » devient Tetsugen Luo (of() retombe sur HUMAIN).
     */
    public enum Smith {
        HUMAIN("Tetsugen Luo", "le Marteau du Dragon",
                "Le clan m'a confié le feu du Dragon d'Or. Apportez le métal divin et l'or : je forgerai ce que nul autre ne peut forger.");

        /** Tenue, forge et couleur du forgeron. */
        static final String OUTFIT = "Luo", SHOP = "Eldanior_Forge_Legendaire_Humain", THEME = "#c9a24a";

        final String name, epithet, theme, pitch;

        Smith(String name, String epithet, String pitch) {
            this.name = name; this.epithet = epithet; this.theme = THEME; this.pitch = pitch;
        }

        public String getLabel() { return name + ", " + epithet; }
        public String arg() { return name().toLowerCase(); }
        String shop() { return SHOP; }

        /** Tenue du forgeron du Dragon. */
        List<String> armor() {
            String b = "Armor_Forgeron_" + OUTFIT + "_";
            return List.of(b + "Head", b + "Chest", b + "Hands", b + "Legs");
        }
    }

    static final String PREFIX = "LEGENDE:";

    static Smith ofArg(String s) {
        if (s == null) return null;
        String k = s.startsWith(PREFIX) ? s.substring(PREFIX.length()) : s.startsWith("legende_") ? s.substring(8) : s;
        for (Smith m : Smith.values()) if (m.name().equalsIgnoreCase(k)) return m;
        return null;
    }

    static String value(Smith s) { return PREFIX + s.name(); }

    /** Forgeron du poste (Humain par defaut). */
    static Smith of(GuardManager.Post p) {
        Smith s = ofArg(p.shop);
        return s != null ? s : Smith.HUMAIN;
    }

    /** « Tetsugen Luo - Forgeron légendaire » */
    static String nameplate(GuardManager.Post p) {
        Smith s = of(p);
        return (s == Smith.HUMAIN ? s.name : s.name + " " + s.epithet) + " - Forgeron légendaire" + NpcStatut.suffix(p);
    }

    /** Ne rachete rien : sa forge n'a pas d'onglet Rachat. */
    static final ShopPage.Buys BUYS_NOTHING = new ShopPage.Buys("", id -> false);
}
