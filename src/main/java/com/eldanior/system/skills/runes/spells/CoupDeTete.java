package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Coup de Tete (Combat, Common ; Brute) : bond sur l'ennemi devant (4 blocs), 60 degats et etourdi 0,5 s ;
 * le choc coute 5 % des PV actuels du lanceur. Le coup part a l'arrivee (ou apres 0,6 s au plus).
 * Fiche de conception : scripts/runes/specs/Rune_CoupDeTete.json
 */
public final class CoupDeTete implements RuneSpell {

    private static final double RANGE = 4.5;
    private static final float DAMAGE = 60f, SELF_COST = 0.05f;
    private static final long STUN_MS = 500, MAX_MS = 600;
    private static final String CAUSE = "Bludgeoning";

    private static final String FX_IMPACT = "Impact_Critical";
    private static final String SFX_IMPACT = "SFX_Golem_Earth_Swing_Impact", SFX_JUMP = "SFX_Light_Melee_T2_Lunge";

    @Override public String id() { return "CoupDeTete"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d dir = SpellFx.forward(caster, store);
        Vector3d tp = t != null ? SpellFx.position(t, store) : null;
        if (tp != null) dir = new Vector3d(tp.x - pos.x, 0, tp.z - pos.z);
        double dist = tp != null ? Math.max(0, SpellFx.horizontalDistance(pos, tp) - 1.2) : 2.5;
        Kit.dash(caster, dir, Math.min(14, 4 + dist * 3), 3.5, store, cb);
        SpellFx.sound(SFX_JUMP, pos, cb);
        return new Active(t);
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> target;
        Active(Ref<EntityStore> target) { super(MAX_MS, 0); this.target = target; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store), tp = SpellFx.position(target, store);
            if (tp != null && pos != null && pos.distance(tp) <= 2.2) { strike(caster, store, cb); return true; }
            return target == null && elapsed(now) > 300;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store), tp = SpellFx.position(target, store);
            if (tp != null && pos != null && pos.distance(tp) <= 3.2) strike(caster, store, cb);
        }

        void strike(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!Kit.alive(target, store)) return;
            Vector3d pos = SpellFx.position(caster, store), tp = SpellFx.position(target, store);
            Kit.hit(caster, target, CAUSE, DAMAGE, Kit.away(pos, tp, 4, 2), FX_IMPACT, SFX_IMPACT, store, cb);
            Kit.stun(target, STUN_MS, store, cb);
            Kit.bleedSelf(caster, SELF_COST, store);
        }
    }
}
