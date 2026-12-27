"""Alphas (2026-12-14, demande de l'utilisateur : « cree des alpha (loup alpha, ours etc.) : monstre de base, changer la couleur
et augmenter legerement le scale »).

Pour chaque espece du jeu : texture recoloree, modele un peu plus grand (MinScale = MaxScale = taille maximale du jeu x SCALE),
role copie du role du jeu (vie x HEALTH, degats x DAMAGE, vue et ouie x2, plus de fuite ni de meute, pas de souvenir).
2e lot (meme jour, « ajoute aussi les lapins etc. ») : renard (boss) + 12 animaux paisibles (PAISIBLES) : PAS des boss, ils
restent paisibles et remplacent 1 apparition sur 100 de leur animal dans le monde (AlphaSpawns). Les predateurs aussi
(« les predateurs alpha peuvent egalement spawn dans le monde »), en plus d'etre des especes de boss.
Alphas predateurs branches comme especes de boss (boss de zone, de donjon, Mini-Boss, monstre etoile) : AlphaSpecies.java (genere), a la taille du
modele. Nom : npcRoles.Eldanior_Alpha_<Id>.name dans server.lang.

Usage : python3 scripts/monstres/gen_alphas.py [src/main/resources] [dossier_apercu]
  dossier_apercu : planche avant / apres de chaque texture (agrandie), pour verifier les couleurs.
"""
import colorsys, json, os, re, sys, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main", "resources")
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
ASSETS = os.path.expanduser("~/Library/Application Support/Hytale/install/release/package/game/latest/Assets.zip")
Z = zipfile.ZipFile(ASSETS)
NAMES = set(Z.namelist())

SCALE = 1.3     # taille : « legerement » plus grand que le plus grand du jeu
HEALTH = 2.5
DAMAGE = 1.6
LANG = os.path.join(RES, "Server", "Languages", "en-US", "server.lang")


def hsv(h, s, v):
    return colorsys.hsv_to_rgb((h % 360) / 360, max(0.0, min(1.0, s)), max(0.0, min(1.0, v)))


