"""Onglets Groupe, Guilde, Quetes et Competences du menu systeme facon « Party / Guilds / Quests » (v4, 2026-12-01).

D'apres les captures d'un serveur MMO fournies par l'utilisateur (« tu peux commencer a modifier les autres pages ») :
 - GROUPE : bandeau « En solo » / « Groupe n / 5 » avec le bouton principal a droite ; cinq SIEGES en cartes (membre :
   medaillon d'acier et niveau, nom, role, vie, boutons du chef ; siege libre : « + ») ; dessous, « Inviter un joueur »
   (joueurs proches) et « Le groupe » (regles) ;
 - GUILDE : a gauche la fiche (banniere, nom, recrutement, tuiles fondateur / role / membres / tresorerie / contribution,
   statistiques, ameliorations, contrats de la semaine) ; a droite membres, invitations, recrutement, sortie ; sans guilde :
   conditions et guildes qui recrutent en cartes ; noble : carte « Guilde indisponible » (comme « Currently disabled ») ;
 - CLASSES (onglet #TabCompetences renomme « Classes », comme l'ecran « Classes » de la reference) : « Votre build »
   (classe, niveau, progression, description, armes et caracteristiques, evolutions) ; EMPLACEMENTS A / E / R / P a gauche
   avec « Recommande » dessous ; au milieu les RUNES (equipees, sac) ; a droite les TALENTS : fiche de la capacite choisie
   (recharge, cout, touche, rarete, soutiens) et arbres de talents « bientot » ; P = passifs (bloc de gen_competences_ui.py) ;
 - QUETES : a gauche le JOURNAL (quetes en cours et a rendre, cliquables), a droite les DETAILS de la quete choisie
   (objectif et progression, recompenses, donneur, suite, bouton « Suivre cette quete ») ; gui/tabs/QuetesEnCoursTab.

Chaque onglet est reecrit entre les reperes « >>> X » / « <<< X » de System/SystemPage.ui (a la premiere execution : le bloc
« Group #TabX { » entier). Tous les identifiants vises par le Java sont gardes (verifier avec scripts/system/check_ui.py).

Usage : python3 scripts/system/gen_pages_ui.py [src/main]
"""
import math, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
MAIN = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main")
UI = os.path.join(MAIN, "resources", "Common", "UI", "Custom", "System", "SystemPage.ui")
W = 960                                                   # largeur utile du contenu (gen_menu_ui.py)


# =================================================================== briques
def esc(t):
    return t.replace('\\', '\\\\').replace('"', '\\"')


def lbl(text, size, color, extra="", anchor="", id_=None):
    a = f"Anchor: ({anchor}); " if anchor else ""
    t = f'Text: "{esc(text)}"; ' if text is not None else ""
    i = f" #{id_}" if id_ else ""
    return (f'Label{i} {{ {a}{t}Style: (FontSize: {size}, RenderBold: true, TextColor: {color}'
            f'{", " + extra if extra else ""}); }}')


def label_style(size, color):
    return f'LabelStyle: (FontSize: {size}, TextColor: {color}, HorizontalAlignment: Center, VerticalAlignment: Center, RenderBold: true, RenderUppercase: true)'


def tbtn(id_, text, width, height=32, kind="plain", extra_anchor="", visible=None, size=12):
    """TextButton (le Java peut changer son texte) : plain = bleu nuit, gold = or (bouton principal), danger = rouge."""
    tex, hov, col, hcol = {
        "plain": ("NavButton.png", "NavButtonHover.png", "#e9eef7", "#ffffff"),
        "gold": ("NavTabActive.png", "NavTabActive.png", "#1a1206", "#000000"),
        "danger": ("NavButton.png", "NavButtonHover.png", "#ff8f84", "#ffffff"),
    }[kind]
    a = f"Width: {width}, Height: {height}" + (f", {extra_anchor}" if extra_anchor else "")
    v = f" Visible: {'true' if visible else 'false'};" if visible is not None else ""
    return (f'TextButton #{id_} {{ Anchor: ({a}); Text: "{esc(text)}";{v} Style: (Default: (Background: (TexturePath: "{tex}", Border: 8), '
            f'{label_style(size, col)}), Hovered: (Background: (TexturePath: "{hov}", Border: 8), {label_style(size, hcol)}), '
            f'Sounds: $C.@ButtonSounds); }}')


def card(title, body, anchor, id_=None, right="", pad="Horizontal: 18, Top: 12, Bottom: 12", visible=None, title_id=None):
    """Carte facon reference : fond ApCard, bandeau de 38 au titre centre, losange d'or sur le bord, filet d'or."""
    i = f" #{id_}" if id_ else ""
    v = f"\n  Visible: {'true' if visible else 'false'};" if visible is not None else ""
    return f'''Group{i} {{
  Anchor: ({anchor});{v}
  Background: (TexturePath: "ApCard.png", Border: 12);
  LayoutMode: Top;
  Group {{
    Anchor: (Height: 38);
    Background: #0a0e16(0.75);
    {lbl(title, 15, "#efe6cf", "RenderUppercase: true, LetterSpacing: 2, HorizontalAlignment: Center, VerticalAlignment: Center", "Left: 0, Right: 0, Top: 0, Height: 38", title_id)}{right}
    Group {{ Anchor: (Top: -7, Width: 24, Height: 12); Background: "ApOrnament.png"; }}
  }}
  Group {{ Anchor: (Height: 1); Background: #e8b34f(0.45); }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: ({pad});
{indent(body, 4)}
  }}
}}'''


def indent(text, n):
    pad = " " * n
    return "\n".join(pad + line if line.strip() else line for line in text.split("\n"))


def section(title, right_id=None, right_w=220):
    r = (f'\n  {lbl(None, 12, "#9aa4b8", "HorizontalAlignment: End, VerticalAlignment: Center", f"Width: {right_w}", right_id)}' if right_id else "")
    return f'''Group {{
  Anchor: (Height: 26);
  LayoutMode: Left;
  {lbl(title, 12, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", f"Width: {len(title) * 11 + 12}")}
  Group {{ Anchor: (Width: 8, Height: 8, Top: 9); Background: "CardOrn.png"; }}
  Group {{ Anchor: (Left: 8, Height: 1, Top: 13); FlexWeight: 1; Background: #e8b34f(0.16); }}{r}
}}'''


def hero(title, sub, title_id=None, left="", right=""):
    """Bandeau d'onglet facon « PLAYING SOLO » : titre or au centre, phrase grise, boutons a gauche et a droite."""
    return f'''Group {{
  Anchor: (Height: 74);
  LayoutMode: Left;
  Group {{
    Anchor: (Width: 220);
    LayoutMode: Top;
    Padding: (Top: 20);
{indent(left, 4)}
  }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Top: 8);
    {lbl(title, 24, "#f2c45e", "RenderUppercase: true, LetterSpacing: 2, HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 32", title_id)}
    {lbl(sub, 13, "#9aa4b8", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", "Height: 34")}
  }}
  Group {{
    Anchor: (Width: 220);
    LayoutMode: Top;
    Padding: (Top: 20);
{indent(right, 4)}
  }}
}}'''


def tile(label, value_id, w, h=74, value_color="#eef2f8", value=None, extra=""):
    """Tuile chiffree (comme LEVEL / MEMBERS / GUILD XP de la fiche de guilde) : nom en petites capitales, valeur."""
    v = f'Text: "{esc(value)}"; ' if value is not None else ""
    return f'''Group {{
  Anchor: (Width: {w}, Height: {h});
  Background: (TexturePath: "ApTile.png", Border: 8);
  LayoutMode: Top;
  Padding: (Top: 12, Horizontal: 8);
  {lbl(label, 10, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center", "Height: 14")}
  Label #{value_id} {{ Anchor: (Top: 6, Height: 26); {v}Style: (FontSize: 18, RenderBold: true, TextColor: {value_color}, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10); }}{extra}
}}'''


def empty_state(title, text, id_=None, visible=None):
    """Etat vide facon « PICK A GUILD » : losange, titre or espace, trait d'or, phrase grise."""
    i = f" #{id_}" if id_ else ""
    v = f"\n  Visible: {'true' if visible else 'false'};" if visible is not None else ""
    return f'''Group{i} {{
  LayoutMode: Top;{v}
  Padding: (Top: 220);
  Group {{ Anchor: (Height: 24); LayoutMode: Center; Group {{ Anchor: (Width: 24, Height: 24); Background: "PgDiamond.png"; }} }}
  {lbl(title, 15, "#e8b34f", "RenderUppercase: true, LetterSpacing: 3, HorizontalAlignment: Center, VerticalAlignment: Center", "Top: 14, Height: 22")}
  Group {{ Anchor: (Top: 6, Height: 2); LayoutMode: Center; Group {{ Anchor: (Width: 60, Height: 2); Background: #e8b34f(0.6); }} }}
  {lbl(text, 13, "#8a94a8", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", "Top: 10, Height: 40, Horizontal: 30")}
}}'''


def disabled_card(title, lines, id_, visible=False):
    """Carte « desactive » (comme « Currently disabled » de la reference)."""
    body = "\n".join(f'    {lbl(t, s, c, "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", f"Top: 4, Height: {h}")}'
                     for t, s, c, h in lines)
    return f'''Group #{id_} {{
  LayoutMode: Top;
  Visible: {'true' if visible else 'false'};
  Padding: (Top: 200);
  Group {{
    Anchor: (Height: 200);
    LayoutMode: Center;
    Group {{
      Anchor: (Width: 460, Height: 200);
      Background: (TexturePath: "CardBody.png", Border: 8);
      LayoutMode: Top;
      Padding: (Top: 26, Horizontal: 30);
      Group {{ Anchor: (Height: 22); LayoutMode: Center; Group {{ Anchor: (Width: 22, Height: 22); Background: "PgDiamond.png"; }} }}
      {lbl(title, 16, "#e8b34f", "RenderUppercase: true, LetterSpacing: 3, HorizontalAlignment: Center, VerticalAlignment: Center", "Top: 14, Height: 24")}
{body}
      Group {{ FlexWeight: 1; }}
      Group {{ Anchor: (Height: 1, Bottom: 20); Background: #e8b34f(0.5); }}
    }}
  }}
}}'''


def row_bg(i):
    return "#ffffff(0.035)" if i % 2 == 0 else "#000000(0)"


# =================================================================== GROUPE
SEATS, SEAT_GAP = 5, 12
SEAT_W = (W - (SEATS - 1) * SEAT_GAP) // SEATS


# 2026-12-03 (demande : « a la place du lvl je veux la tete du joueur, et les 4 pieces d'armure portees ») : medaillon =
# tete du joueur (element PlayerPortrait du client, insere par GroupeTab dans #GrpPortraitSlot<i>, comme le profil du HUD),
# initiale en repli ; niveau a cote du role ; rangee casque / plastron / gants / jambieres (ItemIcon, silhouette si vide).
SEAT_H = 324
ARMOR_SILS = ["ApSilHead", "ApSilChest", "ApSilHands", "ApSilLegs"]   # ordre des cases d'armure du jeu


def open_seat(sub):
    return f'''  Group {{
    Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0);
    Background: (TexturePath: "PanelBody.png", Border: 8);
    LayoutMode: Top;
    Padding: (Top: 88);
    Group {{ Anchor: (Height: 52); LayoutMode: Center;
      Group {{ Anchor: (Width: 52, Height: 52); Background: (TexturePath: "SbPlus.png", Border: 6);
        {lbl("+", 30, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center", "Left: 0, Top: 0, Width: 52, Height: 52")} }} }}
    {lbl("Siège libre", 14, "#eef2f8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "Top: 14, Height: 20")}
    {lbl(sub, 12, "#8a94a8", "HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 18")}
  }}
  Group {{ Anchor: (Top: -6, Width: 16, Height: 12); Background: "CardOrn.png"; }}'''


def armor_row(i):
    """Les 4 pieces d'armure portees par le membre i (ItemIcon), silhouette du jeu quand la case est vide."""
    cells = []
    for k, sil in enumerate(ARMOR_SILS):
        gap = ", Left: 5" if k else ""
        cells.append(f'''Group {{
  Anchor: (Width: 36, Height: 36{gap});
  Background: "ApSlot.png";
  Group #GrpSil{i}S{k} {{ Anchor: (Left: 6, Top: 6, Width: 24, Height: 24); Background: "{sil}.png"; }}
  ItemIcon #GrpArm{i}S{k} {{ Anchor: (Left: 2, Top: 2, Width: 32, Height: 32); Visible: false; }}
}}''')
    return f'''Group {{
  Anchor: (Top: 12, Height: 36);
  LayoutMode: Center;
{indent(chr(10).join(cells), 2)}
}}'''


def seat(i, member=True):
    gap = f", Left: {SEAT_GAP}" if i else ""
    if not member:
        return f'''Group {{
  Anchor: (Width: {SEAT_W}, Height: {SEAT_H}{gap});
{open_seat("Créez d'abord un groupe")}
}}'''
    return f'''Group {{
  Anchor: (Width: {SEAT_W}, Height: {SEAT_H}{gap});
{open_seat("Touche F sur un joueur")}
  Group #GrpMember{i} {{
    Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0);
    Visible: false;
    Background: (TexturePath: "ApCard.png", Border: 12);
    LayoutMode: Top;
    Padding: (Top: 18, Horizontal: 10, Bottom: 12);
    Group {{
      Anchor: (Height: 96);
      LayoutMode: Center;
      Group {{
        Anchor: (Width: 96, Height: 96);
        Group {{ Anchor: (Left: 14, Top: 14, Width: 68, Height: 68); Background: "../Hud/HudPortraitBack.png"; }}
        {lbl(None, 28, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center", "Left: 14, Top: 14, Width: 68, Height: 68", f"GrpInitial{i}")}
        Group #GrpPortraitSlot{i} {{ Anchor: (Left: 14, Top: 14, Width: 68, Height: 68); }}
        Group {{ Anchor: (Left: 0, Top: 0, Width: 96, Height: 96); Background: "../Hud/HudMedallion.png"; }}
      }}
    }}
    {lbl(None, 16, "#ffffff", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10", "Top: 10, Height: 22", f"GrpName{i}")}
    {lbl(None, 11, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 16", f"GrpBadge{i}")}
    {lbl(None, 12, "#9aa4b8", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Height: 16", f"GrpLevel{i}")}
    Group {{
      Anchor: (Top: 8, Height: 8, Horizontal: 10);
      Background: #05070b(0.9);
      ProgressBar #GrpBar{i} {{ Anchor: (Left: 1, Top: 1, Right: 1, Bottom: 1); BarTexturePath: "../Hud/HudHpFill.png"; Value: 1.0; }}
    }}
    Group {{
      Anchor: (Top: 4, Height: 8, Horizontal: 10);
      Background: #05070b(0.9);
      ProgressBar #GrpMana{i} {{ Anchor: (Left: 1, Top: 1, Right: 1, Bottom: 1); BarTexturePath: "../Hud/HudManaFill.png"; Value: 1.0; }}
    }}
{indent(armor_row(i), 4)}
    Group {{ FlexWeight: 1; }}
    Group {{
      Anchor: (Height: 30);
      LayoutMode: Center;
      {tbtn(f"GrpBtnPromote{i}", "Chef", 64, 28, "plain", "", False, 11)}
      Group {{ Anchor: (Width: 6); }}
      {tbtn(f"GrpBtnKick{i}", "Exclure", 78, 28, "danger", "", False, 11)}
    }}
  }}
  Group {{ Anchor: (Top: -6, Width: 16, Height: 12); Background: "CardOrn.png"; }}
}}'''


