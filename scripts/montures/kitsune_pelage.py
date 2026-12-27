"""Peinture du Kitsune : fourrure en meches, rampes de couleur, traits nets (2026-12-26).

Une peinture rend une image de cellules, la meme pour tous les coloris :
  None                      transparent
  (rampe, ton)              couleur prise dans une rampe du coloris (W blanc, A marques, D pattes et pointes, G or...)
  (r, g, b)                 couleur fixe
`resolve` transforme ensuite les cellules en pixels pour chaque coloris.

La fourrure est peinte meche par meche (goutte effilee : racine sombre, pointe claire, une arete eclairee), des pointes vers
les racines, comme les textures du jeu. Une meche a UNE couleur : les rayures ont donc des bords de poils nets.
"""
import math


def h01(*v):
    """Bruit deterministe dans [0, 1)."""
    x = 0
    for k in v:
        x = (x * 1103515245 + int(k) * 2654435761 + 12345) & 0x7FFFFFFF
    x ^= x >> 13
    x = (x * 1274126177) & 0x7FFFFFFF
    x ^= x >> 11
    return (x % 10007) / 10007.0


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def smooth(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


# ---------------------------------------------------------------------------------------------------------------------
# Rampes
# ---------------------------------------------------------------------------------------------------------------------
def ramps(accent, dark, gold):
    """Rampes d'un coloris : listes de (ton, couleur)."""
    white = [(0.0, (86, 86, 122)), (0.28, (140, 143, 174)), (0.5, (192, 194, 214)), (0.72, (229, 228, 235)), (0.88, (246, 243, 240)), (1.0, (255, 253, 247))]
    white = [(t, mix(c, accent, 0.13 * (1 - t))) for t, c in white]
    if gold:                                                   # pelage dore du coloris legendaire
        white = [(0.0, (112, 66, 26)), (0.28, (174, 118, 50)), (0.5, (220, 172, 88)), (0.72, (246, 214, 136)), (0.88, (253, 234, 178)), (1.0, (255, 250, 224))]
    light = mix(accent, (255, 244, 214), 0.5)
    return {
        "W": white,
        "A": [(0.0, mix(dark, (0, 0, 0), 0.35)), (0.3, dark), (0.62, accent), (0.82, mix(accent, light, 0.5)), (1.0, light)],
        "D": [(0.0, mix(dark, (8, 4, 12), 0.72)), (0.45, mix(dark, (8, 4, 12), 0.42)), (0.75, dark), (1.0, mix(dark, accent, 0.7))],
        "G": [(0.0, (74, 38, 14)), (0.3, (146, 86, 26)), (0.6, (226, 166, 58)), (0.82, (250, 212, 112)), (1.0, (255, 248, 206))],
        "N": [(0.0, (8, 10, 26)), (0.4, (20, 25, 56)), (0.7, (38, 46, 92)), (1.0, (78, 92, 150))],
        "J": [(0.0, (12, 66, 44)), (0.4, (40, 138, 86)), (0.7, (104, 206, 140)), (1.0, (222, 255, 228))],
        "K": [(0.0, (10, 8, 14)), (0.5, (32, 26, 36)), (0.8, (74, 64, 82)), (1.0, (176, 170, 190))],
        "R": [(0.0, (150, 130, 96)), (0.5, (222, 208, 172)), (1.0, (255, 250, 232))],
        "I": [(0.0, (120, 52, 8)), (0.4, (226, 140, 20)), (0.75, (255, 208, 64)), (1.0, (255, 250, 190))],
    }


def resolve(cell, pal, memo):
    """Pixel d'une cellule ; tons arrondis au 1/128 et memorises (memo : dictionnaire propre au coloris)."""
    if cell is None:
        return [0, 0, 0, 0]
    if len(cell) == 2:
        cell = (cell[0], round(max(0.0, min(1.0, cell[1])) * 128) / 128.0)
    if cell not in memo:
        memo[cell] = _color(cell, pal)
    return memo[cell]


def _color(cell, pal):
    if len(cell) == 2:
        ramp, t = pal[cell[0]], cell[1]
        for (t0, c0), (t1, c1) in zip(ramp, ramp[1:]):
            if t <= t1:
                c = mix(c0, c1, (t - t0) / (t1 - t0))
                break
        else:
            c = ramp[-1][1]
    else:
        c = cell
    return [max(0, min(255, int(round(v)))) for v in c[:3]] + [255]


# ---------------------------------------------------------------------------------------------------------------------
# Fourrure
# ---------------------------------------------------------------------------------------------------------------------
def blank(w, h, cell=None):
    return [[cell] * w for _ in range(h)]


def lock(img, rx, ry, dx, dy, length, width, curl, ramp, tone, opaque_only=False):
    """Une meche : racine (rx, ry), direction (dx, dy) unitaire, longueur et largeur en pixels."""
    H, W = len(img), len(img[0])
    nx, ny = -dy, dx
    ex, ey = rx + dx * length + nx * curl * length, ry + dy * length + ny * curl * length
    pad = width / 2.0 + abs(curl) * length * 0.3 + 1
    for y in range(max(0, int(min(ry, ey) - pad)), min(H, int(max(ry, ey) + pad) + 1)):
        for x in range(max(0, int(min(rx, ex) - pad)), min(W, int(max(rx, ex) + pad) + 1)):
            px, py = x + 0.5 - rx, y + 0.5 - ry
            s = (px * dx + py * dy) / length
            if s < 0 or s > 1:
                continue
            q = (px * nx + py * ny) - curl * length * s * s
            hw = width / 2.0 * (min(1.0, 0.72 + s) if s < 0.28 else (1 - ((s - 0.28) / 0.72) ** 1.6))
            if abs(q) > max(0.45, hw):
                continue
            if opaque_only and img[y][x] is None:
                continue
            k = q / max(0.5, hw)
            t = tone - 0.17 * (1 - s) ** 1.5 + 0.10 * s                  # racine sombre, pointe claire
            t += 0.07 * math.cos((k + 0.35) * 1.9) - (0.09 if k > 0.6 else 0)     # galbe de la meche, bord dans l'ombre
            t += (h01(int(q * 1.0 + 50), int(rx * 3), int(ry * 3)) - 0.5) * 0.09   # poils dans la meche
            img[y][x] = (ramp, t)


def fur(img, flow, color, length=11.0, width=6.0, seed=0, fill=True, wave=0.10):
    """Couvre l'image de meches dans le sens `flow` (pixels, y vers le bas). color(x, y) -> (rampe, ton)."""
    H, W = len(img), len(img[0])
    n = math.hypot(*flow) or 1.0
    dx, dy = flow[0] / n, flow[1] / n
    nx, ny = -dy, dx
    if fill:
        for y in range(H):
            for x in range(W):
                r, t = color(x + 0.5, y + 0.5)
                img[y][x] = (r, t - 0.16)
    corners = [(x * dx + y * dy, x * nx + y * ny) for x in (0, W) for y in (0, H)]
    a0, a1 = min(c[0] for c in corners) - length, max(c[0] for c in corners)
    b0, b1 = min(c[1] for c in corners) - width, max(c[1] for c in corners) + width
    step, gap = length * 0.46, width * 0.78
    rows = int((a1 - a0) / step) + 2
    for r in range(rows - 1, -1, -1):                                   # des pointes vers les racines
        for k in range(int((b1 - b0) / gap) + 2):
            j1, j2, j3, j4 = (h01(seed, r, k, m) for m in range(4))
            a = a0 + (r + (j1 - 0.5) * 0.7) * step
            b = b0 + (k + (0.5 if r % 2 else 0) + (j2 - 0.5) * 0.5) * gap
            rx, ry = a * dx + b * nx, a * dy + b * ny
            L = length * (0.8 + 0.45 * j3)
            cx, cy = rx + dx * L * 0.55, ry + dy * L * 0.55              # couleur prise au milieu de la meche
            if not (-L < cx < W + L and -L < cy < H + L):
                continue
            ramp, tone = color(max(0.5, min(W - 0.5, cx)), max(0.5, min(H - 0.5, cy)))
            ang = (j4 - 0.5) * 0.34 + math.sin(b / 9.0 + a / 17.0 + seed) * wave
            ca, sa = math.cos(ang), math.sin(ang)
            lock(img, rx, ry, dx * ca - dy * sa, dx * sa + dy * ca, L, width * (0.85 + 0.35 * j2), (j1 - 0.5) * 0.22, ramp,
                 tone + (j3 - 0.5) * 0.10 + 0.12 * volume(cx, cy, seed % 97))


def volume(x, y, seed):
    """Grandes ondulations du pelage (bruit lisse, periode d'une vingtaine de pixels), dans [-1, 1]."""
    x, y = x / 19.0 + seed, y / 23.0
    ix, iy = math.floor(x), math.floor(y)
    fx, fy = smooth(x - ix), smooth(y - iy)
    v = lambda a, b: h01(ix + a, iy + b, 41)      # noqa: E731
    return 2 * ((v(0, 0) * (1 - fx) + v(1, 0) * fx) * (1 - fy) + (v(0, 1) * (1 - fx) + v(1, 1) * fx) * fy) - 1


def tuft(w, h, flow, color, width=6.0, seed=0, root=0.42, env=None, solid=0.0):
    """Touffe decoupee : meches enracinees au bord amont (sens `flow`), pointes libres. env(b) dans [0, 1] = longueur
    selon la position en travers ; solid = part de la longueur entierement pleine pres de la racine."""
    img = blank(w, h)
    n = math.hypot(*flow)
    dx, dy = flow[0] / n, flow[1] / n
    nx, ny = -dy, dx
    corners = [(x * dx + y * dy, x * nx + y * ny) for x in (0, w) for y in (0, h)]
    a0, a1 = min(c[0] for c in corners), max(c[0] for c in corners)
    b0, b1 = min(c[1] for c in corners), max(c[1] for c in corners)
    span = a1 - a0
    if solid:
        for y in range(h):
            for x in range(w):
                if (x * dx + y * dy - a0) < solid * span:
                    r, t = color(x + 0.5, y + 0.5)
                    img[y][x] = (r, t - 0.14)
    rows = 4
    for r in range(rows - 1, -1, -1):
        gap = width * 0.72
        cnt = int((b1 - b0) / gap) + 1
        for k in range(cnt + 1):
            j1, j2, j3 = (h01(seed, r, k, m, 7) for m in range(3))
            b = b0 + (k + (0.5 if r % 2 else 0) + (j1 - 0.5) * 0.4) * gap
            e = env((b - b0) / max(1.0, b1 - b0)) if env else 1.0
            a = a0 - 1 + root * span * (r / (rows - 1.0)) * e
            L = (span - (a - a0)) * e * (0.55 + 0.45 * j2) - 0.5
            if L < 3:
                continue
            rx, ry = a * dx + b * nx, a * dy + b * ny
            ramp, tone = color(max(0.5, min(w - 0.5, rx + dx * L * 0.6)), max(0.5, min(h - 0.5, ry + dy * L * 0.6)))
            ang = (j3 - 0.5) * 0.26
            ca, sa = math.cos(ang), math.sin(ang)
            lock(img, rx, ry, dx * ca - dy * sa, dx * sa + dy * ca, L, width * (0.9 + 0.3 * j1), (j3 - 0.5) * 0.16, ramp,
                 tone + (j2 - 0.5) * 0.1)
    return img


# ---------------------------------------------------------------------------------------------------------------------
# Traits
# ---------------------------------------------------------------------------------------------------------------------
def bezier(p0, p1, p2, n=26):
    return [tuple((1 - t) ** 2 * p0[m] + 2 * t * (1 - t) * p1[m] + t * t * p2[m] for m in range(2)) for t in
            (i / float(n) for i in range(n + 1))]


def in_stroke(x, y, pts, w0, w1, w2):
    """Distance signee normalisee au trait (largeurs debut, milieu, fin) : < 1 = dedans."""
    best = 9.0
    n = len(pts) - 1
    for i, (px, py) in enumerate(pts):
        t = i / float(n)
        w = w0 + (w1 - w0) * t * 2 if t < 0.5 else w1 + (w2 - w1) * (t - 0.5) * 2
        best = min(best, math.hypot(x - px, y - py) / max(0.05, w))
    return best
