"""Bibliotheque des tenues des maisons nobles (2026-12-16, refonte « une identite par maison », docs/plan-familles.md).

Contenu :
  - House : palette d'une maison (etoffes, acier, metal precieux, fourrure, gemme, motif) et son blason ;
  - peintures : etoffes (velours, soie, lin, laine), matelasse, mi-parti, brocart a motif de la maison, lamelles, ecailles,
    miroirs, hermine, fourrure, frises brodees de motifs (plus de « code-barres » de runes) ;
  - pieces : casques (chapel de fer, salade, grand heaume, barbute, spangenhelm a masque, casque conique a camail, armet),
    coiffes (chapeau pointu, chaperon a cornette, corno ducale, berretta, bonnet carre, turban, chapka, capuche drapee),
    couronnes, halos, cornes et bois, robes longues (jupes sur les cuisses et les mollets), manches pendantes ou evasees,
    capes et demi-capes, chaussures (poulaines, babouches, bottes fourrees).

Les maisons composent ces pieces dans maisons_styles.py ; gen_maisons.py ecrit les objets.
Repere (unites, 4 px/unite) : tete x +-16, z +-16 (visage en +Z), y -16 (cou) a 16 (haut du crane) ; torse 32 x 24 ; bras a
x -17 (epaule y 13, coude y -9) ; avant-bras du coude (y 8) au poignet (y -2) ; cuisse de la hanche (y 10) au genou (y -12) ;
mollet du genou (y 12) a la cheville (y -10) ; pied de y -3.75 (semelle) a 4.75, pointe en +Z.
"""
import math
import random

import gen_runkandel as rk
from armor_kit import (box, canvas, disc, finish, mix, noise, put, q_axis, quad, rect, rod, plank, sym, piece, mirror,  # noqa: F401
                       stroke, fbm, smooth, border)
import blason
import familles

D = rk.D
octa, yaw, harden, stamp = rk.octa, rk.yaw, rk.harden, rk.stamp


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def tilt(deg):
    return q_axis((1, 0, 0), deg)


def roll(deg):
    return q_axis((0, 0, 1), deg)


def qm(a, b):
    import armor_kit
    return armor_kit.qmul(a, b)


# ---------------------------------------------------------------------------------------------------------------------
# Palettes
# ---------------------------------------------------------------------------------------------------------------------
GOLD = ((222, 170, 70), (128, 82, 28), (255, 232, 156))
SILVER = ((200, 206, 218), (104, 110, 126), (248, 250, 255))
BRONZE = ((184, 120, 64), (96, 56, 26), (238, 186, 128))

DARK_FUR = ((44, 36, 32), (16, 13, 12), (104, 90, 76))
WHITE_FUR = ((236, 236, 240), (150, 156, 170), (255, 255, 255))
GREY_FUR = ((120, 116, 112), (52, 50, 50), (196, 192, 186))
SABLE = ((70, 52, 40), (26, 18, 14), (140, 112, 86))
WOLF = ((118, 108, 96), (46, 40, 36), (186, 176, 160))
BEAR = ((74, 54, 40), (28, 20, 14), (128, 98, 72))

RUBY = ((214, 30, 44), (255, 150, 140))
SAPPHIRE = ((40, 78, 196), (176, 206, 255))
EMERALD = ((24, 150, 86), (170, 255, 200))
AMETHYST = ((150, 62, 206), (236, 196, 255))
TOPAZ = ((236, 150, 30), (255, 226, 150))
ICE = ((120, 210, 255), (236, 250, 255))
CRYSTAL = ((70, 170, 255), (220, 246, 255))

STEEL_POLI = ((140, 148, 164), (74, 82, 100), (206, 214, 226))
STEEL_BLANC = ((198, 204, 216), (96, 104, 124), (252, 252, 255))
STEEL_BLEUI = ((70, 88, 132), (28, 36, 62), (150, 172, 220))
STEEL_NOIR = ((62, 62, 68), (22, 22, 26), (120, 120, 132))
STEEL_FER = ((104, 106, 110), (46, 48, 52), (166, 168, 174))
STEEL_GIVRE = ((176, 196, 214), (78, 96, 120), (236, 246, 255))
STEEL_DORE = ((204, 160, 74), (110, 72, 26), (255, 228, 150))
STEEL_SOMBRE = ((86, 70, 64), (34, 26, 24), (150, 128, 114))

LINEN = ((232, 226, 210), (176, 166, 146), (250, 248, 240))
IVORY_SILK = ((240, 234, 222), (186, 176, 160), (255, 255, 250))
BLACK_CLOTH = ((34, 32, 36), (12, 11, 13), (78, 74, 80))
BONE = ((226, 214, 186), (140, 124, 96), (250, 244, 226))
LEATHER = (rk.LEATHER, rk.LEATHER_DARK, rk.LEATHER_LIGHT)
DARK_LEATHER = ((52, 34, 26), (20, 12, 10), (100, 70, 52))


class House:
    """Palette d'une maison. cloth = etoffe principale, accent = seconde etoffe (doublures, mi-parti, sous-robes),
    motif = motif brode de la maison (soleil, etoile, grenade, tour, crocs, flocon, entrelacs, piece, arabesque, ecaille)."""

    def __init__(self, hid, cloth, accent, steel, metal, fur, gem, motif, founder, flavor, sets=None, arms_color=None):
        self.id, self.founder, self.flavor, self.motif = hid, founder, flavor, motif
        self.cloth, self.accent = cloth, accent
        self.steel, self.metal, self.fur, self.gem = steel, metal, fur, gem
        self.dark_steel = (shade(steel[0], 0.32), shade(steel[0], 0.12), shade(steel[0], 0.62))
        self.sets = sets
        self.arms_color = arms_color or dict((f[0], f[2]) for f in familles.FAMILIES)[hid]
        self.arms_kind = dict((f[0], f[3]) for f in familles.FAMILIES)[hid]
        self._arms = {}

    def arms(self, width_u, rank="chevalier"):
        """Ecu decoupe en alpha, width_u unites de large."""
        key = (width_u, rank)
        if key not in self._arms:
            px = int(width_u * D)
            if self.id == "Runkandel":
                img = rk.arms_image("recrue" if rank == "recrue" else "capitaine", width_u)
            else:
                img = familles.arms(self.arms_color, self.arms_kind, px, px=max(48, px))
            self._arms[key] = harden(img)
        return self._arms[key]


# ---------------------------------------------------------------------------------------------------------------------
# Motifs (dessines en pixels, centre cx, cy, rayon r)
# ---------------------------------------------------------------------------------------------------------------------
def motif(img, kind, cx, cy, r, c, light=None):
    light = light or c
    if kind == "soleil":
        for k in range(12):
            a = k * math.pi / 6
            rr = r if k % 2 == 0 else r * 0.72
            stroke(img, [(cx + math.cos(a) * r * 0.42, cy + math.sin(a) * r * 0.42), (cx + math.cos(a) * rr, cy + math.sin(a) * rr)], c, 0.55)
        disc(img, cx, cy, r * 0.4, c)
        disc(img, cx - r * 0.1, cy - r * 0.1, r * 0.18, light)
    elif kind == "etoile":
        for k in range(8):
            a = k * math.pi / 4
            rr = r if k % 2 == 0 else r * 0.5
            stroke(img, [(cx, cy), (cx + math.cos(a) * rr, cy + math.sin(a) * rr)], c, 0.5)
        disc(img, cx, cy, r * 0.22, light)
    elif kind == "cristal":
        pts = [(cx, cy - r), (cx + r * 0.42, cy - r * 0.2), (cx + r * 0.3, cy + r), (cx - r * 0.3, cy + r), (cx - r * 0.42, cy - r * 0.2)]
        blason.fill(img, pts, c)
        stroke(img, [(cx, cy - r), (cx, cy + r)], light, 0.4)
    elif kind == "piece":
        disc(img, cx, cy, r, c)
        disc(img, cx, cy, r * 0.75, shade(c, 0.8))
        disc(img, cx - r * 0.25, cy - r * 0.25, r * 0.3, light)
        rect(img, cx - r * 0.18, cy - r * 0.18, cx + r * 0.18, cy + r * 0.18, shade(c, 0.4))
    elif kind == "flocon":
        for k in range(6):
            a = k * math.pi / 3
            ex, ey = cx + math.cos(a) * r, cy + math.sin(a) * r
            stroke(img, [(cx, cy), (ex, ey)], c, 0.5)
            mx, my = cx + math.cos(a) * r * 0.6, cy + math.sin(a) * r * 0.6
            for s in (-1, 1):
                b = a + s * 0.7
                stroke(img, [(mx, my), (mx + math.cos(b) * r * 0.3, my + math.sin(b) * r * 0.3)], c, 0.45)
        disc(img, cx, cy, r * 0.15, light)
    elif kind == "vague":                                                       # arabesque : volute double
        pts = [(cx - r + 2 * r * t / 16.0, cy + math.sin(t / 16.0 * math.pi * 2) * r * 0.45) for t in range(17)]
        stroke(img, pts, c, 0.55)
        disc(img, cx - r * 0.5, cy - r * 0.45, r * 0.2, light)
        disc(img, cx + r * 0.5, cy + r * 0.45, r * 0.2, light)
    elif kind == "entrelacs":
        for s in (1, -1):
            pts = [(cx - r + 2 * r * t / 16.0, cy + s * math.sin(t / 16.0 * math.pi * 2) * r * 0.6) for t in range(17)]
            stroke(img, pts, c, 0.5)
        disc(img, cx, cy, r * 0.18, light)
    elif kind == "grenade":
        disc(img, cx, cy + r * 0.15, r * 0.7, c)
        blason.fill(img, [(cx - r * 0.35, cy - r * 0.45), (cx, cy - r), (cx + r * 0.35, cy - r * 0.45)], c)
        for k in range(5):
            disc(img, cx + (k - 2) * r * 0.22, cy + r * 0.2 + (k % 2) * r * 0.18, r * 0.11, light)
    elif kind == "tour":
        rect(img, cx - r * 0.5, cy - r * 0.5, cx + r * 0.5, cy + r, c)
        for k in range(3):
            rect(img, cx - r * 0.7 + k * r * 0.55, cy - r, cx - r * 0.4 + k * r * 0.55, cy - r * 0.45, c)
        rect(img, cx - r * 0.15, cy + r * 0.3, cx + r * 0.15, cy + r, shade(c, 0.35))
    elif kind == "crocs":
        for s in (-1, 1):
            blason.fill(img, [(cx + s * r * 0.15, cy - r), (cx + s * r * 0.65, cy - r * 0.4), (cx + s * r * 0.2, cy + r)], c)
        disc(img, cx, cy - r * 0.6, r * 0.18, light)
    elif kind == "ecaille":
        for k in range(3):
            disc(img, cx + (k - 1) * r * 0.66, cy, r * 0.38, c)
            disc(img, cx + (k - 1) * r * 0.66, cy - r * 0.12, r * 0.24, light)
    else:
        disc(img, cx, cy, r * 0.5, c)


def motif_band(img, y0, y1, ground, gold, kind, step=None, edge=True):
    """Frise brodee : fond, deux filets et une suite de motifs de la maison."""
    w = len(img[0])
    y0, y1 = int(y0), int(y1)
    if y1 - y0 < 4:
        return
    rect(img, 0, y0, w, y1, ground)
    if edge:
        rect(img, 0, y0, w, y0 + 1, gold)
        rect(img, 0, y1 - 1, w, y1, gold)
    r = (y1 - y0) / 2.0 - 1.5
    step = step or max(6, int(r * 2.6))
    for x in range(int(step / 2), w, step):
        motif(img, kind, x, (y0 + y1) / 2.0, r, gold, shade(gold, 1.25))


def motif_band_v(img, x0, x1, ground, gold, kind):
    """Frise verticale (devant d'une robe, etole)."""
    h = len(img)
    x0, x1 = int(x0), int(x1)
    rect(img, x0, 0, x1, h, ground)
    rect(img, x0, 0, x0 + 1, h, gold)
    rect(img, x1 - 1, 0, x1, h, gold)
    r = (x1 - x0) / 2.0 - 1.5
    step = max(6, int(r * 2.8))
    for y in range(int(step / 2), h, step):
        motif(img, kind, (x0 + x1) / 2.0, y, r, gold, shade(gold, 1.25))


