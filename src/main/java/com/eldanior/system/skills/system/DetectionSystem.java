package com.eldanior.system.skills.system;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.classes.ClassManager;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.configs.StatConfig;
import com.eldanior.system.guards.GuardType;
import com.eldanior.system.party.Party;
import com.eldanior.system.party.PartyManager;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.asset.type.attitude.Attitude;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.role.support.WorldSupport;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Instinct de Survie (refait le 2026-11-29). Avant : le radar s'allumait des que la portee des menaces depassait 10 blocs,
 * soit des le premier point de Chance, MEME SANS la competence ; il comptait tous les PNJ (villageois, gardes, animaux,
 * groupe) comme des menaces, melangeait les mondes et parcourait toutes les entites du serveur a chaque tick.
 *
 * Maintenant :
 *  - seulement si le joueur a le passif Instinct de Survie (actif) ;
 *  - portee = Portee des menaces (10 blocs + 0,05 par point de Chance, plafond 40) x le multiplicateur du rang ;
 *  - menaces = monstres hostiles aux joueurs, hors-la-loi, et joueurs qui ne sont ni du groupe, ni de la guilde, ni de la
 *    famille ; les joueurs invisibles ou furtifs sont reveles ; les morts, familiers et invocations ne comptent pas ;
 *  - balayage une fois par seconde, dans le monde du joueur seulement ;
 *  - notification en bas a droite quand une NOUVELLE menace entre dans la portee (une toutes les 4 s au plus) : les 3 plus
 *    proches avec leur distance et leur direction (devant, derriere, a gauche, a droite), et le nombre des autres ;
 *  - un point de maitrise par alerte.
 */
public class DetectionSystem extends EntityTickingSystem<EntityStore> {

    private static final long SCAN_MS = 1000;
    private static final long ALERT_MS = 4000;

    private static final class Radar {
        long lastScan, lastAlert;
        Set<Ref<EntityStore>> known = new HashSet<>();
    }

    private static final Map<Ref<EntityStore>, Radar> RADARS = new ConcurrentHashMap<>();

    private record Threat(String label, double dist) {}

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> me = chunk.getReferenceTo(index);
        if (!me.isValid()) return;
        PlayerLevelData data = chunk.getComponent(index, EldaniorSystem.get().getPlayerLevelDataType());
        if (data == null || data.getPassiveRank(PassiveSkill.SURVIVAL_INSTINCT) <= 0) {      // pas la competence : rien
            RADARS.remove(me);
            return;
        }
        long now = System.currentTimeMillis();
        Radar radar = RADARS.computeIfAbsent(me, k -> new Radar());
        if (now - radar.lastScan < SCAN_MS) return;
        radar.lastScan = now;
        if (RADARS.size() > 64) RADARS.keySet().removeIf(r -> !r.isValid());

