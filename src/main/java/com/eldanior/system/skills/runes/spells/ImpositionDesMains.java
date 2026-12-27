package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import com.eldanior.system.statuts.Statuts;

/**
 * Rune de l'Imposition des Mains (Lumiere, Rare ; Paladin) : allie vise (20 blocs) ou soi : 25 % de ses PV rendus,
 * statuts de combat purifies et -20 % de degats subis 4 s.
 * Fiche de conception : scripts/runes/specs/Rune_ImpositionDesMains.json
 */
public final class ImpositionDesMains implements RuneSpell {

    private static final double RANGE = 20;
    private static final float HEAL = 0.25f, GUARD_SEC = 4f;
    private static final int GUARD = 20;

    private static final String FX_HEAL = "Apollo_Heal_Pulse", FX_LIGHT = "Bifrost_Divine";
    private static final String SFX_HEAL = "SFX_Deployable_Totem_Heal_Spawn";

    @Override public String id() { return "ImpositionDesMains"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> t = SpellFx.targetLiving(caster, store, RANGE);
        if (t == null || !SpellFx.isAlly(caster, t, store) || RuneSpellRuntime.isSummon(t)) t = caster;
        Vector3d c = Kit.chestOf(t, store);
        if (c == null) return null;
        Kit.healPct(t, HEAL, store);
        Statuts.purgeCombat(t, store);
        Kit.buff(t, Kit.guard(GUARD), GUARD_SEC, cb);
        SpellFx.fx(FX_HEAL, c, 1.0f, store, cb);
        SpellFx.fx(FX_LIGHT, c.add(0, 0.5, 0), 0.7f, store, cb);
        SpellFx.sound(SFX_HEAL, c, cb);
        if (!t.equals(caster)) {
            Vector3d me = Kit.chestOf(caster, store);
            if (me != null) Kit.trail(FX_LIGHT, me, c, 1.2, 0.3f, store, cb);
        }
        return null;
    }
}
