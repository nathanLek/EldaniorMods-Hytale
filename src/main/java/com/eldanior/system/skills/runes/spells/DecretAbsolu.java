package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rune du Decret Absolu (Temps, Unique ; Prophete Absolu) : les 6 ennemis les plus proches (15 blocs) sont lies a
 * l'endroit ou ils se tiennent pendant 12 s ; toutes les 3 s, ramenes a ce point (teleport), 100 et Chronos_Fige 0,5 s.
 * Une cible deja revenue a moins de 1 bloc de son point n'est pas deplacee mais subit le glas quand meme.
 * Fiche de conception : scripts/runes/specs/Rune_DecretAbsolu.json
 */
public final class DecretAbsolu implements RuneSpell {

    private static final double RANGE = 15;
    private static final int MAX = 6;
    private static final long DURATION_MS = 12_000, EVERY_MS = 3_000, FIGE_MS = 500;
    private static final float DAMAGE = 100f;
    private static final String CAUSE = "Elemental", FIGE = "Chronos_Fige";
    private static final String FX_SEAL = "Chronos_Gold", FX_REWIND = "Chronos_Burst", FX_GHOST = "Chronos_Afterimage";
    private static final String SFX_DECREE = "SFX_Divine_Respawn", SFX_REWIND = "SFX_Crystal_Break";

    @Override public String id() { return "DecretAbsolu"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> all = new ArrayList<>(Kit.sphere(caster, pos, RANGE, store));
        if (all.isEmpty()) return null;
        all.sort(Comparator.comparingDouble(e -> { Vector3d p = SpellFx.position(e, store); return p == null ? 1e9 : p.distanceSquared(pos); }));
        Map<Ref<EntityStore>, Vector3d> anchors = new LinkedHashMap<>();
        for (Ref<EntityStore> e : all) {
            if (anchors.size() >= MAX) break;
            Vector3d p = SpellFx.position(e, store);
            if (p == null) continue;
            anchors.put(e, new Vector3d(p));
            SpellFx.fx(FX_SEAL, p, 1.0f, store, cb);
        }
        SpellFx.sound(SFX_DECREE, pos, cb);
        return new Active(anchors);
    }

    private static final class Active extends Kit.Timed {
        final Map<Ref<EntityStore>, Vector3d> anchors;
        int n;
        Active(Map<Ref<EntityStore>, Vector3d> anchors) { super(DURATION_MS, 500); this.anchors = anchors; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            anchors.keySet().removeIf(e -> !Kit.alive(e, store));
            if (anchors.isEmpty()) return true;
            n++;
            boolean toll = n % (int) (EVERY_MS / 500) == 0;
            for (Map.Entry<Ref<EntityStore>, Vector3d> a : anchors.entrySet()) {
                Ref<EntityStore> e = a.getKey();
                Vector3d anchor = a.getValue();
                SpellFx.fx(FX_SEAL, new Vector3d(anchor).add(0, 0.1, 0), 0.6f, store, cb);
                if (!toll) continue;
                Vector3d p = SpellFx.position(e, store);
                if (p != null && p.distanceSquared(anchor) > 1.0) {
                    SpellFx.fx(FX_GHOST, Kit.chest(p), 1.0f, store, cb);
                    SpellFx.teleport(e, anchor, store, cb);
                }
                SpellFx.fx(FX_REWIND, Kit.chest(anchor), 1.0f, store, cb);
                SpellFx.sound(SFX_REWIND, anchor, cb);
                Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                if (Kit.alive(e, store)) SpellFx.stun(e, FIGE, FIGE_MS, store, cb);
            }
            return false;
        }
    }
}
