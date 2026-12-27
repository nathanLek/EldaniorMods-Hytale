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
 * Frappe Brise-Ciel (technique d'epee rare, niv. 200 ; epee requise), refaite le 2026-12-20 : on VOIT la lame de Ki.
 *
 * Deroule (geste de taille abattue) :
 *  1. Lame levee (0 - 0,4 s) : le Ki d'or monte le long de la lame (lueurs d'or au-dessus de la tete).
 *  2. Taille (0,4 s) : la lame s'abat ; un croissant d'or vertical geant (2,2x, plus haut que le lanceur) s'en detache et
 *     file au ras du sol a 22 blocs/s sur 10 blocs, en fendant le sol derriere lui (fissure restauree) et en soulevant la
 *     poussiere. Chaque ennemi qu'il traverse : 240 degats, Armure Brisee x1 8 s.
 *  3. Au bout de sa course (ou contre un mur), le croissant se brise en eclats d'or.
 * Fiche : scripts/runes/specs/Rune_FrappeBriseCiel.json
 */
public final class FrappeBriseCiel implements RuneSpell {

    private static final double LENGTH = 10, SPEED = 22, HIT_W = 1.4;
    private static final float DAMAGE = 240f, BREAK_SEC = 8f, MANA = 120f, SCALE = 2.2f;
    // 3e vague (2026-12-20) : le sort part a l'image d'impact du geste LameAbattue (incantation en etapes), plus d'attente ici
    private static final long RAISE_MS = 0, MAX_MS = 2_000;

    @Override public String id() { return "FrappeBriseCiel"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        if (!Arts.hasBlade(caster, store)) { Arts.noBlade(caster, MANA, store); return null; }
        SpellFx.sound("SFX_Ability_Charged_Shot_Charge", pos, cb);
        return new Active();
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Set<Ref<EntityStore>> hit = new HashSet<>();
        Figure wave;
        Vector3d dir;
        double ran;
        long lastFx;

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            long el = now - startAt;
            if (pos == null || el > MAX_MS) return true;
            if (wave == null) {
                if (el < RAISE_MS) {                                            // le Ki d'or monte le long de la lame levee
                    if (now - lastFx >= 90) { lastFx = now; SpellFx.fx("Arts_Ki_Or", new Vector3d(pos).add(0, 2.2 + el / 800.0, 0), 0.4f, store, cb); }
                    return false;
                }
                Vector3d fwd = SpellFx.forward(caster, store);
                dir = new Vector3d(fwd.x, 0, fwd.z).normalize();
                Vector3d at = new Vector3d(pos).add(new Vector3d(dir).mul(1.2)).add(0, 1.4, 0);
                wave = Figure.spawn(Figure.CROISSANT_OR_V, SCALE, at, dir, store, cb);
                MartialTerrain.fissure(SpellFx.world(store), pos, dir, LENGTH, store, cb);
                SpellFx.sound(Arts.SFX_HEAVY, pos, cb);
                SpellFx.sound("SFX_Longsword_Special_Swing", pos, cb);
                SpellFx.shake(pos, 10, "Impact_Strong", store);
                SpellFx.fx("Impact_Sword_Strong", new Vector3d(pos).add(new Vector3d(dir).mul(1.4)).add(0, 0.3, 0), 1.2f, store, cb);
                SpellFx.fx("Block_Land_Hard_Dust", new Vector3d(pos).add(new Vector3d(dir).mul(1.2)), 1.0f, store, cb);
                return false;
            }
            double step = SPEED * 0.05;
            wave.place(new Vector3d(wave.pos).add(new Vector3d(dir).mul(step)), dir, 0, store);
            ran += step;
            if (now - lastFx >= 70) {
                lastFx = now;
                SpellFx.fx("Block_Land_Hard_Dust", new Vector3d(wave.pos).add(0, -1.4, 0), 0.7f, store, cb);
                SpellFx.fx("Arts_Ki_Or", wave.pos, 0.5f, store, cb);
            }
            for (Ref<EntityStore> e : Kit.sphere(caster, new Vector3d(wave.pos).add(0, -0.6, 0), HIT_W + 0.4, store)) {
                if (!hit.add(e)) continue;
                Kit.hit(caster, e, "Physical", DAMAGE, null, "Impact_Sword_Charged", "SFX_Sword_T2_Impact", store, cb);
                Arts.status(caster, e, StatutType.ARMURE_BRISEE, BREAK_SEC, 1, null, store, cb);
            }
            if (ran >= LENGTH || Kit.solid(SpellFx.world(store), new Vector3d(wave.pos).add(new Vector3d(dir).mul(0.8)))) {
                SpellFx.fx("Gilgamesh_Sword_Burst", wave.pos, 0.8f, store, cb);
                SpellFx.fx(Arts.FX_GOLD, wave.pos, 0.8f, store, cb);
                wave.remove(cb);
                return true;
            }
            return false;
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (wave != null) wave.remove(cb); }

        @Override public void abort() { if (wave != null) wave.abort(); }
    }
}
