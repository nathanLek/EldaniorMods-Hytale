"""Catalogue des ateliers des PNJ Artisans (2026-12-06) -> src/main/resources/eldanior/ateliers.json (+ objets, icones, langue).

Source unique des onglets, categories et recettes des 15 ateliers (ateliers/AtelierRecipes.java le lit tel quel) :
  1. toutes les recettes du jeu (assets vanilla + objets du mod qui les remplacent), reparties par metier selon l'etabli
     d'origine, sa categorie et le debut de l'identifiant (bois -> Charpente, pierre -> Taille de pierre, meubles -> Ebenisterie...) ;
  2. une recette creee pour chaque bloc constructible du jeu qui n'en a pas (metal, beton, toiles, variantes de pierre et de
     bois, meubles uniques, vitres, plantes, coraux...), pour que chaque bloc ait son metier ;
  3. les chaines d'objets intermediaires des captures (manche, baton et corde d'arc, bobine de fil, charbon, chutes) et les
     recettes finales qui les utilisent (armes, arcs, armures de tissu et de cuir) - dans les ateliers seulement ;
  4. les pilules de l'Alchimiste (objets crees ici).
Niveau requis, XP et duree sont calcules ici.

Usage : python3 scripts/ateliers/gen_recettes.py [--report]
Rapport : docs/ateliers-recettes.md (nombre de recettes par atelier et categorie, blocs ecartes).
"""
import json, os, re, sys, hashlib, collections

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
VANILLA = os.path.expanduser("~/Desktop/Assets Hytale")
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

TILES = 40      # tuiles par categorie (gen_atelier_ui.py)
CATS = 10       # categories par onglet
TABS = 6        # onglets par atelier (deux rangees de 3)

# ---------------------------------------------------------------------------------------------------------------- objets

def load_items():
    items = {}
    for base in (os.path.join(VANILLA, "Server", "Item", "Items"), os.path.join(RES, "Server", "Item", "Items")):
        mod = base.startswith(RES)
        for dp, _, fs in os.walk(base):
            for f in fs:
                if not f.endswith(".json"):
                    continue
                p = os.path.join(dp, f)
                try:
                    j = json.load(open(p, encoding="utf-8"))
                except Exception:
                    continue
                iid = j.get("Id") or f[:-5]
                items[iid] = {"j": j, "dir": os.path.relpath(dp, base), "mod": mod}
    return items


sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "consommables"))
ITEMS = load_items()


def inherited(iid, key, depth=0):
    it = ITEMS.get(iid)
    if not it or depth > 8:
        return None
    j = it["j"]
    if key in j:
        return j[key]
    par = j.get("Parent")
    return inherited(par, key, depth + 1) if par else None


def is_block(iid):
    return inherited(iid, "BlockType") is not None


def recipes_of(iid):
    j = ITEMS[iid]["j"]
    out = []
    if isinstance(j.get("Recipe"), dict):
        out.append(j["Recipe"])
    for r in j.get("Recipes") or []:
        if isinstance(r, dict):
            out.append(r)
    return out


RESOURCE_TYPES = {f[:-5] for f in os.listdir(os.path.join(VANILLA, "Server", "Item", "ResourceTypes")) if f.endswith(".json")}


def exists(iid):
    return iid in ITEMS


# ------------------------------------------------------------------------------------------------- ateliers et onglets
# atelier -> [(onglet, icone, cle Metier, [categories])] ; une recette va dans (atelier, onglet, categorie) par son nom.

LAYOUT = {
    "SCIERIE": [("Scierie", "Wood_Goldenwood_Planks", "CRAFT_SCIERIE",
                 ["Planches", "Bois décoratif", "Bois ouvragé", "Intermédiaires"])],
    "FONDERIE": [("Fonte", "Ingredient_Bar_Iron", "CRAFT_FONDERIE",
                  ["Lingots", "Charbon", "Pierres cuites", "Verrerie"]),
                 ("Recyclage", "Ore_Iron", "CRAFT_RECYCLAGE", ["Recyclage"])],
    "FORGE": [("Armure", "Armor_Copper_Head", "CRAFT_ARMURERIE",
               ["Casques", "Plastrons", "Gantelets", "Jambières", "Boucliers"]),
              ("Arme", "Weapon_Sword_Iron", "CRAFT_FORGE_ARMES",
               ["Épées", "Épées longues", "Haches", "Haches de bataille", "Masses", "Gourdins", "Dagues", "Arcs et arbalètes",
                "Flèches", "Autres armes"]),
              ("Outils", "Tool_Hatchet_Iron", "CRAFT_ARMURERIE", ["Outils"])],
    "CUISINE": [("Cuisine", "Food_Bread", "CRAFT_CUISINE",
                 ["Ingrédients", "Plats préparés", "Pâtisseries et pains", "Feu de camp"])],
    "TANNERIE": [("Tannage", "Ingredient_Leather_Medium", "CRAFT_TANNERIE", ["Cuirs", "Lanières et cordes"])],
    "SELLERIE": [("Cuir", "Armor_Leather_Light_Head", "CRAFT_TANNERIE", ["Casques", "Plastrons", "Gantelets", "Jambières"]),
                 ("Chasse", "Utility_Leather_Backpack", "CRAFT_TANNERIE", ["Sacs et carquois"])],
    "TISSAGE": [("Tissage", "Ingredient_Bolt_Cotton", "CRAFT_COUTURE", ["Rouleaux", "Chutes", "Fils"])],
    "COUTURE": [("Couture", "Armor_Cloth_Linen_Head", "CRAFT_COUTURE", ["Casques", "Plastrons", "Gantelets", "Jambières"]),
                ("Toiles", "Cloth_Roof_Leather", "CRAFT_COUTURE", ["Toiles de cuir", "Toiles colorées", "Blocs de laine", "Tissus"])],
    "CHARPENTE": [("Charpente", "Wood_Goldenwood_Beam", "CRAFT_SCIERIE",
                   ["Poutres", "Escaliers", "Dalles", "Toits", "Toits pentus", "Toits plats", "Clôtures et portails", "Murs de bois"]),
                  ("Bois brut", "Wood_Oak_Trunk_Full", "CRAFT_SCIERIE", ["Troncs", "Branches", "Racines", "Bambou"])],
    "MACONNERIE": [("Taille", "Rock_Stone_Brick", "CRAFT_MACONNERIE",
                    ["Briques", "Décoratif", "Ornementé", "Lisse", "Piliers", "Chemins", "Murets"]),
                   ("Formes", "Rock_Stone_Brick_Stairs", "CRAFT_MACONNERIE",
                    ["Escaliers", "Dalles", "Toits", "Toits pentus", "Toits plats", "Toits creux", "Poutres", "Tuyaux"]),
                   ("Pierre brute", "Rock_Stone_Cobble", "CRAFT_MACONNERIE",
                    ["Pavés", "Moussus", "Stalactites", "Éboulis", "Graviers et terres", "Argile et plâtre", "Neige et glace", "Pierres runiques"]),
                   ("Béton", "Build_Grey_Cube", "CRAFT_MACONNERIE", ["Béton", "Béton : formes", "Béton : toits"])],
    "FERRONNERIE": [("Métal", "Metal_Iron_Smooth", "CRAFT_FONDERIE",
                     ["Blocs de métal", "Formes", "Toits", "Tuyaux", "Grilles et chaînes"]),
                    ("Mécanismes", "Scrap_Hook", "CRAFT_FONDERIE", ["Gadgets", "Runes gobelines", "Fragments"])],
    "EBENISTERIE": [("Meubles", "Furniture_Village_Chair", "CRAFT_EBENISTERIE",
                     ["Lits", "Sièges", "Tables", "Rangement", "Coffres", "Étagères et bibliothèques"]),
                    ("Portes et fenêtres", "Furniture_Village_Door", "CRAFT_EBENISTERIE",
                     ["Portes", "Fenêtres", "Vitres", "Trappes et échelles", "Plates-formes", "Panneaux", "Cloisons"]),
                    ("Lumières", "Deco_Lantern", "CRAFT_EBENISTERIE", ["Lanternes et lampes", "Torches et braseros", "Lumières colorées"]),
                    ("Décoration", "Furniture_Village_Painting_2x1", "CRAFT_EBENISTERIE",
                     ["Tableaux et bannières", "Statues", "Pots et poteries", "Textiles", "Saisonnier", "Os et trophées", "Divers"])],
    "ALCHIMIE": [("Potions", "Potion_Health", "CRAFT_ALCHIMIE",
                  ["Potions de vie", "Potions d'endurance", "Potions de mana", "Régénération", "Potions d'Eldanior",
                   "Poisons et remèdes", "Métamorphoses", "Fioles", "Bombes"]),
                 ("Pilules", "Eldanior_Pilule_Vitalite", "CRAFT_ALCHIMIE", ["Pilules", "Pilules martiales", "Poudres et encens"])],
    # 2026-12-06 : Arcaniste (capture « Arcana ») ; les recettes de l'etabli arcanique du jeu quittent l'Alchimie
    "ARCANES": [("Arcanes", "Weapon_Staff_Crystal_Flame", "CRAFT_ARCANES", ["Bâtons", "Baguettes", "Grimoires", "Totems"]),
                ("Portails", "Portal_Device", "CRAFT_ARCANES", ["Clés de portail", "Portails"]),
                ("Essences", "Ingredient_Life_Essence_Concentrated", "CRAFT_ARCANES", ["Essences"])],
    # 2026-12-08 (demande de l'utilisateur) : la Forge divine, metier du forgeron legendaire (guards/LegendarySmiths) :
    # recettes de la Forge Divine (sauf tresors de famille), armures divines de classe et mousquets (memes materiaux que sa
    # boutique, scripts/guards/gen_forge_legendaire.py)
    "FORGE_DIVINE": [("Armes divines", "Artefact_Sword_Excalibur", "CRAFT_FORGE_DIVINE",
                      ["Épées", "Haches", "Masses", "Dagues", "Lances", "Arcs", "Bâtons et baguettes", "Boucliers", "Armes à feu"]),
                     ("Armures divines", "Armor_Divin_Guerrier_Chest", "CRAFT_FORGE_DIVINE", ["Guerrier", "Mage", "Archer", "Assassin"]),
                     ("Forge", "Munition_Balle_Divine", "CRAFT_FORGE_DIVINE", ["Munitions", "Matériaux", "Établi"])],
    "JARDIN": [("Semis", "Plant_Seeds_Pumpkin", "CRAFT_AGRICULTURE", ["Graines", "Graines magiques", "Pousses", "Ferme"]),
               ("Végétaux", "Plant_Flower_Common_Red", "CRAFT_AGRICULTURE",
                ["Fleurs", "Herbes", "Feuillages", "Buissons et ronces", "Mousses", "Cactus et roseaux", "Lianes", "Champignons",
                 "Décoration végétale", "Jardinières"])],
    "PECHERIE": [("Poissons", "Food_Fish_Raw", "CRAFT_PECHE", ["Poissons", "Pêche"]),
                 ("Fonds marins", "Plant_Coral_Block_Green", "CRAFT_PECHE", ["Coraux", "Algues"])],
}

