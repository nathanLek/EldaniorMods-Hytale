"""Conception des titres (refonte du 2026-12-20, docs/plan-titres.md).

Un titre = une condition mesuree (metric) et un ou plusieurs RANGS (seuils croissants). Le titre affiche porte le nom
et la rarete de son rang. SEUL le titre equipe donne ses effets (stats, effets, passif) ; aucun effet si aucun titre n'est
equipe. Lu par gen_titres.py -> src/main/resources/eldanior/titres.json -> titles/TitleCatalog.java.

Champs d'un titre :
  id       identifiant stable (sauvegarde des joueurs)
  cat      categorie (= titles/enums/TitleCategory)
  metric   condition mesuree : {"t": type, "k": cle(s)} (types : gen_titres.METRICS)
  ranks    liste de rangs : nom, rarete (0 Commun .. 5 Divin), seuil n, description, bonus, effets, passif, req
  rev      revocable : la condition est reverifiee et le rang peut baisser (stats, statuts, titres detenus)
  hidden   titre cache (« ??? » et un indice tant qu'il n'est pas obtenu)
  held     titre detenu : un seul joueur, le 1er du classement (mobs, pvp, duel)
  first    titre « premier » : le premier joueur du serveur a remplir la condition le garde pour toujours, personne d'autre
  aff      affinite : classe de base (warrior, mage, archer, assassin, merchant) ou martial -> effets x1,25
  trial    epreuve : condition remplie -> epreuve ; titre donne quand la progression de l'epreuve est faite (depuis son debut),
           remise a zero si une valeur de reset augmente (mort, defaite en duel)
  special  donne par le code ou par un admin (pas de condition)
"""

C, R, E, U, L, D = range(6)

# Budget de valeur par rarete (docs/plan-titres.md § 4) : 1 point de stat = 1 ; 1 % d'effet ~ 10 ; un passif ~ rang x 100.
BUDGET = [15, 60, 200, 500, 1200, 2500]
STATS = ["FOR", "VIT", "INT", "END", "AGI", "CHA"]
PCT_COST = {"DMG": 10, "CRIT": 12, "DODGE": 14, "DEF": 12, "LOOT": 6, "XP": 8, "MONEY": 6, "SPEED": 8, "UNARMED": 6,
            "DMG_PVP": 8, "RED_PVP": 8, "DMG_MOB": 4, "RED_MOB": 5}


def fx_cost(fx):
    t, target, v = fx
    if t == "HP":
        return v * 2
    if t == "MANA":
        return v * 0.3
    c = PCT_COST[t]
    if t in ("DMG_MOB", "RED_MOB") and target == "all":
        c = 10
    return v * c


def bonus(rar, stats, fx=(), passive=None, factor=1.0):
    """Points de stats restant apres effets et passif, repartis sur les stats nommees (multiples de 5)."""
    left = BUDGET[rar] * factor - sum(fx_cost(f) for f in fx) - (passive[1] * 100 if passive else 0)
    names = stats.split() if stats else []
    out = [0] * 6
    if not names or left <= 0:
        return out
    each = left / len(names)
    each = int(round(each / 5.0)) * 5 if each >= 5 else int(round(each))
    for s in names:
        out[STATS.index(s)] = max(1, each)
    return out


def rk(name, rar, n, desc, stats="", fx=(), passive=None, factor=1.0, pts=None, req=(), lore=""):
    b = [pts] * 6 if isinstance(pts, int) else (pts if pts else bonus(rar, stats, fx, passive, factor))
    r = {"nom": name, "rar": rar, "n": n, "desc": desc, "bonus": b, "fx": [list(f) for f in fx]}
    if passive:
        r["passif"] = list(passive)
    if req:
        r["req"] = [dict(q) for q in req]
    if lore:
        r["lore"] = lore
    return r


def q(t, n, k=None, op="ge"):
    d = {"t": t, "n": n, "op": op}
    if k is not None:
        d["k"] = k
    return d


TITRES = []


def T(id, cat, metric, ranks, **kw):
    t = {"id": id, "cat": cat, "metric": metric, "ranks": ranks}
    t.update(kw)
    TITRES.append(t)


def fmt(n):
    if isinstance(n, float) and not n.is_integer():
        return ("%g" % n).replace(".", ",")
    s = "{:,}".format(int(n)).replace(",", " ")
    return s


# ======================================================================================================================
# PROGRESSION
# ======================================================================================================================
T("progression", "PROGRESSION", {"t": "level"}, [
    rk("Aventurier", C, 50, "Atteindre le niveau 50.", "FOR VIT END AGI"),
    rk("Vétéran", R, 150, "Atteindre le niveau 150.", "FOR VIT INT END AGI CHA"),
    rk("Élite", E, 300, "Atteindre le niveau 300.", "FOR VIT INT END AGI CHA"),
    rk("Champion d'Eldanior", U, 500, "Atteindre le niveau 500.", "FOR VIT INT END AGI CHA", fx=[("XP", "all", 5)]),
    rk("Légende Vivante", L, 750, "Atteindre le niveau 750.", "FOR VIT INT END AGI CHA", fx=[("XP", "all", 8)]),
    rk("Puissance Absolue", D, 999, "Atteindre le niveau 999, le sommet du monde.", "FOR VIT INT END AGI CHA",
       fx=[("XP", "all", 10), ("DMG", "all", 5)]),
])
T("temps_de_jeu", "PROGRESSION", {"t": "counter", "k": "temps_jeu_s"}, [
    rk("Habitué", C, 50 * 3600, "Passer 50 heures dans le monde.", "VIT END"),
    rk("Pilier du Royaume", R, 200 * 3600, "Passer 200 heures dans le monde.", "VIT END CHA"),
    rk("Vétéran des Saisons", E, 500 * 3600, "Passer 500 heures dans le monde.", "FOR VIT INT END AGI CHA"),
    rk("Vétéran des Siècles", U, 1000 * 3600, "Passer 1 000 heures dans le monde.", "FOR VIT INT END AGI CHA", fx=[("XP", "all", 5)]),
])

# ======================================================================================================================
# DEVELOPPEMENT DU JOUEUR (points totaux : base + classe + talents + equipement, sans titre ni effet temporaire) — revocables
# ======================================================================================================================
T("surhumain", "STATS", {"t": "all_stats"}, [
    rk("Corps Aguerri", R, 150, "150 points dans chaque caractéristique.", pts=15),
    rk("Corps d'Acier", E, 300, "300 points dans chaque caractéristique.", pts=40),
    rk("Au-delà de l'Humain", U, 600, "600 points dans chaque caractéristique.", pts=100),
    rk("Surhumain", L, 1000, "1 000 points dans chaque caractéristique.", pts=200,
       lore="Votre corps a dépassé les limites de l'humain."),
    rk("Transcendance", D, 2000, "2 000 points dans chaque caractéristique.", pts=350, passive=("SURVIVAL_INSTINCT", 3),
       lore="Mortel par le nom seulement."),
], rev=True)

