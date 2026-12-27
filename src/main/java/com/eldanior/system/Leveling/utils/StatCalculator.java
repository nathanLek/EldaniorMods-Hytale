package com.eldanior.system.Leveling.utils;

import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.classes.ClassManager;
import com.eldanior.system.classes.models.ClassModel;
import com.eldanior.system.config.configs.StatConfig;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.MovementSettings;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementManager;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.entitystats.modifier.Modifier;
import com.hypixel.hytale.server.core.modules.entitystats.modifier.StaticModifier;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;


public class StatCalculator {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    public static void updatePlayerStats(Ref<EntityStore> playerRef, Store<EntityStore> store, PlayerLevelData data) {
        if (data == null) return;

        EntityStatMap statMap = store.getComponent(playerRef, EntityStatsModule.get().getEntityStatMapComponentType());

        if (statMap == null) {
            LOGGER.atWarning().log("[StatCalculator] statMap null pour ce joueur.");
            return;
        }

        ClassModel model = ClassManager.get(data.getPlayerClassId());

        boolean statMapChanged = false;
        for (StatConfig config : StatConfig.values()) {
            boolean changed = applyStat(statMap, store, playerRef, config, data, model);
            if (changed) statMapChanged = true;
        }

        // Ginsengs millenaire et de dix mille ans (2026-12-20, Elixirs) : vie et endurance maximales permanentes
        statMapChanged |= applyPermanent(statMap, DefaultEntityStatTypes.getHealth(), com.eldanior.system.skills.runes.spells.Elixirs.permHealth(data));
        statMapChanged |= applyPermanent(statMap, DefaultEntityStatTypes.getStamina(), com.eldanior.system.skills.runes.spells.Elixirs.permStamina(data));

        if (statMapChanged) {
            syncStatMap(store, playerRef, statMap);
        }
    }

    private static final String ELIXIR_MODIFIER = "Eldanior_Elixirs";

    /** Multiplicateur permanent du maximum d'une stat (1 = rien) ; true si le modificateur a change. */
    private static boolean applyPermanent(EntityStatMap statMap, int statId, float mult) {
        EntityStatValue v = statMap.get(statId);
        if (v == null) return false;
        boolean had = v.getModifier(ELIXIR_MODIFIER) != null;
        if (!had && mult <= 1.0001f) return false;
        statMap.removeModifier(statId, ELIXIR_MODIFIER);
        if (mult > 1.0001f)
            statMap.putModifier(statId, ELIXIR_MODIFIER, new StaticModifier(Modifier.ModifierTarget.MAX, StaticModifier.CalculationType.MULTIPLICATIVE, mult));
        return true;
    }

    private static boolean applyStat(EntityStatMap statMap, Store<EntityStore> store, Ref<EntityStore> playerRef,
                                     StatConfig config, PlayerLevelData data, ClassModel model) {

        if (config.getType() == StatConfig.StatType.ATTRIBUTE) {

            EntityStatValue statValue = statMap.get(config.getStatId());
            if (statValue == null) return false;

            float oldMax  = statValue.getMax();
            float currentVal = statValue.get();

            float bonus = config.getFinalValue(data, model) - config.getBaseValue();

            statMap.removeModifier(config.getStatId(), config.getModifierKey());

            if (bonus > 0) {
                statMap.putModifier(config.getStatId(), config.getModifierKey(),
                        new StaticModifier(Modifier.ModifierTarget.MAX, StaticModifier.CalculationType.ADDITIVE, bonus));
            }

            float newMax = statValue.getMax();
            float restoredValue = (newMax > oldMax)
                    ? Math.min(newMax, currentVal + (newMax - oldMax))
                    : currentVal;

            if (statValue.get() != restoredValue) {
                statMap.setStatValue(config.getStatId(), restoredValue);
            }

            return true;
        } else if (config.getType() == StatConfig.StatType.MOVEMENT_SPEED
                || config.getType() == StatConfig.StatType.MOVEMENT_JUMP) {

            MovementManager manager = store.getComponent(playerRef, MovementManager.getComponentType());
            if (manager == null) return false;
            MovementSettings settings = manager.getSettings();
            if (settings == null) return false;

            boolean changed = false;

            if (config.getType() == StatConfig.StatType.MOVEMENT_SPEED) {
                float newSpeed = config.getFinalValue(data, model);

                if (Math.abs(settings.forwardSprintSpeedMultiplier - newSpeed) > 0.001f) {
                    settings.forwardSprintSpeedMultiplier = newSpeed;
                    settings.strafeRunSpeedMultiplier     = newSpeed;
                    changed = true;
                }
            } else {
                float newJump = config.getFinalValue(data, model);

                if (Math.abs(settings.jumpForce - newJump) > 0.01f) {
                    settings.jumpForce = newJump;
                    changed = true;
                }
            }

            if (changed) {
                store.putComponent(playerRef, MovementManager.getComponentType(), manager);
                syncMovement(store, playerRef, manager);
            }
        }

        return false;
    }

    /** Envoie la table de stats au client (EntityStatMap.update, appel direct : plus de recherche par reflexion). */
    private static void syncStatMap(Store<EntityStore> store, Ref<EntityStore> entityRef, EntityStatMap statMap) {
        try {
            if (store.getComponent(entityRef, PlayerRef.getComponentType()) == null) return;     // joueurs seulement
            statMap.update();
        } catch (Exception e) {
            LOGGER.atWarning().log("[StatCalculator] syncStatMap échoué : " + e.getMessage());
        }
    }

    /** Envoie les reglages de deplacement au client du joueur. */
    private static void syncMovement(Store<EntityStore> store, Ref<EntityStore> entityRef, MovementManager manager) {
        try {
            PlayerRef playerRef = store.getComponent(entityRef, PlayerRef.getComponentType());
            if (playerRef == null) return;
            manager.update(playerRef.getPacketHandler());
        } catch (Exception e) { EldaniorLogger.error("StatCalculator", e); }
    }
}