# Suivi : ce qui reste à faire

## 0 quater. Carte du monde retirée (2026-12-26) — compilé, jar non reconstruit, rien vu en jeu

- [x] Supprimés : onglet « Carte » du menu système, fiche « Carte du royaume » de `/es admin` et son moteur, export du terrain,
  images et scripts. Sauvegarde d'avant : ref git `refs/sauvegardes/avant-suppression-carte`.
- Gardés : la carte du jeu (touche M) et ses marqueurs (zones, Boss Mondial, failles, cibles suivies).
- [ ] **[test]** barre d'onglets du menu système sans « Carte » ; carte du jeu normale, avec ses marqueurs.

## 0 ter. Avertissements (2026-12-26) — compilé, démarrage vérifié sur un serveur isolé, jar non reconstruit, rien vu en jeu

- [x] **Code** : 0 avertissement javac et 0 pour l'analyseur Eclipse/VS Code (361 avant : code mort, imports, paramètres inutilisés).
- [x] **Démarrage du serveur** : clés obsolètes, reculs dépréciés, traductions qui redéfinissaient celles du jeu, animations de PNJ
  manquantes (`scripts/npcs/gen_animations_manquantes.py`, à relancer après un générateur de modèle), combos Luo trop imbriqués
  (coups dans des fichiers `Luo_Coup_*`).
- [x] **Cadre de la cible** : erreur « Incorrect store for entity reference » en boucle au changement de monde.
- [ ] **[test]** PNJ civils, maîtres et Senseis : l'immunité à l'environnement marche de nouveau (clé renommée par le jeu) ; PNJ humains bien habillés
  à l'apparition (modèle `Eldanior_Humain`) ; combos des katanas Luo ; recul de la baïonnette et des crosses de Colt.
- [ ] **Décision** : 947 identifiants en minuscules (`skill_page_…`, `rune_page_…`) signalés au démarrage. Les renommer peut rendre inconnues
  les pages déjà dans les inventaires et les coffres.

## 0 bis. Fenêtre `/es admin` v2 (2026-12-26) — compilée, jar non reconstruit, rien vu en jeu

- [x] **Nouvelle fenêtre** `Admin/Admin.ui` (`scripts/admin/gen_admin_ui.py`, style du menu système, aucune nouvelle image) : catégories
  à gauche, cartes sur 2 colonnes qui défilent (plus de pages), recherche, sous-vues en pastilles, fiche et gestes à droite.
  L'intendant garde `Intendant/Intendant.ui`. Seul ce qui change part au client (`DiffUi`).
- [x] **Joueurs dans un autre monde** (donjon de faille, instance) : lus et modifiés sur le thread de leur monde (`gui/AdminPlayers`).
  Avant : « Données indisponibles » et tous les gestes en échec.
- [x] **Données › Tout** : commerce, classements, noblesse, Église et ordres vidés aussi en mémoire (la sauvegarde les réécrivait).
- [x] Classe **Marchand** ajoutée aux classes à donner ; nombre de groupes exact (comptait la moitié des joueurs groupés).
- [x] **HUD de duel** : image de la barre de vie introuvable (`HPFill.png` est dans `Party/`).
- [ ] **[test]** ouvrir `/es admin` ; recherche ; défilement ; gestes sur un joueur en donjon ; HUD de duel.
- [ ] **Données › Tout** : d'autres registres (prêts, primes, familiers, quêtes des maisons…) peuvent être réécrits à l'arrêt du serveur.
- [ ] **Atlas des objets plein** (journal client du 2026-12-21 : 363 images refusées : lettres des plaques de nom, butins, bijoux,
  pages et runes) : à réduire (armures : 46 Mpx).

## 0. Optimisation et nettoyage (2026-12-23) — compilé sans warning, jar reconstruit, rien vu en jeu

- [x] Sauvegarde de l'état d'avant : ref git `refs/sauvegardes/avant-optimisation` (fichiers non suivis compris).
- [x] **Cadences buggées** : 11 systèmes (noms des monstres, mort forcée, peur draconique, auras de dignité, runes, barrière
  du royaume, plaques des joueurs, emblèmes orphelins, nettoyage des quêtes PNJ) avançaient leur minuteur une fois par
  groupe d'entités au lieu d'une fois par tick : certains PNJ ou joueurs n'étaient jamais traités. Remplacé par
  `TickGate.every(store, ref, secondes)` (sans état, par monde, charge étalée).
- [x] **PNJ moins coûteux à chaque tick** : niveau des monstres limité aux PNJ sans niveau (requête), `MobXP` et
  `GuardType.fromRole` mis en cache, orphelins (postes, familiers) vérifiés 1 fois/s, coffres au trésor vérifiés avant
  d'être différés.
