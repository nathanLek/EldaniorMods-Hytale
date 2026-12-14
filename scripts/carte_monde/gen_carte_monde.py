#!/usr/bin/env python3
"""Carte du monde peinte (2026-12-13), v3 : plus nette, zoom par Marquisat, capitale.

Demandes de l'utilisateur, d'apres la « World Map » d'un autre serveur :
 - une carte peinte mais calculee depuis NOTRE monde, ou chaque region est un Marquisat (un seul serveur) ;
 - v2 « un meilleur rendu, comme le screen » ; v3 « ameliore le rendu, plus net », « zoomer sur un Marquisat », « afficher le
   centre du royaume pour la capitale », « en zoom, afficher les Duches ».

Entree : l'export du terrain fait par le serveur (panneau admin › Tableau › Carte du royaume › Exporter le terrain, classe
WorldMapExport) : dossier eldanior_data/carte_monde du mod (terrain.bin.gz : hauteur, eau, biome tous les 8 blocs ;
terrain.json : rectangle, biomes, domaines).

Sorties (--installer) :
 - Common/UI/Custom/CarteMonde/CarteMonde.png : le royaume entier (1344 px de large) ;
 - Common/UI/Custom/CarteMonde/Zoom<Nom>.png : un carre de 640 px par Marquisat et un pour la capitale ;
 - eldanior/carte_monde.json : cadres bloc -> pixel de chaque image, pour gui/tabs/CarteTab.
Noms, joueurs, « vous etes ici » et evenements ne sont pas dans les images : l'onglet les pose par-dessus.

Nettete : chaque image est peinte en 2x (SS) puis reduite (moyenne 2x2), puis une passe de nettete (masque flou).
Les dessins (arbres, montagnes, villes) gardent la meme taille a l'ecran dans le zoom : il y en a donc plus, plus fins.

v4 (2026-12-14, « zoomer sur la capitale, afficher les villes, le hub n'est pas clair, ameliore encore le rendu ») :
zoom de la capitale (ZoomCapitale.png, id « capitale »), routes de terre de la capitale vers chaque ville et le hub
(pointilles sur l'eau), Hub dessine a part (place de pierre + portail lumineux), canopee sombre sous les forets, cotes
cernees d'un trait d'encre, verts moins acides ; zooms a 640 px (5 images : l'atlas reste au meme total).

Python pur, aucune dependance ; les images sont peintes en parallele (un processus par image), quelques minutes.

    python3 scripts/carte_monde/gen_carte_monde.py --apercu=<dossier>     # apercus (avec reperes) dans ce dossier
    python3 scripts/carte_monde/gen_carte_monde.py --installer            # images du mod + carte_monde.json
    options : --export=<dossier carte_monde>  --largeur=1344  --zoom=640  --graine=7  --seul=main|capitale|<id de Marquisat>

Atlas des images d'interface presque plein (~67 Mpx en tout) : le script affiche le total apres --installer.
"""
import array, glob, gzip, json, math, os, random, re, struct, sys, zlib
from multiprocessing import Pool

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TEX = os.path.join(ROOT, "src/main/resources/Common/UI/Custom/CarteMonde")
META = os.path.join(ROOT, "src/main/resources/eldanior/carte_monde.json")
SAVES = os.path.expanduser("~/Library/Application Support/Hytale/UserData/Saves")
SS = 2                      # sur-echantillonnage
NO_WATER = -32768


# ---------------------------------------------------------------- entrees

def find_export():
    cands = glob.glob(os.path.join(SAVES, "*/mods/eldaniorsystem_EldaniorSystem/eldanior_data/carte_monde/terrain.json"))
    cands += glob.glob(os.path.join(ROOT, "run/mods/eldaniorsystem_EldaniorSystem/eldanior_data/carte_monde/terrain.json"))
    if not cands:
        sys.exit("Aucun export trouve : panneau admin › Carte du royaume › Exporter le terrain, ou --export=<dossier>")
    return os.path.dirname(max(cands, key=os.path.getmtime))


def load(dirpath):
    meta = json.load(open(os.path.join(dirpath, "terrain.json"), encoding="utf-8"))
    raw = gzip.open(os.path.join(dirpath, "terrain.bin.gz")).read()
    if raw[:7] != b"ELDMAP1":
        sys.exit("terrain.bin.gz : en-tete inconnu")
    w, h, step, x0, z0 = struct.unpack(">5i", raw[7:27])
    a = array.array("h")
    a.frombytes(raw[27:27 + w * h * 6])
    if sys.byteorder == "little":
        a.byteswap()
    return meta, w, h, step, x0, z0, a[0::3], a[1::3], a[2::3]


# ---------------------------------------------------------------- types de terrain

KINDS = {
    "plaine":   (138, 172, 80),
    "foret":    (96, 146, 60),
    "jungle":   (70, 136, 58),
    "taiga":    (100, 128, 96),
    "neige":    (234, 240, 246),
    "desert":   (230, 196, 126),
    "savane":   (200, 182, 98),
    "marais":   (104, 116, 76),
    "volcan":   (70, 60, 60),
    "roche":    (148, 138, 120),
}
KLIST = list(KINDS)
KEYS = [
    ("volcan", ("volcan", "lava", "magma", "ash", "burn", "scorch", "ember", "cinder", "devast")),
    ("neige", ("snow", "ice", "glacier", "frozen", "tundra", "winter", "arctic", "frost")),
    ("taiga", ("taiga", "boreal", "pine", "conifer", "spruce", "fir")),
    ("desert", ("desert", "dune", "sand", "arid", "badland", "mesa", "canyon", "oasis")),
    ("savane", ("savanna", "savannah", "steppe", "dry", "shrub")),
    ("marais", ("swamp", "marsh", "bog", "mire", "wetland", "mangrove")),
    ("jungle", ("jungle", "tropic", "rainforest")),
    ("roche", ("mountain", "peak", "cliff", "rock", "highland", "alpine", "crag", "stone")),
    ("foret", ("forest", "wood", "grove", "autumn", "birch", "oak")),
    ("plaine", ("plain", "meadow", "grass", "field", "prairie", "hill")),
]
ZONE_KIND = {"1": "plaine", "2": "desert", "3": "taiga", "4": "volcan"}


def kind_of(name, zone):
    n = (name or "").lower()
    for k, words in KEYS:
        if any(wd in n for wd in words):
            return k
    z = (zone or "").lower()
    for k, words in KEYS:
        if any(wd in z for wd in words):
            return k
    for ch in z:
        if ch in ZONE_KIND:
            return ZONE_KIND[ch]
    return "plaine"


# ---------------------------------------------------------------- outils

def clamp(v, a=0.0, b=1.0):
    return a if v < a else b if v > b else v


def mix(c1, c2, t):
    return (c1[0] + (c2[0] - c1[0]) * t, c1[1] + (c2[1] - c1[1]) * t, c1[2] + (c2[2] - c1[2]) * t)


def farr(n, v=0.0):
    return array.array("f", [v]) * n


class Noise:
    """Bruit de valeur lisse, stable pour une graine ; coordonnees en blocs du monde (meme motif dans toutes les vues)."""

    def __init__(self, seed, cell, x0, z0, x1, z1):
        self.cell = cell
        self.ix0, self.iz0 = math.floor(x0 / cell) - 1, math.floor(z0 / cell) - 1
        self.gw = int((x1 - x0) / cell) + 5
        gh = int((z1 - z0) / cell) + 5
        self.g = []
        for j in range(gh):                         # valeur d'un noeud = fonction de ses coordonnees absolues
            for i in range(self.gw):
                rnd = random.Random((seed * 73856093) ^ ((self.ix0 + i) * 19349663) ^ ((self.iz0 + j) * 83492791))
                self.g.append(rnd.random())

    def at(self, bx, bz):
        fx, fy = bx / self.cell - self.ix0, bz / self.cell - self.iz0
        ix, iy = int(fx), int(fy)
        tx, ty = fx - ix, fy - iy
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        g, gw = self.g, self.gw
        i = iy * gw + ix
        a = g[i] + (g[i + 1] - g[i]) * tx
        b = g[i + gw] + (g[i + gw + 1] - g[i + gw]) * tx
        return a + (b - a) * ty


