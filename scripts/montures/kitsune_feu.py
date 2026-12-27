"""Feux de renard (kitsunebi) du Kitsune : particules et lumiere, aux couleurs de chaque coloris (2026-12-26).

Le modele attache un systeme a un os (ModelAsset « Particles », TargetNodeName) ; les os porteurs sont des noeuds vides :
  Kitsune_Q<k>_Feu      bout des neuf queues : flamme + halo + braises une sur deux, braises seules sur les autres
  Kitsune_Esprit<n>     trois esprits de feu qui flottent autour de la croupe (trajet dans kitsune_anim)
  Kitsune_Pas_*         sous les pattes : flammeches laissees sur place (TrailSpawnerPositionMultiplier 0)
  Tail                  voile de brume et lucioles (petales pour Sakura, feuilles pour Emeraude, etoiles pour l'Or)
Les couleurs sont ecrites dans les spawners (coeur presque blanc, puis clair, marque, sombre) : un simple `Color` sur le
modele teinterait tout de la meme couleur. Valeurs de depart : Fire_Blue, Wind_Spirit_Tail, Golem_Fire_Glow du jeu.
"""
import json
import os
import shutil

from kitsune_pelage import mix

FOLDER = ("Server", "Particles", "Montures", "Kitsune")
T = "Particles/Textures/"
MOTES = {"Sakura": (T + "Nature/Petal_GS.png", (0.22, 0.38), "Erosion"), "Emeraude": (T + "Nature/Leaf_Fir_GS.png", (0.16, 0.28), "Erosion"),
         "Or": (T + "Basic/Glow_Star.png", (0.10, 0.20), "BlendAdd")}
MOTE = (T + "Basic/Ball3.png", (0.08, 0.17), "BlendAdd")


def hexa(c):
    return "#%02x%02x%02x" % tuple(max(0, min(255, int(round(v)))) for v in c[:3])


def rng(a, b=None):
    return {"Min": a, "Max": a if b is None else b}


def xyz(a, b=None, y=None):
    """Meme intervalle sur X et Z, et sur Y sauf precision."""
    return {"X": rng(a, b), "Y": y if y else rng(a, b), "Z": rng(a, b)}


def spawner(mode, tex, frame, life, rate, most, speed, scale, anim, emit=None, trail=0.2, pitch=(70, 110), attract=None, uv=None,
            frames=None, spin=0, smooth=False):
    """anim : {pourcentage: (couleur, opacite, facteur x, facteur y)}."""
    steps = {}
    for t, (c, o, sx, sy) in sorted(anim.items()):
        steps[str(t)] = {"Color": hexa(c), "Opacity": o, "Scale": {"X": rng(sx), "Y": rng(sy)}}
    steps["0"]["Rotation"] = {a: rng(0) for a in "XYZ"}
    if spin:
        steps["100"]["Rotation"] = {"X": rng(0), "Y": rng(0), "Z": rng(-spin, spin)}
    first = {"Rotation": {"X": rng(0), "Y": rng(0), "Z": rng(0, 360) if spin else rng(-14, 14)},
             "Scale": {"X": rng(*scale), "Y": rng(*scale)}, "Opacity": 1, "Color": steps["0"]["Color"]}
    if frames:
        first["FrameIndex"] = rng(*frames)
        steps["0"]["FrameIndex"] = rng(*frames)
    out = {
        "RenderMode": mode, "ParticleRotationInfluence": "Billboard", "LinearFiltering": smooth, "LightInfluence": 0,
        "ParticleRotateWithSpawner": False, "TrailSpawnerPositionMultiplier": trail, "TrailSpawnerRotationMultiplier": trail,
        "MaxConcurrentParticles": most, "ParticleLifeSpan": rng(*life), "SpawnRate": rng(*rate), "TotalParticles": rng(-1),
        "InitialVelocity": {"Yaw": rng(-180, 180), "Pitch": rng(*pitch), "Speed": rng(*speed)},
        "EmitOffset": emit or xyz(0, 0.05),
        "Particle": {"Texture": tex, "FrameSize": {"Width": frame[0], "Height": frame[1]}, "ScaleRatioConstraint": "Preserved" if frame[0] == frame[1] else "None",
                     "UVOption": "RandomFlipU", "Animation": steps, "InitialAnimationFrame": first},
    }
    if attract:
        out["Attractors"] = [attract]
    if uv:
        out["UVMotion"] = {"Texture": T + "UVMotion/FlowMap.png", "Strength": uv, "SpeedX": 0.17, "SpeedY": 0.57, "Scale": 1.6}
    return out


