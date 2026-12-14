package com.eldanior.system.ateliers;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.Metier;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.ItemResourceType;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.MaterialQuantity;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.ui.ItemGridSlot;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.eldanior.system.util.Inv;

/**
 * Fenetre d'un atelier de PNJ Artisan (Npc/Atelier.ui, scripts/ateliers/gen_atelier_ui.py), 2026-12-06, d'apres les captures
 * de l'utilisateur (docs/plan-metiers-artisans.md) : bandeau du metier (niveau, XP, prochain deblocage, Maitrise), onglets et
 * categories repliables de recettes a gauche, la recette au centre (materiaux, quantite, XP, Fabriquer / Lancer), vos
 * materiaux a droite, la zone de fabrication en bas (lots des ateliers a temps, dernieres fabrications des autres).
 *
 * 2026-12-06 (soir) : fenetre « Fabrication terminee » (captures « Craft complete ») a chaque fabrication et a chaque lot
 * recupere ; argent de l'artisan dans les materiaux requis ; bonus possibles en cartes ; barres de la file en temps reel
 * (tache de 0,5 s tant que la fenetre est ouverte) ; envoi differentiel (gui/DiffUi : seul ce qui change part au client).
 *
 * Cle : le metier a parchemin de l'onglet (ou Artisanat) ; les admins en sont dispenses. Le niveau du metier debloque les
 * recettes. Rarete et bonus des equipements fabriques : CraftBonuses ; cout de l'artisan : AtelierCost.
 */
public class AtelierPage extends InteractiveCustomUIPage<AtelierPage.AtEventData> {

    /** Reperes de scripts/ateliers/gen_atelier_ui.py. */
    private static final int TABS = 6, CATS = 10, TILES = 40, PER_ROW = 5, MATS = 6, QUEUE = 3, BAG = 40, RARITIES = 6, BONUS = 7, PROFS = 12,
            MD_ROWS = 6;
    private static final String OK = "#3fbf6a", KO = "#e05c6e", WARN = "#e8a93b", BODY = "#b8c2d0", GOLD = "#f2c45e";
    static final String SEARCH_KEY = "@AtSearch";
    private static final int MAX_QTY = 999;

    private final Atelier atelier;
    private final String npcName;
    /** Etabli personnel (Etablis, pose par le joueur) : pas de cout d'artisan. */
    private final boolean bench;
    private int tab;
    private final Set<Integer> open = new HashSet<>(Set.of(0));
    private String selected;
    private int qty = 1;
    private String search = "";
    private boolean onlyUnlocked, mastery;
    private String message = "";
    private String messageColor = OK;
    /** Dernieres valeurs envoyees au client (gui/DiffUi). */
    private final Map<String, Object> sent = new HashMap<>();
    /** Fenetre « Fabrication terminee » ouverte (null : fermee). */
    private Result result;
    /** Fenetres « Fabrication terminee » suivantes : une par objet fabrique (2026-12-06), « Suivant » les fait defiler. */
    private final java.util.ArrayDeque<Result> pending = new java.util.ArrayDeque<>();
    /** Barres de la file en temps reel. */
    private java.util.concurrent.ScheduledFuture<?> live;
    private List<AtelierJobs.Job> liveJobs = List.of();
    private String bagKey;
    /** Effets de transition (gui/UiFx, 2026-12-07) : fiche montree, fenetre de resultat montree, heure du dernier fondu. */
    private String fxDetailKey;
    private Result fxShown;
    private long fxAt;

    /**
     * Resultat d'une fabrication, montre par la fenetre « Fabrication terminee ». rarity -1 : sans rarete (piste cachee).
     * rows : {nom, possible, obtenu}.
     */
    private record Result(String item, int count, int rarity, String flavor, String countLabel, String[] heads,
                          List<String[]> rows, int xp, String extra, int step, int total) {}

    public AtelierPage(@Nonnull PlayerRef playerRef, Atelier atelier, String npcName) {
        this(playerRef, atelier, npcName, false);
    }

    /** bench : etabli personnel du joueur (2026-12-07), memes recettes, cle et niveau, sans cout d'artisan. */
    public AtelierPage(@Nonnull PlayerRef playerRef, Atelier atelier, String npcName, boolean bench) {
        super(playerRef, CustomPageLifetime.CanDismiss, AtEventData.CODEC);
        this.atelier = atelier;
        this.npcName = npcName;
        this.bench = bench;
    }

    /** Cout de l'artisan pour n fabrications ; rien a l'etabli personnel. */
    private long cost(AtelierRecipes.Entry e, int n) {
        return bench ? 0 : AtelierCost.of(e, n);
    }

