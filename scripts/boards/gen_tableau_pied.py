"""Tableaux de quetes sur pieds (2026-12-07, idee de l'utilisateur d'apres une capture d'un autre serveur) : quetes, prime, guilde.

Le bloc (32 unites = 1 bloc, face avant vers +Z) : deux poteaux sur pieds croises, panneau de planches sombres encadre, rebord en
bas, petit toit a deux pans en bardeaux, et une enseigne peinte sous l avancee du toit (sceau de quete, viseur de prime, blason de guilde).
Le panneau est VIDE : les affiches sont posees au runtime par boards/BoardNotices, une par quete reellement proposee au tableau
(8 au plus, 2 rangees de 4), sur une entite decor (comme le presentoir) :
  - porteur Eldanior_Tableau_Affiches (64 unites = 1 bloc) : un cube cache dans le panneau, sans os de place ;
  - attachements Affiche_<i> (feuille) et Punaise_<i> (cachet) : chacun a SA position sur le tableau (le client ne les accroche
    pas a un os du meme nom : v1 avec os Slot<i> = affiches au sol), legerement de travers ;
  - textures : Affiche_<Picto>_Texture (picto du type de quete) et Punaise_<MissionType>_Texture (couleur des cartes).
Pictos (meme liste que boards.NoticeIcon) : CHASSE patte, MASSACRE dague, EXPLORATION carte au tresor, COLLECTION pieces,
DUEL epees croisees, EXECUTION crane, MINAGE pioche, RECOLTE ble, LIVRAISON caisse, NIVEAU etoile, PAROLE bulle,
AVIS avis de recherche, CONTRAT griffures, GUILDE blason.

Usage : python3 gen_tableau_pied.py <src/main/resources> [dossier d'apercu]
"""
import json, math, os, random, sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'rune_aura_icons'))
import png  # noqa: E402

RES = sys.argv[1]
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
BLOCK_DIR = "Blocks/Eldanior/Tableaux"
ITEM_DIR = "Items/Eldanior/Tableaux"
BLOCK_MODEL = f"{BLOCK_DIR}/Tableau_Pied.blockymodel"
KINDS = (("Quetes", "Tableau des quêtes"), ("Prime", "Tableau de prime"), ("Guilde", "Tableau de guilde"))


def write_json(rel, data):
    path = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")
    print("ecrit", rel)


def write_png(rel, w, h, px):
    path = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    png.write(path, w, h, px)
    print("ecrit", rel)


def clamp(c):
    return [max(0, min(255, int(v))) for v in c[:3]] + [255 if len(c) < 4 else c[3]]


def shade(c, d):
    return clamp([c[0] + d, c[1] + d, c[2] + d])


def blank(w, h):
    return [[[0, 0, 0, 0] for _ in range(w)] for _ in range(h)]


# ======================================================================================================================
# Bloc : boites peintes dans un atlas
# ======================================================================================================================
class Atlas:
    def __init__(self, w):
        self.w, self.h = w, 32
        self.px = blank(w, 32)
        self.x = self.y = self.row = 0
        self.n = 0

    def nid(self):
        self.n += 1
        return str(self.n)

    def put(self, w, h, paint):
        if self.x + w > self.w:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        while self.y + h > self.h:
            self.px += blank(self.w, 32)
            self.h += 32
        ox, oy = self.x, self.y
        for j in range(h):
            for i in range(w):
                self.px[oy + j][ox + i] = clamp(paint(i, j, w, h))
        self.x += w
        self.row = max(self.row, h)
        return ox, oy


def hsh(i, j, s=0):
    return ((i * 73856093) ^ (j * 19349663) ^ (s * 83492791)) & 0xffff


def noise(i, j, amp, s=0):
    return hsh(i, j, s) % (2 * amp + 1) - amp


# --- matieres (i, j dans la face, w, h taille de la face) ---
POST = (96, 62, 38)
PLANK = (68, 44, 28)
TRIM = (120, 80, 48)
SHINGLE = (104, 52, 36)
IRON = (70, 72, 78)


