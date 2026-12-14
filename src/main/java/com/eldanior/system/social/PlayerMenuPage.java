package com.eldanior.system.social;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.guards.FakePlayers;
import com.eldanior.system.guild.Guild;
import com.eldanior.system.guild.GuildManager;
import com.eldanior.system.titles.nobility.NobilityRank;
import com.eldanior.system.titles.nobility.family.FamilyManager;
import com.eldanior.system.titles.nobility.family.NobleFamilyModel;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Menu d'interaction d'un joueur (2026-12-01) : touche F en le regardant (InteractionJoueurSystem). Social/PlayerMenu.ui,
 * genere par scripts/social/gen_social_ui.py.
 *
 * v2 (2026-12-01, d'apres la capture de reference) : petit menu contextuel a droite du viseur, sans fond assombri. En tete
 * le pseudo (vert, rouge PK, or noble) et une ligne discrete (niveau, classe, PK / noblesse / maison / guilde) ; puis les
 * actions possibles (SocialActions.available) : icone blanche + libelle court. Un clic lance l'action, FERME le menu et
 * montre le resultat en notification (reussite en vert, refus en rouge). Echap ferme sans rien faire.
 */
public class PlayerMenuPage extends InteractiveCustomUIPage<PlayerMenuPage.MenuData> {

    /** = OPTIONS de gen_social_ui.py. */
    static final int OPTIONS = 6;
    /** Icones de chaque ligne (#PmIco<i>&lt;Icone>), = ICONS de gen_social_ui.py. */
    static final String[] ICONS = {"Trade", "FriendAdd", "FriendRemove", "Party", "Guild", "Family", "Duel"};
    private final UUID target;
    private List<SocialActions.Kind> shown = new ArrayList<>();

    public PlayerMenuPage(@Nonnull PlayerRef playerRef, UUID target) {
        super(playerRef, CustomPageLifetime.CanDismiss, MenuData.CODEC);
        this.target = target;
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events, @Nonnull Store<EntityStore> store) {
        ui.append("Social/PlayerMenu.ui");
        for (int i = 0; i < OPTIONS; i++)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#PmOpt" + i, EventData.of("Action", "opt").append("Index", String.valueOf(i)), false);
        fill(ui, ref, store);
    }

    private void fill(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef mePr = store.getComponent(ref, PlayerRef.getComponentType());
        PlayerLevelData md = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        SocialActions.Target t = SocialActions.target(target);
        String color = t != null && !t.fake() ? InteractionJoueurSystem.color(t.uuid(), t.data()) : "#6fe08a";
        ui.set("#PmName.Text", t != null ? displayName(t) : Amis.name(target));
        ui.set("#PmName.Style.TextColor", color);
        String info = t != null ? info(t) : "N'est plus connecté.";
        String tags = t != null ? tags(t) : "";
        ui.set("#PmInfo.Text", tags.isEmpty() ? info : info + "  ·  " + tags);

        shown = t != null && mePr != null ? SocialActions.available(mePr.getUuid(), md, t) : new ArrayList<>();
        ui.set("#PmNone.Visible", shown.isEmpty());
        for (int i = 0; i < OPTIONS; i++) {
            boolean on = i < shown.size();
            ui.set("#PmOpt" + i + ".Visible", on);
            if (!on) continue;
            SocialActions.Kind k = shown.get(i);
            ui.set("#PmOptTitle" + i + ".Text", SocialActions.shortLabel(k, mePr.getUuid(), t));
            String icon = icon(k, mePr.getUuid(), t);
            for (String ic : ICONS) ui.set("#PmIco" + i + ic + ".Visible", ic.equals(icon));
        }
    }

    private static String icon(SocialActions.Kind k, UUID me, SocialActions.Target t) {
        return switch (k) {
            case TRADE -> "Trade";
            case FRIEND -> Amis.areFriends(me, t.uuid()) ? "FriendRemove" : "FriendAdd";
            case DUEL -> "Duel";
            case PARTY -> "Party";
            case GUILD -> "Guild";
            case FAMILY -> "Family";
        };
    }

    /** L'Observateur sous un nom d'emprunt garde son nom d'emprunt. */
    private static String displayName(SocialActions.Target t) {
        if (!t.fake() && t.data() != null) {
            String alias = com.eldanior.system.classes.observateur.ObservateurManager.alias(t.uuid(), t.data());
            if (alias != null) return alias;
        }
        return t.name();
    }

    private static String info(SocialActions.Target t) {
        if (t.fake()) return "Niveau " + FakePlayers.level(t.uuid()) + "  ·  " + FakePlayers.typeLabel(t.uuid());
        PlayerLevelData d = t.data();
        if (d == null) return "";
        var cls = com.eldanior.system.classes.ClassManager.get(d.getPlayerClassId());
        return "Niveau " + d.getLevel() + "  ·  " + (cls != null ? cls.getDisplayName() : "Novice");
    }

    private static String tags(SocialActions.Target t) {
        if (t.fake()) return "Joueur fictif (essai)";
        PlayerLevelData d = t.data();
        if (d == null || com.eldanior.system.classes.observateur.ObservateurManager.alias(t.uuid(), d) != null) return "";
        List<String> parts = new ArrayList<>();
        if (d.isPK()) parts.add("PK");
        NobilityRank r = NobilityRank.fromString(d.getNobilityRank());
        if (r != null && r.isNoble()) parts.add(r.getDisplayName());
        String fid = d.getNobleFamilyId();
        NobleFamilyModel fam = fid != null && !fid.isEmpty() ? FamilyManager.get(fid) : null;
        if (fam != null) parts.add("Maison " + fam.getDisplayName());
        Guild g = GuildManager.getPlayerGuild(t.uuid());
        if (g != null) parts.add("Guilde " + g.getFormattedName());
        return String.join("  ·  ", parts);
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull MenuData data) {
        try {
            int i;
            try { i = Integer.parseInt(data.index); } catch (Exception e) { return; }
            if (i < 0 || i >= shown.size()) return;
            SocialActions.Target t = SocialActions.target(target);
            Outcome o = t != null ? SocialActions.run(shown.get(i), ref, store, t) : Outcome.no(Amis.name(target) + " n'est plus connecté.");
            close();
            PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
            if (pr != null && o.message() != null && !o.message().isEmpty())
                com.eldanior.system.Leveling.utils.NotificationHelper.sendNotification(pr, o.message(),
                        o.ok() ? NotificationStyle.Success : NotificationStyle.Danger);
        } catch (Throwable e) {
            EldaniorLogger.error("[Social] menu d'interaction, action " + data.action, e);
            close();
        }
    }

    public static class MenuData {
        public static final BuilderCodec<MenuData> CODEC = BuilderCodec.builder(MenuData.class, MenuData::new)
                .append(new KeyedCodec<>("Action", Codec.STRING), (d, v) -> d.action = v, d -> d.action).add()
                .append(new KeyedCodec<>("Index", Codec.STRING), (d, v) -> d.index = v, d -> d.index).add()
                .build();
        public String action, index;
    }
}
