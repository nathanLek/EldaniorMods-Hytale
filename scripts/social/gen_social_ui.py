"""Interfaces sociales (2026-12-01) : menu d'interaction d'un joueur et onglet Amis du menu systeme.

Demande de l'utilisateur : « lorsque je regarde un joueur je peux interagir avec lui, un petit menu d'interaction apparait
(ajouter en ami, recruter guilde / famille, duel, echange...) : ne plus avoir de commande ; si un joueur est notre ami,
ajouter dans l'interface une partie ami ».

1. Common/UI/Custom/Social/PlayerMenu.ui (social/PlayerMenuPage) : style de la discussion avec un PNJ (Npc/Talk.ui) : fond
   assombri, carte bleu nuit cerclee d'or ; en tete un trait et le nom du joueur en couleur (vert, rouge PK, or noble),
   niveau et classe, guilde / maison / rang ;
   une ligne de retour (#PmStatus) ; les actions en lignes cliquables (trait de couleur, titre, description) ; Fermer.
2. System/SystemPage.ui : bouton « Amis » apres « Groupe » dans la barre d'onglets, et panneau #TabAmis entre les reperes
   « >>> Amis » / « <<< Amis » (apres le panneau des notifications) : demandes recues (Accepter / Refuser) puis amis, en
   ligne d'abord (Inviter dans le groupe, Retirer), pages de ROWS lignes (social/AmisTab).

Usage : python3 scripts/social/gen_social_ui.py [src/main]
Verifier ensuite : python3 scripts/system/check_ui.py
"""
import os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
MAIN = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main")
CUSTOM = os.path.join(MAIN, "resources", "Common", "UI", "Custom")
SYSTEM_UI = os.path.join(CUSTOM, "System", "SystemPage.ui")
MENU_UI = os.path.join(CUSTOM, "Social", "PlayerMenu.ui")

OPTIONS = 6                    # = PlayerMenuPage.OPTIONS (echange, ami, duel, groupe, guilde, famille)
ROWS = 10                      # = AmisTab.ROWS (liste d'amis v2 : 2 colonnes x 5)
GOLD, GOLD_LINE, DARK, BODY, PANEL = "#e8b34f", "#c99436", "#16212f", "#0b141d(0.96)", "#132130"
BTN = ('Style: (Default: (Background: (TexturePath: "NavButton.png", Border: 8)), '
       'Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);')


# ===================================================================== menu d'interaction
# v2 (2026-12-01, capture de reference « Trade / Whisper / Add Friend / Duel / Invite to Party ») : petit menu contextuel
# colle a droite du viseur, le jeu reste visible (pas de fond assombri). Mesures relevees sur la capture (1080 u de haut) :
# 270 de large, en-tete 34 (pseudo en capitales espacees entre deux traits), lignes de 32 (icone blanche 20 + libelle 15
# gras), panneau presque noir a filet gris-bleu d'1 u. Ajout Eldanior : une ligne discrete sous le pseudo (niveau, classe,
# PK / noblesse / maison / guilde), nom en vert / rouge PK / or noble. Pas de bouton Fermer (Echap) ; un clic ferme le menu
# et le resultat s'affiche en notification (PlayerMenuPage).

MENU_W = 270                   # largeur du menu
MENU_DX = 48                   # ecart entre le viseur et le bord gauche du menu
MENU_DY = 40                   # le haut du menu est a MENU_DY au-dessus du viseur
ICONS = ["Trade", "FriendAdd", "FriendRemove", "Party", "Guild", "Family", "Duel"]   # = PlayerMenuPage.ICONS
LINE = "#3a4660"


