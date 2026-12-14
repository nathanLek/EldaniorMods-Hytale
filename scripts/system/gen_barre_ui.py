"""Barre du haut du menu systeme, v2 (2026-12-03, capture « OVERVIEW » d'un serveur MMO).

Demande : « ameliore notre header » d'apres la capture. Releves faits sur la capture (1510 x 854 px, 1 px = 1,265 u) :
 - bande pleine bleu nuit (20, 22, 34), filet ardoise (36, 40, 59) en bas puis ombre sombre sous la bande ;
 - onglets en majuscules espacees, gris-bleu (127, 140, 172), separes par de fins traits verticaux ;
 - onglet actif : bloc sombre en haut (double filet creme) qui s'eclaire en or vers le bas, bords plus clairs, bas
   arrondi a liseré d'or vif, pointe sous l'onglet ; texte creme (239, 225, 178) ;
 - a droite : pieces en icones nues, icones sans cadre (trophee, courrier), boite de monnaie bleu nuit a filet d'or
   collee au bouton STORE bleu vif (etincelle + coffre), petite croix encadree.

Ici : embleme Eldanior a gauche (le titre « Eldanior » prenait 150 u), onglets a largeur calculee sur le texte,
pieces, icones Amis / Titres / Notifications (+ sac admin) sans cadre, boite « Banque » (#TopMoney) collee au bouton
Boutique bleu, croix. Memes identifiants qu'avant (SystemScreen, gen_boutique_ui.py, gen_social_ui.py, gen_apercu_ui.py
les trouvent tous) ; seules les couleurs des libelles d'onglet changent dans SystemScreen (TAB_LBL_ON / TAB_LBL_OFF).

Textures neuves (prefixe Tb, ~0,05 Mpx) ; NavBar, NavTabActive... restent pour les sous-onglets des pages.
Le bloc « // >>> Barre » ... « // <<< Barre » de SystemPage.ui est ecrit ici, deja grossi (tailles finales).

Usage : python3 scripts/system/gen_barre_ui.py [src/main/resources]
"""
import math, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main", "resources")
SYSTEM = os.path.join(RES, "Common", "UI", "Custom", "System")
PAGE = os.path.join(SYSTEM, "SystemPage.ui")

BAR_H = 52                       # hauteur de la barre (unites) ; le cadre de gen_menu_ui.py commence a Top: 52
NIGHT = (20, 22, 34)
SLATE = (38, 42, 62)
GOLD_EDGE = (222, 195, 114)
TAB_OFF = "#7f8cac"              # = SystemScreen.TAB_LBL_OFF
TAB_ON = "#efe1b2"               # = SystemScreen.TAB_LBL_ON


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def render(w, h, sample, ss=3):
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
    os.makedirs(SYSTEM, exist_ok=True)
    png.write(os.path.join(SYSTEM, name + "@2x.png"), w, h, img)
    return w * h


def rbox(px, py, w, h, r, inset=0.0):
    """Distance signee a un rectangle arrondi (w x h, rayon r) retreci de inset."""
    hw, hh = w / 2 - inset, h / 2 - inset
    qx, qy = abs(px - w / 2) - hw + r, abs(py - h / 2) - hh + r
    return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r


# =================================================================== textures (2 px par unite)
def tb_bar(n=32):
    """Bande (9 tranches, bord 4) : bleu nuit plein, filet ardoise sur les 2 derniers px."""
    def s(px, py):
        if py >= n - 2: return SLATE, 1.0
        return mix((22, 24, 37), NIGHT, py / n), 1.0
    return n, n, render(n, n, s, ss=1)


def tb_shade(w=8, h=24):
    """Ombre sous la bande (etiree) : noir qui s'efface vers le bas."""
    def s(px, py):
        return (4, 5, 9), 0.6 * (1 - py / h) ** 1.8
    return w, h, render(w, h, s, ss=1)


