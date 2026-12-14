package com.eldanior.system.territory.commands;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.territory.*;
import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import org.joml.Vector3d;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import com.eldanior.system.util.Players;

public final class ParcelCommand extends AbstractAsyncCommand {

    private final RequiredArg<String> actionArg;

    public ParcelCommand() {
        super("parcel", "Gestion des parcelles (pos1|pos2|info|list|buy)");
        this.actionArg = this.withRequiredArg("action", "pos1|pos2|info|list|buy", ArgTypes.STRING);
    }

    protected boolean canGeneratePermission() { return false; }

    @Nonnull
    @Override
    public CompletableFuture<Void> executeAsync(@Nonnull CommandContext ctx) {
        Ref<EntityStore> senderEntityRef = ctx.senderAsPlayerRef();
        if (senderEntityRef == null || !senderEntityRef.isValid()) return CompletableFuture.completedFuture(null);

        Store<EntityStore> senderStore = senderEntityRef.getStore();
        World world = senderStore.getExternalData().getWorld();
        if (world == null) return CompletableFuture.completedFuture(null);

        String action = this.actionArg.get(ctx);

        return CompletableFuture.runAsync(() -> {
            try {
                PlayerRef senderRef = senderStore.getComponent(senderEntityRef, PlayerRef.getComponentType());
                Player sender = senderStore.getComponent(senderEntityRef, Player.getComponentType());
                if (senderRef == null || sender == null) return;

                UUID senderUUID = senderRef.getUuid();
                if (senderUUID == null) return;
                boolean isAdmin = senderRef.hasPermission(EldaniorLogger.ADMIN_PERMISSION);
                if (!isAdmin) {                                    // 2026-11-12 : biens achetes et loues aux pancartes de propriete
                    senderRef.sendMessage(Message.raw("Commande reservee aux admins : achetez ou louez un bien a sa pancarte."));
                    return;
                }

                switch (action.toLowerCase()) {
                    case "pos1" -> handlePos1(sender, senderUUID);
                    case "pos2" -> handlePos2(sender, senderUUID);
                    case "info" -> handleInfo(sender, senderUUID);
                    case "list" -> handleList(sender, senderUUID, isAdmin);
                    case "buy" -> handleBuy(sender, senderUUID);
                    default -> Players.send(sender, Message.raw("Usage: /es parcel <pos1|pos2|info|list|buy>"));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, world);
    }

    // ==================== POS1 / POS2 ====================

    private void handlePos1(Player sender, UUID uuid) {
        var ref = sender.getReference();
        if (ref == null) return;
        var store = ref.getStore();
        var transform = store.getComponent(ref, com.hypixel.hytale.server.core.modules.entity.component.TransformComponent.getComponentType());
        if (transform == null) return;

        Vector3d pos = transform.getPosition();
        int x = (int) Math.floor(pos.x);
        int y = (int) Math.floor(pos.y);
        int z = (int) Math.floor(pos.z);

        ParcelManager.setPos1(uuid, x, y, z);
        Players.send(sender, Message.raw("Position 1 definie : " + x + ", " + y + ", " + z));
    }

    private void handlePos2(Player sender, UUID uuid) {
        var ref = sender.getReference();
        if (ref == null) return;
        var store = ref.getStore();
        var transform = store.getComponent(ref, com.hypixel.hytale.server.core.modules.entity.component.TransformComponent.getComponentType());
        if (transform == null) return;

        Vector3d pos = transform.getPosition();
        int x = (int) Math.floor(pos.x);
        int y = (int) Math.floor(pos.y);
        int z = (int) Math.floor(pos.z);

        ParcelManager.setPos2(uuid, x, y, z);
        Players.send(sender, Message.raw("Position 2 definie : " + x + ", " + y + ", " + z));
    }

    // ==================== INFO ====================

    private void handleInfo(Player sender, UUID uuid) {
        var ref = sender.getReference();
        if (ref == null) return;
        var store = ref.getStore();
        var transform = store.getComponent(ref, com.hypixel.hytale.server.core.modules.entity.component.TransformComponent.getComponentType());
        if (transform == null) return;

        Vector3d pos = transform.getPosition();
        String worldStr = sender.getWorld().getName();
        ParcelData parcel = ParcelManager.getParcelAt(worldStr, pos.x, pos.y, pos.z);

        if (parcel == null) {
            Players.send(sender, Message.raw("Vous etes en zone sauvage (aucune parcelle)."));
            return;
        }

        Players.send(sender, Message.raw("=== " + parcel.getType().getLabel() + " : " + parcel.getName() + " ==="));
        Players.send(sender, Message.raw("ID: " + parcel.getId()));
        Players.send(sender, Message.raw("Proprietaire: " + parcel.getOwnerName()));
        Players.send(sender, Message.raw("Protection: " + (parcel.isProtectedByDefault() ? "Activee" : "Desactivee")));
        Players.send(sender, Message.raw("Membres: " + parcel.getMembers().size()));

        int sizeX = parcel.getMaxX() - parcel.getMinX() + 1;
        int sizeY = parcel.getMaxY() - parcel.getMinY() + 1;
        int sizeZ = parcel.getMaxZ() - parcel.getMinZ() + 1;
        Players.send(sender, Message.raw("Taille: " + sizeX + "x" + sizeY + "x" + sizeZ));

        if (parcel.isForSale()) Players.send(sender, Message.raw("En vente : " + parcel.getPrice() + " Or"));
        if (parcel.isForRent()) Players.send(sender, Message.raw("En location : " + parcel.getRentPrice() + " Or/7j"));

        ParcelRole myRole = parcel.getRole(uuid);
        Players.send(sender, Message.raw("Votre role: " + (myRole != null ? myRole.name() : "Aucun")));
    }

    // ==================== LIST ====================

    private void handleList(Player sender, UUID uuid, boolean isAdmin) {
        List<ParcelData> myParcels = ParcelManager.getParcelsOwnedBy(uuid);

        if (isAdmin) {
            Players.send(sender, Message.raw("=== Toutes les parcelles (" + ParcelManager.getAll().size() + ") ==="));
            for (ParcelData p : ParcelManager.getAll()) {
                Players.send(sender, Message.raw("[" + p.getType().getLabel() + "] " + p.getName() + " par " + p.getOwnerName() + " (ID: " + p.getId() + ")"));
            }
        } else {
            Players.send(sender, Message.raw("=== Mes parcelles (" + myParcels.size() + ") ==="));
            for (ParcelData p : myParcels) {
                Players.send(sender, Message.raw("[" + p.getType().getLabel() + "] " + p.getName() + " (ID: " + p.getId() + ")"));
            }
        }
    }

    // ==================== BUY ====================

    private void handleBuy(Player sender, UUID uuid) {
        var ref = sender.getReference();
        if (ref == null) return;
        var store = ref.getStore();
        var transform = store.getComponent(ref, com.hypixel.hytale.server.core.modules.entity.component.TransformComponent.getComponentType());
        if (transform == null) return;

        String worldStr = sender.getWorld().getName();
        ParcelData parcel = ParcelManager.getParcelAt(worldStr, transform.getPosition().x, transform.getPosition().y, transform.getPosition().z);
        if (parcel == null) { Players.send(sender, Message.raw("Aucune parcelle ici.")); return; }

        // Synchronized on the parcel object to prevent double-purchase race condition (ELD-82)
        synchronized (parcel) {
            if (!parcel.isForSale()) { Players.send(sender, Message.raw("Cette parcelle n'est pas en vente.")); return; }
            if (parcel.isOwner(uuid)) { Players.send(sender, Message.raw("Vous etes deja proprietaire.")); return; }

            PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
            if (data == null) return;

            // Calcul taxe (meme logique que ProprietesTab)
            long totalPrice = parcel.getPrice();
            long[] taxResult = ParcelEconomyManager.calculateTax(totalPrice);
            long netAmount = taxResult[0];
            long taxAmount = taxResult[1];

            // Transfert — prelever le montant total au joueur (atomique, refuse si fonds insuffisants)
            if (!data.removeMoney(totalPrice)) {
                Players.send(sender, Message.raw("Pas assez d'or ! Il faut " + totalPrice + " Or."));
                return;
            }
            store.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), data);

            // Marquer immediatement comme vendue pour empecher tout double achat
            parcel.setForSale(false);

            // Ancien proprietaire recoit le montant NET (apres taxe)
            UUID oldOwner = parcel.getOwnerUUID();
            if (oldOwner != null) {
                PlayerRef oldRef = Universe.get().getPlayer(oldOwner);
                if (oldRef != null) {
                    try {
                        var oldEntRef = oldRef.getReference();
                        if (oldEntRef != null) {
                            var oldStore = oldEntRef.getStore();
                            PlayerLevelData oldData = oldStore.getComponent(oldEntRef, EldaniorSystem.get().getPlayerLevelDataType());
                            if (oldData != null) {
                                oldData.addMoney(netAmount);
                                oldStore.putComponent(oldEntRef, EldaniorSystem.get().getPlayerLevelDataType(), oldData);
                            }
                        }
                        oldRef.sendMessage(Message.raw("" + Players.name(sender) + " a achete votre parcelle " + parcel.getName() + " pour " + totalPrice + " Or ! (net: " + netAmount + " Or, taxe: " + taxAmount + " Or)"));
                    } catch (Exception e) { EldaniorLogger.error("ParcelCommand", e); }
                } else {
                    // Proprietaire offline — stocker les gains NET en attente
                    ParcelManager.addPendingEarnings(oldOwner, netAmount);
                }
            }

            // Distribuer la taxe dans la hierarchie territoriale
            if (taxAmount > 0) {
                ParcelEconomyManager.distributeTax(parcel.getId(), taxAmount);
            }

            parcel.setOwnerUUID(uuid);
            parcel.setOwnerName(Players.name(sender));
            parcel.getMembers().clear();
            parcel.addMember(uuid, ParcelRole.OWNER);
            ParcelManager.save();

            Players.send(sender, Message.raw("Parcelle achetee : " + parcel.getName() + " pour " + totalPrice + " Or (taxe: " + taxAmount + " Or) !"));
        }
    }
}
