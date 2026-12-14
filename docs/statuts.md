# Effets de statut

Généré par `scripts/statuts/gen_statuts.py` depuis `scripts/statuts/conception.py` (ne pas éditer).

Malédictions : longues, gardées hors ligne, la purification ordinaire ne les lève pas. Effets de combat : courts,
cumulables, retirés par Sang Pur. Commande d'essai : `/es statut donner <id> [secondes] [cumuls] [joueur]`,
`/es statut retirer <id|tout> [joueur]`, `/es statut liste [joueur]`.

Passifs qui les contrent : Volonté de Fer, Âme Inflexible, Corps Endurci, Résilience, Regard du Défi, Renvoi
(et Échine Droite contre l'aura de dignité).

## Malédictions

| Id | Nom | Durée | Cumuls | Effet |
|---|---|---|---|---|
| `FAIBLESSE` | Malédiction de Faiblesse | 30 min | 3 | -10 % sur toutes les stats par cumul (3 au plus). |
| `FRAGILITE` | Malédiction de Fragilité | 20 min | 1 | +15 % de dégâts reçus. |
| `SANG_MAUDIT` | Sang Maudit | 20 min | 1 | Régénération de vie et soins des passifs -50 %. |
| `MANA_FELE` | Mana Fêlé | 20 min | 1 | Régénération de mana -50 %, les runes coûtent 25 % de mana en plus. |
| `SILENCE` | Malédiction du Silence | 1 min | 1 | Impossible de lancer une rune. |
| `OUBLI` | Malédiction de l'Oubli | 60 min | 1 | -30 % d'expérience gagnée. |
| `MALCHANCE` | Malédiction de Malchance | 30 min | 1 | Chance de critique, esquive automatique et chance de butin divisées par deux. |
| `FARDEAU` | Malédiction du Fardeau | 20 min | 1 | Vitesse et saut -20 %, l'endurance fond (2 % du maximum par seconde). |
| `SCEAU_MORT` | Sceau de Mort | 2 min | 1 | À la fin de la durée, dégâts égaux à 50 % de la vie maximale, sauf si le sceau a été levé avant. |
| `PESTE` | Peste | 10 min | 1 | Perd 0,5 % de sa vie maximale par seconde et contamine les joueurs à moins de 4 blocs. |
| `PILLARD` | Malédiction du Pillard | 60 min | 1 | À la mort, deux fois plus d'objets laissés dans le corps. |

## Effets de combat

| Id | Nom | Durée | Cumuls | Effet |
|---|---|---|---|---|
| `AFFAIBLI` | Affaibli | 15 s | 3 | -10 % de Force par cumul (3 au plus). |
| `RALENTI` | Ralenti | 10 s | 3 | -10 % de vitesse, de saut et d'esquive par cumul (3 au plus). |
| `EPUISE` | Épuisé | 15 s | 3 | -10 % d'endurance et de défense par cumul (3 au plus). |
| `EMBRUME` | Esprit Embrumé | 15 s | 3 | -10 % de mana maximal et de régénération de mana par cumul (3 au plus). |
| `ARMURE_BRISEE` | Armure Brisée | 12 s | 3 | +8 % de dégâts reçus par cumul (3 au plus). |
| `SAIGNEMENT` | Saignement | 8 s | 3 | Perd 1 % de sa vie maximale par seconde par cumul (3 au plus), soins -25 %. |
| `GEL` | Gel progressif | 6 s | 5 | -8 % de vitesse par cumul ; au 5e cumul, gelé 2 secondes. |
| `PEUR` | Peur | 4 s | 1 | Attaque impossible et vitesse -30 %. |
| `DESARME` | Désarmé | 3 s | 1 | L'attaque principale est bloquée. |
| `AVEUGLE` | Aveuglé | 6 s | 1 | La vue s'assombrit. |
| `EXPOSE` | Exposé | 10 s | 1 | +20 % de dégâts reçus de celui qui a posé l'effet. |
| `VULN_FEU` | Vulnérable au feu | 15 s | 1 | +25 % de dégâts de feu reçus. |
| `VULN_GLACE` | Vulnérable au froid | 15 s | 1 | +25 % de dégâts de glace reçus. |
| `VULN_FOUDRE` | Vulnérable à la foudre | 15 s | 1 | +25 % de dégâts de foudre reçus. |
