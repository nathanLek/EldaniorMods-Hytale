# Techniques martiales tirées d'autres manhwa (proposition, 2026-12-20)

> **Statut : proposition, rien n'est codé.** À valider ligne par ligne avant création.
> Règles appliquées :
> - ce sont des **techniques martiales** (manuels `Eldanior_Manuel_Luo_*`, ouvertes aux 8 classes de la voie martiale), jamais de famille ni de clan ;
> - aucun nom repris des œuvres ;
> - aucune transformation, avatar ni invocation ;
> - les effets restent réalistes : ruban de lame, impacts et poussière vanilla, pas d'anneau qui grandit ni de colonne de lumière.
>
> Les techniques sont classées dans les 4 sortes existantes. Une 5ᵉ sorte est proposée en § 5.

## Œuvres étudiées (inspiration seulement)

| Œuvre | Ce qui en est tiré |
|---|---|
| Return of the Mount Hua Sect | épée florale à 24 traits, la « floraison » qui éclate, pas furtifs au parfum caché, respiration de l'aube violette |
| Absolute Sword Sense | estoc à énergie concentrée sur la pointe, contre explosif, épée sans forme, épée du vide à 3 formes (lune/ciel/terre), chute d'étoile |
| Nano Machine | pas du dieu du vent (course), formations de la lame |
| The Breaker | pas fantômes, frappe du tigre féroce, paume à distance, points de pression |
| Legend of the Northern Blade | art intérieur des dix mille ombres qui se rassemblent |
| Gosu (Yongbi) | Ki dans un simple vêtement qui devient une armure, lance noire |

