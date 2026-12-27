"""Consommables de cultivation (2026-12-20, docs/plan-magic-emperor.md § 9, « peux tu tous creer ? ») : pilules, herbes, tresors,
liquides, encens et talismans. Mecaniques reprises de l'oeuvre, jamais ses noms.

E(id, nom, qualite, forme, couleurs, motif, prix, effet, description, recette=None, butin=None)
- forme / couleurs / motif : dessin de l'icone et du modele 3D (scripts/butin/sprites.py, meme style que les butins de monstres).
- effet : True = consomme par le Java (skills/runes/spells/Elixirs.java, interaction Root_Elixir_Prendre), None = ingredient.
- recette : (atelier, onglet, categorie, quantite, [(ingredient, n)], secondes) pour scripts/ateliers/gen_recettes.py.
- butin : {table LootTableConfig: chance en %} (coffres : donjon, donjon commun, legendaire, defaut, boss de donjon).
- Effets en Java : buffs chiffres, retraits de statuts, bonus permanents des ginsengs, une pilule de percee par 24 h reelles,
  Purification de la Moelle une fois par semaine reelle. Un refus (deja pris, pas de cible...) ne consomme pas l'objet.
"""

PILL = ("ALCHIMIE", "Pilules", "Pilules martiales")
MIX = ("ALCHIMIE", "Pilules", "Poudres et encens")
F = "Ingredient_Flour"

ELIXIRS = []


def E(id, nom, q, forme, cols, motif, prix, effet, desc, recette=None, butin=None, anim="potion"):
    ELIXIRS.append(dict(id=id, nom=nom, q=q, forme=forme, cols=cols, motif=motif, prix=prix, effet=effet, desc=desc,
                        recette=recette, butin=butin or {}, anim=anim))


# ---------------------------------------------------------------- 9.4 herbes et racines (avant les pilules : leurs ingredients)
H = "Eldanior_Herbe_"
E(H + "Ginseng100", "Ginseng de 100 ans", "Rare", "root", ("#c8a26a", "#7a9a3a", "#ffe0a0"), "grain", 300, True,
  "Mangé cru : rend 20 % de la vie en 10 s. Ingrédient de pilules.", butin={"DUNGEON_COMMON_CHEST": 2.0, "DEFAULT": 1.0}, anim="food")
E(H + "Ginseng500", "Ginseng de 500 ans", "Epic", "root", ("#b8864a", "#5a8a2a", "#ffd070"), "grain", 1500, True,
  "Mangé cru : rend 35 % de la vie en 10 s et 10 % de l'endurance. Ingrédient de pilules.",
  butin={"DUNGEON_CHEST": 1.0, "DUNGEON_BOSS_CHEST": 3.0}, anim="food")
E(H + "Ginseng1000", "Ginseng millénaire", "Unique", "root", ("#e0b060", "#4a7a2a", "#fff0b0"), "veins", 9000, True,
  "Une fois par personnage : +2 % de vie maximale pour toujours. Ensuite : rend toute la vie.",
  butin={"LEGENDARY_CHEST": 2.0, "DUNGEON_BOSS_CHEST": 0.8}, anim="food")
E(H + "Ginseng10000", "Ginseng de dix mille ans", "Legendary", "root", ("#fff0c0", "#d4a030", "#ffffff"), "veins", 40000, True,
  "Une fois par personnage : +5 % de vie maximale et +5 % d'endurance maximale pour toujours. Ensuite : rend la vie, le mana "
  "et l'endurance.", butin={"LEGENDARY_CHEST": 0.4}, anim="food")
E(H + "LingzhiPourpre", "Lingzhi Pourpre", "Epic", "shell", ("#6a2a6a", "#a050a0", "#e0a0ff"), "rings", 2000, True,
  "Mangé cru : lève une malédiction au hasard (pas le Sceau de Mort).", butin={"DUNGEON_CHEST": 1.0, "DUNGEON_COMMON_CHEST": 0.5},
  anim="food")
