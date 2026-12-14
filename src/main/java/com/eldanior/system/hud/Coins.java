package com.eldanior.system.hud;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.eldanior.system.util.Inv;

/**
 * Pieces portees affichees en haut de l'ecran (HUD et barre du menu systeme, 2026-11-30) : imperiales, or, argent, cuivre,
 * comptees en une passe sur l'inventaire (sac a dos, sac, barre d'action). Ordre = {@link #IDS}.
 */
public final class Coins {

    private Coins() {}

    public static final String[] IDS = {"Elda_Imperial_Coins", "Elda_Gold_Coins", "Elda_Silver_Coins", "Elda_Copper_Coins"};
    /** Suffixes des identifiants d'interface (#IbImp, #TbGold...). */
    public static final String[] KEYS = {"Imp", "Gold", "Silver", "Copper"};

    public static long[] carried(Player player) {
        long[] n = new long[IDS.length];
        var bag = Inv.of(player).getCombinedBackpackStorageHotbar();
        for (short s = 0; s < bag.getCapacity(); s++) {
            ItemStack st = bag.getItemStack(s);
            if (st == null || st.isEmpty()) continue;
            String id = st.getItemId();
            for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) { n[i] += st.getQuantity(); break; }
        }
        return n;
    }

    public static String group(long v) {
        return String.format(java.util.Locale.FRANCE, "%,d", v).replace(' ', ' ').replace(' ', ' ');
    }
}
