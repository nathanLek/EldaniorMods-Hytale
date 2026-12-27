package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Main Fantome (technique de Ki rare, niv. 150), refaite le 2026-12-20 : on VOIT la main.
 *
 * Deroule (geste MainSaisie : bras tendu a 0,17 s, tire en arriere a 0,55 s) :
 *  1. Jet (des 0,1 s) : une main d'ombre geante (1,6x, doigts ouverts) jaillit de la paume et file a 34 blocs/s vers la
 *     cible visee (12 blocs), en laissant une brume violette.
 *  2. Prise : elle se plaque sur la cible (eclat d'ombre, cri) ; la cible est tenue jusqu'au geste de tirage.
 *  3. Tirage (0,55 s, ou des la prise si elle arrive plus tard) : la main revient vers le lanceur en trainant la cible ;
 *     la cible finit a 2 blocs devant lui : 120 degats, Desarmee 1 s. Joueurs et boss : saisis et frappes, pas trains.
 * Sans cible : la main file droit devant sur 12 blocs, se referme sur le vide et revient. Le premier ennemi qu'elle croise
 * en chemin est saisi. Fiche : scripts/runes/specs/Rune_MainFantome.json
 */
public final class MainFantome implements RuneSpell {

    private static final double RANGE = 12, KEEP = 2, SPEED = 34, BACK_SPEED = 26, GRAB_R = 1.4;
    private static final float DAMAGE = 120f, DISARM_SEC = 1f, SCALE = 1.6f;
    private static final long OUT_AT = 100, PULL_AT = 550, MAX_MS = 3_000;

    @Override public String id() { return "MainFantome"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound("SFX_Crawler_Void_Alerted", pos, cb);
        return new Active(Kit.target(caster, store, RANGE), SpellFx.lookDirection(caster, store));
    }

    private enum Phase { WAIT, OUT, HOLD, BACK }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Vector3d look;
        Ref<EntityStore> t, grabbed;
        Phase phase = Phase.WAIT;
        Figure hand;
        double travelled;
        long lastFx;
        boolean drag;

        Active(Ref<EntityStore> t, Vector3d look) { this.t = t; this.look = new Vector3d(look).normalize(); }

        static Vector3d palm(Vector3d pos, Vector3d fwd) { return new Vector3d(pos).add(0, 1.35, 0).add(new Vector3d(fwd.x, 0, fwd.z).normalize().mul(0.9)); }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            long el = now - startAt;
            if (pos == null || el > MAX_MS) return true;
            Vector3d fwd = SpellFx.forward(caster, store);
            switch (phase) {
                case WAIT -> {
                    if (el < OUT_AT) return false;
                    Vector3d from = palm(pos, fwd);
                    hand = Figure.spawn(Figure.MAIN_OMBRE, SCALE, from, look, store, cb);
                    SpellFx.fx(Arts.FX_VOID, from, 0.6f, store, cb);
                    phase = Phase.OUT;
                }
                case OUT -> {
                    Vector3d goal = Kit.alive(t, store) ? Kit.chestOf(t, store) : null;
                    double step = SPEED * 0.05;
                    if (goal != null) {
                        if (hand.glide(goal, step, 0.3, store)) grab(caster, t, store, cb);
                    } else {
                        hand.place(new Vector3d(hand.pos).add(new Vector3d(look).mul(step)), look, 0.3, store);
                        travelled += step;
                        Ref<EntityStore> e = Kit.nearest(caster, hand.pos, GRAB_R, null, store);   // saisit le premier croise
                        if (e != null) grab(caster, e, store, cb);
                        else if (travelled >= RANGE || Kit.solid(SpellFx.world(store), hand.pos)) {
                            SpellFx.fx(Arts.FX_VOID, hand.pos, 0.8f, store, cb);                   // se referme sur le vide
                            SpellFx.sound("SFX_Crystal_Break", hand.pos, cb);
                            phase = Phase.BACK;
                        }
                    }
                    mist(now, store, cb);
                }
                case HOLD -> {
                    Vector3d c = Kit.chestOf(grabbed, store);
                    if (c == null || !Kit.alive(grabbed, store)) { phase = Phase.BACK; return false; }
                    hand.place(new Vector3d(c).add(new Vector3d(pos).sub(c).normalize().mul(-0.5)), new Vector3d(c).sub(pos), 0.3, store);
                    if (el >= PULL_AT) { phase = Phase.BACK; SpellFx.unlock(grabbed); }   // le gel ne doit pas contrer le tirage
                }
                case BACK -> {
                    Vector3d home = palm(pos, fwd);
                    boolean holding = grabbed != null && drag && Kit.alive(grabbed, store);
                    Vector3d stop = holding ? new Vector3d(pos).add(new Vector3d(fwd.x, 0, fwd.z).normalize().mul(KEEP)).add(0, 1.0, 0) : home;
                    boolean in = hand.glide(stop, BACK_SPEED * 0.05, 0.3, store);
                    if (holding) {
                        Vector3d at = new Vector3d(hand.pos).add(0, -1.0, 0);
                        SpellFx.teleport(grabbed, at, SpellFx.facing(new Vector3d(pos).sub(at), false), store, cb);
                    }
                    mist(now, store, cb);
                    if (in) {
                        if (grabbed != null && Kit.alive(grabbed, store)) release(caster, store, cb);
                        SpellFx.fx(Arts.FX_VOID, hand.pos, 0.7f, store, cb);
                        hand.remove(cb);
                        return true;
                    }
                }
            }
            return false;
        }

        void grab(Ref<EntityStore> caster, Ref<EntityStore> e, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            grabbed = e;
            drag = !Kit.isPlayer(e, store) && !Arts.isBoss(e, store);
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) { SpellFx.fx(Arts.FX_DRAIN, c, 0.9f, store, cb); SpellFx.sound("SFX_Crawler_Void_Alerted", c, cb); }
            if (drag) SpellFx.lockInPlace(e, 900, store);
            phase = Phase.HOLD;
        }

        void release(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.unlock(grabbed);
            Kit.hit(caster, grabbed, "Elemental", DAMAGE, null, Arts.FX_DRAIN, "SFX_Golem_Earth_Slam_Impact", store, cb);
            Arts.status(caster, grabbed, StatutType.DESARME, DISARM_SEC, 1, null, store, cb);
        }

        void mist(long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (now - lastFx < 80) return;
            lastFx = now;
            SpellFx.fx(Arts.FX_MIST, hand.pos, 0.5f, store, cb);
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (hand != null) hand.remove(cb); if (grabbed != null) SpellFx.unlock(grabbed); }

        @Override public void abort() { if (hand != null) hand.abort(); if (grabbed != null) SpellFx.unlock(grabbed); }
    }
}
