package com.eldanior.system.territory.hub;

import com.eldanior.system.accueil.Intro;
import com.eldanior.system.accueil.Welcome;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.territory.ParcelData;
import com.eldanior.system.territory.ParcelManager;
import com.eldanior.system.territory.ParcelType;
import com.eldanior.system.util.WorldBlockUtil;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

/**
 * Hub de la premiere connexion (2026-12-08, demande de l'utilisateur : « un nouveau territoire HUB avec un spawn pour la premiere
 * connexion, impossible d'en sortir (memes barrieres que le royaume), le seul moyen est de prendre un portail qui mene au spawn du
 * monde »). Il accueille le Guide, le tutoriel et leurs PNJ.
 *
 *  - Zone : ParcelType.HUB, posee par la borne de territoire (un seul Hub), protegee comme les autres zones de borne.
 *  - Spawn : le point d'arrivee de l'accueil (accueil.Intro, devant la statue des classes) ; /es hub spawn le pose.
 *  - Enfermement : un joueur dont la fiche dit HubDone = false (fiche neuve, bouton admin « Premiere connexion ») et qui a fini
 *    son choix de classe est renvoye au spawn s'il se retrouve hors du Hub (chute, mort, glitch) ; le mur du royaume
 *    (KingdomBarrierSystem, /es hub barriere on) l'arrete physiquement au bord. Les anciennes fiches valent HubDone = true.
 *  - Portail (refait le 2026-12-09, « juste 1 bloc qui fasse apparaitre un portail ») : UN bloc Eldanior_Portail_Hub pose par
 *    l'admin = plateforme du portail de donjon du jeu + sa particule a l'echelle x3 (scripts/portail/gen_portail_hub.py).
 *    Entrer dans le portail (PORTAL_RADIUS autour du bloc, jusqu'a PORTAL_HEIGHT au-dessus) = sortie vers le point
 *    d'apparition du monde (« la sortie est automatiquement le /spawn du monde », 2026-12-09) et HubDone = true. Pas de retour
 *    au Hub pour les joueurs (decision du 2026-12-08) : seul un admin peut renvoyer quelqu'un (/es hub renvoyer).
 */
public final class Hub {

    private Hub() {}

    public static final String PORTAL = "Eldanior_Portail_Hub";
    /** Zone du portail (particule x3, ~6 de large et ~9 de haut) : distance horizontale au centre du bloc, hauteur au-dessus. */
    static final double PORTAL_RADIUS = 2.5;
    static final int PORTAL_HEIGHT = 10;
    /** Marge sous le Hub avant de considerer qu'un joueur en est sorti (marches, sol creuse). */
    private static final int BELOW = 4;

    // ==================== ZONE ====================

    /** Le Hub (le premier s'il y en avait plusieurs), ou null. */
    public static ParcelData zone() {
        List<ParcelData> hubs = ParcelManager.getByType(ParcelType.HUB);
        return hubs.isEmpty() ? null : hubs.get(0);
    }

    /**
     * Dans le Hub : meme monde, colonne dans son rectangle (celui du mur, meme pour une zone en cylindre), pas plus de BELOW blocs
     * sous son plancher ; pas de plafond (le mur monte jusqu'au ciel).
     */
    public static boolean inside(ParcelData hub, String world, Vector3d pos) {
        if (hub == null || world == null || !world.equals(hub.getWorld())) return false;
        return pos.x >= hub.getMinX() && pos.x < hub.getMaxX() + 1 && pos.z >= hub.getMinZ() && pos.z < hub.getMaxZ() + 1
                && pos.y >= hub.getMinY() - BELOW;
    }

    /**
     * Pres du Hub : meme monde, a moins de margin blocs (horizontalement) de son rectangle. Pour tenir les failles, invasions et
     * Boss Mondiaux a l'ecart du Hub (2026-12-09, « pas de faille de goblin ou donjon dans le Hub »).
     */
    public static boolean near(String world, double x, double z, double margin) {
        ParcelData hub = zone();
        if (hub == null || world == null || !world.equals(hub.getWorld())) return false;
        double dx = Math.max(Math.max(hub.getMinX() - x, 0), x - (hub.getMaxX() + 1));
        double dz = Math.max(Math.max(hub.getMinZ() - z, 0), z - (hub.getMaxZ() + 1));
        return Math.hypot(dx, dz) <= margin;
    }

    /** true si ce joueur doit rester dans le Hub : pas encore passe par le portail, et un Hub avec son spawn existe. */
    public static boolean confines(PlayerLevelData d) {
        return d != null && !d.isHubDone() && zone() != null && Intro.hasPoint();
    }

