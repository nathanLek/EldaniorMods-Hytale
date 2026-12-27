package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Voile de Fer (Terre, Epic ; maison Ironveil) : 8 s de garde. Le lanceur subit 50 % de degats en moins, ses
 * allies a 6 blocs 30 % en moins (rafraichi chaque seconde) ; chaque seconde, les ennemis a 3 blocs du lanceur sont
 * repousses (90 degats, fort recul).
 * Fiche de conception : scripts/runes/specs/Rune_VoileDeFer.json
 */
public final class VoileDeFer implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final long DURATION_MS = 8_000, PULSE_MS = 1_000;
    private static final double ALLY_RADIUS = 6, REPEL_RADIUS = 3;
    private static final float DAMAGE = 90f, ALLY_SEC = 1.3f;
    private static final int SELF_GUARD = 50, ALLY_GUARD = 30;
    private static final String CAUSE = "Bludgeoning";

    // ===== Assets =====
    private static final String FX_VEIL = "Gaia_Dust_Burst", FX_REPEL = "Chaos_Shockwave";
    private static final String SFX_CAST = "SFX_Golem_Earth_Slam_Impact", SFX_REPEL = "SFX_Shield_T2_Impact";

    @Override public String id() { return "VoileDeFer"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.buff(caster, Kit.guard(SELF_GUARD), DURATION_MS / 1000f, cb);
        Kit.ring(FX_VEIL, pos, 1.2, 8, 0.8f, store, cb);
        SpellFx.sound(SFX_CAST, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        Active() { super(DURATION_MS, PULSE_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            for (Ref<EntityStore> a : SpellFx.alliesAround(caster, pos, ALLY_RADIUS, store))
                if (!a.equals(caster)) Kit.buff(a, Kit.guard(ALLY_GUARD), ALLY_SEC, cb);
            Kit.ring(FX_VEIL, pos, 1.3, 6, 0.6f, store, cb);
            boolean any = false;
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), REPEL_RADIUS, store)) {
                Vector3d p = SpellFx.position(e, store);
                if (p == null) continue;
                Kit.hit(caster, e, CAUSE, DAMAGE, Kit.away(pos, p, 12, 4), null, null, store, cb);
                any = true;
            }
            if (any) {
                SpellFx.fx(FX_REPEL, new Vector3d(pos).add(0, 0.3, 0), 0.7f, store, cb);
                SpellFx.sound(SFX_REPEL, pos, cb);
            }
            return false;
        }
    }
}
