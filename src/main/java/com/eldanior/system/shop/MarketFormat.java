package com.eldanior.system.shop;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.gui.tabs.InventaireTab;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemQuality;
import com.hypixel.hytale.server.core.inventory.ItemStack;

import java.util.Locale;

/** Textes et couleurs des annonces du Marche / Marche noir (nom traduit, rarete, montant, anciennete). */
public final class MarketFormat {

    private MarketFormat() {}

    /** 12 500 or (espaces fines, comme la barre du haut). */
    public static String money(long v) {
        return number(v) + " or";
    }

    public static String number(long v) {
        return String.format(Locale.FRANCE, "%,d", v).replace(' ', ' ').replace(' ', ' ');
    }

    public static String itemName(ItemStack item) {
        try {
            var cfg = item.getItem();
            if (cfg != null) {
                String t = InventaireTab.translate(cfg.getTranslationKey());
                if (t != null) return t;
            }
        } catch (Exception e) { EldaniorLogger.error("MarketFormat", e); }
        return InventaireTab.formatItemName(item.getItemId());
    }

    /** « Épée en fer » ou « 12 × Lingot de fer ». */
    public static String itemLabel(ItemStack item) {
        return item.getQuantity() > 1 ? item.getQuantity() + " × " + itemName(item) : itemName(item);
    }

    private static ItemQuality quality(ItemStack item) {
        try {
            var cfg = item.getItem();
            var map = ItemQuality.getAssetMap();
            return cfg != null && map != null ? map.getAsset(cfg.getQualityIndex()) : null;
        } catch (Exception e) { return null; }
    }

    public static String rarity(ItemStack item) {
        ItemQuality q = quality(item);
        if (q == null) return "";
        String t = InventaireTab.translate(q.getLocalizationKey());
        return t != null ? t : InventaireTab.formatItemName(q.getId());
    }

    /** Rang de la rarete pour le tri : Commun &lt; Peu commun &lt; Rare &lt; Epique &lt; Unique &lt; Legendaire &lt; Divin. */
    public static int rank(ItemStack item) {
        ItemQuality q = quality(item);
        String id = q != null ? q.getId().toLowerCase(Locale.ROOT) : "";
        if (id.contains("divine")) return 6;
        if (id.contains("legendary")) return 5;
        if (id.contains("unique")) return 4;
        if (id.contains("epic")) return 3;
        if (id.contains("uncommon")) return 1;
        if (id.contains("rare")) return 2;
        return 0;
    }

    public static String color(ItemStack item) {
        return switch (rank(item)) {
            case 6 -> "#7eb8da";
            case 5 -> "#ffd700";
            case 4 -> "#e0574a";
            case 3 -> "#b065d6";
            case 2 -> "#4a9df0";
            case 1 -> "#5fc46a";
            default -> "#8899aa";
        };
    }

    /** « à l'instant », « il y a 12 min », « il y a 3 h », « il y a 2 j ». */
    public static String ago(long at) {
        long m = Math.max(0, (System.currentTimeMillis() - at) / 60_000L);
        if (m < 2) return "à l'instant";
        if (m < 60) return "il y a " + m + " min";
        if (m < 48 * 60) return "il y a " + m / 60 + " h";
        return "il y a " + m / (24 * 60) + " j";
    }
}
