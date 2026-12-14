"""Textes plus grands dans le menu systeme (System/SystemPage.ui), demande du 2026-12-01 (« augmente la taille des textes »).

La fenetre occupe deja ~96 % de la hauteur de l'ecran (1036 / 1080 unites) : on ne peut pas tout agrandir en hauteur, donc on
grossit les polices. Regle : FontSize n -> n + 3 de 7 a 9, n + 2 a partir de 10 (les etiquettes cachees de 1 a 6 restent).

Idempotent : chaque bloc genere (« // >>> X » ... « // <<< X », « @competences-debut » ... « @competences-fin », et pour le
cadre de gen_menu_ui.py : de « >>> Cadre » jusqu'a #ContentArea) recoit une ligne « // @textes-grossis » juste apres son
repere d'ouverture ; les parties ecrites a la main recoivent une ligne en tete du fichier. Un bloc deja marque n'est plus
touche ; un generateur qui reecrit son bloc enleve le repere, et ce script (appele a la fin de chaque generateur) le
regrossit. Aucune autre valeur n'est changee (MinShrinkTextToFitFontSize non plus).

Usage : python3 scripts/system/ui_textes.py [chemin de SystemPage.ui]   (les generateurs l'appellent eux-memes)
"""
import os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
DEFAULT = os.path.join(HERE, "..", "..", "src", "main", "resources", "Common", "UI", "Custom", "System", "SystemPage.ui")
MARK = "// @textes-grossis"
HEAD_MARK = "// @textes-grossis : polices +2 hors blocs generes (scripts/system/ui_textes.py)"
FONT = re.compile(r'(?<![A-Za-z])FontSize: (\d+)')


def bigger(n):
    return n if n < 7 else n + 3 if n <= 9 else n + 2


def bump(line):
    return FONT.sub(lambda m: f"FontSize: {bigger(int(m.group(1)))}", line)


def region_end(start_line):
    """Fin (motif de la ligne de fermeture) du bloc genere qui s'ouvre sur cette ligne ; None si ce n'en est pas un."""
    s = start_line.strip()
    if s.startswith("// >>> Cadre"):
        return "Group #ContentArea {"
    if s.startswith("// @competences-debut"):
        return "// @competences-fin"
    m = re.match(r"// >>> ([A-Za-z-]+)", s)
    return f"// <<< {m.group(1)}" if m else None


def apply(path=DEFAULT):
    lines = open(path, encoding="utf-8").read().split("\n")
    hand_done = len(lines) > 1 and lines[1].strip() == HEAD_MARK
    out, i, changed = [], 0, 0
    while i < len(lines):
        line = lines[i]
        end = region_end(line)
        if end is None:
            if not hand_done and line.strip() != HEAD_MARK:
                nl = bump(line)
                changed += nl != line
                line = nl
            out.append(line)
            i += 1
            continue
        # bloc genere : de la ligne d'ouverture jusqu'a la ligne de fin (exclue pour le cadre, incluse sinon)
        out.append(line)
        i += 1
        indent = line[:len(line) - len(line.lstrip())]
        done = i < len(lines) and lines[i].strip() == MARK
        if not done:
            out.append(indent + MARK)
        elif done:
            out.append(lines[i])
            i += 1
        while i < len(lines) and end not in lines[i]:
            if region_end(lines[i]) is not None and not lines[i].strip().startswith("// <<<"):
                break                                                   # bloc imbrique : traite par la boucle principale
            nl = lines[i] if done else bump(lines[i])
            changed += nl != lines[i]
            out.append(nl)
            i += 1
    if not hand_done:
        out.insert(1, HEAD_MARK)
    s = "\n".join(out)
    open(path, "w", encoding="utf-8").write(s)
    return changed


if __name__ == "__main__":
    n = apply(sys.argv[1] if len(sys.argv) > 1 else DEFAULT)
    print(f"ui_textes : {n} ligne(s) grossie(s)")
