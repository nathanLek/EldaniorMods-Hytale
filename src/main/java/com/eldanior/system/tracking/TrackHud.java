package com.eldanior.system.tracking;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fleche de suivi sous la boussole (2026-12-02, d'apres la capture de reference) : Hud/TrackArrow.ui, genere par
 * scripts/system/gen_hud_ui.py, images scripts/system/gen_suivi.py.
 *
 * Une interface de mod ne tourne pas une image : 24 fleches deja tournees (#TrkDir0..23, crans de 15 degres dans le sens
 * des aiguilles d'une montre, 0 = droit devant), une seule visible. Direction = cap vers la cible moins le regard
 * (HeadRotation), calculee ici : la fleche suit le ping (~0,1-0,2 s de retard en tournant vite) ; l'icone de la cible dans la
 * boussole du jeu (TrackMarkers) est geree par le client et reste fluide.
 *
 * Dessous : distance a plat (« 40 m · 3 m plus bas ») et nom de la cible. Arrivee (rayon de la cible) : losange
 * « Vous y êtes ». Autre monde : pas de fleche. Cibles : {@link TrackResolver}, relues toutes les ~1 s ; la fleche toutes
 * les 3 ticks, seulement ce qui a change.
 */
public class TrackHud extends CustomUIHud {

    public static final String KEY = "track_hud";
    static final int DIRS = 24;
    /** Ticks entre deux fleches, entre deux resolutions des cibles. */
    static final int ARROW_TICKS = 3, RESOLVE_TICKS = 30;

    /** Cibles de chaque joueur (la premiere porte la fleche) : lues par TrackMarkers pour la carte et la boussole. */
    static final Map<UUID, List<TrackTarget>> TARGETS = new ConcurrentHashMap<>();

    /** Cibles actuelles d'un joueur (vide : rien a suivre). */
    public static List<TrackTarget> targetsOf(UUID player) { return player == null ? List.of() : TARGETS.getOrDefault(player, List.of()); }

    // ce qui est affiche (pour n'envoyer que les changements)
    private boolean shown;
    /** 0..23 : fleche ; HERE : arrive ; NONE : pas de fleche (autre monde). */
    private int dir = Integer.MIN_VALUE;
    private String dist, name;
    private static final int HERE = -1, NONE = -2;

    public TrackHud(PlayerRef playerRef) {
        super(playerRef, KEY);
    }

    @Override
    protected void build(UICommandBuilder ui) {
        ui.append("Hud/TrackArrow.ui");
        shown = false;
        dir = Integer.MIN_VALUE;
        dist = name = null;
    }

    /** Commandes a envoyer (null : rien n'a change). */
    UICommandBuilder render(TrackTarget t, String world, Vector3d feet, Vector3d look) {
        UICommandBuilder ui = new UICommandBuilder();
        boolean changed = false;
        boolean show = t != null;
        if (show != shown) { ui.set("#Trk.Visible", show); shown = show; changed = true; }
        if (!show) return changed ? ui : null;

        int d;
        String text;
        if (!world.equals(t.world())) {
            d = NONE;
            text = "Dans un autre monde";
        } else {
            double dx = t.pos().x - feet.x, dz = t.pos().z - feet.z, dy = t.pos().y - feet.y;
            double flat = Math.hypot(dx, dz);
            if (flat <= t.radius() && Math.abs(dy) < Math.max(4, t.radius())) {
                d = HERE;
                text = "Vous y êtes";
            } else {
                d = direction(dx, dz, look);
                if (d == Integer.MIN_VALUE) d = dir >= 0 ? dir : 0;                                // regard vertical : on garde
                text = distance(flat) + (Math.abs(dy) >= 3 ? "  ·  " + Math.round(Math.abs(dy)) + " m plus " + (dy > 0 ? "haut" : "bas") : "");
            }
        }
        if (d != dir) {
            for (int i = 0; i < DIRS; i++) if (i == d || i == dir) ui.set("#TrkDir" + i + ".Visible", i == d);
            if (d == HERE || dir == HERE || dir == Integer.MIN_VALUE) ui.set("#TrkHere.Visible", d == HERE);
            dir = d;
            changed = true;
        }
        if (!text.equals(dist)) { ui.set("#TrkDist.Text", text); dist = text; changed = true; }
        String n = t.label() != null ? t.label() : "";
        if (!n.equals(name)) { ui.set("#TrkName.Text", n); name = n; changed = true; }
        return changed ? ui : null;
    }

    /**
     * Cran de la fleche (0..23, sens horaire, 0 = devant) pour une cible en (dx, dz) et un regard look ; MIN_VALUE si le regard
     * est vertical. Le nord est -Z, l'est +X : regard vers le nord, cible a l'est -> produit vectoriel positif -> a droite.
     */
    static int direction(double dx, double dz, Vector3d look) {
        double lx = look.x, lz = look.z;
        if (Math.hypot(lx, lz) < 1e-3 || Math.hypot(dx, dz) < 1e-6) return Integer.MIN_VALUE;
        double angle = Math.toDegrees(Math.atan2(lx * dz - lz * dx, lx * dx + lz * dz));
        return Math.floorMod((int) Math.round(angle / (360.0 / DIRS)), DIRS);
    }

    /** « 40 m », « 1,2 km ». */
    static String distance(double m) {
        if (m < 1000) return Math.round(m) + " m";
        return String.format(java.util.Locale.FRANCE, "%.1f km", m / 1000.0);
    }

    /** Pose le HUD sur chaque joueur et le tient a jour. */
    public static class UpdateSystem extends EntityTickingSystem<EntityStore> {
        private final com.eldanior.system.util.TickGate gate = new com.eldanior.system.util.TickGate(ARROW_TICKS);   // par joueur (2026-12-15)
        private final com.eldanior.system.util.TickGate resolveGate = new com.eldanior.system.util.TickGate(RESOLVE_TICKS);

        @Override
        public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                         @Nonnull CommandBuffer<EntityStore> cb) {
            if (!gate.due(chunk.getReferenceTo(index))) return;
            try {
                Ref<EntityStore> ref = chunk.getReferenceTo(index);
                if (!ref.isValid()) return;
                Player player = store.getComponent(ref, Player.getComponentType());
                PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
                TransformComponent tr = store.getComponent(ref, TransformComponent.getComponentType());
                HeadRotation head = store.getComponent(ref, HeadRotation.getComponentType());
                if (player == null || pr == null || tr == null || head == null) return;
                UUID me = pr.getUuid();
                Vector3d feet = new Vector3d(tr.getPosition());

                if (resolveGate.due(ref) || !TARGETS.containsKey(me)) {
                    PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
                    List<TrackTarget> found = TrackResolver.resolve(me, store, player, data, feet);
                    TARGETS.put(me, found);
                }
                List<TrackTarget> targets = TARGETS.get(me);
                TrackTarget main = targets != null && !targets.isEmpty() ? targets.get(0) : null;

                if (com.eldanior.system.accueil.Intro.suppressHud(player, pr, KEY)) return;                   // accueil : HUD vide (2026-12-03)
                var huds = player.getHudManager();
                TrackHud hud;
                if (huds.getCustomHud(KEY) instanceof TrackHud h) hud = h;
                else {
                    if (main == null) return;                                                     // rien a suivre : pas de HUD
                    hud = new TrackHud(pr);
                    huds.addCustomHud(pr, hud);
                }
                UICommandBuilder ui = hud.render(main, store.getExternalData().getWorld().getName(), feet,
                        new Vector3d(head.getDirection()));
                if (ui != null) hud.update(false, ui);
            } catch (Exception e) {
                EldaniorLogger.error("[Suivi]", e);
            }
        }

        @Nonnull
        @Override
        public Query<EntityStore> getQuery() {
            return Player.getComponentType();
        }
    }

    /** Deconnexion : plus de cibles en memoire. */
    public static void forget(UUID player) { if (player != null) TARGETS.remove(player); }
}
