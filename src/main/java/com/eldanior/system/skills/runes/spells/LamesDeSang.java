package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Lames de Sang (technique de Ki peu commune, niv. 60), refaite le 2026-12-20 : trois VRAIS croissants de sang.
 *
 * Deroule (geste ReversDroit) : le sang perle de la main (4 % des PV actuels, aucun mana) ; au revers du bras (0,15 s),
 * trois croissants de sang (1,2x, lames courbes qui brillent) partent en eventail (+-15 deg) et filent a 24 blocs/s sur
 * 15 blocs, en semant des gouttes. Chacun s'ouvre sur le premier ennemi touche (gerbe de sang) : 60 degats, Saignement x1.
 * Contre un mur, il eclate. Fiche : scripts/runes/specs/Rune_LamesDeSang.json
 */
public final class LamesDeSang implements RuneSpell {

    private static final double RANGE = 15, SPEED = 24, SPREAD_DEG = 15, HIT_R = 1.1;
    private static final float DAMAGE = 60f, HP_COST = 0.04f, BLEED_SEC = 8f, SCALE = 1.2f;
    private static final long THROW_AT = 150, MAX_MS = 11_000;

    @Override public String id() { return "LamesDeSang"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.bleedSelf(caster, HP_COST, store);
        SpellFx.fx(Arts.FX_BLOOD, new Vector3d(pos).add(0, 1.2, 0), 0.6f, store, cb);
        return new Active();
    }

    private static final class Blade {
        final Figure fig;
        final Vector3d dir;
        double ran;
        boolean done;
        Blade(Figure fig, Vector3d dir) { this.fig = fig; this.dir = dir; }
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Kit.Dots dots = new Kit.Dots();
        final List<Blade> blades = new ArrayList<>();
        boolean thrown;
        long lastFx;

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null || now - startAt > MAX_MS) return true;
            dots.tick(caster, now, store, cb);
            if (!thrown) {
                if (now - startAt < THROW_AT) return false;
                thrown = true;
                Vector3d fwd = SpellFx.lookDirection(caster, store);
                Vector3d flat = new Vector3d(fwd.x, 0, fwd.z).normalize();
                Vector3d from = new Vector3d(pos).add(0, 1.25, 0).add(new Vector3d(flat).mul(0.9));
                for (int i = -1; i <= 1; i++) {
                    double a = Math.toRadians(SPREAD_DEG * i), c = Math.cos(a), s = Math.sin(a);
                    Vector3d dir = new Vector3d(fwd.x * c - fwd.z * s, fwd.y, fwd.x * s + fwd.z * c).normalize();
                    blades.add(new Blade(Figure.spawn(Figure.CROISSANT_SANG, SCALE, from, dir, store, cb), dir));
                }
                SpellFx.fx(Arts.FX_BLOOD, from, 0.9f, store, cb);
                SpellFx.sound("SFX_Ability_Wind_Strike_Slash", from, cb);
            }
            var world = SpellFx.world(store);
            boolean drip = now - lastFx >= 90;
            if (drip) lastFx = now;
            boolean flying = false;
            for (Blade b : blades) {
                if (b.done) continue;
                double step = SPEED * 0.05;
                b.fig.place(new Vector3d(b.fig.pos).add(new Vector3d(b.dir).mul(step)), b.dir, 1.0, store);
                b.ran += step;
                if (drip) SpellFx.fx(Arts.FX_BLOOD, b.fig.pos, 0.3f, store, cb);
                Ref<EntityStore> e = Kit.nearest(caster, b.fig.pos, HIT_R, null, store);
                if (e != null) {
                    Kit.hit(caster, e, "Physical", DAMAGE, null, Arts.FX_BLOOD, Arts.SFX_SLASH, store, cb);
                    Arts.status(caster, e, StatutType.SAIGNEMENT, BLEED_SEC, 1, dots, store, cb);
                    end(b, store, cb);
                } else if (b.ran >= RANGE || Kit.solid(world, b.fig.pos)) end(b, store, cb);
                else flying = true;
            }
            return !flying && dots.list.isEmpty();
        }

        static void end(Blade b, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            b.done = true;
            SpellFx.fx(Arts.FX_BLOOD, b.fig.pos, 1.0f, store, cb);
            b.fig.remove(cb);
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { for (Blade b : blades) b.fig.remove(cb); }

        @Override public void abort() { for (Blade b : blades) b.fig.abort(); }
    }
}
