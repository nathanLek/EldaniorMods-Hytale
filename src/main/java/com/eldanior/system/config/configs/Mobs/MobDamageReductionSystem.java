package com.eldanior.system.config.configs.Mobs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.configs.MobXP;
import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.logger.HytaleLogger;

import javax.annotation.Nonnull;
import java.util.Objects;

public class MobDamageReductionSystem extends DamageEventSystem {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static final float MAX_LEVEL_GAP = 100f;
    private static final float MIN_DAMAGE = 1f;

    @Override
    public SystemGroup<EntityStore> getGroup() {
        return DamageModule.get().getFilterDamageGroup();
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.any();
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                       @Nonnull Store<EntityStore> store,
                       @Nonnull CommandBuffer<EntityStore> commandBuffer,
                       @Nonnull Damage damage) {

        Ref<EntityStore> targetRef = chunk.getReferenceTo(index);

        NPCComponent npc = store.getComponent(targetRef, Objects.requireNonNull(NPCComponent.getComponentType()));
        if (npc != null && com.eldanior.system.skills.runes.spells.RuneSpellRuntime.isSummonRole(npc.getNPCTypeId())) return;   // copies des sorts : pas de mise a l'echelle par niveau
        if (npc != null) {
            // CORRECTION ICI : On utilise IMobConfig au lieu de MobXP
            IMobConfig mobData = MobXP.getMobDataForId(npc.getNPCTypeId());
            if (mobData.isInvincible()) {
                damage.setAmount(0f);
                return;
            }
        }

        Damage.Source source = damage.getSource();

        if (!(source instanceof Damage.EntitySource entitySource)) return;

        Ref<EntityStore> attackerRef = entitySource.getRef();
        if (!attackerRef.isValid()) return;

        Player attackerPlayer = store.getComponent(attackerRef, Player.getComponentType());
        ComponentType<EntityStore, MobLevelData> mobLevelType = EldaniorSystem.get().getMobLevelDataType();

        // Familier : morsure selon son niveau et son age, puis PV virtuels (niveau) du monstre, comme pour les aventuriers
        com.eldanior.system.familiers.Familier pet = attackerPlayer == null ? com.eldanior.system.familiers.FamilierManager.petOf(attackerRef, store) : null;
        if (pet != null) {
            damage.setAmount(com.eldanior.system.familiers.FamilierManager.biteDamage(pet, damage.getAmount(), com.eldanior.system.util.DamageCauses.of(damage) != null ? com.eldanior.system.util.DamageCauses.of(damage).getId() : null));
            MobLevelData targetData = store.getComponent(targetRef, mobLevelType);
            if (targetData != null && targetData.isStatsApplied())
                damage.setAmount(damage.getAmount() / MobVirtualHPSystem.getHPMultiplier(targetData.getLevel(), getBaseHP(store, targetRef)));
            return;
        }

        // PNJ de poste qui frappe un monstre : les PV virtuels (niveau) du monstre comptent, comme contre un joueur
        NPCComponent attackerNpc = attackerPlayer == null ? store.getComponent(attackerRef, NPCComponent.getComponentType()) : null;
        if (attackerNpc != null && com.eldanior.system.guards.GuardType.fromRole(attackerNpc.getNPCTypeId()) != null
                && (npc == null || com.eldanior.system.guards.GuardType.fromRole(npc.getNPCTypeId()) == null)) {
            MobLevelData targetData = store.getComponent(targetRef, mobLevelType);
            if (targetData != null && targetData.isStatsApplied())
                damage.setAmount(damage.getAmount() / MobVirtualHPSystem.getHPMultiplier(targetData.getLevel(), getBaseHP(store, targetRef)));
            return;
        }

        // Gardes de zone : leurs PV virtuels (niveau) comptent aussi contre les monstres, pas seulement contre les joueurs
        if (attackerPlayer == null && npc != null && com.eldanior.system.guards.GuardType.fromRole(npc.getNPCTypeId()) != null) {
            MobLevelData guardData = store.getComponent(targetRef, mobLevelType);
            if (guardData != null && guardData.isStatsApplied())
                damage.setAmount(damage.getAmount() / MobVirtualHPSystem.getHPMultiplier(guardData.getLevel(), getBaseHP(store, targetRef)));
            return;
        }

        if (attackerPlayer != null) {
            MobLevelData mobData = store.getComponent(targetRef, mobLevelType);
            if (mobData == null || !mobData.isStatsApplied()) return;

            PlayerLevelData playerData = store.getComponent(attackerRef, EldaniorSystem.get().getPlayerLevelDataType());
            int playerLevel = (playerData != null) ? playerData.getLevel() : 1;
            int mobLevel = mobData.getLevel();

            float baseHP = getBaseHP(store, targetRef);
            float multiplier = MobVirtualHPSystem.getHPMultiplier(mobLevel, baseHP);
            float originalDamage = damage.getAmount();

            float finalDamage = computeFinalDamage(originalDamage, multiplier, playerLevel, mobLevel);
            damage.setAmount(finalDamage);

            LOGGER.atFine().log("[DamageReduction] Lv." + playerLevel + " vs " + mobData.getMobTypeId()
                    + " Lv." + mobLevel + " | Brut:" + originalDamage + " → Final:" + finalDamage
                    + " (multiplier:" + multiplier + ")");
        }
    }

    /**
     * Ecart de niveau (2026-12-21, docs/plan-degats-rarete.md) : l'avantage du joueur grandit avec son avance jusqu'a
     * GAP_FULL niveaux et plafonne a x GAP_MAX_BONUS ; le monstre garde toujours ses PV virtuels. Avant, a 100 niveaux
     * d'avance il n'avait plus que ses PV reels et fondait en un coup, quelle que soit l'arme.
     */
    private static final float GAP_FULL = 300f, GAP_MAX_BONUS = 3f;

    private float computeFinalDamage(float originalDamage, float multiplier, int playerLevel, int mobLevel) {
        float levelGap = playerLevel - mobLevel;
        float bonus = levelGap > 0 ? 1f + (GAP_MAX_BONUS - 1f) * Math.min(1f, levelGap / GAP_FULL) : 1f;
        float reducedDamage = originalDamage / Math.max(0.01f, multiplier) * bonus;

        if (levelGap > -MAX_LEVEL_GAP && reducedDamage < MIN_DAMAGE) {
            return MIN_DAMAGE;
        }

        return reducedDamage;
    }

    private float getBaseHP(Store<EntityStore> store, Ref<EntityStore> mobRef) {
        EntityStatMap statMap = store.getComponent(mobRef,
                EntityStatsModule.get().getEntityStatMapComponentType());

        if (statMap != null) {
            int healthIndex = DefaultEntityStatTypes.getHealth();
            if (statMap.get(healthIndex) != null) {
                return Objects.requireNonNull(statMap.get(healthIndex)).getMax();
            }
        }
        return 100.0f;
    }
}