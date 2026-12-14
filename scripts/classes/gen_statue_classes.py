"""Statue des Classes (Bench_Class_System) : modele unique construit piece par piece, a la place du Banc des Souvenirs vanilla.

Une Gardienne des Voies en marbre, encapuchonnee et sans visage (deux yeux de lumiere), tient a hauteur de poitrine un orbe
de cristal qui flotte et tourne. Derriere elle, une aureole d'or porte les cinq medaillons des classes de base :
Guerrier (epee), Mage (baton), Archer (arc), Assassin (dagues croisees), Marchand (piece). Socle a gradins en marbre, bandeau
de runes sur la face avant.

Echelle des blocs : 32 unites = 1 bloc. Origine = centre bas du bloc pose ; +Z = face vers le joueur. Emprise au sol 1x1,
aureole large de 2 blocs, hauteur ~3 blocs (comme Statue_Large). Hitbox en blocs depuis le coin du bloc : (x + 16) / 32.

Animation au repos (en boucle) : l'orbe monte, descend et tourne sur lui-meme.

Usage : python3 scripts/classes/gen_statue_classes.py <src/main/resources> [dossier_apercu]
"""
import json, math, os, random, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
sys.path.insert(0, os.path.join(HERE, "..", "minerai"))
import png  # noqa: E402
from vanilla_assets import vanilla  # noqa: E402

RES = sys.argv[1]
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
COMMON = os.path.join(RES, "Common")
SERVER = os.path.join(RES, "Server")
ATLAS_W = 256
MODEL = "Blocks/Eldanior/Statue_Classes"

FACE_LIGHT = {"front": 1.0, "back": 0.8, "left": 0.88, "right": 0.88, "top": 1.1, "bottom": 0.55}
WHITE = (255, 252, 240)
GOLD = (255, 214, 110)
GOLD_DARK = (170, 120, 50)
CYAN = (130, 230, 245)
BLUE = (60, 120, 220)

# Classes de base : (nom du noeud, angle sur l'aureole, couleur sombre du medaillon, couleur vive du symbole)
CLASSES = (
    ("Guerrier", 90, (110, 26, 22), (255, 110, 80)),
    ("Mage", 162, (40, 34, 120), (150, 150, 255)),
    ("Archer", 234, (26, 82, 30), (140, 235, 110)),
    ("Assassin", 306, (60, 22, 80), (205, 120, 255)),
    ("Marchand", 18, (110, 76, 14), (255, 216, 90)),
)


def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


_rng = random.Random(11)
_grid = [[_rng.random() for _ in range(64)] for _ in range(64)]


def noise(x, y):
    ix, iy = math.floor(x), math.floor(y)
    fx, fy = x - ix, y - iy
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b = _grid[iy & 63][ix & 63], _grid[iy & 63][(ix + 1) & 63]
    c, d = _grid[(iy + 1) & 63][ix & 63], _grid[(iy + 1) & 63][(ix + 1) & 63]
    return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy


_tiles = {}


def tile(name):
    if name not in _tiles:
        _tiles[name] = vanilla("Common/BlockTextures/%s.png" % name)[2]
    return _tiles[name]


# ---------------------------------------------------------------------------------------------------------------------
# Matieres : paint(face, w, h, (x, y, z) coin bas de la boite) -> image
# ---------------------------------------------------------------------------------------------------------------------
def world_uv(face, i, j, w, h, o):
    x, y, z = o
    if face == "front":
        return x + i, -(y + h) + j
    if face == "back":
        return -(x + w) + i, -(y + h) + j
    if face in ("left", "right"):
        return z + i, -(y + h) + j
    return x + i, z + j


def material(name, top=None, light=1.0, edge=0.86, tint=None):
    """Texture vanilla de bloc posee en coordonnees du monde ; tint rapproche la couleur d'une teinte (marbre plus blanc)."""
    def paint(face, w, h, o):
        tex = tile(top if top and face in ("top", "bottom") else name)
        th, tw = len(tex), len(tex[0])
        img = []
        for j in range(h):
            row = []
            for i in range(w):
                u, v = world_uv(face, i, j, w, h, o)
                p = tex[int(v) % th][int(u) % tw]
                if tint:
                    p = mix(p, tint[0], tint[1])
                k = FACE_LIGHT[face] * light
                if face not in ("top", "bottom"):
                    k *= 1.06 - 0.16 * (j + 0.5) / h
                if min(i, j, w - 1 - i, h - 1 - j) == 0 and min(w, h) > 3:
                    k *= edge
                row.append([clamp(p[0] * k), clamp(p[1] * k), clamp(p[2] * k), 255])
            img.append(row)
        return img
    return paint