SPECIALISTES = [
    ("colosse", "FOR", "Force", ["Bras Solide", "Briseur de Pierre", "Colosse", "Titan"], ("DMG", "all"), "BERSERKER_BLOOD"),
    ("mur_vivant", "END", "Endurance", ["Peau Dure", "Rempart", "Mur Vivant", "Forteresse Immortelle"], ("DEF", "all"), "STONE_SKIN"),
    ("ombre_fugace", "AGI", "Agilité", ["Pied Léger", "Vif-Argent", "Ombre Fugace", "Insaisissable"], ("DODGE", "all"), "WIND_STEP"),
    ("puits_de_mana", "INT", "Intelligence", ["Esprit Éveillé", "Érudit", "Puits de Mana", "Omniscient"], ("MANA", "all"), "MANA_FONT"),
    ("coeur_inepuisable", "VIT", "Vitalité", ["Sang Vif", "Force Vitale", "Cœur Inépuisable", "Cœur Éternel"], ("HP", "all"), "LIFE_FORCE"),
    ("elu_du_destin", "CHA", "Chance", ["Chanceux", "Favori du Destin", "Élu du Destin", "Main du Destin"], ("CRIT", "all"), "LUCKY_STRIKE"),
]
for sid, st, label, names, (fxt, tg), pas in SPECIALISTES:
    vals = {"DMG": [3, 6, 10, 15], "DEF": [2, 4, 6, 9], "DODGE": [1, 2, 3, 5], "MANA": [100, 300, 700, 1500],
            "HP": [60, 180, 400, 800], "CRIT": [2, 4, 7, 10]}[fxt]
    T(sid, "STATS", {"t": "stat", "k": st}, [
        rk(names[0], R, 400, f"{label} à 400 points.", st, fx=[(fxt, tg, vals[0])]),
        rk(names[1], E, 1000, f"{label} à 1 000 points.", st, fx=[(fxt, tg, vals[1])]),
        rk(names[2], U, 2000, f"{label} à 2 000 points.", st, fx=[(fxt, tg, vals[2])]),
        rk(names[3], L, 3500, f"{label} à 3 500 points.", st, fx=[(fxt, tg, vals[3])], passive=(pas, 2)),
    ], rev=True)

T("equilibre", "STATS", {"t": "balance"}, [
    rk("Équilibré", E, 90, "Toutes les caractéristiques à 500 ou plus, à moins de 10 % les unes des autres.",
       "FOR VIT INT END AGI CHA", req=[q("all_stats", 500)]),
    rk("Harmonie Parfaite", L, 95, "Toutes les caractéristiques à 1 500 ou plus, à moins de 5 % les unes des autres.",
       "FOR VIT INT END AGI CHA", passive=("CALM_MIND", 3), req=[q("all_stats", 1500)]),
], rev=True)
T("canon_de_verre", "STATS", {"t": "ratio", "k": ["FOR", "VIT"]}, [
    rk("Canon de Verre", E, 3, "Force au moins 3 fois plus haute que la Vitalité (Vitalité 300 ou plus).", "FOR",
       fx=[("DMG", "all", 8)], req=[q("stat", 300, "VIT")]),
], rev=True)
T("forteresse", "STATS", {"t": "ratio", "k": ["END", "FOR"]}, [
    rk("Forteresse Vivante", E, 3, "Endurance au moins 3 fois plus haute que la Force (Force 300 ou plus).", "END VIT",
       fx=[("RED_MOB", "all", 5)], req=[q("stat", 300, "FOR")]),
], rev=True)

# ======================================================================================================================
# COMBAT : series de monstres (titres a rangs, budget reduit : titres de chasse)
# ======================================================================================================================
EASY = [250, 1500, 6000, 20000, 60000]
MID = [100, 750, 3000, 12000, 40000]
SERIES = [
    # id, mots-cles, libelle pluriel, noms des 5 rangs, stats
    ("chasse_squelettes", ["skeleton"], "squelettes", ["Chasseur d'Os", "Broyeur d'Os", "Fléau des Os", "Annihilateur de Squelettes", "Faucheur des Ossuaires"], "FOR END", EASY),
    ("chasse_gobelins", ["goblin"], "gobelins", ["Anti-Gobelin", "Tueur de Gobelins", "Némésis des Gobelins", "Purificateur Gobelin", "Fin des Gobelins"], "FOR AGI", EASY),
    ("chasse_zombies", ["zombie"], "zombies", ["Survivant", "Purificateur", "Éradicateur", "Fléau des Morts", "Dernier Vivant"], "VIT END", EASY),
    ("chasse_trorks", ["trork"], "trorks", ["Combattant Trork", "Briseur de Trorks", "Fléau des Trorks", "Conquérant Trork", "Seigneur des Clans Trorks"], "FOR VIT", EASY),
    ("chasse_araignees", ["spider"], "araignées", ["Écraseur d'Araignées", "Briseur de Toiles", "Tueur d'Arachnides", "Terreur des Nids", "Reine-Tueuse"], "AGI END", EASY),
    ("chasse_loups", ["wolf"], "loups", ["Tueur de Loups", "Chasseur de Meutes", "Briseur de Meutes", "Roi des Loups", "Fin des Hurlements"], "AGI FOR", EASY),
    ("chasse_bandits", ["bandit"], "bandits", ["Justicier", "Fléau des Bandits", "Shérif", "Marshal", "Loi Vivante"], "FOR AGI", EASY),
    ("chasse_pirates", ["pirate"], "pirates", ["Chasseur de Pirates", "Fléau des Mers", "Amiral", "Terreur des Corsaires", "Grand Amiral"], "FOR AGI", EASY),
    ("chasse_sauriens", ["saurian"], "sauriens", ["Pisteur de Sauriens", "Dominateur Saurien", "Fléau des Écailles", "Extincteur Saurien", "Dernier des Écailles"], "FOR END", EASY),
    ("chasse_marais", ["fen"], "créatures des marais", ["Explorateur des Marais", "Seigneur des Marais", "Empereur des Marais", "Fléau des Tourbières", "Roi des Brumes"], "VIT END", EASY),
    ("chasse_gibier", ["deer", "boar", "ram", "chicken", "cow"], "animaux", ["Chasseur", "Chasseur Confirmé", "Grand Chasseur", "Maître Veneur", "Roi de la Chasse"], "AGI CHA", EASY),
    ("chasse_aquatique", ["fish", "shark", "squid", "crab"], "créatures marines", ["Pêcheur Aguerri", "Terreur des Mers", "Roi des Océans", "Léviathan", "Seigneur des Abysses"], "VIT AGI", EASY),
    ("chasse_outlanders", ["outlander"], "outlanders", ["Résistant", "Fléau des Outlanders", "Annihilateur", "Gardien des Frontières", "Rempart du Monde"], "FOR END", MID),
    ("chasse_vide", ["void"], "créatures du Vide", ["Touché par le Vide", "Marcheur du Vide", "Conquérant du Vide", "Souverain du Vide", "Briseur du Néant"], "INT END", MID),
    ("chasse_esprits", ["spirit"], "esprits", ["Touché par les Esprits", "Exorciste", "Maître des Esprits", "Souverain des Esprits", "Voix de l'Au-delà"], "INT CHA", MID),
    ("chasse_elementaires", ["elemental"], "élémentaires", ["Chasseur d'Éléments", "Maître des Éléments", "Seigneur Élémentaire", "Dompteur des Tempêtes", "Cœur des Éléments"], "INT VIT", MID),
    ("chasse_golems", ["golem"], "golems", ["Tailleur de Pierre", "Briseur de Golems", "Destructeur de Golems", "Ruine des Golems", "Fléau des Anciens"], "FOR END", MID),
    ("chasse_scaraks", ["scarak"], "scaraks", ["Exterminateur", "Fléau des Ruches", "Tueur de Reines", "Fin de l'Essaim", "Brûleur de Ruches"], "AGI END", MID),
    ("chasse_ours", ["bear"], "ours", ["Tueur d'Ours", "Dompteur d'Ours", "Roi des Ours", "Grand Ours", "Esprit de l'Ours"], "FOR VIT", MID),
    ("chasse_dinosaures", ["raptor", "trilobite", "pterodactyl"], "créatures préhistoriques", ["Chasseur Préhistorique", "Terreur du Jurassique", "Extinction de Masse", "Météore", "Fin des Âges"], "FOR AGI", MID),
]
SERIES_RAR = [C, R, E, U, L]
for sid, keys, label, names, stats, steps in SERIES:
    target = keys[0]
    dmg = [0, 5, 10, 15, 25]
    ranks = []
    for i, (nm, n) in enumerate(zip(names, steps)):
        fx = [("DMG_MOB", target, dmg[i])] if dmg[i] else []
        if i == 4:
            fx.append(("RED_MOB", target, 10))
        ranks.append(rk(nm, SERIES_RAR[i], n, f"Vaincre {fmt(n)} {label}.", stats, fx=fx, factor=0.6))
    T(sid, "COMBAT", {"t": "kills", "k": keys}, ranks)

