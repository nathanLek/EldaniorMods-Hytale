package com.eldanior.system.boards;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.PersistenceUtils;
import com.eldanior.system.quest.chapitres.Affiches;
import com.eldanior.system.util.WorldBlockUtil;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.shape.Box;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAttachment;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import org.joml.Vector3i;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import com.eldanior.system.util.Players;

/**
 * Affiches des tableaux sur pieds (2026-12-07, idee de l'utilisateur) : le panneau du bloc est vide, une entite decor y cloue une
 * affiche par quete reellement proposee (quest.chapitres.Affiches : picto du type de quete, cachet de la couleur de la carte),
 * 8 au plus. Les affiches suivent le tableau : une quete prise par tous, une prime reclamee, le tirage de minuit, une quete
 * ajoutee par un admin changent ce qui est cloue (verifie toutes les 5 s).
 *
 * Rendu comme le presentoir : entite jamais sauvegardee (NonSerialized), creee quand un joueur approche, porteur
 * Eldanior_Tableau_Affiches (un cube cache) et attachements Affiche_i / Punaise_i qui portent chacun leur position (le client
 * n'accroche pas un attachement a l'os du meme nom : v1 = affiches au sol).
 * Orientation : lacet du bloc + PI, comme FallingBlock du moteur (un modele de bloc porte par une entite). Assets : scripts/boards/gen_tableau_pied.py.
 *
 * Registre des tableaux (eldanior_data/tableaux_pied.properties, cle BoardQuests.key du bloc de base) : rempli a la pose et a
 * chaque touche d'interaction ; un tableau pose avant cette version apparait des qu'un joueur l'a ouvert une fois.
 */
public final class BoardNotices {

    private BoardNotices() {}

    static final String MODEL_ASSET = "Eldanior_Tableau_Affiches";
    private static final String DIR = "Items/Eldanior/Tableaux/";
    private static final double SHOW_RANGE = 64;

    static final class Board {
        final String world;
        final int x, y, z;
        final BoardType type;
        volatile Ref<EntityStore> entity;
        /** Affiches attendues (orientation + pictos) : l'entite qui ne les montre pas est remplacee. */
        volatile String look = "";

        Board(String world, int x, int y, int z, BoardType type) {
            this.world = world; this.x = x; this.y = y; this.z = z; this.type = type;
        }

        String key() { return BoardQuests.key(world, x, y, z); }

        boolean entityValid() { return entity != null && entity.isValid(); }
    }

    private static final Map<String, Board> BOARDS = new ConcurrentHashMap<>();
    private static Path file;

    static Board find(String key) { return BOARDS.get(key); }

    // ===== Cycle de vie =====

    public static void init(Path pluginDataDir) {
        file = pluginDataDir.resolve("eldanior_data").resolve("tableaux_pied.properties");
        load();
        EldaniorLogger.SCHEDULER.scheduleAtFixedRate(() -> {
            try {
                tick();
            } catch (Exception e) {
                EldaniorLogger.error("[Tableaux] affiches", e);
            }
        }, 8, 5, TimeUnit.SECONDS);
        EldaniorLogger.info("[Tableaux] " + BOARDS.size() + " tableau(x) sur pieds connu(s).");
    }

    /** Tableau pose ou ouvert : le retenir (base = bloc de base). Le bloc peut ne pas etre encore pose : la boucle le verifie. */
    public static void register(String world, Vector3i base, BoardType type) {
        if (type == null || !type.standing()) return;
        String key = BoardQuests.key(world, base.x(), base.y(), base.z());
        Board known = BOARDS.get(key);
        if (known != null && known.type == type) return;
        if (known != null) forget(known);
        BOARDS.put(key, new Board(world, base.x(), base.y(), base.z(), type));
        save();
    }

