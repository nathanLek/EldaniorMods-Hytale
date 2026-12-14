"""Effets de statut du mod Eldanior (2026-11-29) : malédictions et effets de combat.

Source unique : ce fichier. Le générateur (gen_statuts.py) écrit
  - src/main/java/com/eldanior/system/statuts/StatutType.java      (enum, ne pas éditer à la main)
  - src/main/resources/Server/Entity/Effects/Statuts/Eld_Statut_<Nom>.json   (icône, teinte, particules, capacités bloquées)
  - src/main/resources/Common/UI/StatusEffects/Eldanior/Statut_<Nom>.png     (icône 128 px, emblème propre à chaque statut)
  - docs/statuts.md                                               (liste lisible)

Mécanique (Java, package statuts) :
  - un statut posé sur un joueur est gardé dans sa sauvegarde (PlayerLevelData, clé Statuts) avec son heure de fin réelle et
    son nombre de cumuls : il continue de s'écouler hors ligne ;
  - les malédictions durent longtemps et la purification ordinaire (Sang Pur, potions) ne les lève pas ; les effets de combat
    sont courts, cumulables, et Sang Pur les retire ;
  - sur un monstre, seul l'effet visuel (et ses capacités bloquées) est posé : les monstres n'ont pas de stats Eldanior.

Valeurs : pourcentages par cumul. stats = {nom StatConfig ou "ALL": %} (négatif = malus).
Sources (objets, runes, monstres, boss) : plus tard (docs/a-faire.md). Pour l'instant : /es statut donner|retirer|liste (admin).
"""

MALEDICTION, COMBAT = "MALEDICTION", "COMBAT"

# Couleurs des catégories (teinte des icônes)
COULEUR = {MALEDICTION: (150, 70, 220), COMBAT: (215, 70, 55)}


class S:
    def __init__(self, ident, nom, cat, duree, desc, emblem, cumuls=1, stats=None, recus=0, infliges=0, soins=0,
                 mana_regen=0, cout_runes=0, xp=0, silence=False, sans_attaque=False, dot=0, dot_cause="Physical",
                 contagion=0, fin_pv=0, pertes_mort=1.0, gel=0, endurance_s=0, elements=(), element_pct=0,
                 source_seule=False, teinte=("#2a0040", "#7a30c0"), particules=(), ecran=None, bloque=(),
                 vitesse=None):
        self.id, self.nom, self.cat, self.duree, self.desc, self.emblem = ident, nom, cat, duree, desc, emblem
        self.cumuls, self.stats = cumuls, dict(stats or {})
        self.recus, self.infliges, self.soins, self.mana_regen = recus, infliges, soins, mana_regen
        self.cout_runes, self.xp, self.silence, self.sans_attaque = cout_runes, xp, silence, sans_attaque
        self.dot, self.dot_cause, self.contagion, self.fin_pv = dot, dot_cause, contagion, fin_pv
        self.pertes_mort, self.gel, self.endurance_s = pertes_mort, gel, endurance_s
        self.elements, self.element_pct, self.source_seule = list(elements), element_pct, source_seule
        self.teinte, self.particules, self.ecran, self.bloque = teinte, list(particules), ecran, list(bloque)
        self.vitesse = vitesse   # multiplicateur de vitesse du moteur (HorizontalSpeedMultiplier), None = aucun


