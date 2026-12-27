package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Rune de la Lame Eternelle (Combat, Unique ; Lame Eternelle) : 12 s ; chaque clic gauche lance une lame droit devant
 * (25 blocs, une toutes les 0,4 s, 10 au plus) qui traverse les ennemis : 70 a chacun.
 * Fiche de conception : scripts/runes/specs/Rune_LameEternelle.json
 */
public final class LameEternelle implements RuneSpell {

    private static final long DURATION_MS = 12_000, GAP_MS = 400;
    private static final int MAX_BLADES = 10;
    private static final double RANGE = 25, SPEED = 36, HIT_RADIUS = 1.0;
    private static final float DAMAGE = 70f;
    private static final String CAUSE = "Physical";

    private static final String CARRIER = "Projectile_Config_Gilgamesh_Sword";
    private static final String FX_READY = "Gilgamesh_Sword_Burst", FX_HIT = "Impact_Sword_Charged";
    private static final String SFX_THROW = "SFX_Ability_Wind_Strike_Slash", SFX_HIT = "SFX_Sword_T2_Impact";

    @Override public String id() { return "LameEternelle"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d c = Kit.chestOf(caster, store);
        if (c == null) return null;
        SpellFx.fx(FX_READY, c, 0.8f, store, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final List<Kit.Bolt> bolts = new ArrayList<>();
        int thrown;
        long lastThrow, last = System.currentTimeMillis();

        Active() { super(DURATION_MS + 1_500, 0); }

        @Override public boolean listensClicks() { return true; }

        @Override
        public void onClick(boolean left, Ref<EntityStore> target, Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            long now = System.currentTimeMillis();
            if (!left || thrown >= MAX_BLADES || now - lastThrow < GAP_MS || elapsed(now) > DURATION_MS) return;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            lastThrow = now;
            thrown++;
            Kit.Bolt b = new Kit.Bolt(CARRIER, new Vector3d(pos).add(0, 1.5, 0), SpellFx.lookDirection(caster, store), SPEED, RANGE, HIT_RADIUS, null);
            b.onHit = (e, _, s, c) -> { Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, s, c); return false; };
            bolts.add(b);
            SpellFx.sound(SFX_THROW, pos, cb);
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.2, (now - last) / 1000.0);
            last = now;
            boolean flying = false;
            for (Kit.Bolt b : bolts) if (!b.done) { b.step(caster, dt, store, cb); flying |= !b.done; }
            return !flying && (thrown >= MAX_BLADES || elapsed(now) > DURATION_MS);
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Kit.Bolt b : bolts) b.remove(cb); }

        @Override
        public void abort() { for (Kit.Bolt b : bolts) b.abort(); }
    }
}
