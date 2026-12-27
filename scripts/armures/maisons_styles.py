"""Tenues des maisons nobles : une identite propre par maison (2026-12-16, docs/plan-familles.md, tableau « Refonte »).

OUTFITS[maison][tenue] = {"Head": (construction, nom, description), "Chest": ..., "Hands": ..., "Legs": ..., "helm": bool}
Chaque construction renvoie (modele, noeuds). Les pieces viennent de maisons_kit.py.
"""
import maisons_kit as K
from maisons_kit import (box, octa, quad, rod, plank, sym, yaw, tilt, roll, qm, shade, mix, rect, disc, D,
                         fabric, brocade, hemmed, quilted, parti, lamellar, decorate, motif_band, motif_band_v, motif,
                         plate_paint, metal_paint, fur_paint, leather_paint, gem_paint, bone_paint, glow_paint, ermine_paint,
                         Plate, head, new_model, arm_piece, thigh_piece, body, hands_chain)

# ---------------------------------------------------------------------------------------------------------------------
# Maisons
# ---------------------------------------------------------------------------------------------------------------------
H_ = K.House
HOUSES = {
    "Eldanior": H_("Eldanior", ((74, 36, 120), (128, 74, 184), (30, 12, 54)), K.IVORY_SILK, K.STEEL_BLANC, K.GOLD, K.WHITE_FUR, K.AMETHYST,
                   "soleil", "Arald", "la maison royale, gardienne de la Couronne d'Aube"),
    "Runkandel": H_("Runkandel", ((128, 18, 30), (186, 44, 52), (70, 8, 16)), K.BLACK_CLOTH, K.STEEL_POLI, K.GOLD, K.DARK_FUR, K.RUBY,
                    "ecaille", "Vorn", "les tueurs de dragons"),
    "Zippel": H_("Zippel", ((30, 36, 100), (72, 88, 176), (12, 14, 46)), ((150, 170, 214), (214, 226, 248), (78, 94, 140)), K.STEEL_BLEUI, K.SILVER,
                 K.GREY_FUR, K.CRYSTAL, "etoile", "Thalion", "les arcanistes des Sources"),
    "Valmontis": H_("Valmontis", ((24, 96, 66), (60, 156, 112), (8, 44, 30)), ((140, 26, 40), (196, 60, 70), (70, 10, 18)), K.STEEL_POLI, K.GOLD,
                    K.SABLE, K.EMERALD, "grenade", "Mercurio", "la plus puissante dynastie marchande"),
    "Ironveil": H_("Ironveil", ((70, 78, 92), (120, 130, 148), (30, 34, 42)), ((40, 44, 52), (84, 90, 104), (16, 18, 22)), K.STEEL_FER, K.SILVER,
                   K.GREY_FUR, K.SAPPHIRE, "tour", "Aldric", "le Voile de Fer, fidèles des Runkandel"),
    "Warbane": H_("Warbane", ((96, 30, 22), (150, 62, 44), (44, 12, 8)), K.BLACK_CLOTH, K.STEEL_NOIR, K.BRONZE, K.BEAR, K.RUBY,
                  "crocs", "Grath", "les berserkers vassaux des Runkandel"),
    "Frostguard": H_("Frostguard", ((82, 142, 186), (156, 204, 230), (32, 70, 102)), K.IVORY_SILK, K.STEEL_GIVRE, K.SILVER, K.WHITE_FUR, K.ICE,
                     "flocon", "Kaelen", "les mages-boucliers du givre"),
    "Spellweave": H_("Spellweave", ((92, 38, 134), (150, 92, 196), (40, 14, 64)), ((178, 70, 140), (230, 146, 200), (92, 24, 70)),
                     ((150, 142, 178), (70, 62, 98), (224, 216, 244)), K.SILVER, K.GREY_FUR, K.AMETHYST, "entrelacs", "Seraphina",
                     "les tisserands d'arcane"),
    "Goldcrest": H_("Goldcrest", ((34, 30, 28), (84, 76, 68), (12, 10, 10)), ((176, 124, 40), (228, 178, 84), (96, 62, 14)), K.STEEL_DORE, K.GOLD,
                    K.SABLE, K.TOPAZ, "piece", "Aurelius", "les banquiers de la Grande Banque"),
    "Silkroad": H_("Silkroad", ((20, 104, 112), (62, 166, 170), (6, 46, 52)), ((210, 140, 40), (246, 196, 100), (120, 70, 14)), K.STEEL_POLI, K.GOLD,
                   K.SABLE, ((30, 170, 160), (180, 255, 240)), "vague", "Isara", "les maîtres caravaniers"),
}
SET_ORDER = ("Recrue", "Chevalier", "ChevalierRoyal", "Mage", "Noble", "Patriarche")
HOUSES["Eldanior"].sets = SET_ORDER[:5]                  # Patriarche = armure du Roi (gen_roi.py)
HOUSES["Runkandel"].sets = ("Chevalier", "Mage", "Noble")   # Recrue, Chevalier royal, Patriarche : gen_runkandel.py
for _h in HOUSES.values():
    _h.sets = _h.sets or SET_ORDER


# ---------------------------------------------------------------------------------------------------------------------
# Assembleurs
# ---------------------------------------------------------------------------------------------------------------------
TORSO, BELLY, PELVIS = (31.5, 24.5, 24), (29.5, 15.5, 23), (29, 13, 22.5)


def cloth_body(m, torso, arm, thigh_kids, belly=None, pelvis=None, chest_x=(), belly_x=(), pelvis_x=(), arm_l=None, thigh_l=None,
               torso_size=TORSO):
    """Corps d'etoffe : torse, ventre, bassin, bras (upper, lower), cuisses."""
    chest = octa(m, "Torse", (0, 0, 0), torso_size, torso, 3.75) + list(chest_x)
    bel = octa(m, "Ventre", (0, 1, 0), BELLY, belly or torso, 4) + list(belly_x)
    pel = octa(m, "Hanches", (0, -0.5, 0), PELVIS, pelvis or belly or torso, 3.25) + list(pelvis_x)
    a = arm_piece(m, *arm)
    al = arm_piece(m, *arm_l) if arm_l else None
    t = thigh_piece(m, thigh_kids)
    tl = thigh_piece(m, thigh_l) if thigh_l is not None else None
    return m, body(m, pel, bel, chest, a, t, arm_l=al, thigh_l=tl)


def plate_body(m, p, shoulder, thigh_kids=None, chest_x=(), belly_x=(), pelvis_x=(), shoulder_l=None, boxy=False, chest_paint=None,
               belly_paint=None, pelvis_paint=None, lower_extra=(), besagew=True, lance=False):
    """Corps de harnois : cuirasse (boxy = kastenbrust), pansiere, braconniere, bras d'acier.
    besagew : rondelles d'aisselle ; lance : arret de cuirasse sur le flanc droit."""
    arm = K.rk.plate_arm(m, p, shoulder, lower_extra)
    arm_l = K.rk.plate_arm(m, p, shoulder_l, lower_extra) if shoulder_l else None
    if boxy:
        chest = octa(m, "Cuirasse", (0, 0.5, 0.5), (33, 25.5, 26), chest_paint or p.chest, 2.25)
        chest.append(box(m, "Cuirasse_Arete", (0, 0.5, 13.75), (2, 24.5, 1), p.trim))
    else:
        chest = octa(m, "Cuirasse", (0, 0, 0), (32, 24.5, 25), chest_paint or p.chest, 4.25, corners=p.fluted)
    chest += octa(m, "Gorgerin", (0, 13.4, -0.5), (21.5, 3, 21), p.lames2, 4.5)
    chest += octa(m, "Gorgerin_Haut", (0, 15.75, -0.5), (19, 2, 18.5), p.trim, 4.5)
    if besagew:
        chest += K.besagews(m, p.frieze, p.trim, p.gold, z=13.4 if boxy else 12.9)
    if lance:
        chest += K.lance_rest(m, p.trim, z=13.75 if boxy else 13.0)
    chest += list(chest_x)
    belly = octa(m, "Pansiere", (0, 1, 0), (29.5, 16, 23.5), belly_paint or p.lames, 4.5) + list(belly_x)
    pelvis = octa(m, "Hanches", (0, -0.5, 0), (29, 13, 22), pelvis_paint or p.mail, 3.25)
    if pelvis_paint is None:
        pelvis += octa(m, "Braconniere_0", (0, 3.25, 0), (30.5, 4.5, 24), p.trim, 4.25, bottom=False)
        pelvis += octa(m, "Braconniere_1", (0, -0.75, 0), (31.5, 3.5, 25), p.trim, 4.5, bottom=False)
    pelvis += list(pelvis_x)
    thigh = thigh_piece(m, thigh_kids if thigh_kids is not None else tassets(m, p))
    return m, body(m, pelvis, belly, chest, arm, thigh, arm_l=arm_l)


def tassets(m, p, paint=None):
    return [box(m, "R-Tassette_Haut", (-1, 2.75, 0.5), (15, 7, 18), paint or p.trim), box(m, "R-Tassette_Bas", (-1, -2.25, 0.5), (14, 5.5, 17), p.lames2)]


def front_panel(m, img, y_top=-1, z=11.9, name="Pan_Devant"):
    """Pan d'etoffe qui pend du bassin (tabard, tablier, devant de robe)."""
    return quad(m, name, (0, y_top - len(img) / float(D) / 2.0, z), img)


def robe(m, paint, only, **kw):
    """Robe a pans comme celles du jeu : etages (0, 1) dans le Torse, (2,) dans les Jambieres, meme peinture des deux cotes."""
    return K.panel_skirt(m, paint, K.ROBE_ROWS, only, **kw)


def tunic(m, paint, rows=None, **kw):
    """Tunique, jupon ou cotte a pans jusqu'au genou (Torse seul)."""
    return K.panel_skirt(m, paint, rows or K.TUNIC_ROWS, None, **kw)


PLATE_SKIRT = dict(x=15.9, z=12.6, top=-4.0)          # pans portes sur une braconniere ou un jupon d'acier


def tabard_panels(m, img, back=None, z=12.1, rows=None, name="Tabard"):
    """Tabard a pans devant et dos : l'image du tabard (armes, pointe) etiree sur deux etages evases."""
    half = len(img[0]) / float(D) / 2.0
    return K.panel_skirt(m, K.image_paint(img), rows or K.TUNIC_ROWS, None, z=z, faces=("front", "back"),
                         back_paint=K.image_paint(back) if back else None, widths={"front": half, "back": half}, name=name)


def chest_quad(m, img, y, z=12.6, x=0.0, name="Plaque"):
    return quad(m, name, (x, y, z), img)


def emblem_img(H, kind=None, size=8):
    """Motif de la maison seul, en metal, pour broches et plaques."""
    px = int(size * D)
    img = K.blason.layer(px, px)
    motif(img, kind or H.motif, px / 2.0, px / 2.0, px * 0.44, H.metal[0], H.metal[2])
    return K.harden(img)


def disc_img(H, size, inner=None):
    return K.mirror_disc(H.metal, H.steel, inner or H.motif, size)


def robe_arms(m, outer, inner=None, cuff=None, bell=True, hanging=None, puff=None):
    return K.sleeve(m, outer, cuff=cuff, bell=bell, hanging=hanging, puff=puff, lower_paint=inner)


def hem_paint(c, H, bottom=12, motif_field=0, kind=None):
    return K.hemmed(c, H.metal[0], kind or H.motif, bottom=bottom, motif_field=motif_field)


def front_band(base, H, ground, width=10, kind=None):
    """Bande brodee au milieu du devant (devant de robe, caftan)."""
    return decorate(base, front=lambda img, w, h: motif_band_v(img, w / 2.0 - width * 2, w / 2.0 + width * 2, ground, H.metal[0], kind or H.motif))


def buttons(base, H, step=9, frogs=False):
    """Boutonnage du devant (caftan, pourpoint), brandebourgs si frogs."""
    m_, s, b = H.metal

    def orn(img, w, h):
        for y in range(5, h - 3, step):
            if frogs:
                rect(img, w / 2.0 - 9, y, w / 2.0 + 9, y + 2, m_)
                disc(img, w / 2.0 - 9, y + 1, 1.6, b)
                disc(img, w / 2.0 + 9, y + 1, 1.6, b)
            else:
                disc(img, w / 2.0, y, 1.8, s)
                disc(img, w / 2.0 - 0.4, y - 0.4, 1.1, b)
    return decorate(base, front=orn)


def crossover(base, H, trim):
    """Devant croise (caftan, kimono de voyage) : pan oblique borde de metal."""
    def orn(img, w, h):
        for y in range(h):
            x = int(w * 0.3 + (w * 0.42) * y / float(h))
            rect(img, x - 1, y, x + 3, y + 1, trim)
    return decorate(base, front=orn)


def straps(base, color, buckle):
    """Sangles croisees sur la poitrine (cuir de berserker)."""
    def orn(img, w, h):
        for t in range(h):
            for s in (1, -1):
                x = w / 2.0 + s * (w * 0.45 - w * 0.9 * t / float(h))
                rect(img, x - 3, t, x + 3, t + 1, color)
        disc(img, w / 2.0, h / 2.0, 3, buckle)
    return decorate(base, front=orn)


