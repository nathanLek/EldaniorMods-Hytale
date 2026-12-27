package com.eldanior.system.ateliers;

import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.configs.StatConfig;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import org.bson.BsonDocument;
import org.bson.BsonInt32;
import org.bson.BsonString;
import org.bson.BsonValue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Rarete et bonus des objets fabriques chez les PNJ Artisans (2026-12-06, docs/plan-metiers-artisans.md § 4).
 *
 * Equipement (Armor_* / Weapon_* non empilable) : une rarete est tiree a la fabrication, avec les qualites du mod
 * (Commun &lt; Rare &lt; Epique &lt; Unique &lt; Legendaire &lt; Divin), et donne 1 a 6 bonus tires dans le lot du type d'objet. Rarete et
 * bonus sont ecrits dans les metadonnees de l'objet (EldRarete, EldBonus = « FOR:12,CRIT:1.4 ») et comptent tant que l'objet
 * est porte (4 pieces d'armure, objet en main, objet de la main secondaire) : CraftBonusSystem relit l'equipement toutes les
 * 0,5 s et StatConfig ajoute points() aux caracteristiques et flat() aux pourcentages.
 *
 * Cuisine et alchimie : meme tirage par lot, la rarete donne des exemplaires en plus (+10 % a +200 %).
 * Chances : table de base des captures, amelioree par l'avance du metier sur le niveau de la recette (30 niveaux d'avance =
 * table la meilleure).
 */
public final class CraftBonuses {

    private CraftBonuses() {}

    public static final String KEY_RARITY = "EldRarete";
    public static final String KEY_BONUS = "EldBonus";

    public static final String[] RARITY = {"Commun", "Rare", "Épique", "Unique", "Légendaire", "Divin"};
    public static final String[] RARITY_COLOR = {"#c9d4e0", "#4fa3ff", "#b36bff", "#ff8c3a", "#ffd54a", "#ff4f6e"};
    private static final float[] BASE = {50f, 35f, 10f, 4f, 0.99f, 0.01f};
    private static final float[] BEST = {25f, 40f, 20f, 10f, 4.5f, 0.5f};
    /** Multiplicateur de valeur des bonus par rarete. */
    private static final float[] MULT = {1f, 1.25f, 1.6f, 2f, 2.6f, 3.5f};
    /** Portions en plus en cuisine, en %. */
    public static final int[] FOOD_BONUS = {0, 10, 25, 50, 100, 200};

    /** Les bonus possibles. points : caracteristique (points), sinon pourcentage ajoute a la valeur finale. */
    public enum Kind {
        FOR("Force", true), VIT("Vitalité", true), END("Endurance", true), AGI("Agilité", true), INT("Intelligence", true),
        CHA("Chance", true), CRIT("Critique", false), DODGE("Esquive", false), DEF("Défense", false), DMG("Dégâts", false),
        /** Degats des sorts de rune (PassiveHooks.runeDamageMultiplier), objets de l'Arcaniste (2026-12-06). */
        SPELL("Puissance des sorts", false),
        /*
         * Protections (2026-12-06, demande de l'utilisateur) : % de degats en moins selon la cause (Server/Entity/Damage du
         * jeu), appliques dans CombatStatsSystem.applyEnduranceDefense ; plafond par cause : resistance().
         */
        RES_FEU("Protection contre le feu", false, "Fire"),
        RES_GIVRE("Protection contre le givre", false, "Ice"),
        RES_FOUDRE("Protection contre la foudre", false, "Lightning"),
        RES_POISON("Protection contre le poison", false, "Poison"),
        RES_PROJ("Protection contre les projectiles", false, "Projectile"),
        RES_CHUTE("Protection contre les chutes", false, "Fall");

        public final String label;
        public final boolean points;
        /** Cause de degats protegee (protections seulement), null sinon. */
        public final String cause;

        Kind(String label, boolean points) { this(label, points, null); }

        Kind(String label, boolean points, String cause) { this.label = label; this.points = points; this.cause = cause; }

        public boolean resist() { return cause != null; }

