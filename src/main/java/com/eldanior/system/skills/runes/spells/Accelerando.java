package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Accelerando (Temps, Rare ; Virtuose) : vous et vos allies a 10 blocs hate 6 s ; ennemis a 10 blocs ralentis 4 s.
 * Fiche de conception : scripts/runes/specs/Rune_Accelerando.json
 */
public final class Accelerando implements RuneSpell {

    private static final double RADIUS = 10;
    private static final float HASTE_SEC = 6f, SLOW_SEC = 4f;
    private static final String FX_TEMPO = "Chronos_Burst", FX_SLOW = "Chronos_Afterimage";
    private static final String SFX_TEMPO = "SFX_Arcane_Workbench_Craft";

    @Override public String id() { return "Accelerando"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_TEMPO, Kit.chest(pos), 1.0f, store, cb);
        SpellFx.sound(SFX_TEMPO, pos, cb);
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) Kit.buff(al, Kit.HASTE, HASTE_SEC, store);
        for (Ref<EntityStore> e : Kit.sphere(caster, pos, RADIUS, store)) {
            Kit.slow(e, SLOW_SEC, store);
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) SpellFx.fx(FX_SLOW, c, 0.5f, store, cb);
        }
        return null;
    }
}
