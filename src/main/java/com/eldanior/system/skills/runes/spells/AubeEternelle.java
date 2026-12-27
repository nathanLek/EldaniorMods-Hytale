package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;
import java.util.HashSet;
import java.util.Set;

/**
 * Rune de l'Aube Eternelle (Lumiere, Legendaire ; Lumiere du Monde) : 20 s, soleil au-dessus du lanceur (20 blocs) :
 * ennemis 50/s (100 pour les morts-vivants), aveugles en entrant ; allies +2 % de PV/s et +15 % de degats ; a la fin, 600.
 * Fiche de conception : scripts/runes/specs/Rune_AubeEternelle.json
 */
public final class AubeEternelle implements RuneSpell {

    private static final double RADIUS = 20, SUN = 7;
    private static final long DURATION_MS = 20_000, EVERY_MS = 1_000;
    private static final float DAMAGE = 50f, UNDEAD = 100f, REGEN = 0.02f, REFRESH_SEC = 1.6f, BLIND_SEC = 3f, SUNSET = 600f;
    private static final String CAUSE = "Elemental";
    private static final String FX_SUN = "Bifrost_Divine", FX_RAYS = "Apollo_Light_Rain", FX_END = "Bifrost_Pillar";
    private static final String SFX_RISE = "SFX_Divine_Respawn", SFX_SET = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "AubeEternelle"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_SUN, new Vector3d(pos).add(0, SUN, 0), 2.0f, store, cb);
        SpellFx.sound(SFX_RISE, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final Set<Ref<EntityStore>> seen = new HashSet<>();
        int n;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            if (n++ % 2 == 0) {
                SpellFx.fx(FX_SUN, new Vector3d(pos).add(0, SUN, 0), 1.6f, store, cb);
                Kit.scatter(FX_RAYS, pos, RADIUS * 0.6, 3, 0.8f, store, cb);
            }
            for (Ref<EntityStore> e : Kit.sphere(caster, pos, RADIUS, store)) {
                Kit.hit(caster, e, CAUSE, Degats.rapport(SpellFx.isUndead(e, store) ? UNDEAD : DAMAGE, DAMAGE), null, null, null, store, cb);
                if (seen.add(e)) Statuts.apply(e, store, StatutType.AVEUGLE, BLIND_SEC, 1, caster);
            }
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
                Kit.healPct(al, REGEN, store);
                Kit.buff(al, Kit.force(15), REFRESH_SEC, store);
            }
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            SpellFx.fx(FX_END, pos, 2.0f, store, cb);
            SpellFx.sound(SFX_SET, pos, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, pos, RADIUS, store)) Kit.hit(caster, e, CAUSE, SUNSET, null, null, null, store, cb);
        }
    }
}
