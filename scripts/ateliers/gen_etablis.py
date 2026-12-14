"""Etablis dedies des ateliers (ateliers/Etablis, 2026-12-07) : un bloc par atelier, avec son propre modele.

Decisions de l'utilisateur : l'etabli est un bloc que le joueur achete a l'artisan et pose lui-meme (jamais pose
automatiquement a cote du PNJ, 2026-12-09) ; F ouvre la fenetre de l'atelier sans le cout de l'artisan (meme parchemin,
meme niveau de metier, memes durees), seulement avec la competence du metier.

v2 (2026-12-09, d'apres des captures d'un autre serveur : « adapte et realiste », taille et objets) : chaque etabli fait
comme ceux du jeu 2 blocs de large vers -X (x de -48 a 16), 1 bloc de profondeur, 1 a 3 blocs de haut, garni d'objets (voir
la docstring de chaque fonction). Hitbox en plusieurs boites (unites du modele -> blocs depuis le coin, comme le jeu) : le
jeu pose et retire lui-meme les cases annexes (BlockOperations.setBlock).

Decision du 2026-12-07 (v2) : F sur un etabli demande la competence du metier (ateliers/Etablis.canWork) ; les etablis du
jeu sont bloques (Leveling/systems/CraftingRestrictionSystem).

Echelle des blocs : 32 unites = 1 bloc ; origine = centre bas de la case de base, +Z = face vers le joueur. Textures : celles
des blocs du jeu, posees en coordonnees du monde (1 px par unite ; pierres desaturees puis teintees, option tone), et
quelques matieres peintes (cuir, verre, braise...). Controle des faces coplanaires a chaque generation (ligne « ! »).

Ecrit : Common/Blocks/Eldanior/Etablis/<Atelier>.blockymodel (+ _Texture.png), Server/Item/Items/Bench/Eldanior/
Eldanior_Etabli_<Atelier>.json, Server/Item/Block/Hitboxes/Bench/Eldanior_Etabli_<Atelier>.json, icones 64 px.

Usage : python3 scripts/ateliers/gen_etablis.py <src/main/resources> [dossier_apercu]
"""
import json, math, os, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
sys.path.insert(0, os.path.join(HERE, "..", "minerai"))
import png  # noqa: E402
from vanilla_assets import vanilla  # noqa: E402

RES = sys.argv[1]
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
COMMON = os.path.join(RES, "Common")
SERVER = os.path.join(RES, "Server")
MODEL_DIR = "Blocks/Eldanior/Etablis"
ATLAS_W = 512
FACE_LIGHT = {"front": 1.0, "back": 0.8, "left": 0.88, "right": 0.88, "top": 1.1, "bottom": 0.55}
ID_Q = {"x": 0, "y": 0, "z": 0, "w": 1}


def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def dk(c, k=0.7):
    return tuple(v * k for v in c)


def hsh(x, y, s=0):
    n = (x * 374761393 + y * 668265263 + s * 2147483647) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 1023) / 1023.0


# ---------------------------------------------------------------------------------------------------------------------
# Matieres : paint(face, w, h, (x, y, z) coin bas de la boite) -> image RGBA
_tiles = {}


def tile(name):
    if name not in _tiles:
        _tiles[name] = vanilla("Common/BlockTextures/%s.png" % name)[2]
    return _tiles[name]


def world_uv(face, i, j, w, h, o):
    x, y, z = o
    if face == "front":
        return x + i, -(y + h) + j
    if face == "back":
        return -(x + w) + i, -(y + h) + j
    if face in ("left", "right"):
        return z + i, -(y + h) + j
    return x + i, z + j


def shade(face, j, h, i, w, edge=0.86):
    k = FACE_LIGHT[face]
    if face not in ("top", "bottom"):
        k *= 1.06 - 0.16 * (j + 0.5) / max(1, h)
    if min(i, j, w - 1 - i, h - 1 - j) == 0 and min(w, h) > 3:
        k *= edge
    return k


def lum(p):
    return 0.3 * p[0] + 0.59 * p[1] + 0.11 * p[2]


def mat(name, top=None, light=1.0, tint=None, frame=None, tone=None):
    """Texture vanilla de bloc (frame : premiere case carree d'une texture animee en bande, comme la lave). tone : couleur
    moyenne voulue ; la texture est desaturee puis teintee (les pierres du jeu sont jaunatres, le jeu les teinte lui-meme)."""
    def paint(face, w, h, o):
        tex = tile(top if top and face in ("top", "bottom") else name)
        th, tw = len(tex), len(tex[0])
        avg = sum(lum(p) for r in tex for p in r) / float(th * tw) if tone else 1
        if frame:
            th = min(th, tw)
        img = []
        for j in range(h):
            row = []
            for i in range(w):
                u, v = world_uv(face, i, j, w, h, o)
                p = tex[int(v) % th][int(u) % tw]
                if tone:
                    p = tuple(lum(p) / avg * c for c in tone)
                if tint:
                    p = mix(p, tint[0], tint[1])
                k = shade(face, j, h, i, w) * light
                row.append([clamp(p[0] * k), clamp(p[1] * k), clamp(p[2] * k), 255])
            img.append(row)
        return img
    return paint


def flat(c, grain=0.1, light=1.0, seed=0):
    def paint(face, w, h, o):
        img = []
        for j in range(h):
            row = []
            for i in range(w):
                u, v = world_uv(face, i, j, w, h, o)
                g = 1 + grain * (hsh(int(u), int(v), seed) - 0.5) * 2
                k = shade(face, j, h, i, w) * light * g
                row.append([clamp(c[0] * k), clamp(c[1] * k), clamp(c[2] * k), 255])
            img.append(row)
        return img
    return paint


def leather(c):
    """Cuir : grain, coutures claires sur le pourtour des faces."""
    base = flat(c, 0.14)

    def paint(face, w, h, o):
        img = base(face, w, h, o)
        if w > 5 and h > 5:
            for i in range(1, w - 1, 2):
                for j in (1, h - 2):
                    img[j][i][:3] = [clamp(v * 1.35) for v in c]
        return img
    return paint


def glow(c):
    """Matiere lumineuse (braise, cristal, flamme) : a rendre en fullbright."""
    def paint(face, w, h, o):
        img = []
        for j in range(h):
            row = []
            for i in range(w):
                u, v = world_uv(face, i, j, w, h, o)
                t = hsh(int(u), int(v), 7)
                p = mix(c, (255, 250, 220), 0.35 * t)
                row.append([clamp(p[0]), clamp(p[1]), clamp(p[2]), 255])
            img.append(row)
        return img
    return paint


def glass(c):
    def paint(face, w, h, o):
        img = flat(c, 0.04, 1.05)(face, w, h, o)
        for j in range(min(h, 3)):
            if j < w:
                img[j][min(w - 1, j + 1)][:3] = [clamp(v * 1.5 + 40) for v in c]
        return img
    return paint


def lines(c, line, step=2, vertical=True):
    """Fils tendus (metier a tisser), lattes : lignes regulieres."""
    def paint(face, w, h, o):
        img = flat(c, 0.06)(face, w, h, o)
        for j in range(h):
            for i in range(w):
                if (i if vertical else j) % step == 0:
                    img[j][i][:3] = [clamp(v * shade(face, j, h, i, w)) for v in line]
        return img
    return paint


def fish(c, belly):
    def paint(face, w, h, o):
        img = flat(c, 0.12)(face, w, h, o)
        for j in range(h):
            for i in range(w):
                if j > h * 0.55:
                    img[j][i][:3] = [clamp(v * shade(face, j, h, i, w)) for v in belly]
                elif (i + j) % 3 == 0:
                    img[j][i][:3] = [clamp(v * 0.85) for v in img[j][i][:3]]
        if face in ("front", "back") and w > 3 and h > 2:
            img[1][1][:3] = [20, 20, 24]
        return img
    return paint


