"""Arbres de talents v2 (2026-12-02) : un arbre par classe parente (Guerrier, Mage, Archer, Assassin, Marchand).

v1 (le matin) : 3 colonnes x 5 paliers de stats, 63 rangs, 1 point / 5 niveaux. Vu en jeu : « je remplis tout l'arbre et il
me reste 141 points ; plus d'effets ; des competences reliees par des branches pour donner un chemin a son developpement ».

v2 :
  - CHEMINS : chaque branche est un graphe de 10 talents sur 7 paliers (TOPO, le meme pour toutes les branches) :
        I        a                 un talent exige au moins 1 rang dans UN de ses parents ;
        II     b   c               l'ultime (palier VII) exige son parent au rang maximal ;
        III    d   e               chaque palier exige aussi des points depenses dans l'arbre (TIER_REQ).
        IV       f      <- les deux chemins se rejoignent
        V      g   h
        VI       i      <- et encore
        VII      j      (ultime)
  - EFFETS : stats (comme v1) ET rangs de vrais passifs (« P:NOM ») : chaque rang du talent ajoute un rang du passif, en plus
    de celui appris ou donne par la classe (plafonne au rang maximal du passif). Tous les effets des passifs s'appliquent
    (vol de vie, execution, contre-attaque, epines, tourbillon, etourdissement, butin, or, XP...).
  - POINTS : 1 point tous les 10 niveaux (99 au niveau 999) pour 126 rangs par arbre : on ne peut plus tout prendre.

v3 (2026-12-03, « ajoute 1 ou 2 paliers pour beaucoup d'options de personnalisation ») : 9 paliers, 16 talents par branche
(NEW ci-dessous, 6 par branche, inseres dans l'ordre TOPO ; les 10 anciens gardent leur id, donc les rangs deja pris) :
        I          a
        II       b   c
        III    d   e   f        <- trois voies
        IV         g            <- jonction
        V        h   i
        VI     j   k   l        <- trois voies
        VII        m            <- jonction
        VIII     n   o
        IX         p            (ultime : n OU o au rang maximal)
    204 rangs par arbre pour 99 points au niveau 999 : environ la moitie d'un arbre.

v4 (2026-12-07, « ne pas afficher l'arbre dans la fenetre de classes : une icone d'arbre, et l'arbre plein ecran avec la case
de la classe au milieu et 4 directions ») : 4 branches en croix (0 haut, 1 droite, 2 bas, 3 gauche) de 14 talents sur 7
paliers (TOPO plus bas) ; 4e branche dans FOURTH. Les ids (famille.branche.nom) des talents gardes ne changent pas.

Ecrit : src/main/java/com/eldanior/system/classes/talents/TalentCatalog.java (constantes, NE PAS modifier a la main) et
src/main/resources/eldanior/talents.json (les arbres, lus par TalentCatalog depuis le 2026-12-23).
Le gabarit de l'arbre (scripts/system/gen_pages_ui.py, tree_view) lit TOPO et la mise en page ici.
Usage : python3 scripts/classes/talents.py
"""
import json
import os, re, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "..")
OUT = os.path.join(ROOT, "src", "main", "java", "com", "eldanior", "system", "classes", "talents", "TalentCatalog.java")
OUT_JSON = os.path.join(ROOT, "src", "main", "resources", "eldanior", "talents.json")
PASSIVES = os.path.join(ROOT, "src", "main", "java", "com", "eldanior", "system", "skills", "skillsInteraction", "PassiveSkill.java")
GAME = os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest/Assets.zip")

LEVELS_PER_POINT = 10
# v4 (2026-12-07, « l'arbre plein ecran, la case de la classe au milieu et 4 directions ») : 4 branches en croix autour de
# la classe (haut, droite, bas, gauche) ; chaque branche a 7 paliers (deux losanges) pour tenir dans la hauteur de l'ecran :
#         I          a
#         II       b   c
#         III    d   e   f
#         IV       h   i            (g et m de la v3 retires : leurs points sont rendus, ils servent a la 4e branche)
#         V      j   k   l
#         VI       n   o
#         VII        p            (ultime : n OU o au rang maximal)
TIERS = 7
TIER_REQ = [0, 4, 10, 18, 28, 42, 60]           # points depenses dans l'arbre pour ouvrir chaque palier
BRANCHES = 4
# (palier, colonne 0-2, parents) des 14 talents d'une branche, dans l'ordre a b c d e f h i j k l n o p
TOPO = [(0, 1, []),                                            # a
        (1, 0, [0]), (1, 2, [0]),                              # b c
        (2, 0, [1]), (2, 1, [1, 2]), (2, 2, [2]),              # d e f
        (3, 0, [3, 4]), (3, 2, [4, 5]),                        # h i
        (4, 0, [6]), (4, 1, [6, 7]), (4, 2, [7]),              # j k l
        (5, 0, [8, 9]), (5, 2, [9, 10]),                       # n o
        (6, 1, [11, 12])]                                      # p (ultime)
RANKS = [5, 5, 5, 5, 3, 5, 5, 5, 5, 3, 5, 5, 5, 1]             # rang maximal par position (62 par branche, 248 par arbre)
# v3 : place des 10 talents v2 (a..j) dans le dessin a 16 talents, et des 6 nouveaux (NEW : e, j, l, m, n, o) ;
# V3_DROP = places g et m de la v3, retirees en v4 (V3_KEEP = les 14 autres, dans l'ordre de TOPO v4)
OLD_AT = [0, 1, 2, 3, 5, 6, 7, 8, 10, 15]
NEW_AT = [4, 9, 11, 12, 13, 14]
V3_DROP = (6, 12)
V3_KEEP = [k for k in range(16) if k not in V3_DROP]
# embleme de la case centrale (objet affiche) par famille
EMBLEM = {"guerrier": "Weapon_Longsword_Iron", "mage": "Weapon_Staff_Crystal_Flame", "archer": "Weapon_Shortbow_Adamantite",
          "assassin": "Weapon_Daggers_Mithril", "marchand": "Elda_Imperial_Coins"}

