package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.configs.Rarity;
import com.eldanior.system.titles.TitleManager;
import com.eldanior.system.titles.models.TitleBonus;
import com.eldanior.system.titles.models.TitleModel;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Onglet Titres du menu systeme, refait le 2026-12-03 (« refais le design de la page titres ») : bloc genere par
 * scripts/system/gen_pages_ui.py (>>> Titres).
 *  - « Titre affiche » : nom a la couleur de sa rarete, rarete et categorie, description, bonus du titre, « Ne rien afficher » ;
 *  - « Bonus de vos titres » : bonus cumules de TOUS les titres obtenus (6 tuiles), affiches ou non ;
 *  - collection par rarete (obtenus / total) ;
 *  - liste en cartes sur 2 colonnes, qui defile : vue Obtenus (bouton Afficher) ou A decouvrir (grisee, description = comment
 *    l'obtenir), filtre par rarete. Les boutons d'une carte visent la liste affichee (SHOWN), pas l'ordre des titres obtenus.
 */
public class TitresTab {

    /** Cartes de la liste (= TT_CARDS de gen_pages_ui.py, 2 par ligne #TtLine). */
    public static final int MAX_TITLE_SLOTS = 60;
    /** Filtres de rarete : 0 = toutes, puis Rarity.values() dans l'ordre (#TtRar0..6). */
    public static final int RARITY_FILTERS = Rarity.values().length + 1;

    private static final String[] RARITY_COLORS = {"#c9d2dd", "#4fa3ff", "#c58cff", "#ff6b6b", "#f2c45e", "#5fe6ff"};
    private static final String[] RARITY_LABELS = {"Commun", "Rare", "Épique", "Unique", "Légendaire", "Divin"};

    /** Etat de l'onglet par joueur : vue (false = obtenus, true = a decouvrir) et filtre de rarete. */
    private static final class State { boolean locked; int rarity; }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();
    /** Titres des cartes affichees, par joueur (index de la carte -> id du titre). */
    private static final Map<UUID, List<String>> SHOWN = new ConcurrentHashMap<>();

    private static State state(UUID id) { return STATES.computeIfAbsent(id, k -> new State()); }

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (data == null || pr == null) return;
        State st = state(pr.getUuid());

        Set<String> owned = new HashSet<>();
        if (data.getUnlockedTitles() != null) owned.addAll(data.getUnlockedTitles());
        List<TitleModel> all = new ArrayList<>(TitleManager.getAll());

        // ---- titre affiche
        String currentId = data.getCurrentTitle();
        TitleModel current = currentId != null && !currentId.isEmpty() ? TitleManager.get(currentId) : null;
        if (current != null) {
            ui.set("#TitreActuelName.Text", current.getDisplayName());
            ui.set("#TitreActuelName.Style.TextColor", color(current.getRarity()));
            ui.set("#TtCurMeta.Text", label(current.getRarity()) + "  ·  " + current.getCategory().getDisplayName());
            ui.set("#TitreActuelDesc.Text", current.getDescription());
            ui.set("#TitreActuelBonus.Text", formatBonus(current.getBonus()));
        } else {
            ui.set("#TitreActuelName.Text", "Aucun titre affiché");
            ui.set("#TitreActuelName.Style.TextColor", "#9aa4b8");
            ui.set("#TtCurMeta.Text", "");
            ui.set("#TitreActuelDesc.Text", "Choisissez « Afficher » sur un de vos titres, dans la liste ci-dessous.");
            ui.set("#TitreActuelBonus.Text", "");
        }
        ui.set("#TtClear.Visible", current != null);

        // ---- bonus cumules de tous les titres obtenus
        TitleBonus sum = computeCumulativeBonus(data.getUnlockedTitles());
        int[] v = {sum.strength(), sum.vitality(), sum.intelligence(), sum.endurance(), sum.agility(), sum.luck()};
        for (int k = 0; k < v.length; k++) {
            ui.set("#TtB" + k + ".Text", "+" + v[k]);
            ui.set("#TtB" + k + ".Style.TextColor", v[k] > 0 ? "#8fe0a0" : "#8a94a8");
        }

        // ---- collection par rarete
        Rarity[] rs = Rarity.values();
        int ownedCount = 0;
        for (int k = 0; k < rs.length; k++) {
            int have = 0, total = 0;
            for (TitleModel t : all) if (t.getRarity() == rs[k]) { total++; if (owned.contains(t.getId())) have++; }
            ownedCount += have;
            ui.set("#TtR" + k + ".Text", have + " / " + total);
        }

        // ---- filtres
        ui.set("#TtView0On.Visible", !st.locked);
        ui.set("#TtView1On.Visible", st.locked);
        ui.set("#TtView0OnLbl.Text", "Obtenus (" + ownedCount + ")");
        ui.set("#TtView1OnLbl.Text", "À découvrir (" + (all.size() - ownedCount) + ")");
        for (int k = 0; k < RARITY_FILTERS; k++) ui.set("#TtRar" + k + "On.Visible", k == st.rarity);

        // ---- liste
        List<TitleModel> list = new ArrayList<>();
        for (TitleModel t : all) {
            if (owned.contains(t.getId()) == st.locked) continue;
            if (st.rarity > 0 && t.getRarity() != rs[st.rarity - 1]) continue;
            list.add(t);
        }
        list.sort(Comparator.comparing((TitleModel t) -> !t.getId().equals(currentId))
                .thenComparing(t -> -t.getRarity().ordinal())
                .thenComparing(TitleModel::getDisplayName, String.CASE_INSENSITIVE_ORDER));
        List<String> shown = new ArrayList<>();
        ui.set("#TtCount.Text", list.size() > MAX_TITLE_SLOTS ? MAX_TITLE_SLOTS + " affichés sur " + list.size() + " : filtrez par rareté"
                : list.size() + " titre" + (list.size() > 1 ? "s" : ""));
        ui.set("#TtEmpty.Visible", list.isEmpty());
        if (list.isEmpty()) ui.set("#TtEmpty.Text", st.locked ? "Vous avez tous les titres de cette rareté !"
                : "Aucun titre obtenu" + (st.rarity > 0 ? " de cette rareté" : "") + " pour le moment. Ils se gagnent en jouant : "
                + "combats, quêtes, métiers, duels, exploration...");
        for (int i = 0; i < MAX_TITLE_SLOTS; i++) {
            boolean on = i < list.size();
            ui.set("#TitleRow" + i + ".Visible", on);
            if (i % 2 == 0) ui.set("#TtLine" + (i / 2) + ".Visible", on);
            if (!on) continue;
            TitleModel t = list.get(i);
            shown.add(t.getId());
            boolean equipped = t.getId().equals(currentId);
            String c = color(t.getRarity());
            ui.set("#TtBar" + i + ".Background", st.locked ? "#3a4250" : c);
            ui.set("#TitleName" + i + ".Text", t.getDisplayName());
            ui.set("#TitleName" + i + ".Style.TextColor", st.locked ? "#8a94a8" : equipped ? "#f2c45e" : "#eef2f8");
            ui.set("#TitleRarity" + i + ".Text", label(t.getRarity()));
            ui.set("#TitleRarity" + i + ".Style.TextColor", st.locked ? "#6b7486" : c);
            ui.set("#TtCat" + i + ".Text", t.getCategory().getDisplayName());
            ui.set("#TitleDesc" + i + ".Text", t.getDescription());
            ui.set("#TitleBonus" + i + ".Text", formatBonus(t.getBonus()));
            ui.set("#TitleBonus" + i + ".Style.TextColor", st.locked ? "#6b7486" : "#8fe0a0");
            ui.set("#TitleBtn" + i + ".Visible", !st.locked && !equipped);
            ui.set("#TtOn" + i + ".Visible", !st.locked && equipped);
            ui.set("#TtLock" + i + ".Visible", st.locked);
        }
        SHOWN.put(pr.getUuid(), shown);
    }

    /** Bouton « Afficher » de la carte i (liste affichee). */
    public static boolean handleEquip(String titleIndex, Ref<EntityStore> ref, Store<EntityStore> store) {
        int idx;
        try { idx = Integer.parseInt(titleIndex); } catch (NumberFormatException e) { return false; }
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (data == null || pr == null) return false;
        List<String> shown = SHOWN.get(pr.getUuid());
        if (shown == null || idx < 0 || idx >= shown.size()) return false;
        String titleId = shown.get(idx);
        if (data.getUnlockedTitles() == null || !data.getUnlockedTitles().contains(titleId) || TitleManager.get(titleId) == null) return false;
        data.setCurrentTitle(titleId);
        store.putComponent(ref, type, data);
        com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(ref, store, data);
        return true;
    }

    /** « Ne rien afficher » : le titre affiche est purement decoratif, les bonus de tous les titres restent. */
    public static boolean handleClear(Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null) return false;
        data.setCurrentTitle("");
        store.putComponent(ref, type, data);
        return true;
    }

    /** Filtres : « view0 » / « view1 » (obtenus / a decouvrir), « rarN » (0 = toutes). */
    public static boolean handleFilter(String what, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr == null || what == null) return false;
        State st = state(pr.getUuid());
        if (what.startsWith("view")) st.locked = what.equals("view1");
        else if (what.startsWith("rar")) {
            try { st.rarity = Math.max(0, Math.min(RARITY_FILTERS - 1, Integer.parseInt(what.substring(3)))); }
            catch (NumberFormatException e) { return false; }
        } else return false;
        return true;
    }

    private static String color(Rarity r) { return RARITY_COLORS[Math.min(r.ordinal(), RARITY_COLORS.length - 1)]; }

    private static String label(Rarity r) { return RARITY_LABELS[Math.min(r.ordinal(), RARITY_LABELS.length - 1)]; }

    private static TitleBonus computeCumulativeBonus(List<String> unlockedIds) {
        if (unlockedIds == null || unlockedIds.isEmpty()) return TitleBonus.NONE;
        int str = 0, vit = 0, intel = 0, end = 0, agl = 0, lck = 0;
        for (String id : unlockedIds) {
            TitleModel t = TitleManager.get(id);
            if (t != null) {
                TitleBonus b = t.getBonus();
                str += b.strength();
                vit += b.vitality();
                intel += b.intelligence();
                end += b.endurance();
                agl += b.agility();
                lck += b.luck();
            }
        }
        return new TitleBonus(str, vit, intel, end, agl, lck);
    }

    private static String formatBonus(TitleBonus bonus) {
        if (bonus == null || bonus.equals(TitleBonus.NONE)) return "Aucun bonus";
        List<String> parts = new ArrayList<>();
        if (bonus.strength() != 0) parts.add("Force +" + bonus.strength());
        if (bonus.vitality() != 0) parts.add("Vitalité +" + bonus.vitality());
        if (bonus.intelligence() != 0) parts.add("Intelligence +" + bonus.intelligence());
        if (bonus.endurance() != 0) parts.add("Endurance +" + bonus.endurance());
        if (bonus.agility() != 0) parts.add("Agilité +" + bonus.agility());
        if (bonus.luck() != 0) parts.add("Chance +" + bonus.luck());
        return parts.isEmpty() ? "Aucun bonus" : String.join("  ·  ", parts);
    }
}
