"""Animations de l'Execution Celeste (1er Mouvement du Clan Luo), d'apres la description detaillee de l'utilisateur
(2026-11-29, « Art du sabre — Voie du Iaijutsu ») : un geste par rang martial, chaque phase (posture, concentration,
degainage, coupes, fin, rengainage) composee pose par pose.

Reperes (comme percee_anims) : modele, devant = +Z, gauche = +X (droite = -X), haut = +Y, sol a y = 0 ; epaule droite vers
(-14.5, 86.6, -1), bassin a y = 51. Le corps vient de percee_anims.stance (bassin, torsion, inclinaison, jambes par
cinematique inverse sur des chevilles posees au sol), la lame est placee dans le repere du modele (decalee avec le bassin),
le bras droit suit par cinematique inverse ; saisie et rengainage reprennent tenryumaru_anims.grab (main gauche qui presente
le fourreau, lame qui glisse le long de son axe). 60 images par seconde.

Animations (ajoutees aux jeux Tenryumaru_Degainee, _Degainee_Rapide et Tenryumaru_Fourreau) :
  1 Apprenti        ExecApprentiPosture, ExecApprentiCoupe (une coupe horizontale de la hanche gauche vers la droite)
  2 Disciple        ExecDisciplePosture, ExecDiscipleCoupes (horizontale puis diagonale remontante : une croix)
  3 Expert          ExecExpertPosture (depart de sprinteur), ExecExpertRuee (trois coupes pendant la ruee, arret, rengainage)
  4 Maitre          ExecMaitrePosture, ExecMaitreRuee (ruee, arret, main gauche levee qui designe, fermeture, rengainage)
  5 Grand Maitre    ExecGMOuverture (degainage partiel), ExecGMCommande (lame levee vers le ciel), ExecGMChute (abaissee)
  6 Saint           ExecSaintOuverture (yeux fermes, quelques centimetres), ExecSaintPoignet, ExecSaintFin
  7 Maitre Supreme  ExecSupremeVolonte (immobile, bras qui s'ouvrent, main qui revient), ExecSupremeFin

Les instants des coupes et des echanges d'objet sont repris par ExecutionCeleste.java (constantes *_MS) : les changer
ensemble. La trajectoire reelle de la lame (poignee et pointe, image par image) et la position des mains sont ecrites dans
src/main/resources/eldanior/execution_trajectoires.json : le sort y lit ses trainees lumineuses.

    python3 scripts/artefacts/execution_anims.py [--preview DOSSIER]
"""
import copy, json, math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import pose_kit as P  # noqa: E402
import tenryumaru_anims as A  # noqa: E402
import percee_anims as PA  # noqa: E402

K = P.K
Z3 = (0.0, 0.0, 0.0)
RES = os.path.join(HERE, "..", "..", "src", "main", "resources")
TIP, MID = 86.0, 50.0                 # pointe et milieu de la lame depuis le centre de la poignee (lame 77 + demi-tsuka)
FACE_FOCUS = "Characters/Animations/Expressions/Frown.blockyanim"
FACE_CLOSED = A.DST + "Exec_Yeux_Fermes.blockyanim"


# ---------------------------------------------------------------------------------------------------------------------
# Outils de pose
# ---------------------------------------------------------------------------------------------------------------------
def S(**kw):
    """Posture : pelvis, yaw (> 0 : hanche droite en avant), twist, lean (> 0 : buste penche), rfoot / lfoot (x, z), head
    (tangage > 0 : tete baissee, lacet)."""
    d = dict(pelvis=(0.0, 0.0, 0.0), yaw=0.0, twist=0.0, lean=0.0, rfoot=None, lfoot=None, head=(0.0, 0.0))
    d.update(kw)
    return d


def W(spec, **kw):
    d = dict(spec)
    d.update(kw)
    return d


def _body(spec):
    return PA.stance(**spec)


def grip(spec, slide=0.0, pull=0.0, init=None, center=A.GRAB_CENTER, axis=A.GRAB_AXIS):
    """Main droite sur la poignee (sortie de slide unites), main gauche qui presente le fourreau."""
    body, eb = _body(spec)
    p, (el, er), x = A.grab(body, slide, pull, center, axis, init)
    return p, max(el, er, eb), x


def blade(spec, left, origin, d, edge, init):
    """Lame en main droite : poignee en origin (repere du modele, decale avec le bassin), lame vers d, tranchant vers edge."""
    body, eb = _body(spec)
    o = PA.off(origin, spec["pelvis"])
    if isinstance(left, tuple):
        left = PA.off(left, spec["pelvis"])
    p, e, init = PA.frame(body, left, o, d, init, edge)
    return p, max(e, eb), init


def free_arms(spec, right_point, left_point, init_r=None):
    """Bras libres (pas de lame en main) : main droite et main gauche (fourreau) vers des points du repere du modele."""
    body, eb = _body(spec)
    pose = dict(body)
    left, el, _ = A.ik("L", pose, PA.off(left_point, spec["pelvis"]), None, None)
    pose.update(A.pose_of(left))
    right, er, x = A.ik("R", pose, PA.off(right_point, spec["pelvis"]), None, init_r)
    pose.update(A.pose_of(right))
    return pose, max(el, er, eb), x


