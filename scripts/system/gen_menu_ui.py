"""Cadre du menu systeme facon « Overview » (v4, 2026-12-01), d'apres les captures d'un serveur MMO fournies par
l'utilisateur (« voici les screens d'interface pour retravailler notre affichage »).

Ce que la reference montre et que le script reproduit :
 - un EN-TETE DE PAGE au-dessus des panneaux : losange d'or, titre de l'onglet en grand (or, majuscules espacees),
   sous-titre gris, filet fin dessous (#ContentTitle, #ContentSubtitle ; textes envoyes par gui/SystemScreen.markTab) ;
 - des CARTES plates bleu nuit (bord fin acier, bandeau de titre plus sombre, petit losange d'or au milieu du bord haut)
   a la place du cadre dore du jeu ; rouge pour un criminel (memes identifiants #Frame* / #Frame*Red que l'ancien
   @GoldContainer : SystemScreen.frame n'a pas change) ;
 - la CARTE DU PERSONNAGE a gauche : nom + « classe NIV. n » dans le bandeau, statut (rang, noblesse, Eglise) en colonne
   a gauche, liens (famille, guilde, poche) a droite, personnage 3D au centre sur un embleme, « Vers le niveau n+1 » et
   la barre d'XP dessous ; VITAUX (vie, mana, endurance, defense) en lignes alternees ; CARACTERISTIQUES avec l'avis
   « point a repartir » et des boutons + / +5 encadres d'or ; bouton « Afficher les stats de combat » qui remplace vitaux
   et caracteristiques par deux colonnes OFFENSIVES / DEFENSIVES (#SbCombatBox, gui/tabs/ProfilTab.populateCombat) ;
 - le panneau de contenu est un fond translucide (les onglets refaits dessinent leurs propres cartes).

Le script remplace, dans System/SystemPage.ui, tout ce qui va de l'enveloppe sous la barre du haut jusqu'a l'ouverture de
#ContentArea (contenu des onglets inchange) et referme les accolades en consequence. Il ecrit aussi ses textures.
Identifiants gardes : tous ceux que vise le Java (verifier avec scripts/system/check_ui.py --java).

Usage : python3 scripts/system/gen_menu_ui.py [src/main]
"""
import math, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

MAIN = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main")
SYSTEM = os.path.join(MAIN, "resources", "Common", "UI", "Custom", "System")
UI = os.path.join(SYSTEM, "SystemPage.ui")

GOLD_L, GOLD, GOLD_D = (255, 226, 150), (232, 179, 79), (122, 84, 30)
INK = (6, 8, 12)
SIDE_W, CONTENT_W, GAP = 500, 1000, 16
HEADER_H, BODY_H = 84, 900
PAD = 16
IN_W = SIDE_W - 2 * PAD                                     # largeur utile de la carte du personnage


# =================================================================== textures
def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def render(w, h, sample, ss=3):
    img = []
    for y in range(h):
        row = []
        for x in range(w):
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


def save(name, w, h, img):
    png.write(os.path.join(SYSTEM, name + "@2x.png"), w, h, img)
    return w * h


def card(border, fill, alpha, w=64, h=64):
    """Carte (9 tranches, bord 8) : liseré sombre d'1 px, bord d'1 u (2 px), fond uni."""
    def s(px, py):
        e = min(px, py, w - 1 - px, h - 1 - py)
        if e < 1: return INK, min(1.0, alpha + 0.2)
        if e < 3: return border, min(1.0, alpha + 0.15)
        return mix(fill, mix(fill, (0, 0, 0), 0.25), py / h), alpha
    return w, h, render(w, h, s, ss=1)


def card_head(border, w=64, h=88):
    """Bandeau de titre (9 tranches, bord 8) : plus sombre que la carte, filet d'1 u en bas."""
    def s(px, py):
        e = min(px, py, w - 1 - px)
        if e < 1: return INK, 1.0
        if e < 3: return border, 1.0
        if py >= h - 2: return mix(border, (0, 0, 0), 0.15), 1.0
        return mix((21, 26, 39), (15, 19, 29), py / h), 0.98
    return w, h, render(w, h, s, ss=1)


def ornament(u_w=16, u_h=12):
    """Losange d'or creux pointe au centre, pose sur le bord haut d'une carte."""
    w, h = u_w * 2, u_h * 2
    cx, cy = w / 2, h / 2

    def s(px, py):
        d = abs(px - cx) + abs(py - cy) * 1.0
        if d <= 2.2: return GOLD_L, 1.0
        if 6.5 <= d <= 10.5: return mix(GOLD_L, GOLD, (py) / h), 1.0
        if d < 12: return INK, 0.9
        return (0, 0, 0), 0.0
    return w, h, render(w, h, s, ss=4)