        /** Nom court d'une protection (« feu », « projectiles »). */
        public String shortLabel() { return resist() ? label.substring(label.lastIndexOf(' ') + 1) : label; }

        /** Valeur moyenne (avant rarete et tirage) d'un bonus sur un objet de ce niveau de recette. */
        float base(int level) {
            return switch (this) {
                case CRIT, DEF -> 0.3f + 0.03f * level;
                case DODGE -> 0.2f + 0.02f * level;
                case DMG, SPELL -> 0.5f + 0.05f * level;
                case RES_FEU, RES_GIVRE, RES_FOUDRE, RES_POISON, RES_PROJ, RES_CHUTE -> 1f + 0.08f * level;
                default -> 2f + 0.8f * level;
            };
        }

        public String format(float v) {
            return points ? "+" + Math.round(v) : "+" + String.format(Locale.FRANCE, "%.1f", v) + " %";
        }
    }

    public record Bonus(Kind kind, float value) {}

    /** Objet qui recoit une rarete et des bonus a la fabrication. */
    public static boolean isEquipment(String id) {
        if (id == null || !(id.startsWith("Armor_") || id.startsWith("Weapon_"))) return false;
        if (id.startsWith("Armor_Divin_")) return false;                        // Forge divine : objet divin, sans rarete tiree
        Item it = Item.getAssetMap().getAsset(id);
        return it != null && it.getMaxStack() <= 1;
    }

    /** Atelier dont chaque lot tire une rarete qui donne des exemplaires en plus (cuisine, alchimie). */
    public static boolean isFood(Atelier a) { return a.profession() == Profession.CUISINE || a.profession() == Profession.ALCHIMIE; }

    /** Lot de bonus possibles selon l'objet : caracteristiques, puis protections (armures et boucliers). */
    public static List<Kind> pool(String id) {
        List<Kind> out = new ArrayList<>(stats(id));
        if (!out.isEmpty()) out.addAll(protections(id));
        return out;
    }

    /**
     * Protections possibles selon l'armure (2026-12-06) : plaques = coups de loin et elements durs, cuir = chutes et poison,
     * tissu = elements ; les jambieres protegent toujours des chutes, les boucliers des projectiles et du feu.
     */
    public static List<Kind> protections(String id) {
        if (id == null) return List.of();
        List<Kind> out = new ArrayList<>();
        if (id.startsWith("Weapon_Shield")) return List.of(Kind.RES_PROJ, Kind.RES_FEU);
        if (!id.startsWith("Armor_")) return List.of();
        if (id.startsWith("Armor_Cloth_")) out.addAll(List.of(Kind.RES_FEU, Kind.RES_GIVRE, Kind.RES_FOUDRE, Kind.RES_POISON));
        else if (id.startsWith("Armor_Leather_")) out.addAll(List.of(Kind.RES_CHUTE, Kind.RES_POISON, Kind.RES_GIVRE, Kind.RES_PROJ));
        else out.addAll(List.of(Kind.RES_PROJ, Kind.RES_FEU, Kind.RES_GIVRE, Kind.RES_FOUDRE));
        if (id.endsWith("_Legs") && !out.contains(Kind.RES_CHUTE)) out.add(Kind.RES_CHUTE);
        return out;
    }

    /** Caracteristiques possibles selon l'objet. */
    public static List<Kind> stats(String id) {
        if (id == null) return List.of();
        if (id.startsWith("Weapon_Shield")) return List.of(Kind.VIT, Kind.END, Kind.DEF, Kind.FOR);
        if (isMagic(id)) return List.of(Kind.INT, Kind.SPELL, Kind.CRIT, Kind.CHA, Kind.VIT, Kind.DODGE);
        if (id.startsWith("Weapon_")) return List.of(Kind.FOR, Kind.AGI, Kind.CHA, Kind.DMG, Kind.CRIT, Kind.END);
        if (id.startsWith("Armor_Cloth_")) return List.of(Kind.INT, Kind.VIT, Kind.CHA, Kind.AGI, Kind.CRIT, Kind.DODGE);
        if (id.startsWith("Armor_Leather_")) return List.of(Kind.AGI, Kind.VIT, Kind.CHA, Kind.END, Kind.DODGE, Kind.CRIT);
        if (id.startsWith("Armor_")) return List.of(Kind.VIT, Kind.END, Kind.FOR, Kind.DEF, Kind.CHA, Kind.DMG);
        return List.of();
    }

