package com.eldanior.system.gui.tabs;

import com.eldanior.system.classes.observateur.Visages;
import com.eldanior.system.hud.Coins;
import com.eldanior.system.shop.Eclats;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Onglet « Boutique » du menu systeme. Bouton #NavBoutique de la barre du haut ; panneau #TabBoutique (ids #St*) genere par
 * scripts/system/gen_boutique_ui.py.
 *
 * v1 (2026-12-02) : deux categories de 8 cartes d'apercu. v2 (2026-12-03, capture « STORE » d'une boutique de MMO) :
 * barre de categories a icones, bourse et recherche ; vitrine « en vedette » avec le modele 3D (ItemPreviewComponent :
 * portraits Eldanior_Visage_* des creatures, ou l'objet lui-meme) et ses declinaisons voisines, pastilles de couleur
 * cliquables, prix « toutes » / « l'unite » avec l'economie, carrousel ; cartes « Egalement en vedette » (3D sur fond de
 * rarete).
 *
 * Monnaie (2026-12-03) : les Éclats ({@link Eclats}), achetes sur la boutique en ligne. Bouton Recharger de la bourse →
 * fenetre « Obtenir des Éclats » (#StRcPacks : 5 packs de boutique.properties) → fenetre du lien de paiement (#StRcPay :
 * lien a copier, aussi envoye dans le chat). Les deux sont a la racine de SystemPage.ui (#StModal, bloc >>> Recharge).
 *
 * Rien ne s'achete encore avec les Éclats : Acheter affiche un avis « bientot ». Un modele absent des assets cache son apercu.
 */
public final class BoutiqueTab {

    private BoutiqueTab() {}

    /** = CATS, CARDS, SWATCHES, DOTS de gen_boutique_ui.py. */
    public static final String[] CATEGORIES = {"En vedette", "Lots", "Cosmétiques", "Familiers", "Montures", "Objets"};
    public static final int CARDS = 12;
    public static final int SWATCHES = 8;
    public static final int DOTS = 8;
    /** = PACKS de gen_boutique_ui.py (cartes de la fenetre de recharge). */
    public static final int PACKS = 5;
    /** Cle de la valeur du champ de recherche dans SystemScreen.SystemEventData. */
    public static final String SEARCH_KEY = "@StSearch";

    private static final int LOTS = 1, COSMETIQUES = 2, FAMILIERS = 3, MONTURES = 4, OBJETS = 5;

    /** Ordre = fonds BoutCard&lt;Rarete> (#StBg<i>R&lt;k>, RARITIES de gen_boutique_ui.py). */
    private enum Rarity {
        COMMUN("#b8c2d0"), RARE("#5aa9ff"), EPIQUE("#c58cff"), LEGENDAIRE("#f2a93b"), DIVIN("#ffe27a");
        final String color;
        Rarity(String color) { this.color = color; }
    }

    /** Une declinaison : son nom, la couleur de sa pastille (pleine : ui.set refuse la transparence), l'objet a dessiner. */
    private record Variant(String name, String color, String model) {}

    /** Un article : prix en pieces d'or, « all » = toutes les declinaisons (0 si une seule). */
    private record Offer(String name, int category, boolean featured, boolean isNew, String badge, Rarity rarity,
                         String desc, String note, List<Variant> variants, long one, long all, List<String> contents) {
        int count() { return variants.size(); }

        int saving() { return count() > 1 && all > 0 ? (int) Math.round((1 - (double) all / (one * count())) * 100) : 0; }
    }

    /** Creature : portrait 3D de son modele (scripts/observateur/gen_visages.py). */
    private static Variant beast(String name, String color, String modelId) { return new Variant(name, color, Visages.PREFIX + modelId); }

    private static Variant item(String name, String color, String itemId) { return new Variant(name, color, itemId); }

    private static final String COSMETIQUE = "Apparence seulement · ne change pas vos statistiques";

    private static final List<Offer> CATALOG = List.of(
            // ---- Montures
            // Kitsune (2026-12-13) : renard a neuf queues, 8 coloris (scripts/montures/gen_kitsune.py), l'Or est legendaire
            new Offer("Kitsune", MONTURES, true, true, "Monture épique", Rarity.EPIQUE,
                    "Un renard esprit couronné de neuf queues, sellé de laque et d'or. Sa robe d'or est légendaire.", "Monture",
                    List.of(beast("Vermillon", "#d62e2e", "Eldanior_Kitsune_Vermillon"), beast("Or", "#ecb228", "Eldanior_Kitsune_Or"),
                            beast("Ambre", "#ea7824", "Eldanior_Kitsune_Ambre"), beast("Sakura", "#e85ca8", "Eldanior_Kitsune_Sakura"),
                            beast("Améthyste", "#8c4cd6", "Eldanior_Kitsune_Amethyste"), beast("Azur", "#3468de", "Eldanior_Kitsune_Azur"),
                            beast("Jade", "#28babe", "Eldanior_Kitsune_Jade"), beast("Émeraude", "#34aa54", "Eldanior_Kitsune_Emeraude")),
                    1_000, 2_500, List.of()),
            new Offer("Destrier de guerre", MONTURES, true, false, "Monture légendaire", Rarity.LEGENDAIRE,
                    "Un destrier caparaçonné, aussi redoutable que fidèle. Légendaire dans chacune de ses robes.", "",
                    List.of(beast("Bai", "#8a5a32", "Horse"), beast("Apprivoisé", "#c08a4e", "Horse_Tamed"),
                            beast("Ossements", "#d8d2c0", "Horse_Skeleton"), beast("Cuirassé", "#5a6474", "Horse_Skeleton_Armored")),
                    1_000, 2_500, List.of()),
            new Offer("Raptor de course", MONTURES, false, false, "Monture épique", Rarity.EPIQUE,
                    "Nerveux et rapide, il file à travers les plaines comme une flèche.", "Monture",
                    List.of(beast("Raptor", "#6f8a3a", "Eldanior_Familier_Raptor_Adulte")), 1_200, 0, List.of()),
            new Offer("Ptérodactyle", MONTURES, false, true, "Monture épique", Rarity.EPIQUE,
                    "Les falaises n'ont plus de secret pour qui chevauche ce seigneur des airs.", "Monture",
                    List.of(beast("Ptérodactyle", "#a8643a", "Eldanior_Familier_Pterodactyle_Adulte")), 1_400, 0, List.of()),
            new Offer("Cornu des mousses", MONTURES, false, false, "Monture rare", Rarity.RARE,
                    "Une bête placide des forêts profondes, couverte de mousse ou tondue de près.", "",
                    List.of(beast("Moussu", "#5f8a46", "Mosshorn"), beast("Tondu", "#9a7a5a", "Mosshorn_Plain")),
                    600, 1_000, List.of()),
            new Offer("Chameau des dunes", MONTURES, false, false, "Monture rare", Rarity.RARE,
                    "Increvable sous le soleil du désert.", "Monture",
                    List.of(beast("Chameau", "#c8a064", "Camel")), 600, 0, List.of()),
            new Offer("Renne des fêtes", MONTURES, false, false, "Monture saisonnière", Rarity.LEGENDAIRE,
                    "Harnaché pour les fêtes de fin d'année. Disponible pour un temps limité.", "Saisonnier",
                    List.of(beast("Renne", "#b8323a", "Reindeer_Christmas")), 1_800, 0, List.of()),
            new Offer("Balai de sorcière", MONTURES, false, false, "Monture saisonnière", Rarity.LEGENDAIRE,
                    "Pour les nuits de pleine lune. Disponible pour un temps limité.", "Saisonnier",
                    List.of(item("Balai", "#6a4a8a", "Halloween_Broomstick")), 1_600, 0, List.of()),
            // ---- Familiers
            new Offer("Renard", FAMILIERS, true, true, "Familier épique", Rarity.EPIQUE,
                    "Rusé et joueur, il ne vous quitte plus d'une semelle.", "Familier · grandit jusqu'à l'âge adulte",
                    List.of(beast("Roux", "#e0662a", "Eldanior_Familier_Renard_Adulte")), 900, 0, List.of()),
            new Offer("Grand félin", FAMILIERS, true, false, "Familier épique", Rarity.EPIQUE,
                    "Tigre, léopard ou chat : un fauve pour chaque tempérament.", "",
                    List.of(beast("Tigre", "#e08a2e", "Eldanior_Familier_Tigre_Adulte"),
                            beast("Léopard", "#d8c07a", "Eldanior_Familier_Leopard_Adulte"),
                            beast("Chat", "#9a9aa8", "Eldanior_Familier_Chat_Adulte")),
                    800, 1_800, List.of()),
            new Offer("Loup", FAMILIERS, true, false, "Familier épique", Rarity.EPIQUE,
                    "Gris des forêts, blanc des neiges ou Fenrir des légendes.", "",
                    List.of(beast("Gris", "#8a8f99", "Eldanior_Familier_Loup_Adulte"),
                            beast("Blanc", "#eef2f6", "Eldanior_Familier_LoupBlanc_Adulte"),
                            beast("Fenrir", "#3a3f55", "Eldanior_Familier_Fenrir_Adulte")),
                    800, 1_800, List.of()),
            new Offer("Dragon élémentaire", FAMILIERS, false, false, "Familier légendaire", Rarity.LEGENDAIRE,
                    "Né du feu ou du givre, il deviendra la terreur de vos ennemis.", "",
                    List.of(beast("Feu", "#d0482c", "Eldanior_Familier_DragonFeu_Adulte"),
                            beast("Givre", "#5fb4e6", "Eldanior_Familier_DragonGivre_Adulte")),
                    1_500, 2_400, List.of()),
            new Offer("Ours", FAMILIERS, false, false, "Familier rare", Rarity.RARE,
                    "Un compagnon massif et protecteur.", "",
                    List.of(beast("Brun", "#7a5232", "Eldanior_Familier_Ours_Adulte"),
                            beast("Polaire", "#eef2f6", "Eldanior_Familier_OursPolaire_Adulte")),
                    500, 850, List.of()),
            new Offer("Rapace", FAMILIERS, false, false, "Familier rare", Rarity.RARE,
                    "Faucon, chouette ou corbeau : un œil perçant au-dessus de votre épaule.", "",
                    List.of(beast("Faucon", "#a87a4a", "Eldanior_Familier_Faucon_Adulte"),
                            beast("Chouette", "#c9b48a", "Eldanior_Familier_Chouette_Adulte"),
                            beast("Corbeau", "#2b2d36", "Eldanior_Familier_Corbeau_Adulte")),
                    450, 1_000, List.of()),
            new Offer("Chien", FAMILIERS, false, false, "Familier commun", Rarity.COMMUN,
                    "Le plus fidèle des compagnons.", "Familier · grandit jusqu'à l'âge adulte",
                    List.of(beast("Chien", "#b08a5a", "Eldanior_Familier_Chien_Adulte")), 250, 0, List.of()),
            // ---- Cosmetiques
            new Offer("Kimono de cérémonie", COSMETIQUES, false, false, "Tenue légendaire", Rarity.LEGENDAIRE,
                    "Les grandes maisons de l'Empire Luo, chacune avec ses couleurs.", "",
                    List.of(item("Empereur", "#c9a13a", "Armor_Kimono_Empereur_Chest"), item("Cour", "#9b3b4a", "Armor_Kimono_Cour_Chest"),
                            item("Alchimiste", "#3f7f5a", "Armor_Kimono_Alchimiste_Chest"), item("Lettré", "#3a5a9a", "Armor_Kimono_Lettre_Chest"),
                            item("Marchand", "#8a6a3a", "Armor_Kimono_Marchand_Chest"), item("Garde royale", "#7a2a2a", "Armor_Kimono_Garde_Royale_Chest")),
                    700, 3_000, List.of()),
            new Offer("Kimono divin", COSMETIQUES, false, false, "Tenue divine", Rarity.DIVIN,
                    "Brodé de fils d'or, digne d'un dieu-dragon.", COSMETIQUE,
                    List.of(item("Divin", "#ffe27a", "Armor_Kimono_Divin_Chest")), 5_000, 0, List.of()),
            new Offer("Cape de l'Ombre", COSMETIQUES, false, false, "Cape épique", Rarity.EPIQUE,
                    "Elle se fond dans la nuit.", COSMETIQUE,
                    List.of(item("Ombre", "#2a2438", "Butin_Cape_Ombre")), 900, 0, List.of()),
            new Offer("Cuirasse ornée", COSMETIQUES, false, false, "Tenue rare", Rarity.RARE,
                    "Bronze ciselé pour les parades.", COSMETIQUE,
                    List.of(item("Bronze", "#b0783a", "Armor_Bronze_Ornate_Chest")), 450, 0, List.of()),
            // ---- Lots
            new Offer("Lot du Dresseur", LOTS, true, false, "Lot épique", Rarity.EPIQUE,
                    "Tout pour accueillir votre premier familier.", "",
                    List.of(item("Œuf mystère", "#c58cff", "Eldanior_Oeuf_Mystere")), 1_500, 0,
                    List.of("1 œuf mystère", "1 nid de paille")),
            new Offer("Lot du samouraï", LOTS, false, false, "Lot légendaire", Rarity.LEGENDAIRE,
                    "La tenue complète de l'Empereur, de la coiffe aux sandales.", "",
                    List.of(item("Empereur", "#c9a13a", "Armor_Kimono_Empereur_Chest")), 2_200, 0,
                    List.of("Coiffe de l'Empereur", "Kimono de l'Empereur", "Gants de l'Empereur", "Hakama de l'Empereur")),
            new Offer("Lot de l'aventurier", LOTS, false, false, "Lot rare", Rarity.RARE,
                    "De quoi tenir la route lors de vos premières expéditions.", "",
                    List.of(item("Aventurier", "#5aa9ff", "Potion_Health_Greater")), 350, 0,
                    List.of("5 grandes potions de soin", "5 grandes potions de mana", "1 planeur de fortune")),
            new Offer("Lot des fêtes", LOTS, false, true, "Lot saisonnier", Rarity.LEGENDAIRE,
                    "Les fêtes s'invitent chez vous. Disponible pour un temps limité.", "",
                    List.of(item("Fêtes", "#b8323a", "Furniture_Christmas_Chest_Small_Red")), 1_900, 0,
                    List.of("1 coffre des fêtes", "1 balai de sorcière")),
            // ---- Objets
            new Offer("Grande potion de soin", OBJETS, false, false, "Consommable", Rarity.COMMUN,
                    "Rend une grande partie de la vie.", "Consommable",
                    List.of(item("Soin", "#d04a4a", "Potion_Health_Greater")), 15, 0, List.of()),
            new Offer("Grande potion de mana", OBJETS, false, false, "Consommable", Rarity.COMMUN,
                    "Rend une grande partie du mana.", "Consommable",
                    List.of(item("Mana", "#4a7ad0", "Potion_Mana_Large")), 15, 0, List.of()),
            new Offer("Planeur de fortune", OBJETS, false, false, "Équipement rare", Rarity.RARE,
                    "Quelques planches et beaucoup de courage.", "Équipement",
                    List.of(item("Planeur", "#a08060", "Glider_Scrap")), 300, 0, List.of()),
            new Offer("Épée d'adamantite", OBJETS, false, false, "Arme épique", Rarity.EPIQUE,
                    "Une lame qui ne s'émousse jamais.", "Arme",
                    List.of(item("Adamantite", "#c04a5a", "Weapon_Sword_Adamantite")), 1_200, 0, List.of()),
            new Offer("Arc d'adamantite", OBJETS, false, false, "Arme épique", Rarity.EPIQUE,
                    "Tendu par les meilleurs archers.", "Arme",
                    List.of(item("Adamantite", "#c04a5a", "Weapon_Shortbow_Adamantite")), 1_200, 0, List.of()),
            new Offer("Bâton d'adamantite", OBJETS, false, false, "Arme épique", Rarity.EPIQUE,
                    "Canalise la magie sans faiblir.", "Arme",
                    List.of(item("Adamantite", "#c04a5a", "Weapon_Staff_Adamantite")), 1_200, 0, List.of()));

    /** Vitrine « En vedette », dans cet ordre (premier = ouvert par defaut). */
    private static final List<Offer> FEATURED = List.of(find("Kitsune"), find("Destrier de guerre"), find("Renard"), find("Grand félin"),
            find("Loup"), find("Lot du Dresseur"));

    private static Offer find(String name) {
        for (Offer o : CATALOG) if (o.name().equals(name)) return o;
        throw new IllegalStateException("Boutique : article inconnu " + name);
    }

    private static List<Offer> list(int cat) {
        if (cat == 0) return FEATURED;
        List<Offer> out = new ArrayList<>();
        for (Offer o : CATALOG) if (o.category() == cat) out.add(o);
        return out;
    }

    // ------------------------------------------------------------------ etat par joueur
    private static final class State {
        int cat, index, variant;
        String search = "";
        boolean details, clearField;
        boolean gridOnly;                                                    // frappe dans la recherche : cartes seulement
        String notice;                                                       // avis d'une action (Acheter), affiche une fois
        int modal;                                                           // 0 aucune, 1 packs, 2 lien de paiement
        int pack;                                                            // pack choisi (fenetre 2)
        long lastBalance = -1;                                               // dernier solde affiche (suivi en direct)
        long received;                                                       // Éclats recus depuis l'ouverture du lien
        List<Offer> grid = List.of();                                        // cartes affichees (clic = index)
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    private static State state(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        return pr == null ? new State() : STATES.computeIfAbsent(pr.getUuid(), u -> new State());
    }

    // ------------------------------------------------------------------ evenements
    public static void bind(UIEventBuilder events) {
        for (int i = 0; i < CATEGORIES.length; i++)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#StCat" + i, EventData.of("Action", "bq_cat_" + i), false);
        for (int i = 0; i < SWATCHES; i++)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#StSw" + i, EventData.of("Action", "bq_sw_" + i), false);
        for (int i = 0; i < CARDS; i++)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#StCard" + i, EventData.of("Action", "bq_card_" + i), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#StPrev", EventData.of("Action", "bq_prev"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#StNext", EventData.of("Action", "bq_next"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#StBuyOne", EventData.of("Action", "bq_buy_one"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#StBuyAll", EventData.of("Action", "bq_buy_all"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#StDetails", EventData.of("Action", "bq_details"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#StRecharge", EventData.of("Action", "bq_rc_open"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#StRcClose", EventData.of("Action", "bq_rc_close"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#StRcClose2", EventData.of("Action", "bq_rc_close"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#StRcDone", EventData.of("Action", "bq_rc_close"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#StRcBack", EventData.of("Action", "bq_rc_open"), false);
        for (int i = 0; i < PACKS; i++)                                       // toute la carte du pack est cliquable
            events.addEventBinding(CustomUIEventBindingType.Activating, "#StRcCard" + i, EventData.of("Action", "bq_rc_buy_" + i), false);
        events.addEventBinding(CustomUIEventBindingType.ValueChanged, "#StSearch",
                EventData.of("Action", "bq_search").append(SEARCH_KEY, "#StSearch.Value"), false);
    }

    /** Actions bq_* ; search = valeur du champ de recherche (bq_search seulement). */
    public static void handle(String action, String search, Ref<EntityStore> ref, Store<EntityStore> store) {
        State s = state(ref, store);
        List<Offer> list = list(s.cat);
        if (action.startsWith("bq_rc_")) {                                    // fenetres de recharge
            recharge(action, s, store.getComponent(ref, PlayerRef.getComponentType()));
            return;
        }
        if (s.modal != 0) {                                                  // clic derriere la fenetre : la fermer seulement
            s.modal = 0;
            return;
        }
        try {
            if (action.startsWith("bq_cat_")) {
                int c = Integer.parseInt(action.substring(7));
                if (c >= 0 && c < CATEGORIES.length) {
                    s.cat = c;
                    s.index = 0;
                    s.variant = 0;
                    s.details = false;
                    if (!s.search.isEmpty()) { s.search = ""; s.clearField = true; }
                }
            } else if (action.equals("bq_prev") || action.equals("bq_next")) {
                int n = list.size();
                s.index = Math.floorMod(s.index + (action.equals("bq_next") ? 1 : -1), n);
                s.variant = 0;
            } else if (action.startsWith("bq_sw_")) {
                s.variant = Integer.parseInt(action.substring(6));
            } else if (action.startsWith("bq_card_")) {
                int i = Integer.parseInt(action.substring(8));
                if (i >= 0 && i < s.grid.size()) {
                    Offer o = s.grid.get(i);
                    int at = list.indexOf(o);
                    if (at < 0) {                                            // resultat de recherche d'une autre categorie
                        s.cat = o.category();
                        at = list(s.cat).indexOf(o);
                    }
                    s.index = Math.max(0, at);
                    s.variant = 0;
                }
            } else if (action.equals("bq_buy_one") || action.equals("bq_buy_all")) {
                s.notice = "La boutique ouvre bientôt : aucun achat n'est encore possible.";
            } else if (action.equals("bq_details")) {
                s.details = !s.details;
            } else if (action.equals("bq_search")) {
                s.search = search == null ? "" : search.trim();
                s.gridOnly = true;
            }
        } catch (NumberFormatException ignored) { }
    }

    // ------------------------------------------------------------------ affichage
    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        State s = state(ref, store);
        List<Offer> list = list(s.cat);
        s.index = Math.floorMod(s.index, list.size());
        Offer hero = list.get(s.index);
        s.variant = Math.floorMod(s.variant, hero.count());
        if (s.gridOnly) {                                                    // la vitrine ne change pas : apercus 3D intacts
            s.gridOnly = false;
            grid(ui, s, list, hero);
            return;
        }
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        long have = Eclats.balance(pr);

        for (int c = 0; c < CATEGORIES.length; c++) {
            ui.set("#StCatOn" + c + ".Visible", c == s.cat);
            ui.set("#StCatLbl" + c + ".Style.TextColor", c == s.cat ? "#f2c45e" : "#c4ccd8");
        }
        ui.set("#StWallet.Text", Coins.group(have));
        s.lastBalance = have;
        if (s.clearField) { ui.set("#StSearch.Value", ""); s.clearField = false; }

        hero(ui, s, hero, have);
        grid(ui, s, list, hero);
        modal(ui, s, pr, have);
    }

    private static void hero(UICommandBuilder ui, State s, Offer o, long have) {
        int n = o.count();
        Variant v = o.variants().get(s.variant);
        ui.set("#StKicker.Text", s.cat == 0 ? "En vedette" : CATEGORIES[o.category()]);
        ui.set("#StBadge.Text", o.badge());
        ui.set("#StBadge.Style.TextColor", o.rarity().color);
        ui.set("#StHeroName.Text", o.name());
        ui.set("#StHeroDesc.Text", o.desc());

        boolean shown = preview(ui, "#StHeroC", v.model(), 1f);
        ui.set("#StHeroNone.Visible", !shown);
        preview(ui, "#StHeroL", n >= 3 ? o.variants().get(Math.floorMod(s.variant - 1, n)).model() : null, 0.85f);
        preview(ui, "#StHeroR", n >= 2 ? o.variants().get((s.variant + 1) % n).model() : null, 0.85f);

        ui.set("#StSwRow.Visible", n > 1);
        for (int k = 0; k < SWATCHES; k++) {
            boolean on = n > 1 && k < n;
            ui.set("#StSw" + k + ".Visible", on);
            if (!on) continue;
            ui.set("#StSwCol" + k + ".Background", o.variants().get(k).color());
            ui.set("#StSwSel" + k + ".Visible", k == s.variant);
        }
        ui.set("#StSwName.Text", v.name());
        ui.set("#StVarLine.Text", n > 1 ? n + " déclinaisons · achetez celle qui vous plaît, ou toutes"
                : !o.contents().isEmpty() ? o.contents().size() + " objets dans ce lot" : o.note());

        // prix : « toutes » en grand quand il y a des declinaisons, sinon le prix unique
        ui.set("#StPAll.Text", Coins.group(n > 1 ? o.all() : o.one()));
        ui.set("#StPAllLbl.Text", n > 1 ? "les " + n : "");
        ui.set("#StSave.Visible", o.saving() > 0);
        ui.set("#StSaveLbl.Text", "Économie " + o.saving() + " %");
        ui.set("#StPOneBox.Visible", n > 1);
        ui.set("#StPOne.Text", Coins.group(o.one()));

        ui.set("#StBuyOne.Visible", n > 1);
        ui.set("#StBuyGap.Visible", n > 1);
        ui.set("#StBuyOneLbl.Text", "Acheter " + v.name() + " · " + Coins.group(o.one()));
        ui.set("#StBuyAllLbl.Text", n > 1 ? "Acheter les " + n + " · " + Coins.group(o.all()) : "Acheter · " + Coins.group(o.one()));
        ui.set("#StDetailsLbl.Text", s.details ? "Masquer les détails" : "Voir les détails");

        if (s.notice != null) {
            ui.set("#StNotice.Text", s.notice);
            ui.set("#StNotice.Style.TextColor", "#f0a35a");
            s.notice = null;
        } else {
            long need = o.one() - have;
            ui.set("#StNotice.Text", need > 0
                    ? "Il vous manque " + Coins.group(need) + " " + Eclats.NAME + " pour " + (n > 1 ? "une déclinaison." : "cet article.")
                    : "Vous avez de quoi l'acheter.");
            ui.set("#StNotice.Style.TextColor", need > 0 ? "#a8a294" : "#8fe07a");
        }

        int size = list(s.cat).size();
        ui.set("#StCarousel.Visible", size > 1);
        for (int k = 0; k < DOTS; k++) {
            ui.set("#StDotOn" + k + ".Visible", size > 1 && k == s.index);
            ui.set("#StDotOff" + k + ".Visible", size > 1 && k < size && k != s.index);
        }

        ui.set("#StDetailsBox.Visible", s.details);
        if (s.details) ui.set("#StDetailsText.Text", details(o));
    }

    private static String details(Offer o) {
        StringBuilder sb = new StringBuilder();
        int n = o.count();
        if (n > 1) {
            List<String> names = new ArrayList<>();
            for (Variant v : o.variants()) names.add(v.name());
            sb.append("Déclinaisons : ").append(String.join(", ", names)).append(".\n");
            sb.append("Prix : ").append(Coins.group(o.one())).append(" Éclats l'unité, ").append(Coins.group(o.all()))
                    .append(" les ").append(n).append(" (économie de ").append(o.saving()).append(" %).\n");
        } else {
            sb.append("Prix : ").append(Coins.group(o.one())).append(" Éclats.\n");
        }
        if (!o.contents().isEmpty()) sb.append("Contenu : ").append(String.join(", ", o.contents())).append(".\n");
        sb.append("Aperçu : la boutique d'Eldanior est en développement, les articles et les prix peuvent changer.");
        return sb.toString();
    }

    private static void grid(UICommandBuilder ui, State s, List<Offer> list, Offer hero) {
        List<Offer> cards = new ArrayList<>();
        String q = fold(s.search);
        if (!q.isEmpty()) {
            for (Offer o : CATALOG) if (matches(o, q)) cards.add(o);
            ui.set("#StGridTitle.Text", "Résultats pour « " + s.search + " » · " + cards.size());
        } else {
            for (Offer o : list) if (o != hero) cards.add(o);
            ui.set("#StGridTitle.Text", s.cat == 0 ? "Également en vedette" : "Aussi dans " + CATEGORIES[s.cat]);
        }
        if (cards.size() > CARDS) cards = cards.subList(0, CARDS);
        s.grid = List.copyOf(cards);

        ui.set("#StEmpty.Visible", cards.isEmpty());
        if (cards.isEmpty())
            ui.set("#StEmpty.Text", q.isEmpty() ? "Rien d'autre dans cette catégorie pour le moment."
                    : "Aucun article ne correspond à « " + s.search + " ».");
        for (int r = 0; r * 4 < CARDS; r++) ui.set("#StRow" + r + ".Visible", r * 4 < cards.size());
        for (int i = 0; i < CARDS; i++) {
            boolean on = i < cards.size();
            ui.set("#StCard" + i + ".Visible", on);
            ui.set("#StGhost" + i + ".Visible", !on);
            if (on) card(ui, i, cards.get(i));
            else com.eldanior.system.gui.Previews.hide(ui, "#StCardModel" + i);
        }
    }

    private static void card(UICommandBuilder ui, int i, Offer o) {
        int n = o.count();
        preview(ui, "#StCardModel" + i, o.variants().get(0).model(), 1f);
        for (Rarity r : Rarity.values()) ui.set("#StBg" + i + "R" + r.ordinal() + ".Visible", r == o.rarity());
        ui.set("#StCardType" + i + ".Text", o.badge());
        ui.set("#StCardType" + i + ".Style.TextColor", o.rarity().color);
        String flag = o.saving() > 0 ? "Économie " + o.saving() + " %" : o.isNew() ? "Nouveau" : null;
        ui.set("#StCardFlag" + i + ".Visible", flag != null);
        if (flag != null) {
            ui.set("#StCardFlagLbl" + i + ".Text", flag);
            ui.set("#StCardFlagLbl" + i + ".Style.TextColor", o.saving() > 0 ? "#8fe07a" : "#f2c45e");
        }
        ui.set("#StCardName" + i + ".Text", o.name());
        ui.set("#StCardCount" + i + ".Text", n > 1 ? "les " + n : "");
        ui.set("#StCardPrice" + i + ".Text", Coins.group(n > 1 ? o.all() : o.one()));
        for (int k = 0; k < SWATCHES; k++) {
            boolean on = n > 1 && k < n;
            ui.set("#StC" + i + "Sw" + k + ".Visible", on);
            if (on) ui.set("#StC" + i + "Sw" + k + ".Background", o.variants().get(k).color());
        }
        ui.set("#StCardSub" + i + ".Visible", n <= 1);
        ui.set("#StCardSub" + i + ".Text", !o.contents().isEmpty() ? o.contents().size() + " objets" : o.badge());
        ui.set("#StCardEachCoin" + i + ".Visible", n > 1);
        ui.set("#StCardEach" + i + ".Visible", n > 1);
        if (n > 1) {
            ui.set("#StCardEach" + i + ".Text", Coins.group(o.one()) + " l'unité");
        }
    }

    // ------------------------------------------------------------------ recharge (Éclats)
    private static void recharge(String action, State s, PlayerRef pr) {
        if (action.equals("bq_rc_open")) { s.modal = 1; s.received = 0; return; }
        if (action.equals("bq_rc_close")) { s.modal = 0; return; }
        if (!action.startsWith("bq_rc_buy_")) return;
        int k;
        try { k = Integer.parseInt(action.substring(10)); } catch (NumberFormatException e) { return; }
        List<Eclats.Pack> packs = Eclats.packs();
        if (k < 0 || k >= packs.size()) return;
        s.modal = 2;
        s.pack = k;
        s.received = 0;
        Eclats.Pack pack = packs.get(k);
        String url = Eclats.link(pack, pr);
        if (pr != null && url != null)                                         // lien cliquable dans le chat (pas dans un .Text)
            pr.sendMessage(Message.raw(Coins.group(pack.total()) + " " + Eclats.NAME + " (" + pack.price() + ") : ").color("#f2c45e")
                    .insert(Message.raw(url).link(url).color("#5aa9ff")));
    }

    /** Fenetres de recharge ; a fermer quand on quitte l'onglet (SystemScreen.markTab, ouverture du menu). */
    private static void modal(UICommandBuilder ui, State s, PlayerRef pr, long have) {
        ui.set("#StModal.Visible", s.modal != 0);
        if (s.modal == 0) return;
        List<Eclats.Pack> packs = Eclats.packs();
        ui.set("#StRcPacks.Visible", s.modal == 1);
        ui.set("#StRcPay.Visible", s.modal == 2);
        ui.set("#StRcBalance.Text", Coins.group(have));
        s.lastBalance = have;
        ui.set("#StRcStepOn0.Visible", true);
        int best = -1, bestPct = 0;                                          // pack le plus avantageux : cadre d'or
        for (int k = 0; k < packs.size() && k < PACKS; k++)
            if (packs.get(k).bonusPercent() > bestPct) { bestPct = packs.get(k).bonusPercent(); best = k; }
        for (int k = 0; k < PACKS; k++) {
            boolean on = k < packs.size();
            ui.set("#StRcCard" + k + ".Visible", on);
            if (k > 0) ui.set("#StRcGap" + k + ".Visible", on);
            if (!on) continue;
            Eclats.Pack p = packs.get(k);
            ui.set("#StRcBest" + k + ".Visible", k == best);
            ui.set("#StRcBestBg" + k + ".Visible", k == best);
            ui.set("#StRcBadge" + k + ".Visible", !p.badge().isEmpty());
            ui.set("#StRcBadgeLbl" + k + ".Text", p.badge());
            ui.set("#StRcAmount" + k + ".Text", Coins.group(p.amount()));
            ui.set("#StRcBonus" + k + ".Text", p.bonus() > 0 ? "+" + Coins.group(p.bonus()) + " offerts (+" + p.bonusPercent() + " %)" : "");
            ui.set("#StRcDesc" + k + ".Text", p.desc());
            ui.set("#StRcAfford" + k + ".Text", afford(have + p.total()));
            ui.set("#StRcPrice" + k + ".Text", p.price());
        }
        if (s.modal != 2 || s.pack >= packs.size()) return;
        Eclats.Pack p = packs.get(s.pack);
        for (int k = 0; k < PACKS; k++) ui.set("#StRcPayIcon" + k + ".Visible", k == Math.min(s.pack, PACKS - 1));
        ui.set("#StRcPayName.Text", Coins.group(p.total()) + " " + Eclats.NAME);
        ui.set("#StRcPayBonus.Text", p.bonus() > 0 ? Coins.group(p.amount()) + " + " + Coins.group(p.bonus()) + " offerts" : "");
        ui.set("#StRcPayPrice.Text", p.price());
        paid(ui, s);
        String url = Eclats.link(p, pr);
        ui.set("#StRcPayUrlBox.Visible", url != null);
        ui.set("#StRcPayChat.Visible", url != null);
        if (url != null) ui.set("#StRcPayUrl.Value", url);
        ui.set("#StRcPayHint.Text", url != null
                ? "Ouvrez ce lien dans votre navigateur pour payer sur la boutique en ligne. Les Éclats arrivent dès le paiement reçu."
                : "Le lien de paiement n'est pas encore configuré. Un administrateur doit le renseigner (eldanior_data/boutique.properties).");
    }

    /** Etat du paiement dans la fenetre du lien : en attente, ou recu (solde monte pendant que la fenetre est ouverte). */
    private static void paid(UICommandBuilder ui, State s) {
        boolean done = s.received > 0;
        ui.set("#StRcWait.Visible", !done);
        ui.set("#StRcDoneBox.Visible", done);
        ui.set("#StRcDoneOn.Visible", done);
        if (done) ui.set("#StRcDoneLbl.Text", "Paiement reçu : +" + Coins.group(s.received) + " " + Eclats.NAME + " !  Solde : "
                + Coins.group(s.lastBalance));
    }

    /** « De quoi s'offrir » avec ce budget : l'article (ou toutes ses declinaisons) le plus cher qui tient dedans. */
    private static String afford(long budget) {
        String best = null;
        long price = 0;
        for (Offer o : CATALOG) {
            if (o.count() > 1 && o.all() > price && o.all() <= budget) { price = o.all(); best = o.name() + " (les " + o.count() + ")"; }
            if (o.one() > price && o.one() <= budget) { price = o.one(); best = o.name(); }
        }
        return best == null ? "" : "De quoi s'offrir : " + best;
    }

    /**
     * Suivi en direct (boucle de SystemScreen, 2 fois par seconde) : si le solde a change (paiement credite par la console),
     * met a jour la bourse, la fenetre de recharge et l'etat « paiement recu ». Vrai s'il y a quelque chose a envoyer.
     */
    public static boolean live(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr == null) return false;
        State s = state(ref, store);
        long have = Eclats.balance(pr);
        if (s.lastBalance < 0) { s.lastBalance = have; return false; }
        if (have == s.lastBalance) return false;
        if (have > s.lastBalance && s.modal == 2) s.received += have - s.lastBalance;
        s.lastBalance = have;
        ui.set("#StWallet.Text", Coins.group(have));
        if (s.modal != 0) modal(ui, s, pr, have);
        return true;
    }

    /** Ferme les fenetres de recharge (ouverture du menu, changement d'onglet). */
    public static void resetModal(Ref<EntityStore> ref, Store<EntityStore> store) {
        state(ref, store).modal = 0;
    }

    /** Retire tous les apercus 3D de la Boutique (onglet quitte ou menu ouvert sur un autre onglet), voir SystemScreen.previews. */
    public static void hidePreviews(UICommandBuilder ui) {
        com.eldanior.system.gui.Previews.hide(ui, "#StHeroL");
        com.eldanior.system.gui.Previews.hide(ui, "#StHeroR");
        com.eldanior.system.gui.Previews.hide(ui, "#StHeroC");
        for (int i = 0; i < CARDS; i++) com.eldanior.system.gui.Previews.hide(ui, "#StCardModel" + i);
    }

    /** Apercu 3D (cree a la demande, voir gui/Previews) : absent si model est null ou sans modele ; vrai s'il est affiche. */
    private static boolean preview(UICommandBuilder ui, String id, String model, float scale) {
        return com.eldanior.system.gui.Previews.item(ui, id, model, model != null ? Visages.scaleOfPortrait(model) * scale : scale);
    }

    private static boolean matches(Offer o, String q) {
        if (fold(o.name()).contains(q) || fold(o.badge()).contains(q) || fold(CATEGORIES[o.category()]).contains(q)) return true;
        for (Variant v : o.variants()) if (fold(v.name()).contains(q)) return true;
        for (String c : o.contents()) if (fold(c).contains(q)) return true;
        return false;
    }

    /** Minuscules sans accents, pour la recherche. */
    private static String fold(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    public static void cleanupPlayer(UUID uuid) { STATES.remove(uuid); }
}
