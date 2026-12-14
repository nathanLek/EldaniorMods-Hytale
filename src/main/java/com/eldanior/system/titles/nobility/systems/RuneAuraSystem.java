package com.eldanior.system.titles.nobility.systems;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.Leveling.utils.StatCalculator;
import com.eldanior.system.config.Effects.EffectsManager;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.Player.PlayerPositionTracker;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import com.eldanior.system.util.Players;

/**
 * Aura de Dignite portee par la Rune d'Aura (toggle canalise).
 *
 * - Activation / desactivation : appui sur la rune (marqueur transitoire Ability_Aura_Toggle).
 * - Tant qu'elle est active : marqueur infini Ability_Aura_Buff (visuel + indicateur combat),
 *   consommation de 5 mana/seconde, coupure automatique a court de mana.
 * - Degats infliges +% / degats recus -% (scales dignite) : appliques par CombatStatsSystem.
 * - Soumission (2026-11-29) : les joueurs de dignite plus faible dans le rayon plient selon l'ECART DE PALIER (degre 1 a 7 :
 *   tete baissee, inclinaison, inclinaison profonde, un genou, deux genoux, prosterne, ecrase face contre terre ; emotes
 *   Eldanior_Soumission_*), moins de degres au bord de l'aura, avec un niveau plus haut ou avec le passif Echine Droite.
 *   Degres 1-3 : geste rejoue toutes les 6 s ; 4-7 : posture tenue (immobile) 2 a 5 s puis 3 s de repit. Celui qui plie perd
 *   5 % de stats par degre, le porteur en gagne 5 % par degre (le plus fort qu'il impose) ; a partir du 4e degre on ne
 *   peut plus frapper le porteur (CombatStatsSystem), au 6e plus aucune competence.
 * - Palier DRAGON (dignite >= 1000) : zone de domination draconique sur joueurs ET monstres
 *   (voir {@link #applyDragonZone}) — degats de chaleur croissants a l'approche, overlay ecran
 *   sombre, et barriere de repulsion a 7 blocs ; les monstres faibles sont repousses au bord (fuite).
 * - Artistes martiaux (voie martiale du Clan Luo, 2026-11-24) : pas d'aura a eux, et l'aura des autres n'a aucune prise
 *   sur eux (ni ralentissement, ni zone draconique, ni bonus de degats contre eux : CombatStatsSystem).
 */
public class RuneAuraSystem extends EntityTickingSystem<EntityStore> {

    public static final String BUFF_ID = "Ability_Aura_Buff";
    private static final String TOGGLE_ID = "Ability_Aura_Toggle";
    /** Visuel supplementaire du palier Dragon (foudre + aura noire menacante) sur le porteur. */
    private static final String DRAGON_VISUAL_ID = "Ability_Aura_Dragon";
    /** Visuels colores de l'aura, un par palier (indices 0..6 = paliers 5/15/30/50/75/100/1000). */
    private static final String[] VISUAL_IDS = {
            "Ability_Aura_Visual_1", "Ability_Aura_Visual_2", "Ability_Aura_Visual_3",
            "Ability_Aura_Visual_4", "Ability_Aura_Visual_5", "Ability_Aura_Visual_6",
            "Ability_Aura_Visual_7"
    };

    private static final String SLOW_HEAVY = "Rune_Aura_Slow_Heavy";

    private static final String HEAT_LOW = "Rune_Aura_Dragon_Heat_Low";
    private static final String HEAT_MID = "Rune_Aura_Dragon_Heat_Mid";
    private static final String HEAT_HIGH = "Rune_Aura_Dragon_Heat_High";

    /** Dignite a partir de laquelle le palier Dragon s'active (classe Dragon = plancher 1000). */
    public static final int DRAGON_DIGNITY = 1000;
    /** Rayon de la zone draconique (chaleur / visuel). */
    public static final double DRAGON_ZONE_RADIUS = 30.0;
    /** Distance de la barriere de repulsion : impossible d'avancer plus pres. */
    public static final double BARRIER_DIST = 7.0;

    private static final float MANA_PER_SECOND = 5f;
    private static final int MIN_DIGNITY = 5;

    private float updateTimer = 0;
    private boolean shouldUpdate = false;

