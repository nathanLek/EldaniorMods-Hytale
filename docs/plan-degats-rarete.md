# Dégâts fixés par la rareté : analyse et proposition (2026-12-21)

Demande de l'utilisateur (2026-12-20 et 2026-12-21) :
- les compétences ET les armes font des dégâts de base fixés par leur seule rareté (Commun = 1, Rare = 2… Divin = 10) ;
- ce sont les stats qui font monter les dégâts (Force pour le physique et le martial, Intelligence pour la magie) ;
- seuls les dégâts directs suivent ce barème (coup d'épée, coup de la technique) ; les dégâts de feu, d'explosion, d'effets et de statuts ne changent pas.

Rien n'est codé. Ce document dit ce qui est cohérent avec le mod tel qu'il est, ce qui ne l'est pas, et ce qui est réaliste.

## 1. Comment le mod calcule les dégâts aujourd'hui (lu dans le code)

| Élément | Ce que fait le code | Fichier |
|---|---|---|
| Force | +0,5 % de dégâts par point, en **multiplicateur** de la valeur de base, sans plafond | StatConfig.STRENGTH_DAMAGE, CombatStatsSystem |
| Force et sorts | La Force s'applique à **tous** les dégâts d'un joueur : armes, techniques martiales **et magie** | CombatStatsSystem.applyOffensiveStats |
| Intelligence | Donne **seulement du mana** (3,33 par point) et sa régénération. **Aucun bonus de dégâts magiques** | StatConfig.INTELLIGENCE |
| Points | 3 points de stats par niveau, niveau max 999 (≈ 3 000 points) | SetLevelCommand, PlayerLevelData |
| Monstres | PV = PV de base + 7 par niveau (niv. 100 ≈ 760 PV, niv. 999 ≈ 7 050) ; dégâts + 0,5 par niveau | MobsWorldConfig |
| Par-dessus | critique ×2, passifs, titre, aura, Ki de l'Épée, armes divines, statuts : tous multiplient | CombatStatsSystem |
| Armes du mod | déjà un multiple du fer vanilla selon la rareté : Commune ×0,8-1,1 · Rare ×1,4 · Épique ×2 · Unique ×2,8 · Légendaire ×3,8 · Mythique ×5 | weapon_catalog.py |
| Armes vanilla | épée de cuivre (Commune) 8 · fer (Peu commune) 10 · adamantite (Rare) 14 · mithril (Épique) 18 par coup léger | Assets.zip |
| Runes | fourchettes de 40-80 (Commune) à 1 000+ (Divin) en dégâts bruts ; 357 runes, 142 fichiers de sorts, environ 260 appels de dégâts | rarity-balance.md, spells/ |

## 2. Ce qui est cohérent, et ce qui ne l'est pas

**Cohérent : le principe.** Puisque la Force multiplie la valeur de base, une compétence à gros chiffres en dur est multipliée elle aussi et écrase tout. Fixer la base par la rareté est la bonne approche. Les armes du mod suivent déjà cette logique (multiple du fer vanilla) : il suffit d'en changer l'échelle.

**Problème 1. « 1 » ne peut pas être 1 point de dégâts.**
- Un monstre de niveau 1 a environ 68 PV : avec 1 de dégâts, il faudrait 68 coups.
- Au niveau 999, même 3 000 points de Force (×16) ne donnent que 16 de dégâts contre 7 050 PV.
- **Il faut donc lire le barème comme un coefficient** : 1 = un coup de référence.

**Problème 2. L'Intelligence ne fait rien pour les dégâts.**
- Un mage qui met ses points en Intelligence ne gagne que du mana.
- Sa magie monte avec la Force, comme celle d'un guerrier.
- Il faut ajouter un bonus de dégâts magiques à l'Intelligence et retirer la Force des sorts de magie.

**Problème 3. Les recharges et coûts deviennent démesurés.**
- Une rune Divine coûte 3 000 mana et se recharge en 500 s.
- Avec le barème, elle ferait 10 coups de référence par cible. C'est à peine plus que 10 coups d'épée, pour 8 minutes d'attente : plus personne ne l'utiliserait.
- Les coûts et recharges sont calibrés sur les anciens dégâts. Il faut les revoir en même temps.

**Problème 4. Les explosions gardées telles quelles domineraient.**
- Exemple, le Phénix : aujourd'hui 450 au passage, 250 d'explosion et 40 de brûlure.
- Avec le barème (Unique = 4), le passage tombe vers 40, mais l'explosion reste à 250 : six fois le coup direct.
- La compétence garderait l'essentiel de sa puissance par son explosion. Le même cas se pose pour les ondes de choc et les éruptions de nombreuses runes.

**Problème 5. Les armes vanilla restent hors barème.**
- L'épée de mithril vanilla (Épique) garde ses 18 alors qu'une épée Épique du mod passerait à 30.
- Il faut soit corriger les armes vanilla, soit appliquer le coefficient dans le code.

**Problème 6. Les PNJ qui lancent des runes deviennent faibles.**
- Concerne les gardes mages et les boss qui lancent des runes.
- Leurs sorts reçoivent seulement +0,5 par niveau (+0,05 pour les PNJ de poste).
- Avec des bases basses, il faudra peut-être leur propre coefficient.

## 3. Proposition réaliste

### 3.1 Barème (coefficient de rareté)

| Commun | Peu commune | Rare | Épique | Unique | Légendaire | Divin |
|---|---|---|---|---|---|---|
| 1 | 1,5 | 2 | 3 | 4 | 6 | 10 |

Valeurs décidées : 1, 2 et 10. Les autres (1,5 ; 3 ; 4 ; 6) sont proposées, à valider.

### 3.2 Unité : « 1 » = le coup de l'épée de fer vanilla

- **Armes** : chaque famille garde la forme de ses attaques vanilla (coup léger, coup lourd, signature : dague rapide et faible, hache lente et forte). Toute la série est multipliée par le coefficient.
- **Exemple, l'épée** :

  | Rareté | Coup léger | Coup lourd |
  |---|---|---|
  | Commune | 10 | 18 |
  | Rare | 20 | 36 |
  | Légendaire | 60 | 108 |
  | Divine | 100 | 180 |

  Ça remplace les ×1,4 / ×2 / ×2,8 / ×3,8 / ×5 actuels de weapon_catalog.py. L'échelle est un peu plus forte en haut.
- **Compétences** : chaque coup direct sur une cible = coefficient × 10. Exemples :
  - Bourrasque (Commune) : 10 par cible au lieu de 40 ;
  - une Divine : 100 par cible au lieu de 1 000 et plus.

  Une compétence à plusieurs coups fait cette valeur à chaque coup.
- **Contrôle** :
  - Niveau 1, Commun, sans Force : 10 de dégâts contre un monstre de 68 PV, soit 7 coups (le simulateur actuel donne 5).
  - Niveau 999, Divin : 100 × 3,5 (profil équilibré, environ 500 de Force) = 350 au coup léger et 630 au coup lourd, contre 7 050 PV, soit 11 à 20 coups. C'est dans la cible du simulateur (20 coups aujourd'hui).
  - Un Guerrier, qui a plus de Force, tue plus vite.

