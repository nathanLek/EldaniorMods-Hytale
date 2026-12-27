"""Objets-icones des competences (2026-12-01, « l'image de la competence dans la case et pas la rune »).

Une case du HUD ou une ligne du menu affiche une image par ItemIcon (#X.ItemId), c'est-a-dire l'icone d'un OBJET. Pour montrer
l'icone de COMPETENCE d'une rune (Common/Icons/Abilities/<Rune>.png, 128 px, emblème sur fond : celle que rune_tool.py dessine)
et non la pierre de rune, ce script ecrit un objet cache par rune : Eldanior_SkIcon_<Rune>, Icon = Icons/Abilities/<Rune>.png.
Comme les Visages de l'Observateur : objets caches (Quality Developer, jamais donnes). Lus par skills/runes/SkillIcons.java.

Sources : icones du mod (src/main/resources/Common/Icons/Abilities) et du jeu (Assets.zip). A relancer apres une rune nouvelle
(rune_tool.py ecrit l'icone ; ce script en fait l'objet). Les objets d'icones retires ne sont pas effaces.

2026-12-01 (soir) : le serveur REFUSE l'icone d'un objet hors de Icons/ItemsGenerated/ ou Icons/Items/ (« must be within the
root », et tout le mod ne charge plus). L'image de competence est donc COPIEE dans
Common/Icons/ItemsGenerated/Eldanior_SkIcon_<Rune>.png et l'objet pointe dessus. Les icones d'objet du jeu font 64 px :
une image de 128 etait vue « zoomee » dans les cases (le client n'en garde qu'une partie). Elle est donc reduite a 64 px
(moyenne de chaque carre de 2 x 2 pixels, alpha pris en compte).

Usage : python3 scripts/runes/gen_icones_competences.py [Rune_X ...]   (sans argument : toutes les runes)
2026-12-15 : rune_tool.py new et icons appellent write_one pour la rune traitee (les 146 runes des familles n'avaient pas
leur objet : le HUD montrait la pierre de rune) ; rune_tool.py check signale une rune sans objet-icone ou perimee.
"""
import json, os, sys, tempfile, zipfile

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "rune_aura_icons"))
import png  # noqa: E402

SIZE = 64          # taille des icones d'objet du jeu (Icons/ItemsGenerated)


def to_size(data):
    """PNG (octets) -> PNG de SIZE x SIZE, reduit par moyenne de blocs (couleurs ponderees par l'alpha)."""
    with tempfile.NamedTemporaryFile(suffix=".png", delete=False) as t:
        t.write(data)
        tmp = t.name
    try:
        w, h, px = png.read(tmp)
    finally:
        os.unlink(tmp)
    if w == SIZE and h == SIZE:
        return None
    kx, ky = w / SIZE, h / SIZE
    out = []
    for y in range(SIZE):
        row = []
        for x in range(SIZE):
            acc, aa, n = [0.0, 0.0, 0.0], 0.0, 0
            for sy in range(int(y * ky), max(int(y * ky) + 1, int((y + 1) * ky))):
                for sx in range(int(x * kx), max(int(x * kx) + 1, int((x + 1) * kx))):
                    r, g, b, a = px[sy][sx]
                    for i, v in enumerate((r, g, b)): acc[i] += v * a
                    aa += a
                    n += 1
            row.append([acc[i] / aa for i in range(3)] + [aa / n] if aa > 0 else [0, 0, 0, 0])
        out.append(row)
    return out

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "src", "main", "resources")
OUT = os.path.join(RES, "Server", "Item", "Items", "Eldanior", "IconesCompetences")
ICONS = os.path.join(RES, "Common", "Icons", "ItemsGenerated")
GAME = os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest/Assets.zip")


def rune_name(rid, game):
    p = os.path.join(RES, "Server", "Item", "Items", "Rune", "Ability", rid + ".json")
    try:
        if os.path.exists(p):
            return json.load(open(p, encoding="utf-8")).get("TranslationProperties", {}).get("Name", rid)
        if game is not None:
            n = f"Server/Item/Items/Rune/Ability/{rid}.json"
            if n in game.namelist():
                return json.loads(game.read(n)).get("TranslationProperties", {}).get("Name", rid)
    except Exception:
        pass
    return rid


def write_one(rid, game=None):
    """Ecrit l'image 64 px et l'objet cache Eldanior_SkIcon_<rid> ; False si la rune n'a pas d'icone de competence."""
    src = os.path.join(RES, "Common", "Icons", "Abilities", rid + ".png")   # icone du mod d'abord, sinon celle du jeu
    if os.path.exists(src):
        data_png = open(src, "rb").read()
    elif game is not None and f"Common/Icons/Abilities/{rid}.png" in game.namelist():
        data_png = game.read(f"Common/Icons/Abilities/{rid}.png")
    else:
        return False
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(ICONS, exist_ok=True)
    dest = os.path.join(ICONS, f"Eldanior_SkIcon_{rid}.png")
    small = to_size(data_png)
    if small is None:
        with open(dest, "wb") as fh:
            fh.write(data_png)
    else:
        png.write(dest, SIZE, SIZE, small)
    data = {
        "$Comment": "Genere par scripts/runes/gen_icones_competences.py : icone de competence de " + rid
                    + " (HUD et menu Classes). Objet cache, ne pas donner.",
        "TranslationProperties": {"Name": rune_name(rid, game)},
        "Icon": f"Icons/ItemsGenerated/Eldanior_SkIcon_{rid}.png",
        "Quality": "Developer",
        "MaxStack": 1,
        "DropOnDeath": False,
    }
    with open(os.path.join(OUT, f"Eldanior_SkIcon_{rid}.json"), "w", encoding="utf-8") as fh:
        json.dump(data, fh, ensure_ascii=False, indent=2)
        fh.write("\n")
    return True


def main(only=None):
    game = zipfile.ZipFile(GAME) if os.path.exists(GAME) else None
    ids = set(only or [])
    if not ids:
        mod = os.path.join(RES, "Common", "Icons", "Abilities")
        for f in os.listdir(mod):
            if f.endswith(".png"): ids.add(f[:-4])
        if game is not None:
            for n in game.namelist():
                if n.startswith("Common/Icons/Abilities/") and n.endswith(".png") and "Debug" not in n:
                    ids.add(n.rsplit("/", 1)[1][:-4])
    done = [rid for rid in sorted(ids) if write_one(rid, game)]
    for rid in sorted(ids - set(done)): print("  sans icone de competence :", rid)
    print(f"{len(done)} objets-icones de competence ecrits dans {os.path.relpath(OUT, RES)}")


if __name__ == "__main__":
    main(sys.argv[1:])
