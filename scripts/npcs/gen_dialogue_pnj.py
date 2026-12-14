"""Dialogue cinematique avec un PNJ (2026-12-06) : Common/UI/Custom/Npc/NpcDialogue.ui + textures Dlg*, pilote par
guards/NpcTalkPage (camera : guards/NpcDialogue).

Demande de l'utilisateur (captures « Wynn the Weaver » / « Brom Copperhand ») : plus de fenetre au milieu de l'ecran ; le HUD
disparait, la camera s'approche du visage du PNJ et il parle en bas de l'ecran :
  - fondu noir montant du bas de l'ecran (DlgFade) ;
  - nom du PNJ en capitales or clair, filet d'or avec un petit losange dessous (DlgDivider) ;
  - replique en blanc, centree ;
  - ses services en lignes cerclees (bulle a gauche, souris a droite : DlgChoice / DlgBubble / DlgMouse) ;
  - en bas : [Echap] Partir et (s'il a d'autres repliques) [souris] Continuer.

Npc/Talk.ui (ancienne carte) n'est plus utilise depuis la suppression de FamilierChoicePage (2026-12-06).
Textures a 2 px par unite (le client prend Nom@2x.png pour "Nom.png"), ~0,05 Mpx au total (atlas presque plein, voir la
memoire ui-texture-atlas-limit).

Usage : python3 scripts/npcs/gen_dialogue_pnj.py [src/main/resources]
Verifier ensuite : python3 scripts/system/check_ui.py Npc/NpcDialogue.ui --java src/main/java/com/eldanior/system/guards/NpcTalkPage.java=Npc/NpcDialogue.ui
"""
import math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main", "resources")
NPC = os.path.join(RES, "Common", "UI", "Custom", "Npc")
OPTIONS = 5                                   # = NpcTalkPage.OPTIONS

GOLD_L = (255, 232, 168)
GOLD = (214, 176, 98)
GOLD_D = (122, 92, 40)
INK = (5, 7, 11)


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
    os.makedirs(NPC, exist_ok=True)
    png.write(os.path.join(NPC, name + "@2x.png"), w, h, img)
    return w * h


def rbox(px, py, w, h, r, inset=0.0):
    """Distance signee a un rectangle arrondi (w x h, rayon r) retreci de inset."""
    hw, hh = w / 2 - inset, h / 2 - inset
    qx, qy = abs(px - w / 2) - hw + r, abs(py - h / 2) - hh + r
    return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r


# ---------------------------------------------------------------- textures
def fade(w=8, h=256):
    """Fondu du bas de l'ecran : transparent en haut, presque noir en bas (etire sur toute la largeur)."""
    def s(px, py):
        t = py / h
        a = 0.92 * (t * t * (3 - 2 * t)) ** 1.15
        return INK, a
    return w, h, render(w, h, s, ss=1)


def divider(u_w=420, u_h=14):
    """Filet d'or sous le nom, qui s'efface vers les bords, et petit losange au centre, pointe en bas."""
    w, h = u_w * 2, u_h * 2
    cx, ly = w / 2, 6

    def s(px, py):
        dx = abs(px - cx)
        dm = abs(px - cx) + abs(py - (ly + 6)) * 1.0              # losange (demi-diagonale 7 px), sous la ligne
        if dm < 7.5:
            if dm > 5.5: return GOLD, 1.0
            return mix((40, 30, 14), (12, 10, 8), (py - ly) / 12), 0.95
        if ly - 1 <= py < ly + 1:
            k = max(0.0, 1 - dx / (w / 2)) ** 0.7
            return mix(GOLD, GOLD_L, 1 - dx / (w / 2)), 0.9 * k
        return (0, 0, 0), 0.0
    return w, h, render(w, h, s, ss=3)


