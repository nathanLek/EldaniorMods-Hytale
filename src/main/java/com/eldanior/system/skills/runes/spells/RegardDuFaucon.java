package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Rune du Regard du Faucon (Air, Unique ; Oeil de Faucon) : 12 s ; toutes les 2 s, une fleche guidee part vers chacun des
 * 4 ennemis les plus proches (30 blocs) : 70.
 * Fiche de conception : scripts/runes/specs/Rune_RegardDuFaucon.json
 */
public final class RegardDuFaucon implements RuneSpell {

    private static final long DURATION_MS = 12_000, EVERY_MS = 2_000;
    private static final double RADIUS = 30, SPEED = 40, HIT_RADIUS = 0.9;
    private static final int PER_VOLLEY = 4;
    private static final float DAMAGE = 70f;
    private static final String CAUSE = "Physical";

    private static final String CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_FOCUS = "Fujin_Gust", FX_HIT = "Impact_Critical";
    private static final String SFX_SHOT = "SFX_Bow_T2_Shoot";

    @Override public String id() { return "RegardDuFaucon"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d c = Kit.chestOf(caster, store);
        if (c == null) return null;
        SpellFx.fx(FX_FOCUS, c, 0.8f, store, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final List<Kit.Bolt> bolts = new ArrayList<>();
        long last = System.currentTimeMillis();
        Active() { super(DURATION_MS + 1_500, EVERY_MS); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.2, (now - last) / 1000.0);
            last = now;
            boolean flying = Kit.stepAll(bolts, caster, dt, store, cb);
            return !flying && elapsed(now) > DURATION_MS;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (elapsed(now) > DURATION_MS) return false;
            Vector3d pos = SpellFx.position(caster, store);
            List<Ref<EntityStore>> list = new ArrayList<>(Kit.sphere(caster, Kit.chest(pos), RADIUS, store));
            list.sort(Comparator.comparingDouble(e -> { Vector3d p = SpellFx.position(e, store); return p == null ? 1e9 : p.distanceSquared(pos); }));
            Vector3d from = new Vector3d(pos).add(0, 1.8, 0);
            for (int i = 0; i < Math.min(PER_VOLLEY, list.size()); i++) {
                Ref<EntityStore> e = list.get(i);
                Vector3d c = Kit.chestOf(e, store);
                if (c == null) continue;
                Kit.Bolt b = new Kit.Bolt(CARRIER, from, new Vector3d(c).sub(from).add(0, 2, 0), SPEED, RADIUS + 8, HIT_RADIUS, null);
                b.homing = e;
                b.onHit = (t, _, s, cc) -> { Kit.hit(caster, t, CAUSE, DAMAGE, null, FX_HIT, null, s, cc); return true; };
                bolts.add(b);
            }
            if (!list.isEmpty()) SpellFx.sound(SFX_SHOT, pos, cb);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Kit.Bolt b : bolts) b.remove(cb); }

        @Override
        public void abort() { for (Kit.Bolt b : bolts) b.abort(); }
    }
}