# Monstres puissants (boss de zone)
BOSS_ZONE = [
    ("chasse_spectres", ["wraith"], "spectres", ["Bannisseur", "Purificateur des Âmes", "Fléau des Spectres", "Lumière des Tombes"], "INT CHA"),
    ("chasse_loups_garous", ["werewolf"], "loups-garous", ["Chasseur de Lune", "Tueur de Loups-Garous", "Briseur de Malédiction", "Argent Vivant"], "FOR AGI"),
    ("chasse_yetis", ["yeti"], "yétis", ["Conquérant des Neiges", "Tueur de Yétis", "Roi des Glaces", "Hiver Éternel"], "VIT END"),
    ("chasse_hedera", ["hedera"], "Hedera", ["Faucheur de Plantes", "Tueur de Hedera", "Destructeur de la Nature", "Fin de la Forêt"], "FOR INT"),
    ("chasse_chevaliers_ombre", ["shadow knight"], "chevaliers de l'ombre", ["Vainqueur de l'Ombre", "Briseur d'Ombres", "Seigneur de l'Ombre", "Aube Éternelle"], "FOR END"),
    ("chasse_baleines", ["whale"], "baleines", ["Chasseur de Baleine", "Harponneur", "Terreur des Géants", "Roi des Profondeurs"], "VIT END"),
]
for sid, keys, label, names, stats in BOSS_ZONE:
    steps = [10, 50, 200, 750]
    ranks = [rk(names[i], [R, E, U, L][i], steps[i], f"Vaincre {fmt(steps[i])} {label}.", stats,
                fx=[("DMG_MOB", keys[0], [5, 10, 18, 25][i])], factor=0.7) for i in range(4)]
    T(sid, "BOSS", {"t": "kills", "k": keys}, ranks)

T("chasse_dragons", "BOSS", {"t": "kills", "k": ["dragon"]}, [
    rk("Défiant des Dragons", R, 25, "Vaincre 25 dragons.", "FOR VIT", fx=[("DMG_MOB", "dragon", 5)], factor=0.8),
    rk("Tueur de Dragons", E, 200, "Vaincre 200 dragons.", "FOR VIT", fx=[("DMG_MOB", "dragon", 12)], factor=0.8),
    rk("Destructeur Draconique", U, 1000, "Vaincre 1 000 dragons.", "FOR VIT END", fx=[("DMG_MOB", "dragon", 20)], factor=0.8),
    rk("Dieu des Dragons", L, 5000, "Vaincre 5 000 dragons.", "FOR VIT END", fx=[("DMG_MOB", "dragon", 30), ("RED_MOB", "dragon", 15)], factor=0.8),
])
T("chasse_alphas", "BOSS", {"t": "kills", "k": ["alpha"]}, [
    rk("Pisteur d'Alphas", R, 5, "Vaincre 5 alphas (1 sur 100 dans la nature).", "AGI CHA", fx=[("DMG_MOB", "alpha", 5)]),
    rk("Chasseur d'Alphas", E, 25, "Vaincre 25 alphas.", "AGI FOR", fx=[("DMG_MOB", "alpha", 10)]),
    rk("Tueur de Meneurs", U, 100, "Vaincre 100 alphas.", "AGI FOR", fx=[("DMG_MOB", "alpha", 18)]),
    rk("Prédateur Suprême", L, 400, "Vaincre 400 alphas.", "AGI FOR END", fx=[("DMG_MOB", "alpha", 25)], passive=("GIANT_SLAYER", 2)),
])

# Boss mondiaux : un titre a rangs par boss
WORLD = [
    ("boss_roi_mort", "eldanior_roi_de_la_mort", "le Roi de la Mort", ["Défieur de la Mort", "Tueur de Rois", "Fossoyeur du Roi"], "INT VIT"),
    ("boss_ursaroth", "eldanior_ursaroth", "Ursaroth", ["Brise-Braises", "Fléau d'Ursaroth", "Cendre d'Ursaroth"], "FOR VIT"),
    ("boss_vel_kazhar", "eldanior_vel_kazhar", "Vel'Kazhar", ["Défieur d'Ébène", "Tueur de Vel'Kazhar", "Fin de l'Ébène et de l'Or"], "FOR END"),
    ("boss_gorgoth", "eldanior_gorgoth", "Gorgoth", ["Brise-Cendres", "Tueur de Tyran", "Fin de Gorgoth"], "FOR END"),
    ("boss_ignarok", "eldanior_ignarok", "Ignarok", ["Fondeur de Titan", "Briseur de Fer Ardent", "Fin d'Ignarok"], "END VIT"),
]
for sid, key, label, names, stats in WORLD:
    T(sid, "BOSS", {"t": "kills", "k": [key]}, [
        rk(names[0], E, 1, f"Vaincre {label}.", stats, fx=[("DMG_MOB", key, 10)]),
        rk(names[1], U, 5, f"Vaincre {label} 5 fois.", stats, fx=[("DMG_MOB", key, 18)]),
        rk(names[2], L, 25, f"Vaincre {label} 25 fois.", stats, fx=[("DMG_MOB", key, 25), ("RED_MOB", key, 15)]),
    ])
