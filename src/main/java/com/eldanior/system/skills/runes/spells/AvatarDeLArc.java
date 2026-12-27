package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Rune de l'Avatar de l'Arc (Combat, Legendaire ; Avatar de l'Arc) : 15 s de hate ; toutes les 0,5 s, une fleche guidee
 * part vers l'ennemi le plus proche (30 blocs) : 90.
 * Fiche de conception : scripts/runes/specs/Rune_AvatarDeLArc.json
 */
public final class AvatarDeLArc implements RuneSpell {

    private static final long DURATION_MS = 15_000, EVERY_MS = 500;
    private static final double RADIUS = 30, SPEED = 45, HIT_RADIUS = 0.9;
    private static final float DAMAGE = 90f;
    private static final String CAUSE = "Physical";

    private static final String CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_AURA = "Gilgamesh_Sword_Burst", FX_HIT = "Impact_Critical";
    private static final String SFX_SHOT = "SFX_Bow_T2_Shoot";

    @Override public String id() { return "AvatarDeLArc"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d c = Kit.chestOf(caster, store);
        if (c == null) return null;
        Kit.buff(caster, Kit.HASTE, DURATION_MS / 1000f, cb);
        SpellFx.fx(FX_AURA, c, 1.0f, store, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final List<Kit.Bolt> bolts = new ArrayList<>();
        long last = System.currentTimeMillis();
        Active() { super(DURATION_MS + 1_500, EVERY_MS); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.2, (now - last) / 1000.0);
            last = now;
            bolts.removeIf(b -> b.done);
            boolean flying = Kit.stepAll(bolts, caster, dt, store, cb);
            return !flying && elapsed(now) > DURATION_MS;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (elapsed(now) > DURATION_MS) return false;
            Vector3d pos = SpellFx.position(caster, store);
            Ref<EntityStore> t = Kit.nearest(caster, Kit.chest(pos), RADIUS, null, store);
            Vector3d c = Kit.chestOf(t, store);
            if (c == null) return false;
            Vector3d from = new Vector3d(pos).add(0, 1.8, 0);
            Kit.Bolt b = new Kit.Bolt(CARRIER, from, new Vector3d(c).sub(from).add(0, 1, 0), SPEED, RADIUS + 8, HIT_RADIUS, null);
            b.homing = t;
            b.onHit = (e, _, s, cc) -> { Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, null, s, cc); return true; };
            bolts.add(b);
            SpellFx.sound(SFX_SHOT, pos, cb);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Kit.Bolt b : bolts) b.remove(cb); }

        @Override
        public void abort() { for (Kit.Bolt b : bolts) b.abort(); }
    }
}
