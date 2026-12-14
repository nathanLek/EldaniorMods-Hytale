package com.eldanior.system.social;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.guards.FakePlayers;
import com.eldanior.system.titles.nobility.NobilityRank;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAttachment;
import com.hypixel.hytale.server.core.entity.InteractionChain;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.Interactable;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.interaction.InteractionModule;
import com.hypixel.hytale.server.core.modules.interaction.Interactions;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;
import org.joml.Vector3d;
import org.joml.Vector3i;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Touche F sur un joueur (ou un joueur fictif) : menu d'interaction (PlayerMenuPage), 2026-12-01, v2.
 *
 * v1 posait Interactable + Interactions(Use -> notre interaction) sur les joueurs, comme le moteur le fait pour un PNJ. Vu en
 * jeu : sur un JOUEUR, le composant Interactions remplace aussi SA PROPRE touche F (plus de portes, coffres ni PNJ). Plus rien
 * n'est pose sur les joueurs. La touche F du joueur (chaine « Use », qui garde son effet normal) est reperee de deux facons,
 * dedoublonnees par numero de chaine : le paquet SyncInteractionChains recu du client (PacketAdapters, initial + Use + entite
 * visee) et, a chaque tick, les chaines Use en cours (une chaine tres courte peut finir avant le tick). La cible est l'entite
 * visee par le client ou, a defaut, le joueur que croise le regard a moins de REACH blocs sans bloc devant. Si c'est un autre
 * joueur ou un joueur fictif, le menu s'ouvre.
 *
 * Nettoyage de la v1 (une fois par joueur et par session) : Interactions(Use) et Interactable retires du joueur, curseur retire
 * de son modele. Aussi : presence et pseudo pour la liste d'amis (Amis.touch, chaque seconde).
 */
public class InteractionJoueurSystem extends EntityTickingSystem<EntityStore> {

    static final double REACH = 4.5;
    /** Racine posee par la v1 sur les joueurs (a retirer). */
    private static final String OLD_ROOT = "Root_Eldanior_UtiliserJoueur";
    private static final String OLD_CURSOR = "NPC/Eldanior/Curseurs/Curseur.blockymodel";

