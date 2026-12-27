package com.eldanior.system.trade;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import com.eldanior.system.util.Players;

public final class TradeCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> actionArg;

    public TradeCommand() {
        super("trade", "Echange (accept/decline/cancel)");
        // 2026-12-03 : reservee aux admins (permission generee). Les joueurs passent par la touche F sur un joueur, le menu
        // (touche d'inventaire) et sa cloche (NotificationsTab, qui appelle les methodes statiques de cette commande).
        this.actionArg = this.withRequiredArg("action", "accept|decline|cancel", ArgTypes.STRING);
    }

    @Nonnull
    @Override
    public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
        Ref<EntityStore> ref = ctx.senderAsPlayerRef();
        if (ref == null || !ref.isValid()) return CompletableFuture.completedFuture(null);

        Store<EntityStore> store = ref.getStore();
        World world = store.getExternalData().getWorld();
        if (world == null) return CompletableFuture.completedFuture(null);

        String action = this.actionArg.get(ctx);

        return CompletableFuture.runAsync(() -> {
            try {
                PlayerRef senderRef = store.getComponent(ref, PlayerRef.getComponentType());
                Player sender = store.getComponent(ref, Player.getComponentType());
                if (senderRef == null || sender == null) return;

                UUID senderUUID = senderRef.getUuid();
                if (senderUUID == null) return;

                switch (action.toLowerCase()) {
                    case "accept" -> handleAccept(sender, senderUUID);
                    case "decline" -> handleDecline(sender, senderUUID);
                    case "cancel" -> handleCancel(sender, senderUUID);
                    default -> senderRef.sendMessage(Message.raw("Usage : /es trade <accept|decline|cancel>"));
                }
            } catch (Exception e) {
                EldaniorLogger.error("TradeCommand", e);
            }
        }, world);
    }

    /** Aussi appele par les notifications du menu systeme (gui/tabs/NotificationsTab, 2026-11-30). */
    public static void handleAccept(Player sender, UUID senderUUID) {
        if (!TradeManager.hasPendingInvite(senderUUID)) {
            Players.send(sender, Message.raw("Aucune demande d'echange en attente."));
            return;
        }

        if (TradeManager.isInTrade(senderUUID)) {
            Players.send(sender, Message.raw("Vous etes deja en echange."));
            TradeManager.clearInvite(senderUUID);
            return;
        }

        UUID inviterUUID = TradeManager.getPendingInviter(senderUUID);
        if (inviterUUID == null) return;

        PlayerRef inviterRef = Universe.get().getPlayer(inviterUUID);
        if (inviterRef == null) {
            Players.send(sender, Message.raw("Le marchand n'est plus connecte."));
            TradeManager.clearInvite(senderUUID);
            return;
        }

        if (TradeManager.isInTrade(inviterUUID)) {
            Players.send(sender, Message.raw("Le marchand est deja en echange."));
            TradeManager.clearInvite(senderUUID);
            return;
        }

        // Demarrer l'echange
        TradeSession session = TradeManager.startTrade(inviterUUID, senderUUID);
        if (session == null) {
            Players.send(sender, Message.raw("Impossible de demarrer l'echange."));
            TradeManager.clearInvite(senderUUID);
            return;
        }

        // Ouvrir la fenetre pour les deux joueurs
        openTradeScreen(sender, senderUUID, session);
        openTradeScreenForRef(inviterRef, inviterUUID, session);

        Players.send(sender, Message.raw("Echange commence !"));
        inviterRef.sendMessage(Message.raw("" + Players.name(sender) + " a accepte l'echange !"));
    }

    /** Aussi appele par les notifications du menu systeme (gui/tabs/NotificationsTab, 2026-11-30). */
    public static void handleDecline(Player sender, UUID senderUUID) {
        if (!TradeManager.hasPendingInvite(senderUUID)) {
            Players.send(sender, Message.raw("Aucune demande d'echange en attente."));
            return;
        }

        UUID inviterUUID = TradeManager.getPendingInviter(senderUUID);
        TradeManager.clearInvite(senderUUID);

        Players.send(sender, Message.raw("Demande d'echange refusee."));

        if (inviterUUID != null) {
            PlayerRef inviterRef = Universe.get().getPlayer(inviterUUID);
            if (inviterRef != null) {
                inviterRef.sendMessage(Message.raw("" + Players.name(sender) + " a refuse votre demande d'echange."));
            }
        }
    }

    private void handleCancel(Player sender, UUID senderUUID) {
        // Annuler une invitation en attente
        TradeManager.cancelInvite(senderUUID);

        // Ou annuler un trade actif
        TradeSession session = TradeManager.getSession(senderUUID);
        if (session != null) {
            UUID otherUUID = session.getOther(senderUUID);
            TradeManager.endTrade(session, false);

            Players.send(sender, Message.raw("Echange annule."));
            PlayerRef otherRef = Universe.get().getPlayer(otherUUID);
            if (otherRef != null) {
                otherRef.sendMessage(Message.raw("" + Players.name(sender) + " a annule l'echange."));
            }
        } else {
            Players.send(sender, Message.raw("Invitation annulee."));
        }
    }

    private static void openTradeScreen(Player player, UUID playerUUID, TradeSession session) {
        try {
            var ref = player.getReference();
            if (ref == null) return;
            Store<EntityStore> store = ref.getStore();
            PlayerRef playerRef = store.getComponent(ref, PlayerRef.getComponentType());
            if (playerRef == null) return;

            player.getPageManager().openCustomPage(ref, store,
                    new TradeScreen(playerRef, playerUUID, session));
        } catch (Exception e) {
            EldaniorLogger.error("[Trade] Erreur ouverture fenetre: " + e.getMessage());
        }
    }

    private static void openTradeScreenForRef(PlayerRef targetRef, UUID targetUUID, TradeSession session) {
        try {
            var ref = targetRef.getReference();
            if (ref == null) return;
            Store<EntityStore> store = ref.getStore();
            Player player = store.getComponent(ref, Player.getComponentType());
            if (player == null) return;

            player.getPageManager().openCustomPage(ref, store,
                    new TradeScreen(targetRef, targetUUID, session));
        } catch (Exception e) {
            EldaniorLogger.error("[Trade] Erreur ouverture fenetre cible: " + e.getMessage());
        }
    }

}