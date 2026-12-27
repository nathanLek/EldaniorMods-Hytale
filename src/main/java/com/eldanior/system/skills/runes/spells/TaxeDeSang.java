package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Taxe de Sang (Tenebres, Legendaire ; Empereur Souterrain) : 15 s : chaque ennemi a 15 blocs perd 3 % de ses PV
 * max par seconde (150 au plus) ; vous regagnez la moitie du preleve.
 * Fiche de conception : scripts/runes/specs/Rune_TaxeDeSang.json
 */
public final class TaxeDeSang implements RuneSpell {

    private static final double RADIUS = 15;
    private static final long DURATION_MS = 15_000, EVERY_MS = 1_000;
    private static final float PCT = 0.03f, CAP = 150f, LEECH = 0.5f;
    private static final int TRAILS = 5;
    private static final String CAUSE = "Elemental";

    private static final String FX_OPEN = "Nyx_Void", FX_DRAIN = "Nyx_Drain_Burst", FX_TRAIL = "Nyx_Mist";
    private static final String SFX_OPEN = "SFX_Crawler_Void_Alerted", SFX_TICK = "SFX_Coins_Land";

    @Override public String id() { return "TaxeDeSang"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_OPEN, pos, 1.0f, store, cb);
        SpellFx.sound(SFX_OPEN, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            Vector3d me = Kit.chest(pos);
            float taken = 0;
            int trails = 0;
            for (Ref<EntityStore> e : Kit.sphere(caster, pos, RADIUS, store)) {
                float amount = Math.min(CAP, Kit.maxHp(e, store) * PCT);
                if (amount <= 0) continue;
                Kit.hit(caster, e, CAUSE, Degats.effet(amount), null, FX_DRAIN, null, store, cb);
                taken += amount;
                Vector3d c = Kit.chestOf(e, store);
                if (c != null && trails++ < TRAILS) Kit.trail(FX_TRAIL, c, me, 2.0, 0.4f, store, cb);
            }
            if (taken > 0) {
                SpellFx.heal(caster, taken * LEECH, store);
                SpellFx.sound(SFX_TICK, pos, cb);
            }
            return false;
        }
    }
}
