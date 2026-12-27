package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/** Instance d'une rune d'invocation simple : la meute (Kit.Pack) est pilotee autour du lanceur et frappe a chaque pulsation. */
class BeastInstance extends Kit.Timed {
    final Kit.Pack pack;
    final String cause, fx, sfx;
    final Kit.Dots dots = new Kit.Dots();

    BeastInstance(Kit.Pack pack, long durationMs, long everyMs, String cause, String fx, String sfx) {
        super(durationMs, everyMs);
        this.pack = pack; this.cause = cause; this.fx = fx; this.sfx = sfx;
    }

    /** Pilote la meute ; fini quand toutes les betes ont disparu. */
    @Override
    boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d home = SpellFx.position(caster, store);
        if (home == null) return true;
        dots.tick(caster, now, store, cb);
        return pack.drive(home, now, store, cb) == 0 && elapsed(now) > 1_500;
    }

    @Override
    boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        pack.strike(caster, cause, fx, sfx, (i, t) -> onStrike(caster, i, t, store, cb), store, cb);
        return false;
    }

    /** Effet en plus d'une frappe de la bete i sur t. */
    void onStrike(Ref<EntityStore> caster, int beast, Ref<EntityStore> target, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {}

    @Override
    public void cleanup(CommandBuffer<EntityStore> cb) { pack.cleanup(cb); }

    @Override
    public void abort() { pack.abort(); }
}
