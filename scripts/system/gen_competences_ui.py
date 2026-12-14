#!/usr/bin/env python3
"""Onglet Competences du menu Systeme (SystemPage.ui) : filtres par theme, resume, et les 20 cartes de passifs.

Refait le 2026-11-25 (demande de l'utilisateur : « ameliore la vue des competences passives, le design »).
Remplace dans SystemPage.ui le bloc entre les marqueurs « // @competences-debut » et « // @competences-fin » (la premiere
fois : le bloc #SkillCardList d'origine). Rempli par CompetencesTab.java.

Une carte :
  liseré de rarete | nom + origine (CLASSE / APPRIS / METIER) + etat (ACTIVE / RECHARGE) + 6 pastilles de rang
                   | rarete · rang · nom du rang
                   | effet du rang
                   | prochain rang (gris)
                   | barre de maitrise en 10 segments + pourcentage
  colonne droite   | recharge | ON/OFF | OUBLIER
Identifiants sans tiret bas apres # (sinon « failed customUI ») ; pastilles #SkillPip<i>R<k>, segments #SkillMa<i>S<k>.

Usage : python3 scripts/system/gen_competences_ui.py
"""
import os
import re

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
UI = os.path.join(ROOT, "src/main/resources/Common/UI/Custom/System/SystemPage.ui")

# 2026-12-03 (« je prefere un scroll qu'un changement de page ») : plus de pages, toutes les fiches dans la liste qui
# defile : 50 passifs appris + passifs de classe tiennent dans 80 (= CompetencesTab.MAX_SKILL_SLOTS) ; plus de metiers (apercu).
CARDS = 80
FILTERS = ["Tout", "Attaque", "Magie", "Défense", "Vie", "Endurance", "Agilité", "Chance", "Divin"]


def lbl(size, color, bold=False, upper=False, align=None, extra=""):
    parts = [f"FontSize: {size}", f"TextColor: {color}"]
    if bold:
        parts.append("RenderBold: true")
    if upper:
        parts.append("RenderUppercase: true")
    if align:
        parts.append(f"HorizontalAlignment: {align}")
    parts.append("VerticalAlignment: Center")
    if extra:
        parts.append(extra)
    return "(" + ", ".join(parts) + ")"


def button_style(size, color, hover="#ffffff"):
    return (f"(Default: (LabelStyle: {lbl(size, color, True, align='Center')}), "
            f"Hovered: (LabelStyle: {lbl(size, hover, True, align='Center')}))")


# 2026-12-03, v2 (« redesign ça ; enlever on/off ; pas de rang suivant, juste un compteur ; pas de bouton actif ; laisser la
# description, la barre de maitrise et la rarete ») : fiche en tuile ApTile — liseré a la couleur de la rarete, icone du
# theme dans une case (icones de caracteristiques du menu, une seule visible : #SkIc<i>T<k>, ordre THEMES) ; nom + compteur
# de rang (#SkillRank<i>, « 3 / 6 ») ; rarete en couleur · theme (+ « Oublier » pour un passif appris) ; description ;
# barre de maitrise en 10 segments + pourcentage. Filtres et compteurs : en-tete fixe #SkillPager (gen_pages_ui.py).
THEMES = ["StatIconForce", "StatIconIntelligence", "StatIconDefense", "StatIconVitalite", "StatIconEndurance",
          "StatIconAgilite", "StatIconChance", "StatIconDignite", "StatIconFoi"]   # = CompetencesTab.themeIcon


