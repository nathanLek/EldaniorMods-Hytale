package com.eldanior.system.social.plaque;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.UUID;

/** Marque l'entite decor d'une plaque de nom : la cible qu'elle suit (joueur ou PNJ). Jamais sauvegardee. */
public final class PlaqueEntity implements Component<EntityStore> {

    private static ComponentType<EntityStore, PlaqueEntity> type;

    private final Ref<EntityStore> target;
    private final UUID owner;

    public PlaqueEntity() { this(null, null); }

    PlaqueEntity(Ref<EntityStore> target, UUID owner) {
        this.target = target;
        this.owner = owner;
    }

    public static void setType(ComponentType<EntityStore, PlaqueEntity> registered) { type = registered; }

    static ComponentType<EntityStore, PlaqueEntity> type() { return type; }

    Ref<EntityStore> target() { return target; }

    UUID owner() { return owner; }

    @Override
    public Component<EntityStore> clone() { return new PlaqueEntity(target, owner); }
}
