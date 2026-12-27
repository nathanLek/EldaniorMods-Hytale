package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Rune de la Garde Parfaite (Combat, Legendaire ; Paragone) : 15 s ; +30 % de degats (effet) ; un coup recu sur trois
 * (d'un attaquant) est pare (annule) puis riposte : 400 a l'attaquant, etourdi 1 s.
 * Fiche de conception : scripts/runes/specs/Rune_GardeParfaite.json
 */
public final class GardeParfaite implements RuneSpell {

    private static final long DURATION_MS = 15_000, EVERY_MS = 1_000, STUN_MS = 1_000;
    private static final int FORCE = 30, EVERY_NTH = 3;
    private static final float RIPOSTE = 400f;
    private static final String CAUSE = "Physical";

    private static final String FX_GUARD = "Gilgamesh_Sword_Burst", FX_PARRY = "Impact_Critical", FX_RIPOSTE = "Impact_Sword_Charged";
    private static final String SFX_PARRY = "SFX_Shield_T2_Impact", SFX_RIPOSTE = "SFX_Sword_T2_Impact";

    @Override public String id() { return "GardeParfaite"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.buff(caster, Kit.force(FORCE), DURATION_MS / 1000f, cb);
        SpellFx.fx(FX_GUARD, Kit.chest(pos), 1.0f, store, cb);
        SpellFx.sound(SFX_PARRY, pos, cb);
        return new Active(caster);
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> owner;
        final AtomicInteger count = new AtomicInteger();
        final Queue<Ref<EntityStore>> ripostes = new ConcurrentLinkedQueue<>();

        Active(Ref<EntityStore> owner) { super(DURATION_MS, EVERY_MS); this.owner = owner; }

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            if (attacker == null || amount <= 0 || count.incrementAndGet() % EVERY_NTH != 0) return amount;
            if (ripostes.size() < 8) ripostes.add(attacker);
            return 0f;
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Ref<EntityStore> a = ripostes.poll(); a != null; a = ripostes.poll()) {
                Vector3d me = Kit.chestOf(caster, store);
                if (me != null) { SpellFx.fx(FX_PARRY, me.add(SpellFx.forward(caster, store)), 0.9f, store, cb); SpellFx.sound(SFX_PARRY, me, cb); }
                if (!Kit.alive(a, store) || !SpellFx.isEnemy(caster, a, store)) continue;
                Kit.echo(caster, a, CAUSE, RIPOSTE, cb);
                Kit.stun(a, STUN_MS, store, cb);
                Vector3d c = Kit.chestOf(a, store);
                if (c != null) { SpellFx.fx(FX_RIPOSTE, c, 1.0f, store, cb); SpellFx.sound(SFX_RIPOSTE, c, cb); }
            }
            return false;
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d c = Kit.chestOf(caster, store);
            if (c != null) SpellFx.fx(FX_GUARD, c, 0.35f, store, cb);
            return false;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { Kit.unbuff(owner, Kit.force(FORCE), cb); }
    }
}
