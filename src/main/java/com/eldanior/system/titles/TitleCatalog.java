package com.eldanior.system.titles;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.configs.Rarity;
import com.eldanior.system.titles.enums.TitleCategory;
import com.eldanior.system.titles.models.TitleModel;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lecture de /eldanior/titres.json (refonte des titres du 2026-12-20), ecrit par scripts/titres/gen_titres.py depuis
 * scripts/titres/conception.py. Ordre du fichier conserve (ordre de la liste de l'onglet Titres).
 */
public final class TitleCatalog {

    private TitleCatalog() {}

    public static Map<String, TitleModel> load() {
        Map<String, TitleModel> out = new LinkedHashMap<>();
        try (InputStream in = TitleCatalog.class.getResourceAsStream("/eldanior/titres.json")) {
            if (in == null) throw new IllegalStateException("/eldanior/titres.json absent du mod");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement e : root.getAsJsonArray("titres")) {
                TitleModel t = title(e.getAsJsonObject());
                out.put(t.getId(), t);
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Titres] lecture de /eldanior/titres.json", e);
        }
        return out;
    }

    private static TitleModel title(JsonObject o) {
        List<TitleModel.Rank> ranks = new ArrayList<>();
        for (JsonElement r : o.getAsJsonArray("ranks")) ranks.add(rank(r.getAsJsonObject()));
        TitleModel.Trial trial = null;
        if (o.has("trial") && o.get("trial").isJsonObject()) {
            JsonObject t = o.getAsJsonObject("trial");
            trial = new TitleModel.Trial(str(t, "desc"), conds(t.getAsJsonArray("c")), strings(t.get("reset")));
        }
        JsonElement m = o.get("metric");
        return new TitleModel(o.get("id").getAsString(), TitleCategory.of(str(o, "cat")),
                m != null && m.isJsonObject() ? cond(m.getAsJsonObject()) : null, ranks,
                bool(o, "rev"), bool(o, "hidden"), bool(o, "special"), str(o, "hint"),
                strOrNull(o, "held"), strOrNull(o, "first"), strOrNull(o, "aff"), trial);
    }

    private static TitleModel.Rank rank(JsonObject r) {
        int[] bonus = new int[6];
        JsonArray b = r.getAsJsonArray("bonus");
        for (int i = 0; i < 6 && b != null && i < b.size(); i++) bonus[i] = b.get(i).getAsInt();
        List<TitleModel.Fx> fx = new ArrayList<>();
        if (r.has("fx")) for (JsonElement f : r.getAsJsonArray("fx")) {
            JsonArray a = f.getAsJsonArray();
            fx.add(new TitleModel.Fx(a.get(0).getAsString(), a.get(1).getAsString().toLowerCase(), a.get(2).getAsDouble()));
        }
        String passive = null;
        int passiveRank = 0;
        if (r.has("passif")) {
            JsonArray p = r.getAsJsonArray("passif");
            passive = p.get(0).getAsString();
            passiveRank = p.get(1).getAsInt();
        }
        Rarity[] rs = Rarity.values();
        int rar = r.get("rar").getAsInt();
        return new TitleModel.Rank(str(r, "nom"), rs[Math.max(0, Math.min(rs.length - 1, rar))], r.get("n").getAsDouble(),
                str(r, "desc"), str(r, "lore"), bonus, List.copyOf(fx), passive, passiveRank,
                r.has("req") ? conds(r.getAsJsonArray("req")) : List.of());
    }

    private static List<TitleModel.Cond> conds(JsonArray a) {
        List<TitleModel.Cond> out = new ArrayList<>();
        if (a != null) for (JsonElement e : a) out.add(cond(e.getAsJsonObject()));
        return List.copyOf(out);
    }

    private static TitleModel.Cond cond(JsonObject q) {
        return new TitleModel.Cond(str(q, "t"), List.copyOf(strings(q.get("k"))), q.has("n") ? q.get("n").getAsDouble() : 0,
                "le".equals(str(q, "op")));
    }

    private static List<String> strings(JsonElement e) {
        List<String> out = new ArrayList<>();
        if (e == null || e.isJsonNull()) return out;
        if (e.isJsonArray()) for (JsonElement x : e.getAsJsonArray()) out.add(x.getAsString());
        else out.add(e.getAsString());
        return out;
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && !e.isJsonNull() ? e.getAsString() : "";
    }

    private static String strOrNull(JsonObject o, String k) {
        String s = str(o, k);
        return s.isEmpty() ? null : s;
    }

    private static boolean bool(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e != null && !e.isJsonNull() && e.getAsBoolean();
    }
}
