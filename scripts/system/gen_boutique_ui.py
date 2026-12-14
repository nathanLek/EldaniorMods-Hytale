"""Boutique du menu systeme et icone d'inventaire de la barre du haut.

v1 (2026-12-02) : « a la place d'Inventaire (c'est un bouton seulement admin !) transforme l'inventaire en icone a cote des
notifications et a la place d'Inventaire cree un bouton Boutique afin de proposer des items et cosmetics (en developpement) ».

v2 (2026-12-03, capture « STORE » d'une boutique de MMO) : « retravaille notre vue shop voici ce que j'aimerais bien ».
Mise en page reprise de la capture, a l'identite Eldanior (or sur bleu nuit) :
  - barre des categories a icones (En vedette, Lots, Cosmetiques, Familiers, Montures, Objets), onglet actif dore souligne,
    bourse (pieces portees) et champ de recherche a droite, filet d'or dessous ;
  - grande vitrine « en vedette » : modele 3D (ItemPreviewComponent, portraits Eldanior_Visage_* des creatures) au centre,
    declinaisons voisines a gauche et a droite, embleme en filigrane ; a droite : badge de rarete, nom, description,
    pastilles de couleur cliquables (une par declinaison), prix « toutes » / « l'unite » + economie, boutons Acheter
    une / Acheter toutes / Voir les details, avis (ce qui manque), carrousel (fleches + points) ;
  - « Egalement en vedette » : cartes 3D sur fond de rarete (badge de type, economie ou Nouveau, nom, prix, pastilles,
    prix a l'unite), 4 par rangee, 3 rangees (le contenu defile : pas de pages).
Le catalogue et la logique sont dans gui/tabs/BoutiqueTab (ids #St*). Rien ne s'achete encore (avis « bientot »).

1. Barre du haut de System/SystemPage.ui (partie ecrite a la main, tailles deja grossies) :
   - #NavInventaire devient une icone (sac) apres la cloche, dans #NavInventaireBox, cachee ; le Java la montre aux admins ;
   - a sa place, #NavBoutique : bouton « Boutique » (icone d'echoppe + libelle or) qui ouvre l'onglet Boutique ;
   - #TabBtnBoutique : bouton d'onglet cache (apres #TabBtnAmis), pour SystemScreen.markTab.
2. Panneau #TabBoutique entre les reperes « >>> Boutique » / « <<< Boutique » (apres le panneau Amis).
3. Textures (System/, @2x, ~0,2 Mpx en tout : l'atlas du client est presque plein, voir ui-texture-atlas-limit) :
   IconBag, IconShop (barre du haut), BqSlot (case du Marche), BoutCat0-5 (icones des categories), BoutArrowL/R,
   BoutHeroBg (lueur ambree, etiree), BoutHeroFrame, BoutCard<Rarete> (5 fonds), BoutCardFrame(+Hover), BoutSigil
   (filigrane), BoutBar, BoutTabOn, BoutWallet, BoutBtnBlue/Green/Dark(+Hover), BoutSwSel.

Usage : python3 scripts/system/gen_boutique_ui.py [src/main]
Verifier ensuite : python3 scripts/system/check_ui.py System/SystemPage.ui --java src/main/java/com/eldanior/system/gui/tabs/BoutiqueTab.java=System/SystemPage.ui
"""
import math, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

MAIN = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main")
SYSTEM = os.path.join(MAIN, "resources", "Common", "UI", "Custom", "System")
UI = os.path.join(SYSTEM, "SystemPage.ui")

# = constantes de BoutiqueTab
CATS = ["En vedette", "Lots", "Cosmétiques", "Familiers", "Montures", "Objets"]
CAT_W = [168, 104, 186, 160, 154, 128]       # largeur des onglets (libelles en capitales, police 15 une fois grossie)
CARDS = 12                                   # 3 rangees de 4
PER_ROW = 4
SWATCHES = 8
PACKS = 5                                    # = BoutiqueTab.PACKS (packs d'Eclats)
DOTS = 8
RARITIES = ["Commun", "Rare", "Epique", "Legendaire", "Divin"]   # = BoutiqueTab.Rarity (ordre)

GOLD_L, GOLD, GOLD_D = (255, 226, 150), (232, 179, 79), (122, 84, 30)
SOUNDS = "Sounds: $C.@ButtonSounds"


# =================================================================== outils de dessin
def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def render(w, h, sample, ss=4):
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


def save(name, w, h, img):
    png.write(os.path.join(SYSTEM, name + "@2x.png"), w, h, img)
    return w * h


def circ(x, y, cx, cy, r): return math.hypot(x - cx, y - cy) - r


def box(x, y, cx, cy, hw, hh, r=0.0):
    qx, qy = abs(x - cx) - hw + r, abs(y - cy) - hh + r
    return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r


def seg(x, y, ax, ay, bx, by):
    """Distance au segment [a, b]."""
    vx, vy, wx, wy = bx - ax, by - ay, x - ax, y - ay
    t = max(0.0, min(1.0, (wx * vx + wy * vy) / (vx * vx + vy * vy)))
    return math.hypot(wx - vx * t, wy - vy * t)


def poly(x, y, pts):
    """Distance signee a un polygone (negative dedans)."""
    d = min(seg(x, y, *pts[i], *pts[(i + 1) % len(pts)]) for i in range(len(pts)))
    inside = False
    j = len(pts) - 1
    for i in range(len(pts)):
        xi, yi = pts[i]
        xj, yj = pts[j]
        if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
            inside = not inside
        j = i
    return -d if inside else d


def icon(n, shape, top, bottom, outline=(10, 8, 6), line=2.2, base=52):
    """Meme facture que les icones de la barre (gen_hud_mmo.icon) : degrade vertical, contour sombre, reflet."""
    k = base / n

    def s(px, py):
        x, y = px * k, py * k
        d = shape(x, y)
        if d > line: return (0, 0, 0), 0.0
        if d > 0: return outline, 1.0
        col = mix(top, bottom, y / base)
        if d > -2.2 and (x + y) < base * 0.9: col = mix(col, (255, 255, 255), 0.25)
        return col, 1.0
    return n, n, render(n, n, s)


def carve(d, body, cuts):
    """Traits sombres (coutures) dans une forme : d devient positif le long des traits interieurs."""
    if body < -1.5 and cuts < 0:
        return max(d, -cuts)
    return d


# =================================================================== textures de la barre du haut (v1)
def bag(n=52):
    """Sac a dos (inventaire) : corps arrondi, rabat, poche, bretelle en anse."""
    def sh(x, y):
        body = box(x, y, 26, 31, 15, 16, 6)
        handle = max(abs(circ(x, y, 26, 15, 7)) - 2.4, y - 15)
        d = min(body, handle)
        if body < -1.5:
            seam = max(abs(y - 22) - 0.9, abs(x - 26) - 13)
            pocket = abs(box(x, y, 26, 36, 8, 6, 2)) - 1.0
            d = max(d, -min(seam, pocket))
        return d
    return icon(n, sh, (240, 222, 186), (150, 112, 62))


def shop(n=52):
    """Echoppe : auvent raye festonne, comptoir."""
    def sh(x, y):
        awning = box(x, y, 26, 15, 21, 7, 2)
        scallop = min(circ(x, y, cx, 22, 4.2) for cx in (9, 17.5, 26, 34.5, 43))
        stand = box(x, y, 26, 36, 17, 10, 2)
        door = box(x, y, 26, 40, 5, 6.5, 1)
        return min(min(awning, scallop), max(stand, -door))
    return icon(n, sh, (255, 228, 140), (176, 112, 30))


def slot(u=84):
    """Case d'objet (Marche, gen_marche_ui.py) : carre arrondi bleu nuit, filet acier, lueur au centre."""
    n = 2 * u
    c = n / 2

    def s(px, py):
        d = box(px, py, c, c, c - 1, c - 1, 14)
        if d > 0: return (0, 0, 0), 0.0
        if d > -3: return (5, 7, 11), 1.0
        if d > -6: return (70, 86, 118), 1.0
        g = max(0.0, 1 - math.hypot(px - c, py - c) / (c * 0.95))
        return mix((18, 24, 38), (46, 58, 86), g * g), 1.0
    return n, n, render(n, n, s, ss=2)


