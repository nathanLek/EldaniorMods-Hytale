package com.eldanior.system.social.plaque;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import javax.annotation.Nonnull;

/**
 * Chaque tick, la plaque de nom se place sur sa cible (position et lacet), comme le halo de Gilgamesh suit son lanceur.
 * Cible disparue, changee de monde, ou plaque qui n'est plus la plaque connue de sa cible (doublon) : la plaque est retiree.
 */
public class PlaqueSystem extends EntityTickingSystem<EntityStore> {

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> plate = chunk.getReferenceTo(index);
        if (plate == null || !plate.isValid()) return;
        PlaqueEntity pe = store.getComponent(plate, PlaqueEntity.type());
        if (pe == null) return;
        Ref<EntityStore> target = pe.target();
        if (target == null || !target.isValid() || target.getStore() != store || !PlaqueNom.isCurrent(pe.owner(), plate)) {
            PlaqueNom.forget(pe.owner(), plate);
            cb.removeEntity(plate, RemoveReason.REMOVE);
            return;
        }
        TransformComponent tt = store.getComponent(target, TransformComponent.getComponentType());
        TransformComponent pt = store.getComponent(plate, TransformComponent.getComponentType());
        if (tt == null || pt == null) return;
        Vector3d p = new Vector3d(tt.getPosition());
        p.y += PlaqueNom.lift();
        pt.setPosition(p);
        pt.setRotation(new Rotation3f(0f, tt.getRotation().yaw(), 0f));
    }

    @Override
    public Query<EntityStore> getQuery() {
        return PlaqueEntity.type();
    }
}
