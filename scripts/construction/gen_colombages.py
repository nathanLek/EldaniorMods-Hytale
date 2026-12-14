"""Colombages (2026-12-07, demande de l'utilisateur) : poutres de bois posees contre un mur, pour dessiner des maisons a pans
de bois medievales, sur le modele de captures d'un serveur (facades a colombage sur rez-de-chaussee de pierre).

Historique :
  v1  poutres de 8 x 5 unites au milieu des cases : « pas comme les screens ».
  v2  « au moins l'epaisseur d'une demi-dalle, suivre les aretes, lier les angles et les contours de bloc » : section 16 x 16,
      poteau d'angle automatique, traverses dans la moitie haute de leur case.
  v3  « ameliore encore en respectant au mieux les screens » : poutre d'etage saillante (sommier), corbeaux, abouts de
      solives, encadrement de fenetre, aretes foncees.
  v4  (2026-12-08) « toutes les poutres doivent pouvoir fusionner ensemble, toucher le sol, avoir des poutres d'angle, les
      angles ne sont pas assez precis, le plus realiste possible » :
      - sol : une poutre posee sur un bloc plein (terre, pierre, dalle...) met sa traverse en bas de la case (sabliere
        basse) et ses poteaux descendent jusqu'au sol ;
      - angles : le bout d'un mur est detecte tout seul (case vide derriere a cote) : poteau d angle de 24 x 24 (v4) colle a
        l'arete du bloc, qui fait le tour du coin, meme sans poutre sur l'autre mur ; avec une poutre sur l'autre mur, une
        seule des deux dessine le coin (pas de faces doublees) ; angle rentrant (mur perpendiculaire devant) : poteau
        colle au mur qui couvre aussi la case de l'autre mur ;
      - fusion : chaque bout de diagonale (echarpe, grande echarpe, croix) sait ce qu'il y a autour (traverse, sabliere
        basse, sol, toit, poteau, diagonale qui continue) et s'allonge juste assez pour finir dans la piece qu'il rejoint,
        sans depasser ; diagonales presque affleurantes (15 de saillie contre 16) ; croix empilees en treillis ;
        encadrement de fenetre qui s'appuie sur les poteaux voisins ; poutre d'etage qui fait le tour des angles
        sortants et rentrants et recoit le poteau d'angle.
      Toutes les pieces portent l'etiquette commune « Colombage » : une poutre distingue le sol d'une autre piece.
  v5  (2026-12-08, captures en jeu) « les angles sont trop gros et pas realistes ; la poutre n'est pas collee au mur, il y
      a un espace » :
      - poteau d'angle de 16 x 16 (la meme section que les autres poutres), plein haut, dans sa case, affleurant le bout
        du mur ;
      - angle rentrant : un seul poteau colle aux deux murs, les traverses de l'autre mur viennent buter dessus ;
      - plus d'espace avec le mur : une poutre posee sans mur derriere (visee au sol) se colle au bloc le plus proche
        (a cote, bout de mur en biais derriere, ou devant) au lieu de flotter au milieu de sa case ;
      - les etiquettes de forme portent la position des poteaux (faces 24 / 32 / 48) : les diagonales viennent finir
        exactement contre le poteau voisin.
  v6  (2026-12-08, en jeu) « quand j'ajoute une autre poutre a cote il y a un decalage » : en v5, une poutre posee sur
      l'autre face d'un bout de mur poussait le poteau d'angle dans le carre du coin, a cet etage seulement (et ne dessinait
      rien elle-meme). Desormais chaque face garde son poteau affleurant, qu'il y ait une poutre sur l'autre face ou non :
      poser une voisine ne deplace jamais une poutre deja posee.
      Une poutre posee dans le vide a cote d'un bout de mur (rien derriere) prenait aussi la place du poteau d'angle a cet
      etage : elle porte maintenant ColombageLibre et compte comme de l'air pour ses voisines ; elle se met a cote, contre
      le fond de sa case, alignee sur les poteaux du mur.
  v7  (2026-12-08, en jeu) « si je veux en faire un poteau les blocs ne s'assemblent pas bien » (poteau debout loin des
      murs, avec poutre d'etage et corbeau en haut) : chaque etage se collait a ses propres voisins, chaque bloc a la
      rotation de la face visee, et une poutre avec un corbeau derriere se montait dessus comme sur un mur. Desormais :
      seul un vrai bloc (ni air ni colombage) fait un mur ; des poutres libres empilees forment un poteau au centre exact
      de la case (symetrique, aligne quelle que soit la rotation) ; la poutre d'etage a cote d'un poteau debout va jusqu'a
      sa face, son bout de poteau dessous se centre ; le corbeau pose contre lui vient toucher sa face.

Pieces, par essence de bois :
  Poutre de colombage    se raccorde toute seule : poteau, traverse, angle, T, croisement, sabliere basse, poteau d'angle
  Poutre d'etage         sommier saillant (24 x 24) en haut de sa case, sur la ligne de plancher
  Echarpe droite/gauche  diagonale d'une case ; a la suite elles forment une seule diagonale
  Croix de Saint-Andre   les deux diagonales d'une case ; empilees, elles font le treillis en losanges
  Grande echarpe d/g     diagonale d'une case de large sur deux de haut
  Corbeau                jambe de force sous un sommier ou un avant-toit
  About de solive        bout de solive sous un etage en encorbellement
  Encadrement de fenetre montants, linteau et appui ; plusieurs forment un seul cadre ; contre un poteau, il s'y appuie

Pose : comme l'echelle et la torche murale (PlacementSettings.RotationMode = BlockNormal, VariantRotation NESW). Modele :
32 unites = 1 bloc, origine au centre bas de la case, mur en z = -16, +Z vers le joueur, +X = droite du joueur face au mur.

Raccord (verifie dans le serveur, ConnectedBlockPatternRule / CustomConnectedBlockPattern) : regles en coordonnees de la
piece (TransformRulesToOrientation). Une regle FaceTags est vraie (Include) si la voisine est une piece a regle
CustomTemplate dont la forme porte l'etiquette ; une voisine ordinaire la rend fausse. Une regle BlockTypes ["Empty"] teste
l'air (BlockType.EMPTY_KEY). Les motifs d'une forme sont des OU, les regles d'un motif des ET ; aucune forme par defaut
n'est utile si les motifs couvrent tous les cas sans se chevaucher : le script le verifie par tirage au hasard.
Les voisines sont reevaluees dans un rayon d'un bloc ; seule la sabliere basse sous une diagonale regarde 2 blocs plus bas.

Ecrit : Common/Blocks/Eldanior/Colombages/*.blockymodel + Bois_<Essence>.png, Server/Item/Items/Build/Eldanior/Colombages/,
Server/Item/CustomConnectedBlockTemplates/Eldanior_Colombage*.json, Server/Item/Block/Hitboxes/Eldanior/Eldanior_Colombage*.json,
icones 64 px, rubrique creative Eldanior System > Construction.

Usage : python3 scripts/construction/gen_colombages.py <src/main/resources> [dossier_apercu]
"""
import glob, json, math, os, random, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
sys.path.insert(0, os.path.join(HERE, "..", "minerai"))
import png  # noqa: E402
from vanilla_assets import vanilla  # noqa: E402

RES = sys.argv[1]
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
COMMON = os.path.join(RES, "Common")
SERVER = os.path.join(RES, "Server")
MODEL_DIR = "Blocks/Eldanior/Colombages"
TEMPLATE = "Eldanior_Colombage"
CATEGORY = "Eldanior_System.Construction"

# Etiquettes (faces Up/Down de toutes les formes ; Up et Down ne tournent pas avec la piece)
T_ALL = "Colombage"                 # toutes les pieces
T_RAIL = "ColombageConnection"      # poutres et poutres d'etage : ce qui porte traverses et poteaux
T_POUTRE = "ColombagePoutre"
T_SOMMIER = "ColombageSommier"
T_FRAME = "ColombageFenetre"
T_CROIX = "ColombageCroix"
T_LIBRE = "ColombageLibre"           # poutre sans mur derriere (poteau seul) : ne change pas la forme des voisines
T_PILE = "ColombagePoteauCentre"     # poutre libre empilee (poteau debout) : au centre de sa case, quelle que soit sa rotation
T_SOLE = "ColombageSabliere"         # poutre posee sur le sol, avec traverse (sabliere basse)
# Position des poteaux d'une poutre, pour les diagonales et encadrements voisins : face ouest du poteau le plus a l'ouest,
# face est du plus a l'est (en unites, dans la case de la poutre)
FACE_O = {-8: "ColombageFaceO8", 0: "ColombageFaceO0", 16: "ColombageFaceO16"}
FACE_E = {8: "ColombageFaceE8", 0: "ColombageFaceE0", -16: "ColombageFaceE16"}

