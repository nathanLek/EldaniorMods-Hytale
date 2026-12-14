package com.eldanior.system.quest.chapitres;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.guards.GuardManager;
import com.eldanior.system.guards.GuardType;
import com.eldanior.system.quest.PlayerQuest;
import com.eldanior.system.quest.QuestManager;
import com.eldanior.system.quest.chapitres.ChapterQuests.Act;
import com.eldanior.system.quest.chapitres.ChapterQuests.Kind;
import com.eldanior.system.quest.chapitres.ChapterQuests.Objective;
import com.eldanior.system.quest.chapitres.ChapterQuests.Reward;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.eldanior.system.util.Players;

/**
 * Quetes « parler a un PNJ » (Kind.TALK, 2026-12-03) : la quete Tutoriel (ChapterQuests.tutoriel), demarree d'office apres
 * le choix de classe de l'accueil ; sa 1re etape est rendue des que le joueur parle au Guide (PNJ Tutoriel), puis le Guide
 * enchaine le tutoriel du Hub (TutorielHub, 2026-12-09). Pas de donneur a qui la rendre : les recompenses tombent aussitot.
 */
public final class TalkQuests {

    private TalkQuests() {}

    /** Au moins un Guide est poste dans le monde (sinon la quete ne pourrait pas se finir : on ne la donne pas). */
    public static boolean guideExists() {
        for (GuardManager.Post p : GuardManager.getPosts()) if (p.getType() == GuardType.TUTORIEL) return true;
        return false;
    }

    /**
     * Fin de l'accueil (Welcome.finish, hors traitement d'un tick) : accepte et suit la quete Tutoriel. La fleche sous la
     * boussole (TrackResolver, Kind.TALK) mene alors au Guide le plus proche. Renvoie true si la quete a ete donnee.
     */
    public static boolean startTutorial(Ref<EntityStore> ref, Store<EntityStore> store) {
        try {
            PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
            UUID me = Players.uuid(pr);
            Act act = ChapterQuests.chain(ChapterQuests.TUTORIEL) != null ? ChapterQuests.chain(ChapterQuests.TUTORIEL).acts.get(0) : null;
            if (me == null || act == null || !guideExists()) return false;
            if (ChapterQuests.owned(me, act) != null) return false;                     // deja prise ou rendue
            if (!QuestManager.acceptQuest(me, act.id)) return false;
            QuestManager.activateQuest(me, act.id);
            var type = EldaniorSystem.get().getPlayerLevelDataType();
            PlayerLevelData data = store.getComponent(ref, type);
            if (data != null) {
                data.setQuestData(QuestManager.serializePlayerQuests(me));
                store.putComponent(ref, type, data);
            }
            pr.sendMessage(Message.raw("Nouvelle quête : « " + act.name + " ». Suivez la flèche sous la boussole jusqu'au Guide.").color("#b47be8"));
            return true;
        } catch (Exception e) {
            EldaniorLogger.error("[Tutoriel] debut de la quete", e);
            return false;
        }
    }

    /**
     * Le joueur parle au PNJ du poste p (NpcServices, depuis le tick de NpcInteractSystem) : les etapes TALK en cours qui le
     * visent avancent (type de PNJ, ou cibles du tutoriel : PNJ du Hub, Gardien du portail) et sont rendues une fois remplies.
     * Les ecritures sont differees hors du tick (store en cours de traitement).
     */
    public static void onTalk(Ref<EntityStore> playerRef, Store<EntityStore> store, GuardManager.Post p) {
        if (p == null || p.getType() == null) return;
        World world = store.getExternalData().getWorld();
        if (world == null) return;
        world.execute(() -> {
            try {
                if (!playerRef.isValid()) return;
                complete(playerRef, playerRef.getStore(), p);
            } catch (Exception e) {
                EldaniorLogger.error("[Tutoriel] quete rendue au PNJ " + p.getId(), e);
            }
        });
    }

