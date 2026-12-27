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
 * Rune de la Complainte des Enfers (Tenebres, Unique ; Voix des Enfers) : 12 s, 12 blocs : ennemis -2 % de PV max par
 * seconde (80 au plus), ralentis ; a chaque mort d'un ennemi touche : lanceur +5 % de PV, 150 a 4 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_Complainte.json
 */
public final class Complainte implements RuneSpell {

    private static final double RADIUS = 12, SOUL = 4;
    private static final long DURATION_MS = 12_000, EVERY_MS = 1_000;
    private static final float PCT = 0.02f, CAP = 80f, SLOW_SEC = 1.2f, LIFE = 0.05f, SOUL_DAMAGE = 150f;
    private static final String CAUSE = "Elemental";
    private static final String FX_SONG = "Nyx_Mist", FX_DRAIN = "Nyx_Drain_Burst", FX_SOUL = "Nyx_Void";
    private static final String SFX_SONG = "SFX_Crawler_Void_Alerted", SFX_SOUL = "SFX_Crawler_Void_Despawn";

    @Override public String id() { return "Complainte"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_SONG, pos, 1.2f, store, cb);
        SpellFx.sound(SFX_SONG, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final Map<Ref<EntityStore>, Vector3d> touched = new HashMap<>();
        Active() { super(DURATION_MS + 500, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            for (Iterator<Map.Entry<Ref<EntityStore>, Vector3d>> it = touched.entrySet().iterator(); it.hasNext(); ) {
                var en = it.next();
                if (Kit.alive(en.getKey(), store)) continue;
                it.remove();
                Vector3d at = en.getValue();
                SpellFx.fx(FX_SOUL, at, 0.9f, store, cb);
                SpellFx.sound(SFX_SOUL, at, cb);
                Kit.healPct(caster, LIFE, store);
                for (Ref<EntityStore> o : Kit.sphere(caster, at, SOUL, store)) Kit.hit(caster, o, CAUSE, SOUL_DAMAGE, null, null, null, store, cb);
            }
            if (elapsed(now) > DURATION_MS) return false;
            SpellFx.fx(FX_SONG, pos, 0.8f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, pos, RADIUS, store)) {
                float amount = Math.min(CAP, Kit.maxHp(e, store) * PCT);
                if (amount > 0) Kit.hit(caster, e, CAUSE, Degats.effet(amount), null, FX_DRAIN, null, store, cb);
                Kit.slow(e, SLOW_SEC, store);
                Vector3d c = Kit.chestOf(e, store);
                if (c != null) touched.put(e, c);
            }
            return false;
        }
    }
}
