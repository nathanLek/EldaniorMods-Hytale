"""Onglet « Familier » du menu systeme (System/SystemPage.ui), 2026-12-07.

Demande de l'utilisateur : « pour la fenetre de familier je la veux dans le system avec un design un peu comme la boutique ».
La fenetre de gestion (Familier/Oeuf.ui, familiers.FamilierPage) devient un onglet pleine fenetre du menu, a l'allure de la
Boutique (gen_boutique_ui.py) et avec ses textures (aucune image nouvelle : l'atlas du client est presque plein) :
  - barre du haut : patte, « Votre familier », pastilles (rarete, element, ou il est), bouton d'appel a droite
    (Invoquer / Renvoyer au nid / Descendre) ;
  - grande vitrine : le modele 3D de la bete (portrait Eldanior_Visage_<modele> du jeu, plus petit si elle est jeune) sur
    l'embleme, etiquette de son age ; a droite : badge, nom, description, barres (vie, experience, croissance), quatre
    caracteristiques, boutons Nourrir / Faire evoluer / Relacher, ligne de message ;
  - « Fiche du compagnon » : quatre cartes (competence, prochaine evolution, monture et vol, nourriture) ;
  - outils d'administration (admins seulement).
Ids #Fm*, actions fm_* (familiers/FamilierTab). Panneau #TabFamilier entre « >>> Familier » / « <<< Familier » (apres la
Boutique) ; bouton d'onglet cache #TabBtnFamilier (#TabOnFamilier, #TabLblFamilier, exiges par SystemScreen.markTab).

Usage : python3 scripts/system/gen_familier_ui.py [src/main]
Verifier ensuite : python3 scripts/system/check_ui.py System/SystemPage.ui --java src/main/java/com/eldanior/system/familiers/FamilierTab.java=System/SystemPage.ui
"""
import os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
MAIN = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main")
UI = os.path.join(MAIN, "resources", "Common", "UI", "Custom", "System", "SystemPage.ui")

SOUNDS = "Sounds: $C.@ButtonSounds"
BOLD = ", RenderBold: true"
CAPS = ", RenderBold: true, RenderUppercase: true, LetterSpacing: 1"
FIT = ", ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9"
CARDS = 4                                     # = FamilierTab.CARDS
STATS = 4                                     # = FamilierTab.STATS
ADMIN = [("Hatch", "Éclore"), ("Age", "Âge suivant"), ("Elem", "Élément"), ("Skill", "Compétence"), ("Heal", "Soigner"),
         ("LvlDown", "Niv. -10"), ("LvlUp", "Niv. +10"), ("LvlMax", "Niv. max"), ("Malus", "Malus")]   # = FamilierTab.ADMIN
BARS = [("Hp", "Vie", "../Familier/FamBarVie.png"), ("Xp", "Expérience", "../Familier/FamBarXp.png"),
        ("Age", "Croissance", "../Familier/FamBarAge.png")]


def btn_style(tex):
    return (f'Style: (Default: (Background: (TexturePath: "{tex}.png", Border: 8)), '
            f'Hovered: (Background: (TexturePath: "{tex}Hover.png", Border: 8)), {SOUNDS});')


def label(id_, anchor, size, color, text="", extra="", align="Start"):
    ident = f" #{id_}" if id_ else ""
    t = f' Text: "{text}";' if text else ""
    return (f'Label{ident} {{ Anchor: ({anchor});{t} Style: (FontSize: {size}, TextColor: {color}, '
            f'HorizontalAlignment: {align}, VerticalAlignment: Center{extra}); }}')


def chip(id_, width, ind):
    return f'''{ind}Group #{id_} {{
{ind}  Anchor: (Width: {width}, Height: 30, Top: 12, Left: 8);
{ind}  Background: #0c0f18(0.82);
{ind}  Group {{ Anchor: (Left: 0, Top: 0, Bottom: 0, Width: 3); Background: #e8b34f; }}
{ind}  {label(id_ + "Lbl", "Left: 10, Right: 8, Top: 0, Bottom: 0", 10, "#e9eef7", "", CAPS + FIT)}
{ind}}}'''


