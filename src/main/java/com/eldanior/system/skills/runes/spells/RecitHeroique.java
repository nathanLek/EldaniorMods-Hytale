package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Recit Heroique (Combat, Commune ; Conteur) : vous et vos allies a 10 blocs : +10 % de degats et +10 % de resistance 5 s.
 * Fiche de conception : scripts/runes/specs/Rune_RecitHeroique.json
 */
public final class RecitHeroique implements RuneSpell {

    private static final double RADIUS = 10;
    private static final float SEC = 5f;
    private static final String FX_TALE = "Chronos_Gold", FX_ALLY = "Bifrost_Divine";
    private static final String SFX_TALE = "SFX_Arcane_Workbench_Craft";

    @Override public String id() { return "RecitHeroique"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_TALE, Kit.chest(pos), 0.8f, store, cb);
        SpellFx.sound(SFX_TALE, pos, cb);
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
            Kit.buff(al, Kit.force(10), SEC, store);
            Kit.buff(al, Kit.guard(10), SEC, store);
            Vector3d c = Kit.chestOf(al, store);
            if (c != null) SpellFx.fx(FX_ALLY, c, 0.35f, store, cb);
        }
        return null;
    }
}
