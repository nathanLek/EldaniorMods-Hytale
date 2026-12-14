package com.eldanior.system.skills.skillsInteraction;

import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Notifications en bas a droite (fil de notifications du jeu) quand une esquive reussit ou qu'un passif se declenche
 * (demande de l'utilisateur du 2026-11-29). Toujours aucune particule (passifs sans visuel).
 *
 * Un meme passif n'est annonce qu'une fois toutes les 5 s ; les passifs permanents (degats fixes, reduction, stats,
 * maitrise d'arme...) ne sont jamais annonces (IPassiveCombatSkill.notifies). Plusieurs passifs d'un meme coup : une seule
 * notification.
 */
public final class PassiveNotifier {

    private PassiveNotifier() {}

    private static final long SAME_PASSIVE_MS = 5000;
    private static final Map<String, Long> LAST = new ConcurrentHashMap<>();   // uuid|passif -> derniere annonce

    /** Esquive automatique reussie. */
    public static void dodge(Ref<EntityStore> player, ComponentAccessor<EntityStore> store) {
        PlayerRef pr = playerRef(player, store);
        if (pr == null) return;
        send(pr, "<color:#7fd4ff><b>Esquive !</b></color>", NotificationStyle.Success);
    }

    /** Passifs declenches sur un meme coup (ou evenement) : une notification, sans repeter un passif annonce il y a moins de 5 s. */
    public static void passives(Ref<EntityStore> player, ComponentAccessor<EntityStore> store, List<PassiveSkill> skills) {
        if (skills == null || skills.isEmpty()) return;
        PlayerRef pr = playerRef(player, store);
        if (pr == null) return;
        UUID id = pr.getUuid();
        long now = System.currentTimeMillis();
        if (LAST.size() > 2048) LAST.values().removeIf(t -> now - t > SAME_PASSIVE_MS);
        List<String> names = new ArrayList<>();
        for (PassiveSkill s : skills) {
            if (s == null || names.contains(s.getDisplayName())) continue;
            String key = id + "|" + s.name();
            Long last = LAST.get(key);
            if (last != null && now - last < SAME_PASSIVE_MS) continue;
            LAST.put(key, now);
            names.add(s.isDivine() ? "<color:#ffd86b>" + s.getDisplayName() + "</color>" : "<color:#e8c060>" + s.getDisplayName() + "</color>");
        }
        if (names.isEmpty()) return;
        send(pr, "<color:#9aa4b0>Passif :</color> " + String.join("<color:#9aa4b0> · </color>", names), NotificationStyle.Default);
    }

    /** Un seul passif. */
    public static void passive(Ref<EntityStore> player, ComponentAccessor<EntityStore> store, PassiveSkill skill) {
        passives(player, store, List.of(skill));
    }

    private static PlayerRef playerRef(Ref<EntityStore> ref, ComponentAccessor<EntityStore> store) {
        if (ref == null || !ref.isValid() || store == null) return null;
        try { return store.getComponent(ref, PlayerRef.getComponentType()); } catch (Exception e) { return null; }
    }

    private static void send(PlayerRef pr, String text, NotificationStyle style) {
        try { NotificationHelper.sendNative(pr, text, style); }              // bas a droite ; les autres : haut a droite (NotifHud)
        catch (Exception e) { EldaniorLogger.error("PassiveNotifier", e); }
    }

    /** Deconnexion : oublie les annonces du joueur. */
    public static void forget(UUID uuid) {
        if (uuid == null) return;
        String prefix = uuid + "|";
        LAST.keySet().removeIf(k -> k.startsWith(prefix));
    }
}