def option(i):
    icons = "\n".join(f'                Group #PmIco{i}{k} {{ Anchor: (Left: 0, Top: 0, Width: 20, Height: 20); '
                       f'Background: "PmIcon{k}.png"; Visible: false; }}' for k in ICONS)
    return f'''          Button #PmOpt{i} {{
            Anchor: (Height: 32);
            LayoutMode: Left;
            Padding: (Left: 14, Right: 10);
            Visible: false;
            Style: (
              Default: (Background: #000000(0)),
              Hovered: (Background: #ffffff(0.07)),
              Pressed: (Background: #ffffff(0.12)),
              Sounds: $C.@ButtonSounds
            );
            Group {{
              Anchor: (Width: 20, Height: 20, Top: 6);
{icons}
            }}
            Label #PmOptTitle{i} {{
              Anchor: (Left: 12);
              FlexWeight: 1;
              Style: (FontSize: 15, RenderBold: true, TextColor: #dfe3ea, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 12);
            }}
          }}'''


def menu():
    half = 2 * (MENU_W + MENU_DX)
    return f'''$C = "../Common.ui";

// Menu d'interaction d'un joueur (social/PlayerMenuPage, touche F), genere par scripts/social/gen_social_ui.py : voir ce script.
// Le groupe central ({half} de large, 600 de haut) a son milieu sur le viseur : le menu en occupe le quart droit.
Group {{
  LayoutMode: Middle;

  Group {{
    Anchor: (Width: {half}, Height: 600);
    LayoutMode: Left;
    Group {{ Anchor: (Width: {MENU_W + 2 * MENU_DX}); }}
    Group {{
      Anchor: (Width: {MENU_W});
      LayoutMode: Top;
      Group {{ Anchor: (Height: {300 - MENU_DY}); }}

      Group {{
        LayoutMode: Top;
        Padding: (Full: 1);
        Background: {LINE}(0.85);
        Group {{
          LayoutMode: Top;
          Background: #0c0f15(0.93);
          Padding: (Bottom: 6);

          Group {{
            Anchor: (Height: 34);
            LayoutMode: Left;
            Padding: (Left: 12, Right: 12);
            Group {{ FlexWeight: 1; Group {{ Anchor: (Left: 0, Right: 6, Top: 17, Height: 1); Background: {LINE}; }} }}
            Label #PmName {{
              Anchor: (Width: 150);
              Style: (FontSize: 15, RenderBold: true, RenderUppercase: true, LetterSpacing: 2, TextColor: #e6e9ef, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11);
            }}
            Group {{ FlexWeight: 1; Group {{ Anchor: (Left: 6, Right: 0, Top: 17, Height: 1); Background: {LINE}; }} }}
          }}
          Label #PmInfo {{
            Anchor: (Height: 18);
            Style: (FontSize: 13, TextColor: #8d97aa, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
          }}
          Group {{ Anchor: (Top: 4, Height: 1); Background: #232a3a; }}

          Label #PmNone {{
            Anchor: (Top: 6, Height: 30);
            Text: "Aucune action possible.";
            Style: (FontSize: 13, TextColor: #6f7889, HorizontalAlignment: Center, VerticalAlignment: Center);
            Visible: false;
          }}

          Group {{ Anchor: (Height: 4); }}
{chr(10).join(option(i) for i in range(OPTIONS))}
        }}
      }}
    }}
  }}
}}
'''


# ===================================================================== icones du menu (blanches, 20 u -> 40 px)

