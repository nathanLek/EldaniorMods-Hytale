package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Destrier de Guerre (Combat, Commune ; Chevaucheur) : invoque un destrier (PNJ Eldanior_Summon_Destrier, 200 PV)
 * pour 6 s : il rue a son arrivee (40, renverses a 3 blocs devant vous) puis frappe 10 chaque seconde.
 * Fiche de conception : scripts/runes/specs/Rune_DestrierDeGuerre.json
 */
public final class DestrierDeGuerre implements RuneSpell {

    private static final double KICK = 4, HUNT = 15;
    private static final long DURATION_MS = 6_000, EVERY_MS = 1_000;
    private static final float HP = 200f, KICK_DAMAGE = 40f, HIT = 10f;
    private static final String CAUSE = "Physical";

    private static final String ROLE = "Eldanior_Summon_Destrier";
    private static final String FX_ARRIVE = "Gaia_Dust_Burst", FX_GONE = "Divine_Smoke_Short", FX_HIT = "Impact_Mace_Signature";
    private static final String SFX_ARRIVE = "SFX_Golem_Earth_Stomp", SFX_HIT = "SFX_Shield_T2_Impact";

    @Override public String id() { return "DestrierDeGuerre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Vector3d fwd = SpellFx.forward(caster, store);
        if (pos == null) return null;
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        Vector3d at = new Vector3d(pos).add(new Vector3d(fwd).mul(2));
        pack.add(SpellFx.world(store), ROLE, at, new Vector3d(at).add(fwd), HP, null, HIT, 2.5, System.currentTimeMillis());
        SpellFx.fx(FX_ARRIVE, at, 1.0f, store, cb);
        SpellFx.sound(SFX_ARRIVE, at, cb);
        for (Ref<EntityStore> e : Kit.cone(caster, pos, fwd, KICK, 50, store))
            Kit.hit(caster, e, CAUSE, KICK_DAMAGE, new Vector3d(fwd).mul(7).add(0, 5, 0), null, null, store, cb);
        return new BeastInstance(pack, DURATION_MS, EVERY_MS, CAUSE, FX_HIT, SFX_HIT);
    }
}
