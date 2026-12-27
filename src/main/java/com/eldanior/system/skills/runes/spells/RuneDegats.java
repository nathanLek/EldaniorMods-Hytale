package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.util.DataFiles;

import java.util.HashMap;
import java.util.Map;

/**
 * Coefficient de rarete et nature (1 = physique / Force, 0 = magique / Intelligence) de chaque sort de rune, lus dans
 * /eldanior/degats_runes.json, ecrit par scripts/equilibrage/gen_degats_runes.py depuis les fichiers des runes.
 */
final class RuneDegats {
    private RuneDegats() {}

    static final Map<String, float[]> TABLE = load();

    private static Map<String, float[]> load() {
        Map<String, float[]> out = new HashMap<>();
        for (var e : DataFiles.object("/eldanior/degats_runes.json").entrySet()) {
            var a = e.getValue().getAsJsonArray();
            out.put(e.getKey(), new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat()});
        }
        return Map.copyOf(out);
    }
}