def page_diamond(u=24):
    """Losange du titre de page : or plein, losange sombre, coeur d'or."""
    n = u * 2
    c = n / 2

    def s(px, py):
        d = abs(px - c) + abs(py - c)
        if d > c - 1: return (0, 0, 0), 0.0
        if d > c - 4: return INK, 1.0
        if d > c - 11: return mix(GOLD_L, GOLD_D, (px + py) / (2 * n) * 1.2), 1.0
        if d > c - 15: return (24, 20, 12), 1.0
        if d > 5: return (24, 20, 12), 1.0
        return GOLD_L, 1.0
    return n, n, render(n, n, s, ss=4)


def emblem(uw=230, uh=250):
    """Embleme derriere le personnage (equivalent du blason violet de la reference, aux couleurs d'Eldanior) : trois
    losanges emboites et une lueur, or tres pale sur bleu, s'effacant vers le bas. Rendu a 1 px par unite
    (simple lueur de fond, la nettete importe peu : economise l'atlas)."""
    w, h = uw, uh
    cx, cy = w / 2, h * 0.46

    def s(px, py):
        dx, dy = abs(px - cx), py - cy
        d = dx + abs(dy)
        fade = max(0.0, min(1.0, 1.2 - py / h))
        glow = max(0.0, 1 - math.hypot(dx, dy) / 115) ** 1.5 * 0.35
        a, col = glow, (70, 84, 128)
        if d < 100: a, col = max(a, 0.22), (40, 50, 80)
        if 93 < d < 100: a, col = 0.55, mix(GOLD, (90, 80, 70), 0.5)
        if 70 <= d < 76: a, col = 0.42, mix(GOLD, (90, 80, 70), 0.6)
        if d < 44: a, col = max(a, 0.36), (66, 78, 118)
        return col, a * fade
    return w, h, render(w, h, s, ss=2)


def plus_box(w=44, h=44, hover=False):
    """Bouton + (9 tranches, bord 6) : cadre d'or d'1 u, fond sombre (plus clair au survol)."""
    def s(px, py):
        e = min(px, py, w - 1 - px, h - 1 - py)
        if e < 1: return INK, 1.0
        if e < 3: return (GOLD_L if hover else GOLD), 1.0
        return ((70, 58, 30) if hover else (24, 22, 18)), 0.95
    return w, h, render(w, h, s, ss=1)


# =================================================================== documents
def esc(t):
    return t.replace('\\', '\\\\').replace('"', '\\"')


def lbl(text, size, color, extra="", anchor="", id_=None):
    a = f"Anchor: ({anchor}); " if anchor else ""
    t = f'Text: "{esc(text)}"; ' if text is not None else ""
    i = f" #{id_}" if id_ else ""
    return (f'Label{i} {{ {a}{t}Style: (FontSize: {size}, RenderBold: true, TextColor: {color}'
            f'{", " + extra if extra else ""}); }}')


def frame_layers(head=True, translucent=False):
    """Couches du cadre (memes identifiants que l'ancien @GoldContainer, basculees par SystemScreen.frame)."""
    body, body_red = ("PanelBody", "PanelBodyRed") if translucent else ("CardBody", "CardBodyRed")
    top = 44 if head else 0
    hd = (f'''      Group #FrameTitle {{ Anchor: (Left: 0, Right: 0, Top: 0, Height: 44); Background: (TexturePath: "CardHead.png", Border: 8); }}
      Group #FrameTitleRed {{ Anchor: (Left: 0, Right: 0, Top: 0, Height: 44); Background: (TexturePath: "CardHeadRed.png", Border: 8); Visible: false; }}'''
          if head else '''      Group #FrameTitle { Anchor: (Left: 0, Top: 0, Width: 1, Height: 1); }
      Group #FrameTitleRed { Anchor: (Left: 0, Top: 0, Width: 1, Height: 1); Visible: false; }''')
    if translucent:   # 2026-12-03 (« enleve le fond noir transparent autour de la fenetre ») : panneau de contenu sans fond
        bodies = '''      // plus de fond noir translucide autour du contenu des onglets (les cartes ont le leur) ; ids gardes pour SystemScreen.frame
      Group #FrameBody { Anchor: (Left: 0, Top: 0, Width: 1, Height: 1); }
      Group #FrameBodyRed { Anchor: (Left: 0, Top: 0, Width: 1, Height: 1); Visible: false; }'''
    else:
        bodies = f'''      Group #FrameBody {{ Anchor: (Left: 0, Right: 0, Top: {top}, Bottom: 0); Background: (TexturePath: "{body}.png", Border: 8); }}
      Group #FrameBodyRed {{ Anchor: (Left: 0, Right: 0, Top: {top}, Bottom: 0); Background: (TexturePath: "{body_red}.png", Border: 8); Visible: false; }}'''
    return f'''{bodies}
{hd}
      Group #FrameDecoTop {{ Anchor: (Top: -6, Width: 16, Height: 12); Background: "CardOrn.png"; }}
      Group #FrameDecoTopRed {{ Anchor: (Top: -6, Width: 16, Height: 12); Background: "CardOrn.png"; Visible: false; }}
      Group #FrameDecoBottom {{ Anchor: (Left: 0, Bottom: 0, Width: 1, Height: 1); }}
      Group #FrameDecoBottomRed {{ Anchor: (Left: 0, Bottom: 0, Width: 1, Height: 1); Visible: false; }}'''


