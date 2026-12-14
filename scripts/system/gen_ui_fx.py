"""Effets de transition des fenetres du mod (2026-12-07, demande : « transitions et effets visuels, fondus »).

Les .ui des mods n'ont ni opacite ni animation a duree ; seul l'element Sprite (feuille d'images, FramesPerSecond,
RepeatCount, KeepLastFrame) bouge. Chaque effet est donc une petite feuille jouee UNE fois, inseree a la volee par le
serveur (gui/UiFx : ui.clear(hote) + ui.append(hote, "Fx/<Effet>.ui")), ce qui la rejoue depuis le debut.

Atlas d'interface presque plein (~62 / 67 Mpx) : cadres de 8 x 8 etires a la taille de l'hote (quelques Kpx en tout),
sauf le reflet (16 cadres de 48 x 48). Textures @2x (Frame en unites 1x).

Ecrit Common/UI/Custom/Fx/*.png et Fx/*.ui :
- FadeDark  : voile sombre opaque -> transparent (ouverture d'une fenetre a fond plein) ;
- FadeSoft  : voile sombre a 80 % -> transparent (contenu pose sur un fond translucide : onglets du menu, detail) ;
- FadePanel : voile de la couleur du panneau de resultat -> transparent ;
- ShadeIn   : assombrissement du fond 0 -> 78 % (fenetre « Fabrication terminee »), garde la derniere image ;
- Shine     : reflet lumineux en biais qui traverse une icone (objet Rare et plus).
- TlFlash   : anneau dore qui s'allume puis s'eteint (palier de l'arbre de talents qui s'ouvre, TalentsView.flashIfOpened).
Le groupe racine de chaque effet a HitTestVisible: false (les clics passent au travers).
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

OUT = os.path.join(HERE, "..", "..", "src", "main", "resources", "Common", "UI", "Custom", "Fx")
os.makedirs(OUT, exist_ok=True)
# Textures @2x comme celles du client (Spinner@2x : Frame en unites 1x, image deux fois plus grande)


def ease_out(t):
    return 1 - (1 - t) ** 2


def strip(name, rgb, alphas, size=8):
    """Une ligne de cadres pleins (size en unites 1x), un par opacite."""
    px = size * 2
    w, h = px * len(alphas), px
    img = [[[*rgb, 255 * alphas[x // px]] for x in range(w)] for _ in range(h)]
    png.write(os.path.join(OUT, name + "@2x.png"), w, h, img)
    return w * h


def fade(name, rgb, start, n=10):
    """Voile qui s'efface (start -> 0), ralenti a la fin."""
    return strip(name, rgb, [start * (1 - ease_out(i / (n - 1))) for i in range(n)])


def shade(name, rgb, end, n=8):
    """Voile qui apparait (0 -> end)."""
    return strip(name, rgb, [end * ease_out(i / (n - 1)) for i in range(n)])


def shine(name, n=16, size=48):
    """Bande claire en biais qui traverse le cadre de gauche a droite (bords adoucis), 8 cadres par ligne."""
    px = size * 2
    cols, rows = 8, (n + 7) // 8
    w, h = px * cols, px * rows
    img = [[[0, 0, 0, 0] for _ in range(w)] for _ in range(h)]
    half = px * 0.11                                    # demi-largeur de la bande
    for i in range(n):
        t = i / (n - 1)
        c = -px * 0.5 + t * px * 2.35                    # position de la bande (sur x + y/2)
        ox, oy = (i % cols) * px, (i // cols) * px
        for y in range(px):
            for x in range(px):
                d = abs((x + (px - y) * 0.5) - c)
                if d > half * 2: continue
                a = 0.5 * (1 + math.cos(math.pi * min(1.0, d / (half * 2))))
                img[oy + y][ox + x] = [255, 248, 225, 130 * a]
    png.write(os.path.join(OUT, name + "@2x.png"), w, h, img)
    return w * h


def ring_flash(name, n=12, size=32):
    """Eclair dore d'un palier qui s'ouvre (arbre de talents v5, 2026-12-08) : anneau lumineux au rayon 0,8 du cadre qui
    s'allume puis s'eteint (derniere image vide) ; TalentsView l'etire sur la boite de l'ellipse du palier."""
    px = size * 2
    cols, rows = 8, (n + 7) // 8
    w, h = px * cols, px * rows
    img = [[[0, 0, 0, 0] for _ in range(w)] for _ in range(h)]
    c, rr = px / 2, 0.8 * px / 2
    for i in range(n):
        t = i / (n - 1)
        peak = min(1.0, t / 0.2) if t < 0.2 else max(0.0, 1 - (t - 0.2) / 0.8) ** 1.4
        ox, oy = (i % cols) * px, (i // cols) * px
        for y in range(px):
            for x in range(px):
                d = abs(math.hypot(x + 0.5 - c, y + 0.5 - c) - rr)
                a = peak * (0.85 * math.exp(-(d / 1.6) ** 2) + 0.3 * math.exp(-(d / 5.0) ** 2))
                if a > 0.004: img[oy + y][ox + x] = [245, 210, 126, 255 * min(1.0, a)]
    png.write(os.path.join(OUT, name + "@2x.png"), w, h, img)
    return w * h


def doc(name, texture, frame, per_row, count, fps):
    s = f'''// Genere par scripts/system/gen_ui_fx.py : modifier le script, pas ce fichier. Joue une fois (gui/UiFx).
Group {{
  Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0);
  HitTestVisible: false;
  Sprite {{
    Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0);
    TexturePath: "{texture}.png";
    Frame: (Width: {frame}, Height: {frame}, PerRow: {per_row}, Count: {count});
    FramesPerSecond: {fps};
    RepeatCount: 1;
    KeepLastFrame: true;
  }}
}}
'''
    open(os.path.join(OUT, name + ".ui"), "w", encoding="utf-8").write(s)


def main():
    px = 0
    px += fade("FxFadeDark", (7, 9, 15), 1.0)
    px += fade("FxFadeSoft", (9, 11, 18), 0.8)
    px += fade("FxFadePanel", (13, 13, 22), 1.0)
    px += shade("FxShadeIn", (5, 5, 10), 0.78)
    px += shine("FxShine")
    px += ring_flash("FxTlFlash")
    doc("FadeDark", "FxFadeDark", 8, 10, 10, 36)
    doc("FadeSoft", "FxFadeSoft", 8, 10, 10, 40)
    doc("FadePanel", "FxFadePanel", 8, 10, 10, 36)
    doc("ShadeIn", "FxShadeIn", 8, 8, 8, 32)
    doc("Shine", "FxShine", 48, 8, 16, 26)
    doc("TlFlash", "FxTlFlash", 32, 8, 12, 20)
    print(f"Effets ecrits dans {os.path.normpath(OUT)} ({px} px de textures)")


main()
