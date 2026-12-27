package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Rune du Rempart de Givre (Glace, Epic ; maison Frostguard) : mur de vraie glace a 4 blocs devant le lanceur, 9 blocs de
 * large et 3 de haut (cases vides seulement, hors zones protegees), pendant 10 s. A son apparition, les ennemis a 3 blocs
 * du mur subissent 220 degats et sont geles sur place 2 s. La glace est restauree a la fin (TerrainRestore).
 * Fiche de conception : scripts/runes/specs/Rune_RempartDeGivre.json
 */
public final class RempartDeGivre implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final long DURATION_MS = 10_000, FREEZE_MS = 2_000;
    private static final double AHEAD = 4, REACH = 3;
    private static final int HALF_WIDTH = 4, HEIGHT = 3;
    private static final float DAMAGE = 220f;
    private static final String CAUSE = "Ice";

    // ===== Assets =====
    private static final String ICE = "Rock_Ice";
    private static final String FX_RISE = "Niflheim_Freeze_Burst", FX_HIT = "Ability_Ice_Impact", FX_MELT = "Block_Break_Ice";
    private static final String SFX_BUILD = "SFX_Ice_Build", SFX_SLAM = "SFX_Golem_Frost_Slam_Impact", SFX_MELT = "SFX_Ice_Break";

    @Override public String id() { return "RempartDeGivre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        World world = SpellFx.world(store);
        if (pos == null || world == null) return null;
        Vector3d dir = SpellFx.lookDirection(caster, store);
        dir.y = 0;
        if (dir.lengthSquared() < 1e-6) dir.set(0, 0, 1);
        dir.normalize();
        Vector3d perp = new Vector3d(-dir.z, 0, dir.x);
        Vector3d center = new Vector3d(pos).add(new Vector3d(dir).mul(AHEAD));

        // pied de chaque colonne (sol sous le point, jamais plus de 3 blocs sous/au-dessus du lanceur)
        List<int[]> columns = new ArrayList<>();
        for (int i = -HALF_WIDTH; i <= HALF_WIDTH; i++) {
            Vector3d p = new Vector3d(center).add(new Vector3d(perp).mul(i));
            Vector3d g = SpellFx.ground(world, new Vector3d(p.x, pos.y + 2, p.z));
            int y = Math.abs(g.y - pos.y) <= 3 ? (int) Math.floor(g.y) : (int) Math.floor(pos.y);
            columns.add(new int[]{(int) Math.floor(p.x), y, (int) Math.floor(p.z)});
        }
        long now = System.currentTimeMillis();
        TerrainRestore.Restore wall = TerrainRestore.open(world, now + DURATION_MS);
        world.execute(() -> {
            try {
                for (int[] c : columns)
                    for (int dy = 0; dy < HEIGHT; dy++) {
                        if (!TerrainRestore.isEmpty(world, c[0], c[1] + dy, c[2]) || TerrainRestore.isProtectedArea(world.getName(), c[0], c[1] + dy, c[2])) continue;
                        TerrainRestore.place(world, wall, c[0], c[1] + dy, c[2], TerrainRestore.EMPTY, ICE, 0);
                    }
                TerrainRestore.save();
            } catch (Exception e) {
                EldaniorLogger.error("RempartDeGivre: mur", e);
            }
        });

        Vector3d a = new Vector3d(center).sub(new Vector3d(perp).mul(HALF_WIDTH + 0.5)).add(0, 1, 0);
        for (int i = -HALF_WIDTH; i <= HALF_WIDTH; i += 2)
            SpellFx.fx(FX_RISE, new Vector3d(center).add(new Vector3d(perp).mul(i)).add(0, 1, 0), 0.9f, store, cb);
        SpellFx.sound(SFX_BUILD, center, cb);
        SpellFx.sound(SFX_SLAM, center, cb);
        for (Ref<EntityStore> e : Kit.line(caster, a, perp, HALF_WIDTH * 2 + 1, REACH, store)) {
            Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, null, store, cb);
            Kit.root(e, FREEZE_MS, store, cb);
        }
        return new Active(world, wall, center);
    }

    private static final class Active extends Kit.Timed {
        final World world;
        final TerrainRestore.Restore wall;
        final Vector3d center;
        Active(World world, TerrainRestore.Restore wall, Vector3d center) { super(DURATION_MS, 0); this.world = world; this.wall = wall; this.center = center; }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) {
            Vector3d mid = new Vector3d(center).add(0, 1.5, 0);
            try { SpellFx.fx(FX_MELT, mid, 1.4f, world.getEntityStore().getStore(), cb); } catch (Exception e) { EldaniorLogger.error("RempartDeGivre: fonte", e); }
            SpellFx.sound(SFX_MELT, mid, cb);
            world.execute(() -> TerrainRestore.restoreNow(world, wall));
        }

        @Override
        public void abort() {
            TerrainRestore.save();
        }
    }
}