def tb_tab_on(w=64, h=88):
    """Onglet actif (9 tranches, bord 10 ; tous les details dans les 10 px du bord) : sombre en haut, or en bas,
    double filet creme en haut, bords plus clairs, bas arrondi a liseré d'or vif."""
    r = 6

    def s(px, py):
        # coins du bas arrondis
        if py > h - r:
            for cx in (r, w - r):
                if (px < r and cx == r) or (px > w - r and cx == w - r):
                    if math.hypot(px - cx, py - (h - r)) > r: return (0, 0, 0), 0.0
        t = py / h
        col = mix((34, 31, 36), (160, 120, 60), t ** 1.25)
        side = min(px, w - px)
        if side < 10: col = mix(col, (200, 160, 88), (1 - side / 10) * 0.45 * t)
        if 3 <= py < 4.5: return (238, 224, 178), 0.95
        if 7 <= py < 8.5: return (198, 186, 150), 0.7
        if py > h - 3: return GOLD_EDGE, 1.0
        if py > h - 5: return mix(col, GOLD_EDGE, 0.5), 1.0
        return col, 1.0
    return w, h, render(w, h, s)


def tb_tab_hover(w=64, h=88):
    """Survol d'un onglet : lueur ardoise montant du bas, filet gris-bleu en bas."""
    def s(px, py):
        if py > h - 3: return (127, 140, 172), 0.55
        return (150, 165, 205), 0.13 * (py / h) ** 2
    return w, h, render(w, h, s, ss=1)


def tb_notch(w=32, h=16):
    """Pointe sous l'onglet actif."""
    def s(px, py):
        if py <= h - abs(px - w / 2) * (h / (w / 2)):
            return mix(GOLD_EDGE, (150, 112, 52), py / h), 1.0
        return (0, 0, 0), 0.0
    return w, h, render(w, h, s, ss=4)


def tb_icon_hover(w=88, h=104):
    """Survol / etat allume d'une icone nue (etiree) : halo doux + trait d'or en bas."""
    def s(px, py):
        if py > h - 5 and abs(px - w / 2) < w * 0.32: return (232, 179, 79), 0.9
        d = math.hypot((px - w / 2) / (w / 2), (py - h / 2) / (h / 2))
        return (160, 175, 215), max(0.0, 0.16 * (1 - d))
    return w, h, render(w, h, s, ss=2)


def tb_wallet(n=64):
    """Bourse (9 tranches, bord 8) : capsule bleu nuit arrondie, liseré ardoise, reflet en haut, filet d'or en bas."""
    def s(px, py):
        d = rbox(px, py, n, n, 7)
        if d > 0: return (0, 0, 0), 0.0
        if py >= n - 3 and d < -1: return (204, 162, 84), 1.0
        if d > -2: return (52, 62, 98), 1.0
        if py < 4: return (70, 84, 128), 0.9
        return mix((26, 32, 58), (15, 19, 38), py / n), 1.0
    return n, n, render(n, n, s, ss=3)


def tb_store(hover=False, n=64):
    """Bouton Boutique (9 tranches, bord 8) : bleu vif, reflet vitre en haut, filet d'or interieur, liseré sombre."""
    def s(px, py):
        d = rbox(px, py, n, n, 7)
        if d > 0: return (0, 0, 0), 0.0
        if d > -2: return (10, 18, 48), 1.0
        if d > -3.5: return ((255, 224, 140) if hover else (226, 186, 104)), 0.95
        col = mix((70, 128, 238), (40, 88, 200), py / n)
        if py < n * 0.45: col = mix(col, (150, 196, 255), 0.35 * (1 - py / (n * 0.45)))   # reflet vitre
        if hover: col = tuple(min(255, c * 1.15 + 8) for c in col)
        return col, 1.0
    return n, n, render(n, n, s, ss=3)


def tb_spark(n=36):
    """Etincelle a quatre branches (coin du bouton Boutique)."""
    c = n / 2

    def s(px, py):
        dx, dy = abs(px - c), abs(py - c)
        star = (dx * dy) ** 0.5 + 0.12 * (dx + dy)
        if star < 1.6 and max(dx, dy) < c - 1: return (255, 244, 200), 1.0
        g = math.hypot(dx, dy)
        if g < c * 0.45: return (255, 230, 160), 0.5 * (1 - g / (c * 0.45))
        return (0, 0, 0), 0.0
    return n, n, render(n, n, s, ss=4)


