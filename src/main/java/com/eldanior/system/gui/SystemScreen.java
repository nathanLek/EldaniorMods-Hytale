package com.eldanior.system.gui;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
// AdminTab moved to AdminScreen
import com.eldanior.system.gui.tabs.MarketView;
import com.eldanior.system.gui.tabs.FamilleTab;
import com.eldanior.system.gui.tabs.WikiTab;
import com.eldanior.system.gui.tabs.CompetencesTab;
import com.eldanior.system.gui.tabs.GuildeTab;
import com.eldanior.system.gui.tabs.GroupeTab;
import com.eldanior.system.gui.tabs.EchangesTab;
import com.eldanior.system.gui.tabs.ProfilTab;
import com.eldanior.system.gui.tabs.TitresTab;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import com.eldanior.system.util.Players;

public class SystemScreen extends InteractiveCustomUIPage<SystemScreen.SystemEventData> {

    private static final String[] TAB_IDS = {
            "Apercu", "Competences", "Quetes", "Guilde", "Groupe", "Amis", "Famille", "Titres", "Shop", "BlackMarket", "Observateur", "Echanges", "Wiki", "Boutique", "Familier", "CarteMonde"
    };

    /** Titre du panneau de contenu par onglet (refonte du 2026-11-12, categories facon inventaire). */
    private static final java.util.Map<String, String> TAB_LABELS = java.util.Map.ofEntries(
            java.util.Map.entry("Apercu", "Aperçu"),                             // onglet ouvert par defaut (2026-11-30)
            java.util.Map.entry("Quetes", "Quêtes"), java.util.Map.entry("Competences", "Classes"),   // ex-Compétences (2026-12-01)
            java.util.Map.entry("Guilde", "Guilde"), java.util.Map.entry("Groupe", "Groupe"), java.util.Map.entry("Famille", "Famille"),
            java.util.Map.entry("Amis", "Amis"),                                 // onglet Amis (social/AmisTab, 2026-12-01)
            java.util.Map.entry("Titres", "Titres"), java.util.Map.entry("Shop", "Marché"), java.util.Map.entry("BlackMarket", "Marché noir"),
            java.util.Map.entry("Echanges", "Échanges"), java.util.Map.entry("Wiki", "Wiki"),
            java.util.Map.entry("Boutique", "Boutique"),                          // bouton de la barre du haut (2026-12-02)
            java.util.Map.entry("Familier", "Familier"),                          // case Familier de l'Apercu (2026-12-07)
            java.util.Map.entry("CarteMonde", "Carte du monde"));                 // carte peinte des Marquisats (2026-12-13)
    /** Sous-titre de l'en-tete de page (v4, 2026-12-01, facon « Overview »). */
    private static final java.util.Map<String, String> TAB_SUBTITLES = java.util.Map.ofEntries(
            java.util.Map.entry("Apercu", "Votre équipement, votre inventaire et vos métiers"),
            java.util.Map.entry("Competences", "Votre classe, vos compétences par touche et vos talents"),
            java.util.Map.entry("Quetes", "Suivez votre histoire et vos quêtes en cours"),
            java.util.Map.entry("Guilde", "Votre guilde, ses membres et ses missions"),
            java.util.Map.entry("Groupe", "Formez un groupe et partez à l'aventure ensemble"),
            java.util.Map.entry("Famille", "Votre maison noble et ses terres"),
            java.util.Map.entry("Titres", "Vos titres, leurs bonus et ceux qui restent à découvrir"),
            java.util.Map.entry("Shop", "Achetez et vendez auprès des marchands"),
            java.util.Map.entry("BlackMarket", "Ce qui ne se vend pas au grand jour"),
            java.util.Map.entry("Observateur", "La Cour : nommer, surveiller et servir"),
            java.util.Map.entry("Echanges", "Échangez avec un joueur proche"),
            java.util.Map.entry("Wiki", "Le guide d'Eldanior"),
            java.util.Map.entry("Amis", "Vos amis, ceux qui sont en ligne et vos demandes"),
            java.util.Map.entry("Boutique", "Lots, cosmétiques, familiers, montures et objets  ·  en développement"),
            java.util.Map.entry("Familier", "Votre compagnon : sa fiche, ses soins, son évolution et sa monture"),
            java.util.Map.entry("CarteMonde", "Les Marquisats du royaume, leurs joueurs et les événements en cours"));

    /** Libelles des onglets de la barre du haut (v2, 2026-12-03) : creme sur l'onglet d'or, gris-bleu sinon (= gen_barre_ui.py). */
    private static final String TAB_LBL_ON = "#efe1b2", TAB_LBL_OFF = "#7f8cac";

    /** Categorie active : fond allume du bouton et titre du panneau de contenu. */
    private void markTab(UICommandBuilder ui, String active) {
        for (String tab : TAB_IDS) {
            ui.set("#TabOn" + tab + ".Visible", tab.equals(active));
            ui.set("#TabLbl" + tab + ".Style.TextColor", tab.equals(active) ? TAB_LBL_ON : TAB_LBL_OFF);   // barre du haut v2 (2026-12-03)
        }
        ui.set("#NavTitresOn.Visible", "Titres".equals(active));                // trophee = onglet Titres (2026-11-30)
        ui.set("#NavAmisOn.Visible", "Amis".equals(active));                    // icone Amis de la barre du haut (2026-12-01)
        ui.set("#NavBoutiqueOn.Visible", "Boutique".equals(active));            // bouton Boutique (2026-12-02)
        if (!"Boutique".equals(active)) ui.set("#StModal.Visible", false);      // fenetres de recharge (2026-12-03)
        ui.set("#NavNotifsOn.Visible", false);
        ui.set("#NavWikiOn.Visible", "Wiki".equals(active));                    // icone d'information = Wiki (2026-12-03)
        ui.set("#ContentTitle.Text", TAB_LABELS.getOrDefault(active, active));
        ui.set("#ContentSubtitle.Text", TAB_SUBTITLES.getOrDefault(active, ""));
        sidebar(ui, !FULL_WIDTH.contains(active));
        previews(ui, active);
    }

    /**
     * Apercus 3D (ItemPreviewComponent, CharacterPreviewComponent) : ils ne sont plus dans SystemPage.ui, seulement leurs
     * hotes vides (voir gui/Previews). Depuis le client 0.8.1 (mis a jour le 11 decembre 2026), un apercu present dans
     * un onglet cache fait planter le client : « Incomplete framebuffer Preview: FRAMEBUFFER_INCOMPLETE_ATTACHMENT »
     * (2026-12-13). On retire ceux des onglets quittes ; la Boutique et le Familier recreent les leurs en se remplissant,
     * toujours APRES markTab. Le personnage suit la carte du personnage (sidebar).
     */
    private static void previews(UICommandBuilder ui, String active) {
        if (!"Boutique".equals(active)) com.eldanior.system.gui.tabs.BoutiqueTab.hidePreviews(ui);
        if (!"Familier".equals(active)) com.eldanior.system.gui.Previews.hide(ui, "#FmModel");
    }

    /** Apercu du personnage : envoye a la page (characterOn), voulu (characterWanted), page deja affichee une fois (laidOut). */
    private boolean characterOn, characterWanted, laidOut;

    /**
     * Apercu du personnage dans la carte du personnage. A l'ouverture du menu, il n'est ajoute qu'apres le premier
     * affichage de la page (characterLater) : un apercu cree avant que la page ait sa taille risque le meme plantage.
     */
    private void character(UICommandBuilder ui, boolean shown) {
        characterWanted = shown && !steward;
        if (!laidOut || characterWanted == characterOn) return;
        characterOn = characterWanted;
        if (characterOn) com.eldanior.system.gui.Previews.character(ui, "#ProfilPreview");
        else com.eldanior.system.gui.Previews.hide(ui, "#ProfilPreview");
    }

    /** Delai apres l'ouverture avant d'ajouter l'apercu du personnage (ms). */
    private static final long CHARACTER_DELAY_MS = 300;

