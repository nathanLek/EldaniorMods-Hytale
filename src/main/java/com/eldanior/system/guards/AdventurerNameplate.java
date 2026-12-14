package com.eldanior.system.guards;

import com.eldanior.system.guild.Guild;
import com.eldanior.system.guild.GuildManager;
import com.eldanior.system.social.plaque.PlaqueNom;
import com.eldanior.system.config.configs.Rarity;
import com.eldanior.system.gui.tabs.ProfilTab;
import com.eldanior.system.titles.nobility.PlayerNameplateSystem;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * TEST du 2026-12-07 (demande de l'utilisateur) : les aventuriers portent la meme plaque de nom 3D que les joueurs
 * (social/plaque/PlaqueNom), pour voir le rendu sans autre joueur : embleme de leur type (+ ecu noble), « [Guilde] Prenom »,
 * puis le titre « &lt;Aventurier [rang]> » (couleur du rang). Ils n'ont ni guilde ni noblesse : ces deux-la sont tires de la
 * graine du poste (toujours les memes pour un poste), avec des cas sans guilde et roturiers pour voir les variantes.
 * Mettre TEST a false pour revenir a « Prenom - Aventurier [C] ».
 */
final class AdventurerNameplate {

    static final boolean TEST = true;

    /** Guildes de secours quand le serveur n'en a aucune. */
    private static final String[] GUILDS = {"Lames d'Argent", "Ordre du Griffon", "Compagnie du Lys", "Les Veilleurs"};

    private AdventurerNameplate() {}

    /** Plaque 3D sur ce PNJ (le nom du jeu est alors vide). */
    static boolean applies(GuardManager.Post p) {
        return TEST && p.type == GuardType.AVENTURIER && PlaqueNom.enabled();
    }

    /** Tirages du poste : guilde ? titre ? noble ? ; graine decalee pour ne pas suivre le type ni le prenom. */
    private static Random rng(GuardManager.Post p) {
        return new Random(p.skinSeed * 0x9E3779B97F4A7C15L + 0x4E414D45L);
    }

    static PlaqueNom.Spec spec(GuardManager.Post p) {
        Random r = rng(p);
        boolean guild = r.nextInt(100) < 60;
        r.nextInt(100);                                                          // ancien tirage du titre : memes guildes et nobles
        boolean noble = r.nextInt(100) < 35;
        String pseudo = FakePlayers.pseudo(p);
        String name = pseudo != null ? pseudo
                : p.family != null ? GuardManager.givenName(p) + " " + p.family : GuardManager.givenName(p);
        List<PlaqueNom.Seg> line = PlaqueNom.nameLine(name, guild ? guildName(r) : null);
        String rank = ProfilTab.getAdventureRank(p.level);                     // titre : « <Aventurier [C]> » (2026-12-08)
        List<PlaqueNom.Seg> title = PlaqueNom.titleLine("Aventurier [" + rank + "]", rankColor(rank));
        List<String> emblems = new ArrayList<>();
        emblems.add(base(AdventurerType.of(p.skinSeed)));
        if (noble) emblems.add("Noble");
        return new PlaqueNom.Spec(line, title, emblems);
    }

    /** Pose ou retire la plaque du PNJ de ce poste (fil du monde, hors d'un tick de systeme). */
    static void show(GuardManager.Post p, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerNameplateSystem.clearOldEmblems(ref, store);                       // particules du 1er essai (invisibles)
        if (p.guard == null) return;
        PlaqueNom.show(ref, p.guard, applies(p) ? spec(p) : null, store);
    }

    private static String base(AdventurerType t) {
        return switch (t) {
            case GUERRIER -> "Guerrier";
            case MAGE -> "Mage";
            case ARCHER -> "Archer";
            case ASSASSIN -> "Assassin";
        };
    }

    private static String guildName(Random r) {
        List<String> names = new ArrayList<>();
        for (Guild g : GuildManager.getAll()) if (g.getName() != null && !g.getName().isBlank()) names.add(g.getName());
        names.sort(null);
        int k = r.nextInt(1 << 16);
        return names.isEmpty() ? GUILDS[k % GUILDS.length] : names.get(k % names.size());
    }

    /** Couleur du titre selon le rang d'aventurier : F-E commun, D rare, C epique, B unique, A legendaire, S divin. */
    private static Rarity rankColor(String rank) {
        return switch (rank) {
            case "S" -> Rarity.DIVINE;
            case "A" -> Rarity.LEGENDARY;
            case "B" -> Rarity.UNIQUE;
            case "C" -> Rarity.EPIC;
            case "D" -> Rarity.RARE;
            default -> Rarity.COMMON;
        };
    }
}
