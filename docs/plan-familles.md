# Contenu des maisons nobles (2026-12-15)

Demande : « commence à créer le contenu des familles ». Règles données par l'utilisateur :
- **toutes les maisons ont le même type de contenu**, **sauf le Clan Luo, auquel on ne touche pas** (ni ses 4 clans) ;
- **une compétence par famille** (une rune) ;
- **pas de Sensei** (le Sensei est réservé à Luo) ;
- **pas de tenue de Doyen ni de Seigneur** ;
- une liste à valider avant de coder.

## Maisons concernées (10)

| Maison | Rang | Suzerain | Déjà fait |
|---|---|---|---|
| Eldanior | Roi | — | armure du Roi (= Patriarche), héraldique |
| Runkandel | Marquis | — | armures Recrue, Capitaine, Patriarche ; Ryūkiri ; héraldique |
| Valmontis | Marquis | — | héraldique |
| Zippel | Marquis | — | héraldique |
| Ironveil, Warbane | Duc | Runkandel | héraldique |
| Goldcrest, Silkroad | Duc | Valmontis | héraldique |
| Frostguard, Spellweave | Duc | Zippel | héraldique |

« Héraldique » = blason, clé et porte du trésor, bannière, présentoir, page du menu créatif, histoire, devise.

## Contenu type d'une maison

| # | Élément | Qualité (niveau) | Remarque |
|---|---|---|---|
| 1 | **Rune de famille** | à fixer par maison | la seule compétence de la maison |
| 2 | Tenue **Recrue** | Rare (60) | membres sans titre |
| 3 | Tenue **Chevalier** | Épique (250) — proposé | |
| 4 | Tenue **Chevalier royal** | Unique (400) — proposé | |
| 5 | Tenue **Mage** | Épique (250) — proposé | |
| 6 | Tenue **Noble** | Épique (250) | |
| 7 | Tenue **Patriarche** | Légendaire (550) | remise automatiquement à la promotion, jamais vendue |

Une tenue = 4 pièces (tête, torse, mains, jambes).

## Liste de travail pour une maison

1. **Valider avec l'utilisateur** : thème et couleurs de la maison, la rune (nom, effet, rareté), l'allure des 6 tenues.
2. **Rune** : fiche, sort Java, animation, particules, sons, emblème unique (aperçu 128 et 64 px), icône du HUD, manuel de
   la rune, remise à l'entrée dans la famille, carte « RUNE DE FAMILLE » de l'onglet Famille.
3. **Tenues** : générateur `scripts/armures/gen_<maison>.py`, page de la maison dans le menu créatif, rendus face / dos /
   profil montrés avant de continuer, Patriarche branché sur `PatriarchOutfit`.
4. **Branchements** : réserve de l'intendant (toutes les tenues sauf Patriarche), prix, jamais dans les coffres ni en butin.
5. **Contrôle** : compilation sans warning, `rune_tool.py check`, assets validés sur serveur isolé, `docs/a-faire.md` à jour.

## Total à produire

| | Runes | Tenues |
|---|---|---|
| Eldanior | 1 | 5 (Patriarche = armure du Roi, déjà faite) |
| Runkandel | 1 | 3 ou 4 (Recrue et Patriarche faites ; Capitaine à reclasser) |
| 8 autres maisons | 8 | 48 |
| **Total** | **10** | **56 à 57** |

## Réponses (2026-12-15)

- Qualités confirmées : Chevalier, Mage, Noble Épique (250) ; Chevalier royal Unique (400).
- Runkandel : l'ancienne tenue « Capitaine » est devenue **Chevalier royal** (`Armor_Runkandel_ChevalierRoyal_*`).
- « Fais toutes les familles d'une traite » : les 10 maisons sont faites en une fois.

## État (2026-12-15) — fait, rien vu en jeu

**Tenues** (56 nouvelles, 224 pièces) : `scripts/armures/gen_maisons.py [res] [aperçu|-] [Maison...]`, 3 styles de
Patriarche (harnois : Ironveil, Warbane cornu, Frostguard ; archimage : Zippel, Spellweave ; cour : Valmontis, Goldcrest,
Silkroad). Runkandel : Recrue, Chevalier royal et Patriarche par `gen_runkandel.py`, Chevalier, Mage et Noble par
`gen_maisons.py`. 0 paire coplanaire. Catégorie créative = page de la maison (`familles.ARMOR_PREFIXES`).
Frostguard : +50 % de résistance au froid.

**Runes** (10, toutes Épiques) : `scripts/runes/familles/maisons.py`, Java dans `skills/runes/spells/`.

