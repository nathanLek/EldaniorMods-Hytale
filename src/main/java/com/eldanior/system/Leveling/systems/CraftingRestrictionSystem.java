package com.eldanior.system.Leveling.systems;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.config.CraftingConfig;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.Metier;
import com.eldanior.system.util.WorldBlockUtil;
import com.hypixel.hytale.builtin.crafting.component.BenchBlock;
import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import org.joml.Vector3i;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import java.util.Map;

/**
 * Restriction d'acces aux benchs d'artisanat.
 *
 * - Etablis du jeu (Bench_WorkBench, Bench_Furnace, feu de camp...) : BLOQUES pour tous depuis le 2026-12-07 ; on fabrique
 *   aux etablis d'atelier (ateliers/Etablis, EtabliEvents) ou chez le PNJ Artisan.
 * - Etablis du mod portant un Bench du jeu (CraftingConfig.MOD_BENCHES, Forge Divine) : competence specifique OU Artisanat
 */
public class CraftingRestrictionSystem extends EntityEventSystem<EntityStore, UseBlockEvent.Pre> {

    public CraftingRestrictionSystem() {
        super(UseBlockEvent.Pre.class);
    }

    @Override
    public void handle(int index, @NonNullDecl ArchetypeChunk<EntityStore> archetypeChunk,
                       @NonNullDecl Store<EntityStore> store,
                       @NonNullDecl CommandBuffer<EntityStore> commandBuffer,
                       @NonNullDecl UseBlockEvent.Pre event) {

        Ref<EntityStore> playerEntityRef = event.getContext().getEntity();
        Player player = store.getComponent(playerEntityRef, Player.getComponentType());
        PlayerRef netRef = store.getComponent(playerEntityRef, PlayerRef.getComponentType());

        if (player == null || netRef == null) return;
        if (!event.getInteractionType().toString().equals("Use")) return;

        Vector3i target = event.getTargetBlock();

        if (player.getWorld() == null) return;
        BenchBlock benchComponent = BlockModule.getComponent(
                BenchBlock.getComponentType(),
                player.getWorld(), target.x(), target.y(), target.z()
        );

        if (benchComponent == null) return;

        // Recuperer le nom du bench via le BlockType
        String benchName = "";
        try {
            benchName = WorldBlockUtil.getBlockType(player.getWorld(), target.x(), target.y(), target.z())
                    .getId().toLowerCase();
        } catch (Exception e) {
            EldaniorLogger.error("CraftingRestrictionSystem: failed to get bench name", e);
        }

        EldaniorLogger.debug("[Craft] Bench detecte: '" + benchName + "'");

        // Etablis du jeu : bloques pour tous (2026-12-07), seuls ceux du mod restent ouverts
        if (!CraftingConfig.MOD_BENCHES.contains(benchName)) {
            event.setCancelled(true);
            NotificationHelper.sendNotification(netRef,
                    "<color:red>Les établis du jeu ne servent plus.</color> Travaillez à un établi d'atelier (vendu par les "
                            + "artisans) avec la compétence du métier, ou parlez à un artisan : il fabrique pour vous.",
                    NotificationStyle.Warning);
            return;
        }
        if (benchName.equals("bench_class_system")) return;                          // Statue des Classes : sa propre fenetre

        // Recuperer les donnees du joueur
        PlayerLevelData playerData = store.getComponent(playerEntityRef, EldaniorSystem.get().getPlayerLevelDataType());
        if (playerData == null) {
            event.setCancelled(true);
            NotificationHelper.sendNotification(netRef,
                    "<color:red>Vous devez apprendre un metier pour utiliser ceci !</color>",
                    NotificationStyle.Warning);
            return;
        }

        // Metier "Artisanat" (passe-partout) : acces a tous les etablis, sauf la Forge divine (son metier seul)
        if (!benchName.contains("forge_divine") && playerData.hasMetier(Metier.ARTISANAT)) return;

        // Chercher la competence specifique pour ce bench
        Metier requiredSkill = null;
        String skillName = "";
        for (Map.Entry<String, Metier> entry : CraftingConfig.BENCH_SKILLS.entrySet()) {
            if (benchName.contains(entry.getKey())) {
                requiredSkill = entry.getValue();
                skillName = entry.getValue().getDisplayName();
                break;
            }
        }

        if (requiredSkill == null) {
            // Bench inconnu, pas dans la liste → bloquer par defaut (securite)
            event.setCancelled(true);
            NotificationHelper.sendNotification(netRef,
                    "<color:red>Competence requise pour utiliser cet etabli !</color>",
                    NotificationStyle.Warning);
            return;
        }

        boolean hasSpecificSkill = playerData.hasMetier(requiredSkill);

        if (!hasSpecificSkill) {
            event.setCancelled(true);
            NotificationHelper.sendNotification(netRef,
                    "<color:red>Vous devez apprendre </color><color:gold>" + skillName +
                            "</color><color:red> pour utiliser cet etabli !</color>",
                    NotificationStyle.Warning);
        }
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Archetype.empty();
    }
}
