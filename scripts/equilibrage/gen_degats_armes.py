#!/usr/bin/env python3
"""Degats des armes fixes par la rarete (2026-12-21, docs/plan-degats-rarete.md).

Chaque attaque d'une arme = la meme attaque de l'arme en FER vanilla de sa famille x coefficient de rarete x UNITE
(Commun 1, Peu commune 1,5, Rare 2, Epique 3, Unique 4, Legendaire 6, Divin 10 ; UNITE 0,5 : Commun = 5 au coup leger de
l'epee, Divin = 50). La forme des attaques de chaque arme est gardee (coup leger, lourd, signature, attaques
propres d'un artefact) : toute la serie est remise a l'echelle d'un seul facteur.

Armes traitees :
- armes du mod (tout objet de Server/Item/Items portant des degats d'arme dans ses InteractionVars) ;
- armes vanilla des familles qui ont une arme en fer (copiees dans le mod au meme chemin, qui les remplace).

Idempotent : relancer ne change rien. A relancer APRES tout generateur d'armes (weapon_catalog.py, gen_divines.py,
gen_luo_katanas.py...), qui reecrivent leurs degats.
Usage : python3 scripts/equilibrage/gen_degats_armes.py [--dry-run]
"""
import json
import os
import statistics
import sys
import zipfile

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
ITEMS = os.path.join(RES, "Server", "Item", "Items")
ZIP = os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest/Assets.zip")
COEF = {"Common": 1.0, "Uncommon": 1.5, "Rare": 2.0, "Epic": 3.0, "Unique": 4.0, "Legendary": 6.0, "Divin": 10.0}
# « 1 » = la moitie de l'arme en fer (2026-12-21 : unite 5, Divin = 50 au coup leger de l'epee ; PV des monstres x0,5,
# MobsWorldConfig.HP_SCALE). Doit rester egal a Degats.UNITE / 10.
UNITE = 0.5
VANILLA_DIR = "Server/Item/Items/Weapon/"


def damages(d):
    """{cle de variable: [dict BaseDamage, ...]} des attaques de l'objet."""
    out = {}
    for k, v in (d.get("InteractionVars") or {}).items():
        if not isinstance(v, dict):
            continue
        for it in v.get("Interactions", []):
            if isinstance(it, dict):
                bd = (it.get("DamageCalculator") or {}).get("BaseDamage")
                if isinstance(bd, dict) and bd:
                    out.setdefault(k, []).append(bd)
    return out


def total(bds):
    return sum(sum(float(x) for x in bd.values()) for bd in bds)


def obtainable(ids):
    """Ids d'armes vanilla cites par le code ou les tables de butin du mod."""
    found = set()
    for base in (os.path.join(ROOT, "src", "main", "java"), os.path.join(RES, "Server", "Drops"), os.path.join(ROOT, "scripts", "butin")):
        for dp, _, fs in os.walk(base):
            for f in fs:
                if f.endswith((".java", ".json", ".py")):
                    txt = open(os.path.join(dp, f), encoding="utf-8", errors="ignore").read()
                    found.update(i for i in ids if i in txt)
    return found


def main():
    dry = "--dry-run" in sys.argv
    z = zipfile.ZipFile(ZIP)
    vanilla = {}
    for n in z.namelist():
        if n.startswith(VANILLA_DIR) and n.endswith(".json"):
            parts = n[len(VANILLA_DIR):].split("/")
            if len(parts) == 2:
                try:
                    vanilla[parts[1][:-5]] = (parts[0], n, json.loads(z.read(n)))
                except Exception:
                    pass
    refs = {}
    for name, (fam, _, d) in vanilla.items():
        if name == f"Weapon_{fam}_Iron" and damages(d):
            refs[fam] = {k: total(v) for k, v in damages(d).items()}
    templates = {name: fam for name, (fam, _, _) in vanilla.items()}

    # objets du mod (le mod remplace la version vanilla d'un meme id)
    mod = {}
    for dp, _, fs in os.walk(ITEMS):
        for f in fs:
            if f.endswith(".json"):
                p = os.path.join(dp, f)
                try:
                    mod[f[:-5]] = (p, json.load(open(p, encoding="utf-8")))
                except Exception:
                    pass

    def family(name, d, path, depth=0):
        parent = str(d.get("Parent") or "")
        if parent.startswith("Template_Weapon_"):
            return parent[len("Template_Weapon_"):]
        if "/Weapon/" in path.replace(os.sep, "/"):
            seg = path.replace(os.sep, "/").split("/Weapon/")[1].split("/")[0]
            if seg in refs:
                return seg
        if parent in templates:
            return templates[parent]
        if parent in mod and depth < 3:
            return family(parent, mod[parent][1], mod[parent][0], depth + 1)
        return None

    jobs = []   # (id, chemin de sortie, json, famille)
    for name, (p, d) in mod.items():
        if damages(d):
            jobs.append((name, p, d, family(name, d, p)))
    # vanilla : seulement les armes que les joueurs obtiennent (recette du jeu ou butin du mod) ; les armes propres aux
    # monstres (Trork, zombies, geants...) gardent leurs degats, calibres sur les monstres du jeu.
    loot = obtainable(set(vanilla))
    for name, (fam, n, d) in vanilla.items():
        if name in mod or fam not in refs or fam == "Arrow" or not damages(d):
            continue
        if "Recipe" not in d and name not in loot:
            continue
        jobs.append((name, os.path.join(RES, n), d, fam))

    changed, skipped = 0, []
    for name, out, d, fam in sorted(jobs):
        q = d.get("Quality")
        if q not in COEF:
            skipped.append(f"{name} (qualite {q})")
            continue
        ref = refs.get(fam)
        dm = damages(d)
        shared = [k for k in dm if ref and k in ref and ref[k] > 0]
        if not shared:
            skipped.append(f"{name} (famille {fam} sans attaque commune avec le fer)")
            continue
        m_old = statistics.median(total(dm[k]) / ref[k] for k in shared)
        scale = COEF[q] * UNITE / m_old
        if abs(scale - 1) < 0.15:            # arrondi des petites valeurs entieres : deja au bareme
            continue
        for bds in dm.values():
            for bd in bds:
                for t, v in bd.items():
                    bd[t] = max(1, round(float(v) * scale))
        changed += 1
        light = shared[0]
        print(f"{name:52s} {fam:10s} {q:10s} x{scale:5.2f}  {light} -> {total(dm[light]):.0f}")
        if not dry:
            os.makedirs(os.path.dirname(out), exist_ok=True)
            json.dump(d, open(out, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
    print(f"\n{changed} arme(s) remises au bareme{' (essai, rien ecrit)' if dry else ''} ; {len(skipped)} ignoree(s) :")
    for s in skipped:
        print("  -", s)


if __name__ == "__main__":
    main()
