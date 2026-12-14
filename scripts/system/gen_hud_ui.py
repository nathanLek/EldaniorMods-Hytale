"""Documents du HUD facon MMO (v3, 2026-11-30) : profil + groupe, bandeau d'infos, guide de quete, bas de l'ecran.

Demande de l'utilisateur : « grossis les elements, les textes ne sont pas clairs, design pixel perfect », d'apres les
captures d'un serveur MMO. Mesures prises sur ces captures : l'interface du jeu est dessinee dans 1080 unites de haut
(fenetre de 854 points -> 1 unite = 0,79 point). Chez eux : nom 20-22, titres de quete 17-18, objectifs 15-16, compteurs
14-15 ; portrait 104, competences 64-80, barres de vie 22 de haut. Toutes les positions sont des nombres entiers d'unites,
les textures (scripts/system/gen_hud_mmo.py) sont rendues a 2 px par unite pour leur taille exacte.

Ecrit : Hud/ProfileHud.ui, Hud/InfoBar.ui, Hud/SkillBar.ui (hud/ProfileHud, hud/SkillBarHud), Quest/QuestGuide.ui
(quest/QuestHud), Hud/TrackArrow.ui (tracking/TrackHud, 2026-12-02). Identifiants inchanges cote Java, sauf ajouts (#PfIcon, #PfRankBadge<R>).

Usage : python3 scripts/system/gen_hud_ui.py [src/main/resources]
"""
import os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
RES = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main", "resources")
CUSTOM = os.path.join(RES, "Common", "UI", "Custom")
RANKS = ["F", "E", "D", "C", "B", "A", "S", "SS", "EX"]          # = blasons QTrackRank<R> (gen_quest_hud.py)
# 2026-12-02 : plus de contour noir sur les textes du HUD (demande de l utilisateur : « pas agreable, pas lisible »)
SECONDARY = 'FontName: "Secondary", '


def label(id_, anchor, size, color, extra="", text=None):
    t = f' Text: "{text}";' if text is not None else ""
    i = f" #{id_}" if id_ else ""
    return f"Label{i} {{ Anchor: ({anchor});{t} Style: (FontSize: {size}, RenderBold: true, TextColor: {color}{', ' + extra if extra else ''}); }}"


# ------------------------------------------------------------------ profil + groupe (haut gauche)
def profile():
    badges = "\n".join(f'      Group #PfRankBadge{r} {{ Anchor: (Left: 0, Top: 0, Width: 32, Height: 32); '
                       f'Background: "../Quest/QTrackRank{r}.png"; Visible: false; }}' for r in RANKS)
    rows = []
    for i in range(4):
        rows.append(f"""    Group #PfMember{i} {{
      Anchor: (Width: 290, Height: 46, Top: 4);
      Background: "HudPartyRow.png";
      Visible: false;
      {label(f"PfMemberLvl{i}", "Left: 8, Top: 0, Width: 38, Height: 46", 16, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center")}
      {label(f"PfMemberName{i}", "Left: 52, Top: 4, Width: 226, Height: 20", 16, "#ffffff", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 12")}
      Group {{
        Anchor: (Left: 52, Top: 28, Width: 222, Height: 10);
        Background: #05070b(0.9);
        ProgressBar #PfMemberHp{i} {{ Anchor: (Left: 1, Top: 1, Width: 220, Height: 8); BarTexturePath: "HudHpFill.png"; Value: 1.0; }}
      }}
    }}""")
    return f"""// Profil en haut a gauche (v4, 2026-12-01, d'apres la capture de reference) : TETE DU JOUEUR (PlayerPortrait du
// client, rempli par #PfPortrait.PlayerUuid) dans un cercle d'acier pose sur un losange, losange du niveau a la pointe
// basse ; cartouche bleu nuit translucide a grecques d'or : nom + blason du rang, trait, classe, XP ; dessous, les
// autres membres du groupe. Si le portrait est coupe (eldanior/hud_sans_portrait.txt), #PfIcon montre l'icone de la
// classe a sa place. Genere par scripts/system/gen_hud_ui.py.
Group {{
  Anchor: (Left: 16, Top: 12, Width: 430, Height: 380);

  Group {{ Anchor: (Left: 70, Top: 19, Width: 290, Height: 84); Background: "HudNameplate.png"; }}

  Group {{
    Anchor: (Left: 0, Top: 4, Width: 112, Height: 112);
    Group {{ Anchor: (Left: 18, Top: 18, Width: 76, Height: 76); Background: "HudPortraitBack.png"; }}
    ItemIcon #PfIcon {{ Anchor: (Left: 30, Top: 30, Width: 52, Height: 52); Visible: false; }}
    Group #PfPortraitSlot {{ Anchor: (Left: 26, Top: 26, Width: 60, Height: 60); }}
    Group {{ Anchor: (Left: 0, Top: 0, Width: 112, Height: 112); Background: "HudMedallion.png"; }}
  }}

  Group {{
    Anchor: (Left: 39, Top: 83, Width: 34, Height: 34);
    Background: "HudLevelBadge.png";
    {label("PfLevel", "Left: 0, Top: 0, Width: 34, Height: 34", 15, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9", "1")}
  }}

  {label("PfName", "Left: 114, Top: 22, Width: 196, Height: 30", 22, "#f2c45e", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 14")}
  Group {{
    Anchor: (Left: 314, Top: 21, Width: 32, Height: 32);
{badges}
    {label("PfRank", "Left: 0, Top: 0, Width: 32, Height: 32", 15, "#fff3c4", SECONDARY + "HorizontalAlignment: Center, VerticalAlignment: Center", "F")}
  }}

  {label("PfClass", "Left: 114, Top: 58, Width: 124, Height: 18", 13, "#c9d3e6", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10")}
  {label("PfXpText", "Left: 232, Top: 58, Width: 114, Height: 18", 13, "#e4e9f2", "HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10")}
  Group {{
    Anchor: (Left: 114, Top: 80, Width: 232, Height: 8);
    Background: #05070b(0.85);
    ProgressBar #PfXpBar {{ Anchor: (Left: 1, Top: 1, Width: 230, Height: 6); BarTexturePath: "../Status/XPFill.png"; Value: 0.0; }}
  }}

  Group #PfParty {{
    Anchor: (Left: 8, Top: 132, Width: 300, Height: 220);
    LayoutMode: Top;
    Visible: false;
    {label("PfPartyTitle", "Height: 22", 14, "#e8b34f", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Groupe")}
{chr(10).join(rows)}
  }}
}}
"""


