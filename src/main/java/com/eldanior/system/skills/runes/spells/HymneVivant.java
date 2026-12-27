package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Hymne Vivant (Espace, Legendaire ; Hymne Vivant) : 20 s : quatre echos tournent autour du lanceur (8 blocs) ;
 * toutes les 2 s, chacun lance une onde : 150 aux ennemis a 5 blocs, allies a 5 blocs +3 % de PV.
 * Fiche de conception : scripts/runes/specs/Rune_HymneVivant.json
 */
public final class HymneVivant implements RuneSpell {

    private static final double ORBIT = 8, WAVE = 5;
    private static final long DURATION_MS = 20_000, EVERY_MS = 2_000, SHOW_MS = 400;
    private static final int ECHOES = 4;
    private static final float DAMAGE = 150f, HEAL = 0.03f;
    private static final String CAUSE = "Elemental";
    private static final String FX_ECHO = "Astral_Esprit", FX_WAVE = "Apollo_Heal_Pulse", FX_OPEN = "Chronos_Burst";
    private static final String SFX_OPEN = "SFX_Portal_Neutral_Open", SFX_WAVE = "SFX_Arcane_Workbench_Craft";

    @Override public String id() { return "HymneVivant"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_OPEN, Kit.chest(pos), 1.2f, store, cb);
        SpellFx.sound(SFX_OPEN, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        long lastShow;
        Active() { super(DURATION_MS, EVERY_MS); }

        Vector3d echo(Vector3d pos, int k, long now, Store<EntityStore> store) {
            double a = k * Math.PI * 2 / ECHOES + elapsed(now) / 3000.0;
            Vector3d p = new Vector3d(pos).add(Math.cos(a) * ORBIT, 2, Math.sin(a) * ORBIT);
            Vector3d g = SpellFx.ground(SpellFx.world(store), p);
            return g != null ? g : new Vector3d(p).sub(0, 2, 0);
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (now - lastShow < SHOW_MS) return false;
            lastShow = now;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            for (int k = 0; k < ECHOES; k++) SpellFx.fx(FX_ECHO, Kit.chest(echo(pos, k, now, store)), 0.5f, store, cb);
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            SpellFx.sound(SFX_WAVE, pos, cb);
            for (int k = 0; k < ECHOES; k++) {
                Vector3d p = echo(pos, k, now, store);
                SpellFx.fx(FX_WAVE, p, 0.7f, store, cb);
                for (Ref<EntityStore> e : Kit.sphere(caster, p, WAVE, store)) Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                for (Ref<EntityStore> al : SpellFx.alliesAround(caster, p, WAVE, store)) Kit.healPct(al, HEAL, store);
            }
            return false;
        }
    }
}
