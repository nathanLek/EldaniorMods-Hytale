package com.eldanior.system.gui.tabs;

import com.eldanior.system.classes.ClassManager;
import com.eldanior.system.classes.gui.ClassInfo;
import com.eldanior.system.classes.models.ClassModel;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.runes.Competences;
import com.eldanior.system.skills.runes.RuneManager;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.asset.type.item.config.CoreItemAbility;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.asset.type.item.config.ItemQuality;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.ui.Anchor;
import com.hypixel.hytale.server.core.ui.Value;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Onglet « Classes » du menu systeme (2026-12-01, ex-Competences, d'apres l'ecran « Classes » de la reference) : carte
 * « Votre build » (classe, niveau, progression, description, armes et caracteristiques conseillees, evolutions), emplacements
 * A / E / R / P a gauche avec « Recommande » dessous, fiche de la capacite choisie dans la carte « Talents ».
 *
 * Identifiants : System/SystemPage.ui, bloc genere par scripts/system/gen_pages_ui.py (>>> Competences). Les grilles de runes
 * ont ete remplacees le 2026-12-01 par la liste des competences (Associer / Retirer, skills/runes/Competences) ; les fiches
 * de passifs (P) restent a CompetencesTab. Touches : A = capacite de l'arme tenue (Ability1),
 * E = AbilitySlots case 0 (soutiens 1-2), R = case 3 (soutiens 4-5), comme la barre du HUD (hud/SkillBarHud).
 */
public final class ClassesView {

    private ClassesView() {}

    public static final String[] KEYS = {"A", "E", "R", "T", "P"};
    /**
     * Lignes de la liste des competences (= LIST_ROWS de gen_pages_ui.py). Depuis le 2026-12-03 la liste DEFILE (plus de
     * pages) : une ligne par competence possible = 50 places du sac de runes + les 2 touches E et R.
     */
    public static final int ROWS = 52;

