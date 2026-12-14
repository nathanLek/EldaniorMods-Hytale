"""Tetes des monstres pour le cadre de la cible (2026-12-06, « afficher la tete de l'entite dans sa zone »).

Le cadre de la cible (Hud/TargetHud.ui, hud/TargetHud.java) montre la tete d'un JOUEUR par l'element client PlayerPortrait ;
il n'existe pas d'element equivalent pour une creature (seuls PlayerPortrait, ItemPreviewComponent et
CharacterPreviewComponent existent dans le client). On passe donc par une ICONE D'OBJET (ItemIcon), comme les icones de
competence (scripts/runes/gen_icones_competences.py) : un objet cache par modele, Eldanior_MobHead_<Modele>, dont l'icone est
la tete du monstre. Les icones d'objet vont dans l'atlas des objets, pas dans celui de l'interface (presque plein).

La tete est decoupee dans le portrait officiel du modele (ModelAsset.Icon = Icons/ModelsGenerated/<X>.png, 128 px, rendu
par le jeu) : on retrouve la camera de ces portraits en projetant les boites du .blockymodel (pose de repos) et en
comparant la silhouette a l'alpha du portrait (meme camera pour tous), puis on projette le noeud « Head » (et ses enfants)
pour savoir ou couper. Carre autour de la tete + marge, ramene a 64 px (taille des icones d'objet du jeu).

Sources : Assets.zip du jeu (Server/Models/**.json + blockymodels + Icons/ModelsGenerated) et les modeles du mod qui ont un
Icon dans Icons/ModelsGenerated. Lu par hud/TargetHud.java (objet Eldanior_MobHead_<id du ModelAsset>).

Usage : python3 scripts/system/gen_tetes_monstres.py [--calibrer] [--apercu]
  --calibrer : recherche la camera (lent), sinon la camera trouvee le 2026-12-06 (CAMERA) est utilisee
  --apercu   : planche de controle dans le dossier temporaire (toutes les tetes)
"""
import io, json, math, os, sys, tempfile, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

RES = os.path.join(HERE, "..", "..", "src", "main", "resources")
OUT_ITEMS = os.path.join(RES, "Server", "Item", "Items", "Eldanior", "TetesMonstres")
OUT_ICONS = os.path.join(RES, "Common", "Icons", "ItemsGenerated")
GAME = os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest/Assets.zip")
SIZE = 64
CAMERA = (-43, 0)      # (yaw, pitch) en degres : --calibrer le 2026-12-06, IoU moyen 0,85 sur 12 modeles


# --------------------------------------------------------------------------------------------------- lecture des assets
class Assets:
    def __init__(self):
        self.zip = zipfile.ZipFile(GAME)
        self.names = set(self.zip.namelist())

    def read(self, path):
        mod = os.path.join(RES, path)
        if os.path.exists(mod):
            return open(mod, "rb").read()
        if path in self.names:
            return self.zip.read(path)
        return None


def read_png(data):
    with tempfile.NamedTemporaryFile(suffix=".png", delete=False) as t:
        t.write(data)
        tmp = t.name
    try:
        return png.read(tmp)
    finally:
        os.unlink(tmp)


# --------------------------------------------------------------------------------------------------- geometrie
def qrot(q, v):
    x, y, z, w = q
    t = (2 * (y * v[2] - z * v[1]), 2 * (z * v[0] - x * v[2]), 2 * (x * v[1] - y * v[0]))
    return (v[0] + w * t[0] + y * t[2] - z * t[1], v[1] + w * t[1] + z * t[0] - x * t[2], v[2] + w * t[2] + x * t[1] - y * t[0])


def qmul(a, b):
    ax, ay, az, aw = a
    bx, by, bz, bw = b
    return (aw * bx + ax * bw + ay * bz - az * by, aw * by - ax * bz + ay * bw + az * bx,
            aw * bz + ax * by - ay * bx + az * bw, aw * bw - ax * bx - ay * by - az * bz)


