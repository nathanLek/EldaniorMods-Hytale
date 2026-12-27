package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Lame du Heros (Lumiere, Legendaire ; Heros) : une epee geante (modele sans physique, x6) tombe du ciel au
 * point vise (25 blocs) en 0,6 s : 1 000 a 3 blocs, 500 jusqu'a 7, ennemis projetes. Plantee 20 s : allies a 8 blocs
 * +2 % de PV par seconde et +25 % de degats.
 * Fiche de conception : scripts/runes/specs/Rune_LameDuHeros.json
 */
public final class LameDuHeros implements RuneSpell {

    private static final double RANGE = 25, INNER = 3, OUTER = 7, AURA = 8, DROP = 18;
    private static final long FALL_MS = 600, PLANTED_MS = 20_000, EVERY_MS = 1_000;
    private static final float INNER_DAMAGE = 1000f, OUTER_DAMAGE = 500f, REGEN = 0.02f, SCALE = 6f;
    private static final int FORCE = 25;
    private static final String CAUSE = "Elemental";

    private static final String MODEL_SWORD = "Gilgamesh_Longsword";
    private static final String FX_IMPACT = "Explosion_Big", FX_LIGHT = "Bifrost_Pillar", FX_WAVE = "Chaos_Shockwave", FX_RING = "Eldanior_Pas_Celeste", FX_BUFF = "Apollo_Heal_Pulse";
    private static final String SFX_IMPACT = "SFX_Longsword_Special_Impact", SFX_THUNDER = "SFX_Global_Weather_Thunder";

    @Override public String id() { return "LameDuHeros"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d at = Kit.aim(caster, store, RANGE);
        if (at == null) at = SpellFx.ground(SpellFx.world(store), new Vector3d(pos).add(SpellFx.forward(caster, store).mul(10)));
        Vector3d f = SpellFx.forward(caster, store);
        var rot = SpellFx.facing(new Vector3d(f.x * 0.01, -1, f.z * 0.01), true);
        Ref<EntityStore> sword = SpellFx.spawnStatic(MODEL_SWORD, SCALE, new Vector3d(at).add(0, DROP, 0), rot, store, cb);
        SpellFx.fx(FX_LIGHT, at, 0.8f, store, cb);
        return new Active(at, sword, rot);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d at;
        final Ref<EntityStore> sword;
        final com.hypixel.hytale.math.vector.Rotation3f rot;
        boolean landed;

        Active(Vector3d at, Ref<EntityStore> sword, com.hypixel.hytale.math.vector.Rotation3f rot) {
            super(FALL_MS + PLANTED_MS, EVERY_MS);
            this.at = at; this.sword = sword; this.rot = rot;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (landed) return false;
            double k = Math.min(1.0, elapsed(now) / (double) FALL_MS);
            SpellFx.hold(sword, new Vector3d(at).add(0, 2 + DROP * (1 - k * k), 0), rot, store);
            if (k >= 1.0) land(caster, store, cb);
            return false;
        }

        void land(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            landed = true;
            SpellFx.fx(FX_IMPACT, at, 1.2f, store, cb);
            SpellFx.fx(FX_WAVE, at, 1.4f, store, cb);
            SpellFx.sound(SFX_IMPACT, at, cb);
            SpellFx.sound2dNear(SFX_THUNDER, at, 45, store);
            SpellFx.shake(at, 25, "Impact_Strong", store);
            for (Ref<EntityStore> e : Kit.sphere(caster, at, OUTER, store)) {
                Vector3d p = SpellFx.position(e, store);
                if (p == null) continue;
                float d = p.distance(at) <= INNER ? INNER_DAMAGE : OUTER_DAMAGE;
                Kit.hit(caster, e, CAUSE, Degats.rapport(d, INNER_DAMAGE), Kit.away(at, p, 8, 7), null, null, store, cb);
            }
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!landed) return false;
            SpellFx.hold(sword, new Vector3d(at).add(0, 2, 0), rot, store);
            Kit.ring(FX_RING, at, AURA, 12, 0.5f, store, cb);
            for (Ref<EntityStore> a : SpellFx.alliesAround(caster, at, AURA, store)) {
                Kit.healPct(a, REGEN, store);
                Kit.buff(a, Kit.force(FORCE), 1.5f, cb);
                Vector3d c = Kit.chestOf(a, store);
                if (c != null) SpellFx.fx(FX_BUFF, c, 0.4f, store, cb);
            }
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { SpellFx.remove(sword, cb); }

        @Override
        public void abort() { RuneSpellRuntime.removeLater(sword); }
    }
}
