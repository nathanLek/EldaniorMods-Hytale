package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.ChangeVelocityType;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.PlayerSkin;
import com.hypixel.hytale.protocol.VelocityThresholdStyle;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.entity.knockback.KnockbackComponent;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerSkinComponent;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.modules.splitvelocity.VelocityConfig;
import com.hypixel.hytale.server.core.universe.world.World;
import com.eldanior.system.util.WorldBlockUtil;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.UUID;

/**
 * Dash de l'esquive automatique (2026-11-29) : un hologramme du joueur reste a l'endroit ou il a ete vise, le joueur
 * file sur {@link #DISTANCE} blocs en laissant une trainee, puis l'hologramme se dissipe.
 *
 * <p>Distance fixe : vitesse constante (aucun freinage) pendant {@link #DASH_MS} ms, puis la vitesse est remplacee par un
 * petit elan freine comme l'esquive vanilla (arret en douceur). L'ancien dash (vitesse 9 freinee) faisait environ 3 blocs.
 *
 * <p>Hologramme : porteur des silhouettes de Chronos (Projectile_Config_Chronos_Ghost) habille du modele, du skin, de la
 * pose et de l'etat de mouvement du joueur, voile bleu (effet Eldanior_Esquive_Hologramme).
 *
 * <p>Direction ({@link #choose}) : parmi plusieurs directions a l'oppose de l'ennemi, celle qui a le plus de place (ni mur
 * ni vide de plus de {@link #MAX_DROP} blocs), de preference dans le sens ou le joueur se deplacait. Le dash s'arrete
 * avant l'obstacle ou le rebord (distance raccourcie, meme vitesse).
 *
 * <p>Avance par le moteur des sorts ({@link RuneSpellRuntime#attach}) : tick du joueur, nettoyage a la deconnexion.
 */
public final class EsquiveDash implements RuneSpell.Instance {

    public static final double DISTANCE = 8.0;                 // ~3 blocs avant + 5
    private static final long DASH_MS = 300;                   // duree d'un dash complet (animation d'esquive)
    private static final double SPEED = DISTANCE / (DASH_MS / 1000.0);
    private static final double MIN_DISTANCE = 1.0;            // accule : petit pas quand meme (le coup est deja annule)
    private static final double STEP = 0.5, MARGIN = 0.3;      // pas de la verification du chemin, marge avant l'obstacle
    private static final int MAX_DROP = 4;                     // plus haut : rebord, le dash s'arrete avant
    private static final double MOVING_SPEED = 1.5;            // au-dessus (blocs/s), le joueur est en mouvement
    private static final double EASE_SPEED = 3.0;              // elan final, freine (arret en douceur)
    private static final long HOLO_MS = 1_500;                 // duree de vie de l'hologramme
    private static final long TRAIL_AFTER_MS = 120;            // la trainee continue un peu apres l'arret
    private static final double TRAIL_STEP = 0.6;              // un jet de particules tous les 0,6 bloc
    private static final long FALL_PROTECTION_MS = 2_000;      // le dash peut faire tomber d'un rebord

    private static final String CARRIER = "Projectile_Config_Chronos_Ghost";
    private static final String HOLO_EFFECT = "Eldanior_Esquive_Hologramme";
    private static final String FX_HOLO = "Eldanior_Esquive_Holo", FX_TRAIL = "Eldanior_Esquive_Trainee";
    private static final String FX_FADE = "Eldanior_Esquive_Dissipation";

    private final Vector3d dir;                                // direction horizontale normalisee
    private final long start, dashMs;
    private final Vector3d holoPos;
    private final Rotation3f body, head;
    private final MovementStates states;
    private final Model model;
    private final PlayerSkin skin;
    private Ref<EntityStore> holo;
    private boolean dressed, stopped;
    private Vector3d lastTrail;

    private EsquiveDash(Vector3d dir, long start, long dashMs, Vector3d pos, Rotation3f body, Rotation3f head, MovementStates states,
                        Model model, PlayerSkin skin) {
        this.dir = dir;
        this.start = start;
        this.dashMs = dashMs;
        this.holoPos = pos;
        this.body = body;
        this.head = head;
        this.states = states;
        this.model = model;
        this.skin = skin;
        this.lastTrail = new Vector3d(pos);
    }

    /** Chemin du dash : direction horizontale normalisee et distance (blocs). */
    public record Path(Vector3d dir, double distance) {}