# ------------------------------------------------------------------ bandeau d'infos (haut droite)
def infobar():
    coins = "\n".join(f"""    ItemIcon #IbIcon{k} {{ Anchor: (Width: 26, Height: 26, Top: 7); }}
    {label("Ib" + k, "Width: 54, Left: 4", 17, col, "VerticalAlignment: Center")}""" for k, col in
                      (("Gold", "#ffd66b"), ("Silver", "#e8eef5"), ("Copper", "#f5bd92")))
    sep = '    Group { Anchor: (Width: 2, Height: 22, Top: 9, Left: 6); Background: #ffffff(0.2); }'
    return f"""// Bandeau d'infos en haut a droite (v3, 2026-11-30 ; v4 2026-12-01 : colle au bord, fond en degrade vers la gauche) : pieces portees (or, argent, cuivre), banque, notifications, heure.
// Rempli par hud/ProfileHud.java. Genere par scripts/system/gen_hud_ui.py.
Group {{
  // 2026-12-08 : largeur 900 -> 700 (demande de l utilisateur)
  Anchor: (Right: 0, Top: 0, Width: 700, Height: 74);
  LayoutMode: Top;

  Group {{
    Anchor: (Height: 44);
    LayoutMode: Left;
    Background: "HudInfoBar.png";
    Padding: (Right: 20, Top: 2);
    Group {{ FlexWeight: 1; }}

{coins}
{sep}
    {label(None, "Width: 74, Left: 10", 13, "#9aa4b8", "RenderUppercase: true, LetterSpacing: 1, VerticalAlignment: Center", "Banque")}
    {label("IbBank", "Width: 110", 17, "#f2c45e", "VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11")}
{sep}
    Group #IbNotif {{
      Anchor: (Width: 44, Height: 40, Left: 6);
      Visible: false;
      Group {{ Anchor: (Left: 6, Top: 7, Width: 26, Height: 26); Background: "HudIconBell.png"; }}
      Group {{
        Anchor: (Left: 22, Top: 1, Width: 20, Height: 20);
        Background: "HudBadgeRed.png";
        {label("IbNotifCount", "Left: 0, Top: 0, Width: 20, Height: 20", 12, "#ffffff", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 8")}
      }}
    }}
    {label("IbTime", "Width: 70, Left: 4", 17, "#ffe08a", "HorizontalAlignment: End, VerticalAlignment: Center")}
  }}

  // 2026-12-08 : plus de pieces imperiales ni de compteur de joueurs en ligne, a la demande de l utilisateur
  // 2026-12-02 : plus de nom du monde sous le bandeau (il affichait « default »), a la demande de l utilisateur
}}
"""


