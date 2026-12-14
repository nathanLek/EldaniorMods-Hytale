"""Textures de l'arbre de talents (onglet Classes, 2026-12-02, « ameliore le design de l'arbre »).

Cadres des talents a 2 px par unite pour leur taille d'affichage exacte (48 u -> 96 px), petits (atlas d'interface
presque plein, memoire ui-texture-atlas-limit) :
  TlBack / TlBackHover       fond du talent (carre arrondi), normal et survole ;
  TlRing / TlRingLock        anneau d'acier, et sombre pour un palier verrouille ;
  TlRingGold / TlRingMax     anneau d'or (talent appris), et or avec lueur interieure (rang maximal) ;
  TlCap*                     memes cadres en octogone pour le talent ultime (palier 5) ;
  TlBadge                    pastille du rang (sous le talent, seulement s'il a des rangs) ;
  TlPlus                     pastille verte « + » (talent qu'on peut prendre maintenant).
L'interieur des anneaux est transparent : le fond (TlBack) est le fond du bouton, l'anneau un calque au-dessus.
2026-12-03 (« ameliore encore le design de l'arbre ») : talents a 54 u (taille d'affichage de la zone agrandie, plus de flou),
et :
  TlGlow                     halo d'or derriere un talent appris ;
  TlColBg / TlColBgOn        fond d'une branche (9 tranches, bord 10), bleu nuit, ou chaud si la branche a des points ;
  TlTierPill / TlTierPillOff pastille du numero de palier, or (ouvert) ou acier (ferme).

2026-12-07 (v4, arbre plein ecran en croix) : talents a 48 u, et :
  TlTreeIcon                 icone d'arbre (tronc, branches, talents d'or) du bouton qui ouvre l'arbre dans l'onglet Classes ;
  TlCenter                   medaillon de la case de la classe, au centre de la croix ;
  TlRadial                   halo d'or tres doux derriere la croix (etire).

2026-12-07 (« ameliore le design, ca fait trop 4 rectangles moches ») : talents RONDS (TlBack/TlRing* en disque, l'ultime
garde l'octogone), voile du talent ferme en disque (TlDim / TlCapDim : un carre de couleur depassait du rond), et a la
place des fonds rectangulaires des branches :
  TlBeamV / TlBeamH (+On)    faisceau lumineux doux le long d'une branche (bleu nuit, ou or si la branche a des points),
                             sans bord : il s'efface vers les cotes et les bouts (petit, etire).
Les orbites autour de la classe (TlOrbits) sont dessinees par gen_pages_ui.py, qui connait la geometrie de la croix.

2026-12-08 (v5, maquette « 1a » de l'utilisateur, « rendre la progression lisible ») : les anciens cadres (TlBack, TlRing*,
TlCap*, TlBeam*, TlBadge, TlPlus, TlTierPill*, TlCenter, TlDim) sont remplaces par :
  TlNMax / TlNLrn / TlNAvl / TlNLck  disque d'un talent (46 u) par etat : rang max (anneau or clair, interieur or sombre),
                             en cours (interieur seul, l'arc est une CircularProgressBar masquee par TlArcMask),
                             disponible (anneau vert en pointilles), ferme (anneau sombre a 60 %) ;
  TlNVeil / TlNHover         voile sur l'icone d'un talent ferme, filet clair au survol ;
  TlDot                      pastille verte « rang supplementaire possible » (talents en cours seulement) ;
  TlPillG / TlPillC / TlPillV  badge du rang (or = max, creme = en cours, vert = disponible) ;
  TlMedal / TlMedalMask      medaillon central (150 u) et masque de son arc (points depenses / gagnes) ;
  TlTag / TlCheck            etiquette d'un anneau de palier, coche d'or ;
  TlCard / TlTip / TlTipShadow  carte semi-opaque (branches, progression), info-bulle (degrade, filet or) et son ombre ;
  TlBtnReset* / TlBtnClose*  boutons Reinitialiser / Fermer ; TlBarGold / TlHatch / TlPillAvail : barre de progression ;
  TlRadial                   halo dore central rgba(227,173,69,.14).
Ecrit dans src/main/resources/Common/UI/Custom/System/. Usage : python3 scripts/system/gen_talents_textures.py
"""
import math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

