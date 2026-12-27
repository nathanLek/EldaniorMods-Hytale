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
 * Rune des Mille Coupes (Combat, Legendaire ; Heros Mythique) : 3 s intouchable (coups annules) ; toutes les 0,3 s le
 * lanceur surgit derriere l'un des 10 ennemis les plus proches (15 blocs) et le frappe deux fois (280 par coup), puis
 * revient a son point de depart.
 * Fiche de conception : scripts/runes/specs/Rune_MilleCoupes.json
 */
public final class MilleCoupes implements RuneSpell {

    private static final double RADIUS = 15, BEHIND = 1.3;
    private static final int MAX_TARGETS = 10;
    private static final long DURATION_MS = 3_000, EVERY_MS = 300, SECOND_MS = 140;
    private static final float DAMAGE = 280f;
    private static final String CAUSE = "Physical";

    private static final String FX_GHOST = "Chronos_Afterimage", FX_HIT = "Impact_Sword_Charged", FX_START = "Eldanior_Pas_Celeste";
    private static final String SFX_SLASH = "SFX_Ability_Wind_Strike_Slash", SFX_HIT = "SFX_Sword_T2_Impact";

    @Override public String id() { return "MilleCoupes"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> list = new ArrayList<>(Kit.sphere(caster, Kit.chest(pos), RADIUS, store));
        list.sort(Comparator.comparingDouble(e -> { Vector3d p = SpellFx.position(e, store); return p == null ? 1e9 : p.distanceSquared(pos); }));
        if (list.size() > MAX_TARGETS) list = new ArrayList<>(list.subList(0, MAX_TARGETS));
        SpellFx.fx(FX_START, pos, 1.0f, store, cb);
        SpellFx.protectFromFall(caster, DURATION_MS + 2_000, store);
        return list.isEmpty() ? null : new Active(pos, list);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d origin;
        final List<Ref<EntityStore>> targets;
        int index;
        Ref<EntityStore> second;
        long secondAt;

        Active(Vector3d origin, List<Ref<EntityStore>> targets) {
            super(Math.min(DURATION_MS, targets.size() * EVERY_MS + 250), EVERY_MS);
            this.origin = new Vector3d(origin); this.targets = targets;
        }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) { return 0f; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (second != null && now >= secondAt) {
                Kit.hit(caster, second, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, store, cb);
                second = null;
            }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d me = SpellFx.position(caster, store);
            while (index < targets.size()) {
                Ref<EntityStore> t = targets.get(index++);
                Vector3d tp = SpellFx.position(t, store);
                if (!Kit.alive(t, store) || tp == null || me == null) continue;
                SpellFx.fx(FX_GHOST, Kit.chest(me), 1.0f, store, cb);
                Vector3d to = Kit.behind(me, tp, BEHIND, SpellFx.world(store));
                Kit.blink(caster, to, Kit.chest(tp), store, cb);
                SpellFx.sound(SFX_SLASH, to, cb);
                Kit.hit(caster, t, CAUSE, DAMAGE, null, FX_HIT, null, store, cb);
                second = t;
                secondAt = now + SECOND_MS;
                return false;
            }
            return second == null;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (second != null) Kit.hit(caster, second, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, store, cb);
            Vector3d me = SpellFx.position(caster, store);
            if (me != null) SpellFx.fx(FX_GHOST, Kit.chest(me), 1.0f, store, cb);
            Kit.blink(caster, origin, null, store, cb);
            SpellFx.fx(FX_START, origin, 0.8f, store, cb);
        }
    }
}
