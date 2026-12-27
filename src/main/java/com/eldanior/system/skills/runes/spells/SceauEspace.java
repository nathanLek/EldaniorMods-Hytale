package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Sceau de l'Espace (technique d'epee legendaire, niv. 650 ; epee requise), refait le 2026-12-20 : on VOIT l'espace se fendre.
 *
 * Deroule (geste LamePlantee : lame levee puis plantee a 0,47 s) :
 *  1. Lame plantee (0,4 s) : au point vise (20 blocs), l'espace se fige : des fissures de lumiere blanche (croissants de Ki
 *     figes, orientations au hasard) apparaissent suspendues dans l'air de la zone (10 blocs), la poussiere s'arrete en
 *     l'air, un son de verre qui se fend. Les ennemis dedans sont figes 3 s.
 *  2. Sceau (8 s) : un ennemi de la zone qui se deplace de plus de 2,5 blocs en un tick (ruee, teleportation) est ramene a sa
 *     place dans un eclat de vide.
 *  3. Rupture (fin) : toutes les fissures se precipitent au centre et l'espace se brise : 600 degats a chaque ennemi reste
 *     dans la zone. Fiche : scripts/runes/specs/Rune_SceauEspace.json
 */
public final class SceauEspace implements RuneSpell {

    private static final double RANGE = 20, ZONE = 10, JUMP = 2.5;
    private static final float DAMAGE = 600f, MANA = 1200f;
    private static final int SHARDS = 9;
    // 3e vague (2026-12-20) : le sort part quand la pointe touche le sol (incantation en etapes), plus d'attente ici
    private static final long PLANT_MS = 0, FREEZE_MS = 3_000, SEAL_MS = 8_000, DUST_MS = 1_200, COLLAPSE_MS = 300;

    @Override public String id() { return "SceauEspace"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        if (!Arts.hasBlade(caster, store)) { Arts.noBlade(caster, MANA, store); return null; }
        Vector3d at = Kit.aim(caster, store, RANGE);
        return new Active(at != null ? at : pos);
    }

    private record Shard(Figure fig, Vector3d home) {}

    private static final class Active extends Kit.Timed {
        final Vector3d center;
        final Map<Ref<EntityStore>, Vector3d> last = new HashMap<>();
        final List<Shard> shards = new ArrayList<>();
        boolean sealed;
        long lastDust, collapseAt;

        Active(Vector3d center) { super(PLANT_MS + SEAL_MS + COLLAPSE_MS + 200, 0); this.center = new Vector3d(center); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            long el = elapsed(now);
            if (el < PLANT_MS) return false;
            if (!sealed) {
                sealed = true;
                Vector3d pos = SpellFx.position(caster, store);
                if (pos != null) { SpellFx.fx("Block_Land_Hard_Dust", pos, 0.8f, store, cb); SpellFx.sound("SFX_Longsword_Special_Impact", pos, cb); }
                SpellFx.sound("SFX_Crystal_Break", center, cb);
                SpellFx.shake(center, ZONE + 4, "Impact_Light", store);
                var rng = ThreadLocalRandom.current();
                for (int i = 0; i < SHARDS; i++) {                            // fissures figees dans l'air
                    double a = rng.nextDouble(Math.PI * 2), r = rng.nextDouble(1.5, ZONE * 0.85);
                    Vector3d p = new Vector3d(center).add(Math.cos(a) * r, rng.nextDouble(0.8, 3.5), Math.sin(a) * r);
                    Vector3d d = new Vector3d(rng.nextDouble(-1, 1), rng.nextDouble(-0.8, 0.8), rng.nextDouble(-1, 1));
                    String m = i % 2 == 0 ? Figure.CROISSANT_BLANC : Figure.CROISSANT_BLANC_V;
                    shards.add(new Shard(Figure.spawn(m, (float) rng.nextDouble(0.6, 1.1), p, d, store, cb), p));
                    SpellFx.fx("Impact_Sword_Basic_New", p, 0.5f, store, cb);
                }
                for (Ref<EntityStore> e : Kit.sphere(caster, center, ZONE, store)) {
                    Kit.stun(e, FREEZE_MS, store, cb);
                    SpellFx.lockInPlace(e, FREEZE_MS, store);
                }
            }
            if (el >= PLANT_MS + SEAL_MS) {                                   // rupture : les fissures se precipitent au centre
                if (collapseAt == 0) collapseAt = now;
                double k = Math.min(1, (now - collapseAt) / (double) COLLAPSE_MS);
                Vector3d mid = new Vector3d(center).add(0, 1.5, 0);
                for (Shard s : shards) s.fig.place(new Vector3d(s.home).lerp(mid, k), new Vector3d(mid).sub(s.home), 1.0, store);
                return false;
            }
            for (Shard s : shards) s.fig.place(s.home, s.fig.dir, 1.0, store);
            if (now - lastDust >= DUST_MS) { lastDust = now; Kit.scatter("Block_Hit_Dust", center, ZONE, 10, 0.8f, store, cb); }
            List<Ref<EntityStore>> inside = Kit.sphere(caster, center, ZONE, store);
            for (Ref<EntityStore> e : inside) {
                Vector3d p = SpellFx.position(e, store);
                if (p == null) continue;
                Vector3d prev = last.get(e);
                if (prev != null && prev.distance(p) > JUMP) {
                    SpellFx.teleport(e, prev, store, cb);
                    SpellFx.fx(Arts.FX_VOID, Kit.chest(prev), 0.6f, store, cb);
                    continue;
                }
                last.put(e, new Vector3d(p));
            }
            last.keySet().removeIf(e -> !inside.contains(e));
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d mid = new Vector3d(center).add(0, 1.5, 0);
            for (Shard s : shards) s.fig.remove(cb);
            shards.clear();
            SpellFx.fx("Chronos_Burst", mid, 1.4f, store, cb);
            SpellFx.fx("Impact_Sword_Charged", mid, 1.4f, store, cb);
            SpellFx.sound("SFX_Crystal_Break", center, cb);
            SpellFx.shake(center, ZONE + 4, "Impact_Strong", store);
            for (Ref<EntityStore> e : Kit.sphere(caster, center, ZONE, store))
                Kit.hit(caster, e, "Elemental", DAMAGE, null, "Chronos_Burst", null, store, cb);
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { for (Shard s : shards) s.fig.remove(cb); }

        @Override public void abort() { for (Shard s : shards) s.fig.abort(); }
    }
}
