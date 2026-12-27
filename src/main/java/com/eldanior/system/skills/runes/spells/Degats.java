package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.server.core.modules.entity.damage.Damage;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Degats fixes par la rarete (2026-12-21, docs/plan-degats-rarete.md, decisions de l'utilisateur).
 * <ul>
 *   <li>Coup direct d'une competence = coefficient de rarete x {@link #UNITE} (le coup leger de l'epee de fer vanilla) :
 *       Commun 1, Peu commune 1,5, Rare 2, Epique 3, Unique 4, Legendaire 6, Divin 10. Chaque coup d'une technique a
 *       plusieurs coups vaut cette valeur. Ce sont les stats qui font monter les degats : Force (armes, techniques
 *       martiales, runes de Combat), Intelligence (runes de magie).</li>
 *   <li>Explosions, ondes de choc, eruptions ({@link Kind#ZONE}) : gardent leur valeur, plafonnee a 1,5 fois le coup direct.</li>
 *   <li>Brulures, saignements, poisons et autres degats d'effet ({@link Kind#EFFET}) : inchanges.</li>
 * </ul>
 * La rune en cours est posee par RuneSpellRuntime autour du lancement et de chaque tick de ses instances ; hors rune
 * (armes, PNJ sans rune, passifs), rien ne change ici.
 */
public final class Degats {

    private Degats() {}

    /** Valeur de « 1 » : la moitie du coup leger de l'epee de fer vanilla (2026-12-21 : Divin = 50 ; PV des monstres x0,5). */
    public static final float UNITE = 5f;
    /** Plafond des degats de zone, en multiple du coup direct. */
    public static final float PLAFOND_ZONE = 1.5f;

    /** Nature d'un coup : direct (barème), zone (plafonnee), effet (inchange). */
    public enum Kind { DIRECT, ZONE, EFFET }

    /**
     * Contexte des degats en cours sur ce fil : sort de rune (bareme de sa rune) ou attaque speciale d'une arme (bareme
     * de l'arme tenue au lancement). Pose par RuneSpellRuntime autour du lancement, des ticks et des clics.
     */
    record Ctx(String spell, float arme) {}

    private static final ThreadLocal<Ctx> CTX = new ThreadLocal<>();

    static void enter(Ctx ctx) { if (ctx != null) CTX.set(ctx); else CTX.remove(); }

    static void exit() { CTX.remove(); }

    /** Contexte d'un lancement : la rune si c'en est une, sinon l'arme tenue (null si ni l'un ni l'autre). */
    static Ctx ctxOf(String spellId, boolean rune, com.hypixel.hytale.component.Ref<com.hypixel.hytale.server.core.universe.world.storage.EntityStore> caster,
                     com.hypixel.hytale.component.Store<com.hypixel.hytale.server.core.universe.world.storage.EntityStore> store) {
        if (rune) return RuneDegats.TABLE.containsKey(spellId) ? new Ctx(spellId, 0f) : null;
        float c = weaponCoef(caster, store);
        return c > 0f ? new Ctx(null, c) : null;
    }

    /** Coefficient de l'arme tenue en main (0 si ce n'est pas une arme). */
    static float weaponCoef(com.hypixel.hytale.component.Ref<com.hypixel.hytale.server.core.universe.world.storage.EntityStore> caster,
                            com.hypixel.hytale.component.Store<com.hypixel.hytale.server.core.universe.world.storage.EntityStore> store) {
        try {
            var stack = com.eldanior.system.util.Inv.of(caster, store).getItemInHand();
            var item = stack != null ? stack.getItem() : null;
            if (item == null || item.getWeapon() == null) return 0f;
            var q = com.hypixel.hytale.server.core.asset.type.item.config.ItemQuality.getAssetMap().getAsset(item.getQualityIndex());
            return q != null ? coef(q.getId()) : 0f;
        } catch (Exception e) {
            return 0f;
        }
    }

    private static final Set<Damage> MAGIC = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    /** Coefficient d'une qualite d'objet (Common... Divin) ; 0 si inconnue. */
    public static float coef(String quality) {
        if (quality == null) return 0f;
        return switch (quality) {
            case "Common" -> 1f;
            case "Uncommon" -> 1.5f;
            case "Rare" -> 2f;
            case "Epic" -> 3f;
            case "Unique" -> 4f;
            case "Legendary" -> 6f;
            case "Divin", "Mythic" -> 10f;
            default -> 0f;
        };
    }

    /** Coup direct du contexte en cours (coefficient x unite), 0 hors rune et hors attaque d'arme. */
    static float direct() {
        Ctx c = CTX.get();
        if (c == null) return 0f;
        if (c.spell() == null) return c.arme() * UNITE;
        float[] e = RuneDegats.TABLE.get(c.spell());
        return e != null ? e[0] * UNITE : 0f;
    }

    /** true si le sort est une rune de magie (Intelligence), false pour Combat / techniques martiales / inconnu. */
    static boolean magicSpell(String spellId) {
        float[] e = spellId != null ? RuneDegats.TABLE.get(spellId) : null;
        return e != null && e[1] == 0f;
    }

    // Nature du prochain coup, posee en enveloppant son montant : SpellFx.damage(..., Degats.zone(BLAST), ...).
    // Lue et effacee par le premier SpellFx.damage qui suit (Kit.hit l'efface aussi s'il ne frappe pas).
    private static final ThreadLocal<Kind> NEXT = new ThreadLocal<>();
    private static final ThreadLocal<Float> NEXT_RATIO = new ThreadLocal<>();

    /** Explosion, onde, eruption : valeur gardee, plafonnee a 1,5 coup direct. */
    public static float zone(float amount) { NEXT.set(Kind.ZONE); return amount; }

    /** Brulure, saignement, part de PV, degats stockes, execution... : inchange. */
    public static float effet(float amount) { NEXT.set(Kind.EFFET); return amount; }

    /**
     * Coup direct a bonus de mecanique (contre un mort-vivant, dans le dos, cible gelee, a distance...) : le coup vaut
     * le bareme multiplie par amount / base (le bonus garde sa proportion).
     */
    public static float rapport(float amount, float base) {
        if (base > 0f) NEXT_RATIO.set(amount / base);
        return amount;
    }

    /** Oublie la nature posee (coup annule avant d'etre porte). */
    static void clear() { NEXT.remove(); NEXT_RATIO.remove(); }

    /** Nature du coup a porter (DIRECT par defaut), effacee. */
    static Kind takeKind() {
        Kind k = NEXT.get();
        NEXT.remove();
        return k != null ? k : Kind.DIRECT;
    }

    /** Montant final d'un coup de la rune en cours selon sa nature ; inchange hors rune. */
    static float apply(float amount, Kind kind) {
        Float ratio = NEXT_RATIO.get();
        NEXT_RATIO.remove();
        float d = direct();
        if (d <= 0f || kind == null) return amount;
        float r = ratio != null ? ratio : 1f;
        return switch (kind) {
            case DIRECT -> d * r;
            case ZONE -> Math.min(amount, d * PLAFOND_ZONE * r);
            case EFFET -> amount;
        };
    }

    /** Marque un coup de la rune en cours comme magique s'il l'est (lu par CombatStatsSystem). */
    static void tag(Damage damage) {
        Ctx c = CTX.get();
        if (damage != null && c != null && magicSpell(c.spell())) MAGIC.add(damage);
    }

    /** Degats d'une rune de magie : l'Intelligence remplace la Force. */
    public static boolean isMagic(Damage damage) {
        return damage != null && MAGIC.contains(damage);
    }
}
