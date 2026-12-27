package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Veille (Lumiere, Unique ; Ange Gardien) : l'allie vise (20 blocs, sinon le lanceur), 15 s : +30 % de
 * resistance ; le premier coup mortel est annule (30 % de PV).
 * Fiche de conception : scripts/runes/specs/Rune_Veille.json
 */
public final class Veille implements RuneSpell {

    private static final double RANGE = 20;
    private static final long DURATION_MS = 15_000, EVERY_MS = 1_000;
    private static final float REFRESH_SEC = 1.6f, SAVE = 0.30f;
    private static final String FX_MARK = "Bifrost_Divine", FX_SAVE = "Bifrost_Pillar", FX_TRAIL = "Bifrost_Ribbon";
    private static final String SFX_MARK = "SFX_Deployable_Totem_Heal_Spawn", SFX_SAVE = "SFX_Divine_Respawn";

    @Override public String id() { return "Veille"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> t = SpellFx.targetEntity(caster, store, RANGE);
        Ref<EntityStore> ward = t != null && !t.equals(caster) && SpellFx.isAlly(caster, t, store) ? t : caster;
        Vector3d c = Kit.chestOf(ward, store);
        if (c != null) {
            if (!ward.equals(caster)) Kit.trail(FX_TRAIL, Kit.chest(pos), c, 2.0, 0.3f, store, cb);
            SpellFx.fx(FX_MARK, c, 0.8f, store, cb);
            SpellFx.sound(SFX_MARK, c, cb);
        }
        Active a = new Active(ward);
        RuneSpellRuntime.ward(ward, a);
        return a;
    }

    private static final class Active extends Kit.Timed implements RuneSpellRuntime.Ward {
        final Ref<EntityStore> ally;
        boolean saved;
        Active(Ref<EntityStore> ally) { super(DURATION_MS, EVERY_MS); this.ally = ally; }

        @Override
        public boolean preventDeath(Ref<EntityStore> target, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (saved) return false;
            saved = true;
            Kit.hpAtLeast(target, SAVE, store);
            Vector3d p = SpellFx.position(target, store);
            if (p != null) { SpellFx.fx(FX_SAVE, p, 0.8f, store, cb); SpellFx.sound(SFX_SAVE, p, cb); }
            return true;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!Kit.alive(ally, store)) return true;
            Kit.buff(ally, Kit.guard(30), REFRESH_SEC, store);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { RuneSpellRuntime.unward(ally, this); }

        @Override
        public void abort() { RuneSpellRuntime.unward(ally, this); }
    }
}
