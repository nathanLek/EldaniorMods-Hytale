package com.eldanior.system.config;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RateLimiter {

    private static final Map<String, Long> lastAction = new ConcurrentHashMap<>();

    public static boolean canExecute(UUID player, String action, long cooldownMs) {
        String key = player.toString() + ":" + action;
        long now = System.currentTimeMillis();
        Long prev = lastAction.putIfAbsent(key, now);
        if (prev == null) return true; // premiere action
        if (now - prev < cooldownMs) return false; // en cooldown
        return lastAction.replace(key, prev, now); // CAS atomique
    }

    /** Nettoyage au disconnect pour eviter les leaks */
    public static void cleanup(UUID player) {
        String prefix = player.toString() + ":";
        lastAction.keySet().removeIf(k -> k.startsWith(prefix));
    }
}