def top_bar(ind):
    return f'''{ind}Group {{
{ind}  Anchor: (Height: 54);
{ind}  LayoutMode: Left;
{ind}  Background: (TexturePath: "BoutBar.png", Border: 8);
{ind}  Group {{ Anchor: (Width: 16); }}
{ind}  Group {{ Anchor: (Width: 26, Height: 26, Top: 14); Background: "BoutCat3.png"; }}
{ind}  {label("FmBarTitle", "Width: 220, Height: 54, Left: 10", 14, "#f2c45e", "Votre familier", CAPS + FIT)}
{chip("FmChipRarity", 150, ind + "  ")}
{chip("FmChipElement", 170, ind + "  ")}
{chip("FmChipState", 300, ind + "  ")}
{ind}  Group {{ FlexWeight: 1; }}
{ind}  Button #FmCall {{
{ind}    Anchor: (Width: 230, Height: 40, Top: 7, Right: 8);
{ind}    {btn_style("BoutBtnBlue")}
{ind}    {label("FmCallLbl", "Left: 10, Right: 10, Top: 0, Bottom: 0", 12, "#ffffff", "Invoquer", CAPS + FIT, "Center")}
{ind}  }}
{ind}}}
{ind}Group {{ Anchor: (Height: 2); Background: #e8b34f(0.85); }}'''


def bars(ind):
    rows = []
    for key, name, tex in BARS:
        rows.append(f'''{ind}  Group {{
{ind}    Anchor: (Top: 6, Height: 26);
{ind}    LayoutMode: Left;
{ind}    {label("", "Width: 120, Height: 26", 10, "#c4ccd8", name, CAPS + FIT)}
{ind}    Group {{
{ind}      FlexWeight: 1;
{ind}      Anchor: (Height: 12, Top: 7);
{ind}      Background: #05070b(0.9);
{ind}      ProgressBar #Fm{key}Bar {{ BarTexturePath: "{tex}"; Value: 0.0; }}
{ind}    }}
{ind}    {label(f"Fm{key}Text", "Width: 230, Height: 26", 11, "#f2e6c8", "", BOLD + FIT, "End")}
{ind}  }}''')
    return f'''{ind}Group #FmBars {{
{ind}  Anchor: (Top: 6, Height: 102);
{ind}  LayoutMode: Top;
{chr(10).join(rows)}
{ind}}}'''


def stats(ind):
    cells = []
    for i in range(STATS):
        if i: cells.append(f"{ind}  Group {{ Anchor: (Width: 8); }}")
        cells.append(f'''{ind}  Group {{
{ind}    FlexWeight: 1;
{ind}    LayoutMode: Top;
{ind}    Padding: (Horizontal: 10, Top: 6);
{ind}    Background: #0c1019(0.88);
{ind}    {label(f"FmStatName{i}", "Height: 16", 9, "#e8b34f", "", CAPS + FIT)}
{ind}    {label(f"FmStatVal{i}", "Height: 26", 15, "#f2f4f8", "", BOLD + FIT)}
{ind}  }}''')
    return f'''{ind}Group #FmStats {{
{ind}  Anchor: (Top: 10, Height: 56);
{ind}  LayoutMode: Left;
{chr(10).join(cells)}
{ind}}}'''


