package com.eldanior.system.config;

import com.eldanior.system.skills.skillsInteraction.Metier;

import java.util.Map;
import java.util.Set;

/**
 * Configuration partagee des benchs d'artisanat.
 * Utilisee par CraftingRestrictionSystem et CraftingProgressionSystem.
 */
public final class CraftingConfig {

    private CraftingConfig() {}

    // Etablis du jeu bloques pour tous depuis le 2026-12-07 (decision de l'utilisateur : « que nos etablis ») : on fabrique
    // aux etablis d'atelier (Eldanior_Etabli_*, ateliers/Etablis) avec la competence du metier, ou chez le PNJ Artisan.
    // Seuls restent ouverts les etablis du mod qui portent un Bench du jeu (identifiants en minuscules).
    public static final Set<String> MOD_BENCHES = Set.of(
            "bench_forge_divine", "bench_class_system"
    );

    // Mapping : mot-cle du bench -> metier requis (les metiers sont sortis des passifs le 2026-11-24)
    // Utilise contains() donc matche "bench_weapon", "weapon_bench", etc.
    public static final Map<String, Metier> BENCH_SKILLS = Map.ofEntries(
            Map.entry("cooking", Metier.CRAFT_CUISINE),
            Map.entry("furnace", Metier.CRAFT_FONDERIE),
            Map.entry("armor", Metier.CRAFT_ARMURERIE),
            Map.entry("armour", Metier.CRAFT_ARMURERIE),
            Map.entry("weapon", Metier.CRAFT_FORGE_ARMES),
            Map.entry("forge_divine", Metier.CRAFT_FORGE_DIVINE),
            Map.entry("tannery", Metier.CRAFT_TANNERIE),
            Map.entry("alchemy", Metier.CRAFT_ALCHIMIE),
            Map.entry("lumbermill", Metier.CRAFT_SCIERIE),
            Map.entry("farming", Metier.CRAFT_AGRICULTURE),
            Map.entry("salvage", Metier.CRAFT_RECYCLAGE),
            Map.entry("loom", Metier.CRAFT_COUTURE)                    // 2026-12-06 : metier Couture (PNJ Artisans)
    );
}
