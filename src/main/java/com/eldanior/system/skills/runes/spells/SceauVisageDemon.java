package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Sceau du Visage Demoniaque (technique de Ki unique, niv. 420), refait le 2026-12-20 : on VOIT le masque.
 *
 * Deroule (geste Oeil : la main couvre le visage 0,2 - 0,33 s, puis s'ecarte a 0,42 s) :
 *  1. Le masque (0,42 s) : en ecartant la main, le lanceur arrache de son visage un masque de demon (cornes d'os, yeux et
 *     gueule de braise) qui reste suspendu devant lui, tourne vers la cible.
 *  2. Vol (0,6 s) : le masque fond sur la cible visee (15 blocs) a 30 blocs/s.
 *  3. Le sceau : il se plaque sur son visage et la tient 0,35 s (figee, brume d'ombre), puis se brise : 520 degats qui passent
 *     garde, esquive et boucliers (sur un joueur, ne descend pas sous 1 PV), Silence 3 s, Esprit Embrume x2.
 * Sans cible : le masque file 15 blocs devant et se brise sur le premier ennemi qu'il croise, ou s'eteint au bout.
 * Fiche : scripts/runes/specs/Rune_SceauVisageDemon.json
 */
public final class SceauVisageDemon implements RuneSpell {

    private static final double RANGE = 15, SPEED = 30, HIT_R = 1.2;
    private static final float DAMAGE = 520f, SILENCE_SEC = 3f, MIST_SEC = 15f, SCALE = 1.5f;
    private static final long TEAR_AT = 420, FLY_AT = 600, SEAL_MS = 350, MAX_MS = 3_000;

    @Override public String id() { return "SceauVisageDemon"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (SpellFx.position(caster, store) == null) return null;
        return new Active(Kit.target(caster, store, RANGE), SpellFx.lookDirection(caster, store));
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Vector3d look;
        Ref<EntityStore> t;
        Figure mask;
        double ran;
        long sealAt, lastFx;

        Active(Ref<EntityStore> t, Vector3d look) { this.t = t; this.look = new Vector3d(look).normalize(); }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            long el = now - startAt;
            if (pos == null || el > MAX_MS) return true;
            if (el < TEAR_AT) return false;
            Vector3d face = new Vector3d(pos).add(0, 1.65, 0).add(new Vector3d(look.x, 0, look.z).normalize().mul(0.9));
            Vector3d goal = Kit.alive(t, store) ? head(t, store) : null;
            if (mask == null) {                                           // arrache du visage
                mask = Figure.spawn(Figure.VISAGE_DEMON, SCALE, face, goal != null ? new Vector3d(goal).sub(face) : look, store, cb);
                SpellFx.fx(Arts.FX_VOID, face, 0.7f, store, cb);
                SpellFx.sound("SFX_Dragon_Void_Finale_Roar", face, cb);
                return false;
            }
            if (sealAt > 0) {                                             // plaque sur le visage de la cible
                Vector3d h = Kit.alive(t, store) ? head(t, store) : null;
                if (h == null) { shatter(caster, mask.pos, store, cb); return true; }
                mask.place(new Vector3d(h).add(new Vector3d(pos).sub(h).normalize().mul(0.45)), new Vector3d(pos).sub(h), 0.2, store);
                if (now - lastFx >= 90) { lastFx = now; SpellFx.fx(Arts.FX_MIST, h, 0.6f, store, cb); }
                if (now - sealAt < SEAL_MS) return false;
                Arts.unblockable(caster, t, DAMAGE, Arts.FX_VOID, store, cb);
                Arts.status(caster, t, StatutType.SILENCE, SILENCE_SEC, 1, null, store, cb);
                Arts.status(caster, t, StatutType.EMBRUME, MIST_SEC, 2, null, store, cb);
                shatter(caster, mask.pos, store, cb);
                return true;
            }
            if (el < FLY_AT) {                                            // suspendu devant le lanceur, il regarde sa proie
                mask.place(face.add(0, 0.08 * Math.sin(el / 60.0), 0), goal != null ? new Vector3d(goal).sub(face) : look, 0.3, store);
                return false;
            }
            double step = SPEED * 0.05;
            if (goal != null) {
                if (mask.glide(goal, step, 0.3, store)) seal(store, cb);
            } else {
                mask.place(new Vector3d(mask.pos).add(new Vector3d(look).mul(step)), look, 0.3, store);
                ran += step;
                Ref<EntityStore> e = Kit.nearest(caster, mask.pos, HIT_R, null, store);
                if (e != null) { t = e; seal(store, cb); }
                else if (ran >= RANGE || Kit.solid(SpellFx.world(store), mask.pos)) {
                    Arts.tell(caster, store, "<color:gray>Le masque n'a trouvé aucun visage et s'éteint.</color>");
                    shatter(caster, mask.pos, store, cb);
                    return true;
                }
            }
            if (now - lastFx >= 70) { lastFx = now; SpellFx.fx(Arts.FX_MIST, mask.pos, 0.45f, store, cb); }
            return false;
        }

        void seal(Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            sealAt = System.currentTimeMillis();
            SpellFx.lockInPlace(t, SEAL_MS + 100, store);
            Vector3d h = head(t, store);
            if (h != null) { SpellFx.fx(Arts.FX_VOID, h, 0.8f, store, cb); SpellFx.sound("SFX_Crawler_Void_Alerted", h, cb); }
        }

        void shatter(Ref<EntityStore> caster, Vector3d at, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx("Nyx_Chain_Burst", at, 0.8f, store, cb);
            SpellFx.fx("Effect_Death_Void", at, 0.8f, store, cb);
            SpellFx.sound("SFX_Crystal_Break", at, cb);
            if (mask != null) { mask.remove(cb); mask = null; }
        }

        static Vector3d head(Ref<EntityStore> e, Store<EntityStore> store) {
            Vector3d c = Kit.chestOf(e, store);
            return c != null ? c.add(0, 0.7, 0) : null;
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (mask != null) mask.remove(cb); }

        @Override public void abort() { if (mask != null) mask.abort(); }
    }
}
