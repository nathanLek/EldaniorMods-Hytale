#!/usr/bin/env python3
"""Gestes des techniques martiales (docs/plan-magic-emperor.md, 2026-12-19) : jeu d'animations Eldanior_Arts
(Server/Item/Animations/Eldanior_Arts.json), joue par les incantations des runes (cast.animationSet = "Eldanior_Arts").

Gestes crees (rotations d'os du squelette du joueur, pose_kit) :
  DoigtTendu   bras droit tendu, index pointe, petit coup sec du poignet (Doigt de la Mort, Doigt du Tonnerre)
  Oeil         la main droite couvre l'oeil droit puis s'ecarte d'un coup (Oeil du Vide, Sceau du Visage Demoniaque)
  Entaille     le pouce droit entaille la paume gauche, tete baissee (Ombre de Sang)
  AvatarSang   genou a terre, mains au sol, puis il se releve d'un coup bras ouverts (Avatar du Demon de Sang)
  Souffle      inspiration buste en arriere, puis penche en avant, mains en coupe devant la bouche, tenu 2 s
  GenouTerre   genou a terre tete baissee, puis il se releve en rugissant (Transformation de l'Ancetre Dragon)
  LamePlantee  lame levee a deux mains puis plantee au sol, agenouille (Sceau de l'Espace)
  MainsCiel    les deux bras leves au ciel 1 s, puis rabattus d'un coup (Nid des Dragons Noirs)
  AppelPhenix  accroupi, paume droite au sol (le feu monte), puis il se redresse et projette les deux bras vers le ciel
               devant lui : le phenix jaillit (Phenix Devoreur de Ciel, 2026-12-20)
  PaumesDragon posture du cavalier, paumes ramenees aux hanches, puis double paume poussee (Paume du Dragon Revenant)
  GriffeDragon main en griffe levee haut derriere l'epaule, buste tourne, puis griffe abattue en diagonale (Griffes du Dragon)
  Rugissement  inspiration buste en arriere, puis buste projete en avant, bras ecartes et tendus vers le bas (Hurlements)
  LameLevee    lame levee a deux mains au-dessus de la tete, jambes campees (Frappe Brise-Ciel, 2026-12-20)
  LameAbattue  la lame levee s'abat d'un coup jusqu'au ras du sol, en fente avant (impact a 0,1 s)
Gestes du jeu repris (memes fichiers que les attaques a mains nues, ruees et provocations vanilla) : Garde, Crochet
gauche/droit, Uppercut gauche/droit, Coups de pied (circulaire, retourne, tornade), Poing abattu, Griffe montante,
Revers gauche/droit, Ruees (avant, arriere, gauche, droite), Salut (provocation epee devant).

Un jeu d'animations d'objet exige WiggleWeights (et Camera), sinon l'asset est refuse et tout le mod avec.
Temps en images (60 par seconde).

Usage : python3 scripts/runes/arts/gen_arts_anims.py [src/main/resources] [dossier_apercu]
"""
import json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "artefacts"))
sys.path.insert(0, os.path.join(HERE, "..", "..", "npcs"))
import pose_kit as P  # noqa: E402

RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "..", "src", "main", "resources")
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
DST = "Characters/Animations/Arts/"
SET = "Eldanior_Arts"
E = P.euler
Z3 = (0.0, 0.0, 0.0)
REST = {}

# ---------------------------------------------------------------- poses (os -> rotation, ou (deplacement, rotation))
POINT = {"Chest": E(0, -14, 0), "Head": E(0, -8, 0), "R-Arm": E(-86, 0, 4), "R-Forearm": E(-4), "L-Arm": E(6, 0, -6)}
POINT_FLICK = dict(POINT, **{"R-Forearm": E(-14), "R-Arm": E(-90, 0, 4)})
EYE_COVER = {"Head": E(6), "R-Arm": E(-58, 0, -18), "R-Forearm": E(-120, 38, 0), "L-Arm": E(4, 0, -6)}
EYE_OPEN = {"Head": E(-4), "Chest": E(-6, -10, 0), "R-Arm": E(-78, 0, -52), "R-Forearm": E(-10), "L-Arm": E(4, 0, -6)}
CUT_READY = {"Head": E(22), "Chest": E(6), "L-Arm": E(-38, 0, -8), "L-Forearm": E(-62, -24, 0),
             "R-Arm": E(-40, 0, 10), "R-Forearm": E(-82, 44, 0)}
