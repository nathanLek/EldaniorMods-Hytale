package com.eldanior.system.fakedata;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.StatCalculator;
import com.eldanior.system.classes.ClassManager;
import com.eldanior.system.classes.models.ClassModel;
import com.eldanior.system.classes.talents.TalentNode;
import com.eldanior.system.classes.talents.TalentTree;
import com.eldanior.system.classes.talents.Talents;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.duel.DuelManager;
import com.eldanior.system.guild.Guild;
import com.eldanior.system.guild.GuildManager;
import com.eldanior.system.guild.GuildUpgrade;
import com.eldanior.system.party.Party;
import com.eldanior.system.party.PartyManager;
import com.eldanior.system.quest.QuestManager;
import com.eldanior.system.quest.QuestModel;
import com.eldanior.system.skills.runes.Competences;
import com.eldanior.system.skills.runes.RuneManager;
import com.eldanior.system.skills.skillsInteraction.Metier;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.eldanior.system.social.Amis;
import com.eldanior.system.titles.TitleManager;
import com.eldanior.system.titles.models.TitleModel;
import com.eldanior.system.trade.TradeManager;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.BsonUtil;
import org.bson.BsonArray;
import org.bson.BsonDocument;
import org.bson.BsonString;
import org.bson.BsonValue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import com.hypixel.hytale.codec.ExtraInfo;

/**
 * Fausses donnees de profil (/es fakedata, admin, 2026-12-02) : remplit tout le profil d'un joueur pour essayer l'interface
 * (menu systeme, HUD) sans jouer des heures : niveau, classe, caracteristiques, competences E/R/T + runes, passifs, talents,
 * metiers, titres, rangs (noblesse, Eglise), duels, monstres tues, argent, amis (en ligne / hors ligne / demandes), groupe,
 * guilde, quetes en cours et notifications (groupe, guilde, duel, echange).
 *
 * Le vrai profil est d'abord sauvegarde dans eldanior/fakedata/&lt;uuid>.bson (PlayerLevelData + sac de runes + cases de
 * competences + ce qui a ete ajoute : guilde creee, membres, quetes). Une seconde commande remet le vrai profil et retire
 * ce qui a ete ajoute. Le fichier tient tant que le mode est actif (redemarrage compris) : c'est lui qui dit « actif ».
 *
 * Les faux joueurs (PROFILES) ont des UUID fixes (nameUUIDFromBytes) : ils n'ont ni entite ni PlayerRef ; les onglets les
 * reconnaissent par {@link #profile(UUID)} (Amis, AmisTab, PartyHud, GuildeTab, NotificationsTab).
 */
public final class FakeData {

    private FakeData() {}

    /** Un faux joueur : pseudo, niveau, classe, en ligne ou non (minutes depuis la derniere connexion), role de guilde. */
    public record Profile(UUID uuid, String name, int level, String classId, boolean online, int seenMinutesAgo,
                          float hp, String guildRole) {
        public String className() {
            ClassModel m = ClassManager.get(classId);
            return m != null ? m.getDisplayName() : Character.toUpperCase(classId.charAt(0)) + classId.substring(1);
        }
    }

    private static final Map<UUID, Profile> PROFILES = new LinkedHashMap<>();
    /** Amis (dans l'ordre), demandes d'ami, membres du groupe, expediteurs des notifications. */
    private static final List<String> FRIENDS = List.of("Kaelith", "Morwen", "Ryuzaki", "Lyra_Nox", "Thoren", "Sylvaine",
            "Draven_77", "Ayaka", "Brennor", "Elowen", "Kuro", "Vesper", "Isolde", "Garrick");
    private static final List<String> FRIEND_REQUESTS = List.of("Nyx_Ombre", "Aldric");
    private static final List<String> PARTY = List.of("Kaelith", "Morwen", "Ryuzaki");
    private static final List<String> GUILD_EXTRA = List.of("Fenrys", "Mirabelle", "Oskar_le_Roux", "Tsubaki");

