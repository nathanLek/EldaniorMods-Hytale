package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Rune de la Lame Foudroyante (Foudre, Rare ; Lame-Mage) : 6 s ; chaque coup libere un arc sur la cible (35, etourdie
 * 0,3 s) qui saute sur un voisin a 5 blocs (25). Une meme cible ne declenche l'arc qu'une fois par seconde.
 * Fiche de conception : scripts/runes/specs/Rune_LameFoudroyante.json
 */
public final class LameFoudroyante implements RuneSpell {

    private static final long DURATION_MS = 6_000, PER_TARGET_MS = 1_000, STUN_MS = 300;
    private static final double JUMP = 5;
    private static final float DAMAGE = 35f, JUMP_DAMAGE = 25f;
    private static final String CAUSE = "Lightning";

    private static final String FX_ARC = "Taranis_Electric_Burst", FX_CHARGE = "Taranis_Bolt";
    private static final String SFX_ZAP = "SFX_Emit_Goblin_Electric_Fence_Zap", SFX_CHARGE = "SFX_Ability_Wind_Strike_Imbue";

    @Override public String id() { return "LameFoudroyante"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_CHARGE, Kit.chest(pos), 0.6f, store, cb);
        SpellFx.sound(SFX_CHARGE, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Window {
        final Map<Ref<EntityStore>, Long> last = new HashMap<>();
        Active() { super(DURATION_MS, 0); }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!Kit.alive(target, store) || !SpellFx.isEnemy(caster, target, store)) return false;
            Long t = last.get(target);
            if (t != null && now - t < PER_TARGET_MS) return false;
            last.put(target, now);
            Vector3d c = Kit.chestOf(target, store), me = Kit.chestOf(caster, store);
            if (c == null || me == null) return false;
            SpellFx.arc(FX_ARC, me, c, 0.45f, store, cb);
            SpellFx.sound(SFX_ZAP, c, cb);
            Kit.echo(caster, target, CAUSE, DAMAGE, cb);
            Kit.stun(target, STUN_MS, store, cb);
            Ref<EntityStore> next = Kit.nearest(caster, c, JUMP, Set.of(target), store);
            Vector3d n = Kit.chestOf(next, store);
            if (n != null) {
                SpellFx.arc(FX_ARC, c, n, 0.4f, store, cb);
                Kit.echo(caster, next, CAUSE, JUMP_DAMAGE, cb);
            }
            return false;
        }
    }
}