    private static final Map<UUID, Set<Integer>> SEEN = new ConcurrentHashMap<>();
    /** Chaines deja traitees par joueur (les deux voies voient la meme pression). */
    private static final Map<UUID, java.util.Deque<Integer>> HANDLED = new ConcurrentHashMap<>();
    private static final Set<UUID> CLEANED = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> TOUCHED = new ConcurrentHashMap<>();

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        if (ref == null || !ref.isValid()) return;
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr == null) return;
        UUID me = pr.getUuid();
        long now = System.currentTimeMillis();
        if (now - TOUCHED.getOrDefault(me, 0L) > 1000) {
            TOUCHED.put(me, now);
            Amis.touch(me, pr.getUsername());
            var gd = store.getComponent(ref, com.eldanior.system.EldaniorSystem.get().getPlayerLevelDataType());
            com.eldanior.system.guild.GuildManager.touch(me, pr.getUsername(), gd);   // liste des membres de guilde (2026-12-03)
        }
        if (CLEANED.add(me)) cleanV1(ref, store, cb);
        try {
            watchUse(ref, store, cb, me);
        } catch (Exception e) {
            EldaniorLogger.error("[Social] lecture de la touche F", e);
        }
    }

    private static void watchUse(Ref<EntityStore> ref, Store<EntityStore> store, CommandBuffer<EntityStore> cb, UUID me) {
        var manager = store.getComponent(ref, InteractionModule.get().getInteractionManagerComponent());
        if (manager == null) return;
        Set<Integer> before = SEEN.getOrDefault(me, Set.of());
        Set<Integer> now = new HashSet<>();
        InteractionChain fresh = null;
        for (InteractionChain c : manager.getChains().values()) {
            if (c == null || c.getType() != InteractionType.Use) continue;
            now.add(c.getChainId());
            if (!before.contains(c.getChainId())) fresh = c;
        }
        SEEN.put(me, now);
        if (fresh == null) return;
        Ref<EntityStore> target = null;
        try { target = fresh.getContext().getTargetEntity(); } catch (Exception ignored) { }
        final Ref<EntityStore> aimed = target;
        final int chainId = fresh.getChainId();
        cb.run(s -> onUse(ref, s, me, chainId, aimed));
    }

    /** Observateur des paquets du client : debut d'une chaine Use (touche F), avec l'entite visee. A enregistrer au demarrage. */
    public static void register() {
        com.hypixel.hytale.server.core.io.adapter.PacketAdapters.registerInbound(
                (com.hypixel.hytale.server.core.io.adapter.PlayerPacketWatcher) (pr, packet) -> {
            try {
                if (!(packet instanceof com.hypixel.hytale.protocol.packets.interaction.SyncInteractionChains sync) || sync.updates == null) return;
                for (var u : sync.updates) {
                    if (u == null || !u.initial || u.interactionType != InteractionType.Use) continue;
                    Ref<EntityStore> ref = pr != null ? pr.getReference() : null;
                    if (ref == null || !ref.isValid()) return;
                    var world = ref.getStore().getExternalData().getWorld();
                    if (world == null) return;
                    final int chainId = u.chainId, entity = u.data != null ? u.data.entityId : -1;
                    final UUID me = pr.getUuid();
                    world.execute(() -> {
                        try {
                            if (!ref.isValid()) return;
                            Ref<EntityStore> aimed = entity >= 0 ? world.getEntityStore().getRefFromNetworkId(entity) : null;
                            onUse(ref, ref.getStore(), me, chainId, aimed);
                        } catch (Exception e) {
                            EldaniorLogger.error("[Social] touche F (paquet)", e);
                        }
                    });
                }
            } catch (Exception e) {
                EldaniorLogger.error("[Social] lecture d'un paquet d'interaction", e);
            }
        });
    }

    /** Une pression de F (chaine chainId) : menu si la cible est un autre joueur ou un joueur fictif. Thread du monde. */
    private static void onUse(Ref<EntityStore> ref, Store<EntityStore> store, UUID me, int chainId, Ref<EntityStore> aimed) {
        if (!ref.isValid()) return;
        java.util.Deque<Integer> done = HANDLED.computeIfAbsent(me, k -> new java.util.concurrent.ConcurrentLinkedDeque<>());
        if (done.contains(chainId)) return;
        done.addLast(chainId);
        while (done.size() > 16) done.pollFirst();
        UUID other = aimed != null && aimed.isValid() && !aimed.equals(ref) ? socialUuid(aimed, store) : null;
        if (other == null) other = lookedAt(ref, store);
        if (other == null || other.equals(me)) return;
        open(ref, store, other);
    }

    private static void open(Ref<EntityStore> ref, Store<EntityStore> store, UUID other) {
        if (!ref.isValid()) return;
        Player player = store.getComponent(ref, Player.getComponentType());
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (player == null || pr == null || SocialActions.target(other) == null) return;
        if (player.getPageManager().getCustomPage() != null) return;              // une autre fenetre est deja ouverte
        player.getPageManager().openCustomPage(ref, store, new PlayerMenuPage(pr, other));
    }

    /** UUID d'un joueur ou d'un joueur fictif, null pour toute autre entite. */
    private static UUID socialUuid(Ref<EntityStore> e, ComponentAccessor<EntityStore> store) {
        UUIDComponent u = store.getComponent(e, UUIDComponent.getComponentType());
        if (u == null) return null;
        if (store.getComponent(e, Player.getComponentType()) != null) return u.getUuid();
        return FakePlayers.isFake(u.getUuid()) ? u.getUuid() : null;
    }

    /** Joueur (ou fictif) que croise le regard, a moins de REACH blocs, sans bloc plus pres. */
    private static UUID lookedAt(Ref<EntityStore> ref, Store<EntityStore> store) {
        TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
        HeadRotation head = store.getComponent(ref, HeadRotation.getComponentType());
        if (t == null || head == null) return null;
        ModelComponent mc = store.getComponent(ref, ModelComponent.getComponentType());
        float eyeH = mc != null && mc.getModel() != null ? mc.getModel().getEyeHeight() : 1.6f;
        Vector3d eye = new Vector3d(t.getPosition()).add(0, eyeH > 0 ? eyeH : 1.6, 0);
        Vector3d dir = new Vector3d(head.getDirection()).normalize();
        UUID best = null;
        double bestT = Double.MAX_VALUE;
        for (Ref<EntityStore> e : new ArrayList<>(TargetUtil.getAllEntitiesInSphere(eye, REACH + 1, store))) {
            if (e == null || !e.isValid() || e.equals(ref)) continue;
            UUID u = socialUuid(e, store);
            TransformComponent et = u != null ? store.getComponent(e, TransformComponent.getComponentType()) : null;
            if (et == null) continue;
            Vector3d feet = et.getPosition();
            Vector3d center = new Vector3d(feet).add(0, 0.95, 0);
            double along = new Vector3d(center).sub(eye).dot(dir);
            if (along <= 0 || along > REACH) continue;
            Vector3d p = new Vector3d(dir).mul(along).add(eye);
            if (Math.hypot(p.x - feet.x, p.z - feet.z) > 0.6 || p.y < feet.y - 0.1 || p.y > feet.y + 2.0) continue;
            if (along < bestT) { bestT = along; best = u; }
        }
        if (best == null) return null;
        Vector3i block = TargetUtil.getTargetBlock(ref, bestT, store);                 // un bloc devant : c'est le bloc qu'on vise
        return block == null ? best : null;
    }

    /** Retire ce que la v1 posait sur le joueur (sauvegarde comprise). */
    private static void cleanV1(Ref<EntityStore> ref, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Interactions cur = store.getComponent(ref, Interactions.getComponentType());
        if (cur != null && OLD_ROOT.equals(cur.getInteractionId(InteractionType.Use))) {
            Map<InteractionType, String> m = new EnumMap<>(InteractionType.class);
            if (cur.getInteractions() != null) m.putAll(cur.getInteractions());
            m.remove(InteractionType.Use);
            if (m.isEmpty()) cb.tryRemoveComponent(ref, Interactions.getComponentType());
            else cb.putComponent(ref, Interactions.getComponentType(), new Interactions(m));
            if (store.getComponent(ref, Interactable.getComponentType()) != null) cb.tryRemoveComponent(ref, Interactable.getComponentType());
            EldaniorLogger.info("[Social] touche F du joueur retablie (composants de la v1 retires)");
        }
        ModelComponent mc = store.getComponent(ref, ModelComponent.getComponentType());
        Model m = mc != null ? mc.getModel() : null;
        if (m == null || m.getAttachments() == null) return;
        List<ModelAttachment> keep = new ArrayList<>();
        boolean had = false;
        for (ModelAttachment a : m.getAttachments()) {
            if (a != null && OLD_CURSOR.equals(a.getModel())) had = true;
            else if (a != null) keep.add(a);
        }
        if (!had) return;
        cb.putComponent(ref, ModelComponent.getComponentType(), new ModelComponent(new Model(m.getModelAssetId(), m.getScale(),
                m.getRandomAttachmentIds(), keep.toArray(new ModelAttachment[0]), m.getBoundingBox(), m.getModel(), m.getTexture(),
                m.getGradientSet(), m.getGradientId(), m.getEyeHeight(), m.getCrouchOffset(), m.getSittingOffset(), m.getSleepingOffset(),
                m.getAnimationSetMap(), m.getCamera(), m.getLight(), m.getParticles(), m.getTrails(), m.getBlockCollisionEffects(), m.getPhysicsValues(),
                m.getDetailBoxes(), m.getPhobia(), m.getPhobiaModelAssetId())));
        var skin = store.getComponent(ref, com.hypixel.hytale.server.core.modules.entity.player.PlayerSkinComponent.getComponentType());
        if (skin != null) skin.setNetworkOutdated();
    }

    /** Couleur du nom dans le menu et l'onglet Amis : rouge PK, or noble, vert sinon (l'Observateur sous un nom d'emprunt : vert). */
    public static String color(UUID uuid, PlayerLevelData d) {
        if (d == null || com.eldanior.system.classes.observateur.ObservateurManager.alias(uuid, d) != null) return "#6fe08a";
        if (d.isPK()) return "#ff6b5e";
        NobilityRank r = NobilityRank.fromString(d.getNobilityRank());
        return r != null && r.isNoble() ? "#f2c45e" : "#6fe08a";
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() { return Player.getComponentType(); }
}
