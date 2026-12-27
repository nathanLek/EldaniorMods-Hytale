package com.eldanior.system.util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Cadence d'un systeme qui tourne a chaque tick pour chaque joueur : « toutes les N ticks », PAR JOUEUR.
 *
 * Remplace le motif {@code if (index == 0) tick++; if (tick % N != 0) return;} (2026-12-15). Ce compteur avancait une
 * fois par groupe d'entites (archetype chunk), pas une fois par tick : deux joueurs aux composants differents sont dans
 * deux groupes, le compteur avance de 2 par tick et l'un des deux ne voit que des valeurs impaires. Avec % 6 ou % 10,
 * son HUD (profil, cible, notifications...) n'etait plus jamais rafraichi.
 */
public final class TickGate {

    /** Duree d'un tick du monde (20 par seconde). */
    private static final long TICK_MS = 50;

    private final long periodMs;
    private final Map<Ref<EntityStore>, Long> last = Collections.synchronizedMap(new WeakHashMap<>());
    private volatile long lastGlobal;

    /** @param ticks periode en ticks du monde (une demi-periode de tick de marge, pour ne pas sauter un passage) */
    public TickGate(int ticks) {
        this.periodMs = Math.max(1, ticks * TICK_MS - TICK_MS / 2);
    }

    /** Vrai une fois par periode pour ce joueur. */
    public boolean due(Ref<EntityStore> ref) {
        long now = System.currentTimeMillis();
        Long t = last.get(ref);
        if (t != null && now - t < periodMs) return false;
        last.put(ref, now);
        return true;
    }

    /** Vrai une fois par periode pour tout le systeme (travail commun a tous les joueurs). */
    public boolean dueGlobal() {
        long now = System.currentTimeMillis();
        if (now - lastGlobal < periodMs) return false;
        lastGlobal = now;
        return true;
    }

    /**
     * Vrai une fois toutes les {@code seconds} pour cette entite, SANS ETAT (2026-12-23) : tick du monde decale par l'index
     * de l'entite. Chaque monde a son propre compteur (failles, instances) et la charge est etalee sur la periode au lieu de
     * tomber sur un seul tick. Pour les systemes qui parcourent tous les PNJ ou tous les joueurs ; remplace le motif
     * {@code if (index == 0) timer += dt} (meme defaut que ci-dessus : une fois par archetype chunk, pas par tick).
     */
    public static boolean every(Store<EntityStore> store, Ref<EntityStore> ref, float seconds) {
        return everyTicks(store, ref, Math.round(seconds * store.getExternalData().getWorld().getTps()));
    }

    /** Comme {@link #every}, en ticks du monde. */
    public static boolean everyTicks(Store<EntityStore> store, Ref<EntityStore> ref, int ticks) {
        if (ticks <= 1) return true;
        World w = store.getExternalData().getWorld();
        return Math.floorMod(w.getTick() + ref.getIndex(), ticks) == 0;
    }
}
