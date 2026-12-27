package com.eldanior.system.duel;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.classement.ClassementManager;
import com.eldanior.system.quest.QuestManager;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class DuelManager {

    // Duels actifs: joueur UUID -> ActiveDuel
    private static final Map<UUID, ActiveDuel> activeDuels = new ConcurrentHashMap<>();

    // Invitations: cible UUID -> PendingChallenge (challenger + timestamp)
    private static final Map<UUID, PendingChallenge> pendingDuels = new ConcurrentHashMap<>();

    // Timeout des invitations en millisecondes (60 secondes)
    private static final long CHALLENGE_TIMEOUT_MS = 60_000;

    // File d'attente de duels a terminer (pour eviter Store is currently processing)
    private static final Queue<UUID> pendingEndDuels = new java.util.concurrent.ConcurrentLinkedQueue<>();

    /** Appele depuis le tick pour marquer un duel a terminer plus tard */
    public static void scheduleEndDuel(UUID loserUUID) {
        pendingEndDuels.add(loserUUID);
    }

    /** Fins de duel ou invitations a traiter (evite de differer pour rien a chaque passage). */
    public static boolean hasPendingWork() {
        return !pendingEndDuels.isEmpty() || (!pendingDuels.isEmpty() && CLEAN_GATE.dueGlobal());   // invitations : 1 fois/s
    }

    private static final com.eldanior.system.util.TickGate CLEAN_GATE = new com.eldanior.system.util.TickGate(20);

    /** Appele depuis un endroit sur (pas un tick) pour traiter les fins de duel */
    public static void processPendingEndDuels() {
        UUID loser;
        while ((loser = pendingEndDuels.poll()) != null) {
            endDuel(loser);
        }
        // Nettoyer les invitations expirees a chaque tick
        cleanExpiredChallenges();
    }

    public static void init() {
        // processPendingEndDuels() est maintenant appele depuis DuelProtectionSystem.tick()
        // pour garantir l'execution sur le thread serveur (acces ECS thread-safe)
        EldaniorLogger.info("Systeme de Duels initialise.");
    }

    // ==================== INVITATIONS ====================

    public static boolean sendChallenge(UUID challengerUUID, UUID targetUUID) {
        // Verifier que le challenger n'a pas deja un defi en attente
        if (hasOutgoingChallenge(challengerUUID)) {
            return false;
        }
        pendingDuels.put(targetUUID, new PendingChallenge(challengerUUID, System.currentTimeMillis()));
        return true;
    }

    public static boolean hasPendingChallenge(UUID targetUUID) {
        PendingChallenge challenge = pendingDuels.get(targetUUID);
        if (challenge == null) return false;
        // Verifier si l'invitation a expire
        if (System.currentTimeMillis() - challenge.timestamp > CHALLENGE_TIMEOUT_MS) {
            pendingDuels.remove(targetUUID);
            return false;
        }
        return true;
    }

    public static UUID getPendingChallenger(UUID targetUUID) {
        PendingChallenge challenge = pendingDuels.get(targetUUID);
        if (challenge == null) return null;
        // Verifier si l'invitation a expire
        if (System.currentTimeMillis() - challenge.timestamp > CHALLENGE_TIMEOUT_MS) {
            pendingDuels.remove(targetUUID);
            return null;
        }
        return challenge.challengerUUID;
    }

    public static void clearChallenge(UUID targetUUID) {
        pendingDuels.remove(targetUUID);
    }

    /**
     * Verifie si un joueur a deja envoye un defi en attente (anti-spam).
     */
    public static boolean hasOutgoingChallenge(UUID challengerUUID) {
        long now = System.currentTimeMillis();
        for (PendingChallenge challenge : pendingDuels.values()) {
            if (challenge.challengerUUID.equals(challengerUUID)
                    && now - challenge.timestamp <= CHALLENGE_TIMEOUT_MS) {
                return true;
            }
        }
        return false;
    }

    /**
     * Nettoie les invitations expirees (appelé depuis le tick serveur).
     */
    private static void cleanExpiredChallenges() {
        long now = System.currentTimeMillis();
        pendingDuels.entrySet().removeIf(entry -> {
            if (now - entry.getValue().timestamp > CHALLENGE_TIMEOUT_MS) {
                // Notifier la cible que l'invitation a expire
                PlayerRef targetRef = Universe.get().getPlayer(entry.getKey());
                if (targetRef != null) {
                    targetRef.sendMessage(Message.raw("Le defi de duel a expire."));
                }
                return true;
            }
            return false;
        });
    }

    // ==================== DUEL ACTIF ====================

    public static boolean isInDuel(UUID playerUUID) {
        return activeDuels.containsKey(playerUUID);
    }

    public static ActiveDuel getDuel(UUID playerUUID) {
        return activeDuels.get(playerUUID);
    }

    private static final Object DUEL_LOCK = new Object();

    public static void startDuel(UUID player1, UUID player2) {
        synchronized (DUEL_LOCK) {
            if (isInDuel(player1) || isInDuel(player2)) return;
            ActiveDuel duel = new ActiveDuel(player1, player2);
            activeDuels.put(player1, duel);
            activeDuels.put(player2, duel);
        }
    }

    /**
     * Termine le duel. Appele quand un joueur tombe a 1 HP.
     * @param loserUUID le joueur qui a perdu
     */
    public static void endDuel(UUID loserUUID) {
        synchronized (DUEL_LOCK) {
            ActiveDuel duel = activeDuels.get(loserUUID);
            if (duel == null) return;

            UUID winnerUUID = duel.getOpponent(loserUUID);

            // Retirer le duel actif
            activeDuels.remove(duel.getPlayer1());
            activeDuels.remove(duel.getPlayer2());

            PlayerRef winnerRef = Universe.get().getPlayer(winnerUUID);
            PlayerRef loserRef = Universe.get().getPlayer(loserUUID);

            // Recuperer les HP restants pour l'historique
            float winnerHPPercent = getHPPercent(winnerRef);
            float loserHPPercent = 0.01f; // 1 HP = quasi 0

            // Mise a jour stats + XP transfer
            processResults(winnerUUID, winnerRef, loserUUID, loserRef, winnerHPPercent, loserHPPercent);

            // Heal les deux joueurs a 100%
            healFull(winnerRef);
            healFull(loserRef);

            // Messages
            String winnerName = winnerRef != null ? winnerRef.getUsername() : "?";
            String loserName = loserRef != null ? loserRef.getUsername() : "?";

            if (winnerRef != null) {
                winnerRef.sendMessage(Message.raw("Duel gagne ! Vous avez battu " + loserName));
            }
            if (loserRef != null) {
                loserRef.sendMessage(Message.raw("Duel perdu ! " + winnerName + " vous a vaincu."));
            }
        }
    }

    private static void processResults(UUID winnerUUID, PlayerRef winnerRef, UUID loserUUID, PlayerRef loserRef,
                                        float winnerHPPercent, float loserHPPercent) {
        try {
            ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();

            // Loser: perd 10% XP
            if (loserRef != null) {
                var lRef = loserRef.getReference();
                if (lRef != null) {
                    var lStore = lRef.getStore();
                    PlayerLevelData lData = lStore.getComponent(lRef, type);
                    if (lData != null) {
                        PlayerLevelData lCopy = (PlayerLevelData) lData.clone();
                        if (lCopy == null) return;
                        int xpLost = lCopy.removeExperiencePercent(0.10);
                        lCopy.addDuelLoss();
                        String winnerName = winnerRef != null ? winnerRef.getUsername() : "?";
                        lCopy.addDuelHistory(winnerName, false, loserHPPercent, winnerHPPercent);
                        lStore.putComponent(lRef, type, lCopy);

                        // Winner: gagne l'XP perdue
                        if (winnerRef != null) {
                            var wRef = winnerRef.getReference();
                            if (wRef != null) {
                                var wStore = wRef.getStore();
                                PlayerLevelData wData = wStore.getComponent(wRef, type);
                                if (wData != null) {
                                    PlayerLevelData wCopy = (PlayerLevelData) wData.clone();
                                    if (wCopy == null) return;
                                    wCopy.addExperienceRaw(xpLost);
                                    wCopy.addDuelWin();
                                    String loserName = loserRef.getUsername();
                                    wCopy.addDuelHistory(loserName, true, winnerHPPercent, loserHPPercent);
                                    wStore.putComponent(wRef, type, wCopy);

                                    // Classement + quete
                                    ClassementManager.updateDuelWins(winnerRef.getUsername(), wCopy.getDuelWins());
                                    QuestManager.onDuelWin(winnerUUID);

                                    winnerRef.sendMessage(Message.raw("+" + xpLost + " XP (mise du duel)"));

                                    // Verifier titres en temps reel apres victoire en duel
                                    com.eldanior.system.titles.TitleManager.checkAndUnlockTitles(wRef, wStore, wCopy, winnerRef);
                                }
                            }
                        }

                        loserRef.sendMessage(Message.raw("-" + xpLost + " XP (mise du duel)"));
                    }
                }
            }
        } catch (Exception e) {
            EldaniorLogger.error("DuelManager", e);
        }
    }

    private static float getHPPercent(PlayerRef playerRef) {
        try {
            if (playerRef == null) return 0f;
            var ref = playerRef.getReference();
            if (ref == null) return 0f;
            var store = ref.getStore();
            EntityStatMap statMap = store.getComponent(ref, EntityStatsModule.get().getEntityStatMapComponentType());
            if (statMap == null) return 0f;
            var hp = statMap.get(DefaultEntityStatTypes.getHealth());
            if (hp == null) return 0f;
            return hp.getMax() > 0 ? hp.get() / hp.getMax() : 0f;
        } catch (Exception e) { return 0f; }
    }

    private static void healFull(PlayerRef playerRef) {
        try {
            if (playerRef == null) return;
            var ref = playerRef.getReference();
            if (ref == null) return;
            var store = ref.getStore();
            EntityStatMap statMap = store.getComponent(ref, EntityStatsModule.get().getEntityStatMapComponentType());
            if (statMap == null) return;
            var hp = statMap.get(DefaultEntityStatTypes.getHealth());
            if (hp != null) {
                statMap.setStatValue(DefaultEntityStatTypes.getHealth(), hp.getMax());
            }
            var mana = statMap.get(DefaultEntityStatTypes.getMana());
            if (mana != null) {
                statMap.setStatValue(DefaultEntityStatTypes.getMana(), mana.getMax());
            }
        } catch (Exception e) { EldaniorLogger.error("DuelManager", e); }
    }

    // ==================== DECONNEXION ====================

    /**
     * Nettoie les donnees de duel d'un joueur qui se deconnecte.
     * Annule le duel actif (sans XP: c'est un abandon) et retire les invitations.
     */
    public static void handleDisconnect(UUID playerUUID) {
        if (playerUUID == null) return;

        synchronized (DUEL_LOCK) {
            // 1. Retirer les invitations ou ce joueur est implique
            pendingDuels.remove(playerUUID); // en tant que cible
            pendingDuels.values().removeIf(challenge -> challenge.challengerUUID.equals(playerUUID)); // en tant que challenger

            // 2. Retirer de la file d'attente de fin de duel
            pendingEndDuels.removeIf(uuid -> uuid.equals(playerUUID));

            // 3. Annuler le duel actif si present (pas de XP, c'est un abandon)
            ActiveDuel duel = activeDuels.get(playerUUID);
            if (duel != null) {
                UUID opponentUUID = duel.getOpponent(playerUUID);
                activeDuels.remove(duel.getPlayer1());
                activeDuels.remove(duel.getPlayer2());

                // Heal l'adversaire qui reste en jeu
                PlayerRef opponentRef = Universe.get().getPlayer(opponentUUID);
                healFull(opponentRef);

                if (opponentRef != null) {
                    opponentRef.sendMessage(Message.raw("Duel annule ! Votre adversaire s'est deconnecte."));
                }

                EldaniorLogger.info("[DuelManager] Duel annule (deconnexion de " + playerUUID + ")");
            }
        }
    }

    // ==================== CLEANUP ====================

    /*
     * Retourne le nombre de duels actifs (chaque duel = 2 entrees dans la map).
     */
    /** Duels en cours, chacun une fois (tableau des duels). */
    public static List<ActiveDuel> getActiveDuels() {
        List<ActiveDuel> out = new ArrayList<>();
        for (ActiveDuel d : activeDuels.values()) if (!out.contains(d)) out.add(d);
        out.sort(Comparator.comparingLong(ActiveDuel::getStartTime));
        return out;
    }

    public static int getActiveDuelCount() {
        return activeDuels.size() / 2;
    }

    /**
     * Retourne le ratio HP d'un joueur (0.0 a 1.0).
     * Utilise par le DuelHud pour afficher les HP de l'adversaire.
     */
    public static float getPlayerHPRatio(PlayerRef playerRef) {
        return getHPPercent(playerRef);
    }

    public static void cancelAllDuels() {
        activeDuels.clear();
        pendingDuels.clear();
    }

    // ==================== INNER CLASSES ====================

    /**
     * Represente une invitation de duel en attente, avec timestamp pour expiration.
     */
    public static class PendingChallenge {
        public final UUID challengerUUID;
        public final long timestamp;

        public PendingChallenge(UUID challengerUUID, long timestamp) {
            this.challengerUUID = challengerUUID;
            this.timestamp = timestamp;
        }
    }

    public static class ActiveDuel {
        private final UUID player1;
        private final UUID player2;
        private final long startTime;

        public ActiveDuel(UUID player1, UUID player2) {
            this.player1 = player1;
            this.player2 = player2;
            this.startTime = System.currentTimeMillis();
        }

        public UUID getPlayer1() { return player1; }
        public UUID getPlayer2() { return player2; }
        public long getStartTime() { return startTime; }

        public UUID getOpponent(UUID playerUUID) {
            return playerUUID.equals(player1) ? player2 : player1;
        }
    }
}
