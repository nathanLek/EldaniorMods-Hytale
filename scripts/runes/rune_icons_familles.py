"""Emblemes des runes de famille (2026-12-14) : une icone dediee par rune, en distances signees (< 0 a l'interieur),
coordonnees [-1, 1] et v vers le bas, comme rune_icons.py. Charge par rune_icons.py : build(globals()) fournit les
primitives (circle, seg, poly, ring, arc, smin, _rot, _skull, _heart, _flame, _bolt, _link, _figure, _blade, _katana,
_arrow, _oval, _leaf, _tree, _silhouette, _flake) puis renvoie EMBLEMS.

Apercu : python3 scripts/runes/familles/apercu_emblemes.py <famille> (planche 128 px + 64 px).
"""
import math

_NEEDED = ("circle", "seg", "poly", "ring", "arc", "smin", "_rot", "_skull", "_heart", "_flame", "_bolt", "_link", "_figure",
           "_blade", "_katana", "_arrow", "_oval", "_leaf", "_tree", "_silhouette", "_flake", "_tendril", "_crystal")


def build(g):
    globals().update({k: g[k] for k in _NEEDED})
    return EMBLEMS


# ============================================================ primitives
def U(*ds): return min(ds)
def sub(a, b): return max(a, -b)
def inter(a, b): return max(a, b)
def outline(d, w=0.04): return abs(d) - w


def sword(u, v, x0, y0, x1, y1, w=0.08):
    """Epee : garde en (x0, y0), pointe en (x1, y1), poignee et pommeau derriere la garde."""
    dx, dy = x1 - x0, y1 - y0
    n = math.hypot(dx, dy) or 1; dx, dy = dx / n, dy / n
    px, py = -dy, dx
    blade = poly(u, v, [(x0 + px * w, y0 + py * w), (x1 - dx * w * 2 + px * w, y1 - dy * w * 2 + py * w), (x1, y1),
                        (x1 - dx * w * 2 - px * w, y1 - dy * w * 2 - py * w), (x0 - px * w, y0 - py * w)])
    guard = seg(u, v, x0 + px * w * 2.6, y0 + py * w * 2.6, x0 - px * w * 2.6, y0 - py * w * 2.6, w * 0.55)
    grip = seg(u, v, x0, y0, x0 - dx * 0.26, y0 - dy * 0.26, w * 0.5)
    pommel = circle(u, v, x0 - dx * 0.32, y0 - dy * 0.32, w * 0.85)
    return U(blade, guard, grip, pommel)


def axe(u, v, x0, y0, x1, y1, s=1.0, double=False):
    """Hache : manche de (x0, y0) a (x1, y1), fer en eventail a tranchant courbe pres de (x1, y1)."""
    dx, dy = x1 - x0, y1 - y0
    n = math.hypot(dx, dy) or 1; dx, dy = dx / n, dy / n
    px, py = -dy, dx
    handle = seg(u, v, x0, y0, x1, y1, 0.05 * s)
    hx, hy = x1 - dx * 0.2 * s, y1 - dy * 0.2 * s

    def head(sign):
        rx, ry = u - hx, v - hy
        a = (rx * dx + ry * dy) / s                       # le long du manche
        b = (rx * px + ry * py) * sign / s                # vers le tranchant
        fan = abs(a) - (0.13 + 1.0 * max(0.0, b))         # s'evase vers le tranchant
        edge = math.hypot(a * 0.9, b + 0.05) - 0.6        # tranchant courbe
        return max(fan, edge, 0.02 - b) * s
    d = U(handle, head(1))
    return U(d, head(-1)) if double else d


def mace(u, v, x0, y0, x1, y1, s=1.0):
    """Masse d'armes : manche puis boule a pointes en (x1, y1)."""
    d = U(seg(u, v, x0, y0, x1, y1, 0.05 * s), circle(u, v, x1, y1, 0.2 * s))
    for k in range(8):
        a = k * math.pi / 4
        d = U(d, poly(u, v, [(x1 + math.cos(a + 0.35) * 0.17 * s, y1 + math.sin(a + 0.35) * 0.17 * s),
                             (x1 + math.cos(a) * 0.34 * s, y1 + math.sin(a) * 0.34 * s),
                             (x1 + math.cos(a - 0.35) * 0.17 * s, y1 + math.sin(a - 0.35) * 0.17 * s)]))
    return d


def shield(u, v, cx, cy, s=1.0):
    """Ecu (bouclier en blason) centre en (cx, cy)."""
    x, y = (u - cx) / s, (v - cy) / s
    top = poly(x, y, [(-0.55, -0.6), (0.55, -0.6), (0.55, 0.05), (-0.55, 0.05)])
    bottom = inter(inter(circle(x, y, 0.55, 0.0, 1.1), circle(x, y, -0.55, 0.0, 1.1)), -y)
    return U(top, bottom) * s


def spear(u, v, x0, y0, x1, y1, w=0.045):
    dx, dy = x1 - x0, y1 - y0
    n = math.hypot(dx, dy) or 1; dx, dy = dx / n, dy / n
    px, py = -dy, dx
    head = poly(u, v, [(x1, y1), (x1 - dx * 0.22 + px * 0.11, y1 - dy * 0.22 + py * 0.11), (x1 - dx * 0.36, y1 - dy * 0.36),
                       (x1 - dx * 0.22 - px * 0.11, y1 - dy * 0.22 - py * 0.11)])
    return U(seg(u, v, x0, y0, x1 - dx * 0.3, y1 - dy * 0.3, w), head)


def bow(u, v, cx, cy, r=0.75, a=0.0, w=0.06):
    """Arc bande : branche en arc de cercle (ouverture vers +x avant rotation) et corde."""
    x, y = _rot(u - cx, v - cy, -a)
    limb = arc(x, y, -r * 0.35, 0, r, w, -1.15, 1.15)
    ex, ey = -r * 0.35 + r * math.cos(1.15), r * math.sin(1.15)
    string = seg(x, y, ex, -ey, ex, ey, w * 0.35)
    return U(limb, string)


def crown(u, v, cx, cy, s=1.0):
    x, y = (u - cx) / s, (v - cy) / s
    d = poly(x, y, [(-0.6, 0.3), (-0.6, -0.25), (-0.3, 0.02), (0, -0.4), (0.3, 0.02), (0.6, -0.25), (0.6, 0.3)])
    return U(d, circle(x, y, 0, -0.46, 0.08), circle(x, y, -0.6, -0.31, 0.07), circle(x, y, 0.6, -0.31, 0.07)) * s


def coin(u, v, cx, cy, r):
    return U(ring(u, v, cx, cy, r, r * 0.22), seg(u, v, cx, cy - r * 0.45, cx, cy + r * 0.45, r * 0.18))


def star(u, v, cx, cy, r, n=5, inner=0.45, a0=-math.pi / 2):
    pts = []
    for k in range(n * 2):
        rr = r if k % 2 == 0 else r * inner
        a = a0 + k * math.pi / n
        pts.append((cx + math.cos(a) * rr, cy + math.sin(a) * rr))
    return poly(u, v, pts)


