package com.eldanior.system.skills.skillsInteraction;

import com.eldanior.system.skills.skills.passives.Divin.Ange.*;
import com.eldanior.system.skills.skills.passives.Divin.Peche.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Competences passives (refonte du 2026-11-24) : chaque passif est une SERIE a rangs, du rang 1 (Commun) au rang 6
 * (Legendaire). Une page de rang superieur fait monter le passif. Les 7 Anges et 7 Peches sont des passifs uniques (Divin).
 *
 * FICHIER GENERE par scripts/passifs/gen_passifs.py depuis scripts/passifs/conception.py : modifier la conception, pas ce
 * fichier. Les valeurs de chaque rang sont dans les tableaux passes a PassiveEffects (index 0 = rang 1).
 * Les stats sont designees par leur nom : StatConfig ne doit pas etre charge au demarrage (ses IDs de stats seraient faux).
 */
public enum PassiveSkill {

    INSTINCTIVE_STRIKE(Theme.ATTAQUE, "Frappe Instinctive", 1, 6,
            new String[]{null, "Frappe Instinctive", "Frappe de Prédateur", "Frappe de Fureur", "Frappe Sismique", "Frappe Fantôme", "Frappe de l'Annihilateur"},
            new String[]{null, "10 % de chance d'infliger +10 % de dégâts.", "15 % de chance d'infliger +15 % de dégâts.", "20 % de chance d'infliger +25 % de dégâts.", "20 % de chance d'infliger +35 % de dégâts.", "25 % de chance d'infliger +50 % de dégâts.", "35 % de chance d'infliger +75 % de dégâts ; 40 % de chance de doubler l'impact."},
            PassiveEffects.chanceDegats(new float[]{10f, 15f, 20f, 20f, 25f, 35f}, new float[]{10f, 15f, 25f, 35f, 50f, 75f}, 0.4f)),
    DEEP_SLASH(Theme.ATTAQUE, "Entaille Profonde", 1, 6,
            new String[]{null, "Entaille Profonde", "Lame Aiguisée", "Lame Pourpre", "Lame du Néant", "Lame de l'Abîme", "Tranchant de la Genèse"},
            new String[]{null, "+1 dégâts à chaque coup.", "+2 dégâts à chaque coup.", "+4 dégâts à chaque coup.", "+6 dégâts à chaque coup.", "+9 dégâts à chaque coup.", "+12 dégâts à chaque coup."},
            PassiveEffects.degatsFixes(new float[]{1f, 2f, 4f, 6f, 9f, 12f})),
    PRESSURE_POINT(Theme.ATTAQUE, "Point de Pression", 1, 5,
            new String[]{null, "Point de Pression", "Pression Vitale", "Pression Écrasante", "Pression Annihilante", "Pression Brise-Âme", null},
            new String[]{null, "+15 % de dégâts contre une cible à plus de 90 % de vie.", "+25 % de dégâts contre une cible à plus de 90 % de vie.", "+35 % de dégâts contre une cible à plus de 90 % de vie.", "+45 % de dégâts contre une cible à plus de 90 % de vie.", "+55 % de dégâts contre une cible à plus de 90 % de vie.", null},
            PassiveEffects.ciblePleineVie(new float[]{15f, 25f, 35f, 45f, 55f, 55f})),
    HAUNTING_THRUST(Theme.ATTAQUE, "Traque", 1, 4,
            new String[]{null, "Estocade Obsédante", "Traque Implacable", "Traque Sanguinaire", "Traque Mortelle", null, null},
            new String[]{null, "Chaque coup de suite sur la même cible : +3 % de dégâts (jusqu'à 5 fois).", "Chaque coup de suite sur la même cible : +5 % de dégâts (jusqu'à 5 fois).", "Chaque coup de suite sur la même cible : +7 % de dégâts (jusqu'à 5 fois).", "Chaque coup de suite sur la même cible : +9 % de dégâts (jusqu'à 5 fois).", null, null},
            PassiveEffects.coupsEnchaines(new float[]{3f, 5f, 7f, 9f, 9f, 9f})),
    OPPORTUNIST_STRIKE(Theme.ATTAQUE, "Frappe Opportuniste", 1, 1,
            new String[]{null, "Frappe Opportuniste", null, null, null, null, null},
            new String[]{null, "+12 % de dégâts pendant 2 s après avoir été touché.", null, null, null, null, null},
            PassiveEffects.riposte(new float[]{12f, 12f, 12f, 12f, 12f, 12f})),
    AXE_MASTERY(Theme.ATTAQUE, "Maîtrise de la Hache", 2, 6,
            new String[]{null, null, "Maîtrise de la Hache", "Maîtrise de la Grande Hache", "Maîtrise de la Hache de Guerre", "Maîtrise Légendaire de la Hache", "Maîtrise Divine de la Hache"},
            new String[]{null, null, "+10 % de dégâts avec une hache.", "+15 % de dégâts avec une hache.", "+20 % de dégâts avec une hache.", "+25 % de dégâts avec une hache.", "+30 % de dégâts avec une hache."},
            PassiveEffects.arme(new String[]{"axe"}, new String[]{"pickaxe"}, new float[]{10f, 10f, 15f, 20f, 25f, 30f})),
    BOW_MASTERY(Theme.ATTAQUE, "Maîtrise de l'Arc", 2, 5,
            new String[]{null, null, "Maîtrise de l'Arc", "Maîtrise du Tir", "Maîtrise du Sniper", "Maîtrise Légendaire du Tir", null},
            new String[]{null, null, "+10 % de dégâts avec un arc.", "+15 % de dégâts avec un arc.", "+20 % de dégâts avec un arc.", "+25 % de dégâts avec un arc.", null},
            PassiveEffects.arme(new String[]{"bow"}, new String[]{}, new float[]{10f, 10f, 15f, 20f, 25f, 25f})),
    SPEAR_MASTERY(Theme.ATTAQUE, "Maîtrise de la Lance", 2, 4,
            new String[]{null, null, "Maîtrise de la Lance", "Maîtrise de la Hallebarde", "Maîtrise de la Lance Dragon", null, null},
            new String[]{null, null, "+10 % de dégâts avec une lance.", "+15 % de dégâts avec une lance.", "+20 % de dégâts avec une lance.", null, null},
            PassiveEffects.arme(new String[]{"spear", "halberd", "lance"}, new String[]{}, new float[]{10f, 10f, 15f, 20f, 20f, 20f})),
    DAGGER_MASTERY(Theme.ATTAQUE, "Maîtrise de la Dague", 2, 6,
            new String[]{null, null, "Maîtrise de la Dague", "Maîtrise de la Lame d'Ombre", "Maîtrise de la Lame d'Assassin", "Maîtrise Légendaire de la Dague", "Maîtrise Divine de la Dague"},
            new String[]{null, null, "+10 % de dégâts avec une dague.", "+15 % de dégâts avec une dague.", "+20 % de dégâts avec une dague.", "+25 % de dégâts avec une dague.", "+30 % de dégâts avec une dague."},
            PassiveEffects.arme(new String[]{"dagger", "kodachi"}, new String[]{}, new float[]{10f, 10f, 15f, 20f, 25f, 30f})),
    SWORD_MASTERY(Theme.ATTAQUE, "Maîtrise de l'Épée", 2, 4,
            new String[]{null, null, "Initiation à l'Épée", null, "Maîtrise de l'Épée", null, null},
            new String[]{null, null, "+8 % de dégâts avec une épée.", null, "+15 % de dégâts avec une épée.", null, null},
            PassiveEffects.arme(new String[]{"sword", "katana", "sabre", "saber"}, new String[]{}, new float[]{8f, 8f, 11f, 15f, 20f, 25f})),
    ARCANE_STRIKE(Theme.MAGIE, "Frappe Arcanique", 1, 6,
            new String[]{null, "Frappe Arcanique", "Lame Ensorcelée", "Dévastation Arcanique", "Annihilation Arcanique", "Oubli Arcanique", "Genèse Arcanique"},
            new String[]{null, "30 % de chance d'infliger 8 dégâts arcaniques en plus.", "40 % de chance d'infliger 12 dégâts arcaniques en plus.", "45 % de chance d'infliger 16 dégâts arcaniques en plus.", "50 % de chance d'infliger 22 dégâts arcaniques en plus.", "60 % de chance d'infliger 30 dégâts arcaniques en plus.", "70 % de chance d'infliger 40 dégâts arcaniques en plus."},
            PassiveEffects.chanceDegatsFixes(new float[]{30f, 40f, 45f, 50f, 60f, 70f}, new float[]{8f, 12f, 16f, 22f, 30f, 40f})),
    OVERFLOWING_POWER(Theme.MAGIE, "Puissance Débordante", 1, 5,
            new String[]{null, "Puissance Débordante", "Magie Déchaînée", "Magie Pure", "Suprématie Arcanique", "Suprématie Absolue", null},
            new String[]{null, "+15 % de dégâts quand ton mana dépasse 85 %.", "+25 % de dégâts quand ton mana dépasse 80 %.", "+35 % de dégâts quand ton mana dépasse 60 %.", "+45 % de dégâts quand ton mana dépasse 50 %.", "+55 % de dégâts quand ton mana dépasse 40 %.", null},
            PassiveEffects.manaHaut(new float[]{85f, 80f, 60f, 50f, 40f, 40f}, new float[]{15f, 25f, 35f, 45f, 55f, 55f})),
    AWAKENED_MIND(Theme.MAGIE, "Esprit Éveillé", 1, 6,
            new String[]{null, "Esprit Éveillé", "Esprit Élargi", "Esprit Brillant", "Esprit de Génie", "Esprit Cosmique", "Esprit Infini"},
            new String[]{null, "+15 Intelligence.", "+25 Intelligence.", "+35 Intelligence.", "+50 Intelligence.", "+70 Intelligence.", "+90 Intelligence."},
            PassiveEffects.stats(PassiveEffects.Declencheur.AUCUN, PassiveEffects.bonus("INTELLIGENCE", PassiveEffects.Mode.FLAT, new float[]{15f, 25f, 35f, 50f, 70f, 90f}))),
    MANA_FONT(Theme.MAGIE, "Source de Mana", 1, 5,
            new String[]{null, "Source de Mana", "Flux de Mana", "Rivière de Mana", "Océan de Mana", "Mana Infini", null},
            new String[]{null, "+20 % de régénération de mana.", "Régénération de mana ×2.", "Régénération de mana ×3.", "Régénération de mana ×4.", "Régénération de mana ×6.", null},
            PassiveEffects.stats(PassiveEffects.Declencheur.AUCUN, PassiveEffects.bonus("INTELLIGENCE", PassiveEffects.Mode.REGEN, new float[]{1.2f, 2f, 3f, 4f, 6f, 6f}))),
    SPIRITUAL_SIPHON(Theme.MAGIE, "Siphon Spirituel", 1, 6,
            new String[]{null, "Siphon Spirituel", "Voleur d'Âmes", "Drain Spirituel", "Vampirisme Arcanique", "Vampirisme Cosmique", "Vampirisme Infini"},
            new String[]{null, "30 % de chance de rendre 5 de mana à chaque coup donné.", "40 % de chance de rendre 8 de mana à chaque coup donné.", "45 % de chance de rendre 12 de mana à chaque coup donné.", "50 % de chance de rendre 16 de mana à chaque coup donné.", "60 % de chance de rendre 22 de mana à chaque coup donné.", "70 % de chance de rendre 30 de mana à chaque coup donné."},
            PassiveEffects.manaAuCoup(new float[]{30f, 40f, 45f, 50f, 60f, 70f}, new float[]{5f, 8f, 12f, 16f, 22f, 30f})),
    MANA_BARRIER(Theme.MAGIE, "Barrière de Mana", 1, 4,
            new String[]{null, "Barrière de Mana", "Bouclier Arcanique", "Forteresse de Mana", "Citadelle de Mana", null, null},
            new String[]{null, "Mana au-dessus de 50 % : -10 % de dégâts reçus.", "Mana au-dessus de 40 % : -15 % de dégâts reçus.", "Mana au-dessus de 30 % : -20 % de dégâts reçus.", "Mana au-dessus de 20 % : -25 % de dégâts reçus.", null, null},
            PassiveEffects.manaBouclier(new float[]{50f, 40f, 30f, 20f, 20f, 20f}, new float[]{10f, 15f, 20f, 25f, 25f, 25f})),
    MYSTIC_VEIL(Theme.MAGIE, "Voile Mystique", 1, 2,
            new String[]{null, "Voile Mystique", "Cape Astrale", null, null, null, null},
            new String[]{null, "10 % de chance de réduire un coup reçu de 25 %.", "30 % de chance de réduire un coup reçu de 35 %.", null, null, null, null},
            PassiveEffects.chanceReduction(new float[]{10f, 30f, 30f, 30f, 30f, 30f}, new float[]{25f, 35f, 35f, 35f, 35f, 35f})),
    VOL(Theme.MAGIE, "Vol", 6, 6,
            new String[]{null, null, null, null, null, null, "Vol"},
            new String[]{null, null, null, null, null, null, "Permet de voler en consommant 20 points de mana par seconde."},
            PassiveEffects.AUCUN),
    IRON_RESOLVE(Theme.DEFENSE, "Résolution de Fer", 1, 6,
            new String[]{null, "Résolution de Fer", "Résolution d'Acier", "Résolution de Titan", "Résolution Divine", "Résolution Immortelle", "Résolution Éternelle"},
            new String[]{null, "-3 dégâts sur chaque coup reçu.", "-5 dégâts sur chaque coup reçu.", "-8 dégâts sur chaque coup reçu.", "-12 dégâts sur chaque coup reçu.", "-16 dégâts sur chaque coup reçu.", "-20 dégâts sur chaque coup reçu."},
            PassiveEffects.reductionFixe(new float[]{3f, 5f, 8f, 12f, 16f, 20f})),
    MINOR_PARRY(Theme.DEFENSE, "Parade", 1, 6,
            new String[]{null, "Parade Mineure", "Parade Experte", "Parade de Maître", "Parade Parfaite", "Parade Divine", "Parade Céleste"},
            new String[]{null, "20 % de chance de réduire un coup reçu de 15 %.", "30 % de chance de réduire un coup reçu de 20 %.", "40 % de chance de réduire un coup reçu de 25 %.", "45 % de chance de réduire un coup reçu de 30 %.", "50 % de chance de réduire un coup reçu de 35 %.", "60 % de chance de réduire un coup reçu de 40 %."},
            PassiveEffects.chanceReduction(new float[]{20f, 30f, 40f, 45f, 50f, 60f}, new float[]{15f, 20f, 25f, 30f, 35f, 40f})),
    ADAPTIVE_SHIELD(Theme.DEFENSE, "Rempart", 1, 6,
            new String[]{null, "Bouclier Adaptatif", "Rempart Réactif", "Rempart d'Adamantine", "Rempart Divin", "Rempart Cosmique", "Rempart de la Genèse"},
            new String[]{null, "10 % de chance de réduire un coup reçu de 15 %.", "20 % de chance de réduire un coup reçu de 30 %.", "30 % de chance de réduire un coup reçu de 40 %.", "40 % de chance de réduire un coup reçu de 50 %.", "45 % de chance de réduire un coup reçu de 60 %.", "50 % de chance de réduire un coup reçu de 70 %."},
            PassiveEffects.chanceReduction(new float[]{10f, 20f, 30f, 40f, 45f, 50f}, new float[]{15f, 30f, 40f, 50f, 60f, 70f})),
    HUNTER_GUARD(Theme.DEFENSE, "Garde du Chasseur", 1, 4,
            new String[]{null, "Garde de Chasseur", "Garde Bestiale", "Garde du Tueur", "Garde du Tueur de Dragon", null, null},
            new String[]{null, "-10 % de dégâts reçus des monstres.", "-15 % de dégâts reçus des monstres.", "-20 % de dégâts reçus des monstres.", "-25 % de dégâts reçus des monstres.", null, null},
            PassiveEffects.contreMonstres(new float[]{10f, 15f, 20f, 25f, 25f, 25f})),
    STURDY_BODY(Theme.DEFENSE, "Corps Robuste", 1, 5,
            new String[]{null, "Corps Robuste", "Corps de Fer", "Corps d'Acier", "Corps de Diamant", "Corps Cosmique", null},
            new String[]{null, "+3 % de dégâts reçus en moins.", "+5 % de dégâts reçus en moins.", "+8 % de dégâts reçus en moins.", "+11 % de dégâts reçus en moins.", "+15 % de dégâts reçus en moins.", null},
            PassiveEffects.stats(PassiveEffects.Declencheur.TOUCHE, PassiveEffects.bonus("ENDURANCE_DEFENSE", PassiveEffects.Mode.FLAT, new float[]{3f, 5f, 8f, 11f, 15f, 15f}))),
    STONE_SKIN(Theme.DEFENSE, "Peau de Pierre", 1, 6,
            new String[]{null, "Peau de Pierre", "Peau de Bronze", "Peau de Fer", "Peau d'Acier", "Peau d'Obsidienne", "Peau de Diamant"},
            new String[]{null, "-5 % de dégâts reçus.", "-8 % de dégâts reçus.", "-10 % de dégâts reçus.", "-15 % de dégâts reçus.", "-25 % de dégâts reçus.", "-35 % de dégâts reçus."},
            PassiveEffects.reduction(new float[]{5f, 8f, 10f, 15f, 25f, 35f})),
    TENACITY(Theme.DEFENSE, "Ténacité", 1, 6,
            new String[]{null, "Ténacité", "Inflexible", "Incassable", "Invincible", "Immortel Absolu", "Immortalité Céleste"},
            new String[]{null, "Sous 30 % de vie : -8 % de dégâts reçus.", "Sous 35 % de vie : -12 % de dégâts reçus.", "Sous 40 % de vie : -16 % de dégâts reçus.", "Sous 45 % de vie : -20 % de dégâts reçus.", "Sous 50 % de vie : -25 % de dégâts reçus.", "Sous 55 % de vie : -30 % de dégâts reçus."},
            PassiveEffects.vieBasse(new float[]{30f, 35f, 40f, 45f, 50f, 55f}, new float[]{8f, 12f, 16f, 20f, 25f, 30f})),
    SOLID_STANCE(Theme.DEFENSE, "Posture Solide", 1, 6,
            new String[]{null, "Posture Solide", "Montagne Inébranlable", "Forteresse Vivante", "Forteresse Éternelle", "Forteresse Divine", "Forteresse Céleste"},
            new String[]{null, "Endurance au-dessus de 80 % : -10 % de dégâts reçus.", "Endurance au-dessus de 70 % : -15 % de dégâts reçus.", "Endurance au-dessus de 60 % : -20 % de dégâts reçus.", "Endurance au-dessus de 50 % : -25 % de dégâts reçus.", "Endurance au-dessus de 40 % : -30 % de dégâts reçus.", "Endurance au-dessus de 30 % : -35 % de dégâts reçus."},
            PassiveEffects.enduranceHaute(new float[]{80f, 70f, 60f, 50f, 40f, 30f}, new float[]{10f, 15f, 20f, 25f, 30f, 35f})),
    STEEL_NERVES(Theme.DEFENSE, "Nerfs d'Acier", 1, 2,
            new String[]{null, "Nerfs d'Acier", "Volonté de Fer", null, null, null, null},
            new String[]{null, "Les coups de plus de 15 dégâts sont réduits de 10 %.", "Les coups de plus de 12 dégâts sont réduits de 15 %.", null, null, null, null},
            PassiveEffects.grosCoups(new float[]{15f, 12f, 12f, 12f, 12f, 12f}, new float[]{10f, 15f, 15f, 15f, 15f, 15f})),
    MIRACLE_DODGE(Theme.DEFENSE, "Esquive", 1, 6,
            new String[]{null, "Esquive Miraculeuse", "Esquive Fantôme", "Esquive de l'Ombre", "Esquive Dimensionnelle", "Esquive de la Réalité", "Esquive Temporelle"},
            new String[]{null, "+2 % de chance d'esquive automatique (plafond 30 %).", "+3 % de chance d'esquive automatique (plafond 30 %).", "+5 % de chance d'esquive automatique (plafond 30 %).", "+7 % de chance d'esquive automatique (plafond 30 %).", "+9 % de chance d'esquive automatique (plafond 30 %).", "+12 % de chance d'esquive automatique (plafond 30 %)."},
            PassiveEffects.esquive(new float[]{2f, 3f, 5f, 7f, 9f, 12f})),
    ROBUST_CONSTITUTION(Theme.VIE, "Constitution", 1, 6,
            new String[]{null, "Constitution Robuste", "Constitution d'Acier", "Constitution de Titan", "Constitution Divine", "Constitution Cosmique", "Constitution Céleste"},
            new String[]{null, "+5 Vitalité.", "+10 Vitalité.", "+15 Vitalité.", "+20 Vitalité.", "+25 Vitalité.", "+30 Vitalité."},
            PassiveEffects.stats(PassiveEffects.Declencheur.TOUCHE, PassiveEffects.bonus("VITALITY", PassiveEffects.Mode.FLAT, new float[]{5f, 10f, 15f, 20f, 25f, 30f}))),
    LIFE_FORCE(Theme.VIE, "Force Vitale", 1, 5,
            new String[]{null, "Force Vitale", "Vie Débordante", "Vie Explosive", "Vie Éternelle", "Vie Infinie", null},
            new String[]{null, "+5 % de vie max.", "+10 % de vie max.", "+15 % de vie max.", "+20 % de vie max.", "+25 % de vie max.", null},
            PassiveEffects.stats(PassiveEffects.Declencheur.TOUCHE, PassiveEffects.bonus("VITALITY", PassiveEffects.Mode.MULT, new float[]{5f, 10f, 15f, 20f, 25f, 25f}))),
    VITAL_BLOOD(Theme.VIE, "Sang Vital", 1, 4,
            new String[]{null, "Sang Vital", "Sang Enrichi", "Sang Ancestral", "Sang de Dragon", null, null},
            new String[]{null, "+3 Vitalité, +10 % de régénération de vie.", "+6 Vitalité, +20 % de régénération de vie.", "+9 Vitalité, +30 % de régénération de vie.", "+12 Vitalité, +40 % de régénération de vie.", null, null},
            PassiveEffects.stats(PassiveEffects.Declencheur.TOUCHE, PassiveEffects.bonus("VITALITY", PassiveEffects.Mode.FLAT, new float[]{3f, 6f, 9f, 12f, 12f, 12f}), PassiveEffects.bonus("VITALITY", PassiveEffects.Mode.REGEN, new float[]{1.1f, 1.2f, 1.3f, 1.4f, 1.4f, 1.4f}))),
    HEART_OF_OAK(Theme.VIE, "Cœur de Chêne", 1, 6,
            new String[]{null, "Coeur de Chêne", "Coeur de Fer", "Coeur d'Acier", "Coeur de Diamant", "Coeur d'Éternité", "Coeur de la Genèse"},
            new String[]{null, "+4 Vitalité, +1 % de dégâts reçus en moins.", "+8 Vitalité, +2 % de dégâts reçus en moins.", "+12 Vitalité, +3 % de dégâts reçus en moins.", "+16 Vitalité, +4 % de dégâts reçus en moins.", "+20 Vitalité, +5 % de dégâts reçus en moins.", "+25 Vitalité, +6 % de dégâts reçus en moins."},
            PassiveEffects.stats(PassiveEffects.Declencheur.TOUCHE, PassiveEffects.bonus("VITALITY", PassiveEffects.Mode.FLAT, new float[]{4f, 8f, 12f, 16f, 20f, 25f}), PassiveEffects.bonus("ENDURANCE_DEFENSE", PassiveEffects.Mode.FLAT, new float[]{1f, 2f, 3f, 4f, 5f, 6f}))),
    CELLULAR_REGENERATION(Theme.VIE, "Régénération Cellulaire", 1, 6,
            new String[]{null, "Régénération Cellulaire", "Sang de Troll", "Sang d'Hydre", "Sang de Phénix", "Sang Éternel", "Sang de la Genèse"},
            new String[]{null, "20 % de chance de rendre 5 % de ta vie max quand tu es touché.", "30 % de chance de rendre 8 % de ta vie max quand tu es touché.", "40 % de chance de rendre 12 % de ta vie max quand tu es touché.", "45 % de chance de rendre 16 % de ta vie max quand tu es touché.", "50 % de chance de rendre 20 % de ta vie max quand tu es touché.", "60 % de chance de rendre 25 % de ta vie max quand tu es touché."},
            PassiveEffects.soinTouche(new float[]{20f, 30f, 40f, 45f, 50f, 60f}, new float[]{5f, 8f, 12f, 16f, 20f, 25f})),
    PERSEVERANCE(Theme.VIE, "Persévérance", 1, 2,
            new String[]{null, "Persévérance", "Immortel", null, null, null, null},
            new String[]{null, "Sous 25 % de vie : chaque coup reçu rend 2 % de ta vie max.", "Sous 30 % de vie : chaque coup reçu rend 4 % de ta vie max.", null, null, null, null},
            PassiveEffects.soinVieBasse(new float[]{25f, 30f, 30f, 30f, 30f, 30f}, new float[]{2f, 4f, 4f, 4f, 4f, 4f})),
    NATURAL_RECOVERY(Theme.VIE, "Rétablissement Naturel", 1, 2,
            new String[]{null, "Rétablissement Naturel", "Rétablissement Vital", null, null, null, null},
            new String[]{null, "+20 % de régénération de vie.", "Régénération de vie ×2.", null, null, null, null},
            PassiveEffects.stats(PassiveEffects.Declencheur.AUCUN, PassiveEffects.bonus("VITALITY", PassiveEffects.Mode.REGEN, new float[]{1.2f, 2f, 2f, 2f, 2f, 2f}))),
    TIRELESS_BREATH(Theme.ENDURANCE, "Souffle Inépuisable", 1, 6,
            new String[]{null, "Souffle Inépuisable", "Poumons d'Acier", "Poumons de Dragon", "Poumons de Titan", "Poumons Cosmiques", "Poumons Célestes"},
            new String[]{null, "+10 Endurance max.", "+20 Endurance max.", "+30 Endurance max.", "+40 Endurance max.", "+55 Endurance max.", "+70 Endurance max."},
            PassiveEffects.stats(PassiveEffects.Declencheur.AUCUN, PassiveEffects.bonus("ENDURANCE", PassiveEffects.Mode.FLAT, new float[]{10f, 20f, 30f, 40f, 55f, 70f}))),
    COMBAT_VIGOR(Theme.ENDURANCE, "Vigueur Combative", 1, 5,
            new String[]{null, "Vigueur Combative", "Frénésie de Combat", "Frénésie Guerrière", "Frénésie Sanguinaire", "Frénésie Enragée", null},
            new String[]{null, "30 % de chance de rendre 5 d'endurance à chaque coup donné.", "45 % de chance de rendre 8 d'endurance à chaque coup donné.", "60 % de chance de rendre 12 d'endurance à chaque coup donné.", "70 % de chance de rendre 16 d'endurance à chaque coup donné.", "70 % de chance de rendre 20 d'endurance à chaque coup donné.", null},
            PassiveEffects.enduranceAuCoup(new float[]{30f, 45f, 60f, 70f, 70f, 70f}, new float[]{5f, 8f, 12f, 16f, 20f, 20f})),
    SECOND_WIND(Theme.ENDURANCE, "Second Souffle", 1, 2,
            new String[]{null, "Second Souffle", "Esprit du Survivant", null, null, null, null},
            new String[]{null, "Endurance sous 20 % : 20 % de chance de rendre 25 d'endurance quand tu es touché.", "Endurance sous 25 % : 30 % de chance de rendre 40 d'endurance quand tu es touché.", null, null, null, null},
            PassiveEffects.secondSouffle(new float[]{20f, 25f, 25f, 25f, 25f, 25f}, new float[]{20f, 30f, 30f, 30f, 30f, 30f}, new float[]{25f, 40f, 40f, 40f, 40f, 40f})),
    WIND_STEP(Theme.AGILITE, "Pas de Vent", 1, 6,
            new String[]{null, "Pas de Vent", "Pas de Bourrasque", "Pas de Tempête", "Pas du Néant", "Pas Dimensionnel", "Pas Céleste"},
            new String[]{null, "+3 % de vitesse de déplacement.", "+5 % de vitesse de déplacement.", "+8 % de vitesse de déplacement.", "+12 % de vitesse de déplacement.", "+16 % de vitesse de déplacement.", "+20 % de vitesse de déplacement."},
            PassiveEffects.stats(PassiveEffects.Declencheur.AUCUN, PassiveEffects.bonus("AGILITY_SPEED", PassiveEffects.Mode.MULT, new float[]{3f, 5f, 8f, 12f, 16f, 20f}))),
    ELDANIOR_SUPPLENESS(Theme.AGILITE, "Souplesse", 1, 4,
            new String[]{null, "Souplesse d'Eldanior", "Souplesse Féline", "Souplesse Acrobatique", "Défi à la Gravité", null, null},
            new String[]{null, "+10 % de hauteur de saut.", "+18 % de hauteur de saut.", "+25 % de hauteur de saut.", "+35 % de hauteur de saut.", null, null},
            PassiveEffects.stats(PassiveEffects.Declencheur.AUCUN, PassiveEffects.bonus("AGILITY_JUMP", PassiveEffects.Mode.MULT, new float[]{10f, 18f, 25f, 35f, 35f, 35f}))),
    SURVIVAL_INSTINCT(Theme.AGILITE, "Instinct de Survie", 1, 5,
            new String[]{null, "Instinct de Survie", "Sens du Danger", "Intuition de Combat", "Prophétie de Guerre", "Vision du Destin", null},
            new String[]{null, "Alerte quand une menace (monstre hostile, joueur hors de ton groupe) approche, avec sa distance et sa direction ; portée des menaces ×1,5 ; révèle les joueurs invisibles.", "Alerte quand une menace (monstre hostile, joueur hors de ton groupe) approche, avec sa distance et sa direction ; portée des menaces ×1,8 ; révèle les joueurs invisibles.", "Alerte quand une menace (monstre hostile, joueur hors de ton groupe) approche, avec sa distance et sa direction ; portée des menaces ×2,2 ; révèle les joueurs invisibles.", "Alerte quand une menace (monstre hostile, joueur hors de ton groupe) approche, avec sa distance et sa direction ; portée des menaces ×2,8 ; révèle les joueurs invisibles.", "Alerte quand une menace (monstre hostile, joueur hors de ton groupe) approche, avec sa distance et sa direction ; portée des menaces ×3,5 ; révèle les joueurs invisibles.", null},
            PassiveEffects.radar(new float[]{1.5f, 1.8f, 2.2f, 2.8f, 3.5f, 3.5f})),
    NIGHT_VISION(Theme.AGILITE, "Vision Nocturne", 1, 1,
            new String[]{null, "Vision Nocturne", null, null, null, null, null},
            new String[]{null, "Tu vois clair la nuit.", null, null, null, null, null},
            PassiveEffects.AUCUN),
    LUCKY_STRIKE(Theme.CHANCE, "Frappe Chanceuse", 1, 6,
            new String[]{null, "Frappe Chanceuse", "Chance Critique", "Frappe du Destin", "Frappe Divine", "Frappe Cosmique", "Frappe de la Genèse"},
            new String[]{null, "+3 % de chance de critique.", "+5 % de chance de critique.", "+8 % de chance de critique.", "+12 % de chance de critique.", "+16 % de chance de critique.", "+20 % de chance de critique."},
            PassiveEffects.stats(PassiveEffects.Declencheur.CRITIQUE, PassiveEffects.bonus("LUCK_CRITICAL", PassiveEffects.Mode.FLAT, new float[]{3f, 5f, 8f, 12f, 16f, 20f}))),
    TREASURE_HUNTER(Theme.CHANCE, "Chasseur de Trésors", 1, 5,
            new String[]{null, "Chasseur de Trésors", "Chasseur de Reliques", "Chasseur d'Artefacts", "Chasseur de Légendes", "Chasseur de Mythes", null},
            new String[]{null, "+5 % de chance de butin.", "+10 % de chance de butin.", "+15 % de chance de butin.", "+20 % de chance de butin.", "+25 % de chance de butin.", null},
            PassiveEffects.stats(PassiveEffects.Declencheur.AUCUN, PassiveEffects.bonus("LUCK_LOOT", PassiveEffects.Mode.FLAT, new float[]{5f, 10f, 15f, 20f, 25f, 25f}))),
    GOOD_OMEN(Theme.CHANCE, "Bon Présage", 1, 4,
            new String[]{null, "Bon Présage", "Présage du Destin", "Présage Prophétique", "Présage Cosmique", null, null},
            new String[]{null, "+15 % de chance d'événement rare.", "+25 % de chance d'événement rare.", "+35 % de chance d'événement rare.", "+50 % de chance d'événement rare.", null, null},
            PassiveEffects.stats(PassiveEffects.Declencheur.AUCUN, PassiveEffects.bonus("LUCK_EVENT", PassiveEffects.Mode.FLAT, new float[]{15f, 25f, 35f, 50f, 50f, 50f}))),
    EXECUTIONER(Theme.ATTAQUE, "Exécuteur", 1, 6,
            new String[]{null, "Coup de Grâce", "Achèvement", "Exécution", "Bourreau", "Faucheur", "Jugement Final"},
            new String[]{null, "+10 % de dégâts contre une cible sous 30 % de vie.", "+15 % de dégâts contre une cible sous 30 % de vie.", "+20 % de dégâts contre une cible sous 30 % de vie.", "+30 % de dégâts contre une cible sous 30 % de vie.", "+40 % de dégâts contre une cible sous 30 % de vie.", "+50 % de dégâts contre une cible sous 30 % de vie."},
            PassiveEffects.cibleVieBasse(new float[]{30f, 30f, 30f, 30f, 30f, 30f}, new float[]{10f, 15f, 20f, 30f, 40f, 50f})),
    BACKSTAB(Theme.ATTAQUE, "Coup dans le Dos", 1, 6,
            new String[]{null, "Coup Sournois", "Lame Traîtresse", "Poignard Fantôme", "Ombre Mortelle", "Assassinat", "Main de l'Ombre"},
            new String[]{null, "+15 % de dégâts quand tu frappes une cible de dos.", "+25 % de dégâts quand tu frappes une cible de dos.", "+35 % de dégâts quand tu frappes une cible de dos.", "+50 % de dégâts quand tu frappes une cible de dos.", "+65 % de dégâts quand tu frappes une cible de dos.", "+80 % de dégâts quand tu frappes une cible de dos."},
            PassiveEffects.dansLeDos(new float[]{15f, 25f, 35f, 50f, 65f, 80f})),
    ARMOR_BREAKER(Theme.ATTAQUE, "Brise-Armure", 1, 6,
            new String[]{null, "Entaille d'Armure", "Fente", "Brèche", "Fracas", "Briseur de Remparts", "Ruine des Titans"},
            new String[]{null, "Chaque coup affaiblit la cible : +2 % de dégâts subis par charge, de tous les attaquants (5 charges, 5 s).", "Chaque coup affaiblit la cible : +3 % de dégâts subis par charge, de tous les attaquants (5 charges, 5 s).", "Chaque coup affaiblit la cible : +4 % de dégâts subis par charge, de tous les attaquants (5 charges, 5 s).", "Chaque coup affaiblit la cible : +5 % de dégâts subis par charge, de tous les attaquants (5 charges, 5 s).", "Chaque coup affaiblit la cible : +6 % de dégâts subis par charge, de tous les attaquants (5 charges, 5 s).", "Chaque coup affaiblit la cible : +8 % de dégâts subis par charge, de tous les attaquants (5 charges, 5 s)."},
            PassiveEffects.briseArmure(new float[]{2f, 3f, 4f, 5f, 6f, 8f})),
    BERSERKER_BLOOD(Theme.ATTAQUE, "Sang du Berserker", 1, 6,
            new String[]{null, "Rage Contenue", "Colère Montante", "Furie Sanglante", "Sang Bouillant", "Transe du Berserker", "Furie Immortelle"},
            new String[]{null, "Sous 50 % de vie : +8 % de dégâts.", "Sous 50 % de vie : +12 % de dégâts.", "Sous 50 % de vie : +16 % de dégâts.", "Sous 50 % de vie : +20 % de dégâts.", "Sous 50 % de vie : +25 % de dégâts.", "Sous 50 % de vie : +30 % de dégâts."},
            PassiveEffects.attaqueVieBasse(new float[]{50f, 50f, 50f, 50f, 50f, 50f}, new float[]{8f, 12f, 16f, 20f, 25f, 30f})),
    WAR_BANNER(Theme.ATTAQUE, "Étendard de Guerre", 1, 6,
            new String[]{null, "Cri de Ralliement", "Fanion", "Bannière", "Étendard", "Oriflamme", "Étendard du Roi"},
            new String[]{null, "Les membres de ton groupe à moins de 15 blocs infligent +2 % de dégâts.", "Les membres de ton groupe à moins de 15 blocs infligent +3 % de dégâts.", "Les membres de ton groupe à moins de 15 blocs infligent +4 % de dégâts.", "Les membres de ton groupe à moins de 15 blocs infligent +5 % de dégâts.", "Les membres de ton groupe à moins de 15 blocs infligent +6 % de dégâts.", "Les membres de ton groupe à moins de 15 blocs infligent +8 % de dégâts."},
            PassiveEffects.valeur(new float[]{2f, 3f, 4f, 5f, 6f, 8f})),
    THORNS(Theme.DEFENSE, "Épines", 1, 6,
            new String[]{null, "Ronces", "Épines", "Carapace Hérissée", "Peau d'Oursin", "Armure de Ronces", "Égide Vengeresse"},
            new String[]{null, "Renvoie 5 % des dégâts de corps à corps reçus à l'attaquant.", "Renvoie 8 % des dégâts de corps à corps reçus à l'attaquant.", "Renvoie 12 % des dégâts de corps à corps reçus à l'attaquant.", "Renvoie 16 % des dégâts de corps à corps reçus à l'attaquant.", "Renvoie 20 % des dégâts de corps à corps reçus à l'attaquant.", "Renvoie 25 % des dégâts de corps à corps reçus à l'attaquant."},
            PassiveEffects.epines(new float[]{5f, 8f, 12f, 16f, 20f, 25f})),
    ELEMENTAL_SKIN(Theme.DEFENSE, "Peau Élémentaire", 1, 6,
            new String[]{null, "Peau Tannée", "Cuir des Steppes", "Peau de Salamandre", "Écailles de Wyverne", "Peau Primordiale", "Corps des Éléments"},
            new String[]{null, "-15 % de dégâts de feu, de froid et de poison.", "-25 % de dégâts de feu, de froid et de poison.", "-35 % de dégâts de feu, de froid et de poison.", "-45 % de dégâts de feu, de froid et de poison.", "-60 % de dégâts de feu, de froid et de poison.", "-75 % de dégâts de feu, de froid et de poison."},
            PassiveEffects.peauElementaire(new float[]{15f, 25f, 35f, 45f, 60f, 75f})),
    STEADFAST_GUARD(Theme.ENDURANCE, "Garde Inébranlable", 1, 6,
            new String[]{null, "Garde Ferme", "Garde Solide", "Garde de Fer", "Garde d'Acier", "Garde du Colosse", "Garde Inébranlable"},
            new String[]{null, "En garde, les coups bloqués usent 10 % d'endurance en moins.", "En garde, les coups bloqués usent 15 % d'endurance en moins.", "En garde, les coups bloqués usent 20 % d'endurance en moins.", "En garde, les coups bloqués usent 30 % d'endurance en moins.", "En garde, les coups bloqués usent 40 % d'endurance en moins.", "En garde, les coups bloqués usent 50 % d'endurance en moins."},
            PassiveEffects.garde(new float[]{10f, 15f, 20f, 30f, 40f, 50f})),
    LIGHT_STEP(Theme.ENDURANCE, "Pas Léger", 1, 6,
            new String[]{null, "Foulée Souple", "Pas Léger", "Course du Renard", "Foulée du Cerf", "Course du Vent", "Pas de Plume"},
            new String[]{null, "Courir use 5 % d'endurance en moins.", "Courir use 10 % d'endurance en moins.", "Courir use 15 % d'endurance en moins.", "Courir use 20 % d'endurance en moins.", "Courir use 25 % d'endurance en moins.", "Courir use 30 % d'endurance en moins."},
            PassiveEffects.valeur(new float[]{5f, 10f, 15f, 20f, 25f, 30f})),
    BLOODTHIRST(Theme.VIE, "Soif de Sang", 1, 6,
            new String[]{null, "Goût du Sang", "Soif de Sang", "Sangsue", "Vampirisme", "Seigneur du Sang", "Soif Éternelle"},
            new String[]{null, "Rend 1 % des dégâts infligés en vie.", "Rend 1,5 % des dégâts infligés en vie.", "Rend 2 % des dégâts infligés en vie.", "Rend 3 % des dégâts infligés en vie.", "Rend 4 % des dégâts infligés en vie.", "Rend 5 % des dégâts infligés en vie."},
            PassiveEffects.volDeVie(new float[]{1f, 1.5f, 2f, 3f, 4f, 5f})),
    VICTOR_FEAST(Theme.VIE, "Festin du Vainqueur", 1, 6,
            new String[]{null, "Petit Trophée", "Trophée", "Festin", "Grand Festin", "Banquet du Vainqueur", "Festin des Rois"},
            new String[]{null, "Chaque ennemi tué te rend 3 % de ta vie max.", "Chaque ennemi tué te rend 5 % de ta vie max.", "Chaque ennemi tué te rend 7 % de ta vie max.", "Chaque ennemi tué te rend 10 % de ta vie max.", "Chaque ennemi tué te rend 13 % de ta vie max.", "Chaque ennemi tué te rend 16 % de ta vie max."},
            PassiveEffects.valeur(new float[]{3f, 5f, 7f, 10f, 13f, 16f})),
    CALM_MIND(Theme.VIE, "Esprit Calme", 1, 6,
            new String[]{null, "Respiration", "Repos", "Sérénité", "Quiétude", "Paix Intérieure", "Esprit Serein"},
            new String[]{null, "Hors combat depuis 5 s : régénération de vie et de mana ×1,5.", "Hors combat depuis 5 s : régénération de vie et de mana ×2.", "Hors combat depuis 5 s : régénération de vie et de mana ×2,5.", "Hors combat depuis 5 s : régénération de vie et de mana ×3.", "Hors combat depuis 5 s : régénération de vie et de mana ×4.", "Hors combat depuis 5 s : régénération de vie et de mana ×5."},
            PassiveEffects.espritCalme(new float[]{1.5f, 2f, 2.5f, 3f, 4f, 5f})),
    LAST_STAND(Theme.VIE, "Dernier Rempart", 1, 6,
            new String[]{null, "Sursaut", "Volonté de Vivre", "Refus de Mourir", "Dernier Rempart", "Cœur Indomptable", "Immortel d'un Instant"},
            new String[]{null, "Un coup mortel te laisse à 1 PV, puis -50 % de dégâts reçus pendant 3 s (une fois toutes les 10 min).", "Un coup mortel te laisse à 1 PV, puis -50 % de dégâts reçus pendant 3 s (une fois toutes les 8 min).", "Un coup mortel te laisse à 1 PV, puis -50 % de dégâts reçus pendant 3 s (une fois toutes les 7 min).", "Un coup mortel te laisse à 1 PV, puis -50 % de dégâts reçus pendant 3 s (une fois toutes les 6 min).", "Un coup mortel te laisse à 1 PV, puis -50 % de dégâts reçus pendant 3 s (une fois toutes les 5 min).", "Un coup mortel te laisse à 1 PV, puis -50 % de dégâts reçus pendant 3 s (une fois toutes les 4 min)."},
            PassiveEffects.dernierRempart(new float[]{600f, 480f, 420f, 360f, 300f, 240f})),
    KILL_MOMENTUM(Theme.AGILITE, "Élan du Chasseur", 1, 6,
            new String[]{null, "Élan", "Course du Traqueur", "Élan du Prédateur", "Ruée Sauvage", "Élan Foudroyant", "Tempête de Chasse"},
            new String[]{null, "Après chaque ennemi tué : +5 % de vitesse de déplacement pendant 4 s.", "Après chaque ennemi tué : +8 % de vitesse de déplacement pendant 4 s.", "Après chaque ennemi tué : +12 % de vitesse de déplacement pendant 4 s.", "Après chaque ennemi tué : +16 % de vitesse de déplacement pendant 4 s.", "Après chaque ennemi tué : +20 % de vitesse de déplacement pendant 4 s.", "Après chaque ennemi tué : +25 % de vitesse de déplacement pendant 4 s."},
            PassiveEffects.valeur(new float[]{5f, 8f, 12f, 16f, 20f, 25f})),
    RUNE_ATTUNEMENT(Theme.MAGIE, "Affinité Runique", 1, 6,
            new String[]{null, "Initié des Runes", "Graveur de Runes", "Runiste", "Maître des Runes", "Seigneur Runique", "Runes Primordiales"},
            new String[]{null, "+5 % de dégâts des runes.", "+8 % de dégâts des runes.", "+12 % de dégâts des runes.", "+16 % de dégâts des runes.", "+20 % de dégâts des runes.", "+25 % de dégâts des runes."},
            PassiveEffects.valeur(new float[]{5f, 8f, 12f, 16f, 20f, 25f})),
    RUNE_FLOW(Theme.MAGIE, "Flux Runique", 1, 6,
            new String[]{null, "Écho Runique", "Résonance", "Flux", "Torrent Runique", "Marée Runique", "Flux Infini"},
            new String[]{null, "Après avoir lancé une rune : +5 % de dégâts pendant 5 s.", "Après avoir lancé une rune : +8 % de dégâts pendant 5 s.", "Après avoir lancé une rune : +12 % de dégâts pendant 5 s.", "Après avoir lancé une rune : +16 % de dégâts pendant 5 s.", "Après avoir lancé une rune : +20 % de dégâts pendant 5 s.", "Après avoir lancé une rune : +25 % de dégâts pendant 5 s."},
            PassiveEffects.fluxRunique(new float[]{5f, 8f, 12f, 16f, 20f, 25f})),
    MANA_THRIFT(Theme.MAGIE, "Économie Arcanique", 1, 6,
            new String[]{null, "Prudence", "Parcimonie", "Économie", "Frugalité Arcanique", "Source Intarissable", "Cœur de Mana"},
            new String[]{null, "Chaque rune lancée te rend 4 % de son coût en mana.", "Chaque rune lancée te rend 7 % de son coût en mana.", "Chaque rune lancée te rend 10 % de son coût en mana.", "Chaque rune lancée te rend 14 % de son coût en mana.", "Chaque rune lancée te rend 18 % de son coût en mana.", "Chaque rune lancée te rend 22 % de son coût en mana."},
            PassiveEffects.valeur(new float[]{4f, 7f, 10f, 14f, 18f, 22f})),
    PROSPECTOR(Theme.CHANCE, "Prospecteur", 1, 6,
            new String[]{null, "Œil du Mineur", "Flair du Prospecteur", "Veine Riche", "Filon", "Cœur de la Montagne", "Œil des Profondeurs"},
            new String[]{null, "5 % de chance d'obtenir un minerai de plus en cassant un filon.", "8 % de chance d'obtenir un minerai de plus en cassant un filon.", "12 % de chance d'obtenir un minerai de plus en cassant un filon.", "16 % de chance d'obtenir un minerai de plus en cassant un filon.", "20 % de chance d'obtenir un minerai de plus en cassant un filon.", "25 % de chance d'obtenir un minerai de plus en cassant un filon."},
            PassiveEffects.valeur(new float[]{5f, 8f, 12f, 16f, 20f, 25f})),
    SCHOLAR(Theme.CHANCE, "Érudit", 1, 6,
            new String[]{null, "Curieux", "Studieux", "Lettré", "Érudit", "Sage", "Grand Sage"},
            new String[]{null, "+3 % d'expérience gagnée.", "+5 % d'expérience gagnée.", "+8 % d'expérience gagnée.", "+11 % d'expérience gagnée.", "+15 % d'expérience gagnée.", "+20 % d'expérience gagnée."},
            PassiveEffects.valeur(new float[]{3f, 5f, 8f, 11f, 15f, 20f})),
    SILVER_TONGUE(Theme.CHANCE, "Langue d'Argent", 1, 6,
            new String[]{null, "Marchandeur", "Beau Parleur", "Négociant", "Langue d'Argent", "Langue d'Or", "Prince des Marchands"},
            new String[]{null, "Les marchands PNJ te vendent 2 % moins cher et te rachètent 2 % plus cher.", "Les marchands PNJ te vendent 3 % moins cher et te rachètent 3 % plus cher.", "Les marchands PNJ te vendent 5 % moins cher et te rachètent 5 % plus cher.", "Les marchands PNJ te vendent 7 % moins cher et te rachètent 7 % plus cher.", "Les marchands PNJ te vendent 9 % moins cher et te rachètent 9 % plus cher.", "Les marchands PNJ te vendent 12 % moins cher et te rachètent 12 % plus cher."},
            PassiveEffects.valeur(new float[]{2f, 3f, 5f, 7f, 9f, 12f})),
    QUICK_REFLEXES(Theme.AGILITE, "Réflexes Aiguisés", 1, 6,
            new String[]{null, "Vif", "Prompt", "Alerte", "Réflexes de Chat", "Réflexes de Faucon", "Instinct Parfait"},
            new String[]{null, "Attente entre deux esquives automatiques : -0,5 s (2 s au moins).", "Attente entre deux esquives automatiques : -1 s (2 s au moins).", "Attente entre deux esquives automatiques : -1,5 s (2 s au moins).", "Attente entre deux esquives automatiques : -2 s (2 s au moins).", "Attente entre deux esquives automatiques : -2,5 s (2 s au moins).", "Attente entre deux esquives automatiques : -3 s (2 s au moins)."},
            PassiveEffects.valeur(new float[]{0.5f, 1f, 1.5f, 2f, 2.5f, 3f})),
    COUNTER_DODGE(Theme.AGILITE, "Contre-Attaque", 1, 6,
            new String[]{null, "Riposte Vive", "Contre", "Retour de Lame", "Contre Fulgurant", "Châtiment", "Contre Absolu"},
            new String[]{null, "Après une esquive, ton prochain coup (dans les 3 s) inflige +15 % de dégâts.", "Après une esquive, ton prochain coup (dans les 3 s) inflige +25 % de dégâts.", "Après une esquive, ton prochain coup (dans les 3 s) inflige +35 % de dégâts.", "Après une esquive, ton prochain coup (dans les 3 s) inflige +50 % de dégâts.", "Après une esquive, ton prochain coup (dans les 3 s) inflige +65 % de dégâts.", "Après une esquive, ton prochain coup (dans les 3 s) inflige +80 % de dégâts."},
            PassiveEffects.contreAttaque(new float[]{15f, 25f, 35f, 50f, 65f, 80f})),
    SHADOW_STEP(Theme.AGILITE, "Pas de l'Ombre", 1, 6,
            new String[]{null, "Silhouette", "Pénombre", "Voile d'Ombre", "Ombre Mouvante", "Spectre", "Insaisissable"},
            new String[]{null, "Après une esquive : -10 % de dégâts reçus pendant 2 s.", "Après une esquive : -15 % de dégâts reçus pendant 2 s.", "Après une esquive : -20 % de dégâts reçus pendant 2 s.", "Après une esquive : -30 % de dégâts reçus pendant 2 s.", "Après une esquive : -40 % de dégâts reçus pendant 2 s.", "Après une esquive : -50 % de dégâts reçus pendant 2 s."},
            PassiveEffects.apresEsquive(new float[]{10f, 15f, 20f, 30f, 40f, 50f})),
    DODGE_RECOVERY(Theme.AGILITE, "Second Élan", 1, 6,
            new String[]{null, "Souffle Court", "Reprise", "Regain", "Second Élan", "Renouveau", "Élan Vital"},
            new String[]{null, "Chaque esquive te rend 2 % de ta vie max.", "Chaque esquive te rend 3 % de ta vie max.", "Chaque esquive te rend 4 % de ta vie max.", "Chaque esquive te rend 6 % de ta vie max.", "Chaque esquive te rend 8 % de ta vie max.", "Chaque esquive te rend 10 % de ta vie max."},
            PassiveEffects.valeur(new float[]{2f, 3f, 4f, 6f, 8f, 10f})),
    ARROW_WARD(Theme.DEFENSE, "Pare-Flèches", 1, 6,
            new String[]{null, "Cuir Épais", "Pare-Traits", "Bouclier de Bois", "Rempart contre les Traits", "Égide des Archers", "Intouchable"},
            new String[]{null, "-5 % de dégâts de projectiles (flèches, balles…).", "-10 % de dégâts de projectiles (flèches, balles…).", "-15 % de dégâts de projectiles (flèches, balles…).", "-20 % de dégâts de projectiles (flèches, balles…).", "-25 % de dégâts de projectiles (flèches, balles…).", "-30 % de dégâts de projectiles (flèches, balles…)."},
            PassiveEffects.resistance(new String[]{"Projectile"}, new float[]{5f, 10f, 15f, 20f, 25f, 30f}, false)),
    STORM_SKIN(Theme.DEFENSE, "Peau du Tonnerre", 1, 6,
            new String[]{null, "Peau Isolée", "Cuir de Tempête", "Paratonnerre", "Peau d'Orage", "Cœur de Foudre", "Enfant du Tonnerre"},
            new String[]{null, "-15 % de dégâts de foudre.", "-25 % de dégâts de foudre.", "-35 % de dégâts de foudre.", "-45 % de dégâts de foudre.", "-60 % de dégâts de foudre.", "-75 % de dégâts de foudre."},
            PassiveEffects.resistance(new String[]{"Lightning", "Thunder", "Electric", "Shock"}, new float[]{15f, 25f, 35f, 45f, 60f, 75f}, false)),
    FEATHER_FALL(Theme.DEFENSE, "Chute Féline", 1, 6,
            new String[]{null, "Réception", "Roulade", "Pattes de Chat", "Chute Légère", "Plume", "Apesanteur"},
            new String[]{null, "-20 % de dégâts de chute.", "-35 % de dégâts de chute.", "-50 % de dégâts de chute.", "-65 % de dégâts de chute.", "-80 % de dégâts de chute.", "Aucun dégât de chute."},
            PassiveEffects.resistance(new String[]{"Fall"}, new float[]{20f, 35f, 50f, 65f, 80f, 100f}, true)),
    PURIFICATION(Theme.DEFENSE, "Sang Pur", 1, 6,
            new String[]{null, "Sang Clair", "Sang Sain", "Sang Purifié", "Antidote Vivant", "Sang Sacré", "Pureté Absolue"},
            new String[]{null, "3 % de chance, quand tu es touché, de retirer tes effets négatifs (poison, gel, lenteur…).", "5 % de chance, quand tu es touché, de retirer tes effets négatifs (poison, gel, lenteur…).", "8 % de chance, quand tu es touché, de retirer tes effets négatifs (poison, gel, lenteur…).", "11 % de chance, quand tu es touché, de retirer tes effets négatifs (poison, gel, lenteur…).", "15 % de chance, quand tu es touché, de retirer tes effets négatifs (poison, gel, lenteur…).", "20 % de chance, quand tu es touché, de retirer tes effets négatifs (poison, gel, lenteur…)."},
            PassiveEffects.purification(new float[]{3f, 5f, 8f, 11f, 15f, 20f})),
    GIANT_WARD(Theme.DEFENSE, "Défi des Géants", 1, 6,
            new String[]{null, "Tête Haute", "Défi", "Cœur Vaillant", "Rempart des Humbles", "Bravoure", "Défi des Géants"},
            new String[]{null, "-5 % de dégâts reçus des ennemis de plus haut niveau que toi.", "-8 % de dégâts reçus des ennemis de plus haut niveau que toi.", "-12 % de dégâts reçus des ennemis de plus haut niveau que toi.", "-16 % de dégâts reçus des ennemis de plus haut niveau que toi.", "-20 % de dégâts reçus des ennemis de plus haut niveau que toi.", "-25 % de dégâts reçus des ennemis de plus haut niveau que toi."},
            PassiveEffects.contrePlusFort(new float[]{5f, 8f, 12f, 16f, 20f, 25f})),
    DUELIST_WARD(Theme.DEFENSE, "Garde du Duelliste", 1, 6,
            new String[]{null, "Garde Haute", "Parade du Duelliste", "Garde de Bretteur", "Garde du Champion", "Garde du Maître d'Armes", "Garde Invaincue"},
            new String[]{null, "-3 % de dégâts reçus des joueurs.", "-5 % de dégâts reçus des joueurs.", "-8 % de dégâts reçus des joueurs.", "-11 % de dégâts reçus des joueurs.", "-14 % de dégâts reçus des joueurs.", "-18 % de dégâts reçus des joueurs."},
            PassiveEffects.contreJoueurs(new float[]{3f, 5f, 8f, 11f, 14f, 18f})),
    GIANT_SLAYER(Theme.ATTAQUE, "Tueur de Géants", 1, 6,
            new String[]{null, "Chasseur de Grands", "Abatteur", "Tueur de Trolls", "Tueur de Géants", "Fléau des Titans", "Tueur de Colosses"},
            new String[]{null, "+8 % de dégâts contre un ennemi de plus haut niveau que toi.", "+12 % de dégâts contre un ennemi de plus haut niveau que toi.", "+16 % de dégâts contre un ennemi de plus haut niveau que toi.", "+22 % de dégâts contre un ennemi de plus haut niveau que toi.", "+28 % de dégâts contre un ennemi de plus haut niveau que toi.", "+35 % de dégâts contre un ennemi de plus haut niveau que toi."},
            PassiveEffects.ciblePlusForte(new float[]{8f, 12f, 16f, 22f, 28f, 35f})),
    BRUTAL_CRIT(Theme.ATTAQUE, "Critique Dévastateur", 1, 6,
            new String[]{null, "Coup Net", "Coup Précis", "Coup Brutal", "Coup Dévastateur", "Frappe Fatale", "Anéantissement"},
            new String[]{null, "Tes coups critiques infligent 10 % de dégâts en plus.", "Tes coups critiques infligent 15 % de dégâts en plus.", "Tes coups critiques infligent 20 % de dégâts en plus.", "Tes coups critiques infligent 30 % de dégâts en plus.", "Tes coups critiques infligent 40 % de dégâts en plus.", "Tes coups critiques infligent 50 % de dégâts en plus."},
            PassiveEffects.valeur(new float[]{10f, 15f, 20f, 30f, 40f, 50f})),
    DUELIST(Theme.ATTAQUE, "Duelliste", 1, 6,
            new String[]{null, "Bretteur", "Escrimeur", "Duelliste", "Champion", "Maître d'Armes", "Lame Invaincue"},
            new String[]{null, "+3 % de dégâts contre les joueurs.", "+5 % de dégâts contre les joueurs.", "+8 % de dégâts contre les joueurs.", "+11 % de dégâts contre les joueurs.", "+14 % de dégâts contre les joueurs.", "+18 % de dégâts contre les joueurs."},
            PassiveEffects.cibleJoueur(new float[]{3f, 5f, 8f, 11f, 14f, 18f})),
    VENOM_BLADE(Theme.ATTAQUE, "Lame Venimeuse", 1, 6,
            new String[]{null, "Lame Souillée", "Lame Toxique", "Croc de Vipère", "Venin de Wyverne", "Lame Nécrosante", "Baiser de l'Hydre"},
            new String[]{null, "8 % de chance d'empoisonner la cible : 2 dégâts par seconde pendant 4 s.", "10 % de chance d'empoisonner la cible : 3 dégâts par seconde pendant 4 s.", "12 % de chance d'empoisonner la cible : 4 dégâts par seconde pendant 4 s.", "14 % de chance d'empoisonner la cible : 6 dégâts par seconde pendant 4 s.", "16 % de chance d'empoisonner la cible : 8 dégâts par seconde pendant 4 s.", "20 % de chance d'empoisonner la cible : 10 dégâts par seconde pendant 4 s."},
            PassiveEffects.venin(new float[]{8f, 10f, 12f, 14f, 16f, 20f})),
    CLEAVE(Theme.ATTAQUE, "Tourbillon", 1, 6,
            new String[]{null, "Large Coup", "Fauchage", "Moulinet", "Tourbillon", "Cyclone d'Acier", "Tempête de Lames"},
            new String[]{null, "5 % de chance que le coup touche aussi les ennemis à 3 blocs, pour 40 % des dégâts.", "8 % de chance que le coup touche aussi les ennemis à 3 blocs, pour 40 % des dégâts.", "12 % de chance que le coup touche aussi les ennemis à 3 blocs, pour 40 % des dégâts.", "16 % de chance que le coup touche aussi les ennemis à 3 blocs, pour 40 % des dégâts.", "20 % de chance que le coup touche aussi les ennemis à 3 blocs, pour 40 % des dégâts.", "25 % de chance que le coup touche aussi les ennemis à 3 blocs, pour 40 % des dégâts."},
            PassiveEffects.tourbillon(new float[]{5f, 8f, 12f, 16f, 20f, 25f}, 40f)),
    STUN_STRIKE(Theme.ATTAQUE, "Frappe Étourdissante", 1, 6,
            new String[]{null, "Coup Sourd", "Choc", "Frappe Assommante", "Coup de Massue", "Fracas", "Frappe du Titan"},
            new String[]{null, "2 % de chance d'étourdir la cible 1 s (0,5 s contre un joueur).", "3 % de chance d'étourdir la cible 1 s (0,5 s contre un joueur).", "4 % de chance d'étourdir la cible 1 s (0,5 s contre un joueur).", "5 % de chance d'étourdir la cible 1 s (0,5 s contre un joueur).", "6 % de chance d'étourdir la cible 1 s (0,5 s contre un joueur).", "8 % de chance d'étourdir la cible 1 s (0,5 s contre un joueur)."},
            PassiveEffects.etourdir(new float[]{2f, 3f, 4f, 5f, 6f, 8f})),
    HEAVY_ARMOR(Theme.DEFENSE, "Armure Lourde", 1, 6,
            new String[]{null, "Porteur de Mailles", "Fantassin", "Cuirassier", "Chevalier Lourd", "Forteresse Ambulante", "Colosse d'Acier"},
            new String[]{null, "-1 % de dégâts reçus par pièce d'armure portée (4 pièces au plus).", "-1,5 % de dégâts reçus par pièce d'armure portée (4 pièces au plus).", "-2 % de dégâts reçus par pièce d'armure portée (4 pièces au plus).", "-2,5 % de dégâts reçus par pièce d'armure portée (4 pièces au plus).", "-3 % de dégâts reçus par pièce d'armure portée (4 pièces au plus).", "-4 % de dégâts reçus par pièce d'armure portée (4 pièces au plus)."},
            PassiveEffects.armureLourde(new float[]{1f, 1.5f, 2f, 2.5f, 3f, 4f})),
    FIRST_HIT_WARD(Theme.DEFENSE, "Garde Préparée", 1, 6,
            new String[]{null, "Vigilance", "Aux Aguets", "Garde Prête", "Sentinelle", "Vétéran Averti", "Œil du Gardien"},
            new String[]{null, "Le premier coup reçu après 8 s sans être touché est réduit de 20 %.", "Le premier coup reçu après 8 s sans être touché est réduit de 30 %.", "Le premier coup reçu après 8 s sans être touché est réduit de 40 %.", "Le premier coup reçu après 8 s sans être touché est réduit de 50 %.", "Le premier coup reçu après 8 s sans être touché est réduit de 60 %.", "Le premier coup reçu après 8 s sans être touché est réduit de 70 %."},
            PassiveEffects.gardePreparee(new float[]{20f, 30f, 40f, 50f, 60f, 70f})),
    GUARDIAN(Theme.DEFENSE, "Protecteur", 1, 6,
            new String[]{null, "Compagnon", "Protecteur", "Gardien", "Bouclier du Groupe", "Rempart Vivant", "Égide des Siens"},
            new String[]{null, "Les membres de ton groupe à moins de 10 blocs subissent -2 % de dégâts.", "Les membres de ton groupe à moins de 10 blocs subissent -3 % de dégâts.", "Les membres de ton groupe à moins de 10 blocs subissent -4 % de dégâts.", "Les membres de ton groupe à moins de 10 blocs subissent -5 % de dégâts.", "Les membres de ton groupe à moins de 10 blocs subissent -6 % de dégâts.", "Les membres de ton groupe à moins de 10 blocs subissent -8 % de dégâts."},
            PassiveEffects.valeur(new float[]{2f, 3f, 4f, 5f, 6f, 8f})),
    UNSHAKABLE(Theme.DEFENSE, "Inébranlable", 1, 6,
            new String[]{null, "Pieds Ancrés", "Roc", "Enraciné", "Montagne", "Inébranlable", "Pilier du Monde"},
            new String[]{null, "-15 % de recul subi quand tu es frappé.", "-25 % de recul subi quand tu es frappé.", "-35 % de recul subi quand tu es frappé.", "-50 % de recul subi quand tu es frappé.", "-65 % de recul subi quand tu es frappé.", "-80 % de recul subi quand tu es frappé."},
            PassiveEffects.recul(new float[]{15f, 25f, 35f, 50f, 65f, 80f})),
    MENTOR(Theme.CHANCE, "Mentor", 1, 6,
            new String[]{null, "Conseiller", "Instructeur", "Mentor", "Maître", "Grand Maître", "Légende Vivante"},
            new String[]{null, "Les membres de ton groupe à moins de 30 blocs gagnent +3 % d'XP en tuant.", "Les membres de ton groupe à moins de 30 blocs gagnent +5 % d'XP en tuant.", "Les membres de ton groupe à moins de 30 blocs gagnent +8 % d'XP en tuant.", "Les membres de ton groupe à moins de 30 blocs gagnent +11 % d'XP en tuant.", "Les membres de ton groupe à moins de 30 blocs gagnent +15 % d'XP en tuant.", "Les membres de ton groupe à moins de 30 blocs gagnent +20 % d'XP en tuant."},
            PassiveEffects.valeur(new float[]{3f, 5f, 8f, 11f, 15f, 20f})),
    FAST_LEARNER(Theme.CHANCE, "Apprenti Prodige", 1, 6,
            new String[]{null, "Élève Attentif", "Apprenti Doué", "Prodige", "Génie", "Virtuose", "Maître Inné"},
            new String[]{null, "5 % de chance qu'un déclenchement compte double pour la maîtrise de tes passifs.", "10 % de chance qu'un déclenchement compte double pour la maîtrise de tes passifs.", "15 % de chance qu'un déclenchement compte double pour la maîtrise de tes passifs.", "20 % de chance qu'un déclenchement compte double pour la maîtrise de tes passifs.", "30 % de chance qu'un déclenchement compte double pour la maîtrise de tes passifs.", "40 % de chance qu'un déclenchement compte double pour la maîtrise de tes passifs."},
            PassiveEffects.valeur(new float[]{5f, 10f, 15f, 20f, 30f, 40f})),
    FORTUNE(Theme.CHANCE, "Fortune", 1, 6,
            new String[]{null, "Petite Chance", "Bourse Ronde", "Bonne Fortune", "Main d'Or", "Fortune des Rois", "Corne d'Abondance"},
            new String[]{null, "+3 % d'or gagné (primes, contrats de monstres, récompenses de quêtes et de failles).", "+5 % d'or gagné (primes, contrats de monstres, récompenses de quêtes et de failles).", "+8 % d'or gagné (primes, contrats de monstres, récompenses de quêtes et de failles).", "+11 % d'or gagné (primes, contrats de monstres, récompenses de quêtes et de failles).", "+15 % d'or gagné (primes, contrats de monstres, récompenses de quêtes et de failles).", "+20 % d'or gagné (primes, contrats de monstres, récompenses de quêtes et de failles)."},
            PassiveEffects.valeur(new float[]{3f, 5f, 8f, 11f, 15f, 20f})),
    GREEN_THUMB(Theme.CHANCE, "Main Verte", 1, 6,
            new String[]{null, "Jardinier", "Cultivateur", "Main Verte", "Fermier Émérite", "Maître des Récoltes", "Cœur de la Terre"},
            new String[]{null, "5 % de chance d'obtenir une récolte de plus sur une culture mûre.", "8 % de chance d'obtenir une récolte de plus sur une culture mûre.", "12 % de chance d'obtenir une récolte de plus sur une culture mûre.", "16 % de chance d'obtenir une récolte de plus sur une culture mûre.", "20 % de chance d'obtenir une récolte de plus sur une culture mûre.", "25 % de chance d'obtenir une récolte de plus sur une culture mûre."},
            PassiveEffects.valeur(new float[]{5f, 8f, 12f, 16f, 20f, 25f})),
    LUMBERJACK(Theme.CHANCE, "Bûcheron", 1, 6,
            new String[]{null, "Coupeur", "Bûcheron", "Hache Sûre", "Maître Bûcheron", "Abatteur des Forêts", "Seigneur des Bois"},
            new String[]{null, "5 % de chance d'obtenir une bûche de plus en coupant un tronc.", "8 % de chance d'obtenir une bûche de plus en coupant un tronc.", "12 % de chance d'obtenir une bûche de plus en coupant un tronc.", "16 % de chance d'obtenir une bûche de plus en coupant un tronc.", "20 % de chance d'obtenir une bûche de plus en coupant un tronc.", "25 % de chance d'obtenir une bûche de plus en coupant un tronc."},
            PassiveEffects.valeur(new float[]{5f, 8f, 12f, 16f, 20f, 25f})),
    IRON_SPIRIT(Theme.DEFENSE, "Esprit d'Acier", 1, 6,
            new String[]{null, "Esprit Ferme", "Esprit Tenace", "Esprit Trempé", "Esprit d'Acier", "Esprit Indomptable", "Esprit Inaltérable"},
            new String[]{null, "Durée des malédictions subies -10 %.", "Durée des malédictions subies -15 %.", "Durée des malédictions subies -20 %.", "Durée des malédictions subies -30 %.", "Durée des malédictions subies -40 %.", "Durée des malédictions subies -50 %."},
            PassiveEffects.valeur(new float[]{10f, 15f, 20f, 30f, 40f, 50f})),
    UNBENDING_SOUL(Theme.DEFENSE, "Âme Inflexible", 1, 6,
            new String[]{null, "Âme Têtue", "Âme Fière", "Âme Inflexible", "Âme Bénie", "Âme Sacrée", "Âme Intouchable"},
            new String[]{null, "5 % de chance d'ignorer une malédiction.", "8 % de chance d'ignorer une malédiction.", "12 % de chance d'ignorer une malédiction.", "16 % de chance d'ignorer une malédiction.", "22 % de chance d'ignorer une malédiction.", "30 % de chance d'ignorer une malédiction."},
            PassiveEffects.valeur(new float[]{5f, 8f, 12f, 16f, 22f, 30f})),
    HARDENED_BODY(Theme.DEFENSE, "Corps Endurci", 1, 6,
            new String[]{null, "Peau Dure", "Corps Robuste", "Corps Endurci", "Corps de Fer", "Corps d'Airain", "Corps Immuable"},
            new String[]{null, "Les malus de stats des statuts (malédictions et effets) sont réduits de 10 %.", "Les malus de stats des statuts (malédictions et effets) sont réduits de 15 %.", "Les malus de stats des statuts (malédictions et effets) sont réduits de 20 %.", "Les malus de stats des statuts (malédictions et effets) sont réduits de 30 %.", "Les malus de stats des statuts (malédictions et effets) sont réduits de 40 %.", "Les malus de stats des statuts (malédictions et effets) sont réduits de 50 %."},
            PassiveEffects.valeur(new float[]{10f, 15f, 20f, 30f, 40f, 50f})),
    RESILIENCE(Theme.DEFENSE, "Résilience", 1, 6,
            new String[]{null, "Endurant", "Coriace", "Résilient", "Increvable", "Indestructible", "Inaltérable"},
            new String[]{null, "Quand un effet de combat prend fin, tu y es immunisé pendant 5 s.", "Quand un effet de combat prend fin, tu y es immunisé pendant 8 s.", "Quand un effet de combat prend fin, tu y es immunisé pendant 10 s.", "Quand un effet de combat prend fin, tu y es immunisé pendant 13 s.", "Quand un effet de combat prend fin, tu y es immunisé pendant 16 s.", "Quand un effet de combat prend fin, tu y es immunisé pendant 20 s."},
            PassiveEffects.valeur(new float[]{5f, 8f, 10f, 13f, 16f, 20f})),
    DEFIANT_GAZE(Theme.DEFENSE, "Regard du Défi", 1, 6,
            new String[]{null, "Sang-Froid", "Nerfs Solides", "Regard Ferme", "Cœur de Lion", "Sans Peur", "Regard du Défi"},
            new String[]{null, "Durée de la Peur -20 % (immunisé à 100 %).", "Durée de la Peur -35 % (immunisé à 100 %).", "Durée de la Peur -50 % (immunisé à 100 %).", "Durée de la Peur -65 % (immunisé à 100 %).", "Durée de la Peur -80 % (immunisé à 100 %).", "Durée de la Peur -100 % (immunisé à 100 %)."},
            PassiveEffects.valeur(new float[]{20f, 35f, 50f, 65f, 80f, 100f})),
    CURSE_REFLECT(Theme.DEFENSE, "Renvoi du Mal", 1, 6,
            new String[]{null, "Contre-Charme", "Miroir Terni", "Miroir Clair", "Renvoi", "Miroir Sacré", "Retour à l'Envoyeur"},
            new String[]{null, "3 % de chance de renvoyer une malédiction à celui qui l'a lancée.", "5 % de chance de renvoyer une malédiction à celui qui l'a lancée.", "8 % de chance de renvoyer une malédiction à celui qui l'a lancée.", "11 % de chance de renvoyer une malédiction à celui qui l'a lancée.", "15 % de chance de renvoyer une malédiction à celui qui l'a lancée.", "20 % de chance de renvoyer une malédiction à celui qui l'a lancée."},
            PassiveEffects.valeur(new float[]{3f, 5f, 8f, 11f, 15f, 20f})),
    STRAIGHT_SPINE(Theme.DEFENSE, "Échine Droite", 1, 6,
            new String[]{null, "Nuque Raide", "Dos Droit", "Tête Haute", "Échine Droite", "Fierté Inébranlable", "Genou Jamais Plié"},
            new String[]{null, "L'aura de dignité d'un autre te fait plier de 1 degré(s) de moins (et ses malus avec).", "L'aura de dignité d'un autre te fait plier de 1 degré(s) de moins (et ses malus avec).", "L'aura de dignité d'un autre te fait plier de 2 degré(s) de moins (et ses malus avec).", "L'aura de dignité d'un autre te fait plier de 2 degré(s) de moins (et ses malus avec).", "L'aura de dignité d'un autre te fait plier de 3 degré(s) de moins (et ses malus avec).", "L'aura de dignité d'un autre te fait plier de 4 degré(s) de moins (et ses malus avec)."},
            PassiveEffects.valeur(new float[]{1f, 1f, 2f, 2f, 3f, 4f})),
    PECHE_ORGUEIL(Theme.PECHE, "Orgueil", 7, 7, null, new String[]{null, null, null, null, null, null, null, "+5 % de dégâts et -3 % de dégâts reçus par pièce d'armure portée (armure complète : +20 % et -12 %)."},
            new Orgueil()),
    PECHE_COLERE(Theme.PECHE, "Colère", 7, 7, null, new String[]{null, null, null, null, null, null, null, "Au-dessus de 70 % de vie : +40 % de dégâts. Chaque coup reçu d'un joueur ajoute une charge de rage (+5 % de dégâts, 6 charges, 10 s)."},
            new Colere()),
    PECHE_AVARICE(Theme.PECHE, "Avarice", 7, 7, null, new String[]{null, null, null, null, null, null, null, "+15 % de chance de butin. En tuant un joueur : 25 % de chance de lui voler un objet de sa barre d'action (recharge : 1 jour)."},
            new Avarice(), 86400f),
    PECHE_ENVIE(Theme.PECHE, "Envie", 7, 7, null, new String[]{null, null, null, null, null, null, null, "+1 % de dégâts par % de vie perdue (jusqu'à +80 %). Contre un joueur de plus haut niveau : +25 % de dégâts en plus."},
            new Envie()),
    PECHE_LUXURE(Theme.PECHE, "Luxure", 7, 7, null, new String[]{null, null, null, null, null, null, null, "+10 % de vitesse de déplacement. En tuant un joueur : tu lui voles 10 % de son or (recharge : 12 h)."},
            new Luxure(), 43200f),
    PECHE_GOURMANDISE(Theme.PECHE, "Gourmandise", 7, 7, null, new String[]{null, null, null, null, null, null, null, "Chaque joueur tué te rend 20 % de ta vie max. 25 % de chance de copier l'un de ses passifs à son rang (recharge : 1 jour)."},
            new Gourmandise()),
    PECHE_PARESSE(Theme.PECHE, "Paresse", 7, 7, null, new String[]{null, null, null, null, null, null, null, "-15 % de dégâts reçus des joueurs, et les joueurs qui te frappent sont ralentis."},
            new Paresse()),
    ANGE_HUMILITE(Theme.ANGE, "Humilité (Michaël)", 7, 7, null, new String[]{null, null, null, null, null, null, null, "+15 % de dégâts et -10 % de dégâts reçus par pièce d'armure en moins (sans armure : +60 % et -40 %)."},
            new Humilite()),
    ANGE_PATIENCE(Theme.ANGE, "Patience (Raphaël)", 7, 7, null, new String[]{null, null, null, null, null, null, null, "+5 % de dégâts et -5 % de dégâts reçus par membre de ton groupe à moins de 15 blocs (4 au plus)."},
            new Patience()),
    ANGE_TEMPERANCE(Theme.ANGE, "Tempérance (Uriel)", 7, 7, null, new String[]{null, null, null, null, null, null, null, "La main vide : +200 % de dégâts et dégâts reçus divisés par deux."},
            new Temperance()),
    ANGE_CHARITE(Theme.ANGE, "Charité (Gabriel)", 7, 7, null, new String[]{null, null, null, null, null, null, null, "Dégâts reçus divisés par 2,5. Quand tu es touché, les membres blessés de ton groupe à moins de 15 blocs récupèrent 3 % de leur vie max."},
            new Charite()),
    ANGE_BIENVEILLANCE(Theme.ANGE, "Bienveillance (Chamuel)", 7, 7, null, new String[]{null, null, null, null, null, null, null, "+10 % d'XP. Ton groupe reçoit 30 % de l'XP de tes victimes au lieu de 10 %."},
            PassiveEffects.AUCUN),
    ANGE_CHASTETE(Theme.ANGE, "Chasteté (Azraël)", 7, 7, null, new String[]{null, null, null, null, null, null, null, "Contre les monstres : +150 % de dégâts et -25 % de dégâts reçus."},
            new Chastete()),
    ANGE_DILIGENCE(Theme.ANGE, "Diligence (Métatron)", 7, 7, null, new String[]{null, null, null, null, null, null, null, "+20 % d'XP, maîtrise des passifs cinq fois plus rapide, +100 % de vitesse de déplacement."},
            new Diligence());

