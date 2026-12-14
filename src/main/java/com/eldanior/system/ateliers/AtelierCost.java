package com.eldanior.system.ateliers;

import com.eldanior.system.economy.PriceBook;
import com.eldanior.system.shop.CoinWallet;

/**
 * Cout de production des ateliers (2026-12-06, demande de l'utilisateur : « le PNJ ne travaille pas gratuitement ») : le
 * joueur paie l'artisan a chaque fabrication ou lot, avec ses pieces puis son compte en banque (Primes.payWithBank).
 *
 * Cout d'une fabrication : RATE de la valeur de l'objet fabrique (PriceBook, cuivres) x quantite produite, au moins 1 cuivre ;
 * objet sans prix : 1 + niveau / 2 cuivres. Recalcule a chaque affichage (les prix de /es prix comptent tout de suite).
 */
public final class AtelierCost {

    private AtelierCost() {}

    /** Part de la valeur de l'objet payee a l'artisan. */
    public static final double RATE = 0.08;

    /** Cout de n fabrications de la recette, en cuivres. */
    public static long of(AtelierRecipes.Entry e, int n) {
        if (e == null || n <= 0) return 0;
        long value = -1;
        try { value = PriceBook.value(e.output()); } catch (Exception ignored) { }
        long one = value > 0 ? Math.max(1, Math.round(value * e.outputQty() * RATE)) : 1 + e.level() / 2;
        return one * n;
    }

    public static String format(long cost) {
        return cost <= 0 ? "Gratuit" : CoinWallet.format(cost);
    }
}