# valeur par rang : ordinaire / ultime
VAL = {"VIT": (6, 30), "INT": (6, 30), "END": (6, 30), "STR": (6, 30), "AGI": (6, 30), "LCK": (6, 30),
       "CRIT": (1.0, 4.0), "DODGE": (0.6, 3.0), "DEF": (1.0, 5.0), "DMG": (2.0, 10.0), "SPEED": (0.015, 0.06)}
WORD = {"VIT": "Vitalité", "INT": "Intelligence", "END": "Endurance", "STR": "Force", "AGI": "Agilité", "LCK": "Chance"}
ICON = {"VIT": "Potion_Health_Greater", "INT": "Potion_Mana", "END": "Potion_Stamina", "STR": "Weapon_Battleaxe_Iron",
        "AGI": "Armor_Leather_Light_Legs", "LCK": "Elda_Gold_Coins", "CRIT": "Rock_Gem_Ruby", "DODGE": "Ingredient_Feathers_Light",
        "DEF": "Weapon_Shield_Iron", "DMG": "Weapon_Longsword_Iron", "SPEED": "Armor_Iron_Legs"}
THEME_ICON = {"ATTAQUE": "Weapon_Longsword_Iron", "MAGIE": "Weapon_Staff_Crystal_Flame", "DEFENSE": "Weapon_Shield_Iron",
              "VIE": "Potion_Health_Greater", "ENDURANCE": "Potion_Stamina", "AGILITE": "Ingredient_Feathers_Light",
              "CHANCE": "Elda_Gold_Coins"}