def runes(c, line):
    def paint(face, w, h, o):
        img = mat("Rock_Marble_Brick_Side", light=0.9)(face, w, h, o)
        if face in ("front", "back", "left", "right") and h > 4:
            for i in range(1, w - 1):
                if hsh(i, 3, 5) > 0.45:
                    for j in range(h // 2 - 1, h // 2 + 1):
                        img[j][i][:3] = list(line)
        return img
    return paint


PLANK = mat("Wood_Softwood_Planks_02")
PLANK_DARK = mat("Wood_Darkwood_Planks")
PLANK_LIGHT = mat("Wood_Lightwood_Planks")
PLANK_RED = mat("Wood_Redwood_Planks")
PLANK_DRY = mat("Wood_Drywood_Planks")
HARD = mat("Wood_Hardwood_Planks")
TRUNK = mat("Wood_Fir_Trunk_Side", top="Wood_Fir_Trunk_Top")
TRUNK_END = mat("Wood_Fir_Trunk_Top")
STRIPPED = mat("Stripped_Log_Side", top="Wood_Fir_Trunk_Top")
STONE_BRICK = mat("Rock_Stone_Brick", tone=(118, 118, 122))
COBBLE = mat("Rock_Stone_Cobble_Side", top="Rock_Stone_Cobble_Top", tone=(110, 110, 114))
STONE = mat("Rock_Stone", tone=(132, 132, 134))
STONE_SMOOTH = mat("Rock_Stone", light=1.05, tone=(150, 148, 144), tint=((200, 198, 192), 0.25))
BASALT_BRICK = mat("Rock_Basalt_Brick", tone=(66, 64, 68))
BASALT = mat("Rock_Basalt_Cobblestone", top="Rock_Basalt_Cobblestone_Top", tone=(58, 56, 60))
CALCITE = mat("Calcite", top="Calcite_Top", tint=((246, 242, 232), 0.35))
BRICK = mat("Clay_Brick_Raw_Side", top="Clay_Brick_Raw_Top")
BRICK_DARK = mat("Clay_Brick_Raw_Side", top="Clay_Brick_Raw_Top", light=0.62)
MARBLE = mat("Rock_Marble", tint=((236, 232, 224), 0.3))
MARBLE_BRICK = mat("Rock_Marble_Brick_Side", top="Rock_Marble_Brick_Top")
IRON = mat("Metal_Iron")
IRON_DARK = mat("Metal_Iron", light=0.7)
IRON_BLACK = mat("Metal_Iron", light=0.42)
COPPER = mat("Metal_Copper")
BRONZE = mat("Metal_Bronze")
LAVA = mat("Fluid_Lava", frame=True, light=1.15)
WATER = mat("Fluid_Water", frame=True)
HAY = mat("Deco_Hay_Side", top="Deco_Hay_Top")
CLAY = mat("Clay_Orange", light=0.95)
DIRT = mat("Soil_Dirt")
CLOTH_RED, CLOTH_BLUE, CLOTH_WHITE, CLOTH_PURPLE, CLOTH_GREEN, CLOTH_GRAY = (
    mat("Cloth_" + c) for c in ("Red", "Blue", "White", "Purple", "Green", "Gray_Light"))
LEATHER = leather((122, 78, 44))
LEATHER_DARK = leather((70, 44, 28))
LEATHER_TAN = leather((176, 124, 78))
HIDE = leather((190, 150, 104))
EMBER = glow((255, 140, 40))
FLAME = glow((255, 190, 70))
CRYSTAL = glow((120, 210, 255))
RUNE_GLOW = glow((110, 180, 255))
SOOT = flat((34, 30, 30), 0.12)
GOLD = flat((230, 186, 80), 0.12)
SAWDUST = flat((222, 190, 132), 0.2)
GREEN = flat((70, 140, 60), 0.18)
GREEN_DARK = flat((44, 100, 46), 0.18)
PAPER = flat((236, 226, 196), 0.06)
ROPE = flat((196, 170, 120), 0.18)
WAX = flat((240, 232, 210), 0.05)
BLUEPRINT = lines((52, 92, 160), (190, 210, 240), 4)
NET = lines((150, 140, 110), (84, 74, 56), 3)
WARP = lines((222, 210, 180), (150, 132, 100), 2)
COAL = flat((40, 38, 40), 0.3)
BREAD = flat((196, 140, 70), 0.15)
CHEESE = flat((240, 200, 90), 0.08)


# ---------------------------------------------------------------------------------------------------------------------
# Noeuds et atlas
def q_axis(axis, deg):
    s = math.sin(math.radians(deg) / 2)
    return {"x": axis[0] * s, "y": axis[1] * s, "z": axis[2] * s, "w": math.cos(math.radians(deg) / 2)}


def qmul(a, b):
    return {"w": a["w"] * b["w"] - a["x"] * b["x"] - a["y"] * b["y"] - a["z"] * b["z"],
            "x": a["w"] * b["x"] + a["x"] * b["w"] + a["y"] * b["z"] - a["z"] * b["y"],
            "y": a["w"] * b["y"] - a["x"] * b["z"] + a["y"] * b["w"] + a["z"] * b["x"],
            "z": a["w"] * b["z"] + a["x"] * b["y"] - a["y"] * b["x"] + a["z"] * b["w"]}


def qrot(q, v):
    p = {"w": 0, "x": v[0], "y": v[1], "z": v[2]}
    c = {"w": q["w"], "x": -q["x"], "y": -q["y"], "z": -q["z"]}
    r = qmul(qmul(q, p), c)
    return (r["x"], r["y"], r["z"])


def vec(v):
    return {"x": round(v[0], 4), "y": round(v[1], 4), "z": round(v[2], 4)}


def round_q(q):
    return {k: round(q[k], 6) for k in "xyzw"}


class Atlas:
    def __init__(self):
        self.x = self.y = self.row = 0
        self.blits, self.cache, self.ids = [], {}, 0

    def put(self, img):
        key = repr(img)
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
        H = max(32, (self.y + self.row + 31) // 32 * 32)
        tex = [[[0, 0, 0, 0] for _ in range(ATLAS_W)] for _ in range(H)]
        for (x0, y0), img in self.blits:
            for y, row in enumerate(img):
                for x, c in enumerate(row):
                    tex[y0 + y][x0 + x] = list(c)
        return ATLAS_W, H, tex

    def nid(self):
        self.ids += 1
        return str(self.ids)


atlas = None


def uv(pos):
    return {"offset": {"x": pos[0], "y": pos[1]}, "mirror": {"x": False, "y": False}, "angle": 0}


def box(name, center, size, paint, q=ID_Q, lit=False):
    sx, sy, sz = [max(1, int(round(s))) for s in size]
    o = (int(round(center[0] - size[0] / 2.0)), int(round(center[1] - size[1] / 2.0)), int(round(center[2] - size[2] / 2.0)))
    dims = {"front": (sx, sy), "back": (sx, sy), "left": (sz, sy), "right": (sz, sy), "top": (sx, sz), "bottom": (sx, sz)}
    stretch = {"x": size[0] / float(sx), "y": size[1] / float(sy), "z": size[2] / float(sz)}
    layout = {f: uv(atlas.put(paint(f, w, h, o))) for f, (w, h) in dims.items()}
    return {"id": atlas.nid(), "name": name, "position": vec(center), "orientation": round_q(q),
            "shape": {"type": "box", "offset": vec((0, 0, 0)), "stretch": {k: round(v, 4) for k, v in stretch.items()},
                      "settings": {"size": {"x": sx, "y": sy, "z": sz}}, "textureLayout": layout, "unwrapMode": "custom",
                      "visible": True, "doubleSided": False, "shadingMode": "fullbright" if lit else "flat"},
            "children": []}


def group(name, pos, children, q=ID_Q):
    return {"id": atlas.nid(), "name": name, "position": vec(pos), "orientation": round_q(q),
            "shape": {"type": "none", "offset": vec((0, 0, 0)), "stretch": {"x": 1, "y": 1, "z": 1}, "settings": {},
                      "textureLayout": {}, "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "flat"},
            "children": list(children)}


def rod(name, a, b, thick, paint, lit=False, depth=None):
    """Barre de a vers b (meme methode que la Statue des Classes)."""
    d = [b[i] - a[i] for i in range(3)]
    L = math.sqrt(sum(c * c for c in d))
    mid = tuple((a[i] + b[i]) / 2.0 for i in range(3))
    if abs(d[2]) < 1e-6:
        q = q_axis((0, 0, 1), math.degrees(math.atan2(d[1], d[0])) - 90)
        return box(name, mid, (thick, L, depth if depth else thick), paint, q=q, lit=lit)
    n = [c / L for c in d]
    axis = (n[2], 0.0, -n[0])
    s = math.hypot(axis[0], axis[2])
    q = ID_Q if s < 1e-6 else q_axis((axis[0] / s, 0, axis[2] / s), math.degrees(math.atan2(s, n[1])))
    return box(name, mid, (thick, L, thick), paint, q=q, lit=lit)


def yrot(deg):
    return q_axis((0, 1, 0), deg)


def drum(name, center, width, height, paint, band=None, bands=()):
    """Tonneau, cuve, pot : prisme a 8 pans (deux boites, la seconde tournee de 45 degres), cerclages facultatifs."""
    s = width * 0.83
    out = [box(name, center, (s, height, s), paint), box(name + "_Pans", center, (s * 0.999, height * 0.998, s * 0.999), paint, q=yrot(45))]
    for k, y in enumerate(bands):
        out += [box("%s_Cercle%d" % (name, k), (center[0], y, center[2]), (s + 0.6, 1.2, s + 0.6), band),
                box("%s_Cercle%d_Pans" % (name, k), (center[0], y + 0.05, center[2]), (s + 0.6, 1.2, s + 0.6), band, q=yrot(45))]
    return out


def legs4(prefix, x, z, top, thick, paint, y0=0.0):
    """Quatre pieds aux coins (+-x, +-z) jusqu'a top."""
    return [box("%s%d" % (prefix, i), (sx * x, (y0 + top) / 2.0, sz * z), (thick, top - y0, thick), paint)
            for i, (sx, sz) in enumerate(((-1, -1), (1, -1), (-1, 1), (1, 1)))]


def table(top_paint, leg_paint, w=30, d=22, h=22, th=3, shelf=None, z=0.0):
    kids = [box("Plateau", (0, h - th / 2.0, z), (w, th, d), top_paint)]
    kids += legs4("Pied", w / 2.0 - 2.5, d / 2.0 - 2.5, h - th, 3, leg_paint)
    kids = [k if not k["name"].startswith("Pied") else dict(k, position=vec((k["position"]["x"], k["position"]["y"], k["position"]["z"] + z))) for k in kids]
    if shelf:
        kids.append(box("Tablette", (0, 5, z), (w - 3, 2, d - 4), shelf))
    return kids


# ---------------------------------------------------------------------------------------------------------------------
# Pieces communes (v2, 2026-12-07) : coordonnees en coins (x0, y0, z0) - (x1, y1, z1), unites du modele (32 = 1 bloc).
# Emprise des etablis : comme ceux du jeu, 2 blocs de large vers -X (x de -48 a 16), 1 bloc de profondeur (z de -16 a 16).
def bx(name, x0, y0, z0, x1, y1, z1, paint, lit=False, q=ID_Q):
    return box(name, ((x0 + x1) / 2.0, (y0 + y1) / 2.0, (z0 + z1) / 2.0), (x1 - x0, y1 - y0, z1 - z0), paint, q=q, lit=lit)


def ends(side, end, faces):
    """Peinture d'une bille : bois de bout (cernes) sur les faces d'extremite."""
    def paint(face, w, h, o):
        return (end if face in faces else side)(face, w, h, o)
    return paint


def log_x(name, x0, x1, y, z, d, paint=TRUNK, end=TRUNK_END):
    s, c, p = d * 0.83, ((x0 + x1) / 2.0, y, z), ends(paint, end, ("left", "right"))
    return [box(name, c, (x1 - x0, s, s), p), box(name + "_Pans", c, (x1 - x0 - 0.1, s * 0.999, s * 0.999), p, q=q_axis((1, 0, 0), 45))]


def log_z(name, z0, z1, x, y, d, paint=TRUNK, end=TRUNK_END):
    s, c, p = d * 0.83, (x, y, (z0 + z1) / 2.0), ends(paint, end, ("front", "back"))
    return [box(name, c, (s, s, z1 - z0), p), box(name + "_Pans", c, (s * 0.999, s * 0.999, z1 - z0 - 0.1), p, q=q_axis((0, 0, 1), 45))]


def disc_xy(name, c, r, t, paint, lit=False):
    s = 2 * r * 0.83
    return [box(name, c, (s, s, t), paint, lit=lit), box(name + "_Pans", c, (s * 0.999, s * 0.999, t * 0.98), paint, q=q_axis((0, 0, 1), 45), lit=lit)]


def disc_yz(name, c, r, t, paint):
    s = 2 * r * 0.83
    return [box(name, c, (t, s, s), paint), box(name + "_Pans", c, (t * 0.98, s * 0.999, s * 0.999), paint, q=q_axis((1, 0, 0), 45))]


def legs(prefix, x0, x1, z0, z1, h, w, paint, y0=0.0):
    return [bx("%s%d" % (prefix, i), x, y0, z, x + w, h, z + w, paint)
            for i, (x, z) in enumerate(((x0, z0), (x1 - w, z0), (x0, z1 - w), (x1 - w, z1 - w)))]


def bench_table(prefix, x0, x1, z0, z1, h, top, leg, th=3, legw=3.5, shelf=None, shelf_y=6, inset=1.5):
    k = [bx(prefix + "_Plateau", x0, h - th, z0, x1, h, z1, top)]
    k += legs(prefix + "_Pied", x0 + inset, x1 - inset, z0 + inset, z1 - inset, h - th, legw, leg)
    k.append(bx(prefix + "_Ceinture", x0 + inset + legw, h - th - 3, z1 - inset - legw / 2.0 - 0.6,
                x1 - inset - legw, h - th, z1 - inset - legw / 2.0 + 0.6, leg))
    if shelf:
        k.append(bx(prefix + "_Tablette", x0 + inset + 0.4, shelf_y, z0 + inset + 0.4, x1 - inset - 0.4, shelf_y + 2, z1 - inset - 0.4, shelf))
    return k


def shelf_unit(prefix, x0, x1, z0, z1, y0, y1, levels, paint, divs=()):
    k = [bx(prefix + "_Cote_G", x0, y0, z0, x0 + 2, y1, z1, paint), bx(prefix + "_Cote_D", x1 - 2, y0, z0, x1, y1, z1, paint),
         bx(prefix + "_Fond", x0 + 2, y0, z0, x1 - 2, y1, z0 + 1, paint),
         bx(prefix + "_Dessus", x0 - 0.5, y1, z0 - 0.3, x1 + 0.5, y1 + 2, z1 + 0.5, paint)]
    k += [bx("%s_Rayon%d" % (prefix, i), x0 + 2, y, z0 + 1, x1 - 2, y + 1.5, z1 - 0.3, paint) for i, y in enumerate(levels)]
    k += [bx("%s_Separation%d" % (prefix, i), x - 0.75, y0, z0 + 1.2, x + 0.75, y1, z1 - 0.6, paint) for i, x in enumerate(divs)]
    return k


def spool(name, x, y, z, c, h=6.0):
    return [bx(name, x - 1.4, y, z - 1.4, x + 1.4, y + h, z + 1.4, PLANK_LIGHT),
            bx(name + "_Fil", x - 2.0, y + 0.9, z - 2.0, x + 2.0, y + h - 0.9, z + 2.0, flat(c, 0.12))]


def jar(name, x, y, z, w, h, c, lit=False):
    k = [bx(name, x - w / 2.0, y, z - w / 2.0, x + w / 2.0, y + h, z + w / 2.0, glass(c))]
    if lit:
        k.append(bx(name + "_Lueur", x - w / 2.0 + 0.4, y + 0.3, z - w / 2.0 + 0.4, x + w / 2.0 - 0.4, y + h * 0.6, z + w / 2.0 - 0.4, glow(c), lit=True))
    k.append(bx(name + "_Bouchon", x - w * 0.3, y + h, z - w * 0.3, x + w * 0.3, y + h + 1.2, z + w * 0.3, PLANK))
    return k


def candle(name, x, y, z, h):
    return [bx(name, x - 1, y, z - 1, x + 1, y + h, z + 1, WAX), bx(name + "_Flamme", x - 0.5, y + h, z - 0.5, x + 0.5, y + h + 1.8, z + 0.5, FLAME, lit=True)]


def pot(name, x, y, z, s, leaf=GREEN):
    return [bx(name, x - s / 2.0, y, z - s / 2.0, x + s / 2.0, y + s * 0.9, z + s / 2.0, CLAY),
            bx(name + "_Terre", x - s / 2.0 + 0.6, y + s * 0.9, z - s / 2.0 + 0.6, x + s / 2.0 - 0.6, y + s * 0.9 + 0.3, z + s / 2.0 - 0.6, DIRT),
            bx(name + "_Tige", x - 0.5, y + s * 0.9, z - 0.5, x + 0.5, y + s * 0.9 + s * 0.6, z + 0.5, GREEN_DARK),
            box(name + "_Feuilles", (x, y + s * 1.5 + 0.6, z), (s * 0.8, s * 0.45, s * 0.8), leaf, q=yrot(20)),
            box(name + "_Feuilles2", (x, y + s * 1.5 + 0.7, z), (s * 0.55, s * 0.5, s * 0.55), leaf, q=q_axis((0, 1, 0), 65))]


def fish_box(name, x, y, z, length, c, rot=0, vertical=False):
    if vertical:
        return [box(name, (x, y, z), (3, length, 1.6), fish(c, (220, 220, 210))),
                box(name + "_Queue", (x, y - length / 2.0 - 1.2, z), (4, 2.4, 1.2), fish(c, c))]
    dx, dz = math.cos(math.radians(rot)), -math.sin(math.radians(rot))
    return [box(name, (x, y + 1.3, z), (length, 2.6, 3.8), fish(c, (220, 220, 210)), q=yrot(rot)),
            box(name + "_Queue", (x + dx * (length / 2.0 + 1.2), y + 1.2, z + dz * (length / 2.0 + 1.2)), (2.4, 2.2, 4.2), fish(c, c), q=yrot(rot))]


def shift(nodes, dx=0.0, dy=0.0, dz=0.0):
    for n in nodes:
        p = n["position"]
        n["position"] = vec((p["x"] + dx, p["y"] + dy, p["z"] + dz))
    return nodes


FULL = (-48, 0, -16, 16, 32, 16)                       # bas de l'etabli : les deux cases pleines


# ---------------------------------------------------------------------------------------------------------------------
# Les 16 etablis. Chacun rend (noeuds, lumiere, boites de collision en unites du modele).
def scierie():
    """Scie circulaire sur banc cercle de fer, grume en cours de sciage ; a cote, table sombre chargee de billes."""
    k = legs("Pied", -45, -13, -10, 10, 22, 4, PLANK_DARK)
    for i, y in enumerate((5, 16.5)):
        k += [bx("Cercle_%d_%d" % (i, j), x - 0.4, y, z - 0.4, x + 4.4, y + 1.5, z + 4.4, IRON_BLACK)
              for j, (x, z) in enumerate(((-45, -10), (-17, -10), (-45, 6), (-17, 6)))]
    k += [bx("Entretoise_Arriere", -41, 9, -9, -17, 11, -7, PLANK), bx("Entretoise_Avant", -41, 9, 7, -17, 11, 9, PLANK),
          bx("Banc", -46, 22, -11, -12, 26, 11, PLANK),
          bx("Banc_Fer_Avant", -46.4, 22.5, 10.6, -11.6, 25.5, 11.6, IRON_BLACK), bx("Banc_Fer_Arriere", -46.4, 22.5, -11.6, -11.6, 25.5, -10.6, IRON_BLACK)]
    k += disc_xy("Lame", (-29, 26, 0), 12, 0.8, IRON)
    k += log_x("Grume", -45, -27, 31, 0, 11)
    k += [bx("Planche_Sciee", -25, 26, -4, -13, 28, 4, PLANK_LIGHT), box("Planche_Sciee2", (-19, 29, 0), (10, 2, 7), PLANK_LIGHT, q=yrot(7)),
          bx("Carter_Montant", -31, 26, -11, -27, 44, -8, PLANK_DARK), bx("Carter", -37, 40, -8, -21, 43, 3, PLANK_DARK),
          bx("Carter_Fer", -37.4, 39.4, 2.6, -20.6, 42.4, 3.6, IRON_BLACK)]
    k += disc_xy("Volant_Cercle", (-38, 15, 12.3), 7.4, 0.8, IRON_BLACK) + disc_xy("Volant", (-38, 15, 12.6), 6.6, 1, PLANK_DARK)
    k += [bx("Volant_Axe", -39, 14, 10, -37, 16, 12, IRON), bx("Volant_Poignee", -34, 18, 13.1, -32.6, 19.4, 15.2, PLANK_LIGHT)]
    k += bench_table("Table", -9, 15, -13, 13, 18, PLANK_DARK, PLANK_DARK, th=3)
    for i, x in enumerate((-5, 2, 9)):
        k += log_z("Bille_%d" % i, -11, 11, x, 21.5, 8)
    k += log_z("Bille_3", -10, 10, -1.5, 27.3, 8) + log_z("Bille_4", -10.5, 9.5, 5.5, 27.3, 8) + log_z("Bille_5", -9, 9, 2, 33, 7.5)
    k += [bx("Sciure", -36, 0, -6, -22, 1, 8, SAWDUST), bx("Sciure_Tas", -33, 1, -3, -25, 2, 5, SAWDUST),
          bx("Planches_Sol", -7, 0, -10, 13, 2, -3, PLANK_LIGHT), bx("Planches_Sol2", -6, 2, -9.5, 12, 4, -3.5, PLANK_RED)]
    return k, None, [FULL, (-46, 32, -12, 14, 44, 12)]


def forge():
    """Etabli d'armurier en fer noir, outils pendus au panneau du fond, bois sous le plateau ; enclume sur son pied."""
    k = bench_table("Table", -46, -6, -13, 12, 30, IRON_BLACK, IRON_BLACK, th=3, shelf=PLANK_DARK, shelf_y=7)
    k.append(bx("Table_Rebord", -46.4, 25.5, 11.6, -5.6, 27.5, 12.4, IRON_DARK))
    for i, z in enumerate((-7, -1.5, 4)):
        k += log_x("Bois_%d" % i, -42, -10, 11.6, z, 6)
    k += log_x("Bois_3", -41, -12, 16.4, -4.2, 6) + log_x("Bois_4", -40, -14, 16.4, 1.2, 6)
    k += [bx("Panneau_Montant_G", -45, 30, -13, -42, 64, -10, IRON_BLACK), bx("Panneau_Montant_D", -10, 30, -13, -7, 64, -10, IRON_BLACK),
          bx("Panneau", -42, 36, -12.5, -10, 62, -11.5, PLANK_DARK), bx("Panneau_Barre", -46, 62, -13.5, -6, 65, -9.5, IRON_BLACK),
          # outils pendus
          bx("Crochet_Marteau", -37.8, 54, -11.5, -37, 56, -9.6, IRON), bx("Marteau_Manche", -38, 42, -11.2, -36.8, 54, -10.2, PLANK_DARK),
          bx("Marteau_Tete", -40, 39, -11.4, -34.8, 42.5, -10, IRON_DARK),
          rod("Tenailles_A", (-30, 56, -10.8), (-31.6, 40, -10.8), 1, IRON_BLACK), rod("Tenailles_B", (-29.6, 56, -10.6), (-28, 40, -10.6), 1, IRON_BLACK),
          bx("Lime", -23.6, 42, -11.2, -22.6, 52, -10.4, IRON_DARK), bx("Lime_Manche", -23.8, 52, -11.3, -22.4, 56, -10.2, PLANK),
          bx("Scie_Lame", -20, 44, -11.2, -12, 51, -10.8, IRON), bx("Scie_Poignee", -13, 46, -11.4, -9.6, 52, -10.4, PLANK)]
    k += [bx("Lame_Brute", -42, 30, 2, -20, 30.6, 4.5, IRON), bx("Lame_Garde", -20, 30, 1.2, -18.6, 31.6, 5.3, IRON_DARK),
          bx("Lame_Fusee", -18.6, 30.2, 2.6, -13, 31.4, 3.9, LEATHER_DARK),
          box("Lame_Brute2", (-30, 30.4, 7.6), (20, 0.8, 2.2), IRON, q=yrot(-5)),
          bx("Manche_A", -40, 30, -7, -28, 31.4, -5.6, PLANK_LIGHT), bx("Manche_B", -38, 30, -4.4, -26, 31.4, -3, PLANK_LIGHT),
          bx("Planche", -24, 30, -10, -10, 31.5, -3, PLANK_LIGHT),
          bx("Pierre_Aiguiser", -14, 30, 3, -8, 32, 6, STONE)]
    k += [bx("Pied_Enclume_Socle", -1, 0, -9, 14, 3, 9, IRON_BLACK), bx("Pied_Enclume", 2.5, 3, -5, 10.5, 15, 5, IRON_BLACK),
          bx("Pied_Enclume_Haut", 0, 15, -8, 13, 18, 8, IRON_BLACK),
          bx("Enclume_Base", 1.5, 18, -6, 11.5, 20, 6, IRON_DARK), bx("Enclume_Taille", 3.5, 20, -3.5, 9.5, 23, 3.5, IRON_DARK),
          bx("Enclume_Table", 1, 23, -9, 12, 28, 7, IRON), bx("Enclume_Talon", 2, 24, -11.5, 11, 27.5, -9, IRON),
          bx("Enclume_Bigorne", 3, 24, 7, 10, 27.5, 11, IRON), bx("Enclume_Bigorne_Pointe", 4.5, 24.5, 11, 8.5, 26.5, 14, IRON),
          bx("Enclume_Bigorne_Bout", 5.5, 25, 14, 7.5, 26, 15.5, IRON),
          bx("Marteau2_Tete", 3, 28, -5, 6.5, 31, -1, IRON_DARK), rod("Marteau2_Manche", (4.75, 29.5, -1), (4.75, 29.8, 7.5), 1.4, PLANK_DARK)]
    return k, None, [FULL, (-46, 32, -14, -6, 65, -9)]


def fonderie():
    """Four de pierre sombre : gueule en arc pleine de braises, creuset, hotte et haute cheminee, tenailles pendues."""
    k = [bx("Socle", -47, 0, -15, 15, 4, 15, BASALT),
         bx("Pilier_G", -44, 4, -13, -28, 40, 13, BASALT_BRICK), bx("Pilier_D", -4, 4, -13, 12, 40, 13, BASALT_BRICK),
         bx("Linteau", -28, 30, -13, -4, 40, 13, BASALT_BRICK), bx("Fond", -28, 4, -13, -4, 30, -3, BASALT_BRICK),
         bx("Sole", -28, 4, -3, -4, 8, 12, BASALT_BRICK),
         bx("Arc_G", -28, 25, -3, -24, 30, 13, BASALT_BRICK), bx("Arc_D", -8, 25, -3, -4, 30, 13, BASALT_BRICK),
         bx("Arc_G2", -24, 28, -3, -21, 30, 13, BASALT_BRICK), bx("Arc_D2", -11, 28, -3, -8, 30, 13, BASALT_BRICK),
         bx("Claveau_G", -30, 8, 13, -27, 28, 14.5, BRICK_DARK), bx("Claveau_D", -5, 8, 13, -2, 28, 14.5, BRICK_DARK),
         bx("Claveau_Epaule_G", -28, 28, 13, -22, 31, 14.5, BRICK_DARK), bx("Claveau_Epaule_D", -10, 28, 13, -4, 31, 14.5, BRICK_DARK),
         bx("Claveau_Cle", -23, 30, 12.8, -9, 33, 14.8, BRICK_DARK),
         bx("Braises", -27.5, 8, -2.5, -4.5, 10, 11, EMBER, lit=True),
         bx("Fond_Ardent", -27.5, 10, -3, -4.5, 24, -2.5, LAVA, lit=True)]
    k += drum("Creuset", (-16, 13.5, 4), 9, 7, IRON_DARK)
    k += [bx("Creuset_Metal", -18.8, 17, 1.2, -13.2, 17.4, 6.8, glow((255, 170, 60)), lit=True),
          bx("Hotte", -41, 40, -11, 9, 46, 11, BASALT_BRICK), bx("Hotte2", -33, 46, -9, 1, 52, 9, BASALT_BRICK),
          bx("Cheminee", -24, 52, -7, -8, 92, 7, BASALT_BRICK), bx("Cheminee_Chapeau", -26, 92, -9, -6, 96, 9, BASALT),
          bx("Cheminee_Bandeau", -24.6, 70, -7.6, -7.4, 72, 7.6, IRON_BLACK),
          bx("Crochet", 12, 34, -1, 14.5, 35.5, 1, IRON_BLACK),
          rod("Tenailles_A", (13.6, 34, -0.3), (13.6, 16, -2.6), 1, IRON_BLACK), rod("Tenailles_B", (13.9, 34, 0.3), (13.9, 16, 2.6), 1, IRON_BLACK),
          rod("Tisonnier", (-46.6, 4, 8), (-45.4, 36, 5), 1, IRON_BLACK), bx("Pelle", -47.4, 4, 6.5, -46, 11, 11, IRON_DARK),
          bx("Lingot_A", 0, 4, 13.2, 5, 6, 15, GOLD), bx("Lingot_B", 5.5, 4, 13.2, 10.5, 6, 15, flat((184, 110, 64), 0.12)),
          bx("Lingot_C", 2.5, 6, 13.3, 7.5, 8, 14.9, flat((160, 164, 172), 0.12)),
          bx("Charbon", -42, 4, 13.2, -34, 6, 15, COAL), bx("Charbon2", -40, 6, 13.4, -36, 7, 14.8, COAL)]
    return k, ("#ff9a40", 9), [(-48, 0, -16, 16, 46, 16), (-34, 46, -10, 2, 52, 10), (-26, 52, -9, -6, 96, 9)]


def cuisine():
    """Four a pain en dome de platre blanc, arc de brique sombre et cheminee, bois de chauffe dans la base ; comptoir garni."""
    k = [bx("Base_G", -46, 0, -14, -42, 22, 12, BRICK), bx("Base_D", -16, 0, -14, -12, 22, 12, BRICK),
         bx("Base_Fond", -42, 0, -14, -16, 22, -10, BRICK), bx("Dalle", -47, 22, -15, -11, 26, 13, STONE_SMOOTH)]
    rows = ((2.6, (-7, -2, 3, 8)), (7.4, (-4.5, 0.5, 5.5)), (12.2, (-2, 3)), (17, (0.5,)))
    n = 0
    for y, zs in rows:
        for z in zs:
            k += log_x("Buche_%d" % n, -41.5 + (0, .6, 1.2, .3, .9, 0, .5, 1.1, .2, .7)[n], -16.5 - (0, .9, .3, 1.2, .5, 1.4, .1, .8, 1.6, .4)[n], y, z, 6)
            n += 1
    for i, (w, y0, y1) in enumerate(((34, 26, 40), (29, 40, 47), (22, 47, 52), (13, 52, 55))):
        k += drum("Dome_%d" % i, (-29, (y0 + y1) / 2.0, -1), w, y1 - y0, CALCITE)
    k += [bx("Bouche_G", -38, 26, 10, -34, 39.8, 15, BRICK_DARK), bx("Bouche_D", -24, 26, 10, -20, 39.8, 15, BRICK_DARK),
          bx("Bouche_Haut", -38, 39.8, 10, -20, 44, 15, BRICK_DARK), bx("Bouche_Cle", -31, 44, 11, -27, 46.5, 14.6, BRICK_DARK),
          bx("Bouche_Noir", -34, 26, 12, -24, 39.8, 13.4, SOOT), bx("Bouche_Braises", -33.5, 26, 13.4, -24.5, 27.4, 14.6, EMBER, lit=True),
          bx("Bouche_Pain", -31, 27.4, 13.5, -27, 29.6, 14.6, BREAD),
          bx("Cheminee", -34, 50, -11, -25, 86, -3, BRICK), bx("Cheminee_Chapeau", -35.5, 86, -12.5, -23.5, 89, -1.5, BRICK_DARK)]
    k += [bx("Comptoir", -9, 0, -13, 14, 23, 11, PLANK), bx("Comptoir_Dessus", -10, 23, -14, 15, 26, 12, PLANK_LIGHT),
          bx("Porte_G", -7, 3, 11, 1.5, 20, 11.8, PLANK_DARK), bx("Porte_D", 3.5, 3, 11, 12, 20, 11.8, PLANK_DARK),
          bx("Bouton_G", 0, 11, 11.8, 1, 12.5, 12.6, IRON), bx("Bouton_D", 3.5, 11, 11.8, 4.5, 12.5, 12.6, IRON),
          bx("Pain", -7, 26, 3, 0, 29.4, 8, BREAD), bx("Pain_Dessus", -6.4, 29.4, 3.6, -0.6, 30.6, 7.4, BREAD),
          box("Pain2", (-3, 27.6, -1), (6, 3.2, 4), BREAD, q=yrot(25))]
    k += drum("Fromage", (7, 28, 6.5), 9, 4, CHEESE)
    k += [bx("Planche", -2, 26, -11, 10, 27, -4, PLANK_LIGHT), bx("Saucisson", 0, 27, -9, 7, 28.8, -7.2, flat((150, 60, 50), 0.15)),
          bx("Couteau", 1, 27, -6, 8, 27.4, -5, IRON), bx("Panier", 9, 26, -11.4, 14.5, 30, -3, flat((170, 130, 80), 0.2)),
          bx("Carotte", 9.5, 30, -10, 11.5, 31.5, -5.4, flat((230, 120, 40), 0.15)), bx("Chou", 11, 30, -8, 14, 33, -5, GREEN),
          bx("Tomate", 9.8, 30, -5.6, 11.8, 32, -3.6, flat((210, 60, 50), 0.12)),
          bx("Ratelier_G", -9, 26, -13.5, -7, 57, -11.5, PLANK_DARK), bx("Ratelier_D", 12, 26, -13.5, 14, 57, -11.5, PLANK_DARK),
          bx("Ratelier_Barre", -9.5, 56, -13.2, 14.5, 58, -11.8, PLANK_DARK)]
    for i, (x, c, l) in enumerate(((-5, (150, 60, 50), 10), (-2, (170, 80, 60), 8), (1, (240, 232, 210), 5))):
        k.append(bx("Pendu_%d" % i, x - 0.9, 56 - l, -13, x + 0.9, 56, -11.2, flat(c, 0.15)))
    k += [bx("Herbes", 3.5, 50, -13, 6, 56, -11.4, GREEN), bx("Poele", 6.5, 38, -12.8, 13, 45, -12, IRON_BLACK),
          bx("Poele_Manche", 9.2, 45, -12.7, 10.3, 56, -12.1, IRON_BLACK)]
    return k, ("#ffb060", 6), [FULL, (-47, 32, -16, -11, 55, 15), (-36, 55, -13, -23, 89, -1), (-10, 32, -14, 15, 58, -11)]


def charpente():
    """Etabli de charpentier en bois clair : etau, plan bleu, scie, marteau ; outils pendus au fond, tonneau et seau de clous."""
    k = bench_table("Etabli", -46, 5, -13, 12, 30, PLANK_LIGHT, PLANK, th=4, legw=4, shelf=PLANK, shelf_y=6)
    k += [bx("Etau_Mors", -44, 22, 12, -35, 30, 14.5, PLANK_DARK), rod("Etau_Vis", (-39.5, 25, 14.5), (-39.5, 25, 15.4), 1.4, IRON),
          bx("Etau_Poignee", -43, 24.4, 15, -36, 25.6, 15.8, IRON),
          bx("Plan", -32, 30, -6, -12, 30.4, 9, BLUEPRINT), bx("Plan_Poids_A", -32.5, 30, -6.5, -30.5, 31.6, -4.5, IRON_DARK),
          bx("Plan_Poids_B", -13.5, 30, 7.5, -11.5, 31.6, 9.5, IRON_DARK), bx("Crayon", -20, 30.4, 2, -14, 31, 2.6, flat((230, 190, 60), 0.1)),
          bx("Scie_Lame", -8, 30, -2, 2, 30.5, 5, IRON), bx("Scie_Poignee", 2, 30, -1, 6, 32, 4, PLANK_RED),
          bx("Marteau_Tete", -42, 30, -7, -39, 33, -2, IRON_DARK), rod("Marteau_Manche", (-40.5, 31.5, -2), (-40.5, 31.5, 7), 1.4, PLANK_DARK),
          bx("Equerre_A", -28, 30, -11, -14, 30.6, -9.5, IRON), bx("Equerre_B", -15.5, 30, -10.8, -13.8, 30.7, -3, IRON),
          bx("Copeaux", -7, 30, 6, -1, 30.5, 10, SAWDUST),
          bx("Planches_A", -42, 8, -9, -4, 10, -1, PLANK_LIGHT), bx("Planches_B", -41, 10, -8, -5, 12, 0, PLANK_RED),
          bx("Planches_C", -40, 8, 1, -8, 10, 8, PLANK),
          bx("Mur_Montant_G", -46, 30, -14, -43, 60, -11, PLANK_DARK), bx("Mur_Montant_D", -8, 30, -14, -5, 60, -11, PLANK_DARK),
          bx("Mur_Planche", -43, 34, -13.5, -8, 58, -12.5, PLANK), bx("Mur_Barre", -46.5, 59, -14.3, -4.5, 61, -10.7, PLANK_DARK),
          bx("Scie_Pendue", -40, 40, -12.4, -28, 47, -12, IRON), bx("Scie_Pendue_Poignee", -28, 42, -12.6, -24, 48, -11.8, PLANK_RED)]
    for i, x in enumerate((-18, -15, -12)):
        k += [rod("Ciseau_%d" % i, (x, 52, -12), (x, 44, -12), 0.9, IRON), bx("Ciseau_%d_Manche" % i, x - 0.7, 52, -12.6, x + 0.7, 56, -11.6, PLANK_DARK)]
    k += drum("Tonneau", (10.8, 10, -7), 11, 20, PLANK, IRON_DARK, (3, 17))
    k += [bx("Tonneau_Couvercle", 7, 20, -10.8, 14.6, 20.8, -3.2, PLANK_DARK)]
    k += drum("Seau", (10.5, 4, 8), 8, 8, PLANK, IRON_DARK, (1.5, 6.5)) + [bx("Clous", 8, 8, 5.5, 13, 8.5, 10.5, IRON_DARK)]
    return k, None, [FULL, (-47, 32, -15, -4, 61, -10)]


def tissage():
    """Metier a tisser en bois sombre : chaine tendue, toile bleue, battant, lisses ; tonneau de bobines et panier de laine."""
    k = [bx("Montant_AG", -46, 0, -12, -42, 58, -8, PLANK_DARK), bx("Montant_AD", -8, 0, -12, -4, 58, -8, PLANK_DARK),
         bx("Montant_FG", -46, 0, 8, -42, 30, 12, PLANK_DARK), bx("Montant_FD", -8, 0, 8, -4, 30, 12, PLANK_DARK),
         bx("Longeron_BG", -46, 3, -8, -42, 6, 8, PLANK_DARK), bx("Longeron_BD", -8, 3, -8, -4, 6, 8, PLANK_DARK),
         bx("Longeron_HG", -46, 26, -8, -42, 29, 8, PLANK_DARK), bx("Longeron_HD", -8, 26, -8, -4, 29, 8, PLANK_DARK),
         bx("Bras_G", -46, 55, -8, -42, 58, 4, PLANK_DARK), bx("Bras_D", -8, 55, -8, -4, 58, 4, PLANK_DARK),
         bx("Traverse_Lisses", -42, 55.5, -5, -8, 57.5, -3, PLANK),
         bx("Poitriniere", -42, 28, 8.5, -8, 31, 11.5, PLANK)]
    k += log_x("Ensouple_Chaine", -42, -8, 54, -10, 6, PLANK, PLANK_DARK)
    k += log_x("Ensouple_Toile", -42, -8, 16, 10, 7, PLANK_DARK, PLANK_DARK) + log_x("Toile_Roulee", -40.5, -9.5, 16, 10, 9, CLOTH_BLUE, CLOTH_BLUE)
    top, bot = (54, -10), (30.5, 9.5)
    L = math.hypot(top[0] - bot[0], top[1] - bot[1])
    th = math.degrees(math.atan2(-(bot[1] - top[1]), top[0] - bot[0]))     # rotation autour de X : l'axe Y suit la chaine
    q = q_axis((1, 0, 0), -th)
    k.append(box("Chaine", (-25, (top[0] + bot[0]) / 2.0, (top[1] + bot[1]) / 2.0), (33, L, 0.4), WARP, q=q))
    f = 0.8
    ny, nz = math.sin(math.radians(th)), math.cos(math.radians(th))
    k.append(box("Toile_Tissee", (-25, top[0] + (bot[0] - top[0]) * f + ny * 0.5, top[1] + (bot[1] - top[1]) * f + nz * 0.5), (33.4, L * 0.4, 0.6), CLOTH_BLUE, q=q))
    k += [bx("Toile_Tombante", -41, 20, 11.6, -9, 29.5, 12.2, CLOTH_BLUE),
          bx("Battant_Epee_G", -41.5, 40, 1.5, -40, 56, 3, PLANK), bx("Battant_Epee_D", -10, 40, 1.5, -8.5, 56, 3, PLANK),
          bx("Battant", -41.2, 38, 0.5, -8.8, 41, 3.5, PLANK_LIGHT),
          bx("Lisse_Haut", -41, 51, -5, -9, 52.5, -3.5, PLANK_LIGHT), bx("Lisse_Bas", -41, 42, -5, -9, 43.5, -3.5, PLANK_LIGHT),
          rod("Cordon_A", (-32, 55.5, -4.2), (-32, 52.5, -4.2), 0.5, ROPE), rod("Cordon_B", (-18, 55.5, -4.2), (-18, 52.5, -4.2), 0.5, ROPE),
          bx("Navette", -22, 31, 9, -14, 32.6, 11, PLANK_RED), bx("Navette_Fil", -19.5, 32.6, 9.4, -16.5, 33.4, 10.6, flat((90, 120, 200), 0.1)),
          bx("Pedale_A", -36, 1, -4, -34, 2.5, 10, PLANK), bx("Pedale_B", -26, 1, -4, -24, 2.5, 10, PLANK),
          rod("Pedale_Cordon_A", (-35, 2.5, -3), (-35, 42, -4.2), 0.5, ROPE), rod("Pedale_Cordon_B", (-25, 2.5, -3), (-25, 42, -4.2), 0.5, ROPE)]
    k += drum("Tonneau", (6, 10, -3), 14, 20, PLANK, IRON_DARK, (3, 17)) + [bx("Tonneau_Couvercle", 1.2, 20, -7.8, 10.8, 20.8, 1.8, PLANK_DARK)]
    for i, ((x, z), c) in enumerate(zip(((3, -5.5), (8.6, -5.5), (3, 0), (8.6, 0)), ((200, 60, 60), (230, 200, 80), (80, 150, 90), (240, 240, 236)))):
        k += spool("Bobine_%d" % i, x, 20.8, z, c, 5.5)
    k += [bx("Panier", 2, 0, 5, 14, 6, 14.5, flat((170, 130, 80), 0.2))]
    for i, ((x, y, z), c) in enumerate(zip(((5, 7.6, 8.5), (10.5, 7.6, 10.5), (7.6, 10.6, 9.4)), ((90, 120, 200), (200, 60, 60), (236, 226, 196)))):
        k += [box("Pelote_%d" % i, (x, y, z), (4.6, 4.6, 4.6), flat(c, 0.2)), box("Pelote_%d_Pans" % i, (x, y, z), (4.6, 4.6, 4.6), flat(c, 0.2), q=q_axis((1, 1, 0), 45))]
    return k, None, [FULL, (-46, 32, -12, -4, 58, 12)]


def couture():
    """Table de tailleur : etoffe drapee, casier a bobines au fond, coupons roules ; mannequin portant une robe."""
    k = bench_table("Bureau", -46, -8, -13, 11, 27, PLANK_RED, PLANK_DARK, th=3)
    k += [bx("Tiroirs", -24, 14, -11, -13.2, 23.6, 9.5, PLANK_RED),
          bx("Tiroir_A", -23, 15.5, 9.5, -14, 19, 10.2, PLANK_DARK), bx("Tiroir_B", -23, 19.6, 9.5, -14, 23, 10.2, PLANK_DARK),
          bx("Tiroir_A_Bouton", -19.3, 16.8, 10.2, -17.8, 17.8, 11, GOLD), bx("Tiroir_B_Bouton", -19.3, 20.8, 10.2, -17.8, 21.8, 11, GOLD)]
    k += shelf_unit("Casier", -46, -8, -14, -4, 27, 70, (39, 51), PLANK_DARK, divs=(-33.3, -20.7))
    cols = ((200, 60, 60), (230, 200, 80), (80, 150, 90), (90, 120, 200), (236, 226, 196), (160, 80, 170), (230, 130, 60), (60, 60, 64), (240, 160, 180))
    n = 0
    for y in (27, 40.5, 52.5):
        for xc in (-39.6, -27, -14.4):
            for dx in (-2.6, 2.6):
                k += spool("Bobine_%d" % n, xc + dx, y, -8.5, cols[n % len(cols)], 7)
                n += 1
    k += log_x("Rouleau_A", -44, -30, 74.6, -9, 5, CLOTH_BLUE, CLOTH_BLUE) + log_x("Rouleau_B", -28, -12, 74.6, -9, 5, CLOTH_GREEN, CLOTH_GREEN)
    k += [bx("Drape", -44, 27, -3, -28, 27.5, 11.6, CLOTH_RED), bx("Drape_Tombe", -44, 12, 11.6, -28, 27.5, 12.2, CLOTH_RED)]
    k += log_x("Coupon", -26, -12, 29.4, -1, 5, CLOTH_PURPLE, CLOTH_PURPLE)
    k += [bx("Ciseaux", -24, 27, 6, -19, 27.6, 8, IRON), bx("Ciseaux_Anneaux", -19, 27, 5.5, -17, 27.8, 8.5, IRON_DARK),
          bx("Metre", -15, 27, 4, -10, 27.6, 9, flat((232, 204, 90), 0.05))]
    k += drum("Pelote_Epingles", (-12, 28.5, -1.5), 5, 3, CLOTH_RED)
    k += [bx("Pied_A", -3, 0, -1, 13, 2, 1, PLANK_DARK), bx("Pied_B", 4, 0, -8, 6, 2.2, 8, PLANK_DARK), bx("Tige", 4.2, 2, -0.8, 5.8, 22, 0.8, PLANK_DARK)]
    k += drum("Jupe", (5, 26, 0), 19, 10, CLOTH_PURPLE) + drum("Jupe_Haut", (5, 35, 0), 15, 8, CLOTH_PURPLE)
    k += [bx("Ceinture", -0.5, 39, -3.8, 10.5, 41, 3.8, GOLD), bx("Corsage", 0, 41, -3.5, 10, 49, 3.5, CLOTH_PURPLE),
          bx("Epaules", -1, 48, -3, 11, 51, 3, flat((214, 200, 170), 0.08)), bx("Cou", 4, 51, -1, 6, 54, 1, PLANK_DARK),
          bx("Pommeau", 3.5, 54, -1.5, 6.5, 55.5, 1.5, PLANK_DARK)]
    return k, None, [FULL, (-47, 32, -15, -7, 78, -3), (-4, 32, -6, 14, 56, 6)]


def tannerie():
    """Peau tendue dans un grand cadre, lacee en X aux coins ; banc charge de cuirs, cuve de tannage dessous."""
    k = bench_table("Banc", -46, 14, -13, 11, 16, PLANK, PLANK_DARK, th=3)
    k += [bx("Cadre_G", -45, 16, -11, -41, 86, -7, PLANK_DARK), bx("Cadre_D", 9, 16, -11, 13, 86, -7, PLANK_DARK),
          bx("Cadre_Haut", -46, 84, -11.5, 14, 88, -6.5, PLANK_DARK), bx("Cadre_Bas", -41, 24, -10.5, 9, 27, -7.5, PLANK_DARK),
          bx("Peau", -34, 34, -9.3, 2, 78, -8.7, HIDE), bx("Peau_G", -37, 44, -9.3, -34, 70, -8.7, HIDE), bx("Peau_D", 2, 44, -9.3, 5, 70, -8.7, HIDE),
          bx("Peau_H", -28, 78, -9.3, -4, 81, -8.7, HIDE), bx("Peau_B", -28, 31, -9.3, -4, 34, -8.7, HIDE)]
    cords = [((-37, 48), (-41, 60)), ((-37, 60), (-41, 48)), ((-37, 58), (-41, 69)), ((-37, 69), (-41, 58)),
             ((5, 48), (9, 60)), ((5, 60), (9, 48)), ((5, 58), (9, 69)), ((5, 69), (9, 58)),
             ((-24, 81), (-14, 84)), ((-24, 84), (-14, 81)), ((-14, 81), (-4, 84)), ((-14, 84), (-4, 81)),
             ((-24, 31), (-14, 27)), ((-24, 27), (-14, 31)), ((-14, 31), (-4, 27)), ((-14, 27), (-4, 31)),
             ((-34, 78), (-41, 84)), ((2, 78), (9, 84)), ((-34, 34), (-41, 27)), ((2, 34), (9, 27))]
    for i, (a, b) in enumerate(cords):
        k.append(rod("Lacet_%d" % i, (a[0], a[1], -9 + (0.15 if i % 2 else -0.15)), (b[0], b[1], -9 + (0.15 if i % 2 else -0.15)), 0.7, ROPE))
    k += [bx("Cuir_A", -40, 16, -2, -26, 17.5, 8, LEATHER_TAN), bx("Cuir_B", -39, 17.5, -1, -27, 19, 7, LEATHER),
          bx("Cuir_C", -38.5, 19, -0.5, -27.5, 20.5, 6.5, LEATHER_DARK),
          bx("Peau_Posee", -20, 16, 3, -2, 16.8, 11.6, HIDE), bx("Peau_Tombe", -20, 6, 11.6, -2, 16.8, 12.2, HIDE),
          bx("Grattoir", 2, 16, 0, 10, 17, 2.5, IRON), bx("Grattoir_Manche_A", 0, 16, 0.2, 2, 17.6, 2.3, PLANK_DARK),
          bx("Grattoir_Manche_B", 10, 16, 0.2, 12, 17.6, 2.3, PLANK_DARK), bx("Couteau", -24, 16, -6, -18, 16.6, -4.5, IRON),
          bx("Couteau_Manche", -18, 16, -6.2, -15, 17.2, -4.3, PLANK_DARK)]
    k += drum("Cuve", (-2, 5.5, -1), 14, 11, PLANK, IRON_DARK, (2, 9)) + [bx("Cuve_Bain", -7, 10.6, -6, 3, 11.2, 4, flat((96, 66, 36), 0.1))]
    return k, None, [(-48, 0, -16, 16, 17, 14), (-46, 17, -12, 14, 88, -6)]


def sellerie():
    """Etabli de sellier sombre : cuirs coupes, couteau, alene, maillet ; etagere a bobines et rouleaux ; selle sur chevalet."""
    k = bench_table("Bureau", -46, -7, -13, 11, 27, PLANK_DARK, PLANK_DARK, th=3, shelf=PLANK_DARK, shelf_y=6)
    k += shelf_unit("Etagere", -45, -8, -14, -6, 27, 54, (40,), PLANK_DARK)
    cols = ((200, 60, 60), (230, 200, 80), (236, 226, 196), (90, 120, 200), (60, 60, 64), (176, 124, 78))
    for i, x in enumerate((-40, -35, -30, -25, -20, -15)):
        k += spool("Bobine_%d" % i, x, 27, -10, cols[i], 6.5)
    for i, (x0, x1, p) in enumerate(((-42, -32, LEATHER), (-31, -21, LEATHER_DARK), (-20, -11, LEATHER_TAN))):
        k += log_x("Rouleau_%d" % i, x0, x1, 44.2, -9.5, 5, p, p)
    k += drum("Corde", (-26, 57.2, -10), 7, 2.4, ROPE)
    k += [box("Cuir_Coupe_A", (-35, 27.3, 1), (14, 0.6, 10), LEATHER_TAN, q=yrot(8)), box("Cuir_Coupe_B", (-25, 27.8, 4), (10, 0.6, 8), LEATHER, q=yrot(-12)),
          bx("Couteau_Lame", -17, 27, 2, -12, 27.5, 3.5, IRON), bx("Couteau_Manche", -12, 27, 1.8, -9, 28.2, 3.7, PLANK_DARK),
          rod("Alene", (-14, 27.6, 7), (-10, 27.6, 9), 0.8, IRON), bx("Alene_Manche", -17, 27, 5.5, -14, 28.6, 7.5, PLANK_LIGHT),
          bx("Maillet", -21, 27, -4, -17, 31, -1, PLANK_LIGHT), rod("Maillet_Manche", (-19, 29, -1), (-19, 29, 4), 1.2, PLANK)]
    k += drum("Laniere", (-41, 28, 7), 5, 2, LEATHER_DARK)
    s = [bx("Chevalet", 1.5, 20, -12, 9.5, 24, 12, PLANK),
         rod("Chevalet_Pied_A", (2, 0, -11), (5.5, 20, -10), 2.5, PLANK_DARK), rod("Chevalet_Pied_B", (9, 0, -11), (5.5, 20, -10), 2.5, PLANK_DARK),
         rod("Chevalet_Pied_C", (2, 0, 10), (5.5, 20, 9), 2.5, PLANK_DARK), rod("Chevalet_Pied_D", (9, 0, 10), (5.5, 20, 9), 2.5, PLANK_DARK),
         bx("Tapis", -3.6, 23.4, -11, 14.6, 24.4, 11, CLOTH_RED),
         bx("Selle", -3, 24.4, -9, 14, 28, 9, LEATHER), bx("Selle_Siege", -1, 28, -7, 12, 29.4, 5, LEATHER_TAN),
         bx("Selle_Pommeau", 2, 28, 5, 9, 33, 9, LEATHER_DARK), bx("Selle_Troussequin", 0, 28, -10, 11, 32.5, -7, LEATHER_DARK),
         bx("Quartier_G", -3.4, 12, -6, -2.4, 24.2, 7, LEATHER), bx("Quartier_D", 13.4, 12, -6, 14.4, 24.2, 7, LEATHER),
         rod("Etriviere_G", (-3.2, 23, 0.5), (-3.2, 8, 0.5), 1, LEATHER_DARK), rod("Etriviere_D", (14.2, 23, 0.5), (14.2, 8, 0.5), 1, LEATHER_DARK),
         bx("Etrier_G", -4, 5.5, -1.5, -2.4, 8, 2.5, IRON), bx("Etrier_D", 13.4, 5.5, -1.5, 15, 8, 2.5, IRON)]
    return k + s, None, [FULL, (-46, 32, -15, -7, 60, -5)]


def maconnerie():
    """Banc de tailleur de pierre : dalle sur piliers, bloc en cours de taille, outils pendus ; palette de pierres taillees."""
    k = [bx("Pilier_G", -44, 0, -10, -36, 22, 8, STONE_BRICK), bx("Pilier_D", -16, 0, -10, -8, 22, 8, STONE_BRICK),
         bx("Dalle", -46, 22, -12, -6, 26, 10, STONE_SMOOTH),
         bx("Bloc", -34, 26, -6, -18, 36, 5, STONE), bx("Bloc_Haut", -34, 36, -6, -24, 40, 5, STONE),
         bx("Eclat", -22, 36, -3, -20, 37, -1, STONE),
         rod("Ciseau", (-23, 37, 0), (-20, 44, 2), 1.2, IRON),
         bx("Maillet_Tete", -15, 26, 2, -10, 31, 7, PLANK_DARK), rod("Maillet_Manche", (-12.5, 28.5, 2), (-12.5, 28.5, -7), 1.5, PLANK),
         bx("Niveau", -44, 26, -10, -36, 27.5, -8, PLANK_LIGHT), bx("Niveau_Bulle", -40.5, 27.5, -9.4, -39.5, 27.8, -8.6, flat((120, 200, 120), 0.05)),
         bx("Montant_G", -46, 0, -14.5, -44, 50, -12.5, PLANK_DARK), bx("Montant_D", -8, 0, -14.5, -6, 50, -12.5, PLANK_DARK),
         bx("Planche_Outils", -44, 28, -14, -8, 50, -12.6, PLANK),
         bx("Equerre_A", -40, 34, -12.4, -38.5, 46, -11.8, IRON), bx("Equerre_B", -39.8, 34, -12.3, -30, 35.5, -11.6, IRON),
         bx("Marteau_Manche", -26, 36, -12.3, -24.8, 47, -11.5, PLANK_DARK), bx("Marteau_Tete", -28, 34, -12.5, -22.8, 37, -11, IRON_DARK),
         bx("Truelle", -18, 36, -12.3, -13, 40, -11.9, IRON), bx("Truelle_Manche", -16, 40, -12.4, -15, 44, -11.6, PLANK_DARK),
         bx("Gravats_A", -30, 0, 10, -24, 2, 15, COBBLE), bx("Gravats_B", -22, 0, 11, -19, 3, 14, STONE),
         bx("Poussiere", -34, 0, 8.5, -14, 0.4, 14.6, flat((196, 192, 186), 0.15)),
         bx("Palette_A", -3, 0, -12, 14, 2, -9, PLANK_DARK), bx("Palette_B", -3, 0, -1.5, 14, 2, 1.5, PLANK_DARK),
         bx("Palette_C", -3, 0, 9, 14, 2, 12, PLANK_DARK), bx("Palette", -3, 2, -12, 14, 3.5, 12, PLANK)]
    n = 0
    for layer, y in enumerate((3.5, 9.8, 16.1)):
        for xa in ((-2.5, 5.3), (5.8, 13.6)):
            for za in ((-11.5, -0.3), (0.2, 11.4)):
                if layer == 2 and (xa[0] > 0 or za[0] > 0):
                    continue
                k.append(bx("Pierre_%d" % n, xa[0], y, za[0], xa[1], y + 6, za[1], STONE_SMOOTH if n % 2 else STONE_BRICK))
                n += 1
    k += [bx("Truelle_Pile", 3, 22.1, -9, 9, 22.6, -4, IRON)]
    return k, None, [FULL, (-47, 32, -15, -6, 50, -11)]


def ferronnerie():
    """Table de ferronnier : etau, engrenages, tuyaux ; portique a chaine et crochet ; meule a eau a manivelle."""
    k = bench_table("Table", -46, -8, -13, 11, 29, IRON, IRON_DARK, th=3, legw=3, shelf=IRON_DARK, shelf_y=7)
    k += [bx("Etau_Corps", -44, 29, 2, -37, 34, 8, IRON_DARK), bx("Etau_Mors", -44.5, 30, 8, -36.5, 35, 9.5, IRON),
          rod("Etau_Vis", (-40.5, 32, 9.5), (-40.5, 32, 13), 1, IRON), bx("Etau_Poignee", -44, 31.4, 12.6, -37, 32.6, 13.6, IRON)]
    for nm, c, r in (("Engrenage_A", (-28, 29.8, -4), 6), ("Engrenage_B", (-18.5, 29.8, -2), 4)):
        s = 2 * r * 0.83
        k += [box(nm, c, (s, 1.6, s), BRONZE), box(nm + "_Dents", c, (s * 0.999, 1.58, s * 0.999), BRONZE, q=yrot(45)),
              box(nm + "_Moyeu", (c[0], c[1] + 0.4, c[2]), (s * 0.3, 1.6, s * 0.3), IRON_DARK)]
    k += [bx("Tuyau", -22, 29, 4, -12, 31.6, 6.6, COPPER), bx("Tuyau_Coude", -12, 29, 4, -9.4, 35, 6.6, COPPER),
          bx("Ferraille", -30, 7 + 2, -6, -16, 10.5, 2, IRON_DARK), bx("Barres", -42, 9, -8, -34, 11, 8, IRON),
          bx("Portique_G", -46, 29, -14, -43, 68, -11, IRON_BLACK), bx("Portique_D", -11, 29, -14, -8, 68, -11, IRON_BLACK),
          bx("Portique_Poutre", -46.5, 66, -14.5, -7.5, 69, -10.5, IRON_BLACK)]
    for i in range(8):
        k.append(bx("Chaine_%d" % i, *((-27.6, 63.4 - i * 2.6 - 3, -13.5, -26.4, 63.4 - i * 2.6, -11.5) if i % 2 else
                                        (-28, 63.4 - i * 2.6 - 3, -12.9, -26, 63.4 - i * 2.6, -12.1)), IRON_DARK))
    k += [bx("Crochet", -28, 40, -13, -26, 42.6, -12, IRON), bx("Crochet_Bec", -28, 38.6, -13, -24.5, 40, -12, IRON)]
    k += disc_xy("Roue_Pendue", (-26.5, 32.5, -12.5), 6, 1.6, BRONZE)
    k += [bx("Meule_Montant_G", 0, 0, -3, 2.5, 17, 3, PLANK_DARK), bx("Meule_Montant_D", 11.5, 0, -3, 14, 17, 3, PLANK_DARK),
          bx("Meule_Patin_G", -0.3, 0, -9, 2.8, 3, 9, PLANK_DARK), bx("Meule_Patin_D", 11.2, 0, -9, 14.3, 3, 9, PLANK_DARK),
          bx("Auge", 2.5, 0, -8, 11.5, 7, 8, PLANK), bx("Auge_Eau", 3.5, 6.6, -7, 10.5, 7.2, 7, WATER)]
    k += disc_yz("Meule", (7, 15, 0), 9, 4, STONE)
    k += [rod("Meule_Axe", (0, 15, 0), (14.6, 15, 0), 1.6, IRON_DARK), bx("Manivelle", 14.2, 14, -0.8, 15.4, 22, 0.8, IRON_DARK),
          bx("Manivelle_Poignee", 14, 21, 0.8, 15.6, 22.5, 3.5, PLANK_LIGHT)]
    return k, None, [FULL, (-47, 32, -15, -7, 69, -10)]


def ebenisterie():
    """Etabli d'ebeniste : chaise en cours, rabot, vernis, vitre ; armoire en cours de finition, une porte posee."""
    k = bench_table("Etabli", -46, -12, -13, 11, 28, PLANK_RED, PLANK_DARK, th=3, shelf=PLANK, shelf_y=6)
    k += [bx("Chaise_Assise", -40, 36, -8, -28, 37.4, 4, PLANK_LIGHT)]
    k += [bx("Chaise_Pied%d" % i, x, 28, z, x + 1.5, 36, z + 1.5, PLANK_LIGHT) for i, (x, z) in enumerate(((-39.5, -7.5), (-30, -7.5), (-39.5, 2.5), (-30, 2.5)))]
    k += [bx("Chaise_Montant_G", -39.5, 37.4, -7.5, -38, 50, -6, PLANK_LIGHT), bx("Chaise_Montant_D", -30, 37.4, -7.5, -28.5, 50, -6, PLANK_LIGHT),
          bx("Chaise_Barreau_A", -38, 42, -7.3, -30, 43.5, -6.2, PLANK_LIGHT), bx("Chaise_Barreau_B", -38, 47, -7.3, -30, 48.5, -6.2, PLANK_LIGHT),
          bx("Rabot", -24, 28, 2, -17, 30.5, 5.5, PLANK_DARK), bx("Rabot_Lame", -21, 30.5, 2.8, -20, 31.2, 4.7, IRON),
          bx("Copeaux", -16, 28, 4, -13, 28.5, 9, SAWDUST),
          box("Vitre", (-20, 34, -11.4), (12, 12, 0.6), glass((170, 210, 230)), q=q_axis((1, 0, 0), -12)),
          bx("Vitre_Cale", -26, 28, -12.6, -14, 29, -10.4, PLANK_DARK)]
    k += drum("Vernis", (-24, 30.5, -6), 5, 5, flat((150, 90, 40), 0.1)) + [rod("Pinceau", (-24, 32, -6), (-22, 37, -5), 0.8, PLANK_LIGHT)]
    k += [bx("Armoire_G", -9, 0, -13, -7, 62, 7, PLANK_LIGHT), bx("Armoire_D", 12, 0, -13, 14, 62, 7, PLANK_LIGHT),
          bx("Armoire_Fond", -7, 0, -13, 12, 62, -11.5, PLANK_LIGHT), bx("Armoire_Bas", -7, 0, -11.5, 12, 4, 6.8, PLANK_LIGHT),
          bx("Armoire_Corniche", -10, 62, -14, 15, 65, 8, PLANK_LIGHT),
          bx("Armoire_Rayon_A", -7, 22, -11.5, 12, 23.5, 6.5, PLANK_LIGHT), bx("Armoire_Rayon_B", -7, 40, -11.5, 12, 41.5, 6.5, PLANK_LIGHT),
          bx("Armoire_Porte", -7, 4, 7, 2.5, 60, 8.5, PLANK_LIGHT), bx("Armoire_Porte_Panneau", -5, 9, 8.5, 0.5, 55, 9.1, PLANK_RED),
          bx("Armoire_Porte_Bouton", 1, 30, 8.5, 2, 31.5, 9.6, GOLD),
          bx("Porte_Posee", 9.2, 0, 8, 10.8, 54, 15.5, PLANK_LIGHT, q=q_axis((0, 0, 1), -4)),
          bx("Pots_Rayon", -5, 23.5, -9, -1, 28, -5, flat((150, 90, 40), 0.1)), bx("Pots_Rayon2", 1, 23.5, -9, 4, 27, -6, flat((90, 60, 30), 0.1)),
          bx("Serre_Joint", 4, 41.5, -9, 10, 43, -4, IRON_DARK), bx("Planches_Rayon", -6, 4, -10, 10, 7, 4, PLANK_RED)]
    return k, None, [FULL, (-47, 32, -14, -12, 50, 6), (-10, 32, -14, 15, 65, 9)]


def alchimie():
    """Table d'alchimie : alambic, serpentin, fioles, grimoire ; etagere de bocaux ; chaudron sur son feu."""
    k = bench_table("Table", -46, -8, -13, 11, 28, PLANK_DARK, PLANK_DARK, th=3, shelf=PLANK_DARK, shelf_y=6)
    k += shelf_unit("Etagere", -46, -8, -14, -5, 28, 60, (44,), PLANK_DARK, divs=(-27,))
    cols = ((200, 80, 160), (90, 150, 230), (230, 180, 60), (120, 210, 140), (220, 90, 70), (160, 120, 220))
    for i, x in enumerate((-42, -37.5, -33, -23, -18.5, -13.5)):
        k += jar("Bocal_%d" % i, x, 28, -9.5, 3.4, 5 + (i % 3), cols[i], lit=i % 2 == 0)
    for i, x in enumerate((-41, -35, -22, -16)):
        k += jar("Pot_%d" % i, x, 45.5, -9.5, 4.4, 6, cols[(i + 3) % 6])
    k += [bx("Herbes_A", -44, 62, -11, -38, 63.5, -7, GREEN), bx("Herbes_B", -20, 62, -11, -12, 63, -8, GREEN_DARK)]
    k += candle("Bougie", -29, 62, -9.5, 4)
    k += [bx("Rechaud", -38, 28, -2, -30, 31, 6, IRON_DARK), bx("Rechaud_Braise", -37, 31, -1, -31, 31.6, 5, EMBER, lit=True)]
    k += [box("Ballon", (-34, 35.6, 2), (8, 8, 8), glass((120, 200, 150))), box("Ballon_Pans", (-34, 35.6, 2), (8, 8, 8), glass((120, 200, 150)), q=yrot(45)),
          box("Ballon_Liquide", (-34, 33.6, 2), (7.2, 3.6, 7.2), glow((90, 230, 140)), lit=True),
          bx("Col", -35.3, 39.6, 0.7, -32.7, 44.6, 3.3, glass((150, 210, 170))),
          rod("Serpentin", (-33, 44, 2), (-20, 38, 2), 1.4, COPPER), rod("Serpentin_Bas", (-20, 38, 2), (-19.5, 32, 2), 1.4, COPPER),
          bx("Recipient", -22, 28, 0, -16, 33, 5, glass((200, 170, 120)))]
    for i, (c, x, z) in enumerate((((200, 80, 160), -13.5, 6), ((90, 150, 230), -10.5, 5), ((230, 180, 60), -12, 9))):
        k += jar("Fiole_%d" % i, x, 28, z, 2.4, 5.6, c)
    k += [bx("Grimoire", -30, 28, 6, -22, 29.2, 11, leather((110, 30, 40))), bx("Grimoire_Pages", -29.5, 29.2, 6.4, -22.5, 29.8, 10.6, PAPER)]
    k += drum("Mortier", (-42, 29.5, 7), 5, 3, STONE)
    k += drum("Chaudron", (6.5, 14, 0), 16, 12, IRON_BLACK, IRON_DARK, (18.5,))
    k += [bx("Chaudron_Potion", 0.8, 19.4, -5.7, 12.2, 20.3, 5.7, glow((90, 230, 140)), lit=True),
          rod("Trepied_A", (-1, 0, -8), (6.5, 34, 0), 1.4, IRON_BLACK), rod("Trepied_B", (14, 0, -8), (6.5, 34, 0), 1.4, IRON_BLACK),
          rod("Trepied_C", (6.5, 0, 11), (6.5, 34, 0), 1.4, IRON_BLACK)]
    k += log_x("Feu_A", 1, 12, 1.6, -1.5, 4) + log_z("Feu_B", -5, 5, 6.5, 3.6, 4)
    k += [bx("Feu_Braises", 2, 0, -4, 11, 1.4, 4, EMBER, lit=True), box("Flamme", (6.5, 6, 0), (4, 4, 4), FLAME, q=yrot(45), lit=True)]
    return k, ("#7fe0a0", 6), [FULL, (-47, 32, -15, -7, 64, -4), (-1, 32, -9, 14, 35, 11)]


def jardin():
    """Table de rempotage : pots, plateau de semis, arrosoir ; etagere de pots au fond ; tonneau d'eau, sac de terreau, rateau."""
    k = bench_table("Table", -46, -6, -13, 11, 27, PLANK_LIGHT, PLANK, th=3, shelf=PLANK, shelf_y=6)
    k += shelf_unit("Etagere", -46, -6, -14, -7, 27, 62, (44,), PLANK)
    for i, x in enumerate((-41, -33, -25, -17, -10.5)):
        k += pot("Pot_Bas_%d" % i, x, 27, -10.5, 5, GREEN if i % 2 else GREEN_DARK)
    for i, x in enumerate((-39, -28, -16)):
        k += pot("Pot_Haut_%d" % i, x, 45.5, -10.5, 5.5)
        k.append(bx("Liane_%d" % i, x - 1.2, 36, -7.4, x + 1.2, 46, -6.8, GREEN))
    k += [bx("Sachets", -43, 64, -12, -33, 68, -9, PAPER), bx("Sachets2", -30, 64, -12, -22, 67, -9.5, flat((200, 170, 120), 0.1))]
    k += pot("Pot_A", -40, 27, 3, 7) + pot("Pot_B", -32, 27, 5, 6, GREEN_DARK)
    k += [bx("Semis", -26, 27, -4, -14, 29, 6, PLANK), bx("Semis_Terre", -25.5, 29, -3.5, -14.5, 29.4, 5.5, DIRT)]
    for i in range(8):
        x, z = -24 + (i % 4) * 2.8, -1.5 + (i // 4) * 4
        k.append(bx("Pousse_%d" % i, x - 0.5, 29.4, z - 0.5, x + 0.5, 31.4, z + 0.5, GREEN))
    k += [bx("Arrosoir", -12, 27, 2, -7, 32, 8, mat("Metal_Iron", light=1.1)), rod("Arrosoir_Bec", (-9.5, 28.5, 8), (-9.5, 32, 11.5), 1, IRON),
          bx("Arrosoir_Anse", -10, 32, 4, -9, 34, 6.5, IRON_DARK), bx("Terreau_Tas", -44, 27, 6, -36, 28.6, 10, DIRT)]
    k += drum("Tonneau", (6, 10, -5), 14, 20, PLANK, IRON_DARK, (3, 17)) + [bx("Tonneau_Eau", 1.2, 19.4, -9.8, 10.8, 20.2, -0.2, WATER)]
    k += [bx("Sac", 1, 0, 4, 10, 11, 13, flat((176, 150, 110), 0.1)), bx("Sac_Lien", 3.5, 11, 6.5, 7.5, 13, 10.5, ROPE),
          bx("Sac_Terre", 2, 11, 5, 9, 11.6, 12, DIRT),
          rod("Rateau", (13.4, 0, 10), (14.2, 46, -2), 1.2, PLANK_LIGHT), bx("Rateau_Tete", 11, 45, -3.5, 15.6, 46.5, -1.5, IRON_DARK)]
    return k, None, [FULL, (-47, 32, -15, -5, 68, -6)]


def pecherie():
    """Table du pecheur : poissons, couteau, couperet ; filet tendu au fond, flotteurs, poissons qui sechent ; caisse de glace."""
    k = bench_table("Table", -46, -8, -13, 11, 27, PLANK_DRY, PLANK_DARK, th=3)
    k += fish_box("Poisson_A", -36, 27, 2, 13, (120, 140, 150), 8) + fish_box("Poisson_B", -24, 27, 5, 11, (170, 120, 90), -12)
    k += fish_box("Poisson_C", -30, 27, -5, 12, (110, 130, 120), 20)
    k += [bx("Planche", -20, 27, -9, -10, 28, -1, PLANK_LIGHT), bx("Couteau_Lame", -18, 28, -6, -13, 28.4, -4.6, IRON),
          bx("Couteau_Manche", -13, 28, -6.2, -10.4, 29, -4.4, PLANK_DARK),
          bx("Couperet", -15, 27, 4, -10, 27.6, 9, IRON), bx("Couperet_Manche", -10, 27, 5.8, -9, 28.2, 7.4, PLANK_DARK)]
    k += drum("Bol_Sel", (-43, 28.5, 7), 5, 3, PLANK) + [bx("Sel", -45, 30, 5, -41, 30.4, 9, flat((240, 240, 236), 0.05))]
    k += [bx("Filet_Montant_G", -46, 27, -14, -43, 66, -11, PLANK_DRY), bx("Filet_Montant_D", -11, 27, -14, -8, 66, -11, PLANK_DRY),
          bx("Filet_Barre", -46.5, 64, -14.4, -7.5, 67, -10.6, PLANK_DRY),
          bx("Filet", -43, 34, -12.8, -11, 64, -12.4, NET)]
    for i, x in enumerate((-40, -32, -24, -16)):
        k.append(bx("Flotteur_%d" % i, x - 1.2, 60, -12.4, x + 1.2, 62.4, -11.6, flat((214, 120, 60), 0.15)))
    for i, x in enumerate((-36, -22)):
        k += fish_box("Seche_%d" % i, x, 49, -11.6, 10, (150, 140, 110), vertical=True)
        k.append(bx("Seche_%d_Crochet" % i, x - 0.4, 54, -12.2, x + 0.4, 57, -11.4, IRON_DARK))
    k += [bx("Caisse", -5, 0, -12, 14, 12, 4, PLANK_DRY), bx("Glace", -4, 11.6, -11, 13, 12.4, 3, flat((200, 230, 240), 0.06))]
    k += fish_box("Caisse_Poisson_A", 1, 12.4, -7, 9, (120, 140, 150), 15) + fish_box("Caisse_Poisson_B", 6, 12.4, -1, 9, (170, 120, 90), -20)
    k += drum("Baril_Sel", (9, 7, 9.5), 9, 14, PLANK, IRON_DARK, (3, 11)) + [bx("Baril_Sel_Dessus", 5.6, 14, 6.1, 12.4, 14.5, 12.9, flat((240, 240, 236), 0.05))]
    k += [rod("Canne_A", (13.5, 0, -13), (14.5, 72, -14.5), 1, PLANK_LIGHT), rod("Canne_B", (11.5, 0, -13.5), (9, 70, -14.6), 1, PLANK_LIGHT)]
    return k, None, [FULL, (-47, 32, -15, -7, 67, -10)]


def arcanes():
    """Autel de pierre runique : grimoire ouvert sur pupitre, livres, bougies, parchemin ; stele au cercle de runes ; orbe."""
    rune = runes((0, 0, 0), (120, 190, 255))
    k = [bx("Pilier_G", -44, 0, -10, -36, 24, 8, rune), bx("Pilier_D", -18, 0, -10, -10, 24, 8, rune),
         bx("Plateau", -46, 24, -12, -8, 28, 10, MARBLE_BRICK), bx("Plateau_Runes", -45, 25.5, 10, -9, 26.5, 10.4, RUNE_GLOW, lit=True),
         bx("Pupitre", -36, 28, -6, -24, 31, 4, MARBLE)]
    t = q_axis((1, 0, 0), 18)
    k += [box("Grimoire", (-30, 32.6, -0.4), (16, 1.6, 11), leather((60, 40, 110)), q=t),
          box("Grimoire_Pages", (-30, 33.5, -0.1), (14.6, 0.6, 10), PAPER, q=t)]
    for i, (h, c) in enumerate(((2, (120, 40, 40)), (1.6, (40, 80, 120)), (2.2, (60, 100, 60)))):
        y0 = 28 + sum(v[0] for v in ((2, 0), (1.6, 0), (2.2, 0))[:i])
        k.append(box("Livre_%d" % i, (-41.5, y0 + h / 2.0, -7), (8 - i, h, 6 - i * 0.5), leather(c), q=yrot(8 * i - 6)))
    k += candle("Bougie_A", -44, 28, 4, 6) + candle("Bougie_B", -20, 28, -8, 8) + candle("Bougie_C", -11, 28, 6, 5)
    k += log_x("Parchemin", -22, -14, 29.3, 6, 2.6, PAPER, flat((200, 180, 140), 0.1))
    k += [box("Eclat_%d" % i, (-14 + i * 2.5, 30, -1 + i), (1.8, 4 - i, 1.8), CRYSTAL, q=q_axis((0, 0, 1), 15 - 12 * i), lit=True) for i in range(3)]
    k += [bx("Stele", -40, 28, -14, -14, 70, -11, MARBLE_BRICK), bx("Stele_Sommet", -42, 70, -14.5, -12, 73, -10.5, MARBLE)]
    for i in range(8):
        a = math.radians(45 * i)
        k.append(box("Cercle_Rune_%d" % i, (-27 + 9 * math.cos(a), 50 + 9 * math.sin(a), -10.8), (7, 1.2, 0.5), RUNE_GLOW, q=q_axis((0, 0, 1), 45 * i + 90), lit=True))
    k += [bx("Rune_Centre", -28, 49, -11, -26, 51, -10.6, RUNE_GLOW, lit=True)]
    k += drum("Socle", (6.5, 2, 0), 17, 4, MARBLE)
    k += [bx("Colonne", 3, 4, -3.5, 10, 34, 3.5, rune)]
    k += drum("Chapiteau", (6.5, 35, 0), 12, 2, MARBLE) + drum("Anneau", (6.5, 38.4, 0), 9, 0.8, GOLD)
    k += [box("Orbe", (6.5, 46, 0), (7, 7, 7), CRYSTAL, lit=True), box("Orbe_Pans", (6.5, 46, 0), (7, 7, 7), CRYSTAL, q=q_axis((1, 1, 0), 45), lit=True)]
    for i in range(4):
        a = math.radians(45 + 90 * i)
        k.append(box("Satellite_%d" % i, (6.5 + 7 * math.cos(a), 44 + 2 * (i % 2), 7 * math.sin(a)), (1.6, 3.4, 1.6), CRYSTAL, q=q_axis((0, 0, 1), 14), lit=True))
    return k, ("#7fb8ff", 6), [FULL, (-42, 32, -15, -12, 73, -10), (-1, 32, -7, 14, 51, 7)]


# Atelier : (fabrique, PNJ, nom de l'etabli, matiere des particules, prix en cuivres)
BENCHES = {
    "Scierie": (scierie, "Scieur", "Billot du scieur", "Wood", 2000),
    "Fonderie": (fonderie, "Fondeur", "Four de fonderie", "Stone", 4000),
    "Forge": (forge, "Armurier", "Établi d'armurier", "Stone", 4000),
    "Cuisine": (cuisine, "Cuisinier", "Fourneau de cuisine", "Stone", 2000),
    "Tannerie": (tannerie, "Tanneur", "Cadre de tannage", "Wood", 2000),
    "Sellerie": (sellerie, "Sellier", "Établi de sellier", "Wood", 3000),
    "Tissage": (tissage, "Tisserand", "Métier à tisser", "Wood", 3000),
    "Couture": (couture, "Tailleur", "Table de tailleur", "Wood", 3000),
    "Charpente": (charpente, "Charpentier", "Établi de charpentier", "Wood", 2000),
    "Maconnerie": (maconnerie, "Tailleur de pierre", "Banc de tailleur de pierre", "Stone", 2000),
    "Ferronnerie": (ferronnerie, "Ferronnier", "Établi de ferronnier", "Stone", 4000),
    "Ebenisterie": (ebenisterie, "Ébéniste", "Établi d'ébéniste", "Wood", 3000),
    "Alchimie": (alchimie, "Alchimiste", "Table d'alchimie", "Wood", 5000),
    "Jardin": (jardin, "Jardinier", "Charrette du jardinier", "Wood", 2000),
    "Pecherie": (pecherie, "Pêcheur", "Étal du pêcheur", "Wood", 2000),
    "Arcanes": (arcanes, "Arcaniste", "Table arcanique", "Stone", 8000),
}
SOUND = {"Wood": ("Wood", "ISS_Blocks_Wood", "#7a5233"), "Stone": ("Stone", "ISS_Blocks_Stone", "#8a8a86")}


def item_id(name):
    return "Eldanior_Etabli_" + name


def de(npc):
    return ("de l'" if npc[0] in "AEÉIOU" else "du ") + npc


def item(name, npc, label, kind, height, light):
    particles, sound, color = SOUND[kind]
    bt = {
        "Material": "Solid", "DrawType": "Model", "Opacity": "Semitransparent",
        "CustomModel": "%s/%s.blockymodel" % (MODEL_DIR, name),
        "CustomModelTexture": [{"Texture": "%s/%s_Texture.png" % (MODEL_DIR, name), "Weight": 1}],
        "HitboxType": item_id(name), "VariantRotation": "NESW",
        "Gathering": {"Breaking": {"GatherType": "Benches"}},
        "BlockParticleSetId": particles, "ParticleColor": color, "BlockSoundSetId": particles, "PhysicalMaterialId": particles,
        "Support": {"Down": [{"FaceType": "Full"}]},
        "Interactions": {"Use": {"Interactions": [{"Type": "Simple"}]}},
        "TextureComputedColor": color,
    }
    if light:
        bt["Light"] = {"Color": light[0], "Radius": light[1]}
    return {
        "$Comment": "Etabli dedie (ateliers/Etablis) : F ouvre l'atelier %s. Genere par scripts/ateliers/gen_etablis.py." % name,
        "TranslationProperties": {
            "Name": label,
            "Description": "Établi %s, à poser chez vous. Touche F : vous fabriquez vous-même les recettes de l'atelier, "
                           "sans payer d'artisan. Il faut la compétence du métier (son parchemin) et le niveau des recettes."
                           % de(npc)},
        "Categories": ["Eldanior_System.Autres"],
        "Quality": "Rare", "ItemLevel": 10, "PlayerAnimationsId": "Block",
        "Icon": "Icons/ItemsGenerated/%s.png" % item_id(name),
        "IconProperties": {"Scale": 0.42 if height <= 1.4 else 0.36 if height <= 2.2 else 0.3, "Rotation": [22.5, 45.0, 22.5],
                           "Translation": [12.0, round(-12.0 - 2.5 * (height - 1), 1)]},
        "BlockType": bt,
        "MaxStack": 1,
        "ItemSoundSetId": sound,
    }


# ---------------------------------------------------------------------------------------------------------------------
# Rendu de controle et icone (repris de la Statue des Classes)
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


def draw(quads, tex, size, yaw, pitch, margin=0.06, extent=None):
    cy, sy, cp, sp = math.cos(math.radians(yaw)), math.sin(math.radians(yaw)), math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def project(v):
        x = v[0] * cy + v[2] * sy
        z = -v[0] * sy + v[2] * cy
        return x, v[1] * cp - z * sp, v[1] * sp + z * cp

    pts = [project(v) for vs, _ in quads for v in vs]
    x0, x1 = min(p[0] for p in pts), max(p[0] for p in pts)
    y0, y1 = min(p[1] for p in pts), max(p[1] for p in pts)
    span = extent or max(x1 - x0, y1 - y0)
    scale = size * (1 - 2 * margin) / span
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


def hitbox(b):
    """Boite de collision : unites du modele (origine au centre bas du bloc) -> blocs depuis le coin du bloc, comme le jeu."""
    x0, y0, z0, x1, y1, z1 = b
    r = lambda v: round(v, 4)
    return {"Min": {"X": r(x0 / 32.0 + 0.5), "Y": r(y0 / 32.0), "Z": r(z0 / 32.0 + 0.5)},
            "Max": {"X": r(x1 / 32.0 + 0.5), "Y": r(y1 / 32.0), "Z": r(z1 / 32.0 + 0.5)}}


def coplanar(name, kids):
    """Faces de meme sens dans le meme plan qui se recouvrent (scintillement en jeu) : boites non tournees seulement."""
    boxes = []
    for n in kids:
        if n["shape"]["type"] != "box" or any(abs(n["orientation"][k]) > 1e-6 for k in "xyz"):
            continue
        p, sz, st = n["position"], n["shape"]["settings"]["size"], n["shape"]["stretch"]
        h = [sz[k] * st[k] / 2.0 for k in "xyz"]
        c = [p[k] for k in "xyz"]
        boxes.append((n["name"], [c[i] - h[i] for i in range(3)], [c[i] + h[i] for i in range(3)]))
    bad = []
    for i in range(len(boxes)):
        for j in range(i + 1, len(boxes)):
            (na, a0, a1), (nb, b0, b1) = boxes[i], boxes[j]
            for ax in range(3):
                o = [k for k in range(3) if k != ax]
                if all(min(a1[k], b1[k]) - max(a0[k], b0[k]) > 0.05 for k in o):
                    for side in (0, 1):
                        if ax == 1 and side == 0:
                            continue                                     # dessous : poses au sol ou caches
                        va, vb = (a0, b0) if side == 0 else (a1, b1)
                        if abs(va[ax] - vb[ax]) < 0.02:
                            bad.append("%s/%s" % (na, nb))
    if bad:
        print("  ! %s : %d faces coplanaires : %s" % (name, len(bad), ", ".join(sorted(set(bad))[:12])))


def write_json(rel, data):
    path = os.path.join(SERVER, *rel.split("/"))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


# Etablis refaits par un script dedie (test v3, 2026-12-09 ; couture sur 3 blocs, case de base au milieu) : nom -> (script, hauteur en blocs, lumiere).
DEDICATED = {"Couture": ("gen_etabli_couture.py", 2.45, ("#ffc77a", 7))}
# v3 (2026-12-09 : « maintenant que tu as compris ce que je voulais, ameliore les autres bench ») : les 15 autres, faits par
# gen_etablis_v3.py (un etabli du jeu + un 3e bloc d'objets du jeu). Les fonctions v2 de ce fichier ne servent plus.
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_etablis_v3  # noqa: E402
for _n in gen_etablis_v3.BUILDERS:
    DEDICATED[_n] = ("gen_etablis_v3.py", 2.0, gen_etablis_v3.LIGHTS.get(_n))


def main():
    global atlas
    model_dir = os.path.join(COMMON, *MODEL_DIR.split("/"))
    os.makedirs(model_dir, exist_ok=True)
    sheet_tiles = []
    batches = {}
    for name, (fab, npc, label, kind, _price) in BENCHES.items():
        if name in DEDICATED:
            # Modele, hitbox et icone ecrits par un script dedie (bati sur un etabli du jeu) : ici, l'objet seulement.
            script, height, light = DEDICATED[name]
            data = item(name, npc, label, kind, height, light)
            data["BlockType"]["Opacity"] = "Transparent"
            data["IconProperties"] = {"Scale": 0.27, "Translation": [0, -15], "Rotation": [22.5, 45, 22.5]}
            write_json("Item/Items/Bench/Eldanior/%s.json" % item_id(name), data)
            batches.setdefault(script, []).append(name)
            continue
        atlas = Atlas()
        kids, light, boxes = fab()
        height = max(b[4] for b in boxes) / 32.0
        coplanar(name, kids)
        root = group("Etabli", (0, 0, 0), kids)
        w, h, tex = atlas.texture()
        png.write(os.path.join(model_dir, name + "_Texture.png"), w, h, tex)
        with open(os.path.join(model_dir, name + ".blockymodel"), "w", encoding="utf-8") as f:
            json.dump({"nodes": [root], "lod": "auto"}, f, indent=2, ensure_ascii=False)
        write_json("Item/Items/Bench/Eldanior/%s.json" % item_id(name), item(name, npc, label, kind, height, light))
        write_json("Item/Block/Hitboxes/Bench/%s.json" % item_id(name), {"Boxes": [hitbox(b) for b in boxes]})
        quads = []
        collect(root, (0, 0, 0), ID_Q, quads)
        png.write(os.path.join(COMMON, "Icons", "ItemsGenerated", item_id(name) + ".png"), 64, 64, downscale(draw(quads, tex, 256, 35, 22), 4))
        print("%-12s texture %dx%d, %d noeuds" % (name, w, h, atlas.ids))
        if PREVIEW:
            sheet_tiles.append((name, quads, tex))
    for script, names in batches.items():
        subprocess.run([sys.executable, os.path.join(os.path.dirname(os.path.abspath(__file__)), script), os.path.dirname(COMMON)]
                       + ([PREVIEW] if PREVIEW else []) + (names if script != "gen_etabli_couture.py" else []), check=True)
    if PREVIEW and sheet_tiles:
        os.makedirs(PREVIEW, exist_ok=True)
        S = 300
        for half in (0, 1):
            part = sheet_tiles[half * 8:half * 8 + 8]
            sheet = [[[58, 62, 70, 255] for _ in range(S * 4)] for _ in range(S * 4)]
            for i, (name, quads, tex) in enumerate(part):
                for j, (yaw, pitch) in enumerate(((30, 18), (-140, 14))):
                    frame = draw(quads, tex, S, yaw, pitch, extent=110)
                    ox, oy = (i % 4) * S, ((i // 4) * 2 + j) * S
                    for y in range(S):
                        for x in range(S):
                            if frame[y][x][3]:
                                sheet[oy + y][ox + x] = frame[y][x]
            png.write(os.path.join(PREVIEW, "etablis_%d.png" % half), S * 4, S * 4, sheet)


if __name__ == "__main__":
    main()
