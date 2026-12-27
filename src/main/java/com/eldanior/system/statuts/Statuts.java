package com.eldanior.system.statuts;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Effects.EffectsManager;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.PassiveHooks;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Effets de statut (2026-11-29) : malédictions et effets de combat, definis dans scripts/statuts/conception.py.
 *
 * Joueur : le statut est garde dans PlayerLevelData (heure de fin reelle + cumuls), la mecanique est appliquee par les
 * points d'accroche (StatConfig, GlobalRegenSystem, CombatStatsSystem, RuneSpellRuntime, addExperience, corps a la mort) et
 * par StatutTickSystem (fin, degats dans le temps, contagion, endurance, visuel). Monstre : seul l'effet visuel est pose.
 *
 * Passifs qui contrent : Esprit d'Acier (duree des maledictions), Ame Inflexible (ignorer une malediction), Corps Endurci
 * (malus de stats reduits), Resilience (immunite apres un effet de combat), Regard du Defi (Peur), Renvoi du Mal.
 * Thread du monde.
 */
public final class Statuts {

    private Statuts() {}

    /** Effet du jeu pose au 5e cumul de Gel progressif. */
    static final String FREEZE_EFFECT = "Elda_Gel";
    static final float FREEZE_SECONDS = 2f;

    /** Source d'un statut (joueur ou PNJ) : Expose, Renvoi du Mal. Non sauvegarde. */
    private static final Map<UUID, Map<StatutType, UUID>> SOURCES = new ConcurrentHashMap<>();
    /** Resilience : joueur -> statut -> fin de l'immunite (ms). */
    private static final Map<UUID, Map<StatutType, Long>> IMMUNE = new ConcurrentHashMap<>();

    public enum Result { APPLIED, RESISTED, IMMUNE, REFLECTED, NOT_PLAYER }

    // ========================================================================================= lecture

    /** Cumuls actifs (0 si absent ou expire). */
    public static int stacks(PlayerLevelData data, StatutType t) {
        if (data == null) return 0;
        long[] s = data.getStatuts().get(t.name());
        return s != null && s[0] > System.currentTimeMillis() ? (int) s[1] : 0;
    }

    public static boolean has(PlayerLevelData data, StatutType t) { return stacks(data, t) > 0; }

    /** Secondes restantes (0 si absent). */
    public static float remaining(PlayerLevelData data, StatutType t) {
        long[] s = data != null ? data.getStatuts().get(t.name()) : null;
        return s == null ? 0f : Math.max(0f, (s[0] - System.currentTimeMillis()) / 1000f);
    }

    /** Facteur des malus de stats (Corps Endurci). */
    private static float hardening(PlayerLevelData data) {
        float v = PassiveHooks.value(data, PassiveSkill.HARDENED_BODY);
        return 1f - Math.min(0.9f, v / 100f);
    }

    /** Multiplicateur d'une stat (nom de StatConfig) par les statuts actifs. Appele par StatConfig.getFinalValue. */
    public static float statMultiplier(PlayerLevelData data, String statName) {
        if (data == null || data.getStatuts().isEmpty()) return 1f;
        float mult = 1f, hard = -1f;
        long now = System.currentTimeMillis();
        for (Map.Entry<String, long[]> e : data.getStatuts().entrySet()) {
            if (e.getValue()[0] <= now) continue;
            StatutType t = type(e.getKey());
            if (t == null) continue;
            float pct = t.def().statPct(statName);
            if (pct == 0f) continue;
            if (pct < 0f) {
                if (hard < 0f) hard = hardening(data);
                pct *= hard;
            }
            mult *= Math.max(0.05f, 1f + pct * e.getValue()[1] / 100f);
        }
        return mult;
    }