def _icon_shapes():
    import math
    def circ(x, y, cx, cy, r): return math.hypot(x - cx, y - cy) - r
    def box(x, y, cx, cy, hw, hh, r=0.0):
        qx, qy = abs(x - cx) - hw + r, abs(y - cy) - hh + r
        return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r
    def seg(x, y, ax, ay, bx, by, r):
        px, py, dx, dy = x - ax, y - ay, bx - ax, by - ay
        t = max(0.0, min(1.0, (px * dx + py * dy) / (dx * dx + dy * dy)))
        return math.hypot(px - dx * t, py - dy * t) - r
    def person(x, y, cx, cy, s=1.0):                        # tete + epaules, cy = centre de la tete
        head = circ(x, y, cx, cy, 6.5 * s)
        body = max(circ(x, y, cx, cy + 20 * s, 13 * s), y - (cy + 20 * s))
        return min(head, max(body, -(circ(x, y, cx, cy, 9 * s))))   # petit vide entre tete et epaules
    def arrow(x, y, y0, right):                              # fleche horizontale (echange)
        if right:
            shaft = seg(x, y, 8, y0, 42, y0, 2.6)
            head = seg(x, y, 34, y0 - 8, 43, y0, 2.6)
            head2 = seg(x, y, 34, y0 + 8, 43, y0, 2.6)
        else:
            shaft = seg(x, y, 10, y0, 44, y0, 2.6)
            head = seg(x, y, 18, y0 - 8, 9, y0, 2.6)
            head2 = seg(x, y, 18, y0 + 8, 9, y0, 2.6)
        return min(shaft, head, head2)
    def plus(x, y, cx, cy): return min(box(x, y, cx, cy, 7, 2.2), box(x, y, cx, cy, 2.2, 7))
    def minus(x, y, cx, cy): return box(x, y, cx, cy, 7, 2.2)
    return {
        "Trade": lambda x, y: min(arrow(x, y, 17, True), arrow(x, y, 35, False)),
        "FriendAdd": lambda x, y: min(person(x, y, 20, 15), plus(x, y, 41, 24)),
        "FriendRemove": lambda x, y: min(person(x, y, 20, 15), minus(x, y, 41, 24)),
        "Party": lambda x, y: min(person(x, y, 12, 20, 0.7), person(x, y, 40, 20, 0.7), person(x, y, 26, 14, 0.9)),
        "Guild": lambda x, y: max(box(x, y, 26, 25, 15, 19, 2),                      # bouclier a croix evidee
                                  abs(x - 26) + max(0.0, y - 28) * 0.95 - 15,
                                  -min(box(x, y, 26, 23, 2, 9), box(x, y, 26, 20, 7.5, 2))),
        "Family": lambda x, y: min(box(x, y, 26, 40, 18, 3.5, 1),                    # couronne a trois pointes
                                   max(abs(x - 26) - 18, 13 + 13 * min(abs(x - 8), abs(x - 26), abs(x - 44)) / 9 - y, y - 35),
                                   circ(x, y, 8, 11, 3.6), circ(x, y, 26, 11, 3.6), circ(x, y, 44, 11, 3.6)),
        "Accept": lambda x, y: min(seg(x, y, 9, 27, 20, 38, 3.2), seg(x, y, 20, 38, 43, 13, 3.2)),   # coche
        "Decline": lambda x, y: min(seg(x, y, 12, 12, 40, 40, 3.2), seg(x, y, 40, 12, 12, 40, 3.2)),  # croix
        "Duel": lambda x, y: min(seg(x, y, 13, 39, 42, 10, 2.8), seg(x, y, 10, 32, 20, 42, 2.2),   # epee en diagonale
                                 seg(x, y, 7, 45, 12, 40, 2.4)),
    }


def icons():
    import importlib.util as _ilu
    spec = _ilu.spec_from_file_location("png", os.path.join(HERE, "..", "rune_aura_icons", "png.py"))
    png = _ilu.module_from_spec(spec); spec.loader.exec_module(png)
    out = os.path.join(CUSTOM, "Social")
    n, base, ss = 40, 52, 4
    k = base / n
    for name, sh in _icon_shapes().items():
        img = []
        for y in range(n):
            row = []
            for x in range(n):
                cov, col = 0.0, [0.0, 0.0, 0.0]
                for sy in range(ss):
                    for sx in range(ss):
                        px, py = (x + (sx + 0.5) / ss) * k, (y + (sy + 0.5) / ss) * k
                        d = sh(px, py)
                        a = max(0.0, min(1.0, 0.5 - d / k))                 # bord adouci d'un pixel
                        if a <= 0: continue
                        t = py / base
                        c = (232 - 40 * t, 236 - 38 * t, 244 - 34 * t)        # blanc, legerement plus gris en bas
                        for i in range(3): col[i] += c[i] * a
                        cov += a
                row.append([col[i] / cov for i in range(3)] + [255 * cov / (ss * ss)] if cov > 0 else [0, 0, 0, 0])
            img.append(row)
        png.write(os.path.join(out, f"PmIcon{name}@2x.png"), n, n, img)
        if name in AM_ICONS:                                     # memes icones pour la liste d'amis (System/)
            png.write(os.path.join(CUSTOM, "System", f"AmIcon{name}@2x.png"), n, n, img)
    return len(_icon_shapes())


