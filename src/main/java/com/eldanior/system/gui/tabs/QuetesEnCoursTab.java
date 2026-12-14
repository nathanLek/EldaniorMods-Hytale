package com.eldanior.system.gui.tabs;

import com.eldanior.system.quest.PlayerQuest;
import com.eldanior.system.quest.QuestManager;
import com.eldanior.system.quest.QuestModel;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Onglet « Quetes » du menu systeme (2026-11-12) : simple liste des quetes en cours et a rendre du joueur, en lecture seule
 * (on les prend et on les rend aux tableaux et aux panneaux). Elements #TabQuetes de System/SystemPage.ui.
 *
 * v4 (2026-12-01, facon « Quest log / Quest details » de la reference) : les lignes du journal sont cliquables
 * (qe_sel_n) ; la fiche de droite (#Qd*) montre la quete choisie (sinon la suivie, sinon la premiere) : description,
 * objectif et progression, recompenses, categorie et difficulte, donneur, suite ; « Suivre cette quete » (qe_track)
 * en fait la quete suivie (QuestManager.activateQuest). Markup : scripts/system/gen_pages_ui.py.
 */
public final class QuetesEnCoursTab {

    private QuetesEnCoursTab() {}

    /** Lignes du journal (= QROWS de gen_pages_ui.py) ; le journal defile et se range par categorie (2026-12-03). */
    public static final int ROWS = 30;

    /** Quete choisie dans le journal, par joueur. */
    private static final java.util.Map<UUID, String> SELECTED = new java.util.concurrent.ConcurrentHashMap<>();
    /** Dernier journal affiche, par joueur (ligne -> quete), pour traduire qe_sel_n. */
    private static final java.util.Map<UUID, List<String>> SHOWN = new java.util.concurrent.ConcurrentHashMap<>();

    /** qe_sel_n (ligne du journal) ou qe_track (suivre la quete choisie). */
    public static void handle(String action, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        UUID u;
        try { u = pr != null ? pr.getUuid() : null; } catch (Exception e) { u = null; }
        if (u == null) return;
        if (action.startsWith("qe_sel_")) {
            List<String> shown = SHOWN.get(u);
            int n;
            try { n = Integer.parseInt(action.substring("qe_sel_".length())); } catch (NumberFormatException e) { return; }
            if (shown != null && n >= 0 && n < shown.size()) SELECTED.put(u, shown.get(n));
        } else if (action.equals("qe_track")) {
            String id = SELECTED.get(u);
            if (id != null) QuestManager.activateQuest(u, id);
        }
    }

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        UUID u;
        try { u = pr != null ? pr.getUuid() : null; } catch (Exception e) { u = null; }
        List<PlayerQuest> list = new ArrayList<>();
        if (u != null) {
            PlayerQuest active = QuestManager.getActiveQuest(u);
            if (active != null && !active.isCompleted()) list.add(active);                 // la quete suivie d'abord
            for (PlayerQuest q : QuestManager.getInProgressQuests(u)) if (!list.contains(q)) list.add(q);
            list.addAll(QuestManager.getClaimableQuests(u));
            // 2026-12-03 : rangees par categorie (Principale, Secondaire, Journaliere, Prime, puis sans categorie) ; dans une
            // categorie l'ordre reste : suivie, en cours, a rendre (tri stable)
            list.sort(java.util.Comparator.comparingInt(QuetesEnCoursTab::catOrder));
        }
        List<String> ids = new ArrayList<>();
        for (int n = 0; n < Math.min(ROWS, list.size()); n++) ids.add(list.get(n).getQuestId());
        if (u != null) SHOWN.put(u, ids);
        String sel = u != null ? SELECTED.get(u) : null;
        if (sel == null || !ids.contains(sel)) {                           // par defaut : la quete suivie, sinon la premiere
            sel = null;
            for (PlayerQuest q : list) if (q.isActive() && ids.contains(q.getQuestId())) { sel = q.getQuestId(); break; }
            if (sel == null && !ids.isEmpty()) sel = ids.get(0);
        }
        int done = 0;
        for (PlayerQuest q : list) if (q.isCompleted()) done++;
        ui.set("#QuestHeader.Text", list.isEmpty() ? "" : (list.size() - done) + " en cours" + (done > 0 ? "  ·  " + done + " à rendre" : "")
                + (list.size() > ROWS ? "  ·  " + ROWS + " affichées" : ""));
        ui.set("#QuestEmpty.Visible", list.isEmpty());
        int prevCat = -2;
        for (int n = 0; n < ROWS; n++) {
            PlayerQuest q = n < list.size() ? list.get(n) : null;
            QuestModel m = q != null ? QuestManager.getQuest(q.getQuestId()) : null;
            ui.set("#QuestRow" + n + ".Visible", m != null);
            int cat = q != null ? catOrder(q) : -2;
            boolean head = m != null && cat != prevCat;                        // en-tete devant la 1re quete de la categorie
            ui.set("#QuestCat" + n + ".Visible", head);
            ui.set("#QuestCatLine" + n + ".Visible", head);
            if (head) {
                int count = 0;
                for (PlayerQuest o : list) if (catOrder(o) == cat) count++;
                QuestModel cm = m;
                ui.set("#QuestCatName" + n + ".Text", cm.getCategory() != null ? accent(cm.getCategory().getDisplayName()) : "Autres quêtes");
                ui.set("#QuestCatName" + n + ".Style.TextColor", cm.getCategory() != null ? cm.getCategory().getColor() : "#c4ccd8");
                ui.set("#QuestCatCount" + n + ".Text", count + (count > 1 ? " quêtes" : " quête"));
            }
            prevCat = cat;
            if (m == null) continue;
            ui.set("#QuestName" + n + ".Text", m.getName() != null ? m.getName() : q.getQuestId());
            String obj = m.getObjectiveText();
            ui.set("#QuestObj" + n + ".Text", obj != null ? obj : "");
            int target = Math.max(1, m.getTargetAmount());
            ui.set("#QuestProg" + n + ".Text", q.isCompleted() ? "Terminée" : Math.min(q.getProgress(), target) + " / " + target);
            String state, color;
            if (q.isCompleted()) { state = "À rendre"; color = "#f0c868"; }
            else if (q.isActive()) { state = "Suivie"; color = "#7ed47e"; }
            else { state = "En cours"; color = "#96a9be"; }
            ui.set("#QuestState" + n + ".Text", state);
            ui.set("#QuestState" + n + ".Style.TextColor", color);
            ui.set("#QuestBar" + n + ".Background", color);
            ui.set("#QuestSel" + n + ".Visible", q.getQuestId().equals(sel));
        }
        details(ui, list, sel);
    }

    /** Fiche de droite : la quete choisie. */
    private static void details(UICommandBuilder ui, List<PlayerQuest> list, String sel) {
        PlayerQuest q = null;
        for (PlayerQuest p : list) if (p.getQuestId().equals(sel)) { q = p; break; }
        QuestModel m = q != null ? QuestManager.getQuest(q.getQuestId()) : null;
        ui.set("#QdEmpty.Visible", m == null);
        ui.set("#QdBody.Visible", m != null);
        if (m == null) return;
        int target = Math.max(1, m.getTargetAmount());
        int prog = Math.min(q.getProgress(), target);
        ui.set("#QdName.Text", m.getName() != null ? m.getName() : q.getQuestId());
        String cat = m.getCategory() != null ? accent(m.getCategory().getDisplayName()) : "Quête";
        String diff = m.getDifficulty() != null ? "Rang " + m.getDifficulty().getDisplayName() : "";
        ui.set("#QdMeta.Text", cat + (diff.isEmpty() ? "" : "  ·  " + diff) + "  ·  " + prog + " / " + target);
        if (m.getCategory() != null) ui.set("#QdMeta.Style.TextColor", m.getCategory().getColor());
        ui.set("#QdDesc.Text", m.getDescription() != null ? m.getDescription() : "");
        String obj = m.getObjectiveText();
        ui.set("#QdObj.Text", obj != null ? obj : "");
        ui.set("#QdBar.Value", q.isCompleted() ? 1f : (float) prog / target);
        ui.set("#QdProg.Text", q.isCompleted() ? "Terminée" : prog + " / " + target);
        ui.set("#QdState.Text", q.isCompleted() ? "À rendre" : q.isActive() ? "Suivie" : "En cours");
        ui.set("#QdState.Style.TextColor", q.isCompleted() ? "#f0c868" : q.isActive() ? "#7ed47e" : "#96a9be");
        String rew = m.getRewardText();
        ui.set("#QdReward.Text", rew != null && !rew.isEmpty() ? rew : "—");
        ui.set("#QdCat.Text", cat + (diff.isEmpty() ? "" : " · " + diff));
        String giver = m.getNpcGiverId();
        ui.set("#QdGiver.Text", giver != null && !giver.isEmpty() ? pretty(giver) : "Tableau des quêtes");
        QuestModel next = m.getNextQuestId() != null ? QuestManager.getQuest(m.getNextQuestId()) : null;
        ui.set("#QdNext.Text", next != null && next.getName() != null ? next.getName() : "—");
        boolean tracked = q.isActive();
        ui.set("#QdTrackOn.Visible", tracked);
        ui.set("#QdTrackLbl.Text", q.isCompleted() ? "À rendre au donneur" : tracked ? "Quête suivie" : "Suivre cette quête");
        ui.set("#QdTrackLbl.Style.TextColor", tracked ? "#1a1206" : "#e9eef7");
    }

    /** Rang de la categorie dans le journal (ordre de l'enum), les quetes sans categorie a la fin. */
    private static int catOrder(PlayerQuest q) {
        QuestModel m = q != null ? QuestManager.getQuest(q.getQuestId()) : null;
        return m != null && m.getCategory() != null ? m.getCategory().ordinal() : 99;
    }

    /** Libelles de categorie sans accents dans l'enum (Quete, Journaliere). */
    private static String accent(String s) {
        return s.replace("Quete", "Quête").replace("Journaliere", "Journalière");
    }

    /** Identifiant de PNJ -> nom lisible (Eldanior_Maitre_Guilde -> Maitre Guilde). */
    private static String pretty(String id) {
        String t = id.replace("Eldanior_", "").replace('_', ' ').trim();
        return t.isEmpty() ? id : Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }
}
