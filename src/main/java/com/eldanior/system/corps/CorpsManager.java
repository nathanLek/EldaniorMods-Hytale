package com.eldanior.system.corps;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.Leveling.utils.NotificationHelper;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.statuts.Statuts;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.protocol.GameMode;
import com.hypixel.hytale.protocol.PlayerSkin;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.asset.type.gameplay.DeathConfig;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.windows.ContainerWindow;
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.CombinedItemContainer;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import com.hypixel.hytale.server.core.inventory.container.filter.FilterType;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerSkinComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.BsonUtil;
import com.hypixel.hytale.server.npc.NPCPlugin;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import org.bson.BsonArray;
import org.bson.BsonDocument;
import org.bson.BsonDouble;
import org.bson.BsonInt64;
import org.bson.BsonString;
import org.bson.BsonValue;
import org.joml.Vector3d;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import com.hypixel.hytale.codec.ExtraInfo;

/**
 * Corps laisse a la mort (2026-11-29, demande de l'utilisateur) :
 *  - a la mort d'un joueur, les objets que le jeu aurait laisses tomber (meme regle que le moteur : 50 % de chaque pile qui
 *    tombe a la mort, Death.ItemsAmountLossPercentage ; x2 avec la Malediction du Pillard) vont dans son corps au lieu du sol ;
 *  - le corps (PNJ Eldanior_Corps habille du modele et du skin du mort, couche : emote Eldanior_Corps) reste ou il est mort ;
 *  - tout le monde peut le fouiller (touche F : fenetre de coffre du jeu, on ne peut que reprendre) ;
 *  - vide, il disparait ; au bout de 30 min, il disparait avec ce qu'il contient encore (objets perdus) ;
 *  - jamais dans les failles (leur GameplayConfig ne fait rien perdre a la mort, et elles sont exclues ici).
 * Le PNJ n'est jamais sauvegarde avec le monde (NonSerialized) : il est recree pres d'un joueur, comme les mannequins du dojo.
 * Contenu : eldanior_data/corps.bson. Apres un redemarrage, le corps garde son contenu ; le skin revient si le mort est connecte.
 */
public final class CorpsManager {

    private CorpsManager() {}

    public static final String ROLE = "Eldanior_Corps";
    public static final long LIFETIME_MS = TimeUnit.MINUTES.toMillis(30);
    /** Le corps n'est recree que si un joueur est a moins de SPAWN_NEAR blocs (chunk charge, piege des PNJ fantomes). */
    static final double SPAWN_NEAR = 64.0;
    private static final long RETRY_MS = 5_000;

    /** Un corps. */
    static final class Corps {
        final UUID id;
        final UUID owner;
        final String ownerName;
        final String world;
        final Vector3d pos;
        final float yaw;
        final long born;
        final SimpleItemContainer items;
        Model model;                       // non sauvegardes : repris du mort s'il est connecte
        PlayerSkin skin;
        volatile Ref<EntityStore> ref;
        volatile boolean spawning;
        long nextTry;
        final List<ContainerWindow> windows = new ArrayList<>();

        Corps(UUID id, UUID owner, String ownerName, String world, Vector3d pos, float yaw, long born, SimpleItemContainer items) {
            this.id = id; this.owner = owner; this.ownerName = ownerName; this.world = world; this.pos = pos; this.yaw = yaw;
            this.born = born; this.items = items;
        }
    }

    private static final Map<UUID, Corps> CORPS = new ConcurrentHashMap<>();

    /** Corps vu de l'exterieur (fleche de suivi, tracking, 2026-12-02). */
    public record Spot(String world, Vector3d pos, long born) {}

    /** Corps le plus recent de ce joueur qui contient encore des objets (null : aucun). */
    public static Spot newestOf(UUID owner) {
        Corps best = null;
        for (Corps c : CORPS.values())
            if (c.owner.equals(owner) && !c.items.isEmpty() && (best == null || c.born > best.born)) best = c;
        return best != null ? new Spot(best.world, best.pos, best.born) : null;
    }
    private static Path file;
    private static volatile boolean saving;

    // ========================================================================================= mort

