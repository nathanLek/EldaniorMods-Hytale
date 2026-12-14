package com.eldanior.system.territory.hub;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.accueil.Intro;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.territory.ParcelData;
import com.eldanior.system.territory.systems.KingdomBarrierSystem;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * /es hub (admin, 2026-12-08) : info | spawn | barriere on|off | renvoyer &lt;joueur> | liberer &lt;joueur>
 * | lieu &lt;mine|foret|arene>[:rayon] | lieu oublier:&lt;lieu> (lieux du tutoriel, 2026-12-09).
 * La zone du Hub se pose avec la borne de territoire (type « Hub »).
 */
public final class HubCommand extends AbstractCommandCollection {

    public HubCommand() {
        super("hub", "Hub de la première connexion (admin) : info, spawn, barriere, renvoyer, liberer, lieu");
        addSubCommand(new Sub("info", "État du Hub", null, (pr, c) -> info(pr, c.store)));
        addSubCommand(new Sub("spawn", "Ici, dans la direction de votre regard : spawn du Hub (et arrivée de l'accueil)", null, (pr, c) -> {
            if (!Intro.setPoint(c.ref, c.store)) { pr.sendMessage(Message.raw("Impossible de lire votre position.")); return; }
            ParcelData hub = Hub.zone();
            World w = c.store.getExternalData().getWorld();
            String warn = hub == null ? " Attention : aucun Hub n'existe encore (borne de territoire, type Hub)."
                    : !Hub.inside(hub, w.getName(), c.position()) ? " Attention : ce point est HORS du Hub « " + hub.getName() + " »." : "";
            pr.sendMessage(Message.raw("Spawn du Hub : " + Intro.describePoint() + ". Les nouveaux joueurs y arrivent après le film des runes."
                    + " Placez le Guide à côté (/es garde poser tutoriel)." + warn));
        }));
        addSubCommand(new Sub("barriere", "on : mur du royaume autour du Hub ; off : le retirer", "etat", (pr, c) -> {
            ParcelData hub = Hub.zone();
            if (hub == null) { pr.sendMessage(Message.raw("Aucun Hub : posez une borne de territoire de type Hub.")); return; }
            String s = c.arg.toLowerCase();
            if (!s.equals("on") && !s.equals("off")) { pr.sendMessage(Message.raw("Usage : /es hub barriere on|off")); return; }
            KingdomBarrierSystem.setEnabled(hub.getId(), s.equals("on"));
            pr.sendMessage(Message.raw(s.equals("on")
                    ? "Mur activé autour du Hub : il se construit au fur et à mesure autour des joueurs qui approchent du bord."
                    : "Mur désactivé : il est retiré au passage des joueurs près du bord."));
        }));
        addSubCommand(new Sub("lieu", "Lieu du tutoriel centré sur vous : mine, foret ou arene (« mine:20 » = rayon 20) ; « oublier:mine » le retire",
                "lieu", (pr, c) -> {
            String a = c.arg.toLowerCase(java.util.Locale.ROOT);
            boolean forget = a.startsWith("oublier:");
            if (forget) a = a.substring(8);
            double radius = Hub.DEFAULT_RADIUS;
            int cut = a.indexOf(':');
            if (cut > 0) {
                try { radius = Math.max(3, Math.min(64, Double.parseDouble(a.substring(cut + 1)))); } catch (NumberFormatException ignored) { }
                a = a.substring(0, cut);
            }
            Hub.Lieu l = Hub.Lieu.of(a);
            if (l == null) { pr.sendMessage(Message.raw("Usage : /es hub lieu mine|foret|arene[:rayon]  ou  /es hub lieu oublier:mine")); return; }
            if (forget) {
                pr.sendMessage(Message.raw(Hub.clearPlace(l) ? "Lieu « " + l.label + " » retiré : l'étape du tutoriel le compte comme visité."
                        : "Le lieu « " + l.label + " » n'était pas posé."));
                return;
            }
            if (!Hub.setPlace(l, radius, c.ref, c.store)) { pr.sendMessage(Message.raw("Impossible de lire votre position.")); return; }
            ParcelData hub = Hub.zone();
            World w = c.store.getExternalData().getWorld();
            String warn = hub != null && !Hub.inside(hub, w.getName(), c.position()) ? " Attention : ce point est HORS du Hub." : "";
            pr.sendMessage(Message.raw("Lieu du tutoriel « " + l.label + " » : " + Hub.describePlace(l) + "." + warn));
        }));
        addSubCommand(new Sub("renvoyer", "Renvoie un joueur connecté au Hub (il devra reprendre le portail)", "joueur",
                (pr, c) -> setTarget(pr, c.arg, false)));
        addSubCommand(new Sub("liberer", "Libère un joueur du Hub sans passer par le portail", "joueur",
                (pr, c) -> setTarget(pr, c.arg, true)));
    }

    protected boolean canGeneratePermission() { return false; }

    // ==================== ACTIONS ====================

