package com.eldanior.system.tracking;

import com.eldanior.system.boards.BountyBoard;
import com.eldanior.system.boards.DungeonBosses;
import com.eldanior.system.boards.MonsterContracts;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.corps.CorpsManager;
import com.eldanior.system.guards.GuardManager;
import com.eldanior.system.guards.GuardType;
import com.eldanior.system.guards.MartialDuels;
import com.eldanior.system.guards.NpcServices;
import com.eldanior.system.quest.PlayerQuest;
import com.eldanior.system.quest.QuestManager;
import com.eldanior.system.quest.QuestModel;
import com.eldanior.system.quest.QuestType;
import com.eldanior.system.quest.chapitres.ChapterQuests;
import com.eldanior.system.quest.chapitres.ChapterQuests.Kind;
import com.eldanior.system.quest.chapitres.ChapterQuests.Objective;
import com.eldanior.system.quest.dialogue.NpcDialogueQuest;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Ce que le joueur doit suivre (2026-12-02, regles de l'utilisateur) :
 * <ol>
 *   <li>son corps tant qu'il contient des objets (30 min) ;</li>
 *   <li>la quete suivie (sinon la principale), puis ses autres quetes en cours : premier attendu pas encore rempli qui a
 *       un lieu ; tous remplis : le PNJ a qui rendre la quete.</li>
 * </ol>
 * La premiere cible porte la fleche, les suivantes ne sont qu'une icone dans la boussole ({@link #MAX} au plus).
 *
 * Par attendu : « abattre » = zone de chasse connue la plus proche (contrat, monstre etoile, boss, poste de PNJ du role),
 * ou le monstre vivant le plus proche a moins de {@link #HUNT_SCAN} blocs s'il est plus pres ; Sensei, adversaire designe ;
 * prime d'un joueur = SEULEMENT la derniere ville qui l'a vu (jamais sa position), criminel = son repaire, contrat = sa zone.
 * Pas de lieu (objets, niveau, duel de joueurs, guilde) : attendu suivant.
 *
 * Appele dans le thread du monde du joueur (lecture des entites vivantes de ce monde).
 */
final class TrackResolver {

    private TrackResolver() {}

    static final int MAX = 4;
    static final double HUNT_SCAN = 64;

    static List<TrackTarget> resolve(UUID me, Store<EntityStore> store, Player player, PlayerLevelData data, Vector3d pos) {
        World world = store.getExternalData().getWorld();
        Ctx ctx = new Ctx(store, world.getName(), pos, player, data);
        List<TrackTarget> out = new ArrayList<>();

        CorpsManager.Spot corps = CorpsManager.newestOf(me);
        if (corps != null && System.currentTimeMillis() - corps.born() < CorpsManager.LIFETIME_MS)
            out.add(new TrackTarget("corps", TrackKind.CORPS, "Votre corps", corps.world(), corps.pos(), 3));

        for (PlayerQuest pq : ordered(me)) {
            if (out.size() >= MAX) break;
            TrackTarget t = ofQuest(pq, ctx);
            if (t != null && out.stream().noneMatch(o -> o.id().equals(t.id()))) out.add(t);
        }
        return out;
    }

    /** Ce qu'il faut pour resoudre : monde et position du joueur. */
    private record Ctx(Store<EntityStore> store, String world, Vector3d pos, Player player, PlayerLevelData data) {}

    /** Quete suivie, puis la principale, puis les autres en cours (comme le guide sous la boussole). */
    private static List<PlayerQuest> ordered(UUID me) {
        List<PlayerQuest> out = new ArrayList<>();
        PlayerQuest active = QuestManager.getActiveQuest(me);
        if (active != null && !active.isCompleted()) out.add(active);
        List<PlayerQuest> all = QuestManager.getPlayerQuests(me);
        for (PlayerQuest pq : all) {
            QuestModel m = QuestManager.getQuest(pq.getQuestId());
            if (m != null && m.isMainStory() && !pq.isCompleted() && !out.contains(pq)) out.add(pq);
        }
        for (PlayerQuest pq : all) if (!pq.isCompleted() && !out.contains(pq)) out.add(pq);
        return out;
    }

    // ==================== quetes ====================

    private static TrackTarget ofQuest(PlayerQuest pq, Ctx ctx) {
        QuestModel m = QuestManager.getQuest(pq.getQuestId());
        if (m == null) return null;
        if (m instanceof NpcDialogueQuest nq) return nq.isInfoOnly() ? null : questGiver(nq.getNpcGiverId(), "Parler à ", ctx);
        if (m instanceof ChapterQuests.ActQuest aq) return ofAct(aq.act, pq, ctx);
        return ofClassic(m, pq, ctx);
    }

    private static TrackTarget ofAct(ChapterQuests.Act a, PlayerQuest pq, Ctx ctx) {
        boolean all = true;
        for (Objective o : a.objectives) {
            boolean done = pq.isCompleted() || (o.kind() == Kind.DUEL_RANK
                    ? ChapterQuests.beaten(pq).size() >= o.amount()
                    : met(ChapterQuests.progress(o, pq, ctx.data, ctx.player)));
            if (done) continue;
            all = false;
            TrackTarget t = ofObjective(o, a, pq, ctx);
            if (t != null) return t;
        }
        return all ? chapterGiver(a.chain.giver, ctx) : null;
    }

    private static boolean met(int[] p) { return p[0] >= p[1]; }

    private static TrackTarget ofObjective(Objective o, ChapterQuests.Act a, PlayerQuest pq, Ctx ctx) {
        return switch (o.kind()) {
            case KILL -> hunt(o.target(), o.label(), ctx);
            case DUEL_SENSEI -> nearestPost(p -> p.getType() == GuardType.SENSEI, TrackKind.QUETE, "", ctx);
            case TALK -> {                                                                         // Tutoriel : le Guide, PNJ du Hub, Gardien
                java.util.List<String> seen = com.eldanior.system.quest.chapitres.TutorielHub.HUB.equalsIgnoreCase(o.target())
                        ? com.eldanior.system.quest.chapitres.TutorielHub.greetedIds(pq) : java.util.List.of();
                yield nearestPost(p -> com.eldanior.system.quest.chapitres.TutorielHub.talkTarget(o.target(), p)
                        && !seen.contains(p.getId().replace(":", "").replace("|", "").replace(",", "")), TrackKind.QUETE, "Parler à ", ctx);
            }
            case VISIT -> {                                                                        // tutoriel du Hub (2026-12-09)
                com.eldanior.system.territory.hub.Hub.Lieu l = com.eldanior.system.territory.hub.Hub.Lieu.of(o.target());
                com.eldanior.system.territory.hub.Hub.Place pl = com.eldanior.system.territory.hub.Hub.place(l);
                yield pl == null ? null : new TrackTarget("lieu:" + l.key, TrackKind.QUETE, "Aller à " + l.label, pl.world(), pl.pos(),
                        Math.max(3, pl.radius() * 0.5));
            }
            case DUEL_RANK -> {
                String id = ChapterQuests.designated(pq);
                MartialDuels.Candidate c = id != null ? MartialDuels.of(id) : null;
                if (c == null) yield chapterGiver(a.chain.giver, ctx);                            // le Sensei en designe un
                GuardManager.Post p = GuardManager.post(id);
                Vector3d live = p != null && c.world().equals(ctx.world) ? live(ctx.store, p.getGuard()) : null;
                yield new TrackTarget("post:" + id, TrackKind.QUETE, "Défier " + c.name(), c.world(),
                        live != null ? live : c.position(), 4);
            }
            case PRIME -> prime(o.target(), ctx);
            case DAILY -> {
                QuestModel daily = QuestManager.getQuest(o.target());
                yield daily != null && !(daily instanceof ChapterQuests.ActQuest) ? ofClassic(daily, pq, ctx) : null;
            }
            default -> null;                                                                       // objets, niveau, duel de joueurs, guilde
        };
    }

    /** Quete classique (journalieres, anciennes quetes de PNJ) : chasse en cours, sinon retour au donneur une fois remplie. */
    private static TrackTarget ofClassic(QuestModel m, PlayerQuest pq, Ctx ctx) {
        boolean done = pq.isCompleted() || pq.getProgress() >= Math.max(1, m.getTargetAmount());
        if (!done) return m.getType() == QuestType.CHASSE && m.getTargetId() != null ? hunt(m.getTargetId(), m.getObjectiveText(), ctx) : null;
        return questGiver(m.getNpcGiverId(), "Rendre la quête : ", ctx);
    }

    /** Donneur d'une quete en chapitres (NpcServices.chapterGiver : « sensei », « alchimiste », « poste:12 »...). */
    private static TrackTarget chapterGiver(String giver, Ctx ctx) {
        if (giver == null) return null;
        TrackTarget t = nearestPost(p -> giver.equals(NpcServices.chapterGiver(p)), TrackKind.QUETE, "Rendre la quête : ", ctx);
        return t;
    }

    /** Donneur d'une quete classique (Post.quest = QuestModel.npcGiverId). */
    private static TrackTarget questGiver(String giver, String prefix, Ctx ctx) {
        if (giver == null) return null;
        return nearestPost(p -> giver.equals(p.getQuestGiver()), TrackKind.QUETE, prefix, ctx);
    }

    // ==================== primes ====================

    private static TrackTarget prime(String key, Ctx ctx) {
        if (key == null) return null;
        if (key.startsWith("contrat:")) {
            for (MonsterContracts.Contract c : MonsterContracts.getContracts()) {
                MonsterContracts.Zone z = c.zone();
                if (!c.key().equals(key) || z == null) continue;
                return new TrackTarget(key, c.getStars() > 0 ? TrackKind.ETOILE : TrackKind.CHASSE, c.title(), z.world(), z.pos(), 12);
            }
            return null;
        }
        UUID player = parseUuid(key);
        if (player != null) {                                                                   // joueur : derniere ville qui l'a vu, rien d'autre
            BountyBoard.TownSeen town = BountyBoard.lastTown(player);
            return town == null ? null : new TrackTarget("town:" + player, TrackKind.PRIME, "Vu en dernier à " + town.name(),
                    town.world(), new Vector3d(town.x(), town.y(), town.z()), town.radius());
        }
        GuardManager.Post p = GuardManager.post(key);                                           // criminel : son repaire
        return p == null ? null : new TrackTarget("post:" + key, TrackKind.PRIME, "Repaire de " + p.displayName(), p.getWorld(), p.position(), 8);
    }

    private static UUID parseUuid(String s) {
        try { return s.length() == 36 ? UUID.fromString(s) : null; } catch (IllegalArgumentException e) { return null; }
    }

    // ==================== chasse ====================

    /** Le role correspond-il a l'un des motifs « zombie|skeleton » (comme ChapterQuests.onMobKill) ? « * » : ignore. */
    private static boolean matches(String role, String[] pats) {
        if (role == null) return false;
        String r = role.toLowerCase();
        for (String t : pats) if (!t.isBlank() && !t.equals("*") && r.contains(t)) return true;
        return false;
    }

    private static TrackTarget hunt(String pattern, String label, Ctx ctx) {
        if (pattern == null) return null;
        String[] pats = pattern.toLowerCase().split("\\|");
        Best best = new Best(ctx);
        for (MonsterContracts.Contract c : MonsterContracts.getContracts()) {                   // contrats du jour, pas encore reclames
            MonsterContracts.Zone z = c.zone();
            if (z == null || c.getClaimedBy() != null || !matches(c.getRole(), pats)) continue;
            best.offer(new TrackTarget("contrat:" + z.id(), c.getStars() > 0 ? TrackKind.ETOILE : TrackKind.CHASSE,
                    "Zone de chasse : " + c.title(), z.world(), z.pos(), 12));
        }
        for (MonsterContracts.Zone z : MonsterContracts.getZones())                              // zones a espece fixee
            if (matches(z.role(), pats))
                best.offer(new TrackTarget("contrat:" + z.id(), z.stars() > 0 ? TrackKind.ETOILE : TrackKind.CHASSE,
                        "Zone de chasse : " + z.name(), z.world(), z.pos(), 12));
        for (DungeonBosses.Boss b : DungeonBosses.all())
            if (b.getDeadAt() == 0 && matches(b.getRole(), pats))
                best.offer(new TrackTarget("boss:" + b.getName(), TrackKind.BOSS, b.kind() + " : " + b.getName(), b.getWorld(), b.getPos(), 10));
        for (GuardManager.Post p : GuardManager.getPosts())                                     // « criminel » : postes des criminels
            if (p.isAlive() && matches(p.getType().getRoleId(), pats))
                best.offer(new TrackTarget("post:" + p.getId(), TrackKind.CHASSE, p.displayName(), p.getWorld(), p.position(), 6));

        TrackTarget prey = prey(pats, label, ctx);                                               // un monstre vivant tout pres
        if (prey != null && (best.target == null || !best.sameWorld || best.dist > dist(ctx.pos, prey.pos()))) return prey;
        return best.target;
    }

    /** Monstre vivant du role le plus proche, a moins de HUNT_SCAN blocs. */
    private static TrackTarget prey(String[] pats, String label, Ctx ctx) {
        Ref<EntityStore> found = null;
        Vector3d at = null;
        double bestD = Double.MAX_VALUE;
        for (Ref<EntityStore> e : new ArrayList<>(TargetUtil.getAllEntitiesInSphere(ctx.pos, HUNT_SCAN, ctx.store))) {
            if (e == null || !e.isValid()) continue;
            NPCComponent npc = ctx.store.getComponent(e, NPCComponent.getComponentType());
            if (npc == null || !matches(npc.getRoleName(), pats)) continue;
            if (ctx.store.getComponent(e, DeathComponent.getComponentType()) != null) continue;
            TransformComponent t = ctx.store.getComponent(e, TransformComponent.getComponentType());
            if (t == null) continue;
            Vector3d p = new Vector3d(t.getPosition());
            double d = dist(ctx.pos, p);
            if (d < bestD) { bestD = d; found = e; at = p; }
        }
        if (found == null) return null;
        return new TrackTarget("proie", TrackKind.CHASSE, label, ctx.world, at, 3);
    }

    // ==================== outils ====================

    /** Poste le plus proche (dans le monde du joueur d'abord), a la position du PNJ s'il est apparu dans ce monde. */
    private static TrackTarget nearestPost(Predicate<GuardManager.Post> filter, TrackKind kind, String prefix, Ctx ctx) {
        GuardManager.Post found = null;
        Best best = new Best(ctx);
        for (GuardManager.Post p : GuardManager.getPosts()) {
            if (!filter.test(p)) continue;
            TrackTarget t = new TrackTarget("post:" + p.getId(), kind, null, p.getWorld(), p.position(), 4);
            if (best.offer(t)) found = p;
        }
        if (found == null) return null;
        Vector3d live = found.getWorld().equals(ctx.world) ? live(ctx.store, found.getGuard()) : null;
        return new TrackTarget("post:" + found.getId(), kind, prefix + found.displayName(), found.getWorld(),
                live != null ? live : found.position(), 4);
    }

    /** Position d'une entite vivante de ce monde, null si elle n'y est pas chargee. */
    static Vector3d live(Store<EntityStore> store, UUID id) {
        if (id == null) return null;
        Ref<EntityStore> r = store.getExternalData().getWorld().getEntityStore().getRefFromUUID(id);
        if (r == null || !r.isValid()) return null;
        TransformComponent t = store.getComponent(r, TransformComponent.getComponentType());
        return t != null ? new Vector3d(t.getPosition()) : null;
    }

    static double dist(Vector3d a, Vector3d b) { return Math.hypot(a.x - b.x, a.z - b.z); }

    /** Meilleure cible : d'abord dans le monde du joueur, la plus proche. */
    private static final class Best {
        final Ctx ctx;
        TrackTarget target;
        boolean sameWorld;
        double dist = Double.MAX_VALUE;

        Best(Ctx ctx) { this.ctx = ctx; }

        boolean offer(TrackTarget t) {
            boolean same = ctx.world.equals(t.world());
            double d = same ? dist(ctx.pos, t.pos()) : Double.MAX_VALUE;
            if (target == null || same && !sameWorld || same == sameWorld && d < dist) {
                target = t; sameWorld = same; dist = d;
                return true;
            }
            return false;
        }
    }
}
