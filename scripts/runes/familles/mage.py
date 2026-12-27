"""Runes des trois dernieres classes Legendaires du Mage (2026-12-15), feuille de route references/mage-roadmap.md :
Prophete Absolu, Oracle Divin, Voix de l'Eternel (Epique / Unique / Legendaire chacune). Mecaniques distinctes des runes
existantes (Presage, Revelation, Prophetie, Sentence, Retour en Arriere, Distorsion, Nuage d'Orage, Echos du Passe,
Surregime, et la rune du Clerc Jugement Divin). Classes Divines du Mage : runes Divines existantes, aucune nouvelle."""
from common import R, SAFE

CLS = "mage, dragon"
FAM = "Mage"

RUNES = [
    # ------------------------------------------------------------------ Prophete Absolu
    R("Rune_VerbeTonnant", "Rune du Verbe Tonnant", "Foudre", "Epic", ["prophete_absolu"], "livre_onde", "VerbeTonnant",
      "cone de 12 blocs : 250 de foudre et etourdis 1,5 s ; 1 s apres, l'echo de la parole : 120 de plus aux memes.",
      "Rune épique de foudre (Mage, Dragon), rune du Prophète Absolu. Votre parole tonne devant vous sur 12 blocs : les ennemis du cône subissent 250 dégâts de foudre et restent étourdis 1,5 s ; une seconde plus tard, l'écho de votre parole les frappe encore de 120." + SAFE,
      "Une seule ligne d'écriture, si appuyée qu'elle a percé la page.", ("Damage", "Aoe", "Elemental"), bal=(3, 2, 0, 0, 2, 0, 2, 1, 0, 0)),
    R("Rune_DecretAbsolu", "Rune du Décret Absolu", "Temps", "Unique", ["prophete_absolu"], "livre", "DecretAbsolu",
      "les 6 ennemis les plus proches (15 blocs) sont lies a leur place 12 s : toutes les 3 s, ramenes la ou le decret les a trouves, 100 et figes 0,5 s.",
      "Rune unique de temps (Mage, Dragon), rune du Prophète Absolu. Vous décrétez l'instant : les 6 ennemis les plus proches (15 blocs) sont liés à l'endroit où ils se tiennent pendant 12 s ; toutes les 3 s, le temps les ramène là où le décret les a trouvés, leur inflige 100 dégâts et les fige 0,5 s." + SAFE,
      "Un décret scellé, la date écrite avant même la signature.", ("Damage", "Duration"), bal=(2, 2, 3, 0, 3, 0, 2, 2, 0, 1)),
    R("Rune_JugementCeleste", "Rune du Jugement Céleste", "Lumiere", "Legendaire", ["prophete_absolu"], "baton_long", "JugementCeleste",
      "colonne celeste 10 s au point vise (30 blocs), que vous guidez du regard : 120 toutes les 0,5 s a 3,5 blocs et aveugles ; a la fin, 800 a 8 blocs.",
      "Rune légendaire de lumière (Mage, Dragon), rune du Prophète Absolu. Une colonne céleste descend au point visé (30 blocs) pendant 10 s et suit votre regard (8 blocs par seconde) : toutes les 0,5 s, 120 dégâts aux ennemis à 3,5 blocs, aveuglés au passage ; quand elle s'éteint, le ciel s'abat : 800 dégâts à 8 blocs." + SAFE,
      "Un rayon tiré à la règle du haut au bas de la page.", ("Damage", "Aoe", "Duration", "Elemental"), bal=(3, 3, 2, 0, 1, 0, 2, 3, 0, 2), cible="zone"),
    # ------------------------------------------------------------------ Oracle Divin
    R("Rune_OeilDivin", "Rune de l'Œil Divin", "Lumiere", "Epic", ["oracle_divin"], "benir", "OeilDivin",
      "10 s, un oeil au-dessus de vous : ennemis a 25 blocs +20 % de degats subis ; toutes les 2 s, rayon sur l'ennemi le plus proche : 80 et aveugle 1 s.",
      "Rune épique de lumière (Mage, Dragon), rune de l'Oracle Divin. Un œil divin s'ouvre au-dessus de vous pendant 10 s : rien ne lui échappe, et les ennemis à 25 blocs subissent 20 % de dégâts en plus ; toutes les 2 s, il darde un rayon sur l'ennemi le plus proche : 80 dégâts et aveuglé 1 s." + SAFE,
      "Un œil grand ouvert, cerclé de rayons.", ("Damage", "Buff", "Duration", "Elemental"), bal=(2, 3, 2, 0, 1, 0, 2, 2, 0, 0), cible="soi"),
    R("Rune_FinEtCommencement", "Rune de la Fin et du Commencement", "Temps", "Unique", ["oracle_divin"], "baton", "FinCommencement",
      "la Fin au point vise (20 blocs), le Commencement a vos pieds, 10 s, rayon 7 : ennemis pres de la Fin 3 % de PV max/s et ralentis ; allies pres du Commencement +3 % de PV/s et +2 % de mana/s ; a la fin, 400 a la Fin, allies purges.",
      "Rune unique de temps (Mage, Dragon), rune de l'Oracle Divin. Vous posez la Fin au point visé (20 blocs) et le Commencement à vos pieds pour 10 s (7 blocs chacun) : près de la Fin, les ennemis vieillissent (3 % de leurs PV max par seconde, bornés) et ralentissent ; près du Commencement, vos alliés regagnent 3 % de PV et 2 % de mana par seconde. Quand le temps s'achève, la Fin s'effondre (400 dégâts) et le Commencement purge vos alliés." + SAFE,
      "Un alpha et un oméga enlacés, l'encre de l'un plus fraîche.", ("Damage", "Heal", "Duration", "Aoe"), bal=(2, 2, 3, 0, 1, 2, 3, 2, 0, 1), cible="zone"),
    R("Rune_Supercellule", "Rune de la Supercellule", "Foudre", "Legendaire", ["oracle_divin"], "baton_long", "Supercellule",
      "20 s, un orage geant vous suit (rayon 18) : eclairs sur les ennemis de plus en plus serres (1 s puis 0,3 s), 90 et foudroyes ; toutes les 5 s, decharge : 200 a tous.",
      "Rune légendaire de foudre (Mage, Dragon), rune de l'Oracle Divin. Une supercellule se forme au-dessus de vous et vous suit pendant 20 s (18 blocs) : ses éclairs tombent sur les ennemis, d'abord chaque seconde puis toutes les 0,3 s à mesure qu'elle grossit (90 dégâts, foudroyés) ; toutes les 5 s, elle se décharge d'un coup : 200 dégâts à tous les ennemis sous l'orage." + SAFE,
      "Une enclume de nuages dessinée au fusain, zébrée de blanc.", ("Damage", "Aoe", "Duration", "Elemental"), bal=(3, 3, 3, 0, 1, 0, 3, 3, 0, 0), cible="soi"),
    # ------------------------------------------------------------------ Voix de l'Eternel
    R("Rune_Murmure", "Rune du Murmure", "Tenebres", "Epic", ["voix_de_l_eternel"], "livre", "Murmure",
      "murmure a l'ennemi vise (20 blocs) : il passe d'ennemi en ennemi (6 blocs) toutes les 1,5 s, 6 au plus : 120 de tenebres et peur 2 s a chacun.",
      "Rune épique de ténèbres (Mage, Dragon), rune de la Voix de l'Éternel. Vous murmurez un secret à l'ennemi visé (20 blocs) : il subit 120 dégâts et fuit, saisi de peur 2 s, puis le murmure passe à l'ennemi le plus proche (6 blocs) toutes les 1,5 s, six victimes au plus, jamais deux fois la même." + SAFE,
      "Quelques mots écrits si petit qu'il faut approcher la page.", ("Damage", "Elemental"), bal=(2, 2, 2, 0, 2, 0, 2, 1, 0, 0)),
    R("Rune_ChantEternel", "Rune du Chant Éternel", "Lumiere", "Unique", ["voix_de_l_eternel"], "benir", "ChantEternel",
      "15 s, allies a 15 blocs +1 % de PV/s ; un couplet toutes les 3 s, en boucle : purge et +8 % de PV, puis 150 aux ennemis a 10 blocs, puis +20 % de degats 3 s.",
      "Rune unique de lumière (Mage, Dragon), rune de la Voix de l'Éternel. Vous entonnez le chant éternel pendant 15 s : vos alliés à 15 blocs (vous compris) regagnent 1 % de PV par seconde, et toutes les 3 s un couplet s'élève, toujours dans le même ordre : le premier purge et soigne de 8 %, le deuxième frappe les ennemis à 10 blocs (150), le troisième donne 20 % de dégâts pendant 3 s." + SAFE,
      "Une portée sans fin qui fait le tour de la page.", ("Heal", "Buff", "Damage", "Duration"), bal=(2, 2, 3, 0, 0, 2, 3, 2, 0, 1), cible="allie"),
    R("Rune_EchoDeLEternite", "Rune de l'Écho de l'Éternité", "Temps", "Legendaire", ["voix_de_l_eternel"], "baton_long", "EchoEternite",
      "20 s, une cloche sonne toutes les 4 s (20 blocs) : chaque ennemi resubit 40 % des PV perdus depuis le glas precedent (100 a 1 200) ; vos allies regagnent 40 % des PV perdus.",
      "Rune légendaire de temps (Mage, Dragon), rune de la Voix de l'Éternel. La cloche de l'éternité sonne cinq fois en 20 s, une fois toutes les 4 s, et le passé résonne sur 20 blocs : chaque ennemi subit de nouveau 40 % des PV qu'il a perdus depuis le glas précédent (100 au moins, 1 200 au plus), et chacun de vos alliés regagne 40 % des PV qu'il a perdus dans le même temps." + SAFE,
      "Une cloche dessinée cinq fois, chaque trait plus pâle.", ("Damage", "Heal", "Aoe", "Duration"), bal=(3, 3, 3, 0, 0, 2, 3, 2, 0, 2), cible="zone"),
]

DIVINES = {
    "avatar_arcanique": ["Rune_CourrouxMuspelheim"],
    "dieu_des_arcanes": ["Rune_AbimeChaos"],
    "demi_arcane": ["Rune_PorteNiflheim"],
    "demi_mage": ["Rune_SablierChronos"],
}
