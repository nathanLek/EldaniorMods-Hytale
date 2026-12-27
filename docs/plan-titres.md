# Plan : refonte des titres et des succès

Rédigé le 2026-12-20 à partir de la demande « nous allons retravailler les titres ». **Codé le même jour** (§ 8) après
les réponses de l'utilisateur (§ 7). Ce document fait le constat (§ 1), détaille chaque idée et dit ce qui est faisable
(§ 2), ajoute des propositions (§ 3), donne le plan par étapes (§ 5), les décisions (§ 7) et l'état du code (§ 8).

Fichiers concernés : `titles/TitleManager.java`, `titles/definitions/*` (445 classes), `titles/models/*`,
`titles/systems/TitleCheckSystem.java`, `config/configs/StatConfig.java` (`getTotalPoints`),
`config/Player/PlayerLevelData.java` (`getTitleBonus`, `getActivePassiveEntries`),
`Leveling/systems/CombatStatsSystem.java` (effets), `gui/tabs/TitresTab.java`, `gui/tabs/ProfilTab.java`,
`scripts/system/gen_pages_ui.py` (bloc `>>> Titres`), `titles/nobility/PlayerNameplateSystem.java`.

---

## 1. Constat : les titres aujourd'hui

### 1.1 Les chiffres

- **481 titres** : 445 classes Java (une classe par titre) + 36 titres de métier construits dans `TitleManager`.
- Par rareté : Commun 83 · Rare 101 · Épique 111 · Unique 22 · Légendaire 77 · Divin 50 (sur les 445 fichiers).
- Par catégorie : **Combat 198** (41 %), Quête 33, Stats 30, Territoire 26, Spécial 24… Famille 1, Artisanat 1.
  Aucun titre d'arts martiaux, de familier, de faille, de boss mondial, de bijou, de rune.
- Il n'existe **pas de système de succès séparé** : les titres jouent les deux rôles (paliers de compteur ET titre affiché).

### 1.2 Les bonus se cumulent sur TOUS les titres obtenus

- 165 titres donnent des points de stats. Si tout est obtenu : **FOR +672, VIT +338, INT +282, END +449, AGI +511,
  CHA +320 = 2 572 points**, soit l'équivalent de ~857 niveaux (3 points par niveau).
- 68 effets spéciaux, dont 32 « dégâts contre tous les monstres » qui se **multiplient** entre eux : **×1,87 de dégâts**
  et −14 % de dégâts reçus avec tous les titres.
- Le titre affiché est purement décoratif ; le bouton « Ne rien afficher » le dit (« les bonus de tous les titres restent »).
- Le cumul est codé à **6 endroits** : `StatConfig.getTotalPoints`, `PlayerLevelData.getTitleBonus`,
  `CombatStatsSystem` (attaque et défense), `TitresTab.computeCumulativeBonus`, `ProfilTab`.

### 1.3 Promesses non tenues (bugs)

- **4 types d'effets ne sont lus nulle part** : `XP_BONUS_PERCENT` (5 titres), `MONEY_BONUS_PERCENT` (9),
  `HEALTH_BONUS_FLAT` (4), `MANA_BONUS_FLAT` (2). Ces 20 titres annoncent un effet que le joueur n'a jamais.
- Doublons : `Level5` et `Newcomer` = tous deux « niveau 5 » ; `FirstPope` est enregistré deux fois.
- Descriptions fausses : les titres Fonderie, Armurerie et Recyclage disent « niveau X en Forge ».

### 1.4 Trop faciles

- Titres dès les premières minutes : niveau 5, Force 10, 10 coffres, 5 compétences, première mort, premier kill…
- Les titres de stats ne regardent que les **points de base** (`data.getStrength()`), pas les points de classe.
- Beaucoup de séries 50 / 500 / 5 000 par monstre : ce sont des succès, pas des titres.

### 1.5 Interface

- Cartes sur 2 colonnes, **plafond de 60 cartes** (« 60 affichés sur N : filtrez par rareté »).
- Pas de progression visible (« 347 / 500 squelettes »), pas de filtre par catégorie, pas de recherche.
- Les titres verrouillés affichent la description, pas la condition exacte.

### 1.6 Technique

- `TitleCheckSystem` teste les 481 conditions toutes les secondes pour chaque joueur, avec le motif `index == 0` + minuteur
  (le même qui figeait les HUD, remplacé ailleurs par `TickGate`).