BLOCKED = {"Test", "Tinkering_Target_Dummy"}

TIMED = {"SCIERIE", "FONDERIE", "CUISINE", "TANNERIE", "TISSAGE", "ALCHIMIE", "JARDIN", "PECHERIE"}

# ------------------------------------------------------------------------------------------------------------ niveaux

TIERS = {"Crude": 1, "Wood": 1, "Stone": 1, "Copper": 1, "Wool": 1, "Soft": 1, "Light": 3, "Silver": 5, "Linen": 5,
         "Bronze": 5, "Iron": 8, "Cotton": 8, "Medium": 8, "Gold": 12, "Steel": 12, "Cobalt": 15, "Silk": 15, "Heavy": 15,
         "Ancient": 15, "Ornate": 18, "Thorium": 23, "Raven": 23, "Dark": 23, "Scaled": 23, "Mithril": 30,
         "Cindercloth": 30, "Adamantite": 38, "Storm": 38, "Shadoweave": 38, "Onyxium": 45, "Stormsilk": 45, "Prisma": 50,
         "Prismic": 50, "Prismaloom": 50,
         # pierre, bois et styles (blocs de construction)
         "Sandstone": 3, "Ledge": 3, "Clay": 3, "Snow": 3, "Shale": 5, "Slate": 5, "Chalk": 5, "Lime": 5, "Basalt": 8,
         "Calcite": 8, "Peach": 8, "Marble": 12, "Quartzite": 12, "Aqua": 15, "Volcanic": 15, "Magma": 18, "Hive": 18,
         "Runic": 23, "Iridescent": 30, "Zinc": 5, "Orbis": 12, "Goblin": 12,
         "Softwood": 1, "Lightwood": 1, "Hardwood": 3, "Greenwood": 3, "Drywood": 5, "Tropicalwood": 5, "Darkwood": 8,
         "Deadwood": 8, "Blackwood": 12, "Goldenwood": 15,
         "Village": 1, "Tavern": 3, "Lumberjack": 3, "Jungle": 8, "Feran": 8, "Kweebec": 8, "Desert": 8, "Castle": 12,
         "Human": 15, "Frozen": 18, "Temple": 23, "Scarak": 23, "Royal": 30, "Cybercity": 38,
         "Lesser": 1, "Small": 3, "Large": 15, "Greater": 23}


# --- Forge divine (2026-12-08) ---------------------------------------------------------------------------------------------------
FAMILY = ("Artefact_Sword_Ryukiri", "Artefact_Sword_Tenryumaru", "Artefact_Sword_Kinryu")   # tresors de famille : jamais
DIVINE_BAR, ADAMANTITE = "Ingredient_Bar_Divin", "Ingredient_Bar_Adamantite"
DIVINE_PIECES = {"Hands": ((8, 12), 15, "Gantelets"), "Head": ((10, 16), 17, "Casques"), "Legs": ((12, 20), 19, "Jambières"),
                 "Chest": ((16, 24), 22, "Plastrons")}                    # (lingots divins, adamantite), niveau
DIVINE_MUSKETS = ("Artefact_Mousquet_BlackBess", "Artefact_Mousquet_GreenColt", "Artefact_Mousquet_BlueTiger")
DIVINE_CATS = {"Forge_Epees": "Épées", "Forge_Haches": "Haches", "Forge_Masses": "Masses", "Forge_Dagues": "Dagues",
               "Forge_Lances": "Lances", "Forge_Arcs": "Arcs", "Forge_Batons": "Bâtons et baguettes", "Forge_Boucliers": "Boucliers"}
# niveaux bas : chaque fabrication coute des lingots divins (~1 M) ; on monte le metier avec les munitions et les Uniques
DIVINE_LEVEL = {"Epic": 1, "Unique": 5, "Legendary": 12, "Divin": 20}


def divine_where(out, cat):
    """(atelier, onglet, categorie) d'une recette de la Forge Divine, None pour un tresor de famille."""
    if out in FAMILY:
        return None
    if out.startswith("Munition_"):
        return ("FORGE_DIVINE", "Forge", "Munitions")
    if out.startswith(("Metal_", "Ingredient_")):
        return ("FORGE_DIVINE", "Forge", "Matériaux")
    return ("FORGE_DIVINE", "Armes divines", DIVINE_CATS.get(cat, "Épées"))


def divine_level(out):
    if out.startswith("Armor_Divin_"):
        return DIVINE_PIECES.get(out.rsplit("_", 1)[-1], (None, 20))[1]
    if out in DIVINE_MUSKETS:
        return 12
    if out.startswith(("Bench_", "Metal_")):
        return 1
    return DIVINE_LEVEL.get(inherited(out, "Quality") or "", 1)


def level_of(out, inputs):
    best = 0
    for tok in out.split("_"):
        best = max(best, TIERS.get(tok, 0))
    return max(1, min(50, best))


def xp_of(atelier, kind, lvl):
    if atelier == "FORGE_DIVINE":                        # metier cher : beaucoup d'XP par fabrication (munitions 50)
        return 30 + 20 * lvl
    if kind == "equip":
        return 15 + 12 * lvl
    if kind == "furniture":
        return 6 + 3 * lvl
    if kind == "block":
        return 1 + lvl // 4
    if kind == "food":
        return 8 + 6 * lvl
    if kind == "potion":
        return 10 + 6 * lvl
    return 3 + round(1.5 * lvl)              # transformation, plante


def kind_of(atelier, out):
    if out.startswith(("Armor_", "Weapon_Shield", "Artefact_")) or (out.startswith("Weapon_") and not out.startswith("Weapon_Arrow")):
        return "equip"
    if out.startswith(("Tool_", "Utility_")):
        return "equip"
    if atelier == "CUISINE":
        return "food"
    if atelier == "ALCHIMIE":
        return "potion"
    if atelier == "EBENISTERIE":
        return "furniture"
    if atelier in ("CHARPENTE", "MACONNERIE", "FERRONNERIE") or (atelier == "COUTURE" and out.startswith("Cloth_")):
        return "block"
    return "transfo"


DEFAULT_SECONDS = {"SCIERIE": 4, "FONDERIE": 6, "CUISINE": 6, "TANNERIE": 8, "TISSAGE": 5, "ALCHIMIE": 10, "JARDIN": 6,
                   "PECHERIE": 5}

# ----------------------------------------------------------------------------------- 1. repartition des recettes du jeu

WOOD_SHAPES = {"Beam": "Poutres", "Stairs": "Escaliers", "HalfSlab": "Dalles", "Wall": "Murs de bois", "Gate": "Clôtures et portails"}
STONE_SHAPES = {"Bricks": ("Taille", "Briques"), "Decorative": ("Taille", "Décoratif"), "Ornate": ("Taille", "Ornementé"),
                "Smooth": ("Taille", "Lisse"), "SmoothHalfSlab": ("Taille", "Lisse"), "Pillar": ("Taille", "Piliers"),
                "Structural-Rock": ("Taille", "Chemins"), "Wall": ("Taille", "Murets"), "Stairs": ("Formes", "Escaliers"),
                "HalfSlab": ("Formes", "Dalles"), "Beam": ("Formes", "Poutres")}
FURNITURE_CATS = {"Bench": ("Meubles", "Sièges"), "Chair": ("Meubles", "Sièges"), "Stool": ("Meubles", "Sièges"),
                  "Table": ("Meubles", "Tables"), "Wardrobe": ("Meubles", "Rangement"), "Bookshelf": ("Meubles", "Étagères et bibliothèques"),
                  "Shelf": ("Meubles", "Étagères et bibliothèques"), "Door": ("Portes et fenêtres", "Portes"),
                  "Window": ("Portes et fenêtres", "Fenêtres"), "Trapdoor": ("Portes et fenêtres", "Trappes et échelles"),
                  "Ladder": ("Portes et fenêtres", "Trappes et échelles"), "Platform": ("Portes et fenêtres", "Plates-formes"),
                  "Sign": ("Portes et fenêtres", "Panneaux")}


def roof_cat(out):
    if out.endswith("_Hollow"):
        return "Toits creux"
    if "_Roof_Steep" in out or "_Roof_Shallow" in out:
        return "Toits pentus"
    if "_Roof_Flat" in out:
        return "Toits plats"
    return "Toits"


