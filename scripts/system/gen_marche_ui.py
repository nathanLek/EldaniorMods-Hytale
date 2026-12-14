"""Marche et Marche noir du menu systeme, refaits en cartes (2026-12-02).

Demande de l'utilisateur : « retravaille le design du marche et du marche noir ». Avant : une longue liste de 20 lignes
(icone, nom, vendeur, prix, ACHETER) sans resume, tri ni confirmation. Meme facture que la liste d'amis v2 et la Boutique :

 - en tete : tuiles Annonces / Mes ventes (n / 3) / Votre bourse, puis une carte d'aide « Vendre un objet » (commande,
   taxe, limite) ;
 - filtres Tout / Abordables / Mes annonces (avec leur nombre) et un bouton de tri qui tourne (recentes, prix croissant,
   prix decroissant, rarete) ;
 - cartes sur deux colonnes (12 par page) : trait de la couleur de la rarete, case d'objet avec la quantite, nom, rarete,
   vendeur et anciennete de l'annonce ; a droite le prix (piece d'or, rouge si trop cher) et le bouton : Acheter, qui
   demande Confirmer / Annuler sur la carte, ou Retirer pour le vendeur (et l'admin) ;
 - une ligne de retour (#MkStatus / #MnStatus), une ligne vide, une pagination ‹ n / m ›.

Le Marche noir reprend la meme grille avec son theme : cartes charbon a filet rouge (MnCard), case a lueur rouge (MnSlot),
filtre actif rouge (MnTabActive), masque (MnIconMask) dans la carte d'aide, prix rouge orange.

Prefixes : Mk (Marche, #TabShop) et Mn (Marche noir, #TabBlackMarket) = gui/tabs/MarketView.Market.
Blocs entre « >>> Marche » / « <<< Marche » et « >>> MarcheNoir » / « <<< MarcheNoir » ; au premier passage, les anciens
blocs #TabShop / #TabBlackMarket ecrits a la main sont remplaces.

Usage : python3 scripts/system/gen_marche_ui.py [src/main]
Verifier ensuite : python3 scripts/system/check_ui.py System/SystemPage.ui
"""
import math, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "rune_aura_icons"))
import png  # noqa: E402

MAIN = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, "..", "..", "src", "main")
SYSTEM = os.path.join(MAIN, "resources", "Common", "UI", "Custom", "System")
UI = os.path.join(SYSTEM, "SystemPage.ui")

ROWS = 12                                                     # = MarketView.ROWS (2 colonnes x 6)
FILTERS = ["Tout", "Abordables", "Mes annonces"]              # = MarketView.FILTERS
BTN = ('Style: (Default: (Background: (TexturePath: "NavButton.png", Border: 8)), '
       'Hovered: (Background: (TexturePath: "NavButtonHover.png", Border: 8)), Sounds: $C.@ButtonSounds);')

# theme de chaque marche
THEMES = {
    "Mk": dict(tab="TabShop", mark="Marche", card="ApCard.png", slot="BqSlot.png", active="NavTabActive.png",
               icon="IconShop.png", accent="#e8b34f", price="#f2c45e", tile=("#e9eef7", "#f2c45e", "#ffd66b"),
               help_title="Vendre un objet", help_line="Prenez l'objet en main et tapez /es sell <prix>.",
               empty="Aucune annonce pour le moment."),
    "Mn": dict(tab="TabBlackMarket", mark="MarcheNoir", card="MnCard.png", slot="MnSlot.png", active="MnTabActive.png",
               icon="MnIconMask.png", accent="#e0574a", price="#ff8a5c", tile=("#f1d9d6", "#ff8a5c", "#ffd66b"),
               help_title="Écouler un objet", help_line="Objet en main : /es sell <prix>. Personne ne posera de question.",
               empty="Rien à écouler pour le moment."),
}


# =================================================================== textures
def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def render(w, h, sample, ss=4):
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


def box(x, y, cx, cy, hw, hh, r=0.0):
    qx, qy = abs(x - cx) - hw + r, abs(y - cy) - hh + r
    return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r


def mn_card(w=64, h=64):
    """Carte du marche noir (9 tranches, bord 12) : meme dessin qu'ApCard, charbon et filet rouge sombre."""
    def s(px, py):
        e = min(px, py, w - 1 - px, h - 1 - py)
        if e < 2: return (6, 4, 5), 1.0
        if e < 4: return (112, 40, 38), 1.0
        return mix((30, 22, 25), (19, 14, 17), py / h), 0.96
    return w, h, render(w, h, s, ss=1)


