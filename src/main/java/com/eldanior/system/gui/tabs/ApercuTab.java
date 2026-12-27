package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.Metier;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import com.eldanior.system.gui.GridSlots;
import com.eldanior.system.util.Inv;

/**
 * Onglet « Aperçu » du menu systeme (#TabApercu de System/SystemPage.ui, genere par scripts/system/gen_apercu_ui.py),
 * 2026-11-30, d'apres l'« Overview » d'un serveur MMO : c'est l'onglet ouvert par la touche d'inventaire (gui.InventoryKey).
 *
 * Au centre, quatre grilles du joueur : armure (#ApArmorGrid), utilitaires (#ApUtilGrid), sac (#ApStorageGrid), barre
 * d'action (#ApHotbarGrid). Une grille reliee par InventorySectionId reste vide dans une page de mod : les cases sont
 * envoyees une a une, activables, et les gestes arrivent en SlotClicking / Dropped (JSON brut lu par SystemScreen), comme
 * pour les runes et la poche (RunesTab, PocheTab).
 *  - clic sur un objet du sac ou de la barre : equiper (armure, sinon utilitaire) ; sinon il passe du sac a la barre ou
 *    inversement ; clic sur une piece portee : rangee dans le sac (puis la barre) ;
 *  - glisser-deposer : a la case visee ; case prise : echange, si les deux cases acceptent l'objet de l'autre (filtres
 *    du jeu : un casque ne va que dans la case du casque). Rien n'est retire avant d'etre pose.
 * A droite, les metiers (Metier) : appris ou non, palier d'artisanat (CraftTier, Novice a Maitre) et avancement.
 *
 * 2026-11-30 : sac a dos du jeu (Inventory.getBackpack, 9 cases a l'arrivee, 36 au plus avec les ameliorations) : la grille
 * du sac montre le sac ou le sac a dos (boutons « Sac » / « Sac a dos », vue retenue par joueur), les 4 niveaux du sac a
 * dos sont allumes quand ils sont atteints, et le tri du jeu (ItemContainer.sortItems : type, rarete, nom) s'applique a la
 * vue affichee.
 *
 * v4 (2026-12-01) : #ApArmorGrid et #ApUtilGrid sont dans la carte du personnage ; l'inventaire (#ApStorageGrid) montre
 * toujours l'inventaire ; le sac a dos a sa grille (#ApPackGrid) dans le cadre du haut, qui montre le statut tant qu'on
 * n'a pas clique sur une icone de sac a dos (#ApPack0..3) ; « Retour » (#ApPackBack) revient au statut.
 */
public final class ApercuTab {

    private ApercuTab() {}

    /** Icone de chaque metier (dans l'ordre de Metier.values()) : l'etabli qu'il ouvre. */
    private static final Map<Metier, String> ICONS = Map.ofEntries(
            Map.entry(Metier.ARTISANAT, "Bench_Builders"), Map.entry(Metier.CRAFT_ARTISAN_BASE, "Bench_WorkBench"),
            Map.entry(Metier.CRAFT_CUISINE, "Bench_Cooking"), Map.entry(Metier.CRAFT_FONDERIE, "Bench_Furnace"),
            Map.entry(Metier.CRAFT_ARMURERIE, "Bench_Armour"), Map.entry(Metier.CRAFT_FORGE_ARMES, "Bench_Weapon"),
            Map.entry(Metier.CRAFT_FORGE_DIVINE, "Bench_Forge_Divine"), Map.entry(Metier.CRAFT_TANNERIE, "Bench_Tannery"),
            Map.entry(Metier.CRAFT_ALCHIMIE, "Bench_Alchemy"), Map.entry(Metier.CRAFT_SCIERIE, "Bench_Lumbermill"),
            Map.entry(Metier.CRAFT_AGRICULTURE, "Bench_Farming"), Map.entry(Metier.CRAFT_RECYCLAGE, "Bench_Salvage"),
            Map.entry(Metier.CRAFT_COUTURE, "Bench_Loom"), Map.entry(Metier.CRAFT_ARCANES, "Bench_Arcane"));