    /** Theme d'un passif (tri et filtre de l'interface). */
    public enum Theme {
        ATTAQUE("Attaque"), MAGIE("Magie"), DEFENSE("Défense"), VIE("Vie"), ENDURANCE("Endurance"), AGILITE("Agilité"),
        CHANCE("Chance"), PECHE("Péché capital"), ANGE("Ange");
        public final String label;
        Theme(String label) { this.label = label; }
    }

    /** Un passif a un rang donne (passifs de classe, passifs d'un joueur). */
    public record Ranked(PassiveSkill skill, int rank) {}

    /** Rang maximal d'un joueur pour un passif de serie (Legendaire). */
    public static final int MAX_RANK = 6;
    /** Rang affiche des Anges et Peches. */
    public static final int DIVINE_RANK = 7;

    private static final String[] RANK_LABELS = {"", "Commun", "Inhabituel", "Rare", "Épique", "Unique", "Légendaire", "Divin"};
    private static final String[] RANK_KEYS = {"", "COMMUN", "UNCOMMON", "RARE", "EPIQUE", "UNIQUE", "LEGENDAIRE", "DIVIN"};

    private final Theme theme;
    private final String displayName;
    private final int minRank, maxRank;
    private final String[] rankNames;
    private final String[] descriptions;
    private final IPassiveCombatSkill logic;
    private final float cooldownSeconds;