# famille -> (titre, [(branche, [10 x (nom, effet, icone ou None)])]) ; effet = stat ou « P:PASSIF » (ultime : « P:PASSIF:3 »
# = 3 rangs du passif d'un coup)
TREES = {
    "guerrier": ("Arbre du Guerrier", [
        ("Armes", [("Poigne de fer", "STR", None), ("Entaille profonde", "P:DEEP_SLASH", "Weapon_Longsword_Iron"),
                   ("Frappe instinctive", "P:INSTINCTIVE_STRIKE", "Weapon_Mace_Iron"), ("Taille nette", "DMG", None),
                   ("Coups précis", "CRIT", None), ("Brise-armure", "P:ARMOR_BREAKER", "Weapon_Club_Iron"),
                   ("Tourbillon", "P:CLEAVE", "Weapon_Battleaxe_Iron"), ("Exécuteur", "P:EXECUTIONER", "Weapon_Spear_Iron"),
                   ("Critique dévastateur", "P:BRUTAL_CRIT", "Rock_Gem_Ruby"), ("Maître d'armes", "DMG", "Weapon_Battleaxe_Iron")]),
        ("Rempart", [("Robustesse", "VIT", None), ("Peau de pierre", "P:STONE_SKIN", "Rock_Gem_Diamond"),
                     ("Parade", "P:MINOR_PARRY", "Weapon_Shield_Iron"), ("Peau de cuir", "DEF", "Armor_Iron_Chest"),
                     ("Résolution de fer", "P:IRON_RESOLVE", "Armor_Iron_Head"), ("Armure lourde", "P:HEAVY_ARMOR", "Armor_Iron_Chest"),
                     ("Épines", "P:THORNS", "Weapon_Spear_Iron"), ("Garde préparée", "P:FIRST_HIT_WARD", "Weapon_Shield_Iron"),
                     ("Inébranlable", "P:UNSHAKABLE", "Armor_Iron_Legs"), ("Dernier rempart", "P:LAST_STAND:3", "Armor_Iron_Head")]),
        ("Fureur", [("Souffle du soldat", "END", None), ("Vigueur combative", "P:COMBAT_VIGOR", "Potion_Stamina"),
                    ("Élan", "SPEED", None), ("Sang du berserker", "P:BERSERKER_BLOOD", "Rock_Gem_Ruby"),
                    ("Élan du chasseur", "P:KILL_MOMENTUM", "Armor_Leather_Light_Legs"), ("Soif de sang", "P:BLOODTHIRST", "Potion_Health_Greater"),
                    ("Festin du vainqueur", "P:VICTOR_FEAST", "Plant_Fruit_Apple"), ("Frappe étourdissante", "P:STUN_STRIKE", "Weapon_Club_Iron"),
                    ("Étendard de guerre", "P:WAR_BANNER", "Ingredient_Bolt_Linen"), ("Tueur de géants", "P:GIANT_SLAYER:3", "Weapon_Battleaxe_Iron")]),
    ]),
    "mage": ("Arbre du Mage", [
        ("Arcanes", [("Esprit vif", "INT", None), ("Esprit éveillé", "P:AWAKENED_MIND", "Rock_Gem_Sapphire"),
                     ("Source de mana", "P:MANA_FONT", "Potion_Mana"), ("Concentration", "CRIT", "Rock_Gem_Diamond"),
                     ("Économie arcanique", "P:MANA_THRIFT", "Rock_Gem_Sapphire"), ("Siphon spirituel", "P:SPIRITUAL_SIPHON", "Weapon_Wand_Wood"),
                     ("Esprit calme", "P:CALM_MIND", "Potion_Mana"), ("Barrière de mana", "P:MANA_BARRIER", "Weapon_Shield_Iron"),
                     ("Puissance débordante", "P:OVERFLOWING_POWER", "Weapon_Staff_Adamantite"), ("Archimage", "INT", "Weapon_Staff_Adamantite")]),
        ("Éléments", [("Étincelle", "DMG", "Furniture_Crude_Torch"), ("Frappe arcanique", "P:ARCANE_STRIKE", "Weapon_Wand_Wood"),
                      ("Affinité runique", "P:RUNE_ATTUNEMENT", "Rock_Gem_Emerald"), ("Braise", "DMG", "Rock_Gem_Ruby"),
                      ("Flux runique", "P:RUNE_FLOW", "Rock_Gem_Topaz"), ("Point de pression", "P:PRESSURE_POINT", "Weapon_Bomb"),
                      ("Critique dévastateur", "P:BRUTAL_CRIT", "Rock_Gem_Ruby"), ("Tueur de géants", "P:GIANT_SLAYER", "Weapon_Staff_Crystal_Flame"),
                      ("Exécuteur", "P:EXECUTIONER", "Weapon_Bomb"), ("Maître des éléments", "DMG", "Weapon_Staff_Crystal_Flame")]),
        ("Protection", [("Bouclier mental", "VIT", None), ("Peau élémentaire", "P:ELEMENTAL_SKIN", "Rock_Gem_Emerald"),
                        ("Pas léger", "DODGE", None), ("Barrière", "DEF", None), ("Peau du tonnerre", "P:STORM_SKIN", "Rock_Gem_Topaz"),
                        ("Sang pur", "P:PURIFICATION", "Potion_Health"), ("Esprit d'acier", "P:IRON_SPIRIT", "Armor_Iron_Head"),
                        ("Âme inflexible", "P:UNBENDING_SOUL", "Rock_Gem_Diamond"), ("Renvoi du mal", "P:CURSE_REFLECT", "Rock_Gem_Sapphire"),
                        ("Égide", "DEF", "Weapon_Shield_Iron")]),
    ]),
    "archer": ("Arbre de l'Archer", [
        ("Précision", [("Œil de faucon", "LCK", "Rock_Gem_Emerald"), ("Frappe chanceuse", "P:LUCKY_STRIKE", "Rock_Gem_Topaz"),
                       ("Corde tendue", "DMG", "Weapon_Shortbow_Copper"), ("Tir précis", "CRIT", "Weapon_Arrow_Crude"),
                       ("Point de pression", "P:PRESSURE_POINT", "Weapon_Arrow_Crude"), ("Traque", "P:HAUNTING_THRUST", "Ingredient_Feathers_Light"),
                       ("Critique dévastateur", "P:BRUTAL_CRIT", "Rock_Gem_Ruby"), ("Tueur de géants", "P:GIANT_SLAYER", "Weapon_Shortbow_Adamantite"),
                       ("Exécuteur", "P:EXECUTIONER", "Weapon_Arrow_Crude"), ("Tireur d'élite", "CRIT", "Weapon_Shortbow_Adamantite")]),
        ("Mobilité", [("Pied léger", "AGI", None), ("Pas de vent", "P:WIND_STEP", "Ingredient_Feathers_Light"),
                      ("Souplesse", "P:ELDANIOR_SUPPLENESS", "Armor_Leather_Light_Legs"), ("Esquive", "DODGE", None),
                      ("Réflexes aiguisés", "P:QUICK_REFLEXES", "Rock_Gem_Emerald"), ("Contre-attaque", "P:COUNTER_DODGE", "Weapon_Daggers_Iron"),
                      ("Second élan", "P:DODGE_RECOVERY", "Potion_Health"), ("Élan du chasseur", "P:KILL_MOMENTUM", "Armor_Iron_Legs"),
                      ("Pas de l'ombre", "P:SHADOW_STEP", "Ingredient_Bolt_Linen"), ("Vent du nord", "SPEED", "Armor_Leather_Light_Legs")]),
        ("Survie", [("Endurci", "VIT", None), ("Pare-flèches", "P:ARROW_WARD", "Weapon_Shield_Iron"),
                    ("Chute féline", "P:FEATHER_FALL", "Ingredient_Feathers_Light"), ("Cuir tanné", "DEF", "Armor_Iron_Chest"),
                    ("Garde du chasseur", "P:HUNTER_GUARD", "Weapon_Shortbow_Copper"), ("Régénération", "P:CELLULAR_REGENERATION", "Potion_Health_Greater"),
                    ("Festin du vainqueur", "P:VICTOR_FEAST", "Plant_Fruit_Apple"), ("Esprit calme", "P:CALM_MIND", "Potion_Mana"),
                    ("Ténacité", "P:TENACITY", "Armor_Iron_Head"), ("Survivant", "P:LAST_STAND:3", "Plant_Fruit_Apple")]),
    ]),
    "assassin": ("Arbre de l'Assassin", [
        ("Ombres", [("Pas feutré", "AGI", None), ("Esquive", "P:MIRACLE_DODGE", "Ingredient_Feathers_Light"),
                    ("Fuite", "SPEED", None), ("Évasion", "DODGE", "Ingredient_Bolt_Linen"),
                    ("Pas de l'ombre", "P:SHADOW_STEP", "Ingredient_Bolt_Linen"), ("Réflexes aiguisés", "P:QUICK_REFLEXES", "Rock_Gem_Emerald"),
                    ("Contre-attaque", "P:COUNTER_DODGE", "Weapon_Daggers_Iron"), ("Second élan", "P:DODGE_RECOVERY", "Potion_Health"),
                    ("Élan du chasseur", "P:KILL_MOMENTUM", "Armor_Leather_Light_Legs"), ("Insaisissable", "DODGE", "Armor_Leather_Light_Legs")]),
        ("Lames", [("Affûtage", "STR", "Weapon_Daggers_Iron"), ("Coup dans le dos", "P:BACKSTAB", "Weapon_Daggers_Iron"),
                   ("Lame rapide", "DMG", "Weapon_Daggers_Iron"), ("Coup critique", "CRIT", None),
                   ("Traque", "P:HAUNTING_THRUST", "Weapon_Daggers_Mithril"), ("Critique dévastateur", "P:BRUTAL_CRIT", "Rock_Gem_Ruby"),
                   ("Point de pression", "P:PRESSURE_POINT", "Weapon_Daggers_Mithril"), ("Exécuteur", "P:EXECUTIONER", "Weapon_Daggers_Mithril"),
                   ("Duelliste", "P:DUELIST", "Weapon_Daggers_Iron"), ("Exécution", "DMG", "Weapon_Daggers_Mithril")]),
        ("Venin", [("Patience", "LCK", None), ("Lame venimeuse", "P:VENOM_BLADE", "Weapon_Bomb"),
                   ("Frappe étourdissante", "P:STUN_STRIKE", "Weapon_Club_Iron"), ("Point vital", "CRIT", "Rock_Gem_Emerald"),
                   ("Soif de sang", "P:BLOODTHIRST", "Potion_Health_Greater"), ("Garde du duelliste", "P:DUELIST_WARD", "Weapon_Shield_Iron"),
                   ("Brise-armure", "P:ARMOR_BREAKER", "Weapon_Bomb"), ("Festin du vainqueur", "P:VICTOR_FEAST", "Plant_Fruit_Apple"),
                   ("Toxines", "DMG", "Weapon_Bomb"), ("Morsure fatale", "CRIT", "Weapon_Daggers_Mithril")]),
    ]),
    "marchand": ("Arbre du Marchand", [
        ("Négoce", [("Flair", "LCK", None), ("Langue d'argent", "P:SILVER_TONGUE", "Elda_Imperial_Coins"),
                    ("Fortune", "P:FORTUNE", "Elda_Gold_Coins"), ("Marchandage", "LCK", "Butin_Bourse_Volee"),
                    ("Érudit", "P:SCHOLAR", "Rock_Gem_Sapphire"), ("Chasseur de trésors", "P:TREASURE_HUNTER", "Rock_Gem_Diamond"),
                    ("Bon présage", "P:GOOD_OMEN", "Rock_Gem_Topaz"), ("Mentor", "P:MENTOR", "Ingredient_Bolt_Linen"),
                    ("Apprenti prodige", "P:FAST_LEARNER", "Rock_Gem_Emerald"), ("Prince marchand", "LCK", "Elda_Imperial_Coins")]),
        ("Caravane", [("Bât solide", "END", None), ("Pas léger", "P:LIGHT_STEP", "Armor_Leather_Light_Legs"),
                      ("Constitution", "P:ROBUST_CONSTITUTION", "Potion_Health_Greater"), ("Route longue", "SPEED", None),
                      ("Souffle inépuisable", "P:TIRELESS_BREATH", "Potion_Stamina"), ("Force vitale", "P:LIFE_FORCE", "Potion_Health"),
                      ("Protecteur", "P:GUARDIAN", "Weapon_Shield_Iron"), ("Garde du chasseur", "P:HUNTER_GUARD", "Weapon_Spear_Iron"),
                      ("Cœur de chêne", "P:HEART_OF_OAK", "Plant_Fruit_Apple"), ("Caravanier", "VIT", "Potion_Health_Greater")]),
        ("Fortune", [("Chance", "CRIT", "Rock_Gem_Topaz"), ("Prospecteur", "P:PROSPECTOR", "Tool_Pickaxe_Iron"),
                     ("Main verte", "P:GREEN_THUMB", "Plant_Fruit_Apple"), ("Main heureuse", "LCK", "Rock_Gem_Emerald"),
                     ("Bûcheron", "P:LUMBERJACK", "Weapon_Battleaxe_Iron"), ("Coup de chance", "DODGE", "Ingredient_Feathers_Light"),
                     ("Frappe chanceuse", "P:LUCKY_STRIKE", "Rock_Gem_Ruby"), ("Esprit calme", "P:CALM_MIND", "Potion_Mana"),
                     ("Porte-bonheur", "CRIT", "Rock_Gem_Diamond"), ("Fortuné", "CRIT", "Elda_Gold_Coins")]),
    ]),
}


