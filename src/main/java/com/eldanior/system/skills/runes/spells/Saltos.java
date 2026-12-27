package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune des Saltos (Combat, Common ; Acrobate) : salto arriere de 5 blocs ; les ennemis a 3 blocs devant subissent 40 et
 * sont ralentis 2 s ; 2 s de hate.
 * Fiche de conception : scripts/runes/specs/Rune_Saltos.json
 */
public final class Saltos implements RuneSpell {

    private static final double RANGE = 3, HALF_DEG = 70, BACK_SPEED = 11, LIFT = 6;
    private static final float DAMAGE = 40f, SEC = 2f;
    private static final String CAUSE = "Physical";

    private static final String FX_SWEEP = "Daggers_Signature_Slash", FX_HIT = "Impact_Dagger_Slash";
    private static final String SFX_FLIP = "SFX_Daggers_T1_Pounce";

    @Override public String id() { return "Saltos"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d fwd = SpellFx.forward(caster, store);
        for (Ref<EntityStore> e : Kit.cone(caster, pos, fwd, RANGE, HALF_DEG, store)) {
            Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, null, store, cb);
            Kit.slow(e, SEC, cb);
        }
        SpellFx.fx(FX_SWEEP, Kit.chest(pos).add(new Vector3d(fwd).mul(1.2)), 1.0f, store, cb);
        SpellFx.sound(SFX_FLIP, pos, cb);
        Kit.dash(caster, new Vector3d(fwd).negate(), BACK_SPEED, LIFT, store, cb);
        Kit.buff(caster, Kit.HASTE, SEC, cb);
        return null;
    }
}
