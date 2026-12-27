"""Manuels des maisons nobles (2026-12-15, docs/plan-familles.md) : un livre par maison hors Empire Luo, qui enseigne la
rune de la maison (scripts/runes/familles/maisons.py). Objet Eldanior_Mouvement_<Maison>_01 : meme lecture que les manuels
de famille du Clan Luo (Root_Luo_Manuel_Lecture -> LuoManuelApprendre, FamilyMovements.java), meme geometrie et meme modele
que les manuels secrets (BOOK_MODEL de gen_voie_martiale_objets.py) ; seule la texture change, en livre d'heures occidental :
plats de cuir a la couleur de la maison, double filet et coins d'or, armoiries au centre, nerfs dores au dos, tranches dorees,
pages a lignes d'encre et lettrine rouge, signet de soie aux couleurs de la maison.

Remis une fois a l'entree dans la maison (LuoManuels.welcome) ; lisible par les seuls membres. Jamais de butin ni de recette.
Ne touche a aucun fichier du Clan Luo.

Usage : python3 scripts/familles/gen_manuels_maisons.py [src/main/resources] [dossier_apercu]
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import gen_voie_martiale_objets as V  # noqa: E402  (lit sys.argv[1:3] : memes arguments)

K, png, familles = V.K, V.png, V.familles

# maison -> (nom de la rune, cle de la rune) ; a garder en accord avec FamilyMovements.java et maisons.py
HOUSES = {
    "Eldanior": ("Édit de la Couronne", "EditCouronne"),
    "Runkandel": ("Lame d'Aura Céleste", "LameAuraCeleste"),
    "Zippel": ("Orbes des Sources", "OrbesSources"),
    "Valmontis": ("Tribut du Marquis", "TributMarquis"),
    "Ironveil": ("Voile de Fer", "VoileDeFer"),
    "Warbane": ("Cri des Cent Lames", "CriCentLames"),
    "Frostguard": ("Rempart de Givre", "RempartDeGivre"),
    "Spellweave": ("Fils d'Arcane", "FilsArcane"),
    "Goldcrest": ("Lettre de Crédit", "LettreDeCredit"),
    "Silkroad": ("Route de la Soie", "RouteDeLaSoie"),
}
QUALITY, ITEM_LEVEL = "Epic", 40
FOLDER = "Items/Eldanior/Maisons/Manuels"
PAPER, INK, RUBRIC = V.PAPER, V.INK, (168, 30, 28)
GOLD, GOLD_LIGHT, GOLD_DARK = familles.GOLD, familles.GOLD_LIGHT, familles.GOLD_DARK


def family(fid):
    for f in familles.FAMILIES:
        if f[0] == fid:
            return f
    raise SystemExit("Famille inconnue : " + fid)


def leather(w, h, c, seed):
    """Cuir : grain fin et marbrure douce."""
    img = K.canvas(w, h, c)
    for y in range(h):
        for x in range(w):
            k = 0.86 + 0.2 * K.noise(x * 0.35 + seed, y * 0.35) + 0.06 * K.noise(x * 1.7 + seed * 3, y * 1.7)
            for i in range(3):
                img[y][x][i] *= k
    return img


def page(w, h, seed, rubric):
    """Page imprimee : lignes d'encre horizontales en deux blocs, lettrine rouge en tete."""
    img = K.canvas(w, h, PAPER)
    for y in range(h):
        for x in range(w):
            k = 0.95 + 0.07 * K.noise(x * 0.3 + seed, y * 0.3)
            for i in range(3):
                img[y][x][i] *= k
    n = seed
    y = 5
    while y < h - 4:
        n = (n * 1103515245 + 12345) & 0x7fffffff
        x0 = 4 if not (rubric and y < 12) else 10
        x1 = w - 4 - (n % 6 if y > h - 10 else 0)
        K.rect(img, x0, y, x1, y + 1, INK, 0.55 + 0.25 * ((n >> 3) % 2))
        y += 3 if (n % 9) else 5                                         # paragraphes
    if rubric:
        K.rect(img, 4, 5, 9, 11, RUBRIC, 0.95)                          # lettrine
        K.rect(img, 5, 6, 8, 10, V.shade(RUBRIC, 1.3), 0.6)
    return img


