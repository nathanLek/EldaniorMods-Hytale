#!/usr/bin/env python3
"""Onglet « Carte » du menu Systeme (2026-12-13, « j'aimerais pouvoir voir depuis le system »).

D'apres la « World Map » d'un autre serveur : a gauche la carte peinte (gen_carte_monde.py) avec, poses par le code
(gui/tabs/CarteTab), le nom de chaque Marquisat, son nombre de joueurs, le repere « vous etes ici » et les evenements ;
a droite trois sous-onglets : Marquisats (recommande, liste, fiche), Evenements, Legende.

Ecrit :
 - les textures des reperes dans Common/UI/Custom/CarteMonde/ (~0,04 Mpx, a 2 px par unite : fichiers @2x) ;
 - le bloc « // >>> CarteMonde » ... « // <<< CarteMonde » de System/SystemPage.ui (insere avant #TabWiki la premiere
   fois), deja aux tailles de police finales (repere @textes-grossis).
Le bouton d'onglet #TabBtnCarteMonde est dans la barre du haut (gen_barre_ui.py, TABS).

v3 (meme jour, « zoomer sur un Marquisat, afficher la capitale, les Duches, le HUD sur la carte ») : une image de zoom
par Marquisat (#CmZ<k>, liste lue dans eldanior/carte_monde.json : lancer gen_carte_monde.py --installer AVANT ce script),
etiquettes des Duches (#CmD<i>), des villes (#CmV<i>) et de la capitale (#CmCap), bouton « Royaume » (#CmBack) et encart
de position facon HUD (#CmHud) poses par le code.

v4 (2026-12-14, « zoomer sur la capitale, afficher les villes, le hub pas clair ») : l'etiquette de la capitale est un
bouton (#CmCap) et une ligne en tete de liste (#CmCapRow) ; les villes et le hub sont nommes dans toutes les vues ;
legende : Hub, Ville, Route.

Les nombres d'emplacements (MARKS, EVENTS, DUCHES, TOWNS) et les tailles (MAP_W, MAP_H, ZOOM, ZOOM_LEFT) doivent
correspondre a ceux de CarteTab.

    python3 scripts/carte_monde/gen_carte_ui.py
"""
import json, math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

RES = os.path.join(HERE, "..", "..", "src", "main", "resources", "Common", "UI", "Custom")
TEX = os.path.join(RES, "CarteMonde")
PAGE = os.path.join(RES, "System", "SystemPage.ui")
META = os.path.join(HERE, "..", "..", "src", "main", "resources", "eldanior", "carte_monde.json")

MARKS = 12          # Marquisats affiches (carte + liste)
EVENTS = 8          # evenements (carte + liste)
DUCHES = 8          # Duches etiquetes dans un zoom
TOWNS = 8           # villes et hub etiquetes dans un zoom
MAP_W, MAP_H = 990, 796       # carte affichee (unites) ; image 1344 x 1081 (meme rapport)
ZOOM = MAP_H                  # zoom affiche en carre de ZOOM unites, centre
ZOOM_LEFT = (MAP_W - ZOOM) // 2
GOLD, CREAM, SLATE = "#e8b34f", "#efe1b2", "#8a94a8"
SOUNDS = "Sounds: $C.@ButtonSounds"


# ------------------------------------------------------------------ textures (distance signee, sur-echantillonnees)

def clamp(v, a=0.0, b=1.0):
    return a if v < a else b if v > b else v


def render(path, w, h, layers, ss=4):
    """layers : liste de fonctions (x, y) -> (rgb, alpha) en unites de pixel, composees dans l'ordre."""
    img = []
    for y in range(h):
        row = []
        for x in range(w):
            acc = [0.0, 0.0, 0.0, 0.0]
            for sy in range(ss):
                for sx in range(ss):
                    px, py = x + (sx + 0.5) / ss, y + (sy + 0.5) / ss
                    c, a = [0.0, 0.0, 0.0], 0.0
                    for f in layers:
                        col, al = f(px, py)
                        if al <= 0:
                            continue
                        c = [c[i] * (1 - al) + col[i] * al for i in range(3)] if a > 0 else list(col)
                        a = al + a * (1 - al)
                    for i in range(3):
                        acc[i] += c[i] * a
                    acc[3] += a
            n = ss * ss
            row.append([acc[i] / acc[3] for i in range(3)] + [255 * acc[3] / n] if acc[3] > 0 else [0, 0, 0, 0])
        img.append(row)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    png.write(path, w, h, img)
    return w * h


