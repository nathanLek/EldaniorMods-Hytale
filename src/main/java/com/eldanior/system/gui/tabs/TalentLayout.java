package com.eldanior.system.gui.tabs;

/** FICHIER GENERE par scripts/system/gen_pages_ui.py (arbre de talents v5, maquette 1a) : ne pas modifier a la main. */
public final class TalentLayout {

    private TalentLayout() {}

    /** Zone de la carte Talents de l'onglet Classes (#SkStage) : la fiche d'une competence #SkHover y est placee en absolu. */
    public static final int SK_STAGE_W = 1460, SK_STAGE_H = 692;
    /** Largeur de la colonne des emplacements (a gauche de #SkStage) et ecart avant la liste des competences. */
    public static final int SK_LEFT_W = 400, SK_GAP = 12;
    /** Scene de l'arbre plein ecran (#TlStage, repere 1920 x 1080 de la maquette) et centre de la croix. */
    public static final int STAGE_W = 1920, STAGE_H = 1080, CX = 960, CY = 545;
    /** Diametre d'un talent ; marge de l'ombre autour de l'info-bulle. */
    public static final int NODE = 46, TIP_PAD = 16;
    /** Largeurs des fenetres flottantes : competence, talent (sans l'ombre). */
    public static final int HOVER_SKILL_W = 380, HOVER_TALENT_W = 300;
    /** Centre du talent k de la branche b (0 haut, 1 droite, 2 bas, 3 gauche) = tl_center du generateur. */
    public static final int[][] X = {{960, 914, 1006, 846, 960, 1074, 892, 1028, 802, 960, 1118, 870, 1050, 960}, {1095, 1199, 1199, 1303, 1303, 1303, 1407, 1407, 1511, 1511, 1511, 1615, 1615, 1719}, {960, 914, 1006, 846, 960, 1074, 892, 1028, 802, 960, 1118, 870, 1050, 960}, {825, 721, 721, 617, 617, 617, 513, 513, 409, 409, 409, 305, 305, 201}};
    public static final int[][] Y = {{433, 369, 369, 305, 305, 305, 241, 241, 177, 177, 177, 113, 113, 49}, {545, 506, 584, 453, 545, 637, 492, 598, 425, 545, 665, 478, 612, 545}, {657, 721, 721, 785, 785, 785, 849, 849, 913, 913, 913, 977, 977, 1041}, {545, 506, 584, 453, 545, 637, 492, 598, 425, 545, 665, 478, 612, 545}};
    /** Demi-axes de l'anneau du palier t (horizontal, vertical). */
    public static final int[] DH = {135, 239, 343, 447, 551, 655, 759};
    public static final int[] DV = {112, 176, 240, 304, 368, 432, 496};
    /** Le palier t a-t-il une barre transversale (#TlX&lt;b&gt;&lt;t&gt;, 2 talents ou plus) ? */
    public static final boolean[] HAS_CROSS = {false, true, true, true, true, true, false};
    /** Point d'ancrage (gauche, milieu) de l'etiquette de l'anneau du palier t. */
    public static final int[] TAG_X = {1055, 1129, 1203, 1276, 1350, 1423, 1497};
    public static final int[] TAG_Y = {466, 421, 375, 330, 285, 240, 194};
}
