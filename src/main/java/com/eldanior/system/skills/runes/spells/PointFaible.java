package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Point Faible (Combat, Rare ; Espion) : l'ennemi vise (20 blocs) subit +25 % de degats de toutes les sources
 * pendant 6 s ; le prochain coup du lanceur sur lui inflige 80 de plus.
 * Fiche de conception : scripts/runes/specs/Rune_PointFaible.json
 */
public final class PointFaible implements RuneSpell {

    private static final double RANGE = 20;
    private static final float EXPOSE = 1.25f, BONUS = 80f;
    private static final long DURATION_MS = 6_000, EVERY_MS = 1_000;
    private static final String CAUSE = "Physical";

    private static final String FX_MARK = "Impact_Critical", FX_BONUS = "Critical_Hit_Blood";
    private static final String SFX_MARK = "SFX_Ability_Charged_Shot_Crack";

    @Override public String id() { return "PointFaible"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d c = Kit.chestOf(t, store);
        if (c == null) return null;
        RuneSpellRuntime.expose(t, EXPOSE, System.currentTimeMillis() + DURATION_MS);
        SpellFx.fx(FX_MARK, c, 0.8f, store, cb);
        SpellFx.sound(SFX_MARK, c, cb);
        return new Active(t);
    }

    private static final class Active extends Kit.Window {
        final Ref<EntityStore> mark;
        boolean used;
        Active(Ref<EntityStore> mark) { super(DURATION_MS, EVERY_MS); this.mark = mark; }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (used || !target.equals(mark)) return false;
            used = true;
            Kit.echo(caster, mark, CAUSE, BONUS, cb);
            Vector3d c = Kit.chestOf(mark, store);
            if (c != null) SpellFx.fx(FX_BONUS, c, 1.0f, store, cb);
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!Kit.alive(mark, store)) return true;
            Vector3d c = Kit.chestOf(mark, store);
            if (c != null) SpellFx.fx(FX_MARK, c, 0.4f, store, cb);
            return false;
        }
    }
}
