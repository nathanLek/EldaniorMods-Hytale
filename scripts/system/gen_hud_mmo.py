"""Textures du HUD facon MMO et de la barre de navigation du menu systeme (2026-11-29).

Demande de l'utilisateur (captures d'un serveur MMO RPG) : profil en haut a gauche (medaillon en losange, niveau dans une
pastille, nom, classe, XP) avec les membres du groupe en plus petit dessous ; suivi des quetes compact a droite ; barre de
competences au centre au-dessus de la barre d'objets ; menu systeme ouvert par la touche d'inventaire, avec une barre
d'onglets en haut de l'ecran. Identite Eldanior : or (#e8b34f) sur bleu nuit.

Images a 2x (le client prend Nom@2x.png pour "Nom.png"), toutes petites (atlas d'interface presque plein, voir la memoire
ui-texture-atlas-limit) : environ 0,25 Mpx au total.

Usage : python3 scripts/system/gen_hud_mmo.py [src/main/resources]
"""
import math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main", "resources")
HUD = os.path.join(RES, "Common", "UI", "Custom", "Hud")
QUEST = os.path.join(RES, "Common", "UI", "Custom", "Quest")
SYSTEM = os.path.join(RES, "Common", "UI", "Custom", "System")

GOLD_L = (255, 226, 150)       # or clair (reflets)
GOLD = (232, 179, 79)          # or Eldanior
GOLD_D = (122, 84, 30)         # or sombre
NIGHT = (14, 19, 30)           # bleu nuit
NIGHT_L = (30, 39, 58)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def render(w, h, sample, ss=3):
    """Image w x h ; sample(x, y) -> (rgb, alpha 0..1) en coordonnees continues, sur-echantillonnee ss x ss."""
    img = []
    for y in range(h):
        row = []
        for x in range(w):
            acc, aa = [0.0, 0.0, 0.0], 0.0
            for sy in range(ss):
                for sx in range(ss):
                    c, a = sample(x + (sx + 0.5) / ss, y + (sy + 0.5) / ss)
                    if a <= 0: continue
                    for i in range(3): acc[i] += c[i] * a
                    aa += a
            row.append([acc[i] / aa for i in range(3)] + [255 * aa / (ss * ss)] if aa > 0 else [0, 0, 0, 0])
        img.append(row)
    return img


def save(folder, name, w, h, img):
    os.makedirs(folder, exist_ok=True)
    png.write(os.path.join(folder, name + "@2x.png"), w, h, img)
    return w * h


# ---------------------------------------------------------------- HUD (v3, 2026-11-30)
# Mesures prises sur les captures du serveur MMO : l'interface du jeu est dessinee dans un espace de 1080 unites de haut
# (fenetre de 854 points -> 1 unite = 0,79 point ; 1,58 pixel en Retina). Chaque image est rendue a 2 px par unite pour
# sa taille d'affichage exacte (u = taille en unites), traits epais d'un nombre entier d'unites : bords francs.
def frame_ring(d, ring, light, dark, t):
    """Couleur d'un anneau bisaute : clair en haut a gauche, sombre en bas a droite (t = 0..1 le long de la diagonale)."""
    return mix(light, dark, t)


STEEL_L = (168, 178, 204)     # acier clair (cadre du portrait, v4 2026-12-01)
STEEL = (96, 106, 132)
STEEL_D = (46, 52, 70)
INK = (6, 7, 11)


