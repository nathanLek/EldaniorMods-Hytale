package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.Set;

/**
 * Rune du Tir Impossible (Combat, Legendaire ; Legende Archere) : une fleche guidee vers l'ennemi vise (40 blocs) puis qui
 * ricoche vers l'ennemi le plus proche non touche (15 blocs au plus, 8 ennemis au plus) : 600 au premier, 400 ensuite.
 * Fiche de conception : scripts/runes/specs/Rune_TirImpossible.json
 */
public final class TirImpossible implements RuneSpell {

    private static final double RANGE = 40, BOUNCE = 15, SPEED = 48, HIT_RADIUS = 1.0;
    private static final int MAX_TARGETS = 8;
    private static final float FIRST = 600f, NEXT = 400f;
    private static final long MAX_MS = 8_000;
    private static final String CAUSE = "Physical";

    private static final String CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_TRAIL = "Eldanior_Pas_Celeste", FX_HIT = "Impact_Critical";
    private static final String SFX_HIT = "SFX_Ability_Charged_Shot_Crack";

    @Override public String id() { return "TirImpossible"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Active a = new Active();
        Vector3d from = new Vector3d(pos).add(0, 1.5, 0), c = Kit.chestOf(t, store);
        a.launch(caster, from, c != null ? new Vector3d(c).sub(from) : SpellFx.lookDirection(caster, store), t, RANGE + 5);
        return a;
    }

    private static final class Active extends Kit.Timed {
        final Set<Ref<EntityStore>> hit = new HashSet<>();
        Kit.Bolt bolt;
        long last = System.currentTimeMillis();
        Active() { super(MAX_MS, 0); }

        void launch(Ref<EntityStore> caster, Vector3d from, Vector3d dir, Ref<EntityStore> target, double range) {
            Kit.Bolt b = new Kit.Bolt(CARRIER, from, dir, SPEED, range, HIT_RADIUS, FX_TRAIL);
            b.homing = target;
            b.touched.addAll(hit);
            b.onHit = (e, at, s, c) -> {
                Kit.hit(caster, e, CAUSE, Degats.rapport(hit.isEmpty() ? FIRST : NEXT, FIRST), null, FX_HIT, SFX_HIT, s, c);
                hit.add(e);
                if (hit.size() >= MAX_TARGETS) return true;
                Ref<EntityStore> next = Kit.nearest(caster, at, BOUNCE, hit, s);
                Vector3d nc = Kit.chestOf(next, s);
                if (nc != null) launch(caster, new Vector3d(at), new Vector3d(nc).sub(at), next, BOUNCE + 5);
                return true;
            };
            bolt = b;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.2, (now - last) / 1000.0);
            last = now;
            Kit.Bolt b = bolt;
            if (b == null) return true;
            b.step(caster, dt, store, cb);
            return b.done && bolt == b;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { if (bolt != null) bolt.remove(cb); }

        @Override
        public void abort() { if (bolt != null) bolt.abort(); }
    }
}
