"""Tenues des maisons nobles hors Empire Luo (refonte du 2026-12-16, docs/plan-familles.md, tableau « Refonte des tenues »).

Six tenues par maison, sans tenue de Doyen ni de Seigneur : Recrue (Rare), Chevalier, Mage, Noble (Epique), Chevalier royal
(Unique), Patriarche (Legendaire, remis d'office au Patriarche). Chaque maison a sa propre identite (silhouettes, casques,
coiffes, coupes, motifs) : les formes sont dans maisons_styles.py, la bibliotheque de pieces dans maisons_kit.py.
Ce fichier garde seulement les statistiques, la qualite et l'ecriture des objets.

Runkandel ne recoit ici que Chevalier, Mage et Noble (Recrue, Chevalier royal et Patriarche sont dans gen_runkandel.py) ;
Eldanior n'a pas de Patriarche ici (c'est l'armure du Roi, gen_roi.py).

Usage : python3 scripts/armures/gen_maisons.py <src/main/resources> [dossier_apercu|-] [Maison | Maison:Tenue ...]
"""
import sys

if len(sys.argv) > 2 and sys.argv[2] == "-":                                  # pas d'apercu
    sys.argv[2:3] = []
FILTERS = [a for a in sys.argv[2:] if not ("/" in a or a.startswith("."))]
for a in FILTERS:
    sys.argv.remove(a)

import maisons_styles as S                                                     # noqa: E402  (importe gen_runkandel apres le tri des arguments)
import armor_kit                                                               # noqa: E402
from armor_kit import HIDE_HELMET, coplanar_report, write_sets                 # noqa: E402

# 2 px par unite (comme les kimonos ; le jeu de base est a 1) : a 4 px, les 56 tenues pesaient 93 Mpx et faisaient deborder
# l'atlas des textures d'entites du client (« Texture atlas rejected image », armures et monstres du jeu de base sans texture,
# 2026-12-16). La geometrie reste exacte (etirement par axe), seule la texture est deux fois moins fine ; ses morceaux
# sont ranges serres (pack) : 38 % de remplissage avant, environ le double apres.
DENSITY = 2
armor_kit.set_density(DENSITY, 512, exact=True, pack=True)
S.K.rk.D = S.K.D = S.D = DENSITY

RES, PREVIEW = S.K.rk.RES, S.K.rk.PREVIEW
SLOTS = ("Head", "Chest", "Hands", "Legs")

# qualite, niveau, durabilite, son, cache le casque ; stats (vie, mana, resistance) par piece
TIERS = {
    "Recrue": ("Rare", 60, 120, "ISS_Armor_Leather", True,
               {"Head": (8, 2, 0.05), "Chest": (14, 3, 0.09), "Hands": (6, 1, 0.04), "Legs": (10, 2, 0.07)}),
    "Chevalier": ("Epic", 250, 260, "ISS_Armor_Heavy", True,
                  {"Head": (15, 5, 0.084), "Chest": (28, 9, 0.151), "Hands": (12, 4, 0.067), "Legs": (20, 6, 0.118)}),
    "ChevalierRoyal": ("Unique", 400, 380, "ISS_Armor_Heavy", True,
                       {"Head": (22, 8, 0.1), "Chest": (40, 14, 0.18), "Hands": (17, 6, 0.08), "Legs": (30, 10, 0.14)}),
    "Mage": ("Epic", 250, 220, "ISS_Armor_Cloth", True,
             {"Head": (11, 12, 0.055), "Chest": (20, 22, 0.1), "Hands": (8, 9, 0.045), "Legs": (14, 13, 0.075)}),
    "Noble": ("Epic", 250, 220, "ISS_Armor_Cloth", True,
              {"Head": (12, 8, 0.06), "Chest": (22, 12, 0.11), "Hands": (9, 5, 0.05), "Legs": (16, 8, 0.085)}),
    "Patriarche": ("Legendary", 550, 500, "ISS_Armor_Heavy", True,
                   {"Head": (30, 12, 0.116), "Chest": (55, 20, 0.21), "Hands": (22, 8, 0.093), "Legs": (40, 14, 0.161)}),
}
PATR_ROBE = {"Head": (26, 26, 0.09), "Chest": (48, 40, 0.17), "Hands": (18, 16, 0.075), "Legs": (34, 26, 0.13)}   # Patriarche en robe


def sets_of(hid, only=None):
    H = S.HOUSES[hid]
    outfits = S.outfits(hid)
    out = {}
    for tier in H.sets:
        if only and tier not in only:
            continue
        o = outfits[tier]
        quality, level, dura, sound, helm, stats = TIERS[tier]
        if tier == "Patriarche" and o.get("robe"):
            stats, sound = PATR_ROBE, "ISS_Armor_Cloth"
        helm = o.get("helm", helm)
        spec = {"prefix": "Armor_%s_%s_" % (hid, tier), "quality": quality, "level": level, "durability": dura, "sound": sound,
                "build": {s: o[s][0] for s in SLOTS},
                "pieces": {s: (o[s][1], o[s][2]) + stats[s] for s in SLOTS}}
        if helm:
            spec["hide"] = {"Head": HIDE_HELMET}
        if hid == "Runkandel" and tier in ("Chevalier", "ChevalierRoyal", "Patriarche"):
            spec["fire"] = 0.5                                                   # tueurs de dragons : resistance au feu
        if hid == "Frostguard":
            spec["resist_extra"] = {s: {"Ice": round(stats[s][2] * 0.5, 4)} for s in SLOTS}
        out[tier] = spec
    return out


def wanted():
    """{maison: tenues ou None} d'apres les filtres « Maison » ou « Maison:Tenue »."""
    if not FILTERS:
        return {h: None for h in S.HOUSES}
    out = {}
    for f in FILTERS:
        hid, _, tier = f.partition(":")
        if hid not in S.HOUSES:
            sys.exit("Maison inconnue : %s" % hid)
        if tier:
            if hid in out and out[hid] is None:
                continue
            out.setdefault(hid, set()).add(tier)
        else:
            out[hid] = None
    return out


if __name__ == "__main__":
    for hid, only in wanted().items():
        sets = sets_of(hid, only)
        reports = write_sets(RES, PREVIEW, "Items/Armors/%s" % hid, hid, sets, hid.lower(), family_tag="Plate_%s" % hid,
                             skip_in_icon=("Cape",), preview_fit=5.2, closeup_fit=9.5)
        for set_name, nodes in reports.items():
            found = coplanar_report(nodes)
            print("%s %s : %d paires coplanaires" % (hid, set_name, len(found)))
            for line in found[:12]:
                print("   ", line)