def disc(cx, cy, r, col, a=1.0):
    return lambda x, y: (col, a * clamp(r - math.hypot(x - cx, y - cy) + 0.5))


def ring(cx, cy, r, t, col, a=1.0):
    return lambda x, y: (col, a * clamp(t / 2 - abs(math.hypot(x - cx, y - cy) - r) + 0.5))


def glow(cx, cy, r, col, a=1.0):
    return lambda x, y: (col, a * clamp(1 - math.hypot(x - cx, y - cy) / r) ** 2)


def poly(pts, col, a=1.0):
    def f(x, y):
        inside = False
        n = len(pts)
        for i in range(n):
            (x1, y1), (x2, y2) = pts[i], pts[(i + 1) % n]
            if (y1 > y) != (y2 > y) and x < x1 + (y - y1) * (x2 - x1) / (y2 - y1):
                inside = not inside
        return col, a if inside else 0.0
    return f


def box(x0, y0, x1, y1, col, a=1.0, r=0.0):
    def f(x, y):
        dx = max(x0 + r - x, 0, x - (x1 - r)); dy = max(y0 + r - y, 0, y - (y1 - r))
        return col, a * clamp(r - math.hypot(dx, dy) + 0.5) if r > 0 else (a if x0 <= x <= x1 and y0 <= y <= y1 else 0.0)
    return f