RISE = {"LinearAcceleration": {"X": 0, "Y": 0.55, "Z": 0}, "DampingMultiplier": {"X": 0.96, "Y": 0.99, "Z": 0.96}}
CURL = {"RadialAxis": {"X": 0, "Y": 1, "Z": 0}, "RadialTangentAcceleration": 0.6, "RadialAcceleration": -0.25,
        "LinearAcceleration": {"X": 0, "Y": 0.25, "Z": 0}, "DampingMultiplier": {"X": 0.97, "Y": 0.98, "Z": 0.97}}


def spawners(key, accent, dark):
    core, light, deep = mix(accent, (255, 255, 255), 0.82), mix(accent, (255, 250, 225), 0.48), mix(dark, accent, 0.25)
    mote, size, mode = MOTES.get(key, MOTE)
    solid = mode == "Erosion"                                    # petales et feuilles : pleins, ils tombent en tournant
    thin, ball, glow, smoke = T + "Fire/Fire_Thin.png", T + "Basic/Ball3.png", T + "Basic/Glow.png", T + "Smoke/Smoke.png"

    def flame(life, rate, most, speed, scale, trail):
        return spawner("Erosion", thin, (64, 128), life, rate, most, speed, scale,
                       {0: (core, 0.9, 0.7, 0.5), 18: (core, 1, 1.15, 1.0), 45: (light, 0.95, 1.1, 1.35), 72: (accent, 0.7, 0.8, 1.6), 100: (deep, 0, 0.35, 1.8)},
                       emit=xyz(0, 0.04), trail=trail, attract=RISE, uv=1.4, frames=(0, 3))

    def embers(rate, most, emit, trail, life=(0.9, 1.9)):
        return spawner("BlendAdd", ball, (32, 32), life, rate, most, (0.10, 0.45), (0.05, 0.11),
                       {0: (core, 0, 1, 1), 12: (core, 1, 1, 1), 55: (light, 0.85, 0.8, 0.8), 100: (accent, 0, 0.15, 0.15)},
                       emit=xyz(0, emit), trail=trail, attract=CURL, smooth=True)

    def halo(scale, op, col, trail=1):
        return spawner("BlendAdd", glow, (32, 32), (1.1, 1.6), (2, 2.6), 4, (0, 0.02), scale,
                       {0: (col, 0, 0.8, 0.8), 40: (col, op, 1.05, 1.05), 70: (col, op * 0.7, 1.1, 1.1), 100: (col, 0, 0.9, 0.9)},
                       emit=xyz(0, 0.01), trail=trail, smooth=True)
    return {
        "Flamme": flame((0.55, 0.95), (6, 7), 6, (0.25, 0.6), (0.13, 0.20), 0.3),
        "Halo": halo((0.55, 0.7), 0.20, accent),
        "Braises": embers((2.5, 4), 7, 0.14, 0.1),
        "Esprit_Coeur": halo((0.20, 0.24), 0.85, core),
        "Esprit_Halo": halo((0.75, 0.95), 0.26, accent),
        "Esprit_Flamme": flame((0.5, 0.8), (9, 11), 8, (0.2, 0.45), (0.12, 0.17), 0.45),
        "Esprit_Trainee": spawner("BlendAdd", ball, (32, 32), (0.7, 1.2), (12, 14), 16, (0, 0.06), (0.12, 0.17),
                                  {0: (light, 0.75, 1, 1), 50: (accent, 0.45, 0.6, 0.6), 100: (deep, 0, 0.1, 0.1)}, emit=xyz(0, 0.03),
                                  trail=0, smooth=True),
        "Voile": spawner("BlendAdd", smoke, (64, 64), (2.2, 3.2), (1.2, 1.6), 5, (0.05, 0.15), (0.8, 1.1),
                         {0: (deep, 0, 0.8, 0.8), 35: (accent, 0.12, 1.1, 1.1), 100: (deep, 0, 1.7, 1.7)}, emit=xyz(0.1, 0.6), trail=0.6,
                         spin=25, smooth=True),
        "Lucioles": spawner(mode, mote, (32, 32), (2.6, 4.2), (3, 4.5), 16, (0.04, 0.22), size,
                            {0: (light, 0, 1, 1), 15: (light, 1, 1, 1), 50: (mix(light, accent, 0.4), 0.95 if solid else 0.55, 1, 1),
                             75: (light, 0.95, 1, 1), 100: (accent, 0, 0.6, 0.6)},
                            emit=xyz(0.3, 1.35, rng(0.1, 0.9)), trail=0.05, pitch=(-90, 90),
                            attract=dict(CURL, LinearAcceleration={"X": 0, "Y": -0.16 if solid else 0.06, "Z": 0}), frames=(0, 3) if key in ("Sakura",) else None,
                            spin=200 if solid else 0, smooth=not solid),
        "Pas_Flamme": flame((0.5, 0.9), (2.2, 3), 3, (0.08, 0.25), (0.07, 0.11), 0),
        "Pas_Braises": embers((1.5, 2.5), 4, 0.12, 0, (0.7, 1.3)),
    }


