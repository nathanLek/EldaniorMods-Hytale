"""Kitsune : monture renard a neuf queues, en 8 coloris.

2026-12-13, demande de l'utilisateur (captures d'une boutique de MMO, « Kitsune, Epic Mount, 8 colours, Gold is Legendary ») :
« cree la meme monture et affiche-la dans le shop », puis « ameliore le design, c'est trop simple ». Version maison, sur le
squelette et les animations du renard du jeu (Common/NPC/Beast/Fox) :
  - proportions de monture : pattes allongees, museau plus long, grandes oreilles ;
  - texture entierement peinte ici : chaque face a sa propre zone, peinte d'apres sa position sur le corps (rayures en
    zigzag continues d'une piece a l'autre, pattes qui foncent vers les griffes, maquillage rouge autour des yeux) ;
  - neuf grosses queues en eventail (enfants de l'os Tail), six segments chacune et des franges de fourrure decoupees ;
  - selle laquee : couverture qui pend sur les flancs a volutes d'or, siege, troussequin, haute corne doree recourbee,
    sangle et glands ;
  - corde tressee au cou et gros grelot d'or, pendentif de jade a la joue avec ses glands ;
  - feu follet de la couleur du coloris (particules du modele).

Sorties (src/main/resources) :
  Common/NPC/Eldanior/Montures/Kitsune/Kitsune.blockymodel     un seul modele
  Common/NPC/Eldanior/Montures/Kitsune/Kitsune_<Cle>.png       une texture par coloris (meme rangement)
  Server/Models/Eldanior/Montures/Eldanior_Kitsune_<Cle>.json  apparence (Parent Fox, echelle de monture)
  Server/NPC/Roles/Eldanior/Montures/Eldanior_Kitsune_<Cle>.json  role montable (celui du cheval apprivoise : F = monter)
  + nom dans Server/Languages/en-US/server.lang

Les portraits de la boutique (Eldanior_Visage_Eldanior_Kitsune_<Cle>) viennent de scripts/observateur/gen_visages.py, a
relancer apres celui-ci. Catalogue : gui/tabs/BoutiqueTab.CATALOG (« Kitsune », Montures).

Usage : python3 scripts/montures/gen_kitsune.py [dossier_apercu]
"""
import copy
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, os.path.join(HERE, "..", "ateliers"))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import blocky_kit as K  # noqa: E402
import png  # noqa: E402

RES = os.path.join(ROOT, "src", "main", "resources")
PREVIEW = sys.argv[1] if len(sys.argv) > 1 else None
MODEL_DIR = "NPC/Eldanior/Montures/Kitsune"
FOX_ANIM = "NPC/Beast/Fox/Animations/"
SCALE = 1.9                       # pattes allongees : a 1,9 le dos arrive a hauteur de cheval
SEAT = (0, 15.2, 5)               # noeud Mount-Attachment, repere du bassin : dessus du coussin de la selle
LEG_UPPER, LEG_LOWER = 1.2, 1.4   # allongement des cuisses / bras et des jarrets / avant-bras

LEGENDAIRE = "Or"                 # le coloris legendaire (pelage dore), comme dans la boutique
# Coloris : cle, nom, marques (claires), marques (sombres), feu follet.
COLORIS = [
    ("Vermillon", "Vermillon", (212, 40, 44), (118, 16, 28), "#ff4a3a"),
    ("Or", "Or", (232, 170, 34), (140, 84, 14), "#ffd24a"),
    ("Ambre", "Ambre", (232, 116, 30), (132, 56, 14), "#ff9a3a"),
    ("Sakura", "Sakura", (228, 84, 164), (122, 30, 88), "#ff7ad0"),
    ("Amethyste", "Améthyste", (136, 70, 212), (64, 26, 118), "#b07aff"),
    ("Azur", "Azur", (46, 98, 220), (18, 40, 128), "#4a8aff"),
    ("Jade", "Jade", (32, 180, 186), (10, 92, 104), "#4af0e6"),
    ("Emeraude", "Émeraude", (46, 164, 78), (16, 86, 40), "#5aff8a"),
]

GOLD, GOLD_D, GOLD_L = (226, 172, 62), (132, 84, 26), (255, 232, 150)
NAVY, NAVY_L = (20, 24, 52), (40, 46, 86)
JADE, JADE_D, JADE_L = (70, 176, 110), (24, 96, 60), (190, 245, 200)
WHITE, SHADOW = (249, 250, 254), (196, 202, 222)


def clamp(c):
    return [max(0, min(255, int(round(v)))) for v in c[:3]]


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return [a[i] + (b[i] - a[i]) * t for i in range(3)]


def h01(*v):
    """Bruit deterministe dans [0, 1)."""
    x = 0
    for k in v:
        x = (x * 1103515245 + int(k) * 2654435761 + 12345) & 0x7FFFFFFF
    x ^= x >> 13
    x = (x * 1274126177) & 0x7FFFFFFF
    return (x % 10000) / 10000.0


def luma(c):
    return c[0] * 0.3 + c[1] * 0.59 + c[2] * 0.11


def tri(x):
    """Onde triangle dans [-1, 1], periode 2."""
    f = x % 2.0
    return 2 * f - 1 if f < 1 else 3 - 2 * f


def frac(x):
    return x - math.floor(x)


def qinv(q):
    return {"x": -q["x"], "y": -q["y"], "z": -q["z"], "w": q["w"]}


def find(nodes, name):
    for n in nodes:
        if n["name"] == name:
            return n
        r = find(n.get("children", []), name)
        if r:
            return r
    return None


# ---------------------------------------------------------------------------------------------------------------------
# Noeuds
# ---------------------------------------------------------------------------------------------------------------------
FACES = ("front", "back", "left", "right", "top", "bottom")


