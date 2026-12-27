package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Dague Empoisonnee (Combat, Common ; Empoisonneur) : dague lancee (20 blocs, projectile du code) : 30 au
 * premier ennemi, puis poison 4 s (5 toutes les 0,5 s).
 * Fiche de conception : scripts/runes/specs/Rune_DagueEmpoisonnee.json
 */
public final class DagueEmpoisonnee implements RuneSpell {

    private static final double RANGE = 20, SPEED = 30, HIT_RADIUS = 0.8;
    private static final float DAMAGE = 30f, POISON = 5f;
    private static final int POISON_TICKS = 8;

    private static final String FX_TRAIL = "Impact_Poison", FX_HIT = "Impact_Dagger_Slash";
    private static final String SFX_HIT = "SFX_Daggers_T2_Stab_Impact", SFX_POISON = "SFX_Ability_Poison_Imbue";

    @Override public String id() { return "DagueEmpoisonnee"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.Volley v = new Kit.Volley(5_000);
        Kit.Bolt b = new Kit.Bolt(null, new Vector3d(pos).add(0, 1.5, 0), SpellFx.lookDirection(caster, store), SPEED, RANGE, HIT_RADIUS, FX_TRAIL);
        b.onHit = (e, at, s, c) -> {
            Kit.hit(caster, e, "Physical", DAMAGE, null, FX_HIT, SFX_HIT, s, c);
            SpellFx.sound(SFX_POISON, at, c);
            v.dots.add(e, POISON, POISON_TICKS, "Poison", FX_TRAIL);
            return true;
        };
        return v.add(b, 0);
    }
}
