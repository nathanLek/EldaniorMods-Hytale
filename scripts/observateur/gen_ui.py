#!/usr/bin/env python3
"""
Interfaces de l'Observateur, refaites le 2026-11-17 pour suivre le style du mod :
  Hud/ArkiesDomini.ui         carte de l'entite visee (hud/ArkiesDominiHud.java) : style des cartes de quete du HUD
                              (Quest/QuestHud.ui : contour colore, fond QHudPatch, blason de rang QHudRank<R>), a droite SOUS le
                              panneau de groupe (Party/PartyHud.ui : 210 x 310 en haut a droite) pour ne jamais le chevaucher.
  Classes/SansVisage.ui       fenetre de la rune Sans Visage (classes/observateur/SansVisagePage.java)
  System/SystemPage.ui        #TabObservateur : Cour de l'Observateur, panneau du menu Systeme (classes/observateur/ObservateurCourTab.java)
  Classes/Observateur.ui      proposition recue par le joueur nomme (classes/observateur/ObservateurOfferPage.java)
Les deux fenetres reprennent le menu Systeme (System/SystemPage.ui) : cadre dore @GoldContainer, titres de section a carre
dore, rangees GoldPanelPatch a liseret, cases CharacterPanelButton, boutons standard du jeu ($C.@TextButton...).
Modeles 3D : ItemPreviewComponent (propriete ItemId), portraits de scripts/observateur/gen_visages.py.
IDs apres # : lettres et chiffres seulement (sinon le client refuse tout le document).

Usage : python3 scripts/observateur/gen_ui.py
"""
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
UI = os.path.join(ROOT, 'src', 'main', 'resources', 'Common', 'UI', 'Custom')

# palette du menu Systeme et des cartes de quete
GOLD, GOLD_T, GOLD_NAME, CAPTION, VALUE, BODY, MUTED = '#c99436', '#e8b34f', '#f0d58c', '#878e9c', '#d1dae6', '#a9b8c8', '#77879d'
QUEST_GOLD, QUEST_TEXT = '#f2c45e', '#b8c2d0'
RANKS = ['F', 'E', 'D', 'C', 'B', 'A', 'S', 'SS', 'EX']
STAT_ICONS = ['Force', 'Vitalite', 'Intelligence', 'Endurance', 'Agilite', 'Chance']
STAT_TIPS = ['Force', 'Vitalité', 'Intelligence', 'Endurance', 'Agilité', 'Chance']


def ind(block, n):
    pad = ' ' * n
    return '\n'.join(pad + line if line.strip() else line for line in block.split('\n'))


def lbl(id_=None, text='', size=12, color=VALUE, bold=False, height=None, top=None, width=None, flex=False, extra='',
        visible=None):
    a = [f'Height: {height}'] if height else []
    if top is not None:
        a.append(f'Top: {top}')
    if width:
        a.append(f'Width: {width}')
    parts = [f'Anchor: ({", ".join(a)});'] if a else []
    if flex:
        parts.append('FlexWeight: 1;')
    if visible is not None:
        parts.append(f'Visible: {visible};')
    parts.append(f'Text: "{text}";')
    parts.append(f'Style: (FontSize: {size}, TextColor: {color}, RenderBold: {"true" if bold else "false"}{extra});')
    return f'Label{" #" + id_ if id_ else ""} {{ {" ".join(parts)} }}'


# =====================================================================================
# Kit des fenetres (menu Systeme)
# =====================================================================================

GOLD_CONTAINER = '''// Cadre des fenetres du menu Systeme (System/SystemPage.ui, @GoldContainer), textures du dossier System.
@GoldContainer = Group {
  Group #FrameTitle {
    Anchor: (Height: 38, Top: 0);
    Background: (TexturePath: "../System/GoldHeader.png", HorizontalBorder: 50, VerticalBorder: 0);
  }
  Group #FrameBody {
    Anchor: (Top: 38);
    Background: (TexturePath: "../System/GoldPatch.png", Border: 23);
  }
  Group #FrameDecoTop {
    Anchor: (Width: 236, Height: 11, Top: -12);
    Background: "../System/GoldDecorationTop.png";
  }
  Group #Title {
    Anchor: (Height: 38, Top: 0);
    Padding: (Top: 7);
  }
  Group #Content {
    LayoutMode: Top;
    Anchor: (Top: 38);
    Padding: (Full: 17);
  }
  Group #FrameDecoBottom {
    Anchor: (Width: 236, Height: 11, Bottom: -6);
    Background: "../System/GoldDecorationBottom.png";
  }
};'''


def window(frame_id, title, width, height, content, comment):
    return f'''$C = "../Common.ui";

$C.@PageOverlay {{}}

// {comment}
// Genere par scripts/observateur/gen_ui.py : modifier le script, pas ce fichier.
{GOLD_CONTAINER}

Group {{
  LayoutMode: Center;

  Group {{
    Anchor: (Height: {height});
    LayoutMode: Left;

    @GoldContainer #{frame_id} {{
      Anchor: (Width: {width}, Height: {height});

      #Title {{
        Label {{
          Text: "{title}";
          Style: (...$C.@TitleStyle, HorizontalAlignment: Center);
          Padding: (Horizontal: 19);
        }}
      }}

      #Content {{
        LayoutMode: Top;
{ind(content, 8)}
      }}
    }}
  }}
}}
'''


