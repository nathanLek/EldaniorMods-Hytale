package com.eldanior.system.classes.talents;

/**
 * FICHIER GENERE par scripts/classes/talents.py : ne pas modifier a la main (relancer le script). Les arbres sont dans
 * /eldanior/talents.json (2026-12-23), ecrit par le meme script ; [id, nom, description, icone, effet, valeur par rang,
 * rang maxi, branche, place, passif, parents] par talent.
 * Un arbre par famille de classe parente : 4 branches en croix (0 haut, 1 droite, 2 bas, 3 gauche) de 14
 * talents relies (ROW / COL / parents de chaque talent).
 */
public final class TalentCatalog {

    private TalentCatalog() {}

    public static final int LEVELS_PER_POINT = 10;
    /** Points depenses dans l'arbre pour ouvrir chaque palier. */
    public static final int[] TIER_REQ = {0, 4, 10, 18, 28, 42, 60};
    public static final int BRANCHES = 4, TIERS = 7, PER_BRANCH = 14;
    /** Palier et colonne (0-2 dans la branche) du talent k d'une branche (le meme dessin pour toutes). */
    public static final int[] ROW = {0, 1, 1, 2, 2, 2, 3, 3, 4, 4, 4, 5, 5, 6};
    public static final int[] COL = {1, 0, 2, 0, 1, 2, 0, 2, 0, 1, 2, 0, 2, 1};

    public static final TalentTree[] TREES = load();

    private static TalentTree[] load() {
        java.util.List<TalentTree> out = new java.util.ArrayList<>();
        for (var t : com.eldanior.system.util.DataFiles.object("/eldanior/talents.json").getAsJsonArray("arbres")) {
            var o = t.getAsJsonObject();
            java.util.List<TalentNode> nodes = new java.util.ArrayList<>();
            for (var n : o.getAsJsonArray("talents")) {
                var a = n.getAsJsonArray();
                var par = a.get(10).getAsJsonArray();
                int[] parents = new int[par.size()];
                for (int i = 0; i < parents.length; i++) parents[i] = par.get(i).getAsInt();
                nodes.add(new TalentNode(a.get(0).getAsString(), a.get(1).getAsString(), a.get(2).getAsString(), a.get(3).getAsString(),
                        TalentEffect.valueOf(a.get(4).getAsString()), a.get(5).getAsFloat(), a.get(6).getAsInt(), a.get(7).getAsInt(),
                        a.get(8).getAsInt(), a.get(9).isJsonNull() ? null : a.get(9).getAsString(), parents));
            }
            var br = o.getAsJsonArray("branches");
            String[] branches = new String[br.size()];
            for (int i = 0; i < branches.length; i++) branches[i] = br.get(i).getAsString();
            out.add(new TalentTree(o.get("famille").getAsString(), o.get("titre").getAsString(), o.get("embleme").getAsString(),
                    branches, nodes.toArray(TalentNode[]::new)));
        }
        return out.toArray(TalentTree[]::new);
    }
}
