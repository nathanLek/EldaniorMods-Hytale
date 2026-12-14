package com.eldanior.system.quest.chapitres;

import com.eldanior.system.boards.BoardType;
import com.eldanior.system.quest.QuestModel;
import com.eldanior.system.quest.chapitres.ChapterQuests.Act;
import com.eldanior.system.quest.chapitres.ChapterQuests.Kind;
import com.eldanior.system.quest.chapitres.ChapterQuests.MissionType;
import com.eldanior.system.quest.chapitres.ChapterQuests.Objective;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Affiches clouees sur un tableau sur pieds (2026-12-07, boards.BoardNotices) : une par quete reellement proposee, avec un
 * picto du type de quete et un cachet de la couleur de la carte (MissionType). Le tableau est le meme pour tous : on y montre ce
 * qu'un joueur sans famille ni guilde y verrait (affiches du jour hors PK, quetes ajoutees, primes et contrats, quetes et
 * missions de guilde). Pictos et couleurs = textures de scripts/boards/gen_tableau_pied.py (ICONS, MISSIONS).
 */
public final class Affiches {

    private Affiches() {}

    /** Places sur le tableau (2 rangees de 4). */
    public static final int MAX = 8;

    /** icon : nom de picto (Affiche_&lt;icon>_Texture) ; mission : nom de MissionType (Punaise_&lt;mission>_Texture). */
    public record Notice(String icon, String mission) {}

    private static final Set<String> MISSIONS = Set.of("PRINCIPALE", "SECONDAIRE", "EXCLUSIVE", "CLASSE", "JOURNALIERE", "PRIME",
            "CONTRAT", "MAISON", "GUILDE", "MISSION_GUILDE");

    /** Affiches d'un tableau (key : BoardQuests.key du bloc de base), au plus MAX, dans l'ordre de la fenetre. */
    public static List<Notice> of(BoardType type, String key) {
        List<Act> acts = switch (type) {
            case QUETES -> {
                List<Act> l = new ArrayList<>(Journalieres.acts(false));
                l.addAll(ChapterQuests.actsOf(ChapterQuests.TABLEAU, key));
                yield l;
            }
            case PRIME -> Primes.acts();
            case GUILDE -> GuildQuests.acts(null);
            default -> List.of();
        };
        List<Notice> out = new ArrayList<>();
        Set<Object> chains = new HashSet<>();
        for (Act a : acts) {
            if (a == null || !chains.add(a.chain)) continue;                     // une affiche par quete, pas par acte
            out.add(new Notice(icon(a), MISSIONS.contains(a.chain.type.name()) ? a.chain.type.name() : "SECONDAIRE"));
            if (out.size() >= MAX) break;
        }
        return out;
    }

    /** Picto : type de la journaliere, sinon premier attendu de l'acte. */
    static String icon(Act a) {
        QuestModel daily = a.chain.daily;
        if (daily != null && daily.getType() != null) return switch (daily.getType()) {
            case CHASSE -> "CHASSE";
            case MASSACRE -> "MASSACRE";
            case EXPLORATION -> "EXPLORATION";
            case COLLECTION -> "COLLECTION";
            case DUEL -> "DUEL";
            case EXECUTION -> "EXECUTION";
            case MINAGE -> "MINAGE";
            case RECOLTE -> "RECOLTE";
        };
        Objective o = a.objectives.isEmpty() ? null : a.objectives.get(0);
        for (Objective x : a.objectives) if (x.counted()) { o = x; break; }   // l'attendu qui compte plutot qu'un niveau requis
        if (o == null) return "PAROLE";
        Kind k = o.kind();
        return switch (k) {
            case PRIME -> "AVIS";
            case KILL -> a.chain.type == MissionType.CONTRAT ? "CONTRAT"
                    : o.target() == null || o.target().isBlank() || "*".equals(o.target()) ? "MASSACRE" : "CHASSE";
            case ITEM -> "LIVRAISON";
            case LEVEL -> "NIVEAU";
            case DUEL_SENSEI, DUEL_RANK, DUEL_PLAYER -> "DUEL";
            case GUILDE -> "GUILDE";
            case TALK -> "PAROLE";
            case VISIT -> "EXPLORATION";                                         // tutoriel du Hub (2026-12-09)
            case DAILY -> "MASSACRE";
        };
    }
}
