package com.eldanior.system.config.configs.system;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.configs.MobXP;
import com.eldanior.system.config.configs.Mobs.IMobConfig; // <-- NOUVEL IMPORT ICI
import com.eldanior.system.config.configs.Mobs.MobLevelData;
import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import org.jspecify.annotations.Nullable;

import javax.annotation.Nonnull;
import java.util.Objects;

public class MobNameplateColorSystem extends EntityTickingSystem<EntityStore> {

    private float updateTimer = 0;
    private boolean shouldUpdate = false;

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                     @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> commandBuffer) {

        if (index == 0) {
            updateTimer += dt;
            if (updateTimer >= 0.5f) {
                shouldUpdate = true;
                updateTimer = 0;
            } else {
                shouldUpdate = false;
            }
        }
        if (!shouldUpdate) return;

        Ref<EntityStore> mobRef = chunk.getReferenceTo(index);
        if (!mobRef.isValid()) return;

        NPCComponent npc = store.getComponent(mobRef, Objects.requireNonNull(NPCComponent.getComponentType()));
        if (npc == null || com.eldanior.system.skills.runes.spells.RuneSpellRuntime.isSummonRole(npc.getNPCTypeId()) || com.eldanior.system.guards.GuardType.fromRole(npc.getNPCTypeId()) != null
                || com.eldanior.system.boards.MonsterContracts.isContractMob(mobRef, store)) return;   // monstres de contrat : nom gere par MonsterContracts ; copies et PNJ de poste : nom gere par leur systeme   // copies des sorts : gardent le nom du lanceur

        // 2026-12-06 : le niveau d'un monstre se lit dans le cadre de la cible du HUD (hud/TargetHud) : plus de « Lv.X »
        // au-dessus des monstres. PNJ a titre (MobXP) : leur nom seul ; monstres ordinaires : aucun nom (comme le jeu).
        // La barre de vie du jeu ne depend pas du nom (reglage client DisplayEntityStatBars, voir la memoire du projet).
        String specialTitle = getSpecialNPCTitle(npc.getNPCTypeId());
        if (specialTitle != null) {
            put(mobRef, specialTitle, store, commandBuffer);
            return;
        }
        MobLevelData mobData = store.getComponent(mobRef, EldaniorSystem.get().getMobLevelDataType());
        if (mobData == null || !mobData.isStatsApplied()) return;
        clear(mobRef, store, commandBuffer);
    }

    /** Retire le nom « Lv.X » d'un monstre ; un nom pose par un autre systeme (boss, familier, contrat...) est garde. */
    static void clear(Ref<EntityStore> ref, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Nameplate np = store.getComponent(ref, Nameplate.getComponentType());
        if (np != null && np.getText() != null && np.getText().startsWith("Lv."))
            cb.tryRemoveComponent(ref, Nameplate.getComponentType());
    }

    /** Nom des PNJ a titre, reecrit a chaque passage (toutes les 0,5 s), comme avant. */
    private static void put(Ref<EntityStore> ref, String text, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        cb.putComponent(ref, Nameplate.getComponentType(), new Nameplate(text));
    }

    private @Nullable String getSpecialNPCTitle(String mobTypeId) {
        if (mobTypeId == null) return null;

        // CORRECTION ICI : On utilise IMobConfig au lieu de MobXP
        IMobConfig mobData = MobXP.getMobDataForId(mobTypeId);
        return mobData.getCustomTitle();
    }

    @Override
    public @Nullable Query<EntityStore> getQuery() {
        return NPCComponent.getComponentType();
    }
}