def rest(spec):
    """Fin : main gauche au fourreau sur la hanche, bras droit le long du corps."""
    body, _ = _body(spec)
    r = dict(body, **A.pose_of(A.HOLD))
    r.update({"R-Arm": (Z3, P.euler(0, 0, -4)), "R-Forearm": (Z3, P.euler(-12, 0, 0)), "R-Hand": (Z3, P.euler(0, 0, 0))})
    return r


def sheathe(spec, t, slow, init, keys, errs):
    """Noto : la lame passe devant, pointe vers le fourreau que la main gauche presente, glisse dedans, la main lache.
    slow : images de chaque etape (devant, entree, mi-course, fond, repos). Retourne (image du dernier centimetre, init)."""
    body, _ = _body(spec)
    p, e, init = A.swing_frame(body, (-14, -4, 34), (0.85, -0.2, -0.5), (0.0, 1.0, 0.0), A.SAYA_FWD, init)
    t += slow[0]; keys.append((t, p)); errs.append(e)
    p, e, init = grip(spec, 36.0, init=init)
    t += slow[1]; keys.append((t, p)); errs.append(e)
    p, e, init = grip(spec, 10.0, init=init)
    t += slow[2]; keys.append((t, p)); errs.append(e)
    p, e, init = grip(spec, 0.0, init=init)
    t += slow[3]; keys.append((t, p)); errs.append(e)
    click = t
    t += slow[4]; keys.append((t, rest(spec)))
    return click, t


def edge_h(d):
    """Tranchant d'une coupe horizontale de gauche a droite : tangente vers la droite (-X)."""
    return (-d[2], 0.0, d[0])


def finish(keys, duration, step=1, hold_last=True):
    frames = A.densify(keys, step)
    anim = A.add_visibility(A.keyed_from(frames, duration, hold_last).anim(), [(0, True)])
    return anim, frames


# ---------------------------------------------------------------------------------------------------------------------
# Trajectoires du degaine horizontal (commun Apprenti, Disciple, Expert, Maitre) : hanche gauche -> devant -> cote droit
# ---------------------------------------------------------------------------------------------------------------------
EXIT = ((6.0, 62.0, 18.0), (0.62, 0.04, 0.78))           # la lame sort devant la hanche gauche, pointe vers l'avant-gauche
FRONT = ((-4.0, 72.0, 28.0), (0.0, 0.04, 1.0))           # devant l'abdomen et le torse
RIGHT = ((-34.0, 80.0, 12.0), (-0.86, 0.14, 0.48))       # cote droit, hauteur du torse, legerement ascendante
LOW_RIGHT = ((-24.0, 58.0, 18.0), (-0.55, -0.45, 0.7))   # bas droite (depart de la remontee)
MID_UP = ((-2.0, 80.0, 28.0), (0.25, 0.55, 0.8))
OVER_LEFT = ((10.0, 100.0, 6.0), (0.45, 0.75, -0.48))    # au-dessus de l'epaule gauche
EDGE_UP = (0.6, 0.8, 0.0)                                 # remontee vers le haut-gauche


def draw_cut(keys, errs, spec_push, spec_cut, spec_end, t0, t_exit, t_front, t_right, init, push_slide=22.0):
    """Degaine horizontal : la main gauche tire le fourreau (saya-biki), la lame jaillit, traverse, finit a droite."""
    p, e, init = grip(spec_push, push_slide, 8.0, init=init)
    keys.append((t0, p)); errs.append(e)
    p, e, init = blade(spec_cut, A.SAYA_BACK, EXIT[0], EXIT[1], edge_h(EXIT[1]), init)
    keys.append((t_exit, p)); errs.append(e)
    p, e, init = blade(spec_cut, A.SAYA_BACK, FRONT[0], FRONT[1], (-1.0, 0.0, 0.0), init)
    keys.append((t_front, p)); errs.append(e)
    p, e, init = blade(spec_end, A.SAYA_BACK, RIGHT[0], RIGHT[1], edge_h(RIGHT[1]), init)
    keys.append((t_right, p)); errs.append(e)
    return init


# ---------------------------------------------------------------------------------------------------------------------
# 1. Apprenti — Iaijutsu elementaire
# ---------------------------------------------------------------------------------------------------------------------
APP_A = S(pelvis=(0.0, -2.0, 0.0), yaw=-12, twist=-4, lean=6, lfoot=(7.5, 5.0), rfoot=(-7.5, -5.0))
APP_B = S(pelvis=(0.0, -4.5, -1.0), yaw=-16, twist=-12, lean=8, lfoot=(7.5, 5.0), rfoot=(-7.5, -5.0))
APP_PUSH = S(pelvis=(0.0, -4.5, 2.0), yaw=-8, twist=-4, lean=9, lfoot=(7.5, 9.0), rfoot=(-7.5, -6.0))
APP_CUT = S(pelvis=(0.0, -4.0, 3.5), yaw=4, twist=6, lean=8, lfoot=(7.5, 10.0), rfoot=(-7.5, -6.0))
APP_END = S(pelvis=(0.0, -4.0, 4.0), yaw=12, twist=16, lean=8, lfoot=(7.5, 10.0), rfoot=(-7.5, -6.0))
APP_REST = S(pelvis=(0.0, -1.0, 2.0), yaw=2, lean=2, lfoot=(7.5, 8.0), rfoot=(-7.5, -4.0))


