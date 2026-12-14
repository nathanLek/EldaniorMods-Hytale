# PNJ Artisans : une fenêtre de métier par PNJ (analyse du 2026-12-06)

Demande : 9 captures d'écran d'un autre serveur. Un PNJ par fenêtre, une catégorie « Métier » dans la liste des PNJ du bloc de poste.
Analyse faite avant tout code. **Rien n'est codé tant que les décisions ci-dessous ne sont pas prises.**

## 1. Ce que montrent les captures

Les 9 captures montrent **8 fenêtres** (la Scierie apparaît deux fois). Elles couvrent **5 métiers** qui ont chacun un niveau et de l'XP.

| Fenêtre | Métier (niveau) | Sorte | Onglets / catégories vus |
|---|---|---|---|
| Scierie (Sawmill) | Charpenterie | transformation | Manches, Bâtons d'arc, Bois de charpente |
| Fonderie (Smelter) | Forge | transformation | Charbon, Lingots, Barres forgées |
| Forge (Blacksmithing) | Forge | fabrication | Armure / Arme / Outils → Casques, Gantelets, Jambières… |
| Cuisine (Cooking) | Cuisine | fabrication + temps | Mêlée, Distance, Magie, Gardien (plats de buff par style) |
| Tannerie (Tannery) | Travail du cuir | transformation | Cuirs, Cuirs travaillés, Cordes d'arc |
| Sellerie (Leatherworking) | Travail du cuir | fabrication | Cuir / Chasse / Déco → Casques, Gantelets, Jambières… |
| Métier à tisser (Loom) | Couture | transformation | Chutes, Tissus, Rouleaux |
| Couture (Tailoring) | Couture | fabrication | Couture / Équipement de métier → Casques, Gantelets… |

Éléments communs à toutes les fenêtres :
- **Bandeau du métier** : emblème rond, « Niveau 1 », nom du métier, barre « 0 / 83 XP vers le niveau 2 ».
- **Prochain déblocage** : icône + nom + « Niveau 8, dans 7 niveaux », « +2 autres ».
- **Bouton Maîtrise** (contenu non visible sur les captures).
- **Ligne d'aide** (étape du tutoriel en cours).
- **Colonne gauche** : onglets, recherche, filtre « Tout », catégories repliables avec compteur, tuiles d'objets avec cadenas « Apprendre… » et infobulle (nom, type, +XP, « Premier craft +50 % XP »).
- **Centre** : grande icône, « Nom Nv X », chances de rareté (35 / 50 / 10 / 4 / 0,99 / 0,01 %), matériaux requis (x / y, rouge si manquant), quantité − 1 + ×5 ×10 MAX, temps, +XP, gros bouton (Fabriquer / « Apprendre plus tard » / « Choisir une recette »).
- **Droite** : « Bonus possibles » (1 à 6 tirés, plus sur les objets rares) ou « Effets selon la rareté » (cuisine), puis la grille « Vos matériaux ».
- **Bas** : « Fabrication » = 3 emplacements de file : un libre (« les lots continuent pendant votre absence »), un débloqué au niveau 8, un verrouillé.
- Scierie seulement : « Coffres 0/200, 14 blocs » = rayon de coffres où puiser les matériaux.

## 2. Ce qui existe déjà dans le mod

- **PNJ de poste** (`guards/`) : type (`GuardType`) + services (`NpcServices`) ; F → `NpcInteractSystem` → service direct ou `NpcTalkPage`.
  Le commerçant (`COMMERCANT`) a une spécialité `NpcTrades.Metier` dans `Post.shop = "METIER:X"`. C'est le modèle à suivre.
- **Bloc de poste** (`NpcPostPage`) : liste `CATEGORIES` (garde, peuple, commerce, exclusif, aventurier, hors-la-loi, monstres, tous) puis `types(cat)` et `specs(type)`.
  C'est là que va la nouvelle catégorie **« Métiers (artisans) »**.
- **Métiers d'artisanat existants** (`skills/skillsInteraction/Metier`, généré par `scripts/passifs/gen_passifs.py`) :
  appris par **parchemin**, ils ouvrent les **établis vanilla** (`CraftingRestrictionSystem`, `CraftingConfig.BENCH_SKILLS`).
  Leur progression est une maîtrise en déclenchements (`PlayerLevelData.skillProcs`, `CraftTier` Novice → Maître à 10 000, double craft).
  Liste : Cuisine, Fonderie, Armurerie, Forge d'Armes, Tannerie, Scierie, Agriculture, Alchimie, Recyclage, Artisan, Forge Divine.
  **Il n'existe pas de métier Couture.**
- **Commerçants à ne pas confondre** : `NpcTrades.Metier.FORGERON` (vend des armes) et `MAROQUINIER` (vend des sacs) existent déjà.
  Les nouveaux PNJ doivent avoir d'autres noms.
