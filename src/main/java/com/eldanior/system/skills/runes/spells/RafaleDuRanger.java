package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Rafale du Ranger (Combat, Rare ; Ranger d'Elite) : cinq fleches en 1 s (une toutes les 0,2 s) vers l'ennemi
 * vise (25 blocs), legerement guidees : 40 chacune. Sans cible : droit devant.
 * Fiche de conception : scripts/runes/specs/Rune_RafaleDuRanger.json
 */
public final class RafaleDuRanger implements RuneSpell {

    private static final double RANGE = 25, SPEED = 42, HIT_RADIUS = 0.9;
    private static final int ARROWS = 5;
    private static final long GAP_MS = 200;
    private static final float DAMAGE = 40f;
    private static final String CAUSE = "Physical";

    private static final String CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_HIT = "Impact_Critical";
    private static final String SFX_SHOT = "SFX_Bow_T2_Shoot";

    @Override public String id() { return "RafaleDuRanger"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d from = new Vector3d(pos).add(0, 1.5, 0), tc = Kit.chestOf(t, store);
        Vector3d dir = tc != null ? new Vector3d(tc).sub(from) : SpellFx.lookDirection(caster, store);
        Kit.Volley v = new Kit.Volley(GAP_MS * ARROWS + 2_000);
        for (int k = 0; k < ARROWS; k++) {
            Kit.Bolt b = new Kit.Bolt(CARRIER, from, dir, SPEED, RANGE + 3, HIT_RADIUS, null);
            b.homing = t;
            b.onHit = (e, _, s, c) -> { Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, SFX_SHOT, s, c); return true; };
            v.add(b, k * GAP_MS);
        }
        return v;
    }
}
