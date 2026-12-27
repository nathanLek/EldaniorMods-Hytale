"""Generateur des titres : conception.py -> catalogue JSON + liste lisible.

Usage :
  python3 scripts/titres/gen_titres.py check   verifie seulement (ids, noms, metrics, passifs, seuils croissants)
  python3 scripts/titres/gen_titres.py all     ecrit src/main/resources/eldanior/titres.json et docs/titres.md

Lu en jeu par titles/TitleCatalog.java. Ne pas modifier titres.json a la main.
"""
import importlib.util, json, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
OUT_JSON = os.path.join(ROOT, "src", "main", "resources", "eldanior", "titres.json")
OUT_DOC = os.path.join(ROOT, "docs", "titres.md")
PASSIVE_JAVA = os.path.join(ROOT, "src", "main", "java", "com", "eldanior", "system", "skills", "skillsInteraction", "PassiveSkill.java")
CATEGORY_JAVA = os.path.join(ROOT, "src", "main", "java", "com", "eldanior", "system", "titles", "enums", "TitleCategory.java")

spec = importlib.util.spec_from_file_location("titres_conception", os.path.join(HERE, "conception.py"))
conception = importlib.util.module_from_spec(spec)
spec.loader.exec_module(conception)

# type de metric -> (cle requise ?, libelle de la doc)
METRICS = {
    "level": (False, "niveau"), "stat": (True, "points dans une caractéristique"), "all_stats": (False, "plus petite caractéristique"),
    "ratio": (True, "rapport entre deux caractéristiques"), "balance": (False, "équilibre des caractéristiques (%)"),
    "kills": (True, "monstres vaincus"), "kills_each": (True, "monstres de chaque famille"), "total_kills": (False, "monstres vaincus"),
    "pvp_kills": (False, "joueurs vaincus"), "deaths": (False, "morts"), "best_streak": (False, "série PvP"), "kdr": (False, "ratio PvP"),
    "duel_wins": (False, "duels gagnés"), "duel_streak": (False, "série de duels"), "duel_losses": (False, "duels perdus"),
    "chests": (False, "coffres"), "territories": (False, "territoires"), "dungeons": (False, "donjons"), "money": (False, "pièces"),
    "dignity": (False, "Dignité"), "faith": (False, "Foi"), "bounty": (False, "prime"), "titles": (False, "titres"),
    "passives": (False, "passifs appris"), "prof": (True, "niveau de métier"), "prof_min": (False, "plus petit niveau de métier"),
    "class": (True, "classe"), "martial": (False, "palier martial"), "nobility": (False, "rang de noblesse"),
    "church": (False, "rang de l'Église"), "patriarch": (False, "Patriarche"), "guild": (False, "rang de guilde"),
    "counter": (True, "compteur"), "distinct": (True, "compteur distinct"),
}
HELD = {"mobs", "pvp", "duel"}
RARETE = ["Commun", "Rare", "Épique", "Unique", "Légendaire", "Divin"]
FX_LABEL = {"DMG": "dégâts", "CRIT": "critique", "DODGE": "esquive", "DEF": "défense", "LOOT": "butin", "XP": "XP", "MONEY": "or gagné",
            "SPEED": "vitesse", "UNARMED": "dégâts à mains nues", "DMG_PVP": "dégâts contre les joueurs",
            "RED_PVP": "dégâts reçus des joueurs", "DMG_MOB": "dégâts contre", "RED_MOB": "dégâts reçus de", "HP": "PV", "MANA": "mana"}
STAT_LABEL = ["FOR", "VIT", "INT", "END", "AGI", "CHA"]


def java_enum(path):
    src = open(path, encoding="utf-8").read()
    return set(re.findall(r"^    ([A-Z][A-Z_0-9]+)\(", src, re.M))


