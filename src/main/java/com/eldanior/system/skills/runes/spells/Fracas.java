package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de Fracas (Combat, Uncommon) : signature native de la masse (Groundslam). L'incantation JSON rejoue le bond vanilla
 * (ApplyForce qui attend le sol), les animations, trainees, sons et l'explosion ; {@link FracasEnvol} protege de la chute au
 * depart, puis ce sort frappe a l'atterrissage : 100 aux ennemis a 4 blocs du point d'impact, projetes en l'air.
 * Fiche de conception : scripts/runes/specs/Rune_Fracas.json
 */
public final class Fracas implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double RADIUS = 4.0, AHEAD = 1.0;
    private static final float DAMAGE = 100f;
    private static final double PUSH = 4.0, PUSH_UP = 8.0;

    // ===== Assets =====
    private static final String FX_HIT = "Impact_Mace_Signature";

    @Override public String id() { return "Fracas"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d center = new Vector3d(pos).add(SpellFx.forward(caster, store).mul(AHEAD));
        for (Ref<EntityStore> e : SignatureStrikes.around(caster, center, RADIUS, store)) {
            Vector3d p = SpellFx.position(e, store);
            if (p == null) continue;
            SpellFx.damage(caster, e, "Physical", DAMAGE, SignatureStrikes.outward(center, p, PUSH, PUSH_UP), "Impact_Strong", cb);
            SpellFx.fx(FX_HIT, p.add(0, 0.5, 0), 1.0f, store, cb);
        }
        SpellFx.shake(center, RADIUS + 6, "Impact_Strong", store);
        return null;
    }

    /** Depart du Fracas : le bond ne fait jamais de degats de chute (meme lance du haut d'une falaise). */
    static final class FracasEnvol implements RuneSpell {
        private static final long FALL_GUARD_MS = 4_000;

        @Override public String id() { return "FracasEnvol"; }

        @Override
        public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.protectFromFall(caster, FALL_GUARD_MS, store);
            return null;
        }
    }
}
