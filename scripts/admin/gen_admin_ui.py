#!/usr/bin/env python3
"""Fenetre d'administration /es admin (v2, 2026-12-26), dans le style du menu systeme (images de ../System, aucune nouvelle
image : l'atlas d'interface est presque plein).

  - a gauche : les categories, une par ligne (icone, nom, compteur), et Fermer ;
  - au milieu : titre, recherche, 4 tuiles de chiffres, sous-vues (pastilles) et les cartes sur 2 colonnes, qui DEFILENT ;
  - a droite : la fiche de la carte choisie (faits, texte, puces qui defilent ; champs, message et gestes toujours visibles).

Doit correspondre a gui/AdminScreen.java (CATS, CHIPS, CARDS, NOTES, ACTIONS, FACTS).
Usage : python3 scripts/admin/gen_admin_ui.py, puis
python3 scripts/system/check_ui.py Admin/Admin.ui --java src/main/java/com/eldanior/system/gui/AdminScreen.java=Admin/Admin.ui
"""
import os
import re

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "..", "src", "main", "resources", "Common", "UI", "Custom", "Admin", "Admin.ui")
S, C = "../System/", "../Common/Buttons/"

CATS, CHIPS, CARDS, NOTES, ACTIONS, FACTS = 7, 5, 160, 12, 6, 8

GOLD, INK, GREY, DIM = "#f2c45e", "#eef2f8", "#9aa4b8", "#6d7890"
W, H = 1720, 960
NAV_W = 236
MAIN_L, MAIN_W = 262, 980
DET_L, DET_W = 1266, 430
CARD_W, CARD_H = 478, 82


def st(size, color, *more):
    return f"Style: (FontSize: {size}, RenderBold: true, TextColor: {color}{''.join(', ' + m for m in more)});"


MID, CENTER, END = "VerticalAlignment: Center", "HorizontalAlignment: Center", "HorizontalAlignment: End"
CAPS = "RenderUppercase: true"


def shrink(n):
    return f"ShrinkTextToFit: true, MinShrinkTextToFitFontSize: {n}"


def tile_style(default, hover, border=8):
    return (f'Style: (Default: (Background: (TexturePath: "{S}{default}", Border: {border})), '
            f'Hovered: (Background: (TexturePath: "{S}{hover}", Border: {border})), Sounds: $C.@ButtonSounds);')


def nav(i):
    return f'''    Button #AdCat{i} {{
      Anchor: (Left: 14, Top: {112 + i * 58}, Width: {NAV_W - 28}, Height: 52);
      Visible: false;
      Style: (Default: (Background: #000000(0)), Hovered: (Background: (TexturePath: "{S}NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
      Group #AdCatOn{i} {{
        Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0);
        Visible: false;
        Background: #e8b34f(0.13);
        Group {{ Anchor: (Left: 0, Top: 0, Width: 4, Bottom: 0); Background: {GOLD}; }}
      }}
      ItemIcon #AdCatIcon{i} {{ Anchor: (Left: 14, Top: 8, Width: 36, Height: 36); }}
      Label #AdCatLabel{i} {{ Anchor: (Left: 62, Top: 0, Width: 104, Height: 52); {st(16, "#b9c3d4", MID, shrink(11))} }}
      Label #AdCatCount{i} {{ Anchor: (Right: 12, Top: 0, Width: 36, Height: 52); {st(13, DIM, END, MID, shrink(9))} }}
    }}'''


def stat(i):
    w, pitch = 236, 248
    return f'''    Group #AdStat{i} {{
      Anchor: (Left: {MAIN_L + i * pitch}, Top: 100, Width: {w}, Height: 70);
      Background: (TexturePath: "{S}ApTile.png", Border: 8);
      Label #AdStatV{i} {{ Anchor: (Left: 16, Top: 9, Right: 12, Height: 30); {st(22, GOLD, MID, shrink(12))} }}
      Label #AdStatL{i} {{ Anchor: (Left: 16, Top: 42, Right: 12, Height: 18); {st(12, GREY, MID, shrink(9))} }}
    }}'''