    private static void tick() {
        Map<String, List<Board>> byWorld = new HashMap<>();
        for (Board b : BOARDS.values()) byWorld.computeIfAbsent(b.world, w -> new ArrayList<>()).add(b);
        byWorld.forEach((name, boards) -> {
            World world = Universe.get().getWorld(name);
            if (world != null) world.execute(() -> boards.forEach(b -> {
                try {
                    refresh(world, b);
                } catch (Exception e) {
                    EldaniorLogger.error("[Tableaux] affiches de " + b.key(), e);
                }
            }));
        });
    }

    /** Thread du monde. Bloc disparu (ou remplace) : oublie ; sinon affiches a jour pres des joueurs. */
    private static void refresh(World world, Board b) {
        if (BOARDS.get(b.key()) != b) return;
        BlockType type = WorldBlockUtil.getBlockType(world, b.x, b.y, b.z);
        if (type == null) return;                                                       // chunk non charge
        if (BoardType.of(type.getId()) != b.type) {
            forget(b);
            return;
        }
        show(world, b);
    }

    private static void forget(Board b) {
        BOARDS.remove(b.key());
        hide(b);
        save();
    }

    // ===== Rendu =====

    private static void hide(Board b) {
        Ref<EntityStore> e = b.entity;
        if (e != null && e.isValid()) e.getStore().removeEntity(e, RemoveReason.REMOVE);
        b.entity = null;
    }

    private static void show(World world, Board b) {
        int rot = WorldBlockUtil.getRotationIndex(world, b.x, b.y, b.z);
        if (rot < 0) return;
        List<Affiches.Notice> notices = Affiches.of(b.type, b.key());
        StringBuilder sb = new StringBuilder().append(rot);
        for (Affiches.Notice n : notices) sb.append('|').append(n.icon()).append('/').append(n.mission());
        String look = sb.toString();
        if (b.entityValid() && look.equals(b.look)) return;
        b.look = look;
        hide(b);
        Vector3d pos = new Vector3d(b.x + 0.5, b.y, b.z + 0.5);
        if (notices.isEmpty() || !Players.playerNear(b.world, pos, SHOW_RANGE)) return;
        RotationTuple tuple = RotationTuple.get(rot);
        Model model = model(notices, tuple);
        if (model == null) return;
        // 2026-12-07 (affiches invisibles en jeu) : une entite qui montre un modele dessine comme un bloc doit etre tournee d'un
        // demi-tour de plus que le bloc, comme le bloc qui tombe du moteur (FallingBlock : lacet du bloc + PI). Sans lui, les
        // affiches regardaient vers l'arriere, cachees dans l'epaisseur du panneau.
        Rotation3f r = new Rotation3f((float) tuple.pitch().getRadians(), (float) (tuple.yaw().getRadians() + Math.PI), (float) tuple.roll().getRadians());
        Store<EntityStore> store = world.getEntityStore().getStore();
        var holder = store.getRegistry().newHolder();
        holder.addComponent(NetworkId.getComponentType(), new NetworkId(store.getExternalData().takeNextNetworkId()));
        holder.addComponent(TransformComponent.getComponentType(), new TransformComponent(pos, r));
        holder.addComponent(ModelComponent.getComponentType(), new ModelComponent(model));
        holder.addComponent(BoardNoticeEntity.type(), new BoardNoticeEntity(b.key(), look));
        holder.ensureComponent(UUIDComponent.getComponentType());
        holder.ensureComponent(store.getRegistry().getNonSerializedComponentType());
        store.addEntity(holder, AddReason.SPAWN);                                       // BoardNoticeEntitySystem renseigne b.entity
        EldaniorLogger.info("[Tableaux] " + notices.size() + " affiche(s) clouee(s) sur " + b.type + " " + b.key());
    }