T("boss_kokuo_ryu", "BOSS", {"t": "kills", "k": ["eldanior_ryu_celeste"]}, [
    rk("Défieur du Ciel", U, 1, "Vaincre Kokuō-Ryū, le Dragon Céleste Impérial.", "FOR AGI", fx=[("DMG_MOB", "dragon", 10)]),
    rk("Chasseur de Dragon Noir", L, 10, "Vaincre Kokuō-Ryū 10 fois.", "FOR AGI END", fx=[("DMG_MOB", "dragon", 20)]),
    rk("Tueur du Dragon Céleste", D, 50, "Vaincre Kokuō-Ryū 50 fois.", "FOR VIT AGI END", fx=[("DMG_MOB", "dragon", 30), ("RED_MOB", "dragon", 15)],
       passive=("DRAGON_SCALES", 3)),
])
T("tueur_de_rois", "BOSS", {"t": "kills_each", "k": ["eldanior_roi_de_la_mort", "eldanior_ursaroth", "eldanior_vel_kazhar",
                                                   "eldanior_gorgoth", "eldanior_ignarok", "eldanior_ryu_celeste"]}, [
    rk("Fléau des Couronnes", L, 1, "Vaincre chacun des six boss mondiaux.", "FOR VIT INT END AGI CHA", fx=[("DMG_MOB", "eldanior", 15)]),
], trial={"desc": "Vaincre un boss mondial sans mourir.", "c": [q("kills", 1, ["eldanior_roi_de_la_mort", "eldanior_ursaroth",
          "eldanior_vel_kazhar", "eldanior_gorgoth", "eldanior_ignarok", "eldanior_ryu_celeste"])], "reset": ["deaths"]})

# Premiers tueurs (un seul joueur du serveur, pour toujours)
for key, label, short in [("eldanior_roi_de_la_mort", "du Roi de la Mort", "roi_mort"), ("eldanior_ursaroth", "d'Ursaroth", "ursaroth"),
                          ("eldanior_vel_kazhar", "de Vel'Kazhar", "vel_kazhar"), ("eldanior_gorgoth", "de Gorgoth", "gorgoth"),
                          ("eldanior_ignarok", "d'Ignarok", "ignarok"), ("eldanior_ryu_celeste", "de Kokuō-Ryū", "kokuo_ryu")]:
    T("premier_" + short, "BOSS", {"t": "kills", "k": [key]}, [
        rk(f"Premier Tueur {label}", U, 1, f"Être le premier joueur du serveur à vaincre le boss mondial.", "FOR VIT INT END AGI CHA",
           fx=[("DMG_MOB", key, 15)]),
    ], first=short)

# Totaux
T("massacre", "COMBAT", {"t": "total_kills"}, [
    rk("Baptisé du Sang", C, 1000, "Vaincre 1 000 monstres.", "FOR"),
    rk("Âme de Guerrier", R, 10000, "Vaincre 10 000 monstres.", "FOR END"),
    rk("Destructeur de Masse", E, 50000, "Vaincre 50 000 monstres.", "FOR END", fx=[("DMG_MOB", "all", 3)]),
    rk("Seigneur de la Mort", U, 200000, "Vaincre 200 000 monstres.", "FOR END VIT", fx=[("DMG_MOB", "all", 6)]),
    rk("Apocalypse", L, 1000000, "Vaincre 1 000 000 de monstres.", "FOR END VIT", fx=[("DMG_MOB", "all", 10)], passive=("KILL_MOMENTUM", 3)),
])
T("chasseur_polyvalent", "COMBAT", {"t": "kills_each", "k": ["skeleton", "zombie", "goblin", "trork", "outlander", "void", "spirit",
                                                         "golem", "scarak", "dragon"]}, [
    rk("Polyvalent", E, 500, "Vaincre 500 monstres de chacune des 10 grandes familles.", "FOR VIT INT END AGI CHA"),
    rk("Maître Chasseur", U, 3000, "Vaincre 3 000 monstres de chacune des 10 grandes familles.", "FOR VIT INT END AGI CHA", fx=[("DMG_MOB", "all", 4)]),
    rk("Dieu Chasseur", L, 15000, "Vaincre 15 000 monstres de chacune des 10 grandes familles.", "FOR VIT INT END AGI CHA",
       fx=[("DMG_MOB", "all", 8)]),
])
T("plus_grand_chasseur", "COMBAT", {"t": "total_kills"}, [
    rk("Plus Grand Chasseur du Royaume", L, 10000, "Être le premier du classement des monstres vaincus (10 000 au moins).",
       "FOR VIT INT END AGI CHA", fx=[("DMG_MOB", "all", 5)]),
], held="mobs", rev=True)

