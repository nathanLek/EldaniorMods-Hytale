package com.eldanior.system.config.configs.system;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.configs.MobXP;
import com.eldanior.system.config.configs.Mobs.IMobConfig;
import com.eldanior.system.config.configs.Mobs.MobLevelData;
import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;

import javax.annotation.Nonnull;
import java.util.Objects;

public class MobNameplateUpdateOnDamageSystem extends DamageEventSystem {

    @Override
    public SystemGroup<EntityStore> getGroup() {
        return DamageModule.get().getInspectDamageGroup();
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
        if (npc == null || com.eldanior.system.skills.runes.spells.RuneSpellRuntime.isSummonRole(npc.getNPCTypeId()) || com.eldanior.system.guards.GuardType.fromRole(npc.getNPCTypeId()) != null
                || com.eldanior.system.boards.MonsterContracts.isContractMob(targetRef, store)) return;   // monstres de contrat : nom gere par MonsterContracts ; copies et PNJ de poste : nom gere par leur systeme   // copies des sorts : gardent le nom du lanceur

        // 2026-12-06 : plus de « Lv.X » au-dessus des monstres (niveau dans le cadre de la cible du HUD) ; PNJ a titre : nom seul.
        IMobConfig mobXPData = MobXP.getMobDataForId(npc.getNPCTypeId());
        if (mobXPData.getCustomTitle() != null) {
            commandBuffer.putComponent(targetRef, Nameplate.getComponentType(), new Nameplate(mobXPData.getCustomTitle()));
            return;
        }
        MobLevelData mobData = store.getComponent(targetRef, EldaniorSystem.get().getMobLevelDataType());
        if (mobData == null || !mobData.isStatsApplied()) return;
        MobNameplateColorSystem.clear(targetRef, store, commandBuffer);
    }
}
