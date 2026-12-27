package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.Comparator;

/**
 * Rune du Chant des Couronnes (Lumiere, Legendaire ; Chantre des Rois) : 20 s : allies a 20 blocs +25 % de degats ; toutes
 * les 4 s, l'ennemi le plus robuste a 25 blocs est detrone : 500, etourdi 1,5 s.
 * Fiche de conception : scripts/runes/specs/Rune_ChantDesCouronnes.json
 */
public final class ChantDesCouronnes implements RuneSpell {

    private static final double AURA = 20, REACH = 25;
    private static final long DURATION_MS = 20_000, EVERY_MS = 1_000, STUN_MS = 1_500;
    private static final float REFRESH_SEC = 1.6f, DAMAGE = 500f;
    private static final int DETHRONE_EVERY = 4;
    private static final String CAUSE = "Elemental";
    private static final String FX_OPEN = "Gilgamesh_King_Aura", FX_CROWN = "Execution_Eclair_Or", FX_FALL = "Bifrost_Pillar";
    private static final String SFX_OPEN = "SFX_Divine_Respawn", SFX_FALL = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "ChantDesCouronnes"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_OPEN, pos, 1.2f, store, cb);
        SpellFx.sound(SFX_OPEN, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int n;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, AURA, store)) Kit.buff(al, Kit.force(25), REFRESH_SEC, store);
            if (++n % DETHRONE_EVERY == 0) {
                Ref<EntityStore> king = Kit.sphere(caster, pos, REACH, store).stream().max(Comparator.comparingDouble(e -> Kit.maxHp(e, store))).orElse(null);
                Vector3d p = SpellFx.position(king, store);
                if (p != null) {
                    SpellFx.fx(FX_CROWN, new Vector3d(p).add(0, 2.2, 0), 1.0f, store, cb);
                    SpellFx.fx(FX_FALL, p, 0.9f, store, cb);
                    SpellFx.sound(SFX_FALL, p, cb);
                    Kit.hit(caster, king, CAUSE, DAMAGE, null, null, null, store, cb);
                    Kit.stun(king, STUN_MS, store, cb);
                }
            }
            return false;
        }
    }
}
