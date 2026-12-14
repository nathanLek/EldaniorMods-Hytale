"""Plaque de nom 3D au-dessus des joueurs et des aventuriers (demande du 2026-12-07, capture d'un serveur de reference).

Le nom du jeu (Nameplate) n'est qu'un texte blanc sur une ligne (« \\n » s'affiche « ? », vu en jeu le 2026-12-07) et sans
image. La plaque est donc une petite entite decor qui suit sa cible (social/plaque/PlaqueNom) et dont le modele est fait
d'attachements, comme les affiches des tableaux sur pieds :
  - une lettre = un attachement (modele d'EMPLACEMENT : un carre a sa place sur la ligne) + (texture : la lettre dans sa couleur) ;
  - un embleme = un attachement (emplacement d'embleme) + (texture : medaillon de classe ou ecu noble).

Police : NotoMono (celle du client, a chasse fixe), tramee en pixels par trame_police.swift, contour sombre d'un pixel. Chaque
emplacement porte deux carres : un face a l'avant et un face a l'arriere, a la place symetrique, pour que le texte se lise dans
le bon ordre des deux cotes. Les emplacements sont places a demi-pas : une ligne de n lettres occupe les places
2i - (n - 1), i = 0..n-1 (centree).

Lignes (du bas vers le haut) : R0 puis R1. Avec un titre : titre en R0, « Pseudo [Guilde] » en R1 ; sans titre : le nom en R0.
Les emblemes se posent au-dessus de la ligne du haut (E0 = au-dessus de R0, E1 = au-dessus de R1), au centre (C) ou a
gauche/droite (G/D) quand il y en a deux, en L/C/R quand il y en a trois (icones de service des PNJ, gen_icones_pnj.py).

PNJ (2026-12-08, guards/NpcNameplate) : icones de service, « Prenom Famille » (Nom), « <Metier> » (couleur Metier).

Sorties (RES = src/main/resources) :
  Common/NPC/Eldanior/Plaque/Base.blockymodel, Base.png
  Common/NPC/Eldanior/Plaque/Lettres/R<r>_<k>.blockymodel   (k = m39..p39)
  Common/NPC/Eldanior/Plaque/Glyphes/<Couleur>/U<code hexa>.png
  Common/NPC/Eldanior/Plaque/Emblemes/E<r>_<C|G|D|L|R>.blockymodel et <Classe>.png, Noble.png, Pnj_<Service>.png
  Server/Models/Eldanior/Eldanior_Plaque_Nom.json
Usage : python3 scripts/social/gen_plaque_nom.py src/main/resources [apercu.png]
"""
import json, os, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
sys.path.insert(0, HERE)
import png  # noqa: E402
import gen_emblemes_joueur as EM  # noqa: E402
import gen_icones_pnj as IP  # noqa: E402

RES = sys.argv[1]
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
OUT = os.path.join(RES, "Common", "NPC", "Eldanior", "Plaque")
FONT = os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest/Client/Hytale.app/"
                          "Contents/Resources/Data/Shared/UI/Fonts/NotoMono-Regular.ttf")

# Trame de la police : taille, cellule (largeur x hauteur en pixels), ligne de base, epaississement, seuil
FONT_SIZE, CELL_W, CELL_H, BASELINE, STROKE, THRESHOLD = 17, 10, 19, 4.5, 0.6, 120
GW, GH = CELL_W + 2, CELL_H + 2                  # lettre + contour
OUTLINE = (24, 16, 28)

# Dimensions dans le monde (64 unites = 1 bloc, depuis les pieds)
UPX = 0.7                                         # unites par pixel de lettre (majuscule ~0,13 bloc)
ADVANCE = CELL_W * UPX                            # pas d'une lettre
MAX_CHARS = 40                                    # lettres par ligne au plus
ROW_Y = (136.0, 136.0 + GH * UPX + 1.0)           # centre des lignes R0, R1 (2,12 et ~2,36 blocs)
EMBLEM_UPX = 0.42                                 # embleme 64 px -> ~27 unites (0,42 bloc)
EMBLEM_GAP = 2.0
EMBLEM_X = {"C": 0.0, "G": -15.0, "D": 15.0, "L": -30.0, "R": 30.0}   # L, C, R : trois icones (PNJ)
DEPTH = 0.3                                       # ecart entre le carre avant et le carre arriere

CHARSET = ("".join(chr(c) for c in range(33, 127))
           + "àâäçéèêëîïôöùûüÿœæÀÂÄÇÉÈÊËÎÏÔÖÙÛÜŸŒÆ’«»·—…ūŪōŌāĀīĪ")