def apprenti_posture():
    keys, errs = [], []
    p, e, init = grip(APP_A)
    keys += [(0, p), (18, p)]; errs.append(e)
    p, e, init = grip(APP_B, init=init)                    # le bassin descend, le buste se tord a l'oppose de la coupe
    keys.append((36, p)); errs.append(e)
    return keys, 36, errs


APPRENTI_CUT, APPRENTI_CLICK = 10, None


def apprenti_coupe():
    global APPRENTI_CLICK
    keys, errs = [], []
    p, e, init = grip(APP_B)
    keys.append((0, p)); errs.append(e)
    init = draw_cut(keys, errs, APP_PUSH, APP_CUT, APP_END, 4, 7, 10, 13, init)
    p, e, init = blade(W(APP_END, pelvis=(0.0, -3.8, 4.0)), A.SAYA_BACK, PA.off(RIGHT[0], (0.5, -1.0, -1.0)), RIGHT[1],
                       edge_h(RIGHT[1]), init)
    keys.append((28, p)); errs.append(e)                   # le bras reste tendu, la tete garde la cible
    APPRENTI_CLICK, end = sheathe(APP_REST, 28, (10, 10, 10, 6, 10), init, keys, errs)
    return keys, end, errs


# ---------------------------------------------------------------------------------------------------------------------
# 2. Disciple — Iaijutsu renforce (deux coupes croisees)
# ---------------------------------------------------------------------------------------------------------------------
DIS_A = S(pelvis=(0.0, -4.0, -1.0), yaw=-14, twist=-6, lean=10, lfoot=(8.5, 8.0), rfoot=(-8.0, -10.0))
DIS_B = S(pelvis=(0.0, -6.5, -2.0), yaw=-18, twist=-14, lean=14, lfoot=(8.5, 8.0), rfoot=(-8.0, -10.0))
DIS_PUSH = S(pelvis=(0.0, -6.5, 3.0), yaw=-8, twist=-4, lean=12, lfoot=(8.5, 13.0), rfoot=(-8.0, -9.0))
DIS_CUT = S(pelvis=(0.0, -6.0, 5.0), yaw=4, twist=8, lean=10, lfoot=(8.5, 14.0), rfoot=(-8.0, -8.0))
DIS_END = S(pelvis=(0.0, -6.0, 5.5), yaw=12, twist=16, lean=10, lfoot=(8.5, 14.0), rfoot=(-8.0, -8.0))
DIS_UP = S(pelvis=(0.0, -5.0, 5.5), yaw=-4, twist=-10, lean=6, lfoot=(8.5, 14.0), rfoot=(-8.0, -8.0))
DIS_TOP = S(pelvis=(0.0, -4.0, 5.0), yaw=-10, twist=-16, lean=2, lfoot=(8.5, 14.0), rfoot=(-8.0, -8.0))
DIS_REST = S(pelvis=(0.0, -1.5, 3.0), yaw=0, lean=2, lfoot=(8.0, 9.0), rfoot=(-7.5, -5.0))


def disciple_posture():
    keys, errs = [], []
    p, e, init = grip(DIS_A)
    keys += [(0, p), (15, p)]; errs.append(e)
    p, e, init = grip(DIS_B, init=init)
    keys.append((33, p)); errs.append(e)
    return keys, 33, errs


DISCIPLE_CUTS, DISCIPLE_CLICK = (7, 16), None


def disciple_coupes():
    global DISCIPLE_CLICK
    keys, errs = [], []
    p, e, init = grip(DIS_B)
    keys.append((0, p)); errs.append(e)
    init = draw_cut(keys, errs, DIS_PUSH, DIS_CUT, DIS_END, 3, 5, 7, 9, init)
    # le poignet tourne, le coude se replie : la lame repart du bas-droite vers le haut-gauche (la croix)
    p, e, init = blade(DIS_END, A.SAYA_BACK, LOW_RIGHT[0], LOW_RIGHT[1], EDGE_UP, init)
    keys.append((12, p)); errs.append(e)
    p, e, init = blade(DIS_UP, A.SAYA_BACK, MID_UP[0], MID_UP[1], EDGE_UP, init)
    keys.append((16, p)); errs.append(e)
    p, e, init = blade(DIS_TOP, A.SAYA_BACK, OVER_LEFT[0], OVER_LEFT[1], (0.5, -0.1, 0.86), init)
    keys.append((20, p)); errs.append(e)
    keys.append((28, p))
    DISCIPLE_CLICK, end = sheathe(DIS_REST, 28, (8, 8, 6, 6, 8), init, keys, errs)
    return keys, end, errs


