"""Notifications en haut a droite, au-dessus du suivi des quetes (2026-12-06) : Common/UI/Custom/Hud/NotifHud.ui + textures
Nt*, pilote par hud/NotifHud.java.

Demande de l'utilisateur (capture « This land is protected. / You cannot open containers in this area. ») : cadre bleu
nuit a liseré, icone de couleur a gauche (« ! » rouge pour un danger), titre blanc en gras, detail dessous dans la couleur
du style. Toutes les notifications du mod sauf les passifs et l'esquive (qui restent en bas a droite, fil du jeu).

Interface dessinee dans 1080 unites de haut ; le bandeau d'infos occupe le haut (44 u), le suivi des quetes commence a
Top 290 : 3 notifications au plus entre les deux. Textures a 2 px par unite, ~0,01 Mpx.

Usage : python3 scripts/system/gen_notif_hud.py [src/main/resources]
Verifier ensuite : python3 scripts/system/check_ui.py Hud/NotifHud.ui --java src/main/java/com/eldanior/system/hud/NotifHud.java=Hud/NotifHud.ui
"""
import math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main", "resources")
HUD = os.path.join(RES, "Common", "UI", "Custom", "Hud")
SLOTS = 3                                     # = NotifHud.SLOTS
KINDS = ("Info", "Success", "Warning", "Danger")   # = NotifHud.Kind.icon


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
    os.makedirs(HUD, exist_ok=True)
    png.write(os.path.join(HUD, name + "@2x.png"), w, h, img)
    return w * h


def rbox(px, py, w, h, r, inset=0.0):
    hw, hh = w / 2 - inset, h / 2 - inset
    qx, qy = abs(px - w / 2) - hw + r, abs(py - h / 2) - hh + r
    return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r


def seg(px, py, ax, ay, bx, by):
    """Distance au segment AB."""
    vx, vy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * vx + (py - ay) * vy) / (vx * vx + vy * vy)))
    return math.hypot(px - ax - vx * t, py - ay - vy * t)


# ---------------------------------------------------------------- textures
def frame(n=64):
    """Cadre (9 tranches, bord 8) : bleu nuit presque opaque, liseré ardoise, reflet discret en haut."""
    def s(px, py):
        d = rbox(px, py, n, n, 5)
        if d > 0: return (0, 0, 0), 0.0
        if d > -2.2: return (66, 76, 106), 0.95
        col = mix((24, 30, 48), (14, 18, 31), py / n)
        if py < 5: col = mix(col, (52, 62, 92), 0.5 * (1 - py / 5))
        return col, 0.93
    return n, n, render(n, n, s, ss=3)


RED, AMBER, GREEN, GOLD = (232, 72, 78), (240, 166, 64), (78, 196, 112), (232, 179, 79)
WHITE, INK = (250, 250, 252), (16, 18, 26)


def icon(kind, u=26):
    n = u * 2
    c = n / 2

    def s(px, py):
        if kind == "Danger":                                        # « ! » rouge seul, comme la capture
            if seg(px, py, c, 7, c, 33) < 4.6: return RED, 1.0
            if math.hypot(px - c, py - 43) < 4.8: return RED, 1.0
            return (0, 0, 0), 0.0
        if kind == "Warning":                                       # triangle ambre, « ! » sombre
            # triangle arrondi : pointe en haut
            ax, ay, bx, by, cx2, cy2 = c, 5, 3, n - 5, n - 3, n - 5
            def side(x1, y1, x2, y2):
                return (x2 - x1) * (py - y1) - (y2 - y1) * (px - x1)
            d1, d2, d3 = side(ax, ay, bx, by), side(bx, by, cx2, cy2), side(cx2, cy2, ax, ay)
            inside = (d1 >= 0 and d2 >= 0 and d3 >= 0) or (d1 <= 0 and d2 <= 0 and d3 <= 0)
            edge = min(seg(px, py, ax, ay, bx, by), seg(px, py, bx, by, cx2, cy2), seg(px, py, cx2, cy2, ax, ay))
            if not inside and edge > 2.2: return (0, 0, 0), 0.0
            if seg(px, py, c, 18, c, 33) < 3.2: return INK, 1.0
            if math.hypot(px - c, py - 40) < 3.4: return INK, 1.0
            return AMBER, 1.0
        r = math.hypot(px - c, py - c)
        if kind == "Success":                                       # disque vert, coche blanche
            if r > c - 2: return (0, 0, 0), 0.0
            if min(seg(px, py, 14, 27, 22, 35), seg(px, py, 22, 35, 38, 17)) < 3.4: return WHITE, 1.0
            return GREEN, 1.0
        # Info : anneau or, « i » or
        if r > c - 2: return (0, 0, 0), 0.0
        if r > c - 5.5: return GOLD, 1.0
        if math.hypot(px - c, py - 15) < 3.4: return GOLD, 1.0
        if seg(px, py, c, 23, c, 37) < 3.0: return GOLD, 1.0
        return (12, 15, 26), 0.6
    return n, n, render(n, n, s)


