package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.classes.ClassManager;
import com.eldanior.system.classes.models.ClassModel;
import com.eldanior.system.classes.talents.TalentCatalog;
import com.eldanior.system.classes.talents.TalentEffect;
import com.eldanior.system.classes.talents.TalentNode;
import com.eldanior.system.classes.talents.TalentTree;
import com.eldanior.system.classes.talents.Talents;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.ui.Anchor;
import com.hypixel.hytale.server.core.ui.Value;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/**
 * Arbre de talents (v5, 2026-12-08, maquette « 1a » de l'utilisateur : « rendre la progression lisible ») :
 * <ul>
 *   <li>onglet Classes : carte de droite = grande icone d'arbre #TlOpen et resume (#TlCard*, {@link #fill}) ;</li>
 *   <li>fenetre plein ecran #TlModal (bloc >>> ArbreTalents de scripts/system/gen_pages_ui.py) : medaillon de la classe au
 *   centre, 4 branches (0 haut, 1 droite, 2 bas, 3 gauche) de 14 talents sur 7 paliers (TOPO de scripts/classes/talents.py).</li>
 * </ul>
 * Etat d'un talent : rang maximal / en cours (arc de progression) / disponible (palier ouvert et chemin ouvert) / ferme.
 * Un anneau par palier (ouvert = or plein, prochain = vert en pointilles, ferme = pointilles gris) avec son etiquette ;
 * epines et barres transversales or / neutre / sombre ; en-tete avec la barre des points et la phrase d'aide ; info-bulle
 * au survol. Seul l'affichage a change : regles (seuils, chemins, couts) dans {@link Talents}.
 */
public final class TalentsView {

    private TalentsView() {}

    // couleurs de la maquette (jamais d'alpha par ui.set : X rouge) ; GOLD_LINK = rgba(227,173,69,.75) sur le fond #090b15
    private static final String GOLD = "#e3ad45", GOLD_LINK = "#ad8539", NEUTRAL = "#3a4058", SHUT = "#232637",
            CREAM = "#eadfc4", GREEN_TXT = "#7fe0a6", GREY = "#5c6280", TRACK = "#343a52", LOCKED_TXT = "#c99a9a";
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX"};
    /** Effet joue sur l'anneau d'un palier qui vient de s'ouvrir (scripts/system/gen_ui_fx.py). */
    private static final String FLASH = "Fx/TlFlash.ui";

    private enum State { MAX, LEARNED, AVAILABLE, LOCKED }

    private static State state(PlayerLevelData data, TalentTree tree, TalentNode n) {
        int r = Talents.rank(data, n);
        if (r >= n.maxRank()) return State.MAX;
        if (r > 0) return State.LEARNED;
        // « disponible » = le clic peut marcher (palier ouvert ET chemin ouvert) ; sinon ferme
        return Talents.tierOpen(data, tree, n.tier()) && Talents.pathOpen(data, tree, n) ? State.AVAILABLE : State.LOCKED;
    }

    /** Premier palier dont le seuil n'est pas atteint ; -1 si tous sont ouverts. */
    private static int nextTier(int spent) {
        for (int t = 0; t < TalentCatalog.TIERS; t++) if (spent < TalentCatalog.TIER_REQ[t]) return t;
        return -1;
    }

    /** Nombre de paliers ouverts (pour l'eclair d'un palier qui s'ouvre). */
    public static int openTiers(PlayerLevelData data) {
        if (data == null) return 0;
        TalentTree tree = Talents.tree(ClassManager.get(data.getPlayerClassId()));
        if (tree == null) return 0;
        int t = nextTier(Talents.spent(data, tree));
        return t < 0 ? TalentCatalog.TIERS : t;
    }

    private static String plural(int n, String word) {
        return n + " " + word + (n > 1 ? "s" : "");
    }

