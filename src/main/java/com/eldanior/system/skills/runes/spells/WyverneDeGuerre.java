package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Wyverne de Guerre (Dragonic, Unique ; Chevaucheur de Wyverne) : invoque une wyverne pour 15 s : toutes les
 * 2 s elle crache le feu sur l'ennemi le plus proche (25 blocs), 120 a 3 blocs ; a la fin, elle pique sur sa derniere proie :
 * 350 a 6 blocs, etourdis 1,5 s.
 * Fiche de conception : scripts/runes/specs/Rune_WyverneDeGuerre.json
 */
public final class WyverneDeGuerre implements RuneSpell {

    private static final double REACH = 25, SPIT = 3, DIVE = 6;
    private static final long DURATION_MS = 15_000, EVERY_MS = 2_000, STUN_MS = 1_500;
    private static final float SPIT_DAMAGE = 120f, DIVE_DAMAGE = 350f;
    private static final String CAUSE = "Fire";

    private static final String MODEL = "Dragon_Fire";
    private static final String FX_ARRIVE = "Bahamut_Fire_Trail", FX_BREATH = "Bahamut_Fire_Trail", FX_SPIT = "Fire_AoE_Spawn", FX_DIVE = "Explosion_Big";
    private static final String SFX_ARRIVE = "SFX_Dragon_Void_Finale_Roar", SFX_SPIT = "SFX_Staff_Flame_Fireball_Impact", SFX_DIVE = "SFX_Gobliterator_Self_Destruct_Explosion";

    @Override public String id() { return "WyverneDeGuerre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_ARRIVE, new Vector3d(pos).add(0, 6, 0), 1.0f, store, cb);
        SpellFx.sound2dNear(SFX_ARRIVE, pos, 30, store);
        return new Active(new Kit.Flyer(MODEL, 0.3f, pos, 7.0, 5.0, store, cb));
    }

    private static final class Active extends Kit.Timed {
        final Kit.Flyer wyvern;
        Ref<EntityStore> last;
        Active(Kit.Flyer wyvern) { super(DURATION_MS, EVERY_MS); this.wyvern = wyvern; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            wyvern.tick(pos, now, store);
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            Ref<EntityStore> t = Kit.nearest(caster, pos, REACH, java.util.Set.of(), store);
            Vector3d c = Kit.chestOf(t, store);
            if (c == null) return false;
            last = t;
            Kit.trail(FX_BREATH, wyvern.pos, c, 1.5, 0.5f, store, cb);
            SpellFx.fx(FX_SPIT, c, 0.9f, store, cb);
            SpellFx.sound(SFX_SPIT, c, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, c, SPIT, store)) Kit.hit(caster, e, CAUSE, SPIT_DAMAGE, null, null, null, store, cb);
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d c = Kit.chestOf(last, store);
            if (c == null) return;
            Kit.trail(FX_BREATH, wyvern.pos, c, 1.0, 0.6f, store, cb);
            SpellFx.fx(FX_DIVE, c, 1.2f, store, cb);
            SpellFx.sound(SFX_DIVE, c, cb);
            SpellFx.shake(c, 15, "Impact_Strong", store);
            for (Ref<EntityStore> e : Kit.sphere(caster, c, DIVE, store)) {
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, CAUSE, DIVE_DAMAGE, p == null ? null : Kit.away(c, p, 5, 6), null, null, store, cb);
                Kit.stun(e, STUN_MS, store, cb);
            }
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { wyvern.remove(cb); }

        @Override
        public void abort() { wyvern.abort(); }
    }
}