def section(title, right_id=None, right_w=200):
    """Titre de section facon reference : petites capitales d'or, losange, filet qui s'etend jusqu'au bord."""
    r = (f'\n            {lbl(None, 12, "#f0c868", "HorizontalAlignment: End, VerticalAlignment: Center", f"Width: {right_w}", right_id)}'
         if right_id else "")
    return f'''          Group {{
            Anchor: (Height: 24);
            LayoutMode: Left;
            {lbl(title, 12, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", f"Width: {len(title) * 11 + 12}")}
            Group {{ Anchor: (Width: 8, Height: 8, Top: 8); Background: "CardOrn.png"; }}
            Group {{ Anchor: (Left: 8, Height: 1, Top: 12); FlexWeight: 1; Background: #e8b34f(0.18); }}{r}
          }}'''


def stripe(i):
    return "#ffffff(0.035)" if i % 2 == 0 else "#000000(0)"


def vital_row(i, icon, name, vid, tip):
    return f'''          Group {{
            Anchor: (Height: 26);
            LayoutMode: Left;
            Background: {stripe(i)};
            Padding: (Horizontal: 8);
            TooltipText: "{esc(tip)}";
            TextTooltipStyle: $C.@DefaultTextTooltipStyle;
            Group {{ Anchor: (Width: 18, Height: 18, Top: 4); Background: "{icon}.png"; }}
            {lbl(name, 12, "#c4ccd8", "RenderUppercase: true, VerticalAlignment: Center", "Left: 8, Width: 200")}
            Label #{vid} {{ FlexWeight: 1; Style: (FontSize: 13, RenderBold: true, TextColor: #eef2f8, HorizontalAlignment: End, VerticalAlignment: Center); }}
          }}'''


PLUS = ('Style: (Default: (Background: (TexturePath: "SbPlus.png", Border: 6), LabelStyle: (FontSize: 13, TextColor: #f2c45e, '
        'HorizontalAlignment: Center, VerticalAlignment: Center, RenderBold: true)), Hovered: (Background: (TexturePath: '
        '"SbPlusHover.png", Border: 6), LabelStyle: (FontSize: 13, TextColor: #ffffff, HorizontalAlignment: Center, '
        'VerticalAlignment: Center, RenderBold: true)), Sounds: $C.@ButtonSounds);')


def attr_row(i, key, icon, name, tip):
    return f'''          Group {{
            Anchor: (Height: 26);
            LayoutMode: Left;
            Background: {stripe(i)};
            Padding: (Horizontal: 8);
            TooltipText: "{esc(tip)}";
            TextTooltipStyle: $C.@DefaultTextTooltipStyle;
            Group {{ Anchor: (Width: 18, Height: 18, Top: 4); Background: "{icon}.png"; }}
            {lbl(name, 12, "#c4ccd8", "RenderUppercase: true, VerticalAlignment: Center", "Left: 8, Width: 150")}
            Label #Profil{key} {{ FlexWeight: 1; Style: (FontSize: 13, RenderBold: true, TextColor: #eef2f8, HorizontalAlignment: End, VerticalAlignment: Center); }}
            Group {{ Anchor: (Width: 10); }}
            TextButton #Btn{key}1 {{ Anchor: (Width: 22, Height: 22, Top: 2); Text: "+"; {PLUS} }}
            Group {{ Anchor: (Width: 4); }}
            TextButton #Btn{key}5 {{ Anchor: (Width: 30, Height: 22, Top: 2); Text: "+5"; {PLUS} }}
          }}'''