class Canvas:
    def __init__(self, W, H):
        self.W, self.H = W, H
        self.r, self.g, self.b = farr(W * H), farr(W * H), farr(W * H)

    def put(self, i, c):
        self.r[i], self.g[i], self.b[i] = c

    def blend(self, x, y, c, a):
        if a <= 0 or x < 0 or y < 0 or x >= self.W or y >= self.H:
            return
        i = y * self.W + x
        self.r[i] += (c[0] - self.r[i]) * a
        self.g[i] += (c[1] - self.g[i]) * a
        self.b[i] += (c[2] - self.b[i]) * a

    def disc(self, cx, cy, rad, c, a=1.0, sy=1.0):
        x0, x1 = max(0, int(cx - rad - 1)), min(self.W, int(cx + rad + 2))
        y0, y1 = max(0, int(cy - rad * sy - 1)), min(self.H, int(cy + rad * sy + 2))
        for y in range(y0, y1):
            dy = (y + 0.5 - cy) / sy
            for x in range(x0, x1):
                dx = x + 0.5 - cx
                d = math.sqrt(dx * dx + dy * dy) - rad
                if d < 0.5:
                    self.blend(x, y, c, a * (0.5 - d if d > -0.5 else 1.0))

    def tri(self, ax, ay, bx, by, cx, cy, col, a=1.0):
        x0, x1 = max(0, int(min(ax, bx, cx)) - 1), min(self.W, int(max(ax, bx, cx)) + 2)
        y0, y1 = max(0, int(min(ay, by, cy)) - 1), min(self.H, int(max(ay, by, cy)) + 2)
        edges = []
        for (px, py, qx, qy) in ((ax, ay, bx, by), (bx, by, cx, cy), (cx, cy, ax, ay)):
            ex, ey = qx - px, qy - py
            ln = math.hypot(ex, ey) or 1.0
            edges.append((px, py, ex / ln, ey / ln))
        sgn = 1.0 if (bx - ax) * (cy - ay) - (by - ay) * (cx - ax) > 0 else -1.0
        for y in range(y0, y1):
            fy = y + 0.5
            for x in range(x0, x1):
                fx = x + 0.5
                m = -1e9
                for (px, py, ux, uy) in edges:
                    d = sgn * ((fx - px) * uy - (fy - py) * ux)
                    if d > m:
                        m = d
                if m < 0.5:
                    self.blend(x, y, col, a * (0.5 - m if m > -0.5 else 1.0))

    def rect(self, x0, y0, x1, y1, col, a=1.0):
        for y in range(max(0, int(y0)), min(self.H, int(math.ceil(y1)))):
            cy = clamp(min(y + 1, y1) - max(y, y0))
            for x in range(max(0, int(x0)), min(self.W, int(math.ceil(x1)))):
                cx = clamp(min(x + 1, x1) - max(x, x0))
                self.blend(x, y, col, a * cx * cy)

    def line(self, x0, y0, x1, y1, w, col, a=1.0):
        n = int(math.hypot(x1 - x0, y1 - y0) * 2) + 1
        for s in range(n + 1):
            t = s / n
            self.disc(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, w / 2, col, a * 0.5)

    def downsample(self, k):
        W, H = self.W // k, self.H // k
        out = Canvas(W, H)
        n = k * k
        for y in range(H):
            for x in range(W):
                sr = sg = sb = 0.0
                for dy in range(k):
                    o = (y * k + dy) * self.W + x * k
                    for dx in range(k):
                        sr += self.r[o + dx]; sg += self.g[o + dx]; sb += self.b[o + dx]
                i = y * W + x
                out.r[i], out.g[i], out.b[i] = sr / n, sg / n, sb / n
        return out

    def sharpen(self, amount):
        """Masque flou : img + amount * (img - flou 3x3)."""
        W, H = self.W, self.H
        for ch in (self.r, self.g, self.b):
            bl = blur(ch, W, H, 1)
            for i in range(W * H):
                v = ch[i] + amount * (ch[i] - bl[i])
                ch[i] = 0.0 if v < 0 else 255.0 if v > 255 else v

    def png(self, path):
        os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
        W, H = self.W, self.H
        rows = bytearray()
        for y in range(H):
            rows.append(0)
            o = y * W
            for x in range(W):
                i = o + x
                rows += bytes((int(clamp(self.r[i], 0, 255)), int(clamp(self.g[i], 0, 255)), int(clamp(self.b[i], 0, 255))))
        def chunk(t, d):
            return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
        data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 2, 0, 0, 0)) \
            + chunk(b"IDAT", zlib.compress(bytes(rows), 9)) + chunk(b"IEND", b"")
        open(path, "wb").write(data)


def blur(v, W, H, r):
    """Flou en boite (deux passes separables)."""
    out = farr(W * H)
    n = 2 * r + 1
    for y in range(H):
        o = y * W
        acc = sum(v[o + min(W - 1, max(0, x))] for x in range(-r, r + 1))
        for x in range(W):
            out[o + x] = acc / n
            acc += v[o + min(W - 1, x + r + 1)] - v[o + max(0, x - r)]
    res = farr(W * H)
    for x in range(W):
        acc = sum(out[min(H - 1, max(0, y)) * W + x] for y in range(-r, r + 1))
        for y in range(H):
            res[y * W + x] = acc / n
            acc += out[min(H - 1, y + r + 1) * W + x] - out[max(0, y - r) * W + x]
    return res


def water_bodies(wet, W, H, small):
    """1 pour l'eau des composantes de moins de small pixels (lacs, rivieres)."""
    seen = bytearray(W * H)
    out = bytearray(W * H)
    for s0 in range(W * H):
        if not wet[s0] or seen[s0]:
            continue
        comp, stack = [], [s0]
        seen[s0] = 1
        while stack:
            i = stack.pop()
            comp.append(i)
            x = i % W
            for j in ((i - 1) if x > 0 else -1, (i + 1) if x < W - 1 else -1, i - W, i + W):
                if 0 <= j < W * H and wet[j] and not seen[j]:
                    seen[j] = 1
                    stack.append(j)
        if len(comp) < small:
            for i in comp:
                out[i] = 1
    return out


def chamfer(mask, W, H):
    """Distance (px) au plus proche pixel ou mask est vrai (chanfrein 3-4, deux passes)."""
    INF = 1 << 28
    d = array.array("i", (0 if m else INF for m in mask))
    for y in range(H):
        o = y * W
        for x in range(W):
            i = o + x
            v = d[i]
            if v == 0:
                continue
            if x > 0 and d[i - 1] + 3 < v: v = d[i - 1] + 3
            if y > 0:
                j = i - W
                if d[j] + 3 < v: v = d[j] + 3
                if x > 0 and d[j - 1] + 4 < v: v = d[j - 1] + 4
                if x < W - 1 and d[j + 1] + 4 < v: v = d[j + 1] + 4
            d[i] = v
    for y in range(H - 1, -1, -1):
        o = y * W
        for x in range(W - 1, -1, -1):
            i = o + x
            v = d[i]
            if v == 0:
                continue
            if x < W - 1 and d[i + 1] + 3 < v: v = d[i + 1] + 3
            if y < H - 1:
                j = i + W
                if d[j] + 3 < v: v = d[j] + 3
                if x < W - 1 and d[j + 1] + 4 < v: v = d[j + 1] + 4
                if x > 0 and d[j - 1] + 4 < v: v = d[j - 1] + 4
            d[i] = v
    return array.array("f", (v / 3.0 for v in d))


