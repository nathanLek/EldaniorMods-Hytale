package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune de la Decapitation (Combat, Unique ; Executeur) : coup de bourreau sur l'ennemi devant (4 blocs) : 550, x2,2 sous
 * 30 % de PV. S'il en meurt (verifie 0,4 s apres), les monstres a 10 blocs perdent la trace du lanceur et fuient 3 s
 * (statut Peur visuel, recul).
 * Fiche de conception : scripts/runes/specs/Rune_Decapitation.json
 */
public final class Decapitation implements RuneSpell {

    private static final double RANGE = 4.5, FEAR_RADIUS = 10;
    private static final float DAMAGE = 550f, LOW_MULT = 2.2f, LOW_HP = 0.30f, FEAR_SEC = 3f;
    private static final long CHECK_MS = 400;
    private static final String CAUSE = "Physical";

    private static final String FX_CUT = "Critical_Hit_Blood", FX_SWING = "Impact_Sword_Charged", FX_FEAR = "Divine_Smoke_Short";
    private static final String SFX_CUT = "SFX_Longsword_Special_Impact", SFX_FEAR = "SFX_Dragon_Void_Finale_Roar";

    @Override public String id() { return "Decapitation"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_SWING, Kit.chest(pos).add(SpellFx.forward(caster, store).mul(1.5)), 1.4f, store, cb);
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        if (t == null) return null;
        float d = Kit.hpFrac(t, store) < LOW_HP ? DAMAGE * LOW_MULT : DAMAGE;
        Kit.hit(caster, t, CAUSE, Degats.rapport(d, DAMAGE), null, FX_CUT, SFX_CUT, store, cb);
        return new Active(t);
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> target;
        Active(Ref<EntityStore> target) { super(CHECK_MS, 0); this.target = target; }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (Kit.alive(target, store)) return;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            SpellFx.fx(FX_FEAR, Kit.chest(pos), 1.5f, store, cb);
            SpellFx.sound2dNear(SFX_FEAR, pos, 20, store);
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), FEAR_RADIUS, store)) {
                if (Kit.isPlayer(e, store)) continue;
                Kit.lose(e, caster, FEAR_SEC, store);
                Statuts.apply(e, store, StatutType.PEUR, FEAR_SEC, 1, caster);
                Vector3d p = SpellFx.position(e, store);
                if (p != null) SpellFx.push(e, Kit.away(pos, p, 9, 2), false, cb);
            }
        }
    }
}
