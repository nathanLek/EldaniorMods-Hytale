package com.eldanior.system.boards;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.RefSystem;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.NPCPlugin;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.joml.Vector3d;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Alphas paisibles dans la nature (2026-12-14, demande de l'utilisateur : « les animaux alpha non predateurs, lapin, poulet etc.
 * ne sont pas des boss mais des animaux a faire spawn dans le monde avec un ratio de 1/100 »). Quand un animal du jeu de
 * {@link AlphaSpecies#WILD} vient d'APPARAITRE (AddReason.SPAWN : pas au rechargement d'un chunk, sinon chaque animal serait
 * re-tire a chaque visite), 1 fois sur {@link #RATIO} il est remplace, au meme endroit, par son Alpha (scripts/monstres/gen_alphas.py :
 * meme animal recolore et un peu plus grand, toujours paisible). Pas dans les failles.
 * 2026-12-14 (« les predateurs alpha peuvent egalement spawn dans le monde ») : les Alphas predateurs aussi (loup, ours...),
 * jamais a la place d'un monstre place par le mod (contrat, boss, invasion).
 */
public class AlphaSpawns extends RefSystem<EntityStore> {

    static final int RATIO = 100;

    @Override
    public void onEntityAdded(@NonNullDecl Ref<EntityStore> ref, @NonNullDecl AddReason reason, @NonNullDecl Store<EntityStore> store,
                              @NonNullDecl CommandBuffer<EntityStore> cb) {
        if (reason != AddReason.SPAWN) return;
        NPCComponent npc = store.getComponent(ref, NPCComponent.getComponentType());
        String alpha = npc != null ? AlphaSpecies.WILD.get(npc.getNPCTypeId()) : null;
        if (alpha == null || ThreadLocalRandom.current().nextInt(RATIO) != 0) return;
        var world = store.getExternalData().getWorld();
        if (world == null || com.eldanior.system.failles.FailleManager.isRiftWorld(world.getName())) return;
        UUIDComponent u = store.getComponent(ref, UUIDComponent.getComponentType());
        UUID uuid = u != null ? u.getUuid() : null;
        if (uuid == null) return;
        // Decision differee : le mod enregistre ses propres monstres (contrat, boss, invasion) juste APRES leur spawnNPC ; une
        // tache du monde passe apres, quand ils sont connus. Ceux-la ne sont jamais remplaces, seulement les apparitions naturelles.
        world.execute(() -> replace(world, uuid, alpha));
    }

    private static void replace(World world, UUID uuid, String alpha) {
        if (MonsterContracts.isContractMob(uuid) || com.eldanior.system.territory.laws.Invasions.isInvasionMob(uuid)) return;
        Store<EntityStore> store = world.getEntityStore().getStore();
        Ref<EntityStore> ref = world.getEntityStore().getRefFromUUID(uuid);
        if (ref == null || !ref.isValid()) return;
        TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
        if (t == null) return;
        Vector3d at = new Vector3d(t.getPosition());
        float yaw = t.getRotation().yaw();
        try {
            store.removeEntity(ref, RemoveReason.REMOVE);
            var pair = NPCPlugin.get().spawnNPC(store, alpha, null, at, new Rotation3f(0, yaw, 0));
            if (pair == null || pair.first() == null) EldaniorLogger.warn("[Alphas] apparition ratee : " + alpha);
        } catch (RuntimeException e) {
            EldaniorLogger.error("[Alphas] apparition " + alpha, e);
        }
    }

    @Override
    public void onEntityRemove(@NonNullDecl Ref<EntityStore> ref, @NonNullDecl RemoveReason reason, @NonNullDecl Store<EntityStore> store,
                               @NonNullDecl CommandBuffer<EntityStore> cb) { }

    @Override
    public Query<EntityStore> getQuery() { return NPCComponent.getComponentType(); }
}
