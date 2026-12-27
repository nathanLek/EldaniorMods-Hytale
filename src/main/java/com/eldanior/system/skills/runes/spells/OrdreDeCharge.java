package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune de l'Ordre de Charge (Combat, Epic ; Warlord) : le cor sonne ; allies a 15 blocs (lanceur compris) : hate et
 * +15 % de degats 6 s ; puis charge de 12 blocs : chaque ennemi percute subit 250, est renverse et etourdi 1 s.
 * Fiche de conception : scripts/runes/specs/Rune_OrdreDeCharge.json
 */
public final class OrdreDeCharge implements RuneSpell {

    private static final double ALLY_RADIUS = 15, RANGE = 12, SPEED = 20, HIT_RADIUS = 1.8;
    private static final float BUFF_SEC = 6f, DAMAGE = 250f;
    private static final int FORCE = 15;
    private static final long STUN_MS = 1_000;
    private static final String CAUSE = "Physical";

    private static final String FX_HORN = "Chaos_Shockwave", FX_HIT = "Impact_Sword_Charged", FX_TRAIL = "Gaia_Dust_Burst";
    private static final String SFX_HORN = "SFX_Gobliterator_Arena_Horn", SFX_HIT = "SFX_Battleaxe_T2_Impact";

    @Override public String id() { return "OrdreDeCharge"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        for (Ref<EntityStore> a : SpellFx.alliesAround(caster, pos, ALLY_RADIUS, store)) {
            Kit.buff(a, Kit.HASTE, BUFF_SEC, cb);
            Kit.buff(a, Kit.force(FORCE), BUFF_SEC, cb);
        }
        SpellFx.fx(FX_HORN, pos, 1.0f, store, cb);
        SpellFx.sound(SFX_HORN, pos, cb);
        return new Kit.Charge(pos, SpellFx.forward(caster, store), RANGE, SPEED, HIT_RADIUS, false) {
            @Override
            void onHit(Ref<EntityStore> c, Ref<EntityStore> e, Vector3d at, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
                Kit.hit(c, e, CAUSE, DAMAGE, new Vector3d(dir).mul(5).add(0, 7, 0), FX_HIT, SFX_HIT, s, b);
                Kit.stun(e, STUN_MS, s, b);
            }

            @Override String trailFx() { return FX_TRAIL; }
        }.launch(caster, store, cb);
    }
}