    PassiveSkill(Theme theme, String displayName, int minRank, int maxRank, String[] rankNames, String[] descriptions,
                 IPassiveCombatSkill logic) {
        this(theme, displayName, minRank, maxRank, rankNames, descriptions, logic, 0f);
    }

    PassiveSkill(Theme theme, String displayName, int minRank, int maxRank, String[] rankNames, String[] descriptions,
                 IPassiveCombatSkill logic, float cooldownSeconds) {
        this.theme = theme;
        this.displayName = displayName;
        this.minRank = minRank;
        this.maxRank = maxRank;
        this.rankNames = rankNames;
        this.descriptions = descriptions;
        this.logic = logic;
        this.cooldownSeconds = cooldownSeconds;
    }

    public Ranked r(int rank) { return new Ranked(this, clamp(rank)); }

    public String getId() { return name(); }
    public Theme getTheme() { return theme; }
    public String getDisplayName() { return displayName; }
    public int getMinRank() { return minRank; }
    public int getMaxRank() { return maxRank; }
    public IPassiveCombatSkill getLogic() { return logic; }
    /** Recharge apres un declenchement (seulement certains Peches). */
    public float getCooldownSeconds() { return cooldownSeconds; }

    /** Rang ramene entre le premier et le dernier rang de la serie. */
    public int clamp(int rank) { return Math.max(minRank, Math.min(maxRank, rank)); }

