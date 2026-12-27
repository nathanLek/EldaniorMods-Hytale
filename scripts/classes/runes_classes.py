#!/usr/bin/env python3
"""Regles des runes de classe (2026-12-15) : ce qu'une classe recoit en manuels et peut utiliser (classes.json > runes).

    python3 scripts/classes/runes_classes.py          applique les regles a classes.json et regenere le catalogue
    python3 scripts/classes/runes_classes.py --dry    affiche seulement ce qui changerait

Regles (decisions de l'utilisateur, 2026-12-15) :
  1. Plafond Unique : aucune rune Legendaire (ni plus) dans les runes d'une classe ; elles restent en butin (manuels).
     Exception : les classes Divines gardent leurs runes Divines (decision du 2026-12-14 : runes Divines existantes).
  2. Au plus UNE rune Unique par classe : on garde la rune propre de la lignee (scripts/runes/familles), sinon la premiere.
  3. Signatures d'armes (runes Uncommon du 2026-12-13) : celle de l'arme principale de la classe (la premiere de ses armes
     qui en a une dans sa famille ; arbaletriers : Carreau Colossal).
  4. Telekinesie (Epique) : donnee aux classes de mage Epiques ou plus qui ont deja une rune Spatiale propre (hors runes gravitationnelles generiques).
gen_familles.py classes appelle appliquer() apres avoir ajoute les runes de famille.
"""
import glob, importlib, json, os, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", ".."))
CLASSES = os.path.join(HERE, "classes.json")
SPECS = os.path.join(ROOT, "scripts", "runes", "specs")
ITEMS = os.path.join(ROOT, "src", "main", "resources", "Server", "Item", "Items", "Rune", "Ability")
FAMILLES = os.path.join(ROOT, "scripts", "runes", "familles")

RANK = {"Common": 0, "Uncommon": 1, "Rare": 2, "Epic": 3, "Unique": 4, "Legendaire": 5, "Legendary": 5, "Divin": 6, "Divine": 6}
SIGNATURES = {  # rune -> (famille de la classe, arme exigee ou liste d'ids)
    "Rune_FrappeVortex": ("guerrier", "SWORD"),
    "Rune_Fracas": ("guerrier", "MACE"),
    "Rune_TourbillonAcier": ("guerrier", "AXE"),
    "Rune_LameRasoir": ("assassin", "DAGGER"),
    "Rune_Volee": ("archer", "BOW"),
    "Rune_CarreauColossal": ("archer", ["arbaletrier", "arbaletrier_d_elite", "arbalete_lourd"]),
}
# Les Guerriers ont tous SWORD en premiere arme : la signature suit le theme de la lignee (racine du palier 2 et ses
# evolutions), l'epee restant la signature par defaut.
SIGNATURE_LIGNEES = {
    "Rune_Fracas": ["brute", "colosse", "titan", "paladin"],
    "Rune_TourbillonAcier": ["berserker", "ravageur", "fleau"],
}
SPATIAL_RUNE = "Rune_Telekinesie"
# 5. Classes Legendaires : leur rune Legendaire n'est plus donnee (plafond Unique) ; chaque lignee Legendaire (et ses
#    evolutions Legendaires) recoit a la place une rune Unique de son theme. Le Marchand n'a pas de rune Unique : ses
#    lignees Legendaires recoivent les runes Epique et Rare de leur domaine.
LEGENDAIRES = {
    "heros": ["Rune_CercleRunique"], "fleau": ["Rune_ColereDuTitan"],
    "avatar_arc": ["Rune_FlecheDesAnciens"],
    "ombre_supreme": ["Rune_Hantise"], "empereur_ombres": ["Rune_LameEternelle"],
    "roi_des_betes": ["Rune_WyverneDeGuerre"], "coeur_de_la_nature": ["Rune_SanctuaireDesBetes"],
    "prosperity_avatar": ["Rune_PluieDOr", "Rune_InteretsComposes"],
    "underworld_king": ["Rune_ContratNoir", "Rune_CaissePiegee"],
    "world_forger": ["Rune_AppelDeLaGuilde", "Rune_Tourelle"],
}
PLACEHOLDERS_SPATIAUX = {"Rune_PuitsGravitationnel", "Rune_AutoriteGravitationnelle"}


def rune_info():
    """id -> (type, rang) : fiche de rune, sinon Quality de l'objet."""
    info = {}
    for f in glob.glob(os.path.join(SPECS, "*.json")):
        s = json.load(open(f, encoding="utf-8"))
        info[s["id"]] = (s.get("type"), RANK.get(s.get("rarity"), 0))
    for f in glob.glob(os.path.join(ITEMS, "Rune_*.json")):
        rid = os.path.basename(f)[:-5]
        if rid in info: continue
        q = json.load(open(f, encoding="utf-8")).get("Quality", "Common")
        info[rid] = (None, RANK.get(q, 0))
    return info


