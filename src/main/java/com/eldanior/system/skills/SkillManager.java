package com.eldanior.system.skills;

import com.eldanior.system.util.DataFiles;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.*;

/**
 * Pages de competence -> passif et rang ; parchemins de Metier -> metier.
 *
 * Donnees : /eldanior/pages_competences.json, ecrit par scripts/passifs/gen_passifs.py (refonte des passifs du 2026-11-24).
 * Les anciennes pages d'un meme rang (series fusionnees) et les pages Divines des series restent lisibles, mais ne
 * sont plus dans le butin ni dans le mode creatif.
 */
public final class SkillManager {

    private SkillManager() {}

    /** Une page : le passif qu'elle apprend, son rang, les classes qui peuvent la lire ("all" = toutes), et si c'est la page
     *  de reference de ce rang (dans le butin et le mode creatif). */
    public record Page(String itemId, String skillId, int rank, String requiredClass, boolean main) {}

    private static final Map<String, Page> PAGES = new HashMap<>();
    private static final Map<String, String> METIERS = new HashMap<>();
    private static final Set<String> LOST = new HashSet<>();

    public static void init() {
        if (!PAGES.isEmpty()) return;
        JsonObject root = DataFiles.object("/eldanior/pages_competences.json");
        if (root.has("pages")) for (JsonElement e : root.getAsJsonArray("pages")) {
            JsonArray p = e.getAsJsonArray();
            page(p.get(0).getAsString(), p.get(1).getAsString(), p.get(2).getAsInt(), p.get(3).getAsString(), p.get(4).getAsBoolean());
        }
        if (root.has("perdues")) for (JsonElement e : root.getAsJsonArray("perdues")) LOST.add(e.getAsString());
        if (root.has("metiers")) for (var e : root.getAsJsonObject("metiers").entrySet()) METIERS.put(e.getKey(), e.getValue().getAsString());
    }

    private static void page(String item, String skillId, int rank, String classes, boolean main) {
        PAGES.put(item, new Page(item, skillId, rank, classes, main));
    }

    public static Optional<Page> getPage(String itemId) { return Optional.ofNullable(PAGES.get(itemId)); }

    /** Metier appris par ce parchemin (ou ancienne page de metier). */
    public static Optional<String> getMetier(String itemId) { return Optional.ofNullable(METIERS.get(itemId)); }

    /** Page d'un passif supprime le 2026-11-24 : elle ne s'apprend plus. */
    public static boolean isLost(String itemId) { return LOST.contains(itemId); }

    public static Collection<Page> getAllPages() { return Collections.unmodifiableCollection(PAGES.values()); }

    /** Page de reference d'un passif a un rang (null s'il n'y en a pas). */
    public static String pageFor(String skillId, int rank) {
        for (Page p : PAGES.values()) if (p.main() && p.skillId().equals(skillId) && p.rank() == rank) return p.itemId();
        return null;
    }

    /** Parchemin d'un metier. */
    public static String scrollFor(String metierId) {
        com.eldanior.system.skills.skillsInteraction.Metier m = com.eldanior.system.skills.skillsInteraction.Metier.fromName(metierId);
        return m != null ? m.getScrollItem() : null;
    }
}
