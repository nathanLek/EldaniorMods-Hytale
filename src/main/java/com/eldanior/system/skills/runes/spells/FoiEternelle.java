package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.ArrayList;
import java.util.List;

/**
 * Rune de la Foi Eternelle (Lumiere, Legendaire ; Pontife Eternel) : 20 s : vous et vos allies a 20 blocs regagnez 2 % de
 * PV/s ; le premier coup mortel de chacun (presents au lancement) est annule (30 % de PV).
 * Fiche de conception : scripts/runes/specs/Rune_FoiEternelle.json
 */
public final class FoiEternelle implements RuneSpell {

    private static final double RADIUS = 20;
    private static final long DURATION_MS = 20_000, EVERY_MS = 1_000;
    private static final float REGEN = 0.02f, SAVE = 0.30f;
    private static final String FX_OPEN = "Apollo_Sacred_Ground", FX_MARK = "Bifrost_Divine", FX_SAVE = "Bifrost_Pillar", FX_PULSE = "Apollo_Heal_Pulse";
    private static final String SFX_OPEN = "SFX_Deployable_Totem_Heal_Spawn", SFX_SAVE = "SFX_Divine_Respawn";

    @Override public String id() { return "FoiEternelle"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_OPEN, pos, 1.6f, store, cb);
        SpellFx.sound(SFX_OPEN, pos, cb);
        Active a = new Active();
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
            Faith f = new Faith(al);
            a.faiths.add(f);
            RuneSpellRuntime.ward(al, f);
            Vector3d c = Kit.chestOf(al, store);
            if (c != null) SpellFx.fx(FX_MARK, c, 0.4f, store, cb);
        }
        return a;
    }

    private static final class Faith implements RuneSpellRuntime.Ward {
        final Ref<EntityStore> ally;
        boolean used;
        Faith(Ref<EntityStore> ally) { this.ally = ally; }

        @Override
        public boolean preventDeath(Ref<EntityStore> target, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (used) return false;
            used = true;
            Kit.hpAtLeast(target, SAVE, store);
            Vector3d p = SpellFx.position(target, store);
            if (p != null) { SpellFx.fx(FX_SAVE, p, 0.8f, store, cb); SpellFx.sound(SFX_SAVE, p, cb); }
            return true;
        }
    }

    private static final class Active extends Kit.Timed {
        final List<Faith> faiths = new ArrayList<>();
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            SpellFx.fx(FX_PULSE, pos, 0.7f, store, cb);
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) Kit.healPct(al, REGEN, store);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Faith f : faiths) RuneSpellRuntime.unward(f.ally, f); }

        @Override
        public void abort() { cleanup(null); }
    }
}
