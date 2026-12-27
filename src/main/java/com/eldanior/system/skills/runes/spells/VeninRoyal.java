package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune du Venin Royal (Combat, Unique ; Seigneur du Poison) : vague de venin a 10 blocs : poison 10 s (25 toutes les
 * 0,5 s, 500 au plus), ralentis 10 s et statut Affaibli 10 s.
 * Fiche de conception : scripts/runes/specs/Rune_VeninRoyal.json
 */
public final class VeninRoyal implements RuneSpell {

    private static final double RADIUS = 10;
    private static final float DAMAGE = 25f, SEC = 10f;
    private static final int TICKS = 20;
    private static final String CAUSE = "Poison";

    private static final String FX_WAVE = "Impact_Poison", FX_SPLASH = "Item_Break_GlassPoison";
    private static final String SFX_WAVE = "SFX_Ability_Poison_Imbue";

    @Override public String id() { return "VeninRoyal"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        for (double r = 2; r <= RADIUS; r += 2.5) Kit.ring(FX_WAVE, pos, r, (int) (r * 2), 0.8f, store, cb);
        SpellFx.sound(SFX_WAVE, pos, cb);
        Kit.Dots dots = new Kit.Dots();
        for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
            dots.add(e, DAMAGE, TICKS, CAUSE, FX_WAVE);
            Kit.slow(e, SEC, cb);
            Statuts.apply(e, store, StatutType.AFFAIBLI, SEC, 1, caster);
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) SpellFx.fx(FX_SPLASH, c, 0.8f, store, cb);
        }
        return dots.list.isEmpty() ? null : new Kit.DotOnly(dots);
    }
}