- **Fenêtres** : générées par script (`scripts/npcs/gen_*_ui.py`, `ui_kit.py`). On peut réutiliser l'aperçu 3D (`ItemPreviewComponent`, boutique v2), `ItemIcon`, `gui/GridSlots.of` pour une grille d'objets (jamais `new ItemGridSlot` avec métadonnée), et des listes en `TopScrolling` (jamais de pages).
- **Atlas d'interface** : il reste environ 5 Mpx. Il faut donc une texture d'emblème teintée par métier, pas 8 illustrations.

## 3. Recettes disponibles dans le jeu (assets vanilla)

| Fenêtre | Recettes vanilla réutilisables |
|---|---|
| Scierie | planches `Wood_*_Planks` (Builders, 11), `Ingredient_Stick`, poutres (61) |
| Fonderie | 10 lingots `Ingredient_Bar_*` (cuivre 10 s … mithril 30 s), briques et roches cuites, `Potion_Empty` |
| Forge | `Armor_Bench` : casque / torse / gants / jambes × 6 métaux + 6 boucliers ; `Weapon_Bench` : 9 familles (≈ 51 armes) ; outils (`Workbench_Tools`, 18) |
| Cuisine | `Cookingbench` : 22 recettes (Préparé, Cuit, Ingrédients) + 3 au feu de camp |
| Tannerie | 8 cuirs `Ingredient_Leather_*` (2,5 s … 60 s) |
| Sellerie | armures `Armor_Leather_*` (Soft, Light, Medium, Heavy, Raven) : établi **« TODO »** dans le jeu, donc libres |
| Métier à tisser | 7 rouleaux `Ingredient_Bolt_*` (lin, coton, soie, cindercloth, shadoweave, stormsilk, prismaloom) |
| Couture | armures `Armor_Cloth_*` (Wool, Linen, Cotton, Silk, Cindercloth) : établi **« TODO »** dans le jeu, donc libres |

Les objets et armures du mod (catalogue d'armes, kimonos, etc.) peuvent s'ajouter à cette liste.
Certaines entrées sont des **types de ressource** (`Fuel`, `Meats`, `Fruits`, `Fish`…) et non des objets : il faudra les gérer.

## 4. Proposition technique

1. **Nouveau type `ARTISAN`** (`GuardType`, Kind SERVICE, se parle) + `guards/Ateliers` (enum des 8 ateliers : libellé, métier, thème, tenue, réplique).
   `Post.shop = "ATELIER:SCIERIE"`. Nouvelle catégorie `{"metier", "Métiers (artisans)"}` dans `NpcPostPage.CATEGORIES`, spécialités = les 8 ateliers.
2. **Nouveau service `ATELIER`** dans `NpcServices` → ouvre `ateliers/AtelierPage` (une seule page, paramétrée par atelier).
3. **Catalogue des recettes** généré par `scripts/ateliers/gen_ateliers.py` à partir des recettes vanilla et du mod → `ateliers.json`
   (atelier, catégorie, objet, matériaux, niveau requis, XP, temps). Le niveau requis vient du palier du matériau (cuivre 1, fer 8, cobalt 15…).
4. **Niveaux de métier** : XP par métier dans `PlayerLevelData` (nouvelle clé sauvegardée), courbe propre au mod, niveau max à fixer.
5. **Fenêtre** `Npc/Atelier.ui` générée par `scripts/ateliers/gen_atelier_ui.py`, avec la même disposition que les captures, en français et dans le style Eldanior.
6. **Fabrication** : retirer les matériaux de l'inventaire (`Inventory` + types de ressource), donner le résultat, ajouter l'XP, « premier craft +50 % ».
7. **File de fabrication** (si retenue) : `ateliers/AtelierQueue` sauvegardée par joueur. Le PNJ « travaille pendant l'absence » et on récupère le lot au retour.

**Écarté pour l'instant** : le rayon de coffres de la Scierie. C'est une fonction de bloc, alors qu'ici c'est un PNJ qui fabrique.

## 5. Décisions de l'utilisateur (2026-12-06)

- **Recettes : nouvelles chaînes comme les captures** (objets intermédiaires : manches, bâtons d'arc, cordes d'arc, barres forgées,
  bobines, chutes…), en plus des recettes du jeu.
- **Le niveau remplace la maîtrise** : 5 métiers à niveau + XP (Charpenterie, Forge, Cuisine, Travail du cuir, Couture) ; le
  parchemin reste la clé de l'atelier du PNJ ; l'ancienne maîtrise en déclenchements est convertie ; un métier Couture est ajouté.
- **Rareté et bonus tout de suite** : qualités du mod (Commun < Rare < Épique < Unique < Légendaire < Divin), 1 à 6 bonus
  enregistrés sur l'objet et appliqués quand on le porte.
- **Temps comme les captures** : transformations (Scierie, Fonderie, Tannerie, Métier à tisser) et Cuisine passent par la file
  (3 emplacements, 2e au niveau 8) ; Forge, Sellerie et Couture instantanées.

## 6. Ordre de construction

1. **Fait le 2026-12-06** : PNJ Artisan + catégorie « Métiers » + service Atelier + niveaux/XP + fenêtre + fabrication.
2. **Fait le 2026-12-06** : file de fabrication à temps (sauvegardée dans `PlayerLevelData.atelierJobs`, récupération au retour).
3. **Fait le 2026-12-06** : chaînes d'objets intermédiaires — Manche en bois, Bâton d'arc (Scierie), Corde d'arc, lanières
   (Tannerie), Bobine de fil, chutes (Métier à tisser), charbon (Fonderie). Les armes de la Forge prennent un Manche, les arcs un
   Bâton et une Corde, les tenues de tissu une Bobine, les armures de cuir une lanière — **chez les artisans seulement** (les
   établis du jeu gardent leurs recettes).
4. **Fait le 2026-12-06** : rareté et bonus (`ateliers/CraftBonuses`) — équipement (armure, arme non empilable) : rareté tirée
   à la fabrication (50 / 35 / 10 / 4 / 0,99 / 0,01 %, vers 25 / 40 / 20 / 10 / 4,5 / 0,5 % avec 30 niveaux d'avance sur la
   recette), 1 bonus en Commun à 6 en Divin, tirés dans le lot du type d'objet (Force, Vitalité, Endurance, Agilité,
   Intelligence, Chance en points ; Critique, Esquive, Défense, Dégâts en %), écrits sur l'objet (`EldRarete`, `EldBonus`).
   Actifs quand l'objet est porté (4 pièces, main, main secondaire) : `CraftBonusSystem` relit l'équipement toutes les 0,5 s,
   `StatConfig` les ajoute. Cuisine et alchimie : rareté par lot = exemplaires en plus (+10 % à +200 %). Les bonus d'un objet
   s'écrivent dans le chat à la fabrication (l'infobulle du jeu ne montre pas les métadonnées).