    /** Regeneration : VITALITY -> soins, INTELLIGENCE -> mana. Appele par GlobalRegenSystem. */
    public static float regenMultiplier(PlayerLevelData data, String statName) {
        boolean life = "VITALITY".equals(statName), mana = "INTELLIGENCE".equals(statName);
        if (!life && !mana) return 1f;
        float mult = 1f + bijou(data, life ? BijouStat.SOINS : BijouStat.MANA) / 100f;   // bijoux (2026-12-14)
        for (Active a : actives(data)) {
            float pct = life ? a.type.def().soins : a.type.def().manaRegen;
            if (pct != 0f) mult *= Math.max(0f, 1f + pct * a.stacks / 100f);
        }
        return mult;
    }

    /** Degats recus (Fragilite, Armure Brisee, Expose, vulnerabilites). Appele par CombatStatsSystem. */
    public static float damageTakenMultiplier(Ref<EntityStore> victim, PlayerLevelData data, UUID attacker, String causeId,
                                              ComponentAccessor<EntityStore> store) {
        float mult = com.eldanior.system.skills.runes.spells.Elixirs.damageTakenMultiplier(data, causeId);   // Pilule Yin (2026-12-20)
        for (Active a : actives(data)) {
            StatutDef d = a.type.def();
            if (d.recus != 0f) {
                if (d.sourceSeule) {
                    UUID src = source(victim, a.type, store);
                    if (src == null || !src.equals(attacker)) continue;
                }
                mult *= 1f + d.recus * a.stacks / 100f;
            }
            if (d.elementPct != 0f && causeId != null) {
                for (String w : d.elements) if (causeId.contains(w)) { mult *= 1f + d.elementPct * a.stacks / 100f; break; }
            }
        }
        return mult;
    }

    /** Degats infliges (aucun statut ne s'en sert encore). */
    public static float damageDealtMultiplier(PlayerLevelData data) {
        float mult = 1f;
        for (Active a : actives(data)) if (a.type.def().infliges != 0f) mult *= Math.max(0f, 1f + a.type.def().infliges * a.stacks / 100f);
        return mult;
    }

    public static float xpMultiplier(PlayerLevelData data) {
        float mult = 1f + bijou(data, BijouStat.XP) / 100f;                          // bijoux (2026-12-14)
        for (Active a : actives(data)) if (a.type.def().xp != 0f) mult *= Math.max(0f, 1f + a.type.def().xp * a.stacks / 100f);
        return mult;
    }

    /** Part de mana en plus a payer pour une rune (Mana Fele), en fraction du cout ; negative = mana rendu (bijoux). */
    public static float runeCostExtra(PlayerLevelData data) {
        float extra = -bijou(data, BijouStat.COUT_RUNES) / 100f;                     // bijoux (2026-12-14)
        extra += com.eldanior.system.skills.runes.spells.Elixirs.runeCostExtra(data);  // Eveil des Meridiens (2026-12-20)
        for (Active a : actives(data)) extra += a.type.def().coutRunes * a.stacks / 100f;
        return extra;
    }

    /** Multiplicateur des objets laisses dans le corps a la mort (Malediction du Pillard). */
    public static float deathLossMultiplier(PlayerLevelData data) {
        float mult = 1f;
        for (Active a : actives(data)) mult *= a.type.def().pertesMort;
        return mult;
    }

    public static boolean silenced(PlayerLevelData data) {
        for (Active a : actives(data)) if (a.type.def().silence) return true;
        return false;
    }

    public static boolean cannotAttack(PlayerLevelData data) {
        for (Active a : actives(data)) if (a.type.def().sansAttaque) return true;
        return false;
    }

    private enum BijouStat { XP, SOINS, MANA, COUT_RUNES }

    /** Effet des bijoux portes en % (0 sans bijou). */
    private static float bijou(PlayerLevelData data, BijouStat k) {
        com.eldanior.system.bijoux.BijouCatalog.Effects fx = data != null ? data.getBijouEffects() : null;
        if (fx == null) return 0f;
        return switch (k) {
            case XP -> fx.xp;
            case SOINS -> fx.soins;
            case MANA -> fx.mana;
            case COUT_RUNES -> fx.coutRunes;
        };
    }

