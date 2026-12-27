package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Etreinte de l'Ours (Combat, Rare ; Dresseur d'Ours) : invoque un grizzly (PNJ Eldanior_Summon_Ours, 400 PV)
 * pres de l'ennemi vise (20 blocs) pour 10 s : il s'abat (150 a 4 blocs, etourdis 1,5 s) puis frappe 35 chaque seconde.
 * Fiche de conception : scripts/runes/specs/Rune_EtreinteDeLOurs.json
 */
public final class EtreinteDeLOurs implements RuneSpell {

    private static final double RANGE = 20, SLAM = 4, HUNT = 25;
    private static final long DURATION_MS = 10_000, EVERY_MS = 1_000, STUN_MS = 1_500;
    private static final float HP = 400f, SLAM_DAMAGE = 150f, HIT = 35f;
    private static final String CAUSE = "Physical";

    private static final String ROLE = "Eldanior_Summon_Ours";
    private static final String FX_SLAM = "Gaia_Dust_Burst", FX_GONE = "Divine_Smoke_Short", FX_HIT = "Impact_Mace_Signature";
    private static final String SFX_ROAR = "SFX_Bear_Voidtaken_Roar", SFX_SLAM = "SFX_Golem_Earth_Slam_Impact", SFX_HIT = "SFX_Battleaxe_T2_Impact";

    @Override public String id() { return "EtreinteDeLOurs"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d tp = SpellFx.position(t, store);
        if (pos == null) return null;
        if (tp == null) tp = new Vector3d(pos).add(SpellFx.forward(caster, store).mul(3));
        Vector3d back = new Vector3d(pos).sub(tp);
        back.y = 0;
        Vector3d at = back.lengthSquared() > 1e-4 ? new Vector3d(tp).add(back.normalize().mul(2)) : new Vector3d(tp);
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        pack.focus = t;
        pack.add(SpellFx.world(store), ROLE, at, tp, HP, null, HIT, 3.0, System.currentTimeMillis());
        SpellFx.fx(FX_SLAM, tp, 1.3f, store, cb);
        SpellFx.sound(SFX_ROAR, at, cb);
        SpellFx.sound(SFX_SLAM, tp, cb);
        SpellFx.shake(tp, 10, "Impact_Strong", store);
        for (Ref<EntityStore> e : Kit.sphere(caster, tp, SLAM, store)) {
            Kit.hit(caster, e, CAUSE, SLAM_DAMAGE, null, null, null, store, cb);
            Kit.stun(e, STUN_MS, store, cb);
        }
        return new BeastInstance(pack, DURATION_MS, EVERY_MS, CAUSE, FX_HIT, SFX_HIT);
    }
}
