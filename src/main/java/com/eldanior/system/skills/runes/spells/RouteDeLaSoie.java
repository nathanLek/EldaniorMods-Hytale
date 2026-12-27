package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Route de la Soie (Air, Epic ; maison Silkroad) : route de vent large de 4 blocs sur 24 blocs devant le
 * lanceur pendant 8 s. Le lanceur et ses allies qui s'y trouvent gagnent une hate forte et 20 % de degats subis en
 * moins ; les ennemis dessus sont ralentis et subissent 30 degats toutes les 0,5 s.
 * Fiche de conception : scripts/runes/specs/Rune_RouteDeLaSoie.json
 */
public final class RouteDeLaSoie implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double LENGTH = 24, HALF_WIDTH = 2;
    private static final long DURATION_MS = 8_000, PULSE_MS = 500;
    private static final float DAMAGE = 30f, BUFF_SEC = 1.0f;
    private static final int GUARD = 20;
    private static final String CAUSE = "Wind";

    // ===== Assets =====
    private static final String FX_ROAD = "Fujin_Gust";
    private static final String SFX_CAST = "SFX_Ability_Wind_Strike_Slash", SFX_ROAD = "SFX_Emit_Wind_Gusts";

    @Override public String id() { return "RouteDeLaSoie"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d dir = SpellFx.lookDirection(caster, store);
        dir.y = 0;
        if (dir.lengthSquared() < 1e-6) dir.set(0, 0, 1);
        dir.normalize();
        SpellFx.sound(SFX_CAST, pos, cb);
        SpellFx.sound(SFX_ROAD, pos, cb);
        return new Active(new Vector3d(pos), dir);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d from, dir, to;
        int beat;
        Active(Vector3d from, Vector3d dir) {
            super(DURATION_MS, PULSE_MS);
            this.from = from; this.dir = dir; this.to = new Vector3d(from).add(new Vector3d(dir).mul(LENGTH));
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d mid = new Vector3d(from).lerp(to, 0.5);
            for (Ref<EntityStore> a : SpellFx.alliesAround(caster, mid, LENGTH / 2 + HALF_WIDTH + 1, store)) {
                Vector3d p = SpellFx.position(a, store);
                if (p == null || SpellFx.distanceToSegment(p, from, to) > HALF_WIDTH + 0.5 || Math.abs(p.y - from.y) > 4) continue;
                Kit.buff(a, Kit.HASTE_HARD, BUFF_SEC, cb);
                Kit.buff(a, Kit.guard(GUARD), BUFF_SEC, cb);
            }
            for (Ref<EntityStore> e : Kit.line(caster, from, dir, LENGTH, HALF_WIDTH, store)) {
                Kit.slow(e, BUFF_SEC, cb);
                SpellFx.damage(caster, e, CAUSE, DAMAGE, null, null, cb);
            }
            double off = (beat++ % 2) * 1.5;
            for (double t = off; t <= LENGTH; t += 3)
                SpellFx.fx(FX_ROAD, new Vector3d(from).add(new Vector3d(dir).mul(t)).add(0, 0.3, 0), 0.7f, store, cb);
            if (beat % 4 == 0) SpellFx.sound(SFX_ROAD, mid, cb);
            return false;
        }
    }
}
