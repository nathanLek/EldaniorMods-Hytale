package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune des Totems Bestiaux (Combat, Epique ; Metamorphe) : invoque un ours (300 PV) et un loup (180 PV) pour 12 s, un
 * faucon tournoie au-dessus du lanceur ; tant que chacun vit : ours +20 % de resistance, loup hate, faucon +15 % de degats ;
 * betes 40 par coup chaque seconde.
 * Fiche de conception : scripts/runes/specs/Rune_TotemsBestiaux.json
 */
public final class TotemsBestiaux implements RuneSpell {

    private static final double HUNT = 18;
    private static final long DURATION_MS = 12_000, EVERY_MS = 1_000;
    private static final float BEAR_HP = 300f, WOLF_HP = 180f, HIT = 40f, REFRESH_SEC = 1.6f;
    private static final String CAUSE = "Physical";

    private static final String ROLE_BEAR = "Eldanior_Summon_Ours", ROLE_WOLF = "Eldanior_Summon_Loup_Blanc", MODEL_HAWK = "Hawk";
    private static final String FX_ARRIVE = "Gaia_Dust_Burst", FX_GONE = "Divine_Smoke_Short", FX_HIT = "Critical_Hit_Blood";
    private static final String SFX_CALL = "SFX_Bear_Voidtaken_Growl", SFX_HIT = "SFX_Daggers_T2_Slash_Impact";

    @Override public String id() { return "TotemsBestiaux"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Vector3d fwd = SpellFx.forward(caster, store);
        if (pos == null) return null;
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        var world = SpellFx.world(store);
        long now = System.currentTimeMillis();
        Vector3d side = new Vector3d(-fwd.z, 0, fwd.x);
        Vector3d bear = new Vector3d(pos).add(new Vector3d(side).mul(-2)), wolf = new Vector3d(pos).add(new Vector3d(side).mul(2));
        pack.add(world, ROLE_BEAR, bear, new Vector3d(bear).add(fwd), BEAR_HP, null, HIT, 3.0, now);
        pack.add(world, ROLE_WOLF, wolf, new Vector3d(wolf).add(fwd), WOLF_HP, null, HIT, 2.5, now);
        SpellFx.fx(FX_ARRIVE, bear, 1.0f, store, cb);
        SpellFx.fx(FX_ARRIVE, wolf, 0.8f, store, cb);
        SpellFx.sound(SFX_CALL, pos, cb);
        return new Active(pack, new Kit.Flyer(MODEL_HAWK, 1.0f, pos, 4.0, 2.0, store, cb));
    }

    private static final class Active extends BeastInstance {
        final Kit.Flyer hawk;
        Active(Kit.Pack pack, Kit.Flyer hawk) { super(pack, DURATION_MS, EVERY_MS, CAUSE, FX_HIT, SFX_HIT); this.hawk = hawk; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos != null) hawk.tick(pos, now, store);
            super.frame(caster, now, store, cb);
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (pack.present(0)) Kit.buff(caster, Kit.guard(20), REFRESH_SEC, store);
            if (pack.present(1)) Kit.buff(caster, Kit.HASTE, REFRESH_SEC, store);
            Kit.buff(caster, Kit.force(15), REFRESH_SEC, store);
            return super.pulse(caster, now, store, cb);
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { super.cleanup(cb); hawk.remove(cb); }

        @Override
        public void abort() { super.abort(); hawk.abort(); }
    }
}
