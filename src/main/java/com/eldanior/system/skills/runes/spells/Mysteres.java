package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune des Mysteres Sacres (Lumiere, Epique ; Hierophante) : onde a 15 blocs : allies +15 % de PV ; ennemis 250 et
 * aveugles 3 s.
 * Fiche de conception : scripts/runes/specs/Rune_Mysteres.json
 */
public final class Mysteres implements RuneSpell {

    private static final double RADIUS = 15;
    private static final float HEAL = 0.15f, DAMAGE = 250f, BLIND_SEC = 3f;
    private static final String CAUSE = "Elemental";
    private static final String FX_WAVE = "Bifrost_Divine", FX_RING = "Apollo_Heal_Pulse";
    private static final String SFX_WAVE = "SFX_Divine_Respawn";

    @Override public String id() { return "Mysteres"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_WAVE, Kit.chest(pos), 1.5f, store, cb);
        Kit.ring(FX_RING, pos, RADIUS * 0.6, 14, 0.6f, store, cb);
        SpellFx.sound(SFX_WAVE, pos, cb);
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) Kit.healPct(al, HEAL, store);
        for (Ref<EntityStore> e : Kit.sphere(caster, pos, RADIUS, store)) {
            Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
            Statuts.apply(e, store, StatutType.AVEUGLE, BLIND_SEC, 1, caster);
        }
        return null;
    }
}
