package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Pas des Mille Reflets (Air, Rare ; clan Hanazakura, niv. 120) : pas chasse de 6 blocs sur le cote (geste RueeGauche) ;
 * deux reflets (doubles du lanceur, 1 PV, role Eldanior_Doppel) restent sur le trajet 4 s et attirent les monstres a 12 blocs ;
 * le prochain coup du lanceur dans les 3 s inflige 40 % de degats en plus.
 * La direction de marche n'est pas lue : le pas part toujours a gauche du regard (comme le geste).
 * Mise en scene enrichie le 2026-12-20 : le pas laisse une file d'images remanentes (une par bloc) et un souffle de vent au
 * depart et a l'arrivee ; quand un reflet est frappe ou expire, il se dissout en images remanentes ; le coup renforce
 * s'accompagne d'un eclat d'images qui convergent sur la cible.
 * Fiche : scripts/runes/specs/Rune_PasMilleReflets.json
 */
public final class PasMilleReflets implements RuneSpell {

    private static final double STEP = 6, LURE = 12;
    private static final float BONUS = 0.40f;
    private static final long DECOY_MS = 4_000, BONUS_MS = 3_000, LURE_MS = 1_000;
    private static final String ROLE = "Eldanior_Doppel";

    @Override public String id() { return "PasMilleReflets"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        var world = SpellFx.world(store);
        if (pos == null || world == null) return null;
        Vector3d fwd = SpellFx.forward(caster, store), left = new Vector3d(fwd.z, 0, -fwd.x);
        Vector3d end = Kit.freeAlong(world, pos, left, STEP);
        long now = System.currentTimeMillis();
        var look = CloneFx.Look.of(caster, store);
        var weapon = CloneFx.heldItem(caster, store);
        java.util.List<CloneFx.Npc> decoys = new java.util.ArrayList<>();
        for (double f : new double[]{0.0, 0.5}) {
            Vector3d at = new Vector3d(pos).lerp(end, f);
            decoys.add(CloneFx.spawn(world, ROLE, caster, at, SpellFx.facing(fwd, false), look, weapon, 1f, null, false, now));
            SpellFx.fx("Chronos_Afterimage", Kit.chest(at), 0.8f, store, cb);
        }
        Kit.dash(caster, left, STEP * 3.2, 0.5, store, cb);
        for (double d = 1; d <= STEP; d += 1)                                    // file d'images remanentes sur le trajet
            SpellFx.fx("Chronos_Afterimage", Kit.chest(new Vector3d(pos).lerp(end, d / STEP)), 0.6f, store, cb);
        SpellFx.fx("Fujin_Gust", pos, 0.5f, store, cb);
        SpellFx.fx("Fujin_Gust", end, 0.5f, store, cb);
        SpellFx.sound("SFX_Ability_Wind_Strike_Slash", pos, cb);
        return new Active(decoys);
    }

    private static final class Active extends Kit.Window {
        final java.util.List<CloneFx.Npc> decoys;
        boolean used;
        long lastLure;

        Active(java.util.List<CloneFx.Npc> decoys) { super(DECOY_MS, 0); this.decoys = decoys; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (now - lastLure >= LURE_MS) {
                lastLure = now;
                for (CloneFx.Npc d : decoys) {
                    if (!d.alive()) continue;
                    Vector3d p = SpellFx.position(d.ref, store);
                    if (p == null) continue;
                    for (Ref<EntityStore> e : Kit.sphere(caster, p, LURE, store)) Kit.taunt(e, d.ref, 1.5, store);
                }
            }
            return super.frame(caster, now, store, cb);
        }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (used || now - startAt > BONUS_MS || RuneSpellRuntime.isSummon(target)) return false;
            used = true;
            Kit.echo(caster, target, "Physical", amount * BONUS, cb);
            Vector3d c = Kit.chestOf(target, store);
            if (c != null) {
                SpellFx.fx("Impact_Critical", c, 0.8f, store, cb);
                SpellFx.fx("Chronos_Afterimage", c, 0.9f, store, cb);
            }
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (CloneFx.Npc d : decoys) {                                     // les reflets se dissolvent
                Vector3d p = d.alive() ? SpellFx.position(d.ref, store) : null;
                if (p != null) SpellFx.fx("Chronos_Afterimage", Kit.chest(p), 0.8f, store, cb);
            }
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (CloneFx.Npc d : decoys) if (d.alive()) SpellFx.remove(d.ref, cb); }

        @Override
        public void abort() { for (CloneFx.Npc d : decoys) if (d.alive()) RuneSpellRuntime.removeLater(d.ref); }
    }
}