    private static void complete(Ref<EntityStore> ref, Store<EntityStore> store, GuardManager.Post p) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        Player player = store.getComponent(ref, Player.getComponentType());
        var type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        UUID me = Players.uuid(pr);
        if (me == null || player == null || data == null) return;
        boolean changed = false;
        List<PlayerQuest> done = new ArrayList<>();
        for (PlayerQuest pq : QuestManager.getPlayerQuests(me)) {
            if (pq.isCompleted()) continue;
            Act a = ChapterQuests.act(pq.getQuestId());
            Objective c = a != null ? a.counter() : null;
            if (c == null || c.kind() != Kind.TALK || !TutorielHub.talkMatches(c.target(), p)) continue;
            if (TutorielHub.talk(pq, c, p)) {
                changed = true;
                if (TutorielHub.HUB.equalsIgnoreCase(c.target()) && pq.getProgress() < c.amount())
                    pr.sendMessage(Message.raw("Habitants du Hub rencontrés : " + pq.getProgress() + " / " + c.amount() + ".").color("#bfe8ff"));
            }
            if (ChapterQuests.allMet(a, pq, data, player)) done.add(pq);
        }
        for (PlayerQuest pq : done) finish(ref, store, pr, player, data, ChapterQuests.act(pq.getQuestId()), pq);
        if (done.isEmpty() && p.getType() == GuardType.TUTORIEL && TutorielHub.resume(me, pr)) changed = true;   // suite du tutoriel
        if (!changed || !done.isEmpty()) return;                                         // finish a deja enregistre
        data.setQuestData(QuestManager.serializePlayerQuests(me));
        store.putComponent(ref, type, data);
    }

    /**
     * Rend une etape sans donneur (TALK, tutoriel du Hub) : recompenses, titre a l'ecran, etape suivante du tutoriel prise
     * d'office, fiche enregistree. Les objets demandes (ITEM) restent dans le sac. Thread du monde, hors traitement d'un tick.
     */
    static void finish(Ref<EntityStore> ref, Store<EntityStore> store, PlayerRef pr, Player player, PlayerLevelData data, Act a, PlayerQuest pq) {
        UUID me = Players.uuid(pr);
        if (me == null || a == null || pq == null || pq.isCompleted()) return;
        var type = EldaniorSystem.get().getPlayerLevelDataType();
        pq.setCompleted();
        int oldLevel = data.getLevel();
        for (Reward r : a.rewards) {
            switch (r.kind()) {
                case XP -> data.addExperience((int) r.amount());
                case MONEY -> com.eldanior.system.shop.CoinWallet.receive(player,
                        com.eldanior.system.skills.skillsInteraction.PassiveHooks.fortune(data, r.amount()));
                case ITEM -> Players.giveOrDrop(ref, store, player, new ItemStack(r.itemId(), (int) r.amount()));
                default -> { }
            }
        }
        if (data.getLevel() > oldLevel) data.setAttributePoints(data.getAttributePoints() + (data.getLevel() - oldLevel) * 3);
        boolean last = TutorielHub.isTutorial(a) && a.number == a.chain.acts.size();
        com.eldanior.system.Leveling.utils.NotificationHelper.showEventTitle(pr,
                last ? "TUTORIEL TERMINÉ" : a.questLabel().toUpperCase() + " TERMINÉE", last ? "Le portail du Hub s'ouvre pour vous" : a.name, true);
        if (data.getLevel() > oldLevel) com.eldanior.system.Leveling.utils.NotificationHelper.showLevelUpTitle(pr, data.getLevel());
        pr.sendMessage(Message.raw("Quête « " + a.name + " » terminée : " + a.model.getRewardText() + ".").color("#7ed37e"));
        if (last) pr.sendMessage(Message.raw("Le Gardien a ouvert le portail : traversez-le pour rejoindre le royaume d'Eldanior. "
                + "On ne revient pas au Hub.").color("#7fd4ff"));
        TutorielHub.startNext(me, a, pr);
        data.setQuestData(QuestManager.serializePlayerQuests(me));
        store.putComponent(ref, type, data);
        com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(ref, store, data);
        com.eldanior.system.titles.TitleManager.checkAndUnlockTitles(ref, store, data, pr);
    }

}
