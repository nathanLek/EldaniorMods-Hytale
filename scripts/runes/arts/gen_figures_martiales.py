"""Figures des techniques martiales (2026-12-20) : creatures d'energie qui jaillissent pendant une technique.

Demande de l'utilisateur : « tu as cree une competence phenix... alors pourquoi je ne vois pas de phenix de feu lors de
l'attaque ? ». Une technique qui porte le nom d'une creature doit MONTRER cette creature : phenix de feu qui vole vers la
cible, dragon de Ki qui fond sur l'ennemi, qilin qui charge.

Methode : squelettes ANIMES du jeu (faucon, dragon de feu, cerf), donc de vrais battements d'ailes et de vrais galops,
retextures en energie (degrade de feu, Ki spectral, or), ombrage « fullbright » (le modele brille), lumiere portee et
particules accrochees aux os (flammes sur les ailes, la queue, la criniere). Le phenix recoit de longues plumes de feu
(queue et aigrette) ; le qilin des cornes d'or.

Les modeles sont deplaces par le code (SpellFx.spawnStatic + hold) : voir Figures.java.

Usage : python3 scripts/runes/arts/gen_figures_martiales.py [sheet]
  sheet : planche de controle dans le dossier temporaire (rendu fidele de blocky_kit).
"""
import copy
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", "..", ".."))
sys.path.insert(0, os.path.join(ROOT, "scripts", "ateliers"))
import blocky_kit as K  # noqa: E402
import png  # noqa: E402

RES = os.path.join(ROOT, "src", "main", "resources")
COMMON = os.path.join(RES, "Common")
MODEL_DIR = "Items/Projectiles/Arts"                      # sous Common
SERVER_MODELS = os.path.join(RES, "Server", "Models", "Projectiles", "Arts")


# ---------------------------------------------------------------- outils
def lerp(a, b, t):
    return [a[i] + (b[i] - a[i]) * t for i in range(3)]


def ramp(stops, t):
    t = max(0.0, min(1.0, t))
    for (t0, c0), (t1, c1) in zip(stops, stops[1:]):
        if t <= t1:
            return lerp(c0, c1, (t - t0) / max(1e-6, t1 - t0))
    return list(stops[-1][1])


def luma(p):
    return (0.3 * p[0] + 0.59 * p[1] + 0.11 * p[2]) / 255.0


def recolor(tex, stops, lift=0.2, gamma=1.0):
    """Degrade selon la luminance (motifs du jeu conserves) ; lift eclaircit les sombres (le modele brille)."""
    out = []
    for row in tex:
        r = []
        for p in row:
            if p[3] < 8:
                r.append([0, 0, 0, 0])
                continue
            l = lift + (1 - lift) * (luma(p) ** gamma)
            c = ramp(stops, l)
            r.append([int(max(0, min(255, v))) for v in c] + [p[3]])
        out.append(r)
    return out


def extend(tex, new_h):
    w = len(tex[0])
    return tex + [[[0, 0, 0, 0] for _ in range(w)] for _ in range(new_h - len(tex))]


def walk(node):
    yield node
    for c in node.get("children", []):
        yield from walk(c)


def find(root, name):
    for n in walk(root):
        if n["name"] == name:
            return n
    raise KeyError(name)


def fullbright(root):
    for n in walk(root):
        s = n.get("shape", {})
        if s.get("type") in ("box", "quad"):
            s["shadingMode"] = "fullbright"


_nid = [90000]


def q_euler(yaw=0.0, pitch=0.0, roll=0.0):
    """Quaternion : lacet (Y) puis tangage (X) puis roulis (Z), en degres."""
    q = K.q_axis((0, 1, 0), yaw)
    q = K.qmul(q, K.q_axis((1, 0, 0), pitch))
    return K.qmul(q, K.q_axis((0, 0, 1), roll))


def plume(name, pos, size, uv, yaw=0.0, pitch=0.0, roll=0.0, stretch=1.0, normal="-Y", wide=1.0):
    """Plume plate (quad) qui part du pivot vers -Z sur toute sa longueur (size = largeur, longueur)."""
    _nid[0] += 1
    w, l = size
    return {"id": str(_nid[0]), "name": name, "position": {"x": pos[0], "y": pos[1], "z": pos[2]},
            "orientation": q_euler(yaw, pitch, roll),
            "shape": {"type": "quad", "offset": {"x": 0, "y": 0, "z": -l * stretch / 2.0},
                      "stretch": {"x": wide, "y": 1, "z": stretch},
                      "settings": {"size": {"x": w, "y": l}, "normal": normal},
                      "visible": True, "doubleSided": True, "shadingMode": "fullbright", "unwrapMode": "custom",
                      "textureLayout": {"front": {"offset": {"x": uv[0], "y": uv[1]}, "mirror": {"x": False, "y": False},
                                                  "angle": 0}}},
            "children": []}


def box(name, pos, size, uv, yaw=0.0, pitch=0.0, roll=0.0, up=True):
    """Boite (corne...) qui part du pivot vers +Y (up) ; toutes les faces lisent la meme case de texture."""
    _nid[0] += 1
    face = {"offset": {"x": uv[0], "y": uv[1]}, "mirror": {"x": False, "y": False}, "angle": 0}
    return {"id": str(_nid[0]), "name": name, "position": {"x": pos[0], "y": pos[1], "z": pos[2]},
            "orientation": q_euler(yaw, pitch, roll),
            "shape": {"type": "box", "offset": {"x": 0, "y": size[1] / 2.0 if up else 0, "z": 0},
                      "stretch": {"x": 1, "y": 1, "z": 1}, "settings": {"size": {"x": size[0], "y": size[1], "z": size[2]}},
                      "visible": True, "doubleSided": False, "shadingMode": "fullbright", "unwrapMode": "custom",
                      "textureLayout": {k: dict(face) for k in ("front", "back", "left", "right", "top", "bottom")}},
            "children": []}


# ---------------------------------------------------------------- peintures ajoutees
FIRE = [(0.0, (120, 8, 0)), (0.3, (215, 45, 8)), (0.55, (255, 120, 15)), (0.8, (255, 200, 60)), (1.0, (255, 248, 200))]


def paint_plume(tex, x0, y0, w, h, stops, seed=0.0):
    """Plume de flamme : large et doree a la base, rouge et dechiquetee (langues de feu) a la pointe."""
    for v in range(h):
        t = v / (h - 1.0)
        half = (w / 2.0 - 0.5) * (1 - t ** 1.6) * (0.75 + 0.25 * math.sin(t * 3.1))
        for u in range(w):
            d = abs(u + 0.5 - w / 2.0)
            lick = 0.82 + 0.18 * math.sin(t * 23 + u * 1.7 + seed) * math.sin(t * 9 + seed)
            if d > half * lick + 0.3:
                continue
            core = 1 - d / max(0.6, half)                          # nervure claire au centre
            barb = 0.08 * math.sin((v + u * 0.6) * 1.9)            # barbes de plume
            c = ramp(stops, 1 - t * 0.85 + 0.25 * core - 0.15 + barb)
            tex[y0 + v][x0 + u] = [int(max(0, min(255, k))) for k in c] + [255]