def mn_slot(u=84):
    """Case d'objet du marche noir : comme BqSlot, filet rouge et lueur braise."""
    n = 2 * u
    c = n / 2

    def s(px, py):
        d = box(px, py, c, c, c - 1, c - 1, 14)
        if d > 0: return (0, 0, 0), 0.0
        if d > -3: return (6, 4, 5), 1.0
        if d > -6: return (128, 48, 42), 1.0
        g = max(0.0, 1 - math.hypot(px - c, py - c) / (c * 0.95))
        return mix((26, 16, 18), (82, 34, 30), g * g), 1.0
    return n, n, render(n, n, s, ss=2)


def mn_tab_active(w=64, h=56):
    """Filtre actif du marche noir (9 tranches, bord 10) : rouge, liseré sombre, reflet en haut."""
    def s(px, py):
        e = min(px, py, w - 1 - px, h - 1 - py)
        if e < 2: return (40, 10, 10), 1.0
        if py < 6: return (255, 150, 130), 1.0
        return mix((232, 96, 78), (160, 40, 34), py / h), 1.0
    return w, h, render(w, h, s, ss=1)


def mn_mask(n=80):
    """Masque de bal (icone d'aide, 40 u) : loup noir a filet rouge, deux yeux en amande, rubans."""
    k = 52 / n

    def shape(x, y):
        left = math.hypot((x - 17) / 1.25, y - 26) - 11
        right = math.hypot((x - 35) / 1.25, y - 26) - 11
        mask = min(left, right, box(x, y, 26, 24, 6, 5, 2))
        ribbon = min(box(x, y, 4, 30, 4, 1.6), box(x, y, 48, 30, 4, 1.6))
        return min(mask, ribbon)

    def eye(x, y, cx):
        return math.hypot((x - cx) / 1.7, y - 25) - 3.4

    def s(px, py):
        x, y = px * k, py * k
        d = shape(x, y)
        if d > 2.2: return (0, 0, 0), 0.0
        if d > 0: return (8, 4, 5), 1.0
        if min(eye(x, y, 17), eye(x, y, 35)) < 0: return (8, 4, 5), 1.0
        col = mix((242, 112, 92), (150, 36, 30), y / 52)
        if d > -2.0 and y < 24: col = mix(col, (255, 255, 255), 0.25)
        return col, 1.0
    return n, n, render(n, n, s)


def textures():
    total = 0
    total += save("MnCard", *mn_card())
    total += save("MnSlot", *mn_slot())
    total += save("MnTabActive", *mn_tab_active())
    total += save("MnIconMask", *mn_mask())
    return total


# =================================================================== panneaux (tailles d'origine, grossies ensuite)
def tile(p, tid, label, color, width):
    t = THEMES[p]
    return f'''          Group {{
            Anchor: (Width: {width});
            LayoutMode: Top;
            Padding: (Top: 12, Horizontal: 12);
            Background: (TexturePath: "{t['card']}", Border: 12);
            Label #{p}{tid} {{
              Anchor: (Height: 38);
              Text: "0";
              Style: (FontSize: 26, RenderBold: true, TextColor: {color}, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 12);
            }}
            Label {{
              Anchor: (Height: 20);
              Text: "{label}";
              Style: (FontSize: 11, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #8899aa, HorizontalAlignment: Center, VerticalAlignment: Center);
            }}
          }}'''


def filt(p, k, name):
    t = THEMES[p]
    left = ", Left: 8" if k else ""
    return f'''          Button #{p}F{k} {{
            Anchor: (Width: 170, Height: 40{left});
            {BTN}
            Group #{p}FOn{k} {{ Background: (TexturePath: "{t['active']}", Border: 10); Visible: false; }}
            Label #{p}FLbl{k} {{
              Text: "{name}";
              Style: (FontSize: 13, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #e9eef7, HorizontalAlignment: Center, VerticalAlignment: Center);
            }}
          }}'''


