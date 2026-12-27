package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Note Brisante (Air, Epique ; Maitre Chanteur) : cone sur 15 blocs : 350, etourdis 1 s, +25 % de degats subis 6 s.
 * Fiche de conception : scripts/runes/specs/Rune_NoteBrisante.json
 */
public final class NoteBrisante implements RuneSpell {

    private static final double RANGE = 15, HALF_DEG = 30;
    private static final long STUN_MS = 1_000, EXPOSE_MS = 6_000;
    private static final float DAMAGE = 350f, EXPOSE = 1.25f;
    private static final String CAUSE = "Elemental";
    private static final String FX_NOTE = "Fujin_Gust", FX_WAVE = "Chaos_Shockwave", FX_HIT = "Impact_Critical";
    private static final String SFX_NOTE = "SFX_Crystal_Break", SFX_HIT = "SFX_Glass_Break";

    @Override public String id() { return "NoteBrisante"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Vector3d dir = SpellFx.forward(caster, store);
        if (pos == null) return null;
        Vector3d from = Kit.chest(pos);
        Kit.trail(FX_NOTE, from, new Vector3d(from).add(new Vector3d(dir).mul(RANGE)), 2.5, 0.6f, store, cb);
        SpellFx.fx(FX_WAVE, new Vector3d(from).add(new Vector3d(dir).mul(2)), 0.7f, store, cb);
        SpellFx.sound(SFX_NOTE, pos, cb);
        long until = System.currentTimeMillis() + EXPOSE_MS;
        for (Ref<EntityStore> e : Kit.cone(caster, pos, dir, RANGE, HALF_DEG, store)) {
            Kit.hit(caster, e, CAUSE, DAMAGE, new Vector3d(dir).mul(4).add(0, 2, 0), FX_HIT, SFX_HIT, store, cb);
            Kit.stun(e, STUN_MS, store, cb);
            RuneSpellRuntime.expose(e, EXPOSE, until);
        }
        return null;
    }
}