def check(titres):
    errors = []
    passives = java_enum(PASSIVE_JAVA)
    categories = java_enum(CATEGORY_JAVA)
    ids, names = set(), {}
    for t in titres:
        tid = t["id"]
        if not re.fullmatch(r"[a-z0-9_]+", tid):
            errors.append(f"{tid} : id invalide")
        if tid in ids:
            errors.append(f"{tid} : id en double")
        ids.add(tid)
        if t["cat"] not in categories:
            errors.append(f"{tid} : categorie {t['cat']} absente de TitleCategory.java")
        m = t.get("metric")
        if m is None and not t.get("special"):
            errors.append(f"{tid} : pas de metric")
        if m is not None:
            if m["t"] not in METRICS:
                errors.append(f"{tid} : metric inconnue {m['t']}")
            elif METRICS[m["t"]][0] and "k" not in m:
                errors.append(f"{tid} : metric {m['t']} sans cle")
        if t.get("held") and t["held"] not in HELD:
            errors.append(f"{tid} : held inconnu {t['held']}")
        prev = None
        for r in t["ranks"]:
            low = r["nom"].lower()
            if low in names and names[low] != tid:
                errors.append(f"{tid} : nom « {r['nom']} » deja pris par {names[low]}")
            names[low] = tid
            if prev is not None and r["n"] < prev:
                errors.append(f"{tid} : seuils non croissants")
            prev = r["n"]
            if "passif" in r:
                p = r["passif"][0]
                if p not in passives:
                    errors.append(f"{tid} : passif inconnu {p}")
                if p.startswith(("PECHE_", "ANGE_")):
                    errors.append(f"{tid} : jamais de passif Divin ({p})")
            for q in r.get("req", []):
                if q["t"] not in METRICS:
                    errors.append(f"{tid} : req inconnue {q['t']}")
        tr = t.get("trial")
        if tr:
            if len(t["ranks"]) != 1:
                errors.append(f"{tid} : epreuve sur un titre a un seul rang")
            for q in tr["c"]:
                if q["t"] not in METRICS:
                    errors.append(f"{tid} : epreuve, metric inconnue {q['t']}")
    return errors


def fx_text(f):
    t, target, v = f
    if t in ("HP", "MANA"):
        return f"+{conception.fmt(v)} {FX_LABEL[t]}"
    if t in ("DMG_MOB", "RED_MOB"):
        who = "tous les monstres" if target == "all" else target
        sign = "-" if t == "RED_MOB" else "+"
        return f"{sign}{conception.fmt(v)} % {FX_LABEL[t]} {who}"
    sign = "-" if t == "RED_PVP" else "+"
    return f"{sign}{conception.fmt(v)} % {FX_LABEL[t]}"


def doc(titres):
    lines = ["# Titres", "", "Fichier généré par `scripts/titres/gen_titres.py` depuis `scripts/titres/conception.py` : ne pas modifier à la main.",
             "Plan : `docs/plan-titres.md`. Seul le titre équipé donne ses effets.", "",
             f"{len(titres)} titres, {sum(len(t['ranks']) for t in titres)} rangs.", ""]
    cat = None
    for t in sorted(titres, key=lambda t: t["cat"]):
        if t["cat"] != cat:
            cat = t["cat"]
            lines += ["", f"## {cat}", "", "| Titre | Rang | Rareté | Condition | Bonus |", "|---|---|---|---|---|"]
        flags = []
        if t.get("hidden"): flags.append("caché")
        if t.get("rev"): flags.append("révocable")
        if t.get("held"): flags.append("détenu")
        if t.get("first"): flags.append("premier")
        if t.get("aff"): flags.append("affinité " + t["aff"])
        if t.get("trial"): flags.append("épreuve : " + t["trial"]["desc"])
        for i, r in enumerate(t["ranks"]):
            parts = [f"{STAT_LABEL[k]} +{v}" for k, v in enumerate(r["bonus"]) if v]
            parts += [fx_text(f) for f in r["fx"]]
            if "passif" in r:
                parts.append(f"passif {r['passif'][0]} rang {r['passif'][1]}")
            name = f"**{r['nom']}**" + (f" ({', '.join(flags)})" if i == 0 and flags else "")
            lines.append(f"| {name} | {i + 1}/{len(t['ranks'])} | {RARETE[r['rar']]} | {r['desc']} | {', '.join(parts) or '—'} |")
    return "\n".join(lines) + "\n"


def main():
    mode = sys.argv[1] if len(sys.argv) > 1 else "check"
    titres = conception.TITRES
    errors = check(titres)
    if errors:
        print("\n".join(errors))
        sys.exit(1)
    print(f"{len(titres)} titres, {sum(len(t['ranks']) for t in titres)} rangs : catalogue valide.")
    if mode == "all":
        os.makedirs(os.path.dirname(OUT_JSON), exist_ok=True)
        with open(OUT_JSON, "w", encoding="utf-8") as f:
            json.dump({"titres": titres}, f, ensure_ascii=False, separators=(",", ":"))
        with open(OUT_DOC, "w", encoding="utf-8") as f:
            f.write(doc(titres))
        print("écrit :", os.path.relpath(OUT_JSON, ROOT), "et", os.path.relpath(OUT_DOC, ROOT))


if __name__ == "__main__":
    main()
