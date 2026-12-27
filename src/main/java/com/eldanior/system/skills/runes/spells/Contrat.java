package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Contrat (Combat, Common ; Mercenaire) : l'ennemi vise (20 blocs) est mis a prix 10 s ; le prochain coup du
 * lanceur sur lui inflige 60 de plus ; s'il meurt marque, 10 % des PV rendus et 3 s de hate.
 * Fiche de conception : scripts/runes/specs/Rune_Contrat.json
 */
public final class Contrat implements RuneSpell {

    private static final double RANGE = 20;
    private static final long DURATION_MS = 10_000, MARK_EVERY_MS = 1_000;
    private static final float BONUS = 60f, HEAL = 0.10f, HASTE_SEC = 3f;
    private static final String CAUSE = "Physical";

    private static final String FX_MARK = "Chronos_Gold", FX_BONUS = "Impact_Critical", FX_BOUNTY = "Gilgamesh_Sword_Burst";
    private static final String SFX_MARK = "SFX_Lever_Metal_On", SFX_BOUNTY = "SFX_Arcane_Workbench_Craft";

    @Override public String id() { return "Contrat"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d c = Kit.chestOf(t, store);
        if (c == null) return null;
        SpellFx.fx(FX_MARK, c.add(0, 1.3, 0), 1.0f, store, cb);
        SpellFx.sound(SFX_MARK, c, cb);
        return new Active(t);
    }

    private static final class Active extends Kit.Window {
        final Ref<EntityStore> mark;
        boolean used;
        Active(Ref<EntityStore> mark) { super(DURATION_MS, MARK_EVERY_MS); this.mark = mark; }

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
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            super.frame(caster, now, store, cb);
            if (Kit.alive(mark, store)) return false;
            Vector3d pos = SpellFx.position(caster, store);
            if (mark == null || !mark.isValid() || store.getComponent(mark, com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent.getComponentType()) != null) {
                Kit.healPct(caster, HEAL, store);
                Kit.buff(caster, Kit.HASTE, HASTE_SEC, cb);
                if (pos != null) { SpellFx.fx(FX_BOUNTY, Kit.chest(pos), 0.8f, store, cb); SpellFx.sound(SFX_BOUNTY, pos, cb); }
            }
            return true;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d c = Kit.chestOf(mark, store);
            if (c != null) SpellFx.fx(FX_MARK, c.add(0, 1.3, 0), 0.6f, store, cb);
            return false;
        }
    }
}
