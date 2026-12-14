"""Ecran d'intro de la premiere connexion (2026-12-03) : fond noir, un seul bouton texte « Rejoindre le Serveur », puis un
mini-film de runes de couleur qui volent partout et finissent par dessiner, dans le noir, le contour des 5 classes de base ;
les cartes apparaissent, le joueur choisit sa classe dans cette meme fenetre, puis le noir se leve (v2, meme jour).

Ecrit :
  - Common/UI/Custom/Accueil/Intro.ui            (lu par accueil/IntroPage.java)
  - Common/UI/Custom/Accueil/Intro/IntroRuneNN@2x.png  (12 glyphes blancs avec lueur, teintes dans le .ui par Color:)

Le .ui ne contient que des elements fixes ; IntroPage deplace les runes (#IR<i>.Anchor) image par image, devoile les cartes
(#ICard<k>, voiles #IVeilA/B/C<k>), remplit noms et descriptions, et a la fin bascule le fondu (#IBlack puis #IFade<k>).
Atlas des textures d'interface : 12 x 96 x 96 = 0,11 Mpx ; les illustrations des cartes (ChapArt<Classe>C) existent deja.

Usage : python3 scripts/accueil/gen_intro_ui.py [src/main/resources]
"""
import math, os, random, sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'rune_aura_icons'))
import png  # noqa: E402

RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources")
OUT = os.path.join(RES, "Common", "UI", "Custom", "Accueil")
IMG = os.path.join(OUT, "Intro")

# Doit correspondre a accueil/IntroPage.java
FAR, MID, NEAR = 120, 60, 20            # runes lointaines (petites, pales), moyennes, proches (grandes, vives) : 200 en tout
FADES = 8                               # calques du fondu, du plus sombre (#IFade0) au plus clair
STAGE_W, STAGE_H = 1920, 1080
# Cartes des classes (Welcome.BASE_CLASSES, dans cet ordre) : illustrations de l'accueil, deja dans l'atlas
CLASS_ARTS = ["Guerrier", "Mage", "Archer", "Assassin", "Marchand"]
CARD_W, CARD_H, CARD_GAP, CARD_TOP = 290, 560, 36, 200
CARD_X0 = (STAGE_W - (len(CLASS_ARTS) * CARD_W + (len(CLASS_ARTS) - 1) * CARD_GAP)) // 2      # 163

GLYPH = 96                              # taille du glyphe @2x (affiche de 16 a 64)

# Glyphes inspires des runes anciennes, en segments dans un carre unite (0 en haut a gauche).
GLYPHS = [
    [((.38, .14), (.38, .86)), ((.38, .34), (.68, .17)), ((.38, .54), (.68, .37))],                       # ᚠ
    [((.32, .86), (.32, .18)), ((.32, .18), (.68, .38)), ((.68, .38), (.68, .86))],                       # ᚢ
    [((.38, .14), (.38, .86)), ((.38, .30), (.66, .50)), ((.66, .50), (.38, .70))],                       # ᚦ
    [((.38, .14), (.38, .86)), ((.38, .17), (.66, .35)), ((.38, .40), (.66, .58))],                       # ᚨ
    [((.64, .18), (.36, .50)), ((.36, .50), (.64, .82))],                                                 # ᚲ
    [((.27, .18), (.73, .82)), ((.73, .18), (.27, .82))],                                                 # ᚷ
    [((.33, .14), (.33, .86)), ((.67, .14), (.67, .86)), ((.33, .38), (.67, .62))],                       # ᚺ
    [((.50, .14), (.50, .86)), ((.50, .48), (.27, .18)), ((.50, .48), (.73, .18))],                       # ᛉ
    [((.64, .14), (.36, .40)), ((.36, .40), (.64, .60)), ((.64, .60), (.36, .86))],                       # ᛊ
    [((.50, .14), (.50, .86)), ((.50, .14), (.27, .40)), ((.50, .14), (.73, .40))],                       # ᛏ
    [((.50, .14), (.30, .42)), ((.50, .14), (.70, .42)), ((.30, .42), (.70, .86)), ((.70, .42), (.30, .86))],  # ᛟ
    [((.28, .18), (.28, .82)), ((.72, .18), (.72, .82)), ((.28, .18), (.72, .82)), ((.72, .18), (.28, .82))],  # ᛞ
]
RING = {1, 4, 7, 10}                    # quelques glyphes cercles d'un sceau fin

# Couleurs des runes (teinte du glyphe blanc) : vives et bien distinctes.
COLORS = ["#ff4d4d", "#ff9a3c", "#ffd54a", "#9dff5c", "#3cffb0", "#3ce0ff", "#4d8bff", "#8a5cff",
          "#e05cff", "#ff5ca8", "#ffffff", "#b8f4ff"]
