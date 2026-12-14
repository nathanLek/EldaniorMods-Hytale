package com.eldanior.system.hologram;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.concurrent.CompletableFuture;
import com.eldanior.system.util.Players;

public final class HologramCommand extends AbstractAsyncCommand {

    // === PRESETS ===

    private static final String[] WELCOME_LINES = {
            "=== Bienvenue sur Eldanior ===",
            "",
            "Il fut un temps ou les Anciens Dragons regnaient",
            "sur ces terres. Leur chute donna naissance",
            "aux Royaumes des Hommes, aux Familles Nobles",
            "et aux Ordres Sacres qui forgent ce monde.",
            "",
            "Guerriers, Mages, Archers, Assassins, Marchands, Dragons ou meme Dieu",
            "Choisissez votre voie et ecrivez votre legende.",
            "",
            "Touche d'inventaire : le menu de votre aventure !"
    };

    private static final String[] CLASSES_LINES = {
            "=== La Pierre du Destin ===",
            "",
            "Depuis la nuit des temps, cette statue",
            "guide les ames vers leur veritable voie.",
            "",
            "On raconte que ceux qui posent la main",
            "sur la pierre voient leur avenir se reveler.",
            "",
            "Approchez-vous et interagissez avec la statue",
            "pour decouvrir la classe qui sommeille en vous."
    };

    private static final String[] GUILDE_LINES = {
            "=== Hall des Guildes ===",
            "",
            "Les guildes rassemblent les aventuriers",
            "sous une meme banniere.",
            "",
            "Creez votre guilde ou rejoignez-en une",
            "pour partager tresorerie et gloire.",
            "",
            "Maitre de guilde - Fonder ou rejoindre",
            "Touche F sur un joueur - Inviter",
            "Menu > Guilde pour gerer"
    };

    private static final String[] NOBLESSE_LINES = {
            "=== Palais Royal ===",
            "",
            "La hierarchie du Royaume :",
            "Roi > Marquis > Duc > Comte > Baron > Chevalier",
            "",
            "Les nobles gouvernent les territoires,",
            "collectent les impots et emettent des decrets.",
            "",
            "Gagnez en dignite pour gravir les echelons.",
            "Menu > Territoires"
    };

    private static final String[] EGLISE_LINES = {
            "=== Cathedrale Sacree ===",
            "",
            "L'Ordre Sacre veille sur les ames d'Eldanior.",
            "Pape > Cardinal > Archeveque > Pretre > Laique",
            "",
            "Accumulez la Foi pour monter en rang",
            "et debloquer les benedictions divines.",
            "",
            "Menu > Titres pour voir votre rang"
    };

    private static final String[] MARCHE_LINES = {
            "=== Place du Marche ===",
            "",
            "Achetez et vendez des objets entre joueurs.",
            "Le Marche Noir accueille les criminels PK.",
            "",
            "/es sell <prix> - Vendre l'objet en main",
            "Menu > Marche pour parcourir",
            "Menu > Marche Noir (PK uniquement)",
            "",
            "Différents PNJ Marchant existe dans le monde.",
            "afin d'assurer un commerce minimal pour les joueurs!",
            "",
            "Les Marchands ont acces aux système d'Echanges directs."
    };

    private static final String[] COMBAT_LINES = {
            "=== Arene de Combat ===",
            "",
            "Defiez d'autres aventuriers en duel !",
            "Le perdant cede 10% de son XP au vainqueur.",
            "",
            "Touche F sur un joueur - Defier en duel",
            "Cloche du menu - Accepter un defi",
            "",
            "Attention aux zones PvP : la mort y est reelle.",
            "Les criminels PK sont marques et traques."
    };

    private static final String[] QUETES_LINES = {
            "=== Panneau des Quetes ===",
            "",
            "Des missions vous attendent chaque jour.",
            "Completez-les pour gagner XP, Or et Titres.",
            "",
            "Quetes principales : suivez l'histoire d'Eldanior",
            "Quetes Secondaires : suivez différentes missions sur Eldanior",
            "Quetes journalieres : renouvellees chaque jour",
            "",
            "Menu > Quetes pour consulter",
            "Parlez aux PNJ pour decouvrir des missions."
    };

    private static final String[] COMPETENCES_LINES = {
            "=== Tour des Competences ===",
            "",
            "Apprenez des competences passives et actives",
            "en trouvant des Parchemins dans le monde.",
            "",
            "Passives : s'activent automatiquement au combat",
            "Actives : donnent un objet a utiliser",
            "",
            "Les competences evoluent en fonction de vous.",
            "Menu > Classes pour gerer"
    };

