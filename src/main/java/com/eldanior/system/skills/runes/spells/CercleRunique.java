package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Rune du Cercle Runique (Terre, Unique ; Gardien Runique) : six pierres (modeles sans physique) tournent autour du
 * lanceur 15 s ; chaque coup recu d'un attaquant est annule par une pierre qui eclate : 150 aux ennemis a 3 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_CercleRunique.json
 */
public final class CercleRunique implements RuneSpell {

    private static final long DURATION_MS = 15_000;
    private static final int STONES = 6;
    private static final double ORBIT = 1.7, BURST_RADIUS = 3, SPIN = 2.2;
    private static final float DAMAGE = 150f;
    private static final String CAUSE = "Earth";

    private static final String MODEL_STONE = "Chaos_Debris";
    private static final String FX_BURST = "Gaia_Dust_Burst", FX_SHARDS = "Block_Break_Dust";
    private static final String SFX_RAISE = "SFX_Golem_Earth_Wake", SFX_BURST = "SFX_Golem_Earth_Stomp_Impact";

    @Override public String id() { return "CercleRunique"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Active a = new Active();
        for (int i = 0; i < STONES; i++) a.stones.set(i, SpellFx.spawnStatic(MODEL_STONE, 0.9f, a.slot(pos, i, 0), null, store, cb));
        SpellFx.fx(FX_BURST, pos, 0.8f, store, cb);
        SpellFx.sound(SFX_RAISE, pos, cb);
        return a;
    }

    private static final class Active extends Kit.Timed {
        final List<Ref<EntityStore>> stones = new ArrayList<>(Collections.nCopies(STONES, null));
        final AtomicInteger charges = new AtomicInteger(STONES), pending = new AtomicInteger();
        int broken;

        Active() { super(DURATION_MS, 0); }

        Vector3d slot(Vector3d pos, int i, double t) {
            double a = t * SPIN + i * Math.PI * 2 / STONES;
            return new Vector3d(pos).add(Math.cos(a) * ORBIT, 1.1 + 0.2 * Math.sin(t * 3 + i), Math.sin(a) * ORBIT);
        }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            if (attacker == null || amount <= 0) return amount;
            if (charges.getAndUpdate(v -> v > 0 ? v - 1 : v) <= 0) return amount;
            pending.incrementAndGet();
            return 0f;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            double t = elapsed(now) / 1000.0;
            while (pending.get() > 0 && broken < STONES) {
                pending.decrementAndGet();
                Ref<EntityStore> s = stones.get(broken);
                Vector3d at = slot(pos, broken, t);
                SpellFx.remove(s, cb);
                stones.set(broken++, null);
                SpellFx.fx(FX_BURST, at, 0.7f, store, cb);
                SpellFx.fx(FX_SHARDS, at, 1.0f, store, cb);
                SpellFx.sound(SFX_BURST, at, cb);
                for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), BURST_RADIUS, store)) {
                    Vector3d p = SpellFx.position(e, store);
                    Kit.hit(caster, e, CAUSE, DAMAGE, p == null ? null : Kit.away(pos, p, 5, 3), null, null, store, cb);
                }
            }
            for (int i = broken; i < STONES; i++) SpellFx.hold(stones.get(i), slot(pos, i, t), null, store);
            return broken >= STONES;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Ref<EntityStore> s : stones) SpellFx.remove(s, cb); }

        @Override
        public void abort() { for (Ref<EntityStore> s : stones) RuneSpellRuntime.removeLater(s); }
    }
}
