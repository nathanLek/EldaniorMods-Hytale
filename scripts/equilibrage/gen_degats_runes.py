#!/usr/bin/env python3
"""Table des degats directs des runes (2026-12-21, docs/plan-degats-rarete.md).

Pour chaque rune (Server/Item/**/Rune_*.json) : coefficient de sa rarete et nature physique (Force) ou magique
(Intelligence). Chaque sort RuneSpell lance par la rune (lu dans son incantation Ability_<X>_Cast.json) recoit ces valeurs.
Ecrit src/main/resources/eldanior/degats_runes.json (lu par RuneDegats.java / Degats.java ; Java genere jusqu'au 2026-12-23).
A relancer apres l'ajout d'une rune (rune_tool.py new le fait).

Physique : runes de Combat, techniques martiales (Empire Luo), ou mot-cle "Physical". Le reste est magique.
"""
import glob
import json
import os
import re
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
OUT = os.path.join(RES, "eldanior", "degats_runes.json")
COEF = {"Common": 1.0, "Uncommon": 1.5, "Rare": 2.0, "Epic": 3.0, "Unique": 4.0, "Legendary": 6.0, "Divin": 10.0}
SPELL_RE = re.compile(r'"Type"\s*:\s*"RuneSpell"[^}]*?"Spell"\s*:\s*"([^"]+)"', re.S)


def spells_of(cast_root):
    if not cast_root or not cast_root.startswith("Root_Ability_"):
        return []
    x = cast_root[len("Root_Ability_"):]
    out = []
    for f in glob.glob(os.path.join(RES, "Server/Item/Interactions/Abilities", x, "*.json")):
        out += SPELL_RE.findall(open(f, encoding="utf-8").read())
    return out


def build():
    table = {}
    for f in sorted(glob.glob(os.path.join(RES, "Server/Item/**/Rune_*.json"), recursive=True)):
        try:
            d = json.load(open(f, encoding="utf-8"))
        except Exception:
            continue
        ab = d.get("Ability") or {}
        q = d.get("Quality")
        if q not in COEF or not ab:
            continue
        cats = d.get("Categories", [])
        physical = (any(c == "Eldanior_Runes.Combat" or c.startswith("Eldanior_Empire_Luo") for c in cats)
                    or "Physical" in ab.get("AbilityKeywords", []))
        rune = os.path.basename(f)[:-5]
        for spell in dict.fromkeys(spells_of(ab.get("Cast")) + [rune[5:]]):
            prev = table.get(spell)
            if prev is None or COEF[q] > prev[0]:          # sort partage : la rune la plus rare
                table[spell] = (COEF[q], physical, rune)
    return table


def write(table):
    """{sort: [coefficient, 1 physique / 0 magique]}, un sort par ligne."""
    rows = [f'"{s}":[{c},{1 if p else 0}]' for s, (c, p, _) in sorted(table.items())]
    open(OUT, "w", encoding="utf-8").write("{\n" + ",\n".join(rows) + "\n}\n")
    print(f"degats_runes.json : {len(table)} sorts")


if __name__ == "__main__":
    write(build())