def gold_metal(light=1.0):
    def paint(face, w, h, o):
        img = []
        for j in range(h):
            row = []
            for i in range(w):
                u, v = world_uv(face, i, j, w, h, o)
                t = noise(u * 0.3, v * 0.3)
                c = mix(GOLD_DARK, GOLD, 0.3 + 0.7 * t)
                k = FACE_LIGHT[face] * light * (1.06 - 0.14 * (j + 0.5) / h)
                row.append([clamp(c[0] * k), clamp(c[1] * k), clamp(c[2] * k), 255])
            img.append(row)
        return img
    return paint


def flat(color, light=1.0, grain=0.12):
    def paint(face, w, h, o):
        img = []
        for j in range(h):
            row = []
            for i in range(w):
                k = FACE_LIGHT[face] * light * (1 - grain / 2 + grain * noise(i * 0.5 + o[0], j * 0.5 + o[2]))
                row.append([clamp(color[0] * k), clamp(color[1] * k), clamp(color[2] * k), 255])
            img.append(row)
        return img
    return paint


def glow(color):
    """Matiere lumineuse (fullbright) : coeur plus clair, bords dans la couleur."""
    def paint(face, w, h, o):
        img = []
        for j in range(h):
            row = []
            for i in range(w):
                d = max(abs((i + 0.5) / w - 0.5), abs((j + 0.5) / h - 0.5)) * 2
                c = mix(mix(color, WHITE, 0.45), color, d)
                row.append([clamp(c[0]), clamp(c[1]), clamp(c[2]), 255])
            img.append(row)
        return img
    return paint


def crystal(face, w, h, o):
    return [[[clamp(mix(BLUE, CYAN, noise(i * 0.6 + 3, j * 0.6) * 1.3)[k]) for k in range(3)] + [255] for i in range(w)] for j in range(h)]


def runes(face, w, h, o):
    """Bandeau de pierre sombre grave de runes d'or et de cyan."""
    img = [[[30, 30, 40, 255] for _ in range(w)] for _ in range(h)]
    if face != "front":
        return img
    rnd = random.Random(8)
    for x in range(1, w - 3, 4):
        for _ in range(2):
            x0, y0 = x + rnd.randint(0, 2), rnd.randint(0, max(0, h - 1))
            dx, dy = rnd.choice(((1, 0), (0, 1), (1, 1), (1, -1)))
            for k in range(rnd.randint(2, 3)):
                xx, yy = x0 + dx * k, y0 + dy * k
                if 0 <= yy < h and 0 <= xx < w:
                    img[yy][xx][:3] = list(CYAN if rnd.random() < 0.35 else GOLD)
    return img


# ---------------------------------------------------------------------------------------------------------------------
# Construction du modele
# ---------------------------------------------------------------------------------------------------------------------
ID_Q = {"x": 0, "y": 0, "z": 0, "w": 1}


def q_axis(axis, deg):
    s, c = math.sin(math.radians(deg) / 2), math.cos(math.radians(deg) / 2)
    return {"x": axis[0] * s, "y": axis[1] * s, "z": axis[2] * s, "w": c}


def qmul(a, b):
    return {"w": a["w"] * b["w"] - a["x"] * b["x"] - a["y"] * b["y"] - a["z"] * b["z"],
            "x": a["w"] * b["x"] + a["x"] * b["w"] + a["y"] * b["z"] - a["z"] * b["y"],
            "y": a["w"] * b["y"] - a["x"] * b["z"] + a["y"] * b["w"] + a["z"] * b["x"],
            "z": a["w"] * b["z"] + a["x"] * b["y"] - a["y"] * b["x"] + a["z"] * b["w"]}


def qrot(q, v):
    u = (q["x"], q["y"], q["z"])
    c1 = (u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0])
    c2 = (u[1] * c1[2] - u[2] * c1[1], u[2] * c1[0] - u[0] * c1[2], u[0] * c1[1] - u[1] * c1[0])
    return tuple(v[i] + 2 * (q["w"] * c1[i] + c2[i]) for i in range(3))


def vec(v):
    return {"x": round(v[0], 3), "y": round(v[1], 3), "z": round(v[2], 3)}


def round_q(q):
    return {k: round(q[k], 6) for k in "xyzw"}