# Essences : id, libelle, texture de poutre du jeu, ressource de la recette, couleur des particules
# Les 11 bois du jeu (noms francais du jeu, ressource de la recette = celle des poutres du jeu dans ce bois ; couleur =
# moyenne de la texture). Sombre valide en jeu d'abord ; les autres ajoutees le 2026-12-08 (« fais-moi les autres couleurs »).
# Les modeles et les regles sont communs : une essence ne coute qu'une texture, 10 objets et leurs icones.
ESSENCES = {
    "Sombre": ("bois sombre", "Darkwood", "Wood_Darkwood", "#371E13"),
    "Tendre": ("bois tendre", "Softwood", "Wood_Softwood", "#593922"),
    "Clair": ("bois clair", "Lightwood", "Wood_Lightwood", "#C7AF91"),
    "Rouge": ("bois rouge", "Redwood", "Wood_Redwood", "#65321A"),
    "Dur": ("bois dur", "Hardwood", "Wood_Hardwood", "#582F1E"),
    "Noir": ("bois noir", "Blackwood", "Wood_Blackwood", "#191813"),
    "Sec": ("bois sec", "Drywood", "Wood_Drywood", "#9E7F57"),
    "Mort": ("bois mort", "Deadwood", "Wood_Deadwood", "#352C1D"),
    "Dore": ("bois doré", "Goldwood", "Wood_Goldenwood", "#976E33"),
    "Vert": ("bois vert", "Greenwood", "Wood_Greenwood", "#7B8048"),
    "Tropical": ("bois tropical", "Tropicalwood", "Wood_Tropicalwood", "#CAA058"),
}
ACTIVE = list(ESSENCES)

D_BEAM = 16                 # poteaux et traverses : un demi-bloc de large, un demi-bloc de saillie
W_BRACE, D_BRACE = 14, 15   # diagonales : presque affleurantes (15 contre 16, pas de faces confondues)
D_UNDER = 14                # diagonale du dessous dans la croix (mi-bois)
SOMMIER = (8, 32, 24)       # poutre d'etage : bas, haut, saillie
WALL = -16.0                # face du mur, en z
RAIL = (16, 32)             # traverse : moitie haute de la case
SOLE = (0, 16)              # sabliere basse : traverse posee sur le sol

ID_Q = {"x": 0, "y": 0, "z": 0, "w": 1}


def write_json(path, data, indent=2):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=indent, ensure_ascii=False)
        f.write("\n")


