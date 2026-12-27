package com.eldanior.system.TreasureChest.events;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.systems.LuckSystem;
import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.TreasureChest.components.OpenedContainerComponent;
import com.eldanior.system.TreasureChest.components.PlayerChestData;
import com.eldanior.system.TreasureChest.resources.TreasureChestTemplate;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import org.joml.Vector3i;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class TreasureChestInteractEvent extends EntityEventSystem<EntityStore, UseBlockEvent.Pre> {

    public TreasureChestInteractEvent() {
        super(UseBlockEvent.Pre.class);
    }

    @Override
    public void handle(int index, @NonNullDecl ArchetypeChunk<EntityStore> archetypeChunk, @NonNullDecl Store<EntityStore> store, @NonNullDecl CommandBuffer<EntityStore> commandBuffer, @NonNullDecl UseBlockEvent.Pre event) {
        Ref<EntityStore> playerRef = event.getContext().getEntity();
        Player player = store.getComponent(playerRef, Player.getComponentType());
        if (player == null) return;

        Vector3i target = event.getTargetBlock();
        World world = player.getWorld();

        if (world == null) return;
        ItemContainerBlock container = BlockModule.getComponent(
                ItemContainerBlock.getComponentType(),
                world,
                target.x(), target.y(), target.z()
        );
        if (container == null) return;

        TreasureChestTemplate template = world.getChunkStore().getStore().getResource(EldaniorSystem.CHEST_TEMPLATE_TYPE);

        if (!event.getInteractionType().toString().equals("Use")) return;
        if (!template.hasTemplate(target.x(), target.y(), target.z())) return;

        String worldName = world.getName();
        UUID opener = com.eldanior.system.util.Players.uuid(playerRef, store);
        // Plusieurs joueurs (2026-12-15) : le coffre du monde est UN seul inventaire, mais son butin est propre a chaque
        // joueur. Un seul joueur le fouille a la fois, sinon le butin de l'un est remplace par celui de l'autre et le
        // OpenedContainerComponent etait ajoute deux fois (« Entity already contains component » = monde plante).
        if (store.getComponent(playerRef, EldaniorSystem.OPENED_CONTAINER_TYPE) != null) {
            // fouille precedente pas encore traitee par TreasureContainerMonitoringSystem : on ignore ce clic
            event.setCancelled(true);
            return;
        }
        String key = lockKey(worldName, target.x(), target.y(), target.z());
        if (isBusy(key, opener, container)) {
            event.setCancelled(true);
            PlayerRef busy = store.getComponent(playerRef, PlayerRef.getComponentType());
            if (busy != null) NotificationHelper.sendNotification(busy,
                    "<color:red>Un autre joueur fouille déjà ce coffre.</color> <color:gray>Attendez qu'il le referme.</color>",
                    NotificationStyle.Warning);
            return;
        }

        PlayerChestData playerData = store.getComponent(playerRef, EldaniorSystem.get().getPlayerChestDataType());
        if (playerData == null) {
            playerData = new PlayerChestData();
            commandBuffer.putComponent(playerRef, EldaniorSystem.get().getPlayerChestDataType(), playerData);
        }

        // coffre de boss (BossChests) : au premier arrive ; sa premiere ouverture = butin neuf, meme si un ancien a ete fouille ici
        var claim = com.eldanior.system.TreasureChest.BossChests.claim(world, target.x(), target.y(), target.z(), opener);
        if (claim == com.eldanior.system.TreasureChest.BossChests.Claim.TAKEN) {
            event.setCancelled(true);
            PlayerRef taken = store.getComponent(playerRef, PlayerRef.getComponentType());
            if (taken != null) NotificationHelper.sendNotification(taken, "<color:red>Ce coffre a déjà été pris par un autre joueur.</color>",
                    NotificationStyle.Warning);
            return;
        }
        if (claim == com.eldanior.system.TreasureChest.BossChests.Claim.FIRST) {
            playerData.resetChest(target.x(), target.y(), target.z(), worldName);
            var lvl = store.getComponent(playerRef, EldaniorSystem.get().getPlayerLevelDataType());
            if (lvl != null) com.eldanior.system.titles.Counters.add(lvl, "coffre_boss", 1);   // titre Premier Arrivé (2026-12-20)
        }
        List<ItemStack> savedInventory = playerData.getInventory(target.x(), target.y(), target.z(), worldName);
        boolean discovered = playerData.isDiscovered(target.x(), target.y(), target.z(), worldName);

        SimpleItemContainer itemContainer = container.getItemContainer();

        if (savedInventory == null || savedInventory.isEmpty()) {
            String droplist = template.getDropList(target.x(), target.y(), target.z());

            long currentTime = System.currentTimeMillis();
            long lastLootTime = playerData.getLastLootTime(target.x(), target.y(), target.z(), worldName);
            long cooldownMillis = com.eldanior.system.TreasureChest.ChestLoot.cooldownMillis(droplist);

            if (!discovered || (currentTime - lastLootTime) >= cooldownMillis) {
                // Tirage des coffres (refonte du 2026-11-25, ChestLoot) : famille, rang, objet ; Chance du joueur = objet de plus
                PlayerLevelData levelData = store.getComponent(playerRef, EldaniorSystem.get().getPlayerLevelDataType());
                float luck = LuckSystem.getLootQualityBonus(levelData);
                List<ItemStack> finalSelection = new ArrayList<>(com.eldanior.system.TreasureChest.ChestLoot.generate(droplist, luck));

                if (!finalSelection.isEmpty()) {
                    shuffleAndFill(itemContainer, finalSelection);

                    playerData.setDiscovered(target.x(), target.y(), target.z(), worldName, true);
                    playerData.setInventory(target.x(), target.y(), target.z(), worldName, finalSelection);
                    playerData.setLastLootTime(target.x(), target.y(), target.z(), worldName, currentTime);
                    commandBuffer.replaceComponent(playerRef, EldaniorSystem.get().getPlayerChestDataType(), playerData);

                    // Incrementer le compteur de coffres du profil AVANT la quete
                    if (levelData != null) {
                        levelData.addChestDiscovered();
                        // Progression skills de loot/chance à l'ouverture d'un coffre
                        for (var passive : levelData.getActivePassives()) {
                            String pName = passive.name();
                            if ("GOOD_OMEN".equals(pName) || "TREASURE_HUNTER".equals(pName)) {
                                levelData.addSkillProc(pName);
                            }
                        }
                        commandBuffer.replaceComponent(playerRef, EldaniorSystem.get().getPlayerLevelDataType(), levelData);
                    }

                    // Progression quete exploration
                    try {
                        com.hypixel.hytale.server.core.universe.PlayerRef pRefQ = store.getComponent(playerRef, com.hypixel.hytale.server.core.universe.PlayerRef.getComponentType());
                        if (pRefQ != null) {
                            java.util.UUID pUUID = pRefQ.getUuid();
                            com.eldanior.system.quest.QuestManager.onChestDiscovered(pUUID);
                        }
                    } catch (Exception e) { EldaniorLogger.error("TreasureChestInteractEvent", e); }

                    String msgSuccess = "<color:gold>Trésor découvert !</color> <color:gray>(+" + finalSelection.size() + " objets)</color>";
                    PlayerRef pRef = store.getComponent(playerRef, PlayerRef.getComponentType());
                    if (pRef == null) return;
                    NotificationHelper.sendNotification(pRef, msgSuccess, NotificationStyle.Success);
                }
            } else {
                itemContainer.clear();

                long timeLeftSeconds = (cooldownMillis - (currentTime - lastLootTime)) / 1000;
                long minutes = timeLeftSeconds / 60;
                long seconds = timeLeftSeconds % 60;
                String timeFormatted = (minutes > 0 ? minutes + "m " : "") + seconds + "s";

                String msgCooldown = "<color:red>Ce coffre est vide...</color> <color:gray>(Recharge dans " + timeFormatted + ")</color>";
                PlayerRef pRef = store.getComponent(playerRef, PlayerRef.getComponentType());
                if (pRef == null) return;
                NotificationHelper.sendNotification(pRef, msgCooldown, NotificationStyle.Warning);
            }
        } else {
            fillFixed(itemContainer, savedInventory);
        }

        if (opener != null) LOCKS.put(key, new Lock(opener, System.currentTimeMillis()));
        commandBuffer.putComponent(playerRef, EldaniorSystem.OPENED_CONTAINER_TYPE,
                new OpenedContainerComponent(target.x(), target.y(), target.z()));
    }

    /** Qui fouille quel coffre : posee a l'ouverture, levee par TreasureContainerMonitoringSystem a la fermeture. */
    private record Lock(UUID player, long since) {}
    private static final java.util.Map<String, Lock> LOCKS = new java.util.concurrent.ConcurrentHashMap<>();
    /** Sans fenetre ouverte, un verrou plus vieux que ca est perime (deconnexion, ouverture refusee par le moteur). */
    private static final long LOCK_GRACE_MS = 3000;

    private static String lockKey(String world, int x, int y, int z) {
        return world + ":" + x + ":" + y + ":" + z;
    }

    private static boolean isBusy(String key, UUID opener, ItemContainerBlock container) {
        // fenetre deja ouverte par un autre joueur
        for (UUID viewer : container.getWindows().keySet())
            if (!viewer.equals(opener)) return true;
        // ouvert dans le meme instant par un autre joueur, fenetre pas encore creee
        Lock lock = LOCKS.get(key);
        if (lock == null || lock.player().equals(opener)) return false;
        if (container.getWindows().containsKey(lock.player())) return true;
        return System.currentTimeMillis() - lock.since() < LOCK_GRACE_MS;
    }

    /** Fin de fouille du joueur : le coffre redevient libre (s'il est toujours a lui). */
    public static void release(String world, int x, int y, int z, UUID player) {
        String key = lockKey(world, x, y, z);
        Lock lock = LOCKS.get(key);
        if (lock != null && (player == null || lock.player().equals(player))) LOCKS.remove(key, lock);
    }

    private void fillFixed(SimpleItemContainer itemContainer, List<ItemStack> items) {
        itemContainer.clear();
        for (int i = 0; i < itemContainer.getCapacity() && i < items.size(); i++) {
            if (items.get(i) != null) itemContainer.setItemStackForSlot((short) i, items.get(i));
        }
    }

    private void shuffleAndFill(SimpleItemContainer itemContainer, List<ItemStack> stacks) {
        short capacity = itemContainer.getCapacity();
        List<Short> slots = new ArrayList<>();
        for (short s = 0; s < capacity; s++) slots.add(s);
        Collections.shuffle(slots, ThreadLocalRandom.current());

        itemContainer.clear();
        for (int idx = 0; idx < stacks.size() && idx < slots.size(); idx++) {
            if (stacks.get(idx) != null) {
                itemContainer.setItemStackForSlot(slots.get(idx), stacks.get(idx));
                EldaniorLogger.debug("Ajout item: " + stacks.get(idx).getItemId());
            }
        }
    }

    @Override
    public Query<EntityStore> getQuery() { return Archetype.empty(); }
}