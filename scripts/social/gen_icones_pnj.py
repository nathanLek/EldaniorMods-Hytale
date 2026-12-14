"""Icones de service au-dessus des PNJ (plaque de nom 3D, demande du 2026-12-08) : 64x64, SANS medaillon (les medaillons
dores restent aux classes des joueurs), symbole seul detoure de sombre, facon MMO.

  Pnj_Bourse    commerce (tout PNJ qui a une boutique)                  - demande de l'utilisateur
  Pnj_Quete     « ! » jaune : il donne des quetes                         - demande de l'utilisateur
  Pnj_Banque    coffre cercle d'or : banquier (a la place de la bourse)
  Pnj_Sceau     parchemin au sceau de cire : intendant, bailli
  Pnj_Atelier   enclume et etincelles : artisans (atelier), forgeron legendaire
  Pnj_Guilde    banniere : maitre de guilde
  Pnj_Duel      epees croisees : sensei, disciples (duel d'entrainement)
  Pnj_Guide     livre ouvert : le Guide (tutoriel)
  Pnj_Discuter  bulle de dialogue : PNJ qui n'a rien d'autre que des repliques

Meme moteur de rendu que gen_emblemes_joueur.py (sur-echantillonnage 4x4, biseau, lumiere en haut a gauche).
Bibliotheque utilisee par gen_plaque_nom.py (qui ecrit les textures).
Usage seul : python3 scripts/social/gen_icones_pnj.py <apercu.png>   (planche des icones)
"""
import math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
sys.path.insert(0, HERE)
import png  # noqa: E402
import gen_emblemes_joueur as EM  # noqa: E402
from gen_emblemes_joueur import (C, WHITE, OUTLINE, GOLD_L, GOLD, GOLD_D, STEEL_L, STEEL, STEEL_D, WOOD_L, WOOD, WOOD_D,  # noqa: E402
                                 mix, bevel, lit, circle, ellipse, rect, poly, union, dilate, frame, sparkle, solid, render,
                                 outline, shadow_of)

YELLOW_L, YELLOW, YELLOW_D = (255, 246, 170), (255, 206, 40), (176, 104, 10)
RED_L, RED, RED_D = (255, 140, 120), (206, 40, 40), (110, 14, 20)
PAPER_L, PAPER, PAPER_D = (255, 250, 232), (236, 220, 180), (170, 140, 96)
BLUE_L, BLUE, BLUE_D = (150, 196, 255), (52, 104, 210), (22, 44, 110)


def scaled(layers, s, cx=32.0, cy=32.0):
    """Agrandit des calques d'un facteur s autour de (cx, cy), qui vient au centre de l'image."""
    def back(x, y):
        return cx + (x - C) / s, cy + (y - C) / s
    out = []
    for shape, color in layers:
        out.append((lambda x, y, f=shape: f(*back(x, y)), lambda x, y, b, g=color: g(*back(x, y), b)))
    return out


def icon(layers):
    return outline(render(layers))


# --- bourse : celle du Marchand, sans le fond du medaillon, agrandie ------------------------------------------------------------
def bourse():
    return icon(scaled(EM.sym_purse((255, 212, 80))[1:], 1.34, 32, 34.5))


# --- « ! » ---------------------------------------------------------------------------------------------------------------------
def quete():
    bar = poly((23.5, 6), (40.5, 6), (36.5, 41), (27.5, 41))
    cap = ellipse(32, 7.5, 8.5, 3.5)
    dot = circle(32, 52.5, 6.4)
    whole = union(bar, cap, dot)

    def col(x, y, b):
        k = 0.9 - (y - 6) / 48 * 1.5                               # clair en haut, plus sombre en bas
        if x < 30.5 and y < 41:
            k += 0.35                                              # arete eclairee a gauche
        return bevel(YELLOW_D, YELLOW, YELLOW_L, k)

    def dot_c(x, y, b):
        return bevel(YELLOW_D, YELLOW, YELLOW_L, lit(x - 32, y - 52.5) * 0.9)

    return icon([(dilate(whole, 1.0), solid(YELLOW_D)), (union(bar, cap), col), (dot, dot_c),
                 (sparkle(28.5, 13, 2.6), solid(WHITE))])


# --- coffre (banque) -----------------------------------------------------------------------------------------------------------
def banque():
    body = rect(9, 30, 55, 54)
    lid = union(rect(9, 22, 55, 30), ellipse(32, 22, 23, 10.5))
    lid = (lambda f: lambda x, y: f(x, y) and y <= 30)(lid)
    bands = union(rect(15, 12, 20, 54), rect(44, 12, 49, 54), rect(9, 28.5, 55, 31.5), rect(9, 51, 55, 54))
    lock = union(rect(27.5, 26, 36.5, 38), circle(32, 26, 4.5))
    hole = union(circle(32, 30.5, 1.6), rect(31.3, 30.5, 32.7, 35))
    whole = union(body, lid)

    def wood(x, y, b):
        plank = int((y - 30) / 6.2) % 2 if y >= 30 else 0
        k = lit(x - 32, y - 32) * 0.5 - (0.18 if plank else 0)
        return bevel(WOOD_D, WOOD, WOOD_L, k)

    def lid_c(x, y, b):
        return bevel(WOOD_D, WOOD, WOOD_L, 0.7 - (y - 12) / 18)

    def gold_c(x, y, b):
        return bevel(GOLD_D, GOLD, GOLD_L, 0.75 if (x < 17.5 or 44 <= x < 46.5 or y < 29.6 or 51 <= y < 52) else -0.1)

    return icon([shadow_of(whole), (body, wood), (lid, lid_c)]
                + [(lambda x, y: (bands(x, y)) and whole(x, y), gold_c), shadow_of(lock, 1.0),
                   (lock, lambda x, y, b: bevel(GOLD_D, GOLD, GOLD_L, lit(x - 32, y - 30) * 0.9)),
                   (hole, solid(OUTLINE)), (sparkle(50, 13, 4), solid(WHITE))])


# --- parchemin scelle (intendant) ----------------------------------------------------------------------------------------------
def sceau():
    sheet = rect(14, 12, 50, 50)
    roll_t = union(ellipse(32, 11, 21, 4.6))
    roll_b = union(ellipse(32, 51, 21, 4.6))
    seal = circle(41, 45, 8.6)
    ribbon = union(poly((36, 50), (40, 50), (36.5, 61), (33.5, 58)), poly((42, 50), (46, 50), (48.5, 58), (45.5, 61)))
    lines = union(*[rect(19, 19 + 5 * i, 45 - (6 if i == 4 else 0), 20.4 + 5 * i) for i in range(5)])
    whole = union(sheet, roll_t, roll_b)

    def paper(x, y, b):
        return bevel(PAPER_D, PAPER, PAPER_L, 0.45 - (x - 14) / 36 * 0.6)

    def roll(cy):
        return lambda x, y, b: bevel(PAPER_D, PAPER, PAPER_L, -(y - cy) / 4.6 * 0.9)

    def seal_c(x, y, b):
        d = math.hypot(x - 41, y - 45)
        if 4.2 < d < 5.6:
            return RED_D
        return bevel(RED_D, RED, RED_L, lit(x - 41, y - 45) * (0.9 if d > 5.6 else -0.6))

    return icon([shadow_of(whole), (sheet, paper), (lines, solid(mix(PAPER_D, OUTLINE, 0.35))),
                 (roll_t, roll(11)), (roll_b, roll(51)),
                 shadow_of(union(seal, ribbon), 1.0), (ribbon, solid(RED)), (seal, seal_c),
                 (sparkle(40, 44, 2.4), solid(RED_L))])


# --- enclume (atelier) ---------------------------------------------------------------------------------------------------------
def atelier():
    top = poly((4, 24), (14, 21), (56, 21), (58, 24), (56, 31), (22, 31), (12, 27))
    waist = poly((24, 31), (46, 31), (42, 41), (28, 41))
    base = poly((20, 41), (50, 41), (54, 50), (16, 50))
    anvil = union(top, waist, base)
    sparks = union(sparkle(30, 12, 5.2), sparkle(20, 15, 3.2), sparkle(41, 9, 3.4), sparkle(48, 15.5, 2.4))

    def steel(x, y, b):
        k = 0.85 if y < 23.5 else (-0.25 + (0.4 if x < 32 else 0) - (y - 23) / 30)
        return bevel(STEEL_D, STEEL, STEEL_L, k)

    return icon(scaled([(sparks, solid((255, 196, 80))), shadow_of(anvil), (anvil, steel)], 1.06, 31, 30))


# --- banniere (guilde) ---------------------------------------------------------------------------------------------------------
def guilde():
    pole = rect(13, 6, 17, 60)
    knob = circle(15, 5.5, 3.6)
    bar = rect(13, 9, 52, 12.5)
    cloth = poly((18, 12.5), (50, 12.5), (50, 54), (34, 45), (18, 54))
    trim = poly((18, 12.5), (50, 12.5), (50, 16), (18, 16))
    star = sparkle(34, 29, 9)

    def cloth_c(x, y, b):
        wave = math.sin((x - 18) / 32 * math.pi * 1.5) * 0.35
        return bevel(BLUE_D, BLUE, BLUE_L, wave - (y - 12) / 60)

    return icon([shadow_of(union(pole, knob, bar, cloth)), (cloth, cloth_c), (trim, solid(GOLD)),
                 (dilate(star, 1.0), solid(mix(BLUE_D, OUTLINE, 0.5))),
                 (star, lambda x, y, b: bevel(GOLD_D, GOLD, GOLD_L, lit(x - 34, y - 29) * 0.9)),
                 (pole, lambda x, y, b: bevel(WOOD_D, WOOD, WOOD_L, 0.7 if x < 15 else -0.3)),
                 (bar, lambda x, y, b: bevel(WOOD_D, WOOD, WOOD_L, 0.6 if y < 10.6 else -0.3)),
                 (knob, lambda x, y, b: bevel(GOLD_D, GOLD, GOLD_L, lit(x - 15, y - 5.5)))])