def rivets(base, color, step=11):
    def orn(img, w, h, face):
        for j, y in enumerate(range(6, h, step)):
            for x in range(5 + (j % 2) * (step // 2), w, step):
                disc(img, x + 0.5, y + 0.5, 1.5, color)
    return decorate(base, any_side=orn)


def ember(c, glow=(255, 120, 30)):
    """Etoffe sombre dont l'ourlet rougeoie comme une braise."""
    base = fabric(c)

    def paint(face, w, h, seed):
        img = base(face, w, h, seed)
        if face not in ("top", "bottom"):
            for y in range(h):
                t = max(0.0, (y / float(h) - 0.6) / 0.4)
                for x in range(w):
                    n = K.noise(x * 0.3 + seed, y * 0.2)
                    k = t * (0.6 + 0.6 * n)
                    if k > 0.05:
                        img[y][x][:3] = list(mix(img[y][x][:3], glow, min(1.0, k)))
        return img
    return paint


def stone(c=((96, 98, 104), (50, 52, 58), (150, 152, 160))):
    """Ardoise taillee : dalles a joints sombres."""
    g, d, l = c

    def paint(face, w, h, seed):
        img = K.canvas(w, h, g)
        for y in range(h):
            for x in range(w):
                k = 0.5 + 0.35 * K.fbm(x * 0.12 + seed, y * 0.12)
                img[y][x][:3] = list(mix(d, l, k))
                if y % 10 == 0 or (x + (y // 10) * 7) % 16 == 0:
                    img[y][x][:3] = list(shade(d, 0.6))
        return K.finish(img, face, edges=False)
    return paint


def wing_img(H, w_u=26, h_u=34):
    """Demi-cape en aile de dragon : membrane tendue entre trois doigts."""
    W, Hh = int(w_u * D), int(h_u * D)
    g, l, d = H.cloth
    img = fabric(H.accent)("front", W, Hh, 4)
    pts = [(0.0, 0.0), (1.0, 0.0), (0.96, 0.62), (0.78, 0.5), (0.64, 0.92), (0.44, 0.72), (0.26, 1.0), (0.12, 0.74), (0.0, 0.86)]
    mask = K.blason.layer(W, Hh)
    K.blason.fill(mask, [(x * W, y * Hh) for x, y in pts], (255, 255, 255))
    for y in range(Hh):
        for x in range(W):
            if not mask[y][x][3]:
                img[y][x][3] = 0
            else:
                img[y][x][3] = 255
                img[y][x][:3] = list(mix(img[y][x][:3], g, 0.35 + 0.3 * y / float(Hh)))
    for fx, fy in ((0.96, 0.62), (0.64, 0.92), (0.26, 1.0)):
        K.stroke(img, [(W * 0.05, 1), (fx * W, fy * Hh - 1)], H.metal[1], 0.9)
    return img


def fin_img(H, w_u=26, h_u=8):
    """Crete d'ailerons de dragon : piques decoupees, liseré d'or."""
    W, Hh = int(w_u * D), int(h_u * D)
    img = K.blason.layer(W, Hh)
    g, l, d = H.cloth
    for x in range(W):
        u = (x + 0.5) / W
        top = Hh * (0.15 + 0.6 * abs(((u * 5) % 1) - 0.5) * 2) * (0.4 + 0.6 * (1 - abs(u - 0.4)))
        for y in range(Hh):
            if y >= top:
                img[y][x] = list(H.metal[0] if y < top + 2 else mix(d, g, y / float(Hh))) + [255]
    return K.harden(img)


def griffin_img(H, w_u=18, h_u=16):
    """Cimier au griffon (silhouette d'or)."""
    W, Hh = int(w_u * D), int(h_u * D)
    img = K.blason.layer(W, Hh)
    pts = [(0.5, 1.0), (0.42, 0.62), (0.18, 0.7), (0.02, 0.3), (0.28, 0.42), (0.36, 0.2), (0.5, 0.0), (0.66, 0.16), (0.9, 0.12),
           (0.7, 0.3), (0.64, 0.5), (0.98, 0.42), (0.8, 0.74), (0.6, 0.66)]
    K.blason.fill(img, [(x * W, y * Hh) for x, y in pts], H.metal[0])
    for y in range(Hh):
        for x in range(W):
            if img[y][x][3]:
                img[y][x][:3] = list(mix(H.metal[2], H.metal[1], abs((x + 0.5) / W - 0.4) * 2))
    return K.harden(img)


def collar_img(H, w_u=34, h_u=14, paint=None):
    """Col monte en eventail (arcaniste) : pan decoupe en arc derriere la tete."""
    W, Hh = int(w_u * D), int(h_u * D)
    img = (paint or fabric(H.accent))("front", W, Hh, 5)
    for y in range(Hh):
        for x in range(W):
            u = (x + 0.5) / W * 2 - 1
            top = Hh * (0.05 + 0.7 * (1 - abs(u)) ** 0.6 * 0 + 0.7 * abs(u) ** 2)
            img[y][x][3] = 255 if y >= top else 0
            if y >= top and y < top + 3:
                img[y][x][:3] = list(H.metal[0])
    return K.harden(img)


# ---------------------------------------------------------------------------------------------------------------------
# Accessoires aux couleurs d'une maison (2026-12-16 : « plus de details »)
# ---------------------------------------------------------------------------------------------------------------------
def sword_of(m, H, sheath=None, metal=None, grip=None, **kw):
    """Epee au fourreau, hanche gauche (noeuds du bassin)."""
    return K.sword(m, sheath or leather_paint(K.DARK_LEATHER, stitch=H.metal[0]), metal_paint(metal or H.metal),
                   grip or leather_paint(K.LEATHER), **kw)


def dagger_of(m, H, sheath=None, metal=None, grip=None, **kw):
    """Dague, hanche droite (noeuds du bassin)."""
    return K.dagger(m, sheath or leather_paint(K.DARK_LEATHER, stitch=H.metal[0]), metal_paint(metal or H.metal),
                    grip or fabric(H.cloth), **kw)


def cover_of(H, c, kind=None):
    """Couverture de livre : cuir et motif de la maison en metal."""
    return decorate(leather_paint(c), front=lambda img, w, h: (rect(img, 1, 1, w - 1, 2, H.metal[0]), rect(img, 1, h - 2, w - 1, h - 1, H.metal[0]),
                                                              motif(img, kind or H.motif, w / 2.0, h / 2.0, min(w, h) * 0.32, H.metal[0], H.metal[2])))


def book_of(m, H, c, **kw):
    """Grimoire de ceinture (noeuds du ventre)."""
    return K.girdle_book(m, cover_of(H, c), metal_paint(H.metal), **kw)


def amulet_of(m, H, gem=None, **kw):
    return K.amulet(m, metal_paint(H.metal), metal_paint(H.metal), gem_paint(gem or H.gem), **kw)


def clasps_of(m, H, gem=None, **kw):
    return K.cape_clasps(m, metal_paint(H.metal), gem_paint(gem or H.gem), **kw)


def spurs_of(m, H, metal=None):
    return K.spurs(m, metal_paint(metal or H.metal))


def boot_straps(m, H, c=None, ys=(-6.5, -1.0), **kw):
    """Sangles bouclees sur les bottes (noeuds du mollet)."""
    return K.straps(m, leather_paint(c or K.DARK_LEATHER), metal_paint(H.metal), ys, w=12.6, d=15.1, x=0.0, z=0.0, **kw)


def purse_of(m, H, c=None, **kw):
    return K.purse(m, fabric(c or H.cloth), metal_paint(H.metal), **kw)


def glyphs_of(m, H, glow, **kw):
    return K.rune_orbit(m, K.glow_paint(glow[0], glow[1]), **kw)


def scale_rows(H, c):
    return K.rk.engraved_scales(c[0], H.metal[0], 12)


# ---------------------------------------------------------------------------------------------------------------------
# ELDANIOR : royaute de l'Aube (soleil), blanc, violet et or ; harnois gothique, astrologue, courtisan
# ---------------------------------------------------------------------------------------------------------------------
def eldanior(H):
    O = {}
    purple, white, gold = H.cloth, H.accent, H.metal
    sun = emblem_img(H, "soleil", 7)

    def rec_head():
        m = new_model("Head")
        p = Plate(H, K.STEEL_BLANC)
        kids = K.kettle_hat(m, p, brim_w=46)
        kids += K.mail_curtain(m, K.rk.mail(hem=gold[0]), y_top=2, h=18)
        kids.append(quad(m, "Soleil", (0, 11, 16.9), sun))
        return head(m, kids)

    def rec_chest():
        m = new_model("Chest")
        g = quilted(purple)
        arm = K.sleeve(m, quilted(white), cuff=metal_paint(gold))
        tab = K.tabard(H, 15, 27, paint=parti(purple, white, "soleil", gold[0]), tip=0.0)
        tab_b = K.tabard(H, 15, 27, paint=parti(white, purple), tip=0.0)
        chest_x = [chest_quad(m, K.tabard(H, 17, 22, paint=parti(purple, white, "soleil", gold[0]), tip=0.0), 0, 12.2, name="Tabard_Haut"),
                   chest_quad(m, K.tabard(H, 17, 22, paint=parti(white, purple), tip=0.0), 0, -12.2, name="Tabard_Haut_Dos")]
        chest_x += octa(m, "Col", (0, 13.4, -0.5), (21, 3, 21), quilted(white), 4.5)
        belly_x = K.belt(m, leather_paint(), metal_paint(gold))
        belly_x += K.pouch(m, leather_paint(), -10.5, -10, 12.4) + [box(m, "Bourse_Rabat", (-10.5, -7.5, 12.6), (5.5, 2, 3.25), metal_paint(gold))]
        pel_x = tunic(m, quilted(purple), name="Cotte") + tabard_panels(m, tab, tab_b)
        pel_x += sword_of(m, H, sheath=leather_paint(((70, 40, 96), (34, 16, 50), (120, 80, 150)), stitch=gold[0]))
        thigh = []
        return cloth_body(m, g, arm, thigh, chest_x=chest_x, belly_x=belly_x, pelvis_x=pel_x)

    def rec_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(), fabric(white), rings=(), extra=K.knuckles(m, metal_paint(K.SILVER)))

    def rec_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(white, kind="laine"), leather_paint(K.DARK_LEATHER), turn=fabric(purple), knee=plate_paint(K.STEEL_BLANC, gold[0], edge="bottom"),
                           calf_extra=boot_straps(m, H, ys=(-7.0, -2.0)))

    O["Recrue"] = {
        "Head": (rec_head, "Chapel de la Garde de l'Aube", "Tenue de Recrue Eldanior. Un chapel de fer blanc au large bord, frappé du soleil d'or, sur une coiffe de mailles."),
        "Chest": (rec_chest, "Gambeson de la Garde de l'Aube", "Tenue de Recrue Eldanior. Un gambeson matelassé violet et blanc sous le tabard mi-parti au soleil levant de la Couronne."),
        "Hands": (rec_hands, "Gants de la Garde de l'Aube", "Tenue de Recrue Eldanior. Des gants de cuir à manchette de lin blanc."),
        "Legs": (rec_legs, "Chausses de la Garde de l'Aube", "Tenue de Recrue Eldanior. Des chausses de laine blanche, des genouillères et des bottes à revers violet.")}

    def chev_head():
        m = new_model("Head")
        p = Plate(H, K.STEEL_BLANC, "gothique")
        kids = K.sallet(m, p)
        kids.append(quad(m, "Plumet", (0, 25, -10), K.plume_image(white, 28, 14, seed=5), yaw(-90)))
        kids.append(quad(m, "Soleil", (0, 13, 16.6), sun))
        return head(m, kids)

    def chev_chest():
        m = new_model("Chest")
        p = Plate(H, K.STEEL_BLANC, "gothique")
        sh = K.rk.pauldron(m, p, p.fluted)
        jupon = hem_paint(purple, H, 10)
        pel_x = octa(m, "Jupon", (0, -3, 0), (31.5, 8, 24.5), jupon, 4.25)
        pel_x += tunic(m, jupon, name="Jupon_Pan", **PLATE_SKIRT)
        thigh = []
        chest_x = [chest_quad(m, emblem_img(H, "soleil", 12), 2, 13.05, name="Soleil_Plastron")]
        belly_x = K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(gold), y=-6.5)
        pel_x += sword_of(m, H, sheath=leather_paint(((70, 40, 96), (34, 16, 50), (120, 80, 150)), stitch=gold[0]), metal=K.SILVER)
        pel_x += dagger_of(m, H, metal=K.SILVER)
        return plate_body(m, p, sh, thigh, chest_x, belly_x, pel_x, pelvis_paint=jupon, lance=True)

    def chev_hands():
        m = new_model("Hands")
        return m, K.plate_gauntlet(m, Plate(H, K.STEEL_BLANC, "gothique"), pointed=True)

    def chev_legs():
        m = new_model("Legs")
        return K.plate_legs(m, Plate(H, K.STEEL_BLANC, "gothique"), toe="poulaine", foot_extra=spurs_of(m, H))

    O["Chevalier"] = {
        "Head": (chev_head, "Salade de Chevalier de l'Aube", "Harnois de Chevalier Eldanior. Une salade gothique à longue queue et sa bavière, un plumet blanc et le soleil d'or au front."),
        "Chest": (chev_chest, "Harnois de Chevalier de l'Aube", "Harnois de Chevalier Eldanior. Un harnois blanc aux cannelures en éventail, le soleil gravé au plastron et le jupon violet de la Couronne."),
        "Hands": (chev_hands, "Gantelets de Chevalier de l'Aube", "Harnois de Chevalier Eldanior. Des gantelets gothiques à manchettes pointues."),
        "Legs": (chev_legs, "Jambières de Chevalier de l'Aube", "Harnois de Chevalier Eldanior. Des jambières cannelées et des solerets à la poulaine.")}

    def roy_head():
        m = new_model("Head")
        p = Plate(H, K.STEEL_BLANC, "royal")
        kids = K.armet(m, p)
        kids += K.crown_ring(m, gold, y=18.5, x=31, z=30, points="rayon", n=10, h=2.5)
        kids += K.halo(m, gold, size=46, y=14, z=-19.5)
        return head(m, kids)

    def roy_chest():
        m = new_model("Chest")
        p = Plate(H, K.STEEL_BLANC, "royal")
        sh = K.rk.pauldron(m, p, p.gold)
        cape_img = K.cape_image(H, 200, 300, 21, paint=brocade(purple, gold[0], "soleil"), arms_w=0, fur_edge=18, fur="hermine")
        chest_x = [chest_quad(m, emblem_img(H, "soleil", 15), 1, 12.9, name="Soleil_Plastron")]
        chest_x += octa(m, "Pelerine_Hermine", (0, 13.5, -1.5), (36, 6, 28.5), ermine_paint, 8, bottom=False)
        chest_x += K.cape(m, cape_img, 38, 50, length=56, z0=-15.6, flare=7)
        chest_x += clasps_of(m, H, y=10.5, x=10.5, z=13.2)
        pel_x = sword_of(m, H, sheath=fabric(purple), grip=fabric(white, kind="soie"))
        return plate_body(m, p, sh, None, chest_x, K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(gold), y=-6.5), pel_x, lance=True)

    def roy_hands():
        m = new_model("Hands")
        return m, K.plate_gauntlet(m, Plate(H, K.STEEL_BLANC, "royal"), pointed=True)

    def roy_legs():
        m = new_model("Legs")
        return K.plate_legs(m, Plate(H, K.STEEL_BLANC, "royal"), toe="poulaine", foot_extra=spurs_of(m, H))

    O["ChevalierRoyal"] = {
        "Head": (roy_head, "Heaume Rayonnant de la Couronne", "Harnois de Chevalier royal Eldanior. Un armet ceint d'une couronne à rayons, un halo d'or dressé derrière la tête : le soleil levant."),
        "Chest": (roy_chest, "Harnois de la Lame de la Couronne", "Harnois de Chevalier royal Eldanior. Une armure blanche frisée d'or, le grand soleil au plastron, une pèlerine et un manteau bordés d'hermine."),
        "Hands": (roy_hands, "Gantelets de la Lame de la Couronne", "Harnois de Chevalier royal Eldanior. Des gantelets frisés d'or aux manchettes pointues."),
        "Legs": (roy_legs, "Jambières de la Lame de la Couronne", "Harnois de Chevalier royal Eldanior. Des jambières frisées de soleils et des solerets à la poulaine.")}

    def mage_head():
        m = new_model("Head")
        silk = fabric(white, kind="soie")
        kids = octa(m, "Coiffe", (0, 10, 0), (35, 13, 35), silk, 8, top=False)
        kids += octa(m, "Coiffe_Haut", (0, 17, -0.5), (28, 1.5, 28), silk, 7, bottom=False)
        kids += K.rk.back_shell(m, silk, -6, 16, cut=6, x=17.5, z=17)
        kids += octa(m, "Diademe", (0, 9.5, 0), (36.5, 2.5, 36.5), metal_paint(gold), 8.25)
        kids += K.halo(m, gold, size=50, y=16, z=-18.5)
        kids.append(quad(m, "Soleil_Front", (0, 12.5, 18.4), emblem_img(H, "soleil", 8)))
        return head(m, kids)

    astro_hem = hem_paint(purple, H, 14)
    astro_under = front_band(fabric(white, kind="soie"), H, shade(white[1], 0.9), 6)

    def astro_robe(m, only):
        return robe(m, astro_hem, only, slit=8.0, under=astro_under, name="Robe")

    def mage_chest():
        m = new_model("Chest")
        robe = brocade(purple, gold[0], "soleil", 26, 0.4)
        under = astro_under
        arm = K.sleeve(m, robe, cuff=metal_paint(gold), bell=True, hanging=(hem_paint(purple, H, 10), 30), lower_paint=fabric(white, kind="soie"))
        stole_l = chest_quad(m, K.stole(H, 5, 42, shade(gold[1], 0.7)), -9, 13.1, x=-6.5, name="Etole_D")
        stole_r = chest_quad(m, K.stole(H, 5, 42, shade(gold[1], 0.7)), -9, 13.1, x=6.5, name="Etole_G")
        chest_x = [stole_l, stole_r, box(m, "Devant_Robe", (0, -1, 12.2), (9, 24, 0.75), under)]
        chest_x += octa(m, "Col", (0, 14.5, -0.75), (23, 4, 22.5), fabric(white, kind="soie"), 5)
        belly_x = K.belt(m, metal_paint(gold), gem_paint(H.gem), y=-6)
        belly_x.append(quad(m, "Astrolabe", (-14.6, -11, 6), disc_img(H, 9, "etoile"), yaw(-80)))
        belly_x += book_of(m, H, ((236, 230, 214), (170, 156, 130), (255, 252, 240)), x=9.5, y=-12.5, z=12.6)
        chest_x += amulet_of(m, H, top_y=13.5, y=2.0, z=13.45, w=7.0)
        chest_x += K.tassel(m, metal_paint(gold), -6.5, -12.5, 13.4, 3, "R-Gland_Etole") + K.tassel(m, metal_paint(gold), 6.5, -12.5, 13.4, 3, "L-Gland_Etole")
        chest_x += K.scroll_case(m, leather_paint(((70, 40, 96), (34, 16, 50), (120, 80, 150))), metal_paint(gold), x=7.5, y=-9.0, z=-13.6, length=16,
                                 tilt_deg=-35, name="Etui_Cartes")
        pel_x = astro_robe(m, (0, 1))
        return cloth_body(m, robe, arm, [], chest_x=chest_x, belly_x=belly_x, pelvis_x=pel_x)

    def mage_hands():
        m = new_model("Hands")
        return m, K.glove(m, fabric(white, kind="soie"), metal_paint(gold), cuff_h=6, flare=False, rings=((gem_paint(H.gem), 3.5), (metal_paint(gold), -1.5)))

    def mage_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(white, kind="soie"), fabric(white, kind="soie"), toe="chausson", waist_extra=astro_robe(m, (2,)))

    O["Mage"] = {
        "Head": (mage_head, "Coiffe de l'Astrologue royal", "Tenue de Mage Eldanior. Une coiffe de soie blanche ceinte d'or, et dressé derrière elle le disque du soleil levant."),
        "Chest": (mage_chest, "Robe de l'Astrologue royal", "Tenue de Mage Eldanior. Une robe de brocart violet semé de soleils, ouverte sur une sous-robe de soie blanche ; deux étoles d'or, des manches pendantes et l'astrolabe à la ceinture."),
        "Hands": (mage_hands, "Gants de l'Astrologue royal", "Tenue de Mage Eldanior. Des gants de soie blanche et les bagues de la cour."),
        "Legs": (mage_legs, "Bas de Robe de l'Astrologue royal", "Tenue de Mage Eldanior. Le bas de la robe brodé de soleils, sur des chaussons de soie.")}

    def nob_head():
        m = new_model("Head")
        kids = K.chaperon(m, brocade(purple, gold[0], "soleil", 20, 0.35), fabric(white, kind="soie"), fabric(purple), side=1, tail=26)
        kids.append(quad(m, "Broche", (-12, 13, 17.4), emblem_img(H, "soleil", 6)))
        return head(m, kids)

    def nob_chest():
        m = new_model("Chest")
        houp = brocade(purple, gold[0], "soleil", 24, 0.38)
        arm = K.sleeve(m, houp, cuff=ermine_paint, bell=True)
        chest_x = octa(m, "Col_Montant", (0, 14.5, -0.5), (24, 6, 23.5), houp, 5.5)
        chest_x += octa(m, "Col_Hermine", (0, 17.75, -0.5), (25, 1.5, 24.5), ermine_paint, 5.75, bottom=False)
        chest_x += K.chain_collar(m, metal_paint(gold), K.medallion(H, 7))
        belly_x = K.belt(m, metal_paint(gold), gem_paint(H.gem), y=3)
        belly_x += purse_of(m, H, x=-10.0, y=-3.0, z=12.4) + K.tassel(m, metal_paint(gold), 4.5, 1.5, 12.4, 9, "Pendant_Ceinture")
        # houppelande au genou, bas decoupe en dents (mode de cour), liseré d'or
        pel_x = tunic(m, houp, rows=((13.0, 6.0), (14.0, 15.0)), edge="pointes", edge_depth=9, edge_metal=gold, name="Houppelande")
        pel_x += dagger_of(m, H, x=17.5, top=(2.0, 4.0))
        return cloth_body(m, houp, arm, [], chest_x=chest_x, belly_x=belly_x, pelvis_x=pel_x)

    def nob_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(((226, 214, 196), (150, 136, 116), (250, 244, 232))), cuff=False, rings=((metal_paint(gold), 3.5),))

    def nob_legs():
        m = new_model("Legs")
        return K.soft_legs(m, parti(purple, white), leather_paint(K.DARK_LEATHER), toe="poulaine")

    O["Noble"] = {
        "Head": (nob_head, "Chaperon du Courtisan de l'Aube", "Tenue de Noble Eldanior. Un chaperon à bourrelet de brocart, sa cornette tombant sur l'épaule, la broche au soleil."),
        "Chest": (nob_chest, "Houppelande du Courtisan de l'Aube", "Tenue de Noble Eldanior. Une houppelande de brocart violet au bas découpé en dents liserées d'or, au col montant d'hermine, des manches en entonnoir et la chaîne aux soleils de la cour."),
        "Hands": (nob_hands, "Gants du Courtisan de l'Aube", "Tenue de Noble Eldanior. Des gants de chevreau et l'anneau de la cour."),
        "Legs": (nob_legs, "Chausses du Courtisan de l'Aube", "Tenue de Noble Eldanior. Des chausses mi-parties violet et blanc et des souliers à la poulaine.")}
    return O


# ---------------------------------------------------------------------------------------------------------------------
# RUNKANDEL : tueurs de dragons (ecailles, crocs, braises) ; Recrue, Chevalier royal et Patriarche dans gen_runkandel.py
# ---------------------------------------------------------------------------------------------------------------------
def runkandel(H):
    O = {}
    red, black, gold = H.cloth, H.accent, H.metal
    scales_red = K.rk.engraved_scales((112, 20, 26), gold[0], 12)

    def chev_head():
        m = new_model("Head")
        p = Plate(H)
        kids = K.armet(m, p)
        kids.append(quad(m, "Crete_Ailerons", (0, 24, -2), fin_img(H, 30, 9), yaw(90)))
        kids += sym(m, box(m, "R-Epine_Joue", (-17.5, 2, 4), (1.25, 7, 1.25), p.gold, q=roll(35)))
        return head(m, kids)

    def chev_chest():
        m = new_model("Chest")
        p = Plate(H)
        sh = K.rk.pauldron(m, p, scales_red)
        sh.append(quad(m, "R-Aileron_Epaule", (-6, 15, -2), fin_img(H, 14, 5), yaw(90)))
        tab = K.tabard(H, 13, 28, paint=fabric(red), art=H.arms(9, "royal"))
        thigh = [box(m, "R-Jupe_Ecailles", (-1.25, 1, 0.5), (14.5, 18, 17.5), scales_red, hidden=("top",))]
        pel_x = tabard_panels(m, tab, z=13.3)
        return plate_body(m, p, sh, thigh, belly_x=K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(gold), y=-6.5), pelvis_x=pel_x,
                          pelvis_paint=scales_red)

    def chev_hands():
        m = new_model("Hands")
        return m, K.plate_gauntlet(m, Plate(H), claws=metal_paint(gold))

    def chev_legs():
        m = new_model("Legs")
        return K.plate_legs(m, Plate(H), tassets=[box(m, "R-Ecailles_Cuisse", (0, 4, 7.6), (11, 10, 1), scales_red)])

    O["Chevalier"] = {
        "Head": (chev_head, "Armet Tranche-Dragon", "Harnois de Chevalier Runkandel. Un armet coiffé d'une crête d'ailerons de dragon, des épines d'or aux joues."),
        "Chest": (chev_chest, "Harnois Tranche-Dragon", "Harnois de Chevalier Runkandel. Un plastron d'acier sur une jupe d'écailles de dragon, des épaulières écaillées et le tabard aux armes des tueurs de dragons."),
        "Hands": (chev_hands, "Gantelets Tranche-Dragon", "Harnois de Chevalier Runkandel. Des gantelets aux griffes d'or."),
        "Legs": (chev_legs, "Jambières Tranche-Dragon", "Harnois de Chevalier Runkandel. Des jambières d'acier aux cuissards écaillés.")}

    def mage_head():
        m = new_model("Head")
        kids = K.hood(m, fabric(black), fabric(((150, 40, 20), (230, 110, 40), (70, 14, 8))), metal_paint(gold), peak=False,
                      mantle=ember(black))
        kids += K.wyvern_skull(m, bone_paint, K.glow_paint((255, 110, 30), (255, 230, 150)), y=17)
        return head(m, kids)

    pyro = ember(black)

    def pyro_robe(m, only):
        """Robe a pans dont le bas, brule en lambeaux, couve comme une braise."""
        return robe(m, pyro, only, edge="dechire", edge_depth=10, name="Robe")

    def mage_chest():
        m = new_model("Chest")
        arm = K.sleeve(m, fabric(black), cuff=bone_paint, bell=True, hanging=(ember(black), 26), lower_paint=ember(red))
        st = chest_quad(m, K.stole(H, 6, 40, shade(red[2], 0.9), "ecaille"), -8, 13.1, x=0, name="Etole")
        chest_x = [st] + octa(m, "Col", (0, 14.5, -0.75), (23, 4, 22.5), fabric(red), 5)
        belly_x = K.belt(m, leather_paint(K.DARK_LEATHER), bone_paint, y=-6)
        for i, x in enumerate((-12, -8, 8, 12)):
            belly_x.append(box(m, "Croc_%d" % i, (x, -9.5, 12.2), (1.5, 4, 1.25), bone_paint))
        return cloth_body(m, fabric(black), arm, [], chest_x=chest_x, belly_x=belly_x, pelvis_x=pyro_robe(m, (0, 1)))

    def mage_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(K.DARK_LEATHER), bone_paint, cuff_h=10, flare=False, rings=((gem_paint(H.gem), 3.5),))

    def mage_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(black), leather_paint(K.DARK_LEATHER), toe="botte", waist_extra=pyro_robe(m, (2,)))

    O["Mage"] = {
        "Head": (mage_head, "Capuche du Pyromancien Runkandel", "Tenue de Mage Runkandel. Une capuche noire doublée de braise, coiffée du crâne d'une wyverne aux orbites rougeoyantes."),
        "Chest": (mage_chest, "Robe du Pyromancien Runkandel", "Tenue de Mage Runkandel. Une robe noire dont l'ourlet, brûlé en lambeaux, couve comme une braise, une étole d'écailles, des manches pendantes et la ceinture de crocs de dragon."),
        "Hands": (mage_hands, "Gants du Pyromancien Runkandel", "Tenue de Mage Runkandel. Des gants de cuir noir aux manchettes d'os."),
        "Legs": (mage_legs, "Bas de Robe du Pyromancien Runkandel", "Tenue de Mage Runkandel. Le bas de la robe rougeoyant et des bottes noires.")}

    def nob_head():
        m = new_model("Head")
        kids = K.beret(m, fabric(black), metal_paint(gold), puff=40)
        kids.append(quad(m, "Plume", (12, 25, -3), K.plume_image(red, 36, 18, seed=8), yaw(-78)))
        kids.append(box(m, "Dent", (10, 12.5, 17.9), (2, 5, 1), bone_paint))
        return head(m, kids)

    def nob_chest():
        m = new_model("Chest")
        doublet = K.rk.engraved_scales((96, 18, 24), gold[1], 10)
        arm = K.sleeve(m, fabric(black), puff=K.rk.velvet(red[0], red[1], red[2], motif=False), cuff=metal_paint(gold))
        chest_x = K.chain_collar(m, metal_paint(gold), K.medallion(H, 7))
        chest_x.append(quad(m, "Aile", (8, -1, -14), wing_img(H, 26, 36), yaw(180 + 20)))
        chest_x += octa(m, "Col", (0, 14.5, -0.5), (22, 3.5, 21.5), fabric(black), 5)
        belly_x = K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(gold))
        thigh = [box(m, "R-Basque", (-1.25, 6, 0.5), (14.25, 9, 17.75), doublet)]
        return cloth_body(m, doublet, arm, thigh, chest_x=chest_x, belly_x=belly_x)

    def nob_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(K.DARK_LEATHER), fabric(red), rings=((gem_paint(H.gem), 3.5),))

    def nob_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(black), leather_paint(K.DARK_LEATHER), turn=fabric(red))

    O["Noble"] = {
        "Head": (nob_head, "Toque du Seigneur des Cendres", "Tenue de Noble Runkandel. Une toque noire à plume écarlate, piquée d'une dent de dragon."),
        "Chest": (nob_chest, "Pourpoint du Seigneur des Cendres", "Tenue de Noble Runkandel. Un pourpoint de cuir de dragon écaillé, des manches bouffantes écarlates, une demi-cape en aile de dragon et la chaîne de la maison."),
        "Hands": (nob_hands, "Gants du Seigneur des Cendres", "Tenue de Noble Runkandel. Des gants noirs à revers écarlates et la chevalière au rubis."),
        "Legs": (nob_legs, "Chausses du Seigneur des Cendres", "Tenue de Noble Runkandel. Des chausses noires et des bottes à revers écarlates.")}
    return O


# ---------------------------------------------------------------------------------------------------------------------
# ZIPPEL : arcanistes des Sources (etoiles, cristaux) ; bleu nuit et argent
# ---------------------------------------------------------------------------------------------------------------------
def zippel(H):
    O = {}
    blue, silver_c, metal = H.cloth, H.accent, H.metal
    starry = brocade(blue, metal[0], "etoile", 20, 0.5)
    crystal = K.glow_paint(K.CRYSTAL[0], K.CRYSTAL[1])

    def rec_head():
        m = new_model("Head")
        p = Plate(H, K.STEEL_POLI)
        kids = K.skull(m, p.plain, band=p.trim, y=4.5)
        kids += octa(m, "Pointe_0", (0, 22.5, -1), (12, 3, 12), p.plain, 3.5, top=False)
        kids += octa(m, "Pointe_1", (0, 25.5, -2), (6, 3, 6), p.plain, 1.75)
        kids += K.mail_curtain(m, K.rk.mail(hem=metal[0]), y_top=4, h=19)
        kids.append(box(m, "Cristal_Front", (0, 7, 17.4), (3, 4.5, 1.5), crystal, q=roll(45)))
        return head(m, kids)

    def rec_chest():
        m = new_model("Chest")
        mail = K.rk.mail()
        arm = K.sleeve(m, mail, cuff=metal_paint(metal))
        tab_f = K.tabard(H, 16, 30, paint=starry, art=H.arms(8, "recrue"), tip=0.12)
        chest_x = [chest_quad(m, K.tabard(H, 18, 24, paint=starry, tip=0.0), 0, 12.25, name="Tabard_Haut"),
                   chest_quad(m, K.tabard(H, 18, 24, paint=starry, tip=0.0), 0, -12.25, name="Tabard_Haut_Dos")]
        belly_x = K.belt(m, leather_paint(), crystal, y=-6)
        pel_x = tabard_panels(m, tab_f, K.tabard(H, 16, 30, paint=starry, tip=0.12), z=12.2)
        thigh = [box(m, "R-Pan", (-1.25, 2.5, 0.5), (13.75, 12, 16.75), K.rk.mail(hem=metal[0]))]
        return cloth_body(m, mail, arm, thigh, chest_x=chest_x, belly_x=belly_x, pelvis_x=pel_x)

    def rec_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(((40, 46, 80), (16, 18, 34), (86, 96, 150))), fabric(blue))

    def rec_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(blue, kind="laine"), leather_paint(K.DARK_LEATHER), turn=fabric(silver_c))

    O["Recrue"] = {
        "Head": (rec_head, "Bassinet du Gardien des Sources", "Tenue de Recrue Zippel. Un bassinet à pointe haute sur un camail, un cristal des Sources serti au front."),
        "Chest": (rec_chest, "Tabard du Gardien des Sources", "Tenue de Recrue Zippel. Un tabard bleu nuit semé d'étoiles d'argent sur un haubert de mailles, la ceinture au cristal."),
        "Hands": (rec_hands, "Gants du Gardien des Sources", "Tenue de Recrue Zippel. Des gants de cuir bleu nuit."),
        "Legs": (rec_legs, "Chausses du Gardien des Sources", "Tenue de Recrue Zippel. Des chausses de laine bleue et des bottes à revers argent.")}

    def chev_head():
        m = new_model("Head")
        p = Plate(H)
        kids = K.armet(m, p)
        kids += K.crystal_crest(m, crystal, y=20, n=5)
        return head(m, kids)

    def chev_chest():
        m = new_model("Chest")
        p = Plate(H)
        sh = K.crystal_spaulder(m, p.frieze, crystal, 3)
        chest_x = [box(m, "Cristal_Coeur", (0, 3, 13.5), (5, 7, 2), crystal, q=roll(45)), box(m, "Cristal_Serti", (0, 3, 13), (8, 8, 1), p.gold, q=roll(45))]
        tab = K.tabard(H, 12, 22, paint=starry, tip=0.2)
        return plate_body(m, p, sh, None, chest_x, K.belt(m, leather_paint(K.DARK_LEATHER), crystal, y=-6.5), tabard_panels(m, tab, z=13.3))

    def chev_hands():
        m = new_model("Hands")
        p = Plate(H)
        return m, K.rk.plate_gauntlet(m, p, (), [box(m, "R-Cristal_Main", (-6.25, 1, 0), (1, 3, 3), crystal, q=roll(0))])

    def chev_legs():
        m = new_model("Legs")
        return K.plate_legs(m, Plate(H))

    O["Chevalier"] = {
        "Head": (chev_head, "Armet du Chevalier-Runique", "Harnois de Chevalier Zippel. Un armet d'acier bleui coiffé d'une crête de cristaux des Sources."),
        "Chest": (chev_chest, "Harnois du Chevalier-Runique", "Harnois de Chevalier Zippel. Un harnois d'acier bleui, des épaulières hérissées de cristaux et un cristal serti au cœur."),
        "Hands": (chev_hands, "Gantelets du Chevalier-Runique", "Harnois de Chevalier Zippel. Des gantelets bleuis, un cristal serti au dos de la main."),
        "Legs": (chev_legs, "Jambières du Chevalier-Runique", "Harnois de Chevalier Zippel. Des jambières d'acier bleui.")}

    def roy_head():
        m = new_model("Head")
        p = Plate(H, style="royal")
        kids = K.armet(m, p)
        kids += K.crown_ring(m, metal, y=18.5, x=31, z=30, points="glace", n=8, h=2.5, gem=K.CRYSTAL)
        for i in range(6):                                                   # cristaux en orbite au-dessus de la tete
            import math
            a = i * math.pi / 3
            kids.append(box(m, "Orbite_%d" % i, (math.sin(a) * 22, 26 + (i % 2) * 2, math.cos(a) * 22), (2.5, 5, 2.5), crystal, q=yaw(45)))
        return head(m, kids)

    def roy_chest():
        m = new_model("Chest")
        p = Plate(H, style="royal")
        sh = K.crystal_spaulder(m, p.frieze, crystal, 3)
        sh += K.rk.pauldron(m, p, p.gold)[:2]
        cape_img = K.cape_image(H, 200, 320, 31, paint=brocade(((14, 16, 52), (50, 60, 130), (4, 4, 20)), metal[2], "etoile", 16, 0.7), arms_w=110)
        chest_x = [box(m, "Cristal_Coeur", (0, 3, 13.5), (5, 7, 2), crystal, q=roll(45))] + K.cape(m, cape_img, 38, 52, length=62)
        return plate_body(m, p, sh, None, chest_x, K.belt(m, leather_paint(K.DARK_LEATHER), crystal, y=-6.5))

    def roy_hands():
        m = new_model("Hands")
        return m, K.rk.plate_gauntlet(m, Plate(H, style="royal"), (), [box(m, "R-Cristal_Main", (-6.25, 1, 0), (1, 3, 3), crystal)])

    def roy_legs():
        m = new_model("Legs")
        return K.plate_legs(m, Plate(H, style="royal"))

    O["ChevalierRoyal"] = {
        "Head": (roy_head, "Armet de la Lame Astrale", "Harnois de Chevalier royal Zippel. Un armet couronné de piques de cristal, six cristaux des Sources en orbite au-dessus de la tête."),
        "Chest": (roy_chest, "Harnois de la Lame Astrale", "Harnois de Chevalier royal Zippel. Une armure frisée d'étoiles d'argent, des épaulières de cristal et une cape constellée aux armes de la maison."),
        "Hands": (roy_hands, "Gantelets de la Lame Astrale", "Harnois de Chevalier royal Zippel. Des gantelets frisés d'argent sertis de cristal."),
        "Legs": (roy_legs, "Jambières de la Lame Astrale", "Harnois de Chevalier royal Zippel. Des jambières frisées d'étoiles.")}

    galon = decorate(fabric(silver_c, kind="soie"), any_side=lambda img, w, h, f: [motif(img, "etoile", w / 2.0, y, w * 0.32, metal[2])
                                                                                    for y in range(6, h, 12)])
    night = brocade(((14, 16, 52), (50, 60, 130), (4, 4, 20)), metal[2], "etoile", 16, 0.7)

    def zippel_robe(m, grand, only):
        """Robe ouverte a pans (comme les robes du jeu) : sous-robe d'argent vue par la fente, ourlet aux etoiles festonne."""
        ground = ((14, 16, 52), (50, 60, 130), (4, 4, 20)) if grand else blue
        return K.panel_skirt(m, hem_paint(ground, H, 14, 20), K.ROBE_ROWS, only, slit=7.0, under=galon, edge="festons", edge_depth=5,
                             edge_metal=metal, name="Robe")

    def mage_head(grand=False):
        def build():
            m = new_model("Head")
            band = decorate(metal_paint(metal), any_side=lambda img, w, h, f: [motif(img, "etoile", x, h / 2.0, h * 0.4, (255, 255, 255)) for x in range(6, w, 14)])
            cone = night if grand else starry
            kids = K.wizard_hat(m, cone, cone, band, height=5, brim=72 if grand else 64, lean=-11 if grand else -8)
            if grand:
                kids += K.crown_ring(m, metal, y=15, x=40.5, z=40.5, points="glace", n=8, h=4, gem=K.CRYSTAL, name="Diademe")
            kids.append(box(m, "Cristal_Ruban", (0, 13, 18.9), (3, 4, 1), crystal, q=roll(45)))
            for i, (x, z) in enumerate(((-30, 8), (27, -14), (6, 31))):          # etoiles cousues sur le bord
                kids.append(box(m, "Etoile_Bord_%d" % i, (x, 10.9, z), (2.5, 0.5, 2.5), K.glow_paint((200, 220, 255), (255, 255, 255)), q=yaw(45)))
            return head(m, kids)
        return build

    def mage_chest(grand=False):
        def build():
            m = new_model("Chest")
            robe = night if grand else starry
            inner = fabric(silver_c, kind="soie")
            arm = K.sleeve(m, robe, cuff=galon, bell=True, lower_paint=robe)
            chest_x = [quad(m, "Col_Eventail", (0, 21, -11), collar_img(H, 40 if grand else 36, 16, inner))]
            chest_x += octa(m, "Col", (0, 14.5, -0.75), (23, 4, 22.5), inner, 5)
            # robe ouverte : sous-robe d'argent au milieu, galons etoiles de chaque cote de l'ouverture
            chest_x.append(chest_quad(m, K.stole(H, 10, 30, shade(silver_c[1], 0.95), "etoile"), 0, 12.7, name="Sous_Robe"))
            chest_x.append(box(m, "Galon_D", (-6.25, 0, 12.75), (2.5, 24, 0.75), galon))
            chest_x.append(box(m, "Galon_G", (6.25, 0, 12.75), (2.5, 24, 0.75), galon))
            belly_x = [box(m, "Sous_Robe_Ventre", (0, 1, 11.9), (10, 15, 0.6), inner)]
            belly_x += K.sash(m, fabric(silver_c, kind="soie"), galon, y=-4, w=30.5, d=24, h=4, tails=16)
            belly_x.append(box(m, "Cristal_Noeud", (-9, -4, 13.9), (2.5, 3.5, 1), crystal, q=roll(45)))
            belly_x += K.vials(m, [((90, 200, 255), (220, 250, 255)), ((180, 90, 255), (240, 210, 255)), ((90, 255, 170), (220, 255, 236))], 7, -9, 12.9, metal_paint(metal))
            pel_x = zippel_robe(m, grand, (0, 1))
            thigh = []
            if grand:
                cape_img = K.cape_image(H, 220, 360, 41, paint=night, fur_edge=18, arms_w=110)
                chest_x += K.cape(m, cape_img, 40, 58, length=74)
                chest_x += K.fur_mantle(m, fur_paint(K.WHITE_FUR), y=13, w=40, d=32, h=8)
                for i, (x, y, z) in enumerate(((-27, 20, -2), (27, 22, -2), (0, 30, -16))):
                    chest_x.append(box(m, "Orbe_%d" % i, (x, y, z), (6, 6, 6), K.glow_paint((90, 180, 255), (240, 250, 255)), q=yaw(45)))
                    chest_x.append(box(m, "Orbe_Anneau_%d" % i, (x, y, z), (9, 1, 9), metal_paint(metal)))
            return cloth_body(m, robe, arm, thigh, chest_x=chest_x, belly_x=belly_x, pelvis_x=pel_x)
        return build

    def mage_hands(grand=False):
        def build():
            m = new_model("Hands")
            ex = [box(m, "R-Cristal_Bague", (-5.75, -4.5, 3.5), (1, 2, 2), crystal)]
            cuff = K.rk.steel(*K.STEEL_BLEUI, gold=metal[0], edge="both") if grand else galon
            return m, K.glove(m, fabric(((14, 16, 52), (50, 60, 130), (4, 4, 20))), cuff, cuff_h=8 if grand else 6, flare=grand, extra=ex)
        return build

    def mage_legs(grand=False):
        def build():
            m = new_model("Legs")
            return K.soft_legs(m, fabric(blue), fabric(silver_c, kind="soie"), toe="poulaine", waist_extra=zippel_robe(m, grand, (2,)))
        return build

    O["Mage"] = {
        "Head": (mage_head(), "Chapeau de l'Arcaniste des Sources", "Tenue de Mage Zippel. Le grand chapeau pointu des arcanistes, bleu nuit semé d'étoiles, au ruban d'argent et au cristal."),
        "Chest": (mage_chest(), "Robe de l'Arcaniste des Sources", "Tenue de Mage Zippel. Une robe étoilée au haut col en éventail, des manches évasées doublées d'argent, l'étole aux étoiles et les fioles des Sources à la ceinture."),
        "Hands": (mage_hands(), "Gants de l'Arcaniste des Sources", "Tenue de Mage Zippel. Des gants bleu nuit et la bague de cristal."),
        "Legs": (mage_legs(), "Bas de Robe de l'Arcaniste des Sources", "Tenue de Mage Zippel. Le bas de la robe brodé d'étoiles et des souliers pointus d'argent.")}

    def nob_head():
        m = new_model("Head")
        return head(m, K.square_cap(m, fabric(blue), fabric(((24, 26, 40), (60, 64, 90), (8, 8, 14))), metal_paint(metal)))

    toga = hem_paint(((24, 26, 40), (60, 64, 90), (8, 8, 14)), H, 8, kind="etoile")

    def nob_chest():
        m = new_model("Chest")
        gown = fabric(((24, 26, 40), (60, 64, 90), (8, 8, 14)))
        arm = K.sleeve(m, gown, bell=True, lower_paint=fabric(blue), cuff=metal_paint(metal))
        chest_x = [chest_quad(m, K.stole(H, 7, 44, shade(blue[0], 0.9), "etoile"), -10, 13.1, x=-7.5, name="Parement_D"),
                   chest_quad(m, K.stole(H, 7, 44, shade(blue[0], 0.9), "etoile"), -10, 13.1, x=7.5, name="Parement_G"),
                   box(m, "Chaperon_Dos", (0, 4, -13.5), (16, 18, 2.5), fabric(blue)), box(m, "Chaperon_Pointe", (0, -10, -13.25), (6, 12, 1.5), fabric(blue))]
        chest_x += octa(m, "Col_Chaperon", (0, 14, -1), (26, 4, 25), fabric(blue), 5.5)
        return cloth_body(m, gown, arm, [], chest_x=chest_x, pelvis_x=robe(m, toga, (0, 1), name="Toge"))

    def nob_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(((40, 46, 80), (16, 18, 34), (86, 96, 150))), cuff=False, rings=((metal_paint(metal), 3.5),))

    def nob_legs():
        m = new_model("Legs")
        gown = fabric(((24, 26, 40), (60, 64, 90), (8, 8, 14)))
        return K.soft_legs(m, gown, leather_paint(K.DARK_LEATHER), toe="chausson", waist_extra=robe(m, toga, (2,), name="Toge"))

    O["Noble"] = {
        "Head": (nob_head, "Bonnet de l'Érudit des Sources", "Tenue de Noble Zippel. Le bonnet carré des docteurs de l'Académie, son gland d'argent."),
        "Chest": (nob_chest, "Toge de l'Érudit des Sources", "Tenue de Noble Zippel. La toge noire des maîtres de l'Académie, ses parements étoilés et le chaperon bleu jeté dans le dos."),
        "Hands": (nob_hands, "Gants de l'Érudit des Sources", "Tenue de Noble Zippel. Des gants fins et l'anneau de docteur."),
        "Legs": (nob_legs, "Bas de Toge de l'Érudit des Sources", "Tenue de Noble Zippel. Le bas de la toge et des chaussons de cuir.")}

    O["Patriarche"] = {
        "Head": (mage_head(True), "Haut Chapeau de Thalion", "Regalia de Thalion. Le très haut chapeau de l'Archimage, ceint d'une couronne de piques de cristal."),
        "Chest": (mage_chest(True), "Grande Robe de Thalion", "Regalia de Thalion. La grande robe étoilée de l'Archimage des Sources, sa pelisse, sa cape constellée et trois orbes qui gravitent autour de lui."),
        "Hands": (mage_hands(True), "Brassards de Thalion", "Regalia de Thalion. Des brassards d'acier bleui et la bague de cristal."),
        "Legs": (mage_legs(True), "Bas de Robe de Thalion", "Regalia de Thalion. Le bas de la grande robe et les souliers d'argent."),
        "robe": True}
    return O


