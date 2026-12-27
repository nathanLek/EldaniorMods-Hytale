package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Masse Consacree (Lumiere, Rare ; Pretre de Guerre) : 6 s : chacun de vos coups inflige 25 de lumiere en plus
 * et soigne de 2 % vos allies a 6 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_MasseConsacree.json
 */
public final class MasseConsacree implements RuneSpell {

    private static final double RADIUS = 6;
    private static final long DURATION_MS = 6_000, MIN_GAP_MS = 250;
    private static final float BONUS = 25f, HEAL = 0.02f;
    private static final String CAUSE = "Elemental";
    private static final String FX_START = "Apollo_Zone", FX_HIT = "Bifrost_Divine";
    private static final String SFX_START = "SFX_Deployable_Totem_Heal_Spawn";

    @Override public String id() { return "MasseConsacree"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_START, pos, 0.6f, store, cb);
        SpellFx.sound(SFX_START, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Window {
        long lastHeal;
        Active() { super(DURATION_MS, 0); }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!SpellFx.isEnemy(caster, target, store)) return false;
            Vector3d c = Kit.chestOf(target, store);
            if (c != null) SpellFx.fx(FX_HIT, c, 0.5f, store, cb);
            Kit.echo(caster, target, CAUSE, BONUS, cb);
            if (now - lastHeal >= MIN_GAP_MS) {
                lastHeal = now;
                Vector3d pos = SpellFx.position(caster, store);
                if (pos != null) for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) Kit.healPct(al, HEAL, store);
            }
            return false;
        }
    }
}
