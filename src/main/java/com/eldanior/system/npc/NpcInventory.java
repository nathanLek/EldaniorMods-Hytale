package com.eldanior.system.npc;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.inventory.InventoryUtils;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/**
 * Inventaire d'un PNJ (Update 8, 2026-12-11) : NPCEntity.getInventory() n'existe plus, les sections (barre, armure,
 * utilitaire) sont des composants ECS (InventoryComponent.Hotbar / Armor / Utility). Cette vue garde les noms de l'ancienne
 * classe Inventory pour que le code des PNJ change le moins possible. Une section absente rend null.
 */
public final class NpcInventory {

    private final Ref<EntityStore> ref;
    private final ComponentAccessor<EntityStore> acc;

    private NpcInventory(Ref<EntityStore> ref, ComponentAccessor<EntityStore> acc) {
        this.ref = ref;
        this.acc = acc;
    }

    /** Vue sur l'inventaire de cette entite ; null si elle n'a ni barre ni armure. */
    public static NpcInventory of(Ref<EntityStore> ref, ComponentAccessor<EntityStore> acc) {
        if (ref == null || !ref.isValid() || acc == null) return null;
        if (acc.getComponent(ref, InventoryComponent.Hotbar.getComponentType()) == null
                && acc.getComponent(ref, InventoryComponent.Armor.getComponentType()) == null) return null;
        return new NpcInventory(ref, acc);
    }

    public ItemContainer getHotbar() {
        InventoryComponent.Hotbar c = acc.getComponent(ref, InventoryComponent.Hotbar.getComponentType());
        return c != null ? c.getInventory() : null;
    }

    public ItemContainer getArmor() {
        InventoryComponent.Armor c = acc.getComponent(ref, InventoryComponent.Armor.getComponentType());
        return c != null ? c.getInventory() : null;
    }

    public ItemContainer getUtility() {
        InventoryComponent.Utility c = acc.getComponent(ref, InventoryComponent.Utility.getComponentType());
        return c != null ? c.getInventory() : null;
    }

    public byte getActiveHotbarSlot() {
        return InventoryUtils.getActiveSlot(ref, InventoryComponent.HOTBAR_SECTION_ID, acc);
    }

    public byte getActiveUtilitySlot() {
        return InventoryUtils.getActiveSlot(ref, InventoryComponent.UTILITY_SECTION_ID, acc);
    }

    public void setActiveHotbarSlot(Ref<EntityStore> r, byte slot, ComponentAccessor<EntityStore> a) {
        com.eldanior.system.util.Inv.setActive(InventoryComponent.Hotbar.getComponentType(), r, slot, a);
    }

    public void setActiveUtilitySlot(Ref<EntityStore> r, byte slot, ComponentAccessor<EntityStore> a) {
        com.eldanior.system.util.Inv.setActive(InventoryComponent.Utility.getComponentType(), r, slot, a);
    }

    /** Objet en main droite (emplacement actif de la barre) ; null si main nue. */
    public ItemStack getItemInHand() {
        InventoryComponent.Hotbar c = acc.getComponent(ref, InventoryComponent.Hotbar.getComponentType());
        return c != null ? c.getActiveItem() : null;
    }
}
