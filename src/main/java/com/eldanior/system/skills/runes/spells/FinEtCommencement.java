package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.Statuts;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Fin et du Commencement (Temps, Unique ; Oracle Divin) : la Fin au point vise (20 blocs), le Commencement aux
 * pieds du lanceur, 10 s, rayon 7 chacun. Pres de la Fin : ennemis 3 % de leurs PV max par seconde (20 a 150) et ralentis ;
 * pres du Commencement : allies +3 % de PV et +2 % de mana par seconde. A la fin : 400 a la Fin, allies du Commencement purges
 * de leurs effets de combat.
 * Fiche de conception : scripts/runes/specs/Rune_FinEtCommencement.json
 */
public final class FinEtCommencement implements RuneSpell {

    private static final double RANGE = 20, RADIUS = 7;
    private static final long DURATION_MS = 10_000, EVERY_MS = 1_000;
    private static final float AGE_PCT = 0.03f, AGE_MIN = 20f, AGE_MAX = 150f, HEAL = 0.03f, MANA = 0.02f, COLLAPSE = 400f, SLOW_SEC = 1.3f;
    private static final String CAUSE = "Elemental";
    private static final String FX_END = "Chronos_Shatter", FX_END_RING = "Chronos_Burst", FX_START = "Apollo_Heal_Pulse", FX_START_RING = "Chronos_Gold";
    private static final String SFX_OPEN = "SFX_Divine_Respawn", SFX_COLLAPSE = "SFX_Crystal_Break";

    @Override public String id() { return "FinEtCommencement"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d end = SpellFx.targetPoint(caster, store, RANGE, 10);
        SpellFx.fx(FX_END, end, 1.4f, store, cb);
        SpellFx.fx(FX_START, pos, 1.4f, store, cb);
        SpellFx.sound(SFX_OPEN, pos, cb);
        return new Active(end, new Vector3d(pos));
    }

    private static final class Active extends Kit.Timed {
        final Vector3d end, begin;
        Active(Vector3d end, Vector3d begin) { super(DURATION_MS, EVERY_MS); this.end = end; this.begin = begin; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Kit.ring(FX_END_RING, end, RADIUS, 10, 0.5f, store, cb);
            Kit.ring(FX_START_RING, begin, RADIUS, 10, 0.5f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, end, RADIUS, store)) {
                float age = Math.max(AGE_MIN, Math.min(AGE_MAX, Kit.maxHp(e, store) * AGE_PCT));
                Kit.hit(caster, e, CAUSE, Degats.effet(age), null, FX_END, null, store, cb);
                Kit.slow(e, SLOW_SEC, store);
            }
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, begin, RADIUS, store)) {
                Kit.healPct(al, HEAL, store);
                Kit.manaPct(al, MANA, store);
            }
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx(FX_END, end, 2.2f, store, cb);
            SpellFx.fx(FX_END_RING, end, 2.0f, store, cb);
            SpellFx.sound(SFX_COLLAPSE, end, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, end, RADIUS, store)) Kit.hit(caster, e, CAUSE, Degats.zone(COLLAPSE), null, null, null, store, cb);
            SpellFx.fx(FX_START, begin, 2.0f, store, cb);
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, begin, RADIUS, store)) Statuts.purgeCombat(al, store);
        }
    }
}
