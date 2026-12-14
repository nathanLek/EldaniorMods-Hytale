package com.eldanior.system.boards;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.RefSystem;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

/**
 * Tient a jour l'entite des affiches de chaque tableau (comme PresentoirEntitySystem) : celle qui revient au reveil d'un chunk
 * alors qu'une autre l'a remplacee, ou qui montre des affiches perimees, est supprimee.
 */
public class BoardNoticeEntitySystem extends RefSystem<EntityStore> {

    @Override
    public void onEntityAdded(@NonNullDecl Ref<EntityStore> ref, @NonNullDecl AddReason reason, @NonNullDecl Store<EntityStore> store,
                              @NonNullDecl CommandBuffer<EntityStore> cb) {
        BoardNoticeEntity tag = store.getComponent(ref, BoardNoticeEntity.type());
        if (tag == null) return;
        BoardNotices.Board b = BoardNotices.find(tag.key());
        if (b == null || !tag.look().equals(b.look) || (b.entityValid() && !b.entity.equals(ref))) cb.tryRemoveEntity(ref, RemoveReason.REMOVE);
        else b.entity = ref;
    }

    @Override
    public void onEntityRemove(@NonNullDecl Ref<EntityStore> ref, @NonNullDecl RemoveReason reason, @NonNullDecl Store<EntityStore> store,
                               @NonNullDecl CommandBuffer<EntityStore> cb) {
        BoardNoticeEntity tag = store.getComponent(ref, BoardNoticeEntity.type());
        BoardNotices.Board b = tag != null ? BoardNotices.find(tag.key()) : null;
        if (b != null && ref.equals(b.entity)) b.entity = null;
    }

    @Override
    public Query<EntityStore> getQuery() { return BoardNoticeEntity.type(); }
}
