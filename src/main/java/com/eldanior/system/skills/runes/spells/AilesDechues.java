package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune des Ailes Dechues (Tenebres, Epic ; Ange Dechu) : envol de 10 blocs (0,45 s) puis plongeon sur le point vise au
 * lancement (20 blocs) ; a l'atterrissage : 380 a 4 blocs, ennemis aveugles (statut) et ralentis 3 s.
 * Fiche de conception : scripts/runes/specs/Rune_AilesDechues.json
 */
public final class AilesDechues implements RuneSpell {

    private static final double RANGE = 20, RADIUS = 4, RISE_SPEED = 20, DIVE_SPEED = 30;
    private static final long RISE_MS = 450, MAX_MS = 2_500;
    private static final float DAMAGE = 380f, DEBUFF_SEC = 3f;
    private static final String CAUSE = "Elemental";

    private static final String FX_WINGS = "Nyx_Mist", FX_IMPACT = "Nyx_Void", FX_WAVE = "Chaos_Shockwave";
    private static final String SFX_RISE = "SFX_Light_Melee_T2_Lunge", SFX_IMPACT = "SFX_Golem_Earth_Slam_Impact";

    @Override public String id() { return "AilesDechues"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d to = Kit.aim(caster, store, RANGE);
        if (to == null) to = new Vector3d(pos).add(SpellFx.forward(caster, store).mul(8));
        SpellFx.protectFromFall(caster, MAX_MS + 1_500, store);
        SpellFx.fx(FX_WINGS, Kit.chest(pos), 1.2f, store, cb);
        SpellFx.sound(SFX_RISE, pos, cb);
        return new Active(to);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d to;
        long lastFx;
        Active(Vector3d to) { super(MAX_MS, 0); this.to = to; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            long t = elapsed(now);
            if (now - lastFx > 100) { lastFx = now; SpellFx.fx(FX_WINGS, Kit.chest(pos), 0.6f, store, cb); }
            if (t < RISE_MS) { SpellFx.push(caster, new Vector3d(0, RISE_SPEED, 0), false, cb); return false; }
            Vector3d d = new Vector3d(to).sub(pos);
            if (d.length() < 1.5 || (t > RISE_MS + 200 && Kit.onGround(caster, store))) { land(caster, pos, store, cb); return true; }
            SpellFx.push(caster, d.normalize().mul(DIVE_SPEED), false, cb);
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos != null) land(caster, pos, store, cb);
        }

        void land(Ref<EntityStore> caster, Vector3d at, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.push(caster, new Vector3d(0, -1, 0), false, cb);
            SpellFx.fx(FX_IMPACT, at, 1.3f, store, cb);
            SpellFx.fx(FX_WAVE, at, 1.0f, store, cb);
            SpellFx.sound(SFX_IMPACT, at, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(at), RADIUS, store)) {
                Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                Kit.slow(e, DEBUFF_SEC, cb);
                Statuts.apply(e, store, StatutType.AVEUGLE, DEBUFF_SEC, 1, caster);
            }
        }
    }
}
