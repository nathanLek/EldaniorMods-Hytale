package com.eldanior.system.tracking;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.math.vector.Transform;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.worldmap.WorldMapManager;
import com.hypixel.hytale.server.core.universe.world.worldmap.markers.MapMarkerBuilder;
import com.hypixel.hytale.server.core.universe.world.worldmap.markers.MarkersCollector;
import org.joml.Vector3d;

import java.util.List;
import com.eldanior.system.util.Players;

/**
 * Cibles suivies sur la carte et dans la boussole du jeu (2026-12-02) : le moteur appelle update() pour CHAQUE joueur, on n'y
 * met que ses propres cibles ({@link TrackHud#targetsOf}). Icone par type (TrackKind), aussi image de boussole. Enregistre
 * par territory/systems/ParcelMapSystem.onWorldStart.
 */
public final class TrackMarkers implements WorldMapManager.MarkerProvider {

    @Override
    public void update(World world, Player player, MarkersCollector collector) {
        try {
            // appele par le fil de la carte, pas celui du monde : Players.uuid(Player) lit un composant (refuse hors du fil, null)
            // et TrackHud.targetsOf(null) plantait 10 fois par seconde (2026-12-14). Le PlayerRef porte l'UUID sans lire le store.
            var pr = Players.ref(player);
            if (pr == null || pr.getUuid() == null) return;
            List<TrackTarget> targets = TrackHud.targetsOf(pr.getUuid());
            for (TrackTarget t : targets) {
                if (!world.getName().equals(t.world()) || t.pos() == null) continue;
                MapMarkerBuilder b = new MapMarkerBuilder("eldanior_suivi_" + t.id(), t.kind().image(),
                        new Transform(new Vector3d(t.pos()), new Rotation3f(0, 0, 0)));
                if (t.label() != null) b.withCustomName(t.label());
                b.withCompassImage(t.kind().image());
                collector.addIgnoreViewDistance(b.build());
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Suivi] marqueurs", e);
        }
    }
}
