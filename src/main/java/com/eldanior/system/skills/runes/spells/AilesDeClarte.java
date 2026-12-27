package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune des Ailes de Clarte (Lumiere, Unique ; Heraut Celeste) : 15 s : allies a 15 blocs +20 % de degats et hate ; toutes
 * les 3 s, eclat : allies +5 % de PV, ennemis a 8 blocs 150.
 * Fiche de conception : scripts/runes/specs/Rune_AilesDeClarte.json
 */
public final class AilesDeClarte implements RuneSpell {

    private static final double AURA = 15, FLASH = 8;
    private static final long DURATION_MS = 15_000, EVERY_MS = 1_000;
    private static final float REFRESH_SEC = 1.6f, HEAL = 0.05f, DAMAGE = 150f;
    private static final int FLASH_EVERY = 3;
    private static final String CAUSE = "Elemental";
    private static final String FX_OPEN = "Bifrost_Pillar", FX_WINGS = "Bifrost_Divine", FX_HEAL = "Apollo_Heal_Pulse";
    private static final String SFX_OPEN = "SFX_Divine_Respawn", SFX_FLASH = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "AilesDeClarte"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_OPEN, pos, 0.8f, store, cb);
        SpellFx.sound(SFX_OPEN, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int n;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            boolean flash = ++n % FLASH_EVERY == 0;
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, AURA, store)) {
                Kit.buff(al, Kit.force(20), REFRESH_SEC, store);
                Kit.buff(al, Kit.HASTE, REFRESH_SEC, store);
                if (flash) Kit.healPct(al, HEAL, store);
            }
            if (flash) {
                SpellFx.fx(FX_WINGS, Kit.chest(pos), 1.3f, store, cb);
                SpellFx.fx(FX_HEAL, pos, 0.8f, store, cb);
                SpellFx.sound(SFX_FLASH, pos, cb);
                for (Ref<EntityStore> e : Kit.sphere(caster, pos, FLASH, store)) Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
            }
            return false;
        }
    }
}
