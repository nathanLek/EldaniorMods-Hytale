#!/usr/bin/env python3
"""Runes propres des familles (2026-12-14, « fais tout d'une traite ») : conception -> fiches -> runes -> classes.

    python3 scripts/runes/familles/gen_familles.py specs   [famille ...]   ecrit scripts/runes/specs/<Id>.json
    python3 scripts/runes/familles/gen_familles.py new     [famille ...]   specs + rune_tool.py new (n'ecrase jamais le Java)
    python3 scripts/runes/familles/gen_familles.py classes [famille ...]   ajoute les runes aux classes (classes.json) + catalogue
    python3 scripts/runes/familles/gen_familles.py icons   [famille ...]   regenere les icones (rune_tool.py icons)
    python3 scripts/runes/familles/gen_familles.py list                     resume

Familles : guerrier, assassin, archer, marchand, dompteur, clerc, barde, mage. Chaque module donne CLS (restriction de
RuneManager), RUNES (common.R) et DIVINES (classe Divine -> runes Divines existantes a lui donner).
Une rune d'une classe du palier 2 est donnee a la lignee et a toutes ses evolutions (catalogue : evolutions).
"""
import importlib, json, os, re, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", "..", ".."))
SPECS = os.path.join(ROOT, "scripts", "runes", "specs")
CLASSES = os.path.join(ROOT, "scripts", "classes", "classes.json")
RUNE_TOOL = os.path.join(ROOT, "scripts", "runes", "rune_tool.py")
FAMILIES = ["guerrier", "assassin", "archer", "marchand", "dompteur", "clerc", "barde", "mage", "maisons", "arts"]
sys.path.insert(0, HERE)
from common import CASTS  # noqa: E402

BAL_KEYS = ("damage", "range", "duration", "mobility", "control", "defense", "targets", "frequency", "terrain", "difficulty")


def snake(name):
    return re.sub(r"(?<!^)(?=[A-Z])", "_", name).lower()


def load(fams):
    out = []
    for f in fams:
        m = importlib.import_module(f)
        out.append((f, m))
    return out


def spec_of(m, r):
    short = r["id"][5:]
    cast = {"cameraEffect": None, "sound": None, "releaseSound": None, "handParticles": None, "costMoment": "start"}
    cast.update(CASTS[r["cast"]])
    spec = {
        "$Comment": f"Fiche generee par scripts/runes/familles/gen_familles.py ({m.__name__}.py) : modifier la conception, pas ce fichier.",
        "id": r["id"], "spell": short, "javaClass": short, "page": "rune_page_" + snake(short), "name": r["nom"],
        "type": r["type"], "rarity": r["rar"], "emblem": r["emblem"], "classes": m.CLS, "persistent": r["persistent"],
        "summary": r["resume"], "description": r["description"],
        "pageDescription": r["manuel"] + getattr(m, "PAGE_SUFFIX", f" Classes : {m.FAM}, Dragon."),
        "keywords": r["kw"], "overrides": {"mana": None, "cooldown": None, "reason": ""}, "loot": None, "cast": cast,
        "design": {"targets": r["cible"], "triggers": "clic de la rune equipee", "restrictions": m.CLS,
                   "classesDonnees": r["classes"], "balance": dict(zip(BAL_KEYS, r["bal"])),
                   "edgeCases": "cible morte ou absente : rien (ou effet sur soi) ; lanceur deconnecte : abort ; zone protegee : pas de terrain modifie",
                   "limitations": "voir la javadoc de la classe Java"},
    }
    spec.update(getattr(m, "EXTRA", {}))                         # maisons nobles : aucun butin
    if r["id"] in getattr(m, "MANUAL", {}):                       # rune apprise dans le manuel de la maison
        spec["manual"] = "Eldanior_Mouvement_" + m.MANUAL[r["id"]] + "_01"
    spec.update(r.get("spec") or {})                             # arts martiaux : cout en PV, technique de clan
    return spec


