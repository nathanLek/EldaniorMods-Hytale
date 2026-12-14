package com.eldanior.system.accueil;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Fenetre du Guide (PNJ Tutoriel, 2026-12-03) sur la fenetre a cartes d'Eldanior (CardsPage) : tout ce qu'un nouveau joueur
 * doit savoir, en 4 etapes libres — Le royaume (le monde du serveur, ex-1re etape de l'accueil), Les gestes (touches et menus),
 * Progresser (niveaux, competences, passifs, mort), Premiers pas (habitants, quetes, banque, failles).
 * Refermable ; on y revient quand on veut en reparlant au Guide (touche F).
 */
public class TutorialPage extends CardsPage {

    static final String[] STEP_NAMES = {"Le royaume", "Les gestes", "Progresser", "Premiers pas"};
    private static final String[] STEP_TINT = {"Or", "Bleu", "Vert", "Cyan"};

    private final String guide;
    private int step = 0, reached = 0;

    /** guide : nom affiche du PNJ (« Aldric - Guide »), repris dans le bandeau. */
    public TutorialPage(@Nonnull PlayerRef playerRef, String guide) {
        super(playerRef, CustomPageLifetime.CanDismiss);
        this.guide = guide;
    }

    // ==================== CONTENU ====================

    private static Card info(String key, String art, String title, String mark, String heading, String tagline, String story,
                             String... notes) {
        return new Card(key, art, title).text(mark, "Bienvenue  ·  le monde d'Eldanior", heading, tagline, story).notes(notes);
    }

    static final List<Card> WELCOME = List.of(
            info("royaume", "Royaume", "Le Royaume", "I", "Bienvenue à Eldanior", "Un royaume, un empire, mille destins.",
                    "Eldanior est un serveur de rôle et d'aventure. Vous gagnez des niveaux en combattant, vous apprenez des runes, "
                            + "vous rejoignez une guilde ou une maison noble, et vous vous taillez une place dans le royaume.",
                    "Le Roi règne sur le Royaume d'Eldanior ; ses nobles gouvernent villes et domaines.",
                    "Les villes ont leurs lois : couvre-feu, frontières, bannis.",
                    "Les PNJ proposent quêtes, boutiques, banque et enseignements."),
            info("luo", "Dojo", "L'Empire Luo", "II", "L'Empire Luo", "La voie du sabre, à l'est.",
                    "Au-delà des frontières du royaume s'étend l'Empire Luo et ses clans. Ses guerriers suivent la voie martiale : "
                            + "katanas, dojos, maîtres et techniques secrètes transmises de génération en génération.",
                    "Les Sensei mettent les disciples à l'épreuve au Bokken.",
                    "Le Rouleau de la voie martiale ouvre ses propres classes.",
                    "Il faut un laissez-passer pour circuler librement dans l'empire."),
            info("runes", "Runes", "Runes et magie", "III", "La magie des runes", "Vos sorts, vos armes secrètes.",
                    "Les runes sont vos compétences actives : boules de feu, ruées, voiles de fumée, invocations… "
                            + "Chaque classe a les siennes, et bien d'autres attendent d'être découvertes.",
                    "Une rune s'apprend en lisant son manuel de magie.",
                    "Douze écoles, de la rune Commune à la Divine.",
                    "Les manuels de votre classe vous sont remis d'office."),
            info("failles", "Faille", "Failles et donjons", "IV", "Failles et donjons", "Le danger paie.",
                    "Des failles s'ouvrent sur des donjons peuplés de monstres. Plus le rang est haut, plus le butin est rare. "
                            + "Des boss mondiaux menacent parfois tout le royaume.",
                    "Failles classées par rang, à explorer seul ou en groupe.",
                    "Coffres au trésor, butins de monstres, monstres étoilés.",
                    "Boss de donjon et boss mondiaux pour les plus braves."),
            info("guildes", "Guildes", "Guildes et noblesse", "V", "Guildes et noblesse", "On ne règne jamais seul.",
                    "Rejoignez une guilde pour ses quêtes et ses classements, servez une maison noble, gravissez les rangs de "
                            + "l'Église ou de la noblesse jusqu'à gouverner un domaine.",
                    "Guildes : quêtes, missions et classement des guildes.",
                    "Maisons nobles : Marquis, Comtes, Ducs… et le Roi.",
                    "Titres et rangs renforcent vos caractéristiques."),
            info("commerce", "Banque", "Commerce et banque", "VI", "Commerce et banque", "L'or fait tourner le royaume.",
                    "Gardez votre or à la banque, achetez et vendez aux boutiques des PNJ, louez ou achetez une maison, "
                            + "échangez avec les autres joueurs.",
                    "La banque garde votre or et prête aux plus audacieux.",
                    "Boutiques, marché noir, ventes entre joueurs.",
                    "Propriétés et parcelles à acheter ou à louer."));

    /** Etape « Les gestes » (ex-« Commandes ») : depuis le 2026-12-03 plus aucune commande obligatoire pour un joueur. */
    private static Card command(String key, String art, String mark, String title, String heading, String tagline, String story, String... notes) {
        return new Card(key, art, title).text(mark, "À retenir  ·  touches et menus", heading, tagline, story).notes(notes);
    }

    static final List<Card> COMMANDS = List.of(
            command("system", "Grimoire", "I", "Le menu", "Le menu d'Eldanior", "La touche d'inventaire.",
                    "Appuyez sur la touche d'inventaire : le menu d'Eldanior s'ouvre à la place de l'inventaire. Tout y est "
                            + "rassemblé, à toute heure. Aucune commande à taper.",
                    "Aperçu : équipement, sac, caractéristiques, points à répartir.",
                    "Classes : compétences A / E / R / T, passifs, talents.",
                    "Quêtes, groupe, guilde, famille, titres, marché.",
                    "La cloche en haut : invitations, défis et demandes à accepter."),
            command("social", "Arene", "F", "Les autres joueurs", "Jouer ensemble", "Regardez un joueur, touche F.",
                    "Approchez-vous d'un joueur, regardez-le et appuyez sur F : un petit menu s'ouvre à côté du viseur.",
                    "Échanger des objets, l'ajouter en ami.",
                    "Le défier en duel, l'inviter dans votre groupe.",
                    "L'inviter dans votre guilde ou votre famille.",
                    "Ses réponses et les vôtres passent par la cloche du menu."),
            command("commerce", "Rumeurs", "$", "Commerce et ville", "Commerce et ville", "Échanger, vendre, s'installer.",
                    "L'or se garde à la banque ; les boutiques des PNJ achètent et vendent.",
                    "Banquier : dépôt, retrait, change et prêts.",
                    "Marché du menu : acheter et vendre entre joueurs.",
                    "Affiches de propriété : acheter ou louer une maison.",
                    "Maître de guilde : fonder ou rejoindre une guilde."));


    private static Card lesson(String key, String art, String mark, String kicker, String title, String heading, String tagline,
                               String story, String... notes) {
        return new Card(key, art, title).text(mark, kicker, heading, tagline, story).notes(notes);
    }

    static final List<Card> PROGRESS = List.of(
            lesson("niveaux", "Arene", "I", "Progresser  ·  niveaux", "Niveaux", "Niveaux et caractéristiques",
                    "Chaque victoire vous rend plus fort.",
                    "Monstres vaincus et quêtes rendues donnent de l'expérience. À chaque niveau, vous gagnez des points à "
                            + "répartir dans vos caractéristiques, depuis l'onglet Aperçu du menu.",
                    "Force, Vitalité, Intellect, Endurance, Agilité, Chance.",
                    "Les bonus de votre classe s'ajoutent à vos points.",
                    "Un point de talent tous les 10 niveaux, à placer dans l'onglet Classes."),
            lesson("competences", "Grimoire", "II", "Progresser  ·  compétences", "Compétences", "Compétences A / E / R / T",
                    "Vos runes, au bout des doigts.",
                    "Vos compétences actives se lancent avec les touches A, E, R et T, quelle que soit l'arme en main. "
                            + "Choisissez lesquelles placer sur chaque touche dans l'onglet Classes du menu.",
                    "Une rune s'apprend en lisant son manuel de magie.",
                    "Chaque compétence a son temps de recharge, visible sur la barre du bas.",
                    "Votre classe vous donne déjà ses premiers manuels."),
            lesson("passifs", "Runes", "III", "Progresser  ·  passifs", "Passifs", "Passifs et talents",
                    "Ce qui agit sans que vous y pensiez.",
                    "Les passifs se déclenchent seuls, en attaquant ou en encaissant. Ils montent en rang avec le temps. "
                            + "L'arbre de talents de votre classe les renforce encore.",
                    "Une notification en bas à droite signale chaque passif déclenché.",
                    "Fiches des passifs : onglet Classes, vue des passifs.",
                    "L'Agilité nourrit l'esquive automatique."),
            lesson("mort", "Aube", "IV", "Progresser  ·  prudence", "La mort", "Si vous tombez",
                    "Le royaume ne pardonne pas tout.",
                    "À votre mort, vos objets perdus restent dans votre corps, là où vous êtes tombé. Revenez le fouiller "
                            + "vite : n'importe qui peut le faire, et il disparaît au bout de 30 minutes.",
                    "Avant une expédition risquée, laissez vos objets précieux au coffre.",
                    "Les failles ont leurs propres règles : renseignez-vous avant d'y entrer.",
                    "En groupe, on se relève plus facilement."));

    static final List<Card> FIRST_STEPS = List.of(
            lesson("habitants", "Rumeurs", "I", "Premiers pas  ·  la ville", "Les habitants", "Parlez aux habitants",
                    "Touche F, et le monde s'ouvre.",
                    "Approchez-vous d'un habitant et appuyez sur F : boutiques, enseignements, rumeurs, parfois une quête. "
                            + "Chaque métier a son commerçant.",
                    "Le Maître de guilde rachète les butins de monstres à bon prix.",
                    "Il fonde et accueille aussi les guildes.",
                    "Le Banquier garde votre or, change vos pièces et prête."),
            lesson("quetes", "Royaume", "II", "Premiers pas  ·  quêtes", "Les quêtes", "Votre première quête",
                    "Une quête à la fois, mais bien faite.",
                    "Le tableau des quêtes de la ville propose des quêtes en chapitres, avec leurs récompenses. Vous en suivez "
                            + "une à la fois ; elle s'affiche à droite de l'écran.",
                    "Tableau des quêtes, des primes, des classements et des duels.",
                    "Les PNJ ont aussi leurs propres quêtes.",
                    "Une flèche sous la boussole montre où aller."),
            lesson("commerce", "Banque", "III", "Premiers pas  ·  l'or", "L'or", "Gagner sa vie",
                    "Chasser, vendre, recommencer.",
                    "Vendez vos butins de monstres aux commerçants, achetez de meilleures armes, déposez le reste à la banque. "
                            + "Le Marché du menu permet d'échanger avec les autres joueurs.",
                    "1 000 or vous ont été remis à l'arrivée.",
                    "La fabrication se fait aux établis : pas de fabrication rapide.",
                    "Une maison s'achète ou se loue sur les affiches de propriété."),
            lesson("failles", "Faille", "IV", "Premiers pas  ·  l'aventure", "Les failles", "Votre première faille",
                    "Le danger paie.",
                    "Les failles mènent à des donjons classés par rang. Commencez par les plus faibles, de préférence en "
                            + "groupe, et gardez un œil sur les coffres au trésor.",
                    "Formez un groupe : regardez un joueur et appuyez sur F.",
                    "Plus le rang est haut, plus le butin est rare.",
                    "Revenez me voir quand vous voulez : je répète volontiers."));

    @Override
    protected List<Card> cards() {
        return switch (step) {
            case 0 -> WELCOME;
            case 1 -> COMMANDS;
            case 2 -> PROGRESS;
            default -> FIRST_STEPS;
        };
    }

    // ==================== ETAPES ====================

    @Override protected int step() { return step; }
    @Override protected String stepName(int k) { return STEP_NAMES[k]; }
    @Override protected boolean stepReachable(int k) { return true; }
    @Override protected boolean stepDone(int k) { return k < reached && k != step; }
    @Override protected String tint() { return STEP_TINT[step]; }
    @Override protected String brandSub() {
        return (guide != null ? guide : "Le Guide") + "  ·  tout ce qu'un voyageur doit savoir";
    }

    @Override protected void onStep(int k) { go(k); }

    private void go(int k) {
        step = k;
        reached = Math.max(reached, k);
        resetFocus();
    }

    // ==================== BOUTONS ====================

    @Override
    protected String mainLabel(Card c) { return step < STEP_NAMES.length - 1 ? "Étape suivante" : "Merci, Guide !"; }

    @Override protected String backLabel() { return step > 0 ? "Retour" : null; }

    @Override
    protected String defaultHint() {
        return switch (step) {
            case 0 -> "Cliquez sur une carte pour la lire ; les flèches montrent les suivantes.";
            case 1 -> "Retenez surtout la touche d'inventaire : tout le reste se trouve dans le menu.";
            case 2 -> "Tout ce qui fait grandir votre personnage se règle dans l'onglet Classes du menu.";
            default -> "Vous pouvez revenir me parler à tout moment (touche F).";
        };
    }

    @Override
    protected boolean onBack(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (step > 0) go(step - 1);
        return false;
    }

    @Override
    protected boolean onMain(Ref<EntityStore> ref, Store<EntityStore> store, Card c) {
        if (step < STEP_NAMES.length - 1) {
            go(step + 1);
            return false;
        }
        close();
        return true;
    }
}
