package com.eldanior.system.titles.commands;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.titles.TitleManager;
import com.eldanior.system.titles.models.TitleModel;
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

public final class TitleTwoArgCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> actionArg;
    private final RequiredArg<String> playerArg;
    private final RequiredArg<String> titleIdArg;

    public TitleTwoArgCommand() {
        super("titleadmin", "Admin titres (grant/remove/reset)");
        this.actionArg = this.withRequiredArg("action", "grant | remove | reset", ArgTypes.STRING);
        this.playerArg = this.withRequiredArg("joueur", "Joueur cible", ArgTypes.STRING);
        this.titleIdArg = this.withRequiredArg("titleId", "ID du titre", ArgTypes.STRING);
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
                    case "grant" -> handleGrant(sender, ctx);
                    case "remove" -> handleRemove(sender, ctx);
                    case "reset" -> handleReset(sender, ctx);
                    default -> senderRef.sendMessage(Message.raw("Usage : /es titleadmin <grant|remove|reset> <joueur> <titleId>"));
                }
            } catch (Exception e) {
                EldaniorLogger.error("TitleTwoArgCommand", e);
            }
        }, world);
    }

    private void handleGrant(Player sender, CommandContext ctx) {
        if (!Players.can(sender, "eldanior.command.title.grant")) {
            Players.send(sender, Message.raw("Erreur : Pas de permission."));
            return;
        }

        String targetName = this.playerArg.get(ctx);
        String titleId = this.titleIdArg.get(ctx);

        // « id » ou « id:rang » (titres a rangs, refonte du 2026-12-20) ; sans rang = rang le plus haut
        String rawId = titleId.toLowerCase();
        int wantRank = Integer.MAX_VALUE;
        int colon = rawId.indexOf(':');
        if (colon > 0) {
            try { wantRank = Integer.parseInt(rawId.substring(colon + 1)); } catch (NumberFormatException ignored) { }
            rawId = rawId.substring(0, colon);
        }
        TitleModel title = TitleManager.get(rawId);
        if (title == null) {
            Players.send(sender, Message.raw("Erreur : Titre '" + titleId + "' inconnu (voir docs/titres.md)."));
            return;
        }
        final int rank = Math.max(1, Math.min(title.maxRank(), wantRank));

        PlayerRef targetRef = Universe.get().getPlayerByUsername(targetName, NameMatching.EXACT_IGNORE_CASE);
        if (targetRef == null) {
            Players.send(sender, Message.raw("Erreur : Joueur '" + targetName + "' introuvable."));
            return;
        }

        try {
            UUID targetUUID = Players.uuid(targetRef);

            PlayerRef targetPlayer = Universe.get().getPlayer(targetUUID);
            if (targetPlayer == null) {
                Players.send(sender, Message.raw("Erreur : Le joueur doit etre connecte."));
                return;
            }

            var ref = targetPlayer.getReference();
            if (ref == null) return;

            Store<EntityStore> store = ref.getStore();
            ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
            PlayerLevelData data = store.getComponent(ref, type);

            if (data == null) data = new PlayerLevelData();

            data.setTitleRank(title.getId(), rank);
            store.putComponent(ref, type, data);

            Players.send(sender, Message.raw("Succes : Titre " + title.getDisplayName(rank) + " (rang " + rank + ") accorde a " + targetName));
            targetPlayer.sendMessage(Message.raw("Nouveau titre : " + title.getDisplayName(rank)));

        } catch (Exception e) {
            EldaniorLogger.error("TitleTwoArgCommand", e);
        }
    }

    private void handleRemove(Player sender, CommandContext ctx) {
        if (!Players.can(sender, "eldanior.command.title.remove")) {
            Players.send(sender, Message.raw("Erreur : Pas de permission."));
            return;
        }

        String targetName = this.playerArg.get(ctx);
        String titleId = this.titleIdArg.get(ctx).toLowerCase();

        if (titleId.equals("novice")) {
            Players.send(sender, Message.raw("Erreur : Le titre 'novice' ne peut pas etre retire."));
            return;
        }

        PlayerRef targetRef = Universe.get().getPlayerByUsername(targetName, NameMatching.EXACT_IGNORE_CASE);
        if (targetRef == null) {
            Players.send(sender, Message.raw("Erreur : Joueur '" + targetName + "' introuvable."));
            return;
        }

        try {
            UUID targetUUID = Players.uuid(targetRef);

            PlayerRef targetPlayer = Universe.get().getPlayer(targetUUID);
            if (targetPlayer == null) {
                Players.send(sender, Message.raw("Erreur : Le joueur doit etre connecte."));
                return;
            }

            var ref = targetPlayer.getReference();
            if (ref == null) return;

            Store<EntityStore> store = ref.getStore();
            ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
            PlayerLevelData data = store.getComponent(ref, type);

            if (data == null) data = new PlayerLevelData();

            if (!data.getUnlockedTitles().contains(titleId)) {
                Players.send(sender, Message.raw("Erreur : " + targetName + " ne possede pas le titre '" + titleId + "'."));
                return;
            }

            data.removeTitle(titleId);
            store.putComponent(ref, type, data);

            Players.send(sender, Message.raw("Succes : Titre '" + titleId + "' retire a " + targetName));
            targetPlayer.sendMessage(Message.raw("Titre retire : " + titleId));

        } catch (Exception e) {
            EldaniorLogger.error("TitleTwoArgCommand", e);
        }
    }

    private void handleReset(Player sender, CommandContext ctx) {
        if (!Players.can(sender, "eldanior.command.title.reset")) {
            Players.send(sender, Message.raw("Erreur : Pas de permission."));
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
            if (targetPlayer == null) {
                Players.send(sender, Message.raw("Erreur : Le joueur doit etre connecte."));
                return;
            }

            var ref = targetPlayer.getReference();
            if (ref == null) return;

            Store<EntityStore> store = ref.getStore();
            ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
            PlayerLevelData data = store.getComponent(ref, type);

            if (data == null) data = new PlayerLevelData();

            data.resetTitles();
            store.putComponent(ref, type, data);

            Players.send(sender, Message.raw("Succes : Titres et kills de " + targetName + " reinitialises."));
            targetPlayer.sendMessage(Message.raw("Vos titres et statistiques de kills ont ete reinitialises."));

        } catch (Exception e) {
            EldaniorLogger.error("TitleTwoArgCommand", e);
        }
    }

}