    static {
        add("Kaelith", 512, "heros", true, 0, 0.92f, "OFFICER");
        add("Morwen", 388, "paladin", true, 0, 0.64f, "OFFICER");
        add("Ryuzaki", 455, "samourai", true, 0, 0.35f, "MEMBER");
        add("Lyra_Nox", 301, "duelliste", true, 0, 1f, "MEMBER");
        add("Thoren", 276, "templier", true, 0, 1f, "MEMBER");
        add("Sylvaine", 220, "bretteur", false, 12, 1f, "MEMBER");
        add("Draven_77", 498, "berserker", false, 95, 1f, "MEMBER");
        add("Ayaka", 341, "kensei", false, 60 * 5, 1f, "MEMBER");
        add("Brennor", 189, "protecteur", false, 60 * 26, 1f, "MEMBER");
        add("Elowen", 402, "lame_mage", false, 60 * 24 * 3, 1f, "MEMBER");
        add("Kuro", 600, "shogun", false, 60 * 24 * 9, 1f, "MEMBER");
        add("Vesper", 155, "mercenaire", false, 60 * 24 * 21, 1f, "MEMBER");
        add("Isolde", 263, "croise", true, 0, 1f, "MEMBER");
        add("Garrick", 97, "fantassin", false, 60 * 24 * 45, 1f, "MEMBER");
        add("Nyx_Ombre", 377, "lame_fantome", true, 0, 1f, "MEMBER");
        add("Aldric", 140, "gladiateur", false, 30, 1f, "MEMBER");
        add("Fenrys", 333, "ravageur", false, 60 * 7, 1f, "MEMBER");
        add("Mirabelle", 288, "paladin_sacre", true, 0, 1f, "MEMBER");
        add("Oskar_le_Roux", 412, "colosse", false, 60 * 50, 1f, "MEMBER");
        add("Tsubaki", 366, "danseur_de_lames", false, 60 * 3, 1f, "MEMBER");
    }

    private static void add(String name, int level, String classId, boolean online, int seen, float hp, String role) {
        UUID u = UUID.nameUUIDFromBytes(("eldanior-fakedata:" + name).getBytes(StandardCharsets.UTF_8));
        PROFILES.put(u, new Profile(u, name, level, classId, online, seen, hp, role));
    }

    private static UUID uuid(String name) {
        return UUID.nameUUIDFromBytes(("eldanior-fakedata:" + name).getBytes(StandardCharsets.UTF_8));
    }

    // ================================================================== lecture (onglets)

    /** Faux joueur de /es fakedata, ou null. */
    public static Profile profile(UUID u) { return u != null ? PROFILES.get(u) : null; }

    public static boolean isFake(UUID u) { return profile(u) != null; }

    public static boolean isOnline(UUID u) { Profile p = profile(u); return p != null && p.online(); }

    public static String name(UUID u) { Profile p = profile(u); return p != null ? p.name() : null; }

    /** Heure de la derniere connexion d'un faux joueur hors ligne (millis), 0 sinon. */
    public static long lastSeen(UUID u) {
        Profile p = profile(u);
        return p == null ? 0 : System.currentTimeMillis() - p.seenMinutesAgo() * 60_000L;
    }

    // ================================================================== activation

    private static Path dir() { return EldaniorSystem.get().getDataDirectory().resolve("fakedata"); }

    private static Path file(UUID u) { return dir().resolve(u + ".bson"); }

    public static boolean isActive(UUID player) { return player != null && Files.exists(file(player)); }

    /** Active ou desactive ; renvoie le message pour l'admin. A appeler sur le fil du monde. */
    public static String toggle(Ref<EntityStore> ref, Store<EntityStore> store, PlayerRef pr) {
        return isActive(pr.getUuid()) ? disable(ref, store, pr) : enable(ref, store, pr);
    }

    private static String enable(Ref<EntityStore> ref, Store<EntityStore> store, PlayerRef pr) {
        var type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null) return "Profil introuvable.";
        UUID me = pr.getUuid();
        String myName = pr.getUsername();

