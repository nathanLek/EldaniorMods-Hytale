package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Bat de Mule (Combat, Commune ; Caravanier) : vous et vos allies a 8 blocs : hate et +10 % de resistance 4 s.
 * Fiche de conception : scripts/runes/specs/Rune_BatDeMule.json
 */
public final class BatDeMule implements RuneSpell {

    private static final double RADIUS = 8;
    private static final float SEC = 4f;

    private static final String FX_SELF = "Gaia_Dust_Burst", FX_ALLY = "Block_Hit_Dust";
    private static final String SFX_CALL = "SFX_Shield_T1_Impact";

    @Override public String id() { return "BatDeMule"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_SELF, pos, 0.8f, store, cb);
        SpellFx.sound(SFX_CALL, pos, cb);
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
            Kit.buff(al, Kit.HASTE, SEC, store);
            Kit.buff(al, Kit.guard(10), SEC, store);
            Vector3d p = SpellFx.position(al, store);
            if (p != null) SpellFx.fx(FX_ALLY, p, 0.8f, store, cb);
        }
        return null;
    }
}
