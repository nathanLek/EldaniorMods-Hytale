package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.Set;

/**
 * Paume du Dragon Revenant (technique de Ki rare, niv. 180), refaite le 2026-12-20 : un dragon d'or sort des paumes.
 *
 * Deroule (geste PaumesDragon) :
 *  1. Charge (0 - 0,55 s) : posture du cavalier, paumes aux hanches ; le Ki d'or s'amasse dans les mains (lueur, grondement).
 *  2. Poussee (0,55 s) : double paume ; un dragon d'or (2,2x) jaillit des mains avec un rugissement et fonce droit devant
 *     (22 blocs/s, 11 blocs), gueule en avant. Chaque ennemi sur son passage : 200 degats, projete loin devant.
 *  3. Retour (au bout, ou contre un mur) : le dragon fait demi-tour dans un large virage et revient vers les paumes du
 *     lanceur ; les ennemis qu'il croise au retour sont happes et ramenes a 2 blocs du lanceur : 100 degats, Ralenti x2.
 *     Il rentre dans les mains dans un eclat d'or.
 * Se deroule entierement sans ennemi. Fiche : scripts/runes/specs/Rune_PaumeDragonRevenant.json
 */
public final class PaumeDragonRevenant implements RuneSpell {

    private static final double RANGE = 11, SPEED = 22, HIT_R = 1.8, KEEP = 2;
    private static final float SCALE = 2.2f, DAMAGE = 200f, BACK_DAMAGE = 100f, SLOW_SEC = 3f;
    private static final long PUSH_AT = 560, TURN_MS = 380, MAX_MS = 4_500;
    private static final String FX_GLOW = "Arts_Ki_Or", FX_BURST = "Chronos_Gold", FX_DUST = "Gaia_Dust_Burst",
            FX_HIT = "Impact_Critical", SFX_CHARGE = "SFX_Ability_Charged_Shot_Charge", SFX_ROAR = "SFX_Eldanior_Ryu_Roar",
            SFX_PUSH = "SFX_Golem_Earth_Slam_Impact", SFX_RETURN = "SFX_Ability_Wind_Strike_Slash";

    @Override public String id() { return "PaumeDragonRevenant"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound(SFX_CHARGE, pos, cb);
        return new Active(SpellFx.forward(caster, store));
    }

    private enum Phase { CHARGE, OUT, TURN, BACK }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Vector3d fwd;
        final Set<Ref<EntityStore>> hitOut = new HashSet<>(), hitBack = new HashSet<>();
        Phase phase = Phase.CHARGE;
        Figure dragon;
        double travelled;
        long phaseAt, lastFx;
        Vector3d turnFrom, turnSide;

        Active(Vector3d fwd) { this.fwd = new Vector3d(fwd.x, 0, fwd.z).normalize(); }