CUT_SLICE = dict(CUT_READY, **{"R-Forearm": E(-64, 62, 0)})
KNEEL = {"Pelvis": ((0.0, -26.0, 0.0), E(0)), "R-Thigh": E(-8), "R-Calf": E(92), "L-Thigh": E(-82), "L-Calf": E(82)}
KNEEL_HANDS = dict(KNEEL, **{"Belly": E(18), "Chest": E(26), "Head": E(8), "R-Arm": E(-28, 0, 6), "L-Arm": E(-28, 0, -6),
                             "R-Forearm": E(-6), "L-Forearm": E(-6)})
KNEEL_HEAD = dict(KNEEL, **{"Belly": E(12), "Chest": E(18), "Head": E(30), "R-Arm": E(-24, 0, 8), "R-Forearm": E(-40),
                            "L-Arm": E(-10, 0, -8), "L-Forearm": E(-20)})
BURST = {"Pelvis": ((0.0, -6.0, 0.0), E(0)), "R-Thigh": E(-20, 0, -20), "L-Thigh": E(-20, 0, 20), "R-Calf": E(32), "L-Calf": E(32),
         "Belly": E(-6), "Chest": E(-14), "Head": E(-18), "R-Arm": E(0, 0, -72), "L-Arm": E(0, 0, 72),
         "R-Forearm": E(-90), "L-Forearm": E(-90)}
INHALE = {"Belly": E(-6), "Chest": E(-14), "Head": E(-16), "R-Arm": E(8, 0, -10), "L-Arm": E(8, 0, 10)}
BREATH = {"Belly": E(10), "Chest": E(18), "Head": E(-8), "R-Arm": E(-84, 0, 12), "R-Forearm": E(-98, 40, 0),
          "L-Arm": E(-84, 0, -12), "L-Forearm": E(-98, -40, 0)}
BLADE_UP = {"Chest": E(-8), "Head": E(-6), "R-Arm": E(-168, 0, -6), "L-Arm": E(-168, 0, 6), "R-Forearm": E(-18), "L-Forearm": E(-18)}
BLADE_PLANT = dict(KNEEL, **{"Belly": E(16), "Chest": E(28), "Head": E(14), "R-Arm": E(-52, 0, 4), "L-Arm": E(-52, 0, -4),
                             "R-Forearm": E(-22, 30, 0), "L-Forearm": E(-22, -30, 0)})
SKY = {"Chest": E(-14), "Belly": E(-4), "Head": E(-22), "R-Arm": E(-158, 0, -26), "L-Arm": E(-158, 0, 26),
       "R-Forearm": E(-8), "L-Forearm": E(-8)}
SKY_DOWN = {"Pelvis": ((0.0, -6.0, 0.0), E(0)), "R-Thigh": E(-14, 0, -10), "L-Thigh": E(-14, 0, 10), "R-Calf": E(24), "L-Calf": E(24),
            "Chest": E(14), "Head": E(6), "R-Arm": E(-42, 0, -30), "L-Arm": E(-42, 0, 30), "R-Forearm": E(-6), "L-Forearm": E(-6)}

# 2026-12-20 : gestes des techniques a figures (phenix, dragons)
CROUCH_PALM = {"Pelvis": ((0.0, -36.0, 0.0), E(0)), "R-Thigh": E(-84, 0, -8), "L-Thigh": E(-50, 0, 10), "R-Calf": E(110),
               "L-Calf": E(84), "Belly": E(20), "Chest": E(38), "Head": E(-34), "R-Arm": E(-14, 0, 10), "R-Forearm": E(-4),
               "L-Arm": E(-60, 0, -20), "L-Forearm": E(-70, -30, 0)}
