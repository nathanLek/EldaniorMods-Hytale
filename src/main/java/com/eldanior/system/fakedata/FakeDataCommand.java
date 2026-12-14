package com.eldanior.system.fakedata;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;

/**
 * /es fakedata [--joueur Pseudo] (admin, 2026-12-02) : active ou retire les fausses donnees de profil ({@link FakeData}) sur
 * vous (ou sur un joueur connecte), pour essayer l'interface. Une seconde fois : le vrai profil revient.
 */
public final class FakeDataCommand extends AbstractAsyncCommand {

    private final OptionalArg<String> playerArg;

    public FakeDataCommand() {
        super("fakedata", "Remplit votre profil de fausses donnees pour essayer l'interface (une 2e fois : retire)");
        this.playerArg = this.withOptionalArg("joueur", "Joueur connecte (defaut : vous)", ArgTypes.STRING);
    }

    protected boolean canGeneratePermission() { return false; }

    @Nonnull
    @Override
    public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
        Ref<EntityStore> senderRef = ctx.senderAsPlayerRef();
        if (senderRef == null || !senderRef.isValid()) return CompletableFuture.completedFuture(null);
        Store<EntityStore> senderStore = senderRef.getStore();
        World senderWorld = senderStore.getExternalData().getWorld();
        if (senderWorld == null) return CompletableFuture.completedFuture(null);
        String targetName = playerArg.get(ctx);
        senderWorld.execute(() -> {
            PlayerRef sender = senderStore.getComponent(senderRef, PlayerRef.getComponentType());
            if (sender == null) return;
            if (!sender.hasPermission(EldaniorLogger.ADMIN_PERMISSION)) { sender.sendMessage(Message.raw("Permission refusee.")); return; }
            PlayerRef target = sender;
            if (targetName != null && !targetName.isBlank()) {
                target = Universe.get().getPlayers().stream()
                        .filter(p -> p.getUsername().equalsIgnoreCase(targetName.trim())).findFirst().orElse(null);
                if (target == null) { sender.sendMessage(Message.raw("Joueur introuvable (il doit etre connecte) : " + targetName)); return; }
            }
            Ref<EntityStore> ref = target.getReference();
            if (ref == null || !ref.isValid()) { sender.sendMessage(Message.raw("Le joueur n'est pas dans un monde.")); return; }
            Store<EntityStore> store = ref.getStore();
            World world = store.getExternalData().getWorld();
            PlayerRef t = target;
            Runnable run = () -> {
                try {
                    String msg = FakeData.toggle(ref, store, t);
                    sender.sendMessage(Message.raw((t == sender ? "" : t.getUsername() + " : ") + msg).color("#e8b34f"));
                    if (t != sender) t.sendMessage(Message.raw(msg).color("#e8b34f"));
                } catch (Exception e) {
                    EldaniorLogger.error("FakeDataCommand", e);
                    sender.sendMessage(Message.raw("Erreur (voir le journal du serveur) : " + e).color("#ff9a8f"));
                }
            };
            if (world == senderWorld) run.run(); else world.execute(run);
        });
        return CompletableFuture.completedFuture(null);
    }
}