def tb_plus(hover=False, n=52):
    """« + » des Eclats : petite pastille d'or bombee, croix bleu nuit."""
    def s(px, py):
        d = rbox(px, py, n, n, 8)
        if d > 0: return (0, 0, 0), 0.0
        if d > -2: return (60, 40, 12), 1.0
        cx, cy = abs(px - n / 2), abs(py - n / 2)
        if (cx < 3 and cy < 13) or (cy < 3 and cx < 13): return (24, 26, 40), 1.0
        top, bot = ((255, 236, 160), (226, 160, 60)) if hover else ((246, 214, 130), (184, 128, 44))
        col = mix(top, bot, py / n)
        if py < 6: col = mix(col, (255, 255, 230), 0.5)
        return col, 1.0
    return n, n, render(n, n, s, ss=4)


def icon_bank(n=48):
    """Banque : petit temple (fronton, trois colonnes, socle), or, contour sombre."""
    def sh(x, y):                                            # dessine dans un carre de 48
        roof = max(y - 17, abs(x - 24) * 0.5 + 4 - y)        # triangle du fronton
        lintel = rbox(x - 6, y - 17, 36, 5, 1)
        cols = min(rbox(x - 9, y - 21, 6, 14, 1), rbox(x - 21, y - 21, 6, 14, 1), rbox(x - 33, y - 21, 6, 14, 1))
        base = rbox(x - 5, y - 36, 38, 6, 1)
        return min(roof, lintel, cols, base)

    def s(px, py):
        d = sh(px, py)
        if d > 2.2: return (0, 0, 0), 0.0
        if d > 0: return (14, 10, 6), 1.0
        return mix((255, 230, 150), (186, 124, 38), py / n), 1.0
    return n, n, render(n, n, s, ss=4)


def tb_close(hover=False, n=48):
    """Croix (9 tranches, bord 6) : petite boite ardoise ; survol rougeatre."""
    def s(px, py):
        d = rbox(px, py, n, n, 4)
        if d > 0: return (0, 0, 0), 0.0
        if d > -2: return ((150, 70, 66) if hover else (58, 64, 90)), 1.0
        return (mix((92, 36, 36), (60, 22, 24), py / n) if hover else mix((32, 36, 54), (22, 25, 38), py / n)), 1.0
    return n, n, render(n, n, s, ss=3)


def icon_info(n=52):
    """Wiki (2026-12-03, « transforme le wiki en icone d'information a cote des notifications ») : pastille ronde « i », dans le
    style des icones de gen_hud_mmo.py (degrade clair, contour sombre, reflet en haut a gauche, lettre en creux sombre)."""
    base, line, outline = 52, 2.2, (10, 8, 6)
    k = base / n

    def s(px, py):
        x, y = px * k, py * k
        d = math.hypot(x - 26, y - 26) - 22
        if d > line: return (0, 0, 0), 0.0
        if d > 0: return outline, 1.0
        dot = math.hypot(x - 26, y - 15) - 4.2
        qx, qy = abs(x - 26) - 3.6 + 1.5, abs(y - 32) - 10.5 + 1.5
        stem = math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - 1.5
        if min(dot, stem) < 0: return (24, 28, 42), 1.0
        col = mix((240, 244, 250), (150, 162, 182), y / base)
        if d > -2.2 and (x + y) < base * 0.9: col = mix(col, (255, 255, 255), 0.25)
        return col, 1.0
    return n, n, render(n, n, s, ss=4)


def tb_crest(n=72):
    """Embleme Eldanior : losange d'or, losange bleu nuit dedans, petit losange d'or au centre."""
    c = n / 2

    def s(px, py):
        d = abs(px - c) + abs(py - c)
        if d > c - 1: return (0, 0, 0), 0.0
        if d > c - 5: return mix((255, 226, 150), (150, 104, 36), py / n), 1.0
        if d > c - 8: return (10, 12, 20), 1.0
        if d > c - 12: return mix((70, 56, 34), (40, 32, 22), py / n), 1.0
        if d > 12: return mix((30, 36, 56), (16, 20, 32), py / n), 1.0
        return mix((255, 236, 170), (200, 150, 60), py / n), 1.0
    return n, n, render(n, n, s, ss=4)


def textures():
    total = 0
    total += save("TbBar", *tb_bar())
    total += save("TbShade", *tb_shade())
    total += save("TbTabOn", *tb_tab_on())
    total += save("TbTabHover", *tb_tab_hover())
    total += save("TbNotch", *tb_notch())
    total += save("TbIconHover", *tb_icon_hover())
    total += save("TbWallet", *tb_wallet())
    total += save("TbStore", *tb_store())
    total += save("TbStoreHover", *tb_store(True))
    total += save("TbSpark", *tb_spark())
    total += save("TbPlus", *tb_plus())
    total += save("TbPlusHover", *tb_plus(True))
    total += save("IconBank", *icon_bank())
    total += save("TbClose", *tb_close())
    total += save("TbCloseHover", *tb_close(True))
    total += save("TbCrest", *tb_crest())
    total += save("IconInfo", *icon_info())
    for name in ("NavBar", "TbBank"):                          # bande v1, boite Banque v2.0 : plus utilisees
        old = os.path.join(SYSTEM, name + "@2x.png")
        if os.path.exists(old): os.remove(old)
    return total


# =================================================================== document (tailles finales, deja grossies)
SOUNDS = "Sounds: $C.@ButtonSounds"
TIP = "TextTooltipStyle: $C.@DefaultTextTooltipStyle;"

# (id, libelle, visible au chargement, commentaire)
TABS = [
    ("Apercu", "Aperçu", True, ""),
    ("Competences", "Classes", True, ""),
    ("Quetes", "Quêtes", True, ""),
    ("Guilde", "Guilde", True, ""),
    ("Groupe", "Groupe", True, ""),
    ("Amis", "Amis", False, "ouvert par l'icone Amis (2026-12-01)"),
    ("Boutique", "Boutique", False, "ouvert par le bouton Boutique (2026-12-02)"),
    ("Famille", "Famille", False, ""),
    ("Titres", "Titres", False, "ouvert par le trophee (2026-11-30)"),
    ("Shop", "Marché", True, ""),
    ("CarteMonde", "Carte", True, "carte du monde peinte, scripts/carte_monde (2026-12-13)"),
    ("BlackMarket", "Marché noir", False, ""),
    ("Observateur", "Cour", False, ""),
    ("Echanges", "Échanges", False, ""),
    ("Wiki", "Wiki", False, "ouvert par l'icone d'information, a cote des notifications (2026-12-03)"),
]


def tab_width(text):
    """Lexend gras 16 en majuscules, espacement 1 : ~12 u par lettre, 18 u de marge de chaque cote."""
    return 12 * len(text) + 36


def tab(i, id_, text, visible, note):
    w = tab_width(text)
    on = id_ == "Apercu"
    vis = "" if visible else f"\n        Visible: false;{'   // ' + note if note else ''}"
    sep = "" if i == 0 else "\n        Group { Anchor: (Left: 0, Width: 1, Top: 17, Height: 18); Background: #2c3350; }"
    return f'''      Button #TabBtn{id_} {{
        Anchor: (Width: {w});{vis}
        Style: (Default: (Background: #000000(0)), Hovered: (Background: (TexturePath: "TbTabHover.png", Border: 10)), {SOUNDS});{sep}
        Group #TabOn{id_} {{
          Background: (TexturePath: "TbTabOn.png", Border: 10);
          Visible: {"true" if on else "false"};
          Group {{ Anchor: (Width: 16, Height: 8, Bottom: -8); Background: "TbNotch.png"; }}
        }}
        Label #TabLbl{id_} {{
          Text: "{text}";
          Style: (FontSize: 16, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: {TAB_ON if on else TAB_OFF}, HorizontalAlignment: Center, VerticalAlignment: Center);
        }}
      }}'''


