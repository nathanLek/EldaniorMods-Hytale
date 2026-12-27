package com.eldanior.system.config.configs;

import com.eldanior.system.config.configs.Mobs.IMobConfig;
import com.eldanior.system.config.configs.Mobs.Mobs.*; // Importe tes sous-fichiers

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MobXP {

    private static final List<IMobConfig> ALL_MOBS = new ArrayList<>();

    public static final IMobConfig DEFAULT = new IMobConfig() {
        @Override public String getKeyword() { return "default"; }
        @Override public int getXp() { return 10; }
        @Override public int getMinLevel() { return 1; }
        @Override public int getMaxLevel() { return 50; }
        @Override public boolean isInvincible() { return false; }
        @Override public String getCustomTitle() { return null; }
    };

    static {
        register(AnimalData.values());
        register(AquaticData.values());
        register(BossData.values());
        register(defaultData.values());
        register(DinosaureData.values());
        register(DragonData.values());
        register(ElementalData.values());
        register(FenData.values());
        register(FeranData.values());
        register(GoblinData.values());
        register(GolemData.values());
        register(KweebecData.values());
        register(NpcData.values());
        register(OtherMobData.values());
        register(OutlandersData.values());
        register(SaurianData.values());
        register(ScaraksData.values());
        register(SkeletonData.values());
        register(SlothianData.values());
        register(TrorkData.values());
        register(VoidData.values());
        register(ZombieData.values());

        // Trier pour que les keywords les plus longs matchent en premier
        sortBySpecificity();
    }

    private static void register(IMobConfig[] categoryMobs) {
        ALL_MOBS.addAll(Arrays.asList(categoryMobs));
    }

    // Trier par longueur de keyword decroissante (plus specifique en premier)
    private static void sortBySpecificity() {
        ALL_MOBS.sort((a, b) -> Integer.compare(b.getKeyword().length(), a.getKeyword().length()));
    }

    public static int getXpForId(String typeId) {
        return getMobDataForId(typeId).getXp();   // meme correspondance que getMobDataForId (mots-cles avec "_" ou majuscules)
    }

    public static int getTotalMobCount() {
        return (int) ALL_MOBS.stream().filter(m -> !m.isInvincible()).count();
    }

    public static int getTotalNpcCount() {
        return (int) ALL_MOBS.stream().filter(IMobConfig::isInvincible).count();
    }

    /** Correspondance deja calculee par type de PNJ (2026-12-23) : appelee a chaque coup et pour chaque PNJ toutes les 0,5 s. */
    private static final Map<String, IMobConfig> BY_ID = new ConcurrentHashMap<>();

    public static IMobConfig getMobDataForId(String typeId) {
        if (typeId == null) return DEFAULT;
        return BY_ID.computeIfAbsent(typeId, MobXP::resolve);
    }

    private static IMobConfig resolve(String typeId) {
        String cleanId = typeId.replace("_", " ").toLowerCase();

        for (IMobConfig mob : ALL_MOBS) {
            if (cleanId.contains(mob.getKeyword().replace("_", " ").toLowerCase())) {
                return mob;
            }
        }
        return DEFAULT;
    }

    public static int getMinLevelForId(String typeId) {
        return getMobDataForId(typeId).getMinLevel();   // meme correspondance que getMobDataForId (mots-cles avec "_" ou majuscules)
    }

    public static int getMaxLevelForId(String typeId) {
        return getMobDataForId(typeId).getMaxLevel();   // meme correspondance que getMobDataForId (mots-cles avec "_" ou majuscules)
    }
}