def ident_slot(label, inner, tip=None, id_=None, sub_id=None, button=False):
    """Case du statut ou des liens : cadre de case (comme les cases d'armure de la reference), nom dessous."""
    t = (f'\n              TooltipText: "{esc(tip)}";\n              TextTooltipStyle: $C.@DefaultTextTooltipStyle;' if tip else "")
    i = f" #{id_}" if id_ else ""
    sub = (f'\n            {lbl(None, 11, "#d1dae6", "HorizontalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Height: 14", sub_id)}'
           if sub_id else "")
    box = (f'''            Group {{
              Anchor: (Height: 56);
              LayoutMode: Center;
              Group {{
                Anchor: (Width: 56, Height: 56);
                Background: "ApSlot.png";
                LayoutMode: CenterMiddle;{t}
{inner}
              }}
            }}''')
    return f'''          Group{i} {{
            Anchor: (Height: {92 if sub_id else 76});
            LayoutMode: Top;
{box}
            {lbl(label, 10, "#8a94a8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center", "Top: 3, Height: 14")}{sub}
          }}'''


def combat_col(title, prefix, rows):
    """Colonne OFFENSIVES / DEFENSIVES facon reference : icone, nom en petites capitales, valeur a droite, lignes alternees."""
    body = "\n".join(f'''              Group {{
                Anchor: (Height: 30);
                LayoutMode: Left;
                Background: {stripe(i)};
                Padding: (Horizontal: 8);
                TooltipText: "{esc(tip)}";
                TextTooltipStyle: $C.@DefaultTextTooltipStyle;
                Group {{ Anchor: (Width: 18, Height: 18, Top: 6); Background: "{icon}.png"; }}
                {lbl(name, 11, "#c4ccd8", "RenderUppercase: true, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8", "Left: 8, Width: 118")}
                Label #{prefix}{i} {{ FlexWeight: 1; Style: (FontSize: 13, RenderBold: true, TextColor: #eef2f8, HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9); }}
              }}''' for i, (icon, name, tip) in enumerate(rows))
    return f'''            Group {{
              FlexWeight: 1;
              LayoutMode: Top;
              Group {{
                Anchor: (Height: 28);
                LayoutMode: Left;
                {lbl(title, 12, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", f"Width: {len(title) * 11 + 10}")}
                Group {{ Anchor: (Width: 8, Height: 8, Top: 10); Background: "CardOrn.png"; }}
                Group {{ Anchor: (Left: 8, Height: 1, Top: 14); FlexWeight: 1; Background: #e8b34f(0.18); }}
              }}
{body}
            }}'''


# stats de combat (bouton « Afficher les stats de combat », 2026-12-01 : comme la reference, une icone par ligne) ;
# valeurs : gui/tabs/ProfilTab.populateCombat (memes indices). Seulement des stats que le mod applique vraiment.
OFFENSE = [("StatIconForce", "Dégâts physiques", "Bonus de dégâts au corps à corps (Force)"),
           ("StatIconChance", "Critique", "Chance de coup critique (Chance)"),
           ("StatIconForce", "Dégâts critiques", "Dégâts en plus d'un coup critique (Critique Dévastateur compris)"),
           ("StatIconAgilite", "Vitesse", "Vitesse de déplacement (Agilité)"),
           ("StatIconAgilite", "Saut", "Hauteur de saut en plus (Agilité)"),
           ("StatIconChance", "Butin", "Chance de butin supplémentaire (Chance)"),
           ("StatIconChance", "Événements rares", "Chance d'événement rare (Chance)"),
           ("StatIconIntelligence", "Bonus d'XP", "Expérience gagnée en plus (Érudit, malédictions comprises)")]
DEFENSE = [("StatIconDefense", "Défense", "Dégâts reçus en moins (Endurance)"),
           ("StatIconAgilite", "Esquive", "Chance d'esquiver un coup (Agilité)"),
           ("StatIconVitalite", "Vie max", "Points de vie maximum"),
           ("StatIconVitalite", "Régén. de vie", "Vie rendue par minute (passifs et statuts compris)"),
           ("StatIconIntelligence", "Mana max", "Mana maximum"),
           ("StatIconIntelligence", "Régén. de mana", "Mana rendu par minute (passifs et statuts compris)"),
           ("StatIconEndurance", "Endurance max", "Endurance maximum"),
           ("StatIconAgilite", "Chutes", "Dégâts de chute en moins (Agilité)"),
           ("StatIconDefense", "Malus réduits", "Malus des statuts en moins (Corps Endurci)"),
           ("StatIconFoi", "Vigilance", "Portée de repérage des menaces, en blocs")]


