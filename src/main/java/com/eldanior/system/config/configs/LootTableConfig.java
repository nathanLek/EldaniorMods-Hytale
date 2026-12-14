package com.eldanior.system.config.configs;

import com.hypixel.hytale.server.core.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public enum LootTableConfig {

    // ============================================================
    //  DONJON — Armures/armes haut tier + skills 2x (Common 2% → Divine 0.02%)
    // ============================================================
    DUNGEON_CHEST("donjon", 3600,
            new LootEntry("Eldanior_Manuel_Magie_Combat_CarreauColossal", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Volee", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Combat_TourbillonAcier", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Fracas", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Combat_LameRasoir", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Combat_FrappeVortex", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Presage", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Terre_PlanArchitecte", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Feu_PluieCometes", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_MatiereVive", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Terre_GolemsCristal", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Air_TempeteFeuilles", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Terre_EspritForet", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Bosquet", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Racines", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Petrification", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_PierrePhilosophale", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_NuageToxique", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Terre_SablesMouvants", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Rempart", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_Inversion", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Terre_PilierAscendant", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Miracle", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Enseignement", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Temps_SavoirAccelere", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_SanctuaireMineur", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Meditation", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_Decret", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Reflexion", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_NuageOrage", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_SalveArcanique", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Meteore", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Temps_BulleTemporelle", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Distorsion", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_RayonCeleste", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Prescience", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_CeintureAsteroides", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Espace_ProjectionAstrale", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Combat_LancerDePieces", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Combat_PluieDeFleches", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_VoileDeFumee", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Ruee", 1, 1, 1, 1.5),
            // --- Catalogue des armes : epees a une main (scripts/artefacts/weapon_catalog.py) ---
            new LootEntry("Artefact_Sword_Excalibur", 1, 1, 1, 0.005),
            new LootEntry("Artefact_Sword_Gram", 1, 1, 1, 0.02),
            new LootEntry("Artefact_Sword_Solarys", 1, 1, 1, 0.02),
            new LootEntry("Artefact_Sword_Katanas_Jumeaux", 1, 1, 1, 0.02),
            new LootEntry("Artefact_Mousquet_GreenColt", 1, 1, 1, 0.02),   // armes a feu : seulement par les mousquets (2026-11-15)
            new LootEntry("Artefact_Mousquet_BlackBess", 1, 1, 1, 0.02),
            new LootEntry("Artefact_Mousquet_BlueTiger", 1, 1, 1, 0.02),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Marionnette", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_PacteDeSang", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_ChainesNoires", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Hallucination", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_GalerieDesGlaces", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_MiroirTrompeur", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Phylactere", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_AmesErrantes", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_ReleveDesMorts", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_PuitsDAmes", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_MarqueFuneste", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_MeuteSpectrale", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Glace_SentinelleDeGivre", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Terre_GolemDePierre", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_EspritFollet", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_LienDAme", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_LanceDeLumiere", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_FontaineDeVie", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_SoinMineur", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_EgideRoyale", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_GlyphesFoudroyants", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_ArmeBenie", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_HaloProtecteur", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Glace_Blizzard", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_OrbeStatique", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_ChaineDEclairs", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_Decharge", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Glace_SentierDHiver", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Glace_PrisonDeGlace", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Glace_LanceDeCristal", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Glace_EclatDeGivre", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Feu_AuraDeBraise", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Feu_MarqueInfernale", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Feu_MurDeFlammes", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Flammeche", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_OndeRepulsion", 1, 1, 1, 1.5),
            // --- Artefact divin : Gungnir, la Lance d'Odin ---
            new LootEntry("Artefact_Gungnir", 1, 1, 1, 0.005),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Doppelganger", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Clonage", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_Telekinesie", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Air_Bourrasque", 1, 1, 1, 1.5),

            // --- Armures hautes (Cobalt / Thorium) ---
            new LootEntry("Armor_Cobalt_Head",          1, 1, 1, 25),
            new LootEntry("Armor_Cobalt_Chest",         1, 1, 1, 25),
            new LootEntry("Armor_Cobalt_Hands",         1, 1, 1, 25),
            new LootEntry("Armor_Cobalt_Legs",          1, 1, 1, 25),
            new LootEntry("Armor_Thorium_Head",         1, 1, 1, 18),
            new LootEntry("Armor_Thorium_Chest",        1, 1, 1, 18),
            new LootEntry("Armor_Thorium_Hands",        1, 1, 1, 18),
            new LootEntry("Armor_Thorium_Legs",         1, 1, 1, 18),

            // --- Armures épiques (Mithril / Onyxium) ---
            new LootEntry("Armor_Mithril_Head",         1, 1, 1, 10),
            new LootEntry("Armor_Mithril_Chest",        1, 1, 1, 10),
            new LootEntry("Armor_Mithril_Hands",        1, 1, 1, 10),
            new LootEntry("Armor_Mithril_Legs",         1, 1, 1, 10),
            new LootEntry("Armor_Onyxium_Head",         1, 1, 1,  7),
            new LootEntry("Armor_Onyxium_Chest",        1, 1, 1,  7),
            new LootEntry("Armor_Onyxium_Hands",        1, 1, 1,  7),
            new LootEntry("Armor_Onyxium_Legs",         1, 1, 1,  7),

            // --- Armures légendaires (Adamantite / Prisma) ---
            new LootEntry("Armor_Adamantite_Head",      1, 1, 1,  3),
            new LootEntry("Armor_Adamantite_Chest",     1, 1, 1,  3),
            new LootEntry("Armor_Adamantite_Hands",     1, 1, 1,  3),
            new LootEntry("Armor_Adamantite_Legs",      1, 1, 1,  3),
            new LootEntry("Armor_Prisma_Head",          1, 1, 1,  1),
            new LootEntry("Armor_Prisma_Chest",         1, 1, 1,  1),
            new LootEntry("Armor_Prisma_Hands",         1, 1, 1,  1),
            new LootEntry("Armor_Prisma_Legs",          1, 1, 1,  1),

            // --- Armures tissu/cuir haut tier ---
            new LootEntry("Armor_Steel_Head",           1, 1, 1, 30),
            new LootEntry("Armor_Steel_Chest",          1, 1, 1, 30),
            new LootEntry("Armor_Steel_Hands",          1, 1, 1, 30),
            new LootEntry("Armor_Steel_Legs",           1, 1, 1, 30),
            new LootEntry("Armor_Steel_Ancient_Head",   1, 1, 1, 20),
            new LootEntry("Armor_Steel_Ancient_Chest",  1, 1, 1, 20),
            new LootEntry("Armor_Steel_Ancient_Hands",  1, 1, 1, 20),
            new LootEntry("Armor_Steel_Ancient_Legs",   1, 1, 1, 20),
            new LootEntry("Armor_Leather_Raven_Head",   1, 1, 1, 22),
            new LootEntry("Armor_Leather_Raven_Chest",  1, 1, 1, 22),
            new LootEntry("Armor_Leather_Raven_Hands",  1, 1, 1, 22),
            new LootEntry("Armor_Leather_Raven_Legs",   1, 1, 1, 22),
            new LootEntry("Armor_Leather_Soft_Head",    1, 1, 1, 18),
            new LootEntry("Armor_Leather_Soft_Chest",   1, 1, 1, 18),
            new LootEntry("Armor_Leather_Soft_Hands",   1, 1, 1, 18),
            new LootEntry("Armor_Leather_Soft_Legs",    1, 1, 1, 18),
            new LootEntry("Armor_Cloth_Silk_Head",      1, 1, 1, 15),
            new LootEntry("Armor_Cloth_Silk_Chest",     1, 1, 1, 15),
            new LootEntry("Armor_Cloth_Silk_Hands",     1, 1, 1, 15),
            new LootEntry("Armor_Cloth_Silk_Legs",      1, 1, 1, 15),
            new LootEntry("Armor_Cloth_Cindercloth_Head",  1, 1, 1, 10),
            new LootEntry("Armor_Cloth_Cindercloth_Chest", 1, 1, 1, 10),
            new LootEntry("Armor_Cloth_Cindercloth_Hands", 1, 1, 1, 10),
            new LootEntry("Armor_Cloth_Cindercloth_Legs",  1, 1, 1, 10),

            // --- Armes haut tier (Cobalt / Thorium) ---
            new LootEntry("Weapon_Longsword_Cobalt",    1, 1, 1, 22),
            new LootEntry("Weapon_Longsword_Thorium",   1, 1, 1, 16),
            new LootEntry("Weapon_Axe_Cobalt",          1, 1, 1, 20),
            new LootEntry("Weapon_Axe_Thorium",         1, 1, 1, 15),
            new LootEntry("Weapon_Spear_Cobalt",        1, 1, 1, 20),
            new LootEntry("Weapon_Spear_Thorium",       1, 1, 1, 15),
            new LootEntry("Weapon_Club_Cobalt",         1, 1, 1, 18),
            new LootEntry("Weapon_Club_Thorium",        1, 1, 1, 13),
            new LootEntry("Weapon_Shield_Cobalt",       1, 1, 1, 20),
            new LootEntry("Weapon_Shield_Thorium",      1, 1, 1, 15),
            new LootEntry("Weapon_Staff_Cobalt",        1, 1, 1, 20),
            new LootEntry("Weapon_Staff_Thorium",       1, 1, 1, 15),

            // --- Armes épiques (Mithril / Onyxium) ---
            new LootEntry("Weapon_Longsword_Mithril",   1, 1, 1,  9),
            new LootEntry("Weapon_Longsword_Onyxium",   1, 1, 1,  6),
            new LootEntry("Weapon_Axe_Mithril",         1, 1, 1,  9),
            new LootEntry("Weapon_Axe_Onyxium",         1, 1, 1,  6),
            new LootEntry("Weapon_Spear_Mithril",       1, 1, 1,  9),
            new LootEntry("Weapon_Spear_Onyxium",       1, 1, 1,  6),
            new LootEntry("Weapon_Club_Mithril",        1, 1, 1,  9),
            new LootEntry("Weapon_Club_Onyxium",        1, 1, 1,  6),
            new LootEntry("Weapon_Shield_Mithril",      1, 1, 1,  9),
            new LootEntry("Weapon_Shield_Onyxium",      1, 1, 1,  6),
            new LootEntry("Weapon_Staff_Mithril",       1, 1, 1,  9),
            new LootEntry("Weapon_Staff_Onyxium",       1, 1, 1,  6),

            // --- Armes légendaires (Adamantite+) ---
            new LootEntry("Weapon_Longsword_Adamantite",        1, 1, 1, 3),
            new LootEntry("Weapon_Longsword_Adamantite_Saurian",1, 1, 1, 2),
            new LootEntry("Weapon_Axe_Adamantite",              1, 1, 1, 3),
            new LootEntry("Weapon_Spear_Adamantite",            1, 1, 1, 3),
            new LootEntry("Weapon_Spear_Adamantite_Saurian",    1, 1, 1, 2),
            new LootEntry("Weapon_Club_Adamantite",             1, 1, 1, 3),
            new LootEntry("Weapon_Club_Doomed",                 1, 1, 1, 2),
            new LootEntry("Weapon_Shield_Adamantite",           1, 1, 1, 3),
            new LootEntry("Weapon_Shield_Orbis_Knight",         1, 1, 1, 2),
            new LootEntry("Weapon_Shield_Orbis_Incandescent",   1, 1, 1, 1),
            new LootEntry("Weapon_Staff_Adamantite",            1, 1, 1, 3),

            // --- Armes spéciales / uniques ---
            new LootEntry("Weapon_Longsword_Flame",             1, 1, 1, 4),
            new LootEntry("Weapon_Longsword_Void",              1, 1, 1, 3),
            new LootEntry("Weapon_Longsword_Spectral",          1, 1, 1, 3),
            new LootEntry("Weapon_Longsword_Katana",            1, 1, 1, 3),
            new LootEntry("Weapon_Longsword_Praetorian",        1, 1, 1, 2),
            new LootEntry("Weapon_Staff_Crystal_Flame",         1, 1, 1, 5),
            new LootEntry("Weapon_Staff_Crystal_Ice",           1, 1, 1, 5),
            new LootEntry("Weapon_Staff_Frost",                 1, 1, 1, 4),
            new LootEntry("Weapon_Staff_Doomed",                1, 1, 1, 2),
            new LootEntry("Weapon_Spear_Double_Incandescent",   1, 1, 1, 2),
            new LootEntry("Weapon_Shortbow_Vampire",            1, 1, 1, 4),
            new LootEntry("Weapon_Shield_Praetorian",           1, 1, 1, 2),

            // --- Consommables ---
            new LootEntry("Potion_Health_Small",            3, 1, 3, 50),
            new LootEntry("Potion_Regen_Stamina_Small",     3, 1, 3, 45),

            // --- Compétences Common (2%) — 2x vs donjon_common ---
            new LootEntry("skill_page_arcane_strike",        1, 1, 1, 2),
            new LootEntry("skill_page_awakened_mind",        1, 1, 1, 2),
            new LootEntry("skill_page_cellular_regeneration",1, 1, 1, 2),
            new LootEntry("skill_page_combat_vigor",         1, 1, 1, 2),
            new LootEntry("skill_page_deep_slash",           1, 1, 1, 2),
            new LootEntry("skill_page_good_omen",            1, 1, 1, 2),
            new LootEntry("skill_page_haunting_thrust",      1, 1, 1, 2),
            new LootEntry("skill_page_hunter_guard",         1, 1, 1, 2),
            new LootEntry("skill_page_armor_breaker_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_calm_mind_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_cleave_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_duelist_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_duelist_swiftness",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_eagle_eye",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_executioner_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_fast_learner_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_feather_fall_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_fortune_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_giant_ward_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_green_thumb_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_guardian_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_hardened_body_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_last_stand_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_light_reflexes",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_light_step_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_lumberjack_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_mentor_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_purification_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_resilience_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_rune_flow_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_scholar_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_shadow_step_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_storm_skin_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_straight_spine_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_stun_strike_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_thorns_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_tracker",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_unshakable_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_venom_blade_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_victor_feast_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_war_banner_1",   1, 1, 1, 2), // passif-nouveau
            new LootEntry("skill_page_instinctive_strike",   1, 1, 1, 2),
            new LootEntry("skill_page_iron_resolve",         1, 1, 1, 2),
            new LootEntry("skill_page_lucky_strike",         1, 1, 1, 2),
            new LootEntry("skill_page_mana_barrier",         1, 1, 1, 2),
            new LootEntry("skill_page_mana_font",            1, 1, 1, 2),
            new LootEntry("skill_page_minor_parry",          1, 1, 1, 2),
            new LootEntry("skill_page_miracle_dodge",        1, 1, 1, 2),
            new LootEntry("skill_page_mystic_veil",          1, 1, 1, 2),
            new LootEntry("skill_page_night_vision",         1, 1, 1, 2),
            new LootEntry("skill_page_opportunist_strike",   1, 1, 1, 2),
            new LootEntry("skill_page_overflowing_power",    1, 1, 1, 2),
            new LootEntry("skill_page_pressure_point",       1, 1, 1, 2),
            new LootEntry("skill_page_second_wind",          1, 1, 1, 2),
            new LootEntry("skill_page_solid_stance",         1, 1, 1, 2),
            new LootEntry("skill_page_spiritual_siphon",     1, 1, 1, 2),
            new LootEntry("skill_page_stone_skin",           1, 1, 1, 2),
            new LootEntry("skill_page_sturdy_body",          1, 1, 1, 2),
            new LootEntry("skill_page_suppleness",           1, 1, 1, 2),
            new LootEntry("skill_page_survival_instinct",    1, 1, 1, 2),
            new LootEntry("skill_page_tireless_breath",      1, 1, 1, 2),
            new LootEntry("skill_page_treasure_hunter",      1, 1, 1, 2),
            new LootEntry("skill_page_wind_step",            1, 1, 1, 2),
            new LootEntry("skill_page_natural_recovery",     1, 1, 1, 2),
            new LootEntry("skill_page_tenacity",              1, 1, 1, 2),
            new LootEntry("skill_page_adaptive_shield",       1, 1, 1, 2),
            new LootEntry("skill_page_steel_nerves",          1, 1, 1, 2),
            new LootEntry("skill_page_robust_constitution",   1, 1, 1, 2),
            new LootEntry("skill_page_life_force",            1, 1, 1, 2),
            new LootEntry("skill_page_vital_blood",           1, 1, 1, 2),
            new LootEntry("skill_page_heart_of_oak",          1, 1, 1, 2),
            new LootEntry("skill_page_perseverance",          1, 1, 1, 2),

            // --- Compétences Uncommon (1%) — 2x vs donjon_common ---
            new LootEntry("skill_page_bronze_skin",          1, 1, 1, 1),
            new LootEntry("skill_page_armor_breaker_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_calm_mind_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_cleave_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_combatant_swiftness",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_duelist_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_executioner_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_fast_learner_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_feather_fall_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_fortune_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_giant_ward_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_green_thumb_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_guardian_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_hardened_body_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_hawk_eye",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_last_stand_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_light_step_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_lumberjack_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_master_tracker",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_mentor_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_psychic_awareness",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_purification_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_resilience_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_rune_flow_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_shadow_step_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_storm_skin_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_straight_spine_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_stun_strike_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_thorns_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_thunder_reflexes",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_unshakable_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_venom_blade_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_victor_feast_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_war_banner_2",     1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_predatory_strike",     1, 1, 1, 1),
            new LootEntry("skill_page_arcane_shield",         1, 1, 1, 1),
            new LootEntry("skill_page_astral_cloak",          1, 1, 1, 1),
            new LootEntry("skill_page_battle_frenzy",         1, 1, 1, 1),
            new LootEntry("skill_page_beast_guard",           1, 1, 1, 1),
            new LootEntry("skill_page_catlike_poise",         1, 1, 1, 1),
            new LootEntry("skill_page_critical_luck",         1, 1, 1, 1),
            new LootEntry("skill_page_danger_sense",          1, 1, 1, 1),
            new LootEntry("skill_page_enriched_blood",        1, 1, 1, 1),
            new LootEntry("skill_page_expanded_mind",         1, 1, 1, 1),
            new LootEntry("skill_page_expert_parry",          1, 1, 1, 1),
            new LootEntry("skill_page_fated_omen",            1, 1, 1, 1),
            new LootEntry("skill_page_gale_step",             1, 1, 1, 1),
            new LootEntry("skill_page_heart_of_iron",         1, 1, 1, 1),
            new LootEntry("skill_page_iron_body",             1, 1, 1, 1),
            new LootEntry("skill_page_iron_will",             1, 1, 1, 1),
            new LootEntry("skill_page_lungs_of_steel",        1, 1, 1, 1),
            new LootEntry("skill_page_mana_stream",           1, 1, 1, 1),
            new LootEntry("skill_page_overflowing_life",      1, 1, 1, 1),
            new LootEntry("skill_page_phantom_dodge",         1, 1, 1, 1),
            new LootEntry("skill_page_reactive_bulwark",      1, 1, 1, 1),
            new LootEntry("skill_page_relic_hunter",          1, 1, 1, 1),
            new LootEntry("skill_page_relentless_hunt",       1, 1, 1, 1),
            new LootEntry("skill_page_sharp_blade",           1, 1, 1, 1),
            new LootEntry("skill_page_soul_stealer",          1, 1, 1, 1),
            new LootEntry("skill_page_spellblade",            1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Enrage",                 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Terre_GroundSlam",            1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Combat_AuraBlade",             1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Fireball",               1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Glace_ChargedShot",           1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Combat_ChainHook",             1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_PoisonImbue",           1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Air_WindStrike",            1, 1, 1, 1),
            new LootEntry("skill_page_steel_constitution",    1, 1, 1, 1),
            new LootEntry("skill_page_steel_resolve",         1, 1, 1, 1),
            new LootEntry("skill_page_survivor_spirit",       1, 1, 1, 1),
            new LootEntry("skill_page_troll_blood",           1, 1, 1, 1),
            new LootEntry("skill_page_undying",               1, 1, 1, 1),
            new LootEntry("skill_page_unleashed_magic",       1, 1, 1, 1),
            new LootEntry("skill_page_unmovable_mountain",    1, 1, 1, 1),
            new LootEntry("skill_page_unyielding",            1, 1, 1, 1),
            new LootEntry("skill_page_vital_pressure",        1, 1, 1, 1),
            new LootEntry("skill_page_vital_recovery",        1, 1, 1, 1),
            new LootEntry("skill_page_axe_mastery",           1, 1, 1, 1),
            new LootEntry("skill_page_bow_mastery",           1, 1, 1, 1),
            new LootEntry("skill_page_spear_mastery",         1, 1, 1, 1),
            new LootEntry("skill_page_dagger_mastery",        1, 1, 1, 1),
            new LootEntry("skill_page_minor_sword_mastery",   1, 1, 1, 1),

            // --- Compétences Rare (0.6%) — 2x vs donjon_common ---
            new LootEntry("skill_page_acrobatic_poise",             1, 1, 1, 0.6),
            new LootEntry("skill_page_adamantine_bulwark",          1, 1, 1, 0.6),
            new LootEntry("skill_page_ancient_blood",               1, 1, 1, 0.6),
            new LootEntry("skill_page_arcane_devastation",          1, 1, 1, 0.6),
            new LootEntry("skill_page_artifact_hunter",             1, 1, 1, 0.6),
            new LootEntry("Eldanior_Parchemin_Metier_Artisanat",                   1, 1, 1, 0.6),
            new LootEntry("Eldanior_Parchemin_Metier_Cuisine",              1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Fonderie",             1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Armurerie",            1, 1, 1, 0.5),
            new LootEntry("Eldanior_Parchemin_Metier_Forge_Armes",          1, 1, 1, 0.5),
            new LootEntry("Eldanior_Parchemin_Metier_Tannerie",             1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Couture",               1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Maconnerie",            1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Ebenisterie",           1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Peche",                 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Arcanes",               1, 1, 1, 0.4),
            new LootEntry("Eldanior_Parchemin_Metier_Alchimie",             1, 1, 1, 0.5),
            new LootEntry("Eldanior_Parchemin_Metier_Scierie",              1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Agriculture",          1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Recyclage",            1, 1, 1, 0.8),
            new LootEntry("skill_page_blood_hunt",                  1, 1, 1, 0.6),
            new LootEntry("skill_page_brilliant_mind",              1, 1, 1, 0.6),
            new LootEntry("skill_page_bursting_life",               1, 1, 1, 0.6),
            new LootEntry("skill_page_combat_intuition",            1, 1, 1, 0.6),
            new LootEntry("skill_page_crimson_blade",               1, 1, 1, 0.6),
            new LootEntry("skill_page_crushing_pressure",           1, 1, 1, 0.6),
            new LootEntry("skill_page_destiny_strike",              1, 1, 1, 0.6),
            new LootEntry("skill_page_dragon_lungs",                1, 1, 1, 0.6),
            new LootEntry("skill_page_armor_breaker_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_backstab_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_calm_mind_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_cleave_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_duelist_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_eagle_vision",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_executioner_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_fast_learner_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_feather_fall_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_fortune_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_giant_ward_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_green_thumb_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_guardian_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_hardened_body_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_last_stand_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_light_step_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_lightning_reflexes",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_lumberjack_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_mentor_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_mind_reader",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_purification_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_resilience_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_rune_flow_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_shadow_step_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_storm_skin_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_straight_spine_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_stun_strike_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_thorns_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_unshakable_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_venom_blade_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_victor_feast_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_war_banner_3",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_warrior_swiftness",                 1, 1, 1, 0.6), // passif-nouveau
            new LootEntry("skill_page_fury_strike",                 1, 1, 1, 0.6),
            new LootEntry("skill_page_great_axe_mastery",           1, 1, 1, 0.6),
            new LootEntry("skill_page_halberd_mastery",             1, 1, 1, 0.6),
            new LootEntry("skill_page_heart_of_steel",              1, 1, 1, 0.6),
            new LootEntry("skill_page_hydra_blood",                 1, 1, 1, 0.6),
            new LootEntry("skill_page_iron_skin",                   1, 1, 1, 0.6),
            new LootEntry("skill_page_living_fortress",             1, 1, 1, 0.6),
            new LootEntry("skill_page_mana_fortress",               1, 1, 1, 0.6),
            new LootEntry("skill_page_mana_river",                  1, 1, 1, 0.6),
            new LootEntry("skill_page_marksman_mastery",            1, 1, 1, 0.6),
            new LootEntry("skill_page_master_parry",                1, 1, 1, 0.6),
            new LootEntry("skill_page_monster_slayer_guard",        1, 1, 1, 0.6),
            new LootEntry("skill_page_prophecy_omen",               1, 1, 1, 0.6),
            new LootEntry("skill_page_pure_magic",                  1, 1, 1, 0.6),
            new LootEntry("skill_page_shadow_blade_mastery",        1, 1, 1, 0.6),
            new LootEntry("skill_page_shadow_dodge",                1, 1, 1, 0.6),
            new LootEntry("skill_page_spirit_drain",                1, 1, 1, 0.6),
            new LootEntry("skill_page_steel_body",                  1, 1, 1, 0.6),
            new LootEntry("skill_page_storm_step",                  1, 1, 1, 0.6),
            new LootEntry("skill_page_titan_constitution",          1, 1, 1, 0.6),
            new LootEntry("skill_page_titan_resolve",               1, 1, 1, 0.6),
            new LootEntry("skill_page_unbreakable",                 1, 1, 1, 0.6),
            new LootEntry("skill_page_war_frenzy",                  1, 1, 1, 0.6),

            // --- Compétences Epic (0.2%) — 2x vs donjon_common ---
            new LootEntry("skill_page_annihilating_pressure",        1, 1, 1, 0.2),
            new LootEntry("skill_page_arcane_annihilation",          1, 1, 1, 0.2),
            new LootEntry("skill_page_arcane_supremacy",             1, 1, 1, 0.2),
            new LootEntry("skill_page_arcane_vampirism",             1, 1, 1, 0.2),
            new LootEntry("skill_page_assassin_blade_mastery",       1, 1, 1, 0.2),
            new LootEntry("skill_page_blood_frenzy",                 1, 1, 1, 0.2),
            new LootEntry("skill_page_cosmic_omen",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_death_hunt",                   1, 1, 1, 0.2),
            new LootEntry("skill_page_diamond_body",                 1, 1, 1, 0.2),
            new LootEntry("skill_page_dimensional_dodge",            1, 1, 1, 0.2),
            new LootEntry("skill_page_divine_bulwark",               1, 1, 1, 0.2),
            new LootEntry("skill_page_divine_strike",                1, 1, 1, 0.2),
            new LootEntry("skill_page_dragon_blood",                 1, 1, 1, 0.2),
            new LootEntry("skill_page_dragon_slayer_guard",          1, 1, 1, 0.2),
            new LootEntry("skill_page_dragon_spear_mastery",         1, 1, 1, 0.2),
            new LootEntry("skill_page_eternal_fortress",             1, 1, 1, 0.2),
            new LootEntry("skill_page_eternal_life",                 1, 1, 1, 0.2),
            new LootEntry("skill_page_genius_mind",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_god_constitution",             1, 1, 1, 0.2),
            new LootEntry("skill_page_god_resolve",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_gravity_defiance",             1, 1, 1, 0.2),
            new LootEntry("skill_page_heart_of_diamond",             1, 1, 1, 0.2),
            new LootEntry("skill_page_invincible",                   1, 1, 1, 0.2),
            new LootEntry("skill_page_legend_hunter",                1, 1, 1, 0.2),
            new LootEntry("skill_page_mana_citadel",                 1, 1, 1, 0.2),
            new LootEntry("skill_page_mana_ocean",                   1, 1, 1, 0.2),
            new LootEntry("skill_page_perfect_parry",                1, 1, 1, 0.2),
            new LootEntry("skill_page_phoenix_blood",                1, 1, 1, 0.2),
            new LootEntry("skill_page_armor_breaker_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_berserker_swiftness",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_calm_mind_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_cleave_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_detection_of_vital_points",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_divine_reflexes",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_duelist_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_executioner_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_fast_learner_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_feather_fall_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_fortune_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_giant_ward_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_green_thumb_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_guardian_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_hardened_body_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_last_stand_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_light_step_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_lumberjack_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_mentor_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_omniscient_vision",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_purification_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_resilience_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_rune_flow_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_shadow_step_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_soul_reader",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_storm_skin_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_straight_spine_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_stun_strike_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_thorns_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_unshakable_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_venom_blade_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_victor_feast_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_war_banner_4",               1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_seismic_strike",               1, 1, 1, 0.2),
            new LootEntry("skill_page_sniper_mastery",               1, 1, 1, 0.2),
            new LootEntry("skill_page_steel_skin",                   1, 1, 1, 0.2),
            new LootEntry("skill_page_sword_mastery",                1, 1, 1, 0.2),
            new LootEntry("skill_page_titan_lungs",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_void_blade",                   1, 1, 1, 0.2),
            new LootEntry("skill_page_void_step",                    1, 1, 1, 0.2),
            new LootEntry("skill_page_war_axe_mastery",              1, 1, 1, 0.2),
            new LootEntry("skill_page_war_prophecy",                 1, 1, 1, 0.2),

            // --- Compétences Épique additionnelles (0.2%) ---

            // --- Compétences Unique (0.1%) — 2x vs donjon_common ---
            new LootEntry("skill_page_abyss_blade",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_absolute_supremacy",           1, 1, 1, 0.1),
            new LootEntry("skill_page_arcane_oblivion",              1, 1, 1, 0.1),
            new LootEntry("skill_page_cosmic_body",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_cosmic_bulwark",               1, 1, 1, 0.1),
            new LootEntry("skill_page_cosmic_constitution",          1, 1, 1, 0.1),
            new LootEntry("skill_page_cosmic_lungs",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_cosmic_mind",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_cosmic_strike",                1, 1, 1, 0.1),
            new LootEntry("skill_page_cosmic_vampirism",             1, 1, 1, 0.1),
            new LootEntry("skill_page_dimensional_step",             1, 1, 1, 0.1),
            new LootEntry("skill_page_divine_fortress",              1, 1, 1, 0.1),
            new LootEntry("skill_page_divine_parry",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_eternal_blood",                1, 1, 1, 0.1),
            new LootEntry("skill_page_fate_vision",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_heart_of_eternity",            1, 1, 1, 0.1),
            new LootEntry("skill_page_immortal_absolute",            1, 1, 1, 0.1),
            new LootEntry("skill_page_immortal_resolve",             1, 1, 1, 0.1),
            new LootEntry("skill_page_infinite_life",                1, 1, 1, 0.1),
            new LootEntry("skill_page_legendary_axe_mastery",        1, 1, 1, 0.1),
            new LootEntry("skill_page_legendary_dagger_mastery",     1, 1, 1, 0.1),
            new LootEntry("skill_page_legendary_sniper_mastery",     1, 1, 1, 0.1),
            new LootEntry("skill_page_mana_infinity",                1, 1, 1, 0.1),
            new LootEntry("skill_page_myth_hunter",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_rage_frenzy",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_reality_dodge",                1, 1, 1, 0.1),
            new LootEntry("skill_page_soul_crushing_pressure",       1, 1, 1, 0.1),

            // --- Compétences Légendaire (0.04%) — 2x vs donjon_common ---
            new LootEntry("skill_page_arcane_genesis",               1, 1, 1, 0.04),
            new LootEntry("skill_page_celestial_constitution",       1, 1, 1, 0.04),
            new LootEntry("skill_page_celestial_fortress",           1, 1, 1, 0.04),
            new LootEntry("skill_page_celestial_immortality",        1, 1, 1, 0.04),
            new LootEntry("skill_page_celestial_lungs",              1, 1, 1, 0.04),
            new LootEntry("skill_page_celestial_parry",              1, 1, 1, 0.04),
            new LootEntry("skill_page_celestial_step",               1, 1, 1, 0.04),
            new LootEntry("skill_page_divin_axe_mastery",            1, 1, 1, 0.04),
            new LootEntry("skill_page_divin_dagger_mastery",         1, 1, 1, 0.04),
            new LootEntry("skill_page_eternity_resolve",             1, 1, 1, 0.04),
            new LootEntry("skill_page_genesis_blood",                1, 1, 1, 0.04),
            new LootEntry("skill_page_genesis_bulwark",              1, 1, 1, 0.04),
            new LootEntry("skill_page_genesis_edge",                 1, 1, 1, 0.04),
            new LootEntry("skill_page_genesis_strike",               1, 1, 1, 0.04),
            new LootEntry("skill_page_heart_of_genesis",             1, 1, 1, 0.04),
            new LootEntry("skill_page_infinite_mind",                1, 1, 1, 0.04),
            new LootEntry("skill_page_infinite_vampirism",           1, 1, 1, 0.04),
            new LootEntry("skill_page_time_dodge",                   1, 1, 1, 0.04),

            // --- Compétences Divin (0.02%) — 2x vs donjon_common ---

            // --- Skills Divins : 7 Péchés Capitaux + 7 Anges (0.01%) ---
            new LootEntry("skill_page_peche_orgueil",          1, 1, 1, 0.01),
            new LootEntry("skill_page_peche_colere",           1, 1, 1, 0.01),
            new LootEntry("skill_page_peche_avarice",          1, 1, 1, 0.01),
            new LootEntry("skill_page_peche_envie",            1, 1, 1, 0.01),
            new LootEntry("skill_page_peche_luxure",           1, 1, 1, 0.01),
            new LootEntry("skill_page_peche_gourmandise",      1, 1, 1, 0.01),
            new LootEntry("skill_page_peche_paresse",          1, 1, 1, 0.01),
            new LootEntry("skill_page_ange_humilite",          1, 1, 1, 0.01),
            new LootEntry("skill_page_ange_patience",          1, 1, 1, 0.01),
            new LootEntry("skill_page_ange_temperance",        1, 1, 1, 0.01),
            new LootEntry("skill_page_ange_charite",           1, 1, 1, 0.01),
            new LootEntry("skill_page_ange_bienveillance",     1, 1, 1, 0.01),
            new LootEntry("skill_page_ange_chastete",          1, 1, 1, 0.01),
            new LootEntry("skill_page_ange_diligence",         1, 1, 1, 0.01),

            // --- Consommables stats ---
            new LootEntry("Consomable_Stat_Force_One",         1, 1, 1, 2),
            new LootEntry("Consomable_Stat_Vitalite_One",      1, 1, 1, 2),
            new LootEntry("Consomable_Stat_Intelligence_One",  1, 1, 1, 2),
            new LootEntry("Consomable_Stat_Endurance_One",     1, 1, 1, 2),
            new LootEntry("Consomable_Stat_Agilite_One",       1, 1, 1, 2),
            new LootEntry("Consomable_Stat_Chance_One",        1, 1, 1, 2),
            new LootEntry("Consomable_Stat_Force_Five",        1, 1, 1, 0.3),
            new LootEntry("Consomable_Stat_Vitalite_Five",     1, 1, 1, 0.3),
            new LootEntry("Consomable_Stat_Intelligence_Five", 1, 1, 1, 0.3),
            new LootEntry("Consomable_Stat_Endurance_Five",    1, 1, 1, 0.3),
            new LootEntry("Consomable_Stat_Agilite_Five",      1, 1, 1, 0.3),
            new LootEntry("Consomable_Stat_Chance_Five",       1, 1, 1, 0.3),
            new LootEntry("Consomable_Stat_Force_Ten",         1, 1, 1, 0.05),
            new LootEntry("Consomable_Stat_Vitalite_Ten",      1, 1, 1, 0.05),
            new LootEntry("Consomable_Stat_Intelligence_Ten",  1, 1, 1, 0.05),
            new LootEntry("Consomable_Stat_Endurance_Ten",     1, 1, 1, 0.05),
            new LootEntry("Consomable_Stat_Agilite_Ten",       1, 1, 1, 0.05),
            new LootEntry("Consomable_Stat_Chance_Ten",        1, 1, 1, 0.05),
            new LootEntry("Elixir_Guerrier",                   1, 1, 1, 0.2),
            new LootEntry("Elixir_Assassin",                   1, 1, 1, 0.2),
            new LootEntry("Elixir_Mage",                       1, 1, 1, 0.2),
            new LootEntry("Elixir_Archer",                     1, 1, 1, 0.2),
            new LootEntry("Elixir_Complet",                    1, 1, 1, 0.05),
            new LootEntry("Tome_Experience",                   1, 1, 1, 1),

            // --- Armes avancees manquantes ---
            new LootEntry("Weapon_Wand_Stoneskin",         1, 1, 1, 12),
            new LootEntry("Weapon_Wand_Tribal",            1, 1, 1, 12),
            new LootEntry("Weapon_Shield_Doomed",          1, 1, 1, 10),

            // --- Armure Diving ---
            new LootEntry("Armor_Diving_Crude_Head",       1, 1, 1, 10),
            new LootEntry("Armor_Diving_Crude_Chest",      1, 1, 1, 10),
            new LootEntry("Armor_Diving_Crude_Hands",      1, 1, 1, 10),
            new LootEntry("Armor_Diving_Crude_Legs",       1, 1, 1, 10),

            // --- Bombes avancees ---
            new LootEntry("Weapon_Bomb_Continuous",        3, 1, 2, 15),
            new LootEntry("Weapon_Bomb_Large_Fire",        3, 1, 2, 12),

            // --- Fleches speciales ---
            new LootEntry("Weapon_Arrow_Trueshot",         5, 1, 3, 15),

            // --- Outils avances ---
            new LootEntry("Tool_Repair_Kit_Iron",          1, 1, 1, 12),
            new LootEntry("Tool_Repair_Kit_Rare",          1, 1, 1, 5),
            new LootEntry("Tool_Hatchet_Iron",             1, 1, 1, 10),
            new LootEntry("Tool_Pickaxe_Iron",             1, 1, 1, 10),
            new LootEntry("Tool_Hatchet_Cobalt",           1, 1, 1, 6),
            new LootEntry("Tool_Pickaxe_Cobalt",           1, 1, 1, 6),

            // --- Plantes tier 2-3 ---
            new LootEntry("Plant_Crop_Health2",            3, 1, 2, 15),
            new LootEntry("Plant_Crop_Health3",            3, 1, 1, 8),
            new LootEntry("Plant_Crop_Mana2",              3, 1, 2, 15),
            new LootEntry("Plant_Crop_Mana3",              3, 1, 1, 8),
            new LootEntry("Plant_Crop_Stamina2",           3, 1, 2, 15),
            new LootEntry("Plant_Crop_Stamina3",           3, 1, 1, 8),

            // --- Healing Totem ---
            new LootEntry("Weapon_Deployable_Healing_Totem", 1, 1, 1, 3),

            // --- Potions avancees ---
            new LootEntry("Potion_Health_Greater",         3, 1, 2, 20),
            new LootEntry("Potion_Health_Large",           3, 1, 2, 12),
            new LootEntry("Potion_Mana",                   3, 1, 2, 18),
            new LootEntry("Potion_Mana_Large",             3, 1, 1, 10),
            new LootEntry("Potion_Stamina_Greater",        3, 1, 2, 15),
            new LootEntry("Potion_Regen_Health_Large",     3, 1, 1, 12),
            new LootEntry("Potion_Regen_Mana_Large",       3, 1, 1, 10),
            new LootEntry("Potion_Regen_Stamina_Large",    3, 1, 1, 10),
            new LootEntry("Potion_Antidote",               3, 1, 2, 15),
            new LootEntry("Potion_Purify",                 3, 1, 1, 10),

            // --- Nourriture cuisinee ---
            new LootEntry("Food_Kebab_Meat",               3, 1, 2, 20),
            new LootEntry("Food_Kebab_Fruit",              3, 1, 2, 18),
            new LootEntry("Food_Pie_Meat",                 3, 1, 1, 12),
            new LootEntry("Food_Pie_Apple",                3, 1, 1, 12),
            new LootEntry("Food_Salad_Caesar",             3, 1, 1, 10),
            new LootEntry("Food_Fish_Grilled",             3, 1, 2, 15),
            new LootEntry("Food_Wildmeat_Cooked",          3, 1, 2, 15),

            // --- Clé donjon (rare) ---
            new LootEntry("PortalKey_Dungeon_V1",            1, 1, 1, 5)
    ),

    // ============================================================
    //  DONJON COMMON — Armures/armes bas tier + skills (Common 5% → Rare 1%)
    // ============================================================
    DUNGEON_COMMON_CHEST("donjon_common", 2880,
            new LootEntry("Eldanior_Manuel_Magie_Combat_CarreauColossal", 1, 1, 1, 0.6),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Volee", 1, 1, 1, 0.6),
            new LootEntry("Eldanior_Manuel_Magie_Combat_TourbillonAcier", 1, 1, 1, 0.6),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Fracas", 1, 1, 1, 0.6),
            new LootEntry("Eldanior_Manuel_Magie_Combat_LameRasoir", 1, 1, 1, 0.6),
            new LootEntry("Eldanior_Manuel_Magie_Combat_FrappeVortex", 1, 1, 1, 0.6),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Racines", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Terre_SablesMouvants", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Miracle", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Meditation", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_SalveArcanique", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Espace_ProjectionAstrale", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Combat_LancerDePieces", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Combat_PluieDeFleches", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_VoileDeFumee", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Ruee", 1, 1, 1, 1.0),
            // --- Catalogue des armes : epees a une main (scripts/artefacts/weapon_catalog.py) ---
            new LootEntry("Eldanior_Weapon_Sword_Fer", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Courte", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Entrainement", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Sabre_Soldat", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Bronze", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Lame_Garde", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Fer_Usee", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Mercenaire", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_ChainesNoires", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_MiroirTrompeur", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_AmesErrantes", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_ReleveDesMorts", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_PuitsDAmes", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_MarqueFuneste", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_MeuteSpectrale", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Glace_SentinelleDeGivre", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Terre_GolemDePierre", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_EspritFollet", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_LienDAme", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_LanceDeLumiere", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_FontaineDeVie", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_SoinMineur", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_EgideRoyale", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_GlyphesFoudroyants", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_ArmeBenie", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_HaloProtecteur", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_OrbeStatique", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_ChaineDEclairs", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_Decharge", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Glace_SentierDHiver", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Glace_PrisonDeGlace", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Glace_LanceDeCristal", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Glace_EclatDeGivre", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Feu_AuraDeBraise", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Feu_MarqueInfernale", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Feu_MurDeFlammes", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Flammeche", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_OndeRepulsion", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Air_Bourrasque", 1, 1, 1, 1.0),

            // --- Armures bois / cuivre / bronze ---
            new LootEntry("Armor_Wood_Head",            1, 1, 1, 30),
            new LootEntry("Armor_Wood_Chest",           1, 1, 1, 30),
            new LootEntry("Armor_Wood_Hands",           1, 1, 1, 30),
            new LootEntry("Armor_Wood_Legs",            1, 1, 1, 30),
            new LootEntry("Armor_Copper_Head",          1, 1, 1, 25),
            new LootEntry("Armor_Copper_Chest",         1, 1, 1, 25),
            new LootEntry("Armor_Copper_Hands",         1, 1, 1, 25),
            new LootEntry("Armor_Copper_Legs",          1, 1, 1, 25),
            new LootEntry("Armor_Bronze_Head",          1, 1, 1, 20),
            new LootEntry("Armor_Bronze_Chest",         1, 1, 1, 20),
            new LootEntry("Armor_Bronze_Hands",         1, 1, 1, 20),
            new LootEntry("Armor_Bronze_Legs",          1, 1, 1, 20),
            new LootEntry("Armor_Bronze_Ornate_Head",   1, 1, 1, 10),
            new LootEntry("Armor_Bronze_Ornate_Chest",  1, 1, 1, 10),
            new LootEntry("Armor_Bronze_Ornate_Hands",  1, 1, 1, 10),

            // --- Armures fer ---
            new LootEntry("Armor_Iron_Head",            1, 1, 1, 18),
            new LootEntry("Armor_Iron_Chest",           1, 1, 1, 18),
            new LootEntry("Armor_Iron_Hands",           1, 1, 1, 18),
            new LootEntry("Armor_Iron_Legs",            1, 1, 1, 18),

            // --- Armures cuir léger / moyen / lourd ---
            new LootEntry("Armor_Leather_Light_Head",   1, 1, 1, 35),
            new LootEntry("Armor_Leather_Light_Chest",  1, 1, 1, 35),
            new LootEntry("Armor_Leather_Light_Hands",  1, 1, 1, 35),
            new LootEntry("Armor_Leather_Light_Legs",   1, 1, 1, 35),
            new LootEntry("Armor_Leather_Medium_Head",  1, 1, 1, 25),
            new LootEntry("Armor_Leather_Medium_Chest", 1, 1, 1, 25),
            new LootEntry("Armor_Leather_Medium_Hands", 1, 1, 1, 25),
            new LootEntry("Armor_Leather_Medium_Legs",  1, 1, 1, 25),
            new LootEntry("Armor_Leather_Heavy_Head",   1, 1, 1, 15),
            new LootEntry("Armor_Leather_Heavy_Chest",  1, 1, 1, 15),
            new LootEntry("Armor_Leather_Heavy_Hands",  1, 1, 1, 15),
            new LootEntry("Armor_Leather_Heavy_Legs",   1, 1, 1, 15),

            // --- Armures tissu (Cotton / Lin / Laine) ---
            new LootEntry("Armor_Cloth_Cotton_Head",    1, 1, 1, 30),
            new LootEntry("Armor_Cloth_Cotton_Chest",   1, 1, 1, 30),
            new LootEntry("Armor_Cloth_Cotton_Hands",   1, 1, 1, 30),
            new LootEntry("Armor_Cloth_Cotton_Legs",    1, 1, 1, 30),
            new LootEntry("Armor_Cloth_Linen_Head",     1, 1, 1, 25),
            new LootEntry("Armor_Cloth_Linen_Chest",    1, 1, 1, 25),
            new LootEntry("Armor_Cloth_Linen_Hands",    1, 1, 1, 25),
            new LootEntry("Armor_Cloth_Linen_Legs",     1, 1, 1, 25),
            new LootEntry("Armor_Cloth_Wool_Head",      1, 1, 1, 20),
            new LootEntry("Armor_Cloth_Wool_Chest",     1, 1, 1, 20),
            new LootEntry("Armor_Cloth_Wool_Hands",     1, 1, 1, 20),
            new LootEntry("Armor_Cloth_Wool_Legs",      1, 1, 1, 20),

            // --- Armes brutes (Crude / Wood / Scrap) ---
            new LootEntry("Weapon_Sword_Crude",         1, 1, 1, 55),
            new LootEntry("Weapon_Axe_Crude",           1, 1, 1, 55),
            new LootEntry("Weapon_Longsword_Crude",     1, 1, 1, 50),
            new LootEntry("Weapon_Club_Crude",          1, 1, 1, 50),
            new LootEntry("Weapon_Spear_Crude",         1, 1, 1, 50),
            new LootEntry("Weapon_Daggers_Crude",       1, 1, 1, 50),
            new LootEntry("Weapon_Mace_Crude",          1, 1, 1, 45),
            new LootEntry("Weapon_Battleaxe_Crude",     1, 1, 1, 45),
            new LootEntry("Weapon_Battleaxe_Wood_Fence",1, 1, 1, 40),
            new LootEntry("Weapon_Shield_Rusty",        1, 1, 1, 50),
            new LootEntry("Weapon_Shield_Wood",         1, 1, 1, 45),
            new LootEntry("Weapon_Shield_Scrap",        1, 1, 1, 40),
            new LootEntry("Weapon_Staff_Wood",          1, 1, 1, 40),
            new LootEntry("Weapon_Staff_Wood_Rotten",   1, 1, 1, 30),

            // --- Armes cuivre ---
            new LootEntry("Weapon_Sword_Copper",        1, 1, 1, 40),
            new LootEntry("Weapon_Axe_Copper",          1, 1, 1, 40),
            new LootEntry("Weapon_Longsword_Copper",    1, 1, 1, 35),
            new LootEntry("Weapon_Club_Copper",         1, 1, 1, 35),
            new LootEntry("Weapon_Spear_Copper",        1, 1, 1, 35),
            new LootEntry("Weapon_Daggers_Copper",      1, 1, 1, 35),
            new LootEntry("Weapon_Mace_Copper",         1, 1, 1, 30),
            new LootEntry("Weapon_Battleaxe_Copper",    1, 1, 1, 30),
            new LootEntry("Weapon_Shield_Copper",       1, 1, 1, 32),
            new LootEntry("Weapon_Staff_Copper",        1, 1, 1, 28),
            new LootEntry("Weapon_Staff_Bronze",        1, 1, 1, 22),

            // --- Armes fer ---
            new LootEntry("Weapon_Axe_Iron",            1, 1, 1, 25),
            new LootEntry("Weapon_Axe_Iron_Rusty",      1, 1, 1, 30),
            new LootEntry("Weapon_Longsword_Iron",      1, 1, 1, 22),
            new LootEntry("Weapon_Club_Iron",           1, 1, 1, 22),
            new LootEntry("Weapon_Spear_Iron",          1, 1, 1, 22),
            new LootEntry("Weapon_Spear_Bronze",        1, 1, 1, 28),
            new LootEntry("Weapon_Shield_Iron",         1, 1, 1, 22),
            new LootEntry("Weapon_Staff_Iron",          1, 1, 1, 20),

            // --- Armes tribales / spéciales communes ---
            new LootEntry("Weapon_Axe_Tribal",          1, 1, 1, 35),
            new LootEntry("Weapon_Longsword_Tribal",    1, 1, 1, 28),
            new LootEntry("Weapon_Club_Tribal",         1, 1, 1, 28),
            new LootEntry("Weapon_Spear_Tribal",        1, 1, 1, 28),
            new LootEntry("Weapon_Battleaxe_Scarab",    1, 1, 1, 15),
            new LootEntry("Weapon_Longsword_Scarab",    1, 1, 1, 12),

            // --- Arcs et flèches ---
            new LootEntry("Weapon_Shortbow_Bomb",       1, 1, 1, 25),
            new LootEntry("Weapon_Shortbow_Combat",     1, 1, 1, 20),
            new LootEntry("Weapon_Arrow_Crude",         1, 1, 15, 60),
            new LootEntry("Weapon_Arrow_Clearshot",     1, 1, 15, 45),
            new LootEntry("Weapon_Arrow_Iron",          1, 1, 15, 30),

            // --- Consommables ---
            new LootEntry("Potion_Health_Small",        3, 1, 3, 50),
            new LootEntry("Potion_Regen_Stamina_Small", 3, 1, 3, 45),
            new LootEntry("Plant_Fruit_Apple",          5, 1, 10, 65),
            new LootEntry("Food_Chicken_Raw",           3, 1, 5,  55),

            // --- Compétences Common (1%) ---
            new LootEntry("skill_page_arcane_strike",        1, 1, 1, 1),
            new LootEntry("skill_page_awakened_mind",        1, 1, 1, 1),
            new LootEntry("skill_page_cellular_regeneration",1, 1, 1, 1),
            new LootEntry("skill_page_combat_vigor",         1, 1, 1, 1),
            new LootEntry("skill_page_deep_slash",           1, 1, 1, 1),
            new LootEntry("skill_page_good_omen",            1, 1, 1, 1),
            new LootEntry("skill_page_haunting_thrust",      1, 1, 1, 1),
            new LootEntry("skill_page_hunter_guard",         1, 1, 1, 1),
            new LootEntry("skill_page_armor_breaker_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_calm_mind_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_cleave_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_duelist_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_duelist_swiftness",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_eagle_eye",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_executioner_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_fast_learner_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_feather_fall_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_fortune_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_giant_ward_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_green_thumb_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_guardian_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_hardened_body_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_last_stand_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_light_reflexes",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_light_step_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_lumberjack_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_mentor_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_purification_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_resilience_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_rune_flow_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_scholar_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_shadow_step_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_storm_skin_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_straight_spine_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_stun_strike_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_thorns_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_tracker",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_unshakable_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_venom_blade_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_victor_feast_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_war_banner_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_instinctive_strike",   1, 1, 1, 1),
            new LootEntry("skill_page_iron_resolve",         1, 1, 1, 1),
            new LootEntry("skill_page_lucky_strike",         1, 1, 1, 1),
            new LootEntry("skill_page_mana_barrier",         1, 1, 1, 1),
            new LootEntry("skill_page_mana_font",            1, 1, 1, 1),
            new LootEntry("skill_page_minor_parry",          1, 1, 1, 1),
            new LootEntry("skill_page_miracle_dodge",        1, 1, 1, 1),
            new LootEntry("skill_page_mystic_veil",          1, 1, 1, 1),
            new LootEntry("skill_page_night_vision",         1, 1, 1, 1),
            new LootEntry("skill_page_opportunist_strike",   1, 1, 1, 1),
            new LootEntry("skill_page_overflowing_power",    1, 1, 1, 1),
            new LootEntry("skill_page_pressure_point",       1, 1, 1, 1),
            new LootEntry("skill_page_second_wind",          1, 1, 1, 1),
            new LootEntry("skill_page_solid_stance",         1, 1, 1, 1),
            new LootEntry("skill_page_spiritual_siphon",     1, 1, 1, 1),
            new LootEntry("skill_page_stone_skin",           1, 1, 1, 1),
            new LootEntry("skill_page_sturdy_body",          1, 1, 1, 1),
            new LootEntry("skill_page_suppleness",           1, 1, 1, 1),
            new LootEntry("skill_page_survival_instinct",    1, 1, 1, 1),
            new LootEntry("skill_page_tireless_breath",      1, 1, 1, 1),
            new LootEntry("skill_page_treasure_hunter",      1, 1, 1, 1),
            new LootEntry("skill_page_wind_step",            1, 1, 1, 1),
            new LootEntry("skill_page_natural_recovery",     1, 1, 1, 1),
            new LootEntry("skill_page_tenacity",              1, 1, 1, 1),
            new LootEntry("skill_page_adaptive_shield",       1, 1, 1, 1),
            new LootEntry("skill_page_steel_nerves",          1, 1, 1, 1),
            new LootEntry("skill_page_robust_constitution",   1, 1, 1, 1),
            new LootEntry("skill_page_life_force",            1, 1, 1, 1),
            new LootEntry("skill_page_vital_blood",           1, 1, 1, 1),
            new LootEntry("skill_page_heart_of_oak",          1, 1, 1, 1),
            new LootEntry("skill_page_perseverance",          1, 1, 1, 1),

            // --- Compétences Uncommon (0.5%) ---
            new LootEntry("skill_page_bronze_skin",          1, 1, 1, 0.5),
            new LootEntry("skill_page_armor_breaker_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_calm_mind_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_cleave_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_combatant_swiftness",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_duelist_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_executioner_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_fast_learner_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_feather_fall_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_fortune_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_giant_ward_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_green_thumb_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_guardian_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_hardened_body_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_hawk_eye",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_last_stand_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_light_step_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_lumberjack_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_master_tracker",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_mentor_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_psychic_awareness",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_purification_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_resilience_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_rune_flow_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_shadow_step_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_storm_skin_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_straight_spine_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_stun_strike_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_thorns_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_thunder_reflexes",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_unshakable_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_venom_blade_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_victor_feast_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_war_banner_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_predatory_strike",     1, 1, 1, 0.5),
            new LootEntry("skill_page_arcane_shield",         1, 1, 1, 0.5),
            new LootEntry("skill_page_astral_cloak",          1, 1, 1, 0.5),
            new LootEntry("skill_page_battle_frenzy",         1, 1, 1, 0.5),
            new LootEntry("skill_page_beast_guard",           1, 1, 1, 0.5),
            new LootEntry("skill_page_catlike_poise",         1, 1, 1, 0.5),
            new LootEntry("skill_page_critical_luck",         1, 1, 1, 0.5),
            new LootEntry("skill_page_danger_sense",          1, 1, 1, 0.5),
            new LootEntry("skill_page_enriched_blood",        1, 1, 1, 0.5),
            new LootEntry("skill_page_expanded_mind",         1, 1, 1, 0.5),
            new LootEntry("skill_page_expert_parry",          1, 1, 1, 0.5),
            new LootEntry("skill_page_fated_omen",            1, 1, 1, 0.5),
            new LootEntry("skill_page_gale_step",             1, 1, 1, 0.5),
            new LootEntry("skill_page_heart_of_iron",         1, 1, 1, 0.5),
            new LootEntry("skill_page_iron_body",             1, 1, 1, 0.5),
            new LootEntry("skill_page_iron_will",             1, 1, 1, 0.5),
            new LootEntry("skill_page_lungs_of_steel",        1, 1, 1, 0.5),
            new LootEntry("skill_page_mana_stream",           1, 1, 1, 0.5),
            new LootEntry("skill_page_overflowing_life",      1, 1, 1, 0.5),
            new LootEntry("skill_page_phantom_dodge",         1, 1, 1, 0.5),
            new LootEntry("skill_page_reactive_bulwark",      1, 1, 1, 0.5),
            new LootEntry("skill_page_relic_hunter",          1, 1, 1, 0.5),
            new LootEntry("skill_page_relentless_hunt",       1, 1, 1, 0.5),
            new LootEntry("skill_page_sharp_blade",           1, 1, 1, 0.5),
            new LootEntry("skill_page_soul_stealer",          1, 1, 1, 0.5),
            new LootEntry("skill_page_spellblade",            1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Enrage",                 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_GroundSlam",            1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Combat_AuraBlade",             1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Fireball",               1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Glace_ChargedShot",           1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Combat_ChainHook",             1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_PoisonImbue",           1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Air_WindStrike",            1, 1, 1, 0.5),
            new LootEntry("skill_page_steel_constitution",    1, 1, 1, 0.5),
            new LootEntry("skill_page_steel_resolve",         1, 1, 1, 0.5),
            new LootEntry("skill_page_survivor_spirit",       1, 1, 1, 0.5),
            new LootEntry("skill_page_troll_blood",           1, 1, 1, 0.5),
            new LootEntry("skill_page_undying",               1, 1, 1, 0.5),
            new LootEntry("skill_page_unleashed_magic",       1, 1, 1, 0.5),
            new LootEntry("skill_page_unmovable_mountain",    1, 1, 1, 0.5),
            new LootEntry("skill_page_unyielding",            1, 1, 1, 0.5),
            new LootEntry("skill_page_vital_pressure",        1, 1, 1, 0.5),
            new LootEntry("skill_page_vital_recovery",        1, 1, 1, 0.5),
            new LootEntry("skill_page_axe_mastery",           1, 1, 1, 0.5),
            new LootEntry("skill_page_bow_mastery",           1, 1, 1, 0.5),
            new LootEntry("skill_page_spear_mastery",         1, 1, 1, 0.5),
            new LootEntry("skill_page_dagger_mastery",        1, 1, 1, 0.5),
            new LootEntry("skill_page_minor_sword_mastery",   1, 1, 1, 0.5),

            // --- Compétences Rare (0.2%) ---
            new LootEntry("skill_page_acrobatic_poise",             1, 1, 1, 0.2),
            new LootEntry("skill_page_adamantine_bulwark",          1, 1, 1, 0.2),
            new LootEntry("skill_page_ancient_blood",               1, 1, 1, 0.2),
            new LootEntry("skill_page_arcane_devastation",          1, 1, 1, 0.2),
            new LootEntry("skill_page_artifact_hunter",             1, 1, 1, 0.2),
            new LootEntry("Eldanior_Parchemin_Metier_Artisanat",                   1, 1, 1, 0.2),
            new LootEntry("Eldanior_Parchemin_Metier_Cuisine",              1, 1, 1, 0.6),
            new LootEntry("Eldanior_Parchemin_Metier_Fonderie",             1, 1, 1, 0.6),
            new LootEntry("Eldanior_Parchemin_Metier_Armurerie",            1, 1, 1, 0.4),
            new LootEntry("Eldanior_Parchemin_Metier_Forge_Armes",          1, 1, 1, 0.4),
            new LootEntry("Eldanior_Parchemin_Metier_Tannerie",             1, 1, 1, 0.6),
            new LootEntry("Eldanior_Parchemin_Metier_Couture",               1, 1, 1, 0.6),
            new LootEntry("Eldanior_Parchemin_Metier_Maconnerie",            1, 1, 1, 0.6),
            new LootEntry("Eldanior_Parchemin_Metier_Ebenisterie",           1, 1, 1, 0.6),
            new LootEntry("Eldanior_Parchemin_Metier_Peche",                 1, 1, 1, 0.6),
            new LootEntry("Eldanior_Parchemin_Metier_Arcanes",               1, 1, 1, 0.3),
            new LootEntry("Eldanior_Parchemin_Metier_Alchimie",             1, 1, 1, 0.4),
            new LootEntry("Eldanior_Parchemin_Metier_Scierie",              1, 1, 1, 0.6),
            new LootEntry("Eldanior_Parchemin_Metier_Agriculture",          1, 1, 1, 0.6),
            new LootEntry("Eldanior_Parchemin_Metier_Recyclage",            1, 1, 1, 0.6),
            new LootEntry("skill_page_blood_hunt",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_brilliant_mind",              1, 1, 1, 0.2),
            new LootEntry("skill_page_bursting_life",               1, 1, 1, 0.2),
            new LootEntry("skill_page_combat_intuition",            1, 1, 1, 0.2),
            new LootEntry("skill_page_crimson_blade",               1, 1, 1, 0.2),
            new LootEntry("skill_page_crushing_pressure",           1, 1, 1, 0.2),
            new LootEntry("skill_page_destiny_strike",              1, 1, 1, 0.2),
            new LootEntry("skill_page_dragon_lungs",                1, 1, 1, 0.2),
            new LootEntry("skill_page_armor_breaker_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_backstab_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_calm_mind_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_cleave_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_duelist_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_eagle_vision",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_executioner_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_fast_learner_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_feather_fall_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_fortune_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_giant_ward_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_green_thumb_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_guardian_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_hardened_body_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_last_stand_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_light_step_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_lightning_reflexes",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_lumberjack_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_mentor_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_mind_reader",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_purification_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_resilience_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_rune_flow_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_shadow_step_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_storm_skin_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_straight_spine_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_stun_strike_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_thorns_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_unshakable_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_venom_blade_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_victor_feast_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_war_banner_3",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_warrior_swiftness",                 1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_fury_strike",                 1, 1, 1, 0.2),
            new LootEntry("skill_page_great_axe_mastery",           1, 1, 1, 0.2),
            new LootEntry("skill_page_halberd_mastery",             1, 1, 1, 0.2),
            new LootEntry("skill_page_heart_of_steel",              1, 1, 1, 0.2),
            new LootEntry("skill_page_hydra_blood",                 1, 1, 1, 0.2),
            new LootEntry("skill_page_iron_skin",                   1, 1, 1, 0.2),
            new LootEntry("skill_page_living_fortress",             1, 1, 1, 0.2),
            new LootEntry("skill_page_mana_fortress",               1, 1, 1, 0.2),
            new LootEntry("skill_page_mana_river",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_marksman_mastery",            1, 1, 1, 0.2),
            new LootEntry("skill_page_master_parry",                1, 1, 1, 0.2),
            new LootEntry("skill_page_monster_slayer_guard",        1, 1, 1, 0.2),
            new LootEntry("skill_page_prophecy_omen",               1, 1, 1, 0.2),
            new LootEntry("skill_page_pure_magic",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_shadow_blade_mastery",        1, 1, 1, 0.2),
            new LootEntry("skill_page_shadow_dodge",                1, 1, 1, 0.2),
            new LootEntry("skill_page_spirit_drain",                1, 1, 1, 0.2),
            new LootEntry("skill_page_steel_body",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_storm_step",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_titan_constitution",          1, 1, 1, 0.2),
            new LootEntry("skill_page_titan_resolve",               1, 1, 1, 0.2),
            new LootEntry("skill_page_unbreakable",                 1, 1, 1, 0.2),
            new LootEntry("skill_page_war_frenzy",                  1, 1, 1, 0.2),

            // --- Compétences Epic (0.1%) ---
            new LootEntry("skill_page_annihilating_pressure",        1, 1, 1, 0.1),
            new LootEntry("skill_page_arcane_annihilation",          1, 1, 1, 0.1),
            new LootEntry("skill_page_arcane_supremacy",             1, 1, 1, 0.1),
            new LootEntry("skill_page_arcane_vampirism",             1, 1, 1, 0.1),
            new LootEntry("skill_page_assassin_blade_mastery",       1, 1, 1, 0.1),
            new LootEntry("skill_page_blood_frenzy",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_cosmic_omen",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_death_hunt",                   1, 1, 1, 0.1),
            new LootEntry("skill_page_diamond_body",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_dimensional_dodge",            1, 1, 1, 0.1),
            new LootEntry("skill_page_divine_bulwark",               1, 1, 1, 0.1),
            new LootEntry("skill_page_divine_strike",                1, 1, 1, 0.1),
            new LootEntry("skill_page_dragon_blood",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_dragon_slayer_guard",          1, 1, 1, 0.1),
            new LootEntry("skill_page_dragon_spear_mastery",         1, 1, 1, 0.1),
            new LootEntry("skill_page_eternal_fortress",             1, 1, 1, 0.1),
            new LootEntry("skill_page_eternal_life",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_genius_mind",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_god_constitution",             1, 1, 1, 0.1),
            new LootEntry("skill_page_god_resolve",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_gravity_defiance",             1, 1, 1, 0.1),
            new LootEntry("skill_page_heart_of_diamond",             1, 1, 1, 0.1),
            new LootEntry("skill_page_invincible",                   1, 1, 1, 0.1),
            new LootEntry("skill_page_legend_hunter",                1, 1, 1, 0.1),
            new LootEntry("skill_page_mana_citadel",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_mana_ocean",                   1, 1, 1, 0.1),
            new LootEntry("skill_page_perfect_parry",                1, 1, 1, 0.1),
            new LootEntry("skill_page_phoenix_blood",                1, 1, 1, 0.1),
            new LootEntry("skill_page_armor_breaker_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_berserker_swiftness",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_calm_mind_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_cleave_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_detection_of_vital_points",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_divine_reflexes",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_duelist_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_executioner_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_fast_learner_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_feather_fall_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_fortune_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_giant_ward_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_green_thumb_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_guardian_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_hardened_body_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_last_stand_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_light_step_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_lumberjack_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_mentor_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_omniscient_vision",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_purification_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_resilience_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_rune_flow_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_shadow_step_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_soul_reader",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_storm_skin_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_straight_spine_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_stun_strike_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_thorns_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_unshakable_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_venom_blade_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_victor_feast_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_war_banner_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_seismic_strike",               1, 1, 1, 0.1),
            new LootEntry("skill_page_sniper_mastery",               1, 1, 1, 0.1),
            new LootEntry("skill_page_steel_skin",                   1, 1, 1, 0.1),
            new LootEntry("skill_page_sword_mastery",                1, 1, 1, 0.1),
            new LootEntry("skill_page_titan_lungs",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_void_blade",                   1, 1, 1, 0.1),
            new LootEntry("skill_page_void_step",                    1, 1, 1, 0.1),
            new LootEntry("skill_page_war_axe_mastery",              1, 1, 1, 0.1),
            new LootEntry("skill_page_war_prophecy",                 1, 1, 1, 0.1),

            // --- Compétences Épique (0.1%) ---

            // --- Compétences Unique (0.05%) ---
            new LootEntry("skill_page_abyss_blade",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_absolute_supremacy",           1, 1, 1, 0.05),
            new LootEntry("skill_page_arcane_oblivion",              1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_body",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_bulwark",               1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_constitution",          1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_lungs",                 1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_mind",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_strike",                1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_vampirism",             1, 1, 1, 0.05),
            new LootEntry("skill_page_dimensional_step",             1, 1, 1, 0.05),
            new LootEntry("skill_page_divine_fortress",              1, 1, 1, 0.05),
            new LootEntry("skill_page_divine_parry",                 1, 1, 1, 0.05),
            new LootEntry("skill_page_eternal_blood",                1, 1, 1, 0.05),
            new LootEntry("skill_page_fate_vision",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_heart_of_eternity",            1, 1, 1, 0.05),
            new LootEntry("skill_page_immortal_absolute",            1, 1, 1, 0.05),
            new LootEntry("skill_page_immortal_resolve",             1, 1, 1, 0.05),
            new LootEntry("skill_page_infinite_life",                1, 1, 1, 0.05),
            new LootEntry("skill_page_legendary_axe_mastery",        1, 1, 1, 0.05),
            new LootEntry("skill_page_legendary_dagger_mastery",     1, 1, 1, 0.05),
            new LootEntry("skill_page_legendary_sniper_mastery",     1, 1, 1, 0.05),
            new LootEntry("skill_page_mana_infinity",                1, 1, 1, 0.05),
            new LootEntry("skill_page_myth_hunter",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_rage_frenzy",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_reality_dodge",                1, 1, 1, 0.05),
            new LootEntry("skill_page_soul_crushing_pressure",       1, 1, 1, 0.05),

            // --- Compétences Légendaire (0.02%) ---
            new LootEntry("skill_page_arcane_genesis",               1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_constitution",       1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_fortress",           1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_immortality",        1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_lungs",              1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_parry",              1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_step",               1, 1, 1, 0.02),
            new LootEntry("skill_page_divin_axe_mastery",            1, 1, 1, 0.02),
            new LootEntry("skill_page_divin_dagger_mastery",         1, 1, 1, 0.02),
            new LootEntry("skill_page_eternity_resolve",             1, 1, 1, 0.02),
            new LootEntry("skill_page_genesis_blood",                1, 1, 1, 0.02),
            new LootEntry("skill_page_genesis_bulwark",              1, 1, 1, 0.02),
            new LootEntry("skill_page_genesis_edge",                 1, 1, 1, 0.02),
            new LootEntry("skill_page_genesis_strike",               1, 1, 1, 0.02),
            new LootEntry("skill_page_heart_of_genesis",             1, 1, 1, 0.02),
            new LootEntry("skill_page_infinite_mind",                1, 1, 1, 0.02),
            new LootEntry("skill_page_infinite_vampirism",           1, 1, 1, 0.02),
            new LootEntry("skill_page_time_dodge",                   1, 1, 1, 0.02),

            // --- Compétences Divin (0.01%) ---

            // --- Skills Divins : Péchés + Anges (0.005%) ---
            new LootEntry("skill_page_peche_orgueil",          1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_colere",           1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_avarice",          1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_envie",            1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_luxure",           1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_gourmandise",      1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_paresse",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_humilite",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_patience",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_temperance",        1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_charite",           1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_bienveillance",     1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_chastete",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_diligence",         1, 1, 1, 0.005),

            // --- Consommables stats ---
            new LootEntry("Consomable_Stat_Force_One",         1, 1, 1, 3),
            new LootEntry("Consomable_Stat_Vitalite_One",      1, 1, 1, 3),
            new LootEntry("Consomable_Stat_Intelligence_One",  1, 1, 1, 3),
            new LootEntry("Consomable_Stat_Endurance_One",     1, 1, 1, 3),
            new LootEntry("Consomable_Stat_Agilite_One",       1, 1, 1, 3),
            new LootEntry("Consomable_Stat_Chance_One",        1, 1, 1, 3),
            new LootEntry("Consomable_Stat_Force_Five",        1, 1, 1, 0.5),
            new LootEntry("Consomable_Stat_Vitalite_Five",     1, 1, 1, 0.5),
            new LootEntry("Consomable_Stat_Intelligence_Five", 1, 1, 1, 0.5),
            new LootEntry("Consomable_Stat_Endurance_Five",    1, 1, 1, 0.5),
            new LootEntry("Consomable_Stat_Agilite_Five",      1, 1, 1, 0.5),
            new LootEntry("Consomable_Stat_Chance_Five",       1, 1, 1, 0.5),
            new LootEntry("Tome_Experience",                   1, 1, 1, 2),

            // --- Wands basiques ---
            new LootEntry("Weapon_Wand_Wood",              1, 1, 1, 20),
            new LootEntry("Weapon_Wand_Wood_Rotten",       1, 1, 1, 18),
            new LootEntry("Weapon_Wand_Root",              1, 1, 1, 15),

            // --- Armes os ---
            new LootEntry("Weapon_Axe_Bone",               1, 1, 1, 18),
            new LootEntry("Weapon_Spear_Bone",             1, 1, 1, 18),
            new LootEntry("Weapon_Staff_Bone",             1, 1, 1, 15),

            // --- Armes Scrap/Rusty ---
            new LootEntry("Weapon_Club_Iron_Rusty",        1, 1, 1, 22),
            new LootEntry("Weapon_Club_Scrap",             1, 1, 1, 25),
            new LootEntry("Weapon_Spear_Scrap",            1, 1, 1, 22),

            // --- Copper manquant ---

            // --- Armure Wool ---
            new LootEntry("Armor_Wool_Head",               1, 1, 1, 25),
            new LootEntry("Armor_Wool_Chest",              1, 1, 1, 25),
            new LootEntry("Armor_Wool_Hands",              1, 1, 1, 25),
            new LootEntry("Armor_Wool_Legs",               1, 1, 1, 25),

            // --- Bombes basiques ---
            new LootEntry("Weapon_Bomb",                   3, 1, 2, 18),
            new LootEntry("Weapon_Bomb_Stun",              3, 1, 2, 12),

            // --- Fleches ---
            new LootEntry("Weapon_Arrow_Deadeye",          5, 1, 3, 15),

            // --- Outils basiques ---
            new LootEntry("Tool_Repair_Kit_Crude",         1, 1, 1, 18),
            new LootEntry("Tool_Hatchet_Crude",            1, 1, 1, 15),
            new LootEntry("Tool_Hatchet_Copper",           1, 1, 1, 12),
            new LootEntry("Tool_Pickaxe_Crude",            1, 1, 1, 15),
            new LootEntry("Tool_Pickaxe_Copper",           1, 1, 1, 12),
            new LootEntry("Tool_Shovel_Crude",             1, 1, 1, 12),
            new LootEntry("Tool_Shovel_Copper",            1, 1, 1, 10),

            // --- Plantes tier 1 ---
            new LootEntry("Plant_Crop_Health1",            3, 1, 3, 20),
            new LootEntry("Plant_Crop_Mana1",              3, 1, 3, 20),
            new LootEntry("Plant_Crop_Stamina1",           3, 1, 3, 20),

            // --- Potions basiques ---
            new LootEntry("Potion_Health",                 3, 1, 2, 25),
            new LootEntry("Potion_Health_Lesser",          3, 1, 2, 30),
            new LootEntry("Potion_Stamina",                3, 1, 2, 20),
            new LootEntry("Potion_Stamina_Small",          3, 1, 3, 25),
            new LootEntry("Potion_Regen_Health",           3, 1, 2, 18),
            new LootEntry("Potion_Regen_Health_Small",     3, 1, 2, 22),
            new LootEntry("Potion_Regen_Stamina",          3, 1, 2, 18),
            new LootEntry("Potion_Regen_Mana_Small",       3, 1, 2, 15),
            new LootEntry("Potion_Mana_Small",             3, 1, 2, 15),

            // --- Nourriture basique ---
            new LootEntry("Food_Bread",                    3, 1, 3, 30),
            new LootEntry("Food_Egg",                      3, 1, 3, 28),
            new LootEntry("Food_Cheese",                   3, 1, 2, 22),
            new LootEntry("Food_Beef_Raw",                 3, 1, 2, 20),
            new LootEntry("Food_Pork_Raw",                 3, 1, 2, 20),
            new LootEntry("Food_Fish_Raw",                 3, 1, 2, 22),
            new LootEntry("Food_Wildmeat_Raw",             3, 1, 2, 18),
            new LootEntry("Food_Vegetable_Cooked",         3, 1, 2, 15),
            new LootEntry("Food_Kebab_Vegetable",          3, 1, 1, 12),
            new LootEntry("Food_Kebab_Mushroom",           3, 1, 1, 12),
            new LootEntry("Food_Salad_Berry",              3, 1, 1, 10),
            new LootEntry("Food_Salad_Mushroom",           3, 1, 1, 10)
    ),

    // ============================================================
    //  LEGENDARY — Toutes raretés de compétences
    // ============================================================
    LEGENDARY_CHEST("legendary", 21600,
            new LootEntry("Eldanior_Manuel_Magie_Combat_TransformationArme", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Prophetie", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Revelation", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Presage", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Espace_PorteMondes", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Espace_Labyrinthe", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Terre_PlanArchitecte", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Supernova", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_NaineBlanche", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Feu_PluieCometes", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_MareeGravitationnelle", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Espace_Reecriture", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_MatiereVive", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_ColossePierre", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Faconnage", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Terre_GolemsCristal", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Resurrection", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_OndeOriginelle", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Glace_SculpteurDeGlace", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Feu_EruptionPrimordiale", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_SilenceNeant", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Espace_FissureVide", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Effacement", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Espace_Bannissement", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Terre_PilierDuMonde", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Espace_LoiArcanique", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_CouronneAutorite", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_LentilleGravitationnelle", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Air_TempeteFeuilles", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_EspritForet", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Bosquet", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Racines", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Petrification", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_PierrePhilosophale", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_NuageToxique", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_SablesMouvants", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Rempart", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_Inversion", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_PilierAscendant", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Miracle", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Enseignement", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Temps_SavoirAccelere", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_SanctuaireMineur", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Meditation", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_Decret", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Reflexion", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_NuageOrage", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_SalveArcanique", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Eternite", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_AvatarOrage", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_RayonArcanique", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Meteore", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Temps_EchosDuPasse", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Surregime", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Temps_ArretDuTemps", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Temps_BulleTemporelle", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Sentence", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Espace_OeilOmniscient", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Temps_RetourEnArriere", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Distorsion", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_RayonCeleste", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Prescience", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_CeintureAsteroides", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Espace_ProjectionAstrale", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Marionnette", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_PacteDeSang", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_ChainesNoires", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Hallucination", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_GalerieDesGlaces", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_MiroirTrompeur", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_ArmeeDesTombes", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_FormeSpectrale", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_DomaineDeLaMort", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Phylactere", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_AmesErrantes", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_ReleveDesMorts", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_PuitsDAmes", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_MeuteSpectrale", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Glace_SentinelleDeGivre", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Terre_GolemDePierre", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_LienDAme", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_LanceDeLumiere", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_FontaineDeVie", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_EgideRoyale", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_GlyphesFoudroyants", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_ArmeBenie", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Air_DanseDesVents", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Terre_TremblementTectonique", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Feu_DomaineElementaire", 1, 1, 1, 2),
            new LootEntry("Eldanior_Manuel_Magie_Glace_Blizzard", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_OrbeStatique", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_ChaineDEclairs", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Glace_SentierDHiver", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Glace_PrisonDeGlace", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Glace_LanceDeCristal", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Feu_AuraDeBraise", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Feu_MarqueInfernale", 1, 1, 1, 10),
            new LootEntry("Eldanior_Manuel_Magie_Feu_MurDeFlammes", 1, 1, 1, 10),
            // --- Artefact divin : Gungnir, la Lance d'Odin ---
            new LootEntry("Artefact_Gungnir", 1, 1, 1, 0.01),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Doppelganger", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Clonage", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_Telekinesie", 1, 1, 1, 5),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_AutoriteGravitationnelle", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_PuitsGravitationnel", 1, 1, 1, 2),
            // Sorts divins (Courroux de Muspelheim, Sanctuaire de Taranis, Gilgamesh Babylon, Porte de Niflheim, Avenement de Bahamut)
            new LootEntry("Eldanior_Manuel_Magie_Feu_CourrouxMuspelheim", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_SanctuaireTaranis", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Dragonic_AvenementBahamut", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Dragonic_AvatarDragon", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Temps_SablierChronos", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_AbimeChaos", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Espace_PontBifrost", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_VoileNyx", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_SanctuaireApollon", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Air_CourrouxFujin", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_ReveilGaia", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_EveilYggdrasil", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Combat_GilgameshBabylon", 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Glace_PorteNiflheim", 1, 1, 1, 0.5),

            // --- Compétences Common (35%) ---
            new LootEntry("skill_page_arcane_strike",        1, 1, 1, 35),
            new LootEntry("skill_page_awakened_mind",        1, 1, 1, 35),
            new LootEntry("skill_page_cellular_regeneration",1, 1, 1, 35),
            new LootEntry("skill_page_combat_vigor",         1, 1, 1, 35),
            new LootEntry("skill_page_deep_slash",           1, 1, 1, 35),
            new LootEntry("skill_page_good_omen",            1, 1, 1, 35),
            new LootEntry("skill_page_haunting_thrust",      1, 1, 1, 35),
            new LootEntry("skill_page_hunter_guard",         1, 1, 1, 35),
            new LootEntry("skill_page_armor_breaker_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_calm_mind_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_cleave_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_duelist_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_duelist_swiftness",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_eagle_eye",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_executioner_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_fast_learner_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_feather_fall_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_fortune_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_giant_ward_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_green_thumb_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_guardian_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_hardened_body_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_last_stand_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_light_reflexes",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_light_step_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_lumberjack_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_mentor_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_purification_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_resilience_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_rune_flow_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_scholar_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_shadow_step_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_storm_skin_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_straight_spine_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_stun_strike_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_thorns_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_tracker",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_unshakable_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_venom_blade_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_victor_feast_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_war_banner_1",   1, 1, 1, 35), // passif-nouveau
            new LootEntry("skill_page_instinctive_strike",   1, 1, 1, 35),
            new LootEntry("skill_page_iron_resolve",         1, 1, 1, 35),
            new LootEntry("skill_page_lucky_strike",         1, 1, 1, 35),
            new LootEntry("skill_page_mana_barrier",         1, 1, 1, 35),
            new LootEntry("skill_page_mana_font",            1, 1, 1, 35),
            new LootEntry("skill_page_minor_parry",          1, 1, 1, 35),
            new LootEntry("skill_page_miracle_dodge",        1, 1, 1, 35),
            new LootEntry("skill_page_mystic_veil",          1, 1, 1, 35),
            new LootEntry("skill_page_night_vision",         1, 1, 1, 35),
            new LootEntry("skill_page_opportunist_strike",   1, 1, 1, 35),
            new LootEntry("skill_page_overflowing_power",    1, 1, 1, 35),
            new LootEntry("skill_page_pressure_point",       1, 1, 1, 35),
            new LootEntry("skill_page_second_wind",          1, 1, 1, 35),
            new LootEntry("skill_page_solid_stance",         1, 1, 1, 35),
            new LootEntry("skill_page_spiritual_siphon",     1, 1, 1, 35),
            new LootEntry("skill_page_stone_skin",           1, 1, 1, 35),
            new LootEntry("skill_page_sturdy_body",          1, 1, 1, 35),
            new LootEntry("skill_page_suppleness",           1, 1, 1, 35),
            new LootEntry("skill_page_survival_instinct",    1, 1, 1, 35),
            new LootEntry("skill_page_tireless_breath",      1, 1, 1, 35),
            new LootEntry("skill_page_treasure_hunter",      1, 1, 1, 35),
            new LootEntry("skill_page_wind_step",            1, 1, 1, 35),
            new LootEntry("skill_page_natural_recovery",     1, 1, 1, 35),
            new LootEntry("skill_page_tenacity",              1, 1, 1, 35),
            new LootEntry("skill_page_adaptive_shield",       1, 1, 1, 35),
            new LootEntry("skill_page_steel_nerves",          1, 1, 1, 35),
            new LootEntry("skill_page_robust_constitution",   1, 1, 1, 35),
            new LootEntry("skill_page_life_force",            1, 1, 1, 35),
            new LootEntry("skill_page_vital_blood",           1, 1, 1, 35),
            new LootEntry("skill_page_heart_of_oak",          1, 1, 1, 35),
            new LootEntry("skill_page_perseverance",          1, 1, 1, 35),

            // --- Compétences Uncommon (25%) ---
            new LootEntry("skill_page_bronze_skin",          1, 1, 1, 25),
            new LootEntry("skill_page_armor_breaker_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_calm_mind_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_cleave_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_combatant_swiftness",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_duelist_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_executioner_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_fast_learner_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_feather_fall_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_fortune_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_giant_ward_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_green_thumb_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_guardian_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_hardened_body_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_hawk_eye",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_last_stand_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_light_step_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_lumberjack_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_master_tracker",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_mentor_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_psychic_awareness",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_purification_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_resilience_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_rune_flow_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_shadow_step_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_storm_skin_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_straight_spine_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_stun_strike_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_thorns_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_thunder_reflexes",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_unshakable_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_venom_blade_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_victor_feast_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_war_banner_2",     1, 1, 1, 25), // passif-nouveau
            new LootEntry("skill_page_predatory_strike",     1, 1, 1, 25),
            new LootEntry("skill_page_arcane_shield",         1, 1, 1, 25),
            new LootEntry("skill_page_astral_cloak",          1, 1, 1, 25),
            new LootEntry("skill_page_battle_frenzy",         1, 1, 1, 25),
            new LootEntry("skill_page_beast_guard",           1, 1, 1, 25),
            new LootEntry("skill_page_catlike_poise",         1, 1, 1, 25),
            new LootEntry("skill_page_critical_luck",         1, 1, 1, 25),
            new LootEntry("skill_page_danger_sense",          1, 1, 1, 25),
            new LootEntry("skill_page_enriched_blood",        1, 1, 1, 25),
            new LootEntry("skill_page_expanded_mind",         1, 1, 1, 25),
            new LootEntry("skill_page_expert_parry",          1, 1, 1, 25),
            new LootEntry("skill_page_fated_omen",            1, 1, 1, 25),
            new LootEntry("skill_page_gale_step",             1, 1, 1, 25),
            new LootEntry("skill_page_heart_of_iron",         1, 1, 1, 25),
            new LootEntry("skill_page_iron_body",             1, 1, 1, 25),
            new LootEntry("skill_page_iron_will",             1, 1, 1, 25),
            new LootEntry("skill_page_lungs_of_steel",        1, 1, 1, 25),
            new LootEntry("skill_page_mana_stream",           1, 1, 1, 25),
            new LootEntry("skill_page_overflowing_life",      1, 1, 1, 25),
            new LootEntry("skill_page_phantom_dodge",         1, 1, 1, 25),
            new LootEntry("skill_page_reactive_bulwark",      1, 1, 1, 25),
            new LootEntry("skill_page_relic_hunter",          1, 1, 1, 25),
            new LootEntry("skill_page_relentless_hunt",       1, 1, 1, 25),
            new LootEntry("skill_page_sharp_blade",           1, 1, 1, 25),
            new LootEntry("skill_page_soul_stealer",          1, 1, 1, 25),
            new LootEntry("skill_page_spellblade",            1, 1, 1, 25),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Enrage",                 1, 1, 1, 25),
            new LootEntry("Eldanior_Manuel_Magie_Terre_GroundSlam",            1, 1, 1, 25),
            new LootEntry("Eldanior_Manuel_Magie_Combat_AuraBlade",             1, 1, 1, 25),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Fireball",               1, 1, 1, 25),
            new LootEntry("Eldanior_Manuel_Magie_Glace_ChargedShot",           1, 1, 1, 25),
            new LootEntry("Eldanior_Manuel_Magie_Combat_ChainHook",             1, 1, 1, 25),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_PoisonImbue",           1, 1, 1, 25),
            new LootEntry("Eldanior_Manuel_Magie_Air_WindStrike",            1, 1, 1, 25),
            new LootEntry("skill_page_steel_constitution",    1, 1, 1, 25),
            new LootEntry("skill_page_steel_resolve",         1, 1, 1, 25),
            new LootEntry("skill_page_survivor_spirit",       1, 1, 1, 25),
            new LootEntry("skill_page_troll_blood",           1, 1, 1, 25),
            new LootEntry("skill_page_undying",               1, 1, 1, 25),
            new LootEntry("skill_page_unleashed_magic",       1, 1, 1, 25),
            new LootEntry("skill_page_unmovable_mountain",    1, 1, 1, 25),
            new LootEntry("skill_page_unyielding",            1, 1, 1, 25),
            new LootEntry("skill_page_vital_pressure",        1, 1, 1, 25),
            new LootEntry("skill_page_vital_recovery",        1, 1, 1, 25),
            new LootEntry("skill_page_axe_mastery",           1, 1, 1, 25),
            new LootEntry("skill_page_bow_mastery",           1, 1, 1, 25),
            new LootEntry("skill_page_spear_mastery",         1, 1, 1, 25),
            new LootEntry("skill_page_dagger_mastery",        1, 1, 1, 25),
            new LootEntry("skill_page_minor_sword_mastery",   1, 1, 1, 25),

            // --- Compétences Rare (15%) ---
            new LootEntry("skill_page_acrobatic_poise",             1, 1, 1, 15),
            new LootEntry("skill_page_adamantine_bulwark",          1, 1, 1, 15),
            new LootEntry("skill_page_ancient_blood",               1, 1, 1, 15),
            new LootEntry("skill_page_arcane_devastation",          1, 1, 1, 15),
            new LootEntry("skill_page_artifact_hunter",             1, 1, 1, 15),
            new LootEntry("Eldanior_Parchemin_Metier_Artisanat",                   1, 1, 1, 15),
            new LootEntry("Eldanior_Parchemin_Metier_Cuisine",              1, 1, 1, 30),
            new LootEntry("Eldanior_Parchemin_Metier_Fonderie",             1, 1, 1, 30),
            new LootEntry("Eldanior_Parchemin_Metier_Armurerie",            1, 1, 1, 20),
            new LootEntry("Eldanior_Parchemin_Metier_Forge_Armes",          1, 1, 1, 20),
            new LootEntry("Eldanior_Parchemin_Metier_Forge_Divine",         1, 1, 1, 3),
            new LootEntry("Eldanior_Parchemin_Metier_Tannerie",             1, 1, 1, 30),
            new LootEntry("Eldanior_Parchemin_Metier_Couture",               1, 1, 1, 30),
            new LootEntry("Eldanior_Parchemin_Metier_Maconnerie",            1, 1, 1, 30),
            new LootEntry("Eldanior_Parchemin_Metier_Ebenisterie",           1, 1, 1, 30),
            new LootEntry("Eldanior_Parchemin_Metier_Peche",                 1, 1, 1, 30),
            new LootEntry("Eldanior_Parchemin_Metier_Arcanes",               1, 1, 1, 15),
            new LootEntry("Eldanior_Parchemin_Metier_Alchimie",             1, 1, 1, 20),
            new LootEntry("Eldanior_Parchemin_Metier_Scierie",              1, 1, 1, 30),
            new LootEntry("Eldanior_Parchemin_Metier_Agriculture",          1, 1, 1, 30),
            new LootEntry("Eldanior_Parchemin_Metier_Recyclage",            1, 1, 1, 30),
            new LootEntry("skill_page_blood_hunt",                  1, 1, 1, 15),
            new LootEntry("skill_page_brilliant_mind",              1, 1, 1, 15),
            new LootEntry("skill_page_bursting_life",               1, 1, 1, 15),
            new LootEntry("skill_page_combat_intuition",            1, 1, 1, 15),
            new LootEntry("skill_page_crimson_blade",               1, 1, 1, 15),
            new LootEntry("skill_page_crushing_pressure",           1, 1, 1, 15),
            new LootEntry("skill_page_destiny_strike",              1, 1, 1, 15),
            new LootEntry("skill_page_dragon_lungs",                1, 1, 1, 15),
            new LootEntry("skill_page_armor_breaker_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_backstab_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_calm_mind_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_cleave_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_duelist_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_eagle_vision",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_executioner_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_fast_learner_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_feather_fall_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_fortune_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_giant_ward_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_green_thumb_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_guardian_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_hardened_body_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_last_stand_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_light_step_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_lightning_reflexes",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_lumberjack_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_mentor_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_mind_reader",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_purification_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_resilience_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_rune_flow_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_shadow_step_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_storm_skin_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_straight_spine_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_stun_strike_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_thorns_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_unshakable_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_venom_blade_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_victor_feast_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_war_banner_3",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_warrior_swiftness",                 1, 1, 1, 15), // passif-nouveau
            new LootEntry("skill_page_fury_strike",                 1, 1, 1, 15),
            new LootEntry("skill_page_great_axe_mastery",           1, 1, 1, 15),
            new LootEntry("skill_page_halberd_mastery",             1, 1, 1, 15),
            new LootEntry("skill_page_heart_of_steel",              1, 1, 1, 15),
            new LootEntry("skill_page_hydra_blood",                 1, 1, 1, 15),
            new LootEntry("skill_page_iron_skin",                   1, 1, 1, 15),
            new LootEntry("skill_page_living_fortress",             1, 1, 1, 15),
            new LootEntry("skill_page_mana_fortress",               1, 1, 1, 15),
            new LootEntry("skill_page_mana_river",                  1, 1, 1, 15),
            new LootEntry("skill_page_marksman_mastery",            1, 1, 1, 15),
            new LootEntry("skill_page_master_parry",                1, 1, 1, 15),
            new LootEntry("skill_page_monster_slayer_guard",        1, 1, 1, 15),
            new LootEntry("skill_page_prophecy_omen",               1, 1, 1, 15),
            new LootEntry("skill_page_pure_magic",                  1, 1, 1, 15),
            new LootEntry("skill_page_shadow_blade_mastery",        1, 1, 1, 15),
            new LootEntry("skill_page_shadow_dodge",                1, 1, 1, 15),
            new LootEntry("skill_page_spirit_drain",                1, 1, 1, 15),
            new LootEntry("skill_page_steel_body",                  1, 1, 1, 15),
            new LootEntry("skill_page_storm_step",                  1, 1, 1, 15),
            new LootEntry("skill_page_titan_constitution",          1, 1, 1, 15),
            new LootEntry("skill_page_titan_resolve",               1, 1, 1, 15),
            new LootEntry("skill_page_unbreakable",                 1, 1, 1, 15),
            new LootEntry("skill_page_war_frenzy",                  1, 1, 1, 15),

            // --- Compétences Epic (10%) ---
            new LootEntry("skill_page_annihilating_pressure",        1, 1, 1, 10),
            new LootEntry("skill_page_arcane_annihilation",          1, 1, 1, 10),
            new LootEntry("skill_page_arcane_supremacy",             1, 1, 1, 10),
            new LootEntry("skill_page_arcane_vampirism",             1, 1, 1, 10),
            new LootEntry("skill_page_assassin_blade_mastery",       1, 1, 1, 10),
            new LootEntry("skill_page_blood_frenzy",                 1, 1, 1, 10),
            new LootEntry("skill_page_cosmic_omen",                  1, 1, 1, 10),
            new LootEntry("skill_page_death_hunt",                   1, 1, 1, 10),
            new LootEntry("skill_page_diamond_body",                 1, 1, 1, 10),
            new LootEntry("skill_page_dimensional_dodge",            1, 1, 1, 10),
            new LootEntry("skill_page_divine_bulwark",               1, 1, 1, 10),
            new LootEntry("skill_page_divine_strike",                1, 1, 1, 10),
            new LootEntry("skill_page_dragon_blood",                 1, 1, 1, 10),
            new LootEntry("skill_page_dragon_slayer_guard",          1, 1, 1, 10),
            new LootEntry("skill_page_dragon_spear_mastery",         1, 1, 1, 10),
            new LootEntry("skill_page_eternal_fortress",             1, 1, 1, 10),
            new LootEntry("skill_page_eternal_life",                 1, 1, 1, 10),
            new LootEntry("skill_page_genius_mind",                  1, 1, 1, 10),
            new LootEntry("skill_page_god_constitution",             1, 1, 1, 10),
            new LootEntry("skill_page_god_resolve",                  1, 1, 1, 10),
            new LootEntry("skill_page_gravity_defiance",             1, 1, 1, 10),
            new LootEntry("skill_page_heart_of_diamond",             1, 1, 1, 10),
            new LootEntry("skill_page_invincible",                   1, 1, 1, 10),
            new LootEntry("skill_page_legend_hunter",                1, 1, 1, 10),
            new LootEntry("skill_page_mana_citadel",                 1, 1, 1, 10),
            new LootEntry("skill_page_mana_ocean",                   1, 1, 1, 10),
            new LootEntry("skill_page_perfect_parry",                1, 1, 1, 10),
            new LootEntry("skill_page_phoenix_blood",                1, 1, 1, 10),
            new LootEntry("skill_page_armor_breaker_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_berserker_swiftness",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_calm_mind_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_cleave_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_detection_of_vital_points",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_divine_reflexes",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_duelist_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_executioner_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_fast_learner_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_feather_fall_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_fortune_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_giant_ward_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_green_thumb_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_guardian_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_hardened_body_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_last_stand_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_light_step_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_lumberjack_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_mentor_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_omniscient_vision",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_purification_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_resilience_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_rune_flow_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_shadow_step_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_soul_reader",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_storm_skin_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_straight_spine_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_stun_strike_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_thorns_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_unshakable_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_venom_blade_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_victor_feast_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_war_banner_4",               1, 1, 1, 10), // passif-nouveau
            new LootEntry("skill_page_seismic_strike",               1, 1, 1, 10),
            new LootEntry("skill_page_sniper_mastery",               1, 1, 1, 10),
            new LootEntry("skill_page_steel_skin",                   1, 1, 1, 10),
            new LootEntry("skill_page_sword_mastery",                1, 1, 1, 10),
            new LootEntry("skill_page_titan_lungs",                  1, 1, 1, 10),
            new LootEntry("skill_page_void_blade",                   1, 1, 1, 10),
            new LootEntry("skill_page_void_step",                    1, 1, 1, 10),
            new LootEntry("skill_page_war_axe_mastery",              1, 1, 1, 10),
            new LootEntry("skill_page_war_prophecy",                 1, 1, 1, 10),

            // --- Compétences Unique (0.2% ≈ 1/500) ---
            new LootEntry("skill_page_obsidian_skin",        1, 1, 1, 0.2),
            new LootEntry("skill_page_all_seeing_eye",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_backstab_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_calm_mind_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_cleave_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_cosmic_reflexes",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_demigod_swiftness",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_duelist_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_executioner_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_fast_learner_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_feather_fall_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_fortune_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_giant_ward_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_green_thumb_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_guardian_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_hardened_body_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_last_stand_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_light_step_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_lumberjack_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_mauvais_presage",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_mentor_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_purification_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_resilience_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_rune_flow_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_shadow_step_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_storm_skin_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_straight_spine_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_stun_strike_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_thorns_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_true_sight",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_unshakable_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_venom_blade_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_victor_feast_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_war_banner_5",       1, 1, 1, 0.2), // passif-nouveau
            new LootEntry("skill_page_phantom_strike",       1, 1, 1, 0.2),

            // --- Compétences Épique (8%) ---

            // --- Compétences Unique (poids 0.2) ---
            new LootEntry("skill_page_abyss_blade",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_absolute_supremacy",           1, 1, 1, 0.2),
            new LootEntry("skill_page_arcane_oblivion",              1, 1, 1, 0.2),
            new LootEntry("skill_page_cosmic_body",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_cosmic_bulwark",               1, 1, 1, 0.2),
            new LootEntry("skill_page_cosmic_constitution",          1, 1, 1, 0.2),
            new LootEntry("skill_page_cosmic_lungs",                 1, 1, 1, 0.2),
            new LootEntry("skill_page_cosmic_mind",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_cosmic_strike",                1, 1, 1, 0.2),
            new LootEntry("skill_page_cosmic_vampirism",             1, 1, 1, 0.2),
            new LootEntry("skill_page_dimensional_step",             1, 1, 1, 0.2),
            new LootEntry("skill_page_divine_fortress",              1, 1, 1, 0.2),
            new LootEntry("skill_page_divine_parry",                 1, 1, 1, 0.2),
            new LootEntry("skill_page_eternal_blood",                1, 1, 1, 0.2),
            new LootEntry("skill_page_fate_vision",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_heart_of_eternity",            1, 1, 1, 0.2),
            new LootEntry("skill_page_immortal_absolute",            1, 1, 1, 0.2),
            new LootEntry("skill_page_immortal_resolve",             1, 1, 1, 0.2),
            new LootEntry("skill_page_infinite_life",                1, 1, 1, 0.2),
            new LootEntry("skill_page_legendary_axe_mastery",        1, 1, 1, 0.2),
            new LootEntry("skill_page_legendary_dagger_mastery",     1, 1, 1, 0.2),
            new LootEntry("skill_page_legendary_sniper_mastery",     1, 1, 1, 0.2),
            new LootEntry("skill_page_mana_infinity",                1, 1, 1, 0.2),
            new LootEntry("skill_page_myth_hunter",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_rage_frenzy",                  1, 1, 1, 0.2),
            new LootEntry("skill_page_reality_dodge",                1, 1, 1, 0.2),
            new LootEntry("skill_page_soul_crushing_pressure",       1, 1, 1, 0.2),

            // --- Compétences Légendaire (poids 0.05) ---
            new LootEntry("skill_page_arcane_genesis",               1, 1, 1, 0.05),
            new LootEntry("skill_page_celestial_constitution",       1, 1, 1, 0.05),
            new LootEntry("skill_page_celestial_fortress",           1, 1, 1, 0.05),
            new LootEntry("skill_page_celestial_immortality",        1, 1, 1, 0.05),
            new LootEntry("skill_page_celestial_lungs",              1, 1, 1, 0.05),
            new LootEntry("skill_page_celestial_parry",              1, 1, 1, 0.05),
            new LootEntry("skill_page_celestial_step",               1, 1, 1, 0.05),
            new LootEntry("skill_page_divin_axe_mastery",            1, 1, 1, 0.05),
            new LootEntry("skill_page_divin_dagger_mastery",         1, 1, 1, 0.05),
            new LootEntry("skill_page_eternity_resolve",             1, 1, 1, 0.05),
            new LootEntry("skill_page_genesis_blood",                1, 1, 1, 0.05),
            new LootEntry("skill_page_genesis_bulwark",              1, 1, 1, 0.05),
            new LootEntry("skill_page_genesis_edge",                 1, 1, 1, 0.05),
            new LootEntry("skill_page_genesis_strike",               1, 1, 1, 0.05),
            new LootEntry("skill_page_heart_of_genesis",             1, 1, 1, 0.05),
            new LootEntry("skill_page_infinite_mind",                1, 1, 1, 0.05),
            new LootEntry("skill_page_infinite_vampirism",           1, 1, 1, 0.05),
            new LootEntry("skill_page_time_dodge",                   1, 1, 1, 0.05),

            // --- Compétences Légendaires (0.05% ≈ 1/2000) ---
            new LootEntry("skill_page_armor_breaker_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_backstab_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_calm_mind_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_cleave_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_duelist_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_dyna_aegis",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_fast_learner_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_feather_fall_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_fortune_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_genesis_vision",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_giant_ward_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_god_slayer_swiftness",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_green_thumb_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_guardian_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_hardened_body_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_koda_judgment",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_last_stand_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_light_step_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_lumberjack_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_mana_heart",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_mentor_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_omni_sight",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_purification_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_resilience_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_rune_flow_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_shadow_step_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_steadfast_guard_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_storm_skin_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_straight_spine_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_stun_strike_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_unshakable_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_venom_blade_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_victor_feast_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_war_banner_6",   1, 1, 1, 0.05), // passif-nouveau
            new LootEntry("skill_page_annihilator_strike",   1, 1, 1, 0.05),
            new LootEntry("skill_page_diamond_skin",         1, 1, 1, 0.05),
            new LootEntry("skill_page_fly",                  1, 1, 1, 0.05),

            // --- Compétences Divines (0.01% ≈ 1/10000) ---

            // --- Compétences Divin (0.01%) ---

            // --- Skills Divins : 7 Péchés Capitaux + 7 Anges (0.005%) ---
            new LootEntry("skill_page_peche_orgueil",          1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_colere",           1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_avarice",          1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_envie",            1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_luxure",           1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_gourmandise",      1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_paresse",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_humilite",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_patience",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_temperance",        1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_charite",           1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_bienveillance",     1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_chastete",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_diligence",         1, 1, 1, 0.005),

            // --- Consommables stats ---
            new LootEntry("Consomable_Stat_Force_One",         1, 1, 1, 5),
            new LootEntry("Consomable_Stat_Vitalite_One",      1, 1, 1, 5),
            new LootEntry("Consomable_Stat_Intelligence_One",  1, 1, 1, 5),
            new LootEntry("Consomable_Stat_Endurance_One",     1, 1, 1, 5),
            new LootEntry("Consomable_Stat_Agilite_One",       1, 1, 1, 5),
            new LootEntry("Consomable_Stat_Chance_One",        1, 1, 1, 5),
            new LootEntry("Consomable_Stat_Force_Five",        1, 1, 1, 1),
            new LootEntry("Consomable_Stat_Vitalite_Five",     1, 1, 1, 1),
            new LootEntry("Consomable_Stat_Intelligence_Five", 1, 1, 1, 1),
            new LootEntry("Consomable_Stat_Endurance_Five",    1, 1, 1, 1),
            new LootEntry("Consomable_Stat_Agilite_Five",      1, 1, 1, 1),
            new LootEntry("Consomable_Stat_Chance_Five",       1, 1, 1, 1),
            new LootEntry("Consomable_Stat_Force_Ten",         1, 1, 1, 0.2),
            new LootEntry("Consomable_Stat_Vitalite_Ten",      1, 1, 1, 0.2),
            new LootEntry("Consomable_Stat_Intelligence_Ten",  1, 1, 1, 0.2),
            new LootEntry("Consomable_Stat_Endurance_Ten",     1, 1, 1, 0.2),
            new LootEntry("Consomable_Stat_Agilite_Ten",       1, 1, 1, 0.2),
            new LootEntry("Consomable_Stat_Chance_Ten",        1, 1, 1, 0.2),
            new LootEntry("Elixir_Guerrier",                   1, 1, 1, 0.5),
            new LootEntry("Elixir_Assassin",                   1, 1, 1, 0.5),
            new LootEntry("Elixir_Mage",                       1, 1, 1, 0.5),
            new LootEntry("Elixir_Archer",                     1, 1, 1, 0.5),
            new LootEntry("Elixir_Complet",                    1, 1, 1, 0.1),
            new LootEntry("Tome_Experience",                   1, 1, 1, 3),
            new LootEntry("Tome_Niveau",                       1, 1, 1, 0.1),
            new LootEntry("Essence_Dignite",                   1, 1, 1, 0.02)
    ),

    // ============================================================
    //  GOLD — Coffre monnaie
    // ============================================================
    GOLD_CHEST("gold", 1800,
            new LootEntry("Elda_Copper_Coins",  10, 1, 10, 100),
            new LootEntry("Elda_Silver_Coins",  10, 1, 10,  20),
            new LootEntry("Elda_Gold_Coins",     5, 1,  5,   1),
            new LootEntry("Elda_Diamond_Coins",  3, 1,  3,   0.03),
            new LootEntry("Elda_Zenith_Coins",   3, 1,  3,   0.0001)
    ),

    // ============================================================
    //  DEFAULT — Ingrédients + Ores + skills (Common 2%, Uncommon 1%)
    // ============================================================
    DEFAULT("default", 900,
            new LootEntry("Eldanior_Manuel_Magie_Combat_CarreauColossal", 1, 1, 1, 0.4),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Volee", 1, 1, 1, 0.4),
            new LootEntry("Eldanior_Manuel_Magie_Combat_TourbillonAcier", 1, 1, 1, 0.4),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Fracas", 1, 1, 1, 0.4),
            new LootEntry("Eldanior_Manuel_Magie_Combat_LameRasoir", 1, 1, 1, 0.4),
            new LootEntry("Eldanior_Manuel_Magie_Combat_FrappeVortex", 1, 1, 1, 0.4),
            new LootEntry("Eldanior_Manuel_Magie_Combat_LancerDePieces", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Combat_PluieDeFleches", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_VoileDeFumee", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Ruee", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_MarqueFuneste", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_EspritFollet", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_SoinMineur", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_HaloProtecteur", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_Decharge", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Glace_EclatDeGivre", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Flammeche", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_OndeRepulsion", 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Manuel_Magie_Air_Bourrasque", 1, 1, 1, 0.8),

            // --- Nourriture / plantes de base ---
            new LootEntry("Plant_Fruit_Apple",      5, 1, 10, 75),
            new LootEntry("Plant_Crop_Corn_Item",   5, 1, 10, 70),
            new LootEntry("Plant_Crop_Wheat_Item",  5, 1, 10, 65),
            new LootEntry("Plant_Crop_Cotton_Item", 5, 1,  8, 50),
            new LootEntry("Food_Chicken_Raw",       3, 1,  5, 60),

            // --- Consommables ---
            new LootEntry("Potion_Health_Small",        3, 1, 3, 40),
            new LootEntry("Potion_Regen_Stamina_Small", 3, 1, 3, 35),

            // --- Ingrédients de base ---
            new LootEntry("Ingredient_Stick",       5, 1,  5, 80),
            new LootEntry("Ingredient_Fibre",       5, 1,  5, 70),
            new LootEntry("Ingredient_Tree_Bark",   5, 1,  3, 60),
            new LootEntry("Ingredient_Tree_Sap",    3, 1,  2, 50),
            new LootEntry("Ingredient_Bone_Fragment",5, 1, 5, 55),

            // --- Plumes ---
            new LootEntry("Ingredient_Feathers_Light", 5, 1, 5, 50),
            new LootEntry("Ingredient_Feathers_Dark",  5, 1, 3, 30),
            new LootEntry("Ingredient_Feathers_Red",   5, 1, 3, 20),
            new LootEntry("Ingredient_Feathers_Blue",  5, 1, 3, 15),

            // --- Peaux brutes ---
            new LootEntry("Ingredient_Hide_Light",  3, 1, 3, 60),
            new LootEntry("Ingredient_Hide_Medium", 3, 1, 3, 45),
            new LootEntry("Ingredient_Hide_Heavy",  3, 1, 2, 30),
            new LootEntry("Ingredient_Hide_Soft",   3, 1, 2, 25),
            new LootEntry("Ingredient_Hide_Scaled", 3, 1, 2, 20),
            new LootEntry("Ingredient_Hide_Dark",   3, 1, 2, 15),
            new LootEntry("Ingredient_Hide_Storm",  2, 1, 1, 10),
            new LootEntry("Ingredient_Hide_Prismic",2, 1, 1,  5),

            // --- Cuirs travaillés ---
            new LootEntry("Ingredient_Leather_Light",   3, 1, 2, 45),
            new LootEntry("Ingredient_Leather_Medium",  3, 1, 2, 35),
            new LootEntry("Ingredient_Leather_Heavy",   3, 1, 2, 25),
            new LootEntry("Ingredient_Leather_Soft",    3, 1, 2, 20),
            new LootEntry("Ingredient_Leather_Scaled",  2, 1, 1, 15),
            new LootEntry("Ingredient_Leather_Dark",    2, 1, 1, 10),
            new LootEntry("Ingredient_Leather_Storm",   2, 1, 1,  7),
            new LootEntry("Ingredient_Leather_Prismic", 2, 1, 1,  3),

            // --- Chutes de tissu ---
            new LootEntry("Ingredient_Fabric_Scrap_Cotton",     5, 1, 5, 55),
            new LootEntry("Ingredient_Fabric_Scrap_Wool",       5, 1, 5, 50),
            new LootEntry("Ingredient_Fabric_Scrap_Linen",      5, 1, 4, 40),
            new LootEntry("Ingredient_Fabric_Scrap_Silk",       5, 1, 3, 25),
            new LootEntry("Ingredient_Fabric_Scrap_Cindercloth",3, 1, 2, 15),
            new LootEntry("Ingredient_Fabric_Scrap_Shadoweave", 3, 1, 2, 10),
            new LootEntry("Ingredient_Fabric_Scrap_Stormsilk",  3, 1, 1,  6),
            new LootEntry("Ingredient_Fabric_Scrap_Prismaloom", 2, 1, 1,  2),

            // --- Rouleaux de tissu ---
            new LootEntry("Ingredient_Bolt_Cotton",     3, 1, 2, 40),
            new LootEntry("Ingredient_Bolt_Wool",       3, 1, 2, 35),
            new LootEntry("Ingredient_Bolt_Linen",      3, 1, 2, 30),
            new LootEntry("Ingredient_Bolt_Silk",       3, 1, 2, 20),
            new LootEntry("Ingredient_Bolt_Cindercloth",2, 1, 1, 12),
            new LootEntry("Ingredient_Bolt_Shadoweave", 2, 1, 1,  8),
            new LootEntry("Ingredient_Bolt_Stormsilk",  2, 1, 1,  5),
            new LootEntry("Ingredient_Bolt_Prismaloom", 2, 1, 1,  2),

            // --- Divers crafting ---
            new LootEntry("Ingredient_Strap_Leather",   3, 1, 3, 35),
            new LootEntry("Ingredient_Stud_Iron",       3, 1, 3, 25),
            new LootEntry("Ingredient_Powder_Boom",     3, 1, 3, 20),
            new LootEntry("Ingredient_Chitin_Sturdy",   2, 1, 2, 12),
            new LootEntry("Ingredient_Sac_Venom",       2, 1, 2,  8),
            new LootEntry("Ingredient_Sinue_Cindersinue",2, 1, 2, 8),
            new LootEntry("Ingredient_Motes_Light",     3, 1, 2, 10),

            // --- Essences élémentaires ---
            new LootEntry("Ingredient_Fire_Essence",      1, 1, 1,  5),
            new LootEntry("Ingredient_Ice_Essence",       1, 1, 1,  5),
            new LootEntry("Ingredient_Lightning_Essence", 1, 1, 1,  5),
            new LootEntry("Ingredient_Water_Essence",     1, 1, 1,  5),
            new LootEntry("Ingredient_Life_Essence",      1, 1, 1,  3),
            new LootEntry("Ingredient_Void_Essence",      1, 1, 1,  2),
            new LootEntry("Ingredient_Voidheart",         1, 1, 1,  1),

            // --- Cristaux ---
            new LootEntry("Ingredient_Crystal_Red",    3, 1, 3, 30),
            new LootEntry("Ingredient_Crystal_Blue",   3, 1, 3, 28),
            new LootEntry("Ingredient_Crystal_Green",  3, 1, 3, 25),
            new LootEntry("Ingredient_Crystal_Yellow", 3, 1, 3, 22),
            new LootEntry("Ingredient_Crystal_Purple", 3, 1, 3, 18),
            new LootEntry("Ingredient_Crystal_Cyan",   3, 1, 3, 15),
            new LootEntry("Ingredient_Crystal_White",  3, 1, 3, 12),

            // --- Lingots de métal ---
            new LootEntry("Ingredient_Bar_Copper",    5, 1, 5, 60),
            new LootEntry("Ingredient_Bar_Iron",      5, 1, 4, 50),
            new LootEntry("Ingredient_Bar_Bronze",    5, 1, 4, 40),
            new LootEntry("Ingredient_Bar_Silver",    3, 1, 3, 25),
            new LootEntry("Ingredient_Bar_Gold",      3, 1, 2, 15),
            new LootEntry("Ingredient_Bar_Cobalt",    3, 1, 2, 10),
            new LootEntry("Ingredient_Bar_Thorium",   2, 1, 2,  7),
            new LootEntry("Ingredient_Bar_Mithril",   2, 1, 1,  4),
            new LootEntry("Ingredient_Bar_Onyxium",   2, 1, 1,  2),
            new LootEntry("Ingredient_Bar_Adamantite",1, 1, 1,  1),
            new LootEntry("Ingredient_Bar_Prisma",    1, 1, 1,  0.5),

            // --- Minerais ---
            new LootEntry("Ore_Copper",     5, 1, 5, 70),
            new LootEntry("Ore_Iron",       5, 1, 4, 60),
            new LootEntry("Ore_Silver",     3, 1, 3, 35),
            new LootEntry("Ore_Gold",       3, 1, 2, 25),
            new LootEntry("Ore_Cobalt",     3, 1, 2, 15),
            new LootEntry("Ore_Thorium",    2, 1, 2, 10),
            new LootEntry("Ore_Mithril",    2, 1, 1,  6),
            new LootEntry("Ore_Onyxium",    2, 1, 1,  3),
            new LootEntry("Ore_Adamantite", 1, 1, 1,  1),
            new LootEntry("Ore_Prisma",     1, 1, 1,  0.5),
            new LootEntry("Rock_Gem_Emerald",1, 1, 1, 0.5),

            // --- Nourriture ---
            new LootEntry("Food_Bread",                    3, 1, 3, 45),
            new LootEntry("Food_Egg",                      3, 1, 3, 40),
            new LootEntry("Food_Cheese",                   3, 1, 2, 35),
            new LootEntry("Food_Beef_Raw",                 3, 1, 2, 30),
            new LootEntry("Food_Pork_Raw",                 3, 1, 2, 30),
            new LootEntry("Food_Fish_Raw",                 3, 1, 2, 35),
            new LootEntry("Food_Wildmeat_Raw",             3, 1, 2, 25),
            new LootEntry("Food_Vegetable_Cooked",         3, 1, 2, 20),
            new LootEntry("Food_Popcorn",                  3, 1, 2, 15),

            // --- Potions basiques ---
            new LootEntry("Potion_Health_Lesser",          3, 1, 1, 20),
            new LootEntry("Potion_Regen_Health_Small",     3, 1, 1, 18),
            new LootEntry("Potion_Stamina_Small",          3, 1, 1, 20),

            // --- Outils basiques ---
            new LootEntry("Tool_Hatchet_Crude",            1, 1, 1, 20),
            new LootEntry("Tool_Hatchet_Copper",           1, 1, 1, 12),
            new LootEntry("Tool_Pickaxe_Crude",            1, 1, 1, 20),
            new LootEntry("Tool_Pickaxe_Copper",           1, 1, 1, 12),
            new LootEntry("Tool_Shovel_Crude",             1, 1, 1, 15),
            new LootEntry("Tool_Hoe_Crude",                1, 1, 1, 12),
            new LootEntry("Tool_Repair_Kit_Crude",         1, 1, 1, 10),

            // --- Plantes tier 1 ---
            new LootEntry("Plant_Crop_Health1",            3, 1, 2, 15),
            new LootEntry("Plant_Crop_Mana1",              3, 1, 2, 12),
            new LootEntry("Plant_Crop_Stamina1",           3, 1, 2, 12),

            // --- Legumes ---
            new LootEntry("Plant_Crop_Carrot_Item",        5, 1, 3, 30),
            new LootEntry("Plant_Crop_Potato_Item",        5, 1, 3, 28),
            new LootEntry("Plant_Crop_Onion_Item",         5, 1, 3, 25),
            new LootEntry("Plant_Crop_Tomato_Item",        5, 1, 3, 22),
            new LootEntry("Plant_Crop_Turnip_Item",        5, 1, 3, 20),
            new LootEntry("Plant_Crop_Lettuce_Item",       5, 1, 3, 18),
            new LootEntry("Plant_Crop_Pumpkin_Item",       5, 1, 2, 15),

            // --- Compétences Common (1%) ---
            new LootEntry("skill_page_arcane_strike",        1, 1, 1, 1),
            new LootEntry("skill_page_awakened_mind",        1, 1, 1, 1),
            new LootEntry("skill_page_cellular_regeneration",1, 1, 1, 1),
            new LootEntry("skill_page_combat_vigor",         1, 1, 1, 1),
            new LootEntry("skill_page_deep_slash",           1, 1, 1, 1),
            new LootEntry("skill_page_good_omen",            1, 1, 1, 1),
            new LootEntry("skill_page_haunting_thrust",      1, 1, 1, 1),
            new LootEntry("skill_page_hunter_guard",         1, 1, 1, 1),
            new LootEntry("skill_page_armor_breaker_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_calm_mind_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_cleave_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_duelist_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_duelist_swiftness",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_eagle_eye",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_executioner_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_fast_learner_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_feather_fall_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_fortune_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_giant_ward_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_green_thumb_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_guardian_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_hardened_body_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_last_stand_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_light_reflexes",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_light_step_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_lumberjack_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_mentor_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_purification_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_resilience_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_rune_flow_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_scholar_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_shadow_step_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_storm_skin_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_straight_spine_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_stun_strike_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_thorns_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_tracker",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_unshakable_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_venom_blade_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_victor_feast_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_war_banner_1",   1, 1, 1, 1), // passif-nouveau
            new LootEntry("skill_page_instinctive_strike",   1, 1, 1, 1),
            new LootEntry("skill_page_iron_resolve",         1, 1, 1, 1),
            new LootEntry("skill_page_lucky_strike",         1, 1, 1, 1),
            new LootEntry("skill_page_mana_barrier",         1, 1, 1, 1),
            new LootEntry("skill_page_mana_font",            1, 1, 1, 1),
            new LootEntry("skill_page_minor_parry",          1, 1, 1, 1),
            new LootEntry("skill_page_miracle_dodge",        1, 1, 1, 1),
            new LootEntry("skill_page_mystic_veil",          1, 1, 1, 1),
            new LootEntry("skill_page_night_vision",         1, 1, 1, 1),
            new LootEntry("skill_page_opportunist_strike",   1, 1, 1, 1),
            new LootEntry("skill_page_overflowing_power",    1, 1, 1, 1),
            new LootEntry("skill_page_pressure_point",       1, 1, 1, 1),
            new LootEntry("skill_page_second_wind",          1, 1, 1, 1),
            new LootEntry("skill_page_solid_stance",         1, 1, 1, 1),
            new LootEntry("skill_page_spiritual_siphon",     1, 1, 1, 1),
            new LootEntry("skill_page_stone_skin",           1, 1, 1, 1),
            new LootEntry("skill_page_sturdy_body",          1, 1, 1, 1),
            new LootEntry("skill_page_suppleness",           1, 1, 1, 1),
            new LootEntry("skill_page_survival_instinct",    1, 1, 1, 1),
            new LootEntry("skill_page_tireless_breath",      1, 1, 1, 1),
            new LootEntry("skill_page_treasure_hunter",      1, 1, 1, 1),
            new LootEntry("skill_page_wind_step",            1, 1, 1, 1),
            new LootEntry("skill_page_natural_recovery",     1, 1, 1, 1),
            new LootEntry("skill_page_tenacity",              1, 1, 1, 1),
            new LootEntry("skill_page_adaptive_shield",       1, 1, 1, 1),
            new LootEntry("skill_page_steel_nerves",          1, 1, 1, 1),
            new LootEntry("skill_page_robust_constitution",   1, 1, 1, 1),
            new LootEntry("skill_page_life_force",            1, 1, 1, 1),
            new LootEntry("skill_page_vital_blood",           1, 1, 1, 1),
            new LootEntry("skill_page_heart_of_oak",          1, 1, 1, 1),
            new LootEntry("skill_page_perseverance",          1, 1, 1, 1),

            // --- Compétences Uncommon (0.5%) ---
            new LootEntry("skill_page_bronze_skin",          1, 1, 1, 0.5),
            new LootEntry("skill_page_armor_breaker_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_calm_mind_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_cleave_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_combatant_swiftness",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_duelist_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_executioner_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_fast_learner_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_feather_fall_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_fortune_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_giant_ward_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_green_thumb_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_guardian_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_hardened_body_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_hawk_eye",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_last_stand_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_light_step_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_lumberjack_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_master_tracker",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_mentor_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_psychic_awareness",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_purification_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_resilience_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_rune_flow_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_shadow_step_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_storm_skin_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_straight_spine_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_stun_strike_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_thorns_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_thunder_reflexes",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_unshakable_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_venom_blade_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_victor_feast_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_war_banner_2",     1, 1, 1, 0.5), // passif-nouveau
            new LootEntry("skill_page_predatory_strike",     1, 1, 1, 0.5),
            new LootEntry("skill_page_arcane_shield",         1, 1, 1, 0.5),
            new LootEntry("skill_page_astral_cloak",          1, 1, 1, 0.5),
            new LootEntry("skill_page_battle_frenzy",         1, 1, 1, 0.5),
            new LootEntry("skill_page_beast_guard",           1, 1, 1, 0.5),
            new LootEntry("skill_page_catlike_poise",         1, 1, 1, 0.5),
            new LootEntry("skill_page_critical_luck",         1, 1, 1, 0.5),
            new LootEntry("skill_page_danger_sense",          1, 1, 1, 0.5),
            new LootEntry("skill_page_enriched_blood",        1, 1, 1, 0.5),
            new LootEntry("skill_page_expanded_mind",         1, 1, 1, 0.5),
            new LootEntry("skill_page_expert_parry",          1, 1, 1, 0.5),
            new LootEntry("skill_page_fated_omen",            1, 1, 1, 0.5),
            new LootEntry("skill_page_gale_step",             1, 1, 1, 0.5),
            new LootEntry("skill_page_heart_of_iron",         1, 1, 1, 0.5),
            new LootEntry("skill_page_iron_body",             1, 1, 1, 0.5),
            new LootEntry("skill_page_iron_will",             1, 1, 1, 0.5),
            new LootEntry("skill_page_lungs_of_steel",        1, 1, 1, 0.5),
            new LootEntry("skill_page_mana_stream",           1, 1, 1, 0.5),
            new LootEntry("skill_page_overflowing_life",      1, 1, 1, 0.5),
            new LootEntry("skill_page_phantom_dodge",         1, 1, 1, 0.5),
            new LootEntry("skill_page_reactive_bulwark",      1, 1, 1, 0.5),
            new LootEntry("skill_page_relic_hunter",          1, 1, 1, 0.5),
            new LootEntry("skill_page_relentless_hunt",       1, 1, 1, 0.5),
            new LootEntry("skill_page_sharp_blade",           1, 1, 1, 0.5),
            new LootEntry("skill_page_soul_stealer",          1, 1, 1, 0.5),
            new LootEntry("skill_page_spellblade",            1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Combat_Enrage",                 1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_GroundSlam",            1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Combat_AuraBlade",             1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Fireball",               1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Glace_ChargedShot",           1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Combat_ChainHook",             1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_PoisonImbue",           1, 1, 1, 0.5),
            new LootEntry("Eldanior_Manuel_Magie_Air_WindStrike",            1, 1, 1, 0.5),
            new LootEntry("skill_page_steel_constitution",    1, 1, 1, 0.5),
            new LootEntry("skill_page_steel_resolve",         1, 1, 1, 0.5),
            new LootEntry("skill_page_survivor_spirit",       1, 1, 1, 0.5),
            new LootEntry("skill_page_troll_blood",           1, 1, 1, 0.5),
            new LootEntry("skill_page_undying",               1, 1, 1, 0.5),
            new LootEntry("skill_page_unleashed_magic",       1, 1, 1, 0.5),
            new LootEntry("skill_page_unmovable_mountain",    1, 1, 1, 0.5),
            new LootEntry("skill_page_unyielding",            1, 1, 1, 0.5),
            new LootEntry("skill_page_vital_pressure",        1, 1, 1, 0.5),
            new LootEntry("skill_page_vital_recovery",        1, 1, 1, 0.5),
            new LootEntry("skill_page_axe_mastery",           1, 1, 1, 0.5),
            new LootEntry("skill_page_bow_mastery",           1, 1, 1, 0.5),
            new LootEntry("skill_page_spear_mastery",         1, 1, 1, 0.5),
            new LootEntry("skill_page_dagger_mastery",        1, 1, 1, 0.5),
            new LootEntry("skill_page_minor_sword_mastery",   1, 1, 1, 0.5),

            // --- Compétences Rare (0.3%) ---
            new LootEntry("skill_page_acrobatic_poise",             1, 1, 1, 0.3),
            new LootEntry("skill_page_adamantine_bulwark",          1, 1, 1, 0.3),
            new LootEntry("skill_page_ancient_blood",               1, 1, 1, 0.3),
            new LootEntry("skill_page_arcane_devastation",          1, 1, 1, 0.3),
            new LootEntry("skill_page_artifact_hunter",             1, 1, 1, 0.3),
            new LootEntry("Eldanior_Parchemin_Metier_Artisanat",                   1, 1, 1, 0.3),
            new LootEntry("Eldanior_Parchemin_Metier_Cuisine",              1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Fonderie",             1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Armurerie",            1, 1, 1, 0.5),
            new LootEntry("Eldanior_Parchemin_Metier_Forge_Armes",          1, 1, 1, 0.5),
            new LootEntry("Eldanior_Parchemin_Metier_Tannerie",             1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Couture",               1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Maconnerie",            1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Ebenisterie",           1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Peche",                 1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Arcanes",               1, 1, 1, 0.4),
            new LootEntry("Eldanior_Parchemin_Metier_Alchimie",             1, 1, 1, 0.5),
            new LootEntry("Eldanior_Parchemin_Metier_Scierie",              1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Agriculture",          1, 1, 1, 0.8),
            new LootEntry("Eldanior_Parchemin_Metier_Recyclage",            1, 1, 1, 0.8),
            new LootEntry("skill_page_blood_hunt",                  1, 1, 1, 0.3),
            new LootEntry("skill_page_brilliant_mind",              1, 1, 1, 0.3),
            new LootEntry("skill_page_bursting_life",               1, 1, 1, 0.3),
            new LootEntry("skill_page_combat_intuition",            1, 1, 1, 0.3),
            new LootEntry("skill_page_crimson_blade",               1, 1, 1, 0.3),
            new LootEntry("skill_page_crushing_pressure",           1, 1, 1, 0.3),
            new LootEntry("skill_page_destiny_strike",              1, 1, 1, 0.3),
            new LootEntry("skill_page_dragon_lungs",                1, 1, 1, 0.3),
            new LootEntry("skill_page_armor_breaker_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_backstab_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_calm_mind_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_cleave_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_duelist_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_eagle_vision",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_executioner_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_fast_learner_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_feather_fall_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_fortune_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_giant_ward_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_green_thumb_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_guardian_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_hardened_body_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_last_stand_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_light_step_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_lightning_reflexes",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_lumberjack_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_mentor_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_mind_reader",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_purification_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_resilience_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_rune_flow_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_shadow_step_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_storm_skin_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_straight_spine_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_stun_strike_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_thorns_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_unshakable_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_venom_blade_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_victor_feast_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_war_banner_3",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_warrior_swiftness",                 1, 1, 1, 0.3), // passif-nouveau
            new LootEntry("skill_page_fury_strike",                 1, 1, 1, 0.3),
            new LootEntry("skill_page_great_axe_mastery",           1, 1, 1, 0.3),
            new LootEntry("skill_page_halberd_mastery",             1, 1, 1, 0.3),
            new LootEntry("skill_page_heart_of_steel",              1, 1, 1, 0.3),
            new LootEntry("skill_page_hydra_blood",                 1, 1, 1, 0.3),
            new LootEntry("skill_page_iron_skin",                   1, 1, 1, 0.3),
            new LootEntry("skill_page_living_fortress",             1, 1, 1, 0.3),
            new LootEntry("skill_page_mana_fortress",               1, 1, 1, 0.3),
            new LootEntry("skill_page_mana_river",                  1, 1, 1, 0.3),
            new LootEntry("skill_page_marksman_mastery",            1, 1, 1, 0.3),
            new LootEntry("skill_page_master_parry",                1, 1, 1, 0.3),
            new LootEntry("skill_page_monster_slayer_guard",        1, 1, 1, 0.3),
            new LootEntry("skill_page_prophecy_omen",               1, 1, 1, 0.3),
            new LootEntry("skill_page_pure_magic",                  1, 1, 1, 0.3),
            new LootEntry("skill_page_shadow_blade_mastery",        1, 1, 1, 0.3),
            new LootEntry("skill_page_shadow_dodge",                1, 1, 1, 0.3),
            new LootEntry("skill_page_spirit_drain",                1, 1, 1, 0.3),
            new LootEntry("skill_page_steel_body",                  1, 1, 1, 0.3),
            new LootEntry("skill_page_storm_step",                  1, 1, 1, 0.3),
            new LootEntry("skill_page_titan_constitution",          1, 1, 1, 0.3),
            new LootEntry("skill_page_titan_resolve",               1, 1, 1, 0.3),
            new LootEntry("skill_page_unbreakable",                 1, 1, 1, 0.3),
            new LootEntry("skill_page_war_frenzy",                  1, 1, 1, 0.3),

            // --- Compétences Epic (0.1%) ---
            new LootEntry("skill_page_annihilating_pressure",        1, 1, 1, 0.1),
            new LootEntry("skill_page_arcane_annihilation",          1, 1, 1, 0.1),
            new LootEntry("skill_page_arcane_supremacy",             1, 1, 1, 0.1),
            new LootEntry("skill_page_arcane_vampirism",             1, 1, 1, 0.1),
            new LootEntry("skill_page_assassin_blade_mastery",       1, 1, 1, 0.1),
            new LootEntry("skill_page_blood_frenzy",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_cosmic_omen",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_death_hunt",                   1, 1, 1, 0.1),
            new LootEntry("skill_page_diamond_body",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_dimensional_dodge",            1, 1, 1, 0.1),
            new LootEntry("skill_page_divine_bulwark",               1, 1, 1, 0.1),
            new LootEntry("skill_page_divine_strike",                1, 1, 1, 0.1),
            new LootEntry("skill_page_dragon_blood",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_dragon_slayer_guard",          1, 1, 1, 0.1),
            new LootEntry("skill_page_dragon_spear_mastery",         1, 1, 1, 0.1),
            new LootEntry("skill_page_eternal_fortress",             1, 1, 1, 0.1),
            new LootEntry("skill_page_eternal_life",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_genius_mind",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_god_constitution",             1, 1, 1, 0.1),
            new LootEntry("skill_page_god_resolve",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_gravity_defiance",             1, 1, 1, 0.1),
            new LootEntry("skill_page_heart_of_diamond",             1, 1, 1, 0.1),
            new LootEntry("skill_page_invincible",                   1, 1, 1, 0.1),
            new LootEntry("skill_page_legend_hunter",                1, 1, 1, 0.1),
            new LootEntry("skill_page_mana_citadel",                 1, 1, 1, 0.1),
            new LootEntry("skill_page_mana_ocean",                   1, 1, 1, 0.1),
            new LootEntry("skill_page_perfect_parry",                1, 1, 1, 0.1),
            new LootEntry("skill_page_phoenix_blood",                1, 1, 1, 0.1),
            new LootEntry("skill_page_armor_breaker_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_berserker_swiftness",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_calm_mind_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_cleave_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_detection_of_vital_points",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_divine_reflexes",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_duelist_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_executioner_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_fast_learner_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_feather_fall_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_fortune_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_giant_ward_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_green_thumb_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_guardian_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_hardened_body_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_last_stand_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_light_step_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_lumberjack_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_mentor_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_omniscient_vision",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_purification_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_resilience_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_rune_flow_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_shadow_step_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_soul_reader",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_storm_skin_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_straight_spine_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_stun_strike_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_thorns_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_unshakable_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_venom_blade_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_victor_feast_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_war_banner_4",               1, 1, 1, 0.1), // passif-nouveau
            new LootEntry("skill_page_seismic_strike",               1, 1, 1, 0.1),
            new LootEntry("skill_page_sniper_mastery",               1, 1, 1, 0.1),
            new LootEntry("skill_page_steel_skin",                   1, 1, 1, 0.1),
            new LootEntry("skill_page_sword_mastery",                1, 1, 1, 0.1),
            new LootEntry("skill_page_titan_lungs",                  1, 1, 1, 0.1),
            new LootEntry("skill_page_void_blade",                   1, 1, 1, 0.1),
            new LootEntry("skill_page_void_step",                    1, 1, 1, 0.1),
            new LootEntry("skill_page_war_axe_mastery",              1, 1, 1, 0.1),
            new LootEntry("skill_page_war_prophecy",                 1, 1, 1, 0.1),

            // --- Compétences Épique (0.1%) ---

            // --- Compétences Unique (0.05%) ---
            new LootEntry("skill_page_abyss_blade",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_absolute_supremacy",           1, 1, 1, 0.05),
            new LootEntry("skill_page_arcane_oblivion",              1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_body",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_bulwark",               1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_constitution",          1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_lungs",                 1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_mind",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_strike",                1, 1, 1, 0.05),
            new LootEntry("skill_page_cosmic_vampirism",             1, 1, 1, 0.05),
            new LootEntry("skill_page_dimensional_step",             1, 1, 1, 0.05),
            new LootEntry("skill_page_divine_fortress",              1, 1, 1, 0.05),
            new LootEntry("skill_page_divine_parry",                 1, 1, 1, 0.05),
            new LootEntry("skill_page_eternal_blood",                1, 1, 1, 0.05),
            new LootEntry("skill_page_fate_vision",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_heart_of_eternity",            1, 1, 1, 0.05),
            new LootEntry("skill_page_immortal_absolute",            1, 1, 1, 0.05),
            new LootEntry("skill_page_immortal_resolve",             1, 1, 1, 0.05),
            new LootEntry("skill_page_infinite_life",                1, 1, 1, 0.05),
            new LootEntry("skill_page_legendary_axe_mastery",        1, 1, 1, 0.05),
            new LootEntry("skill_page_legendary_dagger_mastery",     1, 1, 1, 0.05),
            new LootEntry("skill_page_legendary_sniper_mastery",     1, 1, 1, 0.05),
            new LootEntry("skill_page_mana_infinity",                1, 1, 1, 0.05),
            new LootEntry("skill_page_myth_hunter",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_rage_frenzy",                  1, 1, 1, 0.05),
            new LootEntry("skill_page_reality_dodge",                1, 1, 1, 0.05),
            new LootEntry("skill_page_soul_crushing_pressure",       1, 1, 1, 0.05),

            // --- Compétences Légendaire (0.02%) ---
            new LootEntry("skill_page_arcane_genesis",               1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_constitution",       1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_fortress",           1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_immortality",        1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_lungs",              1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_parry",              1, 1, 1, 0.02),
            new LootEntry("skill_page_celestial_step",               1, 1, 1, 0.02),
            new LootEntry("skill_page_divin_axe_mastery",            1, 1, 1, 0.02),
            new LootEntry("skill_page_divin_dagger_mastery",         1, 1, 1, 0.02),
            new LootEntry("skill_page_eternity_resolve",             1, 1, 1, 0.02),
            new LootEntry("skill_page_genesis_blood",                1, 1, 1, 0.02),
            new LootEntry("skill_page_genesis_bulwark",              1, 1, 1, 0.02),
            new LootEntry("skill_page_genesis_edge",                 1, 1, 1, 0.02),
            new LootEntry("skill_page_genesis_strike",               1, 1, 1, 0.02),
            new LootEntry("skill_page_heart_of_genesis",             1, 1, 1, 0.02),
            new LootEntry("skill_page_infinite_mind",                1, 1, 1, 0.02),
            new LootEntry("skill_page_infinite_vampirism",           1, 1, 1, 0.02),
            new LootEntry("skill_page_time_dodge",                   1, 1, 1, 0.02),

            // --- Compétences Divin (0.01%) ---

            // --- Skills Divins : Péchés + Anges (0.005%) ---
            new LootEntry("skill_page_peche_orgueil",          1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_colere",           1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_avarice",          1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_envie",            1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_luxure",           1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_gourmandise",      1, 1, 1, 0.005),
            new LootEntry("skill_page_peche_paresse",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_humilite",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_patience",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_temperance",        1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_charite",           1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_bienveillance",     1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_chastete",          1, 1, 1, 0.005),
            new LootEntry("skill_page_ange_diligence",         1, 1, 1, 0.005),

            // --- Consommables stats ---
            new LootEntry("Consomable_Stat_Force_One",         1, 1, 1, 1),
            new LootEntry("Consomable_Stat_Vitalite_One",      1, 1, 1, 1),
            new LootEntry("Consomable_Stat_Intelligence_One",  1, 1, 1, 1),
            new LootEntry("Consomable_Stat_Endurance_One",     1, 1, 1, 1),
            new LootEntry("Consomable_Stat_Agilite_One",       1, 1, 1, 1),
            new LootEntry("Consomable_Stat_Chance_One",        1, 1, 1, 1),
            new LootEntry("Tome_Experience",                   1, 1, 1, 0.5),

            // --- Clé donjon (très rare) ---
            new LootEntry("PortalKey_Dungeon_V1", 1, 1, 1, 0.02)
    ),

    // ============================================================
    //  DONJON TIER 1 (Rank E/D) — Armes/armures bas-mid tier
    // ============================================================
    DUNGEON_TIER1_CHEST("donjon_tier1", 1800,
            // --- Catalogue des armes : epees a une main (scripts/artefacts/weapon_catalog.py) ---
            new LootEntry("Eldanior_Weapon_Sword_Fer", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Courte", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Entrainement", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Sabre_Soldat", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Bronze", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Lame_Garde", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Fer_Usee", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Weapon_Sword_Mercenaire", 1, 1, 1, 1.0),
            new LootEntry("Armor_Wood_Head",            1, 1, 1, 35),
            new LootEntry("Armor_Wood_Chest",           1, 1, 1, 35),
            new LootEntry("Armor_Wood_Hands",           1, 1, 1, 35),
            new LootEntry("Armor_Wood_Legs",            1, 1, 1, 35),
            new LootEntry("Armor_Copper_Head",          1, 1, 1, 30),
            new LootEntry("Armor_Copper_Chest",         1, 1, 1, 30),
            new LootEntry("Armor_Copper_Hands",         1, 1, 1, 30),
            new LootEntry("Armor_Copper_Legs",          1, 1, 1, 30),
            new LootEntry("Armor_Bronze_Head",          1, 1, 1, 25),
            new LootEntry("Armor_Bronze_Chest",         1, 1, 1, 25),
            new LootEntry("Armor_Bronze_Hands",         1, 1, 1, 25),
            new LootEntry("Armor_Bronze_Legs",          1, 1, 1, 25),
            new LootEntry("Weapon_Longsword_Copper",    1, 1, 1, 30),
            new LootEntry("Weapon_Axe_Copper",          1, 1, 1, 28),
            new LootEntry("Weapon_Spear_Copper",        1, 1, 1, 28),
            new LootEntry("Weapon_Spear_Bronze",        1, 1, 1, 22),
            new LootEntry("Weapon_Shield_Copper",       1, 1, 1, 25),
            new LootEntry("Weapon_Staff_Copper",        1, 1, 1, 25),
            new LootEntry("Weapon_Staff_Bronze",        1, 1, 1, 20)
    ),

    // ============================================================
    //  DONJON TIER 2 (Rank C/B) — Armes/armures mid tier
    // ============================================================
    DUNGEON_TIER2_CHEST("donjon_tier2", 2400,
            // --- Catalogue des armes : epees a une main (scripts/artefacts/weapon_catalog.py) ---
            new LootEntry("Eldanior_Weapon_Sword_Croissant", 1, 1, 1, 0.6),
            new LootEntry("Eldanior_Weapon_Sword_Gardien", 1, 1, 1, 0.6),
            new LootEntry("Eldanior_Weapon_Sword_Braise", 1, 1, 1, 0.6),
            new LootEntry("Eldanior_Weapon_Sword_Sabre_Vagabond", 1, 1, 1, 0.6),
            new LootEntry("Eldanior_Weapon_Sword_Runique", 1, 1, 1, 0.6),
            new LootEntry("Armor_Iron_Head",            1, 1, 1, 30),
            new LootEntry("Armor_Iron_Chest",           1, 1, 1, 30),
            new LootEntry("Armor_Iron_Hands",           1, 1, 1, 30),
            new LootEntry("Armor_Iron_Legs",            1, 1, 1, 30),
            new LootEntry("Armor_Steel_Head",           1, 1, 1, 25),
            new LootEntry("Armor_Steel_Chest",          1, 1, 1, 25),
            new LootEntry("Armor_Steel_Hands",          1, 1, 1, 25),
            new LootEntry("Armor_Steel_Legs",           1, 1, 1, 25),
            new LootEntry("Armor_Cobalt_Head",          1, 1, 1, 18),
            new LootEntry("Armor_Cobalt_Chest",         1, 1, 1, 18),
            new LootEntry("Armor_Cobalt_Hands",         1, 1, 1, 18),
            new LootEntry("Armor_Cobalt_Legs",          1, 1, 1, 18),
            new LootEntry("Weapon_Longsword_Iron",      1, 1, 1, 28),
            new LootEntry("Weapon_Longsword_Cobalt",    1, 1, 1, 15),
            new LootEntry("Weapon_Axe_Iron",            1, 1, 1, 25),
            new LootEntry("Weapon_Axe_Cobalt",          1, 1, 1, 14),
            new LootEntry("Weapon_Spear_Iron",          1, 1, 1, 25),
            new LootEntry("Weapon_Spear_Cobalt",        1, 1, 1, 14),
            new LootEntry("Weapon_Shield_Iron",         1, 1, 1, 25),
            new LootEntry("Weapon_Shield_Cobalt",       1, 1, 1, 14),
            new LootEntry("Weapon_Staff_Iron",          1, 1, 1, 25),
            new LootEntry("Weapon_Staff_Cobalt",        1, 1, 1, 14)
    ),

    // ============================================================
    //  DONJON TIER 3 (Rank A) — Armes/armures haut tier + skills
    // ============================================================
    DUNGEON_TIER3_CHEST("donjon_tier3", 3200,
            // --- Catalogue des armes : epees a une main (scripts/artefacts/weapon_catalog.py) ---
            new LootEntry("Eldanior_Weapon_Sword_Givre", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Weapon_Sword_Tempetes", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Weapon_Sword_Croc_Wyverne", 1, 1, 1, 0.3),
            new LootEntry("Eldanior_Weapon_Sword_Sabre_Vent", 1, 1, 1, 0.3),
            new LootEntry("Armor_Thorium_Head",         1, 1, 1, 22),
            new LootEntry("Armor_Thorium_Chest",        1, 1, 1, 22),
            new LootEntry("Armor_Thorium_Hands",        1, 1, 1, 22),
            new LootEntry("Armor_Thorium_Legs",         1, 1, 1, 22),
            new LootEntry("Armor_Mithril_Head",         1, 1, 1, 12),
            new LootEntry("Armor_Mithril_Chest",        1, 1, 1, 12),
            new LootEntry("Armor_Mithril_Hands",        1, 1, 1, 12),
            new LootEntry("Armor_Mithril_Legs",         1, 1, 1, 12),
            new LootEntry("Weapon_Longsword_Thorium",   1, 1, 1, 20),
            new LootEntry("Weapon_Longsword_Mithril",   1, 1, 1, 12),
            new LootEntry("Weapon_Axe_Thorium",         1, 1, 1, 18),
            new LootEntry("Weapon_Axe_Mithril",         1, 1, 1, 11),
            new LootEntry("Weapon_Spear_Thorium",       1, 1, 1, 18),
            new LootEntry("Weapon_Spear_Mithril",       1, 1, 1, 11),
            new LootEntry("Weapon_Staff_Thorium",       1, 1, 1, 18),
            new LootEntry("Weapon_Staff_Mithril",       1, 1, 1, 11),
            new LootEntry("Weapon_Longsword_Flame",     1, 1, 1, 5),
            new LootEntry("Weapon_Staff_Crystal_Flame", 1, 1, 1, 5),
            new LootEntry("Weapon_Staff_Crystal_Ice",   1, 1, 1, 5)
    ),

    // ============================================================
    //  DONJON TIER 4 (Rank S) — Armes/armures légendaires + skills rares
    // ============================================================
    DUNGEON_TIER4_CHEST("donjon_tier4", 4200,
            // --- Catalogue des armes : epees a une main (scripts/artefacts/weapon_catalog.py) ---
            new LootEntry("Artefact_Sword_Gram", 1, 1, 1, 0.03),
            new LootEntry("Artefact_Sword_Solarys", 1, 1, 1, 0.03),
            new LootEntry("Artefact_Sword_Katanas_Jumeaux", 1, 1, 1, 0.03),
            new LootEntry("Artefact_Mousquet_GreenColt", 1, 1, 1, 0.03),   // armes a feu : seulement par les mousquets (2026-11-15)
            new LootEntry("Artefact_Mousquet_BlackBess", 1, 1, 1, 0.03),
            new LootEntry("Artefact_Mousquet_BlueTiger", 1, 1, 1, 0.03),
            new LootEntry("Artefact_Sword_Masamune", 1, 1, 1, 0.1),
            new LootEntry("Artefact_Sword_Croc_Du_Neant", 1, 1, 1, 0.1),
            new LootEntry("Artefact_Sword_Roi_Dechu", 1, 1, 1, 0.1),
            new LootEntry("Armor_Onyxium_Head",         1, 1, 1, 15),
            new LootEntry("Armor_Onyxium_Chest",        1, 1, 1, 15),
            new LootEntry("Armor_Onyxium_Hands",        1, 1, 1, 15),
            new LootEntry("Armor_Onyxium_Legs",         1, 1, 1, 15),
            new LootEntry("Armor_Adamantite_Head",      1, 1, 1, 8),
            new LootEntry("Armor_Adamantite_Chest",     1, 1, 1, 8),
            new LootEntry("Armor_Adamantite_Hands",     1, 1, 1, 8),
            new LootEntry("Armor_Adamantite_Legs",      1, 1, 1, 8),
            new LootEntry("Armor_Prisma_Head",          1, 1, 1, 3),
            new LootEntry("Armor_Prisma_Chest",         1, 1, 1, 3),
            new LootEntry("Armor_Prisma_Hands",         1, 1, 1, 3),
            new LootEntry("Armor_Prisma_Legs",          1, 1, 1, 3),
            new LootEntry("Weapon_Longsword_Adamantite",1, 1, 1, 8),
            new LootEntry("Weapon_Longsword_Void",      1, 1, 1, 5),
            new LootEntry("Weapon_Longsword_Spectral",  1, 1, 1, 5),
            new LootEntry("Weapon_Longsword_Praetorian",1, 1, 1, 3),
            new LootEntry("Weapon_Axe_Adamantite",      1, 1, 1, 8),
            new LootEntry("Weapon_Spear_Adamantite",    1, 1, 1, 8),
            new LootEntry("Weapon_Club_Adamantite",     1, 1, 1, 8),
            new LootEntry("Weapon_Shield_Adamantite",   1, 1, 1, 8),
            new LootEntry("Weapon_Staff_Adamantite",    1, 1, 1, 8),
            new LootEntry("Weapon_Staff_Doomed",        1, 1, 1, 4),
            new LootEntry("Weapon_Shield_Orbis_Knight", 1, 1, 1, 3),
            new LootEntry("Weapon_Club_Doomed",         1, 1, 1, 3)
    ),

    // ============================================================
    //  DONJON BOSS — Loot spécial boss de donjon (toutes tiers)
    // ============================================================
    DUNGEON_BOSS_CHEST("donjon_boss", 7200,
            new LootEntry("Eldanior_Manuel_Magie_Combat_TransformationArme", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Prophetie", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Revelation", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Presage", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Espace_PorteMondes", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Espace_Labyrinthe", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_PlanArchitecte", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Supernova", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_NaineBlanche", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Feu_PluieCometes", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_MareeGravitationnelle", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Espace_Reecriture", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_MatiereVive", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Terre_ColossePierre", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Faconnage", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_GolemsCristal", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Resurrection", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_OndeOriginelle", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Glace_SculpteurDeGlace", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Feu_EruptionPrimordiale", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_SilenceNeant", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Espace_FissureVide", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Effacement", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Espace_Bannissement", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_PilierDuMonde", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Espace_LoiArcanique", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_CouronneAutorite", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_LentilleGravitationnelle", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Air_TempeteFeuilles", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Terre_EspritForet", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Bosquet", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Petrification", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_PierrePhilosophale", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_NuageToxique", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Terre_Rempart", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_Inversion", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Terre_PilierAscendant", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Enseignement", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Temps_SavoirAccelere", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_SanctuaireMineur", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_Decret", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Reflexion", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_NuageOrage", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Eternite", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_AvatarOrage", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_RayonArcanique", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Feu_Meteore", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Temps_EchosDuPasse", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Surregime", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Temps_ArretDuTemps", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Temps_BulleTemporelle", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Sentence", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Espace_OeilOmniscient", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Temps_RetourEnArriere", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Distorsion", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_RayonCeleste", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Temps_Prescience", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_CeintureAsteroides", 1, 1, 1, 2.0),
            // --- Catalogue des armes : epees a une main (scripts/artefacts/weapon_catalog.py) ---
            new LootEntry("Artefact_Sword_Excalibur", 1, 1, 1, 0.02),
            new LootEntry("Eldanior_Parchemin_Metier_Forge_Divine",         1, 1, 1, 0.2),
            new LootEntry("Artefact_Sword_Gram", 1, 1, 1, 0.08),
            new LootEntry("Artefact_Sword_Solarys", 1, 1, 1, 0.08),
            new LootEntry("Artefact_Sword_Katanas_Jumeaux", 1, 1, 1, 0.08),
            new LootEntry("Artefact_Mousquet_GreenColt", 1, 1, 1, 0.08),   // armes a feu : seulement par les mousquets (2026-11-15)
            new LootEntry("Artefact_Mousquet_BlackBess", 1, 1, 1, 0.08),
            new LootEntry("Artefact_Mousquet_BlueTiger", 1, 1, 1, 0.08),
            new LootEntry("Artefact_Sword_Masamune", 1, 1, 1, 0.2),
            new LootEntry("Artefact_Sword_Croc_Du_Neant", 1, 1, 1, 0.2),
            new LootEntry("Artefact_Sword_Roi_Dechu", 1, 1, 1, 0.2),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Marionnette", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_PacteDeSang", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Hallucination", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_GalerieDesGlaces", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_ArmeeDesTombes", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_FormeSpectrale", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_DomaineDeLaMort", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Phylactere", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Air_DanseDesVents", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Terre_TremblementTectonique", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Feu_DomaineElementaire", 1, 1, 1, 1.5),
            new LootEntry("Eldanior_Manuel_Magie_Glace_Blizzard", 1, 1, 1, 2.0),
            // --- Artefact divin : Gungnir, la Lance d'Odin ---
            new LootEntry("Artefact_Gungnir", 1, 1, 1, 0.02),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_Doppelganger", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_Clonage", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_Telekinesie", 1, 1, 1, 2.0),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_AutoriteGravitationnelle", 1, 1, 1, 1.0),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_PuitsGravitationnel", 1, 1, 1, 1.5),
            // Sorts divins (Courroux de Muspelheim, Sanctuaire de Taranis, Gilgamesh Babylon, Porte de Niflheim, Avenement de Bahamut)
            new LootEntry("Eldanior_Manuel_Magie_Feu_CourrouxMuspelheim", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Foudre_SanctuaireTaranis", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Dragonic_AvenementBahamut", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Dragonic_AvatarDragon", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Temps_SablierChronos", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Spatial_AbimeChaos", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Espace_PontBifrost", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Tenebres_VoileNyx", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Lumiere_SanctuaireApollon", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Air_CourrouxFujin", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Terre_ReveilGaia", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Terre_EveilYggdrasil", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Combat_GilgameshBabylon", 1, 1, 1, 1),
            new LootEntry("Eldanior_Manuel_Magie_Glace_PorteNiflheim", 1, 1, 1, 1),
            new LootEntry("Armor_Onyxium_Head",         1, 1, 1, 20),
            new LootEntry("Armor_Onyxium_Chest",        1, 1, 1, 20),
            new LootEntry("Armor_Onyxium_Hands",        1, 1, 1, 20),
            new LootEntry("Armor_Onyxium_Legs",         1, 1, 1, 20),
            new LootEntry("Armor_Adamantite_Head",      1, 1, 1, 12),
            new LootEntry("Armor_Adamantite_Chest",     1, 1, 1, 12),
            new LootEntry("Armor_Adamantite_Hands",     1, 1, 1, 12),
            new LootEntry("Armor_Adamantite_Legs",      1, 1, 1, 12),
            new LootEntry("Armor_Prisma_Head",          1, 1, 1, 5),
            new LootEntry("Armor_Prisma_Chest",         1, 1, 1, 5),
            new LootEntry("Armor_Prisma_Hands",         1, 1, 1, 5),
            new LootEntry("Armor_Prisma_Legs",          1, 1, 1, 5),
            new LootEntry("Weapon_Longsword_Void",      1, 1, 1, 8),
            new LootEntry("Weapon_Longsword_Spectral",  1, 1, 1, 8),
            new LootEntry("Weapon_Daggers_Void_Crystal",1, 1, 1, 6),
            new LootEntry("Weapon_Staff_Voidcrystal",   1, 1, 1, 6),
            new LootEntry("Weapon_Longsword_Praetorian",1, 1, 1, 5),
            new LootEntry("Weapon_Staff_Doomed",        1, 1, 1, 6),
            new LootEntry("Weapon_Shield_Orbis_Incandescent", 1, 1, 1, 3),
            new LootEntry("Weapon_Spear_Double_Incandescent", 1, 1, 1, 4),
            new LootEntry("Weapon_Shield_Praetorian",   1, 1, 1, 4),
            new LootEntry("Weapon_Shortbow_Vampire",    1, 1, 1, 6),
            new LootEntry("skill_page_battle_frenzy",   1, 1, 1, 3),
            new LootEntry("skill_page_armor_breaker_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_arrow_ward_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_berserker_blood_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_bloodthirst_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_brutal_crit_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_calm_mind_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_cleave_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_combatant_swiftness",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_counter_dodge_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_curse_reflect_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_defiant_gaze_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_dodge_recovery_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_duelist_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_duelist_ward_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_elemental_skin_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_executioner_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_fast_learner_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_feather_fall_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_first_hit_ward_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_fortune_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_giant_slayer_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_giant_ward_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_green_thumb_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_guardian_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_hardened_body_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_hawk_eye",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_heavy_armor_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_iron_spirit_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_last_stand_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_light_step_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_lumberjack_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_mana_thrift_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_master_tracker",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_mentor_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_psychic_awareness",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_purification_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_quick_reflexes_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_resilience_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_rune_attunement_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_rune_flow_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_shadow_step_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_silver_tongue_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_storm_skin_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_straight_spine_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_stun_strike_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_thorns_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_thunder_reflexes",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_unbending_soul_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_unshakable_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_venom_blade_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_victor_feast_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_war_banner_2",1, 1, 1, 3), // passif-nouveau
            new LootEntry("skill_page_predatory_strike",1, 1, 1, 3),
            new LootEntry("skill_page_soul_stealer",    1, 1, 1, 2),
            new LootEntry("skill_page_spellblade",      1, 1, 1, 3),
            new LootEntry("Consomable_Stat_Force_One",  1, 1, 1, 10),
            new LootEntry("Consomable_Stat_Vitalite_One",1, 1, 1, 10),
            new LootEntry("Consomable_Stat_Intelligence_One", 1, 1, 1, 10),
            new LootEntry("Tome_Experience",            1, 1, 1, 20),
            new LootEntry("PortalKey_Dungeon_V1",       1, 1, 1, 15)
    ),

    // ============================================================
    //  CLES DE BOSS — une cle garantie par joueur, coffres ChestTreasureCleBoss* a placer dans le donjon
    // ============================================================
    CLE_BOSS_ED("cle_boss_ed", 3600, new LootEntry("Eldanior_Cle_Boss_ED", 1, 1, 1, 100)),
    CLE_BOSS_CB("cle_boss_cb", 3600, new LootEntry("Eldanior_Cle_Boss_CB", 1, 1, 1, 100)),
    CLE_BOSS_A("cle_boss_a", 3600, new LootEntry("Eldanior_Cle_Boss_A", 1, 1, 1, 100)),
    CLE_BOSS_S("cle_boss_s", 3600, new LootEntry("Eldanior_Cle_Boss_S", 1, 1, 1, 100));

    private final String tableId;
    private final long cooldownSeconds;
    private final LootEntry[] entries;

    LootTableConfig(String tableId, long cooldownSeconds, LootEntry... entries) {
        this.tableId = tableId;
        this.cooldownSeconds = cooldownSeconds;
        this.entries = entries;
    }

    public String getTableId() {
        return tableId;
    }

    public long getCooldownMillis() {
        return cooldownSeconds * 1000L;
    }

    public LootEntry[] getEntries() {
        return entries;
    }

    public List<ItemStack> generateLoot(long seed) {
        Random rng = new Random(seed);
        List<ItemStack> result = new ArrayList<>();

        for (LootEntry entry : entries) {
            if (rng.nextDouble() * 100.0 < entry.dropChance()) {
                int quantity = entry.minQuantity();
                if (entry.maxQuantity() > entry.minQuantity()) {
                    quantity += rng.nextInt(entry.maxQuantity() - entry.minQuantity() + 1);
                }
                result.add(new ItemStack(entry.itemId(), quantity));
            }
        }

        return result;
    }

    public static LootTableConfig getById(String tableId) {
        for (LootTableConfig table : values()) {
            if (table.tableId.equalsIgnoreCase(tableId)) {
                return table;
            }
        }
        return DEFAULT;
    }

    public record LootEntry(String itemId, int maxStack, int minQuantity, int maxQuantity, double dropChance) {
    }
}
