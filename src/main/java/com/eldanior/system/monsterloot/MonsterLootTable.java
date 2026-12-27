package com.eldanior.system.monsterloot;

import com.eldanior.system.util.DataFiles;

import java.util.HashMap;
import java.util.Map;

/** Role exact du monstre -> sa table de butin, lus dans /eldanior/butin_monstres.json (ecrit par scripts/butin/gen_butin.py). */
final class MonsterLootTable {

    private static final Map<String, String> LISTS = load();

    private MonsterLootTable() {
    }

    private static Map<String, String> load() {
        Map<String, String> out = new HashMap<>();
        for (var e : DataFiles.object("/eldanior/butin_monstres.json").entrySet()) out.put(e.getKey(), e.getValue().getAsString());
        return Map.copyOf(out);
    }

    static String listFor(String roleId) {
        return LISTS.get(roleId);
    }

    static int size() {
        return LISTS.size();
    }
}
