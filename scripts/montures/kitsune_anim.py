"""Animations du Kitsune : copies des animations du renard, ou chacune des neuf queues ondule a son rythme.

Une queue = 4 os : base (Kitsune_Q<k>), manchon, manchon 2, pointe. Sa direction est donnee par un lacet et un tangage dans le
repere du bassin (FAN au repos) ; chaque animation ecarte ou resserre l'eventail, le leve ou le baisse, et ajoute une onde qui
descend de la base vers la pointe avec du retard (`LAG`). Les boucles restent fermees : nombre entier de cycles par queue.
Dans un .blockyanim (60 images par seconde), le delta s'applique apres l'orientation de repos : q = repos x delta.
"""
import json
import math
import os

import blocky_kit as K

X, Y, Z = (1, 0, 0), (0, 1, 0), (0, 0, 1)
TWIST = 45.0                                        # le manchon carre est vu sur l'arete, comme chez le loup-garou


def _fan(k):
    s = (k - 4) / 4.0                               # -1 .. 1
    return s * 80, 36 - abs(s) ** 1.2 * 22 + (17 if k % 2 else 0)


FAN = [_fan(k) for k in range(9)]
CURL = (0, 9, 11, 12)                               # courbure de repos vers le haut, par os
LAG = 0.95                                          # retard de l'onde d'un os au suivant (radians)


def qinv(q):
    return {"x": -q["x"], "y": -q["y"], "z": -q["z"], "w": q["w"]}


def aim(yaw, pitch):
    """Oriente le +Y local vers l'arriere (-Z), tourne de yaw et leve de pitch (repere du bassin)."""
    q = K.qmul(K.q_axis(Y, yaw), K.q_axis(X, pitch - 90))
    return K.qmul(q, K.q_axis(Y, TWIST))


def bend(up, side):
    """Rotation locale d'un manchon (repere deja tourne de TWIST) : up = vers le haut, side = de cote."""
    t = K.q_axis(Y, -TWIST)
    return K.qmul(K.q_axis(K.qrot(t, X), up), K.q_axis(K.qrot(t, Z), side))


def rest(k, m):
    side = (K_JIT[k][m] - 0.5) * 10
    return K.qmul(bend(CURL[m], side), K.q_axis(Y, -22 if m == 3 else 0))


K_JIT = [[((k * 37 + m * 61 + 11) * 7919 % 101) / 101.0 for m in range(4)] for k in range(9)]
PHASE = [((k * 53 + 17) % 9) / 9.0 * 2 * math.pi for k in range(9)]


# Style d'une animation : spread (ecart de l'eventail), lift (tangage ajoute), sway / nod (amplitudes de l'onde, degres),
# cycles (minimum par boucle), vary (cycles en plus pour une queue sur deux ou trois), rep (repetitions de la boucle du
# renard, pour laisser aux queues un temps plus lent que les pattes), end = pose finale (transitions).
def style(spread=1.0, lift=0.0, sway=9.0, nod=6.0, cycles=1, vary=1, rep=1, beat=0.0, end=None):
    return dict(spread=spread, lift=lift, sway=sway, nod=nod, cycles=cycles, vary=vary, rep=rep, beat=beat, end=end)