- `TitleManager.checkAndUnlockTitles` fait un `putComponent` direct : appelé depuis un tick, il provoquerait
  « Store is currently processing ».
- Une classe Java par titre : ajouter 100 titres = 100 fichiers. Le reste du mod (classes, passifs, bijoux) est passé
  à un catalogue généré par script.

---

## 2. Tes idées, détaillées

| # | Idée | Faisable ? | Effort |
|---|------|-----------|--------|
| 2.1 | Seul le titre choisi donne ses effets | **Oui**, facile | Petit |
| 2.2 | Certains titres donnent un passif | **Oui** | Moyen |
| 2.3 | Titres de développement (Surhumain…) | **Oui**, avec une règle de calcul à fixer | Petit |
| 2.4 | Titres plus durs à obtenir | **Oui** | Moyen (revoir les 481) |
| 2.5 | Liste des titres, un par ligne, avec défilement | **Oui** | Moyen |
| 2.6 | Interface des succès | **Oui**, si on crée de vrais succès | Moyen à gros |
| 2.7 | Nouveaux titres d'arts martiaux | **Oui**, il faut de nouveaux compteurs | Moyen |
| 2.8 | Autres nouveaux titres | **Oui** | Moyen |

### 2.1 Un seul titre actif, sans cumul

**Principe** : le titre équipé (`currentTitle`) est le seul qui compte. Ses points de stats, ses effets et son passif
s'appliquent ; les autres titres obtenus ne donnent rien.

**Comment** : une seule classe `TitleBonuses` lit le titre équipé, et les 6 endroits du § 1.2 l'appellent. Le cache de
`PlayerLevelData` est vidé à chaque changement de titre.