def paint_flat(tex, x0, y0, w, h, stops, lo=0.55, hi=1.0):
    for v in range(h):
        for u in range(w):
            t = lo + (hi - lo) * (0.5 + 0.5 * math.sin(u * 1.3 + v * 0.7)) * (1 - v / (h * 1.6))
            tex[y0 + v][x0 + u] = [int(k) for k in ramp(stops, t)] + [255]


# ---------------------------------------------------------------- figures
def phenix():
    root = K.model("NPC/Flying_Wildlife/Hawk/Models/Model.blockymodel")["nodes"][0]
    root = copy.deepcopy(root)
    tex = recolor(K.texture("NPC/Flying_Wildlife/Hawk/Models/Texture.png"), FIRE, lift=0.35, gamma=0.8)
    tex = extend(tex, 192)
    paint_plume(tex, 0, 128, 16, 64, FIRE, 0.0)            # longue plume de queue
    paint_plume(tex, 16, 128, 12, 64, FIRE, 1.7)           # plume laterale
    paint_plume(tex, 28, 128, 8, 32, FIRE, 3.1)            # aigrette / plume d'aile
    fullbright(root)
    tail = find(root, "Tail")                              # quad -Y long de 28 vers -Z
    tip = (0, 0, -14)                                      # bout de la queue (enfant place depuis le centre de la forme)
    tail["children"] += [
        plume("Plume_Centre", tip, (16, 64), (0, 128), pitch=6, stretch=1.9, wide=1.5),
        plume("Plume_Centre_X", tip, (16, 64), (0, 128), pitch=6, roll=90, stretch=1.7, wide=1.1),   # en croix : du volume
        plume("Plume_G", (4, 0, -12), (12, 64), (16, 128), yaw=20, pitch=10, roll=-8, stretch=1.55, wide=1.4),
        plume("Plume_D", (-4, 0, -12), (12, 64), (16, 128), yaw=-20, pitch=10, roll=8, stretch=1.55, wide=1.4),
        plume("Plume_G_X", (4, 0, -12), (12, 64), (16, 128), yaw=20, pitch=10, roll=82, stretch=1.4),
        plume("Plume_D_X", (-4, 0, -12), (12, 64), (16, 128), yaw=-20, pitch=10, roll=-82, stretch=1.4),
        plume("Plume_G2", (6, 0, -6), (12, 64), (16, 128), yaw=38, pitch=14, roll=-14, stretch=1.15, wide=1.3),
        plume("Plume_D2", (-6, 0, -6), (12, 64), (16, 128), yaw=-38, pitch=14, roll=14, stretch=1.15, wide=1.3),
    ]
    head = find(root, "Head")                              # aigrette de feu dressee vers l'arriere
    head["children"] += [
        plume("Aigrette", (0, 7, -2), (8, 32), (28, 128), pitch=-35, stretch=1.0),
        plume("Aigrette_G", (2, 6, -2), (8, 32), (28, 128), yaw=18, pitch=-25, stretch=0.8),
        plume("Aigrette_D", (-2, 6, -2), (8, 32), (28, 128), yaw=-18, pitch=-25, stretch=0.8),
    ]
    for side, sgn in (("L", 1), ("R", -1)):                # pennes de feu au bord de fuite des ailes
        wing = find(root, side + "-Wing2")
        wing["children"] += [plume(side + "-Penne" + str(i), (sgn * 0, -4 - 5 * i, -2), (8, 32), (28, 128),
                                   pitch=-10 - 6 * i, stretch=0.9 + 0.12 * i) for i in range(3)]
    return root, tex


SPECTRAL = [(0.0, (12, 20, 70)), (0.35, (40, 95, 200)), (0.65, (110, 190, 255)), (0.88, (200, 240, 255)), (1.0, (255, 255, 255))]
JADE = [(0.0, (8, 45, 35)), (0.4, (30, 130, 95)), (0.7, (120, 210, 150)), (0.86, (235, 200, 90)), (1.0, (255, 245, 190))]
GOLD = [(0.0, (90, 40, 0)), (0.45, (200, 130, 20)), (0.8, (255, 215, 90)), (1.0, (255, 250, 215))]


def dragon(stops):
    root = copy.deepcopy(K.model("NPC/Elemental/Dragon_Fire/Models/Model.blockymodel")["nodes"][0])
    fullbright(root)
    tex = recolor(K.texture("NPC/Elemental/Dragon_Fire/Models/Texture.png"), stops, lift=0.25, gamma=0.9)
    return root, tex


def qilin():
    root = copy.deepcopy(K.model("NPC/Wildlife/Deer/Models/Model.blockymodel")["nodes"][0])
    fullbright(root)
    tex = extend(recolor(K.texture("NPC/Wildlife/Deer/Models/Texture.png"), JADE, lift=0.2, gamma=0.9), 256)
    paint_flat(tex, 0, 224, 16, 16, GOLD)
    head = find(root, "Head")
    head["children"] += [
        box("Corne_G", (3.5, 6, -1), (3, 16, 3), (0, 224), pitch=-35, roll=-14),
        box("Corne_D", (-3.5, 6, -1), (3, 16, 3), (0, 224), pitch=-35, roll=14),
    ]
    for side in ("G", "D"):                                # andouillers : deux pointes par corne
        horn = find(head, "Corne_" + side)
        horn["children"] += [box("Pointe_" + side + "1", (0, 3, 0), (2, 9, 2), (0, 224), pitch=40),
                             box("Pointe_" + side + "2", (0, 7, 0), (2, 6, 2), (0, 224), pitch=-25)]
    return root, tex


# ---------------------------------------------------------------- figures construites (2026-12-20, vague 2)
SHADOW = [(0.0, (8, 0, 18)), (0.4, (45, 12, 80)), (0.75, (120, 60, 200)), (1.0, (235, 200, 255))]
BLOOD = [(0.0, (30, 0, 0)), (0.4, (120, 5, 10)), (0.75, (215, 30, 30)), (1.0, (255, 190, 170))]
WHITE = [(0.0, (60, 90, 130)), (0.45, (150, 200, 240)), (0.8, (225, 245, 255)), (1.0, (255, 255, 255))]
PURPLE = [(0.0, (30, 0, 50)), (0.4, (110, 30, 200)), (0.75, (190, 120, 255)), (1.0, (250, 235, 255))]
BONE = [(0.0, (40, 30, 25)), (0.5, (150, 130, 110)), (1.0, (235, 225, 205))]
EMBER = [(0.0, (90, 0, 0)), (0.5, (255, 40, 0)), (1.0, (255, 230, 120))]


