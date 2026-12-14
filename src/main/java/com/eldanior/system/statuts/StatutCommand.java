package com.eldanior.system.statuts;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * /es statut (admin, 2026-11-29) : essai des effets de statut en attendant leurs sources (objets, runes, monstres, boss).
 *   /es statut donner &lt;id> [--secondes N] [--cumuls N] [--joueur nom]
 *   /es statut retirer &lt;id|tout> [--joueur nom]
 *   /es statut liste [--joueur nom]
 */
public final class StatutCommand extends AbstractCommandCollection {

    public StatutCommand() {
        super("statut", "Effets de statut (admin) : donner, retirer, liste");
        this.addSubCommand(new Donner());
        this.addSubCommand(new Retirer());
        this.addSubCommand(new Liste());
    }

    /** Lance l'action sur le joueur vise (soi-meme par defaut), dans le thread de son monde. */
    private static void onTarget(CommandContext ctx, String name, BiConsumer<PlayerRef, Ref<EntityStore>> action) {
        Ref<EntityStore> self = ctx.senderAsPlayerRef();
        if (self == null || !self.isValid()) return;
        Store<EntityStore> selfStore = self.getStore();
        World selfWorld = selfStore.getExternalData().getWorld();
        if (selfWorld == null) return;
        selfWorld.execute(() -> {
            PlayerRef sender = selfStore.getComponent(self, PlayerRef.getComponentType());
            if (sender == null) return;
            if (!sender.hasPermission(EldaniorLogger.ADMIN_PERMISSION)) { sender.sendMessage(Message.raw("Permission refusée.")); return; }
            PlayerRef target = name == null || name.isBlank() ? sender : Universe.get().getPlayerByUsername(name, NameMatching.EXACT_IGNORE_CASE);
            Ref<EntityStore> ref = target != null ? target.getReference() : null;
            if (ref == null || !ref.isValid()) { sender.sendMessage(Message.raw("Joueur introuvable ou hors ligne.")); return; }
            World w = ref.getStore().getExternalData().getWorld();
            Runnable run = () -> {
                try { if (ref.isValid()) action.accept(sender, ref); }
                catch (Exception e) { EldaniorLogger.error("[Statuts] commande", e); }
            };
            if (w == null || w == selfWorld) run.run(); else w.execute(run);
        });
    }

    private static String list() {
        StringBuilder sb = new StringBuilder();
        for (StatutType t : StatutType.values()) sb.append(sb.length() > 0 ? ", " : "").append(t.name().toLowerCase());
        return sb.toString();
    }

    private static final class Donner extends AbstractAsyncCommand {
        private final RequiredArg<String> idArg;
        private final OptionalArg<Integer> secArg, stackArg;
        private final OptionalArg<String> playerArg;

        Donner() {
            super("donner", "Pose un statut (durée par défaut si --secondes est absent)");
            idArg = withRequiredArg("id", "Statut (ex. faiblesse, peste, saignement)", ArgTypes.STRING);
            secArg = withOptionalArg("secondes", "Durée en secondes", ArgTypes.INTEGER);
            stackArg = withOptionalArg("cumuls", "Cumuls ajoutés", ArgTypes.INTEGER);
            playerArg = withOptionalArg("joueur", "Joueur visé (soi-même par défaut)", ArgTypes.STRING);
        }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            String id = idArg.get(ctx);
            Integer sec = secArg.get(ctx), st = stackArg.get(ctx);
            onTarget(ctx, playerArg.get(ctx), (sender, ref) -> {
                StatutType t = StatutType.parse(id);
                if (t == null) { sender.sendMessage(Message.raw("Statut inconnu. Liste : " + list())); return; }
                Statuts.Result r = Statuts.apply(ref, ref.getStore(), t, sec != null ? sec : 0, st != null ? st : 1, null);
                sender.sendMessage(Message.raw(t.def().nom + " : " + switch (r) {
                    case APPLIED -> "posé.";
                    case RESISTED -> "résisté (passif).";
                    case IMMUNE -> "immunisé (Résilience).";
                    case REFLECTED -> "renvoyé.";
                    case NOT_PLAYER -> "visuel seul (pas un joueur).";
                }));
            });
            return CompletableFuture.completedFuture(null);
        }
    }

    private static final class Retirer extends AbstractAsyncCommand {
        private final RequiredArg<String> idArg;
        private final OptionalArg<String> playerArg;

        Retirer() {
            super("retirer", "Retire un statut, ou tous (tout)");
            idArg = withRequiredArg("id", "Statut, ou tout", ArgTypes.STRING);
            playerArg = withOptionalArg("joueur", "Joueur visé (soi-même par défaut)", ArgTypes.STRING);
        }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            String id = idArg.get(ctx);
            onTarget(ctx, playerArg.get(ctx), (sender, ref) -> {
                if ("tout".equalsIgnoreCase(id) || "all".equalsIgnoreCase(id)) {
                    sender.sendMessage(Message.raw(Statuts.clear(ref, ref.getStore()) + " statut(s) retiré(s)."));
                    return;
                }
                StatutType t = StatutType.parse(id);
                if (t == null) { sender.sendMessage(Message.raw("Statut inconnu. Liste : " + list())); return; }
                sender.sendMessage(Message.raw(Statuts.remove(ref, ref.getStore(), t) ? t.def().nom + " retiré." : "Ce joueur ne l'a pas."));
            });
            return CompletableFuture.completedFuture(null);
        }
    }

    private static final class Liste extends AbstractAsyncCommand {
        private final OptionalArg<String> playerArg;

        Liste() {
            super("liste", "Statuts actifs d'un joueur");
            playerArg = withOptionalArg("joueur", "Joueur visé (soi-même par défaut)", ArgTypes.STRING);
        }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            onTarget(ctx, playerArg.get(ctx), (sender, ref) -> {
                PlayerLevelData data = ref.getStore().getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
                var actives = Statuts.actives(data);
                if (actives.isEmpty()) { sender.sendMessage(Message.raw("Aucun statut actif. Disponibles : " + list())); return; }
                StringBuilder sb = new StringBuilder("Statuts actifs :");
                for (Statuts.Active a : actives)
                    sb.append("\n - ").append(a.type().def().nom).append(a.stacks() > 1 ? " x" + a.stacks() : "")
                      .append(" (").append(Math.round(Statuts.remaining(data, a.type()))).append(" s)");
                sender.sendMessage(Message.raw(sb.toString()));
            });
            return CompletableFuture.completedFuture(null);
        }
    }
}