# 6 talents de plus par branche (v3), dans l'ordre e, j, l, m, n, o
NEW = {
    "guerrier": [
        [("Frappe opportuniste", "P:OPPORTUNIST_STRIKE", "Weapon_Mace_Iron"), ("Force brute", "STR", "Weapon_Battleaxe_Iron"),
         ("Lame affûtée", "CRIT", "Weapon_Longsword_Iron"), ("Duelliste", "P:DUELIST", "Weapon_Longsword_Iron"),
         ("Fendoir", "DMG", "Weapon_Battleaxe_Iron"), ("Œil du bourreau", "CRIT", "Rock_Gem_Ruby")],
        [("Posture solide", "P:SOLID_STANCE", "Weapon_Shield_Iron"), ("Corps robuste", "P:STURDY_BODY", "Armor_Iron_Chest"),
         ("Rempart", "P:ADAPTIVE_SHIELD", "Weapon_Shield_Iron"), ("Corps endurci", "P:HARDENED_BODY", "Armor_Iron_Legs"),
         ("Bastion", "DEF", "Armor_Iron_Head"), ("Défi des géants", "P:GIANT_WARD", "Armor_Iron_Chest")],
        [("Second souffle", "P:SECOND_WIND", "Potion_Stamina"), ("Rage", "STR", None),
         ("Regard du défi", "P:DEFIANT_GAZE", "Rock_Gem_Ruby"), ("Persévérance", "P:PERSEVERANCE", "Potion_Health_Greater"),
         ("Charge furieuse", "SPEED", "Armor_Iron_Legs"), ("Sang vital", "P:VITAL_BLOOD", "Potion_Health")],
    ],
    "mage": [
        [("Voile mystique", "P:MYSTIC_VEIL", "Rock_Gem_Sapphire"), ("Érudition", "P:SCHOLAR", "Rock_Gem_Sapphire"),
         ("Mémoire runique", "INT", "Rock_Gem_Diamond"), ("Apprenti prodige", "P:FAST_LEARNER", "Rock_Gem_Emerald"),
         ("Puits d'éther", "INT", "Potion_Mana"), ("Éclat critique", "CRIT", "Rock_Gem_Diamond")],
        [("Flamme vive", "DMG", "Furniture_Crude_Torch"), ("Brise-armure", "P:ARMOR_BREAKER", "Weapon_Bomb"),
         ("Onde de choc", "P:STUN_STRIKE", "Weapon_Wand_Wood"), ("Tourbillon", "P:CLEAVE", "Weapon_Staff_Crystal_Flame"),
         ("Foudre", "CRIT", "Rock_Gem_Topaz"), ("Incendie", "DMG", "Rock_Gem_Ruby")],
        [("Nerfs d'acier", "P:STEEL_NERVES", "Armor_Iron_Head"), ("Résilience", "P:RESILIENCE", "Rock_Gem_Emerald"),
         ("Régénération", "P:CELLULAR_REGENERATION", "Potion_Health_Greater"), ("Rempart", "P:ADAPTIVE_SHIELD", "Weapon_Shield_Iron"),
         ("Vitalité arcanique", "VIT", "Potion_Health"), ("Clignement", "P:MIRACLE_DODGE", "Ingredient_Feathers_Light")],
    ],
    "archer": [
        [("Frappe opportuniste", "P:OPPORTUNIST_STRIKE", "Weapon_Arrow_Crude"), ("Pointe acérée", "DMG", "Weapon_Arrow_Crude"),
         ("Vision nocturne", "P:NIGHT_VISION", "Rock_Gem_Emerald"), ("Flèche perforante", "P:ARMOR_BREAKER", "Weapon_Shortbow_Copper"),
         ("Visée", "CRIT", "Weapon_Shortbow_Copper"), ("Coup chanceux", "LCK", "Rock_Gem_Topaz")],
        [("Instinct de survie", "P:SURVIVAL_INSTINCT", "Ingredient_Feathers_Light"), ("Pas léger", "P:LIGHT_STEP", "Armor_Leather_Light_Legs"),
         ("Agilité", "AGI", None), ("Esquive", "P:MIRACLE_DODGE", "Ingredient_Feathers_Light"),
         ("Course", "SPEED", None), ("Feinte", "DODGE", "Ingredient_Bolt_Linen")],
        [("Rétablissement", "P:NATURAL_RECOVERY", "Potion_Health"), ("Peau élémentaire", "P:ELEMENTAL_SKIN", "Rock_Gem_Emerald"),
         ("Corps robuste", "P:STURDY_BODY", "Armor_Iron_Chest"), ("Résilience", "P:RESILIENCE", "Armor_Iron_Head"),
         ("Cuir épais", "DEF", "Armor_Iron_Chest"), ("Sang vital", "P:VITAL_BLOOD", "Potion_Health_Greater")],
    ],
    "assassin": [
        [("Frappe opportuniste", "P:OPPORTUNIST_STRIKE", "Weapon_Daggers_Iron"), ("Vision nocturne", "P:NIGHT_VISION", "Rock_Gem_Emerald"),
         ("Instinct de survie", "P:SURVIVAL_INSTINCT", "Ingredient_Feathers_Light"), ("Pas de vent", "P:WIND_STEP", "Ingredient_Feathers_Light"),
         ("Silhouette", "AGI", None), ("Vitesse", "SPEED", "Armor_Leather_Light_Legs")],
        [("Taille vive", "DMG", "Weapon_Daggers_Iron"), ("Entaille profonde", "P:DEEP_SLASH", "Weapon_Daggers_Iron"),
         ("Frappe instinctive", "P:INSTINCTIVE_STRIKE", "Weapon_Daggers_Mithril"), ("Tueur de géants", "P:GIANT_SLAYER", "Weapon_Daggers_Mithril"),
         ("Tranchant", "CRIT", "Rock_Gem_Ruby"), ("Force", "STR", None)],
        [("Nerfs d'acier", "P:STEEL_NERVES", "Armor_Iron_Head"), ("Regard du défi", "P:DEFIANT_GAZE", "Rock_Gem_Ruby"),
         ("Sang vital", "P:VITAL_BLOOD", "Potion_Health"), ("Frappe chanceuse", "P:LUCKY_STRIKE", "Rock_Gem_Topaz"),
         ("Poison lent", "DMG", "Weapon_Bomb"), ("Peau de cuir", "DEF", "Armor_Iron_Chest")],
    ],
    "marchand": [
        [("Négociant", "LCK", "Elda_Gold_Coins"), ("Esprit éveillé", "P:AWAKENED_MIND", "Rock_Gem_Sapphire"),
         ("Persévérance", "P:PERSEVERANCE", "Potion_Health"), ("Échine droite", "P:STRAIGHT_SPINE", "Armor_Iron_Chest"),
         ("Créancier", "LCK", "Elda_Imperial_Coins"), ("Coup d'œil", "CRIT", "Rock_Gem_Emerald")],
        [("Second souffle", "P:SECOND_WIND", "Potion_Stamina"), ("Garde inébranlable", "P:STEADFAST_GUARD", "Weapon_Shield_Iron"),
         ("Corps robuste", "P:STURDY_BODY", "Armor_Iron_Chest"), ("Rétablissement", "P:NATURAL_RECOVERY", "Potion_Health"),
         ("Muletier", "END", None), ("Bouclier de route", "DEF", "Weapon_Shield_Iron")],
        [("Vision nocturne", "P:NIGHT_VISION", "Rock_Gem_Emerald"), ("Instinct de survie", "P:SURVIVAL_INSTINCT", "Ingredient_Feathers_Light"),
         ("Esquive", "P:MIRACLE_DODGE", "Ingredient_Feathers_Light"), ("Frappe opportuniste", "P:OPPORTUNIST_STRIKE", "Rock_Gem_Ruby"),
         ("Trèfle", "LCK", "Rock_Gem_Emerald"), ("Bonne étoile", "DODGE", "Rock_Gem_Topaz")],
    ],
}