# ---------------------------------------------------------------- domaines

def circle_of(d):
    """(cx, cz, rx, rz, cylindre) en blocs."""
    return ((d["minX"] + d["maxX"] + 1) / 2, (d["minZ"] + d["maxZ"] + 1) / 2,
            (d["maxX"] - d["minX"] + 1) / 2, (d["maxZ"] - d["minZ"] + 1) / 2, d.get("cylinder", True))


def inside(c, bx, bz):
    cx, cz, rx, rz, cyl = c
    if cyl:
        return (bx - cx) ** 2 + (bz - cz) ** 2 <= rx * rx
    return abs(bx - cx) <= rx and abs(bz - cz) <= rz


def slug(name):
    n = re.sub(r"(?i)^(marquisat|grand_territoire|territoire)[_ ]+", "", name)
    n = "".join(ch for ch in n.replace("_", " ").title() if ch.isalnum())
    return n.encode("ascii", "ignore").decode() or "Marquisat"


def views(meta, w, h, step, x0, z0, W, Z):
    """Images a peindre : le royaume entier, puis un carre par Marquisat."""
    x1, z1 = x0 + w * step, z0 + h * step
    out = [{"key": "main", "file": "CarteMonde.png", "x0": x0, "z0": z0, "bpp": (x1 - x0) / W, "W": W,
            "H": int(round(W * h / w))}]
    for d in sorted((d for d in meta.get("domains", []) if d["type"] == "GRAND_TERRITORY"), key=lambda d: d["id"]):
        cx, cz, rx, rz, _ = circle_of(d)
        half = max(rx, rz) * 1.14
        vx0 = clamp(cx - half, x0, x1 - 2 * half)
        vz0 = clamp(cz - half, z0, z1 - 2 * half)
        out.append({"key": d["id"], "file": f"Zoom{slug(d['name'])}.png", "x0": vx0, "z0": vz0, "bpp": 2 * half / Z,
                    "W": Z, "H": Z, "name": d["name"]})
    for d in (d for d in meta.get("domains", []) if d["type"] == "KINGDOM"):
        cx, cz, *_ = circle_of(d)
        half = CAPITAL_HALF
        vx0 = clamp(cx - half, x0, x1 - 2 * half)
        vz0 = clamp(cz - half, z0, z1 - 2 * half)
        out.append({"key": "capitale", "file": "ZoomCapitale.png", "x0": vx0, "z0": vz0, "bpp": 2 * half / Z,
                    "W": Z, "H": Z, "name": "Capitale"})
        break
    return out


# ---------------------------------------------------------------- peinture

CAPITAL_HALF = 1450        # zoom de la capitale : carre de 2 x 1450 blocs autour du centre du royaume
CASTLE_K = {"main": 1.0, "capitale": 2.0}          # taille du chateau par vue (1,3 dans un zoom de Marquisat)
VEG = {"foret": (3.2, 0.26), "jungle": (3.1, 0.20), "taiga": (3.3, 0.28), "neige": (6.0, 0.55),
       "plaine": (6.0, 0.62), "savane": (11.0, 0.45), "marais": (6.0, 0.40), "volcan": (10.0, 0.5), "roche": (8, 0.7)}
CANOPY = {"foret": (44, 90, 38), "jungle": (32, 84, 40), "taiga": (38, 70, 56), "marais": (56, 72, 44)}

SHAL, MIDW, DEEP, ABYSS = (98, 184, 198), (48, 118, 164), (28, 70, 126), (16, 38, 82)
FOAM, SAND = (222, 240, 230), (232, 214, 162)


