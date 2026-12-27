package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Griffe du Dragon Spectral (technique de Ki peu commune, niv. 40), refaite le 2026-12-20.
 *
 * Deroule (geste GriffeDragon : main en griffe levee derriere l'epaule, puis abattue en diagonale a 0,35 s) :
 *  1. Bond (0 s) : bond de 5 blocs vers l'ennemi vise (ou droit devant), une brume de Ki bleu reste au point de depart.
 *  2. Griffe (0,35 s) : au moment ou la main s'abat, un dragon de Ki spectral (1,5x) surgit dans le dos du lanceur et
 *     traverse la cible en piquant, griffes en avant : trois entailles paralleles en diagonale sur la cible, gerbe de sang.
 *     130 degats, Saignement x2 (8 s) ; x1,5 dans le dos.
 *  3. Le dragon continue 4 blocs et se dissipe en fumee bleue.
 * Sans cible, la griffe dechire l'air devant le lanceur et le dragon passe quand meme.
 * Fiche : scripts/runes/specs/Rune_GriffeDragonSpectral.json
 */
public final class GriffeDragonSpectral implements RuneSpell {

    private static final double RANGE = 5, REACH = 2.8, DRAGON_SPEED = 26, PASS = 4;
    private static final float DAMAGE = 130f, BACK_MULT = 1.5f, BLEED_SEC = 8f, SCALE = 1.5f;
    private static final long STRIKE_MS = 350, MAX_MS = 9_000;
    private static final String FX_SLASH = "Daggers_Signature_Slash", FX_KI = "Arts_Ki_Bleu", SFX_SWIPE = "SFX_Fen_Stalker_Attack_Swipe";

    @Override public String id() { return "GriffeDragonSpectral"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> t = Kit.target(caster, store, RANGE + 3);
        Vector3d tp = SpellFx.position(t, store);
        Vector3d dir = tp != null ? new Vector3d(tp).sub(pos) : SpellFx.forward(caster, store);
        double dist = tp != null ? Math.max(0.5, SpellFx.horizontalDistance(pos, tp) - 1.2) : RANGE;
        Kit.dash(caster, dir, Math.min(RANGE, dist) * 4.0, 1.2, store, cb);
        SpellFx.fx(FX_KI, new Vector3d(pos).add(0, 0.8, 0), 0.8f, store, cb);
        SpellFx.fx("Block_Land_Hard_Dust", pos, 0.7f, store, cb);
        return new Active(t);
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Ref<EntityStore> aim;
        final Kit.Dots dots = new Kit.Dots();
        Figure dragon;
        Vector3d dir;
        double flown, length;
        long lastFx;
        boolean struck;

        Active(Ref<EntityStore> aim) { this.aim = aim; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            long t = now - startAt;
            if (t > MAX_MS) return true;
            if (!struck && t >= STRIKE_MS) strike(caster, store, cb);
            if (dragon != null) {
                double step = DRAGON_SPEED * 0.05;
                dragon.fly(step, 0.1, 3, t, store);
                flown += step;
                if (now - lastFx >= 60) { lastFx = now; SpellFx.fx(FX_KI, dragon.pos, 0.6f, store, cb); }
                if (flown >= length) {
                    SpellFx.fx(FX_KI, dragon.pos, 1.3f, store, cb);
                    SpellFx.fx("Effect_Death_Void", dragon.pos, 0.8f, store, cb);
                    dragon.remove(cb);
                    dragon = null;
                }
            }
            return struck && dragon == null && dots.tick(caster, now, store, cb);
        }

        void strike(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            struck = true;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            Vector3d fwd = SpellFx.forward(caster, store);
            Ref<EntityStore> t = aim;
            Vector3d tp = SpellFx.position(t, store);
            if (!Kit.alive(t, store) || tp == null || tp.distance(pos) > REACH + 1)
                t = Kit.nearest(caster, Kit.chest(pos).add(fwd), REACH, null, store);
            Vector3d target = t != null ? Kit.chestOf(t, store) : Kit.chest(pos).add(new Vector3d(fwd).mul(2.2));
            // le dragon surgit dans le dos et pique a travers la cible
            Vector3d from = Kit.chest(pos).add(new Vector3d(fwd).mul(-2.0)).add(0, 1.8, 0);
            dir = new Vector3d(target).sub(from).normalize();
            length = from.distance(target) + PASS;
            dragon = Figure.spawn(Figure.DRAGON_SPECTRAL, SCALE, from, dir, store, cb);
            dragon.anim(Figure.A_PLANE, store);                                    // pique ailes repliees a travers la cible
            SpellFx.fx(FX_KI, from, 1.0f, store, cb);
            SpellFx.sound(SFX_SWIPE, target, cb);
            SpellFx.sound("SFX_Daggers_T2_Slash_Impact", target, cb);
            Vector3d side = new Vector3d(-fwd.z, 0, fwd.x);
            for (int i = -1; i <= 1; i++) {                                        // trois entailles paralleles en diagonale
                Vector3d p = new Vector3d(target).add(new Vector3d(side).mul(0.32 * i)).add(0, 0.18 * i, 0);
                SpellFx.fx(FX_SLASH, p, 0.55f, store, cb);
            }
            if (t == null) return;
            float dmg = Arts.fromBehind(caster, t, store) ? DAMAGE * BACK_MULT : DAMAGE;
            Kit.hit(caster, t, "Physical", Degats.rapport(dmg, DAMAGE), new Vector3d(dir).mul(3).add(0, 1.5, 0), Arts.FX_BLOOD, null, store, cb);
            Arts.status(caster, t, StatutType.SAIGNEMENT, BLEED_SEC, 2, dots, store, cb);
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (dragon != null) dragon.remove(cb); }

        @Override public void abort() { if (dragon != null) dragon.abort(); }
    }
}
