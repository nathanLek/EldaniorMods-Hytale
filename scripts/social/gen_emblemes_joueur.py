"""Dessins des emblemes de la plaque de nom : medaillon de classe de base (Guerrier, Mage, Archer, Assassin, Marchand) et ecu
noble a la couronne, 64x64. Couleurs des classes reprises des medaillons de la Statue des Classes
(scripts/classes/gen_statue_classes.py).

v2 du 2026-12-08 (« retravaille les icones ») : rendu sur-echantillonne (4x4 points par pixel : courbes lissees a
l'interieur, silhouette nette + contour sombre a l'exterieur), metal biseaute (lumiere en haut a gauche), symboles plus
lisibles : epee longue, baton a orbe lumineux, arc bande avec fleche, deux dagues croisees detourees, bourse d'or et piles de
pieces ; ecu noble a couronne fleuronnee.

Bibliotheque utilisee par gen_plaque_nom.py (qui ecrit les textures).
Usage seul : python3 scripts/social/gen_emblemes_joueur.py <apercu.png>   (planche des emblemes)
"""
import math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

S = 64
C = 32.0
SS = 4                                   # points par cote de pixel

# Classes de base : (id, fond sombre, couleur vive) - teintes de la Statue des Classes
CLASSES = (
    ("Guerrier", (112, 24, 22), (255, 96, 70)),
    ("Mage", (34, 30, 118), (120, 170, 255)),
    ("Archer", (22, 78, 32), (130, 230, 100)),
    ("Assassin", (56, 20, 82), (200, 110, 255)),
    ("Marchand", (92, 58, 12), (255, 212, 80)),
)
WHITE = (255, 252, 244)
OUTLINE = (18, 11, 18)
GOLD_L, GOLD, GOLD_D = (255, 238, 150), (240, 186, 64), (138, 82, 26)
STEEL_L, STEEL, STEEL_D = (240, 244, 252), (176, 186, 206), (104, 112, 138)
WOOD_L, WOOD, WOOD_D = (196, 138, 82), (140, 88, 48), (84, 50, 28)
LEATHER, LEATHER_D = (110, 62, 40), (64, 34, 24)
NOBLE_FIELD = (60, 34, 118)
LIGHT = (-0.62, -0.78)                   # direction d'ou vient la lumiere (haut gauche)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def bevel(lo, mid, hi, k):
    """k dans [-1, 1] : -1 ombre, 0 teinte moyenne, 1 lumiere."""
    return mix(mid, hi, k) if k >= 0 else mix(mid, lo, -k)


def lit(dx, dy):
    n = math.hypot(dx, dy) or 1.0
    return (dx * LIGHT[0] + dy * LIGHT[1]) / n


# --- formes : f(x, y) -> bool, en coordonnees continues (0..64) ------------------------------------------------------------
def circle(cx, cy, r):
    return lambda x, y: (x - cx) ** 2 + (y - cy) ** 2 <= r * r


def ellipse(cx, cy, rx, ry):
    return lambda x, y: ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1


def ring(cx, cy, r0, r1):
    return lambda x, y: r0 * r0 <= (x - cx) ** 2 + (y - cy) ** 2 <= r1 * r1


def rect(x0, y0, x1, y1):
    return lambda x, y: x0 <= x <= x1 and y0 <= y <= y1


def seg_d(ax, ay, bx, by, x, y):
    dx, dy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)))
    return math.hypot(x - ax - t * dx, y - ay - t * dy)


def seg(ax, ay, bx, by, r):
    return lambda x, y: seg_d(ax, ay, bx, by, x, y) <= r


def poly(*pts):
    def f(x, y):
        inside = False
        n = len(pts)
        for i in range(n):
            (x1, y1), (x2, y2) = pts[i], pts[(i + 1) % n]
            if (y1 > y) != (y2 > y) and x < x1 + (y - y1) * (x2 - x1) / (y2 - y1):
                inside = not inside
        return inside
    return f


def union(*fs):
    return lambda x, y: any(f(x, y) for f in fs)


def dilate(f, r=1.0):
    pts = [(r * math.cos(a), r * math.sin(a)) for a in [i * math.pi / 4 for i in range(8)]]
    return lambda x, y: f(x, y) or any(f(x + dx, y + dy) for dx, dy in pts)


def frame(cx, cy, deg):
    """Repere tourne : u vers le haut de l'objet (deg = 0 : haut de l'image, sens horaire), v vers sa droite."""
    a = math.radians(deg)
    ux, uy = math.sin(a), -math.cos(a)
    vx, vy = -uy, ux

    def to(x, y):
        return (x - cx) * ux + (y - cy) * uy, (x - cx) * vx + (y - cy) * vy

    return to, (ux, uy), (vx, vy)


def sparkle(cx, cy, r):
    return lambda x, y: (abs(x - cx) / r) ** 0.5 + (abs(y - cy) / r) ** 0.5 <= 1


# --- calques : (forme, couleur(x, y, dessous) -> rgb) -------------------------------------------------------------------------
def solid(c):
    return lambda x, y, b: c


def glow(c, cx, cy, r, a=0.7):
    def f(x, y, b):
        t = max(0.0, 1 - math.hypot(x - cx, y - cy) / r)
        return mix(b, c, a * t * t) if b is not None else None
    return f


def render(layers):
    """Image 64x64 : [r, g, b, a] ; silhouette nette (au moins la moitie du pixel couverte), interieur lisse."""
    img = [[[0, 0, 0, 0] for _ in range(S)] for _ in range(S)]
    for py in range(S):
        for px in range(S):
            acc, n = [0.0, 0.0, 0.0], 0
            for sy in range(SS):
                for sx in range(SS):
                    x, y = px + (sx + 0.5) / SS, py + (sy + 0.5) / SS
                    col = None
                    for shape, color in layers:
                        if shape(x, y):
                            c = color(x, y, col)
                            if c is not None:
                                col = c
                    if col is not None:
                        acc[0] += col[0]; acc[1] += col[1]; acc[2] += col[2]
                        n += 1
            if n * 2 >= SS * SS:
                img[py][px] = [round(v / n) for v in acc] + [255]
    return img


def outline(img, passes=2):
    for k in range(passes):
        n8 = ((1, 0), (-1, 0), (0, 1), (0, -1)) + (() if k else ((1, 1), (1, -1), (-1, 1), (-1, -1)))
        add = [(x, y) for y in range(S) for x in range(S) if not img[y][x][3]
               and any(0 <= x + dx < S and 0 <= y + dy < S and img[y + dy][x + dx][3] for dx, dy in n8)]
        for x, y in add:
            img[y][x] = list(OUTLINE) + [255]
    return img


# --- medaillon ------------------------------------------------------------------------------------------------------------------
R_OUT, R_GOLD_IN, R_FIELD = 29.4, 24.6, 23.0


def medallion(dark, bright):
    def gold_ring(x, y, b):
        k = lit(x - C, y - C)
        d = math.hypot(x - C, y - C)
        t = (d - R_GOLD_IN) / (R_OUT - R_GOLD_IN)            # 0 bord interieur, 1 bord exterieur
        rim = 1 - abs(t - 0.45) * 2.2                           # arete brillante au milieu de l'anneau
        return bevel(GOLD_D, GOLD, GOLD_L, 0.75 * k + 0.35 * rim - 0.1)

    def inset(x, y, b):                                         # biseau interieur : ombre en haut, lumiere en bas
        return bevel(GOLD_D, mix(GOLD, GOLD_D, 0.4), GOLD, -0.9 * lit(x - C, y - C))

    def field(x, y, b):
        d = math.hypot(x - C, y - (C - 5)) / (R_FIELD + 6)
        base = mix(mix(dark, bright, 0.28), mix(dark, OUTLINE, 0.45), d ** 1.3)
        return base

    gems = []
    for a in (0, 90, 180, 270):                                 # 4 rivets aux points cardinaux
        gx, gy = C + 27.0 * math.sin(math.radians(a)), C - 27.0 * math.cos(math.radians(a))
        gems.append((circle(gx, gy, 1.9), lambda x, y, b, gx=gx, gy=gy: bevel(GOLD_D, GOLD_L, WHITE, lit(x - gx, y - gy))))
    return ([(circle(C, C, R_OUT), gold_ring), (ring(C, C, R_GOLD_IN - 0.01, R_GOLD_IN + 1.2), inset)] + gems +
            [(circle(C, C, R_GOLD_IN), solid(OUTLINE)), (circle(C, C, R_FIELD), field)])


def in_field(layers):
    """Restreint des calques de symbole au fond du medaillon."""
    inside = circle(C, C, R_FIELD - 0.2)
    return [(lambda x, y, s=s: inside(x, y) and s(x, y), c) for s, c in layers]


def shadow_of(shape, d=1.3):
    """Contour sombre (ombre portee) d'un symbole : le detache du fond et des autres pieces."""
    return (dilate(shape, d), lambda x, y, b: mix(b, OUTLINE, 0.85) if b is not None else OUTLINE)


# --- symboles ----------------------------------------------------------------------------------------------------------------------
def sym_sword(bright):
    to, _, _ = frame(32, 33, 0)

    def L(f):
        return lambda x, y: f(*to(x, y))

    blade = L(lambda u, v: -5 <= u <= 21.5 and abs(v) <= (3.3 if u < 15 else 3.3 * (21.5 - u) / 6.5))
    guard = L(lambda u, v: (-8.2 <= u <= -5 and abs(v) <= 10.5) or (u + 5.4) ** 2 / 4 + (abs(v) - 10.6) ** 2 / 5 <= 1.6)
    grip = L(lambda u, v: -16 <= u <= -8 and abs(v) <= 1.9)
    pommel = L(lambda u, v: (u + 18.2) ** 2 + v * v <= 3.4 ** 2)
    whole = union(blade, guard, grip, pommel)

    def blade_c(x, y, b):
        u, v = to(x, y)
        if abs(v) <= 0.7 and u < 15:
            return mix(STEEL_D, STEEL, 0.35)                     # gorge
        side = -1 if v < 0 else 1
        k = 0.85 if side < 0 else -0.35
        if abs(v) >= 2.6 or (u >= 15 and abs(v) >= 3.3 * (21.5 - u) / 6.5 - 0.8):
            k += 0.25                                            # fil de la lame
        return bevel(STEEL_D, STEEL, STEEL_L, k)

    def gold_c(x, y, b):
        u, v = to(x, y)
        return bevel(GOLD_D, GOLD, GOLD_L, 0.9 if u > -6.4 else -0.4)

    def grip_c(x, y, b):
        u, v = to(x, y)
        band = int((u + 16) / 2.0) % 2 == 0
        return mix(LEATHER if band else LEATHER_D, WHITE, 0.15 if v < -0.6 else 0)

    def pommel_c(x, y, b):
        u, v = to(x, y)
        if (u + 18.2) ** 2 + v * v <= 1.7 ** 2:
            return mix(bright, WHITE, 0.55) if u > -18 and v < 0 else bright
        return bevel(GOLD_D, GOLD, GOLD_L, lit(-v, -(u + 18.2)))

    return [
        (circle(C, C, R_FIELD), glow(bright, 32, 26, 22, 0.35)),
        shadow_of(whole), (blade, blade_c), (grip, grip_c), (guard, gold_c), (pommel, pommel_c)]


def sym_staff(bright):
    to, _, _ = frame(31, 34, 32)
    ou, ov = 14.0, 0.0                                           # orbe, dans le repere du baton
    ox, oy = 31 + ou * math.sin(math.radians(32)), 34 - ou * math.cos(math.radians(32))

    def L(f):
        return lambda x, y: f(*to(x, y))

    shaft = L(lambda u, v: -22 <= u <= 7 and abs(v) <= 1.8)
    knot = L(lambda u, v: (-4 <= u <= -1.6 or -15 <= u <= -12.6) and abs(v) <= 2.6)

    def claw_f(u, v):
        d = math.hypot(u - ou, v - ov)
        return 5.6 <= d <= 7.6 and u - ou < 3.4 and not (abs(v) < 1.6 and u - ou > 0)
    claw = L(lambda u, v: claw_f(u, v) or (5 <= u <= 8.5 and abs(v) <= 2.4))
    orb = circle(ox, oy, 5.4)
    whole = union(shaft, knot, claw, orb)

    def wood_c(x, y, b):
        u, v = to(x, y)
        return bevel(WOOD_D, WOOD, WOOD_L, -0.8 * v / 1.8)

    def orb_c(x, y, b):
        d = math.hypot(x - (ox - 1.6), y - (oy - 1.8)) / 7.5
        if d < 0.28:
            return WHITE
        return mix(mix(bright, WHITE, 0.55), mix(bright, OUTLINE, 0.25), d)

    stars = union(sparkle(17, 20, 4.2), sparkle(46.5, 44, 3.4), sparkle(20.5, 45.5, 2.4))
    return [(circle(C, C, R_FIELD), glow(bright, ox, oy, 19, 0.75)),
            (stars, solid(mix(bright, WHITE, 0.75))),
            shadow_of(whole), (shaft, wood_c), (knot, lambda x, y, b: bevel(GOLD_D, GOLD, GOLD_L, lit(*to(x, y)[::-1]))),
            (claw, wood_c), (orb, orb_c)]


def sym_bow(bright):
    deg = 45
    to, _, _ = frame(31, 33, deg)                                # u = sens de la fleche (haut droite)
    acx, ar, amax = -9.0, 17.0, 64.0                             # arc : centre, rayon, demi-ouverture

    def arc_f(u, v):
        du, dv = u - acx, v
        d = math.hypot(du, dv)
        ang = abs(math.degrees(math.atan2(dv, du)))
        if ang > amax:
            return False
        w = 3.4 - 2.0 * ang / amax
        return abs(d - ar) <= w / 2

    tips = [(acx + ar * math.cos(math.radians(a)), ar * math.sin(math.radians(a))) for a in (amax, -amax)]
    nock = (-13.5, 0.0)

    def string_f(u, v):
        return min(seg_d(tips[0][0], tips[0][1], *nock, u, v), seg_d(tips[1][0], tips[1][1], *nock, u, v)) <= 0.55

    L = lambda f: (lambda x, y: f(*to(x, y)))                     # noqa: E731
    arc = L(arc_f)
    string = L(string_f)
    shaft = L(lambda u, v: -17 <= u <= 15 and abs(v) <= 1.2)
    head = L(lambda u, v: 14 <= u <= 22.5 and abs(v) <= 3.6 * (22.5 - u) / 8.5)
    fletch = L(lambda u, v: -20 <= u <= -11.5 and 1.0 <= abs(v) <= 1.0 + min(4.6, (u + 20) * 1.1) * (1 if u < -14 else (-11.5 - u) / 2.5))
    whole = union(arc, shaft, head, fletch)

    def arc_c(x, y, b):
        u, v = to(x, y)
        ang = abs(math.degrees(math.atan2(v, u - acx)))
        if ang < 9:
            return mix(bright, OUTLINE, 0.3) if int(v * 1.2) % 2 else bright      # poignee bandee
        if ang > amax - 7:
            return bevel(GOLD_D, GOLD, GOLD_L, 0.4)                                # embouts
        d = math.hypot(u - acx, v)
        return bevel(WOOD_D, WOOD, WOOD_L, (d - ar) * 0.6)

    def head_c(x, y, b):
        u, v = to(x, y)
        return bevel(STEEL_D, STEEL, STEEL_L, 0.8 if v < 0 else -0.3)

    return [(circle(C, C, R_FIELD), glow(bright, 32, 30, 22, 0.3)),
            (string, solid(mix(WHITE, STEEL, 0.3))),
            shadow_of(whole), (shaft, solid(mix(WOOD_L, WHITE, 0.25))), (fletch, solid(bright)),
            (head, head_c), (arc, arc_c)]


def dagger(cx, cy, deg, bright):
    to, _, _ = frame(cx, cy, deg)
    L = lambda f: (lambda x, y: f(*to(x, y)))                     # noqa: E731

    def blade_w(u):
        return 4.2 * (1 - (max(0.0, u - 4) / 18) ** 1.6)

    blade = L(lambda u, v: 0 <= u <= 22 and abs(v) <= blade_w(u))
    guard = L(lambda u, v: -2.4 <= u <= 0.2 and abs(v) <= 7.2)
    grip = L(lambda u, v: -9.5 <= u <= -2.4 and abs(v) <= 2.0)
    pommel = L(lambda u, v: (u + 11.4) ** 2 + v * v <= 2.8 ** 2)
    whole = union(blade, guard, grip, pommel)

    def blade_c(x, y, b):
        u, v = to(x, y)
        k = 0.85 if v < 0 else -0.35
        if abs(v) >= blade_w(u) - 0.9:
            k += 0.3
        return bevel(STEEL_D, STEEL, STEEL_L, k)

    dark_metal = mix(bright, OUTLINE, 0.55)
    return [shadow_of(whole, 1.2), (blade, blade_c),
            (guard, lambda x, y, b: bevel(mix(dark_metal, OUTLINE, 0.4), dark_metal, mix(bright, WHITE, 0.2),
                                          0.8 if to(x, y)[0] > -0.9 else -0.3)),
            (grip, lambda x, y, b: bright if int((to(x, y)[0] + 9.5) / 1.8) % 2 else mix(bright, OUTLINE, 0.5)),
            (pommel, lambda x, y, b: mix(bright, WHITE, 0.5) if lit(*to(x, y)[::-1]) > 0.3 else bright)]


def sym_daggers(bright):
    return ([(circle(C, C, R_FIELD), glow(bright, 32, 30, 22, 0.35))] +
            dagger(32, 36, -40, bright) + dagger(32, 36, 40, bright))


def sym_purse(bright):
    tan, tan_l, tan_d = (200, 150, 92), (238, 198, 140), (120, 80, 44)
    body = ellipse(32, 37.5, 13.2, 11.5)
    neck = poly((27.6, 28), (36.4, 28), (34.6, 23), (29.4, 23))
    flap = poly((29.2, 23.4), (34.8, 23.4), (40.5, 15.5), (36, 17.4), (32, 14.6), (28, 17.4), (23.5, 15.5))
    tie = union(rect(27.4, 23.6, 36.6, 26.4), circle(37.8, 26, 1.6))
    coin_on_bag = circle(32, 39, 6.4)
    stack_l = [ellipse(17, 50.5 - 2.4 * i, 5.4, 2.2) for i in range(3)]
    stack_r = [ellipse(47.5, 51 - 2.4 * i, 5.0, 2.0) for i in range(2)]
    whole = union(body, neck, flap, tie)

    def cloth(x, y, b):
        k = lit(x - 32, y - 37.5) * min(1.0, math.hypot(x - 32, y - 37.5) / 11) * 0.95
        return bevel(tan_d, tan, tan_l, k)

    def coin(x, y, b, cx, cy, r):
        d = math.hypot(x - cx, y - cy)
        if d > r - 1.1:
            return GOLD_D
        return bevel(GOLD_D, GOLD, GOLD_L, lit(x - cx, y - cy) * 0.9)

    def mark(x, y, b):                                             # losange en relief : biseau inverse de la piece
        return bevel(GOLD_D, mix(GOLD, GOLD_L, 0.3), WHITE, -lit(x - 32, y - 39) * 0.9)

    e_mark = union(lambda x, y: abs(x - 32) / 3.2 + abs(y - 39) / 4.2 <= 1)      # losange frappe sur la piece
    layers = [(circle(C, C, R_FIELD), glow(bright, 32, 36, 22, 0.3))]
    for stack, cx in ((stack_l, 17), (stack_r, 47.5)):
        for i, e in enumerate(stack):
            cy = (50.5 if cx == 17 else 51) - 2.4 * i
            layers += [shadow_of(e, 1.0),
                       (e, lambda x, y, b, cx=cx, cy=cy: bevel(GOLD_D, GOLD, GOLD_L, 0.6 if y < cy - 0.4 else -0.5))]
    layers += [shadow_of(whole), (body, cloth), (neck, cloth), (flap, cloth),
               (tie, lambda x, y, b: bevel(mix(bright, OUTLINE, 0.5), bright, WHITE, 0.6 if y < 25 else -0.2)),
               (dilate(coin_on_bag, 1.0), solid(mix(tan_d, OUTLINE, 0.5))),
               (coin_on_bag, lambda x, y, b: coin(x, y, b, 32, 39, 6.4)), (e_mark, mark)]
    return layers


SYMBOLS = {"Guerrier": sym_sword, "Mage": sym_staff, "Archer": sym_bow, "Assassin": sym_daggers, "Marchand": sym_purse}


def class_emblem(dark, bright, name):
    return outline(render(medallion(dark, bright) + in_field(SYMBOLS[name](bright))))


