package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de la Caisse Piegee (Feu, Rare ; Contrebandier) : caisse posee au point vise (12 blocs), 6 s : explose quand un
 * ennemi passe a 2 blocs (ou a la fin) : 180 a 4 blocs et brulure 3 s (15 toutes les 0,5 s).
 * Fiche de conception : scripts/runes/specs/Rune_CaissePiegee.json
 */
public final class CaissePiegee implements RuneSpell {

    private static final double RANGE = 12, TRIGGER = 2, BLAST = 4;
    private static final long ARMED_MS = 6_000, CHECK_MS = 150;
    private static final float DAMAGE = 180f, BURN = 15f;
    private static final int BURN_TICKS = 6;
    private static final String CAUSE = "Fire";

    private static final String BLOCK = "Furniture_Ancient_Crate";
    private static final String FX_PLACE = "Block_Land_Hard_Dust", FX_BLAST = "Gobliterator_Explosive_Barrel_Explosion", FX_BURN = "Impact_Fire";
    private static final String SFX_FUSE = "SFX_Bomb_Fuse", SFX_BLAST = "SFX_Gobliterator_Barrel_Explosion";

    @Override public String id() { return "CaissePiegee"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d aim = Kit.aim(caster, store, RANGE);
        if (aim == null) return null;
        Vector3d at = SpellFx.ground(SpellFx.world(store), new Vector3d(aim).add(0, 1, 0));
        if (at == null) at = aim;
        Ref<EntityStore> crate = SpellFx.spawnBlock(BLOCK, at, store, cb);
        SpellFx.fx(FX_PLACE, at, 0.8f, store, cb);
        SpellFx.sound(SFX_FUSE, at, cb);
        return new Active(at, crate);
    }

    private static final class Active implements Instance {
        final Vector3d at;
        Ref<EntityStore> crate;
        final Kit.Dots dots = new Kit.Dots();
        final long startAt = System.currentTimeMillis();
        long lastCheck;
        boolean exploded;
        Active(Vector3d at, Ref<EntityStore> crate) { this.at = at; this.crate = crate; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (exploded) return dots.tick(caster, now, store, cb);
            if (SpellFx.position(caster, store) == null) return true;
            if (now - lastCheck < CHECK_MS && now - startAt < ARMED_MS) return false;
            lastCheck = now;
            if (now - startAt >= ARMED_MS || !Kit.sphere(caster, at, TRIGGER, store).isEmpty()) explode(caster, store, cb);
            return false;
        }

        private void explode(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            exploded = true;
            SpellFx.remove(crate, cb);
            crate = null;
            SpellFx.fx(FX_BLAST, at, 1.0f, store, cb);
            SpellFx.sound(SFX_BLAST, at, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, at, BLAST, store)) {
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, CAUSE, DAMAGE, p == null ? null : Kit.away(at, p, 6, 5), null, null, store, cb);
                dots.add(e, BURN, BURN_TICKS, CAUSE, FX_BURN);
            }
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { SpellFx.remove(crate, cb); }

        @Override
        public void abort() { RuneSpellRuntime.removeLater(crate); }
    }
}
