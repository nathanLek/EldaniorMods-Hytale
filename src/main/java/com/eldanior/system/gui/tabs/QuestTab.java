package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.quest.*;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import com.eldanior.system.util.Players;

public class QuestTab {

    public static final int MAX_QUEST_SLOTS = 15;

    // Etat de navigation par joueur : null = ecran categories, sinon = id de categorie
    private static final Map<UUID, String> viewingCategory = new ConcurrentHashMap<>();

    // Cache d'affichage par joueur (slot index -> questId ou bountyUUID)
    private static final Map<UUID, List<String>> playerDisplayCaches = new ConcurrentHashMap<>();

    // ==================== NAVIGATION ====================

    // ==================== POPULATE ====================

    // ==================== ECRAN 1 : CATEGORIES ====================

    // ==================== ECRAN 2 : LISTING ====================

    // ==================== RENDERERS ====================

    // ==================== FILL QUEST SLOT ====================

    // ==================== HANDLERS ====================

    /** Reclame une quete terminee (fenetre du systeme ou tableau des quetes) : objets rendus, XP, or, titre. */
    public static boolean claimQuest(String questId, Ref<EntityStore> ref, Store<EntityStore> store) {
        UUID uuid = Players.uuid(ref, store);
        if (uuid == null || questId == null) return false;
        // Acte d'une quete en chapitres : il se rend au PNJ (QuestChaptersPage), jamais deux fois par le menu
        if (QuestManager.getQuest(questId) instanceof com.eldanior.system.quest.chapitres.ChapterQuests.ActQuest) return false;
        boolean done = false;
        for (PlayerQuest pq : QuestManager.getPlayerQuests(uuid)) if (pq.getQuestId().equals(questId) && pq.isCompleted()) done = true;
        if (!done) return false;
        QuestModel model = QuestManager.getQuest(questId);
        if (model == null) return false;

        // Pour les quetes MINAGE/RECOLTE : verifier et retirer les items
        if (model.getType() == QuestType.MINAGE || model.getType() == QuestType.RECOLTE) {
            Player player = store.getComponent(ref, Player.getComponentType());
            if (player == null || model.getTargetId() == null) return false;
            int count = QuestManager.countItemInInventory(player, model.getTargetId());
            if (count < model.getTargetAmount()) {
                PlayerRef pRefMsg = store.getComponent(ref, PlayerRef.getComponentType());
                if (pRefMsg != null) {
                    pRefMsg.sendMessage(Message.raw(
                            "Il vous manque des items ! " + count + "/" + model.getTargetAmount()
                                    + " " + model.getTargetId().replace("hytale:", "")));
                }
                return false;
            }
            QuestManager.removeItemsFromInventory(player, model.getTargetId(), model.getTargetAmount());
        }

        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null) return false;

        int oldLevel = data.getLevel();
        data.addExperience(model.getRewardXP());
        data.addMoney(com.eldanior.system.skills.skillsInteraction.PassiveHooks.fortune(data, model.getRewardGold()));
        if (model.getRewardTitleId() != null) data.addTitle(model.getRewardTitleId());

        if (model.getCooldownMinutes() > 0) {
            QuestManager.setCooldown(uuid, questId, model.getCooldownMinutes());
        }

        // Level up ?
        if (data.getLevel() > oldLevel) {
            int gained = (data.getLevel() - oldLevel) * 3;
            data.setAttributePoints(data.getAttributePoints() + gained);
        }

        QuestManager.getPlayerQuests(uuid).removeIf(pq -> pq.getQuestId().equals(questId) && pq.isCompleted());

        data.setQuestData(QuestManager.serializePlayerQuests(uuid));
        data.setCooldownData(QuestManager.serializeCooldowns(uuid));
        store.putComponent(ref, type, data);

        // Mettre a jour les stats
        com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(ref, store, data);

        PlayerRef pRefClaim = store.getComponent(ref, PlayerRef.getComponentType());
        if (pRefClaim != null) {
            com.eldanior.system.Leveling.utils.NotificationHelper.showEventTitle(pRefClaim,
                    "QUETE TERMINEE", model.getName(), true);
            com.eldanior.system.Leveling.utils.NotificationHelper.sendSuccess(pRefClaim,
                    "<color:green>+" + model.getRewardXP() + " XP</color> <color:gold>+" + model.getRewardGold() + " Or</color>");
            if (model.getRewardTitleId() != null) {
                com.eldanior.system.Leveling.utils.NotificationHelper.sendSuccess(pRefClaim,
                        "<color:yellow>Titre debloque : " + model.getRewardTitleId() + "</color>");
            }
            if (data.getLevel() > oldLevel) {
                com.eldanior.system.Leveling.utils.NotificationHelper.showLevelUpTitle(pRefClaim, data.getLevel());
            }
        }
        return true;
    }

    // ==================== UTILS ====================

    /** Nettoyage quand un joueur se deconnecte */
    public static void cleanupPlayer(UUID uuid) {
        playerDisplayCaches.remove(uuid);
        viewingCategory.remove(uuid);
    }
}