    /** Baton, baguette ou grimoire (Arcaniste). */
    public static boolean isMagic(String id) {
        return id != null && (id.startsWith("Weapon_Staff_") || id.startsWith("Weapon_Wand_") || id.startsWith("Weapon_Spellbook_"));
    }

    /** Phrase de la fenetre « Fabrication terminee », selon la rarete. */
    public static final String[] FLAVOR = {"Du travail solide.", "Du beau travail.", "Une pièce remarquable.",
            "Une pièce unique en son genre.", "On en parlera longtemps.", "Les dieux eux-mêmes l'envieraient."};

    /** Chances de chaque rarete en %, selon l'avance du metier (profLevel) sur la recette (recipeLevel). */
    public static float[] chances(int recipeLevel, int profLevel) {
        float t = Math.max(0f, Math.min(1f, (profLevel - recipeLevel) / 30f));
        float[] out = new float[RARITY.length];
        for (int i = 0; i < out.length; i++) out[i] = BASE[i] + (BEST[i] - BASE[i]) * t;
        return out;
    }

    public static int rollRarity(int recipeLevel, int profLevel) {
        float[] c = chances(recipeLevel, profLevel);
        float r = ThreadLocalRandom.current().nextFloat() * 100f;
        for (int i = c.length - 1; i > 0; i--) {                                     // du plus rare au moins rare
            if (r < c[i]) return i;
            r -= c[i];
        }
        return 0;
    }

    /** Tire rarity + 1 bonus dans le lot (sans doublon tant que le lot le permet). */
    public static List<Bonus> rollBonuses(String id, int level, int rarity) {
        List<Kind> pool = new ArrayList<>(pool(id));
        List<Bonus> out = new ArrayList<>();
        if (pool.isEmpty()) return out;
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        List<Kind> left = new ArrayList<>(pool);
        for (int i = 0; i <= rarity; i++) {
            if (left.isEmpty()) left.addAll(pool);
            Kind k = left.remove(rnd.nextInt(left.size()));
            float v = k.base(level) * MULT[rarity] * (0.8f + 0.4f * rnd.nextFloat());
            v = k.points ? Math.max(1, Math.round(v)) : Math.max(0.1f, Math.round(v * 10f) / 10f);
            out.add(new Bonus(k, v));
        }
        return out;
    }

    /** Fourchette d'un bonus pour la fiche (« +5 à +11 »), toutes raretes confondues. */
    public static String range(Kind k, int level) {
        float lo = k.base(level) * MULT[0] * 0.8f, hi = k.base(level) * MULT[MULT.length - 1] * 1.2f;
        return k.points ? "+" + Math.max(1, Math.round(lo)) + " à +" + Math.round(hi)
                : "+" + String.format(Locale.FRANCE, "%.1f", Math.max(0.1f, lo)) + " à " + String.format(Locale.FRANCE, "%.1f", hi) + " %";
    }

    /**
     * Qualite du jeu montree pour chaque rarete (fond de la case, couleur du nom, cadre de l'infobulle). Commun : celle de
     * l'objet. Unique et Divin sont des qualites du mod (Server/Item/Qualities).
     */
    private static final String[] QUALITY = {null, "Rare", "Epic", "Unique", "Legendary", "Divin"};