E(H + "LotusNeiges", "Lotus des Neiges", "Epic", "flower", ("#e8f4ff", "#9ac8e8", "#ffffff"), "frost", 1800, True,
  "Mangé cru : insensible au Gel pendant 10 min. Ingrédient de la Pilule Yin.", butin={"DUNGEON_CHEST": 1.0, "DEFAULT": 0.3},
  anim="food")
E(H + "SangDeDragon", "Herbe Sang-de-Dragon", "Rare", "vine", ("#a01818", "#3a5a1a", "#ff6a3a"), "veins", 450, True,
  "Mangée crue : +15 % de dégâts élémentaires pendant 5 min. Ingrédient de pilules.",
  butin={"DUNGEON_COMMON_CHEST": 2.0, "DEFAULT": 1.0}, anim="food")
E(H + "FleurAutreRive", "Fleur de l'Autre Rive", "Unique", "flower", ("#c81a2a", "#2a0a10", "#ff8a8a"), "smoke", 6000, True,
  "Mangée crue : révèle pendant 60 s les ennemis invisibles autour de vous (24 blocs), mais coûte 10 % de votre vie.",
  butin={"LEGENDARY_CHEST": 1.0, "DUNGEON_BOSS_CHEST": 1.0}, anim="food")
E(H + "FruitEspritRouge", "Fruit de l'Esprit Rouge", "Rare", "heart", ("#d02030", "#6a1a20", "#ffb0a0"), "spots", 350, True,
  "Mangé cru : rend 50 % du mana.", butin={"DUNGEON_COMMON_CHEST": 2.0, "DEFAULT": 1.5}, anim="food")
E(H + "ChampignonYin", "Champignon Yin des Neuf Ombres", "Epic", "shell", ("#2a2a4a", "#5a4a8a", "#a0a0ff"), "void", 2200, True,
  "Mangé cru : invisible pendant 30 s, puis Esprit Embrumé.", butin={"DUNGEON_CHEST": 1.0}, anim="food")
E(H + "GraineLotusDore", "Graine de Lotus Doré", "Legendary", "seed", ("#e8b830", "#8a5a10", "#fff4a0"), "rings", 35000, True,
  "Avalée : le passif Corps du Tyran Impérial monte d'un rang (appris au premier rang si vous ne l'avez pas). Ingrédient de la Pilule "
  "de Purification de la Moelle.", butin={"LEGENDARY_CHEST": 0.3, "DUNGEON_BOSS_CHEST": 0.3}, anim="food")
E(H + "RacineBodhi", "Racine de jade Bodhi", "Legendary", "root", ("#6ad0a0", "#2a7a5a", "#d0fff0"), "veins", 15000, None,
  "Racine de jade d'un arbre millénaire. Ingrédient des grandes pilules.", butin={"LEGENDARY_CHEST": 0.6, "DUNGEON_BOSS_CHEST": 0.5})

# ---------------------------------------------------------------- 9.5 tresors de betes et mineraux
T = "Eldanior_Tresor_"
for i, (q, xp, prix, col, chance) in enumerate([("Common", 10, 20, "#8a7a6a", {"DEFAULT": 4.0, "DUNGEON_COMMON_CHEST": 4.0}),
                                                ("Uncommon", 40, 120, "#6a9a5a", {"DUNGEON_COMMON_CHEST": 3.0, "DUNGEON_CHEST": 2.0}),
                                                ("Rare", 120, 800, "#4a7ac8", {"DUNGEON_CHEST": 2.0, "DUNGEON_BOSS_CHEST": 3.0}),
                                                ("Epic", 300, 4000, "#9a4ac8", {"DUNGEON_BOSS_CHEST": 2.0, "LEGENDARY_CHEST": 2.0}),
                                                ("Legendary", 500, 20000, "#e8a020", {"LEGENDARY_CHEST": 1.0})], start=1):
    E(T + "NoyauBete_%d" % i, "Noyau de bête (%s)" % ["petit", "moyen", "grand", "ancien", "primordial"][i - 1], q, "core",
      (col, "#2a2024", "#ffffff"), "glow" if i > 3 else "cracks", prix, True,
      "Écrasé dans la main : +%d points d'expérience." % xp, butin=chance, anim="food")