    /** Joueurs dont l'aura (rune) est actuellement active (= emetteurs). */
    static final java.util.Set<UUID> activeAura = ConcurrentHashMap.newKeySet();
    /** Dernier prelevement de mana (ms) par joueur. */
    private static final java.util.Map<UUID, Long> lastDrainMs = new ConcurrentHashMap<>();
    /** Dernier palier d'aura connu par joueur (-1 = aucun), pour l'alerte de changement de palier. */
    private static final java.util.Map<UUID, Integer> lastTier = new ConcurrentHashMap<>();

    // ===== Scaling des degats/reduction (identique a l'ancien passif) =====

    public static float getDamageBonus(int dignity) {
        if (dignity >= 100) return 0.25f;
        if (dignity >= 75) return 0.18f;
        if (dignity >= 50) return 0.12f;
        if (dignity >= 30) return 0.08f;
        if (dignity >= 15) return 0.05f;
        if (dignity >= 5) return 0.02f;
        return 0f;
    }

    public static float getDamageReduction(int dignity) {
        if (dignity >= 100) return 0.15f;
        if (dignity >= 75) return 0.12f;
        if (dignity >= 50) return 0.08f;
        if (dignity >= 30) return 0.05f;
        if (dignity >= 15) return 0.03f;
        if (dignity >= 5) return 0.01f;
        return 0f;
    }

    static int getAuraRadius(int dignity) {
        if (dignity >= 1000) return 30;
        if (dignity >= 100) return 25;
        if (dignity >= 75) return 20;
        if (dignity >= 50) return 15;
        if (dignity >= 30) return 10;
        if (dignity >= 15) return 7;
        if (dignity >= 5) return 4;
        return 0;
    }

    /** Visuel colore correspondant au palier de dignite. */
    private static String getVisualId(int dignity) {
        if (dignity >= 1000) return VISUAL_IDS[6];
        if (dignity >= 100) return VISUAL_IDS[5];
        if (dignity >= 75) return VISUAL_IDS[4];
        if (dignity >= 50) return VISUAL_IDS[3];
        if (dignity >= 30) return VISUAL_IDS[2];
        if (dignity >= 15) return VISUAL_IDS[1];
        return VISUAL_IDS[0]; // >= 5
    }

    /** Bonus physique (%) de l'aura active : endurance, force, vitesse, saut, agilite (pas la vie, voir StatConfig). */
    public static float getPhysicalBonus(int dignity) {
        if (dignity >= 1000) return 1.00f; // Dragon
        if (dignity >= 100) return 0.75f;  // Roi
        if (dignity >= 75) return 0.50f;   // Marquis
        if (dignity >= 50) return 0.35f;   // Duc
        if (dignity >= 30) return 0.20f;   // Comte
        if (dignity >= 15) return 0.10f;   // Baron
        if (dignity >= MIN_DIGNITY) return 0.05f; // Chevalier
        return 0f;
    }

    /** Index du palier d'aura (0..6 = paliers 5/15/30/50/75/100/1000), -1 sous la dignite minimale. */
    static int getTierIndex(int dignity) {
        if (dignity >= 1000) return 6;
        if (dignity >= 100) return 5;
        if (dignity >= 75) return 4;
        if (dignity >= 50) return 3;
        if (dignity >= 30) return 2;
        if (dignity >= 15) return 1;
        if (dignity >= MIN_DIGNITY) return 0;
        return -1;
    }

