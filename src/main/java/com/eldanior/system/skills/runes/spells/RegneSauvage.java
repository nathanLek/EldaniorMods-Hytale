package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune du Regne Sauvage (Air, Legendaire ; Empereur Sauvage) : invoque pour 25 s un ours, un crocodile et un tigre
 * (500 PV) et un faucon : 90 par coup chaque seconde ; l'ours etourdit 1 s un coup sur trois, le crocodile immobilise 1 s,
 * le faucon pique toutes les 3 s (90, aveugle 2 s).
 * Fiche de conception : scripts/runes/specs/Rune_RegneSauvage.json
 */
public final class RegneSauvage implements RuneSpell {

    private static final double HUNT = 25, RING = 2.5, HAWK_REACH = 20;
    private static final long DURATION_MS = 25_000, EVERY_MS = 1_000, HAWK_EVERY_MS = 3_000, STUN_MS = 1_000, ROOT_MS = 1_000;
    private static final float HP = 500f, HIT = 90f, BLIND_SEC = 2f;
    private static final int BEAR = 0, CROC = 1;
    private static final String CAUSE = "Physical";

    private static final String[] ROLES = {"Eldanior_Summon_Ours", "Eldanior_Summon_Crocodile", "Eldanior_Summon_Tigre"};
    private static final String MODEL_HAWK = "Hawk";
    private static final String FX_CALL = "Fujin_Gust", FX_ARRIVE = "Gaia_Dust_Burst", FX_GONE = "Divine_Smoke_Short", FX_HIT = "Critical_Hit_Blood",
            FX_FEATHER = "Block_Break_Leaves_Light";
    private static final String SFX_CALL = "SFX_Bear_Voidtaken_Charge_Roar", SFX_HIT = "SFX_Daggers_T2_Slash_Impact";

    @Override public String id() { return "RegneSauvage"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_CALL, pos, 1.2f, store, cb);
        SpellFx.sound(SFX_CALL, pos, cb);
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        var world = SpellFx.world(store);
        long now = System.currentTimeMillis();
        for (int k = 0; k < ROLES.length; k++) {
            double a = k * Math.PI * 2 / ROLES.length;
            Vector3d at = new Vector3d(pos).add(Math.cos(a) * RING, 0, Math.sin(a) * RING);
            pack.add(world, ROLES[k], at, new Vector3d(at).add(Math.cos(a), 0, Math.sin(a)), HP, null, HIT, k == BEAR ? 3.0 : 2.5, now);
            SpellFx.fx(FX_ARRIVE, at, 1.0f, store, cb);
        }
        return new Active(pack, new Kit.Flyer(MODEL_HAWK, 1.2f, pos, 5.0, 3.0, store, cb));
    }

    private static final class Active extends BeastInstance {
        final Kit.Flyer hawk;
        int bearHits;
        long lastDive;
        Active(Kit.Pack pack, Kit.Flyer hawk) { super(pack, DURATION_MS, EVERY_MS, CAUSE, FX_HIT, SFX_HIT); this.hawk = hawk; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            Ref<EntityStore> t = hawk.tick(pos, now, store);
            if (t != null && Kit.alive(t, store)) {
                Kit.hit(caster, t, CAUSE, HIT, null, FX_HIT, SFX_HIT, store, cb);
                Vector3d c = Kit.chestOf(t, store);
                if (c != null) SpellFx.fx(FX_FEATHER, c, 0.7f, store, cb);
                Statuts.apply(t, store, StatutType.AVEUGLE, BLIND_SEC, 1, caster);
            }
            if (now - lastDive >= HAWK_EVERY_MS && hawk.dive(Kit.nearest(caster, pos, HAWK_REACH, java.util.Set.of(), store), now)) lastDive = now;
            super.frame(caster, now, store, cb);
            return false;
        }

        @Override
        void onStrike(Ref<EntityStore> caster, int beast, Ref<EntityStore> target, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (beast == BEAR && ++bearHits % 3 == 0) Kit.stun(target, STUN_MS, store, cb);
            if (beast == CROC) Kit.root(target, ROOT_MS, store, cb);
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { super.cleanup(cb); hawk.remove(cb); }

        @Override
        public void abort() { super.abort(); hawk.abort(); }
    }
}
