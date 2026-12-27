package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Carreau Assommant (Combat, Common ; Arbaletrier) : carreau (25 blocs) : 55 au premier ennemi, etourdi 0,5 s.
 * Fiche de conception : scripts/runes/specs/Rune_CarreauAssommant.json
 */
public final class CarreauAssommant implements RuneSpell {

    private static final double RANGE = 25, SPEED = 40, HIT_RADIUS = 0.9;
    private static final float DAMAGE = 55f;
    private static final long STUN_MS = 500;
    private static final String CAUSE = "Bludgeoning";

    private static final String CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_HIT = "Impact_Critical";
    private static final String SFX_HIT = "SFX_Golem_Earth_Swing_Impact";

    @Override public String id() { return "CarreauAssommant"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.Bolt b = new Kit.Bolt(CARRIER, new Vector3d(pos).add(0, 1.5, 0), SpellFx.lookDirection(caster, store), SPEED, RANGE, HIT_RADIUS, null);
        b.onHit = (e, _, s, c) -> { Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, s, c); Kit.stun(e, STUN_MS, s, c); return true; };
        return new Kit.Volley(3_000).add(b, 0);
    }
}
