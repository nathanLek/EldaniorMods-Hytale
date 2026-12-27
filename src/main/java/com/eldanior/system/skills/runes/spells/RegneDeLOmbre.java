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
 * Rune du Regne de l'Ombre (Tenebres, Legendaire ; Regne de l'Ombre) : domaine de 15 blocs qui suit le lanceur 20 s ;
 * allies dedans +20 % et perdus de vue par les monstres du domaine ; ennemis 25 toutes les 0,5 s ; chaque ennemi touche
 * qui meurt prolonge le domaine de 2 s (25 s au plus).
 * Fiche de conception : scripts/runes/specs/Rune_RegneDeLOmbre.json
 */
public final class RegneDeLOmbre implements RuneSpell {

    private static final long BASE_MS = 20_000, MAX_MS = 25_000, EXTEND_MS = 2_000, EVERY_MS = 500;
    private static final double RADIUS = 15;
    private static final float DAMAGE = 25f;
    private static final int FORCE = 20;
    private static final String CAUSE = "Elemental";

    private static final String FX_DOMAIN = "Nyx_Mist", FX_HIT = "Nyx_Chain_Burst", FX_EXTEND = "Nyx_Void";
    private static final String SFX_OPEN = "SFX_Portal_Void";

    @Override public String id() { return "RegneDeLOmbre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_EXTEND, Kit.chest(pos), 2.0f, store, cb);
        SpellFx.sound2dNear(SFX_OPEN, pos, 30, store);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final Map<Ref<EntityStore>, Vector3d> touched = new HashMap<>();
        long endAt;
        int n;
        Active() { super(MAX_MS, EVERY_MS); endAt = startAt + BASE_MS; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) { return now >= endAt; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            for (Iterator<Map.Entry<Ref<EntityStore>, Vector3d>> it = touched.entrySet().iterator(); it.hasNext(); ) {
                var en = it.next();
                if (Kit.alive(en.getKey(), store)) continue;
                it.remove();
                if (en.getValue().distance(pos) > RADIUS + 3) continue;
                endAt = Math.min(startAt + MAX_MS, endAt + EXTEND_MS);
                SpellFx.fx(FX_EXTEND, en.getValue(), 1.0f, store, cb);
            }
            if (n++ % 2 == 0) Kit.ring(FX_DOMAIN, pos, RADIUS, 16, 0.9f, store, cb);
            var allies = SpellFx.alliesAround(caster, pos, RADIUS, store);
            for (Ref<EntityStore> a : allies) Kit.buff(a, Kit.force(FORCE), 0.8f, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
                Kit.hit(caster, e, CAUSE, Degats.effet(DAMAGE), null, n % 4 == 0 ? FX_HIT : null, null, store, cb);
                Vector3d c = Kit.chestOf(e, store);
                if (c != null) touched.put(e, c);
                if (!Kit.isPlayer(e, store)) for (Ref<EntityStore> a : allies) Kit.lose(e, a, 1.0, store);
            }
            return false;
        }
    }
}
