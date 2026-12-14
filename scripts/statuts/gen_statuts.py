"""Générateur des effets de statut (2026-11-29) : lit conception.py et écrit l'enum Java, les effets, les icônes et la doc.

Usage : python3 scripts/statuts/gen_statuts.py [--apercu <dossier>]
  --apercu : planche des icônes (128 et 64 px) pour les vérifier avant de livrer.
"""
import json, math, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(ROOT, "scripts", "runes"))
sys.path.insert(0, os.path.join(ROOT, "scripts", "rune_aura_icons"))
import conception as C  # noqa: E402
import png  # noqa: E402
from rune_icons import (circle, ring, seg, poly, arc, smin, _flame, _flake, _bolt, draw_emblem, blend, add, mix)  # noqa: E402

RES = os.path.join(ROOT, "src", "main", "resources")
JAVA = os.path.join(ROOT, "src", "main", "java", "com", "eldanior", "system", "statuts", "StatutType.java")
DOC = os.path.join(ROOT, "docs", "statuts.md")
ICON_DIR = "UI/StatusEffects/Eldanior/"


def camel(ident):
    return "".join(p.capitalize() for p in ident.split("_"))


def effect_id(s):
    return "Eld_Statut_" + camel(s.id)


# ============================================================================================ emblèmes (SDF, [-1,1], v vers le bas)

def sub(a, b): return max(a, -b)


def _drop(u, v, cx, cy, sc):
    x, y = (u - cx) / sc, (v - cy) / sc
    return smin(circle(x, y, 0, 0.25, 0.45), poly(x, y, [(-0.36, 0.0), (0.36, 0.0), (0.0, -0.75)]), 0.08) * sc


def _skull(u, v):
    head = smin(circle(u, v, 0, -0.15, 0.55), poly(u, v, [(-0.32, 0.2), (0.32, 0.2), (0.26, 0.62), (-0.26, 0.62)]), 0.1)
    for ex in (-0.22, 0.22):
        head = sub(head, circle(u, v, ex, -0.1, 0.15))
    head = sub(head, poly(u, v, [(-0.06, 0.18), (0.06, 0.18), (0.0, 0.06)]))
    for tx in (-0.14, 0.0, 0.14):
        head = sub(head, seg(u, v, tx, 0.44, tx, 0.64, 0.025))
    return head


def _shield(u, v):
    return poly(u, v, [(-0.6, -0.65), (0.6, -0.65), (0.6, -0.05), (0.0, 0.75), (-0.6, -0.05)])


def _crack(u, v, pts, w=0.05):
    return min(seg(u, v, *pts[i], *pts[i + 1], w) for i in range(len(pts) - 1))


def _sword(u, v, ax, ay, bx, by):
    blade = seg(u, v, ax, ay, bx, by, 0.07)
    dx, dy = bx - ax, by - ay
    L = math.hypot(dx, dy)
    nx, ny = -dy / L, dx / L
    gx, gy = ax + dx * 0.78, ay + dy * 0.78
    guard = seg(u, v, gx - nx * 0.25, gy - ny * 0.25, gx + nx * 0.25, gy + ny * 0.25, 0.06)
    return min(blade, guard)


def _eye(u, v, open_=True):
    lens = max(circle(u, v, 0, 0.45, 0.75), circle(u, v, 0, -0.45, 0.75))
    if not open_:
        return arc(u, v, 0, -0.3, 0.7, 0.06, 0.5, math.pi - 0.5)
    return min(sub(lens, circle(u, v, 0, 0, 0.34)), circle(u, v, 0, 0, 0.18))


def e_faiblesse(u, v):          # flèche brisée vers le bas, trois barres
    arrow = min(seg(u, v, 0, -0.75, 0, 0.2, 0.2), poly(u, v, [(-0.6, 0.05), (0.6, 0.05), (0, 0.8)]))
    return sub(arrow, seg(u, v, -0.6, -0.2, 0.6, -0.38, 0.06))


def e_fragilite(u, v):          # bouclier fendu
    return sub(_shield(u, v), _crack(u, v, [(0.05, -0.7), (-0.12, -0.25), (0.1, 0.05), (-0.05, 0.4), (0.06, 0.8)], 0.055))