# ---------------------------------------------------------------------------------------------------------------------
# 3. Expert — Pas du sabre (ruee, trois coupes)
# ---------------------------------------------------------------------------------------------------------------------
EXP_A = S(pelvis=(0.0, -10.0, -3.0), yaw=-10, twist=-8, lean=30, lfoot=(8.0, 14.0), rfoot=(-8.0, -20.0))
EXP_B = S(pelvis=(0.0, -12.5, -4.5), yaw=-12, twist=-12, lean=34, lfoot=(8.0, 14.0), rfoot=(-8.0, -20.0))
EXP_GO = S(pelvis=(0.0, -12.0, 8.0), yaw=-4, twist=-2, lean=36, lfoot=(8.0, 26.0), rfoot=(-8.0, -12.0))
EXP_RUN1 = S(pelvis=(0.0, -11.0, 10.0), yaw=6, twist=10, lean=30, lfoot=(8.0, 24.0), rfoot=(-8.0, -10.0))
EXP_RUN2 = S(pelvis=(0.0, -10.0, 10.0), yaw=-4, twist=-10, lean=24, lfoot=(8.0, 6.0), rfoot=(-8.0, 22.0))
EXP_RUN3 = S(pelvis=(0.0, -9.0, 10.0), yaw=8, twist=12, lean=20, lfoot=(8.0, 26.0), rfoot=(-8.0, -6.0))
EXP_PLANT = S(pelvis=(0.0, -13.0, 12.0), yaw=6, twist=8, lean=14, lfoot=(8.0, 24.0), rfoot=(-8.0, -14.0))
EXP_UP = S(pelvis=(0.0, -8.0, 8.0), yaw=4, twist=6, lean=6, lfoot=(8.0, 22.0), rfoot=(-8.0, -12.0))
EXP_REST = S(pelvis=(0.0, -2.0, 4.0), yaw=0, lean=2, lfoot=(8.0, 10.0), rfoot=(-7.5, -6.0))
OVERHEAD = ((-6.0, 104.0, 4.0), (-0.2, 0.9, -0.4))
DOWN_MID = ((-4.0, 78.0, 30.0), (-0.35, -0.25, 0.9))
DOWN_END = ((-24.0, 64.0, 16.0), (-0.65, -0.35, 0.67))
BEHIND = ((-28.0, 66.0, -10.0), (-0.45, -0.15, -0.88))   # bras droit tendu derriere lui a l'arret
EXPERT_CUTS, EXPERT_DASH, EXPERT_CLICK = (11, 20, 29), (4, 32), None


def expert_posture():
    keys, errs = [], []
    p, e, init = grip(EXP_A)
    keys += [(0, p), (21, p)]; errs.append(e)
    p, e, init = grip(EXP_B, init=init)                    # l'energie remonte des pieds : le corps se ramasse
    keys.append((39, p)); errs.append(e)
    return keys, 39, errs


def expert_ruee():
    global EXPERT_CLICK
    keys, errs = [], []
    p, e, init = grip(EXP_B)
    keys.append((0, p)); errs.append(e)
    init = draw_cut(keys, errs, EXP_GO, EXP_RUN1, EXP_RUN1, 4, 8, 11, 14, init)                 # 1re : horizontale
    p, e, init = blade(EXP_RUN2, A.SAYA_BACK, LOW_RIGHT[0], LOW_RIGHT[1], EDGE_UP, init)        # 2e : diagonale ascendante
    keys.append((17, p)); errs.append(e)
    p, e, init = blade(EXP_RUN2, A.SAYA_BACK, MID_UP[0], MID_UP[1], EDGE_UP, init)
    keys.append((20, p)); errs.append(e)
    p, e, init = blade(EXP_RUN2, A.SAYA_BACK, OVER_LEFT[0], OVER_LEFT[1], (0.5, -0.1, 0.86), init)
    keys.append((23, p)); errs.append(e)
    p, e, init = blade(EXP_RUN3, A.SAYA_BACK, OVERHEAD[0], OVERHEAD[1], (0.0, 0.3, 1.0), init)  # 3e : le bras passe au-dessus
    keys.append((26, p)); errs.append(e)
    p, e, init = blade(EXP_RUN3, A.SAYA_BACK, DOWN_MID[0], DOWN_MID[1], (0.0, -0.9, -0.3), init)
    keys.append((29, p)); errs.append(e)
    p, e, init = blade(EXP_PLANT, A.SAYA_BACK, DOWN_END[0], DOWN_END[1], (-0.3, -0.8, -0.5), init)
    keys.append((32, p)); errs.append(e)
    p, e, init = blade(EXP_PLANT, A.SAYA_BACK, BEHIND[0], BEHIND[1], (0.0, -1.0, 0.0), init)    # le genou absorbe l'elan
    keys.append((40, p)); errs.append(e)
    p, e, init = blade(EXP_UP, A.SAYA_BACK, PA.off(BEHIND[0], (0, 1, 0)), BEHIND[1], (0.0, -1.0, 0.0), init)
    keys.append((50, p)); errs.append(e)
    EXPERT_CLICK, end = sheathe(EXP_REST, 50, (10, 10, 8, 6, 10), init, keys, errs)
    return keys, end, errs