def blank(w, h):
    return [[[0, 0, 0, 0] for _ in range(w)] for _ in range(h)]


def paint_energy(tex, x0, y0, w, h, stops, seed=0.0, edge=0.35):
    """Case d'energie : coeur clair, bords plus sombres, veines qui ondulent (lisible en fullbright)."""
    for v in range(h):
        for u in range(w):
            du, dv = abs(u + 0.5 - w / 2) / (w / 2), abs(v + 0.5 - h / 2) / (h / 2)
            core = 1 - max(du, dv)
            vein = 0.5 + 0.5 * math.sin(u * 0.9 + v * 0.55 + seed) * math.sin(v * 0.35 - u * 0.2 + seed * 2)
            t = 0.25 + 0.55 * core + 0.25 * vein * (1 - edge * core)
            tex[y0 + v][x0 + u] = [int(max(0, min(255, k))) for k in ramp(stops, t)] + [255]


def build_main(stops):
    """Main geante d'energie, paume vers +Z, doigts vers le haut, legerement crochus (1 bloc = 64 unites)."""
    tex = blank(64, 64)
    paint_energy(tex, 0, 0, 32, 32, stops, 0.3)       # paume
    paint_energy(tex, 32, 0, 16, 32, stops, 1.7)      # doigts
    paint_energy(tex, 48, 0, 16, 32, stops, 2.9)      # pouce / poignet
    for v in range(32, 64):                            # ongles (pointes claires)
        for u in range(0, 16):
            tex[v][u] = [int(k) for k in ramp(stops, 0.9 + 0.1 * math.sin(u + v))] + [255]
    _nid[0] = 100000
    palm = box("Paume", (0, 0, 0), (30, 32, 9), (0, 0))
    palm["shape"]["offset"]["y"] = 16
    for i, x in enumerate((-11, -3.7, 3.7, 11)):
        l1, l2 = (15, 13, 14, 11)[i], (12, 11, 12, 9)[i]
        f1 = box("Doigt%d" % i, (x, 16, 0), (6.5, l1, 7), (32, 0), pitch=8 - 3 * i)
        f2 = box("Doigt%d_B" % i, (0, l1 / 2.0, 0), (6, l2, 6.5), (32, 0), pitch=22)
        f2["children"].append(box("Ongle%d" % i, (0, l2 / 2.0, 0), (5, 5, 5), (0, 32), pitch=20))
        f1["children"].append(f2)
        palm["children"].append(f1)
    thumb = box("Pouce", (16, -4, 2), (8, 14, 8), (48, 0), roll=-48, pitch=10)
    thumb["children"].append(box("Pouce_B", (0, 7, 0), (7, 11, 7), (48, 0), roll=10, pitch=18))
    palm["children"].append(thumb)
    wrist = box("Poignet", (0, -16, 0), (24, 22, 9), (48, 0), up=False)
    palm["children"].append(wrist)
    root = {"id": "1", "name": "Origin", "position": {"x": 0, "y": 0, "z": 0}, "orientation": dict(K.ID_Q),
            "shape": {"type": "none", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": 1, "y": 1, "z": 1},
                      "settings": {"isPiece": False}, "visible": True, "doubleSided": False, "shadingMode": "standard",
                      "unwrapMode": "custom", "textureLayout": {}},
            "children": [palm]}
    return root, tex


def build_visage():
    """Masque de demon : visage d'ombre, cornes d'os, orbites et gueule incandescentes, face vers +Z."""
    tex = blank(64, 64)
    paint_energy(tex, 0, 0, 32, 32, SHADOW, 0.8, edge=0.6)   # visage
    paint_energy(tex, 32, 0, 16, 32, BONE, 1.1)              # cornes
    paint_energy(tex, 48, 0, 16, 16, EMBER, 0.2)             # yeux / gueule
    paint_energy(tex, 48, 16, 16, 16, BONE, 2.2)             # crocs
    _nid[0] = 200000
    face = box("Visage", (0, 0, 0), (40, 46, 12), (0, 0))
    face["shape"]["offset"]["y"] = 0
    brow = box("Arcade", (0, 10, 6), (42, 7, 6), (0, 0), pitch=-12, up=False)
    face["children"].append(brow)
    for sx in (-1, 1):
        face["children"].append(box("Oeil", (sx * 10, 4, 7), (10, 5, 2), (48, 0), roll=sx * 14, up=False))
        h1 = box("Corne", (sx * 16, 20, 0), (8, 18, 8), (32, 0), roll=-sx * 28, pitch=-10)
        h2 = box("Corne_B", (0, 9, 0), (6, 14, 6), (32, 0), roll=-sx * 30, pitch=-25)
        h2["children"].append(box("Corne_C", (0, 7, 0), (4, 10, 4), (32, 0), roll=-sx * 25, pitch=-30))
        h1["children"].append(h2)
        face["children"].append(h1)
        face["children"].append(box("Pommette", (sx * 15, -6, 4), (10, 8, 8), (0, 0), up=False))
    mouth = box("Gueule", (0, -14, 6.5), (24, 8, 2), (48, 0), up=False)
    for i in range(5):
        mouth["children"].append(box("Croc", (-9 + 4.5 * i, 3, 1), (2.5, 6 if i % 2 == 0 else 4, 2.5), (48, 16), pitch=180, up=False))
    face["children"].append(mouth)
    face["children"].append(box("Machoire", (0, -22, 2), (30, 8, 10), (0, 0), up=False))
    root = {"id": "1", "name": "Origin", "position": {"x": 0, "y": 0, "z": 0}, "orientation": dict(K.ID_Q),
            "shape": {"type": "none", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": 1, "y": 1, "z": 1},
                      "settings": {"isPiece": False}, "visible": True, "doubleSided": False, "shadingMode": "standard",
                      "unwrapMode": "custom", "textureLayout": {}},
            "children": [face]}
    return root, tex


