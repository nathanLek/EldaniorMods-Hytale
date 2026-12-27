# Techniques martiales et consommables tirés de « Magic Emperor » (v3, 2026-12-19)

Cette v3 remplace la v2 : chaque technique dit si elle est **ACTIVE**, **BASCULE** ou **PASSIVE**, et les actives
décrivent le mouvement pas à pas avec l'animation utilisée.

> **État au 2026-12-20 : codé et compilé, rien n'est vu en jeu.**
> - **Correction de l'utilisateur** : ce sont des **techniques martiales**, pas des techniques de famille ni de clan. Les
>   8 classes de la voie martiale les apprennent au niveau indiqué. Chaque technique a un manuel de la voie martiale
>   (Empire Luo › Arts Martiaux), et la rune est rangée dans Empire Luo › Runes. Il n'y a plus de techniques réservées aux clans
>   ni de manuel de magie pour ces techniques. Les familles gardent leur manuel unique.
> - Elles sont de quatre sortes : déplacement, épée, Ki, renforcement. Trois sont retirées (hors sujet) : Avatar du Démon de
>   Sang, Transformation de l'Ancêtre Dragon, Nid des Dragons Noirs. Il reste **35 actives et bascules**, détail dans
>   `.claude/skills/rune-skills-system/references/library.md`.
> - Les **9 passives** sont faites (`scripts/passifs/conception.py`, 3e lot). G1, le réseau des souffles, n'est pas fait.
> - Les **consommables** sont faits : 54 objets (`scripts/consommables/elixirs_catalogue.py` → `gen_elixirs.py`, Java
>   `spells/Elixirs.java`).
>   - Recettes : 18 pilules à l'Alchimie, encens et poudre à l'Alchimie, talisman à l'Arcaniste, vin à la Cuisine.
>   - Butin : dans les coffres (donjon, légendaire, boss de donjon, défaut).
>   - Les sources exactes du § 9 (boss mondiaux, cueillette dans le monde, Comptoir) ne sont pas branchées.
>   - La flamme posée dans l'établi (+25 % de rareté) n'est pas faite.

## 0. Comment lire ce document

### Les trois sortes de techniques
- **ACTIVE** : une rune qu'on pose sur la barre **A / E / R / T** ; on appuie, le personnage fait le geste, l'effet part,
  puis la recharge commence. Mana et recharge = table des raretés.
- **BASCULE** : une active qu'on **allume** d'un appui et qu'on **éteint** d'un second (comme le Ki de l'Épée ou l'Aura) ;
  elle coûte quelque chose **par seconde** tant qu'elle est allumée.
- **PASSIVE** : toujours en marche, rien à appuyer. Série à rangs dans `scripts/passifs/conception.py`. **Aucun effet
  visuel** quand elle se déclenche, seulement la notification en bas à droite (règle du mod).
  Les passifs marqués **Méthode de cultivation** s'excluent : **une seule méthode** équipée à la fois.

### Qui peut les apprendre
- **Libre** : technique martiale ouverte à tous, apprise avec sa **tablette de jade** (le manuel secret) ; il faut le
  niveau indiqué. La colonne « Où » dit où trouver la tablette.