OUT = os.path.join(HERE, "..", "..", "src", "main", "resources", "Common", "UI", "Custom", "System")
U = 48                       # taille d'un talent (unites ; 54 du 2026-12-03 au 2026-12-07, 48 dans l'arbre en croix)
K = 2                        # pixels par unite

INK = (5, 7, 11)
STEEL_L, STEEL_D = (176, 186, 210), (62, 70, 92)
LOCK_L, LOCK_D = (74, 82, 100), (34, 39, 52)
GOLD_L, GOLD, GOLD_D = (255, 232, 160), (232, 179, 79), (128, 86, 30)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def render(sample, n=U * K, ss=4, h=None):
    img = []
    for y in range(h or n):
        row = []
        for x in range(n):
            acc, aa = [0.0, 0.0, 0.0], 0.0
            for sy in range(ss):
                for sx in range(ss):
                    c, a = sample((x + (sx + 0.5) / ss) / K, (y + (sy + 0.5) / ss) / K)
                    if a <= 0: continue
                    for i in range(3): acc[i] += c[i] * a
                    aa += a
            row.append([acc[i] / aa for i in range(3)] + [255 * aa / (ss * ss)] if aa > 0 else [0, 0, 0, 0])
        img.append(row)
    return img


def save(name, img, n=U * K, h=None):
    png.write(os.path.join(OUT, name + "@2x.png"), n, h or n, img)
    return n * (h or n)


# distances signees (unites, centre du carre de U), negatives a l'interieur
def sd_square(x, y, half=U / 2 - 0.5, r=8.0):
    qx, qy = abs(x - U / 2) - half + r, abs(y - U / 2) - half + r
    return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r


def sd_circle(x, y, r=U / 2 - 0.5):
    return math.hypot(x - U / 2, y - U / 2) - r


def dim(sd):
    def s(x, y):
        d = sd(x, y)
        if d > -3: return (0, 0, 0), 0.0
        return (5, 7, 11), 0.55
    return s


def beam(w, h, color, alpha, vertical):
    """Faisceau : gaussien en travers, s'efface sur les 18 % de chaque bout ; w x h unites."""
    def s(x, y):
        u, v = (x / w, y / h) if vertical else (y / h, x / w)
        across = math.exp(-((u - 0.5) / 0.2) ** 2)
        end = min(1.0, v / 0.3, (1 - v) / 0.3)
        a = alpha * across * max(0.0, end) ** 1.5
        return color, a
    return s


def sd_octagon(x, y, r=U / 2 - 0.5):
    ax, ay = abs(x - U / 2), abs(y - U / 2)
    return max(ax, ay, (ax + ay) / math.sqrt(2) * 1.08) - r


def back(sd, top, bottom):
    def s(x, y):
        d = sd(x, y)
        if d > 0: return (0, 0, 0), 0.0
        return mix(top, bottom, y / U), 0.96
    return s


def ring(sd, light, dark, glow=None):
    """Filet sombre (0-1 u), metal degrade (1-4 u), filet sombre (4-5 u) ; glow = lueur d'or vers l'interieur."""
    def s(x, y):
        d = -sd(x, y)
        if d < 0: return (0, 0, 0), 0.0
        t = (x + y) / (2 * U)
        if d < 1 or 4 <= d < 5: return INK, 1.0
        if d < 4:
            col = mix(light, dark, t * 1.2)
            if d < 2: col = mix(col, (255, 255, 255), 0.22 * (1 - t))
            return col, 1.0
        if glow is not None and d < 13:
            return glow, 0.55 * (1 - (d - 5) / 8) ** 1.6
        return (0, 0, 0), 0.0
    return s


