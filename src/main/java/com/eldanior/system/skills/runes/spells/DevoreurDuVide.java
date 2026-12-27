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
 * Rune du Devoreur du Vide (Tenebres, Legendaire ; Vide Supreme) : 15 s ; chaque coup du lanceur devore 8 % des PV max de
 * la cible (200 au plus, echo) et les lui rend ; chaque ennemi frappe qui meurt ouvre une faille : 400 a 5 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_DevoreurDuVide.json
 */
public final class DevoreurDuVide implements RuneSpell {

    private static final long DURATION_MS = 15_000, CHECK_MS = 250;
    private static final float PCT = 0.08f, MAX = 200f, RIFT = 400f;
    private static final double RIFT_RADIUS = 5;
    private static final String CAUSE = "Elemental";

    private static final String FX_DEVOUR = "Nyx_Drain_Burst", FX_RIFT = "Nyx_Void", FX_AURA = "Nyx_Mist";
    private static final String SFX_START = "SFX_Portal_Void", SFX_RIFT = "SFX_Crawler_Void_Alerted";

    @Override public String id() { return "DevoreurDuVide"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d c = Kit.chestOf(caster, store);
        if (c == null) return null;
        SpellFx.fx(FX_AURA, c, 1.2f, store, cb);
        SpellFx.sound(SFX_START, c, cb);
        return new Active();
    }

    private static final class Active extends Kit.Window {
        final Map<Ref<EntityStore>, Vector3d> prey = new HashMap<>();
        Active() { super(DURATION_MS, CHECK_MS); }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!Kit.alive(target, store) || !SpellFx.isEnemy(caster, target, store)) return false;
            float d = Math.min(MAX, Kit.maxHp(target, store) * PCT);
            Kit.echo(caster, target, CAUSE, d, cb);
            SpellFx.heal(caster, d, store);
            Vector3d c = Kit.chestOf(target, store);
            if (c != null) { SpellFx.fx(FX_DEVOUR, c, 0.7f, store, cb); prey.put(target, c); }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Iterator<Map.Entry<Ref<EntityStore>, Vector3d>> it = prey.entrySet().iterator(); it.hasNext(); ) {
                var en = it.next();
                if (Kit.alive(en.getKey(), store)) { Vector3d c = Kit.chestOf(en.getKey(), store); if (c != null) en.setValue(c); continue; }
                it.remove();
                Vector3d at = en.getValue();
                SpellFx.fx(FX_RIFT, at, 1.4f, store, cb);
                SpellFx.sound(SFX_RIFT, at, cb);
                for (Ref<EntityStore> e : Kit.sphere(caster, at, RIFT_RADIUS, store)) Kit.hit(caster, e, CAUSE, RIFT, null, null, null, store, cb);
            }
            return false;
        }
    }
}