def e_sang_maudit(u, v):        # goutte marquée d'un crâne évidé
    d = _drop(u, v, 0, 0.0, 1.25)
    d = sub(d, circle(u, v, -0.14, 0.32, 0.1))
    d = sub(d, circle(u, v, 0.14, 0.32, 0.1))
    return sub(d, seg(u, v, -0.1, 0.55, 0.1, 0.55, 0.035))


def e_mana_fele(u, v):          # cristal fendu
    gem = poly(u, v, [(0, -0.8), (0.5, -0.15), (0, 0.8), (-0.5, -0.15)])
    return sub(gem, _crack(u, v, [(-0.05, -0.8), (0.12, -0.3), (-0.08, 0.1), (0.1, 0.5), (0.0, 0.85)], 0.05))


def e_silence(u, v):            # bouche barrée
    mouth = max(circle(u, v, 0, -0.3, 0.6), circle(u, v, 0, 0.3, 0.6))
    mouth = sub(mouth, seg(u, v, -0.45, 0, 0.45, 0, 0.05))
    bar = seg(u, v, -0.7, -0.7, 0.7, 0.7, 0.07)
    return min(sub(mouth, seg(u, v, -0.7, -0.7, 0.7, 0.7, 0.15)), bar)


def e_oubli(u, v):              # sablier qui se vide en fumée
    glass = min(poly(u, v, [(-0.45, -0.7), (0.45, -0.7), (0.06, 0), (-0.06, 0)]),
                poly(u, v, [(-0.06, 0), (0.06, 0), (0.45, 0.7), (-0.45, 0.7)]))
    glass = min(glass, seg(u, v, -0.55, -0.75, 0.55, -0.75, 0.06), seg(u, v, -0.55, 0.75, 0.55, 0.75, 0.06))
    return sub(glass, poly(u, v, [(-0.3, 0.55), (0.3, 0.55), (0.0, 0.2)]))


def e_malchance(u, v):          # fer à cheval renversé
    shoe = arc(u, v, 0, 0.15, 0.55, 0.14, -math.pi, 0.0)
    return min(shoe, seg(u, v, -0.55, 0.15, -0.55, 0.65, 0.14), seg(u, v, 0.55, 0.15, 0.55, 0.65, 0.14))


def e_fardeau(u, v):            # poids de fonte
    body = poly(u, v, [(-0.4, -0.2), (0.4, -0.2), (0.65, 0.7), (-0.65, 0.7)])
    return min(body, ring(u, v, 0, -0.45, 0.25, 0.08))


def e_sceau_mort(u, v):         # crâne dans un sceau
    return min(_skull(u * 1.25, v * 1.25) / 1.25, ring(u, v, 0, 0, 0.9, 0.06))


def e_peste(u, v):              # trois foyers et un cœur
    d = circle(u, v, 0, 0, 0.18)
    for k in range(3):
        a = -math.pi / 2 + k * 2 * math.pi / 3
        cx, cy = 0.48 * math.cos(a), 0.48 * math.sin(a)
        d = min(d, sub(circle(u, v, cx, cy, 0.32), circle(u, v, cx * 1.3, cy * 1.3, 0.2)))
    return d


def e_pillard(u, v):            # sac renversé qui perd ses pièces
    sack = smin(circle(u, v, 0, 0.15, 0.5), poly(u, v, [(-0.18, -0.35), (0.18, -0.35), (0.3, 0.0), (-0.3, 0.0)]), 0.1)
    sack = min(sack, seg(u, v, -0.25, -0.38, 0.25, -0.38, 0.06))
    return min(sack, circle(u, v, 0.62, 0.62, 0.14), circle(u, v, -0.6, 0.7, 0.11))


def e_affaibli(u, v):           # épée brisée
    a = _sword(u, v, 0.55, 0.65, -0.05, 0.05)
    b = seg(u, v, -0.18, -0.08, -0.6, -0.6, 0.07)
    return min(a, b)


def e_ralenti(u, v):            # spirale d'escargot
    d = 9.0
    for k in range(3):
        r = 0.2 + 0.22 * k
        d = min(d, arc(u, v, 0, 0, r, 0.06, -math.pi + k * 0.4, math.pi - 0.4))
    return d


