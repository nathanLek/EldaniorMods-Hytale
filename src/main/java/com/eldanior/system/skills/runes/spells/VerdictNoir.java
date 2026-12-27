package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.List;

/**
 * Rune du Verdict Noir (Tenebres, Legendaire ; Monarque Noir) : ennemis a 20 blocs etourdis 2 s, puis 500 + 20 % des PV
 * qui leur manquent (PV max virtuels des monstres), 1 000 au plus.
 * Fiche de conception : scripts/runes/specs/Rune_VerdictNoir.json
 */
public final class VerdictNoir implements RuneSpell {

    private static final double RADIUS = 20;
    private static final long STUN_MS = 2_000;
    private static final float BASE = 500f, MISSING_PCT = 0.20f, MAX = 1_000f;
    private static final String CAUSE = "Elemental";

    private static final String FX_KNEEL = "Nyx_Mist", FX_VERDICT = "Nyx_Void", FX_WAVE = "Chaos_Shockwave";
    private static final String SFX_DECREE = "SFX_Gobliterator_Arena_Horn", SFX_VERDICT = "SFX_Dragon_Void_Finale_Roar";

    @Override public String id() { return "VerdictNoir"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> judged = Kit.sphere(caster, Kit.chest(pos), RADIUS, store);
        for (Ref<EntityStore> e : judged) {
            Kit.stun(e, STUN_MS, store, cb);
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) SpellFx.fx(FX_KNEEL, c, 0.8f, store, cb);
        }
        SpellFx.fx(FX_WAVE, pos, 2.0f, store, cb);
        SpellFx.sound(SFX_DECREE, pos, cb);
        return judged.isEmpty() ? null : new Active(judged);
    }

    private static final class Active extends Kit.Timed {
        final List<Ref<EntityStore>> judged;
        Active(List<Ref<EntityStore>> judged) { super(STUN_MS, 0); this.judged = judged; }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos != null) SpellFx.sound2dNear(SFX_VERDICT, pos, 30, store);
            for (Ref<EntityStore> e : judged) {
                if (!Kit.alive(e, store)) continue;
                float missing = Kit.maxHp(e, store) * (1f - Kit.hpFrac(e, store));
                Kit.hit(caster, e, CAUSE, Degats.effet(Math.min(MAX, BASE + missing * MISSING_PCT)), null, FX_VERDICT, null, store, cb);
            }
        }
    }
}
