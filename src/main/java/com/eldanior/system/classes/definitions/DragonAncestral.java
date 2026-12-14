package com.eldanior.system.classes.definitions;

import com.eldanior.system.classes.models.ClassModel;
import com.eldanior.system.config.configs.ClassType;
import com.eldanior.system.config.configs.Rarity;
import com.eldanior.system.config.configs.WeaponMastery;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;

import java.util.List;

public final class DragonAncestral extends ClassModel {

    public DragonAncestral() {
        super(
                "dragon",
                "Dragon Ancestral",
                "Dragon Ancestral Divin",
                Rarity.DIVINE,
                ClassType.DRAGON,
                List.of(PassiveSkill.VOL.r(6)),
                List.of(WeaponMastery.ANY, WeaponMastery.SHIELD, WeaponMastery.SPEAR, WeaponMastery.STAFF, WeaponMastery.SPELLBOOK, WeaponMastery.SWORD, WeaponMastery.BOW, WeaponMastery.CLUB, WeaponMastery.AXE, WeaponMastery.MACE, WeaponMastery.FLAIL, WeaponMastery.DAGGER),
                List.of(),
                999,
                true,
                500, 500, 1500, 500, 500, 1000
        );
        runes("Rune_AvatarDragon", "Rune_AvenementBahamut");
    }
}