def e_epuise(u, v):             # cœur vidé, à moitié éteint
    from rune_icons import _heart
    h = _heart(u, v, 0, 0.05, 0.95)
    return max(h, -max(_heart(u, v, 0, 0.05, 0.72), v - 0.05))


def e_embrume(u, v):            # nuage sur un esprit
    cloud = min(circle(u, v, -0.3, 0.05, 0.32), circle(u, v, 0.05, -0.15, 0.4), circle(u, v, 0.38, 0.08, 0.3),
                poly(u, v, [(-0.6, 0.05), (0.66, 0.08), (0.62, 0.38), (-0.58, 0.38)]))
    return min(cloud, seg(u, v, -0.4, 0.6, 0.4, 0.6, 0.06), seg(u, v, -0.25, 0.78, 0.25, 0.78, 0.05))


def e_armure_brisee(u, v):      # plastron fendu
    plate = poly(u, v, [(-0.6, -0.6), (-0.2, -0.7), (0, -0.5), (0.2, -0.7), (0.6, -0.6), (0.5, 0.2), (0, 0.75), (-0.5, 0.2)])
    return sub(plate, _crack(u, v, [(0.3, -0.7), (0.1, -0.2), (0.28, 0.1), (0.0, 0.8)], 0.05))


def e_saignement(u, v):         # trois gouttes
    return min(_drop(u, v, 0, -0.3, 0.8), _drop(u, v, -0.45, 0.35, 0.55), _drop(u, v, 0.45, 0.35, 0.55))


def e_gel(u, v):                # flocon
    return min(_flake(u, v, 0, 0, 0.8, 0.08), circle(u, v, 0, 0, 0.16))


def e_peur(u, v):               # œil exorbité, pupille minuscule, larme
    e = _eye(u, v)
    return min(sub(e, circle(u, v, 0, 0, 0.18)), circle(u, v, 0, 0, 0.07), _drop(u, v, 0.45, 0.55, 0.35))


def e_desarme(u, v):            # épée lâchée (barrée)
    s = _sword(u, v, 0.6, 0.6, -0.55, -0.55)
    return min(sub(s, seg(u, v, -0.7, 0.7, 0.7, -0.7, 0.12)), seg(u, v, -0.7, 0.7, 0.7, -0.7, 0.06))


def e_aveugle(u, v):            # œil voilé, barré
    e = sub(_eye(u, v), seg(u, v, -0.8, 0.55, 0.8, -0.55, 0.14))
    return min(e, seg(u, v, -0.8, 0.55, 0.8, -0.55, 0.07))


def e_expose(u, v):             # cible
    return min(ring(u, v, 0, 0, 0.7, 0.07), ring(u, v, 0, 0, 0.38, 0.07), circle(u, v, 0, 0, 0.12),
               seg(u, v, 0, -0.95, 0, -0.55, 0.05), seg(u, v, 0, 0.55, 0, 0.95, 0.05),
               seg(u, v, -0.95, 0, -0.55, 0, 0.05), seg(u, v, 0.55, 0, 0.95, 0, 0.05))


def _broken(u, v, d):           # fissure en travers d'un emblème d'élément
    return sub(d, _crack(u, v, [(-0.8, -0.25), (-0.2, 0.05), (0.12, -0.2), (0.8, 0.12)], 0.08))


def e_vuln_feu(u, v):
    return _broken(u, v, _flame(u, v, 0, 0.55, 1.7, 1.25))


def e_vuln_glace(u, v):
    return _broken(u, v, poly(u, v, [(0, -0.85), (0.3, -0.2), (0.18, 0.8), (-0.18, 0.8), (-0.3, -0.2)]))


def e_vuln_foudre(u, v):
    return _broken(u, v, _bolt(u, v, 0.25, -0.85, -0.2, 0.85, 0.12, kinks=2, amp=0.3))


