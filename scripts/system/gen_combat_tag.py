"""Indicateur « En combat » au-dessus de la barre d'endurance du jeu (2026-12-06).

Demande de l'utilisateur : « au-dessus de la barre d'energie, un petit indicateur si je suis en combat, et l'enlever quand
ce n'est plus le cas ». Etat de combat : hud/CombatState.java (coup porte ou recu d'une creature, 8 s). Affiche par
hud/SkillBarHud.java (#SkCombat), qui ajoute ce document a cote de Hud/SkillBar.ui.

Position : l'endurance du jeu est centree, 260 u de large, son bas a ~170 u du bas de l'ecran (mesure du 2026-11-30, voir
gen_hud_ui.py) ; la pastille est centree juste au-dessus (bas a 194 u), dans le vide de la rangee des competences
(A/E/R/T a gauche, avis a droite).

Ecrit : Hud/CombatTag.ui, Hud/HudCombatPlate@2x.png (pastille rouge sombre a filet d'or, 168 x 28 u),
Hud/HudCombatSwords@2x.png (deux epees croisees, 22 u). ~0,02 Mpx d'atlas d'interface.

Usage : python3 scripts/system/gen_combat_tag.py [src/main/resources]
Verifier ensuite : python3 scripts/system/check_ui.py
"""
import math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main", "resources")
HUD = os.path.join(RES, "Common", "UI", "Custom", "Hud")

PLATE_W, PLATE_H = 168, 28      # unites (2 px par unite dans la texture)
ICON = 22
BOTTOM = 194                    # bas de la pastille, depuis le bas de l'ecran

GOLD_L = (255, 226, 150)
GOLD = (232, 179, 79)
GOLD_D = (122, 84, 30)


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


def sd_box(px, py, cx, cy, hw, hh, r=0.0):
    qx, qy = abs(px - cx) - hw + r, abs(py - cy) - hh + r
    return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r


def plate():
    """Pastille aux bouts arrondis : fond rouge nuit translucide, filet d'or qui s'efface vers les bouts."""
    w, h, k = PLATE_W * 2, PLATE_H * 2, 2
    r = h / 2

    def s(px, py):
        d = sd_box(px, py, w / 2, h / 2, w / 2 - 0.5, h / 2 - 0.5, r - 0.5)
        if d > 0: return (0, 0, 0), 0.0
        fade = 1 - abs(px - w / 2) / (w / 2)                      # 1 au centre, 0 aux bouts
        if d > -1.2 * k: return mix(GOLD_D, GOLD, fade), 0.55 + 0.4 * fade
        if d > -2.0 * k: return (8, 4, 6), 0.9
        return mix((92, 22, 20), (38, 8, 10), py / h), 0.82
    return w, h, render(w, h, s, ss=3)


def swords():
    """Deux epees croisees (lames acier, gardes et pommeaux or), contour sombre."""
    n = ICON * 2
    base = 52.0
    kk = base / n

    def blade(x, y, ang):
        c, s_ = math.cos(ang), math.sin(ang)
        # repere de l'epee : u le long de la lame (pointe en haut a u = -20), v en travers
        u = (x - 26) * s_ + (y - 26) * c
        v = (x - 26) * c - (y - 26) * s_
        tip = max(abs(v) - 2.7 * min(1.0, (u + 23) / 7.0), -u - 23)      # lame effilee
        lame = max(tip, u - 8)
        garde = sd_box(u, v, 10, 0, 1.8, 7.0, 1)
        poignee = sd_box(u, v, 15.5, 0, 4, 1.8)
        pommeau = math.hypot(u - 21, v) - 3.2
        return lame, min(garde, poignee, pommeau)

    def s(px, py):
        x, y = px * kk, py * kk
        l1, g1 = blade(x, y, math.radians(45))
        l2, g2 = blade(x, y, math.radians(-45))
        d = min(l1, g1, l2, g2)
        if d > 2.2: return (0, 0, 0), 0.0
        if d > 0: return (12, 8, 6), 1.0
        if min(g1, g2) <= 0:
            return mix(GOLD_L, GOLD_D, y / base), 1.0
        col = mix((246, 248, 252), (150, 160, 178), y / base)
        if min(l1, l2) > -1.0: col = mix(col, (255, 255, 255), 0.35)
        return col, 1.0
    return n, n, render(n, n, s, ss=4)


def document():
    lw = PLATE_W - 34 - 12
    return f"""// Indicateur « En combat » (2026-12-06), genere par scripts/system/gen_combat_tag.py, affiche par hud/SkillBarHud.java
// (#SkCombat) selon hud/CombatState.java. Centre juste au-dessus de la barre d'endurance du jeu.
Group {{
  Anchor: (Bottom: {BOTTOM}, Width: {PLATE_W}, Height: {PLATE_H});

  Group #SkCombat {{
    Anchor: (Left: 0, Top: 0, Width: {PLATE_W}, Height: {PLATE_H});
    Background: "HudCombatPlate.png";
    Visible: false;
    Group {{ Anchor: (Left: 14, Top: {(PLATE_H - ICON) // 2}, Width: {ICON}, Height: {ICON}); Background: "HudCombatSwords.png"; }}
    Label {{ Anchor: (Left: 40, Top: 0, Width: {lw}, Height: {PLATE_H}); Text: "EN COMBAT"; Style: (FontSize: 15, RenderBold: true, TextColor: #ffd2c4, HorizontalAlignment: Center, VerticalAlignment: Center); }}
  }}
}}
"""


def main():
    os.makedirs(HUD, exist_ok=True)
    total = 0
    for name, (w, h, img) in (("HudCombatPlate", plate()), ("HudCombatSwords", swords())):
        png.write(os.path.join(HUD, name + "@2x.png"), w, h, img)
        total += w * h
    with open(os.path.join(HUD, "CombatTag.ui"), "w", encoding="utf-8") as fh:
        fh.write(document())
    print(f"Indicateur de combat ecrit (Hud/CombatTag.ui, {total / 1e6:.3f} Mpx de textures)")


main()
