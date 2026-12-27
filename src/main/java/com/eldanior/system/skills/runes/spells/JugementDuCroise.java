package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Jugement du Croise (Lumiere, Epic ; Croise) : bond jusqu'au point vise (12 blocs, vitesse entretenue sur une
 * trajectoire en cloche), puis frappe au sol : 320 a 4 blocs (480 morts-vivants) ; sol consacre 6 s (ennemis 15 toutes
 * les 0,5 s, allies +1 % de PV toutes les 0,5 s).
 * Fiche de conception : scripts/runes/specs/Rune_JugementDuCroise.json
 */
public final class JugementDuCroise implements RuneSpell {

    private static final double RANGE = 12, RADIUS = 4;
    private static final long LEAP_MS = 700, ZONE_MS = 6_000, EVERY_MS = 500;
    private static final float DAMAGE = 320f, UNDEAD_DAMAGE = 480f, ZONE_DAMAGE = 15f, ZONE_HEAL = 0.01f;
    private static final double LIFT = 9, GRAVITY = 26;
    private static final String CAUSE = "Elemental";

    private static final String FX_LEAP = "Eldanior_Pas_Celeste", FX_SLAM = "Bifrost_Pillar", FX_WAVE = "Chaos_Shockwave", FX_ZONE = "Bifrost_Divine";
    private static final String SFX_LEAP = "SFX_Light_Melee_T2_Lunge", SFX_SLAM = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "JugementDuCroise"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d to = Kit.aim(caster, store, RANGE);
        if (to == null || SpellFx.horizontalDistance(pos, to) > RANGE + 1) to = new Vector3d(pos).add(SpellFx.forward(caster, store).mul(RANGE));
        SpellFx.protectFromFall(caster, 3_000, store);
        SpellFx.fx(FX_LEAP, pos, 0.8f, store, cb);
        SpellFx.sound(SFX_LEAP, pos, cb);
        return new Active(pos, to);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d to, dir;
        final double hSpeed;
        Vector3d center;
        long landedAt;

        Active(Vector3d from, Vector3d to) {
            super(LEAP_MS + 600 + ZONE_MS, EVERY_MS);
            this.to = new Vector3d(to);
            Vector3d d = new Vector3d(to.x - from.x, 0, to.z - from.z);
            double len = d.length();
            this.dir = len < 1e-3 ? new Vector3d(0, 0, 1) : d.div(len);
            this.hSpeed = len / (LEAP_MS / 1000.0);
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (center != null) return now - landedAt > ZONE_MS;
            long t = elapsed(now);
            Vector3d pos = SpellFx.position(caster, store);
            boolean arrived = pos != null && SpellFx.horizontalDistance(pos, to) < 0.9;
            if ((t > 200 && Kit.onGround(caster, store)) || arrived || t > LEAP_MS + 600) {
                land(caster, now, store, cb);
                return false;
            }
            double vy = LIFT - GRAVITY * t / 1000.0;
            SpellFx.push(caster, new Vector3d(dir).mul(arrived ? 0 : hSpeed).add(0, vy, 0), false, cb);
            return false;
        }

        void land(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            center = pos == null ? new Vector3d(to) : pos;
            landedAt = now;
            SpellFx.push(caster, new Vector3d(0, -2, 0), false, cb);
            SpellFx.fx(FX_SLAM, center, 1.0f, store, cb);
            SpellFx.fx(FX_WAVE, center, 1.0f, store, cb);
            SpellFx.sound(SFX_SLAM, center, cb);
            SpellFx.shake(center, RADIUS * 3, "Impact_Strong", store);
            for (Ref<EntityStore> e : Kit.sphere(caster, center, RADIUS, store)) {
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, CAUSE, Degats.rapport(SpellFx.isUndead(e, store) ? UNDEAD_DAMAGE : DAMAGE, DAMAGE), p == null ? null : Kit.away(center, p, 5, 5), FX_ZONE, null, store, cb);
            }
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (center == null || now - landedAt < EVERY_MS) return false;
            Kit.ring(FX_ZONE, center, RADIUS, 8, 0.5f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, center, RADIUS, store)) Kit.hit(caster, e, CAUSE, Degats.effet(ZONE_DAMAGE), null, null, null, store, cb);
            for (Ref<EntityStore> a : SpellFx.alliesAround(caster, center, RADIUS, store)) Kit.healPct(a, ZONE_HEAL, store);
            return false;
        }
    }
}
