"""Etablis v3 (2026-12-09) : les 15 ateliers autres que la couture, refaits comme elle.

Demandes de l'utilisateur : « analyse bien le Bench_Armor… base-toi sur l'armor en l'ameliorant », « n'hesite pas a utiliser
des elements, objets, items du jeu vanilla », « essaie 3 blocs de largeur », puis, la couture validee (« c'est bien mieux »),
« maintenant que tu as compris ce que je voulais, tu peux ameliorer les autres bench ».

Methode (scripts/ateliers/blocky_kit.py) : chaque etabli = un etabli du jeu (2 blocs, glisse d'un bloc vers +X) + un 3e bloc
a gauche fait de meubles et d'objets du jeu, garni d'objets du metier. 3 blocs de large, case de base au milieu
(x de -48 a 48). Hitbox calculee case par case sur la geometrie (une boite par case).

Usage : python3 scripts/ateliers/gen_etablis_v3.py <src/main/resources> [dossier_apercu] [Nom ...]
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import blocky_kit as K  # noqa: E402
from blocky_kit import q_axis, qmul, yrot  # noqa: E402

BT = "BlockTextures/"
DS = "Blocks/Decorative_Sets/"
X = (1, 0, 0)
Z = (0, 0, 1)


def bench(a, path, dx=32, tex=None, **kw):
    """Etabli du jeu (x de -48 a 16) glisse vers +X : il occupe les 2 cases de droite."""
    return a.prop("Blocks/Benches/" + path, tex=tex and "Blocks/Benches/" + tex, pos=(dx, 0, 0), prefix="Etabli_", **kw)


def tex_box(a, name, pos, size, side, top=None, q=K.ID_Q, tone=None):
    """Boite aux textures de blocs du jeu (1 px par unite, comme les blocs)."""
    return a.box(name, pos, size, K.block_faces(BT + side, top and BT + top, tone=tone), q=q, density=1)


def log(a, name, pos, length, d=10, along="z", bark="Wood_Trunk_Oak_Side.png", end="Wood_Trunk_Oak_Top.png", q=K.ID_Q):
    """Rondin couche : ecorce sur le pourtour, bois de bout aux extremites."""
    side, top = K.block_faces(BT + bark), K.block_faces(BT + end)

    def faces(face, w, h):
        ends = ("front", "back") if along == "z" else ("left", "right")
        return top(face, w, h) if face in ends else side("front", w, h)
    size = (d, d, length) if along == "z" else (length, d, d)
    return a.box(name, pos, size, faces, q=q, density=1)


def add(a, node):
    a.roots.append(node)
    return node


# ---------------------------------------------------------------------------------------------------------------------
def scierie(a):
    bench(a, "Lumbermill", dx=30)
    # Tas de grumes (chene) : 3 en bas, 2 dessus, calees ; une hache plantee dans celle du haut
    for i, x in enumerate((-41, -31, -21)):
        add(a, log(a, "Grume_%d" % i, (x + 0.4 * i, 5, -1), 28 - 2 * (i % 2), 10))
    for i, x in enumerate((-36, -26)):
        add(a, log(a, "Grume_H%d" % i, (x, 14.3, -1.5 + i), 26, 9.4))
    add(a, log(a, "Grume_S", (-31, 23.2, -1), 24, 8.8))
    a.prop("Items/Tools/Hatchet/Iron", pos=(-30, 27.4, 4), q=qmul(yrot(80), q_axis(X, 20)), scale=0.36, prefix="Hache_", anchor=True)
    a.prop("Blocks/Farming/Stick_Pile", pos=(-34, 0, 12), q=yrot(20), scale=0.5, prefix="Copeaux_", anchor=True)
    return None


def fonderie(a):
    bench(a, "Furnace", dx=33, tex="Furnace_Texture.png")
    a.prop(DS + "Ancient/Crate", pos=(-33, 0, -5), q=yrot(4), scale=0.72, prefix="Caisse_", anchor=True)
    for i, (m, x, z, y) in enumerate((("Iron", -38, -9, 23.1), ("Iron", -33, -9, 23.1), ("Gold", -28, -9, 23.1),
                                      ("Copper", -35.5, -9, 27.4), ("Iron", -30.5, -9, 27.4))):
        a.prop("Resources/Materials/Ingot", tex="Resources/Materials/Ingot_Textures/%s.png" % m, pos=(x, y, z),
               q=yrot(2 * i - 3), scale=0.62, prefix="Lingot_%d_" % i, anchor=True)
    a.prop("Resources/Ores/Ore_Large", tex="Resources/Ores/Ore_Textures/Iron.png", pos=(-38, 0, 10), q=yrot(30), scale=0.3,
           prefix="Minerai_", anchor=True)
    a.prop("Resources/Ores/Ore_Large", tex="Resources/Ores/Ore_Textures/Copper.png", pos=(-26, 0, 11), q=yrot(-50), scale=0.24,
           prefix="Minerai2_", anchor=True)
    return ("#ff8a3a", 9)


def forge(a):
    bench(a, "Armory")
    # Mannequin d'armurier : le poteau et l'armure de l'etabli d'armure du jeu, redresses, sur un socle
    stand = K.model("Blocks/Benches/Armor.blockymodel")
    dummy = None

    def find(ns):
        for n in ns:
            if n["name"] == "Dummy":
                return n
            r = find(n.get("children", []))
            if r:
                return r
    dummy = find(stand["nodes"])
    qd = dummy["orientation"]
    inv = {"x": -qd["x"], "y": -qd["y"], "z": -qd["z"], "w": qd["w"]}
    add(a, tex_box(a, "Socle", (-32, 2, 0), (20, 4, 20), "Wood_Darkwood_Planks.png"))
    add(a, tex_box(a, "Poteau", (-32, 15, 0), (4, 22, 4), "Wood_Darkwood_Planks.png"))
    a.add_model(stand, K.texture("Blocks/Benches/Armor_Texture.png"), keep=("Dummy",), pos=(-32, 24, 0), q=qmul(yrot(15), inv),
                scale=1.0, prefix="Mannequin_", anchor=True)
    a.prop("Items/Weapons/Shield/Iron", pos=(-22, 0, 9), q=qmul(yrot(-70), q_axis(X, -12)), scale=0.42, prefix="Bouclier_", anchor=True)
    return ("#ff8a3a", 6)


def ferronnerie(a):
    bench(a, "Weapon", dx=33)
    a.prop(DS + "Ancient/Crate", pos=(-35, 0, -6), q=yrot(-6), scale=0.66, prefix="Caisse_", anchor=True)
    for i in range(4):
        a.prop("Resources/Materials/Ingot", tex="Resources/Materials/Ingot_Textures/Iron.png",
               pos=(-39 + 5 * (i % 2) + 2.5 * (i // 2), 21.1 + 4.3 * (i // 2), -7), q=yrot(3 - 2 * i), scale=0.62,
               prefix="Barre_%d_" % i, anchor=True)
    a.prop("Blocks/Miscellaneous/Bucket_Full", tex="Blocks/Miscellaneous/Bucket_Texture_Water.png", pos=(-28, 0, 9), q=yrot(15),
           scale=0.7, prefix="Seau_", anchor=True)
    a.prop("Items/Tools/Hammer/Iron", pos=(-37, 0, 10), q=qmul(yrot(30), q_axis(Z, 90)), scale=0.36, prefix="Marteau_", anchor=True)
    return ("#ff8a3a", 6)


def cuisine(a):
    bench(a, "Cooking", dx=32)
    a.prop(DS + "Village/Barrel", tex=DS + "Village/Barrel_Tavern.png", pos=(-34, 0, -4), q=yrot(10), scale=0.92, prefix="Tonneau_",
           anchor=True)
    a.prop("Items/Consumables/Food/Bread", pos=(-37, 31.3, -6), q=yrot(30), scale=0.4, prefix="Pain_", anchor=True)
    a.prop("Items/Consumables/Food/Cheese", pos=(-30, 31.3, -1), q=yrot(-20), scale=0.4, prefix="Fromage_", anchor=True)
    a.prop(DS + "Ancient/Sack", pos=(-25, 0, 10), q=yrot(-15), scale=0.8, prefix="Sac_", anchor=True)
    a.prop("Resources/Ingredients/Onion", pos=(-38, 0, 11), q=yrot(40), scale=0.4, prefix="Oignon_", anchor=True)
    return ("#ffb060", 6)


def tannerie(a):
    bench(a, "Tannery", dx=33)
    a.prop("Blocks/Miscellaneous/Cauldron", pos=(-33, 0, -4), q=yrot(90), scale=0.68, prefix="Cuve_", anchor=True)
    a.prop("Resources/Materials/Leather", tex="Resources/Materials/Leather_Textures/Medium.png", pos=(-38, 0, 11), q=yrot(20),
           scale=0.45, prefix="Cuir_", anchor=True)
    return None


def sellerie(a):
    bench(a, "Workbench", dx=32)
    # Chevalet a selle : poutre le long de Z sur deux paires de pieds ecartes ; selle du cheval du jeu posee dessus
    W = "Wood_Darkwood_Planks.png"
    for i, z in enumerate((-10, 10)):
        for j, sx in enumerate((-1, 1)):
            add(a, tex_box(a, "Pied_%d%d" % (i, j), (-32 + 4.2 * sx, 9, z), (2.5, 19, 2.5), W, q=q_axis(Z, 14 * sx)))
        add(a, tex_box(a, "Entretoise_%d" % i, (-32, 6, z), (11, 2, 2), W))
    add(a, tex_box(a, "Poutre", (-32, 19.5, 0), (4, 3, 28), W))
    a.prop("NPC/Livestock/Horse/Models/Attachments/Saddle", pos=(-32, 21, -6), q=yrot(0), scale=0.36, prefix="Selle_")
    a.prop("Resources/Materials/Strap_Leather", pos=(4, 29.5, -6), q=yrot(30), scale=0.4, prefix="Sangle_", anchor=True)
    return None


def tissage(a):
    bench(a, "Loom", dx=30)
    a.prop(DS + "Ancient/Crate", pos=(-35, 0, -6), q=yrot(-5), scale=0.66, prefix="Caisse_", anchor=True)
    a.prop(DS + "Ancient/Sack", pos=(-36, 21.1, -6), q=yrot(10), scale=0.9, prefix="Sac_", anchor=True)
    for i, (x, z) in enumerate(((-38, -8), (-34.5, -4.5), (-36, -9))):
        a.prop("Resources/Ingredients/Cotton", pos=(x, 40, z), q=yrot(40 * i), scale=0.35, prefix="Coton_%d_" % i, anchor=True)
    a.prop("Resources/Materials/Silk_Ball", tex="Resources/Materials/Ingredient_Spider_Silk.png", pos=(-27, 0, 10), q=yrot(30),
           scale=0.4, prefix="Pelote_", anchor=True)
    a.prop("Resources/Materials/Wool_Bolt", tex="Resources/Materials/Wool_Bolt_Textures/White.png", pos=(-38, 0, 10), q=yrot(80),
           scale=0.42, prefix="Laine_", anchor=True)
    return None


def charpente(a):
    bench(a, "Carpenter", dx=33)
    # Pile de planches (2 piles de 5) sur des cales, une echelle appuyee
    for c, x in enumerate((-39, -27)):
        add(a, tex_box(a, "Cale_%d" % c, (x, 1, 0), (10, 2, 3), "Wood_Darkwood_Planks.png"))
        for i in range(5 - c):
            add(a, tex_box(a, "Planche_%d_%d" % (c, i), (x + 0.4 * ((i * 3) % 3 - 1), 3.5 + 3 * i, 0), (10, 3, 30),
                           "Wood_Softwood_Planks_Side.png", q=yrot((i * 7 + c * 3) % 5 - 2)))
    for i in range(3):
        add(a, tex_box(a, "Debout_%d" % i, (-44 + 2.2 * i, 22, -12 + 1.6 * i), (2, 44, 8), "Wood_Softwood_Planks_Side.png",
                       q=q_axis(Z, -8 - 2 * i)))
    return None


def maconnerie(a):
    bench(a, "Builder", dx=32)
    # Palette de pierres taillees
    add(a, tex_box(a, "Palette", (-32, 2, 0), (30, 4, 28), "Wood_Darkwood_Planks.png"))
    for i, (x, y, z, t) in enumerate(((-39, 4, -7, "Rock_Stone_Brick_Smooth.png"), (-25, 4, -7, "Rock_Stone_Brick_Smooth.png"),
                                      (-39, 4, 7, "Rock_Stone_Brick.png"), (-25, 4, 7, "Rock_Stone_Brick_Smooth.png"),
                                      (-32, 16, -7, "Rock_Stone_Brick_Smooth.png"), (-32, 16, 7, "Rock_Marble_Brick_Side.png"))):
        add(a, tex_box(a, "Pierre_%d" % i, (x, y + 6, z), (13, 12, 13), t, q=yrot((i * 5) % 7 - 3), tone=(150, 150, 156, 0.75)))
    a.prop("Items/Tools/Pickaxe/Iron", pos=(-31, 28, 0), q=qmul(yrot(20), q_axis(Z, 90)), scale=0.34, prefix="Pic_", anchor=True)
    return None


def ebenisterie(a):
    bench(a, "Workbench2", dx=32)
    a.prop(DS + "Lumberjack/Chair", pos=(-33, 0, 0), q=yrot(25), scale=0.95, prefix="Chaise_", anchor=True)
    for i in range(3):
        add(a, tex_box(a, "Planche_%d" % i, (-44 + 2.2 * i, 16, -12 + 1.5 * i), (2, 32, 8), "Wood_Hardwood_Planks_Side.png",
                       q=q_axis(Z, -10 - 2 * i)))
    return None


def alchimie(a):
    bench(a, "Alchemy", dx=32)
    a.prop(DS + "Village/Shelf_Box", tex=DS + "Village/Shelf_Book_default.png", pos=(-32, 0, 0), prefix="Casier_")
    for i, (c, x, y) in enumerate((("Green", -40, 4), ("Purple", -34.5, 4), ("Blue", -28.5, 4), ("Red", -23, 4),
                                   ("Cyan", -38, 32), ("Yellow", -27, 32))):
        a.prop("Items/Consumables/Potions/Potion", tex="Items/Consumables/Potions/Potion_Textures/%s.png" % c, pos=(x, y, -8.5),
               q=yrot(12 * i - 20), scale=0.42 if y < 10 else 0.36, prefix="Fiole_%d_" % i, anchor=True)
    a.prop("Blocks/Miscellaneous/Cauldron", pos=(-32, 0, 8), q=yrot(0), scale=0.48, prefix="Chaudron_", anchor=True)
    return ("#9cff8a", 6)


def jardin(a):
    bench(a, "Farming", dx=31)
    a.prop(DS + "Village/Planter", pos=(-32, 0, -2), scale=0.85, prefix="Jardiniere_", anchor=True)
    a.prop("Blocks/Foliage/Plants/Bush_Berry", pos=(-32, 27.2, -2), scale=0.7, prefix="Buisson_", anchor=True)
    a.prop("Resources/Plants/SeedBag", pos=(-40, 0, 12), q=yrot(20), scale=0.5, prefix="Graines_", anchor=True)
    a.prop("Items/Tools/Hoe/Iron", pos=(-20, 0, 12), q=qmul(yrot(-30), q_axis(Z, 90)), scale=0.36, prefix="Houe_", anchor=True)
    return None


def pecherie(a):
    a.prop(DS + "Village/Counter", pos=(32, 0, 0), prefix="Comptoir_")
    for i, (x, z, r) in enumerate(((2, -2, 20), (14, 3, -15), (26, -4, 40))):
        a.prop("Blocks/Miscellaneous/Dead_Fish", pos=(x, 32, z), q=yrot(r), scale=0.27, prefix="Poisson_%d_" % i, anchor=True)
    # Sechoir au fond du comptoir : deux montants, une barre, poissons pendus par la queue
    W = "Wood_Darkwood_Planks.png"
    for i, x in enumerate((-13, 45)):
        add(a, tex_box(a, "Montant_%d" % i, (x, 48, -13.5), (3, 32, 3), W))
    add(a, tex_box(a, "Barre", (16, 63, -13.5), (61, 2.5, 2.5), W))
    for i, x in enumerate((0, 12, 24, 34)):
        a.prop("Blocks/Miscellaneous/Dead_Fish", pos=(x, 47 - 2 * (i % 2), -13), q=qmul(yrot(90 + 10 * (i % 2)), q_axis(Z, 90)),
               scale=0.22, prefix="Seche_%d_" % i, anchor=True)
    a.prop("Resources/Ingredients/Fish_Piece", pos=(36, 32, 6), q=yrot(10), scale=0.5, prefix="Filet_", anchor=True)
    a.prop("Blocks/Miscellaneous/Bucket_Full", tex="Blocks/Miscellaneous/Bucket_Texture_Water.png", pos=(-4, 0, 10), q=yrot(15),
           scale=0.7, prefix="Seau_", anchor=True)
    a.prop(DS + "Ancient/Crate", pos=(-33, 0, -4), q=yrot(-4), scale=0.66, prefix="Caisse_", anchor=True)
    a.prop("Blocks/Farming/Trap_Fishing_Full", pos=(-33, 21.2, -4), q=yrot(90), scale=0.36, prefix="Nasse_", anchor=True)
    for i, x in enumerate((-44, -40)):
        a.prop("Items/Tools/Fishing_Rod/FishingRod", pos=(x, 0, 11 - i * 2), q=qmul(yrot(-90), q_axis(X, -10 - 4 * i)), scale=0.2,
               prefix="Canne_%d_" % i, anchor=True)
    return None


def arcanes(a):
    bench(a, "ArcaneTable", dx=27, tex="ArcaneTable_Texture_On.png")
    t = (118, 112, 140, 0.7)
    add(a, tex_box(a, "Socle", (-35, 8, 0), (18, 16, 18), "Rock_Stone_Brick_Ornate.png", "Rock_Stone_Brick_Smooth.png", tone=t))
    add(a, tex_box(a, "Socle_Bas", (-35, 1.5, 0), (22, 3, 22), "Rock_Stone_Brick_Smooth.png", tone=t))
    add(a, tex_box(a, "Socle_Haut", (-35, 17, 0), (22, 2, 22), "Rock_Stone_Brick_Smooth.png", tone=t))
    a.prop("Resources/Crystals/Crystal_Big", tex="Resources/Crystals/Crystal_Big_Textures/Purple.png", pos=(-35, 18, 0), q=yrot(20),
           scale=0.5, prefix="Cristal_", anchor=True)
    a.prop("Resources/Crystals/Crystal_Big", tex="Resources/Crystals/Crystal_Big_Textures/Purple.png", pos=(-43, 0, 11), q=yrot(-40),
           scale=0.22, prefix="Cristal2_", anchor=True)
    return ("#b58aff", 7)


# ---------------------------------------------------------------------------------------------------------------------
# Details (2026-12-09 : « c'est vraiment beaucoup mieux ! ameliore-les tous, plus de details et d'elements ») : objets du
# jeu poses sur les plateaux, sous les tables, au sol devant, et pieces tirees d'autres etablis du jeu (scie, marteaux...).
MI = "Blocks/Miscellaneous/"
WB = "Blocks/Benches/"


def piece(a, bench_name, node, pos, q=K.ID_Q, scale=1.0, prefix=None):
    """Une piece (noeud et ses enfants) d'un etabli du jeu, posee ailleurs (bas de la boite englobante en pos)."""
    return a.add_model(K.model(WB + bench_name + ".blockymodel"), K.texture(K.tex_for(WB + bench_name + ".blockymodel")),
                       keep=(node,), pos=pos, q=q, scale=scale, prefix=prefix or ("%s_%s_" % (bench_name, node)), anchor=True)


