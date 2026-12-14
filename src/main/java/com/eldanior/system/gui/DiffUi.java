package com.eldanior.system.gui;

import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;

import java.util.Map;
import java.util.Objects;

/**
 * Envoi differentiel des mises a jour d'une fenetre (2026-12-06, performance d'affichage des PNJ Artisans) : chaque set()
 * n'est transmis au constructeur reel que si la valeur differe de la derniere envoyee pour ce selecteur. Une fenetre qui
 * recalcule tout a chaque clic n'envoie plus que ce qui change (quelques dizaines de commandes au lieu de milliers).
 *
 * Usage : la page garde une Map « sent » ; dans build(), la vider puis remplir new DiffUi(sent, ui) ; dans un evenement,
 * remplir new DiffUi(sent, new UICommandBuilder()) puis sendUpdate(d.out()). Seuls les set() de texte, booleen, nombre et
 * tableau sont relayes (les tableaux, comme les cases d'une grille, toujours) : append() &amp; co. vont au constructeur reel.
 */
public final class DiffUi extends UICommandBuilder {

    private final Map<String, Object> sent;
    private final UICommandBuilder out;
    private int count;

    public DiffUi(Map<String, Object> sent, UICommandBuilder out) {
        this.sent = sent;
        this.out = out;
    }

    /** Le constructeur reel, a envoyer. */
    public UICommandBuilder out() { return out; }

    /** Nombre de commandes reellement transmises. */
    public int count() { return count; }

    /** Oublie une valeur (l'element a ete recree ou modifie autrement). */
    public void forget(String selector) { sent.remove(selector); }

    private boolean changed(String selector, Object value) {
        if (sent.containsKey(selector) && Objects.equals(sent.get(selector), value)) return false;
        sent.put(selector, value);
        count++;
        return true;
    }

    @Override
    public UICommandBuilder set(String selector, String value) {
        if (changed(selector, value)) out.set(selector, value);
        return this;
    }

    @Override
    public UICommandBuilder set(String selector, boolean value) {
        if (changed(selector, value)) out.set(selector, value);
        return this;
    }

    @Override
    public UICommandBuilder set(String selector, float value) {
        if (changed(selector, Math.round(value * 1000f))) out.set(selector, value);   // au millieme : une barre qui bouge a peine ne repart pas
        return this;
    }

    @Override
    public UICommandBuilder set(String selector, int value) {
        if (changed(selector, value)) out.set(selector, value);
        return this;
    }

    @Override
    public UICommandBuilder set(String selector, double value) {
        if (changed(selector, Math.round(value * 1000d))) out.set(selector, value);
        return this;
    }

    @Override
    public <T> UICommandBuilder set(String selector, T[] value) {
        sent.remove(selector);
        count++;
        out.set(selector, value);
        return this;
    }

    @Override
    public UICommandBuilder append(String path) {
        out.append(path);
        return this;
    }

    // insertions et retraits (effets gui/UiFx, portraits) : toujours envoyes, sinon ils resteraient dans cette enveloppe
    @Override
    public UICommandBuilder append(String selector, String path) {
        count++;
        out.append(selector, path);
        return this;
    }

    @Override
    public UICommandBuilder appendInline(String selector, String document) {
        count++;
        out.appendInline(selector, document);
        return this;
    }

    @Override
    public UICommandBuilder clear(String selector) {
        count++;
        out.clear(selector);
        return this;
    }

    @Override
    public UICommandBuilder remove(String selector) {
        count++;
        out.remove(selector);
        return this;
    }
}
