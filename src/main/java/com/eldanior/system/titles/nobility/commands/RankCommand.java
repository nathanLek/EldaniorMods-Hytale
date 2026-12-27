package com.eldanior.system.titles.nobility.commands;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.titles.nobility.NobilityManager;
import com.eldanior.system.titles.nobility.NobilityRank;
import com.eldanior.system.titles.nobility.family.FamilyManager;
import com.eldanior.system.titles.nobility.family.NobleFamilyModel;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.NameMatching;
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

public final class RankCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> actionArg;
    private final RequiredArg<String> playerArg;

    public RankCommand() {
        super("rank", "Gestion des rangs (setking/demote/knight/info/status)");
        this.actionArg = this.withRequiredArg("action", "setking|demote|knight|info", ArgTypes.STRING);
        this.playerArg = this.withRequiredArg("joueur", "Joueur cible", ArgTypes.STRING);
    }

    @Nonnull
    @Override
    public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
        Ref<EntityStore> senderEntityRef = ctx.senderAsPlayerRef();
        if (senderEntityRef == null || !senderEntityRef.isValid()) return CompletableFuture.completedFuture(null);

        Store<EntityStore> senderEntityStore = senderEntityRef.getStore();
        World world = senderEntityStore.getExternalData().getWorld();
        if (world == null) return CompletableFuture.completedFuture(null);

        String action = this.actionArg.get(ctx);

        return CompletableFuture.runAsync(() -> {
            try {
                PlayerRef senderRef = senderEntityStore.getComponent(senderEntityRef, PlayerRef.getComponentType());
                Player sender = senderEntityStore.getComponent(senderEntityRef, Player.getComponentType());
                if (senderRef == null || sender == null) return;

                switch (action.toLowerCase()) {
                    case "setking" -> handleSetKing(sender, ctx, world);
                    case "demote" -> handleDemote(sender, ctx, world);
                    case "knight" -> handleKnight(sender, ctx, world);
                    case "info" -> handleInfo(sender, ctx, world);
                    default -> senderRef.sendMessage(Message.raw("Usage : /es rank <setking|demote|knight|info> <joueur>"));
                }
            } catch (Exception e) {
                EldaniorLogger.error("RankCommand", e);
            }
        }, world);
    }

    private void handleSetKing(Player sender, CommandContext ctx, World world) {
        if (!Players.can(sender, "eldanior.command.rank.setking")) {
            Players.send(sender, Message.raw("Erreur : Pas de permission (Admin requis)."));
            return;
        }

        String targetName = this.playerArg.get(ctx);
        PlayerRef targetRef = Universe.get().getPlayerByUsername(targetName, NameMatching.EXACT_IGNORE_CASE);
        if (targetRef == null) {
            Players.send(sender, Message.raw("Erreur : Joueur '" + targetName + "' introuvable."));
            return;
        }

        try {
            UUID targetUUID = Players.uuid(targetRef);
            PlayerRef targetPlayer = Universe.get().getPlayer(targetUUID);
            if (targetPlayer == null) { Players.send(sender, Message.raw("Le joueur doit etre connecte.")); return; }

            var ref = targetPlayer.getReference();
            if (ref == null) return;
            Store<EntityStore> store = ref.getStore();
            ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();

            UUID oldKingUUID = NobilityManager.getCurrentKingUUID();
            if (oldKingUUID != null && !oldKingUUID.equals(targetUUID)) {
                PlayerRef oldKingRef = Universe.get().getPlayer(oldKingUUID);
                if (oldKingRef != null) {
                    var oldRef = oldKingRef.getReference();
                    if (oldRef != null) {
                        Store<EntityStore> oldStore = oldRef.getStore();
                        PlayerLevelData oldData = oldStore.getComponent(oldRef, type);
                        if (oldData != null) {
                            PlayerLevelData oldCopy = (PlayerLevelData) oldData.clone();
                            if (oldCopy != null) {
                                oldCopy.setNobilityRank(NobilityRank.MARQUIS.name());
                                oldCopy.setDignity(NobilityRank.MARQUIS.getBaseDignity());
                                if (oldCopy.isPatriarch() && "eldanior".equals(com.eldanior.system.titles.nobility.family.FamilyManager.migrateId(oldCopy.getNobleFamilyId())))
                                    oldCopy.setStatus(com.eldanior.system.titles.nobility.family.FamilyRole.NOBLE.code());   // reste Noble d'Eldanior
                                oldStore.putComponent(oldRef, type, oldCopy);
                                oldKingRef.sendMessage(Message.raw("Vous avez ete retrogade au rang de Marquis."));
                            }
                        }
                    }
                }
            }

            PlayerLevelData data = store.getComponent(ref, type);
            if (data == null) data = new PlayerLevelData();
            PlayerLevelData copy = (PlayerLevelData) data.clone();
            if (copy == null) return;

            copy.setNobilityRank(NobilityRank.ROI.name());
            copy.setDignity(NobilityRank.ROI.getBaseDignity());
            NobilityManager.setKing(targetUUID, targetName);
            com.eldanior.system.titles.nobility.family.RoyalHouse.sync(ref, store, copy);                // Patriarche d'Eldanior (2026-11-13)
            store.putComponent(ref, type, copy);

            Players.send(sender, Message.raw("" + targetName + " est maintenant " + NobilityRank.ROI.getFormattedName() + " !"));
            targetPlayer.sendMessage(Message.raw("Vous etes desormais le " + NobilityRank.ROI.getFormattedName() + " !"));
        } catch (Exception e) { EldaniorLogger.error("RankCommand", e); }
    }

    private void handleDemote(Player sender, CommandContext ctx, World world) {
        if (!Players.can(sender, "eldanior.command.rank.demote")) {
            UUID senderUUID;
            try { senderUUID = Players.uuid(sender); } catch (Exception e) { return; }
            if (senderUUID == null || !senderUUID.equals(NobilityManager.getCurrentKingUUID())) {
                Players.send(sender, Message.raw("Seul le Roi ou un Admin peut retrograder."));
                return;
            }
        }

        String targetName = this.playerArg.get(ctx);

        try {
            PlayerRef targetRef = Universe.get().getPlayerByUsername(targetName, NameMatching.EXACT_IGNORE_CASE);
            if (targetRef == null) { Players.send(sender, Message.raw("Joueur introuvable.")); return; }

            UUID targetUUID = Players.uuid(targetRef);
            PlayerRef targetPlayer = Universe.get().getPlayer(targetUUID);
            if (targetPlayer == null) { Players.send(sender, Message.raw("Le joueur doit etre connecte.")); return; }

            var ref = targetPlayer.getReference();
            if (ref == null) return;
            Store<EntityStore> store = ref.getStore();
            ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
            PlayerLevelData data = store.getComponent(ref, type);
            if (data == null) return;

            NobilityRank currentRank = NobilityRank.fromString(data.getNobilityRank());
            if (currentRank == null || currentRank == NobilityRank.ROTURIER) {
                Players.send(sender, Message.raw("Ce joueur est deja Roturier.")); return;
            }

            if (currentRank == NobilityRank.CHEVALIER) NobilityManager.removeKnight(targetUUID);

            // Liberer le slot de promotion du Roi pour les rangs nobles (hors Chevalier/Roi)
            if (currentRank != NobilityRank.CHEVALIER && currentRank != NobilityRank.ROI) {
                NobilityManager.unrecordKingPromotion(currentRank);
            }

            NobilityRank newRank = currentRank.previous();
            PlayerLevelData copy = (PlayerLevelData) data.clone();
            if (copy == null) return;

            copy.setNobilityRank(newRank.name());
            copy.setDignity(newRank.getBaseDignity());
            if (!newRank.isNoble()) {
                String oldFamilyId = data.getNobleFamilyId();
                if (oldFamilyId != null && !oldFamilyId.isEmpty() && data.isPatriarch()) {
                    FamilyManager.releaseFamily(oldFamilyId);
                }
                copy.setNobleFamilyId("");
                copy.setStatus("");
            }
            store.putComponent(ref, type, copy);

            Players.send(sender, Message.raw("" + targetName + " retrogade a " + newRank.getFormattedName()));
            targetPlayer.sendMessage(Message.raw("Vous avez ete retrogade a " + newRank.getFormattedName()));
        } catch (Exception e) { EldaniorLogger.error("RankCommand", e); }
    }

    private void handleKnight(Player sender, CommandContext ctx, World world) {
        String targetName = this.playerArg.get(ctx);

        try {
            UUID senderUUID = Players.uuid(sender);
            var senderRef = sender.getReference();
            if (senderRef == null) return;
            Store<EntityStore> senderStore = senderRef.getStore();
            ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
            PlayerLevelData senderData = senderStore.getComponent(senderRef, type);
            if (senderData == null) return;

            NobilityRank senderRank = NobilityRank.fromString(senderData.getNobilityRank());
            if (senderRank == null || !senderRank.isNoble() || senderRank == NobilityRank.CHEVALIER) {
                Players.send(sender, Message.raw("Vous devez etre au moins Baron pour adouber.")); return;
            }
            if (!NobilityManager.canPromoteKnight(senderUUID, senderRank)) {
                Players.send(sender, Message.raw("Limite de Chevaliers atteinte (" + senderRank.getMaxKnights() + " max).")); return;
            }

            PlayerRef targetRef = Universe.get().getPlayerByUsername(targetName, NameMatching.EXACT_IGNORE_CASE);
            if (targetRef == null) { Players.send(sender, Message.raw("Joueur introuvable.")); return; }

            UUID targetUUID = Players.uuid(targetRef);
            PlayerRef targetPlayer = Universe.get().getPlayer(targetUUID);
            if (targetPlayer == null) { Players.send(sender, Message.raw("Le joueur doit etre connecte.")); return; }

            var ref = targetPlayer.getReference();
            if (ref == null) return;
            Store<EntityStore> store = ref.getStore();
            PlayerLevelData data = store.getComponent(ref, type);
            if (data == null) data = new PlayerLevelData();

            NobilityRank targetRank = NobilityRank.fromString(data.getNobilityRank());
            if (targetRank != null && targetRank != NobilityRank.ROTURIER) {
                Players.send(sender, Message.raw("Ce joueur a deja un rang.")); return;
            }

            PlayerLevelData copy = (PlayerLevelData) data.clone();
            if (copy == null) return;
            copy.setNobilityRank(NobilityRank.CHEVALIER.name());
            copy.setDignity(NobilityRank.CHEVALIER.getBaseDignity());
            if (senderData.getNobleFamilyId() != null && !senderData.getNobleFamilyId().isEmpty()) {
                copy.setNobleFamilyId(senderData.getNobleFamilyId());
                copy.setStatus("MEMBER");
            }
            store.putComponent(ref, type, copy);
            NobilityManager.addKnight(senderUUID, targetUUID);

            Players.send(sender, Message.raw("" + targetName + " est maintenant votre " + NobilityRank.CHEVALIER.getFormattedName()));
            targetPlayer.sendMessage(Message.raw("Vous avez ete adoube " + NobilityRank.CHEVALIER.getFormattedName() + " par " + Players.name(sender) + " !"));
        } catch (Exception e) { EldaniorLogger.error("RankCommand", e); }
    }

    private void handleInfo(Player sender, CommandContext ctx, World world) {
        String targetName = this.playerArg.get(ctx);

        try {
            PlayerRef targetRef = Universe.get().getPlayerByUsername(targetName, NameMatching.EXACT_IGNORE_CASE);
            if (targetRef == null) { Players.send(sender, Message.raw("Joueur introuvable.")); return; }

            UUID targetUUID = Players.uuid(targetRef);
            PlayerRef targetPlayer = Universe.get().getPlayer(targetUUID);
            if (targetPlayer == null) { Players.send(sender, Message.raw("Le joueur doit etre connecte.")); return; }

            var ref = targetPlayer.getReference();
            if (ref == null) return;
            Store<EntityStore> store = ref.getStore();
            ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
            PlayerLevelData data = store.getComponent(ref, type);
            if (data == null) { Players.send(sender, Message.raw("Aucune donnee.")); return; }

            NobilityRank rank = NobilityRank.fromString(data.getNobilityRank());
            if (rank == null) rank = NobilityRank.ROTURIER;

            Players.send(sender, Message.raw("=== " + targetName + " ==="));
            Players.send(sender, Message.raw("Rang : " + rank.getFormattedName()));
            Players.send(sender, Message.raw("Dignite : " + data.getDignity()));

            String status = data.getStatus();
            if (status != null && !status.isEmpty()) {
                String statusDisplay = com.eldanior.system.titles.nobility.family.FamilyRole.labelOf(status);
                Players.send(sender, Message.raw("Status : " + statusDisplay));
            }

            String familyId = data.getNobleFamilyId();
            if (familyId != null && !familyId.isEmpty()) {
                NobleFamilyModel family = FamilyManager.get(familyId);
                if (family != null) {
                    Players.send(sender, Message.raw("Famille : " + family.getFormattedName()));
                    Players.send(sender, Message.raw("Devise : " + family.getMotto()));
                }
            }

            if (rank == NobilityRank.CHEVALIER) {
                UUID lord = NobilityManager.getLordOf(targetUUID);
                if (lord != null) {
                    PlayerRef lordRef = Universe.get().getPlayer(lord);
                    String lordName = (lordRef != null) ? lordRef.getUsername() : "Inconnu";
                    Players.send(sender, Message.raw("Seigneur : " + lordName));
                }
            }

            if (rank.getMaxKnights() > 0 && rank != NobilityRank.CHEVALIER) {
                int knightCount = NobilityManager.getKnightsOf(targetUUID).size();
                Players.send(sender, Message.raw("Chevaliers : " + knightCount + "/" + rank.getMaxKnights()));
            }
        } catch (Exception e) { EldaniorLogger.error("RankCommand", e); }
    }

}
