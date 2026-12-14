"""Onglet « Aperçu » du menu systeme (System/SystemPage.ui), 2026-11-30.

v4 (2026-12-01, d'apres les captures « Overview » de la reference et la demande de l'utilisateur) : armure (colonne) et
utilitaires (rangee sous le personnage) passent dans la carte du personnage (gen_menu_ui.py) ; le cadre du haut montre le
STATUT (rang, noblesse, Eglise, reputation, famille, guilde) et, au clic sur un sac a dos de l'inventaire, le SAC A DOS
(« Retour » pour revenir) ; l'inventaire montre toujours l'inventaire (le sac, c'est lui) ; metiers a droite en 266 de large.

Demande de l'utilisateur (« va plus loin », d'apres l'« Overview » d'un serveur MMO) : le menu qui s'ouvre a la touche
d'inventaire montre d'abord un apercu : au centre l'equipement (armure, utilitaires), l'inventaire et la barre d'action
(grilles cliquables et glisser-deposer, gui/tabs/ApercuTab.java), a droite les metiers avec leur palier (Novice a Maitre).
Le profil (personnage, caracteristiques avec les boutons +) reste a gauche, comme avant.

Le script :
 - ajoute le bouton « Aperçu » en tete de la barre d'onglets (#CategoryBar) et en fait l'onglet ouvert par defaut ;
 - (re)ecrit le panneau #TabApercu entre les reperes « >>> Apercu » / « <<< Apercu » de #ContentArea.
Les metiers (ordre, noms, descriptions en infobulle) sont lus dans skills/skillsInteraction/Metier.java.

Usage : python3 scripts/system/gen_apercu_ui.py [src/main]
"""
import os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
MAIN = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main")
UI = os.path.join(MAIN, "resources", "Common", "UI", "Custom", "System", "SystemPage.ui")
METIER = os.path.join(MAIN, "java", "com", "eldanior", "system", "skills", "skillsInteraction", "Metier.java")

metiers = re.findall(r'^\s+[A-Z_]+\("([^"]+)", "([^"]+)", "[^"]+"\)', open(METIER, encoding="utf-8").read(), re.M)
assert metiers, "metiers introuvables dans Metier.java"

COLS, CARD_W, CARD_H, GAP = 3, 80, 112, 6           # tuiles de metier (v4, 2026-12-01 : colonne de 266 comme la reference)
SLOT, SP = 64, 6                                     # cases d'objet : 64 + 6 d'ecart (9 cases = 628 de large)
GRID_STYLE = f'Style: (SlotSize: {SLOT}, SlotIconSize: 52, SlotSpacing: {SP}, SlotBackground: "ApSlotMark.png");'   # embleme (v4)
LEFT_W, RIGHT_W, PAD = 680, 266, 20                  # colonnes (v4 : largeur utile du contenu 960)
BTN = ('Style: (Default: (Background: (TexturePath: "NavButton.png", Border: 8)), '
       'Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);')
PACKS = [("Sac à dos : 9 cases (donné à l'arrivée)", "Utility_Leather_Backpack"),
         ("Amélioration I : 18 cases (Maroquinier)", "Utility_Leather_Medium_Backpack"),
         ("Amélioration II : 27 cases (Maroquinier)", "Utility_Leather_Medium_Backpack"),
         ("Amélioration III : 36 cases (marchand Klops des donjons)", "Utility_Leather_Medium_Backpack")]
ROWS = 8                                             # = NotificationsTab.ROWS
SILS = ["ApSilHead", "ApSilChest", "ApSilHands", "ApSilLegs"]   # ordre des cases d'armure du jeu (ItemArmorSlot)


def esc(t):
    return t.replace('\\', '\\\\').replace('"', '\\"')


def grid_w(n):
    return n * SLOT + (n - 1) * SP + 4


def lbl(text, size, color, extra="", anchor=""):
    a = f"Anchor: ({anchor}); " if anchor else ""
    return (f'Label {{ {a}Text: "{esc(text)}"; Style: (FontSize: {size}, RenderBold: true, TextColor: {color}'
            f'{", " + extra if extra else ""}); }}')


def small_btn(bid, label, width, on=False, top=4):
    """Bouton encadre ; on = calque allume #<id>On (vue active)."""
    lit = (f'\n            Group #{bid}On {{ Background: (TexturePath: "NavTabActive.png", Border: 10); Visible: false; }}' if on else "")
    return f'''          Button #{bid} {{
            Anchor: (Width: {width}, Height: 28, Top: {top}, Left: 6);
            {BTN}{lit}
            Label {{ Text: "{label}"; Style: (FontSize: 13, RenderBold: true, RenderUppercase: true, TextColor: #e9eef7, HorizontalAlignment: Center, VerticalAlignment: Center); }}
          }}'''


def card_open(cid, title, height, right=""):
    """Carte facon « Overview » : fond ApCard, en-tete sombre de 38 avec titre, filet d'or, ornement au milieu du bord."""
    return f'''      Group #{cid} {{
        Anchor: (Height: {height});
        Background: (TexturePath: "ApCard.png", Border: 12);
        LayoutMode: Top;
        Group {{
          Anchor: (Height: 38);
          Background: #0a0e16(0.75);
          {lbl(title, 15, "#efe6cf", "RenderUppercase: true, LetterSpacing: 2, VerticalAlignment: Center", "Left: 18, Top: 0, Width: 300, Height: 38")}{right}
          Group {{ Anchor: (Top: -7, Width: 24, Height: 12); Background: "ApOrnament.png"; }}
        }}
        Group {{ Anchor: (Height: 1); Background: #e8b34f(0.45); }}'''


def tile(i, name, desc):
    return f'''            Group #ApMet{i} {{
              Anchor: (Width: {CARD_W}, Height: {CARD_H}{", Left: " + str(GAP) if i % COLS else ""});
              Background: (TexturePath: "ApTile.png", Border: 8);
              TooltipText: "{esc(name)} : {esc(desc)}";
              TextTooltipStyle: $C.@DefaultTextTooltipStyle;
              Group {{
                Anchor: (Left: 0, Top: 0, Width: {CARD_W}, Height: {CARD_H});
                LayoutMode: Top;
                Padding: (Top: 8, Horizontal: 7);
                Group {{
                  Anchor: (Height: 48);
                  LayoutMode: Center;
                  ItemIcon #ApMetIcon{i} {{ Anchor: (Width: 46, Height: 46); }}
                }}
                {lbl(name, 12, "#d8e0ec", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Top: 4, Height: 18")}
                Label #ApMetTier{i} {{ Anchor: (Height: 18); Style: (FontSize: 13, RenderBold: true, TextColor: #e8b34f, HorizontalAlignment: Center, VerticalAlignment: Center); }}
                Group {{
                  Anchor: (Top: 6, Height: 6);
                  Background: #05070b(0.95);
                  ProgressBar #ApMetBar{i} {{ Anchor: (Left: 0, Top: 0, Width: {CARD_W - 14}, Height: 6); BarTexturePath: "../Status/XPFill.png"; Value: 0.0; }}
                }}
              }}
              Group #ApMetLock{i} {{
                Anchor: (Left: 0, Top: 0, Width: {CARD_W}, Height: {CARD_H});
                Background: #05070b(0.62);
                Visible: false;
                Group {{ Anchor: (Left: {CARD_W // 2 - 9}, Top: 34, Width: 18, Height: 18); Background: "IconLock.png"; }}
              }}
            }}'''


def hints():
    """Barre des gestes en bas, comme la barre des touches de l'inventaire du jeu."""
    def key(k, w):
        return f'''          Group {{
            Anchor: (Width: {w}, Height: 24, Top: 5);
            Background: (TexturePath: "../Hud/HudSkillKey.png", Border: 8);
            {lbl(k, 12, "#fff0c8", "RenderUppercase: true, HorizontalAlignment: Center, VerticalAlignment: Center", f"Left: 0, Top: 0, Width: {w}, Height: 24")}
          }}'''
    def txt(t):
        return f'''          {lbl(t, 13, "#c4ccd8", "VerticalAlignment: Center", "Left: 8, Width: " + str(len(t) * 10 + 10))}
          Group {{ Anchor: (Width: 22); }}'''
    return f'''      Group {{
        Anchor: (Top: 10, Height: 34);
        LayoutMode: Left;
        Background: #0a0e16(0.6);
        Padding: (Left: 14);
{key("Clic", 54)}
{txt("Équiper / ranger")}
{key("Glisser", 74)}
{txt("Déplacer")}
{key("Inventaire", 104)}
{txt("Jeter")}
      }}'''


def notifs():
    rows = "\n".join(f'''        Group #NfRow{i} {{
          Anchor: (Height: 78, Top: 8);
          LayoutMode: Left;
          Background: #1b2836;
          Visible: false;
          Group #NfAccent{i} {{ Anchor: (Width: 5); Background: #e8b34f; }}
          Group {{
            FlexWeight: 1;
            LayoutMode: Top;
            Padding: (Left: 16, Top: 12, Right: 12);
            Label #NfTitle{i} {{ Anchor: (Height: 24); Style: (FontSize: 18, RenderBold: true, TextColor: #e8b34f, VerticalAlignment: Center); }}
            Label #NfText{i} {{ Anchor: (Height: 26); Style: (FontSize: 15, TextColor: #c4ccd8, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10); }}
          }}
          Button #NfOk{i} {{
            Anchor: (Width: 124, Height: 40, Top: 19);
            {BTN}
            Label {{ Text: "Accepter"; Style: (FontSize: 14, RenderBold: true, RenderUppercase: true, TextColor: #8ff0a4, HorizontalAlignment: Center, VerticalAlignment: Center); }}
          }}
          Group {{ Anchor: (Width: 8); }}
          Button #NfNo{i} {{
            Anchor: (Width: 124, Height: 40, Top: 19);
            {BTN}
            Label {{ Text: "Refuser"; Style: (FontSize: 14, RenderBold: true, RenderUppercase: true, TextColor: #ff9a8f, HorizontalAlignment: Center, VerticalAlignment: Center); }}
          }}
          Button #NfGo{i} {{
            Anchor: (Width: 124, Height: 40, Top: 19);
            {BTN}
            Label {{ Text: "Voir"; Style: (FontSize: 14, RenderBold: true, RenderUppercase: true, TextColor: #e9eef7, HorizontalAlignment: Center, VerticalAlignment: Center); }}
          }}
          Group {{ Anchor: (Width: 14); }}
        }}''' for i in range(ROWS))
    return f'''                    // >>> Notifs (scripts/system/gen_apercu_ui.py : modifier le script, pas ce bloc)
                    Group #TabNotifs {{
        LayoutMode: Top;
        Visible: false;
        Padding: (Horizontal: 10, Top: 6);

        Label {{
          Anchor: (Height: 28);
          Text: "À traiter : invitations, défis, points à répartir, prêt de la banque.";
          Style: (FontSize: 15, TextColor: #8899aa, HorizontalAlignment: Center, VerticalAlignment: Center);
        }}
        Label #NfEmpty {{
          Anchor: (Top: 40, Height: 40);
          Text: "Rien à traiter pour le moment.";
          Style: (FontSize: 19, RenderBold: true, TextColor: #6f7889, HorizontalAlignment: Center, VerticalAlignment: Center);
        }}
{rows}
                    }}
                    // <<< Notifs
'''


IT_LINES = 8                                         # = ApercuTab.IT_LINES


def item_view():
    """Fiche de l'objet d'artisan survole (ApercuTab.hover) : icone, nom a la couleur de la rarete, bonus, protections."""
    lines = "\n".join(f'''          Label #ApItL{i} {{ Anchor: (Height: 24, Top: 2); Style: (FontSize: 14, RenderBold: true, TextColor: #eef2f8, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9); }}''' for i in range(IT_LINES))
    return f'''      Group #ApItemView {{
        LayoutMode: Top;
        Visible: false;
        Padding: (Horizontal: 8, Top: 4);
        {lbl("Objet", 15, "#e8b34f", "RenderUppercase: true, LetterSpacing: 2, HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 24")}
        Group {{ Anchor: (Top: 6, Height: 1); Background: #8a9cc0(0.25); }}
        Group {{
          Anchor: (Top: 12, Height: 96);
          LayoutMode: Center;
          Group {{
            Anchor: (Width: 96, Height: 96);
            Background: (TexturePath: "ApCard.png", Border: 12);
            LayoutMode: CenterMiddle;
            ItemIcon #ApItIcon {{ Anchor: (Width: 72, Height: 72); }}
          }}
        }}
        Label #ApItName {{ Anchor: (Top: 10, Height: 30); Style: (FontSize: 18, RenderBold: true, TextColor: #f2e6c8, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10); }}
        Label #ApItRar {{ Anchor: (Height: 22); Style: (FontSize: 14, RenderBold: true, RenderUppercase: true, LetterSpacing: 2, TextColor: #c9d4e0, HorizontalAlignment: Center, VerticalAlignment: Center); }}
        Label #ApItFlavor {{ Anchor: (Height: 20); Style: (FontSize: 12, RenderItalics: true, TextColor: #8a94a8, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8); }}
        Group {{ Anchor: (Top: 8, Height: 1); Background: #e8b34f(0.35); }}
        Label {{ Anchor: (Top: 8, Height: 20); Text: "Bonus de l'objet"; Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #e8b34f, VerticalAlignment: Center); }}
{lines}
        Label #ApItFoot {{ Anchor: (Top: 10, Height: 18); Text: "Actifs quand l'objet est porté"; Style: (FontSize: 11, RenderBold: true, TextColor: #8a94a8, HorizontalAlignment: Center, VerticalAlignment: Center); }}
      }}'''


def metier_rows():
    rows = []
    for r in range(0, len(metiers), COLS):
        cards = "\n".join(tile(i, *metiers[i]) for i in range(r, min(r + COLS, len(metiers))))
        rows.append(f'''          Group {{
            Anchor: (Height: {CARD_H}{", Top: " + str(GAP) if r else ""});
            LayoutMode: Left;
{cards}
          }}''')
    return "\n".join(rows)


def stat_tile(i, label, inner, value_id, tip, row_id=None):
    """Tuile du statut (facon tuiles de la fiche de guilde de la reference) : icone, nom en petites capitales, valeur."""
    rid = f" #{row_id}" if row_id else ""
    return f'''            Group{rid} {{
              Anchor: (Width: {TILE_W}, Height: {TILE_H}{", Left: 10" if i % 3 else ""});
              Background: (TexturePath: "ApTile.png", Border: 8);
              TooltipText: "{esc(tip)}";
              TextTooltipStyle: $C.@DefaultTextTooltipStyle;
              LayoutMode: Top;
              Padding: (Top: 10, Horizontal: 8);
              Group {{
                Anchor: (Height: 48);
                LayoutMode: Center;
                Group {{
                  Anchor: (Width: 48, Height: 48);
                  LayoutMode: CenterMiddle;
{inner}
                }}
              }}
              {lbl(label, 11, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "Top: 6, Height: 16")}
              Label #{value_id} {{ Anchor: (Height: 22); Style: (FontSize: 15, RenderBold: true, TextColor: #eef2f8, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9); }}
            }}'''


TILE_W, TILE_H = (LEFT_W - 2 * PAD - 20) // 3, 120


def status_card():
    """Cadre du haut (comme « Pocket crafting » de la reference) : le statut du joueur ; un clic sur un sac a dos de
    l'inventaire le remplace par le sac a dos (#ApPackView), « Retour » revient au statut."""
    def ic(i):
        return f'                  ItemIcon #{i} {{ Anchor: (Width: 44, Height: 44); }}'
    rank = ('                  Label #ProfilAdvRank { Anchor: (Width: 48, Height: 48); Style: (FontSize: 28, RenderBold: true, '
            'TextColor: #e8b34f, HorizontalAlignment: Center, VerticalAlignment: Center); }')
    tiles = [
        ("Rang", rank, "ApRankName", "Rang d'aventurier (selon le niveau)", None),
        ("Noblesse", ic("IdIconNoble"), "IdNoble", "Titre de noblesse", None),
        ("Église", ic("IdIconChurch"), "IdChurch", "Rang dans l'Église", None),
        ("Réputation", ic("IdIconPk"), "IdPk", "Criminel (PK) : prime sur la tête, cadre du menu en rouge", None),
        ("Famille", ic("IdIconFamily"), "IdFamily", "Maison noble et rôle", "IdRowFamily"),
        ("Guilde", ic("IdIconGuild"), "IdGuild", "Guilde et grade", "IdRowGuild"),
    ]
    rows = []
    for r in range(2):
        cells = "\n".join(stat_tile(i, *tiles[r * 3 + i]) for i in range(3))
        rows.append(f'''          Group {{
            Anchor: (Height: {TILE_H}{", Top: 10" if r else ""});
            LayoutMode: Left;
{cells}
          }}''')
    pack_rows = 3
    return f'''      Group {{
        Anchor: (Height: 330);
        Background: (TexturePath: "ApCard.png", Border: 12);
        LayoutMode: Top;
        Group {{
          Anchor: (Height: 38);
          Background: #0a0e16(0.75);
          Label #ApTopTitle {{ Anchor: (Left: 0, Top: 0, Right: 0, Height: 38); Text: "Statut"; Style: (FontSize: 15, RenderBold: true, RenderUppercase: true, LetterSpacing: 2, TextColor: #efe6cf, HorizontalAlignment: Center, VerticalAlignment: Center); }}
          Group {{ Anchor: (Top: -7, Width: 24, Height: 12); Background: "ApOrnament.png"; }}
        }}
        Group {{ Anchor: (Height: 1); Background: #e8b34f(0.45); }}

        Group #ApStatusView {{
          LayoutMode: Top;
          Padding: (Horizontal: {PAD}, Top: 14);
{chr(10).join(rows)}
        }}

        Group #ApPackView {{
          LayoutMode: Top;
          Visible: false;
          Padding: (Horizontal: {PAD}, Top: 8);
          Group {{
            Anchor: (Height: 36);
            LayoutMode: Left;
{small_btn("ApPackBack", "Retour", 110, False, 4)}
            Group {{
              FlexWeight: 1;
              LayoutMode: Top;
              Label #ApPackTitle {{ Anchor: (Height: 20); Text: "Sac à dos"; Style: (FontSize: 14, RenderBold: true, RenderUppercase: true, LetterSpacing: 2, TextColor: #f2c45e, HorizontalAlignment: Center, VerticalAlignment: Center); }}
              Label #ApPackInfo {{ Anchor: (Height: 14); Style: (FontSize: 11, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #8a94a8, HorizontalAlignment: Center, VerticalAlignment: Center); }}
            }}
{small_btn("ApPackSort", "Trier", 80, False, 4)}
          }}
          ItemGrid #ApPackGrid {{
            Anchor: (Top: 8, Width: {grid_w(9) + 14}, Height: {pack_rows * SLOT + (pack_rows - 1) * SP + 4});
            SlotsPerRow: 9;
            AreItemsDraggable: true;
            ShowScrollbar: true;
            KeepScrollPosition: true;
            ScrollbarStyle: $C.@TranslucentScrollbarStyle;
            {GRID_STYLE}
            Padding: 2;
          }}
        }}
      }}'''


def inv_section(title, w):
    return f'''            {lbl(title, 12, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", f"Width: {w}")}
            Group {{ Anchor: (Width: 8, Height: 8, Top: 14); Background: "CardOrn.png"; }}'''


def inventory():
    packs = "\n".join(f'''            Button #ApPack{i} {{
              Anchor: (Width: 40, Height: 40, Left: 6);
              TooltipText: "{esc(t)}";
              TextTooltipStyle: $C.@DefaultTextTooltipStyle;
              Style: (Default: (Background: "ApSlot.png"), Hovered: (Background: "CharacterPanelButtonActive.png"), Sounds: $C.@ButtonSounds);
              Group #ApPackOn{i} {{ Background: (TexturePath: "NavTabActive.png", Border: 10); Visible: false; }}
              ItemIcon #ApPackIcon{i} {{ Anchor: (Left: 5, Top: 5, Width: 30, Height: 30); }}
              Group #ApPackLock{i} {{ Anchor: (Left: 0, Top: 0, Width: 40, Height: 40); Background: #05070b(0.62); Visible: false;
                Group {{ Anchor: (Left: 12, Top: 12, Width: 16, Height: 16); Background: "IconLock.png"; }} }}
            }}''' for i, (t, _) in enumerate(PACKS))
    nums = "\n".join(f'''            {lbl(str(i + 1), 12, "#c9d3e6", "OutlineColor: #000000(0.9)", f"Left: {2 + i * (SLOT + SP) + 5}, Top: 3, Width: 14, Height: 14")}'''
                     for i in range(9))
    right = f'''
          Group {{
            Anchor: (Right: 14, Top: 5, Width: 300, Height: 28);
            LayoutMode: Left;
            Group {{ FlexWeight: 1; }}
            {lbl("Trier", 11, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: End, VerticalAlignment: Center", "Width: 48")}
{small_btn("ApSortType", "Type", 62, False, 0)}
{small_btn("ApSortRarity", "Rareté", 76, False, 0)}
{small_btn("ApSortName", "Nom", 56, False, 0)}
          }}'''
    return f'''{card_open("ApInvCard", "Inventaire", 488, right)}
        Group {{
          LayoutMode: Top;
          Padding: (Horizontal: {PAD}, Top: 10);
          Group {{
            Anchor: (Height: 44);
            LayoutMode: Left;
{inv_section("Sacs à dos", 104)}
            Group {{ Anchor: (Width: 6); }}
{packs}
            Group {{ Anchor: (Width: 14); }}
            Button #PocheSlot {{
              Anchor: (Width: 40, Height: 40);
              TooltipText: "Poche dimensionnelle : 4 rangées qui ne se perdent jamais";
              TextTooltipStyle: $C.@DefaultTextTooltipStyle;
              Style: (Default: (Background: "ApSlot.png"), Hovered: (Background: "CharacterPanelButtonActive.png"), Sounds: $C.@ButtonSounds);
              Group {{ LayoutMode: CenterMiddle; ItemIcon #PocheSlotIcon {{ Anchor: (Width: 30, Height: 30); Visible: false; }} }}
            }}
            Label #ApStorageCount {{ FlexWeight: 1; Style: (FontSize: 13, RenderBold: true, TextColor: #9aa4b8, HorizontalAlignment: End, VerticalAlignment: Center); }}
          }}
          ItemGrid #ApStorageGrid {{
            Anchor: (Top: 6, Width: {grid_w(9) + 14}, Height: {4 * SLOT + 3 * SP + 4});
            SlotsPerRow: 9;
            AreItemsDraggable: true;
            ShowScrollbar: true;
            KeepScrollPosition: true;
            ScrollbarStyle: $C.@TranslucentScrollbarStyle;
            {GRID_STYLE}
            Padding: 2;
          }}
          Group {{
            Anchor: (Top: 10, Height: 28);
            LayoutMode: Left;
{inv_section("Barre d'action", 130)}
          }}
          Group {{
            Anchor: (Top: 4, Width: {grid_w(9)}, Height: {SLOT + 4});
            ItemGrid #ApHotbarGrid {{ Anchor: (Left: 0, Top: 0, Width: {grid_w(9)}, Height: {SLOT + 4}); SlotsPerRow: 9; AreItemsDraggable: true; {GRID_STYLE} Padding: 2; }}
{nums}
          }}
        }}
      }}'''


def panel():
    return f'''                    // >>> Apercu (scripts/system/gen_apercu_ui.py : modifier le script, pas ce bloc)
                    Group #TabApercu {{
      LayoutMode: Left;
      Anchor: (Height: 866);
      Visible: true;

      // ===== centre : statut / sac a dos, inventaire (gui/tabs/ApercuTab), gestes. Armure et utilitaires : carte du
      // personnage (scripts/system/gen_menu_ui.py) =====
      Group {{
        Anchor: (Width: {LEFT_W});
        LayoutMode: Top;
{status_card()}
      Group {{ Anchor: (Height: 12); }}
{inventory()}
{hints()}
      }}

      Group {{ Anchor: (Width: 14); }}

      // ===== droite : metiers (titre sans carte, comme « Professions » de la reference) ; a la place, fiche de l'objet
      // d'artisan survole (#ApItemView, 2026-12-06 : les grilles du mod ne portent pas l'infobulle de l'objet) =====
      Group {{
        Anchor: (Width: {RIGHT_W});
        LayoutMode: Top;
{item_view()}
      Group #ApMetView {{
        LayoutMode: Top;
        {lbl("Métiers", 15, "#e8b34f", "RenderUppercase: true, LetterSpacing: 2, HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 24")}
        Label #ApMetTotal {{ Anchor: (Height: 18); Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #c4ccd8, HorizontalAlignment: Center, VerticalAlignment: Center); }}
        Label #ApMetCount {{ Anchor: (Height: 16); Style: (FontSize: 11, RenderBold: true, TextColor: #8a94a8, HorizontalAlignment: Center, VerticalAlignment: Center); }}
        Group {{ Anchor: (Top: 6, Height: 1); Background: #8a9cc0(0.25); }}
        Group {{ Anchor: (Height: 10); }}
        Group {{
          LayoutMode: Top;
          Padding: (Left: {(RIGHT_W - COLS * CARD_W - (COLS - 1) * GAP) // 2});
{metier_rows()}
        }}
      }}
      }}
                    }}
                    // <<< Apercu
'''


NAV_BTN = '''      Button #TabBtnApercu {
        Anchor: (Width: 104);
        Style: (Default: (Background: #000000(0)), Hovered: (Background: (TexturePath: "NavTabHover.png", Border: 8)), Sounds: $C.@ButtonSounds);

        Group #TabOnApercu {
          Background: (TexturePath: "NavTabActive.png", Border: 10);
          Visible: true;
          Group { Anchor: (Width: 14, Height: 7, Bottom: -7); Background: "NavNotch.png"; }
        }
        Label #TabLblApercu {
          Text: "Aperçu";
          Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #ffffff, HorizontalAlignment: Center, VerticalAlignment: Center);
        }
      }
'''

s = open(UI, encoding="utf-8").read()

# 1. bouton de la barre d'onglets, en tete
if "#TabBtnApercu" not in s:
    a = s.index("      Button #TabBtnCompetences {")
    s = s[:a] + NAV_BTN + "\n" + s[a:]
    # l'Apercu devient l'onglet ouvert : Competences eteint
    s = s.replace('''        Group #TabOnCompetences {
          Background: (TexturePath: "NavTabActive.png", Border: 10);
          Visible: true;''', '''        Group #TabOnCompetences {
          Background: (TexturePath: "NavTabActive.png", Border: 10);
          Visible: false;''', 1)
    s = re.sub(r'(Label #TabLblCompetences \{\s*Text: "Compétences";\s*Style: \([^)]*TextColor: )#ffffff', r'\1#9aa3b5', s, 1)
    s = re.sub(r'(Group #TabCompetences \{\s*LayoutMode: Top;\s*Visible: )true;', r'\1false;', s, 1)
    s = s.replace('''        Label #ContentTitle {
          Text: "Compétences";''', '''        Label #ContentTitle {
          Text: "Aperçu";''', 1)

# 2. panneaux
block = panel() + notifs()
if "// >>> Apercu" in s:
    a = s.index("                    // >>> Apercu")
    end = "                    // <<< Notifs\n" if "// <<< Notifs" in s else "                    // <<< Apercu\n"
    b = s.index(end) + len(end)
    s = s[:a] + block + s[b:]
else:
    a = s.index("                    Group #TabCompetences {")
    s = s[:a] + block + "\n" + s[a:]

open(UI, "w", encoding="utf-8").write(s)
import importlib.util as _ilu  # polices grossies (scripts/system/ui_textes.py, 2026-12-01)
_spec = _ilu.spec_from_file_location("ui_textes", os.path.join(os.path.dirname(os.path.abspath(__file__)), "ui_textes.py"))
_ut = _ilu.module_from_spec(_spec); _spec.loader.exec_module(_ut); _ut.apply(UI)
t = re.sub(r'"(\\.|[^"\\])*"', '', s)
t = re.sub(r'//[^\n]*', '', t)
assert t.count("{") == t.count("}"), "accolades desequilibrees"
print(f"Onglet Apercu ecrit ({len(metiers)} metiers) dans {UI}")
