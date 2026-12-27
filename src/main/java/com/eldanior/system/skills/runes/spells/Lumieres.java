package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.Iterator;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Lumieres des techniques martiales (2026-12-20, 6e vague) : la technique eclaire vraiment le decor.
 * <ul>
 *   <li><b>Lueur</b> : lumiere faible a la couleur de l'ecole, accrochee au lanceur tant que la technique dure (8 s au plus) ;</li>
 *   <li><b>Eclat</b> : lumiere forte et breve a chaque impact lourd (chaque {@link SpellFx#shake} d'une technique) ;</li>
 *   <li>la foudre clignote (la lumiere plonge sous le sol une image sur trois, comme un arc electrique) et le tonnerre gronde ;</li>
 *   <li><b>Trace</b> : a l'impact, le sol garde quelques secondes la marque de l'ecole (sol qui brule, arcs qui crepitent,
 *       gouttes de sang, brume d'ame, eclats de lame...), modeles Arts_Residu_&lt;Ecole>.</li>
 * </ul>
 * Une lumiere = une entite au modele vide qui ne porte qu'une "Light" (Arts_Lueur_/Arts_Eclat_&lt;Ecole>, generes par
 * scripts/runes/arts/gen_figures_martiales.py), jamais sauvegardee. Les creations passent par une file traitee au tick
 * des sorts (il faut un CommandBuffer, que shake n'a pas).
 */
final class Lumieres {

    private Lumieres() {}

    /** Ecole de la technique en cours d'execution sur ce fil (posee par RuneSpellRuntime autour de start/tick). */
    static final ThreadLocal<String> ECOLE = new ThreadLocal<>();

    private static final long FLASH_MS = 220, FOUDRE_FLASH_MS = 420, GLOW_MAX_MS = 8_000, MIN_GAP_MS = 60;
    private static final int MAX_LIVE = 40;
    private static final double FLICKER_DROP = 80.0;

    static final class Light {
        final String model;
        final Store<EntityStore> store;
        final Ref<EntityStore> follow;
        final Vector3d pos;
        final boolean flicker;
        final long start;
        volatile long end;
        Ref<EntityStore> ref;

        private Light(String model, Store<EntityStore> store, Ref<EntityStore> follow, Vector3d pos, boolean flicker, long ms) {
            this.model = model;
            this.store = store;
            this.follow = follow;
            this.pos = pos;
            this.flicker = flicker;
            this.start = System.currentTimeMillis();
            this.end = start + ms;
        }
    }

    private static final Queue<Light> pending = new ConcurrentLinkedQueue<>();
    private static final Queue<Light> live = new ConcurrentLinkedQueue<>();
    private static volatile long lastFlash, lastResidue, lastThunder, lastBurn;
    private static final long RESIDUE_GAP_MS = 250, THUNDER_GAP_MS = 1_500, BURN_GAP_MS = 600;

    /** Duree de la trace au sol par ecole (pas de trace pour les fleurs). */
    private static long residueMs(String ecole) {
        return switch (ecole) {
            case "feu" -> 3_500;
            case "sang" -> 4_000;
            case "foudre" -> 1_600;
            case "fleurs" -> 0;
            default -> 2_500;
        };
    }

    private static String model(String kind, String ecole) {
        return "Arts_" + kind + "_" + Character.toUpperCase(ecole.charAt(0)) + ecole.substring(1);
    }

    /** Lueur sur le lanceur pendant la technique ; stop(handle) a la fin de la technique. Null si rien a eclairer. */
    static Light glow(String ecole, Ref<EntityStore> caster, Store<EntityStore> store) {
        if (ecole == null || caster == null || !caster.isValid()) return null;
        Light l = new Light(model("Lueur", ecole), store, caster, null, "foudre".equals(ecole), GLOW_MAX_MS);
        pending.add(l);
        return l;
    }

    /** Eteint une lueur (fin de la technique), au plus tard 0,3 s apres pour que le dernier coup reste eclaire. */
    static void stop(Light l) {
        if (l != null) l.end = Math.min(l.end, System.currentTimeMillis() + 300);
    }

    /** Eclat d'impact a la couleur de la technique en cours (sans effet hors d'une technique martiale). */
    static void impact(Vector3d pos, Store<EntityStore> store) {
        String ecole = ECOLE.get();
        if (ecole == null || pos == null) return;
        long now = System.currentTimeMillis();
        if (now - lastFlash < MIN_GAP_MS || live.size() + pending.size() >= MAX_LIVE) return;
        lastFlash = now;
        boolean foudre = "foudre".equals(ecole);
        pending.add(new Light(model("Eclat", ecole), store, null, new Vector3d(pos).add(0, 1.2, 0), foudre, foudre ? FOUDRE_FLASH_MS : FLASH_MS));
        long residue = residueMs(ecole);
        if (residue > 0 && now - lastResidue >= RESIDUE_GAP_MS) {                    // trace au sol : sol qui brule, arcs...
            lastResidue = now;
            pending.add(new Light(model("Residu", ecole), store, null, new Vector3d(pos).add(0, 0.1, 0), false, residue));
        }
        if (foudre && now - lastThunder >= THUNDER_GAP_MS) {                         // tonnerre (son du jeu, qui gronde 1,5 s apres l'eclair)
            lastThunder = now;
            SpellFx.sound2dNear("SFX_Global_Weather_Thunder", pos, 60, store);
        } else if ("feu".equals(ecole) && now - lastBurn >= BURN_GAP_MS) {           // le sol gresille
            lastBurn = now;
            SpellFx.sound("SFX_Effect_Burn_World", pos, store);
        }
    }

    /** Appele a chaque tick des sorts d'un joueur : cree les lumieres demandees, les deplace, retire les eteintes. */
    static void tick(Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (pending.isEmpty() && live.isEmpty()) return;
        long now = System.currentTimeMillis();
        try {
            for (int n = pending.size(); n > 0; n--) {
                Light l = pending.poll();
                if (l == null) break;
                if (l.store != store) { pending.add(l); continue; }
                Vector3d at = l.follow != null ? SpellFx.position(l.follow, store) : l.pos;
                if (at == null) continue;
                if (l.follow != null) at = new Vector3d(at).add(0, 1.1, 0);
                l.ref = SpellFx.spawnStatic(l.model, 1f, at, null, store, cb);
                if (l.ref != null) live.add(l);
            }
            for (Iterator<Light> it = live.iterator(); it.hasNext(); ) {
                Light l = it.next();
                if (l.store != store) continue;
                boolean gone = l.follow != null && !l.follow.isValid();
                if (now >= l.end || gone) {
                    SpellFx.remove(l.ref, cb);
                    it.remove();
                    continue;
                }
                if (l.ref == null || !l.ref.isValid()) continue;               // entite creee au tick precedent : pas encore la
                Vector3d at = l.follow != null ? SpellFx.position(l.follow, store) : l.pos;
                if (at == null) continue;
                Vector3d p = new Vector3d(at);
                if (l.follow != null) p.add(0, 1.1, 0);
                if (l.flicker && ((now - l.start) / 70) % 3 == 1) p.add(0, -FLICKER_DROP, 0);   // arc electrique : eteinte une image sur trois
                SpellFx.hold(l.ref, p, null, store);
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Lumieres] tick", e);
        }
    }
}
