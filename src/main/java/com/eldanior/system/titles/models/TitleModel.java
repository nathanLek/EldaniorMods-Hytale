package com.eldanior.system.titles.models;

import com.eldanior.system.config.configs.Rarity;
import com.eldanior.system.titles.enums.TitleCategory;

import java.util.List;

/**
 * Titre du catalogue (refonte du 2026-12-20, docs/plan-titres.md), lu dans /eldanior/titres.json par TitleCatalog. Un titre a
 * une condition mesuree (metric) et un ou plusieurs rangs : le titre affiche porte le nom et la rarete de son rang. Seul le titre
 * equipe donne ses effets (TitleBonuses). Genere par scripts/titres/gen_titres.py : ne pas ecrire de titre en Java.
 */
public final class TitleModel {

    /** Condition : type de mesure (TitleMetrics), cles, seuil ; le = « au plus » au lieu de « au moins ». */
    public record Cond(String type, List<String> keys, double n, boolean le) {
        public String key() { return keys.isEmpty() ? "" : keys.get(0); }
    }

    /** Effet : DMG, CRIT, DODGE, DEF, LOOT, XP, MONEY, SPEED, UNARMED, DMG_PVP, RED_PVP, DMG_MOB, RED_MOB (en %), HP, MANA (bruts). */
    public record Fx(String type, String target, double value) {}

    /** Rang : nom affiche, rarete, seuil de la metric, condition lisible, bonus FOR VIT INT END AGI CHA, effets, passif, conditions en plus. */
    public record Rank(String name, Rarity rarity, double n, String desc, String lore, int[] bonus, List<Fx> fx,
                       String passive, int passiveRank, List<Cond> req) {}

    /** Epreuve : une fois la condition remplie, progression mesuree depuis son debut ; remise a zero si une valeur de reset augmente. */
    public record Trial(String desc, List<Cond> conds, List<String> reset) {}

    private final String id;
    private final TitleCategory category;
    private final Cond metric;
    private final List<Rank> ranks;
    private final boolean revocable, hidden, special;
    private final String hint, held, first, affinity;
    private final Trial trial;

    public TitleModel(String id, TitleCategory category, Cond metric, List<Rank> ranks, boolean revocable, boolean hidden,
                      boolean special, String hint, String held, String first, String affinity, Trial trial) {
        this.id = id;
        this.category = category;
        this.metric = metric;
        this.ranks = List.copyOf(ranks);
        this.revocable = revocable;
        this.hidden = hidden;
        this.special = special;
        this.hint = hint != null ? hint : "";
        this.held = held;
        this.first = first;
        this.affinity = affinity;
        this.trial = trial;
    }

    public String getId() { return id; }
    public TitleCategory getCategory() { return category; }
    /** Condition mesuree, null pour un titre special (donne par le code ou un admin). */
    public Cond getMetric() { return metric; }
    public List<Rank> getRanks() { return ranks; }
    public int maxRank() { return ranks.size(); }
    public boolean isRevocable() { return revocable; }
    public boolean isHidden() { return hidden; }
    public boolean isSpecial() { return special; }
    public String getHint() { return hint; }
    /** Classement du titre detenu (mobs, pvp, duel), null sinon. */
    public String getHeld() { return held; }
    /** Cle du titre « premier » (un seul joueur du serveur), null sinon. */
    public String getFirst() { return first; }
    /** Classe de base (warrior, mage, archer, assassin, merchant) ou martial : effets x1,25 ; null sinon. */
    public String getAffinity() { return affinity; }
    public Trial getTrial() { return trial; }

    /** Rang r (1 = premier), borne au rang existant. */
    public Rank rank(int r) { return ranks.get(Math.max(1, Math.min(ranks.size(), r)) - 1); }

    public String getDisplayName(int r) { return rank(r).name(); }

    public Rarity getRarity(int r) { return rank(r).rarity(); }
}