def chip(i):
    """Sous-vue : pastille sombre, pastille d'or pour la vue en cours (deux boutons, un seul visible)."""
    lab = lambda c: f"LabelStyle: (FontSize: 14, TextColor: {c}, RenderBold: true, {CENTER}, {MID}, {shrink(10)})"
    return f'''      TextButton #AdChip{i} {{
        Anchor: (Width: 168, Height: 34, Right: 8);
        Visible: false;
        Text: "Vue";
        Style: (Default: (Background: (TexturePath: "{S}NavButton.png", Border: 8), {lab("#c3ccdb")}), Hovered: (Background: (TexturePath: "{S}NavButtonHover.png", Border: 8), {lab("#ffffff")}), Sounds: $C.@ButtonSounds);
      }}
      TextButton #AdChipOn{i} {{
        Anchor: (Width: 168, Height: 34, Right: 8);
        Visible: false;
        Text: "Vue";
        Style: (Default: (Background: (TexturePath: "{S}NavTabActive.png", Border: 8), {lab("#1a1206")}), Hovered: (Background: (TexturePath: "{S}NavTabActive.png", Border: 8), {lab("#000000")}), Sounds: $C.@ButtonSounds);
      }}'''


def card(i):
    edge = "#e8b34f(0.85)"
    return f'''          Button #AdCard{i} {{
            Anchor: (Width: {CARD_W}, Height: {CARD_H}, Right: 8);
            Visible: false;
            {tile_style("ApTile.png", "NavButtonHover.png")}
            Group #AdCardSel{i} {{
              Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0);
              Background: #e8b34f(0.10);
              Visible: false;
              Group {{ Anchor: (Left: 0, Top: 0, Right: 0, Height: 1); Background: {edge}; }}
              Group {{ Anchor: (Left: 0, Bottom: 0, Right: 0, Height: 1); Background: {edge}; }}
              Group {{ Anchor: (Right: 0, Top: 0, Width: 1, Bottom: 0); Background: {edge}; }}
            }}
            Group #AdCardBar{i} {{ Anchor: (Left: 0, Top: 0, Width: 4, Bottom: 0); Background: #56677a; }}
            Group {{ Anchor: (Left: 16, Top: 13, Width: 56, Height: 56); Background: #05080e(0.55); }}
            ItemIcon #AdCardIcon{i} {{ Anchor: (Left: 20, Top: 17, Width: 48, Height: 48); }}
            Label #AdCardMark{i} {{ Anchor: (Left: 16, Top: 13, Width: 56, Height: 56); Visible: false; {st(24, "#c9a25a", CENTER, MID, shrink(14))} }}
            Label #AdCardName{i} {{ Anchor: (Left: 86, Top: 10, Width: 246, Height: 22); {st(16, INK, MID, shrink(11))} }}
            Label #AdCardValue{i} {{ Anchor: (Right: 14, Top: 10, Width: 126, Height: 22); {st(14, "#e8d9b0", END, MID, shrink(9))} }}
            Label #AdCardMeta{i} {{ Anchor: (Left: 86, Top: 35, Right: 14, Height: 38); {st(12, GREY, "Wrap: true")} }}
          }}'''


def row(r):
    cards = "\n".join(card(r * 2 + c) for c in range(2))
    return f'''        Group #AdRow{r} {{
          Anchor: (Height: {CARD_H}, Bottom: 8);
          LayoutMode: Left;
          Visible: false;
{cards}
        }}'''


def fact_row(r):
    cells = []
    for c in range(2):
        i = r * 2 + c
        cells.append(f'''            Group #AdFact{i} {{
              Anchor: (Width: 184, Height: 48, Right: 6);
              Background: (TexturePath: "{S}ApTile.png", Border: 8);
              Label #AdFactK{i} {{ Anchor: (Left: 12, Top: 6, Right: 8, Height: 15); {st(11, GREY, MID, shrink(8))} }}
              Label #AdFactV{i} {{ Anchor: (Left: 12, Top: 22, Right: 8, Height: 20); {st(15, "#e8d9b0", MID, shrink(9))} }}
            }}''')
    return f'''          Group #AdFactRow{r} {{
            Anchor: (Height: 48, Bottom: 6);
            LayoutMode: Left;
            Visible: false;
{chr(10).join(cells)}
          }}'''


def note(i):
    return f'''          Group #AdNote{i} {{
            Anchor: (Top: 8);
            LayoutMode: Left;
            Visible: false;
            Group {{ Anchor: (Width: 16, Height: 18); Group {{ Anchor: (Left: 2, Top: 7, Width: 5, Height: 5); Background: #e8b34f(0.8); }} }}
            Group {{
              FlexWeight: 1;
              LayoutMode: Top;
              Label #AdNoteText{i} {{ {st(13, GREY, "Wrap: true")} }}
            }}
          }}'''


def field(n, kind):
    tag = "NumberField" if kind == "n" else "TextField"
    extra = "Format: (MaxDecimalPlaces: 0, Step: 1);" if kind == "n" else 'PlaceholderText: "";'
    return f'''        Group #AdField{n} {{
          Anchor: (Top: 8);
          LayoutMode: Top;
          Visible: false;
          Label #AdFieldLabel{n} {{ Anchor: (Height: 16); {st(12, GREY, MID, shrink(8))} }}
          $C.@{tag} #AdInput{n} {{
            @Anchor = Anchor(Top: 3);
            {extra}
          }}
        }}'''


def action(i):
    """Un geste par ligne : bouton d'or pour le premier, sombre pour les suivants ; version rouge pour les destructeurs."""
    lab = lambda c: f"LabelStyle: (FontSize: 14, TextColor: {c}, RenderBold: true, {CENTER}, {MID}, {shrink(9)})"
    tex, hov, c1, c2 = (("NavTabActive.png", "NavTabActive.png", "#1a1206", "#000000") if i == 0
                        else ("NavButton.png", "NavButtonHover.png", "#e9eef7", "#ffffff"))
    return f'''        TextButton #AdAct{i} {{
          Anchor: (Height: 36, Top: 6);
          Visible: false;
          Text: "Geste";
          Padding: (Horizontal: 12);
          Style: (Default: (Background: (TexturePath: "{S}{tex}", Border: 8), {lab(c1)}), Hovered: (Background: (TexturePath: "{S}{hov}", Border: 8), {lab(c2)}), Sounds: $C.@ButtonSounds);
        }}
        TextButton #AdActD{i} {{
          Anchor: (Height: 36, Top: 6);
          Visible: false;
          Text: "Geste";
          Padding: (Horizontal: 12);
          Style: (Default: (Background: (TexturePath: "{C}Destructive.png", Border: 12), {lab("#ffe3df")}), Hovered: (Background: (TexturePath: "{C}Destructive_Hovered.png", Border: 12), {lab("#ffffff")}), Sounds: $C.@ButtonsCancel);
        }}'''


def build():
    j = "\n".join
    ui = f'''$C = "../Common.ui";

// Fenetre /es admin (gui/AdminScreen). Genere par scripts/admin/gen_admin_ui.py : ne pas editer a la main.
Group {{
  LayoutMode: Middle;
  Background: #04060a(0.72);

  Group #AdPage {{
    Anchor: (Width: {W}, Height: {H});
    Background: (TexturePath: "{S}ApCard.png", Border: 12);

    // ---- categories ----
    Group {{ Anchor: (Left: 2, Top: 2, Width: {NAV_W}, Bottom: 2); Background: #05080e(0.62); }}
    Group {{ Anchor: (Left: {NAV_W + 2}, Top: 2, Width: 1, Bottom: 2); Background: #e8b34f(0.28); }}
    Label {{ Anchor: (Left: 26, Top: 26, Width: 200, Height: 18); Text: "Eldanior"; {st(13, GOLD, MID)} }}
    Label {{ Anchor: (Left: 26, Top: 46, Width: 200, Height: 32); Text: "Administration"; {st(23, INK, MID)} }}
{j(nav(i) for i in range(CATS))}
    Label #AdMe {{ Anchor: (Left: 26, Bottom: 104, Width: 196, Height: 20); {st(14, INK, MID, shrink(10))} }}
    Label #AdOnline {{ Anchor: (Left: 26, Bottom: 82, Width: 196, Height: 18); {st(12, GREY, MID, shrink(9))} }}
    TextButton #AdClose {{
      Anchor: (Left: 26, Bottom: 26, Width: 188, Height: 38);
      Text: "Fermer";
      Style: (Default: (Background: (TexturePath: "{S}NavButton.png", Border: 8), LabelStyle: (FontSize: 14, TextColor: #e9eef7, RenderBold: true, {CENTER}, {MID})), Hovered: (Background: (TexturePath: "{S}NavButtonHover.png", Border: 8), LabelStyle: (FontSize: 14, TextColor: #ffffff, RenderBold: true, {CENTER}, {MID})), Sounds: $C.@ButtonSounds);
    }}

    // ---- titre et recherche ----
    Label #AdSection {{ Anchor: (Left: {MAIN_L}, Top: 22, Width: 660, Height: 36); {st(27, INK, MID, shrink(16))} }}
    Label #AdQuote {{ Anchor: (Left: {MAIN_L}, Top: 60, Width: 660, Height: 22); {st(14, GREY, MID, shrink(10))} }}
    $C.@TextField #AdSearch {{
      @Anchor = Anchor(Left: {MAIN_L + MAIN_W - 300}, Top: 34, Width: 300);
      PlaceholderText: "Rechercher une carte...";
    }}

    // ---- chiffres ----
{j(stat(i) for i in range(4))}

    // ---- sous-vues (rangee cachee s'il n'y en a pas) puis cartes ----
    Label #AdEmpty {{ Anchor: (Left: {MAIN_L}, Top: 420, Width: {MAIN_W}, Height: 60); Visible: false; {st(17, GREY, CENTER, MID, "Wrap: true")} }}
    Group {{
      Anchor: (Left: {MAIN_L}, Top: 184, Width: {MAIN_W}, Height: {H - 184 - 24});
      LayoutMode: Top;
      Group #AdChipRow {{
        Anchor: (Height: 34, Bottom: 12);
        LayoutMode: Left;
        Visible: false;
{j(chip(i) for i in range(CHIPS))}
        Label #AdCount {{ FlexWeight: 1; {st(13, GREY, MID, shrink(9))} }}
      }}
      Group #AdList {{
        FlexWeight: 1;
        LayoutMode: TopScrolling;
        ScrollbarStyle: $C.@DefaultScrollbarStyle;
{j(row(r) for r in range(CARDS // 2))}
      }}
    }}

    // ---- fiche ----
    Group #AdDetail {{
      Anchor: (Left: {DET_L}, Top: 24, Width: {DET_W}, Height: {H - 48});
      Background: (TexturePath: "{S}PanelBody.png", Border: 8);
      LayoutMode: Top;
      Padding: (Left: 18, Right: 18, Top: 18, Bottom: 16);

      Group {{
        Anchor: (Height: 76);
        Group {{ Anchor: (Left: 0, Top: 0, Width: 76, Height: 76); Background: (TexturePath: "{S}ApTile.png", Border: 8); }}
        ItemIcon #AdEmblem {{ Anchor: (Left: 8, Top: 8, Width: 60, Height: 60); }}
        Label #AdEmblemMark {{ Anchor: (Left: 0, Top: 0, Width: 76, Height: 76); Visible: false; {st(34, GOLD, CENTER, MID, shrink(16))} }}
        Label #AdKicker {{ Anchor: (Left: 92, Top: 8, Right: 0, Height: 18); {st(12, "#c9a25a", MID, shrink(8))} }}
        Label #AdTitle {{ Anchor: (Left: 92, Top: 28, Right: 0, Height: 40); {st(24, INK, MID, shrink(13))} }}
      }}
      Label #AdTagline {{ Anchor: (Top: 12); {st(14, "#d9c08a", "Wrap: true")} }}
      Group {{ Anchor: (Height: 1, Top: 12, Bottom: 12); Background: #e8b34f(0.35); }}

      Group #AdBody {{
        FlexWeight: 1;
        LayoutMode: TopScrolling;
        ScrollbarStyle: $C.@DefaultScrollbarStyle;
{j(fact_row(r) for r in range(FACTS // 2))}
        Label #AdText {{ Anchor: (Top: 4); {st(14, "#c3ccdb", "Wrap: true")} }}
{j(note(i) for i in range(NOTES))}
      }}

{j([field(0, "n"), field(1, "n"), field(4, "n"), field(2, "t"), field(3, "t")])}
      Group #AdStatusBox {{
        Anchor: (Top: 10, Height: 42);
        Visible: false;
        Background: #05080e(0.7);
        Group #AdStatusBar {{ Anchor: (Left: 0, Top: 0, Width: 4, Bottom: 0); Background: #00e7b6; }}
        Label #AdStatus {{ Anchor: (Left: 14, Top: 0, Right: 8, Bottom: 0); {st(13, "#00e7b6", MID, "Wrap: true")} }}
      }}
      Group {{ Anchor: (Height: 4); }}
{j(action(i) for i in range(ACTIONS))}
    }}
  }}
}}
'''
    assert ui.count("{") == ui.count("}"), "accolades non equilibrees"
    assert not re.findall(r"#Ad[A-Za-z0-9]*_", ui), "identifiants avec tiret bas"
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(ui)
    print("ecrit", os.path.normpath(OUT), len(ui) // 1024, "Ko")


if __name__ == "__main__":
    build()
