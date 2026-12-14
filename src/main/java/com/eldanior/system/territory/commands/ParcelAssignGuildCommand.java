package com.eldanior.system.territory.commands;

import com.eldanior.system.territory.*;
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
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import com.eldanior.system.territory.ParcelManager;
import com.eldanior.system.util.Players;

/**
 * /es passignguild &lt;guilde> — Assigner une ville a une guilde (admin)
 */
public final class ParcelAssignGuildCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> guildArg;

    public ParcelAssignGuildCommand() {
        super("passignguild", "Assigner une ville a une guilde (admin)");
        this.guildArg = this.withRequiredArg("guilde", "ID ou nom de la guilde", ArgTypes.STRING);
    }

    protected boolean canGeneratePermission() { return false; }

    @Nonnull
    @Override
    public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
        Ref<EntityStore> senderEntityRef = ctx.senderAsPlayerRef();
        if (senderEntityRef == null || !senderEntityRef.isValid()) return CompletableFuture.completedFuture(null);

        Store<EntityStore> senderStore = senderEntityRef.getStore();
        World world = senderStore.getExternalData().getWorld();
        if (world == null) return CompletableFuture.completedFuture(null);

        String capturedGuild = this.guildArg.get(ctx);

        return CompletableFuture.runAsync(() -> {
            try {
                PlayerRef senderRef = senderStore.getComponent(senderEntityRef, PlayerRef.getComponentType());
                Player sender = senderStore.getComponent(senderEntityRef, Player.getComponentType());
                if (senderRef == null || sender == null) return;

                UUID senderUUID = senderRef.getUuid();
                if (senderUUID == null) return;
                boolean isAdmin = senderRef.hasPermission(EldaniorLogger.ADMIN_PERMISSION);

                if (!isAdmin) {
                    Players.send(sender, Message.raw("Commande admin uniquement."));
                    return;
                }

                ParcelData parcel = ParcelManager.getParcelAtPlayer(sender);
                if (parcel == null) {
                    Players.send(sender, Message.raw("Vous n'etes dans aucune parcelle."));
                    return;
                }

                if (parcel.getType() != ParcelType.CITY) {
                    Players.send(sender, Message.raw("Seules les villes peuvent etre assignees a une guilde."));
                    return;
                }

                parcel.setGuildId(capturedGuild);
                ParcelManager.save();
                Players.send(sender, Message.raw("Ville " + parcel.getName() + " assignee a la guilde " + capturedGuild));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, world);
    }

}