GROUP_RULES = [
    "Inviter : regardez un joueur et appuyez sur F, puis « Groupe ».",
    "Jusqu'à 5 membres ; le chef invite, exclut et passe la main.",
    "L'expérience des monstres tués près de vous est partagée.",
    "La vie des membres s'affiche sous votre profil, en haut à gauche.",
    "Un membre qui se déconnecte quitte le groupe.",
]


def rules_card(width):
    rows = "\n".join(f'''Group {{
  Anchor: (Height: 40);
  LayoutMode: Left;
  Background: {row_bg(i)};
  Padding: (Horizontal: 10);
  Group {{ Anchor: (Width: 8, Height: 8, Top: 16); Background: "CardOrn.png"; }}
  {lbl(t, 13, "#c4ccd8", "VerticalAlignment: Center, Wrap: true", "Left: 12")}
}}''' for i, t in enumerate(GROUP_RULES))
    return card("Le groupe", rows, f"Width: {width}, Height: 300")


def groupe():
    half = (W - 14) // 2
    invites = []
    for i in range(10):
        invites.append(f'''Group #InvitePlayer{i} {{
  Anchor: (Height: 40);
  LayoutMode: Left;
  Background: {row_bg(i)};
  Padding: (Horizontal: 10, Vertical: 5);
  Visible: false;
  {lbl(None, 14, "#eef2f8", "VerticalAlignment: Center", "", f"InviteName{i}")[:-2]} FlexWeight: 1; }}
  {tbtn(f"InviteBtn{i}", "Inviter", 96, 30, "gold", "", None, 11)}
}}''')
    invite_card = card("Inviter un joueur", f'''{lbl("Joueurs proches de vous, en ligne et sans groupe.", 12, "#8a94a8", "HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 22")}
Group #GroupeInviteSection {{
  LayoutMode: Top;
  Padding: (Top: 4);
{indent(chr(10).join(invites), 2)}
}}''', f"Width: {half}, Height: 300", pad="Horizontal: 14, Top: 8, Bottom: 8")
    seats_party = "\n".join(seat(i) for i in range(SEATS))
    hero_solo = indent(hero("En solo", "Créez un groupe ou invitez un joueur (touche F en le regardant) : l'expérience se partage.", None, "",
                            tbtn("GroupeBtnCreate", "Créer un groupe", 200, 36, "gold", "Left: 20")), 4)
    captain = ("Group #GroupeCaptainActions {\n  Anchor: (Height: 36);\n  LayoutMode: Left;\n  "
               + tbtn("GroupeBtnDisband", "Dissoudre", 180, 36, "danger") + "\n}")
    hero_party = indent(hero("Groupe", "Les sièges de votre groupe. Le chef invite et exclut ; chacun peut partir.", "GroupeTitle",
                             captain, tbtn("GroupeBtnLeave", "Quitter le groupe", 200, 36, "danger", "Left: 20")), 4)
    seats_solo = "\n".join(seat(i, member=False) for i in range(SEATS))
    return f'''                    // >>> Groupe (scripts/system/gen_pages_ui.py : modifier le script, pas ce bloc)
                    Group #TabGroupe {{
  LayoutMode: Top;
  Visible: false;

  // --- en solo ---
  Group #GroupeNoParty {{
    LayoutMode: Top;
{hero_solo}
    Group {{ Anchor: (Height: 16); }}
    Group {{
      Anchor: (Height: {SEAT_H});
      LayoutMode: Left;
{indent(seats_solo, 6)}
    }}
    Group {{ Anchor: (Height: 22); }}
    Group {{
      LayoutMode: Center;
      Anchor: (Height: 300);
{indent(rules_card(half), 6)}
    }}
  }}

  // --- en groupe ---
  Group #GroupeHasParty {{
    LayoutMode: Top;
    Visible: false;
{hero_party}
    Group {{ Anchor: (Height: 16); }}
    Group {{
      Anchor: (Height: {SEAT_H});
      LayoutMode: Left;
{indent(seats_party, 6)}
    }}
    Group {{ Anchor: (Height: 22); }}
    Group {{
      Anchor: (Height: 300);
      LayoutMode: Left;
{indent(invite_card, 6)}
      Group {{ Anchor: (Width: 14); }}
{indent(rules_card(half), 6)}
    }}
  }}
                    }}
                    // <<< Groupe
'''


# =================================================================== GUILDE
# 2026-12-03 (« ameliore l'affichage de guilde et la liste des membres ! enleve le bouton inviter ») : plus d'accordeon ni de
# pages ; les membres en CARTES dans une liste qui defile (avatar a initiale + pastille d'etat, pseudo, niveau, role en
# couleur, classe ou « vu il y a ») ; un clic choisit le membre, sa fiche s'affiche dessous avec les actions du Chef
# (Promouvoir, Retrograder, Exclure -> Confirmer). Le recrutement passe par F sur un joueur (menu social) : plus d'« Inviter ».
GM_ROWS = 35                       # = GuildeTab.MAX_MEMBER_SLOTS = GuildUpgrade.BASE_MEMBERS 15 + 4 niveaux d'Effectifs x 5


def gmember_row(i):
    return f'''Button #GmRow{i} {{
  Anchor: (Height: 64, Bottom: 6);
  Visible: false;
  Style: (Default: (Background: (TexturePath: "ApTile.png", Border: 8)), Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
  Group #GmRow{i}On {{ Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0); Background: (TexturePath: "SbPlus.png", Border: 6); Visible: false; }}
  Group {{
    Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0);
    LayoutMode: Left;
    Padding: (Left: 6, Right: 10);
    Group #GmAccent{i} {{ Anchor: (Width: 4, Height: 44, Top: 10); Background: #e8b34f; }}
    Group {{
      Anchor: (Width: 48, Height: 48, Top: 8, Left: 8);
      Background: "AmAvatar.png";
      {lbl(None, 18, "#e8b34f", "HorizontalAlignment: Center, VerticalAlignment: Center", "Left: 0, Top: 0, Width: 48, Height: 48", f"GmInitial{i}")}
      Group #GmDotOn{i} {{ Anchor: (Left: 34, Top: 34, Width: 14, Height: 14); Background: "AmDotOn.png"; }}
      Group #GmDotOff{i} {{ Anchor: (Left: 34, Top: 34, Width: 14, Height: 14); Background: "AmDotOff.png"; Visible: false; }}
    }}
    Group {{
      FlexWeight: 1;
      LayoutMode: Top;
      Padding: (Left: 12, Top: 10);
      Group {{
        Anchor: (Height: 22);
        LayoutMode: Left;
        Label #GmName{i} {{ FlexWeight: 1; Style: (FontSize: 15, RenderBold: true, TextColor: #eef2f8, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9); }}
        Group #GmLvlBox{i} {{
          Anchor: (Width: 64, Height: 20, Top: 1);
          Background: (TexturePath: "NavButton.png", Border: 8);
          {lbl(None, 10, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Left: 0, Top: 0, Width: 64, Height: 20", f"GmLvl{i}")}
        }}
      }}
      Group {{
        Anchor: (Top: 3, Height: 18);
        LayoutMode: Left;
        {lbl(None, 10, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Width: 76", f"GmRole{i}")}
        Label #GmInfo{i} {{ FlexWeight: 1; Style: (FontSize: 11, RenderBold: true, TextColor: #8a94a8, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7); }}
      }}
    }}
  }}
}}'''


def gm_count(id_, label, color, w):
    """Petit compteur de l'en-tete des membres (En ligne / Membres / Officiers)."""
    return f'''Group {{
  Anchor: (Width: {w}, Height: 56);
  Background: (TexturePath: "ApTile.png", Border: 8);
  LayoutMode: Top;
  Padding: (Top: 7);
  {lbl("0", 18, color, "HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 24", id_)}
  {lbl(label, 9, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 16")}
}}'''


def pager(prev_id, page_id, next_id):
    return f'''Group {{
  Anchor: (Top: 8, Height: 26);
  LayoutMode: Center;
  {tbtn(prev_id, "<", 40, 26, "plain", "", None, 13)}
  {lbl("1/1", 12, "#9aa4b8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "Width: 90", page_id)}
  {tbtn(next_id, ">", 40, 26, "plain", "", None, 13)}
}}'''


def open_guild_card(i, w):
    return f'''Group #GOpenGuild{i} {{
  Anchor: (Width: {w}, Height: 92{", Left: 14" if i % 2 else ""});
  Background: (TexturePath: "ApTile.png", Border: 8);
  LayoutMode: Left;
  Padding: (Left: 14, Right: 14, Top: 12, Bottom: 12);
  Group {{ Anchor: (Width: 52, Height: 68); Background: "GdBanner.png"; }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 14, Top: 6);
    {lbl(None, 15, "#ffffff", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10", "Height: 22", f"GOpenGuildName{i}")}
    {lbl(None, 12, "#8a94a8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "Height: 18", f"GOpenGuildMembers{i}")}
    Group {{ Anchor: (Top: 4, Height: 18); LayoutMode: Left;
      Group {{ Anchor: (Width: 96, Height: 18); Background: (TexturePath: "NavButton.png", Border: 8);
        {lbl("Recrute", 10, "#5fc77e", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "Left: 0, Top: 0, Width: 96, Height: 18")} }} }}
  }}
  Group {{ Anchor: (Width: 110); LayoutMode: Top; Padding: (Top: 20);
    {tbtn(f"GOpenGuildBtn{i}", "Rejoindre", 110, 30, "gold", "", None, 11)} }}
}}'''


def guilde():
    left_w, right_w = 560, W - 560 - 14
    tw = (left_w - 36 - 20) // 3
    upg = "\n".join(f'''Group {{
  Anchor: (Height: 36);
  LayoutMode: Left;
  Background: {row_bg(i)};
  Padding: (Horizontal: 10);
  {lbl(n, 12, "#c4ccd8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Width: 110")}
  {lbl(None, 13, c, "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "", f"GuildeUpgEffect{i}")[:-2]} FlexWeight: 1; }}
  {lbl("0/5", 13, "#e8b34f", "HorizontalAlignment: End, VerticalAlignment: Center", "Width: 50", f"GuildeUpgLevel{i}")}
}}''' for i, (n, c) in enumerate([("Sagesse", "#7fb4ff"), ("Fortune", "#ffd66b"), ("Effectifs", "#5fc77e")]))
    contracts = "\n".join(f'''Group #GuildeContract{i} {{
  Anchor: (Height: 52);
  LayoutMode: Top;
  Background: {row_bg(i)};
  Padding: (Horizontal: 10, Top: 6);
  Group {{
    Anchor: (Height: 18);
    LayoutMode: Left;
    {lbl(None, 13, "#eef2f8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "", f"GuildeContractName{i}")[:-2]} FlexWeight: 1; }}
    {lbl(None, 12, "#ffd66b", "HorizontalAlignment: End, VerticalAlignment: Center", "Width: 170", f"GuildeContractReward{i}")}
  }}
  Group {{
    Anchor: (Top: 6, Height: 14);
    LayoutMode: Left;
    Group {{ FlexWeight: 1; Anchor: (Height: 6, Top: 4); Background: #05070b(0.9);
      ProgressBar #GuildeContractBar{i} {{ BarTexturePath: "../Status/XPFill.png"; Value: 0.0; }} }}
    {lbl(None, 12, "#9aa4b8", "HorizontalAlignment: End, VerticalAlignment: Center", "Width: 90", f"GuildeContractProg{i}")}
  }}
}}''' for i in range(3))
    treasury_btns = f'''
  Group {{ Anchor: (Top: 2, Height: 24); LayoutMode: Center;
    {tbtn("GuildeBtnDeposit", "+1 000", 64, 22, "plain", "", None, 10)}
    Group {{ Anchor: (Width: 4); }}
    {tbtn("GuildeBtnWithdraw", "-1 000", 64, 22, "plain", "", None, 10)} }}'''
    sheet = f'''Group {{
  Anchor: (Height: 120);
  LayoutMode: Left;
  Group {{ Anchor: (Width: 84, Height: 112); Background: "GdBanner.png"; }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 18, Top: 22);
    {lbl(None, 26, "#f2c45e", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 14", "Height: 34", "GuildeName")}
    {lbl(None, 12, "#9aa4b8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Top: 4, Height: 18", "GuildeRecruitStatus")}
  }}
}}
Group {{
  Anchor: (Top: 8, Height: 74);
  LayoutMode: Left;
{indent(tile("Fondateur", "GuildeFounder", tw), 2)}
  Group {{ Anchor: (Width: 10); }}
{indent(tile("Votre rôle", "GuildeRole", tw, value_color="#e8b34f"), 2)}
  Group {{ Anchor: (Width: 10); }}
{indent(tile("Membres", "GuildeMemberCount", tw), 2)}
}}
Group {{
  Anchor: (Top: 10, Height: 100);
  LayoutMode: Left;
{indent(tile("Trésorerie", "GuildeTreasury", tw, 100, "#ffd66b", "0 or", treasury_btns), 2)}
  Group {{ Anchor: (Width: 10); }}
{indent(tile("Contribution", "GuildeContribution", tw, 100, "#ffd66b"), 2)}
  Group {{ Anchor: (Width: 10); }}
  Group {{
    Anchor: (Width: {tw}, Height: 100);
    Background: (TexturePath: "ApTile.png", Border: 8);
    LayoutMode: Top;
    Padding: (Top: 10, Horizontal: 10);
    {lbl("Monstres", 10, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Height: 14")}
    {lbl(None, 15, "#eef2f8", "VerticalAlignment: Center", "Height: 20", "GuildeStatMobs")}
    {lbl("Joueurs vaincus · morts", 10, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Top: 6, Height: 14")}
    Group {{ Anchor: (Height: 20); LayoutMode: Left;
      {lbl(None, 15, "#ff8f84", "VerticalAlignment: Center", "Width: 70", "GuildeStatPvP")}
      {lbl(None, 15, "#9aa4b8", "VerticalAlignment: Center", "Width: 70", "GuildeStatDeaths")} }}
  }}
}}
Group {{ Anchor: (Height: 14); }}
{section("Améliorations")}
{upg}
Group {{ Anchor: (Height: 12); }}
{section("Contrats de la semaine", "GuildeContractsEnd", 200)}
{contracts}
{lbl(None, 12, "#8a94a8", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", "Top: 8, Height: 34", "GuildeMissions")}'''
    rows = "\n".join(gmember_row(i) for i in range(GM_ROWS))
    cw = (right_w - 36 - 16) // 3
    sel_btn = lambda id_, t, w, kind, vis=False: tbtn(id_, t, w, 30, kind, "", vis, 10)
    side = f'''Group {{
  Anchor: (Height: 56);
  LayoutMode: Left;
{indent(gm_count("GmCountOnline", "En ligne", "#6fe08a", cw), 2)}
  Group {{ Anchor: (Width: 8); }}
{indent(gm_count("GmCountTotal", "Membres", "#eef2f8", cw), 2)}
  Group {{ Anchor: (Width: 8); }}
{indent(gm_count("GmCountOfficers", "Officiers", "#7fb4ff", cw), 2)}
}}
Group {{ Anchor: (Height: 8); }}
Group {{
  FlexWeight: 1;
  LayoutMode: TopScrolling;
  ScrollbarStyle: $C.@DefaultScrollbarStyle;
  Padding: (Right: 8);
{indent(rows, 2)}
}}
Group {{ Anchor: (Height: 8); }}
// fiche du membre choisi (clic sur une carte) : actions du Chef
Group #GmSel {{
  Anchor: (Height: 112);
  Background: (TexturePath: "CardBody.png", Border: 8);
  LayoutMode: Top;
  Padding: (Horizontal: 12, Top: 10);
  Group {{
    Anchor: (Height: 22);
    LayoutMode: Left;
    Label #GmSelName {{ FlexWeight: 1; Text: "Aucun membre choisi"; Style: (FontSize: 15, RenderBold: true, TextColor: #f2c45e, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9); }}
    {lbl(None, 10, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: End, VerticalAlignment: Center", "Width: 100", "GmSelRole")}
  }}
  {lbl("Cliquez sur un membre de la liste.", 12, "#9aa4b8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Top: 2, Height: 20", "GmSelInfo")}
  Group {{
    Anchor: (Top: 8, Height: 30);
    LayoutMode: Center;
    {sel_btn("GmBtnPromote", "Promouvoir", 100, "plain")}
    {sel_btn("GmBtnDemote", "Rétrograder", 100, "plain")}
    Group {{ Anchor: (Width: 6); }}
    {sel_btn("GmBtnKick", "Exclure", 90, "danger")}
    {sel_btn("GmBtnConfirm", "Confirmer l'exclusion", 170, "danger")}
    Group {{ Anchor: (Width: 6); }}
    {sel_btn("GmBtnCancel", "Annuler", 90, "plain")}
    {lbl(None, 11, "#8a94a8", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Width: 300, Height: 30", "GmSelNote")}
  }}
}}
Group {{ Anchor: (Height: 8); }}
// recruter = F sur un joueur, « Recruter dans la guilde » (Chef et Officiers)
Group #GuildeRecruitHint {{
  Anchor: (Height: 50);
  Background: (TexturePath: "ApTile.png", Border: 8);
  LayoutMode: Left;
  Padding: (Horizontal: 12);
  Group {{ Anchor: (Width: 28, Height: 28, Top: 11); Background: "AmIconFriendAdd.png"; }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 10, Top: 6);
    {lbl("Recruter un joueur", 12, "#e8b34f", "VerticalAlignment: Center", "Height: 18")}
    {lbl("Regardez-le, touche F, puis « Recruter dans la guilde ».", 11, "#9aa4b8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Height: 18")}
  }}
}}
Group {{ Anchor: (Height: 8); }}
Group #GuildeRecruitmentSection {{
  Anchor: (Height: 34);
  LayoutMode: Left;
  {lbl("Recrutement : fermé", 12, "#c4ccd8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "", "GuildeRecruitmentStatus")[:-2]} FlexWeight: 1; }}
  {tbtn("GuildeBtnToggleRecruitment", "Ouvrir", 150, 32, "plain", "", None, 11)}
}}
Group {{ Anchor: (Height: 10); }}
Group #GuildeDangerZone {{
  Anchor: (Height: 36);
  LayoutMode: Center;
  {tbtn("GuildeBtnLeave", "Quitter la guilde", 170, 34, "danger", "", None, 11)}
  Group {{ Anchor: (Width: 8); }}
  {tbtn("GuildeBtnDisband", "Dissoudre", 130, 34, "danger", "", False, 11)}
}}'''
    ow = (W - 36 - 14) // 2
    opens = []
    for r in range(3):
        cells = "\n".join(open_guild_card(i, ow) for i in range(r * 2, min(r * 2 + 2, 5)))
        opens.append(f'''Group {{
  Anchor: (Height: 92{", Top: 12" if r else ""});
  LayoutMode: Left;
{indent(cells, 2)}
}}''')
    no_guild = f'''Group #GuildeNoGuild {{
  LayoutMode: Top;
  Visible: false;
{indent(hero("Aucune guilde", "Rejoignez une guilde qui recrute, ou fondez la vôtre chez un Maître de guilde, en ville."), 2)}
  Group {{
    Anchor: (Top: 8, Height: 74);
    LayoutMode: Center;
{indent(tile("Niveau requis pour fonder", "GdReqLevel", 240, value="120", value_color="#ffd66b"), 4)}
    Group {{ Anchor: (Width: 14); }}
{indent(tile("Coût de fondation", "GdReqCost", 240, value="150 000 or", value_color="#ffd66b"), 4)}
  }}
  Group {{ Anchor: (Height: 22); }}
{indent(card("Guildes qui recrutent", chr(10).join(opens) + chr(10) + pager("GOpenBtnPrev", "GOpenPage", "GOpenBtnNext"),
             "Height: 470", "GuildeOpenGuildSection"), 2)}
}}'''
    noble = disabled_card("Guilde indisponible", [
        ("Les membres d'une famille noble ne peuvent pas créer ou rejoindre une guilde.", 14, "#c4ccd8", 40),
        ("Quittez votre famille pour accéder aux guildes.", 12, "#8a94a8", 20)], "GuildeNobleBlock")
    return f'''                    // >>> Guilde (scripts/system/gen_pages_ui.py : modifier le script, pas ce bloc)
                    Group #TabGuilde {{
  LayoutMode: Top;
  Visible: false;

{indent(noble, 2)}

{indent(no_guild, 2)}

  // --- membre d'une guilde : fiche a gauche, membres et gestion a droite ---
  Group #GuildeHasGuild {{
    LayoutMode: Left;
    Visible: false;
{indent(card("Votre guilde", sheet, f"Width: {left_w}, Height: 860"), 4)}
    Group {{ Anchor: (Width: 14); }}
{indent(card("Membres", side, f"Width: {right_w}, Height: 860", pad="Horizontal: 18, Top: 12, Bottom: 14"), 4)}
  }}
                    }}
                    // <<< Guilde
'''


