package com.eldanior.system.territory.hub;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.territory.ParcelData;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.DelayedEntitySystem;
import com.hypixel.hytale.server.core.asset.type.attitude.Attitude;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.role.support.WorldSupport;

import javax.annotation.Nonnull;

/**
 * Hub sans monstres (2026-12-09) : une fois par seconde, tout monstre (PNJ hostile aux joueurs par defaut) qui se trouve dans le
 * Hub est retire, sans butin. Complete HubWard (qui empeche les apparitions) : monstres deja la avant le marqueur, ou entres
 * malgre le mur. Jamais retires : PNJ de poste du mod (Guide, Gardien, habitants, gardes, bandits poses...), mannequins du
 * Dojo, familiers et invocations.
 */
public class HubMobSweep extends DelayedEntitySystem<EntityStore> {

    public HubMobSweep() { super(1.0f); }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> cb) {
        try {
            ParcelData hub = Hub.zone();
            if (hub == null) return;
            World world = store.getExternalData().getWorld();
            if (world == null || !world.getName().equals(hub.getWorld())) return;
            Ref<EntityStore> ref = chunk.getReferenceTo(index);
            if (!ref.isValid()) return;
            TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
            if (t == null || !Hub.inside(hub, world.getName(), t.getPosition())) return;
            NPCComponent npc = store.getComponent(ref, NPCComponent.getComponentType());
            if (npc == null || !isWildMonster(ref, npc, store)) return;
            cb.tryRemoveEntity(ref, RemoveReason.REMOVE);
            EldaniorLogger.info("[Hub] monstre retire du Hub : " + npc.getRoleName());
        } catch (Exception e) {
            EldaniorLogger.error("[Hub] retrait des monstres", e);
        }
    }

    /** Monstre sauvage : hostile aux joueurs par defaut, et ni PNJ de poste, ni mannequin, ni familier, ni invocation. */
    private static boolean isWildMonster(Ref<EntityStore> ref, NPCComponent npc, Store<EntityStore> store) {
        String type = npc.getNPCTypeId();
        if (type != null && (type.startsWith("Eldanior_Familier_")
                || com.eldanior.system.skills.runes.spells.RuneSpellRuntime.isSummonRole(type))) return false;
        if (com.eldanior.system.dojo.Mannequins.isDummy(ref, store)) return false;
        if (com.eldanior.system.guards.GuardManager.postName(ref, store) != null) return false;
        WorldSupport ws = WorldSupport.get(ref, store);
        return ws != null && ws.getDefaultPlayerAttitude() == Attitude.HOSTILE;
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() { return NPCComponent.getComponentType(); }
}
