package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.classes.definitions.luo.VoieMartiale;
import com.eldanior.system.config.Effects.EffectsManager;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.eldanior.system.util.Inv;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Consommables de cultivation (2026-12-20, docs/plan-magic-emperor.md § 9, scripts/consommables/elixirs_catalogue.py) : pilules,
 * herbes, tresors, liquides, encens, talismans. L'objet tenu se prend en maintenant le clic droit 1 s (Root_Elixir_Prendre), puis
 * le sort Elixir applique son effet et le consomme ; un refus (deja pris, mauvais palier, pas de cible...) le laisse dans la main.
 *
 * Etat sauvegarde dans PlayerLevelData.elixirs (« cle=valeur;... ») : fins des effets chiffres (t.&lt;Cle>), derniere pilule de
 * percee (perce), derniere purification (purif), ginsengs millenaire et de dix mille ans pris (g1000, g10000), ecailles avalees.
 * Branchements : StatConfig (Vin, Sang Aile), StatCalculator (vie et endurance permanentes des ginsengs), Statuts (signature,
 * cout des runes, degats de feu recus, immunites), MeditationMartiale (Rosee de Lune, encens), RuneAuraSystem (Dissimulation),
 * RuneSpellRuntime (une technique Unique ou Legendaire coupe la Dissimulation).
 * Limites : la vitesse d'attaque de la Pilule du Sang Sauvage est comptee en degats ; « degats de feu » des Pilules Yang et de
 * l'Herbe Sang-de-Dragon = degats elementaires ; le garde lie du Ver du Serment est une copie du PNJ (role de clone de combat).
 */
public final class Elixirs {

    private Elixirs() {}

    private static final long MIN = 60_000L, HOUR = 60 * MIN, DAY = 24 * HOUR, WEEK = 7 * DAY;
    private static final String FX_TAKE = "Apollo_Heal_Pulse", FX_GOLD = "Gilgamesh_Sword_Burst", FX_SMOKE = "Eldanior_Pas_Celeste";
    private static final String FX_BOOM = "Explosion_Big", FX_POISON = "Eldanior_Pas_Celeste";
    private static final String SFX_TAKE = "SFX_Potion_Drink_Success", SFX_BOOM = "SFX_Explosion_Boomshroom";
    private static final String GUARD_ROLE = "Eldanior_Clone_Lumiere", GUARD_WEAPON = "Weapon_Sword_Iron";

    // ========================================================================================= etat sauvegarde

    static Map<String, Long> read(PlayerLevelData d) {
        Map<String, Long> m = new HashMap<>();
        String s = d != null ? d.getElixirs() : null;
        if (s == null || s.isEmpty()) return m;
        for (String kv : s.split(";")) {
            int i = kv.indexOf('=');
            if (i <= 0) continue;
            try { m.put(kv.substring(0, i), Long.parseLong(kv.substring(i + 1))); } catch (NumberFormatException ignored) { }
        }
        return m;
    }

    static void write(PlayerLevelData d, Map<String, Long> m) {
        long now = System.currentTimeMillis();
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Long> e : m.entrySet()) {
            if (e.getKey().startsWith("t.") && e.getValue() <= now) continue;          // effets finis : oublies
            if (sb.length() > 0) sb.append(';');
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        d.setElixirs(sb.toString());
    }

    static long get(PlayerLevelData d, String k) { return read(d).getOrDefault(k, 0L); }

    static void put(PlayerLevelData d, String k, long v) { Map<String, Long> m = read(d); m.put(k, v); write(d, m); }

    /** true si l'effet chiffre de ce consommable est en cours (cle = fin de l'identifiant de l'objet). */
    static boolean active(PlayerLevelData d, String key) { return get(d, "t." + key) > System.currentTimeMillis(); }

    // ========================================================================================= branchements (publics)

    /** Multiplicateur d'une stat (StatConfig) : Vin des Cent Fruits, Pilule du Sang Aile. */
    public static float statMultiplier(PlayerLevelData d, String stat) {
        if (d == null || d.getElixirs() == null || d.getElixirs().isEmpty()) return 1f;
        float m = 1f;
        if (active(d, "VinCentFruits")) {
            if ("STRENGTH_DAMAGE".equals(stat)) m *= 1.10f;
            if ("LUCK_CRITICAL".equals(stat)) m *= 0.90f;
        }
        if ("AGILITY_JUMP".equals(stat) && active(d, "SangAile")) m *= 1.20f;
        return m;
    }

    /** Signature (StatutTickSystem) : change quand un effet qui touche les stats commence ou finit. */
    public static String signature(PlayerLevelData d) {
        if (d == null || d.getElixirs() == null || d.getElixirs().isEmpty()) return "";
        return (active(d, "VinCentFruits") ? "V" : "") + (active(d, "SangAile") ? "S" : "") + permHealth(d) + "/" + permStamina(d);
    }

    /** Vie maximale permanente des ginsengs (multiplicateur, StatCalculator). */
    public static float permHealth(PlayerLevelData d) {
        if (d == null) return 1f;
        Map<String, Long> m = read(d);
        return 1f + (m.containsKey("g1000") ? 0.02f : 0f) + (m.containsKey("g10000") ? 0.05f : 0f);
    }

