"""Fleche de suivi sous la boussole et icones de boussole des cibles suivies (2026-12-02).

Demande de l'utilisateur (capture du serveur MMO de reference) : sous la boussole, une fleche qui montre la cible de la
quete suivie (PNJ, zone de chasse, monstre etoile, boss, derniere ville qui a vu un recherche, son propre corps), la
distance et l'ecart de hauteur ; la cible apparait aussi dans la boussole du jeu.

Une interface de mod ne sait pas tourner une image (aucune propriete de rotation dans les .ui du jeu) : 24 fleches deja
tournees (crans de 15 degres), le code n'en montre qu'une (tracking/TrackHud).

Ecrit :
- Common/UI/Custom/Hud/HudTrk<0..23>@2x.png : fleche d'or tournee de i x 15 degres dans le sens des aiguilles d'une montre
  (0 = droit devant), 40 x 40 unites (80 px). ~0,16 Mpx dans l'atlas d'interface (voir la memoire ui-texture-atlas-limit).
- Common/UI/Custom/Hud/HudTrkHere@2x.png : cible atteinte (losange d'or pointe).
- Common/UI/WorldMap/MapMarkers/Eldanior_Suivi_<Type>.png : icone de carte et de boussole par type de cible
  (= tracking/TrackKind), 48 px, comme les marqueurs du jeu (Coordinate.png : losange a liseré sombre).

Usage : python3 scripts/system/gen_suivi.py [src/main/resources]
"""
import math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main", "resources")
HUD = os.path.join(RES, "Common", "UI", "Custom", "Hud")
MARKERS = os.path.join(RES, "Common", "UI", "WorldMap", "MapMarkers")

GOLD_L = (255, 230, 160)
GOLD = (236, 184, 82)
GOLD_D = (150, 100, 34)
INK = (14, 9, 4)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def seg_dist(px, py, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)))
    return math.hypot(px - ax - t * dx, py - ay - t * dy)


def inside(px, py, poly):
    c = False
    n = len(poly)
    for i in range(n):
        x1, y1 = poly[i]
        x2, y2 = poly[(i + 1) % n]
        if (y1 > py) != (y2 > py) and px < x1 + (py - y1) * (x2 - x1) / (y2 - y1):
            c = not c
    return c


def edge(px, py, poly):
    return min(seg_dist(px, py, *poly[i], *poly[(i + 1) % len(poly)]) for i in range(len(poly)))


def render(w, h, sample, ss=4):
    img = []
    for y in range(h):
        row = []
        for x in range(w):
            acc, aa = [0.0, 0.0, 0.0], 0.0
            for sy in range(ss):
                for sx in range(ss):
                    c, a = sample(x + (sx + 0.5) / ss, y + (sy + 0.5) / ss)
                    if a <= 0:
                        continue
                    for i in range(3):
                        acc[i] += c[i] * a
                    aa += a
            row.append([acc[i] / aa for i in range(3)] + [255 * aa / (ss * ss)] if aa > 0 else [0, 0, 0, 0])
        img.append(row)
    return img


# ------------------------------------------------------------------ fleche (80 px, pointe vers le haut a 0 degre)
N = 80
C = N / 2
# forme epaisse comme sur la capture : pointe large, tige courte ; coordonnees locales (centre 0,0, y vers le bas)
ARROW = [(0, -32), (25, -2), (9, -2), (9, 30), (-9, 30), (-9, -2), (-25, -2)]
OUTLINE = 3.2


def arrow_sample(deg):
    a = math.radians(deg)
    ca, sa = math.cos(a), math.sin(a)

    def s(x, y):
        # point de l'image -> repere de la fleche (rotation inverse, sens horaire a l'ecran)
        dx, dy = x - C, y - C
        lx, ly = dx * ca + dy * sa, -dx * sa + dy * ca
        d = edge(lx, ly, ARROW)
        if inside(lx, ly, ARROW):
            if d < 1.4:
                return INK, 1.0
            # biseau : moitie gauche claire, droite sombre, reflet le long de l'arete
            t = 0.5 + lx / 50.0
            col = mix(GOLD_L, GOLD_D, t)
            if d < 3.2:
                col = mix(col, GOLD_L, 0.45 * (1 - (d - 1.4) / 1.8))
            return col, 1.0
        if d < OUTLINE:
            return INK, 0.92
        if d < OUTLINE + 2.2:                                   # ombre douce : lisible sur la neige et le ciel
            return INK, 0.35 * (1 - (d - OUTLINE) / 2.2)
        return INK, 0.0
    return s


def diamond(r):
    return [(0, -r), (r * 0.82, 0), (0, r), (-r * 0.82, 0)]


def here_sample(x, y):
    lx, ly = x - C, y - C
    outer, inner = diamond(26), diamond(11)
    d = edge(lx, ly, outer)
    if inside(lx, ly, inner):
        return (mix(GOLD_L, GOLD, 0.3 + ly / 30.0)), 1.0
    if inside(lx, ly, outer):
        di = edge(lx, ly, inner)
        if d < 1.4 or di < 1.4:
            return INK, 1.0
        if d < 6.0:
            return mix(GOLD_L, GOLD_D, 0.5 + lx / 40.0), 1.0
        return INK, 0.0
    if d < OUTLINE:
        return INK, 0.92
    if d < OUTLINE + 2.2:
        return INK, 0.35 * (1 - (d - OUTLINE) / 2.2)
    return INK, 0.0


# ------------------------------------------------------------------ marqueurs (48 px) : losange a la couleur du type
M = 48
KINDS = {                     # = tracking/TrackKind (image Eldanior_Suivi_<Type>.png)
    "Quete": (242, 196, 94),          # PNJ de quete, donneur a qui rendre la quete
    "Chasse": (232, 130, 58),         # zone de chasse / monstres a abattre
    "Etoile": (224, 72, 72),          # monstre etoile, contrat de monstre
    "Boss": (176, 104, 232),          # boss de zone, de donjon
    "Prime": (228, 111, 180),         # derniere ville qui a vu un recherche, repaire d'un criminel
    "Corps": (214, 221, 232),         # son propre corps
}


def marker_sample(col):
    dark = mix(col, (0, 0, 0), 0.45)

    def s(x, y):
        lx, ly = x - M / 2, y - M / 2
        outer, inner = diamond(20), diamond(7.5)
        d = edge(lx, ly, outer)
        if inside(lx, ly, inner):
            return (250, 248, 240), 1.0
        if inside(lx, ly, outer):
            di = edge(lx, ly, inner)
            if d < 2.0 or di < 1.6:
                return INK, 1.0
            return mix(col, dark, 0.5 + (lx + ly) / 40.0), 1.0
        if d < 1.5:
            return INK, 0.6
        return INK, 0.0
    return s


def main():
    os.makedirs(HUD, exist_ok=True)
    os.makedirs(MARKERS, exist_ok=True)
    px = 0
    for i in range(24):
        png.write(os.path.join(HUD, f"HudTrk{i}@2x.png"), N, N, render(N, N, arrow_sample(i * 15)))
        px += N * N
    png.write(os.path.join(HUD, "HudTrkHere@2x.png"), N, N, render(N, N, here_sample))
    px += N * N
    for name, col in KINDS.items():
        png.write(os.path.join(MARKERS, f"Eldanior_Suivi_{name}.png"), M, M, render(M, M, marker_sample(col)))
    print(f"Suivi : 25 images de HUD ({px / 1e6:.2f} Mpx), {len(KINDS)} marqueurs")


if __name__ == "__main__":
    main()