def boxes(model):
    """[(nom, est_dans_la_tete, [8 coins monde])] en pose de repos. Enfants relatifs au centre de forme du parent."""
    out = []

    def walk(n, ppos, prot, in_head):
        p, o = n.get("position", {}), n.get("orientation", {})
        pos = (p.get("x", 0), p.get("y", 0), p.get("z", 0))
        q = (o.get("x", 0), o.get("y", 0), o.get("z", 0), o.get("w", 1))
        r = qrot(prot, pos)
        wpos = (ppos[0] + r[0], ppos[1] + r[1], ppos[2] + r[2])
        wrot = qmul(prot, q)
        name = n.get("name", "")
        head = in_head or name.lower() in ("head", "head-main", "headmain")
        s = n.get("shape") or {}
        off = s.get("offset") or {}
        off = (off.get("x", 0), off.get("y", 0), off.get("z", 0))
        st = s.get("stretch") or {}
        st = (abs(st.get("x", 1)), abs(st.get("y", 1)), abs(st.get("z", 1)))
        size = (s.get("settings") or {}).get("size") or {}
        if s.get("type") in ("box", "quad") and size and s.get("visible", True):
            hx = size.get("x", 0) * st[0] / 2
            hy = size.get("y", 0) * st[1] / 2
            hz = size.get("z", 0) * st[2] / 2 if s.get("type") == "box" else 0
            pts = []
            for sx in (-1, 1):
                for sy in (-1, 1):
                    for sz in (-1, 1):
                        lp = (off[0] + sx * hx, off[1] + sy * hy, off[2] + sz * hz)
                        rr = qrot(wrot, lp)
                        pts.append((wpos[0] + rr[0], wpos[1] + rr[1], wpos[2] + rr[2]))
            out.append((name, head, pts))
        rc = qrot(wrot, off)
        center = (wpos[0] + rc[0], wpos[1] + rc[1], wpos[2] + rc[2])
        for c in n.get("children", []) or []:
            walk(c, center, wrot, head)

    for n in model.get("nodes", []):
        walk(n, (0, 0, 0), (0, 0, 0, 1), False)
    return out


def project(p, yaw, pitch):
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    x, y, z = p
    rx, rz = x * cy + z * sy, -x * sy + z * cy
    return rx, y * cp - rz * sp            # ecran : x a droite, y en haut


def hull(points):
    pts = sorted(set(points))
    if len(pts) < 3:
        return pts
    def cross(o, a, b): return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0])
    lo, up = [], []
    for p in pts:
        while len(lo) >= 2 and cross(lo[-2], lo[-1], p) <= 0: lo.pop()
        lo.append(p)
    for p in reversed(pts):
        while len(up) >= 2 and cross(up[-2], up[-1], p) <= 0: up.pop()
        up.append(p)
    return lo[:-1] + up[:-1]


def inside(poly, x, y):
    n = len(poly)
    if n < 3:
        return False
    sign = 0
    for i in range(n):
        ax, ay = poly[i]
        bx, by = poly[(i + 1) % n]
        c = (bx - ax) * (y - ay) - (by - ay) * (x - ax)
        if c != 0:
            s = 1 if c > 0 else -1
            if sign == 0: sign = s
            elif s != sign: return False
    return True


def fit(bxs, yaw, pitch, abox):
    """Projection des boites, cadree sur la boite alpha du portrait (x0, y0, x1, y1 en pixels)."""
    proj = [[project(p, yaw, pitch) for p in pts] for _, _, pts in bxs]
    xs = [p[0] for pr in proj for p in pr]
    ys = [p[1] for pr in proj for p in pr]
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    if x1 - x0 < 1e-6 or y1 - y0 < 1e-6:
        return None
    k = min((abox[2] - abox[0] + 1) / (x1 - x0), (abox[3] - abox[1] + 1) / (y1 - y0))
    cx, cy = (abox[0] + abox[2] + 1) / 2, (abox[1] + abox[3] + 1) / 2
    mx, my = (x0 + x1) / 2, (y0 + y1) / 2
    return [[(cx + k * (p[0] - mx), cy - k * (p[1] - my)) for p in pr] for pr in proj]


