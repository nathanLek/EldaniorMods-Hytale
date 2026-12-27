package com.eldanior.system.titles.nobility.commands;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.titles.nobility.NobilityManager;
import com.eldanior.system.titles.nobility.NobilityRank;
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

public final class RankPromoteCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> playerArg;
    private final RequiredArg<String> rankArg;

    public RankPromoteCommand() {
        super("rankpromote", "Promouvoir un joueur (baron/comte/duc/marquis)");
        this.playerArg = this.withRequiredArg("joueur", "Joueur cible", ArgTypes.STRING);
        this.rankArg = this.withRequiredArg("rang", "baron|comte|duc|marquis", ArgTypes.STRING);
    }

    @Nonnull
    @Override
    public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
        Ref<EntityStore> senderEntityRef = ctx.senderAsPlayerRef();
        if (senderEntityRef == null || !senderEntityRef.isValid()) return CompletableFuture.completedFuture(null);

        Store<EntityStore> senderEntityStore = senderEntityRef.getStore();
        World world = senderEntityStore.getExternalData().getWorld();
        if (world == null) return CompletableFuture.completedFuture(null);

        String targetName = this.playerArg.get(ctx);
        String rankStr = this.rankArg.get(ctx);

        return CompletableFuture.runAsync(() -> {
            try {
                PlayerRef senderRef = senderEntityStore.getComponent(senderEntityRef, PlayerRef.getComponentType());
                Player sender = senderEntityStore.getComponent(senderEntityRef, Player.getComponentType());
                if (senderRef == null || sender == null) return;

                NobilityRank newRank = NobilityRank.fromString(rankStr);
                if (newRank == null || newRank == NobilityRank.ROI || newRank == NobilityRank.ROTURIER || newRank == NobilityRank.CHEVALIER) {
                    senderRef.sendMessage(Message.raw("Rang invalide. Utilisez : baron, comte, duc, marquis"));
                    return;
                }

                UUID senderUUID = Players.uuid(sender);
                if (senderUUID == null || !senderUUID.equals(NobilityManager.getCurrentKingUUID())) {
                    if (!Players.can(sender, "eldanior.command.rank.promote")) {
                        Players.send(sender, Message.raw("Seul le Roi ou un Admin peut promouvoir."));
                        return;
                    }
                }

                if (!NobilityManager.canKingPromote(newRank)) {
                    Players.send(sender, Message.raw("Plus de places pour " + newRank.getFormattedName()
                            + " (" + NobilityManager.getRemainingSlots(newRank) + "/" + newRank.getMaxPerKingdom() + ")"));
                    return;
                }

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
                if (data == null) data = new PlayerLevelData();

                PlayerLevelData copy = (PlayerLevelData) data.clone();
                if (copy == null) return;
                copy.setNobilityRank(newRank.name());
                copy.setDignity(newRank.getBaseDignity());
                com.eldanior.system.titles.nobility.family.RoyalHouse.sync(ref, store, copy);                // Roi : Patriarche d'Eldanior (2026-11-13)
                store.putComponent(ref, type, copy);

                NobilityManager.recordKingPromotion(newRank);

                // Verifier titres en temps reel apres promotion de rang
                com.eldanior.system.titles.TitleManager.checkAndUnlockTitles(ref, store, copy, targetPlayer);

                Players.send(sender, Message.raw("" + targetName + " promu au rang de " + newRank.getFormattedName()));
                com.eldanior.system.Leveling.utils.NotificationHelper.showEventTitle(targetPlayer,
                        "PROMOTION NOBLESSE", newRank.getFormattedName(), true);

                if (newRank == NobilityRank.MARQUIS)
                    targetPlayer.sendMessage(Message.raw("Choisissez votre maison : menu (touche d'inventaire), onglet Famille."));
                else if (newRank == NobilityRank.DUC)
                    targetPlayer.sendMessage(Message.raw("Choisissez votre duché chez un intendant, catégorie Domaines (Terres à acquérir)."));
            } catch (Exception e) { EldaniorLogger.error("RankPromoteCommand", e); }
        }, world);
    }

}