def medallion(u=112, ro=43, ri=37, tip=55):
    """Cadre du portrait (v4, 2026-12-01, d'apres la capture de reference) : cercle d'acier pose sur un losange d'acier
    dont seules les quatre pointes depassent ; pointes remplies de bleu nuit ; INTERIEUR DU CERCLE TRANSPARENT (la tete
    du joueur, PlayerPortrait, est dessous) avec une ombre interieure ; gemme d'or a la pointe du haut.
    Proportions relevees sur la capture : cercle de rayon 43 dans un losange de demi-diagonale 55. Le portrait carre
    (60 u) a ses coins a 42,4 u du centre : caches par l'anneau (rayon exterieur 43)."""
    n, k = u * 2, 2
    C = u / 2

    def s(px, py):
        x, y = px / k, py / k
        r = math.hypot(x - C, y - C)
        dd = abs(x - C) + abs(y - C)
        t = (x + y) / (2 * u)
        g = abs(x - C) + abs(y - (C - ro + 1))              # gemme, sur le haut du cercle
        if g < 4.2:
            if g > 3.0: return INK, 1.0
            return mix(GOLD_L, GOLD, (y - (C - ro - 3)) / 8), 1.0
        if r < ri:
            if r > ri - 2.5: return (0, 0, 0), 0.5 * (r - (ri - 2.5)) / 2.5
            return (0, 0, 0), 0.0
        if r < ro:
            q = ro - r
            if q < 1 or 4 <= q < 5: return INK, 1.0
            if q < 4:
                col = mix(STEEL_L, STEEL_D, t * 1.15)
                if q < 2: col = mix(col, (255, 255, 255), 0.25 * (1 - t))
                return col, 1.0
            return STEEL_D, 0.95
        if dd < tip:
            p = (tip - dd) / math.sqrt(2)
            if p < 1 or 3 <= p < 4: return INK, 1.0
            if p < 3: return mix(STEEL_L, STEEL_D, t * 1.15), 1.0
            if 5 <= p < 6: return STEEL, 0.85                 # second filet, interieur
            return mix((20, 25, 39), (9, 11, 18), min(1.0, max(0.0, (r - ro) / (tip - ro)))), 0.95
        return (0, 0, 0), 0.0
    return n, n, render(n, n, s, ss=4)


def portrait_back(u=92):
    """Fond du portrait, sous la tete : disque bleu nuit eclaire au centre (visible autour de la tete, et seul si le
    portrait du client ne s'affiche pas)."""
    n, k = u * 2, 2
    c = n / 2

    def s(px, py):
        r = math.hypot(px - c, py - c)
        if r > c: return (0, 0, 0), 0.0
        return mix((52, 64, 94), (12, 16, 26), (r / c) ** 1.2), 1.0
    return n, n, render(n, n, s, ss=4)


def level_badge(u=34):
    """Losange du niveau, a la pointe basse du portrait : bord d'acier, fond bleu nuit."""
    n, k = u * 2, 2
    C = u / 2

    def s(px, py):
        x, y = px / k, py / k
        dd = abs(x - C) + abs(y - C)
        if dd > C - 0.3: return (0, 0, 0), 0.0
        p = (C - 0.3 - dd) / math.sqrt(2)
        if p < 0.8 or 2.6 <= p < 3.4: return INK, 1.0
        if p < 2.6: return mix(STEEL_L, STEEL_D, (x + y) / (2 * u) * 1.2), 1.0
        return mix((30, 38, 58), (12, 16, 26), y / u), 1.0
    return n, n, render(n, n, s, ss=4)


# grecque des coins du cartouche (coin haut gauche ; # = filet d'or), cellules de 1,5 u
FRET = ["#########",
        "#........",
        "#.#####..",
        "#.#...#..",
        "#.#.#.#..",
        "#.#.###..",
        "#.#......",
        "###......"]


def nameplate(uw=290, uh=84, orn_left=30):
    """Cartouche du nom (v4) : bleu nuit translucide en degrade (plus clair a droite), filets d'or d'1 u en haut et en bas,
    grecques aux quatre coins (celles de gauche a orn_left u, la partie gauche passe sous le portrait), trait d'or pale
    sous le nom (a 33 u) qui s'efface aux deux bouts."""
    w, h, k = uw * 2, uh * 2, 2
    cell = 1.15
    top, bot = 2.0, uh - 3.0
    ow = len(FRET[0]) * cell

    def fret(x, y):
        for ox, flip_x in ((orn_left, False), (uw - 2 - ow, True)):
            for oy, flip_y in ((top, False), (bot + 1 - len(FRET) * cell, True)):
                cx, cy = x - ox, y - oy
                if 0 <= cx < ow and 0 <= cy < len(FRET) * cell:
                    i, j = int(cy / cell), int(cx / cell)
                    if flip_y: i = len(FRET) - 1 - i
                    if flip_x: j = len(FRET[0]) - 1 - j
                    return FRET[i][j] == "#"
        return False

    def s(px, py):
        x, y = px / k, py / k
        if x > uw - 2: return (0, 0, 0), 0.0
        if fret(x, y): return mix(GOLD, GOLD_D, 0.25), 0.9
        if top <= y < top + 1 or bot <= y < bot + 1: return mix(GOLD, GOLD_D, 0.3), 0.8
        if top + 1 <= y < bot:
            fx = x / uw
            col = mix((19, 23, 37), (10, 12, 20), (y - top) / (bot - top))
            a = 0.82 - 0.16 * fx
            if 33 <= y < 34 and orn_left + 4 < x < uw - 18:
                f = min(1.0, (x - orn_left - 4) / 30, (uw - 18 - x) / 30)
                col, a = mix(col, GOLD_D, 0.75 * f), max(a, 0.5 * f + a * (1 - f))
            if x > uw - 4: a *= (uw - 2 - x) / 2
            return col, a
        return (0, 0, 0), 0.0
    return w, h, render(w, h, s, ss=2)


def party_row(uw=280, uh=46):
    w, h, k = uw * 2, uh * 2, 2

    def s(px, py):
        if px < 3 * k: return mix(GOLD_L, GOLD_D, py / h), 1.0
        if py > h - 1 * k: return (190, 200, 220), 0.25 * (1 - px / w)
        return mix((26, 34, 52), (12, 16, 26), py / h), 0.8 - 0.45 * px / w
    return w, h, render(w, h, s, ss=2)


def rounded_frame(u, rad, ring, fill_alpha=0.92):
    """Case carree a coins arrondis : bord sombre, anneau acier-or bisaute, filet sombre, fond bleu nuit, filet d'or."""
    n, k = u * 2, 2

    def sd(px, py, inset):
        qx = abs(px - n / 2) - (n / 2 - inset - rad * k)
        qy = abs(py - n / 2) - (n / 2 - inset - rad * k)
        return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - rad * k

    def s(px, py):
        d = sd(px, py, 0.5 * k)
        if d > 0: return (0, 0, 0), 0.0
        if d > -1.5 * k: return (6, 7, 11), 1.0
        if d > -(1.5 + ring) * k:
            return mix((236, 220, 180), (120, 96, 58), (px + py) / (2 * n) * 1.2), 1.0
        if d > -(2.5 + ring) * k: return (6, 7, 11), 1.0
        col = mix((34, 44, 66), (12, 16, 26), py / n)
        if -(4.5 + ring) * k < d < -(3.5 + ring) * k: col = mix(col, GOLD, 0.45)
        return col, fill_alpha
    return n, n, render(n, n, s, ss=4)


def skill_slot(u=64):
    return rounded_frame(u, 9, 3)


def skill_sig(u=80):
    n, k = u * 2, 2
    c = n / 2

    def s(px, py):
        r = math.hypot(px - c, py - c)
        if r > c - 0.5 * k: return (0, 0, 0), 0.0
        if r > c - 2 * k: return (6, 7, 11), 1.0
        if r > c - 7 * k:
            col = mix(GOLD_L, GOLD_D, (px + py) / (2 * n) * 1.2)
            if c - 4 * k < r < c - 3.2 * k and px + py < n: col = mix(col, (255, 255, 255), 0.3)
            return col, 1.0
        if r > c - 8 * k: return (6, 7, 11), 1.0
        col = mix((40, 52, 78), (12, 16, 26), r / (c - 8 * k))
        if abs(r - (c - 10.5 * k)) < 0.6 * k: col = mix(col, GOLD, 0.5)
        return col, 0.94
    return n, n, render(n, n, s, ss=4)


def keycap(u=24):
    n, k = u * 2, 2
    rad = 5 * k

    def s(px, py):
        qx, qy = abs(px - n / 2) - (n / 2 - 0.5 * k - rad), abs(py - n / 2) - (n / 2 - 0.5 * k - rad)
        d = math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - rad
        if d > 0: return (0, 0, 0), 0.0
        if d > -1 * k: return (6, 7, 11), 1.0
        if d > -2.2 * k: return mix((240, 230, 205), (160, 140, 104), py / n), 1.0
        return mix((44, 54, 78), (18, 22, 34), py / n), 1.0
    return n, n, render(n, n, s, ss=4)


def ring_mask(u=80):
    """Masque de la jauge d'energie de l'arme : anneau blanc pose sur l'anneau d'or de HudSkillSig."""
    n, k = u * 2, 2
    c = n / 2

    def s(px, py):
        r = math.hypot(px - c, py - c)
        return (255, 255, 255), 1.0 if c - 7 * k < r < c - 2 * k else 0.0
    return n, n, render(n, n, s, ss=4)


def disc_mask(u=64):
    """Masque du voile de recharge : disque blanc."""
    n = u * 2
    c = n / 2

    def s(px, py):
        return (255, 255, 255), 1.0 if math.hypot(px - c, py - c) < c - 1 else 0.0
    return n, n, render(n, n, s, ss=4)


# ---------------------------------------------------------------- HUD : barres de vie / mana, infos, avis
def bar_frame(w=64, h=44):
    """Cadre des barres (9 tranches, bord 6) : bord sombre de 1,5 u, filet clair d'1 u, fond tres sombre."""
    def s(px, py):
        e = min(px, py, w - 1 - px, h - 1 - py)
        if e < 3: return (4, 5, 8), 1.0
        if e < 5: return (168, 156, 128), 0.85
        return (8, 10, 16), 0.92
    return w, h, render(w, h, s, ss=1)


def bar_fill(top, bottom, w=128, h=32):
    """Remplissage : degrade vertical, reflet d'1 u en haut, ombre d'1 u en bas."""
    def s(px, py):
        col = mix(top, bottom, py / h)
        if py < 6: col = mix(col, (255, 255, 255), 0.3)
        if py >= h - 4: col = mix(col, (0, 0, 0), 0.3)
        return col, 1.0
    return w, h, render(w, h, s, ss=1)


def info_bar(w=160, h=88):
    """Bandeau d'infos (v4, 2026-12-01) colle au bord haut de l'ecran, ETIRE sur sa largeur (pas en 9 tranches) : bleu
    nuit translucide qui s'efface vers la gauche, filet d'or d'1 u en bas qui s'efface de meme."""
    def s(px, py):
        fx = px / w
        fade = min(1.0, fx / 0.12) ** 1.6          # 2026-12-08 : bandeau ramene a 700 u, fondu court (0.35 avant)
        if py >= h - 2: return GOLD, 0.5 * fade
        return mix((20, 26, 40), (10, 13, 21), py / h), 0.88 * fade
    return w, h, render(w, h, s, ss=1)


def notice_badge(u=32):
    n, k = u * 2, 2
    c = n / 2

    def s(px, py):
        r = math.hypot(px - c, py - c)
        if r > c: return (0, 0, 0), 0.0
        if r > c - 1.5 * k: return (6, 7, 11), 1.0
        if r > c - 4 * k: return mix(GOLD_L, GOLD_D, (px + py) / (2 * n) * 1.2), 1.0
        return mix((90, 64, 22), (40, 28, 10), r / c), 1.0
    return n, n, render(n, n, s, ss=4)


def notice_plate(uw=220, uh=34):
    w, h, k = uw * 2, uh * 2, 2

    def s(px, py):
        fx = px / w
        if py >= h - 1 * k: return GOLD, 0.9 * (1 - fx)
        if py < 1 * k: return (200, 210, 230), 0.2 * (1 - fx)
        return mix((26, 34, 52), (12, 16, 26), py / h), 0.85 * (1 - fx) ** 0.7
    return w, h, render(w, h, s, ss=2)


# ---------------------------------------------------------------- icones nettes (2026-11-30)
# Formes par distance signee (sd < 0 dedans), contour sombre de 2 px, rendu a 2x de la taille affichee, sur-echantillonne
# 4x4 : bords francs et lisses au lieu d'images d'objets reduites.
def sd_circle(px, py, cx, cy, r):
    return math.hypot(px - cx, py - cy) - r


def sd_box(px, py, cx, cy, hw, hh, r=0.0):
    qx, qy = abs(px - cx) - hw + r, abs(py - cy) - hh + r
    return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r


def icon(n, shape, top, bottom, outline=(10, 8, 6), line=2.2, base=52):
    """shape(px, py) -> distance signee, dessinee dans un carre de base x base (mise a l'echelle de n) ; remplissage en
    degrade vertical, contour sombre, reflet en haut a gauche."""
    k = base / n

    def s(px, py):
        x, y = px * k, py * k
        d = shape(x, y)
        if d > line: return (0, 0, 0), 0.0
        if d > 0: return outline, 1.0
        col = mix(top, bottom, y / base)
        if d > -2.2 and (x + y) < base * 0.9: col = mix(col, (255, 255, 255), 0.25)
        return col, 1.0
    return n, n, render(n, n, s, ss=4)


def trophy(n=52):
    c = 26

    def sh(px, py):
        bowl = sd_box(px, py, c, 9, 14, 3.5) if py < 12 else sd_circle(px, py, c, 12, 14)
        left = max(abs(sd_circle(px, py, c - 14, 15, 6)) - 2.4, px - (c - 14))
        right = max(abs(sd_circle(px, py, c + 14, 15, 6)) - 2.4, (c + 14) - px)
        stem = sd_box(px, py, c, 32, 3, 6)
        base_ = sd_box(px, py, c, 42, 11, 4, 1.5)
        return min(bowl, left, right, stem, base_)
    return icon(n, sh, (255, 228, 140), (176, 112, 30))


def bell(n=52):
    c = 26

    def sh(px, py):
        dome = sd_circle(px, py, c, 22, 14) if py < 22 else sd_box(px, py, c, 28, 14 + (py - 22) * 0.35, 6)
        rim = sd_box(px, py, c, 37, 19, 3, 2)
        knob = sd_circle(px, py, c, 7, 3.5)
        clap = sd_circle(px, py, c, 44, 4.5)
        return min(dome, rim, knob, clap)
    return icon(n, sh, (240, 244, 250), (150, 162, 182))


def friends(n=52):
    """Deux bustes (ami devant, ami derriere decale) : bouton Amis de la barre du menu (2026-12-01)."""
    def bust(px, py, cx, cy, k):
        head = sd_circle(px, py, cx, cy - 9 * k, 7.5 * k)
        body = max(sd_circle(px, py, cx, cy + 12 * k, 13 * k), py - (cy + 13 * k))
        return min(head, body)

    def sh(px, py):
        back = bust(px, py, 33, 22, 0.82)
        front = bust(px, py, 21, 27, 1.0)
        gap = bust(px, py, 21, 27, 1.0) - 3.0                   # liseré qui detache l'ami de devant
        return min(max(back, -gap), front)
    return icon(n, sh, (240, 244, 250), (150, 162, 182))


def lock(n=32):
    c = 26

    def sh(px, py):
        body = sd_box(px, py, c, 34, 15, 12, 3)
        shackle = max(abs(sd_circle(px, py, c, 20, 10)) - 3.4, py - 22)
        hole = sd_circle(px, py, c, 33, 3.2)
        return max(min(body, shackle), -hole)
    return icon(n, sh, (226, 214, 190), (140, 120, 86))


def badge_red(n=36):
    c = n / 2

    def s(px, py):
        r = math.hypot(px - c, py - c)
        if r > c - 1: return (0, 0, 0), 0.0
        if r > c - 3.5: return (40, 6, 6), 1.0
        return mix((240, 80, 70), (170, 30, 30), py / n), 1.0
    return n, n, render(n, n, s, ss=4)


# ---------------------------------------------------------------- HUD : quetes
def quest_fade(w=128, h=32):
    """Fond du suivi des quetes : s'assombrit vers la droite (bord de l'ecran)."""
    def s(px, py):
        return NIGHT, 0.5 * (px / w) ** 1.6
    return w, h, render(w, h, s, ss=1)


def quest_header(w=760, h=32):
    """Filet du suivi : petit losange creux a gauche, ligne d'or qui s'efface vers la droite."""
    def s(px, py):
        c = h / 2
        d = abs(px - 14) + abs(py - c)
        if 7 < d < 10.5: return GOLD_L, 1.0
        if px > 26 and abs(py - c) < 1.2: return GOLD, 0.85 * (1 - (px - 26) / (w - 26)) ** 0.8
        return (0, 0, 0), 0.0
    return w, h, render(w, h, s, ss=2)


