package com.eldanior.system.hud;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.configs.Mobs.MobLevelData;
import com.eldanior.system.guards.FakePlayers;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.math.shape.Box;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.TargetUtil;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cadre de la cible en haut de l'ecran (2026-12-01, d'apres la capture de reference) : Hud/TargetHud.ui, genere par
 * scripts/system/gen_target_hud.py. Miroir du profil : medaillon a droite (tete du joueur vise par PlayerPortrait, embleme
 * pour un monstre), losange du niveau, nom, embleme de classe, vie et mana. Monstre : sa tete (objet cache
 * Eldanior_MobHead_&lt;modele>, 2026-12-06), sinon l'embleme.
 *
 * Cible = la creature (joueur, joueur fictif ou monstre) que croise le regard a moins de RANGE blocs,
 * sans bloc devant ; elle reste affichee STICKY_MS apres qu'on a detourne les yeux (le temps d'un combat), tant qu'elle
 * vit et reste a moins de KEEP blocs. 2026-12-08 : plus de villageois ni de PNJ paisibles (demande de l'utilisateur) :
 * un PNJ n'est une cible que s'il est un monstre ({@link #isMonster}). Joueur sous Sans Visage (apparence de creature) : « ??? » et embleme de monstre.
 *
 * Nom d'un monstre : titre du mod (MobXP), sinon nom traduit de son role dans la langue du joueur, sinon l'identifiant.
 * Couleur d'un monstre selon l'ecart de niveau : vert (bien plus faible), blanc, orange (+3), rouge (+7).
 * {@link UpdateSystem} pose le HUD sur chaque joueur, toutes les ~0,2 s, et ne renvoie que ce qui a change.
 */
public class TargetHud extends CustomUIHud {

    public static final String KEY = "target_hud";
    static final double RANGE = 24, KEEP = 40;
    static final long STICKY_MS = 6000;

    private String state = "";
    /** Joueur dont la tete est dans le medaillon ("" = aucune). */
    private String portraitOf = "";
    private Ref<EntityStore> target;
    private long seenAt;

    public TargetHud(PlayerRef playerRef) {
        super(playerRef, KEY);
    }

    @Override
    protected void build(UICommandBuilder ui) {
        ui.append("Hud/TargetHud.ui");
        state = "";
        portraitOf = "";
    }

    /** Ce que montre le cadre. */
    private record View(String name, String color, int level, String classIcon, boolean mob, String portrait,
                        String head, float hp, float mana, boolean hasMana) {}

    UICommandBuilder render(Ref<EntityStore> me, Store<EntityStore> store, PlayerRef pr, PlayerLevelData md) {
        long now = System.currentTimeMillis();
        Ref<EntityStore> seen = lookedAt(me, store);
        if (seen != null) { target = seen; seenAt = now; }
        else if (target != null && (now - seenAt > STICKY_MS || !alive(target, store) || dist(me, target, store) > KEEP)) target = null;
        View v = target != null ? view(target, store, pr, md) : null;
        if (v == null) target = null;

        String key = v == null ? "-" : v.toString();
        if (key.equals(state)) return null;
        state = key;
        UICommandBuilder ui = new UICommandBuilder();
        ui.set("#TgRoot.Visible", v != null);
        if (v == null) return ui;

        String wanted = v.portrait() != null && ProfileHud.portraitEnabled() ? v.portrait() : "";
        if (!wanted.equals(portraitOf)) {
            ui.clear("#TgPortraitSlot");
            if (!wanted.isEmpty())
                ui.appendInline("#TgPortraitSlot", "PlayerPortrait #TgPortrait { Anchor: (Left: 0, Top: 0, Width: 60, Height: 60); "
                        + "PlayerUuid: \"" + wanted + "\"; }");
            portraitOf = wanted;
        }
        ui.set("#TgHead.Visible", v.head() != null);                                  // tete du monstre (2026-12-06)
        if (v.head() != null) ui.set("#TgHead.ItemId", v.head());
        ui.set("#TgMob.Visible", v.mob() && v.head() == null);
        String fallback = !v.mob() && wanted.isEmpty() ? v.classIcon() : null;      // fictif, ou portrait coupe
        ui.set("#TgIcon.Visible", fallback != null);
        if (fallback != null) ui.set("#TgIcon.ItemId", fallback);
        ui.set("#TgName.Text", v.name());
        ui.set("#TgName.Style.TextColor", v.color());
        ui.set("#TgClass.Visible", !v.mob() && v.classIcon() != null);
        if (!v.mob() && v.classIcon() != null) ui.set("#TgClass.ItemId", v.classIcon());
        ui.set("#TgLevel.Text", v.level() > 0 ? String.valueOf(v.level()) : "?");
        ui.set("#TgHp.Value", v.hp());
        ui.set("#TgManaBox.Visible", v.hasMana());
        if (v.hasMana()) ui.set("#TgMana.Value", v.mana());
        return ui;
    }

    // ===================================================================== contenu

    private static View view(Ref<EntityStore> e, Store<EntityStore> store, PlayerRef viewer, PlayerLevelData md) {
        if (!e.isValid()) return null;
        EntityStatMap stats = store.getComponent(e, EntityStatsModule.get().getEntityStatMapComponentType());
        float hp = ratio(stats, true), mana = ratio(stats, false);
        boolean hasMana = stats != null && stats.get(DefaultEntityStatTypes.getMana()) != null
                && stats.get(DefaultEntityStatTypes.getMana()).getMax() > 0;
        hp = Math.round(hp * 100) / 100f;                       // arrondi : moins de renvois
        mana = Math.round(mana * 100) / 100f;

        Player p = store.getComponent(e, Player.getComponentType());
        PlayerRef tpr = p != null ? store.getComponent(e, PlayerRef.getComponentType()) : null;
        if (tpr != null) {
            UUID u = tpr.getUuid();
            PlayerLevelData d = store.getComponent(e, EldaniorSystem.get().getPlayerLevelDataType());
            String masked = com.eldanior.system.skills.runes.spells.SansVisage.nameplate(u);
            if (masked != null)                                                    // apparence de creature, sans nom
                return new View("???", "#d8dce6", 0, null, true, null, headOf(e, store), hp, mana, hasMana);
            String alias = d != null ? com.eldanior.system.classes.observateur.ObservateurManager.alias(u, d) : null;
            String name = alias != null ? alias : tpr.getUsername();
            var cls = d != null ? com.eldanior.system.skills.runes.spells.SansVisage.shownClass(u, d) : null;
            if (cls == null && d != null) cls = com.eldanior.system.classes.ClassManager.get(d.getPlayerClassId());
            String color = d != null && d.isPK() && alias == null ? "#ff6b5e" : "#f2c45e";
            return new View(name, color, d != null ? d.getLevel() : 0, ProfileHud.classIcon(cls), false, u.toString(),
                    null, hp, mana, hasMana);
        }

        UUIDComponent uc = store.getComponent(e, UUIDComponent.getComponentType());
        if (uc != null && FakePlayers.isFake(uc.getUuid())) {
            UUID u = uc.getUuid();
            return new View(FakePlayers.pseudoOf(u), "#f2c45e", FakePlayers.level(u), ProfileHud.classIcon(null), false, null,
                    null, hp, mana, hasMana);
        }

        NPCComponent npc = store.getComponent(e, NPCComponent.getComponentType());
        if (npc == null || !isMonster(e, npc, store)) return null;
        MobLevelData ml = store.getComponent(e, EldaniorSystem.get().getMobLevelDataType());
        int level = ml != null && ml.isStatsApplied() ? ml.getLevel() : 0;
        return new View(mobName(npc, viewer), level > 0 && md != null ? difficulty(md.getLevel(), level) : "#e6e9ef", level,
                null, true, null, headOf(e, store), hp, mana, hasMana);
    }

    /**
     * Monstre : PNJ hostile aux joueurs par defaut ou hors-la-loi (bandits), comme DetectionSystem ; villageois, gardes,
     * marchands, aventuriers, animaux paisibles, familiers et invocations n'en sont pas.
     */
    static boolean isMonster(Ref<EntityStore> e, NPCComponent npc, Store<EntityStore> store) {
        String type = npc.getNPCTypeId();
        if (type != null && (type.startsWith("Eldanior_Familier_")
                || com.eldanior.system.skills.runes.spells.RuneSpellRuntime.isSummonRole(type))) return false;
        if (com.eldanior.system.guards.GuardType.isOutlaw(npc.getRoleName())) return true;
        var ws = com.hypixel.hytale.server.npc.role.support.WorldSupport.get(e, store);
        return ws != null && ws.getDefaultPlayerAttitude() == com.hypixel.hytale.server.core.asset.type.attitude.Attitude.HOSTILE;
    }

    private static final Map<String, String> HEADS = new ConcurrentHashMap<>();

    /**
     * Tete d'une creature : objet cache Eldanior_MobHead_&lt;id du ModelAsset> (scripts/system/gen_tetes_monstres.py, decoupe
     * dans le portrait officiel du modele), null s'il n'existe pas (modele sans portrait : embleme de monstre).
     */
    static String headOf(Ref<EntityStore> e, Store<EntityStore> store) {
        ModelComponent mc = store.getComponent(e, ModelComponent.getComponentType());
        String model = mc != null && mc.getModel() != null ? mc.getModel().getModelAssetId() : null;
        if (model == null || model.isEmpty()) return null;
        String id = HEADS.computeIfAbsent(model, m -> {
            String item = "Eldanior_MobHead_" + m;
            return com.hypixel.hytale.server.core.asset.type.item.config.Item.getAssetMap().getAsset(item) != null ? item : "";
        });
        return id.isEmpty() ? null : id;
    }

    private static float ratio(EntityStatMap stats, boolean health) {
        if (stats == null) return 0f;
        var v = stats.get(health ? DefaultEntityStatTypes.getHealth() : DefaultEntityStatTypes.getMana());
        if (v == null || v.getMax() <= 0) return 0f;
        return Math.max(0f, Math.min(1f, v.get() / v.getMax()));
    }

    private static String difficulty(int mine, int theirs) {
        int gap = theirs - mine;
        if (gap >= 7) return "#ff5a4e";
        if (gap >= 3) return "#ffa64d";
        if (gap <= -8) return "#7fdc8a";
        return "#eef1f6";
    }

    private static final Map<String, String> NAMES = new ConcurrentHashMap<>();

    /** Nom affiche d'un monstre ou d'un PNJ (mis en cache par langue et role). */
    private static String mobName(NPCComponent npc, PlayerRef viewer) {
        String id = npc.getNPCTypeId() != null ? npc.getNPCTypeId() : npc.getRoleName();
        if (id == null) return "Créature";
        String lang = viewer != null && viewer.getLanguage() != null ? viewer.getLanguage() : "fr-FR";
        return NAMES.computeIfAbsent(lang + "|" + id, _ -> {
            try {
                String title = com.eldanior.system.config.configs.MobXP.getMobDataForId(id).getCustomTitle();
                if (title != null && !title.isBlank()) return title;
            } catch (Exception ignored) { }
            try {
                String key = npc.getRole() != null ? npc.getRole().getNameTranslationKey() : null;
                if (key != null && !key.isEmpty()) {
                    var i18n = com.hypixel.hytale.server.core.modules.i18n.I18nModule.get();
                    for (String l : new String[]{lang, "en-US"}) {
                        String n = i18n.getMessage(l, key);
                        if (n != null && !n.isEmpty() && !n.equals(key)) return n;
                    }
                }
            } catch (Exception ignored) { }
            return id.replace('_', ' ');
        });
    }

    // ===================================================================== visee

    private static boolean alive(Ref<EntityStore> e, Store<EntityStore> store) {
        // cible gardee d'un autre monde (joueur passe en donjon) : « Incorrect store for entity reference » (2026-12-26)
        if (e == null || !e.isValid() || e.getStore() != store) return false;
        EntityStatMap stats = store.getComponent(e, EntityStatsModule.get().getEntityStatMapComponentType());
        var h = stats != null ? stats.get(DefaultEntityStatTypes.getHealth()) : null;
        return h != null && h.get() > 0;
    }

    private static double dist(Ref<EntityStore> a, Ref<EntityStore> b, Store<EntityStore> store) {
        TransformComponent ta = store.getComponent(a, TransformComponent.getComponentType());
        TransformComponent tb = b.isValid() ? store.getComponent(b, TransformComponent.getComponentType()) : null;
        return ta == null || tb == null ? Double.MAX_VALUE : ta.getPosition().distance(tb.getPosition());
    }

    /** Creature vivante (joueur, fictif ou monstre) que croise le regard, a moins de RANGE blocs, sans bloc plus pres. */
    private static Ref<EntityStore> lookedAt(Ref<EntityStore> me, Store<EntityStore> store) {
        TransformComponent t = store.getComponent(me, TransformComponent.getComponentType());
        HeadRotation head = store.getComponent(me, HeadRotation.getComponentType());
        if (t == null || head == null) return null;
        ModelComponent mc = store.getComponent(me, ModelComponent.getComponentType());
        float eyeH = mc != null && mc.getModel() != null ? mc.getModel().getEyeHeight() : 1.6f;
        Vector3d eye = new Vector3d(t.getPosition()).add(0, eyeH > 0 ? eyeH : 1.6, 0);
        Vector3d dir = new Vector3d(head.getDirection()).normalize();
        Ref<EntityStore> best = null;
        double bestT = Double.MAX_VALUE;
        for (Ref<EntityStore> e : new ArrayList<>(TargetUtil.getAllEntitiesInSphere(eye, RANGE + 2, store))) {
            if (e == null || !e.isValid() || e.equals(me)) continue;
            if (store.getComponent(e, Player.getComponentType()) == null) {
                NPCComponent n = store.getComponent(e, NPCComponent.getComponentType());
                if (n == null) continue;
                UUIDComponent uc = store.getComponent(e, UUIDComponent.getComponentType());
                if (!(uc != null && FakePlayers.isFake(uc.getUuid())) && !isMonster(e, n, store)) continue;   // villageois : transparent
            }
            if (!alive(e, store)) continue;
            TransformComponent et = store.getComponent(e, TransformComponent.getComponentType());
            ModelComponent em = store.getComponent(e, ModelComponent.getComponentType());
            Box box = em != null && em.getModel() != null ? em.getModel().getBoundingBox() : null;
            if (et == null || box == null) continue;
            Vector3d p = et.getPosition();
            double hit = ray(eye, dir, p.x + box.getMin().x - 0.15, p.y + box.getMin().y, p.z + box.getMin().z - 0.15,
                    p.x + box.getMax().x + 0.15, p.y + box.getMax().y + 0.1, p.z + box.getMax().z + 0.15);
            if (hit >= 0 && hit <= RANGE && hit < bestT) { bestT = hit; best = e; }
        }
        if (best == null) return null;
        return TargetUtil.getTargetBlock(me, bestT, store) == null ? best : null;     // un bloc devant : rien
    }

    /** Distance d'entree du rayon dans la boite (methode des plans), -1 s'il la manque. */
    private static double ray(Vector3d o, Vector3d d, double x0, double y0, double z0, double x1, double y1, double z1) {
        double tmin = 0, tmax = Double.MAX_VALUE;
        double[] os = {o.x, o.y, o.z}, ds = {d.x, d.y, d.z}, lo = {x0, y0, z0}, hi = {x1, y1, z1};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(ds[i]) < 1e-9) {
                if (os[i] < lo[i] || os[i] > hi[i]) return -1;
                continue;
            }
            double a = (lo[i] - os[i]) / ds[i], b = (hi[i] - os[i]) / ds[i];
            if (a > b) { double s = a; a = b; b = s; }
            tmin = Math.max(tmin, a);
            tmax = Math.min(tmax, b);
            if (tmin > tmax) return -1;
        }
        return tmin;
    }

    // ===================================================================== pose et mise a jour

    /** Pose le cadre sur chaque joueur et le tient a jour (toutes les ~0,2 s, seulement s'il a change). */
    public static class UpdateSystem extends EntityTickingSystem<EntityStore> {
        private final com.eldanior.system.util.TickGate gate = new com.eldanior.system.util.TickGate(6);   // par joueur (2026-12-15)

        @Override
        public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                         @Nonnull CommandBuffer<EntityStore> cb) {
            if (!gate.due(chunk.getReferenceTo(index))) return;
            try {
                Ref<EntityStore> ref = chunk.getReferenceTo(index);
                if (!ref.isValid()) return;
                Player player = store.getComponent(ref, Player.getComponentType());
                PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
                if (player == null || pr == null) return;
                if (com.eldanior.system.accueil.Intro.suppressHud(player, pr, KEY)) return;                   // accueil : HUD vide (2026-12-03)
                PlayerLevelData md = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
                var huds = player.getHudManager();
                TargetHud hud;
                if (huds.getCustomHud(KEY) instanceof TargetHud h) hud = h;
                else {
                    hud = new TargetHud(pr);
                    huds.addCustomHud(pr, hud);
                }
                UICommandBuilder ui = hud.render(ref, store, pr, md);
                if (ui != null) hud.update(false, ui);
            } catch (Exception e) {
                EldaniorLogger.error("[TargetHud]", e);
            }
        }

        @Nonnull
        @Override
        public Query<EntityStore> getQuery() {
            return Player.getComponentType();
        }
    }
}