5. **Fait le 2026-12-06** : le niveau remplace la maîtrise — anciens procs CRAFT_* convertis une fois en XP (× 1,1, le meilleur
   des anciens métiers d'un même métier) ; les établis du jeu donnent aussi l'XP du métier et la double fabrication selon le
   niveau (0,4 % par niveau, 20 % au niveau 50) ; titres de maîtrise = niveaux 10 / 20 / 30 / 40 ; l'Aperçu montre le niveau.
   Bouton Maîtrise : les 10 métiers, XP, double fabrication, lots à la fois, rareté.

## 6 bis. Extension du 2026-12-06 (demande de l'utilisateur)

« Un Alchimiste (potions, pilules), un artisan pour les meubles et vitres, un Pêcheur et d'autres métiers pour construire
tous les blocs, chacun dans sa catégorie ; plus tard des établis dédiés ; un coût de production (le PNJ ne travaille pas
gratuitement). »

- **15 ateliers** (`ateliers/Atelier` ; 16 avec l'Arcaniste, § 6 ter) : les 8 des captures + Charpente (Charpentier), Taille de pierre (Tailleur de pierre),
  Ferronnerie (Ferronnier), Ébénisterie (Ébéniste : meubles, portes, fenêtres, **vitres**, lumières, décoration),
  Laboratoire (Alchimiste : potions, **pilules**, arcanes), Serre (Jardinier), Pêcherie (Pêcheur : poissons, coraux, algues).
- **10 métiers à niveau** (`ateliers/Profession`) : Charpenterie, Forge, Cuisine, Travail du cuir, Couture, Maçonnerie,
  Ébénisterie, Alchimie, Jardinage, Pêche. 3 nouveaux parchemins : Maçonnerie, Ébénisterie, Pêche (clés des ateliers).
- **Catalogue unique** : `scripts/ateliers/gen_recettes.py` → `src/main/resources/eldanior/ateliers.json` (onglets, catégories,
  recettes, niveau, XP, durée). Toutes les recettes du jeu y sont réparties par métier, et **une recette est créée pour chaque
  bloc constructible qui n'en a pas** (métal, béton, toiles, laine, variantes de pierre et de bois, meubles uniques, vitres,
  plantes, coraux…). Résultat : **2 951 recettes**, détail dans `docs/ateliers-recettes.md`. Restent hors ateliers : les
  ressources naturelles (troncs, roches brutes, minerais, gemmes, terres, cultures), les blocs techniques (VFX, portails,
  « Prototype ») et les blocs propres au mod (portes de boss, bornes, présentoirs, portails…).
- **Pilules** (nouveaux objets) : Vitalité, Célérité, Peau de Pierre, Rage, Précision, Sagesse, Fortune, Force vitale
  (effets de potion du mod), à l'Alchimiste.
- **Coût de production** (`ateliers/AtelierCost`) : 8 % de la valeur de l'objet (livre des prix) × quantité, au moins
  1 cuivre ; payé avec les pièces puis la banque ; remboursé si la fabrication échoue.
- **Plus tard** : des établis dédiés à chaque métier.

## 6 ter. Demandes du 2026-12-06 (soir)

« Quand je clique sur Fabriquer, une modale doit apparaître (captures « Craft complete ») ; ajoute l'Arcaniste pour la
magie ; améliore le design ; remets les zones de craft en bas ; l'argent doit être dans les requis à côté des matériaux ;
améliore l'affichage des bonus ; barre de progression en temps réel ; performance d'affichage ; l'artisan doit aussi être
commerçant (plus de commerçants « métier ») ; plus tard une tenue simple par métier et les établis. »

- **Fenêtre « Fabrication terminée »** (`Atelier.ui` #AtModal, `AtelierPage.modal`) : objet encadré, nom de la rareté en
  couleur, piste de 6 crans (Commun → Divin, le cran obtenu entouré), nom de l'objet + phrase selon la rareté, « N bonus
  obtenus », tableau Bonus / Possible / Obtenu (6 lignes), « +XP », niveau gagné, bouton doré Continuer (clic hors de la
  fenêtre = fermer). Plusieurs pièces : la meilleure est montrée, le détail des autres part dans le chat. Objet sans rareté :
  piste cachée, tableau Fabriqué / Double / Rareté du lot / Payé à l'artisan.
- **Zone de fabrication du bas pour tous les ateliers** : lots en cours/prêts (ateliers à temps), sinon les 3 dernières
  fabrications (clic = revoir la fenêtre de résultat). Barres et temps restant **en temps réel** (tâche de 0,5 s tant que
  la fenêtre est ouverte).
- **Argent de l'artisan** : 7e carte de « Matériaux requis » (pièce, prix, ce que vous avez).
- **Bonus possibles** en cartes : nom, fourchette, effet en une ligne ; cuisine/alchimie : chance de chaque rareté ;
  autres ateliers : double fabrication, coût, niveau de la recette.
- **Design** : XP prévue dans le bandeau, état sur deux lignes (« Prêt à fabriquer » / « Vous pouvez en faire N »),
  bouton Fabriquer doré, ligne d'aide « › … », Maîtrise en 3 colonnes (11 métiers).
- **Performance** : `gui/DiffUi` (sous-classe de UICommandBuilder) n'envoie que les valeurs qui ont changé depuis le dernier
  envoi : un clic n'envoie plus des milliers de commandes. Réutilisable par les autres fenêtres.
- **Arcaniste** (16e atelier, 11e métier « Arcanes », parchemin `Eldanior_Parchemin_Metier_Arcanes`) : Bâtons (27), Baguettes
  (5), Grimoires (6), Totems (2), Clés de portail (4), Portails (2), Essences (16) ; l'établi arcanique du jeu quitte
  l'Alchimie. Bâtons, baguettes et grimoires du jeu sans recette : recettes inventées (`MAGIC_GEN` de gen_recettes.py,
  Manche + lingots/cristaux/essences). Bonus magiques : Intelligence, **Puissance des sorts** (nouveau, % de dégâts des sorts
  de rune, `PassiveHooks.runeDamageMultiplier`), Critique, Chance, Vitalité, Esquive.
- **L'artisan est aussi commerçant** (`guards/ArtisanShops`) : services « Atelier » et « Commercer ». Boutiques à 3 rangs
  reprises des anciens commerçants (Forgeron → Armurier, Alchimiste → Alchimiste, Meubles → Ébéniste, Tavernier → Cuisinier,
  Fermier → Jardinier, Mineur → Fondeur, Bûcheron → Scieur, Éleveur → Tanneur, Poissonnier → Pêcheur, Menuisier →
  Charpentier) + 6 neuves (Sellier, Tisserand, Tailleur, Tailleur de pierre, Ferronnier, Arcaniste ; `gen_metiers.py`).
  Post.shop « ATELIER:FORGE:MAITRE » ; titre « Maître armurier ». Les postes de commerçant « métier » sont **convertis au
  chargement** (même rang, même graine ; le PNJ réapparaît avec le rôle d'artisan) ; poser un commerçant « métier » pose un
  artisan. Restent commerçants : Banquier, Intendant, Immobilier, Dresseur, Maroquinier, Bailli, Gardien du portail.
- **Dialogue** (bug visuel signalé, catégorie « dialogue / caméra ») : en fin de dialogue, le joueur n'est plus téléporté
  à sa place s'il n'a pas bougé (la téléportation faisait sauter l'image et le regard). À confirmer en jeu.
- **Fait le 2026-12-07** : une tenue simple par métier (§ 6 quinquies) ; **plus tard** les établis dédiés.

## 7. Questions encore ouvertes

- Niveau maximum d'un métier : **50** (XP pour passer un niveau : 80 au niveau 1, +7,5 % par niveau). À ajuster après essai.
- Valeurs des bonus d'équipement, des chances de rareté, du coût (8 %) et des recettes inventées : à régler après essai.
- Les recettes inventées des blocs sans recette sont des estimations (ex. béton = pierre + sable + pétale de couleur).

## 6 quater. Rareté visible, une fenêtre par objet, durée partout (2026-12-06)

- **Objet d'artisan** (`CraftBonuses.stamp`) : en plus de `EldRarete`/`EldBonus`, la pile reçoit la qualité du jeu de sa rareté (`withQuality` : Rare, Epic, Unique, Legendary, Divin → fond de case et couleur du nom) et une infobulle propre (`ItemDisplay` : nom, « Fabriqué par un artisan · Rareté », un bonus par ligne). Commun garde la qualité de l'objet mais a aussi l'infobulle.
- Objets fabriqués avant : mis à jour à l'ouverture de n'importe quel atelier (`CraftBonuses.refreshed`, sac, barre, armure, utilitaires).
- `GridSlots.of` garde la qualité (fond de case dans les grilles du mod), toujours sans métadonnée.
- **Une fenêtre « Fabrication terminée » par pièce d'équipement** : « Objet 2 / 5 », bouton « Suivant (encore N) » puis « Continuer » ; X ou clic à côté ferme tout ; XP sur la première seulement. Plus de résumé dans le chat.
- **Durée pour tous les ateliers** (l'utilisateur : « trop rapide, plus de barre ») : équipement 4 s + 0,15 s/niveau (15 s max), autres recettes des ateliers immédiats 1,5 à 6 s (`gen_recettes.py`). Tout passe par la file (`AtelierJobs`) avec barre en temps réel ; ateliers d'équipement/construction : objets donnés seuls à la fin (`autoCollect`, aussi à la réouverture), ateliers de transformation : clic pour récupérer. Le bas ne montre plus les « dernières fabrications ».
- **Piège (crash du 2026-12-06 21:51)** : une pile avec `withQuality` envoyée dans une grille d'interface du mod (`#Grille.Slots`) déconnecte le client (« Property QualityOverride does not exist on ClientItemStack »). `GridSlots.of` envoie donc une copie SANS qualité propre ni métadonnée : dans les fenêtres du mod (menu, atelier, poche, runes), les objets d'artisan ont le fond de leur qualité de base ; le fond de rareté se voit dans les inventaires du jeu (paquet `ItemWithAllMetadata`, champ `quality`).
- **Rareté dans les grilles du mod (2026-12-07)** : le client lit la qualité d'une case sous le nom `Quality` (pas `QualityOverride`). `GridSlots.of` rend une case `Rich` (copie sans métadonnée + index de qualité) et enveloppe une fois le codec des `ItemGridSlot` de `UICommandBuilder.CODEC_MAP` (Proxy) pour écrire `"Quality"` dans la pile envoyée ; repli sans qualité si l'enveloppe échoue. La métadonnée `ItemDisplay` n'est PAS envoyée dans les grilles (le client refuse tout objet en `Metadata` de ces cases).
- **Fiche au survol dans l'Aperçu** : `SlotMouseEntered` / `SlotMouseExited` sur les grilles de l'Aperçu → `ApercuTab.hover` ; la colonne Métiers (`#ApMetView`) laisse la place à `#ApItemView` (icône, nom et rareté en couleur, phrase, 8 lignes de bonus, protections en turquoise). Seulement pour les objets d'artisan.
- **Protections (2026-12-07, demande de l'utilisateur)** : 6 bonus `RES_FEU`, `RES_GIVRE`, `RES_FOUDRE`, `RES_POISON`, `RES_PROJ`, `RES_CHUTE` (cause de dégâts du jeu : Fire, Ice, Lightning, Poison, Projectile, Fall), valeur 1 % + 0,08 %/niveau × rareté, cumul plafonné à 60 % (chutes 80 %), appliqués dans `CombatStatsSystem.applyEnduranceDefense`. Plaques : projectiles, feu, givre, foudre ; cuir : chutes, poison, givre, projectiles ; tissu : feu, givre, foudre, poison ; jambières : toujours chutes ; boucliers : projectiles, feu. Atelier : une seule carte « Protections possibles » (panneau à 7 cartes).

## 6 quinquies. Tenues des artisans (2026-12-07)

- Demande de l'utilisateur : « tu peux commencer à faire les tenues de chaque PNJ métier ». Une **tenue simple de travail par
  atelier**, en 4 pièces (tête, haut, mains, bas), générée par `scripts/armures/gen_tenues_artisans.py` (`armor_kit`, 2 px par
  unité, aucune face coplanaire). IDs `Armor_Artisan_<Atelier>_<Piece>` (Scierie, Fonderie… Arcanes), modèles sous
  `Items/Armors/Artisans/<Atelier>`, items sous `Armor/Artisans`. `Atelier.armor()` les donne au PNJ (le champ « outfit »
  des tenues vanilla est retiré).
- Réservées aux PNJ : qualité Commune, aucune recette, aucun butin, **hors économie** (`gen_economie.excluded_reason`).
- Scieur : bonnet vert, chemise à carreaux, bretelles, hachette · Fondeur : bandana et lunettes, grand tablier brûlé,
  gantelets · Armurier : bandeau, tablier clouté, marteau et tenailles, brassards · Cuisinier : toque, veste croisée, foulard
  rouge, tablier, louche, pantalon pied-de-poule · Tanneur : feutre bas, tablier taché, longs gants · Sellier : casquette,
  gilet de cuir, alênes, bottes de cavalier · Tisserand : fichu, tunique de laine bleue, bobines · Tailleur : béret, gilet
  bordeaux, ruban mètre, pelote d'épingles au poignet gauche · Charpentier : grand feutre, gilet de toile, ceinture à outils
  (marteau, scie) · Tailleur de pierre : calot, tunique poussiéreuse, tablier de toile, maillet, genouillères · Ferronnier :
  calotte de cuir à oreillettes, tablier aux rivets de cuivre, chaîne · Ébéniste : casquette et crayon, tablier vert, mètre
  pliant · Alchimiste : capuche et lunettes, robe violette, ceinture à fioles · Jardinier : chapeau de paille, salopette,
  sécateur · Pêcheur : suroît, ciré jaune, bottes hautes · Arcaniste : chapeau pointu étoilé, robe bleu nuit, grimoire.
- À vérifier en jeu : chapeaux et cheveux (la coiffure reste sous le chapeau, elle peut dépasser), place des outils à la
  ceinture, robes de l'Alchimiste et de l'Arcaniste en marchant.
- **v2 du 2026-12-07** (« améliore le design des tenues ») : cols de chemise, poche de poitrine, manches retroussées,
  coutures et patte de boutonnage, pantalons à pli, poche et revers, bouts de chaussure, poche et nœud du tablier dans le
  dos ; accessoires en plus : épaulières du Fondeur, torchon du Cuisinier, bandoulière et besace de l'Alchimiste, pèlerine
  de l'Arcaniste, poches et couteau du Pêcheur, transplantoir du Jardinier.

## 6 sexies. Établis dédiés (2026-12-07, v2 le 2026-12-09 : posables seulement)

- Décisions de l'utilisateur : on l'**achète à l'artisan** et on le **pose soi-même** ; **jamais posé automatiquement à
  côté du PNJ** (2026-12-09 : « c'est un bloc posable seulement », annule l'essai du 2026-12-07 où l'établi servait aussi de
  décor du poste).
- **v2 (captures d'un autre serveur, « adapté et réaliste »)** : établis à l'échelle de ceux du jeu, **2 blocs de large vers
  -X** (x de -48 à 16), 1 bloc de profondeur, 1 à 3 de haut, garnis d'objets. Scie circulaire sur banc cerclé de fer et table
  de billes, four de fonderie en pierre sombre (gueule en arc pleine de braises, creuset, cheminée de 3 blocs, tenailles
  pendues), établi d'armurier en fer noir (outils pendus au panneau du fond, bois sous le plateau, enclume sur son pied), four
  à pain en dôme de plâtre (arc de brique, cheminée, bois de chauffe dans la base) avec un comptoir garni, cadre de tannage
  (peau lacée en X), établi de sellier (étagère à bobines, selle sur chevalet), métier à tisser (chaîne, toile bleue, battant,
  lisses, tonneau de bobines), table de tailleur (casier à bobines, étoffe drapée, mannequin en robe), établi de charpentier
  (étau, plan bleu, outils pendus, tonneau), banc de tailleur de pierre (palette de pierres taillées), établi de ferronnier
  (portique à chaîne, meule à eau), établi d'ébéniste (chaise en cours, armoire à finir), table d'alchimie (bocaux, alambic,
  chaudron sur trépied), table de rempotage (étagère de pots, tonneau d'eau, râteau), table du pêcheur (filet, flotteurs,
  caisse de glace, cannes), autel arcanique (stèle au cercle de runes, orbe sur colonne).
  Textures des blocs du jeu (1 px par unité ; pierres désaturées puis teintées en gris, option `tone`), hitbox en plusieurs
  boîtes comme le jeu, contrôle des faces coplanaires à la génération (0).
- **v3, essai sur la couture (2026-12-09 : « analyse bien le Bench_Armor… les bench que tu as créés sont vraiment pas ouf…
  pour le test occupe-toi du bench de couture, base-toi sur l'armor en l'améliorant » ; « n'hésite pas à utiliser des objets
  du jeu »)** : `scripts/ateliers/gen_etabli_couture.py` sur le kit `scripts/ateliers/blocky_kit.py`, qui **assemble des
  modèles du jeu** (lus dans Assets.zip, mis à l'échelle, textures réunies en un atlas, aperçu et icône). Base = l'établi
  d'armure du jeu (`Blocks/Benches/Armor` : plateau, pieds en X, traverse, poteau incliné, barre d'épaules), sans gantelets,
  marteau, vis, étau, bouclier ni armure ; dessus : tunique de lin du jeu (`Items/Armors/Linen/Chest`, ×0,42) sur la barre
  d'épaules, mètre ruban, **tête en bois du Mannequin** (PNJ du jeu, ×0,3) en haut du poteau, coiffée de la **capuche de
  lin du jeu** (`Items/Armors/Linen/Head`, 2026-12-09) ; sur le plateau : rouleaux
  d'étoffe du jeu (Wool_Bolt rouge, Cotton_Bolt bleu), chute de soie (Fabric_Scrap), **ciseaux du jeu** à plat dessus, pelote
  de soie (Silk_Ball), bobines et pelote à épingles peintes (2 px par unité, comme les petits objets du jeu) ; dessous :
  rouleaux vert et blanc. **3 blocs de large** (2026-12-09 : « améliore encore, essaie 3 blocs de largeur ») : case de base
  au milieu (x de -48 à 48), la table du jeu décalée d'un bloc vers +X, et à gauche un **casier à étoffes** = deux étagères du
  jeu empilées (`Village/Shelf_Box`, 2 blocs de haut) remplies de piles de coupons pliés (rouleaux du jeu à plat, 14 teintes
  dont soie et lin), lanterne du jeu dessus (lumière #ffc77a, rayon 7) et deux coupons. Hitbox = celle de l'établi d'armure
  décalée + le casier + la lanterne ; `Opacity: Transparent` ; icône recadrée (échelle 0,27). Le kit partage une texture
  du jeu réutilisée (une seule place dans l'atlas).
  Zone de texture d'une face dans le format (vérifiée sur tous les modèles du jeu, `blocky_kit.uv_corners`) : le point
  (u, v) de la face va en offset + R(±u, ±v), signe − sur l'axe retourné (mirror), R = rotation « angle » dans le sens
  horaire ; le kit signale toute face qui lirait hors de son image. Repères du
  format vérifiés : un enfant se place depuis le **centre de forme** de son parent (offset compris). `gen_etablis.py` garde
  l'objet de la couture et délègue le reste (`DEDICATED`). Les 15 autres restent en v2 **en attendant l'avis de
  l'utilisateur** sur cet essai.
- **v3 pour les 15 autres (2026-12-09 : couture validée, « c'est bien mieux » ; « maintenant que tu as compris ce que je
  voulais, tu peux améliorer les autres bench »)** : `scripts/ateliers/gen_etablis_v3.py`, même méthode. Chaque établi =
  un **établi du jeu** sur les 2 cases de droite + un **3e bloc à gauche** fait de meubles et d'objets du jeu (3 blocs de
  large, case de base au milieu) :
  Scierie = Lumbermill + tas de grumes (textures de rondins du jeu) et hache ; Fonderie = Furnace allumé + caisse de
  lingots, minerais ; Forge (armurier) = Armory + mannequin de l'établi d'armure redressé sur un poteau, bouclier ;
  Ferronnerie = Weapon + caisse de barres de fer, seau d'eau ; Cuisine = Cooking + tonneau (pain, fromage), sac, oignon ;
  Tannerie = Tannery + cuve (chaudron), cuir ; Sellerie = Workbench + selle du cheval du jeu sur un chevalet ; Tissage =
  Loom + sac de coton sur une caisse, laine, pelote ; Charpente = Carpenter + piles de planches, planches debout ;
  Maçonnerie = Builder + palette de pierres taillées (grises), pic ; Ébénisterie = Workbench2 + chaise, planches ;
  Alchimie = Alchemy + casier à fioles, chaudron ; Jardin = Farming + jardinière à buisson, graines, houe ; Pêcherie =
  comptoir du village + poissons, séchoir à poissons, caisse à nasse, cannes, seau ; Arcanes = ArcaneTable allumée +
  socle de pierre et cristaux violets. Hitbox automatique (une boîte par case, `blocky_kit.auto_hitbox`), lumières
  (`LIGHTS`), icônes recadrées pour 3 blocs. Noms revus : Billot du scieur, Fourneau de cuisine, Charrette du jardinier,
  Étal du pêcheur, Table arcanique. `gen_etablis.py` écrit les objets et délègue modèles, hitbox et icônes (`DEDICATED`) ;
  ses fonctions v2 ne servent plus.
  **Détails** (2026-12-09 : « c'est vraiment beaucoup mieux ! améliore-les tous, plus de détails et d'éléments ») :
  `EXTRAS` de `gen_etablis_v3.py` (et la fin de `gen_etabli_couture.py`) ajoutent 3 à 6 objets du jeu par établi, posés
  sur les plateaux, les étagères basses, au sol devant et sur le 3e bloc : seaux (eau, mortier = texture lait), bougies,
  encrier, notes, assiette, crochet, bobine de fil (Sinue), sac en papier, légumes, tarte, viande, outils (marteaux,
  pelle, racloir, brosse, houe, hache) et pièces tirées d'autres établis du jeu (`piece` : scie du Workbench2, sciure et
  marteau du Carpenter / Workbench).
- **Cases annexes** : `BlockOperations.setBlock` / la pose par le joueur créent les cases annexes d'après la hitbox, et les
  retirent avec la case de base.
- **Plus de pose automatique** : `guards/ArtisanBenches` ne fait plus que **nettoyer** les établis posés par un jar de l'essai
  du 2026-12-07 (case gardée dans `Post.bench`) : la ronde lente les retire une fois puis oublie la case.
- **Compétence obligatoire** (décision du 2026-12-07 : « on peut use nos bench grâce aux compétences ; sans les compétences
  on peut juste parler au PNJ ») : F sur un établi (du poste ou d'un joueur) n'ouvre l'atelier qu'avec un des métiers à
  parchemin de ses onglets (ou Artisanat) ; sinon message « Il faut la compétence … Sans elle, parlez à l'artisan : il
  fabrique pour vous ». Avec la compétence : `AtelierPage` en mode établi (mêmes recettes, niveau, durées et file, **sans
  coût d'artisan**) ; les règles de la parcelle s'appliquent. Il se casse comme un bloc ordinaire.
- **Établis du jeu bloqués** (même décision : « empêche l'interaction avec les anciens bench vanilla ») :
  `CraftingRestrictionSystem` annule F sur tout bloc qui porte un Bench du jeu (établi, four, feu de camp, recyclage,
  constructeur…), sauf ceux du mod (`CraftingConfig.MOD_BENCHES` : Forge Divine, Statue des Classes).
- **Boutique** : chaque artisan le vend à tous les rangs (`gen_metiers.py`, stock 2). Prix dans `prix.json` (Meubles &
  décoration) : 2 000 (Scieur, Cuisinier, Tanneur, Charpentier, Tailleur de pierre, Jardinier, Pêcheur), 3 000 (Sellier,
  Tisserand, Tailleur, Ébéniste), 4 000 (Fondeur, Armurier, Ferronnier), 5 000 (Alchimiste), 8 000 (Arcaniste).
- À vérifier en jeu : pose par le joueur (aperçu, côté de la 2e case, refus si pas de place), cases annexes (F et casse
  sur la 2e case et sur la cheminée), lumière, message sans compétence, établis du jeu refusés, nettoyage des établis
  posés par l'essai à côté des artisans.
- **Rappel du 2026-12-09** (« les nouveaux bench sont à utiliser avec les compétences : bloquer les anciens bench, seul le
  possesseur de la compétence métier peut utiliser le bench ») : déjà en place (ci-dessus), revérifié. Seul changement :
  **Artisanat** (passe-partout de ~17 classes, dont le Marchand) ouvre toujours tous les établis **sauf la Forge divine**,
  métier légendaire réservé à qui l'a appris (`Etablis.holds`, utilisé par `canWork` et `AtelierPage.hasKey` ;
  `CraftingRestrictionSystem` pour le bloc `Bench_Forge_Divine`).

## 6 septies. Bannières de métier (2026-12-09)

Demande : « crée une bannière pour chaque métier », précisée : **des blocs posables à part, jamais sur les établis**, et
**à poser au sol**. `scripts/ateliers/gen_bannieres_metiers.py` : 12 bannières sur pied `Eldanior_Banniere_Metier_<Id>`,
une par `Profession` (Charpenterie, Forge, Cuisine, Cuir, Couture, Maconnerie, Ebenisterie, Alchimie, Jardinage, Peche,
Arcanes, ForgeDivine).
- **Modèle partagé** `Blocks/Eldanior/Banniere_Pied.blockymodel` (une texture par métier) : pied en croix (socle, deux
  pattes à sabots d'or), hampe de bois de ~4 blocs, pommeau et pointe d'or, traverse à embouts d'or devant la hampe (côté
  +z, la face avant comme les établis). Le tissu est celui des bannières de famille (`scripts/familles/gen_bannieres.py`,
  importé) : trois pans Cloth/Cloth2/Cloth3 balancés par l'animation vanilla Banner_Swing ; il pend jusqu'à ~0,7 bloc
  du sol, le pied reste visible. Environ 4,4 blocs de haut.
- **Tissu** : champ à la couleur du métier, bordure, chevrons et losange d'or ; à la place de l'écu, un **médaillon d'or
  sur fond parchemin** portant l'icône du jeu de l'outil ou du produit (hachette, marteau, pain, cuir, cisailles, pioche,
  chaise, potion, pousse, poisson, bâton de cristal, lingot divin).
- **Bloc** : `Support` Down (posé au sol), `VariantRotation` NESW, hitbox `Eldanior_Banniere_Pied`
  (`Server/Item/Block/Hitboxes/Furniture/`) : pied, hampe, tissu. Catégorie `Eldanior_System.Autres` + `Furniture.Signs`,
  qualité Rare.
- **Vente** : 500 (`prix.json`, Meubles & décoration) ; chaque artisan vend la bannière de son métier dans sa boutique
  (`gen_metiers.py`, `BANNIERE`, stock 4). La bannière Forge divine n'est vendue par personne (mode créatif seulement).
- Non vues en jeu : pose au sol, orientation (tissu côté joueur), balancement, hitbox.
