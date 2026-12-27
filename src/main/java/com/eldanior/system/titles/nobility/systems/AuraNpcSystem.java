package com.eldanior.system.titles.nobility.systems;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Effects.EffectsManager;
import com.eldanior.system.config.Player.PlayerPositionTracker;
import com.eldanior.system.statuts.PoseModels;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import com.eldanior.system.util.Players;

/**
 * Aura de dignite sur les PNJ humains (2026-11-29, pour tester la soumission sans second joueur) : villageois, gardes,
 * aventuriers, criminels... tout PNJ au modele du joueur ("Player"). Un PNJ n'a pas de dignite : il est au palier -1, donc un
 * Chevalier lui impose 1 degre, un Roi 6, un Dragon 7 (moins au bord de l'aura, attenue si son niveau est plus haut).
 *
 * Les postures passent par les animations du modele (PoseModels.withSubmission, emplacement Status) : une emote ne s'applique
 * pas a un PNJ. Le PNJ se tourne vers le porteur et reste fige (SpellFx.lockInPlace) pendant le geste ou la posture tenue.
 * A partir du 4e degre il ne peut plus frapper le porteur. Le porteur gagne le bonus de domination (RuneAuraSystem).
 * Pas de malus de stats : les PNJ n'ont pas de stats Eldanior.
 */
public class AuraNpcSystem extends EntityTickingSystem<EntityStore> {

    private static final long PERIOD_MS = 500;
    private static final long GESTURE_LOCK_MS = 2_500;

    private static final class State {
        long last;
        int degree;
        UUID emitter;
        long nextAt;
        long holdUntil;
        boolean holding;
        long seen;
    }

    private static final Map<Ref<EntityStore>, State> STATES = new ConcurrentHashMap<>();
    private static volatile long lastPurge;

    /** PNJ a genoux (4e degre et plus) devant ce porteur : il ne peut pas le frapper. */
    static boolean cannotStrike(Ref<EntityStore> hitter, Ref<EntityStore> victim, Store<EntityStore> store) {
        if (STATES.isEmpty() || hitter == null) return false;
        State s = STATES.get(hitter);
        if (s == null || s.degree < 4 || System.currentTimeMillis() - s.seen > 1_500) return false;
        UUID v = Players.entityUuid(victim, store);
        return v != null && v.equals(s.emitter);
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> cb) {
        if (RuneAuraSystem.activeAura.isEmpty() && STATES.isEmpty()) return;
        long t0 = System.currentTimeMillis();
        if (t0 - lastPurge > 10_000) { lastPurge = t0; STATES.keySet().removeIf(r -> !r.isValid()); }   // PNJ disparus
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        if (ref == null || !ref.isValid()) return;
        long now = System.currentTimeMillis();
        State st = STATES.get(ref);
        if (st != null && now - st.last < PERIOD_MS) return;
        try {
            run(ref, st, now, store, cb);
        } catch (Exception e) {
            EldaniorLogger.error("[Aura] soumission d'un PNJ", e);
        }
    }

