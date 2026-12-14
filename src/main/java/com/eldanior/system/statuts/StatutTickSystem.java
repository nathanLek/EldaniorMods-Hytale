package com.eldanior.system.statuts;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.Leveling.utils.StatCalculator;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Effects.EffectsManager;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.Player.PlayerPositionTracker;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageSystems;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Une fois par seconde et par joueur : statuts finis (Sceau de Mort, Resilience), degats dans le temps (Peste, Saignement),
 * endurance qui fond (Fardeau), contagion de la Peste, visuel remis apres une mort ou une reconnexion, recalcul des stats
 * quand les statuts qui les touchent changent (differe : cb.run, voir store-processing-deferred-writes).
 */
public class StatutTickSystem extends EntityTickingSystem<EntityStore> {

    private static final long PERIOD_MS = 1000;
    /** Chance par seconde d'attraper la Peste pres d'un porteur. */
    private static final float CONTAGION_CHANCE = 0.10f;

    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
    private static final Map<UUID, String> SIGNATURE = new ConcurrentHashMap<>();
    /** Porteurs d'un statut contagieux : joueur -> {statut, rayon} (mis a jour a chaque passage). */
    private static final Map<UUID, Object[]> CARRIERS = new ConcurrentHashMap<>();

    static void forget(UUID uuid) {
        LAST.remove(uuid);
        SIGNATURE.remove(uuid);
        CARRIERS.remove(uuid);
    }

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> cb) {
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        if (ref == null || !ref.isValid()) return;
        UUID uuid = Statuts.uuid(ref, store);
        if (uuid == null) return;
        long now = System.currentTimeMillis();
        Long last = LAST.get(uuid);
        if (last != null && now - last < PERIOD_MS) return;
        LAST.put(uuid, now);
        try {
            run(ref, uuid, store, cb);
        } catch (Exception e) {
            EldaniorLogger.error("[Statuts] tick", e);
        }
    }

    private void run(Ref<EntityStore> ref, UUID uuid, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        if (data == null) return;
        boolean dead = store.getComponent(ref, DeathComponent.getComponentType()) != null;
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());

        // 1. Fins : Sceau de Mort (s'il n'a pas ete leve), immunite de la Resilience
        if (!data.getStatuts().isEmpty()) {
            for (StatutType t : Statuts.expire(data)) {
                EffectsManager.removeEffect(ref, t.def().effectId, store);
                if (!t.isMalediction()) Statuts.startImmunity(uuid, data, t);
                if (t.def().finPv > 0 && !dead) {
                    float max = maxHealth(ref, store);
                    if (max > 0) {
                        if (pr != null) NotificationHelper.sendDanger(pr, t.def().nom + " : le sceau se referme sur vous.");
                        hurt(ref, max * t.def().finPv / 100f, "Physical", cb);
                    }
                }
            }
        }

        // 2. Effets en cours
        CARRIERS.remove(uuid);
        if (!dead) {
            for (Statuts.Active a : Statuts.actives(data)) {
                StatutDef d = a.type().def();
                if (!EffectsManager.hasEffect(ref, d.effectId, store))                           // visuel perdu (mort, reconnexion, purge)
                    EffectsManager.applyCustomEffect(ref, d.effectId, (a.end() - System.currentTimeMillis()) / 1000f,
                            OverlapBehavior.OVERWRITE, store);
                if (d.dot > 0) {
                    float max = maxHealth(ref, store);
                    if (max > 0) hurt(ref, max * d.dot * a.stacks() / 100f, d.dotCause, cb);
                }
                if (d.enduranceParSeconde > 0) drainStamina(ref, store, d.enduranceParSeconde * a.stacks());
                if (d.contagion > 0) CARRIERS.put(uuid, new Object[]{a.type(), d.contagion});
            }
            catchContagion(ref, uuid, data, store);
        }

        // 3. Stats a recalculer ?
        String sig = Statuts.statSignature(data);
        String prev = SIGNATURE.put(uuid, sig);
        if (prev != null && !prev.equals(sig)) {
            final PlayerLevelData d = data;
            cb.run(s -> { if (ref.isValid()) StatCalculator.updatePlayerStats(ref, s, d); });
        }
    }

    /** Peste : un porteur proche peut la transmettre (10 % par seconde). */
    private static void catchContagion(Ref<EntityStore> ref, UUID uuid, PlayerLevelData data, Store<EntityStore> store) {
        if (CARRIERS.isEmpty()) return;
        Vector3d me = PlayerPositionTracker.PLAYER_POSITIONS.get(uuid);
        if (me == null) return;
        for (Map.Entry<UUID, Object[]> e : CARRIERS.entrySet()) {
            if (e.getKey().equals(uuid)) continue;
            StatutType t = (StatutType) e.getValue()[0];
            float r = (Float) e.getValue()[1];
            if (Statuts.has(data, t)) continue;
            Vector3d other = PlayerPositionTracker.PLAYER_POSITIONS.get(e.getKey());
            if (other == null || other.distanceSquared(me) > r * r) continue;
            if (ThreadLocalRandom.current().nextFloat() < CONTAGION_CHANCE) {
                Statuts.apply(ref, store, t, 0, 1, null);
                return;
            }
        }
    }

    private static float maxHealth(Ref<EntityStore> ref, Store<EntityStore> store) {
        EntityStatMap map = store.getComponent(ref, EntityStatMap.getComponentType());
        EntityStatValue hp = map != null ? map.get(DefaultEntityStatTypes.getHealth()) : null;
        return hp != null && hp.get() > 0 ? hp.getMax() : 0f;
    }

    private static void drainStamina(Ref<EntityStore> ref, Store<EntityStore> store, float percent) {
        EntityStatMap map = store.getComponent(ref, EntityStatMap.getComponentType());
        EntityStatValue st = map != null ? map.get(DefaultEntityStatTypes.getStamina()) : null;
        if (st == null) return;
        map.setStatValue(DefaultEntityStatTypes.getStamina(), Math.max(0f, st.get() - st.getMax() * percent / 100f));
    }

    /** Degats sans attaquant (pas d'esquive, la defense s'applique). */
    private static void hurt(Ref<EntityStore> ref, float amount, String cause, CommandBuffer<EntityStore> cb) {
        if (amount < 0.5f) return;
        int idx = DamageCause.getAssetMap().getIndex(cause);
        if (idx < 0) idx = DamageCause.getAssetMap().getIndex("Physical");
        DamageSystems.executeDamage(ref, cb, new Damage(Damage.NULL_SOURCE, idx, amount));
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return Player.getComponentType();
    }
}