    /** Nom de l'aura debloquee selon la dignite (affiche a la place de "Aura de Dignite"). */
    public static String getAuraName(int dignity) {
        if (dignity >= 1000) return "Aura Draconique";
        if (dignity >= 100) return "Aura Absolue";
        if (dignity >= 75) return "Aura Royale";
        if (dignity >= 50) return "Aura Imposante";
        if (dignity >= 30) return "Aura Noble";
        if (dignity >= 15) return "Aura Mineure";
        if (dignity >= 5) return "Aura";
        return "Aura";
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                     @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> commandBuffer) {

        if (index == 0) {
            updateTimer += dt;
            if (updateTimer >= 0.5f) {
                shouldUpdate = true;
                updateTimer = 0;
            } else {
                shouldUpdate = false;
            }
        }
        if (!shouldUpdate) return;

        Ref<EntityStore> playerRef = chunk.getReferenceTo(index);
        if (!playerRef.isValid()) return;

        Player player = store.getComponent(playerRef, Player.getComponentType());
        if (player == null) return;

        PlayerRef selfPlayerRef = store.getComponent(playerRef, PlayerRef.getComponentType());
        if (selfPlayerRef == null) return;
        UUID selfUUID;
        try { selfUUID = selfPlayerRef.getUuid(); }
        catch (Exception e) { return; }
        if (selfUUID == null) return;

        PlayerLevelData selfData = store.getComponent(playerRef, EldaniorSystem.get().getPlayerLevelDataType());
        if (selfData == null) return;
        int selfDignity = selfData.getDignity();

        // === 1. Detection de l'appui (toggle) ===
        if (EffectsManager.hasEffect(playerRef, TOGGLE_ID, store)) {
            EffectsManager.removeEffect(playerRef, TOGGLE_ID, store); // consommer l'appui

            if (activeAura.contains(selfUUID)) {
                deactivate(selfUUID, playerRef, store);
                NotificationHelper.sendWarning(selfPlayerRef,
                        "<color:gray>" + getAuraName(selfDignity) + " dissipee.</color>");
            } else if (isMartial(selfData)) {
                NotificationHelper.sendWarning(selfPlayerRef,
                        "<color:red>La voie martiale ne connait pas l'aura de dignite : votre force est le Ki.</color>");
            } else if (selfDignity < MIN_DIGNITY) {
                NotificationHelper.sendWarning(selfPlayerRef,
                        "<color:red>Dignite insuffisante pour invoquer l'aura (" + MIN_DIGNITY + " min).</color>");
            } else if (readMana(playerRef, store) < MANA_PER_SECOND) {
                NotificationHelper.sendWarning(selfPlayerRef, "<color:red>Pas assez de mana pour activer l'aura.</color>");
            } else {
                activeAura.add(selfUUID);
                lastDrainMs.put(selfUUID, System.currentTimeMillis());
                EffectsManager.applyInfiniteEffect(playerRef, BUFF_ID, store);
                NotificationHelper.sendSuccess(selfPlayerRef,
                        "<color:gold>" + getAuraName(selfDignity) + " activee !</color>");
            }
        }

        // === 1b. Alerte de changement de palier (premier passage = reference silencieuse) ===
        int tier = getTierIndex(selfDignity);
        Integer previousTier = lastTier.put(selfUUID, tier);
        if (previousTier != null && previousTier != tier) {
            if (tier > previousTier) {
                NotificationHelper.showEventTitle(selfPlayerRef, "NOUVELLE AURA", getAuraName(selfDignity), tier == 6);
            } else if (tier >= 0) {
                NotificationHelper.sendWarning(selfPlayerRef,
                        "<color:gray>Votre aura faiblit : " + getAuraName(selfDignity) + ".</color>");
            } else {
                NotificationHelper.sendWarning(selfPlayerRef,
                        "<color:gray>Dignite insuffisante : vous ne pouvez plus invoquer d'aura.</color>");
            }
        }

        // === 1c. Bonus physique : recalcul des stats quand l'aura s'allume/s'eteint ou change de palier ===
        float physicalBonus = activeAura.contains(selfUUID) ? getPhysicalBonus(selfDignity) : 0f;
        if (Math.abs(selfData.getAuraPhysicalBonus() - physicalBonus) > 0.0001f) {
            selfData.setAuraPhysicalBonus(physicalBonus);
            final PlayerLevelData statData = selfData;
            commandBuffer.run(deferredStore -> StatCalculator.updatePlayerStats(playerRef, deferredStore, statData));
        }

        // === 2. Entretien de l'aura active : buff + visuel dragon + drain de mana ===
        if (activeAura.contains(selfUUID)) {
            if (!EffectsManager.hasEffect(playerRef, BUFF_ID, store)) {
                EffectsManager.applyInfiniteEffect(playerRef, BUFF_ID, store);
            }

            // Visuel colore du palier courant (retire les autres si la dignite change de palier)
            String visual = getVisualId(selfDignity);
            if (!EffectsManager.hasEffect(playerRef, visual, store)) {
                for (String v : VISUAL_IDS) {
                    if (!v.equals(visual)) EffectsManager.removeEffect(playerRef, v, store);
                }
                EffectsManager.applyInfiniteEffect(playerRef, visual, store);
            }

            // Visuel supplementaire du palier Dragon (foudre + aura noire)
            boolean dragonTier = selfDignity >= DRAGON_DIGNITY;
            boolean hasDragonVisual = EffectsManager.hasEffect(playerRef, DRAGON_VISUAL_ID, store);
            if (dragonTier && !hasDragonVisual) {
                EffectsManager.applyInfiniteEffect(playerRef, DRAGON_VISUAL_ID, store);
            } else if (!dragonTier && hasDragonVisual) {
                EffectsManager.removeEffect(playerRef, DRAGON_VISUAL_ID, store);
            }

            long now = System.currentTimeMillis();
            long last = lastDrainMs.getOrDefault(selfUUID, now);
            if (now - last >= 1000) {
                ComponentType<EntityStore, EntityStatMap> statMapType = EntityStatsModule.get().getEntityStatMapComponentType();
                EntityStatMap statMap = store.getComponent(playerRef, statMapType);
                float mana = statMap != null ? statMap.get(DefaultEntityStatTypes.getMana()).get() : 0f;

                if (statMap == null || mana < MANA_PER_SECOND) {
                    deactivate(selfUUID, playerRef, store);
                    NotificationHelper.sendDanger(selfPlayerRef, "<color:red>Mana epuise : aura dissipee.</color>");
                } else {
                    statMap.setStatValue(DefaultEntityStatTypes.getMana(), mana - MANA_PER_SECOND);
                    commandBuffer.putComponent(playerRef, statMapType, statMap);
                    lastDrainMs.put(selfUUID, now);
                }
            }
        }

        if (isMartial(selfData) && activeAura.contains(selfUUID)) deactivate(selfUUID, playerRef, store);   // devenu artiste martial

        // === 2b. Domination : le porteur se renforce selon le degre le plus fort qu'il impose (2026-11-29) ===
        int dominated = activeAura.contains(selfUUID) ? dominationDegree(selfUUID) : 0;
        float domination = DEGREE_STEP * dominated;
        if (Math.abs(selfData.getAuraDominationBonus() - domination) > 0.0001f) {
            selfData.setAuraDominationBonus(domination);
            final PlayerLevelData statData = selfData;
            commandBuffer.run(s -> { if (playerRef.isValid()) StatCalculator.updatePlayerStats(playerRef, s, statData); });
        }

        // === 3. Effets subis par CE joueur (emetteurs = auras actives) ===
        int degree = 0;
        UUID dominant = null;
        if (!activeAura.isEmpty() && !isMartial(selfData)) {            // artiste martial : resiste a l'aura des autres
            TransformComponent selfTransform = store.getComponent(playerRef, TransformComponent.getComponentType());
            if (selfTransform != null) {
                Vector3d selfPos = selfTransform.getPosition();
                // 3a. Zone draconique : chaleur croissante et ralentissement ecrasant pres du porteur (en plus de la posture)
                Vector3d dragonEmitter = dragonEmitterPosAffecting(selfPos, selfUUID);
                if (dragonEmitter != null) applyDragonZone(playerRef, selfPos, dragonEmitter, store);
                // 3b. Degre de soumission impose par l'aura la plus forte
                int selfTier = getTierIndex(selfDignity);
                int spine = Math.round(com.eldanior.system.skills.skillsInteraction.PassiveHooks.value(selfData,
                        com.eldanior.system.skills.skillsInteraction.PassiveSkill.STRAIGHT_SPINE));
                for (UUID emitterUUID : activeAura) {
                    if (emitterUUID.equals(selfUUID)) continue;
                    Integer emitterDignity = PlayerPositionTracker.PLAYER_DIGNITY.get(emitterUUID);
                    if (emitterDignity == null || emitterDignity < MIN_DIGNITY || emitterDignity <= selfDignity) continue;
                    Vector3d emitterPos = PlayerPositionTracker.PLAYER_POSITIONS.get(emitterUUID);
                    int radius = getAuraRadius(emitterDignity);
                    if (emitterPos == null || radius <= 0) continue;
                    double dist = Math.sqrt(distanceSquared(selfPos, emitterPos));
                    if (dist > radius) continue;
                    Integer emitterLevel = PlayerPositionTracker.PLAYER_LEVELS.get(emitterUUID);
                    int d = submissionDegree(getTierIndex(emitterDignity), selfTier, dist / radius,
                            selfData.getLevel() - (emitterLevel != null ? emitterLevel : 1), spine);
                    if (d > degree) { degree = d; dominant = emitterUUID; }
                }
            }
        }
        applySubmission(playerRef, selfUUID, selfPlayerRef, selfData, degree, dominant, store, commandBuffer);
    }