# =================================================================== QUETES
# 2026-12-03 : journal trie par categorie (en-tete #QuestCat<n> devant la premiere quete de chaque categorie) et qui defile
QROWS = 30


def quest_cat(n):
    return f'''Group #QuestCat{n} {{
  Anchor: (Height: 30, Top: 6);
  LayoutMode: Left;
  Visible: false;
  Group {{ Anchor: (Width: 10, Height: 10, Top: 10); Background: "CardOrn.png"; }}
  {lbl(None, 12, "#f2c45e", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Left: 8", f"QuestCatName{n}")[:-2]} FlexWeight: 1; }}
  {lbl(None, 11, "#8a94a8", "HorizontalAlignment: End, VerticalAlignment: Center", "Width: 90", f"QuestCatCount{n}")}
}}
Group #QuestCatLine{n} {{ Anchor: (Height: 1, Bottom: 6); Background: #e8b34f(0.25); Visible: false; }}'''


def quest_row(n):
    return f'''Button #QuestRow{n} {{
  Anchor: (Height: 62, Bottom: 6);
  Visible: false;
  Style: (Default: (Background: (TexturePath: "ApTile.png", Border: 8)), Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
  Group #QuestSel{n} {{ Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0); Background: (TexturePath: "SbPlus.png", Border: 6); Visible: false; }}
  Group {{
    Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0);
    LayoutMode: Left;
    Padding: (Left: 8, Right: 10, Vertical: 8);
    Group #QuestBar{n} {{ Anchor: (Width: 4); Background: #c99436; }}
    Group {{
      FlexWeight: 1;
      LayoutMode: Top;
      Padding: (Left: 10);
      Group {{
        Anchor: (Height: 22);
        LayoutMode: Left;
        Label #QuestName{n} {{ FlexWeight: 1; Style: (FontSize: 14, RenderBold: true, TextColor: #f2c45e, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10); }}
        Label #QuestState{n} {{ Anchor: (Width: 90); Style: (FontSize: 10, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #7ed47e, HorizontalAlignment: End, VerticalAlignment: Center); }}
      }}
      Group {{
        Anchor: (Top: 4, Height: 18);
        LayoutMode: Left;
        Label #QuestObj{n} {{ FlexWeight: 1; Style: (FontSize: 11, RenderBold: true, RenderUppercase: true, TextColor: #8a94a8, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8); }}
        Label #QuestProg{n} {{ Anchor: (Width: 80); Style: (FontSize: 12, RenderBold: true, TextColor: #c4ccd8, HorizontalAlignment: End, VerticalAlignment: Center); }}
      }}
    }}
  }}
}}'''


def about_row(i, name, id_):
    return f'''Group {{
  Anchor: (Height: 32);
  LayoutMode: Left;
  Background: {row_bg(i)};
  Padding: (Horizontal: 10);
  {lbl(name, 12, "#9aa4b8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Width: 130")}
  {lbl(None, 13, "#eef2f8", "HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "", id_)[:-2]} FlexWeight: 1; }}
}}'''


def quetes():
    left_w, right_w = 380, W - 380 - 14
    rows = "\n".join(quest_cat(n) + "\n" + quest_row(n) for n in range(QROWS))
    log = f'''{lbl(None, 12, "#9aa4b8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 22", "QuestHeader")}
Label #QuestEmpty {{ Anchor: (Top: 30, Height: 60); Visible: false; Text: "Aucune quête en cours. Les quêtes se prennent et se rendent aux tableaux et aux panneaux."; Style: (FontSize: 13, TextColor: #8a94a8, HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true); }}
Group {{ Anchor: (Height: 4); }}
Group {{
  FlexWeight: 1;
  LayoutMode: TopScrolling;
  ScrollbarStyle: $C.@DefaultScrollbarStyle;
  Padding: (Right: 8);
{indent(rows, 2)}
}}'''
    details = f'''{empty_state("Choisissez une quête", "Cliquez sur une quête du journal pour voir son objectif et ses récompenses.", "QdEmpty", True)}
Group #QdBody {{
  LayoutMode: Top;
  Visible: false;
  {lbl(None, 24, "#ffffff", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 14", "Height: 34", "QdName")}
  {lbl(None, 11, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Height: 18", "QdMeta")}
  {lbl(None, 13, "#9aa4b8", "VerticalAlignment: Start, Wrap: true", "Top: 10, Height: 60", "QdDesc")}
  Group {{ Anchor: (Height: 10); }}
{indent(section("Objectif", "QdState", 160), 2)}
  Group {{
    Anchor: (Top: 6, Height: 26);
    LayoutMode: Left;
    Padding: (Horizontal: 10);
    Group {{ Anchor: (Width: 14, Height: 14, Top: 6); Background: "CardOrn.png"; }}
    {lbl(None, 13, "#f2c45e", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "Left: 10", "QdObj")[:-2]} FlexWeight: 1; }}
  }}
  Group {{
    Anchor: (Top: 6, Height: 16);
    LayoutMode: Left;
    Padding: (Left: 34, Right: 10);
    Group {{ FlexWeight: 1; Anchor: (Height: 6, Top: 5); Background: #05070b(0.9);
      ProgressBar #QdBar {{ BarTexturePath: "../Status/XPFill.png"; Value: 0.0; }} }}
    {lbl(None, 13, "#f2c45e", "HorizontalAlignment: End, VerticalAlignment: Center", "Width: 90", "QdProg")}
  }}
  Group {{ Anchor: (Height: 18); }}
{indent(section("Récompenses"), 2)}
  {lbl(None, 14, "#ffd66b", "VerticalAlignment: Center, Wrap: true", "Top: 6, Height: 40, Horizontal: 10", "QdReward")}
  Group {{ Anchor: (Height: 14); }}
{indent(section("À propos"), 2)}
{indent(about_row(0, "Catégorie", "QdCat"), 2)}
{indent(about_row(1, "Donneur", "QdGiver"), 2)}
{indent(about_row(2, "Suite", "QdNext"), 2)}
  Group {{ FlexWeight: 1; }}
  Group {{ Anchor: (Height: 1); Background: #8a9cc0(0.18); }}
  Group {{
    Anchor: (Top: 12, Height: 38);
    LayoutMode: Left;
    Group {{ FlexWeight: 1; }}
    Button #QdTrack {{
      Anchor: (Width: 260, Height: 38);
      Style: (Default: (Background: (TexturePath: "NavButton.png", Border: 8)), Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
      Group #QdTrackOn {{ Background: (TexturePath: "NavTabActive.png", Border: 10); Visible: false; }}
      {lbl("Suivre cette quête", 13, "#e9eef7", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "", "QdTrackLbl")}
    }}
  }}
}}'''
    return f'''                    // >>> Quetes (scripts/system/gen_pages_ui.py : modifier le script, pas ce bloc)
        Group #TabQuetes {{
  LayoutMode: Left;
  Visible: false;
{indent(card("Journal des quêtes", log, f"Width: {left_w}, Height: 860", pad="Horizontal: 14, Top: 10, Bottom: 10"), 2)}
  Group {{ Anchor: (Width: 14); }}
{indent(card("Détails de la quête", details, f"Width: {right_w}, Height: 860", pad="Horizontal: 22, Top: 16, Bottom: 18"), 2)}
        }}
                    // <<< Quetes
'''


# =================================================================== CLASSES (ex-Competences, facon « Classes » de la reference)
# L'onglet garde ses identifiants de code (#TabCompetences, #TabBtnCompetences, CompetencesTab) ; seul le libelle devient
# « Classes » (demande du 2026-12-01). Touche A = capacite de l'arme tenue (HUD : A affiche a la place de Q).
LOADOUT = [("A", "Arme", "Capacité de l'arme tenue"), ("E", "Compétence 1", "Rune principale et 2 soutiens"),
           ("R", "Compétence 2", "Rune principale et 2 soutiens"), ("T", "Compétence 3", "Touche « capacité 4 » du jeu"),
           ("P", "Passifs", "Passifs de classe et appris")]
# 2026-12-03 (« je prefere un scroll qu'un changement de page ») : la liste defile ; une ligne par competence possible
# = 50 places du sac de runes (RuneBag) + les 2 touches E et R = 52 (= ClassesView.ROWS).
LIST_ROWS = 52
# 2026-12-01 (soir, « enlever le profil de gauche pour avoir toute la fenetre ») : l'onglet Classes cache la carte du
# personnage (SystemScreen.sidebar) ; le contenu fait alors 1516 - 2 x 14 - 2 x 6 = 1476 de large, moins la barre de
# defilement : CW = 1460 (au lieu de W = 960).
CW = 1460
# 2026-12-03 (« augmente la taille de la zone de l'arbre ») : la carte Talents prend toute la hauteur de l'onglet (« Votre
# build » ne couvre plus que les deux colonnes de gauche) et 50 de plus en largeur (liste des competences 480 -> 430)
# 2026-12-07 (« votre build et competences : augmente la width ; la zone talent juste un espace a la meme hauteur que votre
# build ») : en haut « Votre build » (BUILD_W) et la petite carte Talents (TALENTS_W, 156 de haut) ; dessous, sur toute la
# largeur, les emplacements (LEFT_W) et la liste des competences (RUNES_W) en deux colonnes de lignes.
LEFT_W, GAP = 400, 12
RUNES_W = CW - LEFT_W - GAP                                # 1048
TALENTS_W = 440
BUILD_W = CW - GAP - TALENTS_W                             # 1008
BUILD_H = 156
BODY_H = 692                                               # 156 (build) + 12 + 692 = 860
TAB_H = BUILD_H + 12 + BODY_H                              # 860, comme les autres onglets
ROW_W = (RUNES_W - 24 - 8 - 8 - 24) // 2                   # ligne de la liste : 2 par rangee (marges, defilement + barre, ecart) = 492
# fenetre flottante au survol (v3, 2026-12-03) : largeurs = ClassesView.HOVER_SKILL_W / HOVER_TALENT_W
HOVER_SKILL_W, HOVER_TALENT_W = 380, 300


