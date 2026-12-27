package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Forge du Monde (Feu, Legendaire ; Forgeron des Mondes) : forge ardente au point vise (25 blocs) : trois coups
 * de marteau en 3 s, 300 a 6 blocs chacun, le dernier 700 et etourdit 2 s ; le sol brule 6 s (30 toutes les 0,5 s).
 * Fiche de conception : scripts/runes/specs/Rune_ForgeDuMonde.json
 */
public final class ForgeDuMonde implements RuneSpell {

    private static final double RANGE = 25, RADIUS = 6;
    private static final int STRIKES = 3;
    private static final long STRIKE_MS = 1_000, BURN_MS = 6_000, EVERY_MS = 500, STUN_MS = 2_000;
    private static final float DAMAGE = 300f, LAST = 700f, BURN = 30f;
    private static final String CAUSE = "Fire";

    private static final String FX_LIGHT = "Block_Land_Lava_Hard", FX_STRIKE = "Gobliterator_Furnace_Blast", FX_PILLAR = "Muspelheim_Fire_Pillar",
            FX_BURN = "Impact_Fire", FX_SPARK = "Chronos_Gold";
    private static final String SFX_LIGHT = "SFX_Flame_Ignite", SFX_STRIKE = "SFX_Golem_Earth_Slam_Impact", SFX_BURST = "SFX_Gobliterator_Furnace_Burst";

    @Override public String id() { return "ForgeDuMonde"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d aim = Kit.aim(caster, store, RANGE);
        if (aim == null) return null;
        Vector3d at = SpellFx.ground(SpellFx.world(store), new Vector3d(aim).add(0, 1, 0));
        if (at == null) at = aim;
        SpellFx.fx(FX_LIGHT, at, 1.2f, store, cb);
        SpellFx.sound(SFX_LIGHT, at, cb);
        return new Active(at);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d at;
        int struck;
        Active(Vector3d at) { super(STRIKE_MS * STRIKES + BURN_MS, EVERY_MS); this.at = at; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (struck < STRIKES && elapsed(now) >= (struck + 1) * STRIKE_MS) strike(caster, ++struck == STRIKES, store, cb);
            return false;
        }

        private void strike(Ref<EntityStore> caster, boolean last, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx(FX_STRIKE, at, last ? 1.6f : 1.1f, store, cb);
            SpellFx.fx(FX_SPARK, new Vector3d(at).add(0, 1, 0), 0.8f, store, cb);
            if (last) SpellFx.fx(FX_PILLAR, at, 1.2f, store, cb);
            SpellFx.sound(SFX_STRIKE, at, cb);
            if (last) SpellFx.sound(SFX_BURST, at, cb);
            SpellFx.shake(at, 20, "Impact_Strong", store);
            for (Ref<EntityStore> e : Kit.sphere(caster, at, RADIUS, store)) {
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, CAUSE, Degats.rapport(last ? LAST : DAMAGE, DAMAGE), p == null ? null : Kit.away(at, p, last ? 6 : 3, last ? 7 : 4), null, null, store, cb);
                if (last) Kit.stun(e, STUN_MS, store, cb);
            }
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (struck < STRIKES) return false;
            Kit.scatter(FX_BURN, at, RADIUS * 0.8, 4, 0.7f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, at, RADIUS, store)) Kit.hit(caster, e, CAUSE, Degats.effet(BURN), null, null, null, store, cb);
            return false;
        }
    }
}
