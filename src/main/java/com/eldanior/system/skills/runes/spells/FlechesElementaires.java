package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.Set;

/**
 * Rune des Fleches Elementaires (Foudre, Epic ; Tireur Elementaire) : trois fleches vers l'ennemi vise (30 blocs) :
 * feu (120 + brulure 4 s, 10 toutes les 0,5 s), glace (120 + ralenti 3 s), foudre (120 + arc sur 2 ennemis a 6 blocs, 80).
 * Fiche de conception : scripts/runes/specs/Rune_FlechesElementaires.json
 */
public final class FlechesElementaires implements RuneSpell {

    private static final double RANGE = 30, SPEED = 42, HIT_RADIUS = 0.9, JUMP = 6;
    private static final float DAMAGE = 120f, BURN = 10f, JUMP_DAMAGE = 80f, SLOW_SEC = 3f;
    private static final int BURN_TICKS = 8;

    private static final String CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_FIRE = "Impact_Fire", FX_ICE = "Ability_Ice_Impact", FX_ARC = "Taranis_Electric_Burst";
    private static final String SFX_FIRE = "SFX_Flame_Ignite", SFX_ICE = "SFX_Ice_Break", SFX_ZAP = "SFX_Emit_Goblin_Electric_Fence_Zap";

    @Override public String id() { return "FlechesElementaires"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d from = new Vector3d(pos).add(0, 1.5, 0), tc = Kit.chestOf(t, store);
        Vector3d dir = tc != null ? new Vector3d(tc).sub(from) : SpellFx.lookDirection(caster, store);
        Kit.Volley v = new Kit.Volley(4_000);
        for (int k = 0; k < 3; k++) {
            final int kind = k;
            Kit.Bolt b = new Kit.Bolt(CARRIER, from, dir, SPEED, RANGE + 3, HIT_RADIUS, kind == 0 ? FX_FIRE : kind == 1 ? FX_ICE : FX_ARC);
            b.homing = t;
            b.onHit = (e, _, s, c) -> {
                switch (kind) {
                    case 0 -> { Kit.hit(caster, e, "Fire", DAMAGE, null, FX_FIRE, SFX_FIRE, s, c); v.dots.add(e, BURN, BURN_TICKS, "Fire", FX_FIRE); }
                    case 1 -> { Kit.hit(caster, e, "Ice", DAMAGE, null, FX_ICE, SFX_ICE, s, c); Kit.slow(e, SLOW_SEC, c); }
                    default -> {
                        Kit.hit(caster, e, "Lightning", DAMAGE, null, FX_ARC, SFX_ZAP, s, c);
                        Vector3d ec = Kit.chestOf(e, s);
                        Ref<EntityStore> n1 = ec == null ? null : Kit.nearest(caster, ec, JUMP, Set.of(e), s);
                        Ref<EntityStore> n2 = n1 == null ? null : Kit.nearest(caster, ec, JUMP, Set.of(e, n1), s);
                        for (Ref<EntityStore> nn : java.util.Arrays.asList(n1, n2)) {
                            Vector3d nc = Kit.chestOf(nn, s);
                            if (nc == null) continue;
                            SpellFx.arc(FX_ARC, ec, nc, 0.4f, s, c);
                            Kit.hit(caster, nn, "Lightning", JUMP_DAMAGE, null, null, null, s, c);
                        }
                    }
                }
                return true;
            };
            v.add(b, k * 120L);
        }
        return v;
    }
}
