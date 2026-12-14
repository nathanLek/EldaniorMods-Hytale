package com.eldanior.system.shop;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.economy.TransactionLogger;
import com.eldanior.system.persistence.PersistenceManager;
import com.eldanior.system.shop.ShopManager.ShopListing;
import com.eldanior.system.social.Outcome;
import com.eldanior.system.territory.ParcelData;
import com.eldanior.system.territory.ParcelEconomyManager;
import com.eldanior.system.territory.ParcelManager;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.UUID;
import com.eldanior.system.util.Players;
import com.eldanior.system.util.Inv;

/**
 * Achat et retrait d'une annonce du Marche ou du Marche noir (regles des anciens ShopTab / BlackMarketTab, 2026-12-02).
 *
 * Marche : interdit aux criminels, taxe du commerce (ParcelEconomyManager.TAX_RATE) versee a la zone de l'acheteur, le
 * vendeur recoit le net. Marche noir : aucune taxe. Les deux : l'annonce est retiree de facon atomique AVANT de donner
 * l'objet (anti-duplication, ELD-140), remise telle quelle (meme date) si l'objet ne rentre pas ; gains du vendeur hors
 * ligne en attente (ShopManager.addPendingEarnings). Sauvegarde immediate (BUGS-12).
 *
 * Le resultat revient en {@link Outcome} : la vue (gui/tabs/MarketView) l'affiche sur le panneau.
 */
public final class MarketTrade {

    private MarketTrade() {}

    private static String name(boolean black) { return black ? "Marché noir" : "Marché"; }

    public static Outcome buy(ShopListing listing, boolean black, UUID me, Ref<EntityStore> ref, Store<EntityStore> store) {
        Player buyer = store.getComponent(ref, Player.getComponentType());
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (buyer == null || data == null || me == null || listing == null) return Outcome.no("Action impossible.");
        if (me.equals(listing.getSellerUUID())) return Outcome.no("C'est votre propre annonce.");
        if (!black && data.isPK()) return Outcome.no("Les criminels n'ont pas accès au Marché : passez par le Marché noir.");
        long price = listing.getPrice();
        if (data.getMoney() < price) return Outcome.no("Pas assez d'or : il vous manque " + MarketFormat.money(price - data.getMoney()) + ".");

        if (!ShopManager.take(listing, black)) return Outcome.no("Trop tard : cet objet n'est plus en vente.");
        var added = Inv.of(buyer).getCombinedHotbarFirst().addItemStack(listing.getItem());
        if (!added.succeeded()) {
            ShopManager.restore(listing, black);
            return Outcome.no("Inventaire plein : faites de la place puis réessayez.");
        }
        data.removeMoney(price);
        store.putComponent(ref, type, data);

        long net = price, tax = 0;
        if (!black) {
            long[] t = ParcelEconomyManager.calculateTax(price);
            net = t[0];
            tax = t[1];
            if (tax > 0) {
                try {
                    var tr = store.getComponent(ref, TransformComponent.getComponentType());
                    if (tr != null && buyer.getWorld() != null) {
                        ParcelData parcel = ParcelManager.getParcelAt(buyer.getWorld().getName(),
                                tr.getPosition().x, tr.getPosition().y, tr.getPosition().z);
                        if (parcel != null) ParcelEconomyManager.distributeTax(parcel.getId(), tax);
                    }
                } catch (Exception e) { EldaniorLogger.error("MarketTrade", e); }
            }
        }

        String item = MarketFormat.itemLabel(listing.getItem());
        String buyerName = Players.name(buyer);
        PlayerRef sellerRef = Universe.get().getPlayer(listing.getSellerUUID());
        boolean paid = false;
        if (sellerRef != null) {
            try {
                var sRef = sellerRef.getReference();
                if (sRef != null && sRef.isValid()) {
                    var sStore = sRef.getStore();
                    PlayerLevelData sData = sStore.getComponent(sRef, type);
                    if (sData != null) {
                        sData.addMoney(net);
                        sStore.putComponent(sRef, type, sData);
                        paid = true;
                        sellerRef.sendMessage(Message.raw(buyerName + " a acheté " + item + " (" + name(black) + ") : +"
                                + MarketFormat.money(net) + (tax > 0 ? " (taxe " + MarketFormat.money(tax) + ")" : "") + ".").color("#8ff0a4"));
                    }
                }
            } catch (Exception e) { EldaniorLogger.error("MarketTrade", e); }
        }
        if (!paid) ShopManager.addPendingEarnings(listing.getSellerUUID(), net);

        if (!black) TransactionLogger.logShopBuy(buyerName, listing.getSellerName(),
                listing.getItem().getItemId(), listing.getItem().getQuantity(), price, tax);
        save();
        return Outcome.yes(item + " acheté pour " + MarketFormat.money(price) + (tax > 0 ? " (dont " + MarketFormat.money(tax) + " de taxe)" : "") + ".");
    }

    public static Outcome cancel(ShopListing listing, boolean black, UUID me, Ref<EntityStore> ref, Store<EntityStore> store) {
        Player player = store.getComponent(ref, Player.getComponentType());
        if (player == null || me == null || listing == null) return Outcome.no("Action impossible.");
        boolean owner = me.equals(listing.getSellerUUID());
        boolean admin = Players.can(player, EldaniorLogger.ADMIN_PERMISSION);
        if (!owner && !admin) return Outcome.no("Ce n'est pas votre annonce.");
        String item = MarketFormat.itemLabel(listing.getItem());

        if (owner) {
            if (!ShopManager.take(listing, black)) return Outcome.no("Cette annonce n'est plus en vente.");
            var added = Inv.of(player).getCombinedHotbarFirst().addItemStack(listing.getItem());
            if (!added.succeeded()) {
                ShopManager.restore(listing, black);
                return Outcome.no("Inventaire plein : faites de la place puis réessayez.");
            }
            if (!black) TransactionLogger.logShopCancel(Players.name(player),
                    listing.getItem().getItemId(), listing.getItem().getQuantity(), listing.getPrice(), false);
            save();
            return Outcome.yes("Annonce retirée : " + item + " est revenu dans votre inventaire.");
        }

        // admin : l'objet retourne au vendeur, qui doit etre en ligne (sinon il serait perdu)
        PlayerRef sellerRef = Universe.get().getPlayer(listing.getSellerUUID());
        var sRef = sellerRef != null ? sellerRef.getReference() : null;
        Player seller = sRef != null && sRef.isValid() ? sRef.getStore().getComponent(sRef, Player.getComponentType()) : null;
        if (seller == null) return Outcome.no(listing.getSellerName() + " est hors ligne : son objet ne peut pas lui être rendu.");
        if (!ShopManager.take(listing, black)) return Outcome.no("Cette annonce n'est plus en vente.");
        var added = Inv.of(seller).getCombinedHotbarFirst().addItemStack(listing.getItem());
        if (!added.succeeded()) {
            ShopManager.restore(listing, black);
            return Outcome.no("L'inventaire de " + listing.getSellerName() + " est plein.");
        }
        sellerRef.sendMessage(Message.raw("Un admin a retiré votre annonce du " + name(black) + " : " + item + " vous est rendu.").color("#ffd27a"));
        if (!black) TransactionLogger.logShopCancel(Players.name(player),
                listing.getItem().getItemId(), listing.getItem().getQuantity(), listing.getPrice(), true);
        save();
        return Outcome.yes("Annonce de " + listing.getSellerName() + " retirée (admin).");
    }

    private static void save() {
        try { PersistenceManager.saveShop(); } catch (Exception e) { EldaniorLogger.error("MarketTrade", e); }
    }
}
