package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Saga de Guerre (Combat, Rare ; Skalde) : cri : 60 aux ennemis a 5 blocs ; vous et vos allies a 12 blocs : +20 % de degats et hate 6 s.
 * Fiche de conception : scripts/runes/specs/Rune_SagaDeGuerre.json
 */
public final class SagaDeGuerre implements RuneSpell {

    private static final double SHOUT = 5, RADIUS = 12;
    private static final float DAMAGE = 60f, SEC = 6f;
    private static final String CAUSE = "Physical";
    private static final String FX_SHOUT = "Chaos_Shockwave";
    private static final String SFX_SHOUT = "SFX_Gobliterator_Arena_Horn";

    @Override public String id() { return "SagaDeGuerre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_SHOUT, pos, 0.7f, store, cb);
        SpellFx.sound2dNear(SFX_SHOUT, pos, RADIUS, store);
        for (Ref<EntityStore> e : Kit.sphere(caster, pos, SHOUT, store)) {
            Vector3d p = SpellFx.position(e, store);
            Kit.hit(caster, e, CAUSE, DAMAGE, p == null ? null : Kit.away(pos, p, 4, 3), null, null, store, cb);
        }
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
            Kit.buff(al, Kit.force(20), SEC, store);
            Kit.buff(al, Kit.HASTE, SEC, store);
        }
        return null;
    }
}
