package com.eldanior.system.gui;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;

/**
 * /es inventaire (2026-11-29) : choisir ce qu'ouvre la touche d'inventaire, le menu systeme (par defaut) ou l'inventaire du
 * jeu. Choix retenu entre les sessions (gui.InventoryKey). Reservee aux admins depuis le 2026-12-03 : sans /es system, la
 * touche d'inventaire est le seul chemin vers le menu pour un joueur.
 */
public class InventaireCommand extends AbstractAsyncCommand {

    public InventaireCommand() {
        super("inventaire", "Touche d'inventaire : menu systeme ou inventaire du jeu (bascule)");
        // 2026-12-03 : reservee aux admins (permission generee). Les joueurs passent par la touche F sur un joueur, le menu
        // (touche d'inventaire) et sa cloche (NotificationsTab, qui appelle les methodes statiques de cette commande).
    }

    @Nonnull
    @Override
    public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
        Ref<EntityStore> ref = ctx.senderAsPlayerRef();
        if (ref == null || !ref.isValid()) return CompletableFuture.completedFuture(null);
        Store<EntityStore> store = ref.getStore();
        World world = store.getExternalData().getWorld();
        if (world == null) return CompletableFuture.completedFuture(null);
        return CompletableFuture.runAsync(() -> {
            PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
            if (pr == null) return;
            boolean nat = InventoryKey.toggleNative(pr.getUuid());
            pr.sendMessage(Message.raw(nat
                    ? "La touche d'inventaire ouvre maintenant l'inventaire du jeu. Retour au menu : /es inventaire."
                    : "La touche d'inventaire ouvre maintenant le menu système (bouton « Inventaire » pour celui du jeu).")
                    .color("#e8b34f"));
        }, world);
    }
}
