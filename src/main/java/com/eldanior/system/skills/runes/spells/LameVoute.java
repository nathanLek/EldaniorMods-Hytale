package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.HashSet;
import java.util.Set;

/**
 * Lame de la Voute (technique d'epee unique, niv. 450 ; epee requise), refaite le 2026-12-20 : on VOIT la force accumulee.
 *
 * Deroule :
 *  1. Garde haute (0 - 2 s) : les degats recus sont annules et mis en reserve (800 au plus ; au-dela ils passent). Chaque coup
 *     encaisse fait jaillir une gerbe d'etincelles de la lame, et la force retenue prend forme devant elle : un croissant de
 *     Ki pourpre qui grandit avec la reserve (0,8x, puis 1,3x et 1,9x aux tiers de la reserve).
 *  2. Riposte (2 s) : coupe horizontale (SwingLeftCharged) : le croissant part en ligne droite a 30 blocs/s sur 12 blocs ;
 *     chaque ennemi qu'il traverse subit la reserve x 1,5 (150 au moins). Il se brise au bout ou contre un mur.
 * Fiche : scripts/runes/specs/Rune_LameVoute.json
 */
public final class LameVoute implements RuneSpell {

    private static final double LENGTH = 12, SPEED = 30, HIT_W = 1.6;
    private static final float CAP = 800f, MULT = 1.5f, MIN = 150f, MANA = 600f;
    private static final float[] SIZES = {0.8f, 1.3f, 1.9f};
    // garde tenue 2 s par l'incantation (3e vague, 2026-12-20), puis la coupe : la lame de Ki part quand la lame passe devant
    private static final long GUARD_MS = 2_000, RELEASE_MS = 2_080, MAX_MS = 3_600;

    @Override public String id() { return "LameVoute"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        if (!Arts.hasBlade(caster, store)) { Arts.noBlade(caster, MANA, store); return null; }
        SpellFx.sound("SFX_Shield_T2_Impact", pos, cb);
        return new Active();
    }

    private static final class Active implements RuneSpell.Instance {
        final long startAt = System.currentTimeMillis();
        final Set<Ref<EntityStore>> hit = new HashSet<>();
        volatile float reserve;
        volatile int absorbed;
        Figure blade;
        int size = -1;
        Vector3d dir;
        float dmg;
        double ran;

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            if (System.currentTimeMillis() - startAt >= GUARD_MS || amount <= 0) return amount;
            float take = Math.min(amount, CAP - reserve);
            if (take <= 0) return amount;
            reserve += take;
            absorbed++;
            return amount - take;
        }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null || now - startAt > MAX_MS) return true;
            Vector3d fwd = SpellFx.forward(caster, store);
            Vector3d flat = new Vector3d(fwd.x, 0, fwd.z).normalize();
            if (dir == null) {
                Vector3d front = new Vector3d(pos).add(0, 1.1, 0).add(new Vector3d(flat).mul(1.3));
                if (absorbed > 0) { absorbed = 0; SpellFx.fx("Impact_Sword_Charged", front, 0.6f, store, cb); SpellFx.sound("SFX_Shield_T2_Impact", pos, cb); }
                int want = reserve >= CAP * 2 / 3 ? 2 : reserve >= CAP / 3 ? 1 : 0;
                if (want != size) {                                              // la force retenue grandit devant la lame
                    if (blade != null) blade.remove(cb);
                    blade = Figure.spawn(Figure.CROISSANT_POURPRE, SIZES[want], front, flat, store, cb);
                    if (size >= 0) SpellFx.fx("Arts_Ki_Bleu", front, 0.6f, store, cb);
                    size = want;
                }
                blade.place(new Vector3d(front).add(0, 0.05 * Math.sin((now - startAt) / 80.0), 0), flat, 0, store);
                if (now - startAt < RELEASE_MS) return false;
                dir = flat;
                dmg = Math.max(MIN, reserve * MULT);
                SpellFx.sound("SFX_Longsword_Special_Swing", pos, cb);
                return false;
            }
            double step = SPEED * 0.05;
            blade.place(new Vector3d(blade.pos).add(new Vector3d(dir).mul(step)), dir, 0, store);
            ran += step;
            SpellFx.fx("Impact_Dagger_Slash", blade.pos, 0.5f, store, cb);
            for (Ref<EntityStore> e : Kit.sphere(caster, blade.pos, HIT_W, store)) {
                if (hit.add(e)) Kit.hit(caster, e, "Physical", Degats.effet(dmg), null, "Impact_Sword_Charged", "SFX_Sword_T2_Impact", store, cb);
            }
            if (ran >= LENGTH || Kit.solid(SpellFx.world(store), blade.pos)) {
                SpellFx.fx("Impact_Sword_Charged", blade.pos, 1.0f, store, cb);
                blade.remove(cb);
                return true;
            }
            return false;
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (blade != null) blade.remove(cb); }

        @Override public void abort() { if (blade != null) blade.abort(); }
    }
}