        // ---- 1. sauvegarde du vrai profil
        BsonDocument root = new BsonDocument();
        root.put("Data", PlayerLevelData.CODEC.encode((PlayerLevelData) data.clone(), new ExtraInfo()));
        root.put("Runes", saveContainer(bag(ref, store)));
        root.put("Slots", saveContainer(slots(ref, store)));
        List<String> log = new ArrayList<>();
        try {
            Files.createDirectories(dir());
            BsonUtil.writeDocument(file(me), root).join();       // ecrit avant tout changement
        } catch (Exception e) {
            EldaniorLogger.error("[FakeData] sauvegarde du profil de " + myName, e);
            return "Impossible de sauvegarder votre vrai profil : rien n'a ete change.";
        }

        // ---- 2. personnage
        ClassModel cls = pickClass();
        if (cls != null) { data.setPlayerClass(cls.getDisplayName()); data.setPlayerClassId(cls.getId()); }
        data.setLevel(420);
        data.setExperience(data.getRequiredExperience() * 63 / 100);
        data.setStrength(185); data.setEndurance(120); data.setAgility(140);
        data.setVitality(160); data.setIntelligence(95); data.setLuck(60);
        data.setAttributePoints(15);
        data.setMoney(1_284_350L);
        data.setGuildRank("S");
        data.setNobilityRank("COMTE");
        data.setDignity(340);
        data.setChurchRank("PRETRE");
        data.setFaith(22);
        data.setChestsDiscovered(48);
        data.setPlayerKills(37); data.setPlayerDeaths(12); data.setKillStreak(3); data.setBestKillStreak(11);
        data.setOnboardingDone(true);

        // ---- 3. titres
        List<TitleModel> titles = new ArrayList<>(TitleManager.getAll());
        titles.sort(Comparator.comparing(TitleModel::getId));
        int nt = 0;
        for (TitleModel t : titles) { if (nt++ >= 12) break; data.addTitle(t.getId()); }
        if (!titles.isEmpty()) data.setCurrentTitle(titles.get(Math.min(3, titles.size() - 1)).getId());

        // ---- 4. passifs, metiers, talents
        int np = 0, i = 0;
        for (PassiveSkill p : PassiveSkill.values()) {
            if (p.isDivine()) continue;
            if (i++ % 4 != 0) continue;                                   // un sur quatre : varie les familles
            if (data.learnPassive(p, p.getMinRank() + (np % 3)) == PlayerLevelData.LearnResult.NEW) np++;
            if (np >= 14) break;
        }
        int[] procs = {12_500, 6_200, 2_400, 800, 150, 0};
        Metier[] metiers = Metier.values();
        for (int m = 0; m < metiers.length && m < 9; m++) {
            data.learnSkill(metiers[m].name());
            data.setSkillProcs(metiers[m].name(), procs[m % procs.length]);
        }
        int nTal = fillTalents(data, cls);

        // ---- 5. duels, monstres
        String[] foes = {"Draven_77", "Kuro", "Ayaka", "Vesper", "Thoren", "Kaelith"};
        for (int d = 0; d < 14; d++) {
            boolean won = d % 3 != 2;
            if (won) data.addDuelWin(); else data.addDuelLoss();
            data.addDuelHistory(foes[d % foes.length], won, won ? 0.25f + (d % 5) * 0.12f : 0f, won ? 0f : 0.3f + (d % 4) * 0.1f);
        }
        String[] mobs = {"Skeleton", "Zombie", "Goblin_Scrapper", "Trork_Warrior", "Wolf_Black", "Spider", "Bear_Grizzly", "Outlander_Brute"};
        int[] counts = {214, 158, 97, 61, 44, 38, 12, 7};
        for (int m = 0; m < mobs.length; m++) for (int c = 0; c < counts[m]; c++) data.addMobKill(mobs[m]);

        // ---- 6. runes et touches E / R / T
        int nRunes = fillRunes(ref, store, data);

        // ---- 7. amis et demandes d'ami
        for (String f : FRIENDS) { Profile p = PROFILES.get(uuid(f)); Amis.addFake(me, myName, p.uuid(), p.name(), lastSeen(p.uuid())); }
        for (String f : FRIEND_REQUESTS) Amis.request(uuid(f), f, me);

        // ---- 8. groupe
        Party party = PartyManager.getParty(me);
        boolean partyCreated = false;
        if (party == null) { party = PartyManager.createParty(me, myName); partyCreated = true; }
        BsonArray partyAdded = new BsonArray();
        if (party != null) for (String f : PARTY) if (PartyManager.joinParty(uuid(f), f, party)) partyAdded.add(new BsonString(uuid(f).toString()));

