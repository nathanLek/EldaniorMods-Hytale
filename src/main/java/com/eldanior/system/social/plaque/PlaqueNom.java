package com.eldanior.system.social.plaque;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.configs.Rarity;
import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.shape.Box;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAttachment;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plaque de nom 3D (2026-12-07, d'apres la capture d'un serveur de reference) : au-dessus d'un joueur ou d'un aventurier,
 * l'embleme de sa classe de base (+ l'ecu a la couronne s'il est noble), « [Guilde] Pseudo » (deux couleurs), puis « &lt;Titre> »
 * dans la couleur de sa rarete. Le proprietaire ne voit pas sa propre plaque (PlaqueHideOwn). Le Nameplate du jeu ne sait afficher qu'un texte blanc d'une ligne : la plaque est une entite
 * decor dont le modele est fait d'attachements (une lettre = un emplacement + la texture de la lettre), qui suit sa cible
 * (PlaqueSystem). Assets : scripts/social/gen_plaque_nom.py (memes constantes : MAX, CHARSET, dossiers de couleurs).
 *
 * Appels hors d'un tick de systeme (commandBuffer.run, world.execute) : show() cree, modifie ou retire des entites.
 */
public final class PlaqueNom {

    private PlaqueNom() {}

    private static final String DIR = "NPC/Eldanior/Plaque/";
    private static final String MODEL_ASSET = "Eldanior_Plaque_Nom";
    private static final int MAX = 40;
    /** Caracteres dessines (= CHARSET de gen_plaque_nom.py) ; les autres deviennent « ? ». */
    private static final String CHARSET;
    static {
        StringBuilder sb = new StringBuilder();
        for (char c = 33; c < 127; c++) sb.append(c);
        CHARSET = sb.append("àâäçéèêëîïôöùûüÿœæÀÂÄÇÉÈÊËÎÏÔÖÙÛÜŸŒÆ’«»·—…ūŪōŌāĀīĪ").toString();
    }

    // ===================== REGLAGES (/es plaque) =====================

    private static volatile boolean enabled = true;
    private static volatile float lift = 0f;        // blocs ajoutes a la hauteur de la plaque
    private static volatile float scale = 1f;       // taille de toute la plaque
    private static volatile int version;            // change a chaque reglage : les plaques sont refaites

    public static boolean enabled() { return enabled; }
    static float lift() { return lift; }

    public static void setEnabled(boolean on) {
        enabled = on;
        if (!on) hideAll();
    }

    public static void setLift(float blocks) { lift = blocks; }

    public static void setScale(float s) {
        scale = Math.max(0.3f, Math.min(3f, s));
        version++;
    }

    // ===================== CONTENU =====================

    public enum Couleur {
        NOM("Nom"), GUILDE("Guilde"), COMMUN("Commun"), RARE("Rare"), EPIQUE("Epique"), UNIQUE("Unique"),
        LEGENDAIRE("Legendaire"), DIVIN("Divin"), METIER("Metier");

        final String dir;

        Couleur(String dir) { this.dir = dir; }

        /** Couleur d'un titre : celle de sa rarete (memes teintes que l'onglet Titres). */
        public static Couleur of(Rarity r) {
            if (r == null) return COMMUN;
            return switch (r) {
                case COMMON -> COMMUN;
                case RARE -> RARE;
                case EPIC -> EPIQUE;
                case UNIQUE -> UNIQUE;
                case LEGENDARY -> LEGENDAIRE;
                case DIVINE -> DIVIN;
            };
        }
    }

    /** Un morceau de ligne dans une couleur. */
    public record Seg(String text, Couleur color) {}

    /** Ligne du nom : « [Guilde] Pseudo » (guilde devant, seulement s'il y en a une). */
    public static List<Seg> nameLine(String name, String guild) {
        List<Seg> line = new ArrayList<>();
        if (guild != null && !guild.isBlank()) line.add(new Seg("[" + guild + "] ", Couleur.GUILDE));
        line.add(new Seg(name, Couleur.NOM));
        return line;
    }

    /** Ligne du titre : « &lt;Titre> » dans la couleur de sa rarete ; null sans titre. */
    public static List<Seg> titleLine(String title, Rarity rarity) {
        if (title == null || title.isBlank()) return null;
        return List.of(new Seg("<" + title + ">", Couleur.of(rarity)));
    }

    /** Ligne du metier d'un PNJ : « &lt;Forgeron> » (2026-12-08, guards/NpcNameplate) ; null sans metier. */
    public static List<Seg> metierLine(String metier) {
        if (metier == null || metier.isBlank()) return null;
        return List.of(new Seg("<" + metier + ">", Couleur.METIER));
    }

