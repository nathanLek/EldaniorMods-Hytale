package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.configs.Rarity;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.eldanior.system.titles.TitleBonuses;
import com.eldanior.system.titles.TitleManager;
import com.eldanior.system.titles.models.TitleModel;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Onglet Titres du menu systeme (refonte du 2026-12-20, design v2) : bloc genere par scripts/system/gen_pages_ui.py
 * (>>> Titres).
 * Le joueur ne voit QUE ses titres obtenus : ni titres verrouilles, ni totaux, ni condition ou nom du rang suivant
 * (« le joueur ne doit pas savoir ce qu'il peut debloquer »). Pas de categories.
 *  - en haut : titre equipe (seul a donner ses effets) et nombre de titres obtenus par rarete ;
 *  - a gauche : un titre obtenu par ligne, qui defile, avec recherche ;
 *  - a droite : fiche du titre choisi (comment il a ete obtenu, effets en pastilles, particularites, rangs obtenus) et
 *    bouton Equiper.
 */
public class TitresTab {

    /** Lignes de la liste (= TT_ROWS de gen_pages_ui.py). */
    public static final int MAX_ROWS = 160;
    /** Lignes de rangs de la fiche (= TT_RANKS). */
    public static final int MAX_RANKS = 7;
    /** Pastilles d'effets de la fiche, 2 par ligne (= TT_FX). */
    public static final int MAX_FX = 10;
    /** Cle du champ de recherche dans les donnees d'evenement. */
    public static final String SEARCH_KEY = "@TtSearch";

    private static final String[] RARITY_COLORS = {"#c9d2dd", "#4fa3ff", "#c58cff", "#ff6b6b", "#f2c45e", "#5fe6ff"};
    private static final String[] RARITY_LABELS = {"Commun", "Rare", "Épique", "Unique", "Légendaire", "Divin"};
    private static final String[] STAT_LABELS = {"Force", "Vitalité", "Intelligence", "Endurance", "Agilité", "Chance"};
    private static final Map<String, String> FX_LABELS = Map.ofEntries(
            Map.entry("DMG", "Dégâts"), Map.entry("CRIT", "Critique"), Map.entry("DODGE", "Esquive"), Map.entry("DEF", "Défense"),
            Map.entry("LOOT", "Butin"), Map.entry("XP", "Expérience"), Map.entry("MONEY", "Or gagné"), Map.entry("SPEED", "Vitesse"),
            Map.entry("UNARMED", "Dégâts à mains nues"), Map.entry("DMG_PVP", "Dégâts contre les joueurs"),
            Map.entry("RED_PVP", "Dégâts subis des joueurs"), Map.entry("DMG_MOB", "Dégâts contre ces monstres"),
            Map.entry("RED_MOB", "Dégâts subis de ces monstres"), Map.entry("HP", "Vie"), Map.entry("MANA", "Mana"));

    /** Etat de l'onglet par joueur. */
    private static final class State { String search = ""; String selected; String msg = ""; boolean msgOk; }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();
    /** Titres des lignes affichees, par joueur (index de la ligne -> id du titre). */
    private static final Map<UUID, List<String>> SHOWN = new ConcurrentHashMap<>();

    private static State state(UUID id) { return STATES.computeIfAbsent(id, _ -> new State()); }

    private static PlayerLevelData data(Ref<EntityStore> ref, Store<EntityStore> store) {
        return store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
    }

    // ================================================================ affichage

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerLevelData data = data(ref, store);
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (data == null || pr == null) return;
        State st = state(pr.getUuid());

        List<TitleModel> owned = new ArrayList<>();
        for (TitleModel t : TitleManager.getAll()) if (data.getTitleRank(t.getId()) > 0) owned.add(t);

        populateCurrent(ui, data);

        // ---- vos titres : nombre par rarete (rarete du rang obtenu), sans total du catalogue
        int[] have = new int[6];
        for (TitleModel t : owned) have[idx(t.getRarity(data.getTitleRank(t.getId())))]++;
        for (int k = 0; k < 6; k++) ui.set("#TtR" + k + ".Text", String.valueOf(have[k]));
        ui.set("#TtTotal.Text", owned.size() + " titre" + (owned.size() > 1 ? "s" : "") + " obtenu" + (owned.size() > 1 ? "s" : ""));

        // ---- liste
        String q = st.search == null ? "" : st.search.trim().toLowerCase(Locale.ROOT);
        String currentId = data.getCurrentTitle();
        List<TitleModel> list = new ArrayList<>();
        for (TitleModel t : owned) if (q.isEmpty() || matches(t, data.getTitleRank(t.getId()), q)) list.add(t);
        list.sort(Comparator.comparing((TitleModel t) -> !t.getId().equals(currentId))
                .thenComparing(t -> -t.getRarity(data.getTitleRank(t.getId())).ordinal())
                .thenComparing(t -> t.getDisplayName(data.getTitleRank(t.getId())), String.CASE_INSENSITIVE_ORDER));
        ui.set("#TtCount.Text", q.isEmpty() ? "" : list.size() + " résultat" + (list.size() > 1 ? "s" : ""));
        ui.set("#TtEmpty.Visible", list.isEmpty());
        if (list.isEmpty()) ui.set("#TtEmpty.Text", !q.isEmpty() ? "Aucun de vos titres ne correspond à « " + st.search.trim() + " »."
                : "Vous n'avez encore aucun titre. Ils se gagnent en jouant.");

        if (st.selected != null && list.stream().noneMatch(t -> t.getId().equals(st.selected))) st.selected = null;
        if (st.selected == null && !list.isEmpty()) st.selected = list.get(0).getId();
        List<String> shown = new ArrayList<>();
        for (int i = 0; i < MAX_ROWS; i++) {
            boolean on = i < list.size();
            ui.set("#TtRow" + i + ".Visible", on);
            if (!on) continue;
            TitleModel t = list.get(i);
            shown.add(t.getId());
            populateRow(ui, i, t, data, t.getId().equals(currentId), t.getId().equals(st.selected));
        }
        SHOWN.put(pr.getUuid(), shown);

        populateDetail(ui, st.selected != null ? TitleManager.get(st.selected) : null, data, st);
    }

    private static void populateCurrent(UICommandBuilder ui, PlayerLevelData data) {
        TitleModel cur = TitleBonuses.equipped(data);
        if (cur != null) {
            int r = data.getTitleRank(cur.getId());
            ui.set("#TitreActuelName.Text", cur.getDisplayName(r));
            ui.set("#TitreActuelName.Style.TextColor", color(cur.getRarity(r)));
            ui.set("#TtCurBar.Background", color(cur.getRarity(r)));
            ui.set("#TtCurMeta.Text", label(cur.getRarity(r)) + (r > 1 ? "  ·  Rang " + r : ""));
            List<String> fx = effects(TitleBonuses.preview(cur, r, data.getPlayerClassId()));
            ui.set("#TitreActuelBonus.Text", fx.isEmpty() ? "Titre honorifique : aucun effet." : String.join("  ·  ", fx));
        } else {
            ui.set("#TitreActuelName.Text", "Aucun titre équipé");
            ui.set("#TitreActuelName.Style.TextColor", "#9aa4b8");
            ui.set("#TtCurBar.Background", "#3a4250");
            ui.set("#TtCurMeta.Text", "Aucun effet de titre");
            ui.set("#TitreActuelBonus.Text", "Choisissez un titre dans la liste, puis « Équiper ce titre ».");
        }
        long left = data.getTitleChangedAt() + TitleManager.CHANGE_COOLDOWN_MS - System.currentTimeMillis();
        ui.set("#TtCurState.Text", left > 0 ? "Prochain changement dans " + fmtDelay(left) : "Un seul titre actif à la fois");
        ui.set("#TtCurState.Style.TextColor", left > 0 ? "#ff8a65" : "#9aa4b8");
        ui.set("#TtClear.Visible", cur != null);
    }

    private static void populateRow(UICommandBuilder ui, int i, TitleModel t, PlayerLevelData data, boolean equipped, boolean selected) {
        int r = data.getTitleRank(t.getId());
        Rarity rar = t.getRarity(r);
        ui.set("#TtSel" + i + ".Visible", selected);
        ui.set("#TtBar" + i + ".Background", color(rar));
        ui.set("#TtName" + i + ".Text", t.getDisplayName(r));
        ui.set("#TtName" + i + ".Style.TextColor", equipped ? "#f2c45e" : "#eef2f8");
        ui.set("#TtSub" + i + ".Text", (r > 1 ? "Rang " + r + "  ·  " : "") + t.rank(r).desc());
        ui.set("#TtRar" + i + ".Text", label(rar));
        ui.set("#TtRar" + i + ".Style.TextColor", color(rar));
        ui.set("#TtState" + i + ".Text", equipped ? "Équipé" : "");
    }

    private static void populateDetail(UICommandBuilder ui, TitleModel t, PlayerLevelData data, State st) {
        int r = t != null ? data.getTitleRank(t.getId()) : 0;
        boolean on = t != null && r > 0;
        ui.set("#TtDBody.Visible", on);
        ui.set("#TtDNone.Visible", !on);
        ui.set("#TtMsg.Text", st.msg == null ? "" : st.msg);
        ui.set("#TtMsg.Style.TextColor", st.msgOk ? "#8fe0a0" : "#ff8a65");
        if (!on) return;
        Rarity rar = t.getRarity(r);
        TitleModel.Rank rank = t.rank(r);

        ui.set("#TtDName.Text", rank.name());
        ui.set("#TtDName.Style.TextColor", color(rar));
        ui.set("#TtDGem.Background", color(rar));
        ui.set("#TtDMeta.Text", label(rar) + (r > 1 ? "  ·  Rang " + r : ""));
        ui.set("#TtDMeta.Style.TextColor", color(rar));
        ui.set("#TtDLore.Text", rank.lore() != null ? rank.lore() : "");
        ui.set("#TtDCond.Text", rank.desc());

        // effets du rang obtenu (affinite comprise), en pastilles
        List<String> fx = effects(TitleBonuses.preview(t, r, data.getPlayerClassId()));
        for (int k = 0; k < MAX_FX; k++) {
            boolean v = k < fx.size();
            ui.set("#TtFx" + k + ".Visible", v);
            if (v) ui.set("#TtFxT" + k + ".Text", fx.get(k));
        }
        for (int l = 0; l < (MAX_FX + 1) / 2; l++) ui.set("#TtFxL" + l + ".Visible", l * 2 < fx.size());
        ui.set("#TtDNoFx.Visible", fx.isEmpty());
        ui.set("#TtDNoFx.Text", "Titre honorifique : aucun effet.");

        String flags = flags(t, data);
        ui.set("#TtDFlagsSec.Visible", !flags.isEmpty());
        ui.set("#TtDFlags.Visible", !flags.isEmpty());
        ui.set("#TtDFlags.Text", flags);

        // rangs obtenus seulement (rien sur les suivants)
        ui.set("#TtDRanksSec.Visible", r > 1);
        for (int j = 0; j < MAX_RANKS; j++) {
            boolean v = r > 1 && j < r;
            ui.set("#TtRk" + j + ".Visible", v);
            if (!v) continue;
            Rarity rr = t.getRarity(j + 1);
            ui.set("#TtRkBar" + j + ".Background", color(rr));
            ui.set("#TtRkN" + j + ".Text", "Rang " + (j + 1) + "  ·  " + t.getDisplayName(j + 1));
            ui.set("#TtRkN" + j + ".Style.TextColor", j + 1 == r ? "#eef2f8" : "#9aa4b8");
            ui.set("#TtRkR" + j + ".Text", label(rr));
            ui.set("#TtRkR" + j + ".Style.TextColor", color(rr));
        }

        boolean equipped = t.getId().equals(data.getCurrentTitle());
        ui.set("#TtEquip.Visible", !equipped);
        ui.set("#TtEquipped.Visible", equipped);
    }

    /** Particularites d'un titre obtenu. */
    private static String flags(TitleModel t, PlayerLevelData data) {
        List<String> f = new ArrayList<>();
        if (t.getAffinity() != null) {
            boolean active = TitleBonuses.affinity(TitleBonuses.preview(t, 1, data.getPlayerClassId()));
            f.add(active ? "Affinité avec votre classe : effets ×1,25." : "Effets ×1,25 pour la voie " + affinityLabel(t.getAffinity()) + ".");
        }
        if (t.isRevocable()) f.add("Se perd si vous ne remplissez plus la condition.");
        if (t.getHeld() != null) f.add("Vous le gardez tant que vous restez premier du classement.");
        if (t.getFirst() != null) f.add("Unique : vous êtes le seul joueur du serveur à le porter.");
        if (t.getTrial() != null) f.add("Gagné en relevant une épreuve.");
        return String.join("\n", f);
    }

    private static String affinityLabel(String a) {
        return switch (a.toLowerCase(Locale.ROOT)) {
            case "warrior" -> "du Guerrier";
            case "mage" -> "du Mage";
            case "archer" -> "de l'Archer";
            case "assassin" -> "de l'Assassin";
            case "merchant" -> "du Marchand";
            case "martial" -> "martiale";
            default -> a;
        };
    }

    /** Effets, un par pastille : stats, pourcentages, effets contre une famille de monstres, passif. */
    private static List<String> effects(TitleBonuses.Effects e) {
        List<String> parts = new ArrayList<>();
        if (e == null) return parts;
        int[] s = TitleBonuses.stats(e);
        for (int k = 0; k < s.length; k++) if (s[k] != 0) parts.add("+" + s[k] + " " + STAT_LABELS[k]);
        for (Map.Entry<String, Double> en : TitleBonuses.all(e).entrySet()) parts.add(fx(en.getKey(), en.getValue()));
        for (TitleModel.Fx f : TitleBonuses.targeted(e)) parts.add(fx(f.type(), f.value()));
        PassiveSkill p = TitleBonuses.passive(e);
        if (p != null) parts.add("Passif " + p.getDisplayName() + " " + TitleBonuses.passiveRank(e));
        return parts;
    }

    private static String fx(String type, double v) {
        boolean flat = "HP".equals(type) || "MANA".equals(type);
        String sign = type.startsWith("RED_") ? "-" : "+";
        return sign + num(v) + (flat ? " " : " % ") + FX_LABELS.getOrDefault(type, type);
    }

    /** Recherche dans les noms des rangs OBTENUS seulement. */
    private static boolean matches(TitleModel t, int r, String q) {
        for (int k = 1; k <= r; k++) if (t.getDisplayName(k).toLowerCase(Locale.ROOT).contains(q)) return true;
        return false;
    }

    // ================================================================ actions

    /** Clic sur la ligne i : la fiche montre ce titre. */
    public static boolean handleSelect(String index, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr == null) return false;
        List<String> shown = SHOWN.get(pr.getUuid());
        int i;
        try { i = Integer.parseInt(index); } catch (NumberFormatException e) { return false; }
        if (shown == null || i < 0 || i >= shown.size()) return false;
        State st = state(pr.getUuid());
        st.selected = shown.get(i);
        st.msg = "";
        return true;
    }

    /** Bouton « Équiper ce titre » : delai de 5 min, pas en combat, en duel ni en faille. */
    public static boolean handleEquip(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerLevelData data = data(ref, store);
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (data == null || pr == null) return false;
        State st = state(pr.getUuid());
        TitleModel t = st.selected != null ? TitleManager.get(st.selected) : null;
        if (t == null || data.getTitleRank(t.getId()) <= 0) return false;
        String blocked = TitleManager.changeBlocked(data, pr.getUuid(), worldName(store));
        if (blocked != null) { st.msg = blocked; st.msgOk = false; return true; }
        TitleManager.equip(data, t.getId());
        store.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), data);
        com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(ref, store, data);
        st.msg = "Titre équipé : " + t.getDisplayName(data.getTitleRank(t.getId())) + ".";
        st.msgOk = true;
        return true;
    }

    /** « Retirer le titre » : plus aucun effet de titre (le retrait ne relance pas le delai). */
    public static boolean handleClear(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerLevelData data = data(ref, store);
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (data == null || pr == null) return false;
        State st = state(pr.getUuid());
        if (com.eldanior.system.hud.CombatState.inCombat(pr.getUuid())) {
            st.msg = "Impossible de retirer son titre en combat.";
            st.msgOk = false;
            return true;
        }
        data.setCurrentTitle("");
        store.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), data);
        com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(ref, store, data);
        st.msg = "Titre retiré : vous n'avez plus d'effet de titre.";
        st.msgOk = true;
        return true;
    }

    /** Recherche (noms des rangs obtenus). */
    public static boolean handleSearch(String text, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr == null) return false;
        State st = state(pr.getUuid());
        String s = text == null ? "" : text;
        if (s.length() > 40) s = s.substring(0, 40);
        if (s.equals(st.search)) return false;
        st.search = s;
        return true;
    }

    // ================================================================ outils

    private static String worldName(Store<EntityStore> store) {
        var w = store.getExternalData().getWorld();
        return w != null ? w.getName() : null;
    }

    private static String num(double v) {
        long n = Math.round(v);
        if (Math.abs(v - n) > 0.01) return String.format(Locale.FRANCE, "%.1f", v);
        return Long.toString(n);
    }

    private static String fmtDelay(long ms) {
        long s = (ms + 999) / 1000;
        return (s >= 60 ? (s / 60) + " min " : "") + (s % 60) + " s";
    }

    private static int idx(Rarity r) { return Math.min(r.ordinal(), RARITY_COLORS.length - 1); }

    private static String color(Rarity r) { return RARITY_COLORS[idx(r)]; }

    private static String label(Rarity r) { return RARITY_LABELS[idx(r)]; }
}