E(T + "SangDragonOr", "Sang de Dragon d'Or", "Legendary", "vial", ("#e8b020", "#7a1a10", "#fff4a0"), "lava", 30000, None,
  "Sang doré d'un dragon ancien. Ingrédient de la Pilule du Phénix Renaissant.", butin={"LEGENDARY_CHEST": 0.4, "DUNGEON_BOSS_CHEST": 0.2})
E(T + "EcailleInversee", "Écaille Inversée", "Legendary", "scale", ("#d4a030", "#5a3a10", "#fff0b0"), "scales", 0, True,
  "Avalée : le passif Armure d'Écailles du Dragon monte d'un rang, appris au premier rang si besoin (trois écailles au plus par personnage). Invendable.",
  butin={"DUNGEON_BOSS_CHEST": 0.3}, anim="food")
E(T + "LaitPierre", "Lait de Pierre Spirituelle", "Epic", "vial", ("#f0f0e8", "#9a9a90", "#ffffff"), "frost", 2500, True,
  "Bu : rend tout le mana et toute l'endurance, retire Épuisé. Ingrédient de pilules.", butin={"DUNGEON_CHEST": 1.0})
for n, (nom, q, prix, col) in enumerate([("basse", "Common", 30, "#7a9ab0"), ("moyenne", "Rare", 300, "#4ac0e0"),
                                         ("haute", "Epic", 3000, "#a0f0ff")]):
    E(T + "PierreSpirituelle_" + ["Basse", "Moyenne", "Haute"][n], "Pierre spirituelle " + nom, q, "shard",
      (col, "#2a3a4a", "#ffffff"), "frost", prix, None, "Pierre chargée d'énergie spirituelle. Ingrédient de pilules.",
      butin={"DEFAULT": 3.0, "DUNGEON_COMMON_CHEST": 3.0} if n == 0 else {"DUNGEON_CHEST": 2.0, "DUNGEON_BOSS_CHEST": 2.0} if n == 1
      else {"DUNGEON_BOSS_CHEST": 1.0, "LEGENDARY_CHEST": 1.0})
for n, (nom, q, prix, col) in enumerate([("du serpent", "Rare", 800, "#40c060"), ("des eaux", "Epic", 4000, "#40a0ff"),
                                         ("du rapace", "Unique", 12000, "#c060ff"), ("céleste", "Legendary", 40000, "#ffe080")]):
    E(T + "Flamme_" + ["Rare", "Epique", "Unique", "Legendaire"][n], "Flamme spirituelle " + nom, q, "flame",
      (col, "#2a1a10", "#ffffff"), "glow", prix, None, "Flamme spirituelle captive, qui ne brûle pas la main. Ingrédient de pilules.",
      butin=[{"DUNGEON_CHEST": 1.0}, {"DUNGEON_BOSS_CHEST": 1.0}, {"LEGENDARY_CHEST": 0.8}, {"LEGENDARY_CHEST": 0.3}][n])

# ---------------------------------------------------------------- 9.1 a 9.3 pilules (atelier d'Alchimie, onglet Pilules)
P = "Eldanior_Pilule_"
FL = {k: T + "Flamme_" + k for k in ("Rare", "Epique", "Unique", "Legendaire")}
PS = {k: T + "PierreSpirituelle_" + k for k in ("Basse", "Moyenne", "Haute")}
E(P + "DragonYang", "Pilule du Dragon Yang", "Common", "pearl", ("#e84a2a", "#7a1a10", "#ffd0a0"), "lava", 50, True,
  "Avaler : rend 15 % de la vie en 5 s et 10 % du mana.",
  (*PILL, 2, [("Ingredient_Fire_Essence", 1), ("Plant_Petals_Blood", 2), (F, 1)], 8))
E(P + "SangAile", "Pilule du Sang Ailé", "Common", "pearl", ("#e86a8a", "#7a2a3a", "#ffe0e8"), "frost", 60, True,
  "Avaler : rend 30 % de l'endurance, saut +20 % pendant 60 s.",
  (*PILL, 2, [("Ingredient_Feathers_Red", 2), ("Ingredient_Lightning_Essence", 1), (F, 1)], 8))
E(P + "RetourYang", "Pilule du Retour du Yang", "Rare", "pearl", ("#f0a030", "#7a4a10", "#fff0c0"), "lava", 350, True,
  "Avaler : 3 % de la vie par seconde pendant 10 s ; s'arrête au premier coup reçu.",
  (*PILL, 2, [(H + "Ginseng100", 1), ("Ingredient_Life_Essence", 2), (F, 1)], 12))
E(P + "Yang", "Pilule Yang", "Rare", "pearl", ("#ff6a1a", "#8a2a0a", "#ffe08a"), "lava", 400, True,
  "Avaler : retire le Gel et Vulnérable au froid ; insensible au Gel et +20 % de dégâts élémentaires pendant 2 min.",
  (*PILL, 2, [("Ingredient_Fire_Essence", 2), (H + "SangDeDragon", 1), (F, 1)], 12))
E(P + "SangSauvage", "Pilule du Sang Sauvage", "Epic", "pearl", ("#a01020", "#3a0a10", "#ff6060"), "veins", 900, True,
  "Avaler : +15 % de dégâts et coups plus rapides pendant 30 s (compté en dégâts : +15 % de plus), puis Épuisé ×2.",
  (*PILL, 1, [(H + "SangDeDragon", 2), (FL["Rare"], 1), ("Plant_Petals_Blood", 2)], 16))
E(P + "EspritOriginel", "Pilule de l'Esprit Originel", "Epic", "pearl", ("#4a8ae8", "#1a2a6a", "#d0e8ff"), "frost", 1200, True,
  "Avaler : rend 60 % du mana, puis 2 % du mana par seconde pendant 30 s.",
  (*PILL, 1, [(H + "FruitEspritRouge", 2), (PS["Moyenne"], 1), (FL["Rare"], 1)], 16))
E(P + "RetourAme", "Pilule du Retour de l'Âme", "Epic", "pearl", ("#c0a0ff", "#4a2a8a", "#ffffff"), "smoke", 1500, True,
  "Avaler : retire Peur, Aveuglé, Esprit Embrumé, Silence et Oubli ; insensible à la Peur pendant 60 s.",
  (*PILL, 1, [(H + "LingzhiPourpre", 1), ("Ingredient_Void_Essence", 1), (FL["Epique"], 1)], 16))
E(P + "AtteinteCiel", "Pilule de l'Atteinte du Ciel", "Unique", "pearl", ("#f0e0a0", "#8a6a20", "#ffffff"), "glow", 6000, True,
  "Avaler : retire Désarmé, Armure Brisée, Saignement, Affaibli et Épuisé ; rend 40 % de la vie en 4 s ; +200 points d'expérience.",
  (*PILL, 1, [(H + "Ginseng500", 1), (H + "RacineBodhi", 1), (FL["Unique"], 1)], 20))
E(P + "AmeNaissante", "Pilule de l'Âme Naissante", "Legendary", "pearl", ("#ffffff", "#c0a0e0", "#ffffff"), "glow", 12000, True,
  "Avaler : lève toutes les malédictions, Sceau de Mort compris ; insensible aux malédictions pendant 10 min.",
  (*PILL, 1, [(H + "Ginseng1000", 1), (H + "RacineBodhi", 1), (FL["Legendaire"], 1)], 24))
E(P + "Fondation", "Pilule de Fondation", "Rare", "pearl", ("#a0c070", "#3a5a20", "#e8ffd0"), "grain", 500, True,
  "Pilule de percée (une par 24 h réelles ; la deuxième donne Mana Fêlé) : +2 % de l'expérience du niveau, pour les paliers "
  "Apprenti à Expert de la voie martiale.", (*PILL, 1, [(PS["Basse"], 3), (H + "Ginseng100", 1), (F, 1)], 16))