# ======================================================================================================================
# PVP ET DUELS
# ======================================================================================================================
T("pvp", "PVP", {"t": "pvp_kills"}, [
    rk("Bagarreur", C, 25, "Vaincre 25 joueurs.", "FOR AGI"),
    rk("Gladiateur", R, 150, "Vaincre 150 joueurs.", "FOR AGI", fx=[("DMG_PVP", "all", 2)]),
    rk("Cauchemar", E, 750, "Vaincre 750 joueurs.", "FOR AGI END", fx=[("DMG_PVP", "all", 4)]),
    rk("Tyran", U, 2500, "Vaincre 2 500 joueurs.", "FOR AGI END", fx=[("DMG_PVP", "all", 6), ("RED_PVP", "all", 3)]),
    rk("Dieu du Carnage", L, 7500, "Vaincre 7 500 joueurs.", "FOR AGI END VIT", fx=[("DMG_PVP", "all", 9), ("RED_PVP", "all", 5)]),
])
T("serie_pvp", "PVP", {"t": "best_streak"}, [
    rk("Déchaîné", R, 5, "5 joueurs vaincus sans mourir.", "AGI"),
    rk("Domination", E, 10, "10 joueurs vaincus sans mourir.", "AGI FOR", fx=[("DMG_PVP", "all", 3)]),
    rk("Inarrêtable", U, 20, "20 joueurs vaincus sans mourir.", "AGI FOR", fx=[("DMG_PVP", "all", 5)]),
    rk("Fléau Incarné", L, 40, "40 joueurs vaincus sans mourir.", "AGI FOR END", fx=[("DMG_PVP", "all", 8)], passive=("BLOODTHIRST", 2)),
])
T("kdr", "PVP", {"t": "kdr"}, [
    rk("Prédateur", E, 3, "Ratio victimes / morts de 3 (200 joueurs vaincus au moins).", "FOR AGI", req=[q("pvp_kills", 200)]),
    rk("Dominateur", U, 6, "Ratio victimes / morts de 6 (750 joueurs vaincus au moins).", "FOR AGI", fx=[("RED_PVP", "all", 4)], req=[q("pvp_kills", 750)]),
    rk("Intouchable du PvP", L, 12, "Ratio victimes / morts de 12 (2 000 joueurs vaincus au moins).", "FOR AGI END",
       fx=[("RED_PVP", "all", 8)], req=[q("pvp_kills", 2000)]),
], rev=True)
T("seigneur_de_guerre", "PVP", {"t": "pvp_kills"}, [
    rk("Seigneur de la Guerre", L, 500, "Être le premier du classement PvP (500 joueurs vaincus au moins).", "FOR VIT AGI END",
       fx=[("DMG_PVP", "all", 6)]),
], held="pvp", rev=True)
T("duel", "DUEL", {"t": "duel_wins"}, [
    rk("Combattant", C, 25, "Gagner 25 duels.", "AGI"),
    rk("Duelliste", R, 150, "Gagner 150 duels.", "AGI FOR", fx=[("DMG_PVP", "all", 2)]),
    rk("Maître Duelliste", E, 500, "Gagner 500 duels.", "AGI FOR", fx=[("DMG_PVP", "all", 4)]),
    rk("Grand Maître du Duel", U, 1500, "Gagner 1 500 duels.", "AGI FOR END", fx=[("DMG_PVP", "all", 6)], passive=("DUELIST", 2)),
    rk("Légende du Duel", L, 4000, "Gagner 4 000 duels.", "AGI FOR END", fx=[("DMG_PVP", "all", 8)], passive=("DUELIST", 4)),
])
T("serie_duel", "DUEL", {"t": "duel_streak"}, [
    rk("Invaincu", R, 5, "5 duels gagnés d'affilée.", "AGI"),
    rk("Gladiateur Suprême", E, 15, "15 duels gagnés d'affilée.", "AGI FOR"),
    rk("Dieu de l'Arène", U, 30, "30 duels gagnés d'affilée.", "AGI FOR", fx=[("RED_PVP", "all", 4)]),
    rk("Cent Duels sans Défaite", L, 100, "100 duels gagnés d'affilée.", "AGI FOR END", fx=[("RED_PVP", "all", 6)], passive=("DUELIST_WARD", 3)),
])
T("perfection", "DUEL", {"t": "duel_wins"}, [
    rk("Perfection", L, 100, "Gagner 100 duels sans en avoir jamais perdu un seul.", "AGI FOR END", fx=[("DMG_PVP", "all", 6)],
       req=[q("duel_losses", 0, op="le")]),
], rev=True)
T("champion_arene", "DUEL", {"t": "duel_wins"}, [
    rk("Champion de l'Arène", L, 100, "Être le premier du classement des duels (100 victoires au moins).", "FOR VIT AGI END",
       fx=[("DMG_PVP", "all", 5), ("RED_PVP", "all", 5)]),
], held="duel", rev=True)
T("lame_immaculee", "DUEL", {"t": "duel_wins"}, [
    rk("Lame Immaculée", U, 200, "Gagner 200 duels.", "AGI FOR", fx=[("CRIT", "all", 4)]),
], trial={"desc": "Gagner 10 duels d'affilée sans perdre ni mourir.", "c": [q("duel_wins", 10)], "reset": ["duel_losses", "deaths"]})

# ======================================================================================================================
# ARTS MARTIAUX (voie martiale, techniques, Dojo) — affinite martiale
# ======================================================================================================================
MARTIAL_NAMES = ["Disciple de la Voie", "Expert de la Voie", "Maître de la Voie", "Grand Maître de la Voie", "Saint de la Voie",
                 "Maître Suprême", "Unité avec le Ciel"]
MARTIAL_TEXT = ["Disciple Martial", "Expert Martial", "Maître Martial", "Grand Maître Martial", "Saint Martial", "Maître Suprême",
                "Dieu Martial"]
T("voie_martiale", "ARTS_MARTIAUX", {"t": "martial"}, [
    rk(MARTIAL_NAMES[i], [R, R, E, E, U, L, D][i], i + 2, f"Devenir {MARTIAL_TEXT[i]}.", "FOR AGI END",
       fx=[("UNARMED", "all", [3, 5, 8, 10, 14, 20, 30][i])],
       passive=("SWORD_HEART", 2) if i == 5 else ("SWORD_HEART", 4) if i == 6 else None) for i in range(7)
], aff="martial", rev=True)
T("poing_de_fer", "ARTS_MARTIAUX", {"t": "counter", "k": "mains_nues"}, [
    rk("Poing de Fer", R, 2000, "Porter 2 000 coups à mains nues.", "FOR", fx=[("UNARMED", "all", 5)]),
    rk("Paume qui Brise les Pierres", E, 15000, "Porter 15 000 coups à mains nues.", "FOR END", fx=[("UNARMED", "all", 10)]),
    rk("Poing qui Fend les Montagnes", U, 60000, "Porter 60 000 coups à mains nues.", "FOR END", fx=[("UNARMED", "all", 18)]),
], aff="martial")
T("meridiens", "ARTS_MARTIAUX", {"t": "counter", "k": "meditation_s"}, [
    rk("Méridiens Ouverts", R, 10 * 3600, "10 heures de méditation martiale.", "INT END"),
    rk("Souffle Profond", E, 50 * 3600, "50 heures de méditation martiale.", "INT END VIT", fx=[("MANA", "all", 150)]),
    rk("Esprit Immobile", U, 150 * 3600, "150 heures de méditation martiale.", "INT END VIT", passive=("CALM_MIND", 2)),
], aff="martial")
T("erudit_des_manuels", "ARTS_MARTIAUX", {"t": "counter", "k": "technique_martiale"}, [
    rk("Lecteur de Manuels", R, 5, "Apprendre 5 techniques martiales.", "FOR AGI"),
    rk("Érudit des Manuels", E, 20, "Apprendre 20 techniques martiales.", "FOR AGI END"),
    rk("Bibliothèque Vivante", L, 35, "Apprendre les 35 techniques martiales.", "FOR AGI END", passive=("QUICK_REFLEXES", 3)),
], aff="martial")
T("eleve_des_senseis", "ARTS_MARTIAUX", {"t": "distinct", "k": "sensei:"}, [
    rk("Défieur de Dojo", E, 1, "Vaincre un Sensei en duel.", "FOR AGI"),
    rk("Élève des Cinq Maîtres", U, 5, "Vaincre 5 Sensei différents en duel.", "FOR VIT INT END AGI CHA"),
    rk("Briseur de Dojos", L, 10, "Vaincre 10 Sensei différents en duel.", "FOR VIT INT END AGI CHA", fx=[("UNARMED", "all", 10)]),
], aff="martial")
T("vainqueur_du_dojo", "ARTS_MARTIAUX", {"t": "counter", "k": "duel_pnj"}, [
    rk("Partenaire d'Entraînement", R, 10, "Gagner 10 duels martiaux contre des maîtres du dojo.", "AGI"),
    rk("Vainqueur du Dojo", E, 50, "Gagner 50 duels martiaux contre des maîtres du dojo.", "FOR AGI"),
    rk("Terreur des Dojos", U, 200, "Gagner 200 duels martiaux contre des maîtres du dojo.", "FOR AGI END", fx=[("CRIT", "all", 4)]),
], aff="martial")
T("briseur_de_mannequin", "ARTS_MARTIAUX", {"t": "counter", "k": "mannequin_max"}, [
    rk("Coup Net", R, 2000, "Infliger 2 000 dégâts en un coup au Mannequin du Dojo.", "FOR"),
    rk("Coup Foudroyant", E, 20000, "Infliger 20 000 dégâts en un coup au Mannequin du Dojo.", "FOR AGI", fx=[("DMG", "all", 3)]),
    rk("Briseur de Mannequin", U, 100000, "Infliger 100 000 dégâts en un coup au Mannequin du Dojo.", "FOR AGI", fx=[("DMG", "all", 6)]),
], aff="martial")
T("corps_de_diamant", "ARTS_MARTIAUX", {"t": "counter", "k": "elixir"}, [
    rk("Corps Purifié", R, 10, "Prendre 10 pilules ou trésors de cultivation.", "VIT END"),
    rk("Corps de Jade", E, 60, "Prendre 60 pilules ou trésors de cultivation.", "VIT END", fx=[("HP", "all", 150)]),
    rk("Corps de Diamant", L, 250, "Prendre 250 pilules ou trésors de cultivation.", "VIT END", fx=[("HP", "all", 300), ("RED_MOB", "all", 5)]),
], aff="martial")