# =================================================================== icones des categories (24 u -> 48 px)
CAT_TOP, CAT_BOT = (255, 236, 190), (190, 140, 60)


def cat_star(x, y):
    pts = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5
        r = 22 if i % 2 == 0 else 9.5
        pts.append((26 + r * math.cos(a), 28 + r * math.sin(a)))
    return poly(x, y, pts) - 0.6


def cat_bundle(x, y):
    lid = box(x, y, 26, 17, 21, 5.5, 1.5)
    body = box(x, y, 26, 34, 17, 12, 1.5)
    bow = min(circ(x, y, 19, 8, 4.5), circ(x, y, 33, 8, 4.5))
    d = min(lid, body, bow)
    ribbon = abs(x - 26) - 1.2                                   # ruban vertical (trait sombre)
    gap = abs(y - 23) - 0.9                                      # jointure couvercle / boite
    return carve(d, min(lid, body), min(ribbon, gap))


def cat_kimono(x, y):
    sleeves = poly(x, y, [(4, 17), (17, 9), (35, 9), (48, 17), (44, 27), (36, 24), (36, 46), (16, 46), (16, 24), (8, 27)])
    v = min(seg(x, y, 19, 9, 27, 27), seg(x, y, 33, 9, 25, 30)) - 1.0     # col croise
    belt = abs(y - 32) - 1.6
    return carve(sleeves, sleeves, min(v, max(belt, abs(x - 26) - 10)))


def cat_paw(x, y):
    pad = min(circ(x, y, 26, 36, 10.5), box(x, y, 26, 40, 13, 6, 6))
    toes = min(circ(x, y, 11, 23, 5.2), circ(x, y, 20, 13, 5.4), circ(x, y, 32, 13, 5.4), circ(x, y, 41, 23, 5.2))
    return min(pad, toes)


def cat_horseshoe(x, y):
    arc = max(abs(circ(x, y, 26, 22, 14)) - 5, y - 22)
    legs = min(box(x, y, 12, 33, 5, 11, 2), box(x, y, 40, 33, 5, 11, 2))
    d = min(arc, legs)
    holes = min(circ(x, y, hx, hy, 1.4) for hx, hy in ((12, 30), (12, 38), (40, 30), (40, 38), (17, 13), (35, 13)))
    return carve(d, d, holes)


def cat_potion(x, y):
    body = circ(x, y, 26, 34, 14)
    neck = box(x, y, 26, 16, 5, 6)
    cork = box(x, y, 26, 8, 6.5, 3, 1)
    d = min(body, neck, cork)
    level = max(abs(y - 30) - 0.9, abs(x - 26) - 12)
    return carve(d, body, level)


CAT_SHAPES = [cat_star, cat_bundle, cat_kimono, cat_paw, cat_horseshoe, cat_potion]


def arrow(right, n=32):
    def s(px, py):
        x, y = px / n * 32, py / n * 32
        if not right: x = 32 - x
        d = min(seg(x, y, 12, 8, 21, 16), seg(x, y, 21, 16, 12, 24)) - 2.2
        if d > 0.8: return (0, 0, 0), 0.0
        return (236, 214, 160), 1.0 if d < 0 else 1 - d / 0.8
    return n, n, render(n, n, s)


# =================================================================== fonds et cadres
def hero_bg(w=512, h=116):
    """Vitrine : large lueur ambree a gauche (sous le modele), brun chaud vers la droite, sol plus clair, vignette."""
    def s(px, py):
        u, v = px / w, py / h
        base = mix((64, 42, 24), (30, 22, 18), u ** 0.9)
        base = mix(base, (16, 14, 18), max(0.0, u - 0.7) * 1.6)
        dx, dy = (px - w * 0.25) / h, (py - h * 0.56) / h
        g = math.exp(-(dx * dx * 0.22 + dy * dy * 0.9) / 0.22)
        col = mix(base, (222, 156, 88), g * 0.9)
        floor = max(0.0, v - 0.7) / 0.3
        col = mix(col, (168, 116, 70), floor * 0.3 * max(0.0, 1 - u * 1.4))
        col = mix(col, (6, 6, 10), max(0.0, 0.12 - min(py, h - py) / h) * 2.0)
        return col, 1.0
    return w, h, render(w, h, s, ss=1)


CARD_PAL = {   # lueur, milieu, bas
    "Commun": ((128, 142, 164), (52, 60, 78), (20, 24, 34)),
    "Rare": ((92, 156, 236), (32, 58, 112), (12, 20, 42)),
    "Epique": ((176, 116, 236), (76, 44, 134), (24, 16, 48)),
    "Legendaire": ((242, 170, 84), (118, 68, 30), (36, 22, 14)),
    "Divin": ((255, 228, 140), (138, 108, 40), (40, 32, 14)),
}


def card_bg(rarity, w=120, h=150):
    glow, mid, low = CARD_PAL[rarity]

    def s(px, py):
        v = py / h
        col = mix(mid, low, v ** 1.3)
        dx, dy = (px - w * 0.5) / w, (py - h * 0.66) / h
        g = math.exp(-(dx * dx * 1.4 + dy * dy * 3.0) / 0.12)
        col = mix(col, glow, g * 0.7)
        col = mix(col, (12, 15, 24), max(0.0, v - 0.72) / 0.28)        # fondu vers le fond des cartes (BoutCardFrame)
        return col, 1.0
    return w, h, render(w, h, s, ss=1)


def sigil(n=160):
    """Filigrane : losange d'Eldanior (contour, losange plein au coeur, fut vertical qui le traverse), noir translucide."""
    def s(px, py):
        x, y = px / n * 100, py / n * 100
        dia = abs(abs(x - 50) + abs(y - 50) - 34) / 1.414 - 3.6
        core = (abs(x - 50) + abs(y - 50) - 11) / 1.414
        stave = box(x, y, 50, 50, 3.2, 47, 1)
        arms = min(seg(x, y, 50, 30, 64, 44), seg(x, y, 50, 30, 36, 44)) - 3.0
        d = min(dia, core, stave, arms)
        if d > 0.8: return (0, 0, 0), 0.0
        a = 0.24 if d < 0 else 0.24 * (1 - d / 0.8)
        return (0, 0, 0), a
    return n, n, render(n, n, s, ss=2)


def frame(n, border_px, line, fill=None, inset=0):
    """Cadre 9 tranches : filet de couleur line (epaisseur border_px) a inset px du bord, centre fill (ou vide)."""
    def s(px, py):
        e = min(px, py, n - px, n - py)
        if e < inset: return (0, 0, 0), 0.0
        if e < inset + border_px: return line, 1.0
        if fill is None: return (0, 0, 0), 0.0
        return fill, 1.0
    return n, n, render(n, n, s, ss=2)


def bar(w=64, h=64):
    def s(px, py):
        e = min(px, py, w - px, h - py)
        if e < 2: return (34, 42, 60), 1.0
        return mix((22, 27, 40), (13, 16, 26), py / h), 1.0
    return w, h, render(w, h, s, ss=1)


def tab_on(w=64, h=88):
    """Onglet actif : brun dore qui s'eclaircit vers le bas, filet d'or de 3 px en bas."""
    def s(px, py):
        if py > h - 5: return GOLD, 1.0
        col = mix((40, 30, 16), (112, 80, 34), (py / h) ** 1.5)
        e = min(px, w - px)
        if e < 2: col = mix(col, (150, 110, 50), 0.6)
        return col, 0.95
    return w, h, render(w, h, s, ss=1)


def button(top, bottom, edge, n=48):
    def s(px, py):
        d = box(px, py, n / 2, n / 2, n / 2 - 0.5, n / 2 - 0.5, 4)
        if d > 0: return (0, 0, 0), 0.0
        if d > -2.5: return edge, 1.0
        col = mix(top, bottom, py / n)
        if py < 6: col = mix(col, (255, 255, 255), 0.12)
        return col, 1.0
    return n, n, render(n, n, s, ss=2)


def lighter(c, k=1.18):
    return tuple(min(255, v * k + 8) for v in c)


BUTTONS = {
    "Blue": ((58, 86, 160), (30, 46, 104), (118, 148, 226)),
    "Green": ((66, 156, 72), (34, 102, 42), (150, 226, 128)),
    "Dark": ((38, 46, 68), (22, 28, 44), (82, 98, 134)),
}


