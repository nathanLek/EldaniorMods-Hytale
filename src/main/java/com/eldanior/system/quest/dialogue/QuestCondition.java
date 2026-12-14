package com.eldanior.system.quest.dialogue;

import com.eldanior.system.config.Player.PlayerLevelData;
import com.hypixel.hytale.server.core.entity.entities.Player;
import java.util.ArrayList;
import java.util.List;

/**
 * Objectifs a remplir pour completer une quete narrative.
 */
public class QuestCondition {

    private int requiredLevel = 0;
    private String requiredItemId = null;
    private String requiredQuestCompleted = null;
    private boolean requirePK = false;

    public QuestCondition() {}

    public QuestCondition level(int level) { this.requiredLevel = level; return this; }
    public QuestCondition item(String itemId) { this.requiredItemId = itemId; return this; }
    public QuestCondition questCompleted(String questId) { this.requiredQuestCompleted = questId; return this; }
    public QuestCondition pk() { this.requirePK = true; return this; }

    public int getRequiredLevel() { return requiredLevel; }
    public String getRequiredItemId() { return requiredItemId; }
    public String getRequiredQuestCompleted() { return requiredQuestCompleted; }

    /**
     * Verifie si le joueur remplit toutes les conditions.
     * Retourne une liste de raisons d'echec (vide si tout est OK).
     */
    public List<String> check(PlayerLevelData data, Player player) {
        List<String> failures = new ArrayList<>();

        if (requiredLevel > 0 && data.getLevel() < requiredLevel) {
            failures.add("Niveau " + requiredLevel + " requis (vous etes " + data.getLevel() + ")");
        }

        if (requiredItemId != null && player != null) {
            boolean hasItem = com.eldanior.system.quest.QuestManager.hasItemInFullInventory(player, requiredItemId);
            if (!hasItem) {
                failures.add("Objet requis : " + requiredItemId);
            }
        }

        if (requiredQuestCompleted != null) {
            boolean found = false;
            if (data.getQuestData() != null) {
                for (String entry : data.getQuestData().split("\\|")) {
                    if (entry.startsWith(requiredQuestCompleted + ":") && entry.contains(":COMPLETED")) {
                        found = true;
                        break;
                    }
                }
            }
            if (!found) failures.add("Quete requise non completee");
        }

        if (requirePK && !data.isPK()) {
            failures.add("Statut PK requis");
        }

        return failures;
    }

    private boolean hasItem(Player player, String itemId) {
        return com.eldanior.system.quest.QuestManager.hasItemInFullInventory(player, itemId);
    }

    /**
     * Texte simple des objectifs (sans statut).
     */
    public String getRequirementText() {
        List<String> reqs = new ArrayList<>();
        if (requiredLevel > 0) reqs.add("Atteindre Niveau " + requiredLevel);
        if (requiredQuestCompleted != null) reqs.add("Indice");
        if (requiredItemId != null) reqs.add("Trouver: " + formatItemName(requiredItemId));
        if (requirePK) reqs.add("Devenir PK");
        return reqs.isEmpty() ? "Aucun" : String.join("  |  ", reqs);
    }

    private String formatItemName(String itemId) {
        if (itemId == null) return "???";
        String name = itemId.contains(":") ? itemId.substring(itemId.indexOf(':') + 1) : itemId;
        return name.replaceAll("([a-z])([A-Z])", "$1 $2").replace("_", " ");
    }
}