        // ---- 9. guilde
        Guild guild = GuildManager.getPlayerGuild(me);
        String guildCreated = "";
        if (guild == null) {
            guild = GuildManager.createGuild("Lames Eternelles", "LAME", me, myName);
            if (guild == null) guild = GuildManager.createGuild("Lames Eternelles " + (me.hashCode() & 0xff), "LAM" + (me.hashCode() & 0xf), me, myName);
            if (guild != null) {
                guildCreated = guild.getId();
                data.setGuildId(guild.getId());
                data.setGuildRole("CHEF");
                guild.setTreasury(2_450_000L);
                guild.setContribution(18_740L);
                for (GuildUpgrade u : GuildUpgrade.values()) guild.setUpgrade(u, Math.min(u.getMaxLevel(), 2 + u.ordinal()));
                for (int k = 0; k < 120; k++) guild.addMobKill();
                for (int k = 0; k < 9; k++) guild.addPlayerKill();
                for (int k = 0; k < 4; k++) guild.addDeath();
                guild.setOpenRecruitment(true);
            }
        }
        BsonArray guildAdded = new BsonArray();
        if (guild != null) {
            List<String> members = new ArrayList<>(FRIENDS.subList(0, 8));
            members.addAll(GUILD_EXTRA);
            for (String f : members) {
                UUID u = uuid(f);
                if (guild.isFull() || guild.hasMember(u)) continue;
                GuildManager.joinGuild(u, guild);
                guildAdded.add(new BsonString(u.toString()));
            }
        }

        // ---- 10. quetes en cours
        BsonArray quests = new BsonArray();
        for (QuestModel q : QuestManager.getAvailableQuests(me)) {
            if (quests.size() >= 2) break;
            if (!QuestManager.acceptQuest(me, q.getId())) continue;
            quests.add(new BsonString(q.getId()));
            for (var pq : QuestManager.getPlayerQuests(me))
                if (pq.getQuestId().equals(q.getId())) pq.addProgress(Math.max(0, q.getTargetAmount() / 2));
        }
        if (!quests.isEmpty()) QuestManager.activateQuest(me, quests.get(0).asString().getValue());
        data.setQuestData(QuestManager.serializePlayerQuests(me));

        // ---- 11. notifications (cloche) : s'effacent quand on y repond
        GuildManager.sendInvite(me, uuid("Vesper"));
        DuelManager.sendChallenge(uuid("Draven_77"), me);
        TradeManager.sendInvite(uuid("Ayaka"), me);
        if (!partyCreated) PartyManager.sendInvite(me, uuid("Aldric"));

        // ---- 12. ce qu'il faudra retirer, puis enregistrement
        root.put("PartyCreated", new org.bson.BsonBoolean(partyCreated));
        root.put("PartyAdded", partyAdded);
        root.put("GuildCreated", new BsonString(guildCreated));
        root.put("GuildAdded", guildAdded);
        root.put("Quests", quests);
        try {
            BsonUtil.writeDocument(file(me), root).join();
        } catch (Exception e) {
            EldaniorLogger.error("[FakeData] ecriture de " + file(me), e);
        }

