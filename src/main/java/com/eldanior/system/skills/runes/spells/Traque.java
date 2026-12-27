package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Traque (Combat, Rare ; Traqueur) : 12 s de traque de l'ennemi vise (30 blocs) : les coups du lanceur sur lui
 * +25 % (echo), et hate tant qu'il est a moins de 20 blocs. Fin si la proie meurt.
 * Fiche de conception : scripts/runes/specs/Rune_Traque.json
 */
public final class Traque implements RuneSpell {

    private static final double RANGE = 30, HASTE_RANGE = 20;
    private static final long DURATION_MS = 12_000, EVERY_MS = 500;
    private static final float BONUS = 0.25f;
    private static final String CAUSE = "Physical";

    private static final String FX_MARK = "Critical_Hit_Blood";
    private static final String SFX_MARK = "SFX_Wolf_Alerted";

    @Override public String id() { return "Traque"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d c = Kit.chestOf(t, store);
        if (c == null) return null;
        SpellFx.fx(FX_MARK, c, 0.8f, store, cb);
        SpellFx.sound(SFX_MARK, c, cb);
        return new Active(t);
    }

    private static final class Active extends Kit.Window {
        final Ref<EntityStore> prey;
        int n;
        Active(Ref<EntityStore> prey) { super(DURATION_MS, EVERY_MS); this.prey = prey; }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (target.equals(prey)) Kit.echo(caster, prey, CAUSE, amount * BONUS, cb);
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!Kit.alive(prey, store)) return true;
            Vector3d me = SpellFx.position(caster, store), p = SpellFx.position(prey, store);
            if (me != null && p != null && me.distance(p) <= HASTE_RANGE) Kit.buff(caster, Kit.HASTE, 0.8f, cb);
            if (n++ % 2 == 0 && p != null) SpellFx.fx(FX_MARK, Kit.chest(p).add(0, 1.2, 0), 0.4f, store, cb);
            return false;
        }
    }
}