# ---------------------------------------------------------------------------------------------------------------------
# Atlas commun a toutes les essences : une place par taille de face, peinte ensuite pour chaque essence
class Atlas:
    W = 256

    def __init__(self):
        self.x = self.y = self.row = 0
        self.slots, self.cache = [], {}

    def put(self, w, h, kind):
        if kind == "grain":     # une bande par largeur : une face plus courte en prend le haut
            h = 128 if h <= 128 else 256
        key = (w, h, kind)
        if key in self.cache:
            return self.cache[key]
        if self.x + w > self.W:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        pos = (self.x, self.y)
        self.slots.append((pos, w, h, kind))
        self.x += w
        self.row = max(self.row, h)
        self.cache[key] = pos
        return pos

    def height(self):
        return max(32, (self.y + self.row + 31) // 32 * 32)


ATLAS = Atlas()
_ids = [0]


def nid():
    _ids[0] += 1
    return str(_ids[0])


def uv(pos):
    return {"offset": {"x": pos[0], "y": pos[1]}, "mirror": {"x": False, "y": False}, "angle": 0}


def vec(v):
    return {"x": round(v[0], 4), "y": round(v[1], 4), "z": round(v[2], 4)}


def q_axis(axis, deg):
    s = math.sin(math.radians(deg) / 2)
    return {"x": round(axis[0] * s, 6), "y": round(axis[1] * s, 6), "z": round(axis[2] * s, 6),
            "w": round(math.cos(math.radians(deg) / 2), 6)}


def box(name, center, size, q):
    """Boite dont l'axe Y local est le fil du bois (faces avant, arriere et flancs) ; dessus et dessous = bois de bout."""
    sx, sy, sz = [int(math.ceil(v - 1e-6)) for v in size]
    face = ATLAS.put(sx, sy, "grain")
    side = ATLAS.put(sz, sy, "grain")
    end = ATLAS.put(sx, sz, "end")
    return {"id": nid(), "name": name, "position": vec(center), "orientation": q,
            "shape": {"type": "box", "offset": vec((0, 0, 0)),
                      "stretch": {"x": round(size[0] / sx, 4), "y": round(size[1] / sy, 4), "z": round(size[2] / sz, 4)},
                      "settings": {"size": {"x": sx, "y": sy, "z": sz}},
                      "textureLayout": {"front": uv(face), "back": uv(face), "left": uv(side), "right": uv(side),
                                        "top": uv(end), "bottom": uv(end)},
                      "unwrapMode": "custom", "visible": True, "doubleSided": False, "shadingMode": "standard"},
            "children": []}


def beam(name, a, b, width, depth, z0=WALL):
    """Poutre de a vers b (points du plan du mur), plaquee contre le mur (ou a partir de z0)."""
    dx, dy = b[0] - a[0], b[1] - a[1]
    center = ((a[0] + b[0]) / 2.0, (a[1] + b[1]) / 2.0, z0 + depth / 2.0)
    return box(name, center, (width, math.hypot(dx, dy), depth), q_axis((0, 0, 1), math.degrees(math.atan2(dy, dx)) - 90))


def strut(name, a, b, width, thick):
    """Piece dans le plan perpendiculaire au mur (y, z) : de a vers b, points (x, y, z) de meme x."""
    dy, dz = b[1] - a[1], b[2] - a[2]
    center = tuple((a[i] + b[i]) / 2.0 for i in range(3))
    return box(name, center, (width, math.hypot(dy, dz), thick), q_axis((1, 0, 0), math.degrees(math.atan2(dz, dy))))


def rect(name, x0, x1, y0, y1, depth=D_BEAM, z0=WALL):
    """Rectangle du plan du mur en poutre ; le fil suit le grand cote."""
    if x1 - x0 <= 0 or y1 - y0 <= 0:
        return None
    if y1 - y0 >= x1 - x0:
        cx = (x0 + x1) / 2.0
        return beam(name, (cx, y0), (cx, y1), x1 - x0, depth, z0)
    cy = (y0 + y1) / 2.0
    return beam(name, (x0, cy), (x1, cy), y1 - y0, depth, z0)


def zbox(name, x0, x1, y0, y1, z0, z1):
    """Boite dont le fil suit z (piece de l'autre mur, dans un angle rentrant)."""
    return box(name, ((x0 + x1) / 2.0, (y0 + y1) / 2.0, (z0 + z1) / 2.0), (x1 - x0, z1 - z0, y1 - y0),
               q_axis((1, 0, 0), 90))


def model(children):
    return {"nodes": [{"id": nid(), "name": "Colombage", "position": vec((0, 0, 0)), "orientation": dict(ID_Q),
                       "shape": {"type": "none", "offset": vec((0, 0, 0)), "stretch": {"x": 1, "y": 1, "z": 1},
                                 "settings": {}, "textureLayout": {}, "unwrapMode": "custom", "visible": True,
                                 "doubleSided": False, "shadingMode": "standard"},
                       "children": [c for c in children if c]}], "lod": "auto"}


# ---------------------------------------------------------------------------------------------------------------------
# Conditions de raccord, en forme normale disjonctive : liste d'alternatives, chacune une liste de regles (ET)
def _rule(pos, include, key, value):
    return {"Position": {"X": pos[0], "Y": pos[1], "Z": pos[2]}, "IncludeOrExclude": "Include" if include else "Exclude",
            key: value}


def tag(pos, t):
    return [[_rule(pos, True, "FaceTags", {"Up": [t]})]]


def notag(pos, t):
    return [[_rule(pos, False, "FaceTags", {"Up": [t]})]]


def empty(pos):
    return [[_rule(pos, True, "BlockTypes", ["Empty"])]]


def filled(pos):
    """N'importe quel bloc, piece de colombage comprise."""
    return [[_rule(pos, False, "BlockTypes", ["Empty"])]]


def solid(pos):
    """Bloc plein ou objet qui n'est pas une piece de colombage (sol, mur, toit, porte, vitre...)."""
    return [[_rule(pos, False, "BlockTypes", ["Empty"]), _rule(pos, False, "FaceTags", {"Up": [T_ALL]})]]


def AND(*conds):
    out = [[]]
    for c in conds:
        out = [a + b for a in out for b in c]
    return out


def OR(*conds):
    return [alt for c in conds for alt in c]


UP, DN, FR, BK = (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)


def other_piece(pos, *without):
    """Piece de colombage qui ne porte aucune des etiquettes donnees."""
    return AND(tag(pos, T_ALL), *[notag(pos, t) for t in without])


def face_tags(posts):
    """Etiquettes de position des poteaux d'une forme : face ouest du plus a l'ouest, face est du plus a l'est (le carre
    d'angle dessine par la poutre de l'autre mur compte : c'est lui que les diagonales voisines doivent rejoindre)."""
    if not posts:
        return []
    out = []
    x0, x1 = min(p[0] for p in posts), max(p[1] for p in posts)
    if x0 in FACE_O:
        out.append(FACE_O[x0])
    if x1 in FACE_E:
        out.append(FACE_E[x1])
    return out


# ---------------------------------------------------------------------------------------------------------------------
# Poutre posee contre un mur (bloc derriere) : etat = (haut, bas, est, ouest)
#   haut  0 rien | 1 poutre au-dessus
#   bas   L libre (air ou autre piece) | P poutre dessous | S sol (bloc plein) : sabliere basse
#   cote  N rien | P poutre a cote | A angle sortant (bout de mur), qu'il y ait ou non une poutre sur l'autre mur
#         | R angle rentrant (bloc plein a cote) | F angle rentrant avec une poutre devant sur l'autre mur
# Poteaux d'angle : toujours 16 x 16, comme les autres. A : affleurant l'arete du bloc, chaque mur a le sien ; poser une
# poutre sur l'autre mur ne le deplace JAMAIS (v5 le poussait dans le carre du coin : decalage d'un etage a l'autre, retour
# en jeu du 2026-12-08). R / F : un seul poteau dans le coin, contre les deux murs ; F ajoute le bout de traverse de l'autre
# mur. Bout de mur d'un bloc de large (A des deux cotes) : un poteau au milieu.
def side_states(s):
    A, B = (s, 0, 0), (s, 0, -1)
    # une poutre posee dans le vide a cote (sans mur derriere) compte comme de l'air : la voisine garde son poteau
    # d'angle au lieu de tirer sa traverse jusqu'a elle (decalage d'un etage a l'autre vu en jeu le 2026-12-08)
    vide = OR(empty(A), tag(A, T_LIBRE))
    return {"N": OR(other_piece(A, T_RAIL), AND(vide, solid(B))),
            "P": AND(tag(A, T_RAIL), notag(A, T_LIBRE)),
            "A": AND(vide, OR(empty(B), tag(B, T_ALL))),
            "R": AND(solid(A), notag(FR, T_RAIL)),
            "F": AND(solid(A), tag(FR, T_RAIL))}


EDGES = ("A", "R", "F")


def edge_posts(e, w):
    """-> poteaux [(x0, x1, dessine)], bouts de traverse (lo, hi)."""
    if e == "A" and w == "A":
        return [(-8, 8, True)], -8, 8
    posts, lo, hi = [], -16, 16
    if e in EDGES:
        posts.append((0, 16, True))
        hi = 0
    if w in EDGES:
        posts.append((-16, 0, True))
        lo = 0
    return posts, lo, hi


def poutre_geo(u, d, e, w):
    """-> (boites, poteaux, traverse ?)"""
    r0, r1 = SOLE if d == "S" else RAIL
    E, W, U, D = e == "P", w == "P", u == "1", d == "P"
    if e in EDGES or w in EDGES:
        posts, lo, hi = edge_posts(e, w)
        out = [rect("Poteau_Angle", x0, x1, 0, 32) for x0, x1, drawn in posts if drawn]
        if e == "F":
            out.append(zbox("Retour_E", 0, 16, r0, r1, WALL + 16, WALL + 32))
        if w == "F":
            out.append(zbox("Retour_W", -16, 0, r0, r1, WALL + 16, WALL + 32))
        if E or W:
            out.append(rect("Traverse", lo, hi, r0, r1))
        return out, posts, E or W
    post = [(-8, 8, True)]
    if not (E or W):
        return [rect("Poteau", -8, 8, 0, 32)], post, False
    if not (U or D):
        return [rect("Traverse", -16, 16, r0, r1)], [], True
    if E and W and not (U and D):
        # sabliere : la traverse est continue, le poteau vient buter dessous ou dessus
        return [rect("Traverse", -16, 16, r0, r1),
                rect("Bras_H", -8, 8, r1, 32) if U else None,
                rect("Bras_B", -8, 8, 0, r0) if D else None], post, True
    # le poteau est continu (ou va jusqu'au coin), les traverses viennent buter sur ses flancs
    return [rect("Poteau", -8, 8, 0 if D else r0, 32 if U else r1),
            rect("Bras_W", -16, -8, r0, r1) if W else None,
            rect("Bras_E", 8, 16, r0, r1) if E else None], post, True


def poutre_states():
    ust = {"0": notag(UP, T_RAIL), "1": tag(UP, T_RAIL)}
    dst = {"L": OR(empty(DN), other_piece(DN, T_RAIL)), "P": tag(DN, T_RAIL), "S": solid(DN)}
    est, wst = side_states(1), side_states(-1)
    out = []
    for u, uc in ust.items():
        for d, dc in dst.items():
            for e, ec in est.items():
                for w, wc in wst.items():
                    boxes, posts, rail = poutre_geo(u, d, e, w)
                    tags = face_tags(posts) + ([T_SOLE] if d == "S" and rail else [])
                    out.append(("H%sB%sE%sW%s" % (u, d, e, w), AND(solid(BK), uc, dc, ec, wc), boxes, tags))
    # Poutre sans mur derriere (posee sur le sol, ou dans le vide) : un poteau seul, colle au bloc le plus proche
    # (a cote, en biais derriere = bout de mur, ou devant) ; au milieu de sa case s'il n'y a rien.
    AW, AE, BW, BE = (-1, 0, 0), (1, 0, 0), (-1, 0, -1), (1, 0, -1)
    # (DW / DE = bloc en biais derriere ; pas de minuscules : le disque du Mac confond Libre_eN et Libre_EN)
    xs = {"W": filled(AW), "E": AND(empty(AW), filled(AE)), "DW": AND(empty(AW), empty(AE), filled(BW)),
          "DE": AND(empty(AW), empty(AE), empty(BW), filled(BE)), "C": AND(empty(AW), empty(AE), empty(BW), empty(BE))}
    # Poteau debout (poutres libres empilees, retour en jeu du 2026-12-08 « si je veux en faire un poteau les blocs ne
    # s'assemblent pas bien ») : chaque etage se collait a ses propres voisins, et chaque bloc prend la rotation de la face
    # visee : les etages se decalaient. Des qu'une poutre libre est dessus ou dessous, la poutre est un poteau au centre
    # exact de sa case : symetrique, donc aligne quelle que soit la rotation de chaque bloc.
    # « libre » = pas de vrai bloc derriere : de l'air, ou une autre piece de colombage (on ne monte pas une poutre sur un
    # corbeau ou une poutre d'etage comme sur un mur : c'est ce qui cassait le poteau de la capture)
    libre = OR(empty(BK), tag(BK, T_ALL))
    pile = OR(tag(UP, T_LIBRE), tag(DN, T_LIBRE))
    out.append(("Libre_Pile", AND(libre, pile), [rect("Poteau", -8, 8, 0, 32, D_BEAM, -8)], [T_LIBRE, T_PILE]))
    seul = AND(notag(UP, T_LIBRE), notag(DN, T_LIBRE))
    for x, xc in xs.items():
        for z, zc in (("F", filled(FR)), ("N", empty(FR))):
            x0 = {"W": -16, "DW": -16, "E": 0, "DE": 0, "C": -8}[x]
            # contre le fond de sa case des qu'il a un voisin : il s'aligne sur les poteaux poses contre le mur a cote
            # (au milieu, il etait 8 en avant d'eux : decalage vu en jeu le 2026-12-08)
            z0 = 0 if z == "F" else (-8 if x == "C" else WALL)
            out.append(("Libre_%s%s" % (x, z), AND(libre, seul, xc, zc), [rect("Poteau", x0, x0 + 16, 0, 32, D_BEAM, z0)], [T_LIBRE]))
    return out


# Poutre d'etage : etat = (poteau dessous, est, ouest) ; cote C sortant avec un sommier sur l'autre mur (celui de l'est
# dessine le carre du coin) | A sortant seul (about affleurant) | R rentrant (bout du sommier de l'autre mur) | N
def sommier_side(s):
    A, B = (s, 0, 0), (s, 0, -1)
    return {"N": OR(other_piece(A, T_PILE), AND(empty(A), solid(B))),
            "L": tag(A, T_PILE),           # poteau debout a cote : le sommier va jusqu'a sa face (8 dans sa case)
            "C": AND(empty(A), tag(B, T_SOMMIER)),
            "A": AND(empty(A), OR(empty(B), other_piece(B, T_SOMMIER))),
            "R": solid(A)}


def sommier_geo(p, e, w):
    y0, y1, depth = SOMMIER
    x1 = 16 + depth if e == "C" else (24 if e == "L" else 16)
    out = [rect("Sommier", -24 if w == "L" else -16, x1, y0, y1, depth)]
    if e == "R":   # angle rentrant : bout du sommier de l'autre mur, dans cette case
        out.append(zbox("Retour_E", 16 - depth, 16, y0, y1, WALL + depth, WALL + 32))
    if w == "R":
        out.append(zbox("Retour_W", -16, -16 + depth, y0, y1, WALL + depth, WALL + 32))
    if p == "2":
        out.append(rect("Poteau", -8, 8, 0, y0, D_BEAM, -8))
    if p == "1":
        posts = edge_posts(e if e != "L" else "N", w if w != "L" else "N")[0] if (e not in "NL" or w not in "NL") \
            else [(-8, 8, True)]
        out += [rect("Poteau", x0, x1, 0, y0) for x0, x1, drawn in posts if drawn]
    return out


def sommier_states():
    # 2 : poteau debout dessous (au centre de sa case) : le bout de poteau sous le sommier se met au centre aussi
    pst = {"0": notag(DN, T_POUTRE), "1": AND(tag(DN, T_POUTRE), notag(DN, T_PILE)), "2": tag(DN, T_PILE)}
    est, wst = sommier_side(1), sommier_side(-1)
    return [("Sommier_P%sE%sW%s" % (p, e, w), AND(pc, ec, wc), sommier_geo(p, e, w), [])
            for p, pc in pst.items() for e, ec in est.items() for w, wc in wst.items()]


# ---------------------------------------------------------------------------------------------------------------------
# Diagonales. Comme en charpente, une diagonale va d'un assemblage a l'autre : son bout se pose dans l'angle forme par le
# poteau voisin (sa vraie position, lue sur ses etiquettes, poteau d'angle compris) et la traverse, la sabliere ou le sol ;
# puis il s'allonge juste assez pour que sa coupe (carree) tombe entierement dans ces pieces. Rien autour : coin de la case.
# Des echarpes a la suite restent sur une seule droite (bouts aux coins des cases).
def solve_end(p, u, hw, regions):
    if not regions:
        return 0.0
    n = (-u[1], u[0])

    def inside(q):
        return any(r[0] - 1e-6 <= q[0] <= r[1] + 1e-6 and r[2] - 1e-6 <= q[1] <= r[3] + 1e-6 for r in regions)

    for i in range(0, 161):
        t = i * 0.5
        c = (p[0] + u[0] * t, p[1] + u[1] * t)
        if all(inside((c[0] + n[0] * hw * k, c[1] + n[1] * hw * k)) for k in (-1, -0.75, -0.5, -0.25, 0, 0.25, 0.5, 0.75, 1)):
            return t
    return 0.0


def brace_box(name, a, b, ra, rb, width=W_BRACE, depth=D_BRACE):
    """Diagonale du point a au point b ; ra / rb : regions ou finir chaque bout (vide = s'arreter au point)."""
    dx, dy = b[0] - a[0], b[1] - a[1]
    L = math.hypot(dx, dy)
    ux, uy = dx / L, dy / L
    ta = solve_end(a, (-ux, -uy), width / 2.0, ra)
    tb = solve_end(b, (ux, uy), width / 2.0, rb)
    return beam(name, (a[0] - ux * ta, a[1] - uy * ta), (b[0] + ux * tb, b[1] + uy * tb), width, depth)


# piece -> (coin bas, coin haut, cases de haut, voisine dans le prolongement en bas, en haut)
BRACES = {
    "Echarpe_D": ((-16, 0), (16, 32), 1, (-1, -1), (1, 1)),
    "Echarpe_G": ((16, 0), (-16, 32), 1, (1, -1), (-1, 1)),
    "Grande_Echarpe_D": ((-16, 0), (16, 64), 2, (-1, -2), (1, 2)),
    "Grande_Echarpe_G": ((16, 0), (-16, 64), 2, (1, -2), (-1, 2)),
}


def brace_tag(piece):
    return "Colombage" + piece.replace("_", "")


def below_states(*skip):
    """Sous la case : -> {cle: (condition, hauteur d'appui, regions)} ; R traverse, S sabliere basse, A autre chose (air,
    sol : un bloc plein cache de lui-meme le bout qui y entre)."""
    return {"R": (AND(tag(DN, T_RAIL), notag(DN, T_SOLE)), 0, [(-96, 96, -16, 0)]),
            "S": (tag(DN, T_SOLE), -16, [(-96, 96, -32, -16)]),
            "A": (AND(notag(DN, T_RAIL), *[notag(DN, t) for t in skip]), 0, [])}


def above_states(h, *skip):
    up, top = (0, h, 0), 32 * h
    return {"R": (tag(up, T_RAIL), top + 16, [(-96, 96, top + 16, top + 32)]),
            "A": (AND(notag(up, T_RAIL), *[notag(up, t) for t in skip]), top, [])}


def post_states(s, pos):
    """Poteau de la voisine du cote s : -> {cle: (condition, face relative ou None)}."""
    faces = FACE_O if s > 0 else FACE_E
    out = {}
    for x, t in faces.items():
        rel = 32 + x if s > 0 else x - 32
        out["p%d" % abs(rel)] = (tag(pos, t), rel)
    out["n"] = (AND(*[notag(pos, t) for t in faces.values()]), None)
    return out


def post_region(face, h):
    if face is None:
        return []
    return [(face, face + 16, -64, 32 * h + 64)] if face > 0 else [(face - 16, face, -64, 32 * h + 64)]


def brace_states(piece):
    lo, hi, h, lown, highn = BRACES[piece]
    own = brace_tag(piece)
    ls, hs = (1 if lo[0] > 0 else -1), (1 if hi[0] > 0 else -1)
    LC, HC = (lown[0], lown[1], 0), (highn[0], highn[1], 0)
    LS, HS = (ls, 0, 0), (hs, h - 1, 0)
    low = {"C": (tag(LC, own), None)}
    for k, (c, y, reg) in below_states().items():
        for pk, (pc, face) in post_states(ls, LS).items():
            low[k + pk] = (AND(notag(LC, own), c, pc), (y, reg, face))
    high = {"C": (tag(HC, own), None)}
    for k, (c, y, reg) in above_states(h).items():
        for pk, (pc, face) in post_states(hs, HS).items():
            high[k + pk] = (AND(notag(HC, own), c, pc), (y, reg, face))
    out = []
    for lk, (lc, li) in low.items():
        for hk, (hc, hi_) in high.items():
            chained = li is None or hi_ is None
            a, b, ra, rb = lo, hi, [], []
            if li:
                y, reg, face = li
                ra = reg + post_region(face, h)
                if not chained:
                    a = (face if face is not None else lo[0], y)
            if hi_:
                y, reg, face = hi_
                rb = reg + post_region(face, h)
                if not chained:
                    b = (face if face is not None else hi[0], y)
            out.append(("Bas%s_Haut%s" % (lk, hk), AND(lc, hc), [brace_box(piece, a, b, ra, rb)], []))
    return out


# Croix : etat = (dessous, dessus, poteau ouest, poteau est). Les deux diagonales vont d'assemblage a assemblage ; croix
# empilees (C) : elles se rejoignent contre les poteaux, a la limite des cases (treillis en losanges).
def croix_states():
    down = {"C": (tag(DN, T_CROIX), 0, [])}
    down.update(below_states(T_CROIX))
    up = {"C": (tag(UP, T_CROIX), 32, [])}
    up.update(above_states(1, T_CROIX))
    out = []
    for dk, (dc, yd, rd) in down.items():
        for uk, (uc, yu, ru) in up.items():
            for wk, (wc, fw) in post_states(-1, (-1, 0, 0)).items():
                for ek, (ec, fe) in post_states(1, (1, 0, 0)).items():
                    xw = fw if fw is not None else -16
                    xe = fe if fe is not None else 16
                    pw, pe = post_region(fw, 1), post_region(fe, 1)
                    geo = [brace_box("Montante", (xw, yd), (xe, yu), rd + pw, ru + pe),
                           brace_box("Descendante", (xe, yd), (xw, yu), rd + pe, ru + pw, depth=D_UNDER)]
                    out.append(("Croix_B%s_H%s_W%s_E%s" % (dk, uk, wk, ek), AND(dc, uc, wc, ec), geo, []))
    return out


# ---------------------------------------------------------------------------------------------------------------------
# Pieces qui sortent du mur
def corbeau(w=WALL):
    """Jambe de force : bras horizontal en haut (deborde de 8 au-dessus de la case pour toucher le dessous d'un sommier) et
    contrefiche du pied du mur au bout du bras. w = plan d'appui (WALL contre un mur ; WALL - 8 contre un poteau debout,
    dont la face est 8 plus loin que le bord de la case)."""
    return [strut("Bras", (0, 34, w), (0, 34, WALL + 30), 12, 12),
            strut("Contrefiche", (0, 4, w + 5), (0, 28, WALL + 24), 10, 10),
            rect("Semelle", -6, 6, 0, 30, 6, w)]


def solive():
    # deborde de 8 au-dessus de la case, comme le corbeau, pour toucher le dessous d'une poutre d'etage
    return [strut("Solive", (0, 33, WALL), (0, 33, WALL + 30), 12, 14)]


# Encadrement de fenetre : haut/bas F autre encadrement | N ; cotes F encadrement | pNN poteau voisin dont la face est a NN
# (le montant comble jusqu'a lui, l'appui vient buter contre lui, le linteau contre le montant) | n montant et oreilles de 4
FRAME_T, FRAME_D, LINTEL_D, SILL_D, FILL_D = 6, 10, 12, 18, 14


def frame_geo(u, d, e, w):
    """e, w : "F", "n" ou la distance de la face du poteau voisin (24, 32, 48)."""
    out = []
    y0 = 0 if d == "F" else FRAME_T
    y1 = 32 if u == "F" else 32 - FRAME_T
    lint, sill = {}, {}
    for s, st in ((1, e), (-1, w)):
        if st == "n":
            out.append(rect("Montant", 16 - FRAME_T, 16, y0, y1, FRAME_D) if s > 0 else
                       rect("Montant", -16, -16 + FRAME_T, y0, y1, FRAME_D))
            lint[s], sill[s] = 20, 20
        elif st == "F":
            lint[s], sill[s] = 16, 16
        else:
            out.append(rect("Montant", 12, st, y0, 32, FILL_D) if s > 0 else rect("Montant", -st, -12, y0, 32, FILL_D))
            lint[s], sill[s] = 12, st
    if u != "F":
        out.append(rect("Linteau", -lint[-1], lint[1], 32 - FRAME_T, 32, LINTEL_D))
    if d != "F":
        out.append(rect("Appui", -sill[-1], sill[1], 0, FRAME_T, SILL_D))
    return out


def frame_side(s):
    pos = (s, 0, 0)
    out = {"F": (tag(pos, T_FRAME), "F")}
    for k, (c, face) in post_states(s, pos).items():
        if face is None:
            out["n"] = (AND(notag(pos, T_FRAME), c), "n")
        else:
            out[k] = (c, abs(face))
    return out


def frame_states():
    vst = {"F": lambda p: tag(p, T_FRAME), "N": lambda p: notag(p, T_FRAME)}
    out = []
    for u, uf in vst.items():
        for d, df in vst.items():
            for ek, (ec, ev) in frame_side(1).items():
                for wk, (wc, wv) in frame_side(-1).items():
                    out.append(("Cadre_H%sB%sE%sW%s" % (u, d, ek, wk), AND(uf(UP), df(DN), ec, wc), frame_geo(u, d, ev, wv), []))
    return out


# ---------------------------------------------------------------------------------------------------------------------
# Pieces : id -> (libelle, description, hitbox, quantite par bois, etiquettes de toutes ses formes)
def signature(boxes, tags):
    return json.dumps([sorted(json.dumps({k: v for k, v in b.items() if k not in ("id", "name")}, sort_keys=True)
                              for b in boxes if b), sorted(tags)])


ALIASES = {}   # (piece, etat) -> forme qui porte sa geometrie


def merge(piece, states):
    """Formes de meme geometrie et memes etiquettes fusionnees (leurs motifs s'ajoutent) : moins d'etats et de modeles."""
    groups, order = {}, []
    for name, cond, boxes, tags in states:
        sig = signature(boxes, tags)
        if sig in groups:
            groups[sig][1].extend(cond)
        else:
            groups[sig] = [name, list(cond), [b for b in boxes if b], list(tags)]
            order.append(sig)
        ALIASES[(piece, name)] = groups[sig][0]
    return [tuple(groups[s]) for s in order]


PIECES = {
    "Poutre": ("Poutre de colombage",
               "Se pose contre un mur et se raccorde toute seule : poteau, traverse, angle, T, croisement. Posée sur le "
               "sol, elle devient sablière basse. Au bout d'un mur ou dans un coin, elle devient poteau d'angle.",
               "", 4, [T_ALL, T_RAIL, T_POUTRE]),
    "Sommier": ("Poutre d'étage",
                "Grosse poutre saillante, en haut de sa case : posez-la sur la ligne de plancher, entre la pierre et le "
                "torchis. Fait le tour des angles et reçoit les poteaux.", "_Sommier", 2, [T_ALL, T_RAIL, T_SOMMIER]),
    "Echarpe_D": ("Écharpe de colombage (vers la droite)",
                  "Diagonale d'une case, montant vers la droite, d'un assemblage poteau-traverse à l'autre ; plusieurs à "
                  "la suite forment une seule grande diagonale.", "", 2, None),
    "Echarpe_G": ("Écharpe de colombage (vers la gauche)",
                  "Diagonale d'une case, montant vers la gauche, d'un assemblage poteau-traverse à l'autre ; plusieurs à "
                  "la suite forment une seule grande diagonale.", "", 2, None),
    "Croix": ("Croix de Saint-André",
              "Les deux diagonales d'une case, en X, d'un assemblage à l'autre. Empilées, elles forment un treillis en "
              "losanges.", "", 1, [T_ALL, T_CROIX]),
    "Grande_Echarpe_D": ("Grande écharpe de colombage (vers la droite)",
                         "Diagonale d'une case de large sur deux de haut, montant vers la droite. Occupe deux cases.",
                         "_Haute", 1, None),
    "Grande_Echarpe_G": ("Grande écharpe de colombage (vers la gauche)",
                         "Diagonale d'une case de large sur deux de haut, montant vers la gauche. Occupe deux cases.",
                         "_Haute", 1, None),
    "Corbeau": ("Corbeau de colombage",
                "Jambe de force qui sort du mur : posez-la sous une poutre d'étage ou sous un avant-toit.", "_Corbeau", 1,
                [T_ALL]),
    "Solive": ("About de solive", "Bout de solive qui sort du mur, sous un étage en encorbellement.", "_Solive", 2, [T_ALL]),
    "Fenetre": ("Encadrement de fenêtre",
                "Se pose devant une fenêtre : montants, linteau et appui. Plusieurs côte à côte ou l'un sur l'autre "
                "forment un seul cadre ; contre un poteau, il s'y appuie.", "_Fenetre", 2, [T_ALL, T_FRAME]),
}
for _p in BRACES:
    _l = PIECES[_p]
    PIECES[_p] = _l[:4] + ([T_ALL, brace_tag(_p)],)


def build_pieces():
    """piece -> liste de (forme, condition, boites, etiquettes propres) ; la premiere est celle de l'objet (par defaut)."""
    raw = {"Poutre": poutre_states(), "Sommier": sommier_states(), "Croix": croix_states(), "Fenetre": frame_states(),
           "Corbeau": [("Seul", notag(BK, T_PILE), [b for b in corbeau() if b], []),
                       ("Poteau", tag(BK, T_PILE), [b for b in corbeau(WALL - 8) if b], [])], "Solive": [("Seul", [], solive(), [])]}
    for p in BRACES:
        raw[p] = brace_states(p)
    out = {p: merge(p, s) for p, s in raw.items()}
    prefer = {"Poutre": "H1BPEPWP", "Sommier": "Sommier_P0ENWN", "Croix": "Croix_BA_HA_Wn_En",
              "Fenetre": "Cadre_HNBNEnWn"}
    for p in BRACES:
        prefer[p] = "BasAn_HautAn"
    for p, name in prefer.items():
        shapes = out[p]
        i = [s[0] for s in shapes].index(ALIASES[(p, name)])
        out[p] = [shapes[i]] + shapes[:i] + shapes[i + 1:]
    return out


def model_name(piece, shape):
    return "%s_%s" % (piece, shape)


def shape_tags(piece, shape):
    return PIECES[piece][4] + shape[3]


# ---------------------------------------------------------------------------------------------------------------------
# Verification des regles : evaluation fidele au serveur (CustomConnectedBlockPattern.checkPatternRuleAgainstBlockType)
def eval_rule(r, cell):
    """cell : None (air), "solid" (bloc ordinaire) ou ensemble d'etiquettes d'une piece."""
    inc = r["IncludeOrExclude"] == "Include"
    if "FaceTags" in r:
        if isinstance(cell, (set, frozenset)) and r["FaceTags"]["Up"][0] in cell:
            return inc
        return not inc
    if cell is None:
        return inc
    return not inc


def match_shapes(shapes, look):
    return [sh[0] for sh in shapes
            if any(all(eval_rule(r, look((r["Position"]["X"], r["Position"]["Y"], r["Position"]["Z"]))) for r in alt)
                   for alt in sh[1])]


def check_rules(pieces, trials=3000):
    kinds = [None, "solid"] + sorted({frozenset(shape_tags(p, s)) for p, shapes in pieces.items() for s in shapes},
                                     key=lambda k: sorted(k))
    rng = random.Random(7)
    bad = 0
    for piece, shapes in pieces.items():
        if not any(s[1] for s in shapes):
            continue
        cells = {}
        for s in shapes:
            for alt in s[1]:
                for r in alt:
                    p = r["Position"]
                    cells[(p["X"], p["Y"], p["Z"])] = None
        for _ in range(trials):
            world = {c: rng.choice(kinds) for c in cells}
            got = match_shapes(shapes, lambda c: world.get(c))
            if len(got) != 1:
                bad += 1
                if bad <= 5:
                    print("  ! %s : %d formes pour %s" % (piece, len(got), {k: (sorted(v) if isinstance(v, frozenset) else v)
                                                                            for k, v in world.items()}))
    print("regles : %s" % ("une forme et une seule dans tous les tirages" if not bad else "%d tirages fautifs" % bad))
    return bad == 0


# ---------------------------------------------------------------------------------------------------------------------
# Texture d'une essence : bande de fil (16 x 32) et bout (8 x 8) de la poutre du jeu ; aretes longues assombries
def paint(wood):
    w, h, px = vanilla("Common/Blocks/Structures/Tubes/Long_Thin_Textures/%s.png" % wood)
    H = ATLAS.height()
    tex = [[[0, 0, 0, 0] for _ in range(Atlas.W)] for _ in range(H)]
    for (x0, y0), sw, sh, kind in ATLAS.slots:
        for j in range(sh):
            for i in range(sw):
                if kind == "grain":
                    p = px[j % 32][i % 16]
                    k = 0.72 if (i == 0 or i == sw - 1) and sw > 3 else 1.0
                else:
                    p = px[j % 8][16 + i % 8]
                    k = 0.8 if (min(i, j, sw - 1 - i, sh - 1 - j) == 0 and min(sw, sh) > 3) else 1.0
                tex[y0 + j][x0 + i] = [int(p[0] * k), int(p[1] * k), int(p[2] * k), 255]
    return Atlas.W, H, tex


# ---------------------------------------------------------------------------------------------------------------------
def pattern(alt):
    return {"Type": "Custom", "TransformRulesToOrientation": True, "RulesToMatch": alt}


def template(piece, shapes):
    return {"ConnectsToOtherMaterials": True, "DefaultShape": shapes[0][0],
            "Shapes": {sh[0]: {"FaceTags": {"Up": shape_tags(piece, sh), "Down": shape_tags(piece, sh)},
                               "PatternsToMatchAnyOf": [pattern(a) for a in sh[1]]} for sh in shapes}}


def template_id(piece):
    return TEMPLATE if piece == "Poutre" else "%s_%s" % (TEMPLATE, piece)


def item_id(piece, ess):
    return "Eldanior_Colombage_%s_%s" % (piece, ess)


def item(piece, ess, shapes):
    label, desc, hitbox_suffix, qty, _tags = PIECES[piece]
    ess_label, wood, resource, color = ESSENCES[ess]
    iid = item_id(piece, ess)
    names = [s[0] for s in shapes]
    first = names[0]
    bt = {
        "Material": "Solid", "DrawType": "Model", "Opacity": "Transparent",
        "CustomModel": "%s/%s.blockymodel" % (MODEL_DIR, model_name(piece, first)),
        "CustomModelTexture": [{"Texture": "%s/Bois_%s.png" % (MODEL_DIR, ess), "Weight": 1}],
        "HitboxType": TEMPLATE + hitbox_suffix, "VariantRotation": "NESW",
        "PlacementSettings": {"RotationMode": "BlockNormal"},
        "Group": "Wood", "Flags": {},
        "Gathering": {"Breaking": {"GatherType": "Woods", "ItemId": iid}},
        "BlockParticleSetId": "Wood", "ParticleColor": color, "BlockSoundSetId": "Wood", "PhysicalMaterialId": "Wood",
        "TextureComputedColor": color,
        "ConnectedBlockRuleSet": {
            "Type": "CustomTemplate", "TemplateShapeAssetId": template_id(piece),
            "TemplateShapeBlockPatterns": {n: (iid if n == first else "*%s_State_Definitions_%s" % (iid, n)) for n in names}},
    }
    if len(names) > 1:
        bt["State"] = {"Definitions": {n: {"CustomModel": "%s/%s.blockymodel" % (MODEL_DIR, model_name(piece, n))}
                                       for n in names if n != first}}
    return {
        "$Comment": "Colombage (%s). Genere par scripts/construction/gen_colombages.py." % ess_label,
        "TranslationProperties": {"Name": "%s (%s)" % (label, ess_label), "Description": desc},
        "Categories": [CATEGORY],
        "ItemLevel": 15, "MaxStack": 100, "PlayerAnimationsId": "Block",
        "Icon": "Icons/ItemsGenerated/%s.png" % iid,
        "IconProperties": {"Scale": 0.5, "Rotation": [12.0, 20.0, 0.0], "Translation": [0.0, -12.0]},
        "Interactions": {"Primary": "Block_Primary", "Secondary": "Block_Secondary"},
        "Recipe": {"Input": [{"ResourceTypeId": resource, "Quantity": 1}],
                   "BenchRequirement": [{"Id": "Builders", "Type": "StructuralCrafting", "Categories": ["Beam"]}],
                   "OutputQuantity": qty},
        "BlockType": bt,
        "ResourceTypes": [{"Id": "Fuel"}, {"Id": "Charcoal"}],
        "FuelQuality": 3.0,
        "Tags": {"Type": ["Wood"]},
        "ItemSoundSetId": "ISS_Blocks_Wood",
    }


def hb(x0, x1, y0, y1, z0, z1):
    return {"Min": {"X": x0, "Y": y0, "Z": z0}, "Max": {"X": x1, "Y": y1, "Z": z1}}


HITBOXES = {  # en blocs ; Z = 0 contre le mur. Tout reste dans la case (sauf la grande echarpe, 2 de haut voulus).
    "": [hb(0, 1, 0, 1, 0, D_BEAM / 32.0)],
    "_Haute": [hb(0, 1, 0, 2, 0, D_BEAM / 32.0)],
    "_Sommier": [hb(0, 1, SOMMIER[0] / 32.0, 1, 0, SOMMIER[2] / 32.0)],
    "_Corbeau": [hb(0.3, 0.7, 0.75, 1, 0, 0.94), hb(0.3, 0.7, 0, 0.75, 0, 0.5)],
    "_Solive": [hb(0.3, 0.7, 0.8, 1, 0, 0.94)],
    "_Fenetre": [hb(0, 0.1875, 0, 1, 0, 0.375), hb(0.8125, 1, 0, 1, 0, 0.375),
                 hb(0.1875, 0.8125, 0.8125, 1, 0, 0.375), hb(0.1875, 0.8125, 0, 0.1875, 0, 0.5625)],
}


def add_category():
    path = os.path.join(SERVER, "Item", "Category", "CreativeLibrary", "Eldanior_System.json")
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    if not any(c.get("Id") == "Construction" for c in data["Children"]):
        data["Children"].append({"Id": "Construction", "Name": "Construction", "Icon": "Icons/ItemCategories/Build-Walls.png"})
        write_json(path, data)


# ---------------------------------------------------------------------------------------------------------------------
# Rendu de controle et icones (projection orthographique, tampon de profondeur)
def qrot(q, v):
    x, y, z, w = q["x"], q["y"], q["z"], q["w"]
    cx, cy, cz = y * v[2] - z * v[1], z * v[0] - x * v[2], x * v[1] - y * v[0]
    dx, dy, dz = y * cz - z * cy, z * cx - x * cz, x * cy - y * cx
    return (v[0] + 2 * (w * cx + dx), v[1] + 2 * (w * cy + dy), v[2] + 2 * (w * cz + dz))


def place(v, offset, facing):
    """Coordonnees de la piece -> monde. facing 0 : face +Z ; 90 : face +X (local (x, z) -> monde (z, -x))."""
    x, y, z = v
    if facing == 90:
        x, z = z, -x
    return (x + offset[0], y + offset[1], z + offset[2])


def quads_of(boxes, tex, offset=(0, 0, 0), facing=0):
    out = []
    light = {"front": 1.0, "right": 0.78, "left": 0.78, "top": 0.92, "bottom": 0.6, "back": 0.7}
    for node in boxes:
        s = node["shape"]
        size, st = s["settings"]["size"], s["stretch"]
        hx, hy, hz = size["x"] / 2.0, size["y"] / 2.0, size["z"] / 2.0
        c = (node["position"]["x"], node["position"]["y"], node["position"]["z"])

        def world(v):
            r = qrot(node["orientation"], (v[0] * st["x"], v[1] * st["y"], v[2] * st["z"]))
            return place((c[0] + r[0], c[1] + r[1], c[2] + r[2]), offset, facing)

        faces = {
            "front": ([(-hx, hy, hz), (hx, hy, hz), (hx, -hy, hz), (-hx, -hy, hz)], (size["x"], size["y"])),
            "back": ([(hx, hy, -hz), (-hx, hy, -hz), (-hx, -hy, -hz), (hx, -hy, -hz)], (size["x"], size["y"])),
            "right": ([(hx, hy, hz), (hx, hy, -hz), (hx, -hy, -hz), (hx, -hy, hz)], (size["z"], size["y"])),
            "left": ([(-hx, hy, -hz), (-hx, hy, hz), (-hx, -hy, hz), (-hx, -hy, -hz)], (size["z"], size["y"])),
            "top": ([(-hx, hy, -hz), (hx, hy, -hz), (hx, hy, hz), (-hx, hy, hz)], (size["x"], size["z"])),
            "bottom": ([(-hx, -hy, hz), (hx, -hy, hz), (hx, -hy, -hz), (-hx, -hy, -hz)], (size["x"], size["z"])),
        }
        for f, (verts, (w, h)) in faces.items():
            o = s["textureLayout"][f]["offset"]
            out.append(([world(v) for v in verts],
                        [(o["x"], o["y"]), (o["x"] + w, o["y"]), (o["x"] + w, o["y"] + h), (o["x"], o["y"] + h)],
                        light[f], tex))
    return out


def draw(quads, size, yaw, pitch, box=None, bg=None):
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def project(v):
        x = v[0] * cy + v[2] * sy
        z = -v[0] * sy + v[2] * cy
        return x, v[1] * cp - z * sp, v[1] * sp + z * cp

    if box is None:
        pts = [project(v) for vs, _, _, _ in quads for v in vs]
        box = (min(p[0] for p in pts), max(p[0] for p in pts), min(p[1] for p in pts), max(p[1] for p in pts))
    x0, x1, y0, y1 = box
    scale = size * 0.92 / max(x1 - x0, y1 - y0)
    mx, my = (x0 + x1) / 2.0, (y0 + y1) / 2.0
    img = [[list(bg) if bg else [0, 0, 0, 0] for _ in range(size)] for _ in range(size)]
    zb = [[-1e9] * size for _ in range(size)]

    def tri(a, b, c, ta, tb, tc, k, tex):
        area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0])
        if area <= 1e-6:       # face tournee vers l'arriere (ou de chant) : cachee
            return
        for y in range(max(0, int(min(a[1], b[1], c[1]))), min(size, int(max(a[1], b[1], c[1])) + 2)):
            for x in range(max(0, int(min(a[0], b[0], c[0]))), min(size, int(max(a[0], b[0], c[0])) + 2)):
                px, py = x + 0.5, y + 0.5
                w0 = ((b[0] - px) * (c[1] - py) - (b[1] - py) * (c[0] - px)) / area
                w1 = ((c[0] - px) * (a[1] - py) - (c[1] - py) * (a[0] - px)) / area
                w2 = 1 - w0 - w1
                if w0 < -1e-4 or w1 < -1e-4 or w2 < -1e-4:
                    continue
                d = w0 * a[2] + w1 * b[2] + w2 * c[2]
                if d <= zb[y][x]:
                    continue
                u, v = w0 * ta[0] + w1 * tb[0] + w2 * tc[0], w0 * ta[1] + w1 * tb[1] + w2 * tc[1]
                col = tex[min(len(tex) - 1, max(0, int(v)))][min(len(tex[0]) - 1, max(0, int(u)))]
                zb[y][x] = d
                img[y][x] = [min(255, int(col[0] * k)), min(255, int(col[1] * k)), min(255, int(col[2] * k)), 255]

    for verts, uvs, k, tex in quads:
        s = [project(v) for v in verts]
        s = [(size / 2.0 + (p[0] - mx) * scale, size / 2.0 - (p[1] - my) * scale, p[2]) for p in s]
        tri(s[0], s[1], s[2], uvs[0], uvs[1], uvs[2], k, tex)
        tri(s[0], s[2], s[3], uvs[0], uvs[2], uvs[3], k, tex)
    return img


