package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Rune des Lames Fantomes (Combat, Epic ; Lame Fantome) : six lames fantomes pendant 8 s ; toutes les 0,5 s, s'il reste
 * une lame et qu'un ennemi est a 12 blocs, elle fond sur le plus proche (projectile a tete chercheuse) : 80.
 * Fiche de conception : scripts/runes/specs/Rune_LamesFantomes.json
 */
public final class LamesFantomes implements RuneSpell {

    private static final long DURATION_MS = 8_000, EVERY_MS = 500;
    private static final int BLADES = 6;
    private static final double RANGE = 12, SPEED = 26, HIT_RADIUS = 1.0;
    private static final float DAMAGE = 80f;
    private static final String CAUSE = "Physical";

    private static final String CARRIER = "Projectile_Config_Gilgamesh_Katana";
    private static final String FX_HOVER = "Gilgamesh_Sword_Burst", FX_HIT = "Impact_Sword_Charged";
    private static final String SFX_LAUNCH = "SFX_Ability_Wind_Strike_Slash", SFX_HIT = "SFX_Sword_T2_Impact";

    @Override public String id() { return "LamesFantomes"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d c = Kit.chestOf(caster, store);
        if (c == null) return null;
        SpellFx.fx(FX_HOVER, c, 0.8f, store, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final List<Kit.Bolt> bolts = new ArrayList<>();
        int left = BLADES;
        long last = System.currentTimeMillis();

        Active() { super(DURATION_MS + 1_000, EVERY_MS); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.2, (now - last) / 1000.0);
            last = now;
            boolean flying = false;
            for (Kit.Bolt b : bolts) if (!b.done) { b.step(caster, dt, store, cb); flying |= !b.done; }
            return left == 0 && !flying;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (left == 0 || elapsed(now) > DURATION_MS) return false;
            Vector3d pos = SpellFx.position(caster, store);
            Ref<EntityStore> t = Kit.nearest(caster, Kit.chest(pos), RANGE, null, store);
            Vector3d tc = Kit.chestOf(t, store);
            double a = left * Math.PI / 3;
            Vector3d from = new Vector3d(pos).add(Math.cos(a) * 1.2, 2.2, Math.sin(a) * 1.2);
            if (tc == null) { SpellFx.fx(FX_HOVER, from, 0.3f, store, cb); return false; }
            left--;
            Kit.Bolt b = new Kit.Bolt(CARRIER, from, new Vector3d(tc).sub(from), SPEED, RANGE + 6, HIT_RADIUS, null);
            b.homing = t;
            b.stopAtWalls = false;
            b.onHit = (e, _, s, c) -> { Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, s, c); return true; };
            bolts.add(b);
            SpellFx.sound(SFX_LAUNCH, from, cb);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Kit.Bolt b : bolts) b.remove(cb); }

        @Override
        public void abort() { for (Kit.Bolt b : bolts) b.abort(); }
    }
}