    /** Statut actif et ses cumuls. */
    record Active(StatutType type, int stacks, long end) {}

    static java.util.List<Active> actives(PlayerLevelData data) {
        if (data == null || data.getStatuts().isEmpty()) return java.util.List.of();
        long now = System.currentTimeMillis();
        java.util.List<Active> out = new java.util.ArrayList<>(data.getStatuts().size());
        for (Map.Entry<String, long[]> e : data.getStatuts().entrySet()) {
            if (e.getValue()[0] <= now) continue;
            StatutType t = type(e.getKey());
            if (t != null) out.add(new Active(t, (int) e.getValue()[1], e.getValue()[0]));
        }
        return out;
    }

    static StatutType type(String id) {
        try { return StatutType.valueOf(id); } catch (IllegalArgumentException e) { return null; }
    }

    /** Signature des statuts qui touchent les stats (pour savoir quand recalculer). */
    static String statSignature(PlayerLevelData data) {
        StringBuilder sb = new StringBuilder();
        for (Active a : actives(data)) if (!a.type.def().stats.isEmpty()) sb.append(a.type.name()).append(a.stacks).append(';');
        sb.append(com.eldanior.system.skills.runes.spells.Elixirs.signature(data));        // consommables (2026-12-20)
        return sb.toString();
    }

    // ========================================================================================= pose et retrait

