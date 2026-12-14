package com.eldanior.system.accueil;

import com.eldanior.system.classes.ClassManager;
import com.eldanior.system.classes.models.ClassModel;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * Fenetre de classe de l'accueil (2026-11-25 ; reduite le 2026-12-03), sur la fenetre a cartes d'Eldanior (CardsPage). Elle
 * s'ouvre a la fin du film des runes (IntroPage), devant la statue des classes : 2 etapes — Classe (5 classes de base,
 * passifs, runes, kit), Arrivee. La presentation du serveur et des gestes est passee au Guide (PNJ Tutoriel, TutorialPage).
 * Pas de race : tout le monde est humain. Elle ne se ferme pas (CantClose) : on en sort par « Commencer l'aventure »
 * (Welcome.finish). Apercu admin (/es accueil) : refermable, rien n'est applique.
 */
public class WelcomePage extends CardsPage {

    static final String[] STEP_NAMES = {"Classe", "Arrivée"};
    private static final String[] STEP_TINT = {"Violet", "Or"};
    private static final int CLASS = 0, ARRIVAL = 1;

    private final boolean preview;
    private int step = CLASS, reached = CLASS;
    private String classId;

    public WelcomePage(@Nonnull PlayerRef playerRef, boolean preview) {
        super(playerRef, preview ? CustomPageLifetime.CanDismiss : CustomPageLifetime.CantClose);
        this.preview = preview;
    }

    // ==================== CONTENU ====================

    private static List<Card> classCards() {
        List<Card> out = new ArrayList<>();
        for (String id : Welcome.BASE_CLASSES) {
            Card c = ClassCards.of(id, true);
            if (c != null) { c.kicker = "Classe de départ  ·  " + c.kicker; out.add(c); }
        }
        return out;
    }

    /** Derniere etape : la classe choisie, son kit, et ce qui attend le joueur. */
    private List<Card> arrivalCards() {
        ClassModel m = classId != null ? ClassManager.get(classId) : null;
        if (m == null) return List.of();
        Card hero = ClassCards.of(m, true);
        String where = Intro.hasPoint()
                ? "Vous restez ici, devant la statue des classes, avec votre kit et 1 000 or. Le Guide, juste à côté, vous "
                  + "présentera le royaume : parlez-lui avant de partir à l'aventure."
                : "Vous allez apparaître au point de départ du monde avec votre kit et 1 000 or. Cherchez le Guide : il vous "
                  + "présentera le royaume, ses habitants et leurs quêtes.";
        hero.text(hero.mark, "Arrivée  ·  prêt à partir", "Prêt à partir", "Humain, " + m.getDisplayName().toLowerCase() + ".", where);
        hero.notes("Niveau 1 : chaque niveau donne des points à répartir dans votre profil.",
                "Les manuels de vos runes de classe arrivent dans votre sac.",
                "Le Guide (touche F) explique tout le reste : menus, combat, premiers pas.",
                "La touche d'inventaire ouvre le menu à tout moment.");
        hero.passives = List.of();
        hero.runes = List.of();
        Card world = new Card("arr-world", "Royaume", "Eldanior");
        world.text("E", hero.kicker, hero.heading, hero.tagline, hero.story);
        world.notes = hero.notes;
        world.kit = hero.kit;
        world.stats = hero.stats;
        return List.of(hero, world);
    }

    @Override
    protected List<Card> cards() {
        return step == CLASS ? classCards() : arrivalCards();
    }

    // ==================== ETAPES ====================

    @Override protected int step() { return step; }
    @Override protected int stepCount() { return STEP_NAMES.length; }
    @Override protected String stepName(int k) { return k < STEP_NAMES.length ? STEP_NAMES[k] : ""; }
    @Override protected boolean stepReachable(int k) { return k <= reached; }
    @Override protected boolean stepDone(int k) { return k < reached || (k == CLASS && classId != null); }
    @Override protected String tint() { return STEP_TINT[step]; }
    @Override protected boolean chosen(Card c) { return step == CLASS && c.key.equals(classId); }
    @Override protected String brandSub() {
        return preview ? "Aperçu de l'accueil  ·  admin" : "Choisissez votre voie  ·  Royaume d'Eldanior et Empire Luo";
    }

    @Override protected void onStep(int k) { go(k); }

    private void go(int k) {
        step = k;
        reached = Math.max(reached, k);
        resetFocus();
    }

    // ==================== BOUTONS ====================

    @Override
    protected String mainLabel(Card c) {
        return step == CLASS ? "Choisir : " + c.title : "Commencer l'aventure";
    }

    @Override protected String backLabel() { return step > CLASS ? "Retour" : null; }

    @Override
    protected String defaultHint() {
        if (step == CLASS)
            return classId != null ? "Classe choisie : " + ClassManager.get(classId).getDisplayName() + ". Vous pouvez encore changer d'avis."
                    : "Les runes vous ont mené à la statue des classes. Survolez le kit pour voir chaque objet, puis « Choisir ».";
        if (preview) return "Aperçu admin : « Commencer l'aventure » ferme la fenêtre sans rien appliquer.";
        return Intro.hasPoint() ? "« Commencer l'aventure » vous rend la main ici, près de la statue et du Guide."
                : "« Commencer l'aventure » vous envoie au point d'apparition du monde.";
    }

    @Override
    protected boolean onBack(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (step > CLASS) go(step - 1);
        return false;
    }

    @Override
    protected boolean onMain(Ref<EntityStore> ref, Store<EntityStore> store, Card c) {
        if (step == CLASS) {
            if (!Welcome.BASE_CLASSES.contains(c.key)) return false;
            classId = c.key;
            go(ARRIVAL);
            return false;
        }
        if (preview) {
            PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
            if (pr != null) pr.sendMessage(Message.raw("Aperçu de l'accueil : rien n'a été appliqué."));
            close();
            return true;
        }
        String err = Welcome.finish(ref, store, classId);
        if (err != null) { hint = err; return false; }
        close();
        return true;
    }
}