def put(a, path, pos, scale, q=K.ID_Q, tex=None, name=None):
    return a.prop(path, tex=tex, pos=pos, q=q, scale=scale, prefix=(name or path.rsplit("/", 1)[1]) + "_%d_" % a.ids, anchor=True)


def upright_log(a, name, pos, h, d=11):
    side, top = K.block_faces(BT + "Wood_Trunk_Oak_Side.png"), K.block_faces(BT + "Wood_Trunk_Oak_Top.png")
    return add(a, a.box(name, (pos[0], pos[1] + h / 2.0, pos[2]), (d, h, d),
                        lambda f, w, hh: top(f, w, hh) if f in ("top", "bottom") else side("front", w, hh), density=1))


def x_scierie(a):
    piece(a, "Workbench2", "Saw", (-20, 0, 12), q=qmul(yrot(-20), q_axis(X, -18)), scale=0.8, prefix="Scie_")
    piece(a, "Carpenter", "Sawdust", (0, 0, 9), scale=1.2, prefix="Sciure_")
    upright_log(a, "Billot2", (40, 0, -9), 12)
    put(a, "Items/Consumables/Food/Food_Bag", (40, 12, -9), 0.4, q=yrot(25))
    put(a, "Items/Tools/Bark_Scraper", (30, 8, 5), 0.35, q=qmul(yrot(60), q_axis(Z, 90)))