# ---------------------------------------------------------------------------------------------------------------------
# VALMONTIS : dynastie marchande venitienne (grenade) ; vert, cramoisi et or
# ---------------------------------------------------------------------------------------------------------------------
def valmontis(H):
    O = {}
    green, crimson, gold = H.cloth, H.accent, H.metal
    brig = rivets(fabric(green), gold[0])

    def rec_head():
        m = new_model("Head")
        p = Plate(H)
        return head(m, K.barbute(m, p))

    def rec_chest():
        m = new_model("Chest")
        arm = K.sleeve(m, fabric(crimson), cuff=metal_paint(gold))
        belly_x = K.belt(m, leather_paint(), metal_paint(gold), y=-6) + K.pouch(m, leather_paint(K.DARK_LEATHER), -10, -10.5, 12.4)
        thigh = [box(m, "R-Basque", (-1.25, 4, 0.5), (14.25, 12, 17.75), brig)]
        return cloth_body(m, brig, arm, thigh, chest_x=octa(m, "Col", (0, 13.4, -0.5), (21, 3, 21), fabric(crimson), 4.5), belly_x=belly_x)

    def rec_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(), fabric(crimson))

    def rec_legs():
        m = new_model("Legs")
        return K.soft_legs(m, parti(green, crimson), leather_paint(K.DARK_LEATHER), turn=leather_paint())

    O["Recrue"] = {
        "Head": (rec_head, "Barbute du Garde du Comptoir", "Tenue de Recrue Valmontis. Une barbute italienne à l'ouverture en T."),
        "Chest": (rec_chest, "Brigandine du Garde du Comptoir", "Tenue de Recrue Valmontis. Une brigandine verte rivetée d'or, des manches cramoisies et la bourse du comptoir à la ceinture."),
        "Hands": (rec_hands, "Gants du Garde du Comptoir", "Tenue de Recrue Valmontis. Des gants de cuir à revers cramoisi."),
        "Legs": (rec_legs, "Chausses du Garde du Comptoir", "Tenue de Recrue Valmontis. Des chausses mi-parties vert et cramoisi, à la mode de la lagune.")}

    def condottiere(style):
        def h_():
            m = new_model("Head")
            p = Plate(H, style=style)
            if style == "lisse":
                kids = K.barbute(m, p)
                kids.append(quad(m, "Plume", (0, 30, -6), K.plume_image(crimson, 30, 18, seed=4), yaw(-90)))
            else:
                kids = K.armet(m, p) + K.rondel(m, p, z=-17.5, y=-6, r=5)
                for i, a in enumerate((-12, 12)):
                    kids.append(quad(m, "Paon_%d" % i, (a * 0.3, 32, -4), K.peacock_image(11, 30), qm(yaw(a), tilt(-12))))
            return head(m, kids)

        def c_():
            m = new_model("Chest")
            p = Plate(H, style=style)
            small = K.rk.pauldron(m, p, p.plain)
            big = octa(m, "R-Garde_Bras", (-3, 10.5, 1), (20, 6, 25), p.frieze, 6, bottom=False)
            big += octa(m, "R-Garde_Bras_Lame", (-4, 6, 1), (19, 4, 24), p.plain, 6)
            big += octa(m, "R-Garde_Bras_Bas", (-4.5, 2.5, 1), (17.5, 3.5, 22.5), p.trim, 5.5)
            img = K.cape_image(H, 120, 260, 13, paint=brocade(green, gold[0], "grenade", 22, 0.45) if style != "lisse" else fabric(green), band=True)
            half = K.cape(m, img, 22, 28, length=52, z0=-15.2, flare=5, x=8)
            sash = rod(m, "Echarpe", (-14, 12, 12.8), (13, -10, 12.9), 4, fabric(crimson))
            return plate_body(m, p, small, None, [sash] + half, K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(gold), y=-6.5),
                              shoulder_l=big)

        def g_():
            m = new_model("Hands")
            return m, K.plate_gauntlet(m, Plate(H, style=style))

        def l_():
            m = new_model("Legs")
            return K.plate_legs(m, Plate(H, style=style))
        return h_, c_, g_, l_

    h_, c_, g_, l_ = condottiere("lisse")
    O["Chevalier"] = {
        "Head": (h_, "Barbute du Condottiere", "Harnois de Chevalier Valmontis. Une barbute en T, une plume cramoisie."),
        "Chest": (c_, "Harnois du Condottiere", "Harnois de Chevalier Valmontis. Un harnois milanais lisse et arrondi, la grande garde-bras à gauche, une demi-cape verte sur l'épaule et l'écharpe cramoisie."),
        "Hands": (g_, "Gantelets du Condottiere", "Harnois de Chevalier Valmontis. Des gantelets milanais."),
        "Legs": (l_, "Jambières du Condottiere", "Harnois de Chevalier Valmontis. Des jambières milanaises polies.")}
    h_, c_, g_, l_ = condottiere("royal")
    O["ChevalierRoyal"] = {
        "Head": (h_, "Armet du Capitaine de la Lagune", "Harnois de Chevalier royal Valmontis. Un armet à rondelle frappé de la grenade, deux plumes de paon."),
        "Chest": (c_, "Harnois du Capitaine de la Lagune", "Harnois de Chevalier royal Valmontis. Un harnois milanais frisé d'or, la grande garde-bras gravée et une demi-cape de brocart aux grenades."),
        "Hands": (g_, "Gantelets du Capitaine de la Lagune", "Harnois de Chevalier royal Valmontis. Des gantelets frisés d'or."),
        "Legs": (l_, "Jambières du Capitaine de la Lagune", "Harnois de Chevalier royal Valmontis. Des jambières frisées de grenades d'or.")}

    def mage_head():
        m = new_model("Head")
        kids = K.beret(m, fabric(green), leather_paint(), puff=38)
        lens = K.glow_paint((120, 220, 160), (230, 255, 240))
        kids += [box(m, "Lunettes_Sangle", (0, 11.5, 0), (36, 1.75, 35.5), leather_paint(K.DARK_LEATHER))]
        kids += sym(m, box(m, "R-Lunette", (-5.5, 11.5, 18.1), (6, 5, 2), lens), box(m, "R-Lunette_Cerclage", (-5.5, 11.5, 17.6), (7.5, 6.5, 1), metal_paint(gold)))
        return head(m, kids)

    alch_robe = hem_paint(green, H, 12)
    apron_leather = leather_paint(((120, 76, 44), (60, 34, 20), (170, 120, 80)))

    def alch_skirt(m, only):
        return robe(m, alch_robe, only, name="Robe")

    def mage_chest():
        m = new_model("Chest")
        arm = K.sleeve(m, fabric(green), cuff=leather_paint(), bell=False)
        bib = K.tabard(H, 16, 16, paint=apron_leather, tip=0.0)
        chest_x = [chest_quad(m, bib, -2, 12.5, name="Tablier_Bavette")]
        chest_x.append(rod(m, "Bandouliere", (11, 13, 12.9), (-12, -13, 13.1), 2.5, leather_paint(K.DARK_LEATHER)))
        chest_x += K.vials(m, [((255, 90, 60), (255, 220, 200)), ((90, 255, 140), (220, 255, 230)), ((255, 220, 60), (255, 250, 220))], -6, 2, 14.2,
                           metal_paint(gold))
        belly_x = K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(gold), y=-6) + K.pouch(m, leather_paint(), 11, -10.5, 12.6) + \
            K.pouch(m, leather_paint(), -11.5, -10.5, 12.6, "Bourse_2", 4, 5, 3)
        # tablier de cuir a pans par-dessus la robe (un seul pan devant, un peu plus evase que la robe)
        apron = K.panel_skirt(m, decorate(apron_leather, any_side=lambda img, w, h, f: K.border(img, 2, (60, 34, 20))),
                              ((13.0, 6.0), (14.0, 11.5)), None, z=12.35, faces=("front",), widths={"front": 9.0}, name="Tablier")
        return cloth_body(m, fabric(green), arm, [], chest_x=chest_x, belly_x=belly_x, pelvis_x=alch_skirt(m, (0, 1)) + apron)

    def mage_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(((120, 76, 44), (60, 34, 20), (170, 120, 80))), cuff_h=13)

    def mage_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(green), leather_paint(K.DARK_LEATHER), toe="botte", waist_extra=alch_skirt(m, (2,)))

    O["Mage"] = {
        "Head": (mage_head, "Bonnet de l'Alchimiste de la Lagune", "Tenue de Mage Valmontis. Un bonnet de velours vert et les lunettes de verre d'alchimiste relevées sur le front."),
        "Chest": (mage_chest, "Robe de l'Alchimiste de la Lagune", "Tenue de Mage Valmontis. Une robe verte sous un tablier de cuir, la bandoulière de fioles et les bourses de réactifs à la ceinture."),
        "Hands": (mage_hands, "Gants de l'Alchimiste de la Lagune", "Tenue de Mage Valmontis. De longs gants de cuir épais, roussis par les acides."),
        "Legs": (mage_legs, "Bas de Robe de l'Alchimiste de la Lagune", "Tenue de Mage Valmontis. Le bas de la robe et des bottes de cuir.")}

    def nob_head():
        m = new_model("Head")
        return head(m, K.beret(m, fabric(crimson), fabric(crimson), puff=41) + [quad(m, "Broche", (9, 12.5, 17.7), emblem_img(H, "grenade", 5))])

    vesta_hem = decorate(brocade(crimson, gold[0], "grenade", 24, 0.4), any_side=lambda img, w, h, f: K.motif_band(img, h - 12, h - 1, shade(crimson[2], 0.8), gold[0], "grenade"))

    def nob_chest():
        m = new_model("Chest")
        vesta = brocade(crimson, gold[0], "grenade", 24, 0.4)
        arm = K.sleeve(m, vesta, bell=True, cuff=K.rk.fur(*K.SABLE))
        stola = brocade(green, gold[0], "grenade", 16, 0.6)
        chest_x = [chest_quad(m, K.tabard(H, 7, 40, paint=stola, tip=0.0, fringe=True), -8, 13.1, x=8, name="Stola"),
                   chest_quad(m, K.tabard(H, 7, 44, paint=stola, tip=0.0, fringe=True), -10, -13.1, x=8, name="Stola_Dos")]
        chest_x.append(box(m, "Stola_Epaule", (8, 12.5, 0), (7, 1.5, 26), stola))
        chest_x += K.chain_collar(m, metal_paint(gold), K.medallion(H, 6), z=12.4)
        return cloth_body(m, vesta, arm, [], chest_x=chest_x, belly_x=K.belt(m, metal_paint(gold), gem_paint(H.gem)),
                          pelvis_x=robe(m, vesta_hem, (0, 1), name="Vesta"))

    def nob_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(((226, 214, 196), (150, 136, 116), (250, 244, 232))), cuff=False, rings=((gem_paint(H.gem), 3.5), (metal_paint(gold), -1.5)))

    def nob_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(crimson), leather_paint(((110, 20, 30), (50, 8, 12), (170, 60, 70))), toe="chausson",
                           waist_extra=robe(m, vesta_hem, (2,), name="Vesta"))

    O["Noble"] = {
        "Head": (nob_head, "Berretta du Patricien", "Tenue de Noble Valmontis. Une berretta de velours cramoisi, la broche à la grenade."),
        "Chest": (nob_chest, "Vesta du Patricien", "Tenue de Noble Valmontis. La longue vesta de brocart cramoisi aux grenades d'or, des manches évasées bordées de zibeline et l'étole verte du patricien sur l'épaule."),
        "Hands": (nob_hands, "Gants du Patricien", "Tenue de Noble Valmontis. Des gants de chevreau et les bagues de la maison."),
        "Legs": (nob_legs, "Bas de Vesta du Patricien", "Tenue de Noble Valmontis. Le bas de la vesta et des mules de cuir rouge.")}

    def doge_head():
        m = new_model("Head")
        cap = brocade(((196, 150, 60), (246, 210, 120), (120, 82, 24)), crimson[0], "grenade", 16, 0.4)
        kids = K.corno(m, cap, metal_paint(gold))
        kids += K.rk.back_shell(m, fabric(K.IVORY_SILK, kind="lin"), -4, 14, cut=6, x=17.25, z=17)
        kids.append(quad(m, "Joyau", (0, 13.5, 18.9), emblem_img(H, "grenade", 6)))
        return head(m, kids)

    doge_hem = hem_paint(((196, 150, 60), (246, 210, 120), (120, 82, 24)), H, 14, 22)

    def doge_chest():
        m = new_model("Chest")
        gold_cloth = ((196, 150, 60), (246, 210, 120), (120, 82, 24))
        dogalina = brocade(gold_cloth, crimson[0], "grenade", 22, 0.45)
        arm = K.sleeve(m, dogalina, bell=True, cuff=ermine_paint, hanging=(dogalina, 28), lower_paint=fabric(crimson))
        chest_x = octa(m, "Mantelet_Hermine", (0, 9, -0.5), (38, 12, 30), ermine_paint, 9, bottom=True)
        for i in range(4):
            chest_x.append(box(m, "Bouton_%d" % i, (0, 9 - i * 4, 15.3), (2, 2, 1), metal_paint(gold)))
        cape_img = K.cape_image(H, 220, 380, 47, paint=dogalina, fur_edge=0, band=True)
        chest_x += K.cape(m, cape_img, 40, 60, length=74, flare=10)
        return cloth_body(m, dogalina, arm, [], chest_x=chest_x, pelvis_x=robe(m, doge_hem, (0, 1), name="Dogaline"))

    def doge_hands():
        m = new_model("Hands")
        return m, K.glove(m, fabric(crimson), cuff=False, rings=((gem_paint(H.gem), 3.5), (metal_paint(gold), -1.5), (gem_paint(K.RUBY), 1)))

    def doge_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(crimson), leather_paint(((150, 24, 30), (70, 10, 14), (210, 70, 70))), toe="chausson",
                           waist_extra=robe(m, doge_hem, (2,), name="Dogaline"))

    O["Patriarche"] = {
        "Head": (doge_head, "Corno de Mercurio", "Habit de Mercurio. Le corno ducale de brocart d'or, la grande corne dressée, sur la coiffe de lin blanc."),
        "Chest": (doge_chest, "Dogaline de Mercurio", "Habit de Mercurio. La dogaline de brocart d'or semée de grenades, le mantelet d'hermine aux boutons d'or, des manches pendantes et la longue traîne."),
        "Hands": (doge_hands, "Gants de Mercurio", "Habit de Mercurio. Des gants cramoisis et les anneaux du Patriarche."),
        "Legs": (doge_legs, "Bas de Dogaline de Mercurio", "Habit de Mercurio. Le bas de la dogaline et les mules cramoisies du doge."),
        "robe": True}
    return O


# ---------------------------------------------------------------------------------------------------------------------
# IRONVEIL : le Voile de Fer (tours, rivets, mailles devant le visage) ; gris fer et argent
# ---------------------------------------------------------------------------------------------------------------------
def ironveil(H):
    O = {}
    grey, dark, silver = H.cloth, H.accent, H.metal
    mail = K.rk.mail(hem=silver[0])

    def rec_head():
        m = new_model("Head")
        p = Plate(H)
        kids = K.kettle_hat(m, p, brim_w=44)
        kids += K.mail_curtain(m, mail, y_top=3, h=20, front=True)
        return head(m, kids)

    def rec_chest():
        m = new_model("Chest")
        g = quilted(grey)
        arm = K.sleeve(m, K.rk.mail(), cuff=leather_paint(K.DARK_LEATHER))
        tab = K.tabard(H, 14, 26, paint=fabric(dark), art=emblem_img(H, "tour", 9), tip=0.0)
        belly_x = K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(silver))
        thigh = [box(m, "R-Pan", (-1.25, 1, 0.5), (14, 15, 17), quilted(grey))]
        return cloth_body(m, g, arm, thigh, belly_x=belly_x, pelvis_x=tabard_panels(m, tab, z=12.2),
                          chest_x=K.square_pauldron(m, Plate(H), 17, 20)[:1] and [])

    def rec_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(K.DARK_LEATHER), K.rk.mail())

    def rec_legs():
        m = new_model("Legs")
        return K.soft_legs(m, quilted(grey), leather_paint(K.DARK_LEATHER), knee=plate_paint(K.STEEL_FER, silver[0], edge="bottom"),
                           turn=leather_paint())

    O["Recrue"] = {
        "Head": (rec_head, "Chapel du Voile de Fer", "Tenue de Recrue Ironveil. Un chapel de fer sur un camail qui voile tout le bas du visage : le voile de fer de la maison."),
        "Chest": (rec_chest, "Gambeson du Voile de Fer", "Tenue de Recrue Ironveil. Un gambeson gris matelassé, des manches de mailles et le pan sombre à la tour d'argent."),
        "Hands": (rec_hands, "Gants du Voile de Fer", "Tenue de Recrue Ironveil. Des gants de cuir à manchettes de mailles."),
        "Legs": (rec_legs, "Chausses du Voile de Fer", "Tenue de Recrue Ironveil. Des chausses matelassées, des genouillères de fer et des bottes.")}

    def chev(style, crest):
        def h_():
            m = new_model("Head")
            p = Plate(H, style=style)
            kids = K.great_helm(m, p, cross=True)
            kids += K.mail_curtain(m, mail, y_top=-13, h=8, x=18, z=17.5)
            if crest:
                kids += octa(m, "Cimier_Tour", (0, 22, 0), (14, 9, 14), p.plain, 2.5)
                for i, (x, z) in enumerate(((-5.5, -5.5), (5.5, -5.5), (-5.5, 5.5), (5.5, 5.5))):
                    kids.append(box(m, "Merlon_%d" % i, (x, 28, z), (3, 3, 3), p.plain))
                kids += octa(m, "Cimier_Bord", (0, 26.25, 0), (15, 1.5, 15), p.gold, 2.75)
            return head(m, kids)

        def c_():
            m = new_model("Chest")
            p = Plate(H, style=style)
            sh = K.square_pauldron(m, p, 19, 22)
            chest_x = [chest_quad(m, emblem_img(H, "tour", 11), 1, 13.6, name="Tour_Plastron")]
            if crest:
                img = K.cape_image(H, 180, 260, 19, paint=fabric(dark), arms_w=96)
                chest_x += K.cape(m, img, 36, 44, length=48, flare=5)
            thigh = [box(m, "R-Jupe_Mailles", (-1.25, 0, 0.5), (14.5, 18, 17.5), mail, hidden=("top",))] + tassets(m, p)
            return plate_body(m, p, sh, thigh, chest_x, K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(silver), y=-6.5), boxy=True,
                              chest_paint=rivets(p.chest, silver[0], 14))

        def g_():
            m = new_model("Hands")
            return m, K.plate_gauntlet(m, Plate(H, style=style))

        def l_():
            m = new_model("Legs")
            return K.plate_legs(m, Plate(H, style=style), toe="pied_ours")
        return h_, c_, g_, l_

    h_, c_, g_, l_ = chev("lisse", False)
    O["Chevalier"] = {
        "Head": (h_, "Grand Heaume du Voile de Fer", "Harnois de Chevalier Ironveil. Un grand heaume à sommet plat renforcé d'une croix, sur un camail de mailles."),
        "Chest": (c_, "Harnois du Voile de Fer", "Harnois de Chevalier Ironveil. Un plastron en caisse riveté d'argent, des épaulières carrées et une longue jupe de mailles."),
        "Hands": (g_, "Gantelets du Voile de Fer", "Harnois de Chevalier Ironveil. Des gantelets de fer."),
        "Legs": (l_, "Jambières du Voile de Fer", "Harnois de Chevalier Ironveil. Des jambières de fer et des solerets en pied d'ours.")}
    h_, c_, g_, l_ = chev("royal", True)
    O["ChevalierRoyal"] = {
        "Head": (h_, "Heaume de la Tour d'Argent", "Harnois de Chevalier royal Ironveil. Un grand heaume au cimier en forme de tour crénelée, frisé d'argent."),
        "Chest": (c_, "Harnois de la Tour d'Argent", "Harnois de Chevalier royal Ironveil. Une cuirasse en caisse frisée de tours d'argent, des épaulières carrées et une cape courte aux armes."),
        "Hands": (g_, "Gantelets de la Tour d'Argent", "Harnois de Chevalier royal Ironveil. Des gantelets frisés d'argent."),
        "Legs": (l_, "Jambières de la Tour d'Argent", "Harnois de Chevalier royal Ironveil. Des jambières frisées et des solerets en pied d'ours.")}

    def mage_head():
        m = new_model("Head")
        wool = fabric(grey, kind="laine")
        kids = K.hood(m, wool, fabric(dark), metal_paint(silver), peak=True, tail=4)
        kids += K.veil(m, K.rk.mail(), y=-5, h=14)
        kids += octa(m, "Bandeau_Ardoise", (0, 9, 0), (38.5, 2.5, 37.5), stone(), 9.5)
        return head(m, kids)

    geo_robe = hem_paint(grey, H, 14, kind="tour")

    def geo_skirt(m, only):
        """Lourde robe de laine a pans, lestee d'ardoises cousues a l'ourlet."""
        return robe(m, geo_robe, only, name="Robe")

    def mage_chest():
        m = new_model("Chest")
        arm_u, arm_l = K.sleeve(m, fabric(grey, kind="laine"), cuff=metal_paint(silver), bell=True, lower_paint=fabric(dark))
        arm_u = arm_u + [box(m, "R-Ardoise_%d" % i, (-4 - i * 0.75, 11 - i * 3.5, 0), (14 + i, 2, 18 + i), stone()) for i in range(3)]
        chest_x = [rod(m, "Chaine_%d" % i, (-15 + i * 30, 12, 12.5), (15 - i * 30, -11, 12.8), 1.25, metal_paint(silver)) for i in range(2)]
        chest_x.append(box(m, "Tablette", (0, -2, 13.6), (7, 9, 1.5), stone()))
        belly_x = octa(m, "Ceinture_Chaines", (0, -6, 0), (31.5, 2, 25), metal_paint(silver), 4.25)
        return cloth_body(m, fabric(grey, kind="laine"), (arm_u, arm_l), [], chest_x=chest_x, belly_x=belly_x, pelvis_x=geo_skirt(m, (0, 1)))

    def mage_hands():
        m = new_model("Hands")
        return m, K.glove(m, K.wraps_paint(grey, silver[1]), stone(), cuff_h=8, flare=False, rings=((stone(), 3.5),))

    def mage_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(dark), leather_paint(K.DARK_LEATHER), waist_extra=geo_skirt(m, (2,)))

    O["Mage"] = {
        "Head": (mage_head, "Capuche du Géomancien Voilé", "Tenue de Mage Ironveil. Une lourde capuche de laine, un bandeau d'ardoise et le voile de mailles qui cache le visage."),
        "Chest": (mage_chest, "Robe du Géomancien Voilé", "Tenue de Mage Ironveil. Une robe de laine grise, des épaulières de dalles d'ardoise, des chaînes croisées et la tablette de pierre gravée."),
        "Hands": (mage_hands, "Bandes du Géomancien Voilé", "Tenue de Mage Ironveil. Des bandes de toile et des bracelets de pierre."),
        "Legs": (mage_legs, "Bas de Robe du Géomancien Voilé", "Tenue de Mage Ironveil. Le bas de la robe aux tours brodées et des bottes.")}

    def nob_head():
        m = new_model("Head")
        return head(m, K.chaperon(m, fabric(dark), fabric(grey), fabric(dark), side=-1, tail=22))

    def nob_chest():
        m = new_model("Chest")
        jack = quilted(grey, step=7)
        over = decorate(fabric(dark), any_side=lambda img, w, h, f: (rect(img, 0, 0, 6, h, K.GREY_FUR[0]), rect(img, w - 6, 0, w, h, K.GREY_FUR[0])))
        arm = K.sleeve(m, jack, cuff=metal_paint(silver))
        chest_x = [box(m, "R-Surcot", (-12, -2, 0), (8, 26, 25), over), box(m, "L-Surcot", (12, -2, 0), (8, 26, 25), over)]
        chest_x += K.chain_collar(m, metal_paint(silver), K.medallion(H, 7))
        chest_x += K.fur_mantle(m, fur_paint(H.fur), y=13, w=36, d=28, h=5)
        skirt = tunic(m, decorate(quilted(dark, step=7), any_side=lambda img, w, h, f: rect(img, 0, h - 8, w, h, K.GREY_FUR[0])), name="Basque")
        return cloth_body(m, jack, arm, [], pelvis_x=skirt, chest_x=chest_x, belly_x=K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(silver)))

    def nob_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(K.DARK_LEATHER), cuff=False, rings=((metal_paint(silver), 3.5),))

    def nob_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(dark), leather_paint(K.DARK_LEATHER), turn=leather_paint())

    O["Noble"] = {
        "Head": (nob_head, "Chaperon du Magistrat de Fer", "Tenue de Noble Ironveil. Un chaperon gris et noir, sa cornette sur l'épaule."),
        "Chest": (nob_chest, "Jaque du Magistrat de Fer", "Tenue de Noble Ironveil. Un jaque gris piqué serré, un surcot sans manches bordé de petit-gris et la chaîne d'office à la tour d'argent."),
        "Hands": (nob_hands, "Gants du Magistrat de Fer", "Tenue de Noble Ironveil. Des gants noirs et l'anneau d'office."),
        "Legs": (nob_legs, "Chausses du Magistrat de Fer", "Tenue de Noble Ironveil. Des chausses sombres et des bottes à revers.")}

    def patr_head():
        m = new_model("Head")
        p = Plate(H, K.STEEL_FER, style="grave")
        kids = K.great_helm(m, p, cross=True)
        kids += K.crown_ring(m, silver, y=19, x=34, z=34, points="fleuron", n=8, h=3)
        kids += K.mail_curtain(m, mail, y_top=-13, h=14, x=18.5, z=18, front=True)
        return head(m, kids)

    def patr_chest():
        m = new_model("Chest")
        p = Plate(H, K.STEEL_FER, style="grave")
        sh = K.square_pauldron(m, p, 21, 24)
        img = K.cape_image(H, 216, 380, 23, paint=fabric(dark), arms_w=150, fur_edge=22, fur_hem=36)
        chest_x = K.fur_mantle(m, fur_paint(H.fur), y=15, w=40, d=31, h=6) + K.cape(m, img, 40, 54, length=72, flare=9)
        chest_x.append(chest_quad(m, emblem_img(H, "tour", 13), 1, 13.6, name="Tour_Plastron"))
        thigh = [box(m, "R-Jupe_Mailles", (-1.25, -2, 0.5), (14.5, 22, 17.5), mail, hidden=("top",))] + tassets(m, p)
        return plate_body(m, p, sh, thigh, chest_x, K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(silver), y=-6.5), boxy=True)

    def patr_hands():
        m = new_model("Hands")
        return m, K.plate_gauntlet(m, Plate(H, K.STEEL_FER, style="grave"))

    def patr_legs():
        m = new_model("Legs")
        return K.plate_legs(m, Plate(H, K.STEEL_FER, style="grave"), toe="pied_ours")

    O["Patriarche"] = {
        "Head": (patr_head, "Heaume Couronné d'Aldric", "Harnois d'Aldric. Le grand heaume couronné du Patriarche, son long voile de mailles."),
        "Chest": (patr_chest, "Harnois du Voile d'Aldric", "Harnois d'Aldric. Une cuirasse en caisse gravée de tours, une pelisse de petit-gris et le long manteau aux armes du Voile de Fer."),
        "Hands": (patr_hands, "Gantelets d'Aldric", "Harnois d'Aldric. Des gantelets de fer gravé."),
        "Legs": (patr_legs, "Grèves d'Aldric", "Harnois d'Aldric. Des grèves gravées et des solerets en pied d'ours.")}
    return O


# ---------------------------------------------------------------------------------------------------------------------
# WARBANE : berserkers (fourrures, bronze, lamelles, masques) ; sang de boeuf, noir et bronze
# ---------------------------------------------------------------------------------------------------------------------
def warbane(H):
    O = {}
    blood, black, bronze = H.cloth, H.accent, H.metal
    band = metal_paint(bronze)
    lam = lamellar(bronze[0], bronze[1], bronze[2], (60, 20, 16))
    lam_dark = lamellar((70, 66, 70), (24, 22, 26), (130, 124, 132), bronze[1])

    def rec_head():
        m = new_model("Head")
        p = Plate(H, K.STEEL_NOIR)
        return head(m, K.spangenhelm(m, p, band, nasal=True) + K.mail_curtain(m, K.rk.mail(), y_top=3, h=16))

    def rec_chest():
        m = new_model("Chest")
        jerkin = straps(leather_paint(K.DARK_LEATHER), (40, 26, 20), bronze[0])
        arm = (K.pelt_shoulder(m, fur_paint(K.WOLF, 4), bone_paint) + octa(m, "R-Manche", (-0.25, -1.5, 0), (12, 18, 15), leather_paint(K.DARK_LEATHER), 2.5, top=False),
               octa(m, "R-Bandes", (0, 3, 0), (11, 11, 14.5), K.wraps_paint(K.LINEN, (60, 30, 20)), 2, top=False))
        # jupe de lanieres de cuir (pteryges), comme les cuirs du jeu
        pel_x = tunic(m, leather_paint(K.DARK_LEATHER, stitch=bronze[0]), rows=((11.0, 6.0), (9.0, 12.0)), edge="lanieres", edge_depth=4,
                      strips={"front": 5, "back": 5, "left": 4, "right": 4}, name="Lanieres")
        belly_x = K.belt(m, leather_paint(), band, y=-6)
        return cloth_body(m, jerkin, arm, [], pelvis_x=pel_x, belly_x=belly_x, chest_x=K.fur_mantle(m, fur_paint(K.WOLF, 3), y=13, w=36, d=28, h=5))

    def rec_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(K.DARK_LEATHER), K.wraps_paint(K.LINEN, (60, 30, 20)), cuff_h=12, flare=False)

    def rec_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(blood, kind="laine"), leather_paint(K.DARK_LEATHER), toe="none", wraps=K.wraps_paint(K.LINEN, (60, 30, 20)),
                           fur_top=fur_paint(K.WOLF))

    O["Recrue"] = {
        "Head": (rec_head, "Spangenhelm du Jeune Loup", "Tenue de Recrue Warbane. Un casque conique à bandes de bronze et à nasal, sur un camail."),
        "Chest": (rec_chest, "Jaque du Jeune Loup", "Tenue de Recrue Warbane. Un jaque de cuir noir sanglé sur une jupe de lanières, une peau de loup jetée sur les épaules et les avant-bras bandés."),
        "Hands": (rec_hands, "Gants du Jeune Loup", "Tenue de Recrue Warbane. Des gants de cuir et des bandes de lin."),
        "Legs": (rec_legs, "Braies du Jeune Loup", "Tenue de Recrue Warbane. Des braies de laine rouge, des molletières et des revers de loup.")}

    def chev(royal):
        def h_():
            m = new_model("Head")
            p = Plate(H, K.STEEL_NOIR)
            kids = K.spangenhelm(m, p, band, mask_paint=K.mask_paint_spectacle(p))
            kids += K.mail_curtain(m, K.rk.mail(), y_top=0, h=16, front=True)
            if royal:
                kids += octa(m, "Peau_Loup", (0, 21, -3), (30, 6, 30), fur_paint(K.WOLF), 8, bottom=False)
                kids += sym(m, box(m, "R-Oreille", (-8, 26, 4), (4, 5, 2), fur_paint(K.WOLF), q=roll(-15)))
                kids.append(box(m, "Museau_Loup", (0, 21, 15), (10, 5, 10), fur_paint(K.WOLF)))
                kids += sym(m, box(m, "R-Croc_Loup", (-3, 17.5, 19), (1.25, 3, 1.25), bone_paint))
                kids.append(rod(m, "Peau_Dos", (0, 20, -14), (0, -6, -20), 18, fur_paint(K.WOLF, 4)))
            return head(m, kids)

        def c_():
            m = new_model("Chest")
            p = Plate(H, K.STEEL_NOIR)
            l = lam_dark if royal else lam
            sh = K.lamellar_spaulder(m, l, band, 3)
            chest_x = K.fur_mantle(m, fur_paint(K.BEAR if royal else K.WOLF), y=14, w=40, d=31, h=7)
            if royal:
                img = K.cape_image(H, 200, 340, 9, paint=fur_paint(K.BEAR), band=False)
                chest_x += K.cape(m, img, 40, 54, length=64, flare=8)
                chest_x += octa(m, "Torque", (0, 15.5, 0), (22, 2, 21.5), band, 6)
            thigh = [box(m, "R-Jupe_Lamelles", (-1.25, 0, 0.5), (14.5, 18, 17.5), l, hidden=("top",))]
            m_, nodes = cloth_body(m, l, (sh + octa(m, "R-Manche", (-0.25, -1.5, 0), (12, 18, 15), K.rk.mail(), 2.5, top=False),
                                         octa(m, "R-Brassard", (0, 3, 0), (12.25, 11, 15.9), band, 2, top=False)),
                                   thigh, chest_x=chest_x, belly_x=K.belt(m, leather_paint(K.DARK_LEATHER), band, y=-6))
            return m_, nodes

        def g_():
            m = new_model("Hands")
            return m, K.glove(m, leather_paint(K.DARK_LEATHER), band, cuff_h=12, flare=royal)

        def l_():
            m = new_model("Legs")
            if royal:
                return K.plate_legs(m, Plate(H, K.STEEL_NOIR))
            return K.soft_legs(m, fabric(black, kind="laine"), leather_paint(K.DARK_LEATHER), toe="none", wraps=K.wraps_paint(K.DARK_LEATHER, bronze[0]),
                               fur_top=fur_paint(K.WOLF), knee=band)
        return h_, c_, g_, l_

    h_, c_, g_, l_ = chev(False)
    O["Chevalier"] = {
        "Head": (h_, "Casque à Masque du Berserker", "Harnois de Chevalier Warbane. Un casque conique au masque à lunettes, sur un camail qui couvre la gorge."),
        "Chest": (c_, "Lamellaire du Berserker", "Harnois de Chevalier Warbane. Une armure de lamelles de bronze lacées de cuir rouge, une pelisse de loup et des brassards de bronze."),
        "Hands": (g_, "Gants du Berserker", "Harnois de Chevalier Warbane. Des gants de cuir à manchettes de bronze."),
        "Legs": (l_, "Jambières du Berserker", "Harnois de Chevalier Warbane. Des braies noires, des molletières sanglées de bronze et des revers de loup.")}
    h_, c_, g_, l_ = chev(True)
    O["ChevalierRoyal"] = {
        "Head": (h_, "Casque du Loup de Guerre", "Harnois de Chevalier royal Warbane. Un casque à masque coiffé d'une tête de loup entière, sa peau tombant dans le dos."),
        "Chest": (c_, "Lamellaire du Loup de Guerre", "Harnois de Chevalier royal Warbane. Des lamelles d'acier noir lacées de bronze, le torque de bronze et un manteau en peau d'ours."),
        "Hands": (g_, "Gants du Loup de Guerre", "Harnois de Chevalier royal Warbane. Des gants à manchettes de bronze."),
        "Legs": (l_, "Jambières du Loup de Guerre", "Harnois de Chevalier royal Warbane. Des jambières d'acier noir.")}

    def mage_head():
        m = new_model("Head")
        kids = K.hood(m, fur_paint(K.BEAR), leather_paint(K.DARK_LEATHER), band, peak=False)
        kids += K.antlers(m, bone_paint, y=15)
        for i, x in enumerate((-9, -4.5, 0, 4.5, 9)):
            kids.append(box(m, "Perle_Os_%d" % i, (x, 7, 18.4), (2, 2.5, 1), bone_paint if i % 2 == 0 else band))
        return head(m, kids)

    def mage_chest():
        m = new_model("Chest")
        hide = leather_paint(((126, 92, 62), (66, 44, 28), (176, 140, 100)))
        strips = K.tabard(H, 16, 34, paint=hide, tip=0.0)
        for x in range(len(strips[0])):
            cut = int(10 * abs(((x / 9.0) % 1) - 0.5) * 2) if (x // 9) % 2 else 0
            for y in range(len(strips) - 12 - cut, len(strips)):
                if (x % 9) in (0, 8):
                    strips[y][x][3] = 0
        arm = (K.pelt_shoulder(m, fur_paint(K.BEAR, 4)) + octa(m, "R-Manche", (-0.25, -1.5, 0), (12, 18, 15), hide, 2.5, top=False),
               octa(m, "R-Bandes", (0, 3, 0), (11, 11, 14.5), K.wraps_paint(K.DARK_LEATHER, blood[0]), 2, top=False))
        chest_x = K.fur_mantle(m, fur_paint(K.BEAR, 3), y=13, w=40, d=31, h=8)
        for i in range(7):
            import math
            a = math.radians(-60 + i * 20)
            chest_x.append(box(m, "Collier_Os_%d" % i, (math.sin(a) * 9, 7 - math.cos(a) * 4, 12.8), (1.5, 3.5, 1), bone_paint))
        # pagne de peaux dechirees, et par-dessus les deux pans de lanieres
        pel_x = tunic(m, hide, rows=((12.0, 6.0), (12.0, 14.0)), edge="dechire", edge_depth=9, strips={"left": 3, "right": 3}, name="Peaux")
        pel_x += tabard_panels(m, strips, z=12.4, rows=((12.0, 7.0), (13.0, 15.0)), name="Lanieres")
        return cloth_body(m, decorate(hide, front=lambda img, w, h: [K.stroke(img, [(w * 0.3, h * 0.2 + k * 8), (w * 0.7, h * 0.2 + k * 8 + 4)], blood[0], 1) for k in range(3)]),
                          arm, [], chest_x=chest_x, pelvis_x=pel_x, belly_x=K.belt(m, leather_paint(K.DARK_LEATHER), bone_paint, y=-6))

    def mage_hands():
        m = new_model("Hands")
        return m, K.glove(m, K.wraps_paint(K.DARK_LEATHER, blood[0]), bone_paint, cuff_h=9, flare=False, rings=((bone_paint, 3.5),))

    def mage_legs():
        m = new_model("Legs")
        return K.soft_legs(m, leather_paint(((126, 92, 62), (66, 44, 28), (176, 140, 100))), leather_paint(K.DARK_LEATHER), toe="none",
                           wraps=K.wraps_paint(K.DARK_LEATHER, blood[0]), fur_top=fur_paint(K.BEAR))

    O["Mage"] = {
        "Head": (mage_head, "Coiffe du Chaman de Guerre", "Tenue de Mage Warbane. Une capuche en peau d'ours couronnée de bois de cerf, un rang de perles d'os sur le front."),
        "Chest": (mage_chest, "Peaux du Chaman de Guerre", "Tenue de Mage Warbane. Des peaux tannées marquées de sang, une pelisse d'ours, un collier d'os et un pagne de lanières."),
        "Hands": (mage_hands, "Bandes du Chaman de Guerre", "Tenue de Mage Warbane. Des bandes de cuir rouge et des bracelets d'os."),
        "Legs": (mage_legs, "Braies du Chaman de Guerre", "Tenue de Mage Warbane. Des braies de peau, des molletières et des revers d'ours.")}

    def nob_head():
        m = new_model("Head")
        kids = K.chapka(m, fur_paint(K.WOLF), fabric(blood), tall=8)
        kids += octa(m, "Cercle_Bronze", (0, 8.75, -0.25), (37.75, 2, 37.25), band, 9.25)
        return head(m, kids)

    def nob_chest():
        m = new_model("Chest")
        coat = hem_paint(blood, H, 10, kind="crocs")
        arm = K.sleeve(m, coat, cuff=fur_paint(K.BEAR))
        chest_x = K.fur_mantle(m, fur_paint(K.BEAR, 3), y=12, w=42, d=33, h=10)
        chest_x += sym(m, box(m, "R-Revers_Fourrure", (-11, 0, 12.85), (6, 22, 1.5), fur_paint(K.BEAR, 4), hidden=("back",)))
        chest_x += octa(m, "Torque", (0, 15.5, 0), (22, 2.5, 21.5), band, 6)
        belly_x = octa(m, "Ceinture_Large", (0, -5, 0), (31.5, 6, 25), decorate(leather_paint(K.DARK_LEATHER), any_side=lambda img, w, h, f: [rect(img, x, 3, x + 8, h - 3, bronze[0]) for x in range(2, w, 14)]), 4.5)
        # long manteau ouvert jusqu'au genou, pans evases ; les braies noires dans la fente
        skirt = tunic(m, coat, rows=((13.0, 5.0), (15.0, 13.0)), slit=7.0, under=fabric(black, kind="laine"), name="Manteau")
        return cloth_body(m, fabric(black), arm, [], chest_x=chest_x, belly_x=belly_x, pelvis_x=skirt)

    def nob_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(K.DARK_LEATHER), band, cuff_h=8, flare=False, rings=((band, 3.5),))

    def nob_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(black, kind="laine"), leather_paint(K.DARK_LEATHER), fur_top=fur_paint(K.BEAR))

    O["Noble"] = {
        "Head": (nob_head, "Bonnet du Jarl", "Tenue de Noble Warbane. Un bonnet de loup ceint d'un cercle de bronze."),
        "Chest": (nob_chest, "Manteau du Jarl", "Tenue de Noble Warbane. Un long manteau rouge sang ouvert sur des revers d'ours, le torque de bronze et la large ceinture plaquée."),
        "Hands": (nob_hands, "Gants du Jarl", "Tenue de Noble Warbane. Des gants noirs et l'anneau de bronze."),
        "Legs": (nob_legs, "Bottes du Jarl", "Tenue de Noble Warbane. Des braies noires et des bottes à revers d'ours.")}

    def patr_head():
        m = new_model("Head")
        p = Plate(H, K.STEEL_NOIR, style="grave")
        kids = K.spangenhelm(m, p, band, mask_paint=K.mask_paint_spectacle(p))
        kids += K.horns(m, K.rk.ivory, y=12)
        kids += K.mail_curtain(m, K.rk.mail(), y_top=0, h=16, front=True)
        kids += octa(m, "Couronne_Bronze", (0, 8.75, 0), (36, 2.5, 35), band, 7.5)
        return head(m, kids)

    def patr_chest():
        m = new_model("Chest")
        p = Plate(H, K.STEEL_NOIR, style="grave")
        sh = K.rk.pauldron(m, p, p.frieze) + K.pelt_shoulder(m, fur_paint(K.BEAR, 4))
        img = K.cape_image(H, 216, 380, 23, paint=fur_paint(K.BEAR), band=False, arms_w=0)
        chest_x = K.fur_mantle(m, fur_paint(K.BEAR, 4), y=15, w=42, d=33, h=8) + K.cape(m, img, 42, 58, length=74, flare=10)
        chest_x += octa(m, "Torque", (0, 17, 0), (22, 2.5, 21.5), band, 6)
        thigh = [box(m, "R-Jupe_Lamelles", (-1.25, -1, 0.5), (14.5, 20, 17.5), lam_dark, hidden=("top",))] + tassets(m, p)
        return plate_body(m, p, sh, thigh, chest_x, K.belt(m, leather_paint(K.DARK_LEATHER), band, y=-6.5))

    def patr_hands():
        m = new_model("Hands")
        return m, K.plate_gauntlet(m, Plate(H, K.STEEL_NOIR, style="grave"), claws=band)

    def patr_legs():
        m = new_model("Legs")
        return K.plate_legs(m, Plate(H, K.STEEL_NOIR, style="grave"))

    O["Patriarche"] = {
        "Head": (patr_head, "Heaume Cornu de Grath", "Harnois de Grath. Le casque à masque du Patriarche, ses grandes cornes d'ivoire et son cercle de bronze."),
        "Chest": (patr_chest, "Harnois de Grath", "Harnois de Grath. Une cuirasse d'acier noir gravée de crocs, une peau d'ours sur l'épaule, le torque et le manteau d'ours."),
        "Hands": (patr_hands, "Gantelets de Grath", "Harnois de Grath. Des gantelets noirs aux griffes de bronze."),
        "Legs": (patr_legs, "Grèves de Grath", "Harnois de Grath. Des grèves d'acier noir gravé.")}
    return O


