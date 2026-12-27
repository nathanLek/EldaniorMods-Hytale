package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune de la Priere du Matin (Lumiere, Commune ; Acolyte) : vous et vos allies a 6 blocs : purges des effets de combat et
 * +5 % de PV.
 * Fiche de conception : scripts/runes/specs/Rune_PriereDuMatin.json
 */
public final class PriereDuMatin implements RuneSpell {

    private static final double RADIUS = 6;
    private static final float HEAL = 0.05f;
    private static final String FX_PRAY = "Apollo_Heal_Pulse", FX_ALLY = "Bifrost_Divine";
    private static final String SFX_PRAY = "SFX_Deployable_Totem_Heal_Spawn";

    @Override public String id() { return "PriereDuMatin"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_PRAY, pos, 0.8f, store, cb);
        SpellFx.sound(SFX_PRAY, pos, cb);
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
            Statuts.purgeCombat(al, store);
            Kit.healPct(al, HEAL, store);
            Vector3d c = Kit.chestOf(al, store);
            if (c != null) SpellFx.fx(FX_ALLY, c, 0.4f, store, cb);
        }
        return null;
    }
}
