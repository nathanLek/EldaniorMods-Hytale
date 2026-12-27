package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Doigt de la Mort (technique de Ki rare, niv. 180), refaite le 2026-12-20 : une aiguille de Ki qu'on VOIT.
 *
 * Deroule (geste DoigtTendu : index pointe a 0,2 s, pichenette a 0,35 s) :
 *  1. Condensation (0 - 0,35 s) : le Ki du vide se ramasse en un point au bout de l'index (lueur violette, sifflement).
 *  2. Tir (0,35 s) : une aiguille de Ki du vide (1x, longue et fine) part du doigt a 70 blocs/s vers la cible (20 blocs) ;
 *     elle la traverse de part en part (eclat a l'entree, bouffee a la sortie) et file encore 3 blocs avant de s'eteindre.
 *     La cible : 260 degats qui passent armure et boucliers, Esprit Embrume x1.
 * Sans cible : l'aiguille file droit dans l'axe du regard sur 20 blocs et perce le premier ennemi qu'elle croise.
 * Fiche : scripts/runes/specs/Rune_DoigtDeLaMort.json
 */
public final class DoigtDeLaMort implements RuneSpell {

    private static final double RANGE = 20, SPEED = 70, OVERSHOOT = 3, HIT_R = 0.9;
    private static final float DAMAGE = 260f, MIST_SEC = 15f, SCALE = 1.0f;
    private static final long SHOOT_AT = 350, MAX_MS = 2_000;

    @Override public String id() { return "DoigtDeLaMort"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound("SFX_Ability_Charged_Shot_Charge", pos, cb);
        return new Active(Kit.target(caster, store, RANGE));
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Ref<EntityStore> t;
        Figure needle;
        Vector3d dir;
        double ran, left = RANGE;
        Ref<EntityStore> pierced;
        long lastFx;

        Active(Ref<EntityStore> t) { this.t = t; }

        static Vector3d finger(Vector3d pos, Vector3d look) { return new Vector3d(pos).add(0, 1.45, 0).add(new Vector3d(look).mul(0.95)); }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            long el = now - startAt;
            if (pos == null || el > MAX_MS) return true;
            Vector3d look = SpellFx.lookDirection(caster, store);
            if (needle == null) {
                if (el < SHOOT_AT) {                                         // le Ki se ramasse au bout du doigt
                    if (now - lastFx >= 90) { lastFx = now; SpellFx.fx(Arts.FX_VOID, finger(pos, look), 0.18f + el / 2000f, store, cb); }
                    return false;
                }
                Vector3d from = finger(pos, look);
                Vector3d c = Kit.alive(t, store) ? Kit.chestOf(t, store) : null;
                dir = c != null ? new Vector3d(c).sub(from).normalize() : new Vector3d(look);
                if (c != null) left = from.distance(c) + OVERSHOOT;
                needle = Figure.spawn(Figure.AIGUILLE_VIDE, SCALE, from, dir, store, cb);
                SpellFx.fx("Fujin_Gust", from, 0.3f, store, cb);
                SpellFx.sound(Arts.SFX_VOID, from, cb);
                return false;
            }
            int n = 4;                                                        // 3,5 blocs par tick, en 4 pas (pas de saut par-dessus)
            for (int i = 0; i < n; i++) {
                double step = SPEED * 0.05 / n;
                needle.place(new Vector3d(needle.pos).add(new Vector3d(dir).mul(step)), dir, 1.0, store);
                ran += step;
                if (pierced == null) {
                    Ref<EntityStore> e = Kit.nearest(caster, needle.pos, HIT_R, null, store);
                    if (e != null) pierce(caster, e, store, cb);
                }
                if (ran >= left || Kit.solid(SpellFx.world(store), needle.pos)) {
                    SpellFx.fx(Arts.FX_VOID, needle.pos, 0.5f, store, cb);
                    needle.remove(cb);
                    return true;
                }
            }
            SpellFx.fx(Arts.FX_MIST, needle.pos, 0.25f, store, cb);
            return false;
        }

        void pierce(Ref<EntityStore> caster, Ref<EntityStore> e, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            pierced = e;
            left = Math.min(left, ran + OVERSHOOT + 1);
            Vector3d c = Kit.chestOf(e, store);
            Arts.unblockable(caster, e, DAMAGE, "Chronos_Burst", store, cb);
            Arts.status(caster, e, StatutType.EMBRUME, MIST_SEC, 1, null, store, cb);
            if (c != null) {
                SpellFx.fx(Arts.FX_VOID, new Vector3d(c).add(new Vector3d(dir).mul(0.7)), 0.7f, store, cb);   // sortie dans le dos
                SpellFx.sound("SFX_Daggers_T2_Stab_Impact", c, cb);
            }
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (needle != null) needle.remove(cb); }

        @Override public void abort() { if (needle != null) needle.abort(); }
    }
}
