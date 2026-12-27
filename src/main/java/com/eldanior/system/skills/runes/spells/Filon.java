package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Filon (Terre, Commune ; Prospecteur) : coup au sol : un filon eclate en cone sur 6 blocs devant vous : 45 et
 * projetes en l'air.
 * Fiche de conception : scripts/runes/specs/Rune_Filon.json
 */
public final class Filon implements RuneSpell {

    private static final double RANGE = 6, HALF_DEG = 35;
    private static final float DAMAGE = 45f;
    private static final String CAUSE = "Earth";

    private static final String FX_ROCK = "Block_Break_Stone", FX_GOLD = "Block_Break_Treasure", FX_DUST = "Gaia_Dust_Burst";
    private static final String SFX_SLAM = "SFX_Golem_Earth_Stomp_Impact";

    @Override public String id() { return "Filon"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Vector3d fwd = SpellFx.forward(caster, store);
        if (pos == null || fwd == null) return null;
        var world = SpellFx.world(store);
        SpellFx.sound(SFX_SLAM, pos, cb);
        for (int k = 1; k <= 3; k++) {
            Vector3d p = SpellFx.ground(world, new Vector3d(pos).add(new Vector3d(fwd).mul(k * 2.0)).add(0, 2, 0));
            if (p == null) continue;
            SpellFx.fx(FX_ROCK, p, 1.0f, store, cb);
            SpellFx.fx(k == 3 ? FX_GOLD : FX_DUST, p, 0.6f, store, cb);
        }
        for (Ref<EntityStore> e : Kit.cone(caster, pos, fwd, RANGE, HALF_DEG, store)) {
            Kit.hit(caster, e, CAUSE, DAMAGE, new Vector3d(fwd).mul(1.5).add(0, 7, 0), null, null, store, cb);
        }
        return null;
    }
}
