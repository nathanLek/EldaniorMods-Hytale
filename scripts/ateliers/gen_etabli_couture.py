"""Etabli de couture v3 (test du 2026-12-09) : construit sur l'etabli d'armure du jeu, avec des objets du jeu.

Demande de l'utilisateur : « analyse bien le Bench_Armor, comment il est construit », « pour le test occupe-toi du bench de
couture, base-toi sur l'armor en l'ameliorant », « n'hesite pas a utiliser des elements, objets, items du jeu vanilla ».

  - Etabli d'armure du jeu (Blocks/Benches/Armor) : plateau, pieds en X, traverse, mannequin a poteau, gardes tels quels ;
    retires : gantelets, marteau, vis, etau, bouclier, armure et casque.
  - Sur le mannequin : la tunique de lin du jeu (Items/Armors/Linen/Chest), une robe a jupe, sa capuche (Linen/Head), et un
    metre ruban.
  - Sur le plateau : rouleaux d'etoffe du jeu (Wool_Bolt rouge, Cotton_Bolt bleu) dont le pan tombe devant, chute de soie,
    ciseaux du jeu (Tool_Shears_Basic), pelotes de fil (Silk_Ball), bobines et pelote a epingles peintes ici (2 px par unite).
  - Contre le pied : un rouleau d'etoffe verte appuye, a la place du bouclier.
  - Hitbox : celle de l'etabli d'armure du jeu (meme silhouette).

Ecrit : Common/Blocks/Eldanior/Etablis/Couture.blockymodel (+ _Texture.png), Server/Item/Block/Hitboxes/Bench/
Eldanior_Etabli_Couture.json, icone. L'objet (Eldanior_Etabli_Couture.json) reste ecrit par gen_etablis.py.

Usage : python3 scripts/ateliers/gen_etabli_couture.py <src/main/resources> [dossier_apercu]
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import blocky_kit as K  # noqa: E402
from blocky_kit import q_axis, qmul, yrot  # noqa: E402

RES = sys.argv[1]
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
NAME = "Couture"
MODEL_DIR = "Blocks/Eldanior/Etablis"


def hsh(x, y, s=0):
    n = (x * 374761393 + y * 668265263 + s * 2147483647) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 1023) / 1023.0


def clamp(v):
    return max(0, min(255, int(round(v))))


def cloth(c, grain=0.08, seed=1, edge=0.82):
    """Etoffe ou bois peint : grain leger, bord assombri (comme les textures du jeu, sans ombre de face)."""
    def faces(face, w, h):
        img = []
        for j in range(h):
            row = []
            for i in range(w):
                k = 1 + grain * (hsh(i, j, seed + len(face)) - 0.5) * 2
                if min(i, j, w - 1 - i, h - 1 - j) == 0 and min(w, h) > 2:
                    k *= edge
                row.append([clamp(c[0] * k), clamp(c[1] * k), clamp(c[2] * k), 255])
            img.append(row)
        return img
    return faces


def thread(c, wood=(150, 104, 62)):
    """Bobine : fil enroule (rayures fines) sur les cotes, bois aux extremites (dessus et dessous)."""
    def faces(face, w, h):
        if face in ("top", "bottom"):
            img = cloth(wood, 0.1, 3)(face, w, h)
            m = w // 2
            for j in range(max(0, m - 1), min(h, m + 1)):
                for i in range(max(0, m - 1), min(w, m + 1)):
                    img[j][i][:3] = [60, 40, 24]
            return img
        img = []
        for j in range(h):
            k = 1.08 if j % 2 else 0.9
            row = []
            for i in range(w):
                kk = k * (1 + 0.06 * (hsh(i, j, 9) - 0.5))
                row.append([clamp(c[0] * kk), clamp(c[1] * kk), clamp(c[2] * kk), 255])
            img.append(row)
        return img
    return faces


def tape(c=(232, 200, 80)):
    """Metre ruban : graduations noires."""
    def faces(face, w, h):
        img = cloth(c, 0.04, 5, 1.0)(face, w, h)
        if face in ("front", "back", "top", "bottom"):
            long_i = w >= h
            for t in range(0, max(w, h), 2):
                if long_i:
                    if t < w:
                        img[0][t][:3] = [40, 34, 20]
                else:
                    if t < h:
                        img[t][0][:3] = [40, 34, 20]
        return img
    return faces


WOOD_DARK = (96, 62, 38)


def spool(a, name, pos, c, q=K.ID_Q):
    """Bobine debout : flasques de bois et fil (2 px par unite)."""
    x, y, z = pos
    return a.group(name, (x, y, z), [
        a.box(name + "_Bas", (0, 0.4, 0), (4, 0.8, 4), cloth(WOOD_DARK, 0.1, 4)),
        a.box(name + "_Fil", (0, 2.9, 0), (3.2, 4.2, 3.2), thread(c)),
        a.box(name + "_Haut", (0, 5.4, 0), (4, 0.8, 4), cloth(WOOD_DARK, 0.1, 4)),
    ], q)


def build():
    a = K.Assembly(256)
    drop = ("Gauntlet_R", "Gauntlet_L", "Handle", "Screw", "Screw2", "Shield", "Armor", "Helmet", "blok")
    bench = a.add_model(K.model("Blocks/Benches/Armor.blockymodel"), K.texture("Blocks/Benches/Armor_Texture.png"),
                        drop=drop, prefix="")
    # Repere de la barre d'epaules du mannequin (Dummy2) : la tunique s'y accroche comme l'armure du jeu.
    shoulders = K.frame_of(bench, "Dummy2")
    c, q = shoulders
    tunic_pos = K.local_to_world(shoulders, (0, -8.4, 0.6))
    a.add_model(K.model("Items/Armors/Linen/Chest.blockymodel"), K.texture("Items/Armors/Linen/Chest_Texture.png"),
                pos=tunic_pos, q=q, scale=0.42, prefix="Tunique_")
    # Metre ruban pose sur les epaules : deux pans qui tombent devant
    for i, sx in enumerate((-6.5, 6.5)):
        p = K.local_to_world(shoulders, (sx, -3.5, 5.4))
        a.roots.append(a.box("Metre_%d" % i, p, (1.2, 9, 0.3), tape(), q=qmul(q, q_axis((0, 0, 1), 4 if sx < 0 else -4))))
    a.roots.append(a.box("Metre_Nuque", K.local_to_world(shoulders, (0, 1.2, 0.6)), (14, 0.3, 1.2), tape(), q=q))

    # Tete en bois du mannequin du jeu (yeux en boutons) sur le haut du poteau, tournee comme lui
    dummy = K.frame_of(bench, "Dummy")
    top = K.local_to_world(dummy, (0, 15 + 16.2, 0))
    hs = 0.3
    head_pos = (top[0], top[1] - (7.5 + 20 - 14) * hs - 1.5, top[2])
    a.add_model(K.model("NPC/MISC/Mannequin/Models/Model.blockymodel"), K.texture("NPC/MISC/Mannequin/Models/Model_Default.png"),
                keep=("Head",), pos=head_pos, q=dummy[1], scale=hs, prefix="Tete_")
    # Capuche de lin du jeu (Items/Armors/Linen/Head, assortie a la tunique) : le dessus de son capuchon arrive juste
    # au-dessus de la tete en bois (repere de la tete : +18,5 unites), ouverture sur le visage, echarpe autour du cou.
    d = K.qrot(dummy[1], (0, 18.5 * hs, 0))
    a.add_model(K.model("Items/Armors/Linen/Head.blockymodel"), K.texture("Items/Armors/Linen/Head_Texture.png"),
                pos=tuple(head_pos[i] + d[i] for i in range(3)), q=dummy[1], scale=hs, prefix="Capuche_")

    # Rouleaux d'etoffe du jeu : pan qui tombe devant le plateau
    a.add_model(K.model("Resources/Materials/Wool_Bolt.blockymodel"), K.texture("Resources/Materials/Wool_Bolt_Textures/Red.png"),
                pos=(-38, 31.6, 9.5), q=yrot(4), scale=0.5, prefix="Rouleau_Rouge_")
    a.add_model(K.model("Resources/Materials/Cotton_Bolt.blockymodel"), K.texture("Resources/Materials/Cotton_Bolt_Textures/Blue.png"),
                pos=(-37, 36.2, 7.5), q=yrot(-7), scale=0.5, prefix="Rouleau_Bleu_")
    # Sous le plateau, sur le sol : pile de rouleaux (vert, blanc)
    a.add_model(K.model("Resources/Materials/Cotton_Bolt.blockymodel"), K.texture("Resources/Materials/Cotton_Bolt_Textures/Green.png"),
                pos=(-20, 0, 2), q=yrot(84), scale=0.5, prefix="Rouleau_Vert_", anchor=True)
    a.add_model(K.model("Resources/Materials/Cotton_Bolt.blockymodel"), K.texture("Resources/Materials/Cotton_Bolt_Textures/White.png"),
                pos=(-19, 4.2, 1), q=yrot(97), scale=0.5, prefix="Rouleau_Blanc_", anchor=True)
    # Chute de soie a plat sur le plateau (pans retombants du modele du jeu), ciseaux du jeu poses dessus
    a.add_model(K.model("Resources/Materials/Fabric_Scrap.blockymodel"), K.texture("Resources/Materials/Fabric_Scrap_Textures/Silk.png"),
                pos=(-21, 32.1, 3), q=qmul(yrot(12), q_axis((1, 0, 0), -30)), scale=0.75, prefix="Chute_", anchor=True)
    a.add_model(K.model("Items/Tools/Shears/Basic.blockymodel"), K.texture("Items/Tools/Shears/Basic_Texture.png"),
                pos=(-17, 32.4, 4), q=qmul(yrot(-30), q_axis((0, 0, 1), 90)), scale=0.32, prefix="Ciseaux_", anchor=True)
    # Pelotes de fil (soie du jeu)
    a.add_model(K.model("Resources/Materials/Silk_Ball.blockymodel"), K.texture("Resources/Materials/Ingredient_Spider_Silk.png"),
                pos=(-27, 32, -8), q=yrot(30), scale=0.32, prefix="Pelote_", anchor=True)
    # Bobines et pelote a epingles (peintes ici)
    for i, (x, z, col) in enumerate(((-9, -9, (200, 60, 60)), (-4.5, -10, (230, 196, 80)), (-6.5, -5.5, (80, 140, 200)),
                                      (-11, -4.5, (236, 226, 200)))):
        a.roots.append(spool(a, "Bobine_%d" % i, (x, 32, z), col, yrot(17 * i)))
    a.roots.append(a.group("Pelote_Epingles", (-30, 32, 1), [
        a.box("Coussin", (0, 1.5, 0), (5, 3, 5), cloth((176, 52, 60), 0.1, 7)),
        a.box("Coussin_Pans", (0, 1.49, 0), (5, 2.98, 5), cloth((176, 52, 60), 0.1, 7), q=yrot(45)),
        a.box("Epingle_A", (-0.8, 3.6, 0.6), (0.4, 1.6, 0.4), cloth((200, 200, 206), 0.05, 2)),
        a.box("Epingle_A_Tete", (-0.8, 4.5, 0.6), (0.8, 0.8, 0.8), cloth((240, 220, 90), 0.05, 2)),
        a.box("Epingle_B", (0.9, 3.5, -0.5), (0.4, 1.6, 0.4), cloth((200, 200, 206), 0.05, 2)),
        a.box("Epingle_B_Tete", (0.9, 4.4, -0.5), (0.8, 0.8, 0.8), cloth((80, 140, 220), 0.05, 2)),
    ]))
    # 3 blocs de large (x de -48 a 48, case de base au milieu) : la table du jeu glisse d'un bloc vers +X ...
    # Details (2026-12-09, « plus de details et d'elements ») : bobine de fil rouge du jeu (Sinue) et patrons sur la table
    a.prop("Resources/Materials/Sinue", pos=(-16, 32, -11), q=yrot(15), scale=0.3, prefix="Fil_", anchor=True)
    a.prop("Blocks/Miscellaneous/Note_Pages", pos=(-8, 32, 9), q=yrot(-25), scale=0.5, prefix="Patrons_", anchor=True)
    a.roots = [a.group("Table", (TABLE_DX, 0, 0), a.roots)]
    # ... et le bloc de gauche recoit un casier a etoffes : deux etageres du jeu (Village/Shelf_Box) empilees, ouvertes
    # devant, adossees au fond ; dans chaque case, deux piles de coupons plies (rouleaux du jeu a plat).
    shelf = K.model("Blocks/Decorative_Sets/Village/Shelf_Box.blockymodel")
    shelf_tex = K.texture("Blocks/Decorative_Sets/Village/Shelf_Book_default.png")
    for lvl in range(2):
        a.add_model(shelf, shelf_tex, pos=(-32, 32 * lvl, 0), prefix="Casier_%d_" % lvl)
    palette = (("Cotton", "Red"), ("Wool", "Blue"), ("Cotton", "White"), ("Wool", "Green"), ("Cotton", "Orange"),
               ("Wool", "Black"), ("Cotton", "Blue"), ("Wool", "Red"), ("Cotton", "Green"), ("Wool", "White"),
               ("Cotton", "Black"), ("Wool", "Orange"), ("Cotton", "Silk_Texture"), ("Cotton", "Linen_Texture"))
    k = 0
    for lvl, counts in enumerate(((4, 3), (3, 4))):
        for col, (x, n) in enumerate(zip((-39, -25), counts)):
            y = 32 * lvl + (4 if lvl == 0 else 2)
            for j in range(n):
                kind, colour = palette[k % len(palette)]
                k += 1
                tex = "Resources/Materials/%s_Bolt_Textures/%s.png" % (kind, colour)
                if not K.exists(tex):
                    tex = "Resources/Materials/%s_Bolt_Textures/White.png" % kind
                h = 2.75 if kind == "Cotton" else 5.4
                a.add_model(K.model("Resources/Materials/%s_Bolt.blockymodel" % kind), K.texture(tex),
                            pos=(x + 0.6 * ((j * 7 + col) % 3 - 1), y, -8.6), q=yrot(180 + (j * 5 + col * 3) % 9 - 4),
                            scale=0.32, prefix="Coupon_%d_" % k, anchor=True)
                y += h * (0.32 / 0.32) + 0.05
    # Lanterne du jeu sur le casier
    a.add_model(K.model("Blocks/Decorative_Sets/Village/Lantern.blockymodel"), K.texture("Blocks/Decorative_Sets/Village/Lantern_Texture.png"),
                pos=(-38, 64, -8), q=yrot(10), scale=0.42, prefix="Lanterne_", anchor=True)
    # Sur le casier, a cote de la lanterne : deux coupons plies
    a.add_model(K.model("Resources/Materials/Wool_Bolt.blockymodel"), K.texture("Resources/Materials/Wool_Bolt_Textures/Orange.png"),
                pos=(-25, 64, -8.5), q=yrot(186), scale=0.32, prefix="Coupon_Haut_A_", anchor=True)
    a.add_model(K.model("Resources/Materials/Cotton_Bolt.blockymodel"), K.texture("Resources/Materials/Cotton_Bolt_Textures/Silk.png"),
                pos=(-25.5, 69.5, -8.2), q=yrot(171), scale=0.32, prefix="Coupon_Haut_B_", anchor=True)
    # Au sol : chute de laine devant le casier, pelote et panier de coupons pres du pied de table
    a.prop("Resources/Materials/Fabric_Scrap", tex="Resources/Materials/Fabric_Scrap_Textures/Silk.png", pos=(-30, 0, 11),
           q=qmul(yrot(-20), q_axis((1, 0, 0), -60)), scale=0.6, prefix="Chute_Sol_", anchor=True)
    a.prop("Resources/Materials/Silk_Ball", tex="Resources/Materials/Ingredient_Spider_Silk.png", pos=(-20, 0, 12), q=yrot(50),
           scale=0.3, prefix="Pelote_Sol_", anchor=True)
    a.prop("Blocks/Decorative_Sets/Village/Bucket", pos=(44, 0, 10), q=yrot(-20), scale=0.38, prefix="Seau_", anchor=True)
    a.prop("Resources/Materials/Wool_Bolt", tex="Resources/Materials/Wool_Bolt_Textures/Green.png", pos=(44, 11.5, 10), q=yrot(60),
           scale=0.22, prefix="Coupon_Seau_", anchor=True)
    return a


TABLE_DX = 32
# Hitbox : etabli d'armure du jeu (Bench_Armor) decale d'un bloc vers +X, casier a gauche (2 blocs + lanterne).
HITBOX = {"Boxes": [
    {"Min": {"X": 0, "Y": 0, "Z": 0}, "Max": {"X": 2, "Y": 1, "Z": 1}},
    {"Min": {"X": 1.25, "Y": 1, "Z": 0.1}, "Max": {"X": 1.9, "Y": 2.3, "Z": 0.8}},
    {"Min": {"X": 0.15, "Y": 1, "Z": 0.15}, "Max": {"X": 1.25, "Y": 1.25, "Z": 0.95}},
    {"Min": {"X": -1, "Y": 0, "Z": 0}, "Max": {"X": 0, "Y": 2, "Z": 0.5}},
    {"Min": {"X": -0.75, "Y": 2, "Z": 0.1}, "Max": {"X": -0.35, "Y": 2.45, "Z": 0.4}},
]}


def main():
    a = build()
    root, W, H, tex = a.finalize()
    root, nodes = K.flatten(root)                          # 256 noeuds au plus pour le client (K.MAX_NODES)
    if nodes > K.MAX_NODES:
        raise SystemExit("%s : %d noeuds, le client n'en affiche que %d" % (NAME, nodes, K.MAX_NODES))
    model_dir = os.path.join(RES, "Common", *MODEL_DIR.split("/"))
    os.makedirs(model_dir, exist_ok=True)
    K.png.write(os.path.join(model_dir, NAME + "_Texture.png"), W, H, tex)
    with open(os.path.join(model_dir, NAME + ".blockymodel"), "w", encoding="utf-8") as f:
        json.dump({"nodes": [root], "lod": "auto"}, f, indent=2, ensure_ascii=False)
    hb = os.path.join(RES, "Server", "Item", "Block", "Hitboxes", "Bench", "Eldanior_Etabli_%s.json" % NAME)
    with open(hb, "w", encoding="utf-8") as f:
        json.dump(HITBOX, f, indent=2)
        f.write("\n")
    icon = os.path.join(RES, "Common", "Icons", "ItemsGenerated", "Eldanior_Etabli_%s.png" % NAME)
    K.png.write(icon, 64, 64, K.downscale(K.render_node(root, tex, 256, 35, 22), 4))
    print("%s : texture %dx%d, %d noeuds" % (NAME, W, H, nodes))
    if PREVIEW:
        os.makedirs(PREVIEW, exist_ok=True)
        frames = [K.render_node(root, tex, 600, yaw, pitch, extent=132)
                  for yaw, pitch in ((25, 16), (-25, 16), (155, 14), (0, 4))]
        K.sheet(os.path.join(PREVIEW, "couture_v3.png"), frames, 600)


if __name__ == "__main__":
    main()