# ---------------------------------------------------------------------------------------------------------------------
# FROSTGUARD : givre (flocons, glace, fourrures blanches), steppes du nord ; bleu glace, blanc et argent
# ---------------------------------------------------------------------------------------------------------------------
def frostguard(H):
    O = {}
    ice_c, white, silver = H.cloth, H.accent, H.metal
    ice = K.glow_paint(K.ICE[0], K.ICE[1])
    fur = fur_paint(K.WHITE_FUR)
    lam = lamellar(K.STEEL_GIVRE[0], K.STEEL_GIVRE[1], K.STEEL_GIVRE[2], ice_c[2])

    def rec_head():
        m = new_model("Head")
        return head(m, K.chapka(m, fur, fabric(ice_c), tall=9, ear_flaps=True) + [quad(m, "Flocon", (0, 12.5, 18.7), emblem_img(H, "flocon", 7))])

    def rec_chest():
        m = new_model("Chest")
        coat = quilted(ice_c)
        arm = K.sleeve(m, coat, cuff=fur)
        chest_x = K.fur_mantle(m, fur, y=13, w=36, d=28, h=5)
        skirt = tunic(m, decorate(coat, any_side=lambda img, w, h, f: rect(img, 0, h - 7, w, h, K.WHITE_FUR[1])), name="Pelisse")
        return cloth_body(m, buttons(coat, H, 8), arm, [], pelvis_x=skirt, chest_x=chest_x, belly_x=K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(silver)))

    def rec_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(((210, 214, 220), (130, 136, 146), (244, 246, 250))), fur)

    def rec_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(ice_c, kind="laine"), leather_paint(((210, 214, 220), (130, 136, 146), (244, 246, 250))), fur_top=fur)

    O["Recrue"] = {
        "Head": (rec_head, "Chapka de la Garde du Givre", "Tenue de Recrue Frostguard. Une chapka de fourrure blanche à oreillettes, le flocon d'argent au front."),
        "Chest": (rec_chest, "Manteau de la Garde du Givre", "Tenue de Recrue Frostguard. Un long manteau matelassé bleu glace, boutonné d'argent, au col de fourrure."),
        "Hands": (rec_hands, "Moufles de la Garde du Givre", "Tenue de Recrue Frostguard. Des gants de cuir blanc aux revers de fourrure."),
        "Legs": (rec_legs, "Bottes de la Garde du Givre", "Tenue de Recrue Frostguard. Des braies de laine et des bottes fourrées.")}

    def chev(royal):
        def h_():
            m = new_model("Head")
            p = Plate(H, style="royal" if royal else "lisse")
            kids = K.conical_helm(m, p, metal_paint(silver), spike=10, aventail=K.rk.mail(hem=silver[0]))
            if royal:
                kids += K.ice_crown(m, ice, y=9, n=9, r=19)
            return head(m, kids)

        def c_():
            m = new_model("Chest")
            p = Plate(H, style="royal" if royal else "lisse")
            sh = K.crystal_spaulder(m, p.frieze, ice, 3)
            chest_x = K.fur_mantle(m, fur, y=14, w=38, d=30, h=6)
            if royal:
                img = K.cape_image(H, 200, 340, 17, paint=fur_paint(K.WHITE_FUR), band=False, arms_w=100)
                chest_x += K.cape(m, img, 40, 54, length=64, flare=8)
            thigh = [box(m, "R-Jupe_Lamelles", (-1.25, 0, 0.5), (14.5, 18, 17.5), lam, hidden=("top",))]
            return plate_body(m, p, sh, thigh, chest_x, K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(silver), y=-6.5),
                              chest_paint=lam if not royal else None, belly_paint=lam, pelvis_paint=lam)

        def g_():
            m = new_model("Hands")
            return m, K.rk.plate_gauntlet(m, Plate(H, style="royal" if royal else "lisse"), (), [box(m, "R-Glace_Main", (-6.25, 1, 0), (1, 3, 3), ice)])

        def l_():
            m = new_model("Legs")
            return K.plate_legs(m, Plate(H, style="royal" if royal else "lisse"))
        return h_, c_, g_, l_

    h_, c_, g_, l_ = chev(False)
    O["Chevalier"] = {
        "Head": (h_, "Casque à Pointe du Bouclier de Givre", "Harnois de Chevalier Frostguard. Un casque conique à haute pointe, un nasal et un camail de mailles."),
        "Chest": (c_, "Lamellaire du Bouclier de Givre", "Harnois de Chevalier Frostguard. Une armure de lamelles d'acier givré, des épaulières hérissées de glace et un col de fourrure blanche."),
        "Hands": (g_, "Gantelets du Bouclier de Givre", "Harnois de Chevalier Frostguard. Des gantelets d'acier givré, un éclat de glace au dos de la main."),
        "Legs": (l_, "Jambières du Bouclier de Givre", "Harnois de Chevalier Frostguard. Des jambières d'acier givré.")}
    h_, c_, g_, l_ = chev(True)
    O["ChevalierRoyal"] = {
        "Head": (h_, "Casque de la Couronne de Givre", "Harnois de Chevalier royal Frostguard. Un casque à pointe ceint d'une couronne de stalactites."),
        "Chest": (c_, "Harnois de la Couronne de Givre", "Harnois de Chevalier royal Frostguard. Une cuirasse frisée de flocons, des épaulières de glace et un manteau de fourrure blanche aux armes."),
        "Hands": (g_, "Gantelets de la Couronne de Givre", "Harnois de Chevalier royal Frostguard. Des gantelets frisés d'argent."),
        "Legs": (l_, "Jambières de la Couronne de Givre", "Harnois de Chevalier royal Frostguard. Des jambières frisées de flocons.")}

    def mage_head():
        m = new_model("Head")
        kids = K.hood(m, fur, fabric(ice_c), metal_paint(silver), peak=False)
        kids += K.ice_crown(m, ice, y=12, n=9, r=19.5)
        return head(m, kids)

    frost_robe = decorate(hem_paint(white, H, 16, kind="flocon"), any_side=lambda img, w, h, f: rect(img, 0, h - 6, w, h, K.WHITE_FUR[1]))

    def frost_skirt(m, only):
        """Manteau long a pans, ourlet de flocons borde de fourrure blanche."""
        return robe(m, frost_robe, only, name="Manteau")

    def mage_chest():
        m = new_model("Chest")
        coat = decorate(fabric(white, kind="laine"), any_side=lambda img, w, h, f: rect(img, 0, h - 10, w, h, K.WHITE_FUR[1]))
        arm = K.sleeve(m, fabric(white, kind="laine"), cuff=fur, bell=True, lower_paint=fabric(ice_c))
        chest_x = [box(m, "Plastron_Glace", (0, 2, 12.6), (14, 16, 1.5), ice), box(m, "Plastron_Cadre", (0, 2, 12.2), (16, 18, 1), metal_paint(silver))]
        chest_x += K.fur_mantle(m, fur, y=12, w=40, d=31, h=8)
        chest_x += [chest_quad(m, K.stole(H, 6, 42, shade(ice_c[2], 0.9), "flocon"), -8, 13.1, x=-8, name="Chale_D"),
                    chest_quad(m, K.stole(H, 6, 42, shade(ice_c[2], 0.9), "flocon"), -8, 13.1, x=8, name="Chale_G")]
        return cloth_body(m, coat, arm, [], chest_x=chest_x, belly_x=K.belt(m, metal_paint(silver), ice), pelvis_x=frost_skirt(m, (0, 1)))

    def mage_hands():
        m = new_model("Hands")
        return m, K.glove(m, fabric(ice_c), fur, cuff_h=7, flare=False, rings=((ice, 3.5),))

    def mage_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(ice_c), leather_paint(((210, 214, 220), (130, 136, 146), (244, 246, 250))), fur_top=fur,
                           waist_extra=frost_skirt(m, (2,)))

    O["Mage"] = {
        "Head": (mage_head, "Capuche de la Mage-Bouclier", "Tenue de Mage Frostguard. Une capuche de fourrure blanche couronnée de stalactites."),
        "Chest": (mage_chest, "Manteau de la Mage-Bouclier", "Tenue de Mage Frostguard. Un long manteau de laine blanche, un plastron de glace vive serti d'argent, une pelisse et le châle aux flocons."),
        "Hands": (mage_hands, "Mitaines de la Mage-Bouclier", "Tenue de Mage Frostguard. Des mitaines bleu glace et la bague de glace."),
        "Legs": (mage_legs, "Bas de Manteau de la Mage-Bouclier", "Tenue de Mage Frostguard. Le bas du manteau brodé de flocons et des bottes fourrées.")}

    kaftan_robe = decorate(brocade(ice_c, silver[0], "flocon", 20, 0.45), any_side=lambda img, w, h, f: rect(img, 0, h - 9, w, h, K.SABLE[0]))

    def kaftan_skirt(m, only):
        """Caftan a pans jusqu'aux chevilles, ouvert devant sur la soie blanche, ourlet de zibeline."""
        return robe(m, kaftan_robe, only, slit=4.0, under=fabric(white, kind="soie"), name="Caftan")

    def boyard(grand):
        def h_():
            m = new_model("Head")
            kids = K.chapka(m, fur_paint(K.SABLE), brocade(ice_c, silver[0], "flocon", 14, 0.5), tall=22 if not grand else 18)
            if grand:
                kids += K.ice_crown(m, ice, y=24, n=9, r=17)
                kids += K.crown_ring(m, silver, y=26.5, x=30, z=30, points="glace", n=8, h=2, gem=K.ICE, name="Couronne")
            kids.append(quad(m, "Joyau", (0, 15, 18.9), emblem_img(H, "flocon", 7)))
            return head(m, kids)

        def c_():
            m = new_model("Chest")
            kaftan = brocade(ice_c, silver[0], "flocon", 20, 0.45)
            arm = K.sleeve(m, kaftan, cuff=fur_paint(K.SABLE), hanging=(kaftan, 26) if grand else None, bell=grand, lower_paint=fabric(white))
            chest_x = octa(m, "Col_Montant", (0, 14.5, -0.5), (24, 6, 23.5), fur_paint(K.SABLE), 5.5)
            if grand:
                img = K.cape_image(H, 216, 380, 23, paint=kaftan, fur_edge=22, fur_hem=36, arms_w=140, fur=K.WHITE_FUR)
                chest_x += K.cape(m, img, 40, 56, length=74, flare=10)
                chest_x += K.chain_collar(m, metal_paint(silver), K.medallion(H, 8))
            return cloth_body(m, buttons(kaftan, H, 7, frogs=True), arm, [], chest_x=chest_x, pelvis_x=kaftan_skirt(m, (0, 1)),
                              belly_x=K.sash(m, fabric(white, kind="soie"), tails=12))

        def g_():
            m = new_model("Hands")
            return m, K.glove(m, leather_paint(((210, 214, 220), (130, 136, 146), (244, 246, 250))), cuff=False, rings=((ice, 3.5), (metal_paint(silver), -1.5)))

        def l_():
            m = new_model("Legs")
            return K.soft_legs(m, fabric(ice_c), leather_paint(((150, 30, 40), (70, 10, 16), (210, 80, 90))), waist_extra=kaftan_skirt(m, (2,)))
        return h_, c_, g_, l_

    h_, c_, g_, l_ = boyard(False)
    O["Noble"] = {
        "Head": (h_, "Haute Chapka du Boyard", "Tenue de Noble Frostguard. Une haute chapka de zibeline au fond de brocart, le flocon d'argent au front."),
        "Chest": (c_, "Caftan du Boyard", "Tenue de Noble Frostguard. Un long caftan de brocart bleu glace aux brandebourgs d'argent, au col montant de zibeline, serré d'une ceinture de soie blanche."),
        "Hands": (g_, "Gants du Boyard", "Tenue de Noble Frostguard. Des gants blancs et les bagues de glace."),
        "Legs": (l_, "Bas de Caftan du Boyard", "Tenue de Noble Frostguard. Le bas du caftan et des bottes de cuir rouge.")}
    h_, c_, g_, l_ = boyard(True)
    O["Patriarche"] = {
        "Head": (h_, "Couronne de Givre de Kaelen", "Habit de Kaelen. La chapka du Patriarche, ceinte d'une couronne d'argent et de stalactites."),
        "Chest": (c_, "Grand Caftan de Kaelen", "Habit de Kaelen. Le grand caftan aux manches pendantes, la chaîne au flocon et le long manteau bordé de fourrure blanche aux armes."),
        "Hands": (g_, "Gants de Kaelen", "Habit de Kaelen. Des gants blancs et les anneaux du Patriarche."),
        "Legs": (l_, "Bas de Caftan de Kaelen", "Habit de Kaelen. Le bas du caftan et des bottes de cuir rouge."),
        "robe": True}
    return O


# ---------------------------------------------------------------------------------------------------------------------
# SPELLWEAVE : tisserands d'arcane (entrelacs, fils, voiles, rubans) ; violet, rose et argent
# ---------------------------------------------------------------------------------------------------------------------
def spellweave(H):
    O = {}
    violet, rose, silver = H.cloth, H.accent, H.metal
    silk_v, silk_r = fabric(violet, kind="soie"), fabric(rose, kind="soie")
    woven = brocade(violet, silver[0], "entrelacs", 18, 0.5)
    thread = K.glow_paint((240, 150, 255), (255, 240, 255))

    def ribbons(m, n=3, y=20, z=-14, length=30, name="Ruban"):
        kids = []
        for i in range(n):
            x = (i - (n - 1) / 2.0) * 6
            kids.append(plank(m, "%s_%d" % (name, i), (x * 1.4, y - length, z - 8 - i * 2), (x, y, z), 3, 0.75, silk_r))
        return kids

    def rec_head():
        m = new_model("Head")
        kids = K.turban_wrap(m, K.turban_paint(violet, silver[0]), y=8, x=37, z=36, rings=2)
        kids.append(plank(m, "Pan_Coiffe", (0, -10, -22), (0, 10, -18), 10, 1, silk_r))
        return head(m, kids)

    def rec_chest():
        m = new_model("Chest")
        tun = hem_paint(violet, H, 10, kind="entrelacs")
        arm = K.sleeve(m, silk_r, cuff=metal_paint(silver))
        scarf = rod(m, "Echarpe", (-13, 13, 12.9), (12, -12, 13), 5, silk_r)
        skirt = tunic(m, tun, edge="frange", edge_depth=5, edge_metal=silver, name="Tunique")
        return cloth_body(m, woven, arm, [], chest_x=[scarf], belly_x=K.sash(m, silk_r, tails=10), pelvis_x=skirt)

    def rec_hands():
        m = new_model("Hands")
        return m, K.glove(m, silk_v, K.wraps_paint(rose, silver[0]), cuff_h=9, flare=False)

    def rec_legs():
        m = new_model("Legs")
        return K.soft_legs(m, silk_v, leather_paint(((70, 40, 80), (30, 14, 36), (120, 80, 130))), baggy=True, toe="none", turn=silk_r)

    O["Recrue"] = {
        "Head": (rec_head, "Coiffe de l'Apprenti Tisseur", "Tenue de Recrue Spellweave. Une coiffe de soie violette enroulée, un pan rose tombant dans le dos."),
        "Chest": (rec_chest, "Tunique de l'Apprenti Tisseur", "Tenue de Recrue Spellweave. Une tunique tissée d'entrelacs d'argent frangée d'argent, des manches de soie rose et l'écharpe croisée."),
        "Hands": (rec_hands, "Mitaines de l'Apprenti Tisseur", "Tenue de Recrue Spellweave. Des mitaines de soie et des bandes tissées."),
        "Legs": (rec_legs, "Braies de l'Apprenti Tisseur", "Tenue de Recrue Spellweave. Des braies bouffantes de soie et des chaussons.")}

    def chev(royal):
        def h_():
            m = new_model("Head")
            p = Plate(H, style="royal" if royal else "lisse")
            kids = K.sallet(m, p)
            kids += ribbons(m, 3 if not royal else 5, y=16, z=-16, length=30 if not royal else 40)
            if royal:
                kids += K.crown_ring(m, silver, y=17.5, x=32, z=31, points="rayon", n=8, h=2.5, gem=H.gem)
            return head(m, kids)

        def c_():
            m = new_model("Chest")
            p = Plate(H, style="royal" if royal else "lisse")
            woven_plates = lamellar(H.steel[0], H.steel[1], H.steel[2], rose[0], row=8, col=6)
            sh = K.lamellar_spaulder(m, woven_plates, p.gold, 2)
            chest_x = [rod(m, "Echarpe", (-14, 13, 13.5), (12, -12, 13.6), 5, silk_r)]
            if royal:
                img = K.cape_image(H, 200, 340, 33, paint=fabric(rose, kind="soie"), arms_w=100)
                chest_x += K.cape(m, img, 38, 54, length=64, flare=9)
                chest_x += ribbons(m, 4, y=14, z=-16, length=44, name="Ruban_Dos")
            thigh = [box(m, "R-Jupe_Tissee", (-1.25, 1, 0.5), (14.5, 17, 17.5), woven, hidden=("top",))]
            return plate_body(m, p, sh, thigh, chest_x, K.sash(m, silk_r, tails=12, y=-5), chest_paint=woven_plates if not royal else None,
                              belly_paint=woven_plates, pelvis_paint=woven)

        def g_():
            m = new_model("Hands")
            return m, K.plate_gauntlet(m, Plate(H, style="royal" if royal else "lisse"))

        def l_():
            m = new_model("Legs")
            return K.plate_legs(m, Plate(H, style="royal" if royal else "lisse"), toe="poulaine")
        return h_, c_, g_, l_

    h_, c_, g_, l_ = chev(False)
    O["Chevalier"] = {
        "Head": (h_, "Salade de la Lame Tisseuse", "Harnois de Chevalier Spellweave. Une salade d'acier argenté d'où s'échappent des rubans de soie rose."),
        "Chest": (c_, "Brigandine de la Lame Tisseuse", "Harnois de Chevalier Spellweave. Des plaques d'acier lacées comme un tissage, une jupe tissée d'entrelacs et l'écharpe de soie."),
        "Hands": (g_, "Gantelets de la Lame Tisseuse", "Harnois de Chevalier Spellweave. Des gantelets d'acier argenté."),
        "Legs": (l_, "Jambières de la Lame Tisseuse", "Harnois de Chevalier Spellweave. Des jambières fines et des solerets à la poulaine.")}
    h_, c_, g_, l_ = chev(True)
    O["ChevalierRoyal"] = {
        "Head": (h_, "Salade de la Trame Royale", "Harnois de Chevalier royal Spellweave. Une salade couronnée, cinq longs rubans de soie flottant derrière elle."),
        "Chest": (c_, "Harnois de la Trame Royale", "Harnois de Chevalier royal Spellweave. Une cuirasse frisée d'entrelacs, une cape de soie rose et des rubans qui flottent au vent."),
        "Hands": (g_, "Gantelets de la Trame Royale", "Harnois de Chevalier royal Spellweave. Des gantelets frisés d'argent."),
        "Legs": (l_, "Jambières de la Trame Royale", "Harnois de Chevalier royal Spellweave. Des jambières frisées d'entrelacs.")}

    def mage_head(grand=False):
        def build():
            m = new_model("Head")
            kids = K.hood(m, silk_v, silk_r, metal_paint(silver), peak=False, x=38, z=37)
            kids += K.halo(m, silver, size=40 if grand else 34, y=10, z=-20)       # roue de rouet derriere la tete
            import math
            for i in range(7):                                                 # diademe de fils lumineux
                a = math.radians(-90 + i * 30)
                kids.append(box(m, "Fil_%d" % i, (math.sin(a) * 19.5, 12 + abs(math.sin(a)) * 2, math.cos(a) * 19.5), (1, 6, 1), thread,
                                q=qm(yaw(math.degrees(a)), tilt(-20))))
            if grand:
                kids += K.turban_wrap(m, K.turban_paint(violet, silver[0]), y=17, x=32, z=31, rings=3)
                kids += K.crown_ring(m, silver, y=15, x=39, z=38, points="rayon", n=10, h=2.5, gem=H.gem)
            return head(m, kids)
        return build

    weave_robe = hem_paint(violet, H, 14, 18, "entrelacs")

    def weave_skirt(m, only):
        return robe(m, weave_robe, only, name="Robe")

    def mage_chest(grand=False):
        def build():
            m = new_model("Chest")
            arm_u, arm_l = K.sleeve(m, silk_v, cuff=metal_paint(silver), bell=True, lower_paint=silk_r, hanging=(woven, 28))
            arm_u.append(rod(m, "R-Fil_Bras", (-7, 12, 8), (-7, -9, -8), 0.75, thread))
            arm_l.append(rod(m, "R-Fil_Poignet", (-7, 7, 8), (-7, -3, -8), 0.75, thread))
            chest_x = octa(m, "Chale", (0, 11, -0.5), (38, 9, 30), K.turban_paint(rose, silver[0]), 9)
            chest_x.append(chest_quad(m, K.stole(H, 7, 34, shade(rose[0], 0.85), "entrelacs"), -4, 13.4, x=5.5, name="Etole"))
            belly_x = K.sash(m, silk_r, tails=10)
            belly_x += [box(m, "Bobine", (13, -9, 11), (3, 6, 3), fabric(((150, 110, 70), (90, 60, 40), (200, 160, 110)))),
                        box(m, "Bobine_Fil", (13, -9, 11), (3.6, 4, 3.6), thread)]
            pel_x = weave_skirt(m, (0, 1))
            # sur-jupe de rubans de soie rose, plus courte et plus evasee (superposition comme les robes du jeu)
            pel_x += K.panel_skirt(m, hem_paint(rose, H, 6, 0, "entrelacs"), ((12.0, 9.0), (10.0, 17.0)), None, x=15.6, z=12.4,
                                   strips={"front": 6, "back": 6, "left": 4, "right": 4}, edge="pointes", edge_depth=6, edge_metal=silver,
                                   name="Rubans")
            if grand:
                img = K.cape_image(H, 216, 380, 23, paint=woven, fur_edge=0, arms_w=140)
                chest_x += K.cape(m, img, 40, 58, length=74, flare=10)
                chest_x += ribbons(m, 4, y=14, z=-18, length=48, name="Ruban_Dos")
            robe = crossover(silk_v, H, rose[1])
            return cloth_body(m, robe, (arm_u, arm_l), [], chest_x=chest_x, belly_x=belly_x, belly=silk_v, pelvis=silk_v, pelvis_x=pel_x)
        return build

    def mage_hands():
        m = new_model("Hands")
        return m, K.glove(m, silk_v, K.wraps_paint(rose, silver[0]), cuff_h=8, flare=False, rings=((thread, 3.5), (thread, -1.5)))

    def mage_legs():
        m = new_model("Legs")
        return K.soft_legs(m, silk_r, silk_v, toe="chausson", waist_extra=weave_skirt(m, (2,)))

    O["Mage"] = {
        "Head": (mage_head(), "Capuche de la Tisserande d'Arcane", "Tenue de Mage Spellweave. Une capuche de soie, un diadème de fils de lumière et la roue de rouet d'argent qui tourne derrière la tête."),
        "Chest": (mage_chest(), "Robe de la Tisserande d'Arcane", "Tenue de Mage Spellweave. Une robe de soie croisée bordée de rose sous une sur-jupe de rubans roses, un châle tissé, l'étole aux entrelacs, des manches pendantes, des fils de lumière autour des bras et la bobine d'arcane à la ceinture."),
        "Hands": (mage_hands, "Mitaines de la Tisserande d'Arcane", "Tenue de Mage Spellweave. Des mitaines de soie et deux anneaux de fil lumineux."),
        "Legs": (mage_legs, "Bas de Robe de la Tisserande d'Arcane", "Tenue de Mage Spellweave. Le bas de la robe brodé d'entrelacs et des chaussons de soie.")}

    def nob_head():
        m = new_model("Head")
        kids = K.turban_wrap(m, K.turban_paint(violet, silver[0]), y=8, x=38, z=37, rings=4)
        kids.append(quad(m, "Joyau", (0, 15, 19.4), emblem_img(H, "entrelacs", 7)))
        kids.append(plank(m, "Pan_Coiffe", (6, -8, -24), (4, 16, -18), 9, 1, silk_r))
        return head(m, kids)

    def dame_skirt(m, only):
        """Robe de brocart a pans, bas festonne borde d'argent."""
        return robe(m, brocade(violet, silver[0], "entrelacs", 18, 0.5), only, edge="festons", edge_depth=6, edge_metal=silver, name="Robe")

    def nob_chest():
        m = new_model("Chest")
        gown = brocade(violet, silver[0], "entrelacs", 18, 0.5)
        arm = K.sleeve(m, gown, bell=True, cuff=metal_paint(silver), lower_paint=silk_r)
        chest_x = [chest_quad(m, K.stole(H, 9, 40, shade(rose[2], 0.9), "entrelacs"), -8, 13.1, name="Panneau")]
        chest_x.append(rod(m, "Echarpe", (13, 13, 12.9), (-12, -12, 13.2), 4, silk_r))
        return cloth_body(m, gown, arm, [], chest_x=chest_x, belly_x=K.belt(m, metal_paint(silver), gem_paint(H.gem)), pelvis_x=dame_skirt(m, (0, 1)))

    def nob_hands():
        m = new_model("Hands")
        return m, K.glove(m, silk_v, cuff=False, rings=((gem_paint(H.gem), 3.5), (metal_paint(silver), -1.5)))

    def nob_legs():
        m = new_model("Legs")
        return K.soft_legs(m, silk_r, silk_v, toe="chausson", waist_extra=dame_skirt(m, (2,)))

    O["Noble"] = {
        "Head": (nob_head, "Coiffe de la Dame des Fils", "Tenue de Noble Spellweave. Une haute coiffe de soie enroulée, le joyau aux entrelacs."),
        "Chest": (nob_chest, "Robe de la Dame des Fils", "Tenue de Noble Spellweave. Une robe de brocart tissé d'entrelacs d'argent au bas festonné, son panneau brodé et l'écharpe de soie rose."),
        "Hands": (nob_hands, "Gants de la Dame des Fils", "Tenue de Noble Spellweave. Des gants de soie et les bagues de la maison."),
        "Legs": (nob_legs, "Bas de Robe de la Dame des Fils", "Tenue de Noble Spellweave. Le bas de la robe et des chaussons de soie.")}

    O["Patriarche"] = {
        "Head": (mage_head(True), "Grande Coiffe de Seraphina", "Regalia de Seraphina. La capuche de la Grande Tisserande, sa haute coiffe enroulée, le diadème de fils de lumière et la grande roue de rouet d'argent."),
        "Chest": (mage_chest(True), "Grande Robe de Seraphina", "Regalia de Seraphina. La robe aux pans croisés de la Grande Tisserande, son manteau de brocart et ses rubans de soie."),
        "Hands": (mage_hands, "Mitaines de Seraphina", "Regalia de Seraphina. Des mitaines de soie et les anneaux de fil lumineux."),
        "Legs": (mage_legs, "Bas de Robe de Seraphina", "Regalia de Seraphina. Le bas de la grande robe."),
        "robe": True}
    return O