# =================================================================== Eclats (monnaie de la boutique, 2026-12-03)
# Cristal bleu facette serti dans un hexagone d'or, losange d'Eldanior grave. Packs : 1 eclat, pile, bourse, coffre, tresor.
EC_GOLD = ((255, 222, 120), (184, 120, 34))
EC_BLUE = ((96, 178, 244), (22, 62, 150))
WOOD = ((164, 106, 58), (92, 56, 28))
LEATHER = ((176, 124, 74), (100, 64, 34))
INK = (22, 14, 8)


def hexa(x, y, cx, cy, r, sx=1.0):
    """Hexagone (pointe en haut), rayon interieur r ; sx < 1 l'ecrase (piece vue de biais)."""
    px, py = abs((x - cx) / sx), abs(y - cy)
    kx, ky, kz = -0.866025404, 0.5, 0.577350269
    d = min(kx * px + ky * py, 0.0)
    px, py = px - 2 * d * kx, py - 2 * d * ky
    cl = max(-kz * r, min(kz * r, px))
    qx, qy = px - cl, py - r
    return math.hypot(qx, qy) * (1 if qy > 0 else -1)


def rot(x, y, cx, cy, a):
    c, s_ = math.cos(a), math.sin(a)
    dx, dy = x - cx, y - cy
    return cx + dx * c + dy * s_, cy - dx * s_ + dy * c


def coin_layers(cx, cy, r, tilt=0.0, sx=1.0):
    """Couches d'un Eclat : (sdf, couleur) du fond vers le dessus."""
    def T(x, y): return rot(x, y, cx, cy, tilt)

    def edge(x, y):
        x, y = T(x, y)
        return hexa(x, y, cx + r * 0.10 * sx, cy + r * 0.10, r, sx)

    def rim(x, y):
        x, y = T(x, y)
        return hexa(x, y, cx, cy, r, sx)

    def face(x, y):
        x, y = T(x, y)
        return hexa(x, y, cx, cy, r * 0.70, sx)

    def mark(x, y):
        x, y = T(x, y)
        u, v = (x - cx) / sx, y - cy
        dia = abs(abs(u) * 1.25 + abs(v) - r * 0.46) - r * 0.07
        stave = box(u, v, 0, 0, r * 0.06, r * 0.52)
        return min(dia, stave)

    def gold(x, y, top=EC_GOLD[0], bot=EC_GOLD[1]):
        return mix(top, bot, (y - (cy - r)) / (2 * r))

    def blue(x, y):
        xx, yy = T(x, y)
        t = (yy - (cy - r * 0.7)) / (1.4 * r)
        col = mix(EC_BLUE[0], EC_BLUE[1], t)
        if (xx - cx) / sx + (yy - cy) * 0.6 < -r * 0.05: col = mix(col, (190, 230, 255), 0.25)    # facette eclairee
        return col

    return [
        (edge, lambda x, y: gold(x, y, (200, 140, 50), (110, 66, 18))),
        (rim, gold),
        (face, blue),
        (mark, lambda x, y: gold(x, y, (255, 236, 160), (214, 150, 50))),
    ]


def paint(n, layers, unit=100.0, outline=2.2, ss=2):
    """Dessine des couches (sdf en unites 0..unit) : contour sombre puis remplissage, de l'arriere vers l'avant."""
    k = unit / n
    ow = outline * unit / 100.0

    def s(px, py):
        x, y = px * k, py * k
        col, a = (0, 0, 0), 0.0
        for sdf, fill in layers:
            d = sdf(x, y)
            if d > ow: continue
            c = INK if d > 0 else fill(x, y)
            col = c if a == 0 else c                       # couche opaque : recouvre
            a = 1.0
        return col, a
    return n, n, render(n, n, s, ss)


def pouch_layers(cx, cy, r):
    def sack(x, y): return min(circ(x, y, cx, cy + r * 0.18, r * 0.62), box(x, y, cx, cy - r * 0.42, r * 0.26, r * 0.22, r * 0.08))
    def flap(x, y): return poly(x, y, [(cx - r * 0.42, cy - r * 0.70), (cx + r * 0.42, cy - r * 0.70), (cx + r * 0.22, cy - r * 0.48), (cx - r * 0.22, cy - r * 0.48)])
    def tie(x, y): return box(x, y, cx, cy - r * 0.40, r * 0.30, r * 0.06, r * 0.03)
    leather = lambda x, y: mix(LEATHER[0], LEATHER[1], (y - (cy - r)) / (2 * r) + max(0.0, (x - cx) / r) * 0.3)
    return [(sack, leather), (flap, lambda x, y: mix((196, 146, 92), (130, 84, 44), (y - (cy - r)) / r)),
            (tie, lambda x, y: (196, 150, 60))]


def chest_layers(cx, cy, w, h, opened=False):
    """Coffre de bois cercle d'or ; ouvert = couvercle rabattu derriere."""
    top = cy - h * 0.15
    wood = lambda x, y: mix(WOOD[0], WOOD[1], (y - (cy - h)) / (2 * h)) if (int((y - top) / (h * 0.28)) % 2 == 0) else mix((150, 96, 52), (84, 50, 24), (y - (cy - h)) / (2 * h))
    gold = lambda x, y: mix((255, 216, 110), (176, 112, 30), (y - (cy - h)) / (2 * h))

    def body(x, y): return box(x, y, cx, cy + h * 0.30, w, h * 0.48, 2)
    def bands(x, y): return min(box(x, y, cx - w * 0.62, cy + h * 0.30, w * 0.08, h * 0.48), box(x, y, cx + w * 0.62, cy + h * 0.30, w * 0.08, h * 0.48))
    def lock(x, y): return box(x, y, cx, cy + h * 0.02, w * 0.13, h * 0.16, 2)
    if opened:
        def lid(x, y): return poly(x, y, [(cx - w * 1.02, top - h * 0.05), (cx + w * 1.02, top - h * 0.05), (cx + w * 0.86, top - h * 0.80), (cx - w * 0.86, top - h * 0.80)])
        def lid_in(x, y): return poly(x, y, [(cx - w * 0.88, top - h * 0.10), (cx + w * 0.88, top - h * 0.10), (cx + w * 0.76, top - h * 0.70), (cx - w * 0.76, top - h * 0.70)])
        return [(lid, wood), (lid_in, lambda x, y: (60, 34, 16))], [(body, wood), (bands, gold), (lock, gold)]
    R = w * 1.35                                                     # couvercle bombe : calotte de cercle sur un bandeau

    def lid(x, y): return min(box(x, y, cx, top - h * 0.10, w, h * 0.16, 2),
                              max(circ(x, y, cx, top - h * 0.22 - h * 0.42 + R, R), y - (top - h * 0.22), abs(x - cx) - w))
    def lid_band(x, y): return box(x, y, cx, top + h * 0.02, w, h * 0.05)
    return [(lid, wood), (lid_band, gold), (body, wood), (bands, gold), (lock, gold)], []


def heap_layer(cx, cy, w, h):
    """Tas d'or (bosses) qui deborde du coffre."""
    bumps = [(cx + w * dx, cy + h * dy, w * rr) for dx, dy, rr in
             ((-0.55, 0.1, 0.38), (-0.15, -0.15, 0.45), (0.3, -0.05, 0.42), (0.65, 0.15, 0.32), (0.05, 0.2, 0.5))]
    def sdf(x, y): return max(min(circ(x, y, bx, by, br) for bx, by, br in bumps), y - (cy + h * 0.45))
    def fill(x, y):
        col = mix((255, 230, 130), (200, 136, 40), (y - (cy - h * 0.6)) / (h * 1.1))
        if math.sin(x * 0.9) * math.sin(y * 1.1) > 0.82: col = mix(col, (255, 250, 220), 0.6)          # reflets
        return col
    return (sdf, fill)


def glow(color, n=128):
    """Halo rond qui s'efface vers le bord (derriere l'icone du pack)."""
    c = n / 2

    def s_(px, py):
        r = math.hypot(px - c, py - c) / c
        a = max(0.0, 1 - r) ** 2 * 0.55
        return color, a
    return n, n, render(n, n, s_, ss=1)


