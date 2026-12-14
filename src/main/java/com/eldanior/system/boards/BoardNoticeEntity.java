package com.eldanior.system.boards;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/** Marque l'entite des affiches d'un tableau sur pieds (BoardNotices) : cle du tableau et affiches montrees. Jamais sauvegardee. */
public final class BoardNoticeEntity implements Component<EntityStore> {

    private static ComponentType<EntityStore, BoardNoticeEntity> type;

    private final String key, look;

    public BoardNoticeEntity() { this("", ""); }

    BoardNoticeEntity(String key, String look) {
        this.key = key;
        this.look = look;
    }

    public static void setType(ComponentType<EntityStore, BoardNoticeEntity> registered) { type = registered; }

    static ComponentType<EntityStore, BoardNoticeEntity> type() { return type; }

    String key() { return key; }

    String look() { return look; }

    @Override
    public Component<EntityStore> clone() { return new BoardNoticeEntity(key, look); }
}