def downscale(img, f):
    n = len(img) // f
    out = []
    for y in range(n):
        row = []
        for x in range(n):
            px = [img[y * f + j][x * f + i] for j in range(f) for i in range(f)]
            a = sum(p[3] for p in px)
            row.append([0, 0, 0, 0] if a == 0 else [int(sum(p[k] * p[3] for p in px) / a) for k in range(3)] + [int(a / len(px))])
        out.append(row)
    return out


def flat_quad(verts, color, k):
    return (verts, [(0, 0)] * 4, k, [[list(color) + [255]]])


# Scenes d'essai. Maison sur le modele des captures : facade a rez-de-chaussee de pierre (4 rangs), poutre d'etage avec
# corbeaux et abouts de solives, etage a colombages (croix en treillis, fenetre 2 x 2 encadree, echarpes en K), sabliere
# sous le toit ; bout gauche sans colombage sur le pignon (poteau d'angle affleurant) ; pignon droit a colombage jusqu'au
# sol (sabliere basse), angle partage avec la facade (un seul poteau dans le coin). Seconde scene : coin rentrant entre
# deux murs, bout de mur, poteau pose sur le sol loin des murs.
# P poutre, S poutre d'etage, / \ echarpes, X croix, F encadrement (devant une vitre), c corbeau, s solive, . rien.
# Rang du haut en premier.
FRONT = ["PPPPPPPPP",
         "PXPFFP./P",
         "PXPFFP/.P",
         "PXP..P\\.P",
         "SSSSSSSSS",
         "cscsscssc",
         ".........",
         "........."]
