package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.guild.Guild;
import com.eldanior.system.guild.GuildManager;
import com.eldanior.system.guild.GuildRole;
import com.eldanior.system.guild.GuildUpgrade;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import com.eldanior.system.util.Players;

public class GuildeTab {

    /** Cartes de membres (= GM_ROWS de gen_pages_ui.py) : 15 places + 4 niveaux d'Effectifs x 5 ; la liste defile. */
    public static final int MAX_MEMBER_SLOTS = GuildUpgrade.BASE_MEMBERS + GuildUpgrade.EFFECTIFS.getMaxLevel() * GuildUpgrade.SLOTS_PER_LEVEL;
    public static final int MAX_OPEN_GUILD_SLOTS = 5;

    // Pages des guildes qui recrutent (sans guilde)
    private static final ConcurrentHashMap<UUID, Integer> openGuildPages = new ConcurrentHashMap<>();

    // Liste des membres affichee (ordre des cartes), membre choisi, exclusion a confirmer
    private static final ConcurrentHashMap<UUID, List<UUID>> playerCachedMembers = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<UUID, UUID> selectedMember = new ConcurrentHashMap<>();
    private static final Set<UUID> kickConfirm = ConcurrentHashMap.newKeySet();
    private static final ConcurrentHashMap<UUID, List<String>> playerCachedOpenGuilds = new ConcurrentHashMap<>();

