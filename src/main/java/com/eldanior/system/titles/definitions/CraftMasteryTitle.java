package com.eldanior.system.titles.definitions;

import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.configs.Rarity;
import com.eldanior.system.titles.enums.TitleCategory;
import com.eldanior.system.titles.models.*;

import java.util.List;

/**
 * Titre de maitrise de craft generique.
 * 9 metiers x 4 paliers = 36 titres.
 */
public class CraftMasteryTitle extends TitleModel {

    private final String skillId;
    private final int requiredProcs;

    public CraftMasteryTitle(String id, String displayName, String description,
                             Rarity rarity, String skillId, int requiredProcs) {
        super(id, displayName, description, rarity, TitleCategory.CRAFT, TitleBonus.NONE, List.of());
        this.skillId = skillId;
        this.requiredProcs = requiredProcs;
    }

    /**
     * Depuis le 2026-12-06, niveau du metier (ateliers/Profession) : Apprenti 10, Compagnon 20, Expert 30, Maitre 40 ; les anciens
     * procs comptent encore (titres deja gagnes).
     */
    @Override
    public boolean checkUnlockCondition(PlayerLevelData data) {
        if (data.getSkillProcs(skillId) >= requiredProcs) return true;
        String prof = com.eldanior.system.ateliers.Profession.ofMetier(skillId);
        return prof != null && com.eldanior.system.ateliers.Profession.valueOf(prof).level(data) >= requiredLevel();
    }

    /** Niveau de metier demande : 500 procs -> 10, 2 000 -> 20, 5 000 -> 30, 10 000 -> 40. */
    public int requiredLevel() {
        return requiredProcs >= 10000 ? 40 : requiredProcs >= 5000 ? 30 : requiredProcs >= 2000 ? 20 : 10;
    }
}
