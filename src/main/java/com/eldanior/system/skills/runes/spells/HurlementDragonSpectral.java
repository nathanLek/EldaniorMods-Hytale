package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Hurlement du Dragon Spectral (technique de Ki epique, niv. 260), refaite le 2026-12-20.
 *
 * Deroule (geste Rugissement : inspiration buste en arriere, puis buste projete en avant a 0,6 s, bras ecartes) :
 *  1. Inspiration (0 - 0,6 s) : le Ki bleu est aspire vers le lanceur (bouffees qui se rapprochent de lui).
 *  2. Hurlement (0,6 s) : un dragon de Ki spectral geant (3x) se dresse au-dessus et derriere le lanceur et rugit avec lui,
 *     la tete projetee en avant ; la camera tremble.
 *  3. L'onde part dans un cone de 10 blocs / 70 degres a 25 blocs/s : poussiere et herbe arrachees sur son front, et chaque
 *     ennemi est frappe quand le front l'atteint : 250 degats elementaires (l'armure physique ne compte pas), Peur 2 s ;
 *     un monstre non boss sous 12 % de ses PV meurt sur le coup.
 *  4. Le dragon se dissipe en fumee bleue (1,4 s apres son apparition).
 * Fiche : scripts/runes/specs/Rune_HurlementDragonSpectral.json
 */
public final class HurlementDragonSpectral implements RuneSpell {

    private static final double RANGE = 10, HALF_DEG = 35, WAVE_SPEED = 25;
    private static final float DAMAGE = 250f, FEAR_SEC = 2f, EXECUTE = 0.12f, SCALE = 3.0f;
    private static final long ROAR_AT = 600, DRAGON_MS = 1_400;
    private static final String FX_KI = "Arts_Ki_Bleu", FX_WAVE = "Block_Land_Hard_Dust", FX_TUFT = "Block_Break_Dust";

    @Override public String id() { return "HurlementDragonSpectral"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound("SFX_Ability_Charged_Shot_Charge", pos, cb);
        return new Active(SpellFx.forward(caster, store));
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Vector3d fwd;
        final Set<Ref<EntityStore>> struck = new HashSet<>();
        Vector3d origin;
        Figure dragon;
        List<Ref<EntityStore>> inCone;
        long lastFx;
        double front;

        Active(Vector3d fwd) { this.fwd = new Vector3d(fwd.x, 0, fwd.z).normalize(); }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            long t = now - startAt;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            if (t < ROAR_AT) {                                                    // le Ki est aspire vers le lanceur
                if (now - lastFx >= 120) {
                    lastFx = now;
                    double k = 1 - t / (double) ROAR_AT, a = (Math.random() - 0.5) * 2.4;
                    Vector3d dir = new Vector3d(fwd).rotateY(a);
                    SpellFx.fx(FX_KI, Kit.chest(pos).add(dir.mul(1.0 + 3.5 * k)).add(0, 0.6, 0), 0.6f, store, cb);
                }
                return false;
            }
            if (dragon == null) roar(caster, pos, store, cb);
            long since = t - ROAR_AT;
            if (dragon != null) {                                                 // tete projetee en avant pendant le cri
                // plane sur place derriere le lanceur, ailes ouvertes ; tout le corps tressaille au sommet du cri
                dragon.anim(since >= 150 && since < 700 ? Figure.A_SECOUSSE : Figure.A_SURPLACE, store);
                double lunge = Math.min(1, since / 350.0);
                Vector3d at = new Vector3d(pos).add(new Vector3d(fwd).mul(-2.2 + 1.6 * lunge)).add(0, 2.0, 0);
                dragon.place(at, new Vector3d(fwd).add(0, -0.25 * lunge, 0), 0.8, store);
                if (since >= DRAGON_MS) {
                    SpellFx.fx(FX_KI, new Vector3d(at).add(0, 1.5, 0), 1.6f, store, cb);
                    SpellFx.fx("Effect_Death_Void", new Vector3d(at).add(0, 1.5, 0), 1.2f, store, cb);
                    dragon.remove(cb);
                    dragon = null;
                }
            }
            double newFront = Math.min(RANGE, since / 1000.0 * WAVE_SPEED);
            if (newFront > front + 0.9 || (newFront >= RANGE && front < RANGE)) { waveFx(newFront, store, cb); front = newFront; }
            for (Ref<EntityStore> e : inCone) {
                if (struck.contains(e)) continue;
                Vector3d p = SpellFx.position(e, store);
                if (p == null || SpellFx.horizontalDistance(origin, p) > newFront) continue;
                struck.add(e);
                boolean execute = !Kit.isPlayer(e, store) && !Arts.isBoss(e, store) && Kit.hpFrac(e, store) < EXECUTE;
                Kit.hit(caster, e, "Elemental", (execute ? Degats.effet(Math.max(DAMAGE, Kit.maxHp(e, store))) : DAMAGE),
                        new Vector3d(p).sub(origin).normalize().mul(4).add(0, 2, 0), Arts.FX_VOID, null, store, cb);
                Arts.status(caster, e, StatutType.PEUR, FEAR_SEC, 1, null, store, cb);
                SpellFx.fx(FX_TUFT, p, 0.9f, store, cb);
            }
            return dragon == null && front >= RANGE;
        }

        void roar(Ref<EntityStore> caster, Vector3d pos, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            origin = new Vector3d(pos);
            Vector3d at = new Vector3d(pos).add(new Vector3d(fwd).mul(-2.2)).add(0, 2.0, 0);
            dragon = Figure.spawn(Figure.DRAGON_SPECTRAL, SCALE, at, fwd, store, cb);
            SpellFx.fx(FX_KI, new Vector3d(at).add(0, 1.5, 0), 1.6f, store, cb);
            SpellFx.sound(Arts.SFX_ROAR, pos, cb);
            SpellFx.sound("SFX_Eldanior_Ryu_Roar", at, cb);
            SpellFx.shake(pos, RANGE + 6, "Impact_Strong", store);
            inCone = Kit.cone(caster, pos, fwd, RANGE, HALF_DEG, store);
        }

        /** Front de l'onde : poussiere au sol sur un arc a la distance d (rien autour du lanceur). */
        void waveFx(double d, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            var world = SpellFx.world(store);
            int n = Math.max(3, (int) (d * 0.9));
            for (int i = 0; i < n; i++) {
                double a = Math.toRadians(-HALF_DEG + 2 * HALF_DEG * i / (n - 1.0));
                Vector3d p = new Vector3d(origin).add(new Vector3d(fwd).rotateY(a).mul(d)).add(0, 1.0, 0);
                Vector3d g = PhenixDevoreurCiel.groundBelow(world, p);
                if (g != null) SpellFx.fx(FX_WAVE, g, 0.8f, store, cb);
            }
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (dragon != null) dragon.remove(cb); }

        @Override public void abort() { if (dragon != null) dragon.abort(); }
    }
}