class Atlas:
    def __init__(self):
        self.x = self.y = self.row = 0
        self.blits = []
        self.ids = 0
        self.cache = {}

    def put(self, img):
        key = repr(img)                                   # faces identiques (symboles, anneau) : une seule place dans l'atlas
        if key in self.cache:
            return self.cache[key]
        h, w = len(img), len(img[0])
        if self.x + w > ATLAS_W:
            self.x, self.y, self.row = 0, self.y + self.row + 1, 0
        pos = (self.x, self.y)
        self.blits.append((pos, img))
        self.x += w + 1
        self.row = max(self.row, h)
        self.cache[key] = pos
        return pos

    def texture(self):
        H = (self.y + self.row + 31) // 32 * 32
        tex = [[[0, 0, 0, 0] for _ in range(ATLAS_W)] for _ in range(H)]
        for (x0, y0), img in self.blits:
            for y, row in enumerate(img):
                for x, c in enumerate(row):
                    tex[y0 + y][x0 + x] = list(c)
        return ATLAS_W, H, tex

    def nid(self):
        self.ids += 1
        return str(self.ids)


atlas = Atlas()


def uv(pos):
    return {"offset": {"x": pos[0], "y": pos[1]}, "mirror": {"x": False, "y": False}, "angle": 0}


def box(name, center, size, paint, q=ID_Q, fullbright=False):
    sx, sy, sz = [max(1, int(round(s))) for s in size]
    o = (int(round(center[0] - size[0] / 2.0)), int(round(center[1] - size[1] / 2.0)), int(round(center[2] - size[2] / 2.0)))
    dims = {"front": (sx, sy), "back": (sx, sy), "left": (sz, sy), "right": (sz, sy), "top": (sx, sz), "bottom": (sx, sz)}
    stretch = {"x": size[0] / float(sx), "y": size[1] / float(sy), "z": size[2] / float(sz)}
    layout = {f: uv(atlas.put(paint(f, w, h, o))) for f, (w, h) in dims.items()}
    return {"id": atlas.nid(), "name": name, "position": vec(center), "orientation": round_q(q),
            "shape": {"type": "box", "offset": vec((0, 0, 0)), "stretch": {k: round(v, 4) for k, v in stretch.items()}, "settings": {"size": {"x": sx, "y": sy, "z": sz}},
                      "textureLayout": layout, "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "fullbright" if fullbright else "flat"},
            "children": []}


def group(name, pos, children, q=ID_Q):
    return {"id": atlas.nid(), "name": name, "position": vec(pos), "orientation": round_q(q),
            "shape": {"type": "none", "offset": vec((0, 0, 0)), "stretch": {"x": 1, "y": 1, "z": 1}, "settings": {}, "textureLayout": {},
                      "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "flat"},
            "children": list(children)}


def rod(name, a, b, thick, paint, fullbright=False, depth=None):
    """Barre de a vers b. En 2D (a et b dans le plan XY, meme z) la barre tourne autour de Z ; sinon autour de l'axe horizontal."""
    d = [b[i] - a[i] for i in range(3)]
    L = math.sqrt(sum(c * c for c in d))
    mid = tuple((a[i] + b[i]) / 2.0 for i in range(3))
    if abs(d[2]) < 1e-6:
        q = q_axis((0, 0, 1), math.degrees(math.atan2(d[1], d[0])) - 90)
        return box(name, mid, (thick, L, depth if depth else thick), paint, q=q, fullbright=fullbright)
    n = [c / L for c in d]
    axis = (n[2], 0.0, -n[0])
    s = math.hypot(axis[0], axis[2])
    q = ID_Q if s < 1e-6 else q_axis((axis[0] / s, 0, axis[2] / s), math.degrees(math.atan2(s, n[1])))
    return box(name, mid, (thick, L, thick), paint, q=q, fullbright=fullbright)


def octagon(name, center, size, depth, paint, fullbright=False):
    """Disque a huit pans : deux boites carrees, la seconde tournee de 45 degres autour de Z."""
    s2 = size * 0.83
    return [box(name, center, (size * 0.83, size * 0.83, depth), paint, fullbright=fullbright),
            box(name + "_Pans", center, (s2, s2, depth), paint, q=q_axis((0, 0, 1), 45), fullbright=fullbright)]


MARBLE = material("Rock_Marble", light=1.0, tint=((236, 232, 224), 0.45))
MARBLE_SHADE = material("Rock_Marble", light=0.86, tint=((228, 224, 216), 0.35))
MARBLE_BRICK = material("Rock_Marble_Brick_Side", top="Rock_Marble_Brick_Top", light=0.95)
MARBLE_ORNATE = material("Rock_Marble_Brick_Ornate", top="Rock_Marble_Brick_Top", light=0.95)
GOLD_M = gold_metal()
SHADOW = flat((22, 24, 34), grain=0.2)


def plinth():
    n = []
    n.append(box("Gradin_Bas", (0, 2, 0), (32, 4, 32), MARBLE_BRICK))
    n.append(box("Gradin_Haut", (0, 6, 0), (28, 4, 28), MARBLE_BRICK))
    n.append(box("De", (0, 14, 0), (22, 12, 22), MARBLE_SHADE))
    for i, (x, z) in enumerate(((-10.5, -10.5), (10.5, -10.5), (-10.5, 10.5), (10.5, 10.5))):
        n.append(box("Pilastre_%d" % i, (x, 14, z), (3.5, 12, 3.5), MARBLE_ORNATE))
    n.append(box("Filet_Or", (0, 19.75, 0), (24.6, 1.5, 24.6), GOLD_M))
    n.append(box("Corniche", (0, 21.75, 0), (26, 2.5, 26), MARBLE_BRICK))
    n.append(box("Runes", (0, 14, 11.2), (15, 4, 0.6), runes, fullbright=True))
    for i, x in enumerate((-5.5, 0, 5.5)):                   # trois gemmes sous les runes : la voie se choisit ici
        n.append(box("Gemme_%d" % i, (x, 10.5, 11.25), (1.6, 1.6, 0.6), glow(CYAN), q=q_axis((0, 0, 1), 45), fullbright=True))
    return n


def guardian():
    """Gardienne des Voies : robe evasee, cape, capuche profonde, mains tendues sous l'orbe."""
    n = []
    n.append(box("Robe_Ourlet", (0, 24.5, 0), (18, 3, 14), MARBLE_SHADE))
    n.append(box("Robe_Bas", (0, 31, -0.5), (16, 10, 12), MARBLE))
    n.append(box("Robe_Milieu", (0, 40, -0.5), (14.5, 8, 10.5), MARBLE))
    n.append(box("Ceinture", (0, 44.5, -0.5), (14.6, 2, 10.6), GOLD_M))
    n.append(box("Torse", (0, 51, -0.5), (13, 11, 9), MARBLE))
    n.append(box("Epaules", (0, 57.5, -0.5), (17, 4, 9.5), MARBLE))
    n.append(box("Cape", (0, 41, -6), (16, 34, 2), MARBLE_SHADE))
    n.append(box("Cape_Col", (0, 58, -4.5), (17.5, 3, 3), MARBLE_SHADE))
    for i, x in enumerate((-3.2, 3.2)):                      # etole d'or sur le devant de la robe
        n.append(box("Etole_Bas_%d" % i, (x, 31.5, 5.8), (2, 11, 0.6), GOLD_M))
        n.append(box("Etole_Haut_%d" % i, (x, 40, 5.05), (2, 8, 0.6), GOLD_M))
        n.append(box("Etole_Pointe_%d" % i, (x, 25.5, 7.3), (2.4, 2, 0.8), GOLD_M))
    n.append(box("Fermoir", (0, 55, 4.2), (3, 3, 0.8), glow(CYAN), q=q_axis((0, 0, 1), 45), fullbright=True))
    # tete
    n.append(box("Cou", (0, 60.5, -0.5), (5, 2, 5), MARBLE_SHADE))
    n.append(box("Capuche", (0, 66, -1.5), (11, 11, 10), MARBLE))
    n.append(box("Capuche_Pointe", (0, 72.5, -4), (7, 3, 7), MARBLE))
    n.append(box("Visage", (0, 65.5, 3.7), (7.6, 8, 0.4), SHADOW))
    for i, s in enumerate((-1, 1)):                          # pans de la capuche avances autour du visage
        n.append(box("Capuche_Pan_%d" % i, (s * 4.7, 65.5, 4.6), (1.8, 10, 2.4), MARBLE))
    n.append(box("Capuche_Rebord", (0, 70.4, 4.6), (11.2, 1.8, 2.4), MARBLE))
    n.append(box("Capuche_Bord", (0, 61.2, 4.0), (11.4, 1.6, 1.8), MARBLE_SHADE))
    for i, x in enumerate((-1.7, 1.7)):
        n.append(box("Oeil_%d" % i, (x, 66, 4.0), (1.4, 0.8, 0.4), glow(CYAN), fullbright=True))
    n.append(box("Diademe", (0, 70.4, 5.95), (8, 1, 0.5), GOLD_M))
    n.append(box("Diademe_Gemme", (0, 70.4, 6.3), (1.6, 1.6, 0.5), glow(CYAN), q=q_axis((0, 0, 1), 45), fullbright=True))
    # bras : manches larges qui tombent puis avant-bras tendus vers l'orbe
    for i, s in enumerate((-1, 1)):
        n.append(box("Manche_%d" % i, (s * 8.6, 52, -0.5), (4.5, 10, 5), MARBLE))
        n.append(rod("Avant_Bras_%d" % i, (s * 8.4, 47.5, 0.5), (s * 4.6, 47.5, 8.5), 4.4, MARBLE))
        n.append(box("Main_%d" % i, (s * 3.6, 48, 9.6), (3, 2.2, 3.4), MARBLE_SHADE))
        n.append(box("Bracelet_%d" % i, (s * 5.6, 47.5, 6.6), (4.8, 4.8, 1), GOLD_M, q=q_axis((0, 1, 0), -s * 44)))
    # orbe : cristal en losange autour d'un coeur blanc, anneau d'or incline
    orb = [box("Orbe_Cristal", (0, 0, 0), (6.5, 6.5, 6.5), crystal, q=qmul(q_axis((0, 1, 0), 45), q_axis((1, 0, 0), 35.26)), fullbright=True),
           box("Orbe_Coeur", (0, 0, 0), (3, 3, 3), glow((200, 240, 255)), q=q_axis((0, 1, 0), 45), fullbright=True)]
    ring = []
    for k in range(12):
        a = math.radians(k * 30)
        ring.append(box("Orbe_Anneau_%d" % k, (math.cos(a) * 6, 0, math.sin(a) * 6), (0.9, 0.9, 3.4), GOLD_M, q=q_axis((0, 1, 0), -k * 30)))
    orb.append(group("Orbe_Anneau", (0, 0, 0), ring, q_axis((1, 0, 0), 18)))
    n.append(group("Orbe", (0, 54.5, 10), orb))
    return n


# --- symboles des classes : en 2D dans le plan du medaillon (x, y), z = epaisseur vers l'avant -------------------------
def sym_sword(c):
    g = glow(c)
    return [box("Lame", (0, 1.3, 0), (1.4, 6.4, 0.6), glow(mix(c, WHITE, 0.5)), fullbright=True),
            box("Pointe", (0, 4.9, 0), (1, 1, 0.6), glow(mix(c, WHITE, 0.5)), q=q_axis((0, 0, 1), 45), fullbright=True),
            box("Garde", (0, -2.2, 0), (5.2, 1.1, 0.7), g, fullbright=True),
            box("Poignee", (0, -3.5, 0), (1, 1.8, 0.6), g, fullbright=True),
            box("Pommeau", (0, -4.7, 0), (1.6, 1, 0.7), g, fullbright=True)]


def sym_staff(c):
    g = glow(c)
    return [rod("Baton", (-2.4, -4.6, 0), (1.2, 2.6, 0), 1, g, fullbright=True, depth=0.6),
            box("Cristal", (1.9, 3.8, 0.1), (2.8, 2.8, 0.8), glow(mix(c, WHITE, 0.4)), q=q_axis((0, 0, 1), 45), fullbright=True),
            box("Etincelle_A", (-1.6, 3.4, 0), (0.9, 0.9, 0.5), glow(WHITE), q=q_axis((0, 0, 1), 45), fullbright=True),
            box("Etincelle_B", (3.9, 0.6, 0), (0.8, 0.8, 0.5), glow(WHITE), q=q_axis((0, 0, 1), 45), fullbright=True)]


def sym_bow(c):
    g = glow(c)
    n = []
    cx, r = 3.0, 5.4
    pts = [(cx + r * math.cos(math.radians(a)), r * math.sin(math.radians(a))) for a in (126, 148, 170, 190, 212, 234)]
    for k in range(len(pts) - 1):
        a, b = pts[k], pts[k + 1]
        n.append(rod("Arc_%d" % k, (a[0], a[1], 0), (b[0], b[1], 0), 1, g, fullbright=True, depth=0.6))
    top, bot = pts[0], pts[-1]
    n.append(rod("Corde", (top[0], top[1], -0.1), (bot[0], bot[1], -0.1), 0.4, glow(WHITE), fullbright=True, depth=0.4))
    n.append(box("Fleche", (0.6, 0, 0.1), (7.4, 0.6, 0.5), glow(mix(c, WHITE, 0.5)), fullbright=True))
    n.append(box("Fleche_Pointe", (4.4, 0, 0.1), (1.5, 1.5, 0.5), g, q=q_axis((0, 0, 1), 45), fullbright=True))
    n.append(box("Empennage", (-2.9, 0, 0.1), (1.2, 1.8, 0.5), g, fullbright=True))
    return n


def sym_daggers(c):
    out = []
    for i, deg in enumerate((38, -38)):
        g = glow(c)
        dag = [box("Dague_Lame_%d" % i, (0, 1.5, 0), (1.2, 5.4, 0.6), glow(mix(c, WHITE, 0.5)), fullbright=True),
               box("Dague_Garde_%d" % i, (0, -1.5, 0), (3.2, 0.8, 0.7), g, fullbright=True),
               box("Dague_Poignee_%d" % i, (0, -2.8, 0), (0.8, 2, 0.6), g, fullbright=True)]
        out.append(group("Dague_%d" % i, (0, 0, i * 0.15), dag, q_axis((0, 0, 1), deg)))
    return out


def sym_coin(c):
    n = octagon("Piece", (0, 0, 0), 7, 0.6, glow(c), fullbright=True)
    n += octagon("Piece_Coeur", (0, 0, 0.35), 4.6, 0.4, glow(mix(c, (150, 100, 20), 0.45)), fullbright=True)
    n.append(box("Piece_Marque", (0, 0, 0.6), (1, 3, 0.4), glow(mix(c, WHITE, 0.5)), fullbright=True))
    return n


SYMBOLS = {"Guerrier": sym_sword, "Mage": sym_staff, "Archer": sym_bow, "Assassin": sym_daggers, "Marchand": sym_coin}


def halo():
    """Aureole d'or derriere la tete, rayons de lumiere, et les cinq medaillons des classes de base."""
    cy, cz, R = 64.0, -10.0, 25.0
    n = []
    n.append(box("Poteau", (0, 32, cz + 0.5), (4, 18, 3), MARBLE_SHADE))
    n.append(box("Poteau_Pied", (0, 24.5, cz + 0.5), (6, 3, 4.5), MARBLE_BRICK))
    ring, inner, rays = [], [], []
    for k in range(24):
        a = math.radians(k * 15 + 7.5)
        ring.append(box("Aureole_%d" % k, (R * math.cos(a), R * math.sin(a), 0), (7.2, 3, 2.5), GOLD_M, q=q_axis((0, 0, 1), k * 15 + 7.5 + 90)))
        inner.append(box("Aureole_Int_%d" % k, (21.5 * math.cos(a), 21.5 * math.sin(a), 0), (5.9, 1.3, 1.6), MARBLE, q=q_axis((0, 0, 1), k * 15 + 7.5 + 90)))
    for k in range(5):                                       # rayons entre les medaillons
        a = math.radians(CLASSES[k][1] + 36)
        rays.append(rod("Rayon_%d" % k, (9 * math.cos(a), 9 * math.sin(a), -0.6), (20.5 * math.cos(a), 20.5 * math.sin(a), -0.6), 1, glow(GOLD), fullbright=True, depth=0.6))
    n.append(group("Aureole", (0, cy, cz), ring + inner + rays))
    for name, deg, dark, bright in CLASSES:
        a = math.radians(deg)
        parts = octagon(name + "_Cerclage", (0, 0, -0.4), 12.6, 2, GOLD_M)
        parts += octagon(name + "_Fond", (0, 0, 0.3), 10.6, 2.2, MARBLE)
        parts += octagon(name + "_Email", (0, 0, 1.5), 8.4, 0.6, flat(dark, grain=0.25))
        parts.append(group(name + "_Symbole", (0, 0, 2.05), SYMBOLS[name](bright)))
        n.append(group("Medaillon_" + name, (R * math.cos(a), cy + R * math.sin(a), cz + 0.6), parts))
    return n


root = group("Statue", (0, 0, 0), plinth() + guardian() + halo())


# ---------------------------------------------------------------------------------------------------------------------
# Animation, item, hitbox
# ---------------------------------------------------------------------------------------------------------------------
def animation():
    y = (0, 1, 0)
    pos = [{"time": t, "delta": {"x": 0, "y": dy, "z": 0}, "interpolationType": "smooth"} for t, dy in ((0, -0.8), (60, 0.8), (120, -0.8))]
    rot = [{"time": t, "delta": round_q(q_axis(y, deg)), "interpolationType": "linear"} for t, deg in ((0, 0), (40, 120), (80, 240), (120, 360))]
    return {"formatVersion": 1, "duration": 120, "holdLastKeyframe": False, "nodeAnimations": {
        "Orbe": {"position": pos, "orientation": rot, "shapeStretch": [], "shapeVisible": [], "shapeUvOffset": []}}}


def item():
    return {
        "TranslationProperties": {"Name": "server.items.Bench_Class_System.name", "Description": "server.items.Bench_Class_System.description"},
        "PlayerAnimationsId": "Block",
        "Categories": ["Eldanior_System.Autres"],
        "Quality": "Technical",
        "Icon": "Icons/ItemsGenerated/Bench_Class_System.png",
        "IconProperties": {"Scale": 0.3, "Rotation": [22.5, 45.0, 22.5], "Translation": [0.0, -30.0]},
        "BlockType": {
            "BlockParticleSetId": "Stone",
            "ParticleColor": "#e8e4da",
            "BlockSoundSetId": "Stone",
            "CustomModel": MODEL + ".blockymodel",
            "CustomModelTexture": [{"Texture": MODEL + "_Texture.png", "Weight": 1}],
            "CustomModelAnimation": MODEL + "_Idle.blockyanim",
            "Looping": True,
            "DrawType": "Model",
            "Flags": {},
            "Gathering": {"Breaking": {"GatherType": "Rocks"}},
            "HitboxType": "Bench_Class_System",
            "Material": "Solid",
            "Opacity": "Transparent",
            "Support": {"Down": [{"FaceType": "Full"}]},
            "VariantRotation": "NESW",
            "Light": {"Radius": 6, "Color": "#8cf"},
            "Interactions": {"Use": {"Interactions": [{"Type": "OpenClassSelectionInteraction"}]}},
            "Particles": [{"SystemId": "Lore_Note_Glow", "PositionOffset": {"Y": 0.0}}],
            "PhysicalMaterialId": "Stone",
            "TextureComputedColor": "#DCD8CE",
        },
        "Tags": {"Type": ["Bench"]},
        "Scale": 0.6,
        "MaxStack": 1,
        "ItemSoundSetId": "ISS_Blocks_Stone",
    }


HITBOX = {"Boxes": [
    {"Min": {"X": 0.0, "Y": 0.0, "Z": 0.0}, "Max": {"X": 1.0, "Y": 0.75, "Z": 1.0}},           # socle
    {"Min": {"X": 0.2, "Y": 0.75, "Z": 0.25}, "Max": {"X": 0.8, "Y": 2.35, "Z": 0.85}},        # gardienne et orbe
    {"Min": {"X": -0.45, "Y": 1.15, "Z": 0.12}, "Max": {"X": 1.45, "Y": 2.9, "Z": 0.32}},      # aureole
]}


# ---------------------------------------------------------------------------------------------------------------------
# Rendu de controle et icone
# ---------------------------------------------------------------------------------------------------------------------
def collect(node, origin, q, out):
    p = qrot(q, (node["position"]["x"], node["position"]["y"], node["position"]["z"]))
    c = tuple(origin[i] + p[i] for i in range(3))
    q2 = qmul(q, node["orientation"])
    s = node["shape"]
    st = (s["stretch"]["x"], s["stretch"]["y"], s["stretch"]["z"])

    def world(v):
        r = qrot(q2, (v[0] * st[0], v[1] * st[1], v[2] * st[2]))
        return tuple(c[i] + r[i] for i in range(3))

    if s["type"] == "box":
        size = s["settings"]["size"]
        hx, hy, hz = size["x"] / 2.0, size["y"] / 2.0, size["z"] / 2.0
        faces = {
            "front": ([(-hx, hy, hz), (hx, hy, hz), (hx, -hy, hz), (-hx, -hy, hz)], (size["x"], size["y"])),
            "back": ([(hx, hy, -hz), (-hx, hy, -hz), (-hx, -hy, -hz), (hx, -hy, -hz)], (size["x"], size["y"])),
            "right": ([(hx, hy, hz), (hx, hy, -hz), (hx, -hy, -hz), (hx, -hy, hz)], (size["z"], size["y"])),
            "left": ([(-hx, hy, -hz), (-hx, hy, hz), (-hx, -hy, hz), (-hx, -hy, -hz)], (size["z"], size["y"])),
            "top": ([(-hx, hy, -hz), (hx, hy, -hz), (hx, hy, hz), (-hx, hy, hz)], (size["x"], size["z"])),
            "bottom": ([(-hx, -hy, hz), (hx, -hy, hz), (hx, -hy, -hz), (-hx, -hy, -hz)], (size["x"], size["z"])),
        }
        for f, (verts, (w, h)) in faces.items():
            o = s["textureLayout"][f]["offset"]
            out.append(([world(v) for v in verts], [(o["x"], o["y"]), (o["x"] + w, o["y"]), (o["x"] + w, o["y"] + h), (o["x"], o["y"] + h)]))
    for ch in node["children"]:
        collect(ch, c, q2, out)


def draw(quads, tex, size, yaw, pitch, margin=0.05):
    cy, sy, cp, sp = math.cos(math.radians(yaw)), math.sin(math.radians(yaw)), math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def project(v):
        x = v[0] * cy + v[2] * sy
        z = -v[0] * sy + v[2] * cy
        return x, v[1] * cp - z * sp, v[1] * sp + z * cp

    pts = [project(v) for vs, _ in quads for v in vs]
    x0, x1 = min(p[0] for p in pts), max(p[0] for p in pts)
    y0, y1 = min(p[1] for p in pts), max(p[1] for p in pts)
    scale = size * (1 - 2 * margin) / max(x1 - x0, y1 - y0)
    mx, my = (x0 + x1) / 2.0, (y0 + y1) / 2.0
    img = [[[0, 0, 0, 0] for _ in range(size)] for _ in range(size)]
    zb = [[-1e9] * size for _ in range(size)]

    def tri(a, b, c, ta, tb, tc):
        area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0])
        if abs(area) < 1e-6:
            return
        for y in range(max(0, int(min(a[1], b[1], c[1]))), min(size, int(max(a[1], b[1], c[1])) + 2)):
            for x in range(max(0, int(min(a[0], b[0], c[0]))), min(size, int(max(a[0], b[0], c[0])) + 2)):
                px, py = x + 0.5, y + 0.5
                w0 = ((b[0] - px) * (c[1] - py) - (b[1] - py) * (c[0] - px)) / area
                w1 = ((c[0] - px) * (a[1] - py) - (c[1] - py) * (a[0] - px)) / area
                w2 = 1 - w0 - w1
                if w0 < -1e-4 or w1 < -1e-4 or w2 < -1e-4:
                    continue
                d = w0 * a[2] + w1 * b[2] + w2 * c[2]
                if d <= zb[y][x]:
                    continue
                u, v = w0 * ta[0] + w1 * tb[0] + w2 * tc[0], w0 * ta[1] + w1 * tb[1] + w2 * tc[1]
                col = tex[min(len(tex) - 1, max(0, int(v)))][min(len(tex[0]) - 1, max(0, int(u)))]
                if col[3] < 128:
                    continue
                zb[y][x] = d
                img[y][x] = list(col)

    for verts, uvs in quads:
        s = [project(v) for v in verts]
        s = [(size / 2.0 + (p[0] - mx) * scale, size / 2.0 - (p[1] - my) * scale, p[2]) for p in s]
        tri(s[0], s[1], s[2], uvs[0], uvs[1], uvs[2])
        tri(s[0], s[2], s[3], uvs[0], uvs[2], uvs[3])
    return img