# Couleurs : nom, guilde, et titres selon leur rarete (memes teintes que l'onglet Titres)
COLORS = {
    "Nom": (243, 239, 255), "Guilde": (242, 162, 74),
    "Commun": (201, 210, 221), "Rare": (79, 163, 255), "Epique": (197, 140, 255),
    "Unique": (255, 107, 107), "Legendaire": (242, 196, 94), "Divin": (95, 230, 255),
    "Metier": (206, 196, 178),                    # metier des PNJ (2026-12-08) : « <Forgeron> » sous le nom
}


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=1, ensure_ascii=False)
        f.write("\n")


# --- lettres ---------------------------------------------------------------------------------------------------------------
def rasterize():
    raw = subprocess.check_output(["swift", os.path.join(HERE, "trame_police.swift"), FONT, str(FONT_SIZE), str(CELL_W),
                                   str(CELL_H), str(BASELINE), str(STROKE), CHARSET])
    return json.loads(raw)


def glyph(mask, color):
    """Lettre de GWxGH : pixels pleins (degrade clair en haut, plus sombre en bas) + contour d'un pixel."""
    img = [[[0, 0, 0, 0] for _ in range(GW)] for _ in range(GH)]
    full = [[mask[y][x] > THRESHOLD for x in range(CELL_W)] for y in range(CELL_H)]
    for y in range(CELL_H):
        k = 1.08 - 0.22 * (y / (CELL_H - 1))
        for x in range(CELL_W):
            if full[y][x]:
                img[y + 1][x + 1] = [min(255, round(c * k)) for c in color] + [255]
    for y in range(GH):
        for x in range(GW):
            if img[y][x][3]:
                continue
            if any(0 <= y + dy < GH and 0 <= x + dx < GW and img[y + dy][x + dx][3] and img[y + dy][x + dx][:3] != list(OUTLINE)
                   for dy in (-1, 0, 1) for dx in (-1, 0, 1)):
                img[y][x] = list(OUTLINE) + [255]
    return img


