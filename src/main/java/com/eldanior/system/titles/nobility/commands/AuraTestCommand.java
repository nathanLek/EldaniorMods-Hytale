package com.eldanior.system.titles.nobility.commands;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Effects.EffectsManager;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.titles.nobility.systems.RuneAuraSystem;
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
import java.util.function.BiConsumer;

/**
 * /es aura (admin, 2026-11-29) : essai de l'aura de dignite sans la rune ni changer de rang.
 *   /es aura dignite &lt;n>  : fixe sa propre dignite (5 Chevalier, 15 Baron, 30 Comte, 50 Duc, 75 Marquis, 100 Roi, 1000 Dragon)
 *   /es aura basculer     : allume ou eteint l'aura (comme la rune ; consomme toujours 5 mana/s)
 */
public final class AuraTestCommand extends AbstractCommandCollection {

    public AuraTestCommand() {
        super("aura", "Aura de dignite (admin, essai) : dignite <n>, basculer");
        this.addSubCommand(new Dignite());
        this.addSubCommand(new Basculer());
    }

    private static void onSelf(CommandContext ctx, BiConsumer<PlayerRef, Ref<EntityStore>> action) {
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
                action.accept(pr, ref);
            } catch (Exception e) {
                EldaniorLogger.error("[Aura] commande d'essai", e);
            }
        });
    }

    private static final class Dignite extends AbstractAsyncCommand {
        private final RequiredArg<Integer> valueArg;

        Dignite() {
            super("dignite", "Fixe sa dignite (5, 15, 30, 50, 75, 100, 1000)");
            valueArg = withRequiredArg("valeur", "Dignite", ArgTypes.INTEGER);
        }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            int v = Math.max(0, valueArg.get(ctx));
            onSelf(ctx, (pr, ref) -> {
                PlayerLevelData data = ref.getStore().getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
                if (data == null) return;
                data.setDignity(v);
                pr.sendMessage(Message.raw("Dignité fixée à " + v + " : " + RuneAuraSystem.getAuraName(v)
                        + ". Un PNJ (palier -1) plie de " + (tier(v) + 1) + " degré(s) au cœur de l'aura."));
            });
            return CompletableFuture.completedFuture(null);
        }

        private static int tier(int d) {
            if (d >= 1000) return 6;
            if (d >= 100) return 5;
            if (d >= 75) return 4;
            if (d >= 50) return 3;
            if (d >= 30) return 2;
            if (d >= 15) return 1;
            return d >= 5 ? 0 : -1;
        }
    }

    private static final class Basculer extends AbstractAsyncCommand {
        Basculer() { super("basculer", "Allume ou eteint l'aura de dignite"); }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            onSelf(ctx, (pr, ref) -> EffectsManager.applyEffect(ref, "Ability_Aura_Toggle", ref.getStore()));
            return CompletableFuture.completedFuture(null);
        }
    }
}
