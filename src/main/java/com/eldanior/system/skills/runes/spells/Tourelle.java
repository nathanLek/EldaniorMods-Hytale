package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Rune de la Tourelle (Combat, Rare ; Maitre Artisan) : tourelle d'arbalete posee au point vise (10 blocs), 6 s : un
 * carreau guide toutes les 0,5 s vers l'ennemi le plus proche (15 blocs) : 30.
 * Fiche de conception : scripts/runes/specs/Rune_Tourelle.json
 */
public final class Tourelle implements RuneSpell {

    private static final double RANGE = 10, REACH = 15, SPEED = 40, HIT_RADIUS = 0.9;
    private static final long DURATION_MS = 6_000, EVERY_MS = 500;
    private static final float DAMAGE = 30f;
    private static final String CAUSE = "Physical";

    private static final String MODEL = "Crossbow_Turret", CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_DEPLOY = "Block_Land_Hard_Dust", FX_HIT = "Impact_Critical";
    private static final String SFX_DEPLOY = "SFX_Lever_Metal_On", SFX_SHOT = "SFX_Bow_T2_Shoot", SFX_HIT = "SFX_Outlander_Hunter_Arrow_Hit";

    @Override public String id() { return "Tourelle"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d aim = Kit.aim(caster, store, RANGE);
        if (aim == null) return null;
        Vector3d at = SpellFx.ground(SpellFx.world(store), new Vector3d(aim).add(0, 1, 0));
        if (at == null) at = aim;
        Ref<EntityStore> turret = SpellFx.spawnStatic(MODEL, 1.0f, at, null, store, cb);
        SpellFx.fx(FX_DEPLOY, at, 1.0f, store, cb);
        SpellFx.sound(SFX_DEPLOY, at, cb);
        return new Active(at, turret);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d at;
        final Ref<EntityStore> turret;
        final List<Kit.Bolt> bolts = new ArrayList<>();
        long last = System.currentTimeMillis();
        Active(Vector3d at, Ref<EntityStore> turret) { super(DURATION_MS, EVERY_MS); this.at = at; this.turret = turret; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.2, (now - last) / 1000.0);
            last = now;
            Kit.stepAll(bolts, caster, dt, store, cb);
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Ref<EntityStore> t = Kit.nearest(caster, at, REACH, Set.of(), store);
            Vector3d c = Kit.chestOf(t, store);
            if (c == null) return false;
            Vector3d from = new Vector3d(at).add(0, 1.0, 0);
            Vector3d dir = new Vector3d(c).sub(from);
            SpellFx.hold(turret, at, SpellFx.facing(dir, false), store);
            Kit.Bolt b = new Kit.Bolt(CARRIER, from, dir, SPEED, REACH + 3, HIT_RADIUS, null);
            b.homing = t;
            b.onHit = (e, _, s, c2) -> { Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, s, c2); return true; };
            bolts.add(b);
            SpellFx.sound(SFX_SHOT, from, cb);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) {
            SpellFx.remove(turret, cb);
            for (Kit.Bolt b : bolts) b.remove(cb);
        }

        @Override
        public void abort() {
            RuneSpellRuntime.removeLater(turret);
            for (Kit.Bolt b : bolts) b.abort();
        }
    }
}
