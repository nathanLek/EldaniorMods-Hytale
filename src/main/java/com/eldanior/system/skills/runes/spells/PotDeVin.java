package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Pot-de-Vin (Combat, Commune ; Negociant) : bourse lancee a l'ennemi vise (20 blocs) : il vous oublie 4 s et
 * reste ralenti 2 s.
 * Fiche de conception : scripts/runes/specs/Rune_PotDeVin.json
 */
public final class PotDeVin implements RuneSpell {

    private static final double RANGE = 20;
    private static final double FORGET_SEC = 4;
    private static final float SLOW_SEC = 2f;

    private static final String FX_COINS = "Block_Break_Treasure", FX_GLINT = "Chronos_Gold";
    private static final String SFX_COINS = "SFX_Coins_Land";

    @Override public String id() { return "PotDeVin"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d c = Kit.chestOf(t, store);
        if (pos == null || c == null) return null;
        Kit.trail(FX_GLINT, Kit.chest(pos), c, 1.5, 0.35f, store, cb);
        SpellFx.fx(FX_COINS, c, 1.0f, store, cb);
        SpellFx.sound(SFX_COINS, c, cb);
        Kit.lose(t, caster, FORGET_SEC, store);
        Kit.slow(t, SLOW_SEC, store);
        return null;
    }
}