### 3.3 Intelligence = dégâts magiques

- Ajouter un bonus de dégâts magiques : +0,5 % par point d'Intelligence, comme la Force.
- Il s'applique aux runes de magie seulement.
- La Force reste pour les armes et les techniques martiales, et ne s'applique plus aux runes de magie.
- Le code sait déjà distinguer une technique martiale (`ArtsMartiaux.is`) d'une rune de magie (`RuneSpellRuntime.inRune`).

### 3.4 Coûts et recharges à revoir en même temps

La puissance d'une compétence vient de sa mécanique (zone, nombre de cibles, nombre de coups, contrôle, mobilité), pas de ses chiffres. Ordre de grandeur proposé, à tester :

| | Commun | Peu commune | Rare | Épique | Unique | Légendaire | Divin |
|---|---|---|---|---|---|---|---|
| Recharge actuelle | 15 s | 30 s | 60 s | 120 s | 180 s | 300 s | 500 s |
| Recharge proposée | 6 s | 8 s | 12 s | 20 s | 30 s | 45 s | 90 s |
| Mana actuel | 25 | 60 | 120 | 300 | 600 | 1 200 | 3 000 |
| Mana proposé | 20 | 35 | 60 | 120 | 200 | 350 | 800 |

### 3.5 Explosions, feu, statuts : garder, mais encadrer

