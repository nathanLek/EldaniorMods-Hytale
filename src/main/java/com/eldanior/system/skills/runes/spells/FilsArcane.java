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
 * Rune des Fils d'Arcane (Spatial, Epic ; maison Spellweave) : lie les 6 ennemis les plus proches (15 blocs) pendant 8 s.
 * Ils subissent 25 degats toutes les 0,5 s ; chaque coup du lanceur sur l'un d'eux se repercute a 40 % sur les autres.
 * Les degats des fils et des repercussions sont des coups « echo » : ils ne se repercutent pas a leur tour.
 * Fiche de conception : scripts/runes/specs/Rune_FilsArcane.json
 */
public final class FilsArcane implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double RANGE = 15, SNAP = 30;
    private static final int MAX_LINKS = 6;
    private static final long DURATION_MS = 8_000, TICK_MS = 500;
    private static final float DOT = 25f, SHARE = 0.40f;
    private static final String CAUSE = "Elemental";

    // ===== Assets =====
    private static final String FX_THREAD = "Telekinesie_Aura", FX_KNOT = "Nyx_Chain_Anchor", FX_SHARE = "Nyx_Chain_Burst";
    private static final String SFX_WEAVE = "SFX_Arcane_Workbench_Craft";

    @Override public String id() { return "FilsArcane"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> links = new ArrayList<>(Kit.sphere(caster, Kit.chest(pos), RANGE, store));
        links.sort(Comparator.comparingDouble(e -> {
            Vector3d p = SpellFx.position(e, store);
            return p == null ? Double.MAX_VALUE : p.distanceSquared(pos);
        }));
        if (links.size() > MAX_LINKS) links = new ArrayList<>(links.subList(0, MAX_LINKS));
        SpellFx.sound(SFX_WEAVE, pos, cb);
        if (links.isEmpty()) { SpellFx.fx(FX_KNOT, Kit.chest(pos), 0.8f, store, cb); return null; }
        for (Ref<EntityStore> e : links) {
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) SpellFx.arc(FX_THREAD, Kit.chest(pos), c, 0.35f, store, cb);
        }
        return new Active(links);
    }

    private static final class Active extends Kit.Window {
        final List<Ref<EntityStore>> links;
        Active(List<Ref<EntityStore>> links) { super(DURATION_MS, TICK_MS); this.links = links; }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!links.contains(target)) return false;
            for (Ref<EntityStore> o : links) {
                if (o.equals(target) || !Kit.alive(o, store)) continue;
                Kit.echo(caster, o, CAUSE, amount * SHARE, cb);
                Vector3d c = Kit.chestOf(o, store);
                if (c != null) SpellFx.fx(FX_SHARE, c, 0.6f, store, cb);
            }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d prev = null;
            int alive = 0;
            for (Ref<EntityStore> e : links) {
                if (!Kit.alive(e, store)) continue;
                Vector3d c = Kit.chestOf(e, store);
                if (c == null) continue;
                alive++;
                Kit.echo(caster, e, CAUSE, DOT, cb);
                SpellFx.fx(FX_KNOT, c, 0.4f, store, cb);
                if (prev != null && prev.distance(c) < SNAP) SpellFx.arc(FX_THREAD, prev, c, 0.3f, store, cb);
                prev = c;
            }
            return alive == 0;
        }
    }
}
