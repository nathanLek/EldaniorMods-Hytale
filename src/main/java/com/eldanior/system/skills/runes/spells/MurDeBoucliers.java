package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Mur de Boucliers (Combat, Common ; Fantassin) : garde levee 5 s, -30 % de degats subis (effet), et les coups
 * venus de face (cone de 120 degres) sont encore divises par deux.
 * Fiche de conception : scripts/runes/specs/Rune_MurDeBoucliers.json
 */
public final class MurDeBoucliers implements RuneSpell {

    private static final long DURATION_MS = 5_000;
    private static final int GUARD = 30;
    private static final double FRONT_COS = Math.cos(Math.toRadians(60));
    private static final float FRONT_MULT = 0.5f;

    private static final String FX_RAISE = "Gilgamesh_Sword_Burst", FX_BLOCK = "Impact_Sword_Charged";
    private static final String SFX_RAISE = "SFX_Shield_T2_Impact", SFX_BLOCK = "SFX_Shield_T1_Impact";

    @Override public String id() { return "MurDeBoucliers"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.buff(caster, Kit.guard(GUARD), DURATION_MS / 1000f, cb);
        SpellFx.fx(FX_RAISE, Kit.chest(pos), 0.8f, store, cb);
        SpellFx.sound(SFX_RAISE, pos, cb);
        return new Active(caster, store);
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> caster;
        final Store<EntityStore> store;
        volatile boolean blocked;

        Active(Ref<EntityStore> caster, Store<EntityStore> store) { super(DURATION_MS, 0); this.caster = caster; this.store = store; }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            if (attacker == null || !attacker.isValid()) return amount;
            Vector3d me = SpellFx.position(caster, store), them = SpellFx.position(attacker, store);
            if (me == null || them == null) return amount;
            Vector3d to = new Vector3d(them.x - me.x, 0, them.z - me.z);
            if (to.lengthSquared() < 1e-6 || to.normalize().dot(SpellFx.forward(caster, store)) < FRONT_COS) return amount;
            blocked = true;
            return amount * FRONT_MULT;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (blocked) {
                blocked = false;
                Vector3d pos = SpellFx.position(caster, store);
                if (pos != null) {
                    SpellFx.fx(FX_BLOCK, Kit.chest(pos).add(SpellFx.forward(caster, store)), 0.8f, store, cb);
                    SpellFx.sound(SFX_BLOCK, pos, cb);
                }
            }
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { Kit.unbuff(caster, Kit.guard(GUARD), cb); }
    }
}
