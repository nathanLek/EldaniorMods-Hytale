package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune du Repli Sylvestre (Combat, Common ; Eclaireur Sylvestre) : gerbe de feuilles au point de depart (ennemis a 3
 * blocs aveugles et ralentis 2 s), bond de 6 blocs en arriere, 3 s de hate.
 * Fiche de conception : scripts/runes/specs/Rune_RepliSylvestre.json
 */
public final class RepliSylvestre implements RuneSpell {

    private static final double RADIUS = 3, BACK_SPEED = 13, LIFT = 6;
    private static final float DEBUFF_SEC = 2f, HASTE_SEC = 3f;

    private static final String FX_LEAVES = "Block_Break_Leaves";
    private static final String SFX_LEAVES = "SFX_Leaves_Break";

    @Override public String id() { return "RepliSylvestre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.scatter(FX_LEAVES, pos, RADIUS, 8, 1.2f, store, cb);
        SpellFx.sound(SFX_LEAVES, pos, cb);
        for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
            Kit.slow(e, DEBUFF_SEC, cb);
            Statuts.apply(e, store, StatutType.AVEUGLE, DEBUFF_SEC, 1, caster);
        }
        Kit.dash(caster, SpellFx.forward(caster, store).negate(), BACK_SPEED, LIFT, store, cb);
        Kit.buff(caster, Kit.HASTE, HASTE_SEC, cb);
        return null;
    }
}
