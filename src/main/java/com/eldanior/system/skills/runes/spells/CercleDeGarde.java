package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Cercle de Garde (Lumiere, Rare ; Gardien du Sanctuaire) : cercle sacre au point vise (15 blocs), rayon 5, 6 s :
 * les ennemis qui y entrent sont repousses (30) ; allies dedans +20 % de resistance.
 * Fiche de conception : scripts/runes/specs/Rune_CercleDeGarde.json
 */
public final class CercleDeGarde implements RuneSpell {

    private static final double RANGE = 15, RADIUS = 5;
    private static final long DURATION_MS = 6_000, EVERY_MS = 500;
    private static final float DAMAGE = 30f, REFRESH_SEC = 0.8f;
    private static final String CAUSE = "Elemental";
    private static final String FX_RING = "Apollo_Heal_Pulse", FX_REPEL = "Bifrost_Divine", FX_OPEN = "Apollo_Sacred_Ground";
    private static final String SFX_OPEN = "SFX_Deployable_Totem_Heal_Spawn", SFX_REPEL = "SFX_Shield_T2_Impact";

    @Override public String id() { return "CercleDeGarde"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d aim = Kit.aim(caster, store, RANGE);
        if (aim == null) return null;
        Vector3d at = SpellFx.ground(SpellFx.world(store), new Vector3d(aim).add(0, 1, 0));
        if (at == null) at = aim;
        SpellFx.fx(FX_OPEN, at, 1.0f, store, cb);
        SpellFx.sound(SFX_OPEN, at, cb);
        return new Active(at);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d center;
        int n;
        Active(Vector3d center) { super(DURATION_MS, EVERY_MS); this.center = center; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (n++ % 2 == 0) Kit.ring(FX_RING, center, RADIUS, 12, 0.4f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, center, RADIUS, store)) {
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, CAUSE, DAMAGE, p == null ? null : Kit.away(center, p, 10, 3), FX_REPEL, SFX_REPEL, store, cb);
            }
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, center, RADIUS, store)) Kit.buff(al, Kit.guard(20), REFRESH_SEC, store);
            return false;
        }
    }
}