def x_fonderie(a):
    put(a, DS + "Village/Bucket", (-13, 0, 12), 0.42, q=yrot(-20))
    put(a, "Items/Tools/Shovel/Iron", (-15, 0, -8), 0.3, q=qmul(yrot(90), q_axis(X, -14)))
    put(a, "Blocks/Farming/Stick_Pile", (40, 19.5, 9), 0.42, q=yrot(30))
    put(a, "Resources/Materials/Ingot", (-5, 19.5, 10), 0.55, q=yrot(70), tex="Resources/Materials/Ingot_Textures/Bronze.png")


def x_forge(a):
    put(a, "Items/Tools/Hammer/Iron", (6, 32, -9), 0.3, q=qmul(yrot(-75), q_axis(Z, 90)))
    for i, m in enumerate(("Iron", "Iron", "Silver")):
        put(a, "Resources/Materials/Ingot", (38 + 4.5 * i, 32.3, -9), 0.55, q=yrot(4 * i), tex="Resources/Materials/Ingot_Textures/%s.png" % m)
    put(a, "Blocks/Miscellaneous/Bucket_Full", (-20, 0, 12), 0.6, q=yrot(20), tex=MI + "Bucket_Texture_Water.png")
    put(a, MI + "Hook", (-43, 0, -11), 0.5, q=yrot(30))


