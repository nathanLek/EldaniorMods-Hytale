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
import com.eldanior.system.bijoux.BijouCatalog;
import com.eldanior.system.bijoux.Bijoux;
import com.hypixel.hytale.server.core.universe.PlayerRef;

/**
 * Applique les bonus de l'equipement fabrique chez les artisans (CraftBonuses, 2026-12-06) : toutes les 0,5 s, relit les
 * 4 pieces d'armure, l'objet en main et celui de la main secondaire ; si leurs bonus ont change, met a jour le cache de
 * PlayerLevelData et recalcule les stats hors du tick (cb.run : jamais StatCalculator pendant le traitement du store).
 * Relit aussi les cases de bijoux (2026-12-14, bijoux/Bijoux) : stats et protections ajoutees au meme cumul, autres effets
 * (resistances aux statuts, xp, regeneration, cout des runes) dans PlayerLevelData.getBijouEffects.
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
        // Bijoux portes (2026-12-14) : leurs stats rejoignent celles de l'equipement, leurs autres effets vont a BijouCatalog
        List<String> worn = new ArrayList<>();
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        ItemContainer bijoux = pr != null ? Bijoux.container(pr.getUuid()) : null;
        if (bijoux != null) for (short s = 0; s < bijoux.getCapacity(); s++) {
            ItemStack st = bijoux.getItemStack(s);
            BijouCatalog.Def d = st != null && !st.isEmpty() ? BijouCatalog.get(st.getItemId()) : null;
            if (d == null || worn.contains(d.id())) continue;                        // meme bague deux fois : comptee une fois
            worn.add(d.id());
            if (!d.bonus().isEmpty()) texts.add(d.bonus());
        }
        String key = String.join("|", texts) + "#" + String.join(",", worn);
        if (key.equals(data.getCraftBonusKey() == null ? "" : data.getCraftBonusKey()) && data.getCraftBonusKey() != null) return;
        data.setCraftBonuses(texts.isEmpty() ? null : CraftBonuses.sum(texts), key);
        data.setBijouEffects(BijouCatalog.effects(worn));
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