| Maison | Rune | Effet |
|---|---|---|
| Eldanior | Édit de la Couronne | 10 blocs : ennemis 250 + ralentis 3 s ; alliés +20 % dégâts, −20 % subis 8 s |
| Runkandel | Lame d'Aura Céleste | lame de 20 blocs qui traverse : 320 (×2 dragons) + brûlure 3 s |
| Zippel | Orbes des Sources | 5 orbes 12 s : un tir toutes les 0,8 s (110) qui rend 3 % de mana |
| Valmontis | Tribut du Marquis | 5 ennemis marqués 10 s : +30 % et 20 % de vol de vie ; fin : 200 d'or |
| Ironveil | Voile de Fer | 8 s : soi −50 %, alliés à 6 blocs −30 % ; repousse chaque seconde (90) |
| Warbane | Cri des Cent Lames | 10 blocs : 200 + entrave 3 s ; soi +25 % (+5 %/ennemi, paliers 25/30/40/50) 8 s |
| Frostguard | Rempart de Givre | mur de vraie glace 9×3 à 4 blocs, 10 s ; 220 + gel 2 s à 3 blocs |
| Spellweave | Fils d'Arcane | 6 ennemis liés 8 s : 25 / 0,5 s ; vos coups se répercutent à 40 % |
| Goldcrest | Lettre de Crédit | +40 % PV/mana à 10 blocs ; dette de 20 % PV après 10 s sauf si vous achevez un ennemi |
| Silkroad | Route de la Soie | route de 24×4 blocs 8 s : alliés hâte forte −20 % ; ennemis ralentis 30 / 0,5 s |

**Manuels** : `Eldanior_Mouvement_<Maison>_01` (`scripts/familles/gen_manuels_maisons.py`, livre de cuir aux armes de la
maison, même modèle que les manuels secrets), remis une fois à l'entrée dans la maison (`LuoManuels.welcome`), lisibles
par les seuls membres.

