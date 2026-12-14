package com.eldanior.system.guards;

import com.eldanior.system.ateliers.Etablis;
import com.eldanior.system.util.WorldBlockUtil;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.universe.world.World;

/**
 * Nettoyage des etablis poses automatiquement a cote des artisans (essai du 2026-12-07, ANNULE le 2026-12-09) :
 * decision de l'utilisateur, « je ne veux pas que l'etabli soit mis automatiquement avec le PNJ, c'est un bloc posable
 * seulement ». Un jar de cet essai a pu poser des etablis et garder leur case dans Post.bench : la ronde lente les retire
 * (une fois) puis oublie la case. Appeler dans le thread du monde.
 */
public final class ArtisanBenches {

    private ArtisanBenches() {}

    /** Retire l'etabli pose automatiquement par ce poste, s'il est encore la, puis oublie sa case. */
    public static void removeLegacy(GuardManager.Post p, World world) {
        if (p.bench == null) return;
        String[] s = p.bench.split(",");
        if (s.length == 3) {
            try {
                int x = Integer.parseInt(s[0].trim()), y = Integer.parseInt(s[1].trim()), z = Integer.parseInt(s[2].trim());
                BlockType t = WorldBlockUtil.getBlockType(world, x, y, z);
                if (t == null) return;                                                   // chunk pas charge : plus tard
                if (Etablis.of(t) != null && WorldBlockUtil.getFiller(world, x, y, z) == 0)
                    WorldBlockUtil.setBlock(world, x, y, z, "Empty");                    // le jeu retire aussi les cases annexes
            } catch (NumberFormatException ignored) {
                // case illisible : on l'oublie
            }
        }
        p.bench = null;
        GuardManager.saveLater();
    }
}
