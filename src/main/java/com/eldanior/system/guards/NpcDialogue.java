package com.eldanior.system.guards;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.util.NpcFacing;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.ApplyLookType;
import com.hypixel.hytale.protocol.AttachedToType;
import com.hypixel.hytale.protocol.ClientCameraView;
import com.hypixel.hytale.protocol.Direction;
import com.hypixel.hytale.protocol.Position;
import com.hypixel.hytale.protocol.PositionDistanceOffsetType;
import com.hypixel.hytale.protocol.RotationType;
import com.hypixel.hytale.protocol.ServerCameraSettings;
import com.hypixel.hytale.protocol.packets.camera.SetServerCamera;
import com.hypixel.hytale.protocol.packets.interface_.HudComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mise en scene du dialogue avec un PNJ (2026-12-06, captures « Wynn the Weaver » de l'utilisateur) : pendant que la fenetre
 * de discussion (NpcTalkPage, Npc/NpcDialogue.ui) est ouverte, le HUD disparait et la camera se pose devant le visage du PNJ.
 *
 * Camera : paquet SetServerCamera, comme le mode spectateur du jeu (SpectatorSystems) : accrochee au PNJ (NetworkId), a la
 * hauteur de ses yeux un peu abaissee (POS_DROP), reculee de DIST blocs vers le joueur (rayon contre les blocs), regard
 * horizontal vers le PNJ legerement plonge (PITCH). Joueur trop pres : camera decalee sur le cote (SIDE_YAW) pour ne pas
 * se retrouver dans sa tete. Le PNJ regarde la camera tout le dialogue (NpcFacing.hold, applique apres son IA). Fin : SetServerCamera(Custom, false, null), comme CameraManager.resetCamera.
 *
 * HUD : composants du jeu masques (et remis tels quels), HUD du mod retires ; chaque systeme qui pose un HUD du mod passe par
 * Intro.suppressHud, qui demande hidesHud ici. Filet de securite : si la page de discussion n'est plus ouverte (remplacee,
 * fermee sans onDismiss), hidesHud rend la camera et le HUD au tick suivant.
 *
 * Toutes les methodes tournent sur le thread du monde du joueur.
 */
public final class NpcDialogue {

    private NpcDialogue() {}

    /** Recul de la camera depuis les yeux du PNJ (blocs). */
    static final float DIST = 1.05f;
    /** Pivot sous les yeux du PNJ : la tete se place dans le haut de l'image, le buste dessous. */
    static final double POS_DROP = 0.18;
    /** Regard legerement plonge (radians, negatif = vers le bas). */
    static final float PITCH = -0.06f;
    /** En dessous de cette distance au PNJ, la camera passe sur le cote. */
    static final double CLOSE = 1.7;
    static final float SIDE_YAW = 0.45f;
    /** Vitesse de glissement vers le plan (1 = immediat). */
    static final float LERP = 0.15f;
    /** Deplacement (blocs) au-dela duquel le joueur est remis a sa place en fin de dialogue. */
    static final double MOVED = 0.35;

    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Set<HudComponent>> SAVED = new ConcurrentHashMap<>();
    /** PNJ dont le regard est tenu vers la camera, par joueur en dialogue. */
    private static final Map<UUID, Ref<EntityStore>> FACING = new ConcurrentHashMap<>();
    /** Ou se tenait le joueur (et son regard) au debut du dialogue : il y est remis a la fin. */
    private record Spot(Vector3d pos, Rotation3f rot) {}
    private static final Map<UUID, Spot> BACK = new ConcurrentHashMap<>();

    /** Debut du dialogue : HUD masque, camera sur le PNJ (npc peut etre null : HUD seulement). */
    static void begin(Ref<EntityStore> playerRef, Ref<EntityStore> npc, Store<EntityStore> store) {
        Player player = store.getComponent(playerRef, Player.getComponentType());
        PlayerRef pr = store.getComponent(playerRef, PlayerRef.getComponentType());
        if (player == null || pr == null) return;
        if (!ACTIVE.contains(pr.getUuid())) {
            TransformComponent t = store.getComponent(playerRef, TransformComponent.getComponentType());
            HeadRotation h = store.getComponent(playerRef, HeadRotation.getComponentType());
            if (t != null) BACK.put(pr.getUuid(), new Spot(new Vector3d(t.getPosition()),
                    new Rotation3f(h != null ? h.getRotation() : t.getRotation())));
        }
        hideHud(player, pr);
        if (npc != null && npc.isValid()) {
            try {
                focus(pr, playerRef, npc, store);
            } catch (Exception e) {
                EldaniorLogger.error("[PNJ] camera du dialogue", e);
            }
        }
    }

    /** Fin du dialogue : camera du joueur et HUD rendus. Sans effet si aucun dialogue n'est en cours. */
    static void end(Ref<EntityStore> playerRef, Store<EntityStore> store) {
        if (playerRef == null || !playerRef.isValid()) return;
        end(store.getComponent(playerRef, Player.getComponentType()), store.getComponent(playerRef, PlayerRef.getComponentType()));
    }

    static void end(Player player, PlayerRef pr) {
        if (pr == null) return;
        Ref<EntityStore> npc = FACING.remove(pr.getUuid());
        if (npc != null) NpcFacing.release(npc);                                   // le PNJ reprend sa vie
        if (!ACTIVE.remove(pr.getUuid())) return;
        Set<HudComponent> saved = SAVED.remove(pr.getUuid());
        try {
            pr.getPacketHandler().writeNoCache(new SetServerCamera(ClientCameraView.Custom, false, null));
        } catch (Exception e) {
            EldaniorLogger.error("[PNJ] camera rendue", e);
        }
        putBack(pr);
        if (player == null) return;
        try {
            if (saved != null && !saved.isEmpty()) player.getHudManager().setVisibleHudComponents(pr, saved);
            else player.getHudManager().resetVisibleHudComponents(pr);
        } catch (Exception e) {
            EldaniorLogger.error("[PNJ] HUD rendu", e);
        }
    }

