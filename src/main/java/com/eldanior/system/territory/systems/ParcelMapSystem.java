package com.eldanior.system.territory.systems;

import com.eldanior.system.territory.ParcelData;
import com.eldanior.system.territory.ParcelManager;
import com.eldanior.system.territory.ParcelType;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.math.vector.Transform;
import org.joml.Vector3d;
import com.hypixel.hytale.protocol.Color;
import com.hypixel.hytale.protocol.packets.worldmap.MapMarker;
import com.hypixel.hytale.protocol.packets.worldmap.TintComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.events.StartWorldEvent;
import com.hypixel.hytale.server.core.universe.world.worldmap.WorldMapManager;
import com.hypixel.hytale.server.core.universe.world.worldmap.markers.MapMarkerBuilder;
import com.hypixel.hytale.server.core.universe.world.worldmap.markers.MarkersCollector;

import java.util.*;

/**
 * Affiche les zones (Royaume, Territoire, Ville, Arene) sur la map native Hytale.
 *
 * Feature A : Marqueurs colores au centre de chaque zone
 * Feature B : Overlay colore applique lors de la generation des tuiles (wrapper IWorldMap)
 *
 * L'overlay est applique UNIQUEMENT lors de la generation des chunks (pas de post-processing).
 * Pour forcer un refresh apres modification de parcelles, utiliser refreshMap().
 */
public class ParcelMapSystem {

    private static final Set<ParcelType> MAP_TYPES = EnumSet.of(
            ParcelType.KINGDOM, ParcelType.GRAND_TERRITORY, ParcelType.TERRITORY, ParcelType.CITY, ParcelType.ARENA, ParcelType.FOREST
    );

    // ==================== REGISTRATION ====================

    public static void onWorldStart(StartWorldEvent event) {
        World world = event.getWorld();
        if (world == null) return;

        try {
            WorldMapManager mapManager = world.getWorldMapManager();
            if (mapManager == null) return;

            // Feature A : marqueurs colores
            mapManager.addMarkerProvider("eldanior_zones", new ZoneMarkerProvider());
            // 2026-11-19 : Boss Mondial et failles d'invasion, marques comme les failles des gobelins du jeu
            mapManager.addMarkerProvider("eldanior_events", new EventMarkerProvider());
            // 2026-12-02 : cibles suivies de chaque joueur (fleche sous la boussole), sur sa carte et dans sa boussole
            mapManager.addMarkerProvider("eldanior_suivi", new com.eldanior.system.tracking.TrackMarkers());

            // Feature B : overlay colore DESACTIVE pour le moment
            // L'overlay modifie les MapImage et cause des IndexOutOfRangeException cote client.
            // Les marqueurs (Feature A) fonctionnent correctement.
            // TODO: investiguer le format MapImage plus en detail avant de reactiver

            EldaniorLogger.info("[ParcelMap] Systeme de map installe pour monde: " + world.getName());
        } catch (Exception e) {
            EldaniorLogger.error("ParcelMapSystem.onWorldStart", e);
        }
    }

    // ==================== FEATURE A : MARKER PROVIDER ====================

    private static class ZoneMarkerProvider implements WorldMapManager.MarkerProvider {

        private long lastVersion = -1;
        private List<MapMarker> cachedMarkers = new ArrayList<>();

        @Override
        public void update(World world, Player player, MarkersCollector collector) {
            try {
                long currentVersion = ParcelManager.getVersion();
                if (currentVersion != lastVersion) {
                    rebuildMarkers();
                    lastVersion = currentVersion;
                }

                for (MapMarker marker : cachedMarkers) {
                    collector.addIgnoreViewDistance(marker);
                }
            } catch (Exception e) {
                EldaniorLogger.error("ZoneMarkerProvider.update", e);
            }
        }

        private void rebuildMarkers() {
            List<MapMarker> markers = new ArrayList<>();

            for (ParcelData parcel : ParcelManager.getAll()) {
                if (!MAP_TYPES.contains(parcel.getType())) continue;
                // territoires de l'empire Luo de nouveau marques sur la carte (retour du 2026-11-10 nuit : poses par la borne)

                double centerX = (parcel.getMinX() + parcel.getMaxX() + 1) / 2.0;
                double centerY = 100;
                double centerZ = (parcel.getMinZ() + parcel.getMaxZ() + 1) / 2.0;
                String borne = parcel.getBorne();                      // 2026-11-20 : le marqueur sur la borne (vrai centre de la zone)
                if (!borne.isEmpty()) {
                    String[] k = borne.split("\\|");
                    if (k.length == 4) try {
                        centerX = Integer.parseInt(k[1]) + 0.5; centerY = Integer.parseInt(k[2]); centerZ = Integer.parseInt(k[3]) + 0.5;
                    } catch (NumberFormatException ignored) { }
                }

                Color color = getMarkerColor(parcel.getType());
                boolean realm = parcel == com.eldanior.system.luo.LuoClanSystem.luoRealm(parcel);
                String label = parcel.getName() + " [" + (realm ? "Empire du Clan Luo" : parcel.getType().getLabel()) + "]";

                try {
                    Transform transform = new Transform(
                            new Vector3d(centerX, centerY, centerZ),
                            new com.hypixel.hytale.math.vector.Rotation3f(0, 0, 0)
                    );

                    MapMarkerBuilder builder = new MapMarkerBuilder(
                            "zone_" + parcel.getId(),
                            "Spawn.png",
                            transform
                    );

                    builder.withCustomName(label);
                    builder.withComponent(new TintComponent(color));
                    // 2026-11-19 (demande de l'utilisateur) : plus de marqueurs de zone dans la boussole, seulement sur la carte
                    builder.withCompassImage(EMPTY_COMPASS);

                    markers.add(builder.build());
                } catch (Exception e) {
                    EldaniorLogger.error("ZoneMarkerProvider.build " + parcel.getId(), e);
                }
            }

            cachedMarkers = markers;
            EldaniorLogger.info("[ParcelMap] Marqueurs reconstruits: " + markers.size() + " zones");
        }
    }