E(P + "TrempeOs", "Pilule de Trempe des Os", "Epic", "pearl", ("#e8e0d0", "#7a6a50", "#ffffff"), "cracks", 2000, True,
  "Pilule de percée (une par 24 h réelles) : +2 % de l'expérience du niveau, paliers Maître à Saint Martial ; insensible à la "
  "Peste pendant 10 min.", (*PILL, 1, [(PS["Moyenne"], 2), (H + "Ginseng500", 1), (FL["Epique"], 1)], 20))
E(P + "CondensationAme", "Pilule de Condensation de l'Âme", "Unique", "pearl", ("#a0e0ff", "#2a4a8a", "#ffffff"), "glow", 8000, True,
  "Pilule de percée (une par 24 h réelles) : +2 % de l'expérience du niveau, paliers Maître Suprême et Dieu Martial.",
  (*PILL, 1, [(PS["Haute"], 2), (H + "Ginseng1000", 1), (FL["Unique"], 1)], 24))
E(P + "Yin", "Pilule Yin", "Rare", "pearl", ("#6ac0f0", "#1a3a6a", "#e0f8ff"), "frost", 400, True,
  "Avaler : retire Vulnérable au feu ; -30 % de dégâts de feu reçus pendant 3 min ; rend 10 % de la vie.",
  (*PILL, 2, [(H + "LotusNeiges", 1), ("Ingredient_Ice_Essence", 1), (F, 1)], 12))
E(P + "Dissimulation", "Pilule de Dissimulation du Souffle", "Epic", "pearl", ("#4a4a5a", "#1a1a24", "#a0a0b0"), "smoke", 2500, True,
  "Avaler : pendant 30 min, votre aura n'impose plus de posture de soumission ; s'arrête si vous lancez une technique Unique "
  "ou Légendaire.", (*PILL, 1, [(H + "ChampignonYin", 1), ("Ingredient_Void_Essence", 1), (F, 1)], 16))
E(P + "EveilMeridiens", "Pilule d'Éveil des Méridiens", "Epic", "pearl", ("#40e0c0", "#0a5a4a", "#d0fff4"), "veins", 1800, True,
  "Avaler : vos techniques et runes coûtent 15 % de mana en moins pendant 10 min.",
  (*PILL, 1, [(H + "Ginseng100", 1), (H + "FruitEspritRouge", 1)], 16))
E(P + "SangDragon", "Pilule du Sang de Dragon", "Unique", "pearl", ("#c01010", "#4a0a0a", "#ffb040"), "lava", 7000, True,
  "Avaler : +15 % de vie maximale et +10 % de dégâts pendant 10 min.",
  (*PILL, 1, [(H + "SangDeDragon", 2), (H + "Ginseng500", 1), (FL["Rare"], 1)], 20))
E(P + "PurificationMoelle", "Pilule de Purification de la Moelle", "Legendary", "pearl", ("#f8f8f0", "#a0a090", "#ffffff"), "frost",
  30000, True, "Avaler : rend tous vos points de caractéristiques et de talents (une fois par semaine réelle).",
  (*PILL, 1, [(T + "LaitPierre", 1), (H + "RacineBodhi", 1), (H + "GraineLotusDore", 1)], 30))
E(P + "PhenixRenaissant", "Pilule du Phénix Renaissant", "Legendary", "pearl", ("#ff8a1a", "#a01a0a", "#fff0a0"), "lava", 25000, True,
  "Avaler : pendant 1 h, votre prochaine mort est évitée : vous vous relevez sur place avec 30 % de vie (pas en duel ni en faille).",
  (*PILL, 1, [(H + "FleurAutreRive", 1), (T + "SangDragonOr", 1), (FL["Legendaire"], 1)], 30))

# ---------------------------------------------------------------- 9.6 liquides, encens, talismans, objets lances
X = "Eldanior_Elixir_"
E(X + "RoseeLune", "Rosée de Lune", "Rare", "tear", ("#c0d8ff", "#4a5a8a", "#ffffff"), "frost", 300, True,
  "Bue : la méditation martiale rapporte 1,5 fois plus pendant 10 min.", butin={"DUNGEON_COMMON_CHEST": 1.5, "DEFAULT": 1.0})
E(X + "VinCentFruits", "Vin des Cent Fruits", "Rare", "bottle", ("#8a1a3a", "#4a2a10", "#ffb0c0"), "grain", 250, True,
  "Bu : +10 % de Force pendant 10 min, mais -10 % de chance de critique (ivresse).",
  ("CUISINE", "Cuisine", "Plats préparés", 1, [("Plant_Fruit_Berries_Red", 4), ("Plant_Fruit_Apple", 2), ("Ingredient_Tree_Sap", 1)], 20))
E(X + "EncensApaisant", "Encens Apaise-l'Esprit", "Common", "wick", ("#c0a070", "#5a3a20", "#fff0d0"), "smoke", 80, True,
  "Allumé et posé à vos pieds : 10 min, la méditation martiale des joueurs à 4 blocs rapporte 1,5 fois plus.",
  (*MIX, 2, [("Ingredient_Tree_Sap", 1), ("Plant_Petals_White", 2)], 8), anim="item")
E(X + "EncensLotus", "Encens du Lotus", "Rare", "wick", ("#e0c0f0", "#6a3a7a", "#ffffff"), "smoke", 600, True,
  "Allumé et posé à vos pieds : 10 min, la méditation martiale des joueurs à 4 blocs rapporte 2 fois plus.",
  (*MIX, 2, [("Ingredient_Tree_Sap", 1), (H + "LotusNeiges", 1)], 12), anim="item")
E(X + "TalismanGarde", "Talisman de Garde", "Rare", "talisman", ("#e8d080", "#8a2a1a", "#ffffff"), "cracks", 500, True,
  "Brûlé : pendant 5 min, le premier coup reçu est absorbé jusqu'à 15 % de votre vie maximale.",
  ("ARCANES", "Arcanes", "Totems", 2, [("Ingredient_Rune_Shard", 1), ("Ingredient_Fibre", 2), (PS["Basse"], 1)], 10), anim="item")
E(X + "JadeFuite", "Jade de Fuite", "Epic", "seal", ("#40c080", "#0a4a2a", "#d0ffe8"), "metal", 3000, True,
  "Brisé : 3 s de concentration (un coup reçu l'interrompt, le jade est perdu), puis vous êtes ramené à votre Cercle d'Ancrage, "
  "sinon au point d'apparition.", butin={"DUNGEON_CHEST": 1.0, "DUNGEON_BOSS_CHEST": 1.0}, anim="item")
E(X + "PoudreCinqVenins", "Poudre des Cinq Venins", "Rare", "powder", ("#5a8a2a", "#2a3a10", "#c0ff60"), "spots", 600, True,
  "Lancée au point visé (12 blocs) : nuage de 3 blocs pendant 8 s, Ralenti ×3 et poison.",
  (*MIX, 2, [("Ingredient_Sac_Venom", 2), ("Ingredient_Powder_Boom", 1)], 10), anim="item")
E(X + "SouffleDragon", "Pilule du Souffle du Dragon", "Legendary", "ember", ("#ff6a1a", "#e8b020", "#fff0a0"), "lava", 0, True,
  "Lancée au point visé (16 blocs) : explosion de 8 blocs, 900 dégâts de feu et brûlure 5 s ; l'herbe brûlée repousse. Invendable.",
  butin={"DUNGEON_BOSS_CHEST": 0.2, "LEGENDARY_CHEST": 0.2}, anim="item")
E(X + "VerSerment", "Ver du Serment", "Unique", "larva", ("#e0d0a0", "#7a3a1a", "#ffffff"), "rings", 25000, True,
  "Sur un PNJ humanoïde (pas un boss) sous 20 % de vie, à 6 blocs : il cesse le combat et devient votre garde lié pendant "
  "30 min. Jamais sur un joueur.", butin={"LEGENDARY_CHEST": 0.5}, anim="item")

ANIMS = {"potion": "Potion_Template", "food": "Potion_Template", "item": "Potion_Template"}
