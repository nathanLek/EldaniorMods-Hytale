package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune du Hurlement du Nord (Combat, Epique ; Seigneur des Loups) : hurlement, peur 2 s a 8 blocs ; invoque quatre loups
 * blancs (PNJ Eldanior_Summon_Loup_Blanc, 180 PV) pour 12 s : 30 par morsure chaque seconde, proie ralentie.
 * Fiche de conception : scripts/runes/specs/Rune_HurlementDuNord.json
 */
public final class HurlementDuNord implements RuneSpell {

    private static final double HOWL = 8, HUNT = 20, RING = 2.5;
    private static final long DURATION_MS = 12_000, EVERY_MS = 1_000;
    private static final float HP = 180f, BITE = 30f, FEAR_SEC = 2f, SLOW_SEC = 1.2f;
    private static final int WOLVES = 4;
    private static final String CAUSE = "Physical";

    private static final String ROLE = "Eldanior_Summon_Loup_Blanc";
    private static final String FX_HOWL = "Niflheim_Mist", FX_ARRIVE = "Block_Break_Snow", FX_GONE = "Divine_Smoke_Short", FX_BITE = "Critical_Hit_Blood";
    private static final String SFX_HOWL = "SFX_Wolf_Alerted", SFX_BITE = "SFX_Daggers_T2_Stab_Impact";

    @Override public String id() { return "HurlementDuNord"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_HOWL, pos, 1.2f, store, cb);
        SpellFx.sound(SFX_HOWL, pos, cb);
        for (Ref<EntityStore> e : Kit.sphere(caster, pos, HOWL, store)) Statuts.apply(e, store, StatutType.PEUR, FEAR_SEC, 1, caster);
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        var world = SpellFx.world(store);
        long now = System.currentTimeMillis();
        for (int k = 0; k < WOLVES; k++) {
            double a = k * Math.PI * 2 / WOLVES + 0.4;
            Vector3d at = new Vector3d(pos).add(Math.cos(a) * RING, 0, Math.sin(a) * RING);
            pack.add(world, ROLE, at, new Vector3d(at).add(Math.cos(a), 0, Math.sin(a)), HP, null, BITE, 2.5, now);
            SpellFx.fx(FX_ARRIVE, at, 0.9f, store, cb);
        }
        return new BeastInstance(pack, DURATION_MS, EVERY_MS, CAUSE, FX_BITE, SFX_BITE) {
            @Override
            void onStrike(Ref<EntityStore> c, int beast, Ref<EntityStore> target, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
                Kit.slow(target, SLOW_SEC, s);
            }
        };
    }
}
