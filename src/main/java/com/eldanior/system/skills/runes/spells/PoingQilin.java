package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.Set;

/**
 * Poing du Qilin (technique de Ki epique, niv. 300), refaite le 2026-12-20.
 *
 * Deroule :
 *  1. Bond (0 s) : bond de 3 blocs vers le point vise, poing arme au-dessus de la tete.
 *  2. Impact (a la retombee, geste PoingAbattu) : le poing frappe le sol, qui se fend en croix (restaure) ; souffle de
 *     poussiere et de flammes. Ennemis a 5 blocs : 320 degats, souleves, Armure Brisee x2 ; sous 30 % de PV, etourdis 1,5 s.
 *  3. Le qilin sort de la faille : un qilin de jade aux sabots de feu (2,2x) jaillit du sol devant le poing et charge droit
 *     devant (10 blocs) en fendant la terre sous ses sabots ; ceux qu'il percute : 160 degats, projetes. Il se dissipe en
 *     flammes au bout de sa course.
 * Fiche : scripts/runes/specs/Rune_PoingQilin.json
 */
public final class PoingQilin implements RuneSpell {

    private static final double LEAP = 3, RADIUS = 5, CHARGE = 10, SPEED = 16, HIT_R = 1.8;
    private static final float DAMAGE = 320f, RUN_DAMAGE = 160f, BREAK_SEC = 10f, LOW = 0.30f, SCALE = 2.2f;
    private static final long MIN_AIR_MS = 300, MAX_MS = 3_200, STUN_MS = 1_500;
    private static final String FX_FIRE = "Arts_Bouffee_Feu";

    @Override public String id() { return "PoingQilin"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d to = Kit.aim(caster, store, LEAP + 2);
        Vector3d dir = to != null && SpellFx.horizontalDistance(pos, to) > 0.5 ? new Vector3d(to).sub(pos) : SpellFx.forward(caster, store);
        Kit.dash(caster, dir, LEAP / 0.6, 7, store, cb);
        SpellFx.fx("Block_Land_Hard_Dust", pos, 0.8f, store, cb);
        return new Active(new Vector3d(dir.x, 0, dir.z).normalize());
    }

    private static final class Active extends Kit.Timed {
        final Vector3d dir;
        final Set<Ref<EntityStore>> trampled = new HashSet<>();
        Figure qilin;
        Vector3d lastPrint;
        double run;
        boolean slammed;
        long lastTrample;

        Active(Vector3d dir) { super(MAX_MS, 0); this.dir = dir; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!slammed) {
                if (elapsed(now) < MIN_AIR_MS || !Kit.onGround(caster, store)) return false;
                slam(caster, store, cb);
                return false;
            }
            if (qilin == null) return true;
            var world = SpellFx.world(store);
            double step = SPEED * 0.05;
            Vector3d next = new Vector3d(qilin.pos).add(new Vector3d(dir).mul(step));
            Vector3d ground = PhenixDevoreurCiel.groundBelow(world, new Vector3d(next).add(0, 1.5, 0));
            if (ground == null || Kit.solid(world, new Vector3d(next).add(0, 0.8, 0))) return vanish(store, cb);
            // sort de la faille cabre, puis charge cornes en avant ; tete basse a chaque impact
            if (run > 1.4 && now - lastTrample > 380) qilin.anim(Figure.A_CHARGE, store);
            qilin.place(new Vector3d(next.x, ground.y - 0.05, next.z), dir, 0, store);
            run += step;
            if (qilin.pos.distance(lastPrint) >= 1.2) {
                lastPrint.set(qilin.pos);
                SpellFx.fx(FX_FIRE, qilin.pos, 0.6f, store, cb);
                SpellFx.fx("Block_Break_Dust", qilin.pos, 0.7f, store, cb);
            }
            for (Ref<EntityStore> e : Kit.sphere(caster, new Vector3d(qilin.pos).add(0, 1.1, 0), HIT_R, store)) {
                if (!trampled.add(e)) continue;
                lastTrample = now;
                qilin.anim(Figure.A_IMPACT, store);
                Kit.hit(caster, e, "Earth", RUN_DAMAGE, new Vector3d(dir).mul(10).add(0, 6, 0), Arts.FX_FIRE, "SFX_Deer_Stag_Hurt", store, cb);
            }
            return run >= CHARGE && vanish(store, cb);
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!slammed) slam(caster, store, cb);
            vanish(store, cb);
        }

        boolean vanish(Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (qilin != null) {
                SpellFx.fx(FX_FIRE, new Vector3d(qilin.pos).add(0, 1.2, 0), 1.5f, store, cb);
                qilin.remove(cb);
                qilin = null;
            }
            return true;
        }

        void slam(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            slammed = true;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            Arts.anim(caster, "PoingAbattu", store);
            SpellFx.fx(Arts.FX_DUST, pos, 1.2f, store, cb);
            SpellFx.fx("Block_Land_Hard_Dust", pos, 1.4f, store, cb);
            SpellFx.fx(FX_FIRE, new Vector3d(pos).add(new Vector3d(dir).mul(0.8)), 1.1f, store, cb);
            SpellFx.sound(Arts.SFX_HEAVY, pos, cb);
            SpellFx.shake(pos, RADIUS + 5, "Impact_Strong", store);
            var world = SpellFx.world(store);
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2 + Math.PI / 4;
                MartialTerrain.fissure(world, pos, new Vector3d(Math.cos(a), 0, Math.sin(a)), 3.5, store, cb);
            }
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
                boolean low = Kit.hpFrac(e, store) < LOW;
                Kit.hit(caster, e, "Earth", DAMAGE, new Vector3d(0, 9, 0), Arts.FX_HIT, null, store, cb);
                Arts.status(caster, e, StatutType.ARMURE_BRISEE, BREAK_SEC, 2, null, store, cb);
                if (low) Kit.stun(e, STUN_MS, store, cb);
            }
            Vector3d at = new Vector3d(pos).add(new Vector3d(dir).mul(1.2));             // le qilin sort de la faille
            qilin = Figure.spawn(Figure.QILIN, SCALE, at, dir, store, cb);
            qilin.anim(Figure.A_CABRE, store);
            lastPrint = new Vector3d(at);
            SpellFx.sound("SFX_Deer_Stag_Roar", at, cb);
            MartialTerrain.fissure(world, at, dir, CHARGE, store, cb);
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (qilin != null) qilin.remove(cb); }

        @Override public void abort() { if (qilin != null) qilin.abort(); }
    }
}
