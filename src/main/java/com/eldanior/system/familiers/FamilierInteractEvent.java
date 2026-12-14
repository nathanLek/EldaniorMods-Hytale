package com.eldanior.system.familiers;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Archetype;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.UseEntityEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

/**
 * Touche d'interaction sur un familier : son maitre le chevauche (FamilierManager.mount), rien d'autre (2026-12-06, demande
 * de l'utilisateur : il se gere depuis le menu Systeme ; avant, choix Chevaucher / Gestion dans FamilierChoicePage, supprime).
 * L'interaction du moteur est annulee : le role n'a pas d'action de monture (gen_familiers.py). Un autre joueur : un message.
 * La monte ecrit des composants : elle est differee (cb.run), le Store est en traitement pendant l'evenement.
 */
public class FamilierInteractEvent extends EntityEventSystem<EntityStore, UseEntityEvent.Pre> {

    public FamilierInteractEvent() { super(UseEntityEvent.Pre.class); }

    @Override
    public void handle(int index, @NonNullDecl ArchetypeChunk<EntityStore> chunk, @NonNullDecl Store<EntityStore> store,
                       @NonNullDecl CommandBuffer<EntityStore> cb, @NonNullDecl UseEntityEvent.Pre event) {
        try {
            if (event.getInteractionType() != InteractionType.Use) return;
            Ref<EntityStore> pet = event.getTargetEntity();
            Familier f = FamilierManager.petOf(pet, store);
            if (f == null) return;
            Ref<EntityStore> ref = event.getContext().getEntity();
            Player player = ref != null ? store.getComponent(ref, Player.getComponentType()) : null;
            PlayerRef pr = ref != null ? store.getComponent(ref, PlayerRef.getComponentType()) : null;
            if (player == null || pr == null) return;
            event.setCancelled(true);
            if (!f.owner.equals(pr.getUuid())) {
                FamilierManager.say(pr, f.name + " n'obéit qu'à " + f.ownerName + ".", "#e8c060");
                return;
            }
            cb.run(s -> {
                try {
                    String no = FamilierManager.mount(f.owner, pet, ref, s);
                    if (no != null) FamilierManager.say(pr, no, "#e8c060");
                } catch (Exception e) {
                    EldaniorLogger.error("[Familiers] monte", e);
                }
            });
        } catch (Exception e) {
            EldaniorLogger.error("[Familiers] interaction", e);
        }
    }

    @Override
    public Query<EntityStore> getQuery() { return Archetype.empty(); }
}
