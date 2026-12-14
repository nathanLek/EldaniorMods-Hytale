package com.eldanior.system.util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.UUID;

/**
 * Raccourcis communs pour retrouver l'UUID d'un joueur ou d'une entité. Ils remplacent les copies locales
 * (extractUUID, getSenderUUID, getPlayerUUID, getUUID, uuid...) qui existaient dans une quarantaine de classes.
 * Toutes renvoient null au lieu de lever une exception.
 */
public final class Players {

    private static final UUID NIL = new UUID(0, 0);

    private Players() {
    }

    /** UUID d'un PlayerRef (null si absent). */
    public static UUID uuid(PlayerRef pr) {
        return pr != null ? pr.getUuid() : null;
    }

    /** UUID du joueur qui lance une commande (null s'il n'est pas dans un monde). */
    public static UUID uuid(Player sender) {
        try {
            Ref<EntityStore> ref = sender != null ? sender.getReference() : null;
            return ref != null ? uuid(ref, ref.getStore()) : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** UUID du joueur porté par cette entité (null si ce n'est pas un joueur). */
    public static UUID uuid(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (ref == null || !ref.isValid()) return null;
        try {
            return uuid(store.getComponent(ref, PlayerRef.getComponentType()));
        } catch (Exception e) {
            return null;
        }
    }

    /** Comme {@link #uuid(Ref, Store)}, mais renvoie l'UUID nul (0-0) au lieu de null. */
    public static UUID uuidOrNil(Ref<EntityStore> ref, Store<EntityStore> store) {
        UUID id = uuid(ref, store);
        return id != null ? id : NIL;
    }

    /** UUID de n'importe quelle entité (joueur, PNJ...), via son UUIDComponent. */
    public static UUID entityUuid(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (ref == null || !ref.isValid()) return null;
        UUIDComponent id = store.getComponent(ref, UUIDComponent.getComponentType());
        return id != null ? id.getUuid() : null;
    }

    /**
     * PlayerRef d'un joueur, sans Player.getPlayerRef() (deprecie et marque pour suppression, serveur 0.8.1) : le
     * composant PlayerRef de son entite, ou a defaut celui de l'univers qui pointe sur la meme entite. Null s'il n'est
     * plus connecte.
     */
    public static PlayerRef ref(Player p) {
        Ref<EntityStore> r = p != null ? p.getReference() : null;
        if (r == null) return null;
        try {
            if (r.isValid()) {
                PlayerRef pr = r.getStore().getComponent(r, PlayerRef.getComponentType());
                if (pr != null) return pr;
            }
        } catch (RuntimeException ignored) {                                // lu hors du fil du monde
        }
        for (PlayerRef pr : com.hypixel.hytale.server.core.universe.Universe.get().getPlayers())
            if (pr.getReference() == r) return pr;
        return null;
    }

    /** Envoie un message au joueur (rien s'il n'est plus connecte). */
    public static void send(Player p, com.hypixel.hytale.server.core.Message m) {
        PlayerRef pr = ref(p);
        if (pr != null) pr.sendMessage(m);
    }

    /** Pseudo du joueur ("" s'il n'est plus connecte). */
    public static String name(Player p) {
        PlayerRef pr = ref(p);
        return pr != null ? pr.getUsername() : "";
    }

    /** Le joueur a-t-il cette permission ? (false s'il n'est plus connecte) */
    public static boolean can(Player p, String permission) {
        PlayerRef pr = ref(p);
        return pr != null && pr.hasPermission(permission);
    }

    /** Un joueur au moins se trouve-t-il a moins de range blocs de pos, dans ce monde ? */
    public static boolean playerNear(String world, org.joml.Vector3d pos, double range) {
        for (PlayerRef pr : com.hypixel.hytale.server.core.universe.Universe.get().getPlayers()) {
            Ref<EntityStore> ref = pr.getReference();
            com.hypixel.hytale.server.core.universe.world.World w = ref != null && ref.isValid() ? ref.getStore().getExternalData().getWorld() : null;
            org.joml.Vector3d at = w != null && w.getName().equals(world)
                    ? com.eldanior.system.config.Player.PlayerPositionTracker.PLAYER_POSITIONS.get(pr.getUuid()) : null;
            if (at != null && at.distanceSquared(pos) <= range * range) return true;
        }
        return false;
    }

    /** Joueurs presents dans ce monde. */
    public static java.util.List<PlayerRef> playersIn(com.hypixel.hytale.server.core.universe.world.World w) {
        java.util.List<PlayerRef> out = new java.util.ArrayList<>();
        for (PlayerRef pr : com.hypixel.hytale.server.core.universe.Universe.get().getPlayers()) {
            Ref<EntityStore> r = pr.getReference();
            if (r != null && r.isValid() && r.getStore().getExternalData().getWorld() == w) out.add(pr);
        }
        return out;
    }

    /** Range l'objet dans l'inventaire (barre d'abord) ; ce qui ne rentre pas tombe au sol aux pieds du joueur. */
    public static void giveOrDrop(Ref<EntityStore> ref, Store<EntityStore> store, Player player,
                                  com.hypixel.hytale.server.core.inventory.ItemStack stack) {
        var result = Inv.of(ref, store).getCombinedHotbarFirst().addItemStack(stack);
        com.hypixel.hytale.server.core.inventory.ItemStack rest = result.getRemainder();
        if (rest == null || rest.isEmpty()) return;
        var t = store.getComponent(ref, com.hypixel.hytale.server.core.modules.entity.component.TransformComponent.getComponentType());
        if (t == null) return;
        var holder = com.hypixel.hytale.server.core.modules.entity.item.ItemComponent.generateItemDrop(store, rest,
                new org.joml.Vector3d(t.getPosition()), new com.hypixel.hytale.math.vector.Rotation3f(), 0, 0.2f, 0);
        if (holder != null) store.addEntity(holder, com.hypixel.hytale.component.AddReason.SPAWN);
    }
}
