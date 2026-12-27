"""Runes propres du Marchand (2026-12-15) : une par lignee du palier 2, une Legendaire par classe Legendaire (paliers 2 et 3).
Les lignees du Dompteur (meme type de classe) sont dans dompteur.py."""
from common import R, SAFE

CLS = "merchant, dragon"
FAM = "Marchand"

RUNES = [
    # ------------------------------------------------------------------ Communes
    R("Rune_PotDeVin", "Rune du Pot-de-Vin", "Combat", "Common", ["negociant"], "lancer", "PotDeVin",
      "bourse lancee a l'ennemi vise (20 blocs) : il vous oublie 4 s et reste ralenti 2 s.",
      "Rune commune de combat (Marchand, Dragon), rune du Négociant. Vous lancez une bourse bien garnie à l'ennemi visé (20 blocs) : il détourne les yeux et vous oublie pendant 4 s, et reste ralenti 2 s à compter ses pièces.",
      "Une bourse de cuir cousue sur la page, encore tiède.", ("Duration",), bal=(0, 2, 2, 0, 2, 0, 0, 1, 0, 1)),
    R("Rune_BatDeMule", "Rune du Bât de Mule", "Combat", "Common", ["caravanier"], "cri", "BatMule",
      "vous et vos allies a 8 blocs : hate et +10 % de resistance 4 s.",
      "Rune commune de combat (Marchand, Dragon), rune du Caravanier. Vous sanglez le convoi : vous et vos alliés à 8 blocs gagnez la hâte et 10 % de résistance aux dégâts pendant 4 s.",
      "Une sangle de bât passée entre deux pages.", ("Buff", "Duration"), bal=(0, 1, 2, 2, 0, 1, 2, 1, 0, 0), cible="allie"),
    R("Rune_Filon", "Rune du Filon", "Terre", "Common", ["prospecteur"], "masse", "Filon",
      "coup au sol : un filon eclate en cone sur 6 blocs devant vous : 45 et projetes en l'air.",
      "Rune commune de terre (Marchand, Dragon), rune du Prospecteur. Vous frappez le sol au bon endroit : un filon éclate devant vous en cône sur 6 blocs, 45 dégâts aux ennemis touchés, projetés en l'air." + SAFE,
      "Une veine d'or qui court sur la tranche du livre.", ("Damage", "Aoe", "Physical"), bal=(1, 1, 0, 0, 1, 0, 2, 1, 0, 0), cible="zone"),
    # ------------------------------------------------------------------ Rares
    R("Rune_Tourelle", "Rune de la Tourelle", "Combat", "Rare", ["master_artisan"], "lancer", "Tourelle",
      "tourelle d'arbalete posee au point vise (10 blocs), 6 s : un carreau guide toutes les 0,5 s vers l'ennemi le plus proche (15 blocs) : 30.",
      "Rune rare de combat (Marchand, Dragon), rune du Maître Artisan. Vous déployez une tourelle d'arbalète au point visé (10 blocs) pour 6 s : toutes les 0,5 s, elle tire un carreau guidé vers l'ennemi le plus proche (15 blocs), 30 dégâts." + SAFE,
      "Un plan de montage plié en huit, une vis encore coincée dans le pli.", ("Damage", "Projectile", "Duration"), bal=(2, 2, 2, 0, 0, 0, 1, 3, 0, 1), cible="zone"),
    R("Rune_Relique", "Rune de la Relique", "Lumiere", "Rare", ["relic_hunter"], "benir", "Relique",
      "relique ancienne a vos pieds, 6 s : allies a 6 blocs +3 % de PV par seconde ; a la fin, eclat : 120 aux ennemis a 6 blocs, aveugles 2 s.",
      "Rune rare de lumière (Marchand, Dragon), rune du Chasseur de Reliques. Vous ouvrez un coffret ancien à vos pieds pour 6 s : vos alliés à 6 blocs (vous compris) regagnent 3 % de leurs PV chaque seconde ; à la fin, la relique jette un éclat : 120 dégâts aux ennemis à 6 blocs, aveuglés 2 s." + SAFE,
      "Un coffret ciselé dessiné de mémoire, le couvercle entrouvert.", ("Heal", "Damage", "Elemental"), bal=(1, 1, 2, 0, 1, 2, 2, 1, 0, 1), cible="zone"),
    R("Rune_CaissePiegee", "Rune de la Caisse Piégée", "Feu", "Rare", ["smuggler"], "lancer", "CaissePiegee",
      "caisse posee au point vise (12 blocs), 6 s : explose quand un ennemi passe a 2 blocs (ou a la fin) : 180 a 4 blocs et brulure 3 s.",
      "Rune rare de feu (Marchand, Dragon), rune du Contrebandier. Vous posez une caisse de contrebande au point visé (12 blocs) pour 6 s : quand un ennemi passe à 2 blocs, ou au bout du temps, elle explose : 180 dégâts à 4 blocs et brûlure 3 s (15 toutes les 0,5 s)." + SAFE,
      "Un bordereau de douane, tamponné « rien à déclarer ».", ("Damage", "Aoe", "Elemental"), bal=(2, 2, 2, 0, 0, 0, 2, 1, 0, 1), cible="zone"),
    R("Rune_InteretsComposes", "Rune des Intérêts Composés", "Combat", "Rare", ["banquier"], "cri", "Interets",
      "6 s : chaque coup porte inscrit une dette ; a la fin, chaque debiteur subit 25 % des degats recus de vous, +10 % par coup (300 au plus).",
      "Rune rare de combat (Marchand, Dragon), rune du Banquier. Pendant 6 s, chaque coup que vous portez ouvre une dette : à la fin, chaque ennemi touché paie 25 % des dégâts que vous lui avez faits, plus 10 % par coup reçu (300 dégâts au plus par ennemi).",
      "Un livre de comptes, la dernière colonne soulignée deux fois.", ("Damage", "Duration", "Buff"), bal=(2, 0, 2, 0, 0, 0, 1, 2, 0, 2), cible="soi"),
    # ------------------------------------------------------------------ Epiques
    R("Rune_ContratNoir", "Rune du Contrat Noir", "Tenebres", "Epic", ["black_market_prince"], "livre", "ContratNoir",
      "contrat sur l'ennemi vise (30 blocs), 10 s : +30 % de degats subis ; s'il meurt avant la fin, vous regagnez 30 % de PV et de mana.",
      "Rune épique de ténèbres (Marchand, Dragon), rune du Prince du Marché Noir. Vous signez un contrat sur l'ennemi visé (30 blocs) : pendant 10 s, il subit 30 % de dégâts en plus ; s'il meurt avant la fin, le contrat est payé : vous regagnez 30 % de vos PV et de votre mana.",
      "Un contrat scellé de cire noire, sans nom de signataire.", ("Damage", "Duration"), bal=(2, 3, 3, 0, 0, 1, 0, 1, 0, 1)),
    R("Rune_PluieDOr", "Rune de la Pluie d'Or", "Lumiere", "Epic", ["gold_baron"], "baton", "PluieOr",
      "pluie d'or au point vise (25 blocs), rayon 6, 6 s : 40 toutes les 0,5 s aux ennemis dedans, ralentis ; allies dedans +1 % de PV par impulsion.",
      "Rune épique de lumière (Marchand, Dragon), rune du Baron de l'Or. Une pluie de pièces d'or s'abat au point visé (25 blocs, rayon 6) pendant 6 s : 40 dégâts toutes les 0,5 s aux ennemis dessous, ralentis ; vos alliés dessous regagnent 1 % de leurs PV à chaque averse." + SAFE,
      "Une page dorée à la feuille, qui tinte quand on la tourne.", ("Damage", "Aoe", "Duration", "Heal"), bal=(3, 3, 2, 0, 1, 1, 3, 2, 0, 1), cible="zone"),
    R("Rune_AppelDeLaGuilde", "Rune de l'Appel de la Guilde", "Combat", "Epic", ["guild_master"], "cri", "AppelGuilde",
      "trois compagnons de guilde spectraux, 8 s, autour de l'ennemi vise (25 blocs) : chacun frappe toutes les secondes (40) ; allies a 15 blocs +15 % de degats.",
      "Rune épique de combat (Marchand, Dragon), rune du Chef de Guilde. Vous sonnez l'appel : trois compagnons de guilde spectraux apparaissent autour de l'ennemi visé (25 blocs) pour 8 s et frappent chaque seconde l'ennemi le plus proche d'eux (40 dégâts) ; vous et vos alliés à 15 blocs gagnez 15 % de dégâts." + SAFE,
      "Le sceau de la guilde, pressé dans la cire au bas de la page.", ("Damage", "Buff", "Duration", "Melee"), bal=(3, 3, 3, 0, 0, 0, 2, 3, 0, 1)),
    # ------------------------------------------------------------------ Legendaires (palier 2)
    R("Rune_AgeDOr", "Rune de l'Âge d'Or", "Lumiere", "Legendaire", ["prosperity_avatar"], "benir", "AgeOr",
      "20 s autour de vous (15 blocs) : allies +25 % de degats, +20 % de resistance, +2 % de PV/s ; toutes les 2 s, onde d'or : 120 a 8 blocs.",
      "Rune légendaire de lumière (Marchand, Dragon), rune de l'Avatar de la Prospérité. Un âge d'or s'ouvre autour de vous pendant 20 s : vos alliés à 15 blocs (vous compris) gagnent 25 % de dégâts, 20 % de résistance et 2 % de PV par seconde ; toutes les 2 s, une onde d'or part de vous : 120 dégâts aux ennemis à 8 blocs." + SAFE,
      "Une pièce frappée d'un soleil, cousue au centre du livre.", ("Buff", "Heal", "Damage", "Aoe"), bal=(2, 2, 3, 0, 0, 3, 3, 3, 0, 1), cible="soi"),
    R("Rune_ReglementDeComptes", "Rune du Règlement de Comptes", "Tenebres", "Legendaire", ["underworld_king"], "dagues_garde", "Reglement",
      "tous les ennemis a 20 blocs (10 au plus) sont designes ; 1,5 s plus tard, une lame d'ombre frappe chacun : 500, doubles sous 25 % de PV ; les survivants sont etourdis 2 s.",
      "Rune légendaire de ténèbres (Marchand, Dragon), rune du Roi des Bas-Fonds. Vous désignez tous les ennemis à 20 blocs (10 au plus) ; 1,5 s plus tard, une lame d'ombre règle chaque compte : 500 dégâts, le double sous 25 % de PV, et les survivants restent étourdis 2 s." + SAFE,
      "Une liste de noms, tous barrés sauf le dernier.", ("Damage", "Aoe"), bal=(3, 3, 1, 0, 2, 0, 3, 1, 0, 1), cible="zone"),
    R("Rune_ForgeDuMonde", "Rune de la Forge du Monde", "Feu", "Legendaire", ["world_forger"], "masse", "ForgeMonde",
      "forge ardente au point vise (25 blocs) : trois coups de marteau en 3 s, 300 a 6 blocs chacun, le dernier 700 et etourdit 2 s ; le sol brule 6 s (30 toutes les 0,5 s).",
      "Rune légendaire de feu (Marchand, Dragon), rune du Forgeron des Mondes. Vous allumez une forge au point visé (25 blocs) et la frappez trois fois en 3 s : 300 dégâts à 6 blocs à chaque coup, 700 au dernier qui étourdit 2 s ; le sol reste en fusion 6 s (30 dégâts toutes les 0,5 s)." + SAFE,
      "Une page roussie, marquée de l'empreinte d'une enclume.", ("Damage", "Aoe", "Elemental", "Duration"), bal=(3, 3, 2, 0, 2, 0, 3, 2, 0, 1), cible="zone"),
    # ------------------------------------------------------------------ Legendaires (palier 3)
    R("Rune_CorneDAbondance", "Rune de la Corne d'Abondance", "Lumiere", "Legendaire", ["avatar_de_l_abondance"], "benir", "CorneAbondance",
      "25 s, 20 blocs autour de vous : allies purges au depart, +3 % de PV et +2 % de mana par seconde ; toutes les 5 s, gerbe d'or sur l'ennemi le plus proche : 300 a 5 blocs.",
      "Rune légendaire de lumière (Marchand, Dragon), rune de l'Avatar de l'Abondance. La corne déborde pendant 25 s : vos alliés à 20 blocs (vous compris) sont purgés de leurs maux au départ puis regagnent 3 % de PV et 2 % de mana chaque seconde ; toutes les 5 s, une gerbe d'or éclate sur l'ennemi le plus proche (20 blocs) : 300 dégâts à 5 blocs." + SAFE,
      "Une corne remplie de fruits dorés, peinte jusque dans la marge.", ("Heal", "Buff", "Damage", "Aoe"), bal=(2, 3, 3, 0, 0, 3, 3, 2, 0, 0), cible="soi"),
    R("Rune_TaxeDeSang", "Rune de la Taxe de Sang", "Tenebres", "Legendaire", ["empereur_souterrain"], "livre", "TaxeSang",
      "15 s : chaque ennemi a 15 blocs perd 3 % de ses PV max par seconde (150 au plus) ; vous regagnez la moitie du preleve.",
      "Rune légendaire de ténèbres (Marchand, Dragon), rune de l'Empereur Souterrain. Pendant 15 s, l'impôt tombe : chaque ennemi à 15 blocs perd 3 % de ses PV max chaque seconde (150 au plus par seconde), et vous regagnez la moitié de ce qui est prélevé." + SAFE,
      "Un registre d'impôts écrit à l'encre rouge sombre.", ("Damage", "Duration", "Heal", "Aoe"), bal=(3, 2, 3, 0, 0, 2, 3, 3, 0, 0), cible="soi"),
    R("Rune_Creation", "Rune de la Création", "Terre", "Legendaire", ["forgeur_des_mondes"], "baton_long", "Creation",
      "fragment de monde au point vise (30 blocs) : rochers jaillissant a 8 blocs, 800 et etourdis 3 s ; ils restent 10 s : 60 par seconde et ralenti a 8 blocs.",
      "Rune légendaire de terre (Marchand, Dragon), rune du Forgeur des Mondes. Vous faites surgir un fragment de monde au point visé (30 blocs) : des rochers jaillissent sur 8 blocs, 800 dégâts aux ennemis, étourdis 3 s ; le fragment reste 10 s, et les ennemis qui s'y trouvent subissent 60 dégâts par seconde et sont ralentis." + SAFE,
      "Une carte d'un monde qui n'existe pas encore.", ("Damage", "Aoe", "Duration", "Physical"), bal=(3, 3, 3, 0, 3, 0, 3, 1, 1, 1), cible="zone"),
]

DIVINES = {"marchand_divin": ["Rune_GilgameshBabylon"], "roi_commerce": ["Rune_GilgameshBabylon"],
           "demi_marchand": ["Rune_GilgameshBabylon"], "demi_commercant": ["Rune_GilgameshBabylon"]}
