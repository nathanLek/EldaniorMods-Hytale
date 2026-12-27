package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Lame Noire (Tenebres, Rare ; Lame Noire) : 8 s ; chaque coup ajoute une plaie noire a la cible (5 au plus) ;
 * chaque plaie inflige 6 d'ombre toutes les 0,5 s pendant 3 s, renouveles a chaque coup.
 * Fiche de conception : scripts/runes/specs/Rune_LameNoire.json
 */
public final class LameNoire implements RuneSpell {

    private static final long WINDOW_MS = 8_000;
    private static final int MAX_WOUNDS = 5, TICKS = 6;
    private static final float PER_WOUND = 6f;
    private static final String CAUSE = "Elemental";

    private static final String FX_IMBUE = "Nyx_Mist", FX_WOUND = "Nyx_Chain_Burst";
    private static final String SFX_IMBUE = "SFX_Portal_Void";

    @Override public String id() { return "LameNoire"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d c = Kit.chestOf(caster, store);
        if (c == null) return null;
        SpellFx.fx(FX_IMBUE, c, 0.7f, store, cb);
        SpellFx.sound(SFX_IMBUE, c, cb);
        return new Active();
    }

    private static final class Active extends Kit.Window {
        final java.util.Map<Ref<EntityStore>, Integer> wounds = new java.util.HashMap<>();
        final Kit.Dots dots = new Kit.Dots();
        Active() { super(WINDOW_MS + TICKS * 500L + 500, 0); }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (elapsed(now) > WINDOW_MS || !SpellFx.isEnemy(caster, target, store)) return false;
            int n = wounds.merge(target, 1, (a, b) -> Math.min(MAX_WOUNDS, a + b));
            for (Kit.Dots.Dot d : dots.list) if (d.target.equals(target)) { d.perTick = PER_WOUND * n; d.left = TICKS; }
            if (!dots.has(target)) dots.add(target, PER_WOUND * n, TICKS, CAUSE, FX_WOUND);
            return false;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            super.frame(caster, now, store, cb);
            boolean empty = dots.tick(caster, now, store, cb);
            return empty && elapsed(now) > WINDOW_MS;
        }
    }
}
