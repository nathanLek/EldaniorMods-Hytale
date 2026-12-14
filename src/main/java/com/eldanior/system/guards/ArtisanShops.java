package com.eldanior.system.guards;

import com.eldanior.system.ateliers.Atelier;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * L'artisan est aussi commercant (decision de l'utilisateur, 2026-12-06 : « eviter d'avoir plein de PNJ »). Chaque atelier a
 * une boutique a trois rangs (Apprenti, Compagnon, Maitre, comme les anciens commercants) et un rachat ; le PNJ Artisan propose
 * « Atelier » et « Commercer ».
 *
 * Les 10 commercants « metier » de NpcTrades passent chez l'artisan le plus proche (leur boutique Eldanior_Metier_&lt;X>_&lt;Rang>
 * est reprise telle quelle) ; Sellier, Tisserand, Tailleur, Tailleur de pierre, Ferronnier et Arcaniste ont une boutique neuve
 * (scripts/guards/gen_metiers.py). Les postes de commercant « metier » deja places sont convertis au chargement (convert) :
 * meme rang, meme graine (prenom, apparence) ; le PNJ reapparait avec le role d'artisan.
 *
 * Post.shop d'un artisan : « ATELIER:FORGE » ou « ATELIER:FORGE:MAITRE ». Banquier, intendant, immobilier, dresseur,
 * maroquinier, bailli et gardien du portail restent des commercants (ce sont des services, pas des metiers).
 */
public final class ArtisanShops {

    private ArtisanShops() {}

    /** Nom de la boutique de chaque atelier (Eldanior_Metier_&lt;nom>_&lt;Rang>). */
    private static final Map<Atelier, String> SHOP = new EnumMap<>(Atelier.class);
    private static final Map<Atelier, String> THEME = new EnumMap<>(Atelier.class);
    /** Ancien commercant « metier » -> atelier qui reprend sa boutique. */
    private static final Map<NpcTrades.Metier, Atelier> FROM_TRADE = new EnumMap<>(NpcTrades.Metier.class);

    static {
        shop(Atelier.SCIERIE, "Bucheron", "#6f8f3a", NpcTrades.Metier.BUCHERON);
        shop(Atelier.FONDERIE, "Mineur", "#8a8f99", NpcTrades.Metier.MINEUR);
        shop(Atelier.FORGE, "Forgeron", "#c0643a", NpcTrades.Metier.FORGERON);
        shop(Atelier.CUISINE, "Tavernier", "#c9a24a", NpcTrades.Metier.TAVERNIER);
        shop(Atelier.TANNERIE, "Eleveur", "#c99060", NpcTrades.Metier.ELEVEUR);
        shop(Atelier.SELLERIE, "Sellier", "#a0683a", null);
        shop(Atelier.TISSAGE, "Tisserand", "#d8c8a0", null);
        shop(Atelier.COUTURE, "Tailleur", "#b07ab0", null);
        shop(Atelier.CHARPENTE, "Menuisier", "#a8743a", NpcTrades.Metier.MENUISIER);
        shop(Atelier.MACONNERIE, "Macon", "#9a9a8a", null);
        shop(Atelier.FERRONNERIE, "Ferronnier", "#7f8fa0", null);
        shop(Atelier.EBENISTERIE, "Meubles", "#b07a4a", NpcTrades.Metier.MEUBLES);
        shop(Atelier.ALCHIMIE, "Alchimiste", "#9b59b6", NpcTrades.Metier.ALCHIMISTE);
        shop(Atelier.JARDIN, "Fermier", "#7fae4a", NpcTrades.Metier.FERMIER);
        shop(Atelier.PECHERIE, "Poissonnier", "#3f8fbf", NpcTrades.Metier.POISSONNIER);
        shop(Atelier.ARCANES, "Arcaniste", "#6f7fe0", null);
    }

    private static void shop(Atelier a, String name, String theme, NpcTrades.Metier from) {
        SHOP.put(a, name);
        THEME.put(a, theme);
        if (from != null) FROM_TRADE.put(from, a);
    }

    /** Atelier qui reprend ce metier de commercant, null s'il reste commercant (banquier, intendant...). */
    public static Atelier atelierFor(NpcTrades.Metier m) {
        return m != null ? FROM_TRADE.get(m) : null;
    }

    /** « ATELIER:FORGE:MAITRE » (rang null : « ATELIER:FORGE », rang tire de la graine). */
    public static String value(Atelier a, NpcTrades.Rang r) {
        return r == null ? a.value() : a.value() + ":" + r.name();
    }

    /** Rang de l'artisan : celui du poste, sinon tire de sa graine (Maitre plus rare), comme les anciens commercants. */
    static NpcTrades.Rang rang(GuardManager.Post p) {
        String[] parts = p.shop != null ? p.shop.split(":") : new String[0];
        if (parts.length > 2) try { return NpcTrades.Rang.valueOf(parts[2]); } catch (IllegalArgumentException ignored) { }
        int r = new Random(p.skinSeed ^ 0x5eedL).nextInt(20);
        return r < 10 ? NpcTrades.Rang.APPRENTI : r < 17 ? NpcTrades.Rang.COMPAGNON : NpcTrades.Rang.MAITRE;
    }