def drop(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    return smin(circle(x, y, 0, 0.2, 0.42), poly(x, y, [(-0.3, 0.0), (0.3, 0.0), (0, -0.75)]), 0.12) * s


def rays(u, v, cx, cy, r0, r1, n, w=0.035, a0=0.0):
    return min(seg(u, v, cx + math.cos(a0 + k * 2 * math.pi / n) * r0, cy + math.sin(a0 + k * 2 * math.pi / n) * r0,
                   cx + math.cos(a0 + k * 2 * math.pi / n) * r1, cy + math.sin(a0 + k * 2 * math.pi / n) * r1, w) for k in range(n))


def crescent(u, v, cx, cy, r, off, a=0.0):
    return sub(circle(u, v, cx, cy, r), circle(u, v, cx + math.cos(a) * off, cy + math.sin(a) * off, r * 0.9))


def eye(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    almond = inter(circle(x, y, 0, 0.55, 0.85), circle(x, y, 0, -0.55, 0.85))
    return U(sub(outline(almond, 0.06), circle(x, y, 0, 0, 0.0)), circle(x, y, 0, 0, 0.2)) * s


def hand(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    palm = smin(circle(x, y, 0, 0.25, 0.32), poly(x, y, [(-0.3, 0.0), (0.3, 0.0), (0.3, 0.5), (-0.3, 0.5)]), 0.1)
    fingers = U(seg(x, y, -0.22, -0.05, -0.25, -0.5, 0.08), seg(x, y, -0.07, -0.08, -0.08, -0.65, 0.08),
                seg(x, y, 0.08, -0.08, 0.1, -0.62, 0.08), seg(x, y, 0.22, -0.02, 0.27, -0.45, 0.075),
                seg(x, y, -0.3, 0.3, -0.55, 0.0, 0.08))
    return U(palm, fingers) * s


def fist(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    knuckles = U(*[circle(x, y, -0.3 + k * 0.2, -0.25, 0.13) for k in range(4)])
    body = poly(x, y, [(-0.42, -0.25), (0.42, -0.25), (0.38, 0.3), (-0.38, 0.3)])
    return U(smin(knuckles, body, 0.08), seg(x, y, -0.42, 0.05, -0.15, 0.1, 0.09), poly(x, y, [(-0.25, 0.3), (0.25, 0.3), (0.2, 0.7), (-0.2, 0.7)])) * s


def helmet(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    dome = U(inter(circle(x, y, 0, 0.1, 0.62), y - 0.45), poly(x, y, [(-0.62, 0.1), (0.62, 0.1), (0.5, 0.62), (-0.5, 0.62)]))
    slit = U(seg(x, y, -0.4, 0.08, 0.4, 0.08, 0.05), seg(x, y, 0, 0.08, 0, 0.45, 0.05))
    return sub(dome, slit) * s


def scythe(u, v, cx, cy, s):
    """Faux : manche en biais, lame en croissant qui part du haut du manche vers la gauche."""
    x, y = (u - cx) / s, (v - cy) / s
    shaft = seg(x, y, -0.35, 0.9, 0.3, -0.75, 0.055)
    outer = circle(x, y, -0.05, -0.05, 0.78)
    inner = circle(x, y, -0.12, 0.12, 0.72)
    blade = max(outer, -inner, y + 0.15, x - 0.32)
    return U(shaft, blade) * s


def anvil(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    top = poly(x, y, [(-0.75, -0.25), (0.55, -0.25), (0.55, 0.0), (-0.35, 0.0)])
    waist = poly(x, y, [(-0.2, 0.0), (0.35, 0.0), (0.25, 0.3), (-0.12, 0.3)])
    base = poly(x, y, [(-0.4, 0.3), (0.5, 0.3), (0.55, 0.5), (-0.45, 0.5)])
    return U(top, waist, base) * s


def hammer(u, v, x0, y0, x1, y1, s=1.0):
    dx, dy = x1 - x0, y1 - y0
    n = math.hypot(dx, dy) or 1; dx, dy = dx / n, dy / n
    px, py = -dy, dx
    head = poly(u, v, [(x1 + px * 0.3 * s - dx * 0.12 * s, y1 + py * 0.3 * s - dy * 0.12 * s), (x1 + px * 0.3 * s + dx * 0.12 * s, y1 + py * 0.3 * s + dy * 0.12 * s),
                       (x1 - px * 0.3 * s + dx * 0.12 * s, y1 - py * 0.3 * s + dy * 0.12 * s), (x1 - px * 0.3 * s - dx * 0.12 * s, y1 - py * 0.3 * s - dy * 0.12 * s)])
    return U(seg(u, v, x0, y0, x1, y1, 0.05 * s), head)


def note(u, v, cx, cy, s, double=False):
    x, y = (u - cx) / s, (v - cy) / s
    d = U(_oval(x, y, -0.15, 0.45, 0.22, 0.16), seg(x, y, 0.05, 0.42, 0.05, -0.5, 0.05), poly(x, y, [(0.05, -0.55), (0.4, -0.3), (0.4, -0.15), (0.05, -0.38)]))
    if double:
        d = U(_oval(x, y, -0.15, 0.45, 0.22, 0.16), _oval(x, y, 0.55, 0.3, 0.22, 0.16), seg(x, y, 0.05, 0.42, 0.05, -0.55, 0.05),
              seg(x, y, 0.75, 0.27, 0.75, -0.7, 0.05), poly(x, y, [(0.05, -0.55), (0.75, -0.7), (0.75, -0.55), (0.05, -0.4)]))
    return d * s


def lyre(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    arms = U(arc(x, y, -0.55, -0.1, 0.45, 0.06, -1.4, 1.2), arc(x, y, 0.55, -0.1, 0.45, 0.06, 1.94, 4.54))
    base = seg(x, y, -0.35, 0.55, 0.35, 0.55, 0.07)
    bar = seg(x, y, -0.55, -0.55, 0.55, -0.55, 0.05)
    strings = U(*[seg(x, y, k * 0.15, -0.55, k * 0.15, 0.55, 0.018) for k in (-1, 0, 1)])
    return U(arms, base, bar, strings) * s


def paw(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    pad = smin(_oval(x, y, 0, 0.25, 0.38, 0.3), circle(x, y, 0, 0.05, 0.2), 0.1)
    toes = U(_oval(x, y, -0.45, -0.2, 0.13, 0.17), _oval(x, y, -0.17, -0.45, 0.13, 0.17), _oval(x, y, 0.17, -0.45, 0.13, 0.17), _oval(x, y, 0.45, -0.2, 0.13, 0.17))
    return U(pad, toes) * s


def bird(u, v, cx, cy, s):
    """Rapace ailes ouvertes vu de face."""
    x, y = (u - cx) / s, (v - cy) / s
    body = _oval(x, y, 0, 0.1, 0.14, 0.35)
    head = circle(x, y, 0, -0.32, 0.13)
    wings = U(poly(x, y, [(-0.1, -0.05), (-0.95, -0.35), (-0.8, 0.0), (-0.55, 0.05), (-0.1, 0.2)]),
              poly(x, y, [(0.1, -0.05), (0.95, -0.35), (0.8, 0.0), (0.55, 0.05), (0.1, 0.2)]))
    tail = poly(x, y, [(-0.12, 0.4), (0.12, 0.4), (0.2, 0.7), (-0.2, 0.7)])
    return U(body, head, wings, tail) * s


def net(u, v, cx, cy, r):
    d = ring(u, v, cx, cy, r, 0.04)
    for k in (-2, -1, 0, 1, 2):
        o = k * r * 0.38
        d = U(d, inter(seg(u, v, cx + o, cy - r, cx + o, cy + r, 0.025), circle(u, v, cx, cy, r)),
              inter(seg(u, v, cx - r, cy + o, cx + r, cy + o, 0.025), circle(u, v, cx, cy, r)))
    return d


def hourglass(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    glass = U(poly(x, y, [(-0.4, -0.6), (0.4, -0.6), (0.05, 0.0), (-0.05, 0.0)]), poly(x, y, [(-0.05, 0.0), (0.05, 0.0), (0.4, 0.6), (-0.4, 0.6)]))
    return U(outline(glass, 0.05), seg(x, y, -0.5, -0.65, 0.5, -0.65, 0.06), seg(x, y, -0.5, 0.65, 0.5, 0.65, 0.06),
             poly(x, y, [(-0.25, 0.6), (0.25, 0.6), (0, 0.3)])) * s


def book(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    left = poly(x, y, [(-0.75, -0.4), (-0.05, -0.3), (-0.05, 0.5), (-0.75, 0.4)])
    right = poly(x, y, [(0.05, -0.3), (0.75, -0.4), (0.75, 0.4), (0.05, 0.5)])
    lines = U(*[seg(x, y, -0.6, -0.2 + k * 0.17, -0.2, -0.15 + k * 0.17, 0.02) for k in range(4)],
              *[seg(x, y, 0.2, -0.15 + k * 0.17, 0.6, -0.2 + k * 0.17, 0.02) for k in range(4)])
    return sub(U(left, right), lines) * s


def banner(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    pole = U(seg(x, y, -0.5, -0.85, -0.5, 0.9, 0.05), circle(x, y, -0.5, -0.9, 0.08))
    flag = poly(x, y, [(-0.45, -0.75), (0.6, -0.75), (0.45, -0.4), (0.6, -0.05), (-0.45, -0.05)])
    return U(pole, flag) * s


def cross(u, v, cx, cy, s, w=0.12):
    return U(seg(u, v, cx, cy - s, cx, cy + s, w), seg(u, v, cx - s * 0.65, cy - s * 0.3, cx + s * 0.65, cy - s * 0.3, w))


def spikes(u, v, x0, x1, base, h, n):
    d = 9.0
    for k in range(n):
        t = (k + 0.5) / n
        x = x0 + (x1 - x0) * t
        hh = h * (0.6 + 0.4 * math.sin(k * 2.1) ** 2)
        w = (x1 - x0) / n * 0.45
        d = U(d, poly(u, v, [(x - w, base), (x + w, base), (x + w * 0.1, base - hh)]))
    return d


# ============================================================ Guerrier
def e_taille_croisee(u, v):
    return U(sword(u, v, -0.45, 0.45, 0.62, -0.62, 0.075), sword(u, v, 0.45, 0.45, -0.62, -0.62, 0.075),
             arc(u, v, 0, 0.1, 0.9, 0.035, -2.6, -0.55))


def e_mur_boucliers(u, v):
    return U(shield(u, v, -0.5, 0.05, 0.55), shield(u, v, 0.5, 0.05, 0.55), shield(u, v, 0, -0.05, 0.68))


def e_coup_de_tete(u, v):
    return U(helmet(u, v, -0.25, 0.1, 0.85), star(u, v, 0.62, -0.45, 0.22, 4, 0.35), star(u, v, 0.72, 0.1, 0.14, 4, 0.35),
             seg(u, v, 0.35, -0.15, 0.5, -0.25, 0.035))


def e_interposition(u, v):
    return U(_figure(u, v, 0.48, 0.15, 0.9), shield(u, v, -0.25, 0.0, 0.75), arc(u, v, -0.25, 0.0, 0.85, 0.035, 2.4, 3.9))


def e_sceau_templier(u, v):
    return U(sword(u, v, 0, -0.35, 0, 0.6, 0.085), ring(u, v, 0, 0.45, 0.72, 0.045), rays(u, v, 0, -0.35, 0.35, 0.65, 6, 0.03, -math.pi / 2 + 0.5))


def e_saccage(u, v):
    return U(axe(u, v, -0.55, 0.75, 0.25, -0.5, 1.0), *[seg(u, v, 0.25 + k * 0.2, 0.1 + k * 0.08, 0.5 + k * 0.2, 0.75, 0.04) for k in range(3)])


def e_lame_foudroyante(u, v):
    return U(sword(u, v, -0.5, 0.5, 0.45, -0.55, 0.075), _bolt(u, v, 0.65, -0.85, 0.15, 0.85, 0.045, 3, 0.15))


def e_imposition_mains(u, v):
    return U(hand(u, v, -0.05, 0.2, 0.95), cross(u, v, 0.55, -0.55, 0.3, 0.07))


def e_defi_arene(u, v):
    return U(helmet(u, v, 0, 0.15, 0.95), poly(u, v, [(-0.08, -0.5), (0.08, -0.5), (0.18, -0.95), (-0.18, -0.95)]),
             rays(u, v, 0, 0.1, 0.78, 0.95, 8, 0.03))


def e_banniere(u, v):
    return U(banner(u, v, 0.05, 0.0, 1.0), star(u, v, 0.12, -0.42, 0.17, 5, 0.45))


def e_peau_airain(u, v):
    plate = poly(u, v, [(-0.6, -0.65), (0.6, -0.65), (0.5, 0.25), (0, 0.75), (-0.5, 0.25)])
    rivets = U(*[circle(u, v, x, y, 0.06) for x, y in ((-0.42, -0.5), (0.42, -0.5), (-0.36, 0.12), (0.36, 0.12))])
    return U(sub(plate, U(seg(u, v, 0, -0.6, 0, 0.6, 0.03), rivets)), arc(u, v, 0, 0, 0.92, 0.04, -2.6, -0.5))


def e_jugement_croise(u, v):
    return U(sword(u, v, 0, -0.8, 0, 0.4, 0.09), seg(u, v, -0.85, 0.65, 0.85, 0.65, 0.05), rays(u, v, 0, 0.55, 0.3, 0.6, 5, 0.035, math.pi + 0.3))


def e_decapitation(u, v):
    return U(axe(u, v, -0.7, 0.75, 0.15, -0.6, 1.1), _skull(u, v, 0.48, 0.42, 0.62))


def e_colere_titan(u, v):
    return U(fist(u, v, -0.35, -0.35, 0.8), spikes(u, v, -0.95, 0.95, 0.8, 0.55, 6), seg(u, v, -0.95, 0.82, 0.95, 0.82, 0.04))


def e_moisson_fleau(u, v):
    return U(scythe(u, v, -0.15, 0.05, 1.0), _skull(u, v, 0.45, 0.45, 0.48))


def e_epopee(u, v):
    laurel = U(*[_leaf(u, v, -0.55 + math.cos(a) * 0.05, math.sin(a) * 0.6, a + 0.6, 0.16) for a in (-1.0, -0.4, 0.2, 0.8)],
               *[_leaf(u, v, 0.55 - math.cos(a) * 0.05, math.sin(a) * 0.6, -a - 0.6, 0.16) for a in (-1.0, -0.4, 0.2, 0.8)])
    return U(laurel, sword(u, v, 0, 0.55, 0, -0.75, 0.065))


def e_garde_parfaite(u, v):
    return U(ring(u, v, 0, 0, 0.82, 0.05), shield(u, v, 0, 0.05, 0.6), sword(u, v, -0.6, 0.6, 0.7, -0.7, 0.05))


def e_cataclysme(u, v):
    ground = poly(u, v, [(-0.95, 0.35), (0.95, 0.35), (0.95, 0.95), (-0.95, 0.95)])
    cracks = U(seg(u, v, 0, 0.35, -0.2, 0.95, 0.06), seg(u, v, -0.55, 0.35, -0.65, 0.95, 0.05), seg(u, v, 0.55, 0.35, 0.5, 0.95, 0.05))
    erupt = U(poly(u, v, [(-0.18, 0.35), (0.18, 0.35), (0.05, -0.75)]), poly(u, v, [(-0.62, 0.35), (-0.45, 0.35), (-0.6, -0.25)]),
              poly(u, v, [(0.45, 0.35), (0.62, 0.35), (0.62, -0.3)]), circle(u, v, -0.3, -0.55, 0.08), circle(u, v, 0.32, -0.7, 0.06))
    return U(sub(ground, cracks), erupt)


# ============================================================ Assassin
def dagger(u, v, x0, y0, x1, y1, w=0.065):
    """Dague : lame courte, garde etroite."""
    return sword(u, v, x0, y0, x1, y1, w)


def footprint(u, v, cx, cy, s, a=0.0):
    x, y = _rot(u - cx, v - cy, -a)
    x, y = x / s, y / s
    return U(_oval(x, y, 0, -0.18, 0.2, 0.32), _oval(x, y, 0, 0.35, 0.15, 0.17)) * s


def e_larcin(u, v):
    return U(hand(u, v, -0.25, 0.25, 0.8), coin(u, v, 0.5, -0.5, 0.26), arc(u, v, 0.5, -0.5, 0.42, 0.03, 1.8, 3.2))


def e_pas_rodeur(u, v):
    return U(footprint(u, v, -0.5, 0.45, 0.9, -0.5), footprint(u, v, 0.05, -0.05, 0.9, -0.5),
             outline(footprint(u, v, 0.6, -0.55, 0.9, -0.5), 0.035))


def e_reperage(u, v):
    return U(eye(u, v, 0, 0, 0.85), seg(u, v, 0, -0.95, 0, -0.62, 0.035), seg(u, v, 0, 0.62, 0, 0.95, 0.035),
             seg(u, v, -0.95, 0, -0.78, 0, 0.035), seg(u, v, 0.78, 0, 0.95, 0, 0.035))


def e_chausse_trappes(u, v):
    return U(star(u, v, -0.45, 0.4, 0.36, 4, 0.28, 0.3), star(u, v, 0.45, 0.35, 0.32, 4, 0.28, 0.0), star(u, v, 0.0, -0.4, 0.4, 4, 0.28, 0.6))


def e_pas_ombre(u, v):
    return U(_figure(u, v, 0.3, 0.1, 0.85), outline(_figure(u, v, -0.35, 0.1, 0.85), 0.03), crescent(u, v, -0.55, -0.6, 0.25, 0.12, 0.6))


def e_filet(u, v):
    return U(net(u, v, 0, 0.05, 0.72), circle(u, v, -0.6, 0.6, 0.1), circle(u, v, 0.6, 0.6, 0.1), circle(u, v, -0.6, -0.5, 0.1), circle(u, v, 0.6, -0.5, 0.1))


def e_shuriken(u, v):
    return U(sub(star(u, v, -0.1, 0.1, 0.62, 4, 0.3, 0.4), circle(u, v, -0.1, 0.1, 0.11)),
             *[seg(u, v, 0.45, -0.25 + k * 0.22, 0.9, -0.45 + k * 0.22, 0.03) for k in range(3)])


def e_point_faible(u, v):
    return U(ring(u, v, 0.15, -0.1, 0.62, 0.04), ring(u, v, 0.15, -0.1, 0.35, 0.04), circle(u, v, 0.15, -0.1, 0.1),
             dagger(u, v, -0.75, 0.75, -0.05, 0.05, 0.06))


def e_lame_noire(u, v):
    return U(dagger(u, v, -0.5, -0.4, 0.45, 0.35, 0.09), drop(u, v, 0.15, 0.62, 0.22), drop(u, v, -0.2, 0.35, 0.16), drop(u, v, 0.5, 0.75, 0.14))


def e_royaume_ombre(u, v):
    dome = sub(inter(circle(u, v, 0, 0.55, 0.85), v - 0.55), circle(u, v, 0, 0.55, 0.72))
    return U(dome, seg(u, v, -0.95, 0.6, 0.95, 0.6, 0.05), _figure(u, v, 0, 0.25, 0.6), star(u, v, 0.55, -0.75, 0.12, 4, 0.35))


def e_faux_faucheur(u, v):
    blade = poly(u, v, [(0.5, -0.7), (0.1, -0.82), (-0.35, -0.7), (-0.8, -0.22), (-0.3, -0.48), (0.1, -0.56), (0.48, -0.5)])
    shaft = seg(u, v, 0.55, -0.62, -0.45, 0.9, 0.06)
    return U(blade, shaft, circle(u, v, -0.47, 0.93, 0.07), seg(u, v, 0.05, 0.25, 0.3, 0.38, 0.04))


def e_lame_fantome(u, v):
    return U(sword(u, v, 0, 0.55, 0, -0.8, 0.075), outline(sword(u, v, -0.5, 0.65, -0.5, -0.55, 0.06), 0.025),
             outline(sword(u, v, 0.5, 0.65, 0.5, -0.55, 0.06), 0.025))


def e_contagion(u, v):
    flask = U(circle(u, v, 0, 0.25, 0.45), poly(u, v, [(-0.12, -0.55), (0.12, -0.55), (0.12, -0.1), (-0.12, -0.1)]),
              seg(u, v, -0.2, -0.6, 0.2, -0.6, 0.05))
    bubbles = U(circle(u, v, -0.12, 0.25, 0.09), circle(u, v, 0.15, 0.4, 0.07), circle(u, v, 0.08, 0.1, 0.05))
    return U(sub(flask, bubbles), drop(u, v, -0.68, 0.35, 0.18), drop(u, v, 0.7, 0.5, 0.15), circle(u, v, 0.55, -0.6, 0.07), circle(u, v, -0.5, -0.55, 0.05))


def e_hantise(u, v):
    body = U(circle(u, v, 0, -0.2, 0.45), poly(u, v, [(-0.45, -0.2), (0.45, -0.2), (0.5, 0.75), (0.25, 0.55), (0.0, 0.8), (-0.25, 0.55), (-0.5, 0.75)]))
    return sub(body, U(_oval(u, v, -0.17, -0.25, 0.08, 0.13), _oval(u, v, 0.17, -0.25, 0.08, 0.13), _oval(u, v, 0, 0.12, 0.1, 0.08)))


def e_venin_royal(u, v):
    return U(crown(u, v, 0, -0.5, 0.75), drop(u, v, 0, 0.35, 0.58), circle(u, v, -0.55, 0.55, 0.08), circle(u, v, 0.55, 0.6, 0.06))


def e_nuit_sans_fin(u, v):
    return U(crescent(u, v, -0.1, 0.05, 0.65, 0.32, -0.6), star(u, v, 0.6, -0.55, 0.16, 5, 0.45), star(u, v, 0.55, 0.45, 0.11, 5, 0.45),
             star(u, v, 0.78, -0.05, 0.08, 5, 0.45))


def e_execution_ombres(u, v):
    return U(_skull(u, v, 0, 0.05, 0.42), *[dagger(u, v, math.cos(a) * 0.95, math.sin(a) * 0.95, math.cos(a) * 0.5, math.sin(a) * 0.5, 0.05)
                                         for a in (math.pi / 4, 3 * math.pi / 4, 5 * math.pi / 4, 7 * math.pi / 4)])


def e_absolution_ombre(u, v):
    return U(outline(_figure(u, v, -0.25, 0.1, 1.0), 0.035), dagger(u, v, 0.75, 0.6, 0.2, -0.35, 0.07))


def e_joug_tyran(u, v):
    return U(*[_link(u, v, math.cos(a) * 0.6, math.sin(a) * 0.6, a + math.pi / 2, 0.16, 0.09, 0.035) for a in [k * math.pi / 4 for k in range(8)]],
             ring(u, v, 0, 0, 0.18, 0.05))


def e_verdict_noir(u, v):
    beam = seg(u, v, -0.7, -0.45, 0.7, -0.45, 0.04)
    pole = U(seg(u, v, 0, -0.75, 0, 0.7, 0.05), seg(u, v, -0.35, 0.72, 0.35, 0.72, 0.06), circle(u, v, 0, -0.8, 0.08))
    pans = U(seg(u, v, -0.7, -0.45, -0.88, 0.05, 0.02), seg(u, v, -0.7, -0.45, -0.52, 0.05, 0.02), arc(u, v, -0.7, -0.05, 0.22, 0.04, 0.3, 2.84),
             seg(u, v, 0.7, -0.45, 0.88, 0.05, 0.02), seg(u, v, 0.7, -0.45, 0.52, 0.05, 0.02), arc(u, v, 0.7, -0.05, 0.22, 0.04, 0.3, 2.84))
    return U(beam, pole, pans)


def e_regne_ombre(u, v):
    back = poly(u, v, [(-0.45, -0.85), (-0.2, -0.65), (0, -0.9), (0.2, -0.65), (0.45, -0.85), (0.4, 0.1), (-0.4, 0.1)])
    seat = poly(u, v, [(-0.55, 0.1), (0.55, 0.1), (0.55, 0.3), (-0.55, 0.3)])
    legs = U(seg(u, v, -0.45, 0.3, -0.45, 0.85, 0.06), seg(u, v, 0.45, 0.3, 0.45, 0.85, 0.06))
    return U(sub(back, circle(u, v, 0, -0.35, 0.12)), seat, legs)


# ============================================================ Archer
def e_tir_perforant(u, v):
    return U(_arrow(u, v, -0.95, 0.0, 0.95, 0.0, 0.045, 0.24),
             sub(ring(u, v, -0.25, 0.0, 0.3, 0.05), seg(u, v, -0.6, 0, 0.1, 0, 0.08)), sub(ring(u, v, 0.4, 0.0, 0.22, 0.05), seg(u, v, 0.1, 0, 0.7, 0, 0.08)))


def e_carreau_assommant(u, v):
    return U(seg(u, v, -0.8, 0.6, 0.35, -0.35, 0.05), circle(u, v, 0.45, -0.45, 0.17),
             poly(u, v, [(-0.8, 0.6), (-0.62, 0.62), (-0.55, 0.78)]), poly(u, v, [(-0.8, 0.6), (-0.82, 0.42), (-0.96, 0.36)]),
             star(u, v, 0.75, -0.1, 0.15, 4, 0.35), star(u, v, 0.15, -0.8, 0.12, 4, 0.35))


def e_repli_sylvestre(u, v):
    return U(_leaf(u, v, 0.15, 0.35, -0.6, 1.0), arc(u, v, 0.1, 0.1, 0.75, 0.05, -2.8, -0.4), poly(u, v, [(-0.8, -0.2), (-0.42, -0.2), (-0.62, 0.1)]))


def e_tir_de_tete(u, v):
    return U(ring(u, v, 0, 0, 0.55, 0.045), circle(u, v, 0, 0, 0.12), seg(u, v, 0, -0.95, 0, -0.32, 0.04), seg(u, v, 0, 0.32, 0, 0.95, 0.04),
             seg(u, v, -0.95, 0, -0.32, 0, 0.04), seg(u, v, 0.32, 0, 0.95, 0, 0.04))


def e_rafale_ranger(u, v):
    return U(*[_arrow(u, v, -0.85, -0.6 + k * 0.3, 0.85, -0.6 + k * 0.3, 0.03, 0.17, False) for k in range(5)])


def e_faucon_chasse(u, v):
    return U(bird(u, v, -0.15, -0.2, 0.85), _arrow(u, v, 0.2, 0.25, 0.75, 0.85, 0.035, 0.18, False))


def e_tir_jugement(u, v):
    return U(_arrow(u, v, -0.9, 0.55, 0.65, -0.35, 0.05, 0.24), rays(u, v, 0.65, -0.35, 0.3, 0.55, 7, 0.03))


def e_fleches_elementaires(u, v):
    return U(_arrow(u, v, -0.7, 0.85, -0.7, -0.6, 0.04, 0.2, False), _arrow(u, v, 0.0, 0.85, 0.0, -0.75, 0.04, 0.2, False),
             _arrow(u, v, 0.7, 0.85, 0.7, -0.6, 0.04, 0.2, False), _flake(u, v, -0.7, -0.85, 0.12, 0.025), circle(u, v, 0.7, -0.85, 0.08))


def e_ordre_tir(u, v):
    return U(bow(u, v, 0, 0.25, 0.65, -math.pi / 2, 0.055), *[_arrow(u, v, x, 0.35, x * 1.6, -0.9, 0.03, 0.15, False) for x in (-0.3, 0.0, 0.3)])


def e_fleche_anciens(u, v):
    head = poly(u, v, [(0.85, -0.85), (0.15, -0.65), (-0.05, -0.35), (0.35, -0.05), (0.65, -0.25)])
    return U(sub(head, U(seg(u, v, 0.5, -0.65, 0.3, -0.35, 0.03), seg(u, v, 0.3, -0.35, 0.45, -0.2, 0.03))),
             seg(u, v, 0.15, -0.2, -0.75, 0.7, 0.06), poly(u, v, [(-0.75, 0.7), (-0.55, 0.72), (-0.5, 0.92)]), poly(u, v, [(-0.75, 0.7), (-0.77, 0.5), (-0.95, 0.45)]))


def e_avatar_arc(u, v):
    return U(bow(u, v, -0.05, 0.05, 0.85, 0.0, 0.07), _arrow(u, v, -0.55, 0.05, 0.9, 0.05, 0.035, 0.2), star(u, v, -0.55, -0.7, 0.18, 5, 0.45))


def e_pluie_celeste(u, v):
    sun = U(circle(u, v, 0, -0.72, 0.2), rays(u, v, 0, -0.72, 0.27, 0.4, 8, 0.025))
    return U(sun, *[_arrow(u, v, x, y - 0.45, x, y, 0.025, 0.13, False) for x, y in ((-0.6, 0.2), (-0.25, 0.55), (0.15, 0.3), (0.55, 0.65), (0.7, 0.05))])


def e_fleche_crepuscule(u, v):
    sunset = inter(circle(u, v, 0, 0.35, 0.55), v - 0.35)
    return U(sunset, seg(u, v, -0.95, 0.42, 0.95, 0.42, 0.035), *[seg(u, v, -0.7, 0.58 + k * 0.13, 0.7, 0.58 + k * 0.13, 0.02) for k in range(2)],
             _arrow(u, v, -0.85, 0.25, 0.85, -0.65, 0.04, 0.22))


def e_tir_impossible(u, v):
    pts = [(-0.85, 0.7), (-0.35, -0.5), (0.1, 0.55), (0.45, -0.35)]
    path = U(*[seg(u, v, a[0], a[1], b[0], b[1], 0.03) for a, b in zip(pts, pts[1:])])
    dots = U(*[circle(u, v, x, y, 0.09) for x, y in pts[1:]])
    return U(path, dots, _arrow(u, v, 0.45, -0.35, 0.9, 0.35, 0.04, 0.2, False))


# ============================================================ Marchand
def e_pot_de_vin(u, v):
    bag = smin(circle(u, v, -0.15, 0.3, 0.52), poly(u, v, [(-0.35, -0.2), (0.05, -0.2), (0.12, -0.45), (-0.42, -0.45)]), 0.1)
    bag = sub(bag, seg(u, v, -0.5, -0.12, 0.2, -0.12, 0.035))
    tie = U(seg(u, v, -0.45, -0.5, -0.65, -0.72, 0.04), seg(u, v, 0.15, -0.5, 0.3, -0.72, 0.04))
    return U(bag, tie, coin(u, v, 0.62, 0.0, 0.2), coin(u, v, 0.72, 0.6, 0.16))


def e_relique(u, v):
    box = poly(u, v, [(-0.6, 0.05), (0.6, 0.05), (0.55, 0.75), (-0.55, 0.75)])
    box = sub(box, U(seg(u, v, -0.6, 0.3, 0.6, 0.3, 0.03), circle(u, v, 0, 0.3, 0.09)))
    lid = poly(u, v, [(-0.6, -0.02), (-0.5, -0.4), (0.62, -0.55), (0.6, -0.1)])
    return U(box, lid, rays(u, v, 0.05, -0.3, 0.55, 0.85, 5, 0.03, -math.pi * 0.85))


def e_caisse_piegee(u, v):
    crate = poly(u, v, [(-0.6, -0.3), (0.6, -0.3), (0.6, 0.8), (-0.6, 0.8)])
    planks = U(outline(crate, 0.05), seg(u, v, -0.6, -0.3, 0.6, 0.8, 0.05), seg(u, v, 0.6, -0.3, -0.6, 0.8, 0.05))
    fuse = arc(u, v, 0.35, -0.3, 0.3, 0.035, -math.pi, -1.4)
    return U(planks, fuse, star(u, v, 0.4, -0.72, 0.2, 6, 0.4))


def e_interets(u, v):
    stacks = 9.0
    for k, n in enumerate((2, 4, 6)):
        x = -0.6 + k * 0.6
        for j in range(n):
            stacks = U(stacks, _oval(u, v, x, 0.8 - j * 0.17, 0.24, 0.07))
    return U(stacks, _arrow(u, v, -0.75, -0.2, 0.55, -0.85, 0.04, 0.2, False))


def e_contrat_noir(u, v):
    page = poly(u, v, [(-0.55, -0.85), (0.55, -0.85), (0.55, 0.55), (-0.55, 0.55)])
    lines = U(*[seg(u, v, -0.4, -0.65 + k * 0.2, 0.4, -0.65 + k * 0.2, 0.025) for k in range(4)])
    seal = U(circle(u, v, 0.2, 0.55, 0.28), seg(u, v, 0.1, 0.8, 0.0, 0.98, 0.05), seg(u, v, 0.3, 0.8, 0.4, 0.98, 0.05))
    return U(sub(page, lines), sub(seal, star(u, v, 0.2, 0.55, 0.15, 5, 0.45)))


def e_pluie_or(u, v):
    cloud = U(circle(u, v, -0.35, -0.55, 0.28), circle(u, v, 0.05, -0.68, 0.33), circle(u, v, 0.45, -0.52, 0.27),
              poly(u, v, [(-0.6, -0.5), (0.7, -0.5), (0.7, -0.3), (-0.6, -0.3)]))
    return U(cloud, *[coin(u, v, x, y, 0.15) for x, y in ((-0.55, 0.05), (0.05, 0.25), (0.6, 0.0), (-0.3, 0.7), (0.35, 0.75))])


def e_appel_guilde(u, v):
    return U(horn(u, v, 0, -0.45, 0.95), *[helmet(u, v, x, 0.55, 0.42) for x in (-0.6, 0.0, 0.6)])


def e_age_or(u, v):
    return U(ring(u, v, 0, 0, 0.42, 0.07), star(u, v, 0, 0, 0.26, 8, 0.5), rays(u, v, 0, 0, 0.6, 0.92, 12, 0.04))


def e_reglement(u, v):
    page = poly(u, v, [(-0.75, -0.85), (0.25, -0.85), (0.25, 0.85), (-0.75, 0.85)])
    names = U(*[seg(u, v, -0.6, -0.6 + k * 0.3, 0.1, -0.6 + k * 0.3, 0.03) for k in range(5)])
    strikes = U(*[seg(u, v, -0.68, -0.52 + k * 0.3, 0.18, -0.68 + k * 0.3, 0.025) for k in range(4)])
    return U(sub(page, U(names, strikes)), sword(u, v, 0.55, 0.45, 0.7, -0.75, 0.07))


def e_forge_monde(u, v):
    return U(anvil(u, v, -0.05, 0.4, 0.95), hammer(u, v, 0.75, 0.1, 0.15, -0.6, 1.0),
             star(u, v, -0.55, -0.35, 0.15, 4, 0.3), star(u, v, -0.2, -0.65, 0.11, 4, 0.3), star(u, v, 0.5, -0.85, 0.09, 4, 0.3))


def e_corne_abondance(u, v):
    return U(horn(u, v, -0.25, 0.25, 1.0), circle(u, v, 0.55, -0.45, 0.17), circle(u, v, 0.72, -0.1, 0.15),
             circle(u, v, 0.32, -0.7, 0.14), _leaf(u, v, 0.75, -0.65, -0.7, 0.45))


def e_taxe_sang(u, v):
    return U(sub(drop(u, v, 0, 0.05, 1.05), coin(u, v, 0, 0.3, 0.32)), coin(u, v, 0, 0.3, 0.2))


def e_creation(u, v):
    globe = circle(u, v, 0, 0.1, 0.72)
    land = U(poly(u, v, [(-0.7, 0.35), (-0.3, -0.25), (-0.05, 0.1), (0.25, -0.35), (0.7, 0.35)]), 0.35 - v)
    return U(ring(u, v, 0, 0.1, 0.72, 0.05), inter(globe, land), star(u, v, 0.55, -0.7, 0.2, 4, 0.3), star(u, v, -0.6, -0.65, 0.12, 4, 0.3))


# ============================================================ Dompteur (invocations de betes)


def e_fauves(u, v):
    bars = U(*[seg(u, v, x, -0.85, x, 0.85, 0.035) for x in (-0.75, -0.4, 0.4, 0.75)], seg(u, v, -0.85, -0.85, 0.85, -0.85, 0.05), seg(u, v, -0.85, 0.85, 0.85, 0.85, 0.05))
    return U(bars, claws(u, v, 0, 0.0, 0.8, 3))


def e_coeur_monde(u, v):
    heart = _heart(u, v, 0, -0.1, 0.75)
    veins = U(seg(u, v, 0, -0.3, 0, 0.35, 0.035), seg(u, v, 0, 0.0, -0.3, -0.25, 0.03), seg(u, v, 0, 0.1, 0.3, -0.15, 0.03))
    roots = U(seg(u, v, 0, 0.45, -0.5, 0.92, 0.045), seg(u, v, 0, 0.45, 0, 0.95, 0.045), seg(u, v, 0, 0.45, 0.5, 0.92, 0.045))
    return U(sub(heart, veins), roots)


# ============================================================ Clerc
def e_priere_matin(u, v):
    sun = U(inter(circle(u, v, 0, 0.45, 0.4), v - 0.45), rays(u, v, 0, 0.45, 0.5, 0.75, 7, 0.035, -math.pi * 0.9))
    hands = U(poly(u, v, [(-0.08, -0.9), (-0.42, -0.15), (-0.3, 0.1), (-0.04, -0.2)]), poly(u, v, [(0.08, -0.9), (0.42, -0.15), (0.3, 0.1), (0.04, -0.2)]))
    return U(inter(sun, 0.42 - v), hands, seg(u, v, -0.9, 0.48, 0.9, 0.48, 0.035))


def e_exorcisme(u, v):
    return U(cross(u, v, 0, -0.05, 0.8, 0.11), sub(_skull(u, v, 0.45, 0.55, 0.42), circle(u, v, 0.45, 0.55, 0.0)),
             rays(u, v, 0, -0.29, 0.22, 0.4, 8, 0.025))


def e_soins_campagne(u, v):
    plus = U(seg(u, v, -0.45, -0.1, 0.45, -0.1, 0.16), seg(u, v, 0, -0.55, 0, 0.35, 0.16))
    band = U(seg(u, v, -0.9, 0.72, 0.9, 0.42, 0.09), circle(u, v, -0.75, 0.7, 0.2))
    return U(sub(ring(u, v, 0, -0.1, 0.72, 0.06), band), plus, sub(band, circle(u, v, -0.75, 0.7, 0.07)))


def e_masse_consacree(u, v):
    return U(mace(u, v, -0.6, 0.75, 0.3, -0.45, 1.0), rays(u, v, 0.3, -0.45, 0.45, 0.7, 8, 0.03))


def e_cercle_garde(u, v):
    return U(ring(u, v, 0, 0, 0.82, 0.07), ring(u, v, 0, 0, 0.62, 0.025), shield(u, v, 0, 0.0, 0.6))


def e_augure_favorable(u, v):
    return U(bird(u, v, 0.1, -0.35, 0.7), arc(u, v, 0, 0.9, 0.95, 0.03, -2.6, -0.55), star(u, v, -0.6, 0.45, 0.14, 4, 0.35),
             star(u, v, 0.65, 0.5, 0.11, 4, 0.35), _leaf(u, v, 0.0, 0.55, 1.2, 0.35))


def e_mysteres(u, v):
    tri = poly(u, v, [(0, -0.85), (0.85, 0.65), (-0.85, 0.65)])
    return U(sub(tri, poly(u, v, [(0, -0.6), (0.62, 0.52), (-0.62, 0.52)])), eye(u, v, 0, 0.15, 0.42))


def e_sacrifice(u, v):
    return U(_heart(u, v, 0, 0.1, 0.8), seg(u, v, -0.85, -0.75, 0.3, 0.35, 0.05), poly(u, v, [(0.25, 0.3), (0.45, 0.5), (0.4, 0.25)]),
             drop(u, v, 0.15, 0.82, 0.22))


def e_concile_sacre(u, v):
    return U(*[sub(circle(u, v, -0.72 + k * 0.36, 0.55, 0.15), star(u, v, -0.72 + k * 0.36, 0.55, 0.08, 5, 0.45)) for k in range(5)],
             cross(u, v, 0, -0.35, 0.55, 0.1), seg(u, v, -0.9, 0.25, 0.9, 0.25, 0.03))


def e_foi_eternelle(u, v):
    candle = poly(u, v, [(-0.18, -0.1), (0.18, -0.1), (0.18, 0.75), (-0.18, 0.75)])
    return U(candle, _flame(u, v, 0, -0.45, 0.28, 0.38), seg(u, v, -0.5, 0.82, 0.5, 0.82, 0.06), ring(u, v, 0, -0.45, 0.48, 0.03))


def e_jugement_divin(u, v):
    beam = poly(u, v, [(-0.08, -0.95), (0.08, -0.95), (0.05, -0.35), (-0.05, -0.35)])
    arms = seg(u, v, -0.7, -0.3, 0.7, -0.3, 0.045)
    pans = U(sub(circle(u, v, -0.6, 0.12, 0.28), v - 0.12), sub(circle(u, v, 0.6, 0.12, 0.28), v - 0.12),
             seg(u, v, -0.7, -0.3, -0.85, 0.12, 0.02), seg(u, v, -0.5, -0.3, -0.35, 0.12, 0.02), seg(u, v, 0.7, -0.3, 0.85, 0.12, 0.02), seg(u, v, 0.5, -0.3, 0.35, 0.12, 0.02))
    return U(beam, arms, pans, seg(u, v, 0, -0.3, 0, 0.75, 0.05), seg(u, v, -0.35, 0.78, 0.35, 0.78, 0.06))


def e_aube_eternelle(u, v):
    return U(circle(u, v, 0, 0, 0.36), rays(u, v, 0, 0, 0.48, 0.95, 16, 0.035), ring(u, v, 0, 0, 0.6, 0.025))


# ============================================================ Barde
def e_refrain(u, v):
    return U(note(u, v, -0.35, 0.0, 0.8), note(u, v, 0.45, -0.25, 0.6), seg(u, v, -0.9, 0.8, 0.9, 0.8, 0.03), seg(u, v, -0.9, 0.62, 0.9, 0.62, 0.03))


def e_recit_heroique(u, v):
    return U(book(u, v, 0, 0.35, 0.95), sword(u, v, 0, -0.1, 0, -0.95, 0.07))


def e_saga_guerre(u, v):
    hull = poly(u, v, [(-0.9, 0.3), (0.9, 0.3), (0.6, 0.7), (-0.6, 0.7)])
    return U(hull, seg(u, v, 0, 0.3, 0, -0.85, 0.05), poly(u, v, [(0.05, -0.75), (0.65, -0.55), (0.65, 0.05), (0.05, 0.15)]),
             *[circle(u, v, -0.5 + k * 0.33, 0.5, 0.08) for k in range(4)], seg(u, v, -0.9, 0.3, -1.0, -0.05, 0.05))


def e_accelerando(u, v):
    return U(*[_oval(u, v, -0.7 + k * 0.42, 0.45 - k * 0.12 - (0.05 if k % 2 else 0), 0.14 - k * 0.012, 0.1) for k in range(4)],
             *[seg(u, v, -0.58 + k * 0.42, 0.42 - k * 0.12, -0.58 + k * 0.42, -0.3 - k * 0.1, 0.03) for k in range(4)],
             _arrow(u, v, -0.8, -0.75, 0.9, -0.75, 0.035, 0.18, False))


def e_note_brisante(u, v):
    n = note(u, v, 0, 0, 1.2)
    crack = U(seg(u, v, -0.4, -0.9, 0.1, -0.1, 0.05), seg(u, v, 0.1, -0.1, -0.15, 0.25, 0.05), seg(u, v, -0.15, 0.25, 0.3, 0.95, 0.05))
    return U(sub(n, crack), rays(u, v, 0, 0, 0.85, 0.98, 10, 0.03))


def e_ballet_lames(u, v):
    swirl = U(*[arc(u, v, 0, 0, 0.62, 0.035, a, a + 1.4) for a in (-math.pi, -math.pi / 3, math.pi / 3)])
    blades = U(*[_blade(u, v, math.cos(a) * 0.62, math.sin(a) * 0.62, math.cos(a) * 0.62 - math.sin(a) * 0.4, math.sin(a) * 0.62 + math.cos(a) * 0.4, 0.06)
                 for a in (-math.pi + 1.4, -math.pi / 3 + 1.4, math.pi / 3 + 1.4)])
    return U(swirl, blades, _figure(u, v, 0, 0.1, 0.6))


def e_chant_heros(u, v):
    return U(lyre(u, v, 0, 0.25, 0.85), star(u, v, 0, -0.72, 0.2, 5, 0.45), _leaf(u, v, -0.62, 0.3, -0.4, 0.3), _leaf(u, v, 0.62, 0.3, 0.4, 0.3))


def e_complainte(u, v):
    return U(note(u, v, -0.3, 0.15, 0.9), _skull(u, v, 0.45, -0.35, 0.45), drop(u, v, 0.45, 0.55, 0.22))


def e_renommee(u, v):
    return U(horn(u, v, -0.1, 0.05, 1.05), star(u, v, 0.55, -0.6, 0.2, 5, 0.45), star(u, v, -0.55, -0.55, 0.13, 5, 0.45), star(u, v, 0.75, 0.55, 0.12, 5, 0.45))


def e_chant_couronnes(u, v):
    return U(crown(u, v, 0, -0.35, 0.9), note(u, v, -0.4, 0.5, 0.55), note(u, v, 0.45, 0.45, 0.55))


def e_hymne_vivant(u, v):
    return U(note(u, v, 0, 0, 0.75), *[ring(u, v, 0, 0, r, 0.025) for r in (0.62, 0.8, 0.97)])


# ============================================================ Mage : classes Legendaires (2026-12-15)
def e_verbe_tonnant(u, v):
    return U(book(u, v, 0, 0.55, 0.95), _bolt(u, v, 0.0, 0.15, 0.15, -1.0, 0.08, 3, 0.16),
             seg(u, v, -0.25, 0.1, -0.6, -0.35, 0.04), seg(u, v, 0.25, 0.1, 0.65, -0.3, 0.04))


def e_decret_absolu(u, v):
    scroll = sub(poly(u, v, [(-0.85, -0.8), (0.25, -0.8), (0.25, 0.8), (-0.85, 0.8)]),
                 U(*[seg(u, v, -0.68, -0.55 + k * 0.22, 0.08, -0.55 + k * 0.22, 0.035) for k in range(6)]))
    hg = hourglass(u, v, 0.55, 0.1, 0.75)
    return U(sub(scroll, circle(u, v, 0.55, 0.1, 0.42)), hg)


def e_jugement_celeste(u, v):
    beam = sub(poly(u, v, [(-0.14, -1.05), (0.14, -1.05), (0.3, 0.55), (-0.3, 0.55)]), seg(u, v, 0, -0.9, 0, 0.45, 0.045))
    burst = rays(u, v, 0, 0.6, 0.42, 0.75, 10, 0.045)
    return U(beam, burst, sub(_oval(u, v, 0, 0.72, 0.85, 0.16), _oval(u, v, 0, 0.72, 0.6, 0.08)))


def e_oeil_divin(u, v):
    return U(eye(u, v, 0, 0.05, 0.75), rays(u, v, 0, 0.05, 0.78, 1.0, 12, 0.04), poly(u, v, [(-0.2, -0.85), (0.2, -0.85), (0, -1.05)]))


def e_fin_commencement(u, v):
    alpha = U(seg(u, v, -0.42, -0.45, -0.72, 0.45, 0.08), seg(u, v, -0.42, -0.45, -0.12, 0.45, 0.08), seg(u, v, -0.6, 0.12, -0.24, 0.12, 0.06))
    omega = U(arc(u, v, 0.42, -0.05, 0.33, 0.08, -math.pi * 1.2, math.pi * 0.2), seg(u, v, 0.08, 0.42, 0.27, 0.42, 0.07),
              seg(u, v, 0.57, 0.42, 0.76, 0.42, 0.07))
    return U(alpha, omega, arc(u, v, 0, 0, 0.95, 0.04, -math.pi + 0.5, -0.5), arc(u, v, 0, 0, 0.95, 0.04, 0.5, math.pi - 0.5))


def e_supercellule(u, v):
    top = poly(u, v, [(-0.98, -0.62), (0.98, -0.62), (0.5, -0.32), (-0.5, -0.32)])
    body = U(circle(u, v, -0.38, -0.15, 0.3), circle(u, v, 0.05, -0.32, 0.36), circle(u, v, 0.42, -0.12, 0.28),
             poly(u, v, [(-0.6, -0.1), (0.62, -0.1), (0.55, 0.08), (-0.55, 0.08)]))
    return U(top, body, _bolt(u, v, -0.25, 0.0, -0.45, 1.0, 0.065, 2, 0.12), _bolt(u, v, 0.25, 0.0, 0.5, 0.9, 0.055, 2, 0.12))


def e_murmure(u, v):
    head = U(circle(u, v, -0.45, -0.15, 0.35), poly(u, v, [(-0.8, 0.1), (-0.1, 0.1), (-0.2, 0.7), (-0.7, 0.7)]))
    hand_ = poly(u, v, [(-0.15, -0.2), (0.02, -0.35), (0.05, 0.05), (-0.12, 0.15)])
    waves = U(*[arc(u, v, 0.05, -0.1, r, 0.035, -0.7, 0.7) for r in (0.35, 0.58, 0.82)])
    return U(sub(head, circle(u, v, -0.35, -0.2, 0.07)), hand_, waves)


def e_chant_eternel(u, v):
    staff = U(*[arc(u, v, 0, 0, r, 0.025, -math.pi, math.pi) for r in (0.7, 0.8, 0.9)])
    return U(staff, note(u, v, -0.05, 0.05, 0.8), star(u, v, 0, -0.42, 0.12, 4, 0.4))


def e_echo_eternite(u, v):
    bell = U(poly(u, v, [(-0.28, -0.6), (0.28, -0.6), (0.4, 0.1), (0.55, 0.35), (-0.55, 0.35), (-0.4, 0.1)]),
             circle(u, v, 0, -0.62, 0.15), circle(u, v, 0, 0.47, 0.12))
    waves = U(*[arc(u, v, 0, -0.1, r, 0.035, a, a + 1.0) for r in (0.72, 0.92) for a in (-0.5, math.pi - 0.5)])
    return U(bell, waves, ring(u, v, 0, -0.75, 0.0, 0.0) + 1)


# Gravures facultatives (rune_icons.DETAILS) : embleme -> distance signee des traits creuses dans l'embleme.


# ============================================================ v2 (2026-12-15) : formes plus lisibles
def _bez(p0, p1, p2, t):
    return ((1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0], (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1])


def claws(u, v, cx, cy, s, n=3):
    """Griffures (v2) : n entailles effilees en diagonale (larges au centre, pointues aux bouts)."""
    d = 9.0
    for k in range(n):
        o = (k - (n - 1) / 2) * 0.36 * s
        a, b, c = (cx + o - 0.35 * s, cy - 0.75 * s), (cx + o + 0.05 * s, cy - 0.05 * s), (cx + o + 0.3 * s, cy + 0.75 * s)
        for (p, q, r0, r1) in ((a, b, 0.01, 0.075), (b, c, 0.075, 0.01)):
            d = U(d, _tendril(u, v, [p, ((p[0] + q[0]) / 2 + 0.03 * s, (p[1] + q[1]) / 2), q], r0 * s, r1 * s, 6))
    return d


def horse_profile(u, v, cx, cy, s):
    """Tete de cheval de profil (vers la gauche), criniere."""
    x, y = (u - cx) / s, (v - cy) / s
    head = poly(x, y, [(0.55, 0.85), (0.35, 0.15), (0.2, -0.35), (0.12, -0.72), (0.0, -0.45), (-0.25, -0.35),
                       (-0.7, 0.15), (-0.75, 0.35), (-0.55, 0.45), (-0.25, 0.35), (-0.05, 0.45), (0.0, 0.85)])
    mane = U(*[_tendril(x, y, [(0.2 + k * 0.05, -0.45 + k * 0.28), (0.5 + k * 0.05, -0.35 + k * 0.28), (0.6 + k * 0.04, -0.1 + k * 0.28)], 0.08, 0.02, 6) for k in range(4)])
    return U(head, mane) * s


def horse_profile_detail(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    return U(_oval(x, y, -0.12, -0.15, 0.07, 0.045), circle(x, y, -0.6, 0.27, 0.04), seg(x, y, -0.2, 0.3, 0.05, 0.05, 0.018)) * s


def bear_head(u, v, cx, cy, s):
    """Tete d'ours de face (v2) : crane large, oreilles rondes, museau proeminent."""
    x, y = (u - cx) / s, (v - cy) / s
    head = smin(_oval(x, y, 0, 0.0, 0.62, 0.55), _oval(x, y, 0, 0.32, 0.32, 0.26), 0.15)
    ears = U(circle(x, y, -0.5, -0.45, 0.2), circle(x, y, 0.5, -0.45, 0.2))
    return U(head, ears) * s


def bear_head_detail(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    eyes = U(poly(x, y, [(-0.36, -0.12), (-0.14, -0.05), (-0.3, 0.0)]), poly(x, y, [(0.36, -0.12), (0.14, -0.05), (0.3, 0.0)]))
    nose = _oval(x, y, 0, 0.2, 0.12, 0.08)
    mouth = U(seg(x, y, 0, 0.27, 0, 0.4, 0.02), arc(x, y, -0.09, 0.38, 0.09, 0.02, 0, math.pi), arc(x, y, 0.09, 0.38, 0.09, 0.02, 0, math.pi))
    inner = U(circle(x, y, -0.5, -0.45, 0.09), circle(x, y, 0.5, -0.45, 0.09))
    return U(eyes, nose, mouth, inner) * s


def lion_head_detail(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    face = ring(x, y, 0, 0.02, 0.42, 0.022)
    eyes = U(poly(x, y, [(-0.27, -0.12), (-0.07, -0.06), (-0.22, -0.02)]), poly(x, y, [(0.27, -0.12), (0.07, -0.06), (0.22, -0.02)]))
    nose = poly(x, y, [(-0.1, 0.1), (0.1, 0.1), (0, 0.2)])
    mouth = U(seg(x, y, 0, 0.2, 0, 0.28, 0.02), arc(x, y, -0.08, 0.27, 0.08, 0.02, 0, math.pi), arc(x, y, 0.08, 0.27, 0.08, 0.02, 0, math.pi))
    brow = seg(x, y, 0, -0.35, 0, -0.18, 0.02)
    return U(face, eyes, nose, mouth, brow) * s


def stag_head(u, v, cx, cy, s):
    """Tete de cerf de face et ses bois ramifies."""
    x, y = (u - cx) / s, (v - cy) / s
    face = poly(x, y, [(-0.25, -0.05), (0.25, -0.05), (0.14, 0.55), (0.0, 0.7), (-0.14, 0.55)])
    ears = U(_oval(*_rot(x + 0.36, y - 0.02, 0.5), 0, 0, 0.17, 0.07), _oval(*_rot(x - 0.36, y - 0.02, -0.5), 0, 0, 0.17, 0.07))
    d = U(face, ears)
    for sd in (-1, 1):
        d = U(d, _tendril(x, y, [(sd * 0.15, -0.05), (sd * 0.35, -0.45), (sd * 0.3, -0.95)], 0.07, 0.03, 10))
        d = U(d, _tendril(x, y, [(sd * 0.28, -0.35), (sd * 0.55, -0.45), (sd * 0.72, -0.75)], 0.05, 0.02, 6))
        d = U(d, _tendril(x, y, [(sd * 0.33, -0.62), (sd * 0.5, -0.72), (sd * 0.55, -0.95)], 0.045, 0.02, 6))
        d = U(d, _tendril(x, y, [(sd * 0.24, -0.2), (sd * 0.5, -0.15), (sd * 0.72, -0.35)], 0.05, 0.02, 6))
    return d * s


def stag_head_detail(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    return U(poly(x, y, [(-0.19, 0.08), (-0.05, 0.13), (-0.16, 0.18)]), poly(x, y, [(0.19, 0.08), (0.05, 0.13), (0.16, 0.18)]),
             _oval(x, y, 0, 0.58, 0.07, 0.05)) * s


def wyvern(u, v, cx, cy, s):
    """Wyverne en vol vue de dessous : ailes membraneuses en pointes, long cou, queue en dard."""
    x, y = (u - cx) / s, (v - cy) / s
    body = _oval(x, y, 0, 0.05, 0.13, 0.32)
    neck = _tendril(x, y, [(0, -0.2), (0.05, -0.45), (0, -0.65)], 0.09, 0.06, 8)
    head = poly(x, y, [(-0.1, -0.62), (0.1, -0.62), (0.05, -0.85), (0, -0.92), (-0.05, -0.85)])
    tail = _tendril(x, y, [(0, 0.3), (0.25, 0.65), (-0.05, 0.92)], 0.08, 0.02, 10)
    sting = poly(x, y, [(-0.05, 0.88), (-0.2, 0.98), (0.05, 0.98)])
    wings = 9.0
    for sd in (-1, 1):
        wings = U(wings, poly(x, y, [(sd * 0.1, -0.15), (sd * 0.55, -0.55), (sd * 0.98, -0.45), (sd * 0.85, -0.2), (sd * 0.92, 0.05),
                                     (sd * 0.68, -0.02), (sd * 0.62, 0.25), (sd * 0.42, 0.08), (sd * 0.12, 0.2)]))
    return U(body, neck, head, tail, sting, wings) * s


def wyvern_detail(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    d = 9.0
    for sd in (-1, 1):
        d = U(d, seg(x, y, sd * 0.2, -0.15, sd * 0.85, -0.22, 0.015), seg(x, y, sd * 0.2, -0.1, sd * 0.66, 0.0, 0.015),
              seg(x, y, sd * 0.18, -0.05, sd * 0.44, 0.1, 0.015))
    return d * s


def snake_coil_detail(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    return U(poly(x, y, [(-0.12, -0.72), (-0.03, -0.68), (-0.1, -0.64)]), poly(x, y, [(0.12, -0.72), (0.03, -0.68), (0.1, -0.64)]),
             *[arc(x, y, 0, -0.3 + k * 0.12, 0.12, 0.015, 0.4, math.pi - 0.4) for k in range(3)]) * s


def lion_head(u, v, cx, cy, s):
    """Tete de lion de face (v2) : criniere en grosses meches arrondies, visage."""
    x, y = (u - cx) / s, (v - cy) / s
    mane = circle(x, y, 0, 0.02, 0.6)
    for k in range(11):
        a = k / 11 * math.tau - math.pi / 2
        mane = U(mane, _oval(*_rot(x - math.cos(a) * 0.68, y - math.sin(a) * 0.68, a + math.pi / 2), 0, 0, 0.17, 0.27))
    return mane * s


def snake_coil(u, v, cx, cy, s):
    """Cobra dresse (v2) : grand capuchon, corps en S, anneau au sol."""
    x, y = (u - cx) / s, (v - cy) / s
    hood = smin(_oval(x, y, 0, -0.4, 0.4, 0.42), _oval(x, y, 0, -0.78, 0.14, 0.13), 0.12)
    body = _tendril(x, y, [(0, -0.05), (0.4, 0.2), (0, 0.45)], 0.13, 0.13, 10)
    coil = sub(_oval(x, y, 0, 0.62, 0.72, 0.26), _oval(x, y, 0, 0.6, 0.45, 0.12))
    return U(hood, body, coil) * s


_HORN = ((-0.85, 0.35), (-0.15, 0.6), (0.4, -0.05))


def horn(u, v, cx, cy, s):
    """Cor de guerre (v3) : tube courbe, pavillon conique evase termine par une ouverture ovale, embouchure a gauche."""
    x, y = (u - cx) / s, (v - cy) / s
    d, prev = 9.0, _HORN[0]
    for k in range(1, 15):
        t = k / 14 * 0.8
        p = _bez(*_HORN, t)
        d = U(d, seg(x, y, prev[0], prev[1], p[0], p[1], 0.065 + 0.08 * t))
        prev = p
    a, b = _bez(*_HORN, 0.78), _bez(*_HORN, 1.0)
    dx, dy = b[0] - a[0], b[1] - a[1]
    n = math.hypot(dx, dy); dx, dy = dx / n, dy / n
    px, py = -dy, dx
    end = (b[0] + dx * 0.4, b[1] + dy * 0.4)
    flare = poly(x, y, [(a[0] + px * 0.13, a[1] + py * 0.13), (end[0] + px * 0.3, end[1] + py * 0.3),
                        (end[0] - px * 0.3, end[1] - py * 0.3), (a[0] - px * 0.13, a[1] - py * 0.13)])
    rim = _oval(*_rot(x - end[0], y - end[1], -math.atan2(py, px)), 0, 0, 0.33, 0.09)
    mouth = U(circle(x, y, -0.9, 0.33, 0.1), seg(x, y, -0.9, 0.33, -0.8, 0.36, 0.06))
    return U(d, flare, rim, mouth) * s


def wing(u, v, cx, cy, s, side=1):
    """Aile (v3) : bras courbe et remiges larges pendantes, de plus en plus longues vers le bout."""
    arm = [(cx, cy), (cx + side * 0.4 * s, cy - 0.6 * s), (cx + side * 0.95 * s, cy - 0.55 * s)]
    d = _tendril(u, v, arm, 0.12 * s, 0.06 * s)
    for k in range(6):
        t = 0.1 + k * 0.17
        ax, ay = _bez(*arm, t)
        L = (0.32 + 0.1 * k) * s
        a = side * (0.2 + 0.13 * k)
        mx, my = ax + math.sin(a) * L * 0.5, ay + math.cos(a) * L * 0.5
        x, y = _rot(u - mx, v - my, a)
        d = U(d, _oval(x, y, 0, 0, 0.1 * s, L * 0.55))
    return d


def talons(u, v, cx, cy, s):
    """Serres : trois griffes recourbees qui pendent d'une patte."""
    leg = seg(u, v, cx, cy - 0.35 * s, cx, cy, 0.07 * s)
    d = leg
    for o, bend in ((-0.28, -1), (0.0, 0), (0.28, 1)):
        d = U(d, _tendril(u, v, [(cx, cy), (cx + o * s + bend * 0.1 * s, cy + 0.25 * s), (cx + o * 0.6 * s - bend * 0.05 * s, cy + 0.45 * s)], 0.07 * s, 0.015 * s, 8))
    return d


# ---------------------------------------------------------------- Dompteur v2


def e2_serres(u, v):
    return U(bird(u, v, 0, -0.25, 1.15), talons(u, v, -0.15, 0.55, 0.65), talons(u, v, 0.15, 0.55, 0.65))


def e2_destrier(u, v):
    return horse_profile(u, v, 0.05, 0.0, 1.05)


def e2_destrier_d(u, v):
    return horse_profile_detail(u, v, 0.05, 0.0, 1.05)


def e2_flute(u, v):
    flute = seg(u, v, -0.85, 0.8, 0.2, 0.45, 0.07)
    return U(snake_coil(u, v, 0.2, -0.1, 0.9), flute)


def e2_flute_d(u, v):
    holes = U(*[circle(u, v, -0.65 + k * 0.18, 0.73 - k * 0.06, 0.03) for k in range(4)])
    return U(snake_coil_detail(u, v, 0.2, -0.1, 0.9), holes)


def e2_etreinte_ours(u, v):
    return U(bear_head(u, v, 0, -0.1, 1.1), claws(u, v, -0.55, 0.55, 0.38), claws(u, v, 0.55, 0.55, 0.38))


def e2_etreinte_ours_d(u, v):
    return bear_head_detail(u, v, 0, -0.1, 1.1)


def e2_totems(u, v):
    pole = poly(u, v, [(-0.3, -0.45), (0.3, -0.45), (0.32, 0.95), (-0.32, 0.95)])
    wings = U(wing(u, v, -0.25, -0.45, 0.72, -1), wing(u, v, 0.25, -0.45, 0.72, 1))
    beak = poly(u, v, [(-0.18, -0.75), (0.18, -0.75), (0.0, -0.4)])
    top = _oval(u, v, 0, -0.68, 0.24, 0.2)
    return U(pole, wings, top, beak)


def e2_totems_d(u, v):
    bands = U(seg(u, v, -0.3, 0.05, 0.3, 0.05, 0.025), seg(u, v, -0.31, 0.5, 0.31, 0.5, 0.025))
    eyes = U(circle(u, v, -0.13, -0.22, 0.06), circle(u, v, 0.13, -0.22, 0.06), circle(u, v, -0.13, 0.22, 0.06), circle(u, v, 0.13, 0.22, 0.06),
             circle(u, v, -0.13, 0.67, 0.06), circle(u, v, 0.13, 0.67, 0.06))
    mouths = U(seg(u, v, -0.12, -0.08, 0.12, -0.08, 0.022), poly(u, v, [(-0.14, 0.34), (0.14, 0.34), (0, 0.42)]), seg(u, v, -0.14, 0.82, 0.14, 0.82, 0.022))
    return U(bands, eyes, mouths, circle(u, v, -0.08, -0.7, 0.04), circle(u, v, 0.08, -0.7, 0.04))


def e2_wyverne(u, v):
    return wyvern(u, v, 0, 0, 1.0)


def e2_wyverne_d(u, v):
    return wyvern_detail(u, v, 0, 0, 1.0)


def e2_sanctuaire_betes(u, v):
    halo = ring(u, v, 0, -0.35, 0.58, 0.04)
    return U(halo, stag_head(u, v, 0, 0.12, 0.98))


def e2_sanctuaire_betes_d(u, v):
    return stag_head_detail(u, v, 0, 0.12, 0.98)


def e2_armee_sauvage(u, v):
    return U(paw(u, v, -0.5, 0.5, 0.5), paw(u, v, 0.0, -0.02, 0.55), paw(u, v, 0.5, -0.55, 0.6), claws(u, v, -0.45, -0.45, 0.4))


def e2_regne_sauvage(u, v):
    return U(crown(u, v, 0, -0.62, 0.75), claws(u, v, 0, 0.25, 0.75))


def e2_criniere_aube(u, v):
    sun = rays(u, v, 0, 0, 0.88, 1.05, 16, 0.04)
    return U(sun, lion_head(u, v, 0, 0, 0.88))


def e2_criniere_aube_d(u, v):
    return lion_head_detail(u, v, 0, 0, 0.88)


def e2_curee(u, v):
    return U(wolf_profile(u, v, -0.28, -0.3, 0.62), wolf_profile(u, v, 0.15, 0.25, 0.72))


def e2_curee_d(u, v):
    col = lambda cx, cy, s: U(seg(u, v, cx - 0.62 * s, cy + 0.5 * s, cx - 0.05 * s, cy + 0.58 * s, 0.035 * s),
                              *[circle(u, v, cx + (-0.5 + k * 0.15) * s, cy + 0.54 * s, 0.03 * s) for k in range(4)])
    return U(wolf_profile_detail(u, v, -0.28, -0.3, 0.62), wolf_profile_detail(u, v, 0.15, 0.25, 0.72), col(-0.28, -0.3, 0.62), col(0.15, 0.25, 0.72))


def wolf_profile(u, v, cx, cy, s, howl=False):
    """Tete de loup de profil (v2, vers la droite) : oreille haute, front, museau long et fin, gorge, criniere dentelee."""
    x, y = (u - cx) / s, (v - cy) / s
    if howl: x, y = _rot(x, y, 0.35)
    head = poly(x, y, [(-0.7, 0.85), (-0.85, 0.6), (-0.66, 0.5), (-0.8, 0.25), (-0.6, 0.15), (-0.66, -0.05), (-0.48, -0.2),
                       (-0.32, -0.92), (-0.08, -0.36), (0.15, -0.3), (0.35, -0.18), (0.8, -0.06), (0.93, 0.02), (0.88, 0.11),
                       (0.55, 0.15), (0.62, 0.22), (0.42, 0.3), (0.1, 0.36), (-0.02, 0.85)])
    return head * s


def wolf_profile_detail(u, v, cx, cy, s, howl=False):
    x, y = (u - cx) / s, (v - cy) / s
    if howl: x, y = _rot(x, y, 0.35)
    eye = poly(x, y, [(0.08, -0.17), (0.3, -0.1), (0.12, -0.06)])
    ear = poly(x, y, [(-0.3, -0.7), (-0.17, -0.42), (-0.36, -0.4)])
    mouth = seg(x, y, 0.55, 0.15, 0.25, 0.2, 0.018)
    jaw = seg(x, y, -0.35, 0.0, -0.15, 0.45, 0.02)
    return U(eye, ear, mouth, jaw, circle(x, y, 0.88, 0.04, 0.04)) * s


def e2_hurlement(u, v):
    moon = crescent(u, v, -0.5, -0.58, 0.32, 0.16, -0.6)
    return U(moon, wolf_profile(u, v, 0.1, 0.12, 0.92, True))


def e2_hurlement_d(u, v):
    return wolf_profile_detail(u, v, 0.1, 0.12, 0.92, True)


# ---------------------------------------------------------------- Guerrier v2
def e2_cri_sanguinaire(u, v):
    waves = U(*[arc(u, v, 0, -0.05, r, 0.05, a, a + 1.0) for r in (0.72, 0.92) for a in (-0.5, math.pi - 0.5)])
    return U(helmet(u, v, 0, -0.15, 1.05), waves, drop(u, v, -0.25, 0.75, 0.16), drop(u, v, 0.25, 0.75, 0.16))


def e2_feinte(u, v):
    ghost = outline(sword(u, v, 0.45, 0.45, -0.6, -0.75, 0.1), 0.03)
    return U(ghost, sword(u, v, -0.45, 0.45, 0.6, -0.75, 0.1))


def e2_breche(u, v):
    sh = shield(u, v, -0.1, 0.15, 1.25)
    crack = U(seg(u, v, -0.1, -0.55, 0.05, -0.2, 0.04), seg(u, v, 0.05, -0.2, -0.2, 0.15, 0.04), seg(u, v, -0.2, 0.15, 0.0, 0.55, 0.04),
              seg(u, v, 0.05, -0.2, 0.35, -0.05, 0.035))
    return U(sub(sh, crack), spear(u, v, 0.95, -0.95, 0.12, -0.15, 0.05))


def e2_estocades(u, v):
    blade = sword(u, v, -0.55, 0.55, 0.62, -0.62, 0.07)
    streaks = U(*[seg(u, v, -0.75 + o, 0.15 + o, -0.15 + o, -0.45 + o, 0.035) for o in (-0.18, 0.3)])
    return U(blade, streaks, star(u, v, 0.72, -0.72, 0.24, 4, 0.35))


def e2_ordre_charge(u, v):
    chev = U(*[poly(u, v, [(x0 - 0.2, -0.05), (x0 + 0.05, 0.3), (x0 - 0.2, 0.65), (x0 - 0.05, 0.65), (x0 + 0.2, 0.3), (x0 - 0.05, -0.05)])
               for x0 in (-0.5, -0.05, 0.4)])
    lance = spear(u, v, -0.9, -0.35, 0.95, -0.55, 0.05)
    pennant = poly(u, v, [(-0.55, -0.4), (-0.15, -0.44), (-0.32, -0.28), (-0.12, -0.12), (-0.55, -0.22)])
    return U(chev, lance, pennant)


def e2_lame_neant(u, v):
    vortex = U(arc(u, v, 0, 0, 0.75, 0.07, -2.6, 1.2), arc(u, v, 0, 0, 0.55, 0.05, 0.5, 4.2), arc(u, v, 0, 0, 0.92, 0.035, 2.0, 4.8))
    return U(vortex, sword(u, v, 0, 0.45, 0, -0.9, 0.1))


def e2_cercle_runique(u, v):
    return U(ring(u, v, 0, 0, 0.8, 0.12), sword(u, v, 0, 0.35, 0, -0.62, 0.09))


def e2_cercle_runique_d(u, v):
    d = 9.0
    for k in range(8):
        a = k * math.pi / 4 + math.pi / 8
        cx, cy = math.cos(a) * 0.8, math.sin(a) * 0.8
        x, y = _rot(u - cx, v - cy, -a)
        d = U(d, seg(x, y, 0, -0.07, 0, 0.07, 0.022), seg(x, y, 0, -0.02, 0.05 * (1 if k % 2 else -1), -0.07, 0.02))
    return d


def e2_lame_heros(u, v):
    wreath = 9.0
    for sd in (-1, 1):
        for k in range(5):
            a = math.pi / 2 + sd * (0.5 + k * 0.42)
            wreath = U(wreath, _leaf(u, v, math.cos(a) * 0.72, 0.1 + math.sin(a) * 0.72, a + sd * 0.9, 0.2))
    return U(wreath, sword(u, v, 0, 0.45, 0, -0.9, 0.1))


def e2_quatre_cavaliers(u, v):
    return U(horse_profile(u, v, 0.05, 0.2, 0.78), *[star(u, v, -0.6 + k * 0.4, -0.78, 0.12, 5, 0.45) for k in range(4)])


def e2_quatre_cavaliers_d(u, v):
    return horse_profile_detail(u, v, 0.05, 0.2, 0.78)


def e2_contrat(u, v):
    scroll = U(poly(u, v, [(-0.55, -0.7), (0.5, -0.7), (0.5, 0.6), (-0.55, 0.6)]), _oval(u, v, -0.02, -0.72, 0.6, 0.1), _oval(u, v, -0.02, 0.62, 0.6, 0.1))
    return U(scroll, circle(u, v, 0.5, 0.5, 0.3))


def e2_contrat_d(u, v):
    lines = U(*[seg(u, v, -0.38, -0.45 + k * 0.2, 0.32, -0.45 + k * 0.2, 0.025) for k in range(4)])
    return U(lines, ring(u, v, 0.5, 0.5, 0.16, 0.025), seg(u, v, 0.5, 0.38, 0.5, 0.62, 0.025))


def e2_extinction(u, v):
    corona = rays(u, v, 0, 0, 0.62, 0.98, 18, 0.045)
    return U(sub(U(circle(u, v, 0, 0, 0.55), corona), circle(u, v, 0.18, -0.12, 0.45)), ring(u, v, 0, 0, 0.55, 0.04))


# ---------------------------------------------------------------- Assassin v2


def e2_abordage(u, v):
    shank = seg(u, v, 0, -0.55, 0, 0.45, 0.07)
    ring_ = ring(u, v, 0, -0.68, 0.14, 0.045)
    prongs = U(arc(u, v, -0.38, 0.35, 0.38, 0.07, 0.0, 2.3), arc(u, v, 0.38, 0.35, 0.38, 0.07, 0.84, math.pi))
    tips = U(poly(u, v, [(-0.85, 0.15), (-0.7, 0.42), (-0.62, 0.2)]), poly(u, v, [(0.85, 0.15), (0.7, 0.42), (0.62, 0.2)]))
    rope = _tendril(u, v, [(0, -0.82), (-0.5, -0.9), (-0.85, -0.55)], 0.035, 0.035, 10)
    return U(shank, ring_, prongs, tips, rope)


def e2_traque(u, v):
    steps = U(*[_oval(*_rot(u - x0, v - y0, -0.5), 0, 0, 0.09, 0.16) for x0, y0 in ((-0.6, 0.7), (-0.25, 0.5), (0.0, 0.2), (0.35, 0.05))])
    return U(eye(u, v, 0.1, -0.5, 0.65), steps)


def e2_lame_eternelle(u, v):
    inf = U(ring(u, v, -0.33, 0.1, 0.28, 0.07), ring(u, v, 0.33, 0.1, 0.28, 0.07))
    return U(inf, sword(u, v, 0, 0.6, 0, -0.92, 0.1))


def e2_crepuscule(u, v):
    sun = inter(circle(u, v, 0, 0.35, 0.6), v - 0.3)
    horizon = U(seg(u, v, -0.95, 0.42, 0.95, 0.42, 0.05), seg(u, v, -0.7, 0.62, 0.7, 0.62, 0.04), seg(u, v, -0.45, 0.8, 0.45, 0.8, 0.035))
    moon = crescent(u, v, 0.0, -0.6, 0.28, 0.13, -2.4)
    return U(sun, horizon, moon, rays(u, v, 0, 0.35, 0.72, 0.9, 7, 0.035, math.pi))


def e2_devoreur_vide(u, v):
    maw = ring(u, v, 0, 0, 0.78, 0.13)
    teeth = 9.0
    for k in range(10):
        a = k * math.tau / 10
        teeth = U(teeth, poly(u, v, [(math.cos(a - 0.17) * 0.7, math.sin(a - 0.17) * 0.7), (math.cos(a) * 0.38, math.sin(a) * 0.38),
                                     (math.cos(a + 0.17) * 0.7, math.sin(a + 0.17) * 0.7)]))
    return U(maw, teeth)


# ---------------------------------------------------------------- Archer v2
def e2_piege_collet(u, v):
    sapling = U(_tendril(u, v, [(0.75, 0.9), (0.78, -0.2), (0.1, -0.75)], 0.08, 0.04, 12), seg(u, v, 0.45, 0.9, 1.0, 0.9, 0.05))
    rope = seg(u, v, 0.1, -0.75, -0.25, 0.1, 0.035)
    noose = ring(u, v, -0.35, 0.45, 0.33, 0.06)
    knot = _oval(u, v, -0.25, 0.1, 0.07, 0.11)
    return U(sapling, rope, noose, knot)


def e2_fleche_translocation(u, v):
    p1 = ring(u, v, -0.62, 0.45, 0.32, 0.07)
    p2 = ring(u, v, 0.62, -0.45, 0.32, 0.07)
    arrow = _arrow(u, v, -0.45, 0.3, 0.45, -0.3, 0.05, 0.28)
    sparks = U(star(u, v, -0.85, -0.2, 0.1, 4, 0.35), star(u, v, 0.85, 0.25, 0.1, 4, 0.35))
    return U(p1, p2, arrow, sparks)


# ---------------------------------------------------------------- Marchand v2
def e2_bat_mule(u, v):
    yoke = U(seg(u, v, -0.75, -0.45, 0.75, -0.45, 0.07), _oval(u, v, 0, -0.58, 0.35, 0.12))
    sacks = U(smin(_oval(u, v, -0.48, 0.25, 0.32, 0.42), circle(u, v, -0.48, -0.25, 0.12), 0.1),
              smin(_oval(u, v, 0.48, 0.25, 0.32, 0.42), circle(u, v, 0.48, -0.25, 0.12), 0.1))
    return U(yoke, sacks)


def e2_bat_mule_d(u, v):
    return U(seg(u, v, -0.62, -0.18, -0.34, -0.18, 0.025), seg(u, v, 0.34, -0.18, 0.62, -0.18, 0.025),
             ring(u, v, -0.48, 0.3, 0.13, 0.022), ring(u, v, 0.48, 0.3, 0.13, 0.022))


def e2_filon(u, v):
    crystals = U(_crystal(u, v, 0.35, 0.9, 1.05, 0.17), _crystal(u, v, 0.05, 0.9, 0.7, 0.14), _crystal(u, v, 0.65, 0.9, 0.65, 0.13))
    handle = seg(u, v, -0.75, 0.75, 0.0, -0.3, 0.06)
    head = arc(u, v, 0.18, -0.02, 0.62, 0.075, -2.75, -1.55)
    return U(crystals, handle, head, seg(u, v, -0.95, 0.92, 0.95, 0.92, 0.05))


def e2_tourelle(u, v):
    legs = U(seg(u, v, 0, 0.05, -0.65, 0.9, 0.07), seg(u, v, 0, 0.05, 0.65, 0.9, 0.07), seg(u, v, 0, 0.05, 0, 0.9, 0.07))
    stock = poly(u, v, [(-0.7, -0.15), (0.55, -0.25), (0.58, -0.05), (-0.7, 0.05)])
    bow = arc(u, v, 0.62, -0.15, 0.62, 0.07, 1.75, 4.5)
    bolt = _arrow(u, v, -0.4, -0.2, 0.95, -0.25, 0.035, 0.2, False)
    return U(legs, stock, bow, bolt, circle(u, v, 0, 0.05, 0.13))


# ---------------------------------------------------------------- Barde v2


def e2_serenade(u, v):
    head = circle(u, v, -0.15, -0.35, 0.38)
    stem = _tendril(u, v, [(-0.15, 0.0), (-0.05, 0.45), (-0.25, 0.95)], 0.045, 0.04, 10)
    leaf = _leaf(u, v, -0.42, 0.45, 0.7, 0.28)
    return U(head, stem, leaf, note(u, v, 0.58, 0.25, 0.62))


def e2_voix_continent(u, v):
    globe = circle(u, v, -0.25, 0, 0.55)
    waves = U(*[arc(u, v, -0.25, 0, r, 0.05, -0.8, 0.8) for r in (0.72, 0.9)])
    return U(globe, waves)


def e2_voix_continent_d(u, v):
    x, y = u + 0.25, v
    meridians = U(ring(x, y, 0, 0, 0.5, 0.02), outline(_oval(x, y, 0, 0, 0.22, 0.5), 0.02),
                  seg(x, y, -0.5, 0, 0.5, 0, 0.02), seg(x, y, -0.43, -0.25, 0.43, -0.25, 0.018), seg(x, y, -0.43, 0.25, 0.43, 0.25, 0.018))
    return meridians


def _slash(u, v, ax, ay, bx, by, w, bend=0.15):
    """Entaille effilee de A a B, bombee de bend, large au milieu."""
    mx, my = (ax + bx) / 2, (ay + by) / 2
    nx, ny = -(by - ay), bx - ax
    cx, cy = mx + nx * bend, my + ny * bend
    m = _bez((ax, ay), (cx, cy), (bx, by), 0.5)
    return U(_tendril(u, v, [(ax, ay), ((ax + m[0]) / 2 + nx * bend * 0.5, (ay + m[1]) / 2 + ny * bend * 0.5), m], 0.005, w, 8),
             _tendril(u, v, [m, ((bx + m[0]) / 2 + nx * bend * 0.5, (by + m[1]) / 2 + ny * bend * 0.5), (bx, by)], w, 0.005, 8))


def e2_mille_coupes(u, v):
    d = 9.0
    for a in (0.3, 1.1, 1.9, 2.7):
        c, s_ = math.cos(a) * 0.92, math.sin(a) * 0.92
        d = U(d, _slash(u, v, -c, -s_, c, s_, 0.085, 0.1))
    return d


def e2_iaijutsu(u, v):
    return U(_katana(u, v, -0.75, 0.8, 0.78, -0.78, 0.07), seg(u, v, -0.75, 0.8, -0.25, 0.3, 0.1), _slash(u, v, -0.9, -0.35, 0.55, 0.9, 0.1, 0.18))


def e2_saltos(u, v):
    x, y = _rot(u - 0.05, v + 0.02, -2.2)
    body = _figure(x, y, 0, 0, 1.15)
    loop = arc(u, v, 0, 0.0, 0.88, 0.07, -3.9, -0.25)
    head = poly(u, v, [(0.98, -0.32), (0.62, -0.22), (0.95, 0.08)])
    return U(body, loop, head)


def e2_ailes_dechues(u, v):
    d = 9.0
    for sd in (-1, 1):
        x, y = _rot(u - sd * 0.1, v + 0.15, -sd * 0.9)
        d = U(d, wing(x, y, 0, 0, 0.9, sd))
    halo = sub(ring(u, v, 0, -0.68, 0.3, 0.05), poly(u, v, [(0.05, -1.1), (0.2, -1.1), (0.1, -0.3), (-0.05, -0.3)]))
    return U(d, halo, drop(u, v, 0, 0.62, 0.17))


def e2_dagues_foire(u, v):
    d = arc(u, v, 0, -0.1, 0.72, 0.04, -3.5, 0.35)
    for a in (-math.pi / 2, -math.pi / 2 + 2.1, -math.pi / 2 - 2.1):
        cx, cy = math.cos(a) * 0.6, -0.1 + math.sin(a) * 0.6
        tx, ty = -math.sin(a), math.cos(a)
        d = U(d, _blade(u, v, cx - tx * 0.3, cy - ty * 0.3, cx + tx * 0.4, cy + ty * 0.4, 0.11))
    return U(d, hand(u, v, 0, 0.78, 0.42))


# ---------------------------------------------------------------- ajustements v2 (ailes, assassin)
def e2_regard_faucon(u, v):
    return U(eye(u, v, 0, 0.45, 0.62), wing(u, v, -0.05, 0.05, 0.66, -1), wing(u, v, 0.05, 0.05, 0.66, 1))


def e2_ailes_clarte(u, v):
    return U(wing(u, v, -0.08, 0.1, 0.68, -1), wing(u, v, 0.08, 0.1, 0.68, 1), circle(u, v, 0, 0.6, 0.15), rays(u, v, 0, 0.6, 0.22, 0.36, 8, 0.03))


def e2_veille(u, v):
    return U(wing(u, v, 0.2, 0.05, 0.78, -1), _figure(u, v, 0.42, 0.25, 1.0), ring(u, v, 0.42, -0.55, 0.18, 0.04))


def e2_serenade_d(u, v):
    return U(arc(u, v, -0.15, -0.35, 0.1, 0.022, -1.0, 3.6), arc(u, v, -0.15, -0.35, 0.21, 0.022, 2.4, 5.8),
             arc(u, v, -0.15, -0.35, 0.3, 0.02, -0.4, 2.2))


def e2_garrot(u, v):
    loop = ring(u, v, 0, 0.3, 0.4, 0.07)
    wires = U(seg(u, v, -0.28, 0.02, -0.62, -0.55, 0.045), seg(u, v, 0.28, 0.02, 0.62, -0.55, 0.045))
    handles = U(seg(u, v, -0.85, -0.5, -0.4, -0.75, 0.1), seg(u, v, 0.85, -0.5, 0.4, -0.75, 0.1))
    return U(loop, wires, handles)


def e2_dague_empoisonnee(u, v):
    return U(dagger(u, v, -0.55, 0.55, 0.45, -0.5, 0.1), drop(u, v, 0.2, 0.2, 0.22), drop(u, v, 0.55, 0.0, 0.17), drop(u, v, 0.35, 0.65, 0.26))


def e2_danse_lames(u, v):
    swirl = U(arc(u, v, 0, 0, 0.82, 0.05, -2.8, -1.0), arc(u, v, 0, 0, 0.82, 0.05, 0.34, 2.14))
    return U(dagger(u, v, -0.45, 0.5, 0.48, -0.55, 0.1), dagger(u, v, 0.45, 0.5, -0.48, -0.55, 0.1), swirl)


# ============================================================ table des emblemes et des gravures
# Embleme -> fonction (distance signee). Gravures (rune_icons.DETAILS) : traits sombres creuses dans l'embleme.

def e2_aura_blade(u, v):
    """Lame d'Aura : epee dressee dans une gaine d'aura qui ondule comme une flamme, pointe prolongee."""
    blade = sword(u, v, 0, 0.42, 0, -0.78, 0.1)
    wave = 0.17 + 0.05 * math.sin(v * 11.0 + 0.6) + 0.05 * max(0.0, -v - 0.2)
    aura = outline(blade - wave, 0.03)
    aura = sub(aura, U(circle(u, v, 0, 0.62, 0.3), blade - 0.07))          # ouverte vers la poignee
    tip = poly(u, v, [(-0.09, -0.86), (0, -1.0), (0.09, -0.86), (0, -0.92)])
    return U(blade, aura, tip)


EMBLEMS = {
    "TailleCroisee": e_taille_croisee, "MurBoucliers": e_mur_boucliers, "CoupDeTete": e_coup_de_tete,
    "Contrat": e2_contrat, "Interposition": e_interposition, "CriSanguinaire": e2_cri_sanguinaire, "Feinte": e2_feinte,
    "SceauTemplier": e_sceau_templier, "Breche": e2_breche, "Saccage": e_saccage, "Estocades": e2_estocades,
    "LameFoudroyante": e_lame_foudroyante, "ImpositionMains": e_imposition_mains, "DefiArene": e_defi_arene,
    "Iaijutsu": e2_iaijutsu, "Banniere": e_banniere, "PeauAirain": e_peau_airain, "OrdreCharge": e2_ordre_charge,
    "LameNeant": e2_lame_neant, "JugementCroise": e_jugement_croise, "Decapitation": e_decapitation,
    "CercleRunique": e2_cercle_runique, "ColereTitan": e_colere_titan, "LameHeros": e2_lame_heros, "AuraBlade": e2_aura_blade,
    "MoissonFleau": e_moisson_fleau, "MilleCoupes": e2_mille_coupes, "Epopee": e_epopee, "GardeParfaite": e_garde_parfaite,
    "QuatreCavaliers": e2_quatre_cavaliers, "Cataclysme": e_cataclysme, "Extinction": e2_extinction, "Larcin": e_larcin,
    "PasRodeur": e_pas_rodeur, "Garrot": e2_garrot, "Reperage": e_reperage, "DagueEmpoisonnee": e2_dague_empoisonnee,
    "ChausseTrappes": e_chausse_trappes, "Saltos": e2_saltos, "DanseLames": e2_danse_lames, "PasOmbre": e_pas_ombre,
    "Filet": e_filet, "Shuriken": e_shuriken, "PointFaible": e_point_faible, "Abordage": e2_abordage, "Traque": e2_traque,
    "LameNoire": e_lame_noire, "RoyaumeOmbre": e_royaume_ombre, "FauxFaucheur": e_faux_faucheur,
    "LameFantome": e_lame_fantome, "Contagion": e_contagion, "AilesDechues": e2_ailes_dechues, "Hantise": e_hantise,
    "VeninRoyal": e_venin_royal, "LameEternelle": e2_lame_eternelle, "NuitSansFin": e_nuit_sans_fin,
    "ExecutionOmbres": e_execution_ombres, "AbsolutionOmbre": e_absolution_ombre, "CrepusculeEternel": e2_crepuscule,
    "DevoreurVide": e2_devoreur_vide, "JougTyran": e_joug_tyran, "VerdictNoir": e_verdict_noir,
    "RegneOmbre": e_regne_ombre, "TirPerforant": e_tir_perforant, "PiegeCollet": e2_piege_collet,
    "CarreauAssommant": e_carreau_assommant, "RepliSylvestre": e_repli_sylvestre, "TirDeTete": e_tir_de_tete,
    "RafaleRanger": e_rafale_ranger, "FlecheTranslocation": e2_fleche_translocation, "FauconChasse": e_faucon_chasse,
    "TirJugement": e_tir_jugement, "FlechesElementaires": e_fleches_elementaires, "OrdreTir": e_ordre_tir,
    "RegardFaucon": e2_regard_faucon, "FlecheAnciens": e_fleche_anciens, "AvatarArc": e_avatar_arc,
    "PluieCeleste": e_pluie_celeste, "FlecheCrepuscule": e_fleche_crepuscule, "TirImpossible": e_tir_impossible,
    "PotDeVin": e_pot_de_vin, "BatMule": e2_bat_mule, "Filon": e2_filon, "Tourelle": e2_tourelle, "Relique": e_relique,
    "CaissePiegee": e_caisse_piegee, "Interets": e_interets, "ContratNoir": e_contrat_noir, "PluieOr": e_pluie_or,
    "AppelGuilde": e_appel_guilde, "AgeOr": e_age_or, "Reglement": e_reglement, "ForgeMonde": e_forge_monde,
    "CorneAbondance": e_corne_abondance, "TaxeSang": e_taxe_sang, "Creation": e_creation, "Curee": e2_curee,
    "Serres": e2_serres, "Destrier": e2_destrier, "Flute": e2_flute, "EtreinteOurs": e2_etreinte_ours, "Fauves": e_fauves,
    "HurlementNord": e2_hurlement, "FormeBestiale": e2_totems, "PiqueWyverne": e2_wyverne,
    "SanctuaireBetes": e2_sanctuaire_betes, "ArmeeSauvage": e2_armee_sauvage, "RegneSauvage": e2_regne_sauvage,
    "CriniereAube": e2_criniere_aube, "CoeurMonde": e_coeur_monde, "PriereMatin": e_priere_matin, "Exorcisme": e_exorcisme,
    "SoinsCampagne": e_soins_campagne, "MasseConsacree": e_masse_consacree, "CercleGarde": e_cercle_garde,
    "AugureFavorable": e_augure_favorable, "Mysteres": e_mysteres, "Sacrifice": e_sacrifice,
    "AilesClarte": e2_ailes_clarte, "Veille": e2_veille, "ConcileSacre": e_concile_sacre, "FoiEternelle": e_foi_eternelle,
    "JugementDivin": e_jugement_divin, "AubeEternelle": e_aube_eternelle, "Refrain": e_refrain,
    "DaguesFoire": e2_dagues_foire, "RecitHeroique": e_recit_heroique, "SagaGuerre": e_saga_guerre,
    "Accelerando": e_accelerando, "Serenade": e2_serenade, "NoteBrisante": e_note_brisante, "BalletLames": e_ballet_lames,
    "ChantHeros": e_chant_heros, "Complainte": e_complainte, "Renommee": e_renommee, "ChantCouronnes": e_chant_couronnes,
    "HymneVivant": e_hymne_vivant, "VoixContinent": e2_voix_continent, "VerbeTonnant": e_verbe_tonnant,
    "DecretAbsolu": e_decret_absolu, "JugementCeleste": e_jugement_celeste, "OeilDivin": e_oeil_divin,
    "FinCommencement": e_fin_commencement, "Supercellule": e_supercellule, "Murmure": e_murmure,
    "ChantEternel": e_chant_eternel, "EchoEternite": e_echo_eternite,
}

DETAILS = {
    "Curee": e2_curee_d, "Destrier": e2_destrier_d, "Flute": e2_flute_d, "EtreinteOurs": e2_etreinte_ours_d,
    "HurlementNord": e2_hurlement_d, "FormeBestiale": e2_totems_d, "PiqueWyverne": e2_wyverne_d,
    "SanctuaireBetes": e2_sanctuaire_betes_d, "CriniereAube": e2_criniere_aube_d, "CercleRunique": e2_cercle_runique_d,
    "QuatreCavaliers": e2_quatre_cavaliers_d, "Contrat": e2_contrat_d, "BatMule": e2_bat_mule_d, "Serenade": e2_serenade_d,
    "VoixContinent": e2_voix_continent_d,
}


# ============================================================ Maisons nobles (2026-12-15, docs/plan-familles.md)
def e_lame_aura_celeste(u, v):
    """Runkandel : epee dressee, lame d'aura en croissant qui en jaillit."""
    return U(sword(u, v, 0.0, 0.45, 0.0, -0.9, 0.1), arc(u, v, 0.0, -0.15, 0.6, 0.06, 2.3, 3.98), arc(u, v, 0.0, -0.15, 0.6, 0.06, -0.84, 0.84),
             arc(u, v, 0.0, -0.15, 0.84, 0.035, 2.45, 3.83), arc(u, v, 0.0, -0.15, 0.84, 0.035, -0.69, 0.69))


def e_edit_couronne(u, v):
    """Eldanior : couronne au-dessus d'un sceau rayonnant."""
    return U(crown(u, v, 0.0, -0.45, 1.05), ring(u, v, 0.0, 0.45, 0.34, 0.07), circle(u, v, 0.0, 0.45, 0.16),
             rays(u, v, 0.0, 0.45, 0.48, 0.66, 8, 0.035, 0.2))


def e_orbes_sources(u, v):
    """Zippel : etoile arcanique et cinq orbes en orbite."""
    d = U(star(u, v, 0.0, 0.0, 0.42, 4, 0.32), ring(u, v, 0.0, 0.0, 0.7, 0.025))
    for k in range(5):
        a = -math.pi / 2 + k * 2 * math.pi / 5
        d = U(d, circle(u, v, math.cos(a) * 0.7, math.sin(a) * 0.7, 0.15))
    return d


def e_tribut_marquis(u, v):
    """Valmontis : grande piece marquee d'une cible, deux pieces qui tombent."""
    return U(coin(u, v, 0.1, 0.2, 0.62), ring(u, v, 0.1, 0.2, 0.84, 0.035), circle(u, v, -0.62, -0.62, 0.18), circle(u, v, -0.3, -0.85, 0.12))


def e_voile_fer(u, v):
    """Ironveil : ecu entoure d'un voile (deux arcs)."""
    return U(shield(u, v, 0.0, 0.05, 0.95), arc(u, v, 0.0, 0.1, 0.82, 0.05, -2.9, -0.24), arc(u, v, 0.0, 0.1, 0.82, 0.05, 0.24, 2.9))


def e_cent_lames(u, v):
    """Warbane : six lames qui rayonnent autour d'un cri."""
    d = circle(u, v, 0.0, 0.0, 0.2)
    for k in range(6):
        a = k * math.pi / 3 + math.pi / 6
        d = U(d, sword(u, v, math.cos(a) * 0.3, math.sin(a) * 0.3, math.cos(a) * 0.92, math.sin(a) * 0.92, 0.06))
    return d


def e_rempart_givre(u, v):
    """Frostguard : muraille de glace hérissee, flocon au-dessus."""
    wall = poly(u, v, [(-0.85, 0.75), (0.85, 0.75), (0.85, 0.15), (-0.85, 0.15)])
    return U(wall, spikes(u, v, -0.85, 0.85, 0.15, 0.45, 5), _flake(u, v, 0.0, -0.62, 0.26, 0.04))


def e_fils_arcane(u, v):
    """Spellweave : cinq noeuds relies par des fils."""
    pts = [(math.cos(-math.pi / 2 + k * 2 * math.pi / 5) * 0.72, math.sin(-math.pi / 2 + k * 2 * math.pi / 5) * 0.72) for k in range(5)]
    d = 9.0
    for i in range(5):
        d = U(d, circle(u, v, pts[i][0], pts[i][1], 0.13), seg(u, v, pts[i][0], pts[i][1], pts[(i + 2) % 5][0], pts[(i + 2) % 5][1], 0.035))
    return U(d, circle(u, v, 0.0, 0.0, 0.12))


def e_lettre_credit(u, v):
    """Goldcrest : lettre scellee d'une piece."""
    letter = poly(u, v, [(-0.8, -0.5), (0.8, -0.5), (0.8, 0.55), (-0.8, 0.55)])
    flap = poly(u, v, [(-0.8, -0.5), (0.0, 0.1), (0.8, -0.5), (0.8, -0.38), (0.0, 0.24), (-0.8, -0.38)])
    return U(sub(letter, flap), coin(u, v, 0.35, 0.5, 0.32))


def e_route_soie(u, v):
    """Silkroad : route sinueuse et souffle du vent."""
    road = 9.0
    for k in range(24):
        t0, t1 = k / 24.0, (k + 1) / 24.0
        x0, y0 = -0.75 + 1.5 * t0, 0.8 - 1.6 * t0 + 0.0
        x1, y1 = -0.75 + 1.5 * t1, 0.8 - 1.6 * t1
        road = U(road, seg(u, v, x0 + 0.35 * math.sin(t0 * 6.0), y0, x1 + 0.35 * math.sin(t1 * 6.0), y1, 0.12 - 0.07 * t0))
    wind = U(arc(u, v, 0.45, 0.35, 0.3, 0.035, -2.4, 0.6), arc(u, v, -0.45, -0.3, 0.25, 0.035, 0.7, 3.6))
    return U(road, wind)


EMBLEMS.update({
    "LameAuraCeleste": e_lame_aura_celeste, "EditCouronne": e_edit_couronne, "OrbesSources": e_orbes_sources,
    "TributMarquis": e_tribut_marquis, "VoileFer": e_voile_fer, "CentLames": e_cent_lames, "RempartGivre": e_rempart_givre,
    "FilsArcane": e_fils_arcane, "LettreCredit": e_lettre_credit, "RouteSoie": e_route_soie,
})
