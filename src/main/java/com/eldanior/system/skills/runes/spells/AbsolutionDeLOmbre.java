package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Absolution de l'Ombre (Tenebres, Legendaire ; Ombre Absolue) : 12 s, -40 % de degats subis (effet) ; toutes
 * les 1,2 s, le lanceur surgit dans le dos de l'ennemi le plus proche (20 blocs) et le frappe : 260.
 * Fiche de conception : scripts/runes/specs/Rune_AbsolutionDeLOmbre.json
 */
public final class AbsolutionDeLOmbre implements RuneSpell {

    private static final long DURATION_MS = 12_000, EVERY_MS = 1_200;
    private static final double RADIUS = 20;
    private static final float DAMAGE = 260f;
    private static final int GUARD = 40;
    private static final String CAUSE = "Elemental";

    private static final String FX_GHOST = "Chronos_Afterimage", FX_HIT = "Nyx_Chain_Burst", FX_AURA = "Nyx_Mist";
    private static final String SFX_STEP = "SFX_Portal_Void", SFX_HIT = "SFX_Daggers_T2_Stab_Impact";

    @Override public String id() { return "AbsolutionDeLOmbre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d c = Kit.chestOf(caster, store);
        if (c == null) return null;
        Kit.buff(caster, Kit.guard(GUARD), DURATION_MS / 1000f, cb);
        SpellFx.fx(FX_AURA, c, 1.2f, store, cb);
        return new Active(caster);
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> owner;
        Active(Ref<EntityStore> owner) { super(DURATION_MS, EVERY_MS); this.owner = owner; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            Ref<EntityStore> t = Kit.nearest(caster, Kit.chest(pos), RADIUS, null, store);
            Vector3d tp = SpellFx.position(t, store);
            if (tp == null) { SpellFx.fx(FX_AURA, Kit.chest(pos), 0.6f, store, cb); return false; }
            SpellFx.fx(FX_GHOST, Kit.chest(pos), 1.0f, store, cb);
            Vector3d to = Kit.behind(pos, tp, 1.2, SpellFx.world(store));
            Kit.blink(caster, to, Kit.chest(tp), store, cb);
            SpellFx.sound(SFX_STEP, to, cb);
            Kit.hit(caster, t, CAUSE, DAMAGE, null, FX_HIT, SFX_HIT, store, cb);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { Kit.unbuff(owner, Kit.guard(GUARD), cb); }
    }
}