    /** « Maître armurier ». */
    static String title(GuardManager.Post p) {
        Atelier a = Atelier.of(p.shop);
        return a == null ? "Artisan" : rang(p).getLabel() + " " + a.npcTitle().toLowerCase();
    }

    /** BarterShop de l'artisan pour son rang. */
    static String shopOf(GuardManager.Post p) {
        Atelier a = Atelier.of(p.shop);
        return a == null ? null : "Eldanior_Metier_" + SHOP.get(a) + "_" + rang(p).asset;
    }

    /** Ce que l'artisan rachete (onglet Rachat de la boutique). */
    static ShopPage.Buys buys(Atelier a) {
        for (Map.Entry<NpcTrades.Metier, Atelier> e : FROM_TRADE.entrySet()) if (e.getValue() == a) return e.getKey().buys();
        return switch (a) {
            case SELLERIE -> prefixes("armures et sacs de cuir, cuirs, peaux et lanières",
                    "Armor_Leather_", "Ingredient_Leather", "Ingredient_Strap", "Ingredient_Hide", "Utility_Leather");
            case TISSAGE -> prefixes("fibres, coton, fils, rouleaux et chutes",
                    "Ingredient_Fibre", "Ingredient_Bolt_", "Ingredient_Fabric_Scrap", "Plant_Crop_Cotton", "Eldanior_Bobine_Fil");
            case COUTURE -> prefixes("tenues de tissu, toiles, laine et rouleaux", "Armor_Cloth_", "Cloth_", "Ingredient_Bolt_");
            case MACONNERIE -> prefixes("pierres, briques, argile et graviers", "Rock_", "Soil_");
            case FERRONNERIE -> prefixes("blocs de métal, lingots, minerais et ferraille", "Metal_", "Ingredient_Bar_", "Ore_", "Scrap_");
            case ARCANES -> new ShopPage.Buys("bâtons, baguettes, grimoires, cristaux, gemmes et essences", id ->
                    id.startsWith("Weapon_Staff_") || id.startsWith("Weapon_Wand_") || id.startsWith("Weapon_Spellbook_")
                            || id.startsWith("Ingredient_Crystal") || id.startsWith("Rock_Gem_") || id.contains("_Essence"));
            default -> new ShopPage.Buys("", id -> false);
        };
    }

    private static ShopPage.Buys prefixes(String label, String... prefixes) {
        return new ShopPage.Buys(label, id -> {
            for (String p : prefixes) if (id.startsWith(p)) return true;
            return false;
        });
    }

    /**
     * Atelier tenu par le PNJ de ce poste : celui de l'artisan, ou la Forge divine pour le forgeron legendaire (2026-12-08) ;
     * null s'il n'en tient pas.
     */
    public static Atelier atelierOf(GuardManager.Post p) {
        if (p == null) return null;
        if (p.type == GuardType.LEGENDAIRE) return Atelier.FORGE_DIVINE;
        return p.type == GuardType.ARTISAN ? Atelier.of(p.shop) : null;
    }

    /** L'artisan a-t-il une boutique ? */
    static boolean sells(GuardManager.Post p) {
        return p.type == GuardType.ARTISAN && Atelier.of(p.shop) != null;
    }

    /** Ouvre la boutique de l'artisan. Thread du monde. */
    static void open(GuardManager.Post p, Player player, PlayerRef pr, Ref<EntityStore> playerRef, Store<EntityStore> store) {
        Atelier a = Atelier.of(p.shop);
        if (a == null) return;
        try {
            player.getPageManager().openCustomPage(playerRef, store, new ShopPage(pr, shopOf(p),
                    GuardManager.nameplate(p) + " — boutique " + (a.title().startsWith("É") || a.title().startsWith("A") ? "d'" : "de ")
                            + a.title().toLowerCase(), THEME.get(a), buys(a)));
        } catch (Exception e) {
            EldaniorLogger.error("[Artisan] boutique " + p.id, e);
        }
    }

    /**
     * Conversion au chargement d'un poste de commercant « metier » (FORGERON...) en artisan : type et Post.shop a appliquer,
     * null si le poste reste tel quel. Rang : celui du poste, sinon celui que sa graine lui donnait.
     */
    static String[] convert(GuardType type, String shop, long skinSeed) {
        if (type != GuardType.COMMERCANT) return null;
        NpcTrades.Metier m = NpcTrades.of(shop);
        if (m == null) m = NpcTrades.Metier.values()[new Random(skinSeed).nextInt(NpcTrades.Metier.RANDOM)];   // comme NpcTrades.metier
        Atelier a = atelierFor(m);
        if (a == null) return null;
        NpcTrades.Rang r = null;
        String[] parts = shop != null ? shop.split(":") : new String[0];
        if (parts.length > 2) try { r = NpcTrades.Rang.valueOf(parts[2]); } catch (IllegalArgumentException ignored) { }
        if (r == null) {
            int k = new Random(skinSeed ^ 0x5eedL).nextInt(20);
            r = k < 10 ? NpcTrades.Rang.APPRENTI : k < 17 ? NpcTrades.Rang.COMPAGNON : NpcTrades.Rang.MAITRE;
        }
        return new String[]{GuardType.ARTISAN.name(), value(a, r)};
    }
}