    /**
     * A la mort d'un joueur, AVANT le systeme du jeu qui lache les objets (DeathSystems.DropPlayerDeathItems) : on retire
     * nous-memes les objets perdus, on les range dans un corps, et le jeu n'a plus rien a lacher (mode NONE).
     */
    static void onPlayerDeath(Ref<EntityStore> ref, DeathComponent death, Store<EntityStore> store) {
        Player player = store.getComponent(ref, Player.getComponentType());
        if (player == null) return;
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        float lossMult = Statuts.deathLossMultiplier(data);
        Statuts.onDeath(data);                                                       // effets de combat retires, maledictions gardees
        if (player.getGameMode() == GameMode.Creative) return;
        DeathConfig.ItemsLossMode mode = death.getItemsLossMode();
        if (mode == null || mode == DeathConfig.ItemsLossMode.NONE) return;
        World world = store.getExternalData().getWorld();
        if (world == null || com.eldanior.system.failles.FailleManager.isRiftWorld(world.getName())) return;

        double pct = mode == DeathConfig.ItemsLossMode.ALL ? 100.0 : death.getItemsAmountLossPercentage();
        pct = Math.min(100.0, pct * lossMult);
        if (pct <= 0) return;
        CombinedItemContainer inv = InventoryComponent.getCombined(store, ref, InventoryComponent.EVERYTHING);
        List<ItemStack> lost = new ArrayList<>();
        for (short s = 0; s < inv.getCapacity(); s++) {                             // meme calcul que le moteur
            ItemStack st = inv.getItemStack(s);
            if (ItemStack.isEmpty(st) || st.getItem() == null) continue;
            if (mode != DeathConfig.ItemsLossMode.ALL && !st.getItem().dropsOnDeath()) continue;
            int take = mode == DeathConfig.ItemsLossMode.ALL ? st.getQuantity()
                    : Math.max(1, (int) Math.floor(st.getQuantity() * pct / 100.0));
            take = Math.min(take, st.getQuantity());
            lost.add(st.withQuantity(take));
            int rest = st.getQuantity() - take;
            if (rest > 0) inv.replaceItemStackInSlot(s, st, st.withQuantity(rest));
            else inv.removeItemStackFromSlot(s);
        }
        death.setItemsLossMode(DeathConfig.ItemsLossMode.NONE);                       // le jeu ne lache plus rien au sol
        death.setItemsLostOnDeath(lost);                                             // ecran de mort : objets perdus
        if (lost.isEmpty()) return;

        TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        UUIDComponent idc = store.getComponent(ref, UUIDComponent.getComponentType());
        if (t == null || idc == null) return;
        short cap = (short) Math.max(9, Math.min(54, ((lost.size() + 8) / 9) * 9));
        SimpleItemContainer box = new SimpleItemContainer(cap);
        List<ItemStack> overflow = new ArrayList<>();
        for (ItemStack st : lost) {
            var tx = box.addItemStack(st);
            ItemStack rest = tx != null && tx.succeeded() ? tx.getRemainder() : st;
            if (!ItemStack.isEmpty(rest)) overflow.add(rest);
        }
        Corps c = new Corps(UUID.randomUUID(), idc.getUuid(), pr != null ? pr.getUsername() : "?", world.getName(),
                new Vector3d(t.getPosition()), t.getRotation().yaw(), System.currentTimeMillis(), box);
        ModelComponent mc = store.getComponent(ref, ModelComponent.getComponentType());
        PlayerSkinComponent sk = store.getComponent(ref, PlayerSkinComponent.getComponentType());
        c.model = mc != null ? mc.getModel() : null;
        c.skin = sk != null ? sk.getPlayerSkin() : null;
        register(c);
        if (!overflow.isEmpty()) EldaniorLogger.warn("[Corps] " + overflow.size() + " pile(s) au-dela de 54 cases, perdues");
        if (pr != null)
            NotificationHelper.sendWarning(pr, "Vos objets perdus sont restés dans votre corps, là où vous êtes tombé. "
                    + "N'importe qui peut le fouiller ; il disparaît dans 30 minutes.");
        spawn(c, world);
        saveLater();
    }

    private static void register(Corps c) {
        CORPS.put(c.id, c);
        c.items.setGlobalFilter(FilterType.ALLOW_OUTPUT_ONLY);                       // on reprend, on ne depose pas
        c.items.registerChangeEvent(e -> {
            saveLater();
            if (c.items.isEmpty()) {
                World w = Universe.get().getWorld(c.world);
                if (w != null) w.execute(() -> discard(c, "vide"));
            }
        });
    }

    // ========================================================================================= PNJ du corps

    /** Cree le PNJ du corps (au prochain passage du monde). */
    static void spawn(Corps c, World world) {
        if (c.spawning || (c.ref != null && c.ref.isValid())) return;
        c.spawning = true;
        c.nextTry = System.currentTimeMillis() + RETRY_MS;
        world.execute(() -> {
            try {
                if (!CORPS.containsKey(c.id)) return;
                Store<EntityStore> store = world.getEntityStore().getStore();
                var pair = NPCPlugin.get().spawnNPC(store, ROLE, null, new Vector3d(c.pos), new Rotation3f(0f, c.yaw, 0f));
                Ref<EntityStore> ref = pair != null ? pair.first() : null;
                if (ref == null || !ref.isValid()) { EldaniorLogger.warn("[Corps] PNJ non cree (" + c.ownerName + ")"); return; }
                try { store.ensureComponent(ref, store.getRegistry().getNonSerializedComponentType()); }
                catch (Exception e) { EldaniorLogger.error("[Corps] non sauvegarde", e); }
                dress(c, ref, store);
                c.ref = ref;
            } catch (Exception e) {
                EldaniorLogger.error("[Corps] creation du PNJ", e);
            } finally {
                c.spawning = false;
            }
        });
    }

