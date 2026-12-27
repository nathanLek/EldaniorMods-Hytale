package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Extinction (Tenebres, Legendaire ; Extinction) : un soleil noir au-dessus du lanceur 12 s ; toutes les 2 s,
 * chaque ennemi a 18 blocs perd 4 % de ses PV max (150 au plus), qui soignent le lanceur ; a la fin, effondrement :
 * 600 a tous les ennemis a 18 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_Extinction.json
 */
public final class Extinction implements RuneSpell {

    private static final long DURATION_MS = 12_000, EVERY_MS = 2_000, SUN_MS = 400;
    private static final double RADIUS = 18, SUN_HEIGHT = 7;
    private static final float DRAIN_PCT = 0.04f, DRAIN_MAX = 150f, COLLAPSE = 600f;
    private static final String CAUSE = "Elemental";

    private static final String FX_SUN = "Nyx_Void", FX_DRAIN = "Nyx_Drain_Burst", FX_COLLAPSE = "Explosion_Big", FX_WAVE = "Chaos_Shockwave";
    private static final String SFX_RISE = "SFX_Portal_Void", SFX_COLLAPSE = "SFX_Dragon_Void_Finale_Roar";

    @Override public String id() { return "Extinction"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound(SFX_RISE, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        long lastSun;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (now - lastSun >= SUN_MS) {
                lastSun = now;
                SpellFx.fx(FX_SUN, SpellFx.position(caster, store).add(0, SUN_HEIGHT, 0), 2.5f, store, cb);
            }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            Vector3d sun = new Vector3d(pos).add(0, SUN_HEIGHT, 0);
            float healed = 0;
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
                float d = Math.min(DRAIN_MAX, Kit.maxHp(e, store) * DRAIN_PCT);
                Kit.hit(caster, e, CAUSE, Degats.effet(d), null, FX_DRAIN, null, store, cb);
                Vector3d c = Kit.chestOf(e, store);
                if (c != null) Kit.trail(FX_DRAIN, c, sun, 3.0, 0.3f, store, cb);
                healed += d;
            }
            if (healed > 0) SpellFx.heal(caster, healed, store);
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            Vector3d sun = new Vector3d(pos).add(0, SUN_HEIGHT, 0);
            SpellFx.fx(FX_COLLAPSE, sun, 1.5f, store, cb);
            SpellFx.fx(FX_WAVE, pos, 2.0f, store, cb);
            SpellFx.sound2dNear(SFX_COLLAPSE, pos, 40, store);
            SpellFx.shake(pos, RADIUS + 10, "Impact_Strong", store);
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, CAUSE, Degats.zone(COLLAPSE), p == null ? null : Kit.away(pos, p, 6, 5), null, null, store, cb);
            }
        }
    }
}
