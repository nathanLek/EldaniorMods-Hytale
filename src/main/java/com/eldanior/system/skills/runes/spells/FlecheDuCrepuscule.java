package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Rune de la Fleche du Crepuscule (Tenebres, Legendaire ; Arc Divin) : fleche (50 blocs) qui traverse : 800 a chaque
 * ennemi et marque 5 s ; un marque qui meurt explose : 400 a 5 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_FlecheDuCrepuscule.json
 */
public final class FlecheDuCrepuscule implements RuneSpell {

    private static final double RANGE = 50, SPEED = 50, HIT_RADIUS = 1.0, BLAST = 5;
    private static final float DAMAGE = 800f, BLAST_DAMAGE = 400f;
    private static final long MARK_MS = 5_000, CHECK_MS = 250;
    private static final String CAUSE = "Elemental";

    private static final String CARRIER = "Projectile_Config_PluieDeFleches";
    private static final String FX_TRAIL = "Nyx_Mist", FX_HIT = "Nyx_Chain_Burst", FX_BLAST = "Nyx_Void";
    private static final String SFX_SHOT = "SFX_Ability_Charged_Shot_Crack", SFX_BLAST = "SFX_Crawler_Void_Alerted";

    @Override public String id() { return "FlecheDuCrepuscule"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound(SFX_SHOT, pos, cb);
        Active a = new Active();
        Kit.Bolt b = new Kit.Bolt(CARRIER, new Vector3d(pos).add(0, 1.5, 0), SpellFx.lookDirection(caster, store), SPEED, RANGE, HIT_RADIUS, FX_TRAIL);
        b.onHit = (e, _, s, c) -> {
            Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, null, s, c);
            a.marks.put(e, System.currentTimeMillis() + MARK_MS);
            a.lastPos.put(e, Kit.chestOf(e, s));
            return false;
        };
        a.bolts.add(b);
        return a;
    }

    private static final class Active extends Kit.Timed {
        final List<Kit.Bolt> bolts = new ArrayList<>();
        final Map<Ref<EntityStore>, Long> marks = new HashMap<>();
        final Map<Ref<EntityStore>, Vector3d> lastPos = new HashMap<>();
        long last = System.currentTimeMillis();
        Active() { super(MARK_MS + 2_000, CHECK_MS); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.2, (now - last) / 1000.0);
            last = now;
            boolean flying = Kit.stepAll(bolts, caster, dt, store, cb);
            return !flying && marks.isEmpty();
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Iterator<Map.Entry<Ref<EntityStore>, Long>> it = marks.entrySet().iterator(); it.hasNext(); ) {
                var en = it.next();
                Ref<EntityStore> e = en.getKey();
                if (Kit.alive(e, store)) {
                    if (now > en.getValue()) it.remove(); else { Vector3d c = Kit.chestOf(e, store); if (c != null) lastPos.put(e, c); }
                    continue;
                }
                it.remove();
                Vector3d at = lastPos.get(e);
                if (at == null) continue;
                SpellFx.fx(FX_BLAST, at, 1.3f, store, cb);
                SpellFx.sound(SFX_BLAST, at, cb);
                for (Ref<EntityStore> o : Kit.sphere(caster, at, BLAST, store)) Kit.hit(caster, o, CAUSE, Degats.zone(BLAST_DAMAGE), null, null, null, store, cb);
            }
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Kit.Bolt b : bolts) b.remove(cb); }

        @Override
        public void abort() { for (Kit.Bolt b : bolts) b.abort(); }
    }
}
