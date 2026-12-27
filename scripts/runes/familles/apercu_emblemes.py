#!/usr/bin/env python3
"""Planche d'apercu des icones d'une famille de runes (icone de competence 128 px, et la meme reduite a 64 px).

    python3 scripts/runes/familles/apercu_emblemes.py <famille> <sortie.png>

Rend chaque rune avec rune_icons.generate (type, rarete, embleme de la conception) dans un dossier temporaire, puis
assemble une planche : une ligne de 128 px et, dessous, la version 64 px (reduction par moyenne 2x2).
"""
import importlib, json, os, sys, tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
RUNES = os.path.normpath(os.path.join(HERE, ".."))
sys.path.insert(0, HERE)
sys.path.insert(0, RUNES)
sys.path.insert(0, os.path.join(RUNES, "..", "rune_aura_icons"))
import png  # noqa: E402
import rune_icons  # noqa: E402

ZIP = os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest/Assets.zip")


def half(px, w, h):
    return [[[sum(px[2 * y + j][2 * x + i][c] for i in (0, 1) for j in (0, 1)) / 4 for c in range(4)] for x in range(w // 2)] for y in range(h // 2)]


def main():
    fam, out = sys.argv[1], sys.argv[2]
    rules = json.load(open(os.path.join(RUNES, "rune_rules.json"), encoding="utf-8"))
    m = importlib.import_module(fam)
    tiles = []
    with tempfile.TemporaryDirectory() as tmp:
        for i, r in enumerate(m.RUNES):
            a, it, tx = (os.path.join(tmp, f"{i}_{k}.png") for k in ("a", "i", "t"))
            rune_icons.generate(r["type"], rules["rarities"][r["rar"]], rules["types"][r["type"]], ZIP, a, it, tx, seed=i, emblem=r["emblem"])
            tiles.append(png.read(a))
    cols = 8
    rows = (len(tiles) + cols - 1) // cols
    W, H = cols * 132, rows * (132 + 68)
    sheet = [[[24, 24, 28, 255] for _ in range(W)] for _ in range(H)]
    for k, (w, h, px) in enumerate(tiles):
        ox, oy = (k % cols) * 132 + 2, (k // cols) * 200 + 2
        for y in range(h):
            for x in range(w):
                sheet[oy + y][ox + x] = px[y][x]
        small = half(px, w, h)
        for y in range(h // 2):
            for x in range(w // 2):
                sheet[oy + 130 + y][ox + 32 + x] = small[y][x]
    png.write(out, W, H, sheet)
    print("planche :", out, f"({len(tiles)} runes)")


if __name__ == "__main__":
    main()