def build_croissant(stops, vertical=False):
    """Croissant de Ki (lame d'energie) : arc de 150 degres, epais au centre, effile aux pointes, convexe vers +Z.
    Horizontal (taille balayee) ou vertical (taille de haut en bas, l'arc dans le plan YZ)."""
    tex = blank(32, 32)
    paint_energy(tex, 0, 0, 16, 16, stops, 0.5, edge=0.2)
    paint_energy(tex, 16, 0, 16, 16, stops, 1.9, edge=0.1)
    _nid[0] = 300000 + (1 if vertical else 0) * 1000
    segs = []
    R, N = 46.0, 11
    for i in range(N):
        a = math.radians(-75 + 150 * i / (N - 1))
        k = 1 - abs(i - (N - 1) / 2) / ((N - 1) / 2)         # 1 au centre, 0 aux pointes
        thick, depth, length = 2 + 5 * k, 3 + 6 * k, 2 * R * math.sin(math.radians(150 / (N - 1)) / 2) + 2
        if vertical:
            pos = (0, R * math.sin(a), R * math.cos(a) - R * 0.6)
            n = box("Arc%d" % i, pos, (thick, length, depth), (16 if k > 0.5 else 0, 0), pitch=-math.degrees(a), up=False)
        else:
            pos = (R * math.sin(a), 0, R * math.cos(a) - R * 0.6)
            n = box("Arc%d" % i, pos, (length, thick, depth), (16 if k > 0.5 else 0, 0), yaw=math.degrees(a), up=False)
        segs.append(n)
    root = {"id": "1", "name": "Origin", "position": {"x": 0, "y": 0, "z": 0}, "orientation": dict(K.ID_Q),
            "shape": {"type": "none", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": 1, "y": 1, "z": 1},
                      "settings": {"isPiece": False}, "visible": True, "doubleSided": False, "shadingMode": "standard",
                      "unwrapMode": "custom", "textureLayout": {}},
            "children": segs}
    return root, tex


def _root(children):
    return {"id": "1", "name": "Origin", "position": {"x": 0, "y": 0, "z": 0}, "orientation": dict(K.ID_Q),
            "shape": {"type": "none", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": 1, "y": 1, "z": 1},
                      "settings": {"isPiece": False}, "visible": True, "doubleSided": False, "shadingMode": "standard",
                      "unwrapMode": "custom", "textureLayout": {}},
            "children": children}


def build_lance(stops, length=96.0, girth=7.0, barbs=False):
    """Lance (ou aiguille) de Ki condense : fuseau effile pointe vers +Z, collerette d'energie a l'arriere.
    Lame Perce-Barriere (lance blanche, ailerons) et Doigt de la Mort (aiguille du vide, fine).
    Une case de texture = une unite : chaque boite lit une case au moins aussi grande que ses faces."""
    tex = blank(128, 128)
    paint_energy(tex, 0, 0, 128, 64, stops, 0.4, edge=0.2)        # fuseau (faces longues)
    paint_energy(tex, 0, 64, 64, 64, stops, 2.1, edge=0.05)       # pointe et ailerons (clairs)
    _nid[0] = 400000 + (500 if barbs else 0)
    segs, n = [], 6
    seg = length / n
    for i in range(n):
        k = (i + 0.5) / n
        w = girth * (1.0 - 0.8 * k ** 1.4) + 0.8
        segs.append(box("Fuseau%d" % i, (0, 0, -length / 2 + seg * (i + 0.5)), (w, w, seg + 2), (0, 0), up=False))
    segs.append(box("Pointe", (0, 0, length / 2 + 3), (1.4, 1.4, 8), (0, 64), up=False))
    fin = girth * (1.7 if barbs else 1.0)
    for sx in (-1, 1):                                   # collerette (ou ailerons) a l'arriere
        segs.append(box("Aile", (sx * (girth * 0.5 + fin * 0.4), 0, -length * 0.40), (fin, 1.4, girth * 2.4), (0, 64), yaw=-sx * 18, up=False))
        segs.append(box("Aile_V", (0, sx * (girth * 0.5 + fin * 0.4), -length * 0.40), (1.4, fin, girth * 2.4), (0, 64), pitch=sx * 18, up=False))
    return _root(segs), tex


def build_oeil():
    """Oeil du vide : amande horizontale (paupieres d'ombre), iris pourpre incandescent, pupille fendue, face vers +Z."""
    tex = blank(128, 64)
    paint_energy(tex, 0, 0, 64, 32, WHITE, 2.2, edge=0.1)       # blanc de l'oeil (lueur)
    paint_energy(tex, 64, 0, 32, 32, SHADOW, 0.6, edge=0.5)     # paupieres
    paint_energy(tex, 0, 32, 32, 32, PURPLE, 1.3, edge=0.0)     # iris
    for v in range(32, 64):                                     # pupille : noir
        for u in range(32, 48):
            tex[v][u] = [6, 0, 12, 255]
    _nid[0] = 500000
    parts = [box("Globe", (0, 0, 0), (58, 22, 4), (0, 0), up=False)]
    n = 13
    for i in range(n):                                          # paupieres en arcs (amande)
        a = math.radians(-78 + 156 * i / (n - 1.0))
        x, h = 33 * math.sin(a), 12 * math.cos(a) ** 0.8 + 1
        for sy in (-1, 1):
            parts.append(box("Paupiere", (x, sy * h, 2.5), (7, 5, 7), (64, 0), roll=-sy * math.degrees(a) * 0.45, up=False))
    iris = box("Iris", (0, 0, 2.6), (20, 20, 2), (0, 32), up=False)
    iris["children"].append(box("Pupille", (0, 0, 1.3), (4, 17, 1), (32, 32), up=False))
    parts.append(iris)
    return _root(parts), tex


def build_orbe(stops):
    """Orbe de foudre : six cubes d'energie tournes l'un dans l'autre (presque une boule) et un coeur clair."""
    tex = blank(64, 64)
    paint_energy(tex, 0, 0, 32, 64, stops, 0.9, edge=0.3)
    paint_energy(tex, 32, 0, 32, 64, stops, 2.6, edge=0.0)
    _nid[0] = 600000
    parts = [box("Coeur", (0, 0, 0), (14, 14, 14), (32, 0), up=False)]
    for i, (y, p, r) in enumerate(((0, 0, 0), (45, 0, 0), (0, 45, 0), (0, 0, 45), (45, 35, 0), (-45, 35, 0), (30, -30, 60))):
        parts.append(box("Facette%d" % i, (0, 0, 0), (21, 21, 21), (0, 0), yaw=y, pitch=p, roll=r, up=False))
    return _root(parts), tex


# Particules accrochees aux os (systemes du jeu ou du mod) et lumiere : voir Server/Models/Projectiles/Arts/*.json
# Jeux d'animation des figures (2026-12-20) : « Idle » joue en continu (vol, galop) ; les autres sont lances par le code a
# chaque phase (Figure.anim) : planer pour un pique, vol sur place pour se dresser, charge tete baissee...
H = "NPC/Flying_Wildlife/Hawk/Animations/"
D = "NPC/Elemental/Dragon_Fire/Animations/"
V = "NPC/Wildlife/Deer/Animations/"
ONE_SHOT = {"Cri", "Secousse", "Impact", "Cabre"}          # gestes joues une fois (les autres bouclent)
DRAGON_ANIMS = {"Idle": D + "Fly.blockyanim", "Plane": D + "Glide.blockyanim", "Surplace": D + "Fly_Idle.blockyanim",
                "Secousse": D + "Hurt.blockyanim"}

