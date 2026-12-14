package com.eldanior.system.social.plaque;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * /es plaque (admin, 2026-12-07) : reglages en jeu de la plaque de nom 3D, sans reconstruire le mod.
 *   on | off            : plaques allumees, ou nom du jeu (texte blanc) a la place
 *   hauteur &lt;blocs>     : monte (ou baisse, valeur negative) toutes les plaques
 *   taille &lt;x>          : agrandit ou reduit toutes les plaques (0,3 a 3 ; 1 = normal)
 */
public final class PlaqueCommand extends AbstractCommandCollection {

    public PlaqueCommand() {
        super("plaque", "Plaque de nom 3D (admin, essai) : on, off, hauteur <blocs>, taille <x>");
        this.addSubCommand(new Toggle("on", true));
        this.addSubCommand(new Toggle("off", false));
        this.addSubCommand(new Hauteur());
        this.addSubCommand(new Taille());
    }

    private static void asAdmin(CommandContext ctx, Consumer<PlayerRef> action) {
        Ref<EntityStore> ref = ctx.senderAsPlayerRef();
        if (ref == null || !ref.isValid()) return;
        Store<EntityStore> store = ref.getStore();
        World world = store.getExternalData().getWorld();
        if (world == null) return;
        world.execute(() -> {
            try {
                PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
                if (pr == null) return;
                if (!pr.hasPermission(EldaniorLogger.ADMIN_PERMISSION)) { pr.sendMessage(Message.raw("Permission refusée.")); return; }
                action.accept(pr);
            } catch (Exception e) {
                EldaniorLogger.error("[Plaque] commande", e);
            }
        });
    }

    private static final class Toggle extends AbstractAsyncCommand {
        private final boolean on;

        Toggle(String name, boolean on) {
            super(name, on ? "Allume les plaques de nom 3D" : "Eteint les plaques (nom du jeu a la place)");
            this.on = on;
        }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            asAdmin(ctx, pr -> {
                PlaqueNom.setEnabled(on);
                pr.sendMessage(Message.raw(on ? "Plaques de nom 3D allumées (quelques secondes pour apparaître)."
                        : "Plaques de nom 3D éteintes : nom du jeu à la place."));
            });
            return CompletableFuture.completedFuture(null);
        }
    }

    private static final class Hauteur extends AbstractAsyncCommand {
        private final RequiredArg<Double> arg;

        Hauteur() {
            super("hauteur", "Monte ou baisse toutes les plaques (en blocs, ex. 0.3 ou -0.2)");
            arg = withRequiredArg("blocs", "Blocs ajoutes a la hauteur", ArgTypes.DOUBLE);
        }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            float v = (float) Math.max(-3, Math.min(3, arg.get(ctx)));
            asAdmin(ctx, pr -> {
                PlaqueNom.setLift(v);
                pr.sendMessage(Message.raw("Plaques décalées de " + v + " bloc(s)."));
            });
            return CompletableFuture.completedFuture(null);
        }
    }

    private static final class Taille extends AbstractAsyncCommand {
        private final RequiredArg<Double> arg;

        Taille() {
            super("taille", "Taille de toutes les plaques (0.3 a 3, 1 = normal)");
            arg = withRequiredArg("x", "Facteur de taille", ArgTypes.DOUBLE);
        }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            float v = (float) (double) arg.get(ctx);
            asAdmin(ctx, pr -> {
                PlaqueNom.setScale(v);
                pr.sendMessage(Message.raw("Taille des plaques : " + v + " (refaites dans quelques secondes)."));
            });
            return CompletableFuture.completedFuture(null);
        }
    }
}
