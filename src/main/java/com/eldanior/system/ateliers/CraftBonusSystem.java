package com.eldanior.system.ateliers;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.StatCalculator;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.DelayedEntitySystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import com.eldanior.system.util.Inv;

/**
 * Applique les bonus de l'equipement fabrique chez les artisans (CraftBonuses, 2026-12-06) : toutes les 0,5 s, relit les
 * 4 pieces d'armure, l'objet en main et celui de la main secondaire ; si leurs bonus ont change, met a jour le cache de
 * PlayerLevelData et recalcule les stats hors du tick (cb.run : jamais StatCalculator pendant le traitement du store).
 */
public class CraftBonusSystem extends DelayedEntitySystem<EntityStore> {

    public CraftBonusSystem() { super(0.5f); }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        if (!ref.isValid()) return;
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (player == null || data == null) return;
        List<String> texts = new ArrayList<>();
        try {
            ItemContainer armor = Inv.of(player).getArmor();
            if (armor != null) for (short s = 0; s < armor.getCapacity(); s++) add(texts, armor.getItemStack(s));
            add(texts, Inv.of(player).getActiveHotbarItem());
            add(texts, Inv.of(player).getUtilityItem());
        } catch (Exception ignored) {
            return;
        }
        String key = String.join("|", texts);
        if (key.equals(data.getCraftBonusKey() == null ? "" : data.getCraftBonusKey()) && data.getCraftBonusKey() != null) return;
        data.setCraftBonuses(texts.isEmpty() ? null : CraftBonuses.sum(texts), key);
        final PlayerLevelData statData = data;
        cb.run(s -> { if (ref.isValid()) StatCalculator.updatePlayerStats(ref, s, statData); });
    }

    private static void add(List<String> texts, ItemStack st) {
        if (st == null || st.isEmpty()) return;
        String t = CraftBonuses.bonusText(st);
        if (!t.isEmpty()) texts.add(t);
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() { return Player.getComponentType(); }
}
