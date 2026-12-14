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
 * /es passign &lt;familyId> — Assigner une parcelle a une famille (admin)
 */
public final class ParcelAssignFamilyCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> familyIdArg;

    public ParcelAssignFamilyCommand() {
        super("passign", "Assigner une parcelle a une famille (admin)");
        this.familyIdArg = this.withRequiredArg("familyId", "ID de la famille", ArgTypes.STRING);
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

        String capturedFamilyId = this.familyIdArg.get(ctx);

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

                if (parcel.getType() == ParcelType.PLOT) {
                    Players.send(sender, Message.raw("Les plots ne peuvent pas etre assignes a une famille."));
                    return;
                }

                ParcelManager.assignToFamily(parcel.getId(), capturedFamilyId);
                Players.send(sender, Message.raw("" + parcel.getType().getLabel() + " " + parcel.getName() + " assigne a la famille " + capturedFamilyId));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, world);
    }

}