    /** Image transparente (scripts/territoire/gen_evenements.py) : le marqueur n'apparait pas dans la boussole. */
    static final String EMPTY_COMPASS = "Eldanior_Vide.png";

    /** Boss Mondial apparu et failles d'invasion ouvertes (icones de la faille des gobelins du jeu pour les failles). */
    private static class EventMarkerProvider implements WorldMapManager.MarkerProvider {
        @Override
        public void update(World world, Player player, MarkersCollector collector) {
            try {
                MapMarker boss = com.eldanior.system.boards.WorldBosses.marker(world.getName());
                if (boss != null) collector.addIgnoreViewDistance(boss);
                for (Object[] r : com.eldanior.system.failles.FailleManager.markers(world.getName())) {   // failles-donjons
                    MapMarkerBuilder b = new MapMarkerBuilder("eldanior_fd_" + r[0], (String) r[4],
                            new Transform(new Vector3d((int) r[1] + 0.5, (int) r[2], (int) r[3] + 0.5), new com.hypixel.hytale.math.vector.Rotation3f(0, 0, 0)));
                    b.withCustomName((String) r[6]);
                    b.withCompassImage((String) r[5]);
                    collector.addIgnoreViewDistance(b.build());
                }
                for (Object[] r : com.eldanior.system.territory.laws.Invasions.rifts()) {
                    if (!world.getName().equals(r[0])) continue;
                    MapMarkerBuilder b = new MapMarkerBuilder("eldanior_faille_" + r[2] + "_" + r[4], "GoblinBreach.png",
                            new Transform(new Vector3d((int) r[2] + 0.5, (int) r[3], (int) r[4] + 0.5), new com.hypixel.hytale.math.vector.Rotation3f(0, 0, 0)));
                    b.withCustomName("Faille d'invasion (" + r[1] + ")");
                    b.withCompassImage("GoblinBreachCompass.png");
                    collector.addIgnoreViewDistance(b.build());
                }
            } catch (Exception e) {
                EldaniorLogger.error("EventMarkerProvider.update", e);
            }
        }
    }

    // ==================== PIXEL OPERATIONS ====================

    // ==================== REFRESH MAP ====================

    /**
     * Rafraichit la map : purge les images serveur + envoie ClearWorldMap aux clients.
     * A appeler UNIQUEMENT depuis l'admin apres reset/modification de parcelles.
     */
    public static void refreshMap(World world) {
        // Retour du 2026-11-10 (nuit) : vider les images (clearImages + ClearWorldMap) gelait la carte du client a chaque
        // creation de territoire (il fallait se reconnecter) ; le dessin des zones sur les images est desactive (Feature B),
        // il n'y a donc rien a redessiner. Les marqueurs se reconstruisent seuls (ParcelManager.getVersion change a la sauvegarde).
        if (world == null) return;
        EldaniorLogger.info("[ParcelMap] Zones modifiees : marqueurs reconstruits a la prochaine mise a jour (" + world.getName() + ")");
    }

    // ==================== COULEURS ====================

    private static Color getMarkerColor(ParcelType type) {
        return switch (type) {
            case KINGDOM -> new Color((byte) 0xFF, (byte) 0xD7, (byte) 0x00);       // Or
            case GRAND_TERRITORY -> new Color((byte) 0x1E, (byte) 0x90, (byte) 0xFF); // Bleu vif
            case TERRITORY -> new Color((byte) 0x34, (byte) 0x98, (byte) 0xDB);     // Bleu clair
            case CITY -> new Color((byte) 0x2E, (byte) 0xCC, (byte) 0x71);          // Vert
            case ARENA -> new Color((byte) 0xE7, (byte) 0x4C, (byte) 0x3C);         // Rouge
            case FOREST -> new Color((byte) 0x1E, (byte) 0x8A, (byte) 0x3A);        // Vert sombre (2026-11-19, forets posees par borne)
            default -> new Color((byte) 0xFF, (byte) 0xFF, (byte) 0xFF);
        };
    }

}