SIDE = ["PPPPP",
        "PXPFP",
        "PXPFP",
        "P/P\\P",
        "SSSSS",
        "PXP.P",
        "PXP/P",
        "PPPPP"]
STONE_ROWS = 4      # rangs de pierre de la facade (la poutre d'etage est devant le dernier)
KIND = {"P": "Poutre", "S": "Sommier", "/": "Echarpe_D", "\\": "Echarpe_G", "X": "Croix", "F": "Fenetre",
        "c": "Corbeau", "s": "Solive"}
STONE, PLASTER, GLASS = (122, 122, 116), (214, 196, 168), (60, 74, 92)


def scene_maison():
    rows, nf, ns = len(FRONT), len(FRONT[0]), len(SIDE[0])
    pieces, solids = {}, {}
    for x in range(nf):
        for z in range(-ns, 0):
            for y in range(rows):
                solids[(x, y, z)] = STONE if (z == -1 and y < STONE_ROWS) else PLASTER
    for r, line in enumerate(FRONT):
        for c, ch in enumerate(line):
            if ch in KIND:
                pieces[(c, rows - 1 - r, 0)] = (KIND[ch], 0)
                if ch == "F":
                    solids[(c, rows - 1 - r, -1)] = GLASS
    for r, line in enumerate(SIDE):
        for j, ch in enumerate(line):
            if ch in KIND:
                pieces[(nf, rows - 1 - r, -1 - j)] = (KIND[ch], 90)
                if ch == "F":
                    solids[(nf - 1, rows - 1 - r, -1 - j)] = GLASS
    roof = (rows, -2, nf + 1, -ns - 1, 1)     # hauteur, x0, x1, z0, z1 (en cases)
    return pieces, solids, roof


