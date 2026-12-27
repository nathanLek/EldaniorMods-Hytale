# Bibliothèque des runes (à tenir à jour après chaque création)

Fiches : `scripts/runes/specs/<Id>.json` (runes créées avec le skill). Les runes plus anciennes n'ont pas de fiche ;
leur description est dans leur item JSON.

## Runes existantes
| Rune | Type | Rareté | Mécanique signature | Moteur |
|---|---|---|---|---|
| Rune_Clonage | Lumière | Epic | 5 copies indiscernables du lanceur (nom, arme, 50 % PV, sans teinte), 20 s : clic droit = un clone libre part combattre puis reste autonome contre les monstres proches | `RuneSpell` `Clonage` |
| Rune_Doppelganger | Ténèbres | Epic | double exact à droite, déplacements en miroir (gauche/droite inversées), regarde ce que vise le curseur, agit seul quand le lanceur est immobile, même arme, rejoue attaques et capacités, intouchable, 30 s | `RuneSpell` `Doppelganger` |
| Rune_AutoriteGravitationnelle | Spatial | Legendaire | zone de 20 blocs autour du lanceur, 30 s : un Puits Gravitationnel sous chaque ennemi (10 max) | `RuneSpell` `AutoriteGravitationnelle` |
| Rune_Telekinesie | Spatial | Epic | main spectrale, 20 s : un clic saisit la sphère de 5 blocs au curseur, puis gauche = écraser, droit = projeter | `RuneSpell` `Telekinesie` |
| Rune_PuitsGravitationnel | Spatial | Unique | gravité sous l'ennemi visé : cratère 7×2 en demi-dalles + fissures, zone = cratère, pluie noir-violet 50 blocs, cloue 10 s (recharge test 5 s) | `RuneSpell` `PuitsGravitationnel` |
| Rune_OndeRepulsion | Spatial | Common | onde radiale 6 blocs autour du lanceur, 30 dégâts, projection (classe Mage) | `RuneSpell` `OndeRepulsion` |
| Rune_Flammeche | Feu | Common | boule de feu rapide (35 b/s, 30 blocs) déplacée par le code, 50 dégâts + Elda_Brulure (lignée Pyromancien) | `RuneSpell` `Flammeche` |
| Rune_Fireball | Feu | Rare | grosse sphère (Fireball ×2,2, 20 b/s, 35 blocs) qui explose au contact ou en fin de course : 180 r 2 / 110 r 4 + projection + Elda_Brulure, terrain intact (tous les Mages, Dragon ; refaite le 2026-11-24) | `RuneSpell` `BouleDeFeu` |
| Rune_MurDeFlammes | Feu | Rare | mur de feu 10 blocs en travers du regard, 6 s, 10 dégâts / 0,5 s au contact + brûlure (Maître des Flammes) | `RuneSpell` `MurDeFlammes` |
| Rune_MarqueInfernale | Feu | Rare | marque 6 s ; à la mort la cible explose (120, rayon 5) et la marque rebondit 3 fois ; sinon détone à la fin (Infernal Mage) | `RuneSpell` `MarqueInfernale` |
| Rune_AuraDeBraise | Feu | Rare | aura 4 blocs 6 s, 15 dégâts/s + brûlure, immunité feu, sol calciné restauré 1 min (Brasier Vivant) | `RuneSpell` `AuraDeBraise` |
| Rune_EclatDeGivre | Glace | Common | projectile de givre (40 b/s, 30 blocs), 45 dégâts + Elda_Givre (Cryomancien) | `RuneSpell` `EclatDeGivre` |
| Rune_LanceDeCristal | Glace | Rare | lance perçante 30 blocs, 120 dégâts, ×2 sur cible gelée (Elda_Gel/Niflheim_Gel/Freeze) (Maître du Givre) | `RuneSpell` `LanceDeCristal` |
| Rune_PrisonDeGlace | Glace | Rare | cage de Rock_Ice (cases vides) + gel 1,5 s, puis éclat 100 + 40 rayon 3 (Glacial Mage) | `RuneSpell` `PrisonDeGlace` |
| Rune_SentierDHiver | Glace | Rare | 6 s de neige sous les pas ; ennemis sur la traînée ralentis, gelés 1,5 s après 2 s (Seigneur du Froid) | `RuneSpell` `SentierDHiver` |
| Rune_Decharge | Foudre | Common | éclair instantané sur l'ennemi visé (18 blocs), 55 dégâts + étourdissement 0,5 s (Élémentaliste) | `RuneSpell` `Decharge` |
| Rune_ChaineDEclairs | Foudre | Rare | éclair qui saute de cible en cible (8 blocs, 5 cibles), 140 −15 %/saut, étourdissement 0,3 s (Élémentaliste Maître) | `RuneSpell` `ChaineDEclairs` |
| Rune_OrbeStatique | Foudre | Rare | orbe de particules qui avance 6 s (5 b/s) en suivant le relief, 12 dégâts/0,5 s rayon 4, explosion 90 + étourdissement (Catalyseur Arcane) | `RuneSpell` `OrbeStatique` |
| Rune_Blizzard | Glace | Epic | tempête de neige 10 s, rayon 8 au point visé : 8 dégâts/0,5 s + ralenti, gel 2 s après 3 s, neige au sol (Maître Élémentaire) | `RuneSpell` `Blizzard` |
| Rune_DomaineElementaire | Feu | Unique | domaine 15 blocs, 15 s, règle qui change toutes les 5 s : feu, glace (gel général en fin de phase), foudre (4 éclairs/s) (Seigneur des Éléments) | `RuneSpell` `DomaineElementaire` |
| Rune_TremblementTectonique | Terre | Unique | 4 séismes en ligne (tous les 5 blocs, 0,6 s), fissures de basalte, 130 dégâts + projection + étourdissement 1,5 s (Élémentaire Suprême) | `RuneSpell` `TremblementTectonique` |
| Rune_DanseDesVents | Air | Unique | 15 s : vitesse +50 %, pas de chute ; clic droit = bond + rafale 45 dégâts rayon 5 (8 max) (Force Naturelle) | `RuneSpell` `DanseDesVents` |
| Rune_HaloProtecteur | Lumière | Common | allié visé (ou soi) : -30 % de dégâts 8 s (Physical/Elemental/Projectile) + 5 % de soin (Enchanteur) | `RuneSpell` `HaloProtecteur` |
| Rune_ArmeBenie | Lumière | Rare | 10 s : chaque coup du lanceur → +25 dégâts sacrés (markEcho) et 2 % de soin, 4/s max (Grand Enchanteur) | `RuneSpell` `ArmeBenie` |
| Rune_GlyphesFoudroyants | Foudre | Rare | 3 glyphes-pièges en triangle 6 s : foudre 110 + étourdissement sur qui marche dessus, détonation des restants (Tisseur de Runes) | `RuneSpell` `GlyphesFoudroyants` |
| Rune_EgideRoyale | Lumière | Rare | dôme fixe 6 blocs 6 s : projectiles entrants (composant Projectile) détruits, ennemis repoussés, alliés -40 % (Enchanteur Royal) | `RuneSpell` `EgideRoyale` |
| Rune_SoinMineur | Lumière | Common | soin 15 % sur l'allié visé (ou soi) puis 1 %/s pendant 5 s (Guérisseur) | `RuneSpell` `SoinMineur` |
| Rune_FontaineDeVie | Lumière | Rare | source 6 s au point visé, rayon 5 : purifie les malus à l'apparition puis 5 % PV/s aux alliés (Grand Guérisseur) | `RuneSpell` `FontaineDeVie` |
| Rune_LanceDeLumiere | Lumière | Rare | rayon instantané 30 blocs : 110 aux ennemis (×2 morts-vivants, nom du rôle), +10 % PV aux alliés traversés (Prêtre Arcane) | `RuneSpell` `LanceDeLumiere` |
| Rune_LienDAme | Lumière | Rare | lien 8 s avec un allié : transfert de PV (EntityStatMap) vers le plus blessé, allié -20 % dégâts (Gardien des Âmes) | `RuneSpell` `LienDAme` |
| Rune_EspritFollet | Lumière | Common | esprit en particules à l'épaule, 5 traits (16) sur le monstre le plus proche, 1 / 1,2 s (Invocateur) | `RuneSpell` `EspritFollet` |
| Rune_GolemDePierre | Terre | Rare | golem PNJ (`Eldanior_Summon_Golem`, 600 PV) 20 s : provoque les monstres à 8 blocs, frappe (Invocateur Suprême) | `RuneSpell` `GolemDePierre` + `SummonPack` |
| Rune_SentinelleDeGivre | Glace | Rare | tourelle Rock_Ice 3 blocs + pointe au point visé, 12 s : éclat 22 + ralentissement / s (Conjurateur Maître) | `RuneSpell` `SentinelleDeGivre` |
| Rune_MeuteSpectrale | Ténèbres | Rare | 3 loups PNJ (`Eldanior_Summon_Loup`, 150 PV, teinte spectrale) 15 s, cibles réparties (Maître d'Invocation) | `RuneSpell` `MeuteSpectrale` + `SummonPack` |
| Rune_MarqueFuneste | Ténèbres | Common | cible maudite 8 s : les coups du lanceur sur elle +15 % (markEcho) (Nécromancien) | `RuneSpell` `MarqueFuneste` |
| Rune_PuitsDAmes | Ténèbres | Rare | puits 6 s rayon 5 au point visé : 10 Poison / 0,5 s, 50 % rendus au lanceur (`SpellFx.heal`) (Nécromancien Noir) | `RuneSpell` `PuitsDAmes` |
| Rune_ReleveDesMorts | Ténèbres | Rare | 15 s : monstres morts à 20 blocs → squelettes PNJ (`Eldanior_Summon_Squelette`, 120 PV) 15 s, 4 max (Seigneur des Morts) | `RuneSpell` `ReleveDesMorts` + `SummonPack` |
| Rune_AmesErrantes | Ténèbres | Rare | 4 âmes en orbite 12 s, l'une fond (guidée) sur tout ennemi à 6 blocs : 50 + 3 % PV (Invocateur d'Âmes) | `RuneSpell` `AmesErrantes` |
| Rune_Phylactere | Ténèbres | Epic | cristal 60 s aux pieds ; coup mortel annulé (`preventOwnerDeath`) → renaissance dessus à 30 % PV + 1,5 s invulnérable (Liche) | `RuneSpell` `Phylactere` |
| Rune_DomaineDeLaMort | Ténèbres | Unique | domaine fixe 15 blocs 15 s : 20 Poison/s + ralenti, chaque mort dedans → +10 % PV (Arche-Liche) | `RuneSpell` `DomaineDeLaMort` |
| Rune_FormeSpectrale | Ténèbres | Unique | 10 s : dégâts physiques annulés, autres ×0,5 (`onOwnerHurt`), vitesse +30 %, toucher glacial 2 blocs (Liche Éternelle) | `RuneSpell` `FormeSpectrale` |
| Rune_ArmeeDesTombes | Ténèbres | Unique | 8 squelettes PNJ (150 PV) en cercle, 20 s, cibles réparties (Seigneur Non-Mort) | `RuneSpell` `ArmeeDesTombes` + `SummonPack` |
| Rune_MiroirTrompeur | Lumière | Rare | 2 reflets PNJ (60 PV) s'enfuient 6 s et attirent les monstres (hostile + LockedTarget), lanceur invisible 3 s (Illusionniste) | `RuneSpell` `MiroirTrompeur` + `SummonPack` |
| Rune_GalerieDesGlaces | Lumière | Epic | 10 reflets PNJ (1 PV) figés autour de la cible 10 s : chaque coup du lanceur répété 15 %/reflet (markEcho), éclat final 40 × reflets + éblouissement (Grand Illusionniste) | `RuneSpell` `GalerieDesGlaces` + `SummonPack` |
| Rune_Hallucination | Ténèbres | Epic | brume 8 s rayon 10 : monstres appariés au hasard, forcés à se battre (NpcAttitudes), seul = terreur (Tisseur d'Illusions) | `RuneSpell` `Hallucination` |
| Rune_ChainesNoires | Ténèbres | Rare | cible + 2 voisins enchaînés 6 s (faisceaux Nyx_Chain), ramenés au centre, coups du lanceur partagés 50 % (Sorcier) | `RuneSpell` `ChainesNoires` |
| Rune_PacteDeSang | Ténèbres | Epic | −20 % PV : 10 s de coups +50 % (markEcho) et vol de vie 15 % (Sorcier Suprême) | `RuneSpell` `PacteDeSang` |
| Rune_Marionnette | Ténèbres | Epic | monstre visé contrôlé 10 s : ignore le lanceur (attitude Ignore), attaque le monstre le plus proche, fil d'ombre (Envoûteur Maître) | `RuneSpell` `Marionnette` |
| Rune_ProjectionAstrale | Espace | Rare | esprit astral (Astral_Esprit) guidé par le regard 6 s (10 b/s, 30 blocs, arrêté par les murs) ; clic ou fin = téléportation sur lui (case libre) + onde 120 rayon 3 (Mystique) | `RuneSpell` `ProjectionAstrale` |
| Rune_CeintureAsteroides | Spatial | Epic | 8 blocs de surface arrachés (rayon 2-5) en orbite 10 s ; clic = le bloc le plus en avant part vers le curseur (40 b/s) : 60 + éclats 30 rayon 2 ; sol restauré 60 s (Mystique Supérieur) | `RuneSpell` `CeintureAsteroides` |
| Rune_Prescience | Temps | Epic | 10 s : 3 coups d'un attaquant annulés (`onOwnerHurt`), pas de côté 2 blocs, Chronos_Fige 1 s sur l'attaquant, riposte +50 % (markEcho) (Voyant Arcane) | `RuneSpell` `Prescience` |
| Rune_RayonCeleste | Lumière | Epic | pilier Bifrost_Pillar qui glisse vers le curseur (7 b/s, 30 blocs) 6 s, rayon 2,5 : 14 / 0,25 s (×2 morts-vivants), alliés +1 % / 0,5 s (Devin Cosmique) | `RuneSpell` `RayonCeleste` |
| Rune_Distorsion | Temps | Epic | zone r 8 au point visé 10 s : ennemis Elda_Distorsion (vitesse ×0,4, réappliqué 0,5 s), projectiles volant vers le lanceur figés (hold) puis dissipés (Oracle) | `RuneSpell` `Distorsion` |
| Rune_RetourEnArriere | Temps | Unique | ancre (position + PV) ; à 5 s ou sur coup mortel (`preventOwnerDeath`) : retour, PV max(actuels, ancre), coups portés rejoués à 50 % (markEcho), 1 s invulnérable (Oracle Absolu) | `RuneSpell` `RetourEnArriere` |
| Rune_OeilOmniscient | Espace | Unique | œil 15 s ; clic droit = échange de places avec l'ennemi visé (40 blocs) : 150 + Gaia_Etourdi 1,5 s (appliqué au tick suivant, après la téléportation), 4 échanges (Visionnaire Suprême) | `RuneSpell` `OeilOmniscient` |
| Rune_Sentence | Temps | Unique | cible + 2 ennemis à 6 blocs condamnés 8 s ; vos dégâts sur eux cumulés (onOwnerHit) puis rejoués à l'échéance, bornés 100–800 (Prophète du Destin) | `RuneSpell` `Sentence` |
| Rune_BulleTemporelle | Temps | Epic | dôme fixe r 7, 10 s : alliés (lanceur compris) Elda_BulleHate ×1,4 + 1 % mana/s, ennemis Elda_BulleLenteur ×0,5 (Chronoturge) | `RuneSpell` `BulleTemporelle` |
| Rune_ArretDuTemps | Temps | Unique | ennemis à 12 blocs (12 max) figés 3 s (lockInPlace + Chronos_Fige) ; tous les coups reçus mis en réserve (`ArretDuTemps.absorb` dans DivineDamageSystem), rendus ×1,25 à la reprise (Maître du Temps) | `RuneSpell` `ArretDuTemps` |
| Rune_Surregime | Temps | Unique | 15 s : Elda_Surregime ×1,8, chaque coup répété à 40 % 0,3 s après (markEcho, 4/s), mana +3 %/s (Chrono-Seigneur) | `RuneSpell` `Surregime` |
| Rune_EchosDuPasse | Temps | Unique | 12 s : 3 rémanences habillées (Chronos_Ghost + Elda_Echo) rejouent vos poses à 1/2/3 s de retard et vos coups à 35 % (Tisseur Temporel) | `RuneSpell` `EchosDuPasse` |
| Rune_Meteore | Feu | Epic | alerte Muspelheim_Impact_Zone 1,2 s, météore Muspelheim_Meteor (setModelScale 5) en biais : 400 r 2 / 250 r 5 + Elda_Brulure, cratère (lave au fond, Soil_Dirt_Burnt autour) restauré 60 s (Magus) | `RuneSpell` `Meteore` |
| Rune_RayonArcanique | Lumière | Unique | faisceau Basic canalisé 5 s qui suit le regard (30 blocs, arrêté par le solide) : 30 / 0,25 s aux ennemis traversés, lanceur Elda_Canalisation ×0,5 (Magus Suprême) | `RuneSpell` `RayonArcanique` |
| Rune_AvatarOrage | Foudre | Unique | 15 s : chaque coup → éclair Taranis_Bolt 60 + Taranis_Foudroye 0,3 s, saut 40 sur le voisin à 6 blocs, 3/s (markEcho), ×1,15 vitesse (Archi-Magus) | `RuneSpell` `AvatarOrage` |
| Rune_Eternite | Temps | Unique | 10 s : coup mortel annulé et PV fixés à 1 (`preventOwnerDeath`), +20 % PV max à la fin si sauvé (Magus Éternel) | `RuneSpell` `Eternite` |
| Rune_SalveArcanique | Lumière | Rare | 5 orbes Bifrost_Divine (particules déplacées par le code) en éventail puis à tête chercheuse (18 b/s), répartis sur les ennemis devant (25 blocs) : 45 chacun (Archimage) | `RuneSpell` `SalveArcanique` |
| Rune_NuageOrage | Foudre | Epic | nuage Taranis_Storm_Clouds_Low (échelle 12) à 12 blocs, 10 s : éclair / 0,5 s sur un ennemi au hasard (r 7), 70 + Taranis_Foudroye 0,5 s (Grand Archimage) | `RuneSpell` `NuageOrage` |
| Rune_Reflexion | Lumière | Epic | dôme 5 blocs qui suit le lanceur 8 s : projectiles volant vers lui détruits et renvoyés en trait sur le tireur (80), coups reçus renvoyés à 30 % (Archimage Suprême) | `RuneSpell` `Reflexion` |
| Rune_Decret | Spatial | Epic | r 8 au point visé : plaqués au sol (poussée −18, lockInPlace + Elda_Decret 2 s, 40) puis éjectés haut/extérieur (150) (Archimage Royal) | `RuneSpell` `Decret` |
| Rune_Meditation | Lumière | Rare | 4 s sans bouger ni être frappé : +5 % PV et +8 % mana/s ; à terme, onde 6 blocs : alliés cureAllDebuffs + 10 %, ennemis 60 + recul (Sage) | `RuneSpell` `Meditation` |
| Rune_SanctuaireMineur | Lumière | Epic | dôme fixe 6 blocs 8 s : Elda_Sanctuaire (DamageResistance 40 %) à l'entrée, cureAllDebuffs + unlock / 0,5 s, +1 % PV/s (Grand Sage) | `RuneSpell` `SanctuaireMineur` |
| Rune_SavoirAccelere | Temps | Epic | 10 s : mana +5 %/s, Elda_SavoirAccelere (OutgoingDamage Elemental +20 %) (Érudit Arcane) | `RuneSpell` `SavoirAccelere` |
| Rune_Enseignement | Lumière | Epic | instantané : alliés à 15 blocs (lanceur compris) Elda_Enseignement (OutgoingDamage +30 % 10 s) + 10 % mana (Mentorant Suprême) | `RuneSpell` `Enseignement` |
| Rune_Miracle | Lumière | Rare | instantané : soin 40 % PV max sur l'allié visé (ou soi) ; la part au-delà des PV max explose r 4 (180 × débordement/40 %, ×2 morts-vivants) (Thaumaturge) | `RuneSpell` `Miracle` |
| Rune_PilierAscendant | Terre | Epic | colonne 3×3 de Rock_Basalt (6 couches / 150 ms, passagers téléportés puis couche posée au tick suivant), 5 s, effondrement : 200 r 5 + Gaia_Etourdi 1 s (Grand Thaumaturge) | `RuneSpell` `PilierAscendant` |
| Rune_Inversion | Spatial | Epic | r 7 au point visé, 3 cycles de 2 s : lévitation à 4 blocs (vitesse verticale imposée) puis plaquage −25 / 80 (Maître du Prodige) | `RuneSpell` `Inversion` |
| Rune_Rempart | Terre | Epic | ennemis à 5,5 blocs repoussés (30), anneau de Rock_Stone_Brick r 5 × 3 (sol local par colonne), 10 s, restauré (Thaumaturge Royal) | `RuneSpell` `Rempart` |
| Rune_SablesMouvants | Terre | Rare | surface en Soil_Sand r 4 (restaurée 6 s) : Elda_Enlisement ×0,3, 10 Earth / 0,5 s, lockInPlace 1 s après 2 s dedans (Alchimiste) | `RuneSpell` `SablesMouvants` |
| Rune_NuageToxique | Ténèbres | Epic | nuage Nuage_Toxique (particule du mod) r 6, 10 s, dérive 2 b/s vers le curseur : 14 Poison / 0,5 s, teinte Elda_Toxique renouvelée avant expiration (Grand Alchimiste) | `RuneSpell` `NuageToxique` |
| Rune_PierrePhilosophale | Lumière | Epic | alliés à 8 blocs (à l'incantation), 10 s : +3 % PV/s, Elda_PierrePhilosophale (DamageResistance Poison 100 %), cureAllDebuffs / 2 s (Philosophe Mage) | `RuneSpell` `PierrePhilosophale` |
| Rune_Petrification | Terre | Epic | cible + 2 voisins (3 blocs) : lockInPlace + Elda_Petrifie (Stoneskin) 2 s, vos coups +100 % (markEcho), brisure 120 (Transmutateur Divin) | `RuneSpell` `Petrification` |
| Rune_Racines | Terre | Rare | racines souterraines (22 b/s, suivent la cible) vers l'ennemi vise + 2 voisins (6 blocs) : 90, Elda_Racines (modele Root vanilla) + lockInPlace 1,5 s, epines 15 / 0,5 s, puis Yggdrasil_Ronces 1,6 s (Druide) | `RuneSpell` `Racines` |
| Rune_Bosquet | Terre | Epic | bosquet r 7 au point vise, 10 s : 3 chenes de blocs qui poussent couche par couche + haie de Plant_Bramble_Moss_Twisted (sur Soil_*) ; allies +1,5 % PV / 0,5 s, ennemis 12 / 0,5 s + Yggdrasil_Ronces ; restaure (Arche Druide) | `RuneSpell` `Bosquet` |
| Rune_EspritForet | Terre | Epic | esprit-arbre PNJ (`Eldanior_Summon_Esprit_Foret`, modele Hedera recolore vert, 800 PV, griffes de Hedera) 25 s ; / 3 s : racines sous les 2 ennemis les plus proches du lanceur (12 blocs), 80 + Elda_Racines 1 s (Gardien de la Nature) | `RuneSpell` `EspritForet` + `SummonPack` |
| Rune_TempeteFeuilles | Air | Epic | tornade (modele Tempete_Feuilles = tornade vanilla x3 + particule de feuilles du mod) 8 s, suit le viseur au sol a 5 b/s : aspiration en spirale (5 blocs), 16 Slashing / 0,5 s (3,5 blocs), ejection finale 60 Wind (Druide Primordial) | `RuneSpell` `TempeteFeuilles` |
| Rune_LentilleGravitationnelle | Spatial | Unique | lentille r 8 au point vise, 12 s (Chaos_BlackHole + Chaos_Accretion) : ennemis devies en orbite (poussee tangentielle / 0,25 s), vos coups +40 % (markEcho), projectiles ennemis (tireur deduit de la trajectoire inverse) captures en orbite (12) ; effondrement 200 + 30 / projectile (Archonte) | `RuneSpell` `LentilleGravitationnelle` |
| Rune_CouronneAutorite | Spatial | Unique | 15 s, couronne Apollo_Laurel sur la tete : ennemis a 6 blocs repousses (40 / s max), projectiles entrants detruits ; 3 clics = decret r 12 : 150 + ejection (Archonte Supreme) | `RuneSpell` `CouronneAutorite` |
| Rune_LoiArcanique | Espace | Unique | domaine fixe r 15, 12 s : ennemi inscrit qui franchit la frontiere teleporte au point oppose (r 13, case libre) ; 4 premiers renvois : 60 + Gaia_Etourdi 0,5 s (tick suivant) ; verdict 60 / renvoi (240 max) (Seigneur Arcanique) | `RuneSpell` `LoiArcanique` |
| Rune_PilierDuMonde | Terre | Unique | pilier Rock_Basalt r 2 x 18 (anneaux de marbre), 250 + projection a la sortie, 3 ondes sismiques (15 b/s, r 20) : 120 + Gaia_Etourdi 1 s, effondrement 150 r 5 a 12 s, restaure (Pilier des Mondes) | `RuneSpell` `PilierDuMonde` |
| Rune_Bannissement | Espace | Unique | cible + 4 voisins (8 blocs) : teleportes 60 blocs au-dessus de leur place, Elda_Banni (modele dissous) + lockInPlace 6 s (joueurs replaces / 0,25 s), puis rendus 8 blocs au-dessus de leur place : 250 ; lanceur mort : retour sans degats (Mage du Vide) | `RuneSpell` `Bannissement` |
| Rune_Effacement | Tenebres | Unique | rayon instantane 30 blocs (incantation 1 s) : 25 % des PV max virtuels (MobVirtualHPSystem) bornes 150-2 000 a chaque ennemi aligne ; sous 10 % estimes : PV restants effaces en plus (Mage Void Absolu) | `RuneSpell` `Effacement` |
| Rune_FissureVide | Espace | Unique | fissure 12 blocs en travers du regard, 12 s (3 Chaos_Rift) : ennemi qui la touche recrache au hasard (8-16 blocs, 10 au-dessus d'une case libre), 80, 3 fois max ; le lanceur y entre = bond de 12 blocs vers son regard (Void Primordial) | `RuneSpell` `FissureVide` |
| Rune_SilenceNeant | Tenebres | Unique | domaine r 10, 10 s : monstres IGNORE envers les joueurs + LockedTarget efface, joueurs ennemis Elda_Silence + runes dissipees (`RuneSpellRuntime.silence`), 25 / s ; lanceur invisible tant qu'il y reste (Neant Mystique) | `RuneSpell` `SilenceNeant` |
| Rune_EruptionPrimordiale | Feu | Unique | 12 s, r 10 au point vise : 6 geysers (alerte Muspelheim_Impact_Zone 0,8 s) sous les ennemis : 180 + projection + brulure, mares 3x3 de Rock_Volcanic_Cracked_Lava (15 / 0,5 s), restaurees (Primordial) | `RuneSpell` `EruptionPrimordiale` |
| Rune_SculpteurDeGlace | Glace | Unique | 15 s : clic gauche = mur Rock_Ice 4x3, clic droit = rampe 4 marches (6 max, axes cardinaux) ; 7e clic ou fin : eclatement 100 + Elda_Givre r 3 par structure (Primordial Ancien) | `RuneSpell` `SculpteurDeGlace` |
| Rune_OndeOriginelle | Spatial | Unique | onde depuis le lanceur, 12 b/s jusqu'a 25 blocs : 150, levitation 1,5 s puis plaquage 200 ; blocs de surface arraches (entites-blocs en parabole, 90 max), restaures (Force Originelle) | `RuneSpell` `OndeOriginelle` |
| Rune_Resurrection | Lumiere | Unique | 15 s : lanceur + allies a 15 blocs benis (`RuneSpellRuntime.ward`) ; premier coup mortel annule : 50 % PV, purification, 2 s invulnerable, onde sacree 150 r 5 (x2 morts-vivants) (Genese Mage) | `RuneSpell` `Resurrection` |
| Rune_GolemsCristal | Terre | Epic | 3 golems de cristal PNJ (Eldanior_Summon_Golem_Feu / _Givre / _Foudre, 250 PV) 15 s : / 1,5 s leur cible prend 25 + brulure / givre / foudroiement ; eclatement 120 r 3 a leur chute ou a la fin (Demiurge) | `RuneSpell` `GolemsCristal` + `SummonPack` |
| Rune_Faconnage | Terre | Unique | domaine r 12, 12 s : / 0,5 s pic de basalte sous un ennemi (90 + projection), pose 0,2 s apres, reste (24 max) ; allies Elda_Faconnage (-25 %) ; effondrement 60, restaure (Demiurge) | `RuneSpell` `Faconnage` |
| Rune_ColossePierre | Terre | Legendaire | 20 s : modele du joueur recopie x2 (`ColossePierre.scaled`), Elda_Colosse (-35 %, x0,8) ; 150 + recul a la transformation, crateres 80 r 2 a chaque coup (3/s, cases videes, restaurees), pas 25 r 3 / s ; garde-fou `restoreIfStuck` (Demiurge) | `RuneSpell` `ColossePierre` |
| Rune_MatiereVive | Spatial | Epic | 6 blocs de surface arraches (r 3 au point vise) prennent vie 10 s : bonds paraboliques vers l'ennemi le plus proche (15 blocs), 60 + recul, 3 impacts chacun puis poussiere ; sol restaure (Demiurge Supreme) | `RuneSpell` `MatiereVive` |
| Rune_Reecriture | Espace | Unique | domaine r 12, 12 s : / 2 s derangement des places des ennemis (2 a 12, teleportation), 60 + Gaia_Etourdi 0,5 s au tick suivant (Demiurge Supreme) | `RuneSpell` `Reecriture` |
| Rune_MareeGravitationnelle | Spatial | Legendaire | 20 s, r 25 autour du point d'incantation, 5 cycles : basse = levitation + debris arraches qui montent ; haute = plaquage 60, debris qui retombent, cuvette conique (4 couches) ; allies sans chute ; restaure (Demiurge Supreme) | `RuneSpell` `MareeGravitationnelle` |
| Rune_PluieCometes | Feu | Epic | 10 s, r 8 au point vise : 16 cometes (Muspelheim_Meteor x1,5, 1 / 0,6 s, en biais) sur des ennemis au hasard : 70 + brulure r 2,5 (Createur Cosmique) | `RuneSpell` `PluieCometes` |
| Rune_NaineBlanche | Lumiere | Unique | etoile 12 s a 4 blocs au-dessus du point vise (Apollo_Sun reduit) : attraction 2,5 b/s, 20 / 0,5 s (x2 morts-vivants), allies +1 % PV / 0,5 s (r 10) ; effondrement 250 r 8 (Createur Cosmique) | `RuneSpell` `NaineBlanche` |
| Rune_Supernova | Feu | Legendaire | charge 3 s (Elda_Canalisation, degats subis x0,5, attraction + 15 / 0,5 s a 15 blocs), explosion 600 + brulure r 8, onde 8 -> 30 blocs (250), sol calcine r 10 restaure 60 s (Createur Cosmique) | `RuneSpell` `Supernova` |
| Rune_PlanArchitecte | Terre | Epic | trace de 2 blocs devant soi au point vise (20) : plan 1 s puis mur Rock_Stone_Brick 3 de haut colonne par colonne, ennemis ecartes (60) ; ecroulement a 11 s : 120 a 2 blocs ; restaure (Architecte du Monde) | `RuneSpell` `PlanArchitecte` |
| Rune_Labyrinthe | Espace | Unique | anneaux de murs r 4/7/10 (2 de haut, 2 breches chacun, cases occupees sautees) 10 s ; / 2 s chaque ennemi teleporte sur une case libre d'une autre allee (jamais sur un mur) : 40 + etourdi 0,5 s (Architecte du Monde) | `RuneSpell` `Labyrinthe` |
| Rune_PorteMondes | Espace | Legendaire | porte Gilgamesh_Portal x2,4 25 s devant soi : lanceur et allies joueurs teleportes a une ancre (bloc Cercle d'Ancrage pose et nomme, sauvegarde, meme monde ; fenetre de choix si plusieurs ; 3 ancres si le sort est connu, 1 sinon) sinon au point d'apparition du monde ; chute protegee 5 s (Architecte du Monde) | `RuneSpell` `PorteMondes` + package `anchors` |
| Rune_Presage | Temps | Epic | 3 lectures (0,5 / 3,5 / 6,5 s) : sceau dore la ou chacun des 6 ennemis proches (15 blocs) sera dans 1,5 s (deplacement observe x3) ; frappe 120 + Chronos_Fige 1 s a 2 blocs (Prophete) | `RuneSpell` `Presage` |
| Rune_Revelation | Lumiere | Unique | onde r 20 : 100 (x2 morts-vivants), invisibles devoiles, monstres eblouis 2 s ; Elda_Revele + vulnerabilite x1,3 toutes sources 12 s (`RuneSpellRuntime.expose`) (Prophete) | `RuneSpell` `Revelation` |
| Rune_Prophetie | Temps | Legendaire | 15 s, lanceur + allies a 15 blocs : Elda_Prophetie (+30 %), 3 coups esquives chacun (`ward`), riposte 80 + Chronos_Fige 0,5 s sur l'attaquant (Prophete) | `RuneSpell` `Prophetie` |
| Rune_Ruee | Combat | Common | charge 12 blocs (poussee entretenue du lanceur), s'arrete sur le premier ennemi : 50 + recul, protection de chute (rune propre du Guerrier) | `RuneSpell` `Ruee` |
| Rune_VoileDeFumee | Ténèbres | Common | bombe fumigene (nuage Voile_Fumee r ~5) : invisible 3 s (modele dissous, Elda_InvisTotal), monstres a 8 blocs perdent la trace (attitude IGNORE + LockedTarget efface), premier coup +50 % (markEcho) (rune propre de l'Assassin) | `RuneSpell` `VoileDeFumee` |
| Rune_PluieDeFleches | Combat | Common | maintenir pour bander l'arc (cast.hold, 0,6 s), relacher : 10 fleches (Arrow_Iron deplacees par le code) retombent en 1 s sur la zone visee (r 4, 20 blocs) : 18 chacune, 3 max par ennemi (rune propre de l'Archer) | `RuneSpell` `PluieDeFleches` |
| Rune_LancerDePieces | Combat | Common | pieces d'or en cone 6 blocs : 45 + recul ; +5 or par ennemi touche tue dans les 1,5 s (ecriture differee de PlayerLevelData) (rune propre du Marchand) | `RuneSpell` `LancerDePieces` |
| Rune_FrappeVortex | Combat | Uncommon | signature native de l'epee (Vortexstrike) : tournoiement 45 r 3 + recul, puis estoc en ruee 120 au premier ennemi devant (projete) ; etapes et effets vanilla dans cast.steps (Guerrier, Dragon) | `RuneSpell` `FrappeVortex` (+ `FrappeVortexEstoc`) |
| Rune_LameRasoir | Combat | Uncommon | signature native des dagues (Razorstrike) : taillade 30, balayage large 30, fente 70 ; x1,5 dans le dos (Assassin, Dragon) | `RuneSpell` `LameRasoir` (+ `Balayage`, `Fente`) |
| Rune_Fracas | Combat | Uncommon | signature native de la masse (Groundslam) : bond vanilla (ApplyForce WaitForGround), a l'atterrissage 100 r 4 + projection en l'air, sans degats de chute (Guerrier, Dragon) | `RuneSpell` `Fracas` (+ `FracasEnvol`) |
| Rune_TourbillonAcier | Combat | Uncommon | signature native de la hache de bataille (Whirlwind) : 10 tours (Repeat vanilla) 7 r 3 chacun, revers final 30 r 3,5 (Guerrier, Dragon) | `RuneSpell` `TourbillonAcier` (+ `TourbillonAcierFin`) |
| Rune_Volee | Combat | Uncommon | signature native de l'arc court (Volley) : maintenir, paliers 0 / 0,75 / 1,5 s (cast.hold.levels), 3 fleches en eventail 25 / 40 / 60, portee 25-45 (Archer, Dragon) | `RuneSpell` `Volee` (+ `VoleeBandee`, `VoleeTendue`) |
| Rune_CarreauColossal | Combat | Uncommon | signature native de l'arbalete (BigArrow) : carreau geant 80 b/s, 60 blocs, traverse 3 ennemis (120 + gros recul), eclate contre un mur (Archer, Dragon) | `RuneSpell` `CarreauColossal` |
| Rune_TransformationArme | Combat | Legendaire (200 mana, 600 s, exception : classe Mousquetaire) | mousquet legendaire en main (garde `Eldanior_ArmeLegendaireTenue` avant le cout, champ `gate` de la fiche) : 5 min sous une autre forme (Black Bess -> SARS, Green Colt -> Colts de cavalerie, Blue Tiger -> canon de char), puis retour au mousquet ; aucun effet visuel sur le personnage (rune de classe du Mousquetaire) | `RuneSpell` `TransformationArme` -> `ArmeTransfo.transform` |
| Rune_KiEpee | Combat | Rare (bascule, 0 mana / 1 s) | Ki de l'Epee de la voie martiale Luo : clic = active / coupe, 3-8 mana/s (coupe a sec) ; armes a lame +8 a +50 %, Ki qui traverse l'armure, eclat au 4e coup, lames de Ki (Tenryumaru.kiBlade) des le palier 4, echo et parade des projectiles (6), fleur de Ki (7), coupe de zone (8) ; palier = VoieMartiale.tier | `RuneSpell` `KiEpee` |
| Rune_MeditationMartiale | Combat | Rare (bascule, 0 mana / 1 s) | posture en tailleur (Luo_Gestes/Meditation), immobile et vulnerable, coupee par un coup ou un second clic ; +2 a +12 vie/mana/endurance par 10 s, +1 a +5 XP par 15 s selon le palier ; coupe le Ki | `RuneSpell` `MeditationMartiale` |
| Rune_PaumeKi | Combat | Common | paume sur le premier ennemi a 3 blocs : 70 + gros recul + Stun 0,5 s, sans arme (Apprenti en Arts Martiaux) | `RuneSpell` `PaumeKi` |
| Rune_FrappeMeridiens | Combat | Uncommon | 3 x 40 sur l'ennemi vise (4 blocs), puis meridiens scelles 4 s : ralenti + expose x1,15 (Disciple Martial) | `RuneSpell` `FrappeMeridiens` |
| Rune_GardeFleuve | Combat | Rare | garde 1,5 s : premier coup recu annule et renvoye (250 + recul, 8 blocs) (Expert Martial) | `RuneSpell` `GardeFleuve` |
| Rune_CroissantKi | Combat | Rare | lame de Ki x2,4 couleur du palier, 20 blocs a 30 b/s, traverse les ennemis : 220 chacun (Maitre Martial) | `RuneSpell` `CroissantKi` |
| Rune_DomaineEpee | Combat | Epic | domaine 8 blocs qui suit le lanceur 8 s : ennemi qui bouge (> 0,3 bloc / 0,25 s) tranche 60 (2/s max) ; ennemis dedans -20 % de degats sur le lanceur (Grand Maitre Martial) | `RuneSpell` `DomaineEpee` |
| Rune_FleurPrunier | Combat | Unique | 40 petales en 2 s dans un cone 10 blocs / 60 deg : 25 chacun sur un ennemi au hasard ; 5 petales = floraison 300 r 3 (Saint Martial) | `RuneSpell` `FleurPrunier` |
| Rune_TransformationHwakyung | Combat | Legendaire | 20 s : +35 % degats, -30 % subis, malus purges / 0,25 s, onde de Ki 40 % r 3 a chaque coup (Maitre Supreme) | `RuneSpell` `TransformationHwakyung` |
| Rune_UniteCielTerre | Combat | Legendaire | 10 s intouchable ; vent 90 / 0,6 s + ralenti sur les ennemis a 25 blocs (16 max) ; coupe finale 700 (Dieu Martial) | `RuneSpell` `UniteCielTerre` |
| Rune_RenforcementCorps | Luo | Uncommon (bascule) | voie martiale, Disciple : -10 a -30 % de degats subis, bouclier de Ki (palier 5+, absorbe un coup / 8 s), 2-6 mana/s | `RuneSpell` `RenforcementCorps` |
| Rune_PasLeger | Luo | Rare (25 mana / 5 s) | voie martiale, Expert : ruee 8 m, pas fantome intouchable (4), bond aerien (5), teleportation 14/20/26 m (6-8, coupe 50/80 au 7+), vitesse x1,15-1,35 4 s | `RuneSpell` `PasLeger` |
| Rune_SensMartial | Luo | Rare (bascule) | voie martiale, Maitre : marques vues du seul lanceur (SpellFx.fxFor) 20-36 m, puissance (5+), revele les invisibles (6+), coups dans le dos /2 ; doubles devant les murs via `WallGhosts` (sans etiquette depuis le 2026-11-17) | `RuneSpell` `SensMartial` |
| Rune_ArkiesDomini | Tenebres | Legendaire (bascule) | classe Observateur : 1,5 % mana max/s, caracteristiques x2 (statMultiplier), domaine 100 m (silhouettes 40, doubles 12 via WallGhosts, invisibles reveles), ecoute (arrivees, combats, morts), carte de l'entite visee dans un HUD avec modele 3D (ItemPreviewComponent + portraits Eldanior_Visage_*) | `RuneSpell` `ArkiesDomini` |
| Rune_SansVisage | Tenebres | Legendaire (fenetre) | classe Observateur : deguisement (joueur du monde, PNJ, animal, monstre, skin aleatoire), nom d'emprunt, fausse classe ; 300 mana par visage ; tombe a la mort / deconnexion / Sentence | `RuneSpell` `SansVisage` + `SansVisagePage` |
| Rune_SentenceSilencieuse | Tenebres | Legendaire | classe Observateur, ultime : cible figee, invisibilite, teleportation dans le dos, execution sous 40 % (joueurs 30 %, boss jamais), sinon 35 % / 25 % / 15 % de la vie max ; 1200 mana / 300 s preleves seulement avec une cible | `RuneSpell` `SentenceSilencieuse` |
| Rune_ProjectionEpeeAura | Luo | Epic | voie martiale, Grand Maitre : 1/3/6/12 epees Ki_Epee en orbite 20 s, frappent seules (45-80) | `RuneSpell` `ProjectionEpeeAura` |
| Rune_VolEpeeKi | Luo | Unique (bascule) | voie martiale, Saint : FlyMode.Forced vitesse 9/11/13, epee Ki_Epee_Vol sous les pieds, 8/6/4 mana/s | `RuneSpell` `VolEpeeKi` |
| Rune_IncarnationAme | Luo | Legendaire | voie martiale, Maitre Supreme : 1 double (2 au Dieu Martial) PNJ copie (CloneFx), corps Hwakyung_Corps, 60 % vie, autonome 25/30 s | `RuneSpell` `IncarnationAme` |
| Rune_DomaineDivin | Luo | Legendaire | voie martiale, Dieu Martial : 15 m, 12 s, ennemis ralentis + 50/s plaques au sol, lanceur -30 % et +3 % vie/s | `RuneSpell` `DomaineDivin` |
(2026-11-10 : les 8 anciennes runes de palier, Paume de Ki a Unite du Ciel et de la Terre, sont des techniques de clan : luo.LuoClans.TECHNIQUES, classes "clan".)
| Rune_Bourrasque | Air | Common | souffle en cône 8 blocs, repousse (40 dégâts) | `RuneSpell` `Bourrasque` |
| Rune_WindStrike (vanilla) | Air | Rare | frappe de vent | JSON vanilla |
| Rune_ChargedShot (vanilla) | Glace | Rare | tir chargé d'eau | JSON vanilla |
| Rune_GroundSlam (vanilla) | Terre | Rare | frappe au sol, zone | JSON vanilla |
| Rune_Enrage (vanilla) | Combat | Rare | buff de rage | JSON vanilla |
| Rune_ChainHook (vanilla) | Combat | Rare | grappin qui attire | JSON vanilla |
| Rune_PoisonImbue (vanilla) | Ténèbres | Rare | arme empoisonnée | JSON vanilla |
| Rune_AuraBlade | Combat | Rare | lame d'aura | JSON |
| Rune_Aura | — | Legendary (spécial) | aura de dignité, donnée par le titre | JSON + `RuneAuraSystem` |
| Rune_AvatarDragon | Dragonic | Legendaire | forme draconique | `DragonAvatar` |
| Rune_CourrouxMuspelheim | Feu | Divin | pluie de feu, terre brûlée | `MuspelheimWrath` |
| Rune_PorteNiflheim | Glace | Divin | porte du froid, gel de zone | `NiflheimGate` |
| Rune_ReveilGaia | Terre | Divin | plaques tectoniques, crocs, séismes | `GaiaAwakening` |
| Rune_EveilYggdrasil | Terre (nature) | Divin | arbre-monde, racines, fontaine de soin | `YggdrasilAwakening` |
| Rune_CourrouxFujin | Air | Divin | Œil du Cyclone : le lanceur plane, mur de 100 blocs, nuages, aspire entités, sol et arbres entiers sur 35 blocs, lames-projectiles qui tranchent | `RuneSpell` `FujinWrath` |
| Rune_SanctuaireTaranis | Foudre | Divin | sanctuaire de foudre | `TaranisSanctuary` |
| Rune_VoileNyx | Ténèbres | Divin | Trône du Néant : dôme, chaînes, bannissement, ombres | `NyxVeil` |
| Rune_SanctuaireApollon | Lumière | Divin | temple solaire, soins, feu sacré | `ApolloSanctuary` |
| Rune_SablierChronos | Temps | Divin | sablier, figer, rémanences | `ChronosHourglass` |
| Rune_PontBifrost | Espace | Divin | pont arc-en-ciel, téléportation 600 blocs, pilier de lumière | `BifrostBridge` |
| Rune_AbimeChaos | Spatial | Divin | trou noir qui grossit et aspire tout | `ChaosAbyss` |
| Rune_AvenementBahamut | Dragonic | Divin | avènement du dragon-roi | `BahamutAdvent` |
| Rune_GilgameshBabylon | Combat | Divin | porte de Babylone, pluie d'armes | `GilgameshBabylon` |

## Runes propres des familles (2026-12-14 / 15)
Conception dans `scripts/runes/familles/<famille>.py` (source de vérité : résumé, classes, équilibrage), Java dans `spells/` avec `Kit`. Les invocations du Dompteur dépassent la durée persistante de leur rareté (exception admise, comme la Meute Spectrale). Liste à jour : `gen_familles.py list`.

| Rune | Famille | Type | Rareté | Résumé |
|---|---|---|---|---|
| Rune_TailleCroisee | Guerrier | Combat | Common | deux taillades en croix dans un cone de 4 blocs ; un ennemi touche deux fois saigne 3 s. |
| Rune_MurDeBoucliers | Guerrier | Combat | Common | 5 s de garde : -30 % de degats subis, et les coups venus de face sont encore divises par deux. |
| Rune_CoupDeTete | Guerrier | Combat | Common | bond court sur l'ennemi devant, 60 degats et etourdi 0,5 s ; le lanceur perd 5 % de ses PV. |
| Rune_Contrat | Guerrier | Combat | Common | marque l'ennemi vise 10 s : votre prochain coup sur lui +60 ; mort sous la marque = 10 % PV et hate 3 s. |
| Rune_Interposition | Guerrier | Combat | Common | bond vers l'allie vise (12 blocs) ; 4 s : la moitie des degats qu'il subit vous est transferee. |
| Rune_CriSanguinaire | Guerrier | Combat | Common | sacrifie 5 % des PV ; 6 s : +15 % de degats et vol de vie de 10 %. |
| Rune_Feinte | Guerrier | Combat | Common | pas de cote de 4 blocs (vers la gauche, ou la droite si accroupi) ; le prochain coup dans les 3 s inflige le double. |
| Rune_SceauDuTemplier | Guerrier | Lumière | Rare | cercle consacre de 5 blocs 6 s autour du point ou l'epee est plantee : 20 degats sacres / 0,5 s, allies -20 %. |
| Rune_Breche | Guerrier | Combat | Rare | charge de 10 blocs qui traverse les rangs : chaque ennemi 150, ecarte sur le cote et ralenti 2 s. |
| Rune_Saccage | Guerrier | Combat | Rare | trois frappes descendantes en avancant (cone 4 blocs, 70 chacune) ; la troisieme renverse et brise l'armure. |
| Rune_Estocades | Guerrier | Combat | Rare | 5 estocades eclair sur l'ennemi devant (32 chacune) ; la derniere l'expose : +15 % de degats subis 5 s. |
| Rune_LameFoudroyante | Guerrier | Foudre | Rare | 6 s : chaque coup lance un arc electrique (35) qui saute a un voisin (25), etourdit 0,3 s. |
| Rune_ImpositionDesMains | Guerrier | Lumière | Rare | soin de 25 % sur l'allie vise (ou soi), purifie les statuts de combat, -20 % de degats 4 s. |
| Rune_DefiDeLArene | Guerrier | Combat | Rare | provoque les ennemis a 8 blocs 4 s ; -8 % de degats subis par ennemi provoque (max -40 %). |
| Rune_Iaijutsu | Guerrier | Combat | Rare | lame rengainee 0,6 s puis degaine eclair : ruee de 6 blocs, 160 a chaque ennemi traverse (x1,5 au-dessus de 80 % PV). |
| Rune_BanniereDuChampion | Guerrier | Combat | Epic | banniere plantee 10 s (rayon 8) : allies +20 % de degats et +1 % PV/s, ennemis ralentis. |
| Rune_PeauDAirain | Guerrier | Terre | Epic | 10 s : -50 % de degats subis, et 25 % de chaque coup recu au corps a corps renvoye a l'attaquant. |
| Rune_OrdreDeCharge | Guerrier | Combat | Epic | allies a 15 blocs : hate et +15 % de degats 6 s ; vous chargez 12 blocs : 250, renverses et etourdis 1 s. |
| Rune_LameDuNeant | Guerrier | Ténèbres | Epic | 10 s : vos coups volent 15 % de vie et posent une charge de neant ; a 5 charges, implosion de 300 (rayon 3). |
| Rune_JugementDuCroise | Guerrier | Lumière | Epic | bond jusqu'au point vise (12 blocs) : impact 320 (rayon 4, x1,5 morts-vivants) puis sol consacre 6 s. |
| Rune_Decapitation | Guerrier | Combat | Unique | execution sur l'ennemi devant : 550 (x2,2 sous 30 % PV) ; une mise a mort terrifie les monstres a 10 blocs 3 s. |
| Rune_CercleRunique | Guerrier | Terre | Unique | 6 pierres runiques en orbite 15 s : chacune annule un coup recu puis eclate (150, rayon 3). |
| Rune_ColereDuTitan | Guerrier | Terre | Unique | frappe au sol : une ligne de pics de roche file sur 20 blocs, 450, projection et etourdi 1,5 s. |
| Rune_LameDuHeros | Guerrier | Lumière | Legendaire | une epee geante tombe au point vise : 1 000 (rayon 3), 500 (rayon 7) ; plantee 20 s, elle soigne et renforce les allies. |
| Rune_MoissonDuFleau | Guerrier | Ténèbres | Legendaire | 20 s : aura de 6 blocs (40/s) ; chaque ennemi tue pres de vous explose (300, rayon 5) et vous rend 8 % PV. |
| Rune_MilleCoupes | Guerrier | Combat | Legendaire | 3 s intouchable : vous apparaissez derriere 10 ennemis au plus (15 blocs) et frappez chacun 2 fois (280). |
| Rune_Epopee | Guerrier | Lumière | Legendaire | 25 s : allies a 15 blocs +25 % de degats et -20 % de degats subis ; toutes les 5 s, vague de bravoure (10 % PV, ennemis etourdis). |
| Rune_GardeParfaite | Guerrier | Combat | Legendaire | 15 s : +30 % de degats ; un coup recu sur trois est pare et riposte (400, etourdi 1 s). |
| Rune_QuatreCavaliers | Guerrier | Ténèbres | Legendaire | 16 s, 15 blocs : Guerre (lames), Famine (vol de vie), Peste (poison), Mort (execution) se succedent toutes les 4 s. |
| Rune_Cataclysme | Guerrier | Terre | Legendaire | 12 s, 25 blocs : 5 vagues d'eruptions sous les ennemis (450, projection, etourdi 1 s), debris de roche. |
| Rune_Extinction | Guerrier | Ténèbres | Legendaire | soleil noir 12 s : toutes les 2 s, 4 % des PV max de chaque ennemi a 18 blocs (150 au plus) vous soignent ; effondrement 600. |
| Rune_Larcin | Assassin | Combat | Common | coup leste sur l'ennemi devant (45) ; il est ralenti 3 s et vous gagnez 3 s de hate. |
| Rune_PasDuRodeur | Assassin | Combat | Common | 4 s invisible, les monstres a 15 blocs perdent votre trace ; le premier coup inflige 40 de plus. |
| Rune_Garrot | Assassin | Combat | Common | surgit derriere l'ennemi vise (6 blocs) : 50, immobilise 0,5 s, saigne 3 s. |
| Rune_Reperage | Assassin | Combat | Common | les ennemis a 20 blocs sont reperes 6 s : +10 % de degats subis de toutes les sources. |
| Rune_DagueEmpoisonnee | Assassin | Combat | Common | dague lancee (20 blocs) : 30 au premier ennemi, puis empoisonne 4 s (5 toutes les 0,5 s). |
| Rune_ChausseTrappes | Assassin | Combat | Common | chausse-trappes au point vise (10 blocs), 3 blocs, 6 s : ralenti et 8 toutes les 0,5 s. |
| Rune_Saltos | Assassin | Combat | Common | salto arriere de 5 blocs : 40 et ralenti 2 s aux ennemis a 3 blocs devant ; 2 s de hate. |
| Rune_DanseDesLames | Assassin | Combat | Rare | 2 s de lames tournoyantes : 35 toutes les 0,33 s a 3,5 blocs (210 au plus), hate. |
| Rune_PasDeLOmbre | Assassin | Ténèbres | Rare | teleportation dans le dos de l'ennemi vise (15 blocs) : 160, ralenti 2 s, invisible 1 s. |
| Rune_FiletDuChasseur | Assassin | Combat | Rare | filet lance (18 blocs) : 60, immobilise 1,5 s, +15 % de degats subis 4 s. |
| Rune_Shuriken | Assassin | Combat | Rare | trois shurikens en eventail (25 blocs) : 70 chacun, saignement 3 s. |
| Rune_PointFaible | Assassin | Combat | Rare | l'ennemi vise (20 blocs) subit +25 % de degats 6 s ; votre prochain coup sur lui +80. |
| Rune_Abordage | Assassin | Combat | Rare | grappin sur l'ennemi vise (18 blocs) : vous vous hissez jusqu'a lui, 150, projete et etourdi 1 s. |
| Rune_Traque | Assassin | Combat | Rare | 12 s de traque de l'ennemi vise (30 blocs) : vos coups sur lui +25 %, hate tant qu'il est a 20 blocs. |
| Rune_LameNoire | Assassin | Ténèbres | Rare | 8 s : chaque coup ajoute une plaie noire (5 au plus) ; 6 d'ombre par plaie toutes les 0,5 s pendant 3 s. |
| Rune_RoyaumeDOmbre | Assassin | Ténèbres | Epic | dome d'ombre de 8 blocs, 8 s : ennemis ralentis, sans trace de vous, 15 toutes les 0,5 s ; dedans vous etes invisible et +25 %. |
| Rune_FauxDuFaucheur | Assassin | Ténèbres | Epic | une faux spectrale fauche a 5 blocs autour de vous : 350, 30 % des degats rendus en PV. |
| Rune_LamesFantomes | Assassin | Combat | Epic | six lames fantomes 8 s ; toutes les 0,5 s, l'une fond sur l'ennemi le plus proche (12 blocs) : 80. |
| Rune_Contagion | Assassin | Combat | Epic | fiole sur l'ennemi vise (20 blocs) : poison 8 s (15 / 0,5 s) qui gagne un voisin toutes les 2 s et contamine a la mort. |
| Rune_AilesDechues | Assassin | Ténèbres | Epic | ailes noires : 10 blocs plus haut puis plongeon sur le point vise (20 blocs) : 380 a 4 blocs, aveugles et ralentis 3 s. |
| Rune_Hantise | Assassin | Ténèbres | Unique | 6 s de spectre (intangible, invisible, rapide) : 150 et peur 1 s a chaque ennemi traverse ; fin : 250 a 4 blocs. |
| Rune_VeninRoyal | Assassin | Combat | Unique | vague de venin (10 blocs) : poison 10 s (25 / 0,5 s), ralentis et Affaiblis. |
| Rune_LameEternelle | Assassin | Combat | Unique | 12 s : chaque clic gauche lance une lame (25 blocs, une toutes les 0,4 s, 10 au plus) : 70 a chaque ennemi traverse. |
| Rune_NuitSansFin | Assassin | Ténèbres | Legendaire | 20 s de nuit a 20 blocs : ennemis aveugles, ralentis, 30 / s ; vous et vos allies perdus de vue, +30 %. |
| Rune_ExecutionDesOmbres | Assassin | Ténèbres | Legendaire | les ombres marquent les ennemis a 15 blocs ; 1,5 s plus tard : 900 chacun, executes sous 25 %. |
| Rune_AbsolutionDeLOmbre | Assassin | Ténèbres | Legendaire | 12 s : toutes les 1,2 s, vous surgissez dans le dos de l'ennemi le plus proche (20 blocs) : 260 ; -40 % de degats subis. |
| Rune_CrepusculeEternel | Assassin | Ténèbres | Legendaire | 12 s : toutes les 1,5 s, une etoile noire frappe chaque ennemi a 18 blocs (180 a 2 blocs) ; 3 impacts = etourdi 2 s. |
| Rune_DevoreurDuVide | Assassin | Ténèbres | Legendaire | 15 s : chaque coup devore 8 % des PV max de la cible (200 au plus) et vous les rend ; un kill ouvre une faille (400 a 5 blocs). |
| Rune_JougDuTyran | Assassin | Ténèbres | Legendaire | chaines sur 6 ennemis a 15 blocs : immobilises 3 s, 150 / s, puis 500 a la rupture. |
| Rune_VerdictNoir | Assassin | Ténèbres | Legendaire | ennemis a 20 blocs etourdis 2 s, puis 500 + 20 % des PV manquants (1 000 au plus). |
| Rune_RegneDeLOmbre | Assassin | Ténèbres | Legendaire | domaine d'ombre de 15 blocs qui vous suit 20 s : allies +20 % et perdus de vue, ennemis 25 / 0,5 s ; +2 s par kill (25 s au plus). |
| Rune_TirPerforant | Archer | Combat | Common | fleche qui traverse tout sur 30 blocs : 45 a chaque ennemi transperce. |
| Rune_PiegeACollet | Archer | Combat | Common | collet pose au point vise (10 blocs), 20 s : le premier ennemi qui y passe subit 50 et est immobilise 0,5 s. |
| Rune_CarreauAssommant | Archer | Combat | Common | carreau a tete ronde (25 blocs) : 55 et etourdi 0,5 s. |
| Rune_RepliSylvestre | Archer | Combat | Common | salto arriere de 6 blocs ; une gerbe de feuilles aveugle et ralentit 2 s les ennemis a 3 blocs ; hate 3 s. |
| Rune_TirDeTete | Archer | Combat | Rare | tir vise (40 blocs) : 180, 270 si la cible est a plus de 15 blocs. |
| Rune_RafaleDuRanger | Archer | Combat | Rare | cinq fleches en 1 s vers la cible visee (25 blocs), legerement guidees : 40 chacune. |
| Rune_FlecheTranslocation | Archer | Espace | Rare | fleche (30 blocs) : vous vous teleportez la ou elle s'arrete ; 90 si elle touche un ennemi. |
| Rune_FauconDeChasse | Archer | Combat | Rare | un faucon plonge trois fois sur l'ennemi vise (30 blocs) : 60 par piqué, +15 % de degats subis 5 s. |
| Rune_TirDuJugement | Archer | Lumière | Epic | 1 s de visee puis rayon de lumiere sur 60 blocs : 400 a chaque ennemi sur la ligne. |
| Rune_FlechesElementaires | Archer | Foudre | Epic | trois fleches (feu, glace, foudre) vers la cible (30 blocs) : 120 chacune + brulure, ralenti, arc sur 2 voisins. |
| Rune_OrdreDeTir | Archer | Combat | Epic | allies a 15 blocs +25 % et hate 8 s ; salve : 2 fleches sur chaque ennemi a 25 blocs devant (60 chacune). |
| Rune_RegardDuFaucon | Archer | Air | Unique | 12 s : toutes les 2 s, une fleche guidee part vers chacun des 4 ennemis les plus proches (30 blocs) : 70. |
| Rune_FlecheDesAnciens | Archer | Terre | Unique | fleche de pierre (40 blocs) : 250 a chaque ennemi traverse ; au bout, eruption 400 a 5 blocs, etourdi 1,5 s. |
| Rune_AvatarDeLArc | Archer | Combat | Legendaire | 15 s : une fleche part toutes les 0,5 s vers l'ennemi le plus proche (30 blocs) : 90 ; hate. |
| Rune_PluieCeleste | Archer | Lumière | Legendaire | 8 s de pluie de lumiere au point vise (40 blocs, 10 blocs) : 60 par fleche, allies +2 % PV/s ; colonne finale 600. |
| Rune_FlecheDuCrepuscule | Archer | Ténèbres | Legendaire | fleche (50 blocs) qui traverse : 800 a chacun et marque 5 s ; un marque qui meurt explose (400 a 5 blocs). |
| Rune_TirImpossible | Archer | Combat | Legendaire | fleche qui ricoche entre 8 ennemis (15 blocs entre chaque) : 600 au premier, 400 aux suivants. |
| Rune_PotDeVin | Marchand | Combat | Common | bourse lancee a l'ennemi vise (20 blocs) : il vous oublie 4 s et reste ralenti 2 s. |
| Rune_BatDeMule | Marchand | Combat | Common | vous et vos allies a 8 blocs : hate et +10 % de resistance 4 s. |
| Rune_Filon | Marchand | Terre | Common | coup au sol : un filon eclate en cone sur 6 blocs devant vous : 45 et projetes en l'air. |
| Rune_Tourelle | Marchand | Combat | Rare | tourelle d'arbalete posee au point vise (10 blocs), 6 s : un carreau guide toutes les 0,5 s vers l'ennemi le plus proche (15 blocs) : 30. |
| Rune_Relique | Marchand | Lumière | Rare | relique ancienne a vos pieds, 6 s : allies a 6 blocs +3 % de PV par seconde ; a la fin, eclat : 120 aux ennemis a 6 blocs, aveugles 2 s. |
| Rune_CaissePiegee | Marchand | Feu | Rare | caisse posee au point vise (12 blocs), 6 s : explose quand un ennemi passe a 2 blocs (ou a la fin) : 180 a 4 blocs et brulure 3 s. |
| Rune_InteretsComposes | Marchand | Combat | Rare | 6 s : chaque coup porte inscrit une dette ; a la fin, chaque debiteur subit 25 % des degats recus de vous, +10 % par coup (300 au plus). |
| Rune_ContratNoir | Marchand | Ténèbres | Epic | contrat sur l'ennemi vise (30 blocs), 10 s : +30 % de degats subis ; s'il meurt avant la fin, vous regagnez 30 % de PV et de mana. |
| Rune_PluieDOr | Marchand | Lumière | Epic | pluie d'or au point vise (25 blocs), rayon 6, 6 s : 40 toutes les 0,5 s aux ennemis dedans, ralentis ; allies dedans +1 % de PV par impulsion. |
| Rune_AppelDeLaGuilde | Marchand | Combat | Epic | trois compagnons de guilde spectraux, 8 s, autour de l'ennemi vise (25 blocs) : chacun frappe toutes les secondes (40) ; allies a 15 blocs +15 % de degats. |
| Rune_AgeDOr | Marchand | Lumière | Legendaire | 20 s autour de vous (15 blocs) : allies +25 % de degats, +20 % de resistance, +2 % de PV/s ; toutes les 2 s, onde d'or : 120 a 8 blocs. |
| Rune_ReglementDeComptes | Marchand | Ténèbres | Legendaire | tous les ennemis a 20 blocs (10 au plus) sont designes ; 1,5 s plus tard, une lame d'ombre frappe chacun : 500, doubles sous 25 % de PV ; les survivants sont etourdis 2 s. |
| Rune_ForgeDuMonde | Marchand | Feu | Legendaire | forge ardente au point vise (25 blocs) : trois coups de marteau en 3 s, 300 a 6 blocs chacun, le dernier 700 et etourdit 2 s ; le sol brule 6 s (30 toutes les 0,5 s). |
| Rune_CorneDAbondance | Marchand | Lumière | Legendaire | 25 s, 20 blocs autour de vous : allies purges au depart, +3 % de PV et +2 % de mana par seconde ; toutes les 5 s, gerbe d'or sur l'ennemi le plus proche : 300 a 5 blocs. |
| Rune_TaxeDeSang | Marchand | Ténèbres | Legendaire | 15 s : chaque ennemi a 15 blocs perd 3 % de ses PV max par seconde (150 au plus) ; vous regagnez la moitie du preleve. |
| Rune_Creation | Marchand | Terre | Legendaire | fragment de monde au point vise (30 blocs) : rochers jaillissant a 8 blocs, 800 et etourdis 3 s ; ils restent 10 s : 60 par seconde et ralenti a 8 blocs. |
| Rune_Curee | Dompteur | Combat | Common | invoque deux chiens de chasse (120 PV) pour 6 s, lances sur l'ennemi vise (20 blocs) : 8 par morsure chaque seconde. |
| Rune_SerresAveuglantes | Dompteur | Combat | Common | invoque un faucon pour 6 s : il pique toutes les 2 s sur l'ennemi le plus proche (20 blocs), 20 ; le premier pique aveugle 2 s. |
| Rune_DestrierDeGuerre | Dompteur | Combat | Common | invoque un destrier de guerre (200 PV) pour 6 s : il rue a son arrivee (40, renverses a 3 blocs devant vous) puis frappe 10 chaque seconde. |
| Rune_FluteDuCharmeur | Dompteur | Combat | Rare | invoque trois cobras (90 PV) pour 10 s : 15 par morsure chaque seconde et poison 2 s (8 toutes les 0,5 s). |
| Rune_EtreinteDeLOurs | Dompteur | Combat | Rare | invoque un grizzly (400 PV) pres de l'ennemi vise (20 blocs) pour 10 s : il s'abat (150 a 4 blocs, etourdis 1,5 s) puis frappe 35 chaque seconde. |
| Rune_FauvesDeLArene | Dompteur | Combat | Rare | invoque deux tigres a dents de sabre (250 PV) pour 10 s : a leur arrivee, peur 1,5 s a 5 blocs ; 25 par coup de griffe chaque seconde. |
| Rune_HurlementDuNord | Dompteur | Combat | Epic | hurlement : peur 2 s a 8 blocs ; invoque quatre loups blancs (180 PV) pour 12 s : 30 par morsure chaque seconde, proie ralentie. |
| Rune_TotemsBestiaux | Dompteur | Combat | Epic | invoque un ours (300 PV) et un loup (180 PV) pour 12 s, un faucon tournoie au-dessus de vous ; tant que chacun vit : ours +20 % de resistance, loup hate, faucon +15 % de degats ; betes 40 par coup. |
| Rune_WyverneDeGuerre | Dompteur | Dragonic | Unique | invoque une wyverne pour 15 s : toutes les 2 s elle crache le feu sur l'ennemi le plus proche (25 blocs), 120 a 3 blocs ; a la fin, pique : 350 a 6 blocs, etourdis 1,5 s. |
| Rune_SanctuaireDesBetes | Dompteur | Lumière | Unique | invoque un cerf sacre (600 PV) pour 15 s : allies a 10 blocs de lui +25 % de resistance et +2 % de PV/s ; ennemis a 4 blocs repousses (80, toutes les 2 s) ; il frappe 50 chaque seconde. |
| Rune_ArmeeSauvage | Dompteur | Combat | Legendaire | rugissement : peur 3 s a 12 blocs ; invoque six betes pour 20 s (deux loups, deux tigres, un ours, un crocodile) : 60 par coup chaque seconde (ours 100). |
| Rune_RegneSauvage | Dompteur | Air | Legendaire | invoque pour 25 s un ours, un crocodile et un tigre (500 PV) et un faucon : 90 par coup chaque seconde ; l'ours etourdit (1 s, un coup sur trois), le crocodile immobilise (1 s), le faucon aveugle (2 s, toutes les 3 s). |
| Rune_CriniereDeLAube | Dompteur | Lumière | Legendaire | invoque le Lion de l'Aube (800 PV) pour 20 s : rugissement a l'arrivee, 400 et peur 4 s a 15 blocs ; tant qu'il vit, allies a 15 blocs +30 % de degats ; il frappe 120 chaque seconde (eclat de lumiere a 3 blocs). |
| Rune_CoeurDuMonde | Dompteur | Terre | Legendaire | invoque deux cerfs sacres (500 PV) pour 20 s ; battement toutes les 2 s : allies a 20 blocs +8 % de PV (+4 % de plus a 6 blocs d'un cerf), ennemis a 20 blocs 40 et enracines 1 s ; une fois, vous echappez a la mort (40 % de PV). |
| Rune_PriereDuMatin | Clerc | Lumière | Common | vous et vos allies a 6 blocs : purges des effets de combat et +5 % de PV. |
| Rune_Exorcisme | Clerc | Lumière | Common | eclat sacre sur l'ennemi vise (15 blocs) : 50, 100 contre un mort-vivant. |
| Rune_SoinsDeCampagne | Clerc | Lumière | Common | vous bandez vos plaies : +10 % de PV et +20 % de resistance 3 s. |
| Rune_MasseConsacree | Clerc | Lumière | Rare | 6 s : chacun de vos coups inflige 25 de lumiere en plus et soigne de 2 % vos allies a 6 blocs. |
| Rune_CercleDeGarde | Clerc | Lumière | Rare | cercle sacre au point vise (15 blocs), rayon 5, 6 s : les ennemis qui y entrent sont repousses (30) ; allies dedans +20 % de resistance. |
| Rune_AugureFavorable | Clerc | Lumière | Rare | vous et vos allies a 10 blocs, 6 s : le prochain coup subi est reduit de 60 %. |
| Rune_Mysteres | Clerc | Lumière | Epic | onde des mysteres a 15 blocs : allies +15 % de PV ; ennemis 250 et aveugles 3 s. |
| Rune_Sacrifice | Clerc | Lumière | Epic | vous perdez 20 % de vos PV : allies a 15 blocs +25 % de PV ; 10 s : la moitie des degats que vous subissez soigne vos allies a 10 blocs. |
| Rune_AilesDeClarte | Clerc | Lumière | Unique | 15 s : allies a 15 blocs +20 % de degats et hate ; toutes les 3 s, eclat : allies +5 % de PV, ennemis a 8 blocs 150. |
| Rune_Veille | Clerc | Lumière | Unique | l'allie vise (20 blocs, sinon vous), 15 s : +30 % de resistance ; le premier coup mortel est annule (30 % de PV). |
| Rune_ConcileSacre | Clerc | Lumière | Legendaire | domaine sacre au point vise (25 blocs), rayon 15, 20 s : allies +3 % de PV/s, purges toutes les 5 s ; ennemis 60/s et +20 % de degats subis ; a la fin, jugement : 800. |
| Rune_FoiEternelle | Clerc | Lumière | Legendaire | 20 s : vous et vos allies a 20 blocs regagnez 2 % de PV/s ; le premier coup mortel de chacun est annule (30 % de PV). |
| Rune_JugementDivin | Clerc | Lumière | Legendaire | trois colonnes de jugement sur les trois ennemis les plus robustes (30 blocs) : 1 000 chacun, etourdis 3 s, 300 a 4 blocs autour. |
| Rune_AubeEternelle | Clerc | Lumière | Legendaire | 20 s, soleil au-dessus de vous (20 blocs) : ennemis 50/s (100 pour les morts-vivants), aveugles en entrant ; allies +2 % de PV/s et +15 % de degats ; a la fin, 600 a 20 blocs. |
| Rune_RefrainDuVoyageur | Barde | Lumière | Common | vous et vos allies a 10 blocs : +8 % de mana, +5 % de PV et hate 3 s. |
| Rune_DaguesDeFoire | Barde | Combat | Common | trois dagues lancees vers les trois ennemis les plus proches (12 blocs) : 30 chacune. |
| Rune_RecitHeroique | Barde | Combat | Common | vous et vos allies a 10 blocs : +10 % de degats et +10 % de resistance 5 s. |
| Rune_SagaDeGuerre | Barde | Combat | Rare | cri de saga : 60 aux ennemis a 5 blocs ; vous et vos allies a 12 blocs : +20 % de degats et hate 6 s. |
| Rune_Accelerando | Barde | Temps | Rare | tempo : vous et vos allies a 10 blocs hate 6 s ; ennemis a 10 blocs ralentis 4 s. |
| Rune_Serenade | Barde | Combat | Rare | l'ennemi vise (15 blocs) est charme 5 s : il vous oublie et s'en prend a son voisin le plus proche. |
| Rune_NoteBrisante | Barde | Air | Epic | note de pouvoir en cone sur 15 blocs : 350, etourdis 1 s, +25 % de degats subis 6 s. |
| Rune_BalletDesLames | Barde | Air | Epic | 8 s : toutes les 0,5 s, tourbillon de lames a 4 blocs (40) ; hate et -30 % de degats subis. |
| Rune_ChantDesHeros | Barde | Lumière | Unique | 15 s : vous et vos allies a 15 blocs +25 % de degats et +20 % de resistance ; toutes les 3 s, l'allie le plus blesse regagne 15 % de PV. |
| Rune_Complainte | Barde | Ténèbres | Unique | 12 s, 12 blocs autour de vous : ennemis -2 % de PV max par seconde (80 au plus), ralentis ; une ame arrachee a chaque mort : vous +5 % de PV, 150 a 4 blocs. |
| Rune_RenommeeLegendaire | Barde | Combat | Legendaire | votre nom resonne a 20 blocs : ennemis 300 et peur 4 s ; vous et vos allies +30 % de degats, +20 % de resistance et hate 15 s. |
| Rune_ChantDesCouronnes | Barde | Lumière | Legendaire | 20 s : allies a 20 blocs +25 % de degats ; toutes les 4 s, l'ennemi le plus robuste a 25 blocs est detrone : 500, etourdi 1,5 s. |
| Rune_HymneVivant | Barde | Espace | Legendaire | 20 s : quatre echos de vous chantent autour de vous (8 blocs) ; toutes les 2 s, chacun lance une onde : 150 a 5 blocs, allies +3 % de PV. |
| Rune_VoixDuContinent | Barde | Air | Legendaire | 25 s : allies a 30 blocs +30 % de degats, hate et +2 % de PV/s ; toutes les 5 s, chant de guerre : 400 aux ennemis a 12 blocs. |
| Rune_VerbeTonnant | Mage | Foudre | Epic | cone de 12 blocs : 250 de foudre et etourdis 1,5 s ; 1 s apres, l'echo de la parole : 120 de plus aux memes. |
| Rune_DecretAbsolu | Mage | Temps | Unique | les 6 ennemis les plus proches (15 blocs) sont lies a leur place 12 s : toutes les 3 s, ramenes la ou le decret les a trouves, 100 et figes 0,5 s. |
| Rune_JugementCeleste | Mage | Lumière | Legendaire | colonne celeste 10 s au point vise (30 blocs), que vous guidez du regard : 120 toutes les 0,5 s a 3,5 blocs et aveugles ; a la fin, 800 a 8 blocs. |
| Rune_OeilDivin | Mage | Lumière | Epic | 10 s, un oeil au-dessus de vous : ennemis a 25 blocs +20 % de degats subis ; toutes les 2 s, rayon sur l'ennemi le plus proche : 80 et aveugle 1 s. |
| Rune_FinEtCommencement | Mage | Temps | Unique | la Fin au point vise (20 blocs), le Commencement a vos pieds, 10 s, rayon 7 : ennemis pres de la Fin 3 % de PV max/s et ralentis ; allies pres du Commencement +3 % de PV/s et +2 % de mana/s ; a la fin, 400 a la Fin, allies purges. |
| Rune_Supercellule | Mage | Foudre | Legendaire | 20 s, un orage geant vous suit (rayon 18) : eclairs sur les ennemis de plus en plus serres (1 s puis 0,3 s), 90 et foudroyes ; toutes les 5 s, decharge : 200 a tous. |
| Rune_Murmure | Mage | Ténèbres | Epic | murmure a l'ennemi vise (20 blocs) : il passe d'ennemi en ennemi (6 blocs) toutes les 1,5 s, 6 au plus : 120 de tenebres et peur 2 s a chacun. |
| Rune_ChantEternel | Mage | Lumière | Unique | 15 s, allies a 15 blocs +1 % de PV/s ; un couplet toutes les 3 s, en boucle : purge et +8 % de PV, puis 150 aux ennemis a 10 blocs, puis +20 % de degats 3 s. |
| Rune_EchoDeLEternite | Mage | Temps | Legendaire | 20 s, une cloche sonne toutes les 4 s (20 blocs) : chaque ennemi resubit 40 % des PV perdus depuis le glas precedent (100 a 1 200) ; vos allies regagnent 40 % des PV perdus. |

### Runes des maisons nobles (2026-12-15, `maisons.py`)
Une par maison hors Empire Luo, toutes Epic, classes « all » mais réservées aux membres de la maison (`RuneManager.canUseRune` via `FamilyMovements`), apprises par le manuel `Eldanior_Mouvement_<Maison>_01` (`scripts/familles/gen_manuels_maisons.py`), jamais de butin ni de parchemin.

| Rune | Maison | Type | Rareté | Résumé |
|---|---|---|---|---|
| Rune_LameAuraCeleste | Runkandel | Combat | Epic | lame d'aura verticale qui file 20 blocs droit devant : 320 degats a chaque ennemi traverse, x2 contre les dragons, brulure 3 s. |
| Rune_EditCouronne | Eldanior | Lumière | Epic | decret royal a 10 blocs : ennemis 250 degats sacres et ralentis 3 s ; allies +20 % de degats et -20 % de degats subis 8 s. |
| Rune_OrbesSources | Zippel | Espace | Epic | 5 orbes arcaniques en orbite 12 s ; chacun fond sur un ennemi a 12 blocs (110 degats) et rend 3 % de mana. |
| Rune_TributMarquis | Valmontis | Combat | Epic | marque 5 ennemis a 14 blocs 10 s : vos coups sur eux +30 % et vous rendent 20 % des degats ; fin : eclat d'or de 200 degats. |
| Rune_VoileDeFer | Ironveil | Terre | Epic | 8 s : vous -50 %, allies a 6 blocs -30 % de degats subis ; chaque seconde, les ennemis a 3 blocs sont repousses (90 degats). |
| Rune_CriCentLames | Warbane | Combat | Epic | cri a 10 blocs : 200 degats, ennemis entraves 3 s ; vous +25 % de degats 8 s, +5 % par ennemi touche (+50 % max). |
| Rune_RempartDeGivre | Frostguard | Glace | Epic | mur de glace de 9 blocs de large et 3 de haut devant vous 10 s ; ennemis a 3 blocs du mur : 220 degats et geles 2 s. |
| Rune_FilsArcane | Spellweave | Spatial | Epic | lie 6 ennemis a 15 blocs 8 s : 25 degats / 0,5 s ; chacun de vos coups sur un ennemi lie se repercute a 40 % sur les autres. |
| Rune_LettreDeCredit | Goldcrest | Lumière | Epic | rend 40 % PV et mana a vous et aux allies a 10 blocs ; a rembourser 10 s plus tard (20 % PV) sauf si vous tuez un ennemi d'ici la. |
| Rune_RouteDeLaSoie | Silkroad | Air | Epic | route de vent de 24 blocs devant vous 8 s : allies dessus hate forte et -20 % de degats ; ennemis ralentis et 30 / 0,5 s. |

Ajouter un type : `rune_rules.json > types` (palette, mots-clés, teinte), `rune_icons.py > EMBLEMS` (embleme), puis ce fichier et `categories.md`.

## Couverture (existant / objectif)
| Type | Common 8–12 | Uncommon 6–8 | Rare 5–7 | Epic 4–5 | Unique 3–4 | Legendaire 2–3 | Divin 1–2 |
|---|---|---|---|---|---|---|---|
| Feu | 1 | 0 | 4 | 2 | 2 | 1 | 1 |
| Glace | 1 | 0 | 5 | 1 | 1 | 0 | 1 |
| Terre | 0 | 0 | 4 | 7 ✔ | 3 ✔ | 1 | 2 ✔ |
| Air | 1 | 0 | 1 | 1 | 1 | 0 | 1 |
| Foudre | 1 | 0 | 3 | 1 | 1 | 0 | 1 |
| Ténèbres | 2 | 0 | 6 | 6 | 5 | 0 | 1 |
| Lumière | 3 | 0 | 9 | 7 | 4 ✔ | 0 | 1 |
| Temps | 0 | 0 | 0 | 5 ✔ | 6 | 1 | 1 |
| Espace | 0 | 0 | 1 | 0 | 6 ✔ | 1 | 1 |
| Combat | 3 | 6 ✔ | 3 | 0 | 0 | 0 | 1 |
| Spatial | 1 | 0 | 0 | 5 ✔ | 4 ✔ | 2 ✔ | 1 |
| Dragonic | 0 | 0 | 0 | 0 | 0 | 1 | 1 |

Feuille de route des classes mages : `mage-roadmap.md`.

Priorités suggérées : Common et Uncommon de chaque type (socle de progression), puis Epic/Unique pour Temps, Espace, Spatial, Lumière.

## Techniques martiales (2026-12-19, corrige le 2026-12-20, docs/plan-magic-emperor.md, scripts/runes/familles/arts.py)

35 techniques actives et bascules de la VOIE MARTIALE (pas des techniques de famille ni de clan) : type Luo, les 8 classes
martiales, niveau du personnage requis (ArtsMartiaux.LEVELS), manuel Eldanior_Manuel_Luo_<Id> (Empire Luo > Arts Martiaux,
gen_voie_martiale_objets.py ARTS), rune dans Empire Luo > Runes. Quatre sortes : deplacement, epee, Ki, renforcement.
Retirees le 2026-12-20 (hors sujet) : Avatar du Demon de Sang, Transformation de l'Ancetre Dragon, Nid des Dragons Noirs.
Boite a outils : spells/Arts.java. Compile, assets verifies, NON vu en jeu.

| Rune | Sorte | Rarete | Niveau | Resume |
|---|---|---|---|---|
| Rune_GriffeDragonSpectral | Ki | Uncommon | niv. 40 | bond de 5 blocs sur l'ennemi vise, griffe : 130 degats + saignement 8 s ; x1,5 dans le dos. |
| Rune_EnvolDragonDemoniaque | déplacement | Rare | niv. 120 | bond en arc de 12 blocs vers le point vise, intouchable 0,6 s ; atterrissage : 80 degats a 3 blocs + ralenti. |
| Rune_HurlementDragonSpectral | Ki | Epic | niv. 260 | cone de 10 blocs : 250 degats qui ignorent l'armure + peur 2 s ; achève un monstre non-boss sous 12 % de PV. |
| Rune_DoigtDeLaMort | Ki | Rare | niv. 180 | trait instantane a 20 blocs : 260 degats qui ignorent armure et boucliers + esprit embrume. |
| Rune_OeilDuVide | Ki | Epic | niv. 300 | echange votre place avec une cible a 25 blocs (non boss) ; elle est exposee 5 s (+20 % de degats subis) et ralentie. |
| Rune_ToucherDevorant | Ki | Legendaire | niv. 600 | saisit une cible a 8 blocs 3 s : immobilisee, 30 % de mana et d'endurance voles, 6 % de PV max par seconde (900 max). |
| Rune_LamesDeSang | Ki | Uncommon | niv. 60 | coute 4 % de vos PV : 3 croissants de sang en eventail, 15 blocs, 60 degats chacun + saignement. |
| Rune_PaumeOmbreSanglante | Ki | Rare | niv. 140 | pas glisse + paume : 180 degats + saignement + Sang Inverse 8 s (les soins recus blessent de 50 % du soin). |
| Rune_OmbreDeSang | déplacement | Rare | niv. 100 | coute 5 % de vos PV : une ombre de sang court 40 blocs ; 12 s vous voyez les ennemis a 15 blocs d'elle ; relance : echange. |
| Rune_SangSauvage | renforcement | Epic | niv. 250 | bascule : +30 % de degats et +20 % de vitesse d'attaque, coute 1,5 % des PV par seconde ; s'eteint sous 20 % de PV. |
| Rune_MoissonDeSang | Ki | Epic | niv. 320 | consomme les saignements a 10 blocs : 80 degats par cumul (240 max), soigne de 50 % du total (30 % des PV max au plus). |
| Rune_GriffeDragonDevorant | Ki | Rare | niv. 160 | griffe montante a 3 blocs : 200 degats, la cible est tiree de 3 blocs vers vous et affaiblie. |
| Rune_PaumeDragonRevenant | Ki | Rare | niv. 180 | cone de 6 blocs : 200 degats + projetes ; 1 s plus tard le souffle revient : ramenes a 2 blocs, 100 degats + ralentis. |
| Rune_RugissementDragonRevenant | Ki | Epic | niv. 280 | rugissement a 8 blocs autour : 220 degats + projetes a 5 blocs + peur 1,5 s. |
| Rune_EcaillesDOr | renforcement | Epic | niv. 300 | 8 s : bouclier de 25 % de vos PV max ; tant qu'il tient, les projectiles ne vous touchent pas. |
| Rune_FlammeDoreeBruleCiel | Ki | Unique | niv. 450 | souffle de flamme doree canalise 2 s, cone de 12 blocs : 6 x 70 degats + brulure 4 s ; l'herbe brule puis repousse. |
| Rune_LamePerceBarriere | épée | Rare | niv. 150 | estoc en ruee de 6 blocs : 200 degats ; retire tous les boucliers et la peau de pierre de la cible. |
| Rune_FrappeBriseCiel | épée | Rare | niv. 200 | taille verticale qui fend le sol sur 10 blocs : 240 degats a chaque ennemi + armure brisee. |
| Rune_NeufFormesFleuve | épée | Epic | niv. 280 | 9 coups en 2,5 s sur la cible a 4 blocs : 8 x 35 puis la 9e forme, 220 degats qui ignorent la moitie de l'armure. |
| Rune_EnvolExplosif | épée | Epic | niv. 320 | tour sur soi puis estoc ascendant en ruee de 4 blocs : 300 degats ; interrompt une cible qui incante et la desarme 2 s. |
| Rune_SceauDeuxLunes | épée | Epic | niv. 350 | marque une cible a 12 blocs 6 s (120 degats) ; si un membre du groupe la frappe : figee 2 s + 250 degats. |
| Rune_LameVoute | épée | Unique | niv. 450 | garde 2 s : les degats recus sont annules et mis en reserve (800 max), puis coupe en ligne de 12 blocs : reserve x 1,5. |
| Rune_SceauEspace | épée | Legendaire | niv. 650 | lame plantee : zone de 10 blocs, ennemis figes 3 s, aucune ruee ni teleportation 8 s, puis 600 degats a ceux restes dedans. |
| Rune_PiedQilin | Ki | Rare | niv. 160 | coup de pied tournant saute puis pied retourne : 2 x 110 degats, le second projette a 5 blocs. |
| Rune_PoingQilin | Ki | Epic | niv. 300 | bond de 3 blocs puis poing au sol : 320 degats a 5 blocs + souleves + armure brisee ; etourdit 1,5 s sous 30 % de PV. |
| Rune_DoigtTonnerre | Ki | Uncommon | niv. 50 | eclair instantane a 20 blocs : 120 degats + vulnerable a la foudre 15 s. |
| Rune_BalayageDragonTempete | Ki | Rare | niv. 140 | tour complet sur soi : 180 degats a 5 blocs autour + projetes + ralentis. |
| Rune_EmbrasementPourpre | Ki | Rare | niv. 180 | boule d'eclair violette lancee a 20 blocs, explose a 3 blocs : 160 degats + ralenti. |
| Rune_FoudrePourpre | renforcement | Epic | niv. 200 | bascule : +20 % de degats, +25 % de vitesse, coups qui rendent vulnerable a la foudre ; 1,5 % des PV par seconde. |
| Rune_PhenixDevoreurCiel | Ki | Unique | niv. 450 | le corps devient eclair et file 15 blocs en ligne, intouchable : 450 degats a chaque ennemi traverse + vulnerable. |
| Rune_MainFantome | Ki | Rare | niv. 150 | main spectrale : cible a 12 blocs tiree a 2 blocs de vous, 120 degats + desarmee 1 s. |
| Rune_SceauVisageDemon | Ki | Unique | niv. 420 | cible a 15 blocs : 520 degats qui passent garde, esquive et boucliers + silence 3 s + esprit embrume x2. |
| Rune_PasMilleReflets | déplacement | Rare | niv. 120 | pas chasse de 6 blocs, 2 reflets restent 4 s et attirent les monstres ; votre prochain coup sous 3 s : +40 %. |
| Rune_VoileFleurs | déplacement | Epic | niv. 220 | zone de 8 blocs 8 s : allies +2 % de PV/s, saignement et poisons retires ; un ennemi qui entre est aveugle 2 s. |
| Rune_FormationQuatrePoints | renforcement | Epic | niv. 300 | seulement a 4 membres du groupe a 12 blocs : 15 s de +15 % de degats et -10 % de degats subis pour les quatre. |