def x_ferronnerie(a):
    put(a, MI + "Hook", (-28, 21.1, -9), 0.42, q=yrot(-30))
    put(a, "Resources/Materials/Metal_Iron_Scrap", (-42, 0, 10), 0.3, q=yrot(20))
    put(a, "Items/Tools/Hammer/Crude", (-14, 0, 12), 0.3, q=qmul(yrot(40), q_axis(Z, 90)))


def x_cuisine(a):
    put(a, "Resources/Ingredients/Pumpkin", (-41, 0, 11), 0.3, q=yrot(20))
    put(a, "Resources/Ingredients/Cabbage", (-17, 0, 12), 0.28, q=yrot(-10))
    put(a, "Resources/Ingredients/Carrot", (-33, 31.3, 6), 0.3, q=yrot(60))
    put(a, "Items/Consumables/Food/Pie", (41, 32.1, 8), 0.3, q=yrot(15))
    put(a, "Items/Consumables/Food/Beef", (6, 33.7, -6), 0.3, q=yrot(-20))
    put(a, MI + "Mug", (-24, 0, -12), 0.55, q=yrot(10))


def x_tannerie(a):
    put(a, "Items/Tools/Bark_Scraper", (37, 32, -6), 0.36, q=qmul(yrot(40), q_axis(Z, 90)))
    put(a, "Resources/Materials/Hide", (4, 0, 11), 0.5, q=yrot(10), tex="Resources/Materials/Hide_Textures/Medium.png")
    put(a, DS + "Village/Bucket", (-18, 0, 11), 0.42, q=yrot(-15))
    put(a, "Resources/Materials/Strap_Leather", (-40, 0, -11), 0.4, q=yrot(70))
    put(a, "Resources/Materials/Leather", (44, 0, 10), 0.36, q=yrot(-40), tex="Resources/Materials/Leather_Textures/Heavy.png")


