package com.eldanior.system.gui;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.protocol.packets.window.WindowType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.windows.Window;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Touche d'inventaire -> menu systeme (2026-11-29, demande de l'utilisateur, comme sur un serveur MMO qui ouvre son
 * « Overview » a la place de l'inventaire du jeu).
 *
 * Le client ne previent pas le serveur quand il ouvre son inventaire (page du client), mais il demande a chaque fois la
 * fenetre de fabrication rapide (ClientOpenWindow PocketCrafting ; sans elle l'inventaire ne s'ouvre pas, essai du
 * 2026-11-25). config.NoPocketCrafting fournit cette fenetre et appelle {@link #onInventoryOpened} : le menu systeme
 * s'ouvre alors par-dessus (au tick suivant, apres la reponse a la fenetre).
 *
 * Pas de redirection : si une autre fenetre est ouverte (coffre, etabli...), si une page du mod est deja ouverte, si le
 * joueur a choisi l'inventaire du jeu (/es inventaire, retenu dans eldanior/inventaire_natif.txt), ou juste apres le bouton
 * « Inventaire » du menu ({@link #openNative}).
 */
public final class InventoryKey {

    private InventoryKey() {}

    /** Joueurs qui gardent l'inventaire du jeu sur la touche. */
    private static final Set<UUID> NATIVE = ConcurrentHashMap.newKeySet();
    /** Joueur -> heure limite (ms) pendant laquelle la prochaine ouverture de l'inventaire n'est pas redirigee. */
    private static final Map<UUID, Long> ALLOW_NATIVE = new ConcurrentHashMap<>();
    private static final long ALLOW_MS = 3000;
    private static Path file;

    public static synchronized void init(Path dataDir) {
        file = dataDir.resolve("inventaire_natif.txt");
        try {
            if (Files.exists(file))
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8))
                    if (!line.isBlank()) NATIVE.add(UUID.fromString(line.trim()));
        } catch (Exception e) {
            EldaniorLogger.error("[Inventaire] lecture de " + file, e);
        }
    }

    private static synchronized void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, NATIVE.stream().map(UUID::toString).collect(Collectors.joining("\n")), StandardCharsets.UTF_8);
        } catch (Exception e) {
            EldaniorLogger.error("[Inventaire] ecriture de " + file, e);
        }
    }

    /** Bascule : la touche ouvre l'inventaire du jeu (true) ou le menu systeme (false). */
    public static boolean toggleNative(UUID player) {
        boolean nowNative = !NATIVE.remove(player);
        if (nowNative) NATIVE.add(player);
        save();
        return nowNative;
    }

    /** Appele quand le client demande la fenetre de fabrication rapide, c'est-a-dire en ouvrant son inventaire. */
    public static void onInventoryOpened(Ref<EntityStore> ref, Store<EntityStore> store, Window window) {
        try {
            PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
            Player player = store.getComponent(ref, Player.getComponentType());
            if (pr == null || player == null) return;
            UUID id = pr.getUuid();
            // inventaire du jeu choisi par /es inventaire : admins seulement (2026-12-03, /es system supprimee : un joueur qui
            // l'aurait choisi avant n'aurait plus aucun chemin vers le menu)
            if (NATIVE.contains(id) && pr.hasPermission(com.eldanior.system.config.EldaniorLogger.ADMIN_PERMISSION)) return;
            Long allow = ALLOW_NATIVE.remove(id);
            if (allow != null && allow > System.currentTimeMillis()) return;          // bouton « Inventaire » du menu
            if (player.getPageManager().getCustomPage() != null) return;
            for (Window w : player.getWindowManager().getWindows())                    // coffre, etabli... : inventaire normal
                if (w != window && w.getType() != WindowType.PocketCrafting) return;
            World world = store.getExternalData().getWorld();
            if (world == null) return;
            // Ouvert tout de suite, a la place de l'inventaire du jeu (2026-12-13). Le plantage « Incomplete framebuffer
            // Preview » du client 0.8.1 venait des apercus 3D du menu (voir gui/Previews), pas de ce remplacement : le
            // detour par Page.None + 150 ms ne faisait que retarder l'ouverture.
            world.execute(() -> {
                try {
                    if (!ref.isValid()) return;
                    Player p = store.getComponent(ref, Player.getComponentType());
                    if (p == null || p.getPageManager().getCustomPage() != null) return;
                    p.getPageManager().openCustomPage(ref, store, new SystemScreen(pr));
                } catch (Exception e) {
                    EldaniorLogger.error("[Inventaire] ouverture du menu systeme", e);
                }
            });
        } catch (Exception e) {
            EldaniorLogger.error("[Inventaire] touche d'inventaire", e);
        }
    }

    /** Bouton « Inventaire » du menu : ouvre l'inventaire du jeu sans le rediriger. */
    public static void openNative(Ref<EntityStore> ref, Store<EntityStore> store) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        Player player = store.getComponent(ref, Player.getComponentType());
        if (pr == null || player == null) return;
        ALLOW_NATIVE.put(pr.getUuid(), System.currentTimeMillis() + ALLOW_MS);
        player.getPageManager().setPage(ref, store, Page.Inventory);
    }
}