def box(name, pos, size, mat, q=K.ID_Q, offset=(0, 0, 0), children=(), faces=FACES, double=False):
    """Boite a 1 px par unite ; mat = peinture (voir paint) ; faces = faces dessinees."""
    sz = [max(1, int(round(s))) for s in size]
    return {"name": name, "position": K.vec(pos), "orientation": K.rq(q),
            "shape": {"type": "box", "offset": K.vec(offset),
                      "stretch": {a: round(size[i] / float(sz[i]), 6) for i, a in enumerate("xyz")},
                      "settings": {"size": {"x": sz[0], "y": sz[1], "z": sz[2]}},
                      "textureLayout": {f: {} for f in faces}, "unwrapMode": "custom", "visible": True,
                      "doubleSided": double, "shadingMode": "standard"},
            "children": list(children), "_mat": mat}


def group(name, pos, children=(), q=K.ID_Q):
    return {"name": name, "position": K.vec(pos), "orientation": K.rq(q),
            "shape": {"type": "none", "offset": K.vec((0, 0, 0)), "stretch": {"x": 1, "y": 1, "z": 1}, "settings": {},
                      "textureLayout": {}, "unwrapMode": "custom", "visible": True, "doubleSided": False,
                      "shadingMode": "standard"},
            "children": list(children)}


# ---------------------------------------------------------------------------------------------------------------------
# Peintures. Une peinture recoit le contexte d'un pixel (ctx) et rend [r, g, b, a] :
#   ctx.face, ctx.i, ctx.j, ctx.w, ctx.h   face et pixel dans la face (j = 0 en haut)
#   ctx.P                                   position du pixel sur le modele au repos (unites, avant SCALE)
#   ctx.orig                                pixel du renard du jeu a cet endroit (None pour les pieces ajoutees)
#   ctx.pal                                 coloris : accent, dark, gold (bool)
#   ctx.R                                   reperes du corps (hauteurs, repere de la tete)
# ---------------------------------------------------------------------------------------------------------------------
class Ctx:
    pass


def fur_base(ctx, shade=0.0):
    """Blanc nacre a grain de fourrure (meches verticales), ombre froide vers le bas."""
    P = ctx.P
    n = (h01(round(P[0] * 2), round(P[1] * 2), round(P[2] * 2)) - 0.5) * 14
    streak = (h01(round(P[0] * 1.5 + P[2] * 1.5), 17) - 0.5) * 10
    c = [WHITE[k] + n + streak for k in range(3)]
    return mix(c, SHADOW, shade)


def stripe(c, s, width, pal, edge=0.07):
    """Bande de couleur (s = frac dans la periode) : coeur accent, bord sombre."""
    if s < width:
        core = mix(pal.accent, pal.dark, 0.15 if s < width * 0.25 or s > width * 0.75 else 0)
        return mix(c, core, 0.95)
    if s < width + edge:
        return mix(c, pal.dark, 0.55)
    return c


def alpha_of(ctx):
    return ctx.orig[3] if ctx.orig is not None else 255


def mat_body(ctx):
    """Tronc : rayures de tigre en zigzag, du dos vers le ventre, plus fines en descendant."""
    R, (x, y, z) = ctx.R, ctx.P
    v = (y - R.belly) / (R.back - R.belly)
    c = fur_base(ctx, 0.35 * max(0.0, 0.5 - v) * 2)
    if ctx.face != "bottom":
        q = (z + 3.6 * tri(y / 4.5) + (h01(round(x), round(y), round(z)) - 0.5) * 0.6) / 15.0
        width = 0.2 * max(0.0, min(1.0, (v - 0.18) / 0.5))
        c = stripe(c, frac(q), width, ctx.pal, 0.04)
    return clamp(c) + [alpha_of(ctx)]


def mat_ruff(ctx):
    """Collerette du cou : blanche, chevrons de couleur pointes vers le bas."""
    x, y, z = ctx.P
    c = fur_base(ctx, 0.1)
    q = (y - 0.45 * abs(x) + 2.5 * tri(z / 3.5)) / 14.0
    c = stripe(c, frac(q), 0.13, ctx.pal, 0.04)
    return clamp(c) + [alpha_of(ctx)]


def mat_leg(ctx):
    """Pattes : bandes en zigzag, puis degrade vers la couleur sombre, griffes claires."""
    R, (x, y, z) = ctx.R, ctx.P
    c = fur_base(ctx, 0.12)
    hi, lo = R.leg * 0.42, R.leg * 0.16
    if y > hi:
        q = (y + 2.2 * tri((x + z) / 3.0)) / 11.0
        c = stripe(c, frac(q), 0.17, ctx.pal, 0.05)
    else:
        t = (hi - y) / (hi - lo)
        sock = mix(ctx.pal.accent, ctx.pal.dark, 0.35 + 0.65 * min(1.0, t))
        sock = [sock[k] + (h01(round(x * 2), round(y * 2), round(z * 2), 3) - 0.5) * 18 for k in range(3)]
        c = mix(c, sock, min(1.0, t * 1.4))
        if t < 1.0 and (frac(y / 1.7 + 0.3 * tri((x + z) / 1.5)) < 0.35):      # bord en meches
            c = mix(c, sock, 0.6)
    if ctx.claws and ctx.face == "front" and ctx.j >= ctx.h - 3 and ctx.i % 4 in (1, 2):
        c = [232, 230, 236]                                                        # griffes
    return clamp(c) + [alpha_of(ctx)]


def head_local(ctx):
    """Coordonnees dans le repere du centre de la tete (x gauche, y haut, z avant)."""
    c, q = ctx.R.head
    d = [ctx.P[k] - c[k] for k in range(3)]
    l = K.qrot(qinv(q), d)
    return l[0] - ctx.R.head_off[0], l[1] - ctx.R.head_off[1], l[2] - ctx.R.head_off[2]


