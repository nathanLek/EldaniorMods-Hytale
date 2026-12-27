"""Kitsune : monture renard a neuf queues, en 8 coloris.

2026-12-13 : premiere version (captures d'une boutique de MMO, « Kitsune, Epic Mount, 8 colours, Gold is Legendary »).
2026-12-26, v3 : « je veux des queues de loup-garou animees et pas fixes, et ameliore nettement les details et la nettete ».
  - neuf queues du LOUP-GAROU du jeu (Undead/Werewolf : os fin, gros manchon, deux plans croises en meches), avec sa peinture
    reprise en blanc a pointe de couleur ; le manchon est coupe en deux pour onduler. Chaque queue a 4 os a elle, animes
    dans des copies des animations du renard (kitsune_anim.py) : elles ondulent chacune a son rythme ;
  - corps a 2 px par unite, yeux, marques et harnais a 3 ou 4 px ; fourrure peinte meche par meche (kitsune_pelage.py) ;
  - ombrage « flat » comme les betes du jeu (lumiere peinte) ;
  - tete refaite (museau en deux pieces, truffe, joues, sourcils, yeux en amande, moustaches, oreilles a touffe), criniere en
    deux couches, orteils et griffes, manchettes et plumets aux pattes ;
  - selle brodee (eventail aux neuf queues, vagues), franges, shimenawa a papiers shide, grelot rond.
Le cote droit est le miroir du gauche (etirement x = -1) et partage sa texture.

Sorties (src/main/resources) :
  Common/NPC/Eldanior/Montures/Kitsune/Kitsune.blockymodel      un seul modele
  Common/NPC/Eldanior/Montures/Kitsune/Kitsune_<Cle>.png        une texture par coloris (meme rangement)
  Common/NPC/Eldanior/Montures/Animations/Kitsune/*.blockyanim  animations du renard + queues (Blockbench les charge seul)
  Server/Models/Eldanior/Montures/Eldanior_Kitsune_<Cle>.json   apparence (Parent Fox, echelle de monture)
  Server/NPC/Roles/Eldanior/Montures/Eldanior_Kitsune_<Cle>.json  role montable (celui du cheval apprivoise : F = monter)
  Server/Particles/Montures/Kitsune/*                           feux de renard, par coloris (kitsune_feu.py)
  + nom dans Server/Languages/en-US/server.lang

Les portraits de la boutique (Eldanior_Visage_Eldanior_Kitsune_<Cle>) viennent de scripts/observateur/gen_visages.py, a
relancer apres celui-ci. Catalogue : gui/tabs/BoutiqueTab.CATALOG (« Kitsune », Montures).

Usage : python3 scripts/montures/gen_kitsune.py [--essai DOSSIER [Cle]]
  --essai : n'ecrit rien dans le mod ; DOSSIER/Kitsune (modele + un coloris) et DOSSIER/Animations, a ouvrir dans Blockbench.
"""
import copy
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "..", "ateliers"))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import blocky_kit as K  # noqa: E402
import kitsune_anim as A  # noqa: E402
import kitsune_feu as E  # noqa: E402
import kitsune_pelage as F  # noqa: E402
import png  # noqa: E402

RES = os.path.join(ROOT, "src", "main", "resources")
MODEL_DIR = "NPC/Eldanior/Montures/Kitsune"
ANIM_DIR = "NPC/Eldanior/Montures/Animations/Kitsune"
SCALE = 1.9                       # pattes allongees : a 1,9 le dos arrive a hauteur de cheval
SEAT = (0, 15.2, 5)               # noeud Mount-Attachment, repere du bassin : dessus du coussin de la selle
LEG_UPPER, LEG_LOWER = 1.2, 1.4   # allongement des cuisses / bras et des jarrets / avant-bras
TEX_W = 512

LEGENDAIRE = "Or"                 # le coloris legendaire (pelage dore), comme dans la boutique
# Coloris : cle, nom, marques (claires), marques (sombres), ancien feu follet (inutilise depuis kitsune_feu).
COLORIS = [
    ("Vermillon", "Vermillon", (216, 40, 40), (118, 16, 28), "#ff4a3a"),
    ("Or", "Or", (226, 138, 20), (128, 62, 10), "#ffd24a"),
    ("Ambre", "Ambre", (236, 116, 30), (138, 54, 14), "#ff9a3a"),
    ("Sakura", "Sakura", (232, 88, 168), (126, 30, 92), "#ff7ad0"),
    ("Amethyste", "Améthyste", (138, 72, 216), (64, 26, 118), "#b07aff"),
    ("Azur", "Azur", (46, 104, 226), (18, 40, 128), "#4a8aff"),
    ("Jade", "Jade", (30, 180, 186), (10, 88, 102), "#4af0e6"),
    ("Emeraude", "Émeraude", (44, 166, 80), (14, 84, 42), "#5aff8a"),
]

X, Y, Z = (1, 0, 0), (0, 1, 0), (0, 0, 1)
FACES = ("front", "back", "left", "right", "top", "bottom")
SIDES = ("front", "back", "left", "right")


def frac(x):
    return x - math.floor(x)


def tri(x):
    """Onde triangle dans [-1, 1], periode 2."""
    f = x % 2.0
    return 2 * f - 1 if f < 1 else 3 - 2 * f


def rot(*steps):
    """Compose des rotations (axe, degres), de la premiere (repere du parent) a la derniere (repere local)."""
    q = K.ID_Q
    for axis, deg in steps:
        q = K.qmul(q, K.q_axis(axis, deg))
    return q


def find(nodes, name):
    for n in nodes:
        if n["name"] == name:
            return n
        r = find(n.get("children", []), name)
        if r:
            return r
    return None


# ---------------------------------------------------------------------------------------------------------------------
# Noeuds. dims = dimensions reelles (unites) ; d = pixels par unite ; mat = peinture d'une face (voir « Peintures ») ;
# share = cle de texture commune (les neuf queues utilisent les memes images).
# ---------------------------------------------------------------------------------------------------------------------
def shape_box(dims, mat, d=2, faces=FACES, double=False, mode="flat", offset=(0, 0, 0)):
    px = [max(1, int(round(s * d))) for s in dims]
    return {"type": "box", "offset": K.vec(offset), "stretch": {a: round(dims[i] / float(px[i]), 6) for i, a in enumerate("xyz")},
            "settings": {"size": {"x": px[0], "y": px[1], "z": px[2]}}, "textureLayout": {f: {} for f in faces},
            "unwrapMode": "custom", "visible": True, "doubleSided": double, "shadingMode": mode}


def box(name, pos, dims, mat, q=K.ID_Q, offset=(0, 0, 0), children=(), faces=FACES, double=False, d=2, mode="flat", share=None):
    n = {"name": name, "position": K.vec(pos), "orientation": K.rq(q),
         "shape": shape_box(dims, mat, d, faces, double, mode, offset), "children": list(children), "_mat": mat}
    if share:
        n["_share"] = share
    return n


def quad(name, pos, dims, mat, q=K.ID_Q, offset=(0, 0, 0), children=(), d=2, mode="flat", share=None):
    """Plan double face, normale +Z."""
    px = [max(1, int(round(s * d))) for s in dims]
    n = {"name": name, "position": K.vec(pos), "orientation": K.rq(q),
         "shape": {"type": "quad", "offset": K.vec(offset),
                   "stretch": {"x": round(dims[0] / float(px[0]), 6), "y": round(dims[1] / float(px[1]), 6), "z": 1},
                   "settings": {"size": {"x": px[0], "y": px[1]}, "normal": "+Z"}, "textureLayout": {"front": {}},
                   "unwrapMode": "custom", "visible": True, "doubleSided": True, "shadingMode": mode},
         "children": list(children), "_mat": mat}
    if share:
        n["_share"] = share
    return n


