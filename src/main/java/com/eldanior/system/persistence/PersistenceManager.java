package com.eldanior.system.persistence;

import com.eldanior.system.classement.ClassementManager;
import com.eldanior.system.guild.Guild;
import com.eldanior.system.guild.GuildManager;
import com.eldanior.system.shop.ShopManager;
import com.eldanior.system.territory.ParcelManager;
import com.eldanior.system.titles.nobility.family.FamilyManager;
import com.eldanior.system.titles.nobility.family.KnightOrder;
import com.eldanior.system.titles.nobility.family.KnightOrderManager;
import com.eldanior.system.titles.nobility.family.NobleFamilyModel;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.PersistenceUtils;
import com.eldanior.system.economy.TransactionLogger;
import com.hypixel.hytale.server.core.inventory.ItemStack;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class PersistenceManager {

    private static Path dataDir;
    private static java.util.Timer autoSaveTimer;

    public static void init(Path pluginDataDir) {
        dataDir = pluginDataDir.resolve("eldanior_data");
        try {
            Files.createDirectories(dataDir);
        } catch (IOException e) {
            EldaniorLogger.error("[Persistence] Impossible de creer le dossier: " + e.getMessage());
        }
        load();

        // Initialiser le logger de transactions
        TransactionLogger.init(dataDir);

        // Autosave toutes les 5 minutes
        autoSaveTimer = new java.util.Timer("EldaniorAutoSave", true);
        autoSaveTimer.scheduleAtFixedRate(new java.util.TimerTask() {
            @Override
            public void run() {
                saveAll();
            }
        }, 5 * 60 * 1000L, 5 * 60 * 1000L);

        EldaniorLogger.info("Persistence initialisee (" + dataDir + ") - Autosave: 5min");
    }

    public static void shutdown() {
        if (autoSaveTimer != null) {
            autoSaveTimer.cancel();
            autoSaveTimer = null;
        }
    }

    // ==================== SAVE ====================

    public static void saveAll() {
        try {
            saveGuilds();
            saveFamilies();
            saveKnightOrders();
            saveClassements();
            saveShop();
            saveHierarchies();
            com.eldanior.system.territory.ParcelManager.saveAll();
            EldaniorLogger.info("[Persistence] Donnees sauvegardees !");
        } catch (Exception e) {
            EldaniorLogger.error("[Persistence] Erreur de sauvegarde: " + e.getMessage());
            EldaniorLogger.error("PersistenceManager", e);
        }
    }

    /** Ordres de chevalerie et hierarchies (titres conferes) : sauvegarde immediate apres un geste chez l'intendant (2026-11-18). */
    public static synchronized void saveOrdersAndTitles() {
        try {
            saveKnightOrders();
            saveHierarchies();
        } catch (Exception e) {
            EldaniorLogger.error("[Persistence] ordres et titres", e);
        }
    }

    private static void saveGuilds() throws IOException {
        Properties props = new Properties();
        props.setProperty("_version", "1");
        int count = 0;
        for (Guild guild : GuildManager.getAll()) {
            String prefix = guild.getId();
            props.setProperty(prefix + ".name", guild.getName());
            props.setProperty(prefix + ".tag", guild.getTag());
            props.setProperty(prefix + ".founder", guild.getFounderUUID().toString());
            props.setProperty(prefix + ".founderName", guild.getFounderName());
            props.setProperty(prefix + ".treasury", String.valueOf(guild.getTreasury()));
            props.setProperty(prefix + ".contribution", String.valueOf(guild.getContribution()));
            props.setProperty(prefix + ".mobKills", String.valueOf(guild.getTotalMobKills()));
            props.setProperty(prefix + ".pvpKills", String.valueOf(guild.getTotalPlayerKills()));
            props.setProperty(prefix + ".deaths", String.valueOf(guild.getTotalDeaths()));

            props.setProperty(prefix + ".openRecruitment", String.valueOf(guild.isOpenRecruitment()));
            StringBuilder upgrades = new StringBuilder();                                     // ameliorations (GuildUpgrade)
            for (com.eldanior.system.guild.GuildUpgrade u : com.eldanior.system.guild.GuildUpgrade.values())
                upgrades.append(upgrades.length() > 0 ? "," : "").append(guild.getUpgrade(u));
            props.setProperty(prefix + ".upgrades", upgrades.toString());

            // Members as comma-separated UUIDs
            StringBuilder members = new StringBuilder();
            for (UUID uuid : guild.getMembers()) {
                if (members.length() > 0) members.append(",");
                members.append(uuid.toString());
            }
            props.setProperty(prefix + ".members", members.toString());
            props.setProperty(prefix + ".roster", guild.rosterToString());          // fiches des membres (2026-12-03)
            count++;
        }
        props.setProperty("_count", String.valueOf(count));

        PersistenceUtils.writeAtomicWithBackup(dataDir.resolve("guilds.properties"), props, "Guild data (full persistence)");
    }

    private static void saveFamilies() throws IOException {
        Properties props = new Properties();
        props.setProperty("_version", "1");
        for (NobleFamilyModel family : FamilyManager.getAll()) {
            FamilyManager.FamilyRuntimeData runtime = FamilyManager.getRuntimeData(family.getId());
            props.setProperty(family.getId() + ".treasury", String.valueOf(runtime.getTreasury()));
            props.setProperty(family.getId() + ".contribution", String.valueOf(runtime.getContribution()));
            Set<UUID> elders = FamilyManager.getElders(family.getId());
            if (!elders.isEmpty()) {
                props.setProperty(family.getId() + ".elders", elders.stream().map(UUID::toString).collect(java.util.stream.Collectors.joining(",")));
            }
            Map<UUID, String> merchants = FamilyManager.getMerchants(family.getId());
            if (!merchants.isEmpty()) {
                props.setProperty(family.getId() + ".merchants", merchants.entrySet().stream()
                        .map(e -> e.getKey() + ":" + e.getValue().replace(",", "").replace(":", ""))
                        .collect(java.util.stream.Collectors.joining(",")));
            }
        }
        // Sauvegarder les familles prises
        StringBuilder taken = new StringBuilder();
        for (NobleFamilyModel family : FamilyManager.getAll()) {
            if (FamilyManager.isFamilyTaken(family.getId())) {
                if (taken.length() > 0) taken.append(",");
                taken.append(family.getId());
            }
        }
        props.setProperty("_takenFamilies", taken.toString());
        PersistenceUtils.writeAtomicWithBackup(dataDir.resolve("families.properties"), props, "Family treasury & contribution data");
    }

    private static void saveKnightOrders() throws IOException {
        Properties props = new Properties();
        props.setProperty("_version", "1");
        int count = 0;
        for (KnightOrder order : KnightOrderManager.getAll()) {
            String prefix = order.getId();
            props.setProperty(prefix + ".name", order.getName());
            props.setProperty(prefix + ".motto", order.getMotto());
            props.setProperty(prefix + ".familyId", order.getFamilyId());
            props.setProperty(prefix + ".capitaineUUID", order.getCapitaineUUID().toString());
            props.setProperty(prefix + ".capitaineName", order.getCapitaineName());
            props.setProperty(prefix + ".totalKills", String.valueOf(order.getTotalKills()));

            UUID ltUUID = order.getLieutenantUUID();
            if (ltUUID != null) {
                props.setProperty(prefix + ".lieutenantUUID", ltUUID.toString());
                props.setProperty(prefix + ".lieutenantName", order.getLieutenantName() != null ? order.getLieutenantName() : "");
            }

            String territory = order.getTerritoryId();
            if (territory != null) {
                props.setProperty(prefix + ".territoryId", territory);
            }

            // Members as comma-separated UUIDs
            StringBuilder members = new StringBuilder();
            for (UUID uuid : order.getMembers()) {
                if (members.length() > 0) members.append(",");
                members.append(uuid.toString());
            }
            props.setProperty(prefix + ".members", members.toString());
            // Rangs et noms des membres (hierarchie a sept rangs, 2026-11-18)
            StringBuilder ranks = new StringBuilder();
            for (var r : order.getRanks().entrySet()) {
                if (ranks.length() > 0) ranks.append(",");
                ranks.append(r.getKey()).append(":").append(r.getValue().name());
            }
            props.setProperty(prefix + ".ranks", ranks.toString());
            StringBuilder names = new StringBuilder();
            for (var n : order.getNames().entrySet()) {
                if (names.length() > 0) names.append(",");
                names.append(n.getKey()).append(":").append(n.getValue().replace(",", " ").replace(":", " "));
            }
            props.setProperty(prefix + ".names", names.toString());
            props.setProperty(prefix + ".recruiting", String.valueOf(order.isRecruiting()));
            StringBuilder cands = new StringBuilder();
            for (var c : order.getCandidates().entrySet()) {
                if (cands.length() > 0) cands.append(",");
                cands.append(c.getKey()).append(":").append(c.getValue().replace(",", " ").replace(":", " "));
            }
            props.setProperty(prefix + ".candidates", cands.toString());
            count++;
        }
        props.setProperty("_count", String.valueOf(count));
        PersistenceUtils.writeAtomicWithBackup(dataDir.resolve("knightorders.properties"), props, "Knight Order data");
    }

    private static void saveClassements() throws IOException {
        Properties props = new Properties();
        props.setProperty("_version", "1");
        for (var entry : ClassementManager.getMobRanking(200)) {
            props.setProperty("mob." + entry.name(), String.valueOf(entry.value()));
        }
        for (var entry : ClassementManager.getPvPRanking(200)) {
            props.setProperty("pvp." + entry.name(), String.valueOf(entry.value()));
        }
        for (var entry : ClassementManager.getDuelRanking(200)) {
            props.setProperty("duel." + entry.name(), String.valueOf(entry.value()));
        }
        PersistenceUtils.writeAtomicWithBackup(dataDir.resolve("classements.properties"), props, "Classement data");
    }

    // ==================== LOAD ====================

    public static void load() {
        try { loadShop(); } catch (Exception e) {
            EldaniorLogger.info("[Persistence] Shop: " + e.getMessage());
        }
        try { loadGuilds(); } catch (Exception e) {
            EldaniorLogger.info("[Persistence] Guildes: " + e.getMessage());
        }
        try { loadFamilies(); } catch (Exception e) {
            EldaniorLogger.info("[Persistence] Familles: " + e.getMessage());
        }
        try { loadKnightOrders(); } catch (Exception e) {
            EldaniorLogger.info("[Persistence] Ordres: " + e.getMessage());
        }
        try { loadClassements(); } catch (Exception e) {
            EldaniorLogger.info("[Persistence] Classements: " + e.getMessage());
        }
        try { loadHierarchies(); } catch (Exception e) {
            EldaniorLogger.info("[Persistence] Hierarchies: " + e.getMessage());
        }
    }

    /**
     * Verifie la version d'un fichier .properties charge.
     * Logue un WARNING si absent (ancien fichier sans versioning).
     * Retourne la version trouvee, ou "0" si absente.
     */
    private static String checkVersion(Properties props, String filename) {
        String version = props.getProperty("_version");
        if (version == null) {
            EldaniorLogger.info("[Persistence] WARNING: " + filename + " n'a pas de _version — fichier ancien, migration future possible.");
            return "0";
        }
        return version;
    }

    private static void loadGuilds() throws IOException {
        Path file = dataDir.resolve("guilds.properties");
        if (!Files.exists(file)) return;

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        }

        checkVersion(props, "guilds.properties");

        // Reconstruire les guildes depuis le fichier
        Set<String> guildIds = new HashSet<>();
        for (String key : props.stringPropertyNames()) {
            if (key.contains(".") && !key.startsWith("_")) {
                guildIds.add(key.substring(0, key.indexOf('.')));
            }
        }

        for (String guildId : guildIds) {
            String name = props.getProperty(guildId + ".name");
            String tag = props.getProperty(guildId + ".tag");
            String founderStr = props.getProperty(guildId + ".founder");
            String founderName = props.getProperty(guildId + ".founderName");

            if (name == null || tag == null || founderStr == null) continue;

            // Ne pas recreer si elle existe deja
            if (GuildManager.get(guildId) != null) {
                Guild existing = GuildManager.get(guildId);
                existing.setTreasury(Long.parseLong(props.getProperty(guildId + ".treasury", "0")));
                existing.setContribution(Long.parseLong(props.getProperty(guildId + ".contribution", "0")));
                loadUpgrades(existing, props.getProperty(guildId + ".upgrades", ""));
                continue;
            }

            UUID founderUUID = UUID.fromString(founderStr);
            Guild guild = GuildManager.createGuild(name, tag, founderUUID, founderName != null ? founderName : "?");

            guild.setTreasury(Long.parseLong(props.getProperty(guildId + ".treasury", "0")));
            guild.setContribution(Long.parseLong(props.getProperty(guildId + ".contribution", "0")));
            guild.setOpenRecruitment(Boolean.parseBoolean(props.getProperty(guildId + ".openRecruitment", "false")));
            loadUpgrades(guild, props.getProperty(guildId + ".upgrades", ""));

            // Restaurer les membres
            String membersStr = props.getProperty(guildId + ".members", "");
            if (!membersStr.isEmpty()) {
                for (String uuidStr : membersStr.split(",")) {
                    try {
                        UUID memberUUID = UUID.fromString(uuidStr.trim());
                        if (!memberUUID.equals(founderUUID)) {
                            GuildManager.joinGuild(memberUUID, guild);
                        }
                    } catch (Exception e) { EldaniorLogger.error("PersistenceManager", e); }
                }
            }
            guild.rosterFromString(props.getProperty(guildId + ".roster", ""));

            EldaniorLogger.info("[Persistence] Guilde restauree: " + name + " [" + tag + "] treasury=" + guild.getTreasury() + " contrib=" + guild.getContribution());
        }
    }

    private static void loadFamilies() throws IOException {
        Path file = dataDir.resolve("families.properties");
        if (!Files.exists(file)) return;

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        }

        checkVersion(props, "families.properties");

        // Charger directement dans runtimeData pour TOUTES les familles sauvegardees
        Set<String> familyIds = new HashSet<>();
        for (String key : props.stringPropertyNames()) {
            if (key.contains(".")) {
                familyIds.add(key.substring(0, key.indexOf('.')));
            }
        }

        for (String storedId : familyIds) {
            String familyId = FamilyManager.migrateId(storedId); // luminara -> luo
            if (FamilyManager.get(familyId) == null) continue; // Famille inconnue

            long treasury = Long.parseLong(props.getProperty(storedId + ".treasury", "0"));
            long contribution = Long.parseLong(props.getProperty(storedId + ".contribution", "0"));

            // Injecter directement dans le runtime
            FamilyManager.setRuntimeData(familyId, treasury, contribution);
            for (String e : props.getProperty(storedId + ".elders", "").split(",")) {
                try { if (!e.isBlank()) FamilyManager.restoreElder(familyId, UUID.fromString(e.trim())); }
                catch (IllegalArgumentException ignored) { /* uuid illisible */ }
            }
            for (String e : props.getProperty(storedId + ".merchants", "").split(",")) {
                int colon = e.indexOf(':');
                if (colon <= 0) continue;
                try { FamilyManager.addMerchant(familyId, UUID.fromString(e.substring(0, colon).trim()), e.substring(colon + 1).trim()); }
                catch (IllegalArgumentException ignored) { /* uuid illisible */ }
            }
            EldaniorLogger.info("[Persistence] Famille restauree: " + familyId + " treasury=" + treasury + " contrib=" + contribution);
        }

        // Restaurer les familles prises
        String takenStr = props.getProperty("_takenFamilies", "");
        if (!takenStr.isEmpty()) {
            for (String familyId : takenStr.split(",")) {
                familyId = FamilyManager.migrateId(familyId.trim());
                if (!familyId.isEmpty() && FamilyManager.get(familyId) != null) {
                    FamilyManager.claimFamily(familyId);
                }
            }
            EldaniorLogger.info("[Persistence] Familles prises restaurees: " + takenStr);
        }
    }

    private static void loadClassements() throws IOException {
        Path file = dataDir.resolve("classements.properties");
        if (!Files.exists(file)) return;

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        }

        checkVersion(props, "classements.properties");

        for (String key : props.stringPropertyNames()) {
            if (key.startsWith("_")) continue; // Skip meta-keys like _version
            long val = Long.parseLong(props.getProperty(key));
            if (key.startsWith("mob.")) {
                ClassementManager.updateMobKills(key.substring(4), val);
            } else if (key.startsWith("pvp.")) {
                ClassementManager.updatePvPKills(key.substring(4), val);
            } else if (key.startsWith("duel.")) {
                ClassementManager.updateDuelWins(key.substring(5), val);
            }
        }
    }

    private static void loadKnightOrders() throws IOException {
        Path file = dataDir.resolve("knightorders.properties");
        if (!Files.exists(file)) return;

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
        }

        checkVersion(props, "knightorders.properties");

        // Collect order IDs
        Set<String> orderIds = new HashSet<>();
        for (String key : props.stringPropertyNames()) {
            if (key.contains(".") && !key.startsWith("_")) {
                orderIds.add(key.substring(0, key.indexOf('.')));
            }
        }

        for (String orderId : orderIds) {
            String name = props.getProperty(orderId + ".name");
            String motto = props.getProperty(orderId + ".motto", "");
            String familyId = FamilyManager.migrateId(props.getProperty(orderId + ".familyId"));
            String capitaineUUIDStr = props.getProperty(orderId + ".capitaineUUID");
            String capitaineName = props.getProperty(orderId + ".capitaineName", "?");

            if (name == null || familyId == null || capitaineUUIDStr == null) continue;

            // Skip if already exists
            if (KnightOrderManager.get(orderId) != null) continue;

            UUID capitaineUUID = UUID.fromString(capitaineUUIDStr);
            KnightOrder order = KnightOrderManager.createOrder(name, motto, familyId, capitaineUUID, capitaineName);
            if (order == null) continue;

            // Restore kills
            int kills = Integer.parseInt(props.getProperty(orderId + ".totalKills", "0"));
            for (int k = 0; k < kills; k++) order.addKill();

            // Restore territory
            String territory = props.getProperty(orderId + ".territoryId");
            if (territory != null) order.setTerritoryId(territory);

            // Restore members
            String membersStr = props.getProperty(orderId + ".members", "");
            if (!membersStr.isEmpty()) {
                for (String uuidStr : membersStr.split(",")) {
                    try {
                        UUID memberUUID = UUID.fromString(uuidStr.trim());
                        if (!memberUUID.equals(capitaineUUID)) {
                            KnightOrderManager.joinOrder(memberUUID, order);
                        }
                    } catch (Exception e) { EldaniorLogger.error("PersistenceManager", e); }
                }
            }

            for (String pair : props.getProperty(orderId + ".names", "").split(",")) {
                int c = pair.indexOf(':');
                if (c > 0) try { order.rememberName(UUID.fromString(pair.substring(0, c)), pair.substring(c + 1)); } catch (Exception ignored) { }
            }
            // Ancien Lieutenant (sauvegardes sans rangs) : Vice-Maitre, apres les membres
            String ltUUIDStr = props.getProperty(orderId + ".lieutenantUUID");
            if (ltUUIDStr != null && !ltUUIDStr.isEmpty() && !props.containsKey(orderId + ".ranks")) {
                try { order.setLieutenant(UUID.fromString(ltUUIDStr), props.getProperty(orderId + ".lieutenantName", "")); } catch (Exception ignored) { }
            }
            order.setRecruiting(!"false".equals(props.getProperty(orderId + ".recruiting", "true")));
            for (String pair : props.getProperty(orderId + ".candidates", "").split(",")) {
                int c = pair.indexOf(':');
                if (c > 0) try { order.addCandidate(UUID.fromString(pair.substring(0, c)), pair.substring(c + 1)); } catch (Exception ignored) { }
            }
            for (String pair : props.getProperty(orderId + ".ranks", "").split(",")) {
                int c = pair.indexOf(':');
                if (c <= 0) continue;
                try {
                    var r = com.eldanior.system.titles.nobility.family.KnightOrderRole.fromString(pair.substring(c + 1));
                    if (r != null) order.setRank(UUID.fromString(pair.substring(0, c)), r);
                } catch (Exception ignored) { }
            }

            EldaniorLogger.info("[Persistence] Ordre restaure: " + name + " (famille=" + familyId + ", cap=" + capitaineName + ", membres=" + order.getMemberCount() + ", kills=" + kills + ")");
        }
    }

    // ==================== HIERARCHIES (Noblesse + Eglise) ====================

    private static void saveHierarchies() throws IOException {
        Properties props = new Properties();
        props.setProperty("_version", "1");
        com.eldanior.system.titles.nobility.NobilityManager.saveTo(props);
        com.eldanior.system.titles.church.ChurchManager.saveTo(props);
        PersistenceUtils.writeAtomicWithBackup(dataDir.resolve("hierarchies.properties"), props, "Nobility & Church hierarchies");
    }

    private static void loadHierarchies() throws IOException {
        java.nio.file.Path file = dataDir.resolve("hierarchies.properties");
        if (!java.nio.file.Files.exists(file)) return;
        Properties props = new Properties();
        try (java.io.InputStream in = java.nio.file.Files.newInputStream(file)) {
            props.load(in);
        }
        checkVersion(props, "hierarchies.properties");
        com.eldanior.system.titles.nobility.NobilityManager.loadFrom(props);
        com.eldanior.system.titles.church.ChurchManager.loadFrom(props);
        EldaniorLogger.info("[Persistence] Hierarchies restaurees.");
    }

    // ==================== SHOP ====================

    public static void saveShop() throws IOException {
        // Save black market too
        saveMarketListings("shop.properties", ShopManager.getListings());
        saveMarketListings("blackmarket.properties", ShopManager.getBlackMarketListings());

        // Save pending earnings in shop file
        Properties pendingProps = new Properties();
        pendingProps.setProperty("_version", "1");
        for (var entry : ShopManager.getPendingEarningsMap().entrySet()) {
            pendingProps.setProperty(entry.getKey().toString(), String.valueOf(entry.getValue()));
        }
        PersistenceUtils.writeAtomicWithBackup(dataDir.resolve("pending_earnings.properties"), pendingProps, "Pending shop earnings");

        // Save pending parcel earnings
        Properties parcelPendingProps = new Properties();
        parcelPendingProps.setProperty("_version", "1");
        for (var entry : ParcelManager.getPendingEarningsMap().entrySet()) {
            parcelPendingProps.setProperty(entry.getKey().toString(), String.valueOf(entry.getValue()));
        }
        PersistenceUtils.writeAtomicWithBackup(dataDir.resolve("pending_parcel_earnings.properties"), parcelPendingProps, "Pending parcel earnings");
    }

    private static void saveMarketListings(String filename, List<ShopManager.ShopListing> listings) throws IOException {
        Properties props = new Properties();
        props.setProperty("_version", "1");
        props.setProperty("count", String.valueOf(listings.size()));

        for (int i = 0; i < listings.size(); i++) {
            ShopManager.ShopListing listing = listings.get(i);
            String prefix = "item." + i;
            props.setProperty(prefix + ".sellerUUID", listing.getSellerUUID().toString());
            props.setProperty(prefix + ".sellerName", listing.getSellerName());
            props.setProperty(prefix + ".itemId", listing.getItem().getItemId());
            props.setProperty(prefix + ".quantity", String.valueOf(listing.getItem().getQuantity()));
            props.setProperty(prefix + ".durability", String.valueOf(listing.getItem().getDurability()));
            props.setProperty(prefix + ".maxDurability", String.valueOf(listing.getItem().getMaxDurability()));
            props.setProperty(prefix + ".price", String.valueOf(listing.getPrice()));
            props.setProperty(prefix + ".timestamp", String.valueOf(listing.getTimestamp()));   // anciennete affichee au marche
        }

        PersistenceUtils.writeAtomicWithBackup(dataDir.resolve(filename), props, "Market listings data");
    }

    private static void loadShop() throws IOException {
        loadMarketListings("shop.properties", false);
        loadMarketListings("blackmarket.properties", true);

        // Pending earnings
        Path pendingFile = dataDir.resolve("pending_earnings.properties");
        if (Files.exists(pendingFile)) {
            Properties pp = new Properties();
            try (InputStream in = Files.newInputStream(pendingFile)) { pp.load(in); }
            checkVersion(pp, "pending_earnings.properties");
            for (String key : pp.stringPropertyNames()) {
                if (key.startsWith("_")) continue; // Skip meta-keys like _version
                try {
                    UUID uuid = UUID.fromString(key);
                    long amount = Long.parseLong(pp.getProperty(key));
                    ShopManager.addPendingEarnings(uuid, amount);
                } catch (Exception e) { EldaniorLogger.error("PersistenceManager", e); }
            }
        }

        // Pending parcel earnings
        Path parcelPendingFile = dataDir.resolve("pending_parcel_earnings.properties");
        if (Files.exists(parcelPendingFile)) {
            Properties ppe = new Properties();
            try (InputStream in = Files.newInputStream(parcelPendingFile)) { ppe.load(in); }
            checkVersion(ppe, "pending_parcel_earnings.properties");
            for (String key : ppe.stringPropertyNames()) {
                if (key.startsWith("_")) continue; // Skip meta-keys like _version
                try {
                    UUID uuid = UUID.fromString(key);
                    long amount = Long.parseLong(ppe.getProperty(key));
                    ParcelManager.addPendingEarnings(uuid, amount);
                } catch (Exception e) { EldaniorLogger.error("PersistenceManager", e); }
            }
        }
    }

    private static void loadMarketListings(String filename, boolean blackMarket) throws IOException {
        Path file = dataDir.resolve(filename);
        if (!Files.exists(file)) return;

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) { props.load(in); }

        checkVersion(props, filename);

        int count = Integer.parseInt(props.getProperty("count", "0"));
        for (int i = 0; i < count; i++) {
            String prefix = "item." + i;
            String sellerUUIDStr = props.getProperty(prefix + ".sellerUUID");
            String sellerName = props.getProperty(prefix + ".sellerName");
            String itemId = props.getProperty(prefix + ".itemId");
            int qty = Integer.parseInt(props.getProperty(prefix + ".quantity", "1"));
            double dur = Double.parseDouble(props.getProperty(prefix + ".durability", "0"));
            double maxDur = Double.parseDouble(props.getProperty(prefix + ".maxDurability", "0"));
            long price = Long.parseLong(props.getProperty(prefix + ".price", "0"));
            long timestamp = Long.parseLong(props.getProperty(prefix + ".timestamp", "0"));

            if (sellerUUIDStr == null || itemId == null) continue;
            try {
                UUID sellerUUID = UUID.fromString(sellerUUIDStr);
                ItemStack item = maxDur > 0 ? new ItemStack(itemId, qty, dur, maxDur, null) : new ItemStack(itemId, qty);

                ShopManager.loadListing(sellerUUID, sellerName != null ? sellerName : "?", item, price, timestamp, blackMarket);
            } catch (Exception e) {
                EldaniorLogger.info("[Persistence] " + filename + " item " + i + " skip: " + e.getMessage());
            }
        }
        EldaniorLogger.info("[Persistence] " + filename + " restaure: " + count + " annonces");
    }

    /** Ameliorations d'une guilde : niveaux separes par des virgules, dans l'ordre de GuildUpgrade. */
    private static void loadUpgrades(Guild guild, String value) {
        String[] levels = value.split(",");
        com.eldanior.system.guild.GuildUpgrade[] all = com.eldanior.system.guild.GuildUpgrade.values();
        for (int i = 0; i < levels.length && i < all.length; i++)
            if (!levels[i].isBlank()) guild.setUpgrade(all[i], Integer.parseInt(levels[i].trim()));
    }
}