- [x] **Code mort** (analyse du bytecode, ~120 membres) : 53 `canGeneratePermission()` (n'existe plus dans le moteur), aides
  jamais appelées, Instinct de Survie : message de radar jamais affiché (retiré). Gardés : méthodes derrière un
  interrupteur (`AUTO_TECHNIQUES`, `ANCHOR_ON_CURSOR`) et celles de la refonte des titres.
- [x] **Build** : plus de jar de sources (134 Mo) ni de javadoc ; ressources copiées une seule fois ; `.bak`/`.bbmodel` hors
  du jar ; modèles, animations et particules sans espaces dans le jar (126 → 62 Mo, src/ inchangé) ; `.ui` sans
  indentation ni commentaires (mêmes numéros de ligne).
- [x] **Données en JSON plutôt qu'en Java généré** (`src/main/resources/eldanior/`, lues au démarrage, contenu vérifié
  identique à l'ancien Java) : classes (`catalogue_classes.json`, 932 classes), arbres de talents (`talents.json`), pages de
  compétences + métiers (`pages_competences.json`), migration des passifs (`passifs_migration.json`), dégâts des runes
  (`degats_runes.json`), butin des monstres (`butin_monstres.json`), tables des coffres (`tables_butin.txt`). Les
  générateurs (`class_catalog.py`, `talents.py`, `gen_passifs.py`, `gen_degats_runes.py`, `gen_butin.py`,
  `gen_coffres.py`…) écrivent ces fichiers ; ne pas les éditer à la main.
- [x] **Journal** : tous les `System.out/err` et `printStackTrace` passent par `EldaniorLogger` (erreur = classe, message et
  première ligne du mod ; trace complète en mode debug).
- [x] **Plaques de nom** : `util/Plates.set` ne renvoie plus une plaque identique (20 endroits : monstres, boss, PNJ,
  mannequins, corps, familiers…).
- [x] **Hologrammes supprimés** (2026-12-26) : `/es hologram`, catégorie de `/es admin`, classements d'arène flottants et
  chargement au démarrage. Gardés : silhouette de l'esquive et texte flottant des failles.
- [x] **PNG recompressés sans perte** : `java scripts/outils/OptimPng.java` (meilleur filtre par ligne, pixels vérifiés
  identiques) : 102 → 89 Mo. À relancer après un générateur qui écrit des PNG.
- [ ] **À voir en jeu** : noms des PNJ à titre, auras/peur draconique, barrière du royaume, étincelles des coffres, modèles
  et interfaces qui s'affichent normalement (assets compactés), textures/icônes (PNG recompressés), choix de classe,
  arbres de talents, pages de compétences, butins de coffres et de monstres (données lues depuis le JSON).

## 0. Refonte des titres et des succès (2026-12-20) — compilé sans warning, jar NON reconstruit, rien vu en jeu

- [x] Décisions : titres = succès (pas séparés), aucun effet sans titre équipé, titres de stats révocables, tout faire.
- [x] Catalogue `scripts/titres/conception.py` → `gen_titres.py` → `titres.json` (134 titres, 413 rangs) ; 445 classes supprimées.
- [x] Un seul titre actif, passif de titre, Surhumain, affinité de classe, détenus, « premier », épreuves, cachés, compteurs.
- [x] Onglet Titres refait (v2) : titres OBTENUS seulement (rien sur ce qui reste à débloquer), pas de catégories, une ligne
  par titre qui défile, recherche, fiche avec effets en pastilles, Équiper / Retirer (délai 5 min).
- [ ] **À voir en jeu** : onglet, défilement, recherche, annonces, effets du titre équipé, migration d'un ancien personnage
  (détail au § 8 de `docs/plan-titres.md`).

## 0. Techniques martiales et consommables « Magic Emperor » (2026-12-20) — compilé, jar NON reconstruit, rien vu en jeu

- [x] **Bug T** : la touche T plantait si la rune était rangée au-delà de la 6ᵉ case du sac (« Slot is outside capacity! 8 >= 6 ») : corrigé dans Competences.java.
- [x] **Techniques muettes** : sans cible, plusieurs techniques dépensaient le Ki sans rien montrer ; elles frappent désormais dans le vide avec un message (Doigt de la Mort, Doigt du Tonnerre, Toucher Dévorant, Sceau des Deux Lunes, Main Fantôme, Sceau du Visage Démoniaque).
- [x] **Refonte vague 1 (figures)** : phénix de feu, dragon spectral, dragon d'or, qilin (gen_figures_martiales.py, Figure.java) ; 9 techniques refaites en phases avec gestes dédiés (Phénix Dévoreur de Ciel, Paume et Rugissement du Dragon Revenant, Griffe/Hurlement du Dragon Spectral, Envol du Dragon Démoniaque, Griffe du Dragon Dévorant, Pied et Poing du Qilin). **À voir en jeu** : taille et orientation des figures, battement d'ailes, flammes sur les os.
- [x] **Refonte vague 2** (2026-12-20) : les 26 autres techniques refaites en phases, chacune montre ce qu'elle fait.
  - Nouvelles figures : mains géantes (ombre, sang, or), masque de démon, croissants de Ki (blanc, blanc vertical, sang, pourpre, ombre, or vertical), lance de Ki, aiguille du vide, œil du vide, orbe de foudre, dragon-tempête (modèle du dragon spectral + éclairs).
  - Particules : Arts_Flamme_Or (flammes d'or), Arts_Petales (pétales roses qui tombent).
  - Gestes martiaux au lieu des gestes de grimoire : MainSaisie, Etreinte, PaumeFrappe, Cri, Moisson.
  - Toutes s'exécutent sans cible.
  - **À voir en jeu** : orientation des mains et des croissants (paume / convexité vers l'avant), taille des figures, pluie de pétales.
- [x] **Recharge par touche** (signalé le 2026-12-20) : changer de compétence sur E/R/T montrait la recharge de l'ancienne. La barre du HUD (SkillBarHud) et la touche T notent maintenant la recharge par compétence (racine de lancer, même clé que le moteur). **À vérifier en jeu.**
- [x] **Phénix sur T qui ne part pas** (signalé le 2026-12-20) : le moteur ne relit la rune que dans les cases E/R (section -11) ; sur T le contexte « sac de runes » ne lui donnait ni coût ni recharge et aucun lancer n'apparaissait au journal. Competences : contexte simple, coût et recharge payés par le mod, journal à chaque étape (« [Competences] T pressee », « T : Rune_X lancee », « [RuneSpell] technique X lancee ») et **secours** : si la chaîne du moteur n'atteint pas le sort en 0,7 s, le mod le lance lui-même (sans double lancer). **À vérifier en jeu**, journal à relire si ça rate.
- [x] **Figures animées** (2026-12-20) : SpellFx.spawnStatic n'ajoutait aucun ActiveAnimationComponent, les figures glissaient sans doute figées. Elles jouent maintenant leur vol en boucle (« Idle ») et les sorts changent d'état : phénix (cri en jaillissant, battements, piqué plané avec coups d'ailes, se cabre et crie 0,4 s avant d'exploser), dragons (plané en piqué, sur place en virage, secousse à la morsure ou au rugissement), qilin (cabré en sortant, galop, charge cornes basses, coup de tête à l'impact). **À voir en jeu.**
- [x] **Techniques d'épée, 3ᵉ vague** (2026-12-20) : les 7 incantations sont réécrites en étapes, comme la signature d'épée du jeu (Vortexstrike).
  - **La lame** laisse une traînée de couleur (Server/Entity/Trails/Arts_Lame_Blanche/Or/Pourpre/Lune/Azur) doublée de la distorsion du jeu, et luit pendant la préparation.
  - **Caméra et sons** : la caméra suit chaque coup (Sword_Stab, Sword_Spin, Sword_Swing_Vertical…) et les sons sont ceux des coups spéciaux d'épée.
  - **Synchronisation** : le sort part à l'image d'impact du geste. Avant, Brise-Ciel, Envol Explosif et Sceau de l'Espace attendaient encore 0,4 s après le geste.
  - **Lame de la Voûte** : la garde est maintenant vraiment tenue 2 s ; avant, le personnage ne gardait rien.
  - **Brise-Ciel** : nouveaux gestes LameLevee et LameAbattue (lame levée à deux mains, puis abattue en fente avant).
  - Définitions : `epee_*` dans scripts/runes/familles/arts.py.
  - **À voir en jeu** : orientation de la traînée sur le katana (os Handle, décalage 0,8), luminosité des couleurs, geste LameAbattue avec une épée en main.
- [x] **Techniques à mains nues, 4ᵉ vague** (2026-12-20) : les 28 autres techniques gardent leurs gestes et leurs temps, mais l'incantation passe en étapes (table `HABILLAGE` dans scripts/runes/familles/arts.py).
  - **Traînée sur le membre qui frappe** (R-Hand, L-Hand, pieds), aux couleurs de l'école : Server/Entity/Trails/Arts_Trace_Ombre/Sang/Or/Feu/Foudre/Fleurs/Ki.
  - **Aura dans les mains** pendant la préparation et le geste : Ki spectral, sang, flamme d'or, braises, éclairs, pétales.
  - **Caméra** : celle du lanceur encaisse l'impact à l'image où le coup porte.
  - **Ruées** (Envol, Paume de l'Ombre Sanglante, Ombre de Sang, Pas des Mille Reflets) : sillage de distorsion et trait de vitesse des ruées de dagues du jeu.
  - **À voir en jeu** : plan des traînées sur les mains (Roll 90, comme les lames), taille des auras sur les mains.
- [x] **Réalisme, 5ᵉ vague** (2026-12-20) :
  - **Sillages sur les figures** (scripts/runes/arts/gen_figures_martiales.py, champ `sillages`) :
    - le phénix traîne des flammes au bout des ailes (Large_Flame) et de la queue ;
    - les dragons laissent un sillage à la couleur de leur école au bout des ailes et de la queue (Server/Entity/Trails/Arts_Sillage_*) ;
    - le qilin laisse des flammes à chaque sabot ;
    - les mains, croissants, lances, aiguilles et orbes laissent eux aussi un sillage.
  - **Sons liés à l'animation** (champ `sons`) : battements d'ailes du phénix, vol plané, ailes des dragons, galop du qilin, cri quand il se cabre.
  - **Éclats du bloc réellement frappé** : chaque impact au sol des sorts (poussière `Block_Land_Hard_Dust` / `Block_Break_Dust`, 72 fichiers) envoie en plus les particules natives du bloc sous le point d'impact (`SpellFx.debris`), et les failles de `MartialTerrain.fissure` aussi.
  - **À voir en jeu** :
    - l'orientation des sillages sur les figures ;
    - le volume des sons ;
    - les éclats de bloc (le serveur n'envoie jamais ce paquet lui-même : c'est une première, à surveiller dans le client.log).
- [x] **Réalisme, 6ᵉ vague : lumières et traces** (2026-12-20, `Lumieres.java`, modèles générés par gen_figures_martiales.py) :
  - **Lueur** : pendant toute technique martiale, le combattant éclaire le décor à la couleur de son école (8 s au plus). École par technique : `ArtsMartiaux.ECOLES`, générée par arts.py.
  - **Éclat** : chaque impact lourd (chaque tremblement de caméra d'une technique) éclaire violemment les alentours pendant 0,2 s ; la foudre clignote comme un arc électrique.
  - **Traces au sol** de quelques secondes (`Arts_Residu_<École>`) :
    - feu : sol qui brûle et grésille ;
    - or : flammèches dorées ;
    - foudre : arcs qui crépitent, puis le tonnerre gronde ;
    - Ki : poussière dorée ;
    - ombre : brume d'âme ;
    - sang : gouttes de sang ;
    - épée : éclats qui scintillent.
  - **À voir en jeu** :
    - la force des lumières (rayon 16 pour les éclats, 7 pour les lueurs) ;
    - la taille du sol en feu (Fire_AoE à 0,45) ;
    - le volume du tonnerre ;
    - que les traces disparaissent bien avec leur entité.
- [ ] Création des techniques de docs/plan-manhwa-arts-martiaux.md (après validation du plan).
- [x] **Ajustement du 2026-12-21** (`docs/plan-degats-rarete.md` § 7) :
  - unité 5 (Divin = 50) ;
  - PV virtuels des monstres inchangés (× 0,5 annulé à la demande de l'utilisateur) ;
  - écart de niveau adouci, gardé : ×1 → ×3 sur 300 niveaux d'avance, le monstre garde ses PV virtuels.
- [x] **Dégâts fixés par la rareté : FAIT le 2026-12-21.** Compilé, vérifié par le simulateur ; non testé en jeu. Détails et choix dans `docs/plan-degats-rarete.md` § 6.
  - **Compétences** :
    - `Degats.java` remet chaque coup direct d'une rune au barème (coefficient × 10) ;
    - 330 coups des sorts triés : direct / `Degats.zone` (plafond 1,5) / `Degats.effet` (inchangé) / `Degats.rapport` (bonus gardé) ;
    - table `RuneDegats.java` générée par scripts/equilibrage/gen_degats_runes.py (rune_tool new la régénère).
  - **Intelligence** = +0,5 % de dégâts magiques par point (stat `INTELLIGENCE_DAMAGE`) ; la Force ne compte plus sur la magie.
  - **Armes** :
    - scripts/equilibrage/gen_degats_armes.py : 148 armes, du mod et vanilla obtenables (copiées dans le mod), au barème ;
    - attaques spéciales en Java au barème de l'arme tenue.
  - **À relancer** : `gen_degats_armes.py` APRÈS tout générateur d'armes (weapon_catalog, gen_divines, gen_luo_katanas…), qui réécrivent les dégâts.
  - **À voir en jeu** avec `/es combat log`.
- [ ] (ancienne note) dégâts des compétences fixés par la rareté :
  - Toutes les compétences (runes de magie, techniques martiales, compétences de classe…) font des dégâts de base selon leur seule rareté : Commun = 1, Rare = 2, etc.
  - C'est le système de stats qui fait monter les dégâts : la Force pour le physique et le martial, l'Intelligence pour la magie.
  - Aujourd'hui, certaines compétences ont des dégâts en dur (ex. 450 pour le Phénix) : elles deviennent trop fortes par rapport au reste.
  - À faire :
    - recenser les dégâts de toutes les compétences ;
    - les ramener au barème ;
    - garder les différences dans la mécanique (zone, contrôle, durée), pas dans les chiffres ;
    - aligner rune_rules.json et le skill rune-skills-system.
  - Barème décidé : Commun = 1, Rare = 2, Divin = 10.
    - Proposition pour le reste, à confirmer : Peu commune 1,5 ; Épique 3 ; Unique 4 ; Légendaire 6.
  - **Seuls les dégâts directs** passent au barème : le coup d'épée, le coup de la technique, chaque coup d'une technique à plusieurs coups.
  - **Ne changent pas** : les dégâts de feu (brûlure), d'explosion, d'effets et de statuts (saignement, poison…).
  - **Les armes suivent le même barème** (2026-12-21).
  - Analyse et proposition : `docs/plan-degats-rarete.md`, 6 décisions à prendre.
    - L'Intelligence ne donne aujourd'hui que du mana.
    - « 1 » doit être un coefficient (coup de l'épée de fer = 10).
    - Recharges et coûts à revoir.
    - Explosions à encadrer.


- [ ] **À valider** : `docs/plan-manhwa-arts-martiaux.md`, 30 techniques tirées d'autres manhwa (déplacement 8, épée 9, Ki 7, renforcement 6) et question d'une 5ᵉ sorte « mains nues ». Rien n'est codé.
- Techniques martiales : 35, réservées aux 8 classes martiales, avec un niveau requis. Manuels Eldanior_Manuel_Luo_<Id> (Arts
  Martiaux), runes dans Empire Luo › Runes.
  - Les anciens manuels de magie de ces techniques sont supprimés : un exemplaire déjà ramassé devient un objet inconnu.
  - À tester : apprentissage par une classe martiale, refus pour une autre classe, refus sous le niveau requis.
- Consommables : 54 objets (pilules, herbes, trésors, encens, talismans, jade, poudre, souffle du dragon, ver du serment).
  - À tester : prise en 1 s (clic droit maintenu), un refus laisse l'objet, percée une fois par 24 h, purification une fois
    par semaine, ginsengs (+vie permanente), phénix (pas en duel ni en faille), garde lié du Ver du Serment, encens et
    méditation.
  - Pas fait : cueillette dans le monde, sources propres aux boss mondiaux, flamme dans l'établi (+25 % de rareté).

Mis à jour le 2026-12-15. Détail des travaux : `docs/plan-classes.md`, `docs/plan-clan-luo.md`, `docs/plan-bornes-territoire.md`,
`docs/plan-intendant.md`.
Légende : **[validé]** vu en jeu, rien à faire · **[test]** fait, à vérifier en jeu · **[réponse]** j'attends une précision · **[à faire]** pas commencé ·
**[plus tard]** décidé, mis de côté.

## Session du 2026-12-15

- **[fait, à tester] Contenu des maisons nobles** (hors Luo, 10 maisons) : 56 tenues (Recrue, Chevalier, Chevalier royal, Mage, Noble, Patriarche), 10 runes Épiques réservées aux membres, 10 manuels remis à l'entrée, Patriarches branchés, prix et réserve de l'intendant. Runkandel « Capitaine » → Chevalier royal. Tenues refaites le 2026-12-16 avec une identité propre par maison (maisons_kit.py + maisons_styles.py), puis robes et tabards à pans évasés comme les tenues du jeu et accessoires par maison. Détail et tests dans docs/plan-familles.md ; jar non construit.
- **[test] HUD : la pierre de rune au lieu de l'image de la compétence** (« je vois les runes et pas seulement l'image de
  la compétence ») : le HUD montre l'objet caché `Eldanior_SkIcon_<rune>` et retombe sur la rune quand il manque.
  153 runes sur 312 n'en avaient pas (les 146 runes des familles + quelques autres), et les autres gardaient l'image d'avant
  les icônes v2. `gen_icones_competences.py` relancé : 312 objets-icônes. Lame d'Aura (`Rune_AuraBlade`) n'avait aucune
  icône (elle prenait celle de Frappe du Vent) : emblème dédié dessiné. Pour la suite : `rune_tool.py new` et `icons`
  écrivent l'objet-icône, `rune_tool.py check` signale une rune sans icône de HUD. Jar à reconstruire (partie en cours).
- **[test] Runes attribuées aux classes** (« associe les compétences aux classes », puis « les classes ne peuvent avoir au
  maximum une compétence de rang Unique ») : règles dans `scripts/classes/runes_classes.py` (appelé par
  `gen_familles.py classes`, relançable sans rien changer), `classes.json` et `ClassCatalog.java` régénérés.
  - **Plafond Unique** : aucune rune Légendaire dans une classe (elles restent des manuels de butin), au plus **une** rune
    Unique par classe (celle de la lignée la plus proche). Exception gardée : les classes **Divines** gardent leurs runes
    Divines (et Sang de Dragon son Avatar Dragon Légendaire). **[réponse]** à confirmer.
  - Classes Légendaires : à la place de leur rune Légendaire, une Unique de leur thème (Héros → Cercle Runique, Fléau →
    Colère du Titan, Avatar de l'Arc → Flèche des Anciens…) ; les Légendaires du Marchand (qui n'a pas d'Unique) reçoivent ses runes Épiques
    et Rares (Pluie d'Or, Intérêts Composés, Contrat Noir, Caisse Piégée, Appel de la Guilde, Tourelle).
    **[réponse]** créer 3 runes Uniques Marchand ?
  - Une signature d'arme par classe : Lame Rasoir (assassins), Volée (archers), Carreau Colossal (3 arbalétriers), et pour
    les Guerriers selon la lignée : Fracas (Brute, Colosse, Titan, Paladin), Tourbillon d'Acier (Berserker, Ravageur,
    Fléau), Frappe Vortex pour les autres.
  - Télékinésie donnée aux 12 mages Épique+ qui ont déjà une rune Spatiale.
  - Correctif : Contagion était encore un parchemin dans `LootTableConfig` (3 entrées) → manuel, prix 8 000.
  - À voir en jeu : manuels reçus en prenant une classe, runes utilisables (onglet Classes).
- **[test] Icônes des runes refaites** (« améliore les icônes de chaque compétence ») :
  - **Rendu v2** pour toutes les runes (`scripts/runes/rune_icons.py`) : centre plus sombre pour que l'emblème ressorte, halo serré,
    ombre portée, contour épais, traits un peu épaissis (lisibles à 64 px), métal teinté par le type, gravures possibles à
    l'intérieur de l'emblème. Les icônes des **290 runes** qui ont une fiche sont régénérées ; les 15 runes sans fiche (Divines,
    Aura) gardent leur icône.
  - **Emblèmes redessinés** (silhouettes pleines au lieu de traits fins) : tout le Dompteur (chiens, faucon, destrier, cobra,
    ours, loup qui hurle, totem, wyverne, cerf, lion…), et une trentaine d'autres (Cri Sanguinaire, Feinte, Brèche, Iaijutsu,
    Ordre de Charge, Mille Coupes, Quatre Cavaliers, Extinction, Garrot, Saltos, Grappin, Ailes Déchues, Dévoreur du Vide,
    Collet, Flèche de Translocation, Filon, Tourelle, Sérénade, Voix du Continent…). Cor, aile et griffures redessinés pour
    toutes les runes qui les utilisent.
  - À voir en jeu : la barre de compétences et le sac de runes (taille réelle des icônes).
- **[test] Runes propres des familles** (« liste les compétences qu'il nous reste à faire pour avoir un jeu équilibré »,
  puis « fait tous d'une traite ») : **146 runes**, une par lignée du palier 2 (donnée à toutes ses évolutions) et une
  Légendaire par classe Légendaire. Conception dans `scripts/runes/familles/<famille>.py`, emblème dédié pour chacune
  (`rune_icons_familles.py`), Java dans `skills/runes/spells/` (outils communs `Kit.java`), manuel de magie pour chacune,
  classes attribuées dans `classes.json`. Liste complète : `.claude/skills/rune-skills-system/references/library.md`
  (section « Runes propres des familles »).
  - Guerrier 31, Assassin 31, Archer 17, Marchand 16, Dompteur 14, Clerc 14, Barde 14, Mage 9 (Prophète Absolu, Oracle
    Divin, Voix de l'Éternel : feuille de route des classes mages terminée).
  - **Dompteur = invocations de bêtes** (« vois ça comme une compétence d'invocation de bêtes ») : vrais PNJ alliés,
    8 nouveaux rôles `Eldanior_Summon_{Chien,Cobra,Ours,Tigre,Loup_Blanc,Crocodile,Cerf_Sacre,Destrier}` ; faucon et
    wyverne volent (modèle piloté par le code). Les invocations durent plus que la limite de leur rareté (exception admise,
    comme la Meute Spectrale).
  - **Classes Divines** : runes Divines existantes, aucune nouvelle (Marchand → Porte de Babylone, Dompteur → Éveil
    d'Yggdrasil / Réveil de Gaïa, Clerc → Sanctuaire d'Apollon, Barde → Pont Bifrost, Mage → Muspelheim, Chaos,
    Niflheim, Chronos).
  - Prix des 145 manuels ajoutés à `prix.json` selon la règle déjà en place (Commun 300, Rare 2 500, Épique 8 000,
    Unique 30 000, Légendaire 150 000), `gen_economie.py` relancé.
    - **[réponse]** Les 6 runes Uncommon des signatures d'armes (2026-12-13) n'ont toujours pas de prix de manuel : pas
      de palier Uncommon dans la règle (1 000 ?).
  - Technique : `LootTableConfig` dépassait la taille maximale d'une méthode Java (« code too large ») avec les nouveaux
    manuels ; les 6 grandes tables sont désormais construites dans des lambdas (format du fichier inchangé pour les
    générateurs).
  - Compilé sans avertissement, `rune_tool.py check` sans erreur. **Jar non reconstruit, rien vu en jeu.** À vérifier :
    que les nouveaux rôles d'invocation se chargent (log serveur), le chien avec l'attaque du loup, la wyverne
    (Dragon_Fire à l'échelle 0,3), puis quelques runes par famille (dégâts, durées, effets visuels).

## Session du 2026-12-14

- **[test] Alphas** (« crée des alpha (loup alpha, ours etc.) : monstre de base, changer la couleur et augmenter
  légèrement le scale », puis « ajoute aussi les lapins etc. ») : `scripts/monstres/gen_alphas.py` → rôles
  `Eldanior_Alpha_<Id>` (dossier `Monstres/Alphas`), textures recolorées (`NPC/Eldanior/Alphas/`), noms dans `server.lang`,
  `boards/AlphaSpecies.java` (généré). Taille = la plus grande du jeu × 1,3 ; vie × 2,5, dégâts × 1,6.
  - **Prédateurs = boss** (11) : Loup (noir à pointes rouge sang), Ours (noir cuivré), Tigre (blanc), Panthère (noire),
    Hyène (rouge sang), Raptor (noir violet, crête écarlate), Crocodile (albinos), Araignée (violette), Scorpion (obsidienne
    et or), Yéti (bleu nuit), Renard (argenté). Ne fuient plus. Choix au **bloc de poste** (boss de zone, de donjon,
    Mini-Boss, monstre étoilé, et « espèce au hasard »), à leur taille d'Alpha. Jamais dans les contrats ordinaires.
    **Aussi dans la nature** (« les prédateurs alpha peuvent également spawn dans le monde ») : 1 apparition sur 100 de
    leur animal (Wolf_Black et Wolf_White → Loup alpha, Bear_Grizzly et Bear_Polar → Ours alpha, etc.). Jamais à la place
    d'un monstre placé par le mod (contrat, monstre étoilé, boss, invasion) : la décision est prise une tâche plus tard,
    quand ces monstres sont enregistrés.
  - **Paisibles = PAS des boss** (précision de l'utilisateur, même jour) : ils restent paisibles et **remplacent 1 apparition
    sur 100** de leur animal dans le monde (`boards/AlphaSpawns`, seulement à l'apparition, pas au rechargement d'un chunk ;
    pas dans les failles) : Lapin (blanc, yeux rouges ; Rabbit, Bunny), Sanglier (Boar, Pig_Wild), Phacochère (cendre et
    braise), Cerf blanc, Élan des glaces, Bison de cendre, Bélier (laine noire, cornes d'or), Chèvre noire, Antilope dorée,
    Mosshorn cramoisi, Coq noir (Chicken, Chicken_Desert), Dindon royal.
  - **Butins** (« ajoute également des drops de monstres en plus », `scripts/butin/catalog.py`, `gen_butin.py all`) :
    110 objets de plus, rubrique Butin. Une famille par Alpha (prédateurs : 3 butins + trophée aux taux de boss
    60/25/8/2 % ; paisibles : 3 butins à 100/35/10 %, car rares) et une famille « Gibier » pour les animaux qui n'en avaient
    aucun (Lapin, Renard, Sanglier, Cerf, Élan, Bison, Caprins, Antilope, Mosshorn, Volaille ; 30/8/1 %). Prix estimés
    ajoutés à `prix.json` (110 lignes, `gen_economie.py` relancé). Les butins sortent sur un kill de joueur, en plus des
    drops du jeu.
  - Serveur isolé : tout se charge (« Universe ready! »). **Jar non reconstruit** (partie en cours). À vérifier en jeu :
    `/npc spawn Eldanior_Alpha_Loup` et `/npc spawn Eldanior_Alpha_Lapin` (couleurs, taille, nom), la portée des coups des
    grands (Yéti, Crocodile, Ours), un Alpha posé en boss de zone, un Alpha paisible croisé dans la nature (rare !),
    les butins au kill et leurs icônes.
- **[validé] Bijoux** (vu en jeu le 2026-12-14) : 100 colliers et bagues (`scripts/bijoux/conception.py` → `gen_bijoux.py`,
  `docs/bijoux.md`), effets dans les cases de l'Aperçu, obtenus dans les coffres au trésor.
- **[validé] Coffre des boss par un portail** (vu en jeu le 2026-12-14) : `TreasureChest/BossChests`, un coffre au
  premier arrivé, qui disparaît une fois vidé.
  - **[réponse]** Mini-Boss : un petit coffre aussi (`donjon_common`) ?
- **[test] Erreur sur `/es admin`** : le jar avait été remplacé pendant que la partie tournait (`NoClassDefFoundError:
  AdminScreen$Ev`, aussi `QuestTab`, `DuelManager$PendingChallenge`). Pas un bug du code : relancer le monde.
- **[test] « [Suivi] marqueurs - null » 10 fois par seconde** : la carte appelle `TrackMarkers` hors du fil du monde, l'UUID
  du joueur y était lu dans le store (refusé → null). Corrigé : UUID pris sur le `PlayerRef`, `TrackHud.targetsOf(null)` sûr.
- **[test] Expulsion automatique des locations expirées** : un bail échu laisse **24 h** au locataire pour le prolonger à
  l'affiche (il est prévenu une fois s'il est connecté ; l'affiche dit « bail échu, départ dans … »). Passé ce délai, il est
  expulsé comme à la fin d'un préavis (bien remis en état, invités du propriétaire rendus, bien remis en location),
  vérifié toutes les quelques secondes (`Pancartes.checkNotices`). `/es evictall` ne retire plus le **propriétaire** du bien
  (il appelait `evict`, qui effaçait aussi le propriétaire) : il met seulement fin aux locations échues.
- **[réponse] Infobulle d'une rune qui reste après Échap** : les grilles de runes du menu (sac de runes et cases de
  compétence, infobulle du jeu) **n'existent plus** depuis l'onglet Classes (2026-12-01) : les runes y sont des lignes avec
  notre fenêtre de survol, qui fait partie du menu et se ferme avec lui. Je n'ai donc rien trouvé à corriger. Si une
  infobulle reste encore affichée, dire **sur quel onglet et quel objet** : les seules infobulles du jeu restantes sont
  celles des grilles d'inventaire (Aperçu, Poche) ; on pourrait les couper (`InfoDisplay: None`, propriété du client) au
  profit de notre fiche. Code mort repéré : `gui/tabs/RunesTab` (plus aucune grille ne l'appelle).
- **[test] Nighthollow et Swiftquiver** : déjà remplacés par les clans Kage et Hanazakura depuis le 2026-11-10 (plus de
  famille, de duché ni d'objet). Il restait leur nom dans l'histoire des deux clans (fiche de famille) : retiré. La
  conversion des anciennes sauvegardes (`FamilyManager.RENAMED`) reste, elle ne crée rien.

## Session du 2026-12-13

- **[test] Plantage du menu (client 0.8.1, « Incomplete framebuffer Preview »)** : corrigé, confirmé par l'utilisateur.
  Les aperçus 3D (personnage, Boutique, Familier) sont créés à la demande (`gui/Previews`).
- **[test] Menu plus rapide** :
  - le menu s'ouvre sans le délai de 150 ms ;
  - seuls les onglets visibles sont remplis à l'ouverture ;
  - Classes (et son arbre de talents), Titres et Guilde sont coupés de `SystemPage.ui` dans le jar (`build.gradle.kts`,
    `lazyMenuGroups` ; 1,96 Mo → 816 Ko) et chargés à leur première ouverture.

  À vérifier en jeu :
  - les boutons et survols de Classes, de l'arbre de talents, de Titres et de Guilde marchent dès la première
    ouverture ;
  - aucune croix rouge ni « failed customUI » dans le *_client.log.
- **[test] Zéro avertissement au build** : `-Xlint:all` à 0. Les API dépréciées sont remplacées par `util/Players`,
  `util/Inv`, `util/ItemMeta`, `util/Spawns` et `util/DamageCauses`.

  À vérifier en jeu (code d'inventaire réécrit) :
  - le don d'objets ;
  - les armes transformées (Tenryūmaru, Gungnir, armes divines) ;
  - les quêtes de collecte ;
  - la Poche et les coffres au trésor.
- ~~Expulsion automatique des locations expirées~~ : faite le 2026-12-14 (voir plus haut).
- **[test] Monture Kitsune** (captures d'une boutique de MMO : « Kitsune », renard à neuf queues, 8 coloris, l'Or
  légendaire). `scripts/montures/gen_kitsune.py` repart du renard du jeu (squelette et animations), repeint en blanc à
  marques de couleur, avec 9 queues en éventail sur l'os `Tail`, une selle laquée et un collier à grelot. Coloris :
  Vermillon, Or (pelage doré), Ambre, Sakura, Améthyste, Azur, Jade, Émeraude. Il existe un rôle montable par coloris
  (`Eldanior_Kitsune_<Coloris>`, rôle du cheval apprivoisé, F = monter, cavalier sur le nœud `Mount-Attachment`).
  L'article est dans la Boutique (Montures, en tête de « En vedette »), à 1 000 Éclats le coloris ou 2 500 les 8.
  Le serveur isolé charge les 8 rôles (première version).

  **v2 (même soir, « c'est trop simple, ça ne correspond pas au screen »)** : pattes allongées, museau et oreilles plus
  longs, texture entièrement peinte par le script (une zone par face, rayures en zigzag continues sur tout le corps,
  pattes qui foncent jusqu'aux griffes, flamme au front et traits rouges autour des yeux), 9 queues épaisses à 8
  segments avec franges de fourrure découpées et pointe en flamme, couverture laquée à volutes d'or qui pend sur les
  flancs, haute corne dorée recourbée, sangle, glands, gros grelot, pendentif de jade à la joue. 210 nœuds, échelle
  1,9. **Pas encore dans le jar** (une partie tournait) ; pas rechargée sur le serveur isolé.

  **v3 (2026-12-26, « des queues de loup-garou animées et pas fixes, améliore nettement les détails et la netteté »)** :
  9 queues du loup-garou du jeu, 4 os chacune, animées dans 28 copies des animations du renard
  (`scripts/montures/kitsune_anim.py` → `Common/NPC/Eldanior/Montures/Animations/Kitsune`) ; fourrure peinte mèche par
  mèche à 2 px par unité (`kitsune_pelage.py`), yeux / marques / selle à 3-4 px ; tête, crinière, pattes, selle brodée,
  shimenawa et grelot refaits. 202 nœuds, texture 512×480. Contrôlée dans Blockbench (repos, marche, course, sommeil, mort,
  clignement), **pas en jeu** : une partie tournait, jar non reconstruit et chargement serveur non testé.

  **v4 (2026-12-26, « améliore les particules et le réalisme »)** : tête plus petite et museau affiné, pattes plus fines,
  dos et nuque colorés fondus dans le blanc, ombres peintes (orbites, crinière, racine des queues), queues effilées dont la
  couleur commence en languettes. Particules propres à chaque coloris (`scripts/montures/kitsune_feu.py` →
  `Server/Particles/Montures/Kitsune`, 128 fichiers) : flammes et braises au bout des queues, 3 esprits de feu qui tournent
  autour de la croupe, flammèches sous les pattes, voile et lucioles (pétales pour Sakura, feuilles pour Émeraude, étoiles
  pour l'Or), et une faible lumière émise. 218 nœuds. Modèle vu dans Blockbench ; **particules et lumière jamais vues**
  (Blockbench ne les montre pas), jar non reconstruit (partie en cours).

  À vérifier en jeu :
  - les queues : ondulation au repos, resserrées au galop, et si elles gênent la caméra du cavalier ;
  - la vitrine et ses 8 pastilles ;
  - `/npc spawn Eldanior_Kitsune_Vermillon`, puis F : hauteur de la selle et place du cavalier ;
  - les particules : taille, quantité, gêne pour le cavalier, fluidité avec plusieurs Kitsune (17 systèmes par bête, le jeu
    n'en met pas plus de 10) ; intensité de la lumière la nuit ;
  - **[réponse]** comment le joueur l'obtient (achat qui donne le rôle ? objet d'invocation ? familier ?).

## Session du 2026-12-09

- **[validé] Barrière de corde** (vue en jeu le 2026-12-14) : `scripts/construction/gen_barriere_corde.py`, 11 bois.
- **[test] Vol en selle du dragon, refait** (retour : « je ne peux pas voler avec le dragon lorsque je suis dessus ») : en
  monture du moteur, c'est le **client** qui simule la bête (paquet MountMovement) avec un contrôleur au sol, donc aucun
  réglage de vol (Allowed ou Forced) ne la fait voler. Les bêtes volantes ne passent plus par la monture du moteur :
  **vol porté** (`FamilierManager.startCarry` / `endCarry`, système `VolPorte`). F sur le dragon = le cavalier est hissé
  sur son dos et vole lui-même en vol forcé (comme le Vol sur épée de Ki : saut = monter, accroupi = descendre, vitesse
  9/11/14 selon l'âge) ; à chaque tick, le dragon est replacé sous ses pieds (hauteur de selle), tourné comme lui, en état
  « en vol », en rôle vide et sans repoussement. **Atterrir** : accroupi une fois au sol, F sur le dragon, ou menu
  Système › Familier › « Descendre » (garde de chute de 12 s). Les montures au sol ne changent pas. Compilé, **jar non
  reconstruit**. À vérifier : le dragon suit sans à-coups, il ne pousse pas le cavalier, son animation de vol, le cavalier
  apparaît debout sur son dos (pas assis : impossible sans la monture du moteur), l'atterrissage accroupi.
- **[test] Clan Luo : un seul Mouvement** (« supprime-les tous, garde seulement le premier ») : il ne reste que le
  1er Mouvement (Exécution Céleste). Supprimés : manuels `Eldanior_Mouvement_Luo_02` à `_12` (objets, textures, icônes),
  boutique du Sensei régénérée (`gen_sensei.py`), prix (`prix.json`, `economie.json`). `FamilyMovements` et
  `gen_voie_martiale_objets.py` ne connaissent plus que le 1er. Un joueur qui avait un de ces manuels le perd (objet inconnu).
- **[test] Forgeron légendaire : seul Tetsugen Luo** : Durgrim et Elarion retirés (`LegendarySmiths`, commande
  `--type humain`, bloc de poste). Un poste déjà enregistré sous Durgrim ou Elarion devient Tetsugen Luo.
- **[test] Tutoriel du Hub** (idée de l'utilisateur : « à la première connexion le joueur doit parler au Guide ; ensuite le
  Guide lui donne une quête : visiter le Hub, parler aux PNJ, voir les tableaux, visiter une mine et une forêt (minerai,
  bois), une arène ; à la fin, le PNJ près du portail termine la quête et active le portail ») : la quête Tutoriel passe à
  **7 étapes**, enchaînées d'office sans revenir au Guide (`quest/chapitres/TutorielHub`) :
  1. Parler au Guide (inchangé, donnée après le choix de classe) ; 2. parler à **3 habitants différents du Hub** ;
  3. **consulter un tableau** (quêtes, prime ou guilde) ; 4. **la mine** (y aller + 5 minerais de cuivre : le bronze n'existe
  pas en minerai dans Hytale, c'est du cuivre allié) ; 5. **la forêt** (y aller + 10 bûches) ; 6. **l'arène** (y aller) ;
  7. **parler au Gardien du portail** → tutoriel fini, **portail du Hub ouvert**. Avant, traverser le portail renvoie au
  spawn du Hub avec un message. 60 XP par étape, 300 XP + 200 cuivres à la fin. Les objets restent dans le sac.
  - **À poser en jeu (admin)** : `/es hub lieu mine`, `/es hub lieu foret`, `/es hub lieu arene` (rayon 12, `mine:20` pour
    changer) ; le Gardien = `/es garde poser commercant --type passeur` **dans le Hub**, près du portail ; `/es hub info`
    liste ce qui manque. Jamais bloquant : un lieu non posé compte comme visité ; sans Gardien dans le Hub, le portail
    reste ouvert à tous ; un admin passe toujours.
  - Flèche sous la boussole : le Guide, l'habitant le plus proche pas encore salué, le lieu, le Gardien (rien pour le
    tableau). Un joueur qui avait déjà fini l'étape 1 reçoit la suite en reparlant au Guide.
  - 6 illustrations (Habitants, Tableaux, Galerie, Bosquet, Cirque, Portail). **Atlas** : la carte grisée réutilise
    désormais la texture couleur teintée (`Color`), 19 images grisées supprimées (4 gardées pour l'accueil) : 65,4 → 63,0 Mpx.
  - Compilé, **jar non reconstruit**. À vérifier : le « parler à » (jamais vu en jeu), la teinte des cartes non choisies,
    le renvoi au spawn devant le portail fermé, les étapes mine/forêt qui se valident dès que le minerai/bois est en poche.

## Session du 2026-12-08

- **[test] Hub sans monstres ni failles** (2026-12-09, « dans le hub je ne veux pas de spawn de monstre ou même de faille de
  goblin ou donjon ») : (1) **marqueur anti-apparitions du jeu** (`SpawnSuppressionComponent`, comme le camp de départ) posé
  tout seul au centre du Hub dès qu'un joueur y entre, règle `Eldanior_Hub_R<rayon>` qui couvre tout le Hub (monstres,
  animaux et points d'apparition, dont ceux de la faille gobeline du jeu) — `HubWard`, `gen_hub_protection.py` ; (2) tout
  monstre hostile dans le Hub est **retiré chaque seconde** (jamais les PNJ de poste, mannequins, familiers, invocations) —
  `HubMobSweep` ; (3) **failles-donjons du mod** (naturelles, admin, scellées), **invasions** et **Boss Mondiaux** : jamais
  dans le Hub ni à moins de 48/64 blocs, pas de faille naturelle tirée près d'un joueur du Hub. Limite : la **faille gobeline
  du jeu** choisit son lieu elle-même (64 à 200 blocs d'un joueur) ; ses gobelins n'apparaissent pas dans le Hub, mais son
  arche de roche pourrait y être posée si le Hub est grand. À vérifier : `/es hub info` (« Apparitions : actif »), plus aucun
  animal/monstre dans le Hub.
- **[test] Hub de la première connexion** (« un nouveau territoire HUB avec un spawn pour la première connexion, impossible
  d'en sortir, mêmes barrières que le royaume, le seul moyen est un portail vers le spawn du monde ») : type de zone **Hub**
  à la borne de territoire (un seul) ; **spawn du Hub = point d'arrivée de l'accueil** (`/es hub spawn`, remplace
  `/es accueil --point`) ; mur du royaume autour (`/es hub barriere on`) ; un joueur encore lié au Hub (fiche neuve ou
  « Première connexion », `HubDone = false`) est ramené au spawn s'il se retrouve dehors (chute, mort, glitch) ; **portail
  posé à la main** : refait le 2026-12-09 (« juste 1 bloc qui fasse apparaître un portail, particules de portail de donjon
  ×3 ») : UN bloc « Portail du Hub » (Eldanior › Autres, qualité Rare : l'ancienne qualité Developer le cachait sans doute de
  l'inventaire créatif) = plateforme du portail de donjon + `MagicPortal_VoidKeyArt` ×3 au-dessus ; y entrer (hors
  Créatif, 2,5 blocs autour, 10 de haut) = **toujours le point d'apparition du monde** (`/es hub sortie` supprimée) et
  `HubDone = true`. **Pas de retour au Hub** pour les joueurs ; admin : `/es hub renvoyer|liberer <joueur>`.
  Anciennes fiches : libres d'office. `territory/hub/`, `scripts/portail/gen_portail_hub.py`. Compilé, **jar non
  reconstruit** (partie en cours). À vérifier : bloc visible dans Eldanior › Autres, hauteur et taille du portail
  (`FX_Y`, `FX_SCALE` de gen_portail_hub.py), zone d'entrée, mur autour d'un Hub en hauteur ou dans un royaume, mort dans le Hub, monstres dans la zone.
- **[test] Quêtes des PNJ et « ! » par joueur** (retour en jeu sur la plaque) : seuls le **Sensei** et le **Dresseur** ont
  des quêtes d'office ; tous les autres seulement si elles sont **activées au bloc de poste** (avant : les PNJ de métier,
  marchands, ambulant, maître de guilde, forgeron légendaire les avaient d'office, impossible de les retirer). Un joueur
  qui avait commencé une de ces quêtes doit attendre qu'on réactive les quêtes du PNJ pour la rendre. **« ! » propre à
  chaque joueur** : deux plaques par donneur (avec / sans « ! »), chacun ne reçoit que la sienne (`PlaqueNom.visibleTo`,
  `PlaqueHideOwn`) ; « ! » = une quête à prendre ou à rendre, recalculé toutes les quelques secondes pour les joueurs à
  64 blocs ; quête seulement en cours = pas de « ! ».
- **[test] Le Sensei ne vend plus rien** : l'équipement du dojo (Parchemin de la Voie Martiale, Bokken, kimono de ronin)
  passe chez le **marchand ambulant de l'Empire Luo** (boutiques `Eldanior_Ambulant_Luo_B*`, `gen_marchand_luo.py`) ;
  Bokken et ronin restent aussi à l'Armurerie et chez le Tailleur Luo. Le kimono de ronin (niv. 100) reste masqué aux joueurs
  trop bas, comme tout article de l'ambulant. Assortiments B1 de l'ambulant re-tirés (objets ajoutés depuis).
- **[test] Forgeron légendaire = métier Forge divine** (« c'est un métier Forge divine, donc un atelier et une boutique, à
  mettre dans les métiers ») : `Atelier.FORGE_DIVINE` + `Profession.FORGE_DIVINE` (12e métier à niveaux), tenus par le
  forgeron légendaire (type inchangé : nom, tenue, marteau, enclume) ; services **Atelier** + **Commercer** (boutique
  d'avant gardée) ; bloc de poste : passé d'« Exclusifs » à « Métiers ». Recettes (`gen_recettes.py`, 50) : Armes divines
  (26 artefacts sauf trésors de famille, 3 mousquets), Armures divines (16 pièces de classe), Forge (munitions, Metal_Divin,
  Bench_Forge_Divine, retiré de l'Armurier). Clé = parchemin CRAFT_FORGE_DIVINE. Niveaux proposés : munitions 1, Uniques 5,
  Légendaires et mousquets 12, armures 15-22, Divins 20 ; XP 30 + 20 × niveau. Pas de rareté tirée sur les objets divins.
  Anciens procs de la Forge Divine convertis en XP une fois (`_MIGRE_FD`). Compilé, **jar non reconstruit**.
- **[test] Plaque de nom 3D des PNJ** (« un nameplate un peu comme les joueurs : icônes, nom, métier ») : tous les PNJ de
  poste sauf aventuriers (leur plaque de test), criminels et joueurs fictifs (`guards/NpcNameplate`, même entité que les
  joueurs, `PlaqueNom`). De haut en bas : 0 à 3 icônes de service SANS médaillon (`scripts/social/gen_icones_pnj.py`),
  « Prénom Famille » en blanc, « <Métier> » en beige (couleur `Metier`). Icônes : **bourse d'or** dès qu'il a une boutique,
  **« ! »** s'il donne des quêtes (demandes) ; **propositions** faites : coffre (banquier), parchemin scellé (intendant,
  bailli), enclume (atelier, forgeron légendaire), bannière (maître de guilde), épées croisées (duel), livre (Guide), bulle
  (seulement des répliques). Couper : `NpcNameplate.ENABLED = false`. Nom du jeu vidé → `GuardManager.postName` pour la
  Détection et Arkies Domini. Compilé, **jar non reconstruit**. À vérifier : lisibilité de loin, nombre de PNJ en ville (une
  entité de plus chacun), « ! » qui reste affiché même quand le joueur n'a plus de quête à prendre chez ce PNJ.
- **[test] Arbre de talents v5** (maquette « 1a » de l'utilisateur : « rendre la progression lisible », même croix
  Guerrier au centre, 4 branches, 7 paliers) : scène 1920 x 1080 (repère de la maquette, mise à l'échelle par le client),
  écarts des paliers en éventail (dH = 135 + 104 t, dV = 112 + 64 t), états max / en cours (arc de progression) /
  disponible / fermé, badges de rang, pastille verte seulement sur « en cours » (plus de « + »), anneau par palier (or plein /
  vert en pointillés pour le prochain / gris) avec étiquette, épines et barres transversales, médaillon avec arc des points,
  en-tête avec barre 0-60 (hachures vertes = points à placer) et phrase d'aide, légende, info-bulle 300 px, éclair doré quand
  un palier s'ouvre. Règles inchangées (seuils 0/4/10/18/28/42/60, chemins). Générateurs : `gen_pages_ui.py` (bloc
  ArbreTalents, arcs `System/TlArcs/`), `gen_talents_textures.py`, `gen_ui_fx.py` (TlFlash) ; `TalentsView` réécrit.
  Compilé, **jar non reconstruit**. À vérifier en jeu : sens de départ des arcs (CircularProgressBar), teinte des anneaux,
  police « Secondary » des titres, l'info-bulle ne prend pas la souris, atlas (~65 Mpx sur 67 avec le jeu de base).
- **[test] Colombages : les 11 bois** (« c'est bien comme résultat, fais-moi les autres couleurs ») : en plus du bois
  sombre, bois tendre, clair, rouge, dur, noir, sec, mort, doré, vert et tropical (noms et ressources de recette des poutres
  du jeu), 110 objets dans **Eldanior System > Construction**. Modèles et règles communs (une texture par bois) : les bois
  différents se raccordent entre eux. Pack seul chargé sans erreur (13 887 types de blocs, démarrage 12 s). **Jar non
  reconstruit** (partie en cours). Reste : prix dans `prix.json` ; la refonte « la poutre s'oriente seule sur le mur le plus
  proche » (motifs `IsCardinallyRotatable` + liste de blocs « vide ou colombage ») est étudiée mais mise de côté : le
  résultat actuel convient à l'utilisateur (2026-12-08).
- **[test] Colombages v7, poteau debout** (retour en jeu : « si je veux en faire un poteau les blocs ne s'assemblent pas
  bien » : poutres empilées loin des murs, poutre d'étage et corbeau en haut ; les deux étages du poteau étaient décalés) :
  - seul un **vrai bloc** derrière (ni air, ni pièce de colombage) fait un mur : une poutre qui a un corbeau ou une poutre
    d'étage derrière elle ne se monte plus dessus ;
  - des poutres **libres empilées** forment un poteau **au centre exact** de la case, aligné d'un étage à l'autre quelle que
    soit la face visée en posant chaque bloc (étiquette `ColombagePoteauCentre`) ; une poutre libre seule se colle encore
    au bloc voisin ;
  - la poutre d'étage à côté d'un poteau debout va jusqu'à sa face ; posée dessus, son bout de poteau se centre ; le
    corbeau posé contre le poteau vient toucher sa face.
  Pack seul chargé sans erreur (703 modèles, règles 1,65 Mo). **Jar non reconstruit** (partie en cours). À vérifier en
  jeu : les blocs déjà posés se recalculent quand on pose/casse une voisine ; poteau avec poutre d'étage et corbeau.
- **[test] Colombages v6** (retour en jeu sur la v5 : « pas mal, mais quand j'ajoute une autre poutre à côté il y a un
  décalage ») : deux causes corrigées, **une poutre déjà posée ne change plus de place quand on pose une voisine** :
  - une poutre posée **dans le vide à côté** d'un bout de mur (rien derrière) prenait la place du poteau d'angle à cet
    étage (la poutre du mur tirait sa traverse jusqu'à elle) : maintenant elle compte comme de l'air pour ses voisines
    (étiquette `ColombageLibre`), le poteau d'angle du mur reste continu, la poutre libre se met à côté, alignée sur les
    poteaux du mur (contre le fond de sa case, plus 8 unités en avant) ;
  - une poutre posée **sur l'autre face** du bout de mur poussait le poteau d'angle dans le carré du coin : chaque face
    garde désormais son propre poteau affleurant.
  Pack seul chargé sans erreur (676 modèles, règles 1,5 Mo). **Jar non reconstruit** (partie en cours). À vérifier en jeu :
  poser des poutres à côté et sur l'autre face d'un bout de mur, à un seul étage.
- **[test] Colombages v5** (retour en jeu, deux captures : « les angles pour les poutres sont trop gros et pas
  assez réalistes ; la poutre n'est pas collée au mur, il y a un espace ») : `scripts/construction/gen_colombages.py`, mêmes
  10 objets (rubrique **Eldanior System > Construction**, **bois sombre** seul, `ACTIVE`).
  - **Angles** : le poteau d'angle a la **même section que les autres poutres (16 × 16)**, pleine hauteur, dans sa case,
    affleurant le bout du mur (fini le L de 24/40 unités). Deux poutres en angle sortant partagent **un seul poteau** au carré
    du coin (dessiné par une seule des deux). **Angle rentrant** : un seul poteau collé aux deux murs, les traverses de
    l'autre mur viennent buter dessus.
  - **Espace avec le mur** : une poutre posée sans mur derrière (en visant le sol devant le mur) ne flotte plus au milieu de
    sa case : elle se colle au bloc le plus proche (à côté, bout de mur en biais derrière, ou devant). La bonne pose reste
    de viser **la face du mur**.
  - Gardé de la v4 : sablière basse au sol, fusion des diagonales (elles finissent exactement contre le poteau voisin :
    la position des poteaux est portée par les étiquettes de forme), croix en treillis, encadrement de fenêtre, poutre
    d'étage qui fait le tour des angles.
  - Corrigé au passage : deux modèles ne différaient que par la casse (`Libre_eN` / `Libre_EN`), le Mac les confondait ;
    le script refuse désormais ce cas. Règles vérifiées (une forme et une seule), pack seul chargé **sans erreur** sur un
    serveur isolé (692 modèles). **Jar non reconstruit** (partie en cours le 2026-12-08).
  - À vérifier en jeu : angle sortant seul, angle sortant à deux murs, angle rentrant, poteau collé au mur ; une poutre à
    côté d'une **ouverture sans vitre** la prend pour un bout de mur ; deux poteaux côte à côte en milieu de mur se lient par
    une courte traverse (voulu) ; prix absents de `prix.json`.
  - Ensuite : chêne et bois clair (ajouter à `ACTIVE`).

## Session du 2026-12-07

- **[test] Quêtes journalières perdues** (retour : « nous perdons les quêtes journalières ») : en solo, on se déconnecte AVANT
  l'arrêt du serveur ; l'arrêt réécrivait `quest_shutdown.properties` avec 0 joueur et effaçait la sauvegarde faite à la
  déconnexion. La copie dans le profil n'est écrite que toutes les ~30 s : une quête prise juste avant de quitter (journalière
  du tableau, par exemple) disparaissait au redémarrage. Corrigé dans `QuestManager` : l'arrêt ne touche plus qu'aux joueurs
  encore connectés, une liste vide est enregistrée aussi (quêtes abandonnées), et la connexion consomme l'entrée (après un
  plantage, c'est le profil, plus récent, qui compte). Compilé, **jar à redéployer** (partie en cours). Les journalières déjà
  perdues ne reviennent pas (la sauvegarde de 21:18 n'en contenait plus).
  - À vérifier : prendre une journalière, quitter tout de suite, relancer → elle est toujours là.

- **[test] Plaque de nom 3D au-dessus des joueurs** (demande d'après la capture d'un autre serveur ; remplace « juste son
  nom » du 2026-12-01). Essai du 2026-12-07 au soir : le `\n` du nom du jeu s'affiche « ? » et l'emblème en particule
  restait invisible → **v3 du 2026-12-08** : une **plaque 3D** (entité décor qui suit sa cible, `social/plaque/PlaqueNom`,
  `PlaqueSystem`), faite d'attachements comme les affiches des tableaux sur pieds : lettres en pixel art (police NotoMono du
  client tramée, contour sombre), emblèmes en haut (médaillon de classe de base ; écu à la couronne pour les nobles),
  **« [Guilde] » orange devant + « Pseudo » blanc**, **« <Titre> » dessous dans la couleur de sa rareté** (ordre et chevrons
  demandés le 2026-12-08, `PlaqueNom.nameLine/titleLine`). **On ne voit pas sa propre plaque** (`PlaqueHideOwn`, comme le nom
  du jeu : elle passait dans le champ de vision en marchant). Lisible des deux côtés (chaque
  lettre a un carré avant et un carré arrière à la place symétrique). Le nom du jeu est vidé. Observateur / Sans Visage : pas
  de plaque. `scripts/social/gen_plaque_nom.py` (+ `trame_police.swift`, emblèmes de `gen_emblemes_joueur.py`).
  Réglages en jeu : **`/es plaque on|off|hauteur <blocs>|taille <x>`** (admin).
  - **Test sur les aventuriers** : même plaque (`guards/AdventurerNameplate`, `TEST = true`), fausse guilde (60 %), noble
    (35 %), toujours les mêmes pour un poste ; **titre = « <Aventurier [rang]> »** (F à S, couleur du rang : F-E commun,
    D rare, C épique, B unique, A légendaire, S divin ; 2026-12-08). **Repasser `TEST` à false** après le test.
  - **Emblèmes v2 (2026-12-08, « retravaille les icônes »)** : rendu lissé (4×4 points par pixel), métal biseauté, épée
    longue, bâton à orbe lumineux, arc bandé + flèche, dagues croisées détourées, bourse d'or + piles de pièces, écu à
    couronne fleuronnée (`gen_emblemes_joueur.py`).
  - À vérifier en jeu : la plaque **s'affiche** (attachements sur une entité décor) ; **hauteur et taille** (régler avec
    `/es plaque`, puis reporter dans `ROW_Y`/`UPX` du script) ; elle **suit** sans trop de retard (position recopiée à chaque
    tick par le serveur) ; texte **à l'endroit de dos** ; la visée et F sur un joueur ne sont pas gênés ; **sa propre plaque
    n'apparaît plus** (ni en marchant ni en vue à la 3e personne). Jar pas encore refait (partie en cours le 2026-12-08).
  - Effets d'emblème du 1er essai gardés **vides** (`Server/Entity/Effects/Eldanior/Emblemes/`) et retirés au passage : à
    supprimer plus tard.

- **[test] Tableaux de quêtes sur pieds** (idée de l'utilisateur d'après une capture d'un autre serveur : un tableau debout
  couvert d'affiches à pictos) : **Tableau des quêtes, de prime et de guilde** deviennent un meuble 3×3 **sur pieds** (deux
  poteaux, panneau de planches, rebord, petit toit en bardeaux, enseigne peinte : sceau / viseur / blason) ;
  `scripts/boards/gen_tableau_pied.py`. Classements et duels restent au mur (`gen_boards.py` ne réécrit plus les trois autres).
  **Affiches vivantes** (`boards/BoardNotices`, `quest/chapitres/Affiches`) : une affiche clouée par quête réellement proposée
  (8 au plus, 2 rangées de 4), picto du type (patte = chasse, dague = massacre, pioche, blé, carte au trésor, pièces, épées =
  duel, crâne = exécution, caisse = livraison, étoile = niveau, bulle = parler, avis de recherche, griffures = contrat, blason
  = guilde) et cachet de la couleur de la carte (vert journalière, bleu secondaire, or principale, rouge prime…). Elles changent
  toutes seules (minuit, prime réclamée, quête ajoutée), vérifié toutes les 5 s. Entité décor comme le présentoir.
  Assets chargés sans erreur sur serveur isolé, jar reconstruit (avec les colombages).
  - **Tableaux déjà posés** : ils passent sur pieds tout seuls, mais leurs affiches n'apparaissent qu'après **un premier F**
    dessus (registre `eldanior_data/tableaux_pied.properties`) ; un tableau posé maintenant est connu dès la pose.
  - À vérifier en jeu : les **affiches s'affichent** (attachements accrochés aux os Slot0..7 par leur nom, comme une arme à
    R-Attachment) ; elles sont **du bon côté** et dans le bon sens pour les 4 orientations (`RotationTuple.applyRotationTo`) ;
    F vise bien le tableau et pas l'entité ; affiches encore visibles de loin (tri LOD) ; un tableau posé contre un mur se
    trouve maintenant à 0,4 bloc du mur (il n'est plus accroché au mur).
  - **Retour du soir : aucune affiche visible** → elles étaient tournées vers l'arrière, dans l'épaisseur du panneau (il faut le
    lacet du bloc + un demi-tour, comme le bloc qui tombe du moteur). Corrigé et compilé, **jar à redéployer** (partie en cours).
    Le journal du serveur dit maintenant « [Tableaux] n affiche(s) clouee(s) sur … » quand elles apparaissent.
  - **2e retour : affiches dans le sol** → elles apparaissent (journal : 3 prime, 5 quêtes, 8 guilde) mais le jeu ne les place
    pas sur les « os » du tableau : toutes à l'origine, au pied. Chaque affiche porte maintenant sa propre position. Compilé,
    assets régénérés, **jar à redéployer** (partie en cours).
  - Corrigé au passage : les quêtes ajoutées à un tableau étaient rangées sous la **case visée** du 3×3 (deux joueurs visant
    deux cases différentes voyaient deux listes) ; maintenant sous le bloc de base, reprises au premier F.

- **[test] Onglet Familier du menu Système, façon Boutique** (demande : « la fenêtre de familier je la veux dans le système
  avec un design un peu comme la boutique ») : la fenêtre `FamilierPage` est remplacée, pour son propre familier, par
  l'onglet **Familier** (`familiers/FamilierTab`, mise en page `scripts/system/gen_familier_ui.py`, ids `#Fm*`, textures de
  la Boutique). Pleine largeur. Barre du haut (rareté, élément, où il est, bouton Invoquer / Renvoyer au nid / Descendre),
  vitrine avec le **modèle 3D** de la bête (`Espece.portrait` = objet `Eldanior_Visage_*`, plus petit jeune et adolescent ;
  l'œuf tant qu'il n'a pas éclos), barres vie / XP / croissance, 4 caractéristiques, Nourrir / Faire évoluer / Relâcher
  (deux clics), fiche en 4 cartes (compétence, prochaine évolution, monture et vol, nourriture), outils admin. Rafraîchi en
  direct pendant que l'onglet est ouvert. On y arrive par la case Familier de l'Aperçu et par F sur son œuf ; pas de bouton
  dans la barre du haut. `FamilierPage` ne sert plus qu'à un admin sur l'œuf d'un autre joueur.
  - À vérifier en jeu : taille et cadrage du modèle 3D de chaque espèce (dragons surtout) ; l'œuf en vitrine.
  - Le bouton rapide sous la case Familier de l'Aperçu est retiré (demande du 2026-12-07) : invoquer, renvoyer au nid
    et descendre se font dans l'onglet Familier.
- **[test] Arbre de talents v4, plein écran en croix** (demande : « ne pas l'afficher directement sur la fenêtre de classes ;
  une icône d'arbre, et quand j'appuie l'arbre apparaît, prend tout l'espace, la case Guerrier au milieu et 4 directions ») :
  - Onglet Classes : la carte de droite montre une grande **icône d'arbre** (`#TlOpen`), le titre de l'arbre, les points
    disponibles et une ligne par branche. La fiche d'une compétence survolée flotte toujours par-dessus cette carte.
  - Clic sur l'icône : fenêtre **plein écran** `#TlModal` (au-dessus de tout le menu, barre du haut comprise) avec la case de
    la classe au centre (emblème + nom) et **4 branches** : haut, droite, bas, gauche. Coins : titre et points, Réinitialiser
    et **Fermer**, paliers, légende. La fiche d'un talent s'ouvre à côté de sa branche.
  - Pour tenir en hauteur, chaque branche passe à **7 paliers / 14 talents** (deux losanges). Paliers à 0 / 4 / 10 / 18 / 28 /
    42 / 60 points. Les places g et m de la v3 sont retirées (leurs points sont rendus automatiquement). Une **4e branche**
    par classe : Gladiateur (Guerrier), Sanctuaire (Mage), Chasse (Archer), Ruse (Assassin), Mercenaire (Marchand). Les
    talents gardés conservent leur id, donc leurs rangs. Valeurs choisies sans validation.
  - Fichiers : `scripts/classes/talents.py` (TOPO, FOURTH, EMBLEM), `scripts/system/gen_pages_ui.py` (talents_card,
    tree_modal, bloc `>>> ArbreTalents`), `gen_talents_textures.py` (TlTreeIcon, TlCenter, TlRadial ; +0,33 Mpx d'atlas),
    `TalentsView`, `ClassesView`, `SystemScreen` (`talent_open` / `talent_close`). Compilé, jar non reconstruit.
  - À vérifier en jeu : la fenêtre couvre bien tout l'écran et se ferme avec « Fermer » ; le survol d'un talent n'y clignote
    pas ; les liaisons courtes des branches haut/bas (14 px entre deux paliers) restent lisibles.
  - **Design refait le même jour** (« ça fait trop 4 rectangles trop moches ») : plus de fonds ni de bandes rectangulaires.
    Fond étoilé avec une **orbite par palier** autour de la classe (`TlOrbits.png`, dessinée par gen_pages_ui.py ; les branches
    horizontales sont à 1,4 × les verticales pour que chaque palier tombe sur son orbite), **faisceau lumineux doux** le long de
    chaque branche (bleu, or dès qu'elle a des points), **talents ronds** (l'ultime reste octogonal), liaisons plus fines,
    pastille de rang seulement sur les talents appris, numéros des paliers sur les orbites, en-têtes et coins sans boîte.
- **[test] Onglet Classes réorganisé** (demande : « votre build et compétences : augmente la width ; la zone talent juste un
  espace à la même hauteur que votre build ») : en haut, « Votre build » (1008 de large) et une **petite carte Talents** de la
  même hauteur (440 × 156 : icône d'arbre à cliquer, titre, points, une ligne par branche). Dessous, sur toute la largeur :
  emplacements (400) et **liste des compétences (1048) en deux colonnes** (`#SkPair<j>`), indication « Clic : associer »
  en bas de la liste. Fiche d'une compétence survolée : sur les emplacements quand on survole la liste, sur le début de la
  liste quand on survole un emplacement. Vue Passifs (P) : 9 filtres sur une ligne, fiches pleine largeur.
  - À vérifier en jeu : la 2e colonne de la liste n'est pas rognée par la barre de défilement ; les fiches de passifs
    étirées restent lisibles.

## Session du 2026-12-06

- **[test]** **Zone du familier dans le menu Système** (demande du 2026-12-06 : « à la place du talisman, la zone du
  familier », « le gérer depuis le système », « ne plus interagir avec mon familier, juste monter dessus », « les familiers
  volants peuvent voler », « invoquer le familier ou le renvoyer au nid ») :
  - Aperçu : la colonne Bijoux passe à **3 cases** (collier, 2 bagues ; `Bijoux.CAPACITY = 3`) ; dessous, zone **Familier** :
    sa case montre l'œuf de son espèce (silhouette de patte si aucun), infobulle (nom, rareté, élément, âge, niveau, où il
    est), **clic = fenêtre de gestion** ; bouton **Invoquer / Au nid** (caché tant qu'il n'a pas éclos ou que l'œuf est dans
    le sac). `gen_menu_ui.py`, `gen_silhouettes.py` (`ApSilFamilier`), `ApercuTab.familier`.
  - **Invoquer** : il apparaît près du maître (éclat), où qu'il soit, et le suit. **Renvoyer au nid** : il disparaît et
    attend à son œuf ; il ne ressort plus tout seul en voyant son maître (seule l'invocation le fait sortir) ; refusé tant
    qu'on est sur son dos. Même bouton dans la fenêtre de gestion (à la place de « Me suivre / Rester ici »).
  - **F sur l'animal = le chevaucher**, rien d'autre (`FamilierChoicePage` supprimée) ; un rôle qui ne se monte pas n'est
    plus interactif (`Enabled: IsMountable`), invite « Appuyez sur [F] pour le chevaucher ». F sur l'œuf : inchangé.
  - **Volants** (Corbeau, Faucon, Chouette, Ptérodactyle, Dragons de givre et de feu ; `Espece.flies`) : gabarit
    `Template_Eldanior_Familier_Volant` (démarre en vol, 1 à 5 blocs du sol ; la marche reste dans le rôle, le moteur l'exige), ils ne s'assoient plus ; **montés** (les
    dragons, dès l'adolescence) : vol du moteur autorisé pour le cavalier (double saut pour décoller, 9/11/14 blocs/s selon
    l'âge), pas de dégâts de chute tant qu'il est en selle (+4 s).
  - Serveur isolé démarré jusqu'au bout (« Universe ready! », rôles validés) ; **jar non déployé** (client ouvert).
  - À vérifier en jeu : la case et le bouton (taille du texte), l'ouverture de la fenêtre depuis le menu, l'invocation loin
    du nid et dans un autre monde, le renvoi au nid, **le vol en suivant** (altitude, combat en l'air), **le vol monté** (le
    dragon suit-il le cavalier en l'air ?), la descente en vol.
  - **[réponse]** Le Corbeau, le Faucon, la Chouette et le Ptérodactyle ne se montent pas : faut-il rendre le Ptérodactyle
    montable (adulte) ?
  - **Retour du 2026-12-07 : « le dragon ne vole pas »** — corrigé, jar reconstruit le 2026-12-07 à 9 h 32 :
    - **cause 1, en selle** : vol « autorisé » (double saut) que le client monté ne déclenche pas → **vol forcé** dès qu'on monte
      (comme le Vol sur épée de Ki), réaffirmé chaque seconde : saut = monter, accroupi = descendre ; pour quitter son dos, le
      bouton du menu Système devient **« Descendre »** pendant le vol.
    - **cause 2, en le suivant** : posé au sol, il repasse en marche et son suivi (chemin au sol) le garde à terre → suivi des
      volants à part (`Component_Instruction_Eldanior_Leash_Follow_Volant`) : il **décolle** (TakeOff) puis vole jusqu'à toi.
    - **cause 3, la sauvegarde** : `familiers.json` ne se relisait pas (« INT64 attendu, INT32 trouvé ») → 0 familier au
      démarrage et fichier vidé à la fermeture : **chaque redémarrage effaçait ton familier**. Lecture tolérante (testée sur
      serveur isolé : 1 familier chargé), un familier illisible est sauté seul, un fichier illisible est gardé à côté.
      Ton dragon d'hier est perdu (le fichier était déjà vide) : repose un œuf.
    - À vérifier en jeu : décollage et vol en suivant, vol en selle (le dragon suit-il en l'air ?), accroupi en vol (descend-il
      ou fait-il descendre de selle ?), bouton « Descendre ».

- **[test]** **PNJ Artisans, phase 1** (9 captures d'ateliers d'un autre serveur ; analyse et décisions dans
  `docs/plan-metiers-artisans.md`) : type `ARTISAN` (rôle `Eldanior_Npc_Artisan`), catégorie **« Métiers »** du bloc de poste,
  un atelier par PNJ : Scierie (Scieur), Fonderie (Fondeur), Forge (Armurier), Cuisine (Cuisinier), Tannerie (Tanneur),
  Sellerie (Sellier), Métier à tisser (Tisserand), Couture (Tailleur). F → fenêtre `Npc/Atelier.ui`
  (`scripts/ateliers/gen_atelier_ui.py`, `ateliers/AtelierPage`) : bandeau du métier (niveau 1-50, XP, prochain déblocage,
  Maîtrise = les 5 métiers), onglets, recherche, catégories repliables, recette (matériaux x / y, quantité, XP, premier craft
  +50 %), vos matériaux, file de 3 emplacements (2e au niveau 8, 3e au niveau 20) qui continue pendant l'absence pour les
  ateliers à temps (Scierie, Fonderie, Cuisine, Tannerie, Métier à tisser). Recettes **du jeu** lues à l'exécution
  (`AtelierRecipes`) ; le parchemin du métier reste la clé (admins dispensés) ; **nouveau métier Couture** (parchemin
  `Eldanior_Parchemin_Metier_Couture`, il verrouille aussi le métier à tisser du jeu).
  - À vérifier en jeu : la fenêtre (5 958 lignes, 240 tuiles), les tuiles dans leurs rangées, la recherche, la file (pas de
    rafraîchissement automatique : le temps restant se met à jour au prochain clic).
  - **[test] Phases 3 à 5 faites le 2026-12-06** : chaînes d'intermédiaires (Manche, Bâton et Corde d'arc, Bobine de fil,
    lanières, chutes, charbon), **rareté + 1 à 6 bonus** sur l'équipement fabriqué (`CraftBonuses`, actifs quand il est
    porté, `CraftBonusSystem`), rareté par lot en cuisine/alchimie (exemplaires en plus), double fabrication selon le niveau,
    anciens procs convertis en XP de métier (une fois, × 1,1), établis du jeu → XP de métier, titres de maîtrise sur les
    niveaux 10/20/30/40, Aperçu en niveaux, bouton Maîtrise = les 10 métiers et leurs avantages.
  - **[test] Extension du 2026-12-06** (demande : alchimiste, meubles et vitres, pêcheur, un métier pour chaque bloc, coût
    de production) : **15 ateliers** et **10 métiers** (+ Charpente, Taille de pierre, Ferronnerie, Ébénisterie,
    Laboratoire, Serre, Pêcherie ; parchemins Maçonnerie, Ébénisterie, Pêche), **catalogue unique**
    `scripts/ateliers/gen_recettes.py` → `eldanior/ateliers.json` : **2 951 recettes**, dont une recette inventée pour chaque
    bloc constructible sans recette (`docs/ateliers-recettes.md`) ; **8 pilules** ; **coût de l'artisan** = 8 % de la valeur
    de l'objet (pièces puis banque). Fenêtre : 6 onglets sur 2 rangées, 10 catégories de 40 tuiles (9 572 lignes).
  - À vérifier en jeu : la fenêtre plus grande (400 tuiles), les icônes des nouveaux objets, les pilules (modèle d'essence
    teinté, effets), les vitres (noms français posés sur les blocs « Test Glass » du jeu), les bonus d'un équipement porté
    (stats), la conversion des anciens procs, le paiement (pièces puis banque).
  - **[plus tard]** établis dédiés à chaque métier (demande de l'utilisateur).
  - **Demandes du 2026-12-06 (soir)** : fenêtre « Fabrication terminée » (modale des captures « Craft complete ») au clic sur
    Fabriquer et à la récupération d'un lot ; **Arcaniste** (atelier Arcanes : bâtons, baguettes, grimoires, totems, clés de
    portail, essences ; métier et parchemin Arcanes ; bonus « Puissance des sorts ») ; zone de fabrication du bas pour TOUS
    les ateliers ; argent de l'artisan affiché dans « Matériaux requis » ; affichage des bonus possibles amélioré ; barre de
    progression en temps réel ; performance d'affichage (n'envoyer que ce qui change).
  - **[test] Fait le 2026-12-06 (détail : `docs/plan-metiers-artisans.md` § 6 ter)** : tout ce qui précède, plus l'Arcaniste,
    la fenêtre « Fabrication terminée », l'envoi différentiel (`gui/DiffUi`) et la fusion ci-dessous. À vérifier en jeu : la
    modale (piste de rareté, tableau), la zone du bas, les barres en direct, la carte d'argent, les boutiques des artisans,
    la conversion des commerçants déjà placés (journal « commercant … -> artisan »), le nouveau rôle des PNJ convertis.
  - **[test] Fait le 2026-12-06 (nuit, § 6 quater)** : chaque objet d'artisan a le fond de case et la couleur de sa rareté
    (qualité de la pile) et une infobulle avec rareté et bonus ; anciens objets mis à jour à l'ouverture d'un atelier ; une
    fenêtre de résultat **par objet** (« Suivant ») ; **durée et barre de progression pour tous les ateliers** (équipement
    4 à 15 s). À vérifier en jeu : fond de case Rare/Épique…, infobulle (sauts de ligne, couleur), mise à jour des vieux
    casques, enchaînement des fenêtres, livraison automatique à la fin de la barre.
  - **[test] 2026-12-07** : rareté visible aussi dans l'inventaire du menu (propriété `Quality` des cases), fiche de l'objet
    d'artisan au survol (colonne Métiers remplacée), **6 protections** (feu, givre, foudre, poison, projectiles, chutes ;
    60 % max, chutes 80 %). À vérifier en jeu : fond de case Unique dans le menu, la fiche au survol, une chute avec des
    jambières à protection.
  - **[test] 2026-12-07 — transitions et effets visuels** (« fondus etc. ») : les .ui n'ont ni opacité ni animation, seul
    `Sprite` bouge ; effets = petites feuilles jouées une fois (`scripts/system/gen_ui_fx.py` → `Common/UI/Custom/Fx/`,
    0,16 Mpx), rejouées par `gui/UiFx` (`ui.clear` + `ui.append` dans un hôte). Atelier : fondu d'ouverture, fondu de la
    fiche à chaque recette, fond qui s'assombrit + fondu du panneau + reflet (Rare et plus) à chaque fenêtre de résultat.
    Menu Système : fondu à l'ouverture et à chaque onglet (`#FxTab`). Dialogue PNJ : réplique écrite lettre par lettre
    (« Continuer » la termine d'abord). À vérifier en jeu : que les voiles ne bloquent jamais un clic (retirés après
    0,7-0,9 s), la vitesse des fondus.
  - **[test] Décisions du 2026-12-06 : l'artisan devient aussi commerçant** (« éviter d'avoir plein de PNJ ») : les 10
    commerçants « métier » de `NpcTrades` (boutiques à 3 rangs + rachat) passent chez l'artisan le plus proche (Forgeron →
    Armurier, Alchimiste → Alchimiste, Meubles → Ébéniste, Tavernier → Cuisinier, Fermier → Jardinier, Mineur → Fondeur,
    Bûcheron → Scieur, Éleveur → Tanneur, Poissonnier → Pêcheur, Menuisier → Charpentier) ; **nouvelle boutique à 3 rangs +
    rachat** pour Sellier, Tisserand, Tailleur, Tailleur de pierre, Ferronnier, Arcaniste ; les postes déjà placés sont
    **convertis** au chargement (même rang) ; Banquier, Intendant, Immobilier, Dresseur, Maroquinier, Bailli, Gardien du
    portail restent des commerçants (services).
  - **[réponse]** bug visuel signalé dans le **dialogue / caméra** des PNJ (`guards/NpcDialogue`) : première correction (plus
    de téléportation en fin de dialogue si le joueur n'a pas bougé) ; décrire précisément le bug s'il reste.
  - **[test]** **Tenues des 16 artisans** (2026-12-07, « commence à faire les tenues de chaque PNJ métier ») : une tenue de
    travail en 4 pièces par atelier, `scripts/armures/gen_tenues_artisans.py` → `Armor_Artisan_<Atelier>_*`, portée par le
    PNJ via `Atelier.armor()` ; réservées aux PNJ, hors économie. Détail : `docs/plan-metiers-artisans.md` § 6 quinquies.
    À vérifier : chapeaux et cheveux, outils à la ceinture, robes en marchant. **Jar non reconstruit** (une partie était
    ouverte).
    - v2 du design (2026-12-07, « améliore le design des tenues ») : cols, poches, coutures, revers, bouts de chaussure,
      nœud de tablier, accessoires par métier.
  - **[test]** **Établis dédiés** (2026-12-07, v2 le 2026-12-09) : 16 blocs `Eldanior_Etabli_<Atelier>`
    (`scripts/ateliers/gen_etablis.py`), refaits d'après les captures : 2 blocs de large, 1 à 3 de haut, garnis d'objets,
    hitbox en plusieurs boîtes. **Bloc posable seulement** : vendu par l'artisan, jamais posé automatiquement à côté du
    PNJ (2026-12-09 ; les établis posés par l'essai précédent sont retirés à la ronde lente). **F seulement avec la
    compétence du métier** (sinon : parler à l'artisan) ; **établis du jeu bloqués** (sauf Forge Divine et Statue des
    Classes). Détail : `docs/plan-metiers-artisans.md` § 6 sexies. À vérifier : pose et côté de la 2e case, F et casse sur
    une case annexe, lumière, messages de refus. **Couture v3** (2026-12-09, essai) : bâti sur l'établi d'armure du jeu
    avec des objets du jeu, sur 3 blocs (casier à étoffes à gauche) (`gen_etabli_couture.py` + `blocky_kit.py`) : validée ; **les 15 autres refaits de même en v3** (2026-12-09,
    `gen_etablis_v3.py`, 3 blocs, à vérifier en jeu : pose sur 3 blocs, hitbox automatique, lumières). Jar à reconstruire hors partie. Artisanat
    n'ouvre plus la Forge divine (2026-12-09).
- **[test]** **Bannières de métier** (2026-12-09) : 12 bannières **sur pied, à poser au sol** `Eldanior_Banniere_Metier_<Id>`
    (`scripts/ateliers/gen_bannieres_metiers.py`), couleur du métier + médaillon à l'outil ; blocs posables à part (jamais
    sur les établis), vendus 500 dans la boutique de l'artisan. À vérifier : pose, orientation, balancement, hitbox.
    Détail : `docs/plan-metiers-artisans.md` § 6 septies.
- **[test]** **Établi de couture : pièces étirées en jeu** (2026-12-09) : le modèle avait 292 nœuds, le client n'en gère
    que 256 (`#define MAX_NODES_COUNT 256`). `blocky_kit.flatten` retire les nœuds vides (222 nœuds) et `write_bench`
    refuse tout modèle de plus de 255 nœuds. À revoir en jeu. Autres modèles du mod au-delà de 256 nœuds (entités/projectiles) :
    Apollo/Temple 983, RyuCeleste 733, Fujin/Cyclone 626, Dragon_Avatar 305, RyuHybride 267 : probablement déformés aussi.
- **[test]** **Dialogue cinématique avec les PNJ** (captures « Wynn the Weaver » / « Brom Copperhand » : « désactiver le HUD,
  zoomer sur le PNJ et le faire parler ») : F sur un PNJ civil → HUD masqué (jeu + mod, remis à la fin), caméra accrochée
  au PNJ devant son visage (`guards/NpcDialogue`, paquet `SetServerCamera` comme le mode spectateur du jeu), et en bas de
  l'écran : fondu noir, nom en capitales or, filet à losange, réplique en blanc, services en lignes cerclées (bulle + souris),
  « [Échap] Partir » et « Continuer » (réplique suivante, remplace « Discuter »). `Npc/NpcDialogue.ui` généré par
  `scripts/npcs/gen_dialogue_pnj.py` ; `Npc/Talk.ui` gardé pour le choix du familier. **Changement** : un PNJ à un seul
  service (marchand) salue d'abord au lieu d'ouvrir sa boutique directement. Le menu F sur un **joueur** (4e capture) est
  celui du 2026-12-01, inchangé. Les anciens écrans de quête PNJ (DialogueScreen, NpcMessageScreen) ne sont pas touchés.
  - À régler en jeu : cadrage (`NpcDialogue.DIST` 1,05 bloc, `POS_DROP` 0,18, `PITCH`), glissement (`LERP` 0,15), caméra
    décalée de côté si le joueur est à moins de 1,7 bloc. Vérifier que la caméra revient bien après Échap, Partir et
    l'ouverture d'un service.
  - Vu en jeu le 2026-12-06 : le PNJ se détournait pendant le dialogue (son IA « Watch » et les promenades reprenaient son
    regard). Corrigé : regard tenu vers la caméra (`NpcFacing.hold`, prioritaire sur les promenades), relâché à la fin.
  - Vu en jeu le 2026-12-06 : en quittant, le joueur se retrouvait dans le PNJ (le client déplace le personnage avec une
    caméra accrochée à une entité). Corrigé comme le mode spectateur du jeu : position et regard notés au début, joueur
    téléporté à sa place à la fin.
- **Corrigé** : déconnexion « #ApMetLock12 not found » à l'ouverture du menu (le 13e métier Couture, ajouté dans
  `Metier.java`, manquait dans `SystemPage.ui`) : `gen_apercu_ui.py` relancé (13 métiers), icône `Bench_Loom`.
- **[test]** **Notifications en haut à droite** (capture « This land is protected. ») : tout ce qui passe par
  `NotificationHelper` s'affiche au-dessus du suivi des quêtes (`hud/NotifHud`, `Hud/NotifHud.ui` par
  `scripts/system/gen_notif_hud.py`) : cadre bleu nuit, icône de couleur (« ! » rouge, triangle ambre, coche verte, « i »
  or), titre blanc, détail coloré ; 3 au plus, 6 s chacune, en attente pendant l'accueil ou un dialogue. Les **passifs et
  l'esquive restent en bas à droite** (`NotificationHelper.sendNative`).
  - v2 (même jour, « 2 à 3 selon l'espace, pas une par une ») : hauteurs fixes, cadre complet (titre + détail sur 2
    lignes, coupé par « … ») ou court (titre seul) ; autant que la place au-dessus des quêtes en contient (3 au plus), la
    plus récente en haut ; une nouvelle pousse la plus ancienne quand il n'y a plus de place.
- Compilé, **jar non reconstruit**.
- **[test]** **Tête de l'entité visée dans le cadre de la cible** (HUD en haut, à côté du profil) : le client n'a pas
  d'élément « portrait de créature » (seulement PlayerPortrait pour les joueurs) ; la tête passe donc par un objet caché
  `Eldanior_MobHead_<modèle>` (icône d'objet, hors atlas d'interface) affiché par `#TgHead`. Têtes découpées dans le portrait
  officiel de chaque modèle (`Icons/ModelsGenerated`) par `scripts/system/gen_tetes_monstres.py` : caméra des portraits
  retrouvée (rotation −43°), nœud `Head` projeté, carré + marge en 64 px. **255 portraits, 367 modèles** (familiers et boss
  du mod via `Parent`). Pas de portrait (modèle Player des PNJ humains, modèles du mod sans Icon) : emblème de monstre comme
  avant. Planche de contrôle : `--apercu`.
- **[test]** **Plus de « Lv.X » au-dessus des monstres** (le niveau est dans le cadre de la cible) : `MobNameplateColorSystem`
  et `MobNameplateUpdateOnDamageSystem` retirent le nom s'il commence par « Lv. » ; PNJ à titre (MobXP) : nom seul, sans
  niveau. Noms des boss, contrats, failles, familiers, gardes : inchangés (ils contiennent encore « Lv.X »).
  - À vérifier : la barre de vie du jeu reste-t-elle au-dessus des monstres sans nom (normalement oui : elle dépend du
    réglage client `DisplayEntityStatBars`).
- **[test]** **Indicateur « En combat »** au-dessus de la barre d'endurance : pastille rouge sombre à filet d'or + épées
  croisées (`Hud/CombatTag.ui`, `scripts/system/gen_combat_tag.py`, `#SkCombat` dans `SkillBarHud`). En combat = coup porté
  à une créature ou reçu d'une créature, pendant 8 s (`hud/CombatState`) ; chute, feu, poison ne comptent pas.
  - À régler en jeu : hauteur (`BOTTOM` 194 dans le générateur) si la pastille touche l'endurance ; durée (`COMBAT_MS`).

## Session du 2026-12-03

- **[test]** **Intro de la première connexion refaite + PNJ Tutoriel (Guide)** (« un HUD vide avec seulement un bouton
  texte « Rejoindre le Serveur », puis un fond noir avec des centaines de runes de couleur qui volent partout jusqu'à
  s'arrêter près de la statue de classes ; et un PNJ Tutoriel ») :
  - **HUD vide** dès l'arrivée : composants du jeu masqués (remis tels quels après le choix de classe) et HUD du mod
    suspendus (`Intro.suppressHud` dans Profil, Barre de compétences, Cible, Flèche de suivi, Quêtes). Écran **noir** avec un
    seul bouton texte doré **« Rejoindre le Serveur »** (`Accueil/Intro.ui`, `IntroPage`).
  - Au clic, **mini-film d'environ 12 s** : **200 runes** (12 glyphes × 12 couleurs, trois profondeurs) jaillissent du
    centre ou s'allument partout, volent en tous sens (trajectoires courbes, tourbillon qui grandit), puis **spiralent vers
    un halo autour du centre de l'écran et s'arrêtent** ; le noir s'éclaircit en 8 paliers et la **statue des classes
    apparaît au milieu du halo** (étincelles `MemoryUnlock` + son), les runes s'éteignent une à une, puis la fenêtre de
    classe s'ouvre. Sons : `SFX_Portal_Neutral_Open`, `SFX_Avatar_Powers_Enable_Local`, `SFX_MemoryRestored`.
    Runes déplacées par le serveur 20 fois/s au plus (proches à chaque image, moyennes 1 sur 2, lointaines 1 sur 3).
  - **Point d'arrivée** : `/es accueil --point` (admin, debout là où le joueur doit se tenir, **en visant la statue** : elle
    sera au centre du halo) ; `/es accueil --oublier` pour le retirer. Le nouveau joueur y est téléporté pendant l'écran
    noir et **y reste** après son choix ; sans point, comme avant (point d'apparition du monde).
  - **Fenêtre de classe réduite à 2 étapes** (Classe, Arrivée ; bouton « Commencer l'aventure ») : les étapes Bienvenue et
    Les gestes sont passées au Guide.
  - **PNJ Tutoriel « Guide »** (`GuardType.TUTORIEL`, rôle `Eldanior_Npc_Tutoriel`, invincible, tenue de lin, catégorie
    Exclusif du bloc de poste ; `/es garde poser tutoriel`) : F → `TutorialPage`, 4 étapes libres : **Le royaume** (6 cartes),
    **Les gestes** (3), **Progresser** (niveaux, compétences A/E/R/T, passifs et talents, la mort), **Premiers pas**
    (habitants, quêtes, l'or, les failles). Message après le choix de classe : « Le Guide vous attend près de la statue ».
  - Générateur `scripts/accueil/gen_intro_ui.py` (12 glyphes, 0,11 Mpx d'atlas). Compilé, **jar non reconstruit**.
  - À vérifier en jeu : la statue bien au centre du halo (selon le regard enregistré par `--point`), la fluidité des runes
    (si saccadé ou trop lourd : moins de runes ou 15 images/s), la rotation du regard à la téléportation, le fondu.
- **[test]** **Onglet Guilde : liste des membres refaite** (« améliore l'affichage de guilde et la liste des membres, enlève
  le bouton inviter ») : plus d'accordéon ni de pages ; compteurs En ligne / Membres (x / max) / Officiers, puis les membres en
  **cartes qui défilent** (avatar à initiale + pastille verte/grise, pseudo, niveau, rôle en couleur — Chef or, Officier bleu,
  Membre gris —, « En ligne · classe » ou « Hors ligne · vu il y a … ») triés Chef → Officiers → Membres, connectés d'abord.
  Un clic choisit un membre : sa fiche s'affiche dessous avec les actions du Chef (Promouvoir / Rétrograder / Exclure →
  « Confirmer l'exclusion » / Annuler). **Plus de bouton « Inviter »** : carte « Recruter un joueur : F sur lui, puis
  Recruter dans la guilde » (Chef et Officiers). Recrutement en une ligne (Ouvrir / Fermer), trésorerie avec séparateurs.
  Les absents gardent leur pseudo, rôle, niveau, classe et dernière présence (fiche `.roster` de `guilds.properties`,
  notée chaque seconde quand le membre est connecté) ; un membre exclu pendant son absence perd sa guilde à la connexion.
  Générateur `gen_pages_ui.py` (guilde), `GuildeTab`. Promouvoir / Rétrograder demandent toujours que le membre soit connecté.
- **[test]** **Passifs de l'onglet Classes (vue P) refaits, v2** : en-tête fixe (compteurs Passifs / Appris x/10 /
  Maîtrisés, 9 filtres en puces dorées quand actives, nombre de fiches ; **plus de métiers** : ils sont dans l'Aperçu), seules les fiches défilent. Fiche épurée
  (demande : « enlever on/off, pas de rang suivant juste un compteur, pas de bouton actif ; garder description, maîtrise,
  rareté ») : liseré à la couleur de la rareté, icône du thème (icônes de caractéristiques), nom, compteur « Rang 3 / 6 »,
  rareté · thème en couleur, description, barre de maîtrise ; « Oublier » gardé pour les passifs appris (seul moyen de
  libérer une place). **Plus d'interrupteur ON/OFF** : tous les passifs sont actifs, l'ancienne liste des passifs
  désactivés (`DisabledSkills`) est ignorée au chargement. Plus d'affichage de recharge ni d'origine CLASSE / APPRIS.
  `gen_competences_ui.py` + `passive_header()` de `gen_pages_ui.py`, `CompetencesTab`.
- **[test]** **Éclats, monnaie de la Boutique** (d'après les captures « Rune Coins ») : solde dans la bourse de la Boutique
  et prix des articles en Éclats ; bouton **Recharger** → fenêtre « Obtenir des Éclats » (5 packs : 500 / 1 000 / 2 500 /
  5 000 / 10 000, 4,99 € à 99,99 €) → fenêtre du lien de paiement (lien à copier, aussi envoyé dans le chat, bouton
  Terminé). **Fenêtre améliorée** : cartes entièrement cliquables (cadre doré au survol), fond coloré, badge sur le bord,
  pack le plus avantageux encadré d'or, **Éclats offerts** (+50 / +250 / +750 / +2 000 par défaut, 5e champ des packs), ligne
  « De quoi s'offrir : … » (plus bel article de la Boutique avec solde + pack), bandeau des 3 étapes, solde mis en avant ;
  fenêtre du lien : bouton Retour, « En attente du paiement… » qui devient « Paiement reçu : +N Éclats ! » tout seul (boucle en
  direct du menu, 2×/s), bouton Terminé vert. Soldes et packs : `shop/Eclats` (`eldanior_data/eclats.properties`, journal `eclats_journal.log`, réglages
  `boutique.properties` créé au démarrage). Crédit par `/es eclats donner <joueur> <nombre>` (admin ou **console**) ; un
  joueur hors ligne inconnu est crédité « en attente » sous son pseudo. **[réponse]** Il manque l'adresse de la boutique en
  ligne (`lien=` dans `boutique.properties`, vide = « lien pas encore configuré »), et la décision de brancher les achats en
  Éclats (que donne chaque article ? les montures n'ont pas d'objet).
- **[test]** **Barre du haut du menu refaite (v2, d'après la capture « OVERVIEW »)** : bande pleine bleu nuit à filet
  ardoise et ombre dessous, emblème Eldanior (losange) à la place du mot « Eldanior », onglets séparés par de fins traits et
  à largeur calculée sur le texte, onglet actif = bloc qui s'éclaire en or vers le bas + double filet crème + pointe, libellé
  crème (inactifs gris-bleu) ; pièces, icônes Amis / Titres / Cloche (+ sac admin) **sans cadre** (halo + trait d'or au
  survol), boîte « Banque » collée au bouton **Boutique bleu** (étincelle + échoppe), petite croix. Générateur
  `scripts/system/gen_barre_ui.py` (bloc >>> Barre de SystemPage.ui, textures Tb*). À vérifier en jeu : la pointe sous
  l'onglet actif (dépasse de la barre : coupée ?), la largeur des libellés (« Marché noir », « Échanges ») et que tout
  tient quand Famille + Échanges + Marché noir sont affichés en même temps.
  **Bourse v2.1** (2026-12-03) : capsule Banque (icône de temple + solde) | **Éclats** (compteur de la monnaie de la
  Boutique) + bouton « + » qui ouvre la Boutique sur « Obtenir des Éclats » ; bouton Boutique bleu à reflet et filet d'or.
- **[test]** **Boutique du menu refaite (v2, d'après la capture « STORE »)** : pleine fenêtre ; barre de catégories à
  icônes (En vedette, Lots, Cosmétiques, Familiers, Montures, Objets), bourse (pièces d'or portées) et recherche ; vitrine
  avec le **modèle 3D** de l'article (portraits `Eldanior_Visage_*`) et ses déclinaisons voisines, pastilles de couleur
  cliquables, prix « les N » / « l'unité » + économie, Acheter une / Acheter toutes / Voir les détails, avis « il vous manque »,
  carrousel ; cartes « Également en vedette » 3D sur fond de rareté (4 par rangée, 3 rangées, défilement). Catalogue et prix
  (en pièces d'or) dans `gui/tabs/BoutiqueTab`, mise en page `scripts/system/gen_boutique_ui.py`. **Rien ne s'achète** :
  Acheter affiche « la boutique ouvre bientôt ». À vérifier en jeu : les apercus 3D (taille, cadrage, et qu'ils ne débordent
  pas quand le contenu défile), la recherche (frappe), le carrousel. **[réponse]** Le catalogue (articles, déclinaisons,
  prix) est un exemple : à valider ou corriger, et dire si on branche de vrais achats.
- **[test]** **Onglet Classes, listes sans pages** : la liste des compétences défile (52 lignes = 50 places du sac de runes +
  E et R, compteur « n compétences · n associées ») ; la vue des passifs (P) aussi (80 fiches, plus de « Page 1 / 1 »).
- **[test]** **`/es system` supprimée** ; `/es party`, `/es duel`, `/es trade`, `/es guild`, `/es guilddisband` et
  `/es inventaire` réservées aux admins (touche F sur un joueur, cloche du menu, onglets Groupe / Guilde à la place). Messages
  nettoyés (invitations → « Répondez dans la cloche du menu (touche d'inventaire) », manuels de magie → « le menu, onglet
  Classes », bienvenue, choix de maison, hologrammes), étape « Les gestes » de l'accueil (ex-« Commandes »), Wiki du menu
  réécrit (pages L'essentiel, Groupe, Duel, Échange, Guilde, Famille, Noblesse). Un joueur qui avait choisi l'inventaire du
  jeu par `/es inventaire` retrouve le menu (choix ignoré s'il n'est pas admin). Reste : page Wiki « Territoires & parcelles »
  liste encore des commandes `/es parcel…` réservées aux admins.
- **[test]** **Groupe** : la tête du joueur (PlayerPortrait, comme le HUD) remplace le niveau dans le médaillon de chaque
  siège (initiale si le joueur n'est pas en ligne ou si `eldanior/hud_sans_portrait.txt` existe) ; niveau sous le rôle ;
  rangée des 4 pièces d'armure portées (casque, plastron, gants, jambières, silhouette si vide ; lues seulement pour un membre
  du même monde).
- **[test]** **Cour de l'Observateur refaite** (style des onglets v4) : bandeau (rune, cour, rôle, choix du trône admin),
  tuiles Trône du Roi / Trône de l'Empereur / Votre rôle, carte d'action (Votre Observateur avec sa tête, fiche, Révoquer /
  Exécuter ; Nommer = liste qui défile ; Votre serment = nom d'emprunt, rendre son titre), carte « La charge ». « Cour de
  l'Empereur Luo » (et non plus « du Empereur »).
- **[test]** **Page Titres refaite** (`gen_pages_ui.py`, >>> Titres) : titre affiché (couleur de rareté, catégorie,
  « Ne rien afficher »), bonus cumulés en 6 tuiles, collection par rareté (obtenus / total), liste en cartes sur 2 colonnes qui
  défile (60 cartes), vues Obtenus / À découvrir, filtre de rareté.
- **[test]** **Onglet Classes, fenêtre des compétences (2e passe)** : l'**arbre de talents ne disparaît plus jamais** (même
  en vue Passifs, qui passe dans la colonne du milieu) ; au survol d'une compétence, sa fiche (icône, type, touche, recharge,
  coût, rareté, description, soutiens) s'affiche dans une **case au-dessus de l'arbre** (`#SkHover`), qui sert aussi aux
  talents ; elle reste affichée après le survol pour pouvoir la faire défiler. **Descriptions longues** (jusqu'à 1 500
  caractères) : texte à hauteur libre dans une zone qui défile, plus de texte coupé ou qui déborde. Arbre plus serré (pas de
  58 px). Filtres des compétences sur 2 rangées de 5.
- **[test]** **Arbre de talents v3 (fenêtre de survol)** : plus de case au-dessus de l'arbre ; la fiche est une **petite
  fenêtre flottante par-dessus l'arbre** (`#SkHover` dans `#TlStage`, cadre d'or) : à côté du talent survolé (à droite, sinon
  à gauche, jamais sur le talent), en haut à gauche de l'arbre pour une compétence de la liste ; sa hauteur suit la longueur
  du texte (estimée par `ClassesView.lines`), elle se ferme quand la souris s'en va. Arbre agrandi (paliers espacés de 78 px,
  filets entre les paliers), légende (À prendre / Appris / Rang max / Palier fermé) et résumé des points sous l'arbre. Si le
  client refusait le placement par Anchor (« failed customUI »), créer `eldanior/classes_survol_fixe.txt` : la fenêtre reste
  alors en haut à gauche, hauteur fixe.
- **[test]** **Plus de fond noir translucide autour du contenu des onglets** (quêtes, groupe, etc.) : `#FrameBody` du panneau
  de contenu sans texture (`PanelBody`), dans le .ui et dans `scripts/system/gen_menu_ui.py` (frame_layers translucent) ;
  le fond global de la fenêtre et celui des cartes restent.
- **[test]** **Wiki = icône d'information** (« i », `IconInfo.png`, gen_barre_ui.py) à droite de la cloche des
  notifications ; l'onglet Wiki n'est plus dans la barre (bouton caché, même onglet ouvert par `#NavWiki`, allumé quand il
  est ouvert).
- **[test]** **Arbre de talents, design (3e passe)** : talents redessinés à 54 px (plus de flou d'agrandissement), halo d'or
  derrière les talents appris (`TlGlow`), fonds de branche en dégradé avec filet (`TlColBg` / `TlColBgOn` quand la branche a
  des points), numéros de palier dans des pastilles or (ouvert) / acier (fermé), ombre sous les liaisons, icône de la
  branche (son talent ultime) dans l'en-tête. Textures : `scripts/system/gen_talents_textures.py` (+0,08 Mpx).
- **[test]** **Zone de l'arbre agrandie et redessinée** : la carte Talents fait toute la hauteur de l'onglet (860 au lieu de
  692 ; « Votre build » ne couvre plus que les deux colonnes de gauche) et 666 de large (liste des compétences 480 → 430).
  Talents plus gros (54 px, icônes 36), paliers espacés de 80 px, bande de chaque palier (or pâle = ouvert, sombre = fermé),
  en-têtes de branche avec filet d'or et barre de progression (rangs pris / rangs de la branche). Géométrie écrite pour le
  Java dans `gui/tabs/TalentLayout.java` (généré par gen_pages_ui.py). À vérifier : la description de la classe dans
  « Votre build » (zone plus étroite, police réduite d'un cran), la liste des compétences à 430 de large.
- **[test]** **Arbre de talents : 9 paliers, 16 talents par branche** (avant 7 et 10) : trois voies aux paliers III et VI,
  jonctions IV et VII, deux voies au VIII, ultime au IX (l'un des deux parents au rang maximal). 90 nouveaux talents (6 par
  branche, `NEW` dans `scripts/classes/talents.py`, passifs inutilisés jusqu'ici : Frappe opportuniste, Posture solide,
  Corps robuste, Rempart, Corps endurci, Défi des géants, Résilience, Sang vital, Persévérance, Second souffle, Vision
  nocturne, Instinct de survie, Échine droite, Garde inébranlable…). Points pour ouvrir les paliers 0/3/8/14/22/32/45/60/75 ;
  196 rangs par arbre pour 99 points au niveau 999. Les talents déjà pris sont conservés. **[réponse]** noms et effets des
  nouveaux talents choisis sans validation. Lisibilité : liaisons plus épaisses (6 px) et plus claires, voile des talents
  fermés moins sombre, en-têtes de branche sur fond, filets entre paliers.
- **[test]** **Fenêtre de survol corrigée** : statistiques en 3 cases égales (Recharge / Coût / Rareté ne débordent plus à
  droite), Soutiens et condition coupés aux mots, hauteur estimée plus large (le bas des longues descriptions sortait) ;
  fermeture retardée de 180 ms et annulée par le survol suivant (elle clignotait en passant la souris), fiche non renvoyée si
  c'est le même élément ; clic sur un talent = onglet et fiche dans le même envoi.
- **[test]** **Évolutions : seulement le prochain palier** (« Palier N » / « Éveil » / « Transcendance », « prêt » ou
  « niv. X ») ; pour une classe de base aux ~30 voies : « N voies possibles, 3 tirées au sort à l'évolution » au lieu de
  3 cartes au hasard.
- **[test]** **Journal de quêtes trié par catégorie** : en-têtes de catégorie (nom, couleur, nombre), ordre de
  QuestCategory, liste qui défile (30 lignes).
- **[test]** **Groupe : barre de mana** sous la barre de vie de chaque membre.
- Compilé, jar NON reconstruit (partie en cours). À vérifier en jeu : la tête dans les sièges du groupe et chez
  l'Observateur, la largeur des 2 colonnes de titres, les filtres de rareté (7 boutons) qui tiennent sur une ligne,
  la fenêtre de survol (place à côté du talent, hauteur suffisante pour les longues descriptions).

## Session du 2026-12-02

- **[test]** **Touche T** : la touche arrivait mais le moteur refusait la rune (chaîne de la touche encore en cours) ; le mod
  attend la fin de cette chaîne et retente 0,6 s. Compilé, jar NON reconstruit (partie en cours).
- **[test]** **Onglet Classes** : survol d'une compétence = sa fiche dans la carte de droite ; clic = associer à la touche
  ouverte (E/R/T) ; clic droit = retirer. Si le menu ne s'ouvre plus : créer `eldanior/classes_sans_survol.txt`.
- **[test]** **Arbres de talents v2** (`scripts/classes/talents.py`) : v1 vue en jeu (« tout rempli, 141 points en
  trop »). v2 : par branche 10 talents reliés sur 7 paliers (bifurcations et jonctions, l'ultime exige son parent au
  max), talents de stats ET rangs de vrais passifs (vol de vie, exécution, épines, tourbillon, dernier rempart, or, XP…),
  124 rangs par arbre pour 1 point / 10 niveaux. Nouveau dessin (liaisons dorées, cadres or/acier/verrouillé, octogone
  pour l'ultime, « + » vert, paliers I–VII). Compilé, jar NON reconstruit (partie en cours). Les talents de la v1 sont
  remis à zéro (anciens identifiants).
- **[réponse]** Arbres : valeurs, rythme des points, réinitialisation gratuite ou payante, arbres pour Dragon / Observateur ?
- **[test]** **Flèche de suivi sous la boussole** (package `tracking`, compilé, jar NON reconstruit : partie en cours) :
  flèche d'or en 24 directions (une image par cran de 15°, une interface de mod ne tourne pas une image), distance
  (« 40 m · 3 m plus bas »), nom de la cible ; losange « Vous y êtes » à l'arrivée ; « Dans un autre monde » sinon. La
  cible apparaît aussi sur la carte et dans la boussole du jeu (icône par type, fluide). Le guide de quête descend dessous.
  Cibles, dans l'ordre : son corps (tant qu'il a des objets), puis la quête suivie / principale / autres (une seule flèche,
  les autres en icônes de boussole) : abattre = zone de chasse connue la plus proche (contrat, monstre étoilé, boss, poste
  du rôle) ou monstre vivant à moins de 64 blocs s'il est plus près ; Sensei ; adversaire désigné ; prime d'un joueur =
  SEULEMENT la dernière ville qui l'a vu ; criminel = son repaire ; contrat = sa zone ; attendus remplis = le PNJ à qui
  rendre la quête. À vérifier : sens de la flèche (si elle est inversée gauche/droite : un signe à changer dans
  `TrackHud.direction`), retard en tournant vite, icônes dans la boussole, place du guide sous la flèche.
- **[à faire]** Suivi : objectifs « aller à un lieu » et « parler à un PNJ » dans les quêtes en chapitres (avec le skill
  quest-creation) ; bouton « Suivre » sur les cartes Boss Mondial / failles / membres du groupe.
- **[test]** **Marché et Marché noir refaits en cartes** (`scripts/system/gen_marche_ui.py`, `gui/tabs/MarketView`,
  `shop/MarketTrade`) : tuiles Annonces / Mes ventes (n / 3) / Votre bourse + carte « Vendre un objet » (commande, taxe
  12 % ou « aucune taxe »), filtres Tout / Abordables / Mes annonces, tri qui tourne (récentes, prix ↑, prix ↓, rareté),
  12 cartes sur 2 colonnes (trait de rareté, quantité, vendeur, « il y a 3 h », prix grisé + « Trop cher » si la bourse ne
  suffit pas). Acheter → Confirmer / Annuler sur la carte ; Retirer pour le vendeur, « Admin » pour un admin. Marché noir :
  cartes charbon à filet rouge, masque, filtre actif rouge. Corrigé au passage : une carte vise son annonce (plus l'index :
  une vente entre-temps ne fait plus acheter l'objet suivant), l'objet acheté va dans tout l'inventaire (plus seulement la
  barre), un admin ne retire plus l'annonce d'un vendeur hors ligne (l'objet était perdu), date de mise en vente
  sauvegardée. Compilé, jar NON reconstruit. À vérifier : les 2 colonnes tiennent dans la largeur, la piste du prix
  (pièce d'or) et le bouton Annuler (✕) à côté de Confirmer.

## Session du 2026-12-01

- **[test]** **Icônes de compétence, touche T, Classes en pleine fenêtre** (jar reconstruit le 2026-12-02 à 10 h 39) :
  - le mod ne chargeait plus : les 159 objets-icônes `Eldanior_SkIcon_*` pointaient vers `Icons/Abilities/` (refusé pour un
    objet). Images copiées dans `Icons/ItemsGenerated/` et **réduites à 64 px** (elles faisaient 128 : vues zoomées).
  - **T = compétence 3** (« capacité 4 » des réglages) : marche maintenant avec n'importe quel objet en main et à mains nues
    (avant : seulement avec une arme à capacité). Exception : l'arbalète garde T pour recharger.
  - **onglet Classes** : la carte du personnage se cache, l'onglet prend toute la fenêtre (colonnes 340 / 480 / 616).
  - À vérifier : icônes entières dans les cases, T avec une pioche / un bloc / main vide, rien ne déborde dans Classes,
    la carte du personnage revient sur les autres onglets.

- **[test]** **Compétences par touche : liste + « Associer », touche T, icônes de compétence** (compilé, jar NON reconstruit) :
  - HUD : les cases E, R et la nouvelle **T** montrent l'icône de la COMPÉTENCE (`Icons/Abilities/<rune>.png`) au lieu de la
    pierre de rune : objets cachés `Eldanior_SkIcon_<rune>` (`scripts/runes/gen_icones_competences.py`, 159 objets ; à
    relancer après une nouvelle rune). Rangée du HUD élargie à 900 (A E R T à gauche, l'endurance du jeu au milieu).
  - Onglet Classes : plus de grilles de runes. Colonne du milieu = liste des compétences (icône, nom, rareté, recharge,
    coût, touche occupée), 8 par page ; clic = fiche à droite ; bouton **Associer à E/R/T** et **Retirer**. Emplacement T ajouté.
  - **Touche T** : le moteur n'a que 2 cases de compétence (E = case 0, R = case 3). T utilise la 4e touche de capacité du
    jeu (« Utiliser la capacité 4 » : **à lier sur T dans Réglages > Contrôles**) ; au chargement, chaque arme à capacité
    reçoit Ability4 = `Root_Eldanior_CompetenceT`, qui lance la rune choisie (gardée dans le sac, id dans
    `PlayerLevelData.SkillT`). Marche seulement avec une arme en main, pas avec l'arbalète (sa touche 4 = recharger).
  - À vérifier : log « touche T posee sur N arme(s) » au démarrage ; T lance la compétence (animation, mana, recharge sur
    le HUD) ; Associer / Retirer / échange E↔R ; icônes de compétence visibles (HUD, liste, fiche).
- **[test]** **Amis = icône** dans la barre du haut, à gauche du trophée et de la cloche, avec pastille rouge du nombre de
  demandes d'ami (l'onglet texte Amis est caché, comme Titres).
- **[test]** **Menu contextuel sur F et cadre de la cible** (d'après la capture « kiodrag » ; compilé, jar NON reconstruit) :
  - menu d'interaction refait en **petit menu contextuel à droite du viseur** (`Social/PlayerMenu.ui`, `gen_social_ui.py`) :
    pas de fond assombri, pseudo en capitales entre deux traits, ligne discrète (niveau, classe, PK/noblesse/maison/guilde),
    lignes « icône blanche + libellé » dans l'ordre Échanger, Ami, Duel, Groupe (puis Guilde, Famille s'ils sont possibles).
    Un clic **ferme le menu** et le résultat s'affiche en **notification** (vert / rouge). Échap ferme. Chuchoter : plus tard.
  - **nameplate inchangé** (décision : le pseudo seul ; l'emblème de classe au-dessus de la tête n'est pas fait).
  - **cadre de la cible** en haut (`hud/TargetHud`, `Hud/TargetHud.ui`, `scripts/system/gen_target_hud.py`) : miroir du
    profil, tête du joueur visé (PlayerPortrait), emblème de crâne pour un monstre, niveau, nom (or, rouge si PK ; monstres
    colorés selon l'écart de niveau), emblème de classe, vie et mana. Cible = ce que croise le regard à 24 blocs, gardée 6 s.
    Guide de quête resserré à 320 de large pour lui laisser la place.
  - À vérifier : position du menu à droite du viseur, icônes nettes, notification après un clic ; cadre visible sur un
    joueur et sur un monstre, tête du joueur visé, nom traduit des monstres, rien ne chevauche la boussole ni le guide.

- **[test]** **Menu : textes plus grands, fond noir, stats de combat** (compilé, jar NON reconstruit) :
  - toutes les polices du menu +2 (+3 pour les toutes petites) par `scripts/system/ui_textes.py`, appelé à la fin de chaque
    générateur (repère `// @textes-grossis` par bloc : jamais grossi deux fois). La fenêtre ne peut pas grandir en hauteur
    (déjà 1036 / 1080 unités).
  - fond noir translucide sur tout l'écran (racine de SystemPage.ui, 0,6 en plus du voile du jeu à 0,45).
  - « Afficher les stats de combat » : 8 offensives (dégâts physiques, critique, dégâts critiques, vitesse, saut, butin,
    événements rares, bonus d'XP) et 10 défensives (défense, esquive, vie, régén. de vie /min, mana, régén. de mana /min,
    endurance, chutes, malus réduits, vigilance), avec une icône par ligne ; bonus en vert, zéro en gris.
  - À vérifier : rien ne déborde (barre d'onglets, colonnes de la carte du personnage, fiches des onglets), fond assez sombre.
- **[test]** **Onglet « Classes » du menu** (ex-Compétences, d'après la capture « Classes » ; compilé, jar NON reconstruit) :
  carte « Votre build » (icône et nom de la classe, niveau, progression, description, évolutions) ; à gauche les
  emplacements **A** (arme tenue), **E**, **R** (runes), **P** (passifs), cliquables, et « Recommandé » (caractéristiques
  tirées des bonus de la classe, armes, runes de classe) ; au milieu les runes (équipées + sac) ; à droite « Talents » : fiche
  de la capacité choisie (recharge, coût, touche, rareté, soutiens, classe) puis « Arbres de talents · Bientôt ». P = les
  fiches de passifs. Gabarit : `scripts/system/gen_pages_ui.py` ; Java : `gui/tabs/ClassesView` + `CompetencesTab`.
  À vérifier : l'onglet s'ouvre (pas de « failed customUI »), clic sur A/E/R/P, glisser-déposer des runes, textes qui tiennent.
- **[test]** **F sur un joueur : menu d'interaction ; onglet Amis** (package `social`, compilé, mod démarré sur serveur
  isolé, jar NON reconstruit) :
  - v1 refusée par l'utilisateur : curseur façon SAO retiré (« juste son nom ») ; et F ne marchait plus sur rien (portes,
    coffres, PNJ) : le composant `Interactions` posé sur un joueur remplace aussi SA propre touche F. v2 : rien n'est posé
    sur les joueurs ; F est repérée par le paquet du client et les chaînes « Use » (`InteractionJoueurSystem`), avec la cible
    visée ou un rayon du regard (4,5 blocs, aucun bloc devant). Les composants de la v1 sont retirés à la connexion.
  - au-dessus du joueur : son pseudo seul (nom d'emprunt pour l'Observateur) ; rang, maison et PK sont dans le menu.
  - menu : nom en vert / rouge PK / or noble, niveau, classe, guilde, maison, rang ; Ajouter en ami / Retirer, Inviter dans
    le groupe (le crée au besoin), Recruter dans la guilde, Recruter dans la famille, Défier en duel, Proposer un échange.
  - demandes d'ami et invitations de famille dans la cloche (l'entrée dans une famille se fait par invitation acceptée).
  - onglet **Amis** après Groupe : demandes, amis en ligne puis hors ligne, Groupe, Retirer avec confirmation. `eldanior/amis.txt`.
  - À vérifier : F rouvre portes, coffres et PNJ ; F sur le joueur fictif ouvre le menu ; F sur un vrai joueur aussi.
- **[test]** **Joueur fictif figé** : il ne suit plus personne ; il reste à sa place (2,5 blocs devant vous à la création,
  tourné vers vous), figé et invulnérable, avec son pseudo, et rejoint quand même votre groupe (plus de recrutement à F).
  F sur lui : le menu d'interaction (il accepte tout de suite l'amitié et le groupe ; le reste répond « joueur fictif »).
  Les anciens joueurs fictifs recrutés retournent à leur poste et s'y figent. 4 au plus par créateur.
- **[test]** **Aperçu refait (v3, façon « Overview »)** : raccourcis en haut (Poche dimensionnelle, Runes, Titres,
  Notifications) ; cartes à en-tête sombre, filet d'or et ornement (`ApCard`, `ApOrnament`) ; Équipement avec les
  silhouettes du jeu dans les cases vides (casque, plastron, gants, jambières, utilitaire ; `gen_silhouettes.py`) ;
  Inventaire avec les vues Sac / Sac à dos, les 4 niveaux du sac à dos, le tri, la barre d'action numérotée 1-9 ; barre des
  gestes en bas ; carte Métiers avec « Palier total ». Cases de 60 (`ApSlot`), généré par `gen_apercu_ui.py`.
  À vérifier : silhouettes visibles seulement sur les cases vides, numéros de la barre au bon endroit, raccourcis.
- **[test]** **Joueurs fictifs** (`/es fictif creer [--nom] [--type] [--niveau]`, `inviter --quoi groupe|duel|echange|guilde`,
  `retirer`, admin) : un aventurier au pseudo de joueur (dans le groupe), figé à sa place depuis la passe ci-dessus, qui
  rejoint votre groupe (créé s'il le faut). Ses demandes arrivent dans la cloche ;
  Accepter / Refuser les efface seulement. Registre `eldanior/joueurs_fictifs.txt` (`guards/FakePlayers`).
  À vérifier : apparition, pseudo, ligne dans le groupe du HUD, notifications.
- Jar reconstruit le 2026-12-01 à 11 h 44 (seuls des serveurs orphelins tournaient).
- **[test]** **Profil du HUD (v4, d'après la capture)** : tête du joueur dans le médaillon (élément `PlayerPortrait` du
  client, jamais utilisé par le jeu dans un .ui), cercle d'acier sur losange, losange de niveau, cartouche translucide à
  grecques d'or ; bandeau d'infos collé en haut à droite, en dégradé vers la gauche. Compilé, jar NON reconstruit.
  Si « failed customUI » à la connexion : créer `eldanior/hud_sans_portrait.txt` (icône de classe à la place, sans
  recompiler) et me donner la ligne du `*_client.log`.
- **[test]** **Menu système v4 (d'après les 8 captures de la référence)** : en-tête de page (losange + titre doré + sous-titre),
  cartes plates bleu nuit à la place du cadre doré du jeu (rouges pour un criminel), carte du personnage refaite (statut à
  gauche, liens à droite, personnage 3D sur un emblème, vitaux, caractéristiques avec l'avis « point à répartir », bouton
  « Afficher les stats de combat » → colonnes offensives / défensives). `scripts/system/gen_menu_ui.py`. Compilé, jar NON
  reconstruit.
- **[test]** **Aperçu v4** : armure (colonne gauche) et utilitaires (sous le personnage) dans la carte du personnage,
  raccourcis à droite ; cadre « Statut » (6 tuiles) au-dessus de l'inventaire, remplacé par le sac à dos au clic sur une
  icône de sac (bouton « Retour ») ; l'inventaire reste l'inventaire. **Groupe** (5 sièges, inviter, règles), **Guilde**
  (fiche, tuiles, contrats, membres et gestion ; sans guilde : guildes qui recrutent ; noble : carte « indisponible »),
  **Quêtes** (journal cliquable + fiche, bouton « Suivre cette quête »). `gen_apercu_ui.py`, `gen_pages_ui.py`.
  À vérifier : ouverture du menu, glisser-déposer armure/utilitaires depuis la carte, clic sur un sac à dos, guilde
  avec la liste d'invitations dépliée (peut dépasser la carte).

## Session du 2026-11-30

- **[test]** **HUD et menu agrandis, v3 « pixel perfect »** : mesures prises sur les captures du serveur MMO (l'interface
  du jeu fait 1080 unités de haut ; nos textes de 10-13 faisaient 8-10 points à l'écran). Nom 22, titres de quête 18,
  objectifs 15, compteurs 14-17 ; portrait 104 avec l'icône du type de classe et le blason du rang à côté du nom ;
  compétences Q 80 / E-R 64, touches 24 ; barres de vie et mana 22 ; bandeau d'infos 40 ; suivi des quêtes 380 de large.
  Textures refaites à 2 px par unité pour leur taille exacte (`gen_hud_mmo.py`), documents du HUD générés par
  `scripts/system/gen_hud_ui.py`. Menu : panneaux 880 de haut, contenu 980 de large, barre du haut 52, onglets en 14,
  cases de l'Aperçu 64, cartes de métier 94×118. Vérificateur des .ui : `scripts/system/check_ui.py` (à lancer après
  chaque changement d'interface). À vérifier en jeu : lisibilité, rien ne déborde à droite de la barre du haut.
- **[test]** **Menu et HUD, 3e passe** (demande : netteté, détails, notifications, trophée, sac à dos) :
  - barre du haut du menu : pièces portées (impériales, or, argent, cuivre) + banque, **trophée** = Titres (l'onglet texte
    Titres est caché), **cloche** = panneau Notifications avec pastille rouge ; la même cloche apparaît dans le bandeau du HUD ;
  - **Notifications** (`gui/tabs/NotificationsTab`) : invitations de groupe / guilde / échange et défis en duel avec
    Accepter / Refuser (mêmes actions que `/es party|guild|trade|duel accept|decline`), points de caractéristique (Voir →
    Aperçu), prêt de la banque (reste à rendre, échéance) ;
  - **sac à dos** dans l'Aperçu : boutons Sac / Sac à dos pour la grille, 4 niveaux (9 → 36 cases) allumés ou cadenassés,
    tri du jeu (Type, Rareté, Nom) ;
  - netteté : icônes dessinées à leur taille (trophée, cloche, cadenas, pastille), blasons de rang du suivi des quêtes
    rendus à 26 px au lieu d'être réduits de 116 px, petits textes grossis.
  À vérifier : Accepter depuis la cloche (groupe, guilde, duel ; l'échange ouvre sa fenêtre), la vue Sac à dos et le tri,
  la largeur de la barre du haut quand beaucoup d'onglets sont visibles.
- **[test]** **Onglet « Aperçu » du menu système** (façon « Overview », ouvert par défaut et par la touche d'inventaire) :
  au centre l'armure, les utilitaires, le sac et la barre d'action (clic = équiper / ranger / passer du sac à la barre,
  glisser = poser à la case, échange si les deux cases l'acceptent) ; à droite les 12 métiers (appris ou non, palier
  Novice → Maître et avancement). `gui/tabs/ApercuTab`, panneau généré par `scripts/system/gen_apercu_ui.py`.
  À vérifier : les 4 grilles se remplissent, un clic sur un casque l'équipe, glisser entre sac et barre, les icônes d'établi.
- **[test]** **HUD complété** (éléments manquants par rapport au serveur MMO) : bandeau en haut à droite (pièces portées
  impériales/or/argent/cuivre, banque, joueurs en ligne, heure du monde, nom du monde, `Hud/InfoBar.ui`) ; guide de quête
  sous la boussole (`Quest/QuestGuide.ui`) ; barres de vie et de mana avec les nombres (celles du jeu masquées) ; avis
  « point de caractéristique disponible » ; compétences décalées à gauche pour laisser l'endurance au centre.
  À vérifier : rien ne chevauche la barre d'objets ni l'endurance, l'heure suit le jour, les barres suivent les dégâts.
- **[test]** **Touche d'inventaire → menu système** (demande de l'utilisateur, d'après un serveur MMO) : le client demande la
  fenêtre de fabrication rapide à chaque ouverture de l'inventaire ; `config.NoPocketCrafting` la fournit et `gui.InventoryKey`
  ouvre alors le menu système par-dessus (pas avec un coffre ou un établi ouvert). Bouton **Inventaire** dans la barre du haut
  du menu = inventaire du jeu ; `/es inventaire` = la touche ouvre toujours celui du jeu (choix retenu,
  `eldanior/inventaire_natif.txt`). À vérifier : le menu s'ouvre bien à la touche, le bouton Inventaire ouvre celui du jeu
  sans revenir au menu, les coffres et établis restent normaux.
- **[test]** **Menu système : barre d'onglets en haut de l'écran** (`SystemPage.ui #TopBar`) à la place de la colonne
  d'icônes : onglets en texte (actif en or avec une pointe), niveau et or, Inventaire, fermer. Textures :
  `scripts/system/gen_hud_mmo.py`. À vérifier : tout tient en largeur, le panneau ne passe pas sous la barre.
- **[test]** **HUD façon MMO** : profil en haut à gauche (`hud/ProfileHud`, médaillon au rang d'aventurier, niveau, nom,
  classe, XP ; remplace la barre d'XP du bas) avec les autres membres du groupe dessous ; suivi des quêtes compact à droite
  (`gen_quest_hud.py` refait) ; **barre de compétences** au centre au-dessus des barres de vie/mana (`hud/SkillBarHud`) :
  Q = capacité de l'arme (jauge d'énergie), E = rune de la compétence 1, R = rune de la compétence 2, avec les soutiens et
  la recharge (notée au lancement d'une rune du mod). La barre de capacités du jeu (bas droite) est masquée.
  À vérifier : touches A/E/R (A affiché à la place de Q, demande du 2026-12-01 ; une touche changée dans les réglages n'est pas reflétée), recharge
  juste, jauge de l'arme, carte de l'Observateur (Arkies Domini, à droite) qui peut chevaucher le suivi des quêtes.
- **[test]** **Corps debout corrigé** (retour en jeu : « debout et les yeux qui clignent ») : une emote ne s'applique pas à
  un PNJ. Le corps reçoit maintenant une copie du modèle du mort dont **toutes les animations** (repos, marche, chute…) sont
  la pose couchée, avec les yeux fermés (animation `CorpsYeux` dans l'emplacement Face) et une hitbox basse et large.
  Modèle porteur des animations : `Server/Models/Eldanior/Eldanior_Soumission.json` (généré par
  `scripts/statuts/gen_soumission_anims.py`), code `statuts/PoseModels`. L'emote `Eldanior_Corps` est supprimée.
  À vérifier : couché, yeux fermés, F toujours possible sur la hitbox basse.
- **[test]** **Aura de dignité sur les PNJ** (`AuraNpcSystem`, demande de l'utilisateur pour tester) : tout PNJ au modèle du
  joueur (villageois, gardes, aventuriers, criminels…) plie devant un porteur d'aura. Un PNJ est au palier -1 : Chevalier =
  1 degré, Baron 2, Comte 3, Duc 4, Marquis 5, Roi 6, Dragon 7 (moins au bord de l'aura, atténué si son niveau est plus
  haut). Il se tourne vers le porteur, reste figé pendant le geste ou la posture (emplacement Status, animations du modèle),
  ne peut plus le frapper à partir du 4e degré, et le porteur gagne son bonus de domination. Pas de malus de stats (les PNJ
  n'en ont pas). Commandes d'essai : `/es aura dignite <n>` (5, 15, 30, 50, 75, 100, 1000) et `/es aura basculer`.
  À vérifier : les postures des PNJ, qu'ils reprennent leur activité après, et les postures du JOUEUR (toujours par emote :
  si elles ne marchent pas non plus, passer les joueurs sur la même méthode).
- Assets validés sur serveur isolé, **jar reconstruit le 2026-11-30 à 16 h 21**.

## Session du 2026-11-29

- **[test]** **Effets de statut** (package `statuts`, catalogue `scripts/statuts/conception.py` → `gen_statuts.py`, liste dans
  `docs/statuts.md`) : 11 malédictions (Faiblesse, Fragilité, Sang Maudit, Mana Fêlé, Silence, Oubli, Malchance, Fardeau,
  Sceau de Mort, Peste contagieuse, Pillard) et 14 effets de combat (Affaibli, Ralenti, Épuisé, Esprit Embrumé, Armure Brisée,
  Saignement, Gel progressif, Peur, Désarmé, Aveuglé, Exposé, vulnérabilités feu/froid/foudre), chacun avec son icône (128 px).
  Malédictions sauvegardées (clé `Statuts`), elles s'écoulent hors ligne et restent après la mort ; Sang Pur retire les effets
  de combat, jamais les malédictions. Essai : `/es statut donner <id> [--secondes N] [--cumuls N] [--joueur nom]`,
  `/es statut retirer <id|tout>`, `/es statut liste`. Sur un monstre : visuel seul. À vérifier en jeu : icône et minuterie
  dans le HUD, baisse des stats (Faiblesse x3), Peste qui passe à un autre joueur, Sceau de Mort à la fin, gel au 5e cumul de
  Gel, Silence (la rune se dissipe), visuel remis après la mort.
- **[plus tard]** **Sources des statuts** (décision de l'utilisateur) : objets, runes, monstres, boss et autres. Rien ne les
  pose encore, sauf la commande admin. Il faudra aussi un moyen de lever une malédiction (prêtre, objet…).
- **[test]** **7 passifs contre les statuts** (série DEFENSE, `conception.py`) : Esprit d'Acier (durée des malédictions),
  Âme Inflexible (ignorer une malédiction), Corps Endurci (malus de stats réduits), Résilience (immunité après un effet de
  combat), Regard du Défi (Peur, immunité au rang 6), Renvoi du Mal (renvoie la malédiction au lanceur), Échine Droite
  (moins de degrés devant une aura). 97 séries ; `gen_passifs` → `gen_economie` → `gen_coffres` relancés.
- **[test]** **Aura de dignité refaite** (`RuneAuraSystem`) : les joueurs de dignité plus faible dans le rayon plient selon
  l'**écart de palier** : 1 tête baissée, 2 inclinaison, 3 inclinaison profonde (ralenti), 4 un genou, 5 deux genoux,
  6 prosterné (plus aucune compétence), 7 écrasé face contre terre (Dragon devant un joueur sans dignité). Un degré de moins
  au-delà du tiers du rayon, deux au-delà des deux tiers ; atténué si la victime a un niveau plus haut ; Échine Droite en
  retire. Degrés 1-3 : geste rejoué toutes les 6 s ; 4-7 : posture tenue 2 à 5 s (immobile) puis 3 s de répit. Celui qui
  plie perd **5 % de stats par degré**, le porteur en gagne 5 % par degré (le plus fort qu'il impose) ; à partir du 4e degré
  on ne peut plus frapper le porteur. Artistes martiaux toujours insensibles. Poses : `scripts/statuts/gen_soumission_anims.py`
  (emotes `Eldanior_Soumission_1..7`). Remplace l'ancien ralentissement ; la zone draconique (chaleur) reste.
  À vérifier en jeu : les postures sur le joueur (emplacement Emote), sa caméra pendant la posture, le sens des poses
  (genou, prosternation), et que le joueur reprend la main après la posture.
- **[à regarder]** Les emotes `Eldanior_Soumission_*` apparaissent peut-être dans la roue des emotes des joueurs.
- **[test]** **Corps laissé à la mort** (package `corps`) : les objets que le jeu aurait lâchés (50 % de chaque pile qui
  tombe à la mort, ×2 avec la Malédiction du Pillard) vont dans un corps couché à l'endroit de la mort (PNJ `Eldanior_Corps`
  habillé du skin du mort, « Corps de X »). Tout le monde le fouille avec F (fenêtre de coffre du jeu, on ne peut que
  reprendre) ; vide, il disparaît ; au bout de 30 min, il disparaît avec ce qu'il contient. Jamais dans les failles.
  Contenu sauvegardé (`eldanior_data/corps.bson`) : après un redémarrage, le corps revient, mais avec l'apparence par défaut
  si le mort n'est pas connecté. À vérifier en jeu : la pose couchée (emote sur un PNJ), la touche F, la fenêtre, la
  disparition à vide, l'écran de mort (liste des objets perdus), une mort en duel (le corps apparaît aussi).
- Assets validés sur serveur isolé (seuls échecs : `Launch_Projectile_Spell` et une page de passif au nom malformé, déjà
  présents avant). **Jar reconstruit à 22 h 40** (aucune partie ouverte).

- **[test]** **Moins de compétences dans les coffres** : poids des familles « page » (passifs) et « manuel » (runes) divisés
  par 2 dans `scripts/coffres/conception.py` (puis `gen_coffres.py`). Chance par objet tiré, avant → après : donjon commun
  10 → 5,5 % / 8 → 4,4 % ; donjon 12 → 6,7 % / 10 → 5,6 % ; boss 15 → 9,3 % / 15 → 9,3 % ; légendaire 24 → 15,8 % /
  24 → 15,8 % ; failles F 8 → 4,3 % / 5 → 3,2 %, E 10 → 5,5 % / 8 → 4,4 %, D 13 → 7,9 % / 11 → 6,7 %, C 14 → 8 % / 12 → 6,9 %.
  Les coffres sont les seules sources de pages et de manuels (les monstres n'en lâchent pas). Pas de Java : jar à reconstruire
  pour embarquer `eldanior/coffres.json`.
- **[test]** **Instinct de Survie corrigé et refait** (`DetectionSystem`) : le radar s'allumait dès le premier point de Chance,
  **même sans la compétence** (il ne regardait que la « portée des menaces »). Maintenant : seulement avec le passif ; menaces =
  monstres hostiles, hors-la-loi et joueurs hors du groupe, de la guilde et de la famille (plus les villageois, gardes, animaux,
  familiers, invocations, morts) ; balayage 1 fois par seconde dans le monde du joueur (avant : toutes les entités du serveur à
  chaque tick, mondes mélangés) ; alerte en bas à droite quand une **nouvelle** menace arrive (une toutes les 4 s au plus) avec
  les 3 plus proches, leur distance et leur direction (devant/derrière/gauche/droite), joueurs invisibles signalés. À vérifier :
  le sens gauche/droite, les noms des monstres (plaque de nom).
- **[test]** **25 passifs de plus (2e lot)** dans `conception.py` : esquive (Réflexes Aiguisés, Contre-Attaque, Pas de l'Ombre,
  Second Élan), résistances (Pare-Flèches, Peau du Tonnerre, Chute Féline, Sang Pur, Défi des Géants, Garde du Duelliste),
  combat (Tueur de Géants, Critique Dévastateur, Duelliste, Lame Venimeuse, Tourbillon, Frappe Étourdissante), protection
  (Armure Lourde, Garde Préparée, Protecteur, Inébranlable), XP et gains (Mentor, Apprenti Prodige, Fortune, Main Verte,
  Bûcheron). 150 pages neuves. Effets sans particules : `Eldanior_Passif_Venin_R1..6`, `Eldanior_Passif_Etourdi`. Récoltes :
  `GatherPassiveEvents`. À vérifier en jeu : recul réduit (Inébranlable), poison et étourdissement, récolte avec F (Main
  Verte : l'événement d'utilisation du bloc n'est peut-être pas émis par les cultures ; casser la culture mûre marche),
  causes de dégâts « Projectile », « Lightning », « Fall ». **Butin** : les coffres tirent une famille (page, manuel…) puis un
  objet de cette famille : ajouter des pages ne change pas la chance d'avoir une page (les lignes de `LootTableConfig` ne
  servent pas à l'ouverture des coffres à profil).
  Compilé, **jar à reconstruire hors partie**.
- **[test]** **Statue des Classes** (`Bench_Class_System`) : elle a son propre modèle et ne reprend plus le Banc des
  Souvenirs. Une Gardienne des Voies en marbre, sans visage, tient un orbe de cristal qui flotte et tourne. Derrière elle, une
  auréole d'or porte les 5 médaillons des classes de base (épée, bâton, arc, dagues, pièce). Elle a aussi son nom, son icône
  et sa hitbox. Généré par `scripts/classes/gen_statue_classes.py src/main/resources [aperçu]`. Rien n'a changé dans le code.
  À vérifier en jeu : l'animation de l'orbe, la lueur `Lore_Note_Glow` au pied et la hitbox (l'auréole fait 2 blocs de large).
  **Jar à reconstruire hors partie.**
- **[test]** **Notifications en bas à droite** (fil de notifications du jeu, `PassiveNotifier`) : « Esquive ! » à chaque esquive
  automatique réussie, et « Passif : Frappe Instinctive · Parade » quand des passifs se déclenchent (attaque, défense, ennemi
  tué, Prospecteur, Économie Arcanique). Un même passif n'est annoncé qu'une fois toutes les 5 s ; les passifs permanents
  (dégâts fixes, réductions, stats, maîtrises d'arme, Brise-Armure, Soif de Sang…) ne sont jamais annoncés
  (`IPassiveCombatSkill.notifies()`). Toujours aucune particule. Compilé, **jar à reconstruire hors partie**.
- **[test]** **20 nouveaux passifs à 6 rangs** (`scripts/passifs/conception.py`, section « NOUVELLES SERIES ») : Exécuteur,
  Coup dans le Dos, Brise-Armure, Sang du Berserker, Étendard de Guerre, Épines, Peau Élémentaire, Garde Inébranlable, Pas Léger,
  Soif de Sang, Festin du Vainqueur, Esprit Calme, Dernier Rempart, Élan du Chasseur, Affinité Runique, Flux Runique, Économie
  Arcanique, Prospecteur, Érudit, Langue d'Argent. Les **« Pages effacées »** reprennent du service : 32 d'entre elles apprennent
  un rang d'une nouvelle série (91 pages neuves pour le reste) ; pages dans le butin (mêmes chances que Frappe Instinctive au
  même rang), les coffres et `prix.json`. Effets hors combat dans `PassiveHooks`, `PassiveTickSystem` (Pas Léger, Esprit Calme)
  et `ProspectorBreakEvent`. **Flux Runique changé** : réduire la recharge des runes est impossible côté serveur (le client
  garde sa propre recharge), il donne +X % de dégâts 5 s après une rune. **Dernier Rempart** a un délai propre (10 → 4 min).
  L'**Érudit** compte toute l'XP gagnée sauf l'admin et le duel (`addExperienceRaw`). À vérifier en jeu : renvoi des Épines,
  endurance de la garde (multiplicateur du moteur), vitesse de l'Élan, remboursement de mana, prix chez un marchand, minerai
  du Prospecteur. Compilé, **jar à reconstruire hors partie**. `gen_passifs.py` lit maintenant les rangs des anciennes classes
  dans `scripts/passifs/ancien/tiers.json` (elles ont quitté git dans « update V1.2 »).
- `skill_page_baton_magique` reste une page effacée (aucun objet n'existe pour elle).

- **[test]** Nom des gardes, patrouilleurs, chevaliers, gardes royaux, chevaliers errants et assassins : le rang martial
  (« Disciple Martial », « Expert Martial »…) n'est affiché que pour les PNJ de l'Empire Luo ; ailleurs le rôle (« Garde »,
  « Patrouilleur », « Chevalier »…). Disciples et Sensei gardent leur rang partout. Le combat (aura de Ki, techniques) ne
  change pas. Compilé, **jar à reconstruire hors partie**.
- **[test]** **Arts martiaux réservés à l'Empire Luo** : hors de l'Empire, gardes, patrouilleurs, chevaliers, gardes royaux,
  chevaliers errants et assassins se battent **sans** aura de Ki, techniques, lames ni réduction des dégâts
  (`MartialRanks.practices`). Disciples et Sensei du dojo gardent leurs arts partout.
- **[test]** **Domaine Divin au Maître Suprême, Incarnation de l'Âme au Dieu Martial** (inversés) : fiches et objets des runes,
  manuels (« la classe Maître Suprême ou plus haut »), classes de la voie, PNJ martiaux. L'Incarnation donne toujours 2 doubles
  pendant 30 s. Les joueurs Maître Suprême qui avaient déjà appris l'Incarnation la gardent (rien n'est retiré).
- **[test]** **`/es family` retirée** : tout était déjà dans les fenêtres (onglet Famille pour choisir sa maison, Terres de
  l'intendant pour un duché, « Accueillir » chez l'intendant, Comptoir dans la catégorie Empire). Le message de promotion
  Marquis / Duc renvoie maintenant vers ces fenêtres.
- **[test]** **Esquive automatique : hologramme + dash de 8 blocs** (`EsquiveDash`) : à l'esquive, une copie bleutée du
  joueur (skin, pose) reste là où il a été visé pendant 1,5 s puis se dissipe en éclats ; le joueur file sur 8 blocs (environ
  3 avant, +5) à vitesse constante pendant 0,3 s, puis s'arrête en douceur, en laissant une traînée bleu-blanc. Protégé des
  chutes 2 s. À vérifier : distance réelle (`EsquiveDash.DISTANCE`), rendu de l'hologramme, sens gauche/droite. Compilé,
  **jar à reconstruire hors partie**. Validé par l'utilisateur en jeu (« c'est ce que je voulais »).
- **[test]** **Esquive : coups dans le dos et direction du dash** : la règle « moitié de chance dans le dos » est retirée (de dos,
  l'esquive ne se déclenchait presque jamais). Le dash essaie plusieurs directions à l'opposé de l'ennemi (jusqu'à 90°),
  écarte murs et rebords de plus de 4 blocs (le dash s'arrête avant, même vitesse ; pas de test de rebord en l'air) et
  préfère le sens où le joueur se déplaçait. À vérifier : esquive de dos, dos au mur, au bord d'une falaise, en courant
  (si la vitesse du joueur n'est pas connue du serveur, la préférence de mouvement ne joue pas). Compilé, **jar à
  reconstruire hors partie**.
- **[test]** **Exécution Céleste, rendu réaliste** (même jour) : plus aucun anneau qui grandit, colonne ni éclat doré autour du joueur ; traînée de lame = vrai ruban accroché à la poignée (`Root_Execution_Trainee_*`, trails `Execution_Lame*`, particules fines seulement si le ruban ne démarre pas) ; impacts d'épée vanilla (`Impact_Sword_Basic_New`, `Impact_Critical` à la décapitation), poussière aux appuis, aux freinages, pendant les ruées et sous les épées qui tombent ; croissant d'air vanilla devant l'Apprenti ; particules d'aura affinées. À vérifier : le ruban apparaît-il bien quand le serveur lance l'interaction sur un joueur ?
- **[test]** **Exécution Céleste v2, « Voie du Iaijutsu »** (ta description détaillée phase par phase) : 16 animations propres (`scripts/artefacts/execution_anims.py` : posture, concentration, dégainage, coupes, fin, rengainage lent, corps et jambes par cinématique inverse), trajectoire réelle de la lame exportée (`eldanior/execution_trajectoires.json`) pour que les traînées suivent la lame, sort réécrit en chronologie à l'image près (`ExecutionCeleste.java`). Apprenti : 1 coupe horizontale ; Disciple : croix dorée ; Expert : ruée + 3 coupes, images de départ ; Maître : 2 épées aux épaules, main gauche qui désigne, épées à 3 hauteurs qui convergent ; Grand Maître : arsenal de 4 rangées (52 épées max) qui tombe ; Saint : projections katana en main (debout/accroupies/suspendues), réseau d'éclairs, coupes simultanées, zone quadrillée ; Maître Suprême : lame divine qui grandit, domaine, temps suspendu (ennemis figés et ternes), jugement instantané, dissipation. Lanceur immobilisé pendant les phases immobiles (`Execution_Ancrage`), geste interrompu à la mort. L'interaction de lancement ne joue plus IaiCharging (elle effaçait la posture). À vérifier : sens réel des coupes, yeux fermés (`Exec_Yeux_Fermes`, essai), katana tenu par les images rémanentes, charge réseau de l'arsenal, durées. Compilé, **jar à reconstruire hors partie**.
- **[à faire]** Classes cachées : obtenues par un exploit comme l'Observateur (ex. Chevalier de la Mort après le Roi de la
  Mort, Champion de l'Arène après N duels gagnés), Légendaire au plus.
- **[à faire]** Quête d'Éveil (niveau 650) : aujourd'hui seul le niveau est demandé.
- **[à faire]** Dompteur ↔ Familiers : bonus du familier, ordres d'attaque.
- **[réponse]** Manuels de runes : les runes de Lumière, Terre… sont réservées aux mages ; les ouvrir au Clerc (Lumière),
  au Dompteur (Terre) ou attendre leurs runes propres ?
- **[réponse]** Transcendance (niveau 900) : une classe par lignée (proposé) ou une par famille ?
- **[réponse]** Chantier identité (armes signature, une rune propre par classe) : commencer par le Guerrier ?
- **[à faire]** Illustrations : fonds « cieux » trop clairs (personnage peu lisible), plusieurs assassins sur le même décor
  de toits ; marge de l'atlas d'interface ~5 Mpx seulement.
- **[test]** Croix rouges corrigées (atlas plein, images en demi-résolution) : jar à reconstruire hors partie, vérifier
  `Texture atlas rejected` = 0 dans le dernier `*_client.log`.
- **[test]** Notification d'apprentissage d'une rune : renvoie vers `/es system`, onglet Compétences.

## Liste de contrôle — accueil des nouveaux joueurs (2026-11-25)

Java : `accueil/Welcome.java` (ouverture, fin, remise à zéro), `accueil/WelcomePage.java` (fenêtre),
`accueil/WelcomeCommand.java` (`/es accueil`) ; fiche : `PlayerLevelData.OnboardingDone` ; fenêtre et illustrations :
`python3 scripts/accueil/gen_accueil_ui.py` (`Common/UI/Custom/Accueil/`). **Pas de race** : tout le monde est humain.
Compilé, jar reconstruit le 2026-11-25 à 19 h 31.

- [ ] Nouveau joueur : la fenêtre s'ouvre ~3 s après l'arrivée, ne se ferme pas avec Échap ; le joueur est invisible pour
      les autres et ne prend aucun dégât.
- [ ] 4 étapes : Bienvenue (Royaume, Empire Luo, Votre destin), Commandes (`/es system`, groupe et duels, commerce),
      Classe (Guerrier, Mage, Archer, Assassin, Marchand ; plus de Novice), Arrivée.
- [ ] « Se connecter » : classe appliquée (bonus, passifs), visible et vulnérable de nouveau, point d'apparition du monde
      par défaut, titre « BIENVENUE À ELDANIOR ».
- [ ] Admin, fiche d'un joueur, carte **Première connexion** (deux clics) : tout effacé (comme une perte totale, poche et
      sac compris), 1 000 or, et la fenêtre s'ouvre chez lui.
- [ ] Déconnexion pendant l'accueil : la fenêtre se rouvre à la connexion suivante.
- [ ] `/es accueil` **réservé aux admins** : aperçu refermable, rien n'est appliqué (le vrai accueil si l'admin ne l'a pas fini).
- [ ] Corrigé le 2026-11-25 : « Première connexion » sur soi-même déconnectait le client (`#IntCat0` introuvable) : l'écran
      admin se ferme d'abord, l'accueil s'ouvre 1 s après la remise à zéro. Jar reconstruit à 19 h 31.
- [ ] Les joueurs existants ne voient pas la fenêtre (fiche sans la clé = accueil passé).
- [ ] À vérifier : l'effet `Elda_InvisTotal` cache-t-il aussi le nom au-dessus de la tête ?

### 2e version (2026-11-25 soir, jar reconstruit à 20 h 17)

Fenêtre à cartes commune : `accueil/CardsPage.java` (+ `ClassCards`, `StarterKits`), même `Accueil.ui` pour l'accueil et la
statue des classes (`classes/gui/ClassChoicePage.java`). Générateur : `python3 scripts/accueil/gen_accueil_ui.py`
(`--fond` : blason et fond ; `--art=Nom` : une illustration).

- [ ] **Fabrication rapide désactivée pour tous** (`config/NoPocketCrafting`) : 1re version cassée (refuser la fenêtre
      bloquait TOUT l'inventaire, le client la demande à chaque ouverture) ; corrigée : l'inventaire et le panneau du
      marteau s'ouvrent, seule la fabrication est refusée (« utilisez un établi »). **Jar à reconstruire hors partie.**
- [ ] Bandeau Eldanior (blason, nom, sous-titre), fond avec la côte du continent à l'encre dorée et rose des vents.
- [ ] Bienvenue en 6 cartes : Royaume, Empire Luo, Runes et magie, Failles et donjons, Guildes et noblesse, Commerce et
      banque (4 nouvelles illustrations : Runes, Faille, Guildes, Banque).
- [ ] Classe : passifs avec leur effet, runes avec icône/qualité/recharge/effet, bonus, **kit avec icônes et infobulles**.
- [ ] **Kit de départ** donné une seule fois à « Se connecter » (jamais à la statue) : Guerrier épée + bouclier + armure de
      cuivre ; Mage bâton + grimoire + tenue de lin ; Archer arc court + 100 flèches + dagues + cuir ; Assassin dagues +
      épée rudimentaire + cuir ; Marchand lance + provisions + cuir ; pour tous : pain, bandages, potions, torches, pioche,
      hachette. **[réponse]** contenu à valider.
- [ ] **Statue des classes** : même fenêtre (niveau 20 : classes de base ; évolution : 3 voies tirées, « Relancer (n) »,
      « Choisir » puis « Confirmer »). Les anciens écrans (ClassIntro, ClassEvolutionIntro, ClassSelection) ne sont plus ouverts.
- [ ] **Contour des cartes de classe selon la rareté** (accueil et évolution à la statue) : Commune blanc, Rare
      bleu, Épique violet, Unique rouge, Légendaire or, Divine cyan (`ClassCards.tint`). **Jar à reconstruire hors partie.**

## Liste de contrôle — comptoir du Maître de guilde (2026-11-25)

Source : `python3 scripts/guards/gen_maitre_guilde.py` (BarterShop `Eldanior_Maitre_Guilde`, prix lus dans `prix.json`) ;
Java : `LuoMerchants` (branche MAITRE_GUILDE, `GUILD_*`), `ShopPage.pricing`. Compilé, jar NON reconstruit.

- [ ] Parler au maître de guilde : deux services, **Guilde** et **Commercer**.
- [ ] Vente (réassort chaque jour à 6 h) : Parchemin de Relance 12 diamants (×1), Failles scellées F 2 / E 6 / D 15 diamants
      (×3/2/1), Clé du donjon d'entraînement 15 or (×3), Tome d'Expérience 3 diamants (×3), pilules +1 à 2 diamants (×3
      chacune), pilules +5 à 1 zénith (×1 chacune). Pilules +10 et élixirs : pas vendus (trouvailles).
- [ ] Rachat : tout ce que les marchands rachètent ; **butins de monstres au double** du barème (comparer avec l'alchimiste).
- [ ] Fermé pendant le couvre-feu (comme les autres boutiques) ; le service Guilde reste ouvert.
- [ ] Prix changés dans `prix.json` (le marchand ambulant rachetait une pilule +1 238 cuivres alors qu'elle en coûtait
      120) : pilules 2 000 / 10 000 / 50 000, Tome d'Expérience 3 000 ; nouveaux : failles F/E/D 2 000 / 6 000 / 15 000,
      clé du donjon d'entraînement 1 500. **[réponse]** prix à valider ; les élixirs (2 500) sont maintenant moins chers
      qu'une pilule +5.

## Liste de contrôle — coffres au trésor (2026-11-25, 2e version)

Source : `scripts/coffres/conception.py` → `python3 scripts/coffres/gen_coffres.py` (objets tirés du catalogue entier :
`eldanior/coffres.json`). Tirage : `TreasureChest/ChestLoot.java`. Compilé, jar NON reconstruit.
À relancer après de nouveaux objets (runes, butins, armes) : `gen_economie.py` puis `gen_coffres.py`.

- [ ] **Tous les coffres** dans l'onglet créatif « Donjons & Keys ».
- [ ] **1 objet** ; un 2e selon le coffre (25 à 50 %) + moitié de la Chance ; un 3e seulement avec beaucoup de Chance
      (Chance 30 % : 3 % des ouvertures ; Chance 100 % : 20 %).
- [ ] **Coffre au trésor** : ressources, minerais, plantes, nourriture (82 % Communs).
- [ ] **Donjon commun** : butins de monstres, minerais, pièces, pages de rang Commun, manuels Communs, métiers.
- [ ] **Donjon** : armes, armures, potions, pilules (consommables de stats), pages et manuels Inhabituel à Épique.
- [ ] **Légendaire** : artefacts, pages et manuels Unique à Divin, potions, pilules, consommables très rares (élixirs, tomes,
      essence) ; en petite part armures/armes Légendaires et Divines, minerai Divin, nourritures et métiers rares. ~3 %
      d'objets Divins.
- [ ] **Boss et failles F/E/D/C** : entre les deux (voir conception.py). La Faille du Terrier a enfin son butin.
- [ ] Jamais dans un coffre : objets des familles et de l'Empire Luo, armes à feu, fourreaux et formes temporaires,
      objets de développeur.

## Liste de contrôle — refonte des passifs et admin Compétences (2026-11-25)

Source : `scripts/passifs/conception.py` → `python3 scripts/passifs/gen_passifs.py` (enum, conversions, pages, butin, prix,
traductions). Index des effets : `python3 scripts/passifs/gen_effets_index.py`. Compilé, jar NON reconstruit.

- [ ] **Jar à reconstruire** : quitter le jeu, `./gradlew jar`, relancer (nouveau `SystemPage.ui` : relancer le monde).
- [ ] **Sauvegarde convertie** : un joueur qui avait Frappe de Fureur a « Frappe Instinctive » au rang Rare ; ses anciens
      passifs supprimés (vitesse d'attaque, Œil de Rapace, Pisteur, Jugement de Koda...) ont disparu ; la maîtrise est gardée.
- [ ] **Onglet Compétences** : « PASSIFS ET MÉTIERS (n) · APPRIS x / 50 », rang affiché (« RARE · RANG 3/6 · Frappe de
      Fureur »), bouton OUBLIER (deuxième clic « SÛR ? ») seulement sur les passifs appris, métiers en bas de liste.
- [ ] **Page de rang supérieur** : fait monter le passif (message « passe au rang ») ; page de rang égal ou inférieur
      refusée ; au-delà de 50 passifs appris, refus avec le message de la limite.
- [ ] **Parchemins de Métier** (12, onglet créatif Parchemin) : apprennent l'établi ; une ancienne page de métier marche
      encore. Le Marchand (et ses évolutions) a Artisanat d'office.
- [ ] **Anges et Péchés refaits** : Orgueil/Humilité comptent les pièces d'armure ; Tempérance = main vide ; Patience et
      Charité = membres du groupe à 15 blocs ; Colère = charges de rage ; Paresse ralentit le joueur qui frappe
      (`Eld_Paresse_Lenteur`) ; Luxure vole 10 % de l'or au kill ; Gourmandise soigne 20 % au kill et copie un passif ;
      Bienveillance : +10 % d'XP et 30 % au groupe.
- [ ] **Instinct de Survie** : signale aussi les joueurs invisibles (ancien Sixième Sens).
- [ ] **Admin > Compétences** : vues Passifs / Métiers / Effets ; donner un passif à un rang, la page, maîtriser, retirer ;
      effets : appliquer (durée), retirer, purger, voir les effets actifs. **Joueurs > Gérer > Passifs** : ses passifs,
      critique/esquive/défense/butin/vitesse/menaces, gestes.
- [ ] Les classes ont perdu leurs passifs « morts » (vitesse d'attaque...) : certaines n'ont plus qu'un ou deux passifs.
- [ ] **Onglet Compétences refait** (`scripts/system/gen_competences_ui.py` génère les 20 cartes de `SystemPage.ui`) :
      filtres Tout / Attaque / Magie / Défense / Vie / Endurance / Agilité / Chance / Divin / Métiers, ligne de résumé
      (actifs, appris / 50, maîtrisés, métiers), 6 pastilles de rang, étiquette CLASSE / APPRIS, rang suivant en gris, barre
      de maîtrise en 10 segments (dorée à 100 %), états ACTIF / DÉSACTIVÉ / RECHARGE. Cartes dans l'ordre 0 à 19 (avant :
      la carte 1 s'affichait après la 19). La fenêtre ne s'ouvre pas ou déconnecte → me le dire (erreur dans `*_client.log`).
- [ ] **Page d'un rang déjà donné par la classe** : refusée (« donné par votre classe »), ne prend plus de place sur les 50.
- [ ] **Admin > Compétences > Runes actives** : une carte par type (runes, possédées / équipées par les connectés, lancers) ;
      fiche : runes les plus lancées, jamais lancées, donner une rune ou son manuel, remettre les compteurs à zéro.
      **Joueurs > Gérer > Runes** : possédées, équipées, lancers, favorite. Lancers comptés à partir du nouveau jar
      (`rune_stats.json` dans les données du mod, sauvegarde toutes les 5 min et à l'arrêt). Nouvelle rune :
      `python3 scripts/runes/gen_runes_index.py`.

## Liste de contrôle — banquier, TP continental, aura, passifs (2026-11-24, suite)

- [ ] **Jar à reconstruire** : quitter le jeu, `./gradlew jar`, relancer. (La partie testée à 15 h 51 tournait encore avec
      l'ancien jar, construit à 16 h 17 : c'est pour ça que la Dignité 5 donnait encore la rune.)
- [ ] **Dignité 5** → « Manuel Spécial : Aura » dans le sac, plus la rune. Un joueur qui avait déjà la rune la garde.
- [ ] **Artistes martiaux** : pas de manuel d'Aura, la rune d'Aura renvoyée au sac s'ils l'avaient ; l'aura d'un autre joueur
      ne les ralentit pas et leur zone draconique ne les gêne pas.
- [ ] **Téléporteur Continental** : fenêtre façon Quêtes, une carte illustrée par destination (distance), fiche à gauche
      (prix, bourse, porte d'arrivée), bouton Voyager.
- [ ] **Banquier (refait, 3e version)** : `Npc/Banque.ui` (`scripts/npcs/gen_banque_ui.py`). À gauche « Vos avoirs » (sac,
      banque, total exact, dette) et le message de la banque. À droite 3 onglets :
      **Déposer / Retirer** : deux colonnes « Sac → Banque » / « Banque → Sac », **somme exacte en cuivres** (sa valeur en
      pièces s'affiche à côté), aperçu en direct, bouton « Déposer 1 234 cuivres », raccourcis Tout / 1 or / 1 diamant / 1 zénith ;
      **Change** : une ligne par paire de pièces voisines (petite à gauche, grosse à droite), boutons « 10 argent → 1 or » et
      « 1 or → 10 argent », texte gris à la place du bouton s'il manque des pièces, Tout regrouper en haut ;
      **Prêt** : somme exacte en cuivres aussi, plafond ou dette en grand, aperçu de ce qui sera dû, Emprunter (second clic),
      Rembourser ; règles à côté. La fenêtre ne s'ouvre pas ou déconnecte → me le dire (erreur dans le `*_client.log`).
      À vérifier : l'aperçu change-t-il pendant la frappe ou seulement en quittant le champ ?
- [ ] **Artistes martiaux** : ils peuvent apprendre et équiper les runes d'**assassin** et de **guerrier** (manuels compris) ;
      un guerrier ou un assassin ne peut toujours pas apprendre les techniques de la voie martiale.
- [ ] **Passifs sans particules** : plus aucun effet visuel au déclenchement d'un passif (peaux, frappes, Égides, Jugement
      de Kodha...) ; le Pisteur garde la teinte orange de la cible, sans papillons.

## Liste de contrôle — Mini-Boss et manuels de magie (2026-11-24)

- [ ] **Jar à reconstruire** : quitter le jeu, `./gradlew jar`, relancer.
- [ ] Bloc de poste › catégorie **Monstres** › **Mini-Boss** : apparaît à l'approche (dans un donjon aussi, sans porte), plus
      petit qu'un boss, tête de mort et barre de boss, niveau 60 par défaut ; abattu → message au tueur, retour après 5 min.
- [ ] **Manuels de Feu** (onglet créatif Runes › Feu) : livre rouge et doré, emblème de la rune sur l'icône ; maintenir le clic
      droit 2,5 s → livre ouvert, pages qui tournent, rune dans le sac, manuel consommé. Rune connue / classe inapte → il reste.
- [ ] **Boule de Feu** (refaite) : sphère lente et grosse, explose au contact (ennemi, mur, sol) ou en fin de course, dégâts
      de zone + projection + brûlure, terrain intact ; son manuel de Feu. La classe Mage la reçoit à la connexion.
- [ ] **Manuels des 12 types** (135 manuels, un livre par type : Feu, Glace, Foudre, Air, Terre, Lumière, Ténèbres, Temps,
      Espace, Spatial, Draconique, Combat) : vérifier quelques livres de chaque type dans l'onglet créatif (couleur, emblème)
      et une lecture par type. La quête de métier du Présage donne maintenant le Manuel du Temps : Présage.
- [ ] **Runes seulement par manuel** : à la connexion / au changement de classe, on reçoit les **manuels** de sa classe (plus
      les runes) ; Dignité 5 → **Manuel Spécial : Aura** ; un ancien parchemin utilisé se change en manuel ; le Labo gobelin ne
      fabrique plus de runes. Message de connexion « Manuels de classe reçus : … ».
- [ ] Manuels des 6 runes du jeu de base (Tir chargé, Frappe de vent, Frappe au sol, Imprégnation de poison, Grappin à chaîne,
      Rage) : la rune apprise doit marcher comme avant (effets du jeu de base).
- [ ] **Boule de Feu** : la rune existait dans le jeu de base (30 mana, 2 s) ; ma version la remplace (120 mana, 60 s, explosion
      de zone). Garder ma version ou revenir à celle du jeu ? (réponse)

## Liste de contrôle — carte du continent (2026-11-22, le soir)

Supprimée le 2026-12-13 à la demande de l'utilisateur : le générateur `EldaniorWorldGen`, ses fichiers
(`Server/World/Eldanior`, zones `Eldanior_*`) et les scripts du continent n'existent plus. La sauvegarde
`Saves/Eldanior_Carte` ne s'ouvre plus. Les scripts de conversion Minecraft (`scripts/carte/mc_*.py`, `DownstonGen.java`)
sont gardés.

## Liste de contrôle — session du 2026-11-19 / 20 (territoires, boss, événements)

Cocher en jeu ; ce qui ne va pas → me le dire avec ce qu'on voit. Détail de chaque point juste en dessous (§ 0).

- [ ] **Jar à reconstruire** : quitter le jeu, `./gradlew jar`, relancer (nouveaux fichiers d'interface et de modèles).
- [ ] Borne : poser un **grand territoire**, une **forêt**, une **arène**, une **parcelle** (royaume aussi, crée ses 4 Marquisats).
- [ ] Borne en main : **contour en fil de fer** bloc par bloc des zones proches (couleur par type). Rien ne s'affiche → me le dire.
- [ ] **Logement acheté / loué** → ses **chambres** passent au joueur (affiche des chambres, loyers reçus, taxe à la ville).
- [ ] Registre de ville › **Trésor** : verser, retirer, vendre la ville (prix reçu par le vendeur), quitter la ville.
- [ ] **Boss de donjon** (poste dans une zone Donjon) : rien avant la porte ; clé → boss apparaît **figé 15 s**, alerte au groupe,
      porte refermée seule → combat ; après sa mort la porte s'ouvre sans clé.
- [ ] **Boss de zone** (poste hors donjon) : apparaît à l'approche, comme avant ; nouvelles espèces dans la liste du poste.
- [ ] Panneau admin › **Boss Mondial** : choix du boss (**Roi de la Mort**, **Ursaroth** ou au hasard), niveau au hasard
      500-999, **1 à 3 couronnes** (niveau ×1,2/×1,5/×2) ; annonces, alerte + coordonnées, **marqueur sur la carte ET la
      boussole** ; Roi de la Mort : **flammes** (sous la robe + visage) et **couronne(s) un bloc plus haut** ; Ursaroth : ours
      **noir, flammes rouges**, ×3, ses coups touchent ; annonce du vainqueur.
- [ ] Bloc de poste › catégorie **Monstres** : Monstre étoilé, **Boss de donjon** (refusé hors donjon), **Boss de zone**
      (refusé dans un donjon), **Boss Mondial** (annoncé, apparaît au poste dans 5 min).
- [ ] Bloc de poste › **Statut** : changer le statut d'un PNJ déjà posé (ex. garde Apprenti → Maître) change bien son rang ;
      la fenêtre rouverte affiche le statut choisi.
- [ ] **Carte** : se téléporter depuis la carte → les marqueurs **ne bougent plus**, la carte reste entière (plus de zone vide).
- [ ] **Kokuō-Ryū** (Dragon Céleste Impérial, ×6) : panneau admin › Boss Mondial › l'annoncer ; il **vole** et ondule, s'incline
      dans les virages, se cabre en montée, pique, fait des tonneaux, déploie ses pattes près du sol, cligne des yeux ; morsure
      qui touche ; chute puis impact à la mort ; couronnes au-dessus des cornes.
- [ ] **3 nouveaux Boss Mondiaux** : **Vel'Kazhar** (dragon noir et or, ×1,5), **Gorgoth** (Rex charbon et lave, ×2),
      **Ignarok** (golem de fer ardent, ×3) : apparence, flammes, couronnes sur la tête, coups qui touchent.
- [ ] Panneau admin › **Invasion** (dans un domaine, pas en ville) : **faille** au sol (effet gobelin), marqueur carte, monstres qui
      sortent **un par un**, faille refermée à la fin.
- [ ] **Boussole** sans les marqueurs des zones (Boss Mondial et failles y restent).
- [ ] Répondre aux questions de `docs/plan-frontieres-dynamiques.md` (règle pour la terre disputée, taille des cases, biens à cheval).

## 0. Territoires, boss et événements (2026-11-19, nuit) — compilé, jar NON reconstruit (partie en cours)

**[test] Borne : zones larges** : royaume, **grand territoire**, territoire, ville, **forêt, arène, parcelle** (`Bornes.TYPES`).
Logements, chambres, fermes, mines et donjons restent à la main. Un royaume posé crée encore ses 4 Marquisats.
**[test] Contour bloc par bloc** (`territory/borne/ZoneOutline`) : en tenant une borne, chaque bloc du bord de TOUTES les zones à
40 blocs est entouré d'un cube en fil de fer (forme de debug du moteur, paquet `DisplayDebug`), couleur du type. Piquets de
particules gardés tous les 8 blocs. À vérifier : les cubes s'affichent-ils (sinon : le client ignore les formes de debug hors
mode développeur → repasser aux particules).
**[test] Chambres d'un logement** (`ParcelManager.syncRooms`) : acheter OU louer un logement donne ses chambres (bailleur) ; les
loyers des chambres vont au bailleur, taxe à la ville. Fin de location → chambres au propriétaire ; logement rendu → sans maître.
Logements déjà pris : rattrapés au démarrage.
**[test] Trésor du registre de ville** (borne de ville / Bailli) : nouvelle catégorie **Trésor** : verser, **retirer**, **vendre la
ville** (prix versé au Comte vendeur, même absent — `LandOffice.ownerSale`/`credit`), **quitter la ville** (2 clics).
**[test] Boss de donjon / de zone** (`boards/DungeonBosses`) : poste DANS une zone Donjon → n'apparaît qu'à l'ouverture de la porte
de boss du même donjon (clé), **figé et invulnérable** (composants `Frozen` + `Invulnerable`) jusqu'à la fermeture automatique
de la porte **après 15 s** ; le groupe de l'ouvreur (ou lui seul) est prévenu (chat + titre), puis « le combat commence ».
Boss abattu → la porte s'ouvre sans clé jusqu'à son retour (pour sortir). Donjon vide 3 min → il se rendort. Poste hors donjon
= **boss de zone** (comme avant). **+31 espèces de boss** (`MonsterContracts.bossSpecies`).
**[test] Boss Mondial** (`boards/WorldBosses`, panneau admin › Tableau › Boss Mondial) : délai, niveau, durée ; annonce + rappels
(10/5/1 min, 30/10 s), lieu au hasard dans le royaume **hors des villes (+48 blocs)**, alerte avec coordonnées, **marqueur sur
la carte** (icône couronne `Eldanior_BossMondial.png`), le monstre se matérialise quand un joueur approche (72 blocs).
Premier boss : **Roi de la Mort** (`scripts/monstres/gen_roi_mort.py`) : Wraith du jeu, robe blanche, sangles noires, lueurs et
flammes violettes/noires, ×5, faux à portée ×3, **couronne d'or** (`Couronne_x5`, gen_emblemes_etoiles.py), 2 500 PV de base.
À vérifier : taille, couronne bien au-dessus de la tête, portée des coups, flammes visibles, icône de carte.
**[test] Invasion = faille** (`territory/laws/Invasions`) : une faille (effet et son de la faille gobeline, bloc
`Eldanior_Faille_Invasion`, `scripts/territoire/gen_evenements.py`) s'ouvre à 24-40 blocs d'un défenseur, jamais en ville,
marquée sur la carte ; les monstres en sortent **un par un** (1,5 s) ; refermée à la fin (ou au redémarrage). Lancement
**depuis le panneau admin** (Tableau › Invasion : vagues, niveau, prime) sans commande.
**[test] Boussole** : les marqueurs de zone n'y sont plus (image de boussole transparente `Eldanior_Vide.png`) ; Boss Mondial et
failles y restent (comme la faille gobeline). Marqueurs de forêt sur la carte.
**[test] Série du 2026-11-20 (soir)** — compilé, jar NON reconstruit (partie en cours) :
- **Boss Mondial** (`WorldBosses`) : boss au choix ou au hasard, niveau de base au hasard **500-999**, **1 à 3 couronnes** au
  hasard = même bonus que les étoiles (`eliteFor` : ×1,2/×1,5/×2 → le niveau affiché peut dépasser 999, rang SS/EX),
  couronnes côte à côte (`Couronnes_<N>_<Roi|Ours>`, gen_emblemes_etoiles.py), marqueur de carte agrandi + **alerte de
  boussole** du jeu (`MapMarkerAlert`, 30 s dès qu'il entre dans le champ de la boussole). Récompense en or : aucune pour
  l'instant (l'XP suit le niveau) → **[réponse]** faut-il une prime au vainqueur multipliée par les couronnes ?
- **Roi de la Mort** : le moteur multiplie décalages et tailles des particules par l'échelle (×5) : la flamme du haut de la
  capuche flottait 1,5 bloc devant, dans la couronne. Maintenant traîne de flammes sous la robe + feu dans le visage ;
  couronnes **+1 bloc**.
- **Ursaroth, l'Ours des Braises Noires** (`scripts/monstres/gen_ours_braises.py`) : Ours du Vide du jeu (charge, frappe en
  cône, tentacules), fourrure noire, crinière en braise, yeux/gueule rouges, flammes rouges (crinière, dos, pattes), ×3,
  3 000 PV de base, dégâts ×6, coups de base portée ×2,5. À vérifier : la frappe en cône et la charge (non élargies, gabarit du
  jeu) touchent-elles à cette taille ?
- **Catégorie Monstres** du bloc de poste (`NpcPostPage`) : étoilé, boss de donjon, boss de zone (séparés), Boss Mondial ;
  Hors-la-loi = criminels seulement.
- **Statut des PNJ** : 2 défauts corrigés : 1) le Niveau pré-rempli avec celui du PNJ en place écrasait le nouveau statut
  (un garde Apprenti passé en Maître restait Apprenti) ; 2) le statut n'était gardé que pour les PNJ sans rang → la fenêtre
  rouverte affichait « Au hasard ». Gardé pour tous ; « · Expert » dans le nom seulement pour les PNJ sans autre rang.

**[test] Boss Mondiaux 3 à 5** (`scripts/monstres/gen_boss_mondiaux.py`) : Vel'Kazhar (Dragon_Frost noir et or, flammes
d'or au front et à la queue, morsure sans animation portée 9,5, 4 000 PV), Gorgoth (Rex_Cave charbon, plumes en lave, feux
sur l'échine, 3 500 PV, morsure élargie ×2), Ignarok (Golem_Firesteel fer sombre/lave vive, 7 coups copiés portée ×2,6,
4 500 PV) ; dégâts ×6. Couronnes à leur hauteur (`CROWN_BOSSES` ; celle d'Ursaroth corrigée : échelle 3, pas 4).

**[test] Boss Mondial 6 : Kokuō-Ryū, le Dragon Céleste Impérial** (2026-11-22, v3, `scripts/monstres/gen_ryu_celeste.py` +
`boards/RyuFlight.java`) : Ryū noir et or construit de zéro, **×6 (~60 blocs de long)**, 9 000 PV, **vole** (gabarit volant du jeu),
morsure en plongée (portée 24, jusqu'à 14 blocs vers le bas, 650 dégâts). **Système d'animation** : « meneur et suiveurs » (la
tête initie, chaque segment suit avec un retard croissant, amplitude croissante vers la queue ; ondulation latérale +
verticale = ellipses, roulis propagé = tire-bouchon) ; 17 animations : Hover, Fly, FlyFast, FlyClimb, FlyDive, FlyTurnLeft/Right,
FlyLand, FlyRoll (tonneau), Alerted/Roar, Hurt, HurtFly, DeathFly (chute) + DeathFlyImpact (impact), Idle (enroulé au sol), Bite,
Blink. Le moteur choisit Hover/Fly/FlyFast/HurtFly/DeathFly/DeathFlyImpact ; `RyuFlight` (4×/s) joue virages, montée, piqué,
approche du sol et tonneau en emplacement **Status**, le clignement en **Face**. À vérifier en jeu :
- les manœuvres remplacent bien le vol du moteur en Status (sinon : passer en Action, mais la morsure les coupera) ;
- sens des virages (s'il s'incline à l'envers : `RyuFlight.TURN_SIGN = -1`), seuils (montée/piqué 2,5 bloc/s, virage 22°/s) ;
- clignement (paupières cachées `*-Blink_Lid` qui apparaissent) ; tonneau toutes les 25-45 s en vol rapide ;
- la morsure touche un joueur au sol ; chute + impact à la mort ; couronnes au-dessus des cornes ; perf. (~730 nœuds, ×6).
- v4 (« pas assez ample, on dirait une ligne ») : deux vagues complètes le long du corps, amplitudes ±48° (côté) / ±42° (hauteur),
  roulis dans chaque courbe, harmoniques, 45-72 images-clés ; traînées dorées (queue, moustaches) et rugissement
  `SFX_Eldanior_Ryu_Roar` (ours du Vide, plus grave) : vérifier taille des traînées à ×6 et volume du rugissement.
- v5 (« transitions qui saccadent ») : le moteur joue la blessure (à chaque coup) et la mort dans **Status** ; plus de Hurt
  dans le modèle (le moteur n'y touche plus), sursaut tête/cou/mâchoire en **Face** quand les PV baissent ; `RyuFlight` joue
  EN PERMANENCE le vol dans Status (Hover/Fly/FlyFast/manœuvres), changements synchronisés en fin de cycle de 2,5 s (même
  phase de vague) ; morsure limitée à l'avant. À vérifier : plus d'à-coups sous les coups, enchaînements fluides, délai des
  manœuvres (jusqu'à 2,5 s) acceptable, reprise du vol après le rugissement.

**[à faire] Boss Mondiaux : compétences et phases** (demande du 2026-11-20) : leur donner des compétences propres (attaques
spéciales, invocations, zones) et des **phases** selon la vie restante (ex. 66 % / 33 % : nouvelles attaques, enrage, aura,
renforts). Roi de la Mort et Ursaroth n'ont aujourd'hui que les attaques des monstres du jeu (Wraith, Ours du Vide).

**[réponse] Frontières dynamiques** : idée développée dans `docs/plan-frontieres-dynamiques.md` (cases de 16 blocs, terre
contestée, guerres de territoire puis de royaumes). Questions à la fin du document.

## 0 ter. Décisions du 2026-11-19

**[test] Tableau de guilde en cartes** (2026-11-19, `quest/chapitres/GuildQuests`, `boards/GuildBoard`) : le bloc
`Eldanior_Tableau_Guilde` ouvre la fenêtre des quêtes (Chapitres) ; contour **rose** (teinte « Rose » de
`scripts/quetes/gen_chapitres_ui.py --tints`). **Quêtes de guilde** = les 3 contrats de la semaine (avancement commun à la
guilde, récompense au trésor ; carte « En cours » d'office pour un membre, « Suivre » l'affiche au HUD ; hors guilde :
refusée). **Missions de guilde** = les 6 missions du jour, devenues de vraies quêtes de chasse (HUD, onglet Quêtes), au plus
2 à la fois **hors de la limite des 2 quêtes** (comme avant), rendues au tableau (pièces + XP avec bonus de la guilde,
contribution), bouton Abandonner. Illustrations existantes selon la famille de monstres. Les missions prises avant la mise à
jour sont perdues. Le **classement des guildes** (tri contribution / monstres / joueurs / trésor, fiche) est passé au
**tableau des classements** : onglets Chasseurs, Combattants, Guildes, Familles. Jar non reconstruit.
**[test] Rang SSS renommé EX** (2026-11-19) : monstres au-delà du niveau 1500 ; même couleur violette, blason `QHudRankEX`.
**[test] Le Comte verse l'or de sa bourse au trésor de sa ville** (2026-11-19, `guards/IntendantPage`, action `cityfund`) :
borne de ville › fiche de la ville › champ « Verser au trésor de la ville » + bouton **Verser au trésor** (compte du joueur →
trésor de la ville, ligne au livre de comptes de la maison s'il y en a une). Jar non reconstruit.
**[test] Onglet Observateur = panneau du menu Système** (2026-11-19, `classes/observateur/ObservateurCourTab`) : le bouton
ouvre la Cour **à droite des onglets** (panneau `#TabObservateur` de `System/SystemPage.ui`, injecté par
`scripts/observateur/gen_ui.py` entre les marqueurs `>>> Observateur` / `<<< Observateur`), bouton allumé comme les autres
onglets. Plus de fenêtre à part : `ObservateurCourPage` et `Classes/ObservateurCour.ui` supprimés ; « Ma charge » (Sans
Visage) et `/es observateur menu` ouvrent le menu Système sur ce panneau. Jar non reconstruit. À vérifier : ouverture du
menu (sinon `*_client.log`), largeur des rangées, champ du nom d'emprunt.

## 0 bis. Décisions du 2026-11-18 et tâches qui en découlent

**[test] Intendant refait le 2026-11-18** (nouvelle fenêtre, rangs Chevalier / Chevalier Royal, coffres, Taxe Impériale,
revente de domaines, quêtes de la maison, décrets, Comptoir…) : détail et points à vérifier dans `docs/plan-intendant.md`
§ 5 quater et § 6. Jar non reconstruit (partie en cours) : quitter le jeu, `./gradlew jar`, relancer.
**[test] Intendant, 4e passe du 2026-11-18** (`docs/plan-intendant.md` § 7.8) : pas de biens dans les Domaines, ordres sans
limite à 1 M sur les coffres (Grand Maître choisi), recrutement sur demande / ordres d'élite, rangs automatiques (Doyen = Duc
et Patriarche d'une maison ducale du Marquisat, Noble = Comte / Baron, Chevalier Royal = Chevalier), titres en plus pour le
Marquisat Luo, terres achetées chez l'intendant seulement. Corrigé ensuite (§ 7.9) : villes de clan hors de leur
territoire rangées sous leur clan ; villes de maison sans maître à vendre d'office (le Patriarche peut les retirer).
**[test] Boutique des marchands refaite façon intendant** (2026-11-18, `scripts/npcs/gen_shop_ui.py` → `Npc/Shop.ui`,
`guards/ShopPage.java`) : habillage Chapitres comme l'intendant ; à droite 11 catégories à icône (premier article de la
catégorie), réplique du marchand, 4 tuiles (articles, à votre portée, réassort, taxe / au-dessus du niveau ; en Rachat :
objets rachetés, dans le sac, valeur totale), grille de 20 cartes (nom à la couleur de qualité, prix en pièces, stock, lot,
ingrédients, niveau) ; à gauche nom du marchand, grande icône, fiche, prix / stock, ingrédients, quantité, total, Acheter /
Vendre ; bourse en pièces en bas (+ compte en banque) et Fermer. Vaut pour tous les commerçants, Sensei, forge légendaire,
réserve de l'intendant. **Jar non reconstruit** (partie en cours). À vérifier : ouverture (sinon `*_client.log`), rangées de
pièces alignées dans les cartes, cadre de la carte choisie à la couleur du marchand.
**[test] Lois des domaines** (2026-11-18, `territory/laws/DomainLaws` + `DomainLawSystem`, chez l'intendant : Domaines ›
fiche › Règles du domaine › Lois du domaine) : **couvre-feu** (heures du jeu, amende — choix de l'utilisateur — versée au
trésor du domaine, 60 s pour rentrer chez soi, puis toutes les 5 min ; impayable = gardes ; boutiques fermées ; Chevaliers et
plus de la maison exemptés ; chez soi = sur un bien où l'on a des droits) ; **armes rengainées** (katana au fourreau permis) ;
**frontières** ouvertes / droit d'entrée (prélevé après 10 s, valable 2 jours) / fermées (les gardes attaquent ; gens de la
maison, maisons vassales et suzeraines, habitants et leur groupe exemptés) ; **bannis** (par nom, joueur connecté ; gardes à
vue) ; héraut dans le chat. À vérifier en jeu : heure du couvre-feu, amende prélevée (pièces puis banque), gardes qui
attaquent un banni, droit d'entrée.
**[test] Portail Continental** (`territory/teleport/`, refait le 2026-11-19 après essai : « pas d'effet ») : le petit bloc
téléporteur est **supprimé** (demande de l'utilisateur). Pierre de fondation `Eldanior_Portail_Continental` (admin, posée en
la regardant de face dans un Marquisat) → plateforme 13 x 13 (bordure ornée, anneau d'aqua, damier de calcite, allée et seuil
d'aqua), 4 tours d'angle à brasero, 2 lanternes, porte **7 × 9** (colonnes à empattement, linteau à clef d'aqua, arc,
couronne au saphir, lanternes sur les colonnes) et le Gardien du portail (devant à droite). Payer le Gardien remplit
l'ouverture d'un **voile translucide** (`Eldanior_Voile_Portail`, traversable) et de **l'effet du téléporteur du jeu agrandi**
(`Eldanior_Portail_Continental.particlesystem`, échelle 2,6, centre à 3,5 blocs : `scripts/portail/gen_portail.py`) pendant
30 s ; traverser → devant le portail de destination. Le Marquis ouvre / ferme et fixe le prix chez son intendant.
`/es portail info|retirer` (admin). À vérifier : taille et orientation de l'effet (régler FX_SCALE / FX_Y dans le script),
blocs qui tournent mal (lanternes, braseros), voile visible.
**[test] Invasions** (`territory/laws/Invasions`, `/es invasion lancer|arreter|liste [vagues] [niveau] [prime]`, **admin
seulement**) : sur le domaine où se tient l'admin ; vagues toutes les 75 s (ou dès la précédente battue) autour des joueurs
présents, **jamais dans une ville** (ni à 4 blocs de ses murs) ; victoire = annonce des défenseurs + prime partagée au prorata
des monstres tués ; défaite (temps écoulé) = 10 % du trésor pillé. À vérifier : apparitions au sol, monstres qui marchent sur
les joueurs, fin de l'invasion.
**[test] Doyens d'office** (2026-11-18, `HouseRoles.vassalDukes`) : Marquis → Doyens de la maison Eldanior, Ducs → Doyens de
la maison du Marquisat, Comtes (maîtres d'une ville d'un Duché) → Doyens de la maison du Duché.
**[test] Registre de ville du Comte** (2026-11-19 ; borne + Bailli + `/es ville`) : la **borne de ville** est un bloc à
part (`Eldanior_Borne_Ville`, **apparence du `Bench_Abilities` du jeu** (modèle, lumière, particules) à la demande de
l'utilisateur, `guards/CityBornes`), posée par le Comte dans sa ville
(une par ville), reçue à l'achat d'une ville ou par « Recevoir la borne de ville » dans le registre ; F = registre pour le
Comte (ou un admin), lois de la ville pour les autres. La borne de territoire redevient un bloc d'admin seulement.
**Corrigé le 2026-11-19** : la borne et `/es ville` plantaient (« this.familyId is null » dans le journal) pour une ville
dont ni elle ni son Duché n'ont de maison ; le registre prend une maison vide et n'écrit plus au livre de comptes dans ce cas.
Registre : Domaines, Biens (trésor, règles, lois, biens, « Percevoir » la moitié du trésor si la ville n'a ni maison ni
guilde, Bailli à 2 000 or par semaine, `guards/CityStewards`).
**[test] Achat d'une ville** (2026-11-19, signalé : « je ne peux pas acheter de ville alors que je suis Comte et 100 M ») :
paiement avec les **pièces puis le compte** (avant : le compte seul), refus affiché en rouge dans la fiche ; un admin n'est
plus soumis à la règle du 13/11 « Comte chef de guilde ou Capitaine d'un Ordre ». **[réponse]** garder cette règle pour les
joueurs ?
**[test] Boutique, colonne de gauche refaite comme l'intendant** (2026-11-19) : emblème compact, prix en pièces pleine
largeur, 6 faits (catégorie, qualité, niveau, lot, stock, dans votre sac ; en Rachat : vous en portez, prix unitaire, tout
vendre, barème), bloc « Achat / Vente » : **total en cases de récompense** (une pièce par case, nombre en bas à droite,
comme les récompenses des quêtes), **barre de quantité en dessous**, puis le grand bouton.
**[test] Fenêtre de l'intendant, colonne de gauche refaite** (2026-11-19) : emblème compact, grille de faits (clé / valeur),
section Actions (principale pleine largeur, gestes destructeurs en rouge) ; **profil d'un membre** : rang, niveau, classe,
titre, ordre, présence (lieu), terres, biens, guilde, combats, exploration, prime, mentions au livre de comptes ; faits d'un
domaine (trésor, population, taxe, présents, couvre-feu, frontières, invasion en cours).
**[test] Borne de ville en bloc personnalisé** (2026-11-19, choix de l'utilisateur : stèle à blason) : `scripts/territoire/gen_borne_ville.py`
→ modèle `Blocks/Eldanior/Territoire/Borne_Ville` (socle de basalte, fût de calcite à pilastres d'or, bannière d'azur, blason de
gueules à la tour d'or, plaque du registre, chapiteau, couronne et cristal), icône, hitbox 1 x 2, indice « registre de la
ville ». Remplace l'apparence du `Bench_Abilities`. Assets validés sur serveur isolé. À vérifier : orientation à la pose, lumière.
**[test] Règles du domaine refaites** (2026-11-19, chez l'intendant) : « Règles du domaine » ouvre une grille d'une carte par
règle (combat, blocs, annonce, couvre-feu, armes, amende, frontières, droit d'entrée, bannis, Portail Continental), état en
valeur et liseré coloré ; la fiche de gauche montre la règle choisie, ses champs et ses gestes (choix explicites pour
l'annonce et les frontières au lieu d'un bouton qui tourne en boucle).
**[plus tard] Prospérité, garnison payée, bâtiments du domaine, prison, foire, péages, guerre entre maisons** : proposés le
2026-11-18, pas encore choisis.
**[test] Dieu Martial** : plus d'évolution depuis le Maître Suprême ; `/es setclass <joueur> dieu_martial`.
**[test] Intendant, 3e passe du 2026-11-18** (`docs/plan-intendant.md` § 7) : domaines en descente par niveaux avec population,
catégorie **Titres** chez tous les intendants (quotas personnels et cumulatifs), **Royaume** (Taxe Royale des Marquisats) à la
place de Couronne, hiérarchie à 7 rangs dans les ordres, livre de comptes en cartes, rappels à la connexion. Essai :
`/es intendant fictifs ajouter` (5 joueurs fictifs Luo + un ordre), `retirer` pour les effacer. **Jar non reconstruit**
(partie en cours) : quitter le jeu, `./gradlew jar`, relancer.

À faire (décidé) :
- ~~**Famille Luo : 7 Mouvements au lieu de 12**~~ (remplacé le 2026-12-09 : un seul Mouvement), un par rang martial (Apprenti 1, Disciple 2, Expert 3, Maître 4,
  Grand Maître 5, Saint 6, Maître Suprême 7). Supprimer les manuels `Eldanior_Mouvement_Luo_08` à `_12` (objets, modèles,
  icônes, `FamilyMovements`, filtre du Sensei, catégorie créative).
- **[à faire] Rang martial plafonné à Maître Suprême** pour les joueurs ET les PNJ : plus personne ne devient Dieu Martial
  (promotion, tirage des PNJ, poste, `VoieMartiale`). **Dieu Martial reste une classe** (celle du Patriarche Luo, la classe
  de l'utilisateur, comme Dragon) : **aucun changement de contenu**, seulement retirée des évolutions du niveau 999 et
  **attribuée par commande comme Dragon** ; une quête pour la devenir viendra peut-être plus tard.
- **[à faire] Les 4 clans (Sama, Hanazakura, Kage, Setsuka) sont vassaux du Clan Luo** (proposition A validée).
  ~~Nighthollow et Swiftquiver ne doivent plus exister~~ : vérifié le 2026-12-14, il ne restait que leur nom dans l'histoire
  des clans (retiré).
- **[à faire] Observateur exécuté : les reliques de famille sont exclues de l'effacement** (rendues à la famille).
- **[à faire] PNJ Exclusifs = PNJ non personnalisables** (Dresseur, Commerçant immobilier, Maître de guilde, Sensei,
  Forgeron légendaire…) : refaire la catégorie du poste en conséquence (pas de statut ni de spécialité à régler pour eux).
- ~~Forgeron légendaire : retirer Durgrim et Elarion~~ : fait le 2026-12-09.
- **[à faire] Tomes Impériaux** : les rendre trouvables par les quêtes, les butins et les PNJ.
- **[réponse] Infobulle d'une rune qui reste à l'écran** : les grilles en cause n'existent plus (voir la session du
  2026-12-14) ; à revérifier en jeu.
- **[à faire] Glisser-déposer des runes : intervertir** quand la case visée est occupée (rune posée en case 1 alors qu'il y
  en a déjà une : les deux échangent leur place).
- **[à faire] Plus de Dungeon Boss et de monstres étoilés** (espèces, emplacements).
- **[à faire] Quêtes plus réactives en temps réel** (avancement, HUD, rendu).
- **[à faire] Contrats de prime : vérifier qu'on ne touche pas la prime d'un contrat** qui n'est plus sur le tableau de
  prime et de contrats (soupçon de l'utilisateur).
- **[à faire] Boutiques à retravailler** (économie) ; prix inchangés pour l'instant.

Réponses enregistrées (rien à coder) :
- Ki de l'Épée et Méditation : **aucun changement** (toujours donnés au serment).
- Mousquetaire : classe commune, **tirage aléatoire**, pas de garantie dans les évolutions de l'Archer.
- Dragons étoilés : les étoiles actuelles conviennent.
- Compétences des familiers : conviennent pour l'instant ; évolution du système plus tard.
- Délais des quêtes : **24 h journalières, 48 h secondaires** confirmés ; rester à 5 min tant qu'on teste.
- Prix de l'économie : pas encore modifiés, à revoir plus tard.
- Observateur, propriétés : « ça va / c'est mieux » pour l'instant.

Mis de côté **[plus tard]** : signature et retrait des lames de l'Observateur ; tenues des familles sans tenue ; bugs
d'interaction des gardes ; création des nouvelles quêtes.

## 1. À vérifier en jeu (fait du 2026-11-10 au 15, jamais vu)

### Série du 2026-11-16 (jamais vue en jeu)

- **[test] Classe unique Observateur** (ex-« Arkies Domini », renommée le 2026-11-17 ; `classes/definitions/Observateur`,
  `classes/observateur/*`, `Classes/Observateur.ui`) — « l'Œil et les Oreilles de l'Empereur, l'assassin privé du Roi ».
  Donnée seulement par le **Roi** ou l'**Empereur Luo** (= Patriarche du Clan Luo), **un joueur par trône** (deux au plus) :
  `/es observateur proposer --joueur <nom>` ouvre chez lui une fenêtre (valable 2 min) ; accepter = **simple changement de
  classe** (niveau, XP, caractéristiques, runes, objets gardés). **Toutes les armes** (armes à feu, artefacts de classe ET de
  famille, reliques de Patriarche comprises) et **toutes les runes / parchemins / manuels Luo**. `revoquer` (souverain) et
  `renoncer` (titulaire) rendent la classe d'avant (à la connexion s'il est absent). La place appartient au trône.
  Registre : `<dataDir>/classes/observateur.json`. Qualité **Légendaire**, bonus 500/380/520/420/1000/700 (total 3 520),
  passifs Vue Absolue, Sens du Danger, Précision Absolue, Esquive de l'Ombre, Maîtrise de la Lame d'Ombre ; **voit le marché
  noir** ; **entre sur le territoire Luo sans plaque** ; **nom d'emprunt** `/es observateur nom --nom <nom>` (nameplate seul,
  le chat et la liste des joueurs montrent le vrai nom).
  **Exécution** (2026-11-16) : `/es observateur executer --joueur <nom exact>` par son souverain = personnage effacé
  (`Leveling/utils/CharacterWipe`, sorti de la banque : niveau 1, Novice, tout perdu, inventaire vidé, poche et sac remis à
  zéro, point d'apparition) ; absent : à sa connexion (+3 s). **[à faire]** reliques de famille exclues (réponse du 2026-11-18).
- **[test] Rune Arkies Domini** (`Rune_ArkiesDomini`, Ténèbres, Légendaire, `spells/ArkiesDomini`, HUD `hud/ArkiesDominiHud`
  + `Hud/ArkiesDomini.ui`) — compétence de l'Observateur, à bascule : **1,5 % du mana max de base par seconde** (10 au moins),
  **caractéristiques ×2** (`PlayerLevelData.statMultiplier`, vie et mana courants gardés à l'activation ; filet de sécurité
  dans `PlayerNameplateSystem`), domaine de **100 blocs** : silhouettes des 40 présences les plus proches, doubles rouges des
  12 plus proches cachées par un mur (`WallGhosts`, partagé avec le Sens martial), invisibles révélés ; **écoute** dans le chat
  (arrivées/départs de joueurs, combats, morts, avec distance et côté) ; **un regard** = carte complète dans le HUD.
  **Carte refaite le 2026-11-17** (`scripts/observateur/gen_ui.py`) : liseret de couleur (joueur / PNJ / créature), nom,
  niveau, **modèle 3D dans la carte** (élément `ItemPreviewComponent` des fenêtres d'inventaire du jeu, ItemId = portrait
  caché `Eldanior_Visage_<modèle>`, 398 objets générés par `scripts/observateur/gen_visages.py`), barres de vie et de mana,
  6 caractéristiques, classe (la fausse de Sans Visage + « en vérité : … »), rang/maison, détails, distance, « derrière un
  mur ». La miniature qui flottait dans le monde est supprimée. **Limite** : pas de portrait pour les modèles sous
  `Characters/` (joueurs, gardes du mod, Outlanders, Elfe, Père Noël…) car un objet n'a le droit qu'aux dossiers
  Blocks/Items/Resources/NPC/VFX/Consumable (le mod refusait de charger) : la carte montre « ? ». Les attachements (cheveux,
  armures) ne sont pas dessinés. **À vérifier** : le modèle 3D s'affiche-t-il bien dans un HUD (jamais essayé), sa taille
  (réglage `ItemScale` possible), la rotation, la lisibilité.
  **Refonte du 2026-11-17 (2ᵉ passe)** : la carte prend le style des cartes de quête du HUD (contour coloré selon le genre :
  or joueur, bleu PNJ, rouge créature ; fond `QHudPatch` ; **blason du rang de menace F→EX** calculé sur le niveau comme
  les quêtes ; caractéristiques avec les icônes du menu Système ; lignes vides masquées). **Place** : 320 px de large, à
  droite **sous le panneau de groupe** (Top 334, le groupe s'arrête à ~320 px) : plus de chevauchement. À vérifier : rien
  d'autre du jeu à cet endroit, hauteur totale (≈ 400 px au plus) au-dessus de la barre d'action.
  **Corrigé le 2026-11-17 (3ᵉ passe)** : (1) **stats et dégâts faux** : le ×2 était posé pendant le tick du monde, le recalcul
  (`StatCalculator`) plantait (« Store is currently processing! » à chaque activation) → stats à moitié appliquées, soin à
  l'activation, défense doublée sans vie max doublée ; maintenant différé (`cb.run`). (2) **fond coloré trop grand** : le
  contour s'étirait sur toute la zone réservée ; il suit maintenant le contenu ; créature en rouge orangé (#d9573f) au lieu
  du rose. (3) **gros modèles coupés** : chaque modèle est mesuré (`gen_visages.py`, `scales` dans `visages.json`) et l'aperçu
  est réduit (`ItemScale` = 1,4 bloc / plus grande dimension, entre 0,12 et 1 ; ours 0,52, vache 0,47, dragons 0,13).
  À vérifier : stats correctes avant/pendant/après la rune, dégâts reçus, cadrage des modèles (régler `FIT_BLOCKS`).
- **[test] Rune Sans Visage** (2026-11-17, `Rune_SansVisage`, Ténèbres, Légendaire, `spells/SansVisage`,
  `classes/observateur/SansVisagePage` + `Classes/SansVisage.ui`) — 2ᵉ compétence de l'Observateur : ouvre une fenêtre.
  Onglets **Joueurs** (joueurs du même monde : apparence ET nom copiés), **PNJ** (100), **Animaux** (214), **Monstres** (103),
  recherche, 15 par page, aperçu 3D avant de payer ; **visage au hasard** (`CosmeticsModule.generateRandomSkin`) ; **nom
  d'emprunt** ; **classe apparente** (liste déroulante de toutes les classes, vue dans le groupe et par les autres ; l'Œil
  d'Arkies voit la vraie) ; « Reprendre mon visage ». **300 mana par nouveau visage**, fenêtre gratuite. Sous une forme de
  créature sans nom d'emprunt, aucun nom ne flotte au-dessus de lui. Le masque tombe à la mort, à la déconnexion (apparence
  non sauvegardée ; le nom d'emprunt reste) et à la Sentence Silencieuse. **À vérifier** : animations et caméra dans un corps
  de créature (hitbox d'un gros monstre), retour au vrai skin, fourreaux des Lames de l'Observateur après un changement de
  modèle, liste déroulante de ~400 classes.
- **[test] Rune Sentence Silencieuse** (2026-11-17, `Rune_SentenceSilencieuse`, Ténèbres, Légendaire,
  `spells/SentenceSilencieuse`) — 3ᵉ compétence, **technique ultime d'assassinat** : cible sous le viseur (40 blocs ; avec
  Arkies Domini ouverte, la présence visée par l'Œil, à travers les murs, 100 blocs), figée 1,2 s, l'Observateur devient
  invisible 2,4 s, surgit **dans son dos** (sinon sur ses côtés) et frappe : créature **exécutée sous 40 %** de vie sinon −35 %
  de sa vie max ; joueur exécuté sous 30 % sinon −25 % ; **boss jamais exécutés** (−15 %) ; masqué par Sans Visage : seuil
  +10 points mais le masque tombe. **1 200 mana, 300 s**, pris seulement si une cible est trouvée. **À vérifier** :
  téléportation dans le dos, dégâts réels après armure, exécution des joueurs en zone PvP.
- **[test] Cour de l'Observateur** (2026-11-17 ; **devenue un panneau du menu Système le 2026-11-19**, voir § 0) —
  remplace les commandes : **bouton Observateur dans la barre du menu Système** (Roi, Empereur Luo, admins ; un admin choisit
  le trône), ou `/es observateur menu`. Souverain : son Observateur (en ligne, nom d'emprunt, déguisement, ancienne classe),
  **Révoquer**, **Exécuter** (deux clics) ; sans Observateur : joueurs en ligne, bouton **Proposer**. L'Observateur ouvre sa
  partie depuis Sans Visage (« Ma charge d'Observateur ») : nom d'emprunt, **Rendre mon titre** (deux clics). Pas de bouton
  pour lui dans la barre : avec le Marché noir, 11 onglets dépasseraient les 800 px (un admin qui voit tout peut déborder).
  **Refonte du 2026-11-17** : la Cour, Sans Visage et la proposition reçue (`Classes/Observateur.ui`) reprennent le menu
  Système : cadre doré `@GoldContainer`, titres de section à carré doré, rangées `GoldPanelPatch` à liseret (vert = en ligne),
  cases `CharacterPanelButton`, **vrais boutons du jeu** (Révoquer, Exécuter en rouge, Proposer…), bouton « Menu Système »
  pour revenir au menu. Tout est généré par `scripts/observateur/gen_ui.py`.
- **[test] Sens martial** : les doubles rouges n'ont plus d'étiquette « nom — distance » (« nameplates qui ne servent pas »).
- **[test] Lames de l'Observateur** (2026-11-17, `Artefact_Daggers_Observateur` « Mumei et Kagerō », Légendaire niv. 580,
  `scripts/artefacts/gen_lames_observateur.py`, `classes/observateur/ObservateurLames`) — deux kodachi (lame courbe de
  katana, taille de dague), une dans chaque main : gestes, combo, bond et signature Razorstrike des **dagues vanilla**, dégâts
  ×3,8. **Réservées à l'Observateur** (MasterySystem), **données à la nomination**. Dans le dos : deux fourreaux à
  l'horizontale au creux des reins, croisés en X, poignée de chaque côté = **attachement posé sur le modèle du joueur**
  (racine `Belly`) ; pleins si l'arme est dans l'inventaire, vides si elle est en main. **À vérifier** : le client dessine-t-il
  un attachement ajouté au modèle d'un joueur (jamais essayé : les emblèmes ne sont posés que sur des PNJ) ; skin intact après
  l'échange ; lame et prise en main (gestes de dague) ; hauteur et inclinaison du X dans le dos (réglages `TILT`, `HEIGHT`,
  `DEPTH` du générateur) ; les bras qui traversent les poignées. **[plus tard]** signature propre et retrait à la révocation.

- **[test] Poche dimensionnelle** (`poche/PocheDimensionnelle`, `PocheTab`, `OuvrirPocheInteraction`, `scripts/poche/gen_poche.py`)
  — refaite le 2026-11-16 après retours : **s'achète 10 pièces impériales** chez le **Maroquinier** (nouveau métier de
  commerçant, boutique `Eldanior_Maroquinier` par `scripts/poche/gen_maroquinier.py`), n'est plus offerte. Clic avec l'objet
  en main = elle **s'équipe dans sa case du menu Système** (en bas à droite du personnage 3D, `#PocheSlot`), l'objet est
  consommé (plus d'EquipItem : l'emplacement d'utilitaire du jeu est déjà pris par un sac). Clic sur la case = le panneau
  de l'onglet ouvert est remplacé par la poche **sans quitter le menu** (`#TabPoche` : grille de la poche 4 × 9 + inventaire,
  clic = passe dans l'autre grille, glisser-déposer = case visée). Contenu hors inventaire, jamais perdu à la mort.
  À vérifier : la case et son icône, le panneau, les clics et glisser-déposer (clés du client lues comme pour les runes,
  journal « [Poche] evenement non reconnu » sinon), l'achat à 10 impériales.
  - **Sac à dos du jeu** : 9 cases à l'arrivée ; **`/es setlevel 1` le ramène à 9 cases** (objets des cases retirées rendus
    dans l'inventaire ou lâchés au sol). Améliorations : recettes de `Upgrade_Backpack_1/2/3` retirées (surcharges dans
    `Server/Item/Items/Upgrade/`), **Amélioration I (1 zénith) et II (5 zéniths) seulement chez le Maroquinier** ;
    la dernière, Amélioration III (`_4`, 27→36), reste celle du jeu (marchand de ferraille Klops des donjons, 2 noyaux de
    Gobliterator). À vérifier : les recettes ont bien disparu de l'établi (surcharge d'un objet du jeu).
  - Mort sur ce serveur (`GameplayConfigs/Default`, mode Configured) : 50 % de chaque pile perdue dans l'inventaire (sac à
    dos, bourse comprise), rien dans la poche.
- **[test] Pièce Impériale** `Elda_Imperial_Coins` = 1 000 000 cuivres = 10 astrales (`scripts/coins/gen_imperial_coin.py`,
  qualité Divin) : bourse, `/es retirer`, banque (change 10 astrales ↔ 1 impériale, **7 cartes** dans l'onglet Change :
  `Bank.ui` modifié à la main car `gen_bank_ui.py` ne tourne plus depuis la réécriture de `gen_shop_ui.py`), économie.
- **[test] Plaque Visiteur (laissez-passer Luo)** `Eldanior_Plaque_Luo_Visiteur` (`gen_plaques_luo.py`) : vendue **5 pièces
  d'or** par tout marchand Luo aux étrangers (boutique `Luo_Laissez_Passer`, au lieu du refus) ; la porter = entrer sur le
  territoire Luo sans être attaqué ; durabilité = minutes restantes, **2 jours réels** depuis l'achat (comptés même
  déconnecté), puis elle disparaît avec un message. À vérifier : la barre de durabilité baisse, l'admission par les gardes.
- **[test] Forgeron légendaire unique** (2026-11-16) : un seul PNJ (tenue et forge du forgeron du Dragon) à 3 noms au choix
  (Tetsugen Luo, Durgrim, Elarion) ; forges nain et elfe supprimées.
- **Barres de vie** (2026-11-16, résolu) : elles manquaient sur tous les monstres à cause du **réglage du jeu**
  `DisplayEntityStatBars = False` (Settings.json du client) : Réglages → Général → Interface → afficher les barres de vie des
  entités. Rien dans le mod. Le nom des monstres est de nouveau renvoyé à chaque passage, comme avant.
- **[test] Emblèmes flottants** (2026-11-16, 2e version) : **étoiles ROUGES à 5 branches** (1 à 3) et **petite tête de mort en
  2D** (0,42 bloc), en pixel-art **épaissi** (une boîte par suite de pixels, 2-3 px d'épaisseur, plus d'images croisées), à
  ~2,5 blocs au-dessus du pivot de la tête (`scripts/monstres/gen_emblemes_etoiles.py`). Versions `_x1`/`_x2` selon l'échelle.
- **[test] Bloc de poste cassé** (2026-11-16) : la zone était bien retirée mais **pas le monstre** (le dragon restait) :
  `despawn` cherchait le monde par la zone, déjà supprimée. Corrigé (monde passé à part, référence du monstre utilisée).
  Nouveau : `boards/EmblemOrphanSystem` retire toutes les 5 s un monstre vivant qui porte un emblème sans être un contrat en cours
  ni un boss (le dragon de givre resté dans le monde partira seul). Filet de sécurité si le bloc disparaît, journal.
- **[test] Dungeon Boss** (2026-11-16, `boards/DungeonBosses`) : nouveau hors-la-loi de la fenêtre du poste (Hors-la-loi →
  « Dungeon Boss »). Spécialité = espèce, Niveau = niveau du boss (100 par défaut, jusqu'à 9999), Répliques = nom (« Seigneur
  du donjon » par défaut), le Statut ne change rien. Agrandi ×2 (dragons ×1), tête de mort, barre de boss « difficile » à
  moins de 48 blocs, nom « X · espèce · Boss de donjon · Lv.N ». **Aucun tableau** (ni prime, ni quête). Abattu : annonce,
  revient **5 min** après (essais ; `DungeonBosses.RESPAWN_MS` à passer à 2 h). Garde son point de laisse au poste (reste dans
  sa salle). Fichier `eldanior_data/dungeon_bosses.properties`. À vérifier : apparition, tête de mort, barre, réapparition.
- **[test] Rangs SS et EX** (2026-11-16) : monstre de niveau 1000 à 1500 = **SS**, au-dessus = **EX** (`QuestDifficulty.forMonsterLevel`,
  couleurs orange et violet). Affiché sur la carte du contrat (quêtes Chapitres ; tableau de prime « · Rang SS »), dans le nom et
  la barre de boss ; badges SS/EX ajoutés au HUD de quête (`gen_quest_hud.py`), lettres réduites pour tenir dans les badges.
  Niveau des zones et des boss plafonné à 9999 (au lieu de 1000).
- **[test] Spécialité triée** (fenêtre du poste) : la liste suit le PNJ choisi (classes d'aventurier, sans mage pour chasseurs et
  criminels ; métiers du commerçant ; boutiques du marchand Luo ; noms du forgeron légendaire ; espèces du monstre étoilé et du
  boss ; « Aucune » pour les autres), mise à jour au changement de catégorie ou de PNJ.
- **[test] Case de la poche** (2026-11-16, 3e place) : **colonne du Niveau, à la hauteur de l'Église** (3e rangée de droite) ;
  Famille et Guilde partagent la 2e rangée, côte à côte. **`/es setlevel 1` supprime la poche** (`PocheDimensionnelle.resetPoche`) :
  retirée de sa case, poches en réserve de l'inventaire supprimées, contenu rendu dans l'inventaire (surplus au sol).
- **[test] Dragons étoilés** : les dragons du jeu (`Dragon_Fire`, `Dragon_Frost`) sont des figurants **invulnérables** ; rôles
  combattants créés (`Eldanior_Dragon_Etoile_Feu` / `_Givre`, `scripts/monstres/gen_dragons_etoiles.py`, prédateur au sol,
  morsure de 6 blocs sans animation car le modèle n'en a pas). Validés au chargement par un serveur sans affichage
  (2026-11-16) ; combat jamais vu en jeu. Étoiles actuelles gardées (2026-11-18).
- **[test] Catégorie de PNJ « Exclusifs »** (fenêtre du poste) : Sensei, Maître de guilde, Forgeron légendaire. **Statut
  commun Apprenti / Expert / Maître** (`guards/NpcStatut`) : aventurier ordinaire/exceptionnel/Héros, marchand Luo
  apprenti/négociant/grand marchand, commerçant apprenti/compagnon/maître, rangs martiaux (Apprenti, Expert, Maître
  Martial), Sensei (Grand Maître, Saint, Maître Suprême), chasseur et criminel (niveau d'aventure) ; maître de guilde et
  forgeron légendaire : affiché dans le nom (« · Expert »), sans autre effet. **[à faire]** (2026-11-18) les Exclusifs
  sont les PNJ **non personnalisables** (Dresseur, Immobilier, Maître de guilde…) : catégorie à revoir, voir § 0.
- **[test] Monstres étoilés** (Hors-la-loi → « Monstre étoilé ») : zone de contrat posée au bloc de poste, contrat **chaque
  jour** en plus des 3 tirés au hasard ; Spécialité = espèce, Statut = ★/★★/★★★ (niveau ×1,2/×1,5/×2, récompense ×1/×2/×3),
  Niveau = niveau de zone (50 par défaut), Répliques = nom du lieu ; « Retirer » sur le poste supprime la zone. Noms
  « Grok le Dévoreur (2 étoiles) » (le symbole ★ ne s'affiche pas en jeu : remplacé partout par du texte, « Criminel étoilé » compris).
- **[test] Quête de classe** (`MissionType.CLASSE`, contour cyan, `Chain.forClass` / `forClassGroup`) : invisible pour les
  autres classes, une seule fois par joueur. **Les Épreuves du Dojo du Sensei sont la quête de classe des artistes martiaux**
  (les 8 classes de la voie martiale).
- **[test] Mousquetaire = évolution de l'Archer** (palier 180, tiré parmi ses évolutions ; plus une classe de départ ;
  stats au niveau des évolutions, arc ajouté). Tirage aléatoire, pas de garantie (2026-11-18).
- **Supprimés** : catégorie créative Spells (Boule de Feu, Éclat de Glace, Familier Arcanique : objets, parchemins,
  interactions, projectiles, butins, compétences) ; tenues des forgerons légendaires nain et elfe (objets, modèles,
  `gen_forgerons_legendaires.py`), seule celle de Tetsugen Luo (forgeron du Dragon) reste ; Durgrim et Elarion portent du
  cuir épais : **[à faire]** les retirer aussi (2026-11-18). Boutiques ambulantes régénérées (`gen_marchand_luo.py`).

- **[test] Fenêtre du marchand en deux panneaux, façon établi / enclume** (2026-11-15, `scripts/npcs/gen_shop_ui.py`
  + `ui_kit.py`, `guards/ShopPage.java`) : textures des panneaux du jeu ; **au centre** nom du marchand > rôle et bourse en
  pièces dans l'en-tête, catégories à gauche (comme les catégories de recettes), grille 6 × 4 (prix en pièces, étiquettes
  « + ingrédients » / « lot de N » / « épuisé »), barre de **quantité** (- / + / +10 / Max) et total ; **à droite** fiche de
  l'article, prix et stock, **ingrédients requis** pour la quantité choisie (possédé / requis en vert ou rouge), ligne
  d'aide, bouton « Acheter N » (« Vendre N » dans Rachat). À vérifier : la fenêtre s'ouvre (sinon `*_client.log`), textures
  des panneaux, groupes centrés de la bourse et du total visibles, quantité, panneau d'ingrédients sur un troc (forgeron
  légendaire, Nomade).
- **[test] Éditeur des prix en jeu : `/es prix [recherche]`** (2026-11-15, admin, `economy/PriceBook`,
  `economy/PriceEditorPage`, `Economie/Prix.ui` par `scripts/economie/gen_prix_ui.py`) : mêmes deux panneaux ; familles,
  recherche (nom ou identifiant, sans accents), liste des 5 346 objets avec prix et source ; à droite recette avec le prix de
  chaque ingrédient (cliquer = l'ouvrir), recettes qui l'utilisent, nouveau prix + raccourcis /2 -10 % +10 % x2, retour au
  prix de base. Enregistré dans `run/mods/eldaniorsystem_EldaniorSystem/economie/prix_jeu.json`, tout se recalcule
  aussitôt ; `gen_economie.py` le relit (« (jeu) » dans `docs/economie.md`), `--fusionner` le recopie dans `prix.json`.
  Calcul Java identique au script (vérifié sur les 5 346 objets). À vérifier : ouverture, recherche (champ de saisie),
  champ du nouveau prix au-delà de 2 milliards impossible (entier).
- **[plus tard] Économie centrale** (2026-11-15 ; prix pas encore revus, boutiques à retravailler : 2026-11-18) : `docs/economie.md` liste **les 5 346 objets** (vanilla + Eldanior) avec
  leur prix ; prix des ressources dans `scripts/economie/prix.json` (estimations de départ, à ajuster), prix des objets
  fabriqués calculés par recette × 1,3 ; relancer `python3 scripts/economie/gen_economie.py`. Repères : épée en fer
  17 or, lingot divin 10 astrales. **À faire ensuite** : brancher les générateurs de boutiques (`gen_metiers.py`,
  ambulant, forge légendaire, `ShopPage.buyback`) sur `prix.json` une fois les prix validés.

- **[test] Quêtes remises à zéro** (2026-11-14) : il ne reste que la principale (« Les Secrets du Roi Fou » en carte +
  l'ancienne chaîne Ancien Conseiller → Tavernier → « La Naissance d'un Roi »), les Épreuves du Dojo du Sensei, l'Œuf du
  Dresseur et **5 journalières** (les affiches du tableau du 13/11 : Guerrier Trork, Cendres et Os, Investisseur Avisé,
  Cartographe, Légende de Guerre ; affichées tous les jours, plus aucune pour les PK). Le reste (100 secondaires de PNJ et
  leurs rôles, 111 journalières, quêtes de test) est supprimé. Nouvelles quêtes **ce week-end ensemble**, avec le skill
  `quest-creation` (une illustration par étape). Liste à jour : `.claude/skills/quest-creation/references/catalogue.md`.
  - **Illustrations** à regarder sur les cartes : principale (salle du trône du Roi Fou) et une par étape du Dojo
    (dojo, plaines venteuses, camp de brigands, Trork, Sensei devant la lune).
  - **[test] Quête du Roi, étape 1** (2026-11-14, `QueteRoi.java`) : « Les Rumeurs du Roi Fou » (B, niveau 250) chez un
    civil ; 3 témoins en relais, chacun une exclusive visible seulement si la précédente est commencée : Vieux Garde
    (25 zombies + 3 cerveaux flétris), Servante de la Reine (fruits, sève et bûches d'azur), Ermite des Livres (cobalt,
    thorium) ; chacun donne un indice lisible en main, le dernier renvoie au premier civil. **À poser** : 4 civils (témoins
    à plus de 5 000 blocs les uns des autres), puis ajouter à chacun sa quête avec la carte « + ». Les textes disent près de
    quel lieu vit le suivant. Étapes 2 et suivantes à concevoir (lieux, monstres étoilés…).
- **[test] Livres d'histoire et Tomes Impériaux** (2026-11-14, `scripts/histoires/gen_histoires.py` + `tomes.py`,
  package `histoires`) : 10 Tomes Impériaux du Royaume d'Eldanior (`Eldanior_Tome_01` à `_10`, catégorie Histoires) et la
  Chronique du Roi Fou, **posables et lisibles en main** : clic droit = lire, accroupi + clic droit = poser ; posé, F ou
  clic droit dessus = lire. Nouvelle fenêtre à pages (`Histoires/Livre.ui`, précédente/suivante, texte qui défile).
  Indices de la Quête du Roi réécrits pour coller aux Tomes (Tombeau, Fureur du Dragon, trois reliques, aile de l'Est).
  À vérifier : la fenêtre s'ouvre (sinon `*_client.log`), italique/gras rendus, la pose accroupi, le livre posé s'ouvre,
  le modèle du livre violet. **[à faire]** Tomes à trouver par les quêtes, les butins et les PNJ (2026-11-18).
- **[test] Primes de criminels** (2026-11-14) : un criminel abattu disparaît du tableau de prime (sa prime de base ne tombe
  jamais à zéro, il restait affiché) ; nouvel avis quand il revient.
  - **[test] 5 secondaires + 3 exclusives des PNJ de métier** (2026-11-14, `QuetesMetiers.java`, une image chacune) :
    Éleveur « Les Crocs de la Lisière » (F), Alchimiste « Remèdes du Marais » (E), Forgeron « Braises pour la Forge » (D),
    Marchand Luo « Les Morts du Désert » (C, 15 zombies des sables), Marchand ambulant « Trophées pour un Collectionneur »
    (B) ; exclusives : Maître de guilde « Le Droit d'Entrée » (D, 3 duels gagnés **contre des joueurs** → Épée du
    Gardien), Alchimiste « L'Œil du Vide » (B → Parchemin de Rune : Présage), Forgeron légendaire « L'Acier de l'Ombre »
    (A → Croc du Néant). Secondaires refaisables 24 h (5 min en test, `QuetesMetiers.SECONDAIRES_TEST`). À vérifier :
    « Quêtes » apparaît chez ces PNJ, les butins sont retirés au rendu, le duel entre joueurs fait avancer « Le Droit
    d'Entrée ».
  - Bandes rang ↔ niveau des monstres **validées** (F 0-60, E 60-150, D 150-300, C 300-450, B 450-600, A 600-800, S 800+).
  - **[test] HUD des quêtes** (2026-11-14) : mêmes lignes d'attendus que la fenêtre (3 lignes pour les 3 disciples :
    « Défier <nom> », « Vaincre un disciple », puis « Vaincu : <nom> » en doré) ; rang dans un blason en losange à la
    couleur du rang (halo plus fort pour A et S).
  - **[test] Quêtes d'argent liées à la banque** (2026-11-14) : « Verser X à la banque » avance avec les dépôts de pièces
    chez le banquier et les primes touchées, recule à chaque retrait ; les prêts ne comptent pas.
- **[test] Carte « + » (admin)** (2026-11-14) : propose maintenant **toutes** les quêtes (secondaires et exclusives des
  autres PNJ comprises), sauf celles que ce PNJ a déjà.
- **[test] Histoires et indices** (2026-11-14) : catégorie créative **Eldanior System > Histoires**. **Histoire** = journal
  ouvert posable (comme « Lore_Note_Enkindled_Research_Gateways ») : F dessus ouvre la page de lecture du jeu. **Indice** =
  feuillets (comme « …Journal_Vermin ») **non posables** : clic droit (ou F) en main ouvre la même page. Exemples :
  « Chronique d'Eldanior : le Roi Fou » et « Feuillet déchiré : le sceau brisé ». Ajouter les nôtres :
  `scripts/histoires/gen_histoires.py` (listes HISTOIRES / INDICES). À vérifier : le clic droit ne pose pas l'indice, la
  page s'ouvre en main, la mise en forme (italique, paragraphes) passe.
- **[test] Rappel : parler à un PNJ pour valider une quête ou trouver des indices n'a jamais été vérifié** (ancien
  système `NpcDialogueQuest` / `NpcQuestDetectionSystem` : Ancien Conseiller, Tavernier Alex Silford). À tester avant
  de créer des étapes « va parler à… ».

- **[test] Familiers** (2026-11-13/14, jamais vus en jeu). Code `familiers/`, assets `scripts/familiers/gen_familiers.py`.
  - **18 espèces** : Commun Renard, Chat, Chien, Corbeau ; Inhabituel Loup sombre, Cheval, Faucon ; Rare Ours brun, Ours
    polaire, Léopard des neiges, Loup blanc, Chouette des neiges ; Épique Tigre à dents de sabre, Raptor des cavernes,
    Ptérodactyle ; Légendaire Fenrir, Dragon de givre (Glace), Dragon de feu (Dragonic). Modèles du jeu mis à l'échelle.
    Les oiseaux et dragons **marchent** (pas de vol) ; chat, chien, oiseaux, dragons mordent avec l'attaque du loup (pas
    d'animation de morsure sur leurs modèles). Pas d'âne : aucun modèle dans le jeu.
    Monture : Cheval, Tigre, Raptor, Fenrir et dragons dès l'adolescence ; Loups, Ours, Léopard adultes. **Selles à régler.**
  - **F sur l'animal** (2026-11-14) : choix **Chevaucher** (s'il se monte à son âge) ou **Gestion** (fenêtre). Monte faite par
    le code (comme l'action Mount du jeu) : à vérifier en jeu (descente, déplacements, retour de son rôle).
  - **Assis** : quand il suit et arrive près de vous (≈3 blocs), il s'assoit et ne bouge plus ; au-delà de 5 blocs il vous
    suit. « Rester ici » le garde sur place.
  - **Œuf** : même petit nid de paille pour tous ; seules la coquille (motif de l'espèce) et la rareté changent. Lueur et
    étincelles pour l'épique et le légendaire.
  - **Dresseur de bêtes** : œufs Commun (Renard, 25 or) et Inhabituel (Loup, 10 diamants) (prix ×5 le 2026-11-13) +
    nourriture (tourte, brochette, gibier, bœuf, poisson). Plus de Fenrir en boutique.
  - **Quête « Un Œuf venu d'ailleurs »** (secondaire, chez le Dresseur) : couronne de Trork + 3 sèves spirituelles + 5 cœurs
    d'ours → œuf tiré au hasard : Rare 62 %, Épique 30 %, Légendaire 8 %. Refaisable après 5 min en test, 3 mois en vrai
    (`ChapterQuests.DRESSEUR_TEST`).
  - **Compétences** : aucune avant l'âge adulte. Adulte : bouton **« Faire évoluer »** dans la fenêtre = une compétence tirée
    au hasard parmi celles de l'espèce + celle de son élément (Rare et au-delà). Fenrir : Hurlement glacial ou Croc du
    Ragnarök, + Porte de Niflheim au niveau max. Admin : « Autre compétence » pour retirer au sort.
  - **Fenêtre de gestion** refaite : portrait (œuf de l'espèce), rareté en couleur, élément, barres de vie / XP / croissance,
    âge, puissance, monture, nourriture, compétence et description, prochaine évolution, Nourrir (aliment du sac, 1 fois par
    minute : vie + un peu d'XP), Me suivre / Rester ici, Relâcher.
  - À vérifier aussi (session précédente) : éclosion 5 min, le petit vous suit, croissance (test 5/15 min), Fenrir adulte
    (collier de Gleipnir et pics de glace greffés sur les os, aura de givre), mort = œuf brisé + -20 % XP 7 j (pas pour les admins).
  - Compétences de bête (Morsure sauvage, Bond du chasseur, Rugissement, Coup de patte, Hurlement de meute) : validées pour
    l'instant, évolution du système plus tard (2026-11-18).
  - Autres espèces annoncées : **faites** (faucon, corbeau, cheval, dragons, ours polaire, loup blanc font partie des 18) ;
    seul l'**âne** manque, faute de modèle dans le jeu.

- **[test] Deux quêtes en cours au plus + la principale** (2026-11-13, `QuestManager.MAX_ACTIVE`) : la 3e est refusée avec
  un message ; la quête principale s'ajoute toujours. Les deux quêtes en cours avancent (plus seulement la quête suivie).

- **[test] Tableau des quêtes = fenêtre Chapitres** (2026-11-13) : le bloc `Eldanior_Tableau_Quetes` ouvre la fenêtre en
  cartes. En tête, les **5 affiches du jour** automatiques (quêtes journalières du tirage, celles des PK pour un PK ; changent à
  minuit ; rendu par QuestManager), puis les quêtes ajoutées par un admin (carte « + », propre à chaque tableau). Plus de
  primes ni de contrats ici.
- **[test] Tableau de prime = fenêtre Chapitres** : seulement les catégories **Prime** (rouge) et **Contrat** (orange, les 3
  monstres d'élite du jour). L'ancienne fenêtre n'est plus ouverte : tout se fait sur les cartes (2026-11-14) :
  - carte d'un recherché : bouton **Mettre à prix** (2 clics) et **Montant** (1 000 → 5 000 → 10 000 → 50 000 → 100 000),
    coût = montant + 10 % au trésor de la ville du tableau ;
  - sa propre carte (on a une prime) : **Racheter ma prime** (2 clics, 2× la prime, au trésor) ;
  - prendre un contrat : 5 % de la prime, **jamais rendus** (décision du 2026-11-14) ; prime de la cible +20 % ; un seul
    vainqueur ; sans contrat, pas de prime.
  - Tous les paiements : **pièces portées d'abord, puis le compte en banque** (décision du 2026-11-14).
  - Contrat de monstre : gratuit (suivi à l'écran) ; le premier qui l'abat touche la récompense, contrat ou pas.
- **[test] HUD des quêtes en cours** (`scripts/quetes/gen_quest_hud.py`) : jusqu'à 3 cadres (principale, suivie, l'autre en
  cours), contour à la couleur du type, **rang dans un bandeau vertical à gauche** (fond teinté du type, filet coloré,
  « RANG » + lettre ; 2026-11-14), type, nom, attendus avec cases et avancement ; plus de ligne de récompense. À vérifier : hauteur auto des cadres, place à l'écran (3 cadres).

- **[test] Onglet créatif « Empire Luo »** (2026-11-11) : 5 clans (Luo, Kage, Setsuka, Sama, Hanazakura, retirés de
  « Famille ») + Civils, Comestibles, Arts Martiaux, Runes. À vérifier : l'onglet et ses 9 pages s'affichent avec leurs icônes,
  plus aucune page de ces clans dans « Famille ». Détail : `docs/plan-clan-luo.md`, fin du fichier.

- **[test] Bibliothèque évolutive** (`Eldanior_Bibliotheque`, 2026-11-11) : F ouvre un rangement de 18 cases (fenêtre de coffre) qui
  n'accepte que les ouvrages (parchemins, manuels, livres, rouleaux, grimoires, pages de rune et de compétence, livres de recette) ;
  vide = étagère `Furniture_Village_Shelf_Full`, au moins un ouvrage = `Furniture_Village_Bookcase`. À vérifier : changement de
  modèle en direct, contenu gardé au changement d'état, objets lâchés quand on la casse, refus des autres objets (clic et Maj+clic).
  Recette : 6 bois dur à l'établi de mobilier. Code : `bibliotheque/`, mots acceptés dans `Bibliotheque.OUVRAGES`.

- **[test] Série du 2026-11-13 (après-midi)** :
  - **Duel du disciple** : une victoire n'est comptée que si le combattant meurt vraiment (composant de mort, vie à 0, ou
    disparu alors qu'il était sous 5 % de sa vie). Avant, il disparaissait quand le joueur réapparaissait loin (chunk
    déchargé) et le duel était compté gagné. La mort du joueur arrête le duel (« duel perdu ») avant tout le reste.
  - **Quêtes, admin** : bouton « Retirer cette quête » sur la **première quête d'une série** (second clic pour confirmer) ;
    toute la série part. Quête ajoutée par « + » : rayée ; quête propre au PNJ (Sensei) : notée « -id » dans le poste,
    et remise par la carte « + ».
  - **Disciple désigné** : tiré au hasard, de préférence à plus de 80 blocs du joueur, avec un lieu proche ; redemander
    garde le même.
  - **Répliques du disciple** : génériques (sans le Sensei), selon son rang, son clan ou sa famille, s'il s'entraîne seul
    loin des villes, et s'il attend le joueur pour un duel.
  - **Affiche** : la fenêtre plantait (« UUID.equals … getKey() is null ») pour une zone créée sans propriétaire. Corrigé.
  - **[test] Affiche, retours du 2026-11-17** : (1) après « Enregistrer », l'affiche changeait d'état et **ne répondait plus
    à F** : l'id d'un état commence par « * » (`*Eldanior_Affiche_Propriete_State_Definitions_Vendre`) et n'était plus
    reconnu (F, casse et rafraîchissement ignorés). Corrigé (+ Use déclaré dans chaque état). (2) **Coffres** : comptage
    refait par section de chunk (plus de plafond de volume, cache de 5 s au lieu de 60 s, grand coffre compté une fois,
    « coffer » compté). (3) **Configuration** : une liste « Proposer le bien » (Ne pas le proposer / À vendre / À louer /
    À vendre et à louer) remplace les deux oui/non ; prix et loyer ne s'affichent que s'ils servent. Vente + location
    permises ensemble : affiche **VENDRE / LOUER** (bandeau rouge et bleu) ; tant qu'un locataire occupe le bien, la vente
    attend. À vérifier : F après enregistrement, nombre de coffres posés après la zone, la liste et les lignes qui
    apparaissent / disparaissent.
  - **[test] Gestion des biens, retours du 2026-11-17 (suite)** : la carte de gestion de l'affiche s'ouvre aussi pour le
    **locataire** (« Votre location » : inviter / retirer ses invités ; pas de réglages de vente). Le **propriétaire d'un bien
    loué** n'invite plus personne : il a seulement « Préavis (2 j) » / « Annuler le préavis » ; à l'échéance la location prend
    fin (et le bail ne se prolonge plus pendant le préavis). Admin : « Expulser » immédiat. Les invités du propriétaire sont
    mis de côté pendant la location et reviennent au départ du locataire. **PNJ Immobilier** → Mes biens → « Gérer le bien »
    ouvre la même fenêtre. **Remise en état** (`territory/ZoneSnapshots`) : photo de la zone au début d'une location ou d'un
    achat (parcelles, maisons, chambres ; zones ≤ 160 sections), remise au départ (quitter, préavis, expiration, expulsion,
    abandon) : blocs ajoutés retirés, coffres ajoutés vidés puis retirés, blocs cassés reposés ; les coffres d'origine gardent
    leur contenu (sinon duplication). Biens loués ou achetés avant cette version : pas de photo, rien n'est remis.
    **Corrigé aussi** : à l'expiration d'un bail, le bien perdait son propriétaire (evict au lieu de fin de location).
    À vérifier : remise en état d'une maison louée (blocs, coffre ajouté, porte), préavis, invitation par le locataire.
  - **[test] Portrait du HUD Arkies Domini** : encore trop grand (tête du squelette coupée) → taille cible 1,4 → 0,85 bloc
    (squelette 0,74 → 0,45), `gen_visages.py` relancé.
  - **Noblesse** : le **Roi** devient Patriarche d'Eldanior à son couronnement (commande, menu admin, objet, et à la
    connexion), l'ancien Roi reste Noble de la maison. **Onglet Famille** du menu : seulement pour un **Marquis sans
    maison**, qui y achète un Marquisat (grand territoire). **Ducs et Comtes** : chez un intendant, fenêtre « Terres du
    domaine » (onglet Domaines → « Terres à acquérir » pour les membres ; directement pour un noble étranger) : Duchés
    sans Patriarche et territoires sans maître (Duc), villes sans maître (Comte), choisis dans la liste ; le prix va au
    trésor de la zone qui vendait. Prix d'une maison corrigé (il lisait parfois une ville au lieu du Marquisat → 0).
  - **Retours du même jour** : ville (bureau des terres et affiche) = Comte minimum **et** chef de guilde ou Capitaine d'un
    Ordre de chevalerie ; plus de direction ni de distance pour le disciple désigné, seulement un lieu (« sur le territoire
    X, près de Y », « à Y », « près de Y ») ; attendus sans lieu ni rang (« Défier Kenji Sama », « Vaincre un disciple ») ;
    carte « + » : bouton **Catégorie** (toutes, principale, secondaire, exclusive, journalière), quêtes rangées par catégorie.
    **Contour des cartes** selon le type : principale ou rang S en or, secondaire en bleu, journalière en vert, exclusive
    en violet (verrouillée : cadre sombre, inchangé). Les **éclats** autour de la carte choisie prennent la même couleur.
  - **Quête principale** : une fois par joueur, un seul Roi. Dès qu'un Roi est élu (commande, menu admin, objet, quête) :
    grand titre « UN ROI EST ÉLU » et message à tous les joueurs en ligne ; la quête principale est **fermée pour tout le
    monde** : plus proposée par aucun PNJ ni par la carte « + », retirée des quêtes en cours (en ligne aussitôt, hors ligne
    à la connexion). Elle rouvre si le trône redevient vacant. **Quête exclusive** : une seule fois par joueur.
  - **Commerçant immobilier** (nouveau métier de commerçant) : bureau des terres ouvert à tous : Mes biens (vendre, louer,
    retirer, prolonger, quitter), Marché (acheter, louer), Terres. Ne sort jamais au tirage des commerçants.
- **[test] Série du 2026-11-12 (nuit)** :
  - **Canon de la Percée tout noir** : les faisceaux du moteur sont éclairés par le monde (aucun réglage de lumière, contrairement
    aux traînées) et devenaient noirs dans le tunnel creusé ; le rayon du canon est maintenant dessiné en **particules
    lumineuses** (`Percee_Rayon_T*`, `Percee_Spirale_Point_T*`), et les fumées des impacts et explosions prennent la teinte du
    Ki au lieu du noir. À vérifier : le canon (Maître Suprême et les cinq lances) de jour, de nuit et sous terre.
  - **Bokken et katanas** : la compétence (rafale du kata) demande l'**énergie de signature pleine** et la vide ; le
    fonctionnement du Bokken (maintien = Percée avec posture, compétence = rafale) passe à **tous les katanas sauf le Divin
    (Kinryū-Ō) et le Légendaire** (Tenryūmaru, qui a son propre générateur).
  - **Manuels** : livres de test supprimés ; livre décalé (à gauche, plus haut, plus près du corps : `BOOK_SHIFT` (2,4 ; 6,1 ;
    9,1)). À vérifier : position du livre à la lecture.
  - **Pièces** : plus de « F pour transférer à la banque » ; les pièces ne se déposent et ne se changent que chez le banquier.
  - **Prêts de la banque** (onglet Prêts du banquier, `guards/BankLoans`) : jusqu'à 3 fois ce que l'on possède (compte +
    bourse), un seul prêt, 20 % d'intérêts, 7 jours, remboursement depuis le compte ; emprunt confirmé par un second clic,
    règles et conséquences affichées en rouge ; rappel à la connexion et la veille de l'échéance. Échéance passée : prime de
    la banque = **50 % de la somme empruntée** (chiffre à valider), **Criminel ★** (PK forcé : chasseurs de prime et gardes),
    étoile au tableau des primes et dans le menu ; mort dans cet état = **tout perdu** (niveau 1, Novice, objets, argent,
    famille, guilde, noblesse, titres, quêtes, runes) puis point d'apparition ; solder la dette lève la prime et l'étoile.
    À vérifier : emprunt / remboursement, passage en Criminel ★ (pour tester sans attendre 7 jours : baisser l'échéance dans
    `eldanior_data/bank_loans.properties`, serveur arrêté), mort d'un débiteur.
  - **Affiche de propriété** : la pancarte est **supprimée**, l'affiche reste ; elle change selon le bien : **À VENDRE**
    (rouge), **À LOUER** (bleu), **OCCUPÉ** (brun), neutre sinon (suivi toutes les 15 s et après chaque action). La fiche du
    bien affiche le **nombre de coffres** de la zone (refait le 2026-11-17, voir plus haut).
  - **Intendant** : nouvel onglet **Biens** (tous les biens des domaines de la maison : état, maître, locataire, prix, loyer,
    coffres, affiches ; mettre en vente / en location au montant de la fiche, retirer du marché ; biens d'un joueur en
    lecture), nombre de biens par domaine ; **prendre la tête d'une maison libre** : remplacé le 2026-11-13 (voir la série
    du 2026-11-13 : Roi d'office, Marquis par l'onglet Famille, Duc et Comte par les Terres de l'intendant). À vérifier : 6 onglets lisibles
    dans la largeur, maison libre (il faut un intendant posé sur ses terres).
- **[test] Série du 2026-11-12 (soir)** :
  - **Bokken refait** : touche de compétence = **rafale** du combo (moitié de l'endurance) ; maintenir l'attaque = posture
    d'estoc (`TsukiCharge`) puis **Percée** au relâché après 0,5 s (avant : combo ; au fourreau : posture iai puis dégainé +
    Percée). Garde + clic donne aussi la Percée. **La Fente du Ciel est retirée du Bokken** (décision du 2026-11-12) ; elle
    reste la signature des autres katanas, qui ne changent pas.
  - **Percée refaite (2e et 3e séries)** : animations composées (`percee_anims.py`) — posture du Bokken, vraie fente, double
    estoc (Disciple), ruée rasante (Expert), 7 estocs + éventail final (Grand Maître), garde gatotsu et canon (Maître
    Suprême), cinq estocs dans le vide (Dieu Martial). Tout à la **couleur du Ki du palier** (`gen_percee.py`).
    **3e série (décisions de l'utilisateur)** : Lance de l'Âme **supprimée** ; le **canon de Ki passe au Maître Suprême**
    (240 dégâts, recharge 14 s, nacré) ; le **Dieu Martial** fait cinq estocs éclair, chacun fait naître une **lance de Ki
    derrière lui au-dessus des épaules** (comme Gilgamesh sans portail), puis elles **partent une à une** vers la cible
    (120 chacune, explosion au bout, recharge 20 s). Effets enrichis dès l'Expert (images rémanentes et coupe qui éclate
    après la ruée, aiguille avec fil lumineux et impact au mur, éventail de 6 aiguilles, fleurs qui éclosent sur les
    ennemis, braises le long du canon). **Coût endurance + mana** proportionnel au palier (endurance 8 → 50 %, mana 3 →
    45 % du maximum ; refusée s'il en manque) — chiffres à valider. À vérifier : posture coupée au relâché, faisceaux
    effilés, lances qui suivent bien le joueur et visent la cible, couleurs presque blanches (Apprenti, Maître Suprême).
    **4e série** : chaque lance du Dieu Martial tire le **canon complet du Maître Suprême** (tunnel, débris, spirales,
    paralysie, explosion ; classe `Percee.Shot` commune) ; départs plus lents (1,15 s après le début, puis toutes les
    0,42 s, chaque lance se charge 0,3 s avant ; bras tendu jusqu'à 3,1 s) ; **tous les effets du coup partent de la
    pointe de la lame bras tendu** (positions mesurées sur les animations, `Percee.TIP_*`), plus de la main. À vérifier :
    5 tunnels de canon d'affilée (charge du serveur, blocs remis après 60 s), pointe bien placée en jeu (sinon me dire
    « trop loin / trop près »).
  - **Combo** : le jeu d'animations de la lame au clair avait perdu 4 mouvements du kata (Kaiten, Tourbillon, Salto, Tornade :
    coups 7, 9, 10, 11) à la dernière régénération de Tenryūmaru ; remis, et `tenryumaru_anims.py` les ajoute désormais
    lui-même. À vérifier : combo complet sans coup « vide ». Si d'autres bugs restent, les décrire (quel coup, quel palier).
  - **Barre d'XP** en bas à gauche (dessin de la barre de vie, niveau à la place de l'icône, XP / requis au-dessus) :
    `hud/XpHud.java`, `Hud/XpHud.ui`. À vérifier : position (pas sous le chat), mise à jour en gagnant de l'XP.
  - **Menu système** : onglets Inventaire, Quêtes, Duel, Classements, Territoires, Propriétés retirés (bouton et panneau).
    Les classes `*Tab` restent (logique réutilisée par l'intendant et la pancarte).
  - **Pancarte / affiche de propriété** (`Eldanior_Pancarte_Propriete` = panneau du village, `Eldanior_Affiche_Propriete` =
    parchemin collé au mur) : posée **hors de la zone**, liée à un bien à moins de 48 blocs (liste, le plus proche d'abord ;
    admins : tout bien ; joueurs : leurs biens). F : carte du bien (statut, surface, prix, loyer, propriétaire, bail, accès ;
    Acheter / Louer, ou Prolonger / Quitter pour le locataire) + carte de gestion pour le propriétaire et les admins (prix,
    loyer, vente / location, protection, inviter / retirer, expulser, délier). Casser une pancarte liée : propriétaire ou admin.
    À vérifier : affichage des deux cartes côte à côte (921 px de haut comme le recrutement), orientation de l'affiche sur le
    mur, champs numériques. Code : `territory/pancarte/`, `scripts/territoire/gen_pancarte.py`.
  - **Menu système refait façon inventaire** : profil à gauche dans le cadre vanilla (aperçu 3D du personnage
    `CharacterPreviewComponent`, XP, mana, 6 caractéristiques avec icônes du panneau personnage, boutons « + » et « +5 »
    visibles seulement s'il reste des points), colonne de catégories (boutons carrés à icône d'objet, infobulle, bouton
    allumé = onglet actif ; Famille = bannière de la famille), contenu à droite avec le titre de l'onglet. L'onglet Profil
    garde rang, statut, classe, église, titre, foi, PvP et monstres tués. **Risque** : si le client refuse
    `CharacterPreviewComponent` dans une page de mod, il se déconnecte au chargement (« failed customUI », voir le
    `*_client.log`) : retirer ce seul élément de `System/SystemPage.ui`. S'il s'affiche vide, me le dire.
  - **Menu système, 2e passe** : cadre doré sur les trois fenêtres (cadre du jeu repeint par `scripts/system/gen_cadre_or.py`,
    gabarit `@GoldContainer` dans `SystemPage.ui`), panneaux internes à liseré or ; **Statistiques** au-dessus des
    caractéristiques comme dans Tab : vie, endurance, mana (actuel / max), défense (points retirés par coup), puis dégâts
    +Force, critique %, esquive % ; barre de mana retirée. À vérifier : rendu du cadre (bandeau de titre, coins), lisibilité.
  - **Menu système, 3e passe** : à côté du personnage (sans cadre), l'identité : rang d'aventurier (F à S), classe,
    niveau (+ rang martial), noblesse, famille et rang dans la famille, Église (Laïque, rang religieux, ou Criminel avec la
    prime), guilde et rôle, titre. Foi et Dignité rejoignent les caractéristiques (sans bouton). **Onglet Profil retiré**
    (Compétences s'ouvre par défaut) : les stats PvP et les monstres tués ne sont plus affichés nulle part (à replacer ?).
  - **Menu système, 4e passe** : plus de cadre autour des statistiques et caractéristiques ; identité en lignes à tuile
    d'icône (comme les boutons du sac à dos de Tab) : noblesse (décret du rang), Église (bénédiction / bougie / crâne si
    PK), famille et guilde **seulement si on en a**, plus de titre. **Cadre rouge** des trois fenêtres pour un criminel
    (PK). Colonne de navigation avec son propre bandeau de titre (« Menu ») au lieu du haut tronqué. À vérifier : bandeau
    étroit de la colonne (102 px), icônes des décrets et bénédictions.
  - **Menu système, 5e passe** : navigation = boutons seuls (plus de cadre ni de fond) ; personnage 3D au centre entre deux
    colonnes de cases façon emplacements d'inventaire : à gauche Rang (lettre, « Aventurier » ou rang martial), Noblesse,
    Église / Criminel ; à droite Niveau (nombre, classe dessous), Famille et Guilde (masquées sans). Textes longs rétrécis
    (`ShrinkTextToFit`). À vérifier : lisibilité des valeurs dans 104 px de large.
  - **Menu système, 6e passe** : vie / endurance / mana rafraîchies toutes les 0,5 s tant que le menu est ouvert ;
    Famille seulement pour **choisir** sa famille (Duc, Marquis, Roi sans famille) ; Guilde seulement si membre ;
    Échanges seulement à ≤ 10 blocs d'un autre joueur ; **Compétences** (1er onglet) = Runes actives (3 places des touches
    de compétence (2 lignes : principale + 2 soutiens) et sac de 50 runes défilant, grilles du jeu remplies par le serveur (une grille reliée par `InventorySectionId` reste vide dans une page de mod, `IsAbilitiesSection` refusé) ; clic = équiper / ranger, glisser-déposer entre les grilles ; une rune ne quitte sa case qu'une fois posée ; données brutes des clics notées « [Runes] evenement » dans le journal du serveur pour ajuster les clés) et Passives ; `/es runes` supprimée ;
    nouvel onglet **Quêtes** (liste en lecture seule : suivie, en cours, à rendre) ; infobulle sur le personnage 3D
    (joueurs tués, morts, KDR, séries, monstres tués, duels). Commandes : `docs/commandes.md` (joueurs / admins) ;
    `/es parcel` et `/es retirer` réservées aux admins. À vérifier : infobulle sur le personnage (multi-ligne), équiper
    une rune met bien à jour les touches, pas de déconnexion en changeant de page pendant le rafraîchissement.
  - **Runes, 2e passe** (2026-11-12) : glisser-déposer confirmé en jeu. Nouveau design (panneaux dorés « Runes équipées »
    avec légende Principale / Soutiens et compteur, « Sac de runes » avec compteur et défilement propre, barre d'aide,
    onglets soulignés). **Clic simple = envoi rapide** sac ↔ compétences : le client n'envoie pas l'état de Maj, donc
    Maj+clic et clic font la même chose. Glisser dans le sac = réordonner ; entre deux cases de compétence = déplacer.
    **Wiki** : page 1 = commandes joueur, seule page visible d'un joueur ; les autres pages sont réservées aux admins.
    À vérifier : clic = envoi rapide dans les deux sens, réordonner le sac, rendu du nouvel écran, Wiki en joueur non admin.
  - **Commandes joueur, 3e passe** (2026-11-12) : `/es system` refusée aux non-admins : `canGeneratePermission()` n'existe
    plus dans le serveur (ignorée), toutes les commandes exigeaient une permission. `/es` et les commandes joueur appellent
    maintenant `requireNoPermission()` (system, party, duel, trade, sell, guild, guilddisband, kingdom, /incliner) ; les
    autres restent admin. Supprimées : `/es ancre`, `title`, `titlelist`, `nstatus`, `ordre` (l'intendant gère les ordres),
    `classinfo`. Runes : sac à 5 rangées, description dans un panneau du menu au survol (l'infobulle du jeu, coupée, restait
    affichée après la fermeture) ; icônes des onglets refaites (rune, carte, écu, épée et bouclier, couronne, bourse, dagues,
    coffre, grimoire). À vérifier : `/es system` avec un compte non admin, nouvelles icônes.
    Retour du même jour : panneau de description retiré, l'infobulle du jeu revient au survol (préférée) ; icône Groupe
    dessinée (`scripts/system/gen_icone_groupe.py`, l'objet choisi n'existait pas), Titres = couronne Trork, Échanges = coffre
    du temple de lumière ; puis icônes remises à 46 px, Groupe réduite à 38 px (elle dépassait du bouton), Guilde =
    bannière, Famille = bannière de famille. **[à faire]** infobulle qui reste après fermeture : précisé le 2026-11-18 =
    souris au-dessus d'une rune + Échap (voir § 0).
  - **Touche Tab** : l'inventaire est dessiné par le client, le serveur ne peut pas le modifier. Sonde posée
    (`gui/InventoryOpenProbe`) : ouvrir l'inventaire en jeu puis chercher « [Sonde Tab] » dans le journal du serveur ; si une
    ligne apparaît, on pourra au moins réagir à l'ouverture (ex. ouvrir notre fenêtre à la place). Retirer la sonde ensuite.

- **[test] Retours du 2026-11-12** :
  - **Les 12 Mouvements de la famille Luo** (`titles/nobility/family/FamilyMovements.java`) : manuels
    `Eldanior_Mouvement_Luo_01` à `_12`, nouveau modèle stylisé de la famille (laque noire semée d'or, étiquette cramoisie
    au numéro japonais d'or, grand mon d'or, tranches dorées, dos cramoisi cousu d'or, coins de métal doré), pour toutes
    les compétences de famille Luo. Le 1er (Exécution Céleste) est remis **une fois** en rejoignant la famille (aussi aux
    membres actuels à leur prochaine connexion) ; les autres chez le Sensei. Rangs : Apprenti 1, Disciple 2, Expert 3,
    Maître 4, Grand Maître 5, Saint 6-7, Maître Suprême 8-10, Dieu Martial 11-12 ; hors de la voie = Apprenti.
    Les Mouvements 2 à 12 n'ont pas de technique : lus, ils disent « technique à venir » et restent dans le sac.
    **[à faire] 2026-11-18 : passer à 7 Mouvements** (un par rang, jusqu'au Maître Suprême), voir § 0.
  - **Sensei** : ne montre que les manuels que ton rang martial permet d'apprendre, ni ceux déjà connus ou déjà dans le sac
    (vaut aussi pour un admin, pour vérifier le filtre).
  - ~~Percée refaite (1re série)~~ : remplacée par les séries du soir (voir plus haut).
- **[test] Retours du 2026-11-11 (soir)** :
  - **Manuel** : demi-tour du livre sur lui-même, les pages tournent de gauche à droite ;
  - **Percée** (garde levée + clic gauche) sur tous les katanas sauf Kinryū-Ō : 8 paliers (refaits le 2026-11-12, voir plus haut) ;
  - **système du Bokken sur tous les katanas** : rafale au maintien, Fente du Ciel en signature (kits propres mis de côté) ;
  - ~~Exécution Céleste~~ : pas le geste attendu (2026-11-12), voir § 2 ;
  - **territoires des clans** : ne disparaissent plus au redémarrage ; **recréer les deux zones effacées** (Kage, Hanazakura)
    depuis leurs bornes (F sur la borne) ; l'intendant Luo montre aussi les domaines des clans ;
  - **Sensei en duel** : katana visible, stats des monstres selon son niveau (niv. 750 : +375 dégâts par coup, vie +5 250 :
    à rééquilibrer si c'est trop), plus d'épées de Ki ni de lame qui restent après le duel.
- **[test] Retours du 2026-11-11** :
  - endurance des katanas Luo : **5 %** par coup (au lieu de 2 %), toujours 50 % pour le coup maintenu ;
  - rafale du Bokken : lames de Ki **seulement Ki de l'Épée déployé** (Saint et au-delà) ;
  - manuel reculé encore (Z +8 → +13) ;
  - Kimono du Pèlerin : cape de paille retirée (c'était le « cuir » vu dans le kimono), col blanc ;
  - **taxe du commerce** : 10 % de chaque achat chez un PNJ marchand vont au trésor de la ville / du territoire où l'on achète
    (indiqué dans le message d'achat ; la réserve de l'intendant n'est pas taxée) ;
  - **intendant** : nouvel onglet **Domaines** (trésor, suzerain, zones vassales, lever l'impôt, rapatrier la moitié du trésor aux
    coffres, une fois par semaine) ; chiffres du haut propres à chaque onglet ; membres triés par rang ; réserve triée, articles
    trop chers en gris.

- **[test] Sensei (2e série)** : rang Grand Maître, Saint ou Maître Suprême (niveau 400 à 998, affiché « Sensei, Saint Martial ») ;
  en duel il manie le **Bokken** ; si on le frappe, il **riposte au katana de fer**, pour de vrai (fin si l'agresseur meurt, fuit à
  45 blocs, ou si le Sensei tombe sous 15 %). Son combattant utilise les techniques de son rang : aura de Ki, pas léger, projection
  d'épée, lames de Ki (Saint), rafale du combo (Saint), Incarnation de l'Âme (Maître Suprême), et celles de son clan.
- **[test] Rafale du Bokken** (maintien) : une lame de Ki à **chaque mouvement** à partir du Saint Martial, Ki de l'Épée déployé
  (2026-11-11), la dernière plus grande. Les PNJ martiaux Saints lancent aussi des lames de Ki à distance.
- **[test] Registre de la maison (intendant), refait le 2026-11-11** : la maison affichée est celle du domaine (un admin hors
  famille voyait une fenêtre vide, il agit maintenant au nom du Patriarche) ; l'intendant parle (réplique par onglet, salue par
  le rang) ; icônes d'objets dans les lignes et la fiche ; Listes = tous les inscrits, présents ou absents (registre persistant
  `family_registry.properties`, exclusion d'un absent appliquée à sa connexion) ; Ordres (lever, prêter serment, approuver,
  refuser, dissoudre) ; Gestion (livre de comptes, verser, puiser, accueillir, dissoudre) ; Achats (achat consigné au livre).
- **[test] Endurance des katanas Luo** : 5 % de l'endurance maximale par coup (kata et combo du Bokken), 50 % pour le coup
  maintenu (dégainé foudroyant, rafale du Bokken, Flash Céleste), qui échoue s'il en reste moins. Les PNJ ne paient rien.
- **[test] Fente du Ciel** (8 versions, signature des katanas Luo hors famille ; retirée du Bokken le 2026-11-12) : Apprenti taille verticale chargée ; Disciple onde au sol ; Expert
  ruée ; Maître lame de Ki verticale ; Grand Maître salto plongeant + impact ; Saint trois lames + colonne dorée ; Maître
  Suprême lame géante, sol fendu, l'âme repasse la taille ; Dieu Martial une lame tombe du ciel sur le point visé.
- **[test] Garde Royale refaite** : soie au tatewaku d'or et chrysanthèmes, épaulières et kote lamellaires lacés de cramoisi,
  tassettes (kusazuri) sur les pans, hachigane impérial et voile de nuque, hakama à filets d'or.
- **[test] Tenue pugiliste du clan Sama** (`Armor_Kimono_Sama_*`, nouvelle) : dōgi cramoisi sans manches (bras nus), sarashi,
  soleil du clan au dos, ceinture noire et corde tressée, poings bandés à plaques de fer, pantalon serré, pieds bandés. La Garde
  d'Honneur redevient une tenue du Clan Luo (catégorie et réserve de l'intendant Luo).
- **[test] Armes à feu v2** (2026-11-15, retours de l'utilisateur) : **Mousquet** (Brown Bess détaillée, baïonnette retirée du
  modèle). Force : dégâts 70 → 2 000 à 3 000 points et vitesse de la balle (140 → 600 blocs/s avec l'Endurance) ; Agilité :
  rechargement 50 s → 1 s à 3 000 ; Endurance : portée sûre 40 → 800 blocs, précision au-delà 50 → 95 %, lunette ×2,5 / 3,5 / 5 /
  7 / 9,5 / 12 (paliers 0, 300, 750, 1 350, 2 100, 3 000) et entités envoyées de loin pendant la visée (réglage global du moteur
  `LODCull.ENTITY_LOD_RATIO`, rendu dès que personne ne vise). Nouvelle lunette dessinée (laiton, graduations). Clic droit bref :
  la baïonnette est fixée 0,65 s (objet échangé contre la variante `_Baionnette`) + estoc dédié (animation `Baionnette`, jeu
  `Mousquet`), 30 dégâts × Force. Signature **Concentration** : balle à précision et dégâts ×2 (munitions, pas de rechargement).
  Énergie : 20 max, +7 par balle au but, +3 par estoc. Une balle qui tue : « Tir mortel à N blocs ! ». À vérifier : échange
  d'objet pendant l'estoc (le geste ne doit pas être coupé), **animations de rechargement** (`mousquet_anims.py`, IK : port
  d'armes en diagonale, bourrage le long du canon, amorce du bassinet ; version lente 2,5 s, rapide 1,25 s, éclair 0,7 s choisie
  selon le rechargement ; chargeur pour le SARS et culasse du canon), jouées par Java 0,25 à 0,8 s après le tir, animation d'estoc 3e personne et FPS, lunette et grossissements
  (×12 et ×20 acceptés ?), entités visibles au loin, balles à 800 blocs (chunks chargés), message de distance.
- **[test] Mousquets légendaires** (remplacent Tonnerre, Dragon, Étoiles) : **Black Bess** (noir, runes violettes, lunette ;
  portée/lunette ×1,5, +15 %), **Green Colt** (carabine verte et or ; rechargement ÷2, +10 %), **Blue Tiger** (bleu tigré, frein
  de bouche ; ×1,5, traverse 2 ennemis). Plus de capacité sur l'arme : **Rune de Transformation d'Arme** (Combat, Légendaire,
  200 mana, recharge 600 s, Mousquetaire ; refusée sans mousquet légendaire en main, sans coût) → 5 min sous une autre forme :
  SARS (5 Balles de sniper divines, 2 000 blocs), Colts de cavalerie (Colt SAA, chargeurs 5 + 5 Balles Divines, 40 blocs),
  canon de char (Obus Divin, 5 s, 100 blocs, ×5), puis retour au mousquet (registre serveur + correspondance fixe, contrôle à
  chaque seconde et à chaque tir ; une arme transformée sans fin valide redevient toujours son mousquet). À vérifier : retour
  au mousquet après 5 min et après reconnexion, prise en main du SARS et du canon.
- **[test] Classe Mousquetaire** (2026-11-15) : classe commune de départ, sans évolution, seule à manier les armes à feu
  (mousquets, transformations, fusils et pistolets vanilla : MasterySystem, admins compris) ; 6e carte de la fenêtre de choix
  (cartes de 290 au lieu de 330 : vérifier qu'elles tiennent à l'écran) ; rune de classe : Transformation d'Arme.
- **[test] Armes à feu, retours du 2026-11-15 (soir)** : plus d'effet sur le personnage (aura de signature, éclats) ; Colts de
  nouveau utilisables (ils tombaient sous la maîtrise « pistolet » des classes) ; animations de rechargement et d'estoc limitées
  au haut du corps (la marche continue) et pas pendant la visée ; portée sûre 10 → 500 blocs, jamais plus de 500 (SARS gardé à
  2 000) ; munitions refaites (corne à poudre, bourse de balles, cartouche de sniper, obus) ; messages de munitions restantes
  au rechargement.
- **[test] Chevaliers** : sur un territoire d'un clan de l'Empire (Sama, Hanazakura, Kage, Setsuka), le chevalier doit prendre
  la tenue du clan en gardant le nom du clan (Sama → tenue pugiliste Sama, Hanazakura → Sakura, Kage → Ombre, Setsuka → Setsuka, Luo → Garde).
  Conséquence : les autres PNJ posés sur les terres d'un clan portent eux aussi la tenue de l'Empire.
- **[test] Lames de Ki** : seulement à partir du Saint Martial, une par coup du kata (inclinée comme le coup) et une plus grande
  au coup maintenu (Tenryūmaru, Bokken, dégainé foudroyant à charge pleine des katanas Luo, attaque tenue > 0,8 s ailleurs).
  Plus aucune lame pour le Maître et le Grand Maître.
- **Sens martial** : validé en jeu le 2026-11-11 (« beaucoup mieux, laissons comme ça »).
- **[test] Projection d'épée** : une épée ne disparaît qu'après ses 3 coups ; cible morte → retour en orbite.
- **[test] Sensei** (nouveau PNJ, voir § 3).
- **[test] Fenêtre des quêtes du Sensei, façon Chapitres** (2026-11-12, voir § 3) : à ouvrir avec F > Quêtes. À regarder :
  mise en page (fond, séparateur, 3 cartes, détail à gauche), illustrations provisoires des actes, défilement de l'histoire,
  infobulle des récompenses, et le déroulé complet des 3 actes.
- **[test] Carte** : plus de gel à la création d'une zone ; marqueurs des territoires de l'Empire Luo.
- **[test] Pas léger** : traînées du dash vanilla, ruée guidée (Maître Martial et au-delà).
- **[test] Kata** : 12 temps avec deux tours complets (lance, hache de bataille) : à voir avec un katana en main.
- **[test] Manuel** : animation jouée une fois ; livre décalé (`BOOK_SHIFT`, voir la série du 2026-11-12 nuit) ; les
  manuels de test X, Y, Z sont supprimés.
- **[test] Méditation** du Saint et du Dieu Martial, **Vol sur épée** avancé.
- **[test] Bornes de territoire** : fenêtre, cylindre, marques des bords.
- **[test] Plus anciens** : routes de PNJ, tableaux (quêtes, classements, duels), portes à clé, présentoir, armes divines,
  armures divines de classe, Aigles du Désert, Kimono du Dieu-Dragon d'Or, Tenryūmaru au fourreau, Cercle d'Ancrage.
- **[test] Mannequin d'entraînement du Dojo** (2026-11-14) : objet `Eldanior_Mannequin_Dojo` (onglet Arts Martiaux, établi
  de meubles : 2 troncs, 6 fibres, 4 pierres). À regarder : le mannequin apparaît sur le socle et fait face à celui qui le pose ;
  il plie à chaque coup (animation Hurt) ; il ne meurt jamais, même sous une rune divine ; sa plaque affiche « Coup X · 10 s :
  Y (Z/s) » puis revient au nom ; la jauge de signature se remplit en ~20 coups ; les runes le touchent ; il reste en place
  (sorts qui repoussent) ; casser le socle le fait disparaître ; les aventuriers et familiers ne s'acharnent pas dessus ; un
  disciple posté à moins de 12 blocs vient y faire ses kata puis rentre (un seul disciple par mannequin).

## 2. J'attends une réponse


- **[réponse] Incarnation de l'Âme et Domaine Divin du Clan Luo** (paliers tranchés le 2026-11-29 : Domaine au Maître
  Suprême, Incarnation au Dieu Martial ; reste à valider leur forme) : proposition à valider (`plan-clan-luo.md`, fin du fichier :
  « Âme du Dragon d'Or », « Éclipse du Soleil Noir »). Les autres clans ensuite. Attention (2026-11-18) : le Domaine Divin
  était prévu au Dieu Martial, rang supprimé ; à replacer (Maître Suprême ?) ou abandonner.
- **[réponse] Proposition B du plan Clan Luo** (9 compétences évolutives de la voie martiale) : pas encore tranchée.
- **[réponse] Contenus du Dieu Martial** maintenant que le rang est plafonné à Maître Suprême (voir § 0).
- **[plus tard] Bugs d'interaction des gardes, chevaliers, patrouilleurs** (signalés à 16h10) : un exemple précis.
- **[plus tard] Tenues des familles sans tenue** (pas la priorité, 2026-11-18) : chevalier et Sensei de Eldanior, Zippel,
  Valmontis, Ironveil, Warbane, Frostguard, Goldcrest, Silkroad, Spellweave (aujourd'hui : armure par défaut, soie pour le
  Sensei).

- **[test] Faille F v4 — Cimetière des Oubliés** (2026-11-23, `docs/plan-failles-donjons.md` § 12, jar déployé ; **relancer le monde**) :
  - [ ] Salle du boss : le Roi Squelette apparaît (générateur de boss), crâne + barre ; victoire seulement à sa mort.
  - [ ] Au-delà du mur : forêt et relief (plus de vide).
  - [ ] **Générateur de monstres** (créatif › Donjons & Keys, § 13) : invisible, marque au sol quand on le tient ; à la pose
        ou F dessus, fenêtre famille / monstre / nombre ; dans la faille, monstres à 24 blocs, retour 1 h après le groupe.
  - [ ] **Boss de faille (corrigé le 2026-11-23, soir, compilé, jar NON déployé : partie en cours)** : le boss n'apparaissait
        plus (ancien bloc de boss vide, et le poste « Boss de donjon » refusé faute de zone Donjon). Maintenant chaque faille
        ouverte fait apparaître SON boss à 24 blocs : celui choisi sur un **poste de PNJ posé dans le modèle en édition**
        (Boss de donjon ou de zone : espèce, nom, niveau, emplacement → `boss.json` du modèle), sinon celui du plan (Roi
        Squelette en 2, -39, -163). À refaire : ton poste du Cimetière (1, 81, -164) est resté vide, rechoisir le boss.
  - [ ] Créatif : plus de « Générateur de faille : … » ni de portails/étincelles ; failles scellées, sortie, coffre de donjon
        dans Donjons & Keys.
  - [ ] Clé ED dans la Nécropole, porte de boss ED, coffres au trésor près du boss.
- **[test] Faille D — La Nécropole Calcinée, v2 « la Caldeira »** (2026-11-24, `docs/plan-failles-donjons.md` § 15 ; compilé,
  modèle construit et vérifié sur serveur isolé, **jar NON reconstruit**) :
  - [ ] Partie fermée, `./gradlew jar`, relancer : le journal doit dire « modele Eldanior_Faille_Necropole remplace par la
        version du mod » (la v1 installée demandait une météo supprimée : on ne pouvait plus entrer dans la faille).
  - [ ] Ciel lie-de-vin, gros soleil rouge, lumière orangée, brume brune : est-ce assez sombre / trop rouge ?
  - [ ] Particules : flocons de cendre qui tombent, braises qui montent ; sons : grondement de lave + vent.
  - [ ] Falaise tout autour, rivière et lac de lave, orgues basaltiques, arches, fumerolles, cristaux rouges, bois en feu.
  - [ ] Esplanade vide au centre (rayon 36) : y construire le donjon (panneau admin › Failles › Éditer), puis déplacer le boss
        avec le poste « Boss de donjon » et poser les coffres au trésor.
- **[réponse] Faille E sans monstres ?** Le modèle du Terrier installé chez toi (`Mods/EldaniorFailles/.../Eldanior_Faille_Terrier`)
  n'a pas de `generateurs.json` (il date d'avant le générateur unique) : ses failles n'ont que le boss. À corriger en l'éditant
  (poser des générateurs) ou en me laissant y écrire ceux du plan.
- **[réponse] Quêtes de failles** (`docs/plan-failles-donjons.md` § 9) : idée à valider.

## 3. Sensei : ce qui est fait, ce qui reste

Fait (`guards/Sensei.java`, `spells/SenseiDuel.java`, `scripts/guards/gen_sensei.py`) :
- type de PNJ **Sensei** (bloc de poste ou `/es garde poser sensei`), un par famille (famille du réglage, sinon du territoire) ;
- tenue noble : kimono de Doyen du clan (Empire Luo), kimono de la Cour (Luo), Capitaine (Runkandel), soie (autres) ;
- **Commercer** : manuels des techniques de la famille, réservés aux membres (Luo : voie martiale ; Sama, Hanazakura, Setsuka :
  techniques du clan) ; les manuels de clan ne sont plus donnés automatiquement (`FamilyKeySystem.AUTO_TECHNIQUES = false`) ;
- **Duel** d'entraînement sans mort (premier sous 15 % de vie, abandon à 30 blocs, 3 min maximum).

Reste :
- **[test] Quêtes du Sensei : les Épreuves du Dojo** (2026-11-13, 3e série) : Q1 vaincre 3 disciples (rang Disciple) ;
  Q2 abattre 8 bêtes rapides (lièvres, cerfs, antilopes, renards) ; Q3 abattre 5 criminels ; Q4 vaincre un disciple Grand
  Maître + rapporter 10 défenses de Trork (monstre niveau 400 = promotion du Maître) ; Q5 vaincre le Sensei en duel (bouton
  « Défier le Sensei »). « Trouver un adversaire » : le Sensei nomme un disciple et un lieu (« à Hanamura », « près de X »),
  plus de coordonnées ; seul ce disciple accepte le duel. Quêtes verrouillées : rouge + cadenas, rien d'affiché (nom « ??? »,
  le Sensei dit seulement d'attendre). Textes dits par le Sensei. Halo doré au survol des cartes.
  À vérifier : que les mises à mort de criminels et d'animaux comptent (DeathXPSystem → QuestManager.onMobKill).
- **[test] Disciples** : on leur parle (F) → Duel **seulement si le Sensei les a désignés** ; duel au **katana de fer, à
  mort** (le disciple tué disparaît, son poste le fait revenir) ; rôle civil (comme le Sensei : coups annulés, riposte au katana de fer) ;
  rang tiré de Apprenti à Grand Maître ; kimono selon le rang (Recrue, Ronin, Garde, Noble, Seigneur), Bokken en main.
  Ils ne se battent plus aux côtés des gardes.
- **[test] Quêtes activables par un admin** sur tout PNJ qui parle (bloc de poste → « Quêtes : Activées ») ; carte « + »
  (admins seulement) : aperçu d'une quête de la bibliothèque, « Ajouter cette quête » / « Autre quête ». La bibliothèque de
  test (Loups de la Lisière, Bois pour l'Hiver, Menace Gobeline) a été supprimée à la remise à zéro du 2026-11-14 ;
  « L'Épopée d'un Roi » est devenue la quête principale. Principale et exclusive : une seule fois ; secondaire et
  journalière : refaisables après 5 min (test). Épreuves du Dojo = quêtes exclusives.
- **[test] Corrigés le 2026-11-13** : disciple invisible (apparition qui plantait sur le fourreau) ; habitants qui fuyaient
  et ne se parlaient plus (rôle régénéré, j'avais remis par erreur une vieille version) ; pas de numéro pour une quête sans suite.
- **Délais définitifs validés** (2026-11-18) : 24 h journalières, 48 h secondaires ; on reste à 5 min
  (`REPEAT_TEST_MINUTES`) tant qu'on teste.
- **[test] Boutique du Sensei** : seulement l'équipement du dojo (kimono de Ronin, Bokken, Parchemin) ; plus aucun manuel.
  Les Mouvements de famille et techniques de clan n'ont donc plus de source tant que leurs quêtes n'existent pas.
- **Ki et Méditation au serment** : toujours donnés à l'entrée dans la voie, **aucun changement** (2026-11-18).
- **[plus tard] Quêtes après le Saint Martial** : « quêtes plus précises », à définir.
- **[à faire] Illustrations des actes** : dessins provisoires générés (aube, nuit, duel) ; vraies images à prévoir.
- **[à faire] Récompense du duel** (XP, titre, accès à une technique ?) et limite (une victoire par jour ?).
- **[à faire] Techniques des clans sans technique** : Kage (assassinat, ombre), Runkandel (Lame d'Aura Céleste), autres familles.
- **[à faire] Prix des manuels** à équilibrer (barème provisoire : 60 × niveau^1,35 cuivres) : désormais dans le barème
  central (`/es prix`, famille Runes & compétences / Livres), à reprendre quand les boutiques y seront branchées.

## 4. Intendant : ce qui reste

**Chantier du 2026-11-18** : tout est repris et détaillé dans `docs/plan-intendant.md` (lots, ordre, questions).

- **[à faire] Domaines** : régler depuis l'intendant ce que l'onglet Territoires permettait (PvP, protection, annonce, mise
  en vente) ; suivi de la taxe du commerce perçue par domaine.
- **[à faire] Changer le rang d'un membre absent** (aujourd'hui : seulement en sa présence ; l'exclusion d'un absent marche).
- **[à faire] Paiement par la trésorerie** de la famille (aujourd'hui : pièces de l'acheteur).
- **[à faire] Contenu de la réserve** à valider (bannière, présentoir, tenues des membres) ; parchemins de rune plus tard.
- **[à faire] Tenues de chef** (Doyen, Patriarche) : remises par le rang, pas vendues ; à confirmer.
- ~~Agréer / révoquer les marchands du Comptoir~~ : chez l'intendant Luo (catégorie Empire), `/es family` retirée le 2026-11-29.
- **[à faire] Décrets royaux** : ne sont plus accessibles depuis la suppression de l'onglet Territoires ; à remettre chez
  l'intendant de la maison royale (Eldanior).

## 5. Voie martiale et Empire Luo

- **[à faire] Spécialités de chaque katana** (plus tard, décision du 2026-11-11) : les anciens kits (Ressac, Éclipse, Neige
  Silencieuse, Vol de l'hirondelle, Iaigiri) sont gardés dans le code mais plus branchés.
- **[à faire] Ce que chaque palier débloque sur les katanas** (mis de côté).
- **[à faire] Les quatre clans** (proposition A du plan, **validée le 2026-11-18** : vassaux du Clan Luo) : rang « Clan »,
  rune de famille de chaque clan.
- **[test] PNJ et rang martial** (proposition C, codé le 2026-11-10, **validée le 2026-11-18**) : rang dans le nom, aura de Ki,
  ruée, lames, épées d'aura. **[à faire]** plafond Maître Suprême (plus de Dieu Martial, joueurs comme PNJ).
- **[à faire] Déplacement propre du PNJ assassin (Ombre).**
- **[à faire] Sens martial en vue à la 3e personne** (l'illusion n'est juste qu'à la 1re personne).
- **Épées de particules `Ki_Epee_Holo_T*`** : réutilisées dans l'Exécution Céleste (2026-11-11).

## 6. Territoires et carte

- **[à faire] Bordures des zones sur la carte** : seuls les marqueurs sont affichés (le dessin sur les images de la carte est
  désactivé : il faisait planter le client).
- Tenues des PNJ par famille hors Empire Luo : voir § 2 (j'attends ta réponse).

## 7. Autres chantiers ouverts

- **[plus tard] Débordement des failles, évolution** (décidé le 2026-11-22 : version simple d'abord = explosion du portail +
  un groupe de monstres du thème) : vagues successives qui grossissent, débordement qui marche vers la ville la plus proche,
  lien avec les invasions des domaines (`Invasions`, amendes, défenseurs), récompense pour qui le repousse, boss de faille
  qui sort pour les rangs A/S. Voir `docs/plan-failles-donjons.md` § 7.4.
- **[à faire] Mousquet de base** : toujours ni recette ni vendeur.
- **[à faire] Rune de famille Runkandel** : Lame d'Aura Céleste (`Rune_AuraBlade` existe avec l'icône vanilla empruntée
  `Rune_WindStrike` : il lui faut son propre emblème ; je n'y ai pas touché).
- **[à faire] Runes des classes mages** : feuille de route du 2026-10-26 (`references/mage-roadmap.md` du skill).
- ~~Commande `/es family`~~ : retirée le 2026-11-29 (tout est dans l'intendant et l'onglet Famille).
- **[à faire] Forgerons légendaires** : à voir en jeu, contenu à ajuster.
- ~~Quêtes des PNJ : système désactivé~~ : remplacé par les quêtes façon Chapitres (bloc de poste « Quêtes : Activées »,
  carte « + ») ; il reste à vérifier en jeu qu'un PNJ valide une étape « va parler à… » (§ 1).