# 2026-12-20 (5e vague) : sillages accroches aux os (trainees du moteur, "Trails" du modele, comme les pieges de feu du
# jeu) et sons portes par les animations ("SoundEventId", comme le galop du cerf du jeu) : la figure laisse la trace de son
# mouvement et on l'entend battre des ailes, planer, galoper.
SILLAGES = {   # id -> (couleur de tete, couleur de queue, largeur, duree de vie)
    "Arts_Sillage_Ki": ("#eef8ff", "#3f9cff", 0.7, 12), "Arts_Sillage_Or": ("#fff3c4", "#ff9a00", 0.7, 12),
    "Arts_Sillage_Foudre": ("#f4e9ff", "#8a30ff", 0.6, 10), "Arts_Sillage_Ombre": ("#dccaff", "#1a0630", 0.6, 12),
    "Arts_Sillage_Sang": ("#ffcaca", "#6a0008", 0.6, 12), "Arts_Sillage_Blanc": ("#ffffff", "#9fd8ff", 0.6, 10),
}
_AILES_DRAGON = ["L-Wing3", "R-Wing3", "Tail4"]
_CROISSANT = ["Arc0", "Arc5", "Arc10"]
_VOL_DRAGON = {"Idle": "SFX_Vulture_Flee", "Plane": "SFX_Player_Glide_Motion", "Surplace": "SFX_Vulture_Flee"}

FIGURES = {
    "Phenix": dict(build=phenix, sillages=[("L-Wing-Feathers", "Large_Flame", 0), ("R-Wing-Feathers", "Large_Flame", 0), ("Tail", "Medium_Flame", 90)], sons={"Idle": "SFX_Flamingo_Fly", "Plane": "SFX_Player_Glide_Motion", "Surplace": "SFX_Flamingo_Fly"},  anims={"Idle": H + "Fly/Fly.blockyanim", "Plane": H + "Fly/Fly_Glide.blockyanim",
                                             "Surplace": H + "Fly/Fly_Idle.blockyanim", "Cri": H + "Default/Alerted.blockyanim"}, speed=1.4,
                   particles=[("Fire_Crest", "Head", 1.4), ("Effect_Fire", "Chest", 1.8), ("Fire_Crest", "L-Wing2", 1.6),
                              ("Fire_Crest", "R-Wing2", 1.6), ("FireSword", "L-Wing-Feathers", 1.4),
                              ("FireSword", "R-Wing-Feathers", 1.4), ("Fire_Crest", "Tail", 2.0), ("Arts_Braises", "Tail", 1.0)],
                   light=("#ff8a2a", 18),
                   comment="Phenix de feu (Phenix Devoreur de Ciel) : faucon du jeu en flammes, longues plumes de feu, vole par battements d'ailes."),
    "Dragon_Spectral": dict(build=lambda: dragon(SPECTRAL), sillages=[(n, "Arts_Sillage_Ki", 0) for n in _AILES_DRAGON], sons=_VOL_DRAGON,  anims=DRAGON_ANIMS,
                            speed=1.2, particles=[("Arts_Ki_Spectral", "Chest", 2.0), ("Arts_Ki_Spectral", "Head", 1.4),
                                                  ("Arts_Ki_Spectral", "Tail3", 1.4)],
                            light=("#8fd0ff", 14),
                            comment="Dragon de Ki spectral (Griffe, Hurlement, Envol du Dragon) : dragon du jeu en Ki bleu-blanc."),
    "Dragon_Or": dict(build=lambda: dragon(GOLD), sillages=[(n, "Arts_Sillage_Or", 0) for n in _AILES_DRAGON], sons=_VOL_DRAGON,  anims=DRAGON_ANIMS,
                      speed=1.2, particles=[("Gilgamesh_Sword_Glow", "Chest", 2.0), ("Fire_Crest", "Head", 1.4), ("Fire_Crest", "Tail3", 1.2)],
                      light=("#ffd27a", 16),
                      comment="Dragon d'or (Paume et Rugissement du Dragon Revenant, Griffe du Dragon Devorant)."),
    "Qilin": dict(build=qilin, sillages=[(n, "Small_Flame", 0) for n in ("L-Foot", "R-Foot", "L-Hand", "R-Hand")] + [("Tail", "Medium_Flame", 90)], sons={"Idle": "SFX_Deer_Stag_Run", "Galop": "SFX_Deer_Stag_Run", "Charge": "SFX_Deer_Stag_Run", "Cabre": "SFX_Deer_Stag_Alerted"},  anims={"Idle": V + "Default/Sprint.blockyanim", "Galop": V + "Default/Run.blockyanim",
                                       "Charge": V + "Attacks/Ram/Ram_Charge.blockyanim", "Impact": V + "Attacks/Ram/Ram_Impact_Moving.blockyanim",
                                       "Cabre": V + "Default/Jump_Run.blockyanim"}, speed=1.3,
                  particles=[("Fire_Crest", "Neck", 1.4), ("FireSword", "L-Foot", 0.9), ("FireSword", "R-Foot", 0.9),
                             ("FireSword", "L-Hand", 0.9), ("FireSword", "R-Hand", 0.9), ("Fire_Crest", "Tail", 1.0)],
                  light=("#ffcf6a", 14),
                  comment="Qilin de jade aux sabots de feu (Pied et Poing du Qilin) : cerf du jeu, ecailles de jade, cornes d'or, galop."),
    "Main_Ombre": dict(build=lambda: build_main(SHADOW), sillages=[("Poignet", "Arts_Sillage_Ombre", 0), ("Ongle1", "Arts_Sillage_Ombre", 0), ("Ongle3", "Arts_Sillage_Ombre", 0)],  anims={}, speed=1.0,
                       particles=[("Arts_Ki_Spectral", "Paume", 1.6)], light=("#9a5cff", 10),
                       comment="Main geante d'ombre (Main Fantome, Toucher Devorant)."),
    "Main_Sang": dict(build=lambda: build_main(BLOOD), sillages=[("Poignet", "Arts_Sillage_Sang", 0), ("Ongle1", "Arts_Sillage_Sang", 0), ("Ongle3", "Arts_Sillage_Sang", 0)],  anims={}, speed=1.0,
                      particles=[("Arts_Braises", "Paume", 1.0)], light=("#ff2a2a", 8),
                      comment="Main geante de sang (Paume de l'Ombre Sanglante, Moisson de Sang)."),
    "Main_Or": dict(build=lambda: build_main(GOLD), sillages=[("Poignet", "Arts_Sillage_Or", 0)],  anims={}, speed=1.0,
                    particles=[("Gilgamesh_Sword_Glow", "Paume", 1.2)], light=("#ffd27a", 10),
                    comment="Main geante de Ki d'or (Formation des Quatre Points, Ecailles d'Or)."),
    "Visage_Demon": dict(build=build_visage, sillages=[("Machoire", "Arts_Sillage_Sang", 0), ("Arcade", "Arts_Sillage_Ombre", 0)],  anims={}, speed=1.0,
                         particles=[("Arts_Ki_Spectral", "Visage", 1.8), ("Fire_Crest", "Oeil", 0.5)], light=("#ff3b2a", 9),
                         comment="Masque de demon (Sceau du Visage Demoniaque)."),
    "Croissant_Blanc": dict(build=lambda: build_croissant(WHITE), sillages=[(n, "Arts_Sillage_Blanc", 0) for n in _CROISSANT],  anims={}, speed=1.0, particles=[], light=("#cfe8ff", 8),
                            comment="Croissant de Ki d'epee horizontal."),
    "Croissant_Blanc_V": dict(build=lambda: build_croissant(WHITE, True), sillages=[(n, "Arts_Sillage_Blanc", 90) for n in _CROISSANT],  anims={}, speed=1.0, particles=[], light=("#cfe8ff", 8),
                              comment="Croissant de Ki d'epee vertical."),
    "Croissant_Sang": dict(build=lambda: build_croissant(BLOOD), sillages=[(n, "Arts_Sillage_Sang", 0) for n in _CROISSANT],  anims={}, speed=1.0, particles=[], light=("#ff3030", 6),
                           comment="Croissant de sang (Lames de Sang)."),
    "Croissant_Pourpre": dict(build=lambda: build_croissant(PURPLE), sillages=[(n, "Arts_Sillage_Foudre", 0) for n in _CROISSANT],  anims={}, speed=1.0, particles=[], light=("#b36bff", 8),
                              comment="Croissant de foudre pourpre (Balayage du Dragon-Tempete, Lame de la Voute)."),
    "Croissant_Ombre": dict(build=lambda: build_croissant(SHADOW), sillages=[(n, "Arts_Sillage_Ombre", 0) for n in _CROISSANT],  anims={}, speed=1.0, particles=[], light=("#7a3cff", 6),
                            comment="Croissant d'ombre (lune noire du Sceau des Deux Lunes)."),
    "Lance_Blanche": dict(build=lambda: build_lance(WHITE, 110.0, 8.0, True), sillages=[("Fuseau0", "Arts_Sillage_Blanc", 0), ("Fuseau0", "Arts_Sillage_Blanc", 90)],  anims={}, speed=1.0,
                          particles=[("Arts_Ki_Spectral", "Fuseau0", 0.8)], light=("#dff3ff", 9),
                          comment="Lance de Ki blanc au bout de l'estoc (Lame Perce-Barriere)."),
    "Aiguille_Vide": dict(build=lambda: build_lance(SHADOW, 70.0, 3.5), sillages=[("Fuseau0", "Arts_Sillage_Ombre", 0)],  anims={}, speed=1.0, particles=[], light=("#a070ff", 6),
                          comment="Aiguille de Ki du vide tiree du doigt (Doigt de la Mort)."),
    "Oeil_Vide": dict(build=build_oeil, anims={}, speed=1.0, particles=[("Arts_Ki_Spectral", "Globe", 1.2)], light=("#9a5cff", 10),
                      comment="Oeil du vide qui s'ouvre au-dessus de la cible (Oeil du Vide)."),
    "Orbe_Foudre": dict(build=lambda: build_orbe(PURPLE), sillages=[("Coeur", "Arts_Sillage_Foudre", 0), ("Coeur", "Arts_Sillage_Foudre", 90)],  anims={}, speed=1.0,
                        particles=[("Lightning_Sword", "Coeur", 1.6), ("Goblin_Decorative_Lightning", "Coeur", 0.8)],
                        light=("#b36bff", 12), comment="Boule de foudre pourpre (Embrasement Pourpre)."),
    "Dragon_Tempete": dict(same="Dragon_Spectral", sillages=[(n, "Arts_Sillage_Foudre", 0) for n in _AILES_DRAGON], sons=_VOL_DRAGON,  anims=DRAGON_ANIMS,
                           speed=1.5, particles=[("Lightning_Sword", "Chest", 2.0), ("Lightning_Sword", "Head", 1.2),
                                                 ("Lightning_Sword", "Tail3", 1.2), ("Arts_Ki_Spectral", "Chest", 1.4)],
                           light=("#c8b8ff", 16),
                           comment="Dragon-tempete (Balayage du Dragon-Tempete) : modele du dragon spectral, eclairs accroches aux os."),
    "Croissant_Or_V": dict(build=lambda: build_croissant(GOLD, True), sillages=[(n, "Arts_Sillage_Or", 90) for n in _CROISSANT],  anims={}, speed=1.0, particles=[], light=("#ffd27a", 8),
                           comment="Croissant d'or vertical (Frappe Brise-Ciel)."),
}