    /**
     * Pose un statut sur une entite. seconds &lt;= 0 : duree par defaut ; stacks : cumuls ajoutes (plafonnes) ; source : celui qui
     * le lance (peut etre null). Joueur : passifs de contre, sauvegarde, visuel ; monstre : visuel seul. Thread du monde.
     */
    public static Result apply(Ref<EntityStore> target, Store<EntityStore> store, StatutType t, float seconds, int stacks,
                               Ref<EntityStore> source) {
        if (target == null || !target.isValid() || t == null) return Result.NOT_PLAYER;
        StatutDef d = t.def();
        float dur = seconds > 0 ? seconds : d.dureeDefaut;
        PlayerLevelData data = store.getComponent(target, EldaniorSystem.get().getPlayerLevelDataType());
        if (data == null) {                                                          // monstre ou PNJ : visuel seul
            EffectsManager.applyCustomEffect(target, d.effectId, dur, OverlapBehavior.OVERWRITE, store);
            return Result.NOT_PLAYER;
        }
        UUID uuid = uuid(target, store);
        PlayerRef pr = store.getComponent(target, PlayerRef.getComponentType());
        UUID src = source != null && source.isValid() ? uuid(source, store) : null;

        Long immuneUntil = uuid != null ? IMMUNE.getOrDefault(uuid, Map.of()).get(t) : null;
        if (immuneUntil != null && immuneUntil > System.currentTimeMillis()) return Result.IMMUNE;
        if (com.eldanior.system.skills.runes.spells.Elixirs.immune(uuid, t)) return Result.IMMUNE;   // pilules et herbes (2026-12-20)

        // Bijoux portes (2026-12-14, bijoux/BijouCatalog) : chance de resister (100 % = immunite), puis duree reduite
        com.eldanior.system.bijoux.BijouCatalog.Effects bij = data.getBijouEffects();
        if (bij != null) {
            float chance = bij.resistChance(t);
            if (chance > 0f && ThreadLocalRandom.current().nextFloat() < chance) {
                if (pr != null) NotificationHelper.sendSuccess(pr, bij.resistSource(t) + " : vous résistez à " + d.nom + ".");
                return Result.RESISTED;
            }
            dur *= 1f - bij.durationCut(d.malediction);
        }

        if (d.malediction) {
            float ignore = PassiveHooks.value(data, PassiveSkill.UNBENDING_SOUL);
            if (ignore > 0 && ThreadLocalRandom.current().nextFloat() * 100f < ignore) {
                data.addSkillProc(PassiveSkill.UNBENDING_SOUL.name());
                if (pr != null) NotificationHelper.sendSuccess(pr, "Âme Inflexible : vous résistez à " + d.nom + ".");
                return Result.RESISTED;
            }
            float reflect = PassiveHooks.value(data, PassiveSkill.CURSE_REFLECT);
            if (reflect > 0 && source != null && source.isValid() && !source.equals(target)
                    && ThreadLocalRandom.current().nextFloat() * 100f < reflect) {
                data.addSkillProc(PassiveSkill.CURSE_REFLECT.name());
                if (pr != null) NotificationHelper.sendSuccess(pr, "Renvoi du Mal : " + d.nom + " retourne à son lanceur.");
                apply(source, store, t, seconds, stacks, null);                       // pas de renvoi du renvoi (source null)
                return Result.REFLECTED;
            }
            float shorter = PassiveHooks.value(data, PassiveSkill.IRON_SPIRIT);
            if (shorter > 0) { dur *= 1f - Math.min(0.9f, shorter / 100f); data.addSkillProc(PassiveSkill.IRON_SPIRIT.name()); }
        }
        if (t == StatutType.PEUR) {
            float defy = PassiveHooks.value(data, PassiveSkill.DEFIANT_GAZE);
            if (defy >= 100f) {
                data.addSkillProc(PassiveSkill.DEFIANT_GAZE.name());
                if (pr != null) NotificationHelper.sendSuccess(pr, "Regard du Défi : la peur n'a pas de prise sur vous.");
                return Result.RESISTED;
            }
            if (defy > 0) { dur *= 1f - defy / 100f; data.addSkillProc(PassiveSkill.DEFIANT_GAZE.name()); }
        }
        if (t == StatutType.PEUR || t == StatutType.AVEUGLE) {                      // Art des Deux Ames (2026-12-19)
            float two = PassiveHooks.value(data, PassiveSkill.TWO_SOULS);
            if (two > 0) { dur *= 1f - Math.min(0.9f, two / 100f); data.addSkillProc(PassiveSkill.TWO_SOULS.name()); }
        }
        if (t == StatutType.EMBRUME) {                                               // Flamme Azur Primordiale (2026-12-19)
            float azure = PassiveHooks.value(data, PassiveSkill.AZURE_FLAME);
            if (azure > 0) { dur *= 1f - Math.min(0.9f, azure / 100f); data.addSkillProc(PassiveSkill.AZURE_FLAME.name()); }
        }

        long now = System.currentTimeMillis();
        long[] cur = data.getStatuts().get(t.name());
        int prev = cur != null && cur[0] > now ? (int) cur[1] : 0;
        int total = Math.min(d.cumulsMax, prev + Math.max(1, stacks));
        long end = Math.max(cur != null && cur[0] > now ? cur[0] : 0L, now + (long) (dur * 1000));
        data.getStatuts().put(t.name(), new long[]{end, total});
        if (uuid != null && src != null) SOURCES.computeIfAbsent(uuid, _ -> new ConcurrentHashMap<>()).put(t, src);

        if (d.gel > 0 && total >= d.gel) {                                            // Gel progressif : gele net
            data.getStatuts().remove(t.name());
            EffectsManager.removeEffect(target, d.effectId, store);
            EffectsManager.applyCustomEffect(target, FREEZE_EFFECT, FREEZE_SECONDS, OverlapBehavior.OVERWRITE, store);
            if (pr != null) NotificationHelper.sendDanger(pr, "Vous êtes gelé !");
            return Result.APPLIED;
        }
        EffectsManager.applyCustomEffect(target, d.effectId, (end - now) / 1000f, OverlapBehavior.OVERWRITE, store);
        if (pr != null && prev == 0)
            NotificationHelper.sendDanger(pr, (d.malediction ? "Malédiction : " : "") + d.nom + " — " + d.description);
        return Result.APPLIED;
    }

