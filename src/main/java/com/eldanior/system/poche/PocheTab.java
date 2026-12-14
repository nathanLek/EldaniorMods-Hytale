package com.eldanior.system.poche;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.ui.ItemGridSlot;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import com.eldanior.system.gui.GridSlots;
import com.eldanior.system.util.Inv;

/**
 * Panneau « Poche dimensionnelle » du menu Systeme (#TabPoche de System/SystemPage.ui, 2026-11-16) : il remplace le panneau
 * de l'onglet ouvert quand on clique la case de la poche (#PocheSlot, en haut a droite du personnage, sur la ligne du Niveau), sans quitter le menu.
 * Deux grilles, faites comme celles des runes (RunesTab : ItemGridSlot activables, evenements SlotClicking / Dropped lus dans
 * le JSON brut) : #PocheGrid (la poche, 4 x 9) et #PocheInvGrid (reserve, barre d'action puis sac a dos du joueur).
 * Clic = l'objet passe dans l'autre grille ; glisser-deposer = a la case visee (echange si elle est prise).
 */
public final class PocheTab {

    private PocheTab() {}

    /** Joueur -> [grille du dernier depot, heure] : le client envoie un clic juste apres chaque depot (meme regle que RunesTab). */
    private static final Map<PlayerRef, Object[]> LAST_DROP = Collections.synchronizedMap(new WeakHashMap<>());

    private static ItemContainer inventory(Player player) {
        return Inv.of(player).getCombinedStorageHotbarBackpack();
    }

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        Player player = store.getComponent(ref, Player.getComponentType());
        ItemContainer poche = pr != null ? PocheDimensionnelle.container(pr.getUuid()) : null;
        boolean has = poche != null && player != null;
        ui.set("#PocheGrids.Visible", has);
        ui.set("#PocheInfo.Text", has
                ? "Cliquez un objet pour le faire passer de la poche à votre inventaire (ou l'inverse), ou faites-le glisser. "
                  + "Ce qui est rangé ici ne se perd jamais, même à la mort."
                : "Vous n'avez pas de poche dimensionnelle. Achetez-en une chez un Maroquinier (10 pièces impériales), puis faites "
                  + "clic droit avec elle en main : elle s'équipera dans cette case.");
        if (!has) return;
        ui.set("#PocheGrid.Slots", GridSlots.grid(poche));
        ui.set("#PocheInvGrid.Slots", GridSlots.grid(inventory(player)));
        int used = 0;
        for (short s = 0; s < poche.getCapacity(); s++) if (!ItemStack.isEmpty(poche.getItemStack(s))) used++;
        ui.set("#PocheCount.Text", used + " / " + poche.getCapacity() + " cases");
    }

    /** Icone de la case du menu : la poche si elle est equipee, sinon case vide. */
    public static void slot(UICommandBuilder ui, PlayerRef pr) {
        boolean has = pr != null && PocheDimensionnelle.isEquipped(pr.getUuid());
        ui.set("#PocheSlotIcon.Visible", has);
        if (has) ui.set("#PocheSlotIcon.ItemId", PocheDimensionnelle.ITEM_ID);
    }

    /** poche_click, poche_inv_click, poche_drop, poche_inv_drop. */
    public static void handle(Ref<EntityStore> ref, Store<EntityStore> store, String action, String json) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        Player player = store.getComponent(ref, Player.getComponentType());
        ItemContainer poche = pr != null ? PocheDimensionnelle.container(pr.getUuid()) : null;
        if (poche == null || player == null || json == null) return;
        ItemContainer inv = inventory(player);
        boolean inPoche = action.equals("poche_click") || action.equals("poche_drop");
        long now = System.currentTimeMillis();
        if (action.endsWith("_drop")) LAST_DROP.put(pr, new Object[]{inPoche, now});
        else {
            Object[] last = LAST_DROP.remove(pr);
            if (last != null && last[0].equals(inPoche) && now - (Long) last[1] < 500) return;
        }
        int slot = GridSlots.findInt(json, "SlotId", "SlotIndex", "Slot", "TargetSlotIndex", "Index");
        int source = GridSlots.findInt(json, "DragSourceSlotId", "SourceSlotId", "SourceSlotIndex", "DragSlotIndex", "SourceSlot", "FromSlot");
        String item = GridSlots.findString(json, "DragItemStackId", "ItemStackId", "ItemId");
        ItemContainer here = inPoche ? poche : inv, other = inPoche ? inv : poche;
        if (action.endsWith("_click")) { move(pr, here, slot, other, -1); return; }
        if (source == slot && GridSlots.holds(here, slot, item)) move(pr, here, slot, other, -1);       // clic arrive comme un depot sur place
        else if (GridSlots.holds(other, source, item)) move(pr, other, source, here, slot);             // depuis l'autre grille
        else if (GridSlots.holds(here, source, item)) move(pr, here, source, here, slot);               // dans la meme grille
        else EldaniorLogger.info("[Poche] evenement non reconnu " + action + " : " + json);
    }

    /**
     * Deplace la pile de from[fs] vers to (case ts, ou la premiere qui l'accepte si ts &lt; 0). Case visee prise par un autre
     * objet : echange. Rien n'est retire avant d'etre pose ailleurs.
     */
    private static void move(PlayerRef pr, ItemContainer from, int fs, ItemContainer to, int ts) {
        if (fs < 0 || fs >= from.getCapacity() || (from == to && fs == ts)) return;
        ItemStack st = from.getItemStack((short) fs);
        if (ItemStack.isEmpty(st)) return;
        if (PocheDimensionnelle.ITEM_ID.equals(st.getItemId()) && to != from && from != null && isPoche(to)) {
            pr.sendMessage(Message.raw("Une poche dimensionnelle ne se range pas dans une autre."));
            return;
        }
        if (ts >= 0 && ts < to.getCapacity()) {
            ItemStack target = to.getItemStack((short) ts);
            if (!ItemStack.isEmpty(target) && !target.getItemId().equals(st.getItemId())) {       // echange des deux cases
                if (PocheDimensionnelle.ITEM_ID.equals(target.getItemId()) && isPoche(from)) return;
                to.setItemStackForSlot((short) ts, st);
                from.setItemStackForSlot((short) fs, target);
                return;
            }
            var tx = to.addItemStackToSlot((short) ts, st);
            if (tx != null && tx.succeeded()) { GridSlots.putBack(from, fs, tx.getRemainder()); return; }
        }
        var tx = to.addItemStack(st);
        if (tx == null || !tx.succeeded()) {
            pr.sendMessage(Message.raw(isPoche(to) ? "La poche dimensionnelle est pleine." : "Votre inventaire est plein."));
            return;
        }
        GridSlots.putBack(from, fs, tx.getRemainder());
    }

    private static boolean isPoche(ItemContainer c) {
        return c instanceof com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer && c.getCapacity() == PocheDimensionnelle.CAPACITY;
    }

}