def card(p, i):
    t = THEMES[p]
    return f'''          Group #{p}Row{i} {{
            FlexWeight: 1;
            LayoutMode: Left;
            Padding: (Left: 10, Right: 12);
            Background: (TexturePath: "{t['card']}", Border: 12);
            Visible: false;
            Group #{p}Accent{i} {{ Anchor: (Width: 4, Height: 64, Top: 16); Background: {t['accent']}; }}
            Group {{
              Anchor: (Width: 72, Height: 72, Top: 12, Left: 10);
              Background: "{t['slot']}";
              ItemIcon #{p}Icon{i} {{ Anchor: (Left: 9, Top: 9, Width: 54, Height: 54); }}
              Label #{p}Qty{i} {{
                Anchor: (Left: 22, Top: 48, Width: 44, Height: 20);
                Style: (FontSize: 13, RenderBold: true, TextColor: #ffffff, HorizontalAlignment: End, VerticalAlignment: Center);
              }}
            }}
            Group {{
              FlexWeight: 1;
              LayoutMode: Top;
              Padding: (Left: 14, Top: 13, Right: 8);
              Label #{p}Name{i} {{
                Anchor: (Height: 24);
                Style: (FontSize: 16, RenderBold: true, TextColor: #e9eef7, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 10);
              }}
              Label #{p}Rarity{i} {{
                Anchor: (Height: 18);
                Style: (FontSize: 11, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #8899aa, VerticalAlignment: Center);
              }}
              Label #{p}Seller{i} {{
                Anchor: (Top: 6, Height: 20);
                Style: (FontSize: 12, TextColor: #9aa7b8, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
              }}
            }}
            Group {{
              Anchor: (Width: 160);
              LayoutMode: Top;
              Padding: (Top: 12);
              Group {{
                Anchor: (Height: 28);
                LayoutMode: Left;
                Label #{p}Price{i} {{
                  FlexWeight: 1;
                  Style: (FontSize: 18, RenderBold: true, TextColor: {t['price']}, HorizontalAlignment: End, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 11);
                }}
                ItemIcon #{p}Coin{i} {{ Anchor: (Width: 22, Height: 22, Top: 3, Left: 6); }}
              }}
              Group {{
                Anchor: (Top: 8, Height: 34);
                LayoutMode: Left;
                Button #{p}Buy{i} {{
                  FlexWeight: 1;
                  {BTN}
                  Label #{p}BuyLbl{i} {{
                    Text: "Acheter";
                    Style: (FontSize: 13, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: {t['price']}, HorizontalAlignment: Center, VerticalAlignment: Center);
                  }}
                }}
                Button #{p}Confirm{i} {{
                  FlexWeight: 1;
                  {BTN}
                  Label {{ Text: "Confirmer"; Style: (FontSize: 12, RenderBold: true, RenderUppercase: true, TextColor: #8ff0a4, HorizontalAlignment: Center, VerticalAlignment: Center); }}
                }}
                Button #{p}Cancel{i} {{
                  Anchor: (Width: 34, Left: 6);
                  TooltipText: "Annuler";
                  TextTooltipStyle: $C.@DefaultTextTooltipStyle;
                  {BTN}
                  Group {{ Anchor: (Left: 8, Top: 7, Width: 18, Height: 18); Background: "AmIconDecline.png"; }}
                }}
                Button #{p}Remove{i} {{
                  FlexWeight: 1;
                  {BTN}
                  Label #{p}RemoveLbl{i} {{
                    Text: "Retirer";
                    Style: (FontSize: 13, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #ff9a8f, HorizontalAlignment: Center, VerticalAlignment: Center);
                  }}
                }}
              }}
            }}
          }}'''