def hero(ind):
    return f'''{ind}Group #FmHero {{
{ind}  Anchor: (Top: 12, Height: 430);
{ind}  Background: "BoutHeroBg.png";
{ind}  Group {{ Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0); Background: (TexturePath: "BoutHeroFrame.png", Border: 8); }}
{ind}  Group {{
{ind}    Anchor: (Left: 3, Right: 3, Top: 3, Bottom: 3);
{ind}    LayoutMode: Left;
{ind}    Group {{
{ind}      Anchor: (Width: 620);
{ind}      Group {{ Anchor: (Left: 130, Top: 40, Width: 360, Height: 360); Background: "BoutSigil.png"; }}
{ind}      Group #FmModelHost {{ Anchor: (Left: 90, Top: 14, Width: 440, Height: 360); }}
{ind}      {label("FmNone", "Left: 90, Top: 14, Width: 440, Height: 360", 40, "#5a4a36", "?", BOLD, "Center").replace("; Style", "; Visible: false; Style")}
{ind}      Group #FmAgeTag {{
{ind}        Anchor: (Left: 200, Top: 380, Width: 220, Height: 30);
{ind}        Background: #0c0f18(0.86);
{ind}        Group {{ Anchor: (Left: 0, Right: 0, Top: 0, Height: 2); Background: #e8b34f(0.8); }}
{ind}        {label("FmAgeTagLbl", "Left: 6, Right: 6, Top: 0, Bottom: 0", 11, "#f2e6c8", "", CAPS + FIT, "Center")}
{ind}      }}
{ind}    }}
{ind}    Group {{
{ind}      FlexWeight: 1;
{ind}      LayoutMode: Top;
{ind}      Padding: (Left: 12, Right: 26, Top: 10, Bottom: 10);
{ind}      {label("FmKicker", "Height: 18", 10, "#e8b34f", "Votre compagnon", CAPS)}
{ind}      Group {{
{ind}        Anchor: (Top: 4, Height: 26);
{ind}        LayoutMode: Left;
{ind}        Group {{
{ind}          Anchor: (Width: 320, Height: 26);
{ind}          Background: #120d06(0.85);
{ind}          Group {{ Anchor: (Left: 0, Top: 0, Bottom: 0, Width: 3); Background: #e8b34f; }}
{ind}          {label("FmBadge", "Left: 12, Right: 8, Top: 0, Bottom: 0", 10, "#f2a93b", "", CAPS + FIT)}
{ind}        }}
{ind}      }}
{ind}      {label("FmName", "Top: 4, Height: 48", 34, "#f2c45e", "", ', FontName: "Secondary", RenderBold: true' + FIT)}
{ind}      Label #FmDesc {{ Anchor: (Top: 0, Height: 40); Style: (FontSize: 13, TextColor: #d6d0c4, Wrap: true, VerticalAlignment: Center); }}
{bars(ind + "      ")}
{stats(ind + "      ")}
{ind}      Group #FmButtons {{
{ind}        Anchor: (Top: 14, Height: 46);
{ind}        LayoutMode: Left;
{ind}        Button #FmFeed {{
{ind}          Anchor: (Width: 210, Height: 46);
{ind}          {btn_style("BoutBtnGreen")}
{ind}          {label("FmFeedLbl", "Left: 10, Right: 10, Top: 0, Bottom: 0", 12, "#ffffff", "Nourrir", CAPS + FIT, "Center")}
{ind}        }}
{ind}        Group {{ Anchor: (Width: 10); }}
{ind}        Button #FmEvolve {{
{ind}          Anchor: (Width: 230, Height: 46);
{ind}          {btn_style("BoutBtnBlue")}
{ind}          {label("FmEvolveLbl", "Left: 10, Right: 10, Top: 0, Bottom: 0", 12, "#e9eef7", "Faire évoluer", CAPS + FIT, "Center")}
{ind}        }}
{ind}        Group {{ Anchor: (Width: 10); }}
{ind}        Button #FmRelease {{
{ind}          Anchor: (Width: 180, Height: 46);
{ind}          {btn_style("BoutBtnDark")}
{ind}          {label("FmReleaseLbl", "Left: 10, Right: 10, Top: 0, Bottom: 0", 12, "#e9eef7", "Relâcher", CAPS + FIT, "Center")}
{ind}        }}
{ind}      }}
{ind}      Label #FmMsg {{ Anchor: (Top: 8, Height: 30); Style: (FontSize: 11, TextColor: #a8a294, Wrap: true, VerticalAlignment: Center); }}
{ind}    }}
{ind}  }}
{ind}}}'''


def section(id_, title, ind):
    return f'''{ind}Group #{id_} {{
{ind}  Anchor: (Top: 18, Height: 22);
{ind}  LayoutMode: Left;
{ind}  {label("", "Width: 420, Height: 22", 11, "#e8b34f", title, CAPS.replace("LetterSpacing: 1", "LetterSpacing: 2") + FIT)}
{ind}  Group {{ Anchor: (Width: 6, Height: 6, Top: 8); Background: #e8b34f; }}
{ind}  Group {{ Anchor: (Width: 12); }}
{ind}  Group {{ FlexWeight: 1; Anchor: (Height: 1, Top: 11); Background: #e8b34f(0.22); }}
{ind}}}'''


def cards(ind):
    cells = []
    for i in range(CARDS):
        if i: cells.append(f"{ind}  Group {{ Anchor: (Width: 14); }}")
        cells.append(f'''{ind}  Group {{
{ind}    FlexWeight: 1;
{ind}    Background: (TexturePath: "BoutCardFrame.png", Border: 6);
{ind}    Group {{
{ind}      Anchor: (Left: 2, Right: 2, Top: 2, Bottom: 2);
{ind}      LayoutMode: Top;
{ind}      Padding: (Horizontal: 14, Top: 12, Bottom: 10);
{ind}      Background: #0c1019(0.94);
{ind}      {label(f"FmCardTitle{i}", "Height: 18", 10, "#e8b34f", "", CAPS + FIT)}
{ind}      {label(f"FmCardValue{i}", "Top: 6, Height: 30", 17, "#f2f4f8", "", BOLD + FIT)}
{ind}      Label #FmCardDesc{i} {{ Anchor: (Top: 6, Height: 76); Style: (FontSize: 12, TextColor: #a9b1c2, Wrap: true, VerticalAlignment: Start); }}
{ind}    }}
{ind}  }}''')
    return f'''{ind}Group #FmCards {{
{ind}  Anchor: (Top: 12, Height: 168);
{ind}  LayoutMode: Left;
{chr(10).join(cells)}
{ind}}}'''


