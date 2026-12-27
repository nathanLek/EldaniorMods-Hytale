package com.eldanior.system.util;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/**
 * Plaque de nom d'une entite, ecrite seulement si son texte change (2026-12-23). Reposer un Nameplate identique le renvoie
 * quand meme a tous les joueurs proches : les systemes qui la rafraichissent toutes les 0,5 a 2 s (PNJ a titre, boss,
 * joueurs, familiers...) n'envoient plus rien tant que le nom ne bouge pas.
 */
public final class Plates {

    private Plates() {}

    public static void set(Store<EntityStore> store, Ref<EntityStore> ref, String text) {
        if (!same(store, ref, text)) store.putComponent(ref, Nameplate.getComponentType(), new Nameplate(text));
    }

    /** Variante differee (dans un tick) : comparaison avec l'etat actuel du store. */
    public static void set(Store<EntityStore> store, CommandBuffer<EntityStore> cb, Ref<EntityStore> ref, String text) {
        if (!same(store, ref, text)) cb.putComponent(ref, Nameplate.getComponentType(), new Nameplate(text));
    }

    private static boolean same(Store<EntityStore> store, Ref<EntityStore> ref, String text) {
        Nameplate np = store.getComponent(ref, Nameplate.getComponentType());
        return np != null && text != null && text.equals(np.getText());
    }
}