# --- ecu noble ------------------------------------------------------------------------------------------------------------------
def shield(inset=0.0):
    hw, top, mid, bottom = 25.5 - inset, 4.5 + inset, 31, 60 - inset * 1.35

    def f(x, y):
        if y < top or y > bottom:
            return False
        if y <= mid:
            dip = 2.2 * (1 - min(1.0, abs(x - C) / 9)) if inset == 0 else 2.2 * (1 - min(1.0, abs(x - C) / (9 - inset * 0.3)))
            return abs(x - C) <= hw and y >= top + dip
        t = (y - mid) / (bottom - mid)
        return abs(x - C) <= hw * math.sqrt(max(0.0, 1 - t ** 1.8))
    return f


def noble_emblem():
    outer, groove, inner = shield(), shield(3.6), shield(4.6)

    def border(x, y, b):
        return bevel(GOLD_D, GOLD, GOLD_L, lit(x - C, y - 30) * 0.9)

    def field(x, y, b):
        band = int((x + y) / 5.0) % 2 == 0
        c = mix(NOBLE_FIELD, WHITE, 0.07 if band else 0.0)
        d = math.hypot(x - C, y - 24) / 34
        return mix(mix(c, (150, 110, 230), 0.22), mix(c, OUTLINE, 0.45), d)

    # couronne : bandeau + 3 fleurons (pointes a boules) + 2 pointes intermediaires
    band = rect(15.5, 39.5, 48.5, 46.5)
    body = poly((16, 40), (48, 40), (49, 27), (42, 34), (39.5, 22), (32, 31), (24.5, 22), (22, 34), (15, 27))
    peaks = union(circle(15, 25.6, 2.6), circle(49, 25.6, 2.6), circle(24.5, 20.4, 2.4), circle(39.5, 20.4, 2.4))
    cross = union(rect(30.8, 11.5, 33.2, 21), rect(28.2, 14.2, 35.8, 16.6))
    top_orb = circle(32, 23.6, 3.6)
    crown = union(band, body, peaks, cross, top_orb)

    def gold_c(x, y, b):
        k = 0.7 - (y - 20) / 26 * 1.2
        return bevel(GOLD_D, GOLD, GOLD_L, k)

    def gem(cx, cy, r, col):
        return (circle(cx, cy, r), lambda x, y, b: WHITE if math.hypot(x - cx + r * 0.35, y - cy + r * 0.35) < r * 0.35
                else mix(col, OUTLINE, math.hypot(x - cx, y - cy) / r * 0.5))

    ruby, sapphire = (232, 44, 60), (70, 150, 255)
    layers = [(outer, border), (groove, solid(OUTLINE)), (inner, field),
              (lambda x, y: inner(x, y) and dilate(crown, 1.3)(x, y), lambda x, y, b: mix(b, OUTLINE, 0.85)),
              (crown, gold_c), (rect(15.5, 39.5, 48.5, 40.8), solid(GOLD_L)), (rect(15.5, 45.2, 48.5, 46.5), solid(GOLD_D)),
              gem(32, 43, 2.3, ruby), gem(23.5, 43, 1.7, sapphire), gem(40.5, 43, 1.7, sapphire),
              gem(32, 23.6, 2.1, ruby), gem(15, 25.6, 1.5, sapphire), gem(49, 25.6, 1.5, sapphire)]
    return outline(render(layers))


# --- sorties --------------------------------------------------------------------------------------------------------------------
def emblems():
    """{nom: image 64x64 RGBA (listes [r, g, b, a])} : les 5 classes de base et « Noble »."""
    out = {name: class_emblem(dark, bright, name) for name, dark, bright in CLASSES}
    out["Noble"] = noble_emblem()
    return out


if __name__ == "__main__":
    em = emblems()
    keys, k = list(em), 4
    W, H = len(keys) * 64 * k, 64 * k
    out = [[(em[keys[x // (64 * k)]][y // k][(x // k) % 64][:3] + [255]) if em[keys[x // (64 * k)]][y // k][(x // k) % 64][3]
            else [40, 44, 62, 255] for x in range(W)] for y in range(H)]
    png.write(sys.argv[1], W, H, out)
    print("apercu :", sys.argv[1], keys)