def choice(hover=False, n=64):
    """Ligne de choix (9 tranches, bord 8) : capsule sombre translucide, liseré clair (or au survol)."""
    def s(px, py):
        d = rbox(px, py, n, n, 7)
        if d > 0: return (0, 0, 0), 0.0
        if d > -2.2: return ((240, 214, 140) if hover else (196, 203, 222)), 0.95
        if d > -3.4: return INK, 0.6
        top = mix((30, 38, 56), (12, 16, 26), py / n) if hover else mix((18, 22, 34), (8, 10, 16), py / n)
        return top, 0.86 if hover else 0.74
    return n, n, render(n, n, s, ss=3)


def key(n=64):
    """Touche (« Echap ») : cadre arrondi or sourd sur fond sombre (9 tranches, bord 8)."""
    def s(px, py):
        d = rbox(px, py, n, n, 8)
        if d > 0: return (0, 0, 0), 0.0
        if d > -2.4: return (176, 156, 108), 0.95
        return (10, 10, 12), 0.45
    return n, n, render(n, n, s, ss=3)


def bubble(u=20):
    """Bulle de dialogue claire (trois points sombres), devant chaque choix."""
    n = u * 2
    c = n / 2

    def s(px, py):
        r = math.hypot(px - c, py - c + 2)
        tail = py > c + 8 and px < c - 2 and (px - (c - 14)) * 0.9 + (py - (c + 16)) * -0.9 > -6 and py < c + 17 and px > c - 15
        if r < 15 or tail:
            for k in (-7, 0, 7):
                if math.hypot(px - (c + k), py - (c - 2)) < 2.6: return (22, 28, 40), 1.0
            return (216, 222, 234), 1.0
        return (0, 0, 0), 0.0
    return n, n, render(n, n, s, ss=4)


def mouse(u_w=16, u_h=22):
    """Souris, bouton gauche en or (cliquer pour choisir / continuer)."""
    w, h = u_w * 2, u_h * 2
    cx, cy = w / 2, h / 2

    def s(px, py):
        d = rbox(px - 2, py - 2, w - 4, h - 4, 12)
        if d > 0: return (0, 0, 0), 0.0
        if d > -2.6: return (222, 226, 236), 1.0
        if py < cy - 2 and px < cx - 1 and d < -3.6: return GOLD_L, 1.0        # bouton gauche
        if abs(px - cx) < 1.2 and py < cy - 2: return (222, 226, 236), 1.0      # separation des boutons
        if abs(py - (cy - 2)) < 1.2: return (222, 226, 236), 1.0
        return (14, 16, 22), 0.55
    return w, h, render(w, h, s, ss=4)


# ---------------------------------------------------------------- document
SOUNDS = "Sounds: $C.@ButtonSounds"


def option(i):
    return f'''      Group #TalkOptRow{i} {{
        Anchor: (Top: 8, Height: 42);
        LayoutMode: Center;
        Visible: false;
        Button #TalkOpt{i} {{
          Anchor: (Width: 640);
          LayoutMode: Left;
          Padding: (Left: 14, Right: 16);
          Style: (Default: (Background: (TexturePath: "DlgChoice.png", Border: 8)), Hovered: (Background: (TexturePath: "DlgChoiceHover.png", Border: 8)), Pressed: (Background: (TexturePath: "DlgChoiceHover.png", Border: 8)), {SOUNDS});
          Group {{ Anchor: (Width: 20, Height: 20, Top: 11); Background: "DlgBubble.png"; }}
          Label #TalkOptTitle{i} {{
            Anchor: (Width: 130, Left: 12);
            Style: (FontSize: 17, RenderBold: true, TextColor: #f4efe2, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 12);
          }}
          Label #TalkOptDesc{i} {{
            FlexWeight: 1;
            Style: (FontSize: 15, TextColor: #9aa4b6, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11);
          }}
          Group {{ Anchor: (Width: 16, Height: 22, Top: 10, Left: 8); Background: "DlgMouse.png"; }}
        }}
      }}'''


