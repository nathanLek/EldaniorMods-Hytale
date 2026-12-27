package com.eldanior.system.shop;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.server.core.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class ShopManager {

    private static final List<ShopListing> listings = new CopyOnWriteArrayList<>();
    private static final List<ShopListing> blackMarketListings = new CopyOnWriteArrayList<>();

    // Gains en attente pour les vendeurs deconnectes (UUID -> total or a recevoir)
    private static final Map<UUID, Long> pendingEarnings = new ConcurrentHashMap<>();

    public static void init() {
        listings.clear();
        blackMarketListings.clear();
        pendingEarnings.clear();
        EldaniorLogger.info("Systeme de Shop initialise.");
    }

    public static void addListing(UUID sellerUUID, String sellerName, ItemStack item, long price) {
        listings.add(new ShopListing(sellerUUID, sellerName, item, price));
    }

    /** Annonce relue du disque, avec sa date de mise en vente (0 = inconnue : maintenant). */
    public static void loadListing(UUID sellerUUID, String sellerName, ItemStack item, long price, long timestamp, boolean blackMarket) {
        (blackMarket ? blackMarketListings : listings).add(new ShopListing(sellerUUID, sellerName, item, price,
                timestamp > 0 ? timestamp : System.currentTimeMillis()));
    }

    public static List<ShopListing> getListings() {
        return Collections.unmodifiableList(listings);
    }

    /**
     * Retrait atomique d'une annonce precise (marche refait en cartes, 2026-12-02) : la carte cliquee garde l'objet
     * annonce, plus besoin d'un index qui glisse quand une autre annonce part. false si elle n'est plus en vente.
     */
    public static boolean take(ShopListing listing, boolean blackMarket) {
        if (listing == null) return false;
        List<ShopListing> list = blackMarket ? blackMarketListings : listings;
        synchronized (ShopManager.class) {
            for (int i = 0; i < list.size(); i++)
                if (list.get(i) == listing) { list.remove(i); return true; }
        }
        return false;
    }

    /** Remet une annonce retiree (achat ou retrait rate) en gardant sa date de mise en vente. */
    public static void restore(ShopListing listing, boolean blackMarket) {
        if (listing != null) (blackMarket ? blackMarketListings : listings).add(listing);
    }

    public static final int MAX_LISTINGS_PER_PLAYER = 3;

    // ==================== BLACK MARKET ====================

    public static void addBlackMarketListing(UUID sellerUUID, String sellerName, ItemStack item, long price) {
        blackMarketListings.add(new ShopListing(sellerUUID, sellerName, item, price));
    }

    public static List<ShopListing> getBlackMarketListings() { return Collections.unmodifiableList(blackMarketListings); }

    public static int getBlackMarketPlayerListingCount(UUID playerUUID) {
        int count = 0;
        for (ShopListing listing : blackMarketListings) {
            if (listing.getSellerUUID().equals(playerUUID)) count++;
        }
        return count;
    }

    // ==================== COMMON ====================

    public static int getPlayerListingCount(UUID playerUUID) {
        int count = 0;
        for (ShopListing listing : listings) {
            if (listing.getSellerUUID().equals(playerUUID)) count++;
        }
        return count;
    }

    // Gains en attente
    public static void addPendingEarnings(UUID sellerUUID, long amount) {
        pendingEarnings.merge(sellerUUID, amount, (a, b) -> { long s = a + b; return (s < a) ? Long.MAX_VALUE : s; });
    }

    public static Map<UUID, Long> getPendingEarningsMap() {
        return pendingEarnings;
    }

    public static long collectPendingEarnings(UUID playerUUID) {
        Long amount = pendingEarnings.remove(playerUUID);
        return amount != null ? amount : 0;
    }

    public static class ShopListing {
        private final UUID sellerUUID;
        private final String sellerName;
        private final ItemStack item;
        private final long price;
        private final long timestamp;

        public ShopListing(UUID sellerUUID, String sellerName, ItemStack item, long price) {
            this(sellerUUID, sellerName, item, price, System.currentTimeMillis());
        }

        public ShopListing(UUID sellerUUID, String sellerName, ItemStack item, long price, long timestamp) {
            this.sellerUUID = sellerUUID;
            this.sellerName = sellerName;
            this.item = item;
            this.price = price;
            this.timestamp = timestamp;
        }

        public UUID getSellerUUID() { return sellerUUID; }
        public String getSellerName() { return sellerName; }
        public ItemStack getItem() { return item; }
        public long getPrice() { return price; }
        public long getTimestamp() { return timestamp; }
    }
}
