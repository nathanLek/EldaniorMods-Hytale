package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.util.WorldBlockUtil;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Outils communs des runes tirees des signatures natives des armes (Frappe Vortex, Lame Rasoir, Fracas, Tourbillon d'Acier,
 * Volee, Carreau Colossal) : zones de coup facon selecteurs vanilla (cercle, boite devant), bonus dans le dos, et projectile
 * deplace par le code (fleche ou carreau qui s'arrete au premier bloc solide).
 */
final class SignatureStrikes {

    private SignatureStrikes() {}

    /** Hauteur maximale entre les pieds du lanceur et ceux d'une cible pour qu'un coup de melee la touche. */
    private static final double MELEE_HEIGHT = 2.5;
    /** Demi-largeur ajoutee a une boite de coup (corps de la cible). */
    private static final double BODY = 0.4;
    /** Cos de l'ecart max entre le regard de la cible et le sens du coup pour un coup « dans le dos » (80 deg, comme AngledDamage vanilla). */
    private static final double BEHIND_COS = Math.cos(Math.toRadians(80));

    /** Ennemis dans un cercle horizontal de rayon r autour de center (selecteur Horizontal 360 / AOECircle vanilla). */
    static List<Ref<EntityStore>> around(Ref<EntityStore> caster, Vector3d center, double r, Store<EntityStore> store) {
        List<Ref<EntityStore>> out = new ArrayList<>();
        for (Ref<EntityStore> e : SpellFx.enemiesAround(caster, center, r + 2, store)) {
            Vector3d p = SpellFx.position(e, store);
            if (p != null && SpellFx.horizontalDistance(p, center) <= r + BODY && Math.abs(p.y - center.y) <= MELEE_HEIGHT) out.add(e);
        }
        return out;
    }

    /**
     * Ennemis dans une boite devant origin (selecteur Stab vanilla) : de start a end blocs dans le sens dir (horizontal),
     * a halfWidth blocs de part et d'autre ; tries du plus proche au plus loin.
     */
    static List<Ref<EntityStore>> inFront(Ref<EntityStore> caster, Vector3d origin, Vector3d dir, double start, double end,
                                          double halfWidth, Store<EntityStore> store) {
        Vector3d fwd = new Vector3d(dir.x, 0, dir.z);
        if (fwd.lengthSquared() < 1e-6) return List.of();
        fwd.normalize();
        Vector3d mid = new Vector3d(origin).add(new Vector3d(fwd).mul((start + end) / 2));
        List<Ref<EntityStore>> out = new ArrayList<>();
        List<Double> along = new ArrayList<>();
        for (Ref<EntityStore> e : SpellFx.enemiesAround(caster, mid, (end - start) / 2 + halfWidth + 2, store)) {
            Vector3d p = SpellFx.position(e, store);
            if (p == null || Math.abs(p.y - origin.y) > MELEE_HEIGHT) continue;
            double dx = p.x - origin.x, dz = p.z - origin.z;
            double a = dx * fwd.x + dz * fwd.z, side = Math.abs(dx * fwd.z - dz * fwd.x);
            if (a < start - BODY || a > end + BODY || side > halfWidth + BODY) continue;
            int i = 0;
            while (i < along.size() && along.get(i) <= a) i++;
            out.add(i, e);
            along.add(i, a);
        }
        return out;
    }

    /** true si le coup, porte dans le sens hitDir, frappe la cible dans le dos (elle regarde dans le meme sens). */
    static boolean fromBehind(Ref<EntityStore> target, Vector3d hitDir, Store<EntityStore> store) {
        Vector3d look = SpellFx.forward(target, store);
        Vector3d h = new Vector3d(hitDir.x, 0, hitDir.z);
        if (h.lengthSquared() < 1e-6) return false;
        return look.dot(h.normalize()) >= BEHIND_COS;
    }

    /** Recul qui eloigne la cible de from : horizontal blocs/s vers l'exterieur, up vers le haut. */
    static Vector3d outward(Vector3d from, Vector3d to, double horizontal, double up) {
        Vector3d d = new Vector3d(to.x - from.x, 0, to.z - from.z);
        if (d.lengthSquared() < 1e-6) d.set(0, 0, 1);
        return d.normalize().mul(horizontal).add(0, up, 0);
    }

    /** Direction dir tournee de deg degres autour de l'axe vertical. */
    static Vector3d yawed(Vector3d dir, double deg) {
        double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a);
        return new Vector3d(dir.x * c + dir.z * s, dir.y, -dir.x * s + dir.z * c).normalize();
    }

    // ============================================================ PROJECTILE ============================================================

    /** Ce qui arrive quand un projectile touche un ennemi. */
    interface OnHit {
        void hit(Ref<EntityStore> caster, Ref<EntityStore> target, Vector3d at, Vector3d dir, Store<EntityStore> store, CommandBuffer<EntityStore> cb);
    }

    /**
     * Projectile deplace par le code (le modele est porte par une config de projectile neutre) : vol droit a speed blocs/s avec
     * une legere chute (drop blocs/s²), arret au premier bloc solide ou au bout de range blocs ; traverse jusqu'a pierce ennemis
     * (chacun une seule fois).
     */
    static final class Shot {
        final Vector3d pos, dir;
        final double speed, range, drop, hitRadius;
        final int pierce;
        final String carrier;
        final OnHit onHit;
        final String fxWall;
        final float fxWallScale;
        final Set<Ref<EntityStore>> touched = new HashSet<>();
        Ref<EntityStore> model;
        double travelled, fall;
        boolean done;

        Shot(Vector3d pos, Vector3d dir, double speed, double range, double drop, double hitRadius, int pierce, String carrier,
             OnHit onHit, String fxWall, float fxWallScale) {
            this.pos = new Vector3d(pos); this.dir = new Vector3d(dir).normalize();
            this.speed = speed; this.range = range; this.drop = drop; this.hitRadius = hitRadius; this.pierce = pierce;
            this.carrier = carrier; this.onHit = onHit; this.fxWall = fxWall; this.fxWallScale = fxWallScale;
        }

        /** Avance de dt secondes ; true quand le projectile a fini (mur, portee, ennemis traverses). */
        boolean advance(Ref<EntityStore> caster, double dt, World world, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (done) return true;
            if (model == null) {
                model = SpellFx.spawnModel(caster, carrier, pos, dir, cb);
                SpellFx.notSaved(model, store, cb);
                return false;
            }
            fall += drop * dt;
            Vector3d vel = new Vector3d(dir).mul(speed).add(0, -fall, 0);
            Vector3d from = new Vector3d(pos), to = new Vector3d(pos).add(new Vector3d(vel).mul(dt));
            double len = from.distance(to);
            // Mur : echantillons tous les 0,4 bloc le long du segment
            int samples = Math.max(1, (int) Math.ceil(len / 0.4));
            Vector3d wall = null;
            for (int i = 1; i <= samples && world != null; i++) {
                Vector3d p = new Vector3d(from).lerp(to, (double) i / samples);
                if (WorldBlockUtil.isSolid(world, (int) Math.floor(p.x), (int) Math.floor(p.y), (int) Math.floor(p.z))) { wall = p; break; }
            }
            Vector3d end = wall != null ? wall : to;
            // Ennemis le long du segment, du plus proche au plus loin
            Vector3d mid = new Vector3d(from).add(end).mul(0.5);
            List<Ref<EntityStore>> hits = new ArrayList<>();
            for (Ref<EntityStore> e : SpellFx.enemiesAround(caster, mid, from.distance(end) / 2 + hitRadius + 1.5, store)) {
                if (touched.contains(e)) continue;
                Vector3d p = SpellFx.position(e, store);
                if (p == null) continue;
                Vector3d body = new Vector3d(p).add(0, 0.9, 0);
                if (SpellFx.distanceToSegment(body, from, end) <= hitRadius) hits.add(e);
            }
            hits.sort(Comparator.comparingDouble(e -> {
                Vector3d p = SpellFx.position(e, store);
                return p == null ? 0 : p.distance(from);
            }));
            for (Ref<EntityStore> e : hits) {
                touched.add(e);
                Vector3d p = SpellFx.position(e, store);
                onHit.hit(caster, e, p != null ? p.add(0, 0.9, 0) : new Vector3d(end), new Vector3d(vel).normalize(), store, cb);
                if (touched.size() >= pierce) { finish(end, false, store, cb); return true; }
            }
            travelled += from.distance(end);
            pos.set(end);
            if (wall != null) { finish(wall, true, store, cb); return true; }
            if (travelled >= range) { finish(end, false, store, cb); return true; }
            SpellFx.hold(model, pos, SpellFx.facing(vel, true), store);
            return false;
        }

        private void finish(Vector3d at, boolean wall, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            done = true;
            if (wall && fxWall != null) SpellFx.fx(fxWall, at, fxWallScale, store, cb);
            SpellFx.remove(model, cb);
        }

        void remove(CommandBuffer<EntityStore> cb) { SpellFx.remove(model, cb); }

        void removeLater() { RuneSpellRuntime.removeLater(model); }
    }

    /** Instance qui fait voler une ou plusieurs fleches jusqu'a ce qu'elles aient toutes fini. */
    static final class Flight implements RuneSpell.Instance {
        private static final long MAX_MS = 4_000;
        final List<Shot> shots;
        final long startAt;
        long last;

        Flight(List<Shot> shots, long startAt) { this.shots = shots; this.startAt = this.last = startAt; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (now - startAt >= MAX_MS) return true;
            double dt = Math.min(0.1, (now - last) / 1000.0);
            last = now;
            World world = SpellFx.world(store);
            boolean all = true;
            for (Shot s : shots) all &= s.advance(caster, dt, world, store, cb);
            return all;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Shot s : shots) s.remove(cb); }

        @Override
        public void abort() { for (Shot s : shots) s.removeLater(); }
    }
}
