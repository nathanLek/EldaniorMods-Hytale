"""Runes propres de l'Archer (2026-12-15) : une par lignee du palier 2, une Legendaire par classe Legendaire (paliers 2 et 3)."""
from common import R, SAFE

CLS = "archer, dragon"
FAM = "Archer"

RUNES = [
    # ------------------------------------------------------------------ Communes
    R("Rune_TirPerforant", "Rune du Tir Perforant", "Combat", "Common", ["tireur"], "arc", "TirPerforant",
      "fleche qui traverse tout sur 30 blocs : 45 a chaque ennemi transperce.",
      "Rune commune de combat (Archer, Dragon), rune du Tireur. Vous décochez une flèche lourde qui traverse les ennemis sur 30 blocs : 45 dégâts à chacun." + SAFE,
      "Une page percée d'un trou net, en plein centre.", ("Damage", "Projectile", "Physical"), bal=(1, 3, 0, 0, 0, 0, 2, 1, 0, 1)),
    R("Rune_PiegeACollet", "Rune du Piège à Collet", "Combat", "Common", ["chasseur_archer"], "lancer", "PiegeCollet",
      "collet pose au point vise (10 blocs), 20 s : le premier ennemi qui y passe subit 50 et est immobilise 0,5 s.",
      "Rune commune de combat (Archer, Dragon), rune du Chasseur. Vous posez un collet au point visé (10 blocs) pour 20 s : le premier ennemi qui passe à 1,5 bloc subit 50 dégâts et reste pris 0,5 s." + SAFE,
      "Un nœud coulant dessiné pas à pas.", ("Damage", "Duration"), bal=(1, 2, 3, 0, 1, 0, 0, 1, 1, 1), cible="zone"),
    R("Rune_CarreauAssommant", "Rune du Carreau Assommant", "Combat", "Common", ["arbaletrier"], "arbalete", "CarreauAssommant",
      "carreau a tete ronde (25 blocs) : 55 et etourdi 0,5 s.",
      "Rune commune de combat (Archer, Dragon), rune de l'Arbalétrier. Vous tirez un carreau à tête ronde (25 blocs) : 55 dégâts au premier ennemi touché, étourdi 0,5 s.",
      "Un carreau dessiné, la pointe remplacée par une bille.", ("Damage", "Projectile"), bal=(1, 2, 0, 0, 1, 0, 0, 1, 0, 0)),
    R("Rune_RepliSylvestre", "Rune du Repli Sylvestre", "Combat", "Common", ["eclaireur_archer"], "arc_salto", "RepliSylvestre",
      "salto arriere de 6 blocs ; une gerbe de feuilles aveugle et ralentit 2 s les ennemis a 3 blocs ; hate 3 s.",
      "Rune commune de combat (Archer, Dragon), rune de l'Éclaireur Sylvestre. Vous bondissez de 6 blocs en arrière et laissez une gerbe de feuilles là où vous étiez : les ennemis à 3 blocs sont aveuglés et ralentis 2 s, et vous gagnez 3 s de hâte." + SAFE,
      "Une feuille de chêne pressée entre les pages.", ("Buff", "Duration"), bal=(0, 1, 1, 3, 1, 1, 1, 1, 0, 1), cible="soi"),
    # ------------------------------------------------------------------ Rares
    R("Rune_TirDeTete", "Rune du Tir de Tête", "Combat", "Rare", ["franc_tireur"], "arc_lourd", "TirDeTete",
      "tir vise (40 blocs) : 180, 270 si la cible est a plus de 15 blocs.",
      "Rune rare de combat (Archer, Dragon), rune du Franc-Tireur. Vous ajustez un tir de tête (40 blocs) : 180 dégâts au premier ennemi touché, 270 s'il était à plus de 15 blocs de vous.",
      "Une cible de paille, un seul trou au milieu.", ("Damage", "Projectile", "Physical"), bal=(2, 3, 0, 0, 0, 0, 0, 1, 0, 2)),
    R("Rune_RafaleDuRanger", "Rune de la Rafale du Ranger", "Combat", "Rare", ["ranger_elite"], "arc_rafale", "RafaleRanger",
      "cinq fleches en 1 s vers la cible visee (25 blocs), legerement guidees : 40 chacune.",
      "Rune rare de combat (Archer, Dragon), rune du Ranger d'Élite. Vous décochez cinq flèches en 1 s vers l'ennemi visé (25 blocs), légèrement guidées : 40 dégâts chacune.",
      "Cinq encoches gravées sur la tranche.", ("Damage", "Projectile"), bal=(2, 2, 1, 0, 0, 0, 0, 3, 0, 1)),
    R("Rune_FlecheTranslocation", "Rune de la Flèche de Translocation", "Espace", "Rare", ["arc_mystique"], "arc", "FlecheTranslocation",
      "fleche (30 blocs) : vous vous teleportez la ou elle s'arrete ; 90 si elle touche un ennemi.",
      "Rune rare d'espace (Archer, Dragon), rune de l'Arc Mystique. Vous tirez une flèche runique (30 blocs) et vous vous téléportez là où elle s'arrête ; si elle touche un ennemi, il subit 90 dégâts et vous apparaissez à côté de lui.",
      "Une page qui n'est jamais au même endroit dans le livre.", ("Damage", "Projectile", "Elemental"), bal=(1, 3, 0, 3, 0, 1, 0, 1, 0, 2)),
    R("Rune_FauconDeChasse", "Rune du Faucon de Chasse", "Combat", "Rare", ["maitre_chasse"], "cri", "FauconChasse",
      "un faucon plonge trois fois sur l'ennemi vise (30 blocs) : 60 par piqué, +15 % de degats subis 5 s.",
      "Rune rare de combat (Archer, Dragon), rune du Maître de la Chasse. Votre faucon plonge trois fois sur l'ennemi visé (30 blocs) en 3 s : 60 dégâts par piqué, et la proie subit 15 % de dégâts en plus pendant 5 s.",
      "Une plume de faucon et un sifflet dessinés côte à côte.", ("Damage", "Duration"), bal=(2, 3, 1, 0, 0, 0, 0, 2, 0, 0)),
    # ------------------------------------------------------------------ Epiques
    R("Rune_TirDuJugement", "Rune du Tir du Jugement", "Lumiere", "Epic", ["sniper_divin"], "arc_lourd", "TirJugement",
      "1 s de visee puis rayon de lumiere sur 60 blocs : 400 a chaque ennemi sur la ligne.",
      "Rune épique de lumière (Archer, Dragon), rune du Sniper Divin. Vous visez 1 s, puis votre flèche devient un rayon de lumière qui traverse 60 blocs : 400 dégâts à chaque ennemi sur la ligne." + SAFE,
      "Une ligne d'or tracée à la règle d'un bord à l'autre.", ("Damage", "Elemental", "Projectile"), bal=(3, 3, 0, 0, 0, 0, 2, 1, 0, 2)),
    R("Rune_FlechesElementaires", "Rune des Flèches Élémentaires", "Foudre", "Epic", ["tireur_elementaire"], "arc", "FlechesElementaires",
      "trois fleches (feu, glace, foudre) vers la cible (30 blocs) : 120 chacune + brulure, ralenti, arc sur 2 voisins.",
      "Rune épique de foudre (Archer, Dragon), rune du Tireur Élémentaire. Trois flèches partent vers l'ennemi visé (30 blocs) : feu (120 dégâts, brûlure 4 s : 10 toutes les 0,5 s), glace (120 dégâts, ralenti 3 s) et foudre (120 dégâts, l'arc saute sur 2 ennemis à 6 blocs : 80 chacun)." + SAFE,
      "Trois plumes, rouge, bleue et jaune.", ("Damage", "Elemental", "Projectile"), bal=(3, 2, 1, 0, 1, 0, 2, 1, 0, 1)),
    R("Rune_OrdreDeTir", "Rune de l'Ordre de Tir", "Combat", "Epic", ["general_archer"], "cri", "OrdreTir",
      "allies a 15 blocs +25 % et hate 8 s ; salve : 2 fleches sur chaque ennemi a 25 blocs devant (60 chacune).",
      "Rune épique de combat (Archer, Dragon), rune du Général des Archers. Vous ordonnez la salve : vos alliés à 15 blocs (vous compris) gagnent 25 % de dégâts et la hâte pendant 8 s, et deux flèches partent vers chaque ennemi à 25 blocs devant vous (60 dégâts chacune)." + SAFE,
      "Un ordre de bataille, la dernière ligne en capitales : TIREZ.", ("Buff", "Damage", "Projectile"), bal=(2, 3, 2, 1, 0, 0, 3, 1, 0, 1)),
    # ------------------------------------------------------------------ Uniques
    R("Rune_RegardDuFaucon", "Rune du Regard du Faucon", "Air", "Unique", ["oeil_de_faucon"], "arc_lourd", "RegardFaucon",
      "12 s : toutes les 2 s, une fleche guidee part vers chacun des 4 ennemis les plus proches (30 blocs) : 70.",
      "Rune unique d'air (Archer, Dragon), rune de l'Œil de Faucon. Pendant 12 s, rien ne vous échappe : toutes les 2 s, une flèche guidée part d'elle-même vers chacun des 4 ennemis les plus proches (30 blocs) : 70 dégâts." + SAFE,
      "Un œil d'oiseau de proie, cerclé d'or.", ("Damage", "Projectile", "Duration"), bal=(3, 3, 2, 0, 0, 0, 3, 2, 0, 0), cible="soi"),
    R("Rune_FlecheDesAnciens", "Rune de la Flèche des Anciens", "Terre", "Unique", ["arc_ancien"], "arc_lourd", "FlecheAnciens",
      "fleche de pierre (40 blocs) : 250 a chaque ennemi traverse ; au bout, eruption 400 a 5 blocs, etourdi 1,5 s.",
      "Rune unique de terre (Archer, Dragon), rune de l'Arc Ancien. Vous tirez une flèche de pierre ancienne (40 blocs) qui traverse les ennemis (250 dégâts à chacun) ; là où elle s'arrête, la terre éclate : 400 dégâts à 5 blocs, étourdis 1,5 s." + SAFE,
      "Une pointe de silex fixée à la reliure.", ("Damage", "Projectile", "Aoe"), bal=(3, 3, 0, 0, 2, 0, 2, 1, 0, 1)),
    # ------------------------------------------------------------------ Legendaires
    R("Rune_AvatarDeLArc", "Rune de l'Avatar de l'Arc", "Combat", "Legendaire", ["avatar_arc"], "arc_ciel", "AvatarArc",
      "15 s : une fleche part toutes les 0,5 s vers l'ennemi le plus proche (30 blocs) : 90 ; hate.",
      "Rune légendaire de combat (Archer, Dragon), rune de l'Avatar de l'Arc. Pendant 15 s, vous devenez l'arc : une flèche part d'elle-même toutes les 0,5 s vers l'ennemi le plus proche (30 blocs), 90 dégâts, et vous gardez la hâte." + SAFE,
      "Un arc dessiné d'un seul trait, sans lever la plume.", ("Damage", "Projectile", "Duration"), bal=(3, 3, 3, 1, 0, 0, 2, 3, 0, 0), cible="soi"),
    R("Rune_PluieCeleste", "Rune de la Pluie Céleste", "Lumiere", "Legendaire", ["ascendant_de_l_arc"], "arc_ciel", "PluieCeleste",
      "8 s de pluie de lumiere au point vise (40 blocs, 10 blocs) : 60 par fleche, allies +2 % PV/s ; colonne finale 600.",
      "Rune légendaire de lumière (Archer, Dragon), rune de l'Ascendant de l'Arc. Une pluie de flèches de lumière tombe 8 s au point visé (40 blocs), sur 10 blocs : 60 dégâts par flèche autour de son impact, et vos alliés dans la zone regagnent 2 % de PV par seconde. À la fin, une colonne de lumière frappe le centre : 600 dégâts à 5 blocs." + SAFE,
      "Une page dorée où tombent des traits fins.", ("Damage", "Aoe", "Heal", "Duration"), bal=(3, 3, 2, 0, 0, 1, 3, 3, 0, 0), cible="zone"),
    R("Rune_FlecheDuCrepuscule", "Rune de la Flèche du Crépuscule", "Tenebres", "Legendaire", ["arc_divin_leg"], "arc_lourd", "FlecheCrepuscule",
      "fleche (50 blocs) qui traverse : 800 a chacun et marque 5 s ; un marque qui meurt explose (400 a 5 blocs).",
      "Rune légendaire de ténèbres (Archer, Dragon), rune de l'Arc Divin. Vous tirez la flèche du crépuscule (50 blocs) : elle traverse les ennemis, 800 dégâts à chacun, et les marque 5 s. Un ennemi marqué qui meurt explose : 400 dégâts à 5 blocs." + SAFE,
      "Un soleil couchant, coupé en deux par une flèche.", ("Damage", "Projectile", "Aoe"), bal=(3, 3, 1, 0, 0, 0, 2, 1, 0, 1)),
    R("Rune_TirImpossible", "Rune du Tir Impossible", "Combat", "Legendaire", ["legende_archere"], "arc_lourd", "TirImpossible",
      "fleche qui ricoche entre 8 ennemis (15 blocs entre chaque) : 600 au premier, 400 aux suivants.",
      "Rune légendaire de combat (Archer, Dragon), rune de la Légende Archère. Vous tirez une flèche qui ne s'arrête pas : elle ricoche d'ennemi en ennemi (15 blocs au plus entre deux, 8 ennemis au plus) : 600 dégâts au premier, 400 aux suivants." + SAFE,
      "Un schéma de trajectoire impossible, annoté de points d'exclamation.", ("Damage", "Projectile"), bal=(3, 3, 0, 0, 0, 0, 3, 1, 0, 2)),
]

# Classes Divines de la famille : runes Divines existantes (aucune nouvelle Divine)
DIVINES = {"dieu_arc": ["Rune_SanctuaireApollon"], "demi_dieu_archer": ["Rune_SanctuaireApollon"]}