- **Clan X** : réservée aux membres de ce clan vassal (comme `LuoClans.TECHNIQUES` aujourd'hui).
- Le Clan Luo garde son **seul Mouvement** (règle du mod) : rien de nouveau n'y est ajouté.

### Animations
Chemins relatifs à `Common/Characters/Animations/Items/` du jeu (vérifiés dans `~/Desktop/Assets Hytale`) :
`Unarmed/…` = `Dual_Handed/Unarmed/Attacks/…` ; `Sword/…` = `Main_Handed/Sword/Attacks/…` ; `Daggers/…`,
`Spear/…`, `Spellbook/…`, `Staff/…`, `Battleaxe/…` = `Dual_Handed/<arme>/Attacks/…` ; `Dash_*` et `Roll_*` sont dans
`Animations/Dash` et `Animations/Roll`. Les gestes Luo du mod (`LuoCoup1-4`, `Luo/Renforcement`…) existent déjà.
**À créer** (8 animations nouvelles, avec pose_kit) : `Gestes/DoigtTendu`, `Gestes/Oeil`, `Gestes/Entaille`,
`Gestes/AvatarSang`, `Gestes/Souffle`, `Gestes/GenouTerre`, `Gestes/LamePlantee`, `Gestes/MainsCiel`.

### Règles respectées
Aucune Divine ; dégâts dans les fourchettes de `rarity-balance.md` ; contrôle dur ≤ plafond de la rareté ; pas d'anneau
qui grandit, de colonne ni d'éclat autour du joueur (rubans de lame, impacts, poussière et flammes du jeu) ; noms de l'œuvre
jamais repris tels quels. Rappel : Common 25 mana / 15 s · Uncommon 60 / 30 s · Rare 120 / 60 s · Epic 300 / 120 s ·
Unique 600 / 180 s · Légendaire 1 200 / 300 s.

### Sources
Wiki fan demon-emperor.fandom.com, lu par extraits de recherche (techniques et capacités du héros, Wraith Style, Nine
Serenities Secret Scripture, Heavenly Demon Great Transformation Art, Body Refining Art, Blood Infant, Patriarch Blood
Demon, Heaven Burning Golden Dragon, Sky Burning Golden Flame, Dragon Ancestor Transformation, Heavenly Dragon Soul, Devil
Dragon Lair, Dragon Vein Body Refining, Holy Swords, Sword Marquise Abode, Twin Soul Art, Pills, Spiritual Flames, Luo
Clan, Long San, Hell Valley…). Je n'ai pas pu lire les planches ; le wiki se contredit parfois.

---

## 1. Vue d'ensemble : 48 techniques en 8 écoles (36 actives, 2 bascules, 10 passives)

| École | Actives | Bascules | Passives | Accès |
|---|---|---|---|---|
| A. Voie du Démon Céleste | 7 | — | 2 | Libre (marché noir, boss de faille) |
| B. Culte du Démon de Sang Céleste | 5 | 1 | 1 | Libre (marché noir) + 1 Kage |
| C. Héritage du Dragon d'Or | 6 | — | 2 | Libre (Tombeau des Dragons) + 1 Sama |
| D. Arts de l'Épée Céleste | 7 | — | 1 | Libre + 4 Setsuka |
| E. Arts du Qilin | 2 | — | 1 | Sama |
| F. Arts du Tonnerre | 4 | 1 | — | Libre (repaire des bandits) |
| G. Arts de l'Âme | 2 | — | 3 | Libre + 2 Kage |
| H. Pas et formations | 3 | — | — | Libre + 2 Hanazakura |

---

## 2. A. Voie du Démon Céleste — libre

Dans l'œuvre : le livre secret volé au héros contient l'art démoniaque suprême, qui **absorbe toute énergie**, un art qui
**reforge le corps** en 5 étapes, et le **style spectral** à trois mouvements (ruée du dragon démoniaque, griffe du dragon
spectral, cri du dragon spectral). Le héros y ajoute l'**œil du vide** (échange de place) et finit par un **domaine** où le
ciel s'assombrit et se remplit de **dragons noirs**.

**A0. Grande Transformation du Démon Céleste** — PASSIVE · Méthode de cultivation · 5 rangs · niv. 150 · Où : marché noir
- Rang 1 : **3 %** des dégâts infligés rendus en mana ; +1 % par rang (**7 %** au rang 5).
- Rang 3 : tuer un ennemi rend **5 %** d'endurance.
- Rang 5 : les effets positifs volés (Toucher Dévorant) durent **+50 %**.

**A1. Raffinement du Corps Démoniaque** — PASSIVE · 5 rangs · niv. 200 · Où : boss de faille D
- Un rang par étape de l'œuvre : **muscles** +4 % de Force ; **os** +4 % de défense ; **viscères** +1 % de PV toutes les
  10 s hors combat ; **âme** malédictions −20 % de durée ; **remodelage** +10 % de PV max.

**A2. Griffe du Dragon Spectral** — ACTIVE · Ténèbres · **Uncommon** (60 / 30 s) · mains nues ou dagues · niv. 40
- Déroulé : **0 s** le personnage se ramasse et bondit vers l'ennemi visé (`Dash_Forward`, 5 blocs en 0,25 s) ;
  **0,25 s** griffe descendante de la main droite, doigts crochus (`Unarmed/Swing_Down_Left`, en miroir).
- Effet : **130** + **Saignement ×2** (8 s) ; ×1,5 dans le dos.
- Visuel : traînée noire attachée à la main pendant la griffe, éclats d'impact du jeu.

**A3. Envol du Dragon Démoniaque** — ACTIVE · Air · **Rare** (120 / 60 s) · toute arme · niv. 120
- Déroulé : **0 s** élan accroupi (`Daggers/Pounce`) ; **0,2 s** le corps part en arc vers le point visé, **12 blocs**,
  intouchable pendant les 0,6 s du vol ; **0,8 s** réception genou fléchi (`Battleaxe/Downstrike_Leap`, la fin).
- Effet : à l'atterrissage, **80** à 3 blocs et **Ralenti ×1** ; pas de dégâts de chute.
- Visuel : traînée sombre au corps (comme le dash du jeu), poussière à l'atterrissage.

**A4. Hurlement du Dragon Spectral** — ACTIVE · Ténèbres · **Epic** (300 / 120 s) · toute arme · niv. 260
- Déroulé : **0 s** buste rejeté en arrière, inspiration (0,4 s, `Gestes/Souffle` à créer, début) ; **0,4 s** buste
  projeté en avant, bras écartés, bouche ouverte (`Sword/Cast_Enrage`).
- Effet : cône de **10 blocs / 70°** : **250** qui ignorent l'armure + **Peur 2 s** ; un monstre non-boss sous **12 %** de
  PV meurt.
- Visuel : poussière soulevée **sous chaque ennemi touché** (pas d'onde qui grandit), son de rugissement de dragon du jeu.

**A5. Doigt de la Mort** — ACTIVE · Espace · **Rare** (120 / 60 s) · mains nues ou une main libre · niv. 180
- Déroulé : **0 s** bras droit tendu, index et majeur pointés vers la cible, 0,3 s de visée (`Gestes/DoigtTendu`) ;
  **0,3 s** petit coup sec du poignet (`Unarmed/Hook_Right`, raccourci).
- Effet : trait instantané à **20 blocs** : **260** qui ignorent armure et boucliers + **Esprit Embrumé ×1**.
- Visuel : un fil d'air déformé entre le doigt et la cible pendant 0,1 s, impact sur la cible seulement.

**A6. Œil du Vide** — ACTIVE · Espace · **Epic** (300 / 120 s) · toute arme · niv. 300
- Déroulé : **0 s** la main droite couvre l'œil droit (0,3 s, `Gestes/Oeil`) ; **0,3 s** la main s'écarte d'un coup :
  le lanceur et la cible **échangent leur place**.
- Effet : cible à **25 blocs** (joueur ou monstre non-boss) ; à l'arrivée, elle est **Exposée 5 s** et **Ralentie ×2**.
- Contre-jeu : impossible si un bloc plein est entre les deux.

**A7. Toucher Dévorant** — ACTIVE · Ténèbres · **Légendaire** (1 200 / 300 s) · une main libre · niv. 600
- Déroulé : **0 s** bras droit tendu, paume ouverte (`Spellbook/Cast_Push_Charging`, tenu) ; une main d'ombre part
  vers la cible à **8 blocs** et la **soulève d'un demi-bloc** ; le lanceur garde la pose **3 s** ; **3 s** il ferme le
  poing (`Unarmed/Hook_Left`) et la cible retombe.
- Effet pendant les 3 s : cible immobilisée ; vol de **30 %** de son mana et de son endurance actuels ; **ses effets
  positifs passent sur le lanceur** ; **6 %** de ses PV max par seconde (**900** au plus).
- Contre-jeu : un coup qui retire plus de 10 % des PV du lanceur coupe la saisie.

**A8. Nid des Dragons Noirs** — ACTIVE · Ténèbres · **Légendaire** (1 200 / 300 s) · toute arme · niv. 650
- Déroulé : **0 s** les deux bras levés au ciel, immobile 1 s, −50 % de dégâts subis pendant la charge
  (`Staff/Cast_Summon_Charging`) ; **1 s** les bras s'abaissent d'un coup (`Staff/Cast_Summon_Charged`).
- Effet : zone de **18 blocs** pendant **12 s** : brume sombre au sol, **6 dragons noirs** (modèle de dragon du jeu,
  assombri et translucide) tournent haut au-dessus ; toutes les 2 s, chacun **plonge** sur un ennemi de la zone :
  **180** (un même ennemi pas plus d'une fois par seconde) ; ennemis dans la zone **Ralentis ×1**.

---

## 3. B. Culte du Démon de Sang Céleste — libre (marché noir), une technique Kage

Dans l'œuvre : le **Patriarche Démon de Sang** a créé le **Nourrisson de Sang**, une créature de sang raffinée qui
**remplace le cœur**, sert d'**espion** et **aspire l'essence du sang** des ennemis ; la **Paume de l'Ombre Sanglante**
**inverse le flux du sang** de la victime ; le **Sang Sauvage** fait circuler le sang des dizaines de fois plus vite.
Les arts de sang **paient en vie** au lieu du mana quand c'est indiqué (exception `overrides.reason` : « art de sang »).

**B0. Cœur de Sang** — PASSIVE · Méthode de cultivation · 5 rangs · niv. 150 · Où : marché noir
- Chaque ennemi qui **saigne** à 10 blocs rend **0,3 %** de PV/s (5 ennemis au plus) ; **0,7 %** au rang 5.
- Rang 5 : une fois toutes les 10 min, un coup mortel laisse à **1 PV** (le nourrisson le prend) et retire tous vos
  effets positifs. (À retirer si ça double l'Instinct de Survie.)

**B1. Lames de Sang** — ACTIVE · Ténèbres · **Uncommon** (coût **4 % des PV**, 30 s) · toute arme · niv. 60
- Déroulé : **0 s** le bras droit balaie de gauche à droite (`Spellbook/Cast_Hurl`) ; 3 croissants de sang partent en
  éventail (−15°, 0°, +15°), 15 blocs.
- Effet : **60** par croissant + **Saignement ×1**.

**B2. Paume de l'Ombre Sanglante** — ACTIVE · Ténèbres · **Rare** (120 / 60 s) · mains nues · niv. 140
- Déroulé : **0 s** pas glissé de 2 blocs (`Dash_Forward`, court) ; **0,15 s** paume ouverte poussée au plexus
  (`Spellbook/Cast_Push`).
- Effet : **180** + **Saignement ×1** + nouveau statut **Sang Inversé** 8 s : tout soin reçu par la cible lui fait des
  dégâts égaux à **50 %** du soin.
- Visuel : la cible se raidit (petit recul), éclaboussure rouge à l'impact.

**B3. Ombre de Sang** — ACTIVE · Ténèbres · **Rare** (120 / 60 s) · toute arme · niv. 100 · **Clan Kage**
- Déroulé : **0 s** le lanceur s'entaille la paume du pouce (0,5 s, `Gestes/Entaille`, coûte **5 % des PV**) ; une goutte
  tombe et devient une petite silhouette rouge (modèle à créer : enfant de sang translucide) qui file droit devant sur
  **40 blocs** puis s'arrête.
- Effet : **12 s** pendant lesquelles le lanceur voit les ennemis à **15 blocs autour d'elle** (marques visibles de lui
  seul, comme le Sens martial). **Réappuyer** = **échanger sa place** avec l'ombre (une fois). L'ombre a 1 PV ; si elle
  meurt, le lanceur est **Épuisé ×1**.

**B4. Sang Sauvage** — BASCULE · Combat · **Epic** (coût **1,5 % des PV par seconde**) · toute arme · niv. 250
- Allumage : poitrine bombée, poings serrés, cri (`Sword/Cast_Enrage`), la peau rougit légèrement.
- Allumée : **+30 %** de dégâts, **+20 %** de vitesse d'attaque. Se coupe seule sous **20 %** de PV.
- À l'extinction : **Épuisé ×2** pendant 15 s.

**B5. Moisson de Sang** — ACTIVE · Ténèbres · **Epic** (300 / 120 s) · toute arme · niv. 320
- Déroulé : **0 s** poing gauche levé devant le visage, serré (`Unarmed/Uppercut_Left`, tenu 0,6 s) ; des filets rouges
  vont de chaque ennemi qui saigne (10 blocs) vers le poing ; **0,6 s** le poing s'ouvre.
- Effet : chaque ennemi perd tous ses cumuls de **Saignement** et subit **80 par cumul** (240 au plus) ; le lanceur
  récupère **50 %** du total en PV (30 % de ses PV max au plus).

**B6. Avatar du Démon de Sang** — ACTIVE · Ténèbres · **Légendaire** (1 200 / 300 s) · toute arme · niv. 600
- Déroulé : **0 s** genou à terre, les deux mains à plat au sol (`Gestes/AvatarSang`, 0,8 s, intouchable) ; le sang
  monte le long des bras ; **0,8 s** il se relève d'un coup.
- Effet **15 s** : corps teinté rouge sombre ; **+25 %** de dégâts ; chaque coup met **Saignement ×1** ; **10 %** des
  dégâts infligés rendus en PV ; immunité au Saignement.
- À la fin : **Épuisé ×3** et perte de **20 %** des PV actuels.

---

## 4. C. Héritage du Dragon d'Or — libre (Tombeau des Dragons), une technique Sama

Dans l'œuvre : le **Dragon d'Or Brûleur de Ciel**, l'une des cinq bêtes saintes, possède la **Flamme Dorée**, qui
**raffine les corps et les armes** ; il **reforge le corps** de ses héritiers avec son **sang** et son **écaille inversée**
(corps à écailles d'or impénétrables, voire forme mi-humaine mi-bête) ; le **Corps du Tyran Impérial** (corps trempé par
les veines du dragon, **9 étapes**, une 10e contestée) fait apparaître un dragon d'or qui écrase par la pression ; la
famille Luo a pour art ancestral la **Paume du Dragon Revenant**. Ça se raccorde au **Dieu-Dragon d'Or** du mod ; le
**Tombeau des Dragons** (cimetière sacré des dragons dans l'œuvre) devient un lieu où l'on trouve ces tablettes.

**C0. Corps du Tyran Impérial** — PASSIVE · Méthode de cultivation · 9 rangs · niv. 200 · Où : Tombeau des Dragons
- Par rang : **+1,5 %** de défense et **+1 %** de Force (rang 9 : +13,5 % / +9 %).
- Rang 5 : immunité à **Désarmé**. Rang 9 : **+10 %** de PV max.
- Un **rang 10** caché, débloqué seulement par une Graine de Lotus Doré (§ 9, N11) : +5 % à tout.

**C1. Armure d'Écailles du Dragon** — PASSIVE · 3 rangs · apprise en consommant une **Écaille Inversée** (§ 9, N14)
- **−5 / −8 / −12 %** de dégâts physiques subis ; rang 3 : immunité à **Armure Brisée**.

**C2. Griffe du Dragon Dévorant** — ACTIVE · Combat · **Rare** (120 / 60 s) · mains nues · niv. 160
- Dans l'œuvre : griffe d'un Ancien du pavillon marchand des arts du dragon.
- Déroulé : **0 s** griffe montante de la main gauche qui accroche (`Unarmed/Swing_Up_Left`) ; **0,3 s** le bras tire
  en arrière.
- Effet : **200**, la cible est **tirée de 3 blocs** vers le lanceur et **Affaiblie ×1**.

**C3. Paume du Dragon Revenant** — ACTIVE · Combat · **Rare** (120 / 60 s) · mains nues · niv. 180 · **Clan Sama**
- Déroulé : **0 s** pied gauche en avant, les deux paumes poussées ensemble (`Spellbook/Cast_Push`) ; **1 s** les mains
  se referment et reviennent vers la poitrine (`Spellbook/Cast_Push` à l'envers).
- Effet : cône de **6 blocs** : **200** + projetés à 6 blocs ; à **1 s**, le souffle revient et **ramène** les cibles à 2
  blocs devant le lanceur : **100** + **Ralenti ×2**.
- Visuel : poussière soulevée à l'aller puis au retour sous les cibles.

**C4. Rugissement du Dragon Revenant** — ACTIVE · Dragonic · **Epic** (300 / 120 s) · toute arme · niv. 280
- Déroulé : **0 s** pieds écartés, poings sur les hanches, inspiration (0,3 s) ; **0,3 s** rugissement, tête levée
  (`Sword/Cast_Enrage`).
- Effet : tout autour, **8 blocs** : **220** + projetés à 5 blocs + **Peur 1,5 s**.
- Visuel : blocs qui tremblent (particules de bris sous chaque ennemi touché), son de rugissement de dragon.

**C5. Écailles d'Or** — ACTIVE · Dragonic · **Epic** (300 / 120 s) · toute arme · niv. 300
- Déroulé : **0 s** avant-bras croisés devant le visage (`Unarmed/Guard`, 0,5 s).
- Effet **8 s** : bouclier égal à **25 %** des PV max ; tant qu'il tient, **immunité aux projectiles**.
- Visuel : reflets d'écailles dorées sur la peau (recette aura Self + Chest), rien autour.

**C6. Flamme Dorée Brûle-Ciel** — ACTIVE · Feu · **Unique** (600 / 180 s) · toute arme · niv. 450
- Déroulé : **0 s** buste penché, mains en coupe devant la bouche (`Gestes/Souffle`) ; **0,4 s** souffle **canalisé
  2 s** (le lanceur peut tourner lentement, ne peut pas bouger).
- Effet : cône de **12 blocs** : 6 tics de **70** (420) + brûlure 4 s ; herbe et feuilles brûlées, **restaurées** après 30 s.
- Visuel : flammes du jeu teintées or, fumée.

**C7. Transformation de l'Ancêtre Dragon** — ACTIVE · Dragonic · **Légendaire** (1 200 / 300 s) · toute arme · niv. 650
- Déroulé : **0 s** genou à terre, tête baissée (`Gestes/GenouTerre`, 1 s, intouchable) ; des écailles d'or couvrent
  le corps ; **1 s** il se relève en rugissant (`Sword/Cast_Enrage`) : **forme mi-homme mi-dragon** (modèle à créer,
  comme la forme hybride de Kokuō-Ryū).
- Effet **20 s** : **+30 %** de PV max, **+25 %** de dégâts ; coups à mains nues portés à **3 blocs** qui brûlent ;
  clic droit = petit souffle doré (cône 6 blocs, **120**, toutes les 3 s).
- À la fin : **Épuisé ×2**.

---

## 5. D. Arts de l'Épée Céleste — libres, sauf 4 réservées aux Setsuka

Dans l'œuvre : **cinq épées saintes**, chacune avec son art (**Voûte** : absorbe et renvoie la puissance ; **Envol** :
percée explosive qui brise même les coups invincibles ; **Scellement** : « Frappe Brise-Ciel », « Épée Céleste », et
**gel de l'espace** qui immobilise ; **Partage** : brise boucliers et barrières) ; la maison des épéistes a un seul art de
rang Profond en **neuf formes**, la dernière s'appelant « Extinction » ; le **Cœur d'Épée** est un état de maîtrise.
Toutes demandent un **sabre, une épée ou un katana** en main.

**D0. Cœur d'Épée** — PASSIVE · 5 rangs · niv. 120 · Où : Sensei (comme récompense de quête)
- **+2 %** de dégâts à l'épée par rang ; rang 3 : **10 %** de chance d'ignorer l'armure ; rang 5 : **+10 %** de vitesse
  d'attaque à l'épée.

**D1. Lame Perce-Barrière** — ACTIVE · Combat · **Rare** (120 / 60 s) · niv. 150
- Déroulé : **0 s** recul de la garde, pointe vers l'avant (`Sword/Stab_Dash_Charged`, début) ; **0,3 s** estoc en ruée
  de **6 blocs**.
- Effet : **200** ; retire **tous les boucliers** et **Peau de Pierre** de la cible.

**D2. Frappe Brise-Ciel** — ACTIVE · Combat · **Rare** (120 / 60 s) · niv. 200
- Déroulé : **0 s** lame levée à deux mains au-dessus de la tête (0,4 s) ; **0,4 s** taille verticale qui fend le sol
  (`Sword/Swing_Down_Strong`).
- Effet : ligne de **10 blocs** devant : **240** à chaque ennemi + **Armure Brisée ×1**.
- Visuel : sillon de bris de blocs du sol réel le long de la ligne.

**D3. Neuf Formes du Fleuve** — ACTIVE · Combat · **Epic** (300 / 120 s) · niv. 280 · **Clan Setsuka**
- Déroulé : 9 coups enchaînés seuls en **2,5 s** sur la cible à 4 blocs : `LuoCoup1`, `LuoCoup2`, `LuoCoup3`,
  `LuoCoup4`, `Sword/Swing_Left_Fast`, `Sword/Swing_Right_Fast`, `Sword/Swing_Left`, `Sword/Spin_Left_Stab_Charged`,
  puis la 9e forme `Sword/Swing_Down_Strong`.
- Effet : **8 × 35**, puis la 9e forme **220** qui ignore **50 %** de l'armure (500 au total). Coupé si le lanceur est étourdi.

**D4. Envol Explosif** — ACTIVE · Combat · **Epic** (300 / 120 s) · niv. 320
- Déroulé : **0 s** tour sur soi (`Sword/Spin_Right_Stab_Dash_Charged/Spin_Right_Charged`) ; **0,4 s** estoc ascendant en
  ruée de 4 blocs (`…/Stab_Dash_Charged`).
- Effet : **300** ; si la cible **charge ou canalise** une compétence, elle est **interrompue** et **Désarmée 2 s**.

**D5. Sceau des Deux Lunes** — ACTIVE · Combat · **Epic** (300 / 120 s) · niv. 350 · **Clan Setsuka**
- Dans l'œuvre : deux ancêtres scellent **ensemble** un adversaire plus fort qu'eux.
- Déroulé : **0 s** la pointe trace un cercle dans l'air vers la cible (`Sword/Cast_Left`).
- Effet : marque la cible (12 blocs) **6 s** et inflige **120** ; si un **autre membre du groupe** la frappe pendant la
  marque : **figée 2 s** + **250**.
- Visuel : un croissant blanc et un croissant noir au-dessus de la cible, qui se ferment au verrou.

**D6. Lame de la Voûte** — ACTIVE · Combat · **Unique** (600 / 180 s) · niv. 450 · **Clan Setsuka**
- Déroulé : **0 s** garde haute tenue **2 s** (`Sword/Guard`) ; **2 s** coupe horizontale large (`Sword/Swing_Left_Charged`).
- Effet : pendant la garde, les dégâts reçus sont **annulés et mis en réserve** (800 au plus) ; la coupe part en ligne sur
  12 blocs : réserve **× 1,5** (150 au moins).

**D7. Sceau de l'Espace** — ACTIVE · Espace · **Légendaire** (1 200 / 300 s) · niv. 650 · **Clan Setsuka**
- Déroulé : **0 s** lame levée pointe en bas (0,4 s) ; **0,4 s** la lame est **plantée dans le sol** devant soi
  (`Gestes/LamePlantee`) ; le lanceur reste agenouillé 1 s.
- Effet : zone de **10 blocs** au point visé : ennemis **figés 3 s** ; pendant **8 s** aucune ruée ni téléportation
  n'entre, ne sort ni ne part de la zone ; à la fin, **600** à chaque ennemi resté dedans.
- Visuel : poussière **figée en l'air** dans la zone, son de verre.

---

## 6. E. Arts du Qilin — Clan Sama

Dans l'œuvre : le fils du **Qilin** (bête sainte) frappe par sa **force physique** (« puissance du Qilin », « poing
envolé », « pied du Qilin »). Mains nues.

**E0. Force du Qilin** — PASSIVE · 5 rangs · niv. 100 · Clan Sama
- **+4 %** de dégâts à mains nues par rang ; rang 5 : les coups à mains nues ignorent **20 %** de l'armure.

**E1. Pied du Qilin** — ACTIVE · Combat · **Rare** (120 / 60 s) · mains nues · niv. 160 · Clan Sama
- Déroulé : **0 s** coup de pied tournant sauté (`Unarmed/Kick_Tornado_Right`) en avançant de 2 blocs ; **0,5 s**
  second coup de pied retourné (`Unarmed/Kick_Spinning_Right`).
- Effet : **2 × 110** ; le second **projette** à 5 blocs.

**E2. Poing du Qilin** — ACTIVE · Terre · **Epic** (300 / 120 s) · mains nues · niv. 300 · Clan Sama
- Déroulé : **0 s** bond de 3 blocs vers le point visé (`Battleaxe/Downstrike_Leap`) ; **0,5 s** à la retombée, poing
  abattu au sol (`Unarmed/Swing_Down_Left`).
- Effet : **5 blocs** autour : **320** + soulevés + **Armure Brisée ×2** ; une cible sous 30 % de PV est **étourdie 1,5 s**.
- Visuel : bris des blocs réels du sol, impact du jeu.

---

## 7. F. Arts du Tonnerre — libres (tablettes chez le Chef des bandits)

Dans l'œuvre : le Grand Doyen (ancien chef de bandits) maîtrise le **Doigt de Foudre** et le **Balayage du Dragon
Vent-Tonnerre** ; le héros utilise la **Foudre Pourpre Berserk** (renforce le corps à ses dépens), l'**Embrasement
Pourpre** et le **Phénix du Tonnerre Dévoreur de Ciel**.

**F1. Doigt du Tonnerre** — ACTIVE · Foudre · **Uncommon** (60 / 30 s) · une main libre · niv. 50
- Déroulé : **0 s** index pointé (`Gestes/DoigtTendu`, 0,2 s) ; **0,2 s** éclair instantané.
- Effet : cible à **20 blocs** : **120** + **Vulnérable à la foudre** 15 s.

**F2. Balayage du Dragon-Tempête** — ACTIVE · Foudre · **Rare** (120 / 60 s) · toute arme · niv. 140
- Déroulé : **0 s** tour complet sur soi, arme ou bras tendu (`Spear/Spin_Swing_Left_Heavy`).
- Effet : **5 blocs** autour : **180** + projetés + **Ralenti ×1**.
- Visuel : arcs électriques du jeu sur l'arme pendant le tour.

**F3. Embrasement Pourpre** — ACTIVE · Foudre · **Rare** (120 / 60 s) · toute arme · niv. 180
- Déroulé : **0 s** la main droite ramène une boule d'éclair violette au niveau de l'épaule puis la lance
  (`Spellbook/Cast_Hurl`).
- Effet : projectile 20 blocs, explosion à **3 blocs** : **160** + **Ralenti ×1**.

**F4. Foudre Pourpre** — BASCULE · Foudre · **Epic** (coût **1,5 % des PV par seconde**) · toute arme · niv. 200
- Allumage : poings serrés le long du corps, tête baissée (`Sword/Cast_Enrage`) ; petites étincelles violettes **sur les
  avant-bras** seulement.
- Allumée : **+20 %** de dégâts, **+25 %** de vitesse de déplacement, chaque coup met **Vulnérable à la foudre**.
  Se coupe seule sous 20 % de PV.

**F5. Phénix Dévoreur de Ciel** — ACTIVE · Foudre · **Unique** (600 / 180 s) · toute arme · niv. 450
- Déroulé : **0 s** accroupi, une main au sol (0,3 s) ; **0,3 s** le corps **disparaît** et file en éclair sur
  **15 blocs** en ligne (`Dash_Forward`, modèle caché 0,5 s, intouchable) ; **0,8 s** il réapparaît au bout, debout.
- Effet : **450** à chaque ennemi traversé + **Vulnérable à la foudre**.
- Visuel : traînée violette au sol le long de la ligne, pas de lumière autour du joueur.

---

## 8. G. Arts de l'Âme et H. Pas et formations

### G. Arts de l'Âme — libres, sauf 2 Kage
Dans l'œuvre : la **Main Fantôme** et le **Sceau du Visage Démoniaque** de la vallée des enfers (attaque d'âme
« impossible à parer ») ; l'**Art des Deux Âmes** (former une seconde âme) ; la **méthode des Myriades de Souffles**
(transmettre des informations sur une grande distance) ; la **Flamme Azur Primordiale** (protège l'âme, **fait fuir les
bêtes spirituelles**).

**G0. Art des Deux Âmes** — PASSIVE · 3 rangs · niv. 250 · Où : boss de faille C
- Rang 1 : Peur et Aveuglé **−20 %** de durée ; rang 2 : **−35 %** ; rang 3 : une fois toutes les 15 min, un Silence ou
  une Peur reçus sont **annulés**.

**G1. Réseau des Myriades de Souffles** — PASSIVE · 1 rang · niv. 200 · **Clan Kage**
- Les ennemis que vous repérez (Sens martial, Ombre de Sang) sont **aussi marqués pour votre groupe** à 40 blocs.

**G2. Flamme Azur Primordiale** — PASSIVE · 3 rangs · niv. 300 · Où : boss mondial (rare)
- Rang 1 : Esprit Embrumé **−30 %** de durée ; rang 2 : les **animaux sauvages** non-boss n'attaquent plus en premier ;
  rang 3 : les **Alphas** non plus.

**G3. Main Fantôme** — ACTIVE · Ténèbres · **Rare** (120 / 60 s) · une main libre · niv. 150
- Déroulé : **0 s** bras tendu, doigts écartés (`Spellbook/Cast_Push`) ; une main spectrale saisit la cible à
  **12 blocs** ; **0,4 s** le bras tire en arrière (`Unarmed/Hook_Left`).
- Effet : cible **tirée à 2 blocs** du lanceur, **120** + **Désarmée 1 s**.

**G4. Sceau du Visage Démoniaque** — ACTIVE · Ténèbres · **Unique** (600 / 180 s) · toute arme · niv. 420 · **Clan Kage**
- Déroulé : **0 s** la main gauche passe devant le visage du lanceur comme pour retirer un masque (`Gestes/Oeil`, main
  gauche) ; **0,4 s** la main se tend vers la cible.
- Effet : cible à **15 blocs** : **520** qui passent la garde, l'esquive auto et les boucliers + **Malédiction du Silence
  3 s** + **Esprit Embrumé ×2**.
- Visuel : un masque d'ombre apparaît 0,5 s devant le visage de la cible puis se brise.

### H. Pas et formations — libres, sauf 2 Hanazakura
**H1. Pas des Mille Reflets** — ACTIVE · Air · **Rare** (120 / 60 s) · toute arme · niv. 120 · **Clan Hanazakura**
- Déroulé : **0 s** pas chassé dans la direction de la marche (`Dash_Left` / `Dash_Right` / `Dash_Backward`), 6 blocs ;
  2 reflets restent là où il est passé.
- Effet : reflets (hologrammes d'EsquiveDash) **4 s**, 1 PV, qui attirent les monstres ; le prochain coup dans les 3 s
  fait **+40 %**.

**H2. Voile des Fleurs Flottantes** — ACTIVE · Lumière · **Epic** (300 / 120 s) · toute arme · niv. 220 · **Clan Hanazakura**
- Déroulé : **0 s** le lanceur tourne lentement sur lui-même, bras ouverts (`Sword/Cast_Enchant`, 0,8 s).
- Effet : zone de **8 blocs** autour de lui, **8 s** : alliés **+2 % de PV/s**, Saignement et poisons retirés en entrant ;
  un ennemi qui y entre est **Aveuglé 2 s** (une fois).
- Visuel : pétales roses qui tombent (feuilles du jeu teintées).

**H3. Formation des Quatre Points Cardinaux** — ACTIVE · Combat · **Epic** (300 / 120 s) · toute arme · niv. 300
- Dans l'œuvre : quatre frères se placent aux quatre points cardinaux, chacun profite des forces des autres
  (« +3 couches de puissance »).
- Déroulé : **0 s** salut, poing contre paume (`Taunt/Sword_Front`).
- Effet : seulement si **4 membres du groupe** sont à 12 blocs ou moins : **15 s** de **+15 %** à toutes les stats pour
  les quatre. Sinon rien, et pas de recharge.

### Techniques réservées aux PNJ
| Technique | PNJ | Effet |
|---|---|---|
| Formation des Quatre Cœurs | les 4 Frères Masqués (repaire des bandits) | tant que les 4 vivent, chacun +30 % ; un tué = les autres +20 % |
| Verrou Yin-Yang | les 2 Gardiens du sanctuaire | à deux : joueur figé 2 s ; seul, impossible |
| Doigt du Tonnerre, Balayage du Dragon-Tempête | Chef des bandits | comme F1 et F2 |

---

## 9. Consommables (44)

Les pilules existent déjà (`PILLS` dans `scripts/ateliers/gen_recettes.py`, atelier d'Alchimie). Les herbes et trésors
se **mangent crus** (effet faible) **ou** servent d'**ingrédient** (effet fort dans une pilule). Plus l'herbe est **vieille**,
plus elle est rare : 100 ans = Rare, 500 ans = Épique, 1 000 ans = Unique, 10 000 ans = Légendaire.
Prix de repère du mod : Pilule de Rage 300, Pilule de Force vitale 2 500, Onguent du Dragon d'Or 20 000.

### 9.1 Pilules de soin et de combat (v2, inchangées)
| # | Pilule | Qualité | Effet | Prix |
|---|---|---|---|---|
| P1 | Pilule du Dragon Yang | Commun | +15 % de vie en 5 s et +10 % de mana | 50 |
| P2 | Pilule du Sang Ailé | Commun | +30 % d'endurance, saut +20 % pendant 60 s | 60 |
| P3 | Pilule du Retour du Yang | Rare | 3 % de vie/s pendant 10 s, coupée au premier coup reçu | 350 |
| P4 | Pilule Yang | Rare | retire Gel et Vulnérable au froid ; immunité au Gel et +20 % de dégâts de feu 2 min | 400 |
| P5 | Pilule du Sang Sauvage | Épique | 30 s : +30 % de vitesse d'attaque, +15 % de dégâts, puis Épuisé ×2 | 900 |
| P6 | Pilule de l'Esprit Originel | Épique | rend 60 % de mana, puis régénération de mana ×2 pendant 30 s | 1 200 |
| P7 | Pilule du Retour de l'Âme | Épique | retire Peur, Aveuglé, Embrumé, Silence, Oubli ; immunité à la Peur 60 s | 1 500 |
| P8 | Pilule de l'Atteinte du Ciel | Unique | retire Méridiens scellés, Armure Brisée, Saignement, Affaibli, Épuisé ; 40 % de vie en 4 s ; +200 XP martiale | 6 000 |
| P9 | Pilule de l'Âme Naissante | Légendaire | retire **toutes** les malédictions (Sceau de Mort compris) ; immunité aux malédictions 10 min | 12 000 |

### 9.2 Pilules de percée (v2, inchangées)
Une seule par **24 h réelles** (toxicité) ; la deuxième ne donne rien et met **Mana Fêlé 20 min**.
| # | Pilule | Qualité | Effet | Prix |
|---|---|---|---|---|
| P10 | Pilule de Fondation | Rare | +2 % de l'XP du palier martial (Apprenti à Expert) | 500 |
| P11 | Pilule de Trempe des Os | Épique | +2 % (Maître à Saint) ; immunité aux poisons 10 min | 2 000 |
| P12 | Pilule de Condensation de l'Âme | Unique | +2 % (Maître Suprême, Dieu Martial) | 8 000 |

### 9.3 Nouvelles pilules (6)
| # | Pilule | Qualité | Effet | Ingrédients | Prix |
|---|---|---|---|---|---|
| P13 | Pilule Yin | Rare | retire Vulnérable au feu ; −30 % de dégâts de feu 3 min ; rend 10 % de vie | Lotus des Neiges, essence de glace, farine | 400 |
| P14 | Pilule de Dissimulation du Souffle | Épique | **30 min** : votre palier martial est caché (aucune posture de soumission imposée, les PNJ ne voient pas votre rang) ; coupée si vous lancez une technique Unique ou Légendaire | Champignon Yin, essence du vide, farine | 2 500 |
| P15 | Pilule d'Éveil des Méridiens | Épique | **10 min** : les techniques coûtent **15 %** de mana en moins | Ginseng de 100 ans, Fruit de l'Esprit Rouge | 1 800 |
| P16 | Pilule du Sang de Dragon | Unique | **10 min** : +15 % de PV max et +10 % de dégâts | Herbe Sang-de-Dragon ×2, Ginseng de 500 ans, flamme spirituelle | 7 000 |
| P17 | Pilule de Purification de la Moelle | Légendaire | **rembourse** tous les points de talent et de caractéristiques (une fois par semaine réelle) | Lait de Pierre Spirituelle, Racine de jade Bodhi, Lotus Doré | 30 000 |
| P18 | Pilule du Phénix Renaissant | Légendaire | portée sur soi : à votre prochaine mort dans l'heure, vous vous relevez sur place avec 30 % de PV (consommée) ; pas en duel ni en faille | Fleur de l'Autre Rive, Sang de Dragon d'Or, flamme Légendaire | 25 000 |

### 9.4 Herbes et racines (11)
| # | Herbe | Qualité | Mangée crue | Où la trouver | Prix |
|---|---|---|---|---|---|
| N1 | Ginseng de 100 ans | Rare | +20 % de vie en 10 s | forêts tempérées, sous les grands arbres (rare, 1 par chunk au plus) | 300 |
| N2 | Ginseng de 500 ans | Épique | +35 % de vie en 10 s, +10 % d'endurance | forêts anciennes, butin d'Alphas | 1 500 |
| N3 | **Ginseng millénaire** | Unique | **une fois par personnage** : **+2 % de PV max permanents** ; ensuite : vie entièrement rendue | boss de faille D, coffres légendaires | 9 000 |
| N4 | **Ginseng de 10 000 ans** | Légendaire | **une fois par personnage** : **+5 % de PV max et +5 % d'endurance max permanents** ; ensuite : vie, mana et endurance rendus | boss mondiaux (5 %) | 40 000 |
| N5 | Lingzhi Pourpre | Épique | retire **une malédiction** au hasard (pas le Sceau de Mort) | troncs morts des marais | 2 000 |
| N6 | Lotus des Neiges | Épique | immunité au Gel 10 min | sommets enneigés (au-dessus de y 180) | 1 800 |
| N7 | Herbe Sang-de-Dragon | Rare | +15 % de dégâts de feu 5 min | déserts et volcans | 450 |
| N8 | Fleur de l'Autre Rive | Unique | voit les **invisibles** 60 s, mais −10 % de PV | cimetières et failles, la nuit | 6 000 |
| N9 | Fruit de l'Esprit Rouge | Rare | rend 50 % de mana | arbres fruitiers rares, butin de singes/animaux | 350 |
| N10 | Champignon Yin des Neuf Ombres | Épique | les monstres vous **perdent de vue** 30 s, puis Esprit Embrumé ×1 | grottes profondes (sous y 20) | 2 200 |
| N11 | Graine de Lotus Doré | Légendaire | débloque le **rang 10** caché du Corps du Tyran Impérial (C0) | Tombeau des Dragons (boss) | 35 000 |

### 9.5 Trésors de bêtes et minéraux (6)
| # | Objet | Qualité | Usage | Où | Prix |
|---|---|---|---|---|---|
| N12 | Noyau de bête (5 tailles) | Commun → Légendaire selon les étoiles du monstre | écrasé dans la main : **+XP martiale** (10 à 500) ; vendable au Comptoir | monstres étoilés, Alphas | 20 → 20 000 |
| N13 | **Sang de Dragon d'Or** | Légendaire | ingrédient de P16, P18 et de la Transformation de l'Ancêtre Dragon (C7 : il faut en boire un pour apprendre la technique) | Kokuō-Ryū, boss dragons | 30 000 |
| N14 | **Écaille Inversée** | Légendaire | consommée : apprend la passive **Armure d'Écailles du Dragon** (C1), +1 rang par écaille (3 au plus) | 1 par boss dragon et par mois réel | invendable |
| N15 | Lait de Pierre Spirituelle | Épique | rend **100 %** de mana et d'endurance, retire Épuisé | gisements de pierre profonde (bloc rare qui suinte) | 2 500 |
| N16 | Pierre spirituelle basse / moyenne / haute | Commun / Rare / Épique | ingrédient de pilules et carburant de formations | butin d'Alphas, failles, coffres | 30 / 300 / 3 000 |
| N17 | **Flamme spirituelle** (4 sortes) | Rare → Légendaire | ingrédient de P5 à P9 et P16 à P18 ; posée dans l'établi d'Alchimie : **+25 %** de chance de rareté par lot pendant 1 h | Alphas : serpents (Rare), oiseaux d'eau (Épique), rapaces (Unique), boss mondiaux (Légendaire) | 800 → 40 000 |

### 9.6 Liquides, encens et talismans (8)
| # | Objet | Qualité | Usage | Où | Prix |
|---|---|---|---|---|---|
| N18 | Rosée de Lune | Rare | Méditation **×1,5** pendant 10 min | cueillie la nuit sur les fleurs blanches | 300 |
| N19 | Vin des Cent Fruits | Rare | +10 % de Force 10 min, mais −10 % de chance de critique (ivresse) | Maison de thé Luo, Cuisine | 250 |
| N20 | Encens Apaise-l'Esprit / Encens du Lotus | Commun / Rare | posé au sol : la Méditation des joueurs à 4 blocs rapporte **×1,5** / **×2** pendant 10 min | Herboriste Luo, Alchimie | 80 / 600 |
| N21 | Talisman de Garde | Rare | 5 min : le premier coup reçu est absorbé jusqu'à **15 %** des PV max | Arcaniste | 500 |
| N22 | Jade de Fuite | Épique | **brisé** : 3 s d'incantation (coupée par un coup), puis téléporté à votre Cercle d'Ancrage ou à votre point de réapparition | Comptoir, marché noir | 3 000 |
| N23 | Poudre des Cinq Venins | Rare | **lancée** : nuage de 3 blocs, **Ralenti ×3** 8 s + poison | marché noir, Alchimie | 600 |
| N24 | **Pilule du Souffle du Dragon** | Légendaire | **lancée** : explosion de 8 blocs, **900** de feu + brûlure 5 s, terrain restauré | trésor du Patriarche Luo (1 par mois réel), Kokuō-Ryū 2 % | invendable |
| N25 | **Ver du Serment** | Unique | sur un PNJ humanoïde **non-boss sous 20 % de PV** : il cesse le combat et devient **garde lié** ; jamais sur un joueur | marché noir | 25 000 |

### 9.7 Autres (v2)
- **Racine de jade Bodhi** (Légendaire, 15 000) : ingrédient de P8, P9, P17 ; 1er prix du concours d'alchimie.
- **Tablette de jade** : apparence des manuels de toutes les techniques ci-dessus.

---

## 10. À trancher

1. Les **8 écoles** et les **48 techniques** : lesquelles garder, retirer, déplacer vers un clan ?
2. Les techniques **libres** : il suffit du niveau (proposé), ou il faut aussi être dans la **voie martiale** ?
3. **Méthodes de cultivation** exclusives (une seule parmi A0, B0, C0) : oui / non ?
4. Les arts de sang et de foudre qui **paient en PV** : d'accord ?
5. Herbes à **cueillir dans le monde** (il faut les ajouter au générateur) ou seulement en **butin** ?
6. Bonus **permanents** des ginsengs millénaire et de 10 000 ans : d'accord ?
7. Par quoi commencer : une école complète (je propose le **Dragon d'Or**, lié au Dieu-Dragon des Luo) ou les consommables ?
