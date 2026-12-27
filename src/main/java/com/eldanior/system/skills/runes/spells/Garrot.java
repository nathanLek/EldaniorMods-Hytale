package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Garrot (Combat, Common ; Sicaire) : le lanceur surgit derriere l'ennemi vise (6 blocs) : 50, immobilise 0,5 s,
 * puis saignement 3 s (5 toutes les 0,5 s).
 * Fiche de conception : scripts/runes/specs/Rune_Garrot.json
 */
public final class Garrot implements RuneSpell {

    private static final double RANGE = 6;
    private static final float DAMAGE = 50f, BLEED = 5f;
    private static final int BLEED_TICKS = 6;
    private static final long ROOT_MS = 500;
    private static final String CAUSE = "Physical";

    private static final String FX_GHOST = "Chronos_Afterimage", FX_BLEED = "Critical_Hit_Blood";
    private static final String SFX_GRAB = "SFX_Daggers_T1_Pounce";

    @Override public String id() { return "Garrot"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d tp = SpellFx.position(t, store);
        if (pos == null || tp == null) return null;
        SpellFx.fx(FX_GHOST, Kit.chest(pos), 0.8f, store, cb);
        Kit.blink(caster, Kit.behind(pos, tp, 1.0, SpellFx.world(store)), Kit.chest(tp), store, cb);
        SpellFx.sound(SFX_GRAB, tp, cb);
        Kit.hit(caster, t, CAUSE, DAMAGE, null, FX_BLEED, null, store, cb);
        Kit.root(t, ROOT_MS, store, cb);
        Kit.Dots dots = new Kit.Dots();
        dots.add(t, BLEED, BLEED_TICKS, CAUSE, FX_BLEED);
        return new Kit.DotOnly(dots);
    }
}
