package com.eldanior.system.hud;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.gui.tabs.ProfilTab;
import com.eldanior.system.party.Party;
import com.eldanior.system.party.PartyHud;
import com.eldanior.system.party.PartyManager;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Profil du joueur en haut a gauche (2026-11-29, demande de l'utilisateur d'apres les captures d'un serveur MMO) : medaillon
 * en losange avec le rang d'aventurier, pastille de niveau, nom, classe, barre d'XP ; dessous, les autres membres du groupe
 * en plus petit (niveau, nom, vie). Hud/ProfileHud.ui. Remplace la barre d'XP du bas de l'ecran (XpHud, cle "xp_hud",
 * retiree) et le panneau de groupe du HUD combine.
 *
 * 2026-11-30 : meme HUD, bandeau d'infos en haut a droite (Hud/InfoBar.ui) : pieces portees, banque, joueurs en ligne,
 * heure du monde, nom du monde.
 *
 * 2026-12-01 (v4, d'apres la capture de reference) : la TETE DU JOUEUR dans le medaillon, par l'element PlayerPortrait
 * du client (celui des portraits du panneau social : proprietes PlayerUuid, FullBody, BackgroundColor, lues dans le
 * binaire du client ; aucun .ui du jeu ne s'en sert). Insere par {@link #build} avec l'UUID du joueur. Si le client le
 * refuse (« failed customUI » dans le *_client.log), creer eldanior/hud_sans_portrait.txt : l'icone de la classe
 * reprend sa place, sans recompiler.
 *
 * {@link UpdateSystem} le pose sur chaque joueur et ne renvoie l'affichage que s'il a change (toutes les ~0,5 s).
 */
public class ProfileHud extends CustomUIHud {

    public static final String KEY = "profile_hud";
    /** Autres membres affiches sous le profil (= #PfMember0..3 de ProfileHud.ui). */
    static final int MEMBERS = 4;

    /** Dernier etat envoye : on ne renvoie rien tant qu'il ne change pas. */
    private String state = "";

    public ProfileHud(PlayerRef playerRef) {
        super(playerRef, KEY);
    }

    /** Fichier qui coupe le portrait du joueur (repli sur l'icone de la classe). */
    private static java.nio.file.Path noPortraitFile;

    public static void init(java.nio.file.Path dataDir) {
        noPortraitFile = dataDir.resolve("hud_sans_portrait.txt");
    }

    /** Portrait du joueur affiche (lu a chaque pose du HUD : creer ou supprimer le fichier suffit). */
    public static boolean portraitEnabled() {
        return noPortraitFile == null || !java.nio.file.Files.exists(noPortraitFile);
    }

    private boolean portrait;

    @Override
    protected void build(UICommandBuilder ui) {
        ui.append("Hud/ProfileHud.ui");
        ui.append("Hud/InfoBar.ui");
        portrait = portraitEnabled();
        if (portrait)
            ui.appendInline("#PfPortraitSlot", "PlayerPortrait #PfPortrait { Anchor: (Left: 0, Top: 0, Width: 60, Height: 60); "
                    + "PlayerUuid: \"" + getPlayerRef().getUuid() + "\"; }");
        state = "";                                      // document repose : tout renvoyer au prochain passage
    }

    /** Construit l'affichage ; null s'il n'a pas change depuis le dernier envoi. */
    UICommandBuilder render(PlayerRef pr, PlayerLevelData d, Player player, Store<EntityStore> store) {
        UUID me = pr.getUuid();
        int level = d.getLevel(), xp = d.getExperience(), need = d.getRequiredExperience();
        boolean max = level >= PlayerLevelData.MAX_LEVEL;
        String cls = d.getPlayerClass() != null && !d.getPlayerClass().isEmpty() ? d.getPlayerClass() : "Sans classe";
        String name = pr.getUsername();

        Party party = PartyManager.getParty(me);
        List<String[]> rows = new ArrayList<>();                     // niveau, nom, vie, chef
        if (party != null) {
            for (Map.Entry<UUID, String> e : party.getMembers().entrySet()) {
                if (e.getKey().equals(me)) continue;
                if (rows.size() >= MEMBERS) break;
                PartyHud.MemberInfo info = PartyHud.getMemberInfoStatic(e.getKey());
                rows.add(new String[]{String.valueOf(info.level), e.getValue(),
                        String.valueOf(Math.round(Math.max(0f, Math.min(1f, info.hpRatio)) * 50) / 50f),
                        party.isCaptain(e.getKey()) ? "1" : "0"});
            }
        }

        // bandeau d'infos : pieces portees (une passe sur l'inventaire), banque, heure (2026-12-08 : plus d'imperiales ni de joueurs en ligne)
        long[] coins = Coins.carried(player);
        long gold = coins[1], silver = coins[2], copper = coins[3];
        int notifs = com.eldanior.system.gui.tabs.NotificationsTab.count(me, d);   // cloche (2026-11-30)
        String time = "";
        var clock = store.getResource(com.hypixel.hytale.server.core.modules.time.WorldTimeResource.getResourceType());
        if (clock != null && clock.getGameDateTime() != null)
            time = String.format("%02d:%02d", clock.getGameDateTime().getHour(), clock.getGameDateTime().getMinute() / 10 * 10);

        StringBuilder key = new StringBuilder().append(level).append('|').append(xp).append('|').append(need).append('|')
                .append(cls).append('|').append(name).append('|').append(d.isPK());
        key.append('|').append(gold).append(',').append(silver).append(',').append(copper)
                .append('|').append(d.getMoney()).append('|').append(notifs).append('|').append(time);
        if (party != null) key.append('|').append(party.getSize()).append('|').append(party.isCaptain(me));
        for (String[] r : rows) key.append('|').append(String.join(",", r));
        if (key.toString().equals(state)) return null;
        state = key.toString();

        UICommandBuilder ui = new UICommandBuilder();
        String rank = ProfilTab.getAdventureRank(level);                     // blason du rang (v3, 2026-11-30)
        for (String r : RANKS) ui.set("#PfRankBadge" + r + ".Visible", r.equals(rank));
        ui.set("#PfRank.Text", rank);
        String icon = portrait ? null : classIcon(d);                        // repli : icone du type de classe
        ui.set("#PfIcon.Visible", icon != null);
        if (icon != null) ui.set("#PfIcon.ItemId", icon);
        ui.set("#PfLevel.Text", String.valueOf(level));
        ui.set("#PfName.Text", name);
        ui.set("#PfName.Style.TextColor", d.isPK() ? "#ff6b5e" : "#f2c45e");   // criminel : nom en rouge
        ui.set("#PfClass.Text", cls);
        ui.set("#PfXpBar.Value", max ? 1f : Math.max(0f, Math.min(1f, need > 0 ? (float) xp / need : 0f)));
        ui.set("#PfXpText.Text", max ? "Niveau max." : group(xp) + " / " + group(need) + " XP");   // niveau : losange

        ui.set("#IbIconGold.ItemId", "Elda_Gold_Coins");
        ui.set("#IbIconSilver.ItemId", "Elda_Silver_Coins");
        ui.set("#IbIconCopper.ItemId", "Elda_Copper_Coins");
        ui.set("#IbGold.Text", group(gold));
        ui.set("#IbSilver.Text", group(silver));
        ui.set("#IbCopper.Text", group(copper));
        ui.set("#IbBank.Text", group(d.getMoney()) + " or");
        ui.set("#IbNotif.Visible", notifs > 0);
        ui.set("#IbNotifCount.Text", notifs > 9 ? "9+" : String.valueOf(notifs));
        ui.set("#IbTime.Text", time);

        ui.set("#PfParty.Visible", party != null);
        if (party != null)
            ui.set("#PfPartyTitle.Text", "Groupe  ·  " + party.getSize() + " / " + Party.MAX_MEMBERS
                    + (party.isCaptain(me) ? "  ·  chef" : ""));
        for (int i = 0; i < MEMBERS; i++) {
            boolean shown = i < rows.size();
            ui.set("#PfMember" + i + ".Visible", shown);
            if (!shown) continue;
            String[] r = rows.get(i);
            ui.set("#PfMemberLvl" + i + ".Text", r[0]);
            ui.set("#PfMemberName" + i + ".Text", r[1]);
            ui.set("#PfMemberName" + i + ".Style.TextColor", "1".equals(r[3]) ? "#f2c45e" : "#ffffff");   // chef en or
            ui.set("#PfMemberHp" + i + ".Value", Float.parseFloat(r[2]));
        }
        return ui;
    }

    /** Blasons de rang de Hud/ProfileHud.ui (= RANKS de gen_hud_ui.py). */
    private static final String[] RANKS = {"F", "E", "D", "C", "B", "A", "S", "SS", "EX"};

    /** Icone du medaillon selon le type de classe (objets du jeu ou du mod ; le premier qui existe). */
    private static final java.util.Map<com.eldanior.system.config.configs.ClassType, String[]> CLASS_ICONS = java.util.Map.of(
            com.eldanior.system.config.configs.ClassType.NOVICE, new String[]{"Weapon_Longsword_Crude", "Weapon_Longsword_Iron"},
            com.eldanior.system.config.configs.ClassType.WARRIOR, new String[]{"Weapon_Longsword_Iron", "Weapon_Battleaxe_Iron"},
            com.eldanior.system.config.configs.ClassType.MAGE, new String[]{"Weapon_Staff_Crystal_Flame", "Weapon_Staff_Adamantite"},
            com.eldanior.system.config.configs.ClassType.ASSASSIN, new String[]{"Weapon_Daggers_Mithril", "Weapon_Daggers_Iron"},
            com.eldanior.system.config.configs.ClassType.ARCHER, new String[]{"Weapon_Shortbow_Copper", "Weapon_Shortbow_Adamantite"},
            com.eldanior.system.config.configs.ClassType.MERCHANT, new String[]{"Butin_Bourse_Volee", "Elda_Gold_Coins"},
            com.eldanior.system.config.configs.ClassType.MOUSQUETAIRE, new String[]{"Artefact_Mousquet_BlackBess", "Weapon_Shortbow_Copper"},
            com.eldanior.system.config.configs.ClassType.DRAGON, new String[]{"Weapon_Staff_Crystal_Fire_Trork", "Rune_Fireball"},
            com.eldanior.system.config.configs.ClassType.OBSERVATEUR, new String[]{"Rune_ArkiesDomini", "Weapon_Daggers_Mithril"});

    private static String classIcon(PlayerLevelData d) {
        return classIcon(com.eldanior.system.classes.ClassManager.get(d.getPlayerClassId()));
    }

    /** Icone d'une classe (onglet Classes du menu, 2026-12-01) : objet du jeu ou du mod selon son type. */
    public static String classIcon(com.eldanior.system.classes.models.ClassModel model) {
        var type = model != null ? model.getType() : com.eldanior.system.config.configs.ClassType.NOVICE;
        String[] ids = CLASS_ICONS.getOrDefault(type, CLASS_ICONS.get(com.eldanior.system.config.configs.ClassType.NOVICE));
        for (String id : ids)
            if (com.hypixel.hytale.server.core.asset.type.item.config.Item.getAssetMap().getAsset(id) != null) return id;
        return null;
    }

    private static String group(long v) {
        return String.format(java.util.Locale.FRANCE, "%,d", v).replace(' ', ' ').replace(' ', ' ');
    }

    /** Pose le profil sur chaque joueur et le tient a jour (toutes les ~0,5 s, seulement s'il a change). */
    public static class UpdateSystem extends EntityTickingSystem<EntityStore> {
        private final com.eldanior.system.util.TickGate gate = new com.eldanior.system.util.TickGate(10);   // par joueur (2026-12-15)

        @Override
        public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                         @Nonnull CommandBuffer<EntityStore> cb) {
            if (!gate.due(chunk.getReferenceTo(index))) return;
            try {
                Ref<EntityStore> ref = chunk.getReferenceTo(index);
                if (!ref.isValid()) return;
                Player player = store.getComponent(ref, Player.getComponentType());
                PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
                PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
                if (player == null || pr == null || data == null) return;
                if (com.eldanior.system.accueil.Intro.suppressHud(player, pr, KEY)) return;                   // accueil : HUD vide (2026-12-03)
                var huds = player.getHudManager();
                if (huds.getCustomHud("xp_hud") != null) huds.removeCustomHud(pr, "xp_hud");   // ancienne barre d'XP
                CustomUIHud current = huds.getCustomHud(KEY);
                if (current instanceof ProfileHud hud) {
                    UICommandBuilder ui = hud.render(pr, data, player, store);
                    if (ui != null) hud.update(false, ui);
                } else {
                    ProfileHud hud = new ProfileHud(pr);
                    huds.addCustomHud(pr, hud);
                    UICommandBuilder ui = hud.render(pr, data, player, store);
                    if (ui != null) hud.update(false, ui);
                }
            } catch (Exception e) {
                EldaniorLogger.error("[ProfileHud]", e);
            }
        }

        @Nonnull
        @Override
        public Query<EntityStore> getQuery() {
            return Player.getComponentType();
        }
    }
}
