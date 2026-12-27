package com.eldanior.system.titles.church.commands;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.titles.church.ChurchManager;
import com.eldanior.system.titles.church.ChurchRank;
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

public final class ChurchPromoteCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> playerArg;
    private final RequiredArg<String> rankArg;

    public ChurchPromoteCommand() {
        super("churchpromote", "Promouvoir dans l'Eglise (pretre/archeveque/cardinal)");
        this.playerArg = this.withRequiredArg("joueur", "Joueur cible", ArgTypes.STRING);
        this.rankArg = this.withRequiredArg("rang", "pretre|archeveque|cardinal", ArgTypes.STRING);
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

                ChurchRank newRank = ChurchRank.fromString(rankStr);
                if (newRank == null || newRank == ChurchRank.PAPE || newRank == ChurchRank.LAIQUE
                        || newRank == ChurchRank.RELIGIEUX || newRank == ChurchRank.SAINT) {
                    senderRef.sendMessage(Message.raw("Rang invalide. Utilisez : pretre, archeveque, cardinal"));
                    return;
                }

                UUID senderUUID = Players.uuid(sender);
                if (senderUUID == null || !senderUUID.equals(ChurchManager.getCurrentPopeUUID())) {
                    if (!Players.can(sender, "eldanior.command.church.promote")) {
                        Players.send(sender, Message.raw("Seul le Pape ou un Admin peut promouvoir."));
                        return;
                    }
                }

                if (!ChurchManager.canPopePromote(newRank)) {
                    Players.send(sender, Message.raw("Plus de places pour " + newRank.getFormattedName()
                            + " (" + ChurchManager.getRemainingSlots(newRank) + "/" + newRank.getMaxPerChurch() + ")"));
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
                copy.setChurchRank(newRank.name());
                copy.setFaith(newRank.getBaseFaith());
                store.putComponent(ref, type, copy);

                ChurchManager.recordPopePromotion(newRank);

                Players.send(sender, Message.raw("" + targetName + " promu au rang de " + newRank.getFormattedName()));
                com.eldanior.system.Leveling.utils.NotificationHelper.showEventTitle(targetPlayer,
                        "PROMOTION EGLISE", newRank.getFormattedName(), true);
            } catch (Exception e) { EldaniorLogger.error("ChurchPromoteCommand", e); }
        }, world);
    }

}