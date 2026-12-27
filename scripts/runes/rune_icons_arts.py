"""Emblemes des arts martiaux (2026-12-19, scripts/runes/familles/arts.py) : une silhouette par technique, en distances
signees (< 0 a l'interieur), coordonnees [-1, 1], v vers le bas. Charge par rune_icons.py apres rune_icons_familles.py ;
reprend ses formes (griffes, mains, poings, ailes...).

Apercu : python3 scripts/runes/familles/apercu_emblemes.py arts <sortie.png>
"""
import math

import rune_icons_familles as F

_NEEDED = ("circle", "seg", "poly", "ring", "arc", "smin", "_rot", "_skull", "_heart", "_flame", "_bolt", "_figure",
           "_blade", "_oval", "_leaf", "_tendril")


def build(g):
    globals().update({k: g[k] for k in _NEEDED})
    return EMBLEMS


U, sub, inter, outline = F.U, F.sub, F.inter, F.outline


# ============================================================ formes communes
def pointing_hand(u, v, cx, cy, s, two=False):
    """Main qui pointe vers la droite : poing ferme, index (et majeur) tendus."""
    x, y = (u - cx) / s, (v - cy) / s
    fistd = smin(poly(x, y, [(-0.55, -0.22), (0.05, -0.22), (0.1, 0.3), (-0.5, 0.3)]), circle(x, y, -0.05, 0.05, 0.28), 0.1)
    idx = seg(x, y, 0.0, -0.12, 0.75, -0.12, 0.085)
    mid = seg(x, y, 0.0, 0.06, 0.62, 0.06, 0.08) if two else seg(x, y, 0.02, 0.08, 0.2, 0.12, 0.08)
    thumb = seg(x, y, -0.2, -0.22, 0.12, -0.32, 0.075)
    cuff = poly(x, y, [(-0.95, -0.15), (-0.5, -0.18), (-0.5, 0.26), (-0.95, 0.22)])
    return U(fistd, idx, mid, thumb, cuff) * s


def scales(u, v, cx, cy, s, rows=3):
    """Ecailles (gravure) : rangees de demi-cercles."""
    d = 9.0
    for r in range(rows):
        for k in range(-2, 3):
            x0 = cx + (k + (r % 2) * 0.5) * 0.28 * s
            y0 = cy + (r - 1) * 0.24 * s
            d = U(d, arc(u, v, x0, y0, 0.14 * s, 0.022, 0.2, math.pi - 0.2))
    return d


def mask(u, v, cx, cy, s):
    x, y = (u - cx) / s, (v - cy) / s
    face = _oval(x, y, 0, 0, 0.62, 0.82)
    eyes = U(_oval(*_rot(x + 0.25, y + 0.15, 0.35), 0, 0, 0.17, 0.08), _oval(*_rot(x - 0.25, y + 0.15, -0.35), 0, 0, 0.17, 0.08))
    mouth = _oval(x, y - 0.4, 0, 0, 0.22, 0.06)
    return sub(face, U(eyes, mouth)) * s


# ============================================================ A. Demon Celeste
def e_griffe_spectrale(u, v):
    return U(F.claws(u, v, 0.12, 0.05, 1.15, 3), F.crescent(u, v, -0.6, -0.55, 0.3, 0.14, 2.4))


def e_envol_demoniaque(u, v):
    return U(F.wing(u, v, -0.08, -0.05, 0.95, -1), F.wing(u, v, 0.08, -0.05, 0.95, 1), _figure(u, v, 0, 0.25, 0.75))


def e_hurlement_spectral(u, v):
    return U(_skull(u, v, -0.28, 0.0, 1.15), arc(u, v, -0.05, 0.05, 0.68, 0.06, -0.65, 0.65),
             arc(u, v, -0.05, 0.05, 0.92, 0.05, -0.5, 0.5))


def e_doigt_mort(u, v):
    return U(pointing_hand(u, v, -0.2, 0.05, 0.85, two=True), ring(u, v, 0.75, -0.05, 0.16, 0.04))


def e_oeil_vide(u, v):
    return U(F.eye(u, v, 0, 0, 1.15), arc(u, v, 0, 0, 0.88, 0.04, 0.4, 2.7), arc(u, v, 0, 0, 0.88, 0.04, -2.7, -0.4))


def e_toucher_devorant(u, v):
    tend = U(*[_tendril(u, v, [(x, -0.35), (x + 0.15, -0.65), (x - 0.05, -0.95)], 0.06, 0.015, 8) for x in (-0.25, -0.05, 0.15, 0.35)])
    return U(F.hand(u, v, 0.05, 0.3, 1.0), tend)


def e_nid_dragons(u, v):
    return U(F.wyvern(u, v, 0, 0.1, 0.9), F.wyvern(u, v, -0.62, -0.62, 0.35), F.wyvern(u, v, 0.62, -0.62, 0.35))


# ============================================================ B. Culte du Demon de Sang
def e_lames_sang(u, v):
    d = 9.0
    for a in (-0.62, 0.0, 0.62):
        x, y = _rot(u + 0.85, v, -a)
        d = U(d, F.crescent(x, y, 1.25, 0, 0.38, 0.2, math.pi))
    return U(d, circle(u, v, -0.85, 0.0, 0.12))


def e_paume_sanglante(u, v):
    return U(F.hand(u, v, -0.12, 0.12, 1.0), F.drop(u, v, 0.62, 0.35, 0.55))


def e_ombre_sang(u, v):
    return U(outline(_figure(u, v, -0.25, 0.05, 1.25), 0.05), F.drop(u, v, 0.55, 0.2, 0.75))


def e_sang_sauvage(u, v):
    return U(_heart(u, v, 0, 0.12, 0.85), F.rays(u, v, 0, 0.05, 0.72, 0.95, 8, 0.045, -math.pi / 2))


def e_moisson_sang(u, v):
    return U(F.fist(u, v, 0, 0.15, 0.95), F.drop(u, v, -0.68, -0.45, 0.4), F.drop(u, v, 0.68, -0.45, 0.4), F.drop(u, v, 0, -0.72, 0.4))


def e_avatar_sang(u, v):
    big = F.drop(u, v, 0, 0.12, 1.45)
    return sub(big, _figure(u, v, 0, 0.32, 0.62))


# ============================================================ C. Dragon d'Or
def e_griffe_devorante(u, v):
    hook = U(arc(u, v, 0.1, 0.1, 0.72, 0.07, 0.4, 2.9), poly(u, v, [(0.75, 0.2), (0.95, 0.55), (0.55, 0.5)]))
    return U(F.claws(-u, -v, 0.1, 0.25, 0.95, 3), hook)


def e_paume_revenant(u, v):
    return U(F.hand(u, v, -0.28, 0.25, 0.75), F.hand(u, v, 0.28, 0.25, 0.75), arc(u, v, 0, 0.0, 0.92, 0.05, -2.8, -0.35))


def e_rugissement_revenant(u, v):
    return U(_skull(u, v, 0, 0.2, 1.05), F.horn(u, v, -0.52, -0.5, 0.6), F.horn(-u, v, -0.52, -0.5, 0.6))


def e_ecailles_or(u, v):
    return F.shield(u, v, 0, 0.0, 1.35)


def e_ecailles_or_d(u, v):
    return scales(u, v, 0, 0.05, 1.0, 3)


def e_flamme_doree(u, v):
    return U(_flame(u, v, 0, 0.62, 1.3, 1.5), _flame(u, v, -0.58, 0.82, 0.55, 0.72), _flame(u, v, 0.58, 0.82, 0.55, 0.72))


def e_ancetre_dragon(u, v):
    return U(F.wing(u, v, -0.1, -0.1, 0.85, -1), F.wing(u, v, 0.1, -0.1, 0.85, 1), _figure(u, v, 0, 0.3, 0.8),
             F.crown(u, v, 0, -0.75, 0.42))


# ============================================================ D. Epee Celeste
def e_perce_barriere(u, v):
    return U(sub(F.shield(u, v, 0.35, 0.05, 0.95), seg(u, v, 0.35, -0.6, 0.35, 0.7, 0.07)),
             F.sword(u, v, -0.6, 0.0, 0.95, 0.0, 0.085))


def e_brise_ciel(u, v):
    cracks = U(seg(u, v, -0.85, 0.72, 0.85, 0.72, 0.04), seg(u, v, 0, 0.72, -0.35, 0.95, 0.035), seg(u, v, 0, 0.72, 0.4, 0.95, 0.035))
    return U(F.sword(u, v, 0, -0.55, 0, 0.6, 0.1), cracks)


def e_neuf_formes(u, v):
    return U(F.sword(u, v, -0.45, 0.45, 0.5, -0.5, 0.075), *[circle(u, v, math.cos(k * 2 * math.pi / 9 - 1.2) * 0.85,
                                                                      math.sin(k * 2 * math.pi / 9 - 1.2) * 0.85, 0.075) for k in range(9)])


def e_envol_explosif(u, v):
    return U(F.sword(u, v, -0.3, 0.55, 0.45, -0.85, 0.085), arc(u, v, 0, 0.15, 0.62, 0.05, 1.0, math.pi), arc(u, v, 0, 0.15, 0.62, 0.05, -math.pi, -2.7), arc(u, v, 0, 0.15, 0.84, 0.04, 1.4, 3.1))


def e_deux_lunes(u, v):
    return U(F.crescent(u, v, -0.15, 0.05, 0.8, 0.42, -0.5), circle(u, v, 0.45, -0.42, 0.3))


def e_lame_voute(u, v):
    return U(F.sword(u, v, -0.75, 0.42, 0.85, 0.42, 0.09), arc(u, v, 0, 0.42, 0.85, 0.06, -math.pi + 0.15, -0.15),
             F.star(u, v, 0, -0.1, 0.2, 4, 0.4))


def e_sceau_espace(u, v):
    frame = U(outline(poly(u, v, [(-0.78, -0.78), (0.78, -0.78), (0.78, 0.78), (-0.78, 0.78)]), 0.05))
    return U(F.sword(u, v, 0, -0.55, 0, 0.5, 0.1), frame, seg(u, v, -0.6, 0.52, 0.6, 0.52, 0.04))


# ============================================================ E. Qilin
def e_pied_qilin(u, v):
    x, y = _rot(u, v, -0.6)
    return U(F.footprint(x, y, 0.05, 0.05, 1.25), arc(u, v, 0, 0.0, 0.9, 0.05, -2.8, -1.3), arc(u, v, 0, 0.0, 0.9, 0.05, -0.9, 0.9))


def e_poing_qilin(u, v):
    cracks = U(seg(u, v, -0.9, 0.78, 0.9, 0.78, 0.04), seg(u, v, -0.15, 0.78, -0.5, 0.98, 0.03), seg(u, v, 0.15, 0.78, 0.55, 0.98, 0.03))
    return U(F.fist(u, v, 0, -0.05, 1.15), cracks)


# ============================================================ F. Tonnerre
def e_doigt_tonnerre(u, v):
    return U(pointing_hand(u, v, -0.35, 0.3, 0.75), _bolt(u, v, 0.25, 0.15, 0.85, -0.85, 0.06, 3, 0.15))


def e_balayage_tempete(u, v):
    return U(arc(u, v, 0, 0, 0.75, 0.09, -math.pi, -0.55), arc(u, v, 0, 0, 0.75, 0.09, 0.55, math.pi), _bolt(u, v, -0.25, -0.75, 0.2, 0.75, 0.08, 3, 0.18))


def e_embrasement_pourpre(u, v):
    orb = sub(circle(u, v, 0.25, -0.2, 0.6), _bolt(u, v, 0.08, -0.7, 0.42, 0.3, 0.07, 2, 0.12))
    return U(orb, seg(u, v, -0.95, 0.15, -0.45, -0.05, 0.05), seg(u, v, -0.9, 0.55, -0.35, 0.25, 0.06), seg(u, v, -0.55, 0.85, -0.1, 0.48, 0.05))


def e_foudre_pourpre(u, v):
    return U(F.fist(u, v, 0, -0.25, 0.9), _bolt(u, v, -0.45, 0.25, -0.2, 0.95, 0.045, 2, 0.1), _bolt(u, v, 0.45, 0.25, 0.2, 0.95, 0.045, 2, 0.1))


def e_phenix_devoreur(u, v):
    return U(F.bird(u, v, 0.1, -0.1, 1.05), _bolt(u, v, -0.95, 0.85, -0.15, 0.25, 0.05, 2, 0.1))


# ============================================================ G. Ame
def e_main_fantome(u, v):
    trail = _tendril(u, v, [(0.0, 0.55), (0.35, 0.75), (0.85, 0.65)], 0.1, 0.02, 10)
    return U(outline(F.hand(u, v, -0.1, -0.05, 1.05), 0.05), trail)


def e_visage_demon(u, v):
    crack = U(seg(u, v, 0.05, -0.9, -0.1, -0.35, 0.03), seg(u, v, -0.1, -0.35, 0.12, 0.1, 0.03))
    return sub(mask(u, v, 0, 0, 1.1), crack)


# ============================================================ H. Pas et formations
def e_mille_reflets(u, v):
    ghosts = U(outline(_figure(u, v, -0.55, 0.0, 1.05), 0.03), outline(_figure(u, v, -0.15, 0.0, 1.05), 0.03))
    speed = U(seg(u, v, -0.95, 0.75, -0.35, 0.75, 0.03), seg(u, v, -0.95, -0.2, -0.65, -0.2, 0.025))
    return U(_figure(u, v, 0.4, 0.0, 1.1), ghosts, speed)


def e_voile_fleurs(u, v):
    flower = U(*[_oval(*_rot(u - math.cos(a) * 0.3, v + 0.1 - math.sin(a) * 0.3, -a - math.pi / 2), 0, 0, 0.2, 0.32)
                 for a in [k * 2 * math.pi / 5 - math.pi / 2 for k in range(5)]])
    return U(sub(flower, circle(u, v, 0, -0.1, 0.1)), _leaf(u, v, -0.7, 0.65, 0.6, 0.35), _leaf(u, v, 0.7, 0.55, -0.6, 0.3))


def e_quatre_points(u, v):
    pts = U(*[F.fist(u, v, math.cos(a) * 0.68, math.sin(a) * 0.68, 0.38) for a in (0, math.pi / 2, math.pi, 3 * math.pi / 2)])
    return U(pts, F.star(u, v, 0, 0, 0.3, 4, 0.35, -math.pi / 4))


EMBLEMS = {
    "GriffeSpectrale": e_griffe_spectrale, "EnvolDemoniaque": e_envol_demoniaque, "HurlementSpectral": e_hurlement_spectral,
    "DoigtMort": e_doigt_mort, "OeilVide": e_oeil_vide, "ToucherDevorant": e_toucher_devorant, "NidDragons": e_nid_dragons,
    "LamesSang": e_lames_sang, "PaumeSanglante": e_paume_sanglante, "OmbreSang": e_ombre_sang, "SangSauvage": e_sang_sauvage,
    "MoissonSang": e_moisson_sang, "AvatarSang": e_avatar_sang,
    "GriffeDevorante": e_griffe_devorante, "PaumeRevenant": e_paume_revenant, "RugissementRevenant": e_rugissement_revenant,
    "EcaillesOr": e_ecailles_or, "FlammeDoree": e_flamme_doree, "AncetreDragon": e_ancetre_dragon,
    "PerceBarriere": e_perce_barriere, "BriseCiel": e_brise_ciel, "NeufFormes": e_neuf_formes, "EnvolExplosif": e_envol_explosif,
    "DeuxLunes": e_deux_lunes, "LameVoute": e_lame_voute, "SceauEspace": e_sceau_espace,
    "PiedQilin": e_pied_qilin, "PoingQilin": e_poing_qilin,
    "DoigtTonnerre": e_doigt_tonnerre, "BalayageTempete": e_balayage_tempete, "EmbrasementPourpre": e_embrasement_pourpre,
    "FoudrePourpre": e_foudre_pourpre, "PhenixDevoreur": e_phenix_devoreur,
    "MainFantome": e_main_fantome, "VisageDemon": e_visage_demon,
    "MilleReflets": e_mille_reflets, "VoileFleurs": e_voile_fleurs, "QuatrePoints": e_quatre_points,
}

DETAILS = {"EcaillesOr": e_ecailles_or_d}