def seg_dist(px, py, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)))
    return math.hypot(px - ax - t * dx, py - ay - t * dy)


def mat_head(ctx):
    """Tete : flamme sur le front, traits rouges sous les yeux et vers les tempes."""
    hx, hy, hz = head_local(ctx)
    ax = abs(hx)
    c = fur_base(ctx, 0.08 if hy > -4 else 0.25)
    pal = ctx.pal
    paint = None
    if ctx.face == "front":
        if hy > 2.5:                                                              # flamme du front
            t = (hy - 2.5) / 8.5
            wdt = 2.8 * math.sin(math.pi * min(1.0, t)) ** 0.7 + 0.4
            if ax < wdt:
                paint = mix(pal.accent, pal.dark, 0.25 if ax > wdt - 0.9 else 0)
        if seg_dist(ax, hy, 3.5, -3.5, 11.5, 2.5) < 1.1 or seg_dist(ax, hy, 9.5, 5.0, 12.0, 8.5) < 0.9:
            paint = pal.accent                                                    # traits sous l'oeil et vers la tempe
    elif ctx.face in ("left", "right"):
        if seg_dist(hz, hy, 12.5, 2.5, 3.0, 7.5) < 1.2 or seg_dist(hz, hy, 9.0, -2.0, 4.0, 0.5) < 0.9:
            paint = pal.accent
        q = (hz * 0.6 + hy + 2 * tri(hz / 3.0)) / 9.0                             # rayures des joues vers l'arriere
        if hz < 1 and frac(q) < 0.2:
            paint = mix(pal.accent, pal.dark, 0.2)
    elif ctx.face == "top":
        if ax < 1.6 and hz > 6:
            paint = pal.accent
        elif frac((hz + 2.5 * tri(hx / 3.5)) / 9.0) < 0.2 and hz < 3:
            paint = mix(pal.accent, pal.dark, 0.2)
    if paint is not None:
        c = mix(c, paint, 0.95)
    return clamp(c) + [alpha_of(ctx)]


def mat_muzzle(ctx):
    """Museau blanc ; la truffe et les levres du renard restent sombres."""
    o = ctx.orig
    if o is not None and luma(o) < 70:
        return [34, 28, 36, o[3]]
    c = fur_base(ctx, 0.05)
    if ctx.face == "top":
        hx, hy, hz = head_local(ctx)
        if abs(hx) < 0.8:
            c = mix(c, ctx.pal.accent, 0.8)                                       # trait sur l'arete du museau
    return clamp(c) + [alpha_of(ctx)]


def mat_teeth(ctx):
    return [246, 244, 236, alpha_of(ctx)]


def mat_eye(ctx):
    """Oeil du renard : pupille gardee, iris dore teinte du coloris."""
    o = ctx.orig
    if o is None or o[3] == 0:
        return [0, 0, 0, 0]
    l = luma(o)
    if l < 60:
        return [20, 14, 18, o[3]]
    if l < 200:
        return clamp(mix(mix(GOLD, ctx.pal.accent, 0.35), GOLD_L, (l - 60) / 280.0)) + [o[3]]
    return list(o)


def mat_eyelid(ctx):
    return clamp(ctx.pal.dark) + [alpha_of(ctx)]


def mat_ear(tip):
    """Oreille : interieur couleur du coloris, pointe sombre."""
    def fn(ctx):
        t = ctx.j / max(1, ctx.h - 1)                                              # 0 en haut
        c = fur_base(ctx, 0.05)
        if tip:
            c = mix(ctx.pal.dark, ctx.pal.accent, 0.2 + 0.5 * t)
        elif ctx.face == "front":
            edge = min(ctx.i, ctx.w - 1 - ctx.i)
            c = mix(c, ctx.pal.accent, 0.7 if edge > 2 else 0.15)
        elif ctx.face == "back":
            c = mix(c, ctx.pal.dark, 0.85 if t < 0.3 else 0)
        return clamp(c) + [alpha_of(ctx)]
    return fn


def mat_fluff(ctx):
    """Meches libres (quads) : blanches, pointes colorees."""
    c = fur_base(ctx, 0.05)
    t = ctx.j / max(1, ctx.h - 1)
    if t > 0.7:
        c = mix(c, ctx.pal.accent, (t - 0.7) / 0.3 * 0.8)
    return clamp(c) + [alpha_of(ctx)]


# --- queues -----------------------------------------------------------------------------------------------------------
TAIL_SEGS = [(8, 8, 7), (12, 11, 9), (14, 13, 10), (15, 13, 10), (14, 12, 10), (11, 10, 9), (8, 7, 8), (5, 5, 7)]
TAIL_CURL = [0, 5, 5, 6, 7, 9, 11, 13]
TAIL_LEN = sum(s[2] for s in TAIL_SEGS)
FIN_SEGS = (2, 3, 4, 5, 6)


def tail_color(ctx, G, across, k):
    """G : position le long de la queue (0 base, 1 pointe) ; across : 0 au milieu, 1 au bord."""
    pal = ctx.pal
    n = (h01(ctx.i, ctx.j, k, ord(ctx.face[0])) - 0.5) * 14
    c = [WHITE[m] + n for m in range(3)]
    c = mix(c, SHADOW, max(0.0, 0.18 - G) * 3)
    s = frac(G * 4.2 + across * 0.45)
    edge = 0.7 - 0.07 * across + 0.025 * tri(across * 4 + k)                    # pointe en flamme (bord dente)
    if G < edge:
        c = stripe(c, s, 0.2, pal, 0.05)
    elif G < edge + 0.03:
        c = mix(c, pal.dark, 0.6)
    else:
        c = mix(pal.accent, pal.dark, min(0.8, (G - edge) / (1.0 - edge) * 0.9))
        c = [c[m] + n * 0.6 for m in range(3)]
    return c


