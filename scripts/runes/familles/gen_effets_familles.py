#!/usr/bin/env python3
"""Effets partages des runes de famille (2026-12-14) : Server/Entity/Effects/Eldanior/Familles/.

Poses par le code avec une duree choisie (Kit.buff -> EffectsManager.applyCustomEffect) :
  Elda_Fam_Ralenti (x0,55), Elda_Fam_Entrave (x0,15), Elda_Fam_Hate (x1,35), Elda_Fam_Hate_Forte (x1,7) : vitesse ;
  Elda_Fam_Force_<n> : +n % de degats infliges (OutgoingDamage, comme Elda_Enseignement) ;
  Elda_Fam_Garde_<n> : -n % de degats subis (DamageResistance, comme Elda_HaloProtecteur).
Usage : python3 scripts/runes/familles/gen_effets_familles.py
"""
import json, os

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", ".."))
OUT = os.path.join(ROOT, "src/main/resources/Server/Entity/Effects/Eldanior/Familles")
PARENTS = ("Physical", "Elemental", "Projectile")


def write(name, data):
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, name + ".json"), "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def speed(name, mult, debuff, comment, icon):
    write(name, {"$Comment": comment + " Duree posee par le code (Kit.buff). Genere par gen_effets_familles.py.",
                 "Duration": 1.0, "OverlapBehavior": "Overwrite", "Debuff": debuff, "StatusEffectIcon": icon,
                 "ApplicationEffects": {"HorizontalSpeedMultiplier": mult}})


def main():
    speed("Elda_Fam_Ralenti", 0.55, True, "Runes de famille : ralenti (x0,55).", "UI/StatusEffects/Poison.png")
    speed("Elda_Fam_Entrave", 0.15, True, "Runes de famille : entrave (x0,15), avec le verrou des monstres (Kit.root).", "UI/StatusEffects/Poison.png")
    speed("Elda_Fam_Hate", 1.35, False, "Runes de famille : hate (x1,35).", "UI/StatusEffects/Stamina.png")
    speed("Elda_Fam_Hate_Forte", 1.7, False, "Runes de famille : grande hate (x1,7).", "UI/StatusEffects/Stamina.png")
    for n in (10, 15, 20, 25, 30, 40, 50):
        write(f"Elda_Fam_Force_{n}", {
            "$Comment": f"Runes de famille : +{n} % de degats infliges (OutgoingDamage). Duree posee par le code. Genere par gen_effets_familles.py.",
            "Duration": 1.0, "OverlapBehavior": "Overwrite", "Debuff": False, "StatusEffectIcon": "UI/StatusEffects/Burn.png",
            "OutgoingDamage": {p: [{"Amount": n / 100, "CalculationType": "Percent"}] for p in PARENTS}})
    for n in (10, 20, 30, 40, 50, 60):
        write(f"Elda_Fam_Garde_{n}", {
            "$Comment": f"Runes de famille : -{n} % de degats subis (DamageResistance). Duree posee par le code. Genere par gen_effets_familles.py.",
            "Duration": 1.0, "OverlapBehavior": "Overwrite", "Debuff": False, "StatusEffectIcon": "UI/StatusEffects/HealthRegen.png",
            "DamageResistance": {p: [{"Amount": n / 100, "CalculationType": "Percent"}] for p in PARENTS}})
    print("effets ecrits dans", os.path.relpath(OUT, ROOT))


if __name__ == "__main__":
    main()
