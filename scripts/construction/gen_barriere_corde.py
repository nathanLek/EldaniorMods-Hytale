"""Barriere de corde (2026-12-09, demande de l'utilisateur, capture d'un autre serveur) : poteaux de bois relies par deux
cordes qui pendent un peu entre eux, pour clore un chemin, un enclos ou une place.

Deux pieces par essence de bois, qui se raccordent toutes seules :
  Corde de barriere    en ligne droite entre deux voisines : deux cordes qui pendent ; au bout d'une ligne, dans un angle,
                       un T ou un croisement, ou posee seule : un poteau. Une ligne de cordes a donc toujours un poteau a
                       chaque bout.
  Poteau de barriere   toujours un poteau (pour en mettre au milieu d'une longue ligne, comme sur la capture).

Les cordes pendent selon la place de leur case dans la travee : contre un poteau elles partent du haut, au milieu de deux
poteaux voisins elles creusent un peu, entre deux cordes elles restent au plus bas. Chaque case ne connait que ses
voisines : les hauteurs aux limites de case sont fixes (H - 1,5 a cote d'un poteau, H - 5 entre deux cordes), donc les
morceaux se rejoignent toujours.

Raccord (verifie dans le serveur, CustomConnectedBlockPattern) : motifs « IsCardinallyRotatable » sans
TransformRulesToOrientation : le serveur essaie le motif dans les 4 rotations et donne au bloc la rotation trouvee (la
rotation de pose ne compte pas), comme les angles de cloture du jeu. Une forme par classe de rotation ; quand plusieurs
rotations conviennent, le modele est symetrique (le script le verifie sur toutes les configurations de voisines).
Etiquettes sur Up (Up ne tourne pas avec le bloc). Les voisines changees propagent la mise a jour (MAX_UPDATE_DEPTH 3) :
le role d'une voisine (poteau ou corde) depend de ses propres voisines, a 2 cases, c'est couvert.

Modele : 32 unites = 1 bloc, origine au centre bas de la case, la ligne passe au centre de la case.

Ecrit : Common/Blocks/Eldanior/BarriereCorde/*.blockymodel + Barriere_<Essence>.png,
Server/Item/Items/Build/Eldanior/BarriereCorde/, Server/Item/CustomConnectedBlockTemplates/Eldanior_BarriereCorde_*.json,
Server/Item/Block/Hitboxes/Eldanior/Eldanior_BarriereCorde_*.json, icones 64 px, rubrique Eldanior System > Construction.

Usage : python3 scripts/construction/gen_barriere_corde.py <src/main/resources> [dossier_apercu]
"""
import glob, json, math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
sys.path.insert(0, os.path.join(HERE, "..", "minerai"))
import png  # noqa: E402
from vanilla_assets import vanilla  # noqa: E402
# Rendu de controle commun avec les colombages (projection, tampon de profondeur, reduction des icones)
from gen_colombages import (ESSENCES, CATEGORY, quads_of, draw, downscale, flat_quad, write_json,  # noqa: E402
                            add_category)

RES = sys.argv[1]
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
COMMON = os.path.join(RES, "Common")
SERVER = os.path.join(RES, "Server")
MODEL_DIR = "Blocks/Eldanior/BarriereCorde"
PREFIX = "Eldanior_BarriereCorde"

T_ALL = "BarriereCorde"            # toutes les formes : ce qui se raccorde
T_POST = "BarriereCordePoteau"     # formes poteau (Poteau, et Corde en bout / angle / T / croisement / seule)
T_ROPE = "BarriereCordeTravee"     # formes corde (Corde en ligne droite)

# Directions, dans l'ordre de rotation : ouest, nord, est, sud (X -1 = ouest, Z -1 = nord, comme les clotures du jeu)
DIRS = [(-1, 0, 0), (0, 0, -1), (1, 0, 0), (0, 0, 1)]
DNAME = "ONES"