    private void characterLater(Ref<EntityStore> ref, Store<EntityStore> store) {
        com.hypixel.hytale.server.core.universe.world.World world = store.getExternalData().getWorld();
        if (world == null) return;
        EldaniorLogger.SCHEDULER.schedule(() -> world.execute(() -> {
            try {
                var p = ref.isValid() ? store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType()) : null;
                if (p == null || p.getPageManager().getCustomPage() != this) return;
                laidOut = true;
                UICommandBuilder u = new UICommandBuilder();
                character(u, characterWanted);
                if (characterOn) sendUpdate(u);
            } catch (Exception ignored) { }
        }), CHARACTER_DELAY_MS, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    // ===== onglets lourds charges a la demande (2026-12-13) =====
    // build.gradle.kts (lazyMenuGroups) retire de SystemPage.ui, dans le jar, le contenu de #TabCompetences, #TlModal,
    // #TabTitres et #TabGuilde (plus de la moitie des 2 Mo du fichier) et l'ecrit dans System/SystemPage_<Groupe>.ui.
    // Le menu s'ouvre donc plus vite ; l'onglet est ajoute a la page (et ses boutons lies) la premiere fois qu'il s'affiche.

    /** Vrai si le jar contient les fichiers coupes ; sinon tout est deja dans SystemPage.ui (lie dans build). */
    private static final boolean LAZY = SystemScreen.class.getClassLoader()
            .getResource("Common/UI/Custom/System/SystemPage_TabCompetences.ui") != null;

    /** Onglets deja ajoutes a cette page. */
    private final java.util.Set<String> loadedTabs = new java.util.HashSet<>();

    /** Le contenu de l'onglet est-il dans la page ? (jamais d'ui.set sur ses elements avant) */
    private boolean loaded(String tab) {
        return !LAZY || loadedTabs.contains(tab);
    }

    /**
     * Ajoute a la page le contenu de l'onglet (Competences = onglet Classes + arbre de talents, Titres, Guilde) s'il n'y
     * est pas encore, et ses liaisons dans events. Vrai si quelque chose a ete ajoute : envoyer alors ui AVEC events.
     */
    private boolean ensureLoaded(UICommandBuilder ui, UIEventBuilder events, String tab) {
        if (loaded(tab)) return false;
        switch (tab) {
            case "Competences" -> {
                ui.append("#TabCompetences", "System/SystemPage_TabCompetences.ui");
                ui.append("#TlModal", "System/SystemPage_TlModal.ui");
                bindCompetences(events);
            }
            case "Titres" -> {
                ui.append("#TabTitres", "System/SystemPage_TabTitres.ui");
                bindTitres(events);
            }
            case "Guilde" -> {
                ui.append("#TabGuilde", "System/SystemPage_TabGuilde.ui");
                bindGuilde(events);
            }
            case "Cartemonde" -> {                                                // carte du monde (2026-12-13, 68 Ko)
                ui.append("#TabCarteMonde", "System/SystemPage_TabCarteMonde.ui");
                com.eldanior.system.gui.tabs.CarteTab.bind(events);
            }
            default -> {
                return false;
            }
        }
        loadedTabs.add(tab);
        return true;
    }

    /** Boutons de l'onglet Classes et de l'arbre de talents. */
    private static void bindCompetences(UIEventBuilder events) {
        for (int i = 0; i < CompetencesTab.MAX_SKILL_SLOTS; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#SkillForget" + i,
                    EventData.of("Action", "skill_forget").append("Param", String.valueOf(i)));
        }
        for (int k = 0; k < CompetencesTab.FILTER_COUNT; k++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#SkillFilter" + k,
                    EventData.of("Action", "skill_filter").append("Param", String.valueOf(k)));
        }
        events.addEventBinding(CustomUIEventBindingType.Activating, "#SkillTabPassive", EventData.of("Action", "skill_tab_passive"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#SkillTabActive", EventData.of("Action", "skill_tab_active"));
        for (String k : com.eldanior.system.gui.tabs.ClassesView.KEYS)          // emplacements A / E / R / P (onglet Classes)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#SkLoad" + k, EventData.of("Action", "skill_key").append("Param", k), false);
        // Liste des competences de l'onglet Classes (2026-12-01, remplace les grilles de runes de RunesTab)
        for (int i = 0; i < com.eldanior.system.gui.tabs.ClassesView.ROWS; i++)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#SkRow" + i, EventData.of("Action", "skill_row").append("Param", String.valueOf(i)), false);
        // 2026-12-02 : clic = associer, clic droit = retirer, survol = fiche a la place de l'arbre de talents.
        // Premiers evenements MouseEntered / MouseExited / RightClicking du mod : si le client les refusait (« failed
        // customUI » dans le *_client.log, menu qui ne s'ouvre plus), creer eldanior/classes_sans_survol.txt les coupe.
        boolean hover = !java.nio.file.Files.exists(EldaniorSystem.get().getDataDirectory().resolve("classes_sans_survol.txt"));
        for (int i = 0; hover && i < com.eldanior.system.gui.tabs.ClassesView.ROWS; i++) {
            events.addEventBinding(CustomUIEventBindingType.RightClicking, "#SkRow" + i, EventData.of("Action", "skill_row_rm").append("Param", String.valueOf(i)), false);
            events.addEventBinding(CustomUIEventBindingType.MouseEntered, "#SkRow" + i, EventData.of("Action", "skill_hover").append("Param", String.valueOf(i)), false);
            events.addEventBinding(CustomUIEventBindingType.MouseExited, "#SkRow" + i, EventData.of("Action", "skill_unhover"), false);
        }
        for (String k : hover ? new String[]{"A", "E", "R", "T"} : new String[0]) {
            events.addEventBinding(CustomUIEventBindingType.MouseEntered, "#SkLoad" + k, EventData.of("Action", "skill_slot_hover").append("Param", k), false);
            events.addEventBinding(CustomUIEventBindingType.MouseExited, "#SkLoad" + k, EventData.of("Action", "skill_unhover"), false);
        }
        // Arbre de talents (gui/tabs/TalentsView) : clic = +1 rang, survol = fiche du talent
        for (int b = 0; b < com.eldanior.system.classes.talents.TalentCatalog.BRANCHES; b++)
            for (int t = 0; t < com.eldanior.system.classes.talents.TalentCatalog.PER_BRANCH; t++) {   // t = place du talent dans la branche (v2)
                String id = "" + b + t;
                events.addEventBinding(CustomUIEventBindingType.Activating, "#TlNode" + id, EventData.of("Action", "talent_learn").append("Param", id), false);
                if (!hover) continue;
                events.addEventBinding(CustomUIEventBindingType.MouseEntered, "#TlNode" + id, EventData.of("Action", "talent_hover").append("Param", id), false);
                events.addEventBinding(CustomUIEventBindingType.MouseExited, "#TlNode" + id, EventData.of("Action", "talent_unhover"), false);
            }
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TlReset", EventData.of("Action", "talent_reset"), false);
        // v4 (2026-12-07) : l'icone d'arbre de l'onglet Classes ouvre l'arbre plein ecran, « Fermer » le referme
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TlOpen", EventData.of("Action", "talent_open"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TlClose", EventData.of("Action", "talent_close"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#SkAssign", EventData.of("Action", "skill_assign"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#SkUnassign", EventData.of("Action", "skill_unassign"), false);
    }

    /** Boutons de l'onglet Titres. */
    private static void bindTitres(UIEventBuilder events) {
        // Titres equip buttons
        for (int i = 0; i < TitresTab.MAX_TITLE_SLOTS; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#TitleBtn" + i,
                    EventData.of("Action", "title_equip").append("Param", String.valueOf(i)));
        }
        // Titres v2 (2026-12-03) : vue Obtenus / A decouvrir, filtre de rarete, « Ne rien afficher »
        for (int k = 0; k < 2; k++)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#TtView" + k, EventData.of("Action", "title_filter").append("Param", "view" + k), false);
        for (int k = 0; k < TitresTab.RARITY_FILTERS; k++)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#TtRar" + k, EventData.of("Action", "title_filter").append("Param", "rar" + k), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TtClear", EventData.of("Action", "title_clear"), false);
    }

    /** Boutons de l'onglet Guilde. */
    private static void bindGuilde(UIEventBuilder events) {
        // Guilde buttons
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GuildeBtnLeave", EventData.of("Action", "guild_leave"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GuildeBtnDisband", EventData.of("Action", "guild_disband"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GuildeBtnToggleRecruitment", EventData.of("Action", "guild_toggle_recruitment"));
        for (int i = 0; i < GuildeTab.MAX_OPEN_GUILD_SLOTS; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#GOpenGuildBtn" + i, EventData.of("Action", "guild_join").append("Param", String.valueOf(i)));
        }

        // Membres (2026-12-03) : clic sur une carte = fiche du membre ; actions du Chef sur le membre choisi
        for (int i = 0; i < GuildeTab.MAX_MEMBER_SLOTS; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#GmRow" + i, EventData.of("Action", "guild_member_sel").append("Param", String.valueOf(i)));
        }
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GmBtnPromote", EventData.of("Action", "guild_promote"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GmBtnDemote", EventData.of("Action", "guild_demote"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GmBtnKick", EventData.of("Action", "guild_kick"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GmBtnConfirm", EventData.of("Action", "guild_kick_confirm"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GmBtnCancel", EventData.of("Action", "guild_kick_cancel"));

        // Guild open guilds pagination
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GOpenBtnPrev", EventData.of("Action", "guild_open_prev"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GOpenBtnNext", EventData.of("Action", "guild_open_next"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GuildeBtnDeposit", EventData.of("Action", "guild_deposit"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GuildeBtnWithdraw", EventData.of("Action", "guild_withdraw"));
    }

    /** Onglets sans la carte du personnage : le contenu prend toute la fenetre (Classes, demande du 2026-12-01). */
    private static final java.util.Set<String> FULL_WIDTH = java.util.Set.of("Competences", "Boutique", "Familier", "CarteMonde");   // Boutique : 2026-12-03, Familier : 2026-12-07

    /** Carte du personnage (et son ecart) visible ou non ; #ContentPanel (FlexWeight) prend la place laissee. */
    private void sidebar(UICommandBuilder ui, boolean shown) {
        ui.set("#Sidebar.Visible", shown);
        ui.set("#SidebarGap.Visible", shown);
        character(ui, shown);
    }

    /** Carte du personnage : vitaux et caracteristiques, ou stats de combat (bouton du bas, 2026-12-01). */
    private boolean combatShown;

    private static void combatView(UICommandBuilder ui, boolean on) {
        ui.set("#SbAttrBox.Visible", !on);
        ui.set("#SbCombatBox.Visible", on);
        ui.set("#SbCombatOn.Visible", on);
        ui.set("#SbCombatLbl.Text", on ? "Masquer les stats de combat" : "Afficher les stats de combat");
        ui.set("#SbCombatLbl.Style.TextColor", on ? "#1a1206" : "#e9eef7");
    }

    /** Cadre des deux fenetres (profil, contenu) : or, ou rouge pour un criminel (PK) ; couches #Frame* / #Frame*Red de SystemPage.ui. */
    private static void frame(UICommandBuilder ui, boolean pk) {
        for (String win : new String[]{"#Sidebar", "#ContentPanel"}) {               // la navigation n'a plus de cadre
            for (String part : new String[]{"Title", "Body", "DecoTop", "DecoBottom"}) {
                ui.set(win + " #Frame" + part + ".Visible", !pk);
                ui.set(win + " #Frame" + part + "Red.Visible", pk);
            }
        }
    }

    /* Famille : seulement pour choisir sa famille (noble sans famille) ; sa gestion est chez l'intendant (2026-11-12). */
    /* 2026-11-12 : tout ce qui touche a la famille passe par l'intendant (y compris prendre la tete d'une maison libre). */
    /**
     * 2026-11-13 (demande de l'utilisateur) : l'onglet Famille ne sert plus qu'au Marquis sans maison, pour acheter un grand
     * territoire (un Marquisat et sa maison). Le Roi est Patriarche d'Eldanior d'office (RoyalHouse) ; Ducs et Comtes achetent
     * un Territoire ou une ville chez l'intendant (LandOfficeScreen).
     */
    private boolean showFamily(PlayerLevelData d) {
        if (steward) return true;
        boolean house = d != null && d.getNobleFamilyId() != null && !d.getNobleFamilyId().isEmpty();
        return d != null && !house && com.eldanior.system.titles.nobility.NobilityRank.fromString(d.getNobilityRank())
                == com.eldanior.system.titles.nobility.NobilityRank.MARQUIS;
    }

    /** Distance maximale d'un autre joueur pour afficher l'onglet Echanges. */
    private static final double TRADE_RANGE = 10.0;

    /** Un autre joueur se tient-il pres de celui-ci (meme monde, &lt;= TRADE_RANGE blocs) ? */
    private static boolean nearPlayer(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef me = store.getComponent(ref, PlayerRef.getComponentType());
        if (me == null) return false;
        var pos = com.eldanior.system.config.Player.PlayerPositionTracker.PLAYER_POSITIONS;
        org.joml.Vector3d mine = pos.get(me.getUuid());
        if (mine == null) return false;
        for (PlayerRef other : com.hypixel.hytale.server.core.universe.Universe.get().getPlayers()) {
            if (other == null || other.getUuid().equals(me.getUuid())) continue;
            Ref<EntityStore> r = other.getReference();
            if (r == null || !r.isValid() || r.getStore() != store) continue;               // autre monde
            org.joml.Vector3d at = pos.get(other.getUuid());
            if (at != null && at.distanceSquared(mine) <= TRADE_RANGE * TRADE_RANGE) return true;
        }
        return false;
    }

    /** Onglets qui dependent du joueur : Famille (choix), Guilde (membre), Echanges (joueur proche). */
    private void tabVisibility(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData d) {
        ui.set("#TabBtnFamille.Visible", showFamily(d));
        ui.set("#TabBtnGuilde.Visible", d.hasGuild());
        ui.set("#TabBtnEchanges.Visible", nearPlayer(ref, store));
    }

    // ===== fenetre flottante de survol de l'onglet Classes (2026-12-03) =====
    // Chaque sortie de survol fermait la fenetre tout de suite, et l'entree suivante la rouvrait : en passant la souris sur
    // la liste ou l'arbre, elle clignotait. La fermeture attend maintenant HOVER_CLOSE_MS ; une nouvelle entree l'annule.
    private static final long HOVER_CLOSE_MS = 180;
    private int hoverGen = 0;
    private String hoverShown = null;                   // element dont la fiche est ouverte (null = fenetre fermee)

    /** Entree de survol ; true si la fiche de cet element est deja ouverte (rien a renvoyer). */
    private synchronized boolean hoverEnter(String key) {
        hoverGen++;
        boolean same = key.equals(hoverShown);
        hoverShown = key;
        return same;
    }

    private void hoverLeft(Ref<EntityStore> ref, Store<EntityStore> store) {
        final int gen;
        synchronized (this) { gen = ++hoverGen; }
        com.hypixel.hytale.server.core.universe.world.World world = store.getExternalData().getWorld();
        if (world == null) return;
        EldaniorLogger.SCHEDULER.schedule(() -> world.execute(() -> {
            synchronized (this) {
                if (gen != hoverGen) return;                                  // un autre element a ete survole entre-temps
                hoverShown = null;
            }
            try {
                var p = ref.isValid() ? store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType()) : null;
                if (p == null || p.getPageManager().getCustomPage() != this || !loaded("Competences")) return;
                UICommandBuilder u = new UICommandBuilder();
                com.eldanior.system.gui.tabs.ClassesView.showTree(u);
                sendUpdate(u);
            } catch (Exception ignored) { }
        }), HOVER_CLOSE_MS, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    /** « b k » d'un talent (#TlNode&lt;b&gt;&lt;k&gt;, k sur 1 ou 2 chiffres depuis les 16 talents par branche) ; null si invalide. */
    private static int[] talentParam(String p) {
        if (p == null || p.length() < 2) return null;
        try {
            int b = p.charAt(0) - '0', k = Integer.parseInt(p.substring(1));
            return b >= 0 && b < com.eldanior.system.classes.talents.TalentCatalog.BRANCHES
                    && k >= 0 && k < com.eldanior.system.classes.talents.TalentCatalog.PER_BRANCH ? new int[]{b, k} : null;
        } catch (NumberFormatException e) { return null; }
    }

    // ===== statistiques en temps reel (vie, endurance, mana) tant que le menu est ouvert (2026-11-12) =====
    private java.util.concurrent.ScheduledFuture<?> liveTask;
    private String liveKey = "";

    private void startLive(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (liveTask != null || steward) return;
        com.hypixel.hytale.server.core.universe.world.World world = store.getExternalData().getWorld();
        if (world == null) return;
        liveTask = EldaniorLogger.SCHEDULER.scheduleAtFixedRate(() -> world.execute(() -> {
            try {
                var p = ref.isValid() ? store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType()) : null;
                if (p == null || p.getPageManager().getCustomPage() != this) { stopLive(); return; }   // menu ferme ou remplace
                UICommandBuilder bq = new UICommandBuilder();               // Éclats credites pendant que le menu est ouvert (2026-12-03)
                if (com.eldanior.system.gui.tabs.BoutiqueTab.live(bq, ref, store)) sendUpdate(bq);
                if (familierShown) {                                        // vie, croissance, etat du familier (2026-12-07)
                    UICommandBuilder fm = new UICommandBuilder();
                    if (com.eldanior.system.familiers.FamilierTab.live(fm, ref, store)) sendUpdate(fm);
                }
                String key = ProfilTab.resourceKey(ref, store);
                if (key.equals(liveKey)) return;
                liveKey = key;
                UICommandBuilder u = new UICommandBuilder();
                ProfilTab.populateResourceBars(u, ref, store);
                sendUpdate(u);
            } catch (Exception e) {
                stopLive();
            }
        }), 500, 500, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    private void stopLive() {
        if (liveTask != null) { liveTask.cancel(false); liveTask = null; }
    }

    private static String money(long v) {
        return String.format(java.util.Locale.FRANCE, "%,d", v).replace('\u202f', ' ').replace('\u00a0', ' ') + " or";
    }

    // Timer pour refresh automatique des cooldowns dans l'onglet compétences
    private java.util.concurrent.ScheduledFuture<?> cooldownRefreshTask = null;
    private Ref<EntityStore> cachedRef = null;
    private Store<EntityStore> cachedStore = null;

    /**
     * Mode intendant (guards/LuoMerchants, PNJ intendant du territoire) : seul l'onglet Famille, sans la barre laterale, avec
     * la gestion de la famille (FamilleTab.STEWARD). Le menu systeme normal ne fait que la consulter.
     */
    private final boolean steward;

    public SystemScreen(@Nonnull PlayerRef playerRef) {
        this(playerRef, false);
    }

    public SystemScreen(@Nonnull PlayerRef playerRef, boolean steward) {
        super(playerRef, CustomPageLifetime.CanDismiss, SystemEventData.CODEC);
        this.steward = steward;
    }

    @Override
    public void onDismiss(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        if (steward) FamilleTab.STEWARD.remove(playerRef.getUuid());
        stopLive();
        stopCooldownRefresh();
        super.onDismiss(ref, store);
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder ui,
                      @Nonnull UIEventBuilder events, @Nonnull Store<EntityStore> store) {
        ui.append("System/SystemPage.ui");

        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null) {
            data = new PlayerLevelData();
            store.putComponent(ref, type, data);
        }

        String playerName = getPlayerName(ref, store);

        frame(ui, data.isPK());                                            // cadre rouge pour un criminel (2026-11-12)

        // (2026-11-29) categories en texte dans la barre du haut (SystemPage.ui #TopBar), plus d'icones d'onglet
        // Poche dimensionnelle (2026-11-16) : sa case sous le personnage, ses deux grilles (PocheTab)
        com.eldanior.system.poche.PocheTab.slot(ui, store.getComponent(ref, PlayerRef.getComponentType()));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#PocheSlot", EventData.of("Action", "open_poche"), false);
        events.addEventBinding(CustomUIEventBindingType.SlotClicking, "#PocheGrid", EventData.of("Action", "poche_click"), false);
        events.addEventBinding(CustomUIEventBindingType.SlotClicking, "#PocheInvGrid", EventData.of("Action", "poche_inv_click"), false);
        events.addEventBinding(CustomUIEventBindingType.Dropped, "#PocheGrid", EventData.of("Action", "poche_drop"), false);
        events.addEventBinding(CustomUIEventBindingType.Dropped, "#PocheInvGrid", EventData.of("Action", "poche_inv_drop"), false);

        // Sidebar info
        ui.set("#SidebarPlayerName.Text", playerName);
        ui.set("#SidebarMoney.Text", money(data.getMoney()));
        ui.set("#SidebarLevel.Text", "Niveau " + data.getLevel());
        header(ui, ref, store, data);                                      // pieces, banque, cloche (2026-11-30)
        events.addEventBinding(CustomUIEventBindingType.Activating, "#NavInventaire", EventData.of("Action", "nav_inventaire"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#NavBoutique", EventData.of("Action", "tab_boutique"), false);   // 2026-12-02
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnBoutique", EventData.of("Action", "tab_boutique"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#NavEclats", EventData.of("Action", "nav_eclats"), false);   // « + » des Eclats (2026-12-03)
        com.eldanior.system.gui.tabs.BoutiqueTab.bind(events);                 // v2 (2026-12-03) : categories, vitrine, cartes, recherche
        com.eldanior.system.gui.tabs.BoutiqueTab.resetModal(ref, store);       // fenetres de recharge fermees a l'ouverture
        // la Boutique n'est plus remplie ici : elle l'est en ouvrant son onglet (ses apercus 3D, voir previews)
        com.eldanior.system.familiers.FamilierTab.bind(events);                 // onglet Familier facon Boutique (2026-12-07)
        events.addEventBinding(CustomUIEventBindingType.Activating, "#NavClose", EventData.of("Action", "nav_close"), false);

        // Admin separe — via /es admin
        PlayerRef pRefCheck = store.getComponent(ref, PlayerRef.getComponentType());
        com.hypixel.hytale.server.core.entity.entities.Player playerCheck = store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
        // Inventaire du jeu : icone a cote de la cloche, reservee aux admins (2026-12-02)
        ui.set("#NavInventaireBox.Visible", pRefCheck != null && pRefCheck.hasPermission(EldaniorLogger.ADMIN_PERMISSION));

        // Famille visible si Duc, Marquis ou Roi (ou si a deja une famille)
        if (steward) FamilleTab.STEWARD.add(playerRef.getUuid());
        else FamilleTab.STEWARD.remove(playerRef.getUuid());
        if (steward && showFamily(data)) FamilleTab.populate(ui, ref, store);   // sinon a l'ouverture de l'onglet
        tabVisibility(ui, ref, store, data);
        if (steward) {                                                     // fenetre de l'intendant : la famille seule
            ui.set("#CategoryBar.Visible", false);
            for (String tab : TAB_IDS) ui.set("#Tab" + tab + ".Visible", "Famille".equals(tab));
            markTab(ui, "Famille");
            sidebar(ui, false);                                            // apres markTab, qui la remontre
        }

        // Echanges : onglet visible seulement pres d'un autre joueur (tabVisibility)
        // (rempli a l'ouverture de l'onglet, switchTab)

        // Apercu (2026-11-30) : equipement, inventaire, barre d'action, metiers ; onglet ouvert par defaut
        com.eldanior.system.gui.tabs.ApercuTab.populate(ui, ref, store);
        for (String[] b : com.eldanior.system.gui.tabs.ApercuTab.bindings()) {
            events.addEventBinding(CustomUIEventBindingType.SlotClicking, b[0], EventData.of("Action", "ap_click_" + b[1]), false);
            events.addEventBinding(CustomUIEventBindingType.Dropped, b[0], EventData.of("Action", "ap_drop_" + b[1]), false);
            // fiche de l'objet d'artisan survole (2026-12-06)
            events.addEventBinding(CustomUIEventBindingType.SlotMouseEntered, b[0], EventData.of("Action", "ap_hover_" + b[1]), false);
            events.addEventBinding(CustomUIEventBindingType.SlotMouseExited, b[0], EventData.of("Action", "ap_unhover_" + b[1]), false);
        }
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnApercu", EventData.of("Action", "tab_apercu"));
        for (String[] b : com.eldanior.system.gui.tabs.ApercuTab.buttons())
            events.addEventBinding(CustomUIEventBindingType.Activating, b[0], EventData.of("Action", b[1]), false);
        // trophee (Titres) et cloche (notifications) de la barre du haut (2026-11-30)
        events.addEventBinding(CustomUIEventBindingType.Activating, "#NavTitres", EventData.of("Action", "tab_titres"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#NavAmis", EventData.of("Action", "tab_amis"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#NavNotifs", EventData.of("Action", "open_notifs"), false);
        // Wiki : plus un onglet de la barre, une icone d'information a cote de la cloche (2026-12-03)
        events.addEventBinding(CustomUIEventBindingType.Activating, "#NavWiki", EventData.of("Action", "tab_wiki"), false);
        for (int i = 0; i < com.eldanior.system.gui.tabs.NotificationsTab.ROWS; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#NfOk" + i, EventData.of("Action", "nf_ok_" + i), false);
            events.addEventBinding(CustomUIEventBindingType.Activating, "#NfNo" + i, EventData.of("Action", "nf_no_" + i), false);
            events.addEventBinding(CustomUIEventBindingType.Activating, "#NfGo" + i, EventData.of("Action", "nf_go_" + i), false);
        }

        // Quetes en cours (lecture seule) : remplies a l'ouverture de l'onglet (switchTab)
        for (int i = 0; i < com.eldanior.system.gui.tabs.QuetesEnCoursTab.ROWS; i++)   // journal cliquable (v4, 2026-12-01)
            events.addEventBinding(CustomUIEventBindingType.Activating, "#QuestRow" + i, EventData.of("Action", "qe_sel_" + i), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#QdTrack", EventData.of("Action", "qe_track"), false);

        // Populate profil tab (default)
        ProfilTab.populate(ui, ref, store, data, playerName);

        // Titres, Classes (et son arbre de talents), Guilde : charges a la premiere ouverture de l'onglet (ensureLoaded,
        // 2026-12-13) ; sans les fichiers coupes dans le jar, tout est dans la page et lie ici comme avant.
        if (!LAZY) { bindCompetences(events); bindTitres(events); bindGuilde(events); com.eldanior.system.gui.tabs.CarteTab.bind(events); }
        // Groupe : rempli a l'ouverture de son onglet (switchTab), comme les autres onglets caches (2026-12-13)
        // Groupe buttons
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GroupeBtnCreate", EventData.of("Action", "grp_create"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GroupeBtnLeave", EventData.of("Action", "grp_leave"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#GroupeBtnDisband", EventData.of("Action", "grp_disband"));
        for (int i = 0; i < GroupeTab.MAX_MEMBER_SLOTS; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#GrpBtnKick" + i, EventData.of("Action", "grp_kick").append("Param", String.valueOf(i)));
            events.addEventBinding(CustomUIEventBindingType.Activating, "#GrpBtnPromote" + i, EventData.of("Action", "grp_promote").append("Param", String.valueOf(i)));
        }
        for (int i = 0; i < GroupeTab.MAX_INVITE_SLOTS; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#InviteBtn" + i, EventData.of("Action", "grp_invite").append("Param", String.valueOf(i)));
        }

        // Famille/Guilde deposit buttons
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamBtnDeposit", EventData.of("Action", "fam_deposit"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamBtnWithdraw", EventData.of("Action", "fam_withdraw"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamBtnLeave", EventData.of("Action", "fam_leave"));

        // Famille choose buttons
        for (int i = 0; i < FamilleTab.MAX_FAMILY_SLOTS; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#FamBtn" + i,
                    EventData.of("Action", "fam_choose").append("Param", String.valueOf(i)));
        }
        // Famille invite buttons
        for (int i = 0; i < FamilleTab.MAX_INVITE_SLOTS; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#FInviteBtn" + i,
                    EventData.of("Action", "fam_invite").append("Param", String.valueOf(i)));
        }

        // Famille accordion toggles
        // categories de la fenetre de l'intendant et reserve de la famille (2026-11-10)
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamCatListes", EventData.of("Action", "fam_cat_listes"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamCatOrdres", EventData.of("Action", "fam_cat_ordres"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamCatGestion", EventData.of("Action", "fam_cat_gestion"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamCatAchats", EventData.of("Action", "fam_cat_achats"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamBtnReserve", EventData.of("Action", "fam_reserve"), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamBtnToggleMembers", EventData.of("Action", "fam_toggle_members"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamBtnToggleOrdres", EventData.of("Action", "fam_toggle_ordres"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamBtnToggleInvite", EventData.of("Action", "fam_toggle_invite"));

        // Famille member pagination
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FMemberBtnPrev", EventData.of("Action", "fam_member_prev"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FMemberBtnNext", EventData.of("Action", "fam_member_next"));

        // Famille member actions (5 slots)
        for (int i = 0; i < FamilleTab.MAX_MEMBER_SLOTS; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#FMemberBtnPromote" + i, EventData.of("Action", "fam_promote").append("Param", String.valueOf(i)));
            events.addEventBinding(CustomUIEventBindingType.Activating, "#FMemberBtnDemote" + i, EventData.of("Action", "fam_demote").append("Param", String.valueOf(i)));
            events.addEventBinding(CustomUIEventBindingType.Activating, "#FMemberBtnKick" + i, EventData.of("Action", "fam_kick").append("Param", String.valueOf(i)));
        }

        // Famille invite pagination
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FInviteBtnPrev", EventData.of("Action", "fam_invite_prev"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FInviteBtnNext", EventData.of("Action", "fam_invite_next"));

        // Famille disband button
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamBtnDisband", EventData.of("Action", "fam_disband"));

        // Knight Order cards (3 max)
        for (int i = 0; i < 3; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#OrdreBtnDetail" + i, EventData.of("Action", "fam_ordre_detail").append("Param", String.valueOf(i)));
        }
        events.addEventBinding(CustomUIEventBindingType.Activating, "#FamBtnCreateOrdre", EventData.of("Action", "fam_create_ordre"));

        // Order detail view
        events.addEventBinding(CustomUIEventBindingType.Activating, "#OrdreBtnBack", EventData.of("Action", "fam_ordre_back"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#OrdreBtnInvite", EventData.of("Action", "ordre_invite"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#OrdreBtnDisband", EventData.of("Action", "ordre_disband"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#OrdreBtnJoin", EventData.of("Action", "ordre_join"));

        // Order member pagination
        events.addEventBinding(CustomUIEventBindingType.Activating, "#OMemberBtnPrev", EventData.of("Action", "ordre_member_prev"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#OMemberBtnNext", EventData.of("Action", "ordre_member_next"));

        // Order member actions (5 slots)
        for (int i = 0; i < 5; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#OMemberBtnLt" + i, EventData.of("Action", "ordre_promote_lt").append("Param", String.valueOf(i)));
            events.addEventBinding(CustomUIEventBindingType.Activating, "#OMemberBtnDemote" + i, EventData.of("Action", "ordre_demote").append("Param", String.valueOf(i)));
            events.addEventBinding(CustomUIEventBindingType.Activating, "#OMemberBtnKick" + i, EventData.of("Action", "ordre_kick").append("Param", String.valueOf(i)));
        }

        // Marche et Marche noir en cartes (gui/tabs/MarketView, 2026-12-02). PK : pas de Marche ; Marche noir : criminels,
        // Observateur, admins.
        boolean isPK = data.isPK();
        if (isPK) ui.set("#TabBtnShop.Visible", false);                  // Marche rempli a l'ouverture de son onglet
        boolean showBM = MarketView.canSeeBlackMarket(playerCheck != null ? Players.ref(playerCheck) : null, data);
        ui.set("#TabBtnBlackMarket.Visible", showBM);
        for (MarketView.Market m : MarketView.Market.values())
            for (String[] b : MarketView.bindings(m))
                events.addEventBinding(CustomUIEventBindingType.Activating, b[0], EventData.of("Action", b[1]), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnBlackMarket", EventData.of("Action", "tab_blackmarket"));
        // Cour de l'Observateur (2026-11-17) : le Roi et l'Empereur Luo gerent leur Observateur sans commande ;
        // 2026-11-19 : panneau #TabObservateur a droite des onglets (ObservateurCourTab), plus une fenetre a part
        boolean showCour = com.eldanior.system.classes.observateur.ObservateurCourTab.canOpen(
                playerCheck != null ? Players.ref(playerCheck) : null, data);
        ui.set("#TabBtnObservateur.Visible", showCour && !steward);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnObservateur", EventData.of("Action", "tab_observateur"), false);
        com.eldanior.system.classes.observateur.ObservateurCourTab.bind(events);

        // Echanges invite buttons
        for (int i = 0; i < EchangesTab.MAX_TRADE_SLOTS; i++) {
            events.addEventBinding(CustomUIEventBindingType.Activating, "#EchBtn" + i,
                    EventData.of("Action", "ech_invite").append("Param", String.valueOf(i)));
            events.addEventBinding(CustomUIEventBindingType.Activating, "#EchForceBtn" + i,
                    EventData.of("Action", "ech_force").append("Param", String.valueOf(i)));
        }

        // Admin separe — via /es admin

        // === EVENT BINDINGS ===

        // Tab navigation
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnCompetences", EventData.of("Action", "tab_competences"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnGuilde",      EventData.of("Action", "tab_guilde"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnGroupe",      EventData.of("Action", "tab_groupe"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnAmis",        EventData.of("Action", "tab_amis"));   // 2026-12-01
        for (String[] b : com.eldanior.system.social.AmisTab.bindings())   // liste d'amis v2 (2026-12-02)
            events.addEventBinding(CustomUIEventBindingType.Activating, b[0], EventData.of("Action", b[1]), false);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnFamille",     EventData.of("Action", "tab_famille"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnTitres",      EventData.of("Action", "tab_titres"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnShop",        EventData.of("Action", "tab_shop"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnEchanges",   EventData.of("Action", "tab_echanges"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnWiki",       EventData.of("Action", "tab_wiki"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnQuetes",     EventData.of("Action", "tab_quetes"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#TabBtnCarteMonde", EventData.of("Action", "tab_cartemonde"));   // 2026-12-13
        events.addEventBinding(CustomUIEventBindingType.Activating, "#WikiBtnPrev",      EventData.of("Action", "wiki_prev"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#WikiBtnNext",      EventData.of("Action", "wiki_next"));
        // Admin tab removed — /es admin

        events.addEventBinding(CustomUIEventBindingType.Activating, "#SbCombatBtn", EventData.of("Action", "sb_combat"), false);
        combatView(ui, combatShown);

        // Attribute buttons (+1)
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnStr1", EventData.of("Action", "attr_str_1"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnVit1", EventData.of("Action", "attr_vit_1"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnInt1", EventData.of("Action", "attr_int_1"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnEnd1", EventData.of("Action", "attr_end_1"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnAgl1", EventData.of("Action", "attr_agl_1"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnLck1", EventData.of("Action", "attr_lck_1"));

        // Attribute buttons (+5)
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnStr5", EventData.of("Action", "attr_str_5"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnVit5", EventData.of("Action", "attr_vit_5"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnInt5", EventData.of("Action", "attr_int_5"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnEnd5", EventData.of("Action", "attr_end_5"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnAgl5", EventData.of("Action", "attr_agl_5"));
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnLck5", EventData.of("Action", "attr_lck_5"));

        if (pocheOnOpen && !steward) showPoche(ui, ref, store);            // ouvert par l'objet : directement sur la poche
        else if (observateurOnOpen && !steward) showObservateur(ui, ref, store, data);   // Sans Visage « Ma charge », commande
        else if (familierOnOpen && !steward) showFamilier(ui, ref, store);   // oeuf, /es familier : directement sur le familier
        if (!steward && !pocheOnOpen && !observateurOnOpen && !familierOnOpen) sidebar(ui, true);   // onglet Apercu : personnage voulu
        characterLater(ref, store);                                        // apercu du personnage apres le premier affichage
        com.eldanior.system.gui.UiFx.play(ui, "#FxTab", com.eldanior.system.gui.UiFx.FADE_SOFT);   // fondu d'ouverture (2026-12-07)
        clearFxLater(store);
        startLive(ref, store);
    }

    /** JSON brut du dernier evenement recu : les grilles de runes y lisent les cles du client (SlotIndex, DragSourceSlotId...). */
    private String lastRawEvent;

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, String rawData) {
        this.lastRawEvent = rawData;
        super.handleDataEvent(ref, store, rawData);
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store,
                                @Nonnull SystemEventData eventData) {
        if (eventData.action == null) return;
        if (!steward && FamilleTab.MANAGEMENT_ACTIONS.contains(eventData.action)) return;   // gestion : chez l'intendant
        if (steward && eventData.action.startsWith("tab_") && !"tab_famille".equals(eventData.action)) return;

        // Barre du haut (2026-11-29) : inventaire du jeu, fermer
        if ("nav_inventaire".equals(eventData.action)) {
            PlayerRef invAsker = store.getComponent(ref, PlayerRef.getComponentType());
            if (invAsker == null || !invAsker.hasPermission(EldaniorLogger.ADMIN_PERMISSION)) return;   // bouton admin (2026-12-02)
            try {
                InventoryKey.openNative(ref, store);                         // remplace cette page par l'inventaire du jeu
            } catch (Exception e) {
                EldaniorLogger.error("[Inventaire] bouton du menu", e);
            }
            return;
        }
        if (eventData.action.startsWith("ap_hover_") || eventData.action.startsWith("ap_unhover_")) {   // fiche, envoi leger
            if (steward) return;
            try {
                UICommandBuilder u = new UICommandBuilder();
                com.eldanior.system.gui.tabs.ApercuTab.hover(u, ref, store, eventData.action, lastRawEvent);
                sendUpdate(u);
            } catch (Exception e) {
                EldaniorLogger.error("[Apercu] survol", e);
            }
            return;
        }
        if ("ap_fam_open".equals(eventData.action)) {                       // case Familier : son onglet (2026-12-07)
            if (steward) return;
            switchTab("familier", ref, store);
            return;
        }
        if (eventData.action.startsWith("fm_")) {                           // onglet Familier (2026-12-07)
            if (steward) return;
            try {
                com.eldanior.system.familiers.FamilierTab.handle(eventData.action, ref, store);
                var owner = store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
                if (owner != null && owner.getPageManager().getCustomPage() != this) return;
                UICommandBuilder u = new UICommandBuilder();
                com.eldanior.system.familiers.FamilierTab.populate(u, ref, store);
                sendUpdate(u);
            } catch (Exception e) {
                EldaniorLogger.error("[Familiers] menu systeme", e);
            }
            return;
        }
        if (eventData.action.startsWith("ap_")) {                           // grilles de l'Apercu
            if (steward) return;
            try {
                com.eldanior.system.gui.tabs.ApercuTab.handle(ref, store, eventData.action, lastRawEvent);
                var owner = store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
                if (owner != null && owner.getPageManager().getCustomPage() != this) return;   // fenetre du familier ouverte
                UICommandBuilder u = new UICommandBuilder();
                com.eldanior.system.gui.tabs.ApercuTab.populate(u, ref, store);
                sendUpdate(u);
            } catch (Exception e) {
                EldaniorLogger.error("[Apercu] menu systeme", e);
            }
            return;
        }
        if ("open_notifs".equals(eventData.action) || eventData.action.startsWith("nf_")) {   // cloche (2026-11-30)
            if (steward) return;
            try {
                String next = eventData.action.startsWith("nf_")
                        ? com.eldanior.system.gui.tabs.NotificationsTab.handle(eventData.action, ref, store) : null;
                var p = store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
                if (p != null && p.getPageManager().getCustomPage() != this) return;   // l'echange accepte a ouvert sa fenetre
                if (next != null) { switchTab(next, ref, store); return; }
                UICommandBuilder u = new UICommandBuilder();
                showNotifs(u, ref, store);
                sendUpdate(u);
            } catch (Exception e) {
                EldaniorLogger.error("[Notifications] menu systeme", e);
            }
            return;
        }
        if (eventData.action.startsWith("qe_")) {                           // journal des quetes (v4, 2026-12-01)
            try {
                com.eldanior.system.gui.tabs.QuetesEnCoursTab.handle(eventData.action, ref, store);
                UICommandBuilder u = new UICommandBuilder();
                com.eldanior.system.gui.tabs.QuetesEnCoursTab.populate(u, ref, store);
                sendUpdate(u);
            } catch (Exception e) {
                EldaniorLogger.error("[Quetes] menu systeme", e);
            }
            return;
        }
        if ("sb_combat".equals(eventData.action)) {                          // carte du personnage (2026-12-01)
            combatShown = !combatShown;
            UICommandBuilder u = new UICommandBuilder();
            combatView(u, combatShown);
            sendUpdate(u);
            return;
        }
        if ("nav_close".equals(eventData.action)) {
            close();
            return;
        }
        if ("nav_eclats".equals(eventData.action)) {                         // « + » des Eclats : Boutique + fenetre de recharge
            if (steward) return;
            switchTab("boutique", ref, store);
            com.eldanior.system.gui.tabs.BoutiqueTab.handle("bq_rc_open", null, ref, store);
            UICommandBuilder u = new UICommandBuilder();
            com.eldanior.system.gui.tabs.BoutiqueTab.populate(u, ref, store);
            sendUpdate(u);
            return;
        }
        if (eventData.action.startsWith("bq_")) {                           // Boutique (2026-12-02)
            if (steward) return;
            com.eldanior.system.gui.tabs.BoutiqueTab.handle(eventData.action, eventData.stSearch, ref, store);
            UICommandBuilder u = new UICommandBuilder();
            com.eldanior.system.gui.tabs.BoutiqueTab.populate(u, ref, store);
            sendUpdate(u);
            return;
        }
        if (eventData.action.startsWith("am_")) {                           // onglet Amis (2026-12-01)
            if (steward) return;
            try {
                com.eldanior.system.social.AmisTab.handle(eventData.action, ref, store);
                UICommandBuilder u = new UICommandBuilder();
                com.eldanior.system.social.AmisTab.populate(u, ref, store);
                PlayerLevelData d = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
                if (d != null) header(u, ref, store, d);
                sendUpdate(u);
            } catch (Exception e) {
                EldaniorLogger.error("[Amis] menu systeme", e);
            }
            return;
        }

        if (eventData.action.startsWith(com.eldanior.system.gui.tabs.CarteTab.PREFIX)) {      // carte du monde (2026-12-13)
            if (!loaded("Cartemonde")) return;
            try {
                UICommandBuilder u = new UICommandBuilder();
                if (com.eldanior.system.gui.tabs.CarteTab.handle(eventData.action.substring(com.eldanior.system.gui.tabs.CarteTab.PREFIX.length()),
                        eventData.param, playerRef))
                    com.eldanior.system.gui.tabs.CarteTab.glows(u, playerRef);
                else
                    com.eldanior.system.gui.tabs.CarteTab.populate(u, ref, store, playerRef);
                sendUpdate(u);
            } catch (Exception e) {
                EldaniorLogger.error("[Carte] menu systeme", e);
            }
            return;
        }

        // Tab switching
        if (eventData.action.startsWith("tab_")) {
            switchTab(eventData.action.substring(4), ref, store);
            return;
        }

        // Attribute points
        if (eventData.action.startsWith("attr_")) {
            if (ProfilTab.handleAttribute(eventData.action, ref, store)) {
                refreshProfilTab(ref, store);
            }
            return;
        }

        // Deposits
        if ("guild_deposit".equals(eventData.action)) {
            if (GuildeTab.handleDeposit(ref, store)) {
                refreshGuildeTab(ref, store);
                refreshProfilTab(ref, store); // update money in sidebar
            }
            return;
        }
        if ("guild_withdraw".equals(eventData.action)) {
            if (GuildeTab.handleWithdraw(ref, store)) {
                refreshGuildeTab(ref, store);
                refreshProfilTab(ref, store);
            }
            return;
        }
        if ("fam_deposit".equals(eventData.action)) {
            if (FamilleTab.handleDeposit(ref, store)) {
                refreshFamilleTab(ref, store);
                refreshProfilTab(ref, store);
            }
            return;
        }
        if ("fam_withdraw".equals(eventData.action)) {
            if (FamilleTab.handleWithdraw(ref, store)) {
                refreshFamilleTab(ref, store);
                refreshProfilTab(ref, store);
            }
            return;
        }

        // Famille leave
        if ("fam_leave".equals(eventData.action)) {
            if (FamilleTab.handleLeave(ref, store)) {
                refreshFamilleTab(ref, store);
                refreshProfilTab(ref, store);
            }
            return;
        }

        // Famille invite
        if ("fam_invite".equals(eventData.action) && eventData.param != null) {
            if (FamilleTab.handleInviteByIndex(eventData.param, ref, store)) {
                refreshFamilleTab(ref, store);
            }
            return;
        }

        // Famille choose
        if ("fam_choose".equals(eventData.action) && eventData.param != null) {
            if (FamilleTab.handleChoose(eventData.param, ref, store)) {
                refreshFamilleTab(ref, store);
                refreshProfilTab(ref, store);
            }
            return;
        }

        // Intendant : categories et reserve
        if (eventData.action.startsWith("fam_cat_")) {
            FamilleTab.setCategory(Players.uuid(ref, store), eventData.action.substring("fam_cat_".length()));
            refreshFamilleTab(ref, store);
            return;
        }
        if ("open_poche".equals(eventData.action) || eventData.action.startsWith("poche_")) {   // poche : panneau dans le menu
            try {
                if (!"open_poche".equals(eventData.action))
                    com.eldanior.system.poche.PocheTab.handle(ref, store, eventData.action, lastRawEvent);
                UICommandBuilder u = new UICommandBuilder();
                showPoche(u, ref, store);
                sendUpdate(u);
            } catch (Exception e) {
                EldaniorLogger.error("[Poche] menu systeme", e);
            }
            return;
        }
        if (eventData.action.startsWith(com.eldanior.system.classes.observateur.ObservateurCourTab.PREFIX)) {   // Cour : panneau
            if (steward) return;
            try {
                cour().handle(eventData.action.substring(com.eldanior.system.classes.observateur.ObservateurCourTab.PREFIX.length()),
                        eventData.param, eventData.ocAlias, ref, store);
                UICommandBuilder u = new UICommandBuilder();
                cour().populate(u, ref, store);
                sendUpdate(u);
            } catch (Exception e) {
                EldaniorLogger.error("[Observateur] cour", e);
            }
            return;
        }
        if ("fam_reserve".equals(eventData.action)) {
            try {
                PlayerLevelData d = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
                String shop = d != null ? FamilleTab.reserveShop(d.getNobleFamilyId()) : null;
                var pl = store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
                if (shop != null && pl != null)                                 // openCustomPage remplace cette page (ne pas fermer avant)
                    pl.getPageManager().openCustomPage(ref, store, com.eldanior.system.guards.ShopPage.reserve(playerRef, shop));
            } catch (Exception e) {
                EldaniorLogger.error("[Intendant] reserve", e);
            }
            return;
        }

        // Famille accordion toggles
        if ("fam_toggle_members".equals(eventData.action)) {
            FamilleTab.handleToggleMembers(Players.uuid(ref, store));
            refreshFamilleTab(ref, store);
            return;
        }
        if ("fam_toggle_ordres".equals(eventData.action)) {
            FamilleTab.handleToggleOrdres(Players.uuid(ref, store));
            refreshFamilleTab(ref, store);
            return;
        }
        if ("fam_toggle_invite".equals(eventData.action)) {
            FamilleTab.handleToggleInvite(Players.uuid(ref, store));
            refreshFamilleTab(ref, store);
            return;
        }

        // Famille member pagination
        if ("fam_member_prev".equals(eventData.action)) {
            FamilleTab.handleMemberPrev(Players.uuid(ref, store));
            refreshFamilleTab(ref, store);
            return;
        }
        if ("fam_member_next".equals(eventData.action)) {
            FamilleTab.handleMemberNext(Players.uuid(ref, store));
            refreshFamilleTab(ref, store);
            return;
        }

        // Famille invite pagination
        if ("fam_invite_prev".equals(eventData.action)) {
            FamilleTab.handleInvitePrev(Players.uuid(ref, store));
            refreshFamilleTab(ref, store);
            return;
        }
        if ("fam_invite_next".equals(eventData.action)) {
            FamilleTab.handleInviteNext(Players.uuid(ref, store));
            refreshFamilleTab(ref, store);
            return;
        }

        // Famille member actions
        if ("fam_promote".equals(eventData.action) && eventData.param != null) {
            if (FamilleTab.handlePromote(eventData.param, ref, store)) refreshFamilleTab(ref, store);
            return;
        }
        if ("fam_demote".equals(eventData.action) && eventData.param != null) {
            if (FamilleTab.handleDemote(eventData.param, ref, store)) refreshFamilleTab(ref, store);
            return;
        }
        if ("fam_kick".equals(eventData.action) && eventData.param != null) {
            if (FamilleTab.handleKick(eventData.param, ref, store)) refreshFamilleTab(ref, store);
            return;
        }

        // Famille disband
        if ("fam_disband".equals(eventData.action)) {
            if (FamilleTab.handleDisband(ref, store)) {
                refreshFamilleTab(ref, store);
                refreshProfilTab(ref, store);
            }
            return;
        }

        // Knight Order navigation
        if ("fam_ordre_detail".equals(eventData.action) && eventData.param != null) {
            if (FamilleTab.handleOrdreDetail(eventData.param, Players.uuid(ref, store))) refreshFamilleTab(ref, store);
            return;
        }
        if ("fam_ordre_back".equals(eventData.action)) {
            if (FamilleTab.handleOrdreBack(Players.uuid(ref, store))) refreshFamilleTab(ref, store);
            return;
        }
        if ("fam_create_ordre".equals(eventData.action)) {
            com.hypixel.hytale.server.core.entity.entities.Player player = store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
            if (player != null) {
                Players.send(player, Message.raw("Les ordres de chevalier se créent auprès de l'intendant de votre famille."));
            }
            return;
        }

        // Order member pagination
        if ("ordre_member_prev".equals(eventData.action)) {
            FamilleTab.handleOrdreMemberPrev(Players.uuid(ref, store));
            refreshFamilleTab(ref, store);
            return;
        }
        if ("ordre_member_next".equals(eventData.action)) {
            FamilleTab.handleOrdreMemberNext(Players.uuid(ref, store));
            refreshFamilleTab(ref, store);
            return;
        }

        // Order member actions
        if ("ordre_promote_lt".equals(eventData.action) && eventData.param != null) {
            if (FamilleTab.handleOrdrePromoteLt(eventData.param, ref, store)) refreshFamilleTab(ref, store);
            return;
        }
        if ("ordre_demote".equals(eventData.action) && eventData.param != null) {
            if (FamilleTab.handleOrdreDemote(eventData.param, ref, store)) refreshFamilleTab(ref, store);
            return;
        }
        if ("ordre_kick".equals(eventData.action) && eventData.param != null) {
            if (FamilleTab.handleOrdreKick(eventData.param, ref, store)) refreshFamilleTab(ref, store);
            return;
        }

        // Order management
        if ("ordre_disband".equals(eventData.action)) {
            if (FamilleTab.handleOrdreDisband(ref, store)) refreshFamilleTab(ref, store);
            return;
        }
        if ("ordre_join".equals(eventData.action)) {
            if (FamilleTab.handleOrdreJoin(ref, store)) refreshFamilleTab(ref, store);
            return;
        }
        if ("ordre_invite".equals(eventData.action)) {
            com.hypixel.hytale.server.core.entity.entities.Player player = store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
            if (player != null) {
                Players.send(player, Message.raw("Les invitations dans un ordre se font auprès de l'intendant de votre famille."));
            }
            return;
        }

        // Marche / Marche noir (mk_..., mn_... : MarketView, 2026-12-02)
        MarketView.Market market = MarketView.Market.of(eventData.action);
        if (market != null) {
            if (steward) return;
            try {
                MarketView.handle(eventData.action, ref, store);
                refreshMarket(ref, store, market);
            } catch (Exception e) {
                EldaniorLogger.error("[Marche] menu systeme", e);
            }
            return;
        }

        // Echange invite
        if ("ech_invite".equals(eventData.action) && eventData.param != null) {
            if (EchangesTab.handleInvite(EldaniorLogger.parseSafeInt(eventData.param, -1), ref, store)) {
                refreshEchangesTab(ref, store);
            }
            return;
        }

        // Echange force (admin)
        if ("ech_force".equals(eventData.action) && eventData.param != null) {
            EchangesTab.handleForceOpen(EldaniorLogger.parseSafeInt(eventData.param, -1), ref, store);
            return;
        }

        // Wiki - pagination
        if ("wiki_prev".equals(eventData.action)) {
            if (WikiTab.handlePrev(Players.uuid(ref, store))) { switchTab("wiki", ref, store); }
            return;
        }
        if ("wiki_next".equals(eventData.action)) {
            if (WikiTab.handleNext(Players.uuid(ref, store))) { switchTab("wiki", ref, store); }
            return;
        }

        // Admin actions
        if (eventData.action.startsWith("admin_")) {
            // Admin actions moved to AdminScreen (/es admin)
            return;
        }

        // Runes (onglet Competences, vue Runes actives)
        if (eventData.action.startsWith("rune_")) {
            try {
                com.eldanior.system.gui.tabs.RunesTab.handle(ref, store, eventData.action, lastRawEvent);
            } catch (Exception e) {
                EldaniorLogger.error("[Runes] menu", e);
            }
            refreshCompetencesTab(ref, store);
            return;
        }

        // Onglet Classes : liste des competences, Associer / Retirer
        if ("skill_row".equals(eventData.action) && eventData.param != null) {
            try { CompetencesTab.clickRow(ref, store, eventData.param); }               // clic = associer (2026-12-02)
            catch (Exception e) { EldaniorLogger.error("[Classes] clic sur une competence", e); }
            refreshCompetencesTab(ref, store);
            return;
        }
        if ("skill_row_rm".equals(eventData.action) && eventData.param != null) {
            try { CompetencesTab.rightClickRow(ref, store, eventData.param); }          // clic droit = retirer
            catch (Exception e) { EldaniorLogger.error("[Classes] clic droit sur une competence", e); }
            refreshCompetencesTab(ref, store);
            return;
        }
        // Survol : fiche de la competence en fenetre flottante par-dessus l'arbre (l'arbre reste visible, v3 2026-12-03)
        if ("skill_hover".equals(eventData.action) || "skill_slot_hover".equals(eventData.action) || "skill_unhover".equals(eventData.action)) {
            try {
                PlayerLevelData d = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
                if (d == null) return;
                UICommandBuilder up = new UICommandBuilder();
                String key = CompetencesTab.openKey(Players.uuid(ref, store));
                // sortie : la fenetre flottante se ferme un peu apres (passer d'une ligne a l'autre ne la fait pas clignoter)
                if ("skill_unhover".equals(eventData.action)) { hoverLeft(ref, store); return; }
                String hk = eventData.action + ":" + eventData.param;
                if (hoverEnter(hk)) return;                                    // meme element, fenetre encore ouverte
                if ("skill_hover".equals(eventData.action))
                    com.eldanior.system.gui.tabs.ClassesView.hoverSkill(up, ref, store, d, key, CompetencesTab.rowSkill(ref, store, eventData.param), false, false);
                else
                    com.eldanior.system.gui.tabs.ClassesView.hoverSkill(up, ref, store, d, key,
                            com.eldanior.system.gui.tabs.ClassesView.slotSkill(ref, store, d, eventData.param), "A".equals(eventData.param), true);
                sendUpdate(up);
            } catch (Exception e) { EldaniorLogger.error("[Classes] survol", e); }
            return;
        }
        // Arbre de talents (2026-12-02)
        if ("talent_hover".equals(eventData.action) || "talent_unhover".equals(eventData.action)) {
            PlayerLevelData d = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
            if (d == null) return;
            UICommandBuilder up = new UICommandBuilder();
            int[] bk = talentParam(eventData.param);
            if (!"talent_hover".equals(eventData.action) || bk == null) { hoverLeft(ref, store); return; }
            if (hoverEnter("talent:" + eventData.param)) return;
            com.eldanior.system.gui.tabs.TalentsView.hover(up, d, bk[0], bk[1]);
            sendUpdate(up);
            return;
        }
        int[] learnAt = "talent_learn".equals(eventData.action) ? talentParam(eventData.param) : null;
        if (learnAt != null) {
            String err = null;
            // paliers ouverts avant le clic : un palier qui s'ouvre recoit un eclair dore (v5, 2026-12-08)
            int openBefore = com.eldanior.system.gui.tabs.TalentsView.openTiers(
                    store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType()));
            try { err = com.eldanior.system.gui.tabs.TalentsView.learn(ref, store, learnAt[0], learnAt[1]); }
            catch (Exception e) { EldaniorLogger.error("[Classes] talent", e); }
            if (err != null) {
                PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
                if (pr != null) pr.sendMessage(com.hypixel.hytale.server.core.Message.raw(err));
            }
            // onglet rafraichi ET fiche du talent clique dans le MEME envoi (sinon la fenetre se ferme puis se rouvre)
            UICommandBuilder up = new UICommandBuilder();
            CompetencesTab.populate(up, ref, store);
            PlayerLevelData d = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
            if (d != null) {
                com.eldanior.system.gui.tabs.TalentsView.flashIfOpened(up, d, openBefore);
                com.eldanior.system.gui.tabs.TalentsView.hover(up, d, learnAt[0], learnAt[1]);
                hoverEnter("talent:" + eventData.param);
            }
            sendUpdate(up);
            return;
        }
        if ("talent_open".equals(eventData.action) || "talent_close".equals(eventData.action)) {
            boolean open = "talent_open".equals(eventData.action);
            synchronized (this) { hoverShown = null; }
            UICommandBuilder up = new UICommandBuilder();
            if (open) {                                                      // arbre a jour avant de l'afficher
                PlayerLevelData d = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
                if (d != null) com.eldanior.system.gui.tabs.TalentsView.fill(up, d,
                        com.eldanior.system.classes.ClassManager.get(d.getPlayerClassId()));
            }
            com.eldanior.system.gui.tabs.TalentsView.show(up, open);
            sendUpdate(up);
            return;
        }
        if ("talent_reset".equals(eventData.action)) {
            try { com.eldanior.system.gui.tabs.TalentsView.reset(ref, store); }
            catch (Exception e) { EldaniorLogger.error("[Classes] reinitialisation des talents", e); }
            refreshCompetencesTab(ref, store);
            return;
        }
        if ("skill_assign".equals(eventData.action) || "skill_unassign".equals(eventData.action)) {
            try {
                if ("skill_assign".equals(eventData.action)) CompetencesTab.assign(ref, store);
                else CompetencesTab.unassign(ref, store);
            } catch (Exception e) {
                EldaniorLogger.error("[Classes] association d'une competence", e);
            }
            refreshCompetencesTab(ref, store);
            return;
        }
        // Onglet Classes : choix d'un emplacement (A / E / R / T / P)
        if ("skill_key".equals(eventData.action) && eventData.param != null) {
            CompetencesTab.selectKey(Players.uuid(ref, store), eventData.param);
            refreshCompetencesTab(ref, store);
            return;
        }
        // Skill tab switch (passive / active)
        if ("skill_tab_passive".equals(eventData.action)) {
            CompetencesTab.switchToPassives(Players.uuid(ref, store));
            refreshCompetencesTab(ref, store);
            return;
        }
        if ("skill_tab_active".equals(eventData.action)) {
            CompetencesTab.switchToActives(Players.uuid(ref, store));
            refreshCompetencesTab(ref, store);
            return;
        }
        // Filtre par theme de l'onglet Competences
        if ("skill_filter".equals(eventData.action) && eventData.param != null) {
            CompetencesTab.setFilter(Players.uuid(ref, store), eventData.param);
            refreshCompetencesTab(ref, store);
            return;
        }
        // Oublier un passif appris (deux clics)
        if ("skill_forget".equals(eventData.action) && eventData.param != null) {
            if (CompetencesTab.handleForget(eventData.param, ref, store)) {
                refreshCompetencesTab(ref, store);
            }
            return;
        }

        // Liste des membres : choix d'une carte
        if ("guild_member_sel".equals(eventData.action) && eventData.param != null) {
            GuildeTab.handleSelect(Players.uuid(ref, store), eventData.param);
            refreshGuildeTab(ref, store);
            return;
        }

        // Guild open guilds pagination
        if ("guild_open_prev".equals(eventData.action)) {
            GuildeTab.handleOpenPrev(Players.uuid(ref, store));
            refreshGuildeTab(ref, store);
            return;
        }
        if ("guild_open_next".equals(eventData.action)) {
            GuildeTab.handleOpenNext(Players.uuid(ref, store));
            refreshGuildeTab(ref, store);
            return;
        }

        // Actions du Chef sur le membre choisi (Exclure demande une confirmation)
        if ("guild_promote".equals(eventData.action)) {
            if (GuildeTab.handlePromote(ref, store)) refreshGuildeTab(ref, store);
            return;
        }
        if ("guild_demote".equals(eventData.action)) {
            if (GuildeTab.handleDemote(ref, store)) refreshGuildeTab(ref, store);
            return;
        }
        if ("guild_kick".equals(eventData.action)) {
            GuildeTab.askKick(Players.uuid(ref, store), true);
            refreshGuildeTab(ref, store);
            return;
        }
        if ("guild_kick_cancel".equals(eventData.action)) {
            GuildeTab.askKick(Players.uuid(ref, store), false);
            refreshGuildeTab(ref, store);
            return;
        }
        if ("guild_kick_confirm".equals(eventData.action)) {
            GuildeTab.handleKick(ref, store);
            refreshGuildeTab(ref, store);
            return;
        }

        // Guilde actions
        if ("guild_leave".equals(eventData.action)) {
            if (GuildeTab.handleLeave(ref, store)) refreshGuildeTab(ref, store);
            return;
        }
        if ("guild_disband".equals(eventData.action)) {
            if (GuildeTab.handleDisband(ref, store)) refreshGuildeTab(ref, store);
            return;
        }
        if ("guild_toggle_recruitment".equals(eventData.action)) {
            if (GuildeTab.handleToggleRecruitment(ref, store)) refreshGuildeTab(ref, store);
            return;
        }
        if ("guild_join".equals(eventData.action) && eventData.param != null) {
            if (GuildeTab.handleJoinByIndex(eventData.param, ref, store)) refreshGuildeTab(ref, store);
            return;
        }

        // Groupe actions
        if ("grp_create".equals(eventData.action)) {
            if (GroupeTab.handleCreate(ref, store)) refreshGroupeTab(ref, store);
            return;
        }
        if ("grp_leave".equals(eventData.action)) {
            if (GroupeTab.handleLeave(ref, store)) refreshGroupeTab(ref, store);
            return;
        }
        if ("grp_disband".equals(eventData.action)) {
            if (GroupeTab.handleDisband(ref, store)) refreshGroupeTab(ref, store);
            return;
        }
        if ("grp_kick".equals(eventData.action) && eventData.param != null) {
            if (GroupeTab.handleKick(eventData.param, ref, store)) refreshGroupeTab(ref, store);
            return;
        }
        if ("grp_promote".equals(eventData.action) && eventData.param != null) {
            if (GroupeTab.handlePromote(eventData.param, ref, store)) refreshGroupeTab(ref, store);
            return;
        }
        if ("grp_invite".equals(eventData.action) && eventData.param != null) {
            if (GroupeTab.handleInviteByIndex(eventData.param, ref, store)) {
                refreshGroupeTab(ref, store);
            }
            return;
        }

        if ("title_filter".equals(eventData.action) && eventData.param != null) {
            if (TitresTab.handleFilter(eventData.param, ref, store)) refreshTitresTab(ref, store);
            return;
        }
        if ("title_clear".equals(eventData.action)) {
            if (TitresTab.handleClear(ref, store)) refreshTitresTab(ref, store);
            return;
        }
        // Title equip
        if ("title_equip".equals(eventData.action) && eventData.param != null) {
            if (TitresTab.handleEquip(eventData.param, ref, store)) {
                refreshTitresTab(ref, store);
                // Also refresh profil tab sidebar
                refreshProfilTab(ref, store);
            }
        }
    }

    // handleAdminAction moved to AdminScreen.java

    private void refreshFamilleTab(Ref<EntityStore> ref, Store<EntityStore> store) {
        UICommandBuilder update = new UICommandBuilder();
        FamilleTab.populate(update, ref, store);
        this.sendUpdate(update);
    }

    /** Rafraichit la sidebar + le profil dans un UICommandBuilder existant */
    private void appendProfilRefresh(UICommandBuilder update, Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null) return;

        String playerName = getPlayerName(ref, store);

        // Sidebar
        update.set("#SidebarPlayerName.Text", playerName);
        update.set("#SidebarMoney.Text", money(data.getMoney()));
        update.set("#SidebarLevel.Text", "Niveau " + data.getLevel());
        header(update, ref, store, data);

        // Onglets qui dependent du joueur
        if (!steward) tabVisibility(update, ref, store, data);

        // Profil tab
        ProfilTab.populate(update, ref, store, data, playerName);
    }

    private void refreshMarket(Ref<EntityStore> ref, Store<EntityStore> store, MarketView.Market market) {
        UICommandBuilder update = new UICommandBuilder();
        MarketView.populate(update, ref, store, market);
        appendProfilRefresh(update, ref, store);
        this.sendUpdate(update);
    }

    private void refreshCompetencesTab(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (!loaded("Competences")) return;                        // onglet jamais ouvert : rien a redessiner
        synchronized (this) { hoverShown = null; }                 // l'onglet redessine ferme la fenetre de survol
        UICommandBuilder update = new UICommandBuilder();
        CompetencesTab.populate(update, ref, store);
        this.sendUpdate(update);
        // Démarrer/arrêter le timer auto-refresh selon les cooldowns actifs
        if (CompetencesTab.hasCooldownActive()) {
            startCooldownRefresh(ref, store);
        } else {
            stopCooldownRefresh();
        }
    }

    private void startCooldownRefresh(Ref<EntityStore> ref, Store<EntityStore> store) {
        this.cachedRef = ref;
        this.cachedStore = store;
        if (cooldownRefreshTask != null && !cooldownRefreshTask.isCancelled()) return; // déjà actif
        cooldownRefreshTask = EldaniorLogger.SCHEDULER.scheduleAtFixedRate(() -> {
            try {
                // Update léger : uniquement les timers, sans relire le store
                UICommandBuilder update = new UICommandBuilder();
                CompetencesTab.updateCooldownTimers(update, playerRef.getUuid());   // ce joueur seulement (l'ancienne version videait ceux de tous)
                try {
                    this.sendUpdate(update);
                } catch (Exception sendEx) {
                    // Page fermée, arrêter le timer
                    stopCooldownRefresh();
                    return;
                }
                // Auto-stop quand plus de cooldowns
                if (!CompetencesTab.hasCooldownActive()) {
                    stopCooldownRefresh();
                }
            } catch (Exception e) {
                EldaniorLogger.error("CooldownRefresh", e);
                stopCooldownRefresh();
            }
        }, 1, 1, java.util.concurrent.TimeUnit.SECONDS);
    }

    private void stopCooldownRefresh() {
        if (cooldownRefreshTask != null) {
            cooldownRefreshTask.cancel(false);
            cooldownRefreshTask = null;
        }
    }

    private void refreshGuildeTab(Ref<EntityStore> ref, Store<EntityStore> store) {
        UICommandBuilder update = new UICommandBuilder();
        if (loaded("Guilde")) GuildeTab.populate(update, ref, store);
        appendProfilRefresh(update, ref, store);
        this.sendUpdate(update);
    }

    private void refreshGroupeTab(Ref<EntityStore> ref, Store<EntityStore> store) {
        UICommandBuilder update = new UICommandBuilder();
        GroupeTab.populate(update, ref, store);
        this.sendUpdate(update);
    }

    private void refreshTitresTab(Ref<EntityStore> ref, Store<EntityStore> store) {
        UICommandBuilder update = new UICommandBuilder();
        if (loaded("Titres")) TitresTab.populate(update, ref, store);
        appendProfilRefresh(update, ref, store);
        this.sendUpdate(update);
    }

    private void refreshEchangesTab(Ref<EntityStore> ref, Store<EntityStore> store) {
        UICommandBuilder update = new UICommandBuilder();
        EchangesTab.populate(update, ref, store, false);
        this.sendUpdate(update);
    }

    /** Ouvrir le menu directement sur la poche (clic droit avec l'objet). */
    private boolean pocheOnOpen;

    public SystemScreen openOnPoche() {
        this.pocheOnOpen = true;
        return this;
    }

    /** Cour de l'Observateur (panneau #TabObservateur) : etat du panneau, un par menu ouvert. */
    private com.eldanior.system.classes.observateur.ObservateurCourTab cour;
    /** Ouvrir le menu directement sur la Cour (Sans Visage « Ma charge », /es observateur menu). */
    private boolean observateurOnOpen;

    private com.eldanior.system.classes.observateur.ObservateurCourTab cour() {
        if (cour == null) cour = new com.eldanior.system.classes.observateur.ObservateurCourTab(playerRef);
        return cour;
    }

    public SystemScreen openOnObservateur() {
        this.observateurOnOpen = true;
        return this;
    }

    /** Ouvrir le menu directement sur l'onglet Familier (touche d'interaction sur son oeuf, 2026-12-07). */
    private boolean familierOnOpen;
    /** Onglet Familier affiche : la boucle startLive le rafraichit. */
    private boolean familierShown;

    public SystemScreen openOnFamilier() {
        this.familierOnOpen = true;
        return this;
    }

    private void showFamilier(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        stopCooldownRefresh();
        for (String tab : TAB_IDS) ui.set("#Tab" + tab + ".Visible", "Familier".equals(tab));
        ui.set("#TabPoche.Visible", false);
        ui.set("#TabNotifs.Visible", false);
        markTab(ui, "Familier");
        familierShown = true;
        com.eldanior.system.familiers.FamilierTab.reset(playerRef);
        com.eldanior.system.familiers.FamilierTab.populate(ui, ref, store);
    }

    /*
     * Panneau de la Cour a la place de celui de l'onglet ouvert (2026-11-19). Bouton allume s'il est affiche (souverain, admin) ;
     * l'Observateur, sans bouton, y arrive par Sans Visage ou la commande.
     */
    /**
     * Barre du haut (2026-11-30) : pieces portees (#TbIcon* / #Tb*), compte en banque (#TopMoney), pastille de la cloche
     * (nombre de choses a traiter, NotificationsTab).
     */
    private void header(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data) {
        ui.set("#TopMoney.Text", com.eldanior.system.hud.Coins.group(data.getMoney()));   // icone de banque devant (2026-12-03)
        ui.set("#TbEclats.Text", com.eldanior.system.hud.Coins.group(com.eldanior.system.shop.Eclats.balance(playerRef)));   // monnaie de la Boutique
        var player = store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
        if (player != null) {
            long[] coins = com.eldanior.system.hud.Coins.carried(player);
            for (int i = 0; i < coins.length; i++) {
                ui.set("#TbIcon" + com.eldanior.system.hud.Coins.KEYS[i] + ".ItemId", com.eldanior.system.hud.Coins.IDS[i]);
                ui.set("#Tb" + com.eldanior.system.hud.Coins.KEYS[i] + ".Text", com.eldanior.system.hud.Coins.group(coins[i]));
            }
        }
        int n = com.eldanior.system.gui.tabs.NotificationsTab.count(playerRef.getUuid(), data);
        ui.set("#NavNotifsBadge.Visible", n > 0);
        ui.set("#NavNotifsCount.Text", n > 9 ? "9+" : String.valueOf(n));
        int asks = com.eldanior.system.social.Amis.requestsTo(playerRef.getUuid()).size();
        ui.set("#NavAmisBadge.Visible", asks > 0);                              // demandes d'ami recues
        ui.set("#NavAmisCount.Text", asks > 9 ? "9+" : String.valueOf(asks));
    }

    /** Panneau des notifications (cloche) a la place de celui de l'onglet ouvert, comme la poche. */
    private void showNotifs(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        stopCooldownRefresh();
        for (String tab : TAB_IDS) {
            ui.set("#Tab" + tab + ".Visible", false);
            ui.set("#TabOn" + tab + ".Visible", false);
            ui.set("#TabLbl" + tab + ".Style.TextColor", TAB_LBL_OFF);
        }
        ui.set("#TabPoche.Visible", false);
        ui.set("#TabNotifs.Visible", true);
        familierShown = false;
        sidebar(ui, true);
        previews(ui, "Notifs");                                            // apercus de l'onglet quitte retires
        ui.set("#NavTitresOn.Visible", false);
        ui.set("#NavAmisOn.Visible", false);
        ui.set("#NavBoutiqueOn.Visible", false);
        ui.set("#NavNotifsOn.Visible", true);
        ui.set("#NavWikiOn.Visible", false);
        ui.set("#ContentTitle.Text", "Notifications");
        ui.set("#ContentSubtitle.Text", "Invitations, défis, points à répartir et prêt de la banque");
        com.eldanior.system.gui.tabs.NotificationsTab.populate(ui, ref, store);
        PlayerLevelData d = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (d != null) header(ui, ref, store, d);
    }

    private boolean showObservateur(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data) {
        if (!com.eldanior.system.classes.observateur.ObservateurCourTab.allowed(playerRef, data)) return false;
        stopCooldownRefresh();
        for (String tab : TAB_IDS) ui.set("#Tab" + tab + ".Visible", "Observateur".equals(tab));
        ui.set("#TabPoche.Visible", false);
        ui.set("#TabNotifs.Visible", false);
        markTab(ui, "Observateur");
        familierShown = false;
        cour().populate(ui, ref, store);
        return true;
    }

    /**
     * Panneau de la poche (2026-11-16) a la place de celui de l'onglet ouvert, sans quitter le menu : tous les onglets caches,
     * aucun bouton de categorie allume.
     */
    private void showPoche(UICommandBuilder ui, Ref<EntityStore> ref, Store<EntityStore> store) {
        stopCooldownRefresh();
        for (String tab : TAB_IDS) {
            ui.set("#Tab" + tab + ".Visible", false);
            ui.set("#TabOn" + tab + ".Visible", false);
            ui.set("#TabLbl" + tab + ".Style.TextColor", TAB_LBL_OFF);
        }
        ui.set("#TabPoche.Visible", true);
        familierShown = false;
        sidebar(ui, true);
        previews(ui, "Poche");                                             // apercus de l'onglet quitte retires
        ui.set("#TabNotifs.Visible", false);
        ui.set("#NavTitresOn.Visible", false);
        ui.set("#NavAmisOn.Visible", false);
        ui.set("#NavBoutiqueOn.Visible", false);
        ui.set("#NavNotifsOn.Visible", false);
        ui.set("#NavWikiOn.Visible", false);
        ui.set("#ContentTitle.Text", "Poche dimensionnelle");
        ui.set("#ContentSubtitle.Text", "Quatre rangées qui ne se perdent jamais");
        com.eldanior.system.poche.PocheTab.populate(ui, ref, store);
        com.eldanior.system.poche.PocheTab.slot(ui, store.getComponent(ref, PlayerRef.getComponentType()));
    }

    private void switchTab(String tabName, Ref<EntityStore> ref, Store<EntityStore> store) {
        // Arrêter le refresh cooldown si on quitte l'onglet compétences
        if (!"competences".equals(tabName)) {
            stopCooldownRefresh();
        }

        boolean known = false;                                           // onglets retires le 2026-11-12 : ignorer
        for (String tab : TAB_IDS) known |= tab.equalsIgnoreCase(tabName);
        if (!known) return;
        familierShown = "familier".equals(tabName);

        if ("observateur".equals(tabName)) {                             // Cour de l'Observateur (2026-11-19)
            UICommandBuilder u = new UICommandBuilder();
            if (showObservateur(u, ref, store, store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType()))) sendUpdate(u);
            return;
        }

        UICommandBuilder update = new UICommandBuilder();
        String lazyId = tabName.substring(0, 1).toUpperCase() + tabName.substring(1).toLowerCase();
        UIEventBuilder lazyEvents = new UIEventBuilder();
        boolean added = ensureLoaded(update, lazyEvents, lazyId);       // onglet lourd : ajoute a la premiere ouverture

        // Hide all tabs
        for (String tab : TAB_IDS) {
            update.set("#Tab" + tab + ".Visible", false);
        }
        update.set("#TabPoche.Visible", false);                          // panneau de la poche (2026-11-16)
        update.set("#TabNotifs.Visible", false);                         // notifications (2026-11-30)
        update.set("#TlModal.Visible", false);                           // arbre de talents plein ecran (v4, 2026-12-07)

        // Show target tab (find matching TAB_ID case-insensitive)
        String targetId = tabName.substring(0, 1).toUpperCase() + tabName.substring(1);
        for (String tab : TAB_IDS) {
            if (tab.equalsIgnoreCase(tabName)) { targetId = tab; break; }
        }
        update.set("#Tab" + targetId + ".Visible", true);
        markTab(update, targetId);

        // Refresh tab data
        if ("apercu".equals(tabName)) com.eldanior.system.gui.tabs.ApercuTab.populate(update, ref, store);
        if ("blackmarket".equals(tabName)) {
            MarketView.populate(update, ref, store, MarketView.Market.BLACK);
        }
        if ("shop".equals(tabName)) {
            MarketView.populate(update, ref, store, MarketView.Market.SHOP);
        }
        // admin tab removed — /es admin
        if ("competences".equals(tabName)) {
            CompetencesTab.populate(update, ref, store);
            if (CompetencesTab.hasCooldownActive()) {
                // Defer le start pour après l'envoi de l'update
                this.cachedRef = ref;
                this.cachedStore = store;
                EldaniorLogger.SCHEDULER.schedule(() -> startCooldownRefresh(ref, store), 500, java.util.concurrent.TimeUnit.MILLISECONDS);
            }
        }
        if ("quetes".equals(tabName)) {
            com.eldanior.system.gui.tabs.QuetesEnCoursTab.populate(update, ref, store);
        }
        if ("guilde".equals(tabName)) {
            GuildeTab.populate(update, ref, store);
        }
        if ("famille".equals(tabName)) {
            FamilleTab.populate(update, ref, store);
        }
        if ("groupe".equals(tabName)) {
            GroupeTab.populate(update, ref, store);
        }
        if ("familier".equals(tabName)) {
            com.eldanior.system.familiers.FamilierTab.reset(playerRef);
            com.eldanior.system.familiers.FamilierTab.populate(update, ref, store);
        }
        if ("boutique".equals(tabName)) {
            com.eldanior.system.gui.tabs.BoutiqueTab.resetModal(ref, store);   // recharge fermee en revenant sur l'onglet
            com.eldanior.system.gui.tabs.BoutiqueTab.populate(update, ref, store);
        }
        if ("amis".equals(tabName)) {
            com.eldanior.system.social.AmisTab.populate(update, ref, store);
        }
        if ("titres".equals(tabName)) {
            TitresTab.populate(update, ref, store);
        }
        if ("wiki".equals(tabName)) {
            WikiTab.populate(update, ref, store);
        }
        if ("cartemonde".equals(tabName)) {
            com.eldanior.system.gui.tabs.CarteTab.populate(update, ref, store, playerRef);
        }
        if ("echanges".equals(tabName)) {
            com.hypixel.hytale.server.core.entity.entities.Player pc = store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());
            boolean adm = pc != null && Players.can(pc, EldaniorLogger.ADMIN_PERMISSION);
            EchangesTab.populate(update, ref, store, adm);
        }
        if ("profil".equals(tabName)) {
            ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
            PlayerLevelData data = store.getComponent(ref, type);
            if (data != null) {
                String playerName = getPlayerName(ref, store);
                ProfilTab.populate(update, ref, store, data, playerName);
            }
        }

        com.eldanior.system.gui.UiFx.play(update, "#FxTab", com.eldanior.system.gui.UiFx.FADE_SOFT);   // fondu (2026-12-07)
        if (added) sendUpdate(update, lazyEvents, false);              // contenu + liaisons de l'onglet ajoutes ensemble
        else this.sendUpdate(update);
        clearFxLater(store);
    }

    /** Retire le voile du fondu une fois joue (il ne doit jamais rester sur le contenu). */
    private void clearFxLater(Store<EntityStore> store) {
        var world = store.getExternalData().getWorld();
        if (world == null) return;
        EldaniorLogger.SCHEDULER.schedule(() -> world.execute(() -> {
            try {
                Ref<EntityStore> r = playerRef.getReference();
                var p = r != null && r.isValid() ? store.getComponent(r, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType()) : null;
                if (p == null || p.getPageManager().getCustomPage() != this) return;
                UICommandBuilder u = new UICommandBuilder();
                com.eldanior.system.gui.UiFx.stop(u, "#FxTab");
                sendUpdate(u);
            } catch (Exception ignored) { }
        }), 700, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    private void refreshProfilTab(Ref<EntityStore> ref, Store<EntityStore> store) {
        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(ref, type);
        if (data == null) return;

        UICommandBuilder update = new UICommandBuilder();
        String playerName = getPlayerName(ref, store);
        ProfilTab.populate(update, ref, store, data, playerName);

        // Update sidebar too
        update.set("#SidebarMoney.Text", money(data.getMoney()));
        header(update, ref, store, data);

        this.sendUpdate(update);
    }

    private String getPlayerName(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef info = store.getComponent(ref, PlayerRef.getComponentType());
        return info != null ? info.getUsername() : "Inconnu";
    }

    // deleteDataFile, cyclePrice, cycleRentPrice moved to AdminScreen.java

    public static class SystemEventData {
        public static final BuilderCodec<SystemEventData> CODEC = BuilderCodec.builder(SystemEventData.class, SystemEventData::new)
                .append(new KeyedCodec<>("Action", Codec.STRING), (d, v) -> d.action = v, d -> d.action).add()
                .append(new KeyedCodec<>("Param", Codec.STRING), (d, v) -> d.param = v, d -> d.param).add()
                .append(new KeyedCodec<>("InputText", Codec.STRING), (d, v) -> d.inputText = v, d -> d.inputText).add()
                .append(new KeyedCodec<>(com.eldanior.system.classes.observateur.ObservateurCourTab.ALIAS_KEY, Codec.STRING), (d, v) -> d.ocAlias = v, d -> d.ocAlias).add()
                .append(new KeyedCodec<>(com.eldanior.system.gui.tabs.BoutiqueTab.SEARCH_KEY, Codec.STRING), (d, v) -> d.stSearch = v, d -> d.stSearch).add()
                .build();
        public String action;
        public String param;
        public String inputText;
        /** Nom d'emprunt saisi dans la Cour de l'Observateur. */
        public String ocAlias;
        /** Recherche de la Boutique (#StSearch, 2026-12-03). */
        public String stSearch;
    }
}