    /**
     * Ce que montre la plaque. name : ligne du nom (nameLine : « [Guilde] Pseudo ») ; title : ligne du titre (null ou vide : aucune) ;
     * emblems : noms d'emblemes dans l'ordre, 0 a 3 parmi Guerrier, Mage, Archer, Assassin, Marchand, Noble (joueurs) et
     * Pnj_Bourse, Pnj_Quete, Pnj_Banque, Pnj_Sceau, Pnj_Atelier, Pnj_Guilde, Pnj_Duel, Pnj_Guide, Pnj_Discuter (PNJ).
     */
    public record Spec(List<Seg> name, List<Seg> title, List<String> emblems) {
        String key() {
            StringBuilder sb = new StringBuilder();
            for (Seg s : name) sb.append(s.color()).append(':').append(s.text()).append('|');
            sb.append('/');
            if (title != null) for (Seg s : title) sb.append(s.color()).append(':').append(s.text()).append('|');
            sb.append('/').append(emblems).append('/').append(version);
            return sb.toString();
        }
    }

    // ===================== PLAQUES =====================

    private static final class Plate {
        volatile Ref<EntityStore> ref;
        volatile String key;
    }

    private static final Map<UUID, Plate> PLATES = new ConcurrentHashMap<>();
    /** cible -> sa plaque, pour la cacher a son proprietaire (PlaqueHideOwn). */
    private static final Map<Ref<EntityStore>, Ref<EntityStore>> BY_TARGET = new ConcurrentHashMap<>();

    static boolean hasPlates() { return !BY_TARGET.isEmpty(); }

    /**
     * Plaques vues par certains joueurs seulement (2026-12-08 : « ! » des PNJ selon les quetes de chacun) : proprietaire de la
     * plaque -> qui la voit (UUID du joueur). Les autres ne la recoivent pas (PlaqueHideOwn la retire de leur liste).
     */
    private static final Map<UUID, java.util.function.Predicate<UUID>> FILTERS = new ConcurrentHashMap<>();

    /** Reserve la plaque de ce proprietaire aux joueurs que who accepte ; null : visible de tous. */
    public static void visibleTo(UUID owner, java.util.function.Predicate<UUID> who) {
        if (owner == null) return;
        if (who == null) FILTERS.remove(owner); else FILTERS.put(owner, who);
    }

    static boolean hasFilters() { return !FILTERS.isEmpty(); }

    /** Qui voit la plaque de ce proprietaire (null : tout le monde). */
    static java.util.function.Predicate<UUID> filterOf(UUID owner) { return owner != null ? FILTERS.get(owner) : null; }

    /** La plaque connue de ce proprietaire est bien celle-ci (sinon : doublon a retirer). */
    static boolean isCurrent(UUID owner, Ref<EntityStore> plate) {
        Plate p = owner != null ? PLATES.get(owner) : null;
        return p != null && plate.equals(p.ref);
    }

    static void forget(UUID owner, Ref<EntityStore> plate) {
        if (owner == null) return;
        PLATES.computeIfPresent(owner, (k, p) -> plate.equals(p.ref) ? null : p);
        BY_TARGET.values().remove(plate);
    }

    /**
     * Pose, met a jour ou retire (spec null, ou plaques coupees) la plaque de cette cible. Hors d'un tick de systeme.
     */
    public static void show(Ref<EntityStore> target, UUID owner, Spec spec, Store<EntityStore> store) {
        if (owner == null || target == null || !target.isValid()) return;
        Plate p = PLATES.get(owner);
        if (spec == null || !enabled) {
            if (p != null) remove(owner, p);
            return;
        }
        try {
            String key = spec.key();
            boolean alive = p != null && p.ref != null && p.ref.isValid() && p.ref.getStore() == store;
            if (alive && key.equals(p.key)) return;
            Model model = model(spec);
            if (model == null) return;
            if (alive) {                                                                // meme monde : nouveau modele
                store.putComponent(p.ref, ModelComponent.getComponentType(), new ModelComponent(model));
                p.key = key;
                return;
            }
            if (p != null) remove(owner, p);                                            // autre monde, ou plaque perdue
            TransformComponent tt = store.getComponent(target, TransformComponent.getComponentType());
            if (tt == null) return;
            Vector3d pos = new Vector3d(tt.getPosition());
            pos.y += lift;
            var holder = store.getRegistry().newHolder();
            holder.addComponent(NetworkId.getComponentType(), new NetworkId(store.getExternalData().takeNextNetworkId()));
            holder.addComponent(TransformComponent.getComponentType(), new TransformComponent(pos, new Rotation3f(0f, tt.getRotation().yaw(), 0f)));
            holder.addComponent(ModelComponent.getComponentType(), new ModelComponent(model));
            holder.addComponent(PlaqueEntity.type(), new PlaqueEntity(target, owner));
            holder.ensureComponent(UUIDComponent.getComponentType());
            holder.ensureComponent(store.getRegistry().getNonSerializedComponentType());
            Plate np = new Plate();
            np.key = key;
            PLATES.put(owner, np);
            np.ref = store.addEntity(holder, AddReason.SPAWN);
            if (np.ref != null) BY_TARGET.put(target, np.ref);
        } catch (Exception e) {
            EldaniorLogger.error("[Plaque] plaque de " + owner, e);
        }
    }