# ===================================================================== onglet Amis du menu systeme

# Amis = icone de la barre du haut a cote du trophee (Titres) et de la cloche (2026-12-01, demande de l'utilisateur) ; le
# bouton d'onglet #TabBtnAmis reste dans la barre des onglets mais cache (comme Titres), pour SystemScreen.markTab.
# Partie ecrite a la main de SystemPage.ui : tailles deja grossies (scripts/system/ui_textes.py).
NAV_ICON = '''    Button #NavAmis {
      Anchor: (Width: 44, Height: 38, Top: 7);
      TooltipText: "Amis : demandes, amis en ligne et hors ligne";
      TextTooltipStyle: $C.@DefaultTextTooltipStyle;
      Style: (Default: (Background: (TexturePath: "NavButton.png", Border: 8)), Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
      Group #NavAmisOn { Background: (TexturePath: "NavButtonHover.png", Border: 8); Visible: false; }
      Group { Anchor: (Left: 9, Top: 6, Width: 26, Height: 26); Background: "IconFriends.png"; }
      Group #NavAmisBadge {
        Anchor: (Left: 25, Top: 0, Width: 19, Height: 19);
        Background: "BadgeRed.png";
        Visible: false;
        Label #NavAmisCount { Anchor: (Left: 0, Top: 0, Width: 19, Height: 19); Style: (FontSize: 14, RenderBold: true, TextColor: #ffffff, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7); }
      }
    }

    Group { Anchor: (Width: 6); }

'''

NAV_BTN = '''      Button #TabBtnAmis {
        Anchor: (Width: 104);
        Visible: false;
        Style: (Default: (Background: #000000(0)), Hovered: (Background: (TexturePath: "NavTabHover.png", Border: 8)), Sounds: $C.@ButtonSounds);

        Group #TabOnAmis {
          Background: (TexturePath: "NavTabActive.png", Border: 10);
          Visible: false;
          Group { Anchor: (Width: 16, Height: 8, Bottom: -8); Background: "NavNotch.png"; }
        }
        Label #TabLblAmis {
          Text: "Amis";
          Style: (FontSize: 14, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #9aa3b5, HorizontalAlignment: Center, VerticalAlignment: Center);
        }
      }
'''


# v2 (2026-12-02, « retravaille la fenetre de la liste d'amis ») : tuiles de resume (amis, en ligne, demandes) + aide,
# filtres (Tous, En ligne, Hors ligne, Demandes), cartes sur deux colonnes (avatar a initiale + pastille d'etat, pseudo,
# niveau, classe / monde ou derniere connexion), actions en icones (Inviter, Accepter, Refuser, Retirer) ; retirer demande
# Confirmer / Annuler sur la carte. Tailles d'origine : ui_textes.py les grossit (+2).
FILTERS = ["Tous", "En ligne", "Hors ligne", "Demandes"]     # = AmisTab.FILTERS
AM_ICONS = ["Party", "Accept", "Decline", "FriendRemove", "FriendAdd"]   # copiees dans System/ en AmIcon*.png


def icon_button(bid, icon, tip, left=6):
    return f'''            Button #{bid} {{
              Anchor: (Width: 40, Height: 40, Top: 24, Left: {left});
              TooltipText: "{tip}";
              TextTooltipStyle: $C.@DefaultTextTooltipStyle;
              {BTN}
              Group {{ Anchor: (Left: 10, Top: 10, Width: 20, Height: 20); Background: "AmIcon{icon}.png"; }}
            }}'''


