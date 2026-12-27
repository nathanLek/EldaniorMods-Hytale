package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

import java.util.HashSet;
import java.util.Set;

/**
 * Rune de la Hantise (Tenebres, Unique ; Spectre) : 6 s de spectre : aucun degat subi, invisible, hate forte ; chaque
 * ennemi traverse (1,6 bloc) subit 150, perd la trace et fuit 1 s (Peur). Fin : 250 aux ennemis a 4 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_Hantise.json
 */
public final class Hantise implements RuneSpell {

    private static final long DURATION_MS = 6_000;
    private static final double TOUCH = 1.6, BURST = 4;
    private static final float DAMAGE = 150f, BURST_DAMAGE = 250f, FEAR_SEC = 1f;
    private static final String CAUSE = "Elemental";

    private static final String FX_GHOST = "Nyx_Mist", FX_TOUCH = "Nyx_Chain_Burst", FX_BURST = "Nyx_Void";
    private static final String SFX_FADE = "SFX_Portal_Void", SFX_BURST = "SFX_Bear_Voidtaken_Roar";

    @Override public String id() { return "Hantise"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.buff(caster, Kit.INVIS, DURATION_MS / 1000f, cb);
        Kit.buff(caster, Kit.HASTE_HARD, DURATION_MS / 1000f, cb);
        SpellFx.fx(FX_GHOST, Kit.chest(pos), 1.2f, store, cb);
        SpellFx.sound(SFX_FADE, pos, cb);
        return new Active(caster);
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> owner;
        final Set<Ref<EntityStore>> passed = new HashSet<>();
        long lastFx;
        Active(Ref<EntityStore> owner) { super(DURATION_MS, 0); this.owner = owner; }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) { return 0f; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (now - lastFx > 150) { lastFx = now; SpellFx.fx(FX_GHOST, Kit.chest(pos), 0.5f, store, cb); }
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), TOUCH, store)) {
                if (!passed.add(e)) continue;
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, CAUSE, DAMAGE, p == null ? null : Kit.away(pos, p, 6, 2), FX_TOUCH, null, store, cb);
                if (!Kit.isPlayer(e, store)) Kit.lose(e, caster, FEAR_SEC, store);
                Statuts.apply(e, store, StatutType.PEUR, FEAR_SEC, 1, caster);
            }
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            Kit.unbuff(caster, Kit.INVIS, cb);
            SpellFx.fx(FX_BURST, Kit.chest(pos), 1.5f, store, cb);
            SpellFx.sound(SFX_BURST, pos, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), BURST, store)) Kit.hit(caster, e, CAUSE, Degats.zone(BURST_DAMAGE), null, null, null, store, cb);
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { Kit.unbuff(owner, Kit.INVIS, cb); Kit.unbuff(owner, Kit.HASTE_HARD, cb); }
    }
}
