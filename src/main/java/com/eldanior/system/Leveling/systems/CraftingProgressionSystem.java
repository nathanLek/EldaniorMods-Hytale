package com.eldanior.system.Leveling.systems;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.ateliers.Atelier;
import com.eldanior.system.ateliers.AtelierRecipes;
import com.eldanior.system.ateliers.Profession;
import com.eldanior.system.config.CraftingConfig;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.Metier;
import com.hypixel.hytale.builtin.crafting.component.CraftingManager;
import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.CraftRecipeEvent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import com.eldanior.system.util.Inv;

/**
 * Fabrication aux etablis du jeu (CraftRecipeEvent.Post). Depuis le 2026-12-06, le niveau de metier remplace l'ancienne
 * maitrise (procs et paliers Novice a Maitre) : la fabrication donne l'XP du metier (ateliers/Profession), la meme que la
 * recette chez un PNJ Artisan (repli : 2 XP), et la chance de double fabrication vient du niveau (Profession.doubleChance).
 * Metier : celui de l'atelier qui fait l'objet, sinon celui de l'etabli (CraftingConfig.BENCH_SKILLS).
 */
public class CraftingProgressionSystem extends EntityEventSystem<EntityStore, CraftRecipeEvent.Post> {

    public CraftingProgressionSystem() {
        super(CraftRecipeEvent.Post.class);
    }

    @Override
    public void handle(int index, @NonNullDecl ArchetypeChunk<EntityStore> archetypeChunk,
                       @NonNullDecl Store<EntityStore> store,
                       @NonNullDecl CommandBuffer<EntityStore> commandBuffer,
                       @NonNullDecl CraftRecipeEvent.Post event) {
        try {
            var recipe = event.getCraftedRecipe();
            if (recipe == null) return;
            var primary = recipe.getPrimaryOutput();
            String out = primary != null ? primary.getItemId() : null;

            Profession prof = null;
            AtelierRecipes.Entry entry = AtelierRecipes.byOutput(out);
            Atelier atelier = AtelierRecipes.atelierOf(entry);
            if (atelier != null) prof = atelier.profession();
            if (prof == null) {
                var benchReqs = recipe.getBenchRequirement();
                String benchId = benchReqs != null && benchReqs.length > 0 && benchReqs[0].id != null ? benchReqs[0].id.toLowerCase() : "";
                for (Map.Entry<String, Metier> e : CraftingConfig.BENCH_SKILLS.entrySet()) {
                    if (benchId.contains(e.getKey())) {
                        String p = Profession.ofMetier(e.getValue().name());
                        if (p != null) prof = Profession.valueOf(p);
                        break;
                    }
                }
            }
            if (prof == null) return;

            Ref<EntityStore> ref = archetypeChunk.getReferenceTo(index);
            Player player = store.getComponent(ref, Player.getComponentType());
            PlayerRef netRef = store.getComponent(ref, PlayerRef.getComponentType());
            PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
            if (player == null || data == null) return;

            int quantity = Math.max(1, event.getQuantity());
            int xp = (entry != null ? entry.xp() : 2) * quantity;
            PlayerLevelData copy = (PlayerLevelData) data.clone();
            String key = prof.name();
            int before = Profession.levelOf(copy.getProfessionXp(key));
            copy.setProfessionXp(key, copy.getProfessionXp(key) + xp);
            int after = Profession.levelOf(copy.getProfessionXp(key));
            commandBuffer.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), copy);

            if (after > before && netRef != null)
                NotificationHelper.sendNotification(netRef, "<color:gold>" + prof.label() + " : niveau " + after + " !</color>", NotificationStyle.Success);

            // double fabrication (pas l'equipement : sa rarete se tire chez les artisans)
            boolean equipment = out != null && com.eldanior.system.ateliers.CraftBonuses.isEquipment(out);
            float chance = Profession.doubleChance(before) / 100f;
            if (!equipment && chance > 0f && ThreadLocalRandom.current().nextFloat() < chance) {
                List<ItemStack> outputs = CraftingManager.getOutputItemStacks(recipe);
                for (ItemStack output : outputs)
                    if (!ItemStack.isEmpty(output)) Inv.of(player).getCombinedBackpackStorageHotbar().addItemStack(output);
                if (netRef != null)
                    NotificationHelper.sendNotification(netRef, "<color:gold>Double fabrication !</color> <color:white>(" + prof.label() + ")</color>",
                            NotificationStyle.Success);
            }
        } catch (Exception e) {
            EldaniorLogger.error("CraftingProgressionSystem", e);
        }
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Archetype.empty();
    }
}
