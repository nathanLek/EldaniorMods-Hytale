package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Filet du Chasseur (Combat, Rare ; Chasseur de Primes) : filet lance (18 blocs) : le premier ennemi pris subit
 * 60, est immobilise 1,5 s et expose (+15 % de degats subis 4 s).
 * Fiche de conception : scripts/runes/specs/Rune_FiletDuChasseur.json
 */
public final class FiletDuChasseur implements RuneSpell {

    private static final double RANGE = 18, SPEED = 24, HIT_RADIUS = 1.1;
    private static final float DAMAGE = 60f, EXPOSE = 1.15f;
    private static final long ROOT_MS = 1_500, EXPOSE_MS = 4_000;
    private static final String CAUSE = "Physical";

    private static final String FX_TRAIL = "Block_Break_Leaves", FX_HIT = "Gaia_Dust_Burst";
    private static final String SFX_THROW = "SFX_Goblin_Feastmaster_Whoosh_Quick", SFX_HIT = "SFX_Bramble_MoveIn";

    @Override public String id() { return "FiletDuChasseur"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound(SFX_THROW, pos, cb);
        Kit.Volley v = new Kit.Volley(4_000);
        Kit.Bolt b = new Kit.Bolt(null, new Vector3d(pos).add(0, 1.5, 0), SpellFx.lookDirection(caster, store), SPEED, RANGE, HIT_RADIUS, FX_TRAIL);
        b.onHit = (e, _, s, c) -> {
            Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, s, c);
            Kit.root(e, ROOT_MS, s, c);
            RuneSpellRuntime.expose(e, EXPOSE, System.currentTimeMillis() + EXPOSE_MS);
            return true;
        };
        return v.add(b, 0);
    }
}
