package com.eldanior.system.skills.system;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.PassiveHooks;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.eldanior.system.util.WorldBlockUtil;
import com.hypixel.hytale.component.Archetype;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.BreakBlockEvent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.joml.Vector3i;

import java.util.concurrent.ThreadLocalRandom;
import com.eldanior.system.util.Players;

/**
 * Prospecteur (passif, 2026-11-29) : en cassant un filon (bloc Ore_&lt;Metal>_&lt;Roche>), chance d'obtenir un minerai
 * Ore_&lt;Metal> de plus. Le minerai n'est donne qu'a la fin du tick, si le bloc a bien disparu (casse refusee par une
 * parcelle, un presentoir... : rien).
 */
public class ProspectorBreakEvent extends EntityEventSystem<EntityStore, BreakBlockEvent> {

    public ProspectorBreakEvent() { super(BreakBlockEvent.class); }

    @Override
    public void handle(int index, @NonNullDecl ArchetypeChunk<EntityStore> chunk, @NonNullDecl Store<EntityStore> store,
                       @NonNullDecl CommandBuffer<EntityStore> cb, @NonNullDecl BreakBlockEvent event) {
        if (event.isCancelled()) return;
        BlockType type = event.getBlockType();
        String blockId = type != null ? type.getId() : null;
        if (blockId == null || !blockId.startsWith("Ore_")) return;
        Player player = chunk.getComponent(index, Player.getComponentType());
        World world = player != null ? player.getWorld() : null;
        if (world == null) return;
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        float chance = PassiveHooks.value(data, PassiveSkill.PROSPECTOR);
        if (chance <= 0 || ThreadLocalRandom.current().nextFloat() * 100f >= chance) return;
        String[] parts = blockId.split("_");
        if (parts.length < 2) return;
        String oreItem = "Ore_" + parts[1];
        if (Item.getAssetMap().getAsset(oreItem) == null) return;
        Vector3i at = new Vector3i(event.getTargetBlock());
        cb.run(s -> {
            try {
                if (!ref.isValid()) return;
                BlockType now = WorldBlockUtil.getBlockType(world, at.x, at.y, at.z);
                if (now != null && blockId.equals(now.getId())) return;               // le bloc est toujours la : casse refusee
                Players.giveOrDrop(ref, s, player, new ItemStack(oreItem, 1));
                data.addSkillProc(PassiveSkill.PROSPECTOR.name());
                com.eldanior.system.skills.skillsInteraction.PassiveNotifier.passive(ref, s, PassiveSkill.PROSPECTOR);
            } catch (Exception e) {
                EldaniorLogger.error("Prospecteur", e);
            }
        });
    }

    @Override
    public Query<EntityStore> getQuery() { return Archetype.empty(); }
}
