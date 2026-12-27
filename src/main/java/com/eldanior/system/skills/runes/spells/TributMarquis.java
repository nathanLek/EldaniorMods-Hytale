package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Rune du Tribut du Marquis (Combat, Epic ; maison Valmontis) : marque les 5 ennemis les plus proches (14 blocs) 10 s.
 * Les coups du lanceur sur eux infligent +30 % et lui rendent 20 % des degats infliges ; a la fin, chaque ennemi encore
 * marque paie sa dette : eclat d'or de 200 degats.
 * Fiche de conception : scripts/runes/specs/Rune_TributMarquis.json
 */
public final class TributMarquis implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double RANGE = 14;
    private static final int MAX_MARKS = 5;
    private static final long DURATION_MS = 10_000, MARK_EVERY_MS = 1_000;
    private static final float BONUS = 0.30f, LIFESTEAL = 0.20f, DEBT = 200f;
    private static final String CAUSE = "Physical";

    // ===== Assets =====
    private static final String FX_MARK = "Chronos_Gold", FX_DEBT = "Execution_Eclair_Or", FX_COINS = "Block_Break_Treasure";
    private static final String SFX_MARK = "SFX_Coins_Land", SFX_DEBT = "SFX_Coins_Hit";

    @Override public String id() { return "TributMarquis"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> marks = new ArrayList<>(Kit.sphere(caster, Kit.chest(pos), RANGE, store));
        marks.sort(Comparator.comparingDouble(e -> {
            Vector3d p = SpellFx.position(e, store);
            return p == null ? Double.MAX_VALUE : p.distanceSquared(pos);
        }));
        if (marks.size() > MAX_MARKS) marks = new ArrayList<>(marks.subList(0, MAX_MARKS));
        SpellFx.sound(SFX_MARK, pos, cb);
        if (marks.isEmpty()) { SpellFx.fx(FX_MARK, Kit.chest(pos), 1.0f, store, cb); return null; }
        return new Active(marks);
    }

    private static final class Active extends Kit.Window {
        final List<Ref<EntityStore>> marks;
        float stolen;
        Active(List<Ref<EntityStore>> marks) { super(DURATION_MS, MARK_EVERY_MS); this.marks = marks; }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!marks.contains(target)) return false;
            Kit.echo(caster, target, CAUSE, amount * BONUS, cb);
            stolen += amount * (1 + BONUS) * LIFESTEAL;
            return false;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            super.frame(caster, now, store, cb);
            if (stolen >= 1f) { SpellFx.heal(caster, stolen, store); stolen = 0; }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Ref<EntityStore> m : marks) {
                Vector3d c = Kit.alive(m, store) ? Kit.chestOf(m, store) : null;
                if (c != null) SpellFx.fx(FX_MARK, c.add(0, 1.3, 0), 0.6f, store, cb);
            }
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Ref<EntityStore> m : marks) {
                Vector3d c = Kit.alive(m, store) ? Kit.chestOf(m, store) : null;
                if (c == null) continue;
                SpellFx.fx(FX_COINS, c, 1.0f, store, cb);
                Kit.hit(caster, m, CAUSE, DEBT, null, FX_DEBT, SFX_DEBT, store, cb);
            }
        }
    }
}