def smooth(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


def mix(a, b, t):
    return tuple(x + (y - x) * t for x, y in zip(a, b))


# ------------------------------------------------------------------ couleurs : fn(h en degres, s, v) -> (r, g, b) entre 0 et 1

def loup(h, s, v):
    """Noir de jais, pointes du pelage rouge sang, yeux rouges (le loup noir du jeu est gris-bleu)."""
    if s < 0.15 and v > 0.8:                                   # crocs, blanc des yeux : garde
        return hsv(h, s, v)
    if s > 0.35 and (h < 20 or h > 330):                       # gueule, gencives : rouge garde
        return hsv(h, s, v * 0.9)
    if s > 0.4 and 20 <= h <= 60:                              # oeil jaune -> rouge
        return hsv(2, 0.9, 0.95)
    t = smooth((v - 0.18) / 0.35)                              # fond noir -> pointes rouges, sans palier
    return mix(hsv(230, 0.2, 0.02 + v * 0.45), hsv(356, 0.78, 0.20 + v * 0.75), t)


def ours(h, s, v):
    """Fourrure noire a pointes cuivrees (le grizzly du jeu est brun)."""
    if s < 0.2 and v > 0.7:                                    # griffes, crocs, yeux : garde
        return hsv(h, s, v)
    if v > 0.55:                                               # pointes claires -> cuivre
        return hsv(20, 0.75, 0.35 + (v - 0.55) * 1.2)
    return hsv(18, 0.35, 0.04 + v * 0.42)


def tigre(h, s, v):
    """Tigre blanc a rayures noires (le smilodon du jeu est orange)."""
    if s > 0.45 and (h < 12 or h > 330):                       # gueule rouge : garde
        return hsv(h, s, v)
    if s < 0.2 and v > 0.75:                                   # crocs, ventre deja clairs : garde
        return hsv(h, s, v)
    t = smooth((v - 0.22) / 0.2)                               # rayures sombres -> noir, pelage -> blanc froid
    return mix(hsv(230, 0.25, 0.03 + v * 0.3), hsv(205, 0.06 + 0.06 * (1 - v), 0.62 + v * 0.38), t)


def leopard(h, s, v):
    """Panthere noire, taches plus noires encore, reflets violets (le leopard des neiges est gris clair)."""
    if s > 0.45 and (h < 15 or h > 330) and v > 0.3:           # gueule : garde un peu
        return hsv(h, s, v * 0.8)
    if s > 0.35 and 35 <= h <= 70:                             # yeux jaunes -> or vif
        return hsv(46, 0.9, 1.0)
    return hsv(266, 0.22, 0.015 + v * v * 0.27)


def hyene(h, s, v):
    """Pelage rouge sang et taches noires (la hyene du jeu est fauve)."""
    if s < 0.2 and v > 0.75:
        return hsv(h, s, v)
    if v < 0.3:
        return hsv(355, 0.5, v * 0.6)
    return hsv(352, 0.62 + 0.25 * s, 0.22 + v * 0.62)


def raptor(h, s, v):
    """Ecailles noires a reflets violets, crete et taches ecarlates (le raptor du jeu est vert)."""
    if s > 0.45 and (h < 25 or h > 320):                       # crete, taches rouges -> ecarlate vif
        return hsv(355, min(1.0, s * 1.1), min(1.0, v * 1.15))
    if 60 <= h <= 210 and s > 0.15:                            # ecailles vertes -> noir violet
        return hsv(275, 0.35, 0.05 + v * 0.42)
    if s < 0.15 and v > 0.6:                                   # ventre pale -> gris cendre
        return hsv(270, 0.06, 0.30 + v * 0.45)
    return hsv(h, s, v)


def croco(h, s, v):
    """Albinos : ecailles blanc os, reflets roses (le crocodile du jeu est vert et jaune)."""
    if s > 0.45 and (h < 15 or h > 330):                       # gueule : rose vif
        return hsv(350, 0.55, min(1.0, v * 1.1))
    if v < 0.22:                                               # creux, yeux -> rouge sombre (yeux d'albinos)
        return hsv(355, 0.7, 0.18 + v * 1.5)
    return hsv(30, 0.10 + 0.08 * (1 - v), 0.55 + v * 0.42)


def araignee(h, s, v):
    """Carapace violette venimeuse, gencives gardees (l'araignee des cavernes est beige et brune)."""
    if s > 0.5 and (h < 20 or h > 330):                        # gencives : garde
        return hsv(h, s, v)
    return hsv(286 - 10 * v, 0.62 - 0.22 * v, 0.06 + v * 0.62)


def scorpion(h, s, v):
    """Carapace d'obsidienne aux aretes d'or, parties bleues -> vert poison (le scorpion du jeu est brun-rouge)."""
    if 170 <= h <= 260 and s > 0.2:                            # parties bleues -> vert poison
        return hsv(115, 0.72, 0.22 + v * 0.62)
    if s < 0.2 and v > 0.8:                                    # crocs : garde
        return hsv(h, s, v)
    t = smooth((v - 0.45) / 0.4)                               # carapace sombre -> aretes claires dorees
    return mix(hsv(255, 0.25, 0.03 + v * 0.36), hsv(43, 0.72, 0.30 + v * 0.62), t)


def yeti(h, s, v):
    """Fourrure bleu nuit a pointes de givre (le yeti du jeu est blanc-gris)."""
    if s > 0.35 and (h < 30 or h > 330):                       # gueule, peau : garde
        return hsv(h, s, v)
    if s > 0.35 and 25 <= h <= 65:                             # or du collier : garde
        return hsv(h, s, v)
    return hsv(224 - 22 * v, 0.66 - 0.36 * v, 0.04 + v * v * 0.86)


# ------------------------------------------------------------------ animaux paisibles (2e lot, « ajoute aussi les lapins etc. »)

def lapin(h, s, v):
    """Lapin tueur : blanc de neige, yeux rouge sang (le lapin du jeu est gris)."""
    if s > 0.3 and 15 <= h <= 50:                              # yeux bruns -> rouge sang
        return hsv(356, 0.9, 0.55 + v * 0.45)
    if s > 0.35 and (h < 15 or h > 320):                       # nez, interieur des oreilles : rose vif
        return hsv(350, 0.55, min(1.0, v * 1.15))
    return hsv(210, 0.04, 0.55 + v * 0.45)


def renard(h, s, v):
    """Renard argente : noir a reflets d'argent, blancs gardes (le renard du jeu est roux)."""
    if s < 0.2 and v > 0.7:
        return hsv(h, s, v)
    t = smooth((v - 0.35) / 0.45)
    return mix(hsv(230, 0.15, 0.03 + v * 0.3), hsv(215, 0.06, 0.45 + v * 0.5), t)


def sanglier(h, s, v):
    """Soies noires a reflets rouge sombre, defenses ivoire (le sanglier du jeu est brun-rose)."""
    if s < 0.25 and v > 0.7:                                   # defenses : ivoire
        return hsv(40, 0.15, 0.92)
    return hsv(355, 0.35 + 0.2 * s, 0.03 + v * 0.42)


def phacochere(h, s, v):
    """Cendre et braise : peau gris cendre, parties claires en braise (le phacochere du jeu est brun)."""
    if s < 0.25 and v > 0.75:
        return hsv(h, s, v)
    t = smooth((v - 0.5) / 0.35)
    return mix(hsv(20, 0.08, 0.08 + v * 0.45), hsv(18, 0.95, 0.6 + v * 0.4), t)


def cerf(h, s, v):
    """Cerf blanc legendaire, bois et sabots d'ivoire sombre (le cerf du jeu est fauve)."""
    t = smooth((v - 0.06) / 0.2)                               # yeux, truffe : restent sombres, sans trou net
    return mix(hsv(220, 0.2, v * 0.8), hsv(45, 0.05 + 0.12 * (1 - v), 0.62 + v * 0.38), t)


def elan(h, s, v):
    """Elan des glaces : pelage gris-bleu, parties claires givrees (l'elan du jeu est brun)."""
    if v < 0.15:
        return hsv(220, 0.3, v)
    return hsv(208, 0.35 - 0.2 * v, 0.18 + v * 0.8)


def bison(h, s, v):
    """Bison de cendre : corps noir, toison claire gris cendre (le bison du jeu est brun)."""
    t = smooth((v - 0.35) / 0.4)
    return mix(hsv(25, 0.2, 0.02 + v * 0.3), hsv(30, 0.06, 0.4 + v * 0.5), t)


def belier(h, s, v):
    """Laine noire, cornes d'or (le belier du jeu a la laine blanche et des cornes brunes)."""
    if s > 0.35 and 20 <= h <= 60:                             # cornes -> or vif
        return hsv(44, 0.8, 0.45 + v * 0.55)
    if s > 0.35 and (h < 15 or h > 330):                       # bouche : garde
        return hsv(h, s, v)
    return hsv(250, 0.15, 0.03 + v * v * 0.38)


def chevre(h, s, v):
    """Chevre demoniaque : pelage et cornes noir violace (la chevre du jeu est brune)."""
    return hsv(275, 0.28, 0.03 + v * 0.40)


def antilope(h, s, v):
    """Antilope doree, blancs gardes (l'antilope du jeu est fauve)."""
    if s < 0.18 and v > 0.7:
        return hsv(h, s, v)
    return hsv(43, 0.65 + 0.25 * (1 - v), 0.3 + v * 0.7)


def mosshorn(h, s, v):
    """Toison pourpre et cramoisie (le mosshorn du jeu est dore) ; mousse verte et gueule gardees."""
    if 70 <= h <= 170 and s > 0.25:                            # mousse : garde
        return hsv(h, s, v)
    if s > 0.35 and (h > 320 or h < 12) and v > 0.5:           # gueule rose : garde
        return hsv(h, s, v)
    if s < 0.25 and v > 0.7:                                   # dents
        return hsv(h, s, v)
    return hsv(348 - 14 * v, 0.75, 0.12 + v * 0.75)


def poulet(h, s, v):
    """Coq noir de jais, crete rouge vif (le poulet du jeu est roux et blanc)."""
    if s > 0.45 and (h < 15 or h > 330):                       # crete, barbillons -> rouge vif
        return hsv(356, 0.9, min(1.0, 0.5 + v * 0.6))
    if s > 0.45 and 30 <= h <= 60 and v > 0.6:                 # bec, pattes -> or
        return hsv(44, 0.8, 0.9)
    return hsv(235, 0.3, 0.03 + v * v * 0.35)


def dindon(h, s, v):
    """Dindon royal : plumage bleu nuit et violet irise, caroncules rouges (le dindon du jeu est brun)."""
    if s > 0.45 and (h < 15 or h > 330) and v > 0.45:          # caroncules : garde
        return hsv(h, s, v)
    t = smooth((v - 0.3) / 0.5)
    return mix(hsv(240, 0.55, 0.05 + v * 0.35), hsv(275, 0.5, 0.35 + v * 0.6), t)


# id, role du jeu, modele du jeu, nom affiche, couleurs
ALPHAS = [
    ("Loup", "Creature/Mammal/Wolf_Black", "Beast/Wolf_Black", "Loup alpha", loup),
    ("Ours", "Creature/Mammal/Bear_Grizzly", "Beast/Bear_Grizzly", "Ours alpha", ours),
    ("Tigre", "Creature/Mammal/Tiger_Sabertooth", "Beast/Tiger_Sabertooth", "Tigre alpha", tigre),
    ("Leopard", "Creature/Mammal/Leopard_Snow", "Beast/Leopard_Snow", "Panthère alpha", leopard),
    ("Hyene", "Creature/Mammal/Hyena", "Beast/Hyena", "Hyène alpha", hyene),
    ("Raptor", "Creature/Reptile/Raptor_Cave", "Beast/Raptor_Cave", "Raptor alpha", raptor),
    ("Crocodile", "Creature/Reptile/Crocodile", "Swimming_Beast/Crocodile", "Crocodile alpha", croco),
    ("Araignee", "Creature/Vermin/Spider_Cave", "Beast/Spider_Cave", "Araignée alpha", araignee),
    ("Scorpion", "Creature/Vermin/Scorpion", "Beast/Scorpion", "Scorpion alpha", scorpion),
    ("Yeti", "Creature/Mythic/Yeti", "Beast/Yeti", "Yéti alpha", yeti),
    # 2e lot (meme jour) : le renard du jeu est deja un predateur
    ("Renard", "Creature/Mammal/Fox", "Beast/Fox", "Renard alpha", renard),
]


# Autres roles du jeu remplaces par un Alpha predateur dans la nature (en plus de son propre role)
PREDATEURS_EN_PLUS = {"Loup": ["Wolf_White"], "Ours": ["Bear_Polar"]}

# Animaux paisibles (2026-12-14, precision de l'utilisateur : « les animaux alpha non predateurs, lapin, poulet etc. ne sont pas
# des boss mais des animaux a faire spawn dans le monde avec un ratio de 1/100 ») : role du jeu copie (il reste paisible) et
# AlphaSpawns remplace 1 apparition sur 100 du role du jeu par son Alpha. (id, role, modele, nom, couleurs, roles du jeu remplaces)
PAISIBLES = [
    ("Lapin", "Creature/Livestock/Rabbit", "Livestock/Rabbit", "Lapin alpha", lapin, ["Rabbit", "Bunny"]),
    ("Sanglier", "Creature/Livestock/Boar", "Livestock/Boar", "Sanglier alpha", sanglier, ["Boar", "Pig_Wild"]),
    ("Phacochere", "Creature/Livestock/Warthog", "Livestock/Warthog", "Phacochère alpha", phacochere, ["Warthog"]),
    ("Cerf", "Creature/Mammal/Deer_Stag", "Wildlife/Model_Deer_Stag", "Cerf alpha", cerf, ["Deer_Stag"]),
    ("Elan", "Creature/Mammal/Moose_Bull", "Wildlife/Moose_Bull", "Élan alpha", elan, ["Moose_Bull"]),
    ("Bison", "Creature/Livestock/Bison", "Livestock/Bison", "Bison alpha", bison, ["Bison"]),
    ("Belier", "Creature/Livestock/Ram", "Livestock/Ram", "Bélier alpha", belier, ["Ram"]),
    ("Chevre", "Creature/Livestock/Goat", "Livestock/Goat", "Chèvre alpha", chevre, ["Goat"]),
    ("Antilope", "Creature/Mammal/Antelope", "Wildlife/Antelope", "Antilope alpha", antilope, ["Antelope"]),
    ("Mosshorn", "Creature/Mammal/Mosshorn", "Wildlife/Mosshorn", "Mosshorn alpha", mosshorn, ["Mosshorn"]),
    ("Poulet", "Creature/Livestock/Chicken", "Livestock/Chicken", "Coq alpha", poulet, ["Chicken", "Chicken_Desert"]),
    ("Dindon", "Creature/Livestock/Turkey", "Livestock/Turkey", "Dindon alpha", dindon, ["Turkey"]),
]


def jread(name):
    return json.loads(Z.read(name))


def write_json(rel, data):
    path = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def read_png(data):
    path = os.path.join(os.environ.get("TMPDIR", "/tmp"), "eldanior_alpha_tmp.png")
    with open(path, "wb") as f:
        f.write(data)
    return png.read(path)


def recolor(px, fn):
    out = []
    for row in px:
        line = []
        for r, g, b, a in row:
            if a == 0:
                line.append([0, 0, 0, 0])
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            nr, ng, nb = fn(h * 360, s, v)
            line.append([round(max(0, min(1, c)) * 255) for c in (nr, ng, nb)] + [a])
        out.append(line)
    return out


def preview(name, w, h, before, after):
    """Avant | apres, agrandi x2 (x1 pour les grandes textures)."""
    f = 2 if max(w, h) <= 320 else 1
    rows = []
    for y in range(h):
        line = []
        for src in (before, after):
            for x in range(w):
                p = list(src[y][x]) if src[y][x][3] else [40, 40, 40, 255]
                line += [p] * f
            line += [[20, 20, 20, 255]] * 4
        rows += [line] * f
    os.makedirs(PREVIEW, exist_ok=True)
    png.write(os.path.join(PREVIEW, "Alpha_" + name + ".png"), len(rows[0]), len(rows), rows)


def scale_damage(node):
    if isinstance(node, dict):
        dmg = node.get("DamageCalculator", {}).get("BaseDamage")
        if isinstance(dmg, dict):
            for k in list(dmg):
                dmg[k] = round(dmg[k] * DAMAGE)
        for v in node.values():
            scale_damage(v)
    elif isinstance(node, list):
        for v in node:
            scale_damage(v)


def param(role, key):
    """Valeur d'un champ du role : Modify, sinon Parameters (Compute), sinon None (herite du gabarit)."""
    v = role.get("Modify", {}).get(key)
    if isinstance(v, dict) and "Compute" in v:
        v = role.get("Parameters", {}).get(v["Compute"], {}).get("Value")
    return v


def build_model(aid, model_path, fn):
    """Texture recoloree + modele a la taille d'Alpha. Rend (id du role, taille, modele du jeu)."""
    role_id = "Eldanior_Alpha_" + aid
    model = jread("Server/Models/%s.json" % model_path)
    src = json.loads(json.dumps(model))
    tex = model["Texture"]
    w, h, px = read_png(Z.read("Common/" + tex))
    out = recolor(px, fn)
    dst = "NPC/Eldanior/Alphas/%s.png" % aid
    path = os.path.join(RES, "Common", dst)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    png.write(path, w, h, out)
    if PREVIEW:
        preview(aid, w, h, px, out)

    size = round(float(model.get("MaxScale", 1.0)) * SCALE, 2)
    model["Texture"] = dst
    model["MinScale"] = size
    model["MaxScale"] = size
    model.pop("Icon", None)
    write_json("Server/Models/Eldanior/%s.json" % role_id, model)
    return role_id, size, src


def build(aid, role_path, model_path, label, fn):
    role_id, size, _ = build_model(aid, model_path, fn)
    role = jread("Server/NPC/Roles/%s.json" % role_path)
    m = role.setdefault("Modify", {})
    m["Appearance"] = role_id
    hp = param(role, "MaxHealth")
    if hp is not None:
        m["MaxHealth"] = round(float(hp) * HEALTH)
    # seulement les champs que le role du jeu expose : un gabarit peut les garder prives (Template_Spider : HardLeashDistance)
    for key, factor, floor in (("ViewRange", 2.0, 20), ("HearingRange", 2.0, 16), ("AlertedRange", 1.5, 24)):
        cur = param(role, key)
        if cur is not None:
            m[key] = round(max(floor, float(cur) * factor), 1)
    for key, val in (("LeashDistance", 60), ("HardLeashDistance", 100)):
        if param(role, key) is not None:
            m[key] = val
    if param(role, "FleeRange") is not None:
        m["FleeRange"] = 0.5            # ne fuit plus (0 fait echouer la validation, cf. gen_dragons_etoiles.py)
    if "FlockArray" in m or "FlockArray" in role.get("Parameters", {}):
        m["FlockArray"] = []
    m["IsMemory"] = False
    m.pop("MemoriesCategory", None)
    m.pop("MemoriesNameOverride", None)
    scale_damage(m.get("_InteractionVars", {}))
    role.setdefault("Parameters", {})["NameTranslationKey"] = {
        "Value": "server.npcRoles.%s.name" % role_id, "Description": "Translation key for NPC name display"}
    m["NameTranslationKey"] = {"Compute": "NameTranslationKey"}
    role = {"$Comment": "Alpha « %s » (gen_alphas.py) : %s du jeu recolore, taille x%s (%s), vie x%s, degats x%s."
            % (label, role_path.split("/")[-1], SCALE, size, HEALTH, DAMAGE), **role}
    write_json("Server/NPC/Roles/Eldanior/Monstres/Alphas/%s.json" % role_id, role)
    return role_id, label, size


JAVA = os.path.join(HERE, "..", "..", "src", "main", "java", "com", "eldanior", "system", "boards", "AlphaSpecies.java")


def write_java(bosses, wild):
    """AlphaSpecies.java : Alphas predateurs (especes de boss) et table role du jeu -> Alpha paisible (apparitions 1/100)."""
    rows = ",\n".join('            new MonsterContracts.Species("%s", "%s", %sf)' % e for e in bosses)
    pairs = "\n".join('        WILD.put("%s", "%s");' % kv for kv in wild)
    src = """package com.eldanior.system.boards;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** GENERE par scripts/monstres/gen_alphas.py, ne pas modifier a la main. */
public final class AlphaSpecies {

    private AlphaSpecies() {
    }

    /** Alphas predateurs : especes de boss (role, nom, taille du modele). */
    static final List<MonsterContracts.Species> BOSSES = List.of(
%s);

    /** Alphas paisibles : role du jeu -> son Alpha, qui le remplace a 1 apparition sur 100 (AlphaSpawns). */
    public static final Map<String, String> WILD = new HashMap<>();

    static {
%s
    }
}
""" % (rows, pairs)
    with open(JAVA, "w", encoding="utf-8") as f:
        f.write(src)


def write_lang(entries):
    with open(LANG, encoding="utf-8") as f:
        text = f.read()
    text = re.sub(r"(?m)^npcRoles\.Eldanior_Alpha_[A-Za-z]+\.name=.*\n", "", text)
    if not text.endswith("\n"):
        text += "\n"
    text += "".join("npcRoles.%s.name=%s\n" % (rid, label) for rid, label, _ in entries)
    with open(LANG, "w", encoding="utf-8") as f:
        f.write(text)


if __name__ == "__main__":
    bosses = [build(*a) for a in ALPHAS]
    wild_done = [build(*a[:5]) for a in PAISIBLES]
    # 2026-12-14 (« les predateurs alpha peuvent egalement spawn dans le monde ») : 1 sur 100 aussi, en plus d'etre des boss
    wild = [(base, "Eldanior_Alpha_" + a[0]) for a in ALPHAS for base in [a[1].split("/")[-1]] + PREDATEURS_EN_PLUS.get(a[0], [])]
    wild += [(base, "Eldanior_Alpha_" + a[0]) for a in PAISIBLES for base in a[5]]
    write_lang(bosses + wild_done)
    write_java(bosses, wild)
    print("%d Alphas boss + %d Alphas paisibles ecrits dans %s (+ AlphaSpecies.java)" % (len(bosses), len(wild_done), RES))