def x_sellerie(a):
    put(a, "Resources/Materials/Stud_Iron", (20, 32, 8), 0.4, q=yrot(30))
    put(a, "Resources/Materials/Sinue", (40, 32, -7), 0.3, q=yrot(10))
    put(a, "Resources/Materials/Leather", (14, 16.5, 0), 0.4, q=yrot(10), tex="Resources/Materials/Leather_Textures/Medium.png")
    put(a, "Resources/Materials/Strap_Leather", (-32, 21, 10), 0.36, q=yrot(90))
    put(a, DS + "Village/Bucket", (-44, 0, 11), 0.36, q=yrot(25))


def x_tissage(a):
    for i, (c, y) in enumerate((("White", 0), ("Red", 4.4), ("Green", 8.8))):
        put(a, "Resources/Materials/Cotton_Bolt", (18, y, 0), 0.42, q=yrot(88 + 4 * i), tex="Resources/Materials/Cotton_Bolt_Textures/%s.png" % c)
    put(a, "Resources/Materials/Sinue", (-12, 32, 11), 0.3, q=yrot(-20))
    put(a, "Resources/Materials/Silk_Ball", (-4, 32, 11), 0.28, q=yrot(30), tex="Resources/Materials/Ingredient_Spider_Silk.png")
    put(a, "Resources/Plants/Plant_Fibers", (-43, 0, 12), 0.4, q=yrot(60))