# ---------------------------------------------------------------- menu : barre de navigation
def nav_bar(w=64, h=88):
    """Bande du haut de l'ecran (9 tranches, bord 8) : bleu nuit, filet d'or en bas."""
    def s(px, py):
        if py > h - 3: return GOLD, 0.55
        if py > h - 5: return (0, 0, 0), 0.6
        return mix((24, 30, 46), (13, 17, 27), py / h), 0.97
    return w, h, render(w, h, s, ss=1)


def nav_tab_active(w=64, h=88):
    """Onglet actif : degrade d'or, filet clair en haut, bord sombre (9 tranches, bord 10)."""
    def s(px, py):
        if px < 2 or px > w - 3 or py < 2: return (60, 40, 14), 1.0
        if py < 5: return GOLD_L, 1.0
        return mix((214, 166, 74), (122, 84, 30), py / h), 1.0
    return w, h, render(w, h, s, ss=1)


def nav_tab_hover(w=64, h=88):
    def s(px, py):
        if py > h - 6: return GOLD, 0.6
        return (255, 255, 255), 0.06
    return w, h, render(w, h, s, ss=1)


def nav_notch(w=28, h=14):
    """Petite pointe sous l'onglet actif."""
    def s(px, py):
        if py < h - abs(px - w / 2) * (h / (w / 2)) and py >= 0:
            return mix((176, 128, 52), (122, 84, 30), py / h), 1.0
        return (0, 0, 0), 0.0
    return w, h, render(w, h, s)


def nav_button(w=64, h=64):
    """Bouton encadre (Inventaire, fermer) : bord acier-or, fond bleu nuit (9 tranches, bord 8)."""
    def s(px, py):
        e = min(px, py, w - 1 - px, h - 1 - py)
        if e < 2: return mix((200, 186, 150), (120, 100, 66), py / h), 1.0
        if e < 3: return (6, 8, 12), 1.0
        return mix((40, 50, 72), (20, 26, 40), py / h), 1.0
    return w, h, render(w, h, s, ss=1)


def nav_button_hover(w=64, h=64):
    def s(px, py):
        e = min(px, py, w - 1 - px, h - 1 - py)
        if e < 2: return GOLD_L, 1.0
        if e < 3: return (6, 8, 12), 1.0
        return mix((70, 62, 40), (36, 32, 24), py / h), 1.0
    return w, h, render(w, h, s, ss=1)


total = 0
total += save(HUD, "HudMedallion", *medallion())
total += save(HUD, "HudLevelBadge", *level_badge())
total += save(HUD, "HudNameplate", *nameplate())
total += save(HUD, "HudPortraitBack", *portrait_back(76))
total += save(HUD, "HudPartyRow", *party_row(290, 46))
total += save(HUD, "HudSkillSlot", *skill_slot())
total += save(HUD, "HudSkillSig", *skill_sig())
total += save(HUD, "HudSkillKey", *keycap())
total += save(HUD, "HudRingMask", *ring_mask())
total += save(HUD, "HudDiscMask", *disc_mask())
total += save(HUD, "HudBarFrame", *bar_frame())
total += save(HUD, "HudHpFill", *bar_fill((226, 72, 64), (140, 28, 30)))
total += save(HUD, "HudManaFill", *bar_fill((84, 150, 236), (30, 70, 160)))
total += save(HUD, "HudInfoBar", *info_bar())
total += save(HUD, "HudNoticeBadge", *notice_badge())
total += save(HUD, "HudNoticePlate", *notice_plate())
total += save(SYSTEM, "IconTrophy", *trophy())
total += save(SYSTEM, "IconBell", *bell())
total += save(SYSTEM, "IconFriends", *friends())
total += save(SYSTEM, "IconLock", *lock())
total += save(SYSTEM, "BadgeRed", *badge_red())
total += save(HUD, "HudIconBell", *bell(52))
total += save(HUD, "HudBadgeRed", *badge_red(40))
total += save(QUEST, "QTrackFade", *quest_fade())
total += save(QUEST, "QTrackHeader", *quest_header())
total += save(SYSTEM, "NavTabActive", *nav_tab_active())
total += save(SYSTEM, "NavTabHover", *nav_tab_hover())
total += save(SYSTEM, "NavNotch", *nav_notch())
total += save(SYSTEM, "NavButton", *nav_button())
total += save(SYSTEM, "NavButtonHover", *nav_button_hover())
# ---------------------------------------------------------------- menu : onglet Apercu (v3, 2026-12-01)
def ap_card(w=64, h=64):
    """Carte (9 tranches, bord 12) : liseré sombre, filet acier d'1 u, fond bleu nuit, leger degrade."""
    def s(px, py):
        e = min(px, py, w - 1 - px, h - 1 - py)
        if e < 2: return (5, 7, 11), 1.0
        if e < 4: return (58, 72, 100), 1.0
        return mix((24, 31, 47), (17, 22, 34), py / h), 0.96
    return w, h, render(w, h, s, ss=1)