    /** Endurance maximale permanente du ginseng de dix mille ans (multiplicateur, StatCalculator). */
    public static float permStamina(PlayerLevelData d) { return d != null && read(d).containsKey("g10000") ? 1.05f : 1f; }

    /** Part du cout de mana des runes en plus (negative = en moins) : Pilule d'Eveil des Meridiens -15 %. */
    public static float runeCostExtra(PlayerLevelData d) { return d != null && active(d, "EveilMeridiens") ? -0.15f : 0f; }

    /** Degats recus : Pilule Yin = -30 % de degats de feu. */
    public static float damageTakenMultiplier(PlayerLevelData d, String causeId) {
        if (d == null || causeId == null || !active(d, "Yin")) return 1f;
        return causeId.contains("Fire") || causeId.contains("Burn") || causeId.contains("Lava") ? 0.7f : 1f;
    }

    /** Gains de la meditation martiale : Rosee de Lune x1,5, encens proche x1,5 ou x2. */
    public static float meditationMultiplier(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerLevelData d = MartialKi.data(ref, store);
        float m = d != null && active(d, "RoseeLune") ? 1.5f : 1f;
        Vector3d p = SpellFx.position(ref, store);
        float best = 1f;
        long now = System.currentTimeMillis();
        if (p != null)
            for (Incense z : INCENSE.values()) if (z.end > now && z.pos.distance(p) <= 4.0) best = Math.max(best, z.mult);
        return m * best;
    }

    private static final Map<UUID, Long> HIDDEN = new ConcurrentHashMap<>();

    /** Pilule de Dissimulation du Souffle : l'aura de ce joueur n'impose plus de soumission. */
    public static boolean hidden(UUID uuid) {
        Long end = uuid != null ? HIDDEN.get(uuid) : null;
        if (end == null) return false;
        if (end > System.currentTimeMillis()) return true;
        HIDDEN.remove(uuid);
        return false;
    }

    /** Une technique Unique ou Legendaire lancee coupe la Dissimulation (RuneSpellRuntime). */
    static void onTechnique(UUID uuid, String spellId) {
        if (uuid == null || !HIDDEN.containsKey(uuid)) return;
        var item = com.hypixel.hytale.server.core.asset.type.item.config.Item.getAssetMap().getAsset("Rune_" + spellId);
        if (item == null) return;
        var q = com.hypixel.hytale.server.core.asset.type.item.config.ItemQuality.getAssetMap().getAsset(item.getQualityIndex());
        String id = q != null ? q.getId() : "";
        if ("Unique".equals(id) || "Legendary".equals(id) || "Legendaire".equals(id)) HIDDEN.remove(uuid);
    }

    /** Statut que ce joueur ne peut pas recevoir (immunites des pilules et herbes), sinon false. */
    private static final Map<UUID, Map<StatutType, Long>> IMMUNE = new ConcurrentHashMap<>();

    public static boolean immune(UUID uuid, StatutType t) {
        Map<StatutType, Long> m = uuid != null ? IMMUNE.get(uuid) : null;
        Long end = m != null ? m.get(t) : null;
        return end != null && end > System.currentTimeMillis();
    }

    private static void immunize(UUID uuid, StatutType t, long ms) {
        if (uuid != null) IMMUNE.computeIfAbsent(uuid, _ -> new ConcurrentHashMap<>()).put(t, System.currentTimeMillis() + ms);
    }

    /** Deconnexion : etat non sauvegarde oublie. */
    public static void forget(UUID uuid) {
        if (uuid == null) return;
        HIDDEN.remove(uuid);
        IMMUNE.remove(uuid);
        INCENSE.remove(uuid);
    }

    // ========================================================================================= le sort de prise

    /** Fin de la prise (1 s de clic droit maintenu) : effet de l'objet tenu, puis il est consomme. */
    public static final class Prendre implements RuneSpell {
        @Override public String id() { return "Elixir"; }

