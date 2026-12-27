package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune des Fauves de l'Arene (Combat, Rare ; Belluaire) : invoque deux tigres a dents de sabre (PNJ Eldanior_Summon_Tigre,
 * 250 PV) pour 10 s : a leur arrivee, peur 1,5 s a 5 blocs ; 25 par coup de griffe chaque seconde.
 * Fiche de conception : scripts/runes/specs/Rune_FauvesDeLArene.json
 */
public final class FauvesDeLArene implements RuneSpell {

    private static final double ROAR = 5, HUNT = 18;
    private static final long DURATION_MS = 10_000, EVERY_MS = 1_000;
    private static final float HP = 250f, HIT = 25f, FEAR_SEC = 1.5f;
    private static final String CAUSE = "Physical";

    private static final String ROLE = "Eldanior_Summon_Tigre";
    private static final String FX_ARRIVE = "Gaia_Dust_Burst", FX_GONE = "Divine_Smoke_Short", FX_HIT = "Daggers_Signature_Slash";
    private static final String SFX_ROAR = "SFX_Bear_Voidtaken_Charge_Roar", SFX_HIT = "SFX_Daggers_T2_Slash_Impact";

    @Override public String id() { return "FauvesDeLArene"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Vector3d fwd = SpellFx.forward(caster, store);
        if (pos == null) return null;
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        var world = SpellFx.world(store);
        long now = System.currentTimeMillis();
        Vector3d side = new Vector3d(-fwd.z, 0, fwd.x);
        Vector3d front = new Vector3d(pos).add(new Vector3d(fwd).mul(2.5));
        for (int k = 0; k < 2; k++) {
            Vector3d at = new Vector3d(front).add(new Vector3d(side).mul(k == 0 ? -1.5 : 1.5));
            pack.add(world, ROLE, at, new Vector3d(at).add(fwd), HP, null, HIT, 2.5, now);
            SpellFx.fx(FX_ARRIVE, at, 1.0f, store, cb);
        }
        SpellFx.sound(SFX_ROAR, front, cb);
        for (Ref<EntityStore> e : Kit.sphere(caster, front, ROAR, store)) Statuts.apply(e, store, StatutType.PEUR, FEAR_SEC, 1, caster);
        return new BeastInstance(pack, DURATION_MS, EVERY_MS, CAUSE, FX_HIT, SFX_HIT);
    }
}