# v4 : 4e branche de chaque arbre (14 talents dans l'ordre TOPO : a b c d e f h i j k l n o p), en partie faite des
# passifs des places retirees de la v3
FOURTH = {
    "guerrier": ("Gladiateur", [
        ("Carrure", "VIT", "Armor_Iron_Chest"), ("Duelliste", "P:DUELIST", "Weapon_Longsword_Iron"),
        ("Brise-armure", "P:ARMOR_BREAKER", "Weapon_Club_Iron"), ("Garde du duelliste", "P:DUELIST_WARD", "Weapon_Shield_Iron"),
        ("Armure lourde", "P:HEAVY_ARMOR", "Armor_Iron_Chest"), ("Corps endurci", "P:HARDENED_BODY", "Armor_Iron_Legs"),
        ("Soif de sang", "P:BLOODTHIRST", "Potion_Health_Greater"), ("Ténacité", "P:TENACITY", "Armor_Iron_Head"),
        ("Coup de grâce", "CRIT", "Rock_Gem_Ruby"), ("Persévérance", "P:PERSEVERANCE", "Potion_Health"),
        ("Constitution", "P:ROBUST_CONSTITUTION", "Potion_Health_Greater"), ("Clameur de l'arène", "DMG", "Weapon_Battleaxe_Iron"),
        ("Cœur de chêne", "P:HEART_OF_OAK", "Plant_Fruit_Apple"), ("Champion", "P:STEADFAST_GUARD:3", "Weapon_Shield_Iron")]),
    "mage": ("Sanctuaire", [
        ("Ferveur", "VIT", "Potion_Health"), ("Sang pur", "P:PURIFICATION", "Potion_Health"),
        ("Siphon spirituel", "P:SPIRITUAL_SIPHON", "Weapon_Wand_Wood"), ("Force vitale", "P:LIFE_FORCE", "Potion_Health_Greater"),
        ("Apprenti prodige", "P:FAST_LEARNER", "Rock_Gem_Emerald"), ("Point de pression", "P:PRESSURE_POINT", "Weapon_Bomb"),
        ("Cœur de chêne", "P:HEART_OF_OAK", "Plant_Fruit_Apple"), ("Tourbillon", "P:CLEAVE", "Weapon_Staff_Crystal_Flame"),
        ("Sang vital", "P:VITAL_BLOOD", "Potion_Health"), ("Second souffle", "P:SECOND_WIND", "Potion_Stamina"),
        ("Rempart", "P:ADAPTIVE_SHIELD", "Weapon_Shield_Iron"), ("Constitution", "P:ROBUST_CONSTITUTION", "Potion_Health_Greater"),
        ("Mentor", "P:MENTOR", "Ingredient_Bolt_Linen"), ("Grâce du sanctuaire", "P:LAST_STAND:3", "Rock_Gem_Diamond")]),
    "archer": ("Chasse", [
        ("Pisteur", "STR", "Weapon_Arrow_Crude"), ("Traque", "P:HAUNTING_THRUST", "Ingredient_Feathers_Light"),
        ("Flèche perforante", "P:ARMOR_BREAKER", "Weapon_Shortbow_Copper"), ("Embuscade", "P:BACKSTAB", "Weapon_Daggers_Iron"),
        ("Contre-attaque", "P:COUNTER_DODGE", "Weapon_Daggers_Iron"), ("Flèches empoisonnées", "P:VENOM_BLADE", "Weapon_Bomb"),
        ("Pointe barbelée", "P:DEEP_SLASH", "Weapon_Arrow_Crude"), ("Flèche assommante", "P:STUN_STRIKE", "Weapon_Club_Iron"),
        ("Esquive", "P:MIRACLE_DODGE", "Ingredient_Feathers_Light"), ("Régénération", "P:CELLULAR_REGENERATION", "Potion_Health_Greater"),
        ("Résilience", "P:RESILIENCE", "Armor_Iron_Head"), ("Chasseur de trésors", "P:TREASURE_HUNTER", "Rock_Gem_Diamond"),
        ("Volée", "DMG", "Weapon_Shortbow_Adamantite"), ("Instinct du prédateur", "P:BERSERKER_BLOOD:3", "Rock_Gem_Ruby")]),
    "assassin": ("Ruse", [
        ("Souffle retenu", "END", None), ("Réflexes aiguisés", "P:QUICK_REFLEXES", "Rock_Gem_Emerald"),
        ("Pas de vent", "P:WIND_STEP", "Ingredient_Feathers_Light"), ("Critique dévastateur", "P:BRUTAL_CRIT", "Rock_Gem_Ruby"),
        ("Garde du duelliste", "P:DUELIST_WARD", "Weapon_Shield_Iron"), ("Frappe chanceuse", "P:LUCKY_STRIKE", "Rock_Gem_Topaz"),
        ("Tueur de géants", "P:GIANT_SLAYER", "Weapon_Daggers_Mithril"), ("Souplesse", "P:ELDANIOR_SUPPLENESS", "Armor_Leather_Light_Legs"),
        ("Coupe-jarret", "DMG", "Weapon_Daggers_Iron"), ("Voile d'ombre", "P:MYSTIC_VEIL", "Ingredient_Bolt_Linen"),
        ("Chute féline", "P:FEATHER_FALL", "Ingredient_Feathers_Light"), ("Doigts agiles", "P:TREASURE_HUNTER", "Butin_Bourse_Volee"),
        ("Endurance du traqueur", "P:TENACITY", "Armor_Iron_Head"), ("Danse des lames", "P:CLEAVE:3", "Weapon_Daggers_Mithril")]),
    "marchand": ("Mercenaire", [
        ("Gros bras", "STR", None), ("Frappe opportuniste", "P:OPPORTUNIST_STRIKE", "Rock_Gem_Ruby"),
        ("Échine droite", "P:STRAIGHT_SPINE", "Armor_Iron_Chest"), ("Chasseur de trésors", "P:TREASURE_HUNTER", "Rock_Gem_Diamond"),
        ("Force vitale", "P:LIFE_FORCE", "Potion_Health"), ("Rétablissement", "P:NATURAL_RECOVERY", "Potion_Health"),
        ("Brise-armure", "P:ARMOR_BREAKER", "Weapon_Club_Iron"), ("Peau de pierre", "P:STONE_SKIN", "Rock_Gem_Diamond"),
        ("Coup de chance", "DODGE", "Ingredient_Feathers_Light"), ("Exécuteur", "P:EXECUTIONER", "Weapon_Spear_Iron"),
        ("Résilience", "P:RESILIENCE", "Armor_Iron_Head"), ("Solde du mercenaire", "DMG", "Weapon_Longsword_Iron"),
        ("Festin du vainqueur", "P:VICTOR_FEAST", "Plant_Fruit_Apple"), ("Capitaine", "P:WAR_BANNER:3", "Ingredient_Bolt_Linen")]),
}