    // ===== Soumission : postures imposees par l'aura (2026-11-29) =====

    /** Malus de stats par degre pour celui qui plie, bonus par degre pour le porteur (5 % : 1er degre 5 %, 7e degre 35 %). */
    public static final float DEGREE_STEP = 0.05f;
    /** Postures (Server/Emote, scripts/statuts/gen_soumission_anims.py), indice = degre. */
    private static final String[] DEGREE_NAMES = {"", "Tête baissée", "Inclinaison", "Inclinaison profonde", "Un genou à terre",
            "À genoux", "Prosterné", "Écrasé face contre terre"};
    /** Degres 1 a 3 : geste rejoue toutes les GESTURE_EVERY_MS ; 4 a 7 : posture tenue HOLD_MS puis FREE_MS de repit. */
    static final long GESTURE_EVERY_MS = 6_000;
    static final long[] HOLD_MS = {0, 0, 0, 0, 2_000, 3_000, 4_000, 5_000};
    static final long FREE_MS = 3_000;
    /** Effets du moteur : lent (degre 3 et repit), tenu (immobile), soumis (immobile, sans attaque ni competence). */
    private static final String EFFECT_SLOW = "Eld_Soumission_Lent";
    private static final String EFFECT_HELD = "Eld_Soumission_Tenu";
    private static final String EFFECT_SUBDUED = "Eld_Soumission_Soumis";