    /** Retire un statut (purification, admin). Le recalcul des stats se fait au prochain passage de StatutTickSystem. */
    public static boolean remove(Ref<EntityStore> target, Store<EntityStore> store, StatutType t) {
        PlayerLevelData data = target != null && target.isValid() ? store.getComponent(target, EldaniorSystem.get().getPlayerLevelDataType()) : null;
        EffectsManager.removeEffect(target, t.def().effectId, store);
        if (data == null) return false;
        boolean had = data.getStatuts().remove(t.name()) != null;
        UUID uuid = uuid(target, store);
        if (uuid != null) { Map<StatutType, UUID> m = SOURCES.get(uuid); if (m != null) m.remove(t); }
        if (had && !t.isMalediction()) startImmunity(uuid, data, t);
        return had;
    }

    /** Sang Pur et purifications ordinaires : retire les effets de combat, jamais les maledictions. */
    public static int purgeCombat(Ref<EntityStore> target, Store<EntityStore> store) {
        PlayerLevelData data = target != null && target.isValid() ? store.getComponent(target, EldaniorSystem.get().getPlayerLevelDataType()) : null;
        if (data == null) return 0;
        int n = 0;
        for (StatutType t : StatutType.values()) if (!t.isMalediction() && data.getStatuts().containsKey(t.name()) && remove(target, store, t)) n++;
        return n;
    }

    /** Tout retirer (admin, remise a zero). */
    public static int clear(Ref<EntityStore> target, Store<EntityStore> store) {
        int n = 0;
        for (StatutType t : StatutType.values()) if (remove(target, store, t)) n++;
        return n;
    }

    /** Mort : les effets de combat tombent, les maledictions restent (leur visuel revient apres la reapparition). */
    public static void onDeath(PlayerLevelData data) {
        if (data == null) return;
        data.getStatuts().keySet().removeIf(id -> { StatutType t = type(id); return t == null || !t.isMalediction(); });
    }

    /** Resilience : immunite a ce statut pendant v secondes apres sa fin. */
    static void startImmunity(UUID uuid, PlayerLevelData data, StatutType t) {
        if (uuid == null) return;
        float v = PassiveHooks.value(data, PassiveSkill.RESILIENCE);
        if (v <= 0) return;
        IMMUNE.computeIfAbsent(uuid, _ -> new ConcurrentHashMap<>()).put(t, System.currentTimeMillis() + (long) (v * 1000));
        data.addSkillProc(PassiveSkill.RESILIENCE.name());
    }

    static UUID source(Ref<EntityStore> victim, StatutType t, ComponentAccessor<EntityStore> store) {
        UUID uuid = uuid(victim, store);
        Map<StatutType, UUID> m = uuid != null ? SOURCES.get(uuid) : null;
        return m != null ? m.get(t) : null;
    }

    static UUID uuid(Ref<EntityStore> ref, ComponentAccessor<EntityStore> store) {
        if (ref == null || !ref.isValid()) return null;
        UUIDComponent id = store.getComponent(ref, UUIDComponent.getComponentType());
        return id != null ? id.getUuid() : null;
    }

    /** Deconnexion : etat non sauvegarde oublie. */
    public static void forget(UUID uuid) {
        if (uuid == null) return;
        SOURCES.remove(uuid);
        IMMUNE.remove(uuid);
        StatutTickSystem.forget(uuid);
    }

    /** Statuts expires retires de la sauvegarde ; renvoie ceux qui viennent de finir (pour le Sceau de Mort, la Resilience). */
    static java.util.List<StatutType> expire(PlayerLevelData data) {
        java.util.List<StatutType> ended = new java.util.ArrayList<>();
        long now = System.currentTimeMillis();
        for (Iterator<Map.Entry<String, long[]>> it = data.getStatuts().entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, long[]> e = it.next();
            if (e.getValue()[0] > now) continue;
            it.remove();
            StatutType t = type(e.getKey());
            if (t != null) ended.add(t);
            else EldaniorLogger.warn("[Statuts] statut inconnu retire : " + e.getKey());
        }
        return ended;
    }
}
