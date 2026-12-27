package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune des Serres Aveuglantes (Combat, Commune ; Fauconnier) : invoque un faucon pour 6 s : il pique toutes les 2 s sur
 * l'ennemi le plus proche (20 blocs), 20 ; le premier pique aveugle 2 s.
 * Fiche de conception : scripts/runes/specs/Rune_SerresAveuglantes.json
 */
public final class SerresAveuglantes implements RuneSpell {

    private static final double REACH = 20;
    private static final long DURATION_MS = 6_000, EVERY_MS = 2_000;
    private static final float DAMAGE = 20f, BLIND_SEC = 2f;
    private static final String CAUSE = "Physical";

    private static final String MODEL = "Hawk";
    private static final String FX_HIT = "Critical_Hit_Blood", FX_FEATHER = "Block_Break_Leaves_Light";
    private static final String SFX_CALL = "SFX_Wolf_Alerted", SFX_HIT = "SFX_Daggers_T2_Slash_Impact";

    @Override public String id() { return "SerresAveuglantes"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound(SFX_CALL, pos, cb);
        return new Active(new Kit.Flyer(MODEL, 1.0f, pos, 4.5, 2.5, store, cb));
    }

    private static final class Active extends Kit.Timed {
        final Kit.Flyer hawk;
        boolean blinded;
        Active(Kit.Flyer hawk) { super(DURATION_MS, EVERY_MS); this.hawk = hawk; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            Ref<EntityStore> t = hawk.tick(pos, now, store);
            if (t != null && Kit.alive(t, store)) {
                Kit.hit(caster, t, CAUSE, Degats.effet(DAMAGE), null, FX_HIT, SFX_HIT, store, cb);
                Vector3d c = Kit.chestOf(t, store);
                if (c != null) SpellFx.fx(FX_FEATHER, c, 0.6f, store, cb);
                if (!blinded) { blinded = true; Statuts.apply(t, store, StatutType.AVEUGLE, BLIND_SEC, 1, caster); }
            }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos != null) hawk.dive(Kit.nearest(caster, pos, REACH, java.util.Set.of(), store), now);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { hawk.remove(cb); }

        @Override
        public void abort() { hawk.abort(); }
    }
}
