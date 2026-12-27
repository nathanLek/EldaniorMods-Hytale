"""Runes propres des lignees du Dompteur (2026-12-15), rangees sous le Marchand : une par lignee du palier 2, une Legendaire
par classe Legendaire (paliers 2 et 3). Toutes sont des INVOCATIONS de betes (demande de l'utilisateur) :
- betes au sol : vrais PNJ allies (roles Server/NPC/Roles/Eldanior/Summons/Eldanior_Summon_*, pilotes par Kit.Pack /
  SummonPack) ; les degats annonces sont des frappes commandees par la rune (Kit.Pack.strike), l'attaque vanilla s'y ajoute ;
- betes volantes (faucon, wyverne) : modeles deplaces par le code (Kit.Beasts).
Les durees depassent la colonne « duree persistante » de rarity-balance.md : exception des invocations (comme la Meute
Spectrale, Rare 15 s)."""
from common import R, SAFE

CLS = "merchant, dragon"
FAM = "Dompteur"

SUM = " Les bêtes invoquées épargnent votre groupe, votre guilde et votre famille, et se dissipent si elles tombent."

RUNES = [
    # ------------------------------------------------------------------ Communes
    R("Rune_Curee", "Rune de la Curée", "Combat", "Common", ["maitre_chien"], "cri", "Curee",
      "invoque deux chiens de chasse (120 PV) pour 6 s, lances sur l'ennemi vise (20 blocs) : 8 par morsure chaque seconde.",
      "Rune commune de combat (Marchand, Dragon), rune du Maître-Chien. Vous sifflez deux chiens de chasse (120 PV) pour 6 s : ils se jettent sur l'ennemi visé (20 blocs), puis sur les plus proches, et mordent chacun chaque seconde (8 dégâts)." + SUM,
      "Un collier de cuir clouté, la boucle usée.", ("Damage", "Duration", "Melee"), bal=(1, 2, 2, 0, 0, 0, 1, 2, 0, 0)),
    R("Rune_SerresAveuglantes", "Rune des Serres Aveuglantes", "Combat", "Common", ["fauconnier"], "cri", "Serres",
      "invoque un faucon pour 6 s : il pique toutes les 2 s sur l'ennemi le plus proche (20 blocs), 20 ; le premier pique aveugle 2 s.",
      "Rune commune de combat (Marchand, Dragon), rune du Fauconnier. Vous lancez votre faucon pour 6 s : toutes les 2 s, il pique sur l'ennemi le plus proche (20 blocs) et le lacère (20 dégâts) ; sa première proie reste aveuglée 2 s.",
      "Une serre de rapace dessinée à l'encre brune.", ("Damage", "Duration"), bal=(1, 3, 2, 0, 1, 0, 1, 1, 0, 0), cible="soi"),
    R("Rune_DestrierDeGuerre", "Rune du Destrier de Guerre", "Combat", "Common", ["chevaucheur"], "cri", "Destrier",
      "invoque un destrier de guerre (200 PV) pour 6 s : il rue a son arrivee (40, renverses a 3 blocs devant vous) puis frappe 10 chaque seconde.",
      "Rune commune de combat (Marchand, Dragon), rune du Chevaucheur. Un destrier de guerre (200 PV) surgit devant vous pour 6 s : il rue en arrivant (40 dégâts aux ennemis à 3 blocs, renversés), puis se bat à vos côtés et frappe chaque seconde (10 dégâts)." + SUM,
      "Un fer à cheval cloué au plat de la couverture.", ("Damage", "Melee", "Physical"), bal=(1, 1, 2, 0, 1, 1, 1, 1, 0, 0)),
    # ------------------------------------------------------------------ Rares
    R("Rune_FluteDuCharmeur", "Rune de la Flûte du Charmeur", "Combat", "Rare", ["charmeur_de_serpents"], "benir", "Flute",
      "invoque trois cobras (90 PV) pour 10 s : 15 par morsure chaque seconde et poison 2 s (8 toutes les 0,5 s).",
      "Rune rare de combat (Marchand, Dragon), rune du Charmeur de Serpents. Votre flûte fait sortir trois cobras du sol (90 PV) pour 10 s : ils chassent les ennemis à 15 blocs, mordent chaque seconde (15 dégâts) et empoisonnent 2 s (8 toutes les 0,5 s)." + SUM,
      "Une flûte de roseau, des écailles peintes autour des trous.", ("Damage", "Poison", "Duration"), bal=(2, 2, 3, 0, 0, 0, 2, 3, 0, 1), cible="soi"),
    R("Rune_EtreinteDeLOurs", "Rune de l'Étreinte de l'Ours", "Combat", "Rare", ["dresseur_d_ours"], "masse", "EtreinteOurs",
      "invoque un grizzly (400 PV) pres de l'ennemi vise (20 blocs) pour 10 s : il s'abat (150 a 4 blocs, etourdis 1,5 s) puis frappe 35 chaque seconde.",
      "Rune rare de combat (Marchand, Dragon), rune du Dresseur d'Ours. Votre grizzly (400 PV) s'abat près de l'ennemi visé (20 blocs) pour 10 s : 150 dégâts aux ennemis à 4 blocs, étourdis 1,5 s ; il se bat ensuite et frappe chaque seconde (35 dégâts)." + SUM,
      "Une empreinte de patte d'ours, plus large que la page.", ("Damage", "Aoe", "Melee"), bal=(2, 2, 3, 0, 2, 1, 2, 1, 0, 1)),
    R("Rune_FauvesDeLArene", "Rune des Fauves de l'Arène", "Combat", "Rare", ["belluaire"], "cri", "Fauves",
      "invoque deux tigres a dents de sabre (250 PV) pour 10 s : a leur arrivee, peur 1,5 s a 5 blocs ; 25 par coup de griffe chaque seconde.",
      "Rune rare de combat (Marchand, Dragon), rune du Belluaire. Vous ouvrez la cage : deux tigres à dents de sabre (250 PV) bondissent devant vous pour 10 s ; leur rugissement fait fuir 1,5 s les ennemis à 5 blocs, puis ils griffent chaque seconde (25 dégâts)." + SUM,
      "Un billet d'entrée de l'arène, déchiré au coin.", ("Damage", "Melee", "Duration"), bal=(2, 2, 3, 0, 2, 0, 2, 2, 0, 1)),
    # ------------------------------------------------------------------ Epiques
    R("Rune_HurlementDuNord", "Rune du Hurlement du Nord", "Combat", "Epic", ["seigneur_des_loups"], "cri", "HurlementNord",
      "hurlement : peur 2 s a 8 blocs ; invoque quatre loups blancs (180 PV) pour 12 s : 30 par morsure chaque seconde, proie ralentie.",
      "Rune épique de combat (Marchand, Dragon), rune du Seigneur des Loups. Vous hurlez : les ennemis à 8 blocs ont peur 2 s, et quatre loups blancs du nord (180 PV) répondent à l'appel pour 12 s : ils chassent les ennemis à 20 blocs et mordent chaque seconde (30 dégâts), la proie ralentie." + SUM,
      "Une touffe de poils blancs prise dans la reliure.", ("Damage", "Duration", "Melee"), bal=(3, 3, 3, 0, 2, 0, 3, 3, 0, 1), cible="zone"),
    R("Rune_TotemsBestiaux", "Rune des Totems Bestiaux", "Combat", "Epic", ["metamorphe"], "cri", "FormeBestiale",
      "invoque un ours (300 PV) et un loup (180 PV) pour 12 s, un faucon tournoie au-dessus de vous ; tant que chacun vit : ours +20 % de resistance, loup hate, faucon +15 % de degats ; betes 40 par coup.",
      "Rune épique de combat (Marchand, Dragon), rune du Métamorphe. Vous appelez vos trois formes : un ours (300 PV) et un loup (180 PV) combattent 12 s à vos côtés (40 dégâts par coup, chaque seconde) et un faucon tournoie au-dessus de vous. Tant que chaque bête vit, vous portez son aspect : ours, 20 % de résistance ; loup, hâte ; faucon, 15 % de dégâts." + SUM,
      "Une page griffée de part en part, trois marques différentes.", ("Buff", "Damage", "Melee", "Duration"), bal=(3, 1, 3, 1, 0, 2, 2, 3, 0, 2), cible="soi"),
    # ------------------------------------------------------------------ Uniques
    R("Rune_WyverneDeGuerre", "Rune de la Wyverne de Guerre", "Dragonic", "Unique", ["chevaucheur_de_wyverne"], "lance", "PiqueWyverne",
      "invoque une wyverne pour 15 s : toutes les 2 s elle crache le feu sur l'ennemi le plus proche (25 blocs), 120 a 3 blocs ; a la fin, pique : 350 a 6 blocs, etourdis 1,5 s.",
      "Rune unique dragonique (Marchand, Dragon), rune du Chevaucheur de Wyverne. Votre wyverne vous rejoint pour 15 s : elle tournoie au-dessus du combat et, toutes les 2 s, crache le feu sur l'ennemi le plus proche (25 blocs) : 120 dégâts à 3 blocs. Avant de repartir, elle pique sur sa dernière proie : 350 dégâts à 6 blocs, étourdis 1,5 s." + SAFE,
      "Une écaille de wyverne glissée comme marque-page.", ("Damage", "Aoe", "Elemental", "Duration"), bal=(3, 3, 3, 0, 2, 0, 3, 2, 0, 1), cible="soi"),
    R("Rune_SanctuaireDesBetes", "Rune du Sanctuaire des Bêtes", "Lumiere", "Unique", ["gardien_des_betes_sacrees"], "benir", "SanctuaireBetes",
      "invoque un cerf sacre (600 PV) pour 15 s : allies a 10 blocs de lui +25 % de resistance et +2 % de PV/s ; ennemis a 4 blocs repousses (80, toutes les 2 s) ; il frappe 50 chaque seconde.",
      "Rune unique de lumière (Marchand, Dragon), rune du Gardien des Bêtes Sacrées. Un cerf sacré (600 PV) apparaît à vos côtés pour 15 s : vos alliés à 10 blocs de lui (vous compris) gagnent 25 % de résistance et 2 % de PV par seconde ; les ennemis qui l'approchent à 4 blocs sont repoussés (80 dégâts, toutes les 2 s), et il frappe chaque seconde (50 dégâts)." + SUM,
      "Un bois de cerf couvert de mousse, posé en travers.", ("Buff", "Heal", "Damage"), bal=(1, 2, 3, 0, 1, 3, 3, 2, 0, 0), cible="soi"),
    # ------------------------------------------------------------------ Legendaires (palier 2)
    R("Rune_ArmeeSauvage", "Rune de l'Armée Sauvage", "Combat", "Legendaire", ["roi_des_betes"], "cri", "ArmeeSauvage",
      "rugissement : peur 3 s a 12 blocs ; invoque six betes pour 20 s (deux loups, deux tigres, un ours, un crocodile) : 60 par coup chaque seconde (ours 100).",
      "Rune légendaire de combat (Marchand, Dragon), rune du Roi des Bêtes. D'un rugissement, vous terrorisez les ennemis à 12 blocs (peur 3 s) et levez une armée sauvage pour 20 s : deux loups blancs, deux tigres à dents de sabre, un ours et un crocodile chassent les ennemis à 25 blocs et frappent chaque seconde (60 dégâts, 100 pour l'ours)." + SUM,
      "Une couronne de bois de cerf et de crocs.", ("Damage", "Duration", "Melee", "Aoe"), bal=(3, 3, 3, 0, 3, 1, 3, 3, 0, 1), cible="zone"),
    # ------------------------------------------------------------------ Legendaires (palier 3)
    R("Rune_RegneSauvage", "Rune du Règne Sauvage", "Air", "Legendaire", ["empereur_sauvage"], "cri", "RegneSauvage",
      "invoque pour 25 s un ours, un crocodile et un tigre (500 PV) et un faucon : 90 par coup chaque seconde ; l'ours etourdit (1 s, un coup sur trois), le crocodile immobilise (1 s), le faucon aveugle (2 s, toutes les 3 s).",
      "Rune légendaire d'air (Marchand, Dragon), rune de l'Empereur Sauvage. Les forêts, les mers et les cieux répondent pour 25 s : un ours, un crocodile et un tigre (500 PV chacun) frappent chaque seconde (90 dégâts) — l'ours étourdit 1 s un coup sur trois, le crocodile immobilise 1 s sa proie — et un faucon pique toutes les 3 s sur l'ennemi le plus proche (90 dégâts, aveuglé 2 s)." + SUM,
      "Trois sceaux : une plume, un croc, une écaille.", ("Damage", "Duration", "Melee"), bal=(3, 3, 3, 0, 3, 1, 3, 3, 0, 1), cible="soi"),
    R("Rune_CriniereDeLAube", "Rune de la Crinière de l'Aube", "Lumiere", "Legendaire", ["lion_de_l_aube"], "cri", "CriniereAube",
      "invoque le Lion de l'Aube (800 PV) pour 20 s : rugissement a l'arrivee, 400 et peur 4 s a 15 blocs ; tant qu'il vit, allies a 15 blocs +30 % de degats ; il frappe 120 chaque seconde (eclat de lumiere a 3 blocs).",
      "Rune légendaire de lumière (Marchand, Dragon), rune du Lion de l'Aube. Le Lion de l'Aube (800 PV) surgit dans un éclat de lumière pour 20 s : son rugissement inflige 400 dégâts aux ennemis à 15 blocs et les fait fuir 4 s ; tant qu'il vit, vos alliés à 15 blocs de lui (vous compris) gagnent 30 % de dégâts, et chacun de ses coups (120 dégâts, chaque seconde) éclate de lumière à 3 blocs." + SUM,
      "Un soleil levant dont les rayons sont une crinière.", ("Damage", "Buff", "Aoe", "Elemental"), bal=(3, 3, 3, 0, 3, 1, 3, 2, 0, 0), cible="soi"),
    R("Rune_CoeurDuMonde", "Rune du Cœur du Monde", "Terre", "Legendaire", ["coeur_de_la_nature"], "baton_long", "CoeurMonde",
      "invoque deux cerfs sacres (500 PV) pour 20 s ; battement toutes les 2 s : allies a 20 blocs +8 % de PV (+4 % de plus a 6 blocs d'un cerf), ennemis a 20 blocs 40 et enracines 1 s ; une fois, vous echappez a la mort (40 % de PV).",
      "Rune légendaire de terre (Marchand, Dragon), rune du Cœur de la Nature. Deux cerfs sacrés (500 PV) naissent des racines pour 20 s et le monde bat avec vous : toutes les 2 s, vos alliés à 20 blocs (vous compris) regagnent 8 % de leurs PV, 4 % de plus près d'un cerf, et les racines saisissent les ennemis à 20 blocs (40 dégâts, enracinés 1 s) ; une fois pendant la durée, un coup mortel vous laisse à 40 % de PV." + SUM,
      "Un cœur de bois veiné de racines, qui semble battre.", ("Heal", "Damage", "Duration", "Aoe"), bal=(2, 3, 3, 0, 2, 3, 3, 2, 0, 0), cible="soi"),
]

DIVINES = {"lien_primordial": ["Rune_EveilYggdrasil"], "avatar_sauvage": ["Rune_ReveilGaia"]}
