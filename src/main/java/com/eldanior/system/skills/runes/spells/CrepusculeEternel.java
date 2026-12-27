package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Rune du Crepuscule Eternel (Tenebres, Legendaire ; Nuit Eternelle) : 12 s ; toutes les 1,5 s, une etoile noire tombe
 * sur chaque ennemi a 18 blocs : 180 aux ennemis a 2 blocs de l'impact (une fois par vague) ; un ennemi frappe 3 fois est
 * etourdi 2 s (une seule fois).
 * Fiche de conception : scripts/runes/specs/Rune_CrepusculeEternel.json
 */
public final class CrepusculeEternel implements RuneSpell {

    private static final long DURATION_MS = 12_000, EVERY_MS = 1_500, STUN_MS = 2_000;
    private static final double RADIUS = 18, SPLASH = 2, SKY = 9;
    private static final float DAMAGE = 180f;
    private static final int STUN_AT = 3;
    private static final String CAUSE = "Elemental";

    private static final String FX_STAR = "Nyx_Chain_Burst", FX_IMPACT = "Nyx_Void";
    private static final String SFX_IMPACT = "SFX_Crawler_Void_Alerted";

    @Override public String id() { return "CrepusculeEternel"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        return SpellFx.position(caster, store) == null ? null : new Active();
    }

    private static final class Active extends Kit.Timed {
        final Map<Ref<EntityStore>, Integer> count = new HashMap<>();
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            List<Vector3d> impacts = new ArrayList<>();
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
                Vector3d p = SpellFx.position(e, store);
                if (p != null) impacts.add(p);
            }
            Set<Ref<EntityStore>> hit = new HashSet<>();
            for (Vector3d p : impacts) {
                Kit.trail(FX_STAR, new Vector3d(p).add(0, SKY, 0), new Vector3d(p).add(0, 0.5, 0), 2.0, 0.5f, store, cb);
                SpellFx.fx(FX_IMPACT, p, 0.9f, store, cb);
                SpellFx.sound(SFX_IMPACT, p, cb);
                for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(p), SPLASH, store)) {
                    if (!hit.add(e)) continue;
                    Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                    if (count.merge(e, 1, Integer::sum) == STUN_AT) Kit.stun(e, STUN_MS, store, cb);
                }
            }
            return false;
        }
    }
}
