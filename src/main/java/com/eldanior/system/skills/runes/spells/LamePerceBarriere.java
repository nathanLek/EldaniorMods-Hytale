package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Lame Perce-Barriere (technique d'epee rare, niv. 150 ; epee requise), refaite le 2026-12-20 : on VOIT la pointe de Ki.
 *
 * Deroule (geste d'estoc en ruee) :
 *  1. Ruee (6 blocs, 16 blocs/s) : une lance de Ki blanc (1x, ailerons a la garde) prolonge la pointe de l'epee, 1,5 bloc
 *     devant le lanceur ; images remanentes derriere lui.
 *  2. Percee : au premier ennemi touche, la lance creve ses protections (eclat de verre, eclats d'or) : 200 degats, il perd
 *     toutes ses protections (Ward des sorts) et sa Peau de Pierre ; la lance le traverse et file 4 blocs dans son dos avant
 *     de se dissoudre.
 * Sans ennemi : la lance se dissout au bout de la ruee. Fiche : scripts/runes/specs/Rune_LamePerceBarriere.json
 */
public final class LamePerceBarriere implements RuneSpell {

    private static final double RANGE = 6, SPEED = 16, HIT_R = 1.5, LEAD = 1.5, EXIT = 4, EXIT_SPEED = 30;
    private static final float DAMAGE = 200f, MANA = 120f, SCALE = 1.0f;

    @Override public String id() { return "LamePerceBarriere"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        if (!Arts.hasBlade(caster, store)) { Arts.noBlade(caster, MANA, store); return null; }
        return new Rush(pos, SpellFx.forward(caster, store)).launch(caster, store, cb);
    }

    private static final class Rush extends Kit.Charge {
        Figure lance;
        boolean rushing = true;
        double exitRan;

        Rush(Vector3d origin, Vector3d dir) { super(origin, dir, RANGE, SPEED, HIT_R, true); }

        Vector3d tip(Vector3d pos) { return Kit.chest(pos).add(new Vector3d(dir).mul(LEAD)); }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            if (lance == null) lance = Figure.spawn(Figure.LANCE_BLANCHE, SCALE, tip(pos), dir, store, cb);
            if (rushing) {
                rushing = !super.tick(caster, now, store, cb);
                if (rushing) { lance.place(tip(pos), dir, 0, store); return false; }
                if (hit.isEmpty()) { dissolve(store, cb); return true; }  // ruee finie sans ennemi
                return false;
            }
            double step = EXIT_SPEED * 0.05;                                   // elle traverse et file dans le dos
            lance.place(new Vector3d(lance.pos).add(new Vector3d(dir).mul(step)), dir, 0, store);
            exitRan += step;
            if (exitRan >= EXIT || Kit.solid(SpellFx.world(store), lance.pos)) { dissolve(store, cb); return true; }
            return false;
        }

        void dissolve(Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx("Impact_Sword_Basic_New", lance.pos, 0.6f, store, cb);
            lance.remove(cb);
        }

        @Override
        void onHit(Ref<EntityStore> caster, Ref<EntityStore> e, Vector3d at, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Arts.stripShields(e, cb);
            Kit.hit(caster, e, "Physical", DAMAGE, null, "Impact_Sword_Charged", "SFX_Longsword_Special_Impact", store, cb);
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) {
                SpellFx.fx("Gilgamesh_Sword_Burst", c, 0.7f, store, cb);
                SpellFx.fx("Impact_Critical", new Vector3d(c).add(new Vector3d(dir).mul(0.7)), 0.7f, store, cb);
                SpellFx.sound("SFX_Crystal_Break", c, cb);                    // la barriere crevee
            }
        }

        @Override String trailFx() { return "Chronos_Afterimage"; }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (lance != null) lance.remove(cb); }

        @Override public void abort() { if (lance != null) lance.abort(); }
    }
}
