package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Griffe du Dragon Devorant (technique de Ki rare, niv. 160), refaite le 2026-12-20.
 *
 * Deroule (geste GriffeDragon : main en griffe levee, abattue a 0,35 s) :
 *  1. La griffe s'abat (0,35 s) : un dragon d'or (1,6x) jaillit de la main et fond sur l'ennemi vise (6 blocs, sinon droit
 *     devant), gueule ouverte.
 *  2. Morsure : 200 degats, gerbe d'eclats d'or ; le dragon referme les machoires sur la cible et revient vers le lanceur en
 *     la trainant : elle est ramenee a 1,5 bloc de lui, Affaiblie 6 s. Il rentre dans la main dans un eclat d'or.
 * Sans cible, le dragon mord l'air au bout de sa course et revient.
 * Fiche : scripts/runes/specs/Rune_GriffeDragonDevorant.json
 */
public final class GriffeDragonDevorant implements RuneSpell {

    private static final double RANGE = 6, SPEED = 24, KEEP = 1.5;
    private static final float DAMAGE = 200f, WEAK_SEC = 6f, SCALE = 1.6f;
    private static final long STRIKE_MS = 350, MAX_MS = 3_000;
    private static final String FX_GOLD = "Chronos_Gold", FX_KI = "Arts_Ki_Or";

    @Override public String id() { return "GriffeDragonDevorant"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        return new Active(Kit.target(caster, store, RANGE + 1));
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        Ref<EntityStore> prey;
        Figure dragon;
        Vector3d goal;
        boolean back, bitten;
        long lastFx;

        Active(Ref<EntityStore> prey) { this.prey = prey; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            long t = now - startAt;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null || t > MAX_MS) return true;
            if (t < STRIKE_MS) return false;
            Vector3d fwd = SpellFx.forward(caster, store);
            Vector3d hand = Kit.chest(pos).add(new Vector3d(fwd).mul(0.8)).add(0, 0.3, 0);
            if (dragon == null) {
                Vector3d tp = Kit.chestOf(prey, store);
                if (!Kit.alive(prey, store) || tp == null || tp.distance(pos) > RANGE + 1.5) { prey = null; tp = null; }
                goal = tp != null ? tp : new Vector3d(hand).add(new Vector3d(fwd).mul(RANGE));
                dragon = Figure.spawn(Figure.DRAGON_OR, SCALE, hand, new Vector3d(goal).sub(hand), store, cb);
                dragon.anim(Figure.A_PLANE, store);                               // file ailes collees vers la proie
                SpellFx.fx(FX_GOLD, hand, 0.8f, store, cb);
                SpellFx.sound("SFX_Eldanior_Ryu_Roar", hand, cb);
                SpellFx.sound("SFX_Fen_Stalker_Attack_Swipe", hand, cb);
                return false;
            }
            if (now - lastFx >= 70) { lastFx = now; SpellFx.fx(FX_KI, dragon.pos, 0.7f, store, cb); }
            double step = SPEED * 0.05;
            if (!back) {
                Vector3d live = prey != null ? Kit.chestOf(prey, store) : null;
                if (live != null) goal = live;
                dragon.steer(goal, 0.5);
                dragon.fly(step, 0.05, 3, t, store);
                if (dragon.pos.distance(goal) <= 1.2) bite(caster, store, cb);
                return false;
            }
            if (now - startAt > STRIKE_MS + 900) dragon.anim(Figure.A_VOL, store);   // puis bat des ailes en remorquant
            dragon.steer(hand, 0.5);                                              // retour : il traine sa proie
            dragon.fly(step * 0.85, 0.05, 3, t, store);
            if (prey != null && Kit.alive(prey, store)) {
                Vector3d p = SpellFx.position(prey, store);
                if (p != null && SpellFx.horizontalDistance(pos, p) > KEEP + 0.3)
                    SpellFx.hold(prey, new Vector3d(dragon.pos).add(0, -0.9, 0), null, store);
            }
            if (dragon.pos.distance(hand) <= 1.2) {
                SpellFx.fx(FX_GOLD, hand, 1.0f, store, cb);
                SpellFx.sound("SFX_Ability_Wind_Strike_Slash", hand, cb);
                dragon.remove(cb);
                return true;
            }
            return false;
        }

        void bite(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            back = true;
            dragon.anim(Figure.A_SECOUSSE, store);                                // la morsure secoue tout le corps
            SpellFx.fx(FX_GOLD, goal, 1.2f, store, cb);
            SpellFx.sound("SFX_Daggers_T2_Slash_Impact", goal, cb);
            if (prey == null || bitten) return;
            bitten = true;
            Kit.hit(caster, prey, "Physical", DAMAGE, null, Arts.FX_HIT, Arts.SFX_HIT, store, cb);
            Arts.status(caster, prey, StatutType.AFFAIBLI, WEAK_SEC, 1, null, store, cb);
            if (Kit.isPlayer(prey, store) || Arts.isBoss(prey, store)) prey = null;   // les joueurs et boss ne sont pas trimballes
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (dragon != null) dragon.remove(cb); }

        @Override public void abort() { if (dragon != null) dragon.abort(); }
    }
}