def textures():
    gold, dgold, dark = (232, 179, 79), (150, 104, 36), (20, 16, 10)
    px = 0
    # Marquisat : anneau d'or sur disque sombre, losange au centre (32 u)
    px += render(os.path.join(TEX, "CmMarker@2x.png"), 64, 64, [
        disc(32, 33, 26, (0, 0, 0), 0.45), disc(32, 32, 24, (34, 26, 16)), ring(32, 32, 21, 4.5, gold), ring(32, 32, 24, 1.6, dgold),
        poly([(32, 21), (42, 32), (32, 43), (22, 32)], (246, 226, 168))])
    # halo du Marquisat choisi / survole (64 u)
    px += render(os.path.join(TEX, "CmMarkerOn@2x.png"), 128, 128, [glow(64, 64, 62, (255, 214, 120), 0.85),
                                                                   ring(64, 64, 34, 2.5, (255, 236, 180), 0.9)])
    # vous etes ici : epingle rouge (24 x 32 u)
    px += render(os.path.join(TEX, "CmPin@2x.png"), 48, 64, [
        disc(26, 22, 18, (0, 0, 0), 0.35), poly([(10, 26), (38, 26), (24, 62)], (178, 40, 34)),
        disc(24, 20, 17, (214, 64, 52)), ring(24, 20, 17, 2.5, (120, 20, 18)), disc(24, 20, 7, (255, 240, 230)),
        disc(19, 14, 4, (255, 255, 255), 0.35)])
    # Boss Mondial : couronne d'or sur disque pourpre (28 u)
    px += render(os.path.join(TEX, "CmBoss@2x.png"), 56, 56, [
        disc(28, 29, 26, (0, 0, 0), 0.4), disc(28, 28, 24, (96, 22, 30)), ring(28, 28, 23, 2.5, gold),
        poly([(14, 37), (14, 20), (21, 28), (28, 16), (35, 28), (42, 20), (42, 37)], (246, 206, 98)),
        box(14, 37, 42, 41, (200, 150, 60))])
    # faille-donjon : tourbillon violet (28 u)
    px += render(os.path.join(TEX, "CmRift@2x.png"), 56, 56, [
        disc(28, 29, 26, (0, 0, 0), 0.4), disc(28, 28, 24, (40, 18, 64)), ring(28, 28, 23, 2.5, (176, 120, 255)),
        glow(28, 28, 18, (214, 160, 255), 0.9), ring(28, 28, 10, 3, (246, 226, 255), 0.85), disc(28, 28, 4, (255, 255, 255))])
    # invasion : faille rouge-orange (28 u)
    px += render(os.path.join(TEX, "CmInvasion@2x.png"), 56, 56, [
        disc(28, 29, 26, (0, 0, 0), 0.4), disc(28, 28, 24, (70, 20, 12)), ring(28, 28, 23, 2.5, (240, 120, 60)),
        poly([(28, 10), (34, 24), (46, 28), (34, 32), (28, 46), (22, 32), (10, 28), (22, 24)], (255, 150, 70)),
        disc(28, 28, 5, (255, 236, 200))])
    # globe du titre (18 u)
    px += render(os.path.join(TEX, "CmGlobe@2x.png"), 36, 36, [
        ring(18, 18, 14, 2.6, gold), ring(18, 18, 7, 2.2, gold),
        box(4, 17, 32, 19, gold), box(17, 4, 19, 32, gold)])
    # point vert « en ligne » (10 u)
    px += render(os.path.join(TEX, "CmDotOn@2x.png"), 20, 20, [glow(10, 10, 10, (90, 230, 120), 0.5), disc(10, 10, 5, (96, 224, 120))])
    # cadre du recommande : fond sombre, filet d'or (9 tranches, Border 10)
    px += render(os.path.join(TEX, "CmFrame@2x.png"), 48, 48, [
        box(1, 1, 47, 47, (22, 24, 36), 0.85, 7), box(1, 1, 47, 47, gold, 1.0, 7),
        box(3.5, 3.5, 44.5, 44.5, (26, 28, 42), 0.95, 5)])
    # bouton d'or (Voir) et survol (Border 8)
    for name, top, bot in (("CmBtn", (250, 214, 116), (204, 150, 56)), ("CmBtnHover", (255, 232, 150), (226, 172, 70))):
        px += render(os.path.join(TEX, name + "@2x.png"), 40, 40, [
            box(0, 0, 40, 40, (90, 60, 20), 1.0, 6),
            lambda x, y, t=top, b=bot: (tuple(t[i] + (b[i] - t[i]) * clamp((y - 2) / 36) for i in range(3)), clamp(min(x - 2, 38 - x, y - 2, 38 - y) + 0.5)),
            box(3, 3, 37, 6, (255, 246, 210), 0.5, 2)])
    # legende : frontiere en pointilles, terres hors du royaume
    px += render(os.path.join(TEX, "CmDash@2x.png"), 96, 12, [
        lambda x, y: ((250, 232, 176), clamp(2.2 - abs(y - 6) + 0.5) if (int(x) // 12) % 2 == 0 else 0.0)])
    # capitale : couronne d'or (22 u) ; Duche : pointilles fins
    px += render(os.path.join(TEX, "CmCrown@2x.png"), 44, 44, [
        disc(22, 23, 21, (0, 0, 0), 0.4), disc(22, 22, 19, (30, 40, 78)), ring(22, 22, 18, 2.2, gold),
        poly([(10, 30), (10, 15), (16, 22), (22, 11), (28, 22), (34, 15), (34, 30)], (250, 214, 110)),
        box(10, 30, 34, 33, (210, 160, 64))])
    px += render(os.path.join(TEX, "CmDashFine@2x.png"), 96, 12, [
        lambda x, y: ((244, 240, 226), clamp(1.5 - abs(y - 6) + 0.5) if (int(x) // 8) % 2 == 0 else 0.0)])
    # hub : arche de portail au voile violet sur disque bleu nuit (28 u) ; ville : maisons aux toits rouges ; route
    px += render(os.path.join(TEX, "CmHub@2x.png"), 56, 56, [
        disc(28, 29, 26, (0, 0, 0), 0.4), disc(28, 28, 24, (22, 30, 60)), ring(28, 28, 23, 2.5, (120, 220, 255)),
        glow(28, 30, 16, (170, 120, 255), 0.8), box(21, 20, 35, 44, (150, 104, 250)), disc(28, 20, 7, (150, 104, 250)),
        disc(26, 24, 3.5, (214, 236, 255), 0.8),
        box(16, 20, 21, 44, (238, 232, 216)), box(35, 20, 40, 44, (200, 192, 178)),
        lambda x, y: ((238, 232, 216), clamp(2.5 - abs(math.hypot(x - 28, y - 20) - 9.5) + 0.5) if y <= 20.5 else 0.0),
        disc(28, 10, 3, (140, 230, 255)), box(14, 43, 42, 46, (210, 204, 190))])
    px += render(os.path.join(TEX, "CmTown@2x.png"), 56, 56, [
        disc(28, 29, 26, (0, 0, 0), 0.4), disc(28, 28, 24, (60, 48, 36)), ring(28, 28, 23, 2.5, gold),
        box(12, 30, 26, 42, (232, 218, 188)), poly([(10, 31), (19, 20), (28, 31)], (184, 64, 48)),
        box(30, 26, 44, 42, (232, 218, 188)), poly([(28, 27), (37, 15), (46, 27)], (70, 96, 150)),
        box(17, 35, 21, 42, (70, 50, 36)), box(35, 34, 39, 42, (70, 50, 36))])
    px += render(os.path.join(TEX, "CmRoad@2x.png"), 96, 12, [
        lambda x, y: ((96, 74, 46), clamp(3.0 - abs(y - 6) + 0.5)), lambda x, y: ((232, 210, 160), clamp(1.6 - abs(y - 6) + 0.5))])
    px += render(os.path.join(TEX, "CmFog@2x.png"), 56, 56, [
        disc(28, 28, 24, (40, 46, 60)), glow(22, 24, 16, (210, 218, 232), 0.8), glow(34, 32, 14, (190, 200, 220), 0.7),
        ring(28, 28, 23, 2, (120, 130, 150))])
    return px


# ------------------------------------------------------------------ bloc d'interface

def lbl(id_, anchor, text, size, color, extra="", bold=True):
    ident = f" #{id_}" if id_ else ""
    b = "RenderBold: true, " if bold else ""
    return f'Label{ident} {{ Anchor: ({anchor}); Text: "{text}"; Style: (FontSize: {size}, {b}TextColor: {color}{", " + extra if extra else ""}); }}'


def marker(i):
    return f'''Button #CmM{i} {{
  Anchor: (Left: 0, Top: 0, Width: 240, Height: 82);
  Visible: false;
  Style: (Default: (Background: #000000(0)), Hovered: (Background: #000000(0)), {SOUNDS});
  Group #CmMOn{i} {{ Anchor: (Left: 88, Top: -16, Width: 64, Height: 64); Background: "../CarteMonde/CmMarkerOn.png"; Visible: false; }}
  Group {{ Anchor: (Left: 104, Top: 0, Width: 32, Height: 32); Background: "../CarteMonde/CmMarker.png"; }}
  {lbl(f"CmMN{i}", "Left: 0, Top: 34, Width: 240, Height: 26", "", 19, "#f6ecd2", "RenderUppercase: true, LetterSpacing: 3, HorizontalAlignment: Center, VerticalAlignment: Center, OutlineColor: #000000(0.85)")}
  {lbl(f"CmMC{i}", "Left: 0, Top: 60, Width: 240, Height: 20", "", 15, "#d7e0f0", "HorizontalAlignment: Center, VerticalAlignment: Center, OutlineColor: #000000(0.85)")}
}}'''


def duchy(i):
    return f'''Group #CmD{i} {{
  Anchor: (Left: 0, Top: 0, Width: 260, Height: 46);
  Visible: false;
  {lbl(f"CmDN{i}", "Left: 0, Top: 0, Width: 260, Height: 24", "", 17, "#fff4d6", "RenderUppercase: true, LetterSpacing: 3, HorizontalAlignment: Center, VerticalAlignment: Center, OutlineColor: #000000(0.9)")}
  {lbl(f"CmDS{i}", "Left: 0, Top: 24, Width: 260, Height: 20", "", 13, "#e8d6a8", "HorizontalAlignment: Center, VerticalAlignment: Center, OutlineColor: #000000(0.9)", bold=False)}
}}'''


def town(i):
    return (f'Label #CmV{i} {{ Anchor: (Left: 0, Top: 0, Width: 220, Height: 22); Visible: false; Text: ""; Style: (FontSize: 14, '
            f'RenderBold: true, TextColor: #ffffff, HorizontalAlignment: Center, VerticalAlignment: Center, OutlineColor: #000000(0.95)); }}')


def zoom_slot(k, image):
    return f'Group #CmZ{k} {{ Anchor: (Left: {ZOOM_LEFT}, Top: 0, Width: {ZOOM}, Height: {ZOOM}); Background: "../{image}"; Visible: false; }}'


def event_icon(j):
    return f'''Group #CmE{j} {{
  Anchor: (Left: 0, Top: 0, Width: 28, Height: 28);
  Visible: false;
  TooltipText: "";
  TextTooltipStyle: $C.@DefaultTextTooltipStyle;
  Group #CmEB{j} {{ Background: "../CarteMonde/CmBoss.png"; Visible: false; }}
  Group #CmER{j} {{ Background: "../CarteMonde/CmRift.png"; Visible: false; }}
  Group #CmEI{j} {{ Background: "../CarteMonde/CmInvasion.png"; Visible: false; }}
}}'''


def row(i):
    return f'''Button #CmRow{i} {{
  Anchor: (Height: 64);
  Visible: false;
  Style: (Default: (Background: #ffffff(0.035)), Hovered: (Background: #ffffff(0.08)), {SOUNDS});
  Group #CmRowSel{i} {{ Background: #e8b34f(0.13); Visible: false; Group {{ Anchor: (Left: 0, Width: 3); Background: #e8b34f; }} }}
  {lbl(f"CmRowName{i}", "Left: 16, Top: 8, Right: 170, Height: 26", "", 19, "#ffffff", "VerticalAlignment: Center")}
  {lbl(f"CmRowSub{i}", "Left: 16, Top: 34, Right: 40, Height: 22", "", 15, "#9aa6bd", "VerticalAlignment: Center", bold=False)}
  Group #CmRowHere{i} {{
    Anchor: (Right: 34, Top: 10, Width: 150, Height: 22);
    Visible: false;
    LayoutMode: Left;
    Group {{ FlexWeight: 1; }}
    Group {{ Anchor: (Width: 12, Height: 16, Top: 3); Background: "../CarteMonde/CmPin.png"; }}
    {lbl("", "Left: 6, Width: 118", "Vous êtes ici", 13, "#f07a5a", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center")}
  }}
  {lbl("", "Right: 12, Top: 20, Width: 16, Height: 24", ">", 20, SLATE, "HorizontalAlignment: Center, VerticalAlignment: Center")}
}}
Group #CmRowGap{i} {{ Anchor: (Height: 4); Visible: false; }}'''


def ev_row(j):
    return f'''Group #CmEvRow{j} {{
  Anchor: (Height: 72);
  Visible: false;
  Background: #ffffff(0.035);
  LayoutMode: Left;
  Padding: (Horizontal: 12);
  Group {{
    Anchor: (Width: 40, Height: 40, Top: 16);
    Group #CmEvB{j} {{ Background: "../CarteMonde/CmBoss.png"; Visible: false; }}
    Group #CmEvR{j} {{ Background: "../CarteMonde/CmRift.png"; Visible: false; }}
    Group #CmEvI{j} {{ Background: "../CarteMonde/CmInvasion.png"; Visible: false; }}
  }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 12, Top: 8);
    {lbl(f"CmEvTitle{j}", "Height: 26", "", 18, "#ffffff", "VerticalAlignment: Center")}
    {lbl(f"CmEvSub{j}", "Height: 22", "", 14, "#9aa6bd", "VerticalAlignment: Center, Wrap: true", bold=False)}
  }}
}}
Group #CmEvGap{j} {{ Anchor: (Height: 4); Visible: false; }}'''


def legend(icon, w, h, title, text):
    return f'''Group {{
  Anchor: (Height: 62);
  Background: #ffffff(0.035);
  LayoutMode: Left;
  Padding: (Horizontal: 12);
  Group {{ Anchor: (Width: 48, Height: 62); LayoutMode: CenterMiddle; Group {{ Anchor: (Width: {w}, Height: {h}); Background: "../CarteMonde/{icon}"; }} }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 10, Top: 8);
    {lbl("", "Height: 24", title, 17, CREAM, "VerticalAlignment: Center")}
    {lbl("", "Height: 22", text, 14, "#9aa6bd", "VerticalAlignment: Center, Wrap: true", bold=False)}
  }}
}}
Group {{ Anchor: (Height: 6); }}'''


def subtab(k, text):
    return f'''Button #CmTab{k} {{
  FlexWeight: 1;
  Style: (Default: (Background: #000000(0)), Hovered: (Background: #ffffff(0.05)), {SOUNDS});
  {lbl(f"CmTabL{k}", "Left: 0, Right: 0, Top: 0, Bottom: 0", text, 16, CREAM if k == 0 else SLATE, "RenderUppercase: true, LetterSpacing: 2, HorizontalAlignment: Center, VerticalAlignment: Center")}
  Group #CmTabOn{k} {{ Anchor: (Left: 18, Right: 18, Bottom: 0, Height: 3); Background: #e8b34f; Visible: {"true" if k == 0 else "false"}; }}
}}'''


def indent(text, n):
    pad = " " * n
    return "\n".join(pad + l if l else l for l in text.split("\n"))


def zooms():
    try:
        return json.load(open(META, encoding="utf-8")).get("zooms", [])
    except FileNotFoundError:
        return []


def block():
    zs = zooms()
    zslots = "\n".join(indent(zoom_slot(z["slot"], z["image"]), 8) for z in zs)
    duchies = "\n".join(indent(duchy(i), 6) for i in range(DUCHES))
    towns = "\n".join(indent(town(i), 6) for i in range(TOWNS))
    marks = "\n".join(indent(marker(i), 6) for i in range(MARKS))
    events = "\n".join(indent(event_icon(j), 6) for j in range(EVENTS))
    rows = "\n".join(indent(row(i), 8) for i in range(MARKS))
    evrows = "\n".join(indent(ev_row(j), 8) for j in range(EVENTS))
    legends = "\n".join(indent(legend(*a), 6) for a in (
        ("CmMarker.png", 30, 30, "Marquisat", "Nom et joueurs présents ; cliquez pour sa fiche."),
        ("CmPin.png", 22, 30, "Vous êtes ici", "Votre position dans le royaume."),
        ("CmBoss.png", 30, 30, "Boss Mondial", "Annoncé ou apparu ; les couronnes disent sa force."),
        ("CmRift.png", 30, 30, "Faille-donjon", "Ouverte : rang et entrées restantes."),
        ("CmInvasion.png", 30, 30, "Invasion", "Des monstres sortent d'une faille dans ce domaine."),
        ("CmCrown.png", 26, 26, "Capitale", "Le château au centre du royaume ; cliquez pour zoomer."),
        ("CmHub.png", 30, 30, "Hub", "La place du portail, où arrivent les nouveaux voyageurs."),
        ("CmTown.png", 30, 30, "Ville", "Villes et comptoirs du royaume."),
        ("CmRoad.png", 44, 6, "Route", "Chemins de la capitale ; en pointillés sur l'eau, les bacs."),
        ("CmDash.png", 44, 6, "Frontière", "Limite d'un Marquisat."),
        ("CmDashFine.png", 44, 6, "Duché", "Limite d'un Duché, visible en zoomant sur son Marquisat."),
        ("CmFog.png", 30, 30, "Terres sauvages", "Hors du royaume : aucune loi, aucun portail."),
    ))
    body = f'''// >>> CarteMonde (scripts/carte_monde/gen_carte_ui.py : modifier le script, pas ce bloc)
// @textes-grossis
// Carte du monde (2026-12-13) : carte peinte (gen_carte_monde.py) + reperes poses par gui/tabs/CarteTab.
Group #TabCarteMonde {{
  LayoutMode: Left;
  Anchor: (Height: 860);
  Visible: false;

  // ===== carte =====
  Group {{
    Anchor: (Width: {MAP_W + 24}, Height: 860);
    Background: (TexturePath: "ApCard.png", Border: 12);
    LayoutMode: Top;
    Padding: (Full: 12);
    Group {{
      Anchor: (Height: 32);
      LayoutMode: Left;
      Padding: (Horizontal: 4);
      Group {{ Anchor: (Width: 18, Height: 18, Top: 7); Background: "../CarteMonde/CmGlobe.png"; }}
      {lbl("CmRealm", "Left: 10, Width: 520", "Royaume d'Eldanior", 18, CREAM, "RenderUppercase: true, LetterSpacing: 3, VerticalAlignment: Center")}
      Group {{ FlexWeight: 1; }}
      Group {{ Anchor: (Width: 10, Height: 10, Top: 11); Background: "../CarteMonde/CmDotOn.png"; }}
      {lbl("CmOnline", "Left: 8, Width: 190", "0 en ligne", 16, "#c9d3e6", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center")}
    }}
    Group {{ Anchor: (Height: 8); }}
    Group #CmMap {{
      Anchor: (Width: {MAP_W}, Height: {MAP_H});
      Background: "../CarteMonde/CarteMonde.png";
      // zoom sur un Marquisat : fond sombre + son image, par-dessus la carte du royaume
      Group #CmZoom {{
        Anchor: (Left: 0, Top: 0, Width: {MAP_W}, Height: {MAP_H});
        Background: #0b0f18;
        Visible: false;
{zslots}
        Group {{ Anchor: (Left: {ZOOM_LEFT - 2}, Top: 0, Width: 2, Height: {ZOOM}); Background: #e8b34f(0.55); }}
        Group {{ Anchor: (Left: {ZOOM_LEFT + ZOOM}, Top: 0, Width: 2, Height: {ZOOM}); Background: #e8b34f(0.55); }}
      }}
{duchies}
{towns}
      Button #CmCap {{
        Anchor: (Left: 0, Top: 0, Width: 240, Height: 46);
        Visible: false;
        Style: (Default: (Background: #000000(0)), Hovered: (Background: #ffffff(0.06)), {SOUNDS});
        Group {{ Anchor: (Left: 109, Top: 0, Width: 22, Height: 22); Background: "../CarteMonde/CmCrown.png"; }}
        {lbl("CmCapName", "Left: 0, Top: 22, Width: 240, Height: 24", "", 17, "#ffd98a", "RenderUppercase: true, LetterSpacing: 3, HorizontalAlignment: Center, VerticalAlignment: Center, OutlineColor: #000000(0.9)")}
      }}
{events}
{marks}
      Group #CmHere {{ Anchor: (Left: 0, Top: 0, Width: 24, Height: 32); Background: "../CarteMonde/CmPin.png"; Visible: false; }}
      // encart de position, facon HUD
      Group #CmHud {{
        Anchor: (Left: 12, Top: {MAP_H - 12 - 66}, Width: 380, Height: 66);
        Background: #05070c(0.62);
        LayoutMode: Top;
        Padding: (Horizontal: 12, Vertical: 8);
        Group {{ Anchor: (Left: -12, Top: -8, Width: 3, Height: 66); Background: #e8b34f; }}
        {lbl("CmHudPlace", "Height: 26", "", 17, "#ffffff", "VerticalAlignment: Center")}
        {lbl("CmHudPos", "Height: 22", "", 14, "#c9d3e6", "VerticalAlignment: Center", bold=False)}
      }}
      Button #CmBack {{
        Anchor: (Left: 12, Top: 12, Width: 176, Height: 40);
        Visible: false;
        Style: (Default: (Background: (TexturePath: "../CarteMonde/CmBtn.png", Border: 8)), Hovered: (Background: (TexturePath: "../CarteMonde/CmBtnHover.png", Border: 8)), {SOUNDS});
        {lbl("", "Left: 0, Right: 0, Top: 0, Bottom: 0", "‹  Royaume", 16, "#2a1d08", "RenderUppercase: true, LetterSpacing: 2, HorizontalAlignment: Center, VerticalAlignment: Center")}
      }}
      {lbl("CmNoMap", f"Left: 0, Top: {MAP_H // 2 - 20}, Width: {MAP_W}, Height: 40", "La carte de ce monde n'est pas encore dessinée.", 18, SLATE, "HorizontalAlignment: Center, VerticalAlignment: Center")}
    }}
  }}

  Group {{ Anchor: (Width: 16); }}

  // ===== panneau de droite : Marquisats / Evenements / Legende =====
  Group {{
    FlexWeight: 1;
    Anchor: (Height: 860);
    Background: (TexturePath: "ApCard.png", Border: 12);
    LayoutMode: Top;
    Padding: (Horizontal: 16, Vertical: 12);
    Group {{
      Anchor: (Height: 44);
      LayoutMode: Left;
{indent(subtab(0, "Marquisats"), 6)}
{indent(subtab(1, "Événements"), 6)}
{indent(subtab(2, "Légende"), 6)}
    }}
    Group {{ Anchor: (Height: 1); Background: #8a9cc0(0.18); }}
    Group {{ Anchor: (Height: 14); }}

    Group #CmPage0 {{
      FlexWeight: 1;
      LayoutMode: Top;
      Group #CmRec {{
        Anchor: (Height: 132);
        Background: (TexturePath: "../CarteMonde/CmFrame.png", Border: 10);
        LayoutMode: Top;
        Padding: (Horizontal: 16, Vertical: 12);
        {lbl("", "Height: 20", "Recommandé pour vous", 14, GOLD, "RenderUppercase: true, LetterSpacing: 2, VerticalAlignment: Center")}
        Group {{
          Anchor: (Height: 84);
          LayoutMode: Left;
          Group {{
            FlexWeight: 1;
            LayoutMode: Top;
            {lbl("CmRecName", "Height: 32", "", 24, "#ffffff", "VerticalAlignment: Center")}
            {lbl("CmRecDesc", "Height: 24", "", 15, "#b8c2d6", "VerticalAlignment: Center", bold=False)}
            {lbl("CmRecCount", "Height: 24", "", 16, CREAM, "VerticalAlignment: Center")}
          }}
          Button #CmRecGo {{
            Anchor: (Width: 112, Height: 42, Top: 22);
            Style: (Default: (Background: (TexturePath: "../CarteMonde/CmBtn.png", Border: 8)), Hovered: (Background: (TexturePath: "../CarteMonde/CmBtnHover.png", Border: 8)), {SOUNDS});
            {lbl("", "Left: 0, Right: 0, Top: 0, Bottom: 0", "Zoomer", 17, "#2a1d08", "RenderUppercase: true, LetterSpacing: 2, HorizontalAlignment: Center, VerticalAlignment: Center")}
          }}
        }}
      }}
      Group {{ Anchor: (Height: 16); }}
      Group {{
        Anchor: (Height: 22);
        LayoutMode: Left;
        {lbl("", "Width: 150", "Marquisats", 15, GOLD, "RenderUppercase: true, LetterSpacing: 2, VerticalAlignment: Center")}
        Group {{ FlexWeight: 1; Anchor: (Height: 1, Top: 11); Background: #e8b34f(0.25); }}
      }}
      Group {{ Anchor: (Height: 8); }}
      Group #CmList {{
        FlexWeight: 1;
        LayoutMode: TopScrolling;
        ScrollbarStyle: $C.@DefaultScrollbarStyle;
        Button #CmCapRow {{
          Anchor: (Height: 64);
          Style: (Default: (Background: #4a6cc0(0.10)), Hovered: (Background: #4a6cc0(0.2)), {SOUNDS});
          Group #CmCapRowSel {{ Background: #e8b34f(0.13); Visible: false; Group {{ Anchor: (Left: 0, Width: 3); Background: #e8b34f; }} }}
          Group {{ Anchor: (Left: 14, Top: 18, Width: 28, Height: 28); Background: "../CarteMonde/CmCrown.png"; }}
          {lbl("CmCapRowName", "Left: 52, Top: 8, Right: 40, Height: 26", "", 19, "#ffd98a", "VerticalAlignment: Center")}
          {lbl("", "Left: 52, Top: 34, Right: 40, Height: 22", "Capitale du royaume  ·  cliquez pour zoomer", 15, "#9aa6bd", "VerticalAlignment: Center", bold=False)}
          {lbl("", "Right: 12, Top: 20, Width: 16, Height: 24", ">", 20, SLATE, "HorizontalAlignment: Center, VerticalAlignment: Center")}
        }}
        Group {{ Anchor: (Height: 4); }}
{rows}
        {lbl("CmEmpty", "Height: 60", "Aucun Marquisat dans ce monde.", 16, SLATE, "HorizontalAlignment: Center, VerticalAlignment: Center")}
      }}
      Group #CmInfo {{
        Anchor: (Height: 214, Top: 8);
        Background: #000000(0.28);
        LayoutMode: Top;
        Padding: (Horizontal: 14, Vertical: 10);
        Visible: false;
        {lbl("CmInfoName", "Height: 30", "", 22, GOLD, "VerticalAlignment: Center")}
        {lbl("CmInfoLord", "Height: 24", "", 16, "#d7e0f0", "VerticalAlignment: Center", bold=False)}
        {lbl("CmInfoPop", "Height: 24", "", 16, "#d7e0f0", "VerticalAlignment: Center", bold=False)}
        {lbl("CmInfoPortal", "Height: 24", "", 16, "#d7e0f0", "VerticalAlignment: Center", bold=False)}
        {lbl("CmInfoDist", "Height: 24", "", 15, SLATE, "VerticalAlignment: Center", bold=False)}
        {lbl("CmInfoDuchies", "Height: 44", "", 15, CREAM, "VerticalAlignment: Start, Wrap: true", bold=False)}
      }}
      {lbl("", "Height: 26, Top: 6", "Survolez un Marquisat pour l'allumer sur la carte ; cliquez pour zoomer dessus et voir ses Duchés.", 13, "#7f8aa3", "VerticalAlignment: Center, Wrap: true", bold=False)}
    }}

    Group #CmPage1 {{
      FlexWeight: 1;
      LayoutMode: TopScrolling;
      ScrollbarStyle: $C.@DefaultScrollbarStyle;
      Visible: false;
{evrows}
      {lbl("CmEvEmpty", "Height: 80", "Aucun événement en cours dans le royaume.", 16, SLATE, "HorizontalAlignment: Center, VerticalAlignment: Center")}
    }}

    Group #CmPage2 {{
      FlexWeight: 1;
      LayoutMode: TopScrolling;
      ScrollbarStyle: $C.@DefaultScrollbarStyle;
      Visible: false;
{legends}
    }}
  }}
}}
// <<< CarteMonde
'''
    return body


def document():
    s = open(PAGE, encoding="utf-8").read()
    pad = " " * 20
    new = indent(block().rstrip("\n"), 20) + "\n"
    if "// >>> CarteMonde" in s:
        a = s.index(pad + "// >>> CarteMonde")
        b = s.index("// <<< CarteMonde", a)
        b = s.index("\n", b) + 1
        s = s[:a] + new + s[b:]
    else:
        anchor = pad + "Group #TabWiki {"
        if anchor not in s:
            raise SystemExit("SystemPage.ui : #TabWiki introuvable")
        a = s.index(anchor)
        s = s[:a] + new + "\n" + s[a:]
    open(PAGE, "w", encoding="utf-8").write(s)


if __name__ == "__main__":
    px = textures()
    document()
    print(f"onglet Carte : {px * 1e-6:.3f} Mpx de textures, bloc >>> CarteMonde ecrit dans {os.path.relpath(PAGE)}")
