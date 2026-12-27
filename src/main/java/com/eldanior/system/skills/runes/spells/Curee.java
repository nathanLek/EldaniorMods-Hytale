package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Curee (Combat, Commune ; Maitre-Chien) : invoque deux chiens de chasse (PNJ Eldanior_Summon_Chien, 120 PV)
 * pour 6 s, lances sur l'ennemi vise (20 blocs) : 8 par morsure chaque seconde (frappes commandees).
 * Fiche de conception : scripts/runes/specs/Rune_Curee.json
 */
public final class Curee implements RuneSpell {

    private static final double RANGE = 20, HUNT = 15;
    private static final long DURATION_MS = 6_000, EVERY_MS = 1_000;
    private static final float HP = 120f, BITE = 8f;
    private static final int DOGS = 2;
    private static final String CAUSE = "Physical";

    private static final String ROLE = "Eldanior_Summon_Chien";
    private static final String FX_ARRIVE = "Block_Hit_Dust", FX_GONE = "Divine_Smoke_Short", FX_BITE = "Critical_Hit_Blood";
    private static final String SFX_CALL = "SFX_Wolf_Alerted", SFX_BITE = "SFX_Daggers_T2_Stab_Impact";

    @Override public String id() { return "Curee"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Vector3d fwd = SpellFx.forward(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> prey = Kit.target(caster, store, RANGE);
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        pack.focus = prey;
        var world = SpellFx.world(store);
        long now = System.currentTimeMillis();
        Vector3d side = new Vector3d(-fwd.z, 0, fwd.x);
        for (int k = 0; k < DOGS; k++) {
            Vector3d at = new Vector3d(pos).add(new Vector3d(fwd).mul(1.5)).add(new Vector3d(side).mul(k == 0 ? -1.2 : 1.2));
            pack.add(world, ROLE, at, new Vector3d(at).add(fwd), HP, null, BITE, 2.5, now);
            SpellFx.fx(FX_ARRIVE, at, 0.8f, store, cb);
        }
        SpellFx.sound(SFX_CALL, pos, cb);
        return new BeastInstance(pack, DURATION_MS, EVERY_MS, CAUSE, FX_BITE, SFX_BITE);
    }
}