Ta règle est respectée : ces dégâts ne passent pas au barème. Mais pour éviter que l'explosion porte toute la compétence, je propose une limite : une explosion ou une onde ne dépasse pas 1,5 fois le coup direct de la compétence.
- Pour le Phénix (Unique) : 40 au passage, explosion limitée à 60, brûlure inchangée.
- Les brûlures, saignements, poisons et autres statuts restent tels quels.

### 3.6 Armes vanilla

Deux possibilités :
- **(a)** Régénérer leurs dégâts avec le même barème (comme le catalogue du mod). Simple et lisible, mais on touche aux fichiers vanilla.
- **(b)** Appliquer le coefficient de rareté dans le code au moment du coup : tout est corrigé d'un seul endroit, mais c'est moins visible dans les fichiers.

Je recommande **(a)** pour les épées, haches, etc. du jeu de base qu'on trouve dans le butin.

## 4. Ce que représente le travail

1. **Code central (petit)** :
   - coefficient de rareté et unité ;
   - bonus de l'Intelligence et retrait de la Force sur la magie ;
   - nouvelles recharges et coûts dans `rune_rules.json`, que rune_tool réécrit dans les 357 runes.
2. **Armes (moyen)** :
   - changer l'échelle de weapon_catalog.py et regénérer chaque famille ;
   - même chose pour les armes divines, les katanas Luo, les armes de famille et les armes vanilla du butin.