# ---------------------------------------------------------------------------------------------------------------------
# GOLDCREST : banquiers flamands (pieces d'or) ; noir, or et ocre
# ---------------------------------------------------------------------------------------------------------------------
def goldcrest(H):
    O = {}
    black, ochre, gold = H.cloth, H.accent, H.metal
    coin = emblem_img(H, "piece", 6)

    def coin_chain(m, n=7, y=8, z=13.4):
        import math
        kids = []
        for i in range(n):
            a = math.radians(-70 + i * 140 / (n - 1))
            kids.append(quad(m, "Piece_%d" % i, (math.sin(a) * 10, y + 6 - math.cos(a) * 7, z), emblem_img(H, "piece", 3.5)))
        return kids

    def rec_head():
        m = new_model("Head")
        kids = K.beret(m, fabric(black), fabric(ochre), puff=40)
        kids.append(quad(m, "Broche", (-10, 12.5, 17.7), coin))
        kids.append(quad(m, "Plume", (-12, 24, -3), K.plume_image(ochre, 32, 16, seed=6), yaw(-100)))
        return head(m, kids)

    def rec_chest():
        m = new_model("Chest")
        livery = parti(black, ochre, "piece", gold[0])
        arm_r = K.sleeve(m, fabric(ochre), cuff=metal_paint(gold))
        arm_l = K.sleeve(m, fabric(black), cuff=metal_paint(gold))
        thigh = [box(m, "R-Basque", (-1.25, 4, 0.5), (14.25, 12, 17.75), fabric(black))]
        thigh_l = [box(m, "R-Basque", (-1.25, 4, 0.5), (14.25, 12, 17.75), fabric(ochre))]
        belly_x = K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(gold), y=-6) + K.pouch(m, leather_paint(), 11, -10.5, 12.6)
        return cloth_body(m, livery, arm_r, thigh, arm_l=arm_l, thigh_l=thigh_l, belly_x=belly_x)

    def rec_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(K.DARK_LEATHER), fabric(ochre))

    def rec_legs():
        m = new_model("Legs")
        return K.soft_legs(m, parti(ochre, black), leather_paint(K.DARK_LEATHER), turn=fabric(ochre))

    O["Recrue"] = {
        "Head": (rec_head, "Toque du Sergent de la Banque", "Tenue de Recrue Goldcrest. Une toque noire à plume ocre, la pièce d'or en broche."),
        "Chest": (rec_chest, "Livrée du Sergent de la Banque", "Tenue de Recrue Goldcrest. La livrée mi-partie noir et or de la Grande Banque, frappée de la pièce, et la bourse à la ceinture."),
        "Hands": (rec_hands, "Gants du Sergent de la Banque", "Tenue de Recrue Goldcrest. Des gants noirs à revers ocre."),
        "Legs": (rec_legs, "Chausses du Sergent de la Banque", "Tenue de Recrue Goldcrest. Des chausses mi-parties or et noir.")}

    def chev(royal):
        style = "dore" if royal else "gothique"

        def h_():
            m = new_model("Head")
            p = Plate(H, K.STEEL_DORE if royal else K.STEEL_POLI, style)
            if royal:
                kids = K.armet(m, p)
                kids.append(quad(m, "Cimier_Griffon", (0, 28, -1), griffin_img(H, 18, 16), yaw(90)))
                kids.append(quad(m, "Plume", (0, 27, -12), K.plume_image(ochre, 30, 16, seed=3), yaw(-90)))
            else:
                kids = K.sallet(m, p)
                kids.append(quad(m, "Piece_Front", (0, 13, 16.9), coin))
            return head(m, kids)

        def c_():
            m = new_model("Chest")
            p = Plate(H, K.STEEL_DORE if royal else K.STEEL_POLI, style)
            sh = K.rk.pauldron(m, p, p.gold if royal else p.fluted)
            chest_x = coin_chain(m, 9 if royal else 7, y=6, z=13.4)
            pel_x = []
            if royal:
                img = K.cape_image(H, 200, 340, 21, paint=fabric(black), arms_w=110)
                chest_x += K.cape(m, img, 38, 52, length=64, flare=8)
            else:
                pel_x = tabard_panels(m, K.tabard(H, 13, 26, paint=fabric(black), art=coin), z=13.3)
            return plate_body(m, p, sh, None, chest_x, K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(gold), y=-6.5), pel_x)

        def g_():
            m = new_model("Hands")
            return m, K.plate_gauntlet(m, Plate(H, K.STEEL_DORE if royal else K.STEEL_POLI, style), pointed=True)

        def l_():
            m = new_model("Legs")
            return K.plate_legs(m, Plate(H, K.STEEL_DORE if royal else K.STEEL_POLI, style), toe="poulaine")
        return h_, c_, g_, l_

    h_, c_, g_, l_ = chev(False)
    O["Chevalier"] = {
        "Head": (h_, "Salade du Gardien du Trésor", "Harnois de Chevalier Goldcrest. Une salade bourguignonne, la pièce d'or frappée au front."),
        "Chest": (c_, "Harnois du Gardien du Trésor", "Harnois de Chevalier Goldcrest. Un harnois bourguignon cannelé, la chaîne de pièces d'or sur le plastron et le pan noir à la pièce."),
        "Hands": (g_, "Gantelets du Gardien du Trésor", "Harnois de Chevalier Goldcrest. Des gantelets aux manchettes pointues."),
        "Legs": (l_, "Jambières du Gardien du Trésor", "Harnois de Chevalier Goldcrest. Des jambières cannelées et des solerets à la poulaine.")}
    h_, c_, g_, l_ = chev(True)
    O["ChevalierRoyal"] = {
        "Head": (h_, "Armet du Griffon d'Or", "Harnois de Chevalier royal Goldcrest. Un armet doré coiffé d'un griffon d'or et d'un plumet ocre."),
        "Chest": (c_, "Harnois du Griffon d'Or", "Harnois de Chevalier royal Goldcrest. Une armure entièrement dorée, frisée de pièces, la grande chaîne d'or et un manteau noir aux armes."),
        "Hands": (g_, "Gantelets du Griffon d'Or", "Harnois de Chevalier royal Goldcrest. Des gantelets dorés."),
        "Legs": (l_, "Jambières du Griffon d'Or", "Harnois de Chevalier royal Goldcrest. Des jambières dorées et des solerets à la poulaine.")}

    def mage_head():
        m = new_model("Head")
        return head(m, K.chaperon(m, fabric(black), fabric(black), fabric(black), side=1, tail=24) + [quad(m, "Broche", (12, 13, 17.4), coin)])

    changer_robe = decorate(fabric(black), any_side=lambda img, w, h, f: rect(img, 0, h - 12, w, h, K.SABLE[0]))

    def changer_skirt(m, only):
        """Longue robe noire a pans, ouverte sur la doublure ocre, ourlet de zibeline."""
        return robe(m, changer_robe, only, slit=5.0, under=fabric(ochre), name="Robe")

    def mage_chest():
        m = new_model("Chest")
        robe = fabric(black)
        sable = fur_paint(K.SABLE)
        arm = K.sleeve(m, robe, cuff=sable, bell=True, lower_paint=fabric(ochre))
        chest_x = sym(m, box(m, "R-Revers_Zibeline", (-9, 0, 12.6), (5, 24, 1.25), sable, hidden=("back",)))
        chest_x += octa(m, "Col_Zibeline", (0, 13.5, -0.5), (28, 4, 26), sable, 6.5)
        belly_x = K.belt(m, leather_paint(K.DARK_LEATHER), metal_paint(gold)) + K.pouch(m, leather_paint(((120, 76, 44), (60, 34, 20), (170, 120, 80))), -11, -11, 12.6, "Bourse", 6, 7, 3)
        belly_x += [rod(m, "Balance_Tige", (11, -8, 12.8), (11, -14, 12.8), 0.75, metal_paint(gold)),
                    box(m, "Balance_Fleau", (11, -14, 12.8), (8, 0.75, 0.75), metal_paint(gold)),
                    box(m, "Balance_Plateau_D", (7.5, -17, 12.8), (3.5, 0.75, 3.5), metal_paint(gold)),
                    box(m, "Balance_Plateau_G", (14.5, -17, 12.8), (3.5, 0.75, 3.5), metal_paint(gold))]
        return cloth_body(m, robe, arm, [], chest_x=chest_x, belly_x=belly_x, pelvis_x=changer_skirt(m, (0, 1)))

    def mage_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(K.DARK_LEATHER), cuff=False, rings=((gem_paint(H.gem), 3.5), (metal_paint(gold), -1.5)))

    def mage_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(black), leather_paint(K.DARK_LEATHER), toe="poulaine", waist_extra=changer_skirt(m, (2,)))

    O["Mage"] = {
        "Head": (mage_head, "Chaperon du Changeur", "Tenue de Mage Goldcrest. Un chaperon noir à la flamande, la pièce d'or en broche."),
        "Chest": (mage_chest, "Robe du Changeur", "Tenue de Mage Goldcrest. Une longue robe noire à revers de zibeline, ouverte sur sa doublure ocre, la bourse et la balance de changeur pendues à la ceinture."),
        "Hands": (mage_hands, "Gants du Changeur", "Tenue de Mage Goldcrest. Des gants noirs et les bagues de compte."),
        "Legs": (mage_legs, "Bas de Robe du Changeur", "Tenue de Mage Goldcrest. Le bas de la robe bordé de zibeline et des souliers à la poulaine.")}

    def bank_skirt(m, only):
        return robe(m, brocade(black, gold[0], "piece", 18, 0.6), only, edge="pieces", edge_depth=7, edge_metal=gold, name="Robe")

    def banker(grand):
        def h_():
            m = new_model("Head")
            kids = K.beret(m, fabric(black), fabric(black), puff=42)
            kids += octa(m, "Bord_Releve", (0, 12, 0), (46, 3, 45), brocade(ochre, gold[2], "piece", 12, 0.5), 13)
            kids.append(quad(m, "Broche", (0, 15.5, 23.1), emblem_img(H, "piece", 7)))
            if grand:
                kids += K.crown_ring(m, gold, y=20.5, x=30, z=30, points="fleuron", n=8, h=2.5)
            return head(m, kids)

        def c_():
            m = new_model("Chest")
            brocart = brocade(black, gold[0], "piece", 18, 0.6)
            arm = K.sleeve(m, brocart, cuff=fur_paint(K.SABLE), puff=fabric(ochre) if not grand else None, bell=grand,
                           hanging=(brocart, 26) if grand else None, lower_paint=fabric(ochre))
            chest_x = K.fur_mantle(m, fur_paint(K.SABLE), y=12, w=40, d=31, h=7) + coin_chain(m, 9, y=6, z=13.4)
            chest_x.append(quad(m, "Medaillon", (0, -1, 13.5), K.medallion(H, 7)))
            if grand:
                img = K.cape_image(H, 216, 380, 23, paint=brocart, fur_edge=22, fur_hem=36, arms_w=140)
                chest_x += K.cape(m, img, 40, 56, length=74, flare=10)
            # pans frangés de pieces d'or : basque du pourpoint, ou grande robe du Patriarche
            skirt = bank_skirt(m, (0, 1)) if grand else tunic(m, brocart, rows=((9.0, 7.0), (7.0, 14.0)), edge="pieces", edge_depth=7,
                                                             edge_metal=gold, name="Basque")
            return cloth_body(m, brocart, arm, [], chest_x=chest_x, belly_x=K.belt(m, metal_paint(gold), gem_paint(H.gem)), pelvis_x=skirt)

        def g_():
            m = new_model("Hands")
            return m, K.glove(m, leather_paint(((226, 214, 196), (150, 136, 116), (250, 244, 232))), cuff=False,
                              rings=((gem_paint(H.gem), 3.5), (metal_paint(gold), -1.5), (gem_paint(K.EMERALD), 1)))

        def l_():
            m = new_model("Legs")
            if grand:
                return K.soft_legs(m, fabric(black), leather_paint(K.DARK_LEATHER), toe="poulaine", waist_extra=bank_skirt(m, (2,)))
            return K.soft_legs(m, fabric(black), leather_paint(K.DARK_LEATHER), toe="poulaine")
        return h_, c_, g_, l_

    h_, c_, g_, l_ = banker(False)
    O["Noble"] = {
        "Head": (h_, "Chapeau du Banquier", "Tenue de Noble Goldcrest. Un chapeau noir au bord relevé de brocart d'or, la grande pièce en broche."),
        "Chest": (c_, "Pourpoint du Banquier", "Tenue de Noble Goldcrest. Un pourpoint de brocart noir semé de pièces d'or, sa basque frangée de pièces, un col de zibeline, la chaîne de pièces et le médaillon de la Grande Banque."),
        "Hands": (g_, "Gants du Banquier", "Tenue de Noble Goldcrest. Des gants de chevreau et trois bagues de prix."),
        "Legs": (l_, "Chausses du Banquier", "Tenue de Noble Goldcrest. Des chausses noires et des souliers à la poulaine.")}
    h_, c_, g_, l_ = banker(True)
    O["Patriarche"] = {
        "Head": (h_, "Chapeau Couronné d'Aurelius", "Habit d'Aurelius. Le chapeau au bord d'or du Patriarche, ceint d'une couronne à fleurons."),
        "Chest": (c_, "Grande Robe d'Aurelius", "Habit d'Aurelius. La grande robe de brocart frangée de pièces d'or, ses manches pendantes, la chaîne de pièces et le long manteau bordé de zibeline."),
        "Hands": (g_, "Gants d'Aurelius", "Habit d'Aurelius. Des gants de chevreau et les anneaux du Patriarche."),
        "Legs": (l_, "Bas de Robe d'Aurelius", "Habit d'Aurelius. Le bas de la grande robe et des souliers à la poulaine."),
        "robe": True}
    return O


