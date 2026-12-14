"""Cadre de la cible en haut de l'ecran (2026-12-01), d'apres la capture de reference (« kiodrag » en haut au centre).

Miroir du profil (Hud/ProfileHud.ui, scripts/system/gen_hud_ui.py) : medaillon a DROITE (tete du joueur vise par l'element
PlayerPortrait du client, ou embleme de monstre), losange du niveau a sa pointe basse, cartouche bleu nuit a grecques d'or
qui s'efface vers la gauche ; dedans le nom (or pour un joueur, rouge s'il est PK ; couleur de difficulte pour un monstre),
l'embleme de sa classe a cote du medaillon, la vie (rouge) et le mana (bleu) en barres.

Mesures (capture 854 px de haut = 1080 u) : le haut du medaillon juste sous la boussole (Top 30), son bord droit a
170 u a gauche du centre ; le guide de quete passe dessous au centre (Quest/QuestGuide.ui, ramene a 300 de large).

Ecrit : Hud/TargetHud.ui (hud/TargetHud.java), Hud/HudTargetPlate@2x.png (miroir de HudNameplate@2x.png),
Hud/HudTargetMob@2x.png (embleme des monstres : crane cornu, acier et os).

Usage : python3 scripts/system/gen_target_hud.py [src/main/resources]
Verifier ensuite : python3 scripts/system/check_ui.py
"""
import math, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main", "resources")
HUD = os.path.join(RES, "Common", "UI", "Custom", "Hud")

FRAME_W = 360          # cartouche 290 + medaillon 112 qui le chevauche (= largeur du profil)
GAP = 170              # bord droit du cadre -> centre de l'ecran
# 2026-12-02 : plus de contour noir sur les textes du HUD (demande de l utilisateur)


def label(id_, anchor, size, color, extra="", text=None):
    t = f' Text: "{text}";' if text is not None else ""
    return (f"Label #{id_} {{ Anchor: ({anchor});{t} Style: (FontSize: {size}, RenderBold: true, TextColor: {color}"
            f"{', ' + extra if extra else ''}); }}")


def target_ui():
    w = 2 * (FRAME_W + GAP)
    return f"""// Cadre de la cible (2026-12-01), miroir du profil : genere par scripts/system/gen_target_hud.py, rempli par
// hud/TargetHud.java. Le groupe exterieur ({w} de large) est centre : le cadre occupe sa partie gauche, son bord droit
// est a {GAP} u a gauche du centre de l'ecran. #TgPortraitSlot recoit PlayerPortrait (joueur vise) ; #TgMob = embleme
// d'un monstre sans tete connue ; #TgIcon = repli (icone de classe d'un joueur fictif ou portrait coupe) ; #TgHead = tete
// du monstre vise (objet cache Eldanior_MobHead_<modele>, scripts/system/gen_tetes_monstres.py, 2026-12-06).
Group {{
  Anchor: (Top: 26, Width: {w}, Height: 124);
  LayoutMode: Left;

  Group #TgRoot {{
    Anchor: (Width: {FRAME_W}, Height: 124);
    Visible: false;

    Group {{ Anchor: (Left: 0, Top: 19, Width: 290, Height: 84); Background: "HudTargetPlate.png"; }}

    Group {{
      Anchor: (Left: 248, Top: 4, Width: 112, Height: 112);
      Group {{ Anchor: (Left: 18, Top: 18, Width: 76, Height: 76); Background: "HudPortraitBack.png"; }}
      Group #TgMob {{ Anchor: (Left: 28, Top: 28, Width: 56, Height: 56); Background: "HudTargetMob.png"; Visible: false; }}
      ItemIcon #TgIcon {{ Anchor: (Left: 30, Top: 30, Width: 52, Height: 52); Visible: false; }}
      ItemIcon #TgHead {{ Anchor: (Left: 26, Top: 26, Width: 60, Height: 60); Visible: false; }}
      Group #TgPortraitSlot {{ Anchor: (Left: 26, Top: 26, Width: 60, Height: 60); }}
      Group {{ Anchor: (Left: 0, Top: 0, Width: 112, Height: 112); Background: "HudMedallion.png"; }}
    }}

    Group {{
      Anchor: (Left: 287, Top: 83, Width: 34, Height: 34);
      Background: "HudLevelBadge.png";
      {label("TgLevel", "Left: 0, Top: 0, Width: 34, Height: 34", 15, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "1")}
    }}

    {label("TgName", "Left: 20, Top: 22, Width: 192, Height: 30", 22, "#f2c45e", "HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 13")}
    ItemIcon #TgClass {{ Anchor: (Left: 216, Top: 23, Width: 28, Height: 28); Visible: false; }}

    Group {{
      Anchor: (Left: 16, Top: 58, Width: 230, Height: 14);
      Background: #05070b(0.9);
      ProgressBar #TgHp {{ Anchor: (Left: 1, Top: 1, Width: 228, Height: 12); BarTexturePath: "HudHpFill.png"; Value: 1.0; }}
    }}
    Group #TgManaBox {{
      Anchor: (Left: 16, Top: 76, Width: 230, Height: 9);
      Background: #05070b(0.9);
      ProgressBar #TgMana {{ Anchor: (Left: 1, Top: 1, Width: 228, Height: 7); BarTexturePath: "HudManaFill.png"; Value: 1.0; }}
    }}
  }}
}}
"""


