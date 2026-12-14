package com.eldanior.system.skills.system;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.skills.skillsInteraction.PassiveHooks;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Passifs suivis a chaque tick (2026-11-29) :
 *  - Pas Leger : en courant (sprint), rend une part de l'endurance que la course vient d'user ;
 *  - Esprit Calme : progression de la maitrise (1 point toutes les 2 s passees hors combat, blesse ou sans tout son mana).
 * Les donnees du joueur ne sont modifiees qu'en place (points de maitrise) ; l'endurance par la table des stats.
 */
public class PassiveTickSystem extends EntityTickingSystem<EntityStore> {

    /** Endurance au tick precedent (Pas Leger). */
    private static final Map<Ref<EntityStore>, Float> lastStamina = new ConcurrentHashMap<>();
    /** Endurance rendue en attente d'un point de maitrise (Pas Leger : 1 point pour 5 d'endurance). */
    private static final Map<Ref<EntityStore>, Float> refunded = new ConcurrentHashMap<>();
    /** Dernier point de maitrise d'Esprit Calme. */
    private static final Map<Ref<EntityStore>, Long> calmProc = new ConcurrentHashMap<>();

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        if (!ref.isValid()) return;
        if (lastStamina.size() + calmProc.size() > 256) purge();
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (data == null) return;
        int lightStep = data.getPassiveRank(PassiveSkill.LIGHT_STEP);
        int calm = data.getPassiveRank(PassiveSkill.CALM_MIND);
        if (lightStep <= 0 && calm <= 0) {
            if (!lastStamina.isEmpty()) lastStamina.remove(ref);
            return;
        }
        EntityStatMap stats = store.getComponent(ref, EntityStatMap.getComponentType());
        if (stats == null) return;

        if (lightStep > 0) {
            EntityStatValue st = stats.get(DefaultEntityStatTypes.getStamina());
            if (st != null) {
                float cur = st.get();
                Float prev = lastStamina.put(ref, cur);
                MovementStatesComponent mv = store.getComponent(ref, MovementStatesComponent.getComponentType());
                boolean sprinting = mv != null && mv.getMovementStates() != null && mv.getMovementStates().sprinting;
                if (sprinting && prev != null && cur < prev && prev - cur < 20f) {
                    float back = (prev - cur) * PassiveHooks.value(data, PassiveSkill.LIGHT_STEP) / 100f;
                    float now = Math.min(st.getMax(), cur + back);
                    stats.setStatValue(DefaultEntityStatTypes.getStamina(), now);
                    lastStamina.put(ref, now);
                    float acc = refunded.getOrDefault(ref, 0f) + back;
                    for (; acc >= 5f; acc -= 5f) data.addSkillProc(PassiveSkill.LIGHT_STEP.name());
                    refunded.put(ref, acc);
                }
            }
        }

        if (calm > 0) {
            long now = System.currentTimeMillis();
            long last = Math.max(data.getLastDamageTakenTime(), data.getLastAttackTime());
            if (now - last >= 5000 && now - calmProc.getOrDefault(ref, 0L) >= 2000 && needsRest(stats)) {
                calmProc.put(ref, now);
                data.addSkillProc(PassiveSkill.CALM_MIND.name());
            }
        }
    }

    /** Vie ou mana pas au maximum : la regeneration travaille. */
    private static boolean needsRest(EntityStatMap stats) {
        EntityStatValue hp = stats.get(DefaultEntityStatTypes.getHealth());
        EntityStatValue mana = stats.get(DefaultEntityStatTypes.getMana());
        return (hp != null && hp.get() < hp.getMax()) || (mana != null && mana.get() < mana.getMax());
    }

    /** Oublie les joueurs partis (references invalides). */
    private static void purge() {
        lastStamina.keySet().removeIf(r -> !r.isValid());
        refunded.keySet().removeIf(r -> !r.isValid());
        calmProc.keySet().removeIf(r -> !r.isValid());
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() { return Player.getComponentType(); }
}
