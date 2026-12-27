package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Sceau du Templier (Lumiere, Rare ; Templier) : cercle consacre de 5 blocs pendant 6 s au point du lanceur ;
 * ennemis 20 toutes les 0,5 s (x2 morts-vivants), allies dedans -20 % de degats subis (effet rafraichi).
 * Fiche de conception : scripts/runes/specs/Rune_SceauDuTemplier.json
 */
public final class SceauDuTemplier implements RuneSpell {

    private static final long DURATION_MS = 6_000, EVERY_MS = 500;
    private static final double RADIUS = 5;
    private static final float DAMAGE = 20f, UNDEAD_MULT = 2f;
    private static final int ALLY_GUARD = 20;
    private static final String CAUSE = "Elemental";

    private static final String FX_RING = "Eldanior_Pas_Celeste", FX_HIT = "Bifrost_Divine", FX_PLANT = "Bifrost_Pillar";
    private static final String SFX_PLANT = "SFX_Longsword_Special_Impact", SFX_HUM = "SFX_Deployable_Totem_Heal_Spawn";

    @Override public String id() { return "SceauDuTemplier"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_PLANT, pos, 0.8f, store, cb);
        SpellFx.sound(SFX_PLANT, pos, cb);
        SpellFx.sound(SFX_HUM, pos, cb);
        return new Active(pos);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d center;
        int n;
        Active(Vector3d center) { super(DURATION_MS, EVERY_MS); this.center = center; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (n++ % 2 == 0) Kit.ring(FX_RING, center, RADIUS, 10, 0.6f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, center, RADIUS, store)) {
                float d = SpellFx.isUndead(e, store) ? DAMAGE * UNDEAD_MULT : DAMAGE;
                Kit.hit(caster, e, CAUSE, Degats.rapport(d, DAMAGE), null, FX_HIT, null, store, cb);
            }
            for (Ref<EntityStore> a : SpellFx.alliesAround(caster, center, RADIUS, store))
                Kit.buff(a, Kit.guard(ALLY_GUARD), 0.8f, cb);
            return false;
        }
    }
}
