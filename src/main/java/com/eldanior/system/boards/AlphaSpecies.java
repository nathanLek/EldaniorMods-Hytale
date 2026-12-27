package com.eldanior.system.boards;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** GENERE par scripts/monstres/gen_alphas.py, ne pas modifier a la main. */
public final class AlphaSpecies {

    private AlphaSpecies() {
    }

    /** Alphas predateurs : especes de boss (role, nom, taille du modele). */
    static final List<MonsterContracts.Species> BOSSES = List.of(
            new MonsterContracts.Species("Eldanior_Alpha_Loup", "Loup alpha", 1.17f),
            new MonsterContracts.Species("Eldanior_Alpha_Ours", "Ours alpha", 1.62f),
            new MonsterContracts.Species("Eldanior_Alpha_Tigre", "Tigre alpha", 1.3f),
            new MonsterContracts.Species("Eldanior_Alpha_Leopard", "Panthère alpha", 1.3f),
            new MonsterContracts.Species("Eldanior_Alpha_Hyene", "Hyène alpha", 1.3f),
            new MonsterContracts.Species("Eldanior_Alpha_Raptor", "Raptor alpha", 1.43f),
            new MonsterContracts.Species("Eldanior_Alpha_Crocodile", "Crocodile alpha", 1.69f),
            new MonsterContracts.Species("Eldanior_Alpha_Araignee", "Araignée alpha", 1.3f),
            new MonsterContracts.Species("Eldanior_Alpha_Scorpion", "Scorpion alpha", 1.3f),
            new MonsterContracts.Species("Eldanior_Alpha_Yeti", "Yéti alpha", 1.95f),
            new MonsterContracts.Species("Eldanior_Alpha_Renard", "Renard alpha", 1.3f));

    /** Alphas paisibles : role du jeu -> son Alpha, qui le remplace a 1 apparition sur 100 (AlphaSpawns). */
    public static final Map<String, String> WILD = new HashMap<>();

    static {
        WILD.put("Wolf_Black", "Eldanior_Alpha_Loup");
        WILD.put("Wolf_White", "Eldanior_Alpha_Loup");
        WILD.put("Bear_Grizzly", "Eldanior_Alpha_Ours");
        WILD.put("Bear_Polar", "Eldanior_Alpha_Ours");
        WILD.put("Tiger_Sabertooth", "Eldanior_Alpha_Tigre");
        WILD.put("Leopard_Snow", "Eldanior_Alpha_Leopard");
        WILD.put("Hyena", "Eldanior_Alpha_Hyene");
        WILD.put("Raptor_Cave", "Eldanior_Alpha_Raptor");
        WILD.put("Crocodile", "Eldanior_Alpha_Crocodile");
        WILD.put("Spider_Cave", "Eldanior_Alpha_Araignee");
        WILD.put("Scorpion", "Eldanior_Alpha_Scorpion");
        WILD.put("Yeti", "Eldanior_Alpha_Yeti");
        WILD.put("Fox", "Eldanior_Alpha_Renard");
        WILD.put("Rabbit", "Eldanior_Alpha_Lapin");
        WILD.put("Bunny", "Eldanior_Alpha_Lapin");
        WILD.put("Boar", "Eldanior_Alpha_Sanglier");
        WILD.put("Pig_Wild", "Eldanior_Alpha_Sanglier");
        WILD.put("Warthog", "Eldanior_Alpha_Phacochere");
        WILD.put("Deer_Stag", "Eldanior_Alpha_Cerf");
        WILD.put("Moose_Bull", "Eldanior_Alpha_Elan");
        WILD.put("Bison", "Eldanior_Alpha_Bison");
        WILD.put("Ram", "Eldanior_Alpha_Belier");
        WILD.put("Goat", "Eldanior_Alpha_Chevre");
        WILD.put("Antelope", "Eldanior_Alpha_Antilope");
        WILD.put("Mosshorn", "Eldanior_Alpha_Mosshorn");
        WILD.put("Chicken", "Eldanior_Alpha_Poulet");
        WILD.put("Chicken_Desert", "Eldanior_Alpha_Poulet");
        WILD.put("Turkey", "Eldanior_Alpha_Dindon");
    }
}