def x_charpente(a):
    piece(a, "Workbench", "Hammer-Handle", (-27, 18.5, 2), q=yrot(30), scale=1.0, prefix="Marteau_")
    put(a, "Blocks/Farming/Stick_Pile", (22, 9, -7), 0.4, q=yrot(10))
    put(a, "Items/Tools/Hatchet/Iron", (45, 0, 12), 0.32, q=qmul(yrot(-110), q_axis(X, -12)))
    put(a, MI + "Note_Pages", (6, 32, 8), 0.55, q=yrot(20))


def x_maconnerie(a):
    put(a, "Blocks/Miscellaneous/Bucket_Full", (-12, 0, 12), 0.58, q=yrot(15), tex=MI + "Bucket_Texture_Milk.png")
    put(a, "Items/Tools/Hammer/Crude", (-38, 28, -7), 0.28, q=qmul(yrot(20), q_axis(Z, 90)))
    put(a, "Items/Tools/Brush/Brush", (-26, 28, 7), 0.3, q=qmul(yrot(-30), q_axis(Z, 90)))
    for i, (x, z, sz) in enumerate(((4, 12, 5), (9, 10, 4), (6, 7, 3), (40, 12, 4))):
        add(a, tex_box(a, "Gravat_%d" % i, (x, sz / 2.0, z), (sz, sz, sz), "Rock_Stone_Brick_Smooth.png", q=yrot(17 * i),
                       tone=(150, 150, 156, 0.75)))