DOWN = dict(spread=0.92, lift=-26.0)
STYLES = {
    "Idle": style(sway=10, nod=7, cycles=2, vary=2, rep=3),
    "Walk": style(0.9, -4, 11, 6, 2, 1, 2, 2.5),
    "Walk_Backward": style(1.0, 4, 10, 6, 2, 1, 2, 2.5),
    "Run": style(0.62, -14, 10, 7, 2, 1, 4, 5.0),
    "Crouch": style(0.8, -14, 7, 4, 1, 1, 2),
    "Crouch_Walk": style(0.8, -12, 9, 4, 1, 1, 2),
    "Crouch_Walk_Backward": style(0.8, -12, 9, 4, 1, 1, 2),
    "Jump": style(0.75, -16, 5, 4, 1, 0, end=dict(spread=0.7, lift=-22)),
    "Jump_Far": style(0.62, -14, 5, 4, 1, 0, end=dict(spread=0.6, lift=-20)),
    "Fall": style(0.8, 26, 8, 8, 1, 1, 2),
    "Alerted": style(1.08, 6, 5, 4, 1, 1, end=dict(spread=1.12, lift=16)),
    "Threaten": style(1.12, 16, 7, 5, 1, 1, 2),
    "Hurt": style(0.85, 12, 9, 7, 1, 0),
    "Death": style(1.0, 0, 6, 4, 1, 0, end=dict(spread=0.9, lift=-22, still=True)),
    "Spawn": style(0.5, -20, 6, 5, 1, 0, end=dict(spread=1.0, lift=0)),
    "Laydown": style(1.0, 0, 6, 5, 1, 0, end=DOWN),
    "Sleep": style(0.92, -26, 4, 3, 1, 0, 2),
    "Wake": style(0.92, -26, 6, 5, 1, 0, end=dict(spread=1.0, lift=0)),
    "Tilt_Head": style(sway=9, nod=6, cycles=1, vary=1, rep=2),
    "Fly_Idle": style(1.0, 4, 10, 8, 1, 1, 2),
    "Fly": style(0.7, -10, 10, 7, 1, 1, 2),
    "Fly_Backward": style(1.0, 6, 10, 7, 1, 1, 2),
    "Fly_Fast": style(0.55, -14, 9, 6, 2, 1, 2),
    "Swim_Idle": style(0.9, -4, 11, 8, 1, 1, 2),
    "Swim": style(0.7, -12, 12, 7, 1, 1, 2),
    "Swim_Backward": style(0.9, -4, 11, 7, 1, 1, 2),
    "Swim_Fast": style(0.6, -14, 11, 6, 1, 1, 3),
    "Swim_Jump": style(0.7, -16, 6, 5, 1, 0),
}
# pieces qui pendent : (amplitude de face, amplitude de cote), degres
SWING = {"Kitsune_Gland_Av_G": (9, 7), "Kitsune_Gland_Av_D": (9, 7), "Kitsune_Gland_Ar_G": (9, 7), "Kitsune_Gland_Ar_D": (9, 7),
         "Kitsune_Jade_Gland_1": (8, 6), "Kitsune_Jade_Gland_2": (10, 7), "Kitsune_Shide_G": (12, 4), "Kitsune_Shide_D": (12, 4),
         "Kitsune_Grelot": (5, 6), "Kitsune_Criniere3": (2, 1.5), "Kitsune_Crete": (3, 3)}


SPIRITS = ((40, 26, -4), (-41, 32, -14), (6, 58, -26))    # esprits de feu, repere du bassin (repos)


def spirit(n, t, T, cycles, calm):
    """Derive d'un esprit autour de son point de repos : boucle fermee en huit, chacun sa phase."""
    u = 2 * math.pi * cycles * t / float(T) + n * 2.1
    return {"x": round(9 * calm * math.sin(u), 3), "y": round(6 * calm * math.sin(2 * u + n), 3), "z": round(12 * calm * math.cos(u), 3)}


def key(t, q):
    return {"time": t, "delta": {a: round(q[a], 5) for a in "xyzw"}, "interpolationType": "smooth"}


def damp(track, k):
    """Attenue l'orientation d'un os (l'eventail entier ne doit plus battre d'un bloc)."""
    out = []
    for e in track:
        d = dict(e["delta"])
        if d["w"] < 0:
            d = {a: -v for a, v in d.items()}
        d = {a: d[a] * k for a in "xyz"}
        d["w"] = math.sqrt(max(0.0, 1 - sum(v * v for v in d.values())))
        out.append({"time": e["time"], "delta": {a: round(v, 6) for a, v in d.items()}, "interpolationType": e["interpolationType"]})
    return out


