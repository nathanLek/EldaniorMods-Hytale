package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.HashMap;
import java.util.Map;

/**
 * Rune de l'Echo de l'Eternite (Temps, Legendaire ; Voix de l'Eternel) : 20 s, une cloche sonne toutes les 4 s (cinq glas,
 * 20 blocs autour du lanceur). A chaque glas, chaque ennemi resubit 40 % des PV perdus depuis le glas precedent (100 a
 * 1 200, rien s'il n'a rien perdu) et chaque allie regagne 40 % des PV perdus dans le meme temps.
 * PV comptes en fraction x PV max (virtuels pour les monstres a niveau, comme Kit.maxHp). Le repere de chaque cible est
 * pose apres l'echo (PV - echo, PV + soin) : l'echo d'un glas n'est jamais rejoue au suivant.
 * Fiche de conception : scripts/runes/specs/Rune_EchoDeLEternite.json
 */
public final class EchoDeLEternite implements RuneSpell {

    private static final double RADIUS = 20;
    private static final long DURATION_MS = 20_000, EVERY_MS = 4_000;
    private static final float SHARE = 0.4f, MIN = 100f, MAX = 1_200f;
    private static final String CAUSE = "Elemental";
    private static final String FX_TOLL = "Chronos_Burst", FX_ECHO = "Chronos_Afterimage", FX_HEAL = "Apollo_Heal_Pulse", FX_RING = "Chronos_Gold";
    private static final String SFX_TOLL = "SFX_Divine_Respawn", SFX_ECHO = "SFX_Crystal_Break";

    @Override public String id() { return "EchoDeLEternite"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_TOLL, new Vector3d(pos).add(0, 4, 0), 1.6f, store, cb);
        SpellFx.sound(SFX_TOLL, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final Map<Ref<EntityStore>, Float> enemyHp = new HashMap<>(), allyFrac = new HashMap<>();
        boolean first = true;

        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            toll(caster, store, cb);
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) { toll(caster, store, cb); }

        private void toll(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            boolean echo = !first;
            first = false;
            if (echo) {
                SpellFx.fx(FX_TOLL, new Vector3d(pos).add(0, 4, 0), 2.0f, store, cb);
                Kit.ring(FX_RING, pos, RADIUS * 0.5, 12, 0.6f, store, cb);
                SpellFx.sound(SFX_TOLL, pos, cb);
            }
            Map<Ref<EntityStore>, Float> nextEnemy = new HashMap<>(), nextAlly = new HashMap<>();
            for (Ref<EntityStore> e : Kit.sphere(caster, pos, RADIUS, store)) {
                float hp = Kit.hpFrac(e, store) * Kit.maxHp(e, store);
                Float before = enemyHp.get(e);
                float dealt = 0f;
                if (echo && before != null && before - hp > 1f) {
                    dealt = Math.max(MIN, Math.min(MAX, (before - hp) * SHARE));
                    Vector3d c = Kit.chestOf(e, store);
                    if (c != null) SpellFx.fx(FX_ECHO, c, 1.0f, store, cb);
                    Kit.hit(caster, e, CAUSE, Degats.effet(dealt), null, null, SFX_ECHO, store, cb);
                }
                nextEnemy.put(e, Math.max(0f, hp - dealt));
            }
            for (Ref<EntityStore> al : SpellFx.alliesAround(caster, pos, RADIUS, store)) {
                float frac = Kit.hpFrac(al, store);
                Float before = allyFrac.get(al);
                float healed = 0f;
                if (echo && before != null && before - frac > 0.005f) {
                    healed = (before - frac) * SHARE;
                    Kit.healPct(al, healed, store);
                    Vector3d c = Kit.chestOf(al, store);
                    if (c != null) SpellFx.fx(FX_HEAL, c, 0.8f, store, cb);
                }
                nextAlly.put(al, Math.min(1f, frac + healed));
            }
            enemyHp.clear(); enemyHp.putAll(nextEnemy);
            allyFrac.clear(); allyFrac.putAll(nextAlly);
        }
    }
}
