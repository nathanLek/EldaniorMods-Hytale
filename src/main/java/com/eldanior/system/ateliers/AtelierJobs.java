package com.eldanior.system.ateliers;

import java.util.ArrayList;
import java.util.List;

/**
 * File de fabrication des ateliers a temps (2026-12-06) : un lot lance continue pendant l'absence du joueur (on compare
 * seulement l'heure de fin) ; il le recupere en cliquant sur l'emplacement, ce qui donne les objets et l'XP.
 * Sauvegarde : PlayerLevelData.atelierJobs = « ATELIER|recette|quantite|debut|fin|premier » separes par « ; ».
 */
public final class AtelierJobs {

    private AtelierJobs() {}

    /** Un lot : qty fabrications de la recette, materiaux deja retires. first : premiere fabrication de la recette (+50 % d'XP). */
    public record Job(Atelier atelier, String recipe, int qty, long start, long end, boolean first) {
        public boolean done(long now) { return now >= end; }
        public float progress(long now) { return end <= start ? 1f : Math.max(0f, Math.min(1f, (now - start) / (float) (end - start))); }
    }

    public static List<Job> parse(String s) {
        List<Job> out = new ArrayList<>();
        if (s == null || s.isBlank()) return out;
        for (String part : s.split(";")) {
            String[] f = part.split("\\|");
            if (f.length < 5) continue;
            Atelier a = Atelier.ofArg(f[0]);
            if (a == null) continue;
            try {
                out.add(new Job(a, f[1], Integer.parseInt(f[2]), Long.parseLong(f[3]), Long.parseLong(f[4]), f.length > 5 && "1".equals(f[5])));
            } catch (NumberFormatException ignored) { }
        }
        return out;
    }

    public static String write(List<Job> jobs) {
        StringBuilder sb = new StringBuilder();
        for (Job j : jobs) {
            if (sb.length() > 0) sb.append(';');
            sb.append(j.atelier().name()).append('|').append(j.recipe()).append('|').append(j.qty()).append('|')
              .append(j.start()).append('|').append(j.end()).append('|').append(j.first() ? '1' : '0');
        }
        return sb.toString();
    }

    /** Lots d'un atelier, dans l'ordre de lancement. */
    public static List<Job> of(List<Job> all, Atelier a) {
        List<Job> out = new ArrayList<>();
        for (Job j : all) if (j.atelier() == a) out.add(j);
        return out;
    }
}
