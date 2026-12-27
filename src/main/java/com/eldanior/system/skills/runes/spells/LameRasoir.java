package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de Lame Rasoir (Combat, Uncommon) : signature native des dagues (Razorstrike). L'incantation JSON rejoue les animations,
 * effets, sons et poussees vanilla ; trois coups devant le lanceur : taillade (ce sort, 30), balayage large
 * ({@link LameRasoirBalayage}, 30) et fente ({@link LameRasoirFente}, 70). Un coup porte dans le dos inflige x1,5.
 * Fiche de conception : scripts/runes/specs/Rune_LameRasoir.json
 */
public final class LameRasoir implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    static final double BACKSTAB = 1.5;
    private static final float DAMAGE = 30f;

    // ===== Assets =====
    private static final String FX_HIT = "Impact_Dagger_Slash", FX_BACKSTAB = "Impact_Critical";

    @Override public String id() { return "LameRasoir"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        strike(caster, 2.25, 0.75, DAMAGE, 2.0, 1.0, store, cb);
        return null;
    }

    /** Frappe tous les ennemis de la boite devant le lanceur (selecteur Stab vanilla), bonus dans le dos. */
    static void strike(Ref<EntityStore> caster, double reach, double halfWidth, float damage, double push, double pushUp,
                       Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return;
        Vector3d dir = SpellFx.forward(caster, store);
        for (Ref<EntityStore> e : SignatureStrikes.inFront(caster, pos, dir, 0.1, reach, halfWidth, store)) {
            Vector3d p = SpellFx.position(e, store);
            boolean back = SignatureStrikes.fromBehind(e, dir, store);
            SpellFx.damage(caster, e, "Physical", Degats.rapport(back ? (float) (damage * BACKSTAB) : damage, damage),
                    new Vector3d(dir).mul(push).add(0, pushUp, 0), "Impact_Light", cb);
            if (p != null) SpellFx.fx(back ? FX_BACKSTAB : FX_HIT, p.add(0, 1, 0), 1.0f, store, cb);
        }
    }

    /** Deuxieme coup de la Lame Rasoir : balayage large devant le lanceur. */
    static final class LameRasoirBalayage implements RuneSpell {
        private static final float DAMAGE = 30f;

        @Override public String id() { return "LameRasoirBalayage"; }

        @Override
        public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            LameRasoir.strike(caster, 2.25, 1.5, DAMAGE, 2.0, 1.0, store, cb);
            return null;
        }
    }

    /** Troisieme coup de la Lame Rasoir : fente au bout de la ruee, recul marque. */
    static final class LameRasoirFente implements RuneSpell {
        private static final float DAMAGE = 70f;

        @Override public String id() { return "LameRasoirFente"; }

        @Override
        public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            LameRasoir.strike(caster, 2.6, 0.75, DAMAGE, 10.0, 4.0, store, cb);
            return null;
        }
    }
}
