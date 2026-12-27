package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Rugissement du Dragon Revenant (technique de Ki epique, niv. 280), refaite le 2026-12-20.
 *
 * Deroule (geste Rugissement) :
 *  1. Inspiration (0 - 0,6 s) : le sol tremble autour du lanceur (poussiere en points epars, gravier qui saute).
 *  2. Le dragon revient (0,6 s) : un dragon d'or geant (3,2x) jaillit du sol sous le lanceur en dechirant la terre, se dresse
 *     au-dessus de lui et rugit en s'enroulant lentement autour de lui (1,4 s).
 *  3. L'onde part dans toutes les directions a 20 blocs/s jusqu'a 8 blocs : chaque ennemi est frappe quand elle l'atteint :
 *     220 degats, projete a 5 blocs, Peur 1,5 s ; la terre eclate sous lui.
 *  4. Le dragon replonge dans un eclat d'or.
 * Fiche : scripts/runes/specs/Rune_RugissementDragonRevenant.json
 */
public final class RugissementDragonRevenant implements RuneSpell {

    private static final double RANGE = 8, WAVE_SPEED = 20;
    private static final float DAMAGE = 220f, FEAR_SEC = 1.5f, SCALE = 3.2f;
    private static final long ROAR_AT = 600, RISE_MS = 300, DRAGON_MS = 1_700;

    @Override public String id() { return "RugissementDragonRevenant"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound("SFX_Golem_Earth_Slam_Impact", pos, cb);
        return new Active();
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Set<Ref<EntityStore>> struck = new HashSet<>();
        Vector3d origin, fwd;
        Figure dragon;
        List<Ref<EntityStore>> around;
        long lastFx;

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            long t = now - startAt;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            if (t < ROAR_AT) {
                if (now - lastFx >= 100) {
                    lastFx = now;
                    double a = Math.random() * Math.PI * 2, r = 1 + Math.random() * 3;
                    SpellFx.fx("Block_Break_Dust", new Vector3d(pos).add(Math.cos(a) * r, 0.1, Math.sin(a) * r), 0.6f, store, cb);
                }
                return false;
            }
            long since = t - ROAR_AT;
            if (dragon == null && origin == null) erupt(caster, pos, store, cb);
            if (dragon != null) {
                double rise = Math.min(1, since / (double) RISE_MS), e = rise * rise * (3 - 2 * rise);
                // jaillit de terre en battant des ailes, se dresse et rugit (le corps tressaille), puis plane en s'enroulant
                dragon.anim(rise < 1 ? Figure.A_VOL : since < RISE_MS + 550 ? Figure.A_SECOUSSE : Figure.A_SURPLACE, store);
                double turn = since / 1000.0 * 1.6;                                     // s'enroule lentement autour du lanceur
                Vector3d look = new Vector3d(fwd).rotateY(turn);
                Vector3d at = new Vector3d(origin).add(new Vector3d(look).mul(-1.6)).add(0, -4 + 6 * e, 0);
                dragon.place(at, new Vector3d(look).add(0, 0.6 * (1 - e), 0), 0.8, store);
                if (now - lastFx >= 90) { lastFx = now; SpellFx.fx("Arts_Ki_Or", new Vector3d(at).add(0, 1.5, 0), 1.2f, store, cb); }
                if (since >= DRAGON_MS) {
                    SpellFx.fx("Chronos_Gold", new Vector3d(at).add(0, 1.5, 0), 1.8f, store, cb);
                    SpellFx.fx("Block_Land_Hard_Dust", origin, 1.4f, store, cb);
                    dragon.remove(cb);
                    dragon = null;
                }
            }
            double front = Math.min(RANGE, since / 1000.0 * WAVE_SPEED);
            for (Ref<EntityStore> e : around) {
                if (struck.contains(e)) continue;
                Vector3d p = SpellFx.position(e, store);
                if (p == null || SpellFx.horizontalDistance(origin, p) > front) continue;
                struck.add(e);
                SpellFx.fx("Block_Break_Dust", p, 1.0f, store, cb);
                SpellFx.fx("Block_Land_Hard_Dust", p, 0.9f, store, cb);
                Kit.hit(caster, e, "Physical", DAMAGE, Kit.away(origin, p, 10, 6), Arts.FX_HIT, null, store, cb);
                Arts.status(caster, e, StatutType.PEUR, FEAR_SEC, 1, null, store, cb);
            }
            return dragon == null && front >= RANGE;
        }

        void erupt(Ref<EntityStore> caster, Vector3d pos, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            origin = new Vector3d(pos);
            Vector3d f = SpellFx.forward(caster, store);
            fwd = new Vector3d(f.x, 0, f.z).normalize();
            dragon = Figure.spawn(Figure.DRAGON_OR, SCALE, new Vector3d(pos).add(0, -4, 0), new Vector3d(fwd).add(0, 0.6, 0), store, cb);
            for (int i = 0; i < 6; i++) {                                             // la terre se dechire la ou il sort
                double a = i * Math.PI / 3 + Math.random() * 0.5;
                SpellFx.fx("Block_Break_Dust", new Vector3d(pos).add(Math.cos(a) * 1.4, 0.2, Math.sin(a) * 1.4), 1.0f, store, cb);
            }
            SpellFx.fx("Block_Land_Hard_Dust", pos, 1.5f, store, cb);
            SpellFx.sound(Arts.SFX_ROAR, pos, cb);
            SpellFx.sound("SFX_Eldanior_Ryu_Roar", pos, cb);
            SpellFx.shake(pos, RANGE + 6, "Impact_Strong", store);
            MartialTerrain.fissure(SpellFx.world(store), pos, fwd, 2.5, store, cb);
            MartialTerrain.fissure(SpellFx.world(store), pos, new Vector3d(fwd).negate(), 2.5, store, cb);
            around = Kit.sphere(caster, Kit.chest(pos), RANGE, store);
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (dragon != null) dragon.remove(cb); }

        @Override public void abort() { if (dragon != null) dragon.abort(); }
    }
}