def cover_paint(color, arms_img, outer):
    def paint(face, w, h, seed):
        if face in ("top", "bottom") and face != outer:                 # interieur : page imprimee, visible livre ouvert
            img = page(w, h, seed + 7, face == "bottom")
            K.rect(img, 0, 0, 2, h, V.shade(color, 0.8))                   # contregarde de cuir le long du dos
            return K.finish(img, face, edges=False)
        if face in ("top", "bottom"):                                   # plat de cuir
            img = leather(w, h, color, seed)
            K.rect(img, 0, 0, w, 1, V.shade(color, 0.6))
            K.rect(img, 0, h - 1, w, h, V.shade(color, 0.6))
            K.rect(img, w - 1, 0, w, h, V.shade(color, 0.6))
            for inset, c in ((2, GOLD), (4, GOLD_DARK)):                 # double filet d'or
                K.rect(img, inset, inset, w - inset, inset + 1, c)
                K.rect(img, inset, h - inset - 1, w - inset, h - inset, c)
                K.rect(img, inset, inset, inset + 1, h - inset, c)
                K.rect(img, w - inset - 1, inset, w - inset, h - inset, c)
            for cx, cy in ((0, 0), (w - 5, 0), (0, h - 5), (w - 5, h - 5)):   # coins de laiton
                K.rect(img, cx, cy, cx + 5, cy + 5, GOLD_DARK)
                K.rect(img, cx + 1, cy + 1, cx + 4, cy + 4, GOLD)
                K.put(img, cx + 2, cy + 2, GOLD_LIGHT)
            V.stamp(img, arms_img, w * 0.52, h * 0.5)                    # armoiries de la maison
            return K.finish(img, face, edges=False)
        img = K.canvas(w, h, PAPER)                                     # tranches dorees
        for y in range(h):
            for x in range(w):
                g = GOLD if (y + x // 5) % 2 else V.shade(GOLD, 0.88)
                img[y][x][0], img[y][x][1], img[y][x][2] = g
        K.rect(img, 0, 0, w, 1, V.shade(color, 0.8))
        K.rect(img, 0, h - 1, w, h, V.shade(color, 0.8))
        return K.finish(img, face, edges=False)
    return paint


def spine_paint(color):
    def paint(face, w, h, seed):
        img = leather(w, h, V.shade(color, 0.85), seed)
        n = 5                                                           # nerfs dores en travers du dos
        for i in range(n):
            if face in ("left", "right", "front", "back"):
                cx = int((i + 0.5) * w / n)
                K.rect(img, cx - 1, 0, cx + 1, h, GOLD)
                K.rect(img, cx, 0, cx + 1, h, GOLD_DARK)
            else:
                cy = int((i + 0.5) * h / n)
                K.rect(img, 0, cy, w, cy + 1, GOLD)
        return K.finish(img, face, edges=False)
    return paint


def ribbon(w, h, color):
    img = K.canvas(w, h, V.shade(color, 1.25))
    for y in range(h):
        for x in range(w):
            a = 1.0 if abs(x - w / 2.0) < 2 else 0.0                    # ruban de soie, bout en queue d'aronde
            if y > h * 0.85 and abs(x - w / 2.0) < (y - h * 0.85) * 0.8:
                a = 0.0
            img[y][x][3] = int(255 * a)
            if a:
                k = 0.85 + 0.25 * ((x + y) % 2)
                for i in range(3):
                    img[y][x][i] *= k
    return img


def build(color, arms_img, seed):
    """Geometrie identique a gen_voie_martiale_objets.build_book (meme atlas, meme modele)."""
    D, m = V.D, K.Model("Manuel_Luo")
    bot_p, top_p = cover_paint(color, arms_img, "bottom"), cover_paint(color, arms_img, "top")
    page_w, page_h = 18 * D, 26 * D
    w1 = {"x": 0, "y": 0, "z": 0, "w": -1}
    bot = V.boxn(m, "Book-Bot", {"x": 3, "y": 0, "z": 0}, (20, 4, 26), {"x": 7, "y": -2, "z": 0}, bot_p)
    bot["children"] = [
        V.quadn(m, "Bookmark", {"x": 1, "y": 1, "z": 13}, ribbon(7 * D, 10 * D, color), {"x": 0, "y": -5, "z": 0},
                {"x": -0.608761, "y": 0, "z": 0, "w": 0.793353}, "+Z"),
        V.quadn(m, "Page-Bot", {"x": -7, "y": 2.1, "z": 0}, page(page_w, page_h, seed + 1, False), {"x": 8, "y": 0, "z": 0}, w1, "-Y"),
    ]
    top = V.boxn(m, "Book-Top", {"x": 3, "y": 0, "z": 0}, (20, 4, 26), {"x": 7, "y": 2, "z": 0}, top_p)
    top["children"] = [V.quadn(m, "Page-Top", {"x": -7, "y": -2.1, "z": 0}, page(page_w, page_h, seed + 2, True),
                               {"x": 8, "y": 0, "z": 0}, w1, "-Y")]
    handle = V.boxn(m, "Handle", {"x": -2, "y": 0, "z": -8}, (6, 9, 27), {"x": 0, "y": -2, "z": 0}, spine_paint(color),
                    q={"x": 0.5, "y": -0.5, "z": 0.5, "w": 0.5})
    handle["children"] = [bot, top]
    origin_item = V.empty(m, "Origin_Item", {"x": 0, "y": -9.192388, "z": 0.707107}, {"x": -0.382683, "y": 0, "z": 0, "w": 0.92388}, [handle])
    origin_proj = V.empty(m, "Origin_Projectile", {"x": 2, "y": 7, "z": 14}, {"x": 0.382683, "y": 0, "z": 0, "w": 0.92388}, [origin_item])
    root = V.empty(m, "R-Attachment", {"x": -2, "y": 13, "z": -8}, dict(K.ID_Q), [origin_proj])
    return {"nodes": [root], "lod": "auto"}, m


def main():
    ref_layout = V.layout_key(V.build_book(V.BOOKS[0][4], 31)[0])
    os.makedirs(os.path.join(V.COMMON, FOLDER), exist_ok=True)
    previews = []
    for i, (fid, (name, key)) in enumerate(HOUSES.items()):
        _, label, color, kind = family(fid)
        arms_img = familles.arms(color, kind, 18, px=64)
        tree, m = build(color, arms_img, 401 + i * 19)
        if V.layout_key(tree) != ref_layout:
            raise SystemExit("La disposition de l'atlas differe du manuel secret pour " + fid)
        w, h, tex = m.texture()
        item_id = "Eldanior_Mouvement_%s_01" % fid
        tex_rel, icon_rel = "%s/%s_Texture.png" % (FOLDER, item_id), "Icons/ItemsGenerated/%s.png" % item_id
        png.write(os.path.join(V.COMMON, tex_rel), w, h, tex)
        png.write(os.path.join(V.COMMON, icon_rel), 64, 64, V.icon(tree, tex))
        V.write_json(os.path.join(V.SERVER, "Item", "Items", "Eldanior", fid, item_id + ".json"), {
            "$Comment": "Manuel de la maison " + fid + " (rune de famille), genere par scripts/familles/gen_manuels_maisons.py. "
                        "Maintenir le clic droit : lecture, puis LuoManuelApprendre (FamilyMovements.java) enseigne Rune_" + key + ".",
            "TranslationProperties": {
                "Name": "Manuel de la maison " + label + " — " + name,
                "Description": "Manuel de la maison " + label + " : il enseigne la rune de la maison, " + name + ". Maintenez le "
                               "clic droit pour le lire et apprendre la rune (membres de la maison seulement, toutes classes). "
                               "Le manuel se consume une fois lu."},
            "Categories": [familles.category(fid)], "Quality": QUALITY, "ItemLevel": ITEM_LEVEL,
            "Model": V.BOOK_MODEL, "Texture": tex_rel, "Icon": icon_rel, "PlayerAnimationsId": V.ANIM_SET,
            "IconProperties": {"Scale": 0.6, "Rotation": [0, 0, 0], "Translation": [0, -4]},
            "Interactions": {"Secondary": "Root_Luo_Manuel_Lecture"},
            "Tags": {"Type": ["Item"]}, "ItemSoundSetId": "ISS_Weapons_Books", "MaxStack": 1, "DropOnDeath": False,
            "Scale": 1.0,
        })
        if V.PREVIEW:
            previews.append(V.icon(tree, tex, 256, -30, 24))
            previews.append(V.icon(tree, tex, 256, 150, -24))
    if V.PREVIEW and previews:
        os.makedirs(V.PREVIEW, exist_ok=True)
        cols = 4
        rows = (len(previews) + cols - 1) // cols
        sheet = K.canvas(256 * cols, 256 * rows, (40, 40, 46))
        for n, img in enumerate(previews):
            ox, oy = (n % cols) * 256, (n // cols) * 256
            for y in range(256):
                for x in range(256):
                    p = img[y][x]
                    if p[3]:
                        sheet[oy + y][ox + x] = list(p[:3]) + [255]
        png.write(os.path.join(V.PREVIEW, "manuels_maisons.png"), 256 * cols, 256 * rows, sheet)
    print("Manuels des maisons : %d objets." % len(HOUSES))


if __name__ == "__main__":
    main()
