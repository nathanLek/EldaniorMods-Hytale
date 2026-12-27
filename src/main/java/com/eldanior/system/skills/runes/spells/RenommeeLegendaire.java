package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune de la Renommee Legendaire (Combat, Legendaire ; Barde Legendaire) : a 20 blocs, ennemis 300 et peur 4 s ; vous et
 * vos allies +30 % de degats, +20 % de resistance et hate 15 s.
 * Fiche de conception : scripts/runes/specs/Rune_RenommeeLegendaire.json
 */
public final class RenommeeLegendaire implements RuneSpell {

    private static final double RADIUS = 20;
    private static final float DAMAGE = 300f, FEAR_SEC = 4f, SEC = 15f;
    private static final String CAUSE = "Physical";
    private static final String FX_NAME = "Chaos_Shockwave", FX_GLORY = "Gilgamesh_King_Aura";
    private static final String SFX_NAME = "SFX_Gobliterator_Arena_Horn";

    @Override public String id() { return "RenommeeLegendaire"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_NAME, pos, 1.6f, store, cb);
        SpellFx.fx(FX_GLORY, pos, 1.0f, store, cb);
        SpellFx.sound2dNear(SFX_NAME, pos, RADIUS + 10, store);
        SpellFx.shake(pos, RADIUS, "Impact_Strong", store);
        for (Ref<EntityStore> e : Kit.sphere(caster, pos, RADIUS, store)) {
            Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
            Statuts.apply(e, store, StatutType.PEUR, FEAR_SEC, 1, caster);
        }
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
            Kit.buff(al, Kit.force(30), SEC, store);
            Kit.buff(al, Kit.guard(20), SEC, store);
            Kit.buff(al, Kit.HASTE, SEC, store);
        }
        return null;
    }
}