    /**
     * @param selected competence choisie dans la liste (null = celle de la touche) ; @param page page de la liste.
     * Renvoie la page reellement affichee (bornee).
     */
    public static int populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data,
                               String key, int activePassives, String selected, int page) {
        ClassModel model = ClassManager.get(data.getPlayerClassId());
        build(ui, data, model);
        recommended(ui, model);

        InventoryComponent.AbilitySlots slots = store.getComponent(ref, InventoryComponent.AbilitySlots.getComponentType());
        ItemContainer sc = slots != null ? slots.getInventory() : null;
        String weapon = heldWeapon(ref, store);
        String coreE = at(sc, 0), coreR = at(sc, 3), coreT = Competences.skillT(ref, store, data);
        int assignedCount = (coreE != null ? 1 : 0) + (coreR != null ? 1 : 0) + (coreT != null ? 1 : 0);
        ui.set("#RuneEquippedCount.Text", assignedCount + " / 3");

        for (String k : KEYS) ui.set("#SkLoad" + k + "On.Visible", k.equals(key));
        loadRow(ui, "A", weapon, weapon != null ? name(weapon) : "Aucune arme à capacité en main");
        loadRow(ui, "E", Competences.icon(coreE), coreE != null ? name(coreE) : "Vide : choisissez une compétence");
        loadRow(ui, "R", Competences.icon(coreR), coreR != null ? name(coreR) : "Vide : choisissez une compétence");
        loadRow(ui, "T", Competences.icon(coreT), coreT != null ? name(coreT) : "Vide : choisissez une compétence");
        loadRow(ui, "P", null, activePassives + " passif" + (activePassives > 1 ? "s" : "") + " actif" + (activePassives > 1 ? "s" : "")
                + "  ·  " + data.countLearnedPassives() + " / " + PlayerLevelData.MAX_LEARNED_PASSIVES + " appris");
        if ("P".equals(key)) {                                         // passifs au milieu ; la carte de l'arbre reste a droite
            TalentsView.fill(ui, data, model);
            hint(ui, key);
            return page;
        }

        String assigned = "A".equals(key) ? null : Competences.assigned(ref, store, data, key);
        String shown = selected != null ? selected : assigned;
        page = list(ui, ref, store, data, key, shown, page);

        boolean slotKey = !"A".equals(key);
        if ("A".equals(key) && selected == null) {
            detail(ui, "A", weapon, null, null, data,
                    "Aucune arme en main", "Prenez en main une arme qui a une capacité : elle se lance avec A quand son énergie est pleine.");
        } else {
            String k = Competences.keyOf(ref, store, data, shown != null ? shown : "");
            String sup0 = "E".equals(k) ? at(sc, 1) : "R".equals(k) ? at(sc, 4) : null;
            String sup1 = "E".equals(k) ? at(sc, 2) : "R".equals(k) ? at(sc, 5) : null;
            detail(ui, k != null ? k : "—", shown, sup0, sup1, data, "Touche " + key + " libre",
                    "Choisissez une compétence dans la liste, puis « Associer à " + key + " ».");
        }
        boolean canAssign = slotKey && shown != null && !shown.equals(assigned) && RuneManager.canUseRune(shown, data);
        ui.set("#SkAssign.Visible", canAssign);
        if (canAssign) ui.set("#SkAssign.Text", "Associer à " + key);
        ui.set("#SkUnassign.Visible", slotKey && assigned != null && assigned.equals(shown));
        hint(ui, key);
        // carte de droite : icone de l'arbre et resume (v4, 2026-12-07) ; la fiche d'une competence n'y apparait qu'au survol
        TalentsView.fill(ui, data, model);
        showTree(ui);
        return page;
    }

    /**
     * Au repos : fenetres de survol fermees (#SkHover, fiche d'une competence sur la carte Talents ; #TlHover, fiche d'un
     * talent dans l'arbre plein ecran). Depuis la v4 (2026-12-07) l'arbre n'est plus dans l'onglet : la carte de droite montre
     * l'icone d'arbre #TlOpen qui ouvre la fenetre #TlModal (TalentsView.show).
     */
    public static void showTree(UICommandBuilder ui) {
        ui.set("#SkHover.Visible", false);
        ui.set("#TlHover.Visible", false);
    }

    // --- fenetres flottantes de survol (scripts/system/gen_pages_ui.py talents_card / tree_modal) ---
    // Geometrie : TalentLayout, ecrit par scripts/system/gen_pages_ui.py (toujours egal au .ui)
    public static final int HOVER_SKILL_W = TalentLayout.HOVER_SKILL_W, HOVER_TALENT_W = TalentLayout.HOVER_TALENT_W;
    // label de 12 (14 apres ui_textes.py), gras. Estimation volontairement large (vu en jeu le 2026-12-03 : avec 7,6 px par
    // caractere et 19 px par ligne, la fin des longues descriptions sortait de la fenetre) : mieux vaut un peu de vide en bas
    static final int LINE_H = 20;
    private static final double CHAR_W = 8.6;

    /** Secours : eldanior/classes_survol_fixe.txt = la fenetre garde sa place et sa taille du .ui (pas d'Anchor envoye). */
    private static boolean fixedHover() {
        return java.nio.file.Files.exists(com.eldanior.system.EldaniorSystem.get().getDataDirectory().resolve("classes_survol_fixe.txt"));
    }

    /** Nombre de lignes d'un texte coupe aux mots dans une largeur donnee (en pixels). */
    public static int lines(String text, int widthPx) {
        if (text == null || text.isBlank()) return 0;
        int per = Math.max(10, (int) (widthPx / CHAR_W));
        int n = 0;
        for (String para : text.split("\n")) {
            int len = 0;
            n++;
            for (String w : para.trim().split("\\s+")) {
                int l = w.length();
                if (len == 0) len = l;
                else if (len + 1 + l <= per) len += 1 + l;
                else { n++; len = l; }
                while (len > per) { n++; len -= per; }
            }
        }
        return n;
    }

    /** Ouvre la fiche d'une competence (#SkHover) a (left, top), largeur w, hauteur h ; bornee a la carte Talents (#SkStage). */
    public static void placeHover(UICommandBuilder ui, int left, int top, int w, int h) {
        place(ui, "#SkHover", left, top, w, h, TalentLayout.SK_STAGE_W, TalentLayout.SK_STAGE_H);
    }

    private static void place(UICommandBuilder ui, String id, int left, int top, int w, int h, int stageW, int stageH) {
        ui.set(id + ".Visible", true);
        if (fixedHover()) return;
        h = Math.max(120, Math.min(stageH, h));
        Anchor a = new Anchor();
        a.setLeft(Value.of(Math.max(0, Math.min(stageW - w, left))));
        a.setTop(Value.of(Math.max(0, Math.min(stageH - h, top))));
        a.setWidth(Value.of(w));
        a.setHeight(Value.of(h));
        ui.setObject(id + ".Anchor", a);
    }

    private static void hint(UICommandBuilder ui, String key) {
        boolean slot = "E".equals(key) || "R".equals(key) || "T".equals(key);
        ui.set("#SkDetHint.Text", slot ? "Clic : associer à " + key + "   ·   Clic droit : retirer de sa touche"
                : "Choisissez E, R ou T à gauche pour associer une compétence d'un clic.");
    }

    /**
     * Survol d'une competence (ligne de la liste, ou emplacement A / E / R / T) : sa fiche remplace l'arbre dans la carte
     * de droite (demande du 2026-12-02 : « la zone Talents doit etre la zone au hover »).
     */
    public static void hoverSkill(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data,
                                  String key, String runeId, boolean weapon, boolean slot) {
        if (runeId == null) return;                                   // emplacement vide : la case garde ce qu'elle montre
        InventoryComponent.AbilitySlots slots = store.getComponent(ref, InventoryComponent.AbilitySlots.getComponentType());
        ItemContainer sc = slots != null ? slots.getInventory() : null;
        String k = weapon ? "A" : Competences.keyOf(ref, store, data, runeId);
        String sup0 = "E".equals(k) ? at(sc, 1) : "R".equals(k) ? at(sc, 4) : null;
        String sup1 = "E".equals(k) ? at(sc, 2) : "R".equals(k) ? at(sc, 5) : null;
        String text = detail(ui, k != null ? k : "—", runeId, sup0, sup1, data, "", "");
        hint(ui, key);
        // fenetre flottante sur la colonne opposee a la souris (2026-12-07) : survol d'une ligne de la liste -> sur les
        // emplacements a gauche ; survol d'un emplacement -> sur le debut de la liste ; hauteur selon la description (v3)
        ui.set("#SkSheetView.Visible", true);
        // cadre 2 + marges 18, en-tete 42, statistiques 45, filet 7, marges du texte 6 + 4 + 4 + 2, « Soutiens » 14, puis les
        // lignes de la description, des soutiens et de la condition (paragraphes de text), et 12 de marge
        int textW = HOVER_SKILL_W - 2 - 24 - 6 - 12;               // cadre, marges, place de la barre de defilement
        int left = slot ? TalentLayout.SK_LEFT_W + TalentLayout.SK_GAP + 12 : 10;
        placeHover(ui, left, 40, HOVER_SKILL_W, 144 + 12 + lines(text, textW) * LINE_H);
    }

    /** Competence d'un emplacement (A = arme tenue), pour le survol. */
    public static String slotSkill(Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data, String k) {
        return "A".equals(k) ? heldWeapon(ref, store) : Competences.assigned(ref, store, data, k);
    }

    /** Liste des competences du joueur (associees d'abord, puis utilisables, puis les autres) ; renvoie la page affichee. */
    private static int list(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data,
                            String key, String shown, int page) {
        List<String> all = Competences.owned(ref, store);
        java.util.Map<String, String> keys = new java.util.HashMap<>();
        for (String r : all) { String k = Competences.keyOf(ref, store, data, r); if (k != null) keys.put(r, k); }
        all.sort(java.util.Comparator.comparingInt((String r) -> keys.containsKey(r) ? "ERT".indexOf(keys.get(r)) : 3)
                .thenComparing(r -> RuneManager.canUseRune(r, data) ? 0 : 1)
                .thenComparing(ClassesView::name));
        page = 0;                                                       // liste a defilement (2026-12-03)
        ui.set("#SkListFor.Text", "A".equals(key) ? "aucune" : key);
        ui.set("#SkListEmpty.Visible", all.isEmpty());
        if (all.isEmpty()) ui.set("#SkListEmpty.Text", "Aucune compétence : lisez un manuel de magie pour en apprendre une.");
        ui.set("#SkListPage.Text", all.size() + " compétence" + (all.size() > 1 ? "s" : "") + "  ·  " + keys.size() + " associée" + (keys.size() > 1 ? "s" : ""));
        for (int j = 0; j < ROWS / 2; j++) ui.set("#SkPair" + j + ".Visible", 2 * j < all.size());   // 2 lignes par rangee
        for (int i = 0; i < ROWS; i++) {
            int idx = i;
            boolean on = idx < all.size();
            ui.set("#SkRow" + i + ".Visible", on);
            if (!on) continue;
            String r = all.get(idx);
            ui.set("#SkRowIcon" + i + ".ItemId", Competences.icon(r));
            ui.set("#SkRowName" + i + ".Text", name(r));
            boolean usable = RuneManager.canUseRune(r, data);
            ui.set("#SkRowName" + i + ".Style.TextColor", usable ? "#eef2f8" : "#8a94a8");
            ui.set("#SkRowSub" + i + ".Text", usable ? summary(r) : "Réservée à une autre classe");
            ui.set("#SkRowSub" + i + ".Style.TextColor", usable ? "#8a94a8" : "#ff8f84");
            String k = keys.get(r);
            ui.set("#SkRowKeyBox" + i + ".Visible", k != null);
            if (k != null) ui.set("#SkRowKey" + i + ".Text", k);
            ui.set("#SkRow" + i + "On.Visible", r.equals(shown));
        }
        return page;
    }

    /** Competence de la ligne i de la page (meme tri que l'affichage), null si vide. */
    public static String rowAt(Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data, int page, int i) {
        List<String> all = Competences.owned(ref, store);
        java.util.Map<String, String> keys = new java.util.HashMap<>();
        for (String r : all) { String k = Competences.keyOf(ref, store, data, r); if (k != null) keys.put(r, k); }
        all.sort(java.util.Comparator.comparingInt((String r) -> keys.containsKey(r) ? "ERT".indexOf(keys.get(r)) : 3)
                .thenComparing(r -> RuneManager.canUseRune(r, data) ? 0 : 1)
                .thenComparing(ClassesView::name));
        int idx = i;                                                    // plus de pages (2026-12-03)
        return idx >= 0 && idx < all.size() ? all.get(idx) : null;
    }

    /** « Rune rare · 8 s · 20 Mana ». */
    private static String summary(String runeId) {
        Item item = Item.getAssetMap().getAsset(runeId);
        if (item == null) return "";
        String quality = "Common";
        var q = ItemQuality.getAssetMap().getAsset(item.getQualityIndex());
        if (q != null) quality = q.getId();
        String out = ClassInfo.qualityLabel(quality);
        if (item.getAbility() instanceof CoreItemAbility a) {
            if (a.getCooldownS() > 0) out += "  ·  " + seconds(a.getCooldownS());
            if (a.getCost() > 0 && a.getCostType() != null && !"None".equals(a.getCostType().name()))
                out += "  ·  " + Math.round(a.getCost()) + ("Mana".equals(a.getCostType().name()) ? " mana" : " " + a.getCostType().name().toLowerCase(Locale.ROOT));
        }
        return out;
    }

    // ------------------------------------------------------------------ « Votre build »
    private static void build(UICommandBuilder ui, PlayerLevelData data, ClassModel model) {
        String icon = com.eldanior.system.hud.ProfileHud.classIcon(model);
        ui.set("#SkClassIcon.Visible", icon != null);
        if (icon != null) ui.set("#SkClassIcon.ItemId", icon);
        ui.set("#SkClassName.Text", model != null ? model.getDisplayName() : "Sans classe");
        if (model != null) ui.set("#SkClassName.Style.TextColor", ClassInfo.getRarityHexColor(model.getRarity()));
        ui.set("#SkClassLvl.Text", "Niv. " + data.getLevel());
        boolean max = data.getLevel() >= PlayerLevelData.MAX_LEVEL;
        float p = Math.max(0f, Math.min(1f, data.getExperienceProgress()));
        ui.set("#SkClassXp.Value", max ? 1f : p);
        ui.set("#SkClassXpText.Text", max ? "Niveau maximal" : Math.round(p * 100) + " % vers le niv. " + (data.getLevel() + 1));
        ui.set("#SkClassDesc.Text", model != null ? model.getDescription() : "Choisissez une classe à la Statue des Classes.");

        // 2026-12-03 (« les evolutions : afficher seulement le prochain palier ») : seules les classes du palier suivant ;
        // une classe de base en a jusqu'a 30 (3 tirees au sort a l'evolution) : resume au lieu de 3 classes prises au hasard
        List<ClassModel> next = new ArrayList<>();
        if (model != null && model.getNextClassId() != null)
            for (String id : model.getNextClassId()) { ClassModel m = ClassManager.get(id); if (m != null) next.add(m); }
        int tier = next.stream().mapToInt(ClassModel::getTier).filter(t -> t > 0).min().orElse(0);
        if (tier > 0) next.removeIf(m -> m.getTier() != tier);
        int promo = model != null ? model.getPromotionLevel() : 0;
        String step = tier == 4 ? "Éveil" : tier == 5 ? "Transcendance" : tier > 0 ? "Palier " + tier : "Évolution";
        ui.set("#SkEvoTitle.Text", next.isEmpty() ? "Aucune évolution" : step + (promo > 0
                ? (data.getLevel() >= promo ? "  ·  prêt" : "  ·  niv. " + promo) : ""));
        boolean many = next.size() > 3;
        ui.set("#SkEvoMore.Visible", many);
        if (many) ui.set("#SkEvoMore.Text", next.size() + " voies possibles, 3 tirées au sort à l'évolution");
        for (int i = 0; i < 3; i++) {
            boolean shown = !many && i < next.size();
            ui.set("#SkEvo" + i + ".Visible", shown);
            if (!shown) continue;
            ClassModel m = next.get(i);
            String ic = com.eldanior.system.hud.ProfileHud.classIcon(m);
            if (ic != null) ui.set("#SkEvoIcon" + i + ".ItemId", ic);
            ui.set("#SkEvoLbl" + i + ".Text", m.getDisplayName());
            ui.set("#SkEvoLbl" + i + ".Style.TextColor", ClassInfo.getRarityHexColor(m.getRarity()));
        }
    }

    // ------------------------------------------------------------------ « Recommande »
    private static void recommended(UICommandBuilder ui, ClassModel model) {
        List<int[]> bonus = new ArrayList<>();                         // [index de la caracteristique, bonus]
        if (model != null) {
            int[] v = {model.getBonusStr(), model.getBonusVit(), model.getBonusInt(), model.getBonusEnd(), model.getBonusAgl(), model.getBonusLck()};
            for (int i = 0; i < v.length; i++) if (v[i] > 0) bonus.add(new int[]{i, v[i]});
            bonus.sort((a, b) -> b[1] - a[1]);
        }
        String[][] stats = {{"Force", "dégâts physiques"}, {"Vitalité", "survie"}, {"Intelligence", "magie et mana"},
                {"Endurance", "résistance"}, {"Agilité", "vitesse et esquive"}, {"Chance", "critiques et butin"}};
        String[] colors = {"#ff9a7a", "#ff8fb0", "#9fb8ff", "#f2c45e", "#8fe0a0", "#d9a8ff"};
        for (int r = 0; r < 2; r++) {
            if (r < bonus.size()) {
                int s = bonus.get(r)[0];
                ui.set("#SkRec" + r + ".Text", stats[s][0] + "  (" + stats[s][1] + ")");
                ui.set("#SkRec" + r + ".Style.TextColor", colors[s]);
            } else {
                ui.set("#SkRec" + r + ".Text", r == 0 ? "Libre : répartissez à votre guise" : "");
                ui.set("#SkRec" + r + ".Style.TextColor", "#c4ccd8");
            }
        }
        ui.set("#SkWeapons.Text", model != null ? ClassInfo.weapons(model.getAllowedMasteries()) : "Aucune");
        List<String> runes = new ArrayList<>();
        if (model != null) for (ClassInfo.RuneInfo r : ClassInfo.runes(model)) runes.add(r.name());
        ui.set("#SkClassRunes.Text", runes.isEmpty() ? "Aucune rune propre à la classe" : String.join("  ·  ", runes));
    }

    // ------------------------------------------------------------------ emplacements et fiche
    private static void loadRow(UICommandBuilder ui, String k, String itemId, String sub) {
        ui.set("#SkLoad" + k + "Icon.Visible", itemId != null);
        if (itemId != null) ui.set("#SkLoad" + k + "Icon.ItemId", itemId);
        ui.set("#SkLoad" + k + "Sub.Text", sub);
    }

    /** Remplit la fiche d'une competence ; renvoie description, soutiens et condition, une ligne chacun (hauteur de la fenetre). */
    private static String detail(UICommandBuilder ui, String key, String itemId, String sup0, String sup1, PlayerLevelData data,
                                 String emptyTitle, String emptyText) {
        boolean has = itemId != null;
        ui.set("#SkDetEmpty.Visible", !has);
        ui.set("#SkDetBody.Visible", has);
        if (!has) {
            ui.set("#SkDetEmptyTitle.Text", emptyTitle);
            ui.set("#SkDetEmptyText.Text", emptyText);
            return emptyText;
        }
        Item item = Item.getAssetMap().getAsset(itemId);
        var props = item != null ? item.getTranslationProperties() : null;
        String desc = ClassInfo.text(props != null ? props.getDescription() : null, "");
        boolean weapon = "A".equals(key);
        String quality = "Common";
        if (item != null) {
            var q = ItemQuality.getAssetMap().getAsset(item.getQualityIndex());
            if (q != null) quality = q.getId();
        }
        ui.set("#SkDetName.Text", name(itemId));
        ui.set("#SkDetType.Text", weapon ? "Capacité d'arme" : "Compétence  ·  rune " + ClassInfo.qualityLabel(quality).toLowerCase(Locale.ROOT));
        ui.set("#SkDetKey.Text", key);
        ui.set("#SkDetIcon.ItemId", weapon ? itemId : Competences.icon(itemId));
        ui.set("#SkDetKeyRow.Text", key);
        String shownDesc = weapon ? (desc.isEmpty() ? "La capacité de cette arme se lance avec A quand son énergie est pleine." : desc)
                : ClassInfo.runeEffect(desc);
        ui.set("#SkDetDesc.Text", shownDesc);
        ui.set("#SkDetRarity.Text", ClassInfo.qualityLabel(quality));
        ui.set("#SkDetRarity.Style.TextColor", ClassInfo.qualityColor(quality));

        CoreItemAbility ability = item != null && item.getAbility() instanceof CoreItemAbility a ? a : null;
        if (weapon) {
            ui.set("#SkDetCd.Text", "Énergie pleine");
            ui.set("#SkDetCost.Text", "Énergie de l'arme");
            ui.set("#SkDetSup.Text", "Aucun");
            ui.set("#SkDetReq.Text", "Changez d'arme en main pour changer de capacité.");
            ui.set("#SkDetReq.Style.TextColor", "#9aa4b8");
            return shownDesc + "\nAucun\nChangez d'arme en main pour changer de capacité.";
        }
        ui.set("#SkDetCd.Text", ability != null && ability.getCooldownS() > 0 ? seconds(ability.getCooldownS()) : "Aucune");
        String cost = "Aucun";
        if (ability != null && ability.getCost() > 0 && ability.getCostType() != null) {
            String type = switch (ability.getCostType().name()) {
                case "Mana" -> "Mana";
                case "Stamina" -> "Endurance";
                default -> ability.getCostType().name();
            };
            cost = Math.round(ability.getCost()) + " " + type;
        }
        ui.set("#SkDetCost.Text", cost);
        List<String> sups = new ArrayList<>();
        if (sup0 != null) sups.add(name(sup0));
        if (sup1 != null) sups.add(name(sup1));
        String supText = sups.isEmpty() ? "Aucun (2 places libres)" : String.join(", ", sups);
        ui.set("#SkDetSup.Text", supText);
        boolean usable = RuneManager.canUseRune(itemId, data);
        String req = usable ? "Utilisable par votre classe." : "Votre classe ne peut pas utiliser cette rune.";
        ui.set("#SkDetReq.Text", req);
        ui.set("#SkDetReq.Style.TextColor", usable ? "#8fe0a0" : "#ff8f84");
        return shownDesc + "\n" + supText + "\n" + req;
    }

    // ------------------------------------------------------------------ outils
    /** Arme tenue avec une capacite (Ability1), comme la case A du HUD ; null sinon. */
    private static String heldWeapon(Ref<EntityStore> ref, Store<EntityStore> store) {
        InventoryComponent.Hotbar hotbar = store.getComponent(ref, InventoryComponent.Hotbar.getComponentType());
        ItemStack held = hotbar != null ? hotbar.getActiveItem() : null;
        if (held == null || held.isEmpty()) return null;
        var item = held.getItem();
        return item != null && item.getInteractions() != null && item.getInteractions().containsKey(InteractionType.Ability1)
                ? held.getItemId() : null;
    }

    private static String at(ItemContainer c, int s) {
        if (c == null || s >= c.getCapacity()) return null;
        ItemStack st = c.getItemStack((short) s);
        return ItemStack.isEmpty(st) ? null : st.getItemId();
    }

    private static String name(String itemId) {
        Item item = Item.getAssetMap().getAsset(itemId);
        var props = item != null ? item.getTranslationProperties() : null;
        return ClassInfo.text(props != null ? props.getName() : null, itemId.replace("Rune_", "").replace('_', ' '));
    }

    private static String seconds(float s) {
        return s == Math.floor(s) ? (int) s + " s" : String.format(Locale.FRANCE, "%.1f s", s);
    }
}
