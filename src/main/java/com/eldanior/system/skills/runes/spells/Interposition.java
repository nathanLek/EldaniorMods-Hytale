package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Rune d'Interposition (Combat, Common ; Protecteur) : bond aupres de l'allie vise ou du plus proche (12 blocs) ; 4 s,
 * la moitie des degats qu'il subit est transferee au lanceur (retiree de ses PV, jamais sous 1). Sans allie : -30 % 4 s.
 * Fiche de conception : scripts/runes/specs/Rune_Interposition.json
 */
public final class Interposition implements RuneSpell {

    private static final double RANGE = 12;
    private static final long DURATION_MS = 4_000;
    private static final float SHARE = 0.5f;
    private static final int SOLO_GUARD = 30;

    private static final String FX_LINK = "Apollo_Heal_Pulse", FX_GUARD = "Gilgamesh_Sword_Burst";
    private static final String SFX_JUMP = "SFX_Light_Melee_T2_Lunge", SFX_GUARD = "SFX_Shield_T2_Impact";

    @Override public String id() { return "Interposition"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> ally = SpellFx.targetLiving(caster, store, RANGE);
        if (ally != null && !SpellFx.isAlly(caster, ally, store)) ally = null;
        if (ally == null) {
            double best = Double.MAX_VALUE;
            for (Ref<EntityStore> a : SpellFx.alliesAround(caster, pos, RANGE, store)) {
                Vector3d p = SpellFx.position(a, store);
                if (a.equals(caster) || p == null || RuneSpellRuntime.isSummon(a)) continue;
                if (p.distanceSquared(pos) < best) { best = p.distanceSquared(pos); ally = a; }
            }
        }
        if (ally == null) {
            Kit.buff(caster, Kit.guard(SOLO_GUARD), DURATION_MS / 1000f, cb);
            SpellFx.fx(FX_GUARD, Kit.chest(pos), 0.8f, store, cb);
            SpellFx.sound(SFX_GUARD, pos, cb);
            return null;
        }
        Vector3d ap = SpellFx.position(ally, store);
        Vector3d to = Kit.freeAlong(SpellFx.world(store), pos, new Vector3d(ap).sub(pos), Math.max(0, SpellFx.horizontalDistance(pos, ap) - 1.3));
        Kit.blink(caster, to, Kit.chest(ap), store, cb);
        SpellFx.sound(SFX_JUMP, pos, cb);
        SpellFx.fx(FX_LINK, Kit.chest(ap), 0.8f, store, cb);
        return new Active(ally);
    }

    private static final class Active extends Kit.Timed implements RuneSpellRuntime.Ward {
        final Ref<EntityStore> ally;
        final AtomicReference<Float> owed = new AtomicReference<>(0f);
        boolean warded;

        Active(Ref<EntityStore> ally) { super(DURATION_MS, 1_000); this.ally = ally; }

        @Override
        public float onHurt(Ref<EntityStore> target, Ref<EntityStore> attacker, float amount) {
            float moved = amount * SHARE;
            owed.accumulateAndGet(moved, Float::sum);
            return amount - moved;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!warded) { warded = true; RuneSpellRuntime.ward(ally, this); }
            if (!Kit.alive(ally, store)) return true;
            float o = owed.getAndSet(0f);
            if (o > 0) Kit.drainHp(caster, o, store);
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d a = Kit.chestOf(ally, store), c = Kit.chestOf(caster, store);
            if (a != null && c != null) Kit.trail(FX_LINK, c, a, 1.5, 0.35f, store, cb);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { RuneSpellRuntime.unward(ally, this); }

        @Override
        public void abort() { RuneSpellRuntime.unward(ally, this); }
    }
}