def wood(base, s, along_h=True):
    def p(i, j, w, h):
        a, b = (i, j) if along_h else (j, i)
        d = noise(a // 3, b, 6, s) + (-10 if hsh(a, 0, s) % 7 == 0 else 0)
        if i in (0, w - 1) or j in (0, h - 1):
            d -= 14
        return shade(base, d)
    return p


def planks(i, j, w, h):
    """Planches verticales de 10 px, joints sombres, deux clous par planche."""
    k, x = divmod(i, 10)
    d = noise(k, j // 4, 5, 3) + noise(i, j, 3, 4) + (k % 2) * 6
    if x == 0:
        d -= 26
    if x in (4, 5) and j in (3, h - 4):
        return (40, 36, 34)
    return shade(PLANK, d)


def shingles(i, j, w, h):
    """Bardeaux : rangees de 4 px, decales d'une rangee a l'autre, bas de rangee assombri."""
    r = j // 4
    k = (i + (r % 2) * 3) // 6
    d = noise(k, r, 10, 5) + noise(i, j, 3, 6)
    if j % 4 == 3 or (i + (r % 2) * 3) % 6 == 0:
        d -= 22
    return shade(SHINGLE, d)


def iron(i, j, w, h):
    return shade(IRON, noise(i, j, 6, 7) + (16 if j == 0 else 0))


def sign_paint(kind):
    """Enseigne : planche claire bordee, embleme du tableau au milieu (pixel art 12 x 8)."""
    art = SIGNS[kind]

    def p(i, j, w, h):
        if i in (0, w - 1) or j in (0, h - 1):
            return shade(TRIM, -20)
        base = shade((176, 132, 84), noise(i // 2, j, 5, 9))
        ox, oy = (w - len(art[0])) // 2, (h - len(art)) // 2
        if 0 <= i - ox < len(art[0]) and 0 <= j - oy < len(art):
            ch = art[j - oy][i - ox]
            if ch in PAL:
                return PAL[ch]
        return base
    return p


PAL = {
    "k": (58, 42, 30), "r": (156, 34, 28), "R": (210, 64, 50), "g": (128, 134, 146), "G": (214, 218, 226),
    "b": (106, 68, 38), "B": (164, 114, 64), "y": (214, 158, 44), "Y": (255, 218, 104), "v": (54, 122, 58),
    "V": (118, 182, 80), "w": (244, 238, 222), "p": (206, 84, 148), "P": (240, 150, 196), "u": (54, 94, 168),
    "U": (110, 150, 220), "s": (224, 180, 140), "c": (70, 50, 50), "e": (40, 40, 44),
}

SIGNS = {
    "Quetes": ["...wwwwww...",
               "..wkkkkkkw..",
               "..w......w..",
               "..wkkkk..w..",
               "..w.....vv..",
               "..wkkk.vVVv.",
               "..wwwwwvVVv.",
               "........vv.."],
    "Prime": ["....RRRR....",
              "...R.yy.R...",
              "..R.yYYy.R..",
              "RRRRyYYyRRRR",
              "..R.yyyy.R..",
              "...R.yy.R...",
              "....RRRR....",
              "......R....."],
    "Guilde": ["..kkkkkkkk..",
               "..kppppuuk..",
               "..kpPppuuk..",
               "..kppppuuk..",
               "..kuuuuppk..",
               "...kuuuppk..",
               "....kuupk...",
               ".....kkk...."],
}


def face(o):
    return {"offset": {"x": o[0], "y": o[1]}, "mirror": {"x": False, "y": False}, "angle": 0}


def quat_axis(axis, deg):
    a = math.radians(deg) / 2
    s = math.sin(a)
    return {"x": round(axis[0] * s, 6), "y": round(axis[1] * s, 6), "z": round(axis[2] * s, 6), "w": round(math.cos(a), 6)}


ID_Q = {"x": 0, "y": 0, "z": 0, "w": 1}


def box(atlas, name, center, size, paint, q=ID_Q, faces=None):
    """Boite (unites = pixels). paint : une matiere pour toutes les faces, ou dict face -> matiere."""
    sx, sy, sz = size
    dims = {"front": (sx, sy), "back": (sx, sy), "left": (sz, sy), "right": (sz, sy), "top": (sx, sz), "bottom": (sx, sz)}
    layout = {}
    for f, (w, h) in dims.items():
        if faces is not None and f not in faces:
            continue
        pf = paint[f] if isinstance(paint, dict) else paint
        layout[f] = face(atlas.put(w, h, pf))
    return {"id": atlas.nid(), "name": name, "position": {"x": center[0], "y": center[1], "z": center[2]}, "orientation": q,
            "shape": {"type": "box", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": 1, "y": 1, "z": 1},
                      "settings": {"size": {"x": sx, "y": sy, "z": sz}}, "textureLayout": layout, "unwrapMode": "custom",
                      "visible": True, "doubleSided": False, "shadingMode": "standard"},
            "children": []}


# --- geometrie (x : -48..48, y : 0..96, z : -16..16 ; face avant du panneau en z = 0) ---
POST_X, POST_W = 43, 6
PANEL = (-40, 40, 14, 74)          # x0, x1, y0, y1
ROOF_Y, ROOF_A = 91, 28            # faitage, pente (degres)


def block_model(kind):
    a = Atlas(256)
    parts = []
    for s in (-1, 1):
        x = s * POST_X
        parts.append(box(a, f"Poteau{s}", (x, 45, 0), (POST_W, 90, POST_W), wood(POST, 11 + s, along_h=False)))
        parts.append(box(a, f"Pied{s}", (x, 2, 0), (10, 4, 18), wood(shade(POST, -14), 13 + s)))
        parts.append(box(a, f"Sabot{s}", (x, 5, 0), (8, 2, 8), iron))
    x0, x1, y0, y1 = PANEL
    parts.append(box(a, "Panneau", (0, (y0 + y1) / 2, -1), (x1 - x0, y1 - y0, 2), {
        "front": planks, "back": wood(PLANK, 21), "left": wood(PLANK, 22), "right": wood(PLANK, 22),
        "top": wood(PLANK, 23), "bottom": wood(PLANK, 23)}))
    parts.append(box(a, "Traverse_Haut", (0, y1 + 2, 0), (x1 - x0, 4, 4), wood(TRIM, 31)))
    parts.append(box(a, "Rebord", (0, y0 - 1.5, 1.5), (x1 - x0, 3, 7), wood(TRIM, 32)))
    parts.append(box(a, "Traverse_Bas", (0, 7, 0), (x1 - x0, 3, 3), wood(shade(POST, -8), 33)))
    # enseigne clouee devant la traverse du haut, sous l'avancee du toit
    parts.append(box(a, "Enseigne", (0, 77, 2.5), (20, 10, 1), {f: (sign_paint(kind) if f == "front" else wood(TRIM, 41))
                                                                for f in ("front", "back", "left", "right", "top", "bottom")}))
    # toit a deux pans : chaque pan pivote autour de l'axe X
    depth = 14
    for s in (-1, 1):
        cz = s * depth / 2 * math.cos(math.radians(ROOF_A))
        cy = ROOF_Y - depth / 2 * math.sin(math.radians(ROOF_A))
        parts.append(box(a, f"Pan{s}", (0, round(cy, 3), round(cz, 3)), (104, 2, depth),
                         {"top": shingles, "bottom": wood(PLANK, 51), "front": wood(SHINGLE, 52), "back": wood(SHINGLE, 52),
                          "left": wood(SHINGLE, 53), "right": wood(SHINGLE, 53)},
                         q=quat_axis((1, 0, 0), s * ROOF_A)))
    parts.append(box(a, "Faitage", (0, ROOF_Y + 0.5, 0), (106, 3, 3), wood(shade(POST, -10), 61)))
    root = {"id": a.nid(), "name": "Tableau", "position": {"x": 0, "y": 0, "z": 0}, "orientation": ID_Q,
            "shape": {"type": "none", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": 1, "y": 1, "z": 1}, "settings": {},
                      "textureLayout": {}, "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "standard"},
            "children": parts}
    return {"lod": "auto", "nodes": [root]}, a


# ======================================================================================================================
# Affiches (entite : 64 unites = 1 bloc ; une unite de bloc = 2)
# ======================================================================================================================
NOTE_W, NOTE_H = 16, 20            # en pixels de texture (et en unites de bloc)
COLS = (-28.5, -9.5, 9.5, 28.5)
ROWS = (59, 33)
TILT = (-3, 2, -2, 4, 3, -4, 2, -3)
JITTER = (0, 1, -1, 0, 1, 0, -1, 1)
SLOTS = [(COLS[i % 4] * 2, (ROWS[i // 4] + JITTER[i]) * 2, TILT[i]) for i in range(8)]

PARCHMENT, EDGE, INK = (226, 206, 158), (170, 140, 92), (74, 58, 44)

ICONS = {
    "CHASSE": ["..b....b..",
               ".bb.bb.bb.",
               ".b..bb..b.",
               "....bb....",
               "..bbbbbb..",
               ".bbbbbbbb.",
               ".bbbbbbbb.",
               "..bbbbbb..",
               "...bbbb...",
               ".........."],
    "MASSACRE": ["........gG",
                 ".......gG.",
                 "......gG..",
                 ".....gG...",
                 "..y.gG....",
                 "...yG.....",
                 "...by.....",
                 "..b..y.r..",
                 ".b.....r..",
                 "b......R.."],
    "EXPLORATION": ["BBBBBBBBBB",
                    "Bk.......B",
                    "B.k..r.r.B",
                    "B..k..r..B",
                    "B...kr.r.B",
                    "B..k.....B",
                    "B.k......B",
                    "Bk.......B",
                    "BBBBBBBBBB",
                    ".........."],
    "COLLECTION": ["...yyyy...",
                   "..yYYYYy..",
                   "..yyyyyy..",
                   "..yYYYYy..",
                   "..yyyyyy..",
                   ".yyyyyy...",
                   "yYYYYYYy..",
                   "yyyyyyyyy.",
                   ".yyyyyyy..",
                   ".........."],
    "DUEL": ["G........G",
             ".G......G.",
             "..G....G..",
             "...G..G...",
             "....GG....",
             "....GG....",
             "...y..y...",
             "..yb..by..",
             ".b......b.",
             "b........b"],
    "EXECUTION": ["..kkkkkk..",
                  ".kkkkkkkk.",
                  "kkkkkkkkkk",
                  "k..kkkk..k",
                  "k..kkkk..k",
                  "kkkk..kkkk",
                  ".kkkkkkkk.",
                  "..k.k.k.k.",
                  "..kkkkkkk.",
                  ".........."],
    "MINAGE": ["...gggg...",
               ".ggGbbGgg.",
               "gg..bb..gg",
               "g...bb...g",
               "....bb....",
               "....bb....",
               "....bb....",
               "....bb....",
               "....bb....",
               "....bb...."],
    "RECOLTE": ["....V.....",
                "...VvV....",
                "....v.V...",
                "...Vv.vV..",
                "....vV....",
                "...Vv.....",
                "....v.....",
                "....v.....",
                "...v.v....",
                "..v...v..."],
    "LIVRAISON": ["bbbbbbbbbb",
                  "bBbBBBBbBb",
                  "bBBbBBbBBb",
                  "bBBBbbBBBb",
                  "bBBBbbBBBb",
                  "bBBbBBbBBb",
                  "bBbBBBBbBb",
                  "bbbbbbbbbb",
                  "..........",
                  ".........."],
    "NIVEAU": ["....yy....",
               "....yy....",
               "...yYYy...",
               "yyyyYYyyyy",
               ".yyYYYYyy.",
               "..yYYYYy..",
               "..yyYYyy..",
               ".yy....yy.",
               "yy......yy",
               ".........."],
    "PAROLE": [".kkkkkkkk.",
               "k........k",
               "k.kk.kkk.k",
               "k........k",
               "k.kkk.kk.k",
               "k........k",
               ".kkkkkkkk.",
               "..kk......",
               "..k.......",
               ".........."],
    "CONTRAT": ["r...r...r.",
                ".r...r...r",
                ".r...r...r",
                "..r...r...",
                "..R...R...",
                "...r...r..",
                "...R...R..",
                "....r...r.",
                ".....r...r",
                ".........."],
    "GUILDE": ["kkkkkkkkkk",
               "kppppuuuuk",
               "kpPppuuUuk",
               "kppppuuuuk",
               "kuuuuppppk",
               "kuuuuppppk",
               ".kuuupppk.",
               "..kuuppk..",
               "...kkkk...",
               ".........."],
}
ICON_NAMES = list(ICONS) + ["AVIS"]

# couleurs des cachets : ChapterQuests.MissionType (couleur des contours de carte)
MISSIONS = {"PRINCIPALE": "#f2c45e", "SECONDAIRE": "#6fa8e8", "EXCLUSIVE": "#b47be8", "CLASSE": "#5fd0e0",
            "JOURNALIERE": "#7ed47e", "PRIME": "#e0574a", "CONTRAT": "#e8a050", "MAISON": "#e8a050",
            "GUILDE": "#e46fb4", "MISSION_GUILDE": "#ec95c8"}


def hexc(s):
    return (int(s[1:3], 16), int(s[3:5], 16), int(s[5:7], 16))


def paper(px, rng, w=NOTE_W, h=NOTE_H):
    for j in range(h):
        for i in range(w):
            c = shade(PARCHMENT, rng.randint(-8, 8) - (6 if j > h - 4 else 0))
            if i in (0, w - 1) or j in (0, h - 1):
                c = shade(EDGE, rng.randint(-8, 8))
            px[j][i] = c
    for cx, cy in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)):
        px[cy][cx] = [0, 0, 0, 0]                                                   # coins ecornes
    px[h - 1][w - 2] = [0, 0, 0, 0]


def lines(px, rng, y, rows, x0=3, x1=NOTE_W - 3):
    for r in range(rows):
        end = x1 - rng.randint(0, 4)
        for i in range(x0, end):
            if rng.random() < 0.85:
                px[y + r * 2][i] = clamp(INK)


def note_texture(name):
    rng = random.Random(sum(ord(c) * (k + 1) for k, c in enumerate(name)))
    px = blank(32, 32)
    paper(px, rng)
    if name == "AVIS":
        for j in range(3, 6):                                                     # bandeau « RECHERCHE »
            for i in range(2, NOTE_W - 2):
                px[j][i] = shade((156, 34, 28), rng.randint(-8, 8))
        for i in range(3, NOTE_W - 3, 2):
            px[4][i] = clamp((236, 210, 180))
        hx, hy = NOTE_W // 2, 9                                                   # portrait
        for j in range(7, 15):
            for i in range(4, NOTE_W - 4):
                px[j][i] = shade((134, 140, 150), rng.randint(-6, 6))
                if (i - hx + 0.5) ** 2 + (j - hy) ** 2 <= 5:
                    px[j][i] = shade(PAL["s"], rng.randint(-6, 6))
                elif j >= 12 and abs(i - hx + 0.5) <= (j - 10):
                    px[j][i] = shade(PAL["c"], rng.randint(-5, 5))
        for i in range(4, NOTE_W - 4):
            px[7][i] = clamp(INK); px[14][i] = clamp(INK)
        for j in range(7, 15):
            px[j][4] = clamp(INK); px[j][NOTE_W - 5] = clamp(INK)
        for i, ch in enumerate(".yYy"):                                           # piece d'or + lignes
            if ch != ".":
                px[16][5 + i] = clamp(PAL[ch])
        lines(px, rng, 16, 1, 10, NOTE_W - 3)
        return px
    art = ICONS[name]
    ox, oy = (NOTE_W - 10) // 2, 4
    for j, row in enumerate(art):
        for i, ch in enumerate(row[:10]):
            if ch in PAL:
                px[oy + j][ox + i] = clamp(PAL[ch])
    lines(px, rng, 15, 2)
    return px


def pin_texture(color):
    px = blank(32, 32)
    for j in range(4):
        for i in range(4):
            d = 30 if (i, j) == (1, 1) else (-30 if i == 3 or j == 3 else noise(i, j, 8, 1))
            px[j][i] = shade(color, d)
    return px


def node_none(nid, name, pos, q=ID_Q, children=(), piece=False):
    n = {"id": nid, "name": name, "position": {"x": pos[0], "y": pos[1], "z": pos[2]}, "orientation": q,
         "shape": {"type": "none", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": 1, "y": 1, "z": 1}, "settings": {},
                   "textureLayout": {}, "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "standard"},
         "children": list(children)}
    if piece:
        n["settings"] = {"isPiece": True}
    return n


def rig_model():
    """Porteur : un petit cube cache dans l'epaisseur du panneau (geometrie visible exigee), rien d'autre.

    2026-12-07 (retour de l'utilisateur : « les affiches sont dans le sol ») : le client ne place PAS un attachement sur l'os du
    porteur qui porte le meme nom (os Slot0..7 de la v1) : toutes les affiches tombaient a l'origine de l'entite, au pied du
    tableau. Chaque attachement porte maintenant sa propre position, sous une racine a l'origine au nom unique.
    """
    core = {"id": "2", "name": "Coeur", "position": {"x": 0, "y": 88, "z": -2}, "orientation": ID_Q,
            "shape": {"type": "box", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": 1, "y": 1, "z": 1},
                      "settings": {"size": {"x": 2, "y": 2, "z": 2}},
                      "textureLayout": {f: face((0, 0)) for f in ("front", "back", "left", "right", "top", "bottom")},
                      "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "standard"},
            "children": []}
    return {"lod": "auto", "nodes": [node_none("1", "Root", (0, 0, 0), children=[core])]}


def note_model(i):
    """Feuille de la place i, a sa position sur le tableau (repere de l'entite, 64 unites = 1 bloc), penchee de TILT[i]."""
    x, y, t = SLOTS[i]
    sheet = {"id": "2", "name": "Feuille", "position": {"x": x, "y": y, "z": 0.6}, "orientation": quat_axis((0, 0, 1), t),
             "shape": {"type": "quad", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": 2, "y": 2, "z": 1},
                       "settings": {"size": {"x": NOTE_W, "y": NOTE_H}, "normal": "+Z"},
                       "textureLayout": {"front": face((0, 0))}, "unwrapMode": "custom", "visible": True,
                       "doubleSided": False, "shadingMode": "standard"},
             "children": []}
    return {"lod": "auto", "nodes": [node_none("1", f"Affiche{i}", (0, 0, 0), children=[sheet])]}


def pin_model(i):
    """Cachet de la place i : en haut de la feuille, au milieu (suit la pente de la feuille)."""
    x, y, t = SLOTS[i]
    up = NOTE_H - 4                                                                # 2 px sous le bord haut (feuille : 2 unites/px)
    a = math.radians(t)
    seal = {"id": "2", "name": "Cachet",
            "position": {"x": round(x - math.sin(a) * up, 3), "y": round(y + math.cos(a) * up, 3), "z": 1.8},
            "orientation": quat_axis((0, 0, 1), t),
            "shape": {"type": "box", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": 1, "y": 1, "z": 1},
                      "settings": {"size": {"x": 4, "y": 4, "z": 2}},
                      "textureLayout": {f: face((0, 0)) for f in ("front", "back", "left", "right", "top", "bottom")},
                      "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "standard"},
            "children": []}
    return {"lod": "auto", "nodes": [node_none("1", f"Punaise{i}", (0, 0, 0), children=[seal])]}


# ======================================================================================================================
# Rendu de face (icones, apercu) : boites projetees, de l'arriere vers l'avant
# ======================================================================================================================
def front_render(model, tex, notes, scale):
    """Vue de face orthographique, x -52..52, y 0..100 (unites de bloc) ; notes : [(nom, mission)] pour les places 0..7."""
    W, H = 104 * scale, 100 * scale
    img = blank(W, H)
    zbuf = [[-1e9] * W for _ in range(H)]

    def plot(ux, uy, z, c):
        ix, iy = int(math.floor((ux + 52) * scale)), int(math.floor((100 - uy) * scale))
        if 0 <= ix < W and 0 <= iy < H and c[3] > 0 and z >= zbuf[iy][ix]:
            zbuf[iy][ix] = z
            img[iy][ix] = list(c)

    def sample(o, u, v):
        return tex[o["y"] + v][o["x"] + u]

    for n in model["nodes"][0]["children"]:
        p, s, lay, q = n["position"], n["shape"]["settings"]["size"], n["shape"]["textureLayout"], n["orientation"]
        ang = 2 * math.degrees(math.asin(max(-1, min(1, q["x"])))) if q["x"] else 0
        if ang:                                                                    # pan du toit : face du dessus inclinee
            o = lay["top"]["offset"]
            c, sn = math.cos(math.radians(ang)), math.sin(math.radians(ang))
            for k in range(int(s["z"]) * scale):
                lz = -s["z"] / 2 + (k + 0.5) / scale
                y = p["y"] + s["y"] / 2 * c - lz * sn
                z = p["z"] + s["y"] / 2 * sn + lz * c
                for i in range(int(s["x"]) * scale):
                    lx = -s["x"] / 2 + (i + 0.5) / scale
                    plot(p["x"] + lx, y, z + 1, sample(o, int(lx + s["x"] / 2), int(lz + s["z"] / 2)))
            continue
        o = lay["front"]["offset"]
        zf = p["z"] + s["z"] / 2
        for j in range(int(s["y"]) * scale):
            for i in range(int(s["x"]) * scale):
                u, v = i // scale, j // scale
                plot(p["x"] - s["x"] / 2 + (i + 0.5) / scale, p["y"] + s["y"] / 2 - (j + 0.5) / scale, zf, sample(o, u, v))
    for k, (name, mission) in enumerate(notes):
        x, y, t = SLOTS[k]
        x, y = x / 2, y / 2
        sheet = note_texture(name)
        a = math.radians(t)
        for j in range(NOTE_H * scale):
            for i in range(NOTE_W * scale):
                lx, ly = -NOTE_W / 2 + (i + 0.5) / scale, NOTE_H / 2 - (j + 0.5) / scale
                c = sheet[int(NOTE_H / 2 - ly)][int(lx + NOTE_W / 2)]
                plot(x + lx * math.cos(a) - ly * math.sin(a), y + lx * math.sin(a) + ly * math.cos(a), 0.3, c)
        pc = hexc(MISSIONS[mission])
        cx, cy = x - (NOTE_H / 2 - 2) * math.sin(a), y + (NOTE_H / 2 - 2) * math.cos(a)
        for j in range(2 * scale):
            for i in range(2 * scale):
                plot(cx - 1 + (i + 0.5) / scale, cy + 1 - (j + 0.5) / scale, 1, shade(pc, 20 if i < scale and j < scale else -10))
    return img, W, H


def downscale(img, W, H, size):
    """Icone carree : image centree dans un carre, moyenne des pixels opaques."""
    side = max(W, H)
    sq = blank(side, side)
    ox, oy = (side - W) // 2, (side - H) // 2
    for y in range(H):
        for x in range(W):
            sq[oy + y][ox + x] = img[y][x]
    k = side / size
    out = blank(size, size)
    for y in range(size):
        for x in range(size):
            acc, n, tot = [0, 0, 0], 0, 0
            for yy in range(int(y * k), int((y + 1) * k)):
                for xx in range(int(x * k), int((x + 1) * k)):
                    tot += 1
                    c = sq[yy][xx]
                    if c[3]:
                        n += 1
                        acc = [acc[0] + c[0], acc[1] + c[1], acc[2] + c[2]]
            if n and n * 2 >= tot * 0.6:
                out[y][x] = [acc[0] // n, acc[1] // n, acc[2] // n, 255]
    return out


SAMPLE = {
    "Quetes": [("MASSACRE", "JOURNALIERE"), ("CHASSE", "JOURNALIERE"), ("MINAGE", "JOURNALIERE"), ("RECOLTE", "JOURNALIERE"),
               ("EXPLORATION", "SECONDAIRE"), ("DUEL", "JOURNALIERE"), ("LIVRAISON", "SECONDAIRE"), ("COLLECTION", "JOURNALIERE")],
    "Prime": [("AVIS", "PRIME"), ("CONTRAT", "CONTRAT"), ("AVIS", "PRIME"), ("CONTRAT", "CONTRAT"),
              ("AVIS", "PRIME"), ("CONTRAT", "CONTRAT"), ("AVIS", "PRIME")],
    "Guilde": [("GUILDE", "GUILDE"), ("GUILDE", "GUILDE"), ("CHASSE", "MISSION_GUILDE"), ("MASSACRE", "MISSION_GUILDE"),
               ("CHASSE", "MISSION_GUILDE"), ("GUILDE", "GUILDE")],
}


# ======================================================================================================================
# Ecriture
# ======================================================================================================================
write_json("Server/Item/Block/Hitboxes/Eldanior/Tableau_Pied_3x3.json",
           {"Boxes": [{"Min": {"X": -1, "Y": 0, "Z": 0.3}, "Max": {"X": 2, "Y": 3, "Z": 0.7}}]})

previews = []
model_written = False
for kind, label in KINDS:
    model, atlas = block_model(kind)
    if not model_written:                                                          # meme geometrie pour les trois
        write_json(f"Common/{BLOCK_MODEL}", model)
        model_written = True
    write_png(f"Common/{BLOCK_DIR}/Tableau_Pied_{kind}_Texture.png", atlas.w, atlas.h, atlas.px)
    img, W, H = front_render(model, atlas.px, SAMPLE[kind], 4)
    write_png(f"Common/Icons/ItemsGenerated/Eldanior_Tableau_{kind}.png", 64, 64, downscale(img, W, H, 64))
    previews.append((img, W, H))
    write_json(f"Server/Item/Items/Furniture/Eldanior/Eldanior_Tableau_{kind}.json", {
        "TranslationProperties": {"Name": label},
        "Quality": "Technical",
        "PlayerAnimationsId": "Block",
        "Categories": ["Eldanior_System.Autres"],
        "Icon": f"Icons/ItemsGenerated/Eldanior_Tableau_{kind}.png",
        "Interactions": {"Primary": "Block_Primary", "Secondary": "Block_Secondary"},
        "BlockType": {
            "BlockParticleSetId": "Wood",
            "BlockSoundSetId": "Wood",
            "PhysicalMaterialId": "Wood",
            "CustomModel": BLOCK_MODEL,
            "CustomModelScale": 1,
            "CustomModelTexture": [{"Texture": f"{BLOCK_DIR}/Tableau_Pied_{kind}_Texture.png", "Weight": 1}],
            "DrawType": "Model",
            "Gathering": {"Soft": {"IsWeaponBreakable": False}},
            "HitboxType": "Tableau_Pied_3x3",
            "Material": "Solid",
            "Opacity": "Transparent",
            "ParticleColor": "#543022",
            "Support": {"Down": [{"FaceType": "Full"}]},
            "VariantRotation": "NESW",
            # Touche d'interaction : interaction Use sans effet, sinon le moteur n'emet pas UseBlockEvent (BoardInteractEvent)
            "Interactions": {"Use": {"Interactions": [{"Type": "Simple"}]}},
            "TextureComputedColor": "#4F3A29",
        },
        "Scale": 0.3,
        "MaxStack": 1,
        "ItemSoundSetId": "ISS_Blocks_Wood",
    })

# porteur des affiches, attachements, textures
write_json(f"Common/{ITEM_DIR}/Affiches_Rig.blockymodel", rig_model())
rig_tex = blank(32, 32)
for j in range(2):
    for i in range(2):
        rig_tex[j][i] = clamp(PLANK)
write_png(f"Common/{ITEM_DIR}/Affiches_Rig_Texture.png", 32, 32, rig_tex)
for i in range(8):
    write_json(f"Common/{ITEM_DIR}/Affiche_{i}.blockymodel", note_model(i))
    write_json(f"Common/{ITEM_DIR}/Punaise_{i}.blockymodel", pin_model(i))
for name in ICON_NAMES:
    write_png(f"Common/{ITEM_DIR}/Affiche_{name}_Texture.png", 32, 32, note_texture(name))
for name, color in MISSIONS.items():
    write_png(f"Common/{ITEM_DIR}/Punaise_{name}_Texture.png", 32, 32, pin_texture(hexc(color)))
write_json("Server/Models/Eldanior/Tableaux/Eldanior_Tableau_Affiches.json", {
    "Model": f"{ITEM_DIR}/Affiches_Rig.blockymodel",
    "Texture": f"{ITEM_DIR}/Affiches_Rig_Texture.png",
    "EyeHeight": 0.5,
    # boite fine, cachee dans le panneau : ne gene pas la visee du bloc, assez large pour le tri LOD du serveur
    # (BoardNotices la recalcule selon l'orientation du tableau)
    "HitBox": {"Min": {"X": -1.4, "Y": 0.4, "Z": -0.06}, "Max": {"X": 1.4, "Y": 2.6, "Z": -0.02}},
})

if PREVIEW:
    os.makedirs(PREVIEW, exist_ok=True)
    W = sum(p[1] for p in previews)
    H = max(p[2] for p in previews)
    sheet = [[[40, 44, 52, 255] for _ in range(W)] for _ in range(H)]
    x0 = 0
    for img, w, h in previews:
        for y in range(h):
            for x in range(w):
                if img[y][x][3]:
                    sheet[y][x0 + x] = img[y][x]
        x0 += w
    png.write(os.path.join(PREVIEW, "tableaux_pied.png"), W, H, sheet)
    notes = blank(32 * 8, 32 * 2)
    for k, name in enumerate(ICON_NAMES):
        t = note_texture(name)
        for y in range(NOTE_H):
            for x in range(NOTE_W):
                notes[(k // 8) * 32 + y][(k % 8) * 32 + x] = t[y][x]
    big = [[notes[y // 4][x // 4] for x in range(32 * 8 * 4)] for y in range(32 * 2 * 4)]
    png.write(os.path.join(PREVIEW, "affiches.png"), 32 * 8 * 4, 32 * 2 * 4, big)
    print("apercu", PREVIEW)
