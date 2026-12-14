"""Kit d'assemblage de modeles de blocs a partir des modeles du jeu (2026-12-09).

Decision de l'utilisateur : « n'hesite pas a utiliser des elements, objets, items du jeu vanilla », et se baser sur la
construction de l'etabli d'armure du jeu (Blocks/Benches/Armor.blockymodel) :
  - peu de boites (37), assemblees en arbre (positions relatives au parent, pivots, rotations naturelles) ;
  - texture peinte a la main, UV par face ; petits objets a 2 px par unite (stretch 0.5) ;
  - ombrage « standard » (lumiere du moteur), pas d'ombre peinte d'avance.

Ce kit :
  - charge un modele du jeu et sa texture (Assets.zip) ;
  - l'ajoute a un assemblage : position, rotation, echelle (positions, decalages et stretch multiplies) ;
  - fusionne toutes les textures dans un seul atlas (un bloc n'a qu'une texture) et decale les UV ;
  - ajoute des boites peintes (image par face) ;
  - fait un rendu de controle fidele (decalage, stretch negatif, miroir et angle des UV).
"""
import copy
import json
import math
import os
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
sys.path.insert(0, os.path.join(HERE, "..", "minerai"))
import png  # noqa: E402
from vanilla_assets import vanilla  # noqa: E402

ASSETS = os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest/Assets.zip")
_zip = None
ID_Q = {"x": 0.0, "y": 0.0, "z": 0.0, "w": 1.0}


def zf():
    global _zip
    if _zip is None:
        _zip = zipfile.ZipFile(ASSETS)
    return _zip


def model(path):
    return json.loads(zf().read("Common/" + path))


def exists(path):
    return ("Common/" + path) in set(zf().namelist())


_TEX = {}


def texture(path):
    """Texture du jeu (lignes RGBA) ; le meme chemin rend le meme objet, partage dans l'atlas."""
    if path not in _TEX:
        _TEX[path] = _texture(path)
    return _TEX[path]


def _texture(path):
    return [[list(p) for p in r] for r in vanilla("Common/" + path)[2]]


# ---------------------------------------------------------------------------------------------------------------------
# Quaternions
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


def yrot(deg):
    return q_axis((0, 1, 0), deg)


def vec(v):
    return {"x": round(v[0], 4), "y": round(v[1], 4), "z": round(v[2], 4)}


def rq(q):
    return {k: round(q[k], 6) for k in "xyzw"}