# ---------------------------------------------------------------------------------------------------------------------
# SILKROAD : caravaniers d'Orient (arabesques, turbans, miroirs) ; sarcelle, safran et or
# ---------------------------------------------------------------------------------------------------------------------
def silkroad(H):
    O = {}
    teal, saffron, gold = H.cloth, H.accent, H.metal
    turban = K.turban_paint(saffron, gold[0])
    turban_t = K.turban_paint(teal, gold[0])
    kaftan = crossover(hem_paint(teal, H, 10, kind="vague"), H, gold[0])
    lam = lamellar(K.STEEL_POLI[0], K.STEEL_POLI[1], K.STEEL_POLI[2], gold[1])

    def rec_head():
        m = new_model("Head")
        return head(m, K.turban_wrap(m, K.turban_paint(((226, 216, 192), (250, 244, 226), (160, 146, 118)), teal[0]), y=8, x=38, z=37, rings=3) + [quad(m, "Joyau", (0, 14, 19.4), emblem_img(H, "vague", 5))])

    def rec_chest():
        m = new_model("Chest")
        arm = K.sleeve(m, fabric(teal), cuff=metal_paint(gold))
        skirt = tunic(m, hem_paint(teal, H, 10, kind="vague"), slit=6.0, name="Caftan")         # caftan de voyage fendu devant
        return cloth_body(m, kaftan, arm, [], pelvis_x=skirt, belly_x=K.sash(m, fabric(saffron, kind="soie"), tails=12))

    def rec_hands():
        m = new_model("Hands")
        return m, K.glove(m, leather_paint(), K.wraps_paint(saffron, gold[0]), cuff_h=9, flare=False)

    def rec_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(saffron, kind="soie"), leather_paint(((150, 30, 30), (70, 12, 12), (210, 80, 70))), baggy=True, toe="babouche",
                           turn=metal_paint(gold))

    O["Recrue"] = {
        "Head": (rec_head, "Turban du Jeune Caravanier", "Tenue de Recrue Silkroad. Un turban de lin clair liseré de sarcelle, le joyau aux arabesques."),
        "Chest": (rec_chest, "Kaftan du Jeune Caravanier", "Tenue de Recrue Silkroad. Un kaftan court croisé, brodé d'arabesques, serré d'une large ceinture de soie safran."),
        "Hands": (rec_hands, "Bandes du Jeune Caravanier", "Tenue de Recrue Silkroad. Des gants de cuir et des bandes de soie."),
        "Legs": (rec_legs, "Sarouel du Jeune Caravanier", "Tenue de Recrue Silkroad. Un sarouel bouffant et des babouches à la pointe relevée.")}

    def chev(royal):
        def h_():
            m = new_model("Head")
            p = Plate(H, K.STEEL_DORE if royal else K.STEEL_POLI, "royal" if royal else "lisse")
            kids = K.conical_helm(m, p, metal_paint(gold), spike=7 if royal else 9, aventail=K.rk.mail(hem=gold[0]), turban=turban_t if royal else None)
            if royal:
                kids.append(quad(m, "Aigrette", (0, 22, 17), K.plume_image(K.IVORY_SILK, 14, 22, seed=2), yaw(-90)))
                kids.append(box(m, "Aigrette_Joyau", (0, 13, 19.5), (4, 4, 1.25), gem_paint(H.gem)))
            return head(m, kids)

        def c_():
            m = new_model("Chest")
            p = Plate(H, K.STEEL_DORE if royal else K.STEEL_POLI, "royal" if royal else "lisse")
            sh = K.lamellar_spaulder(m, lam, metal_paint(gold), 3)
            chest_x = [chest_quad(m, disc_img(H, 15), 1, 12.9, name="Miroir"), chest_quad(m, disc_img(H, 15), 1, -12.9, name="Miroir_Dos")]
            belly_x = K.sash(m, fabric(saffron, kind="soie"), tails=12)
            kaf = brocade(teal, gold[0], "vague", 20, 0.5) if royal else hem_paint(teal, H, 10, kind="vague")
            skirt = tunic(m, kaf, rows=((13.0, 5.0), (13.0, 12.0)), slit=6.0, under=K.rk.mail(), name="Caftan")
            if royal:
                img = K.cape_image(H, 200, 340, 27, paint=fabric(saffron, kind="soie"), arms_w=100)
                chest_x += K.cape(m, img, 38, 52, length=62, flare=8)
            arm = (sh + octa(m, "R-Manche", (-0.25, -1.5, 0), (12, 18, 15), K.rk.mail(), 2.5, top=False),
                   octa(m, "R-Brassard", (0, 3, 0), (12.25, 11, 15.9), p.fluted, 2, top=False) + octa(m, "R-Brassard_Bord", (0, -2.75, 0), (13, 1.5, 16.6), metal_paint(gold), 2.25))
            return cloth_body(m, K.rk.mail(), arm, [], belly=lam, pelvis=kaf, chest_x=chest_x, belly_x=belly_x, pelvis_x=skirt)

        def g_():
            m = new_model("Hands")
            return m, K.glove(m, leather_paint(), cuff=False, rings=((metal_paint(gold), 3.5),))

        def l_():
            m = new_model("Legs")
            return K.soft_legs(m, fabric(saffron, kind="soie"), leather_paint(((150, 30, 30), (70, 12, 12), (210, 80, 70))), baggy=True,
                               knee=metal_paint(gold), turn=metal_paint(gold))
        return h_, c_, g_, l_

    h_, c_, g_, l_ = chev(False)
    O["Chevalier"] = {
        "Head": (h_, "Chichak du Gardien des Caravanes", "Harnois de Chevalier Silkroad. Un casque conique à longue pointe, un nasal et un camail de mailles."),
        "Chest": (c_, "Armure à Miroirs du Gardien des Caravanes", "Harnois de Chevalier Silkroad. Une cotte de mailles aux grands miroirs d'acier poli, des épaulières de lamelles, un kaftan brodé et la ceinture de soie."),
        "Hands": (g_, "Gants du Gardien des Caravanes", "Harnois de Chevalier Silkroad. Des gants de cuir et l'anneau d'or."),
        "Legs": (l_, "Sarouel du Gardien des Caravanes", "Harnois de Chevalier Silkroad. Un sarouel de soie, des genouillères d'or et des bottes rouges.")}
    h_, c_, g_, l_ = chev(True)
    O["ChevalierRoyal"] = {
        "Head": (h_, "Casque-Turban du Vizir d'Acier", "Harnois de Chevalier royal Silkroad. Un casque doré enroulé d'un turban, son aigrette blanche et le joyau."),
        "Chest": (c_, "Armure à Miroirs du Vizir d'Acier", "Harnois de Chevalier royal Silkroad. Des miroirs dorés aux arabesques, un kaftan de brocart et une cape de soie safran aux armes."),
        "Hands": (g_, "Gants du Vizir d'Acier", "Harnois de Chevalier royal Silkroad. Des gants de cuir et l'anneau d'or."),
        "Legs": (l_, "Sarouel du Vizir d'Acier", "Harnois de Chevalier royal Silkroad. Un sarouel de soie et des genouillères d'or.")}

    def mage_head():
        m = new_model("Head")
        kids = K.turban_wrap(m, turban_t, y=8, x=38, z=37, rings=4)
        kids += octa(m, "Turban_Pointe", (0, 28, -0.5), (16, 6, 16), turban_t, 5, bottom=False)
        kids += K.veil(m, fabric((teal[2], teal[0], shade(teal[2], 0.6)), kind="soie"), y=-6, h=11)
        kids.append(box(m, "Joyau", (0, 15, 19.5), (4, 5, 1.25), gem_paint(H.gem)))
        return head(m, kids)

    def astro_sk(m, only):
        """Robe safran a pans sous une surrobe sarcelle grande ouverte, plus large et plus evasee (deux couches)."""
        under = robe(m, hem_paint(saffron, H, 14, kind="vague"), only, name="Robe")
        over = K.panel_skirt(m, hem_paint(teal, H, 12, kind="vague"), ((13.0, 6.0), (14.0, 11.0), (14.0, 17.0)), only, x=15.6, z=12.4,
                             slit=13.0, name="Surrobe")
        return under + over

    def mage_chest():
        m = new_model("Chest")
        robe = brocade(saffron, gold[2], "vague", 22, 0.35)
        over = hem_paint(teal, H, 12, kind="vague")
        arm = K.sleeve(m, over, cuff=metal_paint(gold), bell=True, lower_paint=fabric(saffron, kind="soie"))
        chest_x = [box(m, "R-Surrobe", (-11.5, -2, 0.5), (9, 26, 25.5), over), box(m, "L-Surrobe", (11.5, -2, 0.5), (9, 26, 25.5), over)]
        chest_x.append(chest_quad(m, disc_img(H, 9, "etoile"), 3, 13.2, name="Carte_Ciel"))
        return cloth_body(m, robe, arm, [], chest_x=chest_x, belly_x=K.sash(m, fabric(teal, kind="soie"), tails=14), pelvis_x=astro_sk(m, (0, 1)))

    def mage_hands():
        m = new_model("Hands")
        return m, K.glove(m, fabric(saffron, kind="soie"), metal_paint(gold), cuff_h=5, flare=False, rings=((gem_paint(H.gem), 3.5),))

    def mage_legs():
        m = new_model("Legs")
        return K.soft_legs(m, fabric(saffron, kind="soie"), leather_paint(((150, 30, 30), (70, 12, 12), (210, 80, 70))), toe="babouche",
                           waist_extra=astro_sk(m, (2,)))

    O["Mage"] = {
        "Head": (mage_head, "Turban de l'Astrologue des Sables", "Tenue de Mage Silkroad. Un haut turban sarcelle au joyau, un voile de soie sur le bas du visage."),
        "Chest": (mage_chest, "Robe de l'Astrologue des Sables", "Tenue de Mage Silkroad. Une robe safran sous une surrobe sarcelle ouverte, la carte du ciel en médaillon et la ceinture de soie."),
        "Hands": (mage_hands, "Gants de l'Astrologue des Sables", "Tenue de Mage Silkroad. Des gants de soie safran et la bague au joyau."),
        "Legs": (mage_legs, "Bas de Robe de l'Astrologue des Sables", "Tenue de Mage Silkroad. Le bas de la robe et des babouches rouges.")}

    def merchant_sk(m, grand, only):
        """Caftan de soie a pans, ouvert sur la soie safran, frange d'or."""
        silk = brocade(teal, gold[0], "vague", 20, 0.5) if not grand else brocade(((196, 150, 60), (246, 210, 120), (120, 82, 24)), teal[0], "vague", 20, 0.45)
        return robe(m, silk, only, slit=6.0, under=fabric(saffron, kind="soie"), edge="frange", edge_depth=6, edge_metal=gold, name="Caftan")

    def merchant(grand):
        def h_():
            m = new_model("Head")
            kids = K.turban_wrap(m, K.turban_paint(K.IVORY_SILK, gold[0]), y=8, x=39, z=38, rings=3)
            kids.append(quad(m, "Aigrette", (0, 25, 16), K.plume_image(K.IVORY_SILK, 14, 22, seed=2), yaw(-90)))
            kids.append(box(m, "Aigrette_Joyau", (0, 14, 19.9), (4.5, 5, 1.25), gem_paint(H.gem)))
            if grand:
                kids += K.crown_ring(m, gold, y=21.5, x=30, z=30, points="fleuron", n=8, h=2.5)
            return head(m, kids)

        def c_():
            m = new_model("Chest")
            silk = brocade(teal, gold[0], "vague", 20, 0.5) if not grand else brocade(((196, 150, 60), (246, 210, 120), (120, 82, 24)), teal[0], "vague", 20, 0.45)
            arm = K.sleeve(m, silk, cuff=metal_paint(gold), bell=grand, hanging=(silk, 26) if grand else None, lower_paint=fabric(saffron, kind="soie"))
            vest = fabric(saffron) if not grand else fabric(teal)
            chest_x = [box(m, "R-Manteau", (-11.5, -2, 0.5), (9, 26, 25.5), vest), box(m, "L-Manteau", (11.5, -2, 0.5), (9, 26, 25.5), vest)]
            if grand:
                img = K.cape_image(H, 216, 380, 23, paint=fabric(teal), arms_w=140, fur_edge=0)
                chest_x += K.cape(m, img, 40, 56, length=74, flare=10)
                chest_x.append(chest_quad(m, disc_img(H, 10), 2, 13.3, name="Miroir"))
            return cloth_body(m, buttons(silk, H, 7, frogs=True), arm, [], chest_x=chest_x, pelvis_x=merchant_sk(m, grand, (0, 1)), belly_x=K.sash(m, fabric(saffron, kind="soie"), tails=14))

        def g_():
            m = new_model("Hands")
            return m, K.glove(m, leather_paint(((226, 214, 196), (150, 136, 116), (250, 244, 232))), cuff=False,
                              rings=((gem_paint(H.gem), 3.5), (metal_paint(gold), -1.5), (gem_paint(K.RUBY), 1)))

        def l_():
            m = new_model("Legs")
            return K.soft_legs(m, fabric(saffron, kind="soie"), leather_paint(((150, 30, 30), (70, 12, 12), (210, 80, 70))), toe="babouche",
                               waist_extra=merchant_sk(m, grand, (2,)))
        return h_, c_, g_, l_

    h_, c_, g_, l_ = merchant(False)
    O["Noble"] = {
        "Head": (h_, "Turban du Maître Caravanier", "Tenue de Noble Silkroad. Un turban de soie ivoire, l'aigrette blanche et le grand joyau."),
        "Chest": (c_, "Kaftan du Maître Caravanier", "Tenue de Noble Silkroad. Un long kaftan de soie brodée d'arabesques, frangé d'or, aux brandebourgs d'or, un manteau sans manches safran et la ceinture de soie."),
        "Hands": (g_, "Gants du Maître Caravanier", "Tenue de Noble Silkroad. Des gants de chevreau et trois bagues des routes lointaines."),
        "Legs": (l_, "Bas de Kaftan du Maître Caravanier", "Tenue de Noble Silkroad. Le bas du kaftan et des babouches rouges.")}
    h_, c_, g_, l_ = merchant(True)
    O["Patriarche"] = {
        "Head": (h_, "Turban Couronné d'Isara", "Habit d'Isara. Le turban du Patriarche, son aigrette et sa couronne d'or."),
        "Chest": (c_, "Kaftan d'Or d'Isara", "Habit d'Isara. Le kaftan de brocart d'or aux manches pendantes, le miroir d'or et le long manteau sarcelle aux armes."),
        "Hands": (g_, "Gants d'Isara", "Habit d'Isara. Des gants de chevreau et les anneaux du Patriarche."),
        "Legs": (l_, "Bas de Kaftan d'Isara", "Habit d'Isara. Le bas du kaftan d'or et des babouches rouges."),
        "robe": True}
    return O


BUILDERS = {"Eldanior": eldanior, "Runkandel": runkandel, "Zippel": zippel, "Valmontis": valmontis, "Ironveil": ironveil,
            "Warbane": warbane, "Frostguard": frostguard, "Spellweave": spellweave, "Goldcrest": goldcrest, "Silkroad": silkroad}


# ---------------------------------------------------------------------------------------------------------------------
# Accessoires par maison (2026-12-16) : epee, dague, eperons, grimoire, bourse, amulette... poses apres coup sur l'os voulu.
# (piece, noeuds) ; une piece R-... recoit aussi le miroir sur sa jumelle L-...
# ---------------------------------------------------------------------------------------------------------------------
def _attach(nodes, piece_name, extra):
    def walk(n):
        if n["name"] == piece_name and n["shape"]["type"] == "none":
            n["children"].extend(extra)
            return True
        return any(walk(c) for c in n["children"])
    if not any(walk(n) for n in nodes):
        raise KeyError(piece_name)


def _with_extras(build, extras, H):
    def wrapped():
        m, nodes = build()
        for piece_name, make in extras:
            extra = make(m, H)
            _attach(nodes, piece_name, extra)
            if piece_name.startswith("R-"):
                _attach(nodes, "L-" + piece_name[2:], [K.mirror(m, n) for n in extra])
        return m, nodes
    return wrapped


def _leather(c):
    return lambda H: leather_paint(c, stitch=H.metal[0])


SWORD = ("Pelvis", lambda m, H: sword_of(m, H))
SWORD_WIDE = ("Pelvis", lambda m, H: sword_of(m, H, x=18.75))                 # au large d'une cotte a pans
DAGGER = ("Pelvis", lambda m, H: dagger_of(m, H))
DAGGER_WIDE = ("Pelvis", lambda m, H: dagger_of(m, H, x=17.5, top=(2.0, 4.0)))
SPURS = ("R-Foot", lambda m, H: K.spurs(m, metal_paint(H.metal)))
STRAPS = ("R-Calf", lambda m, H: K.straps(m, leather_paint(K.DARK_LEATHER), metal_paint(H.metal), (-6.5, -1.0), w=12.6, d=15.1, x=0.0, z=0.0))
BOOK = ("Belly", lambda m, H: book_of(m, H, (shade(H.cloth[0], 0.8), H.cloth[2], H.cloth[1])))
PURSE = ("Belly", lambda m, H: purse_of(m, H, H.accent))
AMULET = ("Chest", lambda m, H: amulet_of(m, H, top_y=13.5, y=2.0, z=13.45, w=7.0))
CLASPS = ("Chest", lambda m, H: clasps_of(m, H, y=10.5, x=10.5, z=13.2))

EXTRAS = {
    "Runkandel": {("Chevalier", "Chest"): [SWORD], ("Chevalier", "Legs"): [SPURS],
                  ("Mage", "Chest"): [BOOK], ("Noble", "Chest"): [DAGGER, PURSE]},
    "Zippel": {("Recrue", "Chest"): [DAGGER_WIDE], ("Recrue", "Legs"): [STRAPS],
               ("Chevalier", "Chest"): [SWORD], ("Chevalier", "Legs"): [SPURS],
               ("ChevalierRoyal", "Chest"): [SWORD, CLASPS], ("ChevalierRoyal", "Legs"): [SPURS],
               ("Mage", "Chest"): [BOOK], ("Patriarche", "Chest"): [BOOK]},
    "Valmontis": {("Recrue", "Chest"): [DAGGER], ("Recrue", "Legs"): [STRAPS],
                  ("Chevalier", "Chest"): [SWORD], ("Chevalier", "Legs"): [SPURS],
                  ("ChevalierRoyal", "Chest"): [SWORD], ("ChevalierRoyal", "Legs"): [SPURS],
                  ("Noble", "Chest"): [PURSE, DAGGER_WIDE]},
    "Ironveil": {("Recrue", "Chest"): [SWORD_WIDE], ("Recrue", "Legs"): [STRAPS],
                 ("Chevalier", "Chest"): [SWORD], ("Chevalier", "Legs"): [SPURS],
                 ("ChevalierRoyal", "Chest"): [SWORD], ("ChevalierRoyal", "Legs"): [SPURS],
                 ("Mage", "Chest"): [BOOK], ("Noble", "Chest"): [PURSE, DAGGER_WIDE],
                 ("Patriarche", "Chest"): [SWORD], ("Patriarche", "Legs"): [SPURS]},
    "Warbane": {("Recrue", "Chest"): [DAGGER_WIDE], ("Chevalier", "Chest"): [DAGGER], ("ChevalierRoyal", "Chest"): [DAGGER],
                ("Mage", "Chest"): [AMULET], ("Noble", "Chest"): [DAGGER_WIDE], ("Patriarche", "Chest"): [SWORD]},
    "Frostguard": {("Recrue", "Chest"): [SWORD_WIDE], ("Chevalier", "Chest"): [SWORD], ("Chevalier", "Legs"): [SPURS],
                   ("ChevalierRoyal", "Chest"): [SWORD], ("ChevalierRoyal", "Legs"): [SPURS],
                   ("Mage", "Chest"): [BOOK], ("Noble", "Chest"): [DAGGER_WIDE], ("Patriarche", "Chest"): [DAGGER_WIDE]},
    "Spellweave": {("Recrue", "Chest"): [DAGGER_WIDE], ("Chevalier", "Chest"): [SWORD], ("Chevalier", "Legs"): [SPURS],
                   ("ChevalierRoyal", "Chest"): [SWORD], ("ChevalierRoyal", "Legs"): [SPURS], ("Noble", "Chest"): [PURSE]},
    "Goldcrest": {("Recrue", "Chest"): [SWORD], ("Chevalier", "Chest"): [SWORD], ("Chevalier", "Legs"): [SPURS],
                  ("ChevalierRoyal", "Chest"): [SWORD], ("ChevalierRoyal", "Legs"): [SPURS],
                  ("Noble", "Chest"): [DAGGER_WIDE], ("Patriarche", "Chest"): [DAGGER_WIDE]},
    "Silkroad": {("Recrue", "Chest"): [DAGGER_WIDE], ("Chevalier", "Chest"): [SWORD_WIDE], ("ChevalierRoyal", "Chest"): [SWORD_WIDE],
                 ("Mage", "Chest"): [BOOK], ("Noble", "Chest"): [DAGGER_WIDE], ("Patriarche", "Chest"): [DAGGER_WIDE]},
}


def outfits(hid):
    O = BUILDERS[hid](HOUSES[hid])
    for (tier, slot), extras in EXTRAS.get(hid, {}).items():
        if tier in O:
            build, name, desc = O[tier][slot]
            O[tier][slot] = (_with_extras(build, extras, HOUSES[hid]), name, desc)
    return O
