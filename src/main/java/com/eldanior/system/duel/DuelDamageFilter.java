package com.eldanior.system.duel;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.territory.ArenaManager;
import com.eldanior.system.util.Players;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.Set;
import java.util.UUID;

/**
 * En duel (ou dans une arene), un coup ne peut jamais tuer : il laisse 1 PV (2026-12-15). DuelProtectionSystem ne
 * regardait la vie qu'apres coup, toutes les 5 ticks : un coup qui faisait passer de plus de 5 % a 0 tuait le joueur
 * avant que la protection ne passe. Ici le coup est reduit AVANT d'etre applique ; la fin du duel (vie <= 5 %) reste
 * geree par DuelProtectionSystem.
 *
 * Range apres les filtres du mod qui augmentent les degats (stats, critiques, degats divins, chute).
 */
public final class DuelDamageFilter extends DamageEventSystem {

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                       @Nonnull CommandBuffer<EntityStore> cb, @Nonnull Damage damage) {
        if (damage.isCancelled() || damage.getAmount() <= 0) return;
        try {
            Ref<EntityStore> target = chunk.getReferenceTo(index);
            UUID uuid = Players.uuid(target, store);
            if (uuid == null || !(DuelManager.isInDuel(uuid) || ArenaManager.isInArena(uuid))) return;
            EntityStatMap stats = store.getComponent(target, EntityStatsModule.get().getEntityStatMapComponentType());
            EntityStatValue hp = stats != null ? stats.get(DefaultEntityStatTypes.getHealth()) : null;
            if (hp == null) return;
            float left = hp.get() - damage.getAmount();
            if (left >= 1f) return;
            float allowed = Math.max(0f, hp.get() - 1f);
            if (allowed <= 0f) damage.setCancelled(true);                                  // deja a 1 PV : plus rien ne passe
            else damage.setAmount(allowed);
            if (DuelManager.isInDuel(uuid)) DuelManager.scheduleEndDuel(uuid);
        } catch (Exception e) {
            EldaniorLogger.error("[Duel] filtre des degats", e);
        }
    }

    @Override
    public SystemGroup<EntityStore> getGroup() { return DamageModule.get().getFilterDamageGroup(); }

    @Nonnull
    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(
                new SystemDependency<>(Order.AFTER, com.eldanior.system.Leveling.systems.CombatStatsSystem.class),
                new SystemDependency<>(Order.AFTER, com.eldanior.system.skills.runes.DivineDamageSystem.class),
                new SystemDependency<>(Order.AFTER, com.eldanior.system.Leveling.systems.FallDamageSystem.class));
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() { return Player.getComponentType(); }
}
