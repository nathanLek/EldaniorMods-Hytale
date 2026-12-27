package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Tir Perforant (Combat, Common ; Tireur) : fleche (modele de fleche, deplacee par le code) qui traverse les
 * ennemis sur 30 blocs : 45 a chacun.
 * Fiche de conception : scripts/runes/specs/Rune_TirPerforant.json
 */
public final class TirPerforant implements RuneSpell {

    private static final double RANGE = 30, SPEED = 45, HIT_RADIUS = 0.9;
    private static final float DAMAGE = 45f;
    private static final String CAUSE = "Physical";

    private static final String CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_HIT = "Impact_Critical";
    private static final String SFX_HIT = "SFX_Daggers_T2_Stab_Impact";

    @Override public String id() { return "TirPerforant"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.Bolt b = new Kit.Bolt(CARRIER, new Vector3d(pos).add(0, 1.5, 0), SpellFx.lookDirection(caster, store), SPEED, RANGE, HIT_RADIUS, null);
        b.onHit = (e, _, s, c) -> { Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, s, c); return false; };
        return new Kit.Volley(3_000).add(b, 0);
    }
}
