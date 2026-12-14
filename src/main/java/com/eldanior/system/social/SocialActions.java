package com.eldanior.system.social;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.duel.DuelManager;
import com.eldanior.system.guards.FakePlayers;
import com.eldanior.system.guild.Guild;
import com.eldanior.system.guild.GuildManager;
import com.eldanior.system.party.Party;
import com.eldanior.system.party.PartyManager;
import com.eldanior.system.titles.nobility.NobilityRank;
import com.eldanior.system.titles.nobility.family.FamilyManager;
import com.eldanior.system.titles.nobility.family.FamilyRole;
import com.eldanior.system.titles.nobility.family.NobleFamilyModel;
import com.eldanior.system.trade.TradeManager;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Interactions entre joueurs sans commande (2026-12-01, demande de l'utilisateur : « ne plus avoir de commande et gerer les
 * interactions depuis le joueur directement »). Appelees par le menu d'interaction (PlayerMenuPage, touche F sur un joueur) et
 * par l'onglet Amis. Les demandes arrivent dans la cloche du menu systeme (NotificationsTab) et en notification a l'ecran.
 *
 * Memes regles que les anciennes commandes (/es party|guild|duel, echange) : groupe cree au besoin (vous en devenez le
 * capitaine), guilde reservee au Chef et aux Officiers, famille aux rangs qui peuvent inviter (le joueur invite doit etre au
 * moins Baron et sans famille ; il accepte maintenant depuis la cloche au lieu d'entrer d'office).
 * Joueur fictif : il rejoint le groupe et devient ami tout de suite ; le reste repond un message d'essai (c'est un PNJ).
 */
public final class SocialActions {

    private SocialActions() {}

    public enum Kind { FRIEND, PARTY, GUILD, FAMILY, DUEL, TRADE }

    /** Joueur vise : vrai joueur (playerRef, data) ou joueur fictif (fake, data nulle). */
    public record Target(UUID uuid, String name, boolean fake, PlayerRef playerRef, PlayerLevelData data) {}

    /** Invitation de famille en attente (destinataire -> invitation). */
    public record FamilyInvite(UUID from, String famId, FamilyRole role, long at) {}

    private static final long FAMILY_INVITE_MS = 5 * 60_000L;
    private static final Map<UUID, FamilyInvite> FAMILY_INVITES = new ConcurrentHashMap<>();

    /** Le joueur ou le joueur fictif de cet UUID, null s'il n'est plus la. */
    public static Target target(UUID uuid) {
        if (uuid == null) return null;
        PlayerRef pr = Universe.get().getPlayer(uuid);
        Ref<EntityStore> r = pr != null ? pr.getReference() : null;
        if (r != null && r.isValid()) {
            PlayerLevelData d = r.getStore().getComponent(r, EldaniorSystem.get().getPlayerLevelDataType());
            return new Target(uuid, pr.getUsername(), false, pr, d);
        }
        String fake = FakePlayers.pseudoOf(uuid);
        return fake != null ? new Target(uuid, fake, true, null, null) : null;
    }

    // ===== ce que le menu propose =====

    /** Actions possibles de me (meRef) vers t, dans l'ordre du menu. */
    public static List<Kind> available(UUID me, PlayerLevelData md, Target t) {
        List<Kind> out = new ArrayList<>();
        if (me == null || t == null || me.equals(t.uuid())) return out;
        // ordre de la capture de reference (2026-12-01) : echange, ami, duel, groupe ; puis guilde et famille (Eldanior)
        if (!TradeManager.isInTrade(me) && (t.fake() || !TradeManager.isInTrade(t.uuid()))) out.add(Kind.TRADE);
        out.add(Kind.FRIEND);
        if (!DuelManager.isInDuel(me) && (t.fake() || !DuelManager.isInDuel(t.uuid()))) out.add(Kind.DUEL);
        Party mine = PartyManager.getParty(me);
        boolean partyOk = mine == null || (mine.isCaptain(me) && !mine.isFull());
        if (partyOk && (mine == null || !mine.isMember(t.uuid())) && (t.fake() || !PartyManager.hasParty(t.uuid()))) out.add(Kind.PARTY);
        if (md != null && md.canInviteToGuild() && GuildManager.getPlayerGuild(me) != null && (t.fake() || t.data() == null || t.data().canJoinGuild()))
            out.add(Kind.GUILD);
        if (md != null && md.canInviteToFamily() && family(md) != null && (t.fake() || familyEligible(t.data()))) out.add(Kind.FAMILY);
        return out;
    }

    /** Libelle court du menu contextuel (v2, 2026-12-01), selon l'etat (ami, demande en attente...). */
    public static String shortLabel(Kind k, UUID me, Target t) {
        return switch (k) {
            case TRADE -> "Échanger";
            case FRIEND -> Amis.areFriends(me, t.uuid()) ? "Retirer des amis"
                    : Amis.hasRequest(me, t.uuid()) ? "Accepter son amitié"
                    : Amis.hasRequest(t.uuid(), me) ? "Demande d'ami envoyée"
                    : "Ajouter en ami";
            case DUEL -> "Duel";
            case PARTY -> "Inviter dans le groupe";
            case GUILD -> "Recruter dans la guilde";
            case FAMILY -> "Recruter dans la famille";
        };
    }

