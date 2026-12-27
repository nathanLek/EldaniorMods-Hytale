package com.eldanior.system.bijoux;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import com.hypixel.hytale.server.core.inventory.container.filter.FilterActionType;
import com.hypixel.hytale.server.core.util.BsonUtil;
import org.bson.BsonDocument;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import com.hypixel.hytale.codec.ExtraInfo;

/**
 * Cases de bijoux du joueur (2026-12-01, demande de l'utilisateur : « 4 cases pour installer des items comme bagues,
 * collier afin d'ajouter des effets ou bonus ; cree les objets plus tard »). Grille #ApTrinketGrid de la carte du
 * personnage (menu systeme, gui/tabs/ApercuTab, section "trinket"), a la place des raccourcis.
 *
 * Case 0 : collier (objets Bijou_Collier_*), cases 1 et 2 : bagues (Bijou_Bague_*). La 4e case (talisman) est devenue la
 * zone du familier le 2026-12-06 (demande de l'utilisateur, ApercuTab) : une ancienne sauvegarde de 4 cases est lue sans elle.
 * Objets et effets (2026-12-14) : BijouCatalog (scripts/bijoux/gen_bijoux.py), appliques par CraftBonusSystem et Statuts.
 * Sauvegarde comme la poche dimensionnelle : eldanior_data/bijoux/&lt;uuid&gt;.bson, 2 s apres un changement, a la
 * deconnexion (unload) et a l'arret (saveAll).
 */
public final class Bijoux {

    private Bijoux() {}

    public static final short CAPACITY = 3;
    /** Prefixe d'identifiant accepte par chaque case. */
    public static final String[] SLOT_PREFIX = {"Bijou_Collier_", "Bijou_Bague_", "Bijou_Bague_"};
    /** Nom de chaque case (infobulles, messages). */
    public static final String[] SLOT_NAME = {"Collier", "Bague", "Bague"};

    private static final Map<UUID, Holder> LOADED = new ConcurrentHashMap<>();
    private static Path dir;

    private static final class Holder {
        final SimpleItemContainer items = new SimpleItemContainer(CAPACITY);
        volatile boolean saving;
    }

    public static void init(Path pluginDataDir) {
        dir = pluginDataDir.resolve("eldanior_data").resolve("bijoux");
    }

    /** L'objet va-t-il dans cette case ? */
    public static boolean accepts(short slot, String itemId) {
        return itemId != null && slot >= 0 && slot < CAPACITY && itemId.startsWith(SLOT_PREFIX[slot]);
    }

    /** Les cases de bijoux du joueur (chargees a la premiere demande). */
    public static SimpleItemContainer container(UUID uuid) {
        return uuid == null ? null : LOADED.computeIfAbsent(uuid, Bijoux::load).items;
    }

    private static Holder load(UUID uuid) {
        Holder h = new Holder();
        Path file = dir != null ? dir.resolve(uuid + ".bson") : null;
        if (file != null && Files.exists(file)) {
            try {
                BsonDocument root = BsonUtil.readDocumentNow(file);
                if (root != null && root.containsKey("Slots")) root.getDocument("Slots").forEach((slot, stack) -> {
                    short s = Short.parseShort(slot);
                    if (s >= 0 && s < CAPACITY) h.items.setItemStackForSlot(s, ItemStack.CODEC.decode(stack, new ExtraInfo()));
                });
            } catch (Exception e) {
                EldaniorLogger.error("[Bijoux] chargement " + uuid, e);
            }
        }
        for (short s = 0; s < CAPACITY; s++) {                             // filtres non sauvegardes
            final short slot = s;
            h.items.setSlotFilter(FilterActionType.ADD, s,
                    (com.hypixel.hytale.server.core.inventory.container.filter.ItemSlotFilter) item -> item != null && accepts(slot, item.getId()));
        }
        h.items.registerChangeEvent(_ -> saveLater(uuid, h));
        return h;
    }

    private static void saveLater(UUID uuid, Holder h) {
        if (h.saving) return;
        h.saving = true;
        EldaniorLogger.SCHEDULER.schedule(() -> { h.saving = false; save(uuid, h); }, 2, TimeUnit.SECONDS);
    }

    private static void save(UUID uuid, Holder h) {
        if (dir == null) return;
        try {
            BsonDocument slots = new BsonDocument();
            for (short s = 0; s < CAPACITY; s++) {
                ItemStack stack = h.items.getItemStack(s);
                if (stack != null && !stack.isEmpty()) slots.put(String.valueOf(s), ItemStack.CODEC.encode(stack, new ExtraInfo()));
            }
            BsonDocument root = new BsonDocument("Slots", slots);
            Files.createDirectories(dir);
            BsonUtil.writeDocument(dir.resolve(uuid + ".bson"), root).join();
        } catch (Exception e) {
            EldaniorLogger.error("[Bijoux] sauvegarde " + uuid, e);
        }
    }

    /** Arret du serveur. */
    public static void saveAll() {
        for (Map.Entry<UUID, Holder> e : LOADED.entrySet()) save(e.getKey(), e.getValue());
    }

    /** Deconnexion : sauvees et dechargees. */
    public static void unload(UUID uuid) {
        Holder h = LOADED.remove(uuid);
        if (h != null) save(uuid, h);
    }
}
