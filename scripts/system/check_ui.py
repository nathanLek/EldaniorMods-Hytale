"""Verifie des documents .ui du mod avant de les envoyer au client (2026-11-30).

Le serveur ne valide pas les .ui : une propriete ou une valeur inconnue fait refuser TOUTE l'interface au chargement
(« failed customUI », ex. `VerticalAlignment: Top` le 2026-11-30). Ce script compare chaque document donne a ce que le
client accepte deja :
 - cles (`Anchor:`, `OutlineColor:`...), couples cle/valeur nommee (`LayoutMode: Left`...), types d'elements, lus dans les
   .ui du jeu (Assets.zip Common/UI + Hytale.app .../Data/Game/Interface) et dans les .ui du mod du dernier commit ;
 - identifiants apres # (lettres et chiffres seulement), accolades et parentheses equilibrees ;
 - images referencees presentes (Nom.png ou Nom@2x.png) ;
 - avec --java Fichier.java=Doc.ui[,Doc2.ui] : chaque "#Id" vise par le Java existe dans ces documents (un prefixe
   suivi de « + i » doit commencer au moins un identifiant).

Usage : python3 scripts/system/check_ui.py Hud/SkillBar.ui System/SystemPage.ui [--java src/.../X.java=Hud/A.ui,Hud/B.ui]
(chemins des .ui relatifs a src/main/resources/Common/UI/Custom). Code de sortie 1 s'il y a un probleme.
"""
import glob, os, re, subprocess, sys, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", ".."))
CUSTOM = os.path.join(ROOT, "src", "main", "resources", "Common", "UI", "Custom")
GAME = os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest")


GAME_IMAGES = set()                                          # images du jeu de base (Common/UI/Custom), sans @2x ni extension


def reference_text():
    parts = []
    with zipfile.ZipFile(os.path.join(GAME, "Assets.zip")) as z:
        GAME_IMAGES.update(re.sub(r"(@2x)?\.png$", "", n[len("Common/UI/Custom/"):]) for n in z.namelist()
                           if n.startswith("Common/UI/Custom/") and n.endswith(".png"))
        for n in z.namelist():
            if n.startswith("Common/UI/") and n.endswith(".ui"):
                parts.append(z.read(n).decode("utf-8", "ignore"))
    for f in glob.glob(os.path.join(GAME, "Client", "Hytale.app", "Contents", "Resources", "Data", "Game", "Interface", "**", "*.ui"),
                       recursive=True):
        parts.append(open(f, encoding="utf-8", errors="ignore").read())
    try:                                                     # .ui du mod au dernier commit (deja acceptes en jeu)
        files = subprocess.run(["git", "ls-tree", "-r", "--name-only", "HEAD", "src/main/resources/Common/UI"], cwd=ROOT,
                               capture_output=True, text=True).stdout.split()
        for f in files:
            if f.endswith(".ui"):
                parts.append(subprocess.run(["git", "show", "HEAD:" + f], cwd=ROOT, capture_output=True, text=True).stdout)
    except Exception:
        pass
    return re.sub(r'"[^"]*"', '""', "\n".join(parts))


def check_doc(rel, keys, pairs, elems):
    raw = open(os.path.join(CUSTOM, rel), encoding="utf-8").read()
    s = re.sub(r"//[^\n]*", "", re.sub(r'"[^"]*"', '""', raw))
    bad = set()
    bad |= {"cle " + k for k in re.findall(r"\b([A-Z][A-Za-z]+)\s*:", s) if k not in keys}
    bad |= {f"valeur {k}: {v}" for k, v in re.findall(r"\b([A-Z][A-Za-z]+)\s*:\s*([A-Z][A-Za-z]+)\b", s) if (k, v) not in pairs}
    bad |= {"element " + e for e in re.findall(r"(?:^|\{)\s*([A-Z][A-Za-z]+)\s*(?:#\w+\s*)?\{", s, re.M) if e not in elems}
    ids = re.findall(r"#([A-Za-z0-9_]+)", re.sub(r'"[^"]*"', "", re.sub(r"//[^\n]*", "", raw)))
    bad |= {"id " + i for i in ids if not re.match(r"^[A-Za-z][A-Za-z0-9]*$", i) and not re.match(r"^[0-9a-fA-F]{6,8}$", i)}
    folder = os.path.dirname(os.path.join(CUSTOM, rel))
    for t in set(re.findall(r'"([^"]+\.png)"', raw)):
        p = os.path.normpath(os.path.join(folder, t))
        if not t.startswith("Common/") and os.path.relpath(p, CUSTOM)[:-4] not in GAME_IMAGES and not (os.path.exists(p) or os.path.exists(p[:-4] + "@2x.png")):
            bad.add("image " + t)
    t = re.sub(r"//[^\n]*", "", re.sub(r'"(\\.|[^"\\])*"', "", raw))
    if t.count("{") != t.count("}") or t.count("(") != t.count(")"):
        bad.add("accolades ou parentheses desequilibrees")
    return sorted(bad), set(i for i in ids)


def check_java(java, docs):
    ids = set()
    for d in docs:
        ids |= set(re.findall(r"#([A-Za-z0-9]+)", open(os.path.join(CUSTOM, d), encoding="utf-8").read()))
    js = open(os.path.join(ROOT, java), encoding="utf-8").read()
    full = set(re.findall(r'"#([A-Za-z0-9]+)\.', js)) | set(re.findall(r'"#([A-Za-z0-9]+)"\s*[,)]', js))
    pref = set(re.findall(r'"#([A-Za-z]+)"\s*\+', js))
    # un "#Id" passe en argument peut etre un prefixe complete plus loin (« prefix + i ») : accepte si un id commence par lui
    miss = sorted(x for x in full if x not in ids and not re.match(r"^[0-9a-fA-F]{6}$", x)
                  and not any(i.startswith(x) and i[len(x):].isdigit() for i in ids))
    missp = sorted(x for x in pref if not any(i.startswith(x) for i in ids))
    return miss + [p + "<n>" for p in missp]


def main(argv):
    docs, javas = [], []
    it = iter(argv)
    for a in it:
        if a == "--java":
            j, d = next(it).split("=", 1)
            javas.append((j, d.split(",")))
        else:
            docs.append(a)
    ref = reference_text()
    keys = set(re.findall(r"\b([A-Z][A-Za-z]+)\s*:", ref))
    pairs = set(re.findall(r"\b([A-Z][A-Za-z]+)\s*:\s*([A-Z][A-Za-z]+)\b", ref))
    elems = set(re.findall(r"(?:^|\{)\s*([A-Z][A-Za-z]+)\s*(?:#\w+\s*)?\{", ref, re.M))
    ok = True
    for d in docs:
        bad, _ = check_doc(d, keys, pairs, elems)
        ok &= not bad
        print(f"{d} : {'OK' if not bad else ', '.join(bad)}")
    for j, ds in javas:
        miss = check_java(j, ds)
        ok &= not miss
        print(f"{os.path.basename(j)} : {'OK' if not miss else 'introuvables ' + ', '.join(miss)}")
    print("TOUT OK" if ok else "A CORRIGER")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
