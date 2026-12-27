"""Runes propres des lignees du Clerc (2026-12-15), rangees sous le Mage : une par lignee du palier 2, une Legendaire par
classe Legendaire (paliers 2 et 3). Mecaniques distinctes des runes de lumiere existantes (Soin Mineur, Lance de Lumiere,
Arme Benie, Sanctuaire Mineur, Rayon Celeste, Fontaine de Vie, Lien d'Ame, Miracle, Halo Protecteur, Resurrection)."""
from common import R, SAFE

CLS = "mage, dragon"
FAM = "Clerc"

RUNES = [
    # ------------------------------------------------------------------ Communes
    R("Rune_PriereDuMatin", "Rune de la Prière du Matin", "Lumiere", "Common", ["acolyte"], "benir", "PriereMatin",
      "vous et vos allies a 6 blocs : purges des effets de combat et +5 % de PV.",
      "Rune commune de lumière (Mage, Dragon), rune de l'Acolyte. Vous murmurez la prière du matin : vous et vos alliés à 6 blocs êtes purgés de vos effets de combat (jamais des malédictions) et regagnez 5 % de vos PV.",
      "Une prière recopiée à la main, l'encre un peu passée.", ("Heal", "Buff"), bal=(0, 1, 0, 0, 0, 2, 2, 1, 0, 0), cible="allie"),
    R("Rune_Exorcisme", "Rune de l'Exorcisme", "Lumiere", "Common", ["exorciste"], "livre", "Exorcisme",
      "eclat sacre sur l'ennemi vise (15 blocs) : 50, 100 contre un mort-vivant.",
      "Rune commune de lumière (Mage, Dragon), rune de l'Exorciste. Vous prononcez la formule sur l'ennemi visé (15 blocs) : un éclat sacré lui inflige 50 dégâts, 100 s'il s'agit d'un mort-vivant.",
      "Une formule d'exorcisme, chaque mot souligné.", ("Damage", "Elemental"), bal=(1, 2, 0, 0, 0, 0, 0, 1, 0, 0)),
    R("Rune_SoinsDeCampagne", "Rune des Soins de Campagne", "Lumiere", "Common", ["hospitalier"], "benir", "SoinsCampagne",
      "vous bandez vos plaies : +10 % de PV et +20 % de resistance 3 s.",
      "Rune commune de lumière (Mage, Dragon), rune du Frère Hospitalier. Vous bandez vos plaies en un instant : vous regagnez 10 % de vos PV et gagnez 20 % de résistance pendant 3 s.",
      "Une bande de lin roulée, tachée d'un peu de sang.", ("Heal", "Buff"), bal=(0, 0, 1, 0, 0, 2, 0, 1, 0, 0), cible="soi"),
    # ------------------------------------------------------------------ Rares
    R("Rune_MasseConsacree", "Rune de la Masse Consacrée", "Lumiere", "Rare", ["pretre_de_guerre"], "masse", "MasseConsacree",
      "6 s : chacun de vos coups inflige 25 de lumiere en plus et soigne de 2 % vos allies a 6 blocs.",
      "Rune rare de lumière (Mage, Dragon), rune du Prêtre de Guerre. Pendant 6 s, chacun de vos coups frappe aussi de lumière (25 dégâts) et bénit vos alliés à 6 blocs (vous compris) : 2 % de PV rendus à chaque coup.",
      "Une masse gravée d'une prière sur toute la tête.", ("Buff", "Heal", "Melee", "Duration"), bal=(2, 1, 2, 0, 0, 2, 2, 3, 0, 1), cible="soi"),
    R("Rune_CercleDeGarde", "Rune du Cercle de Garde", "Lumiere", "Rare", ["gardien_du_sanctuaire"], "baton", "CercleGarde",
      "cercle sacre au point vise (15 blocs), rayon 5, 6 s : les ennemis qui y entrent sont repousses (30) ; allies dedans +20 % de resistance.",
      "Rune rare de lumière (Mage, Dragon), rune du Gardien du Sanctuaire. Vous tracez un cercle sacré au point visé (15 blocs, rayon 5) pour 6 s : tout ennemi qui y pénètre est repoussé hors du cercle (30 dégâts), et vos alliés à l'intérieur gagnent 20 % de résistance." + SAFE,
      "Un cercle tracé au compas, parfaitement fermé.", ("Buff", "Duration", "Aoe"), bal=(1, 2, 2, 0, 2, 2, 2, 2, 0, 1), cible="zone"),
    R("Rune_AugureFavorable", "Rune de l'Augure Favorable", "Lumiere", "Rare", ["augure"], "benir", "AugureFavorable",
      "vous et vos allies a 10 blocs, 6 s : le prochain coup subi est reduit de 60 %.",
      "Rune rare de lumière (Mage, Dragon), rune de l'Augure. Vous lisez un augure favorable dans le vol des oiseaux : pendant 6 s, vous et vos alliés à 10 blocs êtes prévenus, et le prochain coup que chacun subit est réduit de 60 %.",
      "Une plume d'augure posée sur une page blanche.", ("Buff", "Duration"), bal=(0, 2, 2, 0, 0, 3, 2, 1, 0, 1), cible="allie"),
    # ------------------------------------------------------------------ Epiques
    R("Rune_Mysteres", "Rune des Mystères Sacrés", "Lumiere", "Epic", ["hierophante"], "livre_onde", "Mysteres",
      "onde des mysteres a 15 blocs : allies +15 % de PV ; ennemis 250 et aveugles 3 s.",
      "Rune épique de lumière (Mage, Dragon), rune du Hiérophante. Vous dévoilez les mystères sacrés : une onde de lumière part de vous sur 15 blocs, vos alliés regagnent 15 % de leurs PV et les ennemis subissent 250 dégâts et restent aveuglés 3 s." + SAFE,
      "Un œil ouvert au centre d'un triangle.", ("Heal", "Damage", "Aoe", "Elemental"), bal=(2, 3, 1, 0, 1, 2, 3, 1, 0, 0), cible="zone"),
    R("Rune_Sacrifice", "Rune du Sacrifice", "Lumiere", "Epic", ["martyr"], "benir", "Sacrifice",
      "vous perdez 20 % de vos PV : allies a 15 blocs +25 % de PV ; 10 s : la moitie des degats que vous subissez soigne vos allies a 10 blocs.",
      "Rune épique de lumière (Mage, Dragon), rune du Martyr. Vous offrez votre sang : vous perdez 20 % de vos PV actuels, et vos alliés à 15 blocs regagnent 25 % des leurs ; pendant 10 s, la moitié des dégâts que vous subissez est rendue en soins à vos alliés à 10 blocs.",
      "Une page percée d'une épine, une goutte séchée autour.", ("Heal", "Duration"), bal=(0, 3, 3, 0, 0, 3, 3, 1, 0, 2), cible="allie"),
    # ------------------------------------------------------------------ Uniques
    R("Rune_AilesDeClarte", "Rune des Ailes de Clarté", "Lumiere", "Unique", ["heraut_celeste"], "benir", "AilesClarte",
      "15 s : allies a 15 blocs +20 % de degats et hate ; toutes les 3 s, eclat : allies +5 % de PV, ennemis a 8 blocs 150.",
      "Rune unique de lumière (Mage, Dragon), rune du Héraut Céleste. Des ailes de clarté s'ouvrent dans votre dos pendant 15 s : vos alliés à 15 blocs (vous compris) gagnent 20 % de dégâts et la hâte ; toutes les 3 s, vos ailes battent : alliés +5 % de PV, et 150 dégâts aux ennemis à 8 blocs." + SAFE,
      "Deux ailes de lumière dessinées à la feuille d'or.", ("Buff", "Heal", "Damage", "Aoe"), bal=(2, 2, 3, 1, 0, 2, 3, 2, 0, 0), cible="soi"),
    R("Rune_Veille", "Rune de la Veille", "Lumiere", "Unique", ["ange_gardien"], "benir", "Veille",
      "l'allie vise (20 blocs, sinon vous), 15 s : +30 % de resistance ; le premier coup mortel est annule (30 % de PV).",
      "Rune unique de lumière (Mage, Dragon), rune de l'Ange Gardien. Vous veillez sur l'allié visé (20 blocs ; vous-même sinon) pendant 15 s : il gagne 30 % de résistance, et le premier coup qui devrait le tuer est annulé : il reste en vie avec 30 % de ses PV.",
      "Une aile unique repliée sur un nom.", ("Buff", "Heal", "Duration"), bal=(0, 3, 3, 0, 0, 3, 0, 1, 0, 1), cible="allie"),
    # ------------------------------------------------------------------ Legendaires (palier 2)
    R("Rune_ConcileSacre", "Rune du Concile Sacré", "Lumiere", "Legendaire", ["grand_pontife"], "baton_long", "ConcileSacre",
      "domaine sacre au point vise (25 blocs), rayon 15, 20 s : allies +3 % de PV/s, purges toutes les 5 s ; ennemis 60/s et +20 % de degats subis ; a la fin, jugement : 800.",
      "Rune légendaire de lumière (Mage, Dragon), rune du Grand Pontife. Vous réunissez le concile au point visé (25 blocs) : pendant 20 s, sur 15 blocs, vos alliés regagnent 3 % de PV par seconde et sont purgés toutes les 5 s, et les ennemis subissent 60 dégâts par seconde et 20 % de dégâts en plus ; à la fin, le jugement tombe : 800 dégâts à tous les ennemis du domaine." + SAFE,
      "Sept sceaux d'évêques alignés au bas d'une page.", ("Heal", "Damage", "Aoe", "Duration"), bal=(3, 3, 3, 0, 0, 3, 3, 3, 0, 1), cible="zone"),
    # ------------------------------------------------------------------ Legendaires (palier 3)
    R("Rune_FoiEternelle", "Rune de la Foi Éternelle", "Lumiere", "Legendaire", ["pontife_eternel"], "benir", "FoiEternelle",
      "20 s : vous et vos allies a 20 blocs regagnez 2 % de PV/s ; le premier coup mortel de chacun est annule (30 % de PV).",
      "Rune légendaire de lumière (Mage, Dragon), rune du Pontife Éternel. Tant que la foi demeure, nul ne tombe : pendant 20 s, vous et vos alliés à 20 blocs regagnez 2 % de PV par seconde, et le premier coup mortel que chacun subit est annulé (il reste avec 30 % de ses PV).",
      "Une flamme de cierge qui ne s'éteint pas, peinte en marge.", ("Heal", "Buff", "Duration"), bal=(0, 3, 3, 0, 0, 3, 3, 2, 0, 0), cible="allie"),
    R("Rune_JugementDivin", "Rune du Jugement Divin", "Lumiere", "Legendaire", ["main_des_dieux"], "livre", "JugementDivin",
      "trois colonnes de jugement sur les trois ennemis les plus robustes (30 blocs) : 1 000 chacun, etourdis 3 s, 300 a 4 blocs autour.",
      "Rune légendaire de lumière (Mage, Dragon), rune de la Main des Dieux. Vous rendez le jugement : trois colonnes de lumière s'abattent sur les trois ennemis les plus robustes à 30 blocs, 1 000 dégâts chacun et étourdis 3 s, et 300 dégâts aux ennemis à 4 blocs de chaque colonne." + SAFE,
      "Une balance aux plateaux d'or, l'un d'eux brisé.", ("Damage", "Aoe", "Elemental"), bal=(3, 3, 1, 0, 3, 0, 2, 1, 0, 1), cible="zone"),
    R("Rune_AubeEternelle", "Rune de l'Aube Éternelle", "Lumiere", "Legendaire", ["lumiere_du_monde"], "baton_long", "AubeEternelle",
      "20 s, soleil au-dessus de vous (20 blocs) : ennemis 50/s (100 pour les morts-vivants), aveugles en entrant ; allies +2 % de PV/s et +15 % de degats ; a la fin, 600 a 20 blocs.",
      "Rune légendaire de lumière (Mage, Dragon), rune de la Lumière du Monde. Un soleil se lève au-dessus de vous pendant 20 s et éclaire 20 blocs : les ennemis subissent 50 dégâts par seconde (100 pour les morts-vivants) et sont aveuglés en y entrant, vos alliés regagnent 2 % de PV par seconde et gagnent 15 % de dégâts ; quand il se couche, 600 dégâts à tous les ennemis à 20 blocs." + SAFE,
      "Un soleil levant peint à la feuille d'or, sans horizon.", ("Damage", "Heal", "Buff", "Aoe", "Duration"), bal=(3, 3, 3, 0, 1, 2, 3, 3, 0, 0), cible="soi"),
]

DIVINES = {"avatar_lumiere": ["Rune_SanctuaireApollon"], "demi_seraphin": ["Rune_SanctuaireApollon"]}
