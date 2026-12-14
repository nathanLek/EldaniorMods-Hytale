"""Silhouettes des cases vides de l'Apercu (2026-12-01) : casque, plastron, gants, jambieres, utilitaire ; bijoux (collier,
bagues : images du client RingSlotIcon*) ; familier (2026-12-06, a la place du talisman : patte dessinee ici).

Reprises des images du client (Hytale.app .../InGame/Pages/Inventory/ArmorSlotIcon*@2x.png, UtilitySlotIcon@2x.png,
images indexees) et recolorees d'une seule teinte gris-bleu a 42 % d'opacite : celles du jeu sont dessinees pour son fond
(main sombre, main blanche) et disparaissaient ou criaient sur les cases sombres du mod. Ecrit System/ApSil*@2x.png.

Usage : python3 scripts/system/gen_silhouettes.py
"""
import os, struct, sys, zlib

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

SRC = os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest/Client/Hytale.app/"
                         "Contents/Resources/Data/Game/Interface/InGame/Pages/Inventory/")
OUT = os.path.join(HERE, "..", "..", "src", "main", "resources", "Common", "UI", "Custom", "System")
TINT, ALPHA = (150, 166, 192), 0.42


def read_any(path):
    """PNG 8 bits : indexe (palette + tRNS), RGB, RGBA ou gris + alpha -> lignes de [r, g, b, a]."""
    d = open(path, "rb").read()
    pos, idat, pal, trns = 8, b"", b"", b""
    while pos < len(d):
        ln = struct.unpack(">I", d[pos:pos + 4])[0]
        t, c = d[pos + 4:pos + 8], d[pos + 8:pos + 8 + ln]
        pos += 12 + ln
        if t == b"IHDR": w, h, bd, ct = struct.unpack(">IIBB", c[:10])
        elif t == b"PLTE": pal = c
        elif t == b"tRNS": trns = c
        elif t == b"IDAT": idat += c
    bpp = {2: 3, 3: 1, 6: 4, 4: 2, 0: 1}[ct]
    raw, stride = zlib.decompress(idat), w * bpp
    prev, i, out = bytearray(stride), 0, []
    for _ in range(h):
        f = raw[i]; i += 1
        line = bytearray(raw[i:i + stride]); i += stride
        for x in range(stride):
            a = line[x - bpp] if x >= bpp else 0
            b, c2 = prev[x], prev[x - bpp] if x >= bpp else 0
            if f == 1: line[x] = (line[x] + a) & 255
            elif f == 2: line[x] = (line[x] + b) & 255
            elif f == 3: line[x] = (line[x] + ((a + b) >> 1)) & 255
            elif f == 4:
                p = a + b - c2
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c2)
                line[x] = (line[x] + (a if pa <= pb and pa <= pc else (b if pb <= pc else c2))) & 255
        row = []
        for x in range(w):
            if ct == 3:
                k = line[x]
                row.append(list(pal[3 * k:3 * k + 3]) + [trns[k] if k < len(trns) else 255])
            elif ct == 6: row.append(list(line[4 * x:4 * x + 4]))
            elif ct == 4: row.append([line[2 * x]] * 3 + [line[2 * x + 1]])
            else: row.append(list(line[3 * x:3 * x + 3]) + [255])
        out.append(row)
        prev = line
    return w, h, out


for src, dst in (("ArmorSlotIconHead", "ApSilHead"), ("ArmorSlotIconChest", "ApSilChest"), ("ArmorSlotIconHands", "ApSilHands"),
                 ("ArmorSlotIconLegs", "ApSilLegs"), ("UtilitySlotIcon", "ApSilUtil"),
                 # cases de bijoux (2026-12-01) : collier, bagues
                 ("RingSlotIconLeft", "ApSilRingL"),
                 ("RingSlotIconRight", "ApSilRingR")):
    w, h, px = read_any(SRC + src + "@2x.png")
    top = max(p[3] for row in px for p in row) or 255                # meme opacite pour toutes (l'utilitaire est pale)
    png.write(os.path.join(OUT, dst + "@2x.png"), w, h,
              [[list(TINT) + [int(p[3] * 255 / top * ALPHA)] for p in row] for row in px])
# collier : le client n'en a pas (son « Trinket » est une bague) ; chaine en arc et pendentif en losange, meme teinte
import math
w, h, _ = read_any(SRC + "RingSlotIconLeft@2x.png")
n = 4


def neck(x, y):
    cx, cy, rx, ry = w / 2, h * 0.22, w * 0.34, h * 0.42
    d = math.hypot((x - cx) / rx, (y - cy) / ry)
    chain = abs(d - 1) * min(rx, ry) < w * 0.035 and y > cy
    py = h * 0.76
    pend = abs(x - cx) / (w * 0.11) + abs(y - py) / (h * 0.15) < 1
    return chain or pend


img = []
for y in range(h):
    row = []
    for x in range(w):
        a = sum(neck(x + (i + 0.5) / n, y + (j + 0.5) / n) for i in range(n) for j in range(n)) / (n * n)
        row.append(list(TINT) + [int(255 * ALPHA * a)])
    img.append(row)
png.write(os.path.join(OUT, "ApSilNecklace@2x.png"), w, h, img)


# familier (2026-12-06) : empreinte de patte, coussinet en goutte renversee et quatre doigts en arc, meme teinte
def paw(x, y):
    u, v = x / w, y / h
    pad = ((u - 0.5) / 0.23) ** 2 + ((v - 0.66) / 0.18) ** 2 < 1 or ((u - 0.5) / 0.15) ** 2 + ((v - 0.57) / 0.13) ** 2 < 1
    toes = any(((u - tx) / 0.085) ** 2 + ((v - ty) / 0.11) ** 2 < 1
               for tx, ty in ((0.22, 0.42), (0.38, 0.26), (0.62, 0.26), (0.78, 0.42)))
    return pad or toes


img = []
for y in range(h):
    row = []
    for x in range(w):
        a = sum(paw(x + (i + 0.5) / n, y + (j + 0.5) / n) for i in range(n) for j in range(n)) / (n * n)
        row.append(list(TINT) + [int(255 * ALPHA * a)])
    img.append(row)
png.write(os.path.join(OUT, "ApSilFamilier@2x.png"), w, h, img)
old_talisman = os.path.join(OUT, "ApSilTalisman@2x.png")
if os.path.exists(old_talisman):
    os.remove(old_talisman)
print("Silhouettes ecrites dans", os.path.normpath(OUT))