# ======================================================================================================================
# EXPLORATION, DONJONS, FAILLES
# ======================================================================================================================
T("coffres", "EXPLORATION", {"t": "chests"}, [
    rk("Fouineur", C, 25, "Découvrir 25 coffres au trésor.", "CHA"),
    rk("Pilleur de Coffres", R, 150, "Découvrir 150 coffres au trésor.", "CHA AGI", fx=[("LOOT", "all", 2)]),
    rk("Chasseur de Trésors", E, 500, "Découvrir 500 coffres au trésor.", "CHA AGI", fx=[("LOOT", "all", 4)]),
    rk("Roi des Trésors", U, 1500, "Découvrir 1 500 coffres au trésor.", "CHA AGI", fx=[("LOOT", "all", 7), ("MONEY", "all", 5)]),
    rk("Dieu des Trésors", L, 4000, "Découvrir 4 000 coffres au trésor.", "CHA AGI", fx=[("LOOT", "all", 10), ("MONEY", "all", 8)],
       passive=("TREASURE_HUNTER", 3)),
])
T("territoires", "EXPLORATION", {"t": "territories"}, [
    rk("Voyageur", C, 10, "Découvrir 10 territoires.", "AGI"),
    rk("Baroudeur", R, 40, "Découvrir 40 territoires.", "AGI END", fx=[("SPEED", "all", 2)]),
    rk("Cartographe", E, 100, "Découvrir 100 territoires.", "AGI END", fx=[("SPEED", "all", 4)]),
    rk("Cartographe Royal", U, 200, "Découvrir 200 territoires.", "AGI END CHA", fx=[("SPEED", "all", 6)]),
])
T("donjons", "EXPLORATION", {"t": "dungeons"}, [
    rk("Aventurier Téméraire", R, 3, "Découvrir 3 donjons.", "FOR END"),
    rk("Explorateur de Donjons", E, 10, "Découvrir 10 donjons.", "FOR END"),
    rk("Conquérant des Profondeurs", U, 25, "Découvrir 25 donjons.", "FOR END VIT"),
    rk("Légende des Donjons", L, 50, "Découvrir 50 donjons.", "FOR END VIT", fx=[("LOOT", "all", 5)]),
])
for rank, rar, steps, names in [("F", C, [3, 15, 50], ["Nettoyeur de Failles F", "Habitué des Failles F", "Fléau des Failles F"]),
                                ("D", R, [3, 15, 50], ["Nettoyeur de Failles D", "Habitué des Failles D", "Fléau des Failles D"]),
                                ("B", E, [3, 15, 50], ["Nettoyeur de Failles B", "Habitué des Failles B", "Fléau des Failles B"]),
                                ("S", U, [1, 10, 30], ["Survivant de la Faille S", "Briseur de Failles S", "Maître des Failles"])]:
    T("failles_" + rank.lower(), "EXPLORATION", {"t": "counter", "k": "faille:" + rank}, [
        rk(names[i], min(rar + i, L), steps[i], f"Refermer {fmt(steps[i])} faille{'s' if steps[i] > 1 else ''} de rang {rank} (ou plus haut).",
           "FOR VIT END", fx=[("LOOT", "all", [2, 4, 6][i])]) for i in range(3)
    ])
T("briseur_de_failles", "EXPLORATION", {"t": "counter", "k": "faille:C"}, [
    rk("Briseur de Failles", E, 3, "Refermer 3 failles de rang C (ou plus haut).", "FOR VIT END", fx=[("DMG_MOB", "all", 3)]),
], trial={"desc": "Refermer une faille de rang C (ou plus haut) sans mourir.", "c": [q("counter", 1, "faille:C")], "reset": ["deaths"]})
T("premier_arrive", "EXPLORATION", {"t": "counter", "k": "coffre_boss"}, [
    rk("Premier Arrivé", R, 5, "Prendre 5 coffres de boss tombés du portail.", "AGI CHA"),
    rk("Pilleur de Boss", E, 25, "Prendre 25 coffres de boss.", "AGI CHA", fx=[("LOOT", "all", 4)]),
    rk("Vautour Royal", U, 100, "Prendre 100 coffres de boss.", "AGI CHA", fx=[("LOOT", "all", 8)]),
])

