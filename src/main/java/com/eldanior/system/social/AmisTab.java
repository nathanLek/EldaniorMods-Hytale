package com.eldanior.system.social;

import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.fakedata.FakeData;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Onglet « Amis » du menu systeme : panneau #TabAmis de System/SystemPage.ui (scripts/social/gen_social_ui.py).
 *
 * v2 (2026-12-02, « retravaille la fenetre de la liste d'amis ») : tuiles de resume (amis, en ligne, demandes), filtres
 * Tous / En ligne / Hors ligne / Demandes, cartes sur deux colonnes : avatar a initiale + pastille d'etat (vert en ligne,
 * gris hors ligne, turquoise demande), pseudo en couleur (vert, rouge PK, or noble), niveau, classe et monde ou derniere
 * connexion. Actions en icones : Inviter dans le groupe (ami en ligne), Accepter / Refuser (demande), Retirer, qui demande
 * Confirmer / Annuler sur la carte. Pages de ROWS cartes. Les amis fictifs de /es fakedata passent par FakeData.
 */
public final class AmisTab {

    private AmisTab() {}

    /** = ROWS de gen_social_ui.py (2 colonnes x 5). */
    public static final int ROWS = 10;
    /** = FILTERS de gen_social_ui.py. */
    public static final String[] FILTERS = {"Tous", "En ligne", "Hors ligne", "Demandes"};
    private static final String[] EMPTY = {
            "Aucun ami pour le moment. Regardez un joueur et appuyez sur F.",
            "Aucun ami en ligne.",
            "Aucun ami hors ligne.",
            "Aucune demande d'ami en attente."};

    private record Line(UUID uuid, boolean request) {}

    private static final Map<UUID, Integer> PAGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> FILTER = new ConcurrentHashMap<>();
    private static final Map<UUID, List<Line>> SHOWN = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> CONFIRM = new ConcurrentHashMap<>();       // retrait a confirmer
    private static final Map<UUID, Outcome> STATUS = new ConcurrentHashMap<>();     // message de la derniere action

    /** Boutons du panneau et leur action (SystemScreen les lie tous). */
    public static List<String[]> bindings() {
        List<String[]> out = new ArrayList<>();
        for (int k = 0; k < FILTERS.length; k++) out.add(new String[]{"#AmF" + k, "am_f_" + k});
        for (int i = 0; i < ROWS; i++)
            for (String b : new String[]{"Party", "Accept", "Decline", "Remove", "Confirm", "Cancel"})
                out.add(new String[]{"#Am" + b + i, "am_" + b.toLowerCase() + "_" + i});
        out.add(new String[]{"#AmPrev", "am_prev"});
        out.add(new String[]{"#AmNext", "am_next"});
        return out;
    }

    private static List<UUID> sortedFriends(UUID me) {
        List<UUID> friends = Amis.friendsOf(me);
        friends.sort(Comparator.comparing((UUID u) -> !Amis.online(u)).thenComparing(u -> Amis.name(u).toLowerCase()));
        return friends;
    }

    private static List<Line> lines(UUID me, int filter) {
        List<Line> out = new ArrayList<>();
        if (filter == 0 || filter == 3) for (UUID r : Amis.requestsTo(me)) out.add(new Line(r, true));
        if (filter == 3) return out;
        for (UUID f : sortedFriends(me)) {
            boolean on = Amis.online(f);
            if (filter == 1 && !on || filter == 2 && on) continue;
            out.add(new Line(f, false));
        }
        return out;
    }

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr == null) return;
        UUID me = pr.getUuid();
        PlayerLevelData md = store.getComponent(ref, com.eldanior.system.EldaniorSystem.get().getPlayerLevelDataType());

        // ---- resume et filtres
        List<UUID> friends = Amis.friendsOf(me);
        int online = (int) friends.stream().filter(Amis::online).count();
        int asks = Amis.requestsTo(me).size();
        ui.set("#AmStatFriends.Text", String.valueOf(friends.size()));
        ui.set("#AmStatOnline.Text", String.valueOf(online));
        ui.set("#AmStatAsks.Text", String.valueOf(asks));
        int filter = FILTER.getOrDefault(me, 0);
        int[] counts = {friends.size() + asks, online, friends.size() - online, asks};
        for (int k = 0; k < FILTERS.length; k++) {
            ui.set("#AmFOn" + k + ".Visible", k == filter);
            ui.set("#AmFLbl" + k + ".Text", FILTERS[k] + "  " + counts[k]);
            ui.set("#AmFLbl" + k + ".Style.TextColor", k == filter ? "#1a1206" : "#e9eef7");
        }

        // ---- page
        List<Line> all = lines(me, filter);
        int pages = Math.max(1, (all.size() + ROWS - 1) / ROWS);
        int page = Math.clamp(PAGE.getOrDefault(me, 0), 0, pages - 1);
        PAGE.put(me, page);
        List<Line> shown = all.subList(page * ROWS, Math.min(all.size(), (page + 1) * ROWS));
        SHOWN.put(me, new ArrayList<>(shown));

        ui.set("#AmEmpty.Visible", all.isEmpty());
        ui.set("#AmEmpty.Text", EMPTY[filter]);
        Outcome st = STATUS.remove(me);
        ui.set("#AmStatus.Visible", st != null);
        if (st != null) {
            ui.set("#AmStatus.Text", st.message());
            ui.set("#AmStatus.Style.TextColor", st.ok() ? "#8ff0a4" : "#ff9a8f");
        }
        UUID confirm = CONFIRM.get(me);
        for (int i = 0; i < ROWS; i++) {
            boolean on = i < shown.size();
            ui.set("#AmRow" + i + ".Visible", on);
            if (on) card(ui, i, me, md, shown.get(i), shown.get(i).uuid().equals(confirm));
        }
        ui.set("#AmPager.Visible", pages > 1);
        ui.set("#AmPage.Text", (page + 1) + " / " + pages);
    }

    /** Une carte : avatar, pseudo, niveau, ligne d'etat, boutons selon le cas (demande, ami, retrait a confirmer). */
    private static void card(UICommandBuilder ui, int i, UUID me, PlayerLevelData md, Line l, boolean confirming) {
        UUID u = l.uuid();
        String name = Amis.name(u);
        boolean online = Amis.online(u);
        FakeData.Profile fd = FakeData.profile(u);
        SocialActions.Target t = fd == null ? SocialActions.target(u) : null;

        int level = fd != null ? fd.level() : t != null && t.data() != null ? t.data().getLevel()
                : t != null && t.fake() ? com.eldanior.system.guards.FakePlayers.level(u) : 0;
        String nameColor = !online ? "#c4ccd8" : fd != null || (t != null && t.fake()) ? "#e9eef7"
                : t != null ? InteractionJoueurSystem.color(u, t.data()) : "#e9eef7";
        String accent = l.request() ? "#5ad1c8" : online ? "#6fe08a" : "#5b6576";

        ui.set("#AmName" + i + ".Text", name);
        ui.set("#AmName" + i + ".Style.TextColor", nameColor);
        ui.set("#AmInitial" + i + ".Text", name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase());
        ui.set("#AmInitial" + i + ".Style.TextColor", l.request() ? "#5ad1c8" : online ? "#e8b34f" : "#7d8798");
        ui.set("#AmAccent" + i + ".Background", accent);
        ui.set("#AmDotOn" + i + ".Visible", !l.request() && online);
        ui.set("#AmDotOff" + i + ".Visible", !l.request() && !online);
        ui.set("#AmDotReq" + i + ".Visible", l.request());
        ui.set("#AmLvlBox" + i + ".Visible", level > 0);
        if (level > 0) ui.set("#AmLvl" + i + ".Text", "Niv. " + level);

        String info;
        String infoColor = "#9aa7b8";
        if (l.request()) {
            info = "Souhaite devenir votre ami";
            infoColor = "#8fe3dc";
        } else if (confirming) {
            info = "Retirer " + name + " de vos amis ?";
            infoColor = "#ffd27a";
        } else if (online) {
            info = onlineInfo(fd, t);
            infoColor = "#8fd9a0";
        } else {
            info = "Hors ligne  ·  " + ago(Amis.lastSeen(u));
        }
        ui.set("#AmInfo" + i + ".Text", info);
        ui.set("#AmInfo" + i + ".Style.TextColor", infoColor);

        boolean party = !l.request() && !confirming && online && fd == null && t != null && !t.fake()
                && SocialActions.available(me, md, t).contains(SocialActions.Kind.PARTY);
        ui.set("#AmParty" + i + ".Visible", party);
        ui.set("#AmAccept" + i + ".Visible", l.request());
        ui.set("#AmDecline" + i + ".Visible", l.request());
        ui.set("#AmRemove" + i + ".Visible", !l.request() && !confirming);
        ui.set("#AmConfirm" + i + ".Visible", !l.request() && confirming);
        ui.set("#AmCancel" + i + ".Visible", !l.request() && confirming);
    }

    private static String onlineInfo(FakeData.Profile fd, SocialActions.Target t) {
        if (fd != null) return "En ligne  ·  " + fd.className() + "  ·  Eldanior";
        if (t == null) return "En ligne";
        if (t.fake()) return "En ligne  ·  joueur fictif";
        StringBuilder sb = new StringBuilder("En ligne");
        PlayerLevelData d = t.data();
        if (d != null) {
            var cls = com.eldanior.system.classes.ClassManager.get(d.getPlayerClassId());
            sb.append("  ·  ").append(cls != null ? cls.getDisplayName() : "Novice");
        }
        var r = t.playerRef() != null ? t.playerRef().getReference() : null;
        var w = r != null && r.isValid() ? r.getStore().getExternalData().getWorld() : null;
        if (w != null) sb.append("  ·  ").append(w.getName());
        return sb.toString();
    }

    private static String ago(long at) {
        if (at <= 0) return "jamais vu";
        long m = (System.currentTimeMillis() - at) / 60_000L;
        if (m < 2) return "à l'instant";
        if (m < 60) return "vu il y a " + m + " min";
        if (m < 48 * 60) return "vu il y a " + m / 60 + " h";
        return "vu il y a " + m / (24 * 60) + " j";
    }

    /** am_f_&lt;k&gt;, am_prev, am_next, am_(party|accept|decline|remove|confirm|cancel)_&lt;i&gt;. */
    public static void handle(String action, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr == null) return;
        UUID me = pr.getUuid();
        if (action.startsWith("am_f_")) {
            try {
                int k = Integer.parseInt(action.substring(5));
                if (k >= 0 && k < FILTERS.length) { FILTER.put(me, k); PAGE.put(me, 0); }
            } catch (NumberFormatException ignored) { }
            CONFIRM.remove(me);
            return;
        }
        if ("am_prev".equals(action) || "am_next".equals(action)) {
            PAGE.merge(me, "am_next".equals(action) ? 1 : -1, Integer::sum);
            CONFIRM.remove(me);
            return;
        }
        List<Line> shown = SHOWN.get(me);
        int i;
        try { i = Integer.parseInt(action.substring(action.lastIndexOf('_') + 1)); } catch (Exception e) { return; }
        if (shown == null || i < 0 || i >= shown.size()) return;
        Line l = shown.get(i);
        String kind = action.substring(3, action.lastIndexOf('_'));
        CONFIRM.remove(me);
        Outcome o = switch (kind) {
            case "accept", "decline" -> {
                if (!l.request()) yield null;
                boolean a = "accept".equals(kind);
                Outcome r = a ? Amis.accept(me, l.uuid()) : Amis.decline(me, l.uuid());
                PlayerRef other = a && r.ok() ? Universe.get().getPlayer(l.uuid()) : null;
                if (other != null)
                    other.sendMessage(com.hypixel.hytale.server.core.Message.raw(pr.getUsername() + " a accepté votre demande d'ami.").color("#8ff0a4"));
                yield r;
            }
            case "party" -> {
                SocialActions.Target t = SocialActions.target(l.uuid());
                yield t != null ? SocialActions.run(SocialActions.Kind.PARTY, ref, store, t) : Outcome.no(Amis.name(l.uuid()) + " n'est pas en ligne.");
            }
            case "remove" -> { CONFIRM.put(me, l.uuid()); yield null; }   // la carte demande Confirmer / Annuler
            case "confirm" -> Amis.remove(me, l.uuid());
            default -> null;                                                // annuler
        };
        if (o != null) STATUS.put(me, o);
    }
}