# ---------------------------------------------------------------------------------------------------------------------
# 4. Maitre — Epees de Ki (ruee, arret, la main gauche designe, fermeture)
# ---------------------------------------------------------------------------------------------------------------------
M_A = S(pelvis=(0.0, -2.0, 0.0), yaw=-6, lean=2, lfoot=(7.5, 6.0), rfoot=(-7.5, -4.0), head=(6.0, 0.0))
M_B = S(pelvis=(0.0, -3.0, 0.0), yaw=-6, lean=2, lfoot=(7.5, 6.0), rfoot=(-7.5, -4.0), head=(6.0, 0.0))
M_GO = S(pelvis=(0.0, -8.0, 8.0), yaw=-2, lean=18, lfoot=(8.0, 22.0), rfoot=(-8.0, -10.0))
M_RUN = S(pelvis=(0.0, -8.0, 10.0), yaw=8, twist=12, lean=16, lfoot=(8.0, 22.0), rfoot=(-8.0, -8.0))
M_STOP = S(pelvis=(0.0, -10.0, 10.0), yaw=4, twist=4, lean=8, lfoot=(8.0, 22.0), rfoot=(-8.0, -8.0))
M_HOLD = S(pelvis=(0.0, -5.0, 6.0), yaw=0, lean=2, lfoot=(8.0, 20.0), rfoot=(-8.0, -6.0), head=(0.0, 20.0))
M_REST = S(pelvis=(0.0, -2.0, 5.0), yaw=0, lean=1, lfoot=(8.0, 14.0), rfoot=(-7.5, -4.0))
LOW_OUT = ((-24.0, 62.0, 12.0), (-0.6, -0.35, 0.7))        # bras droit legerement ecarte, lame basse
HAND_UP, HAND_CLOSED = (16.0, 96.0, 26.0), (14.0, 88.0, 24.0)
MAITRE_CUT, MAITRE_DASH, MAITRE_RAISE, MAITRE_CLOSE, MAITRE_CLICK = 12, (4, 16), 30, 68, None


def maitre_posture():
    keys, errs = [], []
    p, e, init = grip(M_A)
    keys += [(0, p), (18, p)]; errs.append(e)
    p, e, init = grip(M_B, init=init)                      # les epaules se relachent
    keys.append((42, p)); errs.append(e)
    return keys, 42, errs


def maitre_ruee():
    global MAITRE_CLICK
    keys, errs = [], []
    p, e, init = grip(M_B)
    keys.append((0, p)); errs.append(e)
    init = draw_cut(keys, errs, M_GO, M_RUN, M_RUN, 4, 8, 12, 16, init)
    p, e, init = blade(M_STOP, A.SAYA_BACK, LOW_OUT[0], LOW_OUT[1], (-0.7, 0.0, -0.6), init)      # il freine, le genou absorbe
    keys.append((22, p)); errs.append(e)
    p, e, init = blade(M_HOLD, HAND_UP, LOW_OUT[0], LOW_OUT[1], (-0.7, 0.0, -0.6), init)          # la main gauche se leve
    keys.append((MAITRE_RAISE, p)); errs.append(e)
    p, e, init = blade(W(M_HOLD, pelvis=(0.0, -5.3, 6.0)), PA.off(HAND_UP, (0, 0.6, 0)), LOW_OUT[0], LOW_OUT[1], (-0.7, 0.0, -0.6), init)
    keys.append((62, p)); errs.append(e)
    p, e, init = blade(M_HOLD, HAND_CLOSED, LOW_OUT[0], LOW_OUT[1], (-0.7, 0.0, -0.6), init)      # geste de fermeture
    keys.append((MAITRE_CLOSE, p)); errs.append(e)
    keys.append((78, p))
    MAITRE_CLICK, end = sheathe(M_REST, 78, (12, 10, 8, 6, 10), init, keys, errs)
    return keys, end, errs


# ---------------------------------------------------------------------------------------------------------------------
# 5. Grand Maitre — Pluie de lames celestes
# ---------------------------------------------------------------------------------------------------------------------
GM_A = S(pelvis=(0.0, -2.0, 0.0), yaw=-4, lfoot=(9.0, 6.0), rfoot=(-9.0, -4.0), head=(-6.0, 0.0))
GM_B = S(pelvis=(0.0, -3.0, 0.0), yaw=-4, lfoot=(9.0, 6.0), rfoot=(-9.0, -4.0), head=(-14.0, 0.0))
GM_C = S(pelvis=(0.0, -3.0, 0.0), yaw=6, lfoot=(10.5, 7.0), rfoot=(-9.0, -4.0), head=(-14.0, 0.0))
GM_END = S(pelvis=(0.0, -2.0, 0.0), yaw=2, lfoot=(10.5, 7.0), rfoot=(-9.0, -4.0), head=(-10.0, 0.0))
RAISED = ((-4.0, 86.0, 18.0), (0.02, 1.0, 0.12))          # lame levee devant le torse, pointe vers le ciel
LOWERED = ((-6.0, 64.0, 28.0), (0.0, -0.6, 0.8))
GM_SLIDE = 20.0                                             # quelques dizaines de centimetres
GM_CLICK = None


def gm_ouverture():
    keys, errs = [], []
    p, e, init = grip(GM_A)
    keys += [(0, p), (18, p)]; errs.append(e)
    p, e, init = grip(GM_B, init=init)                      # la tete se releve vers le ciel
    keys.append((39, p)); errs.append(e)
    p, e, init = grip(GM_C, GM_SLIDE, init=init)            # degainage partiel, puis la lame reste ainsi
    keys.append((54, p)); errs.append(e)
    return keys, 54, errs


def gm_commande():
    keys, errs = [], []
    p, e, init = grip(GM_C, GM_SLIDE)
    keys.append((0, p)); errs.append(e)
    p, e, init = blade(GM_C, A.SAYA_BACK, EXIT[0], (0.6, 0.3, 0.75), (-0.75, 0.0, 0.6), init)
    keys.append((5, p)); errs.append(e)
    p, e, init = blade(GM_C, (10.0, 76.0, 18.0), RAISED[0], RAISED[1], (0.0, 0.0, 1.0), init)    # main gauche ouverte
    keys.append((12, p)); errs.append(e)
    keys.append((30, p))
    return keys, 30, errs


def gm_chute():
    global GM_CLICK
    keys, errs = [], []
    p, e, init = blade(GM_C, (10.0, 76.0, 18.0), RAISED[0], RAISED[1], (0.0, 0.0, 1.0), None)
    keys.append((0, p)); errs.append(e)
    p, e, init = blade(GM_C, A.SAYA_BACK, LOWERED[0], LOWERED[1], (0.0, -0.8, -0.6), init)       # abaisse brusquement
    keys.append((5, p)); errs.append(e)
    keys.append((40, p))
    p, e, init = blade(GM_END, A.SAYA_BACK, LOWERED[0], LOWERED[1], (0.0, -0.8, -0.6), init)     # le menton se releve
    keys.append((52, p)); errs.append(e)
    GM_CLICK, end = sheathe(W(GM_END, head=(0.0, 0.0)), 52, (10, 10, 8, 6, 10), init, keys, errs)
    return keys, end, errs


# ---------------------------------------------------------------------------------------------------------------------
# 6. Saint — Mille reflets du sabre (presque aucun mouvement)
# ---------------------------------------------------------------------------------------------------------------------
SA_A = S(pelvis=(0.0, -0.5, 0.0), yaw=-3, lfoot=(5.5, 2.0), rfoot=(-5.5, -2.0))
SA_B = S(pelvis=(0.0, -0.8, 0.0), yaw=-3, lfoot=(5.5, 2.0), rfoot=(-5.5, -2.0))
SAINT_SLIDE = A.KOIGUCHI_SLIDE


def saint_ouverture():
    keys, errs = [], []
    p, e, init = grip(SA_A)
    keys += [(0, p), (21, p)]; errs.append(e)
    p, e, init = grip(SA_B, init=init)                      # respiration, l'aura monte
    keys.append((48, p)); errs.append(e)
    p, e, init = grip(SA_B, SAINT_SLIDE, init=init)         # quelques centimetres, arret net
    keys.append((60, p)); errs.append(e)
    keys.append((75, p))
    return keys, 75, errs


def saint_poignet():
    keys, errs = [], []
    p, e, init = grip(SA_B, SAINT_SLIDE)
    keys.append((0, p)); errs.append(e)
    p2, e, _ = grip(SA_B, SAINT_SLIDE + 2.5, init=init)     # tres leger mouvement du poignet
    keys += [(4, p2), (10, p)]; errs.append(e)
    keys.append((14, p))
    return keys, 14, errs


SAINT_CLICK = None


def saint_fin():
    global SAINT_CLICK
    keys, errs = [], []
    p, e, init = grip(SA_B, SAINT_SLIDE)
    keys.append((0, p)); errs.append(e)
    p, e, init = grip(SA_B, 1.0, init=init)                 # la lame rentre doucement
    keys.append((16, p)); errs.append(e)
    p, e, init = grip(SA_B, 0.0, init=init)                 # dernier centimetre
    keys.append((18, p)); errs.append(e)
    SAINT_CLICK = 18
    keys.append((34, rest(SA_B)))
    return keys, 34, errs


# ---------------------------------------------------------------------------------------------------------------------
# 7. Maitre Supreme — Jugement des mille lames
# ---------------------------------------------------------------------------------------------------------------------
SU_A = S(lfoot=(6.0, 0.0), rfoot=(-6.0, 0.0), head=(14.0, 0.0))
SU_B = S(pelvis=(0.0, -0.3, 0.0), lfoot=(6.0, 0.0), rfoot=(-6.0, 0.0), head=(12.0, 0.0))
SU_OPEN = S(pelvis=(0.0, -0.3, 0.0), lfoot=(6.0, 0.0), rfoot=(-6.0, 0.0), head=(4.0, 0.0))
SUPREME_OPEN, SUPREME_GRIP = (84, 114), 147
SUPREME_CLICK = None


def supreme_volonte():
    keys, errs = [], []
    p, e, init = grip(SU_A)
    keys += [(0, p), (27, p)]; errs.append(e)
    p, e, init = grip(SU_B, init=init)
    keys += [(57, p), (SUPREME_OPEN[0], p)]; errs.append(e)
    # il ouvre lentement les bras (la main droite quitte la poignee, la gauche ecarte le fourreau)
    p, e, xr = free_arms(SU_OPEN, (-40.0, 74.0, 14.0), (40.0, 74.0, 14.0))
    keys += [(SUPREME_OPEN[1], p), (132, p)]; errs.append(e)
    p, e, init = grip(SU_B, init=init)                     # la main droite revient sur la poignee
    keys += [(SUPREME_GRIP, p), (153, p)]; errs.append(e)
    return keys, 153, errs


def supreme_fin():
    global SUPREME_CLICK
    keys, errs = [], []
    p, e, init = grip(SU_B)
    keys.append((0, p)); errs.append(e)
    p, e, init = grip(SU_B, SAINT_SLIDE, init=init)         # quelques centimetres
    keys.append((10, p)); errs.append(e)
    p, e, init = grip(SU_B, 0.0, init=init)                 # repousse tres lentement, claquement
    keys.append((34, p)); errs.append(e)
    SUPREME_CLICK = 34
    p, e, init = grip(SU_A, 0.0, init=init)                 # il ferme les yeux
    keys.append((42, p)); errs.append(e)
    keys.append((58, rest(S(lfoot=(6.0, 0.0), rfoot=(-6.0, 0.0)))))
    return keys, 58, errs


# ---------------------------------------------------------------------------------------------------------------------
# Construction, trajectoires, ecriture
# ---------------------------------------------------------------------------------------------------------------------
# (nom, fonction, densification, en boucle, visage)
ANIMS = [("ExecApprentiPosture", apprenti_posture, 2, FACE_FOCUS), ("ExecApprentiCoupe", apprenti_coupe, 1, FACE_FOCUS),
         ("ExecDisciplePosture", disciple_posture, 2, FACE_FOCUS), ("ExecDiscipleCoupes", disciple_coupes, 1, FACE_FOCUS),
         ("ExecExpertPosture", expert_posture, 2, FACE_FOCUS), ("ExecExpertRuee", expert_ruee, 1, FACE_FOCUS),
         ("ExecMaitrePosture", maitre_posture, 2, FACE_FOCUS), ("ExecMaitreRuee", maitre_ruee, 1, FACE_FOCUS),
         ("ExecGMOuverture", gm_ouverture, 2, FACE_FOCUS), ("ExecGMCommande", gm_commande, 1, FACE_FOCUS),
         ("ExecGMChute", gm_chute, 1, FACE_FOCUS),
         ("ExecSaintOuverture", saint_ouverture, 2, FACE_CLOSED), ("ExecSaintPoignet", saint_poignet, 1, FACE_CLOSED),
         ("ExecSaintFin", saint_fin, 1, FACE_CLOSED),
         ("ExecSupremeVolonte", supreme_volonte, 2, FACE_CLOSED), ("ExecSupremeFin", supreme_fin, 1, FACE_CLOSED)]


def closed_eyes():
    """Visage : paupieres fermees (paupiere du haut allongee vers le bas, celle du bas vers le haut), sourcils baisses."""
    anim = A.empty_anim(60)
    n = anim["nodeAnimations"]
    for side in ("L", "R"):
        n[side + "-Eyelid-Top"] = {"position": [{"time": 0, "delta": {"x": 0, "y": -1, "z": 0}, "interpolationType": "smooth"}],
                                   "orientation": [], "shapeStretch": [{"time": 0, "delta": {"x": 1, "y": 12, "z": 1}, "interpolationType": "smooth"}],
                                   "shapeVisible": [], "shapeUvOffset": []}
        n[side + "-Eyelid-Bot"] = {"position": [{"time": 0, "delta": {"x": 0, "y": 1, "z": 0}, "interpolationType": "smooth"}],
                                   "orientation": [], "shapeStretch": [{"time": 0, "delta": {"x": 1, "y": 8, "z": 1}, "interpolationType": "smooth"}],
                                   "shapeVisible": [], "shapeUvOffset": []}
        n[side + "-Eyebrow"] = {"position": [{"time": 0, "delta": {"x": 0, "y": -0.4, "z": 0}, "interpolationType": "smooth"}],
                                "orientation": [], "shapeStretch": [], "shapeVisible": [], "shapeUvOffset": []}
    return anim


def trajectory(frames):
    """Pour chaque image : poignee, milieu et pointe de la lame, mains droite et gauche (repere du modele, unites du modele)."""
    out = []
    for t, pose in frames:
        w = P.solve(pose)
        pv, rr, _ = w["R-Attachment"]
        hrot = P.qn(K.qmul(rr, A.H_Q))
        o = P.add(pv, K.qrot(rr, A.H_POS))
        ax = K.qrot(hrot, (1.0, 0.0, 0.0))
        mid = tuple(o[i] + ax[i] * MID for i in range(3))
        tip = tuple(o[i] + ax[i] * TIP for i in range(3))
        lh = w["L-Attachment"][0]
        out.append([t] + [round(c, 1) for c in o + mid + tip + tuple(pv) + tuple(lh)])
    return out