def ap_slot(u=60):
    """Case d'objet : bord sombre, filet acier, fond translucide (la silhouette posee dessous reste visible)."""
    n, k = u * 2, 2

    def sd(px, py, inset, rad):
        qx = abs(px - n / 2) - (n / 2 - inset - rad)
        qy = abs(py - n / 2) - (n / 2 - inset - rad)
        return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - rad

    def s(px, py):
        d = sd(px, py, 0.5, 3 * k)
        if d > 0: return (0, 0, 0), 0.0
        if d > -1 * k: return (5, 7, 11), 1.0
        if d > -2 * k: return mix((84, 100, 132), (52, 64, 88), py / n), 1.0
        if d > -3 * k and py < n / 2: return (255, 255, 255), 0.07
        return mix((20, 27, 42), (12, 16, 26), py / n), 0.62
    return n, n, render(n, n, s, ss=4)


def ap_slot_mark(u=60):
    """Case de l'inventaire, de la barre et du sac a dos (v4, 2026-12-01, comme les cases a embleme de la reference) :
    ApSlot avec l'embleme d'Eldanior en filigrane (deux losanges emboites et un coeur), visible quand la case est vide."""
    n, k = u * 2, 2
    w, h, base = ap_slot(u)
    c = n / 2

    def mark(px, py):
        d = abs(px - c) + abs(py - c) * 1.15
        if 30 <= d <= 34 or 18 <= d <= 21: return 0.20
        if d < 7: return 0.24
        if abs(px - c) < 1.2 and 34 < abs(py - c) * 1.15 < 44: return 0.14
        return 0.0
    out = []
    for y in range(h):
        row = []
        for x in range(w):
            p = list(base[y][x])
            a = sum(mark(x + (i + 0.5) / 3, y + (j + 0.5) / 3) for i in range(3) for j in range(3)) / 9
            if a > 0 and p[3] > 0:
                p = [p[i] * (1 - a) + (150, 166, 192)[i] * a for i in range(3)] + [p[3]]
            row.append(p)
        out.append(row)
    return w, h, out


def ap_tile(w=48, h=48):
    """Tuile de metier (9 tranches, bord 8) : fond bleu nuit, filet acier, reflet en haut."""
    def s(px, py):
        e = min(px, py, w - 1 - px, h - 1 - py)
        if e < 2: return (5, 7, 11), 1.0
        if e < 4: return (62, 76, 104), 1.0
        if e < 6 and py < h / 2: return (255, 255, 255), 0.06
        return mix((30, 39, 58), (19, 25, 38), py / h), 0.97
    return w, h, render(w, h, s, ss=1)


def ap_ornament(uw=24, uh=12):
    """Ornement pose au milieu du bord haut d'une carte : losange d'or et deux traits."""
    w, h, k = uw * 2, uh * 2, 2
    cx, cy = w / 2, h / 2

    def s(px, py):
        d = abs(px - cx) + abs(py - cy) * 1.1
        if d <= 7 * k: return (GOLD_L if d <= 5.4 * k else (6, 7, 11)), 1.0
        if abs(py - cy) <= 0.6 * k and abs(px - cx) < w / 2 - 1: return GOLD, 0.9
        return (0, 0, 0), 0.0
    return w, h, render(w, h, s, ss=4)


total += save(SYSTEM, "ApCard", *ap_card())
total += save(SYSTEM, "ApSlot", *ap_slot())
total += save(SYSTEM, "ApSlotMark", *ap_slot_mark())
total += save(SYSTEM, "ApTile", *ap_tile())
total += save(SYSTEM, "ApOrnament", *ap_ornament())
print(f"Textures du HUD et de la navigation ecrites ({total / 1e6:.3f} Mpx)")