# Systemes de particules du mod (spawners du jeu reassembles)
PARTICLES = {
    "Arts_Braises": {"$Comment": "Braises qui s'echappent de la queue du phenix (traine).",
                     "Spawners": [{"SpawnerId": "StatusFire_Sparks_Up"}, {"SpawnerId": "Ember"}, {"SpawnerId": "FireSword_Sparks"}],
                     "BoundingRadius": 6, "CullDistance": 120},
    "Arts_Ki_Spectral": {"$Comment": "Ki spectral qui s'echappe du corps du dragon (fumee bleue et etincelles froides).",
                         "Spawners": [{"SpawnerId": "Fire_Crest_Smoke"}, {"SpawnerId": "StatusFire_Sparks_Up"}],
                         "BoundingRadius": 6, "CullDistance": 120},
    # Bouffees a duree limitee : celles-la seulement s'emettent par SpellFx.fx (les precedentes bouclent, accrochees aux os)
    "Arts_Bouffee_Feu": {"$Comment": "Bouffee de flammes et de braises qui montent (1 s) : appel du phenix, trainee, explosion.",
                         "Spawners": [{"SpawnerId": "StatusFire_Fire"}, {"SpawnerId": "StatusFire_Sparks_Up"},
                                      {"SpawnerId": "FireSword_Sparks"}],
                         "LifeSpan": 1.0, "IsImportant": True, "BoundingRadius": 6, "CullDistance": 120},
    "Arts_Ki_Or": {"$Comment": "Lueur de Ki d'or (0,6 s) : paumes qui se chargent, souffle du dragon d'or.",
                   "Spawners": [{"SpawnerId": "Fire_Crest_Sparks"}, {"SpawnerId": "Projectile_Fire_Static_Sparks"}],
                   "LifeSpan": 0.6, "IsImportant": True, "BoundingRadius": 4, "CullDistance": 100},
    "Arts_Ki_Bleu": {"$Comment": "Bouffee de Ki spectral (0,8 s) : apparition et dissipation du dragon spectral.",
                     "Spawners": [{"SpawnerId": "Fire_Crest_Smoke"}, {"SpawnerId": "StatusFire_Sparks_Up"}],
                     "LifeSpan": 0.8, "IsImportant": True, "BoundingRadius": 5, "CullDistance": 100},
    "Arts_Flamme_Or": {"$Comment": "Langue de flamme doree (0,8 s) : souffle de la Flamme Doree Brule-Ciel.",
                       "Spawners": [{"SpawnerId": "Feu_Or_Coeur"}, {"SpawnerId": "Feu_Or_Monte"}, {"SpawnerId": "Feu_Or_Etincelles"}],
                       "LifeSpan": 0.8, "IsImportant": True, "BoundingRadius": 5, "CullDistance": 100},
    "Arts_Petales": {"$Comment": "Petales roses qui tombent en tournoyant (3 s) : Voile des Fleurs Flottantes.",
                     "Spawners": [{"SpawnerId": "Arts_Petale"}],
                     "LifeSpan": 3.0, "IsImportant": True, "BoundingRadius": 8, "CullDistance": 100},
}


