"""Fenetre des PNJ Artisans (Common/UI/Custom/Npc/Atelier.ui), pilotee par ateliers/AtelierPage.java.

Demande du 2026-12-06 (captures d'un autre serveur, analyse dans docs/plan-metiers-artisans.md) : une fenetre par atelier
(Scierie, Fonderie, Forge, Cuisine, Tannerie, Sellerie, Metier a tisser, Couture), habillee comme la fenetre Chapitres :
  - bandeau du metier : embleme, niveau, nom, barre d'XP ; prochain deblocage ; bouton Maitrise ;
  - ligne d'aide ;
  - a gauche : onglets (1 large ou 3 etroits), recherche, filtre, categories repliables et tuiles de recettes ;
  - au centre : la recette choisie (icone, nom et niveau, etat, raretes, materiaux requis, quantite, infos, Fabriquer) ou la
    maitrise des 5 metiers ;
  - a droite : bonus possibles (rarete, phase 4) puis « Vos materiaux » (grille) ;
  - en bas : la zone de fabrication (3 emplacements) : lots en cours des ateliers a temps, dernieres fabrications des autres ;
  - par-dessus : la fenetre « Fabrication terminee » (2026-12-06, captures « Craft complete ») : objet, rarete sur une piste de
    6 crans, bonus tires (possible / obtenu), XP gagnee, bouton Continuer.

Pas de nouvelle image (atlas presque plein) : textures de ../Quest/, barre de ../Familier/FamBarXp.png.
Doit correspondre a ateliers/AtelierPage.java (TABS, CATS, TILES, PER_ROW, MATS, RARITIES, BONUS, QUEUE).
Usage : python3 scripts/ateliers/gen_atelier_ui.py [src/main/resources]
"""
import os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main", "resources")
OUT = os.path.join(RES, "Common", "UI", "Custom", "Npc")
Q = "../Quest/"
BAR = "../Familier/FamBarXp.png"

TABS, CATS, TILES, PER_ROW, MATS, RARITIES, BONUS, QUEUE = 6, 10, 40, 5, 6, 6, 7, 3
PROFS = 12           # cartes du panneau Maitrise (ateliers/Profession : 11 metiers)
MD_ROWS = 6          # lignes de la fenetre « Fabrication terminee »
RARITY = ["Commun", "Rare", "Épique", "Unique", "Légendaire", "Divin"]
RARITY_COLOR = ["#c9d4e0", "#4fa3ff", "#b36bff", "#ff8c3a", "#ffd54a", "#ff4f6e"]   # = CraftBonuses.RARITY_COLOR
TAB_ROW = 56         # hauteur d'une rangee d'onglets (2 rangees de 3)

GOLD, TAGLINE, TEXT2, HEAD, BODY, CREAM = "#f2c45e", "#C58643", "#77879D", "#C4CEDC", "#b8c2d0", "#f2e6c8"
PANEL = "#0b0b12(0.55)"
FRAME = f'(TexturePath: "{Q}QHudPatch.png", Border: 16)'
SLOT = f'(TexturePath: "{Q}ChapSlot.png", Border: 23)'

LEFT_L, LEFT_W = 110, 470
MID_L, MID_W = 620, 780
RIGHT_L, RIGHT_W = 1440, 380
BODY_T = 310
TILE = 86


def sel_frame(name, w, h, color=GOLD, t=2):
    """Cadre de selection (4 traits) dans un groupe cache."""
    sides = [("T", f"Left: 0, Top: 0, Width: {w}, Height: {t}"), ("B", f"Left: 0, Top: {h - t}, Width: {w}, Height: {t}"),
             ("L", f"Left: 0, Top: 0, Width: {t}, Height: {h}"), ("R", f"Left: {w - t}, Top: 0, Width: {t}, Height: {h}")]
    inner = "\n".join(f"        Group {{ Anchor: ({a}); Background: {color}; }}" for _, a in sides)
    return f'''      Group #{name} {{
        Anchor: (Left: 0, Top: 0, Width: {w}, Height: {h});
        Visible: false;
        Group {{ Anchor: (Left: {t}, Top: {t}, Width: {w - 2 * t}, Height: {h - 2 * t}); Background: #f2c45e(0.08); }}
{inner}
      }}'''


def tab_button(name, x, w, suffix, top=None):
    top = BODY_T if top is None else top
    return f'''    Button #{name} {{
      Anchor: (Left: {x}, Top: {top}, Width: {w}, Height: 52);
      Visible: false;
      Style: (Default: (Background: {FRAME}), Hovered: (Background: {SLOT}), Pressed: (Background: {SLOT}), Sounds: $C.@ButtonSounds);
{sel_frame("AtTabSel" + suffix, w, 52)}
      ItemIcon #AtTabIcon{suffix} {{ Anchor: (Left: 12, Top: 10, Width: 32, Height: 32); }}
      Label #AtTabText{suffix} {{
        Anchor: (Left: 52, Top: 0, Width: {w - 60}, Height: 52);
        Style: (FontSize: 15, RenderBold: true, RenderUppercase: true, TextColor: {BODY}, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
      }}
    }}'''