3. **Compétences (gros)** : environ 260 appels de dégâts dans 142 fichiers de sorts.
   - Remplacer chaque constante de coup direct par `coefficient × unité`, en gardant le nombre de coups.
   - Limiter les explosions à 1,5 fois le coup direct.
   - À faire par lots (techniques martiales d'abord, puis runes de magie type par type), avec compilation à chaque lot.
4. **Équilibrage** :
   - mettre à jour stats_sim.py (Intelligence, nouvelle unité) ;
   - mettre à jour rarity-balance.md et le skill rune-skills-system ;
   - tests en jeu avec `/es combat log`.

## 5. Décisions à prendre

1. Valider le barème : 1 ; 1,5 ; 2 ; 3 ; 4 ; 6 ; 10.
2. Valider l'unité « 1 = coup de l'épée de fer vanilla (10) ».
3. Valider l'Intelligence en bonus de dégâts magiques (+0,5 %/point) et la Force retirée de la magie.
4. Valider la baisse des recharges et des coûts (tableau 3.4) ou en proposer d'autres.
5. Explosions et ondes : limite à 1,5 fois le coup direct, ou vraiment inchangées ?
6. Armes vanilla : (a) régénérer ou (b) corriger dans le code.

## 6. Réalisé le 2026-12-21 (décisions : barème oui, 1 = coup de l'épée de fer, Intelligence = magie, coûts et recharges inchangés, zones plafonnées à 1,5, armes vanilla modifiées dans leurs fichiers)

### Compétences
- **`Degats.java`** :
  - contexte posé par RuneSpellRuntime autour du lancement, des ticks et des clics de chaque instance (rune ou arme tenue) ;
  - DIRECT = coefficient × 10 ; ZONE = min(valeur, 1,5 × coup direct) ; EFFET = inchangé ;
  - `rapport(x, base)` garde un bonus de mécanique (mort-vivant ×2, dans le dos ×1,5, cible gelée, tir lointain…).
- **330 coups triés** automatiquement (noms des constantes + valeur ≤ 25 = effet périodique), avec 40 cas revus à la main :
  - exécutions et parts de PV en effet ;
  - riposte et retour de bannissement en direct.
- **Table** : `RuneDegats.java`, générée depuis les fichiers des runes (rareté, Combat / Empire Luo / mot-clé Physical = Force).
- **AuraBlade** (dégâts dans son fichier) : 10 → 20 (Rare).
- **Non concernés** :
  - les sorts lancés par des PNJ (sans contexte : valeurs d'origine, ce qui évite le problème 6) ;
  - les invocations qui frappent avec leur propre IA ;
  - les passifs ;
  - les coups « imparables » des techniques sur un JOUEUR (Arts.unblockable retire les PV directement).

### Intelligence
- Stat `INTELLIGENCE_DAMAGE` : +0,5 % par point.
- Elle reçoit les mêmes bonus de « dégâts % » que la Force (talents, fabrication, titre).
- CombatStatsSystem l'utilise à la place de la Force pour les coups marqués magiques.

### Armes
- **`gen_degats_armes.py`** : 148 armes remises au barème (attaque = même attaque du fer vanilla de la famille × coefficient, forme des attaques gardée), dont 91 armes vanilla copiées dans le mod au même chemin.
  - Les armes vanilla gardées sont celles qui ont une recette ou figurent dans le butin du mod.
  - Les armes propres aux monstres sont inchangées.
- **Ignorées** (attaques sans équivalent en fer) : Masamune Céleste, Bâtons Ouas Ra et Ruyi Jingu Bang, Baguette de Circé, Fléau rouillé.
  - Également ignorés : les arcs vanilla en tant que flèches, les bâtons et baguettes du jeu (dégâts portés par leurs projectiles), les pistolets.
- **Attaques spéciales en Java** (armes divines, Tenryūmaru, Ryūkiri, Kinryū, Percée, mousquets…) : barème de la rareté de l'arme tenue au lancement.

### Vérifié
- Compilation sans warning.
- Simulateur (stats_sim.py, rareté de l'arme selon le niveau) : 5 coups pour tuer au niveau 1, 16-24 en milieu de jeu, 12 au niveau 999 (équilibré).

### À voir en jeu
- Dégâts réels avec `/es combat log`.
- Les mages qui montent l'Intelligence.
- Les explosions plafonnées.
- Les armes vanilla.

### Reste
- L'onglet Profil n'affiche pas encore le bonus de dégâts magiques.

## 7. Ajustement du 2026-12-21 (« c'est beaucoup », puis « fait les deux »)

### Unité 5 au lieu de 10
| Rareté | Commun | Peu commune | Rare | Épique | Unique | Légendaire | Divin |
|---|---|---|---|---|---|---|---|
| Coup direct (de base) | 5 | 7,5 | 10 | 15 | 20 | 30 | 50 |

- `Degats.UNITE` = 5 et `UNITE` = 0,5 dans gen_degats_armes.py : 153 armes recalculées.
  - Épée de cuivre (Commune) : 5. Épée de fer (Peu commune) : 8. Excalibur (Divine) : 50.

### PV des monstres : inchangés (annulé le 2026-12-21 à la demande de l'utilisateur)
- L'utilisateur n'a jamais demandé de toucher au multiplicateur des monstres.
- Les PV virtuels (× 0,5) ont été remis exactement comme avant.
- La règle d'écart de niveau adoucie est GARDÉE (proposition acceptée) : bonus ×1 → ×3 sur 300 niveaux d'avance, le monstre garde ses PV virtuels.
- À ne plus toucher sans demande explicite.
- Conséquence avec l'unité 5 (simulateur, profil équilibré) : 10 / 32 / 35 / 43 / 45 / 47 / 36 / 24 coups pour tuer un monstre de son niveau, soit le double de l'unité 10.

### Combat entre joueurs
- Coup léger Divin au niveau 999 : environ 50 × 3,5 = 175, soit environ 145 après défense, contre 350 PV : 3 coups (2 avec l'unité 10).

### À voir en jeu
- Les monstres sans niveau (sans PV virtuels) gardent leurs PV réels et prennent des coups deux fois plus faibles qu'avant la refonte.
