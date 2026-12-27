package com.eldanior.system.config.configs.system;

import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;

import javax.annotation.Nonnull;
import java.util.Objects;

public class MobDeathCheckSystem extends EntityTickingSystem<EntityStore> {

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                     @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> commandBuffer) {

        if (!com.eldanior.system.util.TickGate.every(store, chunk.getReferenceTo(index), 0.5f)) return;

        Ref<EntityStore> mobRef = chunk.getReferenceTo(index);
        if (!mobRef.isValid()) return;

        NPCComponent npc = store.getComponent(mobRef, Objects.requireNonNull(NPCComponent.getComponentType()));
        if (npc == null) return;

        EntityStatMap statMap = store.getComponent(mobRef,
                EntityStatsModule.get().getEntityStatMapComponentType());

        if (statMap == null) return;

        int healthIndex = DefaultEntityStatTypes.getHealth();
        if (statMap.get(healthIndex) == null) return;

        float currentHP = Objects.requireNonNull(statMap.get(healthIndex)).get();
        float maxHPFromGetMax = Objects.requireNonNull(statMap.get(healthIndex)).getMax();

        if (currentHP <= 0) {
            if (com.eldanior.system.config.EldaniorLogger.isDebugMode()) com.eldanior.system.config.EldaniorLogger.debug("[DeathCheck] Mob invulnérable détecté ! Type: " + npc.getNPCTypeId() + " HP: " + currentHP + "/" + maxHPFromGetMax + " - KILL forcé");
            commandBuffer.removeEntity(mobRef, RemoveReason.REMOVE);
            return;
        }

        if (currentHP > maxHPFromGetMax) {
            com.eldanior.system.config.EldaniorLogger.warn("[DeathCheck] HP corrompus : " + npc.getNPCTypeId() + " " + currentHP + "/" + maxHPFromGetMax + " - Correction");
            statMap.setStatValue(healthIndex, maxHPFromGetMax);
            commandBuffer.putComponent(mobRef,
                    EntityStatsModule.get().getEntityStatMapComponentType(),
                    statMap);
        }
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return Objects.requireNonNull(NPCComponent.getComponentType());
    }
}