def step_mark(top, bottom, n=60):
    """Losange des etapes (30 u) : degrade, contour sombre."""
    c = n / 2

    def s_(px, py):
        d = (abs(px - c) + abs(py - c)) - (c - 2)
        if d > 1.5: return (0, 0, 0), 0.0
        if d > -2: return INK, 1.0
        return mix(top, bottom, py / n), 1.0
    return n, n, render(n, n, s_, ss=2)


def pack_art(k, n=224):
    L = []
    if k == 0:
        L = coin_layers(50, 52, 34, tilt=-0.18)
    elif k == 1:
        L = coin_layers(64, 50, 27, tilt=0.15, sx=0.62) + coin_layers(42, 54, 31, tilt=-0.15)
    elif k == 2:
        L = pouch_layers(40, 50, 34)
        for cx, cy, r, t in ((70, 68, 13, 0.3), (84, 56, 10, -0.2), (58, 80, 10, 0.1), (80, 80, 11, -0.4)):
            L += coin_layers(cx, cy, r, tilt=t)
    elif k == 3:
        front, _ = chest_layers(50, 56, 30, 28)
        L = front
        for cx, cy, r, t in ((22, 82, 9, 0.2), (78, 84, 10, -0.3), (64, 90, 8, 0.4), (36, 90, 8, -0.1)):
            L += coin_layers(cx, cy, r, tilt=t)
    else:
        back, front = chest_layers(50, 60, 31, 26, opened=True)
        L = back + [heap_layer(50, 50, 30, 18)]
        for cx, cy, r, t in ((34, 40, 8, 0.3), (60, 36, 9, -0.2), (48, 46, 7, 0.1)):
            L += coin_layers(cx, cy, r, tilt=t)
        L += front
        for cx, cy, r, t in ((16, 84, 9, 0.2), (84, 86, 10, -0.3), (70, 92, 7, 0.4), (28, 92, 7, -0.1)):
            L += coin_layers(cx, cy, r, tilt=t)
    return paint(n, L)


def textures():
    total = 0
    total += save("IconBag", *bag())
    total += save("IconShop", *shop())
    total += save("BqSlot", *slot())
    for i, sh in enumerate(CAT_SHAPES):
        total += save(f"BoutCat{i}", *icon(48, sh, CAT_TOP, CAT_BOT))
    total += save("BoutArrowL", *arrow(False))
    total += save("BoutArrowR", *arrow(True))
    total += save("BoutHeroBg", *hero_bg())
    total += save("BoutHeroFrame", *frame(48, 3, GOLD, inset=1))
    for r in RARITIES:
        total += save(f"BoutCard{r}", *card_bg(r))
    total += save("BoutCardFrame", *frame(32, 2, (56, 68, 94), fill=(12, 15, 24)))
    total += save("BoutCardFrameHover", *frame(32, 2, GOLD, fill=(12, 15, 24)))
    total += save("BoutSigil", *sigil())
    total += save("BoutBar", *bar())
    total += save("BoutTabOn", *tab_on())
    total += save("BoutWallet", *frame(32, 2, (70, 86, 118), fill=(8, 11, 19)))
    for name, (top, bottom, edge) in BUTTONS.items():
        total += save(f"BoutBtn{name}", *button(top, bottom, edge))
        total += save(f"BoutBtn{name}Hover", *button(lighter(top), lighter(bottom), lighter(edge, 1.1)))
    total += save("BoutSwSel", *frame(32, 3, GOLD_L))
    total += save("BoutEclat", *paint(64, coin_layers(50, 50, 40), outline=4))
    for k in range(5):
        total += save(f"BoutPack{k}", *pack_art(k))
    total += save("BoutRcGlow", *glow((120, 180, 255)))
    total += save("BoutStep", *step_mark((120, 132, 156), (70, 80, 102)))
    total += save("BoutStepOn", *step_mark(GOLD_L, GOLD))
    total += save("BoutBadge", *frame(24, 2, GOLD, fill=(26, 20, 8)))
    total += save("BoutBtnPrice", *button((52, 92, 220), (28, 52, 156), (232, 179, 79)))
    total += save("BoutBtnPriceHover", *button((76, 116, 240), (40, 70, 184), (255, 214, 120)))
    for old in ("BqEmblem", "BqRibbon"):                       # textures de la v1, plus utilisees
        p = os.path.join(SYSTEM, old + "@2x.png")
        if os.path.exists(p): os.remove(p)
    return total


# =================================================================== barre du haut (partie a la main : tailles grossies)
NAV_BOUTIQUE = '''    Button #NavBoutique {
      Anchor: (Width: 160, Height: 38, Top: 7);
      TooltipText: "Boutique : lots, cosmétiques, familiers, montures et objets (en développement)";
      TextTooltipStyle: $C.@DefaultTextTooltipStyle;
      Style: (Default: (Background: (TexturePath: "NavButton.png", Border: 8)), Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
      Group #NavBoutiqueOn { Background: (TexturePath: "NavButtonHover.png", Border: 8); Visible: false; }
      Group { Anchor: (Left: 12, Top: 7, Width: 24, Height: 24); Background: "IconShop.png"; }
      Label {
        Anchor: (Left: 40, Right: 8, Top: 0, Bottom: 0);
        Text: "Boutique";
        Style: (FontSize: 16, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #f2c45e, HorizontalAlignment: Center, VerticalAlignment: Center);
      }
    }
'''

NAV_INVENTAIRE = '''
    Group #NavInventaireBox {
      Anchor: (Width: 50);
      LayoutMode: Left;
      Visible: false;
      Group { Anchor: (Width: 6); }
      Button #NavInventaire {
        Anchor: (Width: 44, Height: 38, Top: 7);
        TooltipText: "Inventaire du jeu (admin). /es inventaire pour que la touche l'ouvre directement.";
        TextTooltipStyle: $C.@DefaultTextTooltipStyle;
        Style: (Default: (Background: (TexturePath: "NavButton.png", Border: 8)), Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
        Group { Anchor: (Left: 9, Top: 6, Width: 26, Height: 26); Background: "IconBag.png"; }
      }
    }
'''

TAB_BTN = '''      Button #TabBtnBoutique {
        Anchor: (Width: 120);
        Visible: false;
        Style: (Default: (Background: #000000(0)), Hovered: (Background: (TexturePath: "NavTabHover.png", Border: 8)), Sounds: $C.@ButtonSounds);

        Group #TabOnBoutique {
          Background: (TexturePath: "NavTabActive.png", Border: 10);
          Visible: false;
          Group { Anchor: (Width: 16, Height: 8, Bottom: -8); Background: "NavNotch.png"; }
        }
        Label #TabLblBoutique {
          Text: "Boutique";
          Style: (FontSize: 16, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #9aa3b5, HorizontalAlignment: Center, VerticalAlignment: Center);
        }
      }
'''


def block_end(s, start):
    """Index juste apres l'accolade fermante du bloc qui s'ouvre a start (premiere « { » apres start)."""
    i = s.index("{", start)
    depth = 0
    while True:
        ch = s[i]
        if ch == '"':
            i = s.index('"', i + 1)
        elif ch == "{":
            depth += 1
        elif ch == "}":
            depth -= 1
            if depth == 0:
                return i + 1
        i += 1


def top_bar(s):
    if "Button #NavBoutique {" not in s:
        a = s.index("    Button #NavInventaire {")
        b = block_end(s, a) + 1
        s = s[:a] + NAV_BOUTIQUE + s[b:]
    else:                                                       # libelle de l'info-bulle (v2)
        s = s.replace('TooltipText: "Boutique : objets et cosmétiques (en développement)";',
                      'TooltipText: "Boutique : lots, cosmétiques, familiers, montures et objets (en développement)";')
    if "Group #NavInventaireBox {" not in s:
        a = s.index("    Button #NavNotifs {")
        b = block_end(s, a) + 1
        s = s[:b] + NAV_INVENTAIRE + s[b:]
    if "#TabBtnBoutique" not in s:
        a = s.index("      Button #TabBtnAmis {")
        b = block_end(s, a) + 1
        s = s[:b] + TAB_BTN + s[b:]
    return s


# =================================================================== panneau Boutique (tailles d'origine, grossies ensuite)
def btn_style(tex):
    return (f'Style: (Default: (Background: (TexturePath: "{tex}.png", Border: 8)), '
            f'Hovered: (Background: (TexturePath: "{tex}Hover.png", Border: 8)), {SOUNDS});')


def label(id_, anchor, size, color, text="", extra="", align="Start"):
    ident = f" #{id_}" if id_ else ""
    t = f' Text: "{text}";' if text else ""
    return (f'Label{ident} {{ Anchor: ({anchor});{t} Style: (FontSize: {size}, TextColor: {color}, '
            f'HorizontalAlignment: {align}, VerticalAlignment: Center{extra}); }}')


BOLD = ", RenderBold: true"
CAPS = ", RenderBold: true, RenderUppercase: true, LetterSpacing: 1"
FIT = ", ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9"


def category_bar(ind):
    tabs = []
    for i, (name, w) in enumerate(zip(CATS, CAT_W)):
        tabs.append(f'''{ind}Button #StCat{i} {{
{ind}  Anchor: (Width: {w}, Height: 54);
{ind}  Style: (Default: (Background: #000000(0)), Hovered: (Background: (TexturePath: "NavTabHover.png", Border: 8)), {SOUNDS});
{ind}  Group #StCatOn{i} {{ Background: (TexturePath: "BoutTabOn.png", Border: 10); Visible: false; }}
{ind}  Group {{ Anchor: (Left: 16, Top: 15, Width: 24, Height: 24); Background: "BoutCat{i}.png"; }}
{ind}  {label(f"StCatLbl{i}", "Left: 46, Right: 10, Top: 0, Bottom: 0", 13, "#c4ccd8", name, CAPS + FIT)}
{ind}}}''')
    return f'''{ind}Group {{
{ind}  Anchor: (Height: 54);
{ind}  LayoutMode: Left;
{ind}  Background: (TexturePath: "BoutBar.png", Border: 8);
{chr(10).join(tabs)}
{ind}  Group {{ FlexWeight: 1; }}
{ind}  Group {{
{ind}    Anchor: (Width: 300, Height: 38, Top: 8);
{ind}    LayoutMode: Left;
{ind}    Background: (TexturePath: "BoutWallet.png", Border: 6);
{ind}    Group {{ Anchor: (Width: 8); }}
{ind}    Group {{ Anchor: (Width: 26, Height: 26, Top: 6); Background: "BoutEclat.png"; }}
{ind}    Group {{ Anchor: (Width: 8); }}
{ind}    {label("StWallet", "Height: 38", 14, "#f2e6c8", "", BOLD + FIT).replace("Anchor: (Height: 38);", "FlexWeight: 1; Anchor: (Height: 38);")}
{ind}    Button #StRecharge {{
{ind}      Anchor: (Width: 150, Height: 32, Top: 3, Right: 3);
{ind}      TooltipText: "Obtenir des Éclats sur la boutique en ligne";
{ind}      TextTooltipStyle: $C.@DefaultTextTooltipStyle;
{ind}      {btn_style("BoutBtnBlue")}
{ind}      {label("", "Left: 10, Right: 34, Top: 0, Bottom: 0", 12, "#ffffff", "Recharger", CAPS + FIT)}
{ind}      Group {{ Anchor: (Right: 4, Top: 3, Width: 26, Height: 26); Background: "BoutPack1.png"; }}
{ind}    }}
{ind}  }}
{ind}  Group {{ Anchor: (Width: 10); }}
{ind}  $C.@TextField #StSearch {{
{ind}    Anchor: (Width: 200, Height: 38, Top: 8);
{ind}    PlaceholderText: "Rechercher dans la boutique...";
{ind}  }}
{ind}  Group {{ Anchor: (Width: 8); }}
{ind}}}
{ind}Group {{ Anchor: (Height: 2); Background: #e8b34f(0.85); }}'''


def hero(ind):
    swatches = []
    for k in range(SWATCHES):
        swatches.append(f'''{ind}        Button #StSw{k} {{
{ind}          Anchor: (Width: 30, Height: 30, Right: 6);
{ind}          Style: (Default: (Background: #000000(0)), Hovered: (Background: #ffffff(0.25)), {SOUNDS});
{ind}          Group #StSwCol{k} {{ Anchor: (Left: 4, Top: 4, Right: 4, Bottom: 4); Background: #888888; }}
{ind}          Group #StSwSel{k} {{ Background: (TexturePath: "BoutSwSel.png", Border: 6); Visible: false; }}
{ind}        }}''')
    dots = []
    for k in range(DOTS):
        dots.append(f'{ind}        Group #StDotOn{k} {{ Anchor: (Width: 24, Height: 4, Top: 13, Right: 6); Background: #e8b34f; Visible: false; }}')
        dots.append(f'{ind}        Group #StDotOff{k} {{ Anchor: (Width: 12, Height: 4, Top: 13, Right: 6); Background: #8a93a6(0.6); Visible: false; }}')
    return f'''{ind}Group #StHero {{
{ind}  Anchor: (Top: 12, Height: 372);
{ind}  Background: "BoutHeroBg.png";
{ind}  Group {{ Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0); Background: (TexturePath: "BoutHeroFrame.png", Border: 8); }}
{ind}  Group {{
{ind}    Anchor: (Left: 3, Right: 3, Top: 3, Bottom: 3);
{ind}    LayoutMode: Left;
{ind}    Group {{
{ind}      Anchor: (Width: 700);
{ind}      Group {{ Anchor: (Left: 190, Top: 30, Width: 320, Height: 320); Background: "BoutSigil.png"; }}
{ind}      Group #StHeroLHost {{ Anchor: (Left: 20, Top: 96, Width: 230, Height: 256); }}
{ind}      Group #StHeroRHost {{ Anchor: (Left: 450, Top: 96, Width: 230, Height: 256); }}
{ind}      Group #StHeroCHost {{ Anchor: (Left: 175, Top: 12, Width: 350, Height: 344); }}
{ind}      {label("StHeroNone", "Left: 175, Top: 12, Width: 350, Height: 344", 40, "#5a4a36", "?", BOLD, "Center").replace("; Style", "; Visible: false; Style")}
{ind}    }}
{ind}    Group {{
{ind}      FlexWeight: 1;
{ind}      LayoutMode: Top;
{ind}      Padding: (Left: 12, Right: 26, Top: 8, Bottom: 10);
{ind}      {label("StKicker", "Height: 18", 10, "#e8b34f", "En vedette", CAPS)}
{ind}      Group {{
{ind}        Anchor: (Top: 4, Height: 26);
{ind}        LayoutMode: Left;
{ind}        Group {{
{ind}          Anchor: (Width: 250, Height: 26);
{ind}          Background: #120d06(0.85);
{ind}          Group {{ Anchor: (Left: 0, Top: 0, Bottom: 0, Width: 3); Background: #e8b34f; }}
{ind}          {label("StBadge", "Left: 12, Right: 8, Top: 0, Bottom: 0", 10, "#f2a93b", "", CAPS + FIT)}
{ind}        }}
{ind}      }}
{ind}      {label("StHeroName", "Top: 4, Height: 48", 34, "#f2c45e", "", ', FontName: "Secondary", RenderBold: true' + FIT)}
{ind}      Label #StHeroDesc {{ Anchor: (Top: 0, Height: 40); Style: (FontSize: 13, TextColor: #d6d0c4, Wrap: true, VerticalAlignment: Center); }}
{ind}      Group #StSwRow {{
{ind}        Anchor: (Top: 8, Height: 30);
{ind}        LayoutMode: Left;
{chr(10).join(swatches)}
{ind}        {label("StSwName", "Width: 200, Height: 30", 13, "#f2e6c8", "", BOLD + FIT)}
{ind}      }}
{ind}      {label("StVarLine", "Top: 4, Height: 18", 9, "#c99a4a", "", CAPS + FIT)}
{ind}      Group {{
{ind}        Anchor: (Top: 8, Height: 44);
{ind}        LayoutMode: Left;
{ind}        Group {{ Anchor: (Width: 32, Height: 32, Top: 6); Background: "BoutEclat.png"; }}
{ind}        Group {{ Anchor: (Width: 8); }}
{ind}        {label("StPAll", "Width: 120, Height: 44", 30, "#f0a35a", "", BOLD + FIT)}
{ind}        {label("StPAllLbl", "Width: 76, Height: 44", 9, "#c4ccd8", "", CAPS + FIT)}
{ind}        Group #StSave {{
{ind}          Anchor: (Width: 96, Height: 22, Top: 11);
{ind}          Background: #1d3a1c(0.95);
{ind}          {label("StSaveLbl", "Left: 0, Right: 0, Top: 0, Bottom: 0", 9, "#8fe07a", "", CAPS + FIT, "Center")}
{ind}        }}
{ind}        Group #StPOneBox {{
{ind}          Anchor: (Width: 260, Height: 44);
{ind}          LayoutMode: Left;
{ind}          Group {{ Anchor: (Width: 18); }}
{ind}          Group {{ Anchor: (Width: 1, Height: 26, Top: 9); Background: #8a93a6(0.4); }}
{ind}          Group {{ Anchor: (Width: 18); }}
{ind}          Group {{ Anchor: (Width: 26, Height: 26, Top: 9); Background: "BoutEclat.png"; }}
{ind}          Group {{ Anchor: (Width: 8); }}
{ind}          {label("StPOne", "Width: 90, Height: 44", 20, "#f2e6c8", "", BOLD + FIT)}
{ind}          {label("StPOneLbl", "Width: 100, Height: 44", 9, "#c4ccd8", "l'unité", CAPS + FIT)}
{ind}        }}
{ind}      }}
{ind}      Group {{
{ind}        Anchor: (Top: 10, Height: 46);
{ind}        LayoutMode: Left;
{ind}        Button #StBuyOne {{
{ind}          Anchor: (Width: 220, Height: 46);
{ind}          {btn_style("BoutBtnBlue")}
{ind}          {label("StBuyOneLbl", "Left: 10, Right: 10, Top: 0, Bottom: 0", 12, "#e9eef7", "", CAPS + FIT, "Center")}
{ind}        }}
{ind}        Group #StBuyGap {{ Anchor: (Width: 10); }}
{ind}        Button #StBuyAll {{
{ind}          Anchor: (Width: 270, Height: 46);
{ind}          {btn_style("BoutBtnGreen")}
{ind}          {label("StBuyAllLbl", "Left: 10, Right: 10, Top: 0, Bottom: 0", 12, "#ffffff", "", CAPS + FIT, "Center")}
{ind}        }}
{ind}        Group {{ Anchor: (Width: 10); }}
{ind}        Button #StDetails {{
{ind}          Anchor: (Width: 180, Height: 46);
{ind}          {btn_style("BoutBtnDark")}
{ind}          {label("StDetailsLbl", "Left: 10, Right: 10, Top: 0, Bottom: 0", 12, "#e9eef7", "Voir les détails", CAPS + FIT, "Center")}
{ind}        }}
{ind}      }}
{ind}      Group {{
{ind}        Anchor: (Top: 8, Height: 30);
{ind}        LayoutMode: Left;
{ind}        Label #StNotice {{ FlexWeight: 1; Anchor: (Height: 30); Style: (FontSize: 11, TextColor: #a8a294, VerticalAlignment: Center{FIT}); }}
{ind}      Group #StCarousel {{
{ind}        Anchor: (Width: 280, Height: 30);
{ind}        LayoutMode: Left;
{ind}        Group {{ FlexWeight: 1; }}
{ind}        Button #StPrev {{
{ind}          Anchor: (Width: 30, Height: 30, Right: 12);
{ind}          {btn_style("BoutBtnDark")}
{ind}          Group {{ Anchor: (Left: 7, Top: 7, Width: 16, Height: 16); Background: "BoutArrowL.png"; }}
{ind}        }}
{chr(10).join(dots)}
{ind}        Button #StNext {{
{ind}          Anchor: (Width: 30, Height: 30, Left: 6);
{ind}          {btn_style("BoutBtnDark")}
{ind}          Group {{ Anchor: (Left: 7, Top: 7, Width: 16, Height: 16); Background: "BoutArrowR.png"; }}
{ind}        }}
{ind}      }}
{ind}      }}
{ind}    }}
{ind}  }}
{ind}}}
{ind}Group #StDetailsBox {{
{ind}  Anchor: (Top: 10, Height: 118);
{ind}  LayoutMode: Top;
{ind}  Visible: false;
{ind}  Padding: (Horizontal: 18, Vertical: 12);
{ind}  Background: (TexturePath: "ApCard.png", Border: 12);
{ind}  {label("StDetailsTitle", "Height: 20", 11, "#e8b34f", "Détails", CAPS)}
{ind}  Label #StDetailsText {{ Anchor: (Top: 4, Height: 70); Style: (FontSize: 13, TextColor: #c4ccd8, Wrap: true, VerticalAlignment: Start); }}
{ind}}}'''


def card(i, ind):
    bgs = "\n".join(f'{ind}  Group #StBg{i}R{k} {{ Anchor: (Left: 2, Right: 2, Top: 2, Height: 232); Background: "BoutCard{r}.png"; Visible: false; }}'
                    for k, r in enumerate(RARITIES))
    sw = "\n".join(f'{ind}      Group #StC{i}Sw{k} {{ Anchor: (Width: 15, Height: 15, Top: 6, Right: 5); Background: #888888; Visible: false; }}'
                   for k in range(SWATCHES))
    return f'''{ind}Button #StCard{i} {{
{ind}  FlexWeight: 1;
{ind}  Visible: false;
{ind}  Style: (Default: (Background: (TexturePath: "BoutCardFrame.png", Border: 6)), Hovered: (Background: (TexturePath: "BoutCardFrameHover.png", Border: 6)), {SOUNDS});
{bgs}
{ind}  Group {{ Anchor: (Left: 70, Top: 30, Width: 200, Height: 200); Background: "BoutSigil.png"; }}
{ind}  Group #StCardModel{i}Host {{ Anchor: (Left: 10, Right: 10, Top: 34, Height: 196); }}
{ind}  Group {{
{ind}    Anchor: (Left: 10, Top: 10, Width: 170, Height: 20);
{ind}    Background: #0c0f18(0.82);
{ind}    {label(f"StCardType{i}", "Left: 8, Right: 6, Top: 0, Bottom: 0", 8, "#c58cff", "", CAPS + FIT)}
{ind}  }}
{ind}  Group #StCardFlag{i} {{
{ind}    Anchor: (Right: 10, Top: 10, Width: 92, Height: 20);
{ind}    Background: #0c0f18(0.82);
{ind}    Visible: false;
{ind}    {label(f"StCardFlagLbl{i}", "Left: 4, Right: 4, Top: 0, Bottom: 0", 8, "#8fe07a", "", CAPS + FIT, "Center")}
{ind}  }}
{ind}  Group {{
{ind}    Anchor: (Left: 2, Right: 2, Bottom: 2, Height: 80);
{ind}    LayoutMode: Top;
{ind}    Padding: (Horizontal: 12, Top: 8);
{ind}    Background: #0c1019(0.96);
{ind}    Group {{
{ind}      Anchor: (Height: 28);
{ind}      LayoutMode: Left;
{ind}      Label #StCardName{i} {{ FlexWeight: 1; Anchor: (Height: 28); Style: (FontSize: 14, TextColor: #f2f4f8, VerticalAlignment: Center{BOLD}{FIT}); }}
{ind}      {label(f"StCardCount{i}", "Width: 52, Height: 28", 8, "#a9b1c2", "", CAPS + FIT, "End")}
{ind}      Group {{ Anchor: (Width: 6); }}
{ind}      Group {{ Anchor: (Width: 22, Height: 22, Top: 3); Background: "BoutEclat.png"; }}
{ind}      Group {{ Anchor: (Width: 4); }}
{ind}      {label(f"StCardPrice{i}", "Width: 64, Height: 28", 16, "#f0a35a", "", BOLD + FIT)}
{ind}    }}
{ind}    Group {{
{ind}      Anchor: (Top: 4, Height: 26);
{ind}      LayoutMode: Left;
{sw}
{ind}      {label(f"StCardSub{i}", "Width: 150, Height: 26", 9, "#a9b1c2", "", CAPS + FIT)}
{ind}      Group {{ FlexWeight: 1; }}
{ind}      Group #StCardEachCoin{i} {{ Anchor: (Width: 18, Height: 18, Top: 4); Background: "BoutEclat.png"; }}
{ind}      Group {{ Anchor: (Width: 4); }}
{ind}      {label(f"StCardEach{i}", "Width: 112, Height: 26", 10, "#f2e6c8", "", BOLD + FIT)}
{ind}    }}
{ind}  }}
{ind}}}
{ind}Group #StGhost{i} {{ FlexWeight: 1; }}'''