THRUST_UP = {"Pelvis": ((0.0, -3.0, 0.0), E(0)), "R-Thigh": E(-16, 0, -6), "L-Thigh": E(12, 0, 6), "R-Calf": E(18),
             "Belly": E(-6), "Chest": E(-16), "Head": E(-18), "R-Arm": E(-132, 0, -16), "L-Arm": E(-132, 0, 16),
             "R-Forearm": E(-6), "L-Forearm": E(-6)}
HORSE = {"Pelvis": ((0.0, -10.0, 0.0), E(0)), "R-Thigh": E(-22, 0, -22), "L-Thigh": E(-22, 0, 22), "R-Calf": E(42), "L-Calf": E(42)}
PALMS_HIP = dict(HORSE, **{"Chest": E(-4), "Head": E(-4), "R-Arm": E(22, 0, -12), "L-Arm": E(22, 0, 12),
                           "R-Forearm": E(-104, 10, 0), "L-Forearm": E(-104, -10, 0)})
PALMS_PUSH = dict(HORSE, **{"Belly": E(6), "Chest": E(12), "Head": E(-8), "R-Arm": E(-88, 0, 6), "L-Arm": E(-88, 0, -6),
                            "R-Forearm": E(-4), "L-Forearm": E(-4)})
CLAW_HIGH = {"Pelvis": ((0.0, -4.0, 0.0), E(0)), "Chest": E(-10, -28, 0), "Head": E(-6, 18, 0), "R-Arm": E(-168, 0, -24),
             "R-Forearm": E(-34), "L-Arm": E(-46, 0, -12), "L-Forearm": E(-40)}
CLAW_RAKE = {"Pelvis": ((0.0, -8.0, 0.0), E(0)), "R-Thigh": E(-24, 0, -10), "R-Calf": E(30), "Belly": E(10),
             "Chest": E(20, 26, 0), "Head": E(8, -12, 0), "R-Arm": E(-22, 0, 14), "R-Forearm": E(-18), "L-Arm": E(-20, 0, -14)}
ROAR_OUT = {"Pelvis": ((0.0, -6.0, 0.0), E(0)), "R-Thigh": E(-16, 0, -14), "L-Thigh": E(-16, 0, 14), "R-Calf": E(28),
            "L-Calf": E(28), "Belly": E(10), "Chest": E(18), "Head": E(-22), "R-Arm": E(-36, 0, -58), "L-Arm": E(-36, 0, 58),
            "R-Forearm": E(-30), "L-Forearm": E(-30)}

# 2026-12-20 (2e vague) : main qui saisit, etreinte, paume, cri, moisson
REACH = {"Head": E(0, -6, 0), "Chest": E(0, -18, 0), "R-Arm": E(-90, 0, 6), "R-Forearm": E(-2), "L-Arm": E(10, 0, -8)}
PULL = {"Pelvis": ((0.0, -4.0, 0.0), E(0)), "Chest": E(-4, 22, 0), "Head": E(-4, -10, 0), "R-Arm": E(-30, 0, 14),
        "R-Forearm": E(-110, 20, 0), "L-Arm": E(-20, 0, -10)}
GRIP = {"Pelvis": ((0.0, -8.0, 0.0), E(0)), "R-Thigh": E(-20, 0, -10), "L-Thigh": E(10, 0, 10), "R-Calf": E(24),
        "Chest": E(6, -20, 0), "Head": E(4, -8, 0), "R-Arm": E(-88, 0, 4), "R-Forearm": E(-8), "L-Arm": E(-70, 0, -30),
        "L-Forearm": E(-60, -40, 0)}