        store.putComponent(ref, type, data);
        StatCalculator.updatePlayerStats(ref, store, data);
        EldaniorLogger.info("[FakeData] profil de " + myName + " rempli (fausses donnees)");
        return "Fausses donnees activees : niveau 420, " + (cls != null ? cls.getDisplayName() : "classe") + ", " + nRunes
                + " competence(s), " + np + " passifs, " + nTal + " talents, " + FRIENDS.size() + " amis + "
                + FRIEND_REQUESTS.size() + " demandes, groupe de " + (party != null ? party.getSize() : 1) + ", guilde "
                + (guild != null ? guild.getFormattedTag() + " (" + guild.getMemberCount() + " membres)" : "-") + ", "
                + quests.size() + " quete(s), 4 notifications. Ouvrez le menu (touche d'inventaire). /es fakedata : remettre le vrai profil.";
    }

    private static String disable(Ref<EntityStore> ref, Store<EntityStore> store, PlayerRef pr) {
        UUID me = pr.getUuid();
        Path f = file(me);
        BsonDocument root;
        try {
            root = BsonUtil.readDocumentNow(f);
        } catch (Exception e) {
            EldaniorLogger.error("[FakeData] lecture de " + f, e);
            return "Sauvegarde illisible (" + f.getFileName() + ") : rien n'a ete change.";
        }
        if (root == null || !root.containsKey("Data")) return "Sauvegarde vide (" + f.getFileName() + ") : rien n'a ete change.";

        // ajouts retires d'abord (quetes, amis, groupe, guilde, notifications)
        if (root.containsKey("Quests")) for (BsonValue q : root.getArray("Quests")) QuestManager.abandonQuest(me, q.asString().getValue());
        for (UUID u : PROFILES.keySet()) { if (Amis.areFriends(me, u)) Amis.remove(me, u); Amis.decline(me, u); }
        if (root.containsKey("PartyAdded")) for (BsonValue v : root.getArray("PartyAdded")) {
            UUID u = UUID.fromString(v.asString().getValue());
            if (PartyManager.hasParty(u)) PartyManager.leaveParty(u);         // aussi un groupe orphelin (joueur deconnecte entre-temps)
        }
        boolean partyCreated = root.containsKey("PartyCreated") && root.getBoolean("PartyCreated").getValue();
        Party party = PartyManager.getParty(me);
        if (partyCreated && party != null && party.getSize() <= 1) PartyManager.leaveParty(me);
        String guildCreated = root.containsKey("GuildCreated") ? root.getString("GuildCreated").getValue() : "";
        if (root.containsKey("GuildAdded")) for (BsonValue v : root.getArray("GuildAdded")) GuildManager.leaveGuild(UUID.fromString(v.asString().getValue()));
        if (!guildCreated.isEmpty() && GuildManager.get(guildCreated) != null) GuildManager.disbandGuild(guildCreated);
        if (isFake(GuildManager.getPendingInvite(me))) GuildManager.clearInvite(me);
        if (isFake(PartyManager.getPendingInvite(me))) PartyManager.clearInvite(me);
        if (isFake(DuelManager.getPendingChallenger(me))) DuelManager.clearChallenge(me);
        if (isFake(TradeManager.getPendingInviter(me))) TradeManager.clearInvite(me);

        // runes et cases de competences, puis le vrai profil
        loadContainer(bag(ref, store), root.get("Runes"));
        loadContainer(slots(ref, store), root.get("Slots"));
        InventoryComponent.RuneBag b = store.getComponent(ref, InventoryComponent.RuneBag.getComponentType());
        if (b != null) b.markDirty();
        InventoryComponent.AbilitySlots s = store.getComponent(ref, InventoryComponent.AbilitySlots.getComponentType());
        if (s != null) s.markDirty();
        PlayerLevelData real = PlayerLevelData.CODEC.decode(root.get("Data"), new ExtraInfo());
        real.setQuestData(QuestManager.serializePlayerQuests(me));          // quetes : la memoire du QuestManager fait foi
        var type = EldaniorSystem.get().getPlayerLevelDataType();
        store.putComponent(ref, type, real);
        StatCalculator.updatePlayerStats(ref, store, real);
        try { Files.deleteIfExists(f); } catch (Exception e) { EldaniorLogger.error("[FakeData] suppression de " + f, e); }
        EldaniorLogger.info("[FakeData] vrai profil de " + pr.getUsername() + " remis");
        return "Fausses donnees retirees : votre vrai profil est revenu (niveau " + real.getLevel() + ", " + real.getPlayerClass() + ").";
    }

    // ================================================================== remplissage

    /** Heros (3 runes) si elle existe, sinon la classe non admin qui a le plus de runes. */
    private static ClassModel pickClass() {
        ClassModel heros = ClassManager.get("heros");
        if (heros != null) return heros;
        ClassModel best = null;
        for (ClassModel m : ClassManager.getAll())
            if (!m.isAdminAccess() && (best == null || m.getRuneIds().size() > best.getRuneIds().size())) best = m;
        return best;
    }

    /** Depense les points de talent, en en laissant 4 a placer (avis de points). */
    private static int fillTalents(PlayerLevelData data, ClassModel cls) {
        TalentTree tree = cls != null ? Talents.tree(cls) : null;
        if (tree == null) return 0;
        data.setTalents("");
        int n = 0;
        for (int pass = 0; pass < 40 && Talents.available(data, tree) > 4; pass++) {
            boolean any = false;
            for (TalentNode node : tree.nodes()) {
                if (Talents.available(data, tree) <= 4) break;
                if (node.col() == 2 && pass % 2 == 0) continue;           // une branche un peu moins remplie que les autres
                if (Talents.learnable(data, tree, node) && Talents.learn(data, cls, node.id()) == null) { n++; any = true; }
            }
            if (!any) break;
        }
        return n;
    }

    /** Runes de la classe (et autorisees) dans le sac, puis E, R et T associees. */
    private static int fillRunes(Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data) {
        ItemContainer bag = bag(ref, store), sc = slots(ref, store);
        if (bag == null) return 0;
        List<String> runes = new ArrayList<>(RuneManager.classRunes(data));
        for (String id : Item.getAssetMap().getAssetMap().keySet()) {
            if (runes.size() >= 10) break;
            if (!runes.contains(id) && id.startsWith("Rune_") && Competences.isCore(id) && RuneManager.canUseRune(id, data)) runes.add(id);
        }
        runes.removeIf(id -> !Competences.isCore(id));
        if (sc != null) for (short s = 0; s < sc.getCapacity(); s++) sc.removeItemStackFromSlot(s);
        for (short s = 0; s < bag.getCapacity(); s++) bag.removeItemStackFromSlot(s);
        int put = 0;
        for (String id : runes) {
            if (put >= bag.getCapacity()) break;
            bag.setItemStackForSlot((short) put++, new ItemStack(id, 1));
        }
        data.setSkillT("");
        String[] keys = {"E", "R", "T"};
        for (int k = 0; k < keys.length && k < runes.size(); k++) {
            String err = Competences.assign(ref, store, data, keys[k], runes.get(k));
            if (err != null) EldaniorLogger.info("[FakeData] touche " + keys[k] + " (" + runes.get(k) + ") : " + err);
        }
        var b = store.getComponent(ref, InventoryComponent.RuneBag.getComponentType());
        if (b != null) b.markDirty();
        var sl = store.getComponent(ref, InventoryComponent.AbilitySlots.getComponentType());
        if (sl != null) sl.markDirty();
        return put;
    }

    // ================================================================== conteneurs

    private static ItemContainer bag(Ref<EntityStore> ref, Store<EntityStore> store) {
        InventoryComponent.RuneBag b = store.getComponent(ref, InventoryComponent.RuneBag.getComponentType());
        return b != null ? b.getInventory() : null;
    }

    private static ItemContainer slots(Ref<EntityStore> ref, Store<EntityStore> store) {
        InventoryComponent.AbilitySlots s = store.getComponent(ref, InventoryComponent.AbilitySlots.getComponentType());
        return s != null ? s.getInventory() : null;
    }

    private static BsonDocument saveContainer(ItemContainer c) {
        BsonDocument doc = new BsonDocument();
        if (c == null) return doc;
        for (short s = 0; s < c.getCapacity(); s++) {
            ItemStack st = c.getItemStack(s);
            if (!ItemStack.isEmpty(st)) doc.put(String.valueOf(s), ItemStack.CODEC.encode(st, new ExtraInfo()));
        }
        return doc;
    }

    private static void loadContainer(ItemContainer c, BsonValue saved) {
        if (c == null || saved == null || !saved.isDocument()) return;
        for (short s = 0; s < c.getCapacity(); s++) c.removeItemStackFromSlot(s);
        saved.asDocument().forEach((slot, st) -> {
            try {
                short s = Short.parseShort(slot);
                if (s >= 0 && s < c.getCapacity()) c.setItemStackForSlot(s, ItemStack.CODEC.decode(st, new ExtraInfo()));
            } catch (Exception e) {
                EldaniorLogger.error("[FakeData] case " + slot, e);
            }
        });
    }
}