CURSE = ("#1a0030", "#6a2aa8")
STATUTS = [
    # ===================================================================================== MALÉDICTIONS
    S("FAIBLESSE", "Malédiction de Faiblesse", MALEDICTION, 1800, "-10 % sur toutes les stats par cumul (3 au plus).",
      "faiblesse", cumuls=3, stats={"ALL": -10}, teinte=CURSE),
    S("FRAGILITE", "Malédiction de Fragilité", MALEDICTION, 1200, "+15 % de dégâts reçus.", "fragilite",
      recus=15, teinte=CURSE),
    S("SANG_MAUDIT", "Sang Maudit", MALEDICTION, 1200, "Régénération de vie et soins des passifs -50 %.", "sang_maudit",
      soins=-50, teinte=("#300008", "#8a1030"), particules=["Corrupted_Bubbles"]),
    S("MANA_FELE", "Mana Fêlé", MALEDICTION, 1200, "Régénération de mana -50 %, les runes coûtent 25 % de mana en plus.",
      "mana_fele", mana_regen=-50, cout_runes=25, teinte=("#001030", "#3050c0")),
    S("SILENCE", "Malédiction du Silence", MALEDICTION, 60, "Impossible de lancer une rune.", "silence",
      silence=True, teinte=CURSE),
    S("OUBLI", "Malédiction de l'Oubli", MALEDICTION, 3600, "-30 % d'expérience gagnée.", "oubli", xp=-30, teinte=CURSE),
    S("MALCHANCE", "Malédiction de Malchance", MALEDICTION, 1800,
      "Chance de critique, esquive automatique et chance de butin divisées par deux.", "malchance",
      stats={"LUCK_CRITICAL": -50, "DODGE_CHANCE": -50, "LUCK_LOOT": -50}, teinte=CURSE),
    S("FARDEAU", "Malédiction du Fardeau", MALEDICTION, 1200,
      "Vitesse et saut -20 %, l'endurance fond (2 % du maximum par seconde).", "fardeau",
      stats={"AGILITY_SPEED": -20, "AGILITY_JUMP": -20}, endurance_s=2, teinte=CURSE),
    S("SCEAU_MORT", "Sceau de Mort", MALEDICTION, 120,
      "À la fin de la durée, dégâts égaux à 50 % de la vie maximale, sauf si le sceau a été levé avant.", "sceau_mort",
      fin_pv=50, teinte=("#000000", "#3a3a3a"), particules=["Smoke_Black"]),
    S("PESTE", "Peste", MALEDICTION, 600,
      "Perd 0,5 % de sa vie maximale par seconde et contamine les joueurs à moins de 4 blocs.", "peste",
      dot=0.5, dot_cause="Poison", contagion=4, teinte=("#203000", "#6a8a10"), particules=["Weather_Posion_Smoke"]),
    S("PILLARD", "Malédiction du Pillard", MALEDICTION, 3600,
      "À la mort, deux fois plus d'objets laissés dans le corps.", "pillard", pertes_mort=2.0, teinte=CURSE),
    # ===================================================================================== EFFETS DE COMBAT
    S("AFFAIBLI", "Affaibli", COMBAT, 15, "-10 % de Force par cumul (3 au plus).", "affaibli",
      cumuls=3, stats={"STRENGTH_DAMAGE": -10}, teinte=("#301000", "#a05020")),
    S("RALENTI", "Ralenti", COMBAT, 10, "-10 % de vitesse, de saut et d'esquive par cumul (3 au plus).", "ralenti",
      cumuls=3, stats={"AGILITY_SPEED": -10, "AGILITY_JUMP": -10, "DODGE_CHANCE": -10}, teinte=("#202030", "#707090")),
    S("EPUISE", "Épuisé", COMBAT, 15, "-10 % d'endurance et de défense par cumul (3 au plus).", "epuise",
      cumuls=3, stats={"ENDURANCE": -10, "ENDURANCE_DEFENSE": -10}, teinte=("#302000", "#a08020")),
    S("EMBRUME", "Esprit Embrumé", COMBAT, 15, "-10 % de mana maximal et de régénération de mana par cumul (3 au plus).",
      "embrume", cumuls=3, stats={"INTELLIGENCE": -10}, mana_regen=-10, teinte=("#101030", "#5060a0")),
    S("ARMURE_BRISEE", "Armure Brisée", COMBAT, 12, "+8 % de dégâts reçus par cumul (3 au plus).", "armure_brisee",
      cumuls=3, recus=8, teinte=("#202020", "#808080")),
    S("SAIGNEMENT", "Saignement", COMBAT, 8,
      "Perd 1 % de sa vie maximale par seconde par cumul (3 au plus), soins -25 %.", "saignement",
      cumuls=3, dot=1.0, soins=-25, teinte=("#400000", "#c01010")),
    S("GEL", "Gel progressif", COMBAT, 6, "-8 % de vitesse par cumul ; au 5e cumul, gelé 2 secondes.", "gel",
      cumuls=5, stats={"AGILITY_SPEED": -8}, gel=5, teinte=("#80c0ff", "#ffffff"), particules=["Effect_Snow"]),
    S("PEUR", "Peur", COMBAT, 4, "Attaque impossible et vitesse -30 %.", "peur", sans_attaque=True,
      stats={"AGILITY_SPEED": -30}, teinte=("#101010", "#504070"), bloque=["Primary", "Secondary", "Ability1", "Ability3"]),
    S("DESARME", "Désarmé", COMBAT, 3, "L'attaque principale est bloquée.", "desarme", bloque=["Primary"],
      teinte=("#202020", "#a0a0a0")),
    S("AVEUGLE", "Aveuglé", COMBAT, 6, "La vue s'assombrit.", "aveugle", ecran="ScreenEffects/Nyx_Night.png",
      teinte=("#000000", "#202020")),
    S("EXPOSE", "Exposé", COMBAT, 10, "+20 % de dégâts reçus de celui qui a posé l'effet.", "expose",
      recus=20, source_seule=True, teinte=("#402000", "#ffa020")),
    S("VULN_FEU", "Vulnérable au feu", COMBAT, 15, "+25 % de dégâts de feu reçus.", "vuln_feu",
      elements=["Fire", "Burn", "Lava", "Flame"], element_pct=25, teinte=("#401000", "#ff6010")),
    S("VULN_GLACE", "Vulnérable au froid", COMBAT, 15, "+25 % de dégâts de glace reçus.", "vuln_glace",
      elements=["Ice", "Frost", "Freez", "Cold", "Snow"], element_pct=25, teinte=("#003040", "#40c0ff")),
    S("VULN_FOUDRE", "Vulnérable à la foudre", COMBAT, 15, "+25 % de dégâts de foudre reçus.", "vuln_foudre",
      elements=["Lightning", "Thunder", "Electric", "Shock"], element_pct=25, teinte=("#303000", "#ffff40")),
]