    /** Titre et description de l'action, selon l'etat (ami, demande en attente...). */
    public static String[] label(Kind k, UUID me, PlayerLevelData md, Target t) {
        return switch (k) {
            case FRIEND -> Amis.areFriends(me, t.uuid()) ? new String[]{"Retirer des amis", "Il ne sera plus dans votre liste d'amis."}
                    : Amis.hasRequest(me, t.uuid()) ? new String[]{"Accepter son amitié", t.name() + " vous a demandé en ami."}
                    : Amis.hasRequest(t.uuid(), me) ? new String[]{"Demande envoyée", "En attente de sa réponse."}
                    : new String[]{"Ajouter en ami", "Il recevra votre demande dans ses notifications."};
            case PARTY -> PartyManager.getParty(me) == null ? new String[]{"Inviter dans un groupe", "Crée votre groupe (vous en serez le capitaine)."}
                    : new String[]{"Inviter dans le groupe", "Votre groupe : " + PartyManager.getParty(me).getSize() + "/" + Party.MAX_MEMBERS + " membres."};
            case GUILD -> new String[]{"Recruter dans la guilde", "Guilde " + guildName(me) + "."};
            case FAMILY -> new String[]{"Recruter dans la famille", "Maison " + (family(md) != null ? family(md).getDisplayName() : "?") + "."};
            case DUEL -> new String[]{"Défier en duel", "Il a 60 secondes pour accepter."};
            case TRADE -> new String[]{"Proposer un échange", "Une fenêtre d'échange s'ouvre s'il accepte."};
        };
    }

    // ===== actions =====

    public static Outcome run(Kind k, Ref<EntityStore> meRef, Store<EntityStore> store, Target t) {
        PlayerRef mePr = store.getComponent(meRef, PlayerRef.getComponentType());
        PlayerLevelData md = store.getComponent(meRef, EldaniorSystem.get().getPlayerLevelDataType());
        if (mePr == null || t == null) return Outcome.no("Joueur introuvable.");
        UUID me = mePr.getUuid();
        String myName = mePr.getUsername();
        if (me.equals(t.uuid())) return Outcome.no("C'est vous.");
        Target fresh = t.fake() ? t : target(t.uuid());
        if (fresh == null) return Outcome.no(t.name() + " n'est plus connecté.");
        return switch (k) {
            case FRIEND -> friend(me, myName, fresh);
            case PARTY -> party(meRef, store, me, myName, fresh);
            case GUILD -> guild(me, myName, md, fresh);
            case FAMILY -> family(me, myName, md, fresh);
            case DUEL -> duel(me, myName, fresh);
            case TRADE -> trade(me, myName, fresh);
        };
    }

    private static Outcome friend(UUID me, String myName, Target t) {
        if (Amis.areFriends(me, t.uuid())) return Amis.remove(me, t.uuid());
        if (Amis.hasRequest(t.uuid(), me) && !Amis.hasRequest(me, t.uuid())) return Outcome.no("Demande déjà envoyée à " + t.name() + ".");
        Outcome o = Amis.request(me, myName, t.uuid());
        if (o.ok() && !t.fake() && !Amis.areFriends(me, t.uuid())) notify(t, myName + " souhaite devenir votre ami.");
        else if (o.ok() && !t.fake()) notify(t, myName + " et vous êtes maintenant amis.");
        return o;
    }

    private static Outcome party(Ref<EntityStore> meRef, Store<EntityStore> store, UUID me, String myName, Target t) {
        Party party = PartyManager.getParty(me);
        if (party != null && !party.isCaptain(me)) return Outcome.no("Seul le capitaine du groupe peut inviter.");
        if (party != null && party.isFull()) return Outcome.no("Groupe plein (" + Party.MAX_MEMBERS + " membres).");
        if (party != null && party.isMember(t.uuid())) return Outcome.no(t.name() + " est déjà dans votre groupe.");
        if (!t.fake() && PartyManager.hasParty(t.uuid())) return Outcome.no(t.name() + " est déjà dans un groupe.");
        if (party == null) {
            party = PartyManager.createParty(me, myName);
            if (party == null) return Outcome.no("Impossible de créer le groupe.");
            Player p = store.getComponent(meRef, Player.getComponentType());
            if (p != null) PartyManager.showHudForPlayer(p, me);
        }
        if (t.fake()) {                                                         // joueur fictif : il rejoint aussitot
            return party.addMember(t.uuid(), t.name()) ? Outcome.yes("(Essai) " + t.name() + " rejoint votre groupe.")
                    : Outcome.no("Impossible d'ajouter " + t.name() + " au groupe.");
        }
        PartyManager.sendInvite(t.uuid(), me);
        notify(t, myName + " vous invite dans son groupe.");
        return Outcome.yes("Invitation de groupe envoyée à " + t.name() + ".");
    }

