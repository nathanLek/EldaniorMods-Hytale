package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.classes.ClassManager;
import com.eldanior.system.classes.models.ClassModel;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.*;
import com.eldanior.system.util.Players;

public class CompetencesTab {

    /** Fiches de passifs (= CARDS de gen_competences_ui.py) ; plus de pages depuis le 2026-12-03 : la liste defile. */
    public static final int MAX_SKILL_SLOTS = 80;

    /** Per-player state for pagination, tab view, and cooldowns */
    private static final java.util.concurrent.ConcurrentHashMap<java.util.UUID, PlayerSkillState> playerStates = new java.util.concurrent.ConcurrentHashMap<>();

    private static PlayerSkillState getState(java.util.UUID uuid) {
        return playerStates.computeIfAbsent(uuid, k -> new PlayerSkillState());
    }

    private static class PlayerSkillState {
        int currentPage = 0;
        boolean viewingActives = true;                 // runes actives d'abord (2026-11-12)
        String key = "E";                              // emplacement choisi de l'onglet Classes : A, E, R, T ou P (2026-12-01)
        String selected = null;                        // competence choisie dans la liste (null = celle de la touche)
        int listPage = 0;                              // page de la liste des competences
        boolean hasCooldownActive = false;
        final Map<Integer, CooldownEntry> activeCooldowns = new HashMap<>();
        String pendingForget = null;                   // passif en attente de confirmation d'oubli
        int filter = 0;                                // filtre par theme (0 = tout)
    }

    /** Une ligne de la liste : un passif avec son rang. */
    private record Entry(String id, PassiveSkill skill, int rank, boolean learned) {}

    /** Passifs du joueur (classe + appris), sans les metiers (deja dans l'Apercu, 2026-12-03). Tri : rang le plus haut d'abord. */
    private static List<Entry> buildEntries(PlayerLevelData data) {
        Map<PassiveSkill, Integer> ranks = new LinkedHashMap<>();
        ClassModel classModel = ClassManager.get(data.getPlayerClassId());
        if (classModel != null) for (PassiveSkill.Ranked r : classModel.getClassPassives()) ranks.merge(r.skill(), r.rank(), Math::max);
        for (String id : data.getUnlockedSkills()) {
            PassiveSkill p = PassiveSkill.fromName(id);
            if (p != null) ranks.merge(p, data.getLearnedRank(id), Math::max);
        }
        List<Entry> passives = new ArrayList<>();
        for (Map.Entry<PassiveSkill, Integer> e : ranks.entrySet()) {
            passives.add(new Entry(e.getKey().name(), e.getKey(), e.getValue(), data.getLearnedRank(e.getKey().name()) > 0));
        }
        passives.sort(Comparator.comparingInt((Entry e) -> -e.rank()).thenComparing(e -> e.skill().getTheme().ordinal())
                .thenComparing(e -> e.skill().getDisplayName()));
        return passives;
    }

    /** Filtres par theme (boutons #SkillFilter0..9). */
    private static final String[] FILTERS = {"Tout", "Attaque", "Magie", "Défense", "Vie", "Endurance", "Agilité", "Chance", "Divin"};
    /** Nombre de filtres (#SkillFilter0..8, = SK_FILTERS de gen_pages_ui.py). */
    public static final int FILTER_COUNT = 9;

    private static boolean matches(Entry e, int filter) {
        if (filter <= 0) return true;
        if (e.skill() == null) return false;
        return switch (filter) {
            case 1 -> e.skill().getTheme() == PassiveSkill.Theme.ATTAQUE;
            case 2 -> e.skill().getTheme() == PassiveSkill.Theme.MAGIE;
            case 3 -> e.skill().getTheme() == PassiveSkill.Theme.DEFENSE;
            case 4 -> e.skill().getTheme() == PassiveSkill.Theme.VIE;
            case 5 -> e.skill().getTheme() == PassiveSkill.Theme.ENDURANCE;
            case 6 -> e.skill().getTheme() == PassiveSkill.Theme.AGILITE;
            case 7 -> e.skill().getTheme() == PassiveSkill.Theme.CHANCE;
            case 8 -> e.skill().isDivine();
            default -> true;
        };
    }