    private static void dress(Corps c, Ref<EntityStore> ref, Store<EntityStore> store) {
        if (c.model == null || c.skin == null) {                                     // apres un redemarrage : le mort est-il la ?
            PlayerRef owner = Universe.get().getPlayer(c.owner);
            Ref<EntityStore> o = owner != null ? owner.getReference() : null;
            if (o != null && o.isValid() && o.getStore() == store) {
                ModelComponent mc = store.getComponent(o, ModelComponent.getComponentType());
                PlayerSkinComponent sk = store.getComponent(o, PlayerSkinComponent.getComponentType());
                if (mc != null) c.model = mc.getModel();
                if (sk != null) c.skin = sk.getPlayerSkin();
            }
        }
        // Pose couchee : toutes les animations du modele deviennent la pose du corps (une emote ne s'applique pas a un PNJ,
        // vu en jeu le 2026-11-29 : debout et les yeux qui clignent).
        Model lying = com.eldanior.system.statuts.PoseModels.corpse(c.model);
        if (lying != null) store.putComponent(ref, ModelComponent.getComponentType(), new ModelComponent(lying));
        if (c.skin != null) store.putComponent(ref, PlayerSkinComponent.getComponentType(), new PlayerSkinComponent(c.skin));
        store.putComponent(ref, Nameplate.getComponentType(), new Nameplate("Corps de " + c.ownerName));
        closeEyes(ref, store);
    }

    /** Yeux fermes (emplacement Face, sinon le client fait cligner les yeux). */
    static void closeEyes(Ref<EntityStore> ref, Store<EntityStore> store) {
        try { AnimationUtils.playAnimation(ref, AnimationSlot.Face, com.eldanior.system.statuts.PoseModels.EYES_CLOSED_SET, true, store); }
        catch (Exception e) { EldaniorLogger.error("[Corps] yeux fermes", e); }
    }

    /** Retire le corps : PNJ, fenetres ouvertes, sauvegarde. Thread du monde. */
    static void discard(Corps c, String why) {
        if (CORPS.remove(c.id) == null) return;
        Ref<EntityStore> ref = c.ref;
        if (ref != null && ref.isValid()) {
            Store<EntityStore> store = ref.getStore();
            List<ContainerWindow> open;
            synchronized (c.windows) { open = new ArrayList<>(c.windows); c.windows.clear(); }
            for (ContainerWindow w : open) {
                try {
                    PlayerRef viewer = w.getPlayerRef();
                    Ref<EntityStore> v = viewer != null ? viewer.getReference() : null;
                    if (v != null && v.isValid()) w.close(v, v.getStore());
                } catch (Exception e) { /* fenetre deja fermee */ }
            }
            store.removeEntity(ref, RemoveReason.REMOVE);
        }
        EldaniorLogger.info("[Corps] corps de " + c.ownerName + " retire (" + why + ")");
        saveLater();
    }

    // ========================================================================================= fouille

    static Corps byEntity(Ref<EntityStore> ref) {
        if (ref == null) return null;
        for (Corps c : CORPS.values()) if (ref.equals(c.ref)) return c;
        return null;
    }

    /** Touche F sur le corps : fenetre de coffre du jeu. Thread du monde. */
    static void open(Corps c, Ref<EntityStore> viewer, Store<EntityStore> store) {
        Player player = store.getComponent(viewer, Player.getComponentType());
        PlayerRef pr = store.getComponent(viewer, PlayerRef.getComponentType());
        if (player == null || pr == null) return;
        if (c.items.isEmpty()) { discard(c, "vide"); return; }
        ContainerWindow window = new ContainerWindow(c.items);
        if (!player.getPageManager().setPageWithWindows(viewer, store, Page.Bench, true, window)) return;
        synchronized (c.windows) { c.windows.add(window); }
        window.registerCloseEvent(e -> { synchronized (c.windows) { c.windows.remove(window); } });
        if (!pr.getUuid().equals(c.owner))
            NotificationHelper.sendNotification(pr, "Vous fouillez le corps de " + c.ownerName + ".");
    }

    // ========================================================================================= entretien

