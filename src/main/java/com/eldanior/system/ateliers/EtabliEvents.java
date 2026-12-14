package com.eldanior.system.ateliers;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.territory.ParcelData;
import com.eldanior.system.territory.ParcelManager;
import com.eldanior.system.territory.ParcelPermission;
import com.hypixel.hytale.component.Archetype;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.joml.Vector3i;

/**
 * Touche F sur un etabli dedie (Etablis, 2026-12-07). L'etabli est un bloc que le joueur achete a l'artisan et pose lui-meme
 * (decision du 2026-12-09 : jamais pose automatiquement a cote du PNJ).
 *   - Il faut la competence du metier (Etablis.canWork) ; sans elle, message « parlez a l'artisan ».
 *   - Avec elle, l'atelier s'ouvre en etabli personnel (sans cout d'artisan), si la parcelle le permet.
 *   - Casse : bloc ordinaire (comme un etabli du jeu).
 */
public final class EtabliEvents {

    private EtabliEvents() {}

    public static class Use extends EntityEventSystem<EntityStore, UseBlockEvent.Pre> {
        public Use() { super(UseBlockEvent.Pre.class); }

        @Override
        public void handle(int index, @NonNullDecl ArchetypeChunk<EntityStore> chunk, @NonNullDecl Store<EntityStore> store,
                           @NonNullDecl CommandBuffer<EntityStore> cb, @NonNullDecl UseBlockEvent.Pre event) {
            if (event.getInteractionType() != InteractionType.Use || event.isCancelled()) return;
            Atelier a = Etablis.of(event.getBlockType());
            if (a == null) return;
            Ref<EntityStore> ref = event.getContext().getEntity();
            Player player = store.getComponent(ref, Player.getComponentType());
            PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
            World world = player != null ? player.getWorld() : null;
            if (pr == null || world == null) return;
            Vector3i at = event.getTargetBlock();
            boolean admin = pr.hasPermission(EldaniorLogger.ADMIN_PERMISSION);
            PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
            if (!admin && !Etablis.canWork(a, data)) {                                             // sans competence : l'artisan
                event.setCancelled(true);
                NotificationHelper.sendNotification(pr, "<color:red>Il faut la compétence </color><color:gold>" + Etablis.keyNames(a)
                        + "</color><color:red> pour travailler ici.</color> Sans elle, parlez à l'artisan : il fabrique pour vous.",
                        NotificationStyle.Warning);
                return;
            }
            if (!admin) {                                                                          // regles de la parcelle
                UUIDComponent uuid = store.getComponent(ref, UUIDComponent.getComponentType());
                ParcelData parcel = ParcelManager.getParcelAt(world.getName(), at.x(), at.y(), at.z());
                if (parcel != null && (uuid == null || !parcel.hasPermission(uuid.getUuid(), ParcelPermission.INTERACT))) return;
            }
            String title = "Votre établi";
            world.execute(() -> {
                if (!ref.isValid()) return;
                Store<EntityStore> s = world.getEntityStore().getStore();
                Player p = s.getComponent(ref, Player.getComponentType());
                if (p == null) return;
                p.getPageManager().openCustomPage(ref, s, new AtelierPage(pr, a, title, true));      // on travaille soi-meme : sans cout
            });
        }

        @Override
        public Query<EntityStore> getQuery() { return Archetype.empty(); }
    }
}
