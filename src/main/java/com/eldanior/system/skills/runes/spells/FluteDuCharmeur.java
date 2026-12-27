package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Flute du Charmeur (Combat, Rare ; Charmeur de Serpents) : invoque trois cobras (PNJ Eldanior_Summon_Cobra,
 * 90 PV) pour 10 s : 15 par morsure chaque seconde et poison 2 s (8 toutes les 0,5 s).
 * Fiche de conception : scripts/runes/specs/Rune_FluteDuCharmeur.json
 */
public final class FluteDuCharmeur implements RuneSpell {

    private static final double HUNT = 15, RING = 2;
    private static final long DURATION_MS = 10_000, EVERY_MS = 1_000;
    private static final float HP = 90f, BITE = 15f, POISON = 8f;
    private static final int COBRAS = 3, POISON_TICKS = 4;
    private static final String CAUSE = "Poison";

    private static final String ROLE = "Eldanior_Summon_Cobra";
    private static final String FX_ARRIVE = "Block_Break_Dirt", FX_GONE = "Divine_Smoke_Short", FX_BITE = "Impact_Poison";
    private static final String SFX_PLAY = "SFX_Ability_Poison_Imbue", SFX_BITE = "SFX_Daggers_T2_Stab_Impact";

    @Override public String id() { return "FluteDuCharmeur"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        var world = SpellFx.world(store);
        long now = System.currentTimeMillis();
        for (int k = 0; k < COBRAS; k++) {
            double a = k * Math.PI * 2 / COBRAS;
            Vector3d at = new Vector3d(pos).add(Math.cos(a) * RING, 0, Math.sin(a) * RING);
            pack.add(world, ROLE, at, new Vector3d(at).add(Math.cos(a), 0, Math.sin(a)), HP, null, BITE, 2.0, now);
            SpellFx.fx(FX_ARRIVE, at, 0.8f, store, cb);
        }
        SpellFx.sound(SFX_PLAY, pos, cb);
        return new BeastInstance(pack, DURATION_MS, EVERY_MS, CAUSE, FX_BITE, SFX_BITE) {
            @Override
            void onStrike(Ref<EntityStore> c, int beast, Ref<EntityStore> target, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
                dots.add(target, POISON, POISON_TICKS, CAUSE, FX_BITE);
            }
        };
    }
}
