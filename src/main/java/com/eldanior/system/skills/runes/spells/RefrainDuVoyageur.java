package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Refrain du Voyageur (Lumiere, Commune ; Menestrel) : vous et vos allies a 10 blocs : +8 % de mana, +5 % de PV et hate 3 s.
 * Fiche de conception : scripts/runes/specs/Rune_RefrainDuVoyageur.json
 */
public final class RefrainDuVoyageur implements RuneSpell {

    private static final double RADIUS = 10;
    private static final float MANA = 0.08f, HEAL = 0.05f, HASTE_SEC = 3f;
    private static final String FX_SONG = "Apollo_Heal_Pulse", FX_ALLY = "Chronos_Gold";
    private static final String SFX_SONG = "SFX_Deployable_Totem_Heal_Spawn";

    @Override public String id() { return "RefrainDuVoyageur"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_SONG, pos, 0.8f, store, cb);
        SpellFx.sound(SFX_SONG, pos, cb);
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
            Kit.manaPct(al, MANA, store);
            Kit.healPct(al, HEAL, store);
            Kit.buff(al, Kit.HASTE, HASTE_SEC, store);
            Vector3d c = Kit.chestOf(al, store);
            if (c != null) SpellFx.fx(FX_ALLY, c, 0.4f, store, cb);
        }
        return null;
    }
}