def keycap(letter, size=26, id_=None):
    return f'''Group {{
  Anchor: (Width: {size}, Height: {size});
  Background: (TexturePath: "../Hud/HudSkillKey.png", Border: 8);
  {lbl(letter, 13, "#fff0c8", "HorizontalAlignment: Center, VerticalAlignment: Center", f"Left: 0, Top: 0, Width: {size}, Height: {size}", id_)}
}}'''


def load_row(k, title, sub):
    """Ligne d'emplacement facon « LOADOUT » : case (icone), touche + nom, sous-titre, chevron ; #SkLoadXOn = choisie."""
    return f'''Button #SkLoad{k} {{
  Anchor: (Height: 64, Bottom: 6);
  Style: (Default: (Background: (TexturePath: "ApTile.png", Border: 8)), Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
  Group #SkLoad{k}On {{ Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0); Background: (TexturePath: "SbPlus.png", Border: 6); Visible: false; }}
  Group {{
    Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0);
    LayoutMode: Left;
    Padding: (Left: 9, Right: 12, Vertical: 8);
    Group {{
      Anchor: (Width: 48, Height: 48);
      Background: "ApSlot.png";
      LayoutMode: CenterMiddle;
      ItemIcon #SkLoad{k}Icon {{ Anchor: (Width: 42, Height: 42); Visible: false; }}
    }}
    Group {{
      FlexWeight: 1;
      LayoutMode: Top;
      Padding: (Left: 12, Top: 2);
      Group {{
        Anchor: (Height: 24);
        LayoutMode: Left;
{indent(keycap(k, 22), 8)}
        {lbl(title, 14, "#eef2f8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Left: 8")}
      }}
      {lbl(sub, 12, "#8a94a8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "Top: 2, Height: 18", f"SkLoad{k}Sub")}
    }}
    {lbl(">", 16, "#8a94a8", "HorizontalAlignment: Center, VerticalAlignment: Center", "Width: 16")}
  }}
}}'''


def det_row(i, name, id_, color="#eef2f8"):
    return f'''Group {{
  Anchor: (Height: 28);
  LayoutMode: Left;
  Background: {row_bg(i)};
  Padding: (Horizontal: 10);
  {lbl(name, 13, "#9aa4b8", "VerticalAlignment: Center", "Width: 110")}
  {lbl(None, 13, color, "HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "", id_)[:-2]} FlexWeight: 1; }}
}}'''


def build_card():
    """« Votre build » : classe (icone, nom, niveau, progression), description et armes, evolutions a droite."""
    evo = "\n".join(f'''Group #SkEvo{i} {{
  Anchor: (Width: 62, Height: 60, Left: 4);
  Visible: false;
  LayoutMode: Top;
  Group {{ Anchor: (Height: 44); LayoutMode: Center;
    Group {{ Anchor: (Width: 44, Height: 44); Background: "ApSlot.png"; LayoutMode: CenterMiddle;
      ItemIcon #SkEvoIcon{i} {{ Anchor: (Width: 34, Height: 34); }} }} }}
  {lbl(None, 10, "#8a94a8", "RenderUppercase: true, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Top: 2, Height: 14", f"SkEvoLbl{i}")}
}}''' for i in range(3))
    return f'''Group {{
  Anchor: (Height: 156);
  Background: (TexturePath: "ApCard.png", Border: 12);
  LayoutMode: Top;
  Padding: (Horizontal: 14, Top: 8, Bottom: 10);
  Group {{
    Anchor: (Height: 26);
    LayoutMode: Left;
    Group {{ Anchor: (Width: 10, Height: 10, Top: 8); Background: "CardOrn.png"; }}
    {lbl("Votre build", 15, "#f2c45e", "VerticalAlignment: Center", "Left: 8, Width: 300")}
    Group {{ FlexWeight: 1; }}
    Group {{
      Anchor: (Width: 190, Height: 22, Top: 2);
      Background: (TexturePath: "ApTile.png", Border: 8);
      LayoutMode: Left;
      Padding: (Horizontal: 10);
      {lbl("Touches occupées", 11, "#8a94a8", "VerticalAlignment: Center", "Width: 120")}
      {lbl(None, 12, "#eef2f8", "HorizontalAlignment: End, VerticalAlignment: Center", "", "RuneEquippedCount")[:-2]} FlexWeight: 1; }}
    }}
  }}
  Group {{
    Anchor: (Top: 6, Height: 96);
    Background: (TexturePath: "ApTile.png", Border: 8);
    LayoutMode: Left;
    Padding: (Horizontal: 12, Vertical: 10);
    Group {{
      Anchor: (Width: 72, Height: 72);
      Background: "ApSlot.png";
      LayoutMode: CenterMiddle;
      ItemIcon #SkClassIcon {{ Anchor: (Width: 56, Height: 56); }}
    }}
    Group {{
      Anchor: (Width: 200);
      LayoutMode: Top;
      Padding: (Left: 14, Top: 4);
      Group {{
        Anchor: (Height: 28);
        LayoutMode: Left;
        Label #SkClassName {{ Anchor: (Width: 116); Style: (FontSize: 22, RenderBold: true, TextColor: #ffffff, RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 13); }}
        Group {{ Anchor: (Width: 64, Height: 22, Top: 3); Background: (TexturePath: "SbPlus.png", Border: 6);
          {lbl(None, 12, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center", "Left: 0, Top: 0, Width: 64, Height: 22", "SkClassLvl")} }}
      }}
      Group {{ Anchor: (Top: 10, Height: 6); Background: #05070b(0.9);
        ProgressBar #SkClassXp {{ BarTexturePath: "../Status/XPFill.png"; Value: 0.0; }} }}
      Group {{
        Anchor: (Top: 4, Height: 16);
        LayoutMode: Left;
        {lbl("Progression", 11, "#8a94a8", "VerticalAlignment: Center", "Width: 100")}
        {lbl(None, 11, "#9aa4b8", "HorizontalAlignment: End, VerticalAlignment: Center", "", "SkClassXpText")[:-2]} FlexWeight: 1; }}
      }}
    }}
    Group {{
      FlexWeight: 1;
      LayoutMode: Top;
      Padding: (Left: 12, Right: 8);
      {lbl(None, 11, "#c4ccd8", "VerticalAlignment: Center, Wrap: true", "Height: 76", "SkClassDesc")}
    }}
    Group {{
      Anchor: (Width: 198);
      LayoutMode: Top;
      {lbl("Évolutions", 11, "#c4ccd8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Height: 16", "SkEvoTitle")}
      Group {{
        Anchor: (Height: 60);
        LayoutMode: Center;
{indent(evo, 8)}
        {lbl(None, 11, "#c4ccd8", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", "Width: 196, Height: 58", "SkEvoMore")[:-2]} Visible: false; }}
      }}
    }}
  }}
}}'''