    /** Liste affichee : celle du joueur, filtree par theme. */
    private static List<Entry> visibleEntries(PlayerLevelData data, PlayerSkillState state) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : buildEntries(data)) if (matches(e, state.filter)) out.add(e);
        return out;
    }

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null) return;
        java.util.UUID playerUUID = Players.uuidOrNil(ref, store);
        PlayerSkillState state = getState(playerUUID);
        state.hasCooldownActive = false;
        state.activeCooldowns.clear();

        // Onglet « Classes » (2026-12-01) : build, emplacements A / E / R / P, fiche de la capacite (ClassesView)
        int activePassives = 0;
        for (Entry e : buildEntries(data)) if (e.skill() != null && data.isSkillEnabled(e.id())) activePassives++;
        state.listPage = ClassesView.populate(ui, ref, store, data, state.key, activePassives, state.selected, state.listPage);
        ui.set("#SkPassiveView.Visible", !state.viewingActives);

        ui.set("#SkillTabPassive.Background", state.viewingActives ? "#141a24" : "#3d2f14");
        ui.set("#SkillTabActive.Background", state.viewingActives ? "#3d2f14" : "#141a24");
        ui.set("#SkillTabPassiveOn.Visible", !state.viewingActives);
        ui.set("#SkillTabActiveOn.Visible", state.viewingActives);

        // Actives = runes (emplacements et sac, RunesTab) ; Passives = competences passives (liste ci-dessous ; metiers dans l Apercu)
        ui.set("#RuneManager.Visible", state.viewingActives);
        ui.set("#SkillPager.Visible", !state.viewingActives);
        ui.set("#SkillCardList.Visible", !state.viewingActives);
        ui.set("#SkillFilters.Visible", !state.viewingActives);
        if (state.viewingActives) {                    // liste des competences (ClassesView) : plus de grilles de runes
            for (int i = 0; i < MAX_SKILL_SLOTS; i++) ui.set("#SkillCard" + i + ".Visible", false);
            return;
        }

        // Filtres (puces, fond or quand actif) et compteurs de l'en-tete (2026-12-03)
        for (int k = 0; k < FILTERS.length; k++) {
            boolean on = k == state.filter;
            ui.set("#SkillFilter" + k + "On.Visible", on);
            ui.set("#SkillFilter" + k + "Lbl.Style.TextColor", on ? "#1a1206" : "#e9eef7");
        }
        List<Entry> all = buildEntries(data);
        int actives = 0, mastered = 0;
        for (Entry e : all) {
            actives++;
            if (data.isSkillMastered(e.id())) mastered++;
        }
        ui.set("#SkPsvActive.Text", String.valueOf(actives));
        ui.set("#SkPsvLearned.Text", data.countLearnedPassives() + " / " + PlayerLevelData.MAX_LEARNED_PASSIVES);
        ui.set("#SkPsvMastered.Text", String.valueOf(mastered));

        List<Entry> list = visibleEntries(data, state);
        state.currentPage = 0;                         // liste a defilement (2026-12-03)
        int startIdx = 0;

        ui.set("#SkillCount.Text", state.filter == 0 ? "PASSIFS (" + all.size() + ")"
                : FILTERS[state.filter].toUpperCase() + " (" + list.size() + ")");
        ui.set("#SkillPage.Text", list.isEmpty() ? (state.filter == 0 ? "Aucun passif pour le moment" : "Aucun passif de ce thème")
                : (state.filter == 0 ? "" : FILTERS[state.filter] + "  ·  ") + list.size() + " fiche" + (list.size() > 1 ? "s" : "")
                + (list.size() > MAX_SKILL_SLOTS ? "  ·  " + MAX_SKILL_SLOTS + " affichées" : ""));

        for (int i = 0; i < MAX_SKILL_SLOTS; i++) {
            int listIdx = startIdx + i;
            if (listIdx >= list.size()) { ui.set("#SkillCard" + i + ".Visible", false); continue; }
            Entry e = list.get(listIdx);
            ui.set("#SkillCard" + i + ".Visible", true);
            int icon = themeIcon(e);
            for (int k = 0; k < THEME_ICONS; k++) ui.set("#SkIc" + i + "T" + k + ".Visible", k == icon);

            // Fiche v2 (2026-12-03) : nom, compteur de rang, rarete, description, maitrise ; plus d'ON / OFF ni de rang suivant
            PassiveSkill skill = e.skill();
            int rank = e.rank();
            String color = skill.isDivine() ? getSkillRarityColor("DIVIN") : getSkillRarityColor(PassiveSkill.rankKey(rank));
            boolean isMastered = data.isSkillMastered(e.id());
            String rankName = skill.getRankName(rank);
            ui.set("#SkillName" + i + ".Text", rankName.equals(skill.getDisplayName()) || skill.isDivine()
                    ? skill.getDisplayName() : skill.getDisplayName() + "  ·  " + rankName);
            ui.set("#SkillRank" + i + ".Text", skill.isDivine() ? "Divin" : "Rang " + rank + " / " + skill.getMaxRank());
            ui.set("#SkillType" + i + ".Text", (skill.isDivine() ? "Divin" : PassiveSkill.rankLabel(rank)) + "  ·  " + skill.getTheme().label);
            ui.set("#SkillType" + i + ".Style.TextColor", color);
            ui.set("#SkillBorder" + i + ".Background", color);
            ui.set("#SkillDesc" + i + ".Text", skill.getDescription(rank) + (isMastered ? "  (maîtrisé : effet +10 %)" : ""));
            mastery(ui, i, data.getSkillProgression(e.id()), isMastered);

            // Oublier : seulement un passif appris (un passif de classe reste) ; deuxieme clic = confirmation
            boolean confirm = e.id().equals(state.pendingForget);
            ui.set("#SkillForget" + i + ".Visible", e.learned());
            ui.set("#SkillForget" + i + ".Text", confirm ? "SÛR ?" : "OUBLIER");
        }
    }

    /** Icones de theme des fiches (#SkIc&lt;i&gt;T&lt;k&gt;, = THEMES de gen_competences_ui.py) : 7 themes, Peche, Ange. */
    private static final int THEME_ICONS = 9;

    private static int themeIcon(Entry e) {
        if (e.skill() == null) return 0;
        return switch (e.skill().getTheme()) {
            case ATTAQUE -> 0; case MAGIE -> 1; case DEFENSE -> 2; case VIE -> 3; case ENDURANCE -> 4;
            case AGILITE -> 5; case CHANCE -> 6; case PECHE -> 7; case ANGE -> 8;
        };
    }

    /** Barre de maitrise en 10 segments et pourcentage (MAITRISE dore a 100 %). */
    private static void mastery(UICommandBuilder ui, int i, float progression, boolean mastered) {
        int filled = mastered ? 10 : (int) Math.floor(progression / 10f);
        for (int k = 0; k < 10; k++) {
            ui.set("#SkillMa" + i + "S" + k + ".Background", k < filled ? (mastered ? "#FFD700" : "#4caf50") : "#222a36");
        }
        ui.set("#SkillMasteryVal" + i + ".Text", mastered ? "MAÎTRISÉ" : String.format(java.util.Locale.FRANCE, "%.1f %%", progression));
        ui.set("#SkillMasteryVal" + i + ".Style.TextColor", mastered ? "#FFD700" : "#7ed47e");
    }

    /** Choix d'un filtre par theme. */
    public static void setFilter(java.util.UUID uuid, String index) {
        PlayerSkillState s = getState(uuid);
        try { s.filter = Math.max(0, Math.min(FILTERS.length - 1, Integer.parseInt(index))); } catch (NumberFormatException ignored) { }
        s.currentPage = 0;
        s.pendingForget = null;
    }

    private static Entry entryAt(PlayerLevelData data, PlayerSkillState state, String slotIndex) {
        int idx;
        try { idx = Integer.parseInt(slotIndex); } catch (NumberFormatException e) { return null; }
        List<Entry> list = visibleEntries(data, state);
        int realIdx = state.currentPage * MAX_SKILL_SLOTS + idx;
        return realIdx >= 0 && realIdx < list.size() ? list.get(realIdx) : null;
    }

    /** Oublier un passif appris : premier clic = « Sûr ? », second clic = oubli (rang et maitrise perdus). */
    public static boolean handleForget(String slotIndex, Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        PlayerSkillState state = getState(Players.uuidOrNil(ref, store));
        if (data == null || state.viewingActives) return false;
        Entry e = entryAt(data, state, slotIndex);
        if (e == null || e.skill() == null || !e.learned()) return false;
        if (!e.id().equals(state.pendingForget)) { state.pendingForget = e.id(); return true; }
        state.pendingForget = null;
        data.forgetPassive(e.id());
        store.putComponent(ref, type, data);
        com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(ref, store, data);
        com.hypixel.hytale.server.core.universe.PlayerRef pr = store.getComponent(ref, com.hypixel.hytale.server.core.universe.PlayerRef.getComponentType());
        if (pr != null) pr.sendMessage(com.hypixel.hytale.server.core.Message.raw("Passif oublié : " + e.skill().getDisplayName()
                + ". (" + data.countLearnedPassives() + " / " + PlayerLevelData.MAX_LEARNED_PASSIVES + " appris)"));
        return true;
    }

    public static boolean hasCooldownActive() {
        // Check if ANY player has active cooldowns (used by SystemScreen to decide timer)
        for (PlayerSkillState s : playerStates.values()) {
            if (s.hasCooldownActive) return true;
        }
        return false;
    }

    public static boolean hasCooldownActive(java.util.UUID uuid) {
        PlayerSkillState state = playerStates.get(uuid);
        return state != null && state.hasCooldownActive;
    }

    /** Les fiches n'affichent plus de recharge (2026-12-03) : rien a mettre a jour. */
    public static void updateCooldownTimers(UICommandBuilder ui, java.util.UUID uuid) {
        PlayerSkillState state = playerStates.get(uuid);
        if (state == null) return;
        state.activeCooldowns.clear();
        state.hasCooldownActive = false;
    }

    private static class CooldownEntry {
        final long endTime;
        CooldownEntry(long endTime) { this.endTime = endTime; }
    }

    public static void switchToPassives(java.util.UUID uuid) { selectKey(uuid, "P"); }
    public static void switchToActives(java.util.UUID uuid) { selectKey(uuid, "E"); }

    /** Emplacement choisi dans l'onglet Classes : A / E / R = runes et fiche de la capacite, P = passifs. */
    public static void selectKey(java.util.UUID uuid, String key) {
        if (!java.util.Arrays.asList(ClassesView.KEYS).contains(key)) return;
        PlayerSkillState s = getState(uuid);
        boolean passives = "P".equals(key);
        if (passives && s.viewingActives) { s.currentPage = 0; s.pendingForget = null; }
        s.key = key;
        s.viewingActives = !passives;
        s.selected = null;
        s.listPage = 0;
    }

    /** Clic sur la ligne i de la liste : cette competence s'affiche dans la fiche. */
    public static void selectRow(Ref<EntityStore> ref, Store<EntityStore> store, String index) {
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (data == null) return;
        PlayerSkillState s = getState(Players.uuidOrNil(ref, store));
        try { s.selected = ClassesView.rowAt(ref, store, data, s.listPage, Integer.parseInt(index)); } catch (NumberFormatException ignored) { }
    }

    /**
     * Clic sur une ligne (2026-12-02) : la competence est associee tout de suite a la touche ouverte (E, R ou T) ; sur A ou P,
     * elle est seulement choisie. Remplace le bouton « Associer » de la fiche, qui n'apparait plus qu'au survol.
     */
    public static void clickRow(Ref<EntityStore> ref, Store<EntityStore> store, String index) {
        selectRow(ref, store, index);
        PlayerSkillState s = getState(Players.uuidOrNil(ref, store));
        if (s.selected != null && ("E".equals(s.key) || "R".equals(s.key) || "T".equals(s.key))) assign(ref, store);
    }

    /** Clic droit sur une ligne : la competence quitte sa touche (E, R ou T). */
    public static void rightClickRow(Ref<EntityStore> ref, Store<EntityStore> store, String index) {
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (data == null) return;
        String rune = rowSkill(ref, store, index);
        String k = rune != null ? com.eldanior.system.skills.runes.Competences.keyOf(ref, store, data, rune) : null;
        if (k == null) { tell(ref, store, "Cette compétence n'est sur aucune touche."); return; }
        String err = com.eldanior.system.skills.runes.Competences.unassign(ref, store, data, k);
        tell(ref, store, err != null ? err : "Touche " + k + " libérée.");
        getState(Players.uuidOrNil(ref, store)).selected = null;
    }

    /** Competence de la ligne i de la page affichee (survol), null si vide. */
    public static String rowSkill(Ref<EntityStore> ref, Store<EntityStore> store, String index) {
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (data == null) return null;
        PlayerSkillState s = getState(Players.uuidOrNil(ref, store));
        try { return ClassesView.rowAt(ref, store, data, s.listPage, Integer.parseInt(index)); } catch (NumberFormatException e) { return null; }
    }

    /** Touche ouverte dans l'onglet Classes (A, E, R, T ou P). */
    public static String openKey(java.util.UUID uuid) { return getState(uuid).key; }

    /** « Associer a X » : la competence choisie prend la touche de l'emplacement ouvert. */
    public static void assign(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        PlayerSkillState s = getState(Players.uuidOrNil(ref, store));
        if (data == null || s.selected == null || "A".equals(s.key) || "P".equals(s.key)) return;
        String err = com.eldanior.system.skills.runes.Competences.assign(ref, store, data, s.key, s.selected);
        tell(ref, store, err != null ? err : "Compétence associée à " + s.key + " : " + s.selected.replace("Rune_", "") + ".");
        if (err == null) s.selected = null;
    }

    /** « Retirer » : la touche ouverte n'a plus de competence. */
    public static void unassign(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        PlayerSkillState s = getState(Players.uuidOrNil(ref, store));
        if (data == null || "A".equals(s.key) || "P".equals(s.key)) return;
        String err = com.eldanior.system.skills.runes.Competences.unassign(ref, store, data, s.key);
        if (err != null) tell(ref, store, err);
        s.selected = null;
    }

    private static void tell(Ref<EntityStore> ref, Store<EntityStore> store, String text) {
        com.hypixel.hytale.server.core.universe.PlayerRef pr = store.getComponent(ref, com.hypixel.hytale.server.core.universe.PlayerRef.getComponentType());
        if (pr != null) pr.sendMessage(com.hypixel.hytale.server.core.Message.raw(text));
    }


    private static String getSkillRarityColor(String rarity) {
        return switch (rarity) {
            case "DIVIN" -> "#7EB8DA";
            case "LEGENDAIRE" -> "#FFD700";
            case "EPIQUE" -> "#9C27B0";
            case "UNIQUE" -> "#cc4444";
            case "RARE" -> "#2196F3";
            case "UNCOMMON" -> "#4CAF50";
            case "FAMILLE" -> "#E91E63";
            default -> "#8899aa";
        };
    }
}
