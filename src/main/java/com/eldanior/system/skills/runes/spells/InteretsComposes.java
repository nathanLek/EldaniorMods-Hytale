package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.HashMap;
import java.util.Map;

/**
 * Rune des Interets Composes (Combat, Rare ; Banquier) : 6 s : chaque coup porte inscrit une dette ; a la fin, chaque
 * debiteur subit 25 % des degats recus de vous, +10 % par coup (300 au plus).
 * Fiche de conception : scripts/runes/specs/Rune_InteretsComposes.json
 */
public final class InteretsComposes implements RuneSpell {

    private static final long DURATION_MS = 6_000;
    private static final float BASE = 0.25f, PER_HIT = 0.10f, CAP = 300f;
    private static final String CAUSE = "Physical";

    private static final String FX_SIGN = "Chronos_Gold", FX_MARK = "Block_Break_Treasure", FX_PAY = "Execution_Eclair_Or";
    private static final String SFX_SIGN = "SFX_Coins_Land", SFX_PAY = "SFX_Coins_Hit";

    @Override public String id() { return "InteretsComposes"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_SIGN, Kit.chest(pos), 0.8f, store, cb);
        SpellFx.sound(SFX_SIGN, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Window {
        final Map<Ref<EntityStore>, float[]> debts = new HashMap<>();
        Active() { super(DURATION_MS, 0); }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!SpellFx.isEnemy(caster, target, store)) return false;
            float[] d = debts.computeIfAbsent(target, _ -> new float[2]);
            d[0] += amount;
            d[1]++;
            Vector3d c = Kit.chestOf(target, store);
            if (c != null) SpellFx.fx(FX_MARK, c, 0.5f, store, cb);
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (var en : debts.entrySet()) {
                Ref<EntityStore> e = en.getKey();
                if (!Kit.alive(e, store)) continue;
                float[] d = en.getValue();
                float due = Math.min(CAP, d[0] * (BASE + PER_HIT * d[1]));
                if (due <= 0) continue;
                Vector3d c = Kit.chestOf(e, store);
                if (c != null) { SpellFx.fx(FX_PAY, c, 0.8f, store, cb); SpellFx.sound(SFX_PAY, c, cb); }
                Kit.echo(caster, e, CAUSE, due, cb);
            }
        }
    }
}