    private static final String[] GRIDS = {"armor", "util", "storage", "hotbar", "pack", "trinket"};

    /** Joueurs dont le cadre du haut montre le sac a dos (sinon le statut). */
    private static final java.util.Set<java.util.UUID> PACK_VIEW = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static boolean packView(PlayerRef pr, Inv inv) {
        return pr != null && PACK_VIEW.contains(pr.getUuid()) && inv.getBackpack() != null;
    }

    /** Joueur -> [grille du dernier depot, heure] : le client envoie un clic juste apres chaque depot (RunesTab). */
    private static final Map<PlayerRef, Object[]> LAST_DROP = Collections.synchronizedMap(new WeakHashMap<>());

    private static ItemContainer container(Inv inv, String grid, PlayerRef pr) {
        return switch (grid) {
            case "armor" -> inv.getArmor();
            case "util" -> inv.getUtility();
            case "storage" -> inv.getStorage();
            case "pack" -> inv.getBackpack();
            case "trinket" -> pr != null ? com.eldanior.system.bijoux.Bijoux.container(pr.getUuid()) : null;   // bijoux (2026-12-01)
            case "hotbar" -> inv.getHotbar();
            default -> null;
        };
    }

    // ================================================================ affichage

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerLevelData d = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (player == null) return;
        Inv inv = Inv.of(player);
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        boolean pack = packView(pr, inv);
        ItemContainer armor = inv.getArmor(), storage = inv.getStorage(), backpack = inv.getBackpack();
        ui.set("#ApArmorGrid.Slots", GridSlots.grid(armor));
        ui.set("#ApUtilGrid.Slots", GridSlots.grid(inv.getUtility()));
        ui.set("#ApStorageGrid.Slots", GridSlots.grid(storage));
        ui.set("#ApHotbarGrid.Slots", GridSlots.grid(inv.getHotbar()));
        ui.set("#ApPackGrid.Slots", GridSlots.grid(backpack));
        silhouettes(ui, "#ApArmorSil", armor, 4);                           // v3 (2026-12-01) : silhouette des cases vides
        silhouettes(ui, "#ApUtilSil", inv.getUtility(), 4);
        ItemContainer trinkets = container(inv, "trinket", pr);            // 3 cases de bijoux (collier, bagues)
        ui.set("#ApTrinketGrid.Slots", GridSlots.grid(trinkets));
        silhouettes(ui, "#ApTrinketSil", trinkets, com.eldanior.system.bijoux.Bijoux.CAPACITY);
        familier(ui, pr);
        ui.set("#ApStorageCount.Text", used(storage) + " / " + cap(storage) + " cases");
        int packCap = cap(backpack);
        ui.set("#ApStatusView.Visible", !pack);                             // cadre du haut : statut ou sac a dos
        ui.set("#ApPackView.Visible", pack);
        ui.set("#ApTopTitle.Text", pack ? "Sac à dos" : "Statut");
        ui.set("#ApPackInfo.Text", "Niveau " + Math.max(1, packCap / 9) + "  ·  " + used(backpack) + " / " + packCap + " cases");
        for (int i = 0; i < 4; i++) {                                       // niveaux du sac a dos : 9, 18, 27, 36 cases
            String icon = i == 0 ? "Utility_Leather_Backpack" : "Utility_Leather_Medium_Backpack";
            if (itemExists(icon)) ui.set("#ApPackIcon" + i + ".ItemId", icon);
            ui.set("#ApPackLock" + i + ".Visible", packCap < 9 * (i + 1));
            ui.set("#ApPackOn" + i + ".Visible", pack && packCap >= 9 * (i + 1) && packCap < 9 * (i + 2));
        }
        if (d != null) ui.set("#ApRankName.Text", "Rang " + ProfilTab.getAdventureRank(d.getLevel()));

