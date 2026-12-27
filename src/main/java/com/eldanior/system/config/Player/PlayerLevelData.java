package com.eldanior.system.config.Player;

import com.eldanior.system.classes.ClassManager;
import com.eldanior.system.classes.models.ClassModel;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.eldanior.system.titles.church.ChurchRank;
import com.eldanior.system.titles.nobility.family.FamilyManager;
import com.eldanior.system.titles.nobility.family.FamilyRole;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nullable;
import java.util.*;

public class PlayerLevelData implements Component<EntityStore> {

    public static ComponentType<EntityStore, PlayerLevelData> TYPE;

    // --- Variables ---
    private int level = 1;
    private int experience = 0;
    private int attributePoints = 0;

    // Identité
    private String playerClass = "Novice";
    private String classId = "novice";
    // Accueil (2026-11-25, accueil.WelcomePage) : fenetre d'accueil passee. Par defaut true : une fiche enregistree avant
    // l'accueil n'a pas la cle, ces joueurs ne revoient pas la fenetre ; PlayerLoginSystem met false sur une fiche neuve,
    // le bouton admin « Premiere connexion » aussi.
    private boolean onboardingDone = true;
    // Hub de la premiere connexion (2026-12-08, territory/hub) : sorti du Hub par son portail. Par defaut true (anciennes fiches) ;
    // false sur une fiche neuve et apres « Premiere connexion » : le joueur reste enferme dans le Hub tant qu'il ne l'a pas pris.
    private boolean hubDone = true;
    private String currentTitle = "";
    private List<String> unlockedTitles = new ArrayList<>();
    private String guildRank = "F";
    private String activeSkillId = "";
    private String skillT = "";                    // competence 3 (touche T) : id de la rune, lancee depuis le sac (2026-12-01)
    private String talents = "";                   // arbre de talents : "id:rang;id:rang" (classes/talents, 2026-12-02)

    // Noblesse
    private String nobilityRank = "ROTURIER";
    private String nobleFamilyId = "";
    private String status = "";  // FamilyRole : PATRIARCH, ELDER (Doyen), VICE (Seigneur), NOBLE, MEMBER, ou vide
    private int dignity = 0;

    // Eglise
    private String churchRank = "LAIQUE";
    private int faith = 0;

    // Exploration
    private int chestsDiscovered = 0;

    // Territoire
    private int territoriesDiscovered = 0;
    private int dungeonsDiscovered = 0;
    private Set<String> discoveredParcelIds = new HashSet<>();

    // PvP
    private int playerKills = 0;
    private int playerDeaths = 0;
    private int killStreak = 0;
    private int bestKillStreak = 0;

    // Duel
    private int duelWins = 0;
    private int duelLosses = 0;
    private int duelStreak = 0;
    private int duelBestStreak = 0;
    private boolean forcePK = false;
    private long bounty = 0; // Prime sur la tete du criminel
    private String questData = ""; // Serialized quest data
    private String cooldownData = "";
    // Consommables de cultivation (2026-12-20, skills/runes/spells/Elixirs) : « cle=valeur;... »
    private String elixirs = ""; // Serialized cooldowns: questId=timestamp|...
    private String duelHistoryData = ""; // Serialized duel history
    private transient List<String> duelHistory = new ArrayList<>();

    // Guilde
    private String guildId = "";
    private String guildRole = "";  // CHEF, OFFICER, MEMBER

    // Stats de BASE (Investies par le joueur)
    private int strength = 1;
    private int endurance = 1;
    private int agility = 1;
    private int vitality = 1;
    private int intelligence = 1;
    private int luck = 1;
    private long money = 0;
    private UUID lastVictimUUID;
    private int hauntingThrustStacks;
    private transient long lastDamageTakenTime = 0;
    private transient long lastAttackTime = 0;
    private transient long previousDamageTakenTime = 0;  // coup recu d'avant le dernier (Garde Preparee)          // dernier coup donne (Esprit Calme : hors combat)
    private transient boolean lastAttackWasCrit = false;
    private int currentMana = -1; // -1 = pas encore initialisé, sera mis à maxMana au premier accès

    private List<String> unlockedSkills = new ArrayList<>();
    private Set<String> enabledSkills = new HashSet<>();
    private Set<String> disabledSkills = new HashSet<>();
    private String divineSkill = ""; // Le skill divin unique équipé (PECHE_xxx ou ANGE_xxx)
    /** Rang appris de chaque passif de serie (1 Commun .. 6 Legendaire), refonte du 2026-11-24. */
    private Map<String, Integer> skillRanks = new HashMap<>();
    /** Sauvegarde d'avant la refonte convertie (ancien FURY_STRIKE -> INSTINCTIVE_STRIKE rang 3) ; non sauvegarde. */
    private transient boolean passivesMigrated = false;
    /** Cache des passifs actifs (recalcule quand les passifs, la classe, le statut PK ou le rang d'Eglise changent). */
    private transient List<ActivePassive> activeCache = null;
    private transient List<PassiveSkill> activeSkillsCache = null;
    private transient String activeCacheKey = null;
    private transient Map<String, Long> cooldowns = new HashMap<>();
    // Refonte des titres (2026-12-20, docs/plan-titres.md) : rang atteint par titre, epreuves en cours, compteurs generiques
    private Map<String, Integer> titleRanks = new HashMap<>();
    private Map<String, String> titleTrials = new HashMap<>();
    private Map<String, Long> counters = new HashMap<>();
    private long titleChangedAt = 0;                       // dernier changement du titre equipe (delai, titles.TitleRules)
    private transient Object titleCache = null;            // effets du titre equipe (titles.TitleBonuses)
    private transient String titleCacheKey = null;
    /** Bonus physique de la Rune d'Aura active (ex: 0.15 = +15%), 0 si inactive. Non sauvegarde, gere par RuneAuraSystem. */
    private transient float auraPhysicalBonus = 0f;
    /** Multiplicateur des caracteristiques (2 = x2 pendant la rune Arkies Domini de l'Observateur), 1 sinon. Non sauvegarde. */
    private transient float statMultiplier = 1f;
    /** Effets de statut actifs (package statuts, 2026-11-29) : id -> {heure de fin en ms (temps reel), cumuls}. Sauvegarde (Statuts). */
    private Map<String, long[]> statuts = new HashMap<>();
    /** Bonus de domination (porteur de l'aura de dignite) et malus de soumission (joueur qui plie), 0 sinon. Non sauvegardes. */
    private transient float auraDominationBonus = 0f;
    private transient float auraSubmissionMalus = 0f;
    /** Bonus de l'equipement fabrique porte (ateliers/CraftBonuses, index Kind.ordinal) et signature de cet equipement. Non sauvegardes. */
    private transient float[] craftBonuses = null;
    private transient String craftBonusKey = null;
    /** Effets des bijoux portes (bijoux/BijouCatalog, 2026-12-14), poses par CraftBonusSystem. Non sauvegardes. */
    private transient com.eldanior.system.bijoux.BijouCatalog.Effects bijouEffects = null;

    // Kill tracking par type de mob (ex: "goblin_scrapper" -> 150)
    private Map<String, Integer> mobKills = new HashMap<>();

    // Maitrise : nombre de declenchements par passif (ex: "INSTINCTIVE_STRIKE" -> 4523) ; aussi progression des metiers
    private Map<String, Integer> skillProcs = new HashMap<>();

    // Ateliers des PNJ Artisans (2026-12-06, ateliers.*) : XP par metier (« FORGE » -> 1234), recettes deja fabriquees une fois
    // (premier craft +50 % d'XP), file de fabrication des ateliers a temps (ateliers.AtelierJobs, texte)
    private Map<String, Integer> professionXp = new HashMap<>();
    private java.util.Set<String> firstCrafts = new java.util.HashSet<>();
    private String atelierJobs = "";

    // Evolution de classe : choix sauvegardés + rerolls
    private String savedEvolutionChoices = ""; // IDs séparés par des virgules (ex: "templier,paladin,berserker")
    private int evolutionRerolls = 0; // Nombre de relances utilisées (max 2 pour les joueurs normaux)
    /** Pitie du tirage d'evolution (2026-11-26) : tirages d'affilee sans classe Unique ou mieux. Garde a la remise a zero. */
    private int evolutionPity = 0;

