package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Rune de la Peau d'Airain (Terre, Epic ; Colosse) : 10 s de -50 % de degats subis (effet) ; chaque coup recu d'un
 * ennemi a moins de 5 blocs lui renvoie 25 % du coup (montant avant la reduction de l'effet).
 * Fiche de conception : scripts/runes/specs/Rune_PeauDAirain.json
 */
public final class PeauDAirain implements RuneSpell {

    private static final long DURATION_MS = 10_000, EVERY_MS = 1_000;
    private static final int GUARD = 50;
    private static final double REFLECT_RANGE = 5;
    private static final float REFLECT = 0.25f;
    private static final String CAUSE = "Earth";

    private static final String FX_SKIN = "Block_Break_Dust", FX_REFLECT = "Gaia_Dust_Burst";
    private static final String SFX_SKIN = "SFX_Golem_Earth_Wake", SFX_REFLECT = "SFX_Golem_Earth_Swing_Impact";

    @Override public String id() { return "PeauDAirain"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.buff(caster, Kit.guard(GUARD), DURATION_MS / 1000f, cb);
        SpellFx.fx(FX_REFLECT, pos, 0.8f, store, cb);
        SpellFx.sound(SFX_SKIN, pos, cb);
        return new Active(caster, store);
    }

    private static final class Active extends Kit.Timed {
        record Reflect(Ref<EntityStore> attacker, float amount) {}
        final Ref<EntityStore> owner;
        final Store<EntityStore> store;
        final Queue<Reflect> queue = new ConcurrentLinkedQueue<>();

        Active(Ref<EntityStore> owner, Store<EntityStore> store) { super(DURATION_MS, EVERY_MS); this.owner = owner; this.store = store; }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            if (attacker == null || !attacker.isValid() || queue.size() > 16) return amount;
            Vector3d me = SpellFx.position(owner, store), them = SpellFx.position(attacker, store);
            if (me != null && them != null && me.distance(them) <= REFLECT_RANGE) queue.add(new Reflect(attacker, amount * REFLECT));
            return amount;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Reflect r = queue.poll(); r != null; r = queue.poll()) {
                if (!Kit.alive(r.attacker(), store) || !SpellFx.isEnemy(caster, r.attacker(), store)) continue;
                Kit.echo(caster, r.attacker(), CAUSE, r.amount(), cb);
                Vector3d c = Kit.chestOf(r.attacker(), store);
                if (c != null) { SpellFx.fx(FX_REFLECT, c, 0.5f, store, cb); SpellFx.sound(SFX_REFLECT, c, cb); }
            }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d c = Kit.chestOf(caster, store);
            if (c != null) SpellFx.fx(FX_SKIN, c, 0.7f, store, cb);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { Kit.unbuff(owner, Kit.guard(GUARD), cb); }
    }
}