def paint(job):
    src, view, seed, markers, out_path = job
    meta, w, h, step, ex0, ez0, hgt, wat, bio = load(src)
    S = SS
    W, H = view["W"] * S, view["H"] * S
    N = W * H
    bi = view["bpp"] / S                      # blocs par pixel interne
    vx0, vz0 = view["x0"], view["z0"]
    zoom = view["key"] != "main"
    capital = view["key"] == "capitale"
    kinds = {b["id"]: KLIST.index(kind_of(b["name"], b["zone"])) for b in meta["biomes"]}
    tag = view.get("name", "royaume")
    print(f"  [{tag}] {view['W']}x{view['H']} ({view['W'] * view['H'] / 1e6:.2f} Mpx), {view['bpp']:.1f} blocs/px", flush=True)

    # hauteurs de reference : tout l'export (memes seuils dans toutes les vues)
    land = sorted(hgt[i] for i in range(0, w * h, 5) if not (wat[i] != NO_WATER and wat[i] > hgt[i])) or [64]
    q = lambda p: land[min(len(land) - 1, int(p * len(land)))]
    h_lo, h_mid, h_hi, h_snow, h_top = q(0.05), q(0.55), q(0.84), q(0.955), q(0.997)

    # --- grilles au pixel interne. L'eau vient d'un champ signe interpole (profondeur, ou -2 sur terre) : cotes lisses
    # au lieu des marches de 8 blocs de l'export.
    F = array.array("f", (float(wat[k] - hgt[k]) if wat[k] != NO_WATER and wat[k] > hgt[k] else -2.0 for k in range(w * h)))
    Hp = farr(N); depth = farr(N); wet = bytearray(N); kind = bytearray(N)
    bxs = [vx0 + (x + 0.5) * bi for x in range(W)]
    for y in range(H):
        bz = vz0 + (y + 0.5) * bi
        fy = clamp((bz - ez0) / step - 0.5, 0, h - 1.001); iy = int(fy); ty = fy - iy; iy2 = min(h - 1, iy + 1)
        ky = min(h - 1, int(fy + 0.5)) * w
        o = y * W
        for x in range(W):
            fx = clamp((bxs[x] - ex0) / step - 0.5, 0, w - 1.001); ix = int(fx); tx = fx - ix; ix2 = min(w - 1, ix + 1)
            a, b2 = hgt[iy * w + ix], hgt[iy * w + ix2]
            c, d = hgt[iy2 * w + ix], hgt[iy2 * w + ix2]
            hv = (a + (b2 - a) * tx) * (1 - ty) + (c + (d - c) * tx) * ty
            a, b2 = F[iy * w + ix], F[iy * w + ix2]
            c, d = F[iy2 * w + ix], F[iy2 * w + ix2]
            fv = (a + (b2 - a) * tx) * (1 - ty) + (c + (d - c) * tx) * ty
            k = ky + min(w - 1, int(fx + 0.5))
            i = o + x
            Hp[i] = hv
            if fv > 0:
                wet[i] = 1; depth[i] = fv
            kind[i] = kinds.get(bio[k], 0)

    lake = water_bodies(wet, W, H, int(200000 / (bi * bi)))     # petites eaux (moins de ~200 000 blocs²) : lacs, rivieres
    rb = max(S, int(round(14 / bi)))                              # lissage du relief : ~14 blocs dans toutes les vues
    Hs = blur(blur(Hp, W, H, rb), W, H, max(1, rb // 2))
    d_land = chamfer([not v for v in wet], W, H)
    d_sea = chamfer(wet, W, H)
    base = [farr(N), farr(N), farr(N)]
    for i in range(N):
        c = KINDS[KLIST[kind[i]]]
        base[0][i], base[1][i], base[2][i] = c
    base = [blur(ch, W, H, max(S, int(round(16 / bi)))) for ch in base]

    x1b, z1b = vx0 + W * bi, vz0 + H * bi
    n1 = Noise(seed, 700, vx0, vz0, x1b, z1b)
    n2 = Noise(seed + 1, 200, vx0, vz0, x1b, z1b)
    n3 = Noise(seed + 2, 54, vx0, vz0, x1b, z1b)
    lava = Noise(seed + 5, 120, vx0, vz0, x1b, z1b)
    clump = Noise(seed + 9, 270, vx0, vz0, x1b, z1b)
    cv = Canvas(W, H)
    px_out = S                                   # 1 pixel de sortie en pixels internes
    shadow_dx, shadow_dy = 3 * S, 4 * S
    relief = 3.6

    for y in range(H):
        bz = vz0 + (y + 0.5) * bi
        for x in range(W):
            i = y * W + x
            bx = bxs[x]
            nz = n1.at(bx, bz) * 0.55 + n2.at(bx, bz) * 0.3 + n3.at(bx, bz) * 0.15
            if wet[i] and lake[i]:
                col = mix((88, 164, 196), (48, 112, 158), clamp(depth[i] / 10.0))
                if d_land[i] < 1.4 * px_out:
                    col = mix(col, (160, 210, 214), 0.55)
                cv.put(i, col)
                continue
            if wet[i]:
                dlb = d_land[i] * bi                                     # distance a la terre en blocs
                if dlb < 130:
                    col = mix(SHAL, MIDW, (dlb / 130.0) ** 0.8)
                elif dlb < 560:
                    col = mix(MIDW, DEEP, (dlb - 130) / 430.0)
                else:
                    col = mix(DEEP, ABYSS, clamp((dlb - 560) / 1100.0))
                dlp = d_land[i] / px_out                                  # en pixels de sortie
                swell = 0.5 + 0.5 * math.cos(dlp * 2 * math.pi / 10.0 + nz * 5)
                col = mix(col, (176, 218, 228), swell * swell * 0.15 * (1 - clamp(dlp / 36.0)))
                col = mix(col, (8, 20, 46), (nz - 0.5) * 0.3)
                if dlp < 1.3:
                    col = mix(col, FOAM, 0.8)
                elif dlp < 2.6:
                    col = mix(col, FOAM, 0.25)
                xs, ys = x - shadow_dx, y - shadow_dy
                if 0 <= xs < W and 0 <= ys < H and not wet[ys * W + xs]:
                    col = mix(col, (6, 18, 40), 0.33)
                cv.put(i, col)
                continue
            hv, k = Hp[i], KLIST[kind[i]]
            col = (base[0][i], base[1][i], base[2][i])
            if k not in ("neige", "volcan", "desert"):
                col = mix(col, KINDS["roche"], clamp((hv - h_mid) / max(1.0, h_hi - h_mid)) * 0.55)
            if hv >= h_snow and k != "volcan":
                col = mix(col, KINDS["neige"], clamp((hv - h_snow) / 10.0))
            t = nz - 0.5
            col = (col[0] * (1 + t * 0.28) + 9 * t, col[1] * (1 + t * 0.2), col[2] * (1 - t * 0.1))
            if k == "volcan":
                lv = abs(lava.at(bx, bz) - 0.5)
                if lv < 0.03 and hv < h_hi:
                    col = mix(col, (255, 124, 40), (1 - lv / 0.03) * 0.9)
                elif lv < 0.06:
                    col = mix(col, (150, 60, 36), (1 - lv / 0.06) * 0.35)
            if k == "desert":
                dn = math.sin((bx * 0.06 + bz * 0.1) + n2.at(bx, bz) * 9.0)
                col = mix(col, (252, 232, 176) if dn > 0 else (184, 144, 88), abs(dn) ** 3 * 0.22)
            dsp = d_sea[i] / px_out
            if k in CANOPY and hv < h_hi - 2 and dsp > 3.0:                # sol sombre sous les forets
                th = VEG[k][1]
                cl = clump.at(bx, bz)
                if cl > th - 0.04:
                    col = mix(col, CANOPY[k], clamp((cl - th + 0.04) * 10) * 0.7)
            if dsp < 3.0 and hv < h_lo + 12 and k not in ("neige", "volcan"):
                col = mix(col, SAND, 0.85 if dsp < 2.0 else 0.4)
            hl = Hs[i - 1] if x > 0 else hv; hr = Hs[i + 1] if x < W - 1 else hv
            hu = Hs[i - W] if y > 0 else hv; hd = Hs[i + W] if y < H - 1 else hv
            slope = ((hr - hl) + (hd - hu)) / (2 * bi)
            shade = clamp(1.0 - slope * relief, 0.5, 1.45)
            col = (col[0] * shade, col[1] * shade, col[2] * shade)
            if dsp < 0.8:                                                  # trait d'encre, puis lisere clair
                col = mix(col, (40, 54, 50), 0.6)
            elif dsp < 1.8:
                col = mix(col, (252, 244, 206), 0.28)
            cv.put(i, col)

    # ------------------------------------------------ dessins (tailles en pixels de sortie x S)
    rnd = random.Random(seed * 31 + sum(map(ord, view["key"])))
    stamps = []
    cell = 9 * S
    for gy in range(0, H, cell):
        for gx in range(0, W, cell):
            x = gx + rnd.random() * cell; y = gy + rnd.random() * cell
            xi, yi = int(x), int(y)
            if xi >= W or yi >= H:
                continue
            i = yi * W + xi
            if wet[i] or d_sea[i] < 4 * S or Hs[i] < h_hi:
                continue
            stamps.append((y, "mont", x, Hs[i], KLIST[kind[i]], rnd.random()))
    cell = 3 * S
    for gy in range(0, H, cell):
        for gx in range(0, W, cell):
            x = gx + rnd.random() * cell; y = gy + rnd.random() * cell
            xi, yi = int(x), int(y)
            if xi >= W or yi >= H:
                continue
            i = yi * W + xi
            k = KLIST[kind[i]]
            if wet[i] or d_sea[i] < 3.5 * S or k == "desert" or Hs[i] >= h_hi - 2:
                continue
            spacing, thr = VEG.get(k, (8, 0.6))
            if rnd.random() > (3 / spacing) ** 2:
                continue
            if clump.at(vx0 + x * bi, vz0 + y * bi) < thr:
                continue
            stamps.append((y, k, x, Hs[i], k, rnd.random()))

    doms = meta.get("domains", [])
    kingdoms = [d for d in doms if d["type"] == "KINGDOM"]
    to_px = lambda bx, bz: ((bx - vx0) / bi, (bz - vz0) / bi)
    # villes, hub, capitale : leurs dessins entrent dans l'ordre nord -> sud, avec une place nette autour
    clear, towns, sites = [], [], []
    for d in doms:
        if d["type"] not in ("CITY", "HUB"):
            continue
        cx, cz, rx, rz, _ = circle_of(d)
        px, py = to_px(cx, cz)
        sites.append((px, py))
        if -40 * S < px < W + 40 * S and -40 * S < py < H + 40 * S:
            # = CarteTab.duchies : rayon du dessin 0,7 x celui de la zone, borne a 9..26 px (14..30 pour le hub)
            hub = d["type"] == "HUB"
            rad = max((14 if hub else 9) * S, min((30 if hub else 26) * S, max(rx, rz) / bi * 0.7))
            towns.append((py + 0.01, "ville", px, rad, d["type"], rnd.random()))
            clear.append((px, py - rad * 0.2, rad * 1.2))
    cap = None
    for d in kingdoms:
        cx, cz, *_ = circle_of(d)
        cap = to_px(cx, cz)
        if 0 <= cap[0] < W and 0 <= cap[1] < H:
            k = CASTLE_K.get(view["key"], 1.3)
            towns.append((cap[1] + 0.02, "capitale", cap[0], k, "", 0.5))
            clear.append((cap[0], cap[1] - 6 * S * k, 30 * S * k))
        break
    roads = road_paths(cap, sites, seed, S) if cap else []
    road_cells = set()
    cs = 3 * S
    for path in roads:
        for (x, y) in path:
            road_cells.add((int(x // cs), int(y // cs)))
    def near_road(x, y):
        gx, gy = int(x // cs), int(y // cs)
        return any((gx + a, gy + b) in road_cells for a in (-1, 0, 1) for b in (-1, 0, 1))
    stamps = [s for s in stamps if not any((s[2] - cx) ** 2 + (s[0] - cy) ** 2 < rr * rr for cx, cy, rr in clear)
              and (s[1] == "mont" or not near_road(s[2], s[0]))]
    stamps.sort(key=lambda s: s[0])
    towns.sort(key=lambda s: s[0])
    for st in stamps + [("routes",)] + towns:                     # vegetation et sommets, routes, puis villes
        if st[0] == "routes":
            draw_roads(cv, roads, wet, S)
            continue
        (y, what, x, hv, k, r) = st
        if what == "mont":
            draw_peak(cv, x, y, hv, k, r, h_hi, h_snow, h_top, S)
        elif what in ("taiga", "neige"):
            draw_conifer(cv, x, y, r, S, snowy=(what == "neige"))
        elif what == "savane":
            draw_acacia(cv, x, y, r, S)
        elif what == "volcan":
            cv.tri(x - 0.8 * S, y, x + 0.4 * S * (r - 0.5), y - 6.5 * S, x + 0.8 * S, y, (34, 26, 24))
            cv.tri(x, y - 3.5 * S, x + 2.6 * S, y - 5.5 * S, x + 0.4 * S, y - 3.0 * S, (34, 26, 24))
        elif what == "marais":
            draw_crown(cv, x, y, (3.0 + r) * S, (74, 96, 58), r)
        elif what == "roche":
            cv.disc(x + S, y + 0.6 * S, 2.4 * S, (0, 0, 0), 0.25, sy=0.5)
            cv.disc(x, y - S, 2.2 * S, (150, 142, 128), sy=0.7)
        elif what == "ville" and k == "HUB":
            draw_hub(cv, x, y, hv, S)
        elif what == "ville":
            draw_town(cv, x, y, hv, r, S)
        elif what == "capitale":
            draw_castle(cv, x, y, hv, S)
        else:
            green = {"jungle": (44, 112, 48), "foret": (66, 122, 46), "plaine": (84, 134, 50)}.get(what, (70, 120, 48))
            rad = ({"jungle": 4.6, "foret": 3.9, "plaine": 3.5}.get(what, 3.8) + r * 1.6) * S
            draw_crown(cv, x, y, rad, green, r)

    # ------------------------------------------------ domaines, brume, frontieres
    marq = [d for d in doms if d["type"] == "GRAND_TERRITORY"]
    mcirc = [circle_of(d) for d in marq]
    kcirc = [circle_of(d) for d in kingdoms]
    mzoom = zoom and not capital                                  # zoom sur un Marquisat
    focus = circle_of(next(d for d in marq if d["id"] == view["key"])) if mzoom else None
    duchies = [d for d in doms if d["type"] == "TERRITORY" and (not mzoom or inside(focus, *circle_of(d)[:2]))]
    region = bytearray(N)        # 0 net, 1 assombri leger, 2 tres sombre
    for y in range(H):
        bz = vz0 + (y + 0.5) * bi
        o = y * W
        for x in range(W):
            bx = bxs[x]
            if capital:
                if not any(inside(c, bx, bz) for c in kcirc):
                    region[o + x] = 2
            elif zoom:
                if not inside(focus, bx, bz):
                    region[o + x] = 2 if not any(inside(c, bx, bz) for c in kcirc) else 1
            elif not any(inside(c, bx, bz) for c in mcirc):
                region[o + x] = 1 if any(inside(c, bx, bz) for c in kcirc) else 2
    soft = blur(array.array("f", list(region)), W, H, 6 * S)
    fog_a = Noise(seed + 20, 1000, vx0, vz0, x1b, z1b)
    fog_b = Noise(seed + 21, 420, vx0, vz0, x1b, z1b)
    fog_c = Noise(seed + 22, 180, vx0, vz0, x1b, z1b)
    fog = farr(N)
    edge_m = 70 * S
    for y in range(H):
        bz = vz0 + (y + 0.5) * bi
        for x in range(W):
            i = y * W + x
            e = min(x, y, W - 1 - x, H - 1 - y)
            fm = clamp(soft[i] - 1) * 0.45 if zoom else clamp(soft[i] - 1) * 0.9 + clamp(1 - e / edge_m) * 0.55
            if fm <= 0:
                continue
            bx = bxs[x]
            f = fog_a.at(bx, bz) * 0.5 + fog_b.at(bx, bz) * 0.32 + fog_c.at(bx, bz) * 0.18
            fog[i] = clamp((f - 0.52) * 3.0) * fm
    fog = blur(fog, W, H, 2 * S)
    sdx, sdy = 5 * S, 7 * S
    dim1 = 0.36 if zoom else 0.16
    for y in range(H):
        for x in range(W):
            i = y * W + x
            s = soft[i]
            r, g, b = cv.r[i], cv.g[i], cv.b[i]
            if s > 0.01:
                lum = r * 0.3 + g * 0.59 + b * 0.11
                desat = clamp(s * (0.45 if zoom else 0.3))
                dark = 1 - clamp(s * dim1) - clamp(s - 1) * 0.40
                r, g, b = (r + (lum - r) * desat) * dark, (g + (lum - g) * desat) * dark, (b + (lum - b) * desat) * dark + 4 * s
            j = (y - sdy) * W + (x - sdx)
            sh = fog[j] if y >= sdy and x >= sdx else 0.0
            if sh > fog[i]:
                k2 = (sh - fog[i]) * 0.35
                r, g, b = r * (1 - k2), g * (1 - k2), b * (1 - k2 * 0.7)
            ca = fog[i]
            if ca > 0.003:
                cc = mix((126, 146, 180), (240, 244, 250), clamp(ca * 1.6))
                r, g, b = r + (cc[0] - r) * ca * 0.9, g + (cc[1] - g) * ca * 0.9, b + (cc[2] - b) * ca * 0.9
            cv.r[i], cv.g[i], cv.b[i] = r, g, b

    CREAM, SHADOW, GOLDL = (250, 232, 176), (16, 12, 8), (255, 214, 120)

    def dashed(c, dash, gap, col, width=1.0):
        cx, cz, rx, rz, cyl = c
        pcx, pcy = to_px(cx, cz)
        rpx = rx / bi
        n = int(2 * math.pi * rpx)
        for s in range(n):
            if s % (dash + gap) >= dash:
                continue
            a = s / rpx
            x, y = pcx + math.cos(a) * rpx, pcy + math.sin(a) * rpx
            cv.disc(x + 0.7 * S, y + 0.8 * S, (width + 0.3) * S, SHADOW, 0.4)
            cv.disc(x, y, width * S, col, 0.92)

    if mzoom:
        # Marquisat choisi : lisere d'or continu et lueur ; Duches : pointilles fins ; autres Marquisats : pointilles
        cx, cz, rx, rz, cyl = focus
        pcx, pcy = to_px(cx, cz)
        rpx = rx / bi
        n = int(2 * math.pi * rpx * 1.2)
        for s in range(0, n, 2):
            a = s / (rpx * 1.2)
            cv.disc(pcx + math.cos(a) * rpx, pcy + math.sin(a) * rpx, 5 * S, GOLDL, 0.05)
        for s in range(n):
            a = s / (rpx * 1.2)
            x, y = pcx + math.cos(a) * rpx, pcy + math.sin(a) * rpx
            cv.disc(x + 0.8 * S, y + 0.9 * S, 1.6 * S, SHADOW, 0.35)
            cv.disc(x, y, 1.3 * S, GOLDL, 0.95)
        for c in mcirc:
            if c != focus:
                dashed(c, 6 * S, 6 * S, CREAM)
        for d in duchies:
            dashed(circle_of(d), 4 * S, 4 * S, (244, 240, 226), width=0.85)
    else:
        for c in mcirc:
            dashed(c, 6 * S, 6 * S, CREAM)
        if capital:
            for d in duchies:
                dashed(circle_of(d), 4 * S, 4 * S, (244, 240, 226), width=0.85)

    draw_compass(cv, W - 46 * S, H - 50 * S, 26 * S)                      # rose des vents (en bas a droite)

    # finition : contraste, chaleur, vignettage
    cx, cy = W / 2, H / 2
    for y in range(H):
        for x in range(W):
            i = y * W + x
            r, g, b = cv.r[i], cv.g[i], cv.b[i]
            r, g, b = (r - 128) * 1.1 + 133, (g - 128) * 1.07 + 128, (b - 128) * 1.04 + 125
            dx, dy = (x - cx) / cx, (y - cy) / cy
            v = 1 - 0.26 * clamp((dx * dx + dy * dy) * 0.55 - 0.12)
            e = min(x, y, W - 1 - x, H - 1 - y)
            v *= 1 - 0.5 * clamp(1 - e / (20.0 * S)) ** 2
            cv.r[i], cv.g[i], cv.b[i] = r * v, g * v, b * v

    if markers and not zoom:
        for c in mcirc:
            px, py = to_px(c[0], c[1])
            cv.disc(px, py, 7 * S, (40, 28, 10), 0.8)
            cv.disc(px, py, 5 * S, (242, 196, 94))

    out = cv.downsample(S)
    out.sharpen(0.65)
    out.png(out_path)
    print(f"  [{tag}] -> {out_path}", flush=True)
    return out_path


# ---------------------------------------------------------------- dessins

def draw_crown(cv, x, y, rad, green, r):
    """Houppier de feuillu : ombre au sol, contour sombre, masse, reflets (lumiere du nord-ouest)."""
    g = mix(green, (0, 0, 0), r * 0.14)
    g = mix(g, (196, 200, 90), (r - 0.5) * 0.18 if r > 0.5 else 0)
    cy = y - rad * 0.6
    cv.disc(x + rad * 0.55, y + rad * 0.15, rad * 0.95, (6, 18, 6), 0.32, sy=0.5)
    cv.disc(x + rad * 0.1, cy + rad * 0.14, rad * 1.12, mix(g, (8, 20, 10), 0.7), 0.75)
    cv.disc(x, cy, rad, g)
    cv.disc(x - rad * 0.22, cy - rad * 0.22, rad * 0.62, mix(g, (190, 226, 120), 0.3))
    cv.disc(x - rad * 0.38, cy - rad * 0.42, rad * 0.24, mix(g, (236, 248, 170), 0.5))


def draw_conifer(cv, x, y, r, S, snowy=False):
    s = (3.4 + r * 1.6) * S
    dark, lit = (32, 66, 52), (68, 116, 84)
    cv.disc(x + s * 0.6, y + 0.2 * s, s * 0.7, (0, 0, 0), 0.28, sy=0.4)
    for t in range(3):
        yy = y - t * s * 0.62
        ww = s * (0.95 - t * 0.22)
        top = yy - s * 1.15
        cv.tri(x - ww, yy, x, top, x, yy, lit)
        cv.tri(x, yy, x, top, x + ww, yy, dark)
        if snowy:
            cv.tri(x - ww * 0.55, yy - s * 0.5, x, top, x + ww * 0.25, yy - s * 0.55, (240, 246, 250))


def draw_acacia(cv, x, y, r, S):
    cv.disc(x + 2 * S, y + S, 4 * S, (0, 0, 0), 0.2, sy=0.4)
    cv.tri(x - 0.6 * S, y, x + 0.4 * S, y - 5 * S, x + 0.6 * S, y, (90, 66, 40))
    cv.disc(x + 0.4 * S, y - 5.5 * S, (5.0 + r) * S, (96, 120, 48), sy=0.42)
    cv.disc(x - 0.6 * S, y - 6.3 * S, 3.4 * S, (128, 152, 66), sy=0.38)


def draw_peak(cv, x, y, hv, k, r, h_hi, h_snow, h_top, S):
    """Sommet : face eclairee a gauche, face d'ombre a droite, contrefort, arete, neige dentelee."""
    t = clamp((hv - h_hi) / max(1.0, h_top - h_hi))
    size = (9 + 20 * t + r * 4) * S
    hgt = size * (1.05 + 0.25 * r)
    ax = x + (r - 0.5) * size * 0.35
    ay = y - hgt
    mid = x + size * (0.05 + 0.2 * r)
    if k == "volcan":
        lit, dark = (94, 82, 78), (42, 34, 34)
    elif k == "desert":
        lit, dark = (216, 152, 98), (146, 88, 58)
    else:
        lit, dark = (176, 164, 146), (88, 84, 94)
    cv.disc(x + size * 0.45, y + S, size * 0.95, (0, 0, 0), 0.22, sy=0.32)
    cv.tri(x - size, y, ax, ay, mid, y, lit)
    cv.tri(mid - 0.5, y, ax, ay, x + size, y, dark)
    bx = x - size * 0.55
    cv.tri(bx - size * 0.5, y, bx, y - hgt * 0.55, bx + size * 0.2, y, mix(lit, (255, 250, 236), 0.1))
    cv.tri(bx + size * 0.2 - 0.5, y, bx, y - hgt * 0.55, bx + size * 0.45, y, dark)
    cv.line(ax, ay, mid, y, 0.8 * S, mix(dark, (0, 0, 0), 0.35), 0.8)
    if k == "volcan":
        if r > 0.55:
            cv.disc(ax, ay + 1.5 * S, 2.2 * S, (255, 110, 40), 0.9)
            cv.disc(ax, ay + 1.5 * S, 4.5 * S, (255, 90, 30), 0.25)
        return
    if hv >= h_snow - 6 or k == "neige":
        sf = 0.36 + 0.2 * clamp((hv - h_snow) / 20.0)
        sy0 = ay + hgt * sf
        lx = ax + (x - size - ax) * sf
        rx = ax + (x + size - ax) * sf
        mx = ax + (mid - ax) * sf
        cv.tri(lx, sy0, ax, ay, mx, sy0 + 1.5 * S, (248, 250, 253))
        cv.tri(mx, sy0 + 1.5 * S, ax, ay, rx, sy0, (190, 202, 224))
        cv.tri(lx + (mx - lx) * 0.3, sy0 - 0.5, lx + (mx - lx) * 0.5, sy0 + 2.5 * S, lx + (mx - lx) * 0.7, sy0 - 0.5, (248, 250, 253))


def draw_house(cv, x, y, s, roof):
    """Maison : mur creme ombre a droite, toit en pignon, porte."""
    cv.disc(x + s * 0.6, y + s * 0.15, s * 0.9, (0, 0, 0), 0.25, sy=0.4)
    cv.rect(x - s * 0.7, y - s * 0.75, x + s * 0.7, y, (232, 218, 188))
    cv.rect(x + s * 0.15, y - s * 0.75, x + s * 0.7, y, (176, 160, 136))
    cv.tri(x - s * 0.9, y - s * 0.7, x, y - s * 1.55, x + s * 0.05, y - s * 0.7, mix(roof, (255, 240, 220), 0.15))
    cv.tri(x - 0.2, y - s * 0.7, x, y - s * 1.55, x + s * 0.9, y - s * 0.7, mix(roof, (0, 0, 0), 0.25))
    cv.rect(x - s * 0.25, y - s * 0.35, x + s * 0.0, y, (70, 50, 36))


def draw_town(cv, x, y, rad, r, S, hub=False):
    """Ville : place dallee, enceinte basse, maisons serrees aux toits rouges ou bleus, une tour."""
    rnd = random.Random(int(x * 7 + y * 13))
    cy = y - rad * 0.2
    cv.disc(x, cy, rad * 1.05, (60, 48, 36), 0.35, sy=0.7)
    cv.disc(x, cy, rad, (196, 182, 150), 0.9, sy=0.7)
    for a in range(0, 360, 5):
        ar = math.radians(a)
        cv.disc(x + math.cos(ar) * rad, cy + math.sin(ar) * rad * 0.7, 1.1 * S, (120, 108, 92), 0.9)
    roofs = [(184, 64, 48), (168, 78, 52), (70, 96, 150)] if not hub else [(98, 70, 150), (150, 120, 60)]
    n = max(4, int((rad / S) ** 1.4 / 2.2))
    pts = []
    for _ in range(n):
        a = rnd.random() * 2 * math.pi
        d = math.sqrt(rnd.random()) * rad * 0.8
        pts.append((cy + math.sin(a) * d * 0.7, x + math.cos(a) * d))
    pts.sort()
    tx, ty = x, cy
    s = 3.2 * S
    tower_drawn = False
    for (py, px) in pts:
        if not tower_drawn and py > ty:
            draw_tower(cv, tx, ty, s, hub)
            tower_drawn = True
        draw_house(cv, px, py, (2.4 + rnd.random()) * S, rnd.choice(roofs))
    if not tower_drawn:
        draw_tower(cv, tx, ty, s, hub)


def road_paths(cap, sites, seed, S):
    """Routes de la capitale vers chaque ville et le hub : polylignes (px internes) qui ondulent un peu."""
    out = []
    for n, (tx, ty) in enumerate(sites):
        rnd = random.Random(seed * 101 + n)
        dx, dy = tx - cap[0], ty - cap[1]
        ln = math.hypot(dx, dy)
        if ln < 1:
            continue
        nx, ny = -dy / ln, dx / ln
        bend = (rnd.random() - 0.5) * 0.24 * ln
        ph = rnd.random() * 6.28
        steps = max(2, int(ln / S))
        pts = []
        for j in range(steps + 1):
            t = j / steps
            off = math.sin(t * math.pi) * bend + math.sin(t * math.pi * 5 + ph) * 0.012 * ln * math.sin(t * math.pi)
            pts.append((cap[0] + dx * t + nx * off, cap[1] + dy * t + ny * off))
        out.append(pts)
    return out


def draw_roads(cv, roads, wet, S):
    """Chemin de terre borde de sombre sur la terre ; sur l'eau, pointilles clairs (route de bac)."""
    W, H = cv.W, cv.H
    def land(x, y):
        xi, yi = int(x), int(y)
        return 0 <= xi < W and 0 <= yi < H and not wet[yi * W + xi]
    for path in roads:
        for (x, y) in path:
            if land(x, y):
                cv.disc(x + 0.5 * S, y + 0.6 * S, 1.5 * S, (20, 14, 8), 0.25)
                cv.disc(x, y, 1.35 * S, (96, 74, 46), 0.9)
    for path in roads:
        for j, (x, y) in enumerate(path):
            if land(x, y):
                cv.disc(x, y, 0.8 * S, (232, 210, 160))
            elif 0 <= x < W and 0 <= y < H and (j // 4) % 2 == 0:
                cv.disc(x, y, 0.55 * S, (236, 244, 246), 0.75)


def draw_hub(cv, x, y, rad, S):
    """Hub : grande place de pierre ronde, anneau de runes bleu, portail en arche au halo violet, faisceau de lumiere."""
    cy = y - rad * 0.15
    for k in range(6):                                                            # halo bleu au sol
        cv.disc(x, cy, rad * (2.1 - k * 0.15), (120, 220, 255), 0.07, sy=0.62)
    cv.disc(x + rad * 0.18, cy + rad * 0.14, rad * 1.1, (0, 0, 0), 0.32, sy=0.62)
    cv.disc(x, cy, rad * 1.06, (110, 104, 96), sy=0.62)
    cv.disc(x, cy, rad, (222, 216, 200), sy=0.62)
    for a in range(0, 360, 10):
        ar = math.radians(a)
        cv.disc(x + math.cos(ar) * rad * 0.82, cy + math.sin(ar) * rad * 0.82 * 0.62, 0.55 * S, (160, 150, 134), 0.9)
    cv.disc(x, cy, rad * 0.6, (90, 170, 240), 0.55, sy=0.62)
    cv.disc(x, cy, rad * 0.5, (226, 220, 206), sy=0.62)
    ph, aw, pw = rad * 1.25, rad * 0.4, max(0.9 * S, rad * 0.1)
    cv.disc(x, cy - ph * 0.5, rad * 0.75, (170, 120, 255), 0.18, sy=1.4)          # halo
    cv.disc(x, cy - ph * 0.55, aw * 0.85, (150, 104, 250), 0.95, sy=1.5)          # voile du portail
    cv.disc(x - aw * 0.15, cy - ph * 0.62, aw * 0.45, (214, 236, 255), 0.8, sy=1.5)
    for side, col in ((-1, (238, 232, 216)), (1, (176, 168, 154))):              # piliers
        px = x + side * aw
        cv.rect(px - pw, cy - ph, px + pw, cy, col)
    for a in range(0, 181, 6):                                                    # arche
        ar = math.radians(180 + a)
        cv.disc(x + math.cos(ar) * aw, cy - ph + math.sin(ar) * aw * 0.7, pw * 1.05, (238, 232, 216) if a < 90 else (200, 192, 178))
    cv.disc(x, cy - ph - aw * 0.7, pw * 1.2, (120, 220, 255))                     # pierre de cle
    cv.rect(x - pw * 0.5, cy - ph - aw * 0.7 - rad * 1.6, x + pw * 0.5, cy - ph - aw * 0.7, (190, 232, 255), 0.4)
    cv.disc(x, cy - ph - aw * 0.7 - rad * 1.6, pw * 2.2, (200, 240, 255), 0.35)


def draw_tower(cv, tx, ty, s, hub):
    cv.disc(tx + s * 0.8, ty + s * 0.2, s * 1.0, (0, 0, 0), 0.25, sy=0.4)
    cv.rect(tx - s * 0.6, ty - s * 3.0, tx + s * 0.6, ty, (222, 212, 188))
    cv.rect(tx + s * 0.1, ty - s * 3.0, tx + s * 0.6, ty, (168, 156, 134))
    roof = (150, 50, 40) if not hub else (110, 80, 170)
    cv.tri(tx - s * 0.85, ty - s * 2.9, tx, ty - s * 4.4, tx + s * 0.05, ty - s * 2.9, mix(roof, (255, 240, 220), 0.15))
    cv.tri(tx - 0.2, ty - s * 2.9, tx, ty - s * 4.4, tx + s * 0.85, ty - s * 2.9, mix(roof, (0, 0, 0), 0.25))


def draw_castle(cv, x, y, k, S):
    """Capitale : chateau blanc aux toits bleus, donjon, quatre tours, banniere d'or ; sur une colline."""
    s = 4.2 * S * k
    cv.disc(x + s * 1.2, y + s * 0.8, s * 6.2, (0, 0, 0), 0.30, sy=0.42)
    cv.disc(x, y + s * 0.3, s * 6.0, (118, 136, 72), 1.0, sy=0.45)
    cv.disc(x - s * 1.2, y - s * 0.2, s * 4.2, (150, 168, 92), 0.6, sy=0.38)
    wall, shade, roof, roofd = (238, 232, 216), (176, 168, 154), (62, 104, 176), (40, 70, 128)

    def tower(tx, ty, w, h, lit=True):
        cv.rect(tx - w, ty - h, tx + w, ty, wall if lit else shade)
        cv.rect(tx + w * 0.25, ty - h, tx + w, ty, shade)
        cv.tri(tx - w * 1.3, ty - h + 0.2, tx, ty - h - w * 2.6, tx + w * 0.05, ty - h + 0.2, roof)
        cv.tri(tx - 0.3, ty - h + 0.2, tx, ty - h - w * 2.6, tx + w * 1.3, ty - h + 0.2, roofd)
        cv.rect(tx - w * 0.2, ty - h * 0.65, tx + w * 0.2, ty - h * 0.5, (40, 32, 30))

    tower(x - s * 2.3, y - s * 1.6, s * 0.75, s * 3.6)                       # tours arriere
    tower(x + s * 2.3, y - s * 1.6, s * 0.75, s * 3.6, lit=False)
    tower(x, y - s * 2.0, s * 1.3, s * 5.2)                                  # donjon
    cv.rect(x - s * 4.2, y - s * 2.0, x + s * 4.2, y, wall)                  # courtine devant
    cv.rect(x + s * 1.2, y - s * 2.0, x + s * 4.2, y, shade)
    for c in range(-4, 5):
        cv.rect(x + c * s * 0.95 - s * 0.3, y - s * 2.5, x + c * s * 0.95 + s * 0.3, y - s * 1.95, wall if c < 2 else shade)
    cv.rect(x - s * 0.7, y - s * 1.3, x + s * 0.7, y, (70, 52, 40))          # porte
    cv.disc(x, y - s * 1.3, s * 0.7, (70, 52, 40))
    tower(x - s * 4.2, y + s * 0.1, s * 0.85, s * 3.4)                       # tours avant
    tower(x + s * 4.2, y + s * 0.1, s * 0.85, s * 3.4, lit=False)
    fx, fy = x, y - s * 2.0 - s * 5.2 - s * 1.3 * 2.6                       # banniere au sommet du donjon
    cv.rect(fx - 0.35 * S, fy - s * 2.2, fx + 0.35 * S, fy + s * 0.2, (60, 50, 40))
    cv.tri(fx + 0.3 * S, fy - s * 2.2, fx + s * 2.0, fy - s * 1.75, fx + 0.3 * S, fy - s * 1.3, (242, 196, 70))


def draw_compass(cv, x, y, r):
    """Rose des vents : cercle fin, huit branches (nord d'or), « N »."""
    S = r / 26
    for a in range(0, 360, 2):
        ar = math.radians(a)
        cv.disc(x + math.cos(ar) * r * 0.82, y + math.sin(ar) * r * 0.82, 0.7 * S, (250, 236, 196), 0.6)
    cv.disc(x + 2 * S, y + 2 * S, r * 0.5, (0, 0, 0), 0.25)
    for k in range(8):
        a = math.radians(k * 45 - 90)
        ln = r * (1.0 if k % 2 == 0 else 0.55)
        wd = r * (0.18 if k % 2 == 0 else 0.12)
        tx, ty = x + math.cos(a) * ln, y + math.sin(a) * ln
        lx, ly = x + math.cos(a - math.pi / 2) * wd, y + math.sin(a - math.pi / 2) * wd
        rx, ry = x + math.cos(a + math.pi / 2) * wd, y + math.sin(a + math.pi / 2) * wd
        north = k == 0
        cv.tri(x, y, lx, ly, tx, ty, (250, 214, 110) if north else (238, 230, 210))
        cv.tri(x, y, tx, ty, rx, ry, (196, 140, 50) if north else (150, 144, 132))
    cv.disc(x, y, 2.2 * S, (60, 46, 24))
    nx, ny, hgt = x, y - r * 1.32, 7 * S
    for (ax, ay, bx, by) in ((nx - 2.6 * S, ny + hgt / 2, nx - 2.6 * S, ny - hgt / 2),
                             (nx + 2.6 * S, ny + hgt / 2, nx + 2.6 * S, ny - hgt / 2),
                             (nx - 2.6 * S, ny - hgt / 2, nx + 2.6 * S, ny + hgt / 2)):
        cv.line(ax + S, ay + S, bx + S, by + S, 1.6 * S, (0, 0, 0), 0.6)
        cv.line(ax, ay, bx, by, 1.5 * S, (250, 236, 196))


# ---------------------------------------------------------------- principal

def atlas_total():
    import zipfile
    tot = 0
    for p in glob.glob(os.path.join(ROOT, "src/main/resources/Common/UI/**/*.png"), recursive=True):
        with open(p, "rb") as f:
            hd = f.read(24)
        tot += struct.unpack(">II", hd[16:24])[0] * struct.unpack(">II", hd[16:24])[1]
    zs = glob.glob(os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest/Assets.zip"))
    if zs:
        with zipfile.ZipFile(zs[0]) as z:
            for n in z.namelist():
                if n.startswith("Common/UI/") and n.endswith(".png"):
                    hd = z.open(n).read(24)
                    tot += struct.unpack(">II", hd[16:24])[0] * struct.unpack(">II", hd[16:24])[1]
    return tot


def main():
    args = dict(a[2:].split("=", 1) if "=" in a else (a[2:], "1") for a in sys.argv[1:] if a.startswith("--"))
    src = args.get("export") or find_export()
    W, Z = int(args.get("largeur", 1344)), int(args.get("zoom", 640))
    seed = int(args.get("graine", 7))
    meta, w, h, step, x0, z0, *_ = load(src)
    print(f"Export : {src} ({w}x{h} echantillons, pas {step})")
    allv = views(meta, w, h, step, x0, z0, W, Z)
    vs = allv
    if "seul" in args:
        vs = [v for v in allv if v["key"] == args["seul"]]
    jobs = []
    if "apercu" in args:
        jobs += [(src, v, seed, True, os.path.join(args["apercu"], v["file"])) for v in vs]
    if "installer" in args:
        jobs += [(src, v, seed, False, os.path.join(TEX, v["file"])) for v in vs]
    if not jobs:
        sys.exit("--apercu=<dossier> ou --installer")
    with Pool(min(len(jobs), max(1, (os.cpu_count() or 2) - 2))) as pool:
        pool.map(paint, jobs)
    if "installer" in args:
        for old in glob.glob(os.path.join(TEX, "Zoom*.png")):                  # zooms de Marquisats disparus
            if os.path.basename(old) not in {v["file"] for v in allv}:
                os.remove(old)
        write_meta(meta, allv)
        print(f"Atlas des images d'interface : {atlas_total() / 1e6:.2f} Mpx (limite ~67)")


def write_meta(meta, vs):
    """Cadres pour le jeu (CarteTab) : bloc (x, z) -> pixel ((x - x0) / bpp, (z - z0) / bpp) de chaque image."""
    main = vs[0]
    info = {"world": meta.get("world", "default"),
            "image": "CarteMonde/" + main["file"], "width": main["W"], "height": main["H"],
            "x0": main["x0"], "z0": main["z0"], "blocksPerPixel": main["bpp"],
            "zooms": [{"id": v["key"], "image": "CarteMonde/" + v["file"], "slot": k, "width": v["W"], "height": v["H"],
                       "x0": v["x0"], "z0": v["z0"], "blocksPerPixel": v["bpp"]} for k, v in enumerate(vs[1:])]}
    os.makedirs(os.path.dirname(META), exist_ok=True)
    json.dump(info, open(META, "w", encoding="utf-8"), indent=2)
    print(f"Cadres : {META}")


if __name__ == "__main__":
    main()