    // ------------------------------------------------------------------ construction

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events, @Nonnull Store<EntityStore> store) {
        ui.append("Npc/Atelier.ui");
        bind(events, "#AtTabOne", "tab", 0);
        for (int i = 0; i < TABS; i++) bind(events, "#AtTab" + i, "tab", i);
        for (int c = 0; c < CATS; c++) {
            bind(events, "#AtCat" + c, "cat", c);
            for (int k = 0; k < TILES; k++) bind(events, "#AtTile" + c + "x" + k, "tile", c * 1000 + k);
        }
        for (int i = 0; i < QUEUE; i++) bind(events, "#AtJob" + i, "job", i);
        for (String[] b : new String[][]{{"#AtQMinus", "qminus"}, {"#AtQPlus", "qplus"}, {"#AtQFive", "q5"}, {"#AtQTen", "q10"},
                {"#AtQMax", "qmax"}, {"#AtCraft", "craft"}, {"#AtMastery", "mastery"}, {"#AtFilter", "filter"}, {"#AtClose", "close"},
                {"#AtMdOk", "mdnext"}, {"#AtMdX", "mdclose"}, {"#AtMdShade", "mdclose"}})
            events.addEventBinding(CustomUIEventBindingType.Activating, b[0], EventData.of("Action", b[1]), false);
        events.addEventBinding(CustomUIEventBindingType.ValueChanged, "#AtSearch",
                EventData.of("Action", "search").append(SEARCH_KEY, "#AtSearch.Value"), false);
        sent.clear();                                                                 // fenetre neuve : tout est a envoyer
        bagKey = null;
        fxDetailKey = null;
        fxShown = null;
        refreshCrafted(store, ref);                                                   // objets d'artisan d'avant le 2026-12-06
        autoCollect(ref, store);                                                      // fabrications finies pendant l'absence
        fill(new com.eldanior.system.gui.DiffUi(sent, ui), ref, store);
        com.eldanior.system.gui.UiFx.play(ui, "#AtFxWin", com.eldanior.system.gui.UiFx.FADE_DARK);   // fondu d'ouverture
        fxAt = System.currentTimeMillis();
        startLive(store);
    }

    @Override
    public void onDismiss(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        stopLive();
        super.onDismiss(ref, store);
    }

    // ------------------------------------------------------------------ barres en temps reel

    /** Toutes les 0,5 s, tant que la fenetre est ouverte : temps restant et barres des lots (seul ce qui change part). */
    private void startLive(Store<EntityStore> store) {
        if (live != null) return;
        com.hypixel.hytale.server.core.universe.world.World world = store.getExternalData().getWorld();
        if (world == null) return;
        live = EldaniorLogger.SCHEDULER.scheduleAtFixedRate(() -> world.execute(() -> {
            try {
                Ref<EntityStore> ref = playerRef.getReference();
                Player p = ref != null && ref.isValid() ? store.getComponent(ref, Player.getComponentType()) : null;
                if (p == null || p.getPageManager().getCustomPage() != this) { stopLive(); return; }
                com.eldanior.system.gui.DiffUi ui = new com.eldanior.system.gui.DiffUi(sent, new UICommandBuilder());
                long now = System.currentTimeMillis();
                if (fxAt > 0 && now - fxAt > 900) {                                   // fondus finis : on retire les voiles
                    for (String h : new String[]{"#AtFxWin", "#AtFxDetail", "#AtFxPanel", "#AtFxShine"})
                        com.eldanior.system.gui.UiFx.stop(ui, h);
                    fxAt = 0;
                }
                if (!atelier.timed() && liveJobs.stream().anyMatch(j -> j.done(now))) {
                    message = "";
                    autoCollect(ref, store);                                          // fabrication finie : objets et fenetres de resultat
                    fill(ui, ref, store);
                } else {
                    for (int i = 0; i < QUEUE && i < liveJobs.size(); i++) jobLine(ui, i, liveJobs.get(i), now);
                }
                if (ui.count() > 0) sendUpdate(ui.out());
            } catch (Exception e) {
                stopLive();
            }
        }), 500, 500, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    private void stopLive() {
        if (live != null) { live.cancel(false); live = null; }
    }

    private static void bind(UIEventBuilder events, String id, String action, int index) {
        events.addEventBinding(CustomUIEventBindingType.Activating, id, EventData.of("Action", action).append("Index", String.valueOf(index)), false);
    }

    // ------------------------------------------------------------------ evenements

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull AtEventData data) {
        try {
            handle(ref, store, data);
        } catch (Throwable e) {                                                       // toujours repondre (sinon l'interface reste bloquee)
            EldaniorLogger.error("[Ateliers] " + atelier + " action " + data.action + " " + data.index, e);
            try {
                UICommandBuilder ui = new UICommandBuilder();
                ui.set("#AtMsg.Text", "Une erreur est survenue (voir le journal du serveur).");
                sendUpdate(ui);
            } catch (Throwable ignored) { }
        }
    }

    private void handle(Ref<EntityStore> ref, Store<EntityStore> store, AtEventData data) {
        message = "";
        int index = 0;
        try { index = Integer.parseInt(data.index); } catch (Exception ignored) { }
        switch (data.action == null ? "" : data.action) {
            case "close" -> { close(); return; }
            case "tab" -> {
                if (index != tab) { tab = Math.max(0, Math.min(index, atelier.tabs().size() - 1)); open.clear(); open.add(0); selected = null; qty = 1; }
                mastery = false;
            }
            case "cat" -> { if (!open.remove(index)) open.add(index); }
            case "tile" -> {
                List<AtelierRecipes.Entry> list = visible(store, ref, index / 1000);
                int k = index % 1000;
                if (k >= 0 && k < list.size() && !list.get(k).id().equals(selected)) { selected = list.get(k).id(); qty = 1; }
                mastery = false;
            }
            case "qminus" -> qty = Math.max(1, qty - 1);
            case "qplus" -> qty = Math.min(MAX_QTY, qty + 1);
            case "q5" -> qty = 5;
            case "q10" -> qty = 10;
            case "qmax" -> qty = -1;                                                  // ramene au maximum possible par fill
            case "craft" -> craft(ref, store);
            case "job" -> collect(ref, store, index);
            case "mdnext" -> result = pending.poll();                                 // objet suivant, ou fermeture
            case "mdclose" -> { result = null; pending.clear(); }
            case "mastery" -> mastery = !mastery;
            case "filter" -> onlyUnlocked = !onlyUnlocked;
            case "search" -> {
                search = data.search != null ? data.search.trim() : "";
                com.eldanior.system.gui.DiffUi ui = new com.eldanior.system.gui.DiffUi(sent, new UICommandBuilder());
                fillList(ui, ref, store);                                             // sans toucher au champ (curseur)
                sendUpdate(ui.out());
                return;
            }
            default -> { }
        }
        com.eldanior.system.gui.DiffUi ui = new com.eldanior.system.gui.DiffUi(sent, new UICommandBuilder());
        fill(ui, ref, store);
        if (ui.count() > 0) sendUpdate(ui.out());
    }

    // ------------------------------------------------------------------ donnees

    private PlayerLevelData data(Store<EntityStore> store, Ref<EntityStore> ref) {
        return store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
    }

    private int level(Store<EntityStore> store, Ref<EntityStore> ref) {
        return atelier.profession().level(data(store, ref));
    }

    private boolean admin() {
        return playerRef.hasPermission(EldaniorLogger.ADMIN_PERMISSION);
    }

    /** Le joueur a-t-il la cle (metier a parchemin) de l'onglet ? */
    private boolean hasKey(PlayerLevelData d, int tabIndex) {
        if (admin()) return true;
        if (d == null) return false;
        if (tabIndex < 0 || tabIndex >= atelier.tabs().size()) return true;
        Metier key = atelier.tabs().get(tabIndex).key();
        return key == null || Etablis.holds(d, key);
    }

    /** Recettes montrees de la categorie c de l'onglet courant (recherche et filtre appliques). */
    private List<AtelierRecipes.Entry> visible(Store<EntityStore> store, Ref<EntityStore> ref, int c) {
        List<List<AtelierRecipes.Entry>> cats = AtelierRecipes.of(atelier, tab);
        if (c < 0 || c >= cats.size()) return List.of();
        int lvl = level(store, ref);
        String q = search.toLowerCase();
        List<AtelierRecipes.Entry> out = new ArrayList<>();
        for (AtelierRecipes.Entry e : cats.get(c)) {
            if (onlyUnlocked && e.level() > lvl) continue;
            if (!q.isEmpty() && !itemName(e.output()).toLowerCase().contains(q) && !e.output().toLowerCase().contains(q)) continue;
            out.add(e);
            if (out.size() >= TILES) break;
        }
        return out;
    }

    // ------------------------------------------------------------------ affichage

    private void fill(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerLevelData d = data(store, ref);
        int xp = d != null ? d.getProfessionXp(atelier.profession().name()) : 0;
        int lvl = Profession.levelOf(xp);
        header(ui, xp, lvl);
        tabs(ui);
        fillList(ui, ref, store);
        ui.set("#AtFilter.Text", onlyUnlocked ? "Débloquées" : "Toutes");
        AtelierRecipes.Entry e = selected != null ? AtelierRecipes.byId(selected) : null;
        ui.set("#AtMasteryPanel.Visible", mastery);
        ui.set("#AtDetail.Visible", !mastery && e != null);
        ui.set("#AtEmpty.Visible", !mastery && e == null);
        ui.set("#AtEmpty.Text", "Choisissez une recette à gauche pour commencer.");
        if (mastery) masteryPanel(ui, d);
        else if (e != null) detail(ui, e, player, d, lvl);
        rarityPanels(ui, mastery ? null : e, lvl);
        boolean unlocked = e != null && !mastery && e.level() <= lvl && hasKey(d, tab);
        int gain = unlocked ? e.xp() * Math.max(1, qty) + (d != null && !d.hasCrafted(e.id()) ? e.xp() / 2 : 0) : 0;
        ui.set("#AtXpGain.Text", gain > 0 && lvl < Profession.MAX_LEVEL ? "+" + gain + " XP avec cette fabrication" : "");
        bag(ui, player);
        queue(ui, d, lvl);
        hint(ui, d, lvl, e, player);
        modal(ui);
        fx(ui);
    }

    /**
     * Transitions (2026-12-07) : fondu de la fiche quand la recette, l'onglet ou la vue Maitrise change ; a l'ouverture de
     * la fenetre de resultat, fond qui s'assombrit ; a chaque objet, fondu du panneau et reflet sur l'icone (Rare et plus).
     */
    private void fx(UICommandBuilder ui) {
        String key = mastery + "|" + tab + "|" + selected;
        if (!key.equals(fxDetailKey)) {
            if (fxDetailKey != null) { com.eldanior.system.gui.UiFx.play(ui, "#AtFxDetail", com.eldanior.system.gui.UiFx.FADE_SOFT); fxAt = System.currentTimeMillis(); }
            fxDetailKey = key;
        }
        if (result == fxShown) return;
        if (result != null) {
            if (fxShown == null) com.eldanior.system.gui.UiFx.play(ui, "#AtFxShade", com.eldanior.system.gui.UiFx.SHADE_IN);
            com.eldanior.system.gui.UiFx.play(ui, "#AtFxPanel", com.eldanior.system.gui.UiFx.FADE_PANEL);
            if (result.rarity() >= 1) com.eldanior.system.gui.UiFx.play(ui, "#AtFxShine", com.eldanior.system.gui.UiFx.SHINE);
            else com.eldanior.system.gui.UiFx.stop(ui, "#AtFxShine");
            fxAt = System.currentTimeMillis();
        } else {
            com.eldanior.system.gui.UiFx.stop(ui, "#AtFxShade");
        }
        fxShown = result;
    }

    private void header(UICommandBuilder ui, int xp, int lvl) {
        Profession p = atelier.profession();
        ui.set("#AtTitle.Text", atelier.title() + (npcName != null ? "  ·  " + npcName : ""));
        ui.set("#AtEmblem.ItemId", p.icon());
        ui.set("#AtLevel.Text", "Niveau " + lvl);
        ui.set("#AtProf.Text", p.label());
        boolean max = lvl >= Profession.MAX_LEVEL;
        int in = Profession.xpInLevel(xp), need = Profession.xpToNext(lvl);
        ui.set("#AtProgLabel.Text", max ? "Niveau maximum atteint" : "Progression vers le niveau " + (lvl + 1));
        ui.set("#AtXp.Text", max ? "Maîtrisé" : in + " / " + need + " XP");
        ui.set("#AtXpBar.Value", max ? 1f : need > 0 ? Math.min(1f, in / (float) need) : 0f);
        // prochain deblocage : plus petit niveau au-dessus du sien, dans tout l'atelier
        AtelierRecipes.Entry next = null;
        int more = 0;
        for (AtelierRecipes.Entry e : AtelierRecipes.all(atelier)) {
            if (e.level() <= lvl) continue;
            if (next == null || e.level() < next.level()) { next = e; more = 0; }
            else if (e.level() == next.level()) more++;
        }
        ui.set("#AtNextIcon.Visible", next != null);
        ui.set("#AtNextName.Text", next != null ? itemName(next.output()) : "Tout est débloqué");
        int gap = next != null ? next.level() - lvl : 0;
        ui.set("#AtNextLvl.Text", next != null ? "Niveau " + next.level() + " · dans " + gap + (gap > 1 ? " niveaux" : " niveau")
                : "Toutes les recettes de l'atelier sont à vous.");
        if (next != null) ui.set("#AtNextIcon.ItemId", next.output());
        ui.set("#AtNextMore.Text", more > 0 ? "+" + more + (more > 1 ? " autres" : " autre") : "");
    }

    private void tabs(UICommandBuilder ui) {
        List<AtelierRecipes.Tab> list = atelier.tabs();
        boolean one = list.size() == 1;
        ui.set("#AtTabOne.Visible", one);
        if (one) {
            ui.set("#AtTabIconOne.ItemId", list.get(0).icon());
            ui.set("#AtTabTextOne.Text", list.get(0).label());
            ui.set("#AtTabSelOne.Visible", true);
        }
        for (int i = 0; i < TABS; i++) {
            boolean on = !one && i < list.size();
            ui.set("#AtTab" + i + ".Visible", on);
            if (!on) continue;
            ui.set("#AtTabIcon" + i + ".ItemId", list.get(i).icon());
            ui.set("#AtTabText" + i + ".Text", list.get(i).label());
            ui.set("#AtTabSel" + i + ".Visible", i == tab);
            ui.set("#AtTabText" + i + ".Style.TextColor", i == tab ? GOLD : BODY);
        }
    }

    /** Categories et tuiles de l'onglet courant. */
    private void fillList(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        List<AtelierRecipes.Cat> cats = atelier.tabs().isEmpty() ? List.of() : atelier.tabs().get(tab).cats();
        int lvl = level(store, ref);
        boolean searching = !search.isEmpty();
        int shown = 0;
        for (int c = 0; c < CATS; c++) {
            List<AtelierRecipes.Entry> list = c < cats.size() ? visible(store, ref, c) : List.of();
            boolean present = c < cats.size() && (!list.isEmpty() || !searching && !onlyUnlocked);
            ui.set("#AtCat" + c + ".Visible", present);
            boolean expanded = present && (open.contains(c) || searching) && !list.isEmpty();
            ui.set("#AtCatBody" + c + ".Visible", expanded);
            if (!present) continue;
            shown++;
            int total = AtelierRecipes.of(atelier, tab).get(c).size();
            ui.set("#AtCatName" + c + ".Text", cats.get(c).label());
            ui.set("#AtCatCount" + c + ".Text", String.valueOf(searching || onlyUnlocked ? list.size() : total));
            ui.set("#AtCatArrow" + c + ".Text", expanded ? "↓" : "›");
            if (!expanded) continue;
            for (int r = 0; r < TILES / PER_ROW; r++) ui.set("#AtRow" + c + "x" + r + ".Visible", r * PER_ROW < list.size());
            for (int k = 0; k < TILES; k++) {
                String n = c + "x" + k;
                boolean on = k < list.size();
                ui.set("#AtTile" + n + ".Visible", on);
                if (!on) continue;
                AtelierRecipes.Entry e = list.get(k);
                boolean locked = e.level() > lvl;
                ui.set("#AtTileIcon" + n + ".ItemId", e.output());
                ui.set("#AtTileDim" + n + ".Visible", locked);
                ui.set("#AtTileLvl" + n + ".Text", locked ? "Niv. " + e.level() : e.outputQty() > 1 ? "x" + e.outputQty() : "");
                ui.set("#AtTileLvl" + n + ".Style.TextColor", locked ? KO : "#ffffff");
                ui.set("#AtTileSel" + n + ".Visible", e.id().equals(selected));
            }
        }
        ui.set("#AtListEmpty.Visible", shown == 0);
        ui.set("#AtListEmpty.Text", searching ? "Aucune recette ne correspond à « " + search + " »."
                : onlyUnlocked ? "Aucune recette débloquée ici pour l'instant." : "Cet atelier n'a pas encore de recettes.");
    }

    private void detail(UICommandBuilder ui, AtelierRecipes.Entry e, Player player, PlayerLevelData d, int lvl) {
        boolean locked = e.level() > lvl;
        boolean key = hasKey(d, tab);
        ui.set("#AtBig.ItemId", e.output());
        ui.set("#AtName.Text", itemName(e.output()) + (e.outputQty() > 1 ? " x" + e.outputQty() : "") + "   Niv " + e.level());
        int can = player != null ? craftable(player, e) : 0;
        if (qty < 0) qty = Math.max(1, Math.min(MAX_QTY, can));
        long funds = funds(player, d);
        long cost = cost(e, Math.max(1, qty));
        String state, state2;
        String color;
        if (!key) { state = "Métier non appris"; state2 = "Apprenez « " + atelier.tabs().get(tab).key().getDisplayName() + " » avec son parchemin de Métier"; color = KO; }
        else if (locked) { state = "Verrouillé"; state2 = "Se débloque au niveau " + e.level() + " de " + atelier.profession().label(); color = KO; }
        else if (can <= 0) { state = "Il vous manque des matériaux"; state2 = "Conseil : " + atelier.gather(); color = WARN; }
        else if (funds < cost) { state = "Pas assez d'argent"; state2 = "L'artisan demande " + AtelierCost.format(cost); color = WARN; }
        else { state = "Prêt à fabriquer"; state2 = "Vous pouvez en faire " + can; color = OK; }
        ui.set("#AtState.Text", state);
        ui.set("#AtState.Style.TextColor", color);
        ui.set("#AtState2.Text", state2);
        // materiaux requis
        MaterialQuantity[] in = e.inputs();
        ItemContainer bag = player != null ? Inv.of(player).getCombinedBackpackStorageHotbar() : null;
        for (int i = 0; i < MATS; i++) {
            boolean on = in != null && i < in.length && in[i] != null;
            ui.set("#AtMat" + i + ".Visible", on);
            if (!on) continue;
            MaterialQuantity m = in[i];
            int need = Math.max(1, m.getQuantity()) * qty;
            int have = bag != null ? count(bag, m) : 0;
            ui.set("#AtMatIcon" + i + ".ItemId", iconOf(m));
            ui.set("#AtMatQty" + i + ".Text", have + " / " + need);
            ui.set("#AtMatQty" + i + ".Style.TextColor", have >= need ? OK : KO);
            ui.set("#AtMatBad" + i + ".Visible", have < need);
            ui.set("#AtMatName" + i + ".Text", nameOf(m));
        }
        // l'argent de l'artisan, a cote des materiaux (demande du 2026-12-06)
        ui.set("#AtMatCoin.Visible", cost > 0);
        if (cost > 0) {
            ui.set("#AtMatIconCoin.ItemId", com.eldanior.system.shop.CoinWallet.coinFor(cost));
            ui.set("#AtMatQtyCoin.Text", AtelierCost.format(cost));
            ui.set("#AtMatQtyCoin.Style.TextColor", funds >= cost ? OK : KO);
            ui.set("#AtMatBadCoin.Visible", funds < cost);
            ui.set("#AtMatNameCoin.Text", "Artisan · vous avez " + com.eldanior.system.shop.CoinWallet.format(funds));
        }
        ui.set("#AtQty.Text", String.valueOf(qty));
        boolean first = d != null && !d.hasCrafted(e.id());
        int gain = e.xp() * qty + (first ? e.xp() / 2 : 0);
        StringBuilder info = new StringBuilder("+").append(gain).append(" XP");
        if (first) info.append("  ·  Premier craft : +50 % d'XP");
        if (e.seconds() > 0) info.append("  ·  ").append(seconds(e.seconds())).append(qty > 1 ? " chacun" : " de fabrication");
        if (e.seconds() > 0 && qty > 1) info.append(" (").append(seconds(e.seconds() * qty)).append(" au total)");
        ui.set("#AtInfo.Text", info.toString());
        String verb = atelier.timed() ? "Lancer" : "Fabriquer";
        boolean ready = key && !locked && can >= qty && funds >= cost;
        ui.set("#AtCraftText.Text", !key ? "Métier non appris" : locked ? "Niveau " + e.level() + " requis"
                : can < qty ? "Matériaux manquants" : funds < cost ? "Pas assez d'argent"
                : verb + (qty > 1 ? " x" + qty : ""));
        ui.set("#AtCraftOff.Visible", !ready);
        ui.set("#AtMsg.Text", message);
        ui.set("#AtMsg.Style.TextColor", messageColor);
    }

    /** Chances de rarete (equipement, cuisine) et panneau de droite : bonus possibles, effets de la cuisine, ou double. */
    private void rarityPanels(UICommandBuilder ui, AtelierRecipes.Entry e, int lvl) {
        boolean equip = e != null && CraftBonuses.isEquipment(e.output());
        boolean food = e != null && CraftBonuses.isFood(atelier);
        ui.set("#AtRarRow.Visible", equip || food);
        if (equip || food) {
            float[] c = CraftBonuses.chances(e.level(), lvl);
            for (int i = 0; i < RARITIES; i++) {
                ui.set("#AtRarV" + i + ".Text", pct(c[i]));
                ui.set("#AtRarN" + i + ".Text", CraftBonuses.RARITY[i]);
                ui.set("#AtRarV" + i + ".Style.TextColor", CraftBonuses.RARITY_COLOR[i]);
                ui.set("#AtRarN" + i + ".Style.TextColor", CraftBonuses.RARITY_COLOR[i]);
            }
        }
        ui.set("#AtBonusPanel.Visible", e != null);
        if (e == null) return;
        List<String[]> rows = new ArrayList<>();                                     // {nom, valeur, effet, couleur du nom}
        if (equip) {
            ui.set("#AtBonusTitle.Text", "Bonus possibles");
            ui.set("#AtBonusSub.Text", "1 à 6 de ces bonus, plus sur les objets rares · actifs quand l'objet est porté");
            for (CraftBonuses.Kind k : CraftBonuses.stats(e.output()))
                rows.add(new String[]{k.label, CraftBonuses.range(k, e.level()), effect(k), "#f2e6c8"});
            List<CraftBonuses.Kind> prot = CraftBonuses.protections(e.output());
            if (!prot.isEmpty()) {                                                    // une seule carte pour toutes les protections
                StringBuilder names = new StringBuilder();
                for (CraftBonuses.Kind k : prot) names.append(names.length() > 0 ? ", " : "").append(k.shortLabel());
                rows.add(new String[]{"Protections possibles", CraftBonuses.range(prot.get(0), e.level()),
                        "Contre : " + names + "  ·  dégâts subis en moins (60 % au plus)", "#7fd6c4"});
            }
        } else if (food) {
            float[] c = CraftBonuses.chances(e.level(), lvl);
            ui.set("#AtBonusTitle.Text", "Rareté du lot");
            ui.set("#AtBonusSub.Text", "Tirée à chaque lot : plus elle est haute, plus vous recevez d'exemplaires");
            for (int i = 1; i < RARITIES; i++)
                rows.add(new String[]{CraftBonuses.RARITY[i], "+" + CraftBonuses.FOOD_BONUS[i] + " % d'exemplaires",
                        "Chance : " + pct(c[i]), CraftBonuses.RARITY_COLOR[i]});
            rows.add(new String[]{"Double fabrication", pct(Profession.doubleChance(lvl)), "Le lot entier en double, selon votre niveau", "#f2e6c8"});
        } else {
            ui.set("#AtBonusTitle.Text", "Maîtrise");
            ui.set("#AtBonusSub.Text", "Ce que votre niveau de " + atelier.profession().label() + " apporte ici");
            rows.add(new String[]{"Double fabrication", pct(Profession.doubleChance(lvl)), "Chance de recevoir le double (0,4 % par niveau)", "#f2e6c8"});
            rows.add(bench ? new String[]{"Établi personnel", "Gratuit", "Vous fabriquez vous-même : aucun artisan à payer", "#f2e6c8"}
                    : new String[]{"Coût de l'artisan", AtelierCost.format(AtelierCost.of(e, 1)), "Par fabrication : 8 % de la valeur de l'objet", "#f2e6c8"});
            rows.add(new String[]{"Niveau de la recette", "Niv. " + e.level(), "Votre niveau : " + lvl, "#f2e6c8"});
        }
        for (int i = 0; i < BONUS; i++) {
            boolean on = i < rows.size();
            ui.set("#AtBn" + i + ".Visible", on);
            if (!on) continue;
            String[] r = rows.get(i);
            ui.set("#AtBnN" + i + ".Text", r[0]);
            ui.set("#AtBnN" + i + ".Style.TextColor", r[3]);
            ui.set("#AtBnV" + i + ".Text", r[1]);
            ui.set("#AtBnD" + i + ".Text", r[2]);
        }
    }

    /** Ce que fait un bonus, en une ligne. */
    private static String effect(CraftBonuses.Kind k) {
        return switch (k) {
            case FOR -> "Points de Force : +0,5 % de dégâts chacun";
            case VIT -> "Points de Vitalité : plus de points de vie";
            case END -> "Points d'Endurance : endurance et défense";
            case AGI -> "Points d'Agilité : vitesse, saut, esquive";
            case INT -> "Points d'Intelligence : plus de mana";
            case CHA -> "Points de Chance : critiques et butin";
            case CRIT -> "Chance de coup critique";
            case DODGE -> "Chance d'esquiver un coup";
            case DEF -> "Réduction des dégâts subis";
            case DMG -> "Dégâts de tous vos coups";
            case SPELL -> "Dégâts de vos sorts de rune";
            case RES_FEU -> "Dégâts de feu et de lave subis en moins";
            case RES_GIVRE -> "Dégâts de glace subis en moins";
            case RES_FOUDRE -> "Dégâts de foudre subis en moins";
            case RES_POISON -> "Dégâts de poison subis en moins";
            case RES_PROJ -> "Flèches, carreaux et projectiles : dégâts en moins";
            case RES_CHUTE -> "Dégâts de chute en moins";
        };
    }

    /** « 50 % », « 4,5 % », « 0,01 % ». */
    private static String pct(float v) {
        if (v >= 10f || v == Math.round(v)) return Math.round(v) + " %";
        if (v >= 1f) return String.format(java.util.Locale.FRANCE, "%.1f %%", v);
        return String.format(java.util.Locale.FRANCE, "%.2f %%", v);
    }

    /** Maitrise : les 10 metiers, leur niveau et ce que le niveau apporte (double fabrication, file, rarete). */
    private void masteryPanel(UICommandBuilder ui, PlayerLevelData d) {
        Profession[] all = Profession.values();
        for (int i = 0; i < PROFS; i++) {
            boolean on = i < all.length;
            ui.set("#AtMs" + i + ".Visible", on);
            if (!on) continue;
            Profession p = all[i];
            int xp = d != null ? d.getProfessionXp(p.name()) : 0;
            int lvl = Profession.levelOf(xp), in = Profession.xpInLevel(xp), need = Profession.xpToNext(lvl);
            boolean max = lvl >= Profession.MAX_LEVEL;
            ui.set("#AtMsIcon" + i + ".ItemId", p.icon());
            ui.set("#AtMsName" + i + ".Text", p.label());
            ui.set("#AtMsLvl" + i + ".Text", "Niv. " + lvl + " / " + Profession.MAX_LEVEL);
            ui.set("#AtMsName" + i + ".Style.TextColor", p == atelier.profession() ? GOLD : "#f3e6c8");
            ui.set("#AtMsBar" + i + ".Value", max ? 1f : Math.min(1f, in / (float) need));
            ui.set("#AtMsXp" + i + ".Text", max ? "Maîtrisé  ·  " + xp + " XP" : in + " / " + need + " XP  ·  " + xp + " XP au total");
            ui.set("#AtMsPerk" + i + ".Text", perks(p, lvl));
        }
    }

    /** Ce que le niveau apporte : « Double 3,2 %  ·  2 lots à la fois (3 au niv. 20)  ·  Rareté +... ». */
    private static String perks(Profession p, int lvl) {
        StringBuilder sb = new StringBuilder("Double fabrication ").append(pct(Profession.doubleChance(lvl)));
        boolean timed = false, equip = false;
        for (Atelier a : Atelier.values()) {
            if (a.profession() != p) continue;
            timed |= a.timed();
            equip |= a == Atelier.FORGE || a == Atelier.SELLERIE || a == Atelier.COUTURE || a == Atelier.CUISINE || a == Atelier.ALCHIMIE
                    || a == Atelier.ARCANES || a == Atelier.FORGE_DIVINE;
        }
        if (timed) {
            int slots = Profession.queueSlots(lvl);
            sb.append("  ·  ").append(slots).append(slots > 1 ? " lots" : " lot").append(" à la fois");
            for (int i = 1; i < QUEUE; i++)
                if (lvl < Profession.slotLevel(i)) { sb.append(" (").append(i + 1).append(" au niv. ").append(Profession.slotLevel(i)).append(')'); break; }
        }
        if (equip) sb.append("  ·  Rareté meilleure à chaque niveau au-dessus de la recette");
        return sb.toString();
    }

    /** Vos materiaux : objets du sac qui servent a une recette de cet atelier. */
    private void bag(UICommandBuilder ui, Player player) {
        Set<String> items = new HashSet<>(), resources = new HashSet<>();
        for (AtelierRecipes.Entry e : AtelierRecipes.all(atelier))
            for (MaterialQuantity m : e.inputs()) {
                if (m == null) continue;
                if (m.getItemId() != null) items.add(m.getItemId());
                if (m.getResourceTypeId() != null) resources.add(m.getResourceTypeId());
            }
        Map<String, Integer> found = new LinkedHashMap<>();
        if (player != null) {
            ItemContainer bag = Inv.of(player).getCombinedBackpackStorageHotbar();
            for (short s = 0; s < bag.getCapacity(); s++) {
                ItemStack st = bag.getItemStack(s);
                if (st == null || st.isEmpty()) continue;
                String id = st.getItemId();
                if (items.contains(id) || hasResource(id, resources)) found.merge(id, st.getQuantity(), Integer::sum);
            }
        }
        ItemGridSlot[] slots = new ItemGridSlot[BAG];
        int i = 0;
        for (Map.Entry<String, Integer> f : found.entrySet()) {
            if (i >= BAG) break;
            slots[i++] = com.eldanior.system.gui.GridSlots.of(new ItemStack(f.getKey(), Math.max(1, f.getValue())));
        }
        while (i < BAG) slots[i++] = new ItemGridSlot();
        ui.set("#AtBag.Slots", slots);
        ui.set("#AtBagHint.Text", found.isEmpty() ? "Rien pour cet atelier : " + atelier.gather() + "." : "");
    }

    /**
     * Zone de fabrication du bas, pour tous les ateliers (2026-12-06) : fabrications en cours avec leur barre en temps reel.
     * Ateliers de transformation : le lot pret se recupere d'un clic. Ateliers d'equipement et de construction : les objets
     * arrivent seuls a la fin (autoCollect), avec leurs fenetres de resultat.
     */
    private void queue(UICommandBuilder ui, PlayerLevelData d, int lvl) {
        long now = System.currentTimeMillis();
        List<AtelierJobs.Job> jobs = AtelierJobs.of(AtelierJobs.parse(d != null ? d.getAtelierJobs() : ""), atelier);
        liveJobs = jobs;
        int slots = Profession.queueSlots(lvl);
        StringBuilder hint = new StringBuilder(jobs.size() + " / " + slots + (slots > 1 ? " lots en cours" : " lot en cours"));
        for (int i = 1; i < QUEUE; i++)
            if (lvl < Profession.slotLevel(i)) { hint.append("  ·  emplacement ").append(i + 1).append(" au niveau ").append(Profession.slotLevel(i)); break; }
        hint.append(atelier.timed() ? "  ·  les lots continuent pendant votre absence" : "  ·  l'objet arrive dans votre sac à la fin");
        ui.set("#AtQueueHint.Text", hint.toString());
        String name = atelier.title().toLowerCase();
        for (int i = 0; i < QUEUE; i++) {
            AtelierJobs.Job j = i < jobs.size() ? jobs.get(i) : null;
            ui.set("#AtJobBarBox" + i + ".Visible", j != null);
            ui.set("#AtJobIcon" + i + ".Visible", j != null);
            if (j != null) {
                AtelierRecipes.Entry e = AtelierRecipes.byId(j.recipe());
                if (e != null) ui.set("#AtJobIcon" + i + ".ItemId", e.output());
                jobLine(ui, i, j, now);
            } else if (i < slots) {
                ui.set("#AtJobText" + i + ".Text", "Établi libre");
                ui.set("#AtJobText" + i + ".Style.TextColor", BODY);
                ui.set("#AtJobSub" + i + ".Text", "Choisissez une recette puis « " + (atelier.timed() ? "Lancer" : "Fabriquer") + " »");
            } else {
                ui.set("#AtJobText" + i + ".Text", "Verrouillé");
                ui.set("#AtJobText" + i + ".Style.TextColor", "#77879D");
                ui.set("#AtJobSub" + i + ".Text", "Se débloque au niveau " + Profession.slotLevel(i) + " (" + name + ")");
            }
        }
    }

    /** Texte et barre d'un lot (aussi appele par la tache en temps reel). */
    private void jobLine(UICommandBuilder ui, int i, AtelierJobs.Job j, long now) {
        AtelierRecipes.Entry e = AtelierRecipes.byId(j.recipe());
        String out = e != null ? e.output() : null;
        int n = j.qty() * (e != null ? e.outputQty() : 1);
        boolean done = j.done(now);
        ui.set("#AtJobText" + i + ".Text", (out != null ? itemName(out) : j.recipe()) + " x" + n);
        ui.set("#AtJobText" + i + ".Style.TextColor", done ? OK : "#f2e6c8");
        ui.set("#AtJobSub" + i + ".Text", done ? (atelier.timed() ? "Prêt : cliquez pour récupérer" : "Terminé")
                : seconds((j.end() - now) / 1000f) + " restant  ·  " + Math.round(j.progress(now) * 100) + " %");
        ui.set("#AtJobSub" + i + ".Style.TextColor", done ? OK : "#77879D");
        ui.set("#AtJobBar" + i + ".Value", done ? 1f : j.progress(now));
    }

    private void hint(UICommandBuilder ui, PlayerLevelData d, int lvl, AtelierRecipes.Entry e, Player player) {
        String text;
        if (!hasKey(d, tab)) {
            Metier key = atelier.tabs().get(tab).key();
            text = "›  Pour travailler ici, apprenez le métier « " + key.getDisplayName() + " » avec son parchemin de Métier.";
        } else {
            long now = System.currentTimeMillis();
            boolean ready = atelier.timed() && AtelierJobs.of(AtelierJobs.parse(d != null ? d.getAtelierJobs() : ""), atelier)
                    .stream().anyMatch(j -> j.done(now));
            if (ready) text = "›  Un lot est prêt : cliquez dessus en bas de la fenêtre pour le récupérer.";
            else if (e != null && !mastery && e.level() <= lvl && player != null && craftable(player, e) >= Math.max(1, qty)
                    && funds(player, d) >= cost(e, Math.max(1, qty)))
                text = "›  Appuyez sur le bouton doré pour " + (atelier.timed() ? "lancer" : "fabriquer") + " : " + itemName(e.output()) + " !";
            else text = "›  « " + atelier.pitch() + " »";
        }
        ui.set("#AtHint.Text", text);
    }

    /** Fenetre « Fabrication terminee ». */
    private void modal(UICommandBuilder ui) {
        Result r = result;
        ui.set("#AtModal.Visible", r != null);
        if (r == null) return;
        ui.set("#AtMdStep.Text", r.total() > 1 ? "Objet " + r.step() + " / " + r.total() : "");
        ui.set("#AtMdXpBox.Visible", r.step() <= 1);                                 // l'XP du lot : sur la premiere fenetre
        int left = pending.size();
        ui.set("#AtMdOkText.Text", left > 0 ? "Suivant (encore " + left + ")" : "Continuer");
        ui.set("#AtMdIcon.ItemId", r.item());
        ui.set("#AtMdQty.Text", r.count() > 1 ? "x" + r.count() : "");
        boolean rar = r.rarity() >= 0;
        ui.set("#AtMdTrack.Visible", rar);
        ui.set("#AtMdRar.Text", rar ? CraftBonuses.RARITY[r.rarity()] : "Réussi");
        ui.set("#AtMdRar.Style.TextColor", rar ? CraftBonuses.RARITY_COLOR[r.rarity()] : "#f2e6c8");
        for (int i = 0; i < RARITIES; i++) {
            ui.set("#AtMdNode" + i + ".Visible", rar && i <= r.rarity());
            ui.set("#AtMdRing" + i + ".Visible", rar && i == r.rarity());
            if (i < RARITIES - 1) ui.set("#AtMdSeg" + i + ".Visible", rar && i < r.rarity());
        }
        ui.set("#AtMdName.Text", itemName(r.item()));
        ui.set("#AtMdFlavor.Text", r.flavor());
        ui.set("#AtMdCount.Text", r.countLabel());
        ui.set("#AtMdH0.Text", r.heads()[0]);
        ui.set("#AtMdH1.Text", r.heads()[1]);
        ui.set("#AtMdH2.Text", r.heads()[2]);
        for (int i = 0; i < MD_ROWS; i++) {
            boolean on = i < r.rows().size();
            ui.set("#AtMdRow" + i + ".Visible", on);
            if (!on) continue;
            String[] row = r.rows().get(i);
            ui.set("#AtMdBn" + i + ".Text", row[0]);
            ui.set("#AtMdBr" + i + ".Text", row[1]);
            ui.set("#AtMdBv" + i + ".Text", row[2]);
        }
        ui.set("#AtMdXp.Text", r.xp() > 0 ? "+" + r.xp() + " XP" : "Aucune XP");
        ui.set("#AtMdLvl.Text", r.extra());
    }

    /** Met les fenetres de resultat a la suite de celles deja ouvertes (une par objet). */
    private void show(List<Result> rs) {
        for (Result r : rs) {
            if (result == null) result = r;
            else pending.add(r);
        }
    }

    /** Ateliers d'equipement et de construction : donne toutes les fabrications finies (sans clic). */
    private void autoCollect(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (atelier.timed()) return;
        for (int guard = 0; guard < QUEUE; guard++) {
            PlayerLevelData d = data(store, ref);
            if (d == null) return;
            long now = System.currentTimeMillis();
            List<AtelierJobs.Job> mine = AtelierJobs.of(AtelierJobs.parse(d.getAtelierJobs()), atelier);
            int i = -1;
            for (int k = 0; k < mine.size(); k++) if (mine.get(k).done(now)) { i = k; break; }
            if (i < 0) return;
            collect(ref, store, i);
        }
    }

    /**
     * Objets d'artisan fabriques avant le 2026-12-06 (rarete sans fond de case ni infobulle) : mis a jour dans le sac, la
     * barre d'action et l'armure a l'ouverture d'un atelier.
     */
    private void refreshCrafted(Store<EntityStore> store, Ref<EntityStore> ref) {
        Player player = store.getComponent(ref, Player.getComponentType());
        if (player == null) return;
        var inv = Inv.of(player);
        for (ItemContainer c : new ItemContainer[]{inv.getHotbar(), inv.getStorage(), inv.getBackpack(), inv.getArmor(), inv.getUtility()}) {
            if (c == null) continue;
            for (short s = 0; s < c.getCapacity(); s++) {
                ItemStack st = c.getItemStack(s);
                if (ItemStack.isEmpty(st)) continue;
                ItemStack up = CraftBonuses.refreshed(st);
                if (up != null) c.setItemStackForSlot(s, up);
            }
        }
    }

    // ------------------------------------------------------------------ fabrication

    private void craft(Ref<EntityStore> ref, Store<EntityStore> store) {
        AtelierRecipes.Entry e = selected != null ? AtelierRecipes.byId(selected) : null;
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerLevelData d = data(store, ref);
        if (e == null || player == null || d == null) return;
        if (!hasKey(d, tab)) { fail("Vous n'avez pas appris ce métier."); return; }
        int lvl = atelier.profession().level(d);
        if (e.level() > lvl) { fail("Il faut le niveau " + e.level() + " en " + atelier.profession().label() + "."); return; }
        int n = Math.max(1, qty);
        ItemContainer bag = Inv.of(player).getCombinedBackpackStorageHotbar();
        List<MaterialQuantity> need = materials(e, n);
        if (!bag.canRemoveMaterials(need)) { fail("Il vous manque des matériaux."); return; }
        long cost = cost(e, n);
        if (funds(player, d) < cost) { fail("L'artisan demande " + AtelierCost.format(cost) + " pour ce travail : vous n'avez pas assez."); return; }
        PlayerLevelData copy = (PlayerLevelData) d.clone();
        // 2026-12-06 : tous les ateliers passent par la file (barre de progression) ; seule la recuperation differe
        List<AtelierJobs.Job> all = AtelierJobs.parse(copy.getAtelierJobs());
        if (AtelierJobs.of(all, atelier).size() >= Profession.queueSlots(lvl)) {
            fail(atelier.timed() ? "Tous les emplacements de fabrication sont pris : récupérez un lot d'abord."
                    : bench ? "Votre établi est occupé : attendez la fin de la fabrication en cours."
                    : "L'artisan est déjà au travail : attendez la fin de la fabrication en cours.");
            return;
        }
        if (!pay(player, copy, cost)) { fail("Le paiement de l'artisan a échoué."); return; }
        if (!bag.removeMaterials(need).succeeded()) { refund(ref, store, copy, cost); return; }
        long now = System.currentTimeMillis();
        boolean first = copy.markFirstCraft(e.id());
        long ms = Math.max(1000L, (long) (Math.max(0f, e.seconds()) * n * 1000));
        all.add(new AtelierJobs.Job(atelier, e.id(), n, now, now + ms, first));
        copy.setAtelierJobs(AtelierJobs.write(all));
        store.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), copy);
        ok((atelier.timed() ? "Lot lancé : " : "Fabrication en cours : ") + itemName(e.output()) + " x" + n * e.outputQty()
                + ", prêt dans " + seconds(ms / 1000f) + (cost > 0 ? "  ·  payé " + AtelierCost.format(cost) : "") + ".");
        qty = 1;
    }

    /** Recupere le lot i de la file s'il est pret. */
    private void collect(Ref<EntityStore> ref, Store<EntityStore> store, int i) {
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerLevelData d = data(store, ref);
        if (player == null || d == null) return;
        List<AtelierJobs.Job> all = AtelierJobs.parse(d.getAtelierJobs());
        List<AtelierJobs.Job> mine = AtelierJobs.of(all, atelier);
        if (i < 0 || i >= mine.size()) return;
        AtelierJobs.Job j = mine.get(i);
        long now = System.currentTimeMillis();
        if (!j.done(now)) { fail("Pas encore prêt (" + seconds((j.end() - now) / 1000f) + " restant)."); return; }
        AtelierRecipes.Entry e = AtelierRecipes.byId(j.recipe());
        all.remove(j);
        PlayerLevelData copy = (PlayerLevelData) d.clone();
        copy.setAtelierJobs(AtelierJobs.write(all));
        if (e == null) {                                                              // recette disparue : lot perdu, sans planter
            store.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), copy);
            fail("Cette recette n'existe plus : le lot est perdu.");
            return;
        }
        int lvl = atelier.profession().level(d);
        int count = j.qty() * e.outputQty();
        int extra = CraftBonuses.isEquipment(e.output()) ? 0 : doubles(j.qty(), lvl) * e.outputQty();
        String note = "";
        int lotRarity = -1, more = 0, doubled = extra;
        if (CraftBonuses.isFood(atelier)) {                                            // cuisine, alchimie : rarete du lot = exemplaires en plus
            lotRarity = CraftBonuses.rollRarity(e.level(), lvl);
            more = (int) Math.floor(count * CraftBonuses.FOOD_BONUS[lotRarity] / 100.0);
            extra += more;
            note = "  ·  " + CraftBonuses.RARITY[lotRarity] + (more > 0 ? " (+" + more + " en plus)" : "");
        }
        Given g = give(ref, store, Inv.of(player).getCombinedBackpackStorageHotbar(), e.output(), count + extra, e.level(), lvl);
        int xp = e.xp() * j.qty() + (j.first() ? e.xp() / 2 : 0);
        int gained = addXp(copy, xp);
        store.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), copy);
        ok((atelier.timed() ? "Récupéré : " : "Fabriqué : ") + itemName(e.output()) + " x" + (count + extra) + note + g.note() + "  ·  +" + xp + " XP" + levelUp(gained)
                + (g.full() ? "  ·  sac plein : une partie est tombée au sol" : ""));
        show(result(e, g, count, doubled, lotRarity, more, lvl, 0, xp, gained));
    }

    /** Ajoute l'XP du metier de l'atelier ; renvoie le nombre de niveaux gagnes. */
    private int addXp(PlayerLevelData d, int xp) {
        String key = atelier.profession().name();
        int before = Profession.levelOf(d.getProfessionXp(key));
        d.setProfessionXp(key, d.getProfessionXp(key) + Math.max(0, xp));
        return Profession.levelOf(d.getProfessionXp(key)) - before;
    }

    private String levelUp(int gained) {
        return gained > 0 ? "  ·  " + atelier.profession().label() + " : niveau supérieur !" : "";
    }

    /** Resultat d'un don : sac plein, note courte (rarete) pour la fenetre, detail des bonus pour le chat (null : rien), pieces. */
    private record Given(boolean full, String note, String chat, List<Piece> pieces) {}

    /** Une piece d'equipement fabriquee : sa rarete et ses bonus. */
    private record Piece(int rarity, List<CraftBonuses.Bonus> bonuses) {}

    /**
     * Les fenetres « Fabrication terminee » d'une fabrication : une par piece d'equipement (sa rarete, ses bonus ; demande de
     * l'utilisateur 2026-12-06), une seule pour le reste.
     */
    private List<Result> result(AtelierRecipes.Entry e, Given g, int count, int doubled, int lotRarity, int more, int lvl, long cost,
                                int xp, int gained) {
        String extra = (gained > 0 ? atelier.profession().label() + " : niveau supérieur !" : "")
                + (g.full() ? (gained > 0 ? "  ·  " : "") + "Sac plein : une partie est tombée au sol" : "");
        if (!g.pieces().isEmpty()) {
            List<Result> out = new ArrayList<>();
            int total = g.pieces().size();
            for (int k = 0; k < total; k++) {
                Piece p = g.pieces().get(k);
                List<String[]> rows = new ArrayList<>();
                for (CraftBonuses.Bonus b : p.bonuses())
                    rows.add(new String[]{b.kind().label, CraftBonuses.range(b.kind(), e.level()), b.kind().format(b.value())});
                int nb = p.bonuses().size();
                out.add(new Result(e.output(), 1, p.rarity(), CraftBonuses.FLAVOR[p.rarity()],
                        nb == 0 ? "Aucun bonus" : nb + (nb > 1 ? " bonus obtenus" : " bonus obtenu"),
                        new String[]{"Bonus", "Possible", "Obtenu"}, rows, xp, extra, k + 1, total));
            }
            return out;
        }
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Fabriqué", "", "x" + count});
        if (doubled > 0) rows.add(new String[]{"Double fabrication", pct(Profession.doubleChance(lvl)) + " de chance", "+" + doubled});
        if (lotRarity >= 0)
            rows.add(new String[]{"Rareté du lot : " + CraftBonuses.RARITY[lotRarity], "+" + CraftBonuses.FOOD_BONUS[lotRarity] + " %", "+" + more});
        if (cost > 0) rows.add(new String[]{"Payé à l'artisan", "", AtelierCost.format(cost)});
        int total = count + doubled + more;
        return List.of(new Result(e.output(), total, lotRarity, lotRarity >= 0 ? CraftBonuses.FLAVOR[lotRarity] : "Le travail est fait.",
                "Résultat", new String[]{"Détail", "Chance / effet", "Obtenu"}, rows, xp, extra, 1, 1));
    }

    /** Nombre de fabrications doublees sur n (chance de la Maitrise). */
    private static int doubles(int n, int lvl) {
        float c = Profession.doubleChance(lvl) / 100f;
        int out = 0;
        for (int i = 0; i < n; i++) if (java.util.concurrent.ThreadLocalRandom.current().nextFloat() < c) out++;
        return out;
    }

    /**
     * Donne les objets ; ce qui ne rentre pas tombe aux pieds du joueur. Equipement : une rarete et ses bonus tires pour
     * chaque piece (CraftBonuses), ecrits sur l'objet.
     */
    private Given give(Ref<EntityStore> ref, Store<EntityStore> store, ItemContainer bag, String id, int n, int recipeLevel, int profLevel) {
        if (!CraftBonuses.isEquipment(id)) return new Given(!give(ref, store, bag, id, n), "", null, List.of());
        boolean full = false;
        int[] byRarity = new int[CraftBonuses.RARITY.length];
        StringBuilder chat = new StringBuilder();
        List<Piece> pieces = new ArrayList<>();
        String name = itemName(id);
        for (int i = 0; i < n; i++) {
            int r = CraftBonuses.rollRarity(recipeLevel, profLevel);
            List<CraftBonuses.Bonus> bonuses = CraftBonuses.rollBonuses(id, recipeLevel, r);
            pieces.add(new Piece(r, bonuses));
            byRarity[r]++;
            if (!put(ref, store, bag, CraftBonuses.stamp(new ItemStack(id, 1), r, bonuses))) full = true;
            if (chat.length() > 0) chat.append('\n');
            chat.append(name).append(" — ").append(CraftBonuses.describe(r, bonuses));
        }
        StringBuilder note = new StringBuilder();
        for (int r = byRarity.length - 1; r >= 0; r--) {
            if (byRarity[r] == 0) continue;
            note.append(note.length() == 0 ? "  ·  " : ", ").append(n > 1 ? byRarity[r] + " " : "").append(CraftBonuses.RARITY[r]);
        }
        return new Given(full, note.toString(), chat.toString(), pieces);
    }

    /** Range une pile ; false si une partie est tombee au sol. */
    private static boolean put(Ref<EntityStore> ref, Store<EntityStore> store, ItemContainer bag, ItemStack stack) {
        var res = bag.addItemStack(stack);
        ItemStack rest = res.getRemainder();
        if (rest == null || rest.isEmpty()) return true;
        TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
        var holder = t != null ? ItemComponent.generateItemDrop(store, rest, new org.joml.Vector3d(t.getPosition()), new Rotation3f(), 0, 0.2f, 0) : null;
        if (holder != null) store.addEntity(holder, AddReason.SPAWN);
        else EldaniorLogger.warn("[Ateliers] objet non range (sac plein) : " + rest.getItemId() + " x" + rest.getQuantity());
        return false;
    }

    /** Rembourse l'artisan sur le compte (materiaux introuvables apres paiement) et sauvegarde. */
    private void refund(Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData copy, long cost) {
        if (cost > 0) copy.addMoney(cost);
        store.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), copy);
        fail("Il vous manque des matériaux" + (cost > 0 ? " : l'artisan vous a rendu " + AtelierCost.format(cost) + " sur votre compte." : "."));
    }

    /** Argent disponible : pieces portees + compte en banque. */
    private static long funds(Player player, PlayerLevelData d) {
        return (player != null ? com.eldanior.system.shop.CoinWallet.value(player) : 0) + (d != null ? d.getMoney() : 0);
    }

    /** Paie l'artisan (pieces puis banque, d modifie sur place). */
    private static boolean pay(Player player, PlayerLevelData d, long cost) {
        return cost <= 0 || com.eldanior.system.quest.chapitres.Primes.payWithBank(player, d, cost);
    }

    /** Donne les objets ; ce qui ne rentre pas tombe aux pieds du joueur. false si le sac etait plein. */
    private static boolean give(Ref<EntityStore> ref, Store<EntityStore> store, ItemContainer bag, String id, int n) {
        Item item = Item.getAssetMap().getAsset(id);
        int max = Math.max(1, item != null ? item.getMaxStack() : 1);
        boolean ok = true;
        while (n > 0) {
            int q = Math.min(n, max);
            var res = bag.addItemStack(new ItemStack(id, q));
            ItemStack rest = res.getRemainder();
            if (rest != null && !rest.isEmpty()) {
                ok = false;
                TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
                var holder = t != null ? ItemComponent.generateItemDrop(store, rest, new org.joml.Vector3d(t.getPosition()), new Rotation3f(), 0, 0.2f, 0) : null;
                if (holder != null) store.addEntity(holder, AddReason.SPAWN);
                else EldaniorLogger.warn("[Ateliers] objet non range (sac plein) : " + id + " x" + rest.getQuantity());
            }
            n -= q;
        }
        return ok;
    }

    private void ok(String m) { message = m; messageColor = OK; }

    private void fail(String m) { message = m; messageColor = KO; }

    /** Combien de fois la recette peut etre faite avec le sac. */
    private static int craftable(Player player, AtelierRecipes.Entry e) {
        ItemContainer bag = Inv.of(player).getCombinedBackpackStorageHotbar();
        int best = MAX_QTY;
        for (MaterialQuantity m : e.inputs()) {
            if (m == null) continue;
            best = Math.min(best, count(bag, m) / Math.max(1, m.getQuantity()));
        }
        return Math.max(0, best);
    }

    private static List<MaterialQuantity> materials(AtelierRecipes.Entry e, int n) {
        List<MaterialQuantity> out = new ArrayList<>();
        for (MaterialQuantity m : e.inputs())
            if (m != null) out.add(new MaterialQuantity(m.getItemId(), m.getResourceTypeId(), null, Math.max(1, m.getQuantity()) * n, null));
        return out;
    }

    /** Quantite d'un materiau dans le sac (objet, ou type de ressource : Fuel, Meats...). */
    private static int count(ItemContainer bag, MaterialQuantity m) {
        int n = 0;
        for (short s = 0; s < bag.getCapacity(); s++) {
            ItemStack st = bag.getItemStack(s);
            if (st == null || st.isEmpty()) continue;
            if (m.getItemId() != null) {
                if (m.getItemId().equals(st.getItemId())) n += st.getQuantity();
            } else if (m.getResourceTypeId() != null) {
                Item it = st.getItem();
                ItemResourceType[] rts = it != null ? it.getResourceTypes() : null;
                if (rts != null) for (ItemResourceType rt : rts)
                    if (rt != null && m.getResourceTypeId().equals(rt.id)) n += st.getQuantity() * Math.max(1, rt.quantity);
            }
        }
        return n;
    }

    private static boolean hasResource(String itemId, Set<String> resources) {
        if (resources.isEmpty()) return false;
        Item it = Item.getAssetMap().getAsset(itemId);
        ItemResourceType[] rts = it != null ? it.getResourceTypes() : null;
        if (rts != null) for (ItemResourceType rt : rts) if (rt != null && resources.contains(rt.id)) return true;
        return false;
    }

    /** Objet qui represente un type de ressource (premier objet du jeu qui en fait partie), mis en cache. */
    private static final Map<String, String> RESOURCE_ICON = new HashMap<>();

    private static String iconOf(MaterialQuantity m) {
        if (m.getItemId() != null) return m.getItemId();
        String rt = m.getResourceTypeId();
        if (rt == null) return "Ingredient_Stick";
        synchronized (RESOURCE_ICON) {
            return RESOURCE_ICON.computeIfAbsent(rt, k -> {
                for (Item it : Item.getAssetMap().getAssetMap().values()) {
                    ItemResourceType[] rts = it.getResourceTypes();
                    if (rts != null) for (ItemResourceType r : rts) if (r != null && k.equals(r.id)) return it.getId();
                }
                return "Ingredient_Stick";
            });
        }
    }

    /** Noms francais des types de ressource des recettes du jeu. */
    private static final Map<String, String> RESOURCE_NAMES = Map.ofEntries(
            Map.entry("Fuel", "Combustible"), Map.entry("Meats", "Viande (au choix)"), Map.entry("Fruits", "Fruits (au choix)"),
            Map.entry("Vegetables", "Légumes (au choix)"), Map.entry("Mushrooms", "Champignons (au choix)"),
            Map.entry("Flowers", "Fleurs (au choix)"), Map.entry("Fish", "Poisson (au choix)"), Map.entry("Fish_Uncommon", "Poisson peu commun"),
            Map.entry("Fish_Rare", "Poisson rare"), Map.entry("Fish_Epic", "Poisson épique"), Map.entry("Fish_Legendary", "Poisson légendaire"),
            Map.entry("Sands", "Sable"), Map.entry("Wood_Trunk", "Bûches (au choix)"), Map.entry("Wood_Logs", "Bûches (au choix)"));

    private String nameOf(MaterialQuantity m) {
        if (m.getItemId() != null) return itemName(m.getItemId());
        String rt = m.getResourceTypeId();
        return rt == null ? "?" : RESOURCE_NAMES.getOrDefault(rt, rt.replace('_', ' '));
    }

    /** Nom traduit d'un objet dans la langue du joueur (repli : anglais, puis identifiant). */
    private String itemName(String id) {
        Item it = Item.getAssetMap().getAsset(id);
        if (it == null) return id;
        String key = it.getTranslationKey();
        try {
            com.hypixel.hytale.server.core.modules.i18n.I18nModule i18n = com.hypixel.hytale.server.core.modules.i18n.I18nModule.get();
            String lang = playerRef.getLanguage();
            String name = lang != null ? i18n.getMessage(lang, key) : null;
            if (name == null || name.isEmpty() || name.equals(key)) name = i18n.getMessage("en-US", key);
            if (name != null && !name.isEmpty() && !name.equals(key)) return name;
        } catch (Exception ignored) { }
        return id.replace('_', ' ');
    }

    /** « 40 s », « 2 min 30 s », « 1 h 05 ». */
    static String seconds(float s) {
        long t = Math.max(0, Math.round(s));
        if (t < 60) return t + " s";
        if (t < 3600) return t / 60 + " min" + (t % 60 > 0 ? " " + t % 60 + " s" : "");
        return t / 3600 + " h " + String.format("%02d", (t % 3600) / 60);
    }

    // ------------------------------------------------------------------ evenements recus

    public static class AtEventData {
        public static final BuilderCodec<AtEventData> CODEC = BuilderCodec.builder(AtEventData.class, AtEventData::new)
                .append(new KeyedCodec<>("Action", Codec.STRING), (d, v) -> d.action = v, d -> d.action).add()
                .append(new KeyedCodec<>("Index", Codec.STRING), (d, v) -> d.index = v, d -> d.index).add()
                .append(new KeyedCodec<>(SEARCH_KEY, Codec.STRING), (d, v) -> d.search = v, d -> d.search).add()
                .build();
        public String action, index, search;
    }
}