    private static void info(PlayerRef pr, Store<EntityStore> here) {
        ParcelData hub = Hub.zone();
        if (hub == null) {
            pr.sendMessage(Message.raw("Aucun Hub. Posez une borne de territoire et choisissez le type « Hub », puis /es hub spawn et /es hub barriere on."));
            return;
        }
        int confined = 0;
        var type = EldaniorSystem.get().getPlayerLevelDataType();
        for (PlayerRef p : Universe.get().getPlayers()) {
            try {
                Ref<EntityStore> r = p.getReference();
                if (r == null || !r.isValid() || r.getStore() != here) continue;   // monde de l'admin seulement (thread)
                PlayerLevelData d = r.getStore().getComponent(r, type);
                if (d != null && !d.isHubDone()) confined++;
            } catch (Exception ignored) {
                // fiche illisible : ignoree
            }
        }
        pr.sendMessage(Message.raw("Hub « " + hub.getName() + " » (" + hub.getWorld() + ", X " + hub.getMinX() + ".." + hub.getMaxX()
                + ", Z " + hub.getMinZ() + ".." + hub.getMaxZ() + ")"));
        pr.sendMessage(Message.raw("  Spawn : " + Intro.describePoint() + (Intro.hasPoint() ? "" : "  → /es hub spawn")));
        pr.sendMessage(Message.raw("  Sortie du portail : point d'apparition du monde (/spawn)"));
        pr.sendMessage(Message.raw("  Apparitions de monstres : " + HubWard.describe(hub) + " ; monstres présents retirés chaque seconde"));
        pr.sendMessage(Message.raw("  Mur : " + (KingdomBarrierSystem.isEnabled(hub.getId()) ? "activé" : "désactivé → /es hub barriere on")));
        pr.sendMessage(Message.raw("  Joueurs de ce monde encore liés au Hub : " + confined));
        pr.sendMessage(Message.raw("  Portail : un bloc « Portail du Hub » (catégorie Eldanior › Autres), le portail apparaît au-dessus."));
        for (Hub.Lieu l : Hub.Lieu.values())                                                    // tutoriel (2026-12-09)
            pr.sendMessage(Message.raw("  Lieu du tutoriel, " + l.label + " : " + Hub.describePlace(l) + (Hub.place(l) == null ? "  → /es hub lieu " + l.key : "")));
        pr.sendMessage(Message.raw("  Gardien du portail (fin du tutoriel) : " + (com.eldanior.system.quest.chapitres.TutorielHub.keeperPosted()
                ? "posté" : "aucun → /es garde poser commercant --type passeur, dans le Hub près du portail")));
    }

    /** freed = true : libere (HubDone) ; false : renvoye au spawn du Hub. Sur le thread du monde du joueur vise. */
    private static void setTarget(PlayerRef admin, String name, boolean freed) {
        PlayerRef target = Universe.get().getPlayerByUsername(name, NameMatching.EXACT_IGNORE_CASE);
        Ref<EntityStore> r = target != null ? target.getReference() : null;
        if (r == null || !r.isValid()) { admin.sendMessage(Message.raw("Joueur « " + name + " » introuvable (il doit être connecté).")); return; }
        if (!freed && (Hub.zone() == null || !Intro.hasPoint())) {
            admin.sendMessage(Message.raw("Le Hub n'est pas prêt (zone ou spawn manquant) : /es hub info."));
            return;
        }
        Store<EntityStore> store = r.getStore();
        World world = store.getExternalData().getWorld();
        world.execute(() -> {
            try {
                var type = EldaniorSystem.get().getPlayerLevelDataType();
                PlayerLevelData d = store.getComponent(r, type);
                if (d == null) return;
                d.setHubDone(freed);
                store.putComponent(r, type, d);
                if (freed) {
                    admin.sendMessage(Message.raw(target.getUsername() + " peut quitter le Hub librement."));
                    target.sendMessage(Message.raw("Un administrateur vous a libéré du Hub.").color("#7fd4ff"));
                } else {
                    Teleport tp = Hub.spawnTeleport(world);
                    if (tp != null) store.putComponent(r, Teleport.getComponentType(), tp);
                    admin.sendMessage(Message.raw(target.getUsername() + " est renvoyé au Hub."));
                    target.sendMessage(Message.raw("Un administrateur vous a renvoyé au Hub : traversez son portail pour en sortir.").color("#f2c45e"));
                }
            } catch (Exception e) {
                EldaniorLogger.error("[Hub] " + (freed ? "liberer" : "renvoyer"), e);
            }
        });
    }

    // ==================== SOUS-COMMANDE GENERIQUE ====================

    /** Contexte d'une sous-commande : l'admin, sa fiche et l'argument eventuel. Thread du monde de l'admin. */
    private record Ctx(Ref<EntityStore> ref, Store<EntityStore> store, String arg) {
        org.joml.Vector3d position() {
            var t = store.getComponent(ref, com.hypixel.hytale.server.core.modules.entity.component.TransformComponent.getComponentType());
            return t != null ? t.getPosition() : new org.joml.Vector3d();
        }
    }

    private static final class Sub extends AbstractAsyncCommand {
        private final RequiredArg<String> arg;
        private final BiConsumer<PlayerRef, Ctx> action;

        Sub(String name, String description, String argName, BiConsumer<PlayerRef, Ctx> action) {
            super(name, description);
            this.arg = argName != null ? this.withRequiredArg(argName, argName, ArgTypes.STRING) : null;
            this.action = action;
        }

        protected boolean canGeneratePermission() { return false; }

        @Nonnull
        @Override
        public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
            Ref<EntityStore> ref = ctx.senderAsPlayerRef();
            if (ref == null || !ref.isValid()) return CompletableFuture.completedFuture(null);
            Store<EntityStore> store = ref.getStore();
            World world = store.getExternalData().getWorld();
            if (world == null) return CompletableFuture.completedFuture(null);
            String value = arg != null ? arg.get(ctx) : null;
            world.execute(() -> {
                try {
                    PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
                    if (pr == null) return;
                    if (!pr.hasPermission(EldaniorLogger.ADMIN_PERMISSION)) { pr.sendMessage(Message.raw("Permission refusée.")); return; }
                    action.accept(pr, new Ctx(ref, store, value));
                } catch (Exception e) {
                    EldaniorLogger.error("[Hub] /es hub " + getName(), e);
                }
            });
            return CompletableFuture.completedFuture(null);
        }
    }
}