def group(name, pos, children=(), q=K.ID_Q):
    return {"name": name, "position": K.vec(pos), "orientation": K.rq(q),
            "shape": {"type": "none", "offset": K.vec((0, 0, 0)), "stretch": {"x": 1, "y": 1, "z": 1}, "settings": {},
                      "textureLayout": {}, "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "flat"},
            "children": list(children)}


def resculpt(node, dims, mat, d=2, offset=None, faces=FACES, double=False, mode="flat"):
    """Remplace la forme d'un os du renard en gardant son pivot, son sens de miroir et (par defaut) son decalage."""
    o = node["shape"]["offset"]
    node["shape"] = shape_box(dims, mat, d, faces, double, mode, offset if offset else (o["x"], o["y"], o["z"]))
    node["_mat"] = mat


def requad(node, dims, mat, d=2, offset=(0, 0, 0), mode="flat"):
    node["shape"] = quad("", (0, 0, 0), dims, mat, offset=offset, d=d, mode=mode)["shape"]
    node["_mat"] = mat


def mirror_name(name):
    if name.startswith("L-"):
        return "R-" + name[2:]
    return name[:-2] + "_D" if name.endswith("_G") else name.replace("_G_", "_D_")


def mirrored(node):
    """Copie en miroir (gauche -> droite) : etirement x oppose, texture partagee avec l'original."""
    n = {k: v for k, v in node.items() if k != "children"}
    n = copy.copy(n)
    n["name"] = mirror_name(node["name"])
    n["position"] = dict(node["position"], x=-node["position"]["x"])
    q = node["orientation"]
    n["orientation"] = {"x": q["x"], "y": -q["y"], "z": -q["z"], "w": q["w"]}
    s = copy.deepcopy(node["shape"])
    s["offset"]["x"] = -s["offset"]["x"]
    s["stretch"]["x"] = -s["stretch"]["x"]
    n["shape"] = s
    n["_twin"] = node
    n["children"] = [mirrored(c) for c in node["children"]]
    return n


# ---------------------------------------------------------------------------------------------------------------------
# Peintures. Une peinture recoit une face (Face) et rend une image de cellules h x w (voir kitsune_pelage).
# ---------------------------------------------------------------------------------------------------------------------
class Face:
    def __init__(self, node, key, vs, w, h, R):
        self.node, self.key, self.vs, self.w, self.h, self.R = node, key, vs, int(w), int(h), R
        self.U = [vs[1][m] - vs[0][m] for m in range(3)]
        self.V = [vs[3][m] - vs[0][m] for m in range(3)]
        self.uw = math.sqrt(sum(c * c for c in self.U))              # taille reelle de la face (unites)
        self.uh = math.sqrt(sum(c * c for c in self.V))
        n = (self.U[2] * self.V[1] - self.U[1] * self.V[2], self.U[0] * self.V[2] - self.U[2] * self.V[0],
             self.U[1] * self.V[0] - self.U[0] * self.V[1])
        ln = math.sqrt(sum(c * c for c in n)) or 1
        self.n = tuple(c / ln for c in n)
        self.d = self.w / self.uw
        self.seed = sum(ord(c) * (i + 3) for i, c in enumerate(node["name"] + key))

    def P(self, x, y):
        a, b = x / self.w, y / self.h
        return tuple(self.vs[0][m] + a * self.U[m] + b * self.V[m] for m in range(3))

    def flow(self, world, fallback=(0, 1)):
        fx = sum(world[m] * self.U[m] for m in range(3)) / self.uw
        fy = sum(world[m] * self.V[m] for m in range(3)) / self.uh
        return (fx, fy) if math.hypot(fx, fy) > 0.3 else fallback

    def light(self):
        """Lumiere peinte : dessus clair, dessous sombre."""
        return 0.08 * self.n[1] if self.n[1] > 0 else 0.26 * self.n[1]

    def each(self, fn):
        """Dessin net : fn(x, y) en unites depuis le centre de la face (y vers le haut)."""
        img = F.blank(self.w, self.h)
        for j in range(self.h):
            for i in range(self.w):
                img[j][i] = fn((i + 0.5) / self.w * self.uw - self.uw / 2, self.uh / 2 - (j + 0.5) / self.h * self.uh)
        return img


def fur_mat(color, flow, length=7.5, width=4.4, fallback=(0, 1)):
    """Pelage plein. color(P, face) -> (rampe, ton) ; flow = sens du poil (monde) ; tailles en unites."""
    def fn(f):
        img = F.blank(f.w, f.h)
        lit = f.light()

        def col(x, y):
            r, t = color(f.P(x, y), f)
            return r, t + lit
        F.fur(img, f.flow(flow, fallback), col, length * f.d, width * f.d, f.seed)
        return img
    return fn


def tuft_mat(color, flow=(0, 1), width=3.0, root=0.42, env=None, solid=0.0):
    """Touffe decoupee, sens du poil en pixels de la face ; color(t, P, face), t = 0 racine, 1 pointe."""
    def fn(f):
        n = math.hypot(*flow)
        dx, dy = flow[0] / n, flow[1] / n
        ext = [x * dx + y * dy for x in (0, f.w) for y in (0, f.h)]
        a0, a1 = min(ext), max(ext)
        return F.tuft(f.w, f.h, flow, lambda x, y: color((x * dx + y * dy - a0) / (a1 - a0), f.P(x, y), f), width * f.d, f.seed,
                      root, env, solid)
    return fn


def tipped(ramp="W", tip="A", at=0.62, tone=0.66, tone_tip=0.62):
    def fn(t, P, f):
        return (ramp, tone + 0.12 * t) if t < at else (tip, tone_tip + 0.1 * (t - at))
    return fn


PEAK = lambda b: 0.25 + 0.75 * math.sin(math.pi * max(0.0, min(1.0, b))) ** 1.4  # noqa: E731
ARCH = lambda b: 0.55 + 0.45 * math.sin(math.pi * max(0.0, min(1.0, b)))  # noqa: E731


# --- corps -------------------------------------------------------------------------------------------------------------
def col_body(P, f):
    """Robe de renard : manteau de couleur sur le dos qui se fond en meches dans les flancs blancs, ventre dans l'ombre."""
    x, y, z = P
    v = (y - f.R.belly) / (f.R.back - f.R.belly)
    if f.n[1] < -0.5:
        return "W", 0.55
    edge = 0.74 + 0.13 * (F.h01(round(x), round(y / 2), round(z)) - 0.5) + 0.07 * math.sin(z / 5.0)
    if v > edge:
        return "A", 0.36 + 0.9 * (v - edge) + (0.12 if v > 0.97 and abs(x) > 4 else 0)
    if v > edge - 0.10:
        return "W", 0.42                                                           # ombre sous le manteau
    return "W", 0.44 + 0.34 * v


def col_leg(P, f):
    """Pattes blanches, puis chaussette qui fonce vers la griffe."""
    x, y, z = P
    hi, lo = f.R.leg * 0.56, f.R.leg * 0.20
    if y < lo:
        return "D", 0.62
    if y < hi:
        t = (hi - y) / (hi - lo)
        return ("A", 0.66 - 0.36 * t) if t < 0.8 else ("D", 0.8)
    return "W", 0.50 + 0.16 * min(1.0, (y - hi) / 20.0) - 0.10 * max(0.0, min(1.0, (y - f.R.leg) / 14.0))


def col_paw(P, f):
    return "D", 0.72


def mat_toe(f):
    img = fur_mat(lambda P, g: ("D", 0.8), (0, -1, 0.3), 4.4, 3.0)(f)
    return img


def mat_claw(f):
    return f.each(lambda x, y: ("K", 0.86 + 0.14 * (y / max(0.1, f.uh)) + (0.1 if f.key == "top" else -0.12)))


def mat_teeth(f):
    return f.each(lambda x, y: ("R", 0.9 if frac(x / 1.6) > 0.18 else 0.35))


# --- tete --------------------------------------------------------------------------------------------------------------
def head_xyz(P, f):
    c, q = f.R.head
    qi = {"x": -q["x"], "y": -q["y"], "z": -q["z"], "w": q["w"]}
    l = K.qrot(qi, tuple(P[m] - c[m] for m in range(3)))
    return tuple((l[m] - f.R.head_off[m]) / HEAD_SCALE for m in range(3))


def col_head(P, f):
    """Tete blanche : capuche de couleur entre les oreilles qui descend en pointe sur le front."""
    x, y, z = head_xyz(P, f)
    ax = abs(x)
    if f.key == "top" and ax < 6.5 - 0.42 * (z + 11) and z < 6:
        return "A", 0.6
    if f.key == "back":
        return ("A", 0.55) if y > 1 + ax * 0.4 else ("W", 0.55)
    if f.key in ("left", "right") and z < -1 and abs(frac((y + 0.5 * z) / 7.0) - 0.5) < 0.16:
        return "A", 0.58
    shade = 0.62 + 0.018 * y - (0.10 if f.key == "front" and 2.5 < ax < 9.5 and -4 < y < 4 else 0)   # orbites
    return "W", shade - (0.10 if f.key in ("left", "right") and y < -3 else 0)


def col_muzzle(P, f):
    x, y, z = head_xyz(P, f)
    return ("W", 0.74) if f.key == "top" else ("W", 0.60 - (0.05 * max(0.0, -y - 4)))


def mat_nose_tip(f):
    def fn(x, y):
        if f.key == "front":
            if 0.55 < abs(x) < 1.35 and -0.7 < y < 0.35:
                return "K", 0.0                                                    # narines
            if abs(x) < 0.2 and y < 0:
                return "K", 0.15
        if f.key == "top" or y > f.uh / 2 - 0.55:
            return "K", 0.95 if abs(x + 0.5) < 0.7 else 0.66                       # reflet humide
        return "K", 0.42
    return f.each(fn)


def mat_lips(f):
    """Machoire : poils blancs et trait de levre sombre au bord haut."""
    img = fur_mat(lambda P, g: ("W", 0.62), (0, -0.2, -1), 3.6, 2.2)(f)
    if f.key in SIDES:
        for i in range(f.w):
            img[0][i] = ("K", 0.45)
    return img


def eye_shape(x, y):
    """Amande : 1 au centre, 0 au bord (x vers l'exterieur, coin externe releve)."""
    u = (x + 4.0) / 8.0
    if not 0 <= u <= 1:
        return -1
    axis = -1.0 + 1.6 * u * u
    top, bot = 2.5 * math.sin(math.pi * u ** 0.8) ** 0.75, 1.9 * math.sin(math.pi * u ** 1.1) ** 0.9
    d = y - axis
    return 1 - (d / top if d > 0 else -d / bot) if min(top, bot) > 0.05 else -1


def mat_eye(f):
    """Oeil en amande (4 px par unite) : contour noir en virgule, iris d'ambre, pupille fendue, deux eclats."""
    flick = F.bezier((2.6, 0.7), (4.2, 1.2), (5.2, 2.9))
    tear = F.bezier((-3.2, -0.9), (-4.3, -1.5), (-5.0, -2.6))

    def fn(x, y):
        e = eye_shape(x, y)
        if e > 0.26 or (e > 0.12 and y < 0):
            ix, iy = x - 0.1, y + 0.15
            r = math.hypot(ix, iy * 0.95)
            if math.hypot(x + 0.95, y - 0.95) < 0.55 or math.hypot(x - 0.95, y + 0.75) < 0.28:
                return 255, 255, 255
            if abs(ix) < 0.62 * math.sqrt(max(0.0, 1 - (iy / 2.1) ** 2)):
                return "K", 0.05
            if r < 2.35:
                ray = 0.08 * math.sin(math.atan2(iy, ix) * 13)
                return "I", 0.86 - 0.32 * r / 2.35 - (0.28 if iy > 0.7 else 0) + ray
            return "R", 0.55 if y > 0.4 else 0.85
        if e > -0.22:
            return "K", 0.12
        if F.in_stroke(x, y, flick, 0.75, 0.5, 0.16) < 1 or F.in_stroke(x, y, tear, 0.5, 0.35, 0.12) < 1:
            return "K", 0.12
        return None
    return f.each(fn)


def mat_eyelid(f):
    """Paupiere : a l'arret, un trait de cils ; fermee (animation), un voile de poil a l'arc sombre."""
    def fn(x, y):
        y *= 7.0 / f.uh                                                            # forme ecrasee au repos : hauteur reelle 7
        e = eye_shape(x, y)
        if e < -0.25:
            return None
        if e < 0.2 and y < 0.6:
            return "K", 0.15
        return ("A", 0.55) if y > 0.9 else ("W", 0.6)
    return f.each(fn)


def mat_makeup(f):
    """Fard : trait de couleur sous l'oeil qui remonte vers la tempe, virgule au-dessus du sourcil (3 px par unite)."""
    under = F.bezier((-5.6, -2.6), (0.6, -5.2), (7.2, 3.4))
    flame = F.bezier((1.0, 4.4), (4.6, 4.4), (6.6, 6.6))
    dot = F.bezier((3.4, -4.5), (5.2, -3.6), (6.4, -1.6))

    def fn(x, y):
        a, b, c = F.in_stroke(x, y, under, 0.25, 1.15, 0.2), F.in_stroke(x, y, flame, 0.2, 0.8, 0.15), F.in_stroke(x, y, dot, 0.15, 0.55, 0.1)
        m = min(a, b, c)
        if m < 0.7:
            return "A", 0.66
        return ("A", 0.34) if m < 1 else None
    return f.each(fn)


def mat_emblem(f):
    """Flamme du front a trois langues (4 px par unite)."""
    tongues = [(F.bezier((0, -4.4), (-1.0, 0.2), (0.3, 5.2)), 1.0, 1.35, 0.1),
               (F.bezier((-0.4, -3.6), (-3.2, -1.6), (-2.7, 2.6)), 0.6, 0.85, 0.1),
               (F.bezier((0.4, -3.6), (3.2, -1.6), (2.7, 2.6)), 0.6, 0.85, 0.1)]

    def fn(x, y):
        m = min(F.in_stroke(x, y, p, a, b, c) for p, a, b, c in tongues)
        if m >= 1:
            return None
        if F.in_stroke(x, y, tongues[0][0][:18], 0.35, 0.5, 0.08) < 1:
            return "A", 0.96
        return ("A", 0.66) if m < 0.68 else ("A", 0.3)
    return f.each(fn)


EAR_W, EAR_H1, EAR_H2 = 11.5, 11.0, 14.0


def ear_cell(f, upper):
    """Oreille en deux pieces d'une seule peinture : liseré blanc, creux colore, touffe claire, pointe sombre."""
    H = EAR_H1 + EAR_H2
    base = F.blank(f.w, f.h)
    y0 = EAR_H1 if upper else 0.0
    front = f.key == "front"

    def at(x, y):
        X_, Y_ = x / f.d - EAR_W / 2, y0 + (f.h - y) / f.d
        return X_, Y_, Y_ / H

    def col(x, y):
        X_, Y_, t = at(x, y)
        hw = EAR_W / 2 * (1 - max(0.0, (Y_ - EAR_H1) / EAR_H2) ** 1.5)
        if front and abs(X_) < hw - 1.7 and t < 0.86:
            return "A", 0.30 + 0.34 * t + 0.10 * (abs(X_) / max(1.0, hw))
        if t > 0.72 + 0.02 * abs(X_):
            return "D", 0.55
        if t > 0.60 + 0.02 * abs(X_):
            return "A", 0.5
        return "W", 0.70 if front else 0.62
    F.fur(base, (0, -1), col, 6.5 * f.d, 2.8 * f.d, f.seed, wave=0.04)
    if front and not upper:                                                        # touffe claire dans le creux
        for k in range(9):
            j1, j2 = F.h01(k, 5), F.h01(k, 9)
            F.lock(base, f.w * (0.16 + 0.085 * k), f.h + 2, (k - 4) * -0.045, -1, f.h * (0.62 + 0.4 * j1), 2.4 * f.d, 0.05 * (j2 - 0.5), "W",
                   0.8)
    if upper:
        for y in range(f.h):
            for x in range(f.w):
                X_, Y_, t = at(x + 0.5, y + 0.5)
                s = max(0.0, (Y_ - EAR_H1) / EAR_H2)
                jag = 0.5 * (1 + tri(Y_ / 1.4)) * (0.3 + 0.7 * s) * (1 if s < 0.93 else 0)
                if s > 0.95 or abs(X_) > EAR_W / 2 * (1 - s ** 1.5) - jag:
                    base[y][x] = None
    return base


def mat_ear(f):
    if f.key in ("front", "back"):
        return ear_cell(f, False)
    if f.key == "top":
        return f.each(lambda x, y: ("A", 0.45) if abs(x) < EAR_W / 2 - 1.7 and y < -0.35 else ("W", 0.6))
    return fur_mat(lambda P, g: ("W", 0.6), (0, 1, 0), 4.0, 2.0)(f)


def mat_ear2(f):
    return ear_cell(f, True)


def mat_whiskers(f):
    hairs = [F.bezier((-4.4, y0), (0, y0 + c), (4.4, y1), 40) for y0, c, y1 in ((0.9, 1.2, 2.2), (0.0, 0.2, 0.0), (-0.9, -0.6, -2.2))]
    return f.each(lambda x, y: ("W", 0.95) if any(F.in_stroke(x, y, h, 0.2, 0.17, 0.13) < 1 for h in hairs) else None)


# --- queues ------------------------------------------------------------------------------------------------------------
WOLF_BASE, WOLF_BODY, WOLF_TIP = (16, 34, 16), (29, 43, 29), (40, 45)
TAIL_SCALE = 0.66
TAIL_LEN = 106.0                  # longueur de la queue du loup-garou, bout des meches compris (ses unites)
CUT = 21                          # le manchon (43) est coupe : 21 cote racine, 22 cote pointe


def wolf():
    m = K.model("NPC/Undead/Werewolf/Models/Model.blockymodel")
    tex = K.texture("NPC/Undead/Werewolf/Models/Texture.png")
    n2, e1, e2 = find(m["nodes"], "Tail2"), find(m["nodes"], "Tail-End"), find(m["nodes"], "Tail-End2")

    def art(node, key):
        size = node["shape"]["settings"]["size"]
        if node["shape"]["type"] == "quad":
            w, h = size["x"], size["y"]
        else:
            da, db = K.FACE_DIMS[key]
            w, h = size[da], size[db]
        t = K.uv_corners(node["shape"]["textureLayout"][key], w, h)

        def px(i, j):
            a, b = (i + 0.5) / w, (j + 0.5) / h
            u = t[0][0] + a * (t[1][0] - t[0][0]) + b * (t[3][0] - t[0][0])
            v = t[0][1] + a * (t[1][1] - t[0][1]) + b * (t[3][1] - t[0][1])
            if not (0 <= v < len(tex) and 0 <= u < len(tex[0])):
                return None
            p = tex[int(v)][int(u)]
            return None if p[3] < 128 else (p[0] * 0.3 + p[1] * 0.59 + p[2] * 0.11)
        return px
    out = {f: art(n2, f) for f in FACES}
    out["end"], out["end2"] = art(e1, "front"), art(e2, "front")
    return out


WOLF = None


SEAM = (29 + CUT + 4.0) / TAIL_LEN                                                     # la couleur commence au-dessus du raccord des deux manchons


def tail_cell(lum, G, across, i=0):
    """Peinture du loup-garou -> blanc, puis couleur vers la pointe ; la limite suit les meches (luminance)."""
    t = max(0.0, min(1.0, (lum - 62) / 190.0)) ** 0.85
    p = (i + 3) / 4.8                                                              # memes meches que root_jag
    lick = F.h01(math.floor(p), 7, 5) * 0.09 + 0.07 * (1 - abs(p - math.floor(p) - 0.5) * 2)       # languettes de blanc dans la couleur
    g = G + (t - 0.5) * 0.14 - 0.04 * across - lick
    if g < SEAM or G < SEAM + 0.05 - 0.03 * abs(p - math.floor(p) - 0.5):
        return "W", 0.36 + 0.66 * t - 0.10 * max(0.0, 1 - G / 0.45)                                # ombre a la racine
    if g + 0.8 * lick < 0.88:
        return "A", 0.24 + 0.66 * t
    return "D", 0.25 + 0.75 * t


def root_jag(i, part):
    """Hauteur (pixels) de l'echancrure en meches au bord racine d'un manchon, colonne i."""
    p = (i + 3 * part) / 4.8
    k = math.floor(p)
    f = abs(p - k - 0.5) * 2                                                       # 0 au milieu de la meche, 1 entre deux
    return int((2.0 + 5.5 * F.h01(k, part, 3)) * f ** 1.3 + 0.5)


def mat_tail_body(part):
    """part 0 : moitie racine du manchon ; 1 : moitie pointe."""
    y0, h = (29, CUT) if part == 0 else (29 + CUT, 43 - CUT)

    def fn(f):
        img = F.blank(f.w, f.h)
        for j in range(f.h):
            for i in range(f.w):
                if f.key in SIDES:
                    G = (y0 + h - j - 0.5) / TAIL_LEN
                    l = WOLF[f.key](i, (43 - CUT + j) if part == 0 else j)
                    if f.h - j <= root_jag(i, part):
                        continue
                    ac = abs(i / (f.w - 1.0) - 0.5) * 2
                else:
                    G = (y0 + (h if f.key == "top" else 0)) / TAIL_LEN
                    l = WOLF[f.key](i, j)
                    ac = 0.5
                img[j][i] = tail_cell(l if l is not None else 150, G, ac, i)
        return img
    return fn


def mat_tail_end(key):
    def fn(f):
        img = F.blank(f.w, f.h)
        for j in range(f.h):
            for i in range(f.w):
                l = WOLF[key](i, j)
                if l is not None:
                    img[j][i] = tail_cell(l, (61 + (f.h - j - 0.5)) / TAIL_LEN, abs(i / (f.w - 1.0) - 0.5), i)
        return img
    return fn


def mat_tail_base(f):
    def col(x, y):
        return "W", 0.34 + 0.30 * (1 - y / f.h)
    img = F.blank(f.w, f.h)
    F.fur(img, (0, -1), col, 20, 8, 5)
    return img


# --- harnachement --------------------------------------------------------------------------------------------------------
def bevel(f, x, y):
    """Arete claire en haut a gauche, sombre en bas a droite."""
    l, r, t, b = x + f.uw / 2, f.uw / 2 - x, f.uh / 2 - y, y + f.uh / 2
    e = 0.55
    if min(l, t) < e:
        return 0.22
    return -0.28 if min(r, b) < e else 0.0


def mat_gold(f):
    def fn(x, y):
        t = 0.66 - 0.34 * (0.5 - y / f.uh) + bevel(f, x, y) + f.light() * 0.6
        if abs(x / f.uw + y / f.uh * 0.5 + 0.12) < 0.07:
            t += 0.22                                                              # reflet en biais
        return "G", t
    return f.each(fn)


def fan(x, y, size):
    """Embleme : eventail de neuf queues ; rend la rampe et le ton, ou None."""
    y += size * 0.52
    if math.hypot(x, y) < size * 0.13:
        return "G", 0.95
    r, a = math.hypot(x, y), math.degrees(math.atan2(x, y))
    k = round(a / 21.0)
    if abs(k) > 4 or r < size * 0.16:
        return None
    L = size * (1.12 - 0.035 * abs(k))
    s = r / L
    off = abs(math.radians(a - k * 21.0)) * r
    hw = size * 0.125 * math.sin(math.pi * min(1.0, s) ** 0.85) ** 0.8 if s < 1 else 0
    if off > hw:
        return None
    if off > hw - size * 0.03:
        return "G", 0.45
    return ("W", 0.9) if s < 0.6 else ("A", 0.7)


def mat_blanket(f):
    """Couverture laquee : double galon d'or, vagues seigaiha, medaillon aux neuf queues, coins en volute."""
    def fn(x, y):
        ex, ey = f.uw / 2 - abs(x), f.uh / 2 - abs(y)
        e = min(ex, ey)
        if e < 1.15:
            return "G", (0.42 if e < 0.34 else 0.82 if e < 0.72 else 0.6) + 0.12 * y / f.uh
        if e < 1.6:
            return "N", 0.0
        if e < 1.95:
            return "G", 0.55
        if f.uw > 12 and f.uh > 12:
            r = math.hypot(x, y)
            if r < 6.6:
                c = fan(x, y - 0.3, 5.3)
                return c if c else ("N", 0.12)
            if r < 7.35:
                return "G", 0.8 if y > 0 else 0.55
            if r < 7.7:
                return "N", 0.0
            cx, cy = ex - 1.95, ey - 1.95                                          # volute de coin
            q = math.hypot(cx - 2.1, cy - 2.1)
            if (abs(q - 1.75) < 0.24 and cx + cy < 5.4) or (abs(q - 0.7) < 0.24):
                return "G", 0.72
        S = 2.6                                                                    # seigaiha
        gx = x / (2 * S)
        best = None
        for row in (0, 1, 2):
            yy = math.floor(y / (S * 0.5)) - row
            cyy = yy * S * 0.5
            shift = 0.5 if yy % 2 else 0.0
            cxx = (round(gx - shift) + shift) * 2 * S
            rr = math.hypot(x - cxx, y - cyy)
            if rr < S:
                best = rr
        if best is None:
            return "N", 0.35
        m = best / S
        return "N", 0.82 if (m > 0.86 or 0.48 < m < 0.62) else 0.42
    return f.each(fn)


def mat_fringe(f):
    """Frange d'or : fils separes, noeuds en haut."""
    def fn(x, y):
        s = frac(x / 1.0)
        top = f.uh / 2 - y
        if top < 0.7:
            return "G", 0.8 if s < 0.6 else 0.4
        if s > 0.68 or top > f.uh - 0.5 * F.h01(math.floor(x / 1.0), 4):
            return None
        return "G", 0.72 - 0.35 * top / f.uh + (0.12 if s < 0.3 else 0)
    return f.each(fn)


def mat_cushion(f):
    """Soie capitonnee : losanges bombes, boutons d'or."""
    def fn(x, y):
        if min(f.uw / 2 - abs(x), f.uh / 2 - abs(y)) < 0.5:
            return "G", 0.62
        a, b = frac((x + y) / 3.6), frac((x - y) / 3.6)
        m = min(a, 1 - a, b, 1 - b)
        ca, cb = min(a, 1 - a), min(b, 1 - b)
        if ca < 0.12 and cb < 0.12:
            return "G", 0.92
        return ("A", 0.2) if m < 0.06 else ("A", 0.42 + 0.7 * min(m, 0.32) + 0.08 * (a - b))
    return f.each(fn)


def mat_rope(f):
    """Shimenawa : torsade de paille a brin de couleur."""
    vert = f.uh > f.uw * 1.3

    def fn(x, y):
        a, b = (y, x) if vert else (x, y)
        p = (a + b * 0.9) / 2.3
        s = frac(p)
        ramp = "A" if int(math.floor(p)) % 3 == 0 else "R"
        t = 0.30 + 0.55 * math.sin(math.pi * s) - 0.22 * abs(b) / (min(f.uw, f.uh) / 2)
        if s < 0.10:
            return "K", 0.3
        return ramp, t + (0.12 if frac(p * 4) < 0.35 else 0) + f.light()
    return f.each(fn)


def mat_cord(f):
    return f.each(lambda x, y: ("A", 0.42 + 0.3 * frac((x + y) / 0.9)))


def mat_tassel(f):
    """Gland : collier d'or, fils de soie verticaux."""
    def fn(x, y):
        top = f.uh / 2 - y
        if f.key in SIDES and top < 0.8:
            return "G", 0.85 if top < 0.4 else 0.4
        s = frac(x / 0.7)
        return "A", 0.70 - 0.42 * top / f.uh + (0.14 if s < 0.35 else -0.16 if s > 0.75 else 0)
    return f.each(fn)


def mat_shide(f):
    """Papier pliee en eclair : trois carreaux decales, plis ombres."""
    def fn(x, y):
        t = (f.uh / 2 - y) / f.uh
        k = min(2, int(t * 3))
        cx = (-0.8, 0.8, -0.8)[k]
        skew = (frac(t * 3) - 0.5) * 0.9
        if abs(x - cx - skew) > 1.35:
            return None
        return "R", 0.98 - 0.30 * frac(t * 3) if abs(x - cx - skew) < 1.15 else 0.7
    return f.each(fn)


def mat_bell(f):
    """Grelot : cerclage, fente en trou de serrure, fleur gravee."""
    def fn(x, y):
        u, v = x / f.uw, y / f.uh
        t = 0.80 - 0.9 * ((u + 0.16) ** 2 + (v - 0.18) ** 2)
        if f.key in SIDES:
            if abs(v + 0.02) < 0.055:
                return "G", 0.95 if v > -0.02 else 0.42
            if abs(v + 0.02) < 0.095:
                return "G", 0.15
            if v < -0.08 and abs(u) < 0.045 or math.hypot(u, v + 0.2) < 0.085:
                return "K", 0.05
            if v > 0.1:
                r, a = math.hypot(u, v - 0.29), math.atan2(v - 0.29, u)
                if abs(r - 0.10 - 0.035 * math.cos(5 * a)) < 0.024:
                    return "G", 0.2
        t += bevel(f, x, y) * 0.6
        return "G", t
    return f.each(fn)


def mat_jade(f):
    def fn(x, y):
        e = min(f.uw / 2 - abs(x), f.uh / 2 - abs(y))
        if e < 0.7:
            return "G", 0.82 if x - y < 0 else 0.45
        r = math.hypot(x, y)
        if r < 0.75:
            return "J", 0.05                                                       # trou du disque bi
        t = 0.62 + 0.10 * (y - x) + 0.10 * math.sin((x * 1.3 + y) * 2.2)
        if abs(x + y - 1.2) < 0.28 and x < 1:
            t = 1.0
        return "J", t
    return f.each(fn)


# ---------------------------------------------------------------------------------------------------------------------
# Geometrie
# ---------------------------------------------------------------------------------------------------------------------
def lengthen(node, f, child=None):
    """Allonge un os de patte selon son Y local (decalage et position de l'os suivant)."""
    node["shape"]["offset"]["y"] = round(node["shape"]["offset"]["y"] * f, 4)
    if child is not None:
        child["position"]["y"] = round(child["position"]["y"] * f, 4)


def paw(prefix, foot, z):
    """Pied : patin, trois orteils a griffe, manchette de poils."""
    bottom = -7.0
    resculpt(foot, (9.2, 5.2, 11), fur_mat(col_paw, (0, -0.8, 0.6), 5.5, 3.4), offset=(0, bottom + 2.6, z))
    for k, tx in enumerate((-2.9, 0, 2.9)):
        zt = 5.7 + (0.9 if k == 1 else 0)
        claw = box("%s_Griffe%d" % (prefix, k), (0, -0.9, 2.4), (1.1, 1.3, 2.0), mat_claw, q=rot((X, 14)), d=3)
        foot["children"].append(box("%s_Orteil%d" % (prefix, k), (tx, -0.6, zt), (2.8, 4.0, 3.8), mat_toe, children=[claw]))
    foot["children"].append(box("%s_Manchette" % prefix, (0, 3.4, -2.0), (9.0, 8.4, 9.4),
                                tuft_mat(lambda t, P, f: ("A", 0.60 - 0.12 * t), width=3.8, solid=0.3),
                                faces=SIDES, double=True))
    foot["children"].append(group("Kitsune_Pas_%s_G" % prefix[2:], (0, -1.5, 0)))   # porte-feu (kitsune_feu)


def legs(nodes):
    f = lambda p: find(nodes, "L-" + p)      # noqa: E731
    lengthen(f("Thigh"), LEG_UPPER, f("Calf"))
    lengthen(f("Calf"), LEG_LOWER, f("Heel"))
    lengthen(f("Heel"), LEG_LOWER, f("Foot"))
    lengthen(f("Arm"), LEG_UPPER, f("Forearm"))
    lengthen(f("Forearm"), LEG_LOWER, f("Hand"))
    down = (0, -1, -0.25)
    resculpt(f("Thigh"), (10.2, 26, 16), fur_mat(col_leg, (0, -1, -0.5)))
    resculpt(f("Calf"), (8.0, 30, 10), fur_mat(col_leg, down))
    resculpt(f("Heel"), (6.2, 21, 6.8), fur_mat(col_leg, down))
    resculpt(f("Arm"), (9.4, 22.8, 11), fur_mat(col_leg, down))
    resculpt(f("Forearm"), (6.2, 25, 7.0), fur_mat(col_leg, down))
    paw("L-Pied", f("Foot"), 2.6)
    paw("L-Main", f("Hand"), 1.8)
    # plumets a l'arriere des jarrets, des coudes et des cuisses (plans dans l'axe de la patte)
    white = tipped("W", "A", 0.66)
    f("Calf")["children"].append(quad("L-Plumet_Jarret", (0, -3, -5.0), (7, 14), tuft_mat(white, (-0.75, 1), 4.0),
                                      q=rot((Y, 90)), offset=(3.0, 0, 0)))
    f("Arm")["children"].append(quad("L-Plumet_Coude", (0, -5, -5.2), (7, 13), tuft_mat(white, (0.75, 1), 4.0),
                                     q=rot((Y, 90)), offset=(3.0, 0, 0)))
    f("Thigh")["children"].append(box("L-Cuisse_Frange", (0, -9.5, 0), (10.9, 11, 16.7), tuft_mat(lambda t, P, f: ("W", 0.58 + 0.14 * t), width=4.6, solid=0.2),
                                      faces=("left", "right", "back"), double=True))


def tails(tail):
    """Neuf queues du loup-garou en eventail ; orientations dans kitsune_anim (repos = meme formule que les animations)."""
    qt = tail["orientation"]
    qi = A.qinv(qt)
    c = (tail["position"]["x"], tail["position"]["y"], tail["position"]["z"] + tail["shape"]["offset"]["z"])
    S = TAIL_SCALE
    out = []

    def sc(n, sx):
        for a, v in zip("xyz", (S * sx, S, S)):
            n["shape"]["stretch"][a] = round(n["shape"]["stretch"][a] * v, 6)
        return n
    for k in range(9):
        yaw, pitch = A.FAN[k]
        sx = -1 if k % 2 else 1                                                    # une sur deux en miroir
        base = (math.sin(math.radians(-yaw)) * 4.5, 2.5 + (3.0 if k % 2 else 0), -10 - math.cos(math.radians(yaw)) * 2)
        rel = K.qrot(qi, tuple(base[m] - c[m] for m in range(3)))
        end2 = quad("Kitsune_Q%d_Pointe2" % k, (0, -18 * S, 0), WOLF_TIP, mat_tail_end("end2"), q=rot((Y, -75), (X, 10)),
                    offset=(0, 20 * S, 0), d=1, share="tail_e2")
        end = quad("Kitsune_Q%d_Pointe" % k, (0, (43 - CUT) / 2.0 * S - 2.5, 0), WOLF_TIP, mat_tail_end("end"), q=A.rest(k, 3),
                   offset=(0, 20 * S, 0), d=1, share="tail_e1", children=[sc(end2, sx)])
        s2 = box("Kitsune_Q%d_Manchon2" % k, (0, CUT / 2.0 * S - 4.5, 0), (29, 43 - CUT, 29), mat_tail_body(1), q=A.rest(k, 2),
                 offset=(0, ((43 - CUT) / 2.0) * S, 0), d=1, share="tail_s2", double=True, faces=SIDES + ("top",), children=[sc(end, sx)])
        s1 = box("Kitsune_Q%d_Manchon" % k, (0, 11 * S, 0), (29, CUT, 29), mat_tail_body(0), q=A.rest(k, 1),
                 offset=(0, CUT / 2.0 * S, 0), d=1, share="tail_s1", double=True, faces=SIDES + ("top",), children=[sc(s2, sx * 1.04)])
        end["children"].append(group("Kitsune_Q%d_Feu" % k, (0, 15 * S, 0)))        # porte-feu (kitsune_feu)
        s2["shape"]["stretch"]["z"] = round(s2["shape"]["stretch"]["z"] * 1.04, 6)
        for ax in "xz":
            s1["shape"]["stretch"][ax] = round(s1["shape"]["stretch"][ax] * 0.92, 6)      # la queue s'effile vers la racine
        b = box("Kitsune_Q%d" % k, rel, WOLF_BASE, mat_tail_base, q=K.qmul(qi, A.aim(yaw, pitch)), offset=(0, 14 * S, 0), d=1,
                share="tail_b", faces=SIDES, children=[sc(s1, sx)])
        out.append(sc(b, sx))
    return out


def tassel(name, pos, length=4.0):
    """Cordon, perle d'or et gland (le cordon part de pos et porte le balancement)."""
    t = box(name + "_Fils", (0, -3.0, 0), (2.8, 5, 2.8), mat_tassel, d=3, share="fils")
    b = box(name + "_Perle", (0, -length / 2.0 - 0.8, 0), (2.2, 2, 2.2), mat_gold, q=rot((Y, 45)), d=3, share="perle", children=[t])
    return box(name, pos, (0.9, length, 0.9), mat_cord, offset=(0, -length / 2.0, 0), d=3, children=[b])


def harness(pelvis):
    """Selle et harnais, repere du centre du bassin (dos a y = 11,4 ; avant = +Z)."""
    curl2 = box("Kitsune_Corne_Bout", (0, 3.0, 1.0), (3.4, 3.4, 3.4), mat_gold, q=rot((X, -40)), d=3)
    curl1 = box("Kitsune_Corne_Courbe", (0, 5.2, 0.4), (3.0, 5.6, 2.8), mat_gold, q=rot((X, -38)), d=3, children=[curl2])
    horn = box("Kitsune_Corne", (0, 18.2, 12.6), (4, 8.4, 3.4), mat_gold, d=3, children=[curl1])
    side = [
        box("Kitsune_Couverture_G", (13.0, 2.4, 5.6), (1.2, 19, 24), mat_blanket, q=rot((Z, 4)), d=3, children=[
            quad("Kitsune_Frange_G", (0.2, -9.3, 0), (24, 3.4), mat_fringe, q=rot((Y, 90)), offset=(0, -1.6, 0), d=3)]),
        box("Kitsune_Sangle_G", (10.6, -9.9, 4), (1.4, 3.6, 3), mat_rope, d=3),
        tassel("Kitsune_Gland_Av_G", (14.0, -8.6, 16.6), 3),
        tassel("Kitsune_Gland_Ar_G", (14.0, -8.6, -5.4), 3),
        box("Kitsune_Volute_G", (8.4, 19.2, -4.2), (3, 3, 3), mat_gold, q=rot((X, -12), (Z, 45)), d=3),
    ]
    pelvis["children"] += side + [mirrored(n) for n in side] + [
        box("Kitsune_Couverture", (0, 11.9, 5.6), (25.6, 1.4, 24), mat_blanket, d=2),
        box("Kitsune_Siege", (0, 13.4, 5), (17, 2, 17), mat_blanket, d=2),
        box("Kitsune_Coussin", (0, 14.7, 4.5), (14, 1.2, 12), mat_cushion, d=3),
        box("Kitsune_Troussequin", (0, 16.8, -3.5), (17, 5.5, 2.4), mat_blanket, q=rot((X, -12)), d=3),
        horn,
        box("Kitsune_Sangle", (0, -11.9, 4), (21, 1.4, 3), mat_rope, d=2),
        # poils du ventre qui debordent, croupe
        box("Kitsune_Ventre", (0, -11.5, -1), (18.6, 6, 23), tuft_mat(lambda t, P, f: ("W", 0.5 + 0.2 * t), width=4.4, solid=0.2),
            faces=SIDES, double=True),
        group("Mount-Attachment", SEAT),
    ] + [group("Kitsune_Esprit%d" % n, p) for n, p in enumerate(A.SPIRITS)] + [
    ]


def collar(chest, neck):
    """Criniere en deux couches, plastron, shimenawa a papiers shide, gros grelot."""
    resculpt(neck, (20, 15, 21), fur_mat(lambda P, f: ("W", 0.42), (0, -0.7, -0.7)))
    for n in ("Front-Hair", "Neck-Hair-R", "Neck-Hair-L"):
        sh = find([neck], n)["shape"]
        sh["type"], sh["textureLayout"], sh["settings"] = "none", {}, {}
    def mane(at, tone):
        def col(t, P, f):
            up = (P[1] - f.R.back) / 14.0 + 0.5 * (F.h01(round(P[0] / 2), round(P[2] / 2), 3) - 0.5)
            if up > 0.35:
                return "A", 0.40 + 0.20 * t + 0.08 * min(1.0, up)                   # nuque : le manteau du dos remonte
            return ("W", tone + 0.16 * t + 0.10 * max(-1.4, up)) if t < at else ("A", 0.54)
        return tuft_mat(col, width=5.0, solid=0.3)
    neck["children"] += [
        box("Kitsune_Criniere", (0, 4.0, 0), (22.4, 13, 23.4), mane(0.9, 0.68), faces=SIDES, double=True),
        box("Kitsune_Criniere2", (0, -1.0, 0), (25.4, 16, 26.6), mane(0.72, 0.60), faces=SIDES, double=True),
        box("Kitsune_Criniere3", (0, -10.0, -0.5), (24.0, 18, 25.4), mane(0.60, 0.52), faces=SIDES, double=True),
        # collerette : les meches de devant pointent vers la tete et cassent l'arete de la criniere
        box("Kitsune_Collerette", (0, 8.6, 0), (21.6, 9, 22.6), tuft_mat(lambda t, P, f: ("W", 0.66 + 0.12 * t), (0, -1), 5.0, 0.3),
            faces=SIDES, double=True),
        box("Kitsune_Collerette2", (0, 7.6, 0), (24.6, 9, 25.8), tuft_mat(lambda t, P, f: ("W", 0.54 + 0.12 * t), (0, -1), 5.0, 0.3),
            faces=SIDES, double=True),
        box("Kitsune_Criniere_Dessus", (0, 7.6, 0), (22.0, 1.0, 23), fur_mat(lambda P, f: ("W", 0.56), (0, -0.6, -1)), faces=("top",)),
        box("Kitsune_Criniere_Dessus2", (0, 6.0, 0), (24.8, 1.0, 26), fur_mat(lambda P, f: ("W", 0.46), (0, -0.6, -1)), faces=("top",)),
    ]
    # shimenawa : anneau de paille autour de la criniere (repere du cou : +Y vers la tete, +Z vers le bas du poitrail)
    rx, rz = 14.2, 14.8
    fall = -62                                                                     # ramene le grelot a la verticale
    ring = [box("Kitsune_Corde_G", (rx, -2.5, 0), (3.6, 3.8, 2 * rz - 3), mat_rope, d=3),
            box("Kitsune_Corde_Coin_G", (rx - 2.2, -2.5, rz - 2.2), (6.4, 3.7, 3.4), mat_rope, q=rot((Y, 45)), d=3),
            box("Kitsune_Corde_Coin2_G", (rx - 2.2, -2.5, -rz + 2.2), (6.4, 3.7, 3.4), mat_rope, q=rot((Y, -45)), d=3),
            quad("Kitsune_Shide_G", (7.8, -2.6, rz + 1.6), (4.6, 9.0), mat_shide, q=rot((X, fall)), offset=(0, -4.5, 0), d=3)]
    plate = lambda n, dims, m: box("Kitsune_Grelot_" + n, (0, 0, 0), dims, m, d=3)      # noqa: E731
    bell = box("Kitsune_Grelot", (0, -3.0, rz + 2.4), (8.6, 8.6, 8.6), mat_bell, q=rot((X, fall)), offset=(0, -6.0, 0), d=3, children=[
        plate("X", (10.2, 6.6, 6.6), mat_bell), plate("Z", (6.6, 6.6, 10.2), mat_bell), plate("Y", (6.6, 10.2, 6.6), mat_gold),
        plate("XZ", (9.5, 7.6, 7.6), mat_bell), plate("ZX", (7.6, 7.6, 9.5), mat_bell),
        box("Kitsune_Noeud", (0, 6.2, 0), (5.0, 3.0, 4.0), mat_rope, d=3)])
    neck["children"] += ring + [mirrored(n) for n in ring] + [
        box("Kitsune_Corde_Bas", (0, -2.5, rz), (2 * rx - 6, 3.8, 3.6), mat_rope, d=3),
        box("Kitsune_Corde_Haut", (0, -2.5, -rz), (2 * rx - 6, 3.8, 3.6), mat_rope, d=3), bell]
    hz = 12.0
    chest["children"] += [
        quad("Kitsune_Plastron", (0, -3, hz + 1.5), (18, 19), tuft_mat(lambda t, P, f: ("W", 0.68 + 0.1 * t), width=5.0, env=ARCH),
             q=rot((X, -14))),
        quad("Kitsune_Plastron2", (0, -8, hz + 0.6), (15, 17), tuft_mat(tipped("W", "A", 0.7, 0.58), width=4.6, env=ARCH),
             q=rot((X, -8))),
    ]


HEAD = (22.0, 19.0, 21.0)
HEAD_SCALE = 0.86                 # tete d'adulte : tout l'arbre de la tete est reduit


def shrink(node, k, top=True):
    """Reduit une forme et tout ce qu'elle porte ; le pivot du premier noeud ne bouge pas."""
    s = node["shape"]
    if not top:
        node["position"] = {a: round(v * k, 4) for a, v in node["position"].items()}
    s["offset"] = {a: round(v * k, 4) for a, v in s["offset"].items()}
    s["stretch"] = {a: round(v * k, 6) for a, v in s["stretch"].items()}
    for c in node["children"]:
        shrink(c, k, False)


def head_parts(nodes):
    head = find(nodes, "Head")
    hx, hy, hz = HEAD[0] / 2, HEAD[1] / 2, HEAD[2] / 2
    back = (0, -0.15, -1)
    resculpt(head, HEAD, fur_mat(col_head, back, 6.5, 3.6, fallback=(0, 1)))
    # museau : corps, arete, truffe
    nose = find(nodes, "Nose")
    nose["position"].update({"y": -4.2, "z": hz})
    resculpt(nose, (6.8, 5.2, 15.5), fur_mat(col_muzzle, back, 5.0, 2.8), offset=(0, 0, 5.8))
    nose["children"] += [
        box("Kitsune_Arete", (0, 2.9, -2.2), (4.6, 3.0, 12.6), fur_mat(col_muzzle, back, 5.0, 2.6), q=rot((X, 11))),
        box("Kitsune_Truffe", (0, 1.5, 7.8), (3.8, 2.6, 1.8), mat_nose_tip, d=4),
        box("Kitsune_Babine", (0, -0.6, 3.8), (7.8, 3.8, 6.0), fur_mat(col_muzzle, (0, -0.8, -0.8), 4.4, 2.6)),
    ]
    whisk = quad("Kitsune_Moustache_G", (4.2, -0.4, 4.6), (9, 5), mat_whiskers, q=rot((Y, 28)), offset=(4.5, 0, 0), d=4)
    nose["children"] += [whisk, mirrored(whisk)]
    resculpt(find(nodes, "Teeth-Top"), (6.0, 1.6, 7.0), mat_teeth, d=2, offset=(0, 3.0, 0.8))
    jaw = find(nodes, "Jaw")
    resculpt(jaw, (6.4, 2.4, 13), mat_lips, offset=(0, 0, 4.6))
    jaw["children"].append(quad("Kitsune_Barbiche", (0, -0.8, 7.5), (4.4, 4.6), tuft_mat(lambda t, P, f: ("W", 0.5 + 0.2 * t), width=2.4, env=ARCH),
                                q=rot((X, 24)), offset=(0, -2.0, 0)))
    # yeux, paupieres (animees : y - 4 et etirement x 10), fard, sourcils
    lid, eye = find(nodes, "L-Eyelid"), find(nodes, "L-Eye")
    tilt = rot((Z, 9))
    eye["position"], eye["orientation"] = K.vec((6.3, 0.6, hz + 0.24)), K.rq(tilt)
    requad(eye, (10.6, 7), mat_eye, d=4, mode="fullbright")
    lid["position"], lid["orientation"] = K.vec((6.3, 4.3, hz + 0.34)), K.rq(tilt)
    requad(lid, (10.6, 7), mat_eyelid, d=4)
    lid["shape"]["stretch"]["y"] = round(lid["shape"]["stretch"]["y"] * 0.1, 6)
    ears(nodes)
    cheek = find(nodes, "Head-Hair-L")
    cheek["position"] = K.vec((hx - 0.4, -2.6, hz - 1.0))
    cheek["orientation"] = K.rq(rot((Y, 38)))
    requad(cheek, (11, 17), tuft_mat(tipped("W", "A", 0.66, 0.70, 0.6), (0.85, 1), 4.2, 0.3, ARCH), offset=(4.6, -1.5, 0))
    left = [
        quad("Kitsune_Fard_G", (6.6, 0.8, hz + 0.12), (15, 14), mat_makeup, d=3),
        box("Kitsune_Sourcil_G", (6.0, 5.4, hz + 0.3), (7.6, 1.5, 1.6), fur_mat(lambda P, f: ("W", 0.8), (1, 0.3, 0), 2.6, 1.4), q=rot((Z, 15))),
        box("Kitsune_Joue_G", (hx - 0.2, -3.8, 1.2), (3.4, 9.6, 14), fur_mat(lambda P, f: ("W", 0.56), (0, -0.6, -1), 6.0, 3.4)),
        quad("Kitsune_Joue2_G", (hx + 1.0, -3.4, 3.4), (12, 19), tuft_mat(tipped("W", "A", 0.62, 0.62), (0.8, 1), 4.6, 0.3, ARCH), q=rot((Y, 52)),
             offset=(5.2, -1.5, 0)),
        quad("Kitsune_Joue3_G", (hx - 0.4, 2.0, -5.0), (12, 16), tuft_mat(tipped("W", "A", 0.55, 0.56), (1, 0.7), 4.6, 0.3, ARCH), q=rot((Y, 58)),
             offset=(5.2, 0, 0)),
    ]
    head["children"] += left + [mirrored(n) for n in left] + [
        quad("Kitsune_Flamme", (0, 5.0, hz + 0.16), (8, 11.6), mat_emblem, d=4),
        box("Kitsune_Front", (0, hy + 0.9, -0.6), (15.5, 2.4, 16), fur_mat(col_head, back, 6.5, 3.6)),
    ]
    # houppe : plans croises et crete vers la nuque
    lock = lambda t, P, f: ("A", 0.62 + 0.2 * t) if t > 0.25 else ("A", 0.5)      # noqa: E731
    t1, t2 = find(nodes, "Head-Hair-Top"), find(nodes, "Head-Hair-Top2")
    t1["position"], t1["orientation"] = K.vec((0, hy + 1.6, 4.0)), K.rq(rot((Y, 90)))
    requad(t1, (14, 11), tuft_mat(lock, (0.6, -1), 4.6, 0.3, PEAK), offset=(1.5, 4.4, 0))
    t2["position"], t2["orientation"] = K.vec((0, -4.0, 0)), K.rq(rot((Y, -90), (X, -22)))
    requad(t2, (12, 11), tuft_mat(lock, (0, -1), 4.4, 0.3, PEAK), offset=(0, 4.6, 0))
    head["children"].append(quad("Kitsune_Crete", (0, hy + 1.0, -8.5), (16, 13), tuft_mat(lock, (1, -0.8), 4.8, 0.3, PEAK),
                                 q=rot((Y, 90)), offset=(3.0, 3.6, 0)))
    stone = box("Kitsune_Jade", (hx + 2.0, -1.0, 8.6), (1.4, 5.2, 5.2), mat_jade, q=rot((X, 45)), d=4)
    head["children"] += [stone, tassel("Kitsune_Jade_Gland_1", (hx + 2.2, -4.4, 9.8), 4.0), tassel("Kitsune_Jade_Gland_2", (hx + 2.2, -4.4, 7.2), 6.0)]


def ears(nodes):
    e1, e2 = find(nodes, "L-Ear"), find(nodes, "L-Ear2")
    e1["position"] = K.vec((7.0, 8.0, -2.0))
    resculpt(e1, (EAR_W, EAR_H1, 2.0), mat_ear, d=3, offset=(0, EAR_H1 / 2 - 1.5, 0))
    e2["position"] = K.vec((0, EAR_H1 / 2 - 0.1, 0.3))
    resculpt(e2, (EAR_W, EAR_H2, 0.34), mat_ear2, d=3, offset=(0, EAR_H2 / 2, 0), faces=("front", "back"))


# ---------------------------------------------------------------------------------------------------------------------
def faces_world(roots):
    """[(noeud, face, coins (4), w, h)] : coins dans l'ordre des UV (haut-gauche, haut-droit, bas-droit, bas-gauche)."""
    out = []

    def walk(node, origin, q):
        p = K.qrot(q, (node["position"]["x"], node["position"]["y"], node["position"]["z"]))
        c = tuple(origin[i] + p[i] for i in range(3))
        q2 = K.qmul(q, node["orientation"])
        s = node["shape"]
        o = s["offset"]
        base = tuple(c[i] + v for i, v in enumerate(K.qrot(q2, (o["x"], o["y"], o["z"]))))
        if s["type"] in ("box", "quad"):
            st, size = s["stretch"], s["settings"]["size"]

            def world(v):
                r = K.qrot(q2, (v[0] * st["x"], v[1] * st["y"], v[2] * st["z"]))
                return tuple(base[i] + r[i] for i in range(3))
            hx, hy, hz = size["x"] / 2.0, size["y"] / 2.0, size.get("z", 0) / 2.0
            for f in s["textureLayout"]:
                da, db = K.FACE_DIMS[f]
                out.append((node, f, [world(v) for v in K.FACE_VERTS[f](hx, hy, hz)], size[da], size[db]))
        for ch in node.get("children", []):
            walk(ch, base, q2)

    for n in roots:
        walk(n, (0, 0, 0), K.ID_Q)
    return out


class Model:
    """Geometrie du Kitsune (la meme pour tous les coloris), peinture en cellules et rangement de sa texture."""

    def __init__(self):
        fox = K.model("NPC/Beast/Fox/Models/Model.blockymodel")
        self.lod = fox.get("lod", "auto")
        nodes = copy.deepcopy(fox["nodes"])
        ground = min(v[1] for _, _, vs, _, _ in faces_world(nodes) for v in vs)
        pelvis, chest = find(nodes, "Pelvis"), find(nodes, "Chest")
        body = fur_mat(col_body, (0, -0.55, -1), 9.5, 5.0)
        resculpt(pelvis, (19.8, 22.8, 25), body)
        resculpt(chest, (21.4, 26, 24), body)
        legs(nodes)
        collar(chest, find(nodes, "Neck"))
        head_parts(nodes)
        # cote droit = miroir du gauche
        for parent in ("Pelvis", "Chest", "Head"):
            p = find(nodes, parent)
            p["children"] = [c for c in p["children"] if not c["name"].startswith("R-") and c["name"] != "Head-Hair-R"]
            for c in list(p["children"]):
                if c["name"].startswith("L-"):
                    p["children"].append(mirrored(c))
                elif c["name"] == "Head-Hair-L":
                    p["children"].append(dict(mirrored(c), name="Head-Hair-R"))
        shrink(find(nodes, "Head"), HEAD_SCALE)
        # queue du renard : os gardes sans forme ; neuf queues sur l'os Tail
        tail = find(nodes, "Tail")
        tail["children"] = []
        tail["shape"].update({"type": "none", "textureLayout": {}, "settings": {}})
        tail["children"] = tails(tail)
        harness(pelvis)
        low = min(v[1] for n, _, vs, _, _ in faces_world(nodes) if n["name"].startswith(("L-Foot", "L-Hand", "L-Pied")) for v in vs)
        self.hip0 = pelvis["position"]["y"]
        pelvis["position"]["y"] = round(pelvis["position"]["y"] + ground - low, 3)   # pattes au sol
        self.hip = pelvis["position"]["y"]

        ids, names = [0], set()

        def number(n):
            ids[0] += 1
            n["id"] = str(ids[0])
            assert n["name"] not in names, n["name"]
            names.add(n["name"])
            for c in n.get("children", []):
                number(c)
        for n in nodes:
            number(n)
        self.nodes, self.names = nodes, names

        # reperes du corps (repos)
        root = {"name": "R", "position": K.vec((0, 0, 0)), "orientation": K.ID_Q,
                "shape": {"type": "none", "offset": K.vec((0, 0, 0))}, "children": nodes}

        class R:
            pass
        pc, _ = K.frame_of(root, "Pelvis")
        R.back, R.belly = pc[1] + 11.4, pc[1] - 11.4
        R.leg = R.belly + 2
        R.head = K.frame_of(root, "Head")
        o = find(nodes, "Head")["shape"]["offset"]
        R.head_off = (o["x"], o["y"], o["z"])

        # images : une par face, partagees par les jumeaux (miroir) et les cles `share`
        self.images, keys = [], {}
        plan = []
        for node, key, vs, w, h in faces_world(nodes):
            src = node
            while "_twin" in src:
                src = src["_twin"]
            k = (src.get("_share") or id(src), key, int(w), int(h))
            if k not in keys:
                keys[k] = len(self.images)
                self.images.append((Face(node, key, vs, w, h, R), node["_mat"]))
            plan.append((node, key, keys[k]))
        order = sorted(range(len(self.images)), key=lambda i: (-self.images[i][0].h, -self.images[i][0].w))
        self.at, skyline = {}, [0] * TEX_W                                         # rangement « skyline »
        for i in order:
            w, h = self.images[i][0].w, self.images[i][0].h
            best = None
            for x in range(0, TEX_W - w + 1):
                y = max(skyline[x:x + w])
                if best is None or y < best[0]:
                    best = (y, x)
            y, x = best
            skyline[x:x + w] = [y + h] * w
            self.at[i] = (x, y)
        self.W, self.H = TEX_W, (max(skyline) + 31) // 32 * 32
        for node, key, i in plan:
            node["shape"]["textureLayout"][key] = {"offset": {"x": self.at[i][0], "y": self.at[i][1]},
                                                   "mirror": {"x": False, "y": False}, "angle": 0}

    def cells(self):
        img = F.blank(self.W, self.H)
        for i, (f, mat) in enumerate(self.images):
            x0, y0 = self.at[i]
            for j, row in enumerate(mat(f)):
                img[y0 + j][x0:x0 + f.w] = row
        return img

    def json_nodes(self):
        def clean(n):
            n = {k: v for k, v in n.items() if not k.startswith("_")}
            n["children"] = [clean(c) for c in n.get("children", [])]
            return n
        return [clean(n) for n in self.nodes]


def count(nodes):
    return sum(1 + count(n.get("children", [])) for n in nodes)


# ---------------------------------------------------------------------------------------------------------------------
# Apparence, role, langue
# ---------------------------------------------------------------------------------------------------------------------
def model_id(key):
    return "Eldanior_Kitsune_" + key


def animation_sets():
    """Tous les jeux d'animations du renard, sur nos copies (queues animees)."""
    fox = json.loads(K.zf().read("Server/Models/Beast/Fox.json"))
    sets = copy.deepcopy(fox["AnimationSets"])
    # animations que le role du cheval demande et que le renard n'a pas (avertissements au chargement)
    sets["HurtHeavy"] = {"Animations": [{"Animation": "x/Hurt.blockyanim", "BlendingDuration": 0.1, "Looping": False,
                                         "SoundEventId": "SFX_Fox_Hurt"}]}
    sets["Eat"] = {"Animations": [{"Animation": "x/Crouch_Walk.blockyanim", "Speed": 2}]}
    sets["Curious"] = {"Animations": [{"Animation": "x/Tilt_Head.blockyanim"}]}
    used = set()
    for s in sets.values():
        for a in s["Animations"]:
            name = a["Animation"].split("/")[-1]
            used.add(name)
            a["Animation"] = "%s/%s" % (ANIM_DIR, name)
    return sets, used


def model_asset(key, accent, sets):
    return {
        "$Comment": "Kitsune %s : monture renard a neuf queues. Genere par scripts/montures/gen_kitsune.py." % key,
        "Parent": "Fox",
        "Model": MODEL_DIR + "/Kitsune.blockymodel",
        "Texture": "%s/Kitsune_%s.png" % (MODEL_DIR, key),
        "MinScale": SCALE,
        "MaxScale": SCALE,
        "Icon": "Icons/ModelsGenerated/Fox.png",
        "AnimationSets": sets,
        "Light": E.light(accent),
        "Particles": E.attachments(key),
    }


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as fh:
        json.dump(data, fh, ensure_ascii=False, indent=2)
        fh.write("\n")


def role(key):
    """Le cheval apprivoise du jeu (Tamed_Horse), avec l'apparence du Kitsune : F = monter, il suit le sac de nourriture."""
    tamed = json.loads(K.zf().read("Server/NPC/Roles/Creature/Livestock/Tamed/Tamed_Horse.json"))
    assert tamed["Reference"] == "Template_Livestock", tamed["Reference"]
    m = copy.deepcopy(tamed["Modify"])
    m.update({
        "Appearance": model_id(key),
        "FlockArray": [],
        "AttractiveItemSet": ["Tool_Feedbag"],
        "DropList": "Empty",
        "MaxHealth": 160,
        "MaxSpeed": 12,
        "IsMemory": False,
    })
    for k in ("MountAnchorX", "MountAnchorY", "MountAnchorZ"):    # parametres retires par l'Update 8 (role refuse)
        m.pop(k, None)
    m.pop("ProduceItem", None)
    m.pop("MemoriesNameOverride", None)
    return {
        "$Comment": "Kitsune %s : monture (role du cheval apprivoise). Genere par scripts/montures/gen_kitsune.py." % key,
        "Type": "Variant",
        "Reference": "Template_Livestock",
        "Modify": m,
        "Parameters": {"NameTranslationKey": {"Value": "server.npcRoles.Eldanior_Kitsune.name",
                                              "Description": "Translation key for NPC name display"}},
    }


def write_lang():
    path = os.path.join(RES, "Server", "Languages", "en-US", "server.lang")
    lines = open(path, encoding="utf-8").read().split("\n")
    key = "npcRoles.Eldanior_Kitsune.name"
    if any(l.startswith(key + "=") for l in lines):
        return
    while lines and lines[-1] == "":
        lines.pop()
    with open(path, "w", encoding="utf-8") as fh:
        fh.write("\n".join(lines + [key + "=Kitsune"]) + "\n")


def main():
    global WOLF
    WOLF = wolf()
    essai = sys.argv[sys.argv.index("--essai") + 1] if "--essai" in sys.argv else None
    common = os.path.join(essai, "Kitsune") if essai else os.path.join(RES, "Common", *MODEL_DIR.split("/"))
    anims = os.path.join(essai, "Animations", "Kitsune") if essai else os.path.join(RES, "Common", *ANIM_DIR.split("/"))
    os.makedirs(common, exist_ok=True)
    M = Model()
    nodes = M.json_nodes()
    n = count(nodes)
    assert n <= K.MAX_NODES, n
    with open(os.path.join(common, "Kitsune.blockymodel"), "w", encoding="utf-8") as fh:
        json.dump({"nodes": nodes, "lod": M.lod}, fh, ensure_ascii=False, indent=1)
    sets, used = animation_sets()
    size = A.write_all(anims, used, find(M.nodes, "Tail")["orientation"], M.names, M.hip / M.hip0, HEAD_SCALE)
    print("modele : %d noeuds, texture %dx%d, %d animations (%d Ko)" % (n, M.W, M.H, len(used), size // 1024))
    cells = M.cells()
    only = (sys.argv[-1] if any(c[0] == sys.argv[-1] for c in COLORIS) else COLORIS[0][0]) if essai else None
    for key, label, accent, dark, flame in COLORIS:
        if only and key != only:
            continue
        pal, memo = F.ramps(accent, dark, key == LEGENDAIRE), {}
        png.write(os.path.join(common, "Kitsune_%s.png" % key), M.W, M.H, [[F.resolve(c, pal, memo) for c in row] for row in cells])
        if essai:
            continue
        write_json(os.path.join(RES, "Server", "Models", "Eldanior", "Montures", model_id(key) + ".json"), model_asset(key, accent, sets))
        write_json(os.path.join(RES, "Server", "NPC", "Roles", "Eldanior", "Montures", model_id(key) + ".json"), role(key))
    if not essai:
        print("particules : %d fichiers" % E.write_all(RES, COLORIS))
        write_lang()


if __name__ == "__main__":
    main()
