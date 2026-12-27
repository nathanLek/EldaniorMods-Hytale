package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Larcin (Combat, Common ; Voleur) : coup leste sur l'ennemi devant (4 blocs) : 45 ; il est ralenti 3 s et le
 * lanceur gagne 3 s de hate.
 * Fiche de conception : scripts/runes/specs/Rune_Larcin.json
 */
public final class Larcin implements RuneSpell {

    private static final double RANGE = 4.5;
    private static final float DAMAGE = 45f, SEC = 3f;
    private static final String CAUSE = "Physical";

    private static final String FX_HIT = "Impact_Dagger_Slash", FX_STEAL = "Chronos_Gold";
    private static final String SFX_HIT = "SFX_Daggers_T2_Slash_Impact";

    @Override public String id() { return "Larcin"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        if (t == null) return null;
        Kit.hit(caster, t, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, store, cb);
        Kit.slow(t, SEC, cb);
        Kit.buff(caster, Kit.HASTE, SEC, cb);
        Vector3d c = Kit.chestOf(caster, store);
        if (c != null) SpellFx.fx(FX_STEAL, c, 0.5f, store, cb);
        return null;
    }
}