def icon(s, size):
    """Fond sombre teinté de la catégorie, anneau, emblème propre au statut en relief."""
    col = C.COULEUR[s.cat]
    top = tuple(int(s.teinte[1][i:i + 2], 16) for i in (1, 3, 5))
    c = size / 2
    px = [[[0, 0, 0, 0] for _ in range(size)] for _ in range(size)]
    for y in range(size):
        for x in range(size):
            d = math.hypot(x + 0.5 - c, y + 0.5 - c) / c
            if d > 1.0:
                continue
            base = mix((10, 8, 14), mix(col, (0, 0, 0), 0.75), max(0.0, 1 - d))
            p = px[y][x]
            p[0], p[1], p[2], p[3] = base[0], base[1], base[2], 255 * min(1.0, (1.0 - d) * c)
            if 0.86 < d <= 1.0:
                blend(p, mix(col, (255, 255, 255), 0.2), 0.9 if d < 0.95 else 0.5)
    fn = globals()["e_" + s.emblem]
    draw_emblem(px, size, size, c, c, size * 0.32, fn, mix(top, (255, 255, 255), 0.15), glow_col=col, ss=3)
    return px


# ============================================================================================ sorties

def java_float(v):
    return ("%gf" % v).replace("inff", "Float.POSITIVE_INFINITY")


def write_java():
    lines = []
    for s in C.STATUTS:
        d = f'new StatutDef("{s.nom}", {"true" if s.cat == C.MALEDICTION else "false"}, {s.duree}, {s.cumuls}, "{effect_id(s)}", "{s.desc}")'
        for k, v in s.stats.items():
            d += f'\n            .stat("{k}", {java_float(v)})'
        for attr, meth in (("recus", "recus"), ("infliges", "infliges"), ("soins", "soins"), ("mana_regen", "manaRegen"),
                           ("cout_runes", "coutRunes"), ("xp", "xp"), ("dot", "dot"), ("contagion", "contagion"),
                           ("fin_pv", "finPv"), ("endurance_s", "enduranceParSeconde")):
            v = getattr(s, attr)
            if v:
                d += f"\n            .{meth}({java_float(v)})"
        if s.dot:
            d += f'\n            .dotCause("{s.dot_cause}")'
        if s.pertes_mort != 1.0:
            d += f"\n            .pertesMort({java_float(s.pertes_mort)})"
        if s.gel:
            d += f"\n            .gel({s.gel})"
        if s.silence:
            d += "\n            .silence()"
        if s.sans_attaque:
            d += "\n            .sansAttaque()"
        if s.source_seule:
            d += "\n            .sourceSeule()"
        if s.elements:
            words = ", ".join(f'"{w}"' for w in s.elements)
            d += f"\n            .elements(new String[]{{{words}}}, {java_float(s.element_pct)})"
        lines.append(f"    {s.id}({d})")
    body = ",\n".join(lines) + ";"
    src = f'''package com.eldanior.system.statuts;

/**
 * Effets de statut (malédictions et effets de combat). GÉNÉRÉ par scripts/statuts/gen_statuts.py depuis
 * scripts/statuts/conception.py : ne pas éditer à la main.
 */
public enum StatutType {{
{body}

    private final StatutDef def;

    StatutType(StatutDef def) {{ this.def = def; }}

    public StatutDef def() {{ return def; }}

    public boolean isMalediction() {{ return def.malediction; }}

    /** Statut par son nom d'enum ou son nom affiché (sans tenir compte de la casse ni des accents), null sinon. */
    public static StatutType parse(String s) {{
        if (s == null) return null;
        String k = StatutDef.normalize(s);
        for (StatutType t : values())
            if (StatutDef.normalize(t.name()).equals(k) || StatutDef.normalize(t.def.nom).equals(k)) return t;
        return null;
    }}
}}
'''
    os.makedirs(os.path.dirname(JAVA), exist_ok=True)
    with open(JAVA, "w", encoding="utf-8") as f:
        f.write(src)


