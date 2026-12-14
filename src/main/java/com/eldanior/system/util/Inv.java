package com.eldanior.system.util;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.entity.LivingEntity;
import com.hypixel.hytale.server.core.inventory.ActiveSlotInventoryComponent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.InventoryUtils;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.CombinedItemContainer;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/**
 * Inventaire d'un joueur (ou d'une entite vivante) sans la classe Inventory, depreciee et marquee pour suppression
 * depuis l'Update 8 (serveur 0.8.1). Les sections (barre, sac, armure, utilitaire...) sont des composants ECS
 * (InventoryComponent.Hotbar, Storage...). Cette vue garde les noms de l'ancienne classe : {@code player.getInventory().getHotbar()}
 * devient {@code Inv.of(player).getHotbar()}. Une section absente (entite retiree du monde) rend null.
 */
public final class Inv {

    private final Ref<EntityStore> ref;
    private final ComponentAccessor<EntityStore> acc;

    private Inv(Ref<EntityStore> ref, ComponentAccessor<EntityStore> acc) {
        this.ref = ref;
        this.acc = acc;
    }

    /** Inventaire de cette entite (joueur, PNJ) ; jamais null, ses sections le sont si elle n'est plus dans un monde. */
    public static Inv of(LivingEntity e) {
        Ref<EntityStore> r = e != null ? e.getReference() : null;
        return new Inv(r, r != null ? r.getStore() : null);
    }

    /** Inventaire de l'entite ref, lu par acc (le Store, ou le CommandBuffer d'un systeme). */
    public static Inv of(Ref<EntityStore> ref, ComponentAccessor<EntityStore> acc) {
        return new Inv(ref, acc);
    }

    private boolean valid() {
        return ref != null && acc != null && ref.isValid();
    }

    private <C extends InventoryComponent> C component(ComponentType<EntityStore, C> type) {
        return valid() ? acc.getComponent(ref, type) : null;
    }

    private ItemContainer section(ComponentType<EntityStore, ? extends InventoryComponent> type) {
        InventoryComponent c = component(type);
        return c != null ? c.getInventory() : null;
    }

    private CombinedItemContainer combined(ComponentType<EntityStore, ? extends InventoryComponent>[] order) {
        return valid() ? InventoryComponent.getCombined(acc, ref, order) : null;
    }

    // ---- sections ----

    public ItemContainer getHotbar() {
        return section(InventoryComponent.Hotbar.getComponentType());
    }

    public ItemContainer getStorage() {
        return section(InventoryComponent.Storage.getComponentType());
    }

    public ItemContainer getArmor() {
        return section(InventoryComponent.Armor.getComponentType());
    }

    public ItemContainer getUtility() {
        return section(InventoryComponent.Utility.getComponentType());
    }

    public ItemContainer getTools() {
        return section(InventoryComponent.Tool.getComponentType());
    }

    public ItemContainer getBackpack() {
        return section(InventoryComponent.Backpack.getComponentType());
    }

    /** Section par son identifiant (InventoryComponent.HOTBAR_SECTION_ID...). */
    public ItemContainer getSectionById(int sectionId) {
        return valid() ? InventoryUtils.getSectionById(ref, sectionId, acc) : null;
    }

    // ---- sections combinees (meme ordre que l'ancienne classe) ----

    public CombinedItemContainer getCombinedHotbarFirst() {
        return combined(InventoryComponent.HOTBAR_FIRST);
    }

    public CombinedItemContainer getCombinedStorageFirst() {
        return combined(InventoryComponent.STORAGE_FIRST);
    }

    public CombinedItemContainer getCombinedBackpackStorageHotbar() {
        return combined(InventoryComponent.BACKPACK_STORAGE_HOTBAR);
    }

    public CombinedItemContainer getCombinedStorageHotbarBackpack() {
        return combined(InventoryComponent.STORAGE_HOTBAR_BACKPACK);
    }

    public CombinedItemContainer getCombinedArmorHotbarUtilityStorage() {
        return combined(InventoryComponent.ARMOR_HOTBAR_UTILITY_STORAGE);
    }

    public CombinedItemContainer getCombinedHotbarUtilityConsumableStorage() {
        return combined(InventoryComponent.HOTBAR_UTILITY_CONSUMABLE_STORAGE);
    }

    // ---- emplacements actifs ----

    private byte active(ComponentType<EntityStore, ? extends ActiveSlotInventoryComponent> type) {
        ActiveSlotInventoryComponent c = component(type);
        return c != null ? c.getActiveSlot() : InventoryComponent.INACTIVE_SLOT_INDEX;
    }

    public byte getActiveHotbarSlot() {
        return active(InventoryComponent.Hotbar.getComponentType());
    }

    public byte getActiveUtilitySlot() {
        return active(InventoryComponent.Utility.getComponentType());
    }

    /** Objet de l'emplacement actif de la barre ; null si main nue. */
    public ItemStack getActiveHotbarItem() {
        ActiveSlotInventoryComponent c = component(InventoryComponent.Hotbar.getComponentType());
        return c != null ? c.getActiveItem() : null;
    }

    /** Objet de l'emplacement actif de l'utilitaire (main gauche) ; null si vide. */
    public ItemStack getUtilityItem() {
        ActiveSlotInventoryComponent c = component(InventoryComponent.Utility.getComponentType());
        return c != null ? c.getActiveItem() : null;
    }

    /** Objet en main (celui que le moteur considere comme tenu) ; null si main nue. */
    public ItemStack getItemInHand() {
        return valid() ? InventoryComponent.getItemInHand(acc, ref) : null;
    }

    public void setActiveHotbarSlot(Ref<EntityStore> r, byte slot, ComponentAccessor<EntityStore> a) {
        setActive(InventoryComponent.Hotbar.getComponentType(), r, slot, a);
    }

    public void setActiveUtilitySlot(Ref<EntityStore> r, byte slot, ComponentAccessor<EntityStore> a) {
        setActive(InventoryComponent.Utility.getComponentType(), r, slot, a);
    }

    /** Change l'emplacement actif d'une section de l'entite r (barre, utilitaire). */
    public static void setActive(ComponentType<EntityStore, ? extends ActiveSlotInventoryComponent> type, Ref<EntityStore> r,
                                 byte slot, ComponentAccessor<EntityStore> a) {
        ActiveSlotInventoryComponent c = r != null && r.isValid() ? a.getComponent(r, type) : null;
        if (c != null) c.setActiveSlot(slot, r, a);
    }
}
