package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.HashSet;
import java.util.Set;

/**
 * Rune du Murmure (Tenebres, Epic ; Voix de l'Eternel) : murmure a l'ennemi vise (20 blocs) : 120 et peur 2 s, puis le
 * murmure passe a l'ennemi le plus proche (6 blocs) toutes les 1,5 s, six victimes au plus, jamais deux fois la meme.
 * Fiche de conception : scripts/runes/specs/Rune_Murmure.json
 */
public final class Murmure implements RuneSpell {

    private static final double RANGE = 20, JUMP = 6;
    private static final int MAX = 6;
    private static final long EVERY_MS = 1_500, MAX_MS = EVERY_MS * MAX + 500;
    private static final float DAMAGE = 120f, FEAR_SEC = 2f;
    private static final String CAUSE = "Elemental";
    private static final String FX_TRAIL = "Nyx_Mist", FX_HIT = "Nyx_Void";
    private static final String SFX_WHISPER = "SFX_Void_Encroaching_Whispers";

    @Override public String id() { return "Murmure"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> first = Kit.target(caster, store, RANGE);
        Vector3d from = Kit.chestOf(caster, store);
        Vector3d to = first == null ? null : Kit.chestOf(first, store);
        if (from == null || to == null) return null;
        Kit.trail(FX_TRAIL, from, to, 1.0, 0.5f, store, cb);
        Active a = new Active();
        a.whisper(caster, first, store, cb);
        return a;
    }

    private static final class Active extends Kit.Timed {
        final Set<Ref<EntityStore>> heard = new HashSet<>();
        Ref<EntityStore> current;
        Active() { super(MAX_MS, EVERY_MS); lastPulse = startAt; }

        void whisper(Ref<EntityStore> caster, Ref<EntityStore> e, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            heard.add(e);
            current = e;
            Vector3d c = Kit.chestOf(e, store);
            if (c != null) SpellFx.sound2dNear(SFX_WHISPER, c, 8, store);
            Kit.hit(caster, e, CAUSE, DAMAGE, null, FX_HIT, null, store, cb);
            Statuts.apply(e, store, StatutType.PEUR, FEAR_SEC, 1, caster);
        }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (heard.size() >= MAX || current == null) return true;
            Vector3d from = SpellFx.position(current, store);
            if (from == null) return true;
            Ref<EntityStore> next = Kit.nearest(caster, Kit.chest(from), JUMP, heard, store);
            Vector3d to = next == null ? null : Kit.chestOf(next, store);
            if (to == null) return true;
            Kit.trail(FX_TRAIL, Kit.chest(from), to, 0.8, 0.45f, store, cb);
            whisper(caster, next, store, cb);
            return false;
        }
    }
}