def x_ebenisterie(a):
    for i in range(3):
        add(a, tex_box(a, "Tasseau_%d" % i, (14 + 0.5 * i, 17.5 + 2 * i, 0), (26, 2, 4), "Wood_Hardwood_Planks_Side.png", q=yrot(3 * i - 3)))
    put(a, DS + "Human_Ruins/Pot_Small", (-21, 0, 11), 0.4, q=yrot(15))
    put(a, "Items/Tools/Brush/Brush", (-21, 8.8, 11), 0.26, q=q_axis(X, 15))
    put(a, "Resources/Materials/Sinue", (44, 0, 12), 0.3)


def x_alchimie(a):
    put(a, MI + "Note_Pages", (8, 32, 8), 0.55, q=yrot(-15))
    put(a, MI + "Inkwell", (36, 32, 10), 0.4, q=yrot(20))
    put(a, MI + "NumericalStatePrototype_Candle3", (-32.5, 32, -9), 0.3, q=yrot(10))
    put(a, "Resources/Ores/Gem", (-2, 32, 10), 0.22, q=yrot(30))
    put(a, "Resources/Materials/Bone_Fragment", (-44, 0, 13), 0.4, q=yrot(-30))


def x_jardin(a):
    put(a, "Resources/Ingredients/Pumpkin", (-22, 0, 11), 0.3, q=yrot(-25))
    put(a, "Resources/Plants/Berry", (-39, 27.2, 8), 0.4)
    put(a, DS + "Feran/Planter", (-44, 0, -12), 0.3, q=yrot(10))
    put(a, "Resources/Ingredients/Carrot", (-30, 0, 13), 0.26, q=yrot(80))


