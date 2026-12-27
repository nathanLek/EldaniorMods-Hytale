package com.eldanior.system.skills.runes;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.hypixel.hytale.assetstore.event.LoadedAssetsEvent;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.protocol.AbilityCostType;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.item.config.CoreItemAbility;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.InteractionManager;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.interaction.InteractionModule;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Competences par touche (2026-12-01, onglet Classes : « un listing des competences et un bouton pour associer »).
 *
 * Touches :
 *  - A : capacite de l'arme tenue (Ability1 de l'objet, rien a choisir) ;
 *  - E / R : rune posee dans la case 0 / 3 des AbilitySlots (le moteur lance Ability2 -> case 0, Ability3 -> case 3) ;
 *  - T : competence 3. Le moteur n'a que deux cases de competence : la rune de T reste dans le sac de runes, son id est garde
 *    dans PlayerLevelData.skillT. Le jeu a une 4e touche de capacite (« Utiliser la capacite 4 », InteractionType.Ability4,
 *    a lier sur T dans les reglages du jeu) qui lance l'interaction de l'OBJET TENU (le moteur ne retombe pas sur autre
 *    chose : InteractionContext.getRootInteractionId lit l'objet tenu, ou la table « mains nues » si la main est vide).
 *    Au chargement des objets, CHAQUE objet qui n'a pas deja d'Ability4 (l'arbalete l'utilise pour recharger) recoit
 *    Ability4 = Root_Eldanior_CompetenceT, et la table des mains nues (UnarmedInteractions « Empty ») aussi : T marche
 *    main vide, outil, bloc ou arme (2026-12-01 soir : avant, seulement avec une arme a capacite). Son interaction (Eldanior_CompetenceT) note la demande ; au tick suivant
 *    {@link CastSystem} lance la racine de la rune (CoreItemAbility.getCastRootId) dans un contexte « case de competence »
 *    (section -11, comme le moteur pour E et R) pour que le cout et la recharge declares en JSON s'appliquent ; mana et
 *    recharge sont aussi verifies ici (repli si le contexte ne peut pas etre cree).
 *
 * Icones : {@link #icon} = objet cache Eldanior_SkIcon_&lt;rune&gt; (scripts/runes/gen_icones_competences.py) dont l'image est
 * l'icone de competence (Icons/Abilities), a la place de la pierre de rune.
 */
public final class Competences {

    private Competences() {}

    public static final String ROOT_T = "Root_Eldanior_CompetenceT";
    /** Case des AbilitySlots par touche (E, R) ; T n'a pas de case. */
    public static int slotOf(String key) { return "E".equals(key) ? 0 : "R".equals(key) ? 3 : -1; }

    // ================================================================== icones
    /** Objet dont l'icone est l'image de competence de la rune ; la rune elle-meme a defaut. */
    public static String icon(String runeId) {
        if (runeId == null) return null;
        String id = "Eldanior_SkIcon_" + runeId;
        return Item.getAssetMap().getAsset(id) != null ? id : runeId;
    }

    // ================================================================== lecture
    /** Rune principale de la case `slot` des AbilitySlots, null si vide. */
    public static String core(Ref<EntityStore> ref, Store<EntityStore> store, int slot) {
        InventoryComponent.AbilitySlots slots = store.getComponent(ref, InventoryComponent.AbilitySlots.getComponentType());
        ItemContainer c = slots != null ? slots.getInventory() : null;
        if (c == null || slot < 0 || slot >= c.getCapacity()) return null;
        ItemStack st = c.getItemStack((short) slot);
        return ItemStack.isEmpty(st) ? null : st.getItemId();
    }

    /** Rune de T si le joueur l'a toujours dans son sac ; null sinon. */
    public static String skillT(Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data) {
        String id = data != null ? data.getSkillT() : "";
        if (id.isEmpty()) return null;
        InventoryComponent.RuneBag bag = store.getComponent(ref, InventoryComponent.RuneBag.getComponentType());
        return bag != null && find(bag.getInventory(), id) >= 0 ? id : null;
    }

    /** Rune associee a une touche (E, R, T), null si aucune. */
    public static String assigned(Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data, String key) {
        return "T".equals(key) ? skillT(ref, store, data) : core(ref, store, slotOf(key));
    }

    /** Touche (E, R, T) de cette rune, null si elle n'est associee a aucune. */
    public static String keyOf(Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data, String runeId) {
        for (String k : new String[]{"E", "R", "T"}) if (runeId.equals(assigned(ref, store, data, k))) return k;
        return null;
    }

    /** Toutes les competences (runes principales) du joueur : cases E et R puis sac, sans doublon. */
    public static List<String> owned(Ref<EntityStore> ref, Store<EntityStore> store) {
        Set<String> out = new LinkedHashSet<>();
        for (int s : new int[]{0, 3}) { String c = core(ref, store, s); if (c != null) out.add(c); }
        InventoryComponent.RuneBag bag = store.getComponent(ref, InventoryComponent.RuneBag.getComponentType());
        ItemContainer bc = bag != null ? bag.getInventory() : null;
        if (bc != null) for (short s = 0; s < bc.getCapacity(); s++) {
            ItemStack st = bc.getItemStack(s);
            if (!ItemStack.isEmpty(st) && isCore(st.getItemId())) out.add(st.getItemId());
        }
        return new ArrayList<>(out);
    }

    public static boolean isCore(String itemId) {
        Item item = itemId != null ? Item.getAssetMap().getAsset(itemId) : null;
        return item != null && item.getAbility() instanceof CoreItemAbility;
    }

    // ================================================================== association
    /** Associe la rune a la touche (E, R ou T). Renvoie null si c'est fait, sinon la raison du refus. */
    public static String assign(Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data, String key, String runeId) {
        if (runeId == null || !isCore(runeId)) return "Ce n'est pas une compétence.";
        if (!RuneManager.canUseRune(runeId, data)) return RuneManager.refusal(runeId);
        InventoryComponent.AbilitySlots slots = store.getComponent(ref, InventoryComponent.AbilitySlots.getComponentType());
        InventoryComponent.RuneBag bag = store.getComponent(ref, InventoryComponent.RuneBag.getComponentType());
        if (slots == null || bag == null) return "Inventaire des compétences introuvable.";
        ItemContainer sc = slots.getInventory(), bc = bag.getInventory();

        if ("T".equals(key)) {                                          // T : la rune doit etre dans le sac
            for (int s : new int[]{0, 3}) if (runeId.equals(core(ref, store, s))) {
                String err = toBag(sc, bc, s);
                if (err != null) return err;
            }
            slots.markDirty();
            bag.markDirty();
            data.setSkillT(runeId);
            store.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), data);
            return null;
        }

        int target = slotOf(key);
        if (target < 0 || target >= sc.getCapacity()) return "Touche inconnue.";
        if (runeId.equals(core(ref, store, target))) return null;
        if (runeId.equals(data.getSkillT())) {                          // une competence n'a qu'une touche
            data.setSkillT("");
            store.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), data);
        }
        ItemStack old = sc.getItemStack((short) target);
        int other = target == 0 ? 3 : 0;
        if (runeId.equals(core(ref, store, other))) {                   // echange entre E et R
            ItemStack moving = sc.getItemStack((short) other);
            sc.removeItemStackFromSlot((short) other);
            sc.removeItemStackFromSlot((short) target);
            sc.setItemStackForSlot((short) target, moving);
            if (!ItemStack.isEmpty(old)) sc.setItemStackForSlot((short) other, old);
            slots.markDirty();
            return null;
        }
        int from = find(bc, runeId);
        if (from < 0) return "Cette compétence n'est plus dans votre sac de runes.";
        ItemStack moving = bc.getItemStack((short) from);
        bc.removeItemStackFromSlot((short) from);
        if (!ItemStack.isEmpty(old)) sc.removeItemStackFromSlot((short) target);
        var tx = sc.addItemStackToSlot((short) target, moving);
        if (tx == null || !tx.succeeded() || !ItemStack.isEmpty(tx.getRemainder())) {   // refusee par la case : on remet tout
            if (tx != null && tx.succeeded()) sc.removeItemStackFromSlot((short) target);
            bc.setItemStackForSlot((short) from, moving);
            if (!ItemStack.isEmpty(old)) sc.setItemStackForSlot((short) target, old);
            return "La case de compétence refuse cette rune.";
        }
        if (!ItemStack.isEmpty(old)) bc.setItemStackForSlot((short) from, old);             // l'ancienne prend sa place
        slots.markDirty();
        bag.markDirty();
        EldaniorLogger.info("[Competences] " + runeId + " -> touche " + key);
        return null;
    }

    /** Retire la competence de la touche (E, R : rune rangee dans le sac ; T : choix efface). */
    public static String unassign(Ref<EntityStore> ref, Store<EntityStore> store, PlayerLevelData data, String key) {
        if ("T".equals(key)) {
            data.setSkillT("");
            store.putComponent(ref, EldaniorSystem.get().getPlayerLevelDataType(), data);
            return null;
        }
        InventoryComponent.AbilitySlots slots = store.getComponent(ref, InventoryComponent.AbilitySlots.getComponentType());
        InventoryComponent.RuneBag bag = store.getComponent(ref, InventoryComponent.RuneBag.getComponentType());
        if (slots == null || bag == null) return "Inventaire des compétences introuvable.";
        String err = toBag(slots.getInventory(), bag.getInventory(), slotOf(key));
        slots.markDirty();
        bag.markDirty();
        return err;
    }

    private static String toBag(ItemContainer sc, ItemContainer bc, int slot) {
        if (slot < 0 || slot >= sc.getCapacity()) return null;
        ItemStack st = sc.getItemStack((short) slot);
        if (ItemStack.isEmpty(st)) return null;
        var tx = bc.addItemStack(st);
        if (tx == null || !tx.succeeded()) return "Le sac de runes est plein.";
        if (ItemStack.isEmpty(tx.getRemainder())) sc.removeItemStackFromSlot((short) slot);
        else sc.setItemStackForSlot((short) slot, tx.getRemainder());
        return null;
    }

    private static int find(ItemContainer c, String itemId) {
        if (c == null || itemId == null) return -1;
        for (short s = 0; s < c.getCapacity(); s++) {
            ItemStack st = c.getItemStack(s);
            if (!ItemStack.isEmpty(st) && itemId.equals(st.getItemId())) return s;
        }
        return -1;
    }

    // ================================================================== touche T : Ability4 sur les armes
    /** A appeler dans setup() : chaque chargement d'objets (et des mains nues) pose Ability4 = Root_Eldanior_CompetenceT. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register(EldaniorSystem plugin) {
        plugin.getEventRegistry().register((Class) LoadedAssetsEvent.class, Item.class,
                (java.util.function.Consumer) e -> {
                    // Objets du jeu charges avant les notres : la racine n'existe pas encore (« Missing root interaction ») ;
                    // injectAll() les traite au start. L'evenement ne sert qu'aux rechargements.
                    if (RootInteraction.getAssetMap().getAsset(ROOT_T) == null) return;
                    try { inject(((LoadedAssetsEvent<String, Item, ?>) e).getLoadedAssets().values()); }
                    catch (Exception ex) { EldaniorLogger.error("[Competences] touche T (chargement des objets)", ex); }
                });
        // PAS de pose sur les mains nues ici (vu le 2026-12-02) : la table « Empty » du jeu se charge avec les assets du jeu,
        // AVANT ceux du mod ; la validation qui suit ne trouve pas encore Root_Eldanior_CompetenceT et tout le serveur
        // refuse de demarrer. Les mains nues sont traitees dans injectAll(), au start, une fois tout charge et valide.
    }

    /** Pose la touche T sur tous les objets deja charges et les mains nues (au demarrage, si l'evenement est passe avant). */
    public static void injectAll() {
        try { inject(Item.getAssetMap().getAssetMap().values()); }
        catch (Exception ex) { EldaniorLogger.error("[Competences] touche T", ex); }
        try { injectUnarmed(); }
        catch (Exception ex) { EldaniorLogger.error("[Competences] touche T (mains nues)", ex); }
    }

    private static void inject(java.util.Collection<Item> items) throws Exception {
        java.lang.reflect.Field f = Item.class.getDeclaredField("interactions");
        f.setAccessible(true);
        java.lang.reflect.Field cache = null;
        try { cache = Item.class.getDeclaredField("cachedPacket"); cache.setAccessible(true); } catch (NoSuchFieldException ignored) { }
        int n = 0;
        for (Item item : items) {
            Map<InteractionType, String> map = item.getInteractions();
            if (item == null || (map != null && map.containsKey(InteractionType.Ability4))) continue;
            Map<InteractionType, String> copy = new EnumMap<>(InteractionType.class);
            if (map != null) copy.putAll(map);
            copy.put(InteractionType.Ability4, ROOT_T);
            f.set(item, copy);
            if (cache != null) cache.set(item, null);
            n++;
        }
        if (n > 0) EldaniorLogger.info("[Competences] touche T posee sur " + n + " objet(s)");
    }

    /** Touche T a mains nues : Ability4 ajoutee a la table « Empty » des mains nues (relue a chaque envoi au client).
     *  Seulement au start (injectAll) : jamais pendant le chargement des assets (validation, voir register). */
    private static void injectUnarmed() throws Exception {
        var map = com.hypixel.hytale.server.core.modules.interaction.interaction.UnarmedInteractions.getAssetMap();
        var empty = map != null ? map.getAsset("Empty") : null;
        if (empty == null) return;
        Map<InteractionType, String> cur = empty.getInteractions();
        if (cur != null && cur.containsKey(InteractionType.Ability4)) return;
        Map<InteractionType, String> copy = new EnumMap<>(InteractionType.class);
        if (cur != null) copy.putAll(cur);
        copy.put(InteractionType.Ability4, ROOT_T);
        java.lang.reflect.Field f = com.hypixel.hytale.server.core.modules.interaction.interaction.UnarmedInteractions.class
                .getDeclaredField("interactions");
        f.setAccessible(true);
        f.set(empty, copy);
        EldaniorLogger.info("[Competences] touche T posee a mains nues");
    }

    /** Interaction { "Type": "Eldanior_CompetenceT" } : demande de lancer la competence T (traitee par CastSystem). */
    public static class TInteraction extends SimpleInteraction {
        public TInteraction() { super(); }

        public static final BuilderCodec<TInteraction> CODEC =
                BuilderCodec.builder(TInteraction.class, TInteraction::new, SimpleInteraction.CODEC).build();

        @Override
        protected void tick0(boolean firstRun, float time, @NonNullDecl InteractionType type,
                             @NonNullDecl InteractionContext context, @NonNullDecl CooldownHandler cooldownHandler) {
            if (!firstRun) return;
            var owner = context.getOwningEntity();
            if (owner == null || !owner.isValid()) return;
            PlayerRef pr = context.getCommandBuffer().getComponent(owner, PlayerRef.getComponentType());
            if (pr != null && PENDING.putIfAbsent(pr.getUuid(), System.currentTimeMillis()) == null)
                EldaniorLogger.info("[Competences] T pressee par " + pr.getUsername());
        }
    }

    /** Joueur -> heure de la pression de T (ms). Lancer retente jusqu'a RETRY_MS (voir CastSystem). */
    private static final Map<UUID, Long> PENDING = new ConcurrentHashMap<>();
    private static final long RETRY_MS = 600;
    public static void forget(UUID uuid) {
        if (uuid == null) return;
        PENDING.remove(uuid);
    }

    /**
     * Lance la competence T des joueurs qui l'ont demandee, hors de la chaine de la touche.
     * Vu en jeu le 2026-12-02 : lancee au tick suivant, tryStartChain refusait (« n'a pas demarre ») : la petite chaine
     * Ability4 de la touche (Root_Eldanior_CompetenceT, 0,05 s) tournait encore et les regles du moteur bloquent. On attend
     * donc qu'aucune chaine Ability4 ne soit en cours, et on retente a chaque tick pendant RETRY_MS ; au-dela, le journal
     * nomme les chaines qui bloquaient.
     */
    public static class CastSystem extends EntityTickingSystem<EntityStore> {
        @Override
        public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store,
                         @Nonnull CommandBuffer<EntityStore> cb) {
            boolean fallback = com.eldanior.system.skills.runes.spells.RuneSpellRuntime.hasPendingT();
            if (PENDING.isEmpty() && !fallback) return;
            Ref<EntityStore> ref = chunk.getReferenceTo(index);
            PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
            if (fallback && pr != null) {
                // la chaine de T n'a pas atteint son interaction RuneSpell a temps : le sort part quand meme
                String fired = com.eldanior.system.skills.runes.spells.RuneSpellRuntime.fireExpiredT(pr.getUuid(), ref);
                if (fired != null) EldaniorLogger.warn("[Competences] T : la chaine du moteur n'a pas lance " + fired
                        + " ; sort lance directement par le mod");
            }
            Long at = pr != null ? PENDING.get(pr.getUuid()) : null;
            if (at == null) return;
            boolean last = System.currentTimeMillis() - at > RETRY_MS;
            InteractionManager manager = store.getComponent(ref, InteractionModule.get().getInteractionManagerComponent());
            if (!last && manager != null && busy(manager)) return;                 // la chaine de la touche tourne encore
            try {
                Cast r = cast(ref, store, cb, pr, last);
                if (r != Cast.RETRY || last) PENDING.remove(pr.getUuid());
                if (r == Cast.RETRY && last)
                    EldaniorLogger.warn("[Competences] la competence T n'a pas demarre ; chaines en cours : " + running(manager));
            } catch (Exception e) {
                PENDING.remove(pr.getUuid());
                EldaniorLogger.error("[Competences] lancer de T", e);
            }
        }

        @Nonnull
        @Override
        public Query<EntityStore> getQuery() { return Player.getComponentType(); }
    }

    private enum Cast { DONE, STOP, RETRY }

    /** Une chaine Ability4 (celle de la touche) n'est pas finie. */
    private static boolean busy(InteractionManager manager) {
        for (var c : manager.getChains().values())
            if (c != null && c.getType() == InteractionType.Ability4
                    && c.getServerState() == com.hypixel.hytale.protocol.InteractionState.NotFinished) return true;
        return false;
    }

    private static String running(InteractionManager manager) {
        if (manager == null) return "?";
        StringBuilder b = new StringBuilder();
        for (var c : manager.getChains().values()) {
            if (c == null) continue;
            String root = c.getRootInteraction() != null ? c.getRootInteraction().getId() : "?";
            b.append(c.getType()).append('/').append(root).append('/').append(c.getServerState()).append("  ");
        }
        return b.length() == 0 ? "aucune" : b.toString();
    }

    /** Lance la rune de T. STOP = rien a faire (message deja envoye), RETRY = le moteur a refuse la chaine. */
    private static Cast cast(Ref<EntityStore> ref, Store<EntityStore> store, CommandBuffer<EntityStore> cb, PlayerRef pr, boolean last) throws Exception {
        PlayerLevelData data = store.getComponent(ref, EldaniorSystem.get().getPlayerLevelDataType());
        String rune = skillT(ref, store, data);
        if (rune == null) {
            pr.sendMessage(Message.raw("Aucune compétence sur T : choisissez-en une dans le menu, onglet Classes."));
            return Cast.STOP;
        }
        if (!RuneManager.canUseRune(rune, data)) { pr.sendMessage(Message.raw(RuneManager.refusal(rune))); return Cast.STOP; }
        Item item = Item.getAssetMap().getAsset(rune);
        if (!(item != null && item.getAbility() instanceof CoreItemAbility ability)) return Cast.STOP;
        long now = System.currentTimeMillis();
        long rest = com.eldanior.system.hud.SkillBarHud.remaining(pr.getUuid(), rune);   // recharge de CETTE competence (2026-12-20)
        if (rest > 0) {
            pr.sendMessage(Message.raw("Compétence T en recharge : " + (int) Math.ceil(rest / 1000.0) + " s."));
            return Cast.STOP;
        }
        EntityStatMap stats = store.getComponent(ref, EntityStatsModule.get().getEntityStatMapComponentType());
        int manaId = DefaultEntityStatTypes.getMana();
        var mana = stats != null ? stats.get(manaId) : null;
        boolean manaCost = ability.getCostType() == AbilityCostType.Mana && ability.getCost() > 0;
        if (manaCost && (mana == null || mana.get() < ability.getCost())) {
            pr.sendMessage(Message.raw("Pas assez de mana pour la compétence T (" + Math.round(ability.getCost()) + ")."));
            return Cast.STOP;
        }
        RootInteraction root = RootInteraction.getAssetMap().getAsset(ability.getCastRootId());
        InteractionManager manager = store.getComponent(ref, InteractionModule.get().getInteractionManagerComponent());
        if (root == null || manager == null) return Cast.STOP;

        // Contexte simple (objet en main) : le moteur ne relit la capacite d'une rune que dans les cases -11
        // (AbilityCastUtil.castAbility) ; le contexte « sac de runes » (-12) ne lui apportait ni cout ni recharge et
        // le phenix sur T ne partait pas (2026-12-20). Le mod paie donc le cout et note la recharge lui-meme.
        String spell = spellOf(ability.getCastRootId());
        InteractionContext ctx = InteractionContext.forInteraction(manager, ref, InteractionType.Ability4, store);
        boolean started = manager.tryStartChain(ref, cb, InteractionType.Ability4, ctx, root);
        if (!started) {
            if (last) EldaniorLogger.warn("[Competences] la competence T " + rune + " n'a pas demarre");
            return Cast.RETRY;
        }
        if (manaCost) stats.setStatValue(manaId, Math.max(0f, mana.get() - ability.getCost()));
        float cd = ability.getCooldownS();
        if (cd > 0.05f) com.eldanior.system.hud.SkillBarHud.onCast(pr.getUuid(), ability.getCastRootId(), cd);
        // le sort part au debut du geste de relance (~0,15 s) ; s'il n'est pas lance d'ici T_FALLBACK_MS, le mod le lance
        if (spell != null) com.eldanior.system.skills.runes.spells.RuneSpellRuntime.expectT(pr.getUuid(), spell,
                manaCost ? ability.getCost() : 0f, now + T_FALLBACK_MS);
        EldaniorLogger.info("[Competences] T : " + rune + " lancee (sort " + (spell != null ? spell : "inconnu") + ")");
        return Cast.DONE;
    }

    private static final long T_FALLBACK_MS = 700;
    private static final Map<String, String> SPELL_OF_ROOT = new ConcurrentHashMap<>();
    private static final java.util.regex.Pattern SPELL_RE =
            java.util.regex.Pattern.compile("\"Type\"\\s*:\\s*\"RuneSpell\"[^}]*?\"Spell\"\\s*:\\s*\"([^\"]+)\"");

    /** Id du sort RuneSpell d'une incantation (lu dans son JSON, mis en cache), sinon null. */
    static String spellOf(String castRoot) {
        if (castRoot == null || !castRoot.startsWith("Root_Ability_")) return null;
        String v = SPELL_OF_ROOT.computeIfAbsent(castRoot, r -> {
            String x = r.substring("Root_Ability_".length());
            String path = "/Server/Item/Interactions/Abilities/" + x + "/Ability_" + x + "_Cast.json";
            try (var in = Competences.class.getResourceAsStream(path)) {
                if (in == null) return "";
                var m = SPELL_RE.matcher(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                return m.find() ? m.group(1) : "";
            } catch (java.io.IOException e) {
                return "";
            }
        });
        return v.isEmpty() || com.eldanior.system.skills.runes.spells.RuneSpellRuntime.get(v) == null ? null : v;
    }

}
