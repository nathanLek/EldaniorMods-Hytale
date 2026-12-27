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
 * Balayage du Dragon-Tempete (technique de Ki rare, niv. 140), refait le 2026-12-20 : on VOIT le dragon.
 *
 * Deroule (geste de balayage tournoyant) :
 *  1. Appel (0 - 0,1 s) : un dragon-tempete (dragon de Ki parcouru d'eclairs, 1,3x) surgit dans le dos du lanceur.
 *  2. Balayage (0,1 - 0,55 s) : il fait un tour complet autour de lui a hauteur de buste (rayon 2,6 blocs), dans le sens du
 *     geste ; chaque ennemi a 5 blocs est frappe au moment ou le dragon passe devant lui : 180 degats de foudre, projete,
 *     Ralenti 3 s (arc electrique du dragon a la cible).
 *  3. Envol (0,55 - 0,9 s) : le dragon monte en spirale et disparait dans un coup de tonnerre.
 * Fiche : scripts/runes/specs/Rune_BalayageDragonTempete.json
 */
public final class BalayageDragonTempete implements RuneSpell {

    private static final double RADIUS = 5, ORBIT = 2.6;
    private static final float DAMAGE = 180f, SLOW_SEC = 3f, SCALE = 1.3f;
    private static final long SPIN_AT = 100, SPIN_MS = 450, RISE_MS = 350;

    @Override public String id() { return "BalayageDragonTempete"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d fwd = SpellFx.forward(caster, store);
        SpellFx.sound(Arts.SFX_ZAP, pos, cb);
        return new Active(Math.atan2(-fwd.z, -fwd.x));                         // depart : dans le dos
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final double a0;
        final Set<Ref<EntityStore>> hit = new HashSet<>();
        Figure dragon;
        long lastFx;

        Active(double a0) { this.a0 = a0; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            long el = now - startAt;
            if (pos == null) return true;
            Vector3d center = new Vector3d(pos).add(0, 1.2, 0);
            double k = Math.max(0, Math.min(1, (el - SPIN_AT) / (double) SPIN_MS));
            double a = a0 + 2 * Math.PI * k;                                    // sens direct (gauche -> droite vu d'en haut)
            if (el >= SPIN_AT + SPIN_MS) {                                      // envol en spirale
                double r = Math.min(1, (el - SPIN_AT - SPIN_MS) / (double) RISE_MS);
                double ar = a + 2.5 * r;
                dragon.anim(Figure.A_VOL, store);                                // monte en battant des ailes
                Vector3d at = new Vector3d(center).add(Math.cos(ar) * ORBIT * (1 - 0.5 * r), 4 * r, Math.sin(ar) * ORBIT * (1 - 0.5 * r));
                dragon.place(at, new Vector3d(-Math.sin(ar), 1.4, Math.cos(ar)), 0.8, store);
                if (r >= 1) {
                    SpellFx.fx("Taranis_Sky_Flash", at, 0.7f, store, cb);
                    SpellFx.fx(Arts.FX_ZAP, at, 1.2f, store, cb);
                    Arts.thunder(at, store);
                    dragon.remove(cb);
                    return true;
                }
                return false;
            }
            Vector3d at = new Vector3d(center).add(Math.cos(a) * ORBIT, 0.25 * Math.sin(3 * a), Math.sin(a) * ORBIT);
            Vector3d tangent = new Vector3d(-Math.sin(a), 0, Math.cos(a));
            if (dragon == null) {
                dragon = Figure.spawn(Figure.DRAGON_TEMPETE, SCALE, at, tangent, store, cb);
                SpellFx.fx(Arts.FX_ZAP, at, 1.0f, store, cb);
                SpellFx.sound("SFX_Dragon_Void_Finale_Roar", at, cb);
                return false;
            }
            dragon.anim(Figure.A_PLANE, store);                                  // le balayage : corps tendu, ailes ouvertes
            dragon.place(at, tangent, 0.3, store);
            if (now - lastFx >= 70) { lastFx = now; SpellFx.fx(Arts.FX_ZAP, at, 0.35f, store, cb); }
            if (el < SPIN_AT) return false;
            for (Ref<EntityStore> e : Kit.sphere(caster, center, RADIUS, store)) {   // frappe quand le dragon passe devant
                if (hit.contains(e)) continue;
                Vector3d p = SpellFx.position(e, store);
                if (p == null) continue;
                double b = Math.atan2(p.z - pos.z, p.x - pos.x);
                double passed = (b - a0) % (2 * Math.PI);
                if (passed < 0) passed += 2 * Math.PI;
                if (passed > 2 * Math.PI * k) continue;
                hit.add(e);
                SpellFx.arc(Arts.FX_ZAP, at, Kit.chest(p), 0.3f, store, cb);
                Kit.hit(caster, e, "Lightning", DAMAGE, Kit.away(pos, p, 9, 4), Arts.FX_ZAP, Arts.SFX_ZAP, store, cb);
                Arts.status(caster, e, StatutType.RALENTI, SLOW_SEC, 1, null, store, cb);
            }
            return false;
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (dragon != null) dragon.remove(cb); }

        @Override public void abort() { if (dragon != null) dragon.abort(); }
    }
}
