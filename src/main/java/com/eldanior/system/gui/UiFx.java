package com.eldanior.system.gui;

import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;

/**
 * Effets de transition des fenetres du mod (2026-12-07, demande de l'utilisateur : fondus, transitions).
 *
 * Les .ui des mods n'ont ni opacite ni animation a duree : un effet est une petite feuille d'images (Sprite, jouee une
 * fois, derniere image gardee) decrite par Common/UI/Custom/Fx/&lt;Effet&gt;.ui (scripts/system/gen_ui_fx.py). Le rejouer =
 * vider son hote puis l'y inserer de nouveau (ui.clear + ui.append, comme les portraits). L'hote est un Group vide, pose
 * au-dessus du contenu, sans LayoutMode ; la racine de l'effet a HitTestVisible: false (les clics passent).
 */
public final class UiFx {

    private UiFx() {}

    /** Voile sombre opaque qui s'efface (ouverture d'une fenetre a fond plein). */
    public static final String FADE_DARK = "Fx/FadeDark.ui";
    /** Voile sombre a 80 % qui s'efface (contenu sur fond translucide : onglets, detail). */
    public static final String FADE_SOFT = "Fx/FadeSoft.ui";
    /** Voile couleur du panneau de resultat qui s'efface. */
    public static final String FADE_PANEL = "Fx/FadePanel.ui";
    /** Fond qui s'assombrit (0 -> 78 %), garde. */
    public static final String SHADE_IN = "Fx/ShadeIn.ui";
    /** Reflet lumineux qui traverse une icone. */
    public static final String SHINE = "Fx/Shine.ui";

    /** Joue l'effet dans l'hote (le rejoue depuis le debut s'il y etait deja). */
    public static void play(UICommandBuilder ui, String host, String effect) {
        ui.clear(host);
        ui.append(host, effect);
    }

    /** Retire l'effet de l'hote. */
    public static void stop(UICommandBuilder ui, String host) {
        ui.clear(host);
    }
}