    // ==================== POPULATE ====================

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null) return;

        UUID playerUUID = Players.uuid(ref, store);
        boolean hasGuild = data.hasGuild();
        boolean isNoble = data.getNobleFamilyId() != null && !data.getNobleFamilyId().isEmpty();

        // 3 etats: noble bloque / pas de guilde / a une guilde
        ui.set("#GuildeNobleBlock.Visible", !hasGuild && isNoble);
        ui.set("#GuildeNoGuild.Visible", !hasGuild && !isNoble);
        ui.set("#GuildeHasGuild.Visible", hasGuild);

        if (!hasGuild) {
            if (!isNoble) {
                populateOpenGuilds(ui, playerUUID);
            }
            return;
        }

        Guild guild = GuildManager.getPlayerGuild(playerUUID);
        if (guild == null) return;

        boolean isChef = data.isGuildChef();
        boolean isOfficer = data.isGuildOfficer();

        // Header
        ui.set("#GuildeName.Text", guild.getName() + " " + guild.getFormattedTag());

        // Recruit status
        ui.set("#GuildeRecruitStatus.Text", guild.isOpenRecruitment() ? "Recrutement ouvert" : "Recrutement sur invitation");
        ui.set("#GuildeRecruitStatus.Style.TextColor", guild.isOpenRecruitment() ? "#8fd9a0" : "#9aa4b8");

        // Info cards
        ui.set("#GuildeFounder.Text", guild.getFounderName());
        String role = data.getGuildRole();
        String roleDisplay = "CHEF".equals(role) ? "Chef" : "OFFICER".equals(role) ? "Officier" : "Membre";
        ui.set("#GuildeRole.Text", roleDisplay);
        ui.set("#GuildeMemberCount.Text", guild.getMemberCount() + " / " + guild.getMaxMembers());

        // Treasury
        ui.set("#GuildeTreasury.Text", String.format(Locale.FRANCE, "%,d or", guild.getTreasury()).replace('\u202f', ' ').replace('\u00a0', ' '));
        ui.set("#GuildeContribution.Text", String.format(Locale.FRANCE, "%,d", guild.getContribution()).replace('\u202f', ' ').replace('\u00a0', ' '));
        ui.set("#GuildeBtnWithdraw.Visible", isChef);

        // Stats
        ui.set("#GuildeStatMobs.Text", String.valueOf(guild.getTotalMobKills()));
        ui.set("#GuildeStatPvP.Text", String.valueOf(guild.getTotalPlayerKills()));
        ui.set("#GuildeStatDeaths.Text", String.valueOf(guild.getTotalDeaths()));

        populateUpgrades(ui, guild);
        populateContracts(ui, guild, playerUUID);

        // Membres en cartes (liste qui defile) et fiche du membre choisi ; recruter = F sur un joueur (Chef, Officiers)
        populateMembers(ui, guild, playerUUID, isChef);
        ui.set("#GuildeRecruitHint.Visible", isChef || isOfficer);

        // Recruitment section (Chef only)
        ui.set("#GuildeRecruitmentSection.Visible", isChef);
        if (isChef) {
            ui.set("#GuildeRecruitmentStatus.Text", guild.isOpenRecruitment() ? "Recrutement ouvert à tous" : "Recrutement sur invitation");
            ui.set("#GuildeRecruitmentStatus.Style.TextColor", guild.isOpenRecruitment() ? "#8fd9a0" : "#c4ccd8");
            ui.set("#GuildeBtnToggleRecruitment.Text", guild.isOpenRecruitment() ? "Fermer" : "Ouvrir");
        }

        // Danger zone
        ui.set("#GuildeBtnDisband.Visible", isChef);
    }

    // ==================== AMELIORATIONS, CONTRATS, MISSIONS ====================

    /** Ameliorations achetees chez le Maitre de guilde : niveau et bonus actuel. */
    private static void populateUpgrades(UICommandBuilder ui, Guild guild) {
        com.eldanior.system.guild.GuildUpgrade[] all = com.eldanior.system.guild.GuildUpgrade.values();
        for (int i = 0; i < all.length; i++) {
            int level = guild.getUpgrade(all[i]);
            ui.set("#GuildeUpgLevel" + i + ".Text", level + "/" + all[i].getMaxLevel());
            ui.set("#GuildeUpgEffect" + i + ".Text", level == 0 ? "Aucun bonus" : all[i].describe(level).replace(" pour tous les membres", ""));
        }
    }

    /** Contrats de la semaine (tableau de guilde) : avancement de la guilde ; missions en cours du joueur. */
    private static void populateContracts(UICommandBuilder ui, Guild guild, UUID playerUUID) {
        List<com.eldanior.system.boards.GuildBoard.ContractView> contracts = com.eldanior.system.boards.GuildBoard.contractsOf(guild);
        for (int i = 0; i < 3; i++) {
            boolean shown = i < contracts.size();
            ui.set("#GuildeContract" + i + ".Visible", shown);
            if (!shown) continue;
            var c = contracts.get(i);
            ui.set("#GuildeContractName" + i + ".Text", c.title() + " - " + c.objective());
            ui.set("#GuildeContractBar" + i + ".Value", (float) c.progress() / Math.max(1, c.count()));
            ui.set("#GuildeContractProg" + i + ".Text", c.done() ? "ACCOMPLI" : c.progress() + " / " + c.count());
            ui.set("#GuildeContractReward" + i + ".Text", c.treasury() + " Or");
        }
        long days = com.eldanior.system.boards.GuildBoard.daysLeft();
        ui.set("#GuildeContractsEnd.Text", days == 0 ? "Fin ce soir" : "Fin dans " + days + " j");
        int missions = com.eldanior.system.quest.chapitres.GuildQuests.missionCount(playerUUID);   // quetes depuis le 2026-11-19
        ui.set("#GuildeMissions.Text", "Vos missions : " + missions + " / " + com.eldanior.system.boards.GuildBoard.MAX_TAKEN + " (tableau de guilde)");
    }

    // ==================== MEMBRES (cartes, 2026-12-03) ====================

    /** Un membre tel qu'affiche : connecte ou non, pseudo, role, niveau, classe, derniere presence. */
    private record Row(UUID uuid, String name, String role, int level, String className, boolean online, long seen) {}

    private static int roleOrder(String role) {
        return "CHEF".equals(role) ? 0 : "OFFICER".equals(role) ? 1 : 2;
    }

    /** Membres tries : Chef, Officiers, Membres ; connectes d'abord ; puis par pseudo. Met a jour la fiche des connectes. */
    private static List<Row> rows(Guild guild) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        List<Row> out = new ArrayList<>();
        for (UUID u : guild.getMembers()) {
            var fd = com.eldanior.system.fakedata.FakeData.profile(u);          // /es fakedata (essai de l'interface)
            if (fd != null) {
                out.add(new Row(u, fd.name(), fd.guildRole(), fd.level(), fd.className(), fd.online(),
                        com.eldanior.system.fakedata.FakeData.lastSeen(u)));
                continue;
            }
            PlayerRef pr = Universe.get().getPlayer(u);
            if (pr != null && pr.getReference() != null) {
                try {
                    var r = pr.getReference();
                    PlayerLevelData d = r.getStore().getComponent(r, type);
                    guild.touch(u, pr.getUsername());
                    if (d != null) guild.note(u, d.getGuildRole(), d.getLevel(), d.getPlayerClassId());
                } catch (Exception e) { EldaniorLogger.error("GuildeTab", e); }
            }
            Guild.MemberInfo m = guild.knownInfo(u);
            String name = pr != null ? pr.getUsername()
                    : m != null && !m.name.isEmpty() ? m.name
                    : u.equals(guild.getFounderUUID()) ? guild.getFounderName()
                    : com.eldanior.system.social.Amis.name(u);
            String cls = "";
            if (m != null && !m.classId.isEmpty()) {
                var c = com.eldanior.system.classes.ClassManager.get(m.classId);
                cls = c != null ? c.getDisplayName() : "";
            }
            out.add(new Row(u, name, guild.roleOf(u), m != null ? m.level : 0, cls, pr != null,
                    m != null ? m.seen : com.eldanior.system.social.Amis.lastSeen(u)));
        }
        out.sort(Comparator.comparingInt((Row r) -> roleOrder(r.role()))
                .thenComparing(r -> !r.online())
                .thenComparing(r -> r.name().toLowerCase(Locale.ROOT)));
        return out;
    }

    private static String roleLabel(String role) {
        GuildRole r = GuildRole.fromString(role);
        return r != null ? r.getDisplayName() : "Membre";
    }

    private static String roleColor(String role) {
        return "CHEF".equals(role) ? "#f2c45e" : "OFFICER".equals(role) ? "#7fb4ff" : "#9aa4b8";
    }

    private static String ago(long at) {
        if (at <= 0) return "Hors ligne";
        long m = (System.currentTimeMillis() - at) / 60_000L;
        if (m < 2) return "Hors ligne · à l'instant";
        if (m < 60) return "Hors ligne · vu il y a " + m + " min";
        if (m < 48 * 60) return "Hors ligne · vu il y a " + m / 60 + " h";
        return "Hors ligne · vu il y a " + m / (24 * 60) + " j";
    }

    private static void populateMembers(UICommandBuilder ui, Guild guild, UUID viewer, boolean isChef) {
        List<Row> list = rows(guild);
        List<UUID> order = new ArrayList<>();
        for (Row r : list) order.add(r.uuid());
        playerCachedMembers.put(viewer, order);

        int online = 0, officers = 0;
        for (Row r : list) { if (r.online()) online++; if ("OFFICER".equals(r.role())) officers++; }
        ui.set("#GmCountOnline.Text", String.valueOf(online));
        ui.set("#GmCountTotal.Text", list.size() + " / " + guild.getMaxMembers());
        ui.set("#GmCountOfficers.Text", String.valueOf(officers));

        UUID sel = selectedMember.get(viewer);
        if (sel != null && !order.contains(sel)) { selectedMember.remove(viewer); kickConfirm.remove(viewer); sel = null; }

        for (int i = 0; i < MAX_MEMBER_SLOTS; i++) {
            boolean on = i < list.size();
            ui.set("#GmRow" + i + ".Visible", on);
            if (!on) continue;
            Row r = list.get(i);
            boolean me = r.uuid().equals(viewer);
            String name = r.name() == null || r.name().isEmpty() ? "?" : r.name();
            ui.set("#GmRow" + i + "On.Visible", r.uuid().equals(sel));
            ui.set("#GmAccent" + i + ".Background", roleColor(r.role()));
            ui.set("#GmInitial" + i + ".Text", name.substring(0, 1).toUpperCase(Locale.ROOT));
            ui.set("#GmInitial" + i + ".Style.TextColor", r.online() ? "#e8b34f" : "#7d8798");
            ui.set("#GmDotOn" + i + ".Visible", r.online());
            ui.set("#GmDotOff" + i + ".Visible", !r.online());
            ui.set("#GmName" + i + ".Text", name + (me ? "  (vous)" : ""));
            ui.set("#GmName" + i + ".Style.TextColor", r.online() ? "#eef2f8" : "#a3acba");
            ui.set("#GmLvlBox" + i + ".Visible", r.level() > 0);
            if (r.level() > 0) ui.set("#GmLvl" + i + ".Text", "Niv. " + r.level());
            ui.set("#GmRole" + i + ".Text", roleLabel(r.role()));
            ui.set("#GmRole" + i + ".Style.TextColor", roleColor(r.role()));
            String info = r.online() ? "En ligne" + (r.className().isEmpty() ? "" : " · " + r.className()) : ago(r.seen());
            ui.set("#GmInfo" + i + ".Text", info);
            ui.set("#GmInfo" + i + ".Style.TextColor", r.online() ? "#8fd9a0" : "#8a94a8");
        }

        // Fiche du membre choisi et actions du Chef
        Row chosen = null;
        for (Row r : list) if (r.uuid().equals(sel)) chosen = r;
        boolean confirm = chosen != null && kickConfirm.contains(viewer);
        if (chosen == null) {
            ui.set("#GmSelName.Text", "Aucun membre choisi");
            ui.set("#GmSelRole.Text", "");
            ui.set("#GmSelInfo.Text", "Cliquez sur un membre de la liste.");
        } else {
            ui.set("#GmSelName.Text", chosen.name() + (chosen.level() > 0 ? "  ·  Niv. " + chosen.level() : ""));
            ui.set("#GmSelRole.Text", roleLabel(chosen.role()));
            ui.set("#GmSelRole.Style.TextColor", roleColor(chosen.role()));
            String info = chosen.online() ? "En ligne" + (chosen.className().isEmpty() ? "" : " · " + chosen.className()) : ago(chosen.seen());
            if (confirm) info = "Exclure " + chosen.name() + " de la guilde ?";
            ui.set("#GmSelInfo.Text", info);
        }
        ui.set("#GmSelInfo.Style.TextColor", confirm ? "#ffd27a" : "#9aa4b8");
        boolean self = chosen != null && chosen.uuid().equals(viewer);
        boolean act = isChef && chosen != null && !self && !"CHEF".equals(chosen.role());
        ui.set("#GmBtnPromote.Visible", act && !confirm && "MEMBER".equals(chosen.role()));
        ui.set("#GmBtnDemote.Visible", act && !confirm && "OFFICER".equals(chosen.role()));
        ui.set("#GmBtnKick.Visible", act && !confirm);
        ui.set("#GmBtnConfirm.Visible", act && confirm);
        ui.set("#GmBtnCancel.Visible", act && confirm);
        String note = chosen == null ? "" : self ? "C'est vous." : "CHEF".equals(chosen.role()) ? "Chef de la guilde."
                : !isChef ? "Seul le Chef gère les rangs." : "";
        ui.set("#GmSelNote.Visible", !act);
        ui.set("#GmSelNote.Text", note);
    }

    /** Clic sur la carte i : ce membre est choisi (second clic = plus rien de choisi). */
    public static void handleSelect(UUID viewer, String slotIndex) {
        if (viewer == null) return;
        kickConfirm.remove(viewer);
        try {
            int i = Integer.parseInt(slotIndex);
            List<UUID> cached = playerCachedMembers.getOrDefault(viewer, List.of());
            if (i < 0 || i >= cached.size()) return;
            UUID u = cached.get(i);
            if (u.equals(selectedMember.get(viewer))) selectedMember.remove(viewer);
            else selectedMember.put(viewer, u);
        } catch (NumberFormatException ignored) { }
    }

    /** « Exclure » (true) demande confirmation, « Annuler » (false) la retire. */
    public static void askKick(UUID viewer, boolean ask) {
        if (viewer == null) return;
        if (ask && selectedMember.containsKey(viewer)) kickConfirm.add(viewer);
        else kickConfirm.remove(viewer);
    }

    // ==================== ACTIONS DU CHEF (membre choisi) ====================

    /** Membre choisi par le Chef, ni lui-meme ni absent de la guilde ; null sinon. */
    private static UUID chosenTarget(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (data == null || !data.isGuildChef()) return null;
        UUID me = Players.uuid(ref, store);
        UUID target = me != null ? selectedMember.get(me) : null;
        Guild g = me != null ? GuildManager.getPlayerGuild(me) : null;
        if (target == null || target.equals(me) || g == null || !g.hasMember(target)) return null;
        return target;
    }

    private static void tell(Ref<EntityStore> ref, Store<EntityStore> store, String text) {
        Player player = store.getComponent(ref, Player.getComponentType());
        if (player != null) Players.send(player, Message.raw(text));
    }

    /** Change le role d'un membre connecte (le role vit dans ses donnees de joueur). */
    private static boolean setRole(Ref<EntityStore> ref, Store<EntityStore> store, String role, String toTarget, String toChef) {
        UUID target = chosenTarget(ref, store);
        if (target == null) return false;
        UUID me = Players.uuid(ref, store);
        Guild g = GuildManager.getPlayerGuild(me);
        PlayerRef targetRef = Universe.get().getPlayer(target);
        if (targetRef == null || targetRef.getReference() == null) {
            tell(ref, store, "Ce joueur est hors ligne : son rang changera quand il sera connecté.");
            return false;
        }
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        try {
            var tRef = targetRef.getReference();
            var tStore = tRef.getStore();
            PlayerLevelData tData = tStore.getComponent(tRef, type);
            if (tData == null) return false;
            PlayerLevelData tCopy = (PlayerLevelData) tData.clone();
            if (tCopy == null) return false;
            tCopy.setGuildRole(role);
            tStore.putComponent(tRef, type, tCopy);
            if (g != null) g.note(target, role, tCopy.getLevel(), tCopy.getPlayerClassId());
            targetRef.sendMessage(Message.raw(toTarget));
        } catch (Exception e) { EldaniorLogger.error("GuildeTab", e); return false; }
        tell(ref, store, targetRef.getUsername() + " " + toChef);
        return true;
    }

    public static boolean handlePromote(Ref<EntityStore> ref, Store<EntityStore> store) {
        return setRole(ref, store, "OFFICER", "Vous avez été promu Officier !", "promu Officier.");
    }

    public static boolean handleDemote(Ref<EntityStore> ref, Store<EntityStore> store) {
        return setRole(ref, store, "MEMBER", "Vous avez été rétrogradé au rang de Membre.", "rétrogradé au rang de Membre.");
    }

    public static boolean handleKick(Ref<EntityStore> ref, Store<EntityStore> store) {
        UUID me = Players.uuid(ref, store);
        UUID target = chosenTarget(ref, store);
        if (me != null) kickConfirm.remove(me);
        if (target == null) return false;
        Guild g = GuildManager.getPlayerGuild(me);
        Guild.MemberInfo info = g != null ? g.knownInfo(target) : null;
        String targetName = info != null && !info.name.isEmpty() ? info.name : com.eldanior.system.social.Amis.name(target);

        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerRef targetRef = Universe.get().getPlayer(target);
        if (targetRef != null) {
            try {
                var tRef = targetRef.getReference();
                if (tRef != null) {
                    var tStore = tRef.getStore();
                    PlayerLevelData tData = tStore.getComponent(tRef, type);
                    if (tData != null) {
                        PlayerLevelData tCopy = (PlayerLevelData) tData.clone();
                        if (tCopy != null) {
                            tCopy.setGuildId("");
                            tCopy.setGuildRole("");
                            tStore.putComponent(tRef, type, tCopy);
                        }
                    }
                }
                targetRef.sendMessage(Message.raw("Vous avez été exclu de la guilde."));
            } catch (Exception e) { EldaniorLogger.error("GuildeTab", e); }
        }
        GuildManager.leaveGuild(target);
        selectedMember.remove(me);
        tell(ref, store, targetName + " a été exclu de la guilde.");
        return true;
    }

    // ==================== OPEN GUILDS (NO GUILD STATE) ====================

    private static void populateOpenGuilds(UICommandBuilder ui, UUID myUUID) {
        List<Guild> openGuilds = GuildManager.getOpenGuilds();
        List<String> cachedIds = playerCachedOpenGuilds.computeIfAbsent(myUUID, k -> new ArrayList<>());
        cachedIds.clear();

        // Pagination
        int totalGuilds = openGuilds.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) totalGuilds / MAX_OPEN_GUILD_SLOTS));
        int currentPage = openGuildPages.getOrDefault(myUUID, 0);
        if (currentPage >= totalPages) currentPage = totalPages - 1;
        if (currentPage < 0) currentPage = 0;
        openGuildPages.put(myUUID, currentPage);

        int startIdx = currentPage * MAX_OPEN_GUILD_SLOTS;

        ui.set("#GOpenPage.Text", (currentPage + 1) + "/" + totalPages);

        for (int i = 0; i < MAX_OPEN_GUILD_SLOTS; i++) {
            int guildIdx = startIdx + i;
            if (guildIdx < totalGuilds) {
                Guild g = openGuilds.get(guildIdx);
                cachedIds.add(g.getId());
                ui.set("#GOpenGuild" + i + ".Visible", true);
                ui.set("#GOpenGuildName" + i + ".Text", g.getName() + " " + g.getFormattedTag());
                ui.set("#GOpenGuildMembers" + i + ".Text", g.getMemberCount() + " / " + g.getMaxMembers());
                ui.set("#GOpenGuildBtn" + i + ".Text", "REJOINDRE");
            } else {
                ui.set("#GOpenGuild" + i + ".Visible", false);
            }
        }
    }

    // ==================== OPEN GUILDS PAGINATION ====================

    public static void handleOpenNext(UUID playerUUID) {
        openGuildPages.merge(playerUUID, 1, Integer::sum);
    }

    public static void handleOpenPrev(UUID playerUUID) {
        openGuildPages.compute(playerUUID, (k, v) -> v != null && v > 0 ? v - 1 : 0);
    }

    // ==================== EXISTING HANDLERS (kept) ====================

    public static boolean handleLeave(Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null || !data.hasGuild()) return false;

        UUID uuid = Players.uuid(ref, store);

        if (data.isGuildChef()) {
            Guild guild = GuildManager.getPlayerGuild(uuid);
            if (guild != null && guild.getMemberCount() > 1) {
                Player player = store.getComponent(ref, Player.getComponentType());
                if (player != null) {
                    Players.send(player, Message.raw("Transferez le role de Chef ou dissolvez la guilde."));
                }
                return false;
            }
            if (guild != null) GuildManager.disbandGuild(guild.getId());
        }

        PlayerLevelData copy = (PlayerLevelData) data.clone();
        if (copy == null) return false;
        copy.setGuildId("");
        copy.setGuildRole("");
        store.putComponent(ref, type, copy);

        GuildManager.leaveGuild(uuid);
        return true;
    }

    public static boolean handleDisband(Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null || !data.isGuildChef()) return false;

        UUID uuid = Players.uuid(ref, store);
        Guild guild = GuildManager.getPlayerGuild(uuid);
        if (guild == null) return false;

        for (UUID memberUUID : new HashSet<>(guild.getMembers())) {
            PlayerRef memberRef = Universe.get().getPlayer(memberUUID);
            if (memberRef != null) {
                var mRef = memberRef.getReference();
                if (mRef != null) {
                    var mStore = mRef.getStore();
                    PlayerLevelData mData = mStore.getComponent(mRef, type);
                    if (mData != null) {
                        PlayerLevelData mCopy = (PlayerLevelData) mData.clone();
                        if (mCopy != null) {
                            mCopy.setGuildId("");
                            mCopy.setGuildRole("");
                            mStore.putComponent(mRef, type, mCopy);
                        }
                    }
                }
                memberRef.sendMessage(Message.raw("La guilde a ete dissoute."));
            }
        }

        GuildManager.disbandGuild(guild.getId());
        return true;
    }

    public static boolean handleWithdraw(Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null || !data.isGuildChef()) return false;

        UUID uuid = Players.uuid(ref, store);
        Guild guild = GuildManager.getPlayerGuild(uuid);
        if (guild == null || !guild.withdrawTreasury(1000)) return false;

        PlayerLevelData wCopy = (PlayerLevelData) data.clone();
        if (wCopy == null) return false;
        wCopy.addMoney(1000);
        store.putComponent(ref, type, wCopy);

        Player player = store.getComponent(ref, Player.getComponentType());
        if (player != null) Players.send(player, Message.raw("-1000 Or retire de la tresorerie !"));
        return true;
    }

    public static boolean handleDeposit(Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null || !data.hasGuild()) return false;
        if (data.getMoney() < 1000) return false;

        UUID uuid = Players.uuid(ref, store);
        Guild guild = GuildManager.getPlayerGuild(uuid);
        if (guild == null) return false;

        PlayerLevelData dCopy = (PlayerLevelData) data.clone();
        if (dCopy == null) return false;
        dCopy.removeMoney(1000);
        store.putComponent(ref, type, dCopy);
        guild.addTreasury(1000);

        Player player = store.getComponent(ref, Player.getComponentType());
        if (player != null) Players.send(player, Message.raw("+1000 Or depose dans la tresorerie !"));
        return true;
    }

    public static boolean handleToggleRecruitment(Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null || !data.isGuildChef()) return false;

        UUID uuid = Players.uuid(ref, store);
        Guild guild = GuildManager.getPlayerGuild(uuid);
        if (guild == null) return false;

        guild.setOpenRecruitment(!guild.isOpenRecruitment());

        Player player = store.getComponent(ref, Player.getComponentType());
        if (player != null) {
            if (guild.isOpenRecruitment()) {
                Players.send(player, Message.raw("Recrutement ouvert !"));
            } else {
                Players.send(player, Message.raw("Recrutement ferme."));
            }
        }
        return true;
    }

    public static boolean handleJoinByIndex(String slotIndex, Ref<EntityStore> ref, Store<EntityStore> store) {
        int idx;
        try { idx = Integer.parseInt(slotIndex); } catch (NumberFormatException e) { return false; }
        UUID myUUID = Players.uuid(ref, store);
        List<String> cachedGuilds = playerCachedOpenGuilds.getOrDefault(myUUID, new ArrayList<>());
        if (idx < 0 || idx >= cachedGuilds.size()) return false;

        String guildId = cachedGuilds.get(idx);
        Guild guild = GuildManager.get(guildId);
        if (guild == null || !guild.isOpenRecruitment() || guild.isFull()) return false;   // complete : GuildUpgrade.EFFECTIFS

        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null || !data.canJoinGuild()) return false;

        PlayerLevelData copy = (PlayerLevelData) data.clone();
        if (copy == null) return false;
        copy.setGuildId(guild.getId());
        copy.setGuildRole("MEMBER");
        store.putComponent(ref, type, copy);

        GuildManager.joinGuild(myUUID, guild);

        Player player = store.getComponent(ref, Player.getComponentType());
        if (player != null) {
            com.eldanior.system.titles.TitleManager.checkAndUnlockTitles(ref, store, copy, Players.ref(player));
            Players.send(player, Message.raw("Vous avez rejoint la guilde " + guild.getFormattedName() + " !"));
        }
        return true;
    }

    // ==================== UTILS ====================

    /** Nettoyage memoire quand un joueur se deconnecte */
    public static void cleanupPlayer(java.util.UUID uuid) {
        openGuildPages.remove(uuid);
        playerCachedMembers.remove(uuid);
        selectedMember.remove(uuid);
        kickConfirm.remove(uuid);
        playerCachedOpenGuilds.remove(uuid);
    }
}
