"""Bannieres de metier : une par metier d'artisan (ateliers/Profession.java), pour signaler un atelier ou une echoppe.

BANNIERES SUR PIED, a poser au sol (2026-12-09, demande de l'utilisateur : « des bannieres a poser au sol », jamais sur
les etablis). Le tissu est celui des bannieres de famille (scripts/familles/gen_bannieres.py, importe) : trois pans
Cloth/Cloth2/Cloth3 que l'animation vanilla Banner_Swing fait osciller, champ a la couleur du metier, bordure, chevrons
et losange d'or, et a la place des armoiries un medaillon d'or portant l'outil ou le produit du metier (icone du jeu).
Il pend d'une traverse a embouts d'or fixee devant une hampe de bois plantee dans un pied en croix (socle + pattes),
coiffee d'un pommeau et d'une pointe d'or. Un seul modele partage (Blocks/Eldanior/Banniere_Pied.blockymodel), une
texture par metier ; hitbox Eldanior_Banniere_Pied (pied + hampe, ~4,4 blocs de haut).

Usage : python3 scripts/ateliers/gen_bannieres_metiers.py <src/main/resources> [dossier_apercu]
"""
import os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "..")
sys.path.insert(0, os.path.join(HERE, "..", "familles"))
import gen_bannieres as G  # noqa: E402  (lit sys.argv : memes arguments)
import blocky_kit as BK  # noqa: E402  (rendu a tampon de profondeur, pour l'icone et l'apercu)
from gen_bannieres import K, png, blason, GOLD, GOLD_DARK, GOLD_LIGHT  # noqa: E402

VANILLA_ICONS = os.path.expanduser("~/Desktop/Assets Hytale/Common/Icons/ItemsGenerated")
MOD_ICONS = os.path.join(G.COMMON, "Icons", "ItemsGenerated")
ITEM_PREFIX = "Eldanior_Banniere_Metier_"

# id, libelle, couleur du champ, icone de l'embleme (objet du jeu ou du mod)
METIERS = [
    ("Charpenterie", "Charpenterie", (150, 108, 40), "Tool_Hatchet_Iron"),
    ("Forge", "Forge", (142, 35, 35), "Tool_Hammer_Iron"),
    ("Cuisine", "Cuisine", (196, 102, 28), "Food_Bread"),
    ("Cuir", "Travail du cuir", (110, 68, 38), "Ingredient_Leather_Medium"),
    ("Couture", "Couture", (106, 61, 143), "Tool_Shears_Basic"),
    ("Maconnerie", "Maçonnerie", (88, 98, 112), "Tool_Pickaxe_Iron"),
    ("Ebenisterie", "Ébénisterie", (40, 104, 98), "Furniture_Village_Chair"),
    ("Alchimie", "Alchimie", (52, 128, 66), "Potion_Health"),
    ("Jardinage", "Jardinage", (112, 140, 40), "Plant_Sapling_Oak"),
    ("Peche", "Pêche", (38, 90, 150), "Food_Fish_Raw"),
    ("Arcanes", "Arcanes", (58, 47, 143), "Weapon_Staff_Crystal_Flame"),
    ("ForgeDivine", "Forge divine", (226, 216, 190), "Ingredient_Bar_Divin"),
]

MED = 76                                  # diametre du medaillon, px
ICON = 54                                 # plus grand cote de l'embleme dans le medaillon
PARCHMENT = (232, 218, 184)


def icon_image(name):
    for folder in (MOD_ICONS, VANILLA_ICONS):
        path = os.path.join(folder, name + ".png")
        if os.path.exists(path):
            w, h, px = png.read(path)
            return px
    raise SystemExit("icone introuvable : " + name)


def medallion(color, icon_name):
    """Disque d'or cercle, fond plus sombre que le champ, embleme du metier au centre."""
    dark = blason.mix(PARCHMENT, color, 0.18)           # fond clair : outils sombres comme clairs restent lisibles
    img = [[[0, 0, 0, 0] for _ in range(MED)] for _ in range(MED)]
    c = (MED - 1) / 2.0
    for y in range(MED):
        for x in range(MED):
            r = ((x - c) ** 2 + (y - c) ** 2) ** 0.5
            if r > c + 0.5:
                continue
            if r > c - 1.2:
                p = G.LINE
            elif r > c - 3.5:
                p = GOLD_LIGHT if (y - c) < -(x - c) * 0.3 else GOLD
            elif r > c - 5:
                p = GOLD_DARK
            elif r > c - 6:
                p = blason.mix(dark, (0, 0, 0), 0.4)
            else:
                k = 0.9 + 0.12 * (1 - r / c)              # leger bombe au centre
                p = [min(255, v * k) for v in dark]
            img[y][x] = list(p) + [255]
    src = icon_image(icon_name)
    ys = [y for y, row in enumerate(src) if any(p[3] > 0 for p in row)]
    xs = [x for x in range(len(src[0])) if any(row[x][3] > 0 for row in src)]
    src = [row[xs[0]:xs[-1] + 1] for row in src[ys[0]:ys[-1] + 1]]      # icone rognee a son contenu
    k = ICON / float(max(len(src), len(src[0])))
    iw, ih = max(1, round(len(src[0]) * k)), max(1, round(len(src) * k))
    icon = blason.shrink(src, iw, ih) if k < 1 else [[src[int(j / k)][int(i / k)] for i in range(iw)] for j in range(ih)]
    ox, oy = (MED - iw) // 2, (MED - ih) // 2
    for j in range(ih):
        for i in range(iw):
            p = icon[j][i]
            if p[3] <= 0:
                continue
            a = p[3] / 255.0
            q = img[oy + j][ox + i]
            img[oy + j][ox + i] = [q[k] * (1 - a) + p[k] * a for k in range(3)] + [255]
    return img


# Banniere sur pied -------------------------------------------------------------------------------------------------
MODEL = "Blocks/Eldanior/Banniere_Pied.blockymodel"
HITBOX = "Eldanior_Banniere_Pied"
BEAM_Y = 118                              # traverse ; le tissu pend de 117 a ~23 (gland compris) : le pied reste visible
BEAM_Z = 5                                # traverse et tissu devant la hampe (face avant = +z, comme les etablis)
POLE_TOP = 126


def pole_paint(face, w, h, seed):
    """Bois de la hampe et du pied : fil dans la longueur de la piece."""
    import math, random
    rnd = random.Random(seed)
    img = [[[0, 0, 0, 255] for _ in range(w)] for _ in range(h)]
    along_y = h >= w
    for y in range(h):
        for x in range(w):
            u, v = (x, y) if along_y else (y, x)
            grain = 0.5 + 0.5 * math.sin(u * 0.9 + math.sin(v * 0.18 + seed) * 1.8)
            c = blason.mix(G.WOOD_DARK, G.WOOD_LIGHT, 0.25 + 0.5 * grain)
            edge = min(x, w - 1 - x) if along_y else min(y, h - 1 - y)
            c = G.shade(c, 0.78 if edge == 0 else 1.0)
            img[y][x] = G.shade(c, 1.0 + (rnd.random() - 0.5) * 0.08) + [255]
    return img


def build_pied(color, mid):
    model = K.Model("banniere_pied")
    full = G.cloth(color, mid)
    slices, top = [], 0
    for n in G.PANELS:
        slices.append(full[top:top + n * G.D])
        top += n * G.D
    panels = []
    for i, (n, img) in enumerate(zip(G.PANELS, slices)):
        q = K.quad(model, "Tissu%d" % (i + 1), (0, -n / 2.0, 0), img)
        q["shape"]["shadingMode"] = "standard"
        panels.append(q)
    cloth3 = G.hinge(model, "Cloth3", (0, -G.PANELS[1], 0), [panels[2]])
    cloth2 = G.hinge(model, "Cloth2", (0, -G.PANELS[0], 0), [panels[1], cloth3])
    cloth1 = G.hinge(model, "Cloth", (0, -1, 0), [panels[0], cloth2])
    beam = K.box(model, "Beam", (0, BEAM_Y, BEAM_Z), (40, 6, 6), G.beam_paint)
    beam["children"] = [K.box(model, "Embout_E", (22, 0, 0), (4, 4, 4), G.finial_paint),
                        K.box(model, "Embout_O", (-22, 0, 0), (4, 4, 4), G.finial_paint),
                        cloth1]
    gold = G.finial_paint
    nodes = [
        K.box(model, "Patte_X", (0, 1.5, 0), (28, 3, 5), pole_paint),
        K.box(model, "Patte_Z", (0, 1.5, 0), (5, 3, 28), pole_paint),
        K.box(model, "Socle", (0, 4.5, 0), (10, 3, 10), pole_paint),
        K.box(model, "Bague_Bas", (0, 7, 0), (6, 2, 6), gold),
    ]
    for i, sgn in enumerate((1, -1)):                          # sabots d'or au bout des pattes
        nodes.append(K.box(model, "Sabot_X%d" % i, (sgn * 13, 1.5, 0), (3, 3.4, 6), gold))
        nodes.append(K.box(model, "Sabot_Z%d" % i, (0, 1.5, sgn * 13), (6, 3.4, 3), gold))
    seg = (POLE_TOP - 6) / 3.0
    for i in range(3):
        nodes.append(K.box(model, "Hampe%d" % (i + 1), (0, 6 + seg * (i + 0.5), 0), (4, seg, 4), pole_paint))
    nodes += [
        K.box(model, "Bague_Traverse", (0, BEAM_Y, 0), (6, 8, 6), gold),
        K.box(model, "Pommeau", (0, POLE_TOP + 3, 0), (7, 6, 7), gold),
        K.box(model, "Pointe", (0, POLE_TOP + 9, 0), (3, 6, 3), gold),
        K.box(model, "Pointe2", (0, POLE_TOP + 13, 0), (1.4, 2.6, 1.4), gold),
        beam,
    ]
    w, h, tex = model.texture()
    return {"nodes": nodes, "lod": "auto"}, (w, h, tex)


def render(model, tex, size, yaw, pitch):
    root = {"id": "r", "name": "r", "position": BK.vec((0, 0, 0)), "orientation": BK.ID_Q,
            "shape": {"type": "none", "offset": BK.vec((0, 0, 0)), "stretch": {"x": 1, "y": 1, "z": 1}, "settings": {},
                      "textureLayout": {}}, "children": model["nodes"]}
    return BK.render_node(root, tex, size, yaw, pitch, margin=0.03)


HITBOX_JSON = {"Boxes": [
    {"Min": {"X": 0.06, "Y": 0.0, "Z": 0.06}, "Max": {"X": 0.94, "Y": 0.2, "Z": 0.94}},
    {"Min": {"X": 0.36, "Y": 0.2, "Z": 0.36}, "Max": {"X": 0.64, "Y": 4.4, "Z": 0.64}},
    {"Min": {"X": 0.0, "Y": 0.7, "Z": 0.55}, "Max": {"X": 1.0, "Y": 3.8, "Z": 0.78}},
]}


def item(mid, label, color):
    hexa = "#%02x%02x%02x" % tuple(int(v) for v in color)
    data = G.item(mid, label, color)
    data["TranslationProperties"] = {
        "Name": "Bannière de métier - " + label,
        "Description": "Bannière des artisans du métier : " + label + ". Signale un atelier ou une échoppe. "
                       "Bannière sur pied : se pose au sol, haute de quatre blocs et demi."}
    data["Categories"] = ["Eldanior_System.Autres", "Furniture.Signs"]
    data["Icon"] = "Icons/ItemsGenerated/%s%s.png" % (ITEM_PREFIX, mid)
    data["BlockType"]["CustomModelTexture"] = [{"Texture": "Blocks/Eldanior/Banniere_Metier_%s_Texture.png" % mid, "Weight": 1}]
    data["BlockType"]["ParticleColor"] = hexa
    data["BlockType"]["TextureComputedColor"] = hexa
    data["BlockType"]["CustomModel"] = MODEL
    data["BlockType"]["Support"] = {"Down": [{"FaceType": "Full"}]}          # posee au sol, plus au mur
    data["BlockType"]["HitboxType"] = HITBOX
    data["BlockType"]["BlockParticleSetId"] = "Wood"
    data["IconProperties"] = {"Rotation": [0, 0, 0], "Scale": 0.25, "Translation": [0, 0]}
    return data


def main():
    block_dir = os.path.join(G.COMMON, "Blocks", "Eldanior")
    item_dir = os.path.join(G.SERVER, "Item", "Items", "Furniture", "Eldanior", "Bannieres_Metier")
    shared = None
    for mid, label, color, icon in METIERS:
        G.arms = lambda col, kind, width, px=48, _i=icon: medallion(col, _i)   # le tissu pose l'embleme a la place de l'ecu
        model, (w, h, tex) = build_pied(color, mid)
        if shared is None:
            shared = model
            G.write_json(os.path.join(G.COMMON, *MODEL.split("/")), model)
            G.write_json(os.path.join(G.SERVER, "Item", "Block", "Hitboxes", "Furniture", HITBOX + ".json"), HITBOX_JSON)
        assert model == shared, "la disposition de l'atlas a change d'un metier a l'autre"
        png.write(os.path.join(block_dir, "Banniere_Metier_%s_Texture.png" % mid), w, h, tex)
        png.write(os.path.join(MOD_ICONS, "%s%s.png" % (ITEM_PREFIX, mid)), 64, 64, BK.downscale(render(model, tex, 256, 20, 8), 4))
        G.write_json(os.path.join(item_dir, ITEM_PREFIX + mid + ".json"), item(mid, label, color))
        if G.PREVIEW:
            os.makedirs(G.PREVIEW, exist_ok=True)
            png.write(os.path.join(G.PREVIEW, "metier_%s.png" % mid), 256, 256, BK.downscale(render(model, tex, 768, 25, 10), 3))
        print("%-13s texture %dx%d" % (mid, w, h))


if __name__ == "__main__":
    main()
