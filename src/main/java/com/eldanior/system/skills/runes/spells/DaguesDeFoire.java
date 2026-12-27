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
 * Rune des Dagues de Foire (Combat, Commune ; Jongleur) : trois dagues vers les trois ennemis les plus proches (12 blocs) :
 * 30 chacune.
 * Fiche de conception : scripts/runes/specs/Rune_DaguesDeFoire.json
 */
public final class DaguesDeFoire implements RuneSpell {

    private static final double RANGE = 12, SPEED = 30, HIT_RADIUS = 0.9;
    private static final int DAGGERS = 3;
    private static final float DAMAGE = 30f;
    private static final String CAUSE = "Physical";
    private static final String CARRIER = "Projectile_Config_Katanas_Croix";
    private static final String FX_HIT = "Impact_Dagger_Slash";
    private static final String SFX_HIT = "SFX_Daggers_T2_Stab_Impact";

    @Override public String id() { return "DaguesDeFoire"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> all = new ArrayList<>(Kit.sphere(caster, pos, RANGE, store));
        if (all.isEmpty()) return null;
        all.sort(Comparator.comparingDouble(e -> { Vector3d p = SpellFx.position(e, store); return p == null ? 1e9 : p.distanceSquared(pos); }));
        Active a = new Active();
        Vector3d from = Kit.chest(pos);
        for (int k = 0; k < DAGGERS; k++) {
            Ref<EntityStore> t = all.get(k % all.size());
            Vector3d c = Kit.chestOf(t, store);
            if (c == null) continue;
            Kit.Bolt b = new Kit.Bolt(CARRIER, new Vector3d(from).add(0, 0.2 * k, 0), new Vector3d(c).sub(from), SPEED, RANGE + 4, HIT_RADIUS, null);
            b.homing = t;
            b.onHit = (e, _, s, c2) -> { Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, s, c2); return true; };
            a.bolts.add(b);
        }
        return a;
    }

    private static final class Active extends Kit.Timed {
        final List<Kit.Bolt> bolts = new ArrayList<>();
        long last = System.currentTimeMillis();
        Active() { super(3_000, 0); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.2, (now - last) / 1000.0);
            last = now;
            return !Kit.stepAll(bolts, caster, dt, store, cb);
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Kit.Bolt b : bolts) b.remove(cb); }

        @Override
        public void abort() { for (Kit.Bolt b : bolts) b.abort(); }
    }
}