def silhouette(polys, w, h, step=2):
    mask = set()
    for pr in polys:
        hl = hull([(round(x, 3), round(y, 3)) for x, y in pr])
        if len(hl) < 3:
            continue
        x0, x1 = max(0, int(min(p[0] for p in hl))), min(w - 1, int(max(p[0] for p in hl)))
        y0, y1 = max(0, int(min(p[1] for p in hl))), min(h - 1, int(max(p[1] for p in hl)))
        for y in range(y0 - y0 % step, y1 + 1, step):
            for x in range(x0 - x0 % step, x1 + 1, step):
                if (x, y) not in mask and inside(hl, x + 0.5, y + 0.5):
                    mask.add((x, y))
    return mask


def alpha_info(px, step=2):
    h, w = len(px), len(px[0])
    pts = [(x, y) for y in range(h) for x in range(w) if px[y][x][3] > 40]
    if not pts:
        return None, set()
    box = (min(p[0] for p in pts), min(p[1] for p in pts), max(p[0] for p in pts), max(p[1] for p in pts))
    return box, {(x, y) for x, y in pts if x % step == 0 and y % step == 0}


def iou(a, b):
    return len(a & b) / max(1, len(a | b))


# --------------------------------------------------------------------------------------------------- modeles
def collect(assets):
    """({icone: (blockymodel, png)}, {id de ModelAsset: icone}) pour les ModelAsset qui ont un portrait ModelsGenerated."""
    found = {}
    names = [n for n in assets.names if n.startswith("Server/Models/") and n.endswith(".json")]
    mod_root = os.path.join(RES, "Server", "Models")
    for root, _, files in os.walk(mod_root):
        for f in files:
            if f.endswith(".json"):
                names.append(os.path.relpath(os.path.join(root, f), RES))
    docs = {}
    for n in sorted(set(names)):
        try:
            docs[os.path.basename(n)[:-5]] = json.loads(assets.read(n))
        except Exception:
            continue

    def resolve(mid, key, depth=0):                       # champ herite par Parent (Skeleton_Knight -> Skeleton)
        d = docs.get(mid)
        if d is None or depth > 8:
            return None
        if d.get(key):
            return d[key]
        return resolve(d.get("Parent"), key, depth + 1) if d.get("Parent") else None

    # Un portrait par icone : la tete est cherchee avec la geometrie du modele qui porte le NOM de l'icone (Fenrir du mod ->
    # Wolf_White), sinon celle du premier modele qui l'utilise. Chaque modele (familiers, boss du mod...) pointe vers la tete
    # de son icone, heritee par Parent au besoin.
    models = {}
    for mid in docs:
        icon = resolve(mid, "Icon")
        if icon and "ModelsGenerated" in icon:
            models[mid] = os.path.basename(icon)[:-4]
    for mid, name in sorted(models.items()):
        if name in found:
            continue
        geo = resolve(name, "Model") if name in docs else resolve(mid, "Model")
        if geo:
            found[name] = ("Common/" + geo, "Common/Icons/ModelsGenerated/" + name + ".png")
    return found, {m: n for m, n in models.items() if n in found}


def load(assets, entry):
    bm = assets.read(entry[0])
    ic = assets.read(entry[1])
    if bm is None or ic is None:
        return None
    try:
        model = json.loads(bm)
    except Exception:
        return None
    w, h, px = read_png(ic)
    return model, px