ALPHA = {"far": 0.55, "mid": 0.8, "near": 1.0}


def seg_dist(px, py, a, b):
    ax, ay = a; bx, by = b
    dx, dy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)))
    return math.hypot(px - (ax + t * dx), py - (ay + t * dy))


def glyph(n):
    """Glyphe blanc : trait net (coeur) + lueur douce ; alpha seul, la couleur vient de la teinte du .ui."""
    segs = GLYPHS[n]
    core, glow = 0.034, 0.16              # demi-epaisseur du trait, portee de la lueur (en unites)
    img = []
    for y in range(GLYPH):
        row = []
        for x in range(GLYPH):
            px, py = (x + 0.5) / GLYPH, (y + 0.5) / GLYPH
            d = min(seg_dist(px, py, a, b) for a, b in segs)
            if n in RING:
                d = min(d, abs(math.hypot(px - .5, py - .5) - .43) + 0.012)
            a = 0.0
            if d < core + 0.012:
                a = 1.0 if d <= core else 1.0 - (d - core) / 0.012
            if d < glow:
                g = (1.0 - d / glow) ** 2.2 * 0.55
                a = max(a, g)
            # le coeur est presque blanc ; la lueur prend toute la teinte
            row.append([255, 255, 255, 255 * a])
        img.append(row)
    return img


def rune_elements():
    rng = random.Random(20261203)
    out = []
    for i in range(FAR + MID + NEAR):
        tier = "far" if i < FAR else "mid" if i < FAR + MID else "near"
        g = rng.randrange(len(GLYPHS))
        c = rng.choice(COLORS)
        out.append('      Group #IR%d { Anchor: (Left: -200, Top: -200, Width: 24, Height: 24); '
                   'Background: (TexturePath: "Intro/IntroRune%02d.png", Color: %s(%s)); Visible: false; }'
                   % (i, g, c, ALPHA[tier]))
    return "\n".join(out)


def card(k):
    x = CARD_X0 + k * (CARD_W + CARD_GAP)
    name = 'FontName: "Secondary", FontSize: 30, RenderBold: true, RenderUppercase: true, TextColor: #f2c45e, HorizontalAlignment: Center, VerticalAlignment: Center'
    edges = "\n".join('        Group { Anchor: (%s); Background: %s; }' % (a, c) for a, c in [
        ("Left: 0, Top: 0, Width: %d, Height: 1" % CARD_W, "#3d4660"), ("Left: 0, Top: %d, Width: %d, Height: 1" % (CARD_H - 1, CARD_W), "#3d4660"),
        ("Left: 0, Top: 0, Width: 1, Height: %d" % CARD_H, "#3d4660"), ("Left: %d, Top: 0, Width: 1, Height: %d" % (CARD_W - 1, CARD_H), "#3d4660")])
    sel = "\n".join('          Group { Anchor: (%s); Background: #f2c45e; }' % a for a in [
        "Left: 0, Top: 0, Width: %d, Height: 3" % CARD_W, "Left: 0, Top: %d, Width: %d, Height: 3" % (CARD_H - 3, CARD_W),
        "Left: 0, Top: 0, Width: 3, Height: %d" % CARD_H, "Left: %d, Top: 0, Width: 3, Height: %d" % (CARD_W - 3, CARD_H)])
    veils = "\n".join('        Group #IVeil%s%d { Anchor: (Left: 0, Top: 0, Width: %d, Height: %d); Background: #000000(%s); Visible: false; }'
                      % (n, k, CARD_W, CARD_H, al) for n, al in (("A", "0.8"), ("B", "0.55"), ("C", "0.3")))
    return """      Button #ICard%d {
        Anchor: (Left: %d, Top: %d, Width: %d, Height: %d);
        Visible: false;
        Style: (Default: (Background: #070a12(0.95)), Hovered: (Background: #141c30(0.97)), Pressed: (Background: #0a0e18), Sounds: $C.@ButtonSounds);
%s
        Group #ICardSel%d {
          Anchor: (Left: 0, Top: 0, Width: %d, Height: %d);
          Visible: false;
%s
        }
        Group { Anchor: (Left: 30, Top: 18, Width: 230, Height: 416); Background: (TexturePath: "ChapArt%sC.png"); }
        Label #ICardName%d { Anchor: (Left: 10, Top: 444, Width: 270, Height: 44); Style: (%s); }
        Label #ICardTag%d {
          Anchor: (Left: 16, Top: 490, Width: 258, Height: 60);
          Style: (FontSize: 15, RenderBold: true, TextColor: #c9d2de, HorizontalAlignment: Center, Wrap: true);
        }
%s
      }""" % (k, x, CARD_TOP, CARD_W, CARD_H, edges, k, CARD_W, CARD_H, sel, CLASS_ARTS[k], k, name, k, veils)


