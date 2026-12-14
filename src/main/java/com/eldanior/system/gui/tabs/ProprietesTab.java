package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.territory.*;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;

import java.util.*;

public class ProprietesTab {

    public static final int MAX_OWNED_SLOTS = 8;
    public static final int MAX_AVAILABLE_SLOTS = 5;
    public static final int MAX_DETAIL_MEMBERS = 6;
    public static final int MAX_INVITE_SLOTS = 4;
    public static final int MAX_CITY_SLOTS = 5;

    /** Per-player state for proprietes tab */
    private static final java.util.concurrent.ConcurrentHashMap<UUID, PropState> playerStates = new java.util.concurrent.ConcurrentHashMap<>();

    private static PropState getState(UUID uuid) {
        return playerStates.computeIfAbsent(uuid, k -> new PropState());
    }

    private static class PropState {
        final List<String> cachedOwnedIds = new ArrayList<>();
        final List<String> cachedAvailableIds = new ArrayList<>();
        final List<String> cachedCityIds = new ArrayList<>();
        final List<String> cachedInviteNames = new ArrayList<>();
        int selectedIndex = -1;
        String selectedParcelId = null;
        int ownedPage = 0;
        int availablePage = 0;
        List<ParcelData> allOwned = new ArrayList<>();
        List<ParcelData> allAvailable = new ArrayList<>();
    }

    // === PAGINATION ===

    // === HANDLERS ===

    public static boolean handleSelect(int index, UUID uuid) {
        PropState st = getState(uuid);
        if (index < 0 || index >= st.cachedOwnedIds.size()) return false;
        String id = st.cachedOwnedIds.get(index);
        if (id == null || id.isEmpty()) return false;

        if (st.selectedIndex == index) {
            st.selectedIndex = -1;
            st.selectedParcelId = null;
        } else {
            st.selectedIndex = index;
            st.selectedParcelId = id;
        }
        return true;
    }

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
                System.out.println("[Economy] " + netAmount + " Or -> Tresorerie Ville " + city.getName() + " (" + reason + ")");
            } else {
                // Pas de ville, chercher territoire ou royaume
                ParcelData parent = parcel.getParentId() != null ? ParcelManager.get(parcel.getParentId()) : null;
                if (parent != null) {
                    parent.addTreasury(netAmount);
                    System.out.println("[Economy] " + netAmount + " Or -> Tresorerie " + parent.getName() + " (" + reason + ")");
                }
            }
            ParcelManager.save();
        }
    }

    /** Nettoyage memoire quand un joueur se deconnecte */
    public static void cleanupPlayer(java.util.UUID uuid) {
        playerStates.remove(uuid);
    }
}
