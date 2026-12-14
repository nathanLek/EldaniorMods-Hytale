package com.eldanior.system.util;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import org.bson.BsonDocument;
import org.bson.BsonValue;

/**
 * Metadonnees d'un objet, sans ItemStack.getMetadata() (deprecie, serveur 0.8.1) : on les relit dans l'encodage de
 * l'objet par son propre codec (cle « Metadata »), ce qui garde les types BSON (Int32, Int64...) tels quels.
 */
public final class ItemMeta {

    private ItemMeta() {
    }

    /** Metadonnees de l'objet (copie, modifiable) ; null s'il n'en a pas. */
    public static BsonDocument of(ItemStack st) {
        if (st == null) return null;
        BsonValue v = ItemStack.CODEC.encode(st, new ExtraInfo());
        BsonValue md = v != null && v.isDocument() ? v.asDocument().get("Metadata") : null;
        return md != null && md.isDocument() && !md.asDocument().isEmpty() ? md.asDocument().clone() : null;
    }

    /** L'objet a-t-il des metadonnees ? */
    public static boolean has(ItemStack st) {
        return of(st) != null;
    }
}