def branch_talents(fam, b, old):
    """Les 14 talents d'une branche dans l'ordre TOPO v4. Branches 0-2 : les 16 de la v3 (10 de TREES + 6 de NEW) sans les
    places V3_DROP ; branche 3 : FOURTH."""
    if b == 3:
        out = list(FOURTH[fam][1])
        assert len(out) == len(TOPO), (fam, "4e branche", len(out))
        return out
    v3 = [None] * 16
    for i, t in zip(OLD_AT, old): v3[i] = t
    for i, t in zip(NEW_AT, NEW[fam][b]): v3[i] = t
    assert None not in v3, (fam, b)
    return [v3[k] for k in V3_KEEP]


def slug(s):
    import unicodedata
    s = unicodedata.normalize("NFD", s).encode("ascii", "ignore").decode()
    return "".join(c if c.isalnum() else "_" for c in s).strip("_")


def passives():
    """PassiveSkill.java : nom -> (theme, rang min, rang max, nom affiche)."""
    out = {}
    for m in re.finditer(r'^    ([A-Z0-9_]+)\(Theme\.([A-Z_]+), "([^"]+)", (\d+), (\d+),', open(PASSIVES, encoding="utf-8").read(), re.M):
        out[m.group(1)] = (m.group(2), int(m.group(4)), int(m.group(5)), m.group(3))
    return out


