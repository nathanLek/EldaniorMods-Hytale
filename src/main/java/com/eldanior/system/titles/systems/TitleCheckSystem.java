package com.eldanior.system.titles.systems;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.StatCalculator;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;
import com.eldanior.system.titles.Counters;
import com.eldanior.system.titles.TitleManager;
import com.eldanior.system.util.TickGate;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Passe des titres (refonte du 2026-12-20) : toutes les 10 s par joueur (TickGate, jamais index == 0), compteurs mesures en
 * continu (temps de jeu, malediction actives, bijoux legendaires portes) puis TitleManager.update : rangs atteints, titres
 * revocables retires, epreuves, titres detenus. Ecriture et recalcul des stats differes (cb.run) quand un titre change.
 */
public class TitleCheckSystem extends EntityTickingSystem<EntityStore> {

    private final TickGate gate = new TickGate(200);
    private final Map<UUID, Long> lastPass = new ConcurrentHashMap<>();

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                     @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> commandBuffer) {
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        if (!ref.isValid() || !gate.due(ref)) return;

        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
        if (data == null || playerRef == null) return;

        try {
            UUID uuid = playerRef.getUuid();
            long now = System.currentTimeMillis();
            Long last = lastPass.put(uuid, now);
            if (last != null) Counters.add(data, "temps_jeu_s", Math.min(60, Math.max(0, (now - last) / 1000)));
            measure(data, uuid);

            if (!TitleManager.update(data, playerRef)) return;
            commandBuffer.run(deferredStore -> {
                if (!ref.isValid()) return;
                deferredStore.putComponent(ref, type, data);
                StatCalculator.updatePlayerStats(ref, deferredStore, data);
            });
        } catch (Exception e) {
            com.eldanior.system.config.EldaniorLogger.error("[Titres] passe des titres", e);
        }
    }

    /** Records mesures sur l'etat du joueur : malediction actives en meme temps, bijoux legendaires portes en meme temps. */
    private static void measure(PlayerLevelData data, UUID uuid) {
        int curses = 0;
        for (StatutType t : StatutType.values()) if (t.isMalediction() && Statuts.has(data, t)) curses++;
        Counters.max(data, "maledictions_max", curses);

        String adult = com.eldanior.system.familiers.FamilierManager.adultSpecies(uuid);
        if (adult != null) Counters.mark(data, "familier_adulte:" + adult);

        SimpleItemContainer worn = com.eldanior.system.bijoux.Bijoux.container(uuid);
        if (worn == null) return;
        int legendary = 0;
        for (short s = 0; s < com.eldanior.system.bijoux.Bijoux.CAPACITY; s++) {
            ItemStack st = worn.getItemStack(s);
            if (st == null || st.isEmpty()) continue;
            var def = com.eldanior.system.bijoux.BijouCatalog.get(st.getItemId());
            if (def != null && def.rarete() >= 4) legendary++;
        }
        Counters.max(data, "bijoux_legendaires", legendary);
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return Player.getComponentType();
    }
}
