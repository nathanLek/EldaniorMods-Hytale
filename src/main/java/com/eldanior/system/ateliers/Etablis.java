package com.eldanior.system.ateliers;

import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.Metier;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Etablis dedies (2026-12-07) : un bloc par atelier, Eldanior_Etabli_&lt;Atelier> (scripts/ateliers/gen_etablis.py).
 * Decisions de l'utilisateur : on ne travaille a un etabli qu'avec la competence du metier (un des metiers a parchemin de
 * ses onglets, ou Artisanat) ; sans elle, on parle a l'artisan, qui fabrique pour soi (avec son cout). L'etabli est un bloc
 * que le joueur achete a l'artisan et pose lui-meme, jamais pose automatiquement a cote du PNJ (2026-12-09).
 * Les etablis du jeu (vanilla) sont bloques : Leveling/systems/CraftingRestrictionSystem.
 */
public final class Etablis {

    public static final String PREFIX = "Eldanior_Etabli_";

    private Etablis() {}

    /** Identifiant du bloc de l'atelier : Eldanior_Etabli_Scierie... */
    public static String id(Atelier a) {
        return PREFIX + a.name().charAt(0) + a.name().substring(1).toLowerCase();
    }

    /** Atelier d'un bloc d'etabli, null si ce n'en est pas un. */
    public static Atelier of(BlockType t) {
        return t != null ? of(t.getId()) : null;
    }

    /** Metiers a parchemin qui ouvrent l'atelier (un par onglet, sans doublon). */
    public static Set<Metier> keys(Atelier a) {
        Set<Metier> out = new LinkedHashSet<>();
        for (AtelierRecipes.Tab t : a.tabs()) if (t.key() != null) out.add(t.key());
        return out;
    }

    /** Le joueur peut-il travailler a l'etabli de cet atelier (une de ses competences de metier, ou Artisanat) ? */
    public static boolean canWork(Atelier a, PlayerLevelData d) {
        if (d == null) return false;
        for (Metier m : keys(a)) if (holds(d, m)) return true;
        return false;
    }

    /**
     * Le joueur a-t-il cette cle de metier ? Artisanat (passe-partout) les ouvre toutes sauf la Forge divine, metier
     * legendaire reserve a qui l'a appris (2026-12-09).
     */
    public static boolean holds(PlayerLevelData d, Metier key) {
        if (d == null || key == null) return false;
        if (d.hasMetier(key)) return true;
        return key != Metier.CRAFT_FORGE_DIVINE && d.hasMetier(Metier.ARTISANAT);
    }

    /** « Scierie », « Fonte ou Recyclage »... : les competences a nommer dans le message de refus. */
    public static String keyNames(Atelier a) {
        StringBuilder b = new StringBuilder();
        for (Metier m : keys(a)) b.append(b.length() == 0 ? "" : " ou ").append(m.getDisplayName());
        return b.toString();
    }

    public static Atelier of(String blockId) {
        if (blockId == null || !blockId.startsWith(PREFIX)) return null;
        String k = blockId.substring(PREFIX.length());
        for (Atelier a : Atelier.values()) if (a.name().equalsIgnoreCase(k)) return a;
        return null;
    }
}
