package com.eldanior.system.skills.system;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.PassiveHooks;
import com.eldanior.system.skills.skillsInteraction.PassiveNotifier;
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
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.joml.Vector3i;

import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.eldanior.system.util.Players;

/**
 * Passifs de recolte (2026-11-29) :
 *  - Bucheron : en cassant un tronc (Wood_&lt;Arbre>_Trunk...), chance d'une buche Wood_&lt;Arbre>_Trunk de plus ;
 *  - Main Verte : en recoltant une culture mure (etat StageFinal, cassee ou recoltee avec F), chance d'un
 *    Plant_Crop_&lt;Plante>_Item de plus.
 * L'objet n'est donne qu'a la fin du tick, si le bloc a bien change (recolte refusee : rien).
 */
public final class GatherPassiveEvents {

    private GatherPassiveEvents() {}

    private static final Pattern TRUNK = Pattern.compile("^\\*?Wood_([A-Za-z0-9]+)_Trunk(?:_Full|_Half)?$");
    private static final Pattern CROP = Pattern.compile("Plant_Crop_([A-Za-z0-9]+)_Block");

    /** Casse d'un bloc : troncs et cultures mures. */
    public static class Break extends EntityEventSystem<EntityStore, BreakBlockEvent> {
        public Break() { super(BreakBlockEvent.class); }

        @Override
        public void handle(int index, @NonNullDecl ArchetypeChunk<EntityStore> chunk, @NonNullDecl Store<EntityStore> store,
                           @NonNullDecl CommandBuffer<EntityStore> cb, @NonNullDecl BreakBlockEvent event) {
            if (!event.isCancelled()) gather(index, chunk, store, cb, event.getBlockType(), event.getTargetBlock(), true);
        }

        @Override
        public Query<EntityStore> getQuery() { return Archetype.empty(); }
    }

    /** Recolte avec F (utilisation du bloc) : cultures mures seulement. */
    public static class Use extends EntityEventSystem<EntityStore, UseBlockEvent.Post> {
        public Use() { super(UseBlockEvent.Post.class); }

        @Override
        public void handle(int index, @NonNullDecl ArchetypeChunk<EntityStore> chunk, @NonNullDecl Store<EntityStore> store,
                           @NonNullDecl CommandBuffer<EntityStore> cb, @NonNullDecl UseBlockEvent.Post event) {
            gather(index, chunk, store, cb, event.getBlockType(), event.getTargetBlock(), false);
        }

        @Override
        public Query<EntityStore> getQuery() { return Archetype.empty(); }
    }

    private static void gather(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store, CommandBuffer<EntityStore> cb,
                               BlockType type, Vector3i target, boolean broken) {
        String blockId = type != null ? type.getId() : null;
        if (blockId == null || target == null) return;
        PassiveSkill skill;
        String itemId;
        Matcher wood = TRUNK.matcher(blockId);
        if (broken && wood.matches()) {
            skill = PassiveSkill.LUMBERJACK;
            itemId = "Wood_" + wood.group(1) + "_Trunk";
        } else {
            Matcher crop = CROP.matcher(blockId);
            if (!blockId.contains("StageFinal") || !crop.find()) return;
            skill = PassiveSkill.GREEN_THUMB;
            itemId = "Plant_Crop_" + crop.group(1) + "_Item";
        }
        Player player = chunk.getComponent(index, Player.getComponentType());
        World world = player != null ? player.getWorld() : null;
        if (world == null) return;
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        float chance = PassiveHooks.value(data, skill);
        if (chance <= 0 || ThreadLocalRandom.current().nextFloat() * 100f >= chance) return;
        if (Item.getAssetMap().getAsset(itemId) == null) return;
        Vector3i at = new Vector3i(target);
        cb.run(s -> {
            try {
                if (!ref.isValid()) return;
                BlockType now = WorldBlockUtil.getBlockType(world, at.x, at.y, at.z);
                if (now != null && blockId.equals(now.getId())) return;                // le bloc n'a pas change : rien
                Players.giveOrDrop(ref, s, player, new ItemStack(itemId, 1));
                data.addSkillProc(skill.name());
                PassiveNotifier.passive(ref, s, skill);
            } catch (Exception e) {
                EldaniorLogger.error("Passif de recolte", e);
            }
        });
    }

}