def assign_game(out, bench, cats):
    """(atelier, onglet, categorie) d'une recette du jeu, ou None (hors ateliers)."""
    cat = cats[0] if cats else ""
    if bench == "Forge_Divine":
        return divine_where(out, cat)
    if out == "Bench_Forge_Divine":
        return ("FORGE_DIVINE", "Forge", "Établi")                       # l'etabli du metier, chez le forgeron legendaire
    if out.startswith("Cloth_Block_Wool"):
        return ("COUTURE", "Toiles", "Blocs de laine")
    if out.startswith(("Deco_Coral", "Deco_Starfish")):
        return ("PECHERIE", "Fonds marins", "Coraux")
    if bench == "Farmingbench" and out.startswith("Soil_"):
        return ("MACONNERIE", "Pierre brute", "Graviers et terres")
    wood = out.startswith("Wood_")
    stone = out.startswith(("Rock_", "Soil_"))
    if bench == "Builders":
        if cat in ("WoodPlanks", "DecorativePlanks", "OrnatePlanks"):
            return ("SCIERIE", "Scierie", {"WoodPlanks": "Planches", "DecorativePlanks": "Bois décoratif", "OrnatePlanks": "Bois ouvragé"}[cat])
        if cat in FURNITURE_CATS:
            return ("EBENISTERIE",) + FURNITURE_CATS[cat]
        if cat == "Roof":
            if wood:
                rc = roof_cat(out)
                return ("CHARPENTE", "Charpente", "Toits" if rc == "Toits creux" else rc)
            if out.startswith("Metal_"):
                return ("FERRONNERIE", "Métal", "Toits")
            return ("MACONNERIE", "Formes", roof_cat(out))
        if wood and cat in WOOD_SHAPES:
            return ("CHARPENTE", "Charpente", WOOD_SHAPES[cat])
        if wood and cat == "Gate":
            return ("CHARPENTE", "Charpente", "Clôtures et portails")
        if stone and cat in STONE_SHAPES:
            return ("MACONNERIE",) + STONE_SHAPES[cat]
        if cat == "Gate" or (cat == "Wall" and out.startswith("Furniture_")):
            return ("CHARPENTE", "Charpente", "Clôtures et portails")
        if out.startswith(("Deco_Iron", "Metal_")) or cat == "Platform" and "Iron" in out:
            return ("FERRONNERIE", "Métal", "Grilles et chaînes")
        if out.startswith("Deco_Rope"):
            return ("COUTURE", "Toiles", "Tissus")
        if stone or out.startswith("Build_"):
            return ("MACONNERIE", "Taille", "Briques")
        if wood:
            return ("CHARPENTE", "Charpente", "Poutres")
        return ("EBENISTERIE", "Décoration", "Divers")
    if bench == "Furniture_Bench":
        m = {"Furniture_Beds": ("Meubles", "Lits"), "Furniture_Lighting": ("Lumières", "Lanternes et lampes"),
             "Furniture_Storage": ("Meubles", "Coffres"), "Furniture_Misc": ("Décoration", "Divers"),
             "Furniture_Seasonal": ("Décoration", "Saisonnier"), "Furniture_Village_Walls": ("Portes et fenêtres", "Cloisons"),
             "Furniture_Textiles": ("Décoration", "Textiles")}
        if cat == "Furniture_Pottery":
            return ("MACONNERIE", "Pierre brute", "Argile et plâtre")
        if cat == "Furniture_Lighting" and any(k in out for k in ("Torch", "Brazier")):
            return ("EBENISTERIE", "Lumières", "Torches et braseros")
        if out.startswith("Bench_"):
            return None                                                   # etablis : plus tard, etablis dedies
        return ("EBENISTERIE",) + m.get(cat, ("Décoration", "Divers"))
    if bench in ("Architects", "Architectsbench", "Furniture_Misc"):
        if "Crate" in out or "Counter" in out:
            return ("EBENISTERIE", "Meubles", "Rangement")
        return ("EBENISTERIE", "Décoration", "Divers")
    if bench == "Furnace":
        if out.startswith("Ingredient_Bar_"):
            return ("FONDERIE", "Fonte", "Lingots")
        if out.startswith("Potion_"):
            return ("FONDERIE", "Fonte", "Verrerie")
        return ("FONDERIE", "Fonte", "Pierres cuites")
    if bench == "Salvagebench":
        return ("FONDERIE", "Recyclage", "Recyclage")
    if bench == "Armor_Bench":
        return ("FORGE", "Armure", {"Armor_Head": "Casques", "Armor_Chest": "Plastrons", "Armor_Hands": "Gantelets",
                                    "Armor_Legs": "Jambières", "Weapon_Shield": "Boucliers"}.get(cat, "Casques"))
    if bench == "TODO" and cat.startswith("Armor_"):
        part = {"Armor_Head": "Casques", "Armor_Chest": "Plastrons", "Armor_Hands": "Gantelets", "Armor_Legs": "Jambières"}[cat]
        if out.startswith("Armor_Leather_"):
            return ("SELLERIE", "Cuir", part)
        if out.startswith("Armor_Cloth_"):
            return ("COUTURE", "Couture", part)
        if out.startswith(("Armor_Bronze", "Armor_Steel")):
            return ("FORGE", "Armure", part)
        return None
    if bench in ("Weapon_Bench", "Armory"):
        if out.startswith("Weapon_Arrow"):
            return ("FORGE", "Arme", "Flèches")
        m = {"Weapon_Sword": "Épées", "Weapon_Longsword": "Épées longues", "Weapon_Axe": "Haches", "Weapon_Battleaxe": "Haches de bataille",
             "Weapon_Mace": "Masses", "Weapon_Club": "Gourdins", "Weapon_Daggers": "Dagues", "Weapon_Bow": "Arcs et arbalètes"}
        key = cat.replace("Weapons.", "Weapon_")
        return ("FORGE", "Arme", m.get(key, "Autres armes"))
    if bench == "Workbench" and cat == "Workbench_Tools":
        return ("FORGE", "Outils", "Outils")
    if bench == "ArmorBench":
        return ("SELLERIE", "Chasse", "Sacs et carquois")
    if bench == "Cookingbench":
        if out.startswith("Food_Fish_Raw"):
            return ("PECHERIE", "Poissons", "Poissons")
        return ("CUISINE", "Cuisine", {"Ingredients": "Ingrédients", "Prepared": "Plats préparés", "Baked": "Pâtisseries et pains"}.get(cat, "Ingrédients"))
    if bench == "Campfire":
        return ("CUISINE", "Cuisine", "Feu de camp")
    if bench == "Tannery":
        return ("TANNERIE", "Tannage", "Cuirs")
    if bench == "Loombench":
        return ("TISSAGE", "Tissage", "Rouleaux")
    if bench == "Alchemybench":
        if cat == "Alchemy_Seeds":
            return ("JARDIN", "Semis", "Graines magiques")
        if cat == "Alchemy_Bombs":
            return ("ALCHIMIE", "Potions", "Bombes")
        if cat == "Alchemy_Potions_Misc":
            return ("ALCHIMIE", "Potions", "Métamorphoses")
        return ("ALCHIMIE", "Potions", potion_cat(out))
    if bench == "Arcanebench":
        return ("ARCANES",) + arcane_cat(out)
    if bench == "Farmingbench":
        if cat == "Seeds":
            return ("JARDIN", "Semis", "Graines")
        if cat == "Saplings":
            return ("JARDIN", "Semis", "Pousses")
        if cat == "Essence":
            return ("ARCANES", "Essences", "Essences")
        if cat == "Planters":
            return ("JARDIN", "Végétaux", "Jardinières")
        if cat == "Farming":
            return ("JARDIN", "Semis", "Ferme")
        return ("JARDIN", "Végétaux", plant_cat(out))
    if bench == "GoblinLab_Workbench":
        if cat == "GoblinLab_Decoration":
            return ("EBENISTERIE", "Décoration", "Tableaux et bannières")
        return ("FERRONNERIE", "Mécanismes", {"GoblinLab_Gadgets": "Gadgets", "GoblinLab_Runes": "Runes gobelines"}.get(cat, "Fragments"))
    return None


def arcane_cat(out):
    """(onglet, categorie) de l'Arcaniste."""
    if "PortalKey" in out:
        return ("Portails", "Clés de portail")
    if "Portal" in out or "Teleporter" in out:
        return ("Portails", "Portails")
    if "Totem" in out or "Deployable" in out:
        return ("Arcanes", "Totems")
    if "Wand" in out:
        return ("Arcanes", "Baguettes")
    if "Spellbook" in out:
        return ("Arcanes", "Grimoires")
    return ("Arcanes", "Bâtons")