# ---------------------------------------------------------------------------------------------------------------------
class Assembly:
    """Un modele de bloc en construction : noeuds racine + images de l'atlas."""

    def __init__(self, atlas_w=256):
        self.roots, self.images, self.ids, self.atlas_w = [], [], 0, atlas_w

    def nid(self):
        self.ids += 1
        return str(self.ids)

    def _image(self, img):
        """Reserve une place dans l'atlas (placement final a l'ecriture) : rend l'indice de l'image."""
        for i, im in enumerate(self.images):
            if im is img:
                return i
        self.images.append(img)
        return len(self.images) - 1

    # -- modeles du jeu -------------------------------------------------------------------------------------------------
    def add_model(self, mdl, tex, pos=(0, 0, 0), q=ID_Q, scale=1.0, drop=(), keep=None, prefix="", anchor=False):
        """Ajoute un modele du jeu (json) avec sa texture (lignes RGBA). drop : noms de noeuds a retirer (avec leurs
        enfants) ; keep : si donne, seuls ces noeuds racine (et leurs enfants) sont gardes."""
        k = self._image(tex)
        nodes = copy.deepcopy(mdl["nodes"])

        def fix(n):
            n["id"] = self.nid()
            n["name"] = prefix + n["name"]
            n["_tex"] = k
            n["position"] = vec([n["position"][a] * scale for a in "xyz"])
            s = n["shape"]
            s["offset"] = vec([s["offset"][a] * scale for a in "xyz"])
            s["stretch"] = {a: round(s["stretch"][a] * scale, 6) for a in "xyz"}
            n["children"] = [fix(c) for c in n.get("children", []) if c["name"] not in drop and not outside(c)]
            return n

        tw, th = len(tex[0]), len(tex)

        def outside(n):
            """Face dont la zone de texture sort de l'image (le modele du jeu y lit hors de sa texture) : signalee ; un
            quad surtout dehors est retire (dans l'atlas, il prendrait la texture voisine)."""
            sh = n["shape"]
            if sh["type"] not in ("box", "quad"):
                return False
            size = sh["settings"]["size"]
            for f, e in sh.get("textureLayout", {}).items():
                if sh["type"] == "quad":
                    w, h = size.get("x", 0), size.get("y", 0)
                else:
                    w, h = size[FACE_DIMS[f][0]], size[FACE_DIMS[f][1]]
                if not w or not h:
                    continue
                x0, y0, rw, rh = uv_rect(e, w, h)
                ix = max(0, min(x0 + rw, tw) - max(x0, 0))
                iy = max(0, min(y0 + rh, th) - max(y0, 0))
                if ix * iy < rw * rh:
                    gone = sh["type"] == "quad" and ix * iy < rw * rh / 2.0
                    print("  [kit] %s%s %s : texture hors image (%d,%d %dx%d sur %dx%d)%s"
                          % (prefix, n["name"], f, x0, y0, rw, rh, tw, th, " -> quad retire" if gone else ""))
                    if gone:
                        return True
            return False

        def find(ns, names):
            out = []
            for n in ns:
                if n["name"] in names:
                    out.append(n)
                else:
                    out += find(n.get("children", []), names)
            return out

        if keep:
            nodes = find(nodes, keep)
        nodes = [fix(n) for n in nodes if n["name"] not in drop and not outside(n)]
        g = self.group(prefix + "Groupe", pos, nodes, q)
        if anchor:                                  # pos = centre du dessous de la boite englobante (objet pose)
            quads = []
            collect(dict(g, position=vec((0, 0, 0))), (0, 0, 0), ID_Q, quads)
            if not quads:
                raise ValueError("modele sans geometrie : %s" % prefix)
            xs = [v[0] for vs, _, _, _ in quads for v in vs]
            ys = [v[1] for vs, _, _, _ in quads for v in vs]
            zs = [v[2] for vs, _, _, _ in quads for v in vs]
            g["position"] = vec((pos[0] - (min(xs) + max(xs)) / 2.0, pos[1] - min(ys), pos[2] - (min(zs) + max(zs)) / 2.0))
        self.roots.append(g)
        return g

    # -- noeuds faits ici -----------------------------------------------------------------------------------------------
    def group(self, name, pos, children, q=ID_Q):
        return {"id": self.nid(), "name": name, "position": vec(pos), "orientation": rq(q),
                "shape": {"type": "none", "offset": vec((0, 0, 0)), "stretch": {"x": 1, "y": 1, "z": 1}, "settings": {},
                          "textureLayout": {}, "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "standard"},
                "children": list(children)}

    def box(self, name, pos, size, faces, q=ID_Q, density=2, children=(), lit=False, double=False):
        """Boite peinte : size en unites du modele ; la texture a « density » pixels par unite (2 = comme les petits objets
        de l'etabli d'armure). faces : fonction (face, w, h) -> image RGBA de w x h pixels."""
        px = [max(1, int(round(s * density))) for s in size]
        dims = {"front": (px[0], px[1]), "back": (px[0], px[1]), "left": (px[2], px[1]), "right": (px[2], px[1]),
                "top": (px[0], px[2]), "bottom": (px[0], px[2])}
        layout = {f: {"_img": self._image(faces(f, w, h)), "mirror": {"x": False, "y": False}, "angle": 0} for f, (w, h) in dims.items()}
        return {"id": self.nid(), "name": name, "position": vec(pos), "orientation": rq(q),
                "shape": {"type": "box", "offset": vec((0, 0, 0)),
                          "stretch": {a: round(size[i] / float(px[i]), 6) for i, a in enumerate("xyz")},
                          "settings": {"size": {"x": px[0], "y": px[1], "z": px[2]}}, "textureLayout": layout, "unwrapMode": "custom",
                          "visible": True, "doubleSided": double, "shadingMode": "fullbright" if lit else "standard"},
                "children": list(children)}

    # -- ecriture -------------------------------------------------------------------------------------------------------
    def pack(self):
        order = sorted(range(len(self.images)), key=lambda i: (-len(self.images[i]), -len(self.images[i][0])))
        x = y = row = 0
        pos = {}
        W = self.atlas_w
        for i in order:
            img = self.images[i]
            h, w = len(img), len(img[0])
            if w > W:
                raise ValueError("image trop large pour l'atlas : %d" % w)
            if x + w > W:
                x, y, row = 0, y + row, 0
            pos[i] = (x, y)
            x += w
            row = max(row, h)
        H = max(32, (y + row + 31) // 32 * 32)
        tex = [[[0, 0, 0, 0] for _ in range(W)] for _ in range(H)]
        for i, (x0, y0) in pos.items():
            for yy, r in enumerate(self.images[i]):
                for xx, c in enumerate(r):
                    tex[y0 + yy][x0 + xx] = list(c)
        return pos, W, H, tex

    def finalize(self):
        """Arbre definitif (UV decales dans l'atlas) et texture."""
        pos, W, H, tex = self.pack()

        def fix(n):
            n = dict(n)
            s = dict(n["shape"])
            lay = {}
            for f, e in s.get("textureLayout", {}).items():
                e = dict(e)
                if "_img" in e:
                    p = pos[e.pop("_img")]
                    e["offset"] = {"x": p[0], "y": p[1]}
                elif "_tex" in n:
                    p = pos[n["_tex"]]
                    e["offset"] = {"x": e["offset"]["x"] + p[0], "y": e["offset"]["y"] + p[1]}
                lay[f] = e
            s["textureLayout"] = lay
            n["shape"] = s
            n.pop("_tex", None)
            n["children"] = [fix(c) for c in n.get("children", [])]
            return n

        root = self.group("Etabli", (0, 0, 0), [fix(r) for r in self.roots])
        return root, W, H, tex


# ---------------------------------------------------------------------------------------------------------------------
# Rendu de controle
FACE_VERTS = {
    "front": lambda hx, hy, hz: [(-hx, hy, hz), (hx, hy, hz), (hx, -hy, hz), (-hx, -hy, hz)],
    "back": lambda hx, hy, hz: [(hx, hy, -hz), (-hx, hy, -hz), (-hx, -hy, -hz), (hx, -hy, -hz)],
    "right": lambda hx, hy, hz: [(hx, hy, hz), (hx, hy, -hz), (hx, -hy, -hz), (hx, -hy, hz)],
    "left": lambda hx, hy, hz: [(-hx, hy, -hz), (-hx, hy, hz), (-hx, -hy, hz), (-hx, -hy, -hz)],
    "top": lambda hx, hy, hz: [(-hx, hy, -hz), (hx, hy, -hz), (hx, hy, hz), (-hx, hy, hz)],
    "bottom": lambda hx, hy, hz: [(-hx, -hy, hz), (hx, -hy, hz), (hx, -hy, -hz), (-hx, -hy, -hz)],
}
FACE_DIMS = {"front": ("x", "y"), "back": ("x", "y"), "right": ("z", "y"), "left": ("z", "y"), "top": ("x", "z"), "bottom": ("x", "z")}
NORMALS = {"front": (0, 0, 1), "back": (0, 0, -1), "right": (1, 0, 0), "left": (-1, 0, 0), "top": (0, 1, 0), "bottom": (0, -1, 0)}


def uv_corners(e, w, h):
    """Coins de texture (haut-gauche, haut-droit, bas-droit, bas-gauche de la face) : le point (u, v) de la face va en
    offset + R(±u, ±v), signe - si la face est retournee (mirror) sur cet axe, R = rotation de « angle » dans le sens des
    aiguilles d'une montre (y vers le bas). Verifie sur tous les modeles du jeu : les 16 cas angle x mirror ne tiennent
    dans leur image que de cette facon."""
    o = e["offset"]
    a = int(e.get("angle", 0)) % 360
    m = e.get("mirror", {})
    su = -1 if m.get("x") else 1
    sv = -1 if m.get("y") else 1

    def r(x, y):
        return {0: (x, y), 90: (-y, x), 180: (-x, -y), 270: (y, -x)}[a]

    pts = [(0, 0), (su * w, 0), (su * w, sv * h), (0, sv * h)]
    return [(o["x"] + r(x, y)[0], o["y"] + r(x, y)[1]) for x, y in pts]


def uv_rect(e, w, h):
    """Zone de texture d'une face : (x, y, largeur, hauteur)."""
    c = uv_corners(e, w, h)
    xs, ys = [p[0] for p in c], [p[1] for p in c]
    return min(xs), min(ys), max(xs) - min(xs), max(ys) - min(ys)


CHILD_OFFSET = True     # les enfants sont places depuis le centre de la forme du parent (decalage compris)


def collect(node, origin, q, out):
    p = qrot(q, (node["position"]["x"], node["position"]["y"], node["position"]["z"]))
    c = tuple(origin[i] + p[i] for i in range(3))
    q2 = qmul(q, node["orientation"])
    s = node["shape"]
    if s["type"] in ("box", "quad"):
        st = (s["stretch"]["x"], s["stretch"]["y"], s["stretch"]["z"])
        off = (s["offset"]["x"], s["offset"]["y"], s["offset"]["z"])
        size = s["settings"]["size"]
        hx, hy, hz = size.get("x", 0) / 2.0, size.get("y", 0) / 2.0, size.get("z", 0) / 2.0
        lit = s.get("shadingMode") == "fullbright"

        def world(v):
            r = qrot(q2, (off[0] + v[0] * st[0], off[1] + v[1] * st[1], off[2] + v[2] * st[2]))
            return tuple(c[i] + r[i] for i in range(3))

        faces = s["textureLayout"]
        if s["type"] == "quad":
            nrm = s["settings"].get("normal", "+Z")
            f = {"+Z": "front", "-Z": "back", "+X": "right", "-X": "left", "+Y": "top", "-Y": "bottom"}.get(nrm, "front")
            sz = {"x": size.get("x", 0), "y": size.get("y", 0), "z": 0}
            if f in ("right", "left"):
                hx, hz = 0, size.get("x", 0) / 2.0
            elif f in ("top", "bottom"):
                hy, hz = 0, size.get("y", 0) / 2.0
            else:
                hz = 0
            e = faces.get("front") or next(iter(faces.values()), None)
            if e:
                w, h = size.get("x", 0), size.get("y", 0)
                verts = FACE_VERTS[f](hx, hy, hz)
                out.append(([world(v) for v in verts], uv_corners(e, w, h), qrot(q2, NORMALS[f]), lit))
        else:
            for f, e in faces.items():
                da, db = FACE_DIMS[f]
                w, h = size[da], size[db]
                if w == 0 or h == 0:
                    continue
                n = NORMALS[f]
                n = (n[0] * (1 if st[0] >= 0 else -1), n[1] * (1 if st[1] >= 0 else -1), n[2] * (1 if st[2] >= 0 else -1))
                out.append(([world(v) for v in FACE_VERTS[f](hx, hy, hz)], uv_corners(e, w, h), qrot(q2, n), lit))
    base = c
    if CHILD_OFFSET:
        o = node["shape"]["offset"]
        r = qrot(q2, (o["x"], o["y"], o["z"]))
        base = tuple(c[i] + r[i] for i in range(3))
    for ch in node.get("children", []):
        collect(ch, base, q2, out)


LIGHT = (0.45, 0.8, 0.55)


def draw(quads, tex, size, yaw, pitch, margin=0.06, extent=None, center=None):
    cy, sy, cp, sp = math.cos(math.radians(yaw)), math.sin(math.radians(yaw)), math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    L = LIGHT
    ln = math.sqrt(sum(v * v for v in L))
    L = tuple(v / ln for v in L)

    def project(v):
        x = v[0] * cy + v[2] * sy
        z = -v[0] * sy + v[2] * cy
        return x, v[1] * cp - z * sp, v[1] * sp + z * cp

    pts = [project(v) for vs, _, _, _ in quads for v in vs]
    x0, x1 = min(p[0] for p in pts), max(p[0] for p in pts)
    y0, y1 = min(p[1] for p in pts), max(p[1] for p in pts)
    span = extent or max(x1 - x0, y1 - y0)
    scale = size * (1 - 2 * margin) / span
    mx, my = center if center else ((x0 + x1) / 2.0, (y0 + y1) / 2.0)
    img = [[[0, 0, 0, 0] for _ in range(size)] for _ in range(size)]
    zb = [[-1e9] * size for _ in range(size)]
    TH, TW = len(tex), len(tex[0])

    def tri(a, b, c, ta, tb, tc, k):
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
                col = tex[min(TH - 1, max(0, int(v)))][min(TW - 1, max(0, int(u)))]
                if col[3] < 128:
                    continue
                zb[y][x] = d
                img[y][x] = [max(0, min(255, int(col[i] * k))) for i in range(3)] + [255]

    for verts, uvs, n, lit in quads:
        k = 1.0 if lit else 0.62 + 0.45 * max(0.0, n[0] * L[0] + n[1] * L[1] + n[2] * L[2])
        s = [project(v) for v in verts]
        s = [(size / 2.0 + (p[0] - mx) * scale, size / 2.0 - (p[1] - my) * scale, p[2]) for p in s]
        tri(s[0], s[1], s[2], uvs[0], uvs[1], uvs[2], k)
        tri(s[0], s[2], s[3], uvs[0], uvs[2], uvs[3], k)
    return img


def render_node(root, tex, size, yaw, pitch, **kw):
    quads = []
    collect(root, (0, 0, 0), ID_Q, quads)
    return draw(quads, tex, size, yaw, pitch, **kw)


def sheet(path, frames, size, bg=(58, 62, 70)):
    """Planche : frames = liste d'images carrees de meme taille, 4 par ligne."""
    cols = min(4, len(frames))
    rows = (len(frames) + cols - 1) // cols
    out = [[[bg[0], bg[1], bg[2], 255] for _ in range(size * cols)] for _ in range(size * rows)]
    for i, fr in enumerate(frames):
        ox, oy = (i % cols) * size, (i // cols) * size
        for y in range(size):
            for x in range(size):
                if fr[y][x][3]:
                    out[oy + y][ox + x] = fr[y][x]
    png.write(path, size * cols, size * rows, out)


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


def frame_of(node, name, origin=(0, 0, 0), q=ID_Q):
    """Repere (position, orientation) dans le monde du noeud nomme, cherche dans l'arbre ; None s'il n'y est pas."""
    p = qrot(q, (node["position"]["x"], node["position"]["y"], node["position"]["z"]))
    c = tuple(origin[i] + p[i] for i in range(3))
    q2 = qmul(q, node["orientation"])
    if node["name"] == name:
        return c, q2
    base = c
    if CHILD_OFFSET:
        o = node["shape"]["offset"]
        r = qrot(q2, (o["x"], o["y"], o["z"]))
        base = tuple(c[i] + r[i] for i in range(3))
    for ch in node.get("children", []):
        r = frame_of(ch, name, base, q2)
        if r:
            return r
    return None


def local_to_world(frame, v):
    c, q = frame
    r = qrot(q, v)
    return tuple(c[i] + r[i] for i in range(3))


# ---------------------------------------------------------------------------------------------------------------------
# Textures des modeles du jeu, boites aux textures de blocs, hitbox et ecriture d'un etabli
_TEX_INDEX = None


def _index():
    """Modele -> texture, d'apres les objets du jeu (Server/Item/**.json : Model/Texture, CustomModel/CustomModelTexture)."""
    global _TEX_INDEX
    cache = os.path.join(HERE, "__pycache__", "tex_index.json")
    if _TEX_INDEX is None and os.path.exists(cache) and os.path.getmtime(cache) > os.path.getmtime(ASSETS):
        with open(cache, encoding="utf-8") as f:
            _TEX_INDEX = json.load(f)
    if _TEX_INDEX is None:
        _TEX_INDEX = {}
        z = zf()
        for n in z.namelist():
            if not (n.startswith("Server/") and n.endswith(".json")):
                continue
            try:
                d = json.loads(z.read(n))
            except Exception:
                continue
            if not isinstance(d, dict):
                continue
            for holder in (d, d.get("BlockType") if isinstance(d.get("BlockType"), dict) else {}):
                m = holder.get("Model") or holder.get("CustomModel")
                t = holder.get("Texture") or holder.get("CustomModelTexture")
                if isinstance(t, list) and t:
                    t = t[0].get("Texture") if isinstance(t[0], dict) else None
                if isinstance(m, str) and isinstance(t, str):
                    _TEX_INDEX.setdefault(m, t)
        os.makedirs(os.path.dirname(cache), exist_ok=True)
        with open(cache, "w", encoding="utf-8") as f:
            json.dump(_TEX_INDEX, f)
    return _TEX_INDEX


def tex_for(path):
    """Texture d'un modele du jeu : celle de son objet, sinon un .png voisin au nom proche."""
    t = _index().get(path)
    if t and exists(t):
        return t
    d, base = path.rsplit("/", 1)
    base = base[:-len(".blockymodel")]
    for c in (base + "_Texture.png", base + ".png", base + "_Default.png", base + "_default.png", "Texture.png", base + "_Textures/Texture.png"):
        if exists(d + "/" + c):
            return d + "/" + c
    pngs = sorted(n[len("Common/"):] for n in zf().namelist() if n.startswith("Common/" + d + "/") and n.endswith(".png")
                  and n.rsplit("/", 1)[1].startswith(base))
    if pngs:
        return pngs[0]
    raise KeyError("texture introuvable pour " + path)


def _prop(self, path, tex=None, **kw):
    """add_model d'un modele du jeu par son chemin (texture trouvee seule)."""
    if not path.endswith(".blockymodel"):
        path += ".blockymodel"
    return self.add_model(model(path), texture(tex or tex_for(path)), **kw)


Assembly.prop = _prop


def block_faces(side, top=None, bottom=None, tone=None, rot_side=False):
    """Peintre de boite aux textures de blocs du jeu (chemins sous Common/), 1 px par unite (box(..., density=1)) :
    l'image est decoupee depuis son coin (repetee si la face est plus grande). tone : (r, g, b, force) pour teinter."""
    def load(p):
        return texture(p) if p else None
    imgs = {"side": load(side), "top": load(top or side), "bottom": load(bottom or top or side)}

    def faces(face, w, h):
        src = imgs["top"] if face == "top" else imgs["bottom"] if face == "bottom" else imgs["side"]
        sh, sw = len(src), len(src[0])
        out = []
        for j in range(h):
            row = []
            for i in range(w):
                x, y = (j, i) if (rot_side and face not in ("top", "bottom")) else (i, j)
                c = list(src[y % sh][x % sw])
                if tone:
                    k = tone[3]
                    lum = (c[0] * 0.3 + c[1] * 0.59 + c[2] * 0.11) / 255.0
                    c = [int(c[t] * (1 - k) + tone[t] * lum * 1.6 * k) for t in range(3)] + [c[3]]
                c[3] = 255
                row.append([max(0, min(255, v)) for v in c])
            out.append(row)
        return out
    return faces


def auto_hitbox(root, cells=((-48, -16), (-16, 16), (16, 48)), pad=0.5):
    """Hitbox en blocs (coin du bloc de base) : une boite par case, englobant la geometrie qui passe sur la case."""
    quads = []
    collect(root, (0, 0, 0), ID_Q, quads)
    boxes = []
    for x0, x1 in cells:
        lo, hi = [None] * 3, [None] * 3
        for vs, _, _, _ in quads:
            xs = [v[0] for v in vs]
            a, b = max(min(xs), x0), min(max(xs), x1)
            if b - a < pad and not (min(xs) == max(xs) and x0 <= xs[0] <= x1):
                continue
            ys, zs = [v[1] for v in vs], [v[2] for v in vs]
            for k, (u, v) in enumerate(((a, b), (min(ys), max(ys)), (min(zs), max(zs)))):
                lo[k] = u if lo[k] is None else min(lo[k], u)
                hi[k] = v if hi[k] is None else max(hi[k], v)
        if lo[0] is None:
            continue
        lo = [max(lo[0], x0), max(lo[1], 0), max(lo[2], -16)]
        hi = [min(hi[0], x1), hi[1], min(hi[2], 16)]
        r = lambda v: round(v * 20) / 20.0  # noqa: E731
        boxes.append({"Min": {"X": r(lo[0] / 32 + 0.5), "Y": r(lo[1] / 32), "Z": r(lo[2] / 32 + 0.5)},
                      "Max": {"X": r(hi[0] / 32 + 0.5), "Y": r(hi[1] / 32), "Z": r(hi[2] / 32 + 0.5)}})
    return {"Boxes": boxes}


MAX_NODES = 255         # le client : « #define MAX_NODES_COUNT 256 » ; au-dela, les noeuds lisent une matrice voisine
                        # (pieces etirees en jeu, vu sur la couture a 292 noeuds le 2026-12-09)


def flatten(root):
    """Retire les noeuds vides (type none, sans geometrie) sous la racine : leurs enfants remontent d'un cran avec le
    repere compose, meme convention que collect (enfant place depuis le centre de forme du parent). Ids renumerotes."""
    def lift(node):
        kids = []
        for ch in node.get("children", []):
            ch = lift(ch)
            if ch["shape"]["type"] == "none":
                p = (ch["position"]["x"], ch["position"]["y"], ch["position"]["z"])
                o = ch["shape"]["offset"] if CHILD_OFFSET else {"x": 0, "y": 0, "z": 0}
                q = ch["orientation"]
                base = qrot(q, (o["x"], o["y"], o["z"]))
                for g in ch.get("children", []):
                    r = qrot(q, (g["position"]["x"], g["position"]["y"], g["position"]["z"]))
                    g = dict(g, position=vec([p[i] + base[i] + r[i] for i in range(3)]),
                             orientation=rq(qmul(q, g["orientation"])))
                    kids.append(g)
            else:
                kids.append(ch)
        return dict(node, children=kids)

    out = lift(root)
    count = [0]

    def renum(n):
        n["id"] = str(count[0])
        count[0] += 1
        for ch in n.get("children", []):
            renum(ch)
    renum(out)
    return out, count[0]


def write_bench(a, name, res, hitbox=None, preview=None, model_dir="Blocks/Eldanior/Etablis", extent=132):
    """Ecrit modele, texture, hitbox (auto si absente) et icone 64 px d'un etabli ; apercu 4 vues si preview."""
    root, W, H, tex = a.finalize()
    root, nodes = flatten(root)
    if nodes > MAX_NODES:
        raise ValueError("%s : %d noeuds, le client n'en affiche que %d" % (name, nodes, MAX_NODES))
    md = os.path.join(res, "Common", *model_dir.split("/"))
    os.makedirs(md, exist_ok=True)
    png.write(os.path.join(md, name + "_Texture.png"), W, H, tex)
    with open(os.path.join(md, name + ".blockymodel"), "w", encoding="utf-8") as f:
        json.dump({"nodes": [root], "lod": "auto"}, f, indent=2, ensure_ascii=False)
    hb = hitbox or auto_hitbox(root)
    hp = os.path.join(res, "Server", "Item", "Block", "Hitboxes", "Bench")
    os.makedirs(hp, exist_ok=True)
    with open(os.path.join(hp, "Eldanior_Etabli_%s.json" % name), "w", encoding="utf-8") as f:
        json.dump(hb, f, indent=2)
        f.write("\n")
    ip = os.path.join(res, "Common", "Icons", "ItemsGenerated")
    os.makedirs(ip, exist_ok=True)
    png.write(os.path.join(ip, "Eldanior_Etabli_%s.png" % name), 64, 64, downscale(render_node(root, tex, 256, 35, 22), 4))
    print("%-12s texture %dx%d, %d noeuds, hitbox %d boites" % (name, W, H, nodes, len(hb["Boxes"])))
    if preview:
        os.makedirs(preview, exist_ok=True)
        frames = [render_node(root, tex, 600, yaw, pitch, extent=extent) for yaw, pitch in ((25, 16), (-25, 16), (155, 14), (0, 4))]
        sheet(os.path.join(preview, "%s_v3.png" % name.lower()), frames, 600)
    return root, tex
