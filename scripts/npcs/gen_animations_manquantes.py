#!/usr/bin/env python3
"""Animations que les roles PNJ du jeu demandent (Template_Intelligent...) et que nos modeles n'ont pas : sans elles, le
serveur ecrit « Animation X does not exist for model Y » a chaque demarrage (2026-12-26).

 - PNJ humains : le modele Eldanior_Humain (Parent Player) remplace « Appearance: Player » dans les roles. Il ne sert qu'a
   l'apparition : GuardManager/CosmeticsModule posent ensuite le modele habille, comme avant.
 - Autres modeles du mod : les animations manquantes sont ajoutees au fichier du modele, copiees de celles qu'il a deja
   (HurtHeavy = Hurt ; Laydown = Crouch ou Sleep ; Wake, Alerted, Angry = Idle, comme le Wraith du jeu).
 - Dragons du jeu (roles Dragon etoile) : surcharge « Parent: super », seules les animations manquantes sont ajoutees.

A relancer apres un generateur de modele (gen_alphas, gen_boss_mondiaux, gen_familiers...). Sans effet si tout y est."""
import glob, json, os, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
MODELS = os.path.join(ROOT, "src", "main", "resources", "Server", "Models")
ZIP = os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest/Assets.zip")

INTELLIGENT = ("HurtHeavy", "Laydown", "Wake", "Alerted")
NEED = {
    "Eldanior_Humain": INTELLIGENT + ("Angry", "Wave"), "Eldanior_Quete_Humain": ("Wave",),
    "Dragon_Fire": INTELLIGENT, "Dragon_Frost": INTELLIGENT, "Eldanior_Vel_Kazhar": INTELLIGENT,
    "Eldanior_Guard_Chevalier": INTELLIGENT + ("Angry",), "Eldanior_Guard_Royal": INTELLIGENT + ("Angry",),
    "Eldanior_Guard_Ville": INTELLIGENT + ("Angry",), "Eldanior_Guard_Mage": INTELLIGENT,
    "Eldanior_Guard_Patrouilleur": INTELLIGENT,
    "Eldanior_Gorgoth": ("HurtHeavy",), "Eldanior_Ignarok": ("HurtHeavy",), "Eldanior_Roi_De_La_Mort": ("HurtHeavy",),
    "Eldanior_Ryu_Celeste": ("HurtHeavy",), "Eldanior_Ryu_Hybride": ("HurtHeavy",),
}
for age in ("Jeune", "Adolescent", "Adulte"):
    for esp in ("Chat", "Chien", "DragonFeu", "DragonGivre"):
        NEED["Eldanior_Familier_%s_%s" % (esp, age)] = ("Laydown", "Wake") + (("Alerted",) if "Dragon" in esp else ())


def read(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def main():
    mod = {os.path.basename(p)[:-5]: p for p in glob.glob(MODELS + "/**/*.json", recursive=True)}
    for name in mod:
        if name.startswith("Eldanior_Alpha_"):
            NEED[name] = ("HurtHeavy",)
    with zipfile.ZipFile(ZIP) as z:
        game = {os.path.basename(n)[:-5]: n for n in z.namelist() if n.startswith("Server/Models/") and n.endswith(".json")}

        def sets(name):
            d = read(mod[name]) if name in mod and read(mod[name]).get("Parent") != "super" else json.loads(z.read(game[name]))
            base = dict(sets(d["Parent"])) if d.get("Parent") else {}
            base.update(d.get("AnimationSets") or {})
            return base

        parents = {"Eldanior_Humain": "Player", "Eldanior_Quete_Humain": "PlayerTestModel_V",      # PNJ de quete d'essai
                   "Dragon_Fire": "super", "Dragon_Frost": "super"}
        for name, parent in parents.items():
            human = parent != "super"
            mod[name] = os.path.join(MODELS, "Eldanior", "Guards" if human else "Surcharges", name + ".json")
            os.makedirs(os.path.dirname(mod[name]), exist_ok=True)
            with open(mod[name], "w", encoding="utf-8") as f:
                json.dump({"Parent": parent}, f)
        for name, wanted in sorted(NEED.items()):
            have = sets(name)

            def once(*keys, speed=1.0):
                src = next(have[k] for k in keys if k in have)["Animations"][0]["Animation"]
                return {"Animations": [{"Animation": src, "Looping": False, "Speed": speed}]}

            add = {}
            for a in wanted:
                if a in have:
                    continue
                if a == "HurtHeavy":
                    add[a] = have["Hurt"] if "Hurt" in have else once("Idle")
                elif a == "Laydown":
                    add[a] = once("Crouch", "Sleep", speed=0.5)
                elif a == "Wave":
                    add[a] = {"Animations": [{"Animation": "Characters/Animations/Emote/Wave.blockyanim", "Looping": False}]}
                else:
                    add[a] = once("Idle")
            if not add:
                continue
            d = read(mod[name])
            d.setdefault("AnimationSets", {}).update(add)
            with open(mod[name], "w", encoding="utf-8") as f:
                json.dump(d, f, indent=2, ensure_ascii=False)
            print(name, "+", ", ".join(add))


if __name__ == "__main__":
    main()