GRIP_TIGHT = dict(GRIP, **{"R-Forearm": E(-18), "R-Arm": E(-84, 0, 2), "Chest": E(10, -16, 0)})
PALM_COCK = {"Pelvis": ((0.0, -8.0, 0.0), E(0)), "R-Thigh": E(-30, 0, -8), "R-Calf": E(36), "L-Thigh": E(12, 0, 8),
             "Chest": E(4, 24, 0), "R-Arm": E(30, 0, -10), "R-Forearm": E(-100), "L-Arm": E(-60, 0, -10), "L-Forearm": E(-40)}
PALM_STRIKE = {"Pelvis": ((0.0, -10.0, 0.0), E(0)), "R-Thigh": E(-40, 0, -8), "R-Calf": E(44), "L-Thigh": E(20, 0, 8),
               "L-Calf": E(10), "Belly": E(8), "Chest": E(10, -22, 0), "R-Arm": E(-86, 0, 4), "R-Forearm": E(-4),
               "L-Arm": E(-10, 0, -14), "L-Forearm": E(-90)}
FIST_DOWN = {"Pelvis": ((0.0, -6.0, 0.0), E(0)), "Chest": E(14, 10, 0), "Head": E(10), "R-Arm": E(-40, 0, 8),
             "R-Forearm": E(-60), "L-Arm": E(-10, 0, -10)}

# 2026-12-20 (3e vague, techniques d'epee) : lame levee a deux mains au-dessus de la tete, jambes campees, puis abattue
LAME_HAUTE = dict(HORSE, **{"Chest": E(-12), "Belly": E(-4), "Head": E(-10), "R-Arm": E(-168, 0, -8), "L-Arm": E(-168, 0, 8),
                            "R-Forearm": E(-24, 18, 0), "L-Forearm": E(-24, -18, 0)})
LAME_BAS = {"Pelvis": ((0.0, -12.0, 0.0), E(0)), "R-Thigh": E(-46, 0, -8), "R-Calf": E(52), "L-Thigh": E(24, 0, 8), "L-Calf": E(10),
            "Belly": E(16), "Chest": E(28), "Head": E(-14), "R-Arm": E(-62, 0, 4), "L-Arm": E(-62, 0, -4),
            "R-Forearm": E(-12, 28, 0), "L-Forearm": E(-12, -28, 0)}


def deltas(pose):
    return {k: (v if isinstance(v, tuple) else (Z3, v)) for k, v in pose.items()}


def anim(keys, duration):
    """keys : [(image, pose)] ; un os absent d'une pose y est au repos."""
    bones = sorted({b for _, pose in keys for b in pose})
    nodes = {}
    for b in bones:
        q_keys, p_keys = [], []
        for t, pose in keys:
            dp, dq = deltas(pose).get(b, (Z3, P.ID_Q))
            q_keys.append({"time": t, "delta": {k: round(dq[k], 6) for k in "xyzw"}, "interpolationType": "smooth"})
            p_keys.append({"time": t, "delta": {"x": dp[0], "y": dp[1], "z": dp[2]}, "interpolationType": "smooth"})
        nodes[b] = {"position": p_keys, "orientation": q_keys, "shapeStretch": [], "shapeVisible": [], "shapeUvOffset": []}
    return {"formatVersion": 1, "duration": duration, "holdLastKeyframe": False, "nodeAnimations": nodes}