# ======================================================================================================================
# ECONOMIE, SOCIAL, NOBLESSE, FOI, DIGNITE
# ======================================================================================================================
T("fortune", "ECONOMIE", {"t": "money"}, [
    rk("Prospère", C, 50000, "Posséder 50 000 pièces.", "CHA"),
    rk("Bourgeois", R, 500000, "Posséder 500 000 pièces.", "CHA", fx=[("MONEY", "all", 3)]),
    rk("Magnat", E, 5000000, "Posséder 5 000 000 de pièces.", "CHA", fx=[("MONEY", "all", 6)]),
    rk("Crésus", U, 50000000, "Posséder 50 000 000 de pièces.", "CHA INT", fx=[("MONEY", "all", 10)]),
    rk("Empereur Doré", L, 500000000, "Posséder 500 000 000 de pièces.", "CHA INT", fx=[("MONEY", "all", 15)], passive=("FORTUNE", 3)),
], rev=True)
T("bon_payeur", "ECONOMIE", {"t": "counter", "k": "pret_rembourse"}, [
    rk("Bon Payeur", R, 3, "Rembourser 3 prêts de la banque.", "CHA"),
    rk("Client Respecté", E, 10, "Rembourser 10 prêts de la banque.", "CHA", fx=[("MONEY", "all", 4)]),
])
T("endette_notoire", "ECONOMIE", {"t": "counter", "k": "pret_defaut"}, [
    rk("Endetté Notoire", R, 1, "Ne pas rembourser un prêt de la banque.", "AGI"),
], hidden=True, hint="La banque n'oublie jamais un mauvais payeur.")
T("tete_mise_a_prix", "SOCIAL", {"t": "bounty"}, [
    rk("Recherché", R, 10000, "Avoir une prime de 10 000 sur la tête.", "AGI"),
    rk("Le Plus Recherché", E, 100000, "Avoir une prime de 100 000 sur la tête.", "AGI FOR"),
    rk("Tête Mise à Prix", U, 1000000, "Avoir une prime de 1 000 000 sur la tête.", "AGI FOR", fx=[("DMG_PVP", "all", 5)]),
], rev=True)
T("noblesse", "SOCIAL", {"t": "nobility"}, [
    rk("Sang Noble", R, 2, "Entrer dans la noblesse (au-dessus de Chevalier).", "CHA VIT"),
    rk("Haute Noblesse", E, 4, "Atteindre le rang de Duc ou de Marquis.", "CHA VIT INT"),
    rk("Sang Royal", L, 6, "Porter la couronne.", "FOR VIT INT END AGI CHA", fx=[("MONEY", "all", 5)]),
], rev=True)
T("sang_ancien", "SOCIAL", {"t": "patriarch"}, [
    rk("Fondateur de Lignée", E, 1, "Être Patriarche d'une maison.", "CHA VIT"),
    rk("Sang Ancien", U, 1, "Être Patriarche et Marquis ou plus.", "FOR VIT INT END AGI CHA", req=[q("nobility", 5)]),
], rev=True)
T("guilde", "SOCIAL", {"t": "guild"}, [
    rk("Membre de Guilde", C, 1, "Entrer dans une guilde.", "VIT"),
    rk("Officier de Guilde", R, 2, "Devenir officier d'une guilde.", "VIT CHA"),
    rk("Chef de Guilde", E, 3, "Diriger une guilde.", "VIT CHA FOR"),
], rev=True)
T("foi", "FOI", {"t": "faith"}, [
    rk("Dévot", C, 50, "Atteindre 50 de Foi.", "INT"),
    rk("Béni", R, 250, "Atteindre 250 de Foi.", "INT CHA"),
    rk("Saint", E, 750, "Atteindre 750 de Foi.", "INT CHA VIT"),
    rk("Prophète", U, 1500, "Atteindre 1 500 de Foi.", "INT CHA VIT", fx=[("MANA", "all", 200)]),
    rk("Messie", L, 2500, "Atteindre 2 500 de Foi.", "INT CHA VIT", fx=[("MANA", "all", 400)], passive=("PURIFICATION", 3)),
], rev=True)
T("eglise", "FOI", {"t": "church"}, [
    rk("Serviteur Sacré", R, 2, "Servir l'Église au-dessus du rang de Religieux.", "INT CHA"),
    rk("Béni du Pape", E, 4, "Devenir Cardinal, Saint ou Pape.", "INT CHA VIT"),
], rev=True)
T("dignite", "DIGNITE", {"t": "dignity"}, [
    rk("Dignité Montante", C, 20, "Atteindre 20 de Dignité.", "CHA"),
    rk("Présence Imposante", R, 100, "Atteindre 100 de Dignité.", "CHA FOR"),
    rk("Dignité Absolue", E, 300, "Atteindre 300 de Dignité.", "CHA FOR VIT"),
    rk("Dignité Royale", U, 600, "Atteindre 600 de Dignité.", "CHA FOR VIT"),
    rk("Dignité Draconique", L, 1000, "Atteindre 1 000 de Dignité.", "CHA FOR VIT END", passive=("DEFIANT_GAZE", 3)),
], rev=True)

# ======================================================================================================================
# ARTISANAT ET METIERS (niveau 1 a 50)
# ======================================================================================================================
METIERS = [("CHARPENTERIE", "Charpentier"), ("FORGE", "Forgeron"), ("CUISINE", "Cuisinier"), ("CUIR", "Tanneur"),
           ("COUTURE", "Couturier"), ("MACONNERIE", "Maçon"), ("EBENISTERIE", "Ébéniste"), ("ALCHIMIE", "Alchimiste"),
           ("JARDINAGE", "Jardinier"), ("PECHE", "Pêcheur"), ("ARCANES", "Arcaniste"), ("FORGE_DIVINE", "Forgeron Divin")]
for key, nom in METIERS:
    divine = key == "FORGE_DIVINE"
    T("metier_" + key.lower(), "CRAFT", {"t": "prof", "k": key}, [
        rk(f"Apprenti {nom}" if not divine else "Main Bénie", R if divine else C, 15, f"Atteindre le niveau 15 du métier.", "CHA INT"),
        rk(f"Compagnon {nom}" if not divine else "Main Sacrée", E if divine else R, 30, f"Atteindre le niveau 30 du métier.", "CHA INT"),
        rk(f"Maître {nom}" if not divine else "Main des Dieux", U if divine else E, 50, f"Atteindre le niveau 50 du métier.", "CHA INT END",
           fx=[("XP", "all", 3)]),
    ])
T("maitre_des_arts", "CRAFT", {"t": "prof_min"}, [
    rk("Touche-à-Tout", E, 25, "Tous les métiers au niveau 25.", "CHA INT END"),
    rk("Maître des Douze Arts", L, 50, "Tous les métiers au niveau 50.", "FOR VIT INT END AGI CHA", passive=("GREEN_THUMB", 3)),
])

# ======================================================================================================================
# MAGIE ET COMPETENCES
# ======================================================================================================================
T("bibliothecaire", "MAGIE", {"t": "counter", "k": "manuel_magie"}, [
    rk("Lecteur Assidu", R, 10, "Apprendre 10 runes dans des manuels de magie.", "INT"),
    rk("Érudit des Runes", E, 40, "Apprendre 40 runes dans des manuels de magie.", "INT CHA", fx=[("MANA", "all", 150)]),
    rk("Grand Bibliothécaire", L, 100, "Apprendre 100 runes dans des manuels de magie.", "INT CHA", fx=[("MANA", "all", 400)],
       passive=("RUNE_FLOW", 3)),
])
T("passifs", "MAGIE", {"t": "passives"}, [
    rk("Esprit Curieux", R, 10, "Apprendre 10 compétences passives.", "INT"),
    rk("Maître des Compétences", E, 25, "Apprendre 25 compétences passives.", "INT VIT"),
    rk("Arsenal Vivant", U, 50, "Apprendre 50 compétences passives.", "FOR VIT INT END AGI CHA"),
], rev=True)