# --- epees croisees (duel) -----------------------------------------------------------------------------------------------------
def sword(hx, hy, deg):
    """Epee longue, garde en (hx, hy), lame vers deg (0 = haut, sens horaire)."""
    to, _, _ = frame(hx, hy, deg)
    L = lambda f: (lambda x, y: f(*to(x, y)))                     # noqa: E731
    blade = L(lambda u, v: 0 <= u <= 38 and abs(v) <= (3.1 if u < 31 else 3.1 * (38 - u) / 7))
    guard = L(lambda u, v: -2.6 <= u <= 0.2 and abs(v) <= 7.6)
    grip = L(lambda u, v: -10 <= u <= -2.6 and abs(v) <= 1.9)
    pommel = L(lambda u, v: (u + 11.8) ** 2 + v * v <= 2.9 ** 2)

    def blade_c(x, y, b):
        u, v = to(x, y)
        if abs(v) <= 0.6 and u < 31:
            return mix(STEEL_D, STEEL, 0.4)
        return bevel(STEEL_D, STEEL, STEEL_L, 0.85 if v < 0 else -0.3)

    return [shadow_of(union(blade, guard, grip, pommel), 1.2), (blade, blade_c),
            (guard, lambda x, y, b: bevel(GOLD_D, GOLD, GOLD_L, 0.8 if to(x, y)[0] > -1.2 else -0.3)),
            (grip, lambda x, y, b: RED if int((to(x, y)[0] + 10) / 1.8) % 2 else RED_D),
            (pommel, lambda x, y, b: bevel(GOLD_D, GOLD, GOLD_L, 0.6 if lit(*to(x, y)[::-1]) > 0 else -0.3))]


def duel():
    return icon(sword(47, 49, -45) + sword(17, 49, 45))


# --- livre ouvert (guide) ------------------------------------------------------------------------------------------------------
def guide():
    cover = poly((3, 19), (32, 23), (61, 19), (61, 51), (32, 55), (3, 51))
    left = poly((6, 15), (31, 20), (31, 51), (6, 46))
    right = poly((33, 20), (58, 15), (58, 46), (33, 51))
    spine = rect(31, 20, 33, 52)

    def page(side):
        def f(x, y, b):
            d = abs(x - 32) / 26
            return bevel(PAPER_D, PAPER, PAPER_L, (0.6 - d * 0.5) if side < 0 else (0.15 - (1 - d) * 0.6))
        return f

    def text_lines(x0, x1, sgn):
        out = []
        for i in range(5):
            y0 = 24 + 4.6 * i
            out.append(lambda x, y, y0=y0: x0 <= x <= x1 and abs(y - (y0 + sgn * (x - 32) * 0.2)) <= 0.65)
        return union(*out)

    return icon([(cover, lambda x, y, b: bevel(BLUE_D, mix(BLUE, BLUE_D, 0.35), BLUE, -0.2)),
                 (left, page(-1)), (right, page(1)), (spine, solid(mix(PAPER_D, OUTLINE, 0.4))),
                 (text_lines(10, 28, -1), solid(mix(PAPER_D, OUTLINE, 0.3))),
                 (text_lines(36, 54, 1), solid(mix(PAPER_D, OUTLINE, 0.3))),
                 (sparkle(50, 8.5, 5), solid(YELLOW_L))])


# --- bulle de dialogue (discuter) ----------------------------------------------------------------------------------------------
def discuter():
    bubble = ellipse(32, 27, 27, 19)
    tail = poly((17, 38), (28, 44), (11, 56))
    whole = union(bubble, tail)
    dots = union(circle(21, 27, 3.6), circle(32, 27, 3.6), circle(43, 27, 3.6))

    def white(x, y, b):
        return bevel(mix(PAPER_D, WHITE, 0.3), mix(PAPER, WHITE, 0.6), WHITE, 0.6 - (y - 8) / 40)

    return icon([(whole, white), (dots, lambda x, y, b: mix(BLUE_D, OUTLINE, 0.3))])


ICONS = {"Pnj_Bourse": bourse, "Pnj_Quete": quete, "Pnj_Banque": banque, "Pnj_Sceau": sceau, "Pnj_Atelier": atelier,
         "Pnj_Guilde": guilde, "Pnj_Duel": duel, "Pnj_Guide": guide, "Pnj_Discuter": discuter}


def icons():
    """{nom: image 64x64 RGBA} des icones de service des PNJ."""
    return {name: f() for name, f in ICONS.items()}


if __name__ == "__main__":
    em = icons()
    keys, k = list(em), 4
    W, H = len(keys) * 64 * k, 64 * k
    out = [[(em[keys[x // (64 * k)]][y // k][(x // k) % 64][:3] + [255]) if em[keys[x // (64 * k)]][y // k][(x // k) % 64][3]
            else [86, 120, 170, 255] for x in range(W)] for y in range(H)]
    png.write(sys.argv[1], W, H, out)
    print("apercu :", sys.argv[1], keys)