ANIMS = {
    "DoigtTendu": anim([(0, REST), (12, POINT), (18, POINT), (21, POINT_FLICK), (26, POINT), (40, POINT), (54, REST)], 56),
    "Oeil": anim([(0, REST), (12, EYE_COVER), (20, EYE_COVER), (25, EYE_OPEN), (46, EYE_OPEN), (64, REST)], 66),
    "Entaille": anim([(0, REST), (10, CUT_READY), (18, CUT_READY), (24, CUT_SLICE), (36, CUT_SLICE), (52, REST)], 54),
    "AvatarSang": anim([(0, REST), (14, KNEEL_HANDS), (46, KNEEL_HANDS), (54, BURST), (78, BURST), (98, REST)], 100),
    "Souffle": anim([(0, REST), (14, INHALE), (24, BREATH), (140, BREATH), (160, REST)], 162),
    "GenouTerre": anim([(0, REST), (14, KNEEL_HEAD), (58, KNEEL_HEAD), (66, BURST), (90, BURST), (106, REST)], 108),
    "LamePlantee": anim([(0, REST), (16, BLADE_UP), (24, BLADE_UP), (28, BLADE_PLANT), (80, BLADE_PLANT), (100, REST)], 102),
    "MainsCiel": anim([(0, REST), (18, SKY), (60, SKY), (66, SKY_DOWN), (86, SKY_DOWN), (104, REST)], 106),
    # 2026-12-20 ; temps alignes sur les phases du code (le sort demarre avec le geste)
    "AppelPhenix": anim([(0, REST), (14, CROUCH_PALM), (40, CROUCH_PALM), (49, THRUST_UP), (84, THRUST_UP), (104, REST)], 106),
    "PaumesDragon": anim([(0, REST), (12, PALMS_HIP), (30, PALMS_HIP), (34, PALMS_PUSH), (66, PALMS_PUSH), (84, REST)], 86),
    "GriffeDragon": anim([(0, REST), (9, CLAW_HIGH), (16, CLAW_HIGH), (21, CLAW_RAKE), (38, CLAW_RAKE), (54, REST)], 56),
    # 2026-12-20 (2e vague)
    "MainSaisie": anim([(0, REST), (10, REACH), (26, REACH), (33, PULL), (50, PULL), (64, REST)], 66),
    "Etreinte": anim([(0, REST), (12, REACH), (24, GRIP), (60, GRIP_TIGHT), (100, GRIP), (140, GRIP_TIGHT), (180, GRIP),
                      (198, GRIP_TIGHT), (212, REST)], 214),
    "PaumeFrappe": anim([(0, REST), (8, PALM_COCK), (14, PALM_COCK), (18, PALM_STRIKE), (36, PALM_STRIKE), (50, REST)], 52),
    "Cri": anim([(0, REST), (12, INHALE), (22, INHALE), (28, ROAR_OUT), (60, ROAR_OUT), (76, REST)], 78),
    "Moisson": anim([(0, REST), (10, CLAW_HIGH), (36, CLAW_HIGH), (42, FIST_DOWN), (66, FIST_DOWN), (82, REST)], 84),
    "Rugissement": anim([(0, REST), (14, INHALE), (30, INHALE), (36, ROAR_OUT), (100, ROAR_OUT), (122, REST)], 124),
    # 3e vague : Frappe Brise-Ciel (lame levee 0,6 s, puis abattue : impact a l'image 6 = 0,1 s, le sort part a cet instant)
    "LameLevee": anim([(0, REST), (16, LAME_HAUTE), (40, LAME_HAUTE)], 40),
    "LameAbattue": anim([(0, LAME_HAUTE), (6, LAME_BAS), (32, LAME_BAS), (50, REST)], 52),
}

