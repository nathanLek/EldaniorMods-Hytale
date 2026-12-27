package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Danse des Lames (Combat, Rare ; Maitre des Lames) : 2 s de lames tournoyantes : 35 toutes les 0,33 s aux
 * ennemis a 3,5 blocs (6 impulsions, 210 au plus), hate pendant la danse.
 * Fiche de conception : scripts/runes/specs/Rune_DanseDesLames.json
 */
public final class DanseDesLames implements RuneSpell {

    private static final long DURATION_MS = 2_000, EVERY_MS = 333;
    private static final double RADIUS = 3.5;
    private static final float DAMAGE = 35f;
    private static final String CAUSE = "Physical";

    private static final String FX_SPIN = "Daggers_Signature_Slash", FX_HIT = "Impact_Dagger_Slash";
    private static final String SFX_SPIN = "SFX_Daggers_T2_Slash_Impact";

    @Override public String id() { return "DanseDesLames"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (SpellFx.position(caster, store) == null) return null;
        Kit.buff(caster, Kit.HASTE, DURATION_MS / 1000f, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int n;
        Active() { super(DURATION_MS + 50, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            double a = n++ * 2.1;
            SpellFx.fx(FX_SPIN, Kit.chest(pos).add(Math.cos(a) * 1.5, 0, Math.sin(a) * 1.5), 0.9f, store, cb);
            SpellFx.sound(SFX_SPIN, pos, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, null, store, cb);
            return false;
        }
    }
}
