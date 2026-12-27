package com.eldanior.system.party.commands;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.party.Party;
import com.eldanior.system.party.PartyManager;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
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

public final class PartyCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> actionArg;
    private final OptionalArg<String> playerArg;

    public PartyCommand() {
        super("party", "Groupe (create/invite/kick/leave/disband/accept/decline/list)");
        // 2026-12-03 : reservee aux admins (permission generee). Les joueurs passent par la touche F sur un joueur, le menu
        // (touche d'inventaire) et sa cloche (NotificationsTab, qui appelle les methodes statiques de cette commande).
        this.actionArg = this.withRequiredArg("action", "create|invite|kick|leave|disband|accept|decline|list", ArgTypes.STRING);
        this.playerArg = this.withOptionalArg("joueur", "Joueur cible", ArgTypes.STRING);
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

                switch (action.toLowerCase()) {
                    case "create" -> handleCreate(sender);
                    case "invite" -> handleInvite(sender, ctx);
                    case "kick" -> handleKick(sender, ctx);
                    case "leave" -> handleLeave(sender);
                    case "disband" -> handleDisband(sender);
                    case "accept" -> handleAccept(sender);
                    case "decline" -> handleDecline(sender);
                    case "list" -> handleList(sender);
                    default -> senderRef.sendMessage(Message.raw("Usage : /es party <create|invite|kick|leave|disband|accept|decline|list> <joueur>"));
                }
            } catch (Exception e) {
                EldaniorLogger.error("PartyCommand", e);
            }
        }, world);
    }

    // ==================== CREATE ====================
    private void handleCreate(Player sender) {
        try {
            UUID senderUUID = Players.uuid(sender);
            if (PartyManager.hasParty(senderUUID)) {
                Players.send(sender, Message.raw("Vous etes deja dans un groupe."));
                return;
            }

            Party party = PartyManager.createParty(senderUUID, Players.name(sender));
            if (party == null) {
                Players.send(sender, Message.raw("Impossible de creer le groupe."));
                return;
            }

            Players.send(sender, Message.raw("Groupe cree ! Vous etes le Capitaine."));
            Players.send(sender, Message.raw("Invitez des joueurs : touche F en regardant un joueur, ou onglet Groupe du menu."));

            // Afficher le HUD
            PartyManager.showHudForPlayer(sender, senderUUID);
        } catch (Exception e) { EldaniorLogger.error("PartyCommand", e); }
    }

    // ==================== INVITE ====================
    private void handleInvite(Player sender, CommandContext ctx) {
        try {
            UUID senderUUID = Players.uuid(sender);
            Party party = PartyManager.getParty(senderUUID);

            if (party == null) {
                Players.send(sender, Message.raw("Vous n'etes dans aucun groupe : invitez un joueur (touche F en le regardant)."));
                return;
            }

            if (!party.isCaptain(senderUUID)) {
                Players.send(sender, Message.raw("Seul le Capitaine peut inviter."));
                return;
            }

            if (party.isFull()) {
                Players.send(sender, Message.raw("Groupe plein (max " + Party.MAX_MEMBERS + " membres)."));
                return;
            }

            String targetName = this.playerArg.get(ctx);
            if (targetName == null || targetName.isEmpty()) {
                Players.send(sender, Message.raw("Usage : /es party invite <joueur>"));
                return;
            }
            PlayerRef targetRef = Universe.get().getPlayerByUsername(targetName, NameMatching.EXACT_IGNORE_CASE);
            if (targetRef == null) {
                Players.send(sender, Message.raw("Joueur '" + targetName + "' introuvable."));
                return;
            }

            UUID targetUUID = Players.uuid(targetRef);

            if (PartyManager.hasParty(targetUUID)) {
                Players.send(sender, Message.raw("" + targetName + " est deja dans un groupe."));
                return;
            }

            PartyManager.sendInvite(targetUUID, senderUUID);

            Players.send(sender, Message.raw("Invitation envoyee a " + targetName));
            targetRef.sendMessage(Message.raw("" + Players.name(sender) + " vous invite a rejoindre son groupe !"));
            targetRef.sendMessage(Message.raw("Répondez dans la cloche du menu (touche d'inventaire)."));
        } catch (Exception e) { EldaniorLogger.error("PartyCommand", e); }
    }

    // ==================== ACCEPT ====================
    /** Aussi appele par les notifications du menu systeme (gui/tabs/NotificationsTab, 2026-11-30). */
    public static void handleAccept(Player sender) {
        try {
            UUID senderUUID = Players.uuid(sender);

            if (!PartyManager.hasPendingInvite(senderUUID)) {
                Players.send(sender, Message.raw("Aucune invitation en attente."));
                return;
            }

            if (PartyManager.hasParty(senderUUID)) {
                Players.send(sender, Message.raw("Vous etes deja dans un groupe."));
                PartyManager.clearInvite(senderUUID);
                return;
            }

            UUID captainUUID = PartyManager.getPendingInvite(senderUUID);
            Party party = PartyManager.getParty(captainUUID);

            if (party == null) {
                Players.send(sender, Message.raw("Le groupe n'existe plus."));
                PartyManager.clearInvite(senderUUID);
                return;
            }

            if (party.isFull()) {
                Players.send(sender, Message.raw("Le groupe est plein."));
                PartyManager.clearInvite(senderUUID);
                return;
            }

            PartyManager.joinParty(senderUUID, Players.name(sender), party);
            PartyManager.clearInvite(senderUUID);

            // Notifier tous les membres
            for (UUID memberUUID : party.getMemberUUIDs()) {
                PlayerRef memberRef = Universe.get().getPlayer(memberUUID);
                if (memberRef != null) {
                    memberRef.sendMessage(Message.raw("" + Players.name(sender) + " a rejoint le groupe ! (" + party.getSize() + "/" + Party.MAX_MEMBERS + ")"));
                }
            }
        } catch (Exception e) { EldaniorLogger.error("PartyCommand", e); }
    }

    // ==================== DECLINE ====================
    /** Aussi appele par les notifications du menu systeme (gui/tabs/NotificationsTab, 2026-11-30). */
    public static void handleDecline(Player sender) {
        try {
            UUID senderUUID = Players.uuid(sender);
            if (!PartyManager.hasPendingInvite(senderUUID)) {
                Players.send(sender, Message.raw("Aucune invitation en attente."));
                return;
            }
            PartyManager.clearInvite(senderUUID);
            Players.send(sender, Message.raw("Invitation refusee."));
        } catch (Exception e) { EldaniorLogger.error("PartyCommand", e); }
    }

    // ==================== KICK ====================
    private void handleKick(Player sender, CommandContext ctx) {
        try {
            UUID senderUUID = Players.uuid(sender);
            Party party = PartyManager.getParty(senderUUID);

            if (party == null) {
                Players.send(sender, Message.raw("Vous n'etes dans aucun groupe."));
                return;
            }

            if (!party.isCaptain(senderUUID)) {
                Players.send(sender, Message.raw("Seul le Capitaine peut exclure."));
                return;
            }

            String targetName = this.playerArg.get(ctx);
            if (targetName == null || targetName.isEmpty()) {
                Players.send(sender, Message.raw("Usage : /es party kick <joueur>"));
                return;
            }
            UUID targetUUID = null;
            for (var entry : party.getMembers().entrySet()) {
                if (entry.getValue().equalsIgnoreCase(targetName)) {
                    targetUUID = entry.getKey();
                    break;
                }
            }

            if (targetUUID == null) {
                Players.send(sender, Message.raw("" + targetName + " n'est pas dans votre groupe."));
                return;
            }

            if (targetUUID.equals(senderUUID)) {
                Players.send(sender, Message.raw("Vous ne pouvez pas vous exclure. Utilisez /es party leave"));
                return;
            }

            PartyManager.leaveParty(targetUUID);

            // Notifier le joueur kick
            PlayerRef targetRef = Universe.get().getPlayer(targetUUID);
            if (targetRef != null) {
                targetRef.sendMessage(Message.raw("Vous avez ete exclu du groupe."));
            }

            // Notifier les autres
            Party updatedParty = PartyManager.getParty(senderUUID);
            if (updatedParty != null) {
                for (UUID memberUUID : updatedParty.getMemberUUIDs()) {
                    PlayerRef memberRef = Universe.get().getPlayer(memberUUID);
                    if (memberRef != null) {
                        memberRef.sendMessage(Message.raw("" + targetName + " a ete exclu du groupe."));
                    }
                }
            }
        } catch (Exception e) { EldaniorLogger.error("PartyCommand", e); }
    }

    // ==================== LEAVE ====================
    private void handleLeave(Player sender) {
        try {
            UUID senderUUID = Players.uuid(sender);
            Party party = PartyManager.getParty(senderUUID);

            if (party == null) {
                Players.send(sender, Message.raw("Vous n'etes dans aucun groupe."));
                return;
            }

            String leaverName = Players.name(sender);
            boolean wasCaptain = party.isCaptain(senderUUID);

            PartyManager.leaveParty(senderUUID);
            Players.send(sender, Message.raw("Vous avez quitte le groupe."));

            // Notifier les membres restants
            // Le capitaine a pu changer si c'etait lui qui partait
            for (UUID memberUUID : new java.util.ArrayList<>(party.getMemberUUIDs())) {
                Party memberParty = PartyManager.getParty(memberUUID);
                if (memberParty != null) {
                    PlayerRef memberRef = Universe.get().getPlayer(memberUUID);
                    if (memberRef != null) {
                        memberRef.sendMessage(Message.raw("" + leaverName + " a quitte le groupe."));
                        if (wasCaptain && memberParty.isCaptain(memberUUID)) {
                            memberRef.sendMessage(Message.raw("Vous etes maintenant le Capitaine !"));
                        }
                    }
                }
            }
        } catch (Exception e) { EldaniorLogger.error("PartyCommand", e); }
    }

    // ==================== DISBAND ====================
    private void handleDisband(Player sender) {
        try {
            UUID senderUUID = Players.uuid(sender);
            Party party = PartyManager.getParty(senderUUID);

            if (party == null) {
                Players.send(sender, Message.raw("Vous n'etes dans aucun groupe."));
                return;
            }

            if (!party.isCaptain(senderUUID)) {
                Players.send(sender, Message.raw("Seul le Capitaine peut dissoudre le groupe."));
                return;
            }

            // Notifier tous les membres avant dissolution
            for (UUID memberUUID : party.getMemberUUIDs()) {
                PlayerRef memberRef = Universe.get().getPlayer(memberUUID);
                if (memberRef != null) {
                    memberRef.sendMessage(Message.raw("Le groupe a ete dissout par le Capitaine."));
                }
            }

            PartyManager.disbandParty(party);
        } catch (Exception e) { EldaniorLogger.error("PartyCommand", e); }
    }

    // ==================== LIST ====================
    private void handleList(Player sender) {
        try {
            UUID senderUUID = Players.uuid(sender);
            Party party = PartyManager.getParty(senderUUID);

            if (party == null) {
                Players.send(sender, Message.raw("Vous n'etes dans aucun groupe."));
                return;
            }

            Players.send(sender, Message.raw("=== Groupe (" + party.getSize() + "/" + Party.MAX_MEMBERS + ") ==="));
            for (var entry : party.getMembers().entrySet()) {
                String prefix = party.isCaptain(entry.getKey()) ? "[CAP] " : " - ";
                Players.send(sender, Message.raw(prefix + "" + entry.getValue()));
            }
        } catch (Exception e) { EldaniorLogger.error("PartyCommand", e); }
    }

}
