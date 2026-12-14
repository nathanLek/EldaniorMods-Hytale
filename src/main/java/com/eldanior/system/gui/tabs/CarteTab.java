package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.boards.WorldBosses;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerPositionTracker;
import com.eldanior.system.territory.ParcelData;
import com.eldanior.system.territory.ParcelManager;
import com.eldanior.system.territory.ParcelType;
import com.eldanior.system.territory.teleport.ContinentalTeleporters;
import com.eldanior.system.util.Players;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.ui.Anchor;
import com.hypixel.hytale.server.core.ui.Value;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Onglet « Carte » du menu Systeme (2026-12-13). Demande de l'utilisateur, d'apres la « World Map » d'un autre serveur :
 * une carte peinte de NOTRE monde ou chaque region est un Marquisat, visible depuis le menu.
 *
 * L'image (Common/UI/Custom/CarteMonde/CarteMonde.png) est peinte hors du jeu par scripts/carte_monde/gen_carte_monde.py a
 * partir de l'export du terrain (WorldMapExport) ; son cadre (bloc -> pixel) est dans /eldanior/carte_monde.json. Le bloc
 * d'interface #TabCarteMonde est genere par scripts/carte_monde/gen_carte_ui.py.
 *
 * Ici, en direct : nom et nombre de joueurs de chaque Marquisat (pose sur la carte), « vous etes ici », Boss Mondial,
 * invasions et failles-donjons ; a droite le Marquisat recommande (le plus peuple, sinon le plus proche), la liste (survol =
 * Marquisat allume sur la carte, clic = fiche : Marquis, joueurs, portail continental, distance), les evenements, la legende.
 * Un seul serveur : pas de « Jouer » ; on voyage par les portails continentaux.
 *
 * v3 (meme jour, « zoomer sur un Marquisat, afficher la capitale, en zoom les Duches, le HUD sur la carte ») : clic sur
 * un Marquisat (carte, liste ou « Zoomer ») = son image de zoom (Zoom<Nom>.png, cadre dans carte_monde.json « zooms »),
 * etiquettes des Duches et des villes qu'il contient, bouton « Royaume » pour revenir ; la capitale (chateau peint au
 * centre du royaume) est etiquetee dans les deux vues ; en bas a gauche, un encart de position facon HUD (lieu, X / Z).
 *
 * v4 (2026-12-14, « zoomer sur la capitale, afficher les villes, le hub pas clair ») : zoom de la capitale (id CAPITAL,
 * etiquette #CmCap ou ligne #CmCapRow), villes et hub nommes dans toutes les vues (au-dessus de leur dessin si un
 * repere de Marquisat est la), hub en bleu clair.
 */
public final class CarteTab {

    private CarteTab() {}

    public static final String PREFIX = "cm_";
    /** = scripts/carte_monde/gen_carte_ui.py (MARKS, EVENTS, DUCHES, TOWNS, MAP_W, MAP_H, ZOOM, ZOOM_LEFT). */
    public static final int MARKS = 12, EVENTS = 8, DUCHES = 8, TOWNS = 8, MAP_W = 990, MAP_H = 796;
    private static final int ZOOM = MAP_H, ZOOM_LEFT = (MAP_W - ZOOM) / 2;
    /** Id du zoom de la capitale dans carte_monde.json (= gen_carte_monde.py, views). */
    private static final String CAPITAL = "capitale";
    private static final String CREAM = "#efe1b2", SLATE = "#8a94a8", GREEN = "#7fd88a", RED = "#e0574a", GOLD = "#f2c45e";

    /**
     * Cadre d'une image : bloc (x, z) -> pixel ((x - x0) / bpp, (z - z0) / bpp), puis unites d'interface de la vue
     * (left, top, dw, dh dans #CmMap). slot = emplacement #CmZ du zoom (-1 : carte du royaume).
     */
    private record Frame(String world, int slot, double x0, double z0, double bpp, int width, int height,
                         int left, int top, int dw, int dh) {
        double ux(double x) { return left + (x - x0) / bpp * dw / width; }
        double uy(double z) { return top + (z - z0) / bpp * dh / height; }
        /** Unites d'interface par bloc. */
        double scale() { return dw / (bpp * width); }
        boolean shows(int ux, int uy) { return ux >= left && uy >= top && ux <= left + dw && uy <= top + dh; }
    }

    private static Frame FRAME;
    /** Zooms par id de Marquisat. */
    private static final Map<String, Frame> ZOOMS = new java.util.HashMap<>();

    static { loadFrames(); }

    private static void loadFrames() {
        try (InputStream in = CarteTab.class.getResourceAsStream("/eldanior/carte_monde.json")) {
            if (in == null) return;
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            String world = o.get("world").getAsString();
            FRAME = frame(world, -1, o, 0, 0, MAP_W, MAP_H);
            if (o.has("zooms"))
                for (var e : o.getAsJsonArray("zooms")) {
                    JsonObject z = e.getAsJsonObject();
                    ZOOMS.put(z.get("id").getAsString(), frame(world, z.get("slot").getAsInt(), z, ZOOM_LEFT, 0, ZOOM, ZOOM));
                }
        } catch (Exception e) {
            EldaniorLogger.error("[Carte] carte_monde.json", e);
        }
    }

    private static Frame frame(String world, int slot, JsonObject o, int left, int top, int dw, int dh) {
        return new Frame(world, slot, o.get("x0").getAsDouble(), o.get("z0").getAsDouble(), o.get("blocksPerPixel").getAsDouble(),
                o.get("width").getAsInt(), o.get("height").getAsInt(), left, top, dw, dh);
    }

    /** Etat de l'onglet par joueur : sous-onglet, Marquisat choisi (= zoome), Marquisat survole (ids de parcelle). */
    private static final class State {
        int page;
        String selected, hovered;
    }

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

    private static State state(PlayerRef pr) {
        return STATES.computeIfAbsent(pr.getUuid(), k -> new State());
    }

    // ------------------------------------------------------------------ liaisons

    public static void bind(UIEventBuilder events) {
        for (int k = 0; k < 3; k++)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#CmTab" + k, EventData.of("Action", PREFIX + "page").append("Param", String.valueOf(k)), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#CmRecGo", EventData.of("Action", PREFIX + "rec"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#CmBack", EventData.of("Action", PREFIX + "back"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#CmCap", EventData.of("Action", PREFIX + "cap"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#CmCapRow", EventData.of("Action", PREFIX + "cap"), false);
        // meme interrupteur que l'onglet Classes : eldanior/classes_sans_survol.txt coupe les survols si le client les refusait
        boolean hover = !java.nio.file.Files.exists(EldaniorSystem.get().getDataDirectory().resolve("classes_sans_survol.txt"));
        for (int i = 0; i < MARKS; i++) {
            String p = String.valueOf(i);
            events.addEventBinding(CustomUIEventBindingType.Activating, "#CmM" + i, EventData.of("Action", PREFIX + "sel").append("Param", p), false);
            events.addEventBinding(CustomUIEventBindingType.Activating, "#CmRow" + i, EventData.of("Action", PREFIX + "sel").append("Param", p), false);
            if (!hover) continue;
            events.addEventBinding(CustomUIEventBindingType.MouseEntered, "#CmRow" + i, EventData.of("Action", PREFIX + "hover").append("Param", p), false);
            events.addEventBinding(CustomUIEventBindingType.MouseExited, "#CmRow" + i, EventData.of("Action", PREFIX + "unhover"), false);
            events.addEventBinding(CustomUIEventBindingType.MouseEntered, "#CmM" + i, EventData.of("Action", PREFIX + "hover").append("Param", p), false);
            events.addEventBinding(CustomUIEventBindingType.MouseExited, "#CmM" + i, EventData.of("Action", PREFIX + "unhover"), false);
        }
    }

    /** Action du panneau (sans le prefixe) ; rend true si seul le halo change (survol : mise a jour legere). */
    public static boolean handle(String action, String param, PlayerRef pr) {
        State st = state(pr);
        List<ParcelData> list = marquisats();
        int i = parse(param);
        switch (action) {
            case "page" -> st.page = Math.clamp(i, 0, 2);
            case "sel" -> {
                if (i >= 0 && i < list.size()) {
                    String id = list.get(i).getId();
                    st.selected = id.equals(st.selected) ? null : id;
                }
            }
            case "rec" -> {
                ParcelData rec = recommended(list, null, counts(list));
                if (rec != null) st.selected = rec.getId();
                st.page = 0;
            }
            case "back" -> st.selected = null;
            case "cap" -> { st.selected = CAPITAL.equals(st.selected) ? null : CAPITAL; st.page = 0; }
            case "hover" -> { st.hovered = i >= 0 && i < list.size() ? list.get(i).getId() : null; return true; }
            case "unhover" -> { st.hovered = null; return true; }
            default -> { }
        }
        return false;
    }