# ------------------------------------------------------------------ guide de quete (haut centre, sous la boussole)
def guide():
    return f"""// Guide de quete sous la boussole (v3, 2026-11-30) : nom de la quete suivie et son prochain attendu.
// 2026-12-01 : 320 de large (3 lignes) pour laisser la place au cadre de la cible a gauche (Hud/TargetHud.ui).
// 2026-12-02 : descendu sous la fleche de suivi (Hud/TrackArrow.ui).
// Rempli par quest/QuestHud.java (renderGuide). Genere par scripts/system/gen_hud_ui.py.
Group #QGuide {{
  Anchor: (Top: {GUIDE_TOP}, Width: 320, Height: 98);
  LayoutMode: Top;
  Visible: false;

  {label("QGuideName", "Height: 26", 18, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 13")}
  {label("QGuideObj", "Height: 66", 16, "#f6f2e8", "HorizontalAlignment: Center, VerticalAlignment: Start, Wrap: true")}
}}
"""


# ------------------------------------------------------------------ fleche de suivi (haut centre, sous la boussole)
TRACK_TOP, TRACK_H = 50, 82              # le guide de quete commence juste dessous (GUIDE_TOP)
GUIDE_TOP = TRACK_TOP + TRACK_H + 2


def track():
    dirs = "\n".join(f'    Group #TrkDir{i} {{ Anchor: (Left: 0, Top: 0, Width: 40, Height: 40); Background: "HudTrk{i}.png"; Visible: false; }}'
                     for i in range(24))
    return f"""// Fleche de suivi sous la boussole (2026-12-02, capture de reference) : 24 fleches deja tournees (crans de 15 degres,
// sens horaire, 0 = devant ; une interface de mod ne tourne pas une image), une seule visible ; losange #TrkHere a l'arrivee.
// Dessous : distance (« 40 m · 3 m plus bas ») et nom de la cible. Rempli par tracking/TrackHud.java.
// Images : scripts/system/gen_suivi.py. Genere par scripts/system/gen_hud_ui.py.
Group #Trk {{
  Anchor: (Top: {TRACK_TOP}, Width: 320, Height: {TRACK_H});
  Visible: false;

  Group {{
    Anchor: (Left: 140, Top: 0, Width: 40, Height: 40);
{dirs}
    Group #TrkHere {{ Anchor: (Left: 0, Top: 0, Width: 40, Height: 40); Background: "HudTrkHere.png"; Visible: false; }}
  }}
  {label("TrkDist", "Left: 0, Top: 42, Width: 320, Height: 20", 16, "#f6f2e8", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 13")}
  {label("TrkName", "Left: 0, Top: 62, Width: 320, Height: 20", 14, "#f2c45e", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 13")}
}}
"""


# ------------------------------------------------------------------ bas de l'ecran (competences, avis, vie, mana)
def key(letter, left, top):
    return f"""      Group {{
        Anchor: (Left: {left}, Top: {top}, Width: 24, Height: 24);
        Background: "HudSkillKey.png";
        {label(None, "Left: 0, Top: 0, Width: 24, Height: 24", 14, "#fff0c8", "HorizontalAlignment: Center, VerticalAlignment: Center", letter)}
      }}"""


def rune_slot(k):
    return f"""    // ===== {k} : competence {'1' if k == 'E' else '2' if k == 'R' else '3'} =====
    Group {{
      Anchor: (Width: 64, Height: 96);
      Group #Sk{k} {{
        Anchor: (Left: 0, Top: 8, Width: 64, Height: 64);
        Background: "HudSkillSlot.png";
        ItemIcon #Sk{k}Icon {{ Anchor: (Left: 6, Top: 6, Width: 52, Height: 52); Visible: false; }}
        CircularProgressBar #Sk{k}Cd {{ Anchor: (Left: 4, Top: 4, Width: 56, Height: 56); Value: 0.0; Color: #000000(0.65); MaskTexturePath: "HudDiscMask.png"; }}
        {label(f"Sk{k}CdText", "Left: 0, Top: 0, Width: 64, Height: 64", 22, "#ffffff", "HorizontalAlignment: Center, VerticalAlignment: Center")}
        ItemIcon #Sk{k}Sup0 {{ Anchor: (Left: 42, Top: 3, Width: 20, Height: 20); Visible: false; }}
        ItemIcon #Sk{k}Sup1 {{ Anchor: (Left: 42, Top: 22, Width: 20, Height: 20); Visible: false; }}
      }}
{key(k, 20, 68)}
    }}"""