    private static final String[] DONJON_LINES = {
            "=== Portail de Donjon ===",
            "",
            "Au-dela de ce portail se cachent des creatures",
            "redoutables et des tresors inestimables.",
            "",
            "Formez un groupe avant d'entrer !",
            "Menu > Groupe",
            "",
            "Il existe 3 types de Donjons:",
            "- Donjon Naturel",
            "- Donjon Du Monde",
            "- Donjon Portail",
            "",
            "Les coffres decouverts contiennent des",
            "equipements, parchemins, artefacts et objets rares."
    };

    private final RequiredArg<String> actionArg;
    private final OptionalArg<String> paramArg;

    public HologramCommand() {
        super("hologram", "Gestion des hologrammes (OP)");
        this.actionArg = this.withRequiredArg("action", "create|delete|list", ArgTypes.STRING);
        this.paramArg = this.withOptionalArg("param", "texte ou id", ArgTypes.STRING);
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

        String action = this.actionArg.get(ctx);
        String param = this.paramArg.get(ctx);

        return CompletableFuture.runAsync(() -> {
            try {
                PlayerRef senderRef = store.getComponent(ref, PlayerRef.getComponentType());
                Player sender = store.getComponent(ref, Player.getComponentType());
                if (senderRef == null || sender == null) return;

                if (!senderRef.hasPermission(EldaniorLogger.ADMIN_PERMISSION)) {
                    senderRef.sendMessage(Message.raw("Permission refusee."));
                    return;
                }

                switch (action.toLowerCase()) {
                    case "create" -> handleCreate(sender, param);
                    case "delete", "remove" -> handleDelete(sender, param);
                    case "list" -> handleList(sender);
                    case "welcome" -> handlePresetMultiline(sender, WELCOME_LINES);
                    case "classes" -> handlePresetMultiline(sender, CLASSES_LINES);
                    case "guilde" -> handlePresetMultiline(sender, GUILDE_LINES);
                    case "noblesse" -> handlePresetMultiline(sender, NOBLESSE_LINES);
                    case "eglise" -> handlePresetMultiline(sender, EGLISE_LINES);
                    case "marche" -> handlePresetMultiline(sender, MARCHE_LINES);
                    case "combat" -> handlePresetMultiline(sender, COMBAT_LINES);
                    case "quetes" -> handlePresetMultiline(sender, QUETES_LINES);
                    case "competences" -> handlePresetMultiline(sender, COMPETENCES_LINES);
                    case "donjon" -> handlePresetMultiline(sender, DONJON_LINES);
                    case "arena" -> handleArenaHologram(sender);
                    default -> sendHelp(sender);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, world);
    }

    private void handleCreate(Player sender, String text) {
        if (text == null || text.isEmpty() || "_".equals(text)) {
            Players.send(sender, Message.raw("Usage: /es hologram create <texte> (utilisez _ pour les espaces)"));
            return;
        }
        // _ = espace, | = nouvelle ligne
        text = text.replace("_", " ").replace("|", "\n");

        var ref = sender.getReference();
        if (ref == null) return;
        var store = ref.getStore();

        var transform = store.getComponent(ref, TransformComponent.getComponentType());
        if (transform == null) {
            Players.send(sender, Message.raw("Position introuvable."));
            return;
        }

        double x = transform.getPosition().x;
        double y = transform.getPosition().y + 2.0;
        double z = transform.getPosition().z;

        String worldName = "default";
        try {
            PlayerRef pRef = store.getComponent(ref, PlayerRef.getComponentType());
            if (pRef != null) {
                var w = Universe.get().getWorld(pRef.getWorldUuid());
                if (w != null) worldName = w.getName();
            }
        } catch (Exception e) { /* default */ }

        HologramData data = HologramManager.create(text, x, y, z, worldName);
        HologramManager.spawnHologram(data);

        Players.send(sender, Message.raw("Hologramme cree ! ID: " + data.getId() + " | " + data.getLocationString()));
    }

    private void handlePresetMultiline(Player sender, String[] lines) {
        var ref = sender.getReference();
        if (ref == null) return;
        var store = ref.getStore();

        var transform = store.getComponent(ref, TransformComponent.getComponentType());
        if (transform == null) return;

        double x = transform.getPosition().x;
        double y = transform.getPosition().y + 2.0;
        double z = transform.getPosition().z;

        String worldName = "default";
        try {
            PlayerRef pRef = store.getComponent(ref, PlayerRef.getComponentType());
            if (pRef != null) {
                var w = Universe.get().getWorld(pRef.getWorldUuid());
                if (w != null) worldName = w.getName();
            }
        } catch (Exception e) { /* default */ }

        HologramData data = HologramManager.create(java.util.List.of(lines), x, y, z, worldName);
        HologramManager.spawnHologram(data);

        Players.send(sender, Message.raw("Hologramme cree ! ID: " + data.getId() + " (" + lines.length + " lignes)"));
    }

    private void handleDelete(Player sender, String id) {
        if (id == null || id.isEmpty() || "_".equals(id)) {
            Players.send(sender, Message.raw("Usage: /es hologram delete <id>"));
            return;
        }

        if (HologramManager.delete(id)) {
            Players.send(sender, Message.raw("Hologramme " + id + " supprime ! (restart pour despawn)"));
        } else {
            Players.send(sender, Message.raw("Hologramme introuvable: " + id));
        }
    }

    private void handleList(Player sender) {
        var all = HologramManager.getAll();
        if (all.isEmpty()) {
            Players.send(sender, Message.raw("Aucun hologramme."));
            return;
        }

        Players.send(sender, Message.raw("=== Hologrammes (" + all.size() + ") ==="));
        for (HologramData h : all) {
            Players.send(sender, Message.raw("" + h.getId() + " | " + h.getText() + " | " + h.getLocationString()));
        }
    }

    private void handleArenaHologram(Player sender) {
        // Trouver l'arene ou le joueur se trouve
        var ref = sender.getReference();
        if (ref == null) return;
        var transform = ref.getStore().getComponent(ref,
                com.hypixel.hytale.server.core.modules.entity.component.TransformComponent.getComponentType());
        if (transform == null) return;

        org.joml.Vector3d pos = transform.getPosition();
        String worldName = sender.getWorld().getName();

        com.eldanior.system.territory.ParcelData arena = com.eldanior.system.territory.ParcelManager.getParcelAt(
                worldName, pos.x, pos.y, pos.z);

        if (arena == null || arena.getType() != com.eldanior.system.territory.ParcelType.ARENA) {
            Players.send(sender, Message.raw("Vous devez etre dans une arene !"));
            return;
        }

        String holoId = DynamicHologramManager.createArenaHologram(
                arena.getId(), pos.x, pos.y + 2.0, pos.z, worldName);

        if (holoId != null) {
            Players.send(sender, Message.raw("Hologramme d'arene cree ! (" + holoId + ")"));
            Players.send(sender, Message.raw("Classement top 5 de " + arena.getName().replace('_', ' ')));
            Players.send(sender, Message.raw("Mise a jour automatique toutes les 60 secondes."));
        } else {
            Players.send(sender, Message.raw("Erreur lors de la creation de l'hologramme."));
        }
    }

    private void sendHelp(Player sender) {
        Players.send(sender, Message.raw("=== Hologrammes ==="));
        Players.send(sender, Message.raw("/es hologram create <texte> — Cree (_ = espace, | = ligne)"));
        Players.send(sender, Message.raw("/es hologram delete <id> — Supprime"));
        Players.send(sender, Message.raw("/es hologram list — Liste"));
        Players.send(sender, Message.raw("--- Presets ---"));
        Players.send(sender, Message.raw("/es hologram welcome — Bienvenue"));
        Players.send(sender, Message.raw("/es hologram classes — Maitre des Classes"));
        Players.send(sender, Message.raw("/es hologram guilde — Hall des Guildes"));
        Players.send(sender, Message.raw("/es hologram noblesse — Palais Royal"));
        Players.send(sender, Message.raw("/es hologram eglise — Cathedrale Sacree"));
        Players.send(sender, Message.raw("/es hologram marche — Place du Marche"));
        Players.send(sender, Message.raw("/es hologram combat — Arene de Combat"));
        Players.send(sender, Message.raw("/es hologram quetes — Panneau des Quetes"));
        Players.send(sender, Message.raw("/es hologram competences — Tour des Competences"));
        Players.send(sender, Message.raw("/es hologram famille — Manoir des Familles"));
        Players.send(sender, Message.raw("/es hologram donjon — Portail de Donjon"));
    }
}
