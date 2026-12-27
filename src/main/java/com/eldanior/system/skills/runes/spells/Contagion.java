package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Rune de la Contagion (Combat, Epic ; Grand Maitre du Poison) : fiole sur l'ennemi vise (20 blocs) : poison 8 s (15
 * toutes les 0,5 s) ; toutes les 2 s le poison gagne un ennemi voisin (6 blocs) ; un empoisonne qui meurt contamine tous
 * les ennemis a 6 blocs. 12 empoisonnes au plus, 14 s au plus.
 * Fiche de conception : scripts/runes/specs/Rune_Contagion.json
 */
public final class Contagion implements RuneSpell {

    private static final double RANGE = 20, SPREAD = 6;
    private static final long MAX_MS = 14_000, EVERY_MS = 500;
    private static final int TICKS = 16, SPREAD_EVERY = 4, MAX_POISONED = 12;
    private static final float DAMAGE = 15f;
    private static final String CAUSE = "Poison";

    private static final String FX_POISON = "Impact_Poison", FX_GLASS = "Item_Break_GlassPoison";
    private static final String SFX_GLASS = "SFX_Glass_Break", SFX_SPREAD = "SFX_Ability_Poison_Imbue";

    @Override public String id() { return "Contagion"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d c = Kit.chestOf(t, store), me = Kit.chestOf(caster, store);
        if (c == null || me == null) return null;
        Kit.trail(FX_POISON, me, c, 1.5, 0.4f, store, cb);
        SpellFx.fx(FX_GLASS, c, 1.0f, store, cb);
        SpellFx.sound(SFX_GLASS, c, cb);
        Active a = new Active();
        a.poisoned.put(t, TICKS);
        a.total = 1;
        return a;
    }

    private static final class Active extends Kit.Timed {
        final Map<Ref<EntityStore>, Integer> poisoned = new HashMap<>();
        final Map<Ref<EntityStore>, Vector3d> lastPos = new HashMap<>();
        int n, total;
        Active() { super(MAX_MS, EVERY_MS); }

        void infect(Ref<EntityStore> caster, Ref<EntityStore> e, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (total >= MAX_POISONED || poisoned.containsKey(e)) return;
            poisoned.put(e, TICKS);
            total++;
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) { SpellFx.fx(FX_POISON, c, 1.0f, store, cb); SpellFx.sound(SFX_SPREAD, c, cb); }
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Map<Ref<EntityStore>, Vector3d> deaths = new HashMap<>();
            for (Iterator<Map.Entry<Ref<EntityStore>, Integer>> it = poisoned.entrySet().iterator(); it.hasNext(); ) {
                var en = it.next();
                Ref<EntityStore> e = en.getKey();
                if (!Kit.alive(e, store)) { Vector3d p = lastPos.get(e); if (p != null) deaths.put(e, p); it.remove(); continue; }
                lastPos.put(e, SpellFx.position(e, store));
                Kit.hit(caster, e, CAUSE, Degats.effet(DAMAGE), null, n % 2 == 0 ? FX_POISON : null, null, store, cb);
                if (en.getValue() <= 1) it.remove(); else en.setValue(en.getValue() - 1);
            }
            for (Vector3d p : deaths.values())
                for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(p), SPREAD, store)) infect(caster, e, store, cb);
            if (++n % SPREAD_EVERY == 0) {
                for (Ref<EntityStore> src : java.util.List.copyOf(poisoned.keySet())) {
                    Vector3d c = Kit.chestOf(src, store);
                    Ref<EntityStore> next = c == null ? null : Kit.nearest(caster, c, SPREAD, poisoned.keySet(), store);
                    if (next != null) { infect(caster, next, store, cb); break; }
                }
            }
            return poisoned.isEmpty();
        }
    }
}
