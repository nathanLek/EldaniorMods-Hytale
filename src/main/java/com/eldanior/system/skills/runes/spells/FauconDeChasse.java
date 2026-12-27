package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Faucon de Chasse (Combat, Rare ; Maitre de la Chasse) : un faucon (modele sans physique) plonge trois fois en
 * 3 s sur l'ennemi vise (30 blocs) : 60 par pique ; la proie est exposee (+15 % de degats subis 5 s).
 * Fiche de conception : scripts/runes/specs/Rune_FauconDeChasse.json
 */
public final class FauconDeChasse implements RuneSpell {

    private static final double RANGE = 30, HOVER = 5;
    private static final int DIVES = 3;
    private static final long CYCLE_MS = 1_000, DIVE_MS = 350, EXPOSE_MS = 5_000;
    private static final float DAMAGE = 60f, EXPOSE = 1.15f;
    private static final String CAUSE = "Physical";

    private static final String MODEL_HAWK = "Hawk";
    private static final String FX_HIT = "Critical_Hit_Blood", FX_FEATHER = "Block_Break_Leaves_Light";
    private static final String SFX_CALL = "SFX_Wolf_Alerted", SFX_HIT = "SFX_Daggers_T2_Slash_Impact";

    @Override public String id() { return "FauconDeChasse"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        if (pos == null || t == null) return null;
        Vector3d sky = new Vector3d(pos).add(0, HOVER, 0);
        Ref<EntityStore> hawk = SpellFx.spawnStatic(MODEL_HAWK, 1.0f, sky, null, store, cb);
        SpellFx.sound(SFX_CALL, pos, cb);
        RuneSpellRuntime.expose(t, EXPOSE, System.currentTimeMillis() + EXPOSE_MS);
        return new Active(t, hawk, sky);
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> prey, hawk;
        final Vector3d at;
        int struck;
        Active(Ref<EntityStore> prey, Ref<EntityStore> hawk, Vector3d at) { super(CYCLE_MS * DIVES + 200, 0); this.prey = prey; this.hawk = hawk; this.at = at; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d c = Kit.chestOf(prey, store);
            if (c == null || !Kit.alive(prey, store)) return true;
            long t = elapsed(now);
            int k = (int) (t / CYCLE_MS);
            double phase = (t % CYCLE_MS) / (double) DIVE_MS;
            Vector3d above = new Vector3d(c).add(Math.cos(k * 2.1) * 3, HOVER, Math.sin(k * 2.1) * 3);
            Vector3d target = phase < 1 ? new Vector3d(at).lerp(c, phase) : new Vector3d(c).lerp(above, Math.min(1, phase - 1));
            Vector3d dir = new Vector3d(target).sub(at);
            SpellFx.hold(hawk, target, dir.lengthSquared() > 1e-4 ? SpellFx.facing(dir, true) : null, store);
            at.set(target);
            if (phase >= 1 && struck <= k && k < DIVES) {
                struck = k + 1;
                Kit.hit(caster, prey, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, store, cb);
                SpellFx.fx(FX_FEATHER, c, 0.6f, store, cb);
            }
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { SpellFx.remove(hawk, cb); }

        @Override
        public void abort() { RuneSpellRuntime.removeLater(hawk); }
    }
}