Sources : [Mount Hua ch. 110](https://roliascan.com/read/return-of-the-mount-hua-sect-novel-novel/ch110-433160/), [Absolute Sword Sense Wiki](https://absolute-sword-sense.fandom.com/wiki/Moonless_Void_Sword), [Bloodless Focused Strike](https://absolute-sword-sense.fandom.com/wiki/Bloodless_Focused_Strike), [Nano Mashine Wiki](https://nano-mashine.fandom.com/wiki/Martial_Arts), [The Breaker Wiki](https://thebreaker.fandom.com/wiki/Fierce_Tiger_Strike), [Northern Blade (Comic Vine)](https://comicvine.gamespot.com/forums/gen-discussion-1/northern-blade-jin-mu-won-respect-thread-heavy-wor-2156617/?page=1), [Gosuverse Wiki](https://gosuverse.fandom.com/wiki/Black_Lancer_Techniques).

**Légende :**
- **A** : active (touche), **B** : bascule (activée puis désactivée, coûte du Ki par seconde), **P** : passive (sans particules, notification en bas à droite) ;
- Niv. : niveau de personnage requis pour lire le manuel.

---

## 1. Techniques de déplacement (8)

| # | Nom proposé | Type | Rareté | Niv. | Mouvement et animation | Effet |
|---|---|---|---|---|---|---|
| D1 | **Pas du Vent Divin** | B | Rare | 60 | course penchée en avant, pieds qui effleurent le sol, poussière vanilla à chaque appui | +35 % de vitesse, saut +1 bloc ; 4 Ki/s ; coupé si on frappe |
| D2 | **Pas de l'Hirondelle** | B | Uncommon | 30 | appui sur l'air : second saut en vol, petit nuage de poussière sous les pieds | double saut, puis triple au Niv. 150 ; 6 Ki par saut supplémentaire |
| D3 | **Glissement des Ombres Convergentes** | A | Epic | 220 | silhouette basse qui file au ras du sol vers la cible visée (8 blocs max), arrêt dans son dos | téléporte derrière la cible ; prochain coup dans les 2 s : ×1,6 et ignore la garde |
| D4 | **Pas du Parfum Caché** | A | Rare | 110 | saut arrière de 4 blocs, retombée accroupie | invisible 2,5 s (Elda_InvisTotal), aura et plaque masquées ; la 1ʳᵉ frappe annule l'effet |
| D5 | **Pas des Neuf Palais** | A | Uncommon | 45 | pas latéral sec (gauche ou droite selon la touche de déplacement), 3 charges | 0,3 s d'invulnérabilité par pas ; 3 charges qui se rechargent chacune en 4 s |
| D6 | **Chute de la Plume** | P | Uncommon | 25 | aucune | −50 / −75 / −100 % de dégâts de chute selon le rang |
| D7 | **Bond du Tigre** | A | Rare | 90 | charge accroupie (jusqu'à 1 s), puis bond en arc de 6 à 12 blocs selon la charge, atterrissage avec impact au sol | dégâts de zone de 2 blocs à l'atterrissage + recul ; annule les dégâts de chute du bond |
| D8 | **Course Murale** | B | Epic | 180 | face à un mur, course verticale (3 s max) puis saut arrière | grimpe un mur en courant ; **faisabilité à vérifier** (vitesse verticale tant qu'un bloc plein est devant) |

## 2. Techniques d'épée (9)

| # | Nom proposé | Type | Rareté | Niv. | Mouvement et animation | Effet |
|---|---|---|---|---|---|---|
| E1 | **Vingt-Quatre Pétales** | A | Epic | 240 | rafale d'estocs très rapides en éventail (cône de 60°, 4 blocs), rubans de lame rose pâle, 2 s | 24 coups de 0,25× l'arme ; chaque coup applique Saignement 1 |
| E2 | **Floraison** | B | Rare | 130 | aucune posture ; à la 4ᵉ touche, la lame « éclate » : impact et étincelles vanilla | toutes les 4 touches, le coup suivant fait +80 % et touche à 2 blocs autour de la cible |
| E3 | **Pointe Concentrée** | A | Rare | 100 | recul du bras, charge 0,6 s (lame qui vibre), estoc en fente vers l'avant | ligne de 6 blocs, ignore 50 % de la défense, traverse les boucliers |
| E4 | **Contre Explosif** | A | Epic | 200 | garde haute 0,8 s ; si on est touché, riposte en coup diagonal violent | annule le coup reçu et renvoie ×2,2 l'arme + recul ; sinon recharge réduite de moitié. Peut passer par le geste garde + clic (Guard_Bash) |
| E5 | **Épée sans Forme** | B | Unique | 400 | aucune posture fixe : les coups partent selon des angles variés (alterne les animations de l'arme) | 6 s : les coups ne peuvent pas être parés et ignorent la garde des PNJ ; 25 % de chances de frapper deux fois |
| E6 | **Trois Lunes du Vide** | A | Epic | 280 | incantation en 3 étapes (cast.steps), une par appui : **Lune** = grand arc horizontal à 5 blocs ; **Ciel** = coup montant qui projette en l'air ; **Terre** = coup plongeant qui fend le sol en ligne | 3 frappes enchaînables en 4 s ; la 3ᵉ fait ×2 aux cibles projetées en l'air |
| E7 | **Chute de l'Étoile** | A | Rare | 150 | saut de 3 blocs, lame levée, coup vertical plongeant, poussière et éclats au sol | zone de 3 blocs, ×1,8 au centre ; étourdit 1 s |
| E8 | **Dégainé Éclair** | A | Rare | 120 | main sur la poignée (épée au fourreau ou en main), ruée de 6 blocs, coup horizontal au passage | touche tout sur la ligne ; ×1,5 s'il est lancé hors combat (attaque surprise) |
| E9 | **Tourbillon d'Acier** | A | Uncommon | 50 | rotation sur soi-même pendant 2 s, lame tendue, ruban circulaire de la lame (pas d'anneau d'énergie) | dégâts autour de soi (2,5 blocs) 4 fois ; déplacement possible à 50 % de vitesse |

## 3. Techniques de Ki (7)

| # | Nom proposé | Type | Rareté | Niv. | Mouvement et animation | Effet |
|---|---|---|---|---|---|---|
| K1 | **Respiration de l'Aube Violette** | A | Rare | 80 | assis en tailleur 4 s (animation de méditation), souffle visible (légère vapeur vanilla) | +60 % du Ki max rendu sur 4 s ; interrompu si on est touché |
| K2 | **Point de Pression** | A | Rare | 140 | deux doigts tendus, piqué rapide au torse de la cible (mêlée) | immobilise 2 s (joueur 1 s) ; sur un boss : −30 % de vitesse 3 s |
| K3 | **Dispersion du Ki** | A | Epic | 260 | paume ouverte frappée à plat sur la cible, onde de choc discrète | vide 40 % du Ki ou du mana de la cible et coupe ses bascules actives |
| K4 | **Transmission du Souffle** | A | Uncommon | 40 | paume posée dans le dos d'un allié (3 blocs), 1,5 s | donne 30 % de son Ki à l'allié et lui rend 10 % de ses PV ; ouvre un rôle de soutien |
| K5 | **Dix Mille Ombres** | B | Unique | 420 | aucune posture ; à la libération, enchaînement de frappes très rapides | chaque esquive (auto ou pas) ou parade réussie stocke 1 ombre (10 max) ; relancer la touche les libère : 1 frappe par ombre (0,6× l'arme chacune) |
| K6 | **Sens du Ki** | B | Rare | 160 | yeux plissés, aucune particule | détecte les entités dans 20 blocs, invisibles et furtifs compris (surbrillance ou marqueur) ; **faisabilité à vérifier** côté client |
| K7 | **Paume à Distance** | A | Rare | 70 | paume poussée vers l'avant, déplacement d'air (poussière soulevée en ligne) | frappe à 8 blocs sans projectile visible, gros recul ; à comparer avec Paume du Dragon Revenant (doublon possible) |

## 4. Techniques de renforcement (6)

| # | Nom proposé | Type | Rareté | Niv. | Mouvement et animation | Effet |
|---|---|---|---|---|---|---|
| R1 | **Vêtement Imprégné** | B | Epic | 230 | aucune posture ; le tissu porté se raidit (léger frémissement de poussière) | les pièces en tissu ou légères comptent comme armure lourde (défense ×2,5) ; 3 Ki/s |
| R2 | **Bouclier de Souffle** | A | Rare | 120 | bras croisés devant soi, voile translucide très discret contre le corps | absorbe des dégâts égaux à 25 % du Ki max pendant 6 s ; à distinguer des Écailles d'Or (qui réduisent, celui-ci absorbe) |
| R3 | **Poids de la Montagne** | A | Rare | 100 | posture basse ancrée, pieds écartés, 4 s, poussière au sol à l'activation | immunité au recul et à l'étourdissement, renvoie 30 % des dégâts de mêlée ; vitesse −70 % |
| R4 | **Os de Diamant** | P | Rare | 150 | aucune | +4 / +8 / +12 % de PV max selon le rang (série de passifs martiaux) |
| R5 | **Souffle du Dernier Rempart** | P | Epic | 250 | aucune | sous 25 % de PV, régénération du Ki ×2 et −15 % de dégâts reçus (une fois par 60 s) |
| R6 | **Peau de Bronze** | B | Uncommon | 55 | aucune | immunité au saignement et à la rupture d'armure, −10 % de dégâts physiques ; 2 Ki/s |

---

## 5. Sortes à ajouter (dis-moi lesquelles tu veux)

Tu m'as demandé de te signaler ce qui manque dans « déplacement, épée, Ki, renforcement ». Les manhwa d'arts martiaux ont aussi :

1. **Mains nues (poings, paumes, pieds, doigts)**. C'est la plus grosse catégorie dans ces œuvres. Une bonne partie des 35 techniques existantes en relève déjà (Griffe du Dragon Spectral, Doigt de la Mort, Poing et Pied du Qilin, Doigt du Tonnerre, Paume de l'Ombre Sanglante…) alors qu'elles sont classées en « Ki ». Si tu valides cette sorte, je les reclasse. Propositions nouvelles :
   - **Frappe du Tigre Féroce** (A, Rare, Niv. 90) : poing chargé 0,8 s, coup en avant avec Ki, gros recul, brise la garde ;
   - **Cent Poings** (A, Uncommon, Niv. 35) : rafale de coups de poing 1,5 s face à soi ;
   - **Paume à Distance** (K7) passerait ici.
2. **Armes d'hast (lance)**. Dans Gosu, la lance a ses propres arts. Exemple : **Percée de la Lance Noire** (estoc qui traverse 3 cibles en ligne). C'est à prévoir seulement si on garde une famille d'armes « lance » côté martial.
3. **Arts intérieurs (méthodes de cultivation)**. Ce sont des respirations qui améliorent le Ki et la méditation (K1 en est une). Le plan Magic Emperor avait prévu une exclusivité « une méthode à la fois », qui n'est pas encore faite. On peut les ranger dans Ki : je ne crée pas de sorte en plus sans ton accord.

## 6. Doublons possibles avec les 35 existantes

- D5 (Pas des Neuf Palais) et **Pas des Mille Reflets** : à garder seulement si Mille Reflets laisse des images rémanentes sans invulnérabilité. Sinon je retire D5.
- K7 (Paume à Distance) et **Paume du Dragon Revenant** : je vérifie le code avant de créer.
- R2 (Bouclier de Souffle) et **Écailles d'Or** : réduction ou absorption, à confirmer.
- J'ai écarté d'office :
  - un second cri qui étourdit (Hurlement existe déjà) ;
  - une seconde lame de Ki (Ki d'Épée existe déjà) ;
  - les « six formations de la lame », trop proches des Neuf Formes du Fleuve.

## 7. Ensuite

Une fois validées, les techniques passent par `scripts/runes/familles/arts.py` (fonction `T(niveau, sorte, …)`), puis :
- `rune_tool.py new` ;
- Java dans `spells/` ;
- manuels `Eldanior_Manuel_Luo_*` via gen_voie_martiale_objets.py ;
- prix dans prix.json ;
- les passifs D6, R4 et R5 dans `scripts/passifs/conception.py`.