        try {
            scan(me, data, radar, now, store);
        } catch (Exception e) {
            EldaniorLogger.error("Instinct de Survie", e);
        }
    }

    private static void scan(Ref<EntityStore> me, PlayerLevelData data, Radar radar, long now, Store<EntityStore> store) {
        TransformComponent t = store.getComponent(me, TransformComponent.getComponentType());
        if (t == null) return;
        Vector3d pos = new Vector3d(t.getPosition());
        float range = StatConfig.THREAT_AWARENESS.getFinalValue(data, ClassManager.get(data.getPlayerClassId()));
        if (range <= 0) return;

        Vector3d fwd = forward(me, store);
        Vector3d right = new Vector3d(-fwd.z, 0, fwd.x);                    // meme convention que l'esquive automatique
        List<Threat> threats = new ArrayList<>();
        Set<Ref<EntityStore>> seen = new HashSet<>();
        boolean fresh = false;
        for (Ref<EntityStore> e : new ArrayList<>(TargetUtil.getAllEntitiesInSphere(pos, range, store))) {
            String label = threatLabel(me, e, data, store);
            if (label == null) continue;
            TransformComponent et = store.getComponent(e, TransformComponent.getComponentType());
            if (et == null) continue;
            Vector3d to = new Vector3d(et.getPosition()).sub(pos);
            double dist = to.length();
            seen.add(e);
            if (!radar.known.contains(e)) fresh = true;
            threats.add(new Threat(label + " (" + Math.round(dist) + " m, " + direction(to, fwd, right) + ")", dist));
        }
        radar.known = seen;
        if (!fresh || threats.isEmpty() || now - radar.lastAlert < ALERT_MS) return;
        radar.lastAlert = now;

        threats.sort((a, b) -> Double.compare(a.dist, b.dist));
        StringBuilder msg = new StringBuilder("<color:#ff6b6b>Instinct de Survie :</color> ");
        for (int i = 0; i < Math.min(3, threats.size()); i++) {
            if (i > 0) msg.append("<color:#9aa4b0> · </color>");
            msg.append(threats.get(i).label);
        }
        if (threats.size() > 3) msg.append(" <color:#9aa4b0>+").append(threats.size() - 3).append("</color>");
        PlayerRef pr = store.getComponent(me, PlayerRef.getComponentType());
        if (pr != null) NotificationHelper.sendNotification(pr, msg.toString(), NotificationStyle.Warning);
        data.addSkillProc(PassiveSkill.SURVIVAL_INSTINCT.name());
    }

    /** Nom de la menace (avec « invisible » ou « furtif ») ; null si ce n'en est pas une. */
    private static String threatLabel(Ref<EntityStore> me, Ref<EntityStore> e, PlayerLevelData myData, Store<EntityStore> store) {
        if (e == null || !e.isValid() || e.equals(me) || !alive(e, store)) return null;
        PlayerRef pr = store.getComponent(e, PlayerRef.getComponentType());
        if (pr != null) {
            if (store.getComponent(e, Player.getComponentType()) == null || ally(me, e, myData, store)) return null;
            String name = "<color:#ffb347>" + pr.getUsername() + "</color>";
            InvisibilityManager.InvisType inv = InvisibilityManager.getInvisType(pr.getUuid());
            if (inv == InvisibilityManager.InvisType.TOTAL) return name + " <color:#ff4444>invisible</color>";
            if (inv == InvisibilityManager.InvisType.PARTIAL) return name + " <color:#aa44ff>furtif</color>";
            return name;
        }
        NPCComponent npc = store.getComponent(e, NPCComponent.getComponentType());
        if (npc == null) return null;
        String type = npc.getNPCTypeId();
        if (type == null || type.startsWith("Eldanior_Familier_")
                || com.eldanior.system.skills.runes.spells.RuneSpellRuntime.isSummonRole(type)) return null;
        boolean hostile = GuardType.isOutlaw(npc.getRoleName());
        if (!hostile) {
            WorldSupport ws = WorldSupport.get(e, store);
            hostile = ws != null && ws.getDefaultPlayerAttitude() == Attitude.HOSTILE;
        }
        return hostile ? name(e, npc, store) : null;
    }

    private static boolean alive(Ref<EntityStore> e, Store<EntityStore> store) {
        EntityStatMap map = store.getComponent(e, EntityStatMap.getComponentType());
        EntityStatValue hp = map != null ? map.get(DefaultEntityStatTypes.getHealth()) : null;
        return hp == null || hp.get() > 0;
    }

    /** Allie : meme groupe, meme guilde ou meme famille noble. */
    private static boolean ally(Ref<EntityStore> me, Ref<EntityStore> other, PlayerLevelData myData, Store<EntityStore> store) {
        PlayerRef a = store.getComponent(me, PlayerRef.getComponentType()), b = store.getComponent(other, PlayerRef.getComponentType());
        UUID ua = a != null ? a.getUuid() : null, ub = b != null ? b.getUuid() : null;
        if (ua != null && ub != null) {
            Party pa = PartyManager.getParty(ua);
            if (pa != null && pa == PartyManager.getParty(ub)) return true;
        }
        PlayerLevelData od = store.getComponent(other, EldaniorSystem.get().getPlayerLevelDataType());
        if (od == null) return false;
        return same(myData.getGuildId(), od.getGuildId()) || same(myData.getNobleFamilyId(), od.getNobleFamilyId());
    }

    private static boolean same(String x, String y) { return x != null && !x.isEmpty() && x.equals(y); }

    /** Nom affiche du PNJ (plaque de nom sans mise en forme), sinon son espece. */
    private static String name(Ref<EntityStore> e, NPCComponent npc, Store<EntityStore> store) {
        Nameplate np = store.getComponent(e, Nameplate.getComponentType());
        String n = np != null && np.getText() != null ? np.getText().replaceAll("<[^>]*>", "").trim() : "";
        if (n.isEmpty()) {                                                      // PNJ de poste : nom vide sous la plaque 3D
            String post = com.eldanior.system.guards.GuardManager.postName(e, store);
            if (post != null) n = post;
        }
        if (n.isEmpty()) n = npc.getNPCTypeId().replaceFirst("^(Eldanior|Elda)_", "").replace('_', ' ');
        int cut = n.indexOf('\n');
        if (cut > 0) n = n.substring(0, cut).trim();
        return n.length() > 28 ? n.substring(0, 27) + "…" : n;
    }

    private static String direction(Vector3d to, Vector3d fwd, Vector3d right) {
        Vector3d flat = new Vector3d(to.x, 0, to.z);
        if (flat.lengthSquared() < 1e-4) return "ici";
        flat.normalize();
        double f = flat.dot(fwd), r = flat.dot(right);
        if (Math.abs(f) >= Math.abs(r)) return f >= 0 ? "devant" : "derrière";
        return r >= 0 ? "à droite" : "à gauche";
    }

    private static Vector3d forward(Ref<EntityStore> ref, Store<EntityStore> store) {
        HeadRotation head = store.getComponent(ref, HeadRotation.getComponentType());
        Vector3d d = head != null ? new Vector3d(head.getDirection()) : new Vector3d(0, 0, 1);
        d.y = 0;
        if (d.lengthSquared() < 1e-6) d.set(0, 0, 1);
        return d.normalize();
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() { return Player.getComponentType(); }
}
