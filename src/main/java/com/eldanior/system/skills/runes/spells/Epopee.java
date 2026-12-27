package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Epopee (Lumiere, Legendaire ; Legende Vivante) : 25 s ; allies a 15 blocs (lanceur compris) +25 % de degats
 * et -20 % de degats subis (effets rafraichis chaque seconde) ; toutes les 5 s, 10 % de PV rendus aux allies et
 * etourdissement 0,5 s des ennemis a 8 blocs du lanceur.
 * Fiche de conception : scripts/runes/specs/Rune_Epopee.json
 */
public final class Epopee implements RuneSpell {

    private static final long DURATION_MS = 25_000, EVERY_MS = 1_000, STUN_MS = 500;
    private static final double ALLY_RADIUS = 15, STUN_RADIUS = 8;
    private static final int FORCE = 25, GUARD = 20, WAVE_EVERY = 5;
    private static final float HEAL = 0.10f;

    private static final String FX_START = "Bifrost_Pillar", FX_WAVE = "Chaos_Shockwave", FX_BUFF = "Apollo_Heal_Pulse", FX_RING = "Eldanior_Pas_Celeste";
    private static final String SFX_START = "SFX_Gobliterator_Arena_Horn", SFX_WAVE = "SFX_Deployable_Totem_Heal_Spawn";

    @Override public String id() { return "Epopee"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_START, pos, 1.0f, store, cb);
        SpellFx.sound(SFX_START, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int n;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            boolean wave = n > 0 && n % WAVE_EVERY == 0;
            n++;
            for (Ref<EntityStore> a : SpellFx.alliesAround(caster, pos, ALLY_RADIUS, store)) {
                Kit.buff(a, Kit.force(FORCE), 1.5f, cb);
                Kit.buff(a, Kit.guard(GUARD), 1.5f, cb);
                if (wave) {
                    Kit.healPct(a, HEAL, store);
                    Vector3d c = Kit.chestOf(a, store);
                    if (c != null) SpellFx.fx(FX_BUFF, c, 0.7f, store, cb);
                }
            }
            if (!wave) { Kit.ring(FX_RING, pos, 2.5, 6, 0.4f, store, cb); return false; }
            SpellFx.fx(FX_WAVE, pos, 1.3f, store, cb);
            SpellFx.sound(SFX_WAVE, pos, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), STUN_RADIUS, store)) Kit.stun(e, STUN_MS, store, cb);
            return false;
        }
    }
}
