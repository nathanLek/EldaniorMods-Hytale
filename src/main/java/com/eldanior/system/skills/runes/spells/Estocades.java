package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune des Estocades (Combat, Rare ; Bretteur) : cinq estocades toutes les 0,15 s sur l'ennemi devant (4 blocs),
 * 32 chacune ; la derniere l'expose (+15 % de degats subis de toutes les sources pendant 5 s).
 * Fiche de conception : scripts/runes/specs/Rune_Estocades.json
 */
public final class Estocades implements RuneSpell {

    private static final double RANGE = 4, KEEP_RANGE = 6;
    private static final int HITS = 5;
    private static final float DAMAGE = 32f, EXPOSE = 1.15f;
    private static final long EVERY_MS = 150, EXPOSE_MS = 5_000;
    private static final String CAUSE = "Physical";

    private static final String FX_STAB = "Impact_Dagger_Slash", FX_OPEN = "Impact_Critical";
    private static final String SFX_STAB = "SFX_Daggers_T2_Stab_Impact", SFX_OPEN = "SFX_Sword_T2_Impact";

    @Override public String id() { return "Estocades"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        return t == null ? null : new Active(t);
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> target;
        int n;
        Active(Ref<EntityStore> target) { super(EVERY_MS * HITS + 100, EVERY_MS); this.target = target; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d me = SpellFx.position(caster, store), tp = SpellFx.position(target, store);
            if (!Kit.alive(target, store) || me == null || tp == null || me.distance(tp) > KEEP_RANGE) return true;
            boolean last = ++n >= HITS;
            Kit.hit(caster, target, CAUSE, DAMAGE, null, last ? FX_OPEN : FX_STAB, last ? SFX_OPEN : SFX_STAB, store, cb);
            if (last) RuneSpellRuntime.expose(target, EXPOSE, now + EXPOSE_MS);
            return last;
        }
    }
}
