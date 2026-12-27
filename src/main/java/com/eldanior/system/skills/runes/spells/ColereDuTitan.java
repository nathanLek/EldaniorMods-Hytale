package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.Set;

/**
 * Rune de la Colere du Titan (Terre, Unique ; Titan) : une ligne de pics de roche file droit devant sur 20 blocs
 * (15 blocs/s, suit le relief, s'arrete devant une falaise) ; chaque ennemi sur sa route : 450, projete, etourdi 1,5 s.
 * Fiche de conception : scripts/runes/specs/Rune_ColereDuTitan.json
 */
public final class ColereDuTitan implements RuneSpell {

    private static final double LENGTH = 20, SPEED = 15, HIT_RADIUS = 1.8, MAX_STEP_UP = 3;
    private static final float DAMAGE = 450f;
    private static final long STUN_MS = 1_500;
    private static final String CAUSE = "Earth";

    private static final String FX_SPIKE = "Gaia_Dust_Burst", FX_ROCK = "Block_Break_Dust", FX_HIT = "Chaos_Shockwave";
    private static final String SFX_SLAM = "SFX_Golem_Earth_Slam_Impact", SFX_SPIKE = "SFX_Golem_Earth_Stomp_Impact";

    @Override public String id() { return "ColereDuTitan"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound(SFX_SLAM, pos, cb);
        SpellFx.shake(pos, 12, "Impact_Strong", store);
        return new Active(pos, SpellFx.forward(caster, store));
    }

    private static final class Active extends Kit.Timed {
        final Vector3d origin, dir;
        final Set<Ref<EntityStore>> hit = new HashSet<>();
        double done = 0, lastY;

        Active(Vector3d origin, Vector3d dir) {
            super((long) (LENGTH / SPEED * 1000) + 300, 0);
            this.origin = new Vector3d(origin); this.dir = new Vector3d(dir); this.lastY = origin.y;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double reach = Math.min(LENGTH, SPEED * elapsed(now) / 1000.0);
            while (done + 1 <= reach) {
                done += 1;
                Vector3d p = SpellFx.ground(SpellFx.world(store), new Vector3d(origin).add(new Vector3d(dir).mul(done)).add(0, 2, 0));
                if (p == null || p.y - lastY > MAX_STEP_UP) return true;
                lastY = p.y;
                SpellFx.fx(FX_SPIKE, p, 0.6f, store, cb);
                SpellFx.fx(FX_ROCK, new Vector3d(p).add(0, 0.5, 0), 1.0f, store, cb);
                if ((int) done % 3 == 0) SpellFx.sound(SFX_SPIKE, p, cb);
                for (Ref<EntityStore> e : Kit.sphere(caster, new Vector3d(p).add(0, 0.8, 0), HIT_RADIUS, store)) {
                    if (!hit.add(e)) continue;
                    Kit.hit(caster, e, CAUSE, DAMAGE, new Vector3d(dir).mul(2).add(0, 11, 0), FX_HIT, null, store, cb);
                    Kit.stun(e, STUN_MS, store, cb);
                }
            }
            return done >= LENGTH;
        }
    }
}
