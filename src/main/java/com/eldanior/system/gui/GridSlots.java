package com.eldanior.system.gui;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.ui.ItemGridSlot;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import org.bson.BsonDocument;
import org.bson.BsonInt32;
import org.bson.BsonValue;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.Map;

/**
 * Case de grille d'interface (#Grille.Slots) faite a partir d'un objet, SANS ses metadonnees.
 *
 * 2026-12-06 : crash client a l'ouverture du menu (« CustomUI Set command couldn't set value. Selector: #ApHotbarGrid.Slots
 * -> Failed to convert JSON value (Object) to specified type (ClientItemMetadata) ») : la barre d'action portait des outils
 * de construction (EditorTool_Paste, _Path, _Sculpt...) dont la metadonnee ToolData ne se relit pas cote client dans une
 * grille de page de mod. La case n'affiche que l'objet (icone, qualite, quantite, usure) : on envoie une copie sans
 * metadonnee, l'objet de l'inventaire n'est pas touche.
 *
 * 2026-12-06 (soir) : qualite propre des objets d'artisan (ItemStack.withQuality). Le codec du serveur l'ecrit
 * « QualityOverride », propriete inconnue du ClientItemStack des grilles (« Property QualityOverride does not exist on
 * ClientItemStack » -> deconnexion) ; le client la lit sous le nom « Quality » (meme index que le paquet d'inventaire).
 * La case porte alors la qualite (Rich) et le codec des ItemGridSlot de UICommandBuilder est enveloppe une fois pour
 * ecrire « Quality » dans la pile envoyee. Si l'enveloppe ne s'installe pas : case sans qualite propre, jamais de crash.
 */
public final class GridSlots {

    private GridSlots() {}

    /** Case dont la pile a une qualite propre, ecrite « Quality » par le codec enveloppe. */
    private static final class Rich extends ItemGridSlot {
        final int quality;

        Rich(ItemStack st, int quality) {
            super(st);
            this.quality = quality;
        }
    }

    private static final boolean QUALITY_OK = install();

    /** Enveloppe le codec des ItemGridSlot (UICommandBuilder.CODEC_MAP) pour ajouter « Quality » aux cases Rich. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean install() {
        try {
            var f = UICommandBuilder.class.getDeclaredField("CODEC_MAP");
            f.setAccessible(true);
            Map<Class, Codec> map = (Map<Class, Codec>) f.get(null);
            Codec orig = map.get(ItemGridSlot.class);
            if (orig == null) return false;
            if (Proxy.isProxyClass(orig.getClass())) return true;                    // deja installe (rechargement)
            Codec wrapped = (Codec) Proxy.newProxyInstance(GridSlots.class.getClassLoader(), new Class[]{Codec.class},
                    (proxy, method, args) -> {
                        Object out;
                        try {
                            out = method.invoke(orig, args);
                        } catch (InvocationTargetException e) {
                            throw e.getCause();
                        }
                        if ("encode".equals(method.getName()) && args != null && args.length >= 1 && args[0] instanceof Rich r
                                && out instanceof BsonDocument doc) {
                            BsonValue st = doc.get("ItemStack");
                            if (st != null && st.isDocument()) st.asDocument().put("Quality", new BsonInt32(r.quality));
                        }
                        return out;
                    });
            map.put(ItemGridSlot.class, wrapped);
            return true;
        } catch (Throwable e) {
            EldaniorLogger.warn("[GridSlots] qualite propre non affichable dans les grilles : " + e);
            return false;
        }
    }

    /** Pile avec une qualite propre (withQuality). */
    private static boolean hasOwnQuality(ItemStack st) {
        Item it = st.getItem();
        return it != null && st.getQualityIndex() != it.getQualityIndex();
    }

    public static ItemGridSlot of(ItemStack st) {
        if (ItemStack.isEmpty(st)) return new ItemGridSlot();
        boolean own = hasOwnQuality(st);
        if (com.eldanior.system.util.ItemMeta.of(st) == null && !own) return new ItemGridSlot(st);
        ItemStack clean = new ItemStack(st.getItemId(), st.getQuantity(), st.getDurability(), st.getMaxDurability(), null);
        return own && QUALITY_OK ? new Rich(clean, st.getQualityIndex()) : new ItemGridSlot(clean);
    }

    /** Cases d'une grille .ui pour ce conteneur, toutes cliquables (IsActivatable vaut false par defaut : sans lui le
     *  client n'envoie aucun clic). Conteneur absent : grille vide. */
    public static ItemGridSlot[] grid(com.hypixel.hytale.server.core.inventory.container.ItemContainer c) {
        if (c == null) return new ItemGridSlot[0];
        ItemGridSlot[] out = new ItemGridSlot[c.getCapacity()];
        for (short s = 0; s < c.getCapacity(); s++) {
            out[s] = of(c.getItemStack(s));
            out[s].setActivatable(true);
        }
        return out;
    }

    /** La case s contient-elle un objet (de cet id, si itemId n'est pas null) ? */
    public static boolean holds(com.hypixel.hytale.server.core.inventory.container.ItemContainer c, int s, String itemId) {
        if (c == null || s < 0 || s >= c.getCapacity()) return false;
        ItemStack st = c.getItemStack((short) s);
        return !ItemStack.isEmpty(st) && (itemId == null || itemId.equals(st.getItemId()));
    }

    /** Remet le reste d'un transfert dans la case d'origine (ou la vide s'il n'y a plus rien). */
    public static void putBack(com.hypixel.hytale.server.core.inventory.container.ItemContainer from, int fs, ItemStack rest) {
        if (ItemStack.isEmpty(rest)) from.removeItemStackFromSlot((short) fs);
        else from.setItemStackForSlot((short) fs, rest);
    }

    private static final java.util.Map<String, java.util.regex.Pattern> INT_KEYS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, java.util.regex.Pattern> STRING_KEYS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Premier entier trouve pour l'une des cles (casse ignoree) dans le JSON brut d'un evenement d'interface ; -1 sinon.
     *  Les expressions sont compilees une seule fois par cle. */
    public static int findInt(String json, String... keys) {
        for (String k : keys) {
            java.util.regex.Matcher m = INT_KEYS.computeIfAbsent(k, key -> java.util.regex.Pattern.compile(
                    "\"" + java.util.regex.Pattern.quote(key) + "\"\\s*:\\s*\"?(-?\\d+)", java.util.regex.Pattern.CASE_INSENSITIVE)).matcher(json);
            if (m.find()) return Integer.parseInt(m.group(1));
        }
        return -1;
    }

    /** Premiere chaine trouvee pour l'une des cles (casse ignoree) dans le JSON brut ; null sinon. */
    public static String findString(String json, String... keys) {
        for (String k : keys) {
            java.util.regex.Matcher m = STRING_KEYS.computeIfAbsent(k, key -> java.util.regex.Pattern.compile(
                    "\"" + java.util.regex.Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]+)\"", java.util.regex.Pattern.CASE_INSENSITIVE)).matcher(json);
            if (m.find()) return m.group(1);
        }
        return null;
    }

    /**
     * L'objet peut-il etre montre dans un ItemPreviewComponent ? Il lui faut un modele 3D ou un bloc. Un objet qui n'a
     * qu'une icone (ex. Eldanior_Oeuf_Mystere) donne un apercu vide et fait planter le client a l'ouverture du menu :
     * « Incomplete framebuffer Preview: FRAMEBUFFER_INCOMPLETE_ATTACHMENT » (2026-12-13).
     */
    public static boolean canPreview(String itemId) {
        try {
            com.hypixel.hytale.server.core.asset.type.item.config.Item it = com.hypixel.hytale.server.core.asset.type.item.config.Item.getAssetMap().getAsset(itemId);
            if (it == null) return false;
            String model = it.getModel(), block = it.getBlockId();
            return (model != null && !model.isEmpty()) || (block != null && !block.isEmpty());
        } catch (Exception e) {
            return false;
        }
    }
}
