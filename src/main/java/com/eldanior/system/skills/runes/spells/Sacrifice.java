package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.List;

/**
 * Rune du Sacrifice (Lumiere, Epique ; Martyr) : vous perdez 20 % de vos PV ; allies a 15 blocs +25 % de PV ; 10 s : la
 * moitie des degats que vous subissez est rendue en soins a vos allies a 10 blocs (partagee).
 * Fiche de conception : scripts/runes/specs/Rune_Sacrifice.json
 */
public final class Sacrifice implements RuneSpell {

    private static final double GIFT = 15, SHARE = 10;
    private static final long DURATION_MS = 10_000;
    private static final float COST = 0.20f, HEAL = 0.25f, RETURN = 0.5f;
    private static final String FX_BLOOD = "Critical_Hit_Blood", FX_HEAL = "Apollo_Heal_Pulse", FX_LINK = "Bifrost_Ribbon";
    private static final String SFX_GIFT = "SFX_Divine_Respawn";

    @Override public String id() { return "Sacrifice"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.bleedSelf(caster, COST, store);
        SpellFx.fx(FX_BLOOD, Kit.chest(pos), 1.0f, store, cb);
        SpellFx.sound(SFX_GIFT, pos, cb);
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, GIFT, store)) {
            if (al.equals(caster)) continue;
            Kit.healPct(al, HEAL, store);
            Vector3d c = Kit.chestOf(al, store);
            if (c != null) SpellFx.fx(FX_HEAL, c, 0.6f, store, cb);
        }
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        volatile float pending;
        Active() { super(DURATION_MS, 0); }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            if (amount > 0) pending += amount * RETURN;
            return amount;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            float give = pending;
            if (give <= 0) return false;
            pending = 0;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            List<Ref<EntityStore>> allies = SpellFx.alliesAround(caster, pos, SHARE, store);
            allies.removeIf(a -> a.equals(caster));
            if (allies.isEmpty()) return false;
            for (Ref<EntityStore> al : allies) {
                SpellFx.heal(al, give / allies.size(), store);
                Vector3d c = Kit.chestOf(al, store);
                if (c != null) Kit.trail(FX_LINK, Kit.chest(pos), c, 2.0, 0.3f, store, cb);
            }
            return false;
        }
    }
}