    /**
     * Choisit le chemin parmi les directions away tournee de chaque angle (degres, par ordre de preference) : place libre
     * d'abord (un dash complet vaut mieux que tout), puis l'ordre donne, puis le sens du deplacement du joueur.
     */
    public static Path choose(Ref<EntityStore> player, Vector3d away, double[] anglesDeg, Store<EntityStore> store) {
        Vector3d a = new Vector3d(away.x, 0, away.z);
        if (a.lengthSquared() < 1e-6) a.set(1, 0, 0);
        a.normalize();
        Vector3d pos = SpellFx.position(player, store);
        World world = SpellFx.world(store);
        Vector3d moving = null;
        Velocity v = store.getComponent(player, Velocity.getComponentType());
        if (v != null && Math.hypot(v.getX(), v.getZ()) > MOVING_SPEED) moving = new Vector3d(v.getX(), 0, v.getZ()).normalize();

        boolean grounded = pos != null && world != null && hasGround(world, (int) Math.floor(pos.x),
                (int) Math.floor(pos.y + 0.05), (int) Math.floor(pos.z));             // en l'air : pas de test de rebord
        Vector3d best = new Vector3d(a);
        double bestFree = pos != null && world != null ? free(world, pos, a, grounded) : DISTANCE, bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < anglesDeg.length; i++) {
            double rad = Math.toRadians(anglesDeg[i]), cos = Math.cos(rad), sin = Math.sin(rad);
            Vector3d c = new Vector3d(a.x * cos - a.z * sin, 0, a.x * sin + a.z * cos);
            double room = pos != null && world != null ? free(world, pos, c, grounded) : DISTANCE;
            double score = (room >= DISTANCE ? 100 : room * 8) - i * 2 + (moving != null ? 6 * c.dot(moving) : 0);
            if (score > bestScore) { bestScore = score; best = c; bestFree = room; }
        }
        return new Path(best, Math.max(MIN_DISTANCE, Math.min(DISTANCE, bestFree)));
    }

    /** Place libre (blocs) dans la direction dir : corps de 2 blocs sans bloc solide, sol a moins de MAX_DROP blocs. */
    private static double free(World world, Vector3d feet, Vector3d dir, boolean checkDrop) {
        int y = (int) Math.floor(feet.y + 0.05);
        for (double d = STEP; d <= DISTANCE + 1e-6; d += STEP) {
            int x = (int) Math.floor(feet.x + dir.x * d), z = (int) Math.floor(feet.z + dir.z * d);
            boolean ok = WorldBlockUtil.isPassable(world, x, y, z) && WorldBlockUtil.isPassable(world, x, y + 1, z);
            if (ok && checkDrop) ok = hasGround(world, x, y, z);
            if (!ok) return Math.max(0, d - STEP - MARGIN);
        }
        return DISTANCE;
    }

    /** Un bloc solide a moins de MAX_DROP blocs sous les pieds. */
    private static boolean hasGround(World world, int x, int y, int z) {
        for (int dy = 1; dy <= MAX_DROP; dy++) if (!WorldBlockUtil.isPassable(world, x, y - dy, z)) return true;
        return false;
    }

    /**
     * Lance le dash sur le chemin donne et laisse l'hologramme sur place. Appele pendant le traitement des degats
     * (AutoDodge), avec le CommandBuffer de ce traitement.
     */
    public static void start(Ref<EntityStore> player, Path path, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        UUID uuid = SpellFx.uuid(player, store);
        TransformComponent t = store.getComponent(player, TransformComponent.getComponentType());
        if (uuid == null || t == null || path == null) return;
        Vector3d d = new Vector3d(path.dir().x, 0, path.dir().z);
        if (d.lengthSquared() < 1e-6) return;
        d.normalize();
        long dashMs = Math.max(40, Math.round(path.distance() / SPEED * 1000));

        HeadRotation h = store.getComponent(player, HeadRotation.getComponentType());
        MovementStatesComponent ms = store.getComponent(player, MovementStatesComponent.getComponentType());
        ModelComponent mc = store.getComponent(player, ModelComponent.getComponentType());
        PlayerSkinComponent sk = store.getComponent(player, PlayerSkinComponent.getComponentType());
        EsquiveDash dash = new EsquiveDash(d, System.currentTimeMillis(), dashMs, new Vector3d(t.getPosition()),
                new Rotation3f(t.getRotation()), h != null ? new Rotation3f(h.getRotation()) : null,
                ms != null && ms.getMovementStates() != null ? new MovementStates(ms.getMovementStates()) : null,
                mc != null ? mc.getModel() : null, sk != null ? sk.getPlayerSkin() : null);

        dash.holo = SpellFx.spawnModel(player, CARRIER, dash.holoPos, new Vector3d(1, 0, 0), cb);
        velocity(player, new Vector3d(d).mul(SPEED), 1f, 1f, cb);              // vitesse constante, aucun freinage
        SpellFx.protectFromFall(player, FALL_PROTECTION_MS, store);
        SpellFx.fx(FX_TRAIL, dash.holoPos, 1.0f, store, cb);
        RuneSpellRuntime.attach(uuid, dash);
    }

    @Override
    public boolean tick(Ref<EntityStore> player, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        long t = now - start;
        if (!stopped && t >= dashMs) {                                         // fin du dash : petit elan freine
            stopped = true;
            velocity(player, new Vector3d(dir).mul(EASE_SPEED), 0.94f, 0.82f, cb);
        }
        if (t <= dashMs + TRAIL_AFTER_MS) trail(player, store, cb);

        if (holo != null && holo.isValid()) {
            if (!dressed) dress(cb, store);
            SpellFx.hold(holo, holoPos, body, store);
        }
        if (t < HOLO_MS) return false;
        SpellFx.fx(FX_FADE, holoPos, 1.0f, store, cb);                         // l'hologramme se dissipe
        return true;
    }

    /** Jets de particules le long du chemin parcouru depuis le dernier jet. */
    private void trail(Ref<EntityStore> player, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(player, store);
        if (pos == null) return;
        double dist = pos.distance(lastTrail);
        if (dist < TRAIL_STEP) return;
        if (dist > DISTANCE * 2) { lastTrail = pos; return; }                  // teleporte entre-temps : pas de trainee
        int n = (int) Math.ceil(dist / TRAIL_STEP);
        for (int i = 1; i <= n; i++) SpellFx.fx(FX_TRAIL, new Vector3d(lastTrail).lerp(pos, i / (double) n), 1.0f, store, cb);
        lastTrail = pos;
    }

    private void dress(CommandBuffer<EntityStore> cb, Store<EntityStore> store) {
        dressed = true;
        if (model != null) cb.putComponent(holo, ModelComponent.getComponentType(), new ModelComponent(model));
        if (skin != null) cb.putComponent(holo, PlayerSkinComponent.getComponentType(), new PlayerSkinComponent(skin));
        MovementStatesComponent ms = new MovementStatesComponent();
        if (states != null) ms.setMovementStates(new MovementStates(states));
        cb.putComponent(holo, MovementStatesComponent.getComponentType(), ms);
        if (head != null) cb.putComponent(holo, HeadRotation.getComponentType(), new HeadRotation(head));
        SpellFx.effect(holo, HOLO_EFFECT, cb);
        SpellFx.fx(FX_HOLO, holoPos, 1.0f, store, cb);
    }

    /** Remplace la vitesse du joueur (recul du moteur) ; ground/air : part de vitesse gardee, 1 = aucun freinage. */
    private static void velocity(Ref<EntityStore> player, Vector3d v, float ground, float air, CommandBuffer<EntityStore> cb) {
        if (player == null || !player.isValid()) return;
        try {
            KnockbackComponent kb = new KnockbackComponent();
            kb.setVelocity(v);
            kb.setVelocityType(ChangeVelocityType.Set);
            VelocityConfig vc = new VelocityConfig();
            if (ground >= 1f) {
                vc.setGroundResistance(1f);
                vc.setGroundResistanceMax(1f);
                vc.setAirResistance(1f);
                vc.setAirResistanceMax(1f);
            } else {                                                            // memes reglages que Dodge_Left/Right vanilla
                vc.setAirResistance(0.97f);
                vc.setAirResistanceMax(0.96f);
                vc.setGroundResistance(ground);
                vc.setGroundResistanceMax(air);
            }
            vc.setThreshold(5.0f);
            vc.setStyle(VelocityThresholdStyle.Exp);
            kb.setVelocityConfig(vc);
            cb.putComponent(player, KnockbackComponent.getComponentType(), kb);
        } catch (Exception e) {
            EldaniorLogger.error("EsquiveDash: vitesse", e);
        }
    }

    @Override
    public void cleanup(CommandBuffer<EntityStore> cb) {
        SpellFx.remove(holo, cb);
    }

    @Override
    public void abort() {
        RuneSpellRuntime.removeLater(holo);
    }
}
