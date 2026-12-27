package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Iaijutsu (Combat, Rare ; Samourai) : 0,6 s de concentration (lanceur entrave), puis degainage : ruee de 6
 * blocs (teleportation au bout du trajet libre) ; chaque ennemi traverse subit 160, 240 s'il a plus de 80 % de ses PV.
 * Fiche de conception : scripts/runes/specs/Rune_Iaijutsu.json
 */
public final class Iaijutsu implements RuneSpell {

    private static final long FOCUS_MS = 600;
    private static final double DASH = 6, WIDTH = 1.4;
    private static final float DAMAGE = 160f, FRESH_DAMAGE = 240f, FRESH_HP = 0.8f;
    private static final String CAUSE = "Physical";

    private static final String FX_FOCUS = "Eldanior_Pas_Celeste", FX_CUT = "Chronos_Afterimage", FX_HIT = "Impact_Sword_Charged";
    private static final String SFX_FOCUS = "SFX_Ability_Wind_Strike_Imbue", SFX_DRAW = "SFX_Ability_Wind_Strike_Slash";

    @Override public String id() { return "Iaijutsu"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.buff(caster, Kit.SLOW_HARD, FOCUS_MS / 1000f, cb);
        SpellFx.fx(FX_FOCUS, pos, 0.7f, store, cb);
        SpellFx.sound(SFX_FOCUS, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        Active() { super(FOCUS_MS, 0); }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            Vector3d fwd = SpellFx.forward(caster, store);
            Vector3d to = Kit.freeAlong(SpellFx.world(store), pos, fwd, DASH);
            double len = Math.max(1, SpellFx.horizontalDistance(pos, to));
            for (Ref<EntityStore> e : Kit.line(caster, Kit.chest(pos), fwd, len + 0.8, WIDTH, store)) {
                float d = Kit.hpFrac(e, store) > FRESH_HP ? FRESH_DAMAGE : DAMAGE;
                Kit.hit(caster, e, CAUSE, Degats.rapport(d, DAMAGE), null, FX_HIT, null, store, cb);
            }
            Kit.trail(FX_CUT, Kit.chest(pos), Kit.chest(to), 1.0, 0.7f, store, cb);
            Kit.unbuff(caster, Kit.SLOW_HARD, cb);
            Kit.blink(caster, to, Kit.chest(to).add(fwd), store, cb);
            SpellFx.sound(SFX_DRAW, to, cb);
        }
    }
}