    /** Porteur et ses attachements : une feuille (picto) et un cachet (couleur) par place occupee. */
    private static Model model(List<Affiches.Notice> notices, RotationTuple tuple) {
        ModelAsset asset = ModelAsset.getAssetMap().getAsset(MODEL_ASSET);
        if (asset == null) {
            EldaniorLogger.error("[Tableaux] modele introuvable " + MODEL_ASSET);
            return null;
        }
        List<ModelAttachment> att = new ArrayList<>();
        for (int i = 0; i < notices.size() && i < Affiches.MAX; i++) {
            Affiches.Notice n = notices.get(i);
            att.add(new ModelAttachment(DIR + "Affiche_" + i + ".blockymodel", DIR + "Affiche_" + n.icon() + "_Texture.png", null, null, 1));
            att.add(new ModelAttachment(DIR + "Punaise_" + i + ".blockymodel", DIR + "Punaise_" + n.mission() + "_Texture.png", null, null, 1));
        }
        Model m = Model.createUnitScaleModel(asset);
        return new Model(m.getModelAssetId(), 1, m.getRandomAttachmentIds(), att.toArray(new ModelAttachment[0]), box(tuple), m.getModel(), m.getTexture(),
                m.getGradientSet(), m.getGradientId(), m.getEyeHeight(), m.getCrouchOffset(), m.getSittingOffset(), m.getSleepingOffset(),
                m.getAnimationSetMap(), m.getCamera(), m.getLight(), m.getParticles(), m.getTrails(), m.getBlockCollisionEffects(), m.getPhysicsValues(),
                m.getDetailBoxes(), m.getPhobia(), m.getPhobiaModelAssetId());
    }

    /**
     * Boite de l'entite : fine et cachee dans l'epaisseur du panneau (la visee touche le bloc, pas l'entite), mais large de pres
     * de 3 blocs pour que le tri LOD du serveur ne cache pas les affiches de loin ; tournee comme le bloc.
     */
    private static Box box(RotationTuple tuple) {
        double minX = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (double cx : new double[]{-1.4, 1.4}) for (double cz : new double[]{-0.06, -0.02}) {
            Vector3d v = tuple.rotatedVector(new Vector3d(cx, 0, cz));
            minX = Math.min(minX, v.x); maxX = Math.max(maxX, v.x);
            minZ = Math.min(minZ, v.z); maxZ = Math.max(maxZ, v.z);
        }
        return new Box(minX, 0.4, minZ, maxX, 2.6, maxZ);
    }

    // ===== Sauvegarde =====

    private static void load() {
        if (!Files.exists(file)) return;
        try (InputStream in = Files.newInputStream(file)) {
            Properties p = new Properties();
            p.load(in);
            for (String k : p.stringPropertyNames()) {
                if (!BoardQuests.isBoard(k)) continue;
                String[] s = k.substring(BoardQuests.PREFIX.length()).split(":");
                if (s.length < 4) continue;
                BoardType type;
                try {
                    type = BoardType.valueOf(p.getProperty(k));
                } catch (IllegalArgumentException e) {
                    continue;
                }
                int n = s.length;                                                       // le nom du monde peut contenir « : »
                String world = String.join(":", java.util.Arrays.copyOf(s, n - 3));
                BOARDS.put(k, new Board(world, Integer.parseInt(s[n - 3]), Integer.parseInt(s[n - 2]), Integer.parseInt(s[n - 1]), type));
            }
        } catch (Exception e) {
            EldaniorLogger.error("[Tableaux] chargement des tableaux sur pieds", e);
        }
    }

    private static void save() {
        if (file == null) return;
        Properties p = new Properties();
        BOARDS.forEach((k, b) -> p.setProperty(k, b.type.name()));
        EldaniorLogger.SCHEDULER.execute(() -> {
            try {
                Files.createDirectories(file.getParent());
                PersistenceUtils.writeAtomicWithBackup(file, p, "Eldanior - tableaux sur pieds");
            } catch (Exception e) {
                EldaniorLogger.error("[Tableaux] sauvegarde des tableaux sur pieds", e);
            }
        });
    }
}
