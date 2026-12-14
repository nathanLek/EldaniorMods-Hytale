package com.eldanior.system.accueil;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.packets.interface_.HudComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Intro de la premiere connexion (2026-12-03) : avant la fenetre de classe, le nouveau joueur voit un ecran noir et un seul
 * bouton « Rejoindre le Serveur » (IntroPage) ; au clic, des centaines de runes de couleur volent partout puis s'arretent en
 * halo autour de la statue des classes, qui apparait derriere le fondu ; la fenetre de classe (WelcomePage) s'ouvre ensuite.
 *
 * - HUD vide pendant tout l'accueil : composants du jeu masques (et restaures a la fin), HUD du mod retires et suspendus
 *   (suppressHud, appele par chaque systeme qui pose un HUD).
 * - Point d'arrivee devant la statue : pose par un admin (/es accueil --point, la ou il se tient et dans la direction ou il
 *   regarde : viser la statue). Le joueur y est teleporte pendant l'ecran noir et y reste apres son choix (le Guide, PNJ
 *   Tutoriel, l'attend a cote). Sans point : comme avant, le choix renvoie au point d'apparition du monde.
 *
 * - 2026-12-08 : ce point est aussi le spawn du Hub de la premiere connexion (/es hub spawn, territory/hub).
 *
 * Toutes les methodes tournent sur le thread du monde du joueur.
 */
public final class Intro {

    private Intro() {}

    // ==================== HUD VIDE ====================

    /** Joueurs dont le HUD est masque (intro, puis fenetre de classe). */
    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();
    /** Composants du HUD du jeu visibles avant l'intro, remis a la fin. */
    private static final Map<UUID, Set<HudComponent>> SAVED = new ConcurrentHashMap<>();

    /**
     * A appeler en tete de chaque systeme qui pose un HUD du mod : true si ce joueur est dans l'accueil ou en dialogue avec un
     * PNJ (guards/NpcDialogue) : le HUD `key` est alors retire s'il etait pose, et le systeme doit s'arreter la pour ce joueur.
     */
    public static boolean suppressHud(Player player, PlayerRef pr, String key) {
        if (pr == null) return false;
        boolean hidden = ACTIVE.contains(pr.getUuid())
                || com.eldanior.system.guards.NpcDialogue.hidesHud(player, pr);       // dialogue avec un PNJ (2026-12-06)
        if (!hidden) return false;
        try {
            if (player != null && player.getHudManager().getCustomHud(key) != null) player.getHudManager().removeCustomHud(pr, key);
        } catch (Exception e) {
            EldaniorLogger.error("[Intro] retrait du HUD " + key, e);
        }
        return true;
    }

    static void hideHud(Player player, PlayerRef pr) {
        try {
            var huds = player.getHudManager();
            if (ACTIVE.add(pr.getUuid())) {
                Set<HudComponent> shown = EnumSet.noneOf(HudComponent.class);
                shown.addAll(huds.getVisibleHudComponents());
                SAVED.put(pr.getUuid(), shown);
            }
            huds.setVisibleHudComponents(pr, EnumSet.noneOf(HudComponent.class));
            for (String key : new ArrayList<>(huds.getCustomHuds().keySet())) huds.removeCustomHud(pr, key);
        } catch (Exception e) {
            EldaniorLogger.error("[Intro] HUD masque", e);
        }
    }

    /** Fin de l'accueil : HUD du jeu remis tel qu'il etait ; les systemes du mod reposent les leurs au tick suivant. */
    static void restoreHud(Player player, PlayerRef pr) {
        if (pr == null) return;
        ACTIVE.remove(pr.getUuid());
        Set<HudComponent> saved = SAVED.remove(pr.getUuid());
        if (player == null) return;
        try {
            if (saved != null && !saved.isEmpty()) player.getHudManager().setVisibleHudComponents(pr, saved);
            else player.getHudManager().resetVisibleHudComponents(pr);
        } catch (Exception e) {
            EldaniorLogger.error("[Intro] HUD remis", e);
        }
    }

    /** Connexion d'un joueur qui a deja passe l'accueil : plus aucune trace d'une intro interrompue. */
    static void forget(UUID uuid) {
        ACTIVE.remove(uuid);
        SAVED.remove(uuid);
    }

    // ==================== LANCEMENT ====================

    /**
     * Ecran « Rejoindre le Serveur ». preview (admin, /es accueil) : rien n'est applique (ni invisibilite, ni teleportation) ;
     * a la fin du film, l'apercu de la fenetre de classe s'ouvre.
     */
    static void start(Ref<EntityStore> ref, Store<EntityStore> store, boolean preview) {
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (player == null || pr == null) return;
        if (!preview) {
            Welcome.hide(ref, store, true);
            toPoint(ref, store);
        }
        hideHud(player, pr);
        player.getPageManager().openCustomPage(ref, store, new IntroPage(pr, preview));
    }

