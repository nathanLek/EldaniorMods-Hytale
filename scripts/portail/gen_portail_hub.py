#!/usr/bin/env python3
"""
Portail du Hub (2026-12-08, refait le 2026-12-09 : « je veux juste 1 bloc qui fasse apparaitre un portail, particules de portail
de donjon mais avec un scale de x3 ») : UN bloc, Eldanior_Portail_Hub, pose par l'admin la ou doit etre le portail.
  - le bloc lui-meme = la plateforme magique du portail de donjon du jeu (Dungeon_Portal_End : Platform_Magic_Exit, 2 x 2) ;
  - au-dessus, la particule du portail de donjon (MagicPortal_VoidKeyArt) a l'echelle x3 (~6 de large, ~9 de haut).
Marcher dans le portail (joueur hors mode Creatif) = sortie du Hub vers le point d'apparition du monde :
territory/hub/HubSystem.java (Hub.PORTAL, Hub.PORTAL_RADIUS, Hub.PORTAL_HEIGHT).
Usage : python3 scripts/portail/gen_portail_hub.py
"""
import json, os

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "src", "main", "resources")
ITEMS = os.path.join(RES, "Server", "Item", "Items", "Furniture", "Eldanior")

FX = "MagicPortal_VoidKeyArt"   # particule du portail de donjon du jeu (Dungeon_Portal_End, Y 2,5 a l'echelle 1)
FX_SCALE = 3.0
# le portail vanilla (3 de haut a l'echelle 1) flotte 0,55 au-dessus de sa plateforme ; a x3 : centre a 0,45 + 0,55 + 4,5
FX_Y = 5.5


def block():
    bt = {
        "DrawType": "Model",
        "Material": "Solid",
        "Opacity": "Transparent",
        "CustomModel": "Blocks/Miscellaneous/Platform_Magic_Exit.blockymodel",
        "CustomModelTexture": [{"Texture": "Blocks/Miscellaneous/Platform_Magic_Blue2.png", "Weight": 1}],
        "HitboxType": "Pad_Portal",
        "BlockParticleSetId": "Stone",
        "BlockSoundSetId": "Stone",
        "PhysicalMaterialId": "Stone",
        "VariantRotation": "NESW",
        "Gathering": {"Soft": {"IsWeaponBreakable": False}},
        "Light": {"Color": "#a7f", "Radius": 8},
        "AmbientSoundEventId": "SFX_Portal_Neutral",
        "Particles": [{"SystemId": FX, "PositionOffset": {"Y": FX_Y}, "Scale": FX_SCALE}],
        "TextureComputedColor": "#736940",
    }
    item = {
        "TranslationProperties": {
            "Name": "Portail du Hub",
            "Description": "Fait apparaître un grand portail au-dessus de lui. Le traverser fait sortir du Hub, vers le point "
                           "d'apparition du monde.",
        },
        "Icon": "Icons/ItemsGenerated/Portal_Return.png",
        "IconProperties": {"Scale": 0.35, "Rotation": [22.5, 45.0, 22.5], "Translation": [0.0, -13.5]},
        "Categories": ["Eldanior_System.Autres"],
        "MaxStack": 1,
        "Quality": "Rare",
        "PlayerAnimationsId": "Block",
        "ItemSoundSetId": "ISS_Blocks_Stone",
        "BlockType": bt,
    }
    out = os.path.join(ITEMS, "Eldanior_Portail_Hub.json")
    json.dump(item, open(out, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    return out


if __name__ == "__main__":
    print("ecrit", os.path.relpath(block(), RES))
    old = os.path.join(ITEMS, "Eldanior_Portail_Hub_Coeur.json")      # ancien 2e bloc (voile + cœur), retire le 2026-12-09
    if os.path.exists(old):
        os.remove(old)
        print("retire", os.path.relpath(old, RES))
