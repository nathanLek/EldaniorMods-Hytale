package com.eldanior.system.gui;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Donnees des joueurs pour la fenetre d'administration, quel que soit leur monde (2026-12-26).
 *
 * Le moteur refuse de lire un joueur depuis un autre thread que celui de son monde (Store.assertThread) : un joueur dans un
 * donjon de faille ou une instance s'affichait « Donnees indisponibles » et aucun geste ne marchait sur lui. Ici, ses donnees
 * sont relevees sur le thread de SON monde (refresh), gardees pour l'affichage, et les gestes y sont executes (AdminScreen).
 */
final class AdminPlayers {

    private AdminPlayers() {}

    /** Derniere fiche relevee des joueurs des autres mondes (affichage seulement). */
    private static final Map<UUID, PlayerLevelData> REMOTE = new ConcurrentHashMap<>();

    static World world(PlayerRef pr) {
        Ref<EntityStore> r = pr != null ? pr.getReference() : null;
        return r != null && r.isValid() ? r.getStore().getExternalData().getWorld() : null;
    }

    /** Vrai si le joueur est dans le monde du thread courant (lecture et ecriture directes). */
    static boolean local(PlayerRef pr) {
        World w = world(pr);
        return w != null && w.isInThread();
    }

    /** Lance task sur le thread de ce monde ; faux si le monde se ferme (World.execute leve alors une exception). */
    static boolean post(World w, Runnable task) {
        if (w == null) return false;
        try {
            w.execute(task);
            return true;
        } catch (RuntimeException e) {                                      // instance ou donjon en cours de fermeture
            return false;
        }
    }

    /** Fiche du joueur ; autre monde : la derniere relevee (null si refresh n'est pas encore passe). */
    static PlayerLevelData data(PlayerRef pr) {
        try {
            if (pr == null) return null;
            if (!local(pr)) return world(pr) != null ? REMOTE.get(pr.getUuid()) : null;
            Ref<EntityStore> r = pr.getReference();
            return r == null || !r.isValid() ? null : r.getStore().getComponent(r, EldaniorSystem.get().getPlayerLevelDataType());
        } catch (Exception e) {
            return null;
        }
    }

    /** Releve les joueurs des autres mondes ; done est lance une fois tous releves (jamais s'il n'y en a pas). */
    static void refresh(Runnable done) {
        REMOTE.keySet().removeIf(id -> Universe.get().getPlayer(id) == null);
        var others = Universe.get().getPlayers().stream().filter(p -> world(p) != null && !local(p)).toList();
        if (others.isEmpty()) return;
        AtomicInteger left = new AtomicInteger(others.size());
        for (PlayerRef pr : others) {
            boolean posted = post(world(pr), () -> {
                try {
                    Ref<EntityStore> r = pr.getReference();
                    if (r != null && r.isValid() && local(pr)) {
                        PlayerLevelData d = r.getStore().getComponent(r, EldaniorSystem.get().getPlayerLevelDataType());
                        if (d != null) REMOTE.put(pr.getUuid(), d);
                    }
                } catch (Exception e) {
                    EldaniorLogger.error("[Admin] releve de " + pr.getUsername(), e);
                }
                if (left.decrementAndGet() == 0) done.run();
            });
            if (!posted && left.decrementAndGet() == 0) done.run();         // parti ou monde ferme entre-temps
        }
    }
}