def grid(ind):
    rows = []
    for r in range(CARDS // PER_ROW):
        cells = []
        for c in range(PER_ROW):
            if c: cells.append(f"{ind}  Group {{ Anchor: (Width: 14); }}")
            cells.append(card(r * PER_ROW + c, ind + "  "))
        rows.append(f'''{ind}Group #StRow{r} {{
{ind}  Anchor: (Top: {12 if r == 0 else 14}, Height: 318);
{ind}  LayoutMode: Left;
{ind}  Visible: false;
{chr(10).join(cells)}
{ind}}}''')
    return "\n".join(rows)


def boutique():
    ind = "        "
    return f'''                    // >>> Boutique (scripts/system/gen_boutique_ui.py : modifier le script, pas ce bloc)
                    Group #TabBoutique {{
        LayoutMode: Top;
        Visible: false;
        Padding: (Horizontal: 4, Top: 2, Bottom: 10);

{category_bar(ind)}
{hero(ind)}
        Group {{
          Anchor: (Top: 18, Height: 22);
          LayoutMode: Left;
          {label("StGridTitle", "Width: 420, Height: 22", 11, "#e8b34f", "Également en vedette", CAPS.replace("LetterSpacing: 1", "LetterSpacing: 2") + FIT)}
          Group {{ Anchor: (Width: 6, Height: 6, Top: 8); Background: #e8b34f; }}
          Group {{ Anchor: (Width: 12); }}
          Group {{ FlexWeight: 1; Anchor: (Height: 1, Top: 11); Background: #e8b34f(0.22); }}
        }}
        {label("StEmpty", "Top: 18, Height: 40", 13, "#8a93a6", "", "", "Center").replace("; Style", "; Visible: false; Style")}
{grid(ind)}
                    }}
                    // <<< Boutique
'''


def modal_head(ind, close_id):
    return f"""{ind}Group {{
{ind}  Anchor: (Height: 46);
{ind}  Background: (TexturePath: "CardHead.png", Border: 8);
{ind}  Group {{ Anchor: (Top: -6, Width: 16, Height: 12); Background: "CardOrn.png"; }}
{ind}  Group {{ Anchor: (Left: 120, Right: 120, Top: 22, Height: 1); Background: #e8b34f(0.18); }}
{ind}  Group {{
{ind}    Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0);
{ind}    LayoutMode: Center;
{ind}    Group {{
{ind}      Anchor: (Width: 300, Height: 46);
{ind}      Background: (TexturePath: "CardHead.png", Border: 8);
{ind}      {label("", "Left: 0, Right: 0, Top: 0, Bottom: 0", 15, "#f2e6c8", "Obtenir des Éclats", CAPS.replace("LetterSpacing: 1", "LetterSpacing: 2"), "Center")}
{ind}    }}
{ind}  }}
{ind}  Button #{close_id} {{
{ind}    Anchor: (Right: 8, Top: 9, Width: 28, Height: 28);
{ind}    {btn_style("BoutBtnDark")}
{ind}    {label("", "Left: 0, Right: 0, Top: 0, Bottom: 0", 13, "#e9eef7", "X", BOLD, "Center")}
{ind}  }}
{ind}}}"""


STEPS = ["Choisissez un pack", "Payez sur la boutique en ligne", "Vos Éclats arrivent en jeu"]


def steps(ind, prefix, width):
    """Bandeau des 3 etapes : losange numerote + libelle, filets entre les etapes. #<prefix>On<k> = etape allumee."""
    out = []
    for k, text in enumerate(STEPS):
        if k: out.append(f"{ind}    Group {{ Anchor: (Width: 40, Height: 1, Top: 15); Background: #8a93a6(0.35); }}")
        out.append(f"""{ind}    Group {{
{ind}      Anchor: (Width: {width}, Height: 32);
{ind}      LayoutMode: Left;
{ind}      Group {{
{ind}        Anchor: (Width: 30, Height: 30, Top: 1);
{ind}        Group {{ Background: "BoutStep.png"; }}
{ind}        Group #{prefix}On{k} {{ Background: "BoutStepOn.png"; Visible: false; }}
{ind}        {label("", "Left: 0, Right: 0, Top: 0, Bottom: 0", 11, "#1a1206", str(k + 1), BOLD, "Center")}
{ind}      }}
{ind}      Group {{ Anchor: (Width: 10); }}
{ind}      {label(f"{prefix}Lbl{k}", "Width: " + str(width - 40) + ", Height: 32", 11, "#c4ccd8", text, BOLD + FIT)}
{ind}    }}""")
    return f"""{ind}Group {{
{ind}  Anchor: (Top: 14, Height: 32);
{ind}  LayoutMode: Center;
{ind}  Group {{
{ind}    Anchor: (Width: {3 * width + 80}, Height: 32);
{ind}    LayoutMode: Left;
{chr(10).join(out)}
{ind}  }}
{ind}}}"""


def pack_card(k, ind):
    return f"""{ind}Button #StRcCard{k} {{
{ind}  FlexWeight: 1;
{ind}  Style: (Default: (Background: (TexturePath: "BoutCardFrame.png", Border: 6)), Hovered: (Background: (TexturePath: "BoutCardFrameHover.png", Border: 6)), {SOUNDS});
{ind}  Group #StRcBest{k} {{ Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0); Background: (TexturePath: "BoutCardFrameHover.png", Border: 6); Visible: false; }}
{ind}  Group {{ Anchor: (Left: 2, Right: 2, Top: 2, Height: 170); Background: "BoutCardRare.png"; }}
{ind}  Group #StRcBestBg{k} {{ Anchor: (Left: 2, Right: 2, Top: 2, Height: 170); Background: "BoutCardLegendaire.png"; Visible: false; }}
{ind}  Group {{
{ind}    Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0);
{ind}    LayoutMode: Top;
{ind}    Padding: (Horizontal: 14, Top: 22, Bottom: 14);
{ind}    Group {{
{ind}      Anchor: (Height: 124);
{ind}      LayoutMode: Center;
{ind}      Group {{
{ind}        Anchor: (Width: 124, Height: 124);
{ind}        Group {{ Anchor: (Left: 6, Top: 6, Width: 112, Height: 112); Background: "BoutPack{k}.png"; }}
{ind}      }}
{ind}    }}
{ind}    {label(f"StRcAmount{k}", "Top: 8, Height: 34", 26, "#f2c45e", "", BOLD + FIT, "Center")}
{ind}    {label(f"StRcBonus{k}", "Height: 18", 9, "#8fe07a", "", CAPS + FIT, "Center")}
{ind}    {label("", "Height: 16", 9, "#a9b1c2", "Éclats", CAPS.replace("LetterSpacing: 1", "LetterSpacing: 2"), "Center")}
{ind}    Label #StRcDesc{k} {{ Anchor: (Top: 10, Height: 34); Style: (FontSize: 11, TextColor: #c4ccd8, Wrap: true, HorizontalAlignment: Center, VerticalAlignment: Center); }}
{ind}    {label(f"StRcAfford{k}", "Top: 4, Height: 30", 9, "#c99a4a", "", CAPS + FIT, "Center").replace(", ShrinkTextToFit: true", ", Wrap: true, ShrinkTextToFit: true")}
{ind}    Group {{ FlexWeight: 1; }}
{ind}    Group {{
{ind}      Anchor: (Height: 40);
{ind}      Background: (TexturePath: "BoutBtnPrice.png", Border: 8);
{ind}      {label(f"StRcPrice{k}", "Left: 6, Right: 6, Top: 0, Bottom: 0", 16, "#ffffff", "", BOLD + FIT, "Center")}
{ind}    }}
{ind}  }}
{ind}  Group #StRcBadge{k} {{
{ind}    Anchor: (Top: -11, Width: 150, Height: 22);
{ind}    Background: (TexturePath: "BoutBadge.png", Border: 6);
{ind}    Visible: false;
{ind}    {label(f"StRcBadgeLbl{k}", "Left: 6, Right: 6, Top: 0, Bottom: 0", 8, "#f2c45e", "", CAPS + FIT, "Center")}
{ind}  }}
{ind}}}"""


def recharge():
    ind = "          "
    cards = []
    for k in range(PACKS):
        if k: cards.append(f"{ind}    Group #StRcGap{k} {{ Anchor: (Width: 16); }}")
        cards.append(pack_card(k, ind + "    "))
    icons = "\n".join(f'{ind}      Group #StRcPayIcon{k} {{ Anchor: (Left: 14, Top: 14, Width: 132, Height: 132); Background: "BoutPack{k}.png"; Visible: false; }}'
                      for k in range(PACKS))
    return f"""  // >>> Recharge (scripts/system/gen_boutique_ui.py : fenetres « Obtenir des Eclats » de la Boutique, au-dessus de tout)
  Group #StModal {{
    Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0);
    Visible: false;
    Group {{ Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0); Background: #04060b(0.84); }}
    Group {{
      Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0);
      LayoutMode: Middle;
      Group #StRcPacks {{
        Anchor: (Height: 600);
        LayoutMode: Center;
        Group {{
          Anchor: (Width: 1160, Height: 600);
          LayoutMode: Top;
          Background: (TexturePath: "CardBody.png", Border: 8);
{modal_head(ind, "StRcClose")}
          Group {{
            Anchor: (Top: 18, Height: 44);
            LayoutMode: Center;
            Group {{
              Anchor: (Width: 380, Height: 44);
              LayoutMode: Left;
              Background: (TexturePath: "BoutWallet.png", Border: 6);
              Group {{ Anchor: (Width: 18); }}
              {label("", "Width: 150, Height: 44", 10, "#a9b1c2", "Votre solde", CAPS)}
              Group {{ Anchor: (Width: 30, Height: 30, Top: 7); Background: "BoutEclat.png"; }}
              Group {{ Anchor: (Width: 10); }}
              {label("StRcBalance", "Width: 160, Height: 44", 22, "#f2e6c8", "", BOLD + FIT)}
            }}
          }}
{steps(ind, "StRcStep", 250)}
          Group {{
            Anchor: (Top: 26, Height: 360);
            LayoutMode: Left;
            Padding: (Horizontal: 30);
{chr(10).join(cards)}
          }}
          {label("StRcFoot", "Top: 16, Height: 20", 10, "#8a93a6", "Paiement sur la boutique en ligne d'Eldanior, jamais en jeu. Vos Éclats arrivent dès le paiement reçu, même si vous êtes hors ligne.", FIT, "Center")}
        }}
      }}
      Group #StRcPay {{
        Anchor: (Height: 620);
        LayoutMode: Center;
        Visible: false;
        Group {{
          Anchor: (Width: 460, Height: 620);
          LayoutMode: Top;
          Background: (TexturePath: "CardBody.png", Border: 8);
{modal_head(ind, "StRcClose2")}
          Group {{
            Anchor: (Top: 16, Height: 160);
            LayoutMode: Center;
            Group {{
              Anchor: (Width: 160, Height: 160);
              Group {{ Background: "BoutRcGlow.png"; }}
{icons}
            }}
          }}
          {label("StRcPayName", "Top: 8, Height: 30", 19, "#f2c45e", "", BOLD + FIT, "Center")}
          {label("StRcPayBonus", "Height: 18", 9, "#8fe07a", "", CAPS + FIT, "Center")}
          Group {{
            Anchor: (Top: 8, Height: 40);
            Padding: (Horizontal: 28);
            Label #StRcPayHint {{ Style: (FontSize: 11, TextColor: #c4ccd8, Wrap: true, HorizontalAlignment: Center, VerticalAlignment: Center); }}
          }}
          Group {{
            Anchor: (Top: 10, Height: 34);
            LayoutMode: Left;
            Padding: (Horizontal: 28);
            Label {{ FlexWeight: 1; Anchor: (Height: 34); Text: "Prix"; Style: (FontSize: 10, TextColor: #a9b1c2, VerticalAlignment: Center{CAPS}); }}
            {label("StRcPayPrice", "Width: 180, Height: 34", 20, "#f2c45e", "", BOLD + FIT, "End")}
          }}
          Group {{ Anchor: (Top: 4, Height: 1); Padding: (Horizontal: 28); Group {{ Background: #8a93a6(0.25); }} }}
          Group #StRcPayUrlBox {{
            Anchor: (Top: 12, Height: 38);
            LayoutMode: Left;
            Padding: (Horizontal: 28);
            $C.@TextField #StRcPayUrl {{ FlexWeight: 1; Anchor: (Height: 38); }}
          }}
          {label("StRcPayChat", "Top: 4, Height: 18", 10, "#8a93a6", "Le lien est aussi dans votre chat : cliquez-le pour l'ouvrir.", FIT, "Center")}
          Group {{
            Anchor: (Top: 14, Height: 34);
            Padding: (Horizontal: 28);
            Group #StRcWait {{
              Background: #0c1019(0.9);
              {label("StRcWaitLbl", "Left: 10, Right: 10, Top: 0, Bottom: 0", 11, "#a8a294", "En attente du paiement…", BOLD + FIT, "Center")}
            }}
            Group #StRcDoneBox {{
              Background: #1d3a1c(0.95);
              Visible: false;
              {label("StRcDoneLbl", "Left: 10, Right: 10, Top: 0, Bottom: 0", 12, "#8fe07a", "", BOLD + FIT, "Center")}
            }}
          }}
          Group {{ FlexWeight: 1; }}
          Group {{
            Anchor: (Height: 42, Bottom: 20);
            LayoutMode: Left;
            Padding: (Horizontal: 28);
            Button #StRcBack {{
              Anchor: (Width: 130, Height: 42);
              {btn_style("BoutBtnDark")}
              {label("", "Left: 0, Right: 0, Top: 0, Bottom: 0", 12, "#e9eef7", "Retour", CAPS, "Center")}
            }}
            Group {{ Anchor: (Width: 10); }}
            Button #StRcDone {{
              FlexWeight: 1;
              Anchor: (Height: 42);
              {btn_style("BoutBtnDark")}
              Group #StRcDoneOn {{ Background: (TexturePath: "BoutBtnGreen.png", Border: 8); Visible: false; }}
              {label("", "Left: 0, Right: 0, Top: 0, Bottom: 0", 12, "#ffffff", "Terminé", CAPS, "Center")}
            }}
          }}
        }}
      }}
    }}
  }}
  // <<< Recharge
"""


def balanced(s):
    t = re.sub(r'"(\\.|[^"\\])*"', '', s)
    t = re.sub(r'//[^\n]*', '', t)
    return t.count("{") == t.count("}") and t.count("(") == t.count(")")


def main():
    px = textures()
    print(f"textures : {px} px ({px / 1e6:.3f} Mpx)")
    s = open(UI, encoding="utf-8").read()
    s = top_bar(s)
    block = boutique()
    assert balanced(block), "accolades desequilibrees (Boutique)"
    if "// >>> Boutique" in s:
        a = s.index("                    // >>> Boutique")
        end = "                    // <<< Boutique\n"
        b = s.index(end) + len(end)
        s = s[:a] + block + s[b:]
    else:
        end = "                    // <<< Amis\n"
        a = s.index(end) + len(end)
        s = s[:a] + block + s[a:]
    rc = recharge()
    assert balanced(rc), "accolades desequilibrees (Recharge)"
    if "// >>> Recharge" in s:
        a = s.index("  // >>> Recharge")
        end = "  // <<< Recharge\n"
        b = s.index(end) + len(end)
        s = s[:a] + rc + s[b:]
    else:                                                       # derniere accolade du fichier = fin du groupe racine
        a = s.rstrip().rindex("}")
        s = s[:a] + rc + s[a:]
    open(UI, "w", encoding="utf-8").write(s)
    import importlib.util as _ilu  # polices grossies (scripts/system/ui_textes.py)
    spec = _ilu.spec_from_file_location("ui_textes", os.path.join(HERE, "ui_textes.py"))
    ut = _ilu.module_from_spec(spec); spec.loader.exec_module(ut); ut.apply(UI)
    print("ecrit : barre du haut et onglet Boutique de", UI)


if __name__ == "__main__":
    main()