    /** Etat de soumission d'un joueur. */
    private static final class Bow {
        int degree;
        UUID emitter;
        long nextAt;
        long holdUntil;
        boolean holding;
        long seen;
    }

    private static final java.util.Map<UUID, Bow> BOWS = new ConcurrentHashMap<>();

    /**
     * Degre de soumission (0 a 7) : ecart de palier entre le porteur et celui qui subit (sans dignite = palier -1), moins 1 au-dela
     * du tiers du rayon et 2 au-dela des deux tiers, attenue si la victime a un niveau plus haut (insensible a +50 niveaux),
     * moins Echine Droite. Dragon (palier 6) devant un joueur sans dignite : 7 (ecrase).
     */
    static int submissionDegree(int emitterTier, int victimTier, double distRatio, int levelGap, int spine) {
        int d = emitterTier - victimTier;
        if (distRatio > 2.0 / 3.0) d -= 2;
        else if (distRatio > 1.0 / 3.0) d -= 1;
        if (levelGap > 50) return 0;
        if (levelGap > 0) d = Math.round(d * (1f - levelGap / 50f));
        d -= spine;
        return Math.max(0, Math.min(7, d));
    }

    /** PNJ qui plient (AuraNpcSystem) : porteur -> {degre, heure}. */
    private static final java.util.Map<UUID, long[]> NPC_DOMINATION = new ConcurrentHashMap<>();

    static void noteNpcDomination(UUID emitter, int degree) {
        long now = System.currentTimeMillis();
        NPC_DOMINATION.merge(emitter, new long[]{degree, now}, (a, b) -> now - a[1] < 1_000 && a[0] > b[0] ? new long[]{a[0], now} : b);
    }

    /** Degre le plus fort que ce porteur impose en ce moment (vu par les victimes, joueurs ou PNJ, depuis moins de 1,5 s). */
    private static int dominationDegree(UUID emitter) {
        long now = System.currentTimeMillis();
        int best = 0;
        long[] npc = NPC_DOMINATION.get(emitter);
        if (npc != null && now - npc[1] < 1_500) best = (int) npc[0];
        for (Bow b : BOWS.values())
            if (emitter.equals(b.emitter) && now - b.seen < 1_500 && b.degree > best) best = b.degree;
        return best;
    }

    /** Celui qui plie (4e degre et plus) ne peut pas frapper le porteur de l'aura (CombatStatsSystem). */
    public static boolean cannotStrike(Ref<EntityStore> hitter, Ref<EntityStore> victim, Store<EntityStore> store) {
        if (AuraNpcSystem.cannotStrike(hitter, victim, store)) return true;       // PNJ a genoux devant le porteur
        if (BOWS.isEmpty()) return false;
        UUID h = Players.entityUuid(hitter, store), v = Players.entityUuid(victim, store);
        Bow b = h != null ? BOWS.get(h) : null;
        return b != null && v != null && b.degree >= 4 && v.equals(b.emitter) && System.currentTimeMillis() - b.seen < 1_500;
    }

