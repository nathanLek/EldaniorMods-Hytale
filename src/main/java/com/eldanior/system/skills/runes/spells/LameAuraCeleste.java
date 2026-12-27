package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.Set;

/**
 * Rune de la Lame d'Aura Céleste (Combat, Epic ; maison Runkandel) : lame d'aura dressee qui file 20 blocs droit devant
 * et traverse tout : 320 degats a chaque ennemi touche (x2 contre les dragons), puis 3 s de brulure (15 / 0,5 s).
 * S'arrete contre un mur.
 * Fiche de conception : scripts/runes/specs/Rune_LameAuraCeleste.json
 */
public final class LameAuraCeleste implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double RANGE = 20, SPEED = 32, WIDTH = 1.6;
    private static final float DAMAGE = 320f, DRAGON_MULT = 2f, BURN = 15f;
    private static final int BURN_TICKS = 6;
    private static final String CAUSE = "Physical", BURN_CAUSE = "Fire";

    // ===== Assets =====
    private static final String FX_BLADE = "Eldanior_Pas_Celeste", FX_EDGE = "Impact_Sword_Charged", FX_HIT = "Gilgamesh_Sword_Burst";
    private static final String FX_BURN = "Impact_Fire";
    private static final String SFX_CAST = "SFX_Longsword_Special_Impact", SFX_HIT = "SFX_Sword_T2_Impact";

    @Override public String id() { return "LameAuraCeleste"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d dir = SpellFx.lookDirection(caster, store);
        dir.y = 0;
        if (dir.lengthSquared() < 1e-6) dir.set(0, 0, 1);
        dir.normalize();
        SpellFx.fx(FX_EDGE, Kit.chest(pos).add(new Vector3d(dir).mul(1.2)), 1.3f, store, cb);
        SpellFx.sound(SFX_CAST, pos, cb);
        return new Active(new Vector3d(pos).add(new Vector3d(dir).mul(0.8)), dir, SpellFx.world(store));
    }

    private static final class Active implements Instance {
        final Vector3d front, dir;
        final World world;
        final Set<Ref<EntityStore>> touched = new HashSet<>();
        final Kit.Dots dots = new Kit.Dots();
        double left = RANGE;
        long last = System.currentTimeMillis();
        boolean flying = true;

        Active(Vector3d front, Vector3d dir, World world) { this.front = front; this.dir = dir; this.world = world; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (flying) fly(caster, now, store, cb);
            boolean noDots = dots.tick(caster, now, store, cb);
            return !flying && noDots;
        }

        private void fly(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.1, (now - last) / 1000.0);
            last = now;
            double move = Math.min(left, SPEED * dt);
            if (move <= 0) { flying = false; return; }
            Vector3d prev = new Vector3d(front);
            front.add(new Vector3d(dir).mul(move));
            left -= move;
            for (Ref<EntityStore> e : Kit.line(caster, prev, dir, Math.max(move, 0.5), WIDTH, store)) {
                if (!touched.add(e)) continue;
                float dmg = ArtefactWeapons.isDragon(e, store) ? DAMAGE * DRAGON_MULT : DAMAGE;
                Kit.hit(caster, e, CAUSE, Degats.rapport(dmg, DAMAGE), Kit.away(prev, SpellFx.position(e, store) != null ? SpellFx.position(e, store) : front, 3, 2),
                        FX_HIT, SFX_HIT, store, cb);
                dots.add(e, BURN, BURN_TICKS, BURN_CAUSE, FX_BURN);
            }
            for (double h = 0.2; h <= 2.7; h += 0.5) SpellFx.fx(FX_BLADE, new Vector3d(front).add(0, h, 0), 0.8f, store, cb);
            boolean wall = Kit.solid(world, new Vector3d(front).add(0, 0.6, 0)) && Kit.solid(world, new Vector3d(front).add(0, 1.5, 0));
            if (wall) SpellFx.fx(FX_EDGE, new Vector3d(front).add(0, 1.2, 0), 1.2f, store, cb);
            if (wall || left <= 0) flying = false;
        }
    }
}