    public PlayerLevelData() {
        this.unlockedTitles.add("novice");
        this.currentTitle = "novice";
    }

    public static final int MAX_LEVEL = 999;

    public int getRequiredExperience() {
        return (int) (10 + 14.0 * (level - 1) + 0.5 * (level - 1) * (level - 1));
    }

    /** XP gagnee (combat, quetes, recoltes...) : le passif Erudit l'augmente. Les transferts et l'admin passent par addExperienceRaw. */
    public void addExperience(int amount) {
        if (amount > 0) {
            amount = Math.round(amount * com.eldanior.system.statuts.Statuts.xpMultiplier(this));   // Malediction de l'Oubli
            double titleXp = com.eldanior.system.titles.TitleBonuses.pct(this, "XP");                 // titre equipe (2026-12-20)
            if (titleXp > 0) amount = (int) Math.round(amount * (1.0 + titleXp / 100.0));
            float bonus = com.eldanior.system.skills.skillsInteraction.PassiveHooks.value(this, PassiveSkill.SCHOLAR);
            if (bonus > 0) {
                amount = Math.round(amount * (1f + bonus / 100f));
                addSkillProc(PassiveSkill.SCHOLAR.name());
            }
        }
        addExperienceRaw(amount);
    }

    /** XP sans bonus (commandes admin, XP prise en duel). */
    public void addExperienceRaw(int amount) {
        if (this.level >= MAX_LEVEL) return;
        this.experience += amount;
        while (this.experience >= getRequiredExperience() && this.level < MAX_LEVEL) {
            this.experience -= getRequiredExperience();
            this.level++;
            this.attributePoints += 3;
        }
    }

    public int removeExperiencePercent(double percent) {
        int loss = (int) (this.experience * percent);
        this.experience = Math.max(0, this.experience - loss);
        return loss;
    }

    public float getExperienceProgress() {
        return (float) this.experience / getRequiredExperience();
    }

    public int getCurrentMana() {
        if (currentMana < 0) currentMana = getMaxMana();
        return currentMana;
    }

    public void setCurrentMana(int mana) {
        this.currentMana = Math.max(0, mana);
    }

    public boolean canCast(String skillId) {
        if (!cooldowns.containsKey(skillId)) return true;
        return System.currentTimeMillis() >= cooldowns.get(skillId);
    }

    public void applyCooldown(String skillId, float durationSeconds) {
        long readyTime = System.currentTimeMillis() + (long)(durationSeconds * 1000);
        cooldowns.put(skillId, readyTime);
    }

    // --- SKILL PROGRESSION (1 proc = 0.01%, 10000 procs = 100%) ---
    private static final int PROCS_TO_MASTER = 10000;

    public void addSkillProc(String skillId) {
        skillProcs.put(skillId, Math.min(PROCS_TO_MASTER, skillProcs.getOrDefault(skillId, 0) + 1));
        // Apprenti Prodige (2026-11-29) : chance qu'un declenchement d'un passif compte double
        if (!"FAST_LEARNER".equals(skillId) && PassiveSkill.fromName(skillId) != null) {
            float chance = com.eldanior.system.skills.skillsInteraction.PassiveHooks.value(this, PassiveSkill.FAST_LEARNER);
            if (chance > 0 && java.util.concurrent.ThreadLocalRandom.current().nextFloat() * 100f < chance) {
                skillProcs.put(skillId, Math.min(PROCS_TO_MASTER, skillProcs.getOrDefault(skillId, 0) + 1));
                skillProcs.put("FAST_LEARNER", Math.min(PROCS_TO_MASTER, skillProcs.getOrDefault("FAST_LEARNER", 0) + 1));
            }
        }
    }

    public void setSkillProcs(String skillId, int procs) {
        skillProcs.put(skillId, Math.min(PROCS_TO_MASTER, Math.max(0, procs)));
    }

    public int getSkillProcs(String skillId) {
        return skillProcs.getOrDefault(skillId, 0);
    }

    public float getSkillProgression(String skillId) {
        return (float) getSkillProcs(skillId) / PROCS_TO_MASTER * 100f;
    }

    public boolean isSkillMastered(String skillId) {
        return getSkillProcs(skillId) >= PROCS_TO_MASTER;
    }

