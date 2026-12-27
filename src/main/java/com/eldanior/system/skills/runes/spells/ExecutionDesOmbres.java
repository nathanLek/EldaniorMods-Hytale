package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.List;

/**
 * Rune de l'Execution des Ombres (Tenebres, Legendaire ; Empereur des Ombres) : les ennemis a 15 blocs sont marques ;
 * 1,5 s plus tard les ombres frappent : 900 a chacun, executes (degats = PV max) sous 25 % de PV.
 * Fiche de conception : scripts/runes/specs/Rune_ExecutionDesOmbres.json
 */
public final class ExecutionDesOmbres implements RuneSpell {

    private static final double RADIUS = 15;
    private static final long DELAY_MS = 1_500;
    private static final float DAMAGE = 900f, EXECUTE_HP = 0.25f;
    private static final String CAUSE = "Elemental";

    private static final String FX_MARK = "Nyx_Mist", FX_SHADOW = "Chronos_Afterimage", FX_STRIKE = "Nyx_Void";
    private static final String SFX_MARK = "SFX_Portal_Void", SFX_STRIKE = "SFX_Dragon_Void_Finale_Roar";

    @Override public String id() { return "ExecutionDesOmbres"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> marked = Kit.sphere(caster, Kit.chest(pos), RADIUS, store);
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3;
            SpellFx.fx(FX_SHADOW, Kit.chest(pos).add(Math.cos(a) * 1.5, 0, Math.sin(a) * 1.5), 0.9f, store, cb);
        }
        for (Ref<EntityStore> e : marked) {
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) SpellFx.fx(FX_MARK, c.add(0, 1.2, 0), 0.8f, store, cb);
        }
        SpellFx.sound(SFX_MARK, pos, cb);
        return marked.isEmpty() ? null : new Active(marked);
    }

    private static final class Active extends Kit.Timed {
        final List<Ref<EntityStore>> marked;
        Active(List<Ref<EntityStore>> marked) { super(DELAY_MS, 0); this.marked = marked; }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            SpellFx.sound2dNear(SFX_STRIKE, pos, 30, store);
            for (Ref<EntityStore> e : marked) {
                if (!Kit.alive(e, store)) continue;
                Vector3d c = Kit.chestOf(e, store);
                float d = Kit.hpFrac(e, store) < EXECUTE_HP ? Kit.maxHp(e, store) : DAMAGE;
                Kit.hit(caster, e, CAUSE, (d > DAMAGE ? Degats.effet(d) : d), null, FX_STRIKE, null, store, cb);
                if (c != null) SpellFx.fx(FX_SHADOW, c, 1.0f, store, cb);
            }
        }
    }
}