    /** Remplit la carte de l'onglet Classes et la fenetre de l'arbre (meme si elle est fermee) pour la classe du joueur. */
    public static void fill(UICommandBuilder ui, PlayerLevelData data, ClassModel model) {
        TalentTree tree = Talents.tree(model);
        boolean has = tree != null;
        ui.set("#TlGrid.Visible", has);
        ui.set("#TlHeadCard.Visible", has);
        ui.set("#TlLegend.Visible", has);
        ui.set("#TlNone.Visible", !has);
        ui.set("#TlReset.Visible", has && Talents.spent(data, tree) > 0);
        ui.set("#TlCardRows.Visible", has);
        if (!has) {
            String none = model == null ? "Choisissez une classe à la Statue des Classes pour ouvrir son arbre de talents."
                    : "La classe " + model.getDisplayName() + " n'a pas d'arbre de talents.";
            ui.set("#TlTitle.Text", "Arbre de talents");
            ui.set("#TlSub.Text", "");
            ui.set("#TlNone.Text", none);
            ui.set("#TlCardTitle.Text", "Arbre de talents");
            ui.set("#TlCardPoints.Text", model == null ? "Choisissez d'abord une classe" : "Pas d'arbre pour cette classe");
            ui.set("#TlHover.Visible", false);
            return;
        }
        int spent = Talents.spent(data, tree), avail = Talents.available(data, tree), earned = Talents.earned(data);
        int[] req = TalentCatalog.TIER_REQ;
        int top = req[TalentCatalog.TIERS - 1];
        int next = nextTier(spent);
        String className = model != null ? model.getDisplayName() : "";

        // ---- en-tete : titre, sous-titre, points, barre 0 -> dernier seuil, graduations, phrase d'aide
        ui.set("#TlTitle.Text", tree.title());
        ui.set("#TlSub.Text", (className.isEmpty() ? "" : className + "  ·  ") + "niveau " + data.getLevel()
                + "  ·  1 point tous les " + TalentCatalog.LEVELS_PER_POINT + " niveaux");
        ui.set("#TlSpent.Text", String.valueOf(spent));
        ui.set("#TlSpentOf.Text", "/ " + earned + " points dépensés");
        ui.set("#TlAvailBox.Visible", avail > 0);
        ui.set("#TlAvail.Text", avail + " à placer");
        ui.set("#TlBarGold.Value", top > 0 ? Math.min(1f, (float) spent / top) : 0f);
        ui.set("#TlBarHatch.Value", top > 0 ? Math.min(1f, (float) (spent + avail) / top) : 0f);
        for (int t = 0; t < TalentCatalog.TIERS; t++) {
            String c = spent >= req[t] ? GOLD : t == next ? GREEN_TXT : GREY;
            ui.set("#TlTick" + t + ".Background", c);
            ui.set("#TlTickLbl" + t + ".Style.TextColor", c);
        }
        ui.set("#TlHint.Text", hint(spent, avail, next));

        // ---- medaillon : arc = points depenses / points gagnes
        ui.set("#TlClassName.Text", familyName(tree));
        ui.set("#TlClassSub.Text", className);
        ui.set("#TlClassPts.Text", spent + " / " + earned);
        ui.set("#TlMedArc.Value", earned > 0 ? Math.min(1f, (float) spent / earned) : 0f);

        // ---- anneaux des paliers et leurs etiquettes
        for (int t = 0; t < TalentCatalog.TIERS; t++) {
            boolean open = spent >= req[t];
            ui.set("#TlRgO" + t + ".Visible", open);
            ui.set("#TlRgN" + t + ".Visible", t == next);
            ui.set("#TlRgC" + t + ".Visible", !open && t != next);
            String txt, col;
            boolean check = false;
            if (open && t == 0) { txt = ROMAN[t] + " · ouvert"; col = GOLD; }
            else if (open) { txt = ROMAN[t] + " · " + req[t] + " pts"; col = GOLD; check = true; }
            else if (t == next) { txt = ROMAN[t] + " · " + req[t] + " pts · encore " + (req[t] - spent); col = GREEN_TXT; }
            else { txt = ROMAN[t] + " · " + req[t] + " pts"; col = GREY; }
            ui.set("#TlTagTxt" + t + ".Text", txt);
            ui.set("#TlTagTxt" + t + ".Style.TextColor", col);
            ui.set("#TlTagChk" + t + ".Visible", check);
            int w = (int) Math.ceil(txt.length() * 6.6) + 18 + (check ? 14 : 0);  // pastille a la taille du texte
            anchor(ui, "#TlTag" + t, TalentLayout.TAG_X[t], TalentLayout.TAG_Y[t] - 13, w, 20);
        }

        // ---- branches : talents, epines, barres transversales, etiquettes ; resume de la carte de l'onglet Classes
        ui.set("#TlCardTitle.Text", tree.title());
        String pts = avail + (avail > 1 ? " points disponibles" : " point disponible");
        ui.set("#TlCardPoints.Text", pts + "  ·  " + spent + " / " + earned + " dépensés");
        ui.set("#TlCardPoints.Style.TextColor", avail > 0 ? "#8fe0a0" : "#9aa4b8");
        for (int b = 0; b < TalentCatalog.BRANCHES; b++) {
            int inBranch = 0, branchMax = 0, reached = -1;
            boolean[] tierRanked = new boolean[TalentCatalog.TIERS];
            for (int k = 0; k < TalentCatalog.PER_BRANCH; k++) {
                TalentNode n = tree.at(b, k);
                if (n == null) continue;
                int r = Talents.rank(data, n);
                inBranch += r;
                branchMax += n.maxRank();
                if (r > 0) { tierRanked[n.tier()] = true; reached = Math.max(reached, n.tier()); }
                node(ui, data, tree, n, b, k);
            }
            for (int t = 0; t < TalentCatalog.TIERS; t++) {
                boolean open = spent >= req[t];
                ui.set("#TlSp" + b + t + ".Background", t <= reached ? GOLD_LINK : open ? NEUTRAL : SHUT);
                if (TalentLayout.HAS_CROSS[t])
                    ui.set("#TlX" + b + t + ".Background", tierRanked[t] ? GOLD_LINK : open ? NEUTRAL : SHUT);
                ui.set("#TlSeg" + b + t + ".Background", t <= reached ? GOLD : open ? NEUTRAL : SHUT);
            }
            String bname = tree.branches()[b];
            ui.set("#TlBranch" + b + ".Text", bname);
            ui.set("#TlBranchPts" + b + ".Text", plural(inBranch, "point") + "  ·  "
                    + (reached >= 0 ? "palier " + ROMAN[reached] + " atteint" : "aucun palier"));
            // resume de la carte (onglet Classes)
            TalentNode ult = tree.at(b, TalentCatalog.PER_BRANCH - 1);
            ui.set("#TlCardBar" + b + ".Value", branchMax > 0 ? (float) inBranch / branchMax : 0f);
            ui.set("#TlCardBranch" + b + ".Text", bname);
            if (ult != null) ui.set("#TlCardIcon" + b + ".ItemId", ult.icon());
            ui.set("#TlCardBranchPts" + b + ".Text", plural(inBranch, "point"));
            ui.set("#TlCardBranchPts" + b + ".Style.TextColor", inBranch > 0 ? "#f2c45e" : "#8a94a8");
        }
    }

