package com.eldanior.system.territory.hub;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.territory.ParcelData;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.DelayedEntitySystem;
import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hub (2026-12-08), 4 fois par seconde et par joueur :
 *  - traversee du portail (bloc Hub.PORTAL et le grand portail au-dessus, dans le Hub, hors mode Creatif pour que l'admin puisse batir) :
 *    teleportation au point d'apparition du monde et HubDone = true ;
 *  - portail ferme tant que le tutoriel du Guide n'est pas fini (TutorielHub.portalOpen, 2026-12-09) : renvoi au spawn ;
 *  - tutoriel : lieux du Hub visites et objets en poche (TutorielHub.onHubTick) ;
 *  - enfermement : un joueur encore lie au Hub (Hub.confines), accueil termine (avant, l'intro le place elle-meme), qui se trouve
 *    hors du Hub est ramene a son spawn.
 * Une teleportation par joueur toutes les COOLDOWN_MS au plus : celle d'un monde a l'autre met un moment a s'appliquer.
 */
public class HubSystem extends DelayedEntitySystem<EntityStore> {

    private static final long COOLDOWN_MS = 3_000;
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

    public HubSystem() { super(0.25f); }

    public static void forget(UUID uuid) { LAST.remove(uuid); com.eldanior.system.quest.chapitres.TutorielHub.forget(uuid); }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> cb) {
        try {
            ParcelData hub = Hub.zone();
            if (hub == null) return;
            Ref<EntityStore> ref = chunk.getReferenceTo(index);
            if (!ref.isValid()) return;
            Player player = store.getComponent(ref, Player.getComponentType());
            PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
            TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
            World world = store.getExternalData().getWorld();
            if (player == null || pr == null || t == null || world == null) return;
            var type = EldaniorSystem.get().getPlayerLevelDataType();
            PlayerLevelData d = store.getComponent(ref, type);
            if (d == null) return;

            Vector3d pos = t.getPosition();
            boolean inside = Hub.inside(hub, world.getName(), pos);
            if (inside) HubWard.request(world);                                      // marqueur anti-apparitions (2026-12-09)
            long now = System.currentTimeMillis();
            Long last = LAST.get(pr.getUuid());
            if (last != null && now - last < COOLDOWN_MS) return;

            // ---- Portail ----
            if (inside && player.getGameMode() == GameMode.Creative && Hub.inPortal(world, pos)) {   // admin qui bâtit (2026-12-09)
                LAST.put(pr.getUuid(), now + 7_000);                                     // rappel toutes les 10 s au plus
                pr.sendMessage(Message.raw("Portail du Hub : il ne téléporte pas en mode Créatif (pour bâtir autour). "
                        + "Passez en mode Aventure pour l'essayer : /gamemode adventure").color("#f2c45e"));
                return;
            }
            if (inside && player.getGameMode() != GameMode.Creative && Hub.inPortal(world, pos)) {
                if (!com.eldanior.system.quest.chapitres.TutorielHub.portalOpen(pr.getUuid(), d, pr)) {   // tutoriel (2026-12-09)
                    Teleport back = Hub.spawnTeleport(world);
                    LAST.put(pr.getUuid(), now);
                    if (back != null) cb.putComponent(ref, Teleport.getComponentType(), back);
                    pr.sendMessage(Message.raw("Le portail est encore fermé : terminez le tutoriel du Guide, puis parlez au Gardien "
                            + "du portail pour qu'il l'ouvre.").color("#f2c45e"));
                    return;
                }
                Teleport tp = Hub.exitTeleport(world);
                LAST.put(pr.getUuid(), now);
                if (tp == null) {
                    pr.sendMessage(Message.raw("Le portail n'a pas de destination : prévenez un administrateur.").color("#ff8080"));
                    return;
                }
                boolean first = !d.isHubDone();
                if (first) {
                    d.setHubDone(true);
                    cb.putComponent(ref, type, d);
                }
                cb.putComponent(ref, Teleport.getComponentType(), tp);
                if (first) NotificationHelper.showEventTitle(pr, "LE ROYAUME D'ELDANIOR", "Votre aventure commence", true);
                pr.sendMessage(Message.raw("Vous traversez le portail du Hub.").color("#7fd4ff"));
                EldaniorLogger.info("[Hub] " + pr.getUsername() + " prend le portail" + (first ? " (sortie du Hub)" : ""));
                return;
            }

            // ---- Tutoriel : lieux visites, objets en poche (2026-12-09) ----
            if (inside && !d.isHubDone()) com.eldanior.system.quest.chapitres.TutorielHub.onHubTick(ref, store, pr, world, new Vector3d(pos));

            // ---- Enfermement ----
            if (inside || !d.isOnboardingDone() || !Hub.confines(d)) return;
            Teleport tp = Hub.spawnTeleport(world);
            if (tp == null) return;
            LAST.put(pr.getUuid(), now);
            cb.putComponent(ref, Teleport.getComponentType(), tp);
            pr.sendMessage(Message.raw("Vous ne pouvez pas encore quitter le Hub : traversez son portail pour rejoindre le royaume.").color("#f2c45e"));
        } catch (Exception e) {
            EldaniorLogger.error("[Hub] tick", e);
        }
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() { return Player.getComponentType(); }
}