# Batons, baguettes et grimoires du jeu sans recette (2026-12-06) : (entrees, niveau). Manche = Eldanior_Manche (Scierie).
MAGIC_GEN = {
    "Weapon_Staff_Wood": ([("Eldanior_Manche", 1), ("#Wood_Trunk", 2), ("Ingredient_Fibre", 2)], 1),
    "Weapon_Staff_Bo_Wood": ([("Eldanior_Manche", 1), ("#Wood_Trunk", 3)], 1),
    "Weapon_Staff_Bo_Bamboo": ([("Eldanior_Manche", 1), ("#Wood_Bamboo_Trunk", 4)], 3),
    "Weapon_Staff_Cane": ([("Eldanior_Manche", 1), ("#Wood_Trunk", 1), ("Ingredient_Strap_Leather", 1)], 3),
    "Weapon_Staff_Wood_Kweebec": ([("Eldanior_Manche", 1), ("#Wood_Trunk", 2), ("Ingredient_Life_Essence", 3)], 6),
    "Weapon_Staff_Wood_Rotten": ([("Eldanior_Manche", 1), ("Ingredient_Tree_Bark", 4), ("Ingredient_Void_Essence", 2)], 8),
    "Weapon_Staff_Onion": ([("Eldanior_Manche", 1), ("Plant_Crop_Onion_Item", 8)], 3),
    "Weapon_Staff_Bone": ([("Eldanior_Manche", 1), ("Ingredient_Bone_Fragment", 10)], 5),
    "Weapon_Staff_Student": ([("Eldanior_Manche", 1), ("#Wood_Trunk", 2), ("Ingredient_Crystal_Blue", 1)], 2),
    "Weapon_Staff_Copper": ([("Eldanior_Manche", 1), ("Ingredient_Bar_Copper", 3), ("Ingredient_Crystal_Blue", 1)], 1),
    "Weapon_Staff_Bronze": ([("Eldanior_Manche", 1), ("Ingredient_Bar_Bronze", 4), ("Ingredient_Crystal_Blue", 1)], 5),
    "Weapon_Staff_Iron": ([("Eldanior_Manche", 1), ("Ingredient_Bar_Iron", 5), ("Ingredient_Crystal_Cyan", 1)], 8),
    "Weapon_Staff_Wizard": ([("Eldanior_Manche", 1), ("Ingredient_Crystal_Blue", 3), ("Ingredient_Bar_Gold", 2), ("Ingredient_Motes_Light", 2)], 10),
    "Weapon_Staff_Crystal_Purple": ([("Eldanior_Manche", 1), ("Ingredient_Crystal_Purple", 4), ("Ingredient_Bar_Silver", 2)], 12),
    "Weapon_Staff_Crystal_Red": ([("Eldanior_Manche", 1), ("Ingredient_Crystal_Red", 4), ("Ingredient_Bar_Silver", 2)], 12),
    "Weapon_Staff_Scrap_Lightbulb": ([("Eldanior_Manche", 1), ("Ingredient_Bar_Copper", 4), ("Ingredient_Lightning_Essence", 6)], 14),
    "Weapon_Staff_Cobalt": ([("Eldanior_Manche", 1), ("Ingredient_Bar_Cobalt", 6), ("Ingredient_Crystal_Cyan", 2)], 15),
    "Weapon_Staff_Crystal_Fire_Trork": ([("Eldanior_Manche", 1), ("Ingredient_Crystal_Red", 3), ("Ingredient_Fire_Essence", 8)], 18),
    "Weapon_Staff_Frost": ([("Eldanior_Manche", 1), ("Ingredient_Crystal_Cyan", 3), ("Ingredient_Ice_Essence", 12), ("Ingredient_Bar_Silver", 2)], 20),
    "Weapon_Staff_Thorium": ([("Eldanior_Manche", 1), ("Ingredient_Bar_Thorium", 6), ("Ingredient_Crystal_Green", 2)], 23),
    "Weapon_Staff_Voidcrystal": ([("Eldanior_Manche", 1), ("Ingredient_Crystal_Void", 4), ("Ingredient_Void_Essence", 8)], 26),
    "Weapon_Staff_Mithril": ([("Eldanior_Manche", 1), ("Ingredient_Bar_Mithril", 6), ("Ingredient_Crystal_White", 2)], 30),
    "Weapon_Staff_Doomed": ([("Eldanior_Manche", 1), ("Ingredient_Void_Essence", 12), ("Ingredient_Bone_Fragment", 8), ("Ingredient_Bar_Thorium", 3)], 33),
    "Weapon_Staff_Adamantite": ([("Eldanior_Manche", 1), ("Ingredient_Bar_Adamantite", 6), ("Ingredient_Crystal_Red", 2), ("Ingredient_Fire_Essence", 6)], 38),
    "Weapon_Staff_Onyxium": ([("Eldanior_Manche", 1), ("Ingredient_Bar_Onyxium", 6), ("Ingredient_Crystal_Void", 3), ("Ingredient_Voidheart", 1)], 45),
    "Weapon_Wand_Wood": ([("Ingredient_Stick", 2), ("Ingredient_Fibre", 1)], 1),
    "Weapon_Wand_Wood_Rotten": ([("Ingredient_Stick", 2), ("Ingredient_Tree_Bark", 2), ("Ingredient_Void_Essence", 1)], 4),
    "Weapon_Wand_Root": ([("Ingredient_Stick", 2), ("Ingredient_Tree_Bark", 3), ("Ingredient_Life_Essence", 3)], 6),
    "Weapon_Wand_Tribal": ([("Ingredient_Stick", 2), ("Ingredient_Bone_Fragment", 3), ("Ingredient_Fibre", 2)], 8),
    "Weapon_Wand_Stoneskin": ([("Ingredient_Stick", 2), ("#Rock", 8), ("Ingredient_Crystal_White", 1)], 10),
    "Weapon_Spellbook_Grimoire_Brown": ([("Ingredient_Leather_Light", 3), ("Ingredient_Fibre", 4), ("Ingredient_Life_Essence", 4)], 5),
    "Weapon_Spellbook_Fire": ([("Ingredient_Leather_Medium", 3), ("Ingredient_Fibre", 4), ("Ingredient_Fire_Essence", 10)], 14),
    "Weapon_Spellbook_Frost": ([("Ingredient_Leather_Medium", 3), ("Ingredient_Fibre", 4), ("Ingredient_Ice_Essence", 10)], 14),
    "Weapon_Spellbook_Grimoire_Purple": ([("Ingredient_Leather_Medium", 3), ("Ingredient_Crystal_Purple", 3), ("Ingredient_Void_Essence", 4)], 18),
    "Weapon_Spellbook_Demon": ([("Ingredient_Leather_Dark", 3), ("Ingredient_Void_Essence", 12), ("Ingredient_Voidheart", 1)], 30),
    "Weapon_Spellbook_Rekindle_Embers": ([("Ingredient_Leather_Heavy", 3), ("Ingredient_Fire_Essence", 20), ("Ingredient_Bar_Gold", 3)], 35),
}

# Niveaux imposes (le nom de l'objet ne porte pas son palier) : recettes arcaniques du jeu.
LEVEL_OVERRIDE = {k: v[1] for k, v in MAGIC_GEN.items()}
LEVEL_OVERRIDE.update({"Weapon_Staff_Crystal_Flame": 25, "Weapon_Staff_Crystal_Ice": 25, "Weapon_Deployable_Healing_Totem": 23,
                       "Weapon_Deployable_Slowness_Totem": 15, "Teleporter": 12, "Portal_Device": 25})


def potion_cat(out):
    if out.startswith("Eld_Potion"):
        return "Potions d'Eldanior"
    if "Empty" in out:
        return "Fioles"
    if "Regen" in out or "Signature" in out:
        return "Régénération"
    if "Health" in out:
        return "Potions de vie"
    if "Stamina" in out:
        return "Potions d'endurance"
    if "Mana" in out:
        return "Potions de mana"
    if "Morph" in out:
        return "Métamorphoses"
    return "Poisons et remèdes"


def plant_cat(out):
    for k, c in (("Flower", "Fleurs"), ("Grass", "Herbes"), ("Fern", "Herbes"), ("Leaves", "Feuillages"), ("Bush", "Buissons et ronces"),
                 ("Bramble", "Buissons et ronces"), ("Moss", "Mousses"), ("Cactus", "Cactus et roseaux"), ("Reeds", "Cactus et roseaux"),
                 ("Vine", "Lianes"), ("Liana", "Lianes"), ("Mushroom", "Champignons"), ("Roots", "Lianes")):
        if k in out:
            return c
    return "Décoration végétale"


# ------------------------------------------------------------------------------------- 2. blocs du jeu sans recette

EXCLUDE_DIRS = ("VFX", "_Debug", "Editor", "EditorTool", "Categories", "Puzzles", "Portal", "Lore", "WorldEvents", "Hunt",
                "Hypixel", "Electrum", "MISC", "Fluid", "Ore", "Trap", "Recipe", "Coops", "EggSpawner", "Events", "Rail",
                "Fish", "Food", "Ingredient", "Bench", "Container", "Gadget", "Glider", "Tool", "Utility", "Weapon", "Armor",
                "Rune", "Upgrade", "Memory")
EXCLUDE_PREFIX = ("Debug", "Editor", "Template", "Test_", "Prototype", "Spawn", "Hub_", "Dungeon_", "Goblin_Gobliterator",
                  "GoblinLab_", "Filter_", "Example", "Barrier", "Launchpad", "Rock_Bedrock", "Plant_Crop_", "Plant_Fruit_",
                  "Plant_Petals_", "Plant_Lavender_Stage", "Furniture_Dungeon_Chest", "Throwable_", "Deco_Treasure",
                  "Rock_Gem_", "Cocoon", "Deco_Scarak_Spit", "Goblin_Graffiti", "Arcade_Machine", "Leave_Instance",
                  "Greenscreen", "Dead_Fish", "Spider_Cocoon", "Deco_Moving_Box", "Plant_Test")
GLASS_COLORS = {"White": "blanche", "Red": "rouge", "Green": "verte", "Blue": "bleue", "Yellow": "jaune", "Purple": "violette"}

SHAPE_SUFFIXES = [  # (suffixe, quantite produite pour 1 bloc de base)
    ("_Roof_Hollow", 2), ("_Roof_Shallow", 2), ("_Roof_Steep", 2), ("_Roof_Flat", 2), ("_Roof_Flap", 2), ("_Roof_Vertical_Flap", 2),
    ("_Roof_Vertical", 2), ("_Roof", 2), ("_Stairs", 1), ("_ThreeQuarter", 1), ("_Quarter", 3), ("_Half", 2),
    ("_Pillar_Base", 1), ("_Pillar_Middle", 1), ("_Pillar_Top", 1), ("_Pipe_Large_Mouthpiece", 1), ("_Pipe_Large_Corner", 1),
    ("_Pipe_Large", 1), ("_Pipe_Chimney", 1), ("_Pipe_Corner", 2), ("_Pipe_Short", 2), ("_Pipe_Long", 1), ("_Pipe", 2),
    ("_Beam", 1), ("_Wall", 1), ("_Fence", 2), ("_Gutter", 2), ("_Bars_Platforms", 2), ("_Bars", 2), ("_Smooth", 1),
    ("_Ornate", 1), ("_Decorative", 1), ("_Cube", 1), ("_Corner", 1), ("_Platforms", 2), ("_Brick", 1), ("_Processed", 1),
    ("_Cobble", 1), ("_Cracked_Incandescent", 1), ("_Cracked", 1), ("_Mossy", 1)]
NATURAL_SUFFIX = ("_Stalactite_Small", "_Stalactite_Large", "_Stalactites_Small", "_Stalactites_Large", "_Icicles")

METAL_BARS = {"Goblin_Iron": "Ingredient_Bar_Iron", "Orbis_Iron": "Ingredient_Bar_Iron", "Orbis_Copper": "Ingredient_Bar_Copper",
              "Iron": "Ingredient_Bar_Iron", "Copper": "Ingredient_Bar_Copper", "Bronze": "Ingredient_Bar_Bronze",
              "Gold": "Ingredient_Bar_Gold", "Zinc": "Ingredient_Bar_Silver"}
PETAL = {"Red": "Plant_Petals_Red", "Red2": "Plant_Petals_Red", "Blue": "Plant_Petals_Blue", "Yellow": "Plant_Petals_Yellow",
         "Orange": "Plant_Petals_Orange", "Green": "Plant_Petals_Green", "DarkGreen": "Plant_Petals_Green", "Lime": "Plant_Petals_Green",
         "Purple": "Plant_Petals_Purple", "Pink": "Plant_Petals_Pink", "White": "Plant_Petals_White", "Black": "Plant_Petals_Black",
         "Cyan": "Plant_Petals_Cyan", "Grey": "Plant_Petals_White", "Scarlet": "Plant_Petals_Red", "GreyLight": "Plant_Petals_White", "GreyDark": "Plant_Petals_Black",
         "Violet": "Plant_Petals_Purple", "Azure": "Plant_Petals_Azure", "Teal": "Plant_Petals_Cyan", "Brown": "Plant_Petals_Black",
         "Beige": "Plant_Petals_White", "Gold": "Plant_Petals_Yellow"}
CRYSTAL = {"Blue": "Ingredient_Crystal_Blue", "Teal": "Ingredient_Crystal_Cyan", "Dark": "Ingredient_Crystal_Purple",
           "": "Ingredient_Crystal_White", "Iridescent": "Ingredient_Crystal_Pink"}


