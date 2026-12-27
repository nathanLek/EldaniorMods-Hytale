package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.Set;

/**
 * Pied du Qilin (technique de Ki rare, niv. 160 ; mains nues conseillees), refaite le 2026-12-20.
 *
 * Deroule :
 *  1. Coup de pied tournant saute (0 - 0,2 s, geste PiedTornade) : le lanceur avance de 2 blocs, sa jambe laisse un arc de
 *     flammes ; cone de 2,8 blocs : 110 degats.
 *  2. Pied retourne (0,5 s, geste PiedRetourne) : 110 degats, et un qilin de jade aux sabots de feu jaillit de la jambe du
 *     lanceur et charge droit devant au galop (8 blocs, 18 blocs/s) : les ennemis qu'il percute sont projetes a 5 blocs ;
 *     ses sabots laissent des empreintes de feu au sol. Il se dissipe au bout de sa course.
 * Fiche : scripts/runes/specs/Rune_PiedQilin.json
 */
public final class PiedQilin implements RuneSpell {

    private static final double REACH = 2.8, HALF_DEG = 60, CHARGE = 8, SPEED = 18, HIT_R = 1.4;
    private static final float DAMAGE = 110f, SCALE = 1.4f;
    private static final long FIRST_MS = 200, SECOND_MS = 500, MAX_MS = 1_800;
    private static final String FX_FIRE = "Arts_Bouffee_Feu";

    @Override public String id() { return "PiedQilin"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (SpellFx.position(caster, store) == null) return null;
        Kit.dash(caster, SpellFx.forward(caster, store), 8, 2.5, store, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final Set<Ref<EntityStore>> trampled = new HashSet<>();
        Figure qilin;
        Vector3d lastPrint;
        double run;
        int kicks;
        long lastTrample;

        Active() { super(MAX_MS, 0); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            long t = elapsed(now);
            if (kicks == 0 && t >= FIRST_MS) { kicks = 1; kick(caster, false, store, cb); }
            if (kicks == 1 && t >= SECOND_MS) {
                kicks = 2;
                Arts.anim(caster, "PiedRetourne", store);
                kick(caster, true, store, cb);
                Vector3d pos = SpellFx.position(caster, store);
                if (pos != null) {
                    Vector3d f = SpellFx.forward(caster, store);
                    Vector3d at = new Vector3d(pos).add(new Vector3d(f.x, 0, f.z).normalize().mul(0.8));
                    qilin = Figure.spawn(Figure.QILIN, SCALE, at, new Vector3d(f.x, 0, f.z), store, cb);
                    qilin.anim(Figure.A_CABRE, store);                                  // bondit hors du coup de pied
                    lastPrint = new Vector3d(at);
                    SpellFx.sound("SFX_Deer_Stag_Roar", at, cb);
                    SpellFx.fx(FX_FIRE, new Vector3d(at).add(0, 0.8, 0), 1.0f, store, cb);
                }
            }
            if (qilin == null) return false;
            var world = SpellFx.world(store);
            double step = SPEED * 0.05;
            Vector3d next = new Vector3d(qilin.pos).add(new Vector3d(qilin.dir).mul(step));
            Vector3d ground = PhenixDevoreurCiel.groundBelow(world, new Vector3d(next).add(0, 1.5, 0));   // suit le relief
            if (ground == null || Kit.solid(world, new Vector3d(next).add(0, 0.6, 0))) return finish(cb, store);
            // galop a fond, tete basse au moment ou il percute quelqu'un
            if (run > 1.6 && now - lastTrample > 380) qilin.anim(Figure.A_VOL, store);
            qilin.place(new Vector3d(next.x, ground.y - 0.05, next.z), qilin.dir, 0, store);
            run += step;
            if (qilin.pos.distance(lastPrint) >= 1.1) {                                 // empreintes de sabots en feu
                lastPrint.set(qilin.pos);
                SpellFx.fx(FX_FIRE, qilin.pos, 0.5f, store, cb);
                SpellFx.fx("Block_Land_Hard_Dust", qilin.pos, 0.5f, store, cb);
            }
            for (Ref<EntityStore> e : Kit.sphere(caster, new Vector3d(qilin.pos).add(0, 0.9, 0), HIT_R, store)) {
                if (!trampled.add(e)) continue;
                lastTrample = now;
                qilin.anim(Figure.A_IMPACT, store);
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, "Bludgeoning", DAMAGE * 0.5f, p != null ? new Vector3d(qilin.dir).mul(12).add(0, 5, 0) : null,
                        Arts.FX_FIRE, "SFX_Deer_Stag_Hurt", store, cb);
            }
            return run >= CHARGE && finish(cb, store);
        }

        boolean finish(CommandBuffer<EntityStore> cb, Store<EntityStore> store) {
            if (qilin != null) {
                SpellFx.fx(FX_FIRE, new Vector3d(qilin.pos).add(0, 0.9, 0), 1.3f, store, cb);
                qilin.remove(cb);
                qilin = null;
            }
            return true;
        }

        void kick(Ref<EntityStore> caster, boolean launch, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            Vector3d f = SpellFx.forward(caster, store);
            SpellFx.sound("SFX_Ability_Wind_Strike_Slash", pos, cb);
            Vector3d side = new Vector3d(-f.z, 0, f.x);
            for (int i = -1; i <= 1; i++)                                               // arc de flammes de la jambe
                SpellFx.fx(FX_FIRE, Kit.chest(pos).add(new Vector3d(f).mul(1.1)).add(new Vector3d(side).mul(0.7 * i)).add(0, launch ? 0.3 : -0.2, 0),
                        0.45f, store, cb);
            for (Ref<EntityStore> e : Kit.cone(caster, pos, f, REACH, HALF_DEG, store)) {
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, "Bludgeoning", DAMAGE, launch && p != null ? Kit.away(pos, p, 12, 5) : null, Arts.FX_HIT, Arts.SFX_HIT, store, cb);
            }
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (qilin != null) qilin.remove(cb); }

        @Override public void abort() { if (qilin != null) qilin.abort(); }
    }
}
