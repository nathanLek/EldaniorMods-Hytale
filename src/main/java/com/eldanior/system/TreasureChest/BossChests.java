package com.eldanior.system.TreasureChest;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.PersistenceUtils;
import com.eldanior.system.config.Player.PlayerPositionTracker;
import com.eldanior.system.util.Players;
import com.eldanior.system.util.WorldBlockUtil;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.entities.BlockEntity;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.modules.time.TimeResource;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Coffre des boss (2026-12-14, demande de l'utilisateur : « lorsqu'un boss (monde, zone, donjon) meurt, faire apparaitre un
 * portail ; un coffre sort de ce portail pour se poser au sol ; une fois fouille, le coffre disparait ; utiliser les coffres de
 * donjon en fonction du boss »).
 *
 * Deroulement, sur le thread du monde :
 *  1. le boss tombe : un portail (bloc technique Eldanior_Portail_Butin, scripts/coffres/gen_portail_butin.py) s'ouvre a plat
 *     jusqu'a {@link #PORTAL_H} blocs au-dessus du sol, a l'aplomb de l'endroit ou il est mort (moins haut sous un plafond) ;
 *  2. apres {@link #OPEN_MS}, le coffre (entite-bloc du moteur, le vrai bloc rendu par le client) sort lentement du portail puis
 *     tombe, deplace par le code a chaque pas : il se pose toujours sur la case du sol ;
 *  3. au sol, l'entite est remplacee par le vrai bloc de coffre au tresor (gabarit TreasureChestTemplate, butin du profil de
 *     coffres.json, propre a chaque joueur comme tous les coffres au tresor) ; le portail se referme {@link #LINGER_MS} plus tard ;
 *  4. UN seul coffre, au premier arrive (2026-12-14, precision de l'utilisateur) : le premier joueur qui l'ouvre le prend, les
 *     autres ne peuvent plus l'ouvrir. Le coffre disparait DES QU'IL EST VIDE (2026-12-14, « lorsque le coffre est vide, le faire
 *     despawn ») : la fenetre se ferme seule quand le joueur a tout pris. S'il referme en y laissant des objets, le coffre reste
 *     (il les retrouve en le rouvrant) jusqu'a ce qu'il soit vide ou jusqu'a {@link #LIFETIME_MS}. Les joueurs a
 *     {@link #ELIGIBLE_RANGE} blocs de la mort sont seulement prevenus.
 *
 * Coffre selon le boss : Boss Mondial = Coffre legendaire (legendary) ; boss de donjon (garde par une porte de boss) = Coffre de
 * donjon, profil « Coffre de boss » (donjon_boss) ; boss de zone = Coffre de donjon (donjon) ; boss de faille = Coffre de donjon,
 * un cran au-dessus des coffres de sa faille (F → donjon_tier1 ... C → donjon_tier4, B/A/S → donjon_boss). Mini-Boss : rien.
 *
 * Fichier : eldanior_data/coffres_boss.properties (coffres encore poses, retires apres un redemarrage).
 */
public final class BossChests {

    private BossChests() {}

    public static final String PORTAL_BLOCK = "Eldanior_Portail_Butin";
    /** Hauteur du portail au-dessus de la case du coffre (moins sous un plafond, jamais moins de MIN_H). */
    static final int PORTAL_H = 6, MIN_H = 2;
    /** Le portail s'ouvre avant que le coffre en sorte. */
    static final long OPEN_MS = 1_400;
    /**
     * Animation (refaite le 2026-12-14, « ameliore l'animation d'apparition du coffre ») : le coffre sort lentement du portail
     * (EMERGE_MS, EMERGE_DROP blocs, freinage en fin de sortie) en tournant sur lui-meme, puis tombe (GRAVITY) en laissant une
     * trainee d'etincelles de tresor ; sa rotation (SPIN_TURNS tours) ralentit et s'arrete pile a l'impact, face au sens du bloc
     * pose ; il rebondit une fois (BOUNCE_V) avant de se poser : poussiere, gerbe de pieces, sons d'impact et de couvercle.
     */
    static final long EMERGE_MS = 900;
    static final double EMERGE_DROP = 1.0, GRAVITY = 22.0, BOUNCE_V = 3.2, SPIN_TURNS = 2.0;
    static final long STEP_MS = 50;
    /** Une bouffee de trainee tous les TRAIL_EVERY pas (100 ms). */
    static final int TRAIL_EVERY = 2;
    /** Le portail reste ouvert un instant apres l'atterrissage. */
    static final long LINGER_MS = 2_000;
    /** Lueur du coffre pose (tant que personne ne l'a pris) : relancee a cet intervalle. */
    static final long GLOW_MS = 2_000;
    /** Joueurs qui ont droit au coffre : a cette distance du boss a sa mort. */
    static final double ELIGIBLE_RANGE = 64.0;
    /** Coffre jamais fouille par tous : retire apres ce delai. */
    static final long LIFETIME_MS = 10 * 60_000L;
    static final String FX_LAND = "Gaia_Dust_Burst", FX_COINS = "Block_Break_Treasure";
    /** Particules a duree limitee (scripts/coffres/gen_portail_butin.py). */
    static final String FX_TRAIL = "Eldanior_Butin_Trainee", FX_GLOW = "Eldanior_Butin_Lueur", FX_BURST = "Eldanior_Butin_Eclat";
    static final String SFX_OPEN = "SFX_Portal_Neutral_Open", SFX_CLOSE = "SFX_Portal_Neutral_Teleport_Local",
            SFX_IMPACT = "SFX_Golem_Earth_Slam_Impact", SFX_SETTLE = "SFX_Chest_Wooden_Close", SFX_GONE = "SFX_Chest_Wooden_Open";

    /** Coffre utilise : bloc pose, profil de butin (coffres.json). */
    public record Spec(String block, String table) {}

    public static final Spec WORLD_BOSS = new Spec("ChestTreasureLegendary", "legendary");
    public static final Spec DUNGEON_BOSS = new Spec("ChestTreasureDungeon", "donjon_boss");
    public static final Spec ZONE_BOSS = new Spec("ChestTreasureDungeon", "donjon");

    /** Boss de faille : un cran au-dessus des coffres poses dans la faille de ce rang. */
    public static Spec forRift(String rankLabel) {
        String t = switch (rankLabel == null ? "" : rankLabel.toUpperCase(Locale.ROOT)) {
            case "F" -> "donjon_tier1";
            case "E" -> "donjon_tier2";
            case "D" -> "donjon_tier3";
            case "C" -> "donjon_tier4";
            default -> "donjon_boss";
        };
        return new Spec("ChestTreasureDungeon", t);
    }

    /** Coffre pose et attendu. owner : le premier joueur qui l'a ouvert (null : personne encore). */
    static final class Chest {
        final String world;
        final int x, y, z;
        final long expiresAt;
        volatile UUID owner;
        volatile boolean removing, closing;

        Chest(String world, int x, int y, int z, long expiresAt) {
            this.world = world; this.x = x; this.y = y; this.z = z; this.expiresAt = expiresAt;
        }
    }

    private static final Map<String, Chest> CHESTS = new ConcurrentHashMap<>();
    private static Path file;

    static String key(String world, int x, int y, int z) { return world + "|" + x + "|" + y + "|" + z; }

    public static void init(Path pluginDataDir) {
        file = pluginDataDir.resolve("eldanior_data").resolve("coffres_boss.properties");
        load();
        EldaniorLogger.SCHEDULER.scheduleAtFixedRate(() -> {
            try { sweep(); } catch (Exception e) { EldaniorLogger.error("[CoffreBoss] nettoyage", e); }
        }, 20, 15, TimeUnit.SECONDS);
        EldaniorLogger.SCHEDULER.scheduleAtFixedRate(() -> {
            try { glow(); } catch (Exception e) { EldaniorLogger.error("[CoffreBoss] lueur", e); }
        }, GLOW_MS, GLOW_MS, TimeUnit.MILLISECONDS);
    }

    // =========================================================================================================== mort du boss

    /**
     * Mort d'une entite (DeathXPSystem, AVANT DungeonBosses.killed et WorldBosses.killed qui oublient le boss) : si c'est un Boss
     * Mondial, un boss de donjon ou un boss de zone, son coffre tombe d'un portail. Thread du monde, pendant le tick : tout le
     * travail est differe.
     */
    public static void onDeath(UUID victim, Ref<EntityStore> ref, Store<EntityStore> store) {
        if (victim == null || ref == null || !ref.isValid()) return;
        Spec spec = com.eldanior.system.boards.WorldBosses.isBoss(victim) ? WORLD_BOSS : null;
        if (spec == null) {
            String table = com.eldanior.system.boards.DungeonBosses.chestTable(victim);
            if (table != null) spec = "donjon_boss".equals(table) ? DUNGEON_BOSS : ZONE_BOSS;
        }
        if (spec == null) return;
        TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
        World world = store.getExternalData().getWorld();
        if (t == null || world == null) return;
        spawn(world, new Vector3d(t.getPosition()), spec);
    }

    /** Ouvre le portail au-dessus de pos et y fait tomber le coffre. N'importe quel thread. */
    public static void spawn(World world, Vector3d pos, Spec spec) {
        if (world == null || pos == null || spec == null) return;
        Set<UUID> eligible = ConcurrentHashMap.newKeySet();
        double r2 = ELIGIBLE_RANGE * ELIGIBLE_RANGE;
        for (PlayerRef pr : Players.playersIn(world)) {
            Vector3d at = PlayerPositionTracker.PLAYER_POSITIONS.get(pr.getUuid());
            if (at != null && at.distanceSquared(pos) <= r2) eligible.add(pr.getUuid());
        }
        world.execute(() -> {
            try { open(world, pos, spec, eligible); }
            catch (Exception e) { EldaniorLogger.error("[CoffreBoss] portail", e); }
        });
    }

    private static void open(World world, Vector3d pos, Spec spec, Set<UUID> eligible) {
        int x = (int) Math.floor(pos.x), z = (int) Math.floor(pos.z);
        int gy = ground(world, x, (int) Math.floor(pos.y) + 1, z);
        if (gy == Integer.MIN_VALUE) { EldaniorLogger.info("[CoffreBoss] pas de sol sous " + pos + " : pas de coffre"); return; }
        // un coffre deja pose sur cette case (deux boss tombes au meme endroit) : la case voisine libre
        int[][] around = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};
        boolean found = false;
        for (int[] d : around) {
            int nx = x + d[0], nz = z + d[1], ny = ground(world, nx, gy + 1, nz);
            if (ny == Integer.MIN_VALUE || Math.abs(ny - gy) > 1 || CHESTS.containsKey(key(world.getName(), nx, ny, nz))) continue;
            x = nx; z = nz; gy = ny; found = true;
            break;
        }
        if (!found) return;
        int h = 0;                                                               // hauteur libre au-dessus du coffre
        while (h < PORTAL_H && WorldBlockUtil.isPassable(world, x, gy + h + 1, z)) h++;
        int py = gy + Math.max(1, h);
        boolean portal = h >= MIN_H && isEmpty(world, x, py, z);
        if (portal) WorldBlockUtil.setBlock(world, x, py, z, PORTAL_BLOCK);
        Store<EntityStore> es = world.getEntityStore().getStore();
        Vector3d mouth = new Vector3d(x + 0.5, py + 0.5, z + 0.5);
        fx(FX_BURST, mouth, 1.6f, es);
        sound(SFX_OPEN, mouth, es);
        final int cx = x, cy = gy, cz = z, portalY = py;
        for (UUID u : eligible) {
            PlayerRef pr = Universe.get().getPlayer(u);
            if (pr != null) pr.sendMessage(Message.raw("Un portail s'ouvre : le coffre du boss en tombe.").color("#c9a7ff"));
        }
        EldaniorLogger.SCHEDULER.schedule(() -> world.execute(() -> {
            try { drop(world, spec, cx, cy, cz, portalY, portal, eligible); }
            catch (Exception e) { EldaniorLogger.error("[CoffreBoss] coffre", e); closePortal(world, cx, portalY, cz, portal); }
        }), OPEN_MS, TimeUnit.MILLISECONDS);
    }

    /**
     * Le coffre sort du portail (entite-bloc) et tombe jusqu'a la case du sol, deplace par le code a chaque pas (STEP_MS) :
     * sortie freinee, chute, rebond. Horaire calcule d'avance : la rotation s'arrete pile au premier impact.
     */
    private static void drop(World world, Spec spec, int x, int gy, int z, int portalY, boolean portal, Set<UUID> eligible) {
        Store<EntityStore> store = world.getEntityStore().getStore();
        double startY = portalY + 0.3, endY = gy;
        Ref<EntityStore> ref = null;
        try {
            var holder = BlockEntity.assembleDefaultBlockEntity(store.getResource(TimeResource.getResourceType()), spec.block(),
                    new Vector3d(x + 0.5, startY, z + 0.5));
            ref = store.addEntity(holder, AddReason.SPAWN);
        } catch (Exception e) {
            EldaniorLogger.error("[CoffreBoss] entite-bloc " + spec.block(), e);
        }
        if (ref == null || startY <= endY) { land(world, spec, x, gy, z, portalY, portal, eligible, ref); return; }
        final Ref<EntityStore> falling = ref;
        final double emerge = EMERGE_MS / 1000.0;
        final double drop = Math.min(EMERGE_DROP, startY - endY);                     // sous un plafond bas : sortie plus courte
        final double fall = Math.max(0, startY - drop - endY);                        // hauteur de la chute libre
        final double tFall = Math.sqrt(2 * fall / GRAVITY), tHit = emerge + tFall;     // premier impact
        final double tBounce = 2 * BOUNCE_V / GRAVITY, tEnd = tHit + tBounce;
        final long start = System.currentTimeMillis();
        final java.util.concurrent.ScheduledFuture<?>[] task = new java.util.concurrent.ScheduledFuture<?>[1];
        final int[] step = {0};
        final boolean[] state = {false, false};                                      // [0] pose, [1] impact deja joue
        task[0] = EldaniorLogger.SCHEDULER.scheduleAtFixedRate(() -> world.execute(() -> {
            if (state[0]) return;
            try {
                double t = (System.currentTimeMillis() - start) / 1000.0, y;
                if (t < emerge) {                                                         // il sort du portail, en freinant
                    double p = t / emerge;
                    y = startY - drop * (1 - (1 - p) * (1 - p));
                } else if (t < tHit) {                                                    // chute libre
                    double f = t - emerge;
                    y = startY - drop - 0.5 * GRAVITY * f * f;
                } else {                                                                  // impact puis rebond
                    if (!state[1]) {
                        state[1] = true;
                        Vector3d hit = new Vector3d(x + 0.5, endY + 0.05, z + 0.5);
                        fx(FX_LAND, hit, 1.2f, store);
                        sound(SFX_IMPACT, hit, store);
                    }
                    double b = t - tHit;
                    y = endY + BOUNCE_V * b - 0.5 * GRAVITY * b * b;
                }
                if (t >= tEnd || !falling.isValid()) {
                    state[0] = true;
                    task[0].cancel(false);
                    land(world, spec, x, gy, z, portalY, portal, eligible, falling);
                    return;
                }
                // rotation : SPIN_TURNS tours qui ralentissent jusqu'a l'arret au premier impact (lacet 0 = sens du bloc pose)
                double p = Math.min(1.0, t / tHit);
                float yaw = (float) (SPIN_TURNS * 2 * Math.PI * (1 - p) * (1 - p));
                Vector3d at = new Vector3d(x + 0.5, Math.max(endY, y), z + 0.5);
                hold(falling, at, yaw, store);
                if (t < tHit && step[0]++ % TRAIL_EVERY == 0) fx(FX_TRAIL, new Vector3d(at).add(0, 0.5, 0), 1.0f, store);
            } catch (Exception e) {
                state[0] = true;
                task[0].cancel(false);
                EldaniorLogger.error("[CoffreBoss] chute", e);
                land(world, spec, x, gy, z, portalY, portal, eligible, falling);
            }
        }), STEP_MS, STEP_MS, TimeUnit.MILLISECONDS);
    }

    private static void hold(Ref<EntityStore> ref, Vector3d pos, float yaw, Store<EntityStore> store) {
        TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
        if (t != null) {
            t.setPosition(pos);
            t.setRotation(new com.hypixel.hytale.math.vector.Rotation3f(0f, yaw, 0f));
        }
        Velocity v = store.getComponent(ref, Velocity.getComponentType());
        if (v != null) v.setZero();
    }

    /** Au sol : le vrai coffre au tresor remplace l'entite ; le portail se referme peu apres. */
    private static void land(World world, Spec spec, int x, int gy, int z, int portalY, boolean portal, Set<UUID> eligible,
                             Ref<EntityStore> falling) {
        Store<EntityStore> store = world.getEntityStore().getStore();
        if (falling != null && falling.isValid()) store.removeEntity(falling, RemoveReason.REMOVE);
        int y = gy;
        while (y < gy + 4 && !WorldBlockUtil.isPassable(world, x, y, z)) y++;          // quelque chose s'est pose entre-temps
        WorldBlockUtil.setBlock(world, x, y, z, spec.block());
        var template = world.getChunkStore().getStore().getResource(EldaniorSystem.CHEST_TEMPLATE_TYPE);
        if (template != null) template.saveTemplate(x, y, z, new ArrayList<>(), spec.table());
        CHESTS.put(key(world.getName(), x, y, z), new Chest(world.getName(), x, y, z, System.currentTimeMillis() + LIFETIME_MS));
        save();
        Vector3d on = new Vector3d(x + 0.5, y + 0.4, z + 0.5);
        fx(FX_COINS, on, 1.0f, store);                                               // gerbe de pieces et d'etincelles
        fx(FX_GLOW, new Vector3d(x + 0.5, y, z + 0.5), 1.0f, store);
        sound(SFX_SETTLE, on, store);
        for (UUID u : eligible) {
            PlayerRef pr = Universe.get().getPlayer(u);
            if (pr != null) pr.sendMessage(Message.raw("Le coffre du boss est au sol : il revient au premier qui l'ouvre (F). Vidé, il disparaît.")
                    .color("#f2c45e"));
        }
        EldaniorLogger.info("[CoffreBoss] " + spec.table() + " pose en " + x + " " + y + " " + z + " (" + world.getName() + "), "
                + eligible.size() + " joueur(s)");
        EldaniorLogger.SCHEDULER.schedule(() -> world.execute(() -> closePortal(world, x, portalY, z, portal)), LINGER_MS, TimeUnit.MILLISECONDS);
    }

    private static void closePortal(World world, int x, int y, int z, boolean portal) {
        if (!portal) return;
        BlockType t = WorldBlockUtil.getBlockType(world, x, y, z);
        if (t == null || !PORTAL_BLOCK.equals(t.getId())) return;
        WorldBlockUtil.setBlock(world, x, y, z, "Empty");
        Store<EntityStore> store = world.getEntityStore().getStore();
        Vector3d mouth = new Vector3d(x + 0.5, y + 0.5, z + 0.5);
        fx(FX_BURST, mouth, 1.2f, store);                                            // le portail se referme dans un eclair
        sound(SFX_CLOSE, mouth, store);
    }

    /** Lueur des coffres poses que personne n'a encore pris (joueurs proches seulement, case chargee). */
    private static void glow() {
        for (Chest c : CHESTS.values()) {
            if (c.owner != null || c.removing) continue;
            World w = Universe.get().getWorld(c.world);
            if (w == null || !Players.playerNear(c.world, new Vector3d(c.x, c.y, c.z), 48)) continue;
            w.execute(() -> {
                if (w.getChunkStore().getChunkSectionReferenceAtBlock(c.x, c.y, c.z) == null) return;
                fx(FX_GLOW, new Vector3d(c.x + 0.5, c.y, c.z + 0.5), 1.0f, w.getEntityStore().getStore());
            });
        }
    }

    private static void fx(String id, Vector3d pos, float scale, Store<EntityStore> store) {
        com.eldanior.system.skills.runes.spells.SpellFx.fx(id, pos, scale, store, store);
    }

    private static void sound(String id, Vector3d pos, Store<EntityStore> store) {
        int index = com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent.getAssetMap().getIndex(id);
        if (index < 0) return;
        try {
            com.hypixel.hytale.server.core.universe.world.SoundUtil.playSoundEvent3d(index,
                    com.hypixel.hytale.protocol.SoundCategory.SFX, pos, store);
        } catch (Exception e) {
            EldaniorLogger.error("[CoffreBoss] son " + id, e);
        }
    }

    // =========================================================================================================== fouille

    /** Reponse a une ouverture : pas un coffre de boss, premiere ouverture (le coffre est a lui), le sien, deja pris. */
    public enum Claim { NONE, FIRST, OWNER, TAKEN }

    /**
     * Ouverture (TreasureChestInteractEvent) : le premier joueur qui ouvre le coffre le prend (FIRST), les autres sont refuses
     * (TAKEN). Le butin d'un coffre au tresor est garde par case dans la fiche du joueur, avec un delai de recharge : a FIRST,
     * l'appelant remet cette case a zero (un coffre neuf pose la ou un ancien a deja ete fouille).
     */
    public static synchronized Claim claim(World world, int x, int y, int z, UUID player) {
        Chest c = world != null ? CHESTS.get(key(world.getName(), x, y, z)) : null;
        if (c == null) return Claim.NONE;
        if (player == null || c.removing) return Claim.TAKEN;
        if (c.owner == null) { c.owner = player; return Claim.FIRST; }
        return player.equals(c.owner) ? Claim.OWNER : Claim.TAKEN;
    }

    /**
     * Fenetre ouverte (TreasureContainerMonitoringSystem, a chaque tick, pendant le tick) : coffre de boss vide = sa fenetre se
     * ferme (differe : thread du monde, hors du tick) ; la fermeture le fera disparaitre (onSearched).
     */
    public static void checkEmpty(World world, int x, int y, int z,
                                  com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock container) {
        Chest c = world != null ? CHESTS.get(key(world.getName(), x, y, z)) : null;
        if (c == null || c.closing || container == null || !isEmpty(container.getItemContainer())) return;
        c.closing = true;
        world.execute(() -> {
            try {
                Store<EntityStore> store = world.getEntityStore().getStore();
                for (var w : new ArrayList<>(container.getWindows().values())) {
                    PlayerRef pr = w.getPlayerRef();
                    Ref<EntityStore> r = pr != null ? pr.getReference() : null;
                    if (r != null && r.isValid()) w.close(r, store);
                }
            } catch (Exception e) {
                EldaniorLogger.error("[CoffreBoss] fermeture du coffre vide", e);
            } finally {
                c.closing = false;
            }
        });
    }

    /**
     * Fenetre fermee (TreasureContainerMonitoringSystem, pendant le tick). Rend true si c'est un coffre de boss traite ici (le
     * reste ne doit pas etre garde dans la fiche du joueur), false pour garder les objets laisses (le coffre reste).
     * Vide : il disparait. Non vide : il attend que son preneur revienne le vider.
     */
    public static boolean onSearched(World world, int x, int y, int z, Ref<EntityStore> playerRef, Store<EntityStore> store,
                                     List<ItemStack> leftovers) {
        Chest c = world != null ? CHESTS.get(key(world.getName(), x, y, z)) : null;
        if (c == null) return false;
        UUID u = Players.uuid(playerRef, store);
        if (u == null || !u.equals(c.owner)) return true;                        // pas le sien : il n'a rien vu, rien a garder
        boolean empty = true;
        for (ItemStack st : leftovers) if (st != null && !ItemStack.isEmpty(st)) { empty = false; break; }
        if (!empty) {
            PlayerRef pr = store.getComponent(playerRef, PlayerRef.getComponentType());
            if (pr != null) pr.sendMessage(Message.raw("Le coffre du boss reste là tant qu'il n'est pas vide (10 min au plus).")
                    .color("#f2c45e"));
            return false;
        }
        world.execute(() -> {
            try { remove(c, world); } catch (Exception e) { EldaniorLogger.error("[CoffreBoss] coffre vide", e); }
        });
        return true;
    }

    /** Retire le coffre (thread du monde). false si sa case n'est pas chargee (on reessaiera). */
    private static boolean remove(Chest c, World world) {
        if (world.getChunkStore().getChunkSectionReferenceAtBlock(c.x, c.y, c.z) == null) return false;
        if (CHESTS.remove(key(c.world, c.x, c.y, c.z)) == null) return true;
        BlockType t = WorldBlockUtil.getBlockType(world, c.x, c.y, c.z);
        // un coffre ouvert change d'etat : son id devient « *ChestTreasureDungeon_State_Definitions_CloseWindow » (etoile en
        // tete) ; le test startsWith("ChestTreasure") le ratait et le coffre restait au sol (vu en jeu le 2026-12-14)
        if (t != null && t.getId().contains("ChestTreasure")) WorldBlockUtil.setBlock(world, c.x, c.y, c.z, "Empty");
        var template = world.getChunkStore().getStore().getResource(EldaniorSystem.CHEST_TEMPLATE_TYPE);
        if (template != null) template.removeTemplate(c.x, c.y, c.z);
        Store<EntityStore> store = world.getEntityStore().getStore();
        Vector3d at = new Vector3d(c.x + 0.5, c.y + 0.4, c.z + 0.5);
        fx(FX_BURST, at, 0.9f, store);                                               // il s'efface dans un eclair violet
        fx(FX_LAND, at, 0.7f, store);
        sound(SFX_GONE, at, store);
        save();
        EldaniorLogger.info("[CoffreBoss] coffre retire en " + c.x + " " + c.y + " " + c.z + " (" + c.world + ")");
        return true;
    }

    /** Coffres expires : retires des que leur monde et leur case sont charges. */
    private static void sweep() {
        long now = System.currentTimeMillis();
        for (Chest c : CHESTS.values()) {
            if (now < c.expiresAt || c.removing) continue;
            World w = Universe.get().getWorld(c.world);
            if (w == null) continue;
            c.removing = true;
            w.execute(() -> {
                try { remove(c, w); }
                catch (Exception e) { EldaniorLogger.error("[CoffreBoss] expiration", e); }
                finally { c.removing = false; }
            });
        }
    }

    // =========================================================================================================== fichier

    private static synchronized void save() {
        if (file == null) return;
        try {
            Properties props = new Properties();
            for (Chest c : CHESTS.values()) props.setProperty(key(c.world, c.x, c.y, c.z), String.valueOf(c.expiresAt));
            PersistenceUtils.writeAtomicWithBackup(file, props, "Eldanior - coffres de boss encore poses");
        } catch (Exception e) {
            EldaniorLogger.error("[CoffreBoss] sauvegarde", e);
        }
    }

    /** Apres un redemarrage : le coffre revient au premier qui l'ouvre, ou part a son expiration. */
    private static void load() {
        if (file == null || !Files.exists(file)) return;
        try (InputStream in = Files.newInputStream(file)) {
            Properties props = new Properties();
            props.load(in);
            for (String k : props.stringPropertyNames()) {
                String[] p = k.split("\\|");
                if (p.length != 4) continue;
                try {
                    int x = Integer.parseInt(p[1]), y = Integer.parseInt(p[2]), z = Integer.parseInt(p[3]);
                    CHESTS.put(k, new Chest(p[0], x, y, z, Long.parseLong(props.getProperty(k))));
                } catch (NumberFormatException ignored) { }
            }
            if (!CHESTS.isEmpty()) EldaniorLogger.info("[CoffreBoss] " + CHESTS.size() + " coffre(s) de boss encore pose(s)");
        } catch (Exception e) {
            EldaniorLogger.error("[CoffreBoss] lecture", e);
        }
    }

    // =========================================================================================================== utilitaires

    /** Premiere case traversable au-dessus d'un bloc solide, en descendant depuis y0 (jusqu'a 96 blocs). MIN_VALUE si aucune. */
    private static int ground(World world, int x, int y0, int z) {
        for (int y = y0; y > y0 - 96; y--) {
            BlockType t = WorldBlockUtil.getBlockType(world, x, y, z);
            if (t == null) return Integer.MIN_VALUE;                                         // case non chargee
            if (WorldBlockUtil.isSolid(world, x, y - 1, z) && WorldBlockUtil.isPassable(world, x, y, z)) return y;
        }
        return Integer.MIN_VALUE;
    }

    private static boolean isEmpty(com.hypixel.hytale.server.core.inventory.container.ItemContainer c) {
        if (c == null) return false;
        for (short i = 0; i < c.getCapacity(); i++) if (!ItemStack.isEmpty(c.getItemStack(i))) return false;
        return true;
    }

    private static boolean isEmpty(World world, int x, int y, int z) {
        BlockType t = WorldBlockUtil.getBlockType(world, x, y, z);
        return t != null && (t == BlockType.EMPTY || "Empty".equals(t.getId()));
    }
}