def own_runes():
    """Rune propre -> classes de lignee qui la recoivent (conception des familles)."""
    sys.path.insert(0, FAMILLES)
    out = {}
    for f in ["guerrier", "assassin", "archer", "marchand", "dompteur", "clerc", "barde", "mage"]:
        for r in importlib.import_module(f).RUNES: out[r["id"]] = set(r["classes"])
    return out


def ancestors(by):
    parent = {}
    for c in by.values():
        for e in c.get("evolutions", []) or []: parent.setdefault(e, c["id"])
    def chain(cid):
        out, seen = [], set()
        while cid in parent and cid not in seen:
            seen.add(cid); cid = parent[cid]; out.append(cid)
        return out
    return chain


def appliquer(data, verbose=False):
    info, own = rune_info(), own_runes()
    by = {c["id"]: c for c in data}
    chain = ancestors(by)
    log = []

    def rank(r): return info.get(r, (None, 0))[1]

    for c in data:
        before = list(c.get("runes", []))
        divine = c.get("rarete") == "DIVINE"
        runes = [r for r in before if divine or rank(r) < RANK["Legendaire"]]                       # 1. plafond Unique
        given = []
        if c.get("rarete") == "LEGENDARY":                                                           # 5. Legendaires
            given = next((LEGENDAIRES[k] for k in [c["id"]] + chain(c["id"]) if k in LEGENDAIRES), [])
            if any(rank(r) == RANK["Unique"] for r in given):
                runes = [r for r in runes if r not in PLACEHOLDERS_SPATIAUX]
            runes = [r for r in given if r not in runes] + runes
        uniques = [r for r in runes if rank(r) == RANK["Unique"]]
        if len(uniques) > 1:                                                                        # 2. une seule Unique
            lineage = [c["id"]] + chain(c["id"])
            def score(r):
                if r in given: return -1
                holders = own.get(r, set())
                for depth, cid in enumerate(lineage):
                    if cid in holders: return depth
                return 99 + (1 if r in PLACEHOLDERS_SPATIAUX else 0)
            keep = min(uniques, key=lambda r: (score(r), runes.index(r)))
            runes = [r for r in runes if rank(r) != RANK["Unique"] or r == keep]
        sig = next((rid for rid, (fam, need) in SIGNATURES.items()                                   # 3. signature :
                    if c["famille"] == fam and isinstance(need, list) and c["id"] in need), None)        # arme principale
        lignee = [c["id"]] + chain(c["id"])
        sig = sig or next((rid for rid, roots in SIGNATURE_LIGNEES.items()
                           if SIGNATURES[rid][0] == c["famille"] and any(k in roots for k in lignee)), None)
        for arme in ([] if sig else (c.get("armes") or [])):
            sig = next((rid for rid, (fam, need) in SIGNATURES.items() if c["famille"] == fam and need == arme), None)
            if sig: break
        runes = [r for r in runes if r == sig or SIGNATURES.get(r, ("",))[0] != c["famille"]]       # une seule
        if sig and sig not in runes: runes.append(sig)
        if c["famille"] == "mage" and c.get("rarete") in ("EPIC", "UNIQUE", "LEGENDARY") and SPATIAL_RUNE not in runes:  # 4.
            spatial = [r for r in runes if info.get(r, (None,))[0] == "Spatial" and r not in PLACEHOLDERS_SPATIAUX]
            if spatial: runes.append(SPATIAL_RUNE)
        if runes != before:
            c["runes"] = runes
            log.append((c["id"], [r for r in before if r not in runes], [r for r in runes if r not in before]))
    if verbose:
        for cid, rem, add in log: print(f"  {cid:28s} -{rem} +{add}")
    retirees = sum(len(x[1]) for x in log); ajoutees = sum(len(x[2]) for x in log)
    print(f"runes de classe : {len(log)} classe(s) modifiee(s), {retirees} rune(s) retiree(s), {ajoutees} ajoutee(s)")
    return log


def main():
    dry = "--dry" in sys.argv
    data = json.load(open(CLASSES, encoding="utf-8"))
    appliquer(data, verbose=dry or "-v" in sys.argv)
    if dry: return
    with open(CLASSES, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")
    subprocess.run([sys.executable, os.path.join(HERE, "class_catalog.py")], cwd=ROOT, check=True)


if __name__ == "__main__":
    main()
