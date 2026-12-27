package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.ArrayList;
import java.util.List;

/**
 * Rune de l'Augure Favorable (Lumiere, Rare ; Augure) : vous et vos allies a 10 blocs, 6 s : le prochain coup subi est
 * reduit de 60 % (protection RuneSpellRuntime.Ward, une par allie).
 * Fiche de conception : scripts/runes/specs/Rune_AugureFavorable.json
 */
public final class AugureFavorable implements RuneSpell {

    private static final double RADIUS = 10;
    private static final long DURATION_MS = 6_000;
    private static final float KEEP = 0.40f;
    private static final String FX_SIGN = "Bifrost_Divine", FX_SAVE = "Apollo_Heal_Pulse";
    private static final String SFX_SIGN = "SFX_Divine_Respawn";

    @Override public String id() { return "AugureFavorable"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound(SFX_SIGN, pos, cb);
        Active a = new Active();
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
            Omen w = new Omen(al);
            a.omens.add(w);
            RuneSpellRuntime.ward(al, w);
            Vector3d c = Kit.chestOf(al, store);
            if (c != null) SpellFx.fx(FX_SIGN, c, 0.4f, store, cb);
        }
        return a;
    }

    /** Presage d'un allie : un seul coup reduit, puis il s'efface. */
    private static final class Omen implements RuneSpellRuntime.Ward {
        final Ref<EntityStore> ally;
        volatile boolean used;
        boolean done;
        Omen(Ref<EntityStore> ally) { this.ally = ally; }

        @Override
        public float onHurt(Ref<EntityStore> target, Ref<EntityStore> attacker, float amount) {
            if (used) return amount;
            used = true;
            return amount * KEEP;
        }
    }

    private static final class Active extends Kit.Timed {
        final List<Omen> omens = new ArrayList<>();
        Active() { super(DURATION_MS, 0); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            boolean left = false;
            for (Omen w : omens) {
                if (w.used) {
                    RuneSpellRuntime.unward(w.ally, w);
                    if (!w.ally.isValid()) continue;
                    Vector3d c = Kit.chestOf(w.ally, store);
                    if (c != null && !w.done) SpellFx.fx(FX_SAVE, c, 0.5f, store, cb);
                    w.done = true;
                } else left = true;
            }
            return !left;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Omen w : omens) RuneSpellRuntime.unward(w.ally, w); }

        @Override
        public void abort() { cleanup(null); }
    }
}
