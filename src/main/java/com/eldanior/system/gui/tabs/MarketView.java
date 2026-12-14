package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.shop.MarketFormat;
import com.eldanior.system.shop.MarketTrade;
import com.eldanior.system.shop.ShopManager;
import com.eldanior.system.shop.ShopManager.ShopListing;
import com.eldanior.system.social.Outcome;
import com.eldanior.system.territory.ParcelEconomyManager;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import com.eldanior.system.util.Players;

/**
 * Onglets « Marche » (#TabShop) et « Marche noir » (#TabBlackMarket) du menu systeme, refaits en cartes le 2026-12-02
 * (« retravaille le design du marche et du marche noir ») ; panneaux generes par scripts/system/gen_marche_ui.py.
 *
 * Tuiles Annonces / Mes ventes / Votre bourse + carte d'aide (commande, taxe ou non, limite), filtres Tout / Abordables /
 * Mes annonces, tri qui tourne (recentes, prix croissant, decroissant, rarete), cartes sur deux colonnes (ROWS par page).
 * Acheter demande Confirmer / Annuler sur la carte ; Retirer pour le vendeur (et l'admin). Les cartes retiennent l'annonce
 * affichee (et non un index) : une annonce partie entre-temps ne fait plus acheter la suivante. Regles d'achat et de
 * retrait : shop/MarketTrade. Le resultat de la derniere action s'affiche sur le panneau (#MkStatus / #MnStatus).
 */
public final class MarketView {

    private MarketView() {}

    /** = ROWS de gen_marche_ui.py (2 colonnes x 6). */
    public static final int ROWS = 12;
    /** = FILTERS de gen_marche_ui.py. */
    public static final String[] FILTERS = {"Tout", "Abordables", "Mes annonces"};
    public static final String[] SORTS = {"Plus récentes", "Prix croissant", "Prix décroissant", "Rareté"};
    private static final String GOLD_COIN = "Elda_Gold_Coins";
    private static final String MUTED = "#7d8798";

    public enum Market {
        SHOP("Mk", "mk_", false, "#f2c45e", "#1a1206", new String[]{
                "Aucune annonce pour le moment.", "Aucune annonce à votre portée.", "Vous n'avez rien en vente."}),
        BLACK("Mn", "mn_", true, "#ff8a5c", "#ffffff", new String[]{
                "Rien à écouler pour le moment.", "Rien à votre portée.", "Vous n'écoulez rien en ce moment."});

        final String p, action, price, activeText;
        final boolean black;
        final String[] empty;

        Market(String p, String action, boolean black, String price, String activeText, String[] empty) {
            this.p = p; this.action = action; this.black = black; this.price = price; this.activeText = activeText; this.empty = empty;
        }

        List<ShopListing> listings() {
            return black ? ShopManager.getBlackMarketListings() : ShopManager.getListings();
        }

        /** Marche vise par une action (mk_..., mn_...), ou null. */
        public static Market of(String action) {
            if (action == null) return null;
            for (Market m : values()) if (action.startsWith(m.action)) return m;
            return null;
        }
    }

    private static final class State {
        int page, filter, sort;
        List<ShopListing> shown = List.of();
        ShopListing confirm;                // achat a confirmer
        Outcome status;                     // retour de la derniere action
    }

    private static final Map<Market, Map<UUID, State>> STATES = new EnumMap<>(Market.class);
    static {
        for (Market m : Market.values()) STATES.put(m, new ConcurrentHashMap<>());
    }

    private static State state(Market m, UUID me) {
        return STATES.get(m).computeIfAbsent(me, k -> new State());
    }

    /** Qui voit le Marche noir : criminels, Observateur, admins (meme regle que l'onglet). */
    public static boolean canSeeBlackMarket(PlayerRef pr, PlayerLevelData data) {
        return data != null && (data.isPK() || com.eldanior.system.classes.observateur.ObservateurManager.isObservateur(data))
                || pr != null && pr.hasPermission(EldaniorLogger.ADMIN_PERMISSION);
    }

    /** Boutons du panneau et leur action (SystemScreen les lie tous). */
    public static List<String[]> bindings(Market m) {
        List<String[]> out = new ArrayList<>();
        for (int k = 0; k < FILTERS.length; k++) out.add(new String[]{"#" + m.p + "F" + k, m.action + "f_" + k});
        out.add(new String[]{"#" + m.p + "Sort", m.action + "sort"});
        out.add(new String[]{"#" + m.p + "Prev", m.action + "prev"});
        out.add(new String[]{"#" + m.p + "Next", m.action + "next"});
        for (int i = 0; i < ROWS; i++)
            for (String b : new String[]{"Buy", "Confirm", "Cancel", "Remove"})
                out.add(new String[]{"#" + m.p + b + i, m.action + b.toLowerCase() + "_" + i});
        return out;
    }

