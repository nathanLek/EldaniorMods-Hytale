package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Envol du Dragon Demoniaque (technique de deplacement rare, niv. 120), refaite le 2026-12-20.
 *
 * Deroule (geste : bond des dagues) :
 *  1. Appel (0 s) : un dragon de Ki spectral (1,8x) surgit sous les pieds du lanceur dans une bouffee de Ki et l'emporte :
 *     bond en arc vers le point vise (12 blocs au plus), le lanceur debout sur son dos ; intouchable les 0,6 premieres
 *     secondes, sans degats de chute. Le dragon suit la trajectoire, tete dans le sens du vol, ailes battantes.
 *  2. Atterrissage : le dragon s'ecrase devant le lanceur et se dissipe ; le sol se fend sur 2 blocs (restaure), souffle de
 *     poussiere : 80 degats a 3 blocs et Ralenti 3 s.
 * Fiche : scripts/runes/specs/Rune_EnvolDragonDemoniaque.json
 */
public final class EnvolDragonDemoniaque implements RuneSpell {

    private static final double RANGE = 12, LAND_R = 3, FLIGHT_S = 0.9, LIFT = 9;
    private static final float DAMAGE = 80f, SLOW_SEC = 3f, SCALE = 1.8f;
    private static final long SAFE_MS = 600, MIN_AIR_MS = 350, MAX_MS = 2_500;
    private static final String FX_KI = "Arts_Ki_Bleu";

    @Override public String id() { return "EnvolDragonDemoniaque"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d to = Kit.aim(caster, store, RANGE);
        Vector3d dir = to != null ? new Vector3d(to).sub(pos) : SpellFx.forward(caster, store);
        double dist = to != null ? Math.min(RANGE, SpellFx.horizontalDistance(pos, to)) : RANGE;
        if (dist < 1) { dir = SpellFx.forward(caster, store); dist = 4; }
        Kit.dash(caster, dir, dist / FLIGHT_S, LIFT, store, cb);
        SpellFx.protectFromFall(caster, MAX_MS + 1_000, store);
        Vector3d flat = new Vector3d(dir.x, 0, dir.z).normalize();
        Figure dragon = Figure.spawn(Figure.DRAGON_SPECTRAL, SCALE, new Vector3d(pos).add(0, -0.9, 0), flat, store, cb);
        SpellFx.fx(FX_KI, new Vector3d(pos).add(0, 0.5, 0), 1.3f, store, cb);
        SpellFx.fx("Block_Land_Hard_Dust", pos, 1.0f, store, cb);
        SpellFx.sound("SFX_Eldanior_Ryu_Roar", pos, cb);
        SpellFx.sound("SFX_Daggers_T1_Pounce", pos, cb);
        return new Active(dragon, flat, pos);
    }

    private static final class Active extends Kit.Timed {
        final Figure dragon;
        final Vector3d flat, last;
        long lastFx;
        boolean landed;

        Active(Figure dragon, Vector3d flat, Vector3d from) { super(MAX_MS, 0); this.dragon = dragon; this.flat = flat; this.last = new Vector3d(from); }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            return System.currentTimeMillis() - startAt < SAFE_MS ? 0f : amount;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            Vector3d vel = new Vector3d(pos).sub(last);                                 // le dragon suit le vol du lanceur
            last.set(pos);
            Vector3d look = vel.lengthSquared() > 1e-4 ? new Vector3d(flat).add(0, vel.y / Math.max(0.05, Math.hypot(vel.x, vel.z)), 0) : flat;
            dragon.anim(vel.y < -0.02 ? Figure.A_PLANE : Figure.A_VOL, store);           // bat des ailes en montant, plane en descente
            dragon.place(new Vector3d(pos).add(0, -1.0, 0), look, 0.6, store);
            if (now - lastFx >= 80) { lastFx = now; SpellFx.fx(FX_KI, new Vector3d(pos).add(0, -0.6, 0), 0.5f, store, cb); }
            if (elapsed(now) < MIN_AIR_MS || !Kit.onGround(caster, store)) return false;
            land(caster, store, cb);
            return true;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) { land(caster, store, cb); }

        void land(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (landed) return;
            landed = true;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            Vector3d crash = new Vector3d(pos).add(new Vector3d(flat).mul(1.5));
            dragon.remove(cb);
            SpellFx.fx(FX_KI, new Vector3d(crash).add(0, 0.8, 0), 1.6f, store, cb);
            SpellFx.fx("Block_Land_Hard_Dust", crash, 1.4f, store, cb);
            SpellFx.fx(Arts.FX_DUST, pos, 1.1f, store, cb);
            SpellFx.sound("SFX_Golem_Earth_Slam_Impact", pos, cb);
            SpellFx.shake(pos, 10, "Impact_Light", store);
            MartialTerrain.fissure(SpellFx.world(store), pos, flat, 2.0, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), LAND_R, store)) {
                Vector3d p = SpellFx.position(e, store);
                Kit.hit(caster, e, "Physical", DAMAGE, p != null ? Kit.away(pos, p, 5, 3) : null, Arts.FX_HIT, null, store, cb);
                Arts.status(caster, e, StatutType.RALENTI, SLOW_SEC, 1, null, store, cb);
            }
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { dragon.remove(cb); }

        @Override public void abort() { dragon.abort(); }
    }
}
