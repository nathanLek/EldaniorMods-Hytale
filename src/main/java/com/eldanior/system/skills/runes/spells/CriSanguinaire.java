package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Cri Sanguinaire (Combat, Common ; Berserker) : sacrifie 5 % des PV actuels ; 6 s de +15 % de degats (effet)
 * et chaque coup rend 10 % des degats infliges.
 * Fiche de conception : scripts/runes/specs/Rune_CriSanguinaire.json
 */
public final class CriSanguinaire implements RuneSpell {

    private static final long DURATION_MS = 6_000;
    private static final float SELF_COST = 0.05f, LIFESTEAL = 0.10f;
    private static final int FORCE = 15;

    private static final String FX_CRY = "Critical_Hit_Blood", FX_DRAIN = "Nyx_Drain_Burst";
    private static final String SFX_CRY = "SFX_Bear_Voidtaken_Roar";

    @Override public String id() { return "CriSanguinaire"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.bleedSelf(caster, SELF_COST, store);
        Kit.buff(caster, Kit.force(FORCE), DURATION_MS / 1000f, cb);
        SpellFx.fx(FX_CRY, Kit.chest(pos), 1.4f, store, cb);
        SpellFx.sound(SFX_CRY, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Window {
        float stolen;
        long lastFx;
        Active() { super(DURATION_MS, 0); }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            stolen += amount * LIFESTEAL;
            return false;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            super.frame(caster, now, store, cb);
            if (stolen >= 1f) {
                SpellFx.heal(caster, stolen, store);
                stolen = 0;
                if (now - lastFx > 400) {
                    lastFx = now;
                    Vector3d c = Kit.chestOf(caster, store);
                    if (c != null) SpellFx.fx(FX_DRAIN, c, 0.5f, store, cb);
                }
            }
            return false;
        }
    }
}
