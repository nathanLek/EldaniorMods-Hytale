"""Runes des maisons nobles (2026-12-15, docs/plan-familles.md) : une seule competence par maison, hors Empire Luo.

Chaque rune s'apprend dans le manuel de sa maison (Eldanior_Mouvement_<Maison>_01, scripts/familles/gen_manuels_maisons.py),
remis a l'entree dans la famille (FamilyMovements + LuoManuels.welcome) ; seuls les membres de la maison peuvent la lire
et l'utiliser (RuneManager.canUseRune), quelle que soit leur classe. Jamais de butin ni de parchemin ("loot": {}).
Toutes Epiques : 300 mana, 120 s de recharge (rune_rules.json).
"""
from common import R, SAFE

CLS = "all"
FAM = "Maisons"
PAGE_SUFFIX = " Rune de maison : réservée aux membres de la famille, toutes classes."
EXTRA = {"loot": {}}                          # gen_familles.spec_of : champs ajoutes a chaque fiche
MANUAL = {                                    # rune -> maison (manuel Eldanior_Mouvement_<Maison>_01)
    "Rune_LameAuraCeleste": "Runkandel", "Rune_EditCouronne": "Eldanior", "Rune_OrbesSources": "Zippel",
    "Rune_TributMarquis": "Valmontis", "Rune_VoileDeFer": "Ironveil", "Rune_CriCentLames": "Warbane",
    "Rune_RempartDeGivre": "Frostguard", "Rune_FilsArcane": "Spellweave", "Rune_LettreDeCredit": "Goldcrest",
    "Rune_RouteDeLaSoie": "Silkroad",
}

