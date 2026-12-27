package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Tir du Jugement (Lumiere, Epic ; Sniper Divin) : 1 s de visee (lanceur entrave), puis rayon de lumiere sur 60
 * blocs (arrete par le premier mur) : 400 a chaque ennemi sur la ligne.
 * Fiche de conception : scripts/runes/specs/Rune_TirDuJugement.json
 */
public final class TirDuJugement implements RuneSpell {

    private static final long AIM_MS = 1_000;
    private static final double RANGE = 60, WIDTH = 1.2;
    private static final float DAMAGE = 400f;
    private static final String CAUSE = "Elemental";

    private static final String FX_AIM = "Eldanior_Pas_Celeste", FX_BEAM = "Bifrost_Divine", FX_HIT = "Bifrost_Pillar";
    private static final String SFX_AIM = "SFX_Ability_Wind_Strike_Imbue", SFX_SHOT = "SFX_Ability_Charged_Shot_Crack";

    @Override public String id() { return "TirDuJugement"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.buff(caster, Kit.SLOW_HARD, AIM_MS / 1000f, cb);
        SpellFx.fx(FX_AIM, pos, 0.8f, store, cb);
        SpellFx.sound(SFX_AIM, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        Active() { super(AIM_MS, 0); }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            Vector3d from = new Vector3d(pos).add(0, 1.5, 0), dir = SpellFx.lookDirection(caster, store);
            var world = SpellFx.world(store);
            double len = 0;
            while (len < RANGE && !Kit.solid(world, new Vector3d(from).add(new Vector3d(dir).mul(len + 0.5)))) len += 0.5;
            Vector3d to = new Vector3d(from).add(new Vector3d(dir).mul(len));
            Kit.trail(FX_BEAM, from, to, 1.5, 0.6f, store, cb);
            SpellFx.sound(SFX_SHOT, pos, cb);
            for (Ref<EntityStore> e : Kit.line(caster, from, dir, len, WIDTH, store)) Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, null, store, cb);
            Kit.unbuff(caster, Kit.SLOW_HARD, cb);
        }
    }
}
