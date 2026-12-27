package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune des Chausse-Trappes (Combat, Common ; Saboteur) : chausse-trappes au point vise (10 blocs), rayon 3, 6 s :
 * ennemis dedans ralentis et 8 toutes les 0,5 s.
 * Fiche de conception : scripts/runes/specs/Rune_ChausseTrappes.json
 */
public final class ChausseTrappes implements RuneSpell {

    private static final double RANGE = 10, RADIUS = 3;
    private static final long DURATION_MS = 6_000, EVERY_MS = 500;
    private static final float DAMAGE = 8f;
    private static final String CAUSE = "Physical";

    private static final String FX_SPIKES = "Block_Break_Dust", FX_HIT = "Impact_Dagger_Slash";
    private static final String SFX_SCATTER = "SFX_Blunderbuss_Load";

    @Override public String id() { return "ChausseTrappes"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d at = Kit.aim(caster, store, RANGE);
        if (at == null) return null;
        Kit.scatter(FX_SPIKES, at, RADIUS, 8, 0.8f, store, cb);
        SpellFx.sound(SFX_SCATTER, at, cb);
        return new Active(at);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d at;
        int n;
        Active(Vector3d at) { super(DURATION_MS, EVERY_MS); this.at = at; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (n++ % 2 == 0) Kit.ring(FX_SPIKES, at, RADIUS * 0.6, 6, 0.5f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, at, RADIUS, store)) {
                Kit.slow(e, 0.8f, cb);
                Kit.hit(caster, e, CAUSE, Degats.effet(DAMAGE), null, FX_HIT, null, store, cb);
            }
            return false;
        }
    }
}
