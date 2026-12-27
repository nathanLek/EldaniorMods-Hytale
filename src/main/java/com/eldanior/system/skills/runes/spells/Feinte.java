package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Feinte (Combat, Common ; Duelliste) : pas de cote de 4 blocs perpendiculaire au regard (a gauche, a droite
 * accroupi) ; le prochain coup dans les 3 s inflige le double de ses degats (echo egal au coup).
 * Fiche de conception : scripts/runes/specs/Rune_Feinte.json
 */
public final class Feinte implements RuneSpell {

    private static final double STEP = 4;
    private static final long WINDOW_MS = 3_000;
    private static final String CAUSE = "Physical";

    private static final String FX_STEP = "Chronos_Afterimage", FX_HIT = "Impact_Critical";
    private static final String SFX_STEP = "SFX_Daggers_T1_Pounce", SFX_HIT = "SFX_Sword_T2_Impact";

    @Override public String id() { return "Feinte"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d f = SpellFx.forward(caster, store);
        Vector3d side = Kit.crouching(caster, store) ? new Vector3d(-f.z, 0, f.x) : new Vector3d(f.z, 0, -f.x);
        Vector3d to = Kit.freeAlong(SpellFx.world(store), pos, side, STEP);
        SpellFx.fx(FX_STEP, Kit.chest(pos), 1.0f, store, cb);
        Kit.blink(caster, to, null, store, cb);
        SpellFx.sound(SFX_STEP, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Window {
        Active() { super(WINDOW_MS, 0); }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Kit.echo(caster, target, CAUSE, amount, cb);
            Vector3d c = Kit.chestOf(target, store);
            if (c != null) { SpellFx.fx(FX_HIT, c, 1.0f, store, cb); SpellFx.sound(SFX_HIT, c, cb); }
            return true;
        }
    }
}
