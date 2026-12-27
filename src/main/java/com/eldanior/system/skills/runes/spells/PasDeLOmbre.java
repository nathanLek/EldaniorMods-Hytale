package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Pas de l'Ombre (Tenebres, Rare ; Ombre Furtive) : teleportation dans le dos de l'ennemi vise (15 blocs) :
 * 160 d'ombre, ralenti 2 s ; le lanceur reste invisible 1 s.
 * Fiche de conception : scripts/runes/specs/Rune_PasDeLOmbre.json
 */
public final class PasDeLOmbre implements RuneSpell {

    private static final double RANGE = 15;
    private static final float DAMAGE = 160f, SLOW_SEC = 2f, INVIS_SEC = 1f;
    private static final String CAUSE = "Elemental";

    private static final String FX_SHADOW = "Nyx_Mist", FX_HIT = "Nyx_Chain_Burst";
    private static final String SFX_STEP = "SFX_Portal_Void";

    @Override public String id() { return "PasDeLOmbre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d tp = SpellFx.position(t, store);
        if (pos == null || tp == null) return null;
        SpellFx.fx(FX_SHADOW, Kit.chest(pos), 0.8f, store, cb);
        Vector3d to = Kit.behind(pos, tp, 1.2, SpellFx.world(store));
        Kit.blink(caster, to, Kit.chest(tp), store, cb);
        SpellFx.fx(FX_SHADOW, Kit.chest(to), 0.8f, store, cb);
        SpellFx.sound(SFX_STEP, to, cb);
        Kit.hit(caster, t, CAUSE, DAMAGE, null, FX_HIT, null, store, cb);
        Kit.slow(t, SLOW_SEC, cb);
        Kit.buff(caster, Kit.INVIS, INVIS_SEC, cb);
        return null;
    }
}
