package com.eldanior.system.ateliers;

import java.util.List;

/**
 * Les ateliers des PNJ Artisans (2026-12-06) : un PNJ par atelier, un metier (Profession) par atelier. Les 8 premiers suivent
 * les fenetres des captures de l'utilisateur ; les 7 suivants (meme jour, demande de l'utilisateur) couvrent le reste du jeu :
 * alchimie (potions, pilules), meubles et vitres, peche, jardin, charpente, taille de pierre, ferronnerie, afin que chaque bloc
 * constructible ait son metier ; puis l'Arcaniste (magie : batons, baguettes, grimoires, totems, portails).
 *
 * Onglets, categories et recettes : AtelierRecipes (catalogue /eldanior/ateliers.json, scripts/ateliers/gen_recettes.py).
 * Post.shop d'un PNJ Artisan : « ATELIER:&lt;NOM> ».
 */
public enum Atelier {
    SCIERIE("Scierie", "Scieur", Profession.CHARPENTERIE, true,
            "Planches et bois ouvragé : apportez des grumes, je m'occupe du reste.", "abattez des arbres"),
    FONDERIE("Fonderie", "Fondeur", Profession.FORGE, true,
            "Le minerai entre brut, il ressort en lingots. Laissez-moi le temps de chauffer.", "minez du minerai"),
    FORGE("Forge", "Armurier", Profession.FORGE, false,
            "Armures, armes et outils, battus sur mon enclume.", "fondez des lingots"),
    CUISINE("Cuisine", "Cuisinier", Profession.CUISINE, true,
            "Un ventre plein se bat mieux. Donnez-moi les ingrédients, je vous mitonne ça.", "cueillez et chassez"),
    TANNERIE("Tannerie", "Tanneur", Profession.CUIR, true,
            "Les peaux trempent, sèchent et deviennent du bon cuir. Patience.", "chassez des bêtes"),
    SELLERIE("Sellerie", "Sellier", Profession.CUIR, false,
            "Armures de cuir et équipement de chasse, cousus main.", "tannez des peaux"),
    TISSAGE("Métier à tisser", "Tisserand", Profession.COUTURE, true,
            "Fil après fil, le coton devient étoffe.", "récoltez du coton"),
    COUTURE("Couture", "Tailleur", Profession.COUTURE, false,
            "Robes, tenues et toiles, taillées sur mesure.", "tissez des rouleaux"),
    CHARPENTE("Charpente", "Charpentier", Profession.CHARPENTERIE, false,
            "Poutres, escaliers, toits et clôtures : de quoi bâtir une maison entière.", "faites scier des planches"),
    MACONNERIE("Taille de pierre", "Tailleur de pierre", Profession.MACONNERIE, false,
            "Briques, piliers, dalles et toits de pierre, taillés au ciseau.", "minez de la pierre"),
    FERRONNERIE("Ferronnerie", "Ferronnier", Profession.FORGE, false,
            "Toits de métal, tuyaux, grilles, chaînes et mécanismes.", "fondez des lingots"),
    EBENISTERIE("Ébénisterie", "Ébéniste", Profession.EBENISTERIE, false,
            "Meubles, portes, fenêtres et vitres, lampes et décoration : tout pour la maison.", "faites scier des planches"),
    ALCHIMIE("Laboratoire", "Alchimiste", Profession.ALCHIMIE, true,
            "Potions, pilules et élixirs. Ne touchez à rien qui bouillonne.", "cueillez des plantes"),
    JARDIN("Serre", "Jardinier", Profession.JARDINAGE, true,
            "Graines, pousses, fleurs et feuillages : un jardin se cultive.", "récoltez des plantes"),
    PECHERIE("Pêcherie", "Pêcheur", Profession.PECHE, true,
            "Je vide, je fume, je sale. Et le corail, je sais aussi le travailler.", "pêchez des poissons"),
    // 2026-12-06 (demande de l'utilisateur, capture « Arcana ») : la magie
    ARCANES("Arcanes", "Arcaniste", Profession.ARCANES, false,
            "Bâtons, baguettes, grimoires et totems : la magie a besoin d'un bon support.", "récoltez cristaux et essences"),
    // 2026-12-08 (demande de l'utilisateur : « forgeron legendaire c'est un metier Forge divine, un atelier et une boutique ») :
    // tenu par le forgeron legendaire (GuardType.LEGENDAIRE), jamais par un PNJ Artisan (voir forArtisan)
    FORGE_DIVINE("Forge divine", "Forgeron légendaire", Profession.FORGE_DIVINE, false,
            "Apportez le métal divin et l'adamantite : le feu du Dragon fera le reste.", "trouvez du minerai divin");

    private final String title, npcTitle, pitch, gather;
    private final Profession profession;
    private final boolean timed;

    Atelier(String title, String npcTitle, Profession profession, boolean timed, String pitch, String gather) {
        this.title = title; this.npcTitle = npcTitle; this.profession = profession; this.timed = timed;
        this.pitch = pitch; this.gather = gather;
    }

    /** Titre de la fenetre (« Scierie »). */
    public String title() { return title; }
    /** Role du PNJ (« Scieur »). */
    public String npcTitle() { return npcTitle; }
    public Profession profession() { return profession; }
    /** Atelier a temps : les lots passent par la file (transformations, cuisine...) ; sinon fabrication immediate. */
    public boolean timed() { return timed; }
    public String pitch() { return pitch; }
    /** Conseil quand le joueur n'a aucun materiau (« minez du minerai »). */
    public String gather() { return gather; }
    public List<AtelierRecipes.Tab> tabs() { return AtelierRecipes.tabs(this); }

    /**
     * Tenue de travail du PNJ (2026-12-07) : une tenue simple par atelier, generee par scripts/armures/gen_tenues_artisans.py
     * (Armor_Artisan_Scierie_Head...). Reservee aux PNJ : pas de recette ni de butin.
     */
    public List<String> armor() {
        String b = "Armor_Artisan_" + name().charAt(0) + name().substring(1).toLowerCase() + "_";
        return List.of(b + "Head", b + "Chest", b + "Hands", b + "Legs");
    }

    /** Atelier d'un PNJ Artisan (tous sauf la Forge divine, tenue par le forgeron legendaire). */
    public boolean forArtisan() { return this != FORGE_DIVINE; }

    /** Ateliers des PNJ Artisans (listes du bloc de poste, tirage au hasard). */
    public static List<Atelier> artisans() {
        return java.util.Arrays.stream(values()).filter(Atelier::forArtisan).toList();
    }

    public static final String PREFIX = "ATELIER:";

    /** Atelier d'un Post.shop (« ATELIER:SCIERIE », ou « ATELIER:FORGE:MAITRE » avec le rang de sa boutique), null sinon. */
    public static Atelier of(String shop) {
        if (shop == null || !shop.startsWith(PREFIX)) return null;
        try { return valueOf(shop.substring(PREFIX.length()).split(":")[0]); } catch (IllegalArgumentException e) { return null; }
    }

    /** Atelier d'un argument (« scierie », « ATELIER:SCIERIE », « ATELIER:FORGE:MAITRE »), null sinon. */
    public static Atelier ofArg(String s) {
        if (s == null) return null;
        String k = (s.startsWith(PREFIX) ? s.substring(PREFIX.length()) : s).split(":")[0];
        for (Atelier a : values()) if (a.name().equalsIgnoreCase(k)) return a;
        return null;
    }

    public String value() { return PREFIX + name(); }
}
