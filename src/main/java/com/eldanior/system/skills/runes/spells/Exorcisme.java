package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Exorcisme (Lumiere, Commune ; Exorciste) : eclat sacre sur l'ennemi vise (15 blocs) : 50, 100 contre un
 * mort-vivant.
 * Fiche de conception : scripts/runes/specs/Rune_Exorcisme.json
 */
public final class Exorcisme implements RuneSpell {

    private static final double RANGE = 15;
    private static final float DAMAGE = 50f, UNDEAD = 100f;
    private static final String CAUSE = "Elemental";
    private static final String FX_HIT = "Bifrost_Divine", FX_TRAIL = "Apollo_Heal_Pulse";
    private static final String SFX_HIT = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "Exorcisme"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d c = Kit.chestOf(t, store);
        if (pos == null || c == null) return null;
        Kit.trail(FX_TRAIL, Kit.chest(pos), c, 2.0, 0.3f, store, cb);
        Kit.hit(caster, t, CAUSE, Degats.rapport(SpellFx.isUndead(t, store) ? UNDEAD : DAMAGE, DAMAGE), null, FX_HIT, SFX_HIT, store, cb);
        return null;
    }
}
