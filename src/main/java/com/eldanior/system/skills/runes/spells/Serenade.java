package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Serenade (Combat, Rare ; Charmeur) : l'ennemi vise (15 blocs) est charme 5 s : il oublie le lanceur et s'en prend a son voisin le plus proche (10 blocs), qui le lui rend.
 * Fiche de conception : scripts/runes/specs/Rune_Serenade.json
 */
public final class Serenade implements RuneSpell {

    private static final double RANGE = 15, NEIGHBOUR = 10;
    private static final double CHARM_SEC = 5;
    private static final String FX_CHARM = "Chronos_Gold", FX_TRAIL = "Bifrost_Ribbon";
    private static final String SFX_CHARM = "SFX_Divine_Respawn";

    @Override public String id() { return "Serenade"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d c = Kit.chestOf(t, store);
        if (pos == null || c == null) return null;
        Kit.trail(FX_TRAIL, Kit.chest(pos), c, 2.0, 0.3f, store, cb);
        SpellFx.fx(FX_CHARM, new Vector3d(c).add(0, 1, 0), 0.8f, store, cb);
        SpellFx.sound(SFX_CHARM, c, cb);
        Kit.lose(t, caster, CHARM_SEC, store);
        Ref<EntityStore> other = Kit.nearest(caster, c, NEIGHBOUR, java.util.Set.of(t), store);
        if (other != null) {
            Kit.taunt(t, other, CHARM_SEC, store);
            Kit.taunt(other, t, CHARM_SEC, store);
        }
        return null;
    }
}