def color_token(iid):
    for tok in reversed(iid.split("_")):
        if tok in PETAL:
            return tok
    return None


def petal_for(iid):
    c = color_token(iid)
    if c:
        return PETAL[c]
    keys = sorted(set(PETAL.values()))
    return keys[int(hashlib.md5(iid.encode()).hexdigest(), 16) % len(keys)]


def strip_shape(iid):
    for suf, q in SHAPE_SUFFIXES:
        if iid.endswith(suf) and len(iid) > len(suf):
            return iid[: -len(suf)], q, suf
    return None, 0, None


def base_input(base):
    """Ingredient pour une base (objet existant, sinon type de ressource du jeu)."""
    if exists(base):
        return base
    if base in RESOURCE_TYPES:
        return "#" + base
    return None


def shape_cat(suf, family):
    if suf is None:
        return None
    if "Roof" in suf:
        return "Toits creux" if suf == "_Roof_Hollow" else ("Toits pentus" if suf in ("_Roof_Steep", "_Roof_Shallow")
                                                            else "Toits plats" if suf in ("_Roof_Flat",) else "Toits")
    if "Pipe" in suf or suf == "_Gutter":
        return "Tuyaux"
    if suf in ("_Stairs",):
        return "Escaliers"
    if suf in ("_Half", "_Quarter", "_ThreeQuarter"):
        return "Dalles"
    if "Pillar" in suf:
        return "Piliers"
    if suf == "_Beam":
        return "Poutres"
    if suf in ("_Wall", "_Fence"):
        return "Murets"
    if suf in ("_Smooth",):
        return "Lisse"
    if suf in ("_Ornate",):
        return "Ornementé"
    if suf in ("_Decorative",):
        return "Décoratif"
    return "Briques"


def furniture_inputs(iid):
    """Recette inventee d'un meuble/decor sans recette, selon son type (mot de l'identifiant) et son style."""
    T = [("Bed", [("#Wood_Planks", 4), ("Ingredient_Bolt_Wool", 2)]), ("Couch", [("#Wood_Planks", 4), ("Ingredient_Bolt_Cotton", 2)]),
         ("Chair", [("#Wood_Planks", 2)]), ("Stool", [("#Wood_Planks", 2)]), ("Bench", [("#Wood_Planks", 3)]),
         ("Table", [("#Wood_Planks", 4)]), ("Wardrobe", [("#Wood_Planks", 8)]), ("Bookshelf", [("#Wood_Planks", 6), ("Ingredient_Fabric_Scrap_Linen", 2)]),
         ("Shelf", [("#Wood_Planks", 3)]), ("Chest_Large", [("#Wood_Planks", 12), ("Ingredient_Bar_Iron", 2)]),
         ("Chest", [("#Wood_Planks", 8), ("Ingredient_Bar_Iron", 1)]), ("Coffer", [("#Wood_Planks", 4), ("Ingredient_Bar_Iron", 1)]),
         ("Crate", [("#Wood_Planks", 6)]), ("Barrel", [("#Wood_Planks", 6), ("Ingredient_Bar_Iron", 1)]),
         ("Counter", [("#Wood_Planks", 6)]), ("Coffin", [("#Wood_Planks", 8)]), ("Door", [("#Wood_Planks", 6)]),
         ("Window", [("#Wood_Planks", 2), ("#Sands", 2)]), ("Trapdoor", [("#Wood_Planks", 3)]), ("Ladder", [("Ingredient_Stick", 4)]),
         ("Platform", [("#Wood_Planks", 3)]), ("Sign", [("#Wood_Planks", 2), ("Ingredient_Stick", 1)]),
         ("Statue", [("#Rock", 12)]), ("Tombstone", [("#Rock", 6)]), ("Pot", [("#Clays", 4)]), ("Planter", [("#Wood_Planks", 2), ("#Soils", 2)]),
         ("Painting", [("#Wood_Planks", 2), ("Ingredient_Fabric_Scrap_Linen", 2)]), ("Banner", [("Ingredient_Bolt_Linen", 2), ("Ingredient_Stick", 2)]),
         ("Flag", [("Ingredient_Bolt_Linen", 1), ("Ingredient_Stick", 2)]), ("Carpet", [("Ingredient_Bolt_Wool", 3)]),
         ("Lantern", [("Ingredient_Bar_Iron", 1), ("Ingredient_Charcoal", 2)]), ("Lamp", [("Ingredient_Bar_Iron", 1), ("Ingredient_Charcoal", 2)]),
         ("Brazier", [("Ingredient_Bar_Iron", 2), ("Ingredient_Charcoal", 3)]), ("Torch", [("Ingredient_Stick", 1), ("Ingredient_Charcoal", 1)]),
         ("Candle", [("Ingredient_Tree_Sap", 1), ("Ingredient_Fibre", 1)]), ("Sign_", [("#Wood_Planks", 2)]),
         ("Bone", [("Ingredient_Bone_Fragment", 4)]), ("Skull", [("Ingredient_Bone_Fragment", 3)]), ("Spine", [("Ingredient_Bone_Fragment", 4)]),
         ("Ribs", [("Ingredient_Bone_Fragment", 4)]), ("Spike", [("Ingredient_Bone_Fragment", 2)]),
         ("Trash", [("Ingredient_Fibre", 2)]), ("Box", [("#Wood_Planks", 4)])]
    ins = None
    for k, v in T:
        if k in iid:
            ins = list(v)
            break
    if ins is None:
        ins = [("#Wood_Planks", 4)]
    stone_style = any(s in iid for s in ("Temple_", "Ancient", "Human_Ruins", "Frozen_Castle", "Scarak"))
    if stone_style:
        ins = [("#Rock", q) if i == "#Wood_Planks" else (i, q) for i, q in ins]
    if "Royal_Magic" in iid:
        ins.append(("Ingredient_Crystal_Purple", 1))
    if "Cybercity" in iid:
        ins.append(("Ingredient_Bar_Iron", 1))
    if "Goblin" in iid:
        ins.append(("Ingredient_Bar_Iron", 1))
    return ins


def furniture_cat(iid):
    for k, c in (("Bed", ("Meubles", "Lits")), ("Couch", ("Meubles", "Sièges")), ("Chair", ("Meubles", "Sièges")), ("Stool", ("Meubles", "Sièges")),
                 ("Bench", ("Meubles", "Sièges")), ("Table", ("Meubles", "Tables")), ("Wardrobe", ("Meubles", "Rangement")),
                 ("Bookshelf", ("Meubles", "Étagères et bibliothèques")), ("Shelf", ("Meubles", "Étagères et bibliothèques")),
                 ("Chest", ("Meubles", "Coffres")), ("Coffer", ("Meubles", "Coffres")), ("Crate", ("Meubles", "Rangement")),
                 ("Barrel", ("Meubles", "Rangement")), ("Counter", ("Meubles", "Rangement")),
                 ("Trapdoor", ("Portes et fenêtres", "Trappes et échelles")), ("Door", ("Portes et fenêtres", "Portes")),
                 ("Window", ("Portes et fenêtres", "Fenêtres")), ("Ladder", ("Portes et fenêtres", "Trappes et échelles")),
                 ("Platform", ("Portes et fenêtres", "Plates-formes")), ("Sign", ("Portes et fenêtres", "Panneaux")),
                 ("Lantern", ("Lumières", "Lanternes et lampes")), ("Lamp", ("Lumières", "Lanternes et lampes")),
                 ("Candle", ("Lumières", "Lanternes et lampes")), ("Brazier", ("Lumières", "Torches et braseros")),
                 ("Torch", ("Lumières", "Torches et braseros")), ("Statue", ("Décoration", "Statues")), ("Tombstone", ("Décoration", "Statues")),
                 ("Coffin", ("Décoration", "Statues")), ("Pot", ("Décoration", "Pots et poteries")), ("Planter", ("Décoration", "Pots et poteries")),
                 ("Painting", ("Décoration", "Tableaux et bannières")), ("Banner", ("Décoration", "Tableaux et bannières")),
                 ("Flag", ("Décoration", "Tableaux et bannières")), ("Carpet", ("Décoration", "Textiles")),
                 ("Bone", ("Décoration", "Os et trophées")), ("Skull", ("Décoration", "Os et trophées")), ("Trophy", ("Décoration", "Os et trophées"))):
        if k in iid:
            return c
    return ("Décoration", "Divers")


