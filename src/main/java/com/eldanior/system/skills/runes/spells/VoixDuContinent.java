package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Voix du Continent (Air, Legendaire ; Voix du Continent) : 25 s : allies a 30 blocs +30 % de degats, hate et
 * +2 % de PV/s ; toutes les 5 s, chant de guerre : 400 aux ennemis a 12 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_VoixDuContinent.json
 */
public final class VoixDuContinent implements RuneSpell {

    private static final double AURA = 30, SONG = 12;
    private static final long DURATION_MS = 25_000, EVERY_MS = 1_000;
    private static final float REFRESH_SEC = 1.6f, REGEN = 0.02f, DAMAGE = 400f;
    private static final int SONG_EVERY = 5;
    private static final String CAUSE = "Elemental";
    private static final String FX_OPEN = "Fujin_Gust", FX_SONG = "Chaos_Shockwave";
    private static final String SFX_SONG = "SFX_Gobliterator_Arena_Horn";

    @Override public String id() { return "VoixDuContinent"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_OPEN, pos, 1.4f, store, cb);
        SpellFx.sound2dNear(SFX_SONG, pos, AURA, store);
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
                Kit.buff(al, Kit.force(30), REFRESH_SEC, store);
                Kit.buff(al, Kit.HASTE, REFRESH_SEC, store);
                Kit.healPct(al, REGEN, store);
            }
            if (++n % SONG_EVERY == 0) {
                SpellFx.fx(FX_SONG, pos, 1.4f, store, cb);
                SpellFx.sound2dNear(SFX_SONG, pos, SONG + 10, store);
                for (Ref<EntityStore> e : Kit.sphere(caster, pos, SONG, store)) {
                    Vector3d p = SpellFx.position(e, store);
                    Kit.hit(caster, e, CAUSE, DAMAGE, p == null ? null : Kit.away(pos, p, 4, 3), null, null, store, cb);
                }
            }
            return false;
        }
    }
}
