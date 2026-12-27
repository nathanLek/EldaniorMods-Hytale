#!/usr/bin/env python3
"""
Portail du butin des boss (2026-12-14, demande de l'utilisateur : « lorsqu'un boss (monde, zone, donjon) meurt, faire
apparaitre un portail ; un coffre sort de ce portail pour se poser au sol ; une fois fouille, le coffre disparait »).

UN bloc technique, Eldanior_Portail_Butin, pose par le mod (TreasureChest/BossChests.java) quelques blocs au-dessus de l'endroit
ou le boss est tombe, puis retire une fois le coffre au sol :
  - invisible et traversable (comme la faille d'invasion, Eldanior_Faille_Invasion) ;
  - la particule du portail de donjon du jeu (MagicPortal_VoidKeyArt) couchee a plat (tangage 90) : une breche dans le ciel
    d'ou le coffre tombe ;
  - lumiere violette et bourdonnement du portail.
Sans categorie : il n'apparait pas dans l'inventaire creatif (bloc pose par le mod seulement).

Particules de l'animation (2026-12-14, « ameliore l'animation d'apparition du coffre ») : des emetteurs du jeu, mais dans des
systemes a duree limitee (cle "LifeSpan" du systeme, comme Weapon/Rifle/RifleShooting) : les etincelles de tresor du jeu
(Block_Treasure_Sparks) bouclent sans fin et ne peuvent pas etre lancees seules par le code.
  - Eldanior_Butin_Trainee : etincelles et paillettes de tresor, 0,4 s (lancee tous les 100 ms derriere le coffre qui tombe) ;
  - Eldanior_Butin_Lueur   : etincelles, paillettes et etoiles de tresor, 2,2 s (relancee toutes les 2 s sur le coffre pose) ;
  - Eldanior_Butin_Eclat   : eclair et gerbe d'etincelles du portail du vide, 0,8 s (ouverture et fermeture du portail).
Usage : python3 scripts/coffres/gen_portail_butin.py
"""
import json, os

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "src", "main", "resources")
ITEMS = os.path.join(RES, "Server", "Item", "Items", "Furniture", "Eldanior")

BLOCK_ID = "Eldanior_Portail_Butin"      # = BossChests.PORTAL_BLOCK
FX = "MagicPortal_VoidKeyArt"            # particule du portail de donjon du jeu (plan vertical, face Z)
FX_SCALE = 1.6                           # ~3 blocs de diametre
FX_PITCH = 90.0                          # couchee : le portail s'ouvre vers le sol


PARTICLES = os.path.join(RES, "Server", "Particles", "Eldanior", "Butin")

SYSTEMS = {
    "Eldanior_Butin_Trainee": {"LifeSpan": 0.4, "Spawners": [
        {"SpawnerId": "Block_Treasure_Spark", "FixedRotation": True},
        {"SpawnerId": "Block_Treasure_Glitter"}]},
    "Eldanior_Butin_Lueur": {"LifeSpan": 2.2, "Spawners": [
        {"SpawnerId": "Block_Treasure_Spark", "FixedRotation": True, "PositionOffset": {"Y": 0.5}},
        {"SpawnerId": "Block_Treasure_Glitter", "PositionOffset": {"Y": 0.5}},
        {"SpawnerId": "Block_Treasure_Star", "PositionOffset": {"Y": 0.3}}]},
    "Eldanior_Butin_Eclat": {"LifeSpan": 0.8, "Spawners": [
        {"SpawnerId": "MagicPortal_VoidFlash", "RotationOffset": {"Pitch": FX_PITCH}},
        {"SpawnerId": "MagicPortal_VoidSparks", "RotationOffset": {"Pitch": FX_PITCH}}]},
}


def particles():
    os.makedirs(PARTICLES, exist_ok=True)
    out = []
    for name, sysdef in SYSTEMS.items():
        d = dict(sysdef)
        d["CullDistance"] = 60.0
        d["IsImportant"] = True
        p = os.path.join(PARTICLES, name + ".particlesystem")
        with open(p, "w", encoding="utf-8") as f:
            json.dump(d, f, ensure_ascii=False, indent=2)
            f.write("\n")
        out.append(p)
    return out


def block():
    item = {
        "$Comment": "Genere par scripts/coffres/gen_portail_butin.py : ne pas modifier.",
        "TranslationProperties": {
            "Name": "Portail du butin",
            "Description": "Bloc technique : portail ouvert à la mort d'un boss, d'où tombe son coffre.",
        },
        "Icon": "Icons/ItemsGenerated/Portal_Return.png",
        "IconProperties": {"Scale": 0.35, "Rotation": [22.5, 45.0, 22.5], "Translation": [0.0, -13.5]},
        "MaxStack": 1,
        "Quality": "Technical",
        "BlockType": {
            "Material": "Empty",
            "DrawType": "Empty",
            "Opacity": "Transparent",
            "Support": {"Down": [{"Support": "Ignored"}]},
            "AmbientSoundEventId": "SFX_Portal_Neutral",
            "Particles": [{"SystemId": FX, "Scale": FX_SCALE, "PositionOffset": {"Y": 0.5},
                           "RotationOffset": {"Pitch": FX_PITCH}}],
            "Light": {"Color": "#a7f", "Radius": 10},
        },
    }
    out = os.path.join(ITEMS, BLOCK_ID + ".json")
    os.makedirs(ITEMS, exist_ok=True)
    with open(out, "w", encoding="utf-8") as f:
        json.dump(item, f, ensure_ascii=False, indent=2)
        f.write("\n")
    return out


if __name__ == "__main__":
    print("ecrit", os.path.relpath(block(), RES))
    for p in particles():
        print("ecrit", os.path.relpath(p, RES))