def coin(key, color):
    return (f'      ItemIcon #TbIcon{key} {{ Anchor: (Width: 24, Height: 24, Top: 14); }}\n'
            f'      Label #Tb{key} {{ Anchor: (Width: 42, Left: 5); Style: (FontSize: 17, RenderBold: true, TextColor: {color}, '
            f'VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10); }}\n'
            f'      Group {{ Anchor: (Width: 7); }}')


def icon_btn(id_, tex, tip, badge=False, indent="    "):
    b = ""
    if badge:
        b = f'''
  Group #{id_}Badge {{
    Anchor: (Left: 25, Top: 7, Width: 19, Height: 19);
    Background: "BadgeRed.png";
    Visible: false;
    Label #{id_}Count {{ Anchor: (Left: 0, Top: 0, Width: 19, Height: 19); Style: (FontSize: 14, RenderBold: true, TextColor: #ffffff, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7); }}
  }}'''
    on = "" if id_ == "NavInventaire" else f'\n  Group #{id_}On {{ Background: "TbIconHover.png"; Visible: false; }}'
    s = f'''Button #{id_} {{
  Anchor: (Width: 44);
  TooltipText: "{tip}";
  {TIP}
  Style: (Default: (Background: #000000(0)), Hovered: (Background: (TexturePath: "TbIconHover.png")), {SOUNDS});{on}
  Group {{ Anchor: (Left: 8, Top: 12, Width: 28, Height: 28); Background: "{tex}"; }}{b}
}}'''
    return "\n".join(indent + l for l in s.split("\n"))


