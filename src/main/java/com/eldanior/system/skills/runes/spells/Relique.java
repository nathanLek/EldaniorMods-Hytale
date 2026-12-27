package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune de la Relique (Lumiere, Rare ; Chasseur de Reliques) : coffret ancien a vos pieds, 6 s : allies a 6 blocs +3 % de
 * PV par seconde ; a la fin, eclat : 120 aux ennemis a 6 blocs, aveugles 2 s.
 * Fiche de conception : scripts/runes/specs/Rune_Relique.json
 */
public final class Relique implements RuneSpell {

    private static final double RADIUS = 6;
    private static final long DURATION_MS = 6_000, EVERY_MS = 1_000;
    private static final float REGEN = 0.03f, DAMAGE = 120f, BLIND_SEC = 2f;
    private static final String CAUSE = "Elemental";

    private static final String BLOCK = "Furniture_Ancient_Chest_Small";
    private static final String FX_OPEN = "Block_Break_Treasure", FX_PULSE = "Apollo_Heal_Pulse", FX_FLASH = "Bifrost_Divine";
    private static final String SFX_OPEN = "SFX_Coins_Hit", SFX_FLASH = "SFX_Divine_Respawn";

    @Override public String id() { return "Relique"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> chest = SpellFx.spawnBlock(BLOCK, pos, store, cb);
        SpellFx.fx(FX_OPEN, pos, 1.0f, store, cb);
        SpellFx.sound(SFX_OPEN, pos, cb);
        return new Active(new Vector3d(pos), chest);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d at;
        final Ref<EntityStore> chest;
        Active(Vector3d at, Ref<EntityStore> chest) { super(DURATION_MS, EVERY_MS); this.at = at; this.chest = chest; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx(FX_PULSE, at, 0.8f, store, cb);
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, at, RADIUS, store)) Kit.healPct(al, REGEN, store);
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d c = Kit.chest(at);
            SpellFx.fx(FX_FLASH, c, 1.2f, store, cb);
            SpellFx.sound(SFX_FLASH, c, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, at, RADIUS, store)) {
                Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                Statuts.apply(e, store, StatutType.AVEUGLE, BLIND_SEC, 1, caster);
            }
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { SpellFx.remove(chest, cb); }

        @Override
        public void abort() { RuneSpellRuntime.removeLater(chest); }
    }
}