def describe(effect, v):
    if effect in WORD: return f"+{int(v)} {WORD[effect]}"
    if effect == "CRIT": return f"+{v:g} % de coup critique"
    if effect == "DODGE": return f"+{v:g} % d'esquive"
    if effect == "DEF": return f"+{v:g} % de défense (dégâts reçus en moins)"
    if effect == "DMG": return f"+{v:g} % de dégâts"
    if effect == "SPEED": return f"+{round(v / 1.5 * 100):g} % de vitesse de course"
    raise ValueError(effect)


def known_items():
    ids = set()
    if os.path.exists(GAME):
        with zipfile.ZipFile(GAME) as z:
            for n in z.namelist():
                if n.startswith("Server/Item/Items/") and n.endswith(".json"):
                    ids.add(n.rsplit("/", 1)[1][:-5])
    for d, _, files in os.walk(os.path.join(ROOT, "src", "main", "resources", "Server", "Item", "Items")):
        for f in files:
            if f.endswith(".json"): ids.add(f[:-5])
    return ids


def jstr(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"') + '"'


def main():
    items, pas = known_items(), passives()
    trees, n_nodes, ranks_total = [], 0, 0
    for fam, (title, branches3) in TREES.items():
        assert len(branches3) == 3, fam
        branches = list(branches3) + [(FOURTH[fam][0], None)]
        nodes = []
        seen = set()
        for b, (bname, old) in enumerate(branches):
            assert old is None or len(old) == len(OLD_AT), (fam, bname)
            tal = branch_talents(fam, b, old)
            for _, eff, _ in tal:                                # un passif au plus une fois par arbre
                if eff.startswith("P:"):
                    pid = eff.split(":")[1]
                    assert pid not in seen, f"{fam} : passif {pid} deux fois dans l'arbre"
                    seen.add(pid)
            for k, (name, eff, icon) in enumerate(tal):
                tier, col, parents = TOPO[k]
                ult = tier == TIERS - 1
                max_rank = RANKS[k]
                passive = None
                if eff.startswith("P:"):
                    parts = eff.split(":")
                    pid, step = parts[1], int(parts[2]) if len(parts) > 2 else 1
                    assert pid in pas, f"passif inconnu : {pid}"
                    theme, pmin, pmax, pname = pas[pid]
                    assert pmin == 1, f"{pid} commence au rang {pmin}"
                    max_rank = min(max_rank, max(1, pmax // step))
                    icon = icon or THEME_ICON.get(theme, "Rock_Gem_Diamond")
                    desc = f"Passif « {pname} » : +{step} rang{'s' if step > 1 else ''}" + (" par rang de talent" if max_rank > 1 else "")
                    effect, value, passive = "PASSIVE", float(step), pid
                else:
                    icon = icon or ICON[eff]
                    value = VAL[eff][1 if ult else 0]
                    desc = describe(eff, value) + (" par rang" if max_rank > 1 else "")
                    effect = eff
                assert not items or icon in items, f"objet inconnu : {icon}"
                nid = f"{fam}.{slug(bname)}.{slug(name)}"
                nodes.append(json.dumps([nid, name, desc, icon, effect, float(value), max_rank, b, k, passive, list(parents)],
                                        ensure_ascii=False, separators=(",", ":")))
                n_nodes += 1
                ranks_total += max_rank
        assert not items or EMBLEM[fam] in items, f"objet inconnu : {EMBLEM[fam]}"
        head = json.dumps({"famille": fam, "titre": title, "embleme": EMBLEM[fam], "branches": [b[0] for b in branches]},
                          ensure_ascii=False, separators=(",", ":"))
        trees.append(head[:-1] + ',"talents":[\n' + ",\n".join(nodes) + "\n]}")
    tree_src = ",\n".join(trees)
    req = ", ".join(map(str, TIER_REQ))
    rows = ", ".join(str(t[0]) for t in TOPO)
    cols = ", ".join(str(t[1]) for t in TOPO)
    java = f"""package com.eldanior.system.classes.talents;

/**
 * FICHIER GENERE par scripts/classes/talents.py : ne pas modifier a la main (relancer le script). Les arbres sont dans
 * /eldanior/talents.json (2026-12-23), ecrit par le meme script ; [id, nom, description, icone, effet, valeur par rang,
 * rang maxi, branche, place, passif, parents] par talent.
 * Un arbre par famille de classe parente : {BRANCHES} branches en croix (0 haut, 1 droite, 2 bas, 3 gauche) de {len(TOPO)}
 * talents relies (ROW / COL / parents de chaque talent).
 */
public final class TalentCatalog {{

    private TalentCatalog() {{}}

    public static final int LEVELS_PER_POINT = {LEVELS_PER_POINT};
    /** Points depenses dans l'arbre pour ouvrir chaque palier. */
    public static final int[] TIER_REQ = {{{req}}};
    public static final int BRANCHES = {BRANCHES}, TIERS = {TIERS}, PER_BRANCH = {len(TOPO)};
    /** Palier et colonne (0-2 dans la branche) du talent k d'une branche (le meme dessin pour toutes). */
    public static final int[] ROW = {{{rows}}};
    public static final int[] COL = {{{cols}}};

    public static final TalentTree[] TREES = load();

    private static TalentTree[] load() {{
        java.util.List<TalentTree> out = new java.util.ArrayList<>();
        for (var t : com.eldanior.system.util.DataFiles.object("/eldanior/talents.json").getAsJsonArray("arbres")) {{
            var o = t.getAsJsonObject();
            java.util.List<TalentNode> nodes = new java.util.ArrayList<>();
            for (var n : o.getAsJsonArray("talents")) {{
                var a = n.getAsJsonArray();
                var par = a.get(10).getAsJsonArray();
                int[] parents = new int[par.size()];
                for (int i = 0; i < parents.length; i++) parents[i] = par.get(i).getAsInt();
                nodes.add(new TalentNode(a.get(0).getAsString(), a.get(1).getAsString(), a.get(2).getAsString(), a.get(3).getAsString(),
                        TalentEffect.valueOf(a.get(4).getAsString()), a.get(5).getAsFloat(), a.get(6).getAsInt(), a.get(7).getAsInt(),
                        a.get(8).getAsInt(), a.get(9).isJsonNull() ? null : a.get(9).getAsString(), parents));
            }}
            var br = o.getAsJsonArray("branches");
            String[] branches = new String[br.size()];
            for (int i = 0; i < branches.length; i++) branches[i] = br.get(i).getAsString();
            out.add(new TalentTree(o.get("famille").getAsString(), o.get("titre").getAsString(), o.get("embleme").getAsString(),
                    branches, nodes.toArray(TalentNode[]::new)));
        }}
        return out.toArray(TalentTree[]::new);
    }}
}}
"""
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as fh:
        fh.write(java)
    with open(OUT_JSON, "w", encoding="utf-8") as fh:
        fh.write('{"genere_par":"scripts/classes/talents.py","arbres":[\n' + tree_src + "\n]}\n")
    print(f"{len(trees)} arbres, {n_nodes} talents, {ranks_total // len(trees)} rangs par arbre, ecrits dans {os.path.relpath(OUT, ROOT)}")


if __name__ == "__main__":
    main()
