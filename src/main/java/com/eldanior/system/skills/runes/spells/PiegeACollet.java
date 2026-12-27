package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Piege a Collet (Combat, Common ; Chasseur) : collet au point vise (10 blocs) pendant 20 s ; le premier ennemi a
 * 1,5 bloc subit 50 et reste pris 0,5 s.
 * Fiche de conception : scripts/runes/specs/Rune_PiegeACollet.json
 */
public final class PiegeACollet implements RuneSpell {

    private static final double RANGE = 10, TRIGGER = 1.5;
    private static final long DURATION_MS = 20_000, EVERY_MS = 200, ROOT_MS = 500;
    private static final float DAMAGE = 50f;
    private static final String CAUSE = "Physical";

    private static final String FX_TRAP = "Block_Break_Leaves", FX_SNAP = "Gaia_Dust_Burst";
    private static final String SFX_SET = "SFX_Bramble_MoveIn", SFX_SNAP = "SFX_Ability_Chainhook_Hit";

    @Override public String id() { return "PiegeACollet"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d at = Kit.aim(caster, store, RANGE);
        if (at == null) return null;
        SpellFx.fx(FX_TRAP, at, 0.6f, store, cb);
        SpellFx.sound(SFX_SET, at, cb);
        return new Active(at);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d at;
        int n;
        Active(Vector3d at) { super(DURATION_MS, EVERY_MS); this.at = at; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (n++ % 10 == 0) SpellFx.fx(FX_TRAP, at, 0.4f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, new Vector3d(at).add(0, 0.5, 0), TRIGGER, store)) {
                Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_SNAP, SFX_SNAP, store, cb);
                Kit.root(e, ROOT_MS, store, cb);
                return true;
            }
            return false;
        }
    }
}
