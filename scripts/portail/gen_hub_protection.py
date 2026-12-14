#!/usr/bin/env python3
"""
Hub sans monstres (2026-12-09, « dans le hub je ne veux pas de spawn de monstre ou meme de faille de goblin ou donjon ») :
regles de suppression d'apparitions du jeu (comme Spawn_Camp, le camp de depart vanilla), une par rayon. Le mod pose UN marqueur
invisible au centre du Hub avec la plus petite regle qui couvre tout le Hub (territory/hub/HubWard.java, RADII et PREFIX).
Groupes coupes : Aggressive, Passive, Neutral (toute apparition naturelle) ; points d'apparition (spawn markers) coupes aussi,
dont ceux de la faille gobeline du jeu.
Usage : python3 scripts/portail/gen_hub_protection.py
"""
import json, os

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "..", "src", "main", "resources", "Server", "NPC", "Spawn", "Suppression")
RADII = [32, 48, 64, 96, 128, 192, 256, 384, 512]   # = HubWard.RADII

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for r in RADII:
        path = os.path.join(OUT, f"Eldanior_Hub_R{r}.json")
        json.dump({"SuppressionRadius": r, "SuppressedGroups": ["Aggressive", "Passive", "Neutral"], "SuppressSpawnMarkers": True},
                  open(path, "w"), indent=2)
        print("ecrit", os.path.relpath(path, os.path.join(HERE, "..", "..")))