def cmd_specs(mods):
    n = 0
    for _, m in mods:
        for r in m.RUNES:
            path = os.path.join(SPECS, r["id"] + ".json")
            with open(path, "w", encoding="utf-8") as f:
                json.dump(spec_of(m, r), f, indent=2, ensure_ascii=False)
                f.write("\n")
            n += 1
    print(f"{n} fiche(s) ecrite(s) dans scripts/runes/specs/")


def check_emblems(mods):
    sys.path.insert(0, os.path.join(ROOT, "scripts", "runes"))
    import rune_icons
    missing = [r["emblem"] for _, m in mods for r in m.RUNES if r["emblem"] not in rune_icons.EMBLEMS]
    if missing: sys.exit("emblemes manquants : " + ", ".join(missing))
    names = [r["emblem"] for _, m in mods for r in m.RUNES]
    dup = sorted({e for e in names if names.count(e) > 1})
    if dup: sys.exit("emblemes en double : " + ", ".join(dup))


def cmd_new(mods):
    check_emblems(mods)
    cmd_specs(mods)
    for _, m in mods:
        for r in m.RUNES:
            res = subprocess.run([sys.executable, RUNE_TOOL, "new", os.path.join(SPECS, r["id"] + ".json")], cwd=ROOT,
                                 capture_output=True, text=True)
            ok = res.returncode == 0
            print(("  ok  " if ok else "  ERR ") + r["id"] + ("" if ok else "\n" + res.stdout[-800:] + res.stderr[-800:]))
        if hasattr(m, "apres"): m.apres(ROOT)                    # arts martiaux : niveaux requis, techniques de clan


def cmd_icons(mods):
    check_emblems(mods)
    for _, m in mods:
        for r in m.RUNES:
            subprocess.run([sys.executable, RUNE_TOOL, "icons", r["id"]], cwd=ROOT, check=True, capture_output=True)
            print("  icones", r["id"])


def descendants(by, cid, seen=None):
    seen = seen if seen is not None else set()
    for e in by.get(cid, {}).get("evolutions", []) or []:
        if e in by and e not in seen:
            seen.add(e)
            descendants(by, e, seen)
    return seen


def cmd_classes(mods):
    data = json.load(open(CLASSES, encoding="utf-8"))
    by = {c["id"]: c for c in data}
    added = 0

    def give(cid, rid, front=True):
        nonlocal added
        c = by.get(cid)
        if c is None: sys.exit(f"classe inconnue : {cid}")
        runes = c.setdefault("runes", [])
        if rid in runes: return
        runes.insert(0, rid) if front else runes.append(rid)
        added += 1

    for _, m in mods:
        for r in m.RUNES:
            if r["rar"] == "Legendaire": continue          # plafond Unique (2026-12-15) : les Legendaires restent en butin
            for cid in r["classes"]:
                give(cid, r["id"])
                for d in sorted(descendants(by, cid)): give(d, r["id"])
        for cid, runes in getattr(m, "DIVINES", {}).items():
            for rid in runes: give(cid, rid)
    sys.path.insert(0, os.path.join(ROOT, "scripts", "classes"))
    import runes_classes                                     # plafond Unique, une seule Unique, signatures d'armes (2026-12-15)
    runes_classes.appliquer(data)
    with open(CLASSES, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")
    print(f"{added} rune(s) ajoutee(s) aux classes ; catalogue :")
    subprocess.run([sys.executable, os.path.join(ROOT, "scripts", "classes", "class_catalog.py")], cwd=ROOT, check=True)


def cmd_list(mods):
    for f, m in mods:
        rars = {}
        for r in m.RUNES: rars[r["rar"]] = rars.get(r["rar"], 0) + 1
        print(f"{f:9s} {len(m.RUNES):3d} runes  {rars}")


def main():
    if len(sys.argv) < 2: sys.exit(__doc__)
    cmd, fams = sys.argv[1], sys.argv[2:] or FAMILIES
    fams = [f for f in fams if os.path.exists(os.path.join(HERE, f + ".py"))]
    mods = load(fams)
    {"specs": cmd_specs, "new": cmd_new, "classes": cmd_classes, "icons": cmd_icons, "list": cmd_list}[cmd](mods)


if __name__ == "__main__":
    main()
