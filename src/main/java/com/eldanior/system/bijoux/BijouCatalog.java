package com.eldanior.system.bijoux;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.statuts.StatutType;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Catalogue des bijoux (2026-12-14) : colliers et bagues des cases de bijoux (Bijoux), lus dans /eldanior/bijoux.json, ecrit
 * par scripts/bijoux/gen_bijoux.py depuis scripts/bijoux/conception.py (ne jamais ecrire un bijou en Java).
 *
 * Effets d'un bijou porte :
 *  - bonus : caracteristiques et protections au format de l'equipement fabrique (« FOR:20,CRIT:1.5 »), ajoutes par
 *    CraftBonusSystem au meme cumul que l'equipement (memes plafonds) ;
 *  - resist : chance de resister a un statut (Statuts.apply), 100 = immunite ; groupes MALEDICTIONS et COMBAT ;
 *  - dureeMal / dureeCombat : duree des statuts subis en moins ; xp, soins, mana : % en plus ; coutRunes : % de mana rendu.
 * La meme bague portee deux fois ne compte qu'une fois.
 */
public final class BijouCatalog {

    private BijouCatalog() {}

    /** Plafond de la baisse de duree des statuts par les bijoux, en %. */
    public static final float DURATION_CAP = 60f;

    /** Une ligne de la fiche : texte et genre (stat, prot, resist, special). */
    public record Line(String text, String kind) {}

    public record Def(String id, String nom, int rarete, String texte, String bonus, Map<String, Float> resist,
                      float dureeMal, float dureeCombat, float xp, float soins, float mana, float coutRunes, List<Line> lines) {}

    /** Ce que donnent les bijoux portes, cumules. Garde (non sauvegarde) dans PlayerLevelData par CraftBonusSystem. */
    public static final class Effects {
        /** Chance (0 a 1) de resister a chaque statut, et le bijou qui en donne le plus (message). */
        private final Map<StatutType, Float> chance = new EnumMap<>(StatutType.class);
        private final Map<StatutType, String> source = new EnumMap<>(StatutType.class);
        public float dureeMal, dureeCombat, xp, soins, mana, coutRunes;

        public float resistChance(StatutType t) { return chance.getOrDefault(t, 0f); }

        public String resistSource(StatutType t) { return source.getOrDefault(t, "Vos bijoux"); }

        /** Part de la duree retiree (0 a 0,6). */
        public float durationCut(boolean malediction) {
            return Math.min(DURATION_CAP, malediction ? dureeMal : dureeCombat) / 100f;
        }
    }

    private static volatile Map<String, Def> defs;

    public static Map<String, Def> all() {
        Map<String, Def> d = defs;
        if (d != null) return d;
        synchronized (BijouCatalog.class) {
            if (defs == null) defs = load();
            return defs;
        }
    }

    public static Def get(String itemId) { return itemId == null ? null : all().get(itemId); }

    private static Map<String, Def> load() {
        Map<String, Def> out = new LinkedHashMap<>();
        try (InputStream in = BijouCatalog.class.getResourceAsStream("/eldanior/bijoux.json")) {
            if (in == null) throw new IllegalStateException("/eldanior/bijoux.json absent du mod");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement e : root.getAsJsonArray("bijoux")) {
                JsonObject o = e.getAsJsonObject();
                Map<String, Float> resist = new LinkedHashMap<>();
                for (Map.Entry<String, JsonElement> r : o.getAsJsonObject("resist").entrySet()) resist.put(r.getKey(), r.getValue().getAsFloat());
                List<Line> lines = new ArrayList<>();
                for (JsonElement l : o.getAsJsonArray("lignes"))
                    lines.add(new Line(l.getAsJsonObject().get("t").getAsString(), l.getAsJsonObject().get("g").getAsString()));
                Def d = new Def(o.get("id").getAsString(), o.get("nom").getAsString(), o.get("rarete").getAsInt(),
                        o.get("texte").getAsString(), o.get("bonus").getAsString(), Map.copyOf(resist),
                        o.get("dureeMal").getAsFloat(), o.get("dureeCombat").getAsFloat(), o.get("xp").getAsFloat(),
                        o.get("soins").getAsFloat(), o.get("mana").getAsFloat(), o.get("coutRunes").getAsFloat(), List.copyOf(lines));
                out.put(d.id(), d);
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Bijoux] lecture de /eldanior/bijoux.json", e);
        }
        return Map.copyOf(out);
    }

    /** Effets cumules des bijoux portes (ids des objets dans les cases, doublons comptes une fois), null si aucun. */
    public static Effects effects(Collection<String> worn) {
        Effects fx = null;
        for (String id : new LinkedHashSet<>(worn)) {
            Def d = get(id);
            if (d == null) continue;
            if (fx == null) fx = new Effects();
            for (Map.Entry<String, Float> r : d.resist().entrySet()) {
                float p = Math.max(0f, Math.min(100f, r.getValue())) / 100f;
                for (StatutType t : targets(r.getKey())) {
                    float before = fx.chance.getOrDefault(t, 0f);
                    fx.chance.put(t, 1f - (1f - before) * (1f - p));                 // sources combinees
                    if (p > before) fx.source.put(t, d.nom());
                }
            }
            fx.dureeMal += d.dureeMal();
            fx.dureeCombat += d.dureeCombat();
            fx.xp += d.xp();
            fx.soins += d.soins();
            fx.mana += d.mana();
            fx.coutRunes += d.coutRunes();
        }
        return fx;
    }

    /** Statuts vises par une cle de resistance : un statut, MALEDICTIONS ou COMBAT. */
    private static List<StatutType> targets(String key) {
        List<StatutType> out = new ArrayList<>();
        for (StatutType t : StatutType.values()) {
            boolean curse = t.def().malediction;
            if (key.equals(t.name()) || ("MALEDICTIONS".equals(key) && curse) || ("COMBAT".equals(key) && !curse)) out.add(t);
        }
        return out;
    }
}
