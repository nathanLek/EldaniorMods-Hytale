package com.eldanior.system.territory.hub;

import com.eldanior.system.accueil.Intro;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.territory.ParcelData;
import com.eldanior.system.util.WorldBlockUtil;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate;
import com.hypixel.hytale.server.core.modules.entity.component.HiddenFromAdventurePlayers;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.PersistentModel;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.spawning.SpawningPlugin;
import com.hypixel.hytale.server.spawning.suppression.component.SpawnSuppressionComponent;
import com.hypixel.hytale.server.spawning.suppression.component.SpawnSuppressionController;
import org.joml.Vector3d;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.UUID;

/**
 * Hub sans apparitions naturelles (2026-12-09) : UN marqueur de suppression du jeu (SpawnSuppressionComponent, comme celui du
 * camp de depart vanilla et de la commande /spawnsuppression add) au centre du Hub, avec la plus petite regle
 * Eldanior_Hub_R&lt;rayon> (scripts/portail/gen_hub_protection.py) qui couvre tout le Hub : plus aucun monstre, animal ni point
 * d'apparition (dont ceux de la faille gobeline du jeu) ne s'y declenche.
 *
 * Pose par HubSystem quand un joueur est dans le Hub (centre charge) ; refait si la zone change (borne deplacee, dimensions) ;
 * son UUID et la signature de la zone sont gardes dans eldanior_data/hub_protection.properties.
 * Les monstres deja la (ou entres malgre le mur) sont retires par HubMobSweep.
 */
public final class HubWard {

    private HubWard() {}

    static final String PREFIX = "Eldanior_Hub_R";
    static final int[] RADII = {32, 48, 64, 96, 128, 192, 256, 384, 512};   // = gen_hub_protection.py
    /** Marge autour des coins du Hub. */
    private static final int MARGIN = 8;
    private static final long CHECK_MS = 10_000;

    private static Path file;
    private static volatile UUID entity;
    private static volatile String signature;
    private static volatile long nextCheck;

    public static void init(Path pluginDataDir) {
        file = pluginDataDir.resolve("eldanior_data").resolve("hub_protection.properties");
        if (!Files.exists(file)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(r);
            String u = p.getProperty("marqueur");
            entity = u != null && !u.isBlank() ? UUID.fromString(u) : null;
            signature = p.getProperty("zone");
        } catch (Exception e) {
            EldaniorLogger.error("[Hub] lecture de " + file, e);
        }
    }

