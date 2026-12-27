package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Defi de l'Arene (Combat, Rare ; Gladiateur) : les monstres a 8 blocs s'en prennent au lanceur 4 s ; -10 % de
 * degats subis par ennemi defie (40 % au plus), 4 s.
 * Fiche de conception : scripts/runes/specs/Rune_DefiDeLArene.json
 */
public final class DefiDeLArene implements RuneSpell {

    private static final double RADIUS = 8;
    private static final double TAUNT_SEC = 4;
    private static final int PER_ENEMY = 10, MAX_GUARD = 40;

    private static final String FX_SHOUT = "Chaos_Shockwave", FX_MARK = "Impact_Critical";
    private static final String SFX_SHOUT = "SFX_Bear_Voidtaken_Roar";

    @Override public String id() { return "DefiDeLArene"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        int n = 0;
        for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
            Kit.taunt(e, caster, TAUNT_SEC, store);
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) SpellFx.fx(FX_MARK, c.add(0, 1.2, 0), 0.6f, store, cb);
            n++;
        }
        SpellFx.fx(FX_SHOUT, pos, 0.8f, store, cb);
        SpellFx.sound(SFX_SHOUT, pos, cb);
        if (n > 0) Kit.buff(caster, Kit.guard(Math.min(MAX_GUARD, n * PER_ENEMY)), (float) TAUNT_SEC, cb);
        return null;
    }
}
