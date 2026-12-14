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
 * /es psetrent &lt;prix> — Definir le prix de location d'une parcelle
 */
public final class ParcelSetRentCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> priceArg;

    public ParcelSetRentCommand() {
        super("psetrent", "Definir le prix de location d'une parcelle");
        this.priceArg = this.withRequiredArg("prix", "Prix en Or/7j", ArgTypes.STRING);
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

        String capturedPrice = this.priceArg.get(ctx);

        return CompletableFuture.runAsync(() -> {
            try {
                PlayerRef senderRef = senderStore.getComponent(senderEntityRef, PlayerRef.getComponentType());
                Player sender = senderStore.getComponent(senderEntityRef, Player.getComponentType());
                if (senderRef == null || sender == null) return;

                UUID senderUUID = senderRef.getUuid();
                if (senderUUID == null) return;
                boolean isAdmin = senderRef.hasPermission(EldaniorLogger.ADMIN_PERMISSION);

                long rentPrice;
                try { rentPrice = Long.parseLong(capturedPrice); }
                catch (Exception e) { Players.send(sender, Message.raw("Prix invalide.")); return; }

                ParcelData parcel = ParcelManager.getParcelAtPlayer(sender);
                if (parcel == null) { Players.send(sender, Message.raw("Vous n'etes dans aucune parcelle.")); return; }
                if (!isAdmin && !parcel.isOwner(senderUUID)) { Players.send(sender, Message.raw("Pas proprietaire.")); return; }

                parcel.setRentPrice(rentPrice);
                parcel.setForRent(rentPrice > 0);
                ParcelManager.save();
                Players.send(sender, Message.raw("Prix de location defini : " + rentPrice + " Or/7j" + (rentPrice == 0 ? " (retire de la location)" : "")));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, world);
    }

}