        @Override
        public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Player player = store.getComponent(caster, Player.getComponentType());
            if (player == null || player.getReference() == null) return null;
            short slot = Inv.of(player).getActiveHotbarSlot();
            InventoryComponent hotbarSection = store.getComponent(caster, InventoryComponent.Hotbar.getComponentType());
            if (slot < 0 || hotbarSection == null) return null;
            ItemContainer hotbar = hotbarSection.getInventory();
            ItemStack held = hotbar.getItemStack(slot);
            if (held == null || held.isEmpty()) return null;
            PlayerLevelData data = MartialKi.data(caster, store);
            if (data == null) return null;
            Ctx c = new Ctx(caster, store, cb, data);
            String id = held.getItemId();
            boolean used;
            try {
                used = apply(id, c);
            } catch (Exception e) {
                EldaniorLogger.error("Elixirs: " + id, e);
                return null;
            }
            if (!used) return null;
            com.eldanior.system.titles.Counters.add(data, "elixir", 1);          // titre Corps de Diamant (2026-12-20)
            if (held.getQuantity() > 1) hotbar.setItemStackForSlot(slot, held.withQuantity(held.getQuantity() - 1));
            else hotbar.removeItemStackFromSlot(slot);
            hotbarSection.markDirty();
            if (c.pos != null && c.fx) {
                SpellFx.fx(FX_TAKE, c.pos, 0.8f, store, cb);
                SpellFx.sound(SFX_TAKE, c.pos, cb);
            }
            return c.instance;
        }
    }

    /** Contexte d'une prise. */
    private static final class Ctx {
        final Ref<EntityStore> caster;
        final Store<EntityStore> store;
        final CommandBuffer<EntityStore> cb;
        final PlayerLevelData data;
        final UUID uuid;
        final Vector3d pos;
        final World world;
        final long now = System.currentTimeMillis();
        RuneSpell.Instance instance;
        boolean fx = true;

        Ctx(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb, PlayerLevelData data) {
            this.caster = caster; this.store = store; this.cb = cb; this.data = data;
            this.uuid = SpellFx.uuid(caster, store);
            this.pos = SpellFx.position(caster, store);
            this.world = SpellFx.world(store);
        }

        void ok(String text) { MartialKi.notify(caster, store, "<color:gold>" + text + "</color>", NotificationStyle.Success); }

        boolean no(String text) { MartialKi.notify(caster, store, "<color:orange>" + text + "</color>", NotificationStyle.Warning); return false; }

        void timed(String key, long ms) {
            put(data, "t." + key, now + ms);
            if (EffectsManager.getEffectAsset("Eld_Elixir_" + key) != null)
                EffectsManager.applyCustomEffect(caster, "Eld_Elixir_" + key, ms / 1000f,
                        com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior.OVERWRITE, store);
        }

        void remove(StatutType... types) { for (StatutType t : types) Statuts.remove(caster, store, t); }

        void stat(int index, float pctOfMax) { SpellFx.restore(caster, index, pctOfMax, store); }
    }

    // ========================================================================================= effets

    private static boolean apply(String id, Ctx c) {
        String key = id.startsWith("Eldanior_") && id.indexOf('_', 9) > 0 ? id.substring(id.indexOf('_', 9) + 1) : id;
        int health = DefaultEntityStatTypes.getHealth(), mana = DefaultEntityStatTypes.getMana(), stamina = DefaultEntityStatTypes.getStamina();
        switch (id) {
            // ------------------------------------------------------------ pilules de soin et de combat
            case "Eldanior_Pilule_DragonYang" -> { c.instance = new Regen(c.caster, health, 0.15f, 5_000, false); c.stat(mana, 0.10f); }
            case "Eldanior_Pilule_SangAile" -> { c.stat(stamina, 0.30f); c.timed(key, MIN); recalc(c); }
            case "Eldanior_Pilule_RetourYang" -> { c.instance = new Regen(c.caster, health, 0.30f, 10_000, true); }
            case "Eldanior_Pilule_Yang" -> {
                c.remove(StatutType.GEL, StatutType.VULN_GLACE);
                immunize(c.uuid, StatutType.GEL, 2 * MIN);
                c.timed(key, 2 * MIN);
            }
            case "Eldanior_Pilule_SangSauvage" -> {
                c.timed(key, 30_000);
                c.instance = new Later(c.caster, 30_000, (r, s, _) -> Statuts.apply(r, s, StatutType.EPUISE, 15, 2, null));
            }
            case "Eldanior_Pilule_EspritOriginel" -> { c.stat(mana, 0.60f); c.timed(key, 30_000); c.instance = new Regen(c.caster, mana, 0.60f, 30_000, false); }
            case "Eldanior_Pilule_RetourAme" -> {
                c.remove(StatutType.PEUR, StatutType.AVEUGLE, StatutType.EMBRUME, StatutType.SILENCE, StatutType.OUBLI);
                immunize(c.uuid, StatutType.PEUR, MIN);
            }
            case "Eldanior_Pilule_AtteinteCiel" -> {
                c.remove(StatutType.DESARME, StatutType.ARMURE_BRISEE, StatutType.SAIGNEMENT, StatutType.AFFAIBLI, StatutType.EPUISE);
                c.instance = new Regen(c.caster, health, 0.40f, 4_000, false);
                xp(c, 200);
            }
            case "Eldanior_Pilule_AmeNaissante" -> {
                for (StatutType t : StatutType.values()) if (t.isMalediction()) { Statuts.remove(c.caster, c.store, t); immunize(c.uuid, t, 10 * MIN); }
                c.ok("Votre âme renaît : toutes les malédictions sont levées.");
            }
            // ------------------------------------------------------------ pilules de percee (une par 24 h reelles)
            case "Eldanior_Pilule_Fondation" -> { return breakthrough(c, 1, 3, false); }
            case "Eldanior_Pilule_TrempeOs" -> { return breakthrough(c, 4, 6, true); }
            case "Eldanior_Pilule_CondensationAme" -> { return breakthrough(c, 7, 8, false); }
            // ------------------------------------------------------------ nouvelles pilules
            case "Eldanior_Pilule_Yin" -> { c.remove(StatutType.VULN_FEU); c.timed(key, 3 * MIN); Kit.healPct(c.caster, 0.10f, c.store); }
            case "Eldanior_Pilule_Dissimulation" -> {
                HIDDEN.put(c.uuid, c.now + 30 * MIN);
                c.timed(key, 30 * MIN);
                c.ok("Votre souffle se cache : votre aura n'impose plus rien pendant 30 min.");
            }
            case "Eldanior_Pilule_EveilMeridiens" -> c.timed(key, 10 * MIN);
            case "Eldanior_Pilule_SangDragon" -> c.timed(key, 10 * MIN);
            case "Eldanior_Pilule_PurificationMoelle" -> { return purify(c); }
            case "Eldanior_Pilule_PhenixRenaissant" -> {
                if (RuneSpellRuntime.find(c.uuid, Phoenix.class) != null) return c.no("Une Pilule du Phénix vous protège déjà.");
                c.timed(key, HOUR);
                c.instance = new Phoenix(c.caster, c.now + HOUR);
                c.ok("Le phénix veille sur vous pendant 1 h.");
            }
            // ------------------------------------------------------------ herbes et racines
            case "Eldanior_Herbe_Ginseng100" -> c.instance = new Regen(c.caster, health, 0.20f, 10_000, false);
            case "Eldanior_Herbe_Ginseng500" -> { c.instance = new Regen(c.caster, health, 0.35f, 10_000, false); c.stat(stamina, 0.10f); }
            case "Eldanior_Herbe_Ginseng1000" -> {
                if (!read(c.data).containsKey("g1000")) {
                    put(c.data, "g1000", c.now);
                    recalc(c);
                    c.ok("Ginseng millénaire : +2 % de vie maximale pour toujours.");
                } else c.stat(health, 1f);
            }
            case "Eldanior_Herbe_Ginseng10000" -> {
                if (!read(c.data).containsKey("g10000")) {
                    put(c.data, "g10000", c.now);
                    recalc(c);
                    c.ok("Ginseng de dix mille ans : +5 % de vie et d'endurance maximales pour toujours.");
                } else { c.stat(health, 1f); c.stat(mana, 1f); c.stat(stamina, 1f); }
            }
            case "Eldanior_Herbe_LingzhiPourpre" -> {
                List<StatutType> curses = new ArrayList<>();
                for (StatutType t : StatutType.values()) if (t.isMalediction() && t != StatutType.SCEAU_MORT && Statuts.has(c.data, t)) curses.add(t);
                if (curses.isEmpty()) return c.no("Aucune malédiction à lever.");
                StatutType t = curses.get(ThreadLocalRandom.current().nextInt(curses.size()));
                Statuts.remove(c.caster, c.store, t);
                c.ok(t.def().nom + " est levée.");
            }
            case "Eldanior_Herbe_LotusNeiges" -> { immunize(c.uuid, StatutType.GEL, 10 * MIN); c.timed(key, 10 * MIN); }
            case "Eldanior_Herbe_SangDeDragon" -> c.timed(key, 5 * MIN);
            case "Eldanior_Herbe_FleurAutreRive" -> {
                Kit.drainHp(c.caster, Kit.maxHp(c.caster, c.store) * 0.10f, c.store);
                c.instance = new Reveal(c.caster, c.now + MIN);
                c.ok("Vos yeux voient l'autre rive : les invisibles se révèlent pendant 60 s.");
            }
            case "Eldanior_Herbe_FruitEspritRouge" -> c.stat(mana, 0.50f);
            case "Eldanior_Herbe_ChampignonYin" -> {
                Kit.buff(c.caster, Kit.INVIS, 30, c.cb);
                c.instance = new Later(c.caster, 30_000, (r, s, _) -> Statuts.apply(r, s, StatutType.EMBRUME, 15, 1, null));
            }
            case "Eldanior_Herbe_GraineLotusDore" -> { return passiveUp(c, PassiveSkill.TYRANT_BODY); }
            // ------------------------------------------------------------ tresors
            case "Eldanior_Tresor_NoyauBete_1" -> xp(c, 10);
            case "Eldanior_Tresor_NoyauBete_2" -> xp(c, 40);
            case "Eldanior_Tresor_NoyauBete_3" -> xp(c, 120);
            case "Eldanior_Tresor_NoyauBete_4" -> xp(c, 300);
            case "Eldanior_Tresor_NoyauBete_5" -> xp(c, 500);
            case "Eldanior_Tresor_EcailleInversee" -> {
                long n = get(c.data, "ecailles");
                if (n >= 3) return c.no("Votre corps a déjà absorbé trois Écailles Inversées.");
                if (!passiveUp(c, PassiveSkill.DRAGON_SCALES)) return false;
                put(c.data, "ecailles", n + 1);
            }
            case "Eldanior_Tresor_LaitPierre" -> { c.stat(mana, 1f); c.stat(stamina, 1f); c.remove(StatutType.EPUISE); }
            // ------------------------------------------------------------ liquides, encens, talismans, objets lances
            case "Eldanior_Elixir_RoseeLune" -> c.timed(key, 10 * MIN);
            case "Eldanior_Elixir_VinCentFruits" -> { c.timed(key, 10 * MIN); recalc(c); }
            case "Eldanior_Elixir_EncensApaisant", "Eldanior_Elixir_EncensLotus" -> {
                if (c.pos == null) return false;
                Incense z = new Incense(new Vector3d(c.pos), c.now + 10 * MIN, id.endsWith("Lotus") ? 2f : 1.5f);
                INCENSE.put(c.uuid, z);
                c.instance = new IncenseFx(c.caster, z);
                c.ok("L'encens fume : 10 min de méditation renforcée à 4 blocs.");
            }
            case "Eldanior_Elixir_TalismanGarde" -> { c.timed(key, 5 * MIN); c.instance = new Talisman(c.caster, c.now + 5 * MIN); }
            case "Eldanior_Elixir_JadeFuite" -> { c.instance = new Jade(c.caster, c.uuid, c.now + 3_000); c.ok("Le jade se brise : ne bougez plus pendant 3 s."); }
            case "Eldanior_Elixir_PoudreCinqVenins" -> {
                Vector3d at = Kit.aim(c.caster, c.store, 12);
                if (at == null) return c.no("Visez un point à 12 blocs au plus.");
                c.instance = new Cloud(c.caster, at, c.now + 8_000);
            }
            case "Eldanior_Elixir_SouffleDragon" -> { return dragonBreath(c); }
            case "Eldanior_Elixir_VerSerment" -> { return oath(c); }
            default -> { return false; }
        }
        return true;
    }

    /** Pilule de percee : +2 % de l'experience du niveau, pour un palier de la voie martiale ; une par 24 h reelles. */
    private static boolean breakthrough(Ctx c, int minTier, int maxTier, boolean bones) {
        int tier = VoieMartiale.tier(c.data);
        if (tier < minTier || tier > maxTier)
            return c.no("Cette pilule sert aux paliers " + VoieMartiale.rank(minTier) + " à " + VoieMartiale.rank(maxTier) + " de la voie martiale.");
        long last = get(c.data, "perce");
        if (c.now - last < DAY) {                                                      // toxicite : la deuxieme ne donne rien
            Statuts.apply(c.caster, c.store, StatutType.MANA_FELE, 20 * 60, 1, null);
            MartialKi.notify(c.caster, c.store, "<color:red>Trop de pilules de percée : la toxicité fêle votre mana.</color>", NotificationStyle.Danger);
            return true;
        }
        put(c.data, "perce", c.now);
        if (bones) immunize(c.uuid, StatutType.PESTE, 10 * MIN);
        xpPct(c, 0.02f);
        c.ok("Percée : votre énergie se condense (+2 % de l'expérience du niveau).");
        return true;
    }

    /** Pilule de Purification de la Moelle : caracteristiques et talents rendus, une fois par semaine reelle. */
    private static boolean purify(Ctx c) {
        long last = get(c.data, "purif");
        if (c.now - last < WEEK) {
            long h = (WEEK - (c.now - last) + HOUR - 1) / HOUR;
            return c.no("Votre moelle se remet encore de la dernière purification : " + (h >= 24 ? (h / 24) + " j" : h + " h") + ".");
        }
        put(c.data, "purif", c.now);
        var type = EldaniorSystem.get().getPlayerLevelDataType();
        Ref<EntityStore> ref = c.caster;
        c.cb.run(s -> {
            PlayerLevelData d = ref.isValid() ? s.getComponent(ref, type) : null;
            if (d == null) return;
            PlayerLevelData copy = (PlayerLevelData) d.clone();
            if (copy == null) return;
            int refund = (copy.getStrength() - 1) + (copy.getEndurance() - 1) + (copy.getAgility() - 1) + (copy.getVitality() - 1)
                    + (copy.getIntelligence() - 1) + (copy.getLuck() - 1);
            copy.setStrength(1); copy.setEndurance(1); copy.setAgility(1); copy.setVitality(1); copy.setIntelligence(1); copy.setLuck(1);
            copy.setAttributePoints(copy.getAttributePoints() + Math.max(0, refund));
            com.eldanior.system.classes.talents.Talents.reset(copy, com.eldanior.system.classes.ClassManager.get(copy.getPlayerClassId()));
            s.putComponent(ref, type, copy);
            com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(ref, s, copy);
        });
        c.ok("Moelle purifiée : vos points de caractéristiques et de talents vous sont rendus.");
        return true;
    }

    /** Passif de serie appris au premier rang, ou monte d'un rang ; false (refus) au rang maximal ou sans place. */
    private static boolean passiveUp(Ctx c, PassiveSkill p) {
        int rank = c.data.getLearnedRank(p.name());
        if (rank >= p.getMaxRank()) return c.no(p.getDisplayName() + " est déjà à son rang maximal.");
        int target = rank <= 0 ? p.getMinRank() : rank + 1;
        var type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData copy = (PlayerLevelData) c.data.clone();
        if (copy == null) return false;
        var res = copy.learnPassive(p, target);
        if (res == PlayerLevelData.LearnResult.LIMIT) return c.no("Vous ne pouvez plus apprendre de nouveau passif.");
        if (res == PlayerLevelData.LearnResult.ALREADY) return c.no(p.getDisplayName() + " : votre classe vous le donne déjà à ce rang.");
        Ref<EntityStore> ref = c.caster;
        c.cb.run(s -> {
            PlayerLevelData d = ref.isValid() ? s.getComponent(ref, type) : null;
            if (d == null) return;
            PlayerLevelData cp = (PlayerLevelData) d.clone();
            if (cp == null) return;
            cp.learnPassive(p, target);
            s.putComponent(ref, type, cp);
            com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(ref, s, cp);
        });
        c.ok(p.getDisplayName() + (rank <= 0 ? " appris." : " monte d'un rang."));
        return true;
    }

    /** Experience gagnee (points), ecrite au vidage du tampon. */
    private static void xp(Ctx c, int points) { giveXp(c.caster, points, 0f, c.cb); }

    private static void xpPct(Ctx c, float pct) { giveXp(c.caster, 1, pct, c.cb); }

    private static void giveXp(Ref<EntityStore> ref, int points, float pct, CommandBuffer<EntityStore> cb) {
        var type = EldaniorSystem.get().getPlayerLevelDataType();
        cb.run(s -> {
            PlayerLevelData data = ref.isValid() ? s.getComponent(ref, type) : null;
            if (data == null) return;
            PlayerLevelData copy = (PlayerLevelData) data.clone();
            if (copy == null) return;
            int before = copy.getLevel();
            copy.addExperience(Math.max(points, Math.round(copy.getRequiredExperience() * pct)));
            s.putComponent(ref, type, copy);
            PlayerRef player = s.getComponent(ref, PlayerRef.getComponentType());
            if (copy.getLevel() > before) {
                com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(ref, s, copy);
                if (player != null) com.eldanior.system.Leveling.utils.NotificationHelper.showLevelUpTitle(player, copy.getLevel());
            }
        });
    }

    /** Stats recalculees au vidage du tampon (vie permanente, Vin, saut). */
    private static void recalc(Ctx c) {
        Ref<EntityStore> ref = c.caster;
        var type = EldaniorSystem.get().getPlayerLevelDataType();
        c.cb.run(s -> {
            PlayerLevelData d = ref.isValid() ? s.getComponent(ref, type) : null;
            if (d != null) com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(ref, s, d);
        });
    }

    /** Pilule du Souffle du Dragon : explosion de 8 blocs au point vise, 900 degats de feu, brulure 5 s, herbe brulee. */
    private static boolean dragonBreath(Ctx c) {
        Vector3d at = Kit.aim(c.caster, c.store, 16);
        if (at == null) return c.no("Visez un point à 16 blocs au plus.");
        SpellFx.fx(FX_BOOM, at, 2.0f, c.store, c.cb);
        SpellFx.sound(SFX_BOOM, at, c.cb);
        Kit.Dots dots = new Kit.Dots();
        for (Ref<EntityStore> e : Kit.sphere(c.caster, at, 8, c.store)) {
            Kit.hit(c.caster, e, "Fire", 900f, Kit.away(at, SpellFx.position(e, c.store), 1.2, 0.5), null, null, c.store, c.cb);
            dots.add(e, 25f, 10, "Fire", null);
        }
        List<int[]> cells = new ArrayList<>();
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -6; dz <= 6; dz++)
                if (dx * dx + dz * dz <= 36) cells.add(new int[]{(int) Math.floor(at.x) + dx, (int) Math.floor(at.z) + dz});
        Arts.scorch(c.world, cells, at.y, 60_000);
        c.instance = new Burn(c.caster, dots);
        c.fx = false;
        return true;
    }

    /** Ver du Serment : PNJ humanoide non-boss sous 20 % de vie, a 6 blocs -> garde lie 30 min (copie qui combat a vos cotes). */
    private static boolean oath(Ctx c) {
        Ref<EntityStore> t = Kit.target(c.caster, c.store, 6);
        if (t == null || !Kit.alive(t, c.store)) return c.no("Visez un PNJ à 6 blocs au plus.");
        if (Kit.isPlayer(t, c.store)) return c.no("Le Ver du Serment ne se pose jamais sur un joueur.");
        if (Arts.isBoss(t, c.store)) return c.no("Un boss ne prête jamais serment.");
        CloneFx.Look look = CloneFx.Look.of(t, c.store);
        if (look.skin() == null) return c.no("Le Ver du Serment ne prend que sur un PNJ humanoïde.");
        EntityStatMap map = c.store.getComponent(t, EntityStatMap.getComponentType());
        var hp = map != null ? map.get(DefaultEntityStatTypes.getHealth()) : null;
        if (hp == null || hp.get() > hp.getMax() * 0.20f) return c.no("Affaiblissez-le d'abord : moins de 20 % de vie.");
        Vector3d at = SpellFx.position(t, c.store);
        if (at == null || c.world == null) return false;
        float max = hp.getMax();
        SpellFx.remove(t, c.cb);
        CloneFx.Npc npc = CloneFx.spawn(c.world, GUARD_ROLE, c.caster, at, null, look, new ItemStack(GUARD_WEAPON, 1), max, null, false, c.now);
        c.instance = new Guard(c.caster, npc, c.now + 30 * MIN);
        SpellFx.fx(FX_GOLD, new Vector3d(at).add(0, 1.2, 0), 1.0f, c.store, c.cb);
        c.ok("Le ver s'enfonce : le PNJ cesse le combat et devient votre garde lié pendant 30 min.");
        return true;
    }

    // ========================================================================================= instances

    /** Rend pct du maximum d'une stat sur ms millisecondes (par demi-seconde) ; breakOnHit : coupe au premier coup recu. */
    private static final class Regen implements RuneSpell.Instance {
        final Ref<EntityStore> owner;
        final int stat;
        final float perTick;
        final long end;
        final boolean breakOnHit;
        long last = System.currentTimeMillis();
        volatile boolean stop;

        Regen(Ref<EntityStore> owner, int stat, float pct, long ms, boolean breakOnHit) {
            this.owner = owner; this.stat = stat; this.perTick = pct / Math.max(1, ms / 500f);
            this.end = System.currentTimeMillis() + ms; this.breakOnHit = breakOnHit;
        }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (stop || !owner.isValid()) return true;
            while (now - last >= 500 && last < end) { last += 500; SpellFx.restore(owner, stat, perTick, store); }
            return now >= end;
        }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            if (breakOnHit && amount > 0) stop = true;
            return amount;
        }
    }

    @FunctionalInterface
    private interface Action { void run(Ref<EntityStore> ref, Store<EntityStore> store, CommandBuffer<EntityStore> cb); }

    /** Action differee (contrecoup d'une pilule). */
    private static final class Later implements RuneSpell.Instance {
        final Ref<EntityStore> owner;
        final long at;
        final Action action;

        Later(Ref<EntityStore> owner, long ms, Action action) { this.owner = owner; this.at = System.currentTimeMillis() + ms; this.action = action; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!owner.isValid()) return true;
            if (now < at) return false;
            action.run(owner, store, cb);
            return true;
        }
    }

    /** Pilule du Phenix Renaissant : la prochaine mort est evitee (30 % de vie), pas en duel ni en faille. */
    private static final class Phoenix implements RuneSpell.Instance {
        final Ref<EntityStore> owner;
        final long end;
        boolean used;

        Phoenix(Ref<EntityStore> owner, long end) { this.owner = owner; this.end = end; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) { return used || now >= end || !owner.isValid(); }

        @Override
        public boolean preventOwnerDeath(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (used || System.currentTimeMillis() >= end) return false;
            UUID uuid = SpellFx.uuid(caster, store);
            World w = SpellFx.world(store);
            if (uuid != null && com.eldanior.system.duel.DuelManager.isInDuel(uuid)) return false;
            if (w != null && com.eldanior.system.failles.FailleManager.isRiftWorld(w.getName())) return false;
            used = true;
            try {
                EntityStatMap map = store.getComponent(caster, EntityStatMap.getComponentType());
                var hp = map != null ? map.get(DefaultEntityStatTypes.getHealth()) : null;
                if (hp != null) map.setStatValue(DefaultEntityStatTypes.getHealth(), Math.max(hp.get(), hp.getMax() * 0.30f));
            } catch (Exception e) {
                EldaniorLogger.error("Elixirs: phenix", e);
            }
            Vector3d p = SpellFx.position(caster, store);
            if (p != null) { SpellFx.fx(FX_GOLD, new Vector3d(p).add(0, 1, 0), 1.4f, store, cb); SpellFx.sound(SFX_TAKE, p, cb); }
            MartialKi.notify(caster, store, "<color:gold>Le phénix vous relève !</color>", NotificationStyle.Success);
            return true;
        }
    }

    /** Talisman de Garde : le premier coup recu est absorbe jusqu'a 15 % de la vie maximale. */
    private static final class Talisman implements RuneSpell.Instance {
        final Ref<EntityStore> owner;
        final long end;
        volatile boolean used;

        Talisman(Ref<EntityStore> owner, long end) { this.owner = owner; this.end = end; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) { return used || now >= end || !owner.isValid(); }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            if (used || amount <= 0) return amount;
            used = true;
            float cap = Kit.maxHp(owner, owner.getStore()) * 0.15f;
            return Math.max(0f, amount - cap);
        }
    }

    /** Jade de Fuite : 3 s de concentration (un coup l'interrompt), puis Cercle d'Ancrage ou point d'apparition. */
    private static final class Jade implements RuneSpell.Instance {
        final Ref<EntityStore> owner;
        final UUID uuid;
        final long end;
        volatile boolean broken;
        long lastFx;

        Jade(Ref<EntityStore> owner, UUID uuid, long end) { this.owner = owner; this.uuid = uuid; this.end = end; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!owner.isValid()) return true;
            if (broken) { MartialKi.notify(owner, store, "<color:red>Frappé : le jade se brise pour rien.</color>", NotificationStyle.Warning); return true; }
            Vector3d p = SpellFx.position(owner, store);
            if (p != null && now - lastFx >= 500) { lastFx = now; SpellFx.fx(FX_SMOKE, p, 0.8f, store, cb); }
            if (now < end) return false;
            World w = SpellFx.world(store);
            if (w == null) return true;
            Vector3d dest = null;
            for (var a : com.eldanior.system.anchors.AnchorManager.anchorsOf(uuid, w.getName()))
                if (com.eldanior.system.anchors.AnchorManager.stillThere(w, a)) { dest = a.arrival(); com.eldanior.system.anchors.AnchorManager.markUsed(a); break; }
            if (dest == null) {
                var spawn = com.eldanior.system.util.Spawns.point(w, uuid);
                if (spawn != null) dest = new Vector3d(spawn.getPosition());
            }
            if (dest == null) { MartialKi.notify(owner, store, "<color:orange>Le jade ne trouve aucun lieu où vous mener.</color>", NotificationStyle.Warning); return true; }
            Kit.blink(owner, dest, null, store, cb);
            return true;
        }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            if (amount > 0) broken = true;
            return amount;
        }
    }

    /** Poudre des Cinq Venins : nuage de 3 blocs, Ralenti x3 et poison pendant 8 s. */
    private static final class Cloud implements RuneSpell.Instance {
        final Ref<EntityStore> owner;
        final Vector3d at;
        final long end;
        long last;

        Cloud(Ref<EntityStore> owner, Vector3d at, long end) { this.owner = owner; this.at = at; this.end = end; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!owner.isValid() || now >= end) return true;
            if (now - last < 1_000) return false;
            last = now;
            SpellFx.fx(FX_POISON, at, 1.5f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(owner, at, 3, store)) {
                Arts.status(owner, e, StatutType.RALENTI, 2, 3, null, store, cb);
                Kit.hit(owner, e, "Poison", Math.max(6f, Kit.maxHp(e, store) * 0.01f), null, null, null, store, cb);
            }
            return false;
        }
    }

    /** Brulure de la Pilule du Souffle du Dragon (5 s). */
    private static final class Burn implements RuneSpell.Instance {
        final Ref<EntityStore> owner;
        final Kit.Dots dots;

        Burn(Ref<EntityStore> owner, Kit.Dots dots) { this.owner = owner; this.dots = dots; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            return !owner.isValid() || dots.tick(owner, now, store, cb);
        }
    }

    /** Fleur de l'Autre Rive : retire l'invisibilite des ennemis a 24 blocs, chaque seconde pendant 60 s. */
    private static final class Reveal implements RuneSpell.Instance {
        final Ref<EntityStore> owner;
        final long end;
        long last;

        Reveal(Ref<EntityStore> owner, long end) { this.owner = owner; this.end = end; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!owner.isValid() || now >= end) return true;
            if (now - last < 1_000) return false;
            last = now;
            Vector3d p = SpellFx.position(owner, store);
            if (p == null) return false;
            for (Ref<EntityStore> e : Kit.sphere(owner, p, 24, store)) {
                if (EffectsManager.hasEffect(e, Kit.INVIS, store)) EffectsManager.removeEffect(e, Kit.INVIS, store);
            }
            return false;
        }
    }

    /** Zone d'encens (meditation renforcee) : un par joueur. */
    private record Incense(Vector3d pos, long end, float mult) {}

    private static final Map<UUID, Incense> INCENSE = new ConcurrentHashMap<>();

    /** Fumee de l'encens toutes les 2 s tant qu'il brule. */
    private static final class IncenseFx implements RuneSpell.Instance {
        final Ref<EntityStore> owner;
        final Incense zone;
        long last;

        IncenseFx(Ref<EntityStore> owner, Incense zone) { this.owner = owner; this.zone = zone; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (now >= zone.end()) return true;
            if (now - last >= 2_000) { last = now; SpellFx.fx(FX_SMOKE, new Vector3d(zone.pos()).add(0, 0.2, 0), 0.6f, store, cb); }
            return !owner.isValid();
        }
    }

    /** Garde lie du Ver du Serment : suit son maitre et combat les ennemis proches, 30 min. */
    private static final class Guard implements RuneSpell.Instance {
        final Ref<EntityStore> owner;
        final CloneFx.Npc npc;
        final long end;
        Ref<EntityStore> target;
        long lastCheck;

        Guard(Ref<EntityStore> owner, CloneFx.Npc npc, long end) { this.owner = owner; this.npc = npc; this.end = end; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Ref<EntityStore> ref = npc.ref;
            if (ref == null) return npc.failed || now - npc.born > 5_000;
            if (!ref.isValid() || !owner.isValid() || now >= end) { if (ref.isValid()) SpellFx.remove(ref, cb); return true; }
            if (now - lastCheck < 500) return false;
            lastCheck = now;
            Vector3d me = SpellFx.position(owner, store), at = SpellFx.position(ref, store);
            if (me == null || at == null) return false;
            if (at.distance(me) > 24) { SpellFx.teleport(ref, me, store, cb); target = null; return false; }
            if (target == null || !Kit.alive(target, store) || SpellFx.position(target, store) == null
                    || SpellFx.position(target, store).distance(me) > 16) {
                target = null;
                List<Ref<EntityStore>> around = Kit.sphere(owner, at, 12, store);
                double best = Double.MAX_VALUE;
                for (Ref<EntityStore> e : around) {
                    if (e.equals(ref)) continue;
                    Vector3d ep = SpellFx.position(e, store);
                    if (ep != null && ep.distance(at) < best) { best = ep.distance(at); target = e; }
                }
                if (target != null) { CloneFx.mark(ref, "LockedTarget", target, store); CloneFx.setState(ref, "Combat", "Default", store); }
                else { CloneFx.mark(ref, "LockedTarget", null, store); CloneFx.setState(ref, "Idle", null, store); CloneFx.leash(ref, me, store); }
            }
            if (target != null) { CloneFx.hostile(ref, target, 5, store); CloneFx.hostile(target, ref, 5, store); }
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { if (npc.ref != null && npc.ref.isValid()) SpellFx.remove(npc.ref, cb); }

        @Override
        public void abort() { if (npc.ref != null) RuneSpellRuntime.removeLater(npc.ref); }
    }
}
