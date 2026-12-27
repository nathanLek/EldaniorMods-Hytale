package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Ballet des Lames (Air, Epique ; Danseur de Guerre) : 8 s : toutes les 0,5 s, tourbillon a 4 blocs (40) ; hate
 * et -30 % de degats subis.
 * Fiche de conception : scripts/runes/specs/Rune_BalletDesLames.json
 */
public final class BalletDesLames implements RuneSpell {

    private static final double RADIUS = 4;
    private static final long DURATION_MS = 8_000, EVERY_MS = 500;
    private static final float DAMAGE = 40f, KEEP = 0.70f, REFRESH_SEC = 1.0f;
    private static final String CAUSE = "Physical";
    private static final String FX_SPIN = "Impact_Sword_Signature_Spin", FX_WIND = "Fujin_Gust";
    private static final String SFX_SPIN = "SFX_Ability_Wind_Strike_Slash";

    @Override public String id() { return "BalletDesLames"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_WIND, pos, 0.8f, store, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int n;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) { return amount * KEEP; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            Kit.buff(caster, Kit.HASTE, REFRESH_SEC, store);
            SpellFx.fx(FX_SPIN, Kit.chest(pos), 1.0f, store, cb);
            if (n++ % 2 == 0) SpellFx.sound(SFX_SPIN, pos, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, pos, RADIUS, store)) Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
            return false;
        }
    }
}
