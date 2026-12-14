# Commandes `/es`

Mis à jour le 2026-12-03. Règle : seules les commandes de la première liste sont pour les joueurs ; toutes les autres sont
des commandes d'admin. Permissions : `/es` est ouverte à tous (`requireNoPermission()` dans `ESCommand`) ; chaque
commande joueur appelle aussi `requireNoPermission()` dans son constructeur ; les autres gardent la permission générée par
le serveur (admins seulement), parfois doublée d'un contrôle `EldaniorLogger.ADMIN_PERMISSION`. Attention :
`canGeneratePermission()` n'existe plus dans le serveur, la redéfinir ne fait rien (c'est ce qui bloquait `/es system`).

## Joueurs

| Commande | Rôle |
|---|---|
| `/es kingdom` | Vue d'ensemble du royaume (roi et nobles). |
| `/es sell` | Mettre en vente l'objet en main au marché. |
| `/es familier info` | État de son familier (élément, âge, niveau, XP, œuf) et du malus de deuil. `relacher --confirmer confirmer` : rompre le lien. |
| `/es ville` | Comte : registre de sa ville (celle où il se tient, sinon la première) : trésor, règles, lois, biens, Bailli. Même fenêtre que la borne de la ville et le Bailli. |
| `/incliner` | S'incliner (salut du Clan Luo). |
| `/es observateur proposer --joueur <nom>` · `revoquer` · `renoncer` · `liste` · `nom [--nom <nom d'emprunt>]` · `executer --joueur <nom>` | Observateur (classe unique) : le Roi ou l'Empereur Luo (Patriarche Luo) nomme son assassin privé (une place par trône) ; admins : `--trone roi|empereur`. `nom` : nom d'emprunt au-dessus de la tête. `executer` : le souverain efface le personnage de son Observateur (niveau 1, tout perdu, point d'apparition). |

Ce qui ne passe plus par une commande :
- **2026-12-03** : `/es system` est **supprimée** (le menu s'ouvre par la touche d'inventaire, `gui/InventoryKey`) ;
  `/es party`, `/es duel`, `/es trade`, `/es guild`, `/es guilddisband` et `/es inventaire` sont **réservées aux admins**.
  Les joueurs passent par la touche F sur un joueur (menu d'interaction : échanger, ami, duel, groupe, guilde, famille),
  la cloche du menu (Accepter / Refuser) et les onglets Groupe / Guilde (exclure, promouvoir, quitter, dissoudre). Les
  messages, l'accueil, le Wiki et les hologrammes ne citent plus ces commandes ;
- **supprimées le 2026-11-12** : `/es ancre`, `/es title`, `/es titlelist`, `/es nstatus`, `/es ordre`, `/es classinfo` ;
- **runes** : `/es runes` est supprimée, les runes s'équipent dans le menu système, onglet Compétences (Runes actives) ;
- **biens** : achat et location aux pancartes et affiches de propriété (`/es parcel` réservée aux admins) ;
- **argent** : dépôt, retrait et change chez le banquier (`/es retirer` réservée aux admins) ;
- **famille** : gestion chez l'intendant, ordres de chevalier compris ; **guilde** : fondation chez un Maître de guilde (`/es guildcreate` reste admin).

## Admins

| Domaine | Commandes |
|---|---|
| Progression | `addxp`, `setlevel`, `setclass`, `titleadmin`, `combat log` (journal de combat dans le chat : chaque coup donné ou reçu, esquive et sa raison, Force, critique, défense ; avant armure) |
| Noblesse et Église | `rank`, `rankpromote`, `church`, `churchpromote`, `familyset` (`family` retirée le 2026-11-29 : tout passe par l'onglet Famille et l'intendant), `intendant fictifs ajouter\|retirer` (5 joueurs fictifs du Clan Luo et un ordre de démonstration, pour essayer l'intendant) |
| Territoires | `parcel`, `pcreate`, `pdelete`, `pinvite`, `pkick`, `psetperm`, `psell`, `psetprice`, `psetrent`, `passign`, `passignguild`, `psetrank`, `psetregen`, `royaume`, `evictall`, `taxaudit`, `invasion lancer\|arreter\|liste [vagues] [niveau] [prime]` (sur le domaine où l'on se tient, jamais de monstre en ville), `portail info\|retirer` (Portail Continental du Marquisat où l'on se tient) |
| Accueil | `accueil` (aperçu de l'intro des runes puis de la fenêtre de classe, rien n'est appliqué), `accueil --point` (point d'arrivée des nouveaux joueurs : se tenir là, **en visant la statue des classes**), `accueil --oublier` (retour au point d'apparition du monde) ; Guide : `garde poser tutoriel` |
| Hub | `hub info`, `hub spawn` (ici, en regardant la statue : spawn du Hub = arrivée de l'accueil), `hub barriere on\|off` (mur du royaume autour du Hub), `hub renvoyer <joueur>`, `hub liberer <joueur>`, `hub lieu mine\|foret\|arene[:rayon]` (lieu du tutoriel centré sur soi, rayon 12 par défaut), `hub lieu oublier:<lieu>` ; Gardien du portail (fin du tutoriel) : `garde poser commercant --type passeur`, dans le Hub ; la zone se pose à la borne de territoire, type « Hub » ; le portail = UN bloc « Portail du Hub » (Eldanior › Autres), sortie = point d'apparition du monde |
| PNJ et monde | `garde`, `contrat`, `hologram`, `deletetreasure`, `treasureconfig`, `getrelic` ; Artisan (atelier + boutique) : `garde poser artisan --type scierie|fonderie|forge|cuisine|tannerie|sellerie|tissage|couture|charpente|maconnerie|ferronnerie|ebenisterie|alchimie|jardin|pecherie|arcanes [--statut apprenti|compagnon|maitre]` (ou bloc de poste, catégorie « Métiers ») ; `garde poser commercant --type forgeron…` pose désormais l'artisan correspondant |
| Économie | `eclats donner|retirer <joueur> <nombre> [--raison mot]`, `eclats voir <joueur>` (Éclats de la Boutique ; marche depuis la console, à lancer par la boutique en ligne après un paiement), `prix [recherche]` (éditeur des prix de tous les objets), `retirer`, `transactions`, `guildcreate` (les joueurs passent par le Maître de guilde) |
| Serveur | `admin` (interface d'administration), `backup`, `debug`, `inventaire` (la touche d'inventaire ouvre l'inventaire du jeu au lieu du menu ; ignoré pour un non-admin) |
| Anciennes commandes joueur (admins depuis le 2026-12-03) | `party`, `duel`, `trade`, `guild`, `guilddisband` |
| Essais de l'interface | `fakedata [--joueur Pseudo]` (2026-12-02) : remplit tout le profil de fausses données (niveau 420, classe, stats, compétences E/R/T, passifs, talents, métiers, titres, rangs, duels, 14 amis + 2 demandes, groupe, guilde « Lames Eternelles », 2 quêtes, 4 notifications) ; le vrai profil est sauvegardé dans `eldanior/fakedata/<uuid>.bson` et revient à la 2e commande. `fictif creer\|inviter\|retirer` : joueurs fictifs visibles en jeu |
| Familiers (tests) | `familier eclore`, `familier age <jeune\|adolescent\|adulte>`, `familier niveau <n>`, `familier element <nom>`, `familier malus` (retire le sien) |
