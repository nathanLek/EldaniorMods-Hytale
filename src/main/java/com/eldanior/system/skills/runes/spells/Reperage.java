package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Reperage (Combat, Common ; Eclaireur) : les ennemis a 20 blocs sont reperes 6 s et subissent 10 % de degats en
 * plus de toutes les sources (vulnerabilite du moteur des runes).
 * Fiche de conception : scripts/runes/specs/Rune_Reperage.json
 */
public final class Reperage implements RuneSpell {

    private static final double RADIUS = 20;
    private static final float EXPOSE = 1.10f;
    private static final long DURATION_MS = 6_000;

    private static final String FX_MARK = "Chronos_Gold", FX_SCAN = "Eldanior_Pas_Celeste";
    private static final String SFX_SCAN = "SFX_Wolf_Alerted";

    @Override public String id() { return "Reperage"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        long until = System.currentTimeMillis() + DURATION_MS;
        for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
            RuneSpellRuntime.expose(e, EXPOSE, until);
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) SpellFx.fx(FX_MARK, c.add(0, 1.3, 0), 0.6f, store, cb);
        }
        SpellFx.fx(FX_SCAN, pos, 1.0f, store, cb);
        SpellFx.sound(SFX_SCAN, pos, cb);
        return null;
    }
}
