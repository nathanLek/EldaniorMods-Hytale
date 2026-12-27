package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de Tourbillon d'Acier (Combat, Uncommon) : signature native de la hache de bataille (Whirlwind). L'incantation JSON
 * rejoue les dix tours vanilla (Repeat) avec leurs animations, trainees et sons ; chaque tour lance ce sort (7 aux ennemis a
 * 3 blocs, leger recul), puis {@link TourbillonAcierFin} donne le revers final (30 a 3,5 blocs, recul marque).
 * Fiche de conception : scripts/runes/specs/Rune_TourbillonAcier.json
 */
public final class TourbillonAcier implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double RADIUS = 3.0;
    private static final float DAMAGE = 7f;
    private static final double PUSH = 1.5, PUSH_UP = 0.5;

    // ===== Assets =====
    private static final String FX_HIT = "Impact_Sword_Basic";

    @Override public String id() { return "TourbillonAcier"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        for (Ref<EntityStore> e : SignatureStrikes.around(caster, pos, RADIUS, store)) {
            Vector3d p = SpellFx.position(e, store);
            if (p == null) continue;
            SpellFx.damage(caster, e, "Physical", Degats.effet(DAMAGE), SignatureStrikes.outward(pos, p, PUSH, PUSH_UP), null, cb);
            SpellFx.fx(FX_HIT, p.add(0, 1, 0), 0.8f, store, cb);
        }
        return null;
    }

    /** Revers final du Tourbillon d'Acier. */
    static final class TourbillonAcierFin implements RuneSpell {

        // ===== Reglages (equilibrage) =====
        private static final double RADIUS = 3.5;
        private static final float DAMAGE = 30f;
        private static final double PUSH = 6.0, PUSH_UP = 2.0;

        // ===== Assets =====
        private static final String FX_HIT = "Impact_Sword_Strong", SFX_END = "SFX_Battleaxe_T2_Signature_End";

        @Override public String id() { return "TourbillonAcierFin"; }

        @Override
        public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return null;
            SpellFx.sound(SFX_END, pos, cb);
            for (Ref<EntityStore> e : SignatureStrikes.around(caster, pos, RADIUS, store)) {
                Vector3d p = SpellFx.position(e, store);
                if (p == null) continue;
                SpellFx.damage(caster, e, "Physical", Degats.effet(DAMAGE), SignatureStrikes.outward(pos, p, PUSH, PUSH_UP), "Impact_Light", cb);
                SpellFx.fx(FX_HIT, p.add(0, 1, 0), 1.0f, store, cb);
            }
            return null;
        }
    }
}
