package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Sceau des Deux Lunes (technique d'epee epique, niv. 350 ; epee requise), refait le 2026-12-20 : on VOIT les deux lunes.
 *
 * Deroule (geste de sceau de la main gauche) :
 *  1. Trace (0 - 0,3 s) : la pointe trace un cercle ; deux croissants de Ki (une lune blanche, une lune d'ombre, 0,8x) s'en
 *     detachent et filent vers la cible (12 blocs) : 120 degats a l'arrivee.
 *  2. Marque (6 s) : les deux lunes tournent au-dessus de la tete de la cible, face a face.
 *  3. Sceau : si un AUTRE membre du groupe la frappe pendant la marque, les deux lunes se referment sur elle et se brisent :
 *     figee 2 s (etourdie et immobilisee) + 250 degats. Sinon elles s'effacent au bout de 6 s.
 * Sans cible : les deux lunes filent 12 blocs devant et marquent le premier ennemi qu'elles croisent, ou s'effacent.
 * Fiche : scripts/runes/specs/Rune_SceauDeuxLunes.json
 */
public final class SceauDeuxLunes implements RuneSpell {

    private static final double RANGE = 12, SPEED = 36, HIT_R = 1.3;
    private static final float DAMAGE = 120f, SEAL = 250f, MANA = 300f, SCALE = 0.8f;
    private static final long MARK_MS = 6_000, FREEZE_MS = 2_000, CLOSE_MS = 220, MAX_MS = 8_000;

    @Override public String id() { return "SceauDeuxLunes"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        if (!Arts.hasBlade(caster, store)) { Arts.noBlade(caster, MANA, store); return null; }
        Vector3d look = SpellFx.lookDirection(caster, store);
        Vector3d from = new Vector3d(pos).add(0, 1.4, 0).add(new Vector3d(look).mul(1.1));
        SpellFx.sound("SFX_Ability_Wind_Strike_Slash", from, cb);
        return new Active(Kit.target(caster, store, RANGE), from, look, store, cb);
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Vector3d look, flight;
        final Figure white, dark;
        Ref<EntityStore> t;
        volatile Ref<EntityStore> hitBy;
        double ran;
        long markedAt, closeAt;

        Active(Ref<EntityStore> t, Vector3d from, Vector3d look, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            this.t = Kit.alive(t, store) ? t : null;
            this.look = new Vector3d(look);
            this.flight = new Vector3d(from);
            this.white = Figure.spawn(Figure.CROISSANT_BLANC, SCALE, from, look, store, cb);
            this.dark = Figure.spawn(Figure.CROISSANT_OMBRE, SCALE, from, look, store, cb);
        }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (SpellFx.position(caster, store) == null || now - startAt > MAX_MS) return true;
            if (markedAt == 0) {                                               // vol des deux lunes
                double step = SPEED * 0.05;
                Vector3d goal = Kit.alive(t, store) ? Kit.chestOf(t, store) : null;
                if (goal != null) {
                    Vector3d d = new Vector3d(goal).sub(flight);
                    if (d.length() <= step) mark(caster, store, cb);
                    else flight.add(d.normalize().mul(step));
                } else {
                    flight.add(new Vector3d(look).mul(step));
                    ran += step;
                    Ref<EntityStore> e = Kit.nearest(caster, flight, HIT_R, null, store);
                    if (e != null) { t = e; mark(caster, store, cb); }
                    else if (ran >= RANGE || Kit.solid(SpellFx.world(store), flight)) { fade(store, cb); return true; }
                }
                double s = (now - startAt) / 50.0;
                Vector3d side = new Vector3d(-look.z, 0, look.x).normalize().mul(0.5);
                white.place(new Vector3d(flight).add(new Vector3d(side).mul(Math.cos(s))).add(0, 0.3 * Math.sin(s), 0), look, 0.6, store);
                dark.place(new Vector3d(flight).sub(new Vector3d(side).mul(Math.cos(s))).sub(0, 0.3 * Math.sin(s), 0), look, 0.6, store);
                return false;
            }
            Vector3d p = SpellFx.position(t, store);
            if (p == null || !Kit.alive(t, store)) { fade(store, cb); return true; }
            Vector3d head = new Vector3d(p).add(0, 2.5, 0);
            if (closeAt > 0) {                                                 // les lunes se referment sur la cible
                double k = Math.min(1, (now - closeAt) / (double) CLOSE_MS);
                Vector3d c = Kit.chest(p);
                white.place(new Vector3d(head).add(0.9 * (1 - k), 0, 0).lerp(c, k), new Vector3d(-1, 0, 0), 0, store);
                dark.place(new Vector3d(head).add(-0.9 * (1 - k), 0, 0).lerp(c, k), new Vector3d(1, 0, 0), 0, store);
                if (k < 1) return false;
                Kit.stun(t, FREEZE_MS, store, cb);
                SpellFx.lockInPlace(t, FREEZE_MS, store);
                Kit.hit(caster, t, "Elemental", SEAL, null, "Chronos_Burst", "SFX_Crystal_Break", store, cb);
                SpellFx.fx(Arts.FX_GOLD, c, 0.9f, store, cb);
                SpellFx.fx(Arts.FX_VOID, c, 0.8f, store, cb);
                fade(store, cb);
                return true;
            }
            if (now - markedAt >= MARK_MS) { fade(store, cb); return true; }
            double a = (now - markedAt) / 300.0;                                // elles tournent au-dessus de la tete
            Vector3d off = new Vector3d(Math.cos(a) * 0.9, 0.1 * Math.sin(a * 2), Math.sin(a) * 0.9);
            white.place(new Vector3d(head).add(off), new Vector3d(off).negate(), 0, store);
            dark.place(new Vector3d(head).sub(off), off, 0, store);
            Ref<EntityStore> by = hitBy;
            hitBy = null;
            if (by != null && Arts.partyMember(caster, by, store)) { closeAt = now; Arts.MARKS.remove(t); }
            return false;
        }

        void mark(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            markedAt = System.currentTimeMillis();
            Kit.hit(caster, t, "Physical", DAMAGE, null, "Impact_Sword_Charged", "SFX_Sword_T2_Impact", store, cb);
            Arts.MARKS.put(t, attacker -> hitBy = attacker);
        }

        void fade(Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx("Impact_Dagger_Slash", white.pos, 0.5f, store, cb);
            SpellFx.fx(Arts.FX_VOID, dark.pos, 0.4f, store, cb);
            white.remove(cb);
            dark.remove(cb);
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { white.remove(cb); dark.remove(cb); if (t != null) Arts.MARKS.remove(t); }

        @Override public void abort() { white.abort(); dark.abort(); if (t != null) Arts.MARKS.remove(t); }
    }
}