def generate_block(iid):
    """Recette inventee d'un bloc sans recette : (atelier, onglet, categorie, entrees, quantite) ou None (ecarte)."""
    d = ITEMS[iid]["dir"]
    top = d.split(os.sep)[0]
    if iid.startswith("Glass_Test_"):
        col = iid[len("Glass_Test_"):]
        if col in GLASS_COLORS:
            return ("EBENISTERIE", "Portes et fenêtres", "Vitres", [("#Sands", 2), (PETAL.get(col, "Plant_Petals_White"), 1)], 4)
        return None
    if iid.startswith("Plant_Crop_Mushroom_") and "Boomshroom" not in iid:
        return ("JARDIN", "Végétaux", "Champignons", [("#Mushrooms", 3)], 1)
    if iid == "Soil_Seaweed_Block":
        return ("PECHERIE", "Fonds marins", "Algues", [("Ingredient_Fibre", 4)], 1)
    m = re.match(r"Soil_Clay_([A-Za-z]+)$", iid)
    if m and m.group(1) in PETAL:
        return ("MACONNERIE", "Pierre brute", "Argile et plâtre", [("#Clays", 2), (PETAL[m.group(1)], 1)], 2)
    if top in EXCLUDE_DIRS or iid.startswith(EXCLUDE_PREFIX):
        return None
    if iid.startswith("Build_Lightsource_"):
        return ("EBENISTERIE", "Lumières", "Lumières colorées", [("Ingredient_Motes_Light", 1), (petal_for(iid), 1), ("#Rock", 1)], 2)
    # --- metal
    if iid.startswith("Metal_"):
        rest = iid[len("Metal_"):]
        for mat in sorted(METAL_BARS, key=len, reverse=True):
            if rest == mat or rest.startswith(mat + "_"):
                shape = rest[len(mat):]
                bar = METAL_BARS[mat]
                if shape == "":
                    return ("FERRONNERIE", "Métal", "Blocs de métal", [(bar, 2)], 4)
                _, q, suf = strip_shape(iid)
                cat = "Formes"
                if suf and "Roof" in suf:
                    cat = "Toits"
                elif suf and ("Pipe" in suf or suf == "_Gutter"):
                    cat = "Tuyaux"
                elif suf in ("_Fence", "_Bars", "_Bars_Platforms", "_Platforms"):
                    cat = "Grilles et chaînes"
                elif suf in ("_Smooth", "_Ornate", "_Decorative", "_Cube"):
                    cat = "Blocs de métal"
                return ("FERRONNERIE", "Métal", cat, [(bar, 1)], max(2, q * 2))
        return None
    # --- beton
    if iid.startswith("Build_"):
        _, q, suf = strip_shape(iid)
        cat = "Béton : toits" if suf and "Roof" in suf else ("Béton" if suf in (None, "_Cube") else "Béton : formes")
        return ("MACONNERIE", "Béton", cat, [("#Rock", 2), ("#Sands", 1), (petal_for(iid), 1)], 4 if suf in (None, "_Cube") else max(2, q * 2))
    # --- toiles
    if iid.startswith("Cloth_"):
        if "Leather" in iid:
            return ("COUTURE", "Toiles", "Toiles de cuir", [("Ingredient_Leather_Light", 1), ("Ingredient_Stick", 1)], 2)
        if "Hide" in iid:
            return ("COUTURE", "Toiles", "Toiles de cuir", [("Ingredient_Hide_Light", 1), ("Ingredient_Stick", 1)], 2)
        return ("COUTURE", "Toiles", "Toiles colorées", [("Ingredient_Bolt_Cotton", 1), (petal_for(iid), 1)], 2)
    # --- bois brut
    if iid.startswith("Wood_"):
        if "Bamboo" in iid:
            return ("CHARPENTE", "Bois brut", "Bambou", [("#Wood_Bamboo_Trunk", 1)], 2)
        if iid == "Wood_Torch_Wall":
            return ("EBENISTERIE", "Lumières", "Torches et braseros", [("Ingredient_Stick", 1), ("Ingredient_Charcoal", 1)], 4)
        if iid == "Wood_Stripped_Deco":
            return ("CHARPENTE", "Bois brut", "Troncs", [("#Wood_Trunk", 1)], 1)
        m = re.match(r"Wood_(.+?)_(Trunk_Full|Trunk|Branch_Short|Branch_Long|Branch_Corner|Roots)$", iid)
        if m:
            tree, part = m.group(1), m.group(2)
            if part == "Trunk":
                return None                                                   # tronc : se recolte
            trunk = f"Wood_{tree}_Trunk"
            src = trunk if exists(trunk) else ("#" + trunk if trunk in RESOURCE_TYPES else "#Wood_Trunk")
            cat = "Troncs" if "Trunk" in part else ("Racines" if part == "Roots" else "Branches")
            return ("CHARPENTE", "Bois brut", cat, [(src, 1)], 2 if part == "Branch_Short" else 1)
        if iid.endswith("_Roof_Hollow"):
            base = iid[: -len("_Roof_Hollow")]
            src = base_input(base) or "#Wood_Planks"
            return ("CHARPENTE", "Charpente", "Toits", [(src, 1)], 2)
        return None
    # --- plantes
    if iid.startswith("Plant_"):
        if any(k in iid for k in ("Coral", "Seaweed", "Barnacles")):
            if "Seaweed" in iid:
                return ("PECHERIE", "Fonds marins", "Algues", [("Ingredient_Fibre", 2)], 1)
            if "Barnacles" in iid:
                return ("PECHERIE", "Fonds marins", "Coraux", [("Ingredient_Fishbone", 1)], 2)
            return ("PECHERIE", "Fonds marins", "Coraux", [("Ingredient_Fishbone", 2), (petal_for(iid), 1)], 1)
        cat = plant_cat(iid)
        if "Leaves" in iid:
            tree = iid[len("Plant_Leaves_"):].split("_")[0]
            sap = f"Plant_Sapling_{tree}"
            return ("JARDIN", "Végétaux", "Feuillages", [(sap, 1)] if exists(sap) else [("Ingredient_Fibre", 2)], 4)
        if cat == "Fleurs":
            return ("JARDIN", "Végétaux", cat, [("Ingredient_Fibre", 1), (petal_for(iid), 1)], 1)
        if cat == "Mousses":
            return ("JARDIN", "Végétaux", cat, [("#Moss", 1)], 2) if "Moss" in RESOURCE_TYPES else None
        if cat == "Champignons":
            return ("JARDIN", "Végétaux", cat, [("#Mushrooms", 2)], 1)
        if cat == "Buissons et ronces":
            return ("JARDIN", "Végétaux", cat, [("Ingredient_Fibre", 2), ("Ingredient_Stick", 1)], 1)
        if cat == "Cactus et roseaux":
            return ("JARDIN", "Végétaux", cat, [("Ingredient_Fibre", 2), ("#Sands", 1)] if "Cactus" in iid else [("Ingredient_Fibre", 2)], 1)
        return ("JARDIN", "Végétaux", cat, [("Ingredient_Fibre", 2)], 1)
    # --- os, decor, meubles
    if iid.startswith("Deco_Bone") or top == "Bone":
        return ("EBENISTERIE", "Décoration", "Os et trophées", [("Ingredient_Bone_Fragment", 4)], 1)
    if iid.startswith(("Furniture_", "Deco_", "Goblin_Painting", "Lobby_")) or top in ("Furniture", "Deco"):
        tab, cat = furniture_cat(iid)
        return ("EBENISTERIE", tab, cat, furniture_inputs(iid), 1)
    # --- pierre et sol
    if iid.startswith(("Rock_", "Soil_", "Rubble_")):
        if iid.startswith("Rubble_"):
            mat = iid[len("Rubble_"):].replace("_Medium", "").replace("_Small", "").replace("_Large", "")
            src = base_input("Rock_" + mat) or "#Rock"
            return ("MACONNERIE", "Pierre brute", "Éboulis", [(src, 1)], 3)
        for suf in NATURAL_SUFFIX:
            if iid.endswith(suf):
                base = iid[: -len(suf)]
                src = base_input(base) or "#Rock"
                cat = "Neige et glace" if "Ice" in iid else "Stalactites"
                return ("MACONNERIE", "Pierre brute", cat, [(src, 2)], 1)
        if iid.startswith("Rock_Runic") or iid.startswith("Rock_Iridescent"):
            key = "Iridescent" if "Iridescent" in iid else next((k for k in ("Blue", "Teal", "Dark") if f"Runic_{k}" in iid), "")
            base, q, suf = strip_shape(iid)
            if base and exists(base) and base != iid and generate_block_cached(base) is not None:
                return ("MACONNERIE", "Pierre brute", "Pierres runiques", [(base, 1)], q)
            return ("MACONNERIE", "Pierre brute", "Pierres runiques", [("#Rock_Stone", 2), (CRYSTAL[key], 1)], 2)
        if iid.endswith("_Mossy") or "_Mossy" in iid:
            base = iid.replace("_Mossy", "")
            src = base_input(base) or "#Rock"
            return ("MACONNERIE", "Pierre brute", "Moussus", [(src, 1), ("#Moss", 1)], 1)
        if iid.startswith("Soil_Clay_Smooth") or iid.startswith("Soil_Clay_Raw") or iid.startswith("Soil_Clay_Cobble"):
            base, q, suf = strip_shape(iid)
            src = base_input(base) if base else None
            if src:
                return ("MACONNERIE", "Pierre brute", "Argile et plâtre", [(src, 1)], q)
            return None
        if iid.startswith("Soil_Snow") or iid.startswith("Rock_Ice"):
            base, q, suf = strip_shape(iid)
            src = base_input(base) if base else None
            return ("MACONNERIE", "Pierre brute", "Neige et glace", [(src, 1)], q) if src else None
        base, q, suf = strip_shape(iid)
        if base is None:
            return None                                                       # roche brute : se mine
        src = base_input(base)
        if src is None:
            return None
        if suf == "_Cobble" or suf == "_Cobble_Corner" or suf in ("_Cracked", "_Cracked_Incandescent", "_Corner"):
            return ("MACONNERIE", "Pierre brute", "Pavés", [(src, 1)], 1)
        cat = shape_cat(suf, "stone")
        tab = "Formes" if cat in ("Escaliers", "Dalles", "Toits", "Toits pentus", "Toits plats", "Toits creux", "Poutres", "Tuyaux") else "Taille"
        return ("MACONNERIE", tab, cat, [(src, 1)], q)
    return None


_GEN_CACHE = {}


def generate_block_cached(iid):
    if iid not in _GEN_CACHE:
        _GEN_CACHE[iid] = None
        _GEN_CACHE[iid] = generate_block(iid)
    return _GEN_CACHE[iid]


# -------------------------------------------------------------- 3. objets intermediaires (chaines des captures) et pilules

NEW_ITEMS = {
    # id: (nom, description, objet modele (modele 3D/texture repris), teinte (r, g, b, force), qualite)
    "Eldanior_Manche": ("Manche en bois", "Manche taillé à la scierie : sert aux armes et aux outils de la forge.",
                        "Ingredient_Stick", (92, 58, 30, 0.45), "Common"),
    "Eldanior_Baton_Arc": ("Bâton d'arc", "Bois souple et poli, prêt à être bandé.", "Ingredient_Stick", (196, 150, 92, 0.4), "Common"),
    "Eldanior_Corde_Arc": ("Corde d'arc", "Fibres tressées et cirées : la corde des arcs et arbalètes.", "Ingredient_Fibre",
                           (226, 214, 170, 0.5), "Common"),
    "Eldanior_Bobine_Fil": ("Bobine de fil", "Fil filé au métier à tisser : sert à coudre les tenues de tissu.", "Ingredient_Bolt_Linen",
                            (236, 228, 205, 0.35), "Common"),
}