# ---------------------------------------------------------------------------------------------------------------------
# Peintures
# ---------------------------------------------------------------------------------------------------------------------
def fabric(c, sheen=0.25, fold=0.022, grain=0.08, kind="velours", seams=True):
    """Etoffe unie : velours (plis larges), soie (reflet), laine ou lin (grain)."""
    g, l, d = c

    def paint(face, w, h, seed):
        img = canvas(w, h, g)
        for y in range(h):
            for x in range(w):
                f = fbm(x * fold + seed * 0.2, y * fold * 0.4 + seed * 0.1)
                if kind == "soie":
                    f = 0.5 + sheen * math.sin(x * 0.11 + f * 4) * 0.8
                k = mix(d, g, f * 1.6) if f < 0.62 else mix(g, l, (f - 0.62) * 2)
                if kind in ("laine", "lin"):
                    k = shade(k, 1 + grain * (noise(x * 0.9 + seed, y * 0.9) - 0.5))
                img[y][x][:3] = list(k)
        if seams and face not in ("top", "bottom") and w >= 20 and h >= 16:          # coutures piquees aux aretes
            for x in (1, w - 2):
                rect(img, x, 0, x + 1, h, d, 0.45)
            for x in (3, w - 4):
                for y in range(1, h - 1, 4):
                    put(img, x, y, l, 0.55)
                    put(img, x, y + 1, l, 0.55)
        return finish(img, face, edges=False)
    return paint


def decorate(base, front=None, sides=None, any_side=None, tops=False):
    """Ajoute des ornements a une peinture : front(img, w, h) sur la face avant, any_side sur toutes les faces laterales."""
    def paint(face, w, h, seed):
        img = base(face, w, h, seed)
        side = face not in ("top", "bottom")
        if any_side and (side or tops):
            any_side(img, w, h, face)
        if front and face == "front":
            front(img, w, h)
        if sides and face in ("left", "right"):
            sides(img, w, h)
        return img
    return paint


def hemmed(c, metal, kind, bottom=12, top=0, fabric_kind="velours", motif_field=0):
    """Etoffe a ourlet brode du motif de la maison (bas, et haut si top)."""
    base = brocade(c, metal, kind, motif_field) if motif_field else fabric(c, kind=fabric_kind)

    def orn(img, w, h, face):
        if bottom and h > bottom * 2:
            motif_band(img, h - bottom, h - 1, shade(c[2], 0.8), metal, kind)
        if top and h > top * 2:
            motif_band(img, 1, top, shade(c[2], 0.8), metal, kind)
    return decorate(base, any_side=orn)


