package com.eldanior.system.util;

import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;

/** Cause d'un coup, sans Damage.getCause() (deprecie, serveur 0.8.1) : retrouvee par son index dans la table des causes. */
public final class DamageCauses {

    private DamageCauses() {
    }

    /** Cause du coup ; null si elle est inconnue. */
    public static DamageCause of(Damage d) {
        return d != null ? DamageCause.getAssetMap().getAsset(d.getDamageCauseIndex()) : null;
    }
}
