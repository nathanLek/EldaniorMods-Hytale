package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Breche (Combat, Rare ; Avant-Garde) : charge de 10 blocs a travers les ennemis ; chacun subit 150, est
 * ecarte sur le cote (du cote ou il se trouve) et ralenti 2 s.
 * Fiche de conception : scripts/runes/specs/Rune_Breche.json
 */
public final class Breche implements RuneSpell {

    private static final double RANGE = 10, SPEED = 18, HIT_RADIUS = 1.7, SIDE_PUSH = 9;
    private static final float DAMAGE = 150f, SLOW_SEC = 2f;
    private static final String CAUSE = "Physical";

    private static final String FX_HIT = "Impact_Sword_Charged", FX_TRAIL = "Gaia_Dust_Burst";
    private static final String SFX_GO = "SFX_Light_Melee_T2_Lunge", SFX_HIT = "SFX_Battleaxe_T2_Impact";

    @Override public String id() { return "Breche"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound(SFX_GO, pos, cb);
        return new Kit.Charge(pos, SpellFx.forward(caster, store), RANGE, SPEED, HIT_RADIUS, false) {
            @Override
            void onHit(Ref<EntityStore> c, Ref<EntityStore> e, Vector3d at, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
                Vector3d p = SpellFx.position(e, s);
                Vector3d side = new Vector3d(dir.z, 0, -dir.x);
                if (p != null && side.dot(new Vector3d(p).sub(at)) < 0) side.negate();
                Kit.hit(c, e, CAUSE, DAMAGE, side.mul(SIDE_PUSH).add(new Vector3d(dir).mul(2)).add(0, 3, 0), FX_HIT, SFX_HIT, s, b);
                Kit.slow(e, SLOW_SEC, b);
            }

            @Override String trailFx() { return FX_TRAIL; }
        }.launch(caster, store, cb);
    }
}