# ---------------------------------------------------------------- document
# Hauteurs FIXES (v2, 2026-12-06 : « 2 a 3 notifications selon l'espace, pas une par une ») : une notification complete
# (titre + detail sur 2 lignes au plus) fait FULL_H, une notification courte (titre seul) MINI_H, plus GAP dessous.
# NotifHud.java en montre autant que la place AVAIL le permet (memes valeurs que FULL_H/MINI_H/GAP/AVAIL du Java).
TOP, AVAIL = 52, 236                          # du bandeau d'infos (44 u) au suivi des quetes (Top 290)
FULL_H, MINI_H, GAP = 72, 40, 6


def icons(prefix, i):
    return "\n".join(
        f'            Group #{prefix}{i}{k} {{ Anchor: (Left: 0, Top: 0, Width: 24, Height: 24); Background: "Nt{k}.png"; Visible: false; }}'
        for k in KINDS)


def slot(i):
    return f'''  Group #NtSlot{i} {{
    Anchor: (Height: {FULL_H + GAP});
    LayoutMode: Top;
    Visible: false;
    Group {{
      Anchor: (Height: {FULL_H});
      LayoutMode: Top;
      Background: (TexturePath: "NtFrame.png", Border: 8);
      Padding: (Left: 14, Right: 16, Top: 8, Bottom: 6);
      Group {{
        Anchor: (Height: 24);
        LayoutMode: Left;
        Group {{
          Anchor: (Width: 24, Height: 24);
{icons("NtIcon", i)}
        }}
        Label #NtTitle{i} {{
          FlexWeight: 1;
          Anchor: (Left: 10);
          Style: (FontSize: 17, RenderBold: true, TextColor: #ffffff, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 12);
        }}
      }}
      Group {{
        Anchor: (Top: 2, Height: 34);
        LayoutMode: Left;
        Group {{ Anchor: (Width: 34); }}
        Label #NtBody{i} {{
          FlexWeight: 1;
          Style: (FontSize: 14, TextColor: #ff8585, Wrap: true);
        }}
      }}
    }}
  }}
  Group #NtMini{i} {{
    Anchor: (Height: {MINI_H + GAP});
    LayoutMode: Top;
    Visible: false;
    Group {{
      Anchor: (Height: {MINI_H});
      LayoutMode: Left;
      Background: (TexturePath: "NtFrame.png", Border: 8);
      Padding: (Left: 14, Right: 16, Top: 8, Bottom: 8);
      Group {{
        Anchor: (Width: 24, Height: 24);
{icons("NtMiniIcon", i)}
      }}
      Label #NtMiniTitle{i} {{
        FlexWeight: 1;
        Anchor: (Left: 10);
        Style: (FontSize: 17, RenderBold: true, TextColor: #ffffff, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 12);
      }}
    }}
  }}'''


def document():
    return f'''// Notifications en haut a droite, au-dessus du suivi des quetes (hud/NotifHud.java, 2026-12-06).
// Genere par scripts/system/gen_notif_hud.py : modifier le script, pas ce fichier.
// Hauteurs fixes : #NtSlot<i> (titre + detail) ou #NtMini<i> (titre seul), un seul des deux visible par rang.
Group {{
  Anchor: (Right: 14, Top: {TOP}, Width: 400, Height: {AVAIL});
  LayoutMode: Top;

{chr(10).join(slot(i) for i in range(SLOTS))}
}}
'''


if __name__ == "__main__":
    total = save("NtFrame", *frame())
    for k in KINDS:
        total += save("Nt" + k, *icon(k))
    path = os.path.join(HUD, "NotifHud.ui")
    with open(path, "w", encoding="utf-8") as f:
        f.write(document())
    print("ecrit", path, "-", total, "px de textures")
