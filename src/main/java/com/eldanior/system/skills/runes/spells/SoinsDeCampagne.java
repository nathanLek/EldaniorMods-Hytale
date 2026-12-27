package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune des Soins de Campagne (Lumiere, Commune ; Frere Hospitalier) : +10 % de PV et +20 % de resistance 3 s.
 * Fiche de conception : scripts/runes/specs/Rune_SoinsDeCampagne.json
 */
public final class SoinsDeCampagne implements RuneSpell {

    private static final float HEAL = 0.10f, GUARD_SEC = 3f;
    private static final String FX_HEAL = "Apollo_Heal_Pulse";
    private static final String SFX_HEAL = "SFX_Health_Potion_High_Drink";

    @Override public String id() { return "SoinsDeCampagne"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.healPct(caster, HEAL, store);
        Kit.buff(caster, Kit.guard(20), GUARD_SEC, store);
        SpellFx.fx(FX_HEAL, pos, 0.7f, store, cb);
        SpellFx.sound(SFX_HEAL, pos, cb);
        return null;
    }
}
