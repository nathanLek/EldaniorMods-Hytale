package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Rune de la Lettre de Crédit (Lumière, Epic ; maison Goldcrest) : le lanceur et ses allies a 10 blocs recuperent 40 % de
 * leurs PV et de leur mana. 10 s plus tard, chacun perd 20 % de ses PV actuels (jamais mortel)... sauf si le lanceur a
 * acheve un ennemi entre-temps : la dette est effacee et il gagne 10 % de PV de plus.
 * Fiche de conception : scripts/runes/specs/Rune_LettreDeCredit.json
 */
public final class LettreDeCredit implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double RADIUS = 10;
    private static final long DEBT_MS = 10_000, MARK_EVERY_MS = 2_000;
    private static final float CREDIT = 0.40f, DEBT = 0.20f, BONUS = 0.10f;

    // ===== Assets =====
    private static final String FX_CREDIT = "Apollo_Heal_Pulse", FX_DEBT = "Chronos_Gold", FX_PAID = "Block_Break_Treasure";
    private static final String SFX_CREDIT = "SFX_Deployable_Totem_Heal_Spawn", SFX_DEBT = "SFX_Coins_Hit", SFX_PAID = "SFX_Coins_Land";

    @Override public String id() { return "LettreDeCredit"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> debtors = SpellFx.alliesAround(caster, pos, RADIUS, store);
        if (!debtors.contains(caster)) debtors.add(caster);
        for (Ref<EntityStore> a : debtors) {
            Kit.healPct(a, CREDIT, store);
            Kit.manaPct(a, CREDIT, store);
            Vector3d c = Kit.chestOf(a, store);
            if (c != null) SpellFx.fx(FX_CREDIT, c, 0.9f, store, cb);
        }
        SpellFx.sound(SFX_CREDIT, pos, cb);
        return new Active(debtors);
    }

    private static final class Active extends Kit.Window {
        final List<Ref<EntityStore>> debtors;
        final Set<Ref<EntityStore>> struck = new HashSet<>();
        Active(List<Ref<EntityStore>> debtors) { super(DEBT_MS, MARK_EVERY_MS); this.debtors = debtors; }

        @Override
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (struck.size() < 64) struck.add(target);
            return false;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            super.frame(caster, now, store, cb);
            for (Ref<EntityStore> t : struck) {
                if (t == null || !t.isValid() || store.getComponent(t, DeathComponent.getComponentType()) == null) continue;
                Kit.healPct(caster, BONUS, store);                          // dette effacee
                Vector3d c = Kit.chestOf(caster, store);
                if (c != null) { SpellFx.fx(FX_PAID, c, 1.0f, store, cb); SpellFx.sound(SFX_PAID, c, cb); }
                return true;
            }
            struck.removeIf(t -> t == null || !t.isValid());
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d c = Kit.chestOf(caster, store);
            if (c != null) SpellFx.fx(FX_DEBT, c.add(0, 1.3, 0), 0.5f, store, cb);
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Ref<EntityStore> a : debtors) {
                if (!Kit.alive(a, store)) continue;
                Kit.bleedSelf(a, DEBT, store);
                Vector3d c = Kit.chestOf(a, store);
                if (c != null) { SpellFx.fx(FX_DEBT, c, 0.8f, store, cb); SpellFx.sound(SFX_DEBT, c, cb); }
            }
        }
    }
}