    /** Index de la qualite du jeu d'une rarete, -1 pour Commun (l'objet garde la sienne). */
    public static int qualityIndex(int rarity) {
        if (rarity <= 0 || rarity >= QUALITY.length) return -1;
        try {
            int i = com.hypixel.hytale.server.core.asset.type.item.config.ItemQuality.getAssetMap().getIndex(QUALITY[rarity]);
            return i >= 0 ? i : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    /**
     * L'objet fabrique, avec sa rarete et ses bonus (2026-12-06, demande de l'utilisateur : « des casques de bronze de raretes
     * differentes se ressemblent tous ») : metadonnees du mod (EldRarete, EldBonus), qualite de la pile (withQuality : fond de
     * la case et couleur du nom selon la rarete, a partir de Rare) et infobulle propre a la pile (metadonnee ItemDisplay du
     * jeu : nom de l'objet, puis rarete et bonus en description).
     */
    public static ItemStack stamp(ItemStack stack, int rarity, List<Bonus> bonuses) {
        StringBuilder sb = new StringBuilder();
        for (Bonus b : bonuses) {
            if (sb.length() > 0) sb.append(',');
            sb.append(b.kind().name()).append(':').append(b.kind().points ? String.valueOf(Math.round(b.value())) : String.valueOf(b.value()));
        }
        ItemStack s = stack.withMetadata(KEY_RARITY, new BsonInt32(rarity)).withMetadata(KEY_BONUS, new BsonString(sb.toString()));
        return dress(s, rarity, bonuses);
    }

    /** Qualite et infobulle d'un objet fabrique (rarete et bonus deja connus). */
    private static ItemStack dress(ItemStack s, int rarity, List<Bonus> bonuses) {
        int q = qualityIndex(rarity);
        if (q >= 0) s = s.withQuality(q);
        Item it = s.getItem();
        if (it == null) return s;
        StringBuilder d = new StringBuilder("Fabriqué par un artisan  ·  ").append(RARITY[Math.max(0, rarity)]);
        for (Bonus b : bonuses) d.append('\n').append(b.kind().format(b.value())).append(' ').append(b.kind().label);
        d.append("\n(bonus actifs quand l'objet est porté)");
        var display = new com.hypixel.hytale.server.core.asset.type.item.config.metadata.ItemDisplayMetadata(
                it.getTranslationMessage(), com.hypixel.hytale.server.core.Message.raw(d.toString()).color(RARITY_COLOR[Math.max(0, rarity)]));
        return s.withMetadata(com.hypixel.hytale.server.core.asset.type.item.config.metadata.ItemDisplayMetadata.KEYED_CODEC, display);
    }

    /**
     * Objet fabrique avant le 2026-12-06 (rarete et bonus sans qualite ni infobulle) : sa version a jour, null s'il n'y a rien
     * a changer.
     */
    public static ItemStack refreshed(ItemStack st) {
        int r = rarityOf(st);
        if (r < 0) return null;
        BsonDocument md = com.eldanior.system.util.ItemMeta.of(st);
        boolean hasDisplay = md != null && md.containsKey(com.hypixel.hytale.server.core.asset.type.item.config.metadata.ItemDisplayMetadata.KEY);
        int q = qualityIndex(r);
        boolean qualityOk = q < 0 || st.getQualityIndex() == q;
        if (hasDisplay && qualityOk) return null;
        return dress(st, r, parse(bonusText(st)));
    }

    /** Rarete d'un objet fabrique, -1 sinon. */
    public static int rarityOf(ItemStack st) {
        BsonDocument md = st != null ? com.eldanior.system.util.ItemMeta.of(st) : null;
        BsonValue v = md != null ? md.get(KEY_RARITY) : null;
        return v != null && v.isInt32() ? Math.max(0, Math.min(RARITY.length - 1, v.asInt32().getValue())) : -1;
    }

    /** Texte des bonus d'un objet (« FOR:12,CRIT:1.4 »), vide sinon. */
    public static String bonusText(ItemStack st) {
        BsonDocument md = st != null ? com.eldanior.system.util.ItemMeta.of(st) : null;
        BsonValue v = md != null ? md.get(KEY_BONUS) : null;
        return v != null && v.isString() ? v.asString().getValue() : "";
    }

    public static List<Bonus> parse(String s) {
        List<Bonus> out = new ArrayList<>();
        if (s == null || s.isBlank()) return out;
        for (String part : s.split(",")) {
            String[] f = part.split(":");
            if (f.length != 2) continue;
            try { out.add(new Bonus(Kind.valueOf(f[0]), Float.parseFloat(f[1]))); } catch (IllegalArgumentException ignored) { }
        }
        return out;
    }

    /** « Rare : +12 Force, +1,4 % Critique ». */
    public static String describe(int rarity, List<Bonus> bonuses) {
        StringBuilder sb = new StringBuilder(RARITY[Math.max(0, rarity)]);
        for (int i = 0; i < bonuses.size(); i++) {
            Bonus b = bonuses.get(i);
            sb.append(i == 0 ? " : " : ", ").append(b.kind().format(b.value())).append(' ').append(b.kind().label);
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ application aux stats

    /** Somme des bonus portes, indexee par Kind.ordinal(), d'apres les textes EldBonus de l'equipement porte. */
    public static float[] sum(List<String> texts) {
        float[] out = new float[Kind.values().length];
        for (String t : texts) for (Bonus b : parse(t)) out[b.kind().ordinal()] += b.value();
        return out;
    }

    /** Points de caracteristique apportes par l'equipement fabrique porte (StatConfig.getTotalPoints). */
    public static int points(StatConfig stat, PlayerLevelData data) {
        float[] b = data != null ? data.getCraftBonuses() : null;
        if (b == null) return 0;
        Kind k = switch (stat) {
            case VITALITY -> Kind.VIT;
            case INTELLIGENCE, INTELLIGENCE_DAMAGE -> Kind.INT;
            case ENDURANCE, ENDURANCE_DEFENSE -> Kind.END;
            case STRENGTH_DAMAGE -> Kind.FOR;
            case AGILITY_SPEED, AGILITY_JUMP, AGILITY_FALL_RESISTANCE, DODGE_CHANCE, DETECTION_RANGE, STEALTH_DETECTION -> Kind.AGI;
            case LUCK_CRITICAL, LUCK_LOOT, LUCK_EVENT, THREAT_AWARENESS, LOW_LIGHT_VISIBILITY, TRACKING_EVIDENCE -> Kind.CHA;
        };
        return Math.round(b[k.ordinal()]);
    }

    /** Plafond des protections cumulees : 60 % (chutes : 80 %). */
    public static final float RESIST_CAP = 60f, FALL_CAP = 80f;

    /** Part des degats de cette cause evitee par l'equipement fabrique porte (0 a 0,8). */
    public static float resistance(PlayerLevelData data, String causeId) {
        float[] b = data != null ? data.getCraftBonuses() : null;
        if (b == null || causeId == null) return 0f;
        for (Kind k : Kind.values()) {
            if (k.cause == null || !k.cause.equalsIgnoreCase(causeId) || k.ordinal() >= b.length) continue;
            float cap = k == Kind.RES_CHUTE ? FALL_CAP : RESIST_CAP;
            return Math.max(0f, Math.min(cap, b[k.ordinal()])) / 100f;
        }
        return 0f;
    }

    /** Puissance des sorts portee, en % (sorts de rune). */
    public static float spellPower(PlayerLevelData data) {
        float[] b = data != null ? data.getCraftBonuses() : null;
        return b == null ? 0f : b[Kind.SPELL.ordinal()];
    }

    /** Pourcentages ajoutes a la valeur finale (StatConfig.getFinalValue). */
    public static float flat(StatConfig stat, PlayerLevelData data) {
        float[] b = data != null ? data.getCraftBonuses() : null;
        if (b == null) return 0f;
        return switch (stat) {
            case LUCK_CRITICAL -> b[Kind.CRIT.ordinal()];
            case DODGE_CHANCE -> b[Kind.DODGE.ordinal()];
            case ENDURANCE_DEFENSE -> b[Kind.DEF.ordinal()];
            case STRENGTH_DAMAGE, INTELLIGENCE_DAMAGE -> b[Kind.DMG.ordinal()];
            default -> 0f;
        };
    }
}