    private static Outcome guild(UUID me, String myName, PlayerLevelData md, Target t) {
        Guild g = GuildManager.getPlayerGuild(me);
        if (md == null || !md.canInviteToGuild() || g == null) return Outcome.no("Seuls le Chef et les Officiers d'une guilde peuvent recruter.");
        if (t.fake()) return essai(t, "rejoindre une guilde");
        if (t.data() != null && !t.data().canJoinGuild())
            return Outcome.no(t.data().hasGuild() ? t.name() + " est déjà dans une guilde." : t.name() + " appartient à une famille noble : pas de guilde.");
        GuildManager.sendInvite(t.uuid(), me);
        notify(t, myName + " vous invite dans la guilde " + g.getFormattedName() + ".");
        return Outcome.yes("Invitation dans la guilde envoyée à " + t.name() + ".");
    }

    private static Outcome family(UUID me, String myName, PlayerLevelData md, Target t) {
        NobleFamilyModel fam = md != null ? family(md) : null;
        if (md == null || !md.canInviteToFamily() || fam == null) return Outcome.no("Votre rang ne vous permet pas de recruter dans la famille.");
        if (t.fake()) return essai(t, "entrer dans une famille");
        if (!familyEligible(t.data())) {
            String fid = t.data() != null ? t.data().getNobleFamilyId() : null;
            return Outcome.no(fid != null && !fid.isEmpty() ? t.name() + " a déjà une famille." : t.name() + " doit être au moins Baron.");
        }
        FAMILY_INVITES.put(t.uuid(), new FamilyInvite(me, fam.getId(), md.getFamilyRole(), System.currentTimeMillis()));
        notify(t, myName + " vous invite dans la maison " + fam.getDisplayName() + ".");
        return Outcome.yes("Invitation dans la famille envoyée à " + t.name() + ".");
    }

    private static Outcome duel(UUID me, String myName, Target t) {
        if (t.fake()) return essai(t, "se battre en duel");
        if (DuelManager.isInDuel(me)) return Outcome.no("Vous êtes déjà en duel.");
        if (DuelManager.isInDuel(t.uuid())) return Outcome.no(t.name() + " est déjà en duel.");
        if (!DuelManager.sendChallenge(me, t.uuid())) return Outcome.no("Vous avez déjà un défi en attente.");
        notify(t, myName + " vous défie en duel (60 s pour répondre).");
        return Outcome.yes("Défi envoyé à " + t.name() + ".");
    }

    private static Outcome trade(UUID me, String myName, Target t) {
        if (t.fake()) return essai(t, "échanger");
        if (!TradeManager.sendInvite(me, t.uuid()))
            return Outcome.no("Échange impossible : l'un de vous échange déjà, ou une demande est en attente.");
        notify(t, myName + " vous propose un échange.");
        return Outcome.yes("Demande d'échange envoyée à " + t.name() + ".");
    }

    private static Outcome essai(Target t, String what) {
        return Outcome.no("(Essai) " + t.name() + " est un joueur fictif : il ne peut pas " + what + ".");
    }

    // ===== famille =====

    private static NobleFamilyModel family(PlayerLevelData d) {
        String id = d != null ? d.getNobleFamilyId() : null;
        return id == null || id.isEmpty() ? null : FamilyManager.get(id);
    }

    private static boolean familyEligible(PlayerLevelData d) {
        if (d == null) return false;
        NobilityRank r = NobilityRank.fromString(d.getNobilityRank());
        boolean house = d.getNobleFamilyId() != null && !d.getNobleFamilyId().isEmpty();
        return r != null && r.ordinal() >= NobilityRank.BARON.ordinal() && !house;
    }

    public static FamilyInvite familyInvite(UUID me) {
        FamilyInvite inv = me != null ? FAMILY_INVITES.get(me) : null;
        if (inv != null && System.currentTimeMillis() - inv.at() > FAMILY_INVITE_MS) { FAMILY_INVITES.remove(me); return null; }
        return inv;
    }

    public static Outcome answerFamily(UUID me, String myName, boolean accept) {
        FamilyInvite inv = FAMILY_INVITES.remove(me);
        if (inv == null) return Outcome.no("Cette invitation n'existe plus.");
        if (!accept) return Outcome.yes("Invitation de famille refusée.");
        var r = com.eldanior.system.gui.tabs.FamilleTab.inviteByName(inv.famId(), inv.role(), myName);
        return new Outcome(r.ok(), r.message());
    }

    private static String guildName(UUID me) {
        Guild g = GuildManager.getPlayerGuild(me);
        return g != null ? g.getFormattedName() : "?";
    }

    /** Petite notification a l'ecran du joueur vise ; la demande l'attend aussi dans la cloche. */
    private static void notify(Target t, String text) {
        if (t.playerRef() == null) return;
        try {
            com.eldanior.system.Leveling.utils.NotificationHelper.sendNotification(t.playerRef(),
                    text + " <color:gray>(cloche du menu)</color>", NotificationStyle.Default);
        } catch (Exception ignored) {
            t.playerRef().sendMessage(com.hypixel.hytale.server.core.Message.raw(text + " (cloche du menu)"));
        }
    }
}
