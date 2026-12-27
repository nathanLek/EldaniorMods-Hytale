package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Rune de la Pluie Celeste (Lumiere, Legendaire ; Ascendant de l'Arc) : 8 s de fleches de lumiere au point vise (40 blocs,
 * rayon 10) : 3 impacts toutes les 0,25 s, 60 a 1,5 bloc de chacun ; allies dans la zone +2 % de PV par seconde ; a la
 * fin, colonne de lumiere : 600 a 5 blocs du centre.
 * Fiche de conception : scripts/runes/specs/Rune_PluieCeleste.json
 */
public final class PluieCeleste implements RuneSpell {

    private static final double RANGE = 40, RADIUS = 10, SPLASH = 1.5, PILLAR = 5, SKY = 12;
    private static final long DURATION_MS = 8_000, EVERY_MS = 250;
    private static final int PER_PULSE = 3, HEAL_EVERY = 4;
    private static final float DAMAGE = 60f, PILLAR_DAMAGE = 600f, REGEN = 0.02f;
    private static final String CAUSE = "Elemental";

    private static final String FX_ARROW = "Apollo_Heal_Pulse", FX_IMPACT = "Bifrost_Divine", FX_PILLAR = "Bifrost_Pillar", FX_WAVE = "Chaos_Shockwave";
    private static final String SFX_IMPACT = "SFX_Arrow_Frost_Hit", SFX_PILLAR = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "PluieCeleste"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d at = Kit.aim(caster, store, RANGE);
        if (at == null) return null;
        SpellFx.fx(FX_PILLAR, at, 0.6f, store, cb);
        return new Active(at);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d center;
        int n;
        Active(Vector3d center) { super(DURATION_MS, EVERY_MS); this.center = center; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            var world = SpellFx.world(store);
            for (int k = 0; k < PER_PULSE; k++) {
                double a = rng.nextDouble(Math.PI * 2), d = RADIUS * Math.sqrt(rng.nextDouble());
                Vector3d p = SpellFx.ground(world, new Vector3d(center).add(Math.cos(a) * d, 3, Math.sin(a) * d));
                if (p == null) continue;
                Kit.trail(FX_ARROW, new Vector3d(p).add(0, SKY, 0), p, 3.0, 0.3f, store, cb);
                SpellFx.fx(FX_IMPACT, p, 0.5f, store, cb);
                if (k == 0) SpellFx.sound(SFX_IMPACT, p, cb);
                for (Ref<EntityStore> e : Kit.sphere(caster, new Vector3d(p).add(0, 0.5, 0), SPLASH, store)) Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
            }
            if (++n % HEAL_EVERY == 0) for (Ref<EntityStore> al : SpellFx.alliesAround(caster, center, RADIUS, store)) Kit.healPct(al, REGEN, store);
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx(FX_PILLAR, center, 1.6f, store, cb);
            SpellFx.fx(FX_WAVE, center, 1.2f, store, cb);
            SpellFx.sound(SFX_PILLAR, center, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, center, PILLAR, store)) {
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, CAUSE, PILLAR_DAMAGE, p == null ? null : Kit.away(center, p, 5, 6), null, null, store, cb);
            }
        }
    }
}
