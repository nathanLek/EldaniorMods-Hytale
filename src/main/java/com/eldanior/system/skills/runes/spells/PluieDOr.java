package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Rune de la Pluie d'Or (Lumiere, Epique ; Baron de l'Or) : pluie d'or au point vise (25 blocs), rayon 6, 6 s : 40 toutes
 * les 0,5 s aux ennemis dedans, ralentis ; allies dedans +1 % de PV par impulsion.
 * Fiche de conception : scripts/runes/specs/Rune_PluieDOr.json
 */
public final class PluieDOr implements RuneSpell {

    private static final double RANGE = 25, RADIUS = 6;
    private static final long DURATION_MS = 6_000, EVERY_MS = 500;
    private static final float DAMAGE = 40f, REGEN = 0.01f, SLOW_SEC = 1f;
    private static final int DROPS = 6;
    private static final String CAUSE = "Elemental";

    private static final String FX_COIN = "Chronos_Gold", FX_LAND = "Block_Break_Treasure", FX_OPEN = "Bifrost_Divine";
    private static final String SFX_COINS = "SFX_Coins_Hit", SFX_LAND = "SFX_Coins_Land";

    @Override public String id() { return "PluieDOr"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d aim = Kit.aim(caster, store, RANGE);
        if (aim == null) return null;
        SpellFx.fx(FX_OPEN, new Vector3d(aim).add(0, 8, 0), 1.0f, store, cb);
        return new Active(aim);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d center;
        Active(Vector3d center) { super(DURATION_MS, EVERY_MS); this.center = center; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            var world = SpellFx.world(store);
            for (int k = 0; k < DROPS; k++) {
                double a = rng.nextDouble(Math.PI * 2), d = RADIUS * Math.sqrt(rng.nextDouble());
                Vector3d p = SpellFx.ground(world, new Vector3d(center).add(Math.cos(a) * d, 3, Math.sin(a) * d));
                if (p == null) continue;
                Kit.trail(FX_COIN, new Vector3d(p).add(0, 7, 0), p, 2.5, 0.35f, store, cb);
                SpellFx.fx(FX_LAND, p, 0.6f, store, cb);
            }
            SpellFx.sound(rng.nextBoolean() ? SFX_COINS : SFX_LAND, center, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, center, RADIUS, store)) {
                Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                Kit.slow(e, SLOW_SEC, store);
            }
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, center, RADIUS, store)) Kit.healPct(al, REGEN, store);
            return false;
        }
    }
}
