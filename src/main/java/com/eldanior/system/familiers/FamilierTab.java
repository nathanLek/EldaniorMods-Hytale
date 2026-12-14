package com.eldanior.system.familiers;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.familiers.Espece.Age;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Onglet « Familier » du menu Systeme (2026-12-07, demande de l'utilisateur : « la fenetre de familier je la veux dans le
 * system avec un design un peu comme la boutique »). Remplace la fenetre FamilierPage pour son propre familier (elle ne
 * sert plus qu'aux administrateurs, sur l'oeuf d'un autre joueur). Mise en page : scripts/system/gen_familier_ui.py (ids #Fm*).
 *
 * Barre du haut : rarete, element, ou il est, bouton d'appel (Invoquer / Renvoyer au nid / Descendre). Vitrine : modele 3D
 * de la bete (Espece.portrait, plus petit jeune), badge, nom, description, barres (vie, XP, croissance), quatre
 * caracteristiques, Nourrir / Faire evoluer / Relacher (deux clics). Fiche : competence, prochaine evolution, monture et
 * vol, nourriture. Outils d'administration pour les admins. Rafraichi en direct (vie, croissance) par SystemScreen.startLive.
 */
public final class FamilierTab {

    private FamilierTab() {}

    public static final int CARDS = 4, STATS = 4;                         // = gen_familier_ui.py
    private static final String[] ADMIN = {"Hatch", "Age", "Elem", "Skill", "Heal", "LvlDown", "LvlUp", "LvlMax", "Malus"};
    private static final float[] AGE_SCALE = {0.72f, 0.86f, 1f};          // modele plus petit jeune, adolescent

    /** Etat de l'onglet par joueur : message affiche, confirmation de « Relacher », cle du dernier rafraichissement. */
    private static final class State {
        String message = "";
        boolean confirmRelease;
        String liveKey = "";
        /** Apercu 3D deja envoye a la page (objet@echelle, "none") ; null = inconnu, a recreer (reset). */
        String model;
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    private static State state(PlayerRef pr) {
        return STATES.computeIfAbsent(pr.getUuid(), k -> new State());
    }

    /** Liaisons des boutons (SystemScreen.build). */
    public static void bind(UIEventBuilder events) {
        for (String[] b : new String[][]{{"#FmCall", "fm_call"}, {"#FmFeed", "fm_feed"}, {"#FmEvolve", "fm_evolve"},
                {"#FmRelease", "fm_release"}})
            events.addEventBinding(CustomUIEventBindingType.Activating, b[0], EventData.of("Action", b[1]), false);
        for (String a : ADMIN)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#FmAdm" + a, EventData.of("Action", "fm_adm_" + a), false);
    }

    /** Ouverture de l'onglet : message et confirmation remis a zero. */
    public static void reset(PlayerRef pr) {
        if (pr == null) return;
        State s = state(pr);
        s.message = "";
        s.confirmRelease = false;
        s.model = null;
    }

    // ================================================================ gestes

    public static void handle(String action, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr == null) return;
        State s = state(pr);
        UUID owner = pr.getUuid();
        Familier f = FamilierManager.of(owner);
        boolean admin = FamilierManager.isAdmin(owner);
        World world = store.getExternalData().getWorld();
        String a = action.substring("fm_".length());
        if (!a.equals("release")) s.confirmRelease = false;
        try {
            if (a.startsWith("adm_")) {
                if (!admin) return;
                s.message = switch (a.substring(4)) {
                    case "Hatch" -> FamilierManager.hatchNow(owner) ? "Éclosion dans un instant." : "Pas d'œuf en incubation.";
                    case "Age" -> FamilierManager.cycleAge(owner);
                    case "Elem" -> FamilierManager.cycleElement(owner);
                    case "Skill" -> FamilierManager.evolve(owner, true);
                    case "Heal" -> FamilierManager.healPet(owner, world);
                    case "LvlDown" -> FamilierManager.addLevels(owner, -10);
                    case "LvlUp" -> FamilierManager.addLevels(owner, 10);
                    case "LvlMax" -> FamilierManager.addLevels(owner, Integer.MAX_VALUE);
                    case "Malus" -> FamilierManager.clearMalus(owner) ? "Malus de deuil retiré." : "Aucun malus.";
                    default -> s.message;
                };
                return;
            }
            if (f == null) { s.message = "Vous n'avez pas de familier."; return; }
            switch (a) {
                case "call" -> {
                    if (f.riderFlying) { FamilierManager.toggleCall(pr, world); s.message = "Vous descendez de son dos."; }
                    else s.message = FamilierManager.isOut(f) ? FamilierManager.sendHome(f, world) : FamilierManager.summon(f);
                }
                case "feed" -> s.message = FamilierManager.feed(owner, store.getComponent(ref, Player.getComponentType()), world);
                case "evolve" -> s.message = FamilierManager.evolve(owner, false);
                case "release" -> {
                    if (!s.confirmRelease) {
                        s.confirmRelease = true;
                        s.message = "Relâcher " + f.name + " rompt votre lien pour toujours (sans malus). Cliquez encore pour confirmer.";
                    } else {
                        s.confirmRelease = false;
                        String name = f.name;
                        FamilierManager.release(owner);
                        s.message = name + " retourne à la vie sauvage. Son œuf reste au sol, sans maître.";
                    }
                }
                default -> { }
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Familiers] onglet " + action, e);
        }
    }

    // ================================================================ affichage

    /**
     * Apercu 3D de la vitrine (cree a la demande, voir gui/Previews). La boucle en direct rappelle populate souvent :
     * l'apercu n'est recree que si l'objet ou son echelle change. Vrai s'il est affiche.
     */
    private static boolean vitrine(UICommandBuilder ui, State st, String itemId, float scale) {
        boolean ok = itemId != null && com.eldanior.system.gui.GridSlots.canPreview(itemId);
        String key = ok ? itemId + "@" + scale : "none";
        if (key.equals(st.model)) return ok;
        st.model = key;
        if (ok) com.eldanior.system.gui.Previews.item(ui, "#FmModel", itemId, scale);
        else com.eldanior.system.gui.Previews.hide(ui, "#FmModel");
        return ok;
    }

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr == null) return;
        State st = state(pr);
        long now = System.currentTimeMillis();
        UUID owner = pr.getUuid();
        Familier f = FamilierManager.of(owner);
        boolean admin = FamilierManager.isAdmin(owner);
        World world = store.getExternalData().getWorld();
        ui.set("#FmAdmin.Visible", admin);
        ui.set("#FmMsg.Text", st.message);
        st.liveKey = liveKey(f, world, now);

        if (f == null) {                                                    // pas de compagnon
            vitrine(ui, st, null, 1f);
            ui.set("#FmNone.Visible", true);
            ui.set("#FmAgeTag.Visible", false);
            ui.set("#FmChipRarity.Visible", false);
            ui.set("#FmChipElement.Visible", false);
            ui.set("#FmChipStateLbl.Text", "Aucun compagnon");
            ui.set("#FmCall.Visible", false);
            ui.set("#FmBadge.Text", "Sans compagnon");
            ui.set("#FmName.Text", "Aucun familier");
            ui.set("#FmDesc.Text", "Le Dresseur de bêtes vend des œufs. Posez-en un : il se lie à vous et éclôt après quelques minutes.");
            for (String g : new String[]{"#FmBars", "#FmStats", "#FmButtons", "#FmCardsTitle", "#FmCards"}) ui.set(g + ".Visible", false);
            return;
        }
        for (String g : new String[]{"#FmBars", "#FmStats", "#FmButtons", "#FmCardsTitle", "#FmCards"}) ui.set(g + ".Visible", true);
        Espece e = f.espece;
        boolean hatched = f.hatched();
        Age age = f.age(now);

        // ---- barre du haut ----
        ui.set("#FmChipRarity.Visible", true);
        ui.set("#FmChipRarityLbl.Text", e.rarete.label);
        ui.set("#FmChipRarityLbl.Style.TextColor", e.rarete.color);
        ui.set("#FmChipElement.Visible", true);
        ui.set("#FmChipElementLbl.Text", f.element != null ? "Élément " + f.element.label : hatched ? "Sans élément" : "Élément inconnu");
        ui.set("#FmChipElementLbl.Style.TextColor", f.element != null ? f.element.color : "#8a9aac");
        ui.set("#FmChipStateLbl.Text", FamilierManager.whereabouts(f, now));
        String call = FamilierManager.callLabel(owner);
        ui.set("#FmCall.Visible", call != null);
        if (call != null) ui.set("#FmCallLbl.Text", call.equals("Au nid") ? "Renvoyer au nid" : call);

        // ---- vitrine ----
        String portrait = e.portrait();
        boolean shown = !hatched ? vitrine(ui, st, e.eggItem, 1f)            // encore dans l'oeuf : l'oeuf en vitrine
                : vitrine(ui, st, portrait, portrait != null
                        ? com.eldanior.system.classes.observateur.Visages.scaleOfPortrait(portrait) * AGE_SCALE[age.ordinal()] : 1f);
        ui.set("#FmNone.Visible", !shown);
        ui.set("#FmAgeTag.Visible", true);
        ui.set("#FmAgeTagLbl.Text", hatched ? age.label + (e.flies() ? " · vole" : "") : "Dans l'œuf");
        ui.set("#FmBadge.Text", e.rarete.label + " · " + e.label + (f.element != null ? " · " + f.element.label : ""));
        ui.set("#FmBadge.Style.TextColor", e.rarete.color);
        ui.set("#FmName.Text", f.name);
        ui.set("#FmDesc.Text", hatched ? FamilierManager.capital(e.young) + " devenu votre compagnon. " + FamilierManager.whereabouts(f, now) + "."
                : "Son œuf incube : " + FamilierManager.nextEvolution(f, now).toLowerCase() + ".");

        // ---- barres ----
        float hp = FamilierManager.hp(f, world);
        float maxHp = f.maxHp(age);
        ui.set("#FmHpBar.Value", hatched ? hp : 0f);
        ui.set("#FmHpText.Text", hatched ? Math.round(maxHp * hp) + " / " + Math.round(maxHp) + " PV" : "—");
        boolean max = f.level >= f.maxLevel();
        ui.set("#FmXpBar.Value", max ? 1f : Math.min(1f, f.xp / (float) Math.max(1, f.xpToNext())));
        ui.set("#FmXpText.Text", max ? "Niveau maximal" : f.xp + " / " + f.xpToNext() + " XP");
        ui.set("#FmAgeBar.Value", FamilierManager.growth(f, now));
        ui.set("#FmAgeText.Text", !hatched ? "Incubation" : age == Age.ADULTE ? "Adulte" : age.label + " → "
                + (age == Age.JEUNE ? Age.ADOLESCENT.label : Age.ADULTE.label));

        // ---- caracteristiques ----
        String[][] stats = {
                {"Niveau", f.level + " / " + f.maxLevel()},
                {"Vie", hatched ? Math.round(maxHp) + " PV" : "—"},
                {"Morsure", hatched ? String.valueOf(Math.round(f.damage(age))) : "—"},
                {"Déplacement", e.flies() ? "Vole" : "Au sol"}};
        for (int i = 0; i < STATS; i++) {
            ui.set("#FmStatName" + i + ".Text", stats[i][0]);
            ui.set("#FmStatVal" + i + ".Text", stats[i][1]);
        }

        // ---- boutons ----
        ui.set("#FmFeed.Visible", hatched);
        boolean evolve = FamilierManager.canEvolve(f, now);
        ui.set("#FmEvolve.Visible", evolve);
        ui.set("#FmReleaseLbl.Text", st.confirmRelease ? "Confirmer" : "Relâcher");

        // ---- fiche ----
        Competence skill = f.skill;
        Player player = store.getComponent(ref, Player.getComponentType());
        FamilierManager.Food food = FamilierManager.bestFood(player);
        long fedLeft = Math.max(0, FamilierManager.FEED_CD - (now - f.fedAt));
        String[][] cards = {
                {"Compétence", FamilierManager.skills(f, now),
                        skill != null ? skill.description : evolve ? "Une compétence parmi : " + FamilierManager.skillPool(f) + "."
                                : "Il ne lance aucune compétence. Adulte, faites-le évoluer : il en apprendra une, tirée au hasard selon son espèce et son élément."},
                {"Prochaine évolution", FamilierManager.nextEvolution(f, now),
                        "Il grandit avec le temps (Jeune, Adolescent, Adulte) et gagne des niveaux en combattant à vos côtés."},
                {"Monture et vol", e.mountFrom == null ? (e.flies() ? "Vole à vos côtés" : "Ne se monte pas")
                        : hatched && e.mountable(age) ? (e.flies() ? "Se monte et vole" : "Se monte") : "Monture à l'âge " + e.mountFrom.label.toLowerCase(),
                        e.mountFrom == null ? "Il vous accompagne sans vous porter."
                                : "Touche d'interaction sur lui pour le chevaucher." + (e.flies() ? " En selle : saut pour monter, accroupi pour descendre." : "")},
                {"Nourriture", fedLeft > 0 ? "Repu" : food != null ? food.label() : "Rien dans votre sac",
                        fedLeft > 0 ? "Il pourra manger dans " + FamilierManager.duration(fedLeft) + "."
                                : "Un aliment le soigne et lui donne de l'expérience, une fois par minute. Le Dresseur de bêtes en vend."}};
        for (int i = 0; i < CARDS; i++) {
            ui.set("#FmCardTitle" + i + ".Text", cards[i][0]);
            ui.set("#FmCardValue" + i + ".Text", cards[i][1]);
            ui.set("#FmCardDesc" + i + ".Text", cards[i][2]);
        }
        ui.set("#FmCardValue0.Style.TextColor", skill != null ? skill.color : "#f2f4f8");
    }

    /**
     * Rafraichissement en direct (boucle de SystemScreen, 2 fois par seconde) : seulement si l'onglet est ouvert et que
     * quelque chose a change (vie, age, niveau, etat). Vrai s'il faut envoyer ui.
     */
    public static boolean live(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr == null) return false;
        State st = STATES.get(pr.getUuid());
        if (st == null) return false;
        String key = liveKey(FamilierManager.of(pr.getUuid()), store.getExternalData().getWorld(), System.currentTimeMillis());
        if (key.equals(st.liveKey)) return false;
        populate(ui, ref, store);
        return true;
    }

    private static String liveKey(Familier f, World world, long now) {
        if (f == null) return "none";
        return f.level + ":" + f.xp + ":" + Math.round(FamilierManager.hp(f, world) * 100) + ":" + f.age(now) + ":"
                + Math.round(FamilierManager.growth(f, now) * 50) + ":" + f.following + f.waiting + f.riderFlying + ":"
                + (f.skill != null ? f.skill.name() : "") + ":" + f.hatched() + ":" + (now - f.fedAt < FamilierManager.FEED_CD ? (FamilierManager.FEED_CD - (now - f.fedAt)) / 10_000 : -1);
    }

    /** Deconnexion. */
    public static void forget(UUID uuid) {
        if (uuid != null) STATES.remove(uuid);
    }
}
