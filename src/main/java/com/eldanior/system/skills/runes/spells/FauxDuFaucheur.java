package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Faux du Faucheur (Tenebres, Epic ; Faucheur) : une faux spectrale (modele sans physique) fait un tour
 * complet autour du lanceur en 0,4 s : 350 aux ennemis a 5 blocs, 30 % des degats rendus en PV.
 * Fiche de conception : scripts/runes/specs/Rune_FauxDuFaucheur.json
 */
public final class FauxDuFaucheur implements RuneSpell {

    private static final double RADIUS = 5, REACH = 2.6;
    private static final long SPIN_MS = 400;
    private static final float DAMAGE = 350f, LIFESTEAL = 0.30f, SCALE = 2.2f;
    private static final String CAUSE = "Elemental";

    private static final String MODEL_SCYTHE = "Thanatos_Faux_Spectrale";
    private static final String FX_REAP = "Nyx_Drain_Burst", FX_SMOKE = "Nyx_Mist";
    private static final String SFX_REAP = "SFX_Ability_Wind_Strike_Slash";

    @Override public String id() { return "FauxDuFaucheur"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d fwd = SpellFx.forward(caster, store);
        Ref<EntityStore> scythe = SpellFx.spawnStatic(MODEL_SCYTHE, SCALE, new Vector3d(pos).add(0, 1.2, 0), SpellFx.facing(fwd, false), store, cb);
        SpellFx.sound(SFX_REAP, pos, cb);
        float healed = 0;
        for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
            Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_REAP, null, store, cb);
            healed += DAMAGE * LIFESTEAL;
        }
        if (healed > 0) SpellFx.heal(caster, healed, store);
        return new Active(scythe, Math.atan2(fwd.z, fwd.x));
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> scythe;
        final double a0;
        Active(Ref<EntityStore> scythe, double a0) { super(SPIN_MS + 100, 0); this.scythe = scythe; this.a0 = a0; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d p = SpellFx.position(caster, store);
            double a = a0 + 2 * Math.PI * Math.min(1.0, elapsed(now) / (double) SPIN_MS);
            Vector3d radial = new Vector3d(Math.cos(a), 0, Math.sin(a));
            SpellFx.hold(scythe, new Vector3d(p).add(0, 1.2, 0), SpellFx.facing(radial, false), store);
            SpellFx.fx(FX_SMOKE, new Vector3d(p).add(0, 1.2, 0).add(new Vector3d(radial).mul(REACH)), 0.5f, store, cb);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { SpellFx.remove(scythe, cb); }

        @Override
        public void abort() { RuneSpellRuntime.removeLater(scythe); }
    }
}
