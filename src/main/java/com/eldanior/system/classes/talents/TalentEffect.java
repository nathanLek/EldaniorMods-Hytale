package com.eldanior.system.classes.talents;

/**
 * Effet d'un talent (scripts/classes/talents.py). VIT a LCK : points de caracteristique en plus (comme un titre) ;
 * CRIT, DODGE, DEF, DMG : pourcentages ajoutes a la stat finale ; SPEED : multiplicateur de vitesse de course ;
 * PASSIVE : rangs d'un passif existant (perRank rangs par rang de talent), ajoutes dans PlayerLevelData.getActivePassiveEntries.
 */
public enum TalentEffect { VIT, INT, END, STR, AGI, LCK, CRIT, DODGE, DEF, DMG, SPEED, PASSIVE }