    /** Survol : seuls les halos de la carte changent. */
    public static void glows(UICommandBuilder ui, PlayerRef pr) {
        State st = state(pr);
        List<ParcelData> list = marquisats();
        for (int i = 0; i < MARKS; i++) {
            String id = i < list.size() ? list.get(i).getId() : null;
            ui.set("#CmMOn" + i + ".Visible", id != null && (id.equals(st.selected) || id.equals(st.hovered)));
        }
    }

    // ------------------------------------------------------------------ remplissage

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store, PlayerRef pr) {
        State st = state(pr);
        List<ParcelData> list = marquisats();
        Map<String, Integer> counts = counts(list);
        Vector3d me = position(ref, store);
        boolean sameWorld = FRAME != null && store.getExternalData().getWorld() != null
                && FRAME.world.equals(store.getExternalData().getWorld().getName());
        if (!sameWorld) me = null;

        ui.set("#CmNoMap.Visible", FRAME == null);
        // vue : la carte du royaume, ou le zoom du Marquisat choisi
        ParcelData focus = null;
        for (ParcelData m : list) if (m.getId().equals(st.selected)) focus = m;
        Frame view = focus != null ? ZOOMS.get(focus.getId()) : null;
        boolean capZoom = focus == null && CAPITAL.equals(st.selected) && ZOOMS.containsKey(CAPITAL);
        if (capZoom) view = ZOOMS.get(CAPITAL);
        if (view == null) { view = FRAME; focus = null; }
        boolean zoomed = view != null && view != FRAME;
        ui.set("#CmZoom.Visible", zoomed);
        for (Frame z : ZOOMS.values()) ui.set("#CmZ" + z.slot + ".Visible", zoomed && z == view);
        ui.set("#CmBack.Visible", zoomed);
        ui.set("#CmRealm.Text", realmTitle() + (focus != null ? "  ›  " + displayName(focus) : capZoom ? "  ›  Capitale" : ""));
        ParcelData king = kingdom();
        ui.set("#CmCapRow.Visible", king != null && ZOOMS.containsKey(CAPITAL));
        if (king != null) ui.set("#CmCapRowName.Text", pretty(king.getName()));
        ui.set("#CmCapRowSel.Visible", capZoom);
        List<int[]> markers = new ArrayList<>();
        int online = Universe.get().getPlayers().size();
        ui.set("#CmOnline.Text", online + " en ligne");

        // sous-onglets
        for (int k = 0; k < 3; k++) {
            ui.set("#CmPage" + k + ".Visible", st.page == k);
            ui.set("#CmTabOn" + k + ".Visible", st.page == k);
            ui.set("#CmTabL" + k + ".Style.TextColor", st.page == k ? CREAM : SLATE);
        }

        // Marquisats : reperes de la carte et liste
        ParcelData here = me != null ? ContinentalTeleporters.marquisatAt(FRAME.world, me.x, me.y, me.z) : null;
        for (int i = 0; i < MARKS; i++) {
            ParcelData m = i < list.size() ? list.get(i) : null;
            boolean on = m != null;
            ui.set("#CmRow" + i + ".Visible", on);
            ui.set("#CmRowGap" + i + ".Visible", on);
            if (!on) { ui.set("#CmM" + i + ".Visible", false); continue; }
            int n = counts.getOrDefault(m.getId(), 0);
            String name = displayName(m);
            boolean sel = m.getId().equals(st.selected);
            boolean mine = here != null && here.getId().equals(m.getId());
            ui.set("#CmRowName" + i + ".Text", name);
            ui.set("#CmRowSub" + i + ".Text", players(n) + "  ·  " + lord(m));
            ui.set("#CmRowHere" + i + ".Visible", mine);
            ui.set("#CmRowSel" + i + ".Visible", sel);
            if (view == null || focus != null) { ui.set("#CmM" + i + ".Visible", false); continue; }
            int ux = (int) Math.round(view.ux(cx(m))), uy = (int) Math.round(view.uy(cz(m)));
            boolean visible = view.shows(ux, uy);
            ui.set("#CmM" + i + ".Visible", visible);
            if (!visible) continue;
            anchor(ui, "#CmM" + i, Math.clamp(ux - 120, -60, MAP_W - 180), Math.clamp(uy - 16, 0, MAP_H - 82), 240, 82);
            markers.add(new int[]{ux, uy});
            ui.set("#CmMN" + i + ".Text", name);
            ui.set("#CmMC" + i + ".Text", players(n));
            ui.set("#CmMOn" + i + ".Visible", sel || m.getId().equals(st.hovered));
        }
        ui.set("#CmEmpty.Visible", list.isEmpty());

        // vous etes ici
        boolean pin = false;
        if (me != null) {
            int ux = (int) Math.round(view.ux(me.x)), uy = (int) Math.round(view.uy(me.z));
            pin = view.shows(ux, uy);
            if (pin) anchor(ui, "#CmHere", ux - 12, uy - 32, 24, 32);
        }
        ui.set("#CmHere.Visible", pin);

        capital(ui, view, capZoom ? 2.0 : focus != null ? 1.3 : 1.0);
        duchies(ui, view, focus, markers);
        hud(ui, me, sameWorld);

        // recommande
        ParcelData rec = recommended(list, me, counts);
        ui.set("#CmRec.Visible", rec != null);
        if (rec != null) {
            int n = counts.getOrDefault(rec.getId(), 0);
            ui.set("#CmRecName.Text", displayName(rec));
            ui.set("#CmRecDesc.Text", n > 0 ? "Le plus peuplé en ce moment" : me != null ? "Le plus proche de vous" : "Un Marquisat du royaume");
            ui.set("#CmRecCount.Text", players(n));
        }

        // fiche du Marquisat choisi
        ParcelData sel = null;
        for (ParcelData m : list) if (m.getId().equals(st.selected)) sel = m;
        ui.set("#CmInfo.Visible", sel != null);
        if (sel != null) {
            ui.set("#CmInfoName.Text", displayName(sel));
            ui.set("#CmInfoLord.Text", "Seigneur : " + lord(sel));
            int n = counts.getOrDefault(sel.getId(), 0);
            ui.set("#CmInfoPop.Text", "Joueurs présents : " + n);
            boolean open = ContinentalTeleporters.active(sel) && ContinentalTeleporters.spot(sel) != null;
            ui.set("#CmInfoPortal.Text", ContinentalTeleporters.spot(sel) == null ? "Portail continental : aucun"
                    : open ? "Portail continental : ouvert  ·  " + money(ContinentalTeleporters.price(sel)) + " or le voyage"
                    : "Portail continental : fermé");
            ui.set("#CmInfoPortal.Style.TextColor", open ? GREEN : ContinentalTeleporters.spot(sel) == null ? SLATE : RED);
            ui.set("#CmInfoDist.Text", me == null ? "" : here != null && here.getId().equals(sel.getId()) ? "Vous y êtes."
                    : distance(me, sel));
            List<String> names = new ArrayList<>();
            for (ParcelData d : duchiesOf(sel)) names.add(pretty(d.getName()));
            ui.set("#CmInfoDuchies.Text", names.isEmpty() ? "Aucun Duché." : "Duchés : " + String.join(", ", names));
        }

        events(ui, view);
    }

    // ------------------------------------------------------------------ capitale, Duches, villes, encart de position

    /** Capitale : le chateau peint au centre du royaume ; etiquette sous la colline (chateau plus grand dans un zoom). */
    private static void capital(UICommandBuilder ui, Frame view, double size) {
        ParcelData k = kingdom();
        boolean on = false;
        if (view != null && k != null) {
            int ux = (int) Math.round(view.ux(cx(k))), uy = (int) Math.round(view.uy(cz(k)));
            // = draw_castle de gen_carte_monde.py (CASTLE_K) : base du chateau au centre, colline d'environ 3 x 4,2 px de l'image
            double castle = 4.2 * size * view.dw / view.width;
            on = view.shows(ux, uy);
            if (on) {
                anchor(ui, "#CmCap", ux - 120, uy + (int) Math.round(castle * 2.6), 240, 46);
                ui.set("#CmCapName.Text", pretty(k.getName()) + "  ·  Capitale");
            }
        }
        ui.set("#CmCap.Visible", on);
    }

    /**
     * En zoom de Marquisat : un nom par Duche (au-dessus de son cercle). Dans toutes les vues : un nom par ville ou hub,
     * sous son dessin, ou au-dessus si un repere de Marquisat (markers : centres en unites) le couvrirait.
     */
    private static void duchies(UICommandBuilder ui, Frame view, ParcelData focus, List<int[]> markers) {
        List<ParcelData> ds = focus != null ? duchiesOf(focus) : List.of();
        Map<String, Integer> counts = focus != null ? counts(ds) : Map.of();
        for (int i = 0; i < DUCHES; i++) {
            ParcelData d = i < ds.size() ? ds.get(i) : null;
            boolean on = d != null;
            if (on) {
                int ux = (int) Math.round(view.ux(cx(d))), uy = (int) Math.round(view.uy(cz(d)));
                on = view.shows(ux, uy);
                if (on) {
                    // au-dessus de son cercle en pointilles : le centre est souvent pris par une ville
                    int r = (int) Math.round((d.getMaxX() - d.getMinX() + 1) / 2.0 * view.scale());
                    anchor(ui, "#CmD" + i, ux - 130, Math.max(view.top, uy - r - 44), 260, 46);
                    ui.set("#CmDN" + i + ".Text", pretty(d.getName()));
                    ui.set("#CmDS" + i + ".Text", "Duché  ·  " + players(counts.getOrDefault(d.getId(), 0)));
                }
            }
            ui.set("#CmD" + i + ".Visible", on);
        }
        List<ParcelData> towns = new ArrayList<>();
        if (view != null)
            for (ParcelType t : new ParcelType[]{ParcelType.HUB, ParcelType.CITY})
                for (ParcelData c : ParcelManager.getByType(t))
                    if (view.world.equals(c.getWorld())) towns.add(c);
        for (int i = 0; i < TOWNS; i++) {
            ParcelData c = i < towns.size() ? towns.get(i) : null;
            boolean on = c != null;
            if (on) {
                int ux = (int) Math.round(view.ux(cx(c))), uy = (int) Math.round(view.uy(cz(c)));
                on = view.shows(ux, uy);
                if (on) {
                    boolean hub = c.getType() == ParcelType.HUB;
                    double px = view.dw / (double) view.width;               // unites par pixel de l'image
                    // = gen_carte_monde.py : rayon du dessin 0,7 x celui de la zone, borne a 9..26 px (14..30 pour le hub)
                    double r = Math.clamp((c.getMaxX() - c.getMinX() + 1) / 2.0 / view.bpp * 0.7, hub ? 14 : 9, hub ? 30 : 26) * px;
                    boolean covered = false;
                    for (int[] m : markers) covered |= Math.abs(m[0] - ux) < 90 && uy - m[1] > -30 && uy - m[1] < 70;
                    int top = covered ? uy - (int) Math.round(r * 0.2 + (hub ? r * 3.2 : 14 * px)) - 24
                            : uy + (int) Math.round(r * 0.55) + 2;
                    anchor(ui, "#CmV" + i, ux - 110, Math.max(view.top, top), 220, 22);
                    ui.set("#CmV" + i + ".Text", hub ? "Hub  ·  Arrivée" : pretty(c.getName()));
                    ui.set("#CmV" + i + ".Style.TextColor", hub ? "#9fe3ff" : "#ffffff");
                }
            }
            ui.set("#CmV" + i + ".Visible", on);
        }
    }

    /** Encart facon HUD : ou je suis (Marquisat › lieu le plus precis) et mes coordonnees. */
    private static void hud(UICommandBuilder ui, Vector3d me, boolean sameWorld) {
        if (me == null) {
            ui.set("#CmHudPlace.Text", sameWorld ? "Position inconnue" : "Hors de ce monde");
            ui.set("#CmHudPos.Text", "La carte montre le monde du royaume.");
            return;
        }
        ParcelData at = ParcelManager.getParcelAt(FRAME.world, me.x, me.y, me.z);
        ParcelData m = ContinentalTeleporters.marquisatOf(at);
        String place;
        if (at == null) place = "Terres sauvages";
        else if (m == null) place = pretty(at.getName());
        else place = displayName(m) + (at == m ? "" : "  ›  " + pretty(at.getName()));
        ui.set("#CmHudPlace.Text", place);
        ui.set("#CmHudPos.Text", "X " + Math.round(Math.floor(me.x)) + "   ·   Y " + Math.round(Math.floor(me.y))
                + "   ·   Z " + Math.round(Math.floor(me.z)));
    }

    /** Duches (Territoires) dont le Marquisat est m, par nom. */
    private static List<ParcelData> duchiesOf(ParcelData m) {
        List<ParcelData> out = new ArrayList<>();
        for (ParcelData d : ParcelManager.getByType(ParcelType.TERRITORY))
            if (m.getWorld().equals(d.getWorld()) && ContinentalTeleporters.marquisatOf(d) == m) out.add(d);
        out.sort(Comparator.comparing(d -> pretty(d.getName()), String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    private static ParcelData kingdom() {
        String world = FRAME != null ? FRAME.world : "default";
        for (ParcelData k : ParcelManager.getByType(ParcelType.KINGDOM))
            if (world.equals(k.getWorld())) return k;
        return null;
    }

    private static double cx(ParcelData p) { return (p.getMinX() + p.getMaxX() + 1) / 2.0; }

    private static double cz(ParcelData p) { return (p.getMinZ() + p.getMaxZ() + 1) / 2.0; }

    // ------------------------------------------------------------------ evenements

    private record Ev(char kind, String title, String sub, String world, double x, double z) {}

    private static void events(UICommandBuilder ui, Frame view) {
        List<Ev> evs = new ArrayList<>();
        WorldBosses.Event b = WorldBosses.current();
        if (b != null) {
            long now = System.currentTimeMillis();
            String when = b.isAppeared() ? "Apparu, reste " + WorldBosses.duration(b.getEndAt() - now)
                    : "Apparaît dans " + WorldBosses.duration(b.getSpawnAt() - now);
            evs.add(new Ev('B', "Boss Mondial : " + b.getKind().name(), when + "  ·  " + b.getPlace() + "  ·  niveau " + b.getLevel(),
                    b.getWorld(), b.getX(), b.getZ()));
        }
        for (Object[] r : com.eldanior.system.territory.laws.Invasions.rifts())
            evs.add(new Ev('I', "Invasion", "Faille d'invasion  ·  " + pretty(String.valueOf(r[1])), String.valueOf(r[0]),
                    ((Number) r[2]).doubleValue(), ((Number) r[4]).doubleValue()));
        if (FRAME != null)
            for (Object[] f : com.eldanior.system.failles.FailleManager.markers(FRAME.world))
                evs.add(new Ev('R', "Faille-donjon", String.valueOf(f[6]), FRAME.world, ((Number) f[1]).doubleValue(), ((Number) f[3]).doubleValue()));

        int shown = 0;
        for (int j = 0; j < EVENTS; j++) {
            Ev e = j < evs.size() ? evs.get(j) : null;
            ui.set("#CmEvRow" + j + ".Visible", e != null);
            ui.set("#CmEvGap" + j + ".Visible", e != null);
            boolean onMap = false;
            if (e != null) {
                ui.set("#CmEvTitle" + j + ".Text", e.title);
                ui.set("#CmEvSub" + j + ".Text", e.sub);
                ui.set("#CmEvB" + j + ".Visible", e.kind == 'B');
                ui.set("#CmEvR" + j + ".Visible", e.kind == 'R');
                ui.set("#CmEvI" + j + ".Visible", e.kind == 'I');
                if (view != null && view.world.equals(e.world)) {
                    int ux = (int) Math.round(view.ux(e.x)), uy = (int) Math.round(view.uy(e.z));
                    onMap = view.shows(ux, uy);
                    if (onMap) {
                        anchor(ui, "#CmE" + shown, ux - 14, uy - 14, 28, 28);
                        ui.set("#CmE" + shown + ".TooltipText", e.title + " — " + e.sub);
                        ui.set("#CmEB" + shown + ".Visible", e.kind == 'B');
                        ui.set("#CmER" + shown + ".Visible", e.kind == 'R');
                        ui.set("#CmEI" + shown + ".Visible", e.kind == 'I');
                        ui.set("#CmE" + shown + ".Visible", true);
                        shown++;
                    }
                }
            }
        }
        for (int j = shown; j < EVENTS; j++) ui.set("#CmE" + j + ".Visible", false);
        ui.set("#CmEvEmpty.Visible", evs.isEmpty());
    }

    // ------------------------------------------------------------------ outils

    /** Marquisats (Grands Territoires) du monde de la carte, par nom. */
    private static List<ParcelData> marquisats() {
        List<ParcelData> out = new ArrayList<>();
        String world = FRAME != null ? FRAME.world : "default";
        for (ParcelData p : ParcelManager.getByType(ParcelType.GRAND_TERRITORY))
            if (world.equals(p.getWorld())) out.add(p);
        out.sort(Comparator.comparing(CarteTab::displayName, String.CASE_INSENSITIVE_ORDER));
        return out.size() > MARKS ? out.subList(0, MARKS) : out;
    }

    /** Joueurs en ligne dans chaque Marquisat (position suivie par PlayerPositionTracker). */
    private static Map<String, Integer> counts(List<ParcelData> list) {
        Map<String, Integer> out = new java.util.HashMap<>();
        World w = FRAME != null ? Universe.get().getWorld(FRAME.world) : null;
        if (w == null) return out;
        for (PlayerRef p : Players.playersIn(w)) {
            Vector3d at = PlayerPositionTracker.PLAYER_POSITIONS.get(p.getUuid());
            if (at == null) continue;
            for (ParcelData m : list)
                if (m.contains(at.x, at.y, at.z)) { out.merge(m.getId(), 1, Integer::sum); break; }
        }
        return out;
    }

    /** Le plus peuple ; a egalite (personne), le plus proche du joueur ; sinon le premier. */
    private static ParcelData recommended(List<ParcelData> list, Vector3d me, Map<String, Integer> counts) {
        ParcelData best = null;
        int bestN = 0;
        for (ParcelData m : list) {
            int n = counts.getOrDefault(m.getId(), 0);
            if (n > bestN) { best = m; bestN = n; }
        }
        if (best != null) return best;
        if (me != null) {
            double d = Double.MAX_VALUE;
            for (ParcelData m : list) {
                double dx = (m.getMinX() + m.getMaxX()) / 2.0 - me.x, dz = (m.getMinZ() + m.getMaxZ()) / 2.0 - me.z;
                if (dx * dx + dz * dz < d) { d = dx * dx + dz * dz; best = m; }
            }
            return best;
        }
        return list.isEmpty() ? null : list.getFirst();
    }

    private static Vector3d position(Ref<EntityStore> ref, Store<EntityStore> store) {
        TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
        return t != null ? new Vector3d(t.getPosition()) : null;
    }

    private static String realmTitle() {
        ParcelData k = kingdom();
        if (k == null) return "Le royaume";
        String n = pretty(k.getName());
        return "Royaume " + ("AEIOUYÉÈaeiouyéè".indexOf(n.isEmpty() ? 'x' : n.charAt(0)) >= 0 ? "d'" : "de ") + n;
    }

    /** « Marquisat_Runkandel » -> « Runkandel ». */
    public static String displayName(ParcelData m) {
        return pretty(m.getName().replaceFirst("(?i)^(marquisat|grand_territoire|territoire)[_ ]+", ""));
    }

    private static String pretty(String s) {
        return s == null ? "" : s.replace('_', ' ').trim();
    }

    private static String lord(ParcelData m) {
        String o = m.getOwnerName();
        return o == null || o.isBlank() ? "sans Marquis" : o;
    }

    private static String players(int n) {
        return n == 0 ? "Aucun joueur" : n == 1 ? "1 joueur" : n + " joueurs";
    }

    private static String distance(Vector3d me, ParcelData m) {
        double dx = (m.getMinX() + m.getMaxX() + 1) / 2.0 - me.x, dz = (m.getMinZ() + m.getMaxZ() + 1) / 2.0 - me.z;
        long d = Math.round(Math.hypot(dx, dz));
        String[] dirs = {"est", "sud-est", "sud", "sud-ouest", "ouest", "nord-ouest", "nord", "nord-est"};
        int o = Math.floorMod(Math.round(Math.toDegrees(Math.atan2(dz, dx)) / 45.0), 8);   // nord = -Z
        return "À " + money(d) + " blocs, vers le " + dirs[o] + ".";
    }

    private static String money(long v) {
        return String.format(java.util.Locale.FRANCE, "%,d", v).replace(' ', ' ').replace(' ', ' ');
    }

    private static void anchor(UICommandBuilder ui, String id, int left, int top, int w, int h) {
        Anchor a = new Anchor();
        a.setLeft(Value.of(left));
        a.setTop(Value.of(top));
        a.setWidth(Value.of(w));
        a.setHeight(Value.of(h));
        ui.setObject(id + ".Anchor", a);
    }

    private static int parse(String s) {
        try { return Integer.parseInt(s); } catch (Exception e) { return -1; }
    }

    /** A la deconnexion : rien a garder. */
    public static void forget(UUID uuid) { STATES.remove(uuid); }
}