SYSTEMS = {
    "Queue": (("Halo", 0), ("Flamme", 0.02), ("Braises", 0)),
    "Pointe": (("Braises", 0),),
    "Esprit": (("Esprit_Halo", 0), ("Esprit_Coeur", 0), ("Esprit_Flamme", 0.06), ("Esprit_Trainee", 0)),
    "Aura": (("Voile", 0.3), ("Lucioles", 0.1)),
    "Pas": (("Pas_Flamme", 0), ("Pas_Braises", 0)),
}
FEET = ("Main_G", "Main_D", "Pied_G", "Pied_D")


def attachments(key):
    """Liste « Particles » du modele."""
    name = lambda s: "Eldanior_Kitsune_%s_%s" % (key, s)      # noqa: E731
    out = [{"SystemId": name("Queue" if k % 2 == 0 else "Pointe"), "TargetNodeName": "Kitsune_Q%d_Feu" % k} for k in range(9)]
    out += [{"SystemId": name("Esprit"), "TargetNodeName": "Kitsune_Esprit%d" % n} for n in range(3)]
    out += [{"SystemId": name("Pas"), "TargetNodeName": "Kitsune_Pas_" + f} for f in FEET]
    return out + [{"SystemId": name("Aura"), "TargetNodeName": "Tail"}]


def light(accent):
    """Lumiere emise (format du jeu : #RVB court, faible : #422 pour l'escargot de magma, #6bb pour l'esprit du givre)."""
    return {"Color": "#" + "".join("%x" % max(1, min(9, int(round(c / 255.0 * 6 + 1)))) for c in accent)}


def write_all(res, coloris):
    base = os.path.join(res, *FOLDER)
    if os.path.isdir(base):
        shutil.rmtree(base)                                      # dossier entierement genere ici
    n = 0
    for key, _, accent, dark, _ in coloris:
        for s, data in spawners(key, accent, dark).items():
            dump(os.path.join(base, "Spawners", "Eldanior_Kitsune_%s_%s.particlespawner" % (key, s)), data)
            n += 1
        for s, parts in SYSTEMS.items():
            dump(os.path.join(base, "Eldanior_Kitsune_%s_%s.particlesystem" % (key, s)), {
                "Spawners": [dict({"SpawnerId": "Eldanior_Kitsune_%s_%s" % (key, p), "FixedRotation": True},
                                  **({"PositionOffset": {"X": 0, "Y": y, "Z": 0}} if y else {})) for p, y in parts],
                "CullDistance": 48})
            n += 1
    return n


def dump(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as fh:
        json.dump(data, fh, ensure_ascii=False, indent=2)
        fh.write("\n")