def build():
    anims, traj, errors = {}, {}, {}
    for name, fn, step, face in ANIMS:
        keys, duration, errs = fn()
        anim, frames = finish(keys, duration, step)
        anims[name] = (anim, face)
        traj[name] = {"duration": duration, "frames": trajectory(frames)}
        errors[name] = errs
    events = {"ApprentiCut": APPRENTI_CUT, "ApprentiClick": APPRENTI_CLICK, "DiscipleCuts": list(DISCIPLE_CUTS),
              "DiscipleClick": DISCIPLE_CLICK, "ExpertCuts": list(EXPERT_CUTS), "ExpertDash": list(EXPERT_DASH),
              "ExpertClick": EXPERT_CLICK, "MaitreCut": MAITRE_CUT, "MaitreDash": list(MAITRE_DASH), "MaitreRaise": MAITRE_RAISE,
              "MaitreClose": MAITRE_CLOSE, "MaitreClick": MAITRE_CLICK, "GMClick": GM_CLICK, "SaintClick": SAINT_CLICK,
              "SupremeOpen": list(SUPREME_OPEN), "SupremeGrip": SUPREME_GRIP, "SupremeClick": SUPREME_CLICK}
    return anims, traj, events, errors


def add_to_sets(put, sets, built=None):
    """Ajoute les animations aux jeux donnes (appele par main et par tenryumaru_anims.build_sets)."""
    anims, traj, events, errors = built or build()
    put("Exec_Yeux_Fermes", closed_eyes())
    for name, (anim, face) in anims.items():
        path = put(name, anim)
        entry = {"ThirdPerson": path, "FirstPerson": "Characters/Animations/Items/Main_Handed/Tenryumaru/Fourreau/Idle_FPS_Rengainee.blockyanim",
                 "ThirdPersonFace": face, "KeepPreviousFirstPersonAnimation": True, "Speed": 1.0, "ClipsGeometry": True,
                 "BlendingDuration": 0.1 if name.endswith("Posture") or name.endswith("Ouverture") or name == "ExecSupremeVolonte" else 0.04,
                 "Looping": False}
        for s in sets:
            s["Animations"][name] = copy.deepcopy(entry)
    return traj, events, errors


def preview(anims, out_dir):
    """Planches de controle (face, trois quarts, profil) aux images clefs."""
    sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
    import png
    art = os.path.join(RES, "Common", "Items", "Weapons", "artefacts")
    blade_m = json.load(open(os.path.join(art, "Artefact_Sword_Tenryumaru.blockymodel")))
    saya_m = json.load(open(os.path.join(art, "Artefact_Tenryumaru_Fourreau_Vide.blockymodel")))
    tex = png.read(os.path.join(art, "Artefact_Sword_Tenryumaru.png"))[2]
    os.makedirs(out_dir, exist_ok=True)
    for name, (anim, _) in anims.items():
        d = anim["duration"]
        times = sorted({0, d // 4, d // 2, (3 * d) // 4, d})
        imgs = []
        for t in times:
            pose = P.sample(anim, t)
            for yaw, pitch in ((20, 10), (90, 5), (-150, 15)):
                imgs.append(P.render(pose, [(blade_m, tex), (saya_m, tex)], 200, yaw, pitch, fit=1.1))
        side = len(imgs[0])
        png.write(os.path.join(out_dir, name + ".png"), side * 3, side * len(times), P.sheet(imgs, 3))


def main():
    built = build()
    server = os.path.join(RES, "Server", "Item", "Animations")
    names = (A.SET_DRAWN, A.SET_DRAWN + "_Rapide", A.SET_SHEATHED)
    sets = [json.load(open(os.path.join(server, n + ".json"), encoding="utf-8")) for n in names]
    files = {}

    def put(name, anim):
        files[A.DST + name + ".blockyanim"] = anim
        return A.DST + name + ".blockyanim"

    traj, events, errors = add_to_sets(put, sets, built)
    for rel, anim in files.items():
        path = os.path.join(RES, "Common", rel)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            json.dump(anim, f, separators=(",", ":"))
    for n, data in zip(names, sets):
        with open(os.path.join(server, n + ".json"), "w", encoding="utf-8") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
    with open(os.path.join(RES, "eldanior", "execution_trajectoires.json"), "w", encoding="utf-8") as f:
        json.dump({"$Comment": "Genere par scripts/artefacts/execution_anims.py : trajectoire de la lame par image (60/s). "
                               "frames : [image, poignee xyz, milieu xyz, pointe xyz, main droite xyz, main gauche xyz], "
                               "repere du modele (devant +Z, gauche +X, haut +Y, 64 unites par bloc).",
                   "events": events, "anims": traj}, f, separators=(",", ":"))
    for k, v in errors.items():
        print("IK %-20s %s" % (k, " ".join("%.1f" % e for e in v)))
    print(len(files), "fichiers d'animation ecrits ; evenements :", events)
    if "--preview" in sys.argv:
        preview(built[0], sys.argv[sys.argv.index("--preview") + 1])


def preview_written(out_dir):
    """Planches depuis les fichiers deja ecrits (sans recalcul) : python3 execution_anims.py --preview-only DOSSIER"""
    anims = {}
    for name, *_ in ANIMS:
        anims[name] = (json.load(open(os.path.join(RES, "Common", A.DST + name + ".blockyanim"))), None)
    preview(anims, out_dir)


if __name__ == "__main__":
    if "--preview-only" in sys.argv:
        preview_written(sys.argv[sys.argv.index("--preview-only") + 1])
    else:
        main()
