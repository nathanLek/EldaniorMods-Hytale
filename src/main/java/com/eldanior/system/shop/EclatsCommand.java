package com.eldanior.system.shop;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;

/**
 * /es eclats (admin et console, 2026-12-03) : monnaie de la Boutique (voir {@link Eclats}).
 *   /es eclats donner &lt;joueur&gt; &lt;nombre&gt; [--raison mot]   (a lancer par la boutique en ligne apres un paiement)
 *   /es eclats retirer &lt;joueur&gt; &lt;nombre&gt; [--raison mot]
 *   /es eclats voir &lt;joueur&gt;
 * Fonctionne depuis la console du serveur (pas besoin d'etre en jeu). Permission generee : admins / OP seulement.
 */
public final class EclatsCommand extends AbstractCommandCollection {

    public EclatsCommand() {
        super("eclats", "Éclats de la Boutique (admin, console) : donner, retirer, voir");
        this.addSubCommand(new Change("donner", "Crédite des Éclats (après un paiement sur la boutique en ligne)", 1));
        this.addSubCommand(new Change("retirer", "Retire des Éclats (remboursement, erreur)", -1));
        this.addSubCommand(new Voir());
    }

    private static String by(CommandContext ctx) {
        return ctx.isPlayer() ? ctx.sender().getUsername() : "console";
    }

    private static final class Change extends AbstractAsyncCommand {
        private final int sign;
        private final RequiredArg<String> playerArg;
        private final RequiredArg<Integer> amountArg;
        private final OptionalArg<String> reasonArg;

        Change(String name, String desc, int sign) {
            super(name, desc);
            this.sign = sign;
            playerArg = withRequiredArg("joueur", "Pseudo du joueur", ArgTypes.STRING);
            amountArg = withRequiredArg("nombre", "Nombre d'Éclats", ArgTypes.INTEGER);
            reasonArg = withOptionalArg("raison", "Raison notée au journal (un mot, ex. commande-1234)", ArgTypes.STRING);
        }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            String name = playerArg.get(ctx);
            int n = amountArg.get(ctx);
            if (n <= 0) {
                ctx.sendMessage(Message.raw("Le nombre doit être positif."));
                return CompletableFuture.completedFuture(null);
            }
            String reason = reasonArg.get(ctx);
            Eclats.Result r = Eclats.change(name, (long) sign * n, by(ctx),
                    reason != null ? reason : sign > 0 ? "crédit" : "retrait");
            if (!r.ok()) ctx.sendMessage(Message.raw("Éclats : " + r.error()));
            else ctx.sendMessage(Message.raw("Éclats : " + (sign > 0 ? "+" : "-") + n + " pour " + r.player() + " · solde "
                    + r.balance() + (r.waiting() ? " (hors ligne et inconnu : en attente sous ce pseudo)" : "")));
            return CompletableFuture.completedFuture(null);
        }
    }

    private static final class Voir extends AbstractAsyncCommand {
        private final RequiredArg<String> playerArg;

        Voir() {
            super("voir", "Solde d'Éclats d'un joueur");
            playerArg = withRequiredArg("joueur", "Pseudo du joueur", ArgTypes.STRING);
        }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            Eclats.Result r = Eclats.peek(playerArg.get(ctx));
            ctx.sendMessage(Message.raw(r.ok() ? "Éclats de " + r.player() + " : " + r.balance() + (r.waiting() ? " (en attente)" : "")
                    : "Éclats : " + r.error()));
            return CompletableFuture.completedFuture(null);
        }
    }
}
