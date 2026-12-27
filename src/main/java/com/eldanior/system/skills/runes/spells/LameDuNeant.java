package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Map;

/**
 * Rune de la Lame du Neant (Tenebres, Epic ; Chevalier Noir) : 10 s ; chaque coup rend 15 % des degats et pose une
 * charge ; a 5 charges la cible implose : 300 a elle et aux ennemis a 3 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_LameDuNeant.json
 */
public final class LameDuNeant implements RuneSpell {

    private static final long DURATION_MS = 10_000, EVERY_MS = 1_000;
    private static final float LIFESTEAL = 0.15f, IMPLOSION = 300f;
    private static final int STACKS = 5;
    private static final double IMPLOSION_RADIUS = 3;
    private static final String CAUSE = "Elemental";

    private static final String FX_IMBUE = "Nyx_Mist", FX_STACK = "Nyx_Chain_Burst", FX_IMPLODE = "Nyx_Void";
    private static final String SFX_IMBUE = "SFX_Portal_Void", SFX_IMPLODE = "SFX_Void_Eviction";

    @Override public String id() { return "LameDuNeant"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_IMBUE, Kit.chest(pos), 0.8f, store, cb);
        SpellFx.sound(SFX_IMBUE, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Window {
        final Map<Ref<EntityStore>, Integer> stacks = new HashMap<>();
        float stolen;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            stolen += amount * LIFESTEAL;
            if (!Kit.alive(target, store) || !SpellFx.isEnemy(caster, target, store)) return false;
            int n = stacks.merge(target, 1, Integer::sum);
            Vector3d c = Kit.chestOf(target, store);
            if (c == null) return false;
            if (n < STACKS) { SpellFx.fx(FX_STACK, c, 0.3f + 0.1f * n, store, cb); return false; }
            stacks.remove(target);
            SpellFx.fx(FX_IMPLODE, c, 1.2f, store, cb);
            SpellFx.sound2dNear(SFX_IMPLODE, c, 20, store);
            Kit.echo(caster, target, CAUSE, IMPLOSION, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, c, IMPLOSION_RADIUS, store))
                if (!e.equals(target)) Kit.echo(caster, e, CAUSE, IMPLOSION, cb);
            return false;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            super.frame(caster, now, store, cb);
            if (stolen >= 1f) { SpellFx.heal(caster, stolen, store); stolen = 0; }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d c = Kit.chestOf(caster, store);
            if (c != null) SpellFx.fx(FX_IMBUE, c, 0.4f, store, cb);
            return false;
        }
    }
}
