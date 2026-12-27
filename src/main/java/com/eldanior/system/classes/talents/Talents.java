package com.eldanior.system.classes.talents;

import com.eldanior.system.classes.models.ClassModel;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.configs.ClassType;
import com.eldanior.system.config.configs.StatConfig;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Arbres de talents (2026-12-02, demande de l'utilisateur : « un arbre de competences par classe parent »).
 * Catalogue : TalentCatalog, genere par scripts/classes/talents.py (regles et valeurs expliquees en tete du script).
 * Sauvegarde : PlayerLevelData.talents = "id:rang;id:rang" (tous arbres confondus ; seul l'arbre de la famille actuelle
 * compte pour les points et les effets). Effets : StatConfig.getTotalPoints (caracteristiques) et getFinalValue
 * (pourcentages), donc tout passe par le calcul de stats habituel (StatCalculator.updatePlayerStats apres un changement).
 *
 * Ne garde aucun StatConfig en champ statique (piege de l'initialisation des stats, voir la memoire statconfig-early-init-trap).
 */
public final class Talents {

    private Talents() {}

    // ================================================================== arbre de la classe

    /** Famille de l'arbre d'une classe : guerrier, mage, archer (et Mousquetaire), assassin, marchand ; null sinon. */
    public static String family(ClassModel model) {
        ClassType t = model != null ? model.getType() : null;
        if (t == null) return null;
        return switch (t) {
            case WARRIOR -> "guerrier";
            case MAGE -> "mage";
            case ARCHER, MOUSQUETAIRE -> "archer";
            case ASSASSIN -> "assassin";
            case MERCHANT -> "marchand";
            default -> null;
        };
    }

    public static TalentTree tree(ClassModel model) {
        String f = family(model);
        if (f == null) return null;
        for (TalentTree t : TalentCatalog.TREES) if (t.family().equals(f)) return t;
        return null;
    }

    // ================================================================== lecture

    private static final Map<String, Map<String, Integer>> PARSED = new ConcurrentHashMap<>();

    /** Rangs appris (id -> rang), lus dans la chaine sauvegardee (mis en cache par chaine). */
    public static Map<String, Integer> ranks(PlayerLevelData data) {
        String raw = data != null ? data.getTalents() : "";
        if (raw.isEmpty()) return Collections.emptyMap();
        Map<String, Integer> m = PARSED.get(raw);
        if (m != null) return m;
        m = new LinkedHashMap<>();
        for (String part : raw.split(";")) {
            int i = part.lastIndexOf(':');
            if (i <= 0) continue;
            try { m.put(part.substring(0, i), Integer.parseInt(part.substring(i + 1))); } catch (NumberFormatException ignored) { }
        }
        if (PARSED.size() > 512) PARSED.clear();
        m = Collections.unmodifiableMap(m);
        PARSED.put(raw, m);
        return m;
    }

    public static int rank(PlayerLevelData data, TalentNode n) {
        return Math.min(n.maxRank(), Math.max(0, ranks(data).getOrDefault(n.id(), 0)));
    }

    /** Points gagnes : un tous les LEVELS_PER_POINT niveaux. */
    public static int earned(PlayerLevelData data) {
        return data != null ? Math.max(0, data.getLevel() / TalentCatalog.LEVELS_PER_POINT) : 0;
    }

    public static int spent(PlayerLevelData data, TalentTree tree) {
        if (tree == null) return 0;
        int s = 0;
        for (TalentNode n : tree.nodes()) s += rank(data, n);
        return s;
    }

    public static int available(PlayerLevelData data, TalentTree tree) {
        return Math.max(0, earned(data) - spent(data, tree));
    }

    public static boolean tierOpen(PlayerLevelData data, TalentTree tree, int tier) {
        return spent(data, tree) >= TalentCatalog.TIER_REQ[tier];
    }

    /**
     * Chemin (v2) : un talent exige au moins un rang dans UN de ses parents (l'ultime : son parent au rang maximal).
     * Un talent deja appris reste valable meme si le chemin change ensuite (pas de retrait en cascade).
     */
    public static boolean pathOpen(PlayerLevelData data, TalentTree tree, TalentNode n) {
        if (n.parents() == null || n.parents().length == 0) return true;
        for (int k : n.parents()) {
            TalentNode p = tree.at(n.branch(), k);
            if (p == null) continue;
            int r = rank(data, p);
            if (n.ultimate() ? r >= p.maxRank() : r > 0) return true;
        }
        return false;
    }

    /** Le talent peut-il recevoir un rang tout de suite ? */
    public static boolean learnable(PlayerLevelData data, TalentTree tree, TalentNode n) {
        return rank(data, n) < n.maxRank() && tierOpen(data, tree, n.tier()) && pathOpen(data, tree, n) && available(data, tree) > 0;
    }

    /** « Il faut d'abord X ou Y. » */
    public static String pathHint(TalentTree tree, TalentNode n) {
        java.util.List<String> names = new java.util.ArrayList<>();
        for (int k : n.parents()) { TalentNode p = tree.at(n.branch(), k); if (p != null) names.add("« " + p.name() + " »"); }
        if (n.ultimate()) return "Talent ultime : il faut d'abord " + String.join(" ou ", names) + " au rang maximal.";
        return "Chemin fermé : il faut d'abord un rang dans " + String.join(" ou ", names) + ".";
    }

    // ================================================================== changements

    /** Apprend un rang de plus ; renvoie un message d'erreur, ou null si c'est fait (data modifie). */
    public static String learn(PlayerLevelData data, ClassModel model, String nodeId) {
        TalentTree tree = tree(model);
        if (tree == null) return "Votre classe n'a pas d'arbre de talents.";
        TalentNode node = null;
        for (TalentNode n : tree.nodes()) if (n.id().equals(nodeId)) node = n;
        if (node == null) return "Ce talent n'appartient pas à votre arbre.";
        int r = rank(data, node);
        if (r >= node.maxRank()) return node.name() + " est déjà au rang maximal.";
        if (!tierOpen(data, tree, node.tier()))
            return "Palier verrouillé : dépensez " + TalentCatalog.TIER_REQ[node.tier()] + " points dans l'arbre pour l'ouvrir.";
        if (!pathOpen(data, tree, node)) return pathHint(tree, node);
        if (available(data, tree) <= 0)
            return "Aucun point de talent : un point tous les " + TalentCatalog.LEVELS_PER_POINT + " niveaux.";
        Map<String, Integer> m = new LinkedHashMap<>(ranks(data));
        m.put(node.id(), r + 1);
        data.setTalents(write(m));
        return null;
    }

    /** Rend tous les points de l'arbre de la classe actuelle. */
    public static boolean reset(PlayerLevelData data, ClassModel model) {
        TalentTree tree = tree(model);
        if (tree == null || spent(data, tree) == 0) return false;
        Map<String, Integer> m = new LinkedHashMap<>(ranks(data));
        for (TalentNode n : tree.nodes()) m.remove(n.id());
        data.setTalents(write(m));
        return true;
    }

    private static String write(Map<String, Integer> m) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Integer> e : m.entrySet()) {
            if (e.getValue() == null || e.getValue() <= 0) continue;
            if (b.length() > 0) b.append(';');
            b.append(e.getKey()).append(':').append(e.getValue());
        }
        return b.toString();
    }

    // ================================================================== effets (StatConfig)

    private static float total(PlayerLevelData data, ClassModel model, TalentEffect effect) {
        if (data == null || data.getTalents().isEmpty()) return 0f;
        TalentTree tree = tree(model);
        if (tree == null) return 0f;
        float v = 0f;
        for (TalentNode n : tree.nodes()) if (n.effect() == effect) v += n.perRank() * rank(data, n);
        return v;
    }

    /**
     * Passifs donnes par les talents de l'arbre actuel : passif -> rangs ajoutes (lus par
     * PlayerLevelData.getActivePassiveEntries, qui les ajoute au rang appris ou de classe, plafonne au rang maximal).
     */
    public static Map<com.eldanior.system.skills.skillsInteraction.PassiveSkill, Integer> passives(PlayerLevelData data, ClassModel model) {
        if (data == null || data.getTalents().isEmpty()) return Collections.emptyMap();
        TalentTree tree = tree(model);
        if (tree == null) return Collections.emptyMap();
        Map<com.eldanior.system.skills.skillsInteraction.PassiveSkill, Integer> out = new LinkedHashMap<>();
        for (TalentNode n : tree.nodes()) {
            if (n.effect() != TalentEffect.PASSIVE) continue;
            int r = rank(data, n);
            if (r <= 0) continue;
            var p = com.eldanior.system.skills.skillsInteraction.PassiveSkill.fromName(n.passive());
            if (p != null) out.merge(p, Math.round(n.perRank() * r), Integer::sum);
        }
        return out;
    }

    /** Points de caracteristique donnes par les talents a cette stat (meme correspondance que les titres). */
    public static int attributePoints(StatConfig stat, PlayerLevelData data, ClassModel model) {
        TalentEffect e = switch (stat) {
            case VITALITY -> TalentEffect.VIT;
            case INTELLIGENCE, INTELLIGENCE_DAMAGE -> TalentEffect.INT;
            case ENDURANCE, ENDURANCE_DEFENSE -> TalentEffect.END;
            case STRENGTH_DAMAGE -> TalentEffect.STR;
            case AGILITY_SPEED, AGILITY_JUMP, AGILITY_FALL_RESISTANCE, DODGE_CHANCE,
                 DETECTION_RANGE, STEALTH_DETECTION -> TalentEffect.AGI;
            case LUCK_CRITICAL, LUCK_LOOT, LUCK_EVENT, THREAT_AWARENESS,
                 LOW_LIGHT_VISIBILITY, TRACKING_EVIDENCE -> TalentEffect.LCK;
        };
        return Math.round(total(data, model, e));
    }

    /** Bonus ajoute a la valeur finale de la stat (pourcentages, vitesse). */
    public static float flat(StatConfig stat, PlayerLevelData data, ClassModel model) {
        return switch (stat) {
            case LUCK_CRITICAL -> total(data, model, TalentEffect.CRIT);
            case DODGE_CHANCE -> total(data, model, TalentEffect.DODGE);
            case ENDURANCE_DEFENSE -> total(data, model, TalentEffect.DEF);
            case STRENGTH_DAMAGE, INTELLIGENCE_DAMAGE -> total(data, model, TalentEffect.DMG);
            case AGILITY_SPEED -> total(data, model, TalentEffect.SPEED);
            default -> 0f;
        };
    }

    /** Effet actuel d'un talent, pour la fiche (« actuel : +12 Force »). */
    public static String current(TalentNode n, int rank) {
        float v = n.perRank() * rank;
        return switch (n.effect()) {
            case VIT -> "+" + Math.round(v) + " Vitalité";
            case INT -> "+" + Math.round(v) + " Intelligence";
            case END -> "+" + Math.round(v) + " Endurance";
            case STR -> "+" + Math.round(v) + " Force";
            case AGI -> "+" + Math.round(v) + " Agilité";
            case LCK -> "+" + Math.round(v) + " Chance";
            case CRIT -> "+" + fmt(v) + " % de critique";
            case DODGE -> "+" + fmt(v) + " % d'esquive";
            case DEF -> "+" + fmt(v) + " % de défense";
            case DMG -> "+" + fmt(v) + " % de dégâts";
            case SPEED -> "+" + Math.round(v / 1.5f * 100) + " % de vitesse";
            case PASSIVE -> {
                var p = com.eldanior.system.skills.skillsInteraction.PassiveSkill.fromName(n.passive());
                int pr = Math.round(v);
                yield p == null ? "+" + pr + " rang(s)" : "+" + pr + " rang" + (pr > 1 ? "s" : "") + " de « " + p.getDisplayName() + " »";
            }
        };
    }

    private static String fmt(float v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.format(java.util.Locale.FRANCE, "%.1f", v);
    }
}