    /** Toutes les 2 s (CorpsSystem) : fin des 30 min, PNJ recree pres d'un joueur, pose couchee tenue. Thread du monde. */
    static void tick(World world) {
        if (CORPS.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (Corps c : new ArrayList<>(CORPS.values())) {
            if (!c.world.equals(world.getName())) continue;
            if (now - c.born >= LIFETIME_MS) { discard(c, "30 minutes"); continue; }
            Ref<EntityStore> ref = c.ref;
            if (ref != null && ref.isValid()) continue;
            c.ref = null;
            if (now >= c.nextTry && playerNear(c.world, c.pos, SPAWN_NEAR)) spawn(c, world);
        }
    }

    private static boolean playerNear(String world, Vector3d at, double range) {
        for (PlayerRef pr : Universe.get().getPlayers()) {
            Ref<EntityStore> r = pr.getReference();
            World w = r != null && r.isValid() ? r.getStore().getExternalData().getWorld() : null;
            Vector3d pos = w != null && w.getName().equals(world)
                    ? com.eldanior.system.config.Player.PlayerPositionTracker.PLAYER_POSITIONS.get(pr.getUuid()) : null;
            if (pos != null && pos.distanceSquared(at) <= range * range) return true;
        }
        return false;
    }

    /** PNJ Eldanior_Corps qui ne correspond a aucun corps connu (double, reste d'une session) : a retirer. */
    static boolean isOrphan(Ref<EntityStore> ref, Store<EntityStore> store) {
        NPCComponent npc = store.getComponent(ref, NPCComponent.getComponentType());
        return npc != null && ROLE.equals(npc.getRoleName()) && byEntity(ref) == null;
    }

    // ========================================================================================= sauvegarde

    public static void init(Path dataDir) {
        file = dataDir.resolve("eldanior_data").resolve("corps.bson");
        load();
    }

    private static void saveLater() {
        if (file == null || saving) return;
        saving = true;
        EldaniorLogger.SCHEDULER.schedule(() -> { saving = false; save(); }, 2, TimeUnit.SECONDS);
    }

    public static synchronized void save() {
        if (file == null) return;
        try {
            BsonArray all = new BsonArray();
            for (Corps c : CORPS.values()) {
                BsonArray items = new BsonArray();
                for (short s = 0; s < c.items.getCapacity(); s++) {
                    ItemStack st = c.items.getItemStack(s);
                    if (!ItemStack.isEmpty(st)) items.add(ItemStack.CODEC.encode(st, new ExtraInfo()));
                }
                all.add(new BsonDocument("Id", new BsonString(c.id.toString()))
                        .append("Owner", new BsonString(c.owner.toString()))
                        .append("OwnerName", new BsonString(c.ownerName))
                        .append("World", new BsonString(c.world))
                        .append("X", new BsonDouble(c.pos.x)).append("Y", new BsonDouble(c.pos.y)).append("Z", new BsonDouble(c.pos.z))
                        .append("Yaw", new BsonDouble(c.yaw))
                        .append("Born", new BsonInt64(c.born))
                        .append("Items", items));
            }
            Files.createDirectories(file.getParent());
            BsonUtil.writeDocument(file, new BsonDocument("Corps", all)).join();
        } catch (Exception e) {
            EldaniorLogger.error("[Corps] sauvegarde", e);
        }
    }

    private static void load() {
        try {
            if (file == null || !Files.exists(file)) return;
            BsonDocument root = BsonUtil.readDocumentNow(file);
            if (root == null || !root.containsKey("Corps")) return;
            long now = System.currentTimeMillis();
            for (BsonValue v : root.getArray("Corps")) {
                BsonDocument d = v.asDocument();
                long born = d.getInt64("Born").getValue();
                if (now - born >= LIFETIME_MS) continue;
                List<ItemStack> stacks = new ArrayList<>();
                for (BsonValue it : d.getArray("Items")) stacks.add(ItemStack.CODEC.decode(it, new ExtraInfo()));
                if (stacks.isEmpty()) continue;
                SimpleItemContainer box = new SimpleItemContainer((short) Math.max(9, Math.min(54, ((stacks.size() + 8) / 9) * 9)));
                for (int i = 0; i < stacks.size() && i < box.getCapacity(); i++) box.setItemStackForSlot((short) i, stacks.get(i));
                Corps c = new Corps(UUID.fromString(d.getString("Id").getValue()), UUID.fromString(d.getString("Owner").getValue()),
                        d.getString("OwnerName").getValue(), d.getString("World").getValue(),
                        new Vector3d(d.getDouble("X").getValue(), d.getDouble("Y").getValue(), d.getDouble("Z").getValue()),
                        (float) d.getDouble("Yaw").getValue(), born, box);
                register(c);
            }
            EldaniorLogger.info("[Corps] " + CORPS.size() + " corps recharge(s)");
        } catch (Exception e) {
            EldaniorLogger.error("[Corps] chargement", e);
        }
    }
}
