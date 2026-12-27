package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Chant des Heros (Lumiere, Unique ; Aede) : 15 s : vous et vos allies a 15 blocs +25 % de degats et +20 % de
 * resistance ; toutes les 3 s, l'allie le plus blesse regagne 15 % de PV.
 * Fiche de conception : scripts/runes/specs/Rune_ChantDesHeros.json
 */
public final class ChantDesHeros implements RuneSpell {

    private static final double RADIUS = 15;
    private static final long DURATION_MS = 15_000, EVERY_MS = 1_000;
    private static final float REFRESH_SEC = 1.6f, HEAL = 0.15f;
    private static final int HEAL_EVERY = 3;
    private static final String FX_SONG = "Apollo_Zone", FX_HEAL = "Apollo_Heal_Pulse";
    private static final String SFX_SONG = "SFX_Divine_Respawn", SFX_HEAL = "SFX_Deployable_Totem_Heal_Spawn";

    @Override public String id() { return "ChantDesHeros"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_SONG, pos, 1.0f, store, cb);
        SpellFx.sound(SFX_SONG, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int n;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            Ref<EntityStore> weakest = null;
            float low = 2f;
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
                Kit.buff(al, Kit.force(25), REFRESH_SEC, store);
                Kit.buff(al, Kit.guard(20), REFRESH_SEC, store);
                float f = Kit.hpFrac(al, store);
                if (f < low) { low = f; weakest = al; }
            }
            if (++n % HEAL_EVERY == 0 && weakest != null && low < 1f) {
                Kit.healPct(weakest, HEAL, store);
                Vector3d p = SpellFx.position(weakest, store);
                if (p != null) { SpellFx.fx(FX_HEAL, p, 0.7f, store, cb); SpellFx.sound(SFX_HEAL, p, cb); }
            }
            return false;
        }
    }
}
