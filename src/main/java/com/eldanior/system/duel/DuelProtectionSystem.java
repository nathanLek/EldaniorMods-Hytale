package com.eldanior.system.duel;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.territory.ArenaManager;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.UUID;
import com.eldanior.system.util.Players;

/**
 * Systeme qui protege les joueurs en duel de la mort.
 * Si un joueur en duel tombe a 1 HP ou moins, on le remet a 1 HP et on termine le duel.
 */
public class DuelProtectionSystem extends EntityTickingSystem<EntityStore> {

    private final com.eldanior.system.util.TickGate gate = new com.eldanior.system.util.TickGate(5);   // par joueur (2026-12-15)

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> archetypeChunk,
                     @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {

        // Fins de duel en attente : differees hors du traitement du Store (cb.run). Appelees ici directement, l'XP et
        // l'historique du duel levaient « Store is currently processing! » et etaient perdus (logs du 2026-12-15)
        if (DuelManager.hasPendingWork()) commandBuffer.run(_ -> DuelManager.processPendingEndDuels());

        // Check toutes les 5 ticks (~0.25s), par joueur
        if (!gate.due(archetypeChunk.getReferenceTo(index))) return;

        Ref<EntityStore> entityRef = archetypeChunk.getReferenceTo(index);
        if (!entityRef.isValid()) return;

        Player player = store.getComponent(entityRef, Player.getComponentType());
        if (player == null) return;

        PlayerRef playerRef = store.getComponent(entityRef, PlayerRef.getComponentType());
        if (playerRef == null) return;

        UUID playerUUID = Players.uuid(playerRef);
        if (playerUUID == null) return;

        boolean inDuel = DuelManager.isInDuel(playerUUID);
        boolean inArena = ArenaManager.isInArena(playerUUID);
        if (!inDuel && !inArena) return;

        // Verifier les HP
        EntityStatMap statMap = store.getComponent(entityRef, EntityStatsModule.get().getEntityStatMapComponentType());
        if (statMap == null) return;

        var healthStat = statMap.get(DefaultEntityStatTypes.getHealth());
        if (healthStat == null) return;

        float currentHP = healthStat.get();
        float maxHP = healthStat.getMax();

        // Si HP <= 5% du max -> protection
        if (currentHP <= maxHP * 0.05f) {
            // Remettre a 1 HP (pas pleine vie — le heal complet se fait dans endDuel)
            statMap.setStatValue(DefaultEntityStatTypes.getHealth(), 1.0f);

            if (inDuel) {
                // Duel classique : terminer le duel
                DuelManager.scheduleEndDuel(playerUUID);
            } else if (inArena) {
                // Arene : enregistrer death + kill via lastAttackers
                String arenaId = ArenaManager.getArenaId(playerUUID);
                if (arenaId != null) {
                    String victimName = playerRef.getUsername();
                    ArenaManager.recordDeath(arenaId, victimName);

                    // Trouver le killer
                    UUID killerUUID = EldaniorSystem.get().getLastAttackers().remove(playerUUID);
                    if (killerUUID != null) {
                        PlayerRef killerRef = Universe.get().getPlayer(killerUUID);
                        if (killerRef != null) {
                            ArenaManager.recordKill(arenaId, killerRef.getUsername());
                        }
                    }
                }
            }
        }
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return Player.getComponentType();
    }
}