def write_effects():
    out = os.path.join(RES, "Server", "Entity", "Effects", "Statuts")
    os.makedirs(out, exist_ok=True)
    for name in os.listdir(out):
        if name.startswith("Eld_Statut_"):
            os.remove(os.path.join(out, name))
    for s in C.STATUTS:
        app = {"EntityBottomTint": s.teinte[0], "EntityTopTint": s.teinte[1]}
        if s.particules:
            app["Particles"] = [{"SystemId": p} for p in s.particules]
        if s.ecran:
            app["ScreenEffect"] = s.ecran
        if s.bloque:
            app["AbilityEffects"] = {"Disabled": s.bloque}
        data = {
            "$Comment": f"{s.nom} : {s.desc} Généré par scripts/statuts/gen_statuts.py (la mécanique est dans le package statuts).",
            "Duration": s.duree,
            "ApplicationEffects": app,
            "OverlapBehavior": "Overwrite",
            "Infinite": False,
            "Debuff": True,
            "StatusEffectIcon": ICON_DIR + "Statut_" + camel(s.id) + ".png",
        }
        with open(os.path.join(out, effect_id(s) + ".json"), "w", encoding="utf-8") as f:
            json.dump(data, f, indent=2, ensure_ascii=False)
            f.write("\n")


def write_icons(preview=None):
    out = os.path.join(RES, "Common", ICON_DIR)
    os.makedirs(out, exist_ok=True)
    sheet128, sheet64 = [], []
    for s in C.STATUTS:
        px = icon(s, 128)
        png.write(os.path.join(out, "Statut_" + camel(s.id) + ".png"), 128, 128, px)
        if preview:
            sheet128.append(px)
            sheet64.append(icon(s, 64))
    if preview:
        os.makedirs(preview, exist_ok=True)
        for size, imgs in ((128, sheet128), (64, sheet64)):
            cols = 7
            rows = (len(imgs) + cols - 1) // cols
            W, H = cols * (size + 8), rows * (size + 8)
            big = [[[40, 40, 48, 255] for _ in range(W)] for _ in range(H)]
            for i, img in enumerate(imgs):
                ox, oy = (i % cols) * (size + 8) + 4, (i // cols) * (size + 8) + 4
                for y in range(size):
                    for x in range(size):
                        blend(big[oy + y][ox + x], img[y][x][:3], img[y][x][3] / 255)
            png.write(os.path.join(preview, f"statuts_{size}.png"), W, H, big)


def write_doc():
    rows = ["# Effets de statut", "",
            "Généré par `scripts/statuts/gen_statuts.py` depuis `scripts/statuts/conception.py` (ne pas éditer).", "",
            "Malédictions : longues, gardées hors ligne, la purification ordinaire ne les lève pas. Effets de combat : courts,",
            "cumulables, retirés par Sang Pur. Commande d'essai : `/es statut donner <id> [secondes] [cumuls] [joueur]`,",
            "`/es statut retirer <id|tout> [joueur]`, `/es statut liste [joueur]`.", "",
            "Passifs qui les contrent : Volonté de Fer, Âme Inflexible, Corps Endurci, Résilience, Regard du Défi, Renvoi",
            "(et Échine Droite contre l'aura de dignité).", ""]
    for cat, titre in ((C.MALEDICTION, "Malédictions"), (C.COMBAT, "Effets de combat")):
        rows += [f"## {titre}", "", "| Id | Nom | Durée | Cumuls | Effet |", "|---|---|---|---|---|"]
        for s in C.STATUTS:
            if s.cat != cat:
                continue
            d = s.duree
            dur = f"{d // 60} min" if d >= 60 and d % 60 == 0 else f"{d} s"
            rows.append(f"| `{s.id}` | {s.nom} | {dur} | {s.cumuls} | {s.desc} |")
        rows.append("")
    with open(DOC, "w", encoding="utf-8") as f:
        f.write("\n".join(rows))


def main():
    preview = None
    if "--apercu" in sys.argv:
        preview = sys.argv[sys.argv.index("--apercu") + 1]
    seen = set()
    for s in C.STATUTS:
        assert s.id not in seen, s.id
        seen.add(s.id)
        assert "e_" + s.emblem in globals(), "emblème manquant : " + s.emblem
    write_java()
    write_effects()
    write_icons(preview)
    write_doc()
    print(f"{len(C.STATUTS)} statuts écrits ({sum(1 for s in C.STATUTS if s.cat == C.MALEDICTION)} malédictions).")


if __name__ == "__main__":
    main()