def mirror_plate():
    w, h, img = png.read(os.path.join(HUD, "HudNameplate@2x.png"))
    png.write(os.path.join(HUD, "HudTargetPlate@2x.png"), w, h, [row[::-1] for row in img])
    return w * h


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def mob_emblem(u=56):
    """Crane cornu (embleme d'un monstre dans le medaillon de la cible) : os clair degrade, cornes d'acier, orbites et
    nez sombres, contour noir. Distances signees dans un carre de 52, rendu a 2 px par unite."""
    n, base, ss = u * 2, 52.0, 4
    k = base / n
    INK, BONE_L, BONE_D = (8, 9, 14), (236, 226, 200), (150, 136, 110)
    HORN_L, HORN_D = (196, 120, 96), (110, 44, 38)

    def circ(x, y, cx, cy, r): return math.hypot(x - cx, y - cy) - r

    def box(x, y, cx, cy, hw, hh, r=0.0):
        qx, qy = abs(x - cx) - hw + r, abs(y - cy) - hh + r
        return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r

    def skull(x, y):
        dome = circ(x, y, 26, 24, 14)
        jaw = box(x, y, 26, 37, 9, 6, 3)
        return min(dome, jaw)

    def holes(x, y):
        eyes = min(circ(x, y, 20, 26, 4.2), circ(x, y, 32, 26, 4.2))
        nose = max(abs(x - 26) * 1.6 + (31 - y) - 3.5, y - 35)       # triangle pointe en haut
        teeth = min(box(x, y, 22.5, 40, 0.6, 2.6), box(x, y, 26, 40, 0.6, 2.6), box(x, y, 29.5, 40, 0.6, 2.6))
        return min(eyes, nose, teeth)

    def s(px, py):
        x, y = px * k, py * k
        hl = max(circ(x, y, 11, 12, 11), -circ(x, y, 16, 16, 10.5))     # cornes : croissants (disque moins disque decale)
        hr = max(circ(x, y, 41, 12, 11), -circ(x, y, 36, 16, 10.5))
        hd = min(hl, hr)
        sd = skull(x, y)
        body = min(sd, hd)
        if body > 1.6: return (0, 0, 0), 0.0
        if body > 0: return INK, 1.0
        if sd <= 0:
            if holes(x, y) <= 0: return INK, 1.0
            col = mix(BONE_L, BONE_D, (y - 10) / 34)
            if sd > -2.0 and x + y < 52: col = mix(col, (255, 255, 255), 0.3)
            return col, 1.0
        return mix(HORN_L, HORN_D, y / 24), 1.0

    img = []
    for y in range(n):
        row = []
        for x in range(n):
            acc, aa = [0.0, 0.0, 0.0], 0.0
            for sy in range(ss):
                for sx in range(ss):
                    c, a = s(x + (sx + 0.5) / ss, y + (sy + 0.5) / ss)
                    if a <= 0: continue
                    for i in range(3): acc[i] += c[i] * a
                    aa += a
            row.append([acc[i] / aa for i in range(3)] + [255 * aa / (ss * ss)] if aa > 0 else [0, 0, 0, 0])
        img.append(row)
    png.write(os.path.join(HUD, "HudTargetMob@2x.png"), n, n, img)
    return n * n


def main():
    text = target_ui()
    t = re.sub(r'"(\\.|[^"\\])*"', '', text)
    t = re.sub(r'//[^\n]*', '', t)
    assert t.count("{") == t.count("}") and t.count("(") == t.count(")"), "TargetHud.ui desequilibre"
    with open(os.path.join(HUD, "TargetHud.ui"), "w", encoding="utf-8") as fh:
        fh.write(text)
    px = mirror_plate() + mob_emblem()
    print(f"Cadre de la cible ecrit (Hud/TargetHud.ui, {px / 1e6:.3f} Mpx de textures)")


if __name__ == "__main__":
    main()
