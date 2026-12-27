package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.List;

/**
 * Rune du Cri des Cent Lames (Combat, Epic ; maison Warbane) : cri a 10 blocs, 200 degats et 3 s d'entrave ; le lanceur
 * gagne 25 % de degats pendant 8 s, plus 5 % par ennemi touche (50 % au plus). Les paliers d'effet existants sont
 * 25, 30, 40 et 50 % : le bonus est arrondi au palier inferieur.
 * Fiche de conception : scripts/runes/specs/Rune_CriCentLames.json
 */
public final class CriCentLames implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double RADIUS = 10;
    private static final float DAMAGE = 200f, SHACKLE_SEC = 3f, BUFF_SEC = 8f;
    private static final int BASE = 25, PER_HIT = 5, CAP = 50;
    private static final int[] STEPS = {50, 40, 30, 25};
    private static final String CAUSE = "Physical";

    // ===== Assets =====
    private static final String FX_CRY = "Chaos_Shockwave", FX_HIT = "Critical_Hit_Blood";
    private static final String SFX_CRY = "SFX_Bear_Voidtaken_Roar";

    @Override public String id() { return "CriCentLames"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_CRY, new Vector3d(pos).add(0, 0.4, 0), 1.6f, store, cb);
        SpellFx.sound(SFX_CRY, pos, cb);
        List<Ref<EntityStore>> hit = Kit.sphere(caster, Kit.chest(pos), RADIUS, store);
        for (Ref<EntityStore> e : hit) {
            Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, null, store, cb);
            Kit.buff(e, Kit.SLOW_HARD, SHACKLE_SEC, cb);
        }
        int pct = Math.min(CAP, BASE + PER_HIT * hit.size());
        int step = BASE;
        for (int s : STEPS) if (s <= pct) { step = s; break; }
        Kit.buff(caster, Kit.force(step), BUFF_SEC, cb);
        return null;
    }
}
