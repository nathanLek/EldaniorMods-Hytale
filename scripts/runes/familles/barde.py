"""Runes propres des lignees du Barde (2026-12-15), rangees sous le Mage : une par lignee du palier 2, une Legendaire par
classe Legendaire (paliers 2 et 3). Chants de soutien, de controle et de guerre."""
from common import R, SAFE

CLS = "mage, dragon"
FAM = "Barde"

RUNES = [
    # ------------------------------------------------------------------ Communes
    R("Rune_RefrainDuVoyageur", "Rune du Refrain du Voyageur", "Lumiere", "Common", ["menestrel"], "benir", "Refrain",
      "vous et vos allies a 10 blocs : +8 % de mana, +5 % de PV et hate 3 s.",
      "Rune commune de lumière (Mage, Dragon), rune du Ménestrel. Vous entonnez le refrain du voyageur : vous et vos alliés à 10 blocs regagnez 8 % de mana et 5 % de PV, et gagnez la hâte pendant 3 s.",
      "Une portée de musique griffonnée au dos d'une carte de route.", ("Heal", "Buff"), bal=(0, 2, 1, 1, 0, 1, 2, 1, 0, 0), cible="allie"),
    R("Rune_DaguesDeFoire", "Rune des Dagues de Foire", "Combat", "Common", ["jongleur"], "lancer", "DaguesFoire",
      "trois dagues lancees vers les trois ennemis les plus proches (12 blocs) : 30 chacune.",
      "Rune commune de combat (Mage, Dragon), rune du Jongleur. Vous lancez trois dagues en jonglant : chacune file vers l'un des trois ennemis les plus proches (12 blocs), 30 dégâts.",
      "Trois dagues dessinées en l'air, en cercle.", ("Damage", "Projectile"), bal=(1, 2, 0, 0, 0, 0, 2, 1, 0, 0)),
    R("Rune_RecitHeroique", "Rune du Récit Héroïque", "Combat", "Common", ["conteur"], "livre", "RecitHeroique",
      "vous et vos allies a 10 blocs : +10 % de degats et +10 % de resistance 5 s.",
      "Rune commune de combat (Mage, Dragon), rune du Conteur. Vous racontez la bataille avant qu'elle n'ait lieu : vous et vos alliés à 10 blocs gagnez 10 % de dégâts et 10 % de résistance pendant 5 s.",
      "Une enluminure de héros, le visage laissé en blanc.", ("Buff", "Duration"), bal=(0, 2, 2, 0, 0, 1, 2, 1, 0, 0), cible="allie"),
    # ------------------------------------------------------------------ Rares
    R("Rune_SagaDeGuerre", "Rune de la Saga de Guerre", "Combat", "Rare", ["skalde"], "cri", "SagaGuerre",
      "cri de saga : 60 aux ennemis a 5 blocs ; vous et vos allies a 12 blocs : +20 % de degats et hate 6 s.",
      "Rune rare de combat (Mage, Dragon), rune du Skalde. Vous hurlez la saga des anciens : les ennemis à 5 blocs subissent 60 dégâts, et vous et vos alliés à 12 blocs gagnez 20 % de dégâts et la hâte pendant 6 s." + SAFE,
      "Un drakkar gravé au couteau sur la couverture.", ("Buff", "Damage", "Aoe"), bal=(1, 2, 2, 1, 0, 0, 3, 1, 0, 0), cible="allie"),
    R("Rune_Accelerando", "Rune de l'Accelerando", "Temps", "Rare", ["virtuose"], "livre", "Accelerando",
      "tempo : vous et vos allies a 10 blocs hate 6 s ; ennemis a 10 blocs ralentis 4 s.",
      "Rune rare de temps (Mage, Dragon), rune du Virtuose. Vous pressez le tempo : vous et vos alliés à 10 blocs gagnez la hâte pendant 6 s, et les ennemis à 10 blocs, hors mesure, restent ralentis 4 s." + SAFE,
      "Une portée où les notes se resserrent jusqu'à se toucher.", ("Buff", "Duration", "Aoe"), bal=(0, 2, 2, 2, 2, 0, 3, 1, 0, 1), cible="zone"),
    R("Rune_Serenade", "Rune de la Sérénade", "Combat", "Rare", ["charmeur"], "benir", "Serenade",
      "l'ennemi vise (15 blocs) est charme 5 s : il vous oublie et s'en prend a son voisin le plus proche.",
      "Rune rare de combat (Mage, Dragon), rune du Charmeur. Vous chantez une sérénade à l'ennemi visé (15 blocs) : charmé pendant 5 s, il vous oublie et s'en prend à son voisin le plus proche, qui le lui rend bien.",
      "Une rose séchée entre deux couplets.", ("Duration",), bal=(0, 2, 2, 0, 3, 1, 1, 1, 0, 2)),
    # ------------------------------------------------------------------ Epiques
    R("Rune_NoteBrisante", "Rune de la Note Brisante", "Air", "Epic", ["maitre_chanteur"], "livre_onde", "NoteBrisante",
      "note de pouvoir en cone sur 15 blocs : 350, etourdis 1 s, +25 % de degats subis 6 s.",
      "Rune épique d'air (Mage, Dragon), rune du Maître Chanteur. Vous lancez une seule note, si pure qu'elle brise l'acier : en cône sur 15 blocs devant vous, 350 dégâts, étourdis 1 s, et les ennemis touchés subissent 25 % de dégâts en plus pendant 6 s." + SAFE,
      "Une note unique, fendue en deux.", ("Damage", "Aoe", "Elemental"), bal=(3, 3, 2, 0, 2, 0, 3, 1, 0, 1), cible="zone"),
    R("Rune_BalletDesLames", "Rune du Ballet des Lames", "Air", "Epic", ["danseur_de_guerre"], "dagues_tour", "BalletLames",
      "8 s : toutes les 0,5 s, tourbillon de lames a 4 blocs (40) ; hate et -30 % de degats subis.",
      "Rune épique d'air (Mage, Dragon), rune du Danseur de Guerre. Vous dansez pendant 8 s : toutes les 0,5 s, vos lames tourbillonnent autour de vous (40 dégâts aux ennemis à 4 blocs) ; vous gagnez la hâte et chaque pas esquive en partie les coups (30 % de dégâts subis en moins)." + SAFE,
      "Une page couverte de pas de danse, comme une partition.", ("Damage", "Aoe", "Buff", "Melee", "Duration"), bal=(3, 1, 3, 2, 0, 2, 2, 3, 0, 1), cible="soi"),
    # ------------------------------------------------------------------ Uniques
    R("Rune_ChantDesHeros", "Rune du Chant des Héros", "Lumiere", "Unique", ["aede"], "benir", "ChantHeros",
      "15 s : vous et vos allies a 15 blocs +25 % de degats et +20 % de resistance ; toutes les 3 s, l'allie le plus blesse regagne 15 % de PV.",
      "Rune unique de lumière (Mage, Dragon), rune de l'Aède. La muse chante par votre bouche pendant 15 s : vous et vos alliés à 15 blocs gagnez 25 % de dégâts et 20 % de résistance, et toutes les 3 s, l'allié le plus blessé regagne 15 % de ses PV.",
      "Une lyre, une couronne de laurier posée dessus.", ("Buff", "Heal", "Duration"), bal=(0, 2, 3, 0, 0, 3, 3, 2, 0, 0), cible="allie"),
    R("Rune_Complainte", "Rune de la Complainte des Enfers", "Tenebres", "Unique", ["voix_des_enfers"], "livre", "Complainte",
      "12 s, 12 blocs autour de vous : ennemis -2 % de PV max par seconde (80 au plus), ralentis ; une ame arrachee a chaque mort : vous +5 % de PV, 150 a 4 blocs.",
      "Rune unique de ténèbres (Mage, Dragon), rune de la Voix des Enfers. Pendant 12 s, votre complainte arrache les âmes à 12 blocs : les ennemis perdent 2 % de leurs PV max par seconde (80 au plus) et restent ralentis ; quand l'un d'eux meurt, son âme vous rend 5 % de PV et éclate : 150 dégâts à 4 blocs." + SAFE,
      "Une partition écrite à l'encre noire sur du papier noir.", ("Damage", "Duration", "Aoe", "Heal"), bal=(3, 2, 3, 0, 1, 1, 3, 3, 0, 1), cible="soi"),
    # ------------------------------------------------------------------ Legendaires (palier 2)
    R("Rune_RenommeeLegendaire", "Rune de la Renommée Légendaire", "Combat", "Legendaire", ["barde_legendaire"], "cri", "Renommee",
      "votre nom resonne a 20 blocs : ennemis 300 et peur 4 s ; vous et vos allies +30 % de degats, +20 % de resistance et hate 15 s.",
      "Rune légendaire de combat (Mage, Dragon), rune du Barde Légendaire. Vous déclamez votre propre nom : à 20 blocs, les ennemis subissent 300 dégâts et fuient 4 s, et vous et vos alliés gagnez 30 % de dégâts, 20 % de résistance et la hâte pendant 15 s." + SAFE,
      "Une affiche de théâtre où votre nom est écrit en très grand.", ("Buff", "Damage", "Aoe"), bal=(2, 3, 3, 1, 3, 2, 3, 1, 0, 0), cible="zone"),
    # ------------------------------------------------------------------ Legendaires (palier 3)
    R("Rune_ChantDesCouronnes", "Rune du Chant des Couronnes", "Lumiere", "Legendaire", ["chantre_des_rois"], "benir", "ChantCouronnes",
      "20 s : allies a 20 blocs +25 % de degats ; toutes les 4 s, l'ennemi le plus robuste a 25 blocs est detrone : 500, etourdi 1,5 s.",
      "Rune légendaire de lumière (Mage, Dragon), rune du Chantre des Rois. Votre chant fait et défait les couronnes pendant 20 s : vos alliés à 20 blocs (vous compris) gagnent 25 % de dégâts, et toutes les 4 s, l'ennemi le plus robuste à 25 blocs est détrôné : 500 dégâts et étourdi 1,5 s." + SAFE,
      "Une couronne dessinée, puis barrée, puis redessinée.", ("Buff", "Damage", "Duration"), bal=(3, 3, 3, 0, 2, 0, 3, 2, 0, 0), cible="soi"),
    R("Rune_HymneVivant", "Rune de l'Hymne Vivant", "Espace", "Legendaire", ["hymne_vivant"], "livre", "HymneVivant",
      "20 s : quatre echos de vous chantent autour de vous (8 blocs) ; toutes les 2 s, chacun lance une onde : 150 a 5 blocs, allies +3 % de PV.",
      "Rune légendaire d'espace (Mage, Dragon), rune de l'Hymne Vivant. Vous devenez chanson pendant 20 s : quatre échos de vous apparaissent autour de vous (8 blocs) et vous suivent ; toutes les 2 s, chacun lance une onde de chant : 150 dégâts aux ennemis à 5 blocs, et vos alliés à 5 blocs regagnent 3 % de PV." + SAFE,
      "Une portée qui se répète en écho jusqu'au bord de la page.", ("Damage", "Heal", "Aoe", "Duration"), bal=(3, 2, 3, 0, 0, 1, 3, 3, 0, 1), cible="soi"),
    R("Rune_VoixDuContinent", "Rune de la Voix du Continent", "Air", "Legendaire", ["voix_du_continent"], "cri", "VoixContinent",
      "25 s : allies a 30 blocs +30 % de degats, hate et +2 % de PV/s ; toutes les 5 s, chant de guerre : 400 aux ennemis a 12 blocs.",
      "Rune légendaire d'air (Mage, Dragon), rune de la Voix du Continent. Votre voix porte d'un bout à l'autre du champ de bataille pendant 25 s : vos alliés à 30 blocs (vous compris) gagnent 30 % de dégâts, la hâte et 2 % de PV par seconde ; toutes les 5 s, votre chant de guerre frappe les ennemis à 12 blocs : 400 dégâts." + SAFE,
      "Une carte du continent, des ondes de son partant du centre.", ("Buff", "Heal", "Damage", "Aoe", "Duration"), bal=(3, 3, 3, 1, 0, 2, 3, 2, 0, 0), cible="soi"),
]

DIVINES = {"chant_primordial": ["Rune_PontBifrost"], "demi_muse": ["Rune_PontBifrost"]}