    /** Joueur dans le portail : un bloc PORTAL a moins de PORTAL_RADIUS (horizontal), au plus PORTAL_HEIGHT sous ses pieds. */
    static boolean inPortal(World world, Vector3d pos) {
        int r = (int) Math.ceil(PORTAL_RADIUS);
        int px = (int) Math.floor(pos.x), py = (int) Math.floor(pos.y), pz = (int) Math.floor(pos.z);
        for (int y = py - PORTAL_HEIGHT; y <= py + 1; y++)
            for (int x = px - r; x <= px + r; x++)
                for (int z = pz - r; z <= pz + r; z++) {
                    double dx = x + 0.5 - pos.x, dz = z + 0.5 - pos.z;
                    if (dx * dx + dz * dz > PORTAL_RADIUS * PORTAL_RADIUS) continue;
                    BlockType t = WorldBlockUtil.getBlockType(world, x, y, z);
                    if (t != null && PORTAL.equals(t.getId())) return true;
                }
        return false;
    }

    // ==================== SPAWN ET SORTIE ====================

    /** Retour au spawn du Hub (point d'arrivee de l'accueil), ou null. */
    static Teleport spawnTeleport(World here) {
        return Intro.pointTeleport(here);
    }

    // ==================== LIEUX DU TUTORIEL (2026-12-09) ====================

    /**
     * Lieux du Hub que le tutoriel fait visiter (quete Tutoriel du Guide, quest.chapitres.TutorielHub) : la mine, la foret,
     * l'arene. Poses par un admin (/es hub lieu mine[:rayon]) a sa position ; on les « visite » en entrant dans leur rayon.
     */
    public enum Lieu {
        MINE("mine", "la mine"), FORET("foret", "la forêt"), ARENE("arene", "l'arène");

        public final String key, label;
        Lieu(String key, String label) { this.key = key; this.label = label; }

        public static Lieu of(String key) {
            for (Lieu l : values()) if (l.key.equalsIgnoreCase(key)) return l;
            return null;
        }
    }

    /** Un lieu pose : monde, centre, rayon (blocs). */
    public record Place(String world, double x, double y, double z, double radius) {
        public Vector3d pos() { return new Vector3d(x, y, z); }
        public boolean contains(String w, Vector3d p) {
            return world.equals(w) && p.distance(x, y, z) <= radius;
        }
    }

    private static final java.util.Map<Lieu, Place> PLACES = new java.util.concurrent.ConcurrentHashMap<>();
    public static final double DEFAULT_RADIUS = 12;

    public static Place place(Lieu l) { return l != null ? PLACES.get(l) : null; }

    /** /es hub lieu : le lieu est centre sur l'admin. */
    static boolean setPlace(Lieu l, double radius, Ref<EntityStore> ref, Store<EntityStore> store) {
        TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
        World world = store.getExternalData().getWorld();
        if (t == null || world == null) return false;
        Vector3d pos = t.getPosition();
        PLACES.put(l, new Place(world.getName(), pos.x, pos.y, pos.z, radius));
        save();
        return true;
    }

    static boolean clearPlace(Lieu l) {
        boolean had = PLACES.remove(l) != null;
        save();
        return had;
    }

    static String describePlace(Lieu l) {
        Place p = PLACES.get(l);
        return p != null ? String.format("%s (X %.0f, Y %.0f, Z %.0f, rayon %.0f)", p.world(), p.x(), p.y(), p.z(), p.radius()) : "non posé";
    }

    private static Path file;

    public static void init(Path pluginDataDir) {
        file = pluginDataDir.resolve("eldanior_data").resolve("hub.properties");
        if (!Files.exists(file)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(r);
            for (Lieu l : Lieu.values()) {                                                     // lieux du tutoriel (2026-12-09)
                String lw = p.getProperty("lieu." + l.key + ".monde");
                if (lw == null || lw.isBlank()) continue;
                PLACES.put(l, new Place(lw, Double.parseDouble(p.getProperty("lieu." + l.key + ".x", "0")),
                        Double.parseDouble(p.getProperty("lieu." + l.key + ".y", "0")), Double.parseDouble(p.getProperty("lieu." + l.key + ".z", "0")),
                        Double.parseDouble(p.getProperty("lieu." + l.key + ".rayon", String.valueOf(DEFAULT_RADIUS)))));
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Hub] lecture de " + file, e);
        }
    }

    private static void save() {
        if (file == null) return;
        Properties p = new Properties();
        for (var e : PLACES.entrySet()) {
            String k = "lieu." + e.getKey().key + ".";
            Place pl = e.getValue();
            p.setProperty(k + "monde", pl.world());
            p.setProperty(k + "x", String.valueOf(pl.x()));
            p.setProperty(k + "y", String.valueOf(pl.y()));
            p.setProperty(k + "z", String.valueOf(pl.z()));
            p.setProperty(k + "rayon", String.valueOf(pl.radius()));
        }
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                p.store(w, "Lieux du tutoriel du Hub (/es hub lieu)");
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Hub] ecriture de " + file, e);
        }
    }

    /** Arrivee de la traversee du portail : toujours le point d'apparition du monde par defaut (2026-12-09) ; null si aucun. */
    static Teleport exitTeleport(World here) {
        return Welcome.worldSpawnTeleport(here);
    }
}
