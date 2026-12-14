package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.List;

/**
 * Rune de Frappe Vortex (Combat, Uncommon) : signature native de l'epee (Vortexstrike). L'incantation JSON rejoue les
 * animations, effets, sons et poussees de la signature vanilla ; ce sort donne le coup du tournoiement (45 a 3 blocs autour,
 * recul), puis {@link FrappeVortexEstoc} celui de l'estoc en ruee (120 au premier ennemi devant, projete au loin).
 * Fiche de conception : scripts/runes/specs/Rune_FrappeVortex.json
 */
public final class FrappeVortex implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double RADIUS = 3.0;
    private static final float DAMAGE = 45f;
    private static final double PUSH = 6.0, PUSH_UP = 3.0;

    // ===== Assets =====
    private static final String FX_HIT = "Impact_Sword_Signature_Spin";

    @Override public String id() { return "FrappeVortex"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        for (Ref<EntityStore> e : SignatureStrikes.around(caster, pos, RADIUS, store)) {
            Vector3d p = SpellFx.position(e, store);
            if (p == null) continue;
            SpellFx.damage(caster, e, "Physical", DAMAGE, SignatureStrikes.outward(pos, p, PUSH, PUSH_UP), "Impact_Light", cb);
            SpellFx.fx(FX_HIT, new Vector3d(p).add(0, 1, 0), 1.0f, store, cb);
        }
        return null;
    }

    /** Seconde phase de la Frappe Vortex : l'estoc en fin de ruee frappe le premier ennemi devant le lanceur. */
    static final class FrappeVortexEstoc implements RuneSpell {

        // ===== Reglages (equilibrage) =====
        private static final double REACH = 3.0, HALF_WIDTH = 1.0;
        private static final float DAMAGE = 120f;
        private static final double PUSH = 16.0, PUSH_UP = 4.0;

        // ===== Assets =====
        private static final String FX_STAB = "Impact_Sword_Signature";

        @Override public String id() { return "FrappeVortexEstoc"; }

        @Override
        public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return null;
            Vector3d dir = SpellFx.forward(caster, store);
            List<Ref<EntityStore>> front = SignatureStrikes.inFront(caster, pos, dir, 0.1, REACH, HALF_WIDTH, store);
            if (front.isEmpty()) return null;
            Ref<EntityStore> e = front.get(0);
            Vector3d p = SpellFx.position(e, store);
            SpellFx.damage(caster, e, "Physical", DAMAGE, new Vector3d(dir).mul(PUSH).add(0, PUSH_UP, 0), "Impact_Strong", cb);
            if (p != null) SpellFx.fx(FX_STAB, p.add(0, 1, 0), 1.2f, store, cb);
            return null;
        }
    }
}