def pad32(img):
    h, w = len(img), len(img[0])
    W, H = max(32, -(-w // 32) * 32), max(32, -(-h // 32) * 32)
    return [[(img[y][x] if y < h and x < w else [0, 0, 0, 0]) for x in range(W)] for y in range(H)], W, H


# --- modeles ---------------------------------------------------------------------------------------------------------------
class Ids:
    def __init__(self):
        self.n = 0

    def __call__(self):
        self.n += 1
        return str(self.n)


def quad(nid, name, pos, size, upx, normal):
    return {"id": nid(), "name": name, "position": {"x": round(pos[0], 3), "y": round(pos[1], 3), "z": round(pos[2], 3)},
            "orientation": {"x": 0, "y": 0, "z": 0, "w": 1},
            "shape": {"type": "quad", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": upx, "y": upx, "z": 1},
                      "settings": {"size": {"x": size[0], "y": size[1]}, "normal": normal},
                      "textureLayout": {"front": {"offset": {"x": 0, "y": 0}, "mirror": {"x": False, "y": False}, "angle": 0}},
                      "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "fullbright"},
            "children": []}


def root(nid, children):
    return {"nodes": [{"id": nid(), "name": "Plaque", "position": {"x": 0, "y": 0, "z": 0},
                       "orientation": {"x": 0, "y": 0, "z": 0, "w": 1},
                       "shape": {"type": "none", "offset": {"x": 0, "y": 0, "z": 0}, "stretch": {"x": 1, "y": 1, "z": 1},
                                 "settings": {"isPiece": True}, "textureLayout": {}, "unwrapMode": "custom", "visible": True,
                                 "doubleSided": False, "shadingMode": "flat"},
                       "children": children}], "lod": "off"}


def slot_model(x, y, size, upx):
    """Deux carres : face avant (+Z) a x, face arriere (-Z) a -x (lu dans le bon ordre de dos)."""
    nid = Ids()
    return root(nid, [quad(nid, "Avant", (x, y, DEPTH), size, upx, "+Z"),
                      quad(nid, "Arriere", (-x, y, -DEPTH), size, upx, "-Z")])


def k_name(k):
    return ("m%02d" % -k) if k < 0 else ("p%02d" % k)


def main():
    # lettres
    masks = rasterize()
    n = 0
    for cname, col in COLORS.items():
        d = os.path.join(OUT, "Glyphes", cname)
        os.makedirs(d, exist_ok=True)
        for ch, mask in masks.items():
            img, W, H = pad32(glyph(mask, col))
            png.write(os.path.join(d, "U%04X.png" % ord(ch)), W, H, img)
            n += 1
    # emplacements de lettres
    for r, y in enumerate(ROW_Y):
        for k in range(-(MAX_CHARS - 1), MAX_CHARS):
            write_json(os.path.join(OUT, "Lettres", "R%d_%s.blockymodel" % (r, k_name(k))),
                       slot_model(k * ADVANCE / 2.0, y, (GW, GH), UPX))
    # emblemes
    for name, img in {**EM.emblems(), **IP.icons()}.items():
        os.makedirs(os.path.join(OUT, "Emblemes"), exist_ok=True)
        png.write(os.path.join(OUT, "Emblemes", name + ".png"), 64, 64, img)
    for r, y in enumerate(ROW_Y):
        ey = y + GH * UPX / 2.0 + EMBLEM_GAP + 32 * EMBLEM_UPX
        for pos, x in EMBLEM_X.items():
            write_json(os.path.join(OUT, "Emblemes", "E%d_%s.blockymodel" % (r, pos)), slot_model(x, ey, (64, 64), EMBLEM_UPX))
    # porteur : un noeud vide
    nid = Ids()
    write_json(os.path.join(OUT, "Base.blockymodel"), root(nid, []))
    png.write(os.path.join(OUT, "Base.png"), 32, 32, [[[0, 0, 0, 0]] * 32 for _ in range(32)])
    write_json(os.path.join(RES, "Server", "Models", "Eldanior", "Eldanior_Plaque_Nom.json"), {
        "$Comment": "Porteur de la plaque de nom 3D (gen_plaque_nom.py, social/plaque/PlaqueNom) : lettres et emblemes en attachements.",
        "Model": "NPC/Eldanior/Plaque/Base.blockymodel",
        "Texture": "NPC/Eldanior/Plaque/Base.png",
        "EyeHeight": 0.5,
        "HitBox": {"Min": {"X": -1.5, "Y": 2.05, "Z": -0.02}, "Max": {"X": 1.5, "Y": 2.8, "Z": 0.02}},
    })
    print("%d lettres (%d caracteres x %d couleurs), %d emplacements, emblemes ecrits"
          % (n, len(masks), len(COLORS), 2 * (2 * MAX_CHARS - 1)))
    if PREVIEW:
        preview(masks)


def preview(masks):
    """Rendu a plat, de face, x3 : deux plaques de joueurs, trois de PNJ."""
    em = {**EM.emblems(), **IP.icons()}
    k = 3
    W, H = 420, 180                            # unites du monde montrees : PNJ en bas, joueurs en haut
    canvas = [[[86, 120, 170, 255] for _ in range(W * k)] for _ in range(H * k)]

    def blit(img, cx, cy, upx):
        h, w = len(img), len(img[0])
        for y in range(h):
            for x in range(w):
                if img[y][x][3]:
                    x0 = int((cx + (x - w / 2) * upx) * k + W * k / 2)
                    x1 = int((cx + (x + 1 - w / 2) * upx) * k + W * k / 2)
                    y0 = int(H * k - (cy + (h / 2 - y) * upx) * k)
                    y1 = int(H * k - (cy + (h / 2 - y - 1) * upx) * k)
                    for yy in range(y0, max(y1, y0 + 1)):
                        for xx in range(x0, max(x1, x0 + 1)):
                            if 0 <= yy < H * k and 0 <= xx < W * k:
                                canvas[yy][xx] = img[y][x][:3] + [255]

    def line(segs, row, off, dy):
        text = "".join(t for t, _ in segs)
        n, i = len(text), 0
        for t, c in segs:
            for ch in t:
                if ch != " " and ch in masks:
                    blit(glyph(masks[ch], COLORS[c]), off + (2 * i - (n - 1)) * ADVANCE / 2, ROW_Y[row] - 120 + dy, UPX)
                i += 1

    def plate(off, dy, segs1, title, ems):
        top = 1 if title else 0
        line(segs1, top, off, dy)
        if title:
            line([title], 0, off, dy)
        ey = ROW_Y[top] + GH * UPX / 2.0 + EMBLEM_GAP + 32 * EMBLEM_UPX - 120 + dy
        xs = {1: [0.0], 2: [EMBLEM_X["G"], EMBLEM_X["D"]], 3: [EMBLEM_X["L"], 0.0, EMBLEM_X["R"]]}.get(len(ems), [])
        for name, x in zip(ems, xs):
            blit(em[name], off + x, ey, EMBLEM_UPX)

    # joueurs (en haut)
    plate(-100, 90, [("[Lames d'Argent] ", "Guilde"), ("Shinoo_", "Nom")], ("<Dieu de la Guerre>", "Legendaire"), ["Guerrier", "Noble"])
    plate(110, 90, [("Kaito Luo", "Nom")], ("<Aventurier [C]>", "Epique"), ["Mage"])
    # PNJ (en bas, 2026-12-08)
    plate(-135, 0, [("Hiroshi Luo", "Nom")], ("<Maître forgeron>", "Metier"), ["Pnj_Quete", "Pnj_Bourse", "Pnj_Atelier"])
    plate(0, 0, [("Aldric Valmont", "Nom")], ("<Banquier>", "Metier"), ["Pnj_Banque"])
    plate(135, 0, [("Mira", "Nom")], ("<Habitant>", "Metier"), ["Pnj_Discuter"])
    png.write(PREVIEW, W * k, H * k, canvas)
    print("apercu :", PREVIEW)


main()