    private void run(Ref<EntityStore> ref, State st, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        NPCComponent npc = store.getComponent(ref, NPCComponent.getComponentType());
        ModelComponent mc = store.getComponent(ref, ModelComponent.getComponentType());
        Model model = mc != null ? mc.getModel() : null;
        boolean eligible = npc != null && model != null && ("Player".equals(model.getModelAssetId()) || "Eldanior_Humain".equals(model.getModelAssetId()))
                && !com.eldanior.system.skills.runes.spells.RuneSpellRuntime.isSummonRole(npc.getRoleName())
                && store.getComponent(ref, DeathComponent.getComponentType()) == null;
        int degree = 0;
        UUID emitter = null;
        Vector3d emitterPos = null;
        if (eligible && !RuneAuraSystem.activeAura.isEmpty()) {
            TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
            Vector3d pos = t != null ? t.getPosition() : null;
            var mob = store.getComponent(ref, EldaniorSystem.get().getMobLevelDataType());
            int npcLevel = mob != null ? mob.getLevel() : 1;
            for (UUID e : RuneAuraSystem.activeAura) {
                if (pos == null) break;
                Integer dig = PlayerPositionTracker.PLAYER_DIGNITY.get(e);
                Vector3d ep = PlayerPositionTracker.PLAYER_POSITIONS.get(e);
                if (dig == null || dig < 5 || ep == null) continue;
                int radius = RuneAuraSystem.getAuraRadius(dig);
                double dist = Math.sqrt(RuneAuraSystem.distanceSquared(pos, ep));
                if (radius <= 0 || dist > radius) continue;
                Integer lvl = PlayerPositionTracker.PLAYER_LEVELS.get(e);
                int d = RuneAuraSystem.submissionDegree(RuneAuraSystem.getTierIndex(dig), -1, dist / radius,
                        npcLevel - (lvl != null ? lvl : 1), 0);
                if (d > degree) { degree = d; emitter = e; emitterPos = ep; }
            }
        }

        if (degree <= 0) {
            if (st != null) release(ref, st, store);
            return;
        }
        if (st == null) { st = new State(); STATES.put(ref, st); }
        st.last = now;
        if (!PoseModels.hasSubmission(model)) {                                   // modele avec les postures (au prochain passage)
            Model withPoses = PoseModels.withSubmission(model);
            if (withPoses != null) cb.run(s -> { if (ref.isValid()) s.putComponent(ref, ModelComponent.getComponentType(), new ModelComponent(withPoses)); });
            return;
        }
        if (degree > st.degree || !emitter.equals(st.emitter)) st.nextAt = 0;     // degre plus fort : il plie tout de suite
        st.degree = degree;
        st.emitter = emitter;
        st.seen = now;
        RuneAuraSystem.noteNpcDomination(emitter, degree);

        if (degree < 4) {                                                        // geste : tete baissee, inclinaisons
            if (now >= st.nextAt) {
                face(ref, emitterPos, store);
                play(ref, degree, store);
                com.eldanior.system.skills.runes.spells.SpellFx.lockInPlace(ref, GESTURE_LOCK_MS, store);
                st.nextAt = now + RuneAuraSystem.GESTURE_EVERY_MS;
            }
            return;
        }
        if (st.holding && now >= st.holdUntil) {                                 // fin de la posture : repit
            st.holding = false;
            AnimationUtils.stopAnimation(ref, AnimationSlot.Status, store);
            st.nextAt = now + RuneAuraSystem.FREE_MS;
        }
        if (!st.holding && now >= st.nextAt) {                                   // posture tenue
            st.holding = true;
            st.holdUntil = now + RuneAuraSystem.HOLD_MS[degree];
            face(ref, emitterPos, store);
            play(ref, degree, store);
            com.eldanior.system.skills.runes.spells.SpellFx.lockInPlace(ref, RuneAuraSystem.HOLD_MS[degree], store);
        }
        if (st.holding && degree >= 6)
            EffectsManager.applyCustomEffect(ref, "Eld_Soumission_Soumis", 1.2f, OverlapBehavior.OVERWRITE, store);
    }

    private static void release(Ref<EntityStore> ref, State st, Store<EntityStore> store) {
        STATES.remove(ref);
        if (!ref.isValid()) return;
        AnimationUtils.stopAnimation(ref, AnimationSlot.Status, store);
        com.eldanior.system.skills.runes.spells.SpellFx.unlock(ref);
    }

    private static void face(Ref<EntityStore> ref, Vector3d emitterPos, Store<EntityStore> store) {
        if (emitterPos != null) com.eldanior.system.skills.runes.spells.CloneFx.faceTowards(ref, new Vector3d(emitterPos).add(0, 1.6, 0), store);
    }

    private static void play(Ref<EntityStore> ref, int degree, Store<EntityStore> store) {
        AnimationUtils.playAnimation(ref, AnimationSlot.Status, "Soumission_" + degree, true, store);
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return NPCComponent.getComponentType();
    }
}
