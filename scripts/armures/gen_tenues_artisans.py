"""Tenues simples des PNJ Artisans (ateliers/Atelier, 2026-12-07) : une tenue de travail par atelier, 4 pieces chacune.

  Scierie      Scieur              bonnet de laine vert, chemise a carreaux rouges, bretelles, gants de cuir, hachette
  Fonderie     Fondeur             bandana et lunettes de fonte, chemise de suie, grand tablier de cuir brule, gantelets
  Forge        Armurier            bandeau de cuir, tunique gris-bleu, tablier clouté, marteau et tenailles, brassards
  Cuisine      Cuisinier           toque, veste blanche croisee, foulard rouge, tablier blanc, louche, pantalon pied-de-poule
  Tannerie     Tanneur             chapeau de feutre bas, chemise ecrue, tablier tache, longs gants, grattoir
  Sellerie     Sellier             casquette plate, chemise creme, gilet de cuir fin, ceinture a alenes, bottes de cavalier
  Tissage      Tisserand           fichu bleu clair, tunique de laine bleue, ceinture tressee, bobines de fil
  Couture      Tailleur            beret bordeaux, chemise blanche, gilet bordeaux, ruban metre, pelote d'epingles
  Charpente    Charpentier         grand feutre rond, chemise olive, gilet de toile, ceinture a outils (marteau, scie)
  Maconnerie   Tailleur de pierre  calot gris, tunique poussiereuse, tablier de toile, maillet, genouilleres
  Ferronnerie  Ferronnier          calotte de cuir, chemise noire, tablier aux rivets de cuivre, chaine, gants
  Ebenisterie  Ebeniste            casquette brune, crayon a l'oreille, chemise creme, tablier vert, metre pliant
  Alchimie     Alchimiste          capuche violette et lunettes, robe violette, ceinture a fioles
  Jardin       Jardinier           chapeau de paille, chemise, salopette verte, secateur, gants de jardin
  Pecherie     Pecheur             suroit jaune, cire jaune, bottes hautes
  Arcanes      Arcaniste           chapeau pointu etoile, robe bleu nuit etoilee, grimoire a la ceinture

Port des PNJ seulement : qualite Commune, pas de recette, pas de butin. IDs Armor_Artisan_<Atelier>_<Piece> (Atelier.armor()),
modeles sous Items/Armors/Artisans/<Atelier>, items sous Armor/Artisans. Memes regles que gen_forgeron_luo (2 px par unite).

Usage : python3 scripts/armures/gen_tenues_artisans.py <src/main/resources> [dossier_apercu] [Scierie,Forge,...]
        (le 3e argument limite la generation, et les apercus, a quelques tenues)
"""
import sys

import gen_kimono as gk
from armor_kit import *  # noqa: F401,F403
from armor_kit import write_sets, coplanar_report

RES, PREVIEW = gk.RES, gk.PREVIEW
ONLY = set(sys.argv[3].split(",")) if len(sys.argv) > 3 else None

# ---------------------------------------------------------------------------------------------------------------------
# Peintures
WHITE, CREAM, ECRU = (236, 234, 226), (226, 212, 180), (200, 186, 156)
BLACK, SOOT = (36, 34, 38), (78, 76, 80)
HIDE, HIDE_DARK, HIDE_LIGHT = (110, 70, 42), (58, 36, 22), (156, 108, 66)
TAN = (176, 128, 80)
IRON, IRON_DARK, COPPER, SILVER = (120, 122, 130), (58, 60, 66), (196, 116, 64), (198, 204, 214)
WOOD, WOOD_DARK = (142, 100, 60), (90, 60, 36)


def dk(c, k=0.6):
    return tuple(int(v * k) for v in c)


def lt(c, t=0.35):
    return mix(c, (255, 255, 255), t)


def fabric(c, fold=0.09):
    def paint(face, w, h, seed):
        return finish(cloth(w, h, c, seed, fold, 0.03), face)
    return paint


def knit(c):
    """Laine tricotee : cotes verticales."""
    def paint(face, w, h, seed):
        img = cloth(w, h, c, seed, 0.04, 0.03)
        for y in range(h):
            for x in range(0, w, 3):
                put(img, x, y, dk(c, 0.78))
        return finish(img, face)
    return paint


def plaid(base, dark, line):
    """Carreaux de bucheron : grands carreaux sombres croises, fil clair."""
    def paint(face, w, h, seed):
        img = cloth(w, h, base, seed, 0.06, 0.03)
        for y in range(h):
            for x in range(w):
                a, b = (x // 6) % 2, (y // 6) % 2
                if a and b:
                    img[y][x][:3] = list(dark)
                elif a or b:
                    img[y][x][:3] = list(mix(base, dark, 0.5))
                if x % 12 == 3 or y % 12 == 3:
                    img[y][x][:3] = list(mix(img[y][x][:3], line, 0.55))
        return finish(img, face)
    return paint


def checks(c1, c2, step=2):
    """Pied-de-poule simplifie (pantalon de cuisinier)."""
    def paint(face, w, h, seed):
        img = canvas(w, h, c1)
        for y in range(h):
            for x in range(w):
                if (x // step + y // step) % 2:
                    img[y][x][:3] = list(c2)
        return finish(img, face)
    return paint


def leather(c=HIDE, stains=0, rivets=None, stitches=True):
    """Cuir : grain, taches de travail, coutures claires, rivets facultatifs sur la face avant."""
    def paint(face, w, h, seed):
        img = cloth(w, h, c, seed, 0.1, 0.05)
        for k in range(stains * max(1, w * h // 120)):
            x, y = (seed * 31 + k * 17) % max(1, w), (seed * 13 + k * 29) % max(1, h)
            disc(img, x, y, 1.2 + (k % 3) * 0.6, dk(c, 0.7), 0.8)
        if stitches and face in ("front", "back") and w > 6 and h > 6:
            stitch_line(img, [(1, 1), (w - 2, 1)], lt(c, 0.3), 2)
            stitch_line(img, [(1, h - 2), (w - 2, h - 2)], lt(c, 0.3), 2)
        if rivets and face == "front" and w > 8:
            for x in range(3, w - 2, 6):
                for y in (3, h - 4):
                    put(img, x, y, rivets)
                    put(img, x + 1, y, lt(rivets, 0.3))
        return finish(img, face, edges=False)
    return paint


def canvas_p(c, dust=None):
    """Toile de travail : trame fine, poussiere ou taches eparses."""
    def paint(face, w, h, seed):
        img = cloth(w, h, c, seed, 0.07, 0.05)
        if dust:
            for y in range(h):
                for x in range(w):
                    n = fbm(x * 0.12 + seed, y * 0.12)
                    if n > 0.6:
                        img[y][x][:3] = list(mix(img[y][x][:3], dust, min(0.7, (n - 0.6) * 3)))
        return finish(img, face)
    return paint


def stars(c, star):
    def paint(face, w, h, seed):
        img = cloth(w, h, c, seed, 0.08, 0.03)
        for k in range(max(1, w * h // 70)):
            x, y = (seed * 37 + k * 23) % max(1, w), (seed * 11 + k * 41) % max(1, h)
            put(img, x, y, star)
            if k % 4 == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    put(img, x + dx, y + dy, star, 0.55)
        return finish(img, face)
    return paint


def straw():
    def paint(face, w, h, seed):
        img = canvas(w, h, STRAW)
        for y in range(h):
            for x in range(w):
                if (x + 2 * y) % 5 == 0:
                    img[y][x][:3] = list(STRAW_DARK)
                elif (2 * x - y) % 7 == 0:
                    img[y][x][:3] = list(STRAW_LIGHT)
        return finish(img, face)
    return paint


def oilskin(c):
    """Toile cirée : surface lisse, reflets en biais."""
    def paint(face, w, h, seed):
        img = cloth(w, h, c, seed, 0.12, 0.01)
        for y in range(h):
            for x in range(w):
                s = max(0.0, math.sin((x * 0.6 + y * 0.9 + seed) * 0.35)) ** 8
                img[y][x][:3] = list(mix(img[y][x][:3], lt(c, 0.6), s * 0.5))
        return finish(img, face)
    return paint


def wood(c=WOOD):
    def paint(face, w, h, seed):
        img = canvas(w, h, c)
        for y in range(h):
            for x in range(w):
                k = 1 + 0.12 * math.sin(y * 1.7 + fbm(x * 0.2, seed) * 4)
                img[y][x][:3] = [clamp(v * k) for v in c]
        return finish(img, face, edges=False)
    return paint


def glass(c):
    def paint(face, w, h, seed):
        img = canvas(w, h, c)
        if w > 1 and h > 1:
            put(img, 0, 0, lt(c, 0.7))
        return finish(img, face, edges=False)
    return paint


def trimmed(base, trim, bottom=2, top=0):
    """Ourlet colore en bas (et en haut) des faces laterales."""
    def paint(face, w, h, seed):
        img = base(face, w, h, seed)
        if face not in ("top", "bottom"):
            if bottom:
                band(img, h - bottom, h, trim)
            if top:
                band(img, 0, top, trim)
        return img
    return paint


def opened(base, inner, width=4, buttons=None, double=False):
    """Face avant ouverte (gilet, veste) : bande centrale d'une autre couleur, boutons de part et d'autre."""
    def paint(face, w, h, seed):
        img = base(face, w, h, seed)
        if face == "front":
            c0 = w // 2 - width // 2
            if inner:
                rect(img, c0, 0, c0 + width, h, inner)
            if buttons:
                xs = (c0 - 3, c0 + width + 2) if double else (c0 - 2,)
                for x in xs:
                    for y in range(3, h - 1, 5):
                        put(img, x, y, buttons)
                        put(img, x + 1, y, buttons)
        return img
    return paint


def seamed(base, buttons=None, placket=None):
    """Chemise : coutures de cote (faces avant et arriere), patte de boutonnage facultative."""
    def paint(face, w, h, seed):
        img = base(face, w, h, seed)
        if face in ("front", "back") and w > 8:
            c = dk(img[h // 2][2][:3], 0.78)
            for x in (1, w - 2):
                stitch_line(img, [(x, 1), (x, h - 1)], c, 2)
        if face == "front" and (buttons or placket) and w > 8:
            x0 = w // 2 - 1
            if placket:
                rect(img, x0, 0, x0 + 2, h, placket)
            if buttons:
                for y in range(3, h - 1, 5):
                    put(img, x0, y, buttons)
                    put(img, x0 + 1, y, buttons)
        return img
    return paint


def pants_p(base):
    """Pantalon : pli devant, couture de cote, poche en biais en haut, piqure de l'ourlet."""
    def paint(face, w, h, seed):
        img = base(face, w, h, seed)
        if face in ("top", "bottom") or w < 6:
            return img
        dark = dk(img[h // 2][w // 2][:3], 0.8)
        if face == "front":
            for y in range(h):
                put(img, w // 2, y, dark, 0.7)
            stroke(img, [(1, 1), (5, 6)], dark, 0.5)
        elif face in ("left", "right"):
            for y in range(h):
                put(img, w // 2, y, dark, 0.55)
        if h > 10:
            stitch_line(img, [(1, h - 3), (w - 2, h - 3)], dark, 2)
        return img
    return paint


def towel(face, w, h, seed):
    img = cloth(w, h, WHITE, seed, 0.1, 0.03)
    for y in range(h):
        if (y // 2) % 3 == 0:
            for x in range(w):
                img[y][x][:3] = [180, 40, 40]
    return finish(img, face)


# ---------------------------------------------------------------------------------------------------------------------
# Tete
def head_model(kids):
    m = Model("Head")
    return m, [piece(m, "Head", (0, 0, 0), kids(m))]


def crown(m, paint, top=16.5, bottom=6.5, w=32.5, d=31.0, z=0.0, name="Calotte"):
    return box(m, name, (0, (top + bottom) / 2, z), (w, top - bottom, d), paint)


def brim(m, paint, size, y=7.2, z=0.0, q=None, name="Bord"):
    return box(m, name, (0, y, z), (size[0], 1.5, size[1]), paint, **({"q": q} if q else {}))


def goggles(m, y, z, frame, lens):
    kids = []
    for side in (1, -1):
        nm = "Lunette" if side > 0 else "R-Lunette"
        kids.append(box(m, nm, (6 * side, y, z), (8, 6, 2.5), metal(frame)))
        kids.append(box(m, nm + "_Verre", (6 * side, y, z + 1.4), (6, 4, 1), glass(lens)))
    kids.append(box(m, "Lunettes_Pont", (0, y, z - 0.3), (4.5, 1.5, 1.5), metal(frame)))
    return kids


# ---------------------------------------------------------------------------------------------------------------------
# Torse : bassin > ventre > poitrine (bras), comme gen_forgeron_luo
def neck_band(m, paint):
    """Col : comme gk.neck_band, sans bas commun entre les cotes et la nuque."""
    side = box(m, "R-Col_Epaule", (-11, 12.1, -1), (4, 2.5, 19), paint)
    back = box(m, "Col_Nuque", (0, 12.8, -11.4), (25, 3.5, 3), paint)
    return sym(m, side) + [back]


def arm(m, paint, long=True, extra=(), roll=None):
    kids = [box(m, "R-Manche", (-1, 4, -1), (12.5, 13, 15.5), paint)]
    if long:
        kids.append(box(m, "R-Manche_Bas", (-1, -6, -1), (12, 12, 15), paint))
    elif roll:                                                             # manche courte retroussee
        kids.append(box(m, "R-Manche_Revers", (-1, -2.6, -1), (13.5, 2.5, 16.5), roll))
    return piece(m, "R-Arm", (-17, 0, 0), kids + list(extra(m) if callable(extra) else extra))


def torso(m, shirt, belly_p=None, hips_p=None, sleeve=None, long=True, arm_extra=(), chest_kids=(), belly_kids=(),
          hip_kids=(), thigh_kids=(), neck=None, collar=None, pocket=None, roll=None):
    """Assemble la piece de torse. *_kids : fonctions (m) -> noeuds ajoutes a la poitrine, au ventre, au bassin, a la cuisse droite."""
    right_arm = arm(m, sleeve or shirt, long, arm_extra, roll)
    t_kids = [box(m, "Torse", (0, 0, 0), (32, 24, 23), shirt)] + [n for f in chest_kids for n in f(m)]
    if collar:                                                             # pointes du col, rabattues sur la poitrine
        t_kids += sym(m, box(m, "R-Col_Pointe", (-3.6, 10.6, 11.9), (6, 3, 1), collar, q=q_axis((0, 0, 1), -28)))
    if pocket:                                                             # poche de poitrine (cote gauche du porteur)
        t_kids += [box(m, "Poche", (7.5, 3, 11.9), (6.5, 6.5, 1), pocket),
                   box(m, "Poche_Rabat", (7.5, 6.6, 12.1), (7, 2, 1.5), pocket)]
    if neck:
        t_kids += neck_band(m, neck)
    chest = piece(m, "Chest", (0, 5, 0), t_kids + [right_arm, mirror(m, right_arm)], offset=(0, 11, 0))
    b_kids = [box(m, "Ventre", (0, 0, 0), (30, 16, 22), belly_p or shirt)] + [n for f in belly_kids for n in f(m)]
    belly = piece(m, "Belly", (0, 8, 0), b_kids + [chest], offset=(0, 4, 0))
    p_kids = [box(m, "Hanches", (0, -0.5, 0), (31, 12, 23.6), hips_p or belly_p or shirt)] + [n for f in hip_kids for n in f(m)]
    thigh_nodes = [n for f in thigh_kids for n in f(m)]
    if thigh_nodes:
        right = piece(m, "R-Thigh", (-8, -1, 1), thigh_nodes, offset=(0, -9, 0))
        p_kids += [right, mirror(m, right)]
    return m, [piece(m, "Pelvis", (0, 12, 0), p_kids + [belly])]


def apron_parts(paint, bib=True, flaps=True, bib_w=22, straps=None):
    """Tablier : bavette sur la poitrine, pan sur le ventre et le bassin, pans sur les cuisses."""
    def chest(m):
        if not bib:
            return []
        s = plain(straps or dk(HIDE))
        return [box(m, "Tablier_Haut", (0, -1, 12.3), (bib_w, 20, 1.5), paint),
                rod(m, "Bretelle_A", (-bib_w / 2 + 1, 9.5, 12.2), (-13, 12.4, -11.8), 1.5, s),
                rod(m, "Bretelle_B", (bib_w / 2 - 1, 9.5, 12.2), (13, 12.4, -11.8), 1.5, s)]

    def belly(m):
        tie = plain(straps or dk(HIDE))
        return [box(m, "Tablier", (0, -1, 12.4), (27, 16, 1.5), paint),
                box(m, "Tablier_Poche", (0, -3.6, 13.4), (13, 6.5, 1), paint),
                box(m, "Tablier_Lien", (0, -5.5, 0), (32.5, 1.5, 24.6), tie),
                box(m, "Tablier_Noeud", (0, -5.5, -12.9), (5, 3, 2), tie),
                rod(m, "R-Tablier_Queue", (-1, -6.4, -13), (-2.6, -11.5, -13.2), 1, tie),
                rod(m, "Tablier_Queue", (1, -6.4, -13), (2.6, -11.5, -13.2), 1, tie)]

    def hips(m):
        return [box(m, "Tablier_Bas", (0, -0.5, 12.5), (28, 12.6, 1.5), paint)]

    def thigh(m):
        return [box(m, "R-Tablier_Pan", (-0.5, 0, 12.6), (15.5, 18, 1.5), paint)] if flaps else []
    return chest, belly, hips, thigh


def belt(paint, y=-5.5, buckle=None):
    def f(m):
        kids = [box(m, "Ceinture", (0, y, 0), (33, 3, 25), paint)]
        if buckle:
            kids.append(box(m, "Boucle", (0, y, 12.9), (4, 3.5, 1), metal(buckle)))
        return kids
    return f


def braces(color):
    def f(m):
        p = plain(color)
        out = []
        for side in (-1, 1):
            nm = "R-" if side < 0 else ""
            out += [rod(m, nm + "Bretelle_Avant", (8 * side, -12, 12), (9 * side, 11.5, 12), 1.5, p),
                    rod(m, nm + "Bretelle_Epaule", (9 * side, 12.6, 11.2), (9 * side, 12.6, -11.2), 1.5, p),
                    rod(m, nm + "Bretelle_Dos", (9 * side, 11.5, -12), (5 * side, -12, -12), 1.5, p)]
        return out
    return f


def hammer(x=15.8, head=IRON):
    def f(m):
        return [rod(m, "Marteau_Manche", (x, -4, 4), (x, -16, 6), 1.5, wood()),
                box(m, "Marteau_Tete", (x, -16.6, 6.2), (2.5, 3, 7.5), metal(head))]
    return f


# ---------------------------------------------------------------------------------------------------------------------
# Mains et jambes
def hands(cuff, glove=None, rim=None, cuff_size=(11, 11, 15), left_extra=None):
    def build():
        m = Model("Hands")
        kids = [box(m, "R-Manchette", (0, -2, 0), cuff_size, cuff)]
        if rim:
            kids.append(box(m, "R-Manchette_Bord", (0, 3.6, 0), (cuff_size[0] + 0.5, 1.5, cuff_size[2] + 0.5), plain(rim)))
        if glove:
            kids.append(piece(m, "R-Hand", (0, -8, 0), [box(m, "R-Gant", (0, 0.5, 0), (11.5, 9, 15.5), glove)], offset=(0, -5, 0)))
        right = piece(m, "R-Forearm", (-18, 40, 0), kids)
        left = mirror(m, right)
        if left_extra:
            left["children"] += left_extra(m)
        return m, [right, left]
    return build


def legs(pants, shoe, sole=BLACK, knee=None, boot_shaft=None, robe=None, robe_hem=None, cuff=True):
    """Pantalon et chaussures ; boot_shaft = peinture de la tige de botte (mollet) ; robe = jupe de robe sur cuisse et mollet."""
    def build():
        m = Model("Legs")
        pp = pants if robe else pants_p(pants)
        upper = [box(m, "R-Pantalon", (-0.3, 0, 0), (14.5, 23, 17.5), pp)]
        lower = [box(m, "R-Pantalon_Bas", (-0.3, -2, 0), (14, 21, 17.6), pp)]
        if cuff and not boot_shaft and not robe:                           # revers du pantalon
            lower.append(box(m, "R-Revers", (-0.3, -11.6, 0), (14.8, 2.5, 18.2), pp))
        if knee:
            lower.append(box(m, "R-Genouillere", (-0.3, 6, 8.9), (11, 8, 1.5), knee))
        if boot_shaft:
            lower.append(box(m, "R-Botte_Tige", (-0.3, -6.9, 0), (15, 11.5, 18.5), boot_shaft))
        if robe:
            upper.append(box(m, "R-Robe", (-0.6, -0.6, 0.4), (15.5, 22.5, 19), robe))
            lower.append(box(m, "R-Robe_Bas", (-0.6, -1.4, 0.4), (15, 20, 19.5), trimmed(robe, robe_hem, 3) if robe_hem else robe))
        calf = piece(m, "R-Calf", (0, -12, 3), lower, offset=(0, -12, -3))
        thigh = piece(m, "R-Thigh", (-8, -1, 1), upper + [calf], offset=(0, -9, 0))
        foot = piece(m, "R-Foot", (-7.85, 7, -3), [box(m, "R-Chaussure", (0, 1, 0), (15, 8, 21), shoe),
                                                   box(m, "R-Chaussure_Bout", (0, -0.7, 9.4), (14, 4.5, 4), shoe),
                                                   box(m, "R-Semelle", (-0.4, -3.4, 0), (15.6, 1.5, 22), plain(sole))], offset=(0, -3, 6))
        waist = box(m, "Taille", (0, 0.25, 0), (33.5, 12.5, 26), robe or pp)
        return m, [piece(m, "Pelvis", (0, 51, 0), [waist, thigh, mirror(m, thigh)]), foot, mirror(m, foot)]
    return build


BOOT = leather(HIDE_DARK, stitches=False)
SHOE = leather((48, 36, 30), stitches=False)


# ---------------------------------------------------------------------------------------------------------------------
# Les 16 tenues
def scierie():
    shirt = seamed(plaid((168, 36, 34), (60, 20, 22), (220, 200, 170)), buttons=(230, 220, 200))
    green = (52, 84, 58)
    head = lambda: head_model(lambda m: [crown(m, knit(green), 15.5, 8.5, 32.5, 31),
                                         box(m, "Revers", (0, 7.6, 0), (33.5, 3.5, 32), knit(dk(green, 0.8))),
                                         box(m, "Pompon", (0, 16.8, 0), (5, 3, 5), knit(dk(green, 0.8)))])

    def axe(m):
        return [rod(m, "Hachette_Manche", (15.8, -4, 3), (15.8, -17, 5), 1.5, wood()),
                box(m, "Hachette_Fer", (15.8, -16.2, 8), (2, 4, 5), metal(IRON))]
    chest = lambda: torso(Model("Chest"), shirt, chest_kids=[braces(HIDE_DARK)], belly_kids=[braces_low(HIDE_DARK), axe],
                          collar=plain((70, 24, 26)), pocket=plaid((150, 32, 30), (54, 18, 20), (220, 200, 170)),
                          belly_p=shirt, hips_p=canvas_p((92, 74, 56)))
    return head, chest, hands(shirt, leather(TAN), rim=HIDE_DARK), legs(canvas_p((92, 74, 56)), BOOT)


def braces_low(color):
    """Bretelles sur le ventre, jusqu'a la ceinture du pantalon."""
    def f(m):
        p = plain(color)
        return [rod(m, ("R-" if s < 0 else "") + "Bretelle_Ventre", (7.6 * s, -7.6, 11.4), (8 * s, 7.8, 11.4), 1.5, p) for s in (-1, 1)] + \
               [rod(m, ("R-" if s < 0 else "") + "Bretelle_Ventre_Dos", (5 * s, -7.6, -11.4), (5 * s, 7.8, -11.4), 1.5, p) for s in (-1, 1)]
    return f


def fonderie():
    shirt = seamed(fabric(SOOT))
    pads = lambda m: [box(m, "R-Epauliere", (-1.5, 11.4, -1), (14, 2.5, 17), leather(HIDE_DARK, stitches=False)),
                      box(m, "R-Epauliere_Bord", (-1.5, 9.7, -1), (14.5, 1, 17.5), plain(HIDE_LIGHT))]
    hide = leather((122, 64, 38), stains=2)
    red = (128, 34, 30)
    head = lambda: head_model(lambda m: [box(m, "Bandana", (0, 10.5, 0), (32.5, 10, 31), fabric(red)),
                                         box(m, "Bandana_Noeud", (0, 9, -16), (5, 4, 2.5), fabric(dk(red))),
                                         plank(m, "R-Bandana_Pan", (-2.5, -1, -17.8), (-1.5, 8, -16.8), 3, 1, fabric(red))]
                              + goggles(m, 12.2, 16.4, IRON_DARK, (214, 140, 50)))
    ac, ab, ah, at = apron_parts(hide, straps=HIDE_DARK)
    chest = lambda: torso(Model("Chest"), shirt, long=False, arm_extra=pads, chest_kids=[ac], belly_kids=[ab], hip_kids=[ah],
                          thigh_kids=[at], neck=plain(dk(SOOT)), roll=fabric(lt(SOOT, 0.15)))
    return head, chest, hands(leather(HIDE_DARK, stains=1), leather(HIDE_DARK), rim=HIDE_LIGHT, cuff_size=(12, 12, 16)), \
        legs(fabric((58, 54, 52)), BOOT, knee=leather(HIDE_DARK))


def forge():
    shirt = seamed(fabric((84, 100, 118)), buttons=(40, 44, 52))
    hide = leather(HIDE_DARK, stains=1, rivets=IRON)
    head = lambda: head_model(lambda m: [box(m, "Bandeau", (0, 9.5, 0), (32.5, 3.5, 31), leather(HIDE, stitches=False)),
                                         box(m, "Bandeau_Noeud", (0, 9.5, -16), (4, 3, 2), leather(HIDE_DARK, stitches=False))])
    ac, ab, ah, at = apron_parts(hide, straps=HIDE)

    def tongs(m):
        return [rod(m, "Tenailles_A", (-15.6, -3, 3), (-15.6, -16, 1.5), 1, metal(IRON_DARK)),
                rod(m, "Tenailles_B", (-15.6, -3, 5), (-15.6, -16, 6.5), 1, metal(IRON_DARK)),
                box(m, "Tenailles_Pivot", (-15.6, -6, 4), (1.5, 1.5, 2.5), metal(IRON))]
    bracer = lambda m: [box(m, "R-Brassard", (-1, -6.5, -1), (13, 9, 16), leather(HIDE, stitches=False))]
    chest = lambda: torso(Model("Chest"), shirt, long=False, arm_extra=bracer, chest_kids=[ac], belly_kids=[ab, hammer(), tongs],
                          hip_kids=[ah], thigh_kids=[at], neck=plain(dk((84, 100, 118))),
                          roll=fabric(lt((84, 100, 118), 0.15)))
    return head, chest, hands(leather(HIDE), leather(HIDE_DARK), rim=HIDE_LIGHT), legs(fabric((70, 58, 48)), BOOT)


def cuisine():
    jacket = opened(fabric(WHITE, 0.05), None, 2, buttons=(60, 60, 70), double=True)
    red = (180, 40, 40)
    head = lambda: head_model(lambda m: [crown(m, fabric(WHITE, 0.05), 12.5, 6.5, 32.5, 31, name="Toque_Bande"),
                                         box(m, "Toque", (0, 19.6, 0), (35.5, 14, 34.5), fabric(WHITE, 0.2))])
    ac, ab, ah, at = apron_parts(fabric((242, 240, 236), 0.06), bib=False, straps=(220, 218, 212))

    def scarf(m):
        return [box(m, "Foulard", (0, 11.2, 0), (24, 3, 25), fabric(red)),
                box(m, "Foulard_Noeud", (0, 9.2, 12.4), (5, 4, 2), fabric(dk(red, 0.8)))]

    def ladle(m):
        return [rod(m, "Louche_Manche", (15.8, -4, 4), (15.8, -15, 4), 1, metal(SILVER)),
                box(m, "Louche_Cuilleron", (15.8, -16, 5), (2, 3, 4), metal(SILVER)),
                box(m, "Torchon", (-10.2, -10.6, 13.4), (6, 10, 1), towel)]
    chest = lambda: torso(Model("Chest"), jacket, sleeve=fabric(WHITE, 0.05), chest_kids=[scarf], belly_kids=[ab, ladle],
                          belly_p=fabric(WHITE, 0.05), hip_kids=[ah], thigh_kids=[at])
    return head, chest, hands(fabric(WHITE, 0.05), rim=(210, 208, 200)), legs(checks((30, 30, 34), (220, 220, 220), 3), SHOE)


def tannerie():
    shirt = seamed(fabric(ECRU), buttons=(120, 100, 70))
    felt = (86, 66, 46)
    head = lambda: head_model(lambda m: [crown(m, fabric(felt), 15, 8, 32.5, 31),
                                         box(m, "Ruban", (0, 9.3, 0), (33, 2, 31.5), plain(dk(felt, 0.5))),
                                         brim(m, fabric(dk(felt, 0.85)), (40, 38.5), y=7.6)])
    ac, ab, ah, at = apron_parts(leather((140, 98, 60), stains=3), straps=HIDE_DARK)

    def scraper(m):
        return [box(m, "Grattoir", (-15.8, -9.2, 6), (1.5, 5, 7), metal(IRON)),
                box(m, "Grattoir_Manche", (-15.8, -5.5, 6), (2, 2, 9), wood())]
    chest = lambda: torso(Model("Chest"), shirt, chest_kids=[ac], belly_kids=[ab, scraper], hip_kids=[ah], thigh_kids=[at],
                          belly_p=shirt, collar=plain(dk(ECRU, 0.85)))
    return head, chest, hands(leather(HIDE_DARK, stains=1), leather(HIDE_DARK), cuff_size=(12, 13, 16)), \
        legs(fabric((76, 56, 42)), BOOT)


def sellerie():
    shirt = fabric(CREAM)
    vest = opened(leather(TAN, stitches=False), CREAM, 4, buttons=GOLD_DARK)
    cap = (150, 116, 76)
    head = lambda: head_model(lambda m: [crown(m, fabric(cap), 13.5, 7, 32.5, 31),
                                         box(m, "Dessus", (0, 15, 1.5), (34, 3, 33.5), fabric(cap)),
                                         box(m, "Visiere", (0, 7.6, 17.8), (24, 1.5, 6), fabric(dk(cap, 0.8)))])

    def vest_top(m):
        return [box(m, "Gilet", (0, -0.6, 0), (33, 22, 24), vest)]

    def vest_low(m):
        return [box(m, "Gilet_Bas", (0, 1.2, 0), (31, 13, 23.5), vest),
                box(m, "Ceinture", (0, -5.5, 0), (32, 3, 24.5), leather(HIDE_DARK, stitches=False)),
                box(m, "Boucle", (0, -5.5, 12.4), (3.5, 3.5, 1), metal(GOLD_DARK)),
                rod(m, "Alene_A", (14, -6, 12.6), (14, -14, 12.6), 1, metal(SILVER)),
                rod(m, "Alene_B", (11.5, -6, 12.6), (11.5, -13, 12.6), 1, metal(SILVER)),
                box(m, "Etui_Alenes", (12.8, -8.5, 12.2), (5, 5, 1.5), leather(HIDE_DARK, stitches=False))]
    chest = lambda: torso(Model("Chest"), shirt, chest_kids=[vest_top], belly_kids=[vest_low],
                          hips_p=fabric((70, 76, 66)), neck=plain(ECRU), collar=plain(lt(CREAM, 0.2)))
    return head, chest, hands(shirt, rim=ECRU), legs(fabric((70, 76, 66)), leather(HIDE), boot_shaft=leather(HIDE, stitches=False))


def tissage():
    blue = (64, 98, 150)
    tunic = trimmed(knit(blue), dk(blue, 0.7), 2)
    head = lambda: head_model(lambda m: [box(m, "Fichu", (0, 11, -0.5), (32.5, 10, 31), fabric((150, 190, 214))),
                                         box(m, "Fichu_Noeud", (0, 8.3, -16.2), (6, 4, 2.5), fabric((120, 160, 190))),
                                         plank(m, "R-Fichu_Pan", (-2.5, 0, -17.6), (-1.5, 7, -16.8), 3.5, 1, fabric((150, 190, 214)))])

    def sash(m):
        kids = [box(m, "Ceinture_Tressee", (0, -5.5, 0), (33, 3, 25), straw_rope())]
        for i, c in enumerate(((210, 60, 60), (230, 200, 70), (80, 150, 90))):
            kids += [box(m, "Bobine_%d" % i, (16.4, -8.8 - i * 0.1, 6 - i * 4.2), (2.5, 4, 2.5), wood(WOOD_DARK)),
                     box(m, "Bobine_%d_Fil" % i, (16.5, -9 - i * 0.1, 6 - i * 4.2), (3, 2.5, 3), fabric(c))]
        return kids
    chest = lambda: torso(Model("Chest"), knit(blue), belly_kids=[sash], hips_p=tunic, neck=plain(dk(blue, 0.7)),
                          hip_kids=[lambda m: [box(m, "Tunique_Bas", (0, -1.2, 0), (34.5, 12, 27), tunic)]])
    return head, chest, hands(knit(blue), rim=dk(blue, 0.7)), legs(fabric((196, 178, 140)), leather((110, 84, 60), stitches=False))


def straw_rope():
    def paint(face, w, h, seed):
        img = cloth(w, h, (176, 132, 84), seed, 0.05, 0.03)
        for x in range(0, w, 3):
            for y in range(h):
                if (x + y) % 3 == 0:
                    put(img, x, y, (226, 196, 140))
        return finish(img, face, edges=False)
    return paint


def couture():
    shirt = fabric(WHITE, 0.05)
    bord = (112, 30, 44)
    vest = opened(fabric(bord, 0.05), WHITE, 4, buttons=GOLD)
    head = lambda: head_model(lambda m: [box(m, "Beret_Bande", (0, 13.5, 0), (32.5, 3, 31), fabric(dk(bord, 0.7))),
                                         box(m, "Beret", (1.5, 16.2, 0.5), (35, 3, 33.5), fabric(bord), q=q_axis((0, 0, 1), -6)),
                                         box(m, "Beret_Queue", (1.5, 18.3, 0.5), (1.5, 2, 1.5), fabric(dk(bord, 0.7)))])

    def vest_top(m):
        tape = plain((232, 204, 90))
        return [box(m, "Gilet", (0, -0.6, 0), (33, 22, 24), vest),
                rod(m, "R-Metre", (-5.5, 12.6, 9), (-6, -8, 12.5), 1.5, tape),
                rod(m, "Metre", (5.5, 12.6, 9), (6.5, -6, 12.5), 1.5, tape),
                rod(m, "Metre_Nuque", (-6, 12.8, -1), (6, 12.8, -1), 1.5, tape)]

    def vest_low(m):
        return [box(m, "Gilet_Bas", (0, 1.2, 0), (31, 13, 23.5), vest),
                box(m, "Ciseaux", (-12, -1, 12.2), (3, 6, 1), metal(SILVER))]

    def pins(m):
        return [box(m, "Pelote", (0, 1.5, 0), (7, 3.5, 7), fabric((200, 50, 60))),
                box(m, "Pelote_Epingles", (0, 3.6, 0), (5, 1, 5), plain(SILVER))]
    chest = lambda: torso(Model("Chest"), shirt, chest_kids=[vest_top], belly_kids=[vest_low], hips_p=stripes_pants(),
                          collar=plain((246, 246, 242)))
    return head, chest, hands(shirt, rim=(220, 220, 214), left_extra=pins), legs(stripes_pants(), SHOE)


def stripes_pants():
    def paint(face, w, h, seed):
        img = cloth(w, h, (64, 64, 72), seed, 0.06, 0.02)
        for x in range(0, w, 5):
            for y in range(h):
                put(img, x, y, (104, 104, 114))
        return finish(img, face)
    return paint


def charpente():
    shirt = seamed(fabric((104, 112, 70)))
    vest = opened(canvas_p((140, 108, 70)), (104, 112, 70), 6)
    felt = (70, 52, 40)
    head = lambda: head_model(lambda m: [crown(m, fabric(felt), 16, 8, 31.5, 30),
                                         box(m, "Ruban", (0, 9.2, 0), (32.5, 2, 31), plain((130, 40, 34))),
                                         brim(m, fabric(dk(felt, 0.9)), (46, 44), y=7.6)])

    def vest_top(m):
        return [box(m, "Gilet", (0, -0.6, 0), (33, 22, 24), vest)]

    def tool_belt(m):
        return [box(m, "Gilet_Bas", (0, 1.2, 0), (31, 13, 23.5), vest),
                box(m, "Ceinture", (0, -5.5, 0), (34, 3.5, 25.5), leather(HIDE, stitches=False)),
                box(m, "R-Poche_Outils", (-10, -9, 13.2), (8, 6, 2.5), leather(HIDE_DARK)),
                box(m, "Poche_Outils", (10, -9, 13.2), (8, 6, 2.5), leather(HIDE_DARK)),
                rod(m, "Crayon", (-11, -6, 13.3), (-10, -2, 13.3), 1, plain((210, 170, 60))),
                box(m, "Scie_Lame", (-16.3, -14, -2), (1, 6, 14), metal(SILVER)),
                box(m, "Scie_Poignee", (-16.3, -9.6, 5.5), (2, 4, 3.5), wood())] + hammer(16.5)(m)
    chest = lambda: torso(Model("Chest"), shirt, chest_kids=[vest_top], belly_kids=[tool_belt], hips_p=canvas_p((176, 156, 118)),
                          collar=plain(dk((104, 112, 70), 0.8)))
    return head, chest, hands(shirt, rim=dk((104, 112, 70))), \
        legs(canvas_p((176, 156, 118)), BOOT, knee=leather(HIDE))


def maconnerie():
    grey = (120, 118, 112)
    tunic = canvas_p(grey, dust=(196, 192, 184))
    head = lambda: head_model(lambda m: [crown(m, canvas_p((150, 146, 138), dust=(210, 206, 198)), 14.5, 8, 32.5, 31),
                                         box(m, "Calot_Revers", (0, 8.8, 0), (33.5, 2.5, 32), canvas_p((120, 116, 108)))])
    ac, ab, ah, at = apron_parts(canvas_p((206, 190, 156), dust=(236, 232, 224)), bib=True, straps=(150, 130, 100))

    def mallet(m):
        return [rod(m, "Maillet_Manche", (15.8, -4, 4), (15.8, -14, 5), 1.5, wood()),
                box(m, "Maillet_Tete", (15.8, -15.5, 5), (5, 4.5, 5), wood(WOOD_DARK))]
    chest = lambda: torso(Model("Chest"), tunic, long=False, chest_kids=[ac], belly_kids=[ab, mallet], hip_kids=[ah], thigh_kids=[at],
                          roll=canvas_p((140, 138, 130), dust=(196, 192, 184)))
    return head, chest, hands(leather(TAN, stitches=False), leather(TAN, stains=1)), \
        legs(canvas_p((96, 94, 90), dust=(176, 172, 166)), BOOT, knee=leather(HIDE))


def ferronnerie():
    shirt = seamed(fabric(BLACK), buttons=COPPER)
    hide = leather((84, 54, 36), stains=1, rivets=COPPER)
    head = lambda: head_model(lambda m: [crown(m, leather(HIDE_DARK, stitches=False), 15.5, 7.5, 32.5, 31),
                                         box(m, "Calotte_Bord", (0, 8, 0), (33.5, 2, 32), plain(COPPER)),
                                         box(m, "R-Oreillette", (-16.6, 2.5, 0), (2, 9, 10), leather(HIDE_DARK, stitches=False)),
                                         box(m, "Oreillette", (16.6, 2.5, 0), (2, 9, 10), leather(HIDE_DARK, stitches=False))])
    ac, ab, ah, at = apron_parts(hide, straps=HIDE_DARK)

    def chain(m):
        return [box(m, "Chaine_%d" % i, (15.9, -4.5 - i * 2.6, 5 - i * 0.6), (1.5, 3, 2) if i % 2 else (2, 3, 1.5), metal(IRON_DARK))
                for i in range(5)]
    chest = lambda: torso(Model("Chest"), shirt, chest_kids=[ac], belly_kids=[ab, chain, hammer(-15.8, IRON_DARK)],
                          hip_kids=[ah], thigh_kids=[at], neck=plain(SOOT))
    return head, chest, hands(leather(HIDE_DARK), leather(HIDE_DARK, stains=1), rim=COPPER), legs(fabric((44, 42, 46)), BOOT)


def ebenisterie():
    shirt = seamed(fabric(CREAM), buttons=(120, 100, 70))
    green = (64, 96, 64)
    cap = (104, 76, 52)
    head = lambda: head_model(lambda m: [crown(m, fabric(cap), 13.5, 7, 32.5, 31),
                                         box(m, "Dessus", (0, 15, 1), (34, 3, 33), fabric(cap)),
                                         box(m, "Visiere", (0, 7.6, 17.6), (22, 1.5, 5.5), fabric(dk(cap, 0.75))),
                                         rod(m, "R-Crayon", (-16.4, 3, 6), (-16.4, 3, -3), 1, plain((210, 170, 60)))])
    ac, ab, ah, at = apron_parts(canvas_p(green), straps=dk(green, 0.6), bib_w=20)

    def rule(m):
        return [box(m, "Metre_Pliant", (6, 1.5, 13.4), (2, 8, 1), plain((230, 200, 110))),
                box(m, "Poche", (5, -2, 13.3), (8, 5, 1), canvas_p(dk(green, 0.8)))]
    chest = lambda: torso(Model("Chest"), shirt, chest_kids=[ac, rule], belly_kids=[ab], hip_kids=[ah], thigh_kids=[at],
                          collar=plain(lt(CREAM, 0.15)))
    return head, chest, hands(shirt, rim=ECRU), legs(fabric((96, 72, 52)), SHOE)


def alchimie():
    violet = (88, 48, 120)
    robe = fabric(violet, 0.12)
    hood = fabric(dk(violet, 0.85), 0.12)
    head = lambda: head_model(lambda m: [box(m, "Capuche", (0, 15, -1), (35, 5, 33), hood),
                                         box(m, "Capuche_Dos", (0, 1, -16.6), (34, 24, 3), hood),
                                         box(m, "R-Capuche_Cote", (-17.2, 2.3, -1), (2.5, 21, 30), hood),
                                         box(m, "Capuche_Cote", (17.2, 2.3, -1), (2.5, 21, 30), hood),
                                         box(m, "Capuche_Bord", (0, 12, 15.4), (33, 2.5, 1.5), plain(GOLD_DARK))]
                              + goggles(m, 9, 15.8, (150, 110, 60), (120, 220, 170)))

    def vials(m):
        kids = [box(m, "Ceinture", (0, -5.5, 0), (33, 3, 25), leather(HIDE_DARK, stitches=False))]
        for i, c in enumerate(((90, 200, 120), (200, 80, 160), (90, 150, 230), (230, 180, 60))):
            x = -9 + i * 6
            kids += [box(m, "Fiole_%d" % i, (x, -9, 13.1), (2.5, 4.5, 2.5), glass(c)),
                     box(m, "Fiole_%d_Bouchon" % i, (x, -6.4, 13.1), (1.5, 1.5, 1.5), wood())]
        return kids
    def satchel(m):
        strap = leather(HIDE, stitches=False)
        return [rod(m, "Bandouliere", (-12, 11, 12.2), (11, -11.8, 12.2), 1.5, strap),
                rod(m, "Bandouliere_Dos", (-12, 11, -12.2), (11, -11.8, -12.2), 1.5, strap),
                box(m, "Bandouliere_Epaule", (-12.5, 12.8, 0), (2.5, 1.5, 25), strap)]

    def bag(m):
        return [box(m, "Besace", (13.8, -9, 5.8), (4, 8, 10), leather(HIDE)),
                box(m, "Besace_Rabat", (13.9, -6.2, 6), (4.5, 3, 10.5), leather(HIDE_DARK, stitches=False)),
                box(m, "Besace_Boucle", (16.3, -6.4, 6), (0.5, 1.5, 2), metal(GOLD))]
    chest = lambda: torso(Model("Chest"), robe, chest_kids=[satchel], belly_kids=[vials, bag], neck=plain(GOLD_DARK))
    return head, chest, hands(robe, rim=GOLD_DARK, cuff_size=(12.5, 11, 16.5)), \
        legs(fabric(dk(violet, 0.5)), SHOE, robe=robe, robe_hem=GOLD_DARK)


def jardin():
    shirt = seamed(fabric((214, 196, 160)))
    green = (70, 110, 60)
    overall = canvas_p(green)
    head = lambda: head_model(lambda m: [crown(m, straw(), 15, 7.5, 31.5, 30),
                                         box(m, "Ruban", (0, 8.6, 0), (32, 2, 30.5), plain((60, 110, 70))),
                                         brim(m, straw(), (48, 46), y=7.4)])

    def bib(m):
        s = plain(dk(green, 0.8))
        return [box(m, "Bavette", (0, -2, 12.1), (20, 18, 1.5), overall),
                box(m, "Poche_Bavette", (0, -2.5, 12.9), (8, 6, 1), canvas_p(dk(green, 0.85))),
                rod(m, "Bretelle_A", (-8.5, 6.5, 12.2), (-9, 12.6, -11.6), 1.5, s),
                rod(m, "Bretelle_B", (8.5, 6.5, 12.2), (9, 12.6, -11.6), 1.5, s),
                rod(m, "Bretelle_Dos_A", (-9, 11.6, -12.2), (-5, -12, -12.2), 1.5, s),
                rod(m, "Bretelle_Dos_B", (9, 11.6, -12.2), (5, -12, -12.2), 1.5, s)]

    def shears(m):
        return [box(m, "Secateur_Lames", (14.8, -9, 12.4), (2, 5, 1), metal(SILVER)),
                box(m, "Secateur_Poignees", (14.8, -5.6, 12.4), (3, 3, 1.5), plain((170, 40, 40)))]
    def trowel(m):
        return [box(m, "Transplantoir", (-12, -9.5, -12.4), (2.5, 6, 1), metal(IRON)),
                box(m, "Transplantoir_Manche", (-12, -5.4, -12.5), (2, 3.5, 1.5), wood())]
    chest = lambda: torso(Model("Chest"), shirt, long=False, chest_kids=[bib], belly_kids=[shears, trowel], belly_p=overall,
                          collar=plain(dk((214, 196, 160), 0.85)), roll=fabric(lt((214, 196, 160), 0.15)))
    return head, chest, hands(canvas_p((150, 160, 110)), canvas_p((150, 160, 110), dust=(110, 90, 60))), \
        legs(overall, BOOT)


def pecherie():
    yellow = (230, 190, 40)
    coat = opened(oilskin(yellow), None, 2, buttons=(60, 50, 30))
    head = lambda: head_model(lambda m: [crown(m, oilskin(yellow), 15.5, 7, 32.5, 31),
                                         box(m, "Bord_Avant", (0, 7.5, 14), (38, 1.5, 7), oilskin(dk(yellow, 0.9))),
                                         box(m, "Bord_Nuque", (0, 1, -16.6), (36, 13, 2), oilskin(dk(yellow, 0.9)),
                                             q=q_axis((1, 0, 0), -14)),
                                         rod(m, "R-Bride", (-16.6, 3, 2), (-14, -12, 6), 1, plain((60, 50, 30))),
                                         rod(m, "Bride", (16.6, 3, 2), (14, -12, 6), 1, plain((60, 50, 30)))])
    chest = lambda: torso(Model("Chest"), coat, sleeve=oilskin(yellow), belly_p=coat, hips_p=coat,
                          hip_kids=[lambda m: [box(m, "Cire_Bas", (0, -1.2, 0), (34.5, 13, 27), coat)]],
                          belly_kids=[lambda m: sym(m, box(m, "R-Cire_Poche", (-8.5, -3, 11.5), (8, 2, 1.5), oilskin(dk(yellow, 0.85))))
                                      + [box(m, "Couteau_Etui", (15.6, -6, 5), (1.5, 6, 3), leather(HIDE_DARK, stitches=False)),
                                         box(m, "Couteau_Manche", (15.6, -1.6, 5), (1, 3, 2), wood())]],
                          thigh_kids=[lambda m: [box(m, "R-Cire_Pan", (-0.6, 2, 0.4), (15.5, 14, 19), oilskin(yellow))]])
    return head, chest, hands(oilskin(yellow), rim=dk(yellow, 0.75)), \
        legs(fabric((52, 58, 70)), oilskin((40, 56, 46)), sole=(24, 26, 24), boot_shaft=oilskin((40, 56, 46)))


def arcanes():
    night = (26, 34, 76)
    robe = stars(night, (230, 226, 170))
    silver = SILVER

    def hat(m):
        tiers = [((31, 5, 30), 10.9, 0), ((26, 5, 25), 15.6, -0.6), ((20, 5, 19.5), 20.2, -1.6), ((14.5, 5, 14), 24.6, -3.2),
                 ((9, 4.5, 8.5), 28.7, -5.4), ((4.5, 4, 4.5), 32, -8)]
        kids = [brim(m, robe, (44, 42), y=7.4), box(m, "Ruban", (0, 9.6, 0), (31.5, 2, 30.5), plain(silver))]
        kids += [box(m, "Cone_%d" % i, (0, y, z), size, robe) for i, (size, y, z) in enumerate(tiers)]
        return kids
    head = lambda: head_model(hat)

    def book(m):
        return [box(m, "Ceinture", (0, -5.5, 0), (33, 3, 25), plain(silver)),
                box(m, "Grimoire", (16.4, -10, 3), (3, 8, 6.5), leather((110, 30, 40), stitches=False)),
                box(m, "Grimoire_Pages", (16.4, -9.8, 3.4), (2, 7, 6.5), plain(CREAM)),
                box(m, "Grimoire_Fermoir", (16.4, -10, 6.9), (2.5, 2, 1), metal(GOLD)),
                rod(m, "Grimoire_Chaine", (16.2, -5.5, 2), (16.2, -6.3, 3), 1, metal(silver))]
    def mantle(m):
        return [box(m, "Pelerine", (0, 8.4, -0.3), (34.5, 7.5, 25), trimmed(robe, silver, 2)),
                box(m, "Fermoir", (0, 8.8, 12.9), (3, 3, 1), metal(GOLD))]
    chest = lambda: torso(Model("Chest"), robe, chest_kids=[mantle], belly_kids=[book], neck=plain(silver))
    return head, chest, hands(robe, rim=silver, cuff_size=(12.5, 11, 16.5)), \
        legs(fabric(dk(night, 0.6)), SHOE, robe=robe, robe_hem=silver)


# Atelier : (fabrique, PNJ, [nom du couvre-chef, du haut, des mains, du bas])
OUTFITS = {
    "Scierie": (scierie, "Scieur", ["Bonnet", "Chemise à carreaux", "Gants", "Pantalon"]),
    "Fonderie": (fonderie, "Fondeur", ["Bandana", "Tablier", "Gantelets", "Pantalon"]),
    "Forge": (forge, "Armurier", ["Bandeau", "Tablier clouté", "Gants", "Pantalon"]),
    "Cuisine": (cuisine, "Cuisinier", ["Toque", "Veste", "Manchettes", "Pantalon"]),
    "Tannerie": (tannerie, "Tanneur", ["Chapeau", "Tablier", "Gants", "Pantalon"]),
    "Sellerie": (sellerie, "Sellier", ["Casquette", "Gilet", "Manchettes", "Bottes et pantalon"]),
    "Tissage": (tissage, "Tisserand", ["Fichu", "Tunique", "Manchettes", "Pantalon"]),
    "Couture": (couture, "Tailleur", ["Béret", "Gilet", "Manchettes", "Pantalon"]),
    "Charpente": (charpente, "Charpentier", ["Chapeau", "Gilet", "Manchettes", "Pantalon"]),
    "Maconnerie": (maconnerie, "Tailleur de pierre", ["Calot", "Tablier", "Gants", "Pantalon"]),
    "Ferronnerie": (ferronnerie, "Ferronnier", ["Calotte", "Tablier", "Gants", "Pantalon"]),
    "Ebenisterie": (ebenisterie, "Ébéniste", ["Casquette", "Tablier", "Manchettes", "Pantalon"]),
    "Alchimie": (alchimie, "Alchimiste", ["Capuche", "Robe", "Manches", "Bas de robe"]),
    "Jardin": (jardin, "Jardinier", ["Chapeau de paille", "Chemise", "Gants", "Salopette"]),
    "Pecherie": (pecherie, "Pêcheur", ["Suroît", "Ciré", "Manchettes", "Bottes"]),
    "Arcanes": (arcanes, "Arcaniste", ["Chapeau pointu", "Robe", "Manches", "Bas de robe"]),
}
SLOTS = ("Head", "Chest", "Hands", "Legs")


def de(npc):
    return ("de l'" if npc[0] in "AEÉIOU" else "du ") + npc


def build_sets():
    sets = {}
    for name, (fab, npc, labels) in OUTFITS.items():
        if ONLY and name not in ONLY:
            continue
        builds = fab()
        pieces = {}
        for slot, label, stats in zip(SLOTS, labels, ((3, 2, 0.01), (6, 4, 0.02), (2, 1, 0.01), (4, 3, 0.015))):
            pieces[slot] = ("%s %s" % (label, de(npc)), "Tenue de travail %s, artisan d'Eldanior." % de(npc), *stats)
        sets[name] = {"prefix": "Armor_Artisan_%s_" % name, "quality": "Common", "level": 5, "durability": 120,
                      "category": "Eldanior_System.Armures", "sound": "ISS_Armor_Cloth",
                      "build": dict(zip(SLOTS, builds)), "pieces": pieces}
    return sets


if __name__ == "__main__":
    reports = write_sets(RES, PREVIEW, "Items/Armors/Artisans", "Artisans", build_sets(), "artisan", family_tag="Cloth_Linen",
                         closeup_fit=5.0)
    for set_name, nodes in reports.items():
        issues = coplanar_report(nodes)
        if issues:
            print(set_name, "faces coplanaires :", len(issues))
            for line in issues[:12]:
                print("   ", line)
