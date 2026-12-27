package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune de la Nuit sans Fin (Tenebres, Legendaire ; Ombre Supreme) : 20 s, 20 blocs autour du lanceur : ennemis 30 par
 * seconde, ralentis, aveugles (statut repose toutes les 3 s) ; allies (lanceur compris) +30 % de degats et perdus de vue
 * par les monstres de la zone.
 * Fiche de conception : scripts/runes/specs/Rune_NuitSansFin.json
 */
public final class NuitSansFin implements RuneSpell {

    private static final long DURATION_MS = 20_000, EVERY_MS = 1_000;
    private static final double RADIUS = 20;
    private static final float DAMAGE = 30f, BLIND_SEC = 3.5f;
    private static final int FORCE = 30, BLIND_EVERY = 3;
    private static final String CAUSE = "Elemental";

    private static final String FX_NIGHT = "Nyx_Mist", FX_FALL = "Nyx_Void";
    private static final String SFX_FALL = "SFX_Portal_Void";

    @Override public String id() { return "NuitSansFin"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_FALL, new Vector3d(pos).add(0, 4, 0), 2.5f, store, cb);
        SpellFx.sound2dNear(SFX_FALL, pos, 30, store);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int n;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            boolean blind = n++ % BLIND_EVERY == 0;
            Kit.scatter(FX_NIGHT, pos, RADIUS, 10, 1.2f, store, cb);
            var allies = SpellFx.alliesAround(caster, pos, RADIUS, store);
            for (Ref<EntityStore> a : allies) Kit.buff(a, Kit.force(FORCE), 1.5f, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
                Kit.hit(caster, e, CAUSE, DAMAGE, null, null, null, store, cb);
                Kit.slow(e, 1.5f, cb);
                if (blind) Statuts.apply(e, store, StatutType.AVEUGLE, BLIND_SEC, 1, caster);
                if (!Kit.isPlayer(e, store)) for (Ref<EntityStore> a : allies) Kit.lose(e, a, 1.5, store);
            }
            return false;
        }
    }
}