def admin(ind):
    btns = []
    for i, (key, name) in enumerate(ADMIN):
        if i: btns.append(f"{ind}    Group {{ Anchor: (Width: 8); }}")
        btns.append(f'''{ind}    Button #FmAdm{key} {{
{ind}      FlexWeight: 1;
{ind}      Anchor: (Height: 36);
{ind}      {btn_style("BoutBtnDark")}
{ind}      {label("", "Left: 4, Right: 4, Top: 0, Bottom: 0", 10, "#e9eef7", name, CAPS + FIT, "Center")}
{ind}    }}''')
    return f'''{ind}Group #FmAdmin {{
{ind}  Anchor: (Top: 18, Height: 84);
{ind}  LayoutMode: Top;
{ind}  Visible: false;
{ind}  Padding: (Horizontal: 16, Top: 10, Bottom: 10);
{ind}  Background: (TexturePath: "ApCard.png", Border: 12);
{ind}  {label("", "Height: 18", 10, "#e07a5a", "Outils d'administration", CAPS)}
{ind}  Group {{
{ind}    Anchor: (Top: 8, Height: 36);
{ind}    LayoutMode: Left;
{chr(10).join(btns)}
{ind}  }}
{ind}}}'''


def panel():
    ind = "        "
    return f'''                    // >>> Familier (scripts/system/gen_familier_ui.py : modifier le script, pas ce bloc)
                    Group #TabFamilier {{
        LayoutMode: Top;
        Visible: false;
        Padding: (Horizontal: 4, Top: 2, Bottom: 10);

{top_bar(ind)}
{hero(ind)}
{section("FmCardsTitle", "Fiche du compagnon", ind)}
{cards(ind)}
{admin(ind)}
                    }}
                    // <<< Familier
'''


TAB_BTN = '''      Button #TabBtnFamilier {
        Anchor: (Width: 120);
        Visible: false;
        Style: (Default: (Background: #000000(0)), Hovered: (Background: (TexturePath: "NavTabHover.png", Border: 8)), Sounds: $C.@ButtonSounds);

        Group #TabOnFamilier {
          Background: (TexturePath: "NavTabActive.png", Border: 10);
          Visible: false;
          Group { Anchor: (Width: 16, Height: 8, Bottom: -8); Background: "NavNotch.png"; }
        }
        Label #TabLblFamilier {
          Text: "Familier";
          Style: (FontSize: 16, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #9aa3b5, HorizontalAlignment: Center, VerticalAlignment: Center);
        }
      }
'''


def block_end(s, start):
    depth, i = 0, s.index("{", start)
    while i < len(s):
        if s[i] == "{": depth += 1
        elif s[i] == "}":
            depth -= 1
            if depth == 0: return i
        i += 1
    raise ValueError("bloc non ferme")


def balanced(s):
    t = re.sub(r'"(\\.|[^"\\])*"', '', s)
    t = re.sub(r'//[^\n]*', '', t)
    return t.count("{") == t.count("}") and t.count("(") == t.count(")")


def main():
    s = open(UI, encoding="utf-8").read()
    if "#TabBtnFamilier" not in s:                              # apres le bouton cache de la Boutique
        a = s.index("      Button #TabBtnBoutique {")
        b = block_end(s, a) + 1
        s = s[:b] + "\n" + TAB_BTN.rstrip("\n") + s[b:]
    block = panel()
    assert balanced(block), "accolades desequilibrees (Familier)"
    if "// >>> Familier" in s:
        a = s.index("                    // >>> Familier")
        end = "                    // <<< Familier\n"
        b = s.index(end) + len(end)
        s = s[:a] + block + s[b:]
    else:
        end = "                    // <<< Boutique\n"
        a = s.index(end) + len(end)
        s = s[:a] + block + s[a:]
    open(UI, "w", encoding="utf-8").write(s)
    import importlib.util as _ilu  # polices grossies (scripts/system/ui_textes.py)
    spec = _ilu.spec_from_file_location("ui_textes", os.path.join(HERE, "ui_textes.py"))
    ut = _ilu.module_from_spec(spec); spec.loader.exec_module(ut); ut.apply(UI)
    print("ecrit : onglet Familier de", UI)


if __name__ == "__main__":
    main()