    /** Un talent : disque de l'etat, arc de progression, icone, voile, pastille verte, badge du rang. */
    private static void node(UICommandBuilder ui, PlayerLevelData data, TalentTree tree, TalentNode n, int b, int k) {
        String id = "" + b + k;
        int r = Talents.rank(data, n);
        State s = state(data, tree, n);
        ui.set("#TlIcon" + id + ".ItemId", n.icon());
        ui.set("#TlGlow" + id + ".Visible", s == State.MAX);
        ui.set("#TlSMax" + id + ".Visible", s == State.MAX);
        ui.set("#TlSLrn" + id + ".Visible", s == State.LEARNED);
        ui.set("#TlSAvl" + id + ".Visible", s == State.AVAILABLE);
        ui.set("#TlSLck" + id + ".Visible", s == State.LOCKED);
        ui.set("#TlArc" + id + ".Visible", s == State.LEARNED);
        if (s == State.LEARNED) ui.set("#TlArc" + id + ".Value", (float) r / n.maxRank());
        ui.set("#TlVeil" + id + ".Visible", s == State.LOCKED);
        ui.set("#TlDot" + id + ".Visible", s == State.LEARNED);              // « rang supplementaire possible »
        ui.set("#TlBadge" + id + ".Visible", s != State.LOCKED);
        ui.set("#TlPillG" + id + ".Visible", s == State.MAX);
        ui.set("#TlPillC" + id + ".Visible", s == State.LEARNED);
        ui.set("#TlPillV" + id + ".Visible", s == State.AVAILABLE);
        ui.set("#TlRank" + id + ".Text", r + "/" + n.maxRank());
        ui.set("#TlRank" + id + ".Style.TextColor", s == State.MAX ? GOLD : s == State.LEARNED ? CREAM : GREEN_TXT);
    }

