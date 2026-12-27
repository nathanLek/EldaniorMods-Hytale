package com.eldanior.system.ateliers;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.skills.skillsInteraction.Metier;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.inventory.MaterialQuantity;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Catalogue des ateliers des PNJ Artisans (2026-12-06) : onglets, categories et recettes, lus dans /eldanior/ateliers.json,
 * genere par scripts/ateliers/gen_recettes.py (source unique : recettes du jeu reparties par metier, chaines d'objets
 * intermediaires, blocs du jeu sans recette, pilules...). Niveau, XP et duree y sont deja calcules.
 *
 * Au chargement, une recette dont l'objet fabrique ou un ingredient n'existe pas dans le jeu est ecartee (journal).
 * Ingredient « #Type » : type de ressource du jeu (Fuel, Wood_Oak_Trunk, Rock_Stone...).
 */
public final class AtelierRecipes {

    private AtelierRecipes() {}

    /** Une recette d'atelier. seconds : duree d'un lot (ateliers a temps). */
    public record Entry(String id, MaterialQuantity[] inputs, String output, int outputQty, int level, int xp, float seconds) {}

    /** Onglet : nom, icone, metier a parchemin qui l'ouvre (null : aucun), categories. */
    public record Tab(String label, String icon, Metier key, List<Cat> cats) {}

    public record Cat(String label, List<Entry> entries) {}

    private static volatile Map<Atelier, List<Tab>> index;
    private static final Map<String, Entry> BY_ID = new HashMap<>();
    private static final Map<String, Entry> BY_OUTPUT = new HashMap<>();

    public static List<Tab> tabs(Atelier a) {
        List<Tab> t = index().get(a);
        return t != null ? t : List.of();
    }

    /** Recettes de l'onglet, par categorie. */
    public static List<List<Entry>> of(Atelier a, int tab) {
        List<Tab> tabs = tabs(a);
        if (tab < 0 || tab >= tabs.size()) return List.of();
        List<List<Entry>> out = new ArrayList<>();
        for (Cat c : tabs.get(tab).cats()) out.add(c.entries());
        return out;
    }

    /** Toutes les recettes d'un atelier (tous onglets). */
    public static List<Entry> all(Atelier a) {
        List<Entry> out = new ArrayList<>();
        for (Tab t : tabs(a)) for (Cat c : t.cats()) out.addAll(c.entries());
        return out;
    }

    public static Entry byId(String id) {
        index();
        return BY_ID.get(id);
    }

    /** Premiere recette d'atelier qui fabrique cet objet (XP des etablis du jeu), null sinon. */
    public static Entry byOutput(String out) {
        index();
        return out != null ? BY_OUTPUT.get(out) : null;
    }

    /** Atelier d'une recette (identifiant « ATELIER:objet »). */
    public static Atelier atelierOf(Entry e) {
        int i = e != null ? e.id().indexOf(':') : -1;
        return i > 0 ? Atelier.ofArg(e.id().substring(0, i)) : null;
    }

    /**
     * Charge les recettes en arriere-plan au demarrage. Sinon la premiere ouverture d'un atelier lisait les 3 000 recettes
     * sur le thread du monde : jusqu'a 151 ms de gel pour tous les joueurs (logs du 2026-12-15).
     */
    public static void preload() {
        try { index(); } catch (Exception e) { EldaniorLogger.error("[Ateliers] prechargement", e); }
    }

    private static Map<Atelier, List<Tab>> index() {
        Map<Atelier, List<Tab>> idx = index;
        if (idx != null) return idx;
        synchronized (AtelierRecipes.class) {
            if (index != null) return index;
            idx = load();
            index = idx;
            return idx;
        }
    }

    private static Map<Atelier, List<Tab>> load() {
        Map<Atelier, List<Tab>> out = new EnumMap<>(Atelier.class);
        int total = 0, skipped = 0;
        try (InputStream in = AtelierRecipes.class.getResourceAsStream("/eldanior/ateliers.json")) {
            if (in == null) throw new IllegalStateException("/eldanior/ateliers.json absent du mod");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject ateliers = root.getAsJsonObject("ateliers");
            for (Atelier a : Atelier.values()) {
                JsonArray tabs = ateliers.has(a.name()) ? ateliers.getAsJsonArray(a.name()) : new JsonArray();
                List<Tab> tabList = new ArrayList<>();
                for (JsonElement te : tabs) {
                    JsonObject t = te.getAsJsonObject();
                    List<Cat> cats = new ArrayList<>();
                    for (JsonElement ce : t.getAsJsonArray("cats")) {
                        JsonObject c = ce.getAsJsonObject();
                        List<Entry> entries = new ArrayList<>();
                        for (JsonElement re : c.getAsJsonArray("r")) {
                            Entry e = entry(re.getAsJsonObject());
                            if (e == null) { skipped++; continue; }
                            entries.add(e);
                            BY_ID.put(e.id(), e);
                            BY_OUTPUT.putIfAbsent(e.output(), e);
                        }
                        total += entries.size();
                        cats.add(new Cat(c.get("label").getAsString(), List.copyOf(entries)));
                    }
                    Metier key = null;
                    if (t.has("key") && !t.get("key").isJsonNull()) {
                        try { key = Metier.valueOf(t.get("key").getAsString()); } catch (IllegalArgumentException ignored) { }
                    }
                    tabList.add(new Tab(t.get("label").getAsString(), t.get("icon").getAsString(), key, List.copyOf(cats)));
                }
                out.put(a, List.copyOf(tabList));
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Ateliers] lecture de /eldanior/ateliers.json", e);
            for (Atelier a : Atelier.values()) out.putIfAbsent(a, List.of());
        }
        EldaniorLogger.info("[Ateliers] " + total + " recettes dans " + Atelier.values().length + " ateliers"
                + (skipped > 0 ? " (" + skipped + " ecartees : objet absent du jeu)" : ""));
        return out;
    }

    private static Entry entry(JsonObject r) {
        String outId = r.get("out").getAsString();
        if (Item.getAssetMap().getAsset(outId) == null) return null;
        JsonArray ins = r.getAsJsonArray("in");
        MaterialQuantity[] inputs = new MaterialQuantity[ins.size()];
        for (int i = 0; i < ins.size(); i++) {
            JsonArray m = ins.get(i).getAsJsonArray();
            String id = m.get(0).getAsString();
            int q = Math.max(1, m.get(1).getAsInt());
            if (id.startsWith("#")) inputs[i] = new MaterialQuantity(null, id.substring(1), null, q, null);
            else {
                if (Item.getAssetMap().getAsset(id) == null) return null;
                inputs[i] = new MaterialQuantity(id, null, null, q, null);
            }
        }
        return new Entry(r.get("id").getAsString(), inputs, outId, Math.max(1, r.get("q").getAsInt()),
                r.get("l").getAsInt(), r.get("x").getAsInt(), r.get("s").getAsFloat());
    }
}
