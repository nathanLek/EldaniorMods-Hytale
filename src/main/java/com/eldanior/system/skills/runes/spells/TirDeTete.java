package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Tir de Tete (Combat, Rare ; Franc-Tireur) : tir vise (40 blocs) : 180 au premier ennemi, 270 s'il etait a plus
 * de 15 blocs du lanceur.
 * Fiche de conception : scripts/runes/specs/Rune_TirDeTete.json
 */
public final class TirDeTete implements RuneSpell {

    private static final double RANGE = 40, SPEED = 60, HIT_RADIUS = 0.8, FAR = 15;
    private static final float DAMAGE = 180f, FAR_DAMAGE = 270f;
    private static final String CAUSE = "Physical";

    private static final String CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_HIT = "Critical_Hit_Blood", FX_FAR = "Impact_Critical";
    private static final String SFX_HIT = "SFX_Ability_Charged_Shot_Crack";

    @Override public String id() { return "TirDeTete"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d from = new Vector3d(pos).add(0, 1.5, 0);
        Kit.Bolt b = new Kit.Bolt(CARRIER, from, SpellFx.lookDirection(caster, store), SPEED, RANGE, HIT_RADIUS, null);
        b.onHit = (e, at, s, c) -> {
            boolean far = at.distance(from) > FAR;
            Kit.hit(caster, e, CAUSE, Degats.rapport(far ? FAR_DAMAGE : DAMAGE, DAMAGE), null, far ? FX_FAR : FX_HIT, SFX_HIT, s, c);
            return true;
        };
        return new Kit.Volley(3_000).add(b, 0);
    }
}