PILLS = [  # (suffixe, nom, effet, description, ingredients, qualite, teinte)
    ("Vitalite", "Pilule de Vitalité", "Potion_Health_Regen", "Avaler : régénère la vie pendant quelques secondes.",
     [("Plant_Fruit_Berries_Red", 4), ("Ingredient_Life_Essence", 1), ("Ingredient_Flour", 1)], "Common", (220, 60, 60)),
    ("Celerite", "Pilule de Célérité", "Eld_Effet_Celerite", "Avaler : vous rend plus rapide pendant un moment.",
     [("Plant_Petals_Yellow", 3), ("Ingredient_Lightning_Essence", 1), ("Ingredient_Flour", 1)], "Uncommon", (240, 210, 70)),
    ("Peau_Pierre", "Pilule de Peau de Pierre", "Eld_Effet_Peau_Pierre", "Avaler : votre peau durcit et encaisse mieux les coups.",
     [("#Rock", 2), ("Ingredient_Life_Essence", 1), ("Ingredient_Flour", 1)], "Rare", (150, 150, 140)),
    ("Rage", "Pilule de Rage", "Eld_Effet_Rage", "Avaler : vos coups frappent plus fort pendant un moment.",
     [("Ingredient_Fire_Essence", 1), ("Plant_Petals_Blood", 2), ("Ingredient_Flour", 1)], "Rare", (200, 40, 30)),
    ("Precision", "Pilule de Précision", "Eld_Effet_Precision", "Avaler : vos coups critiques sont plus fréquents.",
     [("Plant_Petals_Azure", 2), ("Ingredient_Ice_Essence", 1), ("Ingredient_Flour", 1)], "Rare", (90, 170, 240)),
    ("Sagesse", "Pilule de Sagesse", "Eld_Effet_Sagesse", "Avaler : l'esprit s'éclaircit, la magie coule mieux.",
     [("Plant_Petals_Purple", 2), ("Ingredient_Void_Essence", 1), ("Ingredient_Flour", 1)], "Epic", (150, 90, 220)),
    ("Fortune", "Pilule de Fortune", "Eld_Effet_Fortune", "Avaler : la chance vous sourit pendant un moment.",
     [("Plant_Petals_Green", 3), ("Ingredient_Motes_Light", 1), ("Ingredient_Flour", 1)], "Epic", (90, 200, 110)),
    ("Force_Vitale", "Pilule de Force vitale", "Eld_Effet_Force_Vitale", "Avaler : une force vitale intense vous envahit.",
     [("Ingredient_Life_Essence_Concentrated", 1), ("Plant_Petals_White", 2), ("Ingredient_Flour", 1)], "Legendary", (245, 235, 200)),
]
PILL_LEVEL = {"Common": 3, "Uncommon": 8, "Rare": 15, "Epic": 23, "Unique": 27, "Legendary": 30}


def make_new_items(write):
    """Objets crees : intermediaires et pilules (json, icone teintee). Rien n'est ecrit si write est faux."""
    lang = []
    for iid, (name, desc, model_of, tint, quality) in NEW_ITEMS.items():
        src = ITEMS[model_of]["j"]
        j = {"TranslationProperties": {"Name": name, "Description": desc}, "Quality": quality,
             "Icon": f"Icons/ItemsGenerated/{iid}.png", "Categories": ["Items.Ingredients"], "MaxStack": 100,
             "Model": inherited(model_of, "Model"), "Texture": inherited(model_of, "Texture")}
        if src.get("IconProperties"):
            j["IconProperties"] = src["IconProperties"]
        if write:
            write_json(os.path.join(RES, "Server", "Item", "Items", "Ingredient", "Ateliers", iid + ".json"), j)
            tint_icon(model_of, iid, tint)
        ITEMS[iid] = {"j": j, "dir": "Ingredient", "mod": True}
    ess = ITEMS["Ingredient_Life_Essence"]["j"]
    for suf, name, effect, desc, ins, quality, rgb in PILLS:
        iid = "Eldanior_Pilule_" + suf
        j = {"Parent": "Potion_Template", "TranslationProperties": {"Name": name, "Description": desc}, "Quality": quality,
             "ItemLevel": 50, "Categories": ["Eldanior_System.Consommables"], "Icon": f"Icons/ItemsGenerated/{iid}.png",
             "IconProperties": ess.get("IconProperties", {"Scale": 1.0}), "MaxStack": 25,
             "Interactions": {"Secondary": "Root_Secondary_Consume_Potion"},
             "InteractionVars": {
                 "RemoveEffect": {"Interactions": [{"Type": "Simple"}]},
                 "Effect": {"Interactions": [{"Type": "ApplyEffect", "EffectId": effect}]},
                 "ConsumeSFX": {"Interactions": [{"Parent": "Consume_SFX", "Effects": {"LocalSoundEventId": "SFX_Health_Potion_Low_Drink"}}]},
                 "ConsumedSFX": {"Interactions": [{"Parent": "Consumed_SFX", "Effects": {"LocalSoundEventId": "SFX_Potion_Drink_Success"}}]}},
             "BlockType": {"CustomModel": inherited("Ingredient_Life_Essence", "Model"),
                           "CustomModelTexture": [{"Texture": f"Items/Consommables/Pilules/{iid}.png", "Weight": 1}],
                           "BlockParticleSetId": "GlassSmall", "ParticleColor": "#%02x%02x%02x" % rgb}}
        if write:
            write_json(os.path.join(RES, "Server", "Item", "Items", "Potion", "Pilules", iid + ".json"), j)
            tint_icon("Ingredient_Life_Essence", iid, rgb + (0.75,))
            tint_texture(inherited("Ingredient_Life_Essence", "Texture"),
                         os.path.join(RES, "Common", "Items", "Consommables", "Pilules", iid + ".png"), rgb + (0.75,))
        ITEMS[iid] = {"j": j, "dir": "Potion", "mod": True}
    return lang


def write_json(path, j):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(j, f, ensure_ascii=False, indent=2)
        f.write("\n")


def tinted(px, tint):
    r, g, b, k = tint
    out = []
    for row in px:
        nr = []
        for p in row:
            lum = (p[0] * 0.3 + p[1] * 0.59 + p[2] * 0.11) / 255.0
            nr.append([p[0] * (1 - k) + r * lum * 1.35 * k, p[1] * (1 - k) + g * lum * 1.35 * k, p[2] * (1 - k) + b * lum * 1.35 * k, p[3]])
        out.append(nr)
    return out


def tint_icon(src_id, iid, tint):
    icon = inherited(src_id, "Icon")
    src = os.path.join(VANILLA, "Common", icon)
    w, h, px = png.read(src)
    dst = os.path.join(RES, "Common", "Icons", "ItemsGenerated", iid + ".png")
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    png.write(dst, w, h, tinted(px, tint))


def tint_texture(tex, dst, tint):
    w, h, px = png.read(os.path.join(VANILLA, "Common", tex))
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    png.write(dst, w, h, tinted(px, tint))


def chain_overrides(atelier, out, inputs):
    """Recettes finales des ateliers qui utilisent les intermediaires (captures) : entrees modifiees."""
    ins = list(inputs)
    def swap(old_ids, new, q):
        nonlocal ins
        kept = [(i, n) for i, n in ins if i not in old_ids]
        ins = kept + [(new, q)]
    if atelier == "FORGE" and out.startswith("Weapon_") and not out.startswith(("Weapon_Shield", "Weapon_Arrow")):
        if any(k in out for k in ("Shortbow", "Crossbow", "Longbow", "_Bow")):
            swap({"Ingredient_Stick", "Ingredient_Fibre", "#Wood_Planks", "#Wood_All", "#Wood_Trunk"}, "Eldanior_Baton_Arc", 1)
            ins.append(("Eldanior_Corde_Arc", 1))
        else:
            swap({"Ingredient_Stick", "Ingredient_Leather_Light"}, "Eldanior_Manche", 1)
    elif atelier == "FORGE" and out.startswith("Tool_"):
        swap({"Ingredient_Stick"}, "Eldanior_Manche", 1)
    elif atelier == "COUTURE" and out.startswith("Armor_Cloth_"):
        ins.append(("Eldanior_Bobine_Fil", 1))
    elif atelier == "SELLERIE" and out.startswith("Armor_Leather_"):
        ins.append(("Ingredient_Strap_Leather", 1))
    return ins


EXTRA = [  # recettes d'intermediaires : (atelier, onglet, categorie, sortie, quantite, entrees, secondes)
    ("SCIERIE", "Scierie", "Intermédiaires", "Eldanior_Manche", 4, [("#Wood_Trunk", 1)], 4),
    ("SCIERIE", "Scierie", "Intermédiaires", "Eldanior_Baton_Arc", 2, [("#Wood_Trunk", 1)], 4),
    ("SCIERIE", "Scierie", "Intermédiaires", "Ingredient_Stick", 8, [("#Wood_Trunk", 1)], 3),
    ("FONDERIE", "Fonte", "Charbon", "Ingredient_Charcoal", 2, [("#Wood_Trunk", 1)], 8),
    ("TANNERIE", "Tannage", "Lanières et cordes", "Ingredient_Strap_Leather", 2, [("Ingredient_Leather_Light", 1)], 6),
    ("TANNERIE", "Tannage", "Lanières et cordes", "Eldanior_Corde_Arc", 1, [("Ingredient_Fibre", 3)], 6),
    ("TISSAGE", "Tissage", "Fils", "Eldanior_Bobine_Fil", 2, [("Ingredient_Fibre", 2)], 4),
] + [("TISSAGE", "Tissage", "Chutes", f"Ingredient_Fabric_Scrap_{m}", 4, [(f"Ingredient_Bolt_{m}", 1)], 4)
     for m in ("Linen", "Cotton", "Wool", "Silk", "Cindercloth", "Shadoweave", "Stormsilk", "Prismaloom")] + [
    ("PECHERIE", "Poissons", "Pêche", "Ingredient_Fishbone", 2, [("#Fish", 1)], 4),
] + [("ALCHIMIE", "Pilules", "Pilules", "Eldanior_Pilule_" + p[0], 2, p[4], 12) for p in PILLS] + [
    # consommables de cultivation (2026-12-20, scripts/consommables/elixirs_catalogue.py)
    (r[0], r[1], r[2], e["id"], r[3], r[4], r[5]) for e in __import__("elixirs_catalogue").ELIXIRS if (r := e["recette"])]

POTION_GEN = {  # potions du jeu sans recette : (fiole, ingredients)
    "Health": [("Plant_Fruit_Berries_Red", 6), ("Plant_Petals_Blood", 3)],
    "Mana": [("Plant_Petals_Azure", 3), ("Ingredient_Crystal_Blue", 1)],
    "Stamina": [("Plant_Petals_Yellow", 3), ("Plant_Fruit_Berries_Red", 2)],
    "Poison": [("Ingredient_Sac_Venom", 1), ("Plant_Petals_Black", 2)],
    "Purify": [("Ingredient_Salt", 2), ("Plant_Petals_White", 2)],
    "Antidote": [("Ingredient_Salt", 1), ("Plant_Petals_Green", 2)],
}


