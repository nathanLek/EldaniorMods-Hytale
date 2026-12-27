package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Édit de la Couronne (Lumière, Epic ; maison Eldanior) : decret royal a 10 blocs. Les ennemis subissent
 * 250 degats sacres et sont ralentis 3 s ; le lanceur et ses allies gagnent +20 % de degats et -20 % de degats subis 8 s.
 * Fiche de conception : scripts/runes/specs/Rune_EditCouronne.json
 */
public final class EditCouronne implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double RADIUS = 10;
    private static final float DAMAGE = 250f, SLOW_SEC = 3f, BUFF_SEC = 8f;
    private static final int FORCE = 20, GUARD = 20;
    private static final String CAUSE = "Elemental";

    // ===== Assets =====
    private static final String FX_DECREE = "Gilgamesh_King_Aura", FX_RING = "Chronos_Gold", FX_HIT = "Bifrost_Divine";
    private static final String FX_ALLY = "Apollo_Heal_Pulse";
    private static final String SFX_DECREE = "SFX_Divine_Respawn";

    @Override public String id() { return "EditCouronne"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_DECREE, Kit.chest(pos), 1.6f, store, cb);
        Kit.ring(FX_RING, pos, RADIUS, 18, 0.8f, store, cb);
        SpellFx.sound(SFX_DECREE, pos, cb);
        for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
            Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, null, store, cb);
            Kit.slow(e, SLOW_SEC, cb);
        }
        for (Ref<EntityStore> a : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
            Kit.buff(a, Kit.force(FORCE), BUFF_SEC, cb);
            Kit.buff(a, Kit.guard(GUARD), BUFF_SEC, cb);
            Vector3d c = Kit.chestOf(a, store);
            if (c != null) SpellFx.fx(FX_ALLY, c, 0.8f, store, cb);
        }
        return null;
    }
}