def tile(c, k):
    n = f"{c}x{k}"
    return f'''            Button #AtTile{n} {{
              Anchor: (Width: {TILE}, Height: {TILE}, Right: 6);
              Visible: false;
              Style: (Default: (Background: {SLOT}), Hovered: (Background: {FRAME}), Pressed: (Background: {SLOT}), Sounds: $C.@ButtonSounds);
              ItemIcon #AtTileIcon{n} {{ Anchor: (Left: 15, Top: 8, Width: 56, Height: 56); }}
              Group #AtTileDim{n} {{ Anchor: (Left: 3, Top: 3, Width: {TILE - 6}, Height: {TILE - 6}); Background: #0b0b12(0.6); Visible: false; }}
              Label #AtTileLvl{n} {{
                Anchor: (Left: 2, Top: {TILE - 24}, Width: {TILE - 4}, Height: 20);
                Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, TextColor: #e05c6e, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8);
              }}
{sel_frame("AtTileSel" + n, TILE, TILE)}
            }}'''


def category(c):
    rows = []
    for r in range(TILES // PER_ROW):
        tiles = "\n".join(tile(c, r * PER_ROW + k) for k in range(PER_ROW))
        rows.append(f'''          Group #AtRow{c}x{r} {{
            Anchor: (Top: 6, Height: {TILE});
            LayoutMode: Left;
            Visible: false;
{tiles}
          }}''')
    return f'''        Button #AtCat{c} {{
          Anchor: (Top: 8, Height: 46);
          Visible: false;
          Style: (Default: (Background: {FRAME}), Hovered: (Background: {SLOT}), Pressed: (Background: {SLOT}), Sounds: $C.@ButtonSounds);
          Label #AtCatName{c} {{
            Anchor: (Left: 16, Top: 0, Width: 320, Height: 46);
            Style: (FontSize: 16, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
          }}
          Label #AtCatCount{c} {{
            Anchor: (Left: 330, Top: 0, Width: 70, Height: 46);
            Style: (FontSize: 16, RenderBold: true, TextColor: {BODY}, HorizontalAlignment: End, VerticalAlignment: Center);
          }}
          Label #AtCatArrow{c} {{
            Anchor: (Left: 410, Top: 0, Width: 30, Height: 46);
            Style: (FontSize: 18, RenderBold: true, TextColor: {BODY}, HorizontalAlignment: Center, VerticalAlignment: Center);
          }}
        }}
        Group #AtCatBody{c} {{
          LayoutMode: Top;
          Visible: false;
{chr(10).join(rows)}
        }}'''


def material(i):
    """Carte d'un materiau requis ; i = "Coin" : l'argent de l'artisan (2026-12-06, a cote des materiaux)."""
    w = 108
    return f'''          Group #AtMat{i} {{
            Anchor: (Width: {w}, Height: 146);
            Visible: false;
            Group {{ Anchor: (Left: {(w - 72) // 2}, Top: 0, Width: 72, Height: 72); Background: {SLOT}; }}
            Group #AtMatBad{i} {{ Anchor: (Left: {(w - 72) // 2}, Top: 0, Width: 72, Height: 72); Background: #cc3361(0.22); Visible: false; }}
            ItemIcon #AtMatIcon{i} {{ Anchor: (Left: {(w - 56) // 2}, Top: 8, Width: 56, Height: 56); }}
            Label #AtMatQty{i} {{
              Anchor: (Left: 0, Top: 76, Width: {w}, Height: 24);
              Style: (FontSize: 16, RenderBold: true, TextColor: #ffffff, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
            }}
            Label #AtMatName{i} {{
              Anchor: (Left: 0, Top: 100, Width: {w}, Height: 42);
              Style: (FontSize: 12, RenderBold: true, TextColor: {BODY}, HorizontalAlignment: Center, Wrap: true, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8);
            }}
          }}'''


def rarity(i):
    return f'''          Group #AtRar{i} {{
            Anchor: (Width: 128, Height: 54);
            Label #AtRarV{i} {{
              Anchor: (Left: 0, Top: 0, Width: 128, Height: 30);
              Style: (FontSize: 21, RenderBold: true, TextColor: #c9d4e0, HorizontalAlignment: Center, VerticalAlignment: Center);
            }}
            Label #AtRarN{i} {{
              Anchor: (Left: 0, Top: 30, Width: 128, Height: 20);
              Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, TextColor: #c9d4e0, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8);
            }}
          }}'''


BN_STEP = 42


def bonus(i):
    """Carte d'un bonus possible (2026-12-06, affichage revu) : nom, fourchette a droite, effet en dessous."""
    y = 58 + i * BN_STEP                    # 7 cartes (2026-12-06 : + la carte des protections), un peu resserrees
    return f'''        Group #AtBn{i} {{
          Anchor: (Left: 0, Top: {y}, Width: {RIGHT_W}, Height: 40);
          Visible: false;
          Background: #ffffff(0.04);
          Group {{ Anchor: (Left: 0, Top: 0, Width: 3, Height: 40); Background: {GOLD}; }}
          Label #AtBnN{i} {{
            Anchor: (Left: 14, Top: 1, Width: 200, Height: 22);
            Style: (FontSize: 15, RenderBold: true, TextColor: #f2e6c8, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
          }}
          Label #AtBnV{i} {{
            Anchor: (Left: 214, Top: 1, Width: {RIGHT_W - 226}, Height: 22);
            Style: (FontSize: 15, RenderBold: true, TextColor: #7fc4ff, HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
          }}
          Label #AtBnD{i} {{
            Anchor: (Left: 14, Top: 21, Width: {RIGHT_W - 26}, Height: 18);
            Style: (FontSize: 12, RenderBold: true, TextColor: {TEXT2}, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8);
          }}
        }}'''


def mastery_row(i):
    """Carte d'un metier du panneau Maitrise : 3 colonnes de 4 (niveau, barre d'XP, XP, avantages du niveau)."""
    w, h = 252, 136
    x = (i % 3) * (w + 12)
    y = 56 + (i // 3) * (h + 8)
    return f'''      Group #AtMs{i} {{
        Anchor: (Left: {x}, Top: {y}, Width: {w}, Height: {h});
        Background: {FRAME};
        Group {{ Anchor: (Left: 8, Top: 8, Width: 56, Height: 56); Background: {SLOT}; }}
        ItemIcon #AtMsIcon{i} {{ Anchor: (Left: 14, Top: 14, Width: 44, Height: 44); }}
        Label #AtMsName{i} {{
          Anchor: (Left: 74, Top: 8, Width: {w - 84}, Height: 26);
          Style: (FontName: "Secondary", FontSize: 17, RenderBold: true, RenderUppercase: true, TextColor: {CREAM}, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11);
        }}
        Label #AtMsLvl{i} {{
          Anchor: (Left: 74, Top: 36, Width: {w - 84}, Height: 22);
          Style: (FontSize: 14, RenderBold: true, TextColor: {GOLD}, VerticalAlignment: Center);
        }}
        Group {{
          Anchor: (Left: 10, Top: 70, Width: {w - 20}, Height: 8);
          Background: #11131a;
          ProgressBar #AtMsBar{i} {{ Anchor: (Left: 0, Top: 0, Width: {w - 20}, Height: 8); BarTexturePath: "{BAR}"; Value: 0.0; }}
        }}
        Label #AtMsXp{i} {{
          Anchor: (Left: 10, Top: 80, Width: {w - 20}, Height: 18);
          Style: (FontSize: 12, RenderBold: true, TextColor: {TEXT2}, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
        }}
        Label #AtMsPerk{i} {{
          Anchor: (Left: 10, Top: 98, Width: {w - 20}, Height: 34);
          Style: (FontSize: 12, RenderBold: true, TextColor: {BODY}, VerticalAlignment: Center, Wrap: true, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
        }}
      }}'''


def job(i):
    w = 554
    x = i * (w + 19)
    return f'''    Button #AtJob{i} {{
      Anchor: (Left: {x}, Top: 0, Width: {w}, Height: 60);
      Style: (Default: (Background: {FRAME}), Hovered: (Background: {SLOT}), Pressed: (Background: {SLOT}), Sounds: $C.@ButtonSounds);
      Group {{ Anchor: (Left: 8, Top: 6, Width: 48, Height: 48); Background: {SLOT}; }}
      ItemIcon #AtJobIcon{i} {{ Anchor: (Left: 12, Top: 10, Width: 40, Height: 40); }}
      Label #AtJobText{i} {{
        Anchor: (Left: 70, Top: 4, Width: {w - 84}, Height: 28);
        Style: (FontSize: 15, RenderBold: true, TextColor: {BODY}, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
      }}
      Label #AtJobSub{i} {{
        Anchor: (Left: 70, Top: 30, Width: {w - 84}, Height: 24);
        Style: (FontSize: 13, RenderBold: true, TextColor: {TEXT2}, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
      }}
      Group #AtJobBarBox{i} {{
        Anchor: (Left: 70, Top: 46, Width: {w - 84}, Height: 6);
        Background: #11131a;
        Visible: false;
        ProgressBar #AtJobBar{i} {{ Anchor: (Left: 0, Top: 0, Width: {w - 84}, Height: 6); BarTexturePath: "{BAR}"; Value: 0.0; }}
      }}
    }}'''


def modal():
    """Fenetre « Fabrication terminee » (captures « Craft complete », 2026-12-06), au-dessus de tout."""
    W, H, L, T = 700, 820, 610, 130
    cx = W // 2
    gap = 96
    x0 = cx - gap * 5 // 2
    track = [f'''      Group {{ Anchor: (Left: {x0}, Top: 309, Width: {gap * 5}, Height: 4); Background: #2a2a3a; }}''']
    for i in range(RARITIES - 1):
        track.append(f'''      Group #AtMdSeg{i} {{ Anchor: (Left: {x0 + i * gap}, Top: 309, Width: {gap}, Height: 4); Background: {GOLD}; Visible: false; }}''')
    for i in range(RARITIES):
        x = x0 + i * gap
        track.append(f'''      Group {{ Anchor: (Left: {x - 13}, Top: 298, Width: 26, Height: 26); Background: #3a3a4c; }}
      Group {{ Anchor: (Left: {x - 10}, Top: 301, Width: 20, Height: 20); Background: #15151f; }}
      Group #AtMdNode{i} {{ Anchor: (Left: {x - 9}, Top: 302, Width: 18, Height: 18); Background: {RARITY_COLOR[i]}; Visible: false; }}
      Group #AtMdRing{i} {{
        Anchor: (Left: {x - 18}, Top: 293, Width: 36, Height: 36);
        Visible: false;
        Group {{ Anchor: (Left: 0, Top: 0, Width: 36, Height: 2); Background: #ffffff; }}
        Group {{ Anchor: (Left: 0, Top: 34, Width: 36, Height: 2); Background: #ffffff; }}
        Group {{ Anchor: (Left: 0, Top: 0, Width: 2, Height: 36); Background: #ffffff; }}
        Group {{ Anchor: (Left: 34, Top: 0, Width: 2, Height: 36); Background: #ffffff; }}
      }}
      Label {{
        Anchor: (Left: {x - 48}, Top: 330, Width: 96, Height: 18);
        Text: "{RARITY[i]}";
        Style: (FontSize: 11, RenderBold: true, RenderUppercase: true, TextColor: {RARITY_COLOR[i]}, HorizontalAlignment: Center, VerticalAlignment: Center);
      }}''')
    rows = []
    for i in range(MD_ROWS):
        y = 492 + i * 34
        rows.append(f'''      Group #AtMdRow{i} {{
        Anchor: (Left: 30, Top: {y}, Width: {W - 60}, Height: 32);
        Visible: false;
        Background: #ffffff({"0.05" if i % 2 == 0 else "0.02"});
        Label #AtMdBn{i} {{
          Anchor: (Left: 12, Top: 0, Width: 300, Height: 32);
          Style: (FontSize: 15, RenderBold: true, TextColor: #f2e6c8, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
        }}
        Label #AtMdBr{i} {{
          Anchor: (Left: 310, Top: 0, Width: 170, Height: 32);
          Style: (FontSize: 14, RenderBold: true, TextColor: {TEXT2}, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
        }}
        Label #AtMdBv{i} {{
          Anchor: (Left: 480, Top: 0, Width: 150, Height: 32);
          Style: (FontSize: 15, RenderBold: true, TextColor: #3fbf6a, HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
        }}
      }}''')
    nl = "\n"
    return f'''    // ---- fenetre « Fabrication terminee » ----
    Group #AtModal {{
      Anchor: (Left: 0, Top: 0, Width: 1920, Height: 1080);
      Visible: false;
      // fond assombri en fondu (gui/UiFx.SHADE_IN joue dans #AtFxShade) ; le bouton par-dessus, transparent, ferme tout
      Group #AtFxShade {{ Anchor: (Left: 0, Top: 0, Width: 1920, Height: 1080); }}
      Button #AtMdShade {{
        Anchor: (Left: 0, Top: 0, Width: 1920, Height: 1080);
        Style: (Default: (Background: #05050a(0.0)), Hovered: (Background: #05050a(0.0)), Pressed: (Background: #05050a(0.0)));
      }}
      Group #AtMdPanel {{
      Anchor: (Left: {L}, Top: {T}, Width: {W}, Height: {H});
      Group {{ Anchor: (Left: 0, Top: 0, Width: {W}, Height: {H}); Background: #0d0d16(0.97); }}
      Group {{ Anchor: (Left: 0, Top: 0, Width: {W}, Height: {H}); Background: {FRAME}; }}
      Label {{
        Anchor: (Left: 0, Top: 18, Width: {W}, Height: 36);
        Text: "Fabrication terminée";
        Style: (FontName: "Secondary", FontSize: 24, RenderBold: true, RenderUppercase: true, TextColor: {CREAM}, HorizontalAlignment: Center, VerticalAlignment: Center);
      }}
      Label #AtMdStep {{
        Anchor: (Left: 30, Top: 18, Width: 170, Height: 36);
        Style: (FontSize: 14, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, VerticalAlignment: Center);
      }}
      Group {{ Anchor: (Left: {W - 64}, Top: 16, Width: 44, Height: 36);
        $C.@SmallSecondaryTextButton #AtMdX {{ @Anchor = Anchor(Left: 0, Top: 0, Width: 44); Text: "X"; }}
      }}
      Group {{ Anchor: (Left: 40, Top: 66, Width: {W - 80}, Height: 1); Background: #c58643(0.45); }}
      Group {{ Anchor: (Left: {cx - 75}, Top: 80, Width: 150, Height: 150); Background: (TexturePath: "{Q}ChapEmblemFrame.png"); }}
      Group {{ Anchor: (Left: {cx - 50}, Top: 105, Width: 100, Height: 100); Background: (TexturePath: "{Q}ChapEmblemBack.png"); }}
      ItemIcon #AtMdIcon {{ Anchor: (Left: {cx - 41}, Top: 114, Width: 82, Height: 82); }}
      Group #AtFxShine {{ Anchor: (Left: {cx - 50}, Top: 105, Width: 100, Height: 100); }}
      Label #AtMdQty {{
        Anchor: (Left: {cx + 40}, Top: 196, Width: 100, Height: 28);
        Style: (FontSize: 20, RenderBold: true, TextColor: #ffffff, VerticalAlignment: Center);
      }}
      Label #AtMdRar {{
        Anchor: (Left: 0, Top: 238, Width: {W}, Height: 46);
        Style: (FontName: "Secondary", FontSize: 32, RenderBold: true, RenderUppercase: true, TextColor: #c9d4e0, HorizontalAlignment: Center, VerticalAlignment: Center);
      }}
      Group #AtMdTrack {{
        Anchor: (Left: 0, Top: 0, Width: {W}, Height: 352);
{nl.join(track)}
      }}
      Label #AtMdName {{
        Anchor: (Left: 20, Top: 358, Width: {W - 40}, Height: 34);
        Style: (FontName: "Secondary", FontSize: 22, RenderBold: true, TextColor: {CREAM}, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 12);
      }}
      Label #AtMdFlavor {{
        Anchor: (Left: 20, Top: 392, Width: {W - 40}, Height: 24);
        Style: (FontSize: 15, RenderBold: true, TextColor: {TEXT2}, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
      }}
      Label #AtMdCount {{
        Anchor: (Left: 30, Top: 430, Width: {W - 60}, Height: 26);
        Style: (FontSize: 15, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, VerticalAlignment: Center);
      }}
      Group #AtMdHead {{
        Anchor: (Left: 30, Top: 460, Width: {W - 60}, Height: 28);
        Background: #c58643(0.18);
        Label #AtMdH0 {{ Anchor: (Left: 12, Top: 0, Width: 290, Height: 28); Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, VerticalAlignment: Center); }}
        Label #AtMdH1 {{ Anchor: (Left: 310, Top: 0, Width: 170, Height: 28); Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, HorizontalAlignment: Center, VerticalAlignment: Center); }}
        Label #AtMdH2 {{ Anchor: (Left: 480, Top: 0, Width: 150, Height: 28); Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, HorizontalAlignment: End, VerticalAlignment: Center); }}
      }}
{nl.join(rows)}
      Group #AtMdXpBox {{ Anchor: (Left: {cx - 90}, Top: 702, Width: 180, Height: 32); Background: #2f8f4e(0.30);
        Label #AtMdXp {{
          Anchor: (Left: 0, Top: 0, Width: 180, Height: 32);
          Style: (FontSize: 17, RenderBold: true, TextColor: #5fe08a, HorizontalAlignment: Center, VerticalAlignment: Center);
        }}
      }}
      Label #AtMdLvl {{
        Anchor: (Left: 20, Top: 736, Width: {W - 40}, Height: 20);
        Style: (FontSize: 14, RenderBold: true, TextColor: {GOLD}, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
      }}
      Button #AtMdOk {{
        Anchor: (Left: {cx - 130}, Top: 760, Width: 260, Height: 46);
        Style: (Default: (Background: #c99a3e), Hovered: (Background: #e2b552), Pressed: (Background: #a9802f), Sounds: $C.@ButtonSounds);
        Label #AtMdOkText {{
          Anchor: (Left: 0, Top: 0, Width: 260, Height: 46);
          Text: "Continuer";
          Style: (FontSize: 18, RenderBold: true, RenderUppercase: true, TextColor: #2a1d0c, HorizontalAlignment: Center, VerticalAlignment: Center);
        }}
      }}
      // fondu du panneau a chaque objet (gui/UiFx.FADE_PANEL)
      Group #AtFxPanel {{ Anchor: (Left: 0, Top: 0, Width: {W}, Height: {H}); }}
      }}
    }}'''


def check_ui(ui):
    assert "{{" not in ui and "}}" not in ui, "accolades doublees"
    assert ui.count("{") == ui.count("}"), "accolades non equilibrees"
    bad = re.findall(r"#[A-Za-z0-9]*_\w*", ui)
    assert not bad, "identifiants avec tiret bas : %s" % bad[:3]
    ids = re.findall(r"#([A-Za-z][A-Za-z0-9]*) \{", ui)
    dup = {i for i in ids if ids.count(i) > 1}
    assert not dup, "identifiants en double : %s" % sorted(dup)[:5]


def build():
    narrow = (LEFT_W - 2 * 10) // 3
    tabs = "\n".join([tab_button("AtTabOne", LEFT_L, LEFT_W, "One")]
                     + [tab_button(f"AtTab{i}", LEFT_L + (i % 3) * (narrow + 10), narrow, str(i), BODY_T + (i // 3) * TAB_ROW)
                        for i in range(TABS)])
    cats = "\n".join(category(c) for c in range(CATS))
    mats = "\n".join([material(i) for i in range(MATS)] + [material("Coin")])
    rars = "\n".join(rarity(i) for i in range(RARITIES))
    bonuses = "\n".join(bonus(i) for i in range(BONUS))
    mastery = "\n".join(mastery_row(i) for i in range(PROFS))
    jobs = "\n".join(job(i) for i in range(QUEUE))
    cx = MID_W // 2
    ui = f'''$C = "../Common.ui";

// Ateliers des PNJ Artisans (ateliers/AtelierPage). Genere par scripts/ateliers/gen_atelier_ui.py : ne pas modifier a la main.
Group {{
  LayoutMode: Middle;
  Background: (TexturePath: "{Q}ChapBackground.png");

  Group #AtRoot {{
    Anchor: (Width: 1920, Height: 1080);

    // ---- fond ----
    Group {{ Anchor: (Left: 0, Top: 0, Width: 1920, Height: 1080); Background: (TexturePath: "{Q}ChapShards.png"); }}
    Group {{ Anchor: (Left: 80, Top: 22, Width: 1760, Height: 1036); Background: {PANEL}; }}
    Group {{ Anchor: (Left: 80, Top: 22, Width: 1760, Height: 1036); Background: {FRAME}; }}
    Label #AtTitle {{
      Anchor: (Left: 80, Top: 30, Width: 1760, Height: 34);
      Style: (FontName: "Secondary", FontSize: 22, RenderBold: true, RenderUppercase: true, TextColor: {HEAD}, HorizontalAlignment: Center, VerticalAlignment: Center);
    }}
    Group {{ Anchor: (Left: 1772, Top: 30, Width: 52, Height: 36);
      $C.@SmallSecondaryTextButton #AtClose {{ @Anchor = Anchor(Left: 0, Top: 0, Width: 52); Text: "X"; }}
    }}

    // ---- bandeau du metier ----
    Group {{ Anchor: (Left: {LEFT_L}, Top: 72, Width: 1700, Height: 176); Background: #c58643(0.10); }}
    Group {{ Anchor: (Left: {LEFT_L}, Top: 72, Width: 1700, Height: 176); Background: {FRAME}; }}
    Group {{ Anchor: (Left: 126, Top: 78, Width: 150, Height: 150); Background: (TexturePath: "{Q}ChapEmblemFrame.png"); }}
    Group {{ Anchor: (Left: 151, Top: 103, Width: 100, Height: 100); Background: (TexturePath: "{Q}ChapEmblemBack.png"); }}
    ItemIcon #AtEmblem {{ Anchor: (Left: 163, Top: 115, Width: 76, Height: 76); }}
    Group {{ Anchor: (Left: 136, Top: 212, Width: 130, Height: 28); Background: {GOLD};
      Label #AtLevel {{
        Anchor: (Left: 0, Top: 0, Width: 130, Height: 28);
        Style: (FontSize: 15, RenderBold: true, RenderUppercase: true, TextColor: #2a1d0c, HorizontalAlignment: Center, VerticalAlignment: Center);
      }}
    }}
    Group {{ Anchor: (Left: 300, Top: 84, Width: 112, Height: 24); Background: #c58643(0.30);
      Label {{
        Anchor: (Left: 0, Top: 0, Width: 112, Height: 24);
        Text: "Artisanat";
        Style: (FontSize: 13, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, HorizontalAlignment: Center, VerticalAlignment: Center);
      }}
    }}
    Label #AtProf {{
      Anchor: (Left: 300, Top: 110, Width: 680, Height: 52);
      Style: (FontName: "Secondary", FontSize: 38, RenderBold: true, RenderUppercase: true, TextColor: {CREAM}, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 20);
    }}
    Label #AtProgLabel {{
      Anchor: (Left: 300, Top: 166, Width: 420, Height: 24);
      Style: (FontSize: 16, RenderBold: true, TextColor: #b9a27a, VerticalAlignment: Center);
    }}
    Label #AtXp {{
      Anchor: (Left: 700, Top: 166, Width: 280, Height: 24);
      Style: (FontSize: 18, RenderBold: true, TextColor: #ffffff, HorizontalAlignment: End, VerticalAlignment: Center);
    }}
    Group {{
      Anchor: (Left: 300, Top: 198, Width: 680, Height: 12);
      Background: #11131a;
      ProgressBar #AtXpBar {{ Anchor: (Left: 0, Top: 0, Width: 680, Height: 12); BarTexturePath: "{BAR}"; Value: 0.0; }}
    }}
    Label #AtXpGain {{
      Anchor: (Left: 300, Top: 214, Width: 680, Height: 24);
      Style: (FontSize: 15, RenderBold: true, TextColor: #5fe08a, HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
    }}
    Group {{ Anchor: (Left: 1010, Top: 90, Width: 1, Height: 140); Background: #c58643(0.4); }}
    Label {{
      Anchor: (Left: 1040, Top: 88, Width: 300, Height: 24);
      Text: "Prochain déblocage";
      Style: (FontSize: 15, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, VerticalAlignment: Center);
    }}
    Label #AtNextMore {{
      Anchor: (Left: 1340, Top: 88, Width: 180, Height: 24);
      Style: (FontSize: 14, RenderBold: true, TextColor: {TEXT2}, HorizontalAlignment: End, VerticalAlignment: Center);
    }}
    Group {{ Anchor: (Left: 1040, Top: 124, Width: 84, Height: 84); Background: {SLOT}; }}
    ItemIcon #AtNextIcon {{ Anchor: (Left: 1050, Top: 134, Width: 64, Height: 64); }}
    Label #AtNextName {{
      Anchor: (Left: 1140, Top: 134, Width: 380, Height: 30);
      Style: (FontSize: 18, RenderBold: true, TextColor: #ffffff, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11);
    }}
    Label #AtNextLvl {{
      Anchor: (Left: 1140, Top: 166, Width: 380, Height: 28);
      Style: (FontSize: 16, RenderBold: true, TextColor: {TEXT2}, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
    }}
    Group {{ Anchor: (Left: 1540, Top: 90, Width: 1, Height: 140); Background: #c58643(0.4); }}
    Group {{ Anchor: (Left: 1570, Top: 136, Width: 220, Height: 48);
      $C.@SecondaryTextButton #AtMastery {{ @Anchor = Anchor(Left: 0, Top: 0, Width: 220); Text: "Maîtrise"; }}
    }}

    // ---- ligne d'aide ----
    Group {{ Anchor: (Left: 460, Top: 258, Width: 1000, Height: 38); Background: {FRAME}; }}
    Label #AtHint {{
      Anchor: (Left: 480, Top: 258, Width: 960, Height: 38);
      Style: (FontSize: 15, RenderBold: true, TextColor: {BODY}, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
    }}

    // ---- colonne de gauche : onglets, recherche, categories ----
{tabs}
    Group {{
      Anchor: (Left: {LEFT_L}, Top: {BODY_T + 62 + TAB_ROW}, Width: {LEFT_W}, Height: 44);
      LayoutMode: Left;
      $C.@TextField #AtSearch {{
        Anchor: (Width: 300, Height: 44);
        PlaceholderText: "Rechercher une recette...";
      }}
      Group {{ Anchor: (Width: 10); }}
      $C.@SmallSecondaryTextButton #AtFilter {{ @Anchor = Anchor(Width: 160); Text: "Toutes"; }}
    }}
    Group #AtList {{
      Anchor: (Left: {LEFT_L}, Top: {BODY_T + 114 + TAB_ROW}, Width: {LEFT_W + 14}, Height: {950 - BODY_T - 114 - TAB_ROW});
      LayoutMode: TopScrolling;
      ScrollbarStyle: $C.@DefaultScrollbarStyle;
      Padding: (Right: 14);
{cats}
      Label #AtListEmpty {{
        Anchor: (Top: 20, Height: 60);
        Visible: false;
        Style: (FontSize: 15, RenderBold: true, TextColor: {TEXT2}, HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true);
      }}
    }}
    Group {{ Anchor: (Left: {MID_L - 16}, Top: {BODY_T}, Width: 1, Height: 640); Background: #48455c; }}
    Group {{ Anchor: (Left: {MID_L + MID_W + 16}, Top: {BODY_T}, Width: 1, Height: 640); Background: #48455c; }}

    // ---- centre : rien de choisi ----
    Label #AtEmpty {{
      Anchor: (Left: {MID_L}, Top: 560, Width: {MID_W}, Height: 60);
      Style: (FontSize: 18, RenderBold: true, TextColor: #8fb4e8, HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true);
    }}

    // ---- centre : la recette ----
    Group #AtDetail {{
      Anchor: (Left: {MID_L}, Top: {BODY_T}, Width: {MID_W}, Height: 640);
      Visible: false;
      Group {{ Anchor: (Left: {cx - 75}, Top: 0, Width: 150, Height: 150); Background: (TexturePath: "{Q}ChapEmblemFrame.png"); }}
      Group {{ Anchor: (Left: {cx - 50}, Top: 25, Width: 100, Height: 100); Background: (TexturePath: "{Q}ChapEmblemBack.png"); }}
      ItemIcon #AtBig {{ Anchor: (Left: {cx - 42}, Top: 33, Width: 84, Height: 84); }}
      Label #AtName {{
        Anchor: (Left: 0, Top: 150, Width: {MID_W}, Height: 40);
        Style: (FontName: "Secondary", FontSize: 30, RenderBold: true, TextColor: {CREAM}, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 16);
      }}
      Label #AtState {{
        Anchor: (Left: 0, Top: 190, Width: {MID_W}, Height: 24);
        Style: (FontSize: 17, RenderBold: true, TextColor: #e05c6e, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
      }}
      Label #AtState2 {{
        Anchor: (Left: 0, Top: 214, Width: {MID_W}, Height: 22);
        Style: (FontSize: 14, RenderBold: true, TextColor: {BODY}, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
      }}
      Group #AtRarRow {{
        Anchor: (Left: 0, Top: 240, Width: {MID_W}, Height: 54);
        LayoutMode: Center;
        Visible: false;
{rars}
      }}
      Label {{
        Anchor: (Left: 0, Top: 298, Width: {MID_W}, Height: 26);
        Text: "Matériaux requis";
        Style: (FontSize: 15, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, HorizontalAlignment: Center, VerticalAlignment: Center);
      }}
      Group {{
        Anchor: (Left: 0, Top: 326, Width: {MID_W}, Height: 148);
        LayoutMode: Center;
{mats}
      }}
      Group {{
        Anchor: (Left: 0, Top: 478, Width: {MID_W}, Height: 44);
        LayoutMode: Center;
        $C.@SmallSecondaryTextButton #AtQMinus {{ @Anchor = Anchor(Width: 48, Right: 4); Text: "-"; }}
        Group {{
          Anchor: (Width: 110, Height: 40);
          LayoutMode: Middle;
          Background: {FRAME};
          Label #AtQty {{
            Style: (FontSize: 18, RenderBold: true, TextColor: #ffffff, HorizontalAlignment: Center, VerticalAlignment: Center);
          }}
        }}
        $C.@SmallSecondaryTextButton #AtQPlus {{ @Anchor = Anchor(Width: 48, Left: 4); Text: "+"; }}
        $C.@SmallSecondaryTextButton #AtQFive {{ @Anchor = Anchor(Width: 70, Left: 14); Text: "x5"; }}
        $C.@SmallSecondaryTextButton #AtQTen {{ @Anchor = Anchor(Width: 70, Left: 6); Text: "x10"; }}
        $C.@SmallSecondaryTextButton #AtQMax {{ @Anchor = Anchor(Width: 80, Left: 6); Text: "Max"; }}
      }}
      Label #AtInfo {{
        Anchor: (Left: 0, Top: 528, Width: {MID_W}, Height: 26);
        Style: (FontSize: 15, RenderBold: true, TextColor: #e8a93b, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
      }}
      Button #AtCraft {{
        Anchor: (Left: {cx - 210}, Top: 560, Width: 420, Height: 52);
        Style: (Default: (Background: #c99a3e), Hovered: (Background: #e2b552), Pressed: (Background: #a9802f), Sounds: $C.@ButtonSounds);
        Label #AtCraftText {{
          Anchor: (Left: 0, Top: 0, Width: 420, Height: 52);
          Style: (FontSize: 19, RenderBold: true, RenderUppercase: true, TextColor: #2a1d0c, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11);
        }}
        Group #AtCraftOff {{ Anchor: (Left: 0, Top: 0, Width: 420, Height: 52); Background: #1a1a24(0.62); Visible: false; }}
      }}
      Label #AtMsg {{
        Anchor: (Left: 0, Top: 616, Width: {MID_W}, Height: 22);
        Style: (FontSize: 14, RenderBold: true, TextColor: #00e7b6, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
      }}
    }}

    // ---- centre : maitrise des 5 metiers ----
    Group #AtMasteryPanel {{
      Anchor: (Left: {MID_L}, Top: {BODY_T}, Width: {MID_W}, Height: 640);
      Visible: false;
      Label {{
        Anchor: (Left: 0, Top: 10, Width: {MID_W}, Height: 40);
        Text: "Maîtrise des métiers";
        Style: (FontName: "Secondary", FontSize: 26, RenderBold: true, RenderUppercase: true, TextColor: {CREAM}, HorizontalAlignment: Center, VerticalAlignment: Center);
      }}
{mastery}
    }}

    // ---- droite : bonus possibles, puis vos materiaux ----
    Group {{
      Anchor: (Left: {RIGHT_L}, Top: {BODY_T}, Width: {RIGHT_W}, Height: 640);
      LayoutMode: Top;
      Group #AtBonusPanel {{
        Anchor: (Height: {58 + BONUS * BN_STEP + 4});
        Visible: false;
        Label #AtBonusTitle {{
          Anchor: (Left: 0, Top: 0, Width: {RIGHT_W}, Height: 24);
          Style: (FontSize: 15, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, VerticalAlignment: Center);
        }}
        Label #AtBonusSub {{
          Anchor: (Left: 0, Top: 26, Width: {RIGHT_W}, Height: 26);
          Style: (FontSize: 13, RenderBold: true, TextColor: {BODY}, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
        }}
{bonuses}
      }}
      Group {{
        Anchor: (Height: 30);
        Label {{
          Anchor: (Left: 0, Top: 0, Width: 170, Height: 30);
          Text: "Vos matériaux";
          Style: (FontSize: 15, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, VerticalAlignment: Center);
        }}
        Label #AtBagHint {{
          Anchor: (Left: 170, Top: 0, Width: {RIGHT_W - 170}, Height: 30);
          Style: (FontSize: 12, RenderBold: true, TextColor: {BODY}, HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8);
        }}
      }}
      Group {{
        FlexWeight: 1;
        LayoutMode: TopScrolling;
        ScrollbarStyle: $C.@DefaultScrollbarStyle;
        ItemGrid #AtBag {{ Anchor: (Height: 600); SlotsPerRow: 5; AreItemsDraggable: false; Style: (SlotSize: 64, SlotIconSize: 52, SlotSpacing: 8, SlotBackground: "../System/ApSlot.png"); Padding: 2; }}
      }}
    }}

    // ---- bas : file de fabrication ----
    Label {{
      Anchor: (Left: {LEFT_L}, Top: 956, Width: 400, Height: 24);
      Text: "Fabrication";
      Style: (FontSize: 15, RenderBold: true, RenderUppercase: true, TextColor: {GOLD}, VerticalAlignment: Center);
    }}
    Label #AtQueueHint {{
      Anchor: (Left: 520, Top: 956, Width: 1290, Height: 24);
      Style: (FontSize: 13, RenderBold: true, TextColor: {TEXT2}, HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
    }}
    Group #AtQueue {{
      Anchor: (Left: {LEFT_L}, Top: 984, Width: 1700, Height: 60);
{jobs}
    }}

    // fondu de la fiche a chaque recette choisie (gui/UiFx.FADE_SOFT)
    Group #AtFxDetail {{ Anchor: (Left: {MID_L}, Top: {BODY_T}, Width: {MID_W}, Height: 640); }}

{modal()}

    // fondu d'ouverture de toute la fenetre (gui/UiFx.FADE_DARK), au-dessus de tout
    Group #AtFxWin {{ Anchor: (Left: 0, Top: 0, Width: 1920, Height: 1080); }}
  }}
}}
'''
    check_ui(ui)
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, "Atelier.ui")
    with open(path, "w", encoding="utf-8") as f:
        f.write(ui)
    print("ecrit", path, ui.count("\n"), "lignes")


if __name__ == "__main__":
    build()
