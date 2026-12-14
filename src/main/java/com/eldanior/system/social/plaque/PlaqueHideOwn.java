package com.eldanior.system.social.plaque;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.modules.entity.tracker.EntityVisibilityFilter;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Un joueur ne voit pas sa propre plaque de nom (comme le Nameplate du jeu) : elle le suivait avec un temps de retard et
 * passait dans son champ de vision en marchant. Meme passage pour les plaques reservees a certains joueurs
 * (PlaqueNom.visibleTo : « ! » des PNJ, 2026-12-08) : les autres joueurs ne la recoivent pas.
 * Update 8 (2026-12-11) : filtre de visibilite du moteur (EntityVisibilityFilter), reevalue a chaque tick pour chaque joueur ;
 * l'ancien groupe FIND_VISIBLE_ENTITIES_GROUP n'existe plus.
 */
public final class PlaqueHideOwn extends EntityVisibilityFilter {

    /** Entites que ce filtre peut cacher : les plaques seulement. */
    @Nonnull
    @Override
    public Query<EntityStore> getQuery() { return PlaqueEntity.type(); }

    /** Joueurs concernes : tous, tant qu'il existe au moins une plaque. */
    @Override
    public boolean appliesTo(@Nonnull ArchetypeChunk<EntityStore> chunk, int index, @Nonnull CommandBuffer<EntityStore> cb) {
        return PlaqueNom.hasPlates() && chunk.getComponent(index, PlayerRef.getComponentType()) != null;
    }

    @Override
    public boolean isHidden(@Nonnull ArchetypeChunk<EntityStore> chunk, int index, @Nonnull Ref<EntityStore> plate,
                            @Nonnull CommandBuffer<EntityStore> cb) {
        PlaqueEntity pe = cb.getComponent(plate, PlaqueEntity.type());
        if (pe == null) return false;
        Ref<EntityStore> viewer = chunk.getReferenceTo(index);
        if (viewer.equals(pe.target())) return true;                               // sa propre plaque
        if (!PlaqueNom.hasFilters()) return false;
        Predicate<UUID> who = PlaqueNom.filterOf(pe.owner());                     // plaque reservee a certains joueurs
        if (who == null) return false;
        PlayerRef pr = chunk.getComponent(index, PlayerRef.getComponentType());   // meme UUID que les quetes
        UUID me = pr != null ? pr.getUuid() : null;
        return !who.test(me);
    }
}
