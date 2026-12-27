package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Map;

/**
 * Rune de Taille Croisee (Combat, Common ; Epeiste) : deux taillades en croix dans un cone de 4 blocs (35 chacune) ;
 * un ennemi touche par les deux saigne 3 s (6 toutes les 0,5 s).
 * Fiche de conception : scripts/runes/specs/Rune_TailleCroisee.json
 */
public final class TailleCroisee implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double RANGE = 4, HALF_DEG = 60;
    private static final float DAMAGE = 35f, BLEED = 6f;
    private static final int BLEED_TICKS = 6;
    private static final long SECOND_MS = 220;
    private static final String CAUSE = "Physical";

    // ===== Assets =====
    private static final String FX_SLASH = "Impact_Sword_Charged", FX_BLEED = "Critical_Hit_Blood";
    private static final String SFX_SLASH = "SFX_Sword_T2_Impact";

    @Override public String id() { return "TailleCroisee"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (SpellFx.position(caster, store) == null) return null;
        Active a = new Active();
        a.slash(caster, store, cb);
        return a;
    }

    private static final class Active extends Kit.Timed {
        final Map<Ref<EntityStore>, Integer> count = new HashMap<>();
        final Kit.Dots dots = new Kit.Dots();
        boolean second;

        Active() { super(SECOND_MS + BLEED_TICKS * 500L + 800, 0); }

        void slash(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            Vector3d fwd = SpellFx.forward(caster, store);
            SpellFx.fx(FX_SLASH, Kit.chest(pos).add(new Vector3d(fwd).mul(1.6)), 1.3f, store, cb);
            SpellFx.sound(SFX_SLASH, pos, cb);
            for (Ref<EntityStore> e : Kit.cone(caster, pos, fwd, RANGE, HALF_DEG, store)) {
                Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                if (count.merge(e, 1, Integer::sum) >= 2) dots.add(e, BLEED, BLEED_TICKS, CAUSE, FX_BLEED);
            }
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!second) {
                if (elapsed(now) < SECOND_MS) return false;
                second = true;
                slash(caster, store, cb);
            }
            return dots.tick(caster, now, store, cb);
        }
    }
}
