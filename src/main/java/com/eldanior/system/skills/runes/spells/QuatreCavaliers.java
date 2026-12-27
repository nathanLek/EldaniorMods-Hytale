package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune des Quatre Cavaliers (Tenebres, Legendaire ; Apocalypse) : 16 s, quatre phases de 4 s sur les ennemis a 15 blocs :
 * Guerre (deux lames a 0 et 2 s, 250 chacune), Famine (chaque seconde 3 % des PV max, 60 au plus, qui soignent le
 * lanceur), Peste (40 toutes les 0,5 s), Mort (au debut : sous 15 % de PV executes, sinon 400).
 * Fiche de conception : scripts/runes/specs/Rune_QuatreCavaliers.json
 */
public final class QuatreCavaliers implements RuneSpell {

    private static final long DURATION_MS = 16_000, EVERY_MS = 500;
    private static final int PULSES_PER_PHASE = 8;
    private static final double RADIUS = 15;
    private static final float WAR = 250f, FAMINE_PCT = 0.03f, FAMINE_MAX = 60f, PLAGUE = 40f, DEATH = 400f, EXECUTE_HP = 0.15f;
    private static final String CAUSE = "Elemental";

    private static final String FX_WAR = "Gilgamesh_Sword_Burst", FX_FAMINE = "Nyx_Drain_Burst", FX_PLAGUE = "Nyx_Mist", FX_DEATH = "Nyx_Void";
    private static final String FX_HERALD = "Chaos_Shockwave";
    private static final String SFX_WAR = "SFX_Sword_T2_Impact", SFX_FAMINE = "SFX_Portal_Void", SFX_PLAGUE = "SFX_Bear_Voidtaken_Tentacle",
            SFX_DEATH = "SFX_Dragon_Void_Finale_Roar";

    @Override public String id() { return "QuatreCavaliers"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        return SpellFx.position(caster, store) == null ? null : new Active();
    }

    private static final class Active extends Kit.Timed {
        int k;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            int phase = k / PULSES_PER_PHASE, sub = k % PULSES_PER_PHASE;
            k++;
            Vector3d pos = SpellFx.position(caster, store);
            if (sub == 0) {
                SpellFx.fx(FX_HERALD, pos, 1.2f, store, cb);
                String sfx = phase == 0 ? SFX_WAR : phase == 1 ? SFX_FAMINE : phase == 2 ? SFX_PLAGUE : SFX_DEATH;
                if (phase == 3) SpellFx.sound2dNear(sfx, pos, 30, store); else SpellFx.sound(sfx, pos, cb);
            }
            float healed = 0;
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RADIUS, store)) {
                switch (phase) {
                    case 0 -> { if (sub == 0 || sub == 4) Kit.hit(caster, e, CAUSE, WAR, null, FX_WAR, SFX_WAR, store, cb); }
                    case 1 -> {
                        if (sub % 2 != 0) break;
                        float d = Math.min(FAMINE_MAX, Kit.maxHp(e, store) * FAMINE_PCT);
                        Kit.hit(caster, e, CAUSE, Degats.effet(d), null, FX_FAMINE, null, store, cb);
                        healed += d;
                    }
                    case 2 -> Kit.hit(caster, e, CAUSE, PLAGUE, null, sub % 2 == 0 ? FX_PLAGUE : null, null, store, cb);
                    default -> {
                        if (sub != 0) break;
                        float d = Kit.hpFrac(e, store) < EXECUTE_HP ? Kit.maxHp(e, store) : DEATH;
                        Kit.hit(caster, e, CAUSE, d > DEATH ? Degats.effet(d) : d, null, FX_DEATH, null, store, cb);
                    }
                }
            }
            if (healed > 0) SpellFx.heal(caster, healed, store);
            return false;
        }
    }
}
