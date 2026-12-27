package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Rune du Jugement Divin (Lumiere, Legendaire ; Main des Dieux) : trois colonnes sur les trois ennemis les plus robustes
 * (30 blocs) : 1 000 chacun, etourdis 3 s, 300 a 4 blocs autour.
 * Fiche de conception : scripts/runes/specs/Rune_JugementDivin.json
 */
public final class JugementDivin implements RuneSpell {

    private static final double RANGE = 30, SPLASH = 4;
    private static final int TARGETS = 3;
    private static final long DELAY_MS = 800, STUN_MS = 3_000;
    private static final float DAMAGE = 1_000f, SPLASH_DAMAGE = 300f;
    private static final String CAUSE = "Elemental";
    private static final String FX_MARK = "Bifrost_Divine", FX_PILLAR = "Bifrost_Pillar", FX_WAVE = "Chaos_Shockwave";
    private static final String SFX_MARK = "SFX_Divine_Respawn", SFX_STRIKE = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "JugementDivin"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> all = new ArrayList<>(Kit.sphere(caster, pos, RANGE, store));
        if (all.isEmpty()) return null;
        all.sort(Comparator.comparingDouble(e -> -Kit.maxHp(e, store)));
        List<Ref<EntityStore>> judged = new ArrayList<>(all.subList(0, Math.min(TARGETS, all.size())));
        for (Ref<EntityStore> e : judged) {
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) SpellFx.fx(FX_MARK, new Vector3d(c).add(0, 1.5, 0), 0.8f, store, cb);
        }
        SpellFx.sound(SFX_MARK, pos, cb);
        return new Active(judged);
    }

    private static final class Active extends Kit.Timed {
        final List<Ref<EntityStore>> judged;
        Active(List<Ref<EntityStore>> judged) { super(DELAY_MS, 0); this.judged = judged; }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Ref<EntityStore> t : judged) {
                Vector3d p = SpellFx.position(t, store);
                if (p == null || !Kit.alive(t, store)) continue;
                SpellFx.fx(FX_PILLAR, p, 1.2f, store, cb);
                SpellFx.fx(FX_WAVE, p, 0.8f, store, cb);
                SpellFx.sound(SFX_STRIKE, p, cb);
                Kit.hit(caster, t, CAUSE, DAMAGE, null, null, null, store, cb);
                Kit.stun(t, STUN_MS, store, cb);
                for (Ref<EntityStore> e : Kit.sphere(caster, p, SPLASH, store))
                    if (!judged.contains(e)) Kit.hit(caster, e, CAUSE, Degats.zone(SPLASH_DAMAGE), null, null, null, store, cb);
            }
            Vector3d me = SpellFx.position(caster, store);
            if (me != null) SpellFx.shake(me, 30, "Impact_Strong", store);
        }
    }
}
