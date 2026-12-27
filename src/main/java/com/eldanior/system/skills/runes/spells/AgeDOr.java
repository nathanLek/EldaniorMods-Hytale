package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Age d'Or (Lumiere, Legendaire ; Avatar de la Prosperite) : 20 s autour de vous (15 blocs) : allies +25 % de
 * degats, +20 % de resistance, +2 % de PV/s ; toutes les 2 s, onde d'or : 120 aux ennemis a 8 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_AgeDOr.json
 */
public final class AgeDOr implements RuneSpell {

    private static final double AURA = 15, WAVE = 8;
    private static final long DURATION_MS = 20_000, EVERY_MS = 1_000;
    private static final float REGEN = 0.02f, WAVE_DAMAGE = 120f, REFRESH_SEC = 1.6f;
    private static final int WAVE_EVERY = 2;
    private static final String CAUSE = "Elemental";

    private static final String FX_OPEN = "Gilgamesh_King_Aura", FX_WAVE = "Chronos_Gold", FX_ALLY = "Apollo_Heal_Pulse";
    private static final String SFX_OPEN = "SFX_Divine_Respawn", SFX_WAVE = "SFX_Coins_Hit";

    @Override public String id() { return "AgeDOr"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_OPEN, pos, 1.2f, store, cb);
        SpellFx.sound(SFX_OPEN, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int n;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, AURA, store)) {
                Kit.buff(al, Kit.force(25), REFRESH_SEC, store);
                Kit.buff(al, Kit.guard(20), REFRESH_SEC, store);
                Kit.healPct(al, REGEN, store);
                if (n % 4 == 0) { Vector3d p = SpellFx.position(al, store); if (p != null) SpellFx.fx(FX_ALLY, p, 0.5f, store, cb); }
            }
            if (n++ % WAVE_EVERY == 0) {
                Kit.ring(FX_WAVE, pos, WAVE * 0.6, 10, 0.5f, store, cb);
                SpellFx.sound(SFX_WAVE, pos, cb);
                for (Ref<EntityStore> e : Kit.sphere(caster, pos, WAVE, store)) Kit.hit(caster, e, CAUSE, Degats.zone(WAVE_DAMAGE), null, null, null, store, cb);
            }
            return false;
        }
    }
}