    // --- LE CODEC ---
    public static final BuilderCodec<PlayerLevelData> CODEC = BuilderCodec.builder(PlayerLevelData.class, PlayerLevelData::new)
            .append(new KeyedCodec<>("Level", Codec.INTEGER), (data, v) -> data.level = v, data -> data.level).add()
            .append(new KeyedCodec<>("Experience", Codec.INTEGER), (data, v) -> data.experience = v, data -> data.experience).add()
            .append(new KeyedCodec<>("AttributePoints", Codec.INTEGER), (data, v) -> data.attributePoints = v, data -> data.attributePoints).add()
            .append(new KeyedCodec<>("PlayerClass", Codec.STRING), (data, v) -> data.playerClass = v, data -> data.playerClass).add()
            .append(new KeyedCodec<>("ClassId", Codec.STRING), (data, v) -> data.classId = v, data -> data.classId).add()
            .append(new KeyedCodec<>("OnboardingDone", Codec.BOOLEAN), (data, v) -> data.onboardingDone = (v == null || v), data -> data.onboardingDone).add()
            .append(new KeyedCodec<>("HubDone", Codec.BOOLEAN), (data, v) -> data.hubDone = (v == null || v), data -> data.hubDone).add()
            .append(new KeyedCodec<>("CurrentTitle", Codec.STRING), (data, v) -> data.currentTitle = v, data -> data.currentTitle).add()
            .append(new KeyedCodec<>("GuildRank", Codec.STRING), (data, v) -> data.guildRank = v, data -> data.guildRank).add()
            .append(new KeyedCodec<>("ActiveSkillId", Codec.STRING), (data, v) -> data.activeSkillId = (v != null ? v : ""), data -> (data.activeSkillId != null ? data.activeSkillId : "")).add()
            .append(new KeyedCodec<>("NobilityRank", Codec.STRING), (data, v) -> data.nobilityRank = v, data -> data.nobilityRank).add()
            .append(new KeyedCodec<>("NobleFamilyId", Codec.STRING), (data, v) -> data.nobleFamilyId = FamilyManager.migrateId(v), data -> data.nobleFamilyId).add()
            .append(new KeyedCodec<>("Status", Codec.STRING), (data, v) -> data.status = v, data -> data.status).add()
            .append(new KeyedCodec<>("Dignity", Codec.INTEGER), (data, v) -> data.dignity = v, data -> data.dignity).add()
            .append(new KeyedCodec<>("ChurchRank", Codec.STRING), (data, v) -> data.churchRank = v, data -> data.churchRank).add()
            .append(new KeyedCodec<>("Faith", Codec.INTEGER), (data, v) -> data.faith = v, data -> data.faith).add()
            .append(new KeyedCodec<>("ChestsDiscovered", Codec.INTEGER), (data, v) -> data.chestsDiscovered = v, data -> data.chestsDiscovered).add()
            .append(new KeyedCodec<>("TerritoriesDiscovered", Codec.INTEGER), (data, v) -> data.territoriesDiscovered = v, data -> data.territoriesDiscovered).add()
            .append(new KeyedCodec<>("DungeonsDiscovered", Codec.INTEGER), (data, v) -> data.dungeonsDiscovered = v, data -> data.dungeonsDiscovered).add()
            .append(new KeyedCodec<>("DiscoveredParcelIds", Codec.STRING), (data, value) -> {
                data.discoveredParcelIds = new HashSet<>();
                if (value != null && !value.isEmpty()) {
                    data.discoveredParcelIds.addAll(Arrays.asList(value.split(",")));
                }
            }, (data) -> String.join(",", data.discoveredParcelIds)).add()
            .append(new KeyedCodec<>("PlayerKills", Codec.INTEGER), (data, v) -> data.playerKills = v, data -> data.playerKills).add()
            .append(new KeyedCodec<>("PlayerDeaths", Codec.INTEGER), (data, v) -> data.playerDeaths = v, data -> data.playerDeaths).add()
            .append(new KeyedCodec<>("KillStreak", Codec.INTEGER), (data, v) -> data.killStreak = v, data -> data.killStreak).add()
            .append(new KeyedCodec<>("BestKillStreak", Codec.INTEGER), (data, v) -> data.bestKillStreak = v, data -> data.bestKillStreak).add()
            .append(new KeyedCodec<>("GuildId", Codec.STRING), (data, v) -> data.guildId = v, data -> data.guildId).add()
            .append(new KeyedCodec<>("GuildRole", Codec.STRING), (data, v) -> data.guildRole = v, data -> data.guildRole).add()
            .append(new KeyedCodec<>("Strength", Codec.INTEGER), (data, v) -> data.strength = v, data -> data.strength).add()
            .append(new KeyedCodec<>("Endurance", Codec.INTEGER), (data, v) -> data.endurance = v, data -> data.endurance).add()
            .append(new KeyedCodec<>("Agility", Codec.INTEGER), (data, v) -> data.agility = v, data -> data.agility).add()
            .append(new KeyedCodec<>("Vitality", Codec.INTEGER), (data, v) -> data.vitality = v, data -> data.vitality).add()
            .append(new KeyedCodec<>("Intelligence", Codec.INTEGER), (data, v) -> data.intelligence = v, data -> data.intelligence).add()
            .append(new KeyedCodec<>("Luck", Codec.INTEGER), (data, v) -> data.luck = v, data -> data.luck).add()
            .append(new KeyedCodec<>("Money", Codec.LONG), (data, v) -> data.money = v, data -> data.money).add()
            .append(new KeyedCodec<>("CurrentMana", Codec.INTEGER), (data, v) -> data.currentMana = v, data -> data.getCurrentMana()).add()
            .append(new KeyedCodec<>("UnlockedSkills", Codec.STRING), (data, value) -> {
                data.unlockedSkills = new ArrayList<>();
                if (value != null && !value.isEmpty()) {
                    data.unlockedSkills.addAll(Arrays.asList(value.split(",")));
                }
            }, (data) -> String.join(",", data.unlockedSkills)).add()
            .append(new KeyedCodec<>("EnabledSkills", Codec.STRING), (data, value) -> {
                data.enabledSkills = new HashSet<>();
                if (value != null && !value.isEmpty()) {
                    data.enabledSkills.addAll(Arrays.asList(value.split(",")));
                }
            }, (data) -> String.join(",", data.enabledSkills)).add()
            // 2026-12-03 : plus d'interrupteur ON / OFF sur les passifs (« nous n'en avons pas besoin ») ; tous les passifs
            // sont actifs, l'ancienne liste des passifs desactives est ignoree au chargement.
            .append(new KeyedCodec<>("DisabledSkills", Codec.STRING), (data, _) -> data.disabledSkills = new HashSet<>(),
                    (data) -> String.join(",", data.disabledSkills)).add()
            .append(new KeyedCodec<>("DivineSkill", Codec.STRING), (data, v) -> data.divineSkill = (v != null ? v : ""), data -> (data.divineSkill != null ? data.divineSkill : "")).add()
            .append(new KeyedCodec<>("Statuts", Codec.STRING), (data, value) -> {
                data.statuts = new HashMap<>();
                if (value != null && !value.isEmpty()) {
                    for (String entry : value.split(",")) {
                        String[] parts = entry.split(":");
                        if (parts.length != 3) continue;
                        try { data.statuts.put(parts[0], new long[]{Long.parseLong(parts[1]), Long.parseLong(parts[2])}); }
                        catch (NumberFormatException e) { /* ignore */ }
                    }
                }
            }, (data) -> {
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<String, long[]> e : data.statuts.entrySet()) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(e.getKey()).append(":").append(e.getValue()[0]).append(":").append(e.getValue()[1]);
                }
                return sb.toString();
            }).add()
            .append(new KeyedCodec<>("SkillRanks", Codec.STRING), (data, value) -> {
                data.skillRanks = new HashMap<>();
                if (value != null && !value.isEmpty()) {
                    for (String entry : value.split(",")) {
                        String[] parts = entry.split(":");
                        if (parts.length == 2) {
                            try { data.skillRanks.put(parts[0], Integer.parseInt(parts[1])); } catch (NumberFormatException e) { /* ignore */ }
                        }
                    }
                }
            }, (data) -> {
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<String, Integer> e : data.skillRanks.entrySet()) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(e.getKey()).append(":").append(e.getValue());
                }
                return sb.toString();
            }).add()
            .append(new KeyedCodec<>("UnlockedTitles", Codec.STRING), (data, value) -> {
                data.unlockedTitles = new ArrayList<>();
                if (value != null && !value.isEmpty()) {
                    data.unlockedTitles.addAll(Arrays.asList(value.split(",")));
                }
            }, (data) -> String.join(",", data.unlockedTitles)).add()
            .append(new KeyedCodec<>("TitleRanks", Codec.STRING), (data, v) -> data.titleRanks = decodeIntMap(v),
                    data -> encodeMap(data.titleRanks)).add()
            .append(new KeyedCodec<>("TitleTrials", Codec.STRING), (data, v) -> {
                data.titleTrials = new HashMap<>();
                if (v != null && !v.isEmpty()) for (String e : v.split("\\|")) {
                    int i = e.indexOf('=');
                    if (i > 0) data.titleTrials.put(e.substring(0, i), e.substring(i + 1));
                }
            }, data -> {
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<String, String> e : data.titleTrials.entrySet()) {
                    if (sb.length() > 0) sb.append('|');
                    sb.append(e.getKey()).append('=').append(e.getValue());
                }
                return sb.toString();
            }).add()
            .append(new KeyedCodec<>("Counters", Codec.STRING), (data, v) -> {
                data.counters = new HashMap<>();
                if (v != null && !v.isEmpty()) for (String e : v.split(";")) {
                    int i = e.lastIndexOf('=');
                    if (i <= 0) continue;
                    try { data.counters.put(e.substring(0, i), Long.parseLong(e.substring(i + 1))); } catch (NumberFormatException ignored) { }
                }
            }, data -> encodeMap(data.counters)).add()
            .append(new KeyedCodec<>("TitleChangedAt", Codec.LONG), (data, v) -> data.titleChangedAt = v != null ? v : 0L,
                    data -> data.titleChangedAt).add()
            .append(new KeyedCodec<>("MobKills", Codec.STRING), (data, value) -> {
                data.mobKills = new HashMap<>();
                if (value != null && !value.isEmpty()) {
                    for (String entry : value.split(",")) {
                        String[] parts = entry.split(":");
                        if (parts.length == 2) {
                            try {
                                data.mobKills.put(parts[0], Integer.parseInt(parts[1]));
                            } catch (NumberFormatException e) { /* format invalide */ }
                        }
                    }
                }
            }, (data) -> {
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<String, Integer> e : data.mobKills.entrySet()) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(e.getKey()).append(":").append(e.getValue());
                }
                return sb.toString();
            }).add()
            .append(new KeyedCodec<>("SkillProcs", Codec.STRING), (data, value) -> {
                data.skillProcs = new HashMap<>();
                if (value != null && !value.isEmpty()) {
                    for (String entry : value.split(",")) {
                        String[] parts = entry.split(":");
                        if (parts.length == 2) {
                            try {
                                data.skillProcs.put(parts[0], Integer.parseInt(parts[1]));
                            } catch (NumberFormatException e) { /* format invalide */ }
                        }
                    }
                }
            }, (data) -> {
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<String, Integer> e : data.skillProcs.entrySet()) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(e.getKey()).append(":").append(e.getValue());
                }
                return sb.toString();
            }).add()
            .append(new KeyedCodec<>("DuelWins", Codec.INTEGER), (data, v) -> data.duelWins = v, data -> data.duelWins).add()
            .append(new KeyedCodec<>("ProfessionXp", Codec.STRING), (data, value) -> {
                data.professionXp = new HashMap<>();
                if (value != null && !value.isEmpty())
                    for (String entry : value.split(",")) {
                        String[] parts = entry.split(":");
                        if (parts.length == 2) try { data.professionXp.put(parts[0], Integer.parseInt(parts[1])); } catch (NumberFormatException ignored) { }
                    }
            }, (data) -> {
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<String, Integer> e : data.professionXp.entrySet()) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(e.getKey()).append(":").append(e.getValue());
                }
                return sb.toString();
            }).add()
            .append(new KeyedCodec<>("FirstCrafts", Codec.STRING), (data, value) -> {
                data.firstCrafts = new java.util.HashSet<>();
                if (value != null && !value.isEmpty()) for (String id : value.split(",")) if (!id.isBlank()) data.firstCrafts.add(id);
            }, (data) -> String.join(",", data.firstCrafts)).add()
            .append(new KeyedCodec<>("AtelierJobs", Codec.STRING), (data, v) -> data.atelierJobs = v != null ? v : "",
                    data -> data.atelierJobs != null ? data.atelierJobs : "").add()
            .append(new KeyedCodec<>("DuelLosses", Codec.INTEGER), (data, v) -> data.duelLosses = v, data -> data.duelLosses).add()
            .append(new KeyedCodec<>("ForcePK", Codec.BOOLEAN), (data, v) -> data.forcePK = v, data -> data.forcePK).add()
            .append(new KeyedCodec<>("Bounty", Codec.LONG), (data, v) -> data.bounty = v, data -> data.bounty).add()
            .append(new KeyedCodec<>("Quests", Codec.STRING), (data, v) -> data.questData = v, data -> data.questData).add()
            .append(new KeyedCodec<>("Cooldowns", Codec.STRING), (data, v) -> data.cooldownData = v, data -> data.cooldownData).add()
            .append(new KeyedCodec<>("Elixirs", Codec.STRING), (data, v) -> data.elixirs = v != null ? v : "", data -> data.elixirs != null ? data.elixirs : "").add()
            .append(new KeyedCodec<>("DuelStreak", Codec.INTEGER), (data, v) -> data.duelStreak = v, data -> data.duelStreak).add()
            .append(new KeyedCodec<>("DuelBestStreak", Codec.INTEGER), (data, v) -> data.duelBestStreak = v, data -> data.duelBestStreak).add()
            .append(new KeyedCodec<>("SavedEvolutionChoices", Codec.STRING), (data, v) -> data.savedEvolutionChoices = (v != null ? v : ""), data -> (data.savedEvolutionChoices != null ? data.savedEvolutionChoices : "")).add()
            .append(new KeyedCodec<>("EvolutionRerolls", Codec.INTEGER), (data, v) -> data.evolutionRerolls = (v != null ? v : 0), data -> data.evolutionRerolls).add()
            .append(new KeyedCodec<>("EvolutionPity", Codec.INTEGER), (data, v) -> data.evolutionPity = (v != null ? v : 0), data -> data.evolutionPity).add()
            .append(new KeyedCodec<>("SkillT", Codec.STRING), (data, v) -> data.skillT = (v != null ? v : ""), data -> data.skillT != null ? data.skillT : "").add()
            .append(new KeyedCodec<>("Talents", Codec.STRING), (data, v) -> data.talents = (v != null ? v : ""), data -> data.talents != null ? data.talents : "").add()
            .append(new KeyedCodec<>("DuelHistory", Codec.STRING), (data, v) -> { data.duelHistoryData = (v != null ? v : ""); data.deserializeDuelHistory(); }, data -> data.serializeDuelHistory()).add()
            .build();

    // --- Méthode CLONE ---
    @Nullable
    @Override
    public Component<EntityStore> clone() {
        PlayerLevelData copy = new PlayerLevelData();
        copy.level = this.level;
        copy.experience = this.experience;
        copy.attributePoints = this.attributePoints;
        copy.playerClass = this.playerClass;
        copy.classId = this.classId;
        copy.onboardingDone = this.onboardingDone;
        copy.hubDone = this.hubDone;
        copy.currentTitle = this.currentTitle;
        copy.guildRank = this.guildRank;
        copy.activeSkillId = this.activeSkillId;
        copy.skillT = this.skillT;
        copy.talents = this.talents;
        copy.nobilityRank = this.nobilityRank;
        copy.nobleFamilyId = this.nobleFamilyId;
        copy.status = this.status;
        copy.dignity = this.dignity;
        copy.churchRank = this.churchRank;
        copy.faith = this.faith;
        copy.chestsDiscovered = this.chestsDiscovered;
        copy.territoriesDiscovered = this.territoriesDiscovered;
        copy.dungeonsDiscovered = this.dungeonsDiscovered;
        copy.discoveredParcelIds = new HashSet<>(this.discoveredParcelIds);
        copy.playerKills = this.playerKills;
        copy.playerDeaths = this.playerDeaths;
        copy.killStreak = this.killStreak;
        copy.bestKillStreak = this.bestKillStreak;
        copy.forcePK = this.forcePK;
        copy.bounty = this.bounty;
        copy.questData = this.questData;
        copy.cooldownData = this.cooldownData;
        copy.elixirs = this.elixirs;
        copy.duelWins = this.duelWins;
        copy.duelLosses = this.duelLosses;
        copy.duelStreak = this.duelStreak;
        copy.duelBestStreak = this.duelBestStreak;
        copy.duelHistory = new ArrayList<>(this.getDuelHistory());
        copy.guildId = this.guildId;
        copy.guildRole = this.guildRole;
        copy.strength = this.strength;
        copy.endurance = this.endurance;
        copy.agility = this.agility;
        copy.vitality = this.vitality;
        copy.intelligence = this.intelligence;
        copy.luck = this.luck;
        copy.money = this.money;
        copy.currentMana = this.currentMana;
        copy.lastVictimUUID = this.lastVictimUUID;
        copy.hauntingThrustStacks = this.hauntingThrustStacks;
        copy.lastDamageTakenTime = this.lastDamageTakenTime;
        copy.lastAttackTime = this.lastAttackTime;
        copy.previousDamageTakenTime = this.previousDamageTakenTime;
        copy.auraPhysicalBonus = this.auraPhysicalBonus;
        copy.statMultiplier = this.statMultiplier;
        copy.craftBonuses = this.craftBonuses;
        copy.craftBonusKey = this.craftBonusKey;
        copy.bijouEffects = this.bijouEffects;
        copy.statuts = new HashMap<>();
        for (Map.Entry<String, long[]> e : this.statuts.entrySet()) copy.statuts.put(e.getKey(), e.getValue().clone());
        copy.auraDominationBonus = this.auraDominationBonus;
        copy.auraSubmissionMalus = this.auraSubmissionMalus;

        copy.enabledSkills = new HashSet<>(this.enabledSkills);
        copy.disabledSkills = new HashSet<>(this.disabledSkills);
        copy.divineSkill = this.divineSkill;
        copy.skillRanks = new HashMap<>(this.skillRanks);
        copy.passivesMigrated = this.passivesMigrated;
        if (this.unlockedTitles != null) {
            copy.unlockedTitles = new ArrayList<>(this.unlockedTitles);
        }
        if (this.unlockedSkills != null) {
            copy.unlockedSkills = new ArrayList<>(this.unlockedSkills);
        }

        copy.cooldowns = new HashMap<>(this.cooldowns);
        copy.mobKills = new HashMap<>(this.mobKills);
        copy.skillProcs = new HashMap<>(this.skillProcs);
        copy.professionXp = new HashMap<>(this.professionXp);
        copy.firstCrafts = new java.util.HashSet<>(this.firstCrafts);
        copy.atelierJobs = this.atelierJobs;
        copy.savedEvolutionChoices = this.savedEvolutionChoices;
        copy.evolutionRerolls = this.evolutionRerolls;
        copy.evolutionPity = this.evolutionPity;
        copy.titleRanks = new HashMap<>(this.titleRanks);
        copy.titleTrials = new HashMap<>(this.titleTrials);
        copy.counters = new HashMap<>(this.counters);
        copy.titleChangedAt = this.titleChangedAt;

        return copy;
    }

    // ================= SKILLS METHODS =================
    // Refonte des passifs (2026-11-24) : un passif = une serie a rangs (PassiveSkill), le rang appris est dans skillRanks.
    // Les metiers (CRAFT_..., ARTISANAT) restent dans unlockedSkills mais ne sont pas des passifs (Metier).

    /** Passifs qu'un joueur peut apprendre (hors passifs de classe et metiers). */
    public static final int MAX_LEARNED_PASSIVES = 50;

    /** Un passif actif et son rang (le plus haut entre celui de la classe et celui appris). */
    public record ActivePassive(PassiveSkill skill, int rank) {}

    public enum LearnResult { NEW, UPGRADED, ALREADY, LIMIT }

    public List<String> getUnlockedSkills() { migratePassives(); return unlockedSkills; }
    /** Rang appris de chaque passif de serie (copie en lecture). */
    public Map<String, Integer> getSkillRanks() { migratePassives(); return Collections.unmodifiableMap(skillRanks); }

    /**
     * Convertit une sauvegarde d'avant la refonte : anciens identifiants -> serie et rang, passifs supprimes retires,
     * progression de maitrise reportee sur la serie. Sans effet sur une sauvegarde deja convertie.
     */
    private void migratePassives() {
        if (passivesMigrated) return;
        passivesMigrated = true;
        List<String> kept = new ArrayList<>();
        for (String raw : unlockedSkills) {
            if (raw == null || raw.isBlank()) continue;
            String id = raw.trim().toUpperCase();
            var target = com.eldanior.system.skills.skillsInteraction.PassiveMigration.of(id);
            if (com.eldanior.system.skills.skillsInteraction.PassiveMigration.isRemoved(id)) continue;
            if (target != null) {
                if (target.skillId().equals(id)) skillRanks.putIfAbsent(id, target.rank());   // ancien id = id de la serie
                else skillRanks.merge(target.skillId(), target.rank(), Math::max);
                id = target.skillId();
            }
            if (!kept.contains(id)) kept.add(id);
        }
        unlockedSkills = kept;
        enabledSkills = migrateSet(enabledSkills);
        disabledSkills = migrateSet(disabledSkills);
        Map<String, Integer> procs = new HashMap<>();
        for (Map.Entry<String, Integer> e : skillProcs.entrySet()) {
            var target = com.eldanior.system.skills.skillsInteraction.PassiveMigration.of(e.getKey());
            if (com.eldanior.system.skills.skillsInteraction.PassiveMigration.isRemoved(e.getKey())) continue;
            procs.merge(target != null ? target.skillId() : e.getKey(), e.getValue(), Math::max);
        }
        skillProcs = procs;
        activeCache = null;
    }

    private static Set<String> migrateSet(Set<String> ids) {
        Set<String> out = new HashSet<>();
        for (String raw : ids) {
            if (raw == null || raw.isBlank()) continue;
            String id = raw.trim().toUpperCase();
            if (com.eldanior.system.skills.skillsInteraction.PassiveMigration.isRemoved(id)) continue;
            var target = com.eldanior.system.skills.skillsInteraction.PassiveMigration.of(id);
            out.add(target != null ? target.skillId() : id);
        }
        return out;
    }

    private void invalidatePassives() { activeCache = null; activeSkillsCache = null; }

    public boolean isSkillEnabled(String skillId) {
        migratePassives();
        String id = skillId.toUpperCase();
        if (disabledSkills.contains(id)) return false;
        if (enabledSkills.contains(id) || unlockedSkills.contains(id)) return true;
        ClassModel model = ClassManager.get(this.classId);
        PassiveSkill p = PassiveSkill.fromName(id);
        return model != null && p != null && model.passiveRank(p) > 0;
    }

    public void enableSkill(String skillId) {
        migratePassives();
        enabledSkills.add(skillId.toUpperCase());
        disabledSkills.remove(skillId.toUpperCase());
        invalidatePassives();
    }

    /** Apprend un identifiant (metier, competence) sans rang. Pour un passif de serie, utiliser learnPassive. */
    public void learnSkill(String skillId) {
        migratePassives();
        PassiveSkill p = PassiveSkill.fromName(skillId);
        if (p != null && !p.isDivine()) { learnPassive(p, p.getMinRank()); return; }
        if (!unlockedSkills.contains(skillId)) unlockedSkills.add(skillId);
        invalidatePassives();
    }

    /** Passifs appris (series, Anges et Peches), sans les metiers ni les passifs de classe. */
    public int countLearnedPassives() {
        migratePassives();
        int n = 0;
        for (String id : unlockedSkills) if (PassiveSkill.fromName(id) != null) n++;
        return n;
    }

    /** Rang appris d'un passif (0 s'il n'est pas appris). */
    public int getLearnedRank(String skillId) {
        migratePassives();
        String id = skillId.toUpperCase();
        if (!unlockedSkills.contains(id)) return 0;
        PassiveSkill p = PassiveSkill.fromName(id);
        if (p != null && p.isDivine()) return PassiveSkill.DIVINE_RANK;
        return skillRanks.getOrDefault(id, p != null ? p.getMinRank() : 1);
    }

    /** Apprend un passif de serie ou le fait monter au rang donne ; refuse au-dela de MAX_LEARNED_PASSIVES. */
    public LearnResult learnPassive(PassiveSkill skill, int rank) {
        migratePassives();
        String id = skill.name();
        int r = skill.isDivine() ? PassiveSkill.DIVINE_RANK : skill.clamp(rank);
        ClassModel model = ClassManager.get(this.classId);
        if (!skill.isDivine() && model != null && model.passiveRank(skill) >= r
                && skillRanks.getOrDefault(id, 0) < r) return LearnResult.ALREADY;   // la classe le donne deja a ce rang ou plus haut
        if (unlockedSkills.contains(id)) {
            if (skill.isDivine() || skillRanks.getOrDefault(id, skill.getMinRank()) >= r) return LearnResult.ALREADY;
            skillRanks.put(id, r);
            invalidatePassives();
            return LearnResult.UPGRADED;
        }
        if (countLearnedPassives() >= MAX_LEARNED_PASSIVES) return LearnResult.LIMIT;
        unlockedSkills.add(id);
        if (!skill.isDivine()) skillRanks.put(id, r);
        invalidatePassives();
        return LearnResult.NEW;
    }

    /** Oublie un passif appris (la maitrise est perdue). Un passif de classe reste au rang de la classe. */
    public boolean forgetPassive(String skillId) {
        migratePassives();
        String id = skillId.toUpperCase();
        if (!unlockedSkills.remove(id)) return false;
        skillRanks.remove(id);
        enabledSkills.remove(id);
        skillProcs.remove(id);
        if (id.equals(divineSkill)) divineSkill = "";
        invalidatePassives();
        return true;
    }

    public void forgetAllSkills() {
        migratePassives();
        unlockedSkills.clear();
        enabledSkills.clear();
        disabledSkills.clear();
        skillRanks.clear();
        invalidatePassives();
    }
    public void setActiveSkillId(String id) { this.activeSkillId = id; }
    /** Competence 3 (touche T, onglet Classes) : id de la rune, "" si aucune. */
    public String getSkillT() { return skillT != null ? skillT : ""; }
    public void setSkillT(String id) { this.skillT = id != null ? id : ""; }
    /** Talents appris (classes/talents/Talents) : "id:rang;id:rang". */
    public String getTalents() { return talents != null ? talents : ""; }
    public void setTalents(String t) { this.talents = t != null ? t : ""; }
    public String getDivineSkill() { return divineSkill; }
    public void setDivineSkill(String skill) { this.divineSkill = (skill != null ? skill : ""); }
    public boolean hasDivineSkill() { return divineSkill != null && !divineSkill.isEmpty(); }

    /** Le joueur connait-il ce metier (appris ou donne par sa classe) ? ARTISANAT ouvre tous les etablis. */
    public boolean hasMetier(com.eldanior.system.skills.skillsInteraction.Metier metier) {
        migratePassives();
        if (unlockedSkills.contains(metier.name())) return true;
        ClassModel model = ClassManager.get(this.classId);
        return model != null && model.getMetierIds().contains(metier.name());
    }

    /** Rang actif d'un passif (le plus haut entre la classe et l'apprentissage), 0 s'il n'est pas actif. */
    public int getPassiveRank(PassiveSkill skill) {
        for (ActivePassive a : getActivePassiveEntries()) if (a.skill() == skill) return a.rank();
        return 0;
    }

    /** Passifs actifs du joueur et leur rang : ceux de sa classe et ceux appris, sauf ceux qu'il a desactives. */
    public List<ActivePassive> getActivePassiveEntries() {
        migratePassives();
        String key = classId + "|" + isPK() + "|" + churchRank + "|" + getTalents()   // talents : passifs donnes (2026-12-02)
                + "|" + currentTitle + "#" + getTitleRank(currentTitle);                // passif du titre equipe (2026-12-20)
        List<ActivePassive> cached = activeCache;
        if (cached != null && key.equals(activeCacheKey)) return cached;

        Map<PassiveSkill, Integer> ranks = new LinkedHashMap<>();
        ClassModel model = ClassManager.get(this.classId);
        if (model != null) {
            for (PassiveSkill.Ranked r : model.getClassPassives()) ranks.merge(r.skill(), r.rank(), Math::max);
        }
        for (String id : unlockedSkills) {
            PassiveSkill p = PassiveSkill.fromName(id);
            if (p == null) continue;
            if (p.isPeche() && !isPK()) continue;                                      // Peches : PK seulement
            if (p.isAnge()) {                                                          // Anges : Religieux de l'Eglise et plus
                ChurchRank rank = ChurchRank.fromString(this.churchRank);
                if (rank == null || rank.ordinal() < ChurchRank.RELIGIEUX.ordinal()) continue;
            }
            int r = p.isDivine() ? PassiveSkill.DIVINE_RANK : skillRanks.getOrDefault(id, p.getMinRank());
            ranks.merge(p, r, Math::max);
        }
        // Arbre de talents (2026-12-02) : rangs de passifs AJOUTES a ceux de la classe et appris, plafonnes au rang maximal
        for (Map.Entry<PassiveSkill, Integer> e : com.eldanior.system.classes.talents.Talents.passives(this, model).entrySet()) {
            PassiveSkill p = e.getKey();
            if (p.isDivine()) continue;
            Integer cur = ranks.get(p);
            ranks.put(p, p.clamp(cur == null ? e.getValue() : cur + e.getValue()));
        }
        // Titre equipe (refonte des titres, 2026-12-20) : son passif au rang du titre, ou +1 rang s'il est deja possede
        PassiveSkill tp = com.eldanior.system.titles.TitleBonuses.passive(this);
        if (tp != null && !tp.isDivine()) {
            Integer cur = ranks.get(tp);
            ranks.put(tp, tp.clamp(cur == null ? com.eldanior.system.titles.TitleBonuses.passiveRank(this) : cur + 1));
        }
        List<ActivePassive> out = new ArrayList<>();
        List<PassiveSkill> skills = new ArrayList<>();
        for (Map.Entry<PassiveSkill, Integer> e : ranks.entrySet()) {
            if (disabledSkills.contains(e.getKey().name())) continue;
            out.add(new ActivePassive(e.getKey(), e.getValue()));
            skills.add(e.getKey());
        }
        activeCache = Collections.unmodifiableList(out);
        activeSkillsCache = Collections.unmodifiableList(skills);
        activeCacheKey = key;
        return activeCache;
    }

    /** Passifs actifs (sans le rang) : pour tester la presence d'un passif. */
    public List<PassiveSkill> getActivePassives() {
        getActivePassiveEntries();
        return activeSkillsCache;
    }

    public boolean hasActivePassive(PassiveSkill skill) { return getActivePassives().contains(skill); }

    public void removeSkill(String skillId) {
        migratePassives();
        unlockedSkills.remove(skillId);
        enabledSkills.remove(skillId);
        skillRanks.remove(skillId);
        invalidatePassives();
    }

    // ================= GETTERS (Identité & Base) =================
    public int getLevel() { return level; }
    public int getExperience() { return experience; }
    public int getAttributePoints() { return attributePoints; }
    public String getPlayerClass() { return playerClass; }
    public String getPlayerClassId() { return classId; }
    public String getCurrentTitle() { return currentTitle; }
    public List<String> getUnlockedTitles() { return unlockedTitles; }
    public String getGuildRank() { return guildRank; }
    public long getMoney() { return money; }
    public String getNobilityRank() { return nobilityRank; }
    public String getNobleFamilyId() { return nobleFamilyId; }
    public String getStatus() { return status; }
    public int getDignity() { return dignity; }
    public String getChurchRank() { return churchRank; }
    public int getFaith() { return faith; }
    public int getChestsDiscovered() { return chestsDiscovered; }
    public void addChestDiscovered() { this.chestsDiscovered++; }
    public int getTerritoriesDiscovered() { return territoriesDiscovered; }
    public int getDungeonsDiscovered() { return dungeonsDiscovered; }
    public boolean discoverParcel(String parcelId, boolean isDungeon) {
        if (discoveredParcelIds.add(parcelId)) {
            territoriesDiscovered++;
            if (isDungeon) dungeonsDiscovered++;
            return true;
        }
        return false;
    }

    // Guilde
    public String getGuildId() { return guildId; }
    public String getGuildRole() { return guildRole; }
    public void setGuildId(String id) { this.guildId = id; }
    public void setGuildRole(String role) { this.guildRole = role; }
    public boolean hasGuild() { return guildId != null && !guildId.isEmpty(); }
    public boolean isGuildChef() { return "CHEF".equals(guildRole); }
    public boolean isGuildOfficer() { return "OFFICER".equals(guildRole); }
    public boolean canInviteToGuild() { return isGuildChef() || isGuildOfficer(); }
    public boolean canJoinGuild() {
        // Ne peut pas rejoindre une guilde si membre d'une famille noble
        String familyId = getNobleFamilyId();
        return (familyId == null || familyId.isEmpty()) && !hasGuild();
    }

    // PvP
    public int getPlayerKills() { return playerKills; }
    public int getPlayerDeaths() { return playerDeaths; }
    public int getKillStreak() { return killStreak; }
    public int getBestKillStreak() { return bestKillStreak; }
    public void setPlayerKills(int v) { this.playerKills = v; }
    public void setPlayerDeaths(int v) { this.playerDeaths = v; }
    public void setKillStreak(int v) { this.killStreak = v; }
    public void setBestKillStreak(int v) { this.bestKillStreak = v; }
    public void setChestsDiscovered(int v) { this.chestsDiscovered = v; }

    // Duel
    public int getDuelWins() { return duelWins; }

    // --- Ateliers des PNJ Artisans (2026-12-06) ---
    public int getProfessionXp(String profession) { migrateProfessions(); return professionXp.getOrDefault(profession, 0); }
    public void setProfessionXp(String profession, int xp) { migrateProfessions(); professionXp.put(profession, Math.max(0, xp)); }

    /**
     * Conversion de l'ancienne maitrise d'artisanat (2026-12-06, le niveau de metier la remplace) : une seule fois, les procs
     * CRAFT_* deviennent de l'XP du metier (x 1,1 : l'ancien Maitre, 10 000 procs, arrive vers le niveau 35) ; plusieurs anciens
     * metiers d'un meme metier (Fonderie, Armurerie, Forge d'Armes -> Forge) : le meilleur compte. Marque « _MIGRE » sauvegardee.
     */
    private void migrateProfessions() {
        if (!professionXp.containsKey("_MIGRE_FD")) {                     // Forge divine devenue un metier (2026-12-08) : une fois
            Integer procs = skillProcs.get("CRAFT_FORGE_DIVINE");
            if (procs != null && procs > 0 && professionXp.containsKey("_MIGRE"))
                professionXp.merge("FORGE_DIVINE", (int) Math.round(procs * 1.1), Math::max);
            professionXp.put("_MIGRE_FD", 1);
        }
        if (professionXp.containsKey("_MIGRE")) return;
        Map<String, Integer> best = new HashMap<>();
        for (Map.Entry<String, Integer> e : skillProcs.entrySet()) {
            String prof = com.eldanior.system.ateliers.Profession.ofMetier(e.getKey());
            if (prof == null || e.getValue() == null || e.getValue() <= 0) continue;
            best.merge(prof, (int) Math.round(e.getValue() * 1.1), Math::max);
        }
        best.forEach((k, v) -> professionXp.merge(k, v, Integer::sum));
        professionXp.put("_MIGRE", 1);
    }
    /** Premiere fabrication de cette recette (et la note) ? */
    public boolean markFirstCraft(String recipeId) { return firstCrafts.add(recipeId); }
    public boolean hasCrafted(String recipeId) { return firstCrafts.contains(recipeId); }
    public String getAtelierJobs() { return atelierJobs != null ? atelierJobs : ""; }
    public void setAtelierJobs(String jobs) { this.atelierJobs = jobs != null ? jobs : ""; }
    public int getDuelLosses() { return duelLosses; }
    public int getDuelStreak() { return duelStreak; }
    public int getDuelBestStreak() { return duelBestStreak; }
    public void addDuelWin() {
        this.duelWins++;
        this.duelStreak++;
        if (this.duelStreak > this.duelBestStreak) this.duelBestStreak = this.duelStreak;
    }
    public void addDuelLoss() {
        this.duelLosses++;
        this.duelStreak = 0;
    }
    public List<String> getDuelHistory() { return duelHistory != null ? duelHistory : new ArrayList<>(); }
    public void addDuelHistory(String opponentName, boolean won, float myHPPercent, float opHPPercent) {
        if (duelHistory == null) duelHistory = new ArrayList<>();
        String entry = (won ? "V" : "D") + "|" + opponentName + "|" + (int)(myHPPercent * 100) + "%|" + (int)(opHPPercent * 100) + "%";
        duelHistory.add(0, entry); // Plus recent en premier
        if (duelHistory.size() > 10) duelHistory.remove(duelHistory.size() - 1); // Max 10
    }

    public String serializeDuelHistory() {
        if (duelHistory == null || duelHistory.isEmpty()) return "";
        return String.join(";;", duelHistory);
    }

    public void deserializeDuelHistory() {
        if (duelHistoryData == null || duelHistoryData.isEmpty()) return;
        if (duelHistory == null) duelHistory = new ArrayList<>();
        duelHistory.clear();
        for (String entry : duelHistoryData.split(";;")) {
            if (!entry.isEmpty()) duelHistory.add(entry);
        }
    }

    public void clearDuelHistory() {
        if (duelHistory != null) duelHistory.clear();
        duelHistoryData = "";
    }

    public void clearSkillProcs() { skillProcs.clear(); }

    public double getKDR() {
        if (playerDeaths == 0) return playerKills;
        return (double) playerKills / playerDeaths;
    }

    public boolean isPK() {
        return forcePK || (playerKills >= 10 && getKDR() >= 2.0);
    }
    public boolean isForcePK() { return forcePK; }
    public void setForcePK(boolean v) { this.forcePK = v; }
    public String getQuestData() { return questData; }
    public void setQuestData(String v) { this.questData = v; }
    public String getCooldownData() { return cooldownData; }
    public void setCooldownData(String v) { this.cooldownData = v; }
    public String getElixirs() { return elixirs; }
    public void setElixirs(String v) { this.elixirs = v != null ? v : ""; }
    public long getBounty() { return bounty; }
    public void addBounty(long amount) { this.bounty += amount; }
    public long collectBounty() { long b = bounty; bounty = 0; return b; }

    public void addPlayerKill() {
        if (this.playerKills < Integer.MAX_VALUE) this.playerKills++;
        this.killStreak++;
        if (this.killStreak > this.bestKillStreak) {
            this.bestKillStreak = this.killStreak;
        }
        // Devenir PK = excommunication automatique
        if (isPK() && !"LAIQUE".equals(this.churchRank)) {
            this.churchRank = "LAIQUE";
            this.faith = 0;
        }
    }

    public void addPlayerDeath() {
        this.playerDeaths++;
        this.killStreak = 0;
    }

    // Points investis par le joueur (sans bonus de classe)
    public int getStrength() { return strength; }
    public int getEndurance() { return endurance; }
    public int getAgility() { return agility; }
    public int getVitality() { return vitality; }
    public int getIntelligence() { return intelligence; }
    public int getLuck() { return luck; }

    // ================= GETTERS (TOTAUX AVEC BONUS DE CLASSE + TITRE) =================
    // statMultiplier : x2 pendant la rune Arkies Domini (2026-11-17), 1 sinon
    public int getTotalStrength() { return boosted(strength + getClassBonusStr() + com.eldanior.system.titles.TitleBonuses.stat(this, 0)); }
    public int getTotalEndurance() { return boosted(endurance + getClassBonusEnd() + com.eldanior.system.titles.TitleBonuses.stat(this, 3)); }
    public int getTotalAgility() { return boosted(agility + getClassBonusAgl() + com.eldanior.system.titles.TitleBonuses.stat(this, 4)); }
    public int getTotalVitality() { return boosted(vitality + getClassBonusVit() + com.eldanior.system.titles.TitleBonuses.stat(this, 1)); }
    public int getTotalIntelligence() { return boosted(intelligence + getClassBonusInt() + com.eldanior.system.titles.TitleBonuses.stat(this, 2)); }
    public int getTotalLuck() { return boosted(luck + getClassBonusLck() + com.eldanior.system.titles.TitleBonuses.stat(this, 5)); }

    /** Applique le multiplicateur temporaire des caracteristiques. */
    public int boosted(int points) { return statMultiplier == 1f ? points : Math.round(points * statMultiplier); }
    public float getStatMultiplier() { return statMultiplier; }
    public void setStatMultiplier(float m) { this.statMultiplier = m > 0 ? m : 1f; }

    public int getMaxMana() { return getTotalIntelligence() * 10; }

    // Utilitaires internes pour récupérer le bonus de classe
    private int getClassBonusStr() {
        ClassModel model = ClassManager.get(this.classId);
        return model != null ? model.getBonusStr() : 0;
    }
    private int getClassBonusEnd() {
        ClassModel model = ClassManager.get(this.classId);
        return model != null ? model.getBonusEnd() : 0;
    }
    private int getClassBonusAgl() {
        ClassModel model = ClassManager.get(this.classId);
        return model != null ? model.getBonusAgl() : 0;
    }
    private int getClassBonusVit() {
        ClassModel model = ClassManager.get(this.classId);
        return model != null ? model.getBonusVit() : 0;
    }
    private int getClassBonusInt() {
        ClassModel model = ClassManager.get(this.classId);
        return model != null ? model.getBonusInt() : 0;
    }
    private int getClassBonusLck() {
        ClassModel model = ClassManager.get(this.classId);
        return model != null ? model.getBonusLck() : 0;
    }

    public UUID getLastVictimUUID() { return lastVictimUUID; }
    public float getAuraPhysicalBonus() { return auraPhysicalBonus; }
    public void setAuraPhysicalBonus(float auraPhysicalBonus) { this.auraPhysicalBonus = auraPhysicalBonus; }
    public float[] getCraftBonuses() { return craftBonuses; }
    public String getCraftBonusKey() { return craftBonusKey; }
    public void setCraftBonuses(float[] bonuses, String key) { this.craftBonuses = bonuses; this.craftBonusKey = key; }
    public com.eldanior.system.bijoux.BijouCatalog.Effects getBijouEffects() { return bijouEffects; }
    public void setBijouEffects(com.eldanior.system.bijoux.BijouCatalog.Effects fx) { this.bijouEffects = fx; }
    /** Statuts actifs (id -> {fin en ms, cumuls}) : modifie en place par le package statuts. */
    public Map<String, long[]> getStatuts() { return statuts; }
    public float getAuraDominationBonus() { return auraDominationBonus; }
    public void setAuraDominationBonus(float v) { this.auraDominationBonus = v; }
    public float getAuraSubmissionMalus() { return auraSubmissionMalus; }
    public void setAuraSubmissionMalus(float v) { this.auraSubmissionMalus = v; }
    public void setLastVictimUUID(UUID lastVictimUUID) { this.lastVictimUUID = lastVictimUUID; }
    public int getHauntingThrustStacks() { return hauntingThrustStacks; }
    public void setHauntingThrustStacks(int stacks) { this.hauntingThrustStacks = stacks; }
    public long getLastDamageTakenTime() { return lastDamageTakenTime; }
    public void setLastDamageTakenTime(long time) { this.previousDamageTakenTime = this.lastDamageTakenTime; this.lastDamageTakenTime = time; }
    /** Heure du coup recu precedent le dernier (pendant le calcul d'un coup : celui d'avant ce coup). */
    public long getPreviousDamageTakenTime() { return previousDamageTakenTime; }
    public long getLastAttackTime() { return lastAttackTime; }
    public void setLastAttackTime(long time) { this.lastAttackTime = time; }
    public boolean wasLastAttackCrit() { return lastAttackWasCrit; }
    public void setLastAttackWasCrit(boolean crit) { this.lastAttackWasCrit = crit; }

    // ================= SETTERS =================
    public void setLevel(int level) { this.level = level; }
    public void setExperience(int experience) { this.experience = experience; }
    public void setAttributePoints(int points) { this.attributePoints = points; }
    public void setPlayerClass(String playerClass) { this.playerClass = playerClass; }
    public void setPlayerClassId(String classId) { this.classId = classId; }

    /** false : la fenetre d'accueil (accueil.WelcomePage) s'ouvre a la connexion. */
    public boolean isOnboardingDone() { return onboardingDone; }
    public void setOnboardingDone(boolean done) { this.onboardingDone = done; }

    /** false : le joueur est enferme dans le Hub de la premiere connexion jusqu'a ce qu'il prenne son portail (territory/hub). */
    public boolean isHubDone() { return hubDone; }
    public void setHubDone(boolean done) { this.hubDone = done; }

    // --- Evolution de classe : sauvegarde des choix ---
    public List<String> getSavedEvolutionChoices() {
        if (savedEvolutionChoices == null || savedEvolutionChoices.isEmpty()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(savedEvolutionChoices.split(",")));
    }
    public void setSavedEvolutionChoices(List<String> choices) {
        this.savedEvolutionChoices = (choices == null || choices.isEmpty()) ? "" : String.join(",", choices);
    }
    public void clearSavedEvolutionChoices() { this.savedEvolutionChoices = ""; }
    public int getEvolutionRerolls() { return evolutionRerolls; }
    public void setEvolutionRerolls(int rerolls) { this.evolutionRerolls = rerolls; }
    public void useReroll() { this.evolutionRerolls++; }
    public int getEvolutionPity() { return evolutionPity; }
    public void setEvolutionPity(int pity) { this.evolutionPity = Math.max(0, pity); }

    public void setCurrentTitle(String title) { this.currentTitle = title != null ? title : ""; this.titleCacheKey = null; }

    // ---- Titres a rangs, epreuves, compteurs (refonte du 2026-12-20) ----
    /** Rang atteint d'un titre obtenu (1 par defaut), 0 s'il n'est pas obtenu. */
    public int getTitleRank(String titleId) {
        if (titleId == null || unlockedTitles == null || !unlockedTitles.contains(titleId)) return 0;
        return Math.max(1, titleRanks.getOrDefault(titleId, 1));
    }
    /** Pose le rang d'un titre : 0 le retire (et le desequipe), sinon l'ajoute aux titres obtenus. */
    public void setTitleRank(String titleId, int rank) {
        if (rank <= 0) { removeTitle(titleId); return; }
        addTitle(titleId);
        titleRanks.put(titleId, rank);
        titleTrials.remove(titleId);
        titleCacheKey = null;
    }
    public Map<String, String> getTitleTrials() { return titleTrials; }
    public Map<String, Long> getCounters() { return counters; }
    public long getTitleChangedAt() { return titleChangedAt; }
    public void setTitleChangedAt(long t) { this.titleChangedAt = t; }
    public Object getTitleCache(String key) { return key.equals(titleCacheKey) ? titleCache : null; }
    public void setTitleCache(String key, Object cache) { this.titleCacheKey = key; this.titleCache = cache; }

    private static Map<String, Integer> decodeIntMap(String v) {
        Map<String, Integer> out = new HashMap<>();
        if (v == null || v.isEmpty()) return out;
        for (String e : v.split(";")) {
            int i = e.lastIndexOf('=');
            if (i <= 0) continue;
            try { out.put(e.substring(0, i), Integer.parseInt(e.substring(i + 1))); } catch (NumberFormatException ignored) { }
        }
        return out;
    }

    private static String encodeMap(Map<String, ? extends Number> m) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, ? extends Number> e : m.entrySet()) {
            if (sb.length() > 0) sb.append(';');
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }
    public void setGuildRank(String guildRank) { this.guildRank = guildRank; }
    public void setNobilityRank(String rank) { this.nobilityRank = rank; }
    public void setNobleFamilyId(String id) { this.nobleFamilyId = id; }
    public void setStatus(String role) { this.status = role; }
    public void setDignity(int dignity) { this.dignity = dignity; }
    public void setChurchRank(String rank) { this.churchRank = rank; }
    public void setFaith(int faith) { this.faith = faith; }

    public boolean isPatriarch() { return "PATRIARCH".equals(status); }
    /** Rang dans la famille, null sans famille. */
    public FamilyRole getFamilyRole() {
        return FamilyRole.of(status);
    }
    public boolean canInviteToFamily() {
        var role = getFamilyRole();
        return role != null && role.canInvite();
    }

    // Ces setters ne modifient que les points de base (ex: lors d'un Level Up)
    public void setStrength(int strength) { this.strength = strength; }
    public void setEndurance(int endurance) { this.endurance = endurance; }
    public void setAgility(int agility) { this.agility = agility; }
    public void setVitality(int vitality) { this.vitality = vitality; }
    public void setIntelligence(int intelligence) { this.intelligence = intelligence; }
    public void setLuck(int luck) { this.luck = luck; }
    public void setMoney(long money) { this.money = Math.max(0, money); }

    public void addTitle(String title) {
        if (this.unlockedTitles == null) this.unlockedTitles = new ArrayList<>();
        if (!this.unlockedTitles.contains(title)) {
            this.unlockedTitles.add(title);
            this.titleCacheKey = null;
        }
    }

    public void removeTitle(String titleId) {
        if (this.unlockedTitles != null) {
            this.unlockedTitles.remove(titleId);
        }
        this.titleRanks.remove(titleId);
        this.titleTrials.remove(titleId);
        this.titleCacheKey = null;
        // Titre retire alors qu'il etait equipe : plus aucun titre (aucun effet sans titre, refonte du 2026-12-20)
        if (titleId.equals(this.currentTitle)) {
            this.currentTitle = "";
        }
    }

    public void resetTitles() {
        this.unlockedTitles = new ArrayList<>();
        this.unlockedTitles.add("novice");
        this.currentTitle = "";
        this.titleRanks = new HashMap<>();
        this.titleTrials = new HashMap<>();
        this.titleCacheKey = null;
        this.mobKills = new HashMap<>();
        this.chestsDiscovered = 0;
        this.territoriesDiscovered = 0;
        this.dungeonsDiscovered = 0;
        this.discoveredParcelIds = new HashSet<>();
        this.playerKills = 0;
        this.playerDeaths = 0;
        this.killStreak = 0;
        this.bestKillStreak = 0;
        this.duelWins = 0;
        this.duelLosses = 0;
        this.duelStreak = 0;
        this.duelBestStreak = 0;
        this.bounty = 0;
    }

    public int getMobKillCountContaining(String keyword) {
        String key = keyword.toLowerCase();
        int total = 0;
        for (Map.Entry<String, Integer> entry : mobKills.entrySet()) {
            if (entry.getKey().contains(key)) {
                total += entry.getValue();
            }
        }
        return total;
    }

    public int getTotalMobKills() {
        return mobKills.values().stream().mapToInt(Integer::intValue).sum();
    }

    public void addMobKill(String mobTypeId) {
        String key = mobTypeId.toLowerCase();
        mobKills.put(key, mobKills.getOrDefault(key, 0) + 1);
    }

    public void addMoney(long amount) {
        if (amount < 0) {
            removeMoney(-amount);
            return;
        }
        this.money += amount;
    }
    public boolean removeMoney(long amount) {
        if (amount < 0 || this.money < amount) return false;
        this.money -= amount;
        return true;
    }
}