def sidebar():
    slot = 64
    gh = 4 * slot + 3 * 6 + 4                                   # grille de 4 cases
    gstyle = 'Style: (SlotSize: 64, SlotIconSize: 52, SlotSpacing: 6, SlotBackground: "ApSlot.png");'
    armor_sil = "\n".join(f'            Group #ApArmorSil{i} {{ Anchor: (Left: 14, Top: {18 + 2 + i * (slot + 6) + 12}, Width: 40, Height: 40); Background: "{n}.png"; }}'
                           for i, n in enumerate(["ApSilHead", "ApSilChest", "ApSilHands", "ApSilLegs"]))
    util_sil = "\n".join(f'              Group #ApUtilSil{i} {{ Anchor: (Left: {2 + i * (slot + 6) + 12}, Top: 14, Width: 40, Height: 40); Background: "ApSilUtil.png"; }}'
                          for i in range(4))

    # 2026-12-06 : 3 cases de bijoux (collier, 2 bagues) ; la 4e (talisman) devient la zone du familier (ApercuTab)
    gh3 = 3 * slot + 2 * 6 + 4
    trinket_sil = "\n".join(f'            Group #ApTrinketSil{i} {{ Anchor: (Left: 14, Top: {18 + 2 + i * (slot + 6) + 12}, Width: 40, Height: 40); Background: "{n}.png"; }}'
                             for i, n in enumerate(["ApSilNecklace", "ApSilRingL", "ApSilRingR"]))
    fam_top = 18 + gh3 + 4                                      # titre « Familier », puis sa case (plus de bouton d'appel dessous, 2026-12-07)
    familier = f'''            {lbl("Familier", 11, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center", f"Left: 0, Top: {fam_top}, Width: 70, Height: 16")}
            Button #ApFamSlot {{
              Anchor: (Left: 3, Top: {fam_top + 18}, Width: 64, Height: 64);
              TooltipText: "Aucun familier";
              TextTooltipStyle: $C.@DefaultTextTooltipStyle;
              Style: (Default: (Background: "ApSlot.png"), Hovered: (Background: "CharacterPanelButtonActive.png"), Sounds: $C.@ButtonSounds);
              Group #ApFamSil {{ Anchor: (Left: 12, Top: 12, Width: 40, Height: 40); Background: "ApSilFamilier.png"; }}
              ItemIcon #ApFamIcon {{ Anchor: (Left: 6, Top: 6, Width: 52, Height: 52); Visible: false; }}
            }}'''
    assert fam_top + 18 + 64 <= 340, "zone du familier hors de la colonne"
    vitals = "\n".join(vital_row(i, *r) for i, r in enumerate([
        ("StatIconVitalite", "Vie", "RealHealth", "Points de vie actuels / maximum"),
        ("StatIconIntelligence", "Mana", "RealMana", "Mana actuel / maximum"),
        ("StatIconEndurance", "Endurance", "RealStamina", "Endurance actuelle / maximum"),
        ("StatIconDefense", "Défense", "RealDefense", "Dégâts reçus en moins (Endurance)")]))
    attrs = "\n".join(attr_row(i, *r) for i, r in enumerate([
        ("Str", "StatIconForce", "Force", "Force : dégâts au corps à corps"),
        ("Vit", "StatIconVitalite", "Vitalité", "Vitalité : points de vie"),
        ("Int", "StatIconIntelligence", "Intelligence", "Intelligence : mana et puissance des sorts"),
        ("End", "StatIconEndurance", "Endurance", "Endurance : endurance et défense"),
        ("Agl", "StatIconAgilite", "Agilité", "Agilité : vitesse et esquive"),
        ("Lck", "StatIconChance", "Chance", "Chance : coups critiques et butin")]))
    faith = f'''          Group {{
            Anchor: (Height: 26);
            LayoutMode: Left;
            Padding: (Horizontal: 8);
            Group {{
              FlexWeight: 1;
              LayoutMode: Left;
              TooltipText: "Foi : lien avec l'Église, monte avec le rang religieux";
              TextTooltipStyle: $C.@DefaultTextTooltipStyle;
              Group {{ Anchor: (Width: 18, Height: 18, Top: 4); Background: "StatIconFoi.png"; }}
              {lbl("Foi", 12, "#c4ccd8", "RenderUppercase: true, VerticalAlignment: Center", "Left: 8, Width: 80")}
              Label #ProfilFaith {{ FlexWeight: 1; Style: (FontSize: 13, RenderBold: true, TextColor: #f0d58c, HorizontalAlignment: End, VerticalAlignment: Center); }}
            }}
            Group {{ Anchor: (Width: 24); }}
            Group {{
              FlexWeight: 1;
              LayoutMode: Left;
              TooltipText: "Dignité : prestige de la noblesse, monte avec le rang noble";
              TextTooltipStyle: $C.@DefaultTextTooltipStyle;
              Group {{ Anchor: (Width: 18, Height: 18, Top: 4); Background: "StatIconDignite.png"; }}
              {lbl("Dignité", 12, "#c4ccd8", "RenderUppercase: true, VerticalAlignment: Center", "Left: 8, Width: 80")}
              Label #ProfilDignity {{ FlexWeight: 1; Style: (FontSize: 13, RenderBold: true, TextColor: #f0d58c, HorizontalAlignment: End, VerticalAlignment: Center); }}
            }}
          }}'''
    return f'''    // ===== CARTE DU PERSONNAGE (v4, 2026-12-01, facon « Overview ») =====
    Group #Sidebar {{
      Anchor: (Width: {SIDE_W}, Height: {BODY_H});
{frame_layers()}

      // bandeau : nom, classe et niveau
      Group {{
        Anchor: (Left: 0, Right: 0, Top: 0, Height: 44);
        LayoutMode: Top;
        Padding: (Top: 5);
        Label #SidebarPlayerName {{ Anchor: (Height: 20); Style: (FontSize: 17, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #f1f4fa, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11); }}
        Group {{
          Anchor: (Height: 14);
          LayoutMode: Center;
          Label #IdClass {{ Anchor: (Width: 220); Style: (FontSize: 11, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #b69cff, HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8); }}
          {lbl("Niv.", 11, "#c4ccd8", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center, VerticalAlignment: Center", "Width: 40")}
          Label #IdLevel {{ Anchor: (Width: 220); Style: (FontSize: 11, RenderBold: true, TextColor: #f1f4fa, VerticalAlignment: Center); }}
        }}
      }}

      Group {{
        Anchor: (Left: 0, Right: 0, Top: 44, Bottom: 0);
        LayoutMode: Top;
        Padding: (Horizontal: {PAD}, Top: 12, Bottom: 14);

        // personnage (facon « Overview ») : armure a gauche, raccourcis a droite, personnage 3D au centre sur l'embleme,
        // progression puis utilitaires dessous. Grilles #ApArmorGrid / #ApUtilGrid = gui/tabs/ApercuTab (memes gestes).
        Group {{
          Anchor: (Height: 340);
          LayoutMode: Left;
          Group {{
            Anchor: (Width: 70, Height: 340);
            {lbl("Armure", 11, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center", "Left: 0, Top: 0, Width: 70, Height: 18")}
{armor_sil}
            ItemGrid #ApArmorGrid {{ Anchor: (Left: 1, Top: 18, Width: 68, Height: {gh}); SlotsPerRow: 1; AreItemsDraggable: true; {gstyle} Padding: 2; }}
          }}
          Group {{
            FlexWeight: 1;
            LayoutMode: Top;
            Group {{
              Anchor: (Height: 214);
              Group {{ Anchor: (Left: 64, Top: 0, Width: 200, Height: 214); Background: "SbEmblem.png"; }}
              Group #ProfilPreviewBox {{
                Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0);
                TooltipText: "";
                TextTooltipStyle: $C.@DefaultTextTooltipStyle;
                Group #ProfilPreviewHost {{ Anchor: (Top: 0, Height: 214, Left: 0, Right: 0); }}
              }}
            }}
            Group {{
              Anchor: (Height: 18, Top: 4);
              LayoutMode: Left;
              Padding: (Horizontal: 14);
              Label #SbXpTitle {{ FlexWeight: 1; Text: "Expérience"; Style: (FontSize: 12, RenderBold: true, TextColor: #c4ccd8, VerticalAlignment: Center); }}
              Label #ProfilXPLabel {{ Anchor: (Width: 150); Style: (FontSize: 12, RenderBold: true, TextColor: #9aa4b8, HorizontalAlignment: End, VerticalAlignment: Center); }}
            }}
            Group {{
              Anchor: (Height: 6, Top: 4, Horizontal: 14);
              Background: #05070b(0.9);
              ProgressBar #ProfilXPBar {{ BarTexturePath: "../Status/XPFill.png"; Value: 0.0; }}
            }}
            {lbl("Utilitaires", 11, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center", "Top: 10, Height: 18")}
            Group {{
              Anchor: (Height: 68);
              LayoutMode: Center;
              Group {{
                Anchor: (Width: {gh}, Height: 68);
{util_sil}
                ItemGrid #ApUtilGrid {{ Anchor: (Left: 0, Top: 0, Width: {gh}, Height: 68); SlotsPerRow: 4; AreItemsDraggable: true; {gstyle} Padding: 2; }}
              }}
            }}
          }}
          Group {{
            Anchor: (Width: 70, Height: 340);
            {lbl("Bijoux", 11, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, HorizontalAlignment: Center", "Left: 0, Top: 0, Width: 70, Height: 18")}
{trinket_sil}
            ItemGrid #ApTrinketGrid {{ Anchor: (Left: 1, Top: 18, Width: 68, Height: {gh3}); SlotsPerRow: 1; AreItemsDraggable: true; {gstyle} Padding: 2; }}
{familier}
          }}
        }}

        Group {{ Anchor: (Height: 14); }}

        // ===== vitaux et caracteristiques (masques quand on affiche les stats de combat) =====
        Group #SbAttrBox {{
          LayoutMode: Top;
          Anchor: (Height: 390);
{section("Vitaux")}
{vitals}
          Group {{ Anchor: (Height: 14); }}
{section("Caractéristiques")}
          Group #SbPoints {{
            Anchor: (Height: 34, Bottom: 4);
            Background: "../Hud/HudNoticePlate.png";
            Visible: false;
            Group {{
              Anchor: (Left: 1, Top: 1, Width: 32, Height: 32);
              Background: "../Hud/HudNoticeBadge.png";
              {lbl(None, 15, "#ffe08a", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "Left: 0, Top: 0, Width: 32, Height: 32", "SbPointsCount")}
            }}
            {lbl(None, 14, "#f6e3b4", "VerticalAlignment: Center", f"Left: 44, Top: 0, Width: {IN_W - 50}, Height: 34", "ProfilPoints")}
          }}
{attrs}
{faith}
        }}

        // ===== stats de combat (bouton du bas) =====
        Group #SbCombatBox {{
          LayoutMode: Top;
          Anchor: (Height: 390);
          Visible: false;
          Group {{
            LayoutMode: Left;
{combat_col("Offensives", "SbOff", OFFENSE)}
            Group {{ Anchor: (Width: 14); }}
{combat_col("Défensives", "SbDef", DEFENSE)}
          }}
        }}

        Group {{ FlexWeight: 1; }}

        Button #SbCombatBtn {{
          Anchor: (Height: 34);
          Style: (Default: (Background: (TexturePath: "NavButton.png", Border: 8)), Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);
          Group #SbCombatOn {{ Background: (TexturePath: "NavTabActive.png", Border: 10); Visible: false; }}
          Label #SbCombatLbl {{ Text: "Afficher les stats de combat"; Style: (FontSize: 13, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #e9eef7, HorizontalAlignment: Center, VerticalAlignment: Center); }}
        }}

        Group {{
          Anchor: (Height: 1);
          Visible: false;
          Label #SidebarMoney {{ Style: (FontSize: 1, TextColor: #000000); }}
          Label #SidebarLevel {{ Style: (FontSize: 1, TextColor: #000000); }}
          Label #RealDerived {{ Style: (FontSize: 1, TextColor: #000000); }}
        }}
      }}
    }}'''