RUNES = [
    R("Rune_LameAuraCeleste", "Rune de la Lame d'Aura Céleste", "Combat", "Epic", [], "epee_saut", "LameAuraCeleste",
      "lame d'aura verticale qui file 20 blocs droit devant : 320 degats a chaque ennemi traverse, x2 contre les dragons, brulure 3 s.",
      "Rune épique de combat, rune de la maison Runkandel. Vous chargez votre épée d'aura céleste et libérez une lame d'énergie "
      "dressée qui file 20 blocs droit devant vous et traverse tout : 320 dégâts à chaque ennemi touché, doublés contre les dragons, "
      "puis 3 s de brûlure céleste (15 dégâts toutes les 0,5 s)." + SAFE,
      "Le manuel des tueurs de dragons, relié de cuir écarlate. Une écaille d'or est glissée entre les pages.",
      ("Damage", "Projectile", "Physical"), bal=(3, 3, 1, 0, 0, 0, 2, 1, 0, 1), cible="ligne"),
    R("Rune_EditCouronne", "Rune de l'Édit de la Couronne", "Lumiere", "Epic", [], "benir", "EditCouronne",
      "decret royal a 10 blocs : ennemis 250 degats sacres et ralentis 3 s ; allies +20 % de degats et -20 % de degats subis 8 s.",
      "Rune épique de lumière, rune de la maison Eldanior. Vous proclamez un édit de la Couronne d'Aube : les ennemis à 10 blocs "
      "subissent 250 dégâts sacrés et sont ralentis 3 s ; vous et vos alliés à 10 blocs gagnez 20 % de dégâts et 20 % de dégâts "
      "subis en moins pendant 8 s." + SAFE,
      "Un rouleau scellé de pourpre, frappé de la couronne. Le sceau est encore tiède.",
      ("Damage", "Buff", "Aoe", "Duration"), bal=(2, 2, 2, 0, 1, 2, 3, 1, 0, 0)),
    R("Rune_OrbesSources", "Rune des Orbes des Sources", "Espace", "Epic", [], "baton", "OrbesSources",
      "5 orbes arcaniques en orbite 12 s ; chacun fond sur un ennemi a 12 blocs (110 degats) et rend 3 % de mana.",
      "Rune épique d'espace, rune de la maison Zippel. Cinq orbes puisés aux Sources Arcanes gravitent autour de vous pendant "
      "12 s. Toutes les 0,8 s, un orbe fond sur l'ennemi le plus proche à 12 blocs : 110 dégâts, et l'orbe consumé vous rend "
      "3 % de votre mana." + SAFE,
      "Un traité de l'Académie de Magie, ses marges couvertes de calculs d'orbites.",
      ("Damage", "Duration", "Projectile", "Elemental"), bal=(2, 2, 2, 0, 0, 0, 2, 2, 0, 0)),
    R("Rune_TributMarquis", "Rune du Tribut du Marquis", "Combat", "Epic", [], "epee", "TributMarquis",
      "marque 5 ennemis a 14 blocs 10 s : vos coups sur eux +30 % et vous rendent 20 % des degats ; fin : eclat d'or de 200 degats.",
      "Rune épique de combat, rune de la maison Valmontis. Vous imposez un tribut aux cinq ennemis les plus proches (14 blocs) "
      "pendant 10 s : vos coups sur eux infligent 30 % de dégâts en plus et vous rendent 20 % des dégâts infligés en PV. À la "
      "fin, chaque ennemi encore marqué paie sa dette : un éclat d'or de 200 dégâts." + SAFE,
      "Un registre de comptoir Valmontis. Chaque nom y est suivi d'une somme, et d'une date.",
      ("Damage", "Duration", "Melee"), bal=(2, 2, 2, 0, 0, 1, 2, 1, 0, 1)),
    R("Rune_VoileDeFer", "Rune du Voile de Fer", "Terre", "Epic", [], "garde", "VoileFer",
      "8 s : vous -50 %, allies a 6 blocs -30 % de degats subis ; chaque seconde, les ennemis a 3 blocs sont repousses (90 degats).",
      "Rune épique de terre, rune de la maison Ironveil. Le Voile de Fer de Ser Aldric se referme sur vous pendant 8 s : vous "
      "subissez 50 % de dégâts en moins et vos alliés à 6 blocs 30 % en moins. Chaque seconde, le voile repousse les ennemis à "
      "3 blocs de vous : 90 dégâts et un fort recul." + SAFE,
      "Un manuel d'armurier, aux pages raides comme de la tôle.",
      ("Buff", "Duration", "Physical"), bal=(1, 1, 2, 0, 1, 3, 2, 2, 0, 0), cible="soi"),
    R("Rune_CriCentLames", "Rune du Cri des Cent Lames", "Combat", "Epic", [], "cri", "CentLames",
      "cri a 10 blocs : 200 degats, ennemis entraves 3 s ; vous +25 % de degats 8 s, +5 % par ennemi touche (+50 % max).",
      "Rune épique de combat, rune de la maison Warbane. Vous poussez le cri de guerre qui mit fin à la Guerre des Cent Lames : "
      "les ennemis à 10 blocs subissent 200 dégâts et sont entravés 3 s par la terreur. Pendant 8 s, vous gagnez 25 % de dégâts, "
      "plus 5 % par ennemi touché par le cri (50 % au plus)." + SAFE,
      "Une page arrachée à une chronique de guerre, tachée de sang sec.",
      ("Damage", "Buff", "Aoe", "Duration"), bal=(2, 2, 1, 0, 2, 0, 3, 1, 0, 0)),
    R("Rune_RempartDeGivre", "Rune du Rempart de Givre", "Glace", "Epic", [], "baton", "RempartGivre",
      "mur de glace de 9 blocs de large et 3 de haut devant vous 10 s ; ennemis a 3 blocs du mur : 220 degats et geles 2 s.",
      "Rune épique de glace, rune de la maison Frostguard. Vous élevez à 4 blocs devant vous un rempart de vraie glace, large de "
      "9 blocs et haut de 3, pendant 10 s. À son apparition, les ennemis à 3 blocs du mur subissent 220 dégâts et sont gelés sur "
      "place 2 s. La glace fond ensuite et le terrain revient tel qu'il était." + SAFE,
      "Un grimoire des mages-boucliers, froid au toucher même au cœur de l'été.",
      ("Damage", "Duration", "Elemental"), bal=(2, 1, 2, 0, 2, 2, 2, 1, 2, 1), cible="zone"),
    R("Rune_FilsArcane", "Rune des Fils d'Arcane", "Spatial", "Epic", [], "livre", "FilsArcane",
      "lie 6 ennemis a 15 blocs 8 s : 25 degats / 0,5 s ; chacun de vos coups sur un ennemi lie se repercute a 40 % sur les autres.",
      "Rune épique spatiale, rune de la maison Spellweave. Vous tissez des fils d'arcane entre les six ennemis les plus proches "
      "(15 blocs) pendant 8 s : ils subissent 25 dégâts toutes les 0,5 s, et chacun de vos coups sur l'un d'eux se répercute sur "
      "tous les autres à 40 % de ses dégâts." + SAFE,
      "Un carnet de Seraphina Spellweave : des sorts entrelacés comme les fils d'une tapisserie.",
      ("Damage", "Duration", "Elemental"), bal=(2, 2, 2, 0, 0, 0, 3, 2, 0, 1)),
    R("Rune_LettreDeCredit", "Rune de la Lettre de Crédit", "Lumiere", "Epic", [], "benir", "LettreCredit",
      "rend 40 % PV et mana a vous et aux allies a 10 blocs ; a rembourser 10 s plus tard (20 % PV) sauf si vous tuez un ennemi d'ici la.",
      "Rune épique de lumière, rune de la maison Goldcrest. La Grande Banque vous fait crédit : vous et vos alliés à 10 blocs "
      "récupérez aussitôt 40 % de vos PV et de votre mana. Dix secondes plus tard, la dette tombe : chacun perd 20 % de ses PV "
      "actuels (jamais mortel)… sauf si vous avez achevé un ennemi entre-temps : la dette est alors effacée et vous gagnez 10 % "
      "de PV de plus." + SAFE,
      "Une lettre de crédit signée d'Aurelius Goldcrest, payable au porteur.",
      ("Heal", "Buff", "Duration"), bal=(0, 2, 2, 0, 0, 2, 2, 1, 0, 2), cible="allies"),
    R("Rune_RouteDeLaSoie", "Rune de la Route de la Soie", "Air", "Epic", [], "lancer", "RouteSoie",
      "route de vent de 24 blocs devant vous 8 s : allies dessus hate forte et -20 % de degats ; ennemis ralentis et 30 / 0,5 s.",
      "Rune épique d'air, rune de la maison Silkroad. Vous ouvrez une route de vent large de 4 blocs, sur 24 blocs devant vous, "
      "pendant 8 s : vous et vos alliés qui la suivez gagnez une hâte forte et 20 % de dégâts subis en moins ; les ennemis qui "
      "s'y trouvent sont ralentis et subissent 30 dégâts toutes les 0,5 s." + SAFE,
      "Une carte de caravanier, tracée à l'encre de soie. Les routes y bougent quand on ne les regarde pas.",
      ("Buff", "Duration", "Damage"), bal=(1, 3, 2, 2, 1, 1, 2, 1, 0, 0), cible="zone"),
]