    /**
     * Pour Intro.suppressHud : true si ce joueur est en dialogue (son HUD doit rester vide). Si la fenetre de discussion n'est
     * plus ouverte, le dialogue est clos ici (camera et HUD rendus) et la reponse est false.
     */
    public static boolean hidesHud(Player player, PlayerRef pr) {
        if (pr == null || !ACTIVE.contains(pr.getUuid())) return false;
        if (player != null && player.getPageManager().getCustomPage() instanceof NpcTalkPage) return true;
        end(player, pr);
        return false;
    }

    /**
     * Camera accrochee a une entite : le client deplace le personnage avec elle (il finit dans le PNJ, vu en jeu le
     * 2026-12-06). Comme le jeu en sortie du mode spectateur (moveToCameraExitPosition), le joueur est teleporte la ou il se
     * tenait. Differe (world.execute) : end peut etre appele pendant un tick (hidesHud), ou putComponent est interdit.
     */
    private static void putBack(PlayerRef pr) {
        Spot spot = BACK.remove(pr.getUuid());
        if (spot == null) return;
        World world = pr.getWorldUuid() != null ? Universe.get().getWorld(pr.getWorldUuid()) : null;
        if (world == null) return;
        world.execute(() -> {
            try {
                Ref<EntityStore> ref = pr.getReference();
                if (ref == null || !ref.isValid()) return;
                // 2026-12-06 (bug visuel signale) : pas de teleportation si le joueur n'a pas ete deplace, elle faisait sauter
                // l'image et le regard a chaque fin de dialogue
                TransformComponent t = ref.getStore().getComponent(ref, TransformComponent.getComponentType());
                if (t != null && t.getPosition().distanceSquared(spot.pos()) < MOVED * MOVED) return;
                ref.getStore().putComponent(ref, Teleport.getComponentType(), Teleport.createForPlayer(spot.pos(), spot.rot()));
            } catch (Exception e) {
                EldaniorLogger.error("[PNJ] retour du joueur a sa place", e);
            }
        });
    }

    /** Deconnexion : plus de trace du dialogue (la camera et le HUD du client repartent de zero). */
    public static void forget(UUID uuid) {
        if (uuid == null) return;
        ACTIVE.remove(uuid);
        SAVED.remove(uuid);
        BACK.remove(uuid);
        Ref<EntityStore> npc = FACING.remove(uuid);
        if (npc != null) NpcFacing.release(npc);
    }

    private static void hideHud(Player player, PlayerRef pr) {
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
            EldaniorLogger.error("[PNJ] HUD masque", e);
        }
    }

    private static void focus(PlayerRef pr, Ref<EntityStore> playerRef, Ref<EntityStore> npc, Store<EntityStore> store) {
        NetworkId net = store.getComponent(npc, NetworkId.getComponentType());
        TransformComponent nt = store.getComponent(npc, TransformComponent.getComponentType());
        TransformComponent pt = store.getComponent(playerRef, TransformComponent.getComponentType());
        if (net == null || nt == null || pt == null) return;
        Vector3d np = nt.getPosition(), pp = pt.getPosition();
        double dx = np.x - pp.x, dz = np.z - pp.z;                    // regard de la camera : du joueur vers le PNJ
        double flat = Math.hypot(dx, dz);
        float yaw = flat > 1e-3 ? (float) Math.atan2(-dx, -dz)        // convention du jeu : direction = (-sin yaw, ., -cos yaw)
                : nt.getRotation().yaw() + (float) Math.PI;            // joueur sur le PNJ : face a lui
        if (flat < CLOSE) yaw += SIDE_YAW;

        // Le PNJ regarde la camera (corps et tete) tant que dure le dialogue : sans cela son IA (regard « Watch », promenades
        // qui le font se tourner vers un autre PNJ) le detourne (vu en jeu le 2026-12-06).
        float eye = ModelComponent.getEyeHeight(npc, store);
        double cp = Math.cos(PITCH);
        Vector3d cam = new Vector3d(np.x, np.y + (eye > 0 ? eye : 1.6) - POS_DROP, np.z)
                .sub(-cp * Math.sin(yaw) * DIST, Math.sin(PITCH) * DIST, -cp * Math.cos(yaw) * DIST);
        Ref<EntityStore> before = FACING.put(pr.getUuid(), npc);
        if (before != null && !before.equals(npc)) NpcFacing.release(before);
        NpcFacing.hold(npc, cam);

        ServerCameraSettings s = new ServerCameraSettings();
        s.positionLerpSpeed = LERP;
        s.rotationLerpSpeed = LERP;
        s.attachedToType = AttachedToType.EntityId;
        s.attachedToEntityId = net.getId();
        s.followAttachedEntity = true;
        s.eyeOffset = true;
        s.positionOffset = new Position(0, -POS_DROP, 0);
        s.positionDistanceOffsetType = PositionDistanceOffsetType.DistanceOffsetRaycast;
        s.distance = DIST;
        s.rotationType = RotationType.Custom;
        s.rotation = new Direction(yaw, PITCH, 0f);
        s.applyLookType = ApplyLookType.Rotation;
        s.isFirstPerson = false;
        s.hideHeldItem = true;
        s.displayCursor = true;
        s.displayReticle = false;
        s.allowPitchControls = false;
        pr.getPacketHandler().writeNoCache(new SetServerCamera(ClientCameraView.Custom, true, s));
    }
}