def card(i):
    segs = "\n".join(f"        Group #SkillMa{i}S{k} {{ Anchor: (Width: 19, Height: 6{', Left: 2' if k else ''}); Background: #222a36; }}" for k in range(10))
    icons = "\n".join(f'      Group #SkIc{i}T{k} {{ Anchor: (Left: 9, Top: 9, Width: 34, Height: 34); Background: "{t}.png"; Visible: false; }}'
                       for k, t in enumerate(THEMES))
    return f'''Group #SkillCard{i} {{
  Anchor: (Height: 122, Bottom: 6);
  Visible: false;
  Background: (TexturePath: "ApTile.png", Border: 8);
  LayoutMode: Left;
  Group #SkillBorder{i} {{ Anchor: (Width: 4); Background: #8899aa; }}
  Group {{
    Anchor: (Width: 64);
    LayoutMode: Top;
    Padding: (Left: 8, Top: 12);
    Group {{
      Anchor: (Width: 52, Height: 52);
      Background: "ApSlot.png";
{icons}
    }}
  }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 6, Right: 12, Top: 10, Bottom: 10);
    Group {{
      Anchor: (Height: 22);
      LayoutMode: Left;
      Label #SkillName{i} {{ FlexWeight: 1; Style: {lbl(15, '#ffffff', True, extra='ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9')}; }}
      Group {{
        Anchor: (Width: 70, Height: 20, Top: 1);
        Background: (TexturePath: "NavButton.png", Border: 8);
        Label #SkillRank{i} {{ Anchor: (Left: 0, Top: 0, Width: 70, Height: 20); Style: {lbl(10, '#f2c45e', True, align='Center', extra='ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7')}; }}
      }}
    }}
    Group {{
      Anchor: (Top: 2, Height: 18);
      LayoutMode: Left;
      Label #SkillType{i} {{ FlexWeight: 1; Style: {lbl(10, '#c8a2c8', True, True, extra='LetterSpacing: 1, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7')}; }}
      TextButton #SkillForget{i} {{ Anchor: (Width: 70, Height: 18); Text: "OUBLIER"; Visible: false; Style: {button_style(8, '#c06060', '#ff8080')}; }}
    }}
    Label #SkillDesc{i} {{ Anchor: (Top: 4); FlexWeight: 1; Style: (FontSize: 12, TextColor: #d2dbe6, Wrap: true); }}
    Group {{
      Anchor: (Top: 4, Height: 14);
      LayoutMode: Left;
      Label {{ Anchor: (Width: 64); Text: "MAÎTRISE"; Style: {lbl(8, '#7f8fa3', True, extra='LetterSpacing: 1')}; }}
      Group {{
        FlexWeight: 1;
        LayoutMode: Left;
        Padding: (Top: 4);
{segs}
      }}
      Label #SkillMasteryVal{i} {{ Anchor: (Width: 66); Style: {lbl(9, '#7ed47e', True, align='End')}; }}
    }}
  }}
}}'''


def block():
    ind = "            "
    out = [f"{ind}// @competences-debut (scripts/system/gen_competences_ui.py : ne pas modifier a la main)"]
    out.append(f"{ind}// Fiches des passifs (la liste qui defile ; filtres et compteurs dans l'en-tete #SkillPager)")
    out.append(f"{ind}Group #SkillCardList {{")
    out.append(f"{ind}LayoutMode: Top;")
    for i in range(CARDS):
        out.append(ind + " ".join(l.strip() for l in card(i).split("\n") if l.strip()))   # une ligne par fiche (taille du .ui)
    out.append(f"{ind}}}")
    out.append(f"{ind}// @competences-fin")
    return "\n".join(out)


s = open(UI, encoding="utf-8").read()
if "// @competences-debut" in s:
    a = s.index("            // @competences-debut")
    b = s.index("// @competences-fin") + len("// @competences-fin")
else:
    a = s.index("            // Fiches des passifs, cachees dans la vue Runes actives")
    start = s.index("Group #SkillCardList {", a)
    # fin du bloc : l'accolade fermante au meme niveau apres la derniere carte
    m = re.compile(r"\n            \}\n").search(s, start)
    b = m.end() - 1
s = s[:a] + block() + s[b:]
open(UI, "w", encoding="utf-8").write(s)
import importlib.util as _ilu  # polices grossies (scripts/system/ui_textes.py, 2026-12-01)
_spec = _ilu.spec_from_file_location("ui_textes", os.path.join(os.path.dirname(os.path.abspath(__file__)), "ui_textes.py"))
_ut = _ilu.module_from_spec(_spec); _spec.loader.exec_module(_ut); _ut.apply(UI)
print("Fiches de passifs ecrites :", CARDS, "cartes")
