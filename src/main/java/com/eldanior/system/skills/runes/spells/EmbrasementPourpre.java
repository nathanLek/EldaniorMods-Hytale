package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Embrasement Pourpre (technique de Ki rare, niv. 180), refait le 2026-12-20 : on VOIT la boule de foudre.
 *
 * Deroule (geste PaumesDragon : paumes aux hanches 0,2 - 0,5 s, poussee a 0,57 s) :
 *  1. Charge (0 - 0,55 s) : entre les paumes, une boule de foudre pourpre (facettes d'energie, eclairs accroches) grossit
 *     en crepitant.
 *  2. Lancer (0,57 s) : la boule part droit dans l'axe du regard (20 blocs/s, 20 blocs) en tournoyant ; des arcs en jaillissent
 *     vers les ennemis qu'elle frole (3 blocs, sans degats).
 *  3. Eclatement : au premier ennemi, contre un mur ou au bout de sa course : eclair, tonnerre, souffle ; 160 degats de foudre
 *     et Ralenti 3 s aux ennemis a 3 blocs.
 * Fiche : scripts/runes/specs/Rune_EmbrasementPourpre.json
 */
public final class EmbrasementPourpre implements RuneSpell {

    private static final double RANGE = 20, SPEED = 20, HIT_R = 1.1, BLAST = 3, NEAR = 3;
    private static final float DAMAGE = 160f, SLOW_SEC = 3f;
    private static final long THROW_AT = 570, MAX_MS = 3_000;

    @Override public String id() { return "EmbrasementPourpre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound("SFX_Ability_Charged_Shot_Charge", pos, cb);
        return new Active();
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        Figure orb;
        Vector3d dir;
        double ran, spin;
        long lastFx, lastArc;

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            long el = now - startAt;
            if (pos == null || el > MAX_MS) return true;
            spin += 0.55;
            Vector3d turn = new Vector3d(Math.cos(spin), 0.3 * Math.sin(spin * 0.7), Math.sin(spin));
            if (dir == null) {
                Vector3d fwd = SpellFx.forward(caster, store);
                Vector3d palms = new Vector3d(pos).add(0, 1.0, 0).add(new Vector3d(fwd.x, 0, fwd.z).normalize().mul(0.75));
                if (orb == null && el >= 80) orb = Figure.spawn(Figure.ORBE_FOUDRE, 0.45f, palms, turn, store, cb);
                if (orb != null) orb.place(palms, turn, 1.0, store);
                if (now - lastFx >= 90) { lastFx = now; SpellFx.fx(Arts.FX_ZAP, palms, 0.15f + el / 3000f, store, cb); }
                if (el < THROW_AT) return false;
                dir = SpellFx.lookDirection(caster, store);
                Vector3d from = new Vector3d(pos).add(0, 1.4, 0).add(new Vector3d(dir).mul(0.9));
                if (orb != null) orb.remove(cb);
                orb = Figure.spawn(Figure.ORBE_FOUDRE, 0.8f, from, turn, store, cb);   // la poussee la gonfle
                SpellFx.fx(Arts.FX_ZAP, from, 0.6f, store, cb);
                SpellFx.sound(Arts.SFX_ZAP, from, cb);
                return false;
            }
            var world = SpellFx.world(store);
            for (int i = 0; i < 2; i++) {
                double step = SPEED * 0.05 / 2;
                orb.pos.add(new Vector3d(dir).mul(step));
                ran += step;
                if (Kit.nearest(caster, orb.pos, HIT_R, null, store) != null || Kit.solid(world, orb.pos) || ran >= RANGE) {
                    burst(caster, new Vector3d(orb.pos), store, cb);
                    return true;
                }
            }
            orb.place(orb.pos, turn, 1.0, store);
            if (now - lastFx >= 80) { lastFx = now; SpellFx.fx(Arts.FX_ZAP, orb.pos, 0.3f, store, cb); }
            if (now - lastArc >= 150) {                                        // arcs vers ceux qu'elle frole
                lastArc = now;
                for (Ref<EntityStore> e : Kit.sphere(caster, orb.pos, NEAR, store)) {
                    Vector3d c = Kit.chestOf(e, store);
                    if (c != null) SpellFx.arc(Arts.FX_ZAP, orb.pos, c, 0.2f, store, cb);
                }
            }
            return false;
        }

        void burst(Ref<EntityStore> caster, Vector3d at, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            orb.remove(cb);
            orb = null;
            SpellFx.fx("Taranis_Sky_Flash", at, 0.6f, store, cb);
            SpellFx.fx(Arts.FX_ZAP, at, 1.3f, store, cb);
            SpellFx.fx("Explosion_Small", at, 0.7f, store, cb);
            Arts.thunder(at, store);
            SpellFx.shake(at, 8, "Impact_Light", store);
            for (Ref<EntityStore> e : Kit.sphere(caster, at, BLAST, store)) {
                Kit.hit(caster, e, "Lightning", DAMAGE, null, Arts.FX_ZAP, null, store, cb);
                Arts.status(caster, e, StatutType.RALENTI, SLOW_SEC, 1, null, store, cb);
            }
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (orb != null) orb.remove(cb); }

        @Override public void abort() { if (orb != null) orb.abort(); }
    }
}
