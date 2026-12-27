package com.eldanior.system.hud;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.regex.Pattern;

/**
 * Notifications en haut a droite, au-dessus du suivi des quetes (2026-12-06, capture « This land is protected. » de
 * l'utilisateur) : Hud/NotifHud.ui, genere par scripts/system/gen_notif_hud.py. Cadre sombre a liseré, icone de la couleur
 * du style (rouge Danger, ambre Attention, vert Reussite, or Information), titre en blanc, detail dessous dans la couleur du
 * style.
 *
 * Tout ce qui passe par NotificationHelper arrive ici ; seules les notifications des passifs et de l'esquive
 * (PassiveNotifier) restent dans le fil du jeu en bas a droite (NotificationHelper.sendNative).
 *
 * Le message (balises TinyMsg retirees) est coupe en titre + detail a la premiere fin de phrase, « : » ou « — » ; un message
 * court n'a qu'un titre ; un message long sans coupure prend un titre generique (« Attention »...).
 * v2 (2026-12-06, « 2 a 3 selon l'espace, pas une par une ») : hauteurs fixes, cadre complet (titre + detail sur 2 lignes,
 * #NtSlot) ou court (titre seul, #NtMini) ; autant de notifications que la place AVAIL en contient (SLOTS au plus), la plus
 * recente en haut, chacune SHOW_MS ; une nouvelle pousse la plus ancienne s'il n'y a plus de place. Messages en attente
 * quand le HUD est masque (accueil, dialogue PNJ) : gardes PENDING_MAX_MS au plus.
 */
public class NotifHud extends CustomUIHud {

    public static final String KEY = "notif_hud";
    static final int SLOTS = 3;
    /** Hauteurs fixes du document (= gen_notif_hud.py) : place au-dessus des quetes, notification complete / courte, ecart. */
    static final int AVAIL = 236, FULL_H = 72, MINI_H = 40, GAP = 6;
    /** Detail limite a 2 lignes (~44 caracteres par ligne a la taille 14 sur 332 u). */
    static final int BODY_MAX = 86;
    static final long SHOW_MS = 6000, PENDING_MAX_MS = 20000;
    private static final int PENDING_CAP = 8;

    enum Kind {
        INFO("Info", "Information", "#c9d2e2"),
        SUCCESS("Success", "Réussite", "#93dfaa"),
        WARNING("Warning", "Attention", "#f5c46e"),
        DANGER("Danger", "Danger", "#ff8585");

        final String icon, title, bodyColor;
        Kind(String icon, String title, String bodyColor) { this.icon = icon; this.title = title; this.bodyColor = bodyColor; }

        static Kind of(NotificationStyle s) {
            if (s == NotificationStyle.Danger) return DANGER;
            if (s == NotificationStyle.Warning) return WARNING;
            if (s == NotificationStyle.Success) return SUCCESS;
            return INFO;
        }
    }

    record Toast(String title, String body, Kind kind, long at) {}

    private static final Map<UUID, ConcurrentLinkedDeque<Toast>> PENDING = new ConcurrentHashMap<>();

    /** Notifications affichees, la plus recente en tete, avec leur fin. */
    private final List<Toast> shown = new ArrayList<>();
    private final List<Long> until = new ArrayList<>();
    private String state = "";

    public NotifHud(PlayerRef playerRef) {
        super(playerRef, KEY);
    }

    @Override
    protected void build(UICommandBuilder ui) {
        ui.append("Hud/NotifHud.ui");
        state = "";
    }

    // ===================================================================== entree

    /** Met une notification en file pour ce joueur (n'importe quel thread). message : texte a balises TinyMsg. */
    public static void push(PlayerRef pr, String message, NotificationStyle style) {
        if (pr == null || message == null || message.isBlank()) return;
        Kind kind = Kind.of(style);
        String[] tb = split(strip(message), kind);
        ConcurrentLinkedDeque<Toast> q = PENDING.computeIfAbsent(pr.getUuid(), _ -> new ConcurrentLinkedDeque<>());
        q.addLast(new Toast(tb[0], tb[1], kind, System.currentTimeMillis()));
        while (q.size() > PENDING_CAP) q.pollFirst();
    }

    public static void forget(UUID uuid) {
        if (uuid != null) PENDING.remove(uuid);
    }

    private static final Pattern TAGS = Pattern.compile("<(/?)([a-zA-Z0-9_]+)(?::([^>]+))?>");

    static String strip(String s) {
        return TAGS.matcher(s).replaceAll("").replace('\r', ' ').trim();
    }

