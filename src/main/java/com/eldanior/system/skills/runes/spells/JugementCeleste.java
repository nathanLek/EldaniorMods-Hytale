package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.HashSet;
import java.util.Set;

/**
 * Rune du Jugement Celeste (Lumiere, Legendaire ; Prophete Absolu) : une colonne celeste descend au point vise (30 blocs)
 * pendant 10 s et suit le regard du lanceur a 8 blocs/s : toutes les 0,5 s, 120 aux ennemis a 3,5 blocs (aveugles 2 s au
 * premier contact) ; a la fin, 800 a 8 blocs. Differe du Jugement Divin du Clerc (trois frappes instantanees) : ici un
 * rayon unique, dirige, qui balaie le champ de bataille.
 * Fiche de conception : scripts/runes/specs/Rune_JugementCeleste.json
 */
public final class JugementCeleste implements RuneSpell {

    private static final double RANGE = 30, SPEED = 8, RADIUS = 3.5, FINAL_RADIUS = 8;
    private static final long DURATION_MS = 10_000, EVERY_MS = 500;
    private static final float DAMAGE = 120f, FINAL = 800f, BLIND_SEC = 2f;
    private static final String CAUSE = "Elemental";
    private static final String FX_PILLAR = "Bifrost_Pillar", FX_GLOW = "Bifrost_Divine", FX_WAVE = "Chaos_Shockwave";
    private static final String SFX_DESCEND = "SFX_Divine_Respawn", SFX_END = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "JugementCeleste"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (SpellFx.position(caster, store) == null) return null;
        Vector3d at = SpellFx.targetPoint(caster, store, RANGE, 12);
        SpellFx.fx(FX_PILLAR, at, 1.4f, store, cb);
        SpellFx.sound(SFX_DESCEND, at, cb);
        return new Beam(at, SpellFx.world(store));
    }

    private static final class Beam extends Kit.Timed {
        final Vector3d at;
        final World world;
        final Set<Ref<EntityStore>> blinded = new HashSet<>();
        long last;

        Beam(Vector3d at, World world) { super(DURATION_MS, EVERY_MS); this.at = at; this.world = world; this.last = startAt; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.25, (now - last) / 1000.0);
            last = now;
            Vector3d aim = SpellFx.targetPoint(caster, store, RANGE, RANGE);
            Vector3d d = new Vector3d(aim.x - at.x, 0, aim.z - at.z);
            double len = d.length(), step = SPEED * dt;
            if (len > 1e-3) {
                at.add(d.mul(Math.min(step, len) / len));
                if (world != null) at.y = SpellFx.ground(world, at).y;
            }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx(FX_PILLAR, at, 1.0f, store, cb);
            SpellFx.fx(FX_GLOW, new Vector3d(at).add(0, 0.2, 0), 1.2f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, at, RADIUS, store)) {
                Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                if (blinded.add(e)) Statuts.apply(e, store, StatutType.AVEUGLE, BLIND_SEC, 1, caster);
            }
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx(FX_PILLAR, at, 2.2f, store, cb);
            SpellFx.fx(FX_WAVE, at, 1.4f, store, cb);
            SpellFx.sound(SFX_END, at, cb);
            SpellFx.shake(at, 30, "Impact_Strong", store);
            for (Ref<EntityStore> e : Kit.sphere(caster, at, FINAL_RADIUS, store)) Kit.hit(caster, e, CAUSE, FINAL, Kit.away(at, SpellFx.position(e, store) == null ? at : SpellFx.position(e, store), 0.8, 0.4), null, null, store, cb);
        }
    }
}