def document():
    return f'''$C = "../Common.ui";

// Dialogue cinematique avec un PNJ (guards/NpcTalkPage ; camera et HUD : guards/NpcDialogue).
// Genere par scripts/npcs/gen_dialogue_pnj.py : modifier le script, pas ce fichier.
Group {{

  // fondu noir qui monte du bas de l'ecran
  Group {{ Anchor: (Left: 0, Right: 0, Bottom: 0, Height: 560); Background: "DlgFade.png"; }}

  Group {{
    Anchor: (Left: 0, Right: 0, Bottom: 28, Height: 520);
    LayoutMode: Center;

    Group #TalkBox {{
      Anchor: (Width: 900);
      LayoutMode: Top;

      // pousse le contenu en bas
      Group {{ FlexWeight: 1; }}

      Label #TalkName {{
        Anchor: (Height: 34);
        Style: (FontName: "Secondary", FontSize: 27, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #f6e2a8, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 16);
      }}
      Group {{
        Anchor: (Top: 2, Height: 14);
        LayoutMode: Center;
        Group {{ Anchor: (Width: 420, Height: 14); Background: "DlgDivider.png"; }}
      }}

      Group {{
        Anchor: (Top: 12);
        LayoutMode: Top;
        Padding: (Left: 70, Right: 70);
        Label #TalkText {{
          Style: (FontSize: 19, TextColor: #f2f3f6, Wrap: true, HorizontalAlignment: Center);
        }}
      }}

      Group {{
        Anchor: (Top: 12);
        LayoutMode: Top;
{chr(10).join(option(i) for i in range(OPTIONS))}
      }}

      Group {{
        Anchor: (Top: 16, Height: 36);
        LayoutMode: Center;

        Button #TalkBye {{
          Anchor: (Width: 136, Height: 36);
          LayoutMode: Left;
          Padding: (Left: 6, Right: 6);
          Style: (Default: (Background: #000000(0)), Hovered: (Background: #ffffff(0.07)), Pressed: (Background: #ffffff(0.12)), {SOUNDS});
          Group {{
            Anchor: (Width: 50, Height: 26, Top: 5);
            Background: (TexturePath: "DlgKey.png", Border: 8);
            Label {{
              Anchor: (Left: 0, Top: 0, Width: 50, Height: 26);
              Text: "Échap";
              Style: (FontSize: 13, RenderBold: true, TextColor: #d9c79a, HorizontalAlignment: Center, VerticalAlignment: Center);
            }}
          }}
          Label {{
            FlexWeight: 1;
            Anchor: (Left: 10);
            Text: "Partir";
            Style: (FontSize: 19, TextColor: #b3a582, VerticalAlignment: Center);
          }}
        }}

        Group #TalkNextGap {{ Anchor: (Width: 40); Visible: false; }}

        Button #TalkNext {{
          Anchor: (Width: 160, Height: 36);
          LayoutMode: Left;
          Padding: (Left: 8, Right: 6);
          Visible: false;
          Style: (Default: (Background: #000000(0)), Hovered: (Background: #ffffff(0.07)), Pressed: (Background: #ffffff(0.12)), {SOUNDS});
          Group {{ Anchor: (Width: 16, Height: 22, Top: 7); Background: "DlgMouse.png"; }}
          Label {{
            FlexWeight: 1;
            Anchor: (Left: 10);
            Text: "Continuer";
            Style: (FontSize: 19, TextColor: #f0dfaa, VerticalAlignment: Center);
          }}
        }}
      }}
    }}
  }}
}}
'''


if __name__ == "__main__":
    total = 0
    total += save("DlgFade", *fade())
    total += save("DlgDivider", *divider())
    total += save("DlgChoice", *choice())
    total += save("DlgChoiceHover", *choice(True))
    total += save("DlgKey", *key())
    total += save("DlgBubble", *bubble())
    total += save("DlgMouse", *mouse())
    path = os.path.join(NPC, "NpcDialogue.ui")
    with open(path, "w", encoding="utf-8") as f:
        f.write(document())
    print("ecrit", path, "-", total, "px de textures")
