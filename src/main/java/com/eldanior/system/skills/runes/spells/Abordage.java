package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Abordage (Combat, Rare ; Corsaire) : grappin sur l'ennemi vise (18 blocs) ; le lanceur se hisse jusqu'a lui
 * (charge qui s'arrete au premier ennemi) : 150, projete et etourdi 1 s.
 * Fiche de conception : scripts/runes/specs/Rune_Abordage.json
 */
public final class Abordage implements RuneSpell {

    private static final double RANGE = 18, SPEED = 24, HIT_RADIUS = 1.6;
    private static final float DAMAGE = 150f;
    private static final long STUN_MS = 1_000;
    private static final String CAUSE = "Physical";

    private static final String FX_ROPE = "Block_Break_Dust", FX_HIT = "Impact_Sword_Charged";
    private static final String SFX_SHOT = "SFX_Ability_Chainhook_Shot", SFX_HIT = "SFX_Ability_Chainhook_Hit";

    @Override public String id() { return "Abordage"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d tp = SpellFx.position(t, store);
        if (pos == null || tp == null) return null;
        Kit.trail(FX_ROPE, Kit.chest(pos), Kit.chest(tp), 1.0, 0.4f, store, cb);
        SpellFx.sound(SFX_SHOT, pos, cb);
        double dist = Math.max(2, SpellFx.horizontalDistance(pos, tp));
        return new Kit.Charge(pos, new Vector3d(tp).sub(pos), dist + 1, SPEED, HIT_RADIUS, true) {
            @Override
            void onHit(Ref<EntityStore> c, Ref<EntityStore> e, Vector3d at, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
                Kit.hit(c, e, CAUSE, DAMAGE, new Vector3d(dir).mul(4).add(0, 8, 0), FX_HIT, SFX_HIT, s, b);
                Kit.stun(e, STUN_MS, s, b);
            }
        }.launch(caster, store, cb);
    }
}