def animate(src, name, qt, names, hip, head):
    st = STYLES[name]
    T0, rep = src["duration"], st["rep"]
    T = T0 * rep
    looping = st["end"] is None
    nodes = {}
    for bone, tr in src["nodeAnimations"].items():
        if bone in ("Tail2", "Tail3") or bone not in names:
            continue
        tr = {c: [dict(e, time=e["time"] + T0 * r) for r in range(rep) for e in (v or []) if r == 0 or e["time"] < T0 or r == rep - 1]
              for c, v in tr.items()}
        if bone == "Tail":
            tr["orientation"] = damp(tr.get("orientation", []), 0.3)
        if bone == "Pelvis" and name in ("Laydown", "Sleep", "Wake", "Death"):     # pattes plus longues : il se couche plus bas
            tr["position"] = [dict(e, delta=dict(e["delta"], y=round(e["delta"]["y"] * hip, 3))) for e in tr["position"]]
        if "Eyelid" in bone:                                                       # la tete est reduite : la paupiere descend moins
            tr["position"] = [dict(e, delta={a: round(v * head, 3) for a, v in e["delta"].items()}) for e in tr.get("position", [])]
        nodes[bone] = tr
    qti = qinv(qt)
    for k in range(9):
        n = st["cycles"] + (st["vary"] if k % 2 else 0)
        n2 = st["cycles"] + (st["vary"] if k % 3 == 1 else 0)                       # le tangage suit un autre rythme
        steps = max(4 * max(n, n2), 6)
        times = sorted({round(T * i / float(steps)) for i in range(steps if looping else steps + 1)})
        base_rest = K.qmul(qti, aim(*FAN[k]))
        tracks = [[], [], [], []]
        for t in times:
            u = t / float(T)
            spread, lift, amp = st["spread"], st["lift"], 1.0
            if st["end"]:
                s = u * u * (3 - 2 * u)
                spread += (st["end"]["spread"] - spread) * s
                lift += (st["end"]["lift"] - lift) * s
                amp = 1 - s if st["end"].get("still") else 1.0
            for m in range(4):
                g = amp * (0.75, 1.0, 1.15, 1.35)[m]
                side = st["sway"] * g * math.sin(2 * math.pi * n * u + PHASE[k] - LAG * m)
                up = st["nod"] * g * math.sin(2 * math.pi * n2 * u + PHASE[k] * 1.7 + 1.1 - LAG * m)
                if m == 0:
                    if st["beat"]:                                                  # rebond au pas ou au galop
                        up += st["beat"] * math.sin(2 * math.pi * rep * u + 0.6)
                    yaw, pitch = FAN[k]
                    q = K.qmul(qinv(base_rest), K.qmul(qti, aim(yaw * spread + side, pitch + lift + up)))
                else:
                    r = rest(k, m)
                    extra = lift * 0.12                                             # leve : s'enroule ; baisse : s'etire
                    q = K.qmul(qinv(r), K.qmul(bend(CURL[m] + extra + up, (K_JIT[k][m] - 0.5) * 10 + side),
                                               K.q_axis(Y, -22 if m == 3 else 0)))
                if tracks[m] and sum(q[a] * tracks[m][-1]["delta"][a] for a in "xyzw") < 0:
                    q = {a: -v for a, v in q.items()}
                tracks[m].append(key(t, q))
        for m, bone in enumerate(("", "_Manchon", "_Manchon2", "_Pointe")):
            nodes["Kitsune_Q%d%s" % (k, bone)] = {"position": [], "orientation": tracks[m], "shapeStretch": [], "shapeVisible": [],
                                                  "shapeUvOffset": []}
    lively = {"Idle": 0.5, "Sleep": 0.2, "Crouch": 0.4, "Run": 1.6, "Walk": 1.0}.get(name, 0.8)
    for i, (bone, (fwd, lat)) in enumerate(sorted(SWING.items())):
        assert bone in names, bone
        n = rep if rep > 1 and name in ("Walk", "Run", "Walk_Backward") else st["cycles"]
        steps = 4 * n
        times = sorted({round(T * j / float(steps)) for j in range(steps if looping else steps + 1)})
        tr = []
        for t in times:
            u = 2 * math.pi * n * t / float(T)
            tr.append(key(t, K.qmul(K.q_axis(X, fwd * lively * math.sin(u + i * 0.9)), K.q_axis(Z, lat * lively * math.sin(u + i * 1.7 + 1)))))
        nodes[bone] = {"position": [], "orientation": tr, "shapeStretch": [], "shapeVisible": [], "shapeUvOffset": []}
    slow = {"Run": 0.8, "Sleep": 0.5}.get(name, 1.0)
    for n in range(3):
        steps = 8
        times = sorted({round(T * j / float(steps)) for j in range(steps if looping else steps + 1)})
        nodes["Kitsune_Esprit%d" % n] = {"position": [{"time": t, "delta": spirit(n, t, T, 1, slow), "interpolationType": "smooth"} for t in times],
                                         "orientation": [], "shapeStretch": [], "shapeVisible": [], "shapeUvOffset": []}
    return {"formatVersion": src.get("formatVersion", 1), "duration": T, "holdLastKeyframe": src.get("holdLastKeyframe", False),
            "nodeAnimations": nodes}


def write_all(folder, used, qt, names, hip, head):
    """Ecrit une copie de chaque animation demandee (`used` = noms de fichiers) ; rend la taille totale."""
    os.makedirs(folder, exist_ok=True)
    src = {p.split("/")[-1]: p for p in K.zf().namelist() if p.startswith("Common/NPC/Beast/Fox/Animations/") and p.endswith(".blockyanim")}
    total = 0
    for f in sorted(used):
        data = json.dumps(animate(json.loads(K.zf().read(src[f])), f.rsplit(".", 1)[0], qt, names, hip, head), separators=(",", ":"))
        with open(os.path.join(folder, f), "w", encoding="utf-8") as fh:
            fh.write(data + "\n")
        total += len(data)
    return total