POST_W = 10          # section du poteau
POST_H = 30
CAP = (8, 2)         # tete du poteau, un peu plus etroite
ROPE_T = 3.5         # epaisseur de la corde
ROPES = (23, 12)     # hauteur des deux cordes au poteau (centre)
BAND = (13, 5)       # ligature autour du poteau : largeur, hauteur
AT_POST = 1.5        # chute de la corde a la limite de case d'un poteau
LOW = 5.0            # chute entre deux cordes (bas de la travee)
DIP_PP = 3.5         # creux au milieu d'une case entre deux poteaux

ID_Q = {"x": 0, "y": 0, "z": 0, "w": 1}


# ---------------------------------------------------------------------------------------------------------------------
class Atlas:
    W = 128

    def __init__(self):
        self.x = self.y = self.row = 0
        self.slots, self.cache = [], {}

    def put(self, w, h, kind):
        key = (w, h, kind)
        if key in self.cache:
            return self.cache[key]
        if self.x + w > self.W:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        pos = (self.x, self.y)
        self.slots.append((pos, w, h, kind))
        self.x += w
        self.row = max(self.row, h)
        self.cache[key] = pos
        return pos

    def height(self):
        return max(32, (self.y + self.row + 31) // 32 * 32)


ATLAS = Atlas()
_ids = [0]


def nid():
    _ids[0] += 1
    return str(_ids[0])


def uv(pos):
    return {"offset": {"x": pos[0], "y": pos[1]}, "mirror": {"x": False, "y": False}, "angle": 0}


def vec(v):
    return {"x": round(v[0], 4), "y": round(v[1], 4), "z": round(v[2], 4)}


def q_axis(axis, deg):
    s = math.sin(math.radians(deg) / 2)
    return {"x": round(axis[0] * s, 6), "y": round(axis[1] * s, 6), "z": round(axis[2] * s, 6),
            "w": round(math.cos(math.radians(deg) / 2), 6)}


def box(name, center, size, q, side, end):
    """Boite ; faces avant, arriere et flancs peintes en `side` (fil = axe Y local), dessus et dessous en `end`."""
    sx, sy, sz = [int(math.ceil(v - 1e-6)) for v in size]
    face = ATLAS.put(sx, sy, side)
    flank = ATLAS.put(sz, sy, side)
    top = ATLAS.put(sx, sz, end)
    return {"id": nid(), "name": name, "position": vec(center), "orientation": q,
            "shape": {"type": "box", "offset": vec((0, 0, 0)),
                      "stretch": {"x": round(size[0] / sx, 4), "y": round(size[1] / sy, 4), "z": round(size[2] / sz, 4)},
                      "settings": {"size": {"x": sx, "y": sy, "z": sz}},
                      "textureLayout": {"front": uv(face), "back": uv(face), "left": uv(flank), "right": uv(flank),
                                        "top": uv(top), "bottom": uv(top)},
                      "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "standard"},
            "children": []}


def rope(name, a, b):
    """Morceau de corde de a vers b, points (x, y) du plan de la ligne (z = 0) ; deborde de la moitie de son epaisseur
    aux deux bouts pour couvrir les jointures."""
    dx, dy = b[0] - a[0], b[1] - a[1]
    n = math.hypot(dx, dy)
    center = ((a[0] + b[0]) / 2.0, (a[1] + b[1]) / 2.0, 0.0)
    return box(name, center, (ROPE_T, n + ROPE_T * 0.6, ROPE_T),
               q_axis((0, 0, 1), math.degrees(math.atan2(dy, dx)) - 90), "rope", "ropeend")


def polyline(name, pts):
    return [rope("%s%d" % (name, i), pts[i], pts[i + 1]) for i in range(len(pts) - 1)]


def model(children):
    return {"nodes": [{"id": nid(), "name": "Barriere", "position": vec((0, 0, 0)), "orientation": dict(ID_Q),
                       "shape": {"type": "none", "offset": vec((0, 0, 0)), "stretch": {"x": 1, "y": 1, "z": 1},
                                 "settings": {}, "textureLayout": {}, "unwrapMode": "custom", "visible": True,
                                 "doubleSided": False, "shadingMode": "standard"},
                       "children": children}], "lod": "auto"}


# ---------------------------------------------------------------------------------------------------------------------
# Geometrie
def post_geo(mask):
    """Poteau ; mask = directions raccordees (indices de DIRS). Ligatures et bouts de corde vers chaque voisine."""
    h = POST_W / 2.0
    out = [box("Poteau", (0, POST_H / 2.0, 0), (POST_W, POST_H, POST_W), dict(ID_Q), "grain", "end"),
           box("Tete", (0, POST_H + CAP[1] / 2.0, 0), (CAP[0], CAP[1], CAP[0]), dict(ID_Q), "grain", "end")]
    if not mask:
        return out
    for k, y in enumerate(ROPES):
        out.append(box("Ligature%d" % k, (0, y, 0), (BAND[0], BAND[1], BAND[0]), dict(ID_Q), "band", "band"))
        for d in mask:
            dx, _, dz = DIRS[d]
            # bout de corde du bord de la ligature a la limite de case, dans le plan de la direction
            a, b = (h, y), (16.0, y - AT_POST)
            node = rope("Bout%d%s" % (k, DNAME[d]), a, b)
            # tourne le morceau (fait le long de +X) vers sa direction
            ang = {(1, 0): 0, (0, -1): 90, (-1, 0): 180, (0, 1): 270}[(dx, dz)]
            node["position"] = vec(_yaw((node["position"]["x"], node["position"]["y"], node["position"]["z"]), ang))
            node["orientation"] = _qmul(q_axis((0, 1, 0), ang), node["orientation"])
            out.append(node)
    return out


def _yaw(v, deg):
    c, s = round(math.cos(math.radians(deg))), round(math.sin(math.radians(deg)))
    return (v[0] * c + v[2] * s, v[1], -v[0] * s + v[2] * c)


def _qmul(a, b):
    ax, ay, az, aw = a["x"], a["y"], a["z"], a["w"]
    bx, by, bz, bw = b["x"], b["y"], b["z"], b["w"]
    return {"x": round(aw * bx + ax * bw + ay * bz - az * by, 6), "y": round(aw * by - ax * bz + ay * bw + az * bx, 6),
            "z": round(aw * bz + ax * by - ay * bx + az * bw, 6), "w": round(aw * bw - ax * bx - ay * by - az * bz, 6)}


def rope_geo(west, east):
    """Travee le long de X ; west/east = 'P' (poteau) ou 'C' (corde) de chaque cote."""
    out = []
    for k, y in enumerate(ROPES):
        if west == "P" and east == "P":
            prof = [(-16, AT_POST), (-8, DIP_PP - 0.6), (0, DIP_PP), (8, DIP_PP - 0.6), (16, AT_POST)]
        elif west == "P":   # du poteau (ouest) vers le bas de la travee (est)
            prof = [(-16, AT_POST), (-8, 3.3), (0, 4.3), (8, 4.85), (16, LOW)]
        else:
            prof = [(-16, LOW), (16, LOW)]
        out += polyline("Corde%d_" % k, [(x, y - d) for x, d in prof])
    return out


# ---------------------------------------------------------------------------------------------------------------------
# Formes et motifs
def rule(d, include, t):
    p = DIRS[d]
    return {"Position": {"X": p[0], "Y": p[1], "Z": p[2]}, "IncludeOrExclude": "Include" if include else "Exclude",
            "FaceTags": {"Up": [t]}}


def canon(mask):
    """Representant d'une classe de rotation : le plus grand des 4 decalages (4 bits, ONES)."""
    bits = tuple(1 if d in mask else 0 for d in range(4))
    return max(bits[i:] + bits[:i] for i in range(4))


MASKS = sorted({canon(set(d for d in range(4) if m >> d & 1)) for m in range(16)}, key=lambda b: (sum(b), b))
POST_NAMES = {(0, 0, 0, 0): "Seul", (1, 0, 0, 0): "Bout", (1, 0, 1, 0): "Droit", (1, 1, 0, 0): "Angle",
              (1, 1, 1, 0): "T", (1, 1, 1, 1): "Croix"}


def post_shape(bits):
    mask = [d for d in range(4) if bits[d]]
    rules = [rule(d, bool(bits[d]), T_ALL) for d in range(4)]
    return ("Poteau_" + POST_NAMES[bits], [rules], post_geo(mask), [T_ALL, T_POST], hitbox_name(bits))


def rope_shape(west, east):
    rules = [rule(0, True, T_POST if west == "P" else T_ROPE), rule(2, True, T_POST if east == "P" else T_ROPE),
             rule(1, False, T_ALL), rule(3, False, T_ALL)]
    return ("Corde_%s%s" % (west, east), [rules], rope_geo(west, east), [T_ALL, T_ROPE], "Travee")


def hitbox_name(bits):
    return "Poteau_" + "".join(DNAME[d] for d in range(4) if bits[d]) if any(bits) else "Poteau"


def build_pieces():
    assert set(MASKS) == set(POST_NAMES), MASKS
    posts = {b: post_shape(b) for b in MASKS}
    return {
        "Corde": [posts[(0, 0, 0, 0)]] + [rope_shape("P", "P"), rope_shape("P", "C"), rope_shape("C", "C")] +
                 [posts[b] for b in MASKS if b not in ((0, 0, 0, 0), (1, 0, 1, 0))],
        "Poteau": [posts[(0, 0, 0, 0)]] + [posts[b] for b in MASKS if b != (0, 0, 0, 0)],
    }


PIECES = {
    "Corde": ("Barrière de corde",
              "Poteaux reliés par deux cordes. Posez-les en ligne : les cordes pendent entre les poteaux, et un poteau se "
              "dresse tout seul à chaque bout, dans les angles et aux croisements.", 4),
    "Poteau": ("Poteau de barrière de corde",
               "Poteau où viennent s'attacher les cordes : placez-en au milieu d'une longue barrière de corde.", 2),
}


# ---------------------------------------------------------------------------------------------------------------------
# Verification, fidele au serveur : pour chaque configuration de voisines, une seule forme, et toutes ses rotations qui
# conviennent donnent la meme geometrie
def rot(p, r):
    x, y, z = p
    for _ in range(r % 4):
        x, z = z, -x
    return (x, y, z)


def cell_ok(r_, cell):
    inc = r_["IncludeOrExclude"] == "Include"
    has = isinstance(cell, frozenset) and r_["FaceTags"]["Up"][0] in cell
    return has if inc else not has


def matches(shapes, look):
    out = []
    for sh in shapes:
        for r in range(4):
            for alt in sh[1]:
                if all(cell_ok(ru, look(rot((ru["Position"]["X"], ru["Position"]["Y"], ru["Position"]["Z"]), r)))
                       for ru in alt):
                    out.append((sh, r))
                    break
    return out


def geo_sig(boxes, r):
    pts = []
    for q in quads_of(boxes, [[[0, 0, 0, 0]]]):
        pts.append(tuple(sorted(tuple(round(c, 2) for c in rot(v, r)) for v in q[0])))
    return tuple(sorted(pts))


def check(pieces):
    kinds = [None, "solid", frozenset([T_ALL, T_POST]), frozenset([T_ALL, T_ROPE])]
    bad = 0
    for piece, shapes in pieces.items():
        for n in range(4 ** 4):
            world = {DIRS[d]: kinds[n // 4 ** d % 4] for d in range(4)}
            got = matches(shapes, lambda c: world.get(c))
            names = {g[0][0] for g in got}
            sigs = {geo_sig(g[0][2], g[1]) for g in got}
            if len(names) != 1 or len(sigs) != 1:
                bad += 1
                if bad <= 5:
                    print("  ! %s : %s pour %s" % (piece, sorted(names), world))
    print("regles : %s" % ("une forme et une geometrie dans toutes les configurations" if not bad else "%d fautes" % bad))
    return bad == 0


# ---------------------------------------------------------------------------------------------------------------------
def paint(wood):
    _, _, wpx = vanilla("Common/Blocks/Structures/Tubes/Long_Thin_Textures/%s.png" % wood)
    _, _, rpx = vanilla("Common/Blocks/Farming/Rope_Vertical_Texture.png")
    H = ATLAS.height()
    tex = [[[0, 0, 0, 0] for _ in range(Atlas.W)] for _ in range(H)]
    for (x0, y0), sw, sh, kind in ATLAS.slots:
        for j in range(sh):
            for i in range(sw):
                if kind == "grain":
                    p = wpx[j % 32][i % 16]
                    k = 0.72 if (i == 0 or i == sw - 1) and sw > 3 else 1.0
                elif kind == "end":
                    p = wpx[j % 8][16 + i % 8]
                    k = 0.8 if min(i, j, sw - 1 - i, sh - 1 - j) == 0 and min(sw, sh) > 3 else 1.0
                elif kind == "rope":            # torons qui suivent la longueur
                    p, k = rpx[j % 32][i % 5], 1.0
                elif kind == "ropeend":
                    p, k = rpx[j % 5][9 + i % 5], 0.9
                else:                           # ligature : corde enroulee, torons a l'horizontale
                    p, k = rpx[i % 32][j % 5], 0.92
                tex[y0 + j][x0 + i] = [int(p[0] * k), int(p[1] * k), int(p[2] * k), 255]
    return Atlas.W, H, tex


def template(shapes):
    return {"ConnectsToOtherMaterials": True, "DefaultShape": shapes[0][0],
            "Shapes": {sh[0]: {"FaceTags": {"Up": sh[3], "Down": sh[3]},
                               "PatternsToMatchAnyOf": [{"Type": "Custom",
                                                         "AllowedPatternTransformations": {"IsCardinallyRotatable": True},
                                                         "RulesToMatch": alt} for alt in sh[1]]} for sh in shapes}}


def item_id(piece, ess):
    return "Eldanior_Barriere_%s_%s" % (piece, ess)


def item(piece, ess, shapes):
    label, desc, qty = PIECES[piece]
    ess_label, wood, resource, color = ESSENCES[ess]
    iid = item_id(piece, ess)
    first = shapes[0]
    bt = {
        "Material": "Solid", "DrawType": "Model", "Opacity": "Transparent",
        "CustomModel": "%s/%s.blockymodel" % (MODEL_DIR, first[0]),
        "CustomModelTexture": [{"Texture": "%s/Barriere_%s.png" % (MODEL_DIR, ess), "Weight": 1}],
        "HitboxType": "%s_%s" % (PREFIX, first[4]), "VariantRotation": "NESW",
        "Group": "Wood", "Flags": {},
        "Gathering": {"Breaking": {"GatherType": "Woods", "ItemId": iid}},
        "BlockParticleSetId": "Wood", "ParticleColor": color, "BlockSoundSetId": "Wood", "PhysicalMaterialId": "Wood",
        "TextureComputedColor": color,
        "ConnectedBlockRuleSet": {
            "Type": "CustomTemplate", "TemplateShapeAssetId": "%s_%s" % (PREFIX, piece),
            "TemplateShapeBlockPatterns": {s[0]: (iid if s is first else "*%s_State_Definitions_%s" % (iid, s[0]))
                                           for s in shapes}},
        "State": {"Definitions": {s[0]: {"CustomModel": "%s/%s.blockymodel" % (MODEL_DIR, s[0]),
                                         "HitboxType": "%s_%s" % (PREFIX, s[4])} for s in shapes[1:]}},
    }
    inputs = [{"ResourceTypeId": resource, "Quantity": 1}]
    if piece == "Corde":
        inputs.append({"ItemId": "Ingredient_Fibre", "Quantity": 2})
    return {
        "$Comment": "Barriere de corde (%s). Genere par scripts/construction/gen_barriere_corde.py." % ess_label,
        "TranslationProperties": {"Name": "%s (%s)" % (label, ess_label), "Description": desc},
        "Categories": [CATEGORY],
        "ItemLevel": 15, "MaxStack": 100, "PlayerAnimationsId": "Block",
        "Icon": "Icons/ItemsGenerated/%s.png" % iid,
        "IconProperties": {"Scale": 0.6, "Rotation": [22.5, 45.0, 22.5], "Translation": [0.0, -14.0]},
        "Interactions": {"Primary": "Block_Primary", "Secondary": "Block_Secondary"},
        "Recipe": {"Input": inputs,
                   "BenchRequirement": [{"Id": "Builders", "Type": "StructuralCrafting", "Categories": ["Wall"]}],
                   "OutputQuantity": qty},
        "BlockType": bt,
        "ResourceTypes": [{"Id": "Fuel"}],
        "FuelQuality": 2.0,
        "Tags": {"Type": ["Wood"]},
        "ItemSoundSetId": "ISS_Blocks_Wood",
    }


def hb(x0, x1, y0, y1, z0, z1):
    return {"Min": {"X": x0, "Y": y0, "Z": z0}, "Max": {"X": x1, "Y": y1, "Z": z1}}


def hitboxes():
    """Un bloc de haut, comme les clotures du jeu ; poteau au centre, bras minces vers les voisines."""
    a, b = 0.5 - POST_W / 64.0, 0.5 + POST_W / 64.0
    arm = {"O": hb(0, a, 0, 1, 0.44, 0.56), "E": hb(b, 1, 0, 1, 0.44, 0.56),
           "N": hb(0.44, 0.56, 0, 1, 0, a), "S": hb(0.44, 0.56, 0, 1, b, 1)}
    out = {"Travee": [hb(0, 1, 0, 1, 0.44, 0.56)]}
    for bits in POST_NAMES:
        out[hitbox_name(bits)] = [hb(a, b, 0, 1, a, b)] + [arm[DNAME[d]] for d in range(4) if bits[d]]
    return out


# ---------------------------------------------------------------------------------------------------------------------
# Apercu : un enclos (angles, poteaux tous les 3 blocs, croisement, T), une courte ligne de 2 et de 3 cordes seules
SCENE = ["CCCPCCCPCCC",
         "C...C.....C",
         "C...C.....P",
         "CCCCCCCC..C",
         "C.........C",
         "CCPCCCPCCCC",
         "...........",
         "CC...CCC..C"]


def solve(pieces, layout):
    cells = {}
    for z, line in enumerate(layout):
        for x, ch in enumerate(line):
            if ch in "CP":
                cells[(x, 0, z)] = "Corde" if ch == "C" else "Poteau"
    cur = {c: (pieces[p][0], 0) for c, p in cells.items()}
    for _ in range(10):
        changed = False
        for c, p in cells.items():
            def look(d, c=c):
                n = (c[0] + d[0], c[1] + d[1], c[2] + d[2])
                return frozenset(cur[n][0][3]) if n in cur else None
            got = matches(pieces[p], look)
            new = got[0] if got else (pieces[p][0], 0)
            if new[0] is not cur[c][0] or geo_sig(new[0][2], new[1]) != geo_sig(cur[c][0][2], cur[c][1]):
                cur[c], changed = new, True
        if not changed:
            break
    return cur


def render(pieces, tex, yaw, pitch, size=1200):
    cur = solve(pieces, SCENE)
    quads = []
    for c, (shape, r) in cur.items():
        for q in quads_of(shape[2], tex):
            quads.append(([tuple(a + b for a, b in zip(rot(v, r), (c[0] * 32, 0, c[2] * 32))) for v in q[0]],) + q[1:])
    x1, z1 = len(SCENE[0]) * 32, len(SCENE) * 32
    quads.append(flat_quad([(-48, 0, -48), (x1 + 16, 0, -48), (x1 + 16, 0, z1 + 16), (-48, 0, z1 + 16)], (96, 128, 70), 0.9))
    used = {}
    for shape, _ in cur.values():
        used[shape[0]] = used.get(shape[0], 0) + 1
    return draw(quads, size, yaw, pitch, bg=(150, 190, 225, 255)), used


def icon(shapes_by_name, layout, tex):
    quads = []
    for (x, shape) in layout:
        for q in quads_of(shapes_by_name[shape][2], tex):
            quads.append(([(v[0] + x * 32, v[1], v[2]) for v in q[0]],) + q[1:])
    return downscale(draw(quads, 256, 35, 18), 4)


def main():
    pieces = build_pieces()
    ok = check(pieces)
    model_dir = os.path.join(COMMON, *MODEL_DIR.split("/"))
    os.makedirs(model_dir, exist_ok=True)
    for old in glob.glob(os.path.join(model_dir, "*.blockymodel")):
        os.remove(old)
    shapes = {s[0]: s for ss in pieces.values() for s in ss}
    assert len({n.lower() for n in shapes}) == len(shapes)
    for name, s in shapes.items():
        with open(os.path.join(model_dir, name + ".blockymodel"), "w", encoding="utf-8") as f:
            json.dump(model(s[2]), f, indent=1, ensure_ascii=False)
    templates = os.path.join(SERVER, "Item", "CustomConnectedBlockTemplates")
    for old in glob.glob(os.path.join(templates, PREFIX + "_*.json")):
        os.remove(old)
    for piece, ss in pieces.items():
        write_json(os.path.join(templates, "%s_%s.json" % (PREFIX, piece)), template(ss), indent=None)
    hbdir = os.path.join(SERVER, "Item", "Block", "Hitboxes", "Eldanior")
    for old in glob.glob(os.path.join(hbdir, PREFIX + "_*.json")):
        os.remove(old)
    for name, boxes in hitboxes().items():
        write_json(os.path.join(hbdir, "%s_%s.json" % (PREFIX, name)), {"Boxes": boxes})
    add_category()
    item_dir = os.path.join(SERVER, "Item", "Items", "Build", "Eldanior", "BarriereCorde")
    for old in glob.glob(os.path.join(item_dir, "*.json")):
        os.remove(old)
    for ess in ESSENCES:
        w, h, tex = paint(ESSENCES[ess][1])
        png.write(os.path.join(model_dir, "Barriere_%s.png" % ess), w, h, tex)
        for piece, ss in pieces.items():
            write_json(os.path.join(item_dir, item_id(piece, ess) + ".json"), item(piece, ess, ss))
        icons = {"Corde": [(-1, "Poteau_Bout"), (0, "Corde_PP"), (1, "Poteau_Bout")],
                 "Poteau": [(0, "Poteau_Droit")]}
        # le bout de gauche doit regarder vers l'est : modele tourne de 180
        for piece, lay in icons.items():
            quads = []
            for x, name in lay:
                r = 2 if (piece == "Corde" and x == -1) else 0
                for q in quads_of(shapes[name][2], tex):
                    quads.append(([(rot(v, r)[0] + x * 32, v[1], rot(v, r)[2]) for v in q[0]],) + q[1:])
            png.write(os.path.join(COMMON, "Icons", "ItemsGenerated", item_id(piece, ess) + ".png"), 64, 64,
                      downscale(draw(quads, 256, 30, 16), 4))
        if PREVIEW and ess == "Sombre":
            os.makedirs(PREVIEW, exist_ok=True)
            for nm, yaw, pitch in (("enclos", 30, 35), ("ras", -20, 10)):
                img, used = render(pieces, tex, yaw, pitch)
                png.write(os.path.join(PREVIEW, "barriere_%s.png" % nm), 1200, 1200, img)
            print("formes de l'apercu : %s" % ", ".join("%s x%d" % kv for kv in sorted(used.items())))
    print("%d modeles, texture %dx%d, %d objets" % (len(shapes), w, h, len(ESSENCES) * len(pieces)))
    if not ok:
        sys.exit(1)


if __name__ == "__main__":
    main()