def along(face, i, j, w, h):
    """0 a la base du segment, 1 a son bout (la queue file vers -Z du segment)."""
    if face == "left":
        return 1 - i / max(1, w - 1)
    if face == "right":
        return i / max(1, w - 1)
    if face == "top":
        return 1 - j / max(1, h - 1)
    if face == "bottom":
        return j / max(1, h - 1)
    return 1.0 if face == "back" else 0.0


def mat_tail(k):
    z0 = sum(s[2] for s in TAIL_SEGS[:k])
    L = TAIL_SEGS[k][2]

    def fn(ctx):
        t = along(ctx.face, ctx.i, ctx.j, ctx.w, ctx.h)
        G = (z0 + t * L) / TAIL_LEN
        if ctx.face in ("left", "right"):
            across = abs(ctx.j / max(1, ctx.h - 1) - 0.5) * 2
        else:
            across = abs(ctx.i / max(1, ctx.w - 1) - 0.5) * 2
        if ctx.face in ("front", "back"):
            across = math.hypot(ctx.i / max(1, ctx.w - 1) - 0.5, ctx.j / max(1, ctx.h - 1) - 0.5) * 2
        return clamp(tail_color(ctx, G, across, k)) + [255]
    return fn


def mat_fin(k):
    """Frange de fourrure (boite plate) : feuille a bords dentes, memes couleurs que la queue."""
    z0 = sum(s[2] for s in TAIL_SEGS[:k])
    L = TAIL_SEGS[k][2]

    def fn(ctx):
        t = along(ctx.face, ctx.i, ctx.j, ctx.w, ctx.h)
        G = (z0 + t * L) / TAIL_LEN
        half = (ctx.w - 1) / 2.0
        d = abs(ctx.i - half) / max(1.0, half)
        env = 0.62 + 0.38 * math.sin(math.pi * min(1.0, max(0.0, (G - 0.12) / 0.8)))
        jag = ((ctx.j + (3 if ctx.i > half else 0)) % 4) / 4.0 * 0.32
        if d > env - jag:
            return [0, 0, 0, 0]
        return clamp(tail_color(ctx, G, d, k + 10)) + [255]
    return fn


# --- harnachement -------------------------------------------------------------------------------------------------------
def border(ctx, b=1):
    return ctx.i < b or ctx.j < b or ctx.i >= ctx.w - b or ctx.j >= ctx.h - b


def mat_lacquer(ctx):
    """Laque bleu nuit, liseré d'or, volutes dorees (spirales) sur les grandes faces."""
    i, j, w, h = ctx.i, ctx.j, ctx.w, ctx.h
    c = mix(NAVY, NAVY_L, 0.2 + 0.35 * h01(i, j, 3))
    if border(ctx):
        return clamp(GOLD if (i + j) % 4 else GOLD_D) + [255]
    if border(ctx, 2):
        return clamp(mix(NAVY, GOLD_D, 0.35)) + [255]
    if w >= 9 and h >= 9:
        cell = 9.0
        cx, cy = (math.floor(i / cell) + 0.5) * cell, (math.floor(j / cell) + 0.5) * cell
        flip = 1 if (math.floor(i / cell) + math.floor(j / cell)) % 2 else -1
        r = math.hypot(i + 0.5 - cx, j + 0.5 - cy)
        a = math.atan2(j + 0.5 - cy, (i + 0.5 - cx) * flip)
        if r < 4.2 and abs((r - (a + math.pi) * 0.62) % 2.6 - 1.3) < 0.42:
            c = mix(GOLD, GOLD_L, 0.25)
    return clamp(c) + [255]


def mat_gold(ctx):
    t = ctx.j / max(1, ctx.h - 1)
    c = mix(GOLD_L, GOLD_D, 0.15 + t * 0.7) if ctx.face != "top" else mix(GOLD_L, GOLD, 0.3)
    if (ctx.i + 2 * ctx.j) % 7 == 0:
        c = mix(c, GOLD_L, 0.5)
    if border(ctx):
        c = mix(c, GOLD_D, 0.45)
    return clamp(c) + [255]


