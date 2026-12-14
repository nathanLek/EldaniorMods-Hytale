"""Postures imposées par l'aura de dignité (2026-11-29) et pose du corps laissé à la mort.

Emotes (Server/Emote, emplacement Emote = corps entier, objet en main caché ; l'emplacement Action n'anime que le haut du
corps, vu en jeu le 2026-11-09 avec la Méditation) :
  Eldanior_Soumission_1  tête baissée                (geste, ~1,5 s)
  Eldanior_Soumission_2  inclinaison                 (geste Luo Inclinaison)
  Eldanior_Soumission_3  inclinaison profonde        (geste Luo InclinaisonProfonde)
  Eldanior_Soumission_4  un genou à terre            (tenu)
  Eldanior_Soumission_5  deux genoux à terre         (tenu)
  Eldanior_Soumission_6  prosterné, front au sol     (tenu)
  Eldanior_Soumission_7  écrasé face contre terre    (tenu, aura draconique)
  Eldanior_Corps         couché sur le dos, sans vie (corps laissé à la mort, CorpsManager)

Les poses tenues sont des animations constantes en boucle : le passage debout -> posture se fait par le fondu du moteur.
Le bassin est abaissé automatiquement pour que le point le plus bas touche le sol (calcul sur le squelette du joueur).

Usage : python3 scripts/statuts/gen_soumission_anims.py [dossier_apercu]
"""
import json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, os.path.join(ROOT, "scripts", "artefacts"))
sys.path.insert(0, os.path.join(ROOT, "scripts", "rune_aura_icons"))
import pose_kit as P  # noqa: E402
import png  # noqa: E402

RES = os.path.join(ROOT, "src", "main", "resources")
DST = "Characters/Animations/Eldanior/Soumission/"
LUO = "Characters/Animations/Luo/"
ICON = "Icons/Emotes/Luo_Meditation.png"
E = P.euler
Z3 = (0.0, 0.0, 0.0)

HEAD_DOWN = {"Head": E(28), "Chest": E(6), "Belly": E(3)}
ONE_KNEE = {"R-Thigh": E(0), "R-Calf": E(90), "L-Thigh": E(-88), "L-Calf": E(88),
            "Belly": E(14), "Chest": E(10), "Head": E(26),
            "R-Arm": E(-8, 0, 4), "L-Arm": E(-46, 0, -4), "L-Forearm": E(-30)}
TWO_KNEES = {"R-Thigh": E(-4), "L-Thigh": E(-4), "R-Calf": E(92), "L-Calf": E(92),
             "Belly": E(18), "Chest": E(16), "Head": E(30),
             "R-Arm": E(-22, 0, 6), "L-Arm": E(-22, 0, -6), "R-Forearm": E(-24), "L-Forearm": E(-24)}
PROSTRATE = {"R-Thigh": E(-96), "L-Thigh": E(-96), "R-Calf": E(170), "L-Calf": E(170),
             "Belly": E(42), "Chest": E(44), "Head": E(12),
             "R-Arm": E(-160, 0, 10), "L-Arm": E(-160, 0, -10), "R-Forearm": E(-10), "L-Forearm": E(-10)}
CRUSHED = {"Origin": E(90), "Head": E(-10, 70, 0),
           "R-Arm": E(-150, 0, 30), "L-Arm": E(-150, 0, -30), "R-Forearm": E(-30), "L-Forearm": E(-30),
           "R-Thigh": E(0, 0, -10), "L-Thigh": E(0, 0, 10)}
CORPSE = {"Origin": E(-90), "Head": E(0, 38, 0),
          "R-Arm": E(0, 0, -38), "L-Arm": E(0, 0, 30), "R-Forearm": E(-20), "L-Forearm": E(-12),
          "R-Thigh": E(0, 0, -9), "L-Thigh": E(4, 0, 7), "L-Calf": E(12)}


def deltas(pose):
    return {k: (v if isinstance(v, tuple) and len(v) == 2 and isinstance(v[0], tuple) else (Z3, v)) for k, v in pose.items()}


def lowest(d):
    world = P.solve(d)
    return min(p[1] for face, _, _ in P.body(world) for p in face)


REST_LOW = lowest({})


