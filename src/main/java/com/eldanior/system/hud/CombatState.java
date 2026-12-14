package com.eldanior.system.hud;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Etat « en combat » d'un joueur (2026-12-06, indicateur au-dessus de la barre d'endurance : hud/SkillBarHud, Hud/CombatTag.ui).
 *
 * Un joueur est en combat pendant {@link #COMBAT_MS} apres le dernier coup qu'il a porte a une creature ou recu d'une
 * creature (joueur ou PNJ, projectiles compris). Les degats sans auteur (chute, noyade, feu, poison...) ne comptent pas.
 */
public final class CombatState {

    public static final long COMBAT_MS = 8000;
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

    private CombatState() {}

    public static void mark(UUID player) {
        if (player != null) LAST.put(player, System.currentTimeMillis());
    }

    public static boolean inCombat(UUID player) {
        Long t = player != null ? LAST.get(player) : null;
        if (t == null) return false;
        if (System.currentTimeMillis() - t <= COMBAT_MS) return true;
        LAST.remove(player, t);
        return false;
    }

    public static void forget(UUID player) {
        if (player != null) LAST.remove(player);
    }

    /** Coup porte ou recu (degats reellement appliques) : les joueurs concernes passent en combat. */
    public static class DamageSystem extends DamageEventSystem {

        @Override
        public SystemGroup<EntityStore> getGroup() {
            return DamageModule.get().getInspectDamageGroup();
        }

        @Override
        public Query<EntityStore> getQuery() {
            return Query.any();
        }

        @Override
        public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                           @Nonnull CommandBuffer<EntityStore> cb, @Nonnull Damage damage) {
            if (damage.isCancelled() || damage.getAmount() <= 0) return;
            if (!(damage.getSource() instanceof Damage.EntitySource src)) return;           // chute, feu... : pas un combat
            Ref<EntityStore> attacker = src.getRef();
            Ref<EntityStore> victim = chunk.getReferenceTo(index);
            if (attacker == null || !attacker.isValid() || !victim.isValid() || attacker.equals(victim)) return;
            PlayerRef v = store.getComponent(victim, PlayerRef.getComponentType());
            if (v != null) mark(v.getUuid());
            PlayerRef a = store.getComponent(attacker, PlayerRef.getComponentType());
            if (a != null) mark(a.getUuid());
        }
    }
}
