package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.territory.*;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;


public class ProprietesTab {

    public static final int MAX_OWNED_SLOTS = 8;
    public static final int MAX_AVAILABLE_SLOTS = 5;
    public static final int MAX_DETAIL_MEMBERS = 6;
    public static final int MAX_INVITE_SLOTS = 4;
    public static final int MAX_CITY_SLOTS = 5;

    // === PAGINATION ===

    // === HANDLERS ===

    /**
     * Envoie le montant net au proprio joueur, ou a la ville si pas de proprio joueur.
     */
    public static void payOwnerOrCity(ParcelData parcel, long netAmount, String reason) {
        if (netAmount <= 0) return;

        if (parcel.getOwnerUUID() != null) {
            // Proprio joueur recoit l'argent
            try {
                PlayerRef ownerRef = Universe.get().getPlayer(parcel.getOwnerUUID());
                if (ownerRef != null) {
                    var ownerEntRef = ownerRef.getReference();
                    if (ownerEntRef != null) {
                        PlayerLevelData ownerData = ownerEntRef.getStore().getComponent(ownerEntRef, EldaniorSystem.get().getPlayerLevelDataType());
                        if (ownerData != null) {
                            ownerData.addMoney(netAmount);
                            ownerEntRef.getStore().putComponent(ownerEntRef, EldaniorSystem.get().getPlayerLevelDataType(), ownerData);
                        }
                    }
                    ownerRef.sendMessage(com.hypixel.hytale.server.core.Message.raw(
                            "+" + netAmount + " Or (" + reason + ")"));
                }
            } catch (Exception e) { EldaniorLogger.error("ProprietesTab", e); }
        } else {
            // Pas de proprio joueur -> l'argent va dans la tresorerie de la ville parente
            ParcelData city = ParcelEconomyManager.findParentOfType(parcel, ParcelType.CITY);
            if (city != null) {
                city.addTreasury(netAmount);
                EldaniorLogger.info("[Economy] " + netAmount + " Or -> Tresorerie Ville " + city.getName() + " (" + reason + ")");
            } else {
                // Pas de ville, chercher territoire ou royaume
                ParcelData parent = parcel.getParentId() != null ? ParcelManager.get(parcel.getParentId()) : null;
                if (parent != null) {
                    parent.addTreasury(netAmount);
                    EldaniorLogger.info("[Economy] " + netAmount + " Or -> Tresorerie " + parent.getName() + " (" + reason + ")");
                }
            }
            ParcelManager.save();
        }
    }
}
