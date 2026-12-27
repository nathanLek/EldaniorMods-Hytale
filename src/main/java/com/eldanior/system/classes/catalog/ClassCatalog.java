package com.eldanior.system.classes.catalog;

import com.eldanior.system.classes.models.ClassModel;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.configs.ClassType;
import com.eldanior.system.config.configs.Rarity;
import com.eldanior.system.config.configs.WeaponMastery;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Classes ordinaires (bases, paliers 2 a 5) lues dans /eldanior/catalogue_classes.json, ecrit par
 * scripts/classes/class_catalog.py depuis scripts/classes/classes.json (2026-12-23 : remplace 6 600 lignes de Java generees).
 * Bonus de caracteristiques deja repartis par le script (bareme du palier et de la rarete, profil de la classe).
 * Un nom inconnu (passif, arme renomme sans relancer le script) est ignore avec un avertissement, la classe reste chargee.
 */
public final class ClassCatalog {

    private static final String RESOURCE = "/eldanior/catalogue_classes.json";

    private ClassCatalog() {}

    public static List<ClassModel> all() {
        List<ClassModel> out = new ArrayList<>();
        try (InputStream in = ClassCatalog.class.getResourceAsStream(RESOURCE)) {
            if (in == null) throw new IllegalStateException(RESOURCE + " absent du mod");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement e : root.getAsJsonArray("classes")) {
                try {
                    out.add(model(e.getAsJsonObject()));
                } catch (Exception ex) {
                    EldaniorLogger.error("[Classes] classe illisible dans " + RESOURCE + " : " + e, ex);
                }
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Classes] lecture de " + RESOURCE, e);
        }
        return out;
    }

    private static ClassModel model(JsonObject o) {
        String id = o.get("id").getAsString();
        List<PassiveSkill.Ranked> passives = new ArrayList<>();
        for (JsonElement p : o.getAsJsonArray("passifs")) {
            JsonArray a = p.getAsJsonArray();
            PassiveSkill skill = constant(PassiveSkill.class, a.get(0).getAsString(), id);
            if (skill != null) passives.add(skill.r(a.get(1).getAsInt()));
        }
        List<WeaponMastery> weapons = new ArrayList<>();
        for (String w : strings(o, "armes")) {
            WeaponMastery m = constant(WeaponMastery.class, w, id);
            if (m != null) weapons.add(m);
        }
        JsonArray st = o.getAsJsonArray("stats");
        int[] stats = new int[6];
        for (int i = 0; i < stats.length && i < st.size(); i++) stats[i] = st.get(i).getAsInt();
        return new CatalogClass(id, o.get("nom").getAsString(), o.get("desc").getAsString(),
                Rarity.valueOf(o.get("rar").getAsString()), ClassType.valueOf(o.get("type").getAsString()),
                o.get("palier").getAsInt(), o.get("promo").getAsInt(), List.copyOf(passives), List.copyOf(weapons),
                List.of(strings(o, "next")), stats, strings(o, "runes"), strings(o, "metiers"));
    }

    private static String[] strings(JsonObject o, String key) {
        JsonArray a = o.getAsJsonArray(key);
        String[] out = new String[a == null ? 0 : a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsString();
        return out;
    }

    private static <E extends Enum<E>> E constant(Class<E> type, String name, String classId) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            EldaniorLogger.warn("[Classes] " + classId + " : " + type.getSimpleName() + "." + name + " inconnu (relancer class_catalog.py)");
            return null;
        }
    }
}