# Emetteurs du mod (textures du jeu)
SPAWNERS = {
    "Arts_Petale": {
        "RenderMode": "Erosion",
        "EmitOffset": {"X": {"Min": -4.5, "Max": 4.5}, "Y": {"Min": 2.0, "Max": 4.5}, "Z": {"Min": -4.5, "Max": 4.5}},
        "ParticleRotationInfluence": "None", "LinearFiltering": False, "LightInfluence": 0.4,
        "ParticleRotateWithSpawner": False, "MaxConcurrentParticles": 80,
        "ParticleLifeSpan": {"Min": 2.4, "Max": 3.2},
        "SpawnRate": {"Min": 26, "Max": 30}, "TotalParticles": {"Min": 60, "Max": 70},
        "InitialVelocity": {"Speed": {"Min": 0.2, "Max": 0.7}, "Yaw": {"Min": 0, "Max": 360}, "Pitch": {"Min": -60, "Max": -10}},
        "Attractors": [{"RadialAxis": {"X": 0, "Y": 0, "Z": 0}, "DampingMultiplier": {"X": 0.9, "Y": 0.6, "Z": 0.9},
                        "LinearAcceleration": {"X": 0.25, "Y": -0.35, "Z": 0.1}, "RadialAcceleration": 0}],
        "Particle": {
            "Texture": "Particles/Textures/Nature/Petal_GS.png", "FrameSize": {"Width": 32, "Height": 32},
            "ScaleRatioConstraint": "OneToOne",
            "Animation": {
                "0": {"FrameIndex": {"Min": 0, "Max": 3}, "Scale": {"X": {"Min": 0.35, "Max": 0.5}, "Y": {"Min": 0.35, "Max": 0.5}},
                      "Rotation": {"X": {"Min": 0, "Max": 0}, "Y": {"Min": 0, "Max": 0}, "Z": {"Min": 0, "Max": 0}},
                      "Opacity": 0, "Color": "#ffd0e4"},
                "15": {"Opacity": 1, "Color": "#ffb3d1"},
                "80": {"Opacity": 1, "Color": "#ff9cc4",
                       "Rotation": {"X": {"Min": 180, "Max": 360}, "Y": {"Min": 0, "Max": 0}, "Z": {"Min": 180, "Max": 540}}},
                "100": {"Opacity": 0, "Color": "#f38ab8",
                        "Rotation": {"X": {"Min": 240, "Max": 420}, "Y": {"Min": 0, "Max": 0}, "Z": {"Min": 240, "Max": 620}}},
            },
            "InitialAnimationFrame": {"Rotation": {"X": {"Min": 0, "Max": 360}, "Y": {"Min": 0, "Max": 0}, "Z": {"Min": 0, "Max": 360}},
                                      "Scale": {"X": {"Min": 0.35, "Max": 0.5}, "Y": {"Min": 0.3, "Max": 0.5}},
                                      "Opacity": 0, "Color": "#ffd0e4", "FrameIndex": {"Min": 0, "Max": 3}},
        },
        "SpawnBurst": False,
    },
}


# 2026-12-20 (6e vague) : lumieres des techniques. Modele vide (aucune forme) qui ne porte qu'une "Light" : Lumieres.java
# en pose une sur le lanceur pendant la technique (Lueur, faible) et une a chaque impact (Eclat, forte et breve), a la
# couleur de l'ecole ; la foudre clignote. Le sol et les murs s'eclairent comme sous une vraie flamme ou un eclair.
ECOLES_LUMIERE = {   # ecole -> (couleur de l'eclat, couleur de la lueur)
    "feu": ("#ff7a1e", "#b04a10"), "or": ("#ffc94a", "#a87a20"), "foudre": ("#d2a8ff", "#6a40b0"),
    "ki": ("#fff0b4", "#a89a60"), "ombre": ("#9050ff", "#4a2490"), "sang": ("#ff2424", "#901010"),
    "fleurs": ("#ff9ad2", "#a05080"), "blanc": ("#dcefff", "#7a90b0"),
}
MODELE_VIDE = "Items/Weapons/artefacts/Artefact_Sword_Tenryumaru_Main_Vide.blockymodel"
# Traces laissees au sol a chaque impact (Arts_Residu_<Ecole>, quelques secondes) : particules en boucle du jeu portees
# par le modele vide (elles vivent autant que l'entite) + lueur. Pas de trace pour les fleurs (les petales retombent deja).
RESIDUS = {
    "feu": [("Fire_AoE", 0.45), ("Arts_Braises", 0.8)],                 # sol qui brule
    "or": [("Feu_Or", 0.8), ("Block_Treasure_Sparks", 1.2)],             # flammeches d'or
    "foudre": [("Goblin_Decorative_Lightning", 1.0), ("Goblin_Decorative_Sparks", 1.2)],   # arcs qui crepitent
    "ki": [("Block_Treasure_Sparks", 1.5), ("Feu_Or", 0.4)],             # poussiere de Ki doree
    "ombre": [("Arts_Ki_Spectral", 1.0)],                                # brume d'ame
    "sang": [("Blood_Effect_Daggers", 0.9)],                             # gouttes de sang
    "blanc": [("Block_Gem_Sparks", 1.5), ("Block_Treasure_Sparks", 0.8)],   # eclats de lame qui scintillent
}


