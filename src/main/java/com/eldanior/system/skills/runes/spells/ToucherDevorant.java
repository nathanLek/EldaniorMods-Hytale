package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Toucher Devorant (technique de Ki legendaire, niv. 600), refait le 2026-12-20 : une main d'ombre geante qu'on VOIT.
 *
 * Deroule (geste Etreinte : bras tendu, l'autre main tient le poignet, la prise se serre par a-coups) :
 *  1. Appel (0 - 0,35 s) : le sol se fend d'ombre sous la cible (8 blocs) ; une main d'ombre geante (3x) en sort dans son dos
 *     et monte jusqu'a l'envelopper, paume vers le lanceur.
 *  2. Etreinte (3 s) : la cible est tenue dans la main, immobilisee ; 30 % de son mana et de son endurance actuels lui sont
 *     voles a la prise ; chaque seconde, la main se serre (secousse, eclat d'ombre) : 6 % de ses PV max (900 au plus en
 *     tout), rendus au lanceur par un filet d'ombre qui remonte jusqu'a sa main.
 *  3. Fin : la main se referme et s'enfonce dans le sol. Un coup recu de plus de 10 % des PV max du lanceur rompt la prise.
 * Sans cible : la main sort de terre 5 blocs devant, se referme sur le vide et replonge.
 * Limite : les buffs de la cible ne sont pas voles (le moteur n'expose pas de liste d'effets transferable).
 * Fiche : scripts/runes/specs/Rune_ToucherDevorant.json
 */
public final class ToucherDevorant implements RuneSpell {

    private static final double RANGE = 8;
    private static final float STEAL = 0.30f, PER_SEC = 0.06f, MAX_TOTAL = 900f, BREAK = 0.10f, SCALE = 3.0f;
    private static final long RISE_MS = 350, HOLD_MS = 3_000, SINK_MS = 400, PULSE_MS = 1_000;

    @Override public String id() { return "ToucherDevorant"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        if (!Kit.alive(t, store)) t = null;
        Vector3d at = t != null ? SpellFx.position(t, store) : null;
        if (at == null) {
            Vector3d fwd = SpellFx.forward(caster, store);
            at = Kit.freeAlong(SpellFx.world(store), pos, new Vector3d(fwd.x, 0, fwd.z).normalize(), 5);
            Arts.tell(caster, store, "<color:gray>Aucun ennemi visé à 8 blocs : la main se referme sur le vide.</color>");
        } else {
            SpellFx.lockInPlace(t, RISE_MS + HOLD_MS, store);
            Kit.buff(t, Kit.SLOW_HARD, (RISE_MS + HOLD_MS) / 1000f, cb);
        }
        SpellFx.fx(Arts.FX_VOID, at, 1.1f, store, cb);
        SpellFx.fx("Block_Land_Hard_Dust", at, 1.0f, store, cb);
        SpellFx.sound(Arts.SFX_VOID, at, cb);
        return new Active(t, at, pos, Kit.maxHp(caster, store));
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Ref<EntityStore> t;
        final Vector3d ground;
        final Vector3d side;                                          // la main se tient derriere la cible, paume vers le lanceur
        final float casterMax;
        Figure hand;
        float total;
        long lastPulse, lastThread;
        boolean stole, sinking;
        long sinkAt;
        volatile boolean broken;

        Active(Ref<EntityStore> t, Vector3d ground, Vector3d casterPos, float casterMax) {
            this.t = t; this.ground = new Vector3d(ground); this.casterMax = casterMax;
            Vector3d d = new Vector3d(ground).sub(casterPos);
            d.y = 0;
            this.side = d.lengthSquared() > 1e-6 ? d.normalize() : new Vector3d(0, 0, 1);
            this.lastPulse = startAt + RISE_MS;
        }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            if (amount > casterMax * BREAK) broken = true;
            return amount;
        }

        /** Centre de la main : derriere la cible, a hauteur de buste ; rise 0..1 la fait sortir du sol. */
        Vector3d handAt(Vector3d base, double rise) {
            return new Vector3d(base).add(new Vector3d(side).mul(0.7)).add(0, -2.6 + 3.4 * rise, 0);
        }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d me = SpellFx.position(caster, store);
            if (me == null) return true;
            long el = now - startAt;
            Vector3d base = t != null && Kit.alive(t, store) ? SpellFx.position(t, store) : null;
            if (base == null) base = ground;
            Vector3d face = new Vector3d(side).negate();                // paume tournee vers le lanceur
            if (hand == null) hand = Figure.spawn(Figure.MAIN_OMBRE, SCALE, handAt(base, 0), face, store, cb);
            if (sinking) {                                              // la main se referme et replonge
                double k = Math.min(1, (now - sinkAt) / (double) SINK_MS);
                hand.place(handAt(base, 1 - k), face, 0, store);
                if (k >= 1) { SpellFx.fx(Arts.FX_VOID, base, 0.9f, store, cb); hand.remove(cb); return true; }
                return false;
            }
            if (el < RISE_MS) {
                hand.place(handAt(base, el / (double) RISE_MS), face, 0, store);
                if (el % 100 < 50) SpellFx.fx(Arts.FX_MIST, base, 0.7f, store, cb);
                return false;
            }
            boolean holding = t != null && Kit.alive(t, store) && !broken;
            if (!holding || el >= RISE_MS + HOLD_MS) {
                if (holding) pulse(caster, store, cb);
                if (broken) Arts.tell(caster, store, "<color:gray>Le coup reçu a rompu la prise.</color>");
                if (t != null) SpellFx.unlock(t);
                if (t == null) { SpellFx.fx(Arts.FX_VOID, hand.pos, 0.8f, store, cb); SpellFx.sound("SFX_Crystal_Break", hand.pos, cb); }
                sinking = true;
                sinkAt = now;
                return false;
            }
            if (!stole) {                                               // la main se referme : vol du mana et de l'endurance
                stole = true;
                Arts.steal(caster, t, STEAL, store);
                SpellFx.fx(Arts.FX_DRAIN, Kit.chest(base), 1.0f, store, cb);
                SpellFx.sound("SFX_Crawler_Void_Alerted", base, cb);
            }
            double squeeze = Math.max(0, 1 - (now - lastPulse) / 250.0) * 0.12;   // secousse a chaque serrement
            hand.place(handAt(base, 1).add(new Vector3d(side).mul(-squeeze)), face, 0, store);
            if (now - lastThread >= 140) {                              // filet d'ombre de la cible a la main du lanceur
                lastThread = now;
                Vector3d palm = new Vector3d(me).add(0, 1.35, 0).add(new Vector3d(side).mul(0.9));
                Kit.trail(Arts.FX_MIST, Kit.chest(base), palm, 1.1, 0.3f, store, cb);
            }
            if (now - lastPulse >= PULSE_MS) { lastPulse = now; pulse(caster, store, cb); }
            return false;
        }

        void pulse(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            float dmg = Math.min(Kit.maxHp(t, store) * PER_SEC, MAX_TOTAL - total);
            if (dmg <= 0) return;
            total += dmg;
            Kit.hit(caster, t, "Elemental", Degats.effet(dmg), null, Arts.FX_DRAIN, "SFX_Daggers_T2_Stab_Impact", store, cb);
            SpellFx.heal(caster, dmg, store);
            Vector3d c = Kit.chestOf(caster, store);
            if (c != null) SpellFx.fx(Arts.FX_MIST, c, 0.6f, store, cb);
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (hand != null) hand.remove(cb); if (t != null) SpellFx.unlock(t); }

        @Override public void abort() { if (hand != null) hand.abort(); if (t != null) SpellFx.unlock(t); }
    }
}