    private static List<ShopListing> filtered(Market m, int filter, int sort, UUID me, long money) {
        List<ShopListing> out = new ArrayList<>();
        for (ShopListing l : m.listings()) {
            boolean mine = me.equals(l.getSellerUUID());
            if (filter == 1 && (mine || l.getPrice() > money)) continue;
            if (filter == 2 && !mine) continue;
            out.add(l);
        }
        Comparator<ShopListing> c = switch (sort) {
            case 1 -> Comparator.comparingLong(ShopListing::getPrice);
            case 2 -> Comparator.comparingLong(ShopListing::getPrice).reversed();
            case 3 -> Comparator.comparingInt((ShopListing l) -> -MarketFormat.rank(l.getItem()))
                    .thenComparingLong(ShopListing::getPrice);
            default -> Comparator.comparingLong(ShopListing::getTimestamp).reversed();
        };
        out.sort(c);
        return out;
    }

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store, Market m) {
        UUID me = Players.uuid(ref, store);
        if (me == null) return;
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        Player player = store.getComponent(ref, Player.getComponentType());
        boolean admin = player != null && Players.can(player, EldaniorLogger.ADMIN_PERMISSION);
        long money = data != null ? data.getMoney() : 0;
        State st = state(m, me);
        String p = m.p;

        // ---- resume
        List<ShopListing> all = m.listings();
        int mine = 0, affordable = 0;
        for (ShopListing l : all) {
            if (me.equals(l.getSellerUUID())) mine++;
            else if (l.getPrice() <= money) affordable++;
        }
        ui.set("#" + p + "StatCount.Text", String.valueOf(all.size()));
        ui.set("#" + p + "StatMine.Text", mine + " / " + ShopManager.MAX_LISTINGS_PER_PLAYER);
        ui.set("#" + p + "StatPurse.Text", MarketFormat.number(money));
        ui.set("#" + p + "HelpRule.Text", m.black
                ? "Aucune taxe  ·  " + ShopManager.MAX_LISTINGS_PER_PLAYER + " annonces au plus  ·  réservé aux criminels"
                : "Taxe de " + Math.round(ParcelEconomyManager.TAX_RATE * 100) + " % versée à la zone  ·  "
                        + ShopManager.MAX_LISTINGS_PER_PLAYER + " annonces au plus");

        // ---- filtres et tri
        int[] counts = {all.size(), affordable, mine};
        for (int k = 0; k < FILTERS.length; k++) {
            ui.set("#" + p + "FOn" + k + ".Visible", k == st.filter);
            ui.set("#" + p + "FLbl" + k + ".Text", FILTERS[k] + "  " + counts[k]);
            ui.set("#" + p + "FLbl" + k + ".Style.TextColor", k == st.filter ? m.activeText : "#e9eef7");
        }
        ui.set("#" + p + "SortLbl.Text", "Tri : " + SORTS[st.sort]);

        // ---- page
        List<ShopListing> list = filtered(m, st.filter, st.sort, me, money);
        int pages = Math.max(1, (list.size() + ROWS - 1) / ROWS);
        st.page = Math.clamp(st.page, 0, pages - 1);
        List<ShopListing> shown = new ArrayList<>(list.subList(st.page * ROWS, Math.min(list.size(), (st.page + 1) * ROWS)));
        st.shown = shown;
        if (st.confirm != null && !shown.contains(st.confirm)) st.confirm = null;

        ui.set("#" + p + "Empty.Visible", list.isEmpty());
        ui.set("#" + p + "Empty.Text", m.empty[st.filter]);
        Outcome o = st.status;
        st.status = null;
        ui.set("#" + p + "Status.Visible", o != null);
        if (o != null) {
            ui.set("#" + p + "Status.Text", o.message());
            ui.set("#" + p + "Status.Style.TextColor", o.ok() ? "#8ff0a4" : "#ff9a8f");
        }
        for (int i = 0; i < ROWS; i++) {
            boolean on = i < shown.size();
            ui.set("#" + p + "Row" + i + ".Visible", on);
            if (on) card(ui, m, i, shown.get(i), me, money, admin, shown.get(i) == st.confirm);
        }
        ui.set("#" + p + "Pager.Visible", pages > 1);
        ui.set("#" + p + "Page.Text", (st.page + 1) + " / " + pages);
    }

    /** Une carte : trait de rarete, objet et quantite, nom, rarete, vendeur et anciennete, prix, boutons selon le cas. */
    private static void card(UICommandBuilder ui, Market m, int i, ShopListing l, UUID me, long money, boolean admin, boolean confirming) {
        String p = m.p;
        var item = l.getItem();
        boolean owner = me.equals(l.getSellerUUID());
        boolean canPay = l.getPrice() <= money;
        String rarityColor = MarketFormat.color(item);

        ui.set("#" + p + "Icon" + i + ".ItemId", item.getItemId());
        ui.set("#" + p + "Qty" + i + ".Text", item.getQuantity() > 1 ? "×" + item.getQuantity() : "");
        ui.set("#" + p + "Name" + i + ".Text", MarketFormat.itemName(item));
        ui.set("#" + p + "Rarity" + i + ".Text", MarketFormat.rarity(item));
        ui.set("#" + p + "Rarity" + i + ".Style.TextColor", rarityColor);
        ui.set("#" + p + "Accent" + i + ".Background", rarityColor);

        String seller, sellerColor;
        if (confirming) {
            seller = "Acheter pour " + MarketFormat.money(l.getPrice()) + " ?";
            sellerColor = "#ffd27a";
        } else if (owner) {
            seller = "Votre annonce  ·  " + MarketFormat.ago(l.getTimestamp());
            sellerColor = m.price;
        } else {
            seller = "Vendu par " + l.getSellerName() + "  ·  " + MarketFormat.ago(l.getTimestamp());
            sellerColor = "#9aa7b8";
        }
        ui.set("#" + p + "Seller" + i + ".Text", seller);
        ui.set("#" + p + "Seller" + i + ".Style.TextColor", sellerColor);

        ui.set("#" + p + "Price" + i + ".Text", MarketFormat.number(l.getPrice()));
        ui.set("#" + p + "Price" + i + ".Style.TextColor", owner || canPay ? m.price : MUTED);
        ui.set("#" + p + "Coin" + i + ".ItemId", GOLD_COIN);

        ui.set("#" + p + "Buy" + i + ".Visible", !owner && !confirming);
        if (!owner) {
            ui.set("#" + p + "BuyLbl" + i + ".Text", canPay ? "Acheter" : "Trop cher");
            ui.set("#" + p + "BuyLbl" + i + ".Style.TextColor", canPay ? m.price : MUTED);
        }
        ui.set("#" + p + "Confirm" + i + ".Visible", !owner && confirming);
        ui.set("#" + p + "Cancel" + i + ".Visible", !owner && confirming);
        ui.set("#" + p + "Remove" + i + ".Visible", (owner || admin) && !confirming);
        ui.set("#" + p + "RemoveLbl" + i + ".Text", owner ? "Retirer" : "Admin");
    }

    /** &lt;mk|mn&gt;_f_&lt;k&gt;, _sort, _prev, _next, _(buy|confirm|cancel|remove)_&lt;i&gt;. */
    public static void handle(String action, Ref<EntityStore> ref, Store<EntityStore> store) {
        Market m = Market.of(action);
        UUID me = Players.uuid(ref, store);
        if (m == null || me == null) return;
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (m.black && !canSeeBlackMarket(pr, data)) return;
        State st = state(m, me);
        String a = action.substring(m.action.length());

        if (a.startsWith("f_")) {
            try {
                int k = Integer.parseInt(a.substring(2));
                if (k >= 0 && k < FILTERS.length) { st.filter = k; st.page = 0; }
            } catch (NumberFormatException ignored) { }
            st.confirm = null;
            return;
        }
        switch (a) {
            case "sort" -> { st.sort = (st.sort + 1) % SORTS.length; st.page = 0; st.confirm = null; return; }
            case "prev" -> { st.page--; st.confirm = null; return; }
            case "next" -> { st.page++; st.confirm = null; return; }
            default -> { }
        }

        int i;
        try { i = Integer.parseInt(a.substring(a.lastIndexOf('_') + 1)); } catch (Exception e) { return; }
        if (i < 0 || i >= st.shown.size()) return;
        ShopListing l = st.shown.get(i);
        String kind = a.substring(0, a.lastIndexOf('_'));
        switch (kind) {
            case "buy" -> {
                long money = data != null ? data.getMoney() : 0;
                if (l.getPrice() > money) {
                    st.status = Outcome.no("Pas assez d'or : il vous manque " + MarketFormat.money(l.getPrice() - money) + ".");
                    st.confirm = null;
                } else {
                    st.confirm = l;
                }
            }
            case "cancel" -> st.confirm = null;
            case "confirm" -> {
                if (st.confirm != l) return;
                st.confirm = null;
                st.status = MarketTrade.buy(l, m.black, me, ref, store);
            }
            case "remove" -> {
                st.confirm = null;
                st.status = MarketTrade.cancel(l, m.black, me, ref, store);
            }
            default -> { }
        }
    }

    /** Nettoyage memoire quand un joueur se deconnecte. */
    public static void cleanupPlayer(UUID uuid) {
        for (Map<UUID, State> s : STATES.values()) s.remove(uuid);
    }
}