    /** Phrase d'aide sous la barre : comment ouvrir le prochain palier. */
    private static String hint(int spent, int avail, int next) {
        if (next < 0)
            return avail > 0 ? "Tous les paliers sont ouverts : " + plural(avail, "point") + " à placer."
                    : "Tous les paliers sont ouverts.";
        int target = TalentCatalog.TIER_REQ[next], need = target - spent;
        if (avail >= need) {
            String place = avail == need ? (need > 1 ? "Placez les " + need + " points restants" : "Placez le dernier point")
                    : "Placez " + plural(need, "point");
            return place + " pour atteindre " + target + " et ouvrir le palier " + ROMAN[next] + ".";
        }
        return "Encore " + plural(need - avail, "point") + " à gagner pour le palier " + ROMAN[next] + ".";
    }

    /** Nom de la famille pour le medaillon (« Guerrier ») : le titre de l'arbre sans « Arbre du / de l' ». */
    private static String familyName(TalentTree tree) {
        String t = tree.title();
        for (String p : new String[]{"Arbre du ", "Arbre de la ", "Arbre de l'", "Arbre des ", "Arbre de "})
            if (t.startsWith(p)) return t.substring(p.length());
        String f = tree.family();
        return f.isEmpty() ? t : Character.toUpperCase(f.charAt(0)) + f.substring(1);
    }

    /** Ouvre (true) ou ferme la fenetre plein ecran de l'arbre ; a l'ouverture, la fiche d'une competence se ferme. */
    public static void show(UICommandBuilder ui, boolean open) {
        ui.set("#TlModal.Visible", open);
        ui.set("#TlHover.Visible", false);
        if (open) ui.set("#SkHover.Visible", false);
    }

    private static void anchor(UICommandBuilder ui, String id, int left, int top, int w, int h) {
        Anchor a = new Anchor();
        a.setLeft(Value.of(left));
        a.setTop(Value.of(top));
        a.setWidth(Value.of(w));
        a.setHeight(Value.of(h));
        ui.setObject(id + ".Anchor", a);
    }

    /**
     * Eclair dore sur l'anneau d'un palier qui vient de s'ouvrir (avant = nombre de paliers ouverts avant le clic). L'effet
     * est un cercle lumineux dans son cadre (rayon 0,8) etire sur la boite de l'ellipse.
     */
    public static void flashIfOpened(UICommandBuilder ui, PlayerLevelData data, int before) {
        int after = openTiers(data);
        if (after <= before || after <= 0) return;
        int t = after - 1;
        int hw = Math.round(TalentLayout.DH[t] / 0.8f), hh = Math.round(TalentLayout.DV[t] / 0.8f);
        anchor(ui, "#TlFlash", TalentLayout.CX - hw, TalentLayout.CY - hh, 2 * hw, 2 * hh);
        com.eldanior.system.gui.UiFx.play(ui, "#TlFlash", FLASH);
    }

