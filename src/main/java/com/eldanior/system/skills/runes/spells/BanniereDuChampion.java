package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Banniere du Champion (Combat, Epic ; Champion) : une banniere (bloc du jeu porte par une entite) est plantee
 * 10 s ; allies a 8 blocs : +20 % de degats et 1 % de PV par seconde ; ennemis a 8 blocs ralentis.
 * Fiche de conception : scripts/runes/specs/Rune_BanniereDuChampion.json
 */
public final class BanniereDuChampion implements RuneSpell {

    private static final long DURATION_MS = 10_000, EVERY_MS = 1_000;
    private static final double RADIUS = 8;
    private static final int FORCE = 20;
    private static final float REGEN = 0.01f;

    private static final String BLOCK_BANNER = "Furniture_Outlander_Banner";
    private static final String FX_PLANT = "Gaia_Dust_Burst", FX_RING = "Eldanior_Pas_Celeste", FX_BUFF = "Apollo_Heal_Pulse";
    private static final String SFX_PLANT = "SFX_Golem_Earth_Stomp_Impact", SFX_HORN = "SFX_Gobliterator_Arena_Horn";

    @Override public String id() { return "BanniereDuChampion"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d at = SpellFx.ground(SpellFx.world(store), new Vector3d(pos).add(SpellFx.forward(caster, store).mul(1.5)));
        Ref<EntityStore> banner = SpellFx.spawnBlock(BLOCK_BANNER, at, store, cb);
        SpellFx.notSaved(banner, store, cb);
        SpellFx.fx(FX_PLANT, at, 0.8f, store, cb);
        SpellFx.sound(SFX_PLANT, at, cb);
        SpellFx.sound(SFX_HORN, at, cb);
        return new Active(at, banner);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d at;
        final Ref<EntityStore> banner;
        Active(Vector3d at, Ref<EntityStore> banner) { super(DURATION_MS, EVERY_MS); this.at = at; this.banner = banner; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (banner != null && banner.isValid()) SpellFx.hold(banner, at, null, store);
            Kit.ring(FX_RING, at, RADIUS, 12, 0.5f, store, cb);
            for (Ref<EntityStore> a : SpellFx.alliesAround(caster, at, RADIUS, store)) {
                Kit.buff(a, Kit.force(FORCE), 1.5f, cb);
                Kit.healPct(a, REGEN, store);
                Vector3d c = Kit.chestOf(a, store);
                if (c != null) SpellFx.fx(FX_BUFF, c, 0.4f, store, cb);
            }
            for (Ref<EntityStore> e : Kit.sphere(caster, at, RADIUS, store)) Kit.slow(e, 1.5f, cb);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { SpellFx.remove(banner, cb); }

        @Override
        public void abort() { RuneSpellRuntime.removeLater(banner); }
    }
}
