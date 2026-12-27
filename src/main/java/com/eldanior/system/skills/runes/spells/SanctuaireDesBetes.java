package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Sanctuaire des Betes (Lumiere, Unique ; Gardien des Betes Sacrees) : invoque un cerf sacre (PNJ
 * Eldanior_Summon_Cerf_Sacre, 600 PV) pour 15 s : allies a 10 blocs de lui +25 % de resistance et +2 % de PV/s ; ennemis a
 * 4 blocs repousses (80, toutes les 2 s) ; il frappe 50 chaque seconde.
 * Fiche de conception : scripts/runes/specs/Rune_SanctuaireDesBetes.json
 */
public final class SanctuaireDesBetes implements RuneSpell {

    private static final double AURA = 10, REPEL = 4, HUNT = 15;
    private static final long DURATION_MS = 15_000, EVERY_MS = 1_000;
    private static final float HP = 600f, HIT = 50f, REPEL_DAMAGE = 80f, REGEN = 0.02f, REFRESH_SEC = 1.6f;
    private static final String CAUSE = "Elemental";

    private static final String ROLE = "Eldanior_Summon_Cerf_Sacre";
    private static final String FX_ARRIVE = "Apollo_Sacred_Ground", FX_PULSE = "Apollo_Heal_Pulse", FX_REPEL = "Bifrost_Divine",
            FX_GONE = "Divine_Smoke_Short", FX_HIT = "Impact_Sword_Basic";
    private static final String SFX_ARRIVE = "SFX_Deployable_Totem_Heal_Spawn", SFX_REPEL = "SFX_Shield_T2_Impact", SFX_HIT = "SFX_Sword_T2_Impact";

    @Override public String id() { return "SanctuaireDesBetes"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Vector3d fwd = SpellFx.forward(caster, store);
        if (pos == null) return null;
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        Vector3d at = new Vector3d(pos).add(new Vector3d(-fwd.z, 0, fwd.x).mul(2));
        pack.add(SpellFx.world(store), ROLE, at, new Vector3d(at).add(fwd), HP, null, HIT, 3.0, System.currentTimeMillis());
        SpellFx.fx(FX_ARRIVE, at, 1.0f, store, cb);
        SpellFx.sound(SFX_ARRIVE, at, cb);
        return new Active(pack, at);
    }

    private static final class Active extends BeastInstance {
        final Vector3d spawn;
        int n;
        Active(Kit.Pack pack, Vector3d spawn) { super(pack, DURATION_MS, EVERY_MS, CAUSE, FX_HIT, SFX_HIT); this.spawn = spawn; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d stag = pack.pos(0, store);
            if (stag == null) stag = pack.present(0) ? spawn : null;
            if (stag != null) {
                SpellFx.fx(FX_PULSE, stag, 0.8f, store, cb);
                for (Ref<EntityStore> al : SpellFx.alliesAround(caster, stag, AURA, store)) {
                    Kit.buff(al, Kit.guard(25), REFRESH_SEC, store);
                    Kit.healPct(al, REGEN, store);
                }
                if (n++ % 2 == 0) {
                    boolean any = false;
                    for (Ref<EntityStore> e : Kit.sphere(caster, stag, REPEL, store)) {
                        Vector3d p = SpellFx.position(e, store);
                        Kit.hit(caster, e, CAUSE, Degats.effet(REPEL_DAMAGE), p == null ? null : Kit.away(stag, p, 9, 4), null, null, store, cb);
                        any = true;
                    }
                    if (any) { SpellFx.fx(FX_REPEL, Kit.chest(stag), 1.0f, store, cb); SpellFx.sound(SFX_REPEL, stag, cb); }
                }
            }
            return super.pulse(caster, now, store, cb);
        }
    }
}