def calibrate(assets, found):
    sample = ["Bear_Grizzly", "Wolf_Black", "Skeleton_Knight", "Trork_Warrior", "Goblin_Scrapper", "Spider", "Cow",
              "Raptor_Cave", "Zombie", "Horse", "Rex_Cave", "Fox", "Outlander_Brute", "Scorpion"]
    data = []
    for mid in sample:
        if mid in found:
            got = load(assets, found[mid])
            if got:
                bxs = boxes(got[0])
                abox, amask = alpha_info(got[1])
                data.append((mid, bxs, abox, amask))
    best = None
    for yaw in range(-180, 180, 10):
        for pitch in range(-20, 50, 5):
            score = 0
            for mid, bxs, abox, amask in data:
                pr = fit(bxs, yaw, pitch, abox)
                score += iou(silhouette(pr, 128, 128), amask) if pr else 0
            if best is None or score > best[0]:
                best = (score, yaw, pitch)
    _, yaw0, pitch0 = best
    for yaw in range(yaw0 - 9, yaw0 + 10, 3):
        for pitch in range(pitch0 - 4, pitch0 + 5, 2):
            score = 0
            for mid, bxs, abox, amask in data:
                pr = fit(bxs, yaw, pitch, abox)
                score += iou(silhouette(pr, 128, 128), amask) if pr else 0
            if score > best[0]:
                best = (score, yaw, pitch)
    print("camera : yaw %d, pitch %d (IoU moyen %.3f)" % (best[1], best[2], best[0] / max(1, len(data))))
    for mid, bxs, abox, amask in data:
        pr = fit(bxs, best[1], best[2], abox)
        print("  %-18s IoU %.3f" % (mid, iou(silhouette(pr, 128, 128), amask)))
    return best[1], best[2]


def head_box(bxs, px):
    """Carre (x0, y0, cote) a couper dans le portrait, ou None (pas de tete reperee)."""
    abox, _ = alpha_info(px)
    if abox is None:
        return None
    pr = fit(bxs, CAMERA[0], CAMERA[1], abox)
    if pr is None:
        return None
    hp = [p for (name, head, _), poly in zip(bxs, pr) if head for p in poly]
    if not hp:
        return None
    x0, x1 = min(p[0] for p in hp), max(p[0] for p in hp)
    y0, y1 = min(p[1] for p in hp), max(p[1] for p in hp)
    side = max(x1 - x0, y1 - y0) * 1.18 + 4
    side = max(side, 18)
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    return cx - side / 2, cy - side / 2, side


def sample(px, x, y):
    """Bilineaire, couleurs ponderees par l'alpha."""
    h, w = len(px), len(px[0])
    x, y = x - 0.5, y - 0.5
    ix, iy = int(math.floor(x)), int(math.floor(y))
    fx, fy = x - ix, y - iy
    acc, aa = [0.0, 0.0, 0.0], 0.0
    for dy, wy in ((0, 1 - fy), (1, fy)):
        for dx, wx in ((0, 1 - fx), (1, fx)):
            xx, yy = ix + dx, iy + dy
            if 0 <= xx < w and 0 <= yy < h:
                r, g, b, a = px[yy][xx]
                k = wx * wy * a
                acc[0] += r * k; acc[1] += g * k; acc[2] += b * k
                aa += wx * wy * a
    if aa <= 0:
        return [0, 0, 0, 0]
    return [min(255, int(acc[0] / aa + 0.5)), min(255, int(acc[1] / aa + 0.5)), min(255, int(acc[2] / aa + 0.5)),
            min(255, int(aa + 0.5))]


