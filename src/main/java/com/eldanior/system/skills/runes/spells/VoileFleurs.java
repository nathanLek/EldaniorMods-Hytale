package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Voile des Fleurs Flottantes (technique de deplacement epique, niv. 220), mise en scene refaite le 2026-12-20.
 *
 * Deroule (geste MainsCiel : bras leves vers le ciel 0,3 - 1 s, rabattus a 1,1 s) :
 *  1. Appel (0 - 1,1 s) : des fleurs eclosent autour du lanceur, des petales commencent a s'envoler.
 *  2. Le voile (1,1 s, 8 s) : en rabattant les bras, le lanceur fait tomber une pluie de petales roses qui tournoient sur
 *     toute la zone (8 blocs autour du point de lancement), renouvelee sans cesse.
 *     Chaque seconde, le lanceur et ses allies dedans recuperent 2 % de leurs PV max (eclat de pollen sur eux) et perdent le
 *     Saignement. Un ennemi qui entre dans la zone est pris dans un tourbillon de petales : Aveugle 2 s (une fois).
 * Limite : les poisons du jeu ne sont pas retires (pas de statut de poison dans le mod).
 * Fiche : scripts/runes/specs/Rune_VoileFleurs.json
 */
public final class VoileFleurs implements RuneSpell {

    private static final double RADIUS = 8;
    private static final float HEAL = 0.02f, BLIND_SEC = 2f;
    private static final long FALL_AT = 1_100, DURATION_MS = 8_000, PULSE_MS = 1_000, PETALS_MS = 2_200;
    private static final String FX_PETALS = "Arts_Petales", FX_BLOOM = "Block_Break_Soft_Flower", FX_POLLEN = "Jungle_Flower_Sparks";

    @Override public String id() { return "VoileFleurs"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.ring(FX_BLOOM, pos, 1.4, 8, 1.0f, store, cb);
        return new Active(pos);
    }

    private static final class Active extends Kit.Timed {
        final Vector3d center;
        final java.util.Set<Ref<EntityStore>> blinded = new java.util.HashSet<>();
        boolean fallen;
        long lastPetals, lastBloom;

        Active(Vector3d center) { super(FALL_AT + DURATION_MS, PULSE_MS); this.center = new Vector3d(center); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            long el = elapsed(now);
            if (el < FALL_AT) {                                              // les fleurs eclosent, les petales s'envolent
                if (now - lastBloom >= 250) {
                    lastBloom = now;
                    Kit.scatter(FX_BLOOM, center, 2.5 + el / 400.0, 4, 1.0f, store, cb);
                }
                return false;
            }
            if (!fallen) {
                fallen = true;
                SpellFx.sound("SFX_Deployable_Totem_Heal_Spawn", center, cb);
                Kit.ring(FX_BLOOM, center, RADIUS * 0.6, 12, 1.2f, store, cb);
            }
            if (now - lastPetals >= PETALS_MS) {                             // pluie de petales renouvelee sur toute la zone
                lastPetals = now;
                SpellFx.fx(FX_PETALS, center, 1.0f, store, cb);
                for (int i = 0; i < 4; i++) {
                    double a = i * Math.PI / 2 + el / 1000.0;
                    SpellFx.fx(FX_PETALS, new Vector3d(center).add(Math.cos(a) * RADIUS * 0.55, 0, Math.sin(a) * RADIUS * 0.55), 0.8f, store, cb);
                }
            }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!fallen) return false;
            for (Ref<EntityStore> a : SpellFx.alliesAround(caster, Kit.chest(center), RADIUS, store)) {
                Kit.healPct(a, HEAL, store);
                if (Arts.bleedStacks(a, store) > 0) Arts.clearBleed(a, store);
                Vector3d c = Kit.chestOf(a, store);
                if (c != null) SpellFx.fx(FX_POLLEN, c, 0.6f, store, cb);
            }
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(center), RADIUS, store)) {
                if (!blinded.add(e)) continue;
                Vector3d c = Kit.chestOf(e, store);
                if (c != null) { SpellFx.fx(FX_BLOOM, new Vector3d(c).add(0, 0.6, 0), 1.4f, store, cb); SpellFx.fx(FX_PETALS, c, 0.4f, store, cb); }
                Arts.status(caster, e, StatutType.AVEUGLE, BLIND_SEC, 1, null, store, cb);
            }
            return false;
        }
    }
}
