package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune du Concile Sacre (Lumiere, Legendaire ; Grand Pontife) : domaine au point vise (25 blocs), rayon 15, 20 s : allies
 * +3 % de PV/s, purges toutes les 5 s ; ennemis 60/s et +20 % de degats subis ; a la fin, jugement : 800.
 * Fiche de conception : scripts/runes/specs/Rune_ConcileSacre.json
 */
public final class ConcileSacre implements RuneSpell {

    private static final double RANGE = 25, RADIUS = 15;
    private static final long DURATION_MS = 20_000, EVERY_MS = 1_000, EXPOSE_MS = 1_500;
    private static final float REGEN = 0.03f, DAMAGE = 60f, EXPOSE = 1.20f, JUDGEMENT = 800f;
    private static final int PURGE_EVERY = 5;
    private static final String CAUSE = "Elemental";
    private static final String FX_OPEN = "Apollo_Sacred_Ground", FX_RING = "Apollo_Heal_Pulse", FX_END = "Bifrost_Pillar", FX_HIT = "Bifrost_Divine";
    private static final String SFX_OPEN = "SFX_Divine_Respawn", SFX_END = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "ConcileSacre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d aim = Kit.aim(caster, store, RANGE);
        if (aim == null) return null;
        Vector3d at = SpellFx.ground(SpellFx.world(store), new Vector3d(aim).add(0, 1, 0));
        if (at == null) at = aim;
        SpellFx.fx(FX_OPEN, at, 2.0f, store, cb);
        SpellFx.sound(SFX_OPEN, at, cb);
        return new Active(at);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d center;
        int n;
        Active(Vector3d center) { super(DURATION_MS, EVERY_MS); this.center = center; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            boolean purge = ++n % PURGE_EVERY == 0;
            if (n % 2 == 0) Kit.ring(FX_RING, center, RADIUS * 0.8, 16, 0.6f, store, cb);
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, center, RADIUS, store)) {
                Kit.healPct(al, REGEN, store);
                if (purge) Statuts.purgeCombat(al, store);
            }
            for (Ref<EntityStore> e : Kit.sphere(caster, center, RADIUS, store)) {
                Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                RuneSpellRuntime.expose(e, EXPOSE, now + EXPOSE_MS);
            }
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx(FX_END, center, 2.0f, store, cb);
            SpellFx.sound(SFX_END, center, cb);
            SpellFx.shake(center, 25, "Impact_Strong", store);
            for (Ref<EntityStore> e : Kit.sphere(caster, center, RADIUS, store)) Kit.hit(caster, e, CAUSE, JUDGEMENT, null, FX_HIT, null, store, cb);
        }
    }
}