COIN_A = ["PPPPP",      # mur du fond, face +Z, x 0..4 ; la case x = 4 est dans le coin rentrant
          "P/PXP",
          "PPPPP"]
COIN_B = ["PPPP",       # mur de droite, face -X, z 1..4 (de gauche a droite en le regardant)
          "P\\XP",
          "PPPP"]


def scene_coin():
    rows = len(COIN_A)
    pieces, solids = {}, {}
    for y in range(rows):
        for x in range(0, 6):
            solids[(x, y, -1)] = STONE
        for z in range(0, 5):
            solids[(5, y, z)] = STONE
    for r, line in enumerate(COIN_A):
        for c, ch in enumerate(line):
            if ch in KIND:
                pieces[(c, rows - 1 - r, 0)] = (KIND[ch], 0)
    for r, line in enumerate(COIN_B):
        for j, ch in enumerate(line):
            if ch in KIND:
                pieces[(4, rows - 1 - r, 1 + j)] = (KIND[ch], 270)
    # poteau debout loin des murs : trois poutres libres empilees, chacune avec une rotation differente (comme quand on
    # vise la face du bloc d'en dessous), poutre d'etage a cote en haut et corbeau contre le poteau sous elle
    for y, r in ((0, 0), (1, 90), (2, 180)):
        pieces[(1, y, 3)] = ("Poutre", r)
    pieces[(0, 2, 3)] = ("Sommier", 0)
    pieces[(-1, 2, 3)] = ("Sommier", 0)
    pieces[(0, 1, 3)] = ("Corbeau", 270)
    for y in (1, 2):                           # autre face du bout de mur, sur deux etages seulement : les poteaux
        pieces[(-1, y, -1)] = ("Poutre", 270)  # d'angle des deux faces doivent rester alignes d'un etage a l'autre
    pieces[(-1, 0, 0)] = ("Poutre", 0)         # posee dans le vide a cote du bout de mur : alignee sur les poteaux
    return pieces, solids, None