def crop(px, box):
    x0, y0, side = box
    out = []
    for y in range(SIZE):
        row = []
        for x in range(SIZE):
            if side / SIZE >= 1.5:                 # reduction : moyenne de 3 x 3 echantillons
                n, acc = 0, [0, 0, 0, 0]
                for sy in (0.2, 0.5, 0.8):
                    for sx in (0.2, 0.5, 0.8):
                        c = sample(px, x0 + (x + sx) * side / SIZE, y0 + (y + sy) * side / SIZE)
                        for i in range(4): acc[i] += c[i] * (c[3] if i < 3 else 1)
                        n += 1
                a = acc[3]
                row.append([int(acc[i] / a) for i in range(3)] + [int(a / n)] if a > 0 else [0, 0, 0, 0])
            else:
                row.append(sample(px, x0 + (x + 0.5) * side / SIZE, y0 + (y + 0.5) * side / SIZE))
        out.append(row)
    return out


def whole(px):
    abox, _ = alpha_info(px)
    if abox is None:
        return None
    side = max(abox[2] - abox[0], abox[3] - abox[1]) + 6
    return (abox[0] + abox[2]) / 2 - side / 2, (abox[1] + abox[3]) / 2 - side / 2, side


def main():
    assets = Assets()
    found, models = collect(assets)
    print(len(found), "portraits,", len(models), "modeles")
    if "--calibrer" in sys.argv:
        calibrate(assets, found)
        return
    os.makedirs(OUT_ITEMS, exist_ok=True)
    os.makedirs(OUT_ICONS, exist_ok=True)
    for d in (OUT_ITEMS, OUT_ICONS):                   # on repart de zero (modeles retires)
        for f in os.listdir(d):
            if f.startswith("Eldanior_MobHead_"):
                os.unlink(os.path.join(d, f))
    done, sheet, nohead = [], [], []
    for mid in sorted(found):
        got = load(assets, found[mid])
        if not got:
            continue
        model, px = got
        box = head_box(boxes(model), px)
        if box is None:
            nohead.append(mid)
            box = whole(px)
            if box is None:
                continue
        img = crop(px, box)
        png.write(os.path.join(OUT_ICONS, "Eldanior_MobHead_%s.png" % mid), SIZE, SIZE, img)
        done.append(mid)
        sheet.append(img)
    for model_id, mid in sorted(models.items()):
        if mid not in done:
            continue
        data = {
            "$Comment": "Genere par scripts/system/gen_tetes_monstres.py : tete du modele " + model_id
                        + " (portrait " + mid + ", cadre de la cible du HUD). Objet cache, ne pas donner.",
            "TranslationProperties": {"Name": model_id.replace("_", " ")},
            "Icon": "Icons/ItemsGenerated/Eldanior_MobHead_%s.png" % mid,
            "Quality": "Developer",
            "MaxStack": 1,
            "DropOnDeath": False,
        }
        with open(os.path.join(OUT_ITEMS, "Eldanior_MobHead_%s.json" % model_id), "w", encoding="utf-8") as fh:
            json.dump(data, fh, ensure_ascii=False, indent=2)
            fh.write("\n")
    print(len(done), "tetes ecrites, %d objets ;" % sum(1 for m in models.values() if m in done), len(nohead), "sans noeud Head (portrait entier) :", " ".join(nohead))
    if "--apercu" in sys.argv:
        cols = 16
        rows = (len(sheet) + cols - 1) // cols
        W, H = cols * (SIZE + 4), rows * (SIZE + 4)
        out = [[[40, 46, 60, 255] for _ in range(W)] for _ in range(H)]
        for i, img in enumerate(sheet):
            ox, oy = (i % cols) * (SIZE + 4) + 2, (i // cols) * (SIZE + 4) + 2
            for y in range(SIZE):
                for x in range(SIZE):
                    r, g, b, a = img[y][x]
                    bg = out[oy + y][ox + x]
                    out[oy + y][ox + x] = [(r * a + bg[k] * (255 - a)) // 255 for k, r in enumerate((r, g, b))] + [255]
        dest = os.path.join(os.environ.get("APERCU_DIR", tempfile.gettempdir()), "tetes_monstres.png")
        png.write(dest, W, H, out)
        print("apercu :", dest)


if __name__ == "__main__":
    main()
