package com.eldanior.system.gui.tabs;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.duel.DuelCommand;
import com.eldanior.system.duel.DuelManager;
import com.eldanior.system.guards.BankLoans;
import com.eldanior.system.guild.GuildManager;
import com.eldanior.system.guild.commands.GuildCommand;
import com.eldanior.system.party.PartyManager;
import com.eldanior.system.party.commands.PartyCommand;
import com.eldanior.system.trade.TradeCommand;
import com.eldanior.system.trade.TradeManager;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Notifications du menu systeme (cloche de la barre du haut, 2026-11-30, demande de l'utilisateur) : panneau #TabNotifs de
 * System/SystemPage.ui (genere par scripts/system/gen_apercu_ui.py), qui remplace le contenu sans etre un onglet, comme la
 * poche. Ce sont les choses a traiter, calculees a l'ouverture (rien n'est stocke) :
 *  - invitations de groupe, de guilde, d'echange, defis en duel : boutons Accepter / Refuser (memes actions que
 *    /es party|guild|trade|duel accept|decline) ;
 *  - demandes d'ami et invitations de famille (menu d'interaction d'un joueur, social/PlayerMenuPage, 2026-12-01) ;
 *  - points de caracteristique a repartir : bouton Voir (Apercu, profil a gauche avec les boutons +) ;
 *  - pret de la banque en cours : montant et echeance (en rouge a moins d'un jour).
 * Le nombre est aussi affiche en pastille sur la cloche du menu et du HUD (hud/ProfileHud).
 */
public final class NotificationsTab {

    private NotificationsTab() {}

    /** = ROWS de gen_apercu_ui.py. */
    public static final int ROWS = 8;

    /** kind : party, guild, trade, duel, friend, family (Accepter / Refuser), attr (Voir), loan (information). */
    public record Notif(String kind, String title, String text, String color, UUID from) {
        Notif(String kind, String title, String text, String color) { this(kind, title, text, color, null); }

        boolean answerable() {
            return kind.equals("party") || kind.equals("guild") || kind.equals("trade") || kind.equals("duel")
                    || kind.equals("friend") || kind.equals("family");
        }
    }

    /** Derniere liste affichee par joueur : les boutons d'une ligne visent cette notification. */
    private static final Map<UUID, List<Notif>> SHOWN = new ConcurrentHashMap<>();

    public static List<Notif> compute(UUID me, PlayerLevelData d) {
        List<Notif> out = new ArrayList<>();
        if (me == null) return out;
        if (PartyManager.hasPendingInvite(me))
            out.add(new Notif("party", "Invitation de groupe", name(PartyManager.getPendingInvite(me)) + " vous invite dans son groupe.", "#4fa3ff",
                    PartyManager.getPendingInvite(me)));
        if (GuildManager.hasPendingInvite(me))
            out.add(new Notif("guild", "Invitation de guilde", name(GuildManager.getPendingInvite(me)) + " vous invite à rejoindre sa guilde.", "#c58cff",
                    GuildManager.getPendingInvite(me)));
        if (TradeManager.hasPendingInvite(me))
            out.add(new Notif("trade", "Demande d'échange", name(TradeManager.getPendingInviter(me)) + " vous propose un échange.", "#4cd964",
                    TradeManager.getPendingInviter(me)));
        if (DuelManager.hasPendingChallenge(me))
            out.add(new Notif("duel", "Défi en duel", name(DuelManager.getPendingChallenger(me)) + " vous défie en duel.", "#ff6b5e",
                    DuelManager.getPendingChallenger(me)));
        for (UUID from : com.eldanior.system.social.Amis.requestsTo(me))                // demandes d'ami (2026-12-01)
            out.add(new Notif("friend", "Demande d'ami", name(from) + " souhaite devenir votre ami.", "#5ad1c8", from));
        var fam = com.eldanior.system.social.SocialActions.familyInvite(me);                // invitation de famille
        if (fam != null) {
            var house = com.eldanior.system.titles.nobility.family.FamilyManager.get(fam.famId());
            out.add(new Notif("family", "Invitation de famille", name(fam.from()) + " vous invite dans la maison "
                    + (house != null ? house.getDisplayName() : "?") + ".", "#f2c45e", fam.from()));
        }
        int points = d != null ? d.getAttributePoints() : 0;
        if (points > 0)
            out.add(new Notif("attr", points > 1 ? points + " points de caractéristique" : "1 point de caractéristique",
                    "À répartir dans votre profil (boutons + à gauche de l'Aperçu).", "#f2c45e"));
        BankLoans.Loan loan = BankLoans.get(me);
        if (loan != null && !loan.defaulted && loan.due > 0) {
            long left = loan.deadline - System.currentTimeMillis();
            String when = left <= 0 ? "échéance dépassée" : left < 3_600_000L ? "moins d'une heure"
                    : left < 86_400_000L ? (left / 3_600_000L) + " h" : (left / 86_400_000L) + " j " + (left % 86_400_000L / 3_600_000L) + " h";
            out.add(new Notif("loan", "Prêt de la banque", "Reste à rendre : " + com.eldanior.system.hud.Coins.group(loan.due)
                    + " or  ·  " + when, left < 86_400_000L ? "#ff6b5e" : "#e8b34f"));
        }
        return out;
    }

    public static int count(UUID me, PlayerLevelData d) {
        return compute(me, d).size();
    }

    private static String name(UUID id) {
        PlayerRef pr = id != null ? Universe.get().getPlayer(id) : null;
        if (pr != null) return pr.getUsername();
        String fake = com.eldanior.system.guards.FakePlayers.pseudoOf(id);           // joueur fictif (/es fictif)
        if (fake == null) fake = com.eldanior.system.fakedata.FakeData.name(id);    // /es fakedata
        return fake != null ? fake : "Un joueur";
    }

    public static void populate(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        PlayerLevelData d = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (pr == null) return;
        List<Notif> list = compute(pr.getUuid(), d);
        SHOWN.put(pr.getUuid(), list);
        ui.set("#NfEmpty.Visible", list.isEmpty());
        for (int i = 0; i < ROWS; i++) {
            boolean shown = i < list.size();
            ui.set("#NfRow" + i + ".Visible", shown);
            if (!shown) continue;
            Notif n = list.get(i);
            ui.set("#NfAccent" + i + ".Background", n.color());
            ui.set("#NfTitle" + i + ".Text", n.title());
            ui.set("#NfTitle" + i + ".Style.TextColor", n.color());
            ui.set("#NfText" + i + ".Text", n.text());
            ui.set("#NfOk" + i + ".Visible", n.answerable());
            ui.set("#NfNo" + i + ".Visible", n.answerable());
            ui.set("#NfGo" + i + ".Visible", n.kind().equals("attr"));
        }
    }

    /**
     * nf_ok_&lt;i&gt;, nf_no_&lt;i&gt;, nf_go_&lt;i&gt;. Renvoie l'onglet a ouvrir ensuite ("apercu"), ou null pour rester sur les
     * notifications. L'echange accepte ouvre sa propre fenetre (elle remplace le menu).
     */
    public static String handle(String action, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        Player player = store.getComponent(ref, Player.getComponentType());
        if (pr == null || player == null) return null;
        List<Notif> list = SHOWN.get(pr.getUuid());
        int i;
        try { i = Integer.parseInt(action.substring(action.lastIndexOf('_') + 1)); } catch (Exception e) { return null; }
        if (list == null || i < 0 || i >= list.size()) return null;
        Notif n = list.get(i);
        boolean ok = action.startsWith("nf_ok_");
        UUID me = pr.getUuid();
        if (action.startsWith("nf_go_")) return n.kind().equals("attr") ? "apercu" : null;
        if (n.kind().equals("friend") || n.kind().equals("family")) {                   // menu d'interaction (2026-12-01)
            com.eldanior.system.social.Outcome o = n.kind().equals("friend")
                    ? (ok ? com.eldanior.system.social.Amis.accept(me, n.from()) : com.eldanior.system.social.Amis.decline(me, n.from()))
                    : com.eldanior.system.social.SocialActions.answerFamily(me, pr.getUsername(), ok);
            pr.sendMessage(com.hypixel.hytale.server.core.Message.raw(o.message()).color(o.ok() ? "#8ff0a4" : "#ff9a8f"));
            PlayerRef other = ok && o.ok() && n.from() != null ? Universe.get().getPlayer(n.from()) : null;
            if (other != null)
                other.sendMessage(com.hypixel.hytale.server.core.Message.raw(pr.getUsername()
                        + (n.kind().equals("friend") ? " a accepté votre demande d'ami." : " a rejoint votre maison.")).color("#8ff0a4"));
            return null;
        }
        if (n.from() != null && (com.eldanior.system.guards.FakePlayers.isFake(n.from())
                || (com.eldanior.system.fakedata.FakeData.isFake(n.from()) && !"friend".equals(n.kind())))) {   // joueur fictif : on efface seulement
            switch (n.kind()) {
                case "party" -> PartyManager.clearInvite(me);
                case "guild" -> GuildManager.clearInvite(me);
                case "trade" -> TradeManager.clearInvite(me);
                case "duel" -> DuelManager.clearChallenge(me);
                default -> { }
            }
            pr.sendMessage(com.hypixel.hytale.server.core.Message.raw("(Essai) Demande de " + name(n.from()) + " "
                    + (ok ? "acceptée" : "refusée") + " : un joueur fictif ne peut pas vraiment grouper, échanger ni se battre en duel.")
                    .color("#e8b34f"));
            return null;
        }
        switch (n.kind()) {
            case "party" -> { if (ok) PartyCommand.handleAccept(player); else PartyCommand.handleDecline(player); }
            case "guild" -> { if (ok) GuildCommand.handleAccept(player); else GuildCommand.handleDecline(player); }
            case "trade" -> { if (ok) TradeCommand.handleAccept(player, me); else TradeCommand.handleDecline(player, me); }
            case "duel" -> { if (ok) DuelCommand.accept(player, me); else DuelCommand.decline(player, me); }
            default -> { }
        }
        return null;
    }
}
