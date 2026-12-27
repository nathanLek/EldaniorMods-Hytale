package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Ecailles d'Or (technique de renforcement epique, niv. 300) : 8 s, bouclier de 25 % des PV max ; tant qu'il tient, les
 * degats de projectile (cause Projectile) sont annules sans l'entamer.
 * Mise en scene refaite le 2026-12-20 (geste Garde) : un petit dragon d'or (0,9x) jaillit du sol et monte en spirale autour
 * du lanceur (deux tours en 0,8 s) puis se defait en ecailles d'or sur sa peau (eclat d'or au torse). Chaque coup arrete
 * fait jaillir un eclat d'or et sonner le metal ; une fleche annulee ricoche en etincelles. Quand le bouclier cede, les
 * ecailles volent en eclats. Fiche : scripts/runes/specs/Rune_EcaillesDOr.json
 */
public final class EcaillesDOr implements RuneSpell {

    private static final float SHIELD = 0.25f, SCALE = 0.9f;
    private static final long DURATION_MS = 8_000, GLINT_MS = 1_500, COIL_MS = 800;

    @Override public String id() { return "EcaillesDOr"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx("Gaia_Dust_Burst", pos, 0.6f, store, cb);
        SpellFx.sound("SFX_Eldanior_Ryu_Roar", pos, cb);
        return new Active(Kit.maxHp(caster, store) * SHIELD);
    }

    private static final class Active extends Kit.Timed {
        volatile float pool;
        volatile boolean broke;
        volatile int blocked, deflected;
        boolean told, dressed;
        Figure dragon;
        long lastFx;

        Active(float pool) { super(DURATION_MS, GLINT_MS); this.pool = pool; }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            if (pool <= 0 || amount <= 0) return amount;
            if ("Projectile".equalsIgnoreCase(causeId)) { deflected++; return 0f; }
            float absorbed = Math.min(pool, amount);
            pool -= absorbed;
            blocked++;
            if (pool <= 0) broke = true;
            return amount - absorbed;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            long el = elapsed(now);
            if (!dressed) {                                                  // le dragon monte en spirale autour du lanceur
                double k = Math.min(1, el / (double) COIL_MS);
                double a = 4 * Math.PI * k, r = 1.3 - 0.4 * k;
                Vector3d at = new Vector3d(pos).add(Math.cos(a) * r, 0.1 + 2.0 * k, Math.sin(a) * r);
                Vector3d dir = new Vector3d(-Math.sin(a), 0.5, Math.cos(a));
                if (dragon == null) dragon = Figure.spawn(Figure.DRAGON_OR, SCALE, at, dir, store, cb);
                else dragon.place(at, dir, 0.6, store);
                if (now - lastFx >= 90) { lastFx = now; SpellFx.fx("Arts_Ki_Or", at, 0.4f, store, cb); }
                if (k >= 1) {                                                 // il se defait en ecailles sur la peau
                    dressed = true;
                    dragon.remove(cb);
                    dragon = null;
                    Vector3d c = Kit.chest(pos);
                    SpellFx.fx(Arts.FX_GOLD, c, 1.0f, store, cb);
                    SpellFx.fx("Gilgamesh_Sword_Burst", c, 0.4f, store, cb);
                    SpellFx.sound("SFX_Shield_T2_Impact", c, cb);
                }
            }
            Vector3d c = Kit.chest(pos);
            if (blocked > 0) { blocked = 0; SpellFx.fx("Gilgamesh_Sword_Burst", c, 0.35f, store, cb); SpellFx.sound("SFX_Shield_T2_Impact", c, cb); }
            if (deflected > 0) { deflected = 0; SpellFx.fx("Impact_Sword_Basic_New", c, 0.6f, store, cb); SpellFx.sound("SFX_Shield_T2_Impact", c, cb); }
            if (broke && !told) {
                told = true;
                SpellFx.fx("Gilgamesh_Sword_Burst", c, 0.8f, store, cb);
                SpellFx.fx(Arts.FX_GOLD, c, 0.8f, store, cb);
                SpellFx.sound("SFX_Crystal_Break", c, cb);
                return true;
            }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d c = Kit.chestOf(caster, store);
            if (c != null && dressed) SpellFx.fx(Arts.FX_GOLD, c, 0.4f, store, cb);
            return false;
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (dragon != null) dragon.remove(cb); }

        @Override public void abort() { if (dragon != null) dragon.abort(); }
    }
}