    // estimation de la hauteur des lignes de l'info-bulle (police 13 ; volontairement large, cf. ClassesView.lines)
    private static final int TIP_LINE = 18;

    /** Info-bulle d'un talent (#TlHover) ; n == null = fermee. */
    public static void info(UICommandBuilder ui, TalentTree tree, PlayerLevelData data, TalentNode n) {
        if (n == null || tree == null) {
            ui.set("#TlHover.Visible", false);
            return;
        }
        int r = Talents.rank(data, n), max = n.maxRank();
        int spent = Talents.spent(data, tree), avail = Talents.available(data, tree);
        ui.set("#TlInfoName.Text", n.name());
        ui.set("#TlInfoKind.Text", tree.branches()[n.branch()] + "  ·  palier " + ROMAN[Math.min(ROMAN.length - 1, n.tier())]
                + (n.ultimate() ? "  ·  ultime" : ""));
        ui.set("#TlInfoRank.Text", "Rang " + r + " / " + max);
        for (int p = 0; p < 5; p++) {
            ui.set("#TlPip" + p + ".Visible", p < max);
            if (p < max) ui.set("#TlPip" + p + ".Background", p < r ? GOLD : TRACK);
        }

        // effet actuel et rang suivant (un passif : son vrai effet, au rang qu'il aura)
        String cur, nxt;
        if (n.effect() == TalentEffect.PASSIVE) {
            var p = com.eldanior.system.skills.skillsInteraction.PassiveSkill.fromName(n.passive());
            int per = Math.max(1, Math.round(n.perRank()));
            if (p != null) {
                int pr = data.getPassiveRank(p);
                cur = r > 0 ? "Actuel : " + p.getDisplayName() + " rang " + pr + " · " + p.getDescription(pr) : null;
                nxt = r < max ? "Rang suivant : " + p.getDisplayName() + " rang " + p.clamp(pr + per) + " · "
                        + p.getDescription(p.clamp(pr + per)) : null;
            } else {
                cur = r > 0 ? "Actuel : " + Talents.current(n, r) : null;
                nxt = r < max ? "Rang suivant : " + Talents.current(n, r + 1) : null;
            }
        } else {
            cur = r > 0 ? "Actuel : " + Talents.current(n, r) : null;
            nxt = r < max ? "Rang suivant : " + Talents.current(n, r + 1) : null;
        }
        if (cur == null) cur = n.desc() + ".";                                  // rien d'appris : ce que fait le talent
        ui.set("#TlInfoCur.Text", cur);
        ui.set("#TlInfoNext.Visible", nxt != null);
        if (nxt != null) ui.set("#TlInfoNext.Text", nxt);

        String st, col;
        if (r >= max) { st = "Rang maximal atteint"; col = GOLD; }
        else if (!Talents.tierOpen(data, tree, n.tier())) {
            int req = TalentCatalog.TIER_REQ[n.tier()];
            st = "Palier " + ROMAN[n.tier()] + " fermé · " + req + " points dépensés requis (encore " + (req - spent) + ")";
            col = LOCKED_TXT;
        } else if (!Talents.pathOpen(data, tree, n)) { st = Talents.pathHint(tree, n); col = LOCKED_TXT; }
        else if (avail <= 0) {
            st = "Aucun point à placer · prochain point au niveau "
                    + ((data.getLevel() / TalentCatalog.LEVELS_PER_POINT + 1) * TalentCatalog.LEVELS_PER_POINT);
            col = LOCKED_TXT;
        } else { st = "Clic : +1 rang · coûte 1 point"; col = GREEN_TXT; }
        ui.set("#TlInfoState.Text", st);
        ui.set("#TlInfoState.Style.TextColor", col);

        // hauteur : marges 10 + 10, nom 24, branche 16, rang 8 + 18, lignes, filet 10 + 1, statut 8 + lignes, marge 6
        int textW = TalentLayout.HOVER_TALENT_W - 28;
        int lines = ClassesView.lines(cur, textW) + (nxt != null ? ClassesView.lines(nxt, textW) : 0) + ClassesView.lines(st, textW);
        int h = 20 + 24 + 16 + 26 + 8 + (nxt != null ? 2 : 0) + 11 + 8 + 6 + lines * TIP_LINE;
        place(ui, n.branch(), indexOf(tree, n), h);
    }

