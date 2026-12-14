package com.eldanior.system.guards;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.duel.DuelManager;
import com.eldanior.system.guild.GuildManager;
import com.eldanior.system.party.PartyManager;
import com.eldanior.system.trade.TradeManager;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * /es fictif (admin, 2026-11-30) : joueurs fictifs (FakePlayers) pour essayer le groupe, les notifications et l'Apercu.
 *   creer [--nom Pseudo] [--type guerrier|mage|archer|assassin] [--niveau 20..600] : un aventurier a pseudo de joueur
 *     apparait a cote de vous, fige a sa place (2026-12-01 : il ne suit plus), et rejoint votre groupe (cree s'il n'existe
 *     pas) ; touche F sur lui : menu d'interaction (social/PlayerMenuPage) ;
 *   inviter --quoi groupe|duel|echange|guilde : votre joueur fictif vous envoie cette demande (cloche du menu et du HUD) ;
 *     l'accepter ou la refuser l'efface seulement (c'est un PNJ) ;
 *   retirer : retire vos joueurs fictifs.
 */
public final class FictifCommand extends AbstractCommandCollection {

    public FictifCommand() {
        super("fictif", "Joueurs fictifs (admin) : creer|inviter|retirer");
        this.addSubCommand(new Create());
        this.addSubCommand(new Invite());
        this.addSubCommand(new Remove());
    }

    protected boolean canGeneratePermission() { return false; }

    /** Joueurs fictifs par createur. */
    private static final int MAX_FAKES = 4;

    private interface Action { void run(PlayerRef sender, World world, Vector3d pos, float yaw); }

    private static CompletableFuture<Void> onWorld(CommandContext ctx, Action action) {
        Ref<EntityStore> ref = ctx.senderAsPlayerRef();
        if (ref == null || !ref.isValid()) return CompletableFuture.completedFuture(null);
        Store<EntityStore> store = ref.getStore();
        World world = store.getExternalData().getWorld();
        if (world == null) return CompletableFuture.completedFuture(null);
        world.execute(() -> {
            try {
                PlayerRef sender = store.getComponent(ref, PlayerRef.getComponentType());
                if (sender == null) return;
                if (!sender.hasPermission(EldaniorLogger.ADMIN_PERMISSION)) { sender.sendMessage(Message.raw("Permission refusee.")); return; }
                TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
                if (t == null) return;
                action.run(sender, world, new Vector3d(t.getPosition()), t.getRotation().yaw());
            } catch (Exception e) {
                EldaniorLogger.error("FictifCommand", e);
            }
        });
        return CompletableFuture.completedFuture(null);
    }

    /** Joueurs fictifs crees par ce joueur (ou recrutes, ancien registre). */
    private static List<GuardManager.Post> mine(UUID owner) {
        return GuardManager.getPosts().stream().filter(p -> FakePlayers.isFakePost(p) && owner.equals(FakePlayers.creator(p))).toList();
    }

    private static final class Create extends AbstractAsyncCommand {
        private final OptionalArg<String> nameArg, typeArg;
        private final OptionalArg<Integer> levelArg;

        Create() {
            super("creer", "Cree un joueur fictif a cote de vous, dans votre groupe");
            this.nameArg = this.withOptionalArg("nom", "Pseudo (sinon au hasard)", ArgTypes.STRING);
            this.typeArg = this.withOptionalArg("type", "guerrier|mage|archer|assassin", ArgTypes.STRING);
            this.levelArg = this.withOptionalArg("niveau", "20 a 600", ArgTypes.INTEGER);
        }

        protected boolean canGeneratePermission() { return false; }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            String name = nameArg.get(ctx), typeName = typeArg.get(ctx);
            Integer level = levelArg.get(ctx);
            return onWorld(ctx, (sender, world, pos, yaw) -> {
                UUID me = sender.getUuid();
                AdventurerType type = AdventurerType.fromArg(typeName);
                if (typeName != null && type == null) { sender.sendMessage(Message.raw("Type inconnu : " + typeName + " (guerrier, mage, archer, assassin)")); return; }
                if (mine(me).size() >= MAX_FAKES) {
                    sender.sendMessage(Message.raw("Vous avez deja " + MAX_FAKES + " joueurs fictifs : /es fictif retirer d'abord."));
                    return;
                }
                if (PartyManager.getParty(me) == null) PartyManager.createParty(me, sender.getUsername());
                // 2,5 blocs devant le createur, tourne vers lui (yaw + 180°, radians)
                double fx = com.hypixel.hytale.server.core.modules.physics.util.PhysicsMath.headingX(yaw);
                double fz = com.hypixel.hytale.server.core.modules.physics.util.PhysicsMath.headingZ(yaw);
                GuardManager.Post p = GuardManager.place(GuardType.AVENTURIER, world, new Vector3d(pos).add(fx * 2.5, 0, fz * 2.5),
                        yaw + (float) Math.PI, type, null, level != null ? level : 0, null, null, null, null);
                String pseudo = name != null && !name.isBlank() ? name.trim() : FakePlayers.freePseudo(p.getSkinSeed());
                FakePlayers.register(p, pseudo, me);
                GuardManager.saveLater();
                sender.sendMessage(Message.raw("Joueur fictif « " + pseudo + " » (niveau " + p.level + ", "
                        + AdventurerType.of(p.getSkinSeed()).getLabel() + ") : il reste fige a sa place et rejoint votre groupe. "
                        + "Touche F en le regardant : menu d'interaction ; /es fictif inviter --quoi groupe|duel|echange|guilde : "
                        + "il vous envoie une demande.").color("#e8b34f"));
            });
        }
    }

    private static final class Invite extends AbstractAsyncCommand {
        private final OptionalArg<String> whatArg;

        Invite() {
            super("inviter", "Votre joueur fictif vous envoie une demande (notifications)");
            this.whatArg = this.withOptionalArg("quoi", "groupe|duel|echange|guilde (defaut : duel)", ArgTypes.STRING);
        }

        protected boolean canGeneratePermission() { return false; }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            String what = whatArg.get(ctx) != null ? whatArg.get(ctx).toLowerCase() : "duel";
            return onWorld(ctx, (sender, world, pos, yaw) -> {
                UUID me = sender.getUuid();
                List<GuardManager.Post> fakes = mine(me);
                GuardManager.Post p = fakes.isEmpty() ? null : fakes.get(0);
                if (p == null || p.guard == null) { sender.sendMessage(Message.raw("Aucun joueur fictif : /es fictif creer.")); return; }
                UUID npc = p.guard;
                String who = FakePlayers.pseudo(p);
                boolean ok = switch (what) {
                    case "groupe" -> { PartyManager.sendInvite(me, npc); yield true; }
                    case "guilde" -> { GuildManager.sendInvite(me, npc); yield true; }
                    case "echange" -> TradeManager.sendInvite(npc, me);
                    case "duel" -> DuelManager.sendChallenge(npc, me);
                    default -> false;
                };
                sender.sendMessage(Message.raw(ok ? who + " vous envoie une demande (" + what + ") : ouvrez la cloche du menu."
                        : "Demande impossible (" + what + ") : groupe, duel, echange ou guilde ; une demande est peut-etre deja en attente.")
                        .color(ok ? "#4cd964" : "#e0a050"));
            });
        }
    }

    private static final class Remove extends AbstractAsyncCommand {
        Remove() { super("retirer", "Retire vos joueurs fictifs"); }

        protected boolean canGeneratePermission() { return false; }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            return onWorld(ctx, (sender, world, pos, yaw) -> {
                List<GuardManager.Post> fakes = mine(sender.getUuid());
                for (GuardManager.Post p : fakes) {
                    AdventurerSystem.dismiss(p);
                    FakePlayers.forget(p.getId());
                    GuardManager.removeById(p.getId(), world);
                }
                sender.sendMessage(Message.raw(fakes.isEmpty() ? "Aucun joueur fictif." : fakes.size() + " joueur(s) fictif(s) retire(s)."));
            });
        }
    }
}