def write_lumieres():
    for ecole, (eclat, lueur) in ECOLES_LUMIERE.items():
        for kind, color, radius in (("Eclat", eclat, 16), ("Lueur", lueur, 7)):
            json.dump({"$Comment": f"Lumiere invisible ({kind.lower()}, ecole {ecole}) des techniques martiales : Lumieres.java. "
                                   "Genere par scripts/runes/arts/gen_figures_martiales.py.",
                       "Model": MODELE_VIDE, "Texture": "Items/Projectiles/Projectile_default.png",
                       "MinScale": 1.0, "MaxScale": 1.0,
                       "HitBox": {"Max": {"X": 2.0, "Y": 0.01, "Z": 0.01}, "Min": {"X": -2.0, "Y": -0.01, "Z": -0.01}},
                       "Light": {"Color": color, "Radius": radius}},
                      open(os.path.join(SERVER_MODELS, f"Arts_{kind}_{ecole.capitalize()}.json"), "w"), indent=2, ensure_ascii=False)
        if ecole in RESIDUS:
            json.dump({"$Comment": f"Trace au sol (ecole {ecole}) laissee par les impacts des techniques martiales : Lumieres.java. "
                                   "Genere par scripts/runes/arts/gen_figures_martiales.py.",
                       "Model": MODELE_VIDE, "Texture": "Items/Projectiles/Projectile_default.png",
                       "MinScale": 1.0, "MaxScale": 1.0,
                       "HitBox": {"Max": {"X": 2.0, "Y": 0.01, "Z": 0.01}, "Min": {"X": -2.0, "Y": -0.01, "Z": -0.01}},
                       "Particles": [{"SystemId": sid, "TargetNodeName": "R-Attachment", "Scale": sc} for sid, sc in RESIDUS[ecole]],
                       "Light": {"Color": lueur, "Radius": 6}},
                      open(os.path.join(SERVER_MODELS, f"Arts_Residu_{ecole.capitalize()}.json"), "w"), indent=2, ensure_ascii=False)


def write():
    os.makedirs(os.path.join(COMMON, MODEL_DIR), exist_ok=True)
    os.makedirs(SERVER_MODELS, exist_ok=True)
    built = {}
    for name, f in FIGURES.items():
        src = f.get("same", name)                        # "same" : reprend le modele et la texture d'une autre figure
        if "same" in f:
            root, tex = built[src]
        else:
            root, tex = f["build"]()
        n = sum(1 for _ in walk(root))
        assert n <= 255, f"{name} : {n} noeuds (limite 256)"
        h, w = len(tex), len(tex[0])
        assert w % 32 == 0 and h % 32 == 0, (name, w, h)
        if "same" not in f:
            json.dump({"nodes": [root], "lod": "auto"}, open(os.path.join(COMMON, MODEL_DIR, name + ".blockymodel"), "w"), indent=1)
            png.write(os.path.join(COMMON, MODEL_DIR, name + ".png"), w, h, tex)
        asset = {
            "$Comment": f["comment"] + " Genere par scripts/runes/arts/gen_figures_martiales.py ; deplace par Figures.java. "
                                       "HitBox large en X : le serveur masque (LOD) les entites a hitbox trop petite.",
            "Model": MODEL_DIR + "/" + src + ".blockymodel",
            "Texture": MODEL_DIR + "/" + src + ".png",
            "MinScale": 0.5, "MaxScale": 8.0,
            "HitBox": {"Max": {"X": 2.0, "Y": 0.01, "Z": 0.01}, "Min": {"X": -2.0, "Y": -0.01, "Z": -0.01}},
            "AnimationSets": {k: {"Animations": [dict({"Animation": v, "Speed": f["speed"], "BlendingDuration": 0.2},
                                                      **({"Looping": False} if k in ONE_SHOT else {}),
                                                      **({"SoundEventId": f["sons"][k]} if k in f.get("sons", {}) else {}))]}
                              for k, v in f["anims"].items()},
            "Trails": [{"TargetNodeName": node, "TrailId": tid, "PositionOffset": {"X": 0, "Y": 0, "Z": 0},
                        "RotationOffset": {"Pitch": 0, "Roll": roll, "Yaw": 0}} for node, tid, roll in f.get("sillages", [])],
            "Particles": [{"SystemId": s, "TargetNodeName": node, "Scale": sc} for s, node, sc in f["particles"]],
            "Light": {"Color": f["light"][0], "Radius": f["light"][1]},
        }
        if not asset["AnimationSets"]:
            del asset["AnimationSets"]                     # figure fixe (main, masque, croissant) : pas d'animation
        if not asset["Particles"]:
            del asset["Particles"]
        if not asset["Trails"]:
            del asset["Trails"]
        json.dump(asset, open(os.path.join(SERVER_MODELS, "Arts_" + name + ".json"), "w"), indent=2, ensure_ascii=False)
        built[name] = (root, tex)
        print(f"{name}: {n} noeuds, texture {w}x{h}")
    tdir = os.path.join(RES, "Server", "Entity", "Trails")
    for tid, (a, b, w, life) in SILLAGES.items():
        json.dump({"TexturePath": "Trails/Signature.png", "LifeSpan": life, "Roll": 0,
                   "Start": {"Color": f"rgba({a}, 1)", "Width": w}, "End": {"Color": f"rgba({b}, 0.15)", "Width": 0},
                   "LightInfluence": 0, "Smooth": True, "RenderMode": "BlendLinear"},
                  open(os.path.join(tdir, tid + ".json"), "w"), indent=2)
    pdir = os.path.join(RES, "Server", "Particles", "Eldanior", "Arts")
    os.makedirs(pdir, exist_ok=True)
    for pid, sysdef in PARTICLES.items():
        json.dump(sysdef, open(os.path.join(pdir, pid + ".particlesystem"), "w"), indent=2)
    os.makedirs(os.path.join(pdir, "Spawners"), exist_ok=True)
    for sid, spdef in SPAWNERS.items():
        json.dump(spdef, open(os.path.join(pdir, "Spawners", sid + ".particlespawner"), "w"), indent=2)
    write_lumieres()
    return built


def sheet(built):
    tmp = os.environ.get("TMPDIR", "/tmp")
    frames = []
    for name, (root, tex) in built.items():
        if "same" in FIGURES[name]:
            continue
        views = ((35, 15), (120, 20), (0, 80)) if name in ("Phenix", "Dragon_Spectral", "Dragon_Or", "Qilin") else ((20, 10), (70, 25))
        if "only" in os.environ and name not in os.environ["only"].split(","):
            continue
        for yaw, pitch in views:
            frames.append(K.render_node(root, tex, 256, yaw, pitch))
    path = os.path.join(tmp, "figures_martiales.png")
    K.sheet(path, frames, 256)
    print("planche :", path)


if __name__ == "__main__":
    b = write()
    if "sheet" in sys.argv:
        sheet(b)