def panel(p):
    t = THEMES[p]
    c_count, c_mine, c_purse = t["tile"]
    rows = "\n".join(f'''        Group {{
          Anchor: (Top: 10, Height: 96);
          LayoutMode: Left;
{card(p, 2 * r)}
          Group {{ Anchor: (Width: 12); }}
{card(p, 2 * r + 1)}
        }}''' for r in range(ROWS // 2))
    filters = "\n".join(filt(p, k, n) for k, n in enumerate(FILTERS))
    return f'''                    // >>> {t['mark']} (scripts/system/gen_marche_ui.py : modifier le script, pas ce bloc)
                    Group #{t['tab']} {{
        LayoutMode: Top;
        Visible: false;
        Padding: (Horizontal: 10, Top: 6);

        Group {{
          Anchor: (Height: 92);
          LayoutMode: Left;
{tile(p, "StatCount", "Annonces", c_count, 140)}
          Group {{ Anchor: (Width: 12); }}
{tile(p, "StatMine", "Mes ventes", c_mine, 140)}
          Group {{ Anchor: (Width: 12); }}
{tile(p, "StatPurse", "Votre bourse", c_purse, 200)}
          Group {{ Anchor: (Width: 12); }}
          Group {{
            FlexWeight: 1;
            LayoutMode: Left;
            Padding: (Horizontal: 16);
            Background: (TexturePath: "{t['card']}", Border: 12);
            Group {{ Anchor: (Width: 40, Height: 40, Top: 26); Background: "{t['icon']}"; }}
            Group {{
              FlexWeight: 1;
              LayoutMode: Top;
              Padding: (Left: 14, Top: 10);
              Label {{
                Anchor: (Height: 24);
                Text: "{t['help_title']}";
                Style: (FontSize: 15, RenderBold: true, TextColor: {t['price']}, VerticalAlignment: Center);
              }}
              Label {{
                Anchor: (Height: 20);
                Text: "{t['help_line']}";
                Style: (FontSize: 12, TextColor: #c4ccd8, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
              }}
              Label #{p}HelpRule {{
                Anchor: (Height: 20);
                Style: (FontSize: 12, TextColor: #8899aa, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
              }}
            }}
          }}
        }}

        Group {{
          Anchor: (Top: 14, Height: 40);
          LayoutMode: Left;
{filters}
          Group {{ FlexWeight: 1; }}
          Button #{p}Sort {{
            Anchor: (Width: 250, Height: 40);
            TooltipText: "Changer l'ordre des annonces";
            TextTooltipStyle: $C.@DefaultTextTooltipStyle;
            {BTN}
            Label #{p}SortLbl {{
              Style: (FontSize: 13, RenderBold: true, RenderUppercase: true, LetterSpacing: 1, TextColor: #c4ccd8, HorizontalAlignment: Center, VerticalAlignment: Center, ShrinkTextToFit: true, MinShrinkTextToFitFontSize: 9);
            }}
          }}
        }}
        Label #{p}Status {{
          Anchor: (Top: 8, Height: 24);
          Style: (FontSize: 14, RenderBold: true, TextColor: #8ff0a4, HorizontalAlignment: Center, VerticalAlignment: Center);
          Visible: false;
        }}
        Label #{p}Empty {{
          Anchor: (Top: 40, Height: 40);
          Text: "{t['empty']}";
          Style: (FontSize: 19, RenderBold: true, TextColor: #6f7889, HorizontalAlignment: Center, VerticalAlignment: Center);
        }}
{rows}
        Group #{p}Pager {{
          Anchor: (Top: 14, Height: 36);
          LayoutMode: Center;
          Visible: false;
          Button #{p}Prev {{
            Anchor: (Width: 44, Height: 34);
            {BTN}
            Label {{ Text: "‹"; Style: (FontSize: 20, RenderBold: true, TextColor: #e9eef7, HorizontalAlignment: Center, VerticalAlignment: Center); }}
          }}
          Label #{p}Page {{
            Anchor: (Width: 120);
            Style: (FontSize: 15, RenderBold: true, TextColor: #c4ccd8, HorizontalAlignment: Center, VerticalAlignment: Center);
          }}
          Button #{p}Next {{
            Anchor: (Width: 44, Height: 34);
            {BTN}
            Label {{ Text: "›"; Style: (FontSize: 20, RenderBold: true, TextColor: #e9eef7, HorizontalAlignment: Center, VerticalAlignment: Center); }}
          }}
        }}
                    }}
                    // <<< {t['mark']}
'''


def block_end(s, start):
    """Index juste apres l'accolade fermante du bloc qui s'ouvre a start (premiere « { » apres start)."""
    i = s.index("{", start)
    depth = 0
    while True:
        ch = s[i]
        if ch == '"':
            i = s.index('"', i + 1)
        elif ch == "/" and s[i + 1] == "/":
            i = s.index("\n", i)
            continue
        elif ch == "{":
            depth += 1
        elif ch == "}":
            depth -= 1
            if depth == 0:
                return i + 1
        i += 1


def put(s, p):
    t = THEMES[p]
    block = panel(p)
    assert balanced(block), f"accolades desequilibrees ({t['mark']})"
    opener = f"                    // >>> {t['mark']} ("
    if opener in s:
        a = s.index(opener)
        end = f"                    // <<< {t['mark']}\n"
        b = s.index(end, a) + len(end)
    else:                                                         # premier passage : ancien bloc ecrit a la main
        a = s.index(f"                    Group #{t['tab']} {{")
        b = block_end(s, a)
        if s[b] == "\n": b += 1
    return s[:a] + block + s[b:]


def balanced(s):
    t = re.sub(r'"(\\.|[^"\\])*"', '', s)
    t = re.sub(r'//[^\n]*', '', t)
    return t.count("{") == t.count("}")


def main():
    print(f"textures : {textures()} px")
    s = open(UI, encoding="utf-8").read()
    for p in THEMES:
        s = put(s, p)
    assert balanced(s), "accolades desequilibrees (SystemPage)"
    open(UI, "w", encoding="utf-8").write(s)
    import importlib.util as _ilu  # polices grossies (scripts/system/ui_textes.py)
    spec = _ilu.spec_from_file_location("ui_textes", os.path.join(HERE, "ui_textes.py"))
    ut = _ilu.module_from_spec(spec); spec.loader.exec_module(ut); ut.apply(UI)
    print("ecrit : onglets Marche et Marche noir de", UI)


if __name__ == "__main__":
    main()
