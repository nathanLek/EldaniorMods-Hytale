package com.eldanior.system.Leveling.utils;

import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.util.EventTitleUtil;
import com.hypixel.hytale.server.core.util.NotificationUtil;


import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Notifications du mod. Depuis le 2026-12-06 (demande de l'utilisateur) : en haut a droite, au-dessus des quetes
 * (hud/NotifHud) ; seuls les passifs et l'esquive (PassiveNotifier) restent dans le fil du jeu en bas a droite (sendNative).
 */
public class NotificationHelper {

    public static void sendNotification(@Nonnull PlayerRef playerRef, @Nonnull String message, @Nonnull NotificationStyle style) {
        com.eldanior.system.hud.NotifHud.push(playerRef, message, style);
    }

    /** Fil de notifications du jeu (bas a droite) : reserve aux passifs et a l'esquive. */
    public static void sendNative(@Nonnull PlayerRef playerRef, @Nonnull String message, @Nonnull NotificationStyle style) {
        NotificationUtil.sendNotification(playerRef.getPacketHandler(), TinyMsg.parse(message), style);
    }

    public static void sendNotification(@Nonnull PlayerRef playerRef, @Nonnull String message) {
        sendNotification(playerRef, message, NotificationStyle.Default);
    }

    public static void sendSuccess(@Nonnull PlayerRef playerRef, @Nonnull String message) {
        sendNotification(playerRef, message, NotificationStyle.Success);
    }

    public static void sendWarning(@Nonnull PlayerRef playerRef, @Nonnull String message) {
        sendNotification(playerRef, message, NotificationStyle.Warning);
    }

    public static void sendDanger(@Nonnull PlayerRef playerRef, @Nonnull String message) {
        sendNotification(playerRef, message, NotificationStyle.Danger);
    }

    public static void showEventTitle(@Nonnull PlayerRef playerRef, @Nonnull String primaryTitle, @Nonnull String secondaryTitle, boolean isMajor) {
        UUID worldUuid = playerRef.getWorldUuid();
        if (worldUuid != null) {
            World world = Universe.get().getWorld(worldUuid);
            if (world != null && world.isAlive()) {
                world.execute(() -> safeShowTitle(playerRef, primaryTitle, secondaryTitle, isMajor));
                return;
            }
        }
        safeShowTitle(playerRef, primaryTitle, secondaryTitle, isMajor);
    }

    private static void safeShowTitle(PlayerRef playerRef, String primary, String secondary, boolean isMajor) {
        try {
            EventTitleUtil.showEventTitleToPlayer(playerRef, TinyMsg.parse(primary), TinyMsg.parse(secondary),
                    isMajor ? com.hypixel.hytale.protocol.packets.interface_.EventTitleStyle.Major : com.hypixel.hytale.protocol.packets.interface_.EventTitleStyle.Default);
        } catch (Exception e) {
            sendNotification(playerRef, primary + " - " + secondary, NotificationStyle.Success);
        }
    }

    public static void showLevelUpTitle(@Nonnull PlayerRef playerRef, int newLevel) {
        showEventTitle(playerRef, "LEVEL UP!", "Niveau" + newLevel, true);
    }

}
