package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Rune de la Creation (Terre, Legendaire ; Forgeur des Mondes) : fragment de monde au point vise (30 blocs) : rochers
 * jaillissant a 8 blocs, 800 et etourdis 3 s ; ils restent 10 s : 60 par seconde et ralenti a 8 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_Creation.json
 */
public final class Creation implements RuneSpell {

    private static final double RANGE = 30, RADIUS = 8, SINK = 2.5;
    private static final int ROCKS = 9;
    private static final long DURATION_MS = 10_000, EVERY_MS = 1_000, RISE_MS = 600, STUN_MS = 3_000;
    private static final float DAMAGE = 800f, ZONE = 60f, SLOW_SEC = 1.5f;
    private static final String CAUSE = "Earth";

    private static final String MODEL_ROCK = "Chaos_Debris";
    private static final String FX_OPEN = "Gravite_Fissure", FX_DUST = "Gaia_Dust_Burst", FX_ROCK = "Block_Break_Stone";
    private static final String SFX_WAKE = "SFX_Golem_Earth_Wake", SFX_SLAM = "SFX_Golem_Earth_Slam_Impact";

    @Override public String id() { return "Creation"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d aim = Kit.aim(caster, store, RANGE);
        if (aim == null) return null;
        var world = SpellFx.world(store);
        Vector3d at = SpellFx.ground(world, new Vector3d(aim).add(0, 1, 0));
        if (at == null) at = aim;
        SpellFx.fx(FX_OPEN, at, 1.5f, store, cb);
        SpellFx.fx(FX_DUST, at, 1.5f, store, cb);
        SpellFx.sound(SFX_WAKE, at, cb);
        SpellFx.sound(SFX_SLAM, at, cb);
        SpellFx.shake(at, 25, "Impact_Strong", store);
        Active a = new Active(at);
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int k = 0; k < ROCKS; k++) {
            double ang = k * Math.PI * 2 / ROCKS + rng.nextDouble(0.4), d = k == 0 ? 0 : 2 + rng.nextDouble(RADIUS - 3);
            Vector3d g = SpellFx.ground(world, new Vector3d(at).add(Math.cos(ang) * d, 3, Math.sin(ang) * d));
            if (g == null) g = new Vector3d(at).add(Math.cos(ang) * d, 0, Math.sin(ang) * d);
            float scale = (float) (k == 0 ? 3.0 : 1.6 + rng.nextDouble(1.2));
            a.base.add(g);
            a.rocks.add(SpellFx.spawnStatic(MODEL_ROCK, scale, new Vector3d(g).sub(0, SINK, 0), null, store, cb));
            SpellFx.fx(FX_ROCK, g, 1.0f, store, cb);
        }
        for (Ref<EntityStore> e : Kit.sphere(caster, at, RADIUS, store)) {
            Kit.hit(caster, e, CAUSE, DAMAGE, new Vector3d(0, 9, 0), null, null, store, cb);
            Kit.stun(e, STUN_MS, store, cb);
        }
        return a;
    }

    private static final class Active extends Kit.Timed {
        final Vector3d at;
        final List<Vector3d> base = new ArrayList<>();
        final List<Ref<EntityStore>> rocks = new ArrayList<>();
        boolean risen;
        Active(Vector3d at) { super(DURATION_MS, EVERY_MS); this.at = at; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (risen) return false;
            double t = Math.min(1.0, elapsed(now) / (double) RISE_MS);
            for (int k = 0; k < rocks.size(); k++) SpellFx.hold(rocks.get(k), new Vector3d(base.get(k)).sub(0, SINK * (1 - t), 0), null, store);
            risen = t >= 1.0;
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (elapsed(now) < EVERY_MS) return false;
            Kit.scatter(FX_ROCK, at, RADIUS * 0.8, 3, 0.7f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, at, RADIUS, store)) {
                Kit.hit(caster, e, CAUSE, ZONE, null, null, null, store, cb);
                Kit.slow(e, SLOW_SEC, store);
            }
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Vector3d g : base) SpellFx.fx(FX_ROCK, g, 1.0f, store, cb);
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Ref<EntityStore> r : rocks) SpellFx.remove(r, cb); }

        @Override
        public void abort() { for (Ref<EntityStore> r : rocks) RuneSpellRuntime.removeLater(r); }
    }
}
