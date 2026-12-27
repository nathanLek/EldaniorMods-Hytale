package com.eldanior.system.config.configs;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.server.core.inventory.ItemStack;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tables de butin des coffres sans profil (or, cles de boss, anciens coffres de donjon). Identifiant, delai et objets sont
 * lus dans /eldanior/tables_butin.txt (2026-12-23 : 3 900 lignes de donnees sorties du Java ; meme syntaxe de lignes, les
 * scripts qui les editent n'ont change que de chemin).
 */
public enum LootTableConfig {

    DUNGEON_CHEST,
    DUNGEON_COMMON_CHEST,
    LEGENDARY_CHEST,
    GOLD_CHEST,
    DEFAULT,
    DUNGEON_TIER1_CHEST,
    DUNGEON_TIER2_CHEST,
    DUNGEON_TIER3_CHEST,
    DUNGEON_TIER4_CHEST,
    DUNGEON_BOSS_CHEST,
    CLE_BOSS_ED,
    CLE_BOSS_CB,
    CLE_BOSS_A,
    CLE_BOSS_S;

    private static final String RESOURCE = "/eldanior/tables_butin.txt";
    private static final Pattern HEADER = Pattern.compile("^\\s*([A-Z0-9_]+)\\(\"([^\"]+)\",\\s*(\\d+)\\s*,");
    private static final Pattern ENTRY = Pattern.compile(
            "new LootEntry\\(\"([^\"]+)\",\\s*(\\d+),\\s*(\\d+),\\s*(\\d+),\\s*([0-9.]+)\\)");

    /** Tables lues au premier usage (une constante d'enum ne peut pas lire un champ statique dans son constructeur). */
    private static final class Tables {
        static final Map<LootTableConfig, Table> ALL = load();
    }

    private record Table(String id, long cooldownSeconds, LootEntry[] entries) {}

    private static Map<LootTableConfig, Table> load() {
        Map<LootTableConfig, Table> out = new EnumMap<>(LootTableConfig.class);
        try (InputStream in = LootTableConfig.class.getResourceAsStream(RESOURCE)) {
            if (in == null) throw new IllegalStateException(RESOURCE + " absent du mod");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            LootTableConfig cur = null;
            String id = null;
            long cooldown = 0;
            List<LootEntry> entries = new ArrayList<>();
            for (String line; (line = r.readLine()) != null; ) {
                int cut = line.indexOf("//");
                if (cut >= 0) line = line.substring(0, cut);
                Matcher h = HEADER.matcher(line);
                if (h.find()) {
                    if (cur != null) out.put(cur, new Table(id, cooldown, entries.toArray(LootEntry[]::new)));
                    cur = valueOf(h.group(1));
                    id = h.group(2);
                    cooldown = Long.parseLong(h.group(3));
                    entries.clear();
                }
                Matcher e = ENTRY.matcher(line);
                while (e.find()) entries.add(new LootEntry(e.group(1), Integer.parseInt(e.group(2)), Integer.parseInt(e.group(3)),
                        Integer.parseInt(e.group(4)), Double.parseDouble(e.group(5))));
            }
            if (cur != null) out.put(cur, new Table(id, cooldown, entries.toArray(LootEntry[]::new)));
        } catch (Exception e) {
            EldaniorLogger.error("[Butin] lecture de " + RESOURCE, e);
        }
        for (LootTableConfig t : values()) {
            if (!out.containsKey(t)) {
                EldaniorLogger.warn("[Butin] table " + t + " absente de " + RESOURCE);
                out.put(t, new Table(t.name().toLowerCase(), 900, new LootEntry[0]));
            }
        }
        return out;
    }

    private Table table() {
        return Tables.ALL.get(this);
    }

    public String getTableId() {
        return table().id();
    }

    public long getCooldownMillis() {
        return table().cooldownSeconds() * 1000L;
    }

    public List<ItemStack> generateLoot(long seed) {
        Random rng = new Random(seed);
        List<ItemStack> result = new ArrayList<>();
        for (LootEntry entry : table().entries()) {
            if (rng.nextDouble() * 100.0 < entry.dropChance()) {
                int quantity = entry.minQuantity();
                if (entry.maxQuantity() > entry.minQuantity()) {
                    quantity += rng.nextInt(entry.maxQuantity() - entry.minQuantity() + 1);
                }
                result.add(new ItemStack(entry.itemId(), quantity));
            }
        }
        return result;
    }

    public static LootTableConfig getById(String tableId) {
        for (LootTableConfig table : values()) {
            if (table.getTableId().equalsIgnoreCase(tableId)) {
                return table;
            }
        }
        return DEFAULT;
    }

    public record LootEntry(String itemId, int maxStack, int minQuantity, int maxQuantity, double dropChance) {
    }
}