def section(title, top=10, id_=None):
    gid = f' #{id_}' if id_ else ''
    return f'''Group{gid} {{
  Anchor: (Top: {top}, Height: 18);
  LayoutMode: Left;
  Group {{ Anchor: (Width: 6, Height: 6, Top: 6); Background: {GOLD}; }}
  Label {{ Anchor: (Left: 6); FlexWeight: 1; Text: "{title}"; Style: (TextColor: {GOLD_T}, FontSize: 13, RenderBold: true, RenderUppercase: true); }}
}}
Group {{ Anchor: (Top: 4, Height: 2); Background: {GOLD}(0.18); }}'''


def divider(top=8):
    return f'Group {{ Anchor: (Top: {top}, Height: 2); Background: {GOLD}(0.18); }}'


def badge(inner, size=46):
    return f'''Group {{
  Anchor: (Width: {size}, Height: {size});
  Background: "../System/CharacterPanelButton.png";
  LayoutMode: CenterMiddle;
{ind(inner, 2)}
}}'''


def btn(kind, id_, text, width=None, visible=None):
    """Bouton standard du jeu : TextButton, SecondaryTextButton, CancelTextButton, SmallSecondaryTextButton."""
    a = f'\n  @Anchor = Anchor(Width: {width});' if width else ''
    v = f'\n  Visible: {visible};' if visible is not None else ''
    return f'''$C.@{kind} #{id_} {{
  @Text = "{text}";{a}{v}
}}'''


def field(id_, placeholder, width=None, height=30):
    w = f'Width: {width}, ' if width else ''
    flex = '' if width else '\n  FlexWeight: 1;'
    return f'''$C.@TextField #{id_} {{
  Anchor: ({w}Height: {height});{flex}
  PlaceholderText: "{placeholder}";
}}'''


def gold_row(id_, inner, height, top=6, visible='false', bar_id=None, bar=GOLD):
    bid = f' #{bar_id}' if bar_id else ''
    return f'''Group #{id_} {{
  Anchor: (Top: {top}, Height: {height});
  LayoutMode: Left;
  Background: (TexturePath: "../System/GoldPanelPatch.png", Border: 4);
  Visible: {visible};
  Group{bid} {{ Anchor: (Width: 4); Background: {bar}; }}
{ind(inner, 2)}
}}'''


def tab(id_, text, on_id, width=170):
    return f'''Group {{
  Anchor: (Width: {width});
  LayoutMode: Top;
  TextButton #{id_} {{
    Text: "{text}";
    Anchor: (Height: 31);
    Style: (Default: (LabelStyle: (FontSize: 13, TextColor: #c9d1dc, HorizontalAlignment: Center, VerticalAlignment: Center, RenderBold: true, RenderUppercase: true, LetterSpacing: 1)), Hovered: (LabelStyle: (FontSize: 13, TextColor: #FFD700, HorizontalAlignment: Center, VerticalAlignment: Center, RenderBold: true, RenderUppercase: true, LetterSpacing: 1)));
    Background: #141a24(0.85);
  }}
  Group #{on_id} {{ Anchor: (Height: 3); Background: {GOLD_T}; Visible: false; }}
}}'''


def pager(prefix):
    return f'''Group {{
  Anchor: (Top: 8, Height: 32);
  LayoutMode: Left;
{ind(btn("SmallSecondaryTextButton", prefix + "Prev", "< Précédent", 140), 2)}
  Group {{ FlexWeight: 1; }}
  {lbl(prefix + "Page", "", 13, "#FFD700", True, extra=", HorizontalAlignment: Center, VerticalAlignment: Center")}
  Group {{ FlexWeight: 1; }}
{ind(btn("SmallSecondaryTextButton", prefix + "Next", "Suivant >", 140), 2)}
}}'''


# =====================================================================================
# HUD : carte de l'entite visee (style carte de quete)
# =====================================================================================

HUD_W, HUD_ROWS = 320, 6


def hud():
    badges = '\n'.join(
        f'          Group #AdBadge{r} {{ Anchor: (Left: 0, Top: 0, Width: 58, Height: 58); Background: (TexturePath: "../Quest/QHudRank{r}.png"); Visible: false; }}'
        for r in RANKS)
    chips = []
    for row in range(2):
        cells = []
        for col in range(3):
            i = row * 3 + col
            cells.append(f'''      Group {{
        FlexWeight: 1;
        LayoutMode: Left;
        Group {{ Anchor: (Width: 20, Height: 20); Background: "../System/CharacterPanelStatIconBackground.png";
          Group {{ Background: "../System/StatIcon{STAT_ICONS[i]}.png"; }}
        }}
        {lbl("AdS" + str(i), "", 12, VALUE, True, extra=", VerticalAlignment: Center")[:-1]} Anchor: (Left: 6); FlexWeight: 1; }}
      }}''')
        chips.append(f'''    Group {{
      Anchor: (Top: {0 if row == 0 else 4}, Height: 20);
      LayoutMode: Left;
{chr(10).join(cells)}
    }}''')
    rows = '\n'.join(f'''    Group #AdR{i} {{
      Anchor: (Height: 18);
      LayoutMode: Left;
      Visible: false;
      Group {{ Anchor: (Width: 5, Height: 5, Top: 7); Background: {GOLD}; }}
      {lbl("AdL" + str(i), "", 12, QUEST_TEXT, True, extra=", VerticalAlignment: Center")[:-1]} Anchor: (Left: 8); FlexWeight: 1; }}
    }}''' for i in range(HUD_ROWS))
    return f'''// Carte de l'entite visee pendant la rune Arkies Domini (hud/ArkiesDominiHud.java), style des cartes de quete du HUD.
// Genere par scripts/observateur/gen_ui.py : modifier le script, pas ce fichier.
// Place : a droite, SOUS le panneau de groupe (Party/PartyHud.ui, 210 x 310 en haut a droite, bas a ~320 px).
// Contour #AdPanel et type #AdKind colores par le serveur (joueur, PNJ, creature) ; blason = rang de menace (F a EX).
// La zone (Height) n'est qu'une reservation : LayoutMode Top pour que #AdPanel prenne la hauteur de son contenu (sans lui,
// le contour colore s'etirait sur toute la zone : « fond rose trop grand », 2026-11-17).
Group {{
  Anchor: (Right: 10, Top: 334, Width: {HUD_W}, Height: 420);
  LayoutMode: Top;

  Group #AdPanel {{
    Visible: false;
    LayoutMode: Top;
    Padding: (Full: 2);
    Background: {QUEST_GOLD};

    Group {{
      LayoutMode: Top;
      Background: (TexturePath: "../Quest/QHudPatch.png", Border: 16);
      Padding: (Left: 8, Right: 12, Top: 8, Bottom: 8);

      // ---- en-tete : blason du rang, type, nom
      Group {{
        Anchor: (Height: 58);
        LayoutMode: Left;
        Group {{
          Anchor: (Width: 58, Height: 58);
{badges}
          Label #AdRankLetter {{
            Anchor: (Left: 0, Top: 0, Width: 58, Height: 58);
            Text: "?";
            Style: (FontName: "Secondary", FontSize: 24, RenderBold: true, TextColor: #ffe98a, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 14);
          }}
        }}
        Group {{ Anchor: (Width: 2); }}
        Group #AdRankLine {{ Anchor: (Width: 2); Background: {QUEST_GOLD}; }}
        Group {{
          FlexWeight: 1;
          LayoutMode: Top;
          Padding: (Left: 10, Top: 4);
          Label #AdKind {{
            Anchor: (Height: 16);
            Style: (FontSize: 10, RenderBold: true, RenderUppercase: true, TextColor: {QUEST_GOLD}, VerticalAlignment: Center, LetterSpacing: 1);
          }}
          Label #AdTitle {{
            Anchor: (Height: 22);
            Style: (FontSize: 16, RenderBold: true, TextColor: {QUEST_GOLD}, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11);
          }}
          Label #AdSub {{
            Anchor: (Height: 16);
            Style: (FontSize: 11, RenderBold: true, TextColor: {MUTED}, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
          }}
        }}
      }}
      Group {{ Anchor: (Top: 4, Height: 1); Background: #ffffff(0.14); }}

      // ---- modele 3D a gauche ; vie, mana, classe, rang a droite
      Group {{
        Anchor: (Top: 6, Height: 112);
        LayoutMode: Left;
        Group {{
          Anchor: (Width: 96, Height: 112);
          LayoutMode: Top;
          Padding: (Full: 1);
          Background: #ffffff(0.12);
          Group {{
            FlexWeight: 1;
            LayoutMode: Top;
            Background: #0b0e14(0.88);
            ItemPreviewComponent #AdModel {{
              Anchor: (Height: 110);
              Visible: false;
            }}
            Group #AdNoModel {{
              Anchor: (Height: 110);
              LayoutMode: Middle;
              {lbl(None, "?", 40, "#3a4256", True, extra=", HorizontalAlignment: Center, VerticalAlignment: Center")}
            }}
          }}
        }}
        Group {{
          FlexWeight: 1;
          LayoutMode: Top;
          Padding: (Left: 10);
          Group {{ Anchor: (Height: 14); LayoutMode: Left;
            {lbl(None, "Vie", 10, "#e07070", True, flex=True, extra=", RenderUppercase: true")}
            {lbl("AdHpText", "", 10, "#f0d0d0", True, flex=True, extra=", HorizontalAlignment: End")}
          }}
          Group {{ Anchor: (Top: 2, Height: 8); Background: #333a47;
            ProgressBar #AdHp {{ BarTexturePath: "../Party/HPFill.png"; Value: 1.0; }}
          }}
          Group #AdManaRow {{
            Anchor: (Top: 5, Height: 24);
            LayoutMode: Top;
            Group {{ Anchor: (Height: 14); LayoutMode: Left;
              {lbl(None, "Mana", 10, "#7aa8e8", True, flex=True, extra=", RenderUppercase: true")}
              {lbl("AdManaText", "", 10, "#d0dcf0", True, flex=True, extra=", HorizontalAlignment: End")}
            }}
            Group {{ Anchor: (Top: 2, Height: 8); Background: #1a2030;
              ProgressBar #AdMana {{ BarTexturePath: "../Status/MPFill.png"; Value: 1.0; }}
            }}
          }}
          Group {{ Anchor: (Top: 7, Height: 1); Background: #ffffff(0.10); }}
          {lbl("AdClass", "", 12, GOLD_NAME, True, height=18, top=5, extra=", ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9")}
          {lbl("AdRank", "", 11, BODY, False, height=16, extra=", ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9")}
        }}
      }}

      // ---- caracteristiques (joueurs) : icones du menu Systeme
      Group #AdStats {{
        Anchor: (Top: 8);
        LayoutMode: Top;
{chr(10).join(chips)}
      }}

      Group {{ Anchor: (Top: 7, Height: 1); Background: #ffffff(0.14); }}

      // ---- details (lignes masquees si vides)
      Group {{
        Anchor: (Top: 4);
        LayoutMode: Top;
{rows}
      }}

      // ---- pied : distance, mur
      Group {{
        Anchor: (Top: 4, Height: 16);
        LayoutMode: Left;
        {lbl("AdDist", "", 11, MUTED, True, flex=True, extra=", VerticalAlignment: Center")}
        {lbl("AdWall", "", 10, "#e05050", True, width=120, extra=", RenderUppercase: true, HorizontalAlignment: End, VerticalAlignment: Center")}
      }}
    }}
  }}
}}
'''