    /** Titre + detail (detail vide si le message tient en titre). */
    static String[] split(String t, Kind kind) {
        if (t.length() <= 46 && t.indexOf('\n') < 0) return new String[]{t, ""};
        String[] seps = {"\n", ". ", " : ", " — ", " ! ", " - "};
        int at = -1;
        String sep = null;
        for (String s : seps) {
            int i = t.indexOf(s);
            if (i >= 4 && i <= 56 && (at < 0 || i < at)) { at = i; sep = s; }
        }
        if (at < 0) return new String[]{kind.title, clip(t.replace('\n', ' '))};
        boolean keepEnd = ". ".equals(sep) || " ! ".equals(sep);
        String title = (keepEnd ? t.substring(0, at + sep.length() - 1) : t.substring(0, at)).trim();
        String body = t.substring(at + sep.length()).replace('\n', ' ').trim();
        if (!body.isEmpty()) body = Character.toUpperCase(body.charAt(0)) + body.substring(1);
        return new String[]{title, clip(body)};
    }

    /** Detail coupe a BODY_MAX caracteres, sur un mot, avec « … ». */
    static String clip(String body) {
        if (body.length() <= BODY_MAX) return body;
        int cut = body.lastIndexOf(' ', BODY_MAX - 1);
        return body.substring(0, cut > BODY_MAX / 2 ? cut : BODY_MAX - 1).trim() + "…";
    }

    private static int height(Toast t) {
        return (t.body().isEmpty() ? MINI_H : FULL_H) + GAP;
    }

    // ===================================================================== rendu

    UICommandBuilder render(UUID uuid) {
        long now = System.currentTimeMillis();
        ConcurrentLinkedDeque<Toast> q = PENDING.get(uuid);
        if (q != null) {
            Toast t;
            while ((t = q.pollFirst()) != null) {
                if (now - t.at() > PENDING_MAX_MS) continue;
                int same = -1;                                                          // meme message encore affiche : prolonge
                for (int i = 0; i < shown.size(); i++)
                    if (shown.get(i).title().equals(t.title()) && shown.get(i).body().equals(t.body())) { same = i; break; }
                if (same >= 0) { shown.remove(same); until.remove(same); }
                shown.add(0, t);
                until.add(0, now + SHOW_MS);
            }
        }
        Iterator<Long> it = until.iterator();
        Iterator<Toast> is = shown.iterator();
        while (it.hasNext()) {
            long u = it.next();
            is.next();
            if (u <= now) { it.remove(); is.remove(); }
        }
        int used = 0;
        for (Toast t : shown) used += height(t);
        while (shown.size() > 1 && (shown.size() > SLOTS || used > AVAIL)) {   // plus de place : la plus ancienne part
            used -= height(shown.remove(shown.size() - 1));
            until.remove(until.size() - 1);
        }

        String key = shown.toString();
        if (key.equals(state)) return null;
        state = key;
        UICommandBuilder ui = new UICommandBuilder();
        for (int i = 0; i < SLOTS; i++) {
            Toast t = i < shown.size() ? shown.get(i) : null;
            boolean full = t != null && !t.body().isEmpty();
            ui.set("#NtSlot" + i + ".Visible", full);
            ui.set("#NtMini" + i + ".Visible", t != null && !full);
            if (t == null) continue;
            String box = full ? "#NtIcon" : "#NtMiniIcon";
            for (Kind k : Kind.values()) ui.set(box + i + k.icon + ".Visible", k == t.kind());
            if (!full) { ui.set("#NtMiniTitle" + i + ".Text", t.title()); continue; }
            ui.set("#NtTitle" + i + ".Text", t.title());
            ui.set("#NtBody" + i + ".Text", t.body());
            ui.set("#NtBody" + i + ".Style.TextColor", t.kind().bodyColor);
        }
        return ui;
    }

    /** Pose le HUD des notifications sur chaque joueur et le tient a jour (~0,2 s). */
    public static class UpdateSystem extends EntityTickingSystem<EntityStore> {
        private final com.eldanior.system.util.TickGate gate = new com.eldanior.system.util.TickGate(6);   // par joueur (2026-12-15)

        @Override
        public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                         @Nonnull CommandBuffer<EntityStore> cb) {
            if (!gate.due(chunk.getReferenceTo(index))) return;
            try {
                Ref<EntityStore> ref = chunk.getReferenceTo(index);
                if (!ref.isValid()) return;
                Player player = store.getComponent(ref, Player.getComponentType());
                PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
                if (player == null || pr == null) return;
                if (com.eldanior.system.accueil.Intro.suppressHud(player, pr, KEY)) return;   // accueil, dialogue PNJ : en attente
                var huds = player.getHudManager();
                NotifHud hud;
                if (huds.getCustomHud(KEY) instanceof NotifHud h) hud = h;
                else {
                    ConcurrentLinkedDeque<Toast> q = PENDING.get(pr.getUuid());
                    if (q == null || q.isEmpty()) return;                              // rien a montrer : pas de HUD
                    hud = new NotifHud(pr);
                    huds.addCustomHud(pr, hud);
                }
                UICommandBuilder ui = hud.render(pr.getUuid());
                if (ui != null) hud.update(false, ui);
            } catch (Exception e) {
                EldaniorLogger.error("[NotifHud]", e);
            }
        }

        @Nonnull
        @Override
        public Query<EntityStore> getQuery() {
            return Player.getComponentType();
        }
    }
}
