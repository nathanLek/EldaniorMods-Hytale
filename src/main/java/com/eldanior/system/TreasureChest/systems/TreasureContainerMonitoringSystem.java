package com.eldanior.system.TreasureChest.systems;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.TreasureChest.components.OpenedContainerComponent;
import com.eldanior.system.TreasureChest.components.PlayerChestData;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class TreasureContainerMonitoringSystem extends EntityTickingSystem<EntityStore> {

    private final ComponentType<EntityStore, OpenedContainerComponent> containerComponentType;

    public TreasureContainerMonitoringSystem(ComponentType<EntityStore, OpenedContainerComponent> type) {
        this.containerComponentType = type;
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> archetypeChunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        Ref<EntityStore> playerRef = archetypeChunk.getReferenceTo(index);
        OpenedContainerComponent monitor = archetypeChunk.getComponent(index, this.containerComponentType);
        Player player = archetypeChunk.getComponent(index, Player.getComponentType());

        if (player == null || monitor == null) return;

        World world = player.getWorld();

        // ✅ Utilisation de TA méthode (issue de TreasureChestBreakBlockEvent) au lieu de world.getState()
        assert world != null;
        ItemContainerBlock container = BlockModule.getComponent(
                ItemContainerBlock.getComponentType(), world, monitor.getX(), monitor.getY(), monitor.getZ()
        );

        // la fenetre de CE joueur (les fenetres sont rangees par UUID de joueur), pas celle d'un autre
        java.util.UUID uuid = com.eldanior.system.util.Players.uuid(playerRef, store);
        boolean stillOpen = container != null && (uuid != null
                ? container.getWindows().containsKey(uuid)
                : !container.getWindows().isEmpty());
        // coffre de boss vide : sa fenetre se ferme seule, puis il disparait (BossChests, 2026-12-14)
        if (stillOpen) com.eldanior.system.TreasureChest.BossChests.checkEmpty(world, monitor.getX(), monitor.getY(), monitor.getZ(), container);

        if (!stillOpen) {
            PlayerChestData playerChestData = store.getComponent(playerRef, EldaniorSystem.get().getPlayerChestDataType());

            if (container != null) {
                if (playerChestData != null) {
                    List<ItemStack> itemsRemaining = new ArrayList<>();

                    // CORRECTION ICI : On utilise la capacité de l'inventaire interne, pas celle du bloc
                    ItemContainer itemContainer = container.getItemContainer();

                    if (itemContainer != null) {
                        for (short i = 0; i < itemContainer.getCapacity(); i++) {
                            // Slot vide -> null (et non ItemStack.EMPTY, refuse a la relecture) pour garder les positions
                            ItemStack stack = itemContainer.getItemStack(i);
                            itemsRemaining.add(ItemStack.isEmpty(stack) ? null : stack);
                        }

                        // coffre de boss (BossChests) : fouille finie, le reste part dans le sac du joueur
                        if (com.eldanior.system.TreasureChest.BossChests.onSearched(world, monitor.getX(), monitor.getY(), monitor.getZ(),
                                playerRef, store, itemsRemaining)) itemsRemaining.clear();
                        // MISE À JOUR DE LA PERSISTANCE (Si vide, on enregistre une liste vide)
                        if (itemsRemaining.stream().allMatch(java.util.Objects::isNull)) itemsRemaining.clear();
                        playerChestData.setInventory(monitor.getX(), monitor.getY(), monitor.getZ(), world.getName(), itemsRemaining);
                        commandBuffer.replaceComponent(playerRef, EldaniorSystem.get().getPlayerChestDataType(), playerChestData);

                        // On nettoie le monde physique
                        itemContainer.clear();
                    }
                }
            }
            com.eldanior.system.TreasureChest.events.TreasureChestInteractEvent.release(world.getName(),
                    monitor.getX(), monitor.getY(), monitor.getZ(), uuid);
            commandBuffer.tryRemoveComponent(playerRef, this.containerComponentType);
        }
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(Player.getComponentType(), this.containerComponentType);
    }
}