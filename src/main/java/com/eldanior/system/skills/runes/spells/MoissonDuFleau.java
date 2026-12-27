package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Rune de la Moisson du Fleau (Tenebres, Legendaire ; Fleau) : 20 s d'aura de 6 blocs (20 toutes les 0,5 s) ; chaque
 * ennemi qui meurt a 10 blocs (suivi a chaque impulsion) explose : 300 a 5 blocs autour de lui, 8 % des PV du lanceur
 * rendus. Les explosions peuvent s'enchainer.
 * Fiche de conception : scripts/runes/specs/Rune_MoissonDuFleau.json
 */
public final class MoissonDuFleau implements RuneSpell {

    private static final long DURATION_MS = 20_000, EVERY_MS = 500;
    private static final double AURA = 6, WATCH = 10, BLAST = 5;
    private static final float AURA_DAMAGE = 20f, BLAST_DAMAGE = 300f, HEAL = 0.08f;
    private static final String CAUSE = "Elemental";

    private static final String FX_AURA = "Nyx_Mist", FX_BLAST = "Nyx_Void", FX_CLOUD = "Nyx_Drain_Burst";
    private static final String SFX_START = "SFX_Bear_Voidtaken_Roar", SFX_BLAST = "SFX_Void_Eviction";

    @Override public String id() { return "MoissonDuFleau"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_BLAST, Kit.chest(pos), 1.0f, store, cb);
        SpellFx.sound(SFX_START, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final Map<Ref<EntityStore>, Vector3d> watched = new HashMap<>();
        int n;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (n++ % 2 == 0) Kit.ring(FX_AURA, pos, AURA, 10, 0.6f, store, cb);
            for (Iterator<Map.Entry<Ref<EntityStore>, Vector3d>> it = watched.entrySet().iterator(); it.hasNext(); ) {
                var en = it.next();
                if (Kit.alive(en.getKey(), store)) continue;
                it.remove();
                Vector3d c = Kit.chest(en.getValue());
                SpellFx.fx(FX_BLAST, c, 1.1f, store, cb);
                SpellFx.fx(FX_CLOUD, c, 1.0f, store, cb);
                SpellFx.sound2dNear(SFX_BLAST, c, 20, store);
                for (Ref<EntityStore> e : Kit.sphere(caster, c, BLAST, store)) Kit.hit(caster, e, CAUSE, Degats.zone(BLAST_DAMAGE), null, null, null, store, cb);
                Kit.healPct(caster, HEAL, store);
            }
            Vector3d c = Kit.chest(pos);
            for (Ref<EntityStore> e : Kit.sphere(caster, c, WATCH, store)) {
                Vector3d p = SpellFx.position(e, store);
                if (p == null) continue;
                watched.put(e, p);
                if (p.distance(pos) <= AURA) Kit.hit(caster, e, CAUSE, Degats.effet(AURA_DAMAGE), null, null, null, store, cb);
            }
            return false;
        }
    }
}