def head():
    return f'''  // >>> Cadre (scripts/system/gen_menu_ui.py : modifier le script, pas ce bloc)
  Group {{
  Anchor: (Top: 52, Bottom: 0, Left: 0, Right: 0);
  LayoutMode: Center;

  Group #MainPanel {{
    Anchor: (Width: {SIDE_W + GAP + CONTENT_W}, Height: {HEADER_H + BODY_H});
    LayoutMode: Top;

    // ===== EN-TETE DE PAGE : losange, titre de l'onglet, sous-titre, filet =====
    Group {{
      Anchor: (Height: {HEADER_H});
      LayoutMode: Top;
      Padding: (Top: 12);
      Group {{
        Anchor: (Height: 40);
        LayoutMode: Left;
        Group {{ Anchor: (Width: 24, Height: 24, Top: 8); Background: "PgDiamond.png"; }}
        Label #ContentTitle {{ Anchor: (Left: 12, Width: 700); Text: "Aperçu"; Style: (FontName: "Secondary", FontSize: 30, RenderBold: true, RenderUppercase: true, LetterSpacing: 2, TextColor: #e8b34f, VerticalAlignment: Center); }}
      }}
      Label #ContentSubtitle {{ Anchor: (Height: 18, Left: 36); Text: ""; Style: (FontSize: 13, TextColor: #8a93a6, VerticalAlignment: Center); }}
      Group {{ FlexWeight: 1; }}
      Group {{ Anchor: (Height: 1); Background: #8a9cc0(0.18); }}
    }}

    Group {{
      Anchor: (Height: {BODY_H});
      LayoutMode: Left;
      Padding: (Top: 0);

{sidebar()}

    Group #SidebarGap {{ Anchor: (Width: {GAP}); }}

    // ===== CONTENU DE L'ONGLET : fond translucide, les onglets refaits dessinent leurs cartes =====
    // Largeur = tout ce qui reste ({CONTENT_W} a cote de la carte du personnage) ; pleine fenetre quand la carte est
    // cachee (onglet Classes, fenetre de l'intendant : SystemScreen.sidebar, 2026-12-01).
    Group #ContentPanel {{
      Anchor: (Height: {BODY_H});
      FlexWeight: 1;
{frame_layers(head=False, translucent=True)}

      Group #Content {{
        Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0);
        LayoutMode: Top;
        Padding: (Full: 14);

'''


