package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Fleche des Anciens (Terre, Unique ; Arc Ancien) : fleche de pierre (40 blocs) qui traverse les ennemis (250
 * a chacun) ; la ou elle s'arrete, eruption : 400 a 5 blocs, etourdis 1,5 s.
 * Fiche de conception : scripts/runes/specs/Rune_FlecheDesAnciens.json
 */
public final class FlecheDesAnciens implements RuneSpell {

    private static final double RANGE = 40, SPEED = 38, HIT_RADIUS = 1.1, BLAST = 5;
    private static final float DAMAGE = 250f, BLAST_DAMAGE = 400f;
    private static final long STUN_MS = 1_500;
    private static final String CAUSE = "Earth";

    private static final String CARRIER = "Projectile_Config_Chaos_Debris";
    private static final String FX_TRAIL = "Block_Break_Dust", FX_BLAST = "Gaia_Dust_Burst", FX_WAVE = "Chaos_Shockwave";
    private static final String SFX_BLAST = "SFX_Golem_Earth_Slam_Impact", SFX_HIT = "SFX_Golem_Earth_Swing_Impact";

    @Override public String id() { return "FlecheDesAnciens"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.Bolt b = new Kit.Bolt(CARRIER, new Vector3d(pos).add(0, 1.5, 0), SpellFx.lookDirection(caster, store), SPEED, RANGE, HIT_RADIUS, FX_TRAIL);
        b.onHit = (e, _, s, c) -> { Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_BLAST, SFX_HIT, s, c); return false; };
        b.onEnd = (at, s, c) -> {
            SpellFx.fx(FX_BLAST, at, 1.2f, s, c);
            SpellFx.fx(FX_WAVE, at, 1.2f, s, c);
            SpellFx.sound(SFX_BLAST, at, c);
            SpellFx.shake(at, 20, "Impact_Strong", s);
            for (Ref<EntityStore> e : Kit.sphere(caster, at, BLAST, s)) {
                Kit.hit(caster, e, CAUSE, Degats.zone(BLAST_DAMAGE), new Vector3d(0, 7, 0), null, null, s, c);
                Kit.stun(e, STUN_MS, s, c);
            }
        };
        return new Kit.Volley(4_000).add(b, 0);
    }
}
