package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Flamme Doree Brule-Ciel (technique de Ki unique, niv. 450), refaite le 2026-12-20 : un vrai souffle de flammes d'or.
 *
 * Deroule (geste Souffle : inspiration 0 - 0,4 s, mains en coupe devant la bouche ensuite) :
 *  1. Inspiration (0 - 0,4 s) : le Ki d'or s'amasse dans la poitrine (lueurs d'or au torse, braises qui montent).
 *  2. Souffle (0,4 - 2,4 s) : un torrent de flammes d'or jaillit des mains ; son front avance a 24 blocs/s jusqu'a 12 blocs
 *     et le cone (60 deg) suit le regard du lanceur (on peut balayer). Langues de feu d'or a chaque tick sur toute la
 *     longueur, plus denses au coeur ; rugissement des flammes.
 *     6 vagues : chaque ennemi dans le cone (deja atteint par le front) subit 70 degats de feu et brule 4 s (12 / 0,5 s).
 *  3. Le sol brule : herbe calcinee et plantes brulees le long du premier souffle, remises en place apres 30 s.
 * Fiche : scripts/runes/specs/Rune_FlammeDoreeBruleCiel.json
 */
public final class FlammeDoreeBruleCiel implements RuneSpell {

    private static final double RANGE = 12, HALF_DEG = 30, FRONT_SPEED = 24;
    private static final float DAMAGE = 70f, BURN = 12f;
    private static final int WAVES = 6, BURN_TICKS = 8;
    private static final long START_MS = 400, CHANNEL_MS = 2_000, RESTORE_MS = 30_000, BURN_AFTER = 4_200;
    private static final String FX_FLAME = "Arts_Flamme_Or", FX_GLOW = "Arts_Ki_Or";

    @Override public String id() { return "FlammeDoreeBruleCiel"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound("SFX_Gobliterator_Flame_Quadrant_Charge", pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final Kit.Dots dots = new Kit.Dots();
        int waves;
        boolean scorched;
        long lastFx;

        Active() { super(START_MS + CHANNEL_MS + BURN_AFTER, 0); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            dots.tick(caster, now, store, cb);
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            long t = elapsed(now) - START_MS;
            if (t < 0) {                                                     // le Ki d'or s'amasse dans la poitrine
                if (now - lastFx >= 100) { lastFx = now; SpellFx.fx(FX_GLOW, Kit.chest(pos).add(0, 0.2, 0), 0.5f, store, cb); }
                return false;
            }
            if (t >= CHANNEL_MS) return dots.list.isEmpty();
            Vector3d look = SpellFx.lookDirection(caster, store);
            Vector3d fwd = new Vector3d(look.x, 0, look.z).normalize();
            Vector3d mouth = new Vector3d(pos).add(0, 1.5, 0).add(new Vector3d(fwd).mul(0.7));
            double front = Math.min(RANGE, 1 + FRONT_SPEED * t / 1000.0);
            if (now - lastFx >= 60) {                                         // le torrent : langues de flamme jusqu'au front
                lastFx = now;
                var rng = ThreadLocalRandom.current();
                SpellFx.fx(FX_FLAME, mouth, 0.6f, store, cb);
                for (int i = 0; i < 6; i++) {
                    double d = 1 + rng.nextDouble() * (front - 1);
                    double w = Math.tan(Math.toRadians(HALF_DEG)) * d * (rng.nextDouble() * 2 - 1) * 0.85;
                    double rise = (d / RANGE) * 0.8 + rng.nextDouble(-0.2, 0.3);
                    Vector3d p = new Vector3d(mouth).add(new Vector3d(fwd).mul(d)).add(-fwd.z * w, rise + look.y * d, fwd.x * w);
                    SpellFx.fx(FX_FLAME, p, (float) (0.6 + d / RANGE * 0.9), store, cb);
                }
                SpellFx.fx(FX_FLAME, new Vector3d(mouth).add(new Vector3d(fwd).mul(front)).add(0, look.y * front, 0), 1.4f, store, cb);
            }
            if (waves < WAVES && t >= waves * (CHANNEL_MS / WAVES)) {
                if (waves == 0) SpellFx.sound("SFX_Emit_Goblin_Flame_Quadrant_Blast", mouth, cb);
                if (waves % 2 == 0) SpellFx.sound("SFX_Flame_Ignite", mouth, cb);
                waves++;
                for (Ref<EntityStore> e : Kit.cone(caster, pos, fwd, front, HALF_DEG, store)) {
                    Kit.hit(caster, e, "Fire", DAMAGE, null, Arts.FX_FIRE, null, store, cb);
                    dots.add(e, BURN, BURN_TICKS, "Fire", Arts.FX_FIRE);
                }
            }
            if (!scorched && front >= RANGE) { scorched = true; scorch(pos, fwd, store); }
            return false;
        }

        void scorch(Vector3d pos, Vector3d fwd, Store<EntityStore> store) {
            java.util.List<int[]> cells = new java.util.ArrayList<>();
            java.util.Set<Long> seen = new java.util.HashSet<>();
            for (double d = 1.5; d <= RANGE; d += 0.7) {
                double w = Math.tan(Math.toRadians(HALF_DEG)) * d * 0.8;
                for (double s = -w; s <= w; s += 0.8) {
                    int x = (int) Math.floor(pos.x + fwd.x * d - fwd.z * s), z = (int) Math.floor(pos.z + fwd.z * d + fwd.x * s);
                    if (seen.add(((long) x << 32) ^ (z & 0xffffffffL))) cells.add(new int[]{x, z});
                }
            }
            Arts.scorch(SpellFx.world(store), cells, pos.y, RESTORE_MS);
        }
    }
}