def am_card(i):
    return f'''          Group #AmRow{i} {{
            FlexWeight: 1;
            LayoutMode: Left;
            Padding: (Left: 10, Right: 12);
            Background: (TexturePath: "ApCard.png", Border: 12);
            Visible: false;
            Group #AmAccent{i} {{ Anchor: (Width: 4, Height: 60, Top: 14); Background: #6fe08a; }}
            Group {{
              Anchor: (Width: 64, Height: 64, Top: 12, Left: 10);
              Background: "AmAvatar.png";
              Label #AmInitial{i} {{
                Anchor: (Left: 0, Top: 0, Width: 64, Height: 64);
                Style: (FontSize: 24, RenderBold: true, TextColor: #e8b34f, HorizontalAlignment: Center, VerticalAlignment: Center);
              }}
              Group #AmDotOn{i} {{ Anchor: (Left: 46, Top: 46, Width: 18, Height: 18); Background: "AmDotOn.png"; }}
              Group #AmDotOff{i} {{ Anchor: (Left: 46, Top: 46, Width: 18, Height: 18); Background: "AmDotOff.png"; Visible: false; }}
              Group #AmDotReq{i} {{ Anchor: (Left: 46, Top: 46, Width: 18, Height: 18); Background: "AmDotReq.png"; Visible: false; }}
            }}
            Group {{
              FlexWeight: 1;
              LayoutMode: Top;
              Padding: (Left: 14, Top: 17, Right: 6);
              Group {{
                Anchor: (Height: 26);
                LayoutMode: Left;
                Label #AmName{i} {{
                  FlexWeight: 1;
                  Style: (FontSize: 16, RenderBold: true, TextColor: #e9eef7, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
                }}
                Group #AmLvlBox{i} {{
                  Anchor: (Width: 70, Height: 22, Top: 2);
                  Background: (TexturePath: "NavButton.png", Border: 8);
                  Label #AmLvl{i} {{
                    Style: (FontSize: 11, RenderBold: true, TextColor: #f2c45e, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8);
                  }}
                }}
              }}
              Label #AmInfo{i} {{
                Anchor: (Top: 4, Height: 22);
                Style: (FontSize: 12, TextColor: #9aa7b8, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
              }}
            }}
{icon_button(f"AmParty{i}", "Party", "Inviter dans votre groupe")}
{icon_button(f"AmAccept{i}", "Accept", "Accepter la demande d'ami")}
{icon_button(f"AmDecline{i}", "Decline", "Refuser la demande d'ami")}
{icon_button(f"AmRemove{i}", "FriendRemove", "Retirer de vos amis")}
            Button #AmConfirm{i} {{
              Anchor: (Width: 104, Height: 40, Top: 24, Left: 6);
              {BTN}
              Label {{ Text: "Confirmer"; Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, TextColor: #ff9a8f, HorizontalAlignment: Center, VerticalAlignment: Center); }}
            }}
{icon_button(f"AmCancel{i}", "Decline", "Annuler")}
          }}'''


def am_tile(tid, label, color):
    return f'''          Group {{
            Anchor: (Width: 160);
            LayoutMode: Top;
            Padding: (Top: 12, Horizontal: 12);
            Background: (TexturePath: "ApCard.png", Border: 12);
            Label #{tid} {{
              Anchor: (Height: 38);
              Text: "0";
              Style: (FontSize: 28, RenderBold: true, TextColor: {color}, HorizontalAlignment: Center, VerticalAlignment: Center);
            }}
            Label {{
              Anchor: (Height: 20);
              Text: "{label}";
              Style: (FontSize: 11, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #8899aa, HorizontalAlignment: Center, VerticalAlignment: Center);
            }}
          }}'''


def am_filter(k, name):
    left = ", Left: 8" if k else ""
    return f'''          Button #AmF{k} {{
            Anchor: (Width: 168, Height: 40{left});
            {BTN}
            Group #AmFOn{k} {{ Background: (TexturePath: "NavTabActive.png", Border: 10); Visible: false; }}
            Label #AmFLbl{k} {{
              Text: "{name}";
              Style: (FontSize: 13, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #e9eef7, HorizontalAlignment: Center, VerticalAlignment: Center);
            }}
          }}'''


