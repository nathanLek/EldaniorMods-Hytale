package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Ordre de Tir (Combat, Epic ; General des Archers) : allies a 15 blocs (lanceur compris) +25 % et hate 8 s ;
 * salve : deux fleches guidees vers chaque ennemi a 25 blocs devant (cone de 35 degres, 10 ennemis au plus), 60 chacune.
 * Fiche de conception : scripts/runes/specs/Rune_OrdreDeTir.json
 */
public final class OrdreDeTir implements RuneSpell {

    private static final double ALLY_RADIUS = 15, RANGE = 25, HALF_DEG = 35, SPEED = 40, HIT_RADIUS = 0.9;
    private static final float BUFF_SEC = 8f, DAMAGE = 60f;
    private static final int FORCE = 25, MAX_TARGETS = 10;
    private static final String CAUSE = "Physical";

    private static final String CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_ORDER = "Chaos_Shockwave", FX_HIT = "Impact_Critical";
    private static final String SFX_ORDER = "SFX_Gobliterator_Arena_Horn";

    @Override public String id() { return "OrdreDeTir"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        for (Ref<EntityStore> a : SpellFx.alliesAround(caster, pos, ALLY_RADIUS, store)) {
            Kit.buff(a, Kit.force(FORCE), BUFF_SEC, cb);
            Kit.buff(a, Kit.HASTE, BUFF_SEC, cb);
        }
        SpellFx.fx(FX_ORDER, pos, 1.0f, store, cb);
        SpellFx.sound(SFX_ORDER, pos, cb);
        Kit.Volley v = new Kit.Volley(4_000);
        Vector3d from = new Vector3d(pos).add(0, 1.8, 0);
        int n = 0;
        for (Ref<EntityStore> e : Kit.cone(caster, pos, SpellFx.forward(caster, store), RANGE, HALF_DEG, store)) {
            if (n++ >= MAX_TARGETS) break;
            Vector3d c = Kit.chestOf(e, store);
            if (c == null) continue;
            for (int k = 0; k < 2; k++) {
                Kit.Bolt b = new Kit.Bolt(CARRIER, from, new Vector3d(c).sub(from).add(0, 1.5, 0), SPEED, RANGE + 5, HIT_RADIUS, null);
                b.homing = e;
                b.onHit = (t, _, s, cc) -> { Kit.hit(caster, t, CAUSE, DAMAGE, null, FX_HIT, null, s, cc); return true; };
                v.add(b, k * 150L);
            }
        }
        return v.bolts.isEmpty() ? null : v;
    }
}