def potion_recipe(iid):
    if not iid.startswith("Potion_") or "Template" in iid or "Empty" in iid or "Morph" in iid or "Signature" in iid:
        return None
    fam = next((k for k in POTION_GEN if k in iid), None)
    if fam is None:
        return None
    size = "Potion_Empty_Small" if any(s in iid for s in ("Small", "Lesser", "Minor")) else (
        "Potion_Empty_Large" if any(s in iid for s in ("Large", "Greater")) else "Potion_Empty")
    mult = 1 if size == "Potion_Empty_Small" else (2 if size == "Potion_Empty" else 3)
    ins = [(size, 1)] + [(i, q * mult) for i, q in POTION_GEN[fam]]
    if "Regen" in iid:
        ins.append(("Ingredient_Life_Essence", mult))
    return ins


# -------------------------------------------------------------------------------------------------------- assemblage

def build():
    make_new_items(write="--report" not in sys.argv)
    entries = collections.OrderedDict()                 # (atelier, onglet, cat) -> {out: entry}
    for a, tabs in LAYOUT.items():
        for t, _, _, cats in tabs:
            for c in cats:
                entries[(a, t, c)] = collections.OrderedDict()
    placed = set()
    unassigned_game = collections.Counter()

    def add(a, t, c, out, qty, inputs, seconds):
        key = (a, t, c)
        if key not in entries:
            raise SystemExit(f"categorie inconnue {key} pour {out}")
        inputs = chain_overrides(a, out, inputs)
        for i, _ in inputs:
            if i.startswith("#"):
                if i[1:] not in RESOURCE_TYPES:
                    return
            elif not exists(i):
                return
        if out in entries[key] or not exists(out) or out in BLOCKED:
            return
        if out.startswith(("Eldanior_", "VFX_", "Elda_")) and out not in NEW_ITEMS and not out.startswith(("Eldanior_Pilule_", "Eldanior_Elixir_")):
            return                                                          # blocs et objets propres au mod : pas chez les artisans
        lvl = LEVEL_OVERRIDE.get(out) or (divine_level(out) if a == "FORGE_DIVINE" else level_of(out, inputs))
        if out.startswith("PortalKey_"):
            lvl = max(lvl, 20)
        kind = kind_of(a, out)
        if out.startswith("Eldanior_Pilule_"):
            lvl = PILL_LEVEL[ITEMS[out]["j"]["Quality"]]
        sec = seconds if (seconds and seconds > 0) else DEFAULT_SECONDS.get(a, 2)
        if a not in TIMED:
            # 2026-12-06 (utilisateur : « trop rapide, plus de barre de progression ») : les ateliers d'equipement et de
            # construction ont aussi une duree, plus courte ; equipement 4 s + 0,15 s par niveau (15 s au plus)
            vanilla = seconds if (seconds and seconds > 0) else 0
            if out.startswith(("Armor_", "Weapon_", "Tool_", "Artefact_")):
                sec = min(15.0, max(vanilla, 4 + lvl * 0.15))
            else:
                sec = min(6.0, max(vanilla, 1.5))
        entries[key][out] = {"id": f"{a}:{out}", "out": out, "q": max(1, int(qty)), "in": [[i, int(n)] for i, n in inputs],
                             "l": lvl, "x": xp_of(a, kind, lvl), "s": round(float(sec), 1)}
        placed.add(out)

    # intermediaires d'abord (ils priment)
    for a, t, c, out, q, ins, sec in EXTRA:
        add(a, t, c, out, q, ins, sec)
    # recettes du jeu
    for iid in sorted(ITEMS):
        if iid.startswith(("Debug", "Editor", "Template", "Prototype")):
            continue
        for r in recipes_of(iid):
            ins = []
            for m in r.get("Input") or []:
                if m.get("ItemId"):
                    ins.append((m["ItemId"], m.get("Quantity", 1)))
                elif m.get("ResourceTypeId"):
                    ins.append(("#" + m["ResourceTypeId"], m.get("Quantity", 1)))
            if not ins:
                continue
            qty = r.get("OutputQuantity") or 1
            for b in r.get("BenchRequirement") or []:
                where = assign_game(iid, b.get("Id"), b.get("Categories") or [])
                if where is None:
                    unassigned_game[(b.get("Id"), "/".join(b.get("Categories") or []))] += 1
                    continue
                add(*where, iid, qty, ins, r.get("TimeSeconds"))
                break
    # Forge divine : armures divines de classe et mousquets, sans recette (materiaux de la boutique du forgeron legendaire)
    for iid in sorted(ITEMS):
        if iid.startswith("Armor_Divin_") and iid not in placed:
            piece = iid.rsplit("_", 1)[-1]
            if piece in DIVINE_PIECES:
                (b, ad), _, cat = DIVINE_PIECES[piece]
                klass = iid.split("_")[2]
                add("FORGE_DIVINE", "Armures divines", klass, iid, 1, [(DIVINE_BAR, b), (ADAMANTITE, ad)], None)
    for iid in DIVINE_MUSKETS:
        if iid not in placed:
            add("FORGE_DIVINE", "Armes divines", "Armes à feu", iid, 1, [(DIVINE_BAR, 12), (ADAMANTITE, 20)], None)
    # potions sans recette
    for iid in sorted(ITEMS):
        if iid in placed:
            continue
        ins = potion_recipe(iid)
        if ins:
            add("ALCHIMIE", "Potions", potion_cat(iid), iid, 1, ins, 10)
    # batons, baguettes et grimoires sans recette : Arcaniste
    for iid, (ins, _) in MAGIC_GEN.items():
        if iid not in placed:
            add("ARCANES", *arcane_cat(iid), iid, 1, ins, None)
    # blocs sans recette
    skipped = collections.Counter()
    for iid in sorted(ITEMS):
        if iid in placed or not is_block(iid):
            continue
        g = generate_block_cached(iid)
        if g is None:
            skipped[ITEMS[iid]["dir"].split(os.sep)[0]] += 1
            continue
        a, t, c, ins, q = g
        add(a, t, c, iid, q, ins, None)
    return entries, unassigned_game, skipped


def finalize(entries):
    """Tri par niveau puis nom, decoupe des categories trop longues (TILES), puis des onglets (CATS)."""
    out = collections.OrderedDict()
    for a, tabs in LAYOUT.items():
        tab_list = []
        for t, icon, key, cats in tabs:
            cat_list = []
            for c in cats:
                rs = sorted(entries[(a, t, c)].values(), key=lambda e: (e["l"], e["out"]))
                if not rs:
                    continue
                n = (len(rs) + TILES - 1) // TILES
                for k in range(n):
                    part = rs[k * TILES:(k + 1) * TILES]
                    cat_list.append({"label": c if n == 1 else f"{c} ({k + 1}/{n})", "r": part})
            if not cat_list:
                continue
            # onglets de CATS categories au plus, sans couper une categorie decoupee (« Toits (1/2) », « Toits (2/2) »)
            groups, pages = [], [[]]
            for cdef in cat_list:
                base = cdef["label"].split(" (")[0]
                if groups and groups[-1][0] == base:
                    groups[-1][1].append(cdef)
                else:
                    groups.append((base, [cdef]))
            for _, g in groups:
                if len(pages[-1]) + len(g) > CATS and pages[-1]:
                    pages.append([])
                pages[-1].extend(g)
            for k, page in enumerate(pages):
                tab_list.append({"label": t if len(pages) == 1 else f"{t} {k + 1}", "icon": icon, "key": key, "cats": page})
        if len(tab_list) > TABS:
            raise SystemExit(f"{a} : {len(tab_list)} onglets (max {TABS})")
        out[a] = tab_list
    return out


def report(final, unassigned_game, skipped):
    lines = ["# Recettes des ateliers (généré par scripts/ateliers/gen_recettes.py)", "",
             "Ne pas modifier à la main : relancer le générateur.", ""]
    total = 0
    for a, tabs in final.items():
        n = sum(len(c["r"]) for t in tabs for c in t["cats"])
        total += n
        lines.append(f"## {a} — {n} recettes")
        for t in tabs:
            lines.append(f"- **{t['label']}** (clé {t['key']}) : " + ", ".join(f"{c['label']} {len(c['r'])}" for c in t["cats"]))
        lines.append("")
    lines.insert(3, f"**{total} recettes** dans {len(final)} ateliers.\n")
    lines.append("## Recettes du jeu hors ateliers (établis du jeu seulement)")
    for (b, c), n in sorted(unassigned_game.items(), key=lambda x: -x[1]):
        lines.append(f"- {b} / {c or '-'} : {n}")
    lines.append("")
    lines.append("## Blocs sans recette écartés (ressources naturelles, blocs techniques), par dossier")
    for d, n in skipped.most_common():
        lines.append(f"- {d} : {n}")
    path = os.path.join(ROOT, "docs", "ateliers-recettes.md")
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    return total


def write_lang():
    """Noms francais des vitres (le jeu les appelle « Test Glass ») ; les objets crees ont leur nom dans leur json."""
    path = os.path.join(RES, "Server", "Languages", "fr-FR", "server.lang")
    if not os.path.exists(path):
        return
    text = open(path, encoding="utf-8").read()
    begin, end = "# --- ateliers : vitres (gen_recettes.py) ---", "# --- fin ateliers : vitres ---"
    block = [begin] + [f"items.Glass_Test_{c}.name=Vitre {n}" for c, n in GLASS_COLORS.items()] + [end]
    if begin in text:
        text = text[: text.index(begin)] + "\n".join(block) + text[text.index(end) + len(end):]
    else:
        text = text.rstrip("\n") + "\n" + "\n".join(block) + "\n"
    open(path, "w", encoding="utf-8").write(text)


def main():
    entries, unassigned_game, skipped = build()
    final = finalize(entries)
    total = report(final, unassigned_game, skipped)
    if "--report" not in sys.argv:
        write_json(os.path.join(RES, "eldanior", "ateliers.json"), {"_genere_par": "scripts/ateliers/gen_recettes.py", "ateliers": final})
        write_lang()
    for a, tabs in final.items():
        print(f"{a:12s} {sum(len(c['r']) for t in tabs for c in t['cats']):5d}  " +
              " | ".join(f"{t['label']}: " + ", ".join(f"{c['label']} {len(c['r'])}" for c in t["cats"]) for t in tabs))
    print("total", total, "| blocs ecartes", sum(skipped.values()))


if __name__ == "__main__":
    main()
