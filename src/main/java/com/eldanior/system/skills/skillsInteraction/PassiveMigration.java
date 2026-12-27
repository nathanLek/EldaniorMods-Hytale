package com.eldanior.system.skills.skillsInteraction;

import com.eldanior.system.util.DataFiles;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Anciens identifiants de passifs (avant la refonte du 2026-11-24) -> serie et rang. Sert a convertir les sauvegardes :
 * « FURY_STRIKE » devient « INSTINCTIVE_STRIKE » au rang 3. Donnees : /eldanior/passifs_migration.json, ecrit par
 * scripts/passifs/gen_passifs.py.
 */
public final class PassiveMigration {

    private PassiveMigration() {}

    /** Serie et rang d'un ancien passif. */
    public record Target(String skillId, int rank) {}

    private static final Map<String, Target> MAP = new HashMap<>();
    /** Anciens passifs supprimes (ne faisaient rien, faux actifs, divins isoles, aura de dignite). */
    public static final Set<String> REMOVED;

    static {
        JsonObject root = DataFiles.object("/eldanior/passifs_migration.json");
        Set<String> removed = new HashSet<>();
        if (root.has("supprimes")) root.getAsJsonArray("supprimes").forEach(e -> removed.add(e.getAsString()));
        REMOVED = Set.copyOf(removed);
        if (root.has("anciens")) for (var e : root.getAsJsonObject("anciens").entrySet()) {
            var a = e.getValue().getAsJsonArray();
            MAP.put(e.getKey(), new Target(a.get(0).getAsString(), a.get(1).getAsInt()));
        }
    }

    /** Destination d'un ancien identifiant (null s'il n'en a pas : identifiant actuel, metier, ou inconnu). */
    public static Target of(String oldId) { return oldId == null ? null : MAP.get(oldId.toUpperCase()); }

    public static boolean isRemoved(String id) { return id != null && REMOVED.contains(id.toUpperCase()); }
}