**Points d'attention** :
- **Les joueurs perdent de la puissance** (jusqu'à 2 572 points et ×1,87 de dégâts). Il faut donc relever les bonus de
  chaque titre (§ 4) : un titre seul doit valoir le coup.
- **Changer de titre juste avant un combat** (titre anti-dragon avant le boss dragon) : je propose un **délai de 5 minutes**
  entre deux changements et **aucun changement « En combat »** (l'état existe déjà dans le HUD).
- « Ne rien afficher » : soit on garde l'effet sans afficher le nom (mode discret), soit « aucun titre = aucun effet ».
  Je recommande le **mode discret** : on garde l'effet, on cache le nom.

### 2.2 Titres qui donnent une compétence passive

**Principe** : un titre peut donner un passif d'une série existante (ex. « Instinct de Survie rang 2 »), actif seulement
tant que le titre est équipé.

**Comment** : `getActivePassiveEntries` fusionne déjà les passifs de la classe, les passifs appris et ceux des talents. On
ajoute une 4ᵉ source, le titre équipé (ajouté à la clé du cache). C'est le même mécanisme que l'arbre de talents.

**Règles proposées** :
- Le passif du titre **ne compte pas** dans la limite des 50 passifs appris.
- Si le joueur a déjà ce passif : **+1 rang** (plafonné au rang max), comme les talents. Sinon, le rang du titre.
- **Jamais de passif Divin, d'Ange ou de Péché** (règle : aucune nouvelle compétence Divine).
- Pas de particules au déclenchement, seulement la notification en bas à droite (règle des passifs).
- Option : une petite série de **passifs propres aux titres** (créée dans `scripts/passifs/conception.py`), pour que
  certains titres aient un effet introuvable ailleurs. Ex. *Aura du Surhomme* : −10 % de dégâts reçus des monstres
  de niveau inférieur.

### 2.3 Titres de développement du joueur (ex. Surhumain)

**Ton exemple** : 1 000 dans chaque stat → titre « Surhumain » → +200 dans chaque stat.

**Le problème de calcul** : le joueur gagne 3 points par niveau, soit ~3 000 points au niveau 999. 1 000 dans les 6 stats
= 6 000 points : **impossible avec les points de base seuls**. Il faut compter les **points totaux**, avec trois règles :
1. on compte base + classe + talents + équipement d'artisan + bijoux ;
2. on **exclut le bonus du titre lui-même**, sinon le titre se maintiendrait tout seul ;
3. on **exclut les effets temporaires** (Arkies Domini ×2, Rune d'Aura, élixirs, statuts), sinon on l'obtient sous buff.

**Une fois obtenu, le titre est-il gardé ?** La Voie Martiale retire 95 % des stats. Je recommande : **titre acquis pour
toujours** ; on ne le retire pas si les stats baissent.

**Échelle proposée** (le bonus vient seulement si le titre est équipé) :

| Titre | Condition (points totaux, sans buff) | Bonus | Rareté |
|-------|--------------------------------------|-------|--------|
| Corps Aguerri | 150 dans chaque stat | +15 partout | Rare |
| Corps d'Acier | 300 dans chaque stat | +40 partout | Épique |
| Au-delà de l'Humain | 600 dans chaque stat | +100 partout | Unique |
| **Surhumain** | **1 000 dans chaque stat** | **+200 partout** | Légendaire |
| Transcendance | 2 000 dans chaque stat | +350 partout + passif | Divin |

**Autres titres de développement** :
- **Spécialistes** (une stat très haute) : *Colosse* (Force 2 500), *Mur Vivant* (Endurance 2 500), *Ombre Fugace*
  (Agilité 2 500), *Puits de Mana* (Intelligence 2 500), *Cœur Inépuisable* (Vitalité 2 500), *Élu du Destin* (Chance 2 500).
  Bonus : +10 % de l'effet de cette stat.
- **Équilibré** : toutes les stats ≥ 500 et aucun écart de plus de 10 % entre elles.
- **Canon de Verre** (version dure) : Force ≥ 3× Vitalité et Vitalité ≥ 300.
- **Polyvalent** : 3 types de runes différents maîtrisés + 3 métiers au niveau 30.
- **Vétéran des Siècles** : 1 000 heures de jeu (nouveau compteur).

### 2.4 Titres plus durs

**Barème proposé** (temps de jeu moyen pour l'obtenir) :

| Rareté | Difficulté visée | Exemples de condition |
|--------|------------------|-----------------------|
| Commun | quelques heures | niveau 50, 500 monstres d'un type |
| Rare | quelques jours | niveau 150, faille D terminée |
| Épique | une à deux semaines | niveau 300, 10 000 monstres, un boss de donjon sans mourir |
| Unique | un exploit | boss mondial, toutes les stats à 600 |
| Légendaire | des mois, ou le haut du classement | niveau 750, Surhumain, Kokuō-Ryū 10 fois |
| Divin | un seul joueur du serveur, ou presque | premier à tuer un boss mondial, Transcendance |

**Comment rendre plus dur sans rendre pénible** :
- **retirer** les titres triviaux (niveau 5, Force 10, 10 coffres, première mort) ou les transformer en succès ;
- **conditions croisées** : « 1 000 Trorks ET Maître Martial » plutôt que « 50 000 Trorks » ;
- **conditions de qualité** : sans mourir, en solo, sous X minutes, sans potion ;
- **épreuves** (§ 3, P5) : le compteur ouvre une quête, et c'est la quête qui donne le titre.

### 2.5 Interface des titres : une ligne par titre, avec défilement

**Faisable** : la liste sera créée à l'ouverture par `append` d'un modèle de ligne, comme dans `GroupeTab` et
`AdminScreen`, au lieu des 60 cartes fixes. **Le plafond de 60 disparaît.** Défilement `TopScrolling`, sans pages.

**Maquette proposée** (fenêtre du menu, onglet Titres) :

```
┌───────────────┬───────────────────────────────────────────────┬──────────────────────┐
│ CATÉGORIES    │ [Rechercher…]   [Toutes ▾ rareté]  Obtenus|À découvrir │ DÉTAIL DU TITRE  │
│ ▸ Tous (481)  │ ┃ ⚔ Fléau des Os        Épique   +80 FOR   [Équiper] │ Surhumain        │
│   Combat      │ ┃ ⚔ Chasseur de Trorks  Rare     ▓▓▓▓░ 347/500     │ Légendaire · Stats │
│   Arts martiaux│ ┃ ★ Surhumain  (équipé) Légend.  +200 partout ✓   │ « Votre corps a    │
│   Stats       │ ┃ ☯ Paume de Fer        Épique   Passif : …        │  dépassé l'humain »│
│   Exploration │ ┃ ? ???                 Unique   Titre caché       │ Bonus : +200 ×6    │
│   …           │ ┃ …                    (défilement)                │ Passif : —         │
│               │                                                    │ Condition : 1 000… │
│ Collection    │                                                    │ Progression 812/1000│
│ 132 / 481     │                                                    │ [Équiper]          │
└───────────────┴───────────────────────────────────────────────┴──────────────────────┘
```

- **Une ligne** : barre de la couleur de rareté, petit picto de catégorie, nom, rareté, effet en court, et soit le
  bouton « Équiper », soit la **barre de progression** pour un titre non obtenu.
- **Un clic sur une ligne** remplit le panneau de détail à droite : description, bonus complet, passif, condition exacte,
  progression, date d'obtention.
- **Filtres** : catégorie (colonne de gauche), rareté, Obtenus / À découvrir, **recherche par nom** (le `TextField`
  marche déjà dans `Borne.ui` et `Pancarte.ui`).
- **En haut** : le titre équipé et le temps restant avant de pouvoir en changer.

**Contraintes connues** : pas de `_` après `#` dans les ids ; pas de `Message` composé dans un `.Text` ; l'atlas des
textures d'interface est presque plein (65,84 / ~67 Mpx), donc **pas d'image par titre** : pictos de catégorie en 32 px,
ou textures déjà présentes.

### 2.6 Interface des succès

Aujourd'hui il n'y a pas de succès. **Je propose de séparer les deux** :

- **Succès** = les compteurs à paliers (Squelettes 50 / 500 / 5 000, coffres, morts, explorations, métiers…). Environ
  300, avec progression. Ils ne s'équipent pas. Chaque succès donne des **points de succès** et parfois une récompense
  (or, objet, consommable, cosmétique). Le **dernier palier** d'une série donne le titre (ex. Squelettes 5 000 →
  titre « Fléau des Os »).
- **Titres** = environ 150 à 200 titres, plus rares, chacun avec un vrai effet, équipables.

**Interface des succès** (nouvel onglet ou sous-onglet de Titres) : même mise en page en lignes. Une ligne = nom,
palier actuel (I à V), barre de progression, récompense du palier suivant. En haut : total de points de succès et
**paliers de points** (100, 500, 1 000…) qui débloquent des récompenses de collection (cosmétiques, cadre de plaque de
nom, emplacement de poche…). Ces récompenses ne sont **pas des stats**, pour respecter « pas de cumul ».

### 2.7 Nouveaux titres d'arts martiaux

Lien avec la Voie Martiale (8 classes martiales), les 35 techniques, les manuels Luo, le Ki, la méditation, les
Sensei, le Mannequin du Dojo, les Épreuves du Dojo et les 54 consommables. Rappel des règles : technique martiale ≠
famille ; arts martiaux des PNJ = Empire Luo seulement.

| Titre (proposé) | Condition | Effet proposé | Rareté |
|-----------------|-----------|---------------|--------|
| Poing de Fer | 2 000 coups à mains nues | +10 % de dégâts à mains nues | Rare |
| Méridiens Ouverts | 50 heures de méditation martiale | +15 % de régénération de Ki | Rare |
| Lame qui Ne Tremble Pas | 10 000 coups d'épée en classe martiale | +8 % de critique à l'épée | Épique |
| Pas sur les Nuages | 500 utilisations de Pas léger | +10 % de vitesse hors combat | Épique |
| Érudit des Manuels | 20 techniques martiales apprises | −10 % de coût des techniques | Épique |
| Bibliothèque Vivante | les 35 techniques apprises | passif *Lecture du Combat* (série existante) | Légendaire |
| Vainqueur du Dojo | toutes les Épreuves du Dojo | +50 Force, +50 Agilité | Épique |
| Briseur de Mannequin | 100 000 dégâts en un coup sur le Mannequin | +12 % de dégâts du premier coup | Unique |
| Élève des Cinq Clans | battre le Sensei de chaque clan Luo | +80 partout | Unique |
| Cent Duels sans Défaite | 100 duels gagnés d'affilée | passif de riposte rang +1 | Légendaire |
| Corps de Diamant | toutes les pilules de renforcement prises | +300 PV, −5 % de dégâts reçus | Légendaire |
| Percée du Ciel | Maître Suprême en moins de X jours de jeu | +250 partout | Légendaire |
| Unité avec le Ciel | devenir Dieu Martial | passif rang max + +400 partout | Divin |

Il manque des compteurs (coups à mains nues, heures de méditation, coups sur le Mannequin, Sensei battus, techniques
apprises) : voir P9, le **sac de compteurs générique**. Le détail des techniques à venir est dans
`docs/plan-manhwa-arts-martiaux.md` ; les noms de titres resteront des créations à nous, pas des noms tirés des manhwa.

### 2.8 Autres nouveaux titres (en lien avec le mod)

| Thème | Exemples de titres | Condition |
|-------|--------------------|-----------|
| Artisans (11 métiers) | Maître des Onze Arts | les 11 métiers au niveau 40 |
| Forge divine | Main des Dieux | forger une arme divine |
| Familiers (18 espèces) | Ami des Bêtes / Maître des Nids | élever 5 / 18 espèces adultes |
| Familiers volants | Cavalier du Ciel | 100 km en vol porté |
| Failles-donjons | Briseur de Failles | une faille C terminée sans mourir |
| Boss mondiaux | Tueur de Rois / Fléau d'Ursaroth / Chasseur de Dragon Noir | tuer chaque boss mondial (Kokuō-Ryū ×10 pour la version Légendaire) |
| Alphas | Chasseur d'Alphas | 25 alphas tués (1 / 100 en nature) |
| Coffres de boss | Premier Arrivé | prendre 10 coffres de boss par le portail |
| Bijoux | Paré d'Or | porter 2 bijoux Légendaires en même temps |
| Statuts | Maudit mais Debout | survivre avec 5 malédictions actives |
| Banque | Bon Payeur / Endetté Notoire | rembourser 10 prêts / faire défaut |
| Criminel | Tête Mise à Prix | avoir une prime de 1 M |
| Noblesse | Sang Ancien | être Marquis et Patriarche |
| Intendant | Seigneur des Terres | gouverner 3 Duchés |
| Runes | Maître des Douze Éléments | une rune de chacun des 12 types |
| Manuels de magie | Grand Bibliothécaire | 100 manuels lus sur 142 |
| Quêtes | Chroniqueur | tous les chapitres principaux |
| Carte du monde | Cartographe Royal | toutes les régions (Marquisats) visitées |
| Mannequin / duels | Intouchable | gagner un duel sans recevoir de coup |

---

## 3. Mes propositions en plus

- **P1. Titres détenus (uniques sur le serveur)** : un seul joueur les porte, et il les perd si quelqu'un fait mieux.
  Ex. *Champion de l'Arène* (1ᵉʳ du classement des duels), *Le Plus Riche du Royaume*, *Plus Grand Chasseur*.
  Calcul chaque semaine à partir des tableaux des classements, qui existent déjà. Plus *Premier Tueur de <boss mondial>*,
  donné une seule fois et gardé pour toujours.
- **P2. Titres à rangs** : un titre qui monte de I à V au lieu de 5 titres séparés (Chasseur de Trorks I → V). La liste
  raccourcit et le bonus grandit avec le rang.
- **P3. Plus de visibilité** : titre sur la plaque de nom 3D (elle existe, lettres pixel) avec la couleur de rareté ;
  **annonce à tout le serveur** quand un titre Légendaire ou Divin tombe ; titre dans le cadre de cible du HUD.
- **P4. Titres cachés** : affichés « ??? » avec un indice vague (« Les morts parlent à ceux qui tombent souvent… »).
- **P5. Titres à épreuve** : remplir la condition ne donne pas le titre, cela débloque une **quête d'épreuve** (fenêtre
  des Chapitres) chez un PNJ *Héraut des Titres*. Faite avec le skill de création de quêtes, une illustration par étape.
- **P6. Affinité** : un titre lié à la classe ou à la famille du joueur donne +25 % de son effet (ex. titre martial
  porté par une classe martiale).
- **P7. Changement de titre encadré** : 5 minutes de délai, interdit en combat, en duel et en faille.
- **P8. Effets de titres élargis** : XP %, or %, butin %, dégâts contre une famille de monstres, dégâts reçus,
  régénération, vitesse hors combat, prix des boutiques, durée des consommables, passif. Et **brancher les 4 effets morts**.
- **P9. Catalogue au lieu de 445 classes Java** : `scripts/titres/conception.py` → `gen_titres.py` → `titres.json`,
  lu par un `TitleCatalog` (comme `classes.json`, les passifs et les bijoux). Conditions déclaratives : `level`,
  `stat_min`, `all_stats_min`, `mob_kills`, `counter`, `class`, `martial_rank`, `title_count`, `and` / `or`.
  Avec un **sac de compteurs générique** dans `PlayerLevelData` (`Map<String, Long>`) : un nouveau compteur =
  une ligne `Counters.add(data, "meditation_s", 1)`, sans nouveau champ sauvegardé. Vérification **sur événement**
  (kill, niveau, quête…) et une passe lente toutes les 30 s, au lieu de 481 tests par seconde.
- **P10. Migration des joueurs** : un titre qui disparaît est retiré ; un titre gardé reste acquis même si sa nouvelle
  condition est plus dure. Recommandé : ne rien reprendre aux joueurs, sauf les titres supprimés.

---

## 4. Barème des bonus (un seul titre actif)

Budget en « points de valeur » (1 point de stat = 1 ; 1 % d'effet ≈ 10 points ; un passif ≈ son rang × 100).

| Rareté | Budget | Exemple |
|--------|--------|---------|
| Commun | ~15 | +15 dans une stat |
| Rare | ~60 | +30 FOR +30 AGI, ou +5 % de butin |
| Épique | ~200 | +80 dans une stat + 5 % de dégâts contre une famille |
| Unique | ~500 | +80 partout, ou un passif rang 2 + 100 points |
| Légendaire | ~1 200 | Surhumain : +200 partout |
| Divin | ~2 500 | +350 partout + un passif |

Pour comparer : un joueur au niveau 999 a ~3 000 points de base, plus le bonus de sa classe. Un titre Légendaire vaut
donc 15 à 25 % de sa puissance : fort, sans écraser le reste. À passer au simulateur `scripts/equilibrage/stats_sim.py`.

---

## 5. Plan par étapes

1. **Socle** (petit) : `TitleBonuses` (un seul titre actif) aux 6 endroits ; délai de changement ; brancher les
   4 effets morts ; corriger les doublons et les descriptions ; `TickGate` et écritures par `cb.run`.
2. **Catalogue** (moyen) : `conception.py` → `titres.json` → `TitleCatalog` ; trier les 481 titres :
   garder / fusionner en titre à rangs / convertir en succès / supprimer. Sac de compteurs générique.
3. **Succès** (moyen) : catalogue des succès, points de succès, récompenses de collection.
4. **Interface** (moyen) : onglet Titres en lignes + détail + recherche ; onglet Succès. Via `gen_pages_ui.py`.
5. **Nouveaux titres** (moyen) : développement (§ 2.3), arts martiaux (§ 2.7), autres (§ 2.8), passifs de titre (§ 2.2).
6. **Bonus** (au choix) : titres détenus, cachés, à épreuve, annonces, plaque de nom.

---

## 6. Ce qu'on ne peut pas faire, ou avec prudence

- **Pas d'illustration par titre** : l'atlas des textures d'interface est presque plein (croix rouges au-delà).
- **Recherche dans la liste** : le `TextField` existe, mais le filtrage se fait côté serveur à chaque saisie validée
  (pas de filtrage à chaque lettre).
- **Plaque de nom** : un `\n` dans un Nameplate s'affiche « ? » ; il faut passer par la plaque 3D, et les titres longs
  devront être abrégés.
- **Pas de passif Divin, d'Ange ou de Péché** donné par un titre.
- **Titres sur les points totaux** : il faut un calcul « sans buff » propre, sinon Arkies Domini (×2) débloque tout.
- **Joueurs actuels** : l'arrêt du cumul les affaiblit ; à annoncer et à compenser par le nouveau barème.

---

## 7. Décisions (réponses du 2026-12-20)

Réponses de l'utilisateur : « 1 : ne pas séparer titre et succès ! 2 : ne plus avoir d'effets si le titre n'est pas
sélectionné ! 3 : non il ne reste pas ! 4 : fait tous ! ». Donc :

- **Titres et succès ne font qu'un** : un titre à rangs sert de succès à paliers (barre de progression par ligne).
- **Aucun effet sans titre équipé** (pas de mode discret).
- **Titres de stats révocables** : perdus (ou rang baissé) si la condition n'est plus remplie.
- **Tout est fait** (étapes 1 à 6, propositions P1 à P10).
- Points non tranchés, recommandations appliquées : délai de 5 min, pas en combat / duel / faille ; passif d'un titre
  déjà possédé = +1 rang ; anciens titres gardés seulement s'ils existent encore (rangs recalculés sur les vraies stats) ;
  titres détenus oui ; épreuves faites dans le titre (pas de PNJ Héraut).

Questions d'origine :


1. Séparer **Succès** et **Titres** (§ 2.6) ? *Recommandé : oui.*
2. « Ne rien afficher » : garder l'effet sans afficher le nom (mode discret), ou aucun effet ? *Recommandé : mode discret.*
3. Délai pour changer de titre : 5 minutes, et pas en combat, en duel ni en faille ? *Recommandé : oui.*
4. Surhumain et titres de stats : points totaux **sans** le titre et **sans** buff, acquis pour toujours ? *Recommandé : oui.*
5. Passif d'un titre déjà possédé : +1 rang (comme les talents) ou le plus haut des deux ? *Recommandé : +1 rang.*
6. Titres faciles déjà obtenus : les garder, ou les retirer ? *Recommandé : garder, sauf les titres supprimés.*
7. Titres détenus et perdables (P1) : oui ou non ?
8. Récompenses des succès : or, objets, consommables, cosmétiques ? Les Éclats (monnaie de la boutique) sont-ils exclus ?
9. Par quoi commencer : l'étape 1 seule, ou les étapes 1 + 2 ensemble ?


## 8. État du code (2026-12-20) — compilé sans warning, jar NON reconstruit, rien vu en jeu

- **Catalogue** : `scripts/titres/conception.py` → `gen_titres.py` (`check` / `all`) → `src/main/resources/eldanior/titres.json`
  + `docs/titres.md`. 134 titres, 413 rangs, 20 catégories. Plus aucune classe par titre (`titles/definitions/` supprimé).
- **Java** : `TitleCatalog` (lecture du JSON), `TitleModel` (rangs, conditions, effets), `TitleMetrics` (valeur de chaque
  metric), `TitleBonuses` (effets du SEUL titre équipé, affinité ×1,25, cache), `TitleManager` (vérification, rangs,
  révocation, épreuves, détenus, « premier » unique au serveur dans `titres_premiers.properties`, annonces, délai de
  changement), `Counters` (compteurs génériques sauvés dans PlayerLevelData), `TitleCheckSystem` (toutes les ~10 s).
- **Effets branchés** : stats (StatConfig), DMG/CRIT/DODGE/DEF/HP/MANA/LOOT/SPEED, dégâts contre une famille de monstres
  et contre les joueurs, mains nues (CombatStatsSystem), XP (addExperience), or (PassiveHooks.fortune), passif du titre
  (getActivePassiveEntries : rang du titre, ou +1 si déjà possédé ; jamais un Divin).
- **Compteurs branchés** : temps de jeu, mains nues, méditation, techniques martiales et manuels de magie appris, Senseis
  distincts et duels PNJ gagnés, plus gros coup sur un mannequin, élixirs, failles par rang (le rang refermé compte pour
  les rangs inférieurs), coffres de boss pris, prêts remboursés / en défaut, familiers adultes par espèce, malédictions et
  bijoux légendaires portés en même temps.
- **Premier Duc / Marquis / Pape** : devenus automatiques (premier joueur du serveur à atteindre le rang). Premier Roi
  reste la récompense de la quête ; Immortel et Intouchable se donnent à la commande (`id` ou `id:rang`).
- **Interface (design v2, 2026-12-20)** : l'utilisateur a demandé « pas de catégories » et « le joueur ne doit pas savoir
  ce qu'il peut débloquer ». L'onglet (`gen_pages_ui.py`, bloc >>> Titres ; `gui/tabs/TitresTab.java`) ne montre donc
  QUE les titres obtenus : titre équipé + nombre de titres par rareté (sans total) en haut ; liste des titres obtenus (une
  ligne par titre, défilement, recherche) à gauche ; fiche à droite (comment il a été obtenu, effets en pastilles,
  particularités, rangs OBTENUS seulement, Équiper / Retirer). Ni vue « À découvrir », ni condition du rang suivant, ni
  barre de progression. Les épreuves démarrent sans message. Toujours chargé à la demande (`lazyMenuGroups`).

À vérifier en jeu : ouverture de l'onglet, défilement, recherche, délai de changement, annonce d'un titre, effets du
seul titre équipé dans le profil, migration d'un vieux personnage (titres disparus retirés, rangs recalculés).
