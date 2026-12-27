"""Generateur des consommables de cultivation (2026-12-20, elixirs_catalogue.py) : icones et modeles 3D (style des butins de
monstres : sprite extrude), objets, interaction de prise, effets d'entite affiches, prix (scripts/economie/prix.json) et lignes de
butin des coffres (LootTableConfig, bloc balise). Les recettes passent par scripts/ateliers/gen_recettes.py (qui lit le catalogue).

  python3 scripts/consommables/gen_elixirs.py          ecrit tout
  python3 scripts/consommables/gen_elixirs.py sheet D  planche de controle des icones dans le dossier D, rien d'autre
Ensuite : python3 scripts/ateliers/gen_recettes.py puis python3 scripts/economie/gen_economie.py.
"""
import json, os, re, sys, zlib

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(ROOT, "scripts", "butin"))
sys.path.insert(0, os.path.join(ROOT, "scripts", "rune_aura_icons"))
import png  # noqa: E402
import sprites  # noqa: E402
import gen_butin  # noqa: E402
from elixirs_catalogue import ELIXIRS  # noqa: E402

LOOT = os.path.join(ROOT, "src", "main", "resources", "eldanior", "tables_butin.txt")   # 2026-12-23 : sorties de LootTableConfig.java
PRIX = os.path.join(ROOT, "scripts", "economie", "prix.json")
ROOT_INTERACTION = "Root_Elixir_Prendre"
LEVEL = {"Common": 5, "Uncommon": 15, "Rare": 30, "Epic": 50, "Unique": 70, "Legendary": 90}
# effets d'entite poses par le Java (icone dans la barre des effets ; chiffres dans Elixirs.java sauf ceux decrits ici)
EFFECTS = {
    "SangAile": {"Duration": 60, "RawStatModifiers": {"Stamina": [{"Amount": 1.3, "CalculationType": "Multiplicative", "Target": "Max"}]}},
    "Yang": {"Duration": 120, "OutgoingDamage": {"Elemental": [{"Amount": 0.2, "CalculationType": "Percent"}]}},
    "SangSauvage": {"Duration": 30, "OutgoingDamage": {k: [{"Amount": 0.3, "CalculationType": "Percent"}] for k in ("Physical", "Elemental", "Projectile")}},
    "SangDragon": {"Duration": 600, "RawStatModifiers": {"Health": [{"Amount": 1.15, "CalculationType": "Multiplicative", "Target": "Max"}]},
                   "OutgoingDamage": {k: [{"Amount": 0.1, "CalculationType": "Percent"}] for k in ("Physical", "Elemental", "Projectile")}},
    "SangDeDragon": {"Duration": 300, "OutgoingDamage": {"Elemental": [{"Amount": 0.15, "CalculationType": "Percent"}]}},
    "Yin": {"Duration": 180}, "Dissimulation": {"Duration": 1800}, "EveilMeridiens": {"Duration": 600},
    "PhenixRenaissant": {"Duration": 3600}, "RoseeLune": {"Duration": 600}, "VinCentFruits": {"Duration": 600},
    "TalismanGarde": {"Duration": 300}, "EspritOriginel": {"Duration": 30}, "LotusNeiges": {"Duration": 600},
}


def key(iid):
    return iid.split("_", 2)[2]


def art(e):
    seed = zlib.crc32(e["id"].encode())
    a = sprites.Art(seed)
    a.v = seed % 3
    m, s, x = e["cols"]
    p = gen_butin.Pal(m, s, x, e["motif"])
    sprites.SHAPES[e["forme"]](a, p)
    return sprites.render(a, sprites.mix(sprites.dk(m, .7), "#0a0812", .4))


def item_json(e):
    path = "Items/Elixirs/%s" % e["id"]
    j = {"TranslationProperties": {"Name": e["nom"], "Description": e["desc"]},
         "Icon": "Icons/ItemsGenerated/%s.png" % e["id"], "Quality": e["q"], "ItemLevel": LEVEL[e["q"]],
         "MaxStack": 1 if e["id"].endswith("VerSerment") else 25,
         "Categories": ["Eldanior_System.Consommables"],
         "Model": path + ".blockymodel", "Texture": path + ".png",
         "IconProperties": {"Scale": 0.9, "Rotation": [0, 0, 0], "Translation": [0, -13]},
         "Tags": {"Type": ["Ingredient"] if e["effet"] is None else ["Potion"]},
         "ItemEntity": {"ParticleSystemId": None}, "Scale": 1.0, "DropOnDeath": True}
    if e["effet"]:
        j["PlayerAnimationsId"] = {"Parent": "Item", "Animations": {"Consume": {
            "FirstPerson": "Characters/Animations/Items/Main_Handed/Item/Attacks/Drink/Drink_FPS.blockyanim",
            "ThirdPerson": "Characters/Animations/Items/Main_Handed/Item/Attacks/Drink/Drink.blockyanim", "Speed": 1, "Looping": True}}}
        j["Interactions"] = {"Secondary": ROOT_INTERACTION}
        j["Consumable"] = True
    else:
        j["PlayerAnimationsId"] = "Item"
    return j


def write_json(path, j):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(j, f, ensure_ascii=False, indent=2)
        f.write("\n")


