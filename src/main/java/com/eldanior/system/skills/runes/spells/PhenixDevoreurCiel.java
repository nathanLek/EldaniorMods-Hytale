package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Phenix Devoreur de Ciel (technique de Ki unique, niv. 450), refaite le 2026-12-20 : on VOIT le phenix de feu.
 *
 * Deroule (geste AppelPhenix, le sort demarre avec lui) :
 *  1. Embrasement (0 - 0,8 s) : accroupi, paume au sol ; le feu monte autour des pieds (braises qui s'elevent, herbe qui
 *     roussit), grondement de flammes. Le lanceur encaisse moitie moins pendant l'appel.
 *  2. Envol (0,8 s) : il se redresse, bras au ciel : un phenix de feu (faucon du jeu en flammes, 2,8x) jaillit de son dos
 *     dans un souffle de feu et un cri, monte a 4 blocs au-dessus de lui.
 *  3. Devoration (1,15 s -) : le phenix pique vers le point vise puis file au ras du sol (20 blocs/s, 26 blocs) en ondulant,
 *     s'incurve vers l'ennemi le plus proche devant lui ; il laisse une trainee de feu au sol (6 s) qui brule ceux qui s'y
 *     tiennent. Chaque ennemi traverse : 450 degats de feu, projete en l'air, Brulure 4 s, Vulnerable au feu 15 s.
 *  4. Renaissance : au bout de sa course (ou contre un mur) il se cabre, replie les ailes et explose en gerbe de feu :
 *     250 degats a 4,5 blocs, projection, pluie de braises.
 * Sans ennemi, la technique se deroule entierement (le phenix vole jusqu'au bout et explose).
 * Fiche : scripts/runes/specs/Rune_PhenixDevoreurCiel.json ; figure : scripts/runes/arts/gen_figures_martiales.py
 */
public final class PhenixDevoreurCiel implements RuneSpell {

    private static final double RANGE = 26, SPEED = 20, HIT_R = 1.9, BLAST_R = 4.5, TRAIL_STEP = 1.3, TRAIL_R = 1.3;
    private static final float SCALE = 2.8f, DAMAGE = 450f, BLAST = 250f, BURN = 40f, TRAIL_BURN = 25f, VULN_SEC = 15f;
    private static final long RISE_AT = 800, DIVE_AT = 1_450, FLY_MAX_MS = 2_200, TRAIL_MS = 6_000, MAX_MS = 11_000, REAR_MS = 420;
    private static final String FX_SPARKS = "Arts_Bouffee_Feu", FX_TRAIL = "Bahamut_Fire_Trail", FX_BURST = "Explosion_Small",
            FX_BLAST = "Explosion_Big", FX_FLOOR = "Fire_AoE_Spawn", FX_HIT = "Impact_Fire", FX_GATHER = "Fire_Charge_Charging1";
    private static final String SFX_IGNITE = "SFX_Flame_Ignite", SFX_BUILD = "SFX_Gobliterator_Flame_Quadrant_Charge",
            SFX_CRY = "SFX_Vulture_Alerted", SFX_WHOOSH = "SFX_Emit_Goblin_Pipes_Flame_Ignite",
            SFX_BLAST = "SFX_Emit_Goblin_Flame_Quadrant_Blast", SFX_BOOM = "SFX_Explosion_Boomshroom";

    @Override public String id() { return "PhenixDevoreurCiel"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound(SFX_IGNITE, pos, cb);
        Vector3d fwd = SpellFx.forward(caster, store);
        SpellFx.fx(FX_GATHER, new Vector3d(pos).add(new Vector3d(fwd).mul(0.6)).add(0, 0.1, 0), 0.8f, store, cb);
        return new Active(fwd);
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Vector3d fwd;
        final Kit.Dots burns = new Kit.Dots();
        final Set<Ref<EntityStore>> eaten = new HashSet<>();
        final List<Vector3d> trail = new ArrayList<>();
        Figure phenix;
        Vector3d last, end;
        long lastFx, lastTrailBurn, flyStart, blastAt, emergeAt, rearAt;
        double flown;
        boolean built, blasted;

        Active(Vector3d fwd) { this.fwd = new Vector3d(fwd.x, 0, fwd.z).normalize(); }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            return System.currentTimeMillis() - startAt < RISE_AT ? amount * 0.5f : amount;
        }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            long t = now - startAt;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null || t > MAX_MS) return true;
            if (t < RISE_AT) { gather(pos, t, now, store, cb); return false; }
            if (phenix == null) emerge(caster, pos, store, cb);
            if (t < DIVE_AT) {                                                    // monte au-dessus du lanceur
                // cri en jaillissant (ailes deployees, tete levee), puis battements d'ailes pour prendre de la hauteur
                if (now - emergeAt > 520) phenix.anim(Figure.A_VOL, store);
                double k = (t - RISE_AT) / (double) (DIVE_AT - RISE_AT);
                double e = k * k * (3 - 2 * k);
                Vector3d at = new Vector3d(pos).add(new Vector3d(fwd).mul(-0.6 + 2.6 * e)).add(0, 1.4 + 2.8 * e, 0);
                phenix.place(at, new Vector3d(fwd).add(0, 0.5 - e * 0.7, 0), 0.8, store);
                if (now - lastFx >= 70) { lastFx = now; SpellFx.fx(FX_SPARKS, at, 1.0f, store, cb); }
                return false;
            }
            if (rearAt > 0 && !blasted) rear(caster, now, store, cb);
            else if (!blasted) fly(caster, now, store, cb);
            burnTrail(caster, now, store, cb);
            burns.tick(caster, now, store, cb);
            return blasted && now - blastAt > TRAIL_MS && burns.list.isEmpty();
        }

        /** Le feu monte autour des pieds pendant l'appel (pas d'anneau : des braises a des points epars qui s'elevent). */
        void gather(Vector3d pos, long t, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!built && t >= 120) { built = true; SpellFx.sound(SFX_BUILD, pos, cb); scorch(pos, 1.6, store); }
            if (now - lastFx < 90) return;
            lastFx = now;
            double a = Math.random() * Math.PI * 2, r = 0.5 + Math.random() * 1.1;
            SpellFx.fx(FX_SPARKS, new Vector3d(pos).add(Math.cos(a) * r, 0.1 + t / 1600.0, Math.sin(a) * r), 0.7f, store, cb);
        }

        /** Le phenix jaillit du dos du lanceur dans un souffle de feu. */
        void emerge(Ref<EntityStore> caster, Vector3d pos, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d at = new Vector3d(pos).add(new Vector3d(fwd).mul(-0.6)).add(0, 1.4, 0);
            phenix = Figure.spawn(Figure.PHENIX, SCALE, at, new Vector3d(fwd).add(0, 0.5, 0), store, cb);
            phenix.anim(Figure.A_CRI, store);
            emergeAt = System.currentTimeMillis();
            SpellFx.fx(FX_BURST, at, 1.0f, store, cb);
            SpellFx.fx(FX_SPARKS, at, 1.4f, store, cb);
            SpellFx.sound(SFX_CRY, at, cb);
            SpellFx.sound(SFX_WHOOSH, at, cb);
            SpellFx.shake(pos, 14, "Ability_Cast_Generic", store);
            Vector3d aim = Kit.aim(caster, store, RANGE);
            end = aim != null && SpellFx.horizontalDistance(pos, aim) > 3 ? new Vector3d(aim) : new Vector3d(pos).add(new Vector3d(fwd).mul(RANGE));
        }

        void fly(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (flyStart == 0) { flyStart = now; last = new Vector3d(phenix.pos); SpellFx.sound(SFX_WHOOSH, phenix.pos, cb); }
            var world = SpellFx.world(store);
            Ref<EntityStore> prey = Kit.nearest(caster, new Vector3d(phenix.pos).add(new Vector3d(phenix.dir).mul(4)), 5, eaten, store);
            Vector3d goal = prey != null ? Kit.chestOf(prey, store) : new Vector3d(end).add(0, 1.6, 0);
            phenix.steer(goal, prey != null ? 0.22 : 0.12);
            double step = SPEED * 0.05;                                            // ~ un tick serveur
            // piqué ailes tendues au ras du sol, avec un coup d'ailes toutes les 0,9 s pour relancer (pas une glissade figee)
            phenix.anim((now - flyStart) % 900 < 620 ? Figure.A_PLANE : Figure.A_VOL, store);
            phenix.fly(step, 0.35, 1.6, now - flyStart, store);
            flown += step;
            if (Kit.solid(world, phenix.pos) || Kit.solid(world, new Vector3d(phenix.pos).add(new Vector3d(phenix.dir).mul(0.8)))) {
                startRear(now, store, cb);
                return;
            }
            if (phenix.pos.distance(last) >= TRAIL_STEP) {                          // trainee de feu au sol
                last.set(phenix.pos);
                Vector3d ground = groundBelow(world, phenix.pos);
                if (ground != null) {
                    trail.add(ground);
                    SpellFx.fx(FX_TRAIL, ground, 0.9f, store, cb);
                    scorch(ground, 1.0, store);
                }
                SpellFx.fx(FX_SPARKS, phenix.pos, 1.2f, store, cb);
            }
            for (Ref<EntityStore> e : Kit.sphere(caster, phenix.pos, HIT_R, store)) {
                if (!eaten.add(e)) continue;
                Kit.hit(caster, e, "Fire", DAMAGE, new Vector3d(phenix.dir).mul(4).add(0, 7, 0), FX_HIT, "SFX_Arrow_Fire_Hit", store, cb);
                Arts.status(caster, e, StatutType.VULN_FEU, VULN_SEC, 1, null, store, cb);
                burns.add(e, BURN, 8, "Fire", "Effect_Death_Flames");
            }
            if (flown >= RANGE || now - flyStart > FLY_MAX_MS) startRear(now, store, cb);
        }

        /** Bout de course : il freine, se dresse ailes grandes ouvertes et crie (REAR_MS), puis explose. */
        void startRear(long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            rearAt = now;
            phenix.anim(Figure.A_CRI, store);
            SpellFx.sound(SFX_CRY, phenix.pos, cb);
            SpellFx.fx(FX_BURST, phenix.pos, 1.1f, store, cb);
        }

        void rear(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double k = Math.min(1, (now - rearAt) / (double) REAR_MS);
            Vector3d at = new Vector3d(phenix.pos).add(0, 0.09, 0);                // monte en se cabrant
            phenix.place(at, new Vector3d(phenix.dir.x, 0, phenix.dir.z).add(0, 0.4 + 1.6 * k, 0), 1.0, store);
            if (now - lastFx >= 60) { lastFx = now; SpellFx.fx(FX_SPARKS, at, 1.3f + (float) k, store, cb); }
            if (k >= 1) blast(caster, now, store, cb);
        }

        /** Renaissance : il se cabre, replie les ailes et explose. */
        void blast(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            blasted = true;
            blastAt = now;
            Vector3d c = new Vector3d(phenix.pos);
            phenix.remove(cb);
            SpellFx.fx(FX_BLAST, c, 1.3f, store, cb);
            for (int i = 0; i < 5; i++) {
                double a = i * Math.PI * 2 / 5 + Math.random(), r = 1.5 + Math.random() * 2.5;
                Vector3d p = new Vector3d(c).add(Math.cos(a) * r, 0, Math.sin(a) * r);
                Vector3d g = groundBelow(SpellFx.world(store), p);
                if (g != null) { SpellFx.fx(FX_FLOOR, g, 1.0f, store, cb); trail.add(g); }
                SpellFx.fx(FX_SPARKS, new Vector3d(p).add(0, 2.5, 0), 1.3f, store, cb);
            }
            SpellFx.sound(SFX_BLAST, c, cb);
            SpellFx.sound(SFX_BOOM, c, cb);
            SpellFx.sound(SFX_CRY, c, cb);
            SpellFx.shake(c, 18, "Impact_Strong", store);
            scorch(c, BLAST_R, store);
            for (Ref<EntityStore> e : Kit.sphere(caster, c, BLAST_R, store)) {
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, "Fire", Degats.zone(BLAST), p != null ? Kit.away(c, p, 9, 6) : null, FX_HIT, null, store, cb);
                burns.add(e, BURN, 8, "Fire", "Effect_Death_Flames");
            }
        }

        /** La trainee brule ceux qui s'y tiennent (toutes les 0,5 s, pendant 6 s apres l'explosion). */
        void burnTrail(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (trail.isEmpty() || now - lastTrailBurn < 500) return;
            lastTrailBurn = now;
            Set<Ref<EntityStore>> done = new HashSet<>();
            for (Vector3d g : trail)
                for (Ref<EntityStore> e : Kit.sphere(caster, new Vector3d(g).add(0, 0.6, 0), TRAIL_R, store))
                    if (done.add(e)) Kit.hit(caster, e, "Fire", Degats.effet(TRAIL_BURN), null, "Effect_Death_Flames", null, store, cb);
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (phenix != null) phenix.remove(cb); }

        @Override public void abort() { if (phenix != null) phenix.abort(); }
    }

    /** Surface du sol sous p (4 blocs au plus), null au-dessus du vide. */
    static Vector3d groundBelow(com.hypixel.hytale.server.core.universe.world.World world, Vector3d p) {
        if (world == null) return null;
        for (int dy = 0; dy <= 5; dy++) {
            Vector3d q = new Vector3d(p.x, Math.floor(p.y) - dy, p.z);
            if (Kit.solid(world, q)) return new Vector3d(p.x, Math.floor(p.y) - dy + 1.05, p.z);
        }
        return null;
    }

    /** Herbe roussie et plantes brulees dans un disque (remis en place apres 40 s, hors zones protegees). */
    static void scorch(Vector3d c, double r, Store<EntityStore> store) {
        List<int[]> cells = new ArrayList<>();
        for (int x = (int) Math.floor(c.x - r); x <= (int) Math.floor(c.x + r); x++)
            for (int z = (int) Math.floor(c.z - r); z <= (int) Math.floor(c.z + r); z++)
                if ((x + 0.5 - c.x) * (x + 0.5 - c.x) + (z + 0.5 - c.z) * (z + 0.5 - c.z) <= r * r) cells.add(new int[]{x, z});
        Arts.scorch(SpellFx.world(store), cells, c.y, 40_000);
    }
}