def bar(k, fill):
    return f"""    Group {{
      Anchor: (Width: 344, Height: 22);
      Background: (TexturePath: "HudBarFrame.png", Border: 6);
      ProgressBar #Sk{k}Bar {{ Anchor: (Left: 3, Top: 3, Width: 338, Height: 16); BarTexturePath: "{fill}"; Value: 1.0; }}
      {label(f"Sk{k}Text", "Left: 0, Top: 0, Width: 344, Height: 22", 15, "#ffffff", "HorizontalAlignment: Center, VerticalAlignment: Center")}
    }}"""


def skillbar():
    return f"""// Bas de l'ecran facon MMO (v3, 2026-11-30), rempli par hud/SkillBarHud.java. Largeur = barre d'objets du jeu (702),
// juste au-dessus d'elle (son haut est a 114). Genere par scripts/system/gen_hud_ui.py.
//  - rangee du haut (900 de large) : A (arme tenue, jauge d'energie), E, R et T (competences 1 a 3 : icone de la
//    competence, soutiens en petit, voile et secondes de recharge) a gauche ; avis « point de caracteristique » a droite ; l'endurance du jeu (260 de large,
//    centree) passe entre les deux ;
//  - rangee du bas : vie et mana avec les nombres (les barres du jeu sont masquees).
Group {{
  Anchor: (Bottom: 118, Width: 900, Height: 126);
  LayoutMode: Top;

  // rangee des competences plus large que la barre d'objets (900) : A, E, R, T a gauche ne touchent pas l'endurance
  // du jeu (260 de large, centree : de 320 a 580) ; l'avis reste a droite
  Group {{
    Anchor: (Height: 96);
    LayoutMode: Left;

    // ===== A : arme tenue =====
    Group {{
      Anchor: (Width: 80, Height: 96);
      Group #SkQ {{
        Anchor: (Left: 0, Top: 0, Width: 80, Height: 80);
        Background: "HudSkillSig.png";
        ItemIcon #SkQIcon {{ Anchor: (Left: 17, Top: 17, Width: 46, Height: 46); Visible: false; }}
        CircularProgressBar #SkQGauge {{ Anchor: (Left: 0, Top: 0, Width: 80, Height: 80); Value: 0.0; Color: #ffd66b; MaskTexturePath: "HudRingMask.png"; }}
      }}
{key("A", 28, 70)}
    }}
    Group {{ Anchor: (Width: 6); }}
{rune_slot("E")}
    Group {{ Anchor: (Width: 6); }}
{rune_slot("R")}
    Group {{ Anchor: (Width: 6); }}
{rune_slot("T")}

    Group {{ FlexWeight: 1; }}

    // ===== avis : points de caracteristique a repartir =====
    Group #SkNotice {{
      Anchor: (Width: 220, Height: 34, Top: 46);
      // 2026-12-02 : plus de fond (HudNoticePlate) derriere l avis, a la demande de l utilisateur ; le losange du nombre reste
      Visible: false;
      Group {{
        Anchor: (Left: 1, Top: 1, Width: 32, Height: 32);
        Background: "HudNoticeBadge.png";
        {label("SkNoticeCount", "Left: 0, Top: 0, Width: 32, Height: 32", 15, "#ffe08a", "HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9")}
      }}
      {label("SkNoticeText", "Left: 40, Top: 0, Width: 178, Height: 34", 14, "#f6e3b4", "VerticalAlignment: Center, Wrap: true, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10")}
    }}
  }}

  Group {{ Anchor: (Height: 8); }}

  Group {{
    Anchor: (Height: 22);
    LayoutMode: Center;
    Group {{
      Anchor: (Width: 702, Height: 22);
      LayoutMode: Left;
{bar("Hp", "HudHpFill.png")}
      Group {{ FlexWeight: 1; }}
{bar("Mana", "HudManaFill.png")}
    }}
  }}
}}
"""


for rel, text in (("Hud/ProfileHud.ui", profile()), ("Hud/InfoBar.ui", infobar()), ("Hud/SkillBar.ui", skillbar()),
                  ("Quest/QuestGuide.ui", guide()), ("Hud/TrackArrow.ui", track())):
    path = os.path.join(CUSTOM, rel)
    with open(path, "w", encoding="utf-8") as fh:
        fh.write(text)
    import re
    t = re.sub(r'"(\\.|[^"\\])*"', '', text)
    t = re.sub(r'//[^\n]*', '', t)
    assert t.count("{") == t.count("}") and t.count("(") == t.count(")"), rel
print("HUD ecrit : ProfileHud, InfoBar, SkillBar, QuestGuide, TrackArrow")