def plus(n=18):
    c = n / 2

    def s(x, y):
        x, y = x * U / n, y * U / n                      # rendu a l'echelle de U, ramene a n
        r = math.hypot(x - U / 2, y - U / 2)
        if r > U / 2 - 1: return (0, 0, 0), 0.0
        if r > U / 2 - 6: return (10, 40, 18), 1.0
        if (abs(x - U / 2) < 4.5 and abs(y - U / 2) < 15) or (abs(y - U / 2) < 4.5 and abs(x - U / 2) < 15):
            return (240, 255, 240), 1.0
        return mix((110, 230, 130), (40, 150, 70), y / U), 1.0
    return s


def glow(g):
    """Halo d'or doux (g unites de cote), transparent au centre et sur les bords."""
    c = g / 2

    def s(x, y):
        r = math.hypot(x - c, y - c)
        if r >= c: return (0, 0, 0), 0.0
        t = r / c
        a = 0.6 * (1 - t) ** 1.8 if t > 0.35 else 0.6 * (1 - 0.35) ** 1.8
        return mix(GOLD_L, GOLD, t), a
    return s


def col_bg(sz, top, bottom, edge, alpha):
    """Fond de branche : carre arrondi (9 tranches), degrade vertical, filet clair d'un cote a l'autre."""
    def s(x, y):
        qx, qy = abs(x - sz / 2) - sz / 2 + 6.5, abs(y - sz / 2) - sz / 2 + 6.5
        d = math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - 6
        if d > 0: return (0, 0, 0), 0.0
        if d > -1: return edge, 0.9
        return mix(top, bottom, y / sz), alpha
    return s


def pill(w, h, light, dark, fill_top, fill_bottom):
    """Pastille du numero de palier : capsule, contour encre, metal degrade, interieur sombre."""
    r = h / 2

    def s(x, y):
        qx = max(abs(x - w / 2) - (w / 2 - r), 0)
        d = math.hypot(qx, y - h / 2) - (r - 0.5)
        if d > 0: return (0, 0, 0), 0.0
        if d > -1: return INK, 1.0
        if d > -3: return mix(light, dark, y / h), 1.0
        if d > -4: return INK, 1.0
        return mix(fill_top, fill_bottom, y / h), 0.95
    return s


def _seg(px, py, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)))
    return math.hypot(px - ax - t * dx, py - ay - t * dy)


TREE_SZ = 150
# icone d'arbre (unites sur TREE_SZ) : (segment, rayon) puis talents (centre, rayon)
TREE_SEGS = [((75, 136, 75, 86), 7.0), ((75, 134, 57, 145), 3.6), ((75, 134, 93, 145), 3.6), ((44, 146, 106, 146), 2.2),
             ((75, 90, 46, 64), 5.0), ((75, 90, 104, 64), 5.0), ((75, 90, 75, 50), 5.0),
             ((46, 64, 26, 46), 3.4), ((46, 64, 48, 34), 3.4), ((104, 64, 124, 46), 3.4), ((104, 64, 102, 34), 3.4),
             ((75, 50, 75, 22), 3.4)]
TREE_NODES = [((26, 44), 9.5), ((48, 31), 9.5), ((75, 18), 10.5), ((102, 31), 9.5), ((124, 44), 9.5),
              ((46, 64), 7.0), ((104, 64), 7.0), ((75, 50), 7.0)]


def tree_icon():
    def s(x, y):
        db = min(_seg(x, y, *a) - r for a, r in TREE_SEGS)
        dn, core = 1e9, 1e9
        for (cx, cy), r in TREE_NODES:
            d = math.hypot(x - cx, y - cy)
            if d - r < dn: dn, core = d - r, d / r
        if dn < 0:
            if dn > -1.5: return INK, 1.0
            if core < 0.38: return (255, 244, 200), 1.0
            return mix(GOLD_L, GOLD_D, 0.25 + core * 0.7), 1.0
        if db < 0:
            if db > -1.3: return INK, 1.0
            return mix((214, 160, 70), (110, 74, 28), y / TREE_SZ), 1.0
        d = min(db, dn)
        if d < 1.3: return INK, 0.9
        if d < 12: return GOLD, 0.2 * (1 - d / 12) ** 2
        return (0, 0, 0), 0.0
    return s


def center_medal(sz):
    c = sz / 2

    def s(x, y):
        d = c - 0.5 - math.hypot(x - c, y - c)
        if d < 0: return (0, 0, 0), 0.0
        t = (x + y) / (2 * sz)
        if d < 1.2 or 5 <= d < 6.2: return INK, 1.0
        if d < 5:
            col = mix(GOLD_L, GOLD_D, t * 1.2)
            if d < 2.2: col = mix(col, (255, 255, 255), 0.25 * (1 - t))
            return col, 1.0
        if 13 <= d < 14: return GOLD, 0.45
        r = math.hypot(x - c, y - c) / c
        return mix((34, 42, 64), (8, 10, 16), r ** 1.3), 0.97
    return s


def radial(sz):
    c = sz / 2

    def s(x, y):
        r = math.hypot(x - c, y - c) / c
        if r >= 1: return (0, 0, 0), 0.0
        return GOLD, 0.16 * (1 - r) ** 2
    return s


# ====================================================================== v5 (2026-12-08, maquette « 1a »)
# Refonte « progression lisible » : etats des talents en disques plats (max / en cours / disponible / ferme), arc de
# progression par CircularProgressBar (masques TlArcMask / TlMedalMask), pastilles de rang, medaillon, cartes, info-bulle,
# boutons, barre de progression hachuree. Couleurs de la maquette. Le reste (anneaux des paliers, etoiles) est dessine par
# gen_pages_ui.py, qui connait la geometrie.
N5 = 46                                   # talent (unites)
C_GOLD, C_GOLD_L, C_CREAM = (227, 173, 69), (245, 210, 126), (234, 223, 196)
C_GREEN, C_TRACK, C_SHUT = (95, 211, 141), (52, 58, 82), (35, 38, 55)
C_INK5 = (11, 13, 24)


def sd_rrect(x, y, w, h, r):
    """Distance signee a un rectangle arrondi w x h (unites) dont le coin haut gauche est en (0, 0)."""
    qx, qy = abs(x - w / 2) - w / 2 + r, abs(y - h / 2) - h / 2 + r
    return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r


def node5(kind):
    """Disque d'un talent (46 u) : max = anneau plein or clair + interieur or sombre ; lrn = interieur seul (l'arc est une
    CircularProgressBar au-dessus) ; avl = anneau vert en pointilles ; lck = anneau sombre a 60 % ; veil = voile du ferme ;
    hover = filet clair (survol) ; mask = anneau du masque de l'arc (3 u)."""
    c = N5 / 2

    def s(x, y):
        r = math.hypot(x - c, y - c)
        d = c - r                                          # distance au bord, positive dedans
        if d < 0: return (0, 0, 0), 0.0
        if kind == "mask": return ((255, 255, 255), 1.0) if d < 3.2 else ((0, 0, 0), 0.0)
        if kind == "hover": return ((255, 255, 255), 0.42) if d < 1.6 else ((0, 0, 0), 0.0)
        if kind == "veil": return ((15, 17, 27), 0.5) if d >= 2.2 else ((0, 0, 0), 0.0)
        if kind == "max":
            if d < 3: return C_GOLD_L, 1.0
            if d < 3.8: return (90, 64, 20), 1.0
            t = r / (c - 3)
            return mix((104, 74, 26), (34, 24, 10), t ** 1.2), 1.0
        if kind == "lrn":
            return (25, 29, 46), 1.0
        if kind == "avl":
            if 0.4 <= d < 2.4:
                ang = math.atan2(y - c, x - c) % (2 * math.pi)
                ph = (ang / (2 * math.pi) * 14) % 1.0            # 14 tirets
                return (C_GREEN, 1.0) if ph < 0.58 else ((18, 24, 39), 1.0)
            return (18, 24, 39), 1.0
        if kind == "lck":
            if d < 2: return C_SHUT, 0.6
            return (15, 17, 27), 1.0
        return (0, 0, 0), 0.0
    return s


def dot5(n=10):
    c = n / 2

    def s(x, y):
        d = c - math.hypot(x - c, y - c)
        if d < 0: return (0, 0, 0), 0.0
        if d < 1.2: return C_INK5, 1.0
        return mix((140, 236, 176), C_GREEN, (y / n)), 1.0
    return s


def pill5(w, h, border, fill=C_INK5, fill_a=1.0):
    """Pastille (capsule) : fond, filet d'1 u de la couleur de l'etat."""
    def s(x, y):
        d = sd_rrect(x, y, w, h, h / 2)
        if d > 0: return (0, 0, 0), 0.0
        if d > -1.1: return border, 1.0
        return fill, fill_a
    return s


def rbox(w, h, r, fill_top, fill_bottom, fill_a, border=None, border_a=1.0):
    """Rectangle arrondi pour 9 tranches : degrade vertical, filet optionnel."""
    def s(x, y):
        d = sd_rrect(x, y, w, h, r)
        if d > 0: return (0, 0, 0), 0.0
        if border is not None and d > -1.1: return border, border_a
        return mix(fill_top, fill_bottom, y / h), fill_a
    return s


def shadow5(w, h, m):
    """Ombre portee douce autour d'un rectangle w x h (marge m de chaque cote, deja comprise dans w x h)."""
    def s(x, y):
        d = sd_rrect(x - m, y - m + 3, w - 2 * m, h - 2 * m, 10)
        if d <= 0: return (0, 0, 0), 0.0                    # sous l'info-bulle : rien (elle est opaque)
        return (0, 0, 0), 0.6 * math.exp(-(d / (m * 0.45)) ** 2)
    return s


def medal5(sz=150):
    """Medaillon central : disque sombre (l'anneau exterieur de 6 u est laisse a la CircularProgressBar), filet d'or fin."""
    c = sz / 2

    def s(x, y):
        r = math.hypot(x - c, y - c)
        d = c - r
        if d < 6.3: return (0, 0, 0), 0.0
        if d < 7.3: return C_INK5, 1.0
        if 13 <= d < 14: return C_GOLD, 0.35
        return mix((30, 35, 56), (12, 14, 25), (r / c) ** 1.4), 1.0
    return s


def medal_mask(sz=150):
    c = sz / 2

    def s(x, y):
        d = c - math.hypot(x - c, y - c)
        return ((255, 255, 255), 1.0) if 0 <= d < 6 else ((0, 0, 0), 0.0)
    return s


def check5(n=10):
    """Coche d'or (palier ouvert)."""
    a, b, e = (1.6, 5.4), (4.0, 7.8), (8.6, 2.2)

    def s(x, y):
        d = min(_seg(x, y, *a, *b), _seg(x, y, *b, *e))
        return (C_GOLD, 1.0) if d < 0.85 else (C_GOLD, max(0.0, 1.0 - (d - 0.85) * 2.5))
    return s


def hatch5(w, h):
    """Points a placer : hachures vertes en biais (periode 6 u)."""
    def s(x, y):
        x, y = x * K, y * K                                  # rendue a 1 px par unite (render divise par K)
        ph = ((x + y) % 6) / 6
        return C_GREEN, (0.95 if ph < 0.5 else 0.38)
    return s


def halo5(sz):
    """Halo dore central de la maquette : rgba(227,173,69,.14) au centre -> 0 au bord (etire sur ~1100 u)."""
    c = sz / 2

    def s(x, y):
        r = math.hypot(x - c, y - c) / c
        if r >= 1: return (0, 0, 0), 0.0
        return C_GOLD, 0.14 * (1 - r) ** 1.6
    return s


def main():
    total = 0
    n = TREE_SZ * K
    total += save("TlTreeIcon", render(tree_icon(), n=n, ss=3), n=n)                       # bouton de l'onglet Classes
    total += save("TlColBg", render(col_bg(48, (17, 22, 34), (8, 10, 16), (44, 53, 78), 0.78), n=48 * K), n=48 * K)
    total += save("TlColBgOn", render(col_bg(48, (44, 33, 14), (14, 11, 8), (150, 112, 48), 0.78), n=48 * K), n=48 * K)
    g = U + 26
    total += save("TlGlow", render(glow(g), n=g * K), n=g * K)                              # halo (rang max, medaillon)
    total += save("TlRadial", render(halo5(64), n=64 * K, ss=2), n=64 * K)
    nn = N5 * K
    for name, kind in (("TlNMax", "max"), ("TlNLrn", "lrn"), ("TlNAvl", "avl"), ("TlNLck", "lck"),
                       ("TlNVeil", "veil"), ("TlNHover", "hover"), ("TlArcMask", "mask")):
        total += save(name, render(node5(kind), n=nn, ss=3), n=nn)
    total += save("TlDot", render(dot5(10), n=10 * K, ss=3), n=10 * K)
    pw, ph = 30, 16
    for name, col in (("TlPillG", C_GOLD), ("TlPillC", C_CREAM), ("TlPillV", C_GREEN)):
        total += save(name, render(pill5(pw, ph, col), n=pw * K, h=ph * K, ss=3), n=pw * K, h=ph * K)
    total += save("TlPillAvail", render(pill5(40, 26, C_GREEN, (21, 52, 40), 1.0), n=40 * K, h=26 * K, ss=3), n=40 * K, h=26 * K)
    total += save("TlTag", render(pill5(20, 20, (40, 44, 64), (13, 15, 27), 1.0), n=20 * K, h=20 * K, ss=3), n=20 * K, h=20 * K)
    total += save("TlMedal", render(medal5(150), n=150 * K, ss=2), n=150 * K)
    total += save("TlMedalMask", render(medal_mask(150), n=150 * K, ss=2), n=150 * K)
    total += save("TlCheck", render(check5(10), n=10 * K, ss=3), n=10 * K)
    total += save("TlCard", render(rbox(32, 32, 10, (9, 11, 21), (9, 11, 21), 0.82, (255, 255, 255), 0.06), n=32 * K, ss=3), n=32 * K)
    total += save("TlTip", render(rbox(40, 40, 10, (24, 27, 44), (15, 17, 29), 1.0, C_GOLD, 0.5), n=40 * K, ss=3), n=40 * K)
    total += save("TlTipShadow", render(shadow5(64, 64, 16), n=64 * K, ss=2), n=64 * K)
    total += save("TlBtnReset", render(rbox(32, 32, 7, (20, 26, 51), (20, 26, 51), 1.0, (58, 66, 112)), n=32 * K, ss=3), n=32 * K)
    total += save("TlBtnResetHover", render(rbox(32, 32, 7, (30, 38, 72), (26, 33, 62), 1.0, (88, 98, 152)), n=32 * K, ss=3), n=32 * K)
    total += save("TlBtnClose", render(rbox(32, 46, 7, (233, 190, 92), (184, 134, 47), 1.0, (120, 84, 26)), n=32 * K, h=46 * K, ss=3), n=32 * K, h=46 * K)
    total += save("TlBtnCloseHover", render(rbox(32, 46, 7, (246, 210, 126), (205, 154, 62), 1.0, (140, 100, 34)), n=32 * K, h=46 * K, ss=3), n=32 * K, h=46 * K)
    total += save("TlBarGold", render(rbox(8, 10, 0.01, C_GOLD_L, C_GOLD, 1.0), n=8 * K, h=10 * K, ss=1), n=8 * K, h=10 * K)
    hw, hh = 428, 10                                                     # hachures a la taille de la barre (1 px / u)
    img = render(hatch5(hw, hh), n=hw, ss=2, h=hh)
    png.write(os.path.join(OUT, "TlHatch.png"), hw, hh, img); total += hw * hh
    print(f"Textures de l'arbre de talents ecrites ({total / 1e6:.3f} Mpx)")


if __name__ == "__main__":
    main()