def rot(d, facing):
    x, y, z = d
    if facing == 90:
        return (z, y, -x)
    if facing == 180:
        return (-x, y, -z)
    if facing == 270:
        return (-z, y, x)
    return (x, y, z)


def solve_scene(pieces_shapes, pieces, solids, roof):
    """Forme de chaque piece, comme le jeu : on reevalue jusqu'a ce que plus rien ne change (etiquettes dependantes)."""
    current = {cell: pieces_shapes[p][0] for cell, (p, _f) in pieces.items()}

    def world_cell(c):
        if c in pieces:
            return frozenset(shape_tags(pieces[c][0], current[c]))
        if c in solids or c[1] < 0:
            return "solid"
        if roof and c[1] == roof[0] and roof[1] <= c[0] <= roof[2] and roof[3] <= c[2] <= roof[4]:
            return "solid"
        return None

    for _ in range(6):
        changed = False
        for cell, (piece, facing) in pieces.items():
            shapes = pieces_shapes[piece]
            got = match_shapes(shapes, lambda d: world_cell(tuple(cell[i] + rot(d, facing)[i] for i in range(3))))
            new = {s[0]: s for s in shapes}[got[0]] if got else shapes[0]
            if new is not current[cell]:
                current[cell], changed = new, True
        if not changed:
            break
    return current