    private static void save() {
        if (file == null) return;
        Properties p = new Properties();
        if (entity != null) p.setProperty("marqueur", entity.toString());
        if (signature != null) p.setProperty("zone", signature);
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                p.store(w, "Marqueur anti-apparitions du Hub (territory/hub/HubWard)");
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Hub] ecriture de " + file, e);
        }
    }

    /** Rayon de la regle qui couvre le Hub (demi-diagonale + marge), le plus grand s'il est immense. */
    static int radiusFor(ParcelData hub) {
        double hx = (hub.getMaxX() - hub.getMinX() + 1) / 2.0, hz = (hub.getMaxZ() - hub.getMinZ() + 1) / 2.0;
        double need = Math.hypot(hx, hz) + MARGIN;
        for (int r : RADII) if (r >= need) return r;
        return RADII[RADII.length - 1];
    }

    static String signature(ParcelData hub) {
        return hub.getId() + "|" + hub.getWorld() + "|" + hub.getMinX() + "|" + hub.getMaxX() + "|" + hub.getMinZ() + "|" + hub.getMaxZ()
                + "|" + radiusFor(hub);
    }

    /** true si le marqueur du Hub actuel est pose (d'apres le fichier). */
    static boolean active(ParcelData hub) {
        return hub != null && entity != null && signature(hub).equals(signature);
    }

    /** HubSystem, joueur dans le Hub (thread du monde, pendant un tick) : planifie la verification hors du tick, toutes les 10 s. */
    static void request(World world) {
        long now = System.currentTimeMillis();
        if (now < nextCheck) return;
        nextCheck = now + CHECK_MS;
        world.execute(() -> {
            try {
                ensure(world);
            } catch (Exception e) {
                EldaniorLogger.error("[Hub] marqueur anti-apparitions", e);
            }
        });
    }

    /** Pose (ou refait) le marqueur au centre du Hub si besoin. Thread du monde du Hub, hors tick. */
    private static void ensure(World world) {
        ParcelData hub = Hub.zone();
        if (hub == null || !world.getName().equals(hub.getWorld())) return;
        Store<EntityStore> store = world.getEntityStore().getStore();
        String sig = signature(hub);
        UUID old = entity;
        if (old != null && sig.equals(signature)) {
            Ref<EntityStore> ref = world.getEntityStore().getRefFromUUID(old);
            SpawnSuppressionController ctrl = store.getResource(SpawnSuppressionController.getResourceType());
            if ((ref != null && ref.isValid()) || (ctrl != null && ctrl.getSpawnSuppressorMap().containsKey(old))) return;   // en place
        }

        int cx = (int) Math.floor((hub.getMinX() + hub.getMaxX() + 1) / 2.0), cz = (int) Math.floor((hub.getMinZ() + hub.getMaxZ() + 1) / 2.0);
        double[] spawn = Intro.pointPos();
        int cy = spawn != null && world.getName().equals(Intro.pointWorld()) ? (int) Math.floor(spawn[1])
                : Math.clamp((hub.getMinY() + hub.getMaxY()) / 2, 1, 318);
        if (WorldBlockUtil.getBlockType(world, cx, cy, cz) == null) return;   // centre pas charge : on reessaiera

        if (old != null) remove(world, store, old);                              // zone changee : ancien marqueur retire
        String asset = PREFIX + radiusFor(hub);
        Model model = SpawningPlugin.get().getSpawnMarkerModel();
        Holder<EntityStore> holder = EntityStore.REGISTRY.newHolder();
        holder.addComponent(SpawnSuppressionComponent.getComponentType(), new SpawnSuppressionComponent(asset));
        holder.addComponent(TransformComponent.getComponentType(), new TransformComponent(new Vector3d(cx + 0.5, cy, cz + 0.5), new Rotation3f(0, 0, 0)));
        holder.ensureComponent(UUIDComponent.getComponentType());
        holder.ensureComponent(HiddenFromAdventurePlayers.getComponentType());
        if (model != null) {
            holder.addComponent(ModelComponent.getComponentType(), new ModelComponent(model));
            holder.addComponent(PersistentModel.getComponentType(), new PersistentModel(model.toReference()));
        }
        holder.addComponent(Nameplate.getComponentType(), new Nameplate("Hub : pas d'apparitions (" + asset + ")"));
        Ref<EntityStore> ref = store.addEntity(holder, AddReason.SPAWN);
        UUIDComponent u = ref != null ? store.getComponent(ref, UUIDComponent.getComponentType()) : null;
        if (u == null) return;
        entity = u.getUuid();
        signature = sig;
        save();
        EldaniorLogger.info("[Hub] marqueur anti-apparitions pose en " + cx + " " + cy + " " + cz + " (" + asset + ")");
    }

    /** Retire un marqueur : l'entite si son chunk est charge (le jeu recalcule alors la suppression), sinon son entree. */
    private static void remove(World world, Store<EntityStore> store, UUID id) {
        try {
            Ref<EntityStore> ref = world.getEntityStore().getRefFromUUID(id);
            if (ref != null && ref.isValid()) { store.removeEntity(ref, RemoveReason.REMOVE); return; }
            SpawnSuppressionController ctrl = store.getResource(SpawnSuppressionController.getResourceType());
            if (ctrl != null) ctrl.getSpawnSuppressorMap().remove(id);
        } catch (Exception e) {
            EldaniorLogger.error("[Hub] retrait de l'ancien marqueur", e);
        }
    }

    /** /es hub info. */
    static String describe(ParcelData hub) {
        return active(hub) ? "actif (" + PREFIX + radiusFor(hub) + ", rayon " + radiusFor(hub) + ")"
                : "pas encore posé (il se pose dès qu'un joueur entre dans le Hub)";
    }
}