def downscale(img, f):
    n = len(img) // f
    out = []
    for y in range(n):
        row = []
        for x in range(n):
            px = [img[y * f + j][x * f + i] for j in range(f) for i in range(f)]
            a = sum(p[3] for p in px)
            row.append([0, 0, 0, 0] if a == 0 else [sum(p[k] * p[3] for p in px) / a for k in range(3)] + [a / len(px)])
        out.append(row)
    return out


def write_json(rel, data):
    path = os.path.join(SERVER, *rel.split("/"))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


w, h, tex = atlas.texture()
model_dir = os.path.join(COMMON, "Blocks", "Eldanior")
os.makedirs(model_dir, exist_ok=True)
png.write(os.path.join(model_dir, "Statue_Classes_Texture.png"), w, h, tex)
with open(os.path.join(model_dir, "Statue_Classes.blockymodel"), "w", encoding="utf-8") as f:
    json.dump({"nodes": [root], "lod": "auto"}, f, indent=2, ensure_ascii=False)
with open(os.path.join(model_dir, "Statue_Classes_Idle.blockyanim"), "w", encoding="utf-8") as f:
    json.dump(animation(), f, indent=2)
write_json("Item/Items/Bench/Bench_Class_System.json", item())
write_json("Item/Block/Hitboxes/Bench/Bench_Class_System.json", HITBOX)

quads = []
collect(root, (0, 0, 0), ID_Q, quads)
png.write(os.path.join(COMMON, "Icons", "ItemsGenerated", "Bench_Class_System.png"), 64, 64, downscale(draw(quads, tex, 256, 25, 12), 4))
print("Statue des Classes : texture %dx%d, %d noeuds" % (w, h, atlas.ids))

if PREVIEW:
    os.makedirs(PREVIEW, exist_ok=True)
    SIZE = 700
    views = ((0, 6), (35, 18), (-60, 14), (180, 10))
    sheet = [[[58, 62, 70, 255] for _ in range(SIZE * 2)] for _ in range(SIZE * 2)]
    for i, (yaw, pitch) in enumerate(views):
        frame = draw(quads, tex, SIZE, yaw, pitch)
        ox, oy = (i % 2) * SIZE, (i // 2) * SIZE
        for y in range(SIZE):
            for x in range(SIZE):
                if frame[y][x][3]:
                    sheet[oy + y][ox + x] = frame[y][x]
    png.write(os.path.join(PREVIEW, "statue_classes.png"), SIZE * 2, SIZE * 2, sheet)