    private static int indexOf(TalentTree tree, TalentNode n) {
        for (int k = 0; k < TalentCatalog.PER_BRANCH; k++) if (tree.at(n.branch(), k) == n) return k;
        return 0;
    }

    /**
     * Info-bulle a droite du talent, ou a gauche s'il est a plus de 150 u a droite du centre ; jamais sur le talent (elle
     * prendrait la souris et le survol clignoterait) ; remontee si elle depasse en bas, bornee a la scene.
     */
    private static void place(UICommandBuilder ui, int b, int k, int h) {
        int w = TalentLayout.HOVER_TALENT_W, pad = TalentLayout.TIP_PAD, gap = 12, half = TalentLayout.NODE / 2;
        int cx = TalentLayout.X[b][k], cy = TalentLayout.Y[b][k];
        int x = cx > TalentLayout.CX + 150 ? cx - half - gap - w : cx + half + gap;
        int y = cy - 30;
        y = Math.max(12, Math.min(TalentLayout.STAGE_H - 12 - h, y));
        x = Math.max(12, Math.min(TalentLayout.STAGE_W - 12 - w, x));
        ui.set("#TlHover.Visible", true);
        anchor(ui, "#TlHover", x - pad, y - pad, w + 2 * pad, h + 2 * pad);
    }

    /** Talent sous la souris (branche b, place k), pour l'info-bulle ; b &lt; 0 = fermee. */
    public static void hover(UICommandBuilder ui, PlayerLevelData data, int b, int k) {
        TalentTree tree = Talents.tree(ClassManager.get(data.getPlayerClassId()));
        if (tree == null) return;
        info(ui, tree, data, b >= 0 ? tree.at(b, k) : null);
    }

    /** Clic : un rang de plus (stats recalculees) ; renvoie le message a afficher, null si c'est fait. */
    public static String learn(Ref<EntityStore> ref, Store<EntityStore> store, int b, int k) {
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (data == null) return null;
        ClassModel model = ClassManager.get(data.getPlayerClassId());
        TalentTree tree = Talents.tree(model);
        TalentNode n = tree != null ? tree.at(b, k) : null;
        if (n == null) return "Votre classe n'a pas d'arbre de talents.";
        PlayerLevelData copy = (PlayerLevelData) data.clone();
        String err = Talents.learn(copy, model, n.id());
        if (err != null) return err;
        apply(ref, store, copy);
        return null;
    }

    /** « Reinitialiser » : tous les points de l'arbre reviennent. */
    public static boolean reset(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (data == null) return false;
        PlayerLevelData copy = (PlayerLevelData) data.clone();
        if (!Talents.reset(copy, ClassManager.get(copy.getPlayerClassId()))) return false;
        apply(ref, store, copy);
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr != null) pr.sendMessage(com.hypixel.hytale.server.core.Message.raw("Arbre de talents réinitialisé : vos points sont rendus."));
        return true;
    }

    private static void apply(Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData copy) {
        store.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), copy);
        com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(ref, store, copy);
    }
}