    /** Nom du rang (ancien nom du passif de ce rang : Frappe de Fureur...) ; le nom de la serie s'il n'en a pas. */
    public String getRankName(int rank) {
        int r = clamp(rank);
        return rankNames != null && rankNames[r] != null ? rankNames[r] : displayName;
    }

    /** Effet au rang donne (le plus proche si ce rang n'existe pas). */
    public String getDescription(int rank) {
        int r = clamp(rank);
        for (int i = r; i >= 1; i--) if (descriptions[i] != null) return descriptions[i];
        for (int i = r; i < descriptions.length; i++) if (descriptions[i] != null) return descriptions[i];
        return "";
    }

    public boolean hasRank(int rank) { return rank >= 1 && rank < descriptions.length && descriptions[rank] != null; }

    public static String rankLabel(int rank) { return rank >= 0 && rank < RANK_LABELS.length ? RANK_LABELS[rank] : ""; }
    /** Cle de rarete de l'interface (COMMUN, UNCOMMON...). */
    public static String rankKey(int rank) { return rank >= 0 && rank < RANK_KEYS.length ? RANK_KEYS[rank] : ""; }

    public boolean isDivine() { return theme == Theme.PECHE || theme == Theme.ANGE; }
    public boolean isPeche() { return theme == Theme.PECHE; }
    public boolean isAnge() { return theme == Theme.ANGE; }

    private static final Map<String, PassiveSkill> LOOKUP;
    static {
        Map<String, PassiveSkill> map = new HashMap<>();
        for (PassiveSkill ps : values()) map.put(ps.name(), ps);
        LOOKUP = Collections.unmodifiableMap(map);
    }

    /** Le passif de cet identifiant, ou null (sans exception). */
    public static PassiveSkill fromName(String name) { return name == null ? null : LOOKUP.get(name.toUpperCase()); }
}
