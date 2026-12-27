package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Rune de la Supercellule (Foudre, Legendaire ; Oracle Divin) : 20 s, un orage geant (nuage Taranis_Storm_Clouds_Low qui
 * grossit de l'echelle 10 a 18) suit le lanceur, rayon 18 : eclairs sur un ennemi au hasard, d'abord chaque seconde puis
 * jusqu'a toutes les 0,3 s, 90 et Taranis_Foudroye 0,5 s ; toutes les 5 s, decharge : 200 a tous les ennemis sous l'orage.
 * Differe du Nuage d'Orage (fixe, 10 s, cadence constante) : il suit, grossit, accelere et se decharge.
 * Fiche de conception : scripts/runes/specs/Rune_Supercellule.json
 */
public final class Supercellule implements RuneSpell {

    private static final long DURATION_MS = 20_000, FIRST_EVERY_MS = 1_000, LAST_EVERY_MS = 300, DISCHARGE_MS = 5_000, SCALE_EVERY_MS = 2_000, STUN_MS = 500;
    private static final double RADIUS = 18, HEIGHT = 14, CLOUD_HITBOX = 8;
    private static final float DAMAGE = 90f, DISCHARGE = 200f, SCALE_MIN = 10f, SCALE_MAX = 18f;
    private static final String CAUSE = "Lightning", STUN = "Taranis_Foudroye";
    private static final String CLOUD = "Projectile_Config_Taranis_Storm_Clouds_Low", CLOUD_MODEL = "Taranis_Storm_Clouds_Low";
    private static final String FX_BOLT = "Taranis_Bolt", FX_STRIKE = "Taranis_Electric_Burst", FX_FLASH = "Taranis_Sky_Flash", FX_ZONE = "Taranis_Zone";
    private static final String SFX_ZAP = "SFX_Emit_Goblin_Electric_Fence_Zap", SFX_DISCHARGE = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "Supercellule"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Ref<EntityStore> cloud = SpellFx.spawnModel(caster, CLOUD, new Vector3d(pos).add(0, HEIGHT, 0), new Vector3d(1, 0, 0), cb);
        SpellFx.notSaved(cloud, store, cb);
        SpellFx.fx(FX_FLASH, new Vector3d(pos).add(0, HEIGHT - 1, 0), 4f, store, cb);
        return new Storm(cloud);
    }

    private static final class Storm extends Kit.Timed {
        final Ref<EntityStore> cloud;
        long lastStrike, lastDischarge, lastScale = -SCALE_EVERY_MS, lastZone;

        Storm(Ref<EntityStore> cloud) { super(DURATION_MS, 0); this.cloud = cloud; lastStrike = startAt; lastDischarge = startAt; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            double t = Math.min(1.0, elapsed(now) / (double) DURATION_MS);
            if (cloud != null && cloud.isValid()) {
                if (now - startAt - lastScale >= SCALE_EVERY_MS) {
                    lastScale = now - startAt;
                    SpellFx.setModelScale(cloud, CLOUD_MODEL, (float) (SCALE_MIN + (SCALE_MAX - SCALE_MIN) * t), CLOUD_HITBOX, cb);
                }
                SpellFx.hold(cloud, new Vector3d(pos).add(0, HEIGHT, 0), null, store);
            }
            if (now - lastZone >= 250) { lastZone = now; SpellFx.fx(FX_ZONE, new Vector3d(pos).add(0, 0.1, 0), (float) (RADIUS / 3.0), store, cb); }
            long every = (long) (FIRST_EVERY_MS + (LAST_EVERY_MS - FIRST_EVERY_MS) * t);
            if (now - lastStrike >= every) { lastStrike = now; strike(caster, pos, store, cb); }
            if (now - lastDischarge >= DISCHARGE_MS) { lastDischarge = now; discharge(caster, pos, store, cb); }
            return false;
        }

        private void strike(Ref<EntityStore> caster, Vector3d pos, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            List<Ref<EntityStore>> under = Kit.sphere(caster, pos, RADIUS, store);
            if (under.isEmpty()) return;
            Ref<EntityStore> e = under.get(ThreadLocalRandom.current().nextInt(under.size()));
            Vector3d p = SpellFx.position(e, store);
            if (p == null) return;
            SpellFx.fx(FX_FLASH, new Vector3d(p.x, pos.y + HEIGHT - 1, p.z), 2.5f, store, cb);
            SpellFx.fx(FX_BOLT, p, 0.55f, store, cb);
            SpellFx.sound(SFX_ZAP, p, cb);
            Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_STRIKE, null, store, cb);
            if (Kit.alive(e, store)) SpellFx.stun(e, STUN, STUN_MS, store, cb);
        }

        private void discharge(Ref<EntityStore> caster, Vector3d pos, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx(FX_FLASH, new Vector3d(pos).add(0, HEIGHT - 1, 0), 6f, store, cb);
            SpellFx.sound(SFX_DISCHARGE, pos, cb);
            SpellFx.shake(pos, 25, "Impact_Strong", store);
            for (Ref<EntityStore> e : Kit.sphere(caster, pos, RADIUS, store)) {
                Vector3d p = SpellFx.position(e, store);
                if (p != null) SpellFx.fx(FX_BOLT, p, 0.55f, store, cb);
                Kit.hit(caster, e, CAUSE, DISCHARGE, null, FX_STRIKE, null, store, cb);
            }
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { SpellFx.remove(cloud, cb); }

        @Override public void abort() { RuneSpellRuntime.removeLater(cloud); }
    }
}
