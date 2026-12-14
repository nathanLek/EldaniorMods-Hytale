package com.eldanior.system.skills.skills.passives.Divin.Ange;

import com.eldanior.system.skills.skillsInteraction.IPassiveCombatSkill;

import com.eldanior.system.config.configs.StatConfig;

/** Diligence (Metatron, Eglise) : +100 % de vitesse ; +20 % d'XP (DeathXPSystem) et maitrise x5 (CombatStatsSystem). */
public class Diligence implements IPassiveCombatSkill {
    @Override
    public float getStatMultiplier(StatConfig stat, int rank, boolean mastered) {
        return stat == StatConfig.AGILITY_SPEED ? 2.0f : 1f;
    }
}
