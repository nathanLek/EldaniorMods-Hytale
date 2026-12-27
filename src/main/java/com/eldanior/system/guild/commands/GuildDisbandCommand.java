package com.eldanior.system.guild.commands;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.guild.Guild;
import com.eldanior.system.guild.GuildManager;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import com.eldanior.system.util.Players;

/**
 * /es guilddisband — Dissoudre sa guilde (Chef uniquement)
 */
public class GuildDisbandCommand extends AbstractAsyncCommand {

    public GuildDisbandCommand() {
        super("guilddisband", "Dissoudre votre guilde (Chef uniquement)");
        // 2026-12-03 : reservee aux admins (permission generee). Les joueurs passent par la touche F sur un joueur, le menu
        // (touche d'inventaire) et sa cloche (NotificationsTab, qui appelle les methodes statiques de cette commande).
    }

    @Nonnull
    @Override
    public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
        Ref<EntityStore> senderEntityRef = ctx.senderAsPlayerRef();
        if (senderEntityRef == null || !senderEntityRef.isValid()) return CompletableFuture.completedFuture(null);

        Store<EntityStore> senderEntityStore = senderEntityRef.getStore();
        World world = senderEntityStore.getExternalData().getWorld();
        if (world == null) return CompletableFuture.completedFuture(null);

        return CompletableFuture.runAsync(() -> {
            try {
                PlayerRef senderRef = senderEntityStore.getComponent(senderEntityRef, PlayerRef.getComponentType());
                Player sender = senderEntityStore.getComponent(senderEntityRef, Player.getComponentType());
                if (senderRef == null || sender == null) return;

                var ref = sender.getReference();
                if (ref == null) return;
                Store<EntityStore> store = ref.getStore();
                ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
                PlayerLevelData data = store.getComponent(ref, type);
                if (data == null || !data.isGuildChef()) {
                    Players.send(sender, Message.raw("Seul le Chef peut dissoudre la guilde."));
                    return;
                }

                UUID senderUUID = Players.uuid(sender);
                Guild guild = GuildManager.getPlayerGuild(senderUUID);
                if (guild == null) { Players.send(sender, Message.raw("Vous n'etes dans aucune guilde.")); return; }

                String guildName = guild.getFormattedName();

                // Reset le chef
                PlayerLevelData copy = (PlayerLevelData) data.clone();
                if (copy == null) return;
                copy.setGuildId("");
                copy.setGuildRole("");
                store.putComponent(ref, type, copy);

                // Dissoudre (retire tous les membres du map)
                GuildManager.disbandGuild(guild.getId());

                Players.send(sender, Message.raw("La guilde " + guildName + " a ete dissoute."));
            } catch (Exception e) { EldaniorLogger.error("GuildDisbandCommand", e); }
        }, world);
    }

}