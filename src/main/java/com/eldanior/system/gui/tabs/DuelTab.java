package com.eldanior.system.gui.tabs;


import java.util.*;

public class DuelTab {

    public static final int MAX_INVITE_SLOTS = 8;
    public static final int MAX_HISTORY_SLOTS = 10;
    private static final Map<UUID, List<String>> cachedPlayerNames = new java.util.concurrent.ConcurrentHashMap<>();

    /** Nettoyage memoire quand un joueur se deconnecte */
    public static void cleanupPlayer(UUID uuid) {
        cachedPlayerNames.remove(uuid);
    }
}
