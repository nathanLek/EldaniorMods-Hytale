package com.eldanior.system.corps;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Archetype;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.UseEntityEvent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathSystems;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Systemes du corps laisse a la mort (CorpsManager). */
public final class CorpsSystems {

    private CorpsSystems() {}

    /** Mort d'un joueur, juste AVANT le systeme du jeu qui lache les objets au sol. */
    public static final class Death extends DeathSystems.OnDeathSystem {
        private final Set<Dependency<EntityStore>> deps =
                Set.of(new SystemDependency<>(Order.BEFORE, DeathSystems.DropPlayerDeathItems.class));

        @Nonnull
        @Override
        public Set<Dependency<EntityStore>> getDependencies() { return deps; }

        @Nonnull
        @Override
        public Query<EntityStore> getQuery() { return Player.getComponentType(); }

        @Override
        public void onComponentAdded(@Nonnull Ref<EntityStore> ref, @Nonnull DeathComponent death, @Nonnull Store<EntityStore> store,
                                     @Nonnull CommandBuffer<EntityStore> cb) {
            try {
                CorpsManager.onPlayerDeath(ref, death, store);
            } catch (Exception e) {
                EldaniorLogger.error("[Corps] mort du joueur", e);
            }
        }
    }

    /** Touche F sur un corps : fouille (n'importe quel joueur). */
    public static final class Use extends EntityEventSystem<EntityStore, UseEntityEvent.Pre> {
        public Use() { super(UseEntityEvent.Pre.class); }

        @Override
        public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                           @Nonnull CommandBuffer<EntityStore> cb, @Nonnull UseEntityEvent.Pre event) {
            try {
                if (event.getInteractionType() != InteractionType.Use) return;
                CorpsManager.Corps c = CorpsManager.byEntity(event.getTargetEntity());
                if (c == null) return;
                event.setCancelled(true);
                Ref<EntityStore> viewer = event.getContext().getEntity();
                if (viewer == null || !viewer.isValid() || store.getComponent(viewer, Player.getComponentType()) == null) return;
                World w = store.getExternalData().getWorld();
                if (w != null) w.execute(() -> { if (viewer.isValid()) CorpsManager.open(c, viewer, viewer.getStore()); });
            } catch (Exception e) {
                EldaniorLogger.error("[Corps] fouille", e);
            }
        }

        @Override
        public Query<EntityStore> getQuery() { return Archetype.empty(); }
    }

    /** PNJ de corps orphelins (aucun corps connu : double, reste d'une session) retires. */
    public static final class Tick extends EntityTickingSystem<EntityStore> {

        @Override
        public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                         @Nonnull CommandBuffer<EntityStore> cb) {
            Ref<EntityStore> ref = chunk.getReferenceTo(index);
            if (ref == null || !ref.isValid()) return;
            NPCComponent npc = store.getComponent(ref, NPCComponent.getComponentType());
            if (npc == null || !CorpsManager.ROLE.equals(npc.getRoleName())) return;
            if (CorpsManager.isOrphan(ref, store)) cb.tryRemoveEntity(ref, RemoveReason.REMOVE);
        }

        @Nonnull
        @Override
        public Query<EntityStore> getQuery() { return NPCComponent.getComponentType(); }
    }

    /** Horloge par monde (portee par les joueurs : un monde sans joueur n'a pas besoin de corps). */
    public static final class Clock extends EntityTickingSystem<EntityStore> {
        private static final long PERIOD_MS = 2_000;
        private final Map<String, Long> last = new ConcurrentHashMap<>();

        @Override
        public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                         @Nonnull CommandBuffer<EntityStore> cb) {
            World w = store.getExternalData().getWorld();
            if (w == null) return;
            long now = System.currentTimeMillis();
            Long prev = last.get(w.getName());
            if (prev != null && now - prev < PERIOD_MS) return;
            last.put(w.getName(), now);
            w.execute(() -> {
                try { CorpsManager.tick(w); } catch (Exception e) { EldaniorLogger.error("[Corps] entretien", e); }
            });
        }

        @Nonnull
        @Override
        public Query<EntityStore> getQuery() { return Player.getComponentType(); }
    }
}