def grounded(pose, center=False):
    """Ajoute au noeud racine (Origin) le deplacement vertical qui pose le point le plus bas au sol ; center : le corps couche
    est recentre sur la position de l'entite (sinon il s'etend d'un bloc et demi devant elle)."""
    d = deltas(pose)
    dy = REST_LOW - lowest(d)
    dz = 0.0
    if center:
        zs = [p[2] for face, _, _ in P.body(P.solve(d)) for p in face]
        dz = -(min(zs) + max(zs)) / 2
    dp, dq = d.get("Origin", (Z3, P.ID_Q))
    d["Origin"] = ((dp[0], dp[1] + dy, dp[2] + dz), dq)
    return d


def hold(d, duration=60):
    nodes = {}
    for b, (dp, dq) in d.items():
        q = {k: round(dq[k], 6) for k in "xyzw"}
        p = {"x": round(dp[0], 3), "y": round(dp[1], 3), "z": round(dp[2], 3)}
        nodes[b] = {"position": [{"time": t, "delta": p, "interpolationType": "smooth"} for t in (0, duration)],
                    "orientation": [{"time": t, "delta": q, "interpolationType": "smooth"} for t in (0, duration)],
                    "shapeStretch": [], "shapeVisible": [], "shapeUvOffset": []}
    return {"formatVersion": 1, "duration": duration, "holdLastKeyframe": True, "nodeAnimations": nodes}


def gesture(d, hold_frames=60, ramp=14):
    """Geste : on y va, on tient, on revient."""
    nodes = {}
    for b, (dp, dq) in d.items():
        q = {k: round(dq[k], 6) for k in "xyzw"}
        p = {"x": round(dp[0], 3), "y": round(dp[1], 3), "z": round(dp[2], 3)}
        keys_t = (0, ramp, ramp + hold_frames, 2 * ramp + hold_frames)
        nodes[b] = {"position": [{"time": t, "delta": (p if 0 < i < 3 else {"x": 0, "y": 0, "z": 0}), "interpolationType": "smooth"}
                                 for i, t in enumerate(keys_t)],
                    "orientation": [{"time": t, "delta": (q if 0 < i < 3 else dict(P.ID_Q)), "interpolationType": "smooth"}
                                    for i, t in enumerate(keys_t)],
                    "shapeStretch": [], "shapeVisible": [], "shapeUvOffset": []}
    return {"formatVersion": 1, "duration": 2 * ramp + hold_frames + 4, "holdLastKeyframe": False, "nodeAnimations": nodes}


CUSTOM = {
    "TeteBaissee": (gesture(deltas(HEAD_DOWN), 70), False),
    "Genou": (hold(grounded(ONE_KNEE)), True),
    "DeuxGenoux": (hold(grounded(TWO_KNEES)), True),
    "Prosterne": (hold(grounded(PROSTRATE)), True),
    "Ecrase": (hold(grounded(CRUSHED, True)), True),
    "Corps": (None, True),          # rempli plus bas (yeux fermes)
    "CorpsYeux": (None, True),
}
EMOTES = [
    ("Eldanior_Soumission_1", "Tête baissée", DST + "TeteBaissee.blockyanim", False),
    ("Eldanior_Soumission_2", "Inclinaison", LUO + "Inclinaison.blockyanim", False),
    ("Eldanior_Soumission_3", "Inclinaison profonde", LUO + "InclinaisonProfonde.blockyanim", False),
    ("Eldanior_Soumission_4", "Un genou à terre", DST + "Genou.blockyanim", True),
    ("Eldanior_Soumission_5", "À genoux", DST + "DeuxGenoux.blockyanim", True),
    ("Eldanior_Soumission_6", "Prosterné", DST + "Prosterne.blockyanim", True),
    ("Eldanior_Soumission_7", "Écrasé", DST + "Ecrase.blockyanim", True),
]


# Effets du moteur poses par RuneAuraSystem pendant la soumission (1,2 s, renouveles toutes les 0,5 s)
EFFECTS = {
    "Eld_Soumission_Lent": {"HorizontalSpeedMultiplier": 0.7},
    "Eld_Soumission_Tenu": {"HorizontalSpeedMultiplier": 0, "MovementEffects": {"DisableAll": True}, "KnockbackMultiplier": 0.5},
    "Eld_Soumission_Soumis": {"HorizontalSpeedMultiplier": 0, "MovementEffects": {"DisableAll": True}, "KnockbackMultiplier": 0.5,
                              "AbilityEffects": {"Disabled": ["Primary", "Secondary", "Ability1", "Ability3"]}},
}