def amis():
    rows = "\n".join(f'''        Group {{
          Anchor: (Top: 10, Height: 88);
          LayoutMode: Left;
{am_card(2 * r)}
          Group {{ Anchor: (Width: 12); }}
{am_card(2 * r + 1)}
        }}''' for r in range(ROWS // 2))
    filters = "\n".join(am_filter(k, n) for k, n in enumerate(FILTERS))
    return f'''                    // >>> Amis (scripts/social/gen_social_ui.py : modifier le script, pas ce bloc)
                    Group #TabAmis {{
        LayoutMode: Top;
        Visible: false;
        Padding: (Horizontal: 10, Top: 6);

        Group {{
          Anchor: (Height: 92);
          LayoutMode: Left;
{am_tile("AmStatFriends", "Amis", "#e9eef7")}
          Group {{ Anchor: (Width: 12); }}
{am_tile("AmStatOnline", "En ligne", "#6fe08a")}
          Group {{ Anchor: (Width: 12); }}
{am_tile("AmStatAsks", "Demandes", "#5ad1c8")}
          Group {{ Anchor: (Width: 12); }}
          Group {{
            FlexWeight: 1;
            LayoutMode: Left;
            Padding: (Horizontal: 16);
            Background: (TexturePath: "ApCard.png", Border: 12);
            Group {{ Anchor: (Width: 40, Height: 40, Top: 26); Background: "AmIconFriendAdd.png"; }}
            Group {{
              FlexWeight: 1;
              LayoutMode: Top;
              Padding: (Left: 14, Top: 22);
              Label {{
                Anchor: (Height: 24);
                Text: "Ajouter un ami";
                Style: (FontSize: 15, RenderBold: true, TextColor: #e8b34f, VerticalAlignment: Center);
              }}
              Label {{
                Anchor: (Height: 22);
                Text: "Regardez un joueur et appuyez sur F.";
                Style: (FontSize: 13, TextColor: #9aa7b8, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
              }}
            }}
          }}
        }}

        Group {{
          Anchor: (Top: 14, Height: 40);
          LayoutMode: Left;
{filters}
        }}
        Label #AmStatus {{
          Anchor: (Top: 8, Height: 24);
          Style: (FontSize: 14, RenderBold: true, TextColor: #8ff0a4, HorizontalAlignment: Center, VerticalAlignment: Center);
          Visible: false;
        }}
        Label #AmEmpty {{
          Anchor: (Top: 40, Height: 40);
          Text: "Aucun ami pour le moment.";
          Style: (FontSize: 19, RenderBold: true, TextColor: #6f7889, HorizontalAlignment: Center, VerticalAlignment: Center);
        }}
{rows}
        Group #AmPager {{
          Anchor: (Top: 14, Height: 36);
          LayoutMode: Center;
          Visible: false;
          Button #AmPrev {{
            Anchor: (Width: 44, Height: 34);
            {BTN}
            Label {{ Text: "‹"; Style: (FontSize: 20, RenderBold: true, TextColor: #e9eef7, HorizontalAlignment: Center, VerticalAlignment: Center); }}
          }}
          Label #AmPage {{
            Anchor: (Width: 120);
            Style: (FontSize: 15, RenderBold: true, TextColor: #c4ccd8, HorizontalAlignment: Center, VerticalAlignment: Center);
          }}
          Button #AmNext {{
            Anchor: (Width: 44, Height: 34);
            {BTN}
            Label {{ Text: "›"; Style: (FontSize: 20, RenderBold: true, TextColor: #e9eef7, HorizontalAlignment: Center, VerticalAlignment: Center); }}
          }}
        }}
                    }}
                    // <<< Amis
'''


def am_textures():
    """Avatar (cercle bleu nuit a filet acier, 64 u), pastilles d'etat (18 u : en ligne vert, hors ligne gris, demande
    turquoise) dans System/, @2x."""
    import math
    import importlib.util as _ilu
    spec = _ilu.spec_from_file_location("png", os.path.join(HERE, "..", "rune_aura_icons", "png.py"))
    png = _ilu.module_from_spec(spec); spec.loader.exec_module(png)
    out = os.path.join(CUSTOM, "System")

    def render(n, sample, ss=3):
        img = []
        for y in range(n):
            row = []
            for x in range(n):
                acc, aa = [0.0, 0.0, 0.0], 0.0
                for sy in range(ss):
                    for sx in range(ss):
                        c, a = sample(x + (sx + 0.5) / ss, y + (sy + 0.5) / ss)
                        if a <= 0: continue
                        for i in range(3): acc[i] += c[i] * a
                        aa += a
                row.append([acc[i] / aa for i in range(3)] + [255 * aa / (ss * ss)] if aa > 0 else [0, 0, 0, 0])
            img.append(row)
        return img

    def mix(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    n = 128
    c = n / 2

    def avatar(px, py):
        r = math.hypot(px - c, py - c)
        if r > c - 1: return (0, 0, 0), 0.0
        if r > c - 4: return (5, 7, 11), 1.0
        if r > c - 8: return mix((150, 166, 196), (70, 84, 112), py / n), 1.0
        if r > c - 10: return (5, 7, 11), 1.0
        return mix((40, 52, 78), (18, 24, 38), py / n), 1.0
    png.write(os.path.join(out, "AmAvatar@2x.png"), n, n, render(n, avatar))

    for name, top, bottom in [("AmDotOn", (130, 240, 150), (40, 170, 70)), ("AmDotOff", (150, 158, 172), (90, 98, 112)),
                              ("AmDotReq", (130, 236, 228), (40, 160, 170))]:
        m = 36
        h = m / 2

        def dot(px, py, top=top, bottom=bottom):
            r = math.hypot(px - h, py - h)
            if r > h - 0.5: return (0, 0, 0), 0.0
            if r > h - 5: return (10, 14, 22), 1.0
            col = mix(top, bottom, py / m)
            if math.hypot(px - h + 3, py - h + 3) < 3.5: col = mix(col, (255, 255, 255), 0.45)
            return col, 1.0
        png.write(os.path.join(out, name + "@2x.png"), m, m, render(m, dot, ss=4))
    return 128 * 128 + 3 * 36 * 36


def balanced(s):
    t = re.sub(r'"(\\.|[^"\\])*"', '', s)
    t = re.sub(r'//[^\n]*', '', t)
    return t.count("{") == t.count("}")


def main():
    os.makedirs(os.path.dirname(MENU_UI), exist_ok=True)
    m = menu()
    assert balanced(m), "accolades desequilibrees (menu)"
    with open(MENU_UI, "w", encoding="utf-8") as f:
        f.write(m)
    print(icons(), "icones du menu ecrites")
    print(am_textures(), "px de textures de la liste d'amis")

    s = open(SYSTEM_UI, encoding="utf-8").read()
    if "#TabBtnAmis" not in s:                                  # bouton apres « Groupe »
        a = s.index("      Button #TabBtnGroupe {")
        b = s.index("      Button #", a + 10)
        s = s[:a] + s[a:b] + NAV_BTN + s[b:]
    if "#NavAmis" not in s:                                     # icone a cote du trophee et de la cloche (2026-12-01)
        a = s.index("    Button #NavTitres {")
        s = s[:a] + NAV_ICON + s[a:]
    block = amis()
    if "// >>> Amis" in s:
        a = s.index("                    // >>> Amis")
        end = "                    // <<< Amis\n"
        b = s.index(end) + len(end)
        s = s[:a] + block + s[b:]
    else:
        end = "                    // <<< Notifs\n"
        a = s.index(end) + len(end)
        s = s[:a] + block + s[a:]
    assert balanced(s), "accolades desequilibrees (SystemPage)"
    open(SYSTEM_UI, "w", encoding="utf-8").write(s)
    import importlib.util as _ilu  # polices grossies (scripts/system/ui_textes.py, 2026-12-01)
    _spec = _ilu.spec_from_file_location("ui_textes", os.path.join(os.path.dirname(os.path.abspath(__file__)), "../system/ui_textes.py"))
    _ut = _ilu.module_from_spec(_spec); _spec.loader.exec_module(_ut); _ut.apply(SYSTEM_UI)
    print("ecrit", MENU_UI, "et l'onglet Amis de", SYSTEM_UI)


if __name__ == "__main__":
    main()
