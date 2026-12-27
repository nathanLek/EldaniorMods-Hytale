"""Generateur des bijoux (colliers, bagues) : conception.py -> icones, modeles 3D, objets, catalogue Java, doc.

Usage :
  python3 scripts/bijoux/gen_bijoux.py sheet <dossier>   planche d'icones (64 et 128 px) pour controle, rien n'est ecrit
  python3 scripts/bijoux/gen_bijoux.py all               ecrit tout dans src/main et docs/bijoux.md

Ecrit :
  src/main/resources/Server/Item/Items/Bijoux/<id>.json        objet (nom, qualite, description = bonus, categorie Bijoux)
  src/main/resources/Common/Items/Bijoux/<id>.blockymodel/.png modele au sol (sprite 32 px extrude, comme les butins)
  src/main/resources/Common/Icons/ItemsGenerated/<id>.png       icone 64 px
  src/main/resources/eldanior/bijoux.json                       catalogue lu par bijoux/BijouCatalog.java
  docs/bijoux.md                                                liste lisible
Dessin : moteur de sprites des butins (scripts/butin/sprites.py), une forme par bijou.
"""
import importlib.util, json, math, os, sys, zlib

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
sys.path.insert(0, os.path.join(HERE, "..", "butin"))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402
import sprites  # noqa: E402
from sprites import dk, lt, mix, GOLD, IVORY, LEATHER  # noqa: E402
import gen_butin  # noqa: E402  (model : sprite -> blockymodel)