def mat_bell(ctx):
    c = mat_gold(ctx)
    i, j, w, h = ctx.i, ctx.j, ctx.w, ctx.h
    if ctx.face == "front":
        if j == h - 3 and 1 <= i < w - 1:
            c = [70, 40, 16, 255]                                                  # fente
        if j in (h // 2 - 2, h // 2 - 1) and i in ((w - 1) // 2, w // 2):
            c = [70, 40, 16, 255]                                                  # trou
    if j == h // 3 and ctx.face in ("front", "back", "left", "right"):
        c = clamp(GOLD_D) + [255]                                                  # cerclage
    return c


def mat_cushion(ctx):
    pal = ctx.pal
    c = mix(pal.accent, pal.dark, 0.25 + 0.25 * h01(ctx.i, ctx.j, 5))
    if (ctx.i + ctx.j) % 5 == 0 or (ctx.i - ctx.j) % 5 == 0:
        c = mix(c, GOLD, 0.55)                                                     # brocart
    if border(ctx):
        c = mix(c, GOLD_D, 0.6)
    return clamp(c) + [255]


def mat_rope(ctx):
    """Corde tressee blanc et couleur (torsade en diagonale)."""
    k = (ctx.i + ctx.j) % 6
    c = [246, 242, 232] if k < 3 else ctx.pal.accent
    if k in (2, 5):
        c = mix(c, [30, 20, 24], 0.35)
    return clamp(c) + [255]


def mat_cord(ctx):
    c = mix(ctx.pal.accent, ctx.pal.dark, 0.15 + 0.3 * ((ctx.i + ctx.j) % 3) / 2.0)
    return clamp(c) + [255]


def mat_tassel(ctx):
    """Gland : fils verticaux, plus sombres vers le bas."""
    t = ctx.j / max(1, ctx.h - 1)
    c = mix(ctx.pal.accent, ctx.pal.dark, 0.1 + 0.55 * t)
    if ctx.i % 2:
        c = mix(c, ctx.pal.dark, 0.3)
    return clamp(c) + [255]


def mat_jade(ctx):
    t = (ctx.i + ctx.j) / max(1.0, ctx.w + ctx.h - 2)
    c = mix(JADE_L, JADE_D, t)
    if border(ctx):
        c = mix(GOLD, GOLD_D, 0.3)                                                 # monture d'or
    elif abs(ctx.i - ctx.j) < 1 and t < 0.5:
        c = mix(c, [255, 255, 255], 0.5)                                           # reflet
    return clamp(c) + [255]


# ---------------------------------------------------------------------------------------------------------------------
# Geometrie
# ---------------------------------------------------------------------------------------------------------------------
BODY = {"Pelvis", "Chest"}
RUFF = {"Neck"}
LEGS = {"%s-%s" % (s, p) for s in "LR" for p in ("Thigh", "Calf", "Heel", "Foot", "Arm", "Forearm", "Hand")}
CLAWS = {"L-Foot", "R-Foot", "L-Hand", "R-Hand"}
FLUFF = {"Front-Hair", "Neck-Hair-R", "Neck-Hair-L", "Head-Hair-Top", "Head-Hair-Top2", "Head-Hair-L", "Head-Hair-R"}
MATS = {"Head": mat_head, "Nose": mat_muzzle, "Jaw": mat_muzzle, "Teeth-Top": mat_teeth, "L-Eye": mat_eye, "R-Eye": mat_eye,
        "L-Eyelid": mat_eyelid, "R-Eyelid": mat_eyelid, "L-Ear": mat_ear(False), "R-Ear": mat_ear(False),
        "L-Ear2": mat_ear(True), "R-Ear2": mat_ear(True)}


def lengthen(node, f, child=None):
    """Allonge un os de patte selon son Y local (forme et position de l'os enfant de la chaine)."""
    s = node["shape"]
    s["settings"]["size"]["y"] = int(round(s["settings"]["size"]["y"] * f))
    s["offset"]["y"] = round(s["offset"]["y"] * f, 4)
    if child is not None:
        child["position"]["y"] = round(child["position"]["y"] * f, 4)


def resize(node, axis, add, offset_add=0.0, pos_add=0.0):
    s = node["shape"]
    s["settings"]["size"][axis] += add
    s["offset"][axis] = round(s["offset"][axis] + offset_add, 4)
    node["position"][axis] = round(node["position"][axis] + pos_add, 4)


def tails(tail):
    """Neuf queues en eventail, enfants de l'os Tail ; orientations voulues dans le repere du bassin."""
    qt = tail["orientation"]
    center = (tail["position"]["x"], tail["position"]["y"], tail["position"]["z"] + tail["shape"]["offset"]["z"])
    out = []
    for k in range(9):
        s = (k - 4) / 4.0                                     # -1 .. 1
        yaw = s * 78
        pitch = 34 - abs(s) ** 1.2 * 22 + (12 if k % 2 else 0)
        qd = K.qmul(K.q_axis((0, 1, 0), yaw), K.q_axis((1, 0, 0), pitch))
        base_p = (math.sin(math.radians(-yaw)) * 4, 3 + (2.5 if k % 2 else 0), -11 - math.cos(math.radians(yaw)) * 2)
        rel = K.qrot(qinv(qt), tuple(base_p[m] - center[m] for m in range(3)))
        # chaine de segments, du bout vers la base
        child = None
        for m in range(len(TAIL_SEGS) - 1, -1, -1):
            sx, sy, sz = TAIL_SEGS[m]
            kids = [child] if child else []
            if m in FIN_SEGS:
                kids.append(box("Kitsune_Q%d_Frange%d" % (k, m), (0, 0.5, 0), (sx * 1.9, 1, sz * 1.15), mat_fin(m),
                                faces=("top", "bottom")))
            twist = (h01(k, m, 9) - 0.5) * 8
            q = K.qmul(K.q_axis((1, 0, 0), TAIL_CURL[m]), K.q_axis((0, 1, 0), twist)) if m else K.qmul(qinv(qt), qd)
            pos = rel if m == 0 else (0, 0, -TAIL_SEGS[m - 1][2] / 2.0)
            child = box("Kitsune_Q%d_%d" % (k, m), pos, (sx, sy, sz), mat_tail(m), q=q, offset=(0, 0, -sz / 2.0),
                        children=kids)
        out.append(child)
    return out


def tassel(name, pos, length=4):
    """Cordon, perle d'or et gland qui pendent (le cordon part de pos)."""
    t = box(name + "_Gland", (0, -2.5, 0), (2.6, 5, 2.6), mat_tassel)
    b = box(name + "_Perle", (0, -length / 2.0 - 1, 0), (2.2, 2, 2.2), mat_gold, children=[t])
    return box(name, pos, (1, length, 1), mat_cord, offset=(0, -length / 2.0, 0), children=[b])


def harness(pelvis):
    """Selle et harnais, repere du centre du bassin (dos a y = 11,4 ; avant = +Z)."""
    curl2 = box("Kitsune_Corne_Bout", (0, 3, 1.5), (4, 4, 4), mat_gold, q=K.q_axis((1, 0, 0), -40))
    curl1 = box("Kitsune_Corne_Courbe", (0, 5.5, 0.5), (4.2, 6, 3.6), mat_gold, q=K.q_axis((1, 0, 0), -38), children=[curl2])
    horn = box("Kitsune_Corne", (0, 18.5, 12.5), (5, 9, 4), mat_gold, children=[curl1])
    cantle_l = box("Kitsune_Troussequin_Volute_G", (8.5, 2.5, 0), (3, 3, 3), mat_gold)
    cantle_r = box("Kitsune_Troussequin_Volute_D", (-8.5, 2.5, 0), (3, 3, 3), mat_gold)
    cantle = box("Kitsune_Troussequin", (0, 16.8, -3.5), (17, 5.5, 2.6), mat_lacquer, q=K.q_axis((1, 0, 0), -12),
                 children=[cantle_l, cantle_r])
    parts = [
        box("Kitsune_Couverture", (0, 11.9, 5), (23, 1, 25), mat_lacquer),
        box("Kitsune_Couverture_G", (12.0, 2.2, 5), (1.2, 20, 25), mat_lacquer),
        box("Kitsune_Couverture_D", (-12.0, 2.2, 5), (1.2, 20, 25), mat_lacquer),
        box("Kitsune_Siege", (0, 13.4, 5), (17, 2, 17), mat_lacquer),
        box("Kitsune_Coussin", (0, 14.7, 4.5), (14, 1, 12), mat_cushion),
        cantle, horn,
        box("Kitsune_Sangle", (0, -11.9, 4), (21, 1.4, 3), mat_rope),
        box("Kitsune_Sangle_G", (10.6, -9.9, 4), (1.4, 3.6, 3), mat_rope),
        box("Kitsune_Sangle_D", (-10.6, -9.9, 4), (1.4, 3.6, 3), mat_rope),
        tassel("Kitsune_Gland_AvG", (12.8, -7.6, 16.5), 3),
        tassel("Kitsune_Gland_AvD", (-12.8, -7.6, 16.5), 3),
        tassel("Kitsune_Gland_ArG", (12.8, -7.6, -6.5), 3),
        tassel("Kitsune_Gland_ArD", (-12.8, -7.6, -6.5), 3),
        group("Mount-Attachment", SEAT),
    ]
    pelvis["children"] += parts


def collar(chest):
    """Corde tressee a la base du cou et gros grelot (repere du centre du poitrail)."""
    st, sz = chest["shape"]["stretch"], chest["shape"]["settings"]["size"]
    hx, hy, hz = sz["x"] * abs(st["x"]) / 2.0, sz["y"] * abs(st["y"]) / 2.0, sz["z"] * abs(st["z"]) / 2.0
    zc = hz - 4
    knot = box("Kitsune_Noeud", (0, 6.5, 0), (5, 3, 3), mat_cord, children=[
        box("Kitsune_Noeud_Cordon", (0, 3, 0), (1.2, 4, 1.2), mat_cord, offset=(0, 1.5, 0))])
    bell_rim = box("Kitsune_Grelot_Bord", (0, -4, 0), (11.5, 2, 11.5), mat_gold)
    bell = box("Kitsune_Grelot", (0, -14, hz + 7), (10, 10, 10), mat_bell, children=[knot, bell_rim])
    chest["children"] += [
        box("Kitsune_Corde_Haut", (0, hy + 1.5, zc), (hx * 2 + 5, 4, 5), mat_rope),
        box("Kitsune_Corde_Bas", (0, -hy - 1.5, zc), (hx * 2 + 5, 4, 5), mat_rope),
        box("Kitsune_Corde_G", (hx + 2, 0, zc), (4, hy * 2 + 3, 5), mat_rope),
        box("Kitsune_Corde_D", (-hx - 2, 0, zc), (4, hy * 2 + 3, 5), mat_rope),
        bell,
        tassel("Kitsune_Gland_Grelot_G", (4, -9, hz + 9.5), 4),
        tassel("Kitsune_Gland_Grelot_D", (-4, -9, hz + 9.5), 4),
    ]


def jade(head):
    """Pendentif de jade sur la joue gauche, avec deux glands (repere du centre de la tete)."""
    st, sz = head["shape"]["stretch"], head["shape"]["settings"]["size"]
    hx = sz["x"] * abs(st["x"]) / 2.0
    stone = box("Kitsune_Jade", (hx + 1, -3, 7), (1.6, 5.5, 5.5), mat_jade, q=K.q_axis((1, 0, 0), 45))
    head["children"] += [
        stone,
        tassel("Kitsune_Jade_Gland_1", (hx + 1.2, -6.8, 8.5), 5),
        tassel("Kitsune_Jade_Gland_2", (hx + 1.2, -6.8, 5.5), 7),
    ]


def faces_world(roots):
    """[(noeud, cles de textureLayout, coins (4), w, h)] : coins dans l'ordre des UV (haut-gauche, haut-droit, bas-droit,
    bas-gauche), comme blocky_kit.collect."""
    out = []

    def walk(node, origin, q):
        p = K.qrot(q, (node["position"]["x"], node["position"]["y"], node["position"]["z"]))
        c = tuple(origin[i] + p[i] for i in range(3))
        q2 = K.qmul(q, node["orientation"])
        s = node["shape"]
        if s["type"] in ("box", "quad"):
            st = (s["stretch"]["x"], s["stretch"]["y"], s["stretch"]["z"])
            off = (s["offset"]["x"], s["offset"]["y"], s["offset"]["z"])
            size = s["settings"]["size"]

            def world(v):
                r = K.qrot(q2, (off[0] + v[0] * st[0], off[1] + v[1] * st[1], off[2] + v[2] * st[2]))
                return tuple(c[i] + r[i] for i in range(3))

            hx, hy, hz = size.get("x", 0) / 2.0, size.get("y", 0) / 2.0, size.get("z", 0) / 2.0
            if s["type"] == "quad":
                nrm = s["settings"].get("normal", "+Z")
                f = {"+Z": "front", "-Z": "back", "+X": "right", "-X": "left", "+Y": "top", "-Y": "bottom"}[nrm]
                if f in ("right", "left"):
                    hx, hz = 0, size.get("x", 0) / 2.0
                elif f in ("top", "bottom"):
                    hy, hz = 0, size.get("y", 0) / 2.0
                else:
                    hz = 0
                out.append((node, list(s["textureLayout"].keys()), [world(v) for v in K.FACE_VERTS[f](hx, hy, hz)],
                            size.get("x", 0), size.get("y", 0)))
            else:
                for f in s["textureLayout"]:
                    da, db = K.FACE_DIMS[f]
                    w, h = size[da], size[db]
                    if w and h:
                        out.append((node, [f], [world(v) for v in K.FACE_VERTS[f](hx, hy, hz)], w, h))
        o = s["offset"]
        r = K.qrot(q2, (o["x"], o["y"], o["z"]))
        base = tuple(c[i] + r[i] for i in range(3))
        for ch in node.get("children", []):
            walk(ch, base, q2)

    for n in roots:
        walk(n, (0, 0, 0), K.ID_Q)
    return out


def min_y(roots):
    return min(v[1] for _, _, vs, _, _ in faces_world(roots) for v in vs)


class Model:
    """Geometrie du Kitsune (la meme pour tous les coloris) et rangement de sa texture."""

    def __init__(self):
        fox = K.model("NPC/Beast/Fox/Models/Model.blockymodel")
        self.lod = fox.get("lod", "auto")
        self.src = K.texture("NPC/Beast/Fox/Models/Texture.png")
        nodes = copy.deepcopy(fox["nodes"])
        ground = min_y(nodes)

        def mark(n):                                          # layout et taille d'origine (lecture du renard du jeu)
            s = n["shape"]
            if s["type"] in ("box", "quad"):
                n["_orig"] = (copy.deepcopy(s["textureLayout"]), dict(s["settings"]["size"]))
            for c in n.get("children", []):
                mark(c)
        for n in nodes:
            mark(n)

        # proportions de monture
        for sd in "LR":
            f = lambda p: find(nodes, "%s-%s" % (sd, p))      # noqa: E731
            lengthen(f("Thigh"), LEG_UPPER, f("Calf"))
            lengthen(f("Calf"), LEG_LOWER, f("Heel"))
            lengthen(f("Heel"), LEG_LOWER, f("Foot"))
            lengthen(f("Arm"), LEG_UPPER, f("Forearm"))
            lengthen(f("Forearm"), LEG_LOWER, f("Hand"))
            resize(f("Ear"), "y", 3, 1.5)
            f("Ear2")["position"]["y"] += 1.5
            resize(f("Ear2"), "y", 4, 2.0)
        resize(find(nodes, "Nose"), "z", 4, 2.0)
        resize(find(nodes, "Jaw"), "z", 3, 1.5)
        pelvis = find(nodes, "Pelvis")
        pelvis["position"]["y"] = round(pelvis["position"]["y"] + ground - min_y(nodes), 3)   # pattes au sol

        # queue d'origine : os gardes (animations), sans forme ; neuf queues sur l'os Tail
        for n in ("Tail", "Tail2", "Tail3", "Tail-End", "Tail-End2"):
            sh = find(nodes, n)["shape"]
            sh["type"], sh["textureLayout"] = "none", {}
            find(nodes, n).pop("_orig", None)
        tail = find(nodes, "Tail")
        tail["children"] += tails(tail)
        harness(pelvis)
        collar(find(nodes, "Chest"))
        jade(find(nodes, "Head"))

        # ids
        ids = [0]

        def number(n):
            ids[0] += 1
            n["id"] = str(ids[0])
            for c in n.get("children", []):
                number(c)
        for n in nodes:
            number(n)
        self.nodes = nodes

        # reperes du corps (repos, unites du modele)
        root = {"name": "R", "position": K.vec((0, 0, 0)), "orientation": K.ID_Q,
                "shape": {"type": "none", "offset": K.vec((0, 0, 0))}, "children": nodes}
        self.R = Ctx()
        pc, _ = K.frame_of(root, "Pelvis")
        pst = pelvis["shape"]["stretch"]["y"] * pelvis["shape"]["settings"]["size"]["y"] / 2.0
        self.R.back, self.R.belly = pc[1] + pst, pc[1] - pst
        self.R.leg = self.R.belly + 2
        self.R.head = K.frame_of(root, "Head")
        o = find(nodes, "Head")["shape"]["offset"]
        self.R.head_off = (o["x"], o["y"], o["z"])

        # une zone de texture par face, rangee en etageres
        self.faces = faces_world(nodes)
        order = sorted(range(len(self.faces)), key=lambda k: (-self.faces[k][4], -self.faces[k][3]))
        W = 256
        x = y = row = 0
        self.rects = {}
        for k in order:
            w, h = int(self.faces[k][3]), int(self.faces[k][4])
            if x + w > W:
                x, y, row = 0, y + row, 0
            self.rects[k] = (x, y)
            x += w
            row = max(row, h)
        self.W, self.H = W, max(32, (y + row + 31) // 32 * 32)
        for k, (node, keys, _, w, h) in enumerate(self.faces):
            for key in keys:
                node["shape"]["textureLayout"][key] = {"offset": {"x": self.rects[k][0], "y": self.rects[k][1]},
                                                       "mirror": {"x": False, "y": False}, "angle": 0}

    def material(self, node):
        if "_mat" in node:
            return node["_mat"], False
        name = node["name"]
        if name in BODY:
            return mat_body, False
        if name in RUFF:
            return mat_ruff, False
        if name in LEGS:
            return mat_leg, name in CLAWS
        if name in FLUFF:
            return mat_fluff, False
        if name in MATS:
            return MATS[name], False
        raise SystemExit("noeud sans peinture : " + name)

    def orig(self, node, key, a, b):
        """Pixel du renard du jeu au point (a, b) de la face (fractions), lu avec son ancien rangement."""
        if "_orig" not in node:
            return None
        layout, size = node["_orig"]
        e = layout.get(key)
        if not e:
            return None
        if node["shape"]["type"] == "quad":
            w, h = size.get("x", 0), size.get("y", 0)
        else:
            da, db = K.FACE_DIMS[key]
            w, h = size[da], size[db]
        t = K.uv_corners(e, w, h)
        u = t[0][0] + a * (t[1][0] - t[0][0]) + b * (t[3][0] - t[0][0])
        v = t[0][1] + a * (t[1][1] - t[0][1]) + b * (t[3][1] - t[0][1])
        SH, SW = len(self.src), len(self.src[0])
        return self.src[min(SH - 1, max(0, int(v)))][min(SW - 1, max(0, int(u)))]

    def paint(self, pal):
        img = [[[0, 0, 0, 0] for _ in range(self.W)] for _ in range(self.H)]
        ctx = Ctx()
        ctx.pal, ctx.R = pal, self.R
        for k, (node, keys, vs, w, h) in enumerate(self.faces):
            fn, claws = self.material(node)
            ctx.claws = claws
            ctx.face, ctx.w, ctx.h = keys[0], int(w), int(h)
            x0, y0 = self.rects[k]
            for j in range(ctx.h):
                for i in range(ctx.w):
                    a, b = (i + 0.5) / ctx.w, (j + 0.5) / ctx.h
                    ctx.i, ctx.j = i, j
                    ctx.P = tuple(vs[0][m] + a * (vs[1][m] - vs[0][m]) + b * (vs[3][m] - vs[0][m]) for m in range(3))
                    ctx.orig = self.orig(node, keys[0], a, b)
                    img[y0 + j][x0 + i] = fn(ctx)
        if pal.gold:                                          # pelage dore : les blancs prennent une teinte d'or pale
            for row in img:
                for p in row:
                    if p[3] and max(p[:3]) - min(p[:3]) < 40 and luma(p) > 140:
                        p[:3] = clamp(mix(p, [255, 224, 146], 0.45))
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


def model_asset(key, flame):
    return {
        "$Comment": "Kitsune %s : monture renard a neuf queues. Genere par scripts/montures/gen_kitsune.py." % key,
        "Parent": "Fox",
        "Model": MODEL_DIR + "/Kitsune.blockymodel",
        "Texture": "%s/Kitsune_%s.png" % (MODEL_DIR, key),
        "MinScale": SCALE,
        "MaxScale": SCALE,
        "Icon": "Icons/ModelsGenerated/Fox.png",
        # animations que le role du cheval demande et que le renard n'a pas (avertissements au chargement)
        "AnimationSets": {
            "HurtHeavy": {"Animations": [{"Animation": FOX_ANIM + "Damage/Hurt.blockyanim", "BlendingDuration": 0.1, "Looping": False,
                                          "SoundEventId": "SFX_Fox_Hurt"}]},
            "Eat": {"Animations": [{"Animation": FOX_ANIM + "Default/Crouch_Walk.blockyanim", "Speed": 2}]},
            "Curious": {"Animations": [{"Animation": FOX_ANIM + "Flavor/Tilt_Head.blockyanim"}]},
        },
        "Particles": [
            {"SystemId": "Fire_Blue", "TargetNodeName": "Tail", "Color": flame, "Scale": 0.55,
             "PositionOffset": {"X": 0, "Y": 0.35, "Z": -0.35}},
        ],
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
    common = os.path.join(RES, "Common", *MODEL_DIR.split("/"))
    os.makedirs(common, exist_ok=True)
    M = Model()
    nodes = M.json_nodes()
    n = count(nodes)
    assert n <= K.MAX_NODES, n
    with open(os.path.join(common, "Kitsune.blockymodel"), "w", encoding="utf-8") as fh:
        json.dump({"nodes": nodes, "lod": M.lod}, fh, ensure_ascii=False, indent=1)
    print("modele : %d noeuds, texture %dx%d" % (n, M.W, M.H))
    root = {"id": "0", "name": "R", "position": K.vec((0, 0, 0)), "orientation": K.ID_Q,
            "shape": {"type": "none", "offset": K.vec((0, 0, 0)), "stretch": {"x": 1, "y": 1, "z": 1}, "settings": {},
                      "textureLayout": {}}, "children": nodes}
    frames, thumbs = [], []
    for key, label, accent, dark, flame in COLORIS:
        pal = Ctx()
        pal.accent, pal.dark, pal.gold = accent, dark, key == LEGENDAIRE
        atlas = M.paint(pal)
        png.write(os.path.join(common, "Kitsune_%s.png" % key), M.W, M.H, atlas)
        write_json(os.path.join(RES, "Server", "Models", "Eldanior", "Montures", model_id(key) + ".json"), model_asset(key, flame))
        write_json(os.path.join(RES, "Server", "NPC", "Roles", "Eldanior", "Montures", model_id(key) + ".json"), role(key))
        if PREVIEW:
            if key == COLORIS[0][0]:
                frames = [K.render_node(root, atlas, 400, y, p) for y, p in ((35, 16), (100, 8), (200, 22), (290, 14),
                                                                              (0, 6), (60, -6), (170, 40), (250, 4))]
            thumbs.append(K.render_node(root, atlas, 260, 35, 16))
    write_lang()
    if PREVIEW:
        os.makedirs(PREVIEW, exist_ok=True)
        K.sheet(os.path.join(PREVIEW, "kitsune_vues.png"), frames, 400)
        K.sheet(os.path.join(PREVIEW, "kitsune_coloris.png"), thumbs, 260)
        print("apercus :", PREVIEW)


if __name__ == "__main__":
    main()
