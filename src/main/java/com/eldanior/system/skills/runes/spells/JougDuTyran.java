package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Rune du Joug du Tyran (Tenebres, Legendaire ; Tyran des Ombres) : chaines sur les 6 ennemis les plus proches (15
 * blocs) : immobilises 3 s, 150 par seconde (3 impulsions), puis 500 a la rupture.
 * Fiche de conception : scripts/runes/specs/Rune_JougDuTyran.json
 */
public final class JougDuTyran implements RuneSpell {

    private static final double RADIUS = 15;
    private static final int MAX_TARGETS = 6;
    private static final long DURATION_MS = 3_000, EVERY_MS = 1_000;
    private static final float TICK = 150f, BREAK = 500f;
    private static final String CAUSE = "Elemental";

    private static final String FX_CHAIN = "Nyx_Chain_Burst", FX_BREAK = "Nyx_Void";
    private static final String SFX_CHAIN = "SFX_Gobliterator_Chain_Swing_A", SFX_BREAK = "SFX_Void_Eviction";

    @Override public String id() { return "JougDuTyran"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> list = new ArrayList<>(Kit.sphere(caster, Kit.chest(pos), RADIUS, store));
        list.sort(Comparator.comparingDouble(e -> { Vector3d p = SpellFx.position(e, store); return p == null ? 1e9 : p.distanceSquared(pos); }));
        if (list.size() > MAX_TARGETS) list = new ArrayList<>(list.subList(0, MAX_TARGETS));
        for (Ref<EntityStore> e : list) Kit.root(e, DURATION_MS, store, cb);
        SpellFx.sound(SFX_CHAIN, pos, cb);
        return list.isEmpty() ? null : new Active(list);
    }

    private static final class Active extends Kit.Timed {
        final List<Ref<EntityStore>> chained;
        Active(List<Ref<EntityStore>> chained) { super(DURATION_MS, EVERY_MS); this.chained = chained; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d me = Kit.chestOf(caster, store);
            for (Ref<EntityStore> e : chained) {
                Vector3d c = Kit.chestOf(e, store);
                if (c == null || !Kit.alive(e, store)) continue;
                if (me != null) Kit.trail(FX_CHAIN, me, c, 2.0, 0.35f, store, cb);
                Kit.hit(caster, e, CAUSE, Degats.effet(TICK), null, null, null, store, cb);
            }
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Ref<EntityStore> e : chained) {
                SpellFx.unlock(e);
                Vector3d c = Kit.chestOf(e, store);
                if (c == null || !Kit.alive(e, store)) continue;
                SpellFx.fx(FX_BREAK, c, 1.0f, store, cb);
                Kit.hit(caster, e, CAUSE, BREAK, null, null, null, store, cb);
            }
            Vector3d pos = SpellFx.position(caster, store);
            if (pos != null) SpellFx.sound2dNear(SFX_BREAK, pos, 25, store);
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Ref<EntityStore> e : chained) SpellFx.unlock(e); }
    }
}