# ======================================================================================================================
# FAMILIERS, BIJOUX, STATUTS
# ======================================================================================================================
T("familiers", "FAMILIERS", {"t": "distinct", "k": "familier_adulte:"}, [
    rk("Ami des Bêtes", R, 1, "Élever un familier jusqu'à l'âge adulte.", "CHA VIT"),
    rk("Éleveur", E, 5, "Élever 5 espèces de familiers jusqu'à l'âge adulte.", "CHA VIT"),
    rk("Maître des Nids", L, 18, "Élever les 18 espèces de familiers jusqu'à l'âge adulte.", "CHA VIT AGI", passive=("MENTOR", 3)),
])
T("pare_d_or", "SPECIAL", {"t": "counter", "k": "bijoux_legendaires"}, [
    rk("Paré d'Or", E, 2, "Porter 2 bijoux légendaires ou plus en même temps.", "CHA"),
    rk("Trésor Vivant", U, 3, "Porter 3 bijoux légendaires ou plus en même temps.", "CHA INT"),
])
T("maudit_mais_debout", "SURVIE", {"t": "counter", "k": "maledictions_max"}, [
    rk("Maudit mais Debout", E, 3, "Survivre avec 3 malédictions actives en même temps.", "VIT END"),
    rk("Porteur de Fléaux", U, 5, "Survivre avec 5 malédictions actives en même temps.", "VIT END", passive=("CURSE_REFLECT", 2)),
], hidden=True, hint="Certains portent leurs malédictions comme des médailles.")
T("survie", "SURVIE", {"t": "deaths"}, [
    rk("Obstiné", C, 50, "Mourir 50 fois et revenir.", "VIT"),
    rk("Revenant", R, 300, "Mourir 300 fois et revenir.", "VIT END"),
    rk("Immortel Maudit", E, 1000, "Mourir 1 000 fois et revenir.", "VIT END", fx=[("HP", "all", 100)]),
    rk("Compagnon de la Faucheuse", U, 3000, "Mourir 3 000 fois et revenir.", "VIT END", fx=[("HP", "all", 200), ("RED_MOB", "all", 4)]),
])

# ======================================================================================================================
# TITRES CACHES
# ======================================================================================================================
T("ami_des_paisibles", "SOCIAL", {"t": "level"}, [
    rk("Ami des Peuples Paisibles", U, 300, "Atteindre le niveau 300 sans jamais avoir tué un Feran, un Kweebec ni un Slothian.",
       "CHA INT VIT", req=[q("kills", 0, ["feran", "kweebec", "slothian"], op="le")]),
], hidden=True, hint="Certains peuples se souviennent de ceux qui les ont épargnés.")
T("insomniaque", "PROGRESSION", {"t": "counter", "k": "temps_jeu_s"}, [
    rk("Insomniaque", E, 2000 * 3600, "Passer 2 000 heures dans le monde.", "FOR VIT INT END AGI CHA"),
], hidden=True, hint="Dort-il seulement ?")
T("vrai_heros", "LEGENDAIRE", {"t": "total_kills"}, [
    rk("Vrai Héros", L, 100000, "Vaincre 100 000 monstres sans jamais avoir tué un joueur.", "FOR VIT INT END AGI CHA",
       fx=[("DMG_MOB", "all", 6)], req=[q("pvp_kills", 0, op="le")]),
], hidden=True, hint="Une épée qui n'a jamais frappé d'innocent.", rev=True)

# ======================================================================================================================
# EXPLOITS COMBINES (legendaires)
# ======================================================================================================================
T("l_elu", "LEGENDAIRE", {"t": "level"}, [
    rk("L'Élu", D, 999, "Niveau 999, Surhumain et 500 000 monstres vaincus.", "FOR VIT INT END AGI CHA",
       fx=[("XP", "all", 10), ("DMG_MOB", "all", 8)], req=[q("all_stats", 1000), q("total_kills", 500000)]),
], rev=True)
T("collection", "COLLECTION", {"t": "titles"}, [
    rk("Collectionneur", R, 15, "Obtenir 15 titres.", "CHA"),
    rk("Encyclopédie Vivante", E, 40, "Obtenir 40 titres.", "CHA INT"),
    rk("Légende des Titres", U, 80, "Obtenir 80 titres.", "FOR VIT INT END AGI CHA"),
    rk("Dieu des Titres", L, 130, "Obtenir 130 titres.", "FOR VIT INT END AGI CHA", fx=[("XP", "all", 5)]),
])

# ======================================================================================================================
# CLASSES (affinite : effets x1,25 pour la classe concernee) — revocables (changer de classe retire le titre)
# ======================================================================================================================
for base, nom, stats, fx in [("warrior", "Guerrier", "FOR END", ("DMG", "all", 4)), ("mage", "Mage", "INT CHA", ("MANA", "all", 250)),
                             ("assassin", "Assassin", "AGI FOR", ("CRIT", "all", 4)), ("archer", "Archer", "AGI CHA", ("CRIT", "all", 4)),
                             ("merchant", "Marchand", "CHA INT", ("MONEY", "all", 6))]:
    T("vrai_" + base, "CLASSE", {"t": "class", "k": base}, [
        rk(f"Voie du {nom}", R, 1, f"Suivre la voie du {nom} (niveau 100).", stats, req=[q("level", 100)]),
        rk(f"Vrai {nom}", E, 1, f"Suivre la voie du {nom} (niveau 300).", stats, fx=[fx], req=[q("level", 300)]),
        rk(f"Maître {nom}", U, 1, f"Suivre la voie du {nom} (niveau 600).", stats, fx=[(fx[0], fx[1], fx[2] * 2)], req=[q("level", 600)]),
    ], aff=base, rev=True)

# ======================================================================================================================
# SPECIAUX (donnes par le code ou un admin)
# ======================================================================================================================
SPECIAUX = [
    ("novice", "Novice", C, "Titre de départ.", ""),
    ("land_owner", "Propriétaire", C, "Posséder une parcelle.", "CHA"),
    ("land_baron", "Baron Foncier", R, "Posséder plusieurs parcelles.", "CHA"),
    ("land_mogul", "Magnat Foncier", E, "Posséder de nombreuses parcelles.", "CHA INT"),
    ("land_emperor", "Empereur des Terres", U, "Posséder un empire de parcelles.", "CHA INT VIT"),
    ("city_owner", "Gouverneur", E, "Gouverner une ville.", "CHA VIT"),
    ("territory_owner", "Seigneur des Terres", U, "Posséder un territoire.", "CHA VIT FOR"),
    ("first_king", "Premier Roi", L, "Premier Roi d'Eldanior.", "FOR VIT INT END AGI CHA"),
    ("immortal", "Immortel", D, "Accordé par les dieux.", "VIT AGI END"),
    ("untouchable", "Intouchable", E, "Accordé par les dieux.", "VIT AGI"),
]
for sid, nom, rar, desc, stats in SPECIAUX:
    T(sid, "SPECIAL", None, [rk(nom, rar, 0, desc, stats)], special=True)

# « Premier » de la noblesse et de l'Eglise (2026-12-20) : automatiques, uniques au serveur (le Premier Roi reste la
# recompense de la quete La Naissance du Roi).
T("first_duc", "SOCIAL", {"t": "nobility"}, [
    rk("Premier Duc", E, 4, "Être le premier joueur du serveur à devenir Duc (ou plus).", "FOR VIT INT END AGI CHA"),
], first="duc")
T("first_marquis", "SOCIAL", {"t": "nobility"}, [
    rk("Premier Marquis", U, 5, "Être le premier joueur du serveur à devenir Marquis (ou plus).", "FOR VIT INT END AGI CHA"),
], first="marquis")
T("first_pope", "FOI", {"t": "church"}, [
    rk("Premier Pape", L, 6, "Être le premier joueur du serveur à devenir Pape.", "INT CHA VIT"),
], first="pape")
