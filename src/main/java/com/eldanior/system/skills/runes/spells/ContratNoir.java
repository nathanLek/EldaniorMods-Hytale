package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Contrat Noir (Tenebres, Epique ; Prince du Marche Noir) : contrat sur l'ennemi vise (30 blocs), 10 s : +30 % de
 * degats subis ; s'il meurt avant la fin, vous regagnez 30 % de PV et de mana.
 * Fiche de conception : scripts/runes/specs/Rune_ContratNoir.json
 */
public final class ContratNoir implements RuneSpell {

    private static final double RANGE = 30;
    private static final long DURATION_MS = 10_000, CHECK_MS = 250, MARK_EVERY_MS = 1_000;
    private static final float EXPOSE = 1.30f, REWARD = 0.30f;

    private static final String FX_SIGN = "Nyx_Chain_Burst", FX_MARK = "Nyx_Chain_Anchor", FX_PAID = "Nyx_Drain_Burst";
    private static final String SFX_SIGN = "SFX_Crawler_Void_Alerted", SFX_PAID = "SFX_Coins_Hit";

    @Override public String id() { return "ContratNoir"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> t = Kit.target(caster, store, RANGE);
        Vector3d c = Kit.chestOf(t, store);
        if (c == null) return null;
        SpellFx.fx(FX_SIGN, c, 0.9f, store, cb);
        SpellFx.sound(SFX_SIGN, c, cb);
        RuneSpellRuntime.expose(t, EXPOSE, System.currentTimeMillis() + DURATION_MS);
        return new Active(t);
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> mark;
        long lastMark;
        Active(Ref<EntityStore> mark) { super(DURATION_MS, CHECK_MS); this.mark = mark; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (Kit.alive(mark, store)) {
                if (now - lastMark >= MARK_EVERY_MS) {
                    lastMark = now;
                    Vector3d c = Kit.chestOf(mark, store);
                    if (c != null) SpellFx.fx(FX_MARK, new Vector3d(c).add(0, 1.2, 0), 0.6f, store, cb);
                }
                return false;
            }
            Vector3d me = SpellFx.position(caster, store);
            if (me != null) {
                SpellFx.fx(FX_PAID, Kit.chest(me), 1.0f, store, cb);
                SpellFx.sound(SFX_PAID, me, cb);
            }
            Kit.healPct(caster, REWARD, store);
            Kit.manaPct(caster, REWARD, store);
            return true;
        }
    }
}