    /** Fin du film (IntroPage) : fenetre de classe. Le HUD reste vide jusqu'au choix (Welcome.finish), sauf en apercu. */
    static void afterFilm(Ref<EntityStore> ref, Store<EntityStore> store, boolean preview) {
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (player == null || pr == null) return;
        if (preview) restoreHud(player, pr);
        player.getPageManager().openCustomPage(ref, store, new WelcomePage(pr, preview));
    }

    // ==================== POINT D'ARRIVEE DEVANT LA STATUE ====================

    private static Path file;
    private static volatile String pointWorld;
    private static volatile double[] point;          // x, y, z, rotation x, y, z (celle de la tete : regard vers la statue)

    public static void init(Path pluginDataDir) {
        file = pluginDataDir.resolve("eldanior_data").resolve("accueil.properties");
        if (!Files.exists(file)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(r);
            String w = p.getProperty("monde");
            if (w == null || w.isBlank()) return;
            double[] v = new double[6];
            String[] keys = {"x", "y", "z", "rx", "ry", "rz"};
            for (int i = 0; i < 6; i++) v[i] = Double.parseDouble(p.getProperty(keys[i], "0"));
            pointWorld = w;
            point = v;
        } catch (Exception e) {
            EldaniorLogger.error("[Intro] lecture de " + file, e);
        }
    }

    public static boolean hasPoint() { return point != null && pointWorld != null; }

    public static String describePoint() {
        double[] v = point;
        return hasPoint() ? String.format("%s (X %.0f, Y %.0f, Z %.0f)", pointWorld, v[0], v[1], v[2]) : "aucun";
    }

    /** /es accueil --point : la position et le regard de l'admin deviennent le point d'arrivee des nouveaux joueurs. */
    public static boolean setPoint(Ref<EntityStore> ref, Store<EntityStore> store) {
        TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
        HeadRotation head = store.getComponent(ref, HeadRotation.getComponentType());
        World world = store.getExternalData().getWorld();
        if (t == null || head == null || world == null) return false;
        Vector3d pos = t.getPosition();
        Rotation3f rot = head.getRotation();
        point = new double[]{pos.x, pos.y, pos.z, rot.x, rot.y, rot.z};
        pointWorld = world.getName();
        save();
        return true;
    }

    public static void clearPoint() {
        point = null;
        pointWorld = null;
        save();
    }

    private static void save() {
        if (file == null) return;
        Properties p = new Properties();
        double[] v = point;
        if (v != null && pointWorld != null) {
            p.setProperty("monde", pointWorld);
            String[] keys = {"x", "y", "z", "rx", "ry", "rz"};
            for (int i = 0; i < 6; i++) p.setProperty(keys[i], String.valueOf(v[i]));
        }
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                p.store(w, "Point d'arrivee des nouveaux joueurs, devant la statue des classes (/es accueil --point)");
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Intro] ecriture de " + file, e);
        }
    }

    /** Teleporte le joueur au point d'arrivee (regard vers la statue). false sans point ou si son monde n'existe plus. */
    static boolean toPoint(Ref<EntityStore> ref, Store<EntityStore> store) {
        Teleport tp = pointTeleport(store.getExternalData().getWorld());
        if (tp == null) return false;
        store.putComponent(ref, Teleport.getComponentType(), tp);
        return true;
    }

    /**
     * Teleportation vers le point d'arrivee, qui est aussi le spawn du Hub (territory/hub) ; null sans point ou si son monde
     * n'existe plus. A poser par le CommandBuffer dans un systeme qui tique.
     */
    public static Teleport pointTeleport(World here) {
        double[] v = point;
        String name = pointWorld;
        if (v == null || name == null) return null;
        try {
            World target = Universe.get().getWorld(name);
            if (target == null) return null;
            Vector3d pos = new Vector3d(v[0], v[1], v[2]);
            Rotation3f rot = new Rotation3f((float) v[3], (float) v[4], (float) v[5]);
            return target == here ? Teleport.createForPlayer(pos, rot) : Teleport.createForPlayer(target, pos, rot);
        } catch (Exception e) {
            EldaniorLogger.error("[Intro] teleportation au point d'arrivee", e);
            return null;
        }
    }

    /** Monde et position du point d'arrivee (x, y, z), ou null. */
    public static String pointWorld() { return pointWorld; }
    public static double[] pointPos() { double[] v = point; return v == null ? null : new double[]{v[0], v[1], v[2]}; }

    /** Point devant le regard du joueur (pour les etincelles de la statue). */
    static Vector3d inFront(Ref<EntityStore> ref, Store<EntityStore> store, double dist) {
        TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
        HeadRotation head = store.getComponent(ref, HeadRotation.getComponentType());
        if (t == null) return null;
        Vector3d at = new Vector3d(t.getPosition()).add(0, 1.6, 0);
        if (head != null) {
            Vector3d dir = head.getDirection();
            at.add(dir.x * dist, dir.y * dist, dir.z * dist);
        }
        return at;
    }
}
