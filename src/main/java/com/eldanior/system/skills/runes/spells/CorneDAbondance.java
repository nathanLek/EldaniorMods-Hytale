package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune de la Corne d'Abondance (Lumiere, Legendaire ; Avatar de l'Abondance) : 25 s, 20 blocs autour de vous : allies
 * purges au depart, +3 % de PV et +2 % de mana par seconde ; toutes les 5 s, gerbe d'or sur l'ennemi le plus proche :
 * 300 a 5 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_CorneDAbondance.json
 */
public final class CorneDAbondance implements RuneSpell {

    private static final double AURA = 20, BURST = 5;
    private static final long DURATION_MS = 25_000, EVERY_MS = 1_000;
    private static final float REGEN = 0.03f, MANA = 0.02f, DAMAGE = 300f;
    private static final int BURST_EVERY = 5;
    private static final String CAUSE = "Elemental";

    private static final String FX_OPEN = "Apollo_Sacred_Ground", FX_PULSE = "Apollo_Heal_Pulse", FX_BURST = "Execution_Eclair_Or", FX_COINS = "Block_Break_Treasure";
    private static final String SFX_OPEN = "SFX_Deployable_Totem_Heal_Spawn", SFX_BURST = "SFX_Coins_Hit";

    @Override public String id() { return "CorneDAbondance"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_OPEN, pos, 1.2f, store, cb);
        SpellFx.sound(SFX_OPEN, pos, cb);
        for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, AURA, store)) Statuts.purgeCombat(al, store);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int n;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            SpellFx.fx(FX_PULSE, pos, 0.7f, store, cb);
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, AURA, store)) {
                Kit.healPct(al, REGEN, store);
                Kit.manaPct(al, MANA, store);
            }
            if (++n % BURST_EVERY == 0) {
                Vector3d c = Kit.chestOf(Kit.nearest(caster, pos, AURA, java.util.Set.of(), store), store);
                if (c != null) {
                    SpellFx.fx(FX_BURST, c, 1.2f, store, cb);
                    SpellFx.fx(FX_COINS, c, 1.0f, store, cb);
                    SpellFx.sound(SFX_BURST, c, cb);
                    for (Ref<EntityStore> e : Kit.sphere(caster, c, BURST, store)) Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                }
            }
            return false;
        }
    }
}
