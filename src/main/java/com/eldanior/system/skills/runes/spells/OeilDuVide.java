package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Oeil du Vide (technique de Ki epique, niv. 300), refaite le 2026-12-20 : on VOIT l'oeil.
 *
 * Deroule (geste Oeil : la main couvre l'oeil 0,2 - 0,33 s, l'oeil s'ouvre a 0,42 s) :
 *  1. Regard (0,42 s) : un oeil du vide geant (1,8x, pupille fendue, paupieres d'ombre) s'ouvre au-dessus de la cible (25 blocs,
 *     joueur ou monstre non boss, en vue directe) et la fixe ; brume d'ombre autour d'elle et autour du lanceur.
 *  2. Echange (0,8 s) : le vide avale les deux corps (eclats d'ombre) et les recrache a la place l'un de l'autre ; l'oeil se
 *     referme. La cible : Exposee 5 s (+20 % de degats subis), Ralentie x2 4 s.
 * Sans cible valable : l'oeil s'ouvre 6 blocs devant, cherche autour de lui et se referme ; le lanceur en est averti.
 * Fiche : scripts/runes/specs/Rune_OeilDuVide.json
 */
public final class OeilDuVide implements RuneSpell {

    private static final double RANGE = 25;
    private static final float EXPOSE_SEC = 5f, SLOW_SEC = 4f, SCALE = 1.8f;
    private static final long OPEN_AT = 420, SWAP_AT = 800, CLOSE_MS = 300;

    @Override public String id() { return "OeilDuVide"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d tp = SpellFx.position(t, store);
        String why = null;
        if (tp == null) why = "Aucune cible que l'œil puisse saisir.";
        else if (Arts.isBoss(t, store)) why = "L'œil ne peut saisir un boss.";
        else if (!clear(SpellFx.world(store), Kit.chest(pos), Kit.chest(tp))) why = "La cible doit être en vue directe.";
        if (why != null) {
            Arts.tell(caster, store, "<color:gray>" + why + "</color>");
            t = null;
        }
        return new Active(t);
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Ref<EntityStore> t;
        Figure eye;
        boolean swapped;
        long lastFx;

        Active(Ref<EntityStore> t) { this.t = t; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            long el = now - startAt;
            if (pos == null) return true;
            if (el < OPEN_AT) return false;
            Vector3d tp = t != null && Kit.alive(t, store) ? SpellFx.position(t, store) : null;
            Vector3d fwd = SpellFx.forward(caster, store);
            Vector3d over = tp != null ? new Vector3d(tp).add(0, 3.2, 0)
                    : new Vector3d(pos).add(new Vector3d(fwd.x, 0, fwd.z).normalize().mul(6)).add(0, 2.6, 0);
            Vector3d gaze = tp != null ? new Vector3d(pos).sub(over) : new Vector3d(Math.sin(el / 160.0), -0.2, Math.cos(el / 160.0));
            if (eye == null) {
                eye = Figure.spawn(Figure.OEIL_VIDE, SCALE, over, gaze, store, cb);
                SpellFx.fx(Arts.FX_VOID, over, 1.0f, store, cb);
                SpellFx.sound(Arts.SFX_VOID, over, cb);
            }
            eye.place(over, gaze, 0.5, store);
            if (now - lastFx >= 110) {
                lastFx = now;
                if (tp != null) { SpellFx.fx(Arts.FX_MIST, Kit.chest(tp), 0.6f, store, cb); SpellFx.fx(Arts.FX_MIST, Kit.chest(pos), 0.6f, store, cb); }
            }
            if (el < SWAP_AT) return false;
            if (!swapped) {
                swapped = true;
                if (tp != null) swap(caster, pos, tp, store, cb);
            }
            if (el >= SWAP_AT + CLOSE_MS) {
                SpellFx.fx("Effect_Death_Void", eye.pos, 0.9f, store, cb);
                eye.remove(cb);
                return true;
            }
            return false;
        }

        void swap(Ref<EntityStore> caster, Vector3d a0, Vector3d b0, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d a = new Vector3d(a0), b = new Vector3d(b0);
            SpellFx.fx(Arts.FX_VOID, Kit.chest(a), 1.0f, store, cb);
            SpellFx.fx(Arts.FX_VOID, Kit.chest(b), 1.0f, store, cb);
            SpellFx.protectFromFall(caster, 2_000, store);
            SpellFx.teleport(caster, b, SpellFx.facing(new Vector3d(a).sub(b), false), store, cb);
            SpellFx.teleport(t, a, store, cb);
            SpellFx.sound(Arts.SFX_VOID, b, cb);
            SpellFx.sound(Arts.SFX_VOID, a, cb);
            Arts.status(caster, t, StatutType.EXPOSE, EXPOSE_SEC, 1, null, store, cb);
            Arts.status(caster, t, StatutType.RALENTI, SLOW_SEC, 2, null, store, cb);
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (eye != null) eye.remove(cb); }

        @Override public void abort() { if (eye != null) eye.abort(); }
    }

    /** Aucun bloc solide entre a et b (pas de 0,5 bloc). */
    static boolean clear(com.hypixel.hytale.server.core.universe.world.World world, Vector3d a, Vector3d b) {
        double len = a.distance(b);
        for (double t = 1.0; t < len - 0.8; t += 0.5)
            if (Kit.solid(world, new Vector3d(a).lerp(b, t / len))) return false;
        return true;
    }
}