def ui():
    fades = []
    for k in range(FADES):
        alpha = round(0.9 * (1 - (k + 1) / (FADES + 1)), 2)       # 0.8, 0.7 ... 0.1
        fades.append('  Group #IFade%d { Anchor: (Full: 0); Background: #000000(%s); Visible: false; }' % (k, alpha))
    label = 'FontName: "Secondary", FontSize: 46, RenderBold: true, HorizontalAlignment: Center, VerticalAlignment: Center'
    pick = 'FontName: "Secondary", FontSize: 30, RenderBold: true, RenderUppercase: true, HorizontalAlignment: Center, VerticalAlignment: Center'
    return """$C = "../Common.ui";

// Intro de la premiere connexion (accueil/IntroPage) : fond noir, bouton « Rejoindre le Serveur », runes volantes qui
// dessinent les 5 classes de base, choix de la classe dans cette fenetre, puis le noir se leve.
// Genere par scripts/accueil/gen_intro_ui.py : ne pas modifier a la main.
Group {
  // ---- fond : noir plein ; a la fin, calques de fondu de plus en plus clairs (la vue du joueur revient) ----
  Group #IBlack { Anchor: (Full: 0); Background: #000000; }
%s

  Group {
    Anchor: (Full: 0);
    LayoutMode: Middle;

    Group #IStage {
      Anchor: (Width: %d, Height: %d);

      // ---- titre, cartes des classes, description et choix : devoiles par IntroPage ----
      Label #ITitle {
        Anchor: (Left: 0, Top: 62, Width: %d, Height: 70);
        Text: "Choisissez votre voie";
        Visible: false;
        Style: (FontName: "Secondary", FontSize: 54, RenderBold: true, TextColor: #f2c45e, HorizontalAlignment: Center, VerticalAlignment: Center);
      }
      Label #ISub {
        Anchor: (Left: 0, Top: 134, Width: %d, Height: 36);
        Text: "Les runes ont tracé cinq chemins. Lequel sera le vôtre ?";
        Visible: false;
        Style: (FontSize: 19, RenderBold: true, TextColor: #b9a2d8, HorizontalAlignment: Center, VerticalAlignment: Center);
      }
%s
      Label #IDesc {
        Anchor: (Left: 310, Top: 806, Width: 1300, Height: 104);
        Visible: false;
        Style: (FontSize: 18, RenderBold: true, TextColor: #d1dae6, HorizontalAlignment: Center, Wrap: true);
      }
      TextButton #IPick {
        Anchor: (Left: 610, Top: 924, Width: 700, Height: 72);
        Text: "Choisir";
        Visible: false;
        Style: (
          Default: (Background: #2a1f0c(0.92), LabelStyle: (%s, TextColor: #f2c45e)),
          Hovered: (Background: #4a3614(0.95), LabelStyle: (%s, TextColor: #fff1c4)),
          Pressed: (Background: #1a1408, LabelStyle: (%s, TextColor: #c58643)),
          Sounds: $C.@ButtonSounds
        );
      }

      // ---- runes : lointaines (0-%d), moyennes, proches ; placees par IntroPage ----
%s

      // ---- le seul bouton de l'ecran d'accueil ----
      TextButton #IJoin {
        Anchor: (Left: 560, Top: 500, Width: 800, Height: 80);
        Text: "Rejoindre le Serveur";
        Style: (
          Default: (LabelStyle: (%s, TextColor: #d9b45a)),
          Hovered: (LabelStyle: (%s, TextColor: #fff1c4)),
          Pressed: (LabelStyle: (%s, TextColor: #a8823a)),
          Sounds: $C.@ButtonSounds
        );
      }
    }
  }
}
""" % ("\n".join(fades), STAGE_W, STAGE_H, STAGE_W, STAGE_W, "\n".join(card(k) for k in range(len(CLASS_ARTS))),
       pick, pick, pick, FAR - 1, rune_elements(), label, label, label)


def main():
    os.makedirs(IMG, exist_ok=True)
    for n in range(len(GLYPHS)):
        img = glyph(n)
        png.write(os.path.join(IMG, "IntroRune%02d@2x.png" % n), GLYPH, GLYPH, img)
    with open(os.path.join(OUT, "Intro.ui"), "w", encoding="utf-8") as f:
        f.write(ui())
    print("ecrit Intro.ui et %d glyphes dans %s" % (len(GLYPHS), IMG))


if __name__ == "__main__":
    main()
