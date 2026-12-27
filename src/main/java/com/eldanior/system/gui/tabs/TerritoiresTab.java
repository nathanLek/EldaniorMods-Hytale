package com.eldanior.system.gui.tabs;

import com.eldanior.system.territory.*;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.TaxConfig;

import java.util.*;

public class TerritoiresTab {

    public static final int MAX_TERR_SLOTS = 4;
    public static final int MAX_DETAIL_CHILDREN = 6;

    /** Per-player state for territory tab */
    private static final java.util.concurrent.ConcurrentHashMap<UUID, TerrState> playerStates = new java.util.concurrent.ConcurrentHashMap<>();

    private static TerrState getState(UUID uuid) {
        return playerStates.computeIfAbsent(uuid, _ -> new TerrState());
    }

    private static class TerrState {
        int terrPage = 0;
        List<ParcelData> allTerritories = new ArrayList<>();
    }

    // === PAGINATION ===

    public static boolean handlePrev(UUID uuid) {
        TerrState st = getState(uuid);
        if (st.terrPage > 0) { st.terrPage--; return true; }
        return false;
    }

    public static boolean handleNext(UUID uuid) {
        TerrState st = getState(uuid);
        int totalPages = Math.max(1, (int) Math.ceil((double) st.allTerritories.size() / MAX_TERR_SLOTS));
        if (st.terrPage < totalPages - 1) { st.terrPage++; return true; }
        return false;
    }

    // === HANDLERS ===

    /** Taux de levee de l'impot sur les zones filles (0 : la zone ne leve pas d'impot, une ville par exemple). */
    public static double collectionRate(ParcelData p) {
        return p == null || p.getType() == ParcelType.CITY ? 0 : TaxConfig.getCollectionRate(p.getType());
    }

    /**
     * Leve l'impot de la zone sur ses zones filles directes (une fois par semaine) ; rend le montant leve, -1 si impossible.
     * Partage par l'onglet Territoires et l'intendant (IntendantPage, 2026-11-18).
     */
    public static long collectTax(ParcelData p) {
        if (p == null) return -1;
        if (!p.canCollectTax()) return -1;

        // Impots : chaque niveau prend de ses enfants directs
        // Duc prend 40% des villes, Marquis prend 60% du Duc, Royaume prend 80% du Marquis
        // Sur ville 20000 : Duc prend 8000 → Marquis prend 4800 → Royaume prend 3840
        // Resultat final : Ville 12000, Duc 3200, Marquis 960, Royaume 3840
        // NON — on veut Royaume > Marquis > Duc > Ville
        // Duc prend 90% de la ville, Marquis 85% du Duc, Royaume 80% du Marquis
        // Ville 20000 → Duc prend 18000 (reste ville 2000) → Marquis prend 15300 (reste Duc 2700) → Royaume prend 12240 (reste Marquis 3060)
        // = Royaume 12240 > Marquis 3060 > Duc 2700 > Ville 2000 ✓
        if (p.getType() == ParcelType.CITY) return -1;

        double taxRate = TaxConfig.getCollectionRate(p.getType());

        if (taxRate <= 0) return -1;

        long totalCollected = 0;
        for (String childId : p.getChildIds()) {
            ParcelData child = ParcelManager.get(childId);
            if (child == null || child.getTreasury() <= 0) continue;
            long amount = (long) (child.getTreasury() * taxRate);
            child.addTreasury(-amount);
            totalCollected += amount;
        }
        p.addTreasury(totalCollected);
        p.setLastTaxCollection(System.currentTimeMillis());
        p.setLastTaxAmount(totalCollected);
        ParcelManager.save();
        return totalCollected;
    }

    /**
     * Rapatrie la moitie du tresor de la zone vers sa guilde, sinon sa famille (une fois par semaine) ; rend le montant verse,
     * 0 si impossible. Partage par l'onglet Territoires et l'intendant (IntendantPage, 2026-11-18).
     */
    public static long transferTreasury(ParcelData p) {
        if (p == null) return 0;
        if (!p.canTransferTreasury()) return 0;
        if (p.getTreasury() <= 0) return 0;

        long transferAmount = p.getTreasury() / 2; // 50%
        if (transferAmount <= 0) return 0;

        boolean transferred = false;

        // Guilde
        if (!p.getGuildId().isEmpty()) {
            try {
                com.eldanior.system.guild.Guild guild = com.eldanior.system.guild.GuildManager.get(p.getGuildId());
                if (guild != null) {
                    guild.addTreasury(transferAmount);
                    p.addTreasury(-transferAmount);
                    transferred = true;
                }
            } catch (Exception e) { EldaniorLogger.error("TerritoiresTab", e); }
        }

        // Famille
        if (!transferred && !p.getFamilyId().isEmpty()) {
            try {
                var runtimeData = com.eldanior.system.titles.nobility.family.FamilyManager.getRuntimeData(p.getFamilyId());
                if (runtimeData != null) {
                    runtimeData.addTreasury(transferAmount);
                    p.addTreasury(-transferAmount);
                    transferred = true;
                }
            } catch (Exception e) { EldaniorLogger.error("TerritoiresTab", e); }
        }

        if (transferred) {
            p.setLastTreasuryTransfer(System.currentTimeMillis());
            ParcelManager.save();
        }
        return transferred ? transferAmount : 0;
    }

    // === UTILS ===

    /** Nettoyage memoire quand un joueur se deconnecte */
    public static void cleanupPlayer(java.util.UUID uuid) {
        playerStates.remove(uuid);
    }
}
