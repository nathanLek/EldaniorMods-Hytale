package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;

/**
 * Rune du Coeur du Monde (Terre, Legendaire ; Coeur de la Nature) : invoque deux cerfs sacres (PNJ
 * Eldanior_Summon_Cerf_Sacre, 500 PV) pour 20 s ; battement toutes les 2 s : allies a 20 blocs +8 % de PV (+4 % a 6 blocs
 * d'un cerf), ennemis a 20 blocs 40 et enracines 1 s ; une fois, un coup mortel laisse le lanceur a 40 % de PV.
 * Fiche de conception : scripts/runes/specs/Rune_CoeurDuMonde.json
 */
public final class CoeurDuMonde implements RuneSpell {

    private static final double AURA = 20, NEAR_STAG = 6, HUNT = 20, RING = 2.5;
    private static final long DURATION_MS = 20_000, EVERY_MS = 2_000, ROOT_MS = 1_000;
    private static final float HP = 500f, HEAL = 0.08f, HEAL_NEAR = 0.04f, DAMAGE = 40f, SAVE_HP = 0.40f;
    private static final int STAGS = 2;
    private static final String CAUSE = "Earth";

    private static final String ROLE = "Eldanior_Summon_Cerf_Sacre";
    private static final String FX_ARRIVE = "Block_Break_Leaves", FX_BEAT = "Apollo_Heal_Pulse", FX_ROOT = "Block_Break_Dirt", FX_SAVE = "Apollo_Sacred_Ground",
            FX_GONE = "Block_Break_Leaves_Light", FX_HIT = "Impact_Sword_Basic";
    private static final String SFX_ARRIVE = "SFX_Spirit_Root_Spawn", SFX_BEAT = "SFX_Bramble_MoveIn", SFX_SAVE = "SFX_Divine_Respawn", SFX_HIT = "SFX_Sword_T2_Impact";

    @Override public String id() { return "CoeurDuMonde"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Vector3d fwd = SpellFx.forward(caster, store);
        if (pos == null) return null;
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        var world = SpellFx.world(store);
        long now = System.currentTimeMillis();
        Vector3d side = new Vector3d(-fwd.z, 0, fwd.x);
        for (int k = 0; k < STAGS; k++) {
            Vector3d at = new Vector3d(pos).add(new Vector3d(side).mul(k == 0 ? -RING : RING));
            pack.add(world, ROLE, at, new Vector3d(at).add(fwd), HP, null, 0f, 3.0, now);
            SpellFx.fx(FX_ARRIVE, at, 1.2f, store, cb);
        }
        SpellFx.sound(SFX_ARRIVE, pos, cb);
        return new Active(pack);
    }

    private static final class Active extends BeastInstance {
        boolean saved;
        Active(Kit.Pack pack) { super(pack, DURATION_MS, EVERY_MS, CAUSE, FX_HIT, SFX_HIT); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            super.frame(caster, now, store, cb);
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            SpellFx.fx(FX_BEAT, pos, 1.2f, store, cb);
            SpellFx.sound(SFX_BEAT, pos, cb);
            Vector3d[] stags = {pack.pos(0, store), pack.pos(1, store)};
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, AURA, store)) {
                float heal = HEAL;
                Vector3d p = SpellFx.position(al, store);
                for (Vector3d s : stags) if (s != null && p != null && p.distance(s) <= NEAR_STAG) { heal += HEAL_NEAR; break; }
                Kit.healPct(al, heal, store);
            }
            for (Ref<EntityStore> e : Kit.sphere(caster, pos, AURA, store)) {
                Vector3d p = SpellFx.position(e, store);
                if (p != null) SpellFx.fx(FX_ROOT, p, 0.7f, store, cb);
                Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                Kit.root(e, ROOT_MS, store, cb);
            }
            return false;
        }

        @Override
        public boolean preventOwnerDeath(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (saved || System.currentTimeMillis() - startAt >= DURATION_MS) return false;
            saved = true;
            try {
                EntityStatMap map = store.getComponent(caster, EntityStatMap.getComponentType());
                EntityStatValue hp = map != null ? map.get(DefaultEntityStatTypes.getHealth()) : null;
                if (hp != null) map.setStatValue(DefaultEntityStatTypes.getHealth(), Math.max(hp.get(), hp.getMax() * SAVE_HP));
            } catch (Exception e) {
                EldaniorLogger.error("CoeurDuMonde: sauvetage", e);
            }
            Vector3d p = SpellFx.position(caster, store);
            if (p != null) { SpellFx.fx(FX_SAVE, p, 1.2f, store, cb); SpellFx.sound(SFX_SAVE, p, cb); }
            return true;
        }
    }
}
