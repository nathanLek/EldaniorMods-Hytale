package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Fleche de Translocation (Espace, Rare ; Arc Mystique) : fleche runique (30 blocs) ; le lanceur est teleporte
 * la ou elle s'arrete (mur, portee ou ennemi : 90 et apparition a cote de lui).
 * Fiche de conception : scripts/runes/specs/Rune_FlecheTranslocation.json
 */
public final class FlecheTranslocation implements RuneSpell {

    private static final double RANGE = 30, SPEED = 45, HIT_RADIUS = 0.9;
    private static final float DAMAGE = 90f;
    private static final String CAUSE = "Elemental";

    private static final String CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_TRAIL = "Telekinesie_Aura", FX_ARRIVE = "Chronos_Burst";
    private static final String SFX_ARRIVE = "SFX_Portal_Neutral_Open";

    @Override public String id() { return "FlecheTranslocation"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d look = SpellFx.lookDirection(caster, store);
        Kit.Bolt b = new Kit.Bolt(CARRIER, new Vector3d(pos).add(0, 1.5, 0), look, SPEED, RANGE, HIT_RADIUS, FX_TRAIL);
        b.onHit = (e, _, s, c) -> { Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_ARRIVE, null, s, c); return true; };
        b.onEnd = (at, s, c) -> {
            Vector3d back = new Vector3d(look).normalize().mul(-1.2);
            Vector3d to = SpellFx.ground(SpellFx.world(s), new Vector3d(at).add(back));
            if (to == null || Kit.solid(SpellFx.world(s), new Vector3d(to).add(0, 0.2, 0))) to = new Vector3d(at).add(back);
            SpellFx.fx(FX_ARRIVE, Kit.chest(to), 0.8f, s, c);
            SpellFx.sound(SFX_ARRIVE, to, c);
            Kit.blink(caster, to, null, s, c);
        };
        return new Kit.Volley(3_000).add(b, 0);
    }
}
