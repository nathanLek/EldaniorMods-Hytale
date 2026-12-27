package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Royaume d'Ombre (Tenebres, Epic ; Maitre de l'Ombre) : dome de 8 blocs, 8 s, au point du lanceur ; ennemis
 * dedans ralentis, sans trace du lanceur, 15 toutes les 0,5 s ; le lanceur dedans est invisible et +25 % (effets
 * rafraichis).
 * Fiche de conception : scripts/runes/specs/Rune_RoyaumeDOmbre.json
 */
public final class RoyaumeDOmbre implements RuneSpell {

    private static final long DURATION_MS = 8_000, EVERY_MS = 500;
    private static final double RADIUS = 8;
    private static final float DAMAGE = 15f;
    private static final int FORCE = 25;
    private static final String CAUSE = "Elemental";

    private static final String FX_DOME = "Nyx_Mist", FX_HIT = "Nyx_Chain_Burst", FX_OPEN = "Nyx_Void";
    private static final String SFX_OPEN = "SFX_Portal_Void";

    @Override public String id() { return "RoyaumeDOmbre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_OPEN, Kit.chest(pos), 1.5f, store, cb);
        SpellFx.sound(SFX_OPEN, pos, cb);
        return new Active(pos, caster);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d center;
        final Ref<EntityStore> owner;
        int n;
        Active(Vector3d center, Ref<EntityStore> owner) { super(DURATION_MS, EVERY_MS); this.center = center; this.owner = owner; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (n++ % 2 == 0) { Kit.ring(FX_DOME, center, RADIUS, 12, 0.8f, store, cb); Kit.ring(FX_DOME, new Vector3d(center).add(0, 3, 0), RADIUS * 0.7, 8, 0.7f, store, cb); }
            for (Ref<EntityStore> e : Kit.sphere(caster, center, RADIUS, store)) {
                Kit.slow(e, 0.8f, cb);
                Kit.lose(e, caster, 1.0, store);
                Kit.hit(caster, e, CAUSE, Degats.effet(DAMAGE), null, FX_HIT, null, store, cb);
            }
            Vector3d me = SpellFx.position(caster, store);
            if (me != null && me.distance(center) <= RADIUS) {
                Kit.buff(caster, Kit.INVIS, 0.8f, cb);
                Kit.buff(caster, Kit.force(FORCE), 0.8f, cb);
            }
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { Kit.unbuff(owner, Kit.INVIS, cb); }
    }
}
