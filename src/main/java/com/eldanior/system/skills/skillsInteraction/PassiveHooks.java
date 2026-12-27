package com.eldanior.system.skills.skillsInteraction;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Effects.EffectsManager;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skills.passives.Divin.PouvoirsDivins;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageSystems;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import com.eldanior.system.util.Players;

/**
 * Passifs qui agissent hors du calcul d'un coup (ajoutes le 2026-11-29) : ennemi tue (Festin du Vainqueur, Elan du
 * Chasseur), runes (Affinite Runique, Flux Runique, Economie Arcanique), groupe (Etendard de Guerre), prix des marchands
 * (Langue d'Argent), renvoi des Epines, charges du Brise-Armure et protection du Dernier Rempart.
 * Le minage (Prospecteur) est dans ProspectorBreakEvent, la course (Pas Leger) dans PassiveTickSystem, l'XP (Erudit) dans
 * PlayerLevelData.addExperience.
 *
 * Aucune particule ni aucun message (decision du 2026-11-24 sur les passifs).
 */
public final class PassiveHooks {

    private PassiveHooks() {}

    // ================================================================================================= outils

    /** Valeur d'un passif actif du joueur (maitrise comprise), 0 s'il ne l'a pas. */
    public static float value(PlayerLevelData data, PassiveSkill skill) {
        if (data == null) return 0f;
        int rank = data.getPassiveRank(skill);
        return rank <= 0 ? 0f : skill.getLogic().getValue(rank, data.isSkillMastered(skill.name()));
    }

    public static PlayerLevelData data(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (ref == null || !ref.isValid() || store == null) return null;
        try { return store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType()); } catch (Exception e) { return null; }
    }

    private static void heal(Ref<EntityStore> ref, Store<EntityStore> store, float percentOfMax) {
        EntityStatMap map = store.getComponent(ref, EntityStatMap.getComponentType());
        EntityStatValue hp = map != null ? map.get(DefaultEntityStatTypes.getHealth()) : null;
        if (hp == null || hp.get() <= 0) return;
        map.setStatValue(DefaultEntityStatTypes.getHealth(), Math.min(hp.getMax(), hp.get() + hp.getMax() * percentOfMax / 100f));
    }

    // ================================================================================================= CommandBuffer du combat

    /** CommandBuffer du coup en cours (pose par CombatStatsSystem) : les Epines s'en servent pour frapper. */
    private static final ThreadLocal<CommandBuffer<EntityStore>> COMBAT_CB = new ThreadLocal<>();

    public static void beginCombat(CommandBuffer<EntityStore> cb) { COMBAT_CB.set(cb); }

    public static void endCombat() { COMBAT_CB.remove(); }

    // ================================================================================================= Epines

    /** Coups renvoyes par les Epines : ils ne recoivent pas les bonus de l'attaquant et ne sont jamais renvoyes a leur tour. */
    private static final Set<Damage> REFLECTED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    public static boolean isReflected(Damage d) { return d != null && REFLECTED.contains(d); }

    /** Renvoie amount degats physiques de holder vers target. */
    static boolean reflect(Ref<EntityStore> holder, Ref<EntityStore> target, float amount) {
        CommandBuffer<EntityStore> cb = COMBAT_CB.get();
        if (cb == null || amount < 0.5f || target == null || !target.isValid()) return false;
        try {
            Damage d = new Damage(new Damage.EntitySource(holder), DamageCause.getAssetMap().getIndex("Physical"), amount);
            REFLECTED.add(d);
            DamageSystems.executeDamage(target, cb, d);
            return true;
        } catch (Exception e) {
            EldaniorLogger.error("PassiveHooks: epines", e);
            return false;
        }
    }

    // ================================================================================================= Brise-Armure

    /** Charges sur une cible : {pourcentage par charge, nombre de charges, fin (ms)}. */
    private static final Map<Ref<EntityStore>, float[]> ARMOR_BREAK = new ConcurrentHashMap<>();
    private static final long ARMOR_BREAK_MS = 5000;
    private static final int ARMOR_BREAK_MAX = 5;

    static void addArmorBreak(Ref<EntityStore> victim, float percentPerStack) {
        long now = System.currentTimeMillis();
        if (ARMOR_BREAK.size() > 512) ARMOR_BREAK.entrySet().removeIf(e -> e.getValue()[2] < now || !e.getKey().isValid());
        ARMOR_BREAK.compute(victim, (_, cur) -> {
            if (cur == null || cur[2] < now) return new float[]{percentPerStack, 1, now + ARMOR_BREAK_MS};
            return new float[]{Math.max(cur[0], percentPerStack), Math.min(ARMOR_BREAK_MAX, cur[1] + 1), now + ARMOR_BREAK_MS};
        });
    }

    /** Multiplicateur des degats subis par cette cible (charges de Brise-Armure encore actives), quel que soit l'attaquant. */
    public static float armorBreakMultiplier(Ref<EntityStore> victim) {
        float[] cur = victim != null ? ARMOR_BREAK.get(victim) : null;
        if (cur == null) return 1f;
        if (cur[2] < System.currentTimeMillis()) { ARMOR_BREAK.remove(victim, cur); return 1f; }
        return 1f + cur[0] * cur[1] / 100f;
    }

    // ================================================================================================= Dernier Rempart

    private static final Map<Ref<EntityStore>, Long> LAST_STAND = new ConcurrentHashMap<>();

    static void startLastStand(Ref<EntityStore> ref) { LAST_STAND.put(ref, System.currentTimeMillis() + 3000); }

    static boolean lastStandActive(Ref<EntityStore> ref) {
        Long until = ref != null ? LAST_STAND.get(ref) : null;
        if (until == null) return false;
        if (until < System.currentTimeMillis()) { LAST_STAND.remove(ref, until); return false; }
        return true;
    }

    // ================================================================================================= Etendard de Guerre

    /** Bonus de degats d'un attaquant grace aux Etendards des membres de son groupe a 15 blocs (le meilleur seulement). */
    public static float bannerMultiplier(Ref<EntityStore> attacker, Store<EntityStore> store) {
        float best = 0f;
        PlayerLevelData holder = null;
        try {
            for (Ref<EntityStore> ally : PouvoirsDivins.alliesNear(attacker, store, 15)) {
                PlayerLevelData d = data(ally, store);
                float v = value(d, PassiveSkill.WAR_BANNER);
                if (v > best) { best = v; holder = d; }
            }
        } catch (Exception e) { return 1f; }
        if (holder != null) holder.addSkillProc(PassiveSkill.WAR_BANNER.name());
        return 1f + best / 100f;
    }

    // ================================================================================================= ennemi tue

    /** Le joueur vient de tuer (DeathXPSystem) : Festin du Vainqueur (soin) et Elan du Chasseur (vitesse). cb : null hors du monde. */
    public static void onKill(Ref<EntityStore> killer, Store<EntityStore> store, PlayerLevelData data, CommandBuffer<EntityStore> cb) {
        if (data == null || killer == null || !killer.isValid()) return;
        float feast = value(data, PassiveSkill.VICTOR_FEAST);
        int elan = data.getPassiveRank(PassiveSkill.KILL_MOMENTUM);
        if (feast <= 0 && elan <= 0) return;
        if (feast > 0) data.addSkillProc(PassiveSkill.VICTOR_FEAST.name());
        if (elan > 0) data.addSkillProc(PassiveSkill.KILL_MOMENTUM.name());
        if (cb == null) return;
        boolean elanMastered = data.isSkillMastered(PassiveSkill.KILL_MOMENTUM.name());
        cb.run(s -> {
            if (!killer.isValid()) return;
            try {
                if (feast > 0) heal(killer, s, feast);
                if (elan > 0)
                    EffectsManager.applyCustomEffect(killer, "Eldanior_Passif_Elan_R" + Math.min(6, elan),
                            4f * (elanMastered ? PassiveEffects.MASTERY : 1f), OverlapBehavior.OVERWRITE, s);
                java.util.List<PassiveSkill> done = new java.util.ArrayList<>();
                if (feast > 0) done.add(PassiveSkill.VICTOR_FEAST);
                if (elan > 0) done.add(PassiveSkill.KILL_MOMENTUM);
                PassiveNotifier.passives(killer, s, done);
            } catch (Exception e) { EldaniorLogger.error("PassiveHooks: ennemi tue", e); }
        });
    }

    // ================================================================================================= runes

    private static final Map<UUID, Long> LAST_RUNE = new ConcurrentHashMap<>();
    private static final long RUNE_FLOW_MS = 5000;

    /** Une rune vient d'etre lancee (RuneSpellRuntime) : Flux Runique et Economie Arcanique (manaCost : cout paye). */
    public static void onRuneCast(UUID uuid, Ref<EntityStore> caster, Store<EntityStore> store, float manaCost) {
        if (uuid == null) return;
        LAST_RUNE.put(uuid, System.currentTimeMillis());
        if (manaCost <= 0) return;
        PlayerLevelData data = data(caster, store);
        float refund = value(data, PassiveSkill.MANA_THRIFT);
        if (refund <= 0) return;
        EntityStatMap map = store.getComponent(caster, EntityStatMap.getComponentType());
        EntityStatValue mana = map != null ? map.get(DefaultEntityStatTypes.getMana()) : null;
        if (mana == null) return;
        map.setStatValue(DefaultEntityStatTypes.getMana(), Math.min(mana.getMax(), mana.get() + manaCost * refund / 100f));
        data.addSkillProc(PassiveSkill.MANA_THRIFT.name());
        PassiveNotifier.passive(caster, store, PassiveSkill.MANA_THRIFT);
    }

    /** Rune lancee il y a moins de 5 s (Flux Runique). */
    static boolean runeRecent(Ref<EntityStore> attacker, Store<EntityStore> store) {
        UUID id = Players.entityUuid(attacker, store);
        Long t = id != null ? LAST_RUNE.get(id) : null;
        return t != null && System.currentTimeMillis() - t <= RUNE_FLOW_MS;
    }

    /** Multiplicateur des degats d'une rune (Affinite Runique) ; 1 pour un PNJ. */
    public static float runeDamageMultiplier(Ref<EntityStore> caster) {
        if (caster == null || !caster.isValid()) return 1f;
        PlayerLevelData data = data(caster, caster.getStore());
        if (data == null) return 1f;
        // Puissance des sorts des batons, baguettes et grimoires de l'Arcaniste (2026-12-06)
        float mult = 1f + com.eldanior.system.ateliers.CraftBonuses.spellPower(data) / 100f;
        float v = value(data, PassiveSkill.RUNE_ATTUNEMENT);
        if (v <= 0) return mult;
        data.addSkillProc(PassiveSkill.RUNE_ATTUNEMENT.name());
        return mult * (1f + v / 100f);
    }

    /** Deconnexion : oublie les traces du joueur. */
    public static void forget(UUID uuid) { if (uuid != null) LAST_RUNE.remove(uuid); }

    // ================================================================================================= marchands

    /** Langue d'Argent : facteur du prix d'achat (buy) ou de rachat (vente) chez un marchand PNJ. */
    public static float priceFactor(PlayerRef pr, boolean buy) {
        Ref<EntityStore> ref = pr != null ? pr.getReference() : null;
        if (ref == null || !ref.isValid()) return 1f;
        float v = value(data(ref, ref.getStore()), PassiveSkill.SILVER_TONGUE);
        if (v <= 0) return 1f;
        return buy ? 1f - v / 100f : 1f + v / 100f;
    }

    /** Un achat ou une vente vient d'avoir lieu : progression de la Langue d'Argent. */
    public static void onTrade(PlayerRef pr) {
        Ref<EntityStore> ref = pr != null ? pr.getReference() : null;
        if (ref == null || !ref.isValid()) return;
        PlayerLevelData data = data(ref, ref.getStore());
        if (data != null && data.getPassiveRank(PassiveSkill.SILVER_TONGUE) > 0) data.addSkillProc(PassiveSkill.SILVER_TONGUE.name());
    }

    // ================================================================================================= 2e lot (2026-11-29)

    /** Niveau d'une entite (monstre, PNJ ou joueur) ; 0 si inconnu. */
    public static int level(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (ref == null || !ref.isValid()) return 0;
        var mobType = EldaniorSystem.get().getMobLevelDataType();
        var mob = mobType != null ? store.getComponent(ref, mobType) : null;
        if (mob != null) return mob.getLevel();
        PlayerLevelData d = data(ref, store);
        return d != null ? d.getLevel() : 0;
    }

    public static boolean isPlayer(Ref<EntityStore> ref, Store<EntityStore> store) {
        return ref != null && ref.isValid()
                && store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType()) != null;
    }

    // ---- effets poses pendant un coup : par le tampon de commandes du combat

    private static boolean later(java.util.function.Consumer<Store<EntityStore>> action) {
        CommandBuffer<EntityStore> cb = COMBAT_CB.get();
        if (cb == null) return false;
        cb.run(s -> {
            try { action.accept(s); } catch (Exception e) { EldaniorLogger.error("PassiveHooks: effet", e); }
        });
        return true;
    }

    /** Pose un effet (poison de la Lame Venimeuse...) sur la cible, a la fin du coup. */
    static boolean applyEffect(Ref<EntityStore> target, String effectId, float seconds) {
        if (target == null || !target.isValid()) return false;
        return later(s -> { if (target.isValid()) EffectsManager.applyCustomEffect(target, effectId, seconds, OverlapBehavior.OVERWRITE, s); });
    }

    /** Etourdit la cible (Frappe Etourdissante) : effet sans particules + creature figee. */
    static boolean stun(Ref<EntityStore> target, Store<EntityStore> store, long ms) {
        if (target == null || !target.isValid()) return false;
        return later(s -> { if (target.isValid()) com.eldanior.system.skills.runes.spells.SpellFx.passiveStun(target, ms, s); });
    }

    /** La cible porte-t-elle un effet negatif ? */
    static boolean hasDebuff(Ref<EntityStore> ref, Store<EntityStore> store) {
        var controller = ref != null && ref.isValid() ? EffectsManager.getController(ref, store) : null;
        if (controller == null) return false;
        for (var e : controller.getActiveEffects().values()) if (e.isDebuff()) return true;
        return false;
    }

    /** Sang Pur : retire les effets negatifs a la fin du coup. */
    static boolean cleanse(Ref<EntityStore> ref) {
        return later(s -> {
            if (!ref.isValid()) return;
            EffectsManager.cureAllDebuffs(ref, s);
            com.eldanior.system.statuts.Statuts.purgeCombat(ref, s);   // effets de combat Eldanior (jamais les maledictions)
        });
    }

    /** Tourbillon : frappe les ennemis autour de la cible (sauf elle et l'attaquant) ; nombre touche. */
    static int cleave(Ref<EntityStore> attacker, Ref<EntityStore> victim, Store<EntityStore> store, float amount, double radius) {
        if (amount < 0.5f || victim == null || !victim.isValid()) return 0;
        var t = store.getComponent(victim, com.hypixel.hytale.server.core.modules.entity.component.TransformComponent.getComponentType());
        if (t == null) return 0;
        boolean pvp = isPlayer(victim, store);
        int n = 0;
        for (Ref<EntityStore> e : new java.util.ArrayList<>(com.hypixel.hytale.server.core.util.TargetUtil.getAllEntitiesInSphere(
                new org.joml.Vector3d(t.getPosition()), radius, store))) {
            if (e == null || !e.isValid() || e.equals(victim) || e.equals(attacker) || !alive(e, store)) continue;
            boolean foe = isPlayer(e, store) ? pvp && !ally(attacker, e, store) : hostileNpc(e, store);
            if (foe && reflect(attacker, e, amount)) n++;
        }
        return n;
    }

    private static boolean alive(Ref<EntityStore> e, Store<EntityStore> store) {
        EntityStatMap map = store.getComponent(e, EntityStatMap.getComponentType());
        EntityStatValue hp = map != null ? map.get(DefaultEntityStatTypes.getHealth()) : null;
        return hp == null || hp.get() > 0;
    }

    /** PNJ hostile aux joueurs, ou hors-la-loi. */
    static boolean hostileNpc(Ref<EntityStore> e, Store<EntityStore> store) {
        var npc = store.getComponent(e, com.hypixel.hytale.server.npc.components.NPCComponent.getComponentType());
        if (npc == null) return false;
        String type = npc.getNPCTypeId();
        if (type == null || type.startsWith("Eldanior_Familier_")
                || com.eldanior.system.skills.runes.spells.RuneSpellRuntime.isSummonRole(type)) return false;
        if (com.eldanior.system.guards.GuardType.isOutlaw(npc.getRoleName())) return true;
        var ws = com.hypixel.hytale.server.npc.role.support.WorldSupport.get(e, store);
        return ws != null && ws.getDefaultPlayerAttitude() == com.hypixel.hytale.server.core.asset.type.attitude.Attitude.HOSTILE;
    }

    /** Allie : meme groupe, guilde ou famille noble. */
    static boolean ally(Ref<EntityStore> a, Ref<EntityStore> b, Store<EntityStore> store) {
        UUID ua = Players.entityUuid(a, store), ub = Players.entityUuid(b, store);
        if (ua != null && ub != null) {
            var pa = com.eldanior.system.party.PartyManager.getParty(ua);
            if (pa != null && pa == com.eldanior.system.party.PartyManager.getParty(ub)) return true;
        }
        PlayerLevelData da = data(a, store), db = data(b, store);
        if (da == null || db == null) return false;
        return same(da.getGuildId(), db.getGuildId()) || same(da.getNobleFamilyId(), db.getNobleFamilyId());
    }

    private static boolean same(String x, String y) { return x != null && !x.isEmpty() && x.equals(y); }

    // ---- esquive

    private static final Map<Ref<EntityStore>, Long> LAST_DODGE = new ConcurrentHashMap<>();
    private static final Map<Ref<EntityStore>, Long> COUNTER = new ConcurrentHashMap<>();

    /** Attente entre deux esquives (ms) : 5 s, moins les Reflexes Aiguises, 2 s au moins. */
    public static long dodgeCooldownMs(PlayerLevelData data, long base) {
        float cut = value(data, PassiveSkill.QUICK_REFLEXES);
        return Math.max(2000L, base - Math.round(cut * 1000f));
    }

    /** Esquive reussie (AutoDodge) : Pas de l'Ombre, Contre-Attaque, Second Elan, Reflexes Aiguises. */
    public static void onDodge(Ref<EntityStore> victim, Store<EntityStore> store, PlayerLevelData data) {
        if (victim == null || data == null) return;
        long now = System.currentTimeMillis();
        if (LAST_DODGE.size() > 256) { LAST_DODGE.keySet().removeIf(r -> !r.isValid()); COUNTER.keySet().removeIf(r -> !r.isValid()); }
        LAST_DODGE.put(victim, now);
        if (data.getPassiveRank(PassiveSkill.COUNTER_DODGE) > 0) COUNTER.put(victim, now + 3000);
        if (data.getPassiveRank(PassiveSkill.QUICK_REFLEXES) > 0) data.addSkillProc(PassiveSkill.QUICK_REFLEXES.name());
        float heal = value(data, PassiveSkill.DODGE_RECOVERY);
        if (heal > 0) {
            heal(victim, store, heal);
            data.addSkillProc(PassiveSkill.DODGE_RECOVERY.name());
            PassiveNotifier.passive(victim, store, PassiveSkill.DODGE_RECOVERY);
        }
    }

    /** Contre-Attaque prete (esquive il y a moins de 3 s) : consommee par ce coup. */
    static boolean consumeCounter(Ref<EntityStore> attacker) {
        Long until = attacker != null ? COUNTER.remove(attacker) : null;
        return until != null && until >= System.currentTimeMillis();
    }

    static boolean dodgedWithin(Ref<EntityStore> ref, long ms) {
        Long t = ref != null ? LAST_DODGE.get(ref) : null;
        return t != null && System.currentTimeMillis() - t <= ms;
    }

    // ---- groupe

    /** Protecteur : multiplicateur des degats recus par ce joueur grace au meilleur Protecteur de son groupe a 10 blocs. */
    public static float guardianMultiplier(Ref<EntityStore> victim, Store<EntityStore> store) {
        float best = 0f;
        PlayerLevelData holder = null;
        try {
            for (Ref<EntityStore> ally : PouvoirsDivins.alliesNear(victim, store, 10)) {
                PlayerLevelData d = data(ally, store);
                float v = value(d, PassiveSkill.GUARDIAN);
                if (v > best) { best = v; holder = d; }
            }
        } catch (Exception e) { return 1f; }
        if (holder == null) return 1f;
        holder.addSkillProc(PassiveSkill.GUARDIAN.name());
        return 1f - Math.min(0.5f, best / 100f);
    }

    /** Mentor : XP d'un tueur augmentee par le meilleur Mentor de son groupe a 30 blocs (pas lui-meme). */
    public static int mentorXp(Ref<EntityStore> killer, Store<EntityStore> store, int xp) {
        if (xp <= 0) return xp;
        float best = 0f;
        PlayerLevelData holder = null;
        try {
            for (Ref<EntityStore> ally : PouvoirsDivins.alliesNear(killer, store, 30)) {
                PlayerLevelData d = data(ally, store);
                float v = value(d, PassiveSkill.MENTOR);
                if (v > best) { best = v; holder = d; }
            }
        } catch (Exception e) { return xp; }
        if (holder == null) return xp;
        holder.addSkillProc(PassiveSkill.MENTOR.name());
        return Math.round(xp * (1f + best / 100f));
    }

    // ---- or

    /** Fortune : or d'une recompense (prime, contrat, quete, faille) augmente. */
    public static long fortune(PlayerLevelData data, long amount) {
        if (amount <= 0) return amount;
        double title = com.eldanior.system.titles.TitleBonuses.pct(data, "MONEY");    // titre equipe (2026-12-20)
        if (title > 0) amount = Math.round(amount * (1.0 + title / 100.0));
        float v = value(data, PassiveSkill.FORTUNE);
        if (v <= 0) return amount;
        data.addSkillProc(PassiveSkill.FORTUNE.name());
        return Math.round(amount * (1.0 + v / 100.0));
    }
}
