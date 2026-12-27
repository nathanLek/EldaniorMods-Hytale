package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune des Orbes des Sources (Espace, Epic ; maison Zippel) : 5 orbes en orbite autour du lanceur pendant 12 s. Toutes
 * les 0,8 s, un orbe fond sur l'ennemi le plus proche a 12 blocs (110 degats) et rend 3 % de mana au lanceur.
 * Fiche de conception : scripts/runes/specs/Rune_OrbesSources.json
 */
public final class OrbesSources implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final long DURATION_MS = 12_000, SHOT_EVERY_MS = 800, DRAW_EVERY_MS = 150;
    private static final int ORBS = 5;
    private static final double SEEK = 12, ORBIT_R = 1.4, ORBIT_SPEED = 2.6;
    private static final float DAMAGE = 110f, MANA = 0.03f;
    private static final String CAUSE = "Elemental";

    // ===== Assets =====
    private static final String FX_ORB = "Astral_Esprit", FX_PATH = "Telekinesie_Aura", FX_HIT = "Nyx_Chain_Burst";
    private static final String SFX_CAST = "SFX_Portal_Neutral_Open", SFX_HIT = "SFX_Arcane_Workbench_Craft";

    @Override public String id() { return "OrbesSources"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound(SFX_CAST, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int left = ORBS;
        long lastDraw;
        Active() { super(DURATION_MS, SHOT_EVERY_MS); }

        private Vector3d orb(Vector3d pos, int i, long now) {
            double a = elapsed(now) / 1000.0 * ORBIT_SPEED + i * Math.PI * 2 / ORBS;
            return new Vector3d(pos).add(Math.cos(a) * ORBIT_R, 1.7 + 0.15 * Math.sin(a * 2), Math.sin(a) * ORBIT_R);
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (now - lastDraw < DRAW_EVERY_MS) return false;
            lastDraw = now;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos != null) for (int i = 0; i < left; i++) SpellFx.fx(FX_ORB, orb(pos, i, now), 0.45f, store, cb);
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (elapsed(now) < SHOT_EVERY_MS) return false;               // premier tir apres une orbite
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            Ref<EntityStore> e = Kit.nearest(caster, Kit.chest(pos), SEEK, null, store);
            Vector3d c = Kit.chestOf(e, store);
            if (c == null) return false;
            left--;
            Kit.trail(FX_PATH, orb(pos, left, now), c, 0.8, 0.4f, store, cb);
            Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, store, cb);
            Kit.manaPct(caster, MANA, store);
            return left <= 0;
        }
    }
}
