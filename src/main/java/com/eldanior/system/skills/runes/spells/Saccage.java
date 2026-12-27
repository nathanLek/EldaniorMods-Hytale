package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Saccage (Combat, Rare ; Ravageur) : trois frappes descendantes a 0 / 0,35 / 0,7 s, un pas en avant a chacune,
 * 70 dans un cone de 4 blocs ; la troisieme projette et expose (+15 % de degats subis 4 s).
 * Fiche de conception : scripts/runes/specs/Rune_Saccage.json
 */
public final class Saccage implements RuneSpell {

    private static final double RANGE = 4, HALF_DEG = 55, STEP_SPEED = 7;
    private static final float DAMAGE = 70f, EXPOSE = 1.15f;
    private static final long GAP_MS = 350, EXPOSE_MS = 4_000;
    private static final String CAUSE = "Physical";

    private static final String FX_SLAM = "Gaia_Dust_Burst", FX_HIT = "Impact_Sword_Charged", FX_LAST = "Chaos_Shockwave";
    private static final String SFX_SLAM = "SFX_Battleaxe_T2_Impact", SFX_LAST = "SFX_Golem_Earth_Slam_Impact";

    @Override public String id() { return "Saccage"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        return SpellFx.position(caster, store) == null ? null : new Active();
    }

    private static final class Active extends Kit.Timed {
        int done;
        Active() { super(GAP_MS * 2 + 200, 0); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (done < 3 && elapsed(now) >= done * GAP_MS) strike(caster, ++done == 3, store, cb);
            return done >= 3;
        }

        void strike(Ref<EntityStore> caster, boolean last, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            Vector3d fwd = SpellFx.forward(caster, store);
            SpellFx.push(caster, new Vector3d(fwd).mul(STEP_SPEED).add(0, 0.5, 0), false, cb);
            Vector3d at = new Vector3d(pos).add(new Vector3d(fwd).mul(2));
            SpellFx.fx(last ? FX_LAST : FX_SLAM, at, last ? 0.9f : 0.7f, store, cb);
            SpellFx.sound(last ? SFX_LAST : SFX_SLAM, at, cb);
            long until = System.currentTimeMillis() + EXPOSE_MS;
            for (Ref<EntityStore> e : Kit.cone(caster, pos, fwd, RANGE, HALF_DEG, store)) {
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, CAUSE, DAMAGE, last && p != null ? Kit.away(pos, p, 3, 9) : null, FX_HIT, null, store, cb);
                if (last) RuneSpellRuntime.expose(e, EXPOSE, until);
            }
        }
    }
}
