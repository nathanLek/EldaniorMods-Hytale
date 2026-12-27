package com.eldanior.system.titles;

import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.eldanior.system.titles.models.TitleModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Effets du TITRE EQUIPE (refonte du 2026-12-20, decision de l'utilisateur : « ne plus avoir d'effets si le titre n'est pas
 * selectionne », aucun cumul). Points de caracteristique, effets en % et passif du rang atteint ; x1,25 si le titre a l'affinite
 * de la classe du joueur. Aucun titre equipe = aucun effet. Calcul mis en cache dans PlayerLevelData (titre, rang, classe).
 */
public final class TitleBonuses {

    private TitleBonuses() {}

    /** Affinite : effets du titre multiplies quand il correspond a la classe de base du joueur. */
    public static final double AFFINITY = 1.25;

    public static final class Effects {
        final int[] stats = new int[6];
        final Map<String, Double> all = new HashMap<>();           // type -> % (effets sans cible)
        final List<TitleModel.Fx> targeted = new ArrayList<>();    // DMG_MOB / RED_MOB visant une famille de monstres
        PassiveSkill passive;
        int passiveRank;
        boolean affinity;
    }

    private static final Effects NONE = new Effects();

    /** Titre equipe et son rang, null si aucun (ou titre inconnu, ou non obtenu). */
    public static TitleModel equipped(PlayerLevelData d) {
        if (d == null) return null;
        String id = d.getCurrentTitle();
        if (id == null || id.isEmpty()) return null;
        TitleModel t = TitleManager.get(id);
        return t != null && d.getTitleRank(id) > 0 ? t : null;
    }

    public static Effects of(PlayerLevelData d) {
        TitleModel t = equipped(d);
        if (t == null) return NONE;
        int rank = d.getTitleRank(t.getId());
        String key = t.getId() + "#" + rank + "#" + d.getPlayerClassId();
        Object cached = d.getTitleCache(key);
        if (cached instanceof Effects e) return e;
        Effects e = compute(t, rank, d.getPlayerClassId());
        d.setTitleCache(key, e);
        return e;
    }

    static Effects compute(TitleModel t, int rank, String classId) {
        Effects e = new Effects();
        TitleModel.Rank r = t.rank(rank);
        e.affinity = t.getAffinity() != null && t.getAffinity().equalsIgnoreCase(TitleMetrics.rootOf(classId));
        double m = e.affinity ? AFFINITY : 1.0;
        for (int i = 0; i < 6; i++) e.stats[i] = (int) Math.round(r.bonus()[i] * m);
        for (TitleModel.Fx f : r.fx()) {
            if ("all".equals(f.target()) && !f.type().endsWith("_MOB")) e.all.merge(f.type(), f.value() * m, Double::sum);
            else e.targeted.add(new TitleModel.Fx(f.type(), f.target(), f.value() * m));
        }
        if (r.passive() != null) {
            PassiveSkill p = PassiveSkill.fromName(r.passive());
            if (p != null && !p.isDivine()) { e.passive = p; e.passiveRank = Math.max(1, r.passiveRank()); }
        }
        return e;
    }

    /** Points de caracteristique du titre equipe : 0 FOR, 1 VIT, 2 INT, 3 END, 4 AGI, 5 CHA. */
    public static int stat(PlayerLevelData d, int index) {
        return index < 0 || index > 5 ? 0 : of(d).stats[index];
    }

    /** Effet sans cible du titre equipe (DMG, CRIT, DODGE, DEF, LOOT, XP, MONEY, SPEED, UNARMED, DMG_PVP, RED_PVP, HP, MANA). */
    public static double pct(PlayerLevelData d, String type) {
        return of(d).all.getOrDefault(type, 0.0);
    }

    /**
     * Bonus contre un monstre (DMG_MOB) ou reduction des degats d'un monstre (RED_MOB), en % : cibles « all » et familles dont le
     * mot-cle est dans l'id du monstre (« skeleton », « dragon », « eldanior_ursaroth »...).
     */
    public static double vsMob(PlayerLevelData d, String type, String mobTypeId) {
        double v = 0;
        String mob = mobTypeId != null ? mobTypeId.toLowerCase() : null;
        for (TitleModel.Fx f : of(d).targeted) {
            if (!f.type().equals(type)) continue;
            if ("all".equals(f.target()) || (mob != null && mob.contains(f.target()))) v += f.value();
        }
        return v;
    }

    /** Passif donne par le titre equipe, null sinon. */
    public static PassiveSkill passive(PlayerLevelData d) { return of(d).passive; }

    public static int passiveRank(PlayerLevelData d) { return of(d).passiveRank; }

    /** Le titre equipe beneficie-t-il de l'affinite de classe ? */
    public static boolean affinity(PlayerLevelData d) { return of(d).affinity; }

    /** Effets d'un titre a un rang (affichage de l'onglet Titres, affinite comprise pour ce joueur). */
    public static Effects preview(TitleModel t, int rank, String classId) { return compute(t, rank, classId); }

    public static int[] stats(Effects e) { return e.stats.clone(); }

    public static Map<String, Double> all(Effects e) { return Map.copyOf(e.all); }

    public static List<TitleModel.Fx> targeted(Effects e) { return List.copyOf(e.targeted); }

    public static PassiveSkill passive(Effects e) { return e.passive; }

    public static int passiveRank(Effects e) { return e.passiveRank; }

    public static boolean affinity(Effects e) { return e.affinity; }
}
