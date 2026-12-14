package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.modules.entity.tracker.EntityVisibilityFilter;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Entites de sort visibles d'un seul joueur (2026-11-10, double rouge du Sens martial). Les entites privees d'un autre
 * joueur ne sont pas envoyees : le client ne les recoit donc jamais. Enregistre dans EldaniorSystem.
 * Update 8 (2026-12-11) : filtre de visibilite du moteur (EntityVisibilityFilter) au lieu d'un systeme du groupe
 * FIND_VISIBLE_ENTITIES_GROUP, qui n'existe plus.
 */
public final class PrivateVisibility extends EntityVisibilityFilter {

    /** entite privee -> le seul joueur qui la voit */
    private static final Map<Ref<EntityStore>, Ref<EntityStore>> OWNERS = new ConcurrentHashMap<>();

    static void show(Ref<EntityStore> entity, Ref<EntityStore> onlyFor) {
        if (entity != null && onlyFor != null) OWNERS.put(entity, onlyFor);
    }

    static void forget(Ref<EntityStore> entity) {
        if (entity != null) OWNERS.remove(entity);
    }

    /** Entites que ce filtre peut cacher : toutes celles envoyees aux clients (la liste OWNERS decide). */
    @Nonnull
    @Override
    public Query<EntityStore> getQuery() { return NetworkId.getComponentType(); }

    @Override
    public boolean appliesTo(@Nonnull ArchetypeChunk<EntityStore> chunk, int index, @Nonnull CommandBuffer<EntityStore> cb) {
        if (OWNERS.isEmpty()) return false;
        OWNERS.keySet().removeIf(r -> !r.isValid());
        return !OWNERS.isEmpty();
    }

    @Override
    public boolean isHidden(@Nonnull ArchetypeChunk<EntityStore> chunk, int index, @Nonnull Ref<EntityStore> target,
                            @Nonnull CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> owner = OWNERS.get(target);
        return owner != null && !owner.equals(chunk.getReferenceTo(index));
    }
}
