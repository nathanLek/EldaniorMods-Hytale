package com.eldanior.system.guild;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class Guild {

    private final String id;
    private final String name;
    private final String tag;
    private UUID founderUUID;
    private String founderName;

    private volatile boolean openRecruitment = false;

    // Stats de guilde (thread-safe)
    private final AtomicInteger totalMobKills = new AtomicInteger(0);
    private final AtomicInteger totalPlayerKills = new AtomicInteger(0);
    private final AtomicInteger totalDeaths = new AtomicInteger(0);
    private final Set<UUID> members = ConcurrentHashMap.newKeySet();

    public Guild(String id, String name, String tag, UUID founderUUID, String founderName) {
        this.id = id;
        this.name = name;
        this.tag = tag;
        this.founderUUID = founderUUID;
        this.founderName = founderName;
        this.members.add(founderUUID);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getTag() { return tag; }
    public UUID getFounderUUID() { return founderUUID; }
    public String getFounderName() { return founderName; }

    // Stats
    public int getTotalMobKills() { return totalMobKills.get(); }
    public int getTotalPlayerKills() { return totalPlayerKills.get(); }
    public int getTotalDeaths() { return totalDeaths.get(); }
    public void addMobKill() { this.totalMobKills.incrementAndGet(); }
    public void addPlayerKill() { this.totalPlayerKills.incrementAndGet(); }
    public void addDeath() { this.totalDeaths.incrementAndGet(); }

    // Tresorerie & Contribution (thread-safe)
    private final AtomicLong treasury = new AtomicLong(0);
    private final AtomicLong contribution = new AtomicLong(0);

    public long getTreasury() { return treasury.get(); }
    public void addTreasury(long amount) { this.treasury.addAndGet(amount); }
    public boolean withdrawTreasury(long amount) {
        long prev = treasury.getAndUpdate(current -> current >= amount ? current - amount : current);
        return prev >= amount;
    }
    public long getContribution() { return contribution.get(); }
    public void addContribution(long points) { this.contribution.addAndGet(points); }
    public void setTreasury(long v) { this.treasury.set(v); }
    public void setContribution(long v) { this.contribution.set(v); }

    // Membres — retourne une copie immuable pour la thread-safety
    public Set<UUID> getMembers() { return Collections.unmodifiableSet(new HashSet<>(members)); }
    public int getMemberCount() { return members.size(); }
    public void addMember(UUID uuid) { members.add(uuid); }
    public void removeMember(UUID uuid) { members.remove(uuid); roster.remove(uuid); }
    public boolean hasMember(UUID uuid) { return members.contains(uuid); }

    // Recrutement ouvert
    public boolean isOpenRecruitment() { return openRecruitment; }
    public void setOpenRecruitment(boolean open) { this.openRecruitment = open; }

    // Ameliorations (GuildUpgrade), achetees chez le Maitre de guilde
    private final int[] upgrades = new int[GuildUpgrade.values().length];
    public int getUpgrade(GuildUpgrade u) { return upgrades[u.ordinal()]; }
    public void setUpgrade(GuildUpgrade u, int level) { upgrades[u.ordinal()] = Math.clamp(level, 0, u.getMaxLevel()); }
    public int getMaxMembers() { return GuildUpgrade.BASE_MEMBERS + getUpgrade(GuildUpgrade.EFFECTIFS) * GuildUpgrade.SLOTS_PER_LEVEL; }
    public boolean isFull() { return members.size() >= getMaxMembers(); }

    // Fiche des membres (2026-12-03, liste des membres de l'onglet Guilde) : pseudo, role, niveau, classe et derniere
    // presence, notes quand le membre est connecte et gardes dans guilds.properties, pour afficher aussi les absents.
    public static final class MemberInfo {
        public volatile String name = "", role = "", classId = "";
        public volatile int level;
        public volatile long seen;
    }

    private final Map<UUID, MemberInfo> roster = new ConcurrentHashMap<>();

    /** Fiche du membre (creee au besoin) ; null si ce n'est pas un membre. */
    public MemberInfo info(UUID uuid) {
        if (uuid == null || !members.contains(uuid)) return null;
        return roster.computeIfAbsent(uuid, k -> new MemberInfo());
    }

    /** Fiche deja connue, sans la creer. */
    public MemberInfo knownInfo(UUID uuid) { return uuid == null ? null : roster.get(uuid); }

    /** Membre connecte : pseudo et presence (InteractionJoueurSystem, chaque seconde). */
    public void touch(UUID uuid, String name) {
        MemberInfo m = info(uuid);
        if (m == null) return;
        if (name != null && !name.isEmpty()) m.name = name;
        m.seen = System.currentTimeMillis();
    }

    /** Role, niveau et classe d'un membre connecte. */
    public void note(UUID uuid, String role, int level, String classId) {
        MemberInfo m = info(uuid);
        if (m == null) return;
        if (role != null && !role.isEmpty()) m.role = role;
        if (level > 0) m.level = level;
        if (classId != null) m.classId = classId;
    }

    /** Role connu d'un membre (CHEF, OFFICER, MEMBER) ; le fondateur est Chef tant que rien d'autre n'est su. */
    public String roleOf(UUID uuid) {
        MemberInfo m = roster.get(uuid);
        if (m != null && !m.role.isEmpty()) return m.role;
        return uuid != null && uuid.equals(founderUUID) ? "CHEF" : "MEMBER";
    }

    /** Fiches pour la sauvegarde : uuid|role|niveau|presence|classe|pseudo, separees par des « ; ». */
    public String rosterToString() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<UUID, MemberInfo> e : roster.entrySet()) {
            if (!members.contains(e.getKey())) continue;
            MemberInfo m = e.getValue();
            if (sb.length() > 0) sb.append(';');
            sb.append(e.getKey()).append('|').append(m.role).append('|').append(m.level).append('|').append(m.seen)
              .append('|').append(clean(m.classId)).append('|').append(clean(m.name));
        }
        return sb.toString();
    }

    public void rosterFromString(String s) {
        if (s == null || s.isEmpty()) return;
        for (String part : s.split(";")) {
            String[] f = part.split("\\|", 6);
            if (f.length < 6) continue;
            try {
                UUID u = UUID.fromString(f[0]);
                if (!members.contains(u)) continue;
                MemberInfo m = roster.computeIfAbsent(u, k -> new MemberInfo());
                m.role = f[1];
                m.level = Integer.parseInt(f[2]);
                m.seen = Long.parseLong(f[3]);
                m.classId = f[4];
                m.name = f[5];
            } catch (Exception ignored) { }
        }
    }

    private static String clean(String v) { return v == null ? "" : v.replace(';', ' ').replace('|', ' '); }

    public String getFormattedTag() { return "[" + tag + "]"; }
    public String getFormattedName() { return name; }
}