def eyes_closed(a):
    """Yeux fermes tenus toute l'animation (meme recette que la Meditation : paupieres du haut etirees, yeux ecrases)."""
    d = a["duration"]

    def track(pos, stretch):
        k = lambda v: [{"time": t, "delta": dict(v), "interpolationType": "smooth"} for t in (0, d)]
        return {"position": k(pos) if pos else [], "orientation": [], "shapeStretch": k(stretch), "shapeVisible": [], "shapeUvOffset": []}
    for side in ("R", "L"):
        a["nodeAnimations"][side + "-Eyelid-Top"] = track({"x": 0, "y": -1, "z": 0}, {"x": 1, "y": 10, "z": 1})
        a["nodeAnimations"][side + "-Eye"] = track(None, {"x": 1, "y": 0.15, "z": 1})
    return a


CUSTOM["Corps"] = (eyes_closed(hold(grounded(CORPSE, True))), True)
CUSTOM["CorpsYeux"] = (eyes_closed({"formatVersion": 1, "duration": 60, "holdLastKeyframe": True, "nodeAnimations": {}}), True)

# Modele porteur des animations (Server/Models/Eldanior/Eldanior_Soumission.json) : copie du modele du joueur dont le code
# reprend les jeux d'animations (CorpsManager : repos = couche ; RuneAuraSystem : postures des PNJ, emplacement Status).
MODEL_SETS = {
    "Corps": DST + "Corps.blockyanim",
    "CorpsYeux": DST + "CorpsYeux.blockyanim",
    "Soumission_1": DST + "TeteBaissee.blockyanim",
    "Soumission_2": LUO + "Inclinaison.blockyanim",
    "Soumission_3": LUO + "InclinaisonProfonde.blockyanim",
    "Soumission_4": DST + "Genou.blockyanim",
    "Soumission_5": DST + "DeuxGenoux.blockyanim",
    "Soumission_6": DST + "Prosterne.blockyanim",
    "Soumission_7": DST + "Ecrase.blockyanim",
}
LOOPING_SETS = {"Corps", "CorpsYeux", "Soumission_4", "Soumission_5", "Soumission_6", "Soumission_7"}


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def preview(folder):
    imgs = []
    ground = P.box_faces((0, REST_LOW - 1, 0), P.ID_Q, {"x": 110, "y": 2, "z": 110}, (70, 90, 70))
    for pose in (HEAD_DOWN, ONE_KNEE, TWO_KNEES, PROSTRATE, CRUSHED, CORPSE):
        d = grounded(pose, pose in (CRUSHED, CORPSE))
        world = P.solve(d)
        for yaw in (90, 30):
            imgs.append(P.K.draw(P.body(world) + ground, 220, yaw, 12, fit=None, margin=0.04))
    os.makedirs(folder, exist_ok=True)
    png.write(os.path.join(folder, "soumission.png"), 220 * 2, 220 * 6, P.sheet(imgs, 2))


def main():
    for name, (anim, _) in CUSTOM.items():
        write_json(os.path.join(RES, "Common", DST + name + ".blockyanim"), anim)
    for eid, nom, anim, loop in EMOTES:
        write_json(os.path.join(RES, "Server", "Emote", eid + ".json"),
                   {"Name": nom, "Animation": anim, "Icon": ICON, "IsLooping": loop, "HideItemInHand": True})
    old = os.path.join(RES, "Server", "Emote", "Eldanior_Corps.json")
    if os.path.exists(old):
        os.remove(old)                                   # le corps ne passe plus par une emote (sans effet sur un PNJ)
    model = P.load_json("Server/Models/Human/Player.json")
    model["AnimationSets"] = {k: {"Animations": [{"Animation": v, "Looping": k in LOOPING_SETS, "BlendingDuration": 0.3}]}
                              for k, v in MODEL_SETS.items()}
    write_json(os.path.join(RES, "Server", "Models", "Eldanior", "Eldanior_Soumission.json"), model)
    for eid, app in EFFECTS.items():
        write_json(os.path.join(RES, "Server", "Entity", "Effects", "Statuts", eid + ".json"), {
            "$Comment": "Soumission a l'aura de dignite (RuneAuraSystem). Genere par scripts/statuts/gen_soumission_anims.py.",
            "Duration": 1.2, "ApplicationEffects": app, "OverlapBehavior": "Overwrite", "Infinite": False, "Debuff": False})
    print("%d animations, %d emotes, %d effets." % (len(CUSTOM), len(EMOTES), len(EFFECTS)))
    if len(sys.argv) > 1:
        preview(sys.argv[1])


if __name__ == "__main__":
    main()
