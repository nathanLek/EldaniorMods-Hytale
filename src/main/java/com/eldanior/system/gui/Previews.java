package com.eldanior.system.gui;

import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;

/**
 * Apercus 3D des fenetres du mod (ItemPreviewComponent, CharacterPreviewComponent), crees a la demande.
 *
 * Depuis le client 0.8.1 (mis a jour le 11 decembre 2026), un apercu present dans la page alors que son onglet est cache
 * (taille nulle) fait planter le client : « Incomplete framebuffer Preview: FRAMEBUFFER_INCOMPLETE_ATTACHMENT »
 * (2026-12-13). Les .ui ne contiennent donc plus d'apercu, seulement un hote vide (Group #&lt;Id&gt;Host) a sa place.
 * L'apercu y est insere quand son onglet est affiche, puis retire quand on le quitte.
 */
public final class Previews {

    private Previews() {
    }

    /**
     * Montre l'objet itemId en 3D dans l'hote de id (ex. "#StHeroC" : hote "#StHeroCHost"). Un objet absent ou sans
     * modele 3D (icone seule) n'est pas montre. Renvoie vrai s'il est affiche.
     */
    public static boolean item(UICommandBuilder ui, String id, String itemId, float scale) {
        ui.clear(id + "Host");
        if (itemId == null || !GridSlots.canPreview(itemId)) return false;
        ui.appendInline(id + "Host", "ItemPreviewComponent " + id + " { Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0); }");
        ui.set(id + ".ItemId", itemId);
        ui.set(id + ".ItemScale", scale);
        return true;
    }

    /** Apercu du personnage du joueur dans l'hote de id (ex. "#ProfilPreview"). */
    public static void character(UICommandBuilder ui, String id) {
        ui.clear(id + "Host");
        ui.appendInline(id + "Host", "CharacterPreviewComponent " + id + " { Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0); }");
    }

    /** Retire l'apercu de son hote. */
    public static void hide(UICommandBuilder ui, String id) {
        ui.clear(id + "Host");
    }
}