def interactions():
    write_json(os.path.join(RES, "Server", "Item", "Interactions", "Elixirs", "Elixir_Prendre.json"), {
        "$Comment": "Consommables de cultivation (gen_elixirs.py) : maintenir le clic droit 1 s (geste de boire), puis le sort Java "
                    "Elixir applique l'effet de l'objet tenu et le consomme (un refus le laisse).",
        "Type": "Charging", "DisplayProgress": True, "HorizontalSpeedMultiplier": 0.6,
        "Effects": {"ItemAnimationId": "Consume", "LocalSoundEventId": "SFX_Health_Potion_Low_Drink"},
        "Next": {"0": {"Type": "Simple", "RunTime": 0.1, "Effects": {"ClearAnimationOnFinish": True, "ClearSoundEventOnFinish": True}},
                 "1.0": {"Type": "Serial", "Interactions": [
                     {"Type": "RuneSpell", "RunTime": 0.05, "Spell": "Elixir"},
                     {"Type": "Simple", "RunTime": 0.25, "Effects": {"ClearAnimationOnFinish": True, "ClearSoundEventOnFinish": True}}]}}})
    write_json(os.path.join(RES, "Server", "Item", "RootInteractions", "Elixirs", ROOT_INTERACTION + ".json"),
               {"RequireNewClick": True, "Interactions": ["Elixir_Prendre"]})


def effects():
    for k, j in EFFECTS.items():
        e = next(x for x in ELIXIRS if key(x["id"]) == k)
        out = {"$Comment": "Consommable %s (gen_elixirs.py) : duree posee par le Java." % e["nom"], "OverlapBehavior": "Overwrite",
               "Debuff": False, "StatusEffectIcon": "Icons/ItemsGenerated/%s.png" % e["id"]}
        out.update(j)
        write_json(os.path.join(RES, "Server", "Entity", "Effects", "Elixirs", "Eld_Elixir_%s.json" % k), out)


def prices():
    j = json.load(open(PRIX, encoding="utf-8"))
    fam = j["ressources"]
    for e in ELIXIRS:
        dest = "Potions" if e["effet"] and not e["id"].startswith("Eldanior_Herbe_") else "Ingrédients"
        for name, d in fam.items():
            if isinstance(d, dict) and name != dest: d.pop(e["id"], None)
        if e["prix"] > 0: fam[dest][e["id"]] = e["prix"]
        else: fam[dest].pop(e["id"], None)
    for name in ("Potions", "Ingrédients"):
        fam[name] = dict(sorted(fam[name].items()))
    with open(PRIX, "w", encoding="utf-8") as f:
        json.dump(j, f, ensure_ascii=False, indent=1)
        f.write("\n")


BEGIN, END = "// <elixirs:%s>", "// </elixirs:%s>"


def loot():
    s = open(LOOT, encoding="utf-8").read()
    tables = sorted({t for e in ELIXIRS for t in e["butin"]})
    for t in tables:
        b, en = BEGIN % t, END % t
        lines = ["            %s  consommables de cultivation (gen_elixirs.py)" % b]
        lines += ['            new LootEntry("%s", 1, 1, 1, %s),' % (e["id"], e["butin"][t]) for e in ELIXIRS if t in e["butin"]]
        lines.append("            " + en)
        block = "\n".join(lines)
        if b in s:
            s = re.sub(r"[ \t]*%s.*?%s" % (re.escape(b), re.escape(en)), lambda _m: block, s, count=1, flags=re.S)
        else:
            m = re.search(r"\n    %s\(\"[^\"]+\", \d+, \(\) -> new LootEntry\[\]\{\n" % t, s)
            if not m: sys.exit("table de butin introuvable : " + t)
            s = s[:m.end()] + block + "\n" + s[m.end():]
    open(LOOT, "w", encoding="utf-8").write(s)
    return tables


def sheet(folder):
    os.makedirs(folder, exist_ok=True)
    cols, cell = 10, 68
    rows = -(-len(ELIXIRS) // cols)
    W, H = cols * cell, rows * cell
    px = [[[46, 42, 50, 255] for _ in range(W)] for _ in range(H)]
    for n, e in enumerate(ELIXIRS):
        ic = art(e)[0]
        ox, oy = (n % cols) * cell + 2, (n // cols) * cell + 2
        for y in range(64):
            for x in range(64):
                c = ic[y][x]
                if c[3]:
                    t = c[3] / 255
                    d = px[oy + y][ox + x]
                    px[oy + y][ox + x] = [d[k] + (c[k] - d[k]) * t for k in range(3)] + [255]
    path = os.path.join(folder, "elixirs.png")
    png.write(path, W, H, px)
    print(path)


def main():
    if len(sys.argv) > 2 and sys.argv[1] == "sheet":
        return sheet(sys.argv[2])
    srv = os.path.join(RES, "Server", "Item", "Items", "Elixirs")
    com = os.path.join(RES, "Common", "Items", "Elixirs")
    icons = os.path.join(RES, "Common", "Icons", "ItemsGenerated")
    for d in (srv, com, icons):
        os.makedirs(d, exist_ok=True)
    for e in ELIXIRS:
        ic, sp = art(e)
        png.write(os.path.join(icons, e["id"] + ".png"), 64, 64, ic)
        mdl, tex = gen_butin.model(sp)
        png.write(os.path.join(com, e["id"] + ".png"), 64, 32, tex)
        json.dump(mdl, open(os.path.join(com, e["id"] + ".blockymodel"), "w"), separators=(",", ":"))
        write_json(os.path.join(srv, e["id"] + ".json"), item_json(e))
    interactions()
    effects()
    prices()
    tables = loot()
    print("consommables :", len(ELIXIRS), "| effets :", len(EFFECTS), "| tables de butin :", ", ".join(tables),
          "| recettes :", sum(1 for e in ELIXIRS if e["recette"]))


if __name__ == "__main__":
    main()