    private static void remove(UUID owner, Plate p) {
        PLATES.remove(owner, p);
        FILTERS.remove(owner);
        Ref<EntityStore> r = p.ref;
        if (r != null) BY_TARGET.values().remove(r);
        if (r != null && r.isValid()) r.getStore().removeEntity(r, RemoveReason.REMOVE);
    }

    /** Toutes les plaques, chacune sur le fil de son monde. */
    private static void hideAll() {
        for (Map.Entry<UUID, Plate> e : PLATES.entrySet()) {
            Ref<EntityStore> r = e.getValue().ref;
            PLATES.remove(e.getKey(), e.getValue());
            if (r != null) BY_TARGET.values().remove(r);
            if (r == null || !r.isValid()) continue;
            World w = r.getStore().getExternalData().getWorld();
            if (w != null) w.execute(() -> { if (r.isValid()) r.getStore().removeEntity(r, RemoveReason.REMOVE); });
        }
    }

    // ===================== MODELE =====================

    private static Model model(Spec spec) {
        ModelAsset asset = ModelAsset.getAssetMap().getAsset(MODEL_ASSET);
        if (asset == null) {
            EldaniorLogger.error("[Plaque] modele introuvable " + MODEL_ASSET);
            return null;
        }
        List<ModelAttachment> att = new ArrayList<>();
        boolean titled = spec.title() != null && !text(spec.title()).isBlank();
        int nameRow = titled ? 1 : 0;
        line(att, spec.name(), nameRow);
        if (titled) line(att, spec.title(), 0);
        List<String> em = spec.emblems();
        if (em != null && em.size() == 1) {
            att.add(emblem(nameRow, "C", em.get(0)));
        } else if (em != null && em.size() == 2) {
            att.add(emblem(nameRow, "G", em.get(0)));
            att.add(emblem(nameRow, "D", em.get(1)));
        } else if (em != null && em.size() >= 3) {                                    // icones de service des PNJ
            att.add(emblem(nameRow, "L", em.get(0)));
            att.add(emblem(nameRow, "C", em.get(1)));
            att.add(emblem(nameRow, "R", em.get(2)));
        }
        Model m = Model.createUnitScaleModel(asset);
        // Boite : tres large (le tri LOD du serveur cache les petites entites de loin), mais fine et au-dessus de la tete
        // pour ne pas gener la visee (un rayon qui monte vers un bloc ne la traverse presque jamais).
        Box box = new Box(-1.2, 2.9, -0.01, 1.2, 2.91, 0.01);
        return new Model(m.getModelAssetId(), scale, m.getRandomAttachmentIds(), att.toArray(new ModelAttachment[0]), box,
                m.getModel(), m.getTexture(), m.getGradientSet(), m.getGradientId(), m.getEyeHeight(), m.getCrouchOffset(),
                m.getSittingOffset(), m.getSleepingOffset(), m.getAnimationSetMap(), m.getCamera(), m.getLight(),
                m.getParticles(), m.getTrails(), m.getBlockCollisionEffects(), m.getPhysicsValues(), m.getDetailBoxes(), m.getPhobia(), m.getPhobiaModelAssetId());
    }

    private static String text(List<Seg> segs) {
        StringBuilder sb = new StringBuilder();
        for (Seg s : segs) if (s != null && s.text() != null) sb.append(s.text());
        return sb.toString();
    }

    /** Une lettre par emplacement ; la ligne de n lettres est centree (places 2i - (n - 1)). */
    private static void line(List<ModelAttachment> att, List<Seg> segs, int row) {
        List<char[]> chars = new ArrayList<>();                                         // {lettre, indice de couleur}
        for (Seg s : segs) {
            if (s == null || s.text() == null) continue;
            for (char c : s.text().toCharArray()) chars.add(new char[]{c, (char) s.color().ordinal()});
        }
        if (chars.size() > MAX) {
            chars = new ArrayList<>(chars.subList(0, MAX));
            chars.set(MAX - 1, new char[]{'…', chars.get(MAX - 1)[1]});
        }
        int n = chars.size();
        Couleur[] colors = Couleur.values();
        for (int i = 0; i < n; i++) {
            char c = chars.get(i)[0];
            if (Character.isWhitespace(c)) continue;
            if (CHARSET.indexOf(c) < 0) c = '?';
            int k = 2 * i - (n - 1);
            String slot = DIR + "Lettres/R" + row + "_" + (k < 0 ? "m" : "p") + String.format("%02d", Math.abs(k)) + ".blockymodel";
            String tex = DIR + "Glyphes/" + colors[chars.get(i)[1]].dir + "/U" + String.format("%04X", (int) c) + ".png";
            att.add(new ModelAttachment(slot, tex, null, null, 1));
        }
    }

    private static ModelAttachment emblem(int row, String pos, String name) {
        return new ModelAttachment(DIR + "Emblemes/E" + row + "_" + pos + ".blockymodel", DIR + "Emblemes/" + name + ".png", null, null, 1);
    }
}