def left_column():
    loadout = "\n".join(load_row(k, t, s) for k, t, s in LOADOUT)
    rec_body = "\n".join([
        lbl("Caractéristiques", 11, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Height: 18"),
        lbl(None, 14, "#eef2f8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10", "Top: 4, Height: 24", "SkRec0"),
        lbl(None, 14, "#eef2f8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10", "Height: 24", "SkRec1"),
        "Group { Anchor: (Top: 8, Height: 1); Background: #8a9cc0(0.18); }",
        lbl("Armes", 11, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Top: 8, Height: 18"),
        lbl(None, 13, "#c4ccd8", "VerticalAlignment: Start, Wrap: true", "Top: 2, Height: 38", "SkWeapons"),
        lbl("Runes de classe", 11, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Top: 4, Height: 18"),
        lbl(None, 13, "#c4ccd8", "VerticalAlignment: Start, Wrap: true", "Top: 2, Height: 64", "SkClassRunes")])
    return f'''Group {{
  Anchor: (Width: {LEFT_W});
  LayoutMode: Top;
{indent(card("Emplacements", loadout, "Height: 410", pad="Horizontal: 12, Top: 12, Bottom: 6"), 2)}
  Group {{ Anchor: (Height: 12); }}
{indent(card("Recommandé", rec_body, f"Height: {BODY_H - 410 - 12}", pad="Horizontal: 16, Top: 10, Bottom: 8"), 2)}
}}'''


def list_row(i):
    """Ligne de la liste (« ABILITIES FOR … ») : icone de la competence, nom, recharge et cout (ou refus en rouge), touche."""
    left = ", Left: 8" if i % 2 else ""
    return f'''Button #SkRow{i} {{
  Anchor: (Width: {ROW_W}, Height: 62{left});
  Visible: false;
  Style: (Default: (Background: (TexturePath: "ApTile.png", Border: 8)), Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
  Group #SkRow{i}On {{ Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0); Background: (TexturePath: "SbPlus.png", Border: 6); Visible: false; }}
  Group {{
    Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0);
    LayoutMode: Left;
    Padding: (Left: 8, Right: 10, Vertical: 7);
    Group {{
      Anchor: (Width: 48, Height: 48);
      Background: "ApSlot.png";
      LayoutMode: CenterMiddle;
      ItemIcon #SkRowIcon{i} {{ Anchor: (Width: 44, Height: 44); }}
    }}
    Group {{
      FlexWeight: 1;
      LayoutMode: Top;
      Padding: (Left: 10, Top: 3);
      {lbl(None, 14, "#eef2f8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "Height: 22", f"SkRowName{i}")}
      {lbl(None, 11, "#8a94a8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Height: 18", f"SkRowSub{i}")}
    }}
    Group #SkRowKeyBox{i} {{
      Anchor: (Width: 28, Height: 28, Top: 10);
      Visible: false;
      Background: (TexturePath: "../Hud/HudSkillKey.png", Border: 8);
      {lbl(None, 13, "#fff0c8", "HorizontalAlignment: Center, VerticalAlignment: Center", "Left: 0, Top: 0, Width: 28, Height: 28", f"SkRowKey{i}")}
    }}
  }}
}}'''


def runes_card():
    """Colonne du milieu (« ABILITIES FOR … » de la reference) : la liste des competences du joueur (runes de son sac et de
    ses touches), une ligne cliquable par competence ; le bouton « Associer » est dans la fiche (carte Talents).
    2026-12-03 : liste a defilement (plus de pages), compteur en haut a droite."""
    # 2026-12-07 : deux lignes par rangee (#SkPair<j>, cachee par ClassesView si sa premiere ligne est vide)
    rows = "\n".join(f'''Group #SkPair{j} {{
  Anchor: (Height: 62, Bottom: 6);
  LayoutMode: Left;
  Visible: false;
{indent(list_row(2 * j), 2)}
{indent(list_row(2 * j + 1), 2)}
}}''' for j in range(LIST_ROWS // 2))
    body = f'''{section("Pour la touche", "SkListFor", 90)}
{lbl(None, 12, "#8a94a8", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", "Top: 120, Height: 60", "SkListEmpty")}
Group #SkListScroll {{
  FlexWeight: 1;
  LayoutMode: TopScrolling;
  ScrollbarStyle: $C.@DefaultScrollbarStyle;
  Padding: (Right: 8);
{indent(rows, 2)}
}}
Group {{
  Anchor: (Height: 26);
  LayoutMode: Left;
  Padding: (Horizontal: 6);
  {lbl(None, 12, "#9aa4b8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Width: 360", "SkListPage")}
  {lbl(None, 12, "#e8b34f", "HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "", "SkDetHint")[:-2]} FlexWeight: 1; }}
}}'''
    return card("Compétences", body, f"Width: {RUNES_W}, Height: {BODY_H}", pad="Horizontal: 12, Top: 8, Bottom: 8")


def _sheets():
    """Fiche de la fenetre flottante d'une competence (#SkSheetView, dans #SkHover de l'onglet Classes). L'info-bulle d'un
    talent est _tl_tooltip (v5, 2026-12-08)."""
    stat = lambda name, id_, w, color="#eef2f8": f'''Group {{
  FlexWeight: 1;
  LayoutMode: Top;
  Background: #ffffff(0.04);
  Padding: (Horizontal: 6, Vertical: 2);
  {lbl(name, 9, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Height: 14")}
  {lbl(None, 12, color, "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Height: 17", id_)}
}}
Group {{ Anchor: (Width: 4); }}'''
    sheet = f'''Group #SkSheetView {{
  FlexWeight: 1;
  LayoutMode: Top;
  Visible: false;
  Group #SkDetEmpty {{
    FlexWeight: 1;
    LayoutMode: Top;
    Visible: false;
    {lbl(None, 14, "#e8b34f", "RenderUppercase: true, LetterSpacing: 2, HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 22", "SkDetEmptyTitle")}
    {lbl(None, 12, "#8a94a8", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", "Top: 6, Height: 44", "SkDetEmptyText")}
  }}
  Group #SkDetBody {{
    FlexWeight: 1;
    LayoutMode: Top;
    Group {{
      Anchor: (Height: 42);
      LayoutMode: Left;
      Group {{ Anchor: (Width: 42, Height: 42); Background: "ApSlot.png"; LayoutMode: CenterMiddle;
        ItemIcon #SkDetIcon {{ Anchor: (Width: 36, Height: 36); }} }}
      Group {{
        FlexWeight: 1;
        LayoutMode: Top;
        Padding: (Left: 10);
        {lbl(None, 16, "#ffffff", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10", "Height: 22", "SkDetName")}
        {lbl(None, 10, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Height: 16", "SkDetType")}
      }}
      Group {{ Anchor: (Width: 28, Height: 28, Top: 2); Background: (TexturePath: "../Hud/HudSkillKey.png", Border: 8);
        {lbl(None, 13, "#fff0c8", "HorizontalAlignment: Center, VerticalAlignment: Center", "Left: 0, Top: 0, Width: 28, Height: 28", "SkDetKey")} }}
    }}
    Group {{
      Anchor: (Top: 8, Height: 37);
      LayoutMode: Left;
{indent(stat("Recharge", "SkDetCd", 62), 6)}
{indent(stat("Coût", "SkDetCost", 96, "#7fb4ff"), 6)}
{indent(stat("Rareté", "SkDetRarity", 80), 6)}
    }}
    Group {{ Anchor: (Top: 6, Height: 1); Background: #e8b34f(0.35); }}
    Group {{
      FlexWeight: 1;
      LayoutMode: TopScrolling;
      ScrollbarStyle: $C.@DefaultScrollbarStyle;
      Padding: (Top: 6, Right: 6);
      Label #SkDetDesc {{ Anchor: (Bottom: 4); Style: (FontSize: 12, RenderBold: true, TextColor: #d2dbe6, Wrap: true); }}
      {lbl("Soutiens", 9, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Height: 14")}
      Label #SkDetSup {{ Anchor: (Bottom: 4); Style: (FontSize: 12, RenderBold: true, TextColor: #c4ccd8, Wrap: true); }}
      Label #SkDetReq {{ Anchor: (Bottom: 2); Style: (FontSize: 12, RenderBold: true, TextColor: #ff8f84, Wrap: true); }}
    }}
    // identifiants encore ecrits par le code, caches
    Group {{
      Anchor: (Height: 1);
      Visible: false;
      LayoutMode: Left;
      {lbl(None, 1, "#000000", "", "Width: 1", "SkDetKeyRow")}
      {tbtn("SkAssign", "Associer", 10, 1, "gold", "", None, 13)}
      {tbtn("SkUnassign", "Retirer", 10, 1, "danger", "", None, 13)}
    }}
  }}
}}'''
    return sheet


def _hover_box(id_, width, inner):
    """Fenetre flottante : filet d'or d'1 px (fond du cadre) autour d'un fond sombre presque opaque."""
    return f'''Group #{id_} {{
  Anchor: (Left: 0, Top: 0, Width: {width}, Height: 300);
  Visible: false;
  Background: #e8b34f(0.7);
  LayoutMode: Top;
  Padding: (Horizontal: 1, Vertical: 1);
  Group {{
    FlexWeight: 1;
    Background: #080b12(0.97);
    LayoutMode: Top;
    Padding: (Horizontal: 12, Top: 10, Bottom: 8);
{indent(inner, 4)}
  }}
}}'''


def talents_card():
    """Carte Talents de l'onglet Classes, a droite de « Votre build » et de la meme hauteur (2026-12-07) : l'icone d'arbre
    #TlOpen ouvre l'arbre plein ecran (#TlModal, tree_modal) ; a cote, le titre de l'arbre, les points disponibles et une
    ligne par branche (#TlCard*, remplis par gui/tabs/TalentsView.fill)."""
    rows = []
    for b in range(TL_BRANCHES):
        rows.append(f'''Group {{
  Anchor: (Height: 20, Top: {4 if b else 6});
  LayoutMode: Left;
  ItemIcon #TlCardIcon{b} {{ Anchor: (Width: 18, Height: 18, Top: 1); }}
  {lbl(None, 11, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Left: 8, Width: 112", f"TlCardBranch{b}")}
  Group {{ FlexWeight: 1; LayoutMode: Middle;
    Group {{ Anchor: (Height: 4); Background: #05070b(0.95);
      ProgressBar #TlCardBar{b} {{ BarTexturePath: "../Status/XPFill.png"; Value: 0.0; }} }} }}
  {lbl(None, 10, "#8a94a8", "HorizontalAlignment: End, VerticalAlignment: Center", "Width: 62", f"TlCardBranchPts{b}")}
}}''')
    return f'''Group #SkDetCard {{
  Anchor: (Width: {TALENTS_W}, Height: {BUILD_H});
  Background: (TexturePath: "ApCard.png", Border: 12);
  LayoutMode: Left;
  Padding: (Horizontal: 12, Vertical: 12);
  Button #TlOpen {{
    Anchor: (Width: 132, Height: 132);
    Style: (Default: (Background: (TexturePath: "TlColBg.png", Border: 10)), Hovered: (Background: (TexturePath: "TlColBgOn.png", Border: 10)), Sounds: $C.@ButtonSounds);
    Group {{ Anchor: (Left: 21, Top: 6, Width: 90, Height: 90); Background: "TlTreeIcon.png"; }}
    {lbl("Ouvrir l'arbre", 10, "#f2c45e", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Left: 4, Top: 102, Width: 124, Height: 20")}
  }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 14, Top: 2);
    Group {{
      Anchor: (Height: 22);
      LayoutMode: Left;
      Group {{ Anchor: (Width: 10, Height: 10, Top: 6); Background: "CardOrn.png"; }}
      {lbl(None, 14, "#f2c45e", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "Left: 8, Width: 250", "TlCardTitle")}
    }}
    {lbl(None, 12, "#8fe0a0", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Height: 18", "TlCardPoints")}
    Group #TlCardRows {{
      LayoutMode: Top;
{indent(chr(10).join(rows), 6)}
    }}
  }}
}}'''


# --------------------------------------------------------------- arbre de talents (v5, 2026-12-08, maquette « 1a »)
# Demande : « refais l'ecran Arbre du Guerrier selon la maquette 1a, rendre la progression lisible » (meme croix : classe
# au centre, 4 branches, 7 paliers). Fenetre plein ecran #TlModal ouverte par #TlOpen (onglet Classes). La scene #TlStage
# fait 1920 x 1080, le repere de la maquette : l'interface du jeu est dessinee dans un espace de 1080 unites de haut que le
# client met a l'echelle de la fenetre, donc l'echelle est uniforme. La scene est centree ; l'en-tete, les boutons et la
# legende sont ancres aux bords de l'ecran (sur un ecran plus etroit que 16/9 ils restent visibles).
# Rempli par gui/tabs/TalentsView.java ; geometrie recopiee dans gui/tabs/TalentLayout.java (genere ici).


def _talent_topo():
    """TOPO, TIERS, BRANCHES de scripts/classes/talents.py (le meme dessin pour toutes les branches)."""
    import importlib.util as _ilu
    spec = _ilu.spec_from_file_location("talents", os.path.join(HERE, "..", "classes", "talents.py"))
    m = _ilu.module_from_spec(spec)
    spec.loader.exec_module(m)
    return m.TOPO, m.TIERS, m.BRANCHES, m.TIER_REQ


TL_TOPO, TL_TIERS, TL_BRANCHES, TL_TIER_REQ = _talent_topo()
# carte de l'onglet : zone de la fiche flottante (#SkStage) et bouton d'ouverture
SK_STAGE_W, SK_STAGE_H = CW, BODY_H      # #SkStage = toute la rangee du bas (emplacements + liste)
TL_SW, TL_SH = 1920, 1080                # scene = repere de la maquette
TL_CX, TL_CY = 960, 545                  # centre de la croix (C)
TL_N = 46                                # talent
TL_MED = 150                             # medaillon central
TL_SPINE_R = 72                          # l'epine part du bord du medaillon
TL_LINK = 2                              # epaisseur des epines et barres transversales
TL_GOLD_LINK = "#ad8539"                 # rgba(227,173,69,.75) sur le fond #090b15 (jamais d'alpha par ui.set)
TL_NEUTRAL, TL_SHUT = "#3a4058", "#232637"
TL_CARD_W, TL_CARD_H = 210, 72           # etiquette d'une branche
TL_HEAD_X, TL_HEAD_Y, TL_HEAD_W = 64, 52, 460
TL_BAR_W = 428                           # barre de progression (0 a TIER_REQ[-1] points)
TL_TIP_PAD = 16                          # marge de l'ombre autour de l'info-bulle
TL_TITLE = 'FontName: "Secondary"'       # police titre du jeu (capitales) ; le corps garde la police par defaut
# coin haut gauche des etiquettes de branches (0 Armes haut, 1 Rempart droite, 2 Fureur bas, 3 Gladiateur gauche)
TL_CARDS = {0: (1190, 34), 1: (1560, TL_CY + 110), 2: (1190, 970), 3: (170, TL_CY - 190)}
ROMAN = ["I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX"]


def tl_vert(b):
    return b in (0, 2)


def tl_dh(t):
    return 135 + 104 * t                 # branches horizontales (Rempart, Gladiateur)


def tl_dv(t):
    return 112 + 64 * t                  # branches verticales (Armes, Fureur)


def tl_dist(b, t):
    return tl_dv(t) if tl_vert(b) else tl_dh(t)


def tl_spread(b, t):
    """Ecart entre les talents d'un palier, en eventail : il grandit avec la distance au centre."""
    return 70 + 22 * t if tl_vert(b) else 64 + 14 * t


def tl_tier_nodes(t):
    """Places (k) du palier t, de la colonne 0 a 2."""
    return sorted((k for k, e in enumerate(TL_TOPO) if e[0] == t), key=lambda k: TL_TOPO[k][1])


def tl_offset(b, k):
    t = TL_TOPO[k][0]
    nodes = tl_tier_nodes(t)
    return (nodes.index(k) - (len(nodes) - 1) / 2) * tl_spread(b, t)


def tl_point(b, d, off):
    """Point a la distance d du centre le long de la branche b, decale de off en travers."""
    return {0: (TL_CX + off, TL_CY - d), 1: (TL_CX + d, TL_CY + off),
            2: (TL_CX + off, TL_CY + d), 3: (TL_CX - d, TL_CY + off)}[b]


def tl_center(b, k):
    """Centre du talent k de la branche b dans #TlStage (= TalentLayout.X / Y)."""
    x, y = tl_point(b, tl_dist(b, TL_TOPO[k][0]), tl_offset(b, k))
    return round(x), round(y)


def tl_seg_rect(b, d0, d1):
    """Rectangle d'un morceau d'epine (de d0 a d1 le long de la branche b) : (left, top, w, h)."""
    h2 = TL_LINK // 2
    if b == 0: return TL_CX - h2, TL_CY - d1, TL_LINK, d1 - d0
    if b == 2: return TL_CX - h2, TL_CY + d0, TL_LINK, d1 - d0
    if b == 1: return TL_CX + d0, TL_CY - h2, d1 - d0, TL_LINK
    return TL_CX - d1, TL_CY - h2, d1 - d0, TL_LINK


def tl_cross_rect(b, t):
    """Barre transversale du palier t (d'un talent extreme a l'autre), None s'il n'a qu'un talent."""
    nodes = tl_tier_nodes(t)
    if len(nodes) < 2: return None
    (x0, y0), (x1, y1) = tl_center(b, nodes[0]), tl_center(b, nodes[-1])
    h2 = TL_LINK // 2
    if tl_vert(b): return min(x0, x1), y0 - h2, abs(x1 - x0), TL_LINK
    return x0 - h2, min(y0, y1), TL_LINK, abs(y1 - y0)


def tl_tag_pos(t):
    """Etiquette de l'anneau du palier t : a 45 degres en haut a droite de l'ellipse."""
    return round(TL_CX + tl_dh(t) * 0.7071), round(TL_CY - tl_dv(t) * 0.7071)


# ---- anneaux des paliers : une ellipse par palier, coupee en arcs (atlas : seuls les pixels proches du trait comptent)
TL_ARC_DIR = "TlArcs"                    # sous System/ : S<t>_<i>.png (trait plein) et D<t>_<i>.png (pointilles)
TL_DASH, TL_GAP = 5.0, 4.0               # pointilles (unites le long de l'ellipse)


def _ellipse_table(a, b, n=6000):
    th = [2 * math.pi * i / n for i in range(n + 1)]
    pts = [(a * math.cos(t), b * math.sin(t)) for t in th]
    cum = [0.0]
    for i in range(1, n + 1):
        cum.append(cum[-1] + math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]))
    return th, pts, cum


def tl_arcs():
    """(t, i, left, top, w, h) de chaque arc ; ecrit les textures blanches (teintees par le .ui) ; renvoie aussi les pixels."""
    sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
    import png  # noqa: E402
    import shutil
    out_dir = os.path.join(os.path.dirname(UI), TL_ARC_DIR)
    shutil.rmtree(out_dir, ignore_errors=True)
    os.makedirs(out_dir)
    arcs, total = [], 0
    for t in range(TL_TIERS):
        a, b = tl_dh(t), tl_dv(t)
        th, pts, cum = _ellipse_table(a, b)
        per = cum[-1]
        n_arc = max(16, 4 * math.ceil(per / 60 / 4))       # arcs d'environ 60 unites : petites boites
        nt = len(th) - 1

        def s_of(phi):
            f = phi / (2 * math.pi) * nt
            i = min(nt - 1, int(f))
            return cum[i] + (cum[i + 1] - cum[i]) * (f - i)

        for i in range(n_arc):
            t0, t1 = 2 * math.pi * i / n_arc, 2 * math.pi * (i + 1) / n_arc
            sel = [pts[j] for j in range(nt + 1) if t0 - 1e-9 <= th[j] <= t1 + 1e-9]
            x0 = math.floor(min(p[0] for p in sel) - 2) + TL_CX
            x1 = math.ceil(max(p[0] for p in sel) + 2) + TL_CX
            y0 = math.floor(min(p[1] for p in sel) - 2) + TL_CY
            y1 = math.ceil(max(p[1] for p in sel) + 2) + TL_CY
            w, h = x1 - x0, y1 - y0
            solid, dashed = [], []
            for py in range(h):
                rs, rd = [], []
                for px in range(w):
                    x, y = x0 + px + 0.5 - TL_CX, y0 + py + 0.5 - TL_CY
                    phi = math.atan2(y / b, x / a) % (2 * math.pi)
                    if not (t0 <= phi < t1):
                        rs.append([255, 255, 255, 0]); rd.append([255, 255, 255, 0]); continue
                    q = math.hypot(x / a, y / b)
                    g = math.hypot(x / (a * a), y / (b * b)) / max(q, 1e-9)
                    dist = abs(q - 1) / max(g, 1e-9)
                    cs = max(0.0, min(1.0, 0.5 + 0.5 - dist))            # trait plein de 1 u
                    cd = max(0.0, min(1.0, 0.75 + 0.5 - dist))           # pointilles de 1,5 u
                    ph = s_of(phi) % (TL_DASH + TL_GAP)
                    dash = max(0.0, min(1.0, min(ph + 0.5, TL_DASH + 0.5 - ph)))
                    rs.append([255, 255, 255, round(255 * cs)])
                    rd.append([255, 255, 255, round(255 * cd * dash)])
                solid.append(rs); dashed.append(rd)
            png.write(os.path.join(out_dir, f"S{t}_{i}.png"), w, h, solid)
            png.write(os.path.join(out_dir, f"D{t}_{i}.png"), w, h, dashed)
            total += 2 * w * h
            arcs.append((t, i, x0, y0, w, h))
    return arcs, total


TL_ARCS = []


def tree_textures():
    """Arcs des anneaux de paliers (gen_talents_textures.py fait le reste)."""
    global TL_ARCS
    TL_ARCS, px = tl_arcs()
    print(f"Anneaux des paliers : {len(TL_ARCS)} arcs, {px / 1e6:.3f} Mpx")
    old = os.path.join(os.path.dirname(UI), "TlOrbits.png")          # orbites de la v4
    if os.path.exists(old): os.remove(old)


def _tl_stars():
    """Champ d'etoiles discret : petits points fixes (aucune texture)."""
    import random
    rnd = random.Random(11)
    out = []
    for _ in range(150):
        x, y = rnd.randrange(8, TL_SW - 8), rnd.randrange(8, TL_SH - 8)
        if math.hypot((x - TL_CX) / 1.3, y - TL_CY) < 120: continue      # rien sous le medaillon
        sz = 2 if rnd.random() < 0.25 else 1
        out.append(f'Group {{ Anchor: (Left: {x}, Top: {y}, Width: {sz}, Height: {sz}); Background: #c8d6ff({rnd.uniform(0.12, 0.45):.2f}); }}')
    return out


def tl_node(b, k):
    i = f"{b}{k}"
    cx, cy = tl_center(b, k)
    n, h = TL_N, TL_N // 2
    box = f"Left: {cx - h}, Top: {cy - h}, Width: {n}, Height: {n}"
    g = TL_N + 36                                               # halo 0 0 18px
    return f"""Group #TlGlow{i} {{ Anchor: (Left: {cx - g // 2}, Top: {cy - g // 2}, Width: {g}, Height: {g}); Background: "TlGlow.png"; Visible: false; }}
Group #TlSMax{i} {{ Anchor: ({box}); Background: "TlNMax.png"; Visible: false; }}
Group #TlSLrn{i} {{ Anchor: ({box}); Background: "TlNLrn.png"; Visible: false; }}
Group #TlSAvl{i} {{ Anchor: ({box}); Background: "TlNAvl.png"; Visible: false; }}
Group #TlSLck{i} {{ Anchor: ({box}); Background: "TlNLck.png"; }}
CircularProgressBar #TlArc{i} {{ Anchor: ({box}); Value: 0.0; Background: #343a52; Color: #e3ad45; MaskTexturePath: "TlArcMask.png"; Visible: false; }}
ItemIcon #TlIcon{i} {{ Anchor: (Left: {cx - 14}, Top: {cy - 14}, Width: 28, Height: 28); }}
Group #TlVeil{i} {{ Anchor: ({box}); Background: "TlNVeil.png"; }}
Group #TlDot{i} {{ Anchor: (Left: {cx + 11}, Top: {cy - 21}, Width: 10, Height: 10); Background: "TlDot.png"; Visible: false; }}
Group #TlBadge{i} {{
  Anchor: (Left: {cx - 15}, Top: {cy + h - 8}, Width: 30, Height: 16);
  Visible: false;
  Group #TlPillG{i} {{ Anchor: (Left: 0, Top: 0, Width: 30, Height: 16); Background: "TlPillG.png"; Visible: false; }}
  Group #TlPillC{i} {{ Anchor: (Left: 0, Top: 0, Width: 30, Height: 16); Background: "TlPillC.png"; Visible: false; }}
  Group #TlPillV{i} {{ Anchor: (Left: 0, Top: 0, Width: 30, Height: 16); Background: "TlPillV.png"; Visible: false; }}
  {lbl(None, 10, "#eadfc4", "HorizontalAlignment: Center, VerticalAlignment: Center", "Left: 0, Top: 0, Width: 30, Height: 16", f"TlRank{i}")}
}}
Button #TlNode{i} {{ Anchor: ({box}); Style: (Default: (Background: #000000(0)), Hovered: (Background: "TlNHover.png"), Sounds: $C.@ButtonSounds); }}"""


def tree_grid():
    """La croix v5 : etoiles, halo, anneaux des paliers (3 calques par palier : ouvert / prochain / ferme), epines et
    barres transversales, talents, medaillon, etiquettes des anneaux et des branches. Ordre = ordre d'affichage."""
    parts = []
    hg = 1100
    parts.append(f'Group {{ Anchor: (Left: {TL_CX - hg // 2}, Top: {TL_CY - hg // 2}, Width: {hg}, Height: {hg}); Background: "TlRadial.png"; }}')
    parts += _tl_stars()
    full = f"Left: 0, Top: 0, Width: {TL_SW}, Height: {TL_SH}"
    for t in range(TL_TIERS):                                    # anneaux : un calque visible a la fois (TalentsView)
        for lay, kind, tint, vis in (("C", "D", "#ffffff(0.07)", True), ("N", "D", "#5fd38d(0.55)", False),
                                     ("O", "S", "#e3ad45(0.16)", False)):
            arcs = "\n".join(f'  Group {{ Anchor: (Left: {x}, Top: {y}, Width: {w}, Height: {h}); Background: (TexturePath: "{TL_ARC_DIR}/{kind}{tt}_{i}.png", Color: {tint}); }}'
                             for tt, i, x, y, w, h in TL_ARCS if tt == t)
            parts.append(f'Group #TlRg{lay}{t} {{\n  Anchor: ({full});{"" if vis else chr(10) + "  Visible: false;"}\n{arcs}\n}}')
    parts.append('Group #TlFlash { Anchor: (Left: 0, Top: 0, Width: 10, Height: 10); HitTestVisible: false; }')   # eclair d'un palier qui s'ouvre
    for b in range(TL_BRANCHES):                                 # epines : du medaillon au palier VII, un morceau par palier
        for t in range(TL_TIERS):
            d0 = TL_SPINE_R if t == 0 else tl_dist(b, t - 1)
            x, y, w, h = tl_seg_rect(b, d0, tl_dist(b, t))
            parts.append(f'Group #TlSp{b}{t} {{ Anchor: (Left: {x}, Top: {y}, Width: {w}, Height: {h}); Background: {TL_SHUT}; }}')
        for t in range(TL_TIERS):                                # barres transversales des paliers a 2 talents ou plus
            r = tl_cross_rect(b, t)
            if r:
                x, y, w, h = r
                parts.append(f'Group #TlX{b}{t} {{ Anchor: (Left: {x}, Top: {y}, Width: {w}, Height: {h}); Background: {TL_SHUT}; }}')
    for b in range(TL_BRANCHES):
        for k in range(len(TL_TOPO)):
            parts.append(tl_node(b, k))
    m, mh, g = TL_MED, TL_MED // 2, TL_MED + 90                  # medaillon : halo, arc (points depenses / gagnes), disque
    parts.append(f'Group {{ Anchor: (Left: {TL_CX - g // 2}, Top: {TL_CY - g // 2}, Width: {g}, Height: {g}); Background: "TlGlow.png"; }}')
    parts.append(f'CircularProgressBar #TlMedArc {{ Anchor: (Left: {TL_CX - mh}, Top: {TL_CY - mh}, Width: {m}, Height: {m}); Value: 0.0; Background: #343a52; Color: #e3ad45; MaskTexturePath: "TlMedalMask.png"; }}')
    parts.append(f'''Group {{
  Anchor: (Left: {TL_CX - mh}, Top: {TL_CY - mh}, Width: {m}, Height: {m});
  Background: "TlMedal.png";
  {lbl(None, 20, "#e3ad45", f"{TL_TITLE}, RenderUppercase: true, LetterSpacing: 2, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 12", f"Left: 14, Top: 40, Width: {m - 28}, Height: 28", "TlClassName")}
  {lbl(None, 13, "#c9ccd8", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", f"Left: 20, Top: 68, Width: {m - 40}, Height: 18", "TlClassSub")}
  {lbl(None, 16, "#eadfc4", "HorizontalAlignment: Center, VerticalAlignment: Center", f"Left: 20, Top: 88, Width: {m - 40}, Height: 22", "TlClassPts")}
}}''')
    for t in range(TL_TIERS):                                    # etiquettes des anneaux (largeur posee par TalentsView)
        x, y = tl_tag_pos(t)
        parts.append(f'''Group #TlTag{t} {{
  Anchor: (Left: {x}, Top: {y - 13}, Width: 120, Height: 20);
  Background: (TexturePath: "TlTag.png", Border: 9);
  {lbl(None, 11, "#5c6280", "VerticalAlignment: Center", "Left: 9, Top: 0, Right: 9, Bottom: 0", f"TlTagTxt{t}")}
  Group #TlTagChk{t} {{ Anchor: (Right: 8, Top: 5, Width: 10, Height: 10); Background: "TlCheck.png"; Visible: false; }}
}}''')
    for b in range(TL_BRANCHES):                                 # etiquettes des branches
        x, y = TL_CARDS[b]
        segs = "\n".join(f'  Group #TlSeg{b}{t} {{ Anchor: (Left: {14 + t * 22}, Top: 57, Width: 18, Height: 5); Background: {TL_SHUT}; }}'
                         for t in range(TL_TIERS))
        parts.append(f'''Group #TlBr{b} {{
  Anchor: (Left: {x}, Top: {y}, Width: {TL_CARD_W}, Height: {TL_CARD_H});
  Background: (TexturePath: "TlCard.png", Border: 10);
  {lbl(None, 22, "#e3ad45", f"{TL_TITLE}, RenderUppercase: true, LetterSpacing: 2, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 13", f"Left: 14, Top: 7, Width: {TL_CARD_W - 28}, Height: 28", f"TlBranch{b}")}
  {lbl(None, 12, "#c9ccd8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", f"Left: 14, Top: 36, Width: {TL_CARD_W - 28}, Height: 16", f"TlBranchPts{b}")}
{segs}
}}''')
    return "\n".join(parts)


def _tl_tooltip():
    """Info-bulle d'un talent (300 u + ombre) : nom, branche et palier, rang et pips, effet actuel / rang suivant, statut.
    HitTestVisible: false : elle ne prend jamais la souris (sinon le survol du talent clignote)."""
    pips = "\n".join(f'    Group #TlPip{p} {{ Anchor: (Left: {p * 20}, Top: 6, Width: 16, Height: 6); Background: #343a52; Visible: false; }}'
                     for p in range(5))
    w = HOVER_TALENT_W + 2 * TL_TIP_PAD
    return f'''Group #TlHover {{
  Anchor: (Left: 0, Top: 0, Width: {w}, Height: 240);
  Visible: false;
  HitTestVisible: false;
  Background: (TexturePath: "TlTipShadow.png", Border: 24);
  LayoutMode: Top;
  Padding: (Horizontal: {TL_TIP_PAD}, Vertical: {TL_TIP_PAD});
  Group {{
    FlexWeight: 1;
    Background: (TexturePath: "TlTip.png", Border: 12);
    LayoutMode: Top;
    Padding: (Horizontal: 14, Top: 10, Bottom: 10);
    {lbl(None, 18, "#e3ad45", f"{TL_TITLE}, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11", "Height: 24", "TlInfoName")}
    {lbl(None, 12, "#9aa0b8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Height: 16", "TlInfoKind")}
    Group {{
      Anchor: (Top: 8, Height: 18);
      {lbl(None, 13, "#eadfc4", "VerticalAlignment: Center", "Left: 0, Top: 0, Width: 150, Height: 18", "TlInfoRank")}
      Group {{
        Anchor: (Left: 168, Top: 0, Width: 100, Height: 18);
{pips}
      }}
    }}
    Label #TlInfoCur {{ Anchor: (Top: 8); Style: (FontSize: 13, RenderBold: true, TextColor: #eadfc4, Wrap: true); }}
    Label #TlInfoNext {{ Anchor: (Top: 2); Style: (FontSize: 13, RenderBold: true, TextColor: #7fe0a6, Wrap: true); }}
    Group {{ Anchor: (Top: 10, Height: 1); Background: #e3ad45(0.25); }}
    Label #TlInfoState {{ Anchor: (Top: 8); Style: (FontSize: 13, RenderBold: true, TextColor: #7fe0a6, Wrap: true); }}
  }}
}}'''


def _tl_button(id_, text, w, tex, color, hover_color, left):
    ls = lambda c: (f'LabelStyle: (FontSize: 14, TextColor: {c}, HorizontalAlignment: Center, VerticalAlignment: Center, '
                    f'RenderBold: true, RenderUppercase: true, LetterSpacing: 1)')
    return (f'TextButton #{id_} {{ Anchor: (Left: {left}, Top: 0, Width: {w}, Height: 46); Text: "{esc(text)}"; '
            f'Style: (Default: (Background: (TexturePath: "{tex}.png", Border: 8), {ls(color)}), '
            f'Hovered: (Background: (TexturePath: "{tex}Hover.png", Border: 8), {ls(hover_color)}), Sounds: $C.@ButtonSounds); }}')


def _tl_header():
    """Haut gauche : titre, sous-titre, carte de progression (depenses / a placer, barre 0-60 avec les seuils, phrase)."""
    ticks = []
    for t in range(TL_TIERS):
        x = 16 + round(TL_TIER_REQ[t] / TL_TIER_REQ[-1] * TL_BAR_W)
        ticks.append(f'Group #TlTick{t} {{ Anchor: (Left: {x - 1}, Top: 61, Width: 2, Height: 16); Background: #5c6280; }}')
        ticks.append(lbl(ROMAN[t], 10, "#5c6280", "HorizontalAlignment: Center, VerticalAlignment: Center", f"Left: {x - 15}, Top: 79, Width: 30, Height: 14", f"TlTickLbl{t}"))
    cw = TL_HEAD_W
    return f'''Group #TlHead {{
  Anchor: (Left: {TL_HEAD_X}, Top: {TL_HEAD_Y}, Width: {cw}, Height: 228);
  {lbl(None, 34, "#e3ad45", f"{TL_TITLE}, RenderUppercase: true, LetterSpacing: 3, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 20", f"Left: 0, Top: 0, Width: {cw}, Height: 42", "TlTitle")}
  {lbl(None, 14, "#c9ccd8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10", f"Left: 0, Top: 44, Width: {cw}, Height: 20", "TlSub")}
  Group #TlHeadCard {{
    Anchor: (Left: 0, Top: 76, Width: {cw}, Height: 150);
    Background: (TexturePath: "TlCard.png", Border: 10);
    {lbl(None, 36, "#f5d27e", f"{TL_TITLE}, HorizontalAlignment: End, VerticalAlignment: Center", "Left: 10, Top: 8, Width: 66, Height: 46", "TlSpent")}
    {lbl(None, 15, "#c9ccd8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10", "Left: 84, Top: 22, Width: 220, Height: 24", "TlSpentOf")}
    Group #TlAvailBox {{
      Anchor: (Left: {cw - 16 - 118}, Top: 19, Width: 118, Height: 26);
      Background: (TexturePath: "TlPillAvail.png", Border: 12);
      {lbl(None, 13, "#7fe0a6", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "Left: 6, Top: 0, Width: 106, Height: 26", "TlAvail")}
    }}
    Group {{
      Anchor: (Left: 16, Top: 64, Width: {TL_BAR_W}, Height: 10);
      Background: #1b1f31;
      ProgressBar #TlBarHatch {{ Anchor: (Left: 0, Top: 0, Width: {TL_BAR_W}, Height: 10); BarTexturePath: "TlHatch.png"; Value: 0.0; }}
      ProgressBar #TlBarGold {{ Anchor: (Left: 0, Top: 0, Width: {TL_BAR_W}, Height: 10); BarTexturePath: "TlBarGold.png"; Value: 0.0; }}
    }}
{indent(chr(10).join(ticks), 4)}
    Label #TlHint {{ Anchor: (Left: 16, Top: 100, Width: {TL_BAR_W}, Height: 40); Style: (FontSize: 13, RenderBold: true, TextColor: #c9ccd8, Wrap: true, VerticalAlignment: Center); }}
  }}
}}'''


def _tl_legend():
    """Bas gauche : legende des etats, avec les memes pastilles que les talents."""
    def row(top, swatch, text):
        return f'''Group {{
  Anchor: (Left: 14, Top: {top}, Width: 270, Height: 22);
{indent(swatch, 2)}
  {lbl(text, 13, "#c9ccd8", "VerticalAlignment: Center", "Left: 32, Top: 0, Width: 236, Height: 22")}
}}'''
    sw = lambda tex: f'Group {{ Anchor: (Left: 0, Top: 1, Width: 20, Height: 20); Background: "{tex}"; }}'
    lrn = (sw("TlNLrn.png") + "\n" + 'CircularProgressBar { Anchor: (Left: 0, Top: 1, Width: 20, Height: 20); Value: 0.4; '
           'Background: #343a52; Color: #e3ad45; MaskTexturePath: "TlArcMask.png"; }')
    rows = [row(34, sw("TlNMax.png"), "Rang maximal"), row(60, lrn, "En cours"), row(86, sw("TlNAvl.png"), "Disponible"),
            row(112, sw("TlNLck.png"), "Palier fermé"),
            row(138, 'Group { Anchor: (Left: 5, Top: 7, Width: 10, Height: 10); Background: "TlDot.png"; }', "Rang supplémentaire possible")]
    return f'''Group #TlLegend {{
  Anchor: (Left: {TL_HEAD_X}, Bottom: 52, Width: 300, Height: 172);
  Background: (TexturePath: "TlCard.png", Border: 10);
  {lbl("Légende", 11, "#9aa0b8", "RenderUppercase: true, LetterSpacing: 2, VerticalAlignment: Center", "Left: 14, Top: 8, Width: 200, Height: 20")}
{indent(chr(10).join(rows), 2)}
}}'''


def tree_modal():
    """Fenetre plein ecran de l'arbre (v5) : fond #090b15, scene 1920 x 1080 centree, en-tete / boutons / legende aux bords."""
    stage = f'''Group #TlGrid {{
  Anchor: (Left: 0, Top: 0, Width: {TL_SW}, Height: {TL_SH});
{indent(tree_grid(), 2)}
}}
{lbl(None, 15, "#9aa0b8", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", f"Left: {TL_CX - 300}, Top: {TL_CY + 100}, Width: 600, Height: 60", "TlNone")}
{_tl_tooltip()}'''
    return f'''                    // >>> ArbreTalents (scripts/system/gen_pages_ui.py : modifier le script, pas ce bloc)
                    // @textes-grossis
  // (marque posee par le generateur : tailles exactes de la maquette 1a, ui_textes.py ne grossit pas ce bloc)
  // Arbre de talents plein ecran (v5, 2026-12-08, maquette 1a) : ouvert par #TlOpen (onglet Classes), ferme par #TlClose ;
  // au-dessus de tout le menu. Classe au centre, 4 branches : 0 haut, 1 droite, 2 bas, 3 gauche.
  Group #TlModal {{
    Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0);
    Visible: false;
    Group {{ Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0); Background: #090b15; }}
    Group {{
      Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0);
      LayoutMode: Middle;
      Group {{
        Anchor: (Height: {TL_SH});
        LayoutMode: Center;
        Group #TlStage {{
          Anchor: (Width: {TL_SW}, Height: {TL_SH});
{indent(stage, 10)}
        }}
      }}
    }}
{indent(_tl_header(), 4)}
    Group {{
      Anchor: (Right: 64, Top: 52, Width: 352, Height: 46);
      {_tl_button("TlReset", "Réinitialiser", 190, "TlBtnReset", "#e58a7a", "#ffb0a2", 0)}
      {_tl_button("TlClose", "Fermer", 150, "TlBtnClose", "#1a1307", "#000000", 202)}
    }}
{indent(_tl_legend(), 4)}
  }}
                    // <<< ArbreTalents
'''


# 2026-12-03 (« ameliore l'affichage des competences passives dans l'onglet classes ») : en-tete fixe de la vue P —
# compteurs (passifs, appris / limite, maitrises), filtres par theme en puces (fond or quand actif), nombre de
# fiches ; seules les fiches (gen_competences_ui.py) defilent dessous.
# 2026-12-03 : plus de metiers dans les passifs (« ils sont deja dans l'apercu ») : 9 filtres, 3 compteurs
SK_FILTERS = ["Tout", "Attaque", "Magie", "Défense", "Vie", "Endurance", "Agilité", "Chance", "Divin"]   # = CompetencesTab.FILTERS


def passive_header():
    inner = RUNES_W - 24
    tw = (inner - 2 * 6) // 3
    fw = (inner - 8 * 4) // len(SK_FILTERS)                 # 9 filtres sur une ligne (colonne elargie le 2026-12-07)

    def count(id_, label, color, first=False):
        gap = "" if first else ", Left: 6"
        return f'''Group {{
  Anchor: (Width: {tw}, Height: 54{gap});
  Background: (TexturePath: "ApTile.png", Border: 8);
  LayoutMode: Top;
  Padding: (Top: 6);
  {lbl("0", 17, color, "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10", "Height: 24", id_)}
  {lbl(label, 9, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 16")}
}}'''

    def chip(k):
        gap = ", Left: 4" if k else ""
        return f'''Button #SkillFilter{k} {{
  Anchor: (Width: {fw}, Height: 28{gap});
  Style: (Default: (Background: (TexturePath: "NavButton.png", Border: 8)), Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
  Group #SkillFilter{k}On {{ Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0); Background: (TexturePath: "NavTabActive.png", Border: 8); Visible: false; }}
  {lbl(SK_FILTERS[k], 9, "#e9eef7", "RenderUppercase: true, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Left: 0, Top: 0, Right: 0, Bottom: 0", f"SkillFilter{k}Lbl")}
}}'''

    row = lambda ks, top: f'''Group {{
  Anchor: (Top: {top}, Height: 28);
  LayoutMode: Center;
{indent(chr(10).join(chip(k) for k in ks), 2)}
}}'''
    return f'''Group #SkillPager {{
  Anchor: (Height: 128);
  LayoutMode: Top;
  Group {{
    Anchor: (Height: 54);
    LayoutMode: Left;
{indent(count("SkPsvActive", "Passifs", "#eef2f8", True), 4)}
{indent(count("SkPsvLearned", "Appris", "#f2c45e"), 4)}
{indent(count("SkPsvMastered", "Maîtrisés", "#ffd66b"), 4)}
  }}
  Group #SkillFilters {{
    LayoutMode: Top;
{indent(row(range(0, len(SK_FILTERS)), 8), 4)}
  }}
  {lbl("", 11, "#9aa4b8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "Top: 4, Height: 22", "SkillPage")}
  Group {{ Anchor: (Height: 1, Top: 4); Background: #e8b34f(0.35); }}
}}'''


def competences_top():
    """Haut de l'onglet, jusqu'au bloc des passifs (scripts/system/gen_competences_ui.py), qui reste tel quel."""
    legacy = f'''// identifiants de l'ancienne mise en page, encore ecrits par CompetencesTab, RunesTab et SystemScreen (caches)
Group {{
  Anchor: (Height: 1);
  Visible: false;
  {lbl(None, 1, "#000000", "", "", "SkillCount")}
  {tbtn("SkillTabPassive", "Passives", 10, 1)}
  Group #SkillTabPassiveOn {{ Anchor: (Width: 1, Height: 1); }}
  {tbtn("SkillTabActive", "Runes", 10, 1)}
  Group #SkillTabActiveOn {{ Anchor: (Width: 1, Height: 1); }}
}}'''
    return f'''                    // >>> Competences (scripts/system/gen_pages_ui.py ; le bloc des passifs reste a gen_competences_ui.py)
                    Group #TabCompetences {{
            LayoutMode: Top;
            Visible: false;
{indent(legacy, 12)}
            // 2026-12-07 : en haut « Votre build » elargi et la petite carte Talents (meme hauteur) ; dessous, sur toute la
            // largeur, les emplacements et la liste des competences. #SkStage (placement absolu) porte la fiche flottante
            // d'une competence (#SkHover), posee sur la colonne opposee a la souris (ClassesView.hoverSkill).
            Group {{
              Anchor: (Height: {BUILD_H});
              LayoutMode: Left;
              Group {{
                Anchor: (Width: {BUILD_W});
                LayoutMode: Top;
{indent(build_card(), 16)}
              }}
              Group {{ Anchor: (Width: {GAP}); }}
{indent(talents_card(), 14)}
            }}
            Group {{ Anchor: (Height: 12); }}
            Group #SkStage {{
              Anchor: (Height: {BODY_H});
            Group {{
              Anchor: (Left: 0, Top: 0, Width: {CW}, Height: {BODY_H});
              LayoutMode: Left;
{indent(left_column(), 14)}
              Group {{ Anchor: (Width: {GAP}); }}
              // la colonne de droite montre la liste des competences (A / E / R / T) ou les fiches de passifs (P)
              Group {{
                Anchor: (Width: {RUNES_W});
                LayoutMode: Top;
                Group #RuneManager {{
                  LayoutMode: Left;
                  Anchor: (Height: {BODY_H});
{indent(runes_card(), 18)}
                }}
                // --- P : passifs (fiches de gen_competences_ui.py), defilent seuls ---
                Group #SkPassiveView {{
                  LayoutMode: Top;
                  Visible: false;
                  Anchor: (Height: {BODY_H});
                  Background: (TexturePath: "ApCard.png", Border: 12);
                  Padding: (Horizontal: 12, Vertical: 10);
{indent(passive_header(), 18)}
                  Group {{
                    FlexWeight: 1;
                    LayoutMode: TopScrolling;
                    ScrollbarStyle: $C.@DefaultScrollbarStyle;
                    Padding: (Right: 8);
                    // <<< Competences
'''


def comp_bottom():
    """Fin de l'onglet : ferme les fiches de passifs, la colonne de droite et la rangee du bas, puis la fiche flottante d'une
    competence (#SkHover, dessinee par-dessus) et #SkStage."""
    sheet = _sheets()
    return f'''                    // >>> Competences-bas (scripts/system/gen_pages_ui.py)
                  }}
                }}
              }}
            }}
{indent(_hover_box("SkHover", HOVER_SKILL_W, sheet), 14)}
            }}
                    // <<< Competences-bas
'''


def replace_competences(s):
    deb = s.index("// @competences-debut")
    deb_line = s.rindex("\n", 0, deb) + 1
    mark = "// >>> Competences (scripts/system/gen_pages_ui.py"
    if mark in s:
        a = s.rindex("\n", 0, s.index(mark)) + 1
    else:
        g = s.index("Group #TabCompetences {")
        a = s.rindex("\n", 0, g) + 1
    s = s[:a] + competences_top() + s[deb_line:]
    fin = s.index("// @competences-fin")
    fin_end = s.index("\n", fin) + 1
    if "// >>> Competences-bas" in s:
        b0 = s.rindex("\n", 0, s.index("// >>> Competences-bas")) + 1
        b1 = s.index("// <<< Competences-bas\n") + len("// <<< Competences-bas\n")
        s = s[:b0] + comp_bottom() + s[b1:]
    else:
        s = s[:fin_end] + comp_bottom() + s[fin_end:]
    return s



# =================================================================== TITRES (refonte du 2026-12-20, docs/plan-titres.md)
# Design v2 (2026-12-20, « c'est mal agence ») : PAS de categories, et le joueur ne voit QUE ses titres obtenus (il ne doit
# pas savoir ce qu'il peut debloquer : ni titres verrouilles, ni totaux, ni condition du rang suivant).
#  - en haut : titre equipe (seul a donner ses effets) + nombre de titres obtenus par rarete ;
#  - a gauche : liste des titres obtenus, une ligne par titre, qui defile, avec recherche ;
#  - a droite : fiche du titre choisi (comment il a ete obtenu, effets en pastilles, particularites, rangs obtenus,
#    bouton Equiper). Rempli par gui/tabs/TitresTab.java.
import json as _json
_TT_JSON = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "eldanior", "titres.json")
TT_ROWS = 160                                             # = TitresTab.MAX_ROWS (au moins le nombre de titres du catalogue)
TT_RANKS = 7                                              # = TitresTab.MAX_RANKS (rangs max d'un titre)
TT_FX = 10                                                # = TitresTab.MAX_FX (pastilles d'effets, 2 par ligne)
if os.path.exists(_TT_JSON):
    _tt = _json.load(open(_TT_JSON, encoding="utf-8"))["titres"]
    assert len(_tt) <= TT_ROWS, "plus de titres que de lignes : monter TT_ROWS"
    assert max(len(t["ranks"]) for t in _tt) <= TT_RANKS, "plus de rangs que de lignes : monter TT_RANKS"
TT_RARITIES = [("Commun", "#c9d2dd"), ("Rare", "#4fa3ff"), ("Épique", "#c58cff"), ("Unique", "#ff6b6b"),
               ("Légendaire", "#f2c45e"), ("Divin", "#5fe6ff")]
TT_TOP = 124
TT_COLL = 330
TT_LIST = 520
TT_DET = W - TT_LIST - 12
TT_ROW_H = 58
GOLD_LINE = "#e8b34f(0.85)"


def tt_row(i):
    """Ligne de la liste : barre de rarete, nom, rang + comment il a ete obtenu, rarete et etat a droite (ancres Right :
    rien ne deborde quelle que soit la barre de defilement)."""
    return f'''Button #TtRow{i} {{
  Anchor: (Height: {TT_ROW_H}, Bottom: 6);
  Visible: false;
  Style: (Default: (Background: (TexturePath: "ApTile.png", Border: 8)), Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
  Group #TtSel{i} {{
    Anchor: (Left: 0, Top: 0, Right: 0, Bottom: 0);
    Background: #e8b34f(0.10);
    Visible: false;
    Group {{ Anchor: (Left: 0, Top: 0, Right: 0, Height: 1); Background: {GOLD_LINE}; }}
    Group {{ Anchor: (Left: 0, Bottom: 0, Right: 0, Height: 1); Background: {GOLD_LINE}; }}
    Group {{ Anchor: (Right: 0, Top: 0, Width: 1, Bottom: 0); Background: {GOLD_LINE}; }}
  }}
  Group #TtBar{i} {{ Anchor: (Left: 0, Top: 0, Width: 4, Bottom: 0); Background: #c9d2dd; }}
  {lbl(None, 14, "#eef2f8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "Left: 18, Top: 8, Right: 128, Height: 20", f"TtName{i}")}
  {lbl(None, 10, "#9aa4b8", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Left: 18, Top: 31, Right: 128, Height: 16", f"TtSub{i}")}
  {lbl(None, 9, "#c9d2dd", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Right: 14, Top: 8, Width: 110, Height: 20", f"TtRar{i}")}
  {lbl(None, 9, "#f2c45e", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Right: 14, Top: 31, Width: 110, Height: 16", f"TtState{i}")}
}}'''


def tt_sec(title, id_=None):
    """Intertitre de la fiche : texte or, losange, filet."""
    i = f" #{id_}" if id_ else ""
    return f'''Group{i} {{
  Anchor: (Top: 10, Height: 20);
  LayoutMode: Left;
  {lbl(title, 10, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", f"Width: {len(title) * 9 + 10}")}
  Group {{ Anchor: (Width: 8, Height: 8, Top: 6); Background: "CardOrn.png"; }}
  Group {{ Anchor: (Left: 8, Height: 1, Top: 10); FlexWeight: 1; Background: #e8b34f(0.16); }}
}}'''


def tt_emblem(size, bar_id):
    """Embleme : case, losange d'or, liseret de la couleur de la rarete en bas (couleur posee par le Java)."""
    d = size * 5 // 10
    return f'''Group {{
  Anchor: (Width: {size}, Height: {size});
  Background: "ApSlot.png";
  Group {{ Anchor: (Left: {(size - d) // 2}, Top: {(size - d) // 2}, Width: {d}, Height: {d}); Background: "PgDiamond.png"; }}
  Group #{bar_id} {{ Anchor: (Left: 6, Right: 6, Bottom: 4, Height: 3); Background: #c9d2dd; }}
}}'''


def titres():
    # ---------------------------------------------------------------- en haut : titre equipe
    eq_w = W - TT_COLL - 12
    current = f'''Group {{
  LayoutMode: Left;
  FlexWeight: 1;
  Group {{ Anchor: (Width: 60); LayoutMode: CenterMiddle;
{indent(tt_emblem(58, "TtCurBar"), 4)}
  }}
  Group {{
    FlexWeight: 1;
    LayoutMode: Top;
    Padding: (Left: 14, Top: 2);
    {lbl(None, 18, "#f2c45e", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11", "Height: 24", "TitreActuelName")}
    {lbl(None, 9, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Height: 15", "TtCurMeta")}
    {lbl(None, 11, "#8fe0a0", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Top: 4, Height: 18", "TitreActuelBonus")}
  }}
  Group {{
    Anchor: (Width: 176);
    LayoutMode: Top;
    Padding: (Top: 2);
    Label #TtCurState {{ Anchor: (Height: 30); Style: (FontSize: 9, RenderBold: true, TextColor: #9aa4b8, HorizontalAlignment: End, VerticalAlignment: Center, Wrap: true); }}
    Group {{ Anchor: (Top: 4, Height: 26); LayoutMode: Right;
      {tbtn("TtClear", "Retirer le titre", 160, 26, "plain", "", None, 10)}
    }}
  }}
}}'''
    pw = (TT_COLL - 28 - 5 * 4) // 6
    pills = []
    for k, (name, color) in enumerate(TT_RARITIES):
        pills.append(f'''Group {{
  Anchor: (Width: {pw}, Height: 40{", Left: 4" if k else ""});
  Background: (TexturePath: "ApTile.png", Border: 8);
  LayoutMode: Top;
  Group {{ Anchor: (Height: 2); Background: {color}; }}
  {lbl("0", 15, "#eef2f8", "HorizontalAlignment: Center, VerticalAlignment: Center", "Top: 2, Height: 20", f"TtR{k}")}
  {lbl(name, 6, color, "RenderUppercase: true, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 5", "Height: 12")}
}}''')
    coll = f'''{lbl(None, 11, "#efe6cf", "HorizontalAlignment: Center, VerticalAlignment: Center", "Height: 18", "TtTotal")}
Group {{ Anchor: (Top: 6, Height: 40); LayoutMode: Left;
{indent(chr(10).join(pills), 2)}
}}'''
    top = f'''Group {{
  Anchor: (Height: {TT_TOP});
  LayoutMode: Left;
{indent(card("Titre équipé", current, f"Width: {eq_w}, Height: {TT_TOP}", pad="Horizontal: 16, Top: 12, Bottom: 10"), 2)}
  Group {{ Anchor: (Width: 12); }}
{indent(card("Vos titres", coll, f"Width: {TT_COLL}, Height: {TT_TOP}", pad="Horizontal: 14, Top: 10, Bottom: 8"), 2)}
}}'''
    body_h = 860 - TT_TOP - 12

    # ---------------------------------------------------------------- liste
    rows = "\n".join(tt_row(i) for i in range(TT_ROWS))
    lst = f'''Group {{
  Anchor: (Height: 32);
  LayoutMode: Left;
  $C.@TextField #TtSearch {{
    FlexWeight: 1;
    Anchor: (Height: 32);
    PlaceholderText: "Rechercher parmi vos titres...";
  }}
  {lbl(None, 10, "#9aa4b8", "HorizontalAlignment: End, VerticalAlignment: Center", "Width: 110, Height: 32", "TtCount")}
}}
Group {{ Anchor: (Height: 10); }}
{lbl(None, 12, "#8a94a8", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", "Top: 40, Height: 60", "TtEmpty")[:-2]} Visible: false; }}
Group {{
  FlexWeight: 1;
  LayoutMode: TopScrolling;
  ScrollbarStyle: $C.@DefaultScrollbarStyle;
  Padding: (Right: 10);
{indent(rows, 2)}
}}'''

    # ---------------------------------------------------------------- fiche
    fx_w = (TT_DET - 32 - 6) // 2
    fx_rows = []
    for r in range((TT_FX + 1) // 2):
        cells = []
        for c in range(2):
            k = r * 2 + c
            cells.append(f'''Group #TtFx{k} {{
  Anchor: (Width: {fx_w}, Height: 28{", Left: 6" if c else ""});
  Background: (TexturePath: "ApTile.png", Border: 8);
  {lbl(None, 11, "#8fe0a0", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Left: 10, Right: 8, Top: 0, Bottom: 0", f"TtFxT{k}")}
}}''')
        fx_rows.append(f'''Group #TtFxL{r} {{ Anchor: (Top: 6, Height: 28); LayoutMode: Left;
{indent(chr(10).join(cells), 2)}
}}''')
    ranks = "\n".join(f'''Group #TtRk{j} {{
  Anchor: (Top: 4, Height: 24);
  Background: (TexturePath: "ApTile.png", Border: 8);
  Group #TtRkBar{j} {{ Anchor: (Left: 0, Top: 0, Width: 3, Bottom: 0); Background: #c9d2dd; }}
  {lbl(None, 11, "#e9eef7", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Left: 12, Top: 0, Right: 110, Bottom: 0", f"TtRkN{j}")}
  {lbl(None, 8, "#c9d2dd", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 6", "Right: 10, Top: 0, Width: 100, Bottom: 0", f"TtRkR{j}")}
}}''' for j in range(TT_RANKS))
    det = f'''Group #TtDBody {{
  FlexWeight: 1;
  LayoutMode: Top;
  Group {{
    Anchor: (Height: 62);
    LayoutMode: Left;
{indent(tt_emblem(60, "TtDGem"), 4)}
    Group {{
      FlexWeight: 1;
      LayoutMode: Top;
      Padding: (Left: 12, Top: 6);
      {lbl(None, 17, "#f2c45e", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10", "Height: 26", "TtDName")}
      {lbl(None, 9, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 7", "Height: 16", "TtDMeta")}
    }}
  }}
  Label #TtDLore {{ Anchor: (Top: 8, Height: 34); Style: (FontSize: 10, TextColor: #aeb7c6, Wrap: true); }}
{indent(tt_sec("Obtenu"), 2)}
  Label #TtDCond {{ Anchor: (Top: 4, Height: 34); Style: (FontSize: 11, TextColor: #e9eef7, Wrap: true); }}
{indent(tt_sec("Effets une fois équipé"), 2)}
{indent(chr(10).join(fx_rows), 2)}
  {lbl(None, 11, "#8a94a8", "VerticalAlignment: Center", "Top: 6, Height: 20", "TtDNoFx")[:-2]} Visible: false; }}
{indent(tt_sec("Particularités", "TtDFlagsSec"), 2)}
  Label #TtDFlags {{ Anchor: (Top: 4, Height: 48); Style: (FontSize: 10, TextColor: #c4ccd8, Wrap: true); }}
{indent(tt_sec("Rangs obtenus", "TtDRanksSec"), 2)}
{indent(ranks, 2)}
  Group {{ FlexWeight: 1; }}
  {lbl(None, 10, "#ff8a65", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", "Height: 28", "TtMsg")}
  Group {{
    Anchor: (Height: 36);
    LayoutMode: Left;
    {tbtn("TtEquip", "Équiper ce titre", TT_DET - 32, 36, "gold", "", None, 12)}
    {lbl("Titre équipé", 11, "#f2c45e", "RenderUppercase: true, LetterSpacing: 2, HorizontalAlignment: Center, VerticalAlignment: Center", f"Width: {TT_DET - 32}, Height: 36", "TtEquipped")[:-2]} Visible: false; }}
  }}
}}
{lbl("Choisissez un titre dans la liste.", 12, "#8a94a8", "HorizontalAlignment: Center, VerticalAlignment: Center, Wrap: true", "Top: 80, Height: 40", "TtDNone")[:-2]} Visible: false; }}'''
    body = f'''Group {{
  Anchor: (Height: {body_h});
  LayoutMode: Left;
{indent(card("Titres obtenus", lst, f"Width: {TT_LIST}, Height: {body_h}", pad="Horizontal: 14, Top: 12, Bottom: 10"), 2)}
  Group {{ Anchor: (Width: 12); }}
{indent(card("Fiche du titre", det, f"Width: {TT_DET}, Height: {body_h}", id_="TtDetail", pad="Horizontal: 16, Top: 12, Bottom: 14"), 2)}
}}'''
    return f'''                    // >>> Titres (scripts/system/gen_pages_ui.py : modifier le script, pas ce bloc)
                    Group #TabTitres {{
  LayoutMode: Top;
  Visible: false;
{indent(top, 2)}
  Group {{ Anchor: (Height: 12); }}
{indent(body, 2)}
                    }}
                    // <<< Titres
'''


# =================================================================== ecriture
def brace_end(s, start):
    i, depth, n = s.index("{", start), 0, len(s)
    while i < n:
        c = s[i]
        if c == '"':
            i += 1
            while s[i] != '"':
                i += 2 if s[i] == "\\" else 1
        elif c == "/" and s[i + 1] == "/":
            i = s.index("\n", i)
            continue
        elif c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0: return i + 1
        i += 1
    raise ValueError("accolade non fermee")


def replace_tab(s, name, tab_id, block):
    mark = f"// >>> {name} (scripts/system/gen_pages_ui.py"
    if mark in s:
        a = s.rindex("\n", 0, s.index(mark)) + 1
        end = f"// <<< {name}\n"
        b = s.index(end, a) + len(end)
    else:
        g = s.index(f"Group #{tab_id} {{")
        a = s.rindex("\n", 0, g) + 1
        b = brace_end(s, g)
        if s[b:b + 1] == "\n": b += 1
    return s[:a] + block + s[b:]


def emblem_banner():
    """Banniere de guilde (fanion facon reference, aux couleurs d'Eldanior) : etoffe bleu nuit a bord d'or, pointe en
    bas, losange d'or au centre."""
    sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
    import png  # noqa: E402
    w, h = 84 * 2, 112 * 2
    cx = w / 2
    gold, gold_d, ink = (232, 179, 79), (122, 84, 30), (6, 8, 12)

    def inside(x, y, m):
        if y < m or x < m or x > w - m: return False
        tip = h - m
        side = h * 0.70
        if y <= side: return True
        return abs(x - cx) <= (cx - m) * (tip - y) / (tip - side)

    img = []
    for y in range(h):
        row = []
        for x in range(w):
            px = [0, 0, 0, 0]
            if inside(x, y, 0):
                px = list(ink) + [255]
                if inside(x, y, 3): px = [gold[0], gold[1], gold[2], 255]
                if inside(x, y, 8):
                    t = y / h
                    px = [int(30 - 12 * t), int(40 - 14 * t), int(64 - 20 * t), 255]
                d = abs(x - cx) + abs(y - h * 0.42)
                if d < 44: px = [int(gold_d[0] + (gold[0] - gold_d[0]) * (1 - d / 44)), int(gold_d[1] + (gold[1] - gold_d[1]) * (1 - d / 44)),
                                 int(gold_d[2] + (gold[2] - gold_d[2]) * (1 - d / 44)), 255]
                if 44 <= d < 49: px = list(ink) + [255]
                if d < 14: px = [255, 226, 150, 255]
            row.append(px)
        img.append(row)
    png.write(os.path.join(os.path.dirname(UI), "GdBanner@2x.png"), w, h, img)


def write_talent_layout():
    """gui/tabs/TalentLayout.java : geometrie de l'arbre pour le Java (placement de l'info-bulle, eclair d'un palier),
    toujours egale au .ui."""
    path = os.path.join(HERE, "..", "..", "src", "main", "java", "com", "eldanior", "system", "gui", "tabs", "TalentLayout.java")
    rows = lambda f: ", ".join("{" + ", ".join(str(f(b, k)) for k in range(len(TL_TOPO))) + "}" for b in range(TL_BRANCHES))
    tags = lambda i: ", ".join(str(tl_tag_pos(t)[i]) for t in range(TL_TIERS))
    java = f"""package com.eldanior.system.gui.tabs;

/** FICHIER GENERE par scripts/system/gen_pages_ui.py (arbre de talents v5, maquette 1a) : ne pas modifier a la main. */
public final class TalentLayout {{

    private TalentLayout() {{}}

    /** Zone de la carte Talents de l'onglet Classes (#SkStage) : la fiche d'une competence #SkHover y est placee en absolu. */
    public static final int SK_STAGE_W = {SK_STAGE_W}, SK_STAGE_H = {SK_STAGE_H};
    /** Largeur de la colonne des emplacements (a gauche de #SkStage) et ecart avant la liste des competences. */
    public static final int SK_LEFT_W = {LEFT_W}, SK_GAP = {GAP};
    /** Scene de l'arbre plein ecran (#TlStage, repere 1920 x 1080 de la maquette) et centre de la croix. */
    public static final int STAGE_W = {TL_SW}, STAGE_H = {TL_SH}, CX = {TL_CX}, CY = {TL_CY};
    /** Diametre d'un talent ; marge de l'ombre autour de l'info-bulle. */
    public static final int NODE = {TL_N}, TIP_PAD = {TL_TIP_PAD};
    /** Largeurs des fenetres flottantes : competence, talent (sans l'ombre). */
    public static final int HOVER_SKILL_W = {HOVER_SKILL_W}, HOVER_TALENT_W = {HOVER_TALENT_W};
    /** Centre du talent k de la branche b (0 haut, 1 droite, 2 bas, 3 gauche) = tl_center du generateur. */
    public static final int[][] X = {{{rows(lambda b, k: tl_center(b, k)[0])}}};
    public static final int[][] Y = {{{rows(lambda b, k: tl_center(b, k)[1])}}};
    /** Demi-axes de l'anneau du palier t (horizontal, vertical). */
    public static final int[] DH = {{{", ".join(str(tl_dh(t)) for t in range(TL_TIERS))}}};
    public static final int[] DV = {{{", ".join(str(tl_dv(t)) for t in range(TL_TIERS))}}};
    /** Le palier t a-t-il une barre transversale (#TlX&lt;b&gt;&lt;t&gt;, 2 talents ou plus) ? */
    public static final boolean[] HAS_CROSS = {{{", ".join("true" if len(tl_tier_nodes(t)) > 1 else "false" for t in range(TL_TIERS))}}};
    /** Point d'ancrage (gauche, milieu) de l'etiquette de l'anneau du palier t. */
    public static final int[] TAG_X = {{{tags(0)}}};
    public static final int[] TAG_Y = {{{tags(1)}}};
}}
"""
    open(path, "w", encoding="utf-8").write(java)


def replace_tree_modal(s):
    """Bloc >>> ArbreTalents : juste apres le cadre (gen_menu_ui.py), avant les fenetres de la Boutique."""
    mark = "// >>> ArbreTalents"
    block = tree_modal()
    if mark in s:
        a = s.rindex("\n", 0, s.index(mark)) + 1
        end = "// <<< ArbreTalents\n"
        b = s.index(end, a) + len(end)
        return s[:a] + block + s[b:]
    c = s.index("// <<< Cadre\n") + len("// <<< Cadre\n")
    return s[:c] + block + s[c:]


def main():
    emblem_banner()
    tree_textures()
    write_talent_layout()
    s = open(UI, encoding="utf-8").read()
    s = replace_tab(s, "Groupe", "TabGroupe", groupe())
    s = replace_tab(s, "Guilde", "TabGuilde", guilde())
    s = replace_tab(s, "Quetes", "TabQuetes", quetes())
    s = replace_tab(s, "Titres", "TabTitres", titres())
    s = replace_competences(s)
    s = replace_tree_modal(s)
    open(UI, "w", encoding="utf-8").write(s)
    import importlib.util as _ilu  # polices grossies (scripts/system/ui_textes.py, 2026-12-01)
    _spec = _ilu.spec_from_file_location("ui_textes", os.path.join(os.path.dirname(os.path.abspath(__file__)), "ui_textes.py"))
    _ut = _ilu.module_from_spec(_spec); _spec.loader.exec_module(_ut); _ut.apply(UI)
    t = re.sub(r'"(\\.|[^"\\])*"', '', s)
    t = re.sub(r'//[^\n]*', '', t)
    assert t.count("{") == t.count("}") and t.count("(") == t.count(")"), "accolades desequilibrees"
    print("Onglets Groupe, Guilde, Quetes, Titres et Classes ecrits")


main()