def brocade(c, metal, kind, step=22, k=0.55):
    """Brocart : etoffe semee du motif de la maison, ton sur ton rehausse de metal."""
    base = fabric(c)
    g, l, d = c

    def paint(face, w, h, seed):
        img = base(face, w, h, seed)
        col = mix(l, metal, k)
        for j, y in enumerate(range(step // 2, h, step)):
            for x in range((step // 2) + (j % 2) * (step // 2), w + step, step):
                motif(img, kind, x - step // 2, y, step * 0.28, col, shade(col, 1.2))
        return img
    return paint


def quilted(c, line=None, step=9):
    """Gambeson matelasse : losanges piques, bourrelets ombres."""
    g, l, d = c
    line = line or shade(d, 0.8)

    def paint(face, w, h, seed):
        img = canvas(w, h, g)
        for y in range(h):
            for x in range(w):
                u = ((x + y) % step) / float(step)
                v = ((x - y) % step) / float(step)
                k = 0.78 + 0.32 * math.sin(u * math.pi) * math.sin(v * math.pi) + 0.06 * (noise(x * 0.6 + seed, y * 0.6) - 0.5)
                col = mix(d, g, k * 1.3) if k < 0.77 else mix(g, l, (k - 0.77) * 2.5)
                if (x + y) % step == 0 or (x - y) % step == 0:
                    col = line
                img[y][x][:3] = list(col)
        return finish(img, face, edges=False)
    return paint


def parti(c1, c2, motif_kind=None, metal=None):
    """Mi-parti : moitie gauche c1, moitie droite c2 (livrees)."""
    a, b = fabric(c1), fabric(c2)

    def paint(face, w, h, seed):
        img = a(face, w, h, seed)
        if face in ("front", "back", "top", "bottom"):
            right = b(face, w, h, seed + 1)
            for y in range(h):
                for x in range(w // 2, w):
                    img[y][x] = right[y][x]
        elif face == "left":
            img = b(face, w, h, seed + 1)
        if motif_kind and metal and face == "front":
            motif(img, motif_kind, w / 2.0, h * 0.38, min(w, h) * 0.2, metal, shade(metal, 1.2))
        return img
    return paint


def lamellar(c, dark, light, lace, row=7, col=4):
    """Lamelles : petites plaques verticales en rangs, lacees."""
    def paint(face, w, h, seed):
        img = canvas(w, h, c)
        for y in range(h):
            r = y // row
            yy = y % row
            for x in range(w):
                xx = (x + (r % 2) * (col // 2)) % col
                k = 0.55 + 0.35 * math.cos((xx / float(col) - 0.4) * math.pi) - 0.25 * (yy / float(row))
                k += 0.08 * (noise(x * 0.4 + seed, y * 0.4) - 0.5)
                cc = mix(dark, c, k * 1.6) if k < 0.62 else mix(c, light, (k - 0.62) * 2.2)
                if xx == 0:
                    cc = shade(dark, 0.7)
                if yy == row - 1:
                    cc = lace if x % 3 else shade(lace, 0.6)
                img[y][x][:3] = list(cc)
        return finish(img, face, edges=False)
    return paint


def scales(c, dark, light, rim, size=10):
    """Ecailles imbriquees (dragon), pointe en bas."""
    return rk.engraved_scales(c, rim, size)


def plate_paint(steel, gold=None, **kw):
    c, d, l = steel
    kw.setdefault("ground", shade(d, 0.5))
    return rk.steel(c, d, l, gold=gold, **kw)


def metal_paint(metal, lames=0):
    m, s, b = metal
    return rk.steel(m, s, b, gold=b, lames=lames)


def fur_paint(fur, shaggy=0):
    return rk.fur(*fur, shaggy=shaggy)


def leather_paint(c=LEATHER, stitch=None, tooled=False):
    g, d, l = c
    return rk.fine_leather(g, stitch, stitch if tooled else None, tooled=tooled, dark=d, light=l)


def gem_paint(gem):
    return rk.gem(*gem)


def bone_paint(face, w, h, seed):
    g, d, l = BONE
    img = canvas(w, h, g)
    for y in range(h):
        for x in range(w):
            k = 0.85 + 0.25 * noise(x * 0.3 + seed, y * 0.12)
            img[y][x][:3] = list(mix(d, l, k - 0.35))
    return finish(img, face, edges=False)


def glow_paint(c, core=(255, 255, 255)):
    def paint(face, w, h, seed):
        img = canvas(w, h, c)
        for y in range(h):
            for x in range(w):
                d = math.hypot((x + 0.5) / w - 0.5, (y + 0.5) / h - 0.5) * 2
                img[y][x][:3] = list(mix(core, c, min(1.0, d * 1.2)))
        return img
    return paint


def ermine_paint(face, w, h, seed):
    return rk.ermine(face, w, h, seed)


def mirror_disc(metal, steel, rim_motif, size_u):
    """Plaque-miroir ronde (armures d'Orient) : disque poli, rosace gravee, rivets."""
    m, s, b = metal
    px = int(size_u * D)
    img = blason.layer(px, px)
    c = px / 2.0
    for y in range(px):
        for x in range(px):
            d = math.hypot(x + 0.5 - c, y + 0.5 - c) / c
            if d <= 1:
                if d > 0.86:
                    col = mix(m, s, (d - 0.86) * 5)
                else:
                    k = 0.5 + 0.45 * math.cos((x / float(px) - 0.35) * math.pi * 1.3)
                    col = mix(steel[1], steel[2], k)
                img[y][x] = list(col) + [255]
    for k in range(10):
        a = k * math.pi / 5
        disc(img, c + math.cos(a) * c * 0.93, c + math.sin(a) * c * 0.93, max(1, px * 0.03), b)
    motif(img, rim_motif, c, c, c * 0.45, m, b)
    return harden(img)


def halo_image(metal, size_u, rays=16):
    """Halo solaire : disque ajoure a rayons alternes (couronne de l'Aube)."""
    m, s, b = metal
    px = int(size_u * D)
    img = blason.layer(px, px)
    c = px / 2.0
    for y in range(px):
        for x in range(px):
            dx, dy = x + 0.5 - c, y + 0.5 - c
            d = math.hypot(dx, dy) / c
            a = math.atan2(dy, dx)
            ray = abs(math.cos(a * rays / 2.0))
            reach = 0.62 + 0.38 * ray ** 6 if int((a + math.pi) / (2 * math.pi) * rays) % 2 == 0 else 0.62 + 0.24 * ray ** 6
            if 0.5 <= d <= reach:
                col = mix(b, m, (d - 0.5) / 0.5)
                img[y][x] = list(col) + [255]
            elif 0.46 <= d < 0.5:
                img[y][x] = list(s) + [255]
    return harden(img)


def flat_shape(w_u, h_u, pts, paint_fn, seed=3):
    """Pan plat decoupe (polygone en coordonnees 0-1) rempli par une peinture."""
    W, H = int(w_u * D), int(h_u * D)
    tex = paint_fn("front", W, H, seed)
    mask = blason.layer(W, H)
    blason.fill(mask, [(x * W, y * H) for x, y in pts], (255, 255, 255))
    for y in range(H):
        for x in range(W):
            if not mask[y][x][3]:
                tex[y][x][3] = 0
            else:
                tex[y][x][3] = 255
    return tex


def plume_image(c, w_u=40, h_u=22, seed=3, tip=(240, 236, 228)):
    """Plume vue de profil (pied a droite, +Z), aux couleurs donnees (fond, clair, sombre)."""
    W, H_ = int(w_u * D), int(h_u * D)
    img = blason.layer(W, H_)
    ground, dark = c[1], c[2]
    spine = blason.curve([(0.97, 0.94), (0.8, 0.42), (0.5, 0.14), (0.2, 0.22), (0.03, 0.72)], 30)
    n = len(spine)
    for i in range(n):
        t = i / float(n - 1)
        half = (0.05 + 0.15 * math.sin(math.pi * min(1.0, t * 1.02)) ** 0.8) * H_
        cx, cy = spine[i][0] * W, spine[i][1] * H_
        for y in range(int(cy - half), int(cy + half) + 1):
            for x in range(int(cx - half), int(cx + half) + 1):
                dd = math.hypot(x - cx, y - cy)
                if dd <= half and 0 <= y < H_ and 0 <= x < W:
                    strand = 0.74 + 0.4 * noise(x * 0.16 + y * 0.32, y * 0.1 - x * 0.08 + seed)
                    cc = mix(dark, ground, 1 - dd / max(1.0, half) * 0.8)
                    cc = mix(cc, tip, smooth(t * 1.6 - 0.75))
                    img[y][x] = [min(255, cc[0] * strand), min(255, cc[1] * strand), min(255, cc[2] * strand), 255]
    edge = [row[:] for row in img]
    for y in range(H_):
        for x in range(W):
            if edge[y][x][3] and noise(x * 0.5, y * 0.5 + seed) < 0.26 and y > 0 and edge[y - 1][x][3] == 0:
                img[y][x] = [0, 0, 0, 0]
    return harden(img)


def peacock_image(w_u=12, h_u=30):
    """Plume de paon dressee : tige, barbes vertes et ocelle bleu-or."""
    W, H = int(w_u * D), int(h_u * D)
    img = blason.layer(W, H)
    cx = W / 2.0
    for y in range(H):
        t = y / float(H)
        half = W * (0.18 + 0.3 * math.sin(math.pi * min(1, (1 - t) * 1.1)) ** 0.7)
        for x in range(W):
            if abs(x + 0.5 - cx) <= half:
                k = noise(x * 0.5, y * 0.3)
                img[y][x] = list(mix((20, 96, 60), (90, 190, 120), k)) + [255]
    ey = H * 0.22
    for y in range(H):
        for x in range(W):
            d = math.hypot((x + 0.5 - cx) / (W * 0.4), (y + 0.5 - ey) / (H * 0.12))
            if d < 1:
                img[y][x][:3] = list((236, 182, 60) if d > 0.7 else (40, 140, 120) if d > 0.45 else (24, 40, 140))
    rect(img, cx - 0.5, H * 0.3, cx + 0.5, H, (230, 220, 180))
    return harden(img)


def fleur_point(metal, height=9.0, width=6.0, kind="fleuron", gem=None):
    """Pointe de couronne : fleuron, rayon de soleil, pique de glace ou dent."""
    m, s, b = metal
    W, H = int(width * D), int(height * D)
    img = blason.layer(W, H)
    if kind == "fleuron":
        return rk.fleuron(height, width)
    if kind == "rayon":
        pts = [(0.5, 0.0), (0.8, 1.0), (0.2, 1.0)]
    elif kind == "glace":
        pts = [(0.5, 0.0), (0.72, 0.55), (0.62, 1.0), (0.38, 1.0), (0.28, 0.55)]
    else:
        pts = [(0.5, 0.0), (0.9, 1.0), (0.1, 1.0)]
    blason.fill(img, [(x * W, y * H) for x, y in pts], m)
    for y in range(H):
        for x in range(W):
            if img[y][x][3]:
                d = abs((x + 0.5) / W - 0.5) * 2
                img[y][x][:3] = list(mix(b, s, d))
    if gem:
        disc(img, W / 2.0, H * 0.72, W * 0.13, gem[0])
    return finish(img, "front", edges=False)


# ---------------------------------------------------------------------------------------------------------------------
# Harnois : jeux de peintures d'acier
# ---------------------------------------------------------------------------------------------------------------------
def wear(base, rivet_lames=0, rivet_color=None, ridge=False, scratches=True, roll_edge=True):
    """Acier vecu : bord roule (filet clair en haut, ombre en bas), rayures fines, rivets au bout des lames, arete centrale."""
    def paint(face, w, h, seed):
        img = base(face, w, h, seed)
        if face in ("top", "bottom"):
            return img
        rnd = random.Random(seed * 31 + w * 7 + h)
        if roll_edge and h >= 10:
            rect(img, 0, 0, w, 1, (255, 255, 255), 0.4)
            rect(img, 0, 1, w, 2, (0, 0, 0), 0.16)
            rect(img, 0, h - 1, w, h, (0, 0, 0), 0.32)
        if scratches:
            for _ in range(w * h // 900):
                x0, y0, a = rnd.uniform(2, w - 2), rnd.uniform(3, h - 3), rnd.uniform(-0.7, 0.7)
                for t in range(rnd.randint(4, 12)):
                    put(img, x0 + math.cos(a) * t * 0.6, y0 + math.sin(a) * t * 0.6, (255, 255, 255), 0.2)
            for _ in range(w * h // 2500):                                   # coups (petites bosses sombres)
                disc(img, rnd.uniform(3, w - 3), rnd.uniform(4, h - 4), rnd.uniform(1.2, 2.2), (0, 0, 0), 0.12)
        if ridge and face in ("front", "back") and w >= 24:
            cx = w // 2
            rect(img, cx - 1, 2, cx, h - 2, (255, 255, 255), 0.45)
            rect(img, cx, 2, cx + 2, h - 2, (0, 0, 0), 0.22)
        if rivet_lames and rivet_color and w >= 16:
            for i in range(1, rivet_lames + 1):
                y0 = int(h * i / float(rivet_lames)) - 4
                for x in (3, w - 4):
                    disc(img, x, y0, 1.3, rivet_color)
                    put(img, x - 1, y0 - 1, (255, 255, 255), 0.6)
        return img
    return paint


class Plate:
    """Peintures d'un harnois. style : "lisse" (milanais), "gothique" (cannelures), "royal" (cannele + frises),
    "grave" (acier sombre grave de motifs), "dore"."""

    def __init__(self, H, steel=None, style="lisse", gold=True, motif_kind=None):
        c, d, l = steel or H.steel
        m, s, b = H.metal
        ground = shade(d, 0.5)
        dark = style == "grave"
        kw = dict(c=c, dark=d, light=l, ground=ground, sheen=0.2 if dark else 0.38, grain=0.12 if dark else 0.05)
        filet = m if gold else shade(l, 0.92)
        flutes = 10 if style == "gothique" else 16 if style in ("royal", "dore") else 0
        self.H, self.c, self.dark, self.light, self.ground, self.metal = H, c, d, l, ground, H.metal
        self.plain = rk.steel(**kw)
        self.trim = rk.steel(gold=filet, edge="bottom", **kw)
        self.fluted = rk.steel(flutes=flutes, **kw) if flutes else self.plain
        self.lames = rk.steel(lames=3, **kw)
        self.lames2 = rk.steel(lames=2, **kw)
        self.frieze = rk.steel(gold=filet, edge="both", **kw)
        self.gold = metal_paint(H.metal)
        self.gold_lames = metal_paint(H.metal, 4)
        self.mail = rk.mail(shade(l, 0.95), shade(d, 0.8))
        rv = m if gold else shade(l, 1.05)
        self.rivet = rv
        self.plain = wear(self.plain)
        self.trim = wear(self.trim, rivet_lames=1, rivet_color=rv)
        self.fluted = wear(self.fluted) if flutes else self.plain
        self.lames = wear(self.lames, rivet_lames=3, rivet_color=rv)
        self.lames2 = wear(self.lames2, rivet_lames=2, rivet_color=rv)
        mk = motif_kind or H.motif
        if style in ("royal", "dore", "grave"):
            self.frieze = decorate(rk.steel(gold=m, edge="both", **kw), any_side=lambda img, w, h, f: motif_band(img, h * 0.3, h * 0.3 + 10, ground, m, mk))
        self.chest = rk.steel(flutes=flutes, gold=filet, edge="bottom", **kw) if flutes else rk.steel(gold=filet, edge="bottom", **kw)
        if style in ("royal", "dore", "grave"):
            self.chest = decorate(self.chest, any_side=lambda img, w, h, f: (motif_band(img, 2, 12, ground, m, mk), motif_band(img, h - 14, h - 3, ground, m, mk)))
        self.greave = wear(rk.steel(flutes=flutes, gold=m if gold else None, spine=flutes > 0, **kw), ridge=not flutes)
        self.frieze = wear(self.frieze, roll_edge=False)
        self.chest = wear(self.chest, ridge=not flutes)


# ---------------------------------------------------------------------------------------------------------------------
# Chaine du corps (bras gauche et droit distincts)
# ---------------------------------------------------------------------------------------------------------------------
def body(m, pelvis, belly, chest, arm_r, thigh, arm_l=None, thigh_l=None):
    """Comme rk.body_chain ; arm_l / thigh_l : piece DROITE a mettre a gauche (miroir), pour une tenue asymetrique."""
    left = mirror(m, arm_l) if arm_l else mirror(m, arm_r)
    chest_p = piece(m, "Chest", (0, 5, 0), list(chest) + [arm_r, left], offset=(0, 11, 0))
    belly_p = piece(m, "Belly", (0, 8, 0), list(belly) + [chest_p], offset=(0, 4, 0))
    tl = mirror(m, thigh_l) if thigh_l else mirror(m, thigh)
    return [piece(m, "Pelvis", (0, 12, 0), list(pelvis) + [thigh, tl, belly_p])]


arm_piece, thigh_piece, hands_chain, legs_chain, new_model = rk.arm_piece, rk.thigh_piece, rk.hands_chain, rk.legs_chain, rk.new_model


def head(m, kids):
    return m, [piece(m, "Head", (0, 0, 0), kids)]


# ---------------------------------------------------------------------------------------------------------------------
# Casques
# ---------------------------------------------------------------------------------------------------------------------
def skull(m, paint, band=None, y=4.5, x=33.0, z=32.0, name="Crane"):
    nodes = rk.dome_stack(m, paint, band=band, y=y, x=x, z=z)
    if name != "Crane":
        for n in nodes:
            n["name"] = n["name"].replace("Crane", name)
    return nodes


def mail_curtain(m, paint, y_top=2, h=18, x=17.0, z=16.5, front=False):
    """Camail : rideau de mailles autour de la nuque et des joues (et devant le bas du visage si front)."""
    kids = rk.back_shell(m, paint, y_top - h / 2.0, h, cut=4, x=x, z=z)
    if front:
        kids.append(box(m, "Camail_Face", (0, y_top - h * 0.62, z + 0.25), (2 * x - 1, h * 0.55, 1.25), paint))
    return kids


def kettle_hat(m, p, brim_w=46, band=None):
    """Chapel de fer : timbre rond, large bord legerement tombant."""
    kids = skull(m, p.plain, band=band or p.trim, y=5)
    kids += octa(m, "Bord", (0, 5.5, 0), (brim_w, 1.5, brim_w), p.trim, brim_w * 0.28)
    kids += octa(m, "Bord_Tombe", (0, 4.25, 0), (brim_w + 3, 1.25, brim_w + 3), p.plain, brim_w * 0.3, top=False)
    kids.append(box(m, "Arete", (0, 21.2, 0), (1.5, 1.5, 18), p.trim))
    return kids


def sallet(m, p, visor_paint=None):
    """Salade gothique : timbre arrondi, longue queue en pente, fente de vue, bavière au menton."""
    kids = skull(m, p.fluted, band=None, y=3)
    kids += rk.back_shell(m, p.plain, -1, 12, cut=6, x=17, z=16)
    kids.append(plank(m, "Queue", (0, -2, -26), (0, 6, -15), 27, 1.5, p.trim))
    kids.append(plank(m, "Queue_Bout", (0, -4.5, -30), (0, -2, -26), 24, 1.25, p.plain))
    vis = visor_paint or slit_paint(p, y_frac=0.55)
    kids.append(box(m, "Visiere", (0, 4.5, 17.25), (32, 9, 1.5), vis))
    kids += sym(m, box(m, "R-Visiere_Cote", (-16.5, 4.625, 9), (1.25, 8.25, 16), p.plain))
    kids += octa(m, "Baviere", (0, -9, 1.5), (35, 14, 33), p.lames2, 5, top=False)
    kids.append(box(m, "Baviere_Arete", (0, -9, 18.25), (1.25, 14, 1), p.trim))
    return kids


def slit_paint(p, y_frac=0.45, t=False, cross=False, breaths=True):
    """Face de casque fermee : fente de vue (T de barbute, croix de grand heaume), trous de respiration."""
    base = p.plain

    def paint(face, w, h, seed):
        img = base(face, w, h, seed)
        if face == "front" and w >= h * 0.5:                     # pas sur les pans coupes de l'octogone
            y = int(h * y_frac)
            hole = (8, 6, 10)
            if t:
                rect(img, w * 0.18, y, w * 0.82, y + 6, hole)
                rect(img, w * 0.5 - 6, y, w * 0.5 + 6, h * 0.92, hole)
            else:
                rect(img, w * 0.1, y, w * 0.47, y + 4, hole)
                rect(img, w * 0.53, y, w * 0.9, y + 4, hole)
                rect(img, w * 0.1, y + 4, w * 0.9, y + 5, p.light)
            if cross:
                rect(img, w * 0.5 - 2, h * 0.08, w * 0.5 + 2, h * 0.95, p.metal[0])
                rect(img, w * 0.08, y - 7, w * 0.92, y - 4, p.metal[0])
            if breaths and not t:
                for row in range(3):
                    for x in range(int(w * 0.6), int(w * 0.88), 6):
                        disc(img, x + (row % 2) * 3, h * 0.72 + row * 6, 1.1, hole)
        return img
    return paint


def great_helm(m, p, cross=True, crest=None):
    """Grand heaume : cylindre a sommet plat, fentes de vue, croix de renfort."""
    kids = octa(m, "Heaume", (0, 1, 0), (35, 32, 35), slit_paint(p, 0.42, cross=cross), 6, top=False)
    kids += octa(m, "Heaume_Haut", (0, 17.25, 0), (33, 0.5, 33), p.plain, 5.75, bottom=False)
    kids += octa(m, "Heaume_Bord", (0, -14.75, 0), (36, 2.5, 36), p.trim, 6.25)
    kids += octa(m, "Heaume_Frontal", (0, 12.5, 0), (36, 2.5, 36), p.trim, 6.25)
    for i, (x, z) in enumerate(((-15, 11), (15, 11), (-15, -11), (15, -11))):
        kids.append(box(m, "Rivet_%d" % i, (x * 1.13, 12.5, z * 1.13), (1.5, 1.5, 1.5), p.gold))
    return kids


def barbute(m, p, open_t=True):
    """Barbute italienne : timbre enveloppant, ouverture en T (ou en Y)."""
    kids = octa(m, "Barbute", (0, 0, 0), (35, 30, 35), slit_paint(p, 0.38, t=True, breaths=False), 7, top=False)
    kids += skull(m, p.plain, band=None, y=10, x=33, z=33)
    kids.append(box(m, "Arete", (0, 25.25, 0), (1.5, 1.5, 18), p.trim))
    kids += octa(m, "Barbute_Bord", (0, -14.25, 0), (36, 1.5, 36), p.trim, 7.25)
    return kids


def spangenhelm(m, p, band_paint, mask_paint=None, nasal=True):
    """Spangenhelm conique : quatre bandes rivetees, nasal ou masque a lunettes."""
    kids = octa(m, "Cone_0", (0, 9, 0), (34, 10, 33), p.plain, 7, top=False)
    kids += octa(m, "Cone_1", (0, 16, 0), (27, 4, 26), p.plain, 7, top=False, bottom=False)
    kids += octa(m, "Cone_2", (0, 20, 0), (19, 4, 18), p.plain, 5.5, top=False, bottom=False)
    kids += octa(m, "Cone_3", (0, 23.5, 0), (10, 3, 9.5), p.plain, 3, bottom=False)
    for i, a in enumerate((0, 90, 180, 270)):
        q = yaw(a)
        dx, dz = math.sin(math.radians(a)), math.cos(math.radians(a))
        kids.append(box(m, "Bande_%d" % i, (dx * 13.5, 15, dz * 13.5), (3, 18, 1), band_paint, q=qm(q, tilt(-38))))
    kids += octa(m, "Cercle", (0, 4.75, 0), (35, 3, 34), band_paint, 7.25)
    if mask_paint:
        kids.append(box(m, "Masque", (0, 0.5, 17.5), (30, 8, 1.25), mask_paint))
        kids.append(box(m, "Masque_Nez", (0, -3.5, 18), (4, 6, 1.25), band_paint))
    elif nasal:
        kids.append(box(m, "Nasal", (0, -1, 17.5), (3.5, 12, 1), band_paint))
    return kids


def mask_paint_spectacle(p):
    base = p.plain

    def paint(face, w, h, seed):
        img = base(face, w, h, seed)
        if face == "front":
            for cx in (w * 0.3, w * 0.7):
                for y in range(h):
                    for x in range(w):
                        if ((x - cx) / (w * 0.14)) ** 2 + ((y - h * 0.45) / (h * 0.32)) ** 2 < 1:
                            img[y][x][:3] = [10, 8, 8]
            rect(img, 0, 0, w, 2, p.metal[0])
        return img
    return paint


def conical_helm(m, p, band_paint, spike=8, aventail=None, nasal=True, turban=None):
    """Casque conique a pointe (chichak, shishak) : bulbe etage, longue pointe, nasal, camail."""
    kids = octa(m, "Bulbe_0", (0, 8.5, 0), (35, 9, 34), p.fluted, 7.5, top=False)
    kids += octa(m, "Bulbe_1", (0, 15, 0), (30, 4, 29), p.fluted, 7, top=False, bottom=False)
    kids += octa(m, "Bulbe_2", (0, 19, 0), (23, 4, 22), p.plain, 6, top=False, bottom=False)
    kids += octa(m, "Bulbe_3", (0, 22.5, 0), (14, 3, 13.5), p.plain, 4, top=False, bottom=False)
    kids += octa(m, "Bulbe_4", (0, 25, 0), (7, 2, 7), band_paint, 2, bottom=False)
    kids.append(box(m, "Pointe", (0, 26 + spike / 2.0, 0), (1.75, spike, 1.75), band_paint))
    kids.append(box(m, "Pointe_Bouton", (0, 26 + spike + 0.5, 0), (3, 1.75, 3), band_paint))
    kids += octa(m, "Cercle", (0, 4.75, 0), (36, 2.5, 35), band_paint, 7.75)
    if nasal:
        kids.append(box(m, "Nasal", (0, -0.5, 17.9), (3, 13, 1), band_paint))
    if aventail:
        kids += mail_curtain(m, aventail, y_top=3.5, h=20, x=17.75, z=17.25, front=False)
    if turban:
        kids += turban_wrap(m, turban, y=5.5, x=38, z=37, rings=2)
    return kids


def armet(m, p, visor=None):
    kids = rk.dome_stack(m, p.fluted, band=None)
    kids += rk.back_shell(m, p.plain, -3, 15, cut=2, x=16, z=15.25)
    vis = visor or slit_paint(p, 0.3)
    kids += sym(m, box(m, "R-Mezail", (-7.75, -0.25, 17), (16.75, 11, 1), vis, q=yaw(-14), hidden=("back",)))
    kids.append(box(m, "Mezail_Arete", (0, -0.25, 18.75), (1.25, 11, 1), p.trim))
    kids += octa(m, "Bavier", (0, -9.75, 0.25), (31.5, 10, 31.5), p.lames2, 1.5, top=False)
    kids += sym(m, box(m, "R-Joue", (-16.25, 0, 9.25), (1.25, 18, 13.5), p.plain))
    return kids


def rondel(m, p, z=-17.5, y=-6, r=7):
    """Rondelle a la nuque de l'armet italien."""
    img = mirror_disc(p.metal, (p.c, p.dark, p.light), p.H.motif, r * 2)
    return [box(m, "Rondelle_Tige", (0, y, z + 1.5), (1.5, 1.5, 3), p.gold), quad(m, "Rondelle", (0, y, z), img)]


# ---------------------------------------------------------------------------------------------------------------------
# Coiffes
# ---------------------------------------------------------------------------------------------------------------------
def turban_wrap(m, paint, y=8.0, x=38.0, z=37.0, rings=3, top=True):
    """Turban : tours d'etoffe empiles, chacun un peu tourne, calotte."""
    kids = []
    for i in range(rings):                                                     # chaque tour decale : l'etoffe s'enroule
        kids += octa(m, "Tour_%d" % i, ((0.75 if i % 2 else -0.75), y + i * 4.5, (0.5 if i % 2 else -0.5)), (x - i * 1.5, 5, z - i * 1.5), paint, 10 + i)
    if top:
        kids += octa(m, "Calotte", (0, y + rings * 4.5 + 0.5, -0.5), (x - rings * 1.5 - 6, 4, z - rings * 1.5 - 6), paint, 9, bottom=False)
    return kids


def turban_paint(c, metal):
    """Etoffe enroulee : plis obliques et liseres de metal."""
    g, l, d = c

    def paint(face, w, h, seed):
        img = canvas(w, h, g)
        for y in range(h):
            for x in range(w):
                t = ((x * 0.45 + y) % 9) / 9.0
                k = 0.55 + 0.4 * math.sin(t * math.pi)
                img[y][x][:3] = list(mix(d, l, k))
        if face not in ("top", "bottom"):
            rect(img, 0, 0, w, 1, metal)
        return finish(img, face, edges=False)
    return paint


def wizard_hat(m, brim_paint, cone_paint, band_paint, height=5, brim=64, lean=-7):
    """Chapeau pointu a large bord : bord, ruban, cone etage et pointe qui retombe vers l'arriere."""
    kids = octa(m, "Bord", (0, 10, 0), (brim, 1.5, brim), brim_paint, brim * 0.3)
    kids += octa(m, "Bord_Ourlet", (0, 9.25, 0), (brim + 1.5, 0.5, brim + 1.5), band_paint, brim * 0.3 + 0.5, top=False)
    kids += octa(m, "Fond", (0, 15.75, 0), (36, 10, 36), cone_paint, 9, top=False)
    kids += octa(m, "Ruban", (0, 13, 0), (37, 3.5, 37), band_paint, 9.25)
    sizes = [(29, 0), (23, 0.6), (17.5, 1.8), (12.5, 3.6), (8.5, 6.0)][:height]
    y = 20.75
    for i, (s, dz) in enumerate(sizes):
        y += 5 if i else 2.5
        kids += octa(m, "Cone_%d" % i, (0, y, dz * lean / 7.0), (s, 5, s), cone_paint, s * 0.26, top=i == len(sizes) - 1, bottom=False)
    tip_y = y + 2.5
    z0 = sizes[-1][1] * lean / 7.0
    kids.append(rod(m, "Pointe_0", (0, tip_y - 1, z0), (0, tip_y + 5, z0 + lean * 0.9), 5.5, cone_paint))
    kids.append(rod(m, "Pointe_1", (0, tip_y + 5, z0 + lean * 0.9), (0, tip_y + 6.5, z0 + lean * 2.2), 3, cone_paint))
    return kids


def chaperon(m, roll_paint, crown_paint, tail_paint, side=1, tail=24):
    """Chaperon a bourrelet : gros bourrelet, calotte, patte drapee et cornette qui tombe sur l'epaule."""
    kids = octa(m, "Bourrelet", (0, 12.5, 0), (40, 7, 39), roll_paint, 11)
    kids += octa(m, "Bourrelet_Haut", (0, 16.25, 0), (35, 1, 34), roll_paint, 9.5, bottom=False)
    kids += octa(m, "Calotte", (0, 18, -0.5), (30, 3.5, 30), crown_paint, 9, bottom=False)
    kids.append(box(m, "Patte", (side * 9, 20.75, 2), (14, 4, 20), crown_paint, q=roll(side * 14)))
    kids.append(plank(m, "Cornette", (side * 21, 12 - tail, -3), (side * 19, 12, -1), 8, 1.5, tail_paint))
    return kids


def corno(m, cap_paint, band_paint, horn=True):
    """Corno ducale (bonnet du doge) : bonnet raide, corne dressee a l'arriere, bandeau brode."""
    kids = octa(m, "Bonnet", (0, 13, -0.5), (37, 9, 36), cap_paint, 9.5, top=False)
    kids += octa(m, "Bandeau", (0, 9.5, -0.5), (38, 3, 37), band_paint, 9.75)
    kids += octa(m, "Bonnet_Haut", (0, 18, -1), (32, 1.5, 31), cap_paint, 8.5, bottom=False)
    if horn:
        kids += octa(m, "Corne_0", (0, 21.5, -7), (22, 6, 15), cap_paint, 5, bottom=False)
        kids += octa(m, "Corne_1", (0, 26, -9), (16, 4, 11), cap_paint, 4, bottom=False)
        kids.append(box(m, "Corne_Arete", (0, 26.25, -9), (1.25, 5, 11.25), band_paint))
    return kids


def beret(m, paint, band_paint=None, puff=40, lean=0):
    """Berretta vénitienne / toque souple."""
    kids = octa(m, "Toque_Bord", (0, 11, 0), (35, 4, 34.5), band_paint or paint, 6)
    kids += octa(m, "Toque", (0, 15.5, -0.75), (puff, 5.5, puff - 1), paint, puff * 0.25)
    kids += octa(m, "Toque_Haut", (0, 19, -1), (puff - 10, 1.5, puff - 11), paint, (puff - 10) * 0.25, bottom=False)
    return kids


def square_cap(m, cap_paint, board_paint, tassel_paint):
    """Bonnet carre d'erudit (mortier) : calotte, plateau carre, gland."""
    kids = octa(m, "Calotte", (0, 13, 0), (35, 9, 35), cap_paint, 7)
    kids.append(box(m, "Plateau", (0, 18.25, 0), (38, 1.5, 38), board_paint, q=yaw(45)))
    kids.append(box(m, "Bouton", (0, 19.5, 0), (3, 1, 3), tassel_paint))
    kids.append(rod(m, "Gland_Cordon", (0, 19.5, 0), (16, 17, 9), 0.75, tassel_paint))
    kids.append(box(m, "Gland", (16.5, 14.5, 9.5), (2, 5, 2), tassel_paint))
    return kids


def chapka(m, fur, top_paint, tall=10, ear_flaps=False):
    """Chapka / bonnet de boyard : cylindre de fourrure, fond de velours."""
    kids = octa(m, "Chapka", (0, 8 + tall / 2.0, -0.25), (37, tall, 36.5), fur, 9)
    kids += octa(m, "Chapka_Fond", (0, 8 + tall + 0.25, -0.25), (31, 1.5, 30.5), top_paint, 7.5, bottom=False)
    if ear_flaps:
        kids += sym(m, box(m, "R-Oreillette", (-18.5, -1, 0), (2, 14, 15), fur))
    return kids


def hood(m, outer, lining, trim, peak=True, tail=12, mantle=None, x=37, z=36):
    """Capuche drapee : calotte ample, ouverture doublee sur le visage, pointe et pelerine (mantle) sur les epaules."""
    kids = skull(m, outer, band=None, y=3.5, x=x, z=z)
    kids.append(box(m, "Nuque", (0, -7, -z / 2.0 - 0.25), (x - 8, 22, 1.5), outer, hidden=("front",)))
    side = box(m, "R-Flanc", (-x / 2.0 - 0.25, -6, -2.5), (1.5, 24, z - 5.5), outer)
    diag = box(m, "R-Flanc_Dos", (-x / 2.0 + 1.6, -6.5, -z / 2.0 + 1.75), (5, 23, 1.25), outer, q=yaw(45), hidden=("left", "right"))
    lip = box(m, "R-Doublure", (-x / 2.0 + 0.6, -6, 14.75), (1.25, 24, 4), lining)
    kids += sym(m, side, diag, lip)
    kids.append(box(m, "Front_Doublure", (0, 6.75, 17.25), (x - 1, 3, 1.5), lining))
    kids.append(box(m, "Front_Ourlet", (0, 8.5, 17.5), (x, 1, 1.5), trim))
    if peak:
        kids.append(rod(m, "Pointe_0", (0, 18, -8), (0, 12, -22), 9, outer))
        kids.append(rod(m, "Pointe_1", (0, 12, -22), (0, -2 - tail, -26), 4.5, outer))
    if mantle:
        kids += octa(m, "Pelerine", (0, -17, -1), (44, 5, 38), mantle, 12)
    return kids


def veil(m, paint, y=-6, h=12):
    """Voile tendu devant le bas du visage."""
    return [box(m, "Voile", (0, y, 17.6), (30, h, 0.75), paint), box(m, "Voile_Tombe", (0, y - h / 2.0 - 2, 17.9), (24, 4, 0.75), paint)]


def crown_ring(m, metal, y=15.0, x=36.0, z=35.0, points="fleuron", n=8, gem=None, name="Couronne", h=3.5, band=None):
    """Couronne ouverte : bandeau et pointes (fleurons, rayons, piques de glace)."""
    m_, s, b = metal
    band = band or rk.steel(m_, s, b, gold=b, bands=((0.2, 9),), ground=shade(s, 0.5))
    kids = octa(m, name, (0, y, 0), (x, h, z), band, x * 0.27, top=False, bottom=False)
    big = fleur_point(metal, 9, 6.5, points, gem)
    small = fleur_point(metal, 6, 4.5, points, gem)
    for i in range(n):
        a = i * 2 * math.pi / n
        r_x, r_z = x / 2.0 + 0.25, z / 2.0 + 0.25
        px, pz = math.sin(a) * r_x, math.cos(a) * r_z
        if i % 2:                                                                # coins : un peu en retrait
            px, pz = px * 0.93, pz * 0.93
        img = big if i % 2 == 0 else small
        kids.append(quad(m, "%s_Pointe_%d" % (name, i), (px, y + h / 2.0 + len(img) / float(D) / 2.0 - 0.5, pz), img, yaw(math.degrees(a))))
    return kids


def antlers(m, paint, y=16, spread=1.0):
    """Bois de cerf : merrain et andouillers."""
    kids = []
    for s in (-1, 1):
        a = (s * 10, y, -2)
        b = (s * 20 * spread, y + 10, -5)
        c = (s * 26 * spread, y + 20, -9)
        kids.append(rod(m, "%s-Merrain_0" % ("R" if s < 0 else "L"), a, b, 2.5, paint))
        kids.append(rod(m, "%s-Merrain_1" % ("R" if s < 0 else "L"), b, c, 2, paint))
        kids.append(rod(m, "%s-Andouiller_0" % ("R" if s < 0 else "L"), b, (s * 18 * spread, y + 18, -1), 1.5, paint))
        kids.append(rod(m, "%s-Andouiller_1" % ("R" if s < 0 else "L"), ((b[0] + c[0]) / 2, (b[1] + c[1]) / 2, (b[2] + c[2]) / 2),
                        (s * 31 * spread, y + 18, -6), 1.5, paint))
    return kids


def horns(m, paint, y=12, forward=True):
    """Cornes de taureau : sortent des tempes, montent en avant."""
    kids = []
    for s in (-1, 1):
        nm = "R" if s < 0 else "L"
        a, b, c, d = (s * 16, y, 0), (s * 23, y + 3, 1), (s * 27, y + 9, 3 if forward else -3), (s * 26, y + 16, 6 if forward else -6)
        kids += [rod(m, nm + "-Corne_0", a, b, 4.5, paint), rod(m, nm + "-Corne_1", b, c, 3.5, paint), rod(m, nm + "-Corne_2", c, d, 2, paint)]
    return kids


def wyvern_skull(m, bone, dark, y=16):
    """Crane de wyverne porte sur la capuche : museau, orbites, cornes en arriere, crocs."""
    kids = octa(m, "Crane_Wyverne", (0, y + 1, -2), (24, 7, 26), bone, 6)
    kids.append(box(m, "Museau", (0, y - 0.5, 15), (13, 5, 14), bone))
    kids.append(box(m, "Museau_Bout", (0, y - 1.5, 22.5), (9, 4, 3), bone))
    kids += sym(m, box(m, "R-Orbite", (-7.5, y + 1.5, 9), (4, 3, 4), dark))
    kids += sym(m, rod(m, "R-Corne_Wyverne", (-9, y + 3, -8), (-14, y + 6, -24), 3, bone))
    kids += sym(m, rod(m, "R-Corne_Wyverne_Bout", (-14, y + 6, -24), (-15, y + 9, -31), 1.75, bone))
    for i, x in enumerate((-5, -2, 2, 5)):
        kids.append(box(m, "Croc_%d" % i, (x, y - 4.5, 21), (1.25, 3, 1.25), bone))
    return kids


def halo(m, metal, size=44, y=12, z=-19):
    return [quad(m, "Halo", (0, y, z), halo_image(metal, size))]


def ice_crown(m, crystal_paint, y=14, n=9, r=18):
    """Couronne de stalactites : piques de glace dressees en arc sur le front et les cotes."""
    kids = []
    for i in range(n):
        a = math.radians(-100 + 200 * i / float(n - 1))
        h = 9 + 7 * math.cos(a * 0.9)
        px, pz = math.sin(a) * r, math.cos(a) * r
        kids.append(box(m, "Glace_%d" % i, (px, y + h / 2.0, pz), (2.5, h, 2.5), crystal_paint, q=qm(yaw(math.degrees(a)), tilt(-8))))
    return kids


def crystal_crest(m, crystal_paint, y=20, n=5, z0=10, z1=-12):
    kids = []
    for i in range(n):
        t = i / float(n - 1)
        h = 6 + 6 * math.sin(t * math.pi)
        kids.append(box(m, "Cristal_%d" % i, (0, y + h / 2.0 - 1, z0 + (z1 - z0) * t), (2.5, h, 2.5), crystal_paint, q=qm(yaw(45), tilt(-15 + 30 * t))))
    return kids


# ---------------------------------------------------------------------------------------------------------------------
# Torse
# ---------------------------------------------------------------------------------------------------------------------
def tabard(H, w_u, h_u, paint=None, art=None, tip=0.12, fringe=False):
    """Pan d'etoffe (tabard, tablier, etole) : peinture donnee, galon de metal, pointe facultative."""
    m_, s, b = H.metal
    w, h = int(w_u * D), int(h_u * D)
    img = (paint or fabric(H.cloth))("front", w, h, 7)
    if art:
        stamp(img, art, (w - len(art[0])) // 2, int(h * 0.08))
    for x in range(w):
        u = abs((x + 0.5) / w * 2 - 1)
        bottom = h - 1 - int(tip * h * u)
        for y in range(h):
            if y > bottom:
                img[y][x][3] = 0
            elif fringe and y > bottom - 8:
                img[y][x][3] = 0 if x % 3 == 2 else 255
                if x % 3 != 2:
                    img[y][x][:3] = list(mix(b, s, (y - bottom + 8) / 8.0))
            elif y > bottom - (12 if fringe else 4) or x < 3 or x >= w - 3:
                img[y][x][:3] = list(m_)
    return img


def stole(H, w_u, h_u, ground, kind=None):
    """Etole brodee : bande etroite couverte de motifs, frange au bout."""
    w, h = int(w_u * D), int(h_u * D)
    img = canvas(w, h, ground)
    motif_band_v(img, 0, w, ground, H.metal[0], kind or H.motif)
    for y in range(h - 6, h):
        for x in range(w):
            img[y][x][3] = 0 if x % 3 == 2 else 255
            if x % 3 != 2:
                img[y][x][:3] = list(H.metal[0])
    return img


def cape(m, img, top_w=38, bottom_w=52, length=70, z0=-15.6, flare=8.0, x=0.0, top_y=17):
    """Cape plate en trois pans depuis les epaules."""
    l3 = length / 3.0
    segs = [((x, top_y, z0), (x, top_y - l3, z0 - flare * 0.35)), ((x, top_y - l3, z0 - flare * 0.35), (x, top_y - 2 * l3, z0 - flare * 0.7)),
            ((x, top_y - 2 * l3, z0 - flare * 0.7), (x, top_y - length, z0 - flare))]
    nodes = rk.cape_quads(m, img, segs, top_w, bottom_w)
    return nodes


def cape_image(H, w, h, seed, paint=None, arms_w=0, fur_edge=0, fur_hem=0, band=True, lining=None, fur=None):
    """Image de manteau : etoffe (assombrie vers le bas), ourlet brode, armoiries, bordures de fourrure facultatives."""
    m_, s, b = H.metal
    g, l, d = H.cloth
    img = (paint or fabric(H.cloth))("front", w, h, seed)
    for y in range(h):
        k = 1 - 0.25 * y / float(h)
        for x in range(w):
            for i in range(3):
                img[y][x][i] *= k
    fur_p = fur or H.fur
    if fur_edge:
        pelt = rk.fur(*fur_p)("front", fur_edge, h, 5) if fur_p != "hermine" else ermine_paint("front", fur_edge, h, 5)
        for y in range(h):
            for x in range(fur_edge):
                img[y][x][:3] = list(pelt[y][x][:3])
                img[y][w - 1 - x][:3] = list(pelt[y][fur_edge - 1 - x][:3])
    if arms_w:
        art = H.arms(arms_w / float(D), "royal")
        stamp(img, art, (w - len(art[0])) // 2, int(h * 0.12))
    if band and not fur_hem:
        motif_band(img, h - 26, h - 4, shade(d, 0.7), m_, H.motif)
    if fur_hem:
        hem = rk.fur(*fur_p)("front", w, fur_hem, 9) if fur_p != "hermine" else ermine_paint("front", w, fur_hem, 9)
        for y in range(fur_hem):
            for x in range(w):
                img[h - fur_hem + y][x][:3] = list(hem[y][x][:3])
    rect(img, 0, 0, w, 5, m_)
    return img


def sleeve(m, paint, cuff=None, bell=False, hanging=None, puff=None, slashed_paint=None, lower_paint=None):
    """Bras d'etoffe : epaule, manche, avant-bras (evase si bell), manche pendante (hanging = (peinture, longueur))."""
    upper = octa(m, "R-Epaule", (-1.5, 8.5, 0), (14.5, 5.5, 17.5), paint, 3.5)
    upper += octa(m, "R-Manche", (-0.25, -1.5, 0), (12, 18, 15), paint, 2.5, top=False)
    if puff:
        upper += octa(m, "R-Bouffant", (-1.25, 5, 0), (16, 12, 19), puff, 4.5)
    lower = []
    lp = lower_paint or paint
    if bell:
        lower += octa(m, "R-Manche_Bas", (0, 4.5, 0), (11, 8, 14), lp, 2, top=False)
        lower += octa(m, "R-Manche_Evasee", (0, -1, 0), (15.5, 6, 18.5), lp, 4, top=False)
        lower += octa(m, "R-Manche_Evasee_Bas", (0, -5.5, 0), (18, 4, 21), lp, 5, top=False)
    else:
        lower += octa(m, "R-Manche_Bas", (0, 3.5, 0), (10.25, 10, 13.75), lp, 2, top=False)
    if cuff:
        lower += octa(m, "R-Poignet", (0, -1.125 if not bell else -7.625, 0), (11 if not bell else 18.5, 1.75, 14.5 if not bell else 21.5), cuff,
                      2.25 if not bell else 5.25)
    if hanging:
        hp, length = hanging
        lower.append(plank(m, "R-Manche_Pendante", (-6.5, 6 - length, -5), (-6.5, 7, -1), 1.25, 14, hp))
    return upper, lower


def long_skirt_thigh(m, paint, length=24, width=14.5, depth=18, x=-1.0, name="R-Jupe", trim=None, hem=None):
    """Jupe longue portee par la cuisse (du bassin au genou ou plus bas).
    Les deux moities se touchent au milieu (x 0, sans chevauchement) : on lit une seule robe, pas deux jambes.
    trim : galon vertical de l'ouverture du devant ; hem : ourlet evase en bas."""
    outer = x - width / 2.0 - 1.25                                    # bord exterieur un peu plus large que la cuisse
    inner = 7.5                                                       # la cuisse est a x -7,5 : les deux moities se touchent a x 0
    w, cx = inner - outer, (inner + outer) / 2.0
    y = 11 - length / 2.0
    kids = [box(m, name, (cx, y, 0.5), (w, length, depth), paint, hidden=("top",))]
    if trim:
        kids.append(box(m, name + "_Galon", (inner - 1.75, y + 0.25, 0.5 + depth / 2.0 + 0.3), (3.4, length - 1, 0.6), trim))
    if hem:
        kids += octa(m, name + "_Ourlet", (cx - 0.6, 11 - length + 0.75, 0.5), (w - 0.2, 2.5, depth + 1.4), hem, 1.5, top=False)
    return kids


def long_skirt_calf(m, paint, top=12, bottom=-10, width=15.5, depth=20, x=-0.5, name="R-Robe_Bas", flare=2.5, trim=None):
    """Bas de robe porte par le mollet : prolonge la jupe jusqu'aux chevilles, evase ; les deux moities se rejoignent."""
    h = top - bottom
    outer = x - width / 2.0 - 2.75
    inner = 7.3
    w, cx = inner - outer, (inner + outer) / 2.0
    kids = [box(m, name, (cx, (top + bottom) / 2.0 + 0.875, 0), (w, h - 2.25, depth), paint, hidden=("top",))]
    kids += octa(m, name + "_Ourlet", (cx - flare / 2.0 + 0.025, bottom + 0.5, 0), (w + flare - 0.35, 3, depth + flare), paint, 2.5, top=False)
    if trim:
        kids.append(box(m, name + "_Galon", (inner - 1.85, (top + bottom) / 2.0 + 1.5, depth / 2.0 + 0.3), (3.6, h - 3, 0.6), trim))
    return kids


def belt(m, paint, buckle, y=-6, w=31.5, d=25):
    nodes = octa(m, "Ceinture", (0, y, 0), (w, 3, d), paint, 4.25)
    nodes.append(box(m, "Boucle", (0, y, d / 2.0 + 0.35), (6, 4.5, 1.25), buckle))
    return nodes


def sash(m, paint, knot_paint=None, y=-4, w=32.5, d=26, h=7, tails=14):
    """Large ceinture d'etoffe nouee sur le cote, pans qui tombent."""
    nodes = octa(m, "Ceinture_Etoffe", (0, y, 0), (w, h, d), paint, 5)
    nodes.append(box(m, "Noeud", (-9, y, d / 2.0 + 0.5), (6, 6, 2), knot_paint or paint))
    nodes.append(box(m, "Pan_Noeud", (-10, y - 3 - tails / 2.0, d / 2.0 + 0.75), (5, tails, 1), knot_paint or paint, q=roll(-6)))
    return nodes


def pouch(m, paint, x, y, z, name="Bourse", w=5, h=6, d=3):
    return [box(m, name, (x, y, z), (w, h, d), paint)]


def vials(m, glass_colors, x0, y, z, metal_paint_):
    """Rangee de fioles a la ceinture."""
    nodes = []
    for i, c in enumerate(glass_colors):
        x = x0 + i * 3.5
        nodes.append(box(m, "Fiole_%d" % i, (x, y, z), (2.5, 5, 2.5), glow_paint(c[0], c[1])))
        nodes.append(box(m, "Fiole_Bouchon_%d" % i, (x, y + 3.25, z), (1.5, 1.5, 1.5), metal_paint_))
    return nodes


def fur_mantle(m, fur, y=12, w=40, d=32, h=9, name="Col_Fourrure"):
    """Pelisse posee sur les epaules."""
    return octa(m, name, (0, y, -1), (w, h, d), fur, 9, bottom=False)


def pauldron_plate(m, p, wide=0, top_paint=None, flare=None):
    return rk.pauldron(m, p, top_paint or p.plain, wide=wide > 0)


def square_pauldron(m, p, w=19, d=22):
    """Epauliere carree massive (kastenbrust)."""
    kids = [box(m, "R-Epaule_Plaque", (-3, 10, 0), (w, 3, d), p.trim)]
    kids.append(box(m, "R-Epaule_Pan", (-3 - w / 2.0 + 0.5, 4.5, 0), (1.5, 10, d - 0.5), p.lames))
    kids += [box(m, "R-Epaule_Rivet_%d" % i, (-3 - w / 2.0 - 0.5, 8.5 - i * 4, z), (1, 1.5, 1.5), p.gold) for i in range(2) for z in (-7, 7)]
    return kids


def lamellar_spaulder(m, paint, edge, n=3):
    """Epauliere de lamelles qui tombe en rangs."""
    kids = []
    for i in range(n):
        kids += octa(m, "R-Lamelles_%d" % i, (-2.5 - i * 0.5, 10 - i * 4.5, 0), (15 + i * 1.5, 5, 19 + i * 1.5), paint, 4, bottom=False)
    kids += octa(m, "R-Lamelles_Bord", (-3.75, 10 - (n - 1) * 4.5 - 2.75, 0), (16 + n * 1.5, 1, 20 + n * 1.5), edge, 4.25, top=False)
    return kids


def crystal_spaulder(m, plate_paint_, crystal_paint, n=3):
    kids = octa(m, "R-Epaule_Haut", (-2.25, 11, 0), (16, 4, 19), plate_paint_, 4.5)
    for i in range(n):
        a = -30 + 30 * i
        kids.append(box(m, "R-Cristal_%d" % i, (-6 - i * 0.5, 15 + (i % 2) * 2, -6 + i * 6), (3, 8 + (i % 2) * 3, 3), crystal_paint,
                        q=qm(roll(25 + a * 0.3), yaw(45))))
    return kids


def pelt_shoulder(m, fur, head_paint=None):
    """Peau de loup jetee sur l'epaule (pan de fourrure et museau)."""
    kids = octa(m, "R-Peau", (-2, 11, 0), (17, 5, 20), fur, 5)
    kids.append(box(m, "R-Peau_Pan", (-9.5, 4, 0), (2, 12, 18), fur))
    if head_paint:
        kids.append(box(m, "R-Peau_Museau", (-3, 13, 11), (7, 5, 8), head_paint))
    return kids


def chain_collar(m, metal_paint_, medal_img=None, y=8, z=13.2, links=7, name="Chaine"):
    """Chaine d'office : maillons en V sur la poitrine, medaillon."""
    kids = []
    for s in (-1, 1):
        a, b = (s * 11, 13, z - 3), (s * 3, y, z + 0.6)
        kids.append(rod(m, "%s-%s" % ("R" if s < 0 else "L", name), a, b, 1.5, metal_paint_))
    if medal_img:
        kids.append(quad(m, name + "_Medaillon", (0, y - len(medal_img) / float(D) / 2.0 + 0.5, z + 1.2), medal_img))
    return kids


def medallion(H, size_u=8.0):
    """Medaillon de metal precieux au motif de la maison."""
    m_, s, b = H.metal
    px = int(size_u * D) * 4
    img = blason.layer(px, px)
    c = px / 2.0
    for y in range(px):
        for x in range(px):
            d = math.hypot(x + 0.5 - c, y + 0.5 - c) / c
            if d <= 1:
                img[y][x] = list(mix(b, m_, d) if d < 0.82 else s) + [255]
    motif(img, H.motif, c, c, c * 0.55, shade(s, 0.8), shade(s, 0.6))
    return harden(blason.shrink(img, int(size_u * D), int(size_u * D)))


# ---------------------------------------------------------------------------------------------------------------------
# Mains
# ---------------------------------------------------------------------------------------------------------------------
def glove(m, glove_paint, cuff_paint=None, cuff=True, rings=(), cuff_h=11, flare=True, extra=(), cuff_extra=()):
    kids_c = list(cuff_extra)
    if cuff:
        kids_c += octa(m, "R-Manchette", (0, -2.5, 0), (11.75, cuff_h, 15.5), cuff_paint or glove_paint, 2.5)
        if flare:
            kids_c += octa(m, "R-Revers", (0, 4, 0), (13, 3, 16.75), cuff_paint or glove_paint, 3)
    hand = octa(m, "R-Gant", (0, -0.55, 0), (11, 12.9, 15), glove_paint, 0.75)
    for i, (paint, z) in enumerate(rings):
        hand.append(box(m, "R-Bague_%d" % i, (-5.75, -4.5, z), (0.75, 1.5, 1.5), paint))
    return hands_chain(m, kids_c, hand + list(extra))


def wraps_paint(c, strap):
    """Bandes enroulees (avant-bras, mollets) : spires obliques."""
    g, l, d = c

    def paint(face, w, h, seed):
        img = canvas(w, h, g)
        for y in range(h):
            for x in range(w):
                t = ((y + x * 0.35) % 7) / 7.0
                img[y][x][:3] = list(mix(d, l, 0.3 + 0.6 * math.sin(t * math.pi)))
                if int(y + x * 0.35) % 7 == 0:
                    img[y][x][:3] = list(shade(d, 0.7))
        if strap and face not in ("top", "bottom"):
            for y in range(4, h, 14):
                rect(img, 0, y, w, y + 2, strap)
        return finish(img, face, edges=False)
    return paint


def plate_gauntlet(m, p, pointed=False, claws=None):
    extra = []
    if claws:
        for i, z in enumerate((-4.5, -1.5, 1.5, 4.5)):
            extra.append(box(m, "R-Griffe_%d" % i, (-4.5, -8.5, z), (1.25, 3, 1.25), claws, q=roll(-20)))
    if pointed:
        cuff_extra = [box(m, "R-Pointe_Manchette", (-6.5, -9, 0), (1, 6, 6), p.trim, q=roll(-25))]
    else:
        cuff_extra = []
    return rk.plate_gauntlet(m, p, cuff_extra, extra)


# ---------------------------------------------------------------------------------------------------------------------
# Jambes
# ---------------------------------------------------------------------------------------------------------------------
def plate_legs(m, p, toe="normal", tassets=None, calf_extra=(), foot_extra=(), thigh_extra=(), waist_extra=()):
    """Jambes d'acier. toe : "normal", "poulaine" (pointe gothique), "pied_ours" (large, kastenbrust)."""
    waist = octa(m, "Taille", (0, 0, 0), (27, 10, 20.1), p.mail, 1.25)
    cuisse = octa(m, "R-Cuissard", (0, -0.5, 0), (12.25, 20.5, 14.25), p.fluted, 1.75)
    poleyn = octa(m, "R-Genouillere", (0, 11.5, 2.5), (12.75, 8, 10.5), p.frieze, 2)
    wing = box(m, "R-Aile_Genou", (-6.9, 11.5, 0), (1, 6, 7), p.lames2)
    greave = octa(m, "R-Greve", (0, 0.25, 0), (12, 23, 14.5), p.greave, 1.75)
    shoe = octa(m, "R-Soleret", (-0.375, 0.5, 0), (15.25 if toe != "pied_ours" else 17, 8.5, 21.5), p.lames2, 1)
    if toe == "poulaine":
        tip = [box(m, "R-Poulaine", (-0.5, -1.75, 14), (6, 3, 8), p.trim), box(m, "R-Poulaine_Bout", (-0.5, -2.5, 19.5), (3, 2, 4), p.plain)]
    elif toe == "pied_ours":
        tip = octa(m, "R-Pointe", (-0.5, -0.6, 11.5), (16, 5.25, 4), p.trim, 1.5)
    else:
        tip = octa(m, "R-Pointe", (-0.5, -0.6, 11.5), (10.5, 5.25, 4), p.trim, 1.5)
    sole = box(m, "R-Semelle", (-0.375, -3.75, 0), (15.75 if toe != "pied_ours" else 17.5, 1, 22), rk.steel(p.dark, shade(p.dark, 0.5), p.c))
    return m, legs_chain(m, waist + list(waist_extra), cuisse + list(tassets or []) + list(thigh_extra), greave + poleyn + [wing] + list(calf_extra),
                         shoe + tip + [sole] + list(foot_extra))


def soft_legs(m, hose, boot, turn=None, knee=None, toe="botte", skirt=None, wraps=None, baggy=False, fur_top=None, sole=None,
              skirt_trim=None, calf_extra=(), foot_extra=(), thigh_extra=(), waist_extra=()):
    """Chausses et chaussures souples.
    toe : "botte" (haute botte), "poulaine" (soulier pointu), "babouche" (pointe relevee), "chausson" ; skirt : peinture du
    bas de robe porte par le mollet ; wraps : bandes molletieres ; baggy : sarouel bouffant ; fur_top : revers de fourrure."""
    waist = octa(m, "Taille", (0, 0, 0), (27, 11, 20.1), hose, 1.25)
    if baggy:
        upper = octa(m, "R-Chausse", (0, -1, 0), (14.4, 21, 16), hose, 3)
        calf = octa(m, "R-Chausse_Bas", (0, 6, 0), (13.5, 12, 15.5), hose, 3, top=False)
        calf += octa(m, "R-Fronce", (0, 0, 0), (11.5, 2.5, 13.5), turn or hose, 2)
    else:
        upper = octa(m, "R-Chausse", (0, -1, 0), (11.5, 21, 13.5), hose, 1.25)
        calf = [box(m, "R-Chausse_Bas", (0, 7.5, 0), (10.75, 9, 12.75), hose)]
    if knee:
        calf += octa(m, "R-Genouillere", (0, 12, 3), (12, 7, 9.5), knee, 1.5)
    if toe == "botte":
        calf += octa(m, "R-Botte", (0, -3.5, 0), (12, 16.5, 14.5), boot, 1.75, top=False)
        if fur_top:
            calf += octa(m, "R-Botte_Fourrure", (0, 6, 0), (14.5, 4.5, 17), fur_top, 3)
        elif turn:
            calf += octa(m, "R-Botte_Revers", (0, 5.5, 0), (13.25, 3, 15.75), turn, 2.25)
    elif wraps:
        calf += octa(m, "R-Molletiere", (0, -3, 0), (11.75, 15, 14), wraps, 1.5)
        if fur_top:
            calf += octa(m, "R-Botte_Fourrure", (0, 5, 0), (14, 4, 16.5), fur_top, 3)
    foot = octa(m, "R-Soulier", (-0.375, 0.5, 0), (15.25, 8.5, 21), boot, 0.75)
    sole_p = sole or rk.steel(rk.LEATHER_DARK, (20, 12, 10), rk.LEATHER)
    foot.append(box(m, "R-Semelle", (-0.375, -3.75, 0), (15.75, 1, 22), sole_p))
    if toe == "poulaine":
        foot += [box(m, "R-Poulaine", (-0.5, -2, 13.5), (6.5, 3.5, 7), boot), box(m, "R-Poulaine_Bout", (-0.5, -2.6, 19), (3.5, 2, 5), boot)]
    elif toe == "babouche":
        foot += [box(m, "R-Babouche", (-0.5, -2, 13), (8, 3.5, 6), boot), box(m, "R-Babouche_Bout", (-0.5, -0.25, 16.75), (3.5, 4, 2.5), boot, q=tilt(-30))]
    if skirt:
        calf += long_skirt_calf(m, skirt, trim=skirt_trim)
    return m, legs_chain(m, waist + list(waist_extra), upper + list(thigh_extra), calf + list(calf_extra), foot + list(foot_extra))


# ---------------------------------------------------------------------------------------------------------------------
# Accessoires (2026-12-16 : « plus de details »)
# ---------------------------------------------------------------------------------------------------------------------
def _norm(v):
    n = math.sqrt(sum(c * c for c in v))
    return tuple(c / n for c in v)


def _at(a, d, t):
    return tuple(a[i] + d[i] * t for i in range(3))


def besagews(m, face_paint, edge_paint, boss_paint, y=7.5, x=10.25, z=12.9, s=6.0):
    """Rondelles d'aisselle (besagues) : disque a huit pointes et bouton, devant les epaules."""
    plate = box(m, "R-Besague", (-x, y, z), (s, s, 0.75), face_paint)
    star = box(m, "R-Besague_Pointes", (-x, y, z + 0.15), (s * 0.8, s * 0.8, 0.75), edge_paint, q=q_axis((0, 0, 1), 45))
    boss = box(m, "R-Besague_Bouton", (-x, y, z + 0.7), (1.75, 1.75, 1), boss_paint, q=q_axis((0, 0, 1), 45))
    return sym(m, plate, star, boss)


def lance_rest(m, paint, y=-2.5, x=8.5, z=13.0):
    """Arret de cuirasse : support de lance boulonne sur le flanc droit du plastron."""
    return [box(m, "Arret_Lance", (-x, y, z), (4.5, 1.5, 2.25), paint),
            box(m, "Arret_Crochet", (-x - 2.0, y + 1.75, z + 0.6), (1, 3.5, 1), paint)]


def sword(m, sheath, metal, grip, side=1, length=24, x=17.75, top=(1.0, 4.0), lean=0.45, name="Epee"):
    """Epee au fourreau pendue a la hanche (side 1 = gauche) : fourreau en biais vers l'arriere, chape, bouterolle, garde, fusee, pommeau.
    Noeuds du bassin."""
    d = _norm((0, -1, -lean))
    a = (side * x, top[0], top[1])
    b = _at(a, d, length)
    n = _norm((0, -d[2], d[1]))                                          # perpendiculaire a la lame, dans le plan YZ
    nodes = [rod(m, name + "_Fourreau", a, b, 2.5, sheath),
             rod(m, name + "_Chape", _at(a, d, 0.25), _at(a, d, 2.5), 3.0, metal),
             rod(m, name + "_Bouterolle", _at(b, d, -2.5), _at(b, d, -0.1), 2.9, metal)]
    g0 = _at(a, d, -0.75)
    nodes.append(rod(m, name + "_Garde", _at(g0, n, -3.5), _at(g0, n, 3.5), 1.25, metal))
    nodes.append(rod(m, name + "_Fusee", _at(a, d, -1.25), _at(a, d, -6.0), 1.5, grip))
    nodes.append(box(m, name + "_Pommeau", _at(a, d, -6.75), (2.25, 2.25, 2.25), metal, q=q_axis((1, 0, 0), 45)))
    return nodes


def dagger(m, sheath, metal, grip, side=-1, x=16.25, top=(0.0, 7.5), name="Dague"):
    """Dague (rondel ou basilard) a la hanche droite, presque droite."""
    d = _norm((0, -1, -0.15))
    a = (side * x, top[0], top[1])
    b = _at(a, d, 10)
    return [rod(m, name + "_Fourreau", a, b, 1.75, sheath),
            rod(m, name + "_Bouterolle", _at(b, d, -1.5), _at(b, d, -0.1), 2.1, metal),
            box(m, name + "_Garde", _at(a, d, -0.5), (1.25, 1.0, 3.5), metal),
            rod(m, name + "_Fusee", _at(a, d, -1.0), _at(a, d, -4.0), 1.25, grip),
            box(m, name + "_Pommeau", _at(a, d, -4.6), (2.0, 1.25, 2.0), metal)]


def girdle_book(m, cover, metal, x=10.0, y=-12.5, z=12.4, belt_y=-6.5, name="Grimoire"):
    """Livre de ceinture : pendu par une chainette, fermoir et coins de metal (noeuds du ventre)."""
    return [rod(m, name + "_Chainette", (x, belt_y, z - 0.6), (x, y + 4.5, z), 0.6, metal),
            box(m, name, (x, y, z), (6.5, 8.5, 2.5), cover),
            box(m, name + "_Tranche", (x, y, z - 0.1), (5.75, 7.75, 2.75), metal, hidden=("front", "back")),
            box(m, name + "_Fermoir", (x + 2.75, y, z + 1.0), (1.75, 2.25, 1.0), metal)]


def scroll_case(m, leather, metal, x=-15.5, y=-6.0, z=-6.0, length=12, tilt_deg=25, name="Etui"):
    """Etui a parchemins de cuir, bouchons de metal, porte en biais sur la hanche ou le dos."""
    d = _norm((0, math.cos(math.radians(tilt_deg)), -math.sin(math.radians(tilt_deg))))
    a = (x, y, z)
    b = _at(a, d, length)
    return [rod(m, name, a, b, 2.75, leather),
            rod(m, name + "_Bouchon", _at(b, d, -0.25), _at(b, d, 1.25), 3.25, metal),
            rod(m, name + "_Fond", _at(a, d, -1.0), _at(a, d, 0.5), 3.25, metal)]


def amulet(m, chain, pendant, gem, top_y=13.5, y=3.5, z=12.8, w=10.0, name="Amulette"):
    """Pendentif sur une chaine en V."""
    return [rod(m, name + "_Chaine_D", (-w / 2.0, top_y, z), (-0.6, y + 2.5, z), 0.55, chain),
            rod(m, name + "_Chaine_G", (w / 2.0, top_y, z), (0.6, y + 2.5, z), 0.55, chain),
            box(m, name, (0, y, z + 0.1), (4, 4, 0.9), pendant, q=q_axis((0, 0, 1), 45)),
            box(m, name + "_Pierre", (0, y, z + 0.7), (1.9, 1.9, 0.9), gem, q=q_axis((0, 0, 1), 45))]


def cape_clasps(m, metal, gem, y=11.5, x=9.0, z=12.9, chain=True, name="Agrafe"):
    """Agrafes de manteau sur les clavicules, reliees par une chaine."""
    clasp = box(m, "R-" + name, (-x, y, z), (3.75, 3.75, 1.0), metal, q=q_axis((0, 0, 1), 45))
    stone = box(m, "R-" + name + "_Pierre", (-x, y, z + 0.6), (1.75, 1.75, 0.9), gem)
    nodes = sym(m, clasp, stone)
    if chain:
        nodes.append(box(m, name + "_Chaine", (0, y - 1.25, z - 0.15), (2 * x - 3, 0.6, 0.6), metal))
    return nodes


def straps(m, strap, buckle, ys, w=12.5, d=15.0, x=0.0, z=0.0, name="R-Sangle"):
    """Sangles bouclees autour d'un membre (bottes, brassards, cuissards)."""
    nodes = []
    for i, y in enumerate(ys):
        nodes.append(box(m, "%s_%d" % (name, i), (x, y, z), (w, 1.25, d), strap, hidden=("top", "bottom")))
        nodes.append(box(m, "%s_Boucle_%d" % (name, i), (x - w / 2.0 - 0.3, y, z + d * 0.2), (0.75, 1.9, 1.9), buckle))
    return nodes


def spurs(m, metal, y=0.75, z=-10.6, name="R-Eperon"):
    """Eperon a molette au talon (noeuds du pied)."""
    return [rod(m, name, (-0.4, y, z), (-0.4, y + 0.5, z - 3.5), 0.75, metal),
            box(m, name + "_Molette", (-0.4, y + 0.6, z - 4.0), (0.5, 2.5, 2.5), metal, q=q_axis((1, 0, 0), 45))]


def purse(m, cloth, metal, x=-11.0, y=-11.0, z=12.0, name="Aumoniere"):
    """Aumoniere : bourse d'etoffe a fermoir de metal et glands."""
    return [box(m, name, (x, y, z), (5.5, 6.5, 2.5), cloth),
            box(m, name + "_Fermoir", (x, y + 3.5, z), (6.0, 1.25, 3.0), metal),
            box(m, name + "_Gland", (x, y - 4.25, z), (1.25, 2.25, 1.25), metal)]


def knuckles(m, metal, n=4, name="R-Clou"):
    """Clous de metal sur le dos de la main (gants de cuir)."""
    return [box(m, "%s_%d" % (name, i), (-5.75, 0.5, -4.5 + i * 3.0), (0.75, 1.25, 1.25), metal) for i in range(n)]


def rune_orbit(m, glow, n=5, r=24.0, y=6.0, size=3.5, name="Glyphe"):
    """Glyphes lumineux qui flottent autour du torse (tenues de mage les plus hautes)."""
    nodes = []
    for i in range(n):
        a = 2 * math.pi * i / n + 0.4
        nodes.append(box(m, "%s_%d" % (name, i), (math.sin(a) * r, y + (i % 2) * 6, math.cos(a) * r), (size, size, 0.5), glow,
                         q=q_axis((0, 1, 0), math.degrees(a))))
    return nodes


def tassel(m, cord, x, y, z, length=5.0, name="Gland"):
    """Gland de passementerie."""
    return [rod(m, name + "_Cordon", (x, y, z), (x, y - length, z), 0.5, cord),
            box(m, name, (x, y - length - 1.25, z), (1.75, 2.5, 1.75), cord)]


# ---------------------------------------------------------------------------------------------------------------------
# Jupes a pans (2026-12-16, « principes des tenues du jeu ») : comme les robes vanilla (Cindercloth, Trailer_Mage, Silk),
# des pans d'etoffe plats a double face pendus au bassin, par etages de plus en plus evases. Le Torse porte les premiers
# etages (jusqu'au genou), les Jambieres le dernier (jusqu'aux chevilles) : les deux ensemble font la robe entiere.
# ---------------------------------------------------------------------------------------------------------------------
ROBE_ROWS = ((13.0, 5.0), (14.0, 10.0), (15.0, 16.0))         # (longueur, evasement en degres) : hanche -> genou -> cheville
TUNIC_ROWS = ((12.0, 6.0), (11.0, 13.0))                       # tunique ou tabard au genou
SKIRT_X, SKIRT_Z, SKIRT_TOP = 14.9, 11.7, -3.0                 # bassin : demi-largeur, demi-profondeur, haut des pans


def _rows_geometry(rows, top):
    """Pour chaque etage : (y haut, y bas, deport haut, deport bas, longueur, angle)."""
    out, y, o = [], top, 0.0
    for L, a in rows:
        r = math.radians(a)
        y2, o2 = y - L * math.cos(r), o + L * math.sin(r)
        out.append((y, y2, o, o2, L, a))
        y, o = y2, o2
    return out


def edge_cut(img, kind, depth, seed=5, metal=None):
    """Bas d'un pan : "pointes" (dents decoupees, mode des houppelandes), "festons" (arrondis), "frange", "dechire",
    "lanieres" (cuir decoupe en lanieres), "pieces" (pieces d'or pendues). Travaille sur les depth pixels du bas."""
    h, w = len(img), len(img[0])
    rnd = random.Random(seed)
    tooth = max(4, int(depth * 0.9))
    for x in range(w):
        if kind == "pointes":
            u = (x % tooth) / float(tooth)
            cut = int(depth * (1 - abs(u * 2 - 1)))
        elif kind == "festons":
            u = (x % tooth) / float(tooth) * 2 - 1
            cut = int(depth * (1 - math.sqrt(max(0.0, 1 - u * u))))
        elif kind == "dechire":
            cut = int(depth * (0.35 + 0.65 * fbm(x * 0.21 + seed, seed * 0.7)))
        elif kind in ("frange", "lanieres"):
            step = 3 if kind == "frange" else 5
            cut = depth if x % step == step - 1 else int(depth * 0.15 * rnd.random())
        else:
            cut = 0
        for y in range(h - cut, h):
            img[y][x][3] = 0
        if kind == "frange" and metal and x % 3 != 2:
            for y in range(h - depth, h - cut):
                img[y][x][:3] = list(mix(metal[1], metal[2], (y - h + depth) / float(depth)))
        if kind in ("pointes", "festons") and metal:                  # liseré qui suit la decoupe
            for y in range(max(0, h - cut - 2), h - cut):
                img[y][x][:3] = list(metal[0])
    if kind == "pieces" and metal:
        for x in range(3, w - 3, 7):
            cy = h - depth // 2 - (x // 7) % 2 * 2
            for y in range(h - depth - 2, cy):
                img[y][x][:3], img[y][x][3] = list(metal[1]), 255
            disc(img, x + 0.5, cy, 2.6, metal[0])
            put(img, x, cy - 1, metal[2])
    return img


def strips_cut(img, n, gap=2, from_y=6):
    """Fend un pan en n lanieres (pteryges, rubans, pans de peau) : colonnes transparentes sous from_y."""
    h, w = len(img), len(img[0])
    for k in range(1, n):
        x0 = int(round(w * k / float(n))) - gap // 2
        for x in range(max(0, x0), min(w, x0 + gap)):
            for y in range(from_y, h):
                img[y][x][3] = 0
    return img


def panel_skirt(m, paint, rows=ROBE_ROWS, only=None, x=SKIRT_X, z=SKIRT_Z, top=SKIRT_TOP, faces=("front", "back", "right", "left"),
                back_paint=None, side_paint=None, slit=0.0, under=None, edge=None, edge_depth=6, edge_metal=None, strips=None,
                widths=None, name="Pan"):
    """Pans d'etoffe a double face pendus au bassin, etages de plus en plus evases (noeuds du bassin).
    rows : (longueur, angle) de chaque etage ; only : indices des etages a produire (Torse (0, 1), Jambieres (2,)) ; les
    etages se suivent exactement d'un modele a l'autre. faces : pans a poser ; slit : fente du devant (robe ouverte, caftan),
    under : peinture de la sous-robe vue par la fente. edge : decoupe du bas (edge_cut). strips : {face: n} lanieres.
    widths : {face: demi-largeur} pour un pan plus etroit que le corps (tabard)."""
    geo = _rows_geometry(rows, top)
    total = sum(g[4] for g in geo)
    o_max = geo[-1][3]
    only = range(len(geo)) if only is None else only
    yaw_of = {"front": 0, "left": 90, "back": 180, "right": -90}
    normal = {"front": (0, 0, 1), "back": (0, 0, -1), "right": (-1, 0, 0), "left": (1, 0, 0)}
    widths = widths or {}
    nodes = []

    def big(face, pnt, half_w, seed, grow=1.0):
        W = int(math.ceil(2 * (half_w + o_max * grow + 0.3) * D)) + 2
        Ht = int(math.ceil(total * D)) + len(geo)
        img = pnt(face if face in ("front", "back") else "left", W, Ht, seed)
        if edge:
            edge_cut(img, edge, edge_depth, seed, edge_metal)
        if strips and strips.get(face):
            strips_cut(img, strips[face])
        return img

    def row_img(src, y0, h, hw_t, hw_b, x_from=None):
        """Tranche de l'image du pan, en trapeze (le surplus en alpha) ; x_from : moitie de pan (fente)."""
        W = len(src[0])
        w = int(math.ceil(2 * hw_b * D))
        w += w % 2
        img = []
        for yy in range(h):
            hw = (hw_t + (hw_b - hw_t) * (yy + 0.5) / h) * D
            sy = min(len(src) - 1, y0 + yy)
            row = []
            for xx in range(w):
                u = xx + 0.5 - w / 2.0
                sx = int(W / 2.0 + u)
                if abs(u) > hw or not 0 <= sx < W or (x_from is not None and abs(u) < x_from * D):
                    row.append([0, 0, 0, 0])
                else:
                    row.append(list(src[sy][sx]))
            img.append(row)
        return img

    for face in faces:
        base_r = z if face in ("front", "back") else x
        half = widths.get(face, x if face in ("front", "back") else z)
        full = widths.get(face) is None
        pnt = (back_paint if face == "back" else side_paint if face in ("left", "right") else None) or paint
        src = big(face, pnt, half, hash_seed_(m.name + name + face), 1.0 if full else 0.35)
        under_src = big("front", under, slit + 2, 11) if (face == "front" and slit and under) else None
        n = normal[face]
        ystart = 0
        for i, (y1, y2, o1, o2, L, a) in enumerate(geo):
            h = int(math.ceil(L * D)) + 1
            if i in only:
                grow1, grow2 = (o1, o2) if full else (o1 * 0.35, o2 * 0.35)
                hw_t, hw_b = half + grow1 + 0.3, half + grow2 + 0.3
                c = tuple(n[k] * (base_r + (o1 + o2) / 2.0) for k in range(3))
                c = (c[0], (y1 + y2) / 2.0, c[2])
                q = qm(q_axis((0, 1, 0), yaw_of[face]), q_axis((1, 0, 0), -a))
                tag = "%s_%s_%d" % (name, {"front": "Devant", "back": "Dos", "right": "R", "left": "L"}[face], i)
                img = row_img(src, ystart, h, hw_t, hw_b, x_from=slit / 2.0 if (face == "front" and slit) else None)
                nodes.append(_quad_node(m, tag, c, img, q))
                if under_src is not None:
                    ui = row_img(under_src, ystart, h, slit / 2.0 + 1.5 + o1 * 0.2, slit / 2.0 + 1.5 + o2 * 0.2)
                    cu = tuple(n[k] * (base_r - 0.7 + (o1 + o2) / 2.0) for k in range(3))
                    nodes.append(_quad_node(m, tag + "_Sous", (cu[0], (y1 + y2) / 2.0, cu[2]), ui, q))
            ystart += h - 1
    return nodes


def hash_seed_(s):
    return sum((i + 1) * ord(c) for i, c in enumerate(s)) % 977


def _quad_node(m, name, pos, img, q):
    """Quad a double face (comme armor_kit.quad) ; ne pose pas une tranche vide."""
    return quad(m, name, pos, img, q)


def image_paint(img):
    """Peinture tiree d'une image toute faite (tabard aux armes...), etiree au plus proche a la taille du pan."""
    H0, W0 = len(img), len(img[0])

    def paint(face, w, h, seed):
        return [[list(img[min(H0 - 1, y * H0 // h)][min(W0 - 1, x * W0 // w)]) for x in range(w)] for y in range(h)]
    return paint