def x_pecherie(a):
    put(a, MI + "Plate", (38, 32, 6), 0.32)
    put(a, "Resources/Materials/Sinue", (44, 32, -5), 0.28, q=yrot(30))
    put(a, MI + "Hook", (-10, 32, -6), 0.36, q=yrot(-40))
    put(a, DS + "Village/Barrel", (-43, 0, 9), 0.42, q=yrot(20), tex=DS + "Village/Barrel_Crude.png")


def x_arcanes(a):
    put(a, DS + "Temple_Dark/Candle", (-45, 0, -12), 0.7, q=yrot(20))
    put(a, "Items/Consumables/Scrolls/Scroll", (-22, 0, 12), 0.32, q=qmul(yrot(30), q_axis(X, -70)))
    put(a, "Resources/Ores/Gem", (-26, 0, 6), 0.22, q=yrot(-20), tex="Resources/Ores/Gem_Textures/Amethyst.png" if K.exists("Resources/Ores/Gem_Textures/Amethyst.png") else None)
    put(a, DS + "Royal_Magic/Potion_Glow", (44, 0, 11), 0.4, q=yrot(10))


EXTRAS = {"Scierie": x_scierie, "Fonderie": x_fonderie, "Forge": x_forge, "Ferronnerie": x_ferronnerie, "Cuisine": x_cuisine,
          "Tannerie": x_tannerie, "Sellerie": x_sellerie, "Tissage": x_tissage, "Charpente": x_charpente,
          "Maconnerie": x_maconnerie, "Ebenisterie": x_ebenisterie, "Alchimie": x_alchimie, "Jardin": x_jardin,
          "Pecherie": x_pecherie, "Arcanes": x_arcanes}


BUILDERS = {"Scierie": scierie, "Fonderie": fonderie, "Forge": forge, "Cuisine": cuisine, "Tannerie": tannerie,
            "Sellerie": sellerie, "Tissage": tissage, "Charpente": charpente, "Maconnerie": maconnerie,
            "Ferronnerie": ferronnerie, "Ebenisterie": ebenisterie, "Alchimie": alchimie, "Jardin": jardin,
            "Pecherie": pecherie, "Arcanes": arcanes}
# Lumiere de chaque etabli (couleur, rayon) ; None = aucune
LIGHTS = {"Fonderie": ("#ff8a3a", 9), "Forge": ("#ff8a3a", 6), "Ferronnerie": ("#ff8a3a", 6), "Cuisine": ("#ffb060", 6),
          "Alchimie": ("#9cff8a", 6), "Arcanes": ("#b58aff", 7)}


def build(name):
    a = K.Assembly(512)
    BUILDERS[name](a)
    if name in EXTRAS:
        EXTRAS[name](a)
    return a


def main():
    res = sys.argv[1]
    preview = sys.argv[2] if len(sys.argv) > 2 and not sys.argv[2][0].isupper() else None
    names = [n for n in sys.argv[2:] if n in BUILDERS] or list(BUILDERS)
    for n in names:
        K.write_bench(build(n), n, res, preview=preview)


if __name__ == "__main__":
    main()