def place_all(v, offset, facing):
    x, y, z = v
    if facing == 90:
        x, z = z, -x
    elif facing == 180:
        x, z = -x, -z
    elif facing == 270:
        x, z = -z, x
    return (x + offset[0], y + offset[1], z + offset[2])


def cube_quads(solids):
    out = []
    dirs = {(0, 0, 1): 1.0, (1, 0, 0): 0.8, (-1, 0, 0): 0.8, (0, 1, 0): 0.95, (0, 0, -1): 0.7}
    for (x, y, z), col in solids.items():
        cx, cy, cz = x * 32, y * 32 + 16, z * 32
        for (dx, dy, dz), k in dirs.items():
            if (x + dx, y + dy, z + dz) in solids:
                continue
            if dz:
                zz = cz + 16 * dz
                v = [(cx - 16, cy + 16, zz), (cx + 16, cy + 16, zz), (cx + 16, cy - 16, zz), (cx - 16, cy - 16, zz)]
                if dz < 0:
                    v = v[::-1]
            elif dx:
                xx = cx + 16 * dx
                v = [(xx, cy + 16, cz - 16 * dx), (xx, cy + 16, cz + 16 * dx), (xx, cy - 16, cz + 16 * dx),
                     (xx, cy - 16, cz - 16 * dx)]
                v = [(p[0], p[1], p[2]) for p in v]
                if dx > 0:
                    v = [(xx, cy + 16, cz + 16), (xx, cy + 16, cz - 16), (xx, cy - 16, cz - 16), (xx, cy - 16, cz + 16)]
                else:
                    v = [(xx, cy + 16, cz - 16), (xx, cy + 16, cz + 16), (xx, cy - 16, cz + 16), (xx, cy - 16, cz - 16)]
            else:
                yy = cy + 16
                v = [(cx - 16, yy, cz - 16), (cx + 16, yy, cz - 16), (cx + 16, yy, cz + 16), (cx - 16, yy, cz + 16)]
            out.append(flat_quad(v, col, k))
    return out


def render_scene(pieces_shapes, scene, tex, yaw, size=1200, pitch=12):
    pieces, solids, roof = scene
    current = solve_scene(pieces_shapes, pieces, solids, roof)
    quads, used = [], {}
    for cell, (piece, facing) in pieces.items():
        shape = current[cell]
        used[(piece, shape[0])] = used.get((piece, shape[0]), 0) + 1
        off = (cell[0] * 32, cell[1] * 32, cell[2] * 32)
        for q in quads_of(shape[2], tex):
            quads.append(([place_all(v, off, facing) for v in q[0]],) + q[1:])
    quads += cube_quads(solids)
    xs = [c[0] for c in list(solids) + list(pieces)]
    zs = [c[2] for c in list(solids) + list(pieces)]
    x0, x1, z0, z1 = min(xs) * 32 - 80, max(xs) * 32 + 80, min(zs) * 32 - 80, max(zs) * 32 + 80
    quads.append(flat_quad([(x0, 0, z0), (x1, 0, z0), (x1, 0, z1), (x0, 0, z1)], (96, 128, 70), 0.9))
    if roof:
        H, rx0, rx1, rz0, rz1 = roof
        a, b, c, d = rx0 * 32 - 16, rx1 * 32 + 16, rz0 * 32 - 16, rz1 * 32 + 16
        quads.append(flat_quad([(a, H * 32 + 8, c), (b, H * 32 + 8, c), (b, H * 32 + 8, d), (a, H * 32 + 8, d)], (120, 70, 60), 0.95))
        quads.append(flat_quad([(a, H * 32 + 8, d), (b, H * 32 + 8, d), (b, H * 32, d), (a, H * 32, d)], (100, 58, 50), 0.7))
        quads.append(flat_quad([(b, H * 32 + 8, d), (b, H * 32 + 8, c), (b, H * 32, c), (b, H * 32, d)], (100, 58, 50), 0.6))
        quads.append(flat_quad([(a, H * 32 + 8, c), (a, H * 32 + 8, d), (a, H * 32, d), (a, H * 32, c)], (100, 58, 50), 0.6))
    return draw(quads, size, yaw, pitch, bg=(150, 190, 225, 255)), used


def main():
    pieces = build_pieces()
    ok = check_rules(pieces)
    model_dir = os.path.join(COMMON, *MODEL_DIR.split("/"))
    os.makedirs(model_dir, exist_ok=True)
    for old in glob.glob(os.path.join(model_dir, "*.blockymodel")):   # formes des versions precedentes
        os.remove(old)
    names = [model_name(piece, s[0]).lower() for piece, shapes in pieces.items() for s in shapes]
    assert len(names) == len(set(names)), "deux modeles ne different que par la casse (le Mac les confond)"
    n_models = 0
    for piece, shapes in pieces.items():
        for s in shapes:
            with open(os.path.join(model_dir, model_name(piece, s[0]) + ".blockymodel"), "w", encoding="utf-8") as f:
                json.dump(model(s[2]), f, indent=1, ensure_ascii=False)
            n_models += 1
    templates = os.path.join(SERVER, "Item", "CustomConnectedBlockTemplates")
    for old in glob.glob(os.path.join(templates, TEMPLATE + "*.json")):
        os.remove(old)
    for piece, shapes in pieces.items():
        write_json(os.path.join(templates, template_id(piece) + ".json"), template(piece, shapes), indent=None)
    for suffix, boxes in HITBOXES.items():
        write_json(os.path.join(SERVER, "Item", "Block", "Hitboxes", "Eldanior", TEMPLATE + suffix + ".json"), {"Boxes": boxes})
    add_category()
    icon_yaw = {"Poutre": 20, "Croix": 20, "Sommier": 30, "Corbeau": 60, "Solive": 50, "Fenetre": 25}
    for ess in ACTIVE:
        w, h, tex = paint(ESSENCES[ess][1])
        png.write(os.path.join(model_dir, "Bois_%s.png" % ess), w, h, tex)
        item_dir = os.path.join(SERVER, "Item", "Items", "Build", "Eldanior", "Colombages")
        for old in glob.glob(os.path.join(item_dir, "*_%s.json" % ess)):
            os.remove(old)
        for piece, shapes in pieces.items():
            write_json(os.path.join(item_dir, item_id(piece, ess) + ".json"), item(piece, ess, shapes))
            png.write(os.path.join(COMMON, "Icons", "ItemsGenerated", item_id(piece, ess) + ".png"), 64, 64,
                      downscale(draw(quads_of(shapes[0][2], tex), 256, icon_yaw.get(piece, 20), 12), 4))
        print("%-7s texture %dx%d, %d pieces" % (ess, w, h, len(pieces)))
        if PREVIEW and ess == ACTIVE[0]:      # apercus du premier bois seulement (les regles sont communes)
            os.makedirs(PREVIEW, exist_ok=True)
            for name, scene, yaw in (("maison_droite", scene_maison(), -36), ("maison_gauche", scene_maison(), 30),
                                     ("coin", scene_coin(), 35)):
                img, used = render_scene(pieces, scene, tex, yaw)
                png.write(os.path.join(PREVIEW, "colombage_%s_%s.png" % (ess, name)), 1200, 1200, img)
                print("%s : %s" % (name, ", ".join("%s/%s x%d" % (p, s, n) for (p, s), n in sorted(used.items()))))
    sizes = sum(os.path.getsize(f) for f in glob.glob(os.path.join(templates, TEMPLATE + "*.json")))
    print("%d modeles ; regles %d Ko ; formes : %s" % (n_models, sizes // 1024,
                                                       ", ".join("%s %d" % (p, len(s)) for p, s in pieces.items())))
    if not ok:
        sys.exit(1)


if __name__ == "__main__":
    main()