        Metier[] all = Metier.values();
        int learned = 0, total = 0;
        for (int i = 0; i < all.length; i++) {
            Metier m = all[i];
            boolean has = d != null && d.hasMetier(m);
            if (has) learned++;
            String icon = ICONS.get(m);
            if (icon != null && itemExists(icon)) ui.set("#ApMetIcon" + i + ".ItemId", icon);
            ui.set("#ApMetLock" + i + ".Visible", !has);
            if (!has) {
                ui.set("#ApMetTier" + i + ".Text", "Non appris");
                ui.set("#ApMetTier" + i + ".Style.TextColor", "#6f7889");
                ui.set("#ApMetBar" + i + ".Value", 0f);
                continue;
            }
            // 2026-12-06 : niveau du metier (ateliers/Profession) a la place de l'ancien palier de procs
            String profName = com.eldanior.system.ateliers.Profession.ofMetier(m.name());
            if (profName == null) {
                ui.set("#ApMetTier" + i + ".Text", "Appris");
                ui.set("#ApMetTier" + i + ".Style.TextColor", "#e8b34f");
                ui.set("#ApMetBar" + i + ".Value", 1f);
                continue;
            }
            int xp = d.getProfessionXp(profName);
            int lvl = com.eldanior.system.ateliers.Profession.levelOf(xp);
            boolean max = lvl >= com.eldanior.system.ateliers.Profession.MAX_LEVEL;
            total += lvl;
            int need = com.eldanior.system.ateliers.Profession.xpToNext(lvl);
            float progress = max ? 1f : Math.max(0f, Math.min(1f, com.eldanior.system.ateliers.Profession.xpInLevel(xp) / (float) need));
            ui.set("#ApMetTier" + i + ".Text", "Niveau " + lvl);
            ui.set("#ApMetTier" + i + ".Style.TextColor", max ? "#ffd66b" : "#e8b34f");
            ui.set("#ApMetBar" + i + ".Value", progress);
        }
        ui.set("#ApMetCount.Text", learned + " / " + all.length + " appris");
        ui.set("#ApMetTotal.Text", "Niveaux de métier : " + total);
    }

    /**
     * Zone du familier (2026-12-06, a la place du talisman) : sa case montre l'oeuf de son espece (clic : fenetre de gestion),
     * plus de bouton d'appel dessous (2026-12-07) : Invoquer / Renvoyer au nid se font dans l'onglet Familier.
     */
    private static void familier(UICommandBuilder ui, PlayerRef pr) {
        java.util.UUID id = pr != null ? pr.getUuid() : null;
        String icon = com.eldanior.system.familiers.FamilierManager.slotIcon(id);
        boolean has = icon != null && itemExists(icon);
        ui.set("#ApFamIcon.Visible", has);
        if (has) ui.set("#ApFamIcon.ItemId", icon);
        ui.set("#ApFamSil.Visible", !has);
        ui.set("#ApFamSlot.TooltipText", com.eldanior.system.familiers.FamilierManager.slotTooltip(id));
    }

    /** Silhouettes (#&lt;prefixe>0..n-1, posees sous la grille) : visibles seulement sur une case vide qui existe. */
    private static void silhouettes(UICommandBuilder ui, String prefix, ItemContainer c, int n) {
        for (int i = 0; i < n; i++) {
            boolean empty = c != null && i < c.getCapacity() && ItemStack.isEmpty(c.getItemStack((short) i));
            ui.set(prefix + i + ".Visible", empty);
        }
    }

    private static boolean itemExists(String id) {
        return com.hypixel.hytale.server.core.asset.type.item.config.Item.getAssetMap().getAsset(id) != null;
    }

    private static int cap(ItemContainer c) { return c != null ? c.getCapacity() : 0; }

    private static int used(ItemContainer c) {
        int n = 0;
        if (c != null) for (short s = 0; s < c.getCapacity(); s++) if (!ItemStack.isEmpty(c.getItemStack(s))) n++;
        return n;
    }

    // ================================================================ fiche de l'objet survole (2026-12-06)

    /** Lignes de bonus de la fiche (= IT_LINES de scripts/system/gen_apercu_ui.py). */
    private static final int IT_LINES = 8;

    /**
     * ap_hover_&lt;grille&gt; / ap_unhover_&lt;grille&gt; : fiche de l'objet d'artisan survole a la place des metiers (rarete,
     * bonus, protections). Les cases des grilles du mod n'ont que l'infobulle de base du jeu (sans metadonnee, GridSlots).
     * Envoi leger : seule la fiche part, pas tout l'onglet.
     */
    public static void hover(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store, String action, String json) {
        ItemStack st = null;
        if (action.startsWith("ap_hover_") && json != null) {
            PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
            Player player = store.getComponent(ref, Player.getComponentType());
            ItemContainer c = player != null ? container(Inv.of(player), action.substring("ap_hover_".length()), pr) : null;
            int slot = GridSlots.findInt(json, "SlotId", "SlotIndex", "Slot", "Index");
            if (c != null && slot >= 0 && slot < c.getCapacity()) st = c.getItemStack((short) slot);
        }
        var bijou = st != null && !ItemStack.isEmpty(st) ? com.eldanior.system.bijoux.BijouCatalog.get(st.getItemId()) : null;
        int r = bijou != null ? bijou.rarete()
                : st != null && !ItemStack.isEmpty(st) ? com.eldanior.system.ateliers.CraftBonuses.rarityOf(st) : -1;
        ui.set("#ApItemView.Visible", r >= 0);
        ui.set("#ApMetView.Visible", r < 0);
        if (r < 0) return;
        if (bijou != null) { bijouCard(ui, st, bijou, store.getComponent(ref, PlayerRef.getComponentType())); return; }
        String color = com.eldanior.system.ateliers.CraftBonuses.RARITY_COLOR[r];
        ui.set("#ApItIcon.ItemId", st.getItemId());
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        ui.set("#ApItName.Text", name(st.getItemId(), pr));
        ui.set("#ApItName.Style.TextColor", color);
        ui.set("#ApItRar.Text", com.eldanior.system.ateliers.CraftBonuses.RARITY[r]);
        ui.set("#ApItRar.Style.TextColor", color);
        ui.set("#ApItFlavor.Text", "Fabriqué par un artisan  ·  " + com.eldanior.system.ateliers.CraftBonuses.FLAVOR[r]);
        var bonuses = com.eldanior.system.ateliers.CraftBonuses.parse(com.eldanior.system.ateliers.CraftBonuses.bonusText(st));
        for (int i = 0; i < IT_LINES; i++) {
            boolean on = i < bonuses.size();
            ui.set("#ApItL" + i + ".Visible", on);
            if (!on) continue;
            var b = bonuses.get(i);
            ui.set("#ApItL" + i + ".Text", b.kind().format(b.value()) + "  " + b.kind().label);
            ui.set("#ApItL" + i + ".Style.TextColor", b.kind().resist() ? "#7fd6c4" : "#eef2f8");
        }
    }

    /** Fiche d'un bijou (2026-12-14) : rarete fixe du catalogue, phrase d'ambiance, bonus puis resistances et effets. */
    private static void bijouCard(UICommandBuilder ui, ItemStack st, com.eldanior.system.bijoux.BijouCatalog.Def b, PlayerRef pr) {
        int r = Math.max(0, Math.min(com.eldanior.system.ateliers.CraftBonuses.RARITY.length - 1, b.rarete()));
        String color = com.eldanior.system.ateliers.CraftBonuses.RARITY_COLOR[r];
        ui.set("#ApItIcon.ItemId", st.getItemId());
        ui.set("#ApItName.Text", name(st.getItemId(), pr));
        ui.set("#ApItName.Style.TextColor", color);
        ui.set("#ApItRar.Text", com.eldanior.system.ateliers.CraftBonuses.RARITY[r]);
        ui.set("#ApItRar.Style.TextColor", color);
        ui.set("#ApItFlavor.Text", (b.id().startsWith("Bijou_Collier_") ? "Collier" : "Bague") + "  ·  " + b.texte());
        for (int i = 0; i < IT_LINES; i++) {
            boolean on = i < b.lines().size();
            ui.set("#ApItL" + i + ".Visible", on);
            if (!on) continue;
            var l = b.lines().get(i);
            ui.set("#ApItL" + i + ".Text", l.text());
            ui.set("#ApItL" + i + ".Style.TextColor", switch (l.kind()) {
                case "prot" -> "#7fd6c4";
                case "resist" -> "#c9a6ff";
                case "special" -> "#ffd57a";
                default -> "#eef2f8";
            });
        }
    }

    /** Nom traduit d'un objet (langue du joueur, sinon anglais). */
    private static String name(String id, PlayerRef pr) {
        com.hypixel.hytale.server.core.asset.type.item.config.Item it =
                com.hypixel.hytale.server.core.asset.type.item.config.Item.getAssetMap().getAsset(id);
        if (it == null) return id;
        String key = it.getTranslationKey();
        try {
            var i18n = com.hypixel.hytale.server.core.modules.i18n.I18nModule.get();
            String lang = pr != null ? pr.getLanguage() : null;
            String n = lang != null ? i18n.getMessage(lang, key) : null;
            if (n == null || n.isEmpty() || n.equals(key)) n = i18n.getMessage("en-US", key);
            if (n != null && !n.isEmpty() && !n.equals(key)) return n;
        } catch (Exception ignored) { }
        return id.replace('_', ' ');
    }

    // ================================================================ gestes

    /** ap_click_&lt;grille&gt; / ap_drop_&lt;grille&gt; ; json = evenement brut du client. */
    public static void handle(Ref<EntityStore> ref, Store<EntityStore> store, String action, String json) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        Player player = store.getComponent(ref, Player.getComponentType());
        if (pr == null || player == null || (json == null && !action.startsWith("ap_fam_"))) return;
        Inv inv0 = Inv.of(player);
        if (action.equals("ap_pack_close")) { PACK_VIEW.remove(pr.getUuid()); return; }
        if (action.equals("ap_fam_open")) { com.eldanior.system.familiers.FamilierManager.openPage(ref, store, pr); return; }
        if (action.startsWith("ap_pack_open_")) {                          // icone d'un sac a dos : seulement s'il est atteint
            int lvl = Integer.parseInt(action.substring("ap_pack_open_".length()));
            if (cap(inv0.getBackpack()) >= 9 * (lvl + 1)) PACK_VIEW.add(pr.getUuid());
            else pr.sendMessage(Message.raw("Ce sac à dos n'est pas encore débloqué (Maroquinier).").color("#e0a050"));
            return;
        }
        if (action.startsWith("ap_sort_")) {
            var type = switch (action.substring("ap_sort_".length())) {
                case "rarity" -> com.hypixel.hytale.server.core.inventory.container.SortType.RARITY;
                case "name" -> com.hypixel.hytale.server.core.inventory.container.SortType.NAME;
                default -> com.hypixel.hytale.server.core.inventory.container.SortType.TYPE;
            };
            ItemContainer c = container(inv0, action.equals("ap_sort_pack") ? "pack" : "storage", pr);
            if (c != null && c.getCapacity() > 0) c.sortItems(type);
            return;
        }
        boolean drop = action.startsWith("ap_drop_");
        String g = action.substring(drop ? "ap_drop_".length() : "ap_click_".length());
        Inv inv = Inv.of(player);
        ItemContainer here = container(inv, g, pr);
        if (here == null) return;

        if (drop && g.equals("trinket")) {                                  // seuls les bijoux entrent
            String dragged = GridSlots.findString(json, "DragItemStackId", "ItemStackId", "ItemId");
            int target = GridSlots.findInt(json, "SlotId", "SlotIndex", "Slot", "TargetSlotIndex", "Index");
            if (dragged != null && target >= 0 && target < com.eldanior.system.bijoux.Bijoux.CAPACITY
                    && !com.eldanior.system.bijoux.Bijoux.accepts((short) target, dragged)) {
                pr.sendMessage(Message.raw("Case « " + com.eldanior.system.bijoux.Bijoux.SLOT_NAME[target]
                        + " » : seuls les bijoux de ce type vont ici.").color("#e0a050"));
                return;
            }
        }
        long now = System.currentTimeMillis();
        if (drop) LAST_DROP.put(pr, new Object[]{g, now});
        else {
            Object[] last = LAST_DROP.remove(pr);
            if (last != null && last[0].equals(g) && now - (Long) last[1] < 500) return;
        }
        int slot = GridSlots.findInt(json, "SlotId", "SlotIndex", "Slot", "TargetSlotIndex", "Index");
        int source = GridSlots.findInt(json, "DragSourceSlotId", "SourceSlotId", "SourceSlotIndex", "DragSlotIndex", "SourceSlot", "FromSlot");
        String item = GridSlots.findString(json, "DragItemStackId", "ItemStackId", "ItemId");
        try {
            if (!drop || (source == slot && GridSlots.holds(here, slot, item))) {    // un clic arrive aussi comme un depot sur place
                quick(pr, inv, g, slot, here);
                return;
            }
            for (String other : GRIDS) {                                  // grille d'origine : celle qui porte l'objet
                ItemContainer from = container(inv, other, pr);
                if (from != here && GridSlots.holds(from, source, item)) { move(pr, from, source, here, slot); return; }
            }
            if (GridSlots.holds(here, source, item)) { move(pr, here, source, here, slot); return; }
            EldaniorLogger.info("[Apercu] evenement non reconnu " + action + " : " + json);
        } catch (Exception e) {
            EldaniorLogger.error("[Apercu] " + action, e);
        }
    }

    /** Clic : equiper, ranger, ou passer du sac a la barre (et inversement). */
    private static void quick(PlayerRef pr, Inv inv, String g, int slot, ItemContainer from) {
        if (slot < 0 || slot >= from.getCapacity() || ItemStack.isEmpty(from.getItemStack((short) slot))) return;
        if (g.equals("armor") || g.equals("util") || g.equals("trinket")) {
            if (!move(null, from, slot, inv.getStorage(), -1) && !move(null, from, slot, inv.getHotbar(), -1))
                move(pr, from, slot, inv.getBackpack(), -1);
            return;
        }
        String id = from.getItemStack((short) slot).getItemId();
        if (id != null && id.startsWith("Bijou_")) {                       // bijou : dans sa case (collier, bagues)
            ItemContainer bij = container(inv, "trinket", pr);
            if (bij != null && equip(from, slot, bij, true)) return;
        }
        if (equip(from, slot, inv.getArmor(), true)) return;
        if (equip(from, slot, inv.getUtility(), false)) return;
        if (g.equals("pack")) { if (!move(null, from, slot, inv.getStorage(), -1)) move(pr, from, slot, inv.getHotbar(), -1); return; }
        if (g.equals("storage")) {                                         // sac a dos ouvert : l'inventaire y range
            if (packView(pr, inv) && move(null, from, slot, inv.getBackpack(), -1)) return;
            move(pr, from, slot, inv.getHotbar(), -1);
            return;
        }
        if (!move(null, from, slot, inv.getStorage(), -1)) move(pr, from, slot, inv.getBackpack(), -1);   // barre -> sac, puis sac a dos
    }

    /** Pose l'objet dans une case libre de to qui l'accepte ; armure : sinon remplace la piece de sa case. */
    private static boolean equip(ItemContainer from, int fs, ItemContainer to, boolean replace) {
        ItemStack st = from.getItemStack((short) fs);
        for (short s = 0; s < to.getCapacity(); s++) {
            if (!ItemStack.isEmpty(to.getItemStack(s)) || !to.canAddItemStackToSlot(s, st, true, true)) continue;
            var tx = to.addItemStackToSlot(s, st);
            if (tx != null && tx.succeeded()) { GridSlots.putBack(from, fs, tx.getRemainder()); return true; }
        }
        if (!replace) return false;
        for (short s = 0; s < to.getCapacity(); s++)
            if (!ItemStack.isEmpty(to.getItemStack(s)) && swap(from, fs, to, s)) return true;
        return false;
    }

    /**
     * Deplace la pile de from[fs] vers to (case ts, ou la premiere qui l'accepte si ts &lt; 0). Case visee prise par un
     * autre objet : echange (si les filtres l'acceptent). pr null : pas de message si rien n'a pu etre pose.
     */
    private static boolean move(PlayerRef pr, ItemContainer from, int fs, ItemContainer to, int ts) {
        if (fs < 0 || fs >= from.getCapacity() || (from == to && fs == ts)) return false;
        ItemStack st = from.getItemStack((short) fs);
        if (ItemStack.isEmpty(st)) return false;
        if (ts >= 0 && ts < to.getCapacity()) {
            ItemStack target = to.getItemStack((short) ts);
            if (!ItemStack.isEmpty(target) && !target.getItemId().equals(st.getItemId())) {
                if (swap(from, fs, to, ts)) return true;
                if (pr != null) pr.sendMessage(Message.raw("Cet objet ne va pas dans cette case.").color("#e0a050"));
                return false;
            }
            var tx = to.addItemStackToSlot((short) ts, st);
            if (tx != null && tx.succeeded()) { GridSlots.putBack(from, fs, tx.getRemainder()); return true; }
        }
        var tx = to.addItemStack(st);
        if (tx == null || !tx.succeeded()) {
            if (pr != null) pr.sendMessage(Message.raw("Pas de place pour cet objet ici.").color("#e0a050"));
            return false;
        }
        GridSlots.putBack(from, fs, tx.getRemainder());
        return true;
    }

    /** Echange from[fs] et to[ts] si chaque case accepte l'objet de l'autre ; sinon tout est remis en place. */
    private static boolean swap(ItemContainer from, int fs, ItemContainer to, int ts) {
        short a = (short) fs, b = (short) ts;
        ItemStack sa = from.getItemStack(a), sb = to.getItemStack(b);
        if (ItemStack.isEmpty(sa) || ItemStack.isEmpty(sb)) return false;
        var ra = from.removeItemStackFromSlot(a);
        var rb = to.removeItemStackFromSlot(b);
        boolean okA = ra != null && ra.succeeded(), okB = rb != null && rb.succeeded();
        if (okA && okB && to.canAddItemStackToSlot(b, sa, true, true) && from.canAddItemStackToSlot(a, sb, true, true)) {
            var ta = to.addItemStackToSlot(b, sa);
            var tb = from.addItemStackToSlot(a, sb);
            if (ta != null && ta.succeeded() && tb != null && tb.succeeded()) return true;
            if (ta == null || !ta.succeeded()) to.setItemStackForSlot(b, sa);    // ne devrait pas arriver (verifie juste avant)
            if (tb == null || !tb.succeeded()) from.setItemStackForSlot(a, sb);
            return true;
        }
        if (okA) from.setItemStackForSlot(a, sa);                          // remise en place
        if (okB) to.setItemStackForSlot(b, sb);
        return false;
    }

    /* Grilles de l'onglet, pour les liaisons d'evenements de SystemScreen. */
    /** Boutons de l'onglet (vue du sac, tri) : identifiant -> action. */
    public static List<String[]> buttons() {
        return List.of(new String[]{"#ApPack0", "ap_pack_open_0"}, new String[]{"#ApPack1", "ap_pack_open_1"},
                new String[]{"#ApPack2", "ap_pack_open_2"}, new String[]{"#ApPack3", "ap_pack_open_3"},
                new String[]{"#ApPackBack", "ap_pack_close"},
                new String[]{"#ApSortType", "ap_sort_type"}, new String[]{"#ApSortRarity", "ap_sort_rarity"},
                new String[]{"#ApSortName", "ap_sort_name"},
                new String[]{"#ApPackSort", "ap_sort_pack"},
                new String[]{"#ApFamSlot", "ap_fam_open"});
    }

    public static List<String[]> bindings() {
        return List.of(new String[]{"#ApArmorGrid", "armor"}, new String[]{"#ApUtilGrid", "util"},
                new String[]{"#ApStorageGrid", "storage"}, new String[]{"#ApHotbarGrid", "hotbar"},
                new String[]{"#ApPackGrid", "pack"}, new String[]{"#ApTrinketGrid", "trinket"});
    }
}
