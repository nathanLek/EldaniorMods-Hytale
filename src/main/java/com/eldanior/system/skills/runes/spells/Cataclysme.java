package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Cataclysme (Terre, Legendaire ; Cataclysme) : 12 s ; toutes les 2,4 s (5 vagues), une eruption jaillit sous
 * chaque ennemi a 25 blocs : 450, projete et etourdi 1 s ; pluie de debris autour du lanceur.
 * Fiche de conception : scripts/runes/specs/Rune_Cataclysme.json
 */
public final class Cataclysme implements RuneSpell {

    private static final long DURATION_MS = 12_000, EVERY_MS = 2_400, DEBRIS_MS = 400, STUN_MS = 1_000;
    private static final double RADIUS = 25;
    private static final float DAMAGE = 450f;
    private static final String CAUSE = "Earth";

    private static final String FX_ERUPT = "Gaia_Dust_Burst", FX_ROCK = "Block_Break_Dust", FX_DEBRIS = "Block_Break_Dirt", FX_WAVE = "Chaos_Shockwave";
    private static final String SFX_ERUPT = "SFX_Golem_Earth_Slam_Impact", SFX_START = "SFX_Golem_Earth_Wake";

    @Override public String id() { return "Cataclysme"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_WAVE, pos, 1.5f, store, cb);
        SpellFx.sound(SFX_START, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        long lastDebris;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (now - lastDebris >= DEBRIS_MS) {
                lastDebris = now;
                Vector3d pos = SpellFx.position(caster, store);
                Kit.scatter(FX_DEBRIS, new Vector3d(pos).add(0, 4, 0), 14, 6, 1.0f, store, cb);
            }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            SpellFx.shake(pos, RADIUS + 10, "Impact_Strong", store);
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
                Vector3d p = SpellFx.position(e, store);
                if (p == null) continue;
                SpellFx.fx(FX_ERUPT, p, 0.9f, store, cb);
                SpellFx.fx(FX_ROCK, new Vector3d(p).add(0, 0.6, 0), 1.2f, store, cb);
                SpellFx.sound(SFX_ERUPT, p, cb);
                Kit.hit(caster, e, CAUSE, DAMAGE, new Vector3d(0, 11, 0), null, null, store, cb);
                Kit.stun(e, STUN_MS, store, cb);
            }
            return false;
        }
    }
}
