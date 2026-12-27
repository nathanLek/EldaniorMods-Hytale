package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune de l'Armee Sauvage (Combat, Legendaire ; Roi des Betes) : rugissement, peur 3 s a 12 blocs ; invoque six betes
 * pour 20 s (deux loups blancs, deux tigres, un ours, un crocodile) : 60 par coup chaque seconde (ours 100).
 * Fiche de conception : scripts/runes/specs/Rune_ArmeeSauvage.json
 */
public final class ArmeeSauvage implements RuneSpell {

    private static final double ROAR = 12, HUNT = 25, RING = 3;
    private static final long DURATION_MS = 20_000, EVERY_MS = 1_000;
    private static final float HIT = 60f, BEAR_HIT = 100f, FEAR_SEC = 3f;
    private static final String CAUSE = "Physical";

    private static final String[] ROLES = {"Eldanior_Summon_Loup_Blanc", "Eldanior_Summon_Loup_Blanc", "Eldanior_Summon_Tigre",
            "Eldanior_Summon_Tigre", "Eldanior_Summon_Ours", "Eldanior_Summon_Crocodile"};
    private static final float[] HPS = {250f, 250f, 350f, 350f, 600f, 450f};
    private static final String FX_ROAR = "Chaos_Shockwave", FX_ARRIVE = "Gaia_Dust_Burst", FX_GONE = "Divine_Smoke_Short", FX_HIT = "Critical_Hit_Blood";
    private static final String SFX_ROAR = "SFX_Bear_Voidtaken_Roar", SFX_HIT = "SFX_Daggers_T2_Slash_Impact";

    @Override public String id() { return "ArmeeSauvage"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_ROAR, pos, 1.3f, store, cb);
        SpellFx.sound(SFX_ROAR, pos, cb);
        SpellFx.shake(pos, 15, "Impact_Strong", store);
        for (Ref<EntityStore> e : Kit.sphere(caster, pos, ROAR, store)) Statuts.apply(e, store, StatutType.PEUR, FEAR_SEC, 1, caster);
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        var world = SpellFx.world(store);
        long now = System.currentTimeMillis();
        for (int k = 0; k < ROLES.length; k++) {
            double a = k * Math.PI * 2 / ROLES.length;
            Vector3d at = new Vector3d(pos).add(Math.cos(a) * RING, 0, Math.sin(a) * RING);
            boolean bear = ROLES[k].endsWith("Ours");
            pack.add(world, ROLES[k], at, new Vector3d(at).add(Math.cos(a), 0, Math.sin(a)), HPS[k], null, bear ? BEAR_HIT : HIT, bear ? 3.0 : 2.5, now);
            SpellFx.fx(FX_ARRIVE, at, 0.9f, store, cb);
        }
        return new BeastInstance(pack, DURATION_MS, EVERY_MS, CAUSE, FX_HIT, SFX_HIT);
    }
}
