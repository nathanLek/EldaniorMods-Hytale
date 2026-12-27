package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune des Shurikens (Combat, Rare ; Ninja) : trois shurikens en eventail (-12, 0, +12 degres ; 25 blocs) : 70 chacun
 * au premier ennemi touche, saignement 3 s (6 toutes les 0,5 s).
 * Fiche de conception : scripts/runes/specs/Rune_Shuriken.json
 */
public final class Shuriken implements RuneSpell {

    private static final double RANGE = 25, SPEED = 32, HIT_RADIUS = 0.9, SPREAD_DEG = 12;
    private static final float DAMAGE = 70f, BLEED = 6f;
    private static final int BLEED_TICKS = 6;
    private static final String CAUSE = "Physical";

    private static final String CARRIER = "Projectile_Config_Katanas_Croix";
    private static final String FX_HIT = "Impact_Dagger_Slash", FX_BLEED = "Critical_Hit_Blood";
    private static final String SFX_THROW = "SFX_Goblin_Feastmaster_Whoosh_Quick", SFX_HIT = "SFX_Daggers_T2_Stab_Impact";

    @Override public String id() { return "Shuriken"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d look = SpellFx.lookDirection(caster, store);
        SpellFx.sound(SFX_THROW, pos, cb);
        Kit.Volley v = new Kit.Volley(5_000);
        for (int k = -1; k <= 1; k++) {
            double a = Math.toRadians(SPREAD_DEG * k), cos = Math.cos(a), sin = Math.sin(a);
            Vector3d dir = new Vector3d(look.x * cos - look.z * sin, look.y, look.x * sin + look.z * cos);
            Kit.Bolt b = new Kit.Bolt(CARRIER, new Vector3d(pos).add(0, 1.5, 0), dir, SPEED, RANGE, HIT_RADIUS, null);
            b.onHit = (e, _, s, c) -> {
                Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, s, c);
                v.dots.add(e, BLEED, BLEED_TICKS, CAUSE, FX_BLEED);
                return true;
            };
            v.add(b, 0);
        }
        return v;
    }
}