def block():
    tabs = "\n".join(tab(i, *t) for i, t in enumerate(TABS))
    coins = "\n".join(coin(k, c) for k, c in (("Imp", "#e9d8ff"), ("Gold", "#ffd66b"), ("Silver", "#dfe6ee"), ("Copper", "#f0b58a")))
    return f'''  // >>> Barre (scripts/system/gen_barre_ui.py : modifier le script, pas ce bloc)
  // @textes-grossis
  // Barre du haut v2 (2026-12-03, capture « OVERVIEW ») : bande pleine a filet ardoise + ombre, embleme, onglets separes
  // (actif = bloc d'or + pointe), pieces, icones nues, boite Banque collee au bouton Boutique bleu, croix.
  Group {{ Anchor: (Top: {BAR_H}, Left: 0, Right: 0, Height: 12); Background: "TbShade.png"; }}
  Group #TopBar {{
    Anchor: (Top: 0, Left: 0, Right: 0, Height: {BAR_H});
    Background: (TexturePath: "TbBar.png", Border: 4);
    LayoutMode: Left;
    Padding: (Left: 10, Right: 10);

    Group {{
      Anchor: (Width: 52);
      Group {{ Anchor: (Left: 4, Top: 9, Width: 34, Height: 34); Background: "TbCrest.png"; }}
    }}

    Group #CategoryBar {{
      FlexWeight: 1;
      LayoutMode: Left;

{tabs}
    }}

    // pieces portees (SystemScreen.header : #TbIcon<cle>.ItemId, #Tb<cle>.Text)
    Group {{
      Anchor: (Width: 316);
      LayoutMode: Left;
{coins}
    }}

{icon_btn("NavAmis", "IconFriends.png", "Amis : demandes, amis en ligne et hors ligne", True)}
{icon_btn("NavTitres", "IconTrophy.png", "Titres : vos titres obtenus et celui que vous portez")}
{icon_btn("NavNotifs", "IconBell.png", "Notifications : invitations, défis, points à répartir, prêt", True)}
{icon_btn("NavWiki", "IconInfo.png", "Wiki : le guide d'Eldanior")}

    Group #NavInventaireBox {{
      Anchor: (Width: 44);
      LayoutMode: Left;
      Visible: false;
{icon_btn("NavInventaire", "IconBag.png", "Inventaire du jeu (admin). /es inventaire pour que la touche l'ouvre directement.", indent="      ")}
    }}

    Group {{ Anchor: (Width: 12); }}

    // bourse v2.1 (2026-12-03, « ameliore la zone banque / boutique, ajoute le compteur de pieces boutique ») :
    // banque (#TopMoney) | Eclats (#TbEclats, monnaie de la boutique) + « + » (#NavEclats -> fenetre de recharge)
    Group {{
      Anchor: (Width: 290, Height: 40, Top: 6);
      Background: (TexturePath: "TbWallet.png", Border: 8);
      LayoutMode: Left;
      Padding: (Left: 10, Right: 7);
      Group {{ Anchor: (Width: 22, Height: 22, Top: 8); Background: "IconBank.png"; }}
      Label #TopMoney {{
        Anchor: (Width: 98, Left: 7);
        TooltipText: "Compte en banque (or)";
        {TIP}
        Style: (FontSize: 17, RenderBold: true, TextColor: #f2c45e, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
      }}
      Group {{ Anchor: (Width: 6); }}
      Group {{ Anchor: (Width: 1, Height: 22, Top: 9); Background: #3a4468; }}
      Group {{ Anchor: (Width: 10); }}
      Group {{ Anchor: (Width: 24, Height: 24, Top: 7); Background: "BoutEclat.png"; }}
      Label #TbEclats {{
        Anchor: (Width: 70, Left: 7);
        TooltipText: "Éclats : la monnaie de la Boutique";
        {TIP}
        Style: (FontSize: 17, RenderBold: true, TextColor: #cfe4ff, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
      }}
      Button #NavEclats {{
        Anchor: (Width: 26, Height: 26, Top: 7);
        TooltipText: "Obtenir des Éclats";
        {TIP}
        Style: (Default: (Background: (TexturePath: "TbPlus.png")), Hovered: (Background: (TexturePath: "TbPlusHover.png")), {SOUNDS});
      }}
    }}

    Group {{ Anchor: (Width: 6); }}

    Button #NavBoutique {{
      Anchor: (Width: 172, Height: 40, Top: 6);
      TooltipText: "Boutique : lots, cosmétiques, familiers, montures et objets (en développement)";
      {TIP}
      Style: (Default: (Background: (TexturePath: "TbStore.png", Border: 8)), Hovered: (Background: (TexturePath: "TbStoreHover.png", Border: 8)), {SOUNDS});
      Group #NavBoutiqueOn {{ Background: (TexturePath: "TbStoreHover.png", Border: 8); Visible: false; }}
      Group {{ Anchor: (Left: 10, Top: 4, Width: 32, Height: 32); Background: "IconShop.png"; }}
      Label {{
        Anchor: (Left: 48, Right: 10, Top: 0, Bottom: 0);
        Text: "Boutique";
        Style: (FontSize: 17, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #ffffff, VerticalAlignment: Center);
      }}
      Group {{ Anchor: (Right: 4, Top: 2, Width: 18, Height: 18); Background: "TbSpark.png"; }}
    }}

    Group {{ Anchor: (Width: 10); }}

    Button #NavClose {{
      Anchor: (Width: 38, Height: 38, Top: 7);
      TooltipText: "Fermer";
      {TIP}
      Style: (Default: (Background: (TexturePath: "TbClose.png", Border: 6)), Hovered: (Background: (TexturePath: "TbCloseHover.png", Border: 6)), {SOUNDS});
      Label {{
        Text: "X";
        Style: (FontSize: 18, RenderBold: true, TextColor: #e9eef7, HorizontalAlignment: Center, VerticalAlignment: Center);
      }}
    }}
  }}
  // <<< Barre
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


def document():
    s = open(PAGE, encoding="utf-8").read()
    new = block()
    if "// >>> Barre" in s:
        a = s.index("  // >>> Barre")
        b = s.index("  // <<< Barre", a)
        b = s.index("\n", b) + 1
    else:
        a = s.index("  Group #TopBar {")
        b = block_end(s, a)
        b = s.index("\n", b) + 1
    s = s[:a] + new + s[b:]
    open(PAGE, "w", encoding="utf-8").write(s)


if __name__ == "__main__":
    px = textures()
    document()
    print(f"barre du haut : {px * 1e-6:.3f} Mpx de textures, bloc >>> Barre ecrit dans {os.path.relpath(PAGE)}")