**Branchements Java** : `FamilyMovements` (une entrée par maison, titre « Rune de famille : … »), `RuneManager.canUseRune`
(membres de la maison seulement, toutes classes ; message de refus `RuneManager.refusal`), `PatriarchOutfit` (8 Patriarches
ajoutés ; Eldanior garde l'armure du Roi), `GuardManager.houseArmor` (chevaliers PNJ en tenue Chevalier de leur maison),
`Sensei.armor` (Chevalier royal ; aucun Sensei de maison n'est prévu), onglet Famille (carte de la rune).

**Prix** (`prix.json`) : Recrue 6 400, Chevalier/Mage/Noble 20 000, Chevalier royal 60 000, Patriarche 400 000 la pièce ;
manuels 600. Réserve de l'intendant régénérée (Recrue, Chevalier, Mage, Noble ; ni Chevalier royal ni Patriarche, qualités
hautes exclues).

## À tester en jeu

- Les 56 tenues sur le joueur (placement, cape, plumes, cornes de Warbane, fleurons des couronnes).
- Remise du manuel à l'entrée dans une maison, lecture refusée hors de la maison, rune refusée à un non-membre.
- Chaque rune : visuels, sons, dégâts ; Rempart de Givre (mur restauré, zones protégées), Lettre de Crédit (dette effacée
  après une mise à mort).
- Tenue du Patriarche remise à la promotion (8 maisons).

## Refonte des tenues (2026-12-16) — identité propre par maison

Retour de l'utilisateur : « tu as juste utilisé les mêmes tenues en changeant les couleurs, aucune personnalisation ni
identité ; la tenue de mage est horrible ; améliore et personnalise chaque famille, inspire-toi de tenues sur internet ».
Références : harnois gothique, milanais et kastenbrust, brigandine, costume vénitien (giornea, corno ducale), Bourgogne et
Flandres (chaperon, houppelande), Orient (chichak, kaftan, armure à miroirs), Nord (spangenhelm, masque), Russie des boyards
(chapka, caftan), robes d'astrologue et d'alchimiste.

| Maison | Identité | Recrue | Chevalier | Chevalier royal | Mage | Noble | Patriarche |
|---|---|---|---|---|---|---|---|
| Eldanior | royauté de l'Aube, soleil, blanc-violet-or | chapel de fer, gambeson matelassé, tabard mi-parti au soleil | harnois gothique blanc, salade à bavière, surcot court | heaume couronné à halo de rayons, manteau d'hermine | astrologue royal : coiffe au disque solaire, robe blanche, surrobe violette, étole aux soleils, manches pendantes | courtisan : chaperon à cornette, houppelande à manches en entonnoir | armure du Roi |
| Runkandel | tueurs de dragons, écailles | (existante) | armet à crête d'ailerons, jupe d'écailles, griffes | (existante) | pyromancien : capuche au crâne de wyverne, robe noire aux braises | seigneur des cendres : pourpoint en cuir de dragon, demi-cape en aile | (existante) |
| Zippel | arcanistes des Sources, étoiles et cristaux | bassinet pointu au cristal, tabard étoilé | chevalier-runique : cristaux sertis, crête de cristal | cristaux flottants, cape constellée | grand chapeau pointu à large bord, col montant, fioles | érudit : bonnet carré, toge à chaperon | archimage : très haut chapeau couronné, cape constellée |
| Valmontis | dynastie marchande vénitienne, grenade | barbute ouverte, brigandine, bourse | condottiere : barbute en T, harnois milanais, grande garde-bras, demi-cape | armet à rondelle doré, plumes de paon | alchimiste : bonnet, lunettes, tablier de cuir, fioles | patricien : berretta, vesta à larges manches, étole sur l'épaule | doge : corno ducale, manteau de brocart et mantelet d'hermine |
| Ironveil | le Voile de Fer, tours, rivets | chapel de fer et camail, gambeson gris | kastenbrust, grand heaume plat et voile de mailles | heaume à cimier en tour, épaulières carrées | géomancien : voile de mailles devant le visage, plaques d'ardoise | magistrat : chaperon gris, jaque et chaîne d'office | grand heaume couronné, voile long |
| Warbane | berserkers, fourrures, bronze | spangenhelm à nasal, cuir à lanières, peau de loup | lamellaire de bronze, casque à masque | masque de loup, cape d'ours | chaman : bois de cerf, peaux, os | jarl : manteau de fourrure, torque | harnois noir cornu |
| Frostguard | givre, flocons, steppes du nord | chapka, manteau matelassé | casque conique à pointe, lamellaire, épaulières de glace | couronne de glace, cape de fourrure blanche | capuche de fourrure et stalactites, plastron de glace | boyard : haute chapka, caftan long | harnois de givre couronné |
| Spellweave | tisserands, fils et entrelacs | tunique de soie, écharpe tissée | lame tisseuse : plaques aux entrelacs, voile au casque | rubans de soie flottants | tisserande : capuche, diadème de fils lumineux, roue de rouet en halo, robe croisée, châle, bobine | robe à panneaux brodés, coiffe enroulée | grande tisserande |
| Goldcrest | banquiers flamands, pièces d'or | livrée mi-parti or et noir | harnois doré bourguignon, chaîne de pièces | doré intégral, cimier au griffon | changeur : chaperon noir, robe flamande à fourrure, balance | banquier : chapeau à bord relevé, brocart, chaîne d'or | habit de cour couronné |
| Silkroad | caravaniers d'Orient, arabesques | turban, kaftan court, ceinture, sarouel, babouches | chichak à nasal et camail, armure à miroirs | casque-turban doré, aigrette | astrologue des sables : haut turban, voile | maître caravanier : turban à aigrette, kaftan long | turban couronné, kaftan d'or |

**État de la refonte (2026-12-16)** : faite et générée pour les 10 maisons (56 tenues).
- Code : `scripts/armures/maisons_kit.py` (bibliothèque de pièces : casques, coiffes, robes, manches, chaussures, peintures
  d'étoffes et de motifs), `scripts/armures/maisons_styles.py` (une fonction par maison, noms et descriptions propres à chaque
  tenue), `scripts/armures/gen_maisons.py` (statistiques, qualité, écriture). Filtre possible : `Maison` ou `Maison:Tenue`.
- Mêmes identifiants (`Armor_<Maison>_<Tenue>_<Pièce>`), mêmes qualités, mêmes prix : rien à changer côté Java ni économie.
- Robes, tuniques et tabards **à pans, comme les tenues du jeu de base** (Cindercloth, Trailer_Mage, Silk ; 2026-12-16,
  « utilise les mêmes principes que les tenues du jeu ») : des pans d'étoffe plats à double face pendus au bassin, par étages de
  plus en plus évasés (`maisons_kit.panel_skirt`). Le Torse porte les étages jusqu'au genou, les Jambières l'étage jusqu'aux
  chevilles : les deux pièces ensemble font la robe entière, en cloche. Options par maison : fente du devant sur une sous-robe
  (Zippel, Eldanior, Goldcrest, Frostguard, Silkroad), bas découpé en dents (houppelande Eldanior), festonné (Zippel,
  Spellweave), brûlé en lambeaux qui rougeoie (Runkandel), frange d'or (Silkroad), franges de pièces d'or (Goldcrest), lanières
  de cuir (Warbane), sur-jupe de rubans (Spellweave), surrobe ouverte superposée (Silkroad), tablier de cuir (Valmontis). Comme
  dans le jeu, les jambes passent à travers les pans en marchant.
- Faces coplanaires : 181 paires restantes sur l'ensemble (contre ~430 au premier jet), surtout des dessous de semelles et des
  faces intérieures ; à surveiller en jeu.
- **Atlas des entités (2026-12-16)** : à 4 px/unité, les 56 tenues (93 Mpx) ont fait déborder l'atlas de textures d'entités du
  client (armures et monstres du jeu de base sans texture). Corrigé : 2 px/unité, géométrie exacte, morceaux de texture rangés
  serrés (`armor_kit.set_density(..., exact=True, pack=True)`) → environ 21 Mpx pour les maisons ; Items+NPC du mod à 69,3 Mpx
  (après les robes à pans) pour une capacité estimée à ~81. Jar à reconstruire et à vérifier (« Texture atlas rejected » dans le client.log).
- Passe « plus de détails » : usure et rivets de l'acier, coutures, rondelles d'aisselle sur tous les harnois ; accessoires
  (épée, dague, grimoire, bourse, amulette, agrafes, éperons, sangles) sur les 10 maisons (`maisons_styles.EXTRAS`, posés
  après coup sur l'os voulu).
- Non vues en jeu.
