package com.eldanior.system.util;

import com.hypixel.hytale.math.vector.Transform;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.spawn.GlobalSpawnProvider;
import com.hypixel.hytale.server.core.universe.world.spawn.ISpawnProvider;

import java.util.UUID;

/**
 * Point d'apparition d'un monde, sans ISpawnProvider.getSpawnPoints() (deprecie, serveur 0.8.1). Le point global
 * directement ; sinon celui du fournisseur s'il est deja connu (getSpawnPointAsync deja termine), sans jamais bloquer
 * le fil du monde. Null s'il n'est pas disponible.
 */
public final class Spawns {

    private static final UUID NIL = new UUID(0, 0);

    private Spawns() {
    }

    /** Point d'apparition de ce monde pour ce joueur (uuid peut etre null). */
    public static Transform point(World world, UUID uuid) {
        if (world == null) return null;
        try {
            ISpawnProvider sp = world.getWorldConfig().getSpawnProvider();
            if (sp == null) return null;
            if (sp instanceof GlobalSpawnProvider g) return g.getGlobalSpawnPoint();
            return sp.getSpawnPointAsync(world, uuid != null ? uuid : NIL).getNow(null);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
