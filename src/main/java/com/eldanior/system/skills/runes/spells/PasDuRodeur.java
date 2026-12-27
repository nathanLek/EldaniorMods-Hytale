package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Pas du Rodeur (Combat, Common ; Rodeur) : 4 s invisible, les monstres a 15 blocs perdent la trace du lanceur ;
 * le premier coup rompt le camouflage et inflige 40 de plus.
 * Fiche de conception : scripts/runes/specs/Rune_PasDuRodeur.json
 */
public final class PasDuRodeur implements RuneSpell {

    private static final long DURATION_MS = 4_000;
    private static final double LOSE_RADIUS = 15;
    private static final float BONUS = 40f;
    private static final String CAUSE = "Physical";

    private static final String FX_FADE = "Divine_Smoke_Short", FX_HIT = "Impact_Critical";
    private static final String SFX_FADE = "SFX_Leaves_Break";

    @Override public String id() { return "PasDuRodeur"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.buff(caster, Kit.INVIS, DURATION_MS / 1000f, cb);
        for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), LOSE_RADIUS, store)) Kit.lose(e, caster, DURATION_MS / 1000.0, store);
        SpellFx.fx(FX_FADE, Kit.chest(pos), 0.8f, store, cb);
        SpellFx.sound(SFX_FADE, pos, cb);
        return new Active(caster);
    }

    private static final class Active extends Kit.Window {
        final Ref<EntityStore> owner;
        Active(Ref<EntityStore> owner) { super(DURATION_MS, 0); this.owner = owner; }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Kit.echo(caster, target, CAUSE, BONUS, cb);
            Vector3d c = Kit.chestOf(target, store);
            if (c != null) SpellFx.fx(FX_HIT, c, 0.9f, store, cb);
            return true;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { Kit.unbuff(owner, Kit.INVIS, cb); }
    }
}