def brace_end(s, start):
    """Indice juste apres l'accolade qui ferme le premier { trouve a partir de start (chaines et // ignores)."""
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


def main():
    total = 0
    total += save("CardBody", *card((46, 54, 74), (26, 31, 46), 0.97))
    total += save("CardBodyRed", *card((132, 44, 44), (30, 24, 32), 0.97))
    total += save("PanelBody", *card((46, 54, 74), (12, 15, 24), 0.42))
    total += save("PanelBodyRed", *card((132, 44, 44), (22, 12, 16), 0.45))
    total += save("CardHead", *card_head((46, 54, 74)))
    total += save("CardHeadRed", *card_head((132, 44, 44)))
    total += save("CardOrn", *ornament())
    total += save("PgDiamond", *page_diamond())
    total += save("SbEmblem", *emblem())
    total += save("SbPlus", *plus_box())
    total += save("SbPlusHover", *plus_box(hover=True))

    s = open(UI, encoding="utf-8").read()
    mark = "  // >>> Cadre (scripts/system/gen_menu_ui.py"
    if mark in s:
        a = s.index(mark)
    else:
        a = s.index("  Group {\n  Anchor: (Top: 52, Bottom: 0, Left: 0, Right: 0);")
    wrapper = s.index("  Group {", a)
    end = brace_end(s, wrapper)                                     # fin de l'enveloppe
    ca = s.index("        Group #ContentArea {", a)
    ca_end = brace_end(s, ca)
    area = s[ca:ca_end]
    tail = '''
      }
      // fondu du contenu a chaque onglet (gui/UiFx.FADE_SOFT joue par SystemScreen.switchTab, 2026-12-07)
      Group #FxTab { Anchor: (Left: 0, Right: 0, Top: 0, Bottom: 0); }
    }
    }
  }
  }
  // <<< Cadre'''
    rest = s[end:]
    if rest.startswith("\n  // <<< Cadre"): rest = rest[len("\n  // <<< Cadre"):]
    s = s[:a] + head() + area + tail + rest
    open(UI, "w", encoding="utf-8").write(s)
    import importlib.util as _ilu  # polices grossies (scripts/system/ui_textes.py, 2026-12-01)
    _spec = _ilu.spec_from_file_location("ui_textes", os.path.join(os.path.dirname(os.path.abspath(__file__)), "ui_textes.py"))
    _ut = _ilu.module_from_spec(_spec); _spec.loader.exec_module(_ut); _ut.apply(UI)
    t = re.sub(r'"(\\.|[^"\\])*"', '', s)
    t = re.sub(r'//[^\n]*', '', t)
    assert t.count("{") == t.count("}") and t.count("(") == t.count(")"), "accolades desequilibrees"
    print(f"Cadre du menu ecrit ({total / 1e6:.3f} Mpx de textures)")


main()