def _load(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


BIJOUX = _load("bijoux_conception", os.path.join(HERE, "conception.py")).BIJOUX
STATUTS = {s.id: s for s in _load("statuts_conception", os.path.join(HERE, "..", "statuts", "conception.py")).STATUTS}

RARETE = ["Commun", "Rare", "Épique", "Unique", "Légendaire", "Divin"]
COULEUR = ["#c9d4e0", "#4fa3ff", "#b36bff", "#ff8c3a", "#ffd54a", "#ff4f6e"]          # = CraftBonuses.RARITY_COLOR
QUALITE = ["Common", "Rare", "Epic", "Unique", "Legendary", "Divin"]                  # Server/Item/Qualities
NIVEAU = [10, 60, 150, 260, 400, 600]                                                 # ItemLevel affiche
# = CraftBonuses.Kind (label, points ?)
KIND = {"FOR": ("Force", True), "VIT": ("Vitalité", True), "END": ("Endurance", True), "AGI": ("Agilité", True),
        "INT": ("Intelligence", True), "CHA": ("Chance", True), "CRIT": ("Critique", False), "DODGE": ("Esquive", False),
        "DEF": ("Défense", False), "DMG": ("Dégâts", False), "SPELL": ("Puissance des sorts", False),
        "RES_FEU": ("Protection contre le feu", False), "RES_GIVRE": ("Protection contre le givre", False),
        "RES_FOUDRE": ("Protection contre la foudre", False), "RES_POISON": ("Protection contre le poison", False),
        "RES_PROJ": ("Protection contre les projectiles", False), "RES_CHUTE": ("Protection contre les chutes", False)}
GROUPES = {"MALEDICTIONS": "toutes les malédictions", "COMBAT": "tous les effets de combat"}
SLOTS = {"Bijou_Collier_": "Collier", "Bijou_Bague_": "Bague"}


def pct(v):
    return ("%g" % v).replace(".", ",")


def slot_name(b):
    return next(n for p, n in SLOTS.items() if b["id"].startswith(p))


def lignes(b):
    """Lignes de la fiche : (texte, genre) ; genre = stat, prot, resist, special. Meme ordre que BijouCatalog.lines()."""
    out = []
    for k, v in b.get("bonus", {}).items():
        label, points = KIND[k]
        out.append(("+%d %s" % (v, label) if points else "+%s %% %s" % (pct(v), label), "prot" if k.startswith("RES_") else "stat"))
    for k, v in b.get("resist", {}).items():
        nom = GROUPES.get(k) or STATUTS[k].nom
        out.append(("Immunité : %s" % nom if v >= 100 else "%s %% de résister à %s" % (pct(v), nom), "resist"))
    if b.get("duree_mal"):
        out.append(("Malédictions subies : -%s %% de durée" % pct(b["duree_mal"]), "resist"))
    if b.get("duree_combat"):
        out.append(("Effets de combat subis : -%s %% de durée" % pct(b["duree_combat"]), "resist"))
    if b.get("xp"):
        out.append(("+%s %% d'expérience gagnée" % pct(b["xp"]), "special"))
    if b.get("soins"):
        out.append(("+%s %% de régénération de vie" % pct(b["soins"]), "special"))
    if b.get("mana"):
        out.append(("+%s %% de régénération de mana" % pct(b["mana"]), "special"))
    if b.get("cout_runes"):
        out.append(("Runes : -%s %% de mana" % pct(b["cout_runes"]), "special"))
    return out


def check():
    ids = set()
    for b in BIJOUX:
        assert b["id"] not in ids, b["id"]
        ids.add(b["id"])
        assert any(b["id"].startswith(p) for p in SLOTS), b["id"]
        assert 0 <= b["rarete"] < len(RARETE), b["id"]
        for k in b.get("bonus", {}):
            assert k in KIND, (b["id"], k)
        for k, v in b.get("resist", {}).items():
            assert k in STATUTS or k in GROUPES, (b["id"], k)
            assert 0 < v <= 100, (b["id"], k)
        f = b["forme"]
        if isinstance(f, dict):
            assert ("collier" in f) == b["id"].startswith("Bijou_Collier_"), (b["id"], "forme et case")
            assert f.get("collier") in PENDENTIFS or f.get("bague") in CHATONS, (b["id"], f)
        else:
            assert f in FORMES, (b["id"], f)
        assert len(lignes(b)) <= 8, (b["id"], "8 lignes au plus dans la fiche (ApercuTab.IT_LINES)")


# ------------------------------------------------------------------ dessin (repere 0-100, y vers le bas)
FORMES = {}


def forme(fn):
    FORMES[fn.__name__] = fn
    return fn


def chaine(a, col, pat="rings", r=2.4, bas=58):
    """Chaine en U qui descend jusqu'au pendentif."""
    a.L(col, pat, 4, gloss=.8).tube([(14, 8), (18, 30), (32, 48), (50, bas), (68, 48), (82, 30), (86, 8)], r, r)


@forme
def collier_jade(a):
    chaine(a, "#c8ccd6", r=2.2)
    a.L(GOLD, "metal", 4, gloss=1).ell(50, 60, 5)                                  # belere
    jade = "#3fae7a"
    a.L(jade, "facets", 10, glow=lt(jade, .35), gloss=.9).ell(50, 76, 17).ell(50, 76, 5.5, val=0)
    a.L(lt(jade, .45), "none", 3, gloss=1).tube([(38, 70), (44, 64)], 1.6, 1.2)   # reflet
    a.L(GOLD, "metal", 3, gloss=1).ell(30, 44, 2.6).ell(70, 44, 2.6)              # perles d'or


@forme
def collier_croc(a):
    a.L(LEATHER, "grain", 5).tube([(14, 8), (18, 30), (32, 48), (50, 56), (68, 48), (82, 30), (86, 8)], 2.6, 2.6)
    a.L(dk(LEATHER, .3), "weave", 5).ell(50, 58, 7, 5)                            # noeud
    a.L(IVORY, "cracks", 9, gloss=.6).tube([(50, 60), (49, 74), (44, 94)], [7.5, 5.5, 1.2])
    a.L("#b03030", "grain", 3, gloss=.7).ell(36, 51, 3.2).ell(64, 51, 3.2)        # perles de sang
    a.L("#5a606c", "metal", 3, gloss=.9).ell(26, 40, 2.4).ell(74, 40, 2.4)


@forme
def collier_astral(a):
    chaine(a, GOLD, r=2.4, bas=52)
    a.L(GOLD, "metal", 10, gloss=1).ell(50, 72, 20)
    a.L("#141a4a", "void", 6).ell(50, 72, 15)
    star = []
    for i in range(10):
        r = 12 if i % 2 == 0 else 5
        t = -math.pi / 2 + i * math.pi / 5
        star.append((50 + r * math.cos(t), 72 + r * math.sin(t)))
    a.L("#9cc4ff", "glow", 4, glow="#e8f2ff", gloss=1).poly(star)
    t = a.L(lt(GOLD, .3), "none", 3, gloss=1)
    for i in range(6):
        k = i * math.pi / 3 + math.pi / 6
        t.ell(50 + 17.5 * math.cos(k), 72 + 17.5 * math.sin(k), 1.6)
    a.L("#6a9cff", "facets", 3, glow="#cfe0ff", gloss=1).ell(50, 50, 3.6)


def anneau(a, col, pat="metal", ep=8):
    a.L(col, pat, 9, gloss=.95).ell(50, 64, 30, 26).ell(50, 66, 30 - ep, 26 - ep, val=0)


@forme
def bague_braise(a):
    cuivre = "#c0703a"
    anneau(a, cuivre)
    a.L(dk(cuivre, .25), "metal", 4, gloss=.8).poly([(36, 44), (64, 44), (58, 30), (42, 30)])   # chaton
    a.L("#ff6a20", "lava", 10, glow="#ffd070", gloss=.8).ell(50, 28, 13, 12)
    p = a.L(lt(cuivre, .2), "metal", 3, gloss=1)
    for x, y in ((38, 20), (62, 20), (38, 37), (62, 37)):
        p.ell(x, y, 2.6)


@forme
def bague_givre(a):
    argent = "#c8d8e8"
    anneau(a, argent, ep=7)
    a.L(dk(argent, .3), "metal", 4, gloss=.8).poly([(38, 46), (62, 46), (56, 36), (44, 36)])
    a.L("#8fe0ff", "frost", 10, glow="#ffffff", gloss=1).poly([(50, 6), (64, 24), (50, 42), (36, 24)])
    a.L("#ffffff", "none", 2, gloss=1).poly([(50, 10), (55, 22), (50, 26), (45, 22)])
    a.L("#bfeaff", "frost", 3, glow="#ffffff").ell(30, 44, 3).ell(70, 44, 3)


@forme
def bague_chevaliere(a):
    anneau(a, GOLD, ep=9)
    a.L(dk(GOLD, .15), "metal", 10, gloss=1).ell(50, 32, 22, 17)
    a.L(dk(GOLD, .55), "none", 3, gloss=.3).ell(50, 32, 15, 11)                    # creux grave
    c = a.L(lt(GOLD, .25), "metal", 3, gloss=1)                                     # trefle a quatre feuilles
    for dx, dy in ((0, -5), (5, 0), (0, 5), (-5, 0)):
        c.ell(50 + dx, 32 + dy, 4.2)
    a.L("#c0203a", "facets", 3, glow="#ff8090", gloss=1).ell(50, 32, 2.4)


# ------------------------------------------------------------------ formes composees (deuxieme lot)
PENDENTIFS = {}
CHATONS = {}


def pendentif(fn):
    PENDENTIFS[fn.__name__[2:]] = fn
    return fn


def chaton(fn):
    CHATONS[fn.__name__[2:]] = fn
    return fn


def etoile(cx, cy, r0, r1, n, rot=-math.pi / 2):
    return [(cx + (r0 if i % 2 == 0 else r1) * math.cos(rot + i * math.pi / n),
             cy + (r0 if i % 2 == 0 else r1) * math.sin(rot + i * math.pi / n)) for i in range(2 * n)]


@pendentif
def p_coquillage(a, f):
    c2, c3 = f["c2"], f["c3"]
    a.L(c2, "rings", 9, gloss=.7).poly([(50, 60), (68, 72), (64, 88), (50, 92), (36, 88), (32, 72)], smooth=True)
    r = a.L(dk(c3, .2), "none", 3, gloss=.4)
    for x in (40, 46, 54, 60):
        r.tube([(50, 62), (x, 89)], .9, 1.3)
    a.L(lt(c2, .2), "grain", 4).ell(50, 61, 6, 4)
    a.L(c3, "grain", 4, gloss=.6).ell(30, 44, 3).ell(70, 44, 3)


@pendentif
def p_boussole(a, f):
    a.L(f["c2"], "metal", 9, gloss=1).ell(50, 74, 18)
    a.L(f["c3"], "grain", 5).ell(50, 74, 13.5)
    a.L("#c03030", "none", 3, gloss=.6).poly([(50, 62), (53, 74), (47, 74)])
    a.L("#2a2a34", "none", 3, gloss=.6).poly([(50, 86), (53, 74), (47, 74)])
    a.L(f["c2"], "metal", 3, gloss=1).ell(50, 74, 2).ell(50, 55, 4)


@pendentif
def p_ambre(a, f):
    a.L(f["c1"], "metal", 4, gloss=1).ell(50, 58, 4.5)
    a.L(f["c2"], "glow", 12, glow=lt(f["c2"], .4), gloss=1).poly([(50, 60), (64, 78), (58, 92), (42, 92), (36, 78)], smooth=True)
    i = a.L(f["c3"], "none", 3, gloss=.2)                                                   # insecte fige
    i.ell(50, 80, 2.6, 5).tube([(47, 76), (41, 72)], .8, .6).tube([(53, 76), (59, 72)], .8, .6)
    i.tube([(47, 83), (42, 87)], .8, .6).tube([(53, 83), (58, 87)], .8, .6)


@pendentif
def p_plume(a, f):
    a.L(f["c2"], "fur", 8, glow=f["c3"], gloss=.8).poly([(50, 58), (60, 68), (58, 84), (50, 96), (42, 84), (40, 68)], smooth=True)
    a.L(lt(f["c3"], .2), "none", 2, gloss=1).tube([(50, 58), (50, 96)], 1, .6)
    a.L(f["c1"], "grain", 4).ell(50, 57, 4, 3)
    a.L("#c8ccd6", "metal", 3, gloss=1).ell(34, 48, 2.4).ell(66, 48, 2.4)


@pendentif
def p_soleil(a, f):
    a.L(f["c2"], "metal", 8, gloss=.9).poly(etoile(50, 76, 21, 13, 8))
    a.L(dk(f["c2"], .25), "metal", 5, gloss=.8).ell(50, 76, 11)
    a.L(f["c3"], "glow", 4, glow=lt(f["c3"], .4), gloss=1).ell(50, 76, 6)


@pendentif
def p_cristal(a, f):
    a.L(f["c1"], "metal", 5, gloss=1).rect(43, 56, 57, 62)
    a.L(f["c2"], "facets", 10, glow=lt(f["c2"], .45), gloss=1).poly([(50, 58), (62, 68), (62, 86), (50, 98), (38, 86), (38, 68)])
    a.L(f["c3"], "glow", 3, glow="#ffffff", gloss=1).poly([(53, 64), (45, 78), (51, 78), (46, 92), (57, 74), (50, 74)])


@pendentif
def p_larme(a, f):
    halo = a.L(lt(f["c3"], .2), "glow", 4, glow="#ffffff", gloss=1)
    for i in range(12):
        k = i * math.pi / 6
        halo.tube([(50 + 17 * math.cos(k), 77 + 17 * math.sin(k)), (50 + 23 * math.cos(k), 77 + 23 * math.sin(k))], 1.4, .6)
    a.L(f["c1"], "metal", 6, gloss=1).ell(50, 77, 15)
    a.L(f["c2"], "frost", 10, glow="#ffffff", gloss=1).poly([(50, 62), (59, 76), (57, 86), (50, 90), (43, 86), (41, 76)], smooth=True)
    a.L("#ffffff", "none", 2, gloss=1).tube([(47, 72), (45, 80)], 1.4, 1)


@chaton
def c_rond(a, f):
    a.L(dk(f["c1"], .25), "metal", 4, gloss=.8).poly([(38, 44), (62, 44), (58, 34), (42, 34)])
    a.L(f["c2"], "facets", 9, glow=f["c3"], gloss=1).ell(50, 28, 11)


@chaton
def c_ovale(a, f):
    a.L(dk(f["c1"], .25), "metal", 6, gloss=.9).ell(50, 30, 16, 13)
    a.L(f["c2"], "glow", 8, glow=f["c3"], gloss=1).ell(50, 30, 11, 8.5)


@chaton
def c_losange(a, f):
    a.L(dk(f["c1"], .2), "metal", 6, gloss=.9).poly([(50, 10), (70, 30), (50, 50), (30, 30)])
    a.L(f["c2"], "facets", 8, glow=f["c3"], gloss=1).poly([(50, 16), (64, 30), (50, 44), (36, 30)])


@chaton
def c_crocs(a, f):
    a.L(f["c1"], "scales", 9, gloss=.8).ell(50, 30, 18, 12)                                 # tete de serpent
    a.L(f["c2"], "glow", 3, glow=lt(f["c2"], .4), gloss=1).ell(42, 26, 3).ell(58, 26, 3)
    a.L(IVORY, "none", 3, gloss=.8).poly([(43, 38), (46, 38), (44.5, 46)]).poly([(54, 38), (57, 38), (55.5, 46)])


@chaton
def c_griffe(a, f):
    a.L(dk(f["c1"], .2), "grain", 5).ell(50, 42, 12, 6)
    a.L(f["c2"], "cracks", 8, gloss=.6).tube([(44, 42), (46, 26), (56, 10)], [6, 4.5, 1])
    a.L(f["c3"], "none", 3, gloss=.6).ell(40, 44, 2.4).ell(60, 44, 2.4)


@chaton
def c_lion(a, f):
    a.L(f["c2"], "fur", 8, gloss=.8).poly(etoile(50, 28, 22, 15, 10))                      # criniere
    a.L(f["c1"], "metal", 8, gloss=1).ell(50, 29, 12)
    v = a.L(dk(f["c1"], .55), "none", 3, gloss=.3)
    v.ell(45, 26, 1.8).ell(55, 26, 1.8).poly([(47, 32), (53, 32), (50, 36)])
    a.L(f["c3"], "glow", 3, glow="#ffffff", gloss=1).ell(50, 8, 2.4)


@chaton
def c_eternite(a, f):
    g = ["#ff4f6e", "#ffd54a", "#4fd67a", "#4fa3ff", "#b36bff", "#ffffff", "#ff8c3a"]
    for i in range(7):
        k = math.pi + (i + .5) * math.pi / 7
        a.L(g[i], "facets", 4, glow="#ffffff", gloss=1).ell(50 + 26 * math.cos(k), 64 + 22 * math.sin(k), 4.2)


# ------------------------------------------------------------------ formes du troisieme lot (2026-12-14, ~100 bijoux)
@pendentif
def p_croissant(a, f):
    a.L(f["c2"], "metal", 8, glow=lt(f["c2"], .3), gloss=1).ell(50, 76, 18).ell(57, 71, 15, val=0)
    a.L(f["c3"], "glow", 3, glow="#ffffff", gloss=1).poly(etoile(58, 78, 4.5, 1.8, 4))


@pendentif
def p_crane(a, f):
    a.L(f["c2"], "cracks", 9, gloss=.6).blob([(50, 60), (64, 66), (64, 80), (58, 84), (58, 92), (42, 92), (42, 84), (36, 80), (36, 66)])
    e = a.L(f["c3"], "glow", 3, glow=lt(f["c3"], .4), gloss=1)
    e.ell(44, 75, 4).ell(56, 75, 4)
    a.L(dk(f["c2"], .6), "none", 2).poly([(50, 80), (48, 85), (52, 85)])


@pendentif
def p_coeur(a, f):
    a.L(f["c1"], "metal", 7, gloss=1).poly([(50, 68), (40, 58), (30, 66), (32, 78), (50, 96), (68, 78), (70, 66), (60, 58)], smooth=True)
    a.L(f["c2"], "facets", 8, glow=f["c3"], gloss=1).poly([(50, 72), (42, 64), (36, 69), (38, 78), (50, 90), (62, 78), (64, 69), (58, 64)], smooth=True)


@pendentif
def p_oeil(a, f):
    a.L(f["c1"], "metal", 7, gloss=1).poly([(28, 76), (40, 64), (60, 64), (72, 76), (60, 88), (40, 88)], smooth=True)
    a.L("#f0ece0", "none", 4, gloss=.6).ell(50, 76, 15, 8)
    a.L(f["c2"], "glow", 5, glow=f["c3"], gloss=1).ell(50, 76, 7)
    a.L("#101018", "none", 2).ell(50, 76, 2.6, 5)


@pendentif
def p_clef(a, f):
    k = a.L(f["c2"], "metal", 7, gloss=1)
    k.ell(50, 66, 9).tube([(50, 72), (50, 96)], 2.6, 2.6).rect(50, 86, 58, 90).rect(50, 92, 56, 96)
    k.ell(50, 66, 4.5, val=0)
    a.L(f["c3"], "facets", 3, glow="#ffffff", gloss=1).ell(50, 66, 3)


@pendentif
def p_fleur(a, f):
    pe = a.L(f["c2"], "grain", 7, glow=lt(f["c2"], .3), gloss=.8)
    for i in range(5):
        k = -math.pi / 2 + i * 2 * math.pi / 5
        pe.ell(50 + 10 * math.cos(k), 76 + 10 * math.sin(k), 8, 6, rot=math.degrees(k))
    a.L(f["c3"], "spots", 4, gloss=.9).ell(50, 76, 5.5)


@pendentif
def p_flamme(a, f):
    a.L(f["c1"], "metal", 5, gloss=1).ell(50, 92, 10, 4)
    a.L(f["c2"], "lava", 10, glow=f["c3"], gloss=.8).poly([(50, 58), (60, 72), (62, 84), (54, 92), (46, 92), (38, 84), (42, 72), (47, 78)], smooth=True)
    a.L(f["c3"], "glow", 3, glow="#ffffff", gloss=1).poly([(50, 72), (55, 82), (50, 90), (45, 82)], smooth=True)


@pendentif
def p_rune(a, f):
    a.L(f["c2"], "cracks", 9, gloss=.5).poly([(38, 60), (62, 62), (64, 92), (36, 94)])
    g = a.L(f["c3"], "glow", 2, glow=lt(f["c3"], .4), gloss=1)
    g.tube([(50, 66), (50, 88)], 1.4, 1.4).tube([(50, 70), (58, 76)], 1.2, 1.2).tube([(50, 80), (42, 86)], 1.2, 1.2)


@pendentif
def p_perle(a, f):
    a.L(f["c1"], "metal", 4, gloss=1).ell(50, 60, 4)
    p = a.L(f["c2"], "none", 8, glow=f["c3"], gloss=1)
    p.ell(50, 74, 9).ell(38, 66, 5).ell(62, 66, 5)
    a.L("#ffffff", "none", 2, gloss=1).ell(47, 71, 2.4)


@pendentif
def p_pierre(a, f):
    a.L(f["c1"], "metal", 8, gloss=1).ell(50, 76, 16, 19)
    a.L(f["c2"], "facets", 9, glow=f["c3"], gloss=1).ell(50, 76, 11, 14)
    a.L(lt(f["c1"], .3), "none", 3, gloss=1).ell(50, 56, 3).ell(50, 96, 2.4)


@chaton
def c_double(a, f):
    a.L(dk(f["c1"], .25), "metal", 5, gloss=.9).ell(50, 36, 20, 9)
    a.L(f["c2"], "facets", 7, glow=f["c3"], gloss=1).ell(41, 30, 8)
    a.L(f["c3"], "facets", 7, glow="#ffffff", gloss=1).ell(59, 30, 8)


@chaton
def c_couronne(a, f):
    a.L(f["c1"], "metal", 7, gloss=1).poly([(32, 44), (32, 22), (41, 32), (50, 14), (59, 32), (68, 22), (68, 44)])
    g = a.L(f["c2"], "facets", 3, glow=f["c3"], gloss=1)
    g.ell(50, 36, 4).ell(38, 38, 2.6).ell(62, 38, 2.6)


@chaton
def c_crane(a, f):
    a.L(f["c2"], "cracks", 8, gloss=.6).blob([(50, 12), (64, 18), (64, 32), (58, 36), (58, 44), (42, 44), (42, 36), (36, 32), (36, 18)])
    a.L(f["c3"], "glow", 3, glow=lt(f["c3"], .4), gloss=1).ell(44, 26, 3.6).ell(56, 26, 3.6)


@chaton
def c_fleur(a, f):
    pe = a.L(f["c2"], "grain", 6, glow=lt(f["c2"], .3), gloss=.8)
    for i in range(6):
        k = i * math.pi / 3
        pe.ell(50 + 9 * math.cos(k), 28 + 9 * math.sin(k), 7, 5, rot=math.degrees(k))
    a.L(f["c3"], "spots", 4, gloss=.9).ell(50, 28, 5)


@chaton
def c_etoile(a, f):
    a.L(dk(f["c1"], .2), "metal", 5, gloss=.9).ell(50, 30, 15)
    a.L(f["c2"], "glow", 5, glow=f["c3"], gloss=1).poly(etoile(50, 30, 13, 5.5, 5))


@chaton
def c_croissant(a, f):
    a.L(f["c2"], "metal", 7, glow=lt(f["c2"], .3), gloss=1).ell(50, 28, 15).ell(57, 23, 13, val=0)
    a.L(f["c3"], "glow", 3, glow="#ffffff", gloss=1).ell(54, 32, 2.6)


@chaton
def c_tresse(a, f):
    t = a.L(f["c2"], "rings", 4, gloss=.9)
    for i in range(9):
        k = math.pi + (i + .5) * math.pi / 9
        t.ell(50 + 26 * math.cos(k), 64 + 22 * math.sin(k), 3.2)
    a.L(f["c3"], "glow", 3, glow="#ffffff", gloss=1).ell(50, 41, 4)


@chaton
def c_perle(a, f):
    a.L(dk(f["c1"], .2), "metal", 4, gloss=.9).poly([(40, 44), (60, 44), (56, 36), (44, 36)])
    a.L(f["c2"], "none", 9, glow=f["c3"], gloss=1).ell(50, 26, 12)
    a.L("#ffffff", "none", 2, gloss=1).ell(46, 22, 3)


@chaton
def c_flamme(a, f):
    a.L(dk(f["c1"], .2), "metal", 4, gloss=.9).ell(50, 42, 12, 5)
    a.L(f["c2"], "lava", 9, glow=f["c3"], gloss=.8).poly([(50, 6), (60, 22), (60, 34), (50, 42), (40, 34), (40, 22), (46, 26)], smooth=True)


@chaton
def c_triple(a, f):
    a.L(dk(f["c1"], .2), "metal", 5, gloss=.9).ell(50, 36, 24, 9)
    g = a.L(f["c2"], "facets", 6, glow=f["c3"], gloss=1)
    g.ell(36, 32, 6).ell(64, 32, 6)
    a.L(f["c3"], "facets", 7, glow="#ffffff", gloss=1).ell(50, 26, 8)


def compose(a, f):
    if "collier" in f:
        if f.get("chaine") == "cordon":
            a.L(f["c1"], "grain", 5).tube([(14, 8), (18, 30), (32, 48), (50, 56), (68, 48), (82, 30), (86, 8)], 2.4, 2.4)
        else:
            chaine(a, f["c1"], r=2.2, bas=56)
        PENDENTIFS[f["collier"]](a, f)
    else:
        anneau(a, f["c1"], ep=7 if f["bague"] != "eternite" else 9)
        CHATONS[f["bague"]](a, f)


def draw(b):
    seed = zlib.crc32(b["id"].encode())
    a = sprites.Art(seed, spin=6, zoom=(0.98, 1.02), flip=False)
    if isinstance(b["forme"], dict):
        compose(a, b["forme"])
    else:
        FORMES[b["forme"]](a)
    return sprites.render(a, "#120c18")


# ------------------------------------------------------------------ ecriture
def item_json(b):
    ls = lignes(b)
    desc = "%s · %s\n%s\n\n%s\n(effets actifs dans la case %s du menu Système)" % (
        slot_name(b), RARETE[b["rarete"]], "\n".join(t for t, _ in ls), b["texte"],
        "du collier" if slot_name(b) == "Collier" else "d'une bague")
    path = "Items/Bijoux/%s" % b["id"]
    return {"TranslationProperties": {"Name": b["nom"], "Description": desc},
            "Icon": "Icons/ItemsGenerated/%s.png" % b["id"],
            "Quality": QUALITE[b["rarete"]], "ItemLevel": NIVEAU[b["rarete"]], "MaxStack": 1,
            "Categories": ["Eldanior_System.Bijoux"],
            "Model": path + ".blockymodel", "Texture": path + ".png", "PlayerAnimationsId": "Item",
            "IconProperties": {"Scale": 0.9, "Rotation": [0, 0, 0], "Translation": [0, -13]},
            "ItemEntity": {"ParticleSystemId": None}, "Scale": 1.0, "DropOnDeath": True}


def catalogue_json():
    out = []
    for b in BIJOUX:
        bonus = ",".join("%s:%s" % (k, ("%d" % v) if KIND[k][1] else ("%g" % v)) for k, v in b.get("bonus", {}).items())
        out.append({"id": b["id"], "nom": b["nom"], "rarete": b["rarete"], "texte": b["texte"], "bonus": bonus,
                    "resist": b.get("resist", {}), "dureeMal": b.get("duree_mal", 0), "dureeCombat": b.get("duree_combat", 0),
                    "xp": b.get("xp", 0), "soins": b.get("soins", 0), "mana": b.get("mana", 0),
                    "coutRunes": b.get("cout_runes", 0),
                    "lignes": [{"t": t, "g": g} for t, g in lignes(b)]})
    return {"_genere_par": "scripts/bijoux/gen_bijoux.py (ne pas editer)", "bijoux": out}


def doc():
    s = ["# Bijoux", "",
         "Généré par `scripts/bijoux/gen_bijoux.py` depuis `scripts/bijoux/conception.py` (ne pas éditer).", "",
         "Cases du menu Système (Aperçu) : 1 collier (`Bijou_Collier_*`), 2 bagues (`Bijou_Bague_*`). Les effets comptent tant que",
         "le bijou est dans sa case ; la même bague portée deux fois ne compte qu'une fois. Les chances de résistance de plusieurs",
         "bijoux se combinent (1 − (1 − a)(1 − b)) ; la baisse de durée est plafonnée à 60 %. Les stats et protections s'ajoutent",
         "à celles de l'équipement fabriqué (mêmes plafonds).", ""]
    for nom in ("Collier", "Bague"):
        s += ["## %ss" % nom, "", "| Id | Nom | Rareté | Effets |", "|---|---|---|---|"]
        for b in BIJOUX:
            if slot_name(b) == nom:
                s.append("| `%s` | %s | %s | %s |" % (b["id"], b["nom"], RARETE[b["rarete"]], " ; ".join(t for t, _ in lignes(b))))
        s.append("")
    return "\n".join(s)


def sheet(folder):
    os.makedirs(folder, exist_ok=True)
    cell, cols = 136, 7
    rows = -(-len(BIJOUX) // cols)
    W, H = cell * cols, (cell + 72) * rows
    px = [[[46, 42, 50, 255] for _ in range(W)] for _ in range(H)]

    def blit(img, ox, oy, scale):
        n = len(img)
        for y in range(n * scale):
            for x in range(n * scale):
                c = img[y // scale][x // scale]
                if c[3]:
                    t = c[3] / 255
                    d = px[oy + y][ox + x]
                    px[oy + y][ox + x] = [d[k] + (c[k] - d[k]) * t for k in range(3)] + [255]

    for i, b in enumerate(BIJOUX):
        ic, sp = draw(b)
        x, y = (i % cols) * cell, (i // cols) * (cell + 72)
        blit(ic, x + 4, y + 4, 2)
        blit(ic, x + 4, y + cell + 4, 1)
        blit(sp, x + 72, y + cell + 4, 2)
    path = os.path.join(folder, "bijoux.png")
    png.write(path, W, H, px)
    print(path)


def write_all():
    check()
    srv = os.path.join(RES, "Server", "Item", "Items", "Bijoux")
    com = os.path.join(RES, "Common", "Items", "Bijoux")
    icons = os.path.join(RES, "Common", "Icons", "ItemsGenerated")
    for d in (srv, com, icons):
        os.makedirs(d, exist_ok=True)
    for b in BIJOUX:
        ic, sp = draw(b)
        png.write(os.path.join(icons, b["id"] + ".png"), 64, 64, ic)
        mdl, tex = gen_butin.model(sp)
        png.write(os.path.join(com, b["id"] + ".png"), 64, 32, tex)
        json.dump(mdl, open(os.path.join(com, b["id"] + ".blockymodel"), "w"), separators=(",", ":"))
        json.dump(item_json(b), open(os.path.join(srv, b["id"] + ".json"), "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    json.dump(catalogue_json(), open(os.path.join(RES, "eldanior", "bijoux.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    open(os.path.join(ROOT, "docs", "bijoux.md"), "w", encoding="utf-8").write(doc() + "\n")
    print("bijoux", len(BIJOUX))


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "sheet":
        check()
        sheet(sys.argv[2])
    elif len(sys.argv) > 1 and sys.argv[1] == "all":
        write_all()
    else:
        print(__doc__)