        Vector3d palms(Vector3d pos) { return new Vector3d(pos).add(new Vector3d(fwd).mul(1.0)).add(0, 1.1, 0); }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            long t = now - startAt;
            if (pos == null || t > MAX_MS) return true;
            var world = SpellFx.world(store);
            switch (phase) {
                case CHARGE -> {
                    if (now - lastFx >= 110) {                                     // Ki d'or aux deux hanches
                        lastFx = now;
                        Vector3d side = new Vector3d(-fwd.z, 0, fwd.x).mul(0.35);
                        SpellFx.fx(FX_GLOW, new Vector3d(pos).add(side).add(0, 0.9, 0), 0.35f, store, cb);
                        SpellFx.fx(FX_GLOW, new Vector3d(pos).sub(side).add(0, 0.9, 0), 0.35f, store, cb);
                    }
                    if (t < PUSH_AT) return false;
                    Vector3d at = palms(pos);
                    dragon = Figure.spawn(Figure.DRAGON_OR, SCALE, at, fwd, store, cb);
                    dragon.anim(Figure.A_PLANE, store);                            // jaillit des paumes, corps tendu
                    SpellFx.fx(FX_BURST, at, 1.0f, store, cb);
                    SpellFx.fx(FX_DUST, pos, 0.9f, store, cb);
                    SpellFx.sound(SFX_ROAR, at, cb);
                    SpellFx.sound(SFX_PUSH, pos, cb);
                    SpellFx.shake(pos, 10, "Impact_Light", store);
                    phase = Phase.OUT;
                    phaseAt = now;
                }
                case OUT -> {
                    double step = SPEED * 0.05;
                    if (now - phaseAt > 300) dragon.anim(Figure.A_VOL, store);   // puis ondule et bat des ailes
                    dragon.fly(step, 0.18, 2.0, now - phaseAt, store);
                    travelled += step;
                    trail(now, store, cb);
                    for (Ref<EntityStore> e : Kit.sphere(caster, dragon.pos, HIT_R, store)) {
                        if (!hitOut.add(e)) continue;
                        Vector3d p = SpellFx.position(e, store);
                        Kit.hit(caster, e, "Physical", DAMAGE, p != null ? new Vector3d(fwd).mul(11).add(0, 4.5, 0) : null, FX_HIT, Arts.SFX_HIT, store, cb);
                        if (p != null) SpellFx.fx(FX_DUST, p, 0.6f, store, cb);
                    }
                    if (travelled >= RANGE || Kit.solid(world, new Vector3d(dragon.pos).add(new Vector3d(fwd).mul(1.2)))) {
                        phase = Phase.TURN;
                        phaseAt = now;
                        turnFrom = new Vector3d(dragon.pos);
                        turnSide = new Vector3d(-fwd.z, 0, fwd.x);
                        dragon.anim(Figure.A_SURPLACE, store);                      // vire sur place, ailes ouvertes
                        SpellFx.sound(SFX_ROAR, dragon.pos, cb);
                    }
                }
                case TURN -> {                                                      // demi-cercle de 2,5 blocs, gueule vers le lanceur
                    double k = Math.min(1, (now - phaseAt) / (double) TURN_MS);
                    double a = Math.PI * k;
                    Vector3d c = new Vector3d(turnFrom).add(new Vector3d(turnSide).mul(2.5));
                    Vector3d at = new Vector3d(c).add(new Vector3d(turnSide).mul(-2.5 * Math.cos(a))).add(new Vector3d(fwd).mul(2.5 * Math.sin(a)))
                            .add(0, 0.8 * Math.sin(a), 0);
                    Vector3d look = new Vector3d(fwd).mul(Math.cos(a)).add(new Vector3d(turnSide).mul(Math.sin(a)));
                    dragon.place(at, look, 0.5, store);
                    trail(now, store, cb);
                    if (k >= 1) { phase = Phase.BACK; phaseAt = now; dragon.anim(Figure.A_PLANE, store); }   // pique vers le lanceur
                }
                case BACK -> {
                    Vector3d home = palms(pos);
                    dragon.steer(home, 0.35);
                    double step = SPEED * 0.05;
                    dragon.fly(step, 0.12, 2.0, now - phaseAt, store);
                    trail(now, store, cb);
                    for (Ref<EntityStore> e : Kit.sphere(caster, dragon.pos, HIT_R + 0.6, store)) {
                        if (!hitBack.add(e)) continue;
                        Vector3d p = SpellFx.position(e, store);
                        if (p == null) continue;
                        double d = SpellFx.horizontalDistance(pos, p);
                        SpellFx.fx(FX_DUST, p, 0.6f, store, cb);
                        Kit.hit(caster, e, "Physical", BACK_DAMAGE, d > KEEP + 0.5 ? Kit.away(p, pos, (d - KEEP) * 3.2, 3) : null, FX_HIT, null, store, cb);
                        Arts.status(caster, e, StatutType.RALENTI, SLOW_SEC, 2, null, store, cb);
                    }
                    if (dragon.pos.distance(home) <= 1.4) {                          // rentre dans les paumes
                        SpellFx.fx(FX_BURST, home, 1.1f, store, cb);
                        SpellFx.sound(SFX_RETURN, home, cb);
                        dragon.remove(cb);
                        return true;
                    }
                }
            }
            return false;
        }

        void trail(long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (now - lastFx < 90) return;
            lastFx = now;
            SpellFx.fx(FX_GLOW, dragon.pos, 0.8f, store, cb);
            Vector3d g = PhenixDevoreurCiel.groundBelow(SpellFx.world(store), dragon.pos);
            if (g != null && dragon.pos.y - g.y < 2.6) SpellFx.fx("Block_Land_Hard_Dust", g, 0.8f, store, cb);   // le souffle rase le sol
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (dragon != null) dragon.remove(cb); }

        @Override public void abort() { if (dragon != null) dragon.abort(); }
    }
}
