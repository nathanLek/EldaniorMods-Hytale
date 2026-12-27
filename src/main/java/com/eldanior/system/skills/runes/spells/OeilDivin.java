package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Oeil Divin (Lumiere, Epic ; Oracle Divin) : 10 s, un oeil au-dessus du lanceur : les ennemis a 25 blocs
 * subissent 20 % de degats en plus (RuneSpellRuntime.expose, renouvele toutes les 0,5 s) ; toutes les 2 s, un rayon sur
 * l'ennemi le plus proche : 80 et aveugle 1 s.
 * Fiche de conception : scripts/runes/specs/Rune_OeilDivin.json
 */
public final class OeilDivin implements RuneSpell {

    private static final double RANGE = 25, EYE_HEIGHT = 3.2;
    private static final long DURATION_MS = 10_000, EVERY_MS = 500, EXPOSE_MS = 900;
    private static final int RAY_EVERY = 4;
    private static final float VULN = 1.2f, DAMAGE = 80f, BLIND_SEC = 1f;
    private static final String CAUSE = "Elemental";
    private static final String FX_EYE = "Bifrost_Divine", FX_RAY = "Chronos_Gold", FX_HIT = "Apollo_Heal_Pulse";
    private static final String SFX_OPEN = "SFX_Divine_Respawn", SFX_RAY = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "OeilDivin"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_EYE, new Vector3d(pos).add(0, EYE_HEIGHT, 0), 1.2f, store, cb);
        SpellFx.sound(SFX_OPEN, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int n;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            Vector3d eye = new Vector3d(pos).add(0, EYE_HEIGHT, 0);
            SpellFx.fx(FX_EYE, eye, 0.7f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, pos, RANGE, store)) RuneSpellRuntime.expose(e, VULN, now + EXPOSE_MS);
            if (n++ % RAY_EVERY != 0) return false;
            Ref<EntityStore> t = Kit.nearest(caster, pos, RANGE, null, store);
            Vector3d c = t == null ? null : Kit.chestOf(t, store);
            if (c == null) return false;
            Kit.trail(FX_RAY, eye, c, 1.2, 0.5f, store, cb);
            Kit.hit(caster, t, CAUSE, DAMAGE, null, FX_HIT, SFX_RAY, store, cb);
            Statuts.apply(t, store, StatutType.AVEUGLE, BLIND_SEC, 1, caster);
            return false;
        }
    }
}
