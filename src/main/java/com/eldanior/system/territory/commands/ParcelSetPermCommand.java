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
 * /es psetperm &lt;role:permission> &lt;true|false> — Changer les permissions d'une parcelle
 */
public final class ParcelSetPermCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> rolePermArg;
    private final RequiredArg<String> valueArg;

    public ParcelSetPermCommand() {
        super("psetperm", "Changer les permissions d'une parcelle");
        this.rolePermArg = this.withRequiredArg("role:permission", "ROLE:PERMISSION", ArgTypes.STRING);
        this.valueArg = this.withRequiredArg("valeur", "true|false", ArgTypes.STRING);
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

        String capturedRolePerm = this.rolePermArg.get(ctx);
        String capturedValue = this.valueArg.get(ctx);

        return CompletableFuture.runAsync(() -> {
            try {
                PlayerRef senderRef = senderStore.getComponent(senderEntityRef, PlayerRef.getComponentType());
                Player sender = senderStore.getComponent(senderEntityRef, Player.getComponentType());
                if (senderRef == null || sender == null) return;

                UUID senderUUID = senderRef.getUuid();
                if (senderUUID == null) return;
                boolean isAdmin = senderRef.hasPermission(EldaniorLogger.ADMIN_PERMISSION);

                ParcelData parcel = ParcelManager.getParcelAtPlayer(sender);
                if (parcel == null) { Players.send(sender, Message.raw("Vous n'etes dans aucune parcelle.")); return; }
                if (!isAdmin && !parcel.isOwner(senderUUID)) {
                    Players.send(sender, Message.raw("Seul le proprietaire peut changer les permissions.")); return;
                }

                String[] parts = capturedRolePerm.split(":");
                if (parts.length != 2) {
                    Players.send(sender, Message.raw("Format: /es psetperm <ROLE:PERMISSION> <true|false>"));
                    Players.send(sender, Message.raw("Roles: OWNER, OFFICER, MEMBER, VISITOR"));
                    Players.send(sender, Message.raw("Permissions: BUILD, BREAK, INTERACT, PVP, ENTER"));
                    return;
                }

                try {
                    ParcelRole role = ParcelRole.valueOf(parts[0].toUpperCase());
                    ParcelPermission perm = ParcelPermission.valueOf(parts[1].toUpperCase());
                    boolean allowed = Boolean.parseBoolean(capturedValue);

                    parcel.setRolePermission(role, perm, allowed);
                    ParcelManager.save();

                    Players.send(sender, Message.raw("Permission " + perm.name() + " pour " + role.name() + " = " + (allowed ? "OUI" : "NON")));
                } catch (Exception e) {
                    Players.send(sender, Message.raw("Role ou permission invalide."));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, world);
    }

}
