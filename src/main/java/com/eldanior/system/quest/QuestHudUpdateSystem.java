package com.eldanior.system.quest;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.hud.CombinedHud;
import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.UUID;
import com.eldanior.system.util.Players;

/**
 * Systeme unifie qui gere le CombinedHud (quetes + groupe).
 * Cree, met a jour, et supprime le HUD selon l'etat du joueur.
 */
public class QuestHudUpdateSystem extends EntityTickingSystem<EntityStore> {

    // Cadences par joueur (2026-12-15) : l'ancien compteur avancait une fois par groupe d'entites, pas par tick
    private final com.eldanior.system.util.TickGate dailyGate = new com.eldanior.system.util.TickGate(1200);
    private final com.eldanior.system.util.TickGate saveGate = new com.eldanior.system.util.TickGate(600);
    private final com.eldanior.system.util.TickGate hudGate = new com.eldanior.system.util.TickGate(15);
    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> archetypeChunk,
                     @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {

        // Verifier le reset journalier toutes les ~60s (sur le premier joueur seulement)
        if (dailyGate.dueGlobal()) {
            QuestManager.checkDailyReset();
        }

        // Sauvegarde periodique des quetes toutes les ~30s par joueur
        Ref<EntityStore> gateRef = archetypeChunk.getReferenceTo(index);
        if (saveGate.due(gateRef)) {
            Ref<EntityStore> saveRef = gateRef;
            if (saveRef.isValid()) {
                PlayerRef savePRef = store.getComponent(saveRef, PlayerRef.getComponentType());
                UUID saveUUID = savePRef != null ? Players.uuid(savePRef) : null;
                if (saveUUID != null) {
                    PlayerLevelData saveData = store.getComponent(saveRef, EldaniorSystem.get().getPlayerLevelDataType());
                    if (saveData != null) {
                        String serialized = QuestManager.serializePlayerQuests(saveUUID);
                        String cooldowns = QuestManager.serializeCooldowns(saveUUID);
                        if (!serialized.equals(saveData.getQuestData()) || !cooldowns.equals(saveData.getCooldownData())) {
                            saveData.setQuestData(serialized);
                            saveData.setCooldownData(cooldowns);
                            commandBuffer.replaceComponent(saveRef, EldaniorSystem.get().getPlayerLevelDataType(), saveData);
                        }
                    }
                }
            }
        }

        if (!hudGate.due(gateRef)) return; // ~0.75s

        Ref<EntityStore> entityRef = archetypeChunk.getReferenceTo(index);
        if (!entityRef.isValid()) return;

        Player player = store.getComponent(entityRef, Player.getComponentType());
        if (player == null) return;

        PlayerRef playerRef = store.getComponent(entityRef, PlayerRef.getComponentType());
        if (playerRef == null) return;
        if (com.eldanior.system.accueil.Intro.suppressHud(player, playerRef, "combined_hud")) return;      // accueil : HUD vide (2026-12-03)

        UUID playerUUID = Players.uuid(playerRef);
        if (playerUUID == null) return;

        // Verifier si le joueur a besoin d'un HUD
        PlayerQuest active = QuestManager.getActiveQuest(playerUUID);
        boolean hasMainQuest = false;
        for (PlayerQuest pq : QuestManager.getPlayerQuests(playerUUID)) {
            QuestModel model = QuestManager.getQuest(pq.getQuestId());
            if (model != null && model.isMainStory() && !pq.isCompleted()) {
                hasMainQuest = true;
                break;
            }
        }
        boolean needsHud = active != null || hasMainQuest
                || com.eldanior.system.duel.DuelManager.isInDuel(playerUUID);   // le groupe est dans le profil (2026-11-29)

        CustomUIHud currentHud = player.getHudManager().getCustomHud("combined_hud");
        PlayerLevelData pData = store.getComponent(entityRef, EldaniorSystem.get().getPlayerLevelDataType());

        if (needsHud) {
            if (currentHud instanceof CombinedHud combined) {
                // Mettre a jour les donnees
                combined.setCachedData(pData, player);
                currentHud.show();
            } else {
                // Creer le CombinedHud (remplace tout autre HUD)
                CombinedHud newHud = new CombinedHud(playerRef, playerUUID);
                newHud.setCachedData(pData, player);
                player.getHudManager().addCustomHud(playerRef, newHud);
            }
        } else {
            // Pas besoin de HUD
            if (currentHud instanceof CombinedHud) {
                player.getHudManager().removeCustomHud(playerRef, "combined_hud");
            }
        }
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return Player.getComponentType();
    }
}