    /** Applique (ou leve) la soumission : malus de stats, posture forcee, effets de deplacement. Toutes les 0,5 s. */
    private static void applySubmission(Ref<EntityStore> ref, UUID uuid, PlayerRef pr, PlayerLevelData data, int degree, UUID emitter,
                                        Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        long now = System.currentTimeMillis();
        Bow bow = BOWS.get(uuid);
        float malus = DEGREE_STEP * degree;
        if (Math.abs(data.getAuraSubmissionMalus() - malus) > 0.0001f) {
            data.setAuraSubmissionMalus(malus);
            final PlayerLevelData statData = data;
            cb.run(s -> { if (ref.isValid()) StatCalculator.updatePlayerStats(ref, s, statData); });
        }
        if (degree <= 0) {
            if (bow != null) {
                BOWS.remove(uuid);
                if (bow.holding) com.hypixel.hytale.server.core.entity.AnimationUtils.stopAnimation(ref,
                        com.hypixel.hytale.protocol.AnimationSlot.Emote, store);
                for (String id : new String[]{EFFECT_SLOW, EFFECT_HELD, EFFECT_SUBDUED}) EffectsManager.removeEffect(ref, id, store);
            }
            return;
        }
        if (bow == null) { bow = new Bow(); BOWS.put(uuid, bow); }
        if (degree > bow.degree || !emitter.equals(bow.emitter)) {               // nouveau degre plus fort : il plie tout de suite
            bow.nextAt = 0;
            if (pr != null) NotificationHelper.sendWarning(pr, "<color:#c9a0ff>L'aura de " + name(emitter) + " vous fait plier : "
                    + DEGREE_NAMES[degree] + " (-" + Math.round(malus * 100) + " % de stats).</color>");
        }
        bow.degree = degree;
        bow.emitter = emitter;
        bow.seen = now;

        if (degree >= 3) EffectsManager.applyCustomEffect(ref, EFFECT_SLOW, 1.2f, OverlapBehavior.OVERWRITE, store);
        if (degree < 4) {                                                        // geste : tete baissee, inclinaisons
            if (now >= bow.nextAt) {
                play(ref, degree, store);
                bow.nextAt = now + GESTURE_EVERY_MS;
            }
            return;
        }
        if (bow.holding && now >= bow.holdUntil) {                               // fin de la posture : repit
            bow.holding = false;
            com.hypixel.hytale.server.core.entity.AnimationUtils.stopAnimation(ref, com.hypixel.hytale.protocol.AnimationSlot.Emote, store);
            bow.nextAt = now + FREE_MS;
        }
        if (!bow.holding && now >= bow.nextAt) {                                 // posture forcee
            bow.holding = true;
            bow.holdUntil = now + HOLD_MS[degree];
            play(ref, degree, store);
        }
        if (bow.holding)
            EffectsManager.applyCustomEffect(ref, degree >= 6 ? EFFECT_SUBDUED : EFFECT_HELD, 1.2f, OverlapBehavior.OVERWRITE, store);
    }

    private static void play(Ref<EntityStore> ref, int degree, Store<EntityStore> store) {
        try {
            com.hypixel.hytale.server.core.entity.AnimationUtils.playAnimation(ref, com.hypixel.hytale.protocol.AnimationSlot.Emote,
                    null, "Eldanior_Soumission_" + degree, true, store);
        } catch (Exception e) {
            com.eldanior.system.config.EldaniorLogger.error("[Aura] posture " + degree, e);
        }
    }

    private static String name(UUID uuid) {
        try {
            PlayerRef p = com.hypixel.hytale.server.core.universe.Universe.get().getPlayer(uuid);
            return p != null ? p.getUsername() : "un noble";
        } catch (Exception e) {
            return "un noble";
        }
    }

    // ===== Zone draconique (partagee avec DragonicFearSystem pour les monstres) =====

