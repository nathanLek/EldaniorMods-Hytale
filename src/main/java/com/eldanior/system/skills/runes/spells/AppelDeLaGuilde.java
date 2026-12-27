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
 * Rune de l'Appel de la Guilde (Combat, Epique ; Chef de Guilde) : trois compagnons de guilde spectraux, 8 s, autour de
 * l'ennemi vise (25 blocs) : chacun frappe chaque seconde l'ennemi le plus proche de lui (40) ; allies a 15 blocs +15 %
 * de degats.
 * Fiche de conception : scripts/runes/specs/Rune_AppelDeLaGuilde.json
 */
public final class AppelDeLaGuilde implements RuneSpell {

    private static final double RANGE = 25, RALLY = 15, SEEK = 12, REACH = 2.5, RING = 2.5, SPEED = 6;
    private static final long DURATION_MS = 8_000, EVERY_MS = 1_000;
    private static final float DAMAGE = 40f, SEC = 8f;
    private static final int COMPANIONS = 3;
    private static final String CAUSE = "Physical";

    private static final String MODEL = "Eldanior_Guard_Chevalier";
    private static final String FX_ARRIVE = "Divine_Smoke_Short", FX_HIT = "Impact_Sword_Basic";
    private static final String SFX_HORN = "SFX_Gobliterator_Arena_Horn", SFX_HIT = "SFX_Sword_T2_Impact";

    @Override public String id() { return "AppelDeLaGuilde"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d tp = SpellFx.position(t, store);
        if (pos == null || tp == null) return null;
        SpellFx.sound2dNear(SFX_HORN, pos, RALLY, store);
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RALLY, store)) Kit.buff(al, Kit.force(15), SEC, store);
        var world = SpellFx.world(store);
        Active a = new Active();
        for (int k = 0; k < COMPANIONS; k++) {
            double ang = k * Math.PI * 2 / COMPANIONS;
            Vector3d p = SpellFx.ground(world, new Vector3d(tp).add(Math.cos(ang) * RING, 2, Math.sin(ang) * RING));
            if (p == null) p = new Vector3d(tp).add(Math.cos(ang) * RING, 0, Math.sin(ang) * RING);
            Ref<EntityStore> m = SpellFx.spawnStatic(MODEL, 1.0f, p, SpellFx.facing(new Vector3d(tp).sub(p), false), store, cb);
            SpellFx.fx(FX_ARRIVE, Kit.chest(p), 0.8f, store, cb);
            a.models.add(m);
            a.at.add(p);
        }
        return a;
    }

    private static final class Active extends Kit.Timed {
        final List<Ref<EntityStore>> models = new ArrayList<>();
        final List<Vector3d> at = new ArrayList<>();
        long last = System.currentTimeMillis();
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.2, (now - last) / 1000.0);
            last = now;
            var world = SpellFx.world(store);
            for (int k = 0; k < models.size(); k++) {
                Vector3d p = at.get(k);
                Vector3d tp = SpellFx.position(Kit.nearest(caster, p, SEEK, Set.of(), store), store);
                if (tp == null) continue;
                Vector3d dir = new Vector3d(tp).sub(p);
                dir.y = 0;
                double dist = dir.length();
                if (dist > REACH * 0.8) {
                    Vector3d next = new Vector3d(p).add(new Vector3d(dir).normalize().mul(Math.min(dist - REACH * 0.6, SPEED * dt)));
                    Vector3d g = SpellFx.ground(world, new Vector3d(next).add(0, 1.5, 0));
                    p.set(g != null && Math.abs(g.y - p.y) < 2 ? g : next);
                }
                if (dist > 1e-3) SpellFx.hold(models.get(k), p, SpellFx.facing(dir, false), store);
            }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Vector3d p : at) {
                Ref<EntityStore> e = Kit.nearest(caster, p, REACH, Set.of(), store);
                if (e != null) Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, store, cb);
            }
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Vector3d p : at) SpellFx.fx(FX_ARRIVE, Kit.chest(p), 0.8f, store, cb);
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Ref<EntityStore> m : models) SpellFx.remove(m, cb); }

        @Override
        public void abort() { for (Ref<EntityStore> m : models) RuneSpellRuntime.removeLater(m); }
    }
}
