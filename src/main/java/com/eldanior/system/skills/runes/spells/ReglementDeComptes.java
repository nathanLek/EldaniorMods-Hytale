package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Rune du Reglement de Comptes (Tenebres, Legendaire ; Roi des Bas-Fonds) : tous les ennemis a 20 blocs (10 au plus) sont
 * designes ; 1,5 s plus tard, une lame d'ombre frappe chacun : 500, doubles sous 25 % de PV ; les survivants sont
 * etourdis 2 s.
 * Fiche de conception : scripts/runes/specs/Rune_ReglementDeComptes.json
 */
public final class ReglementDeComptes implements RuneSpell {

    private static final double RADIUS = 20;
    private static final int MAX_TARGETS = 10;
    private static final long DELAY_MS = 1_500, STUN_MS = 2_000;
    private static final float DAMAGE = 500f, LOW_HP = 0.25f;
    private static final String CAUSE = "Physical";

    private static final String FX_MARK = "Nyx_Chain_Anchor", FX_STRIKE = "Impact_Daggers_Signature", FX_VOID = "Nyx_Void";
    private static final String SFX_MARK = "SFX_Crawler_Void_Alerted", SFX_STRIKE = "SFX_Daggers_T2_Slash_Impact";

    @Override public String id() { return "ReglementDeComptes"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> all = new ArrayList<>(Kit.sphere(caster, pos, RADIUS, store));
        if (all.isEmpty()) return null;
        all.sort(Comparator.comparingDouble(e -> { Vector3d p = SpellFx.position(e, store); return p == null ? 1e9 : p.distanceSquared(pos); }));
        List<Ref<EntityStore>> marked = new ArrayList<>(all.subList(0, Math.min(MAX_TARGETS, all.size())));
        for (Ref<EntityStore> e : marked) {
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) SpellFx.fx(FX_MARK, new Vector3d(c).add(0, 1.2, 0), 0.7f, store, cb);
        }
        SpellFx.sound(SFX_MARK, pos, cb);
        return new Active(marked);
    }

    private static final class Active extends Kit.Timed {
        final List<Ref<EntityStore>> marked;
        Active(List<Ref<EntityStore>> marked) { super(DELAY_MS, 0); this.marked = marked; }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Ref<EntityStore> e : marked) {
                if (!Kit.alive(e, store)) continue;
                Vector3d c = Kit.chestOf(e, store);
                if (c != null) SpellFx.fx(FX_VOID, c, 0.8f, store, cb);
                float amount = Kit.hpFrac(e, store) < LOW_HP ? DAMAGE * 2 : DAMAGE;
                Kit.hit(caster, e, CAUSE, Degats.effet(amount), null, FX_STRIKE, SFX_STRIKE, store, cb);
                Kit.stun(e, STUN_MS, store, cb);
            }
        }
    }
}