# =====================================================================================
# Fenetre Sans Visage
# =====================================================================================

TILES, COLS = 15, 3


def sans_visage():
    tabs = []
    for i in range(4):
        tabs.append(tab(f'SvTab{i}', '', f'SvTabOn{i}', 150))
        if i < 3:
            tabs.append('Group { Anchor: (Width: 6); }')
    rows = []
    for r in range(TILES // COLS):
        cells = []
        for c in range(COLS):
            i = r * COLS + c
            cells.append(f'''Button #SvT{i} {{
  FlexWeight: 1;
  LayoutMode: Left;
  Visible: false;
  Style: (Default: (Background: PatchStyle(TexturePath: "../System/GoldPanelPatch.png", Border: 4)), Hovered: (Background: PatchStyle(TexturePath: "../System/GoldPanelHover.png", Border: 4)), Sounds: $C.@ButtonSounds);
  Group #SvTBar{i} {{ Anchor: (Width: 4); Background: {GOLD}(0.45); }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 10, Right: 6, Top: 6);
    {lbl("SvTL" + str(i), "", 13, GOLD_NAME, True, height=18, extra=", ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9")}
    {lbl("SvTS" + str(i), "", 11, BODY, False, height=15, extra=", ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8")}
  }}
}}''')
            if c < COLS - 1:
                cells.append('Group { Anchor: (Width: 6); }')
        rows.append(f'''Group {{
  Anchor: (Top: 6, Height: 50);
  LayoutMode: Left;
{ind(chr(10).join(cells), 2)}
}}''')

    left = f'''Group {{
  Anchor: (Width: 320);
  LayoutMode: Top;
{ind(section("Aperçu", 0), 2)}
  Group {{
    Anchor: (Top: 6, Height: 272);
    LayoutMode: Top;
    Padding: (Full: 1);
    Background: #ffffff(0.12);
    Group {{
      FlexWeight: 1;
      LayoutMode: Top;
      Background: #0b0e14(0.88);
      ItemPreviewComponent #SvPreview {{
        Anchor: (Height: 238);
        Visible: false;
      }}
      Group #SvNoPreview {{
        Anchor: (Height: 238);
        LayoutMode: Middle;
        {lbl(None, "?", 64, "#3a4256", True, extra=", HorizontalAlignment: Center, VerticalAlignment: Center")}
      }}
      {lbl("SvPreviewName", "", 14, GOLD_NAME, True, height=30, extra=", HorizontalAlignment: Center, VerticalAlignment: Center")}
    }}
  }}
  Group {{ Anchor: (Height: 8); }}
{ind(btn("TextButton", "SvWear", "Choisissez un visage"), 2)}
  Group {{
    Anchor: (Top: 6, Height: 32);
    LayoutMode: Left;
{ind(btn("SmallSecondaryTextButton", "SvRandom", "Au hasard", 140), 4)}
    Group {{ FlexWeight: 1; }}
{ind(btn("SmallSecondaryTextButton", "SvReveal", "Mon vrai visage", 170), 4)}
  }}
{ind(section("Nom d'emprunt", 14), 2)}
  Group {{
    Anchor: (Top: 8, Height: 32);
    LayoutMode: Left;
{ind(field("SvName", "Nom au-dessus de vous", height=32), 4)}
    Group {{ Anchor: (Width: 6); }}
{ind(btn("SmallSecondaryTextButton", "SvNameOk", "OK", 60), 4)}
    Group {{ Anchor: (Width: 4); }}
{ind(btn("SmallSecondaryTextButton", "SvNameOff", "Retirer", 90), 4)}
  }}
{ind(section("Classe apparente", 14), 2)}
  Group {{
    Anchor: (Top: 8, Height: 32);
    LayoutMode: Left;
    $C.@DropdownBox #SvClass {{
      Anchor: (Width: 160, Height: 30);
    }}
    Group {{ Anchor: (Width: 6); }}
{ind(btn("SmallSecondaryTextButton", "SvClassOk", "OK", 60), 4)}
    Group {{ Anchor: (Width: 4); }}
{ind(btn("SmallSecondaryTextButton", "SvClassOff", "Retirer", 90), 4)}
  }}
}}'''

    right = f'''Group {{
  FlexWeight: 1;
  LayoutMode: Top;
  Group {{
    Anchor: (Height: 34);
    LayoutMode: Left;
    Group {{ FlexWeight: 1; }}
{ind(chr(10).join(tabs), 4)}
    Group {{ FlexWeight: 1; }}
  }}
  Group {{
    Anchor: (Top: 10, Height: 32);
    LayoutMode: Left;
{ind(field("SvSearch", "Rechercher : ours, kweebec, squelette...", height=32), 4)}
    Group {{ Anchor: (Width: 6); }}
{ind(btn("SmallSecondaryTextButton", "SvSearchBtn", "Chercher", 120), 4)}
  }}
  {lbl("SvCount", "", 12, CAPTION, False, height=20, top=6, extra=", VerticalAlignment: Center")}
{ind(chr(10).join(rows), 2)}
{ind(pager("Sv"), 2)}
}}'''

    content = f'''// ---- etat actuel : case de la rune, visage / nom / classe portes
Group {{
  Anchor: (Height: 54);
  LayoutMode: Left;
{ind(badge('ItemIcon #SvIcon { Anchor: (Width: 38, Height: 38); }', 50), 2)}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 12, Top: 4);
    {lbl("SvState", "", 15, GOLD_NAME, True, height=22, extra=", ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10")}
    {lbl("SvState2", "", 12, BODY, False, height=18, extra=", ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9")}
  }}
}}
{divider(10)}
Group {{
  Anchor: (Top: 12);
  FlexWeight: 1;
  LayoutMode: Left;
{ind(left, 2)}
  Group {{ Anchor: (Width: 18); }}
  Group {{ Anchor: (Width: 2); Background: {GOLD}(0.18); }}
  Group {{ Anchor: (Width: 18); }}
{ind(right, 2)}
}}
{divider(8)}
Group {{
  Anchor: (Top: 8, Height: 44);
  LayoutMode: Left;
  {lbl("SvHint", "", 12, CAPTION, False, flex=True, extra=", VerticalAlignment: Center, Wrap: true")}
  Group {{ Anchor: (Width: 10); }}
{ind(btn("SecondaryTextButton", "SvCour", "Ma charge", 170), 2)}
  Group {{ Anchor: (Width: 8); }}
{ind(btn("SecondaryTextButton", "SvClose", "Fermer", 130), 2)}
}}'''
    return window('SvFrame', 'Sans Visage', 1080, 780, content,
                  "Fenetre de la rune Sans Visage de l'Observateur (classes/observateur/SansVisagePage), style du menu Systeme.")


# =====================================================================================
# Cour de l'Observateur
# =====================================================================================

PICK_ROWS = 20   # = ObservateurCourTab.ROWS ; liste a defilement depuis le 2026-12-03 (plus de pages)


def pages_kit():
    """Briques des onglets v4 du menu (cartes ApCard, tuiles, boutons) : scripts/system/gen_pages_ui.py, sans son main()."""
    path = os.path.join(ROOT, 'scripts', 'system', 'gen_pages_ui.py')
    src = open(path, encoding='utf-8').read()
    src = src[:src.rindex('\nmain()')]
    ns = {'__file__': path, '__name__': 'gen_pages_kit'}
    exec(compile(src, path, 'exec'), ns)
    return ns


OC_CHARGE = [
    "Classe unique, Légendaire : toutes les armes et toutes les runes du royaume.",
    "Arkies Domini : voit tout à 100 blocs, caractéristiques doublées.",
    "Sans Visage : déguisement et nom d'emprunt au-dessus de la tête.",
    "Marché noir ouvert ; territoire Luo sans plaque.",
    "Un seul Observateur par trône. Le souverain peut le révoquer ou l'exécuter.",
]


def cour():
    """Cour de l'Observateur, refaite le 2026-12-03 (« ameliore la fenetre de l'Observateur ») dans le style des onglets v4 :
    bandeau (rune, trone, role, choix du trone pour un admin), 3 tuiles (les deux trones, votre role), a gauche la carte
    d'action (Votre Observateur : tete du joueur, infos, Revoquer / Executer ; Nommer : liste qui defile ; Votre serment :
    nom d'emprunt, rendre son titre), a droite « La charge » (privileges) et le dernier message."""
    k = pages_kit()
    lbl2, tbtn, card, tile, section, indent = k['lbl'], k['tbtn'], k['card'], k['tile'], k['section'], k['indent']
    W = k['W']
    LEFT_W, RIGHT_W = 600, W - 600 - 12

    banner = f'''Group {{
  Anchor: (Height: 96);
  Background: (TexturePath: "ApCard.png", Border: 12);
  LayoutMode: Left;
  Padding: (Horizontal: 16, Vertical: 12);
  Group {{
    Anchor: (Width: 72, Height: 72);
    Background: "ApSlot.png";
    LayoutMode: CenterMiddle;
    ItemIcon #OcIcon {{ Anchor: (Width: 60, Height: 60); }}
  }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 16, Top: 6);
    {lbl2(None, 20, "#f2c45e", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11", "Height: 30", "OcSub")}
    {lbl2(None, 13, "#9aa4b8", "VerticalAlignment: Center, Wrap: true", "Height: 34", "OcLead")}
  }}
  Group #OcAdminRow {{
    Anchor: (Width: 260);
    LayoutMode: Top;
    Visible: false;
    Padding: (Top: 2);
    {lbl2("Trône (admin)", 10, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 18")}
    Group {{
      Anchor: (Top: 6, Height: 32);
      LayoutMode: Center;
      {tbtn("OcThroneRoi", "Roi", 124, 32, "plain", "", None, 11)}
      Group {{ Anchor: (Width: 8); }}
      {tbtn("OcThroneEmp", "Empereur", 124, 32, "plain", "", None, 11)}
    }}
  }}
}}'''
    tw = (W - 24) // 3
    tiles = f'''Group {{
  Anchor: (Height: 74);
  LayoutMode: Left;
{indent(tile("Trône du Roi", "OcTRoi", tw), 2)}
  Group {{ Anchor: (Width: 12); }}
{indent(tile("Trône de l'Empereur", "OcTEmp", tw), 2)}
  Group {{ Anchor: (Width: 12); }}
{indent(tile("Votre rôle", "OcTRole", tw, value_color="#f2c45e"), 2)}
}}'''

    # ---- votre Observateur (souverain)
    holder = f'''Group #OcHolderCard {{
  LayoutMode: Top;
  Visible: false;
  Group {{
    Anchor: (Height: 132);
    LayoutMode: Left;
    Group {{
      Anchor: (Width: 120, Height: 120);
      Group {{ Anchor: (Left: 18, Top: 18, Width: 84, Height: 84); Background: "../Hud/HudPortraitBack.png"; }}
      {lbl2(None, 34, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center", "Left: 18, Top: 18, Width: 84, Height: 84", "OcHolderInitial")}
      Group #OcHolderPortraitSlot {{ Anchor: (Left: 18, Top: 18, Width: 84, Height: 84); }}
      Group {{ Anchor: (Left: 0, Top: 0, Width: 120, Height: 120); Background: "../Hud/HudMedallion.png"; }}
    }}
    Group {{
      FlexWeight: 1;
      LayoutMode: Top;
      Padding: (Left: 14, Top: 16);
      {lbl2(None, 22, "#ffffff", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 12", "Height: 30", "OcHolderName")}
      Group {{
        Anchor: (Top: 6, Height: 22);
        LayoutMode: Left;
        Group #OcHolderBar {{ Anchor: (Width: 10, Height: 10, Top: 6); Background: #7ed47e; }}
        {lbl2(None, 11, "#7ed47e", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Left: 8, Width: 200", "OcHolderState")}
      }}
      {lbl2("Votre ombre : il ne répond qu'à vous.", 12, "#8a94a8", "VerticalAlignment: Center", "Top: 6, Height: 18")}
    }}
  }}
{indent(section("Fiche"), 2)}
  Group {{ Anchor: (Height: 6); }}
  Group {{ Anchor: (Height: 36); Background: #ffffff(0.035); Padding: (Horizontal: 10); LayoutMode: Left;
    Group {{ Anchor: (Width: 8, Height: 8, Top: 14); Background: "CardOrn.png"; }}
    {lbl2(None, 13, "#c4ccd8", "VerticalAlignment: Center", "Left: 10", "OcHolderInfo0")[:-2]} FlexWeight: 1; }} }}
  Group {{ Anchor: (Height: 36); Padding: (Horizontal: 10); LayoutMode: Left;
    Group {{ Anchor: (Width: 8, Height: 8, Top: 14); Background: "CardOrn.png"; }}
    {lbl2(None, 13, "#c4ccd8", "VerticalAlignment: Center", "Left: 10", "OcHolderInfo1")[:-2]} FlexWeight: 1; }} }}
  Group {{ Anchor: (Height: 36); Background: #ffffff(0.035); Padding: (Horizontal: 10); LayoutMode: Left;
    Group {{ Anchor: (Width: 8, Height: 8, Top: 14); Background: "CardOrn.png"; }}
    {lbl2(None, 13, "#c4ccd8", "VerticalAlignment: Center", "Left: 10", "OcHolderInfo2")[:-2]} FlexWeight: 1; }} }}
  Group {{ Anchor: (Height: 18); }}
{indent(section("Sa vie est entre vos mains"), 2)}
  {lbl2(None, 12, "#878e9c", "VerticalAlignment: Center, Wrap: true", "Top: 6, Height: 40", "OcHolderWarn")}
  Group {{
    Anchor: (Top: 10, Height: 36);
    LayoutMode: Left;
    {tbtn("OcRevoke", "Révoquer", 200, 36, "plain")}
    Group {{ FlexWeight: 1; }}
    {tbtn("OcExecute", "Exécuter", 240, 36, "danger")}
  }}
}}'''

    # ---- nommer un Observateur : liste des joueurs en ligne, qui defile
    rows = []
    for i in range(PICK_ROWS):
        rows.append(f'''Group #OcP{i} {{
  Anchor: (Height: 58, Bottom: 6);
  Visible: false;
  Background: (TexturePath: "ApTile.png", Border: 8);
  LayoutMode: Left;
  Padding: (Horizontal: 10, Vertical: 7);
  Group {{
    Anchor: (Width: 44, Height: 44);
    Background: "ApSlot.png";
    {lbl2(None, 18, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center", "Left: 0, Top: 0, Width: 44, Height: 44", f"OcPI{i}")}
  }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 12, Top: 2);
    {lbl2(None, 15, "#eef2f8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "Height: 22", f"OcPL{i}")}
    {lbl2(None, 11, "#8a94a8", "VerticalAlignment: Center", "Height: 18", f"OcPS{i}")}
  }}
  Group {{ Anchor: (Width: 132); LayoutMode: Middle;
    {tbtn(f"OcPB{i}", "Proposer", 124, 32, "gold", "", None, 11)} }}
}}''')
    pick = f'''Group #OcPickCard {{
  LayoutMode: Top;
  FlexWeight: 1;
  Visible: false;
  {lbl2(None, 12, "#9aa4b8", "VerticalAlignment: Center, Wrap: true", "Height: 40", "OcPickInfo")}
  Group {{ Anchor: (Height: 6); }}
  Group {{
    FlexWeight: 1;
    LayoutMode: TopScrolling;
    ScrollbarStyle: $C.@DefaultScrollbarStyle;
    Padding: (Right: 8);
{indent(chr(10).join(rows), 4)}
  }}
}}'''

    # ---- l'Observateur lui-meme
    selfc = f'''Group #OcSelfCard {{
  LayoutMode: Top;
  Visible: false;
  Group {{
    Anchor: (Height: 96);
    Background: (TexturePath: "ApTile.png", Border: 8);
    LayoutMode: Top;
    Padding: (Horizontal: 16, Vertical: 12);
    {lbl2(None, 18, "#f2c45e", "VerticalAlignment: Center", "Height: 26", "OcSelfTitle")}
    {lbl2(None, 12, "#c4ccd8", "VerticalAlignment: Center, Wrap: true", "Top: 4, Height: 40", "OcSelfInfo")}
  }}
  Group {{ Anchor: (Height: 18); }}
{indent(section("Nom d'emprunt"), 2)}
  {lbl2("Le nom affiché au-dessus de votre tête à la place du vôtre.", 12, "#8a94a8", "VerticalAlignment: Center", "Top: 4, Height: 20")}
  Group {{
    Anchor: (Top: 8, Height: 38);
    LayoutMode: Left;
    $C.@TextField #OcAlias {{
      Anchor: (Height: 36);
      FlexWeight: 1;
      PlaceholderText: "Nom d'emprunt";
    }}
  }}
  Group {{
    Anchor: (Top: 8, Height: 34);
    LayoutMode: Left;
    {tbtn("OcAliasOk", "Prendre ce nom", 220, 34, "gold")}
    Group {{ Anchor: (Width: 8); }}
    {tbtn("OcAliasOff", "Reprendre mon vrai nom", 240, 34, "plain")}
  }}
  Group {{ Anchor: (Height: 22); }}
{indent(section("Rendre son titre"), 2)}
  {lbl2(None, 12, "#878e9c", "VerticalAlignment: Center, Wrap: true", "Top: 6, Height: 40", "OcRenounceWarn")}
  Group {{
    Anchor: (Top: 8, Height: 36);
    LayoutMode: Left;
    Group {{ FlexWeight: 1; }}
    {tbtn("OcRenounce", "Rendre mon titre", 260, 36, "danger")}
  }}
}}'''

    left_body = f'''{holder}
{pick}
{selfc}'''
    charge = "\n".join(f'''Group {{
  Anchor: (Height: 58);
  LayoutMode: Left;
  Background: {"#ffffff(0.035)" if i % 2 == 0 else "#000000(0)"};
  Padding: (Horizontal: 8);
  Group {{ Anchor: (Width: 8, Height: 8, Top: 25); Background: "CardOrn.png"; }}
  {lbl2(t, 12, "#c4ccd8", "VerticalAlignment: Center, Wrap: true", "Left: 10")}
}}''' for i, t in enumerate(OC_CHARGE))
    right_body = f'''{charge}
Group {{ FlexWeight: 1; }}
Group {{ Anchor: (Height: 1); Background: #e8b34f(0.3); }}
{lbl2(None, 13, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", "Top: 8, Height: 40", "OcStatus")}
{lbl2(None, 11, "#8a94a8", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", "Height: 34", "OcOther")}'''
    body_h = 860 - 96 - 12 - 74 - 12 - 8
    bottom = f'''Group {{
  Anchor: (Height: {body_h});
  LayoutMode: Left;
{indent(card("Votre Observateur", left_body, f"Width: {LEFT_W}, Height: {body_h}", title_id="OcCardTitle", pad="Horizontal: 18, Top: 12, Bottom: 14"), 2)}
  Group {{ Anchor: (Width: 12); }}
{indent(card("La charge", right_body, f"Width: {RIGHT_W}, Height: {body_h}", pad="Horizontal: 14, Top: 10, Bottom: 10"), 2)}
}}'''
    # 2026-11-19 (demande de l'utilisateur) : panneau du menu Systeme, a droite des onglets, plus une fenetre a part
    return f'''{TAB_BEGIN}
Group #TabObservateur {{
  LayoutMode: Top;
  Visible: false;

  // Cour de l'Observateur (classes/observateur/ObservateurCourTab) : souverain et Observateur.
  // Genere par scripts/observateur/gen_ui.py (cour) : modifier le script, pas ce bloc.
{ind(banner, 2)}
  Group {{ Anchor: (Height: 12); }}
{ind(tiles, 2)}
  Group {{ Anchor: (Height: 12); }}
{ind(bottom, 2)}
}}
{TAB_END}'''


TAB_BEGIN = '// >>> Observateur (scripts/observateur/gen_ui.py)'
TAB_END = '// <<< Observateur'


def inject_cour(block):
    """Remplace le bloc genere entre les marqueurs de System/SystemPage.ui (insere avant #TabWiki la premiere fois)."""
    path = os.path.join(UI, 'System', 'SystemPage.ui')
    with open(path, encoding='utf-8') as fh:
        text = fh.read()
    indent = ' ' * 20
    block = ind(block, 20)
    if TAB_BEGIN in text:
        a = text.index(TAB_BEGIN)
        a = text.rindex('\n', 0, a) + 1
        b = text.index(TAB_END) + len(TAB_END)
        text = text[:a] + block + text[b:]
    else:
        anchor = indent + 'Group #TabWiki {'
        if anchor not in text:
            raise SystemExit('SystemPage.ui : #TabWiki introuvable')
        text = text.replace(anchor, block + '\n\n' + anchor, 1)
    with open(path, 'w', encoding='utf-8') as fh:
        fh.write(text)
    import importlib.util as _ilu  # polices grossies (scripts/system/ui_textes.py, 2026-12-01)
    _spec = _ilu.spec_from_file_location("ui_textes", os.path.join(os.path.dirname(os.path.abspath(__file__)), "../system/ui_textes.py"))
    _ut = _ilu.module_from_spec(_spec); _spec.loader.exec_module(_ut); _ut.apply(path)
    print('injecte dans', os.path.relpath(path, ROOT))


# =====================================================================================
# Proposition du souverain (ObservateurOfferPage)
# =====================================================================================

def offre():
    content = f'''Group {{
  Anchor: (Height: 54);
  LayoutMode: Left;
{ind(badge('Group { Anchor: (Width: 40, Height: 40); Background: "ClassEmblem_LEGENDARY.png"; }', 50), 2)}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 12, Top: 4);
    {lbl("ArkSubtitle", "", 16, GOLD_NAME, True, height=22)}
    {lbl(None, "Classe unique · Légendaire", 12, CAPTION, False, height=18)}
  }}
}}
{divider(10)}
{lbl("ArkText", "", 14, VALUE, False, top=14, extra=", Wrap: true")}
{gold_row("ArkWarnRow", f"""Group {{
  FlexWeight: 1;
  LayoutMode: Middle;
  Padding: (Horizontal: 12);
  {lbl("ArkWarn", "", 13, GOLD_NAME, True, extra=", Wrap: true")}
}}""", 64, top=14, visible="true")}
{lbl("ArkKeep", "", 12, CAPTION, False, top=10, extra=", Wrap: true, HorizontalAlignment: Center")}
Group {{ FlexWeight: 1; }}
{divider(6)}
Group {{
  Anchor: (Top: 10, Height: 44);
  LayoutMode: Left;
{ind(btn("SecondaryTextButton", "ArkCancel", "Décliner", 200), 2)}
  Group {{ FlexWeight: 1; }}
{ind(btn("TextButton", "ArkAccept", "Servir le souverain", 260), 2)}
}}'''
    return window('ArkFrame', 'Observateur', 620, 470, content,
                  "Proposition d'Observateur (classes/observateur/ObservateurOfferPage), envoyee depuis la Cour ; style du menu Systeme.")


def write(rel, content):
    path = os.path.join(UI, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as fh:
        fh.write(content)
    print('ecrit', os.path.relpath(path, ROOT))


if __name__ == '__main__':
    write('Hud/ArkiesDomini.ui', hud())
    write('Classes/SansVisage.ui', sans_visage())
    inject_cour(cour())
    write('Classes/Observateur.ui', offre())
