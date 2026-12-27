package com.eldanior.system.duel;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import com.eldanior.system.util.Players;

public final class DuelCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> actionArg;

    public DuelCommand() {
        super("duel", "Duel (accept/decline/player)");
        // 2026-12-03 : reservee aux admins (permission generee). Les joueurs passent par la touche F sur un joueur, le menu
        // (touche d'inventaire) et sa cloche (NotificationsTab, qui appelle les methodes statiques de cette commande).
        this.actionArg = this.withRequiredArg("action", "accept|decline|<player>", ArgTypes.STRING);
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
                    case "accept" -> accept(sender, senderUUID);
                    case "decline" -> decline(sender, senderUUID);
                    default -> {
                        // Treat action as a player name to challenge
                        String targetName = action;
                        PlayerRef targetRef = Universe.get().getPlayerByUsername(targetName, NameMatching.EXACT_IGNORE_CASE);
                        if (targetRef == null) {
                            Players.send(sender, Message.raw("Joueur introuvable : " + targetName));
                            return;
                        }

                        UUID targetUUID = targetRef.getUuid();
                        if (targetUUID == null) {
                            Players.send(sender, Message.raw("Erreur : impossible d'identifier ce joueur."));
                            return;
                        }

                        if (targetUUID.equals(senderUUID)) {
                            Players.send(sender, Message.raw("Vous ne pouvez pas vous defier vous-meme."));
                            return;
                        }

                        if (DuelManager.isInDuel(senderUUID)) {
                            Players.send(sender, Message.raw("Vous etes deja en duel."));
                            return;
                        }

                        if (DuelManager.isInDuel(targetUUID)) {
                            Players.send(sender, Message.raw("" + targetName + " est deja en duel."));
                            return;
                        }

                        if (!DuelManager.sendChallenge(senderUUID, targetUUID)) {
                            Players.send(sender, Message.raw("Vous avez deja un defi en attente ! Attendez qu'il expire ou soit accepte/refuse."));
                            return;
                        }

                        Players.send(sender, Message.raw("Defi envoye a " + targetRef.getUsername() + " ! (expire dans 60s)"));
                        targetRef.sendMessage(Message.raw("" + Players.name(sender) + " vous defie en duel !"));
                        targetRef.sendMessage(Message.raw("Répondez dans la cloche du menu (touche d'inventaire), 60 s pour accepter."));
                    }
                }
            } catch (Exception e) { EldaniorLogger.error("DuelCommand", e); }
        }, world);
    }

    /** Accepter le defi en attente ; aussi appele par les notifications du menu systeme (2026-11-30). */
    public static void accept(Player sender, UUID senderUUID) {
            if (!DuelManager.hasPendingChallenge(senderUUID)) {
                Players.send(sender, Message.raw("Aucun defi en attente."));
                return;
            }

            UUID challengerUUID = DuelManager.getPendingChallenger(senderUUID);
            DuelManager.clearChallenge(senderUUID);

            PlayerRef challengerRef = Universe.get().getPlayer(challengerUUID);
            if (challengerRef == null) {
                Players.send(sender, Message.raw("Le joueur n'est plus connecte."));
                return;
            }

            if (DuelManager.isInDuel(challengerUUID) || DuelManager.isInDuel(senderUUID)) {
                Players.send(sender, Message.raw("Un des joueurs est deja en duel."));
                return;
            }

            // Lancer le duel
            DuelManager.startDuel(senderUUID, challengerUUID);

            Players.send(sender, Message.raw("DUEL COMMENCE ! Battez-vous !"));
            challengerRef.sendMessage(Message.raw("DUEL COMMENCE ! " + Players.name(sender) + " a accepte !"));
    }

    /** Refuser le defi en attente ; aussi appele par les notifications du menu systeme (2026-11-30). */
    public static void decline(Player sender, UUID senderUUID) {
            if (!DuelManager.hasPendingChallenge(senderUUID)) {
                Players.send(sender, Message.raw("Aucun defi en attente."));
                return;
            }
            UUID challengerUUID = DuelManager.getPendingChallenger(senderUUID);
            DuelManager.clearChallenge(senderUUID);

            Players.send(sender, Message.raw("Defi refuse."));
            PlayerRef challengerRef = Universe.get().getPlayer(challengerUUID);
            if (challengerRef != null) {
                challengerRef.sendMessage(Message.raw("" + Players.name(sender) + " a refuse votre defi."));
            }
    }
}