    /**
     * Applique la domination draconique a une entite (joueur ou monstre) situee a {@code victimPos},
     * dominee par un porteur d'aura Dragon a {@code emitterPos} :
     *  - degats de chaleur croissants a l'approche (effets Rune_Aura_Dragon_Heat_*),
     *  - barriere de repulsion : impossible d'avancer en-deca de {@link #BARRIER_DIST} blocs,
     *  - {@code fleeToEdge} : si vrai (monstres faibles), repousse jusqu'au bord de la zone (fuite).
     */
    public static void applyDragonZone(Ref<EntityStore> ref, Vector3d victimPos,
                                       Vector3d emitterPos, Store<EntityStore> store) {
        double dist3d = Math.sqrt(distanceSquared(victimPos, emitterPos));
        String heat = dist3d <= 10 ? HEAT_HIGH : (dist3d <= 15 ? HEAT_MID : HEAT_LOW);
        EffectsManager.applyCustomEffect(ref, heat, 1.2f, OverlapBehavior.OVERWRITE, store);

        // Pres du coeur de l'aura : ralentissement ecrasant (chaleur / gravite oppressante).
        // Pas de teleportation : la chaleur intense + ce ralentissement servent de dissuasion realiste.
        double dx = victimPos.x - emitterPos.x;
        double dz = victimPos.z - emitterPos.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        if (horiz < BARRIER_DIST) {
            EffectsManager.applyCustomEffect(ref, SLOW_HEAVY, 1.2f, OverlapBehavior.OVERWRITE, store);
        }
    }

    /**
     * Position du porteur d'aura Dragon (dignite >= 1000) le plus proche de {@code pos} et a portee,
     * ou null si aucun. {@code excludeUUID} exclut l'entite elle-meme (le porteur ne se brule pas).
     */
    public static Vector3d dragonEmitterPosAffecting(Vector3d pos, UUID excludeUUID) {
        if (pos == null || activeAura.isEmpty()) return null;
        Vector3d best = null;
        double bestDistSq = Double.MAX_VALUE;
        double rSq = DRAGON_ZONE_RADIUS * DRAGON_ZONE_RADIUS;
        for (UUID emitterUUID : activeAura) {
            if (excludeUUID != null && emitterUUID.equals(excludeUUID)) continue;
            Integer dig = PlayerPositionTracker.PLAYER_DIGNITY.get(emitterUUID);
            if (dig == null || dig < DRAGON_DIGNITY) continue;
            Vector3d ep = PlayerPositionTracker.PLAYER_POSITIONS.get(emitterUUID);
            if (ep == null) continue;
            double dsq = distanceSquared(pos, ep);
            if (dsq <= rSq && dsq < bestDistSq) {
                bestDistSq = dsq;
                best = ep;
            }
        }
        return best;
    }

    /** Artiste martial (une des 8 classes de la voie martiale) : sans aura, et insensible a celle des autres. */
    public static boolean isMartial(PlayerLevelData data) {
        return com.eldanior.system.classes.definitions.luo.VoieMartiale.tier(data) > 0;
    }

    private void deactivate(UUID uuid, Ref<EntityStore> playerRef, Store<EntityStore> store) {
        activeAura.remove(uuid);
        lastDrainMs.remove(uuid);
        EffectsManager.removeEffect(playerRef, BUFF_ID, store);
        EffectsManager.removeEffect(playerRef, DRAGON_VISUAL_ID, store);
        for (String v : VISUAL_IDS) EffectsManager.removeEffect(playerRef, v, store);
    }

    private float readMana(Ref<EntityStore> playerRef, Store<EntityStore> store) {
        ComponentType<EntityStore, EntityStatMap> statMapType = EntityStatsModule.get().getEntityStatMapComponentType();
        EntityStatMap statMap = store.getComponent(playerRef, statMapType);
        return statMap != null ? statMap.get(DefaultEntityStatTypes.getMana()).get() : 0f;
    }

    static double distanceSquared(Vector3d a, Vector3d b) {
        double dx = a.x - b.x;
        double dy = a.y - b.y;
        double dz = a.z - b.z;
        return dx * dx + dy * dy + dz * dz;
    }

    /** Nettoie l'etat d'un joueur qui se deconnecte. */
    public static void handleDisconnect(UUID uuid) {
        if (uuid == null) return;
        activeAura.remove(uuid);
        lastDrainMs.remove(uuid);
        lastTier.remove(uuid);
        BOWS.remove(uuid);
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return Player.getComponentType();
    }
}