U = "Characters/Animations/Items/Dual_Handed/Unarmed/Attacks/"
VANILLA = {   # geste -> (troisieme personne, premiere personne)
    "Garde": (U + "Guard/Guard.blockyanim", U + "Guard/Guard_FPS.blockyanim"),
    "CrochetGauche": (U + "Hook_Left/Hook_Left.blockyanim", U + "Hook_Left/Hook_Left_FPS.blockyanim"),
    "CrochetDroit": (U + "Hook_Right/Hook_Right.blockyanim", U + "Hook_Right/Hook_Right_FPS.blockyanim"),
    "UppercutGauche": (U + "Uppercut_Left/Uppercut_Left.blockyanim", U + "Uppercut_Left/Uppercut_Left_FPS.blockyanim"),
    "UppercutDroit": (U + "Uppercut_Right/Uppercut_Right.blockyanim", U + "Uppercut_Right/Uppercut_Right_FPS.blockyanim"),
    "PiedCirculaire": (U + "Kick_Roundhouse_Left/Kick_Roundhouse_Left.blockyanim", U + "Kick_Roundhouse_Left/Kick_Roundhouse_Left_FPS.blockyanim"),
    "PiedRetourne": (U + "Kick_Spinning_Right/Kick_Spinning_Right.blockyanim", U + "Kick_Spinning_Right/Kick_Spinning_Right_FPS.blockyanim"),
    "PiedTornade": (U + "Kick_Tornado_Right/Kick_Tornado_Right.blockyanim", U + "Kick_Tornado_Right/Kick_Tornado_Right_FPS.blockyanim"),
    "PoingAbattu": (U + "Swing_Down_Left/Swing_Down_Left.blockyanim", U + "Swing_Down_Left/Swing_Down_Left_FPS.blockyanim"),
    "GriffeMontante": (U + "Swing_Up_Left/Swing_Up_Left.blockyanim", U + "Swing_Up_Left/Swing_Up_Left_FPS.blockyanim"),
    "ReversGauche": (U + "Swing_Left/Swing_Left.blockyanim", U + "Swing_Left/Swing_Left_FPS.blockyanim"),
    "ReversDroit": (U + "Swing_Right/Swing_Right.blockyanim", U + "Swing_Right/Swing_Right_FPS.blockyanim"),
    "RueeAvant": ("Characters/Animations/Dash/Dash_Forward.blockyanim",) * 2,
    "RueeArriere": ("Characters/Animations/Dash/Dash_Backward.blockyanim",) * 2,
    "RueeGauche": ("Characters/Animations/Dash/Dash_Left.blockyanim",) * 2,
    "RueeDroite": ("Characters/Animations/Dash/Dash_Right.blockyanim",) * 2,
    "Salut": ("Characters/Animations/Taunt/Sword_Front.blockyanim",) * 2,
}


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def main():
    names = set(P._z().namelist())
    entries = {}
    for name, a in ANIMS.items():
        rel = DST + name + ".blockyanim"
        write_json(os.path.join(RES, "Common", rel), a)
        entries[name] = {"ThirdPerson": rel, "FirstPerson": rel, "Speed": 1.0, "Looping": False, "BlendingDuration": 0.15}
    for name, (tp, fp) in VANILLA.items():
        for rel in (tp, fp):
            if "Common/" + rel not in names:
                raise SystemExit("Animation vanilla introuvable : " + rel)
        entries[name] = {"ThirdPerson": tp, "FirstPerson": fp, "Speed": 1.0, "Looping": False, "BlendingDuration": 0.12}
    write_json(os.path.join(RES, "Server", "Item", "Animations", SET + ".json"), {
        "Animations": entries,
        "Camera": {"Pitch": {"TargetNodes": ["Head"]}, "Yaw": {"TargetNodes": ["Belly"]}},
        "WiggleWeights": {"Pitch": 2.5, "PitchDeceleration": 0.1, "Roll": 0.1, "RollDeceleration": 0.1, "X": 2.5,
                          "XDeceleration": 0.1, "Y": 0.1, "YDeceleration": 0.1, "Z": 0.1, "ZDeceleration": 0.1},
    })
    print("%s : %d gestes (%d crees, %d du jeu)." % (SET, len(entries), len(ANIMS), len(VANILLA)))
    if PREVIEW:
        os.makedirs(PREVIEW, exist_ok=True)
        poses = [LAME_HAUTE, LAME_BAS] + [POINT, EYE_COVER, EYE_OPEN, CUT_SLICE, KNEEL_HANDS, BURST, BREATH, KNEEL_HEAD, BLADE_UP, BLADE_PLANT, SKY, SKY_DOWN][:10]
        imgs = [P.render(deltas(p), size=200, yaw=yaw, pitch=8) for p in poses for yaw in (90, 25)]
        import png  # noqa: E402
        png.write(os.path.join(PREVIEW, "arts_gestes.png"), 200 * 4, 200 * 6, P.sheet(imgs, 4))
        print("apercu :", os.path.join(PREVIEW, "arts_gestes.png"))


if __name__ == "__main__":
    main()
