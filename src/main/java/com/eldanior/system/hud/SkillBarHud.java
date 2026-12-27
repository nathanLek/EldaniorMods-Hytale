package com.eldanior.system.hud;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.packets.interface_.HudComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bas de l'ecran facon MMO (2026-11-29/30, demande de l'utilisateur d'apres les captures d'un serveur MMO), Hud/SkillBar.ui :
 * competences a gauche, avis « point de caracteristique » a droite, vie et mana avec les nombres dessous. Remplace la barre
 * de capacites et les barres de vie / mana du jeu, masquees pour le joueur (HudComponent Abilities, Health, Mana).
 * Competences :
 *  - Q : capacite de l'arme tenue (Ability1 de l'objet), jauge = stat SignatureEnergy ;
 *  - E : competence 1 = rune de la case 0 des AbilitySlots (Ability2, soutiens en cases 1-2) ;
 *  - R : competence 2 = rune de la case 3 (Ability3, soutiens en cases 4-5) ;
 *  - T : competence 3 = rune choisie dans l'onglet Classes, lancee par la touche « capacite 4 » (skills/runes/Competences).
 * Image d'une case : l'icone de la COMPETENCE (objet Eldanior_SkIcon_*, Competences.icon), pas la pierre de rune (2026-12-01).
 * Correspondance verifiee dans le moteur (InteractionContext : Ability2 -> case 0, Ability3 -> case 3).
 *
 * Recharge : le client ne la dit pas au serveur. Elle est notee au lancement d'une rune du mod (RuneSpellInteraction ->
 * {@link #onCast}) avec la recharge reelle du lancer (attribut "Cooldown" des soutiens compris, comme le moteur le fait pour
 * le cout). Une rune du jeu de base (sans RuneSpell) s'affiche sans voile de recharge.
 * Corrige le 2026-12-20 (signale par l'utilisateur) : la recharge suit la COMPETENCE, pas la touche. Elle etait notee par
 * touche (E, R, T) : changer de competence sur une touche montrait la recharge de l'ancienne sur la nouvelle, jamais lancee.
 * Elle est maintenant notee par racine de lancer (CoreItemAbility.getCastRootId, la meme cle que le moteur pour sa recharge).
 */
public class SkillBarHud extends CustomUIHud {

    public static final String KEY = "skill_hud";

    /** Joueur -> (racine de lancer de la competence -> {fin de recharge, duree} en ms). */
    private static final Map<UUID, Map<String, long[]>> COOLDOWNS = new ConcurrentHashMap<>();

    /** Appele au lancement d'une rune ; castRoot = racine de lancer (cle de recharge du moteur), cooldownS = recharge, en s. */
    public static void onCast(UUID player, String castRoot, float cooldownS) {
        if (player == null || castRoot == null || cooldownS <= 0.05f) return;
        long ms = (long) (cooldownS * 1000);
        Map<String, long[]> mine = COOLDOWNS.computeIfAbsent(player, _ -> new ConcurrentHashMap<>());
        long now = System.currentTimeMillis();
        mine.values().removeIf(v -> v[0] <= now);                                 // recharges finies : oubliees
        mine.put(castRoot, new long[]{now + ms, ms});
    }

    /** Millisecondes de recharge restantes de la competence (objet rune) pour ce joueur ; 0 si prete. */
    public static long remaining(UUID player, String runeItemId) {
        long[] v = entry(player, runeItemId);
        return v == null ? 0 : Math.max(0, v[0] - System.currentTimeMillis());
    }

    private static long[] entry(UUID player, String runeItemId) {
        Map<String, long[]> mine = player != null ? COOLDOWNS.get(player) : null;
        String root = castRoot(runeItemId);
        return mine == null || root == null ? null : mine.get(root);
    }

    /** Racine de lancer d'un objet rune (cle de recharge), ou null. */
    public static String castRoot(String runeItemId) {
        if (runeItemId == null) return null;
        var item = com.hypixel.hytale.server.core.asset.type.item.config.Item.getAssetMap().getAsset(runeItemId);
        return item != null && item.getAbility() instanceof com.hypixel.hytale.server.core.asset.type.item.config.CoreItemAbility a
                ? a.getCastRootId() : null;
    }

    private String state = "";

    public SkillBarHud(PlayerRef playerRef) {
        super(playerRef, KEY);
    }

    @Override
    protected void build(UICommandBuilder ui) {
        ui.append("Hud/SkillBar.ui");
        ui.append("Hud/CombatTag.ui");                  // « En combat » au-dessus de l'endurance (2026-12-06)
        state = "";
    }

    /** Construit l'affichage ; null s'il n'a pas change. */
    UICommandBuilder render(Ref<EntityStore> ref, Store<EntityStore> store, UUID me) {
        // vie, mana, points de caracteristique
        EntityStatMap statMap = store.getComponent(ref, EntityStatsModule.get().getEntityStatMapComponentType());
        float[] hp = stat(statMap, DefaultEntityStatTypes.getHealth()), mana = stat(statMap, DefaultEntityStatTypes.getMana());
        var data = store.getComponent(ref, com.eldanior.system.EldaniorSystem.get().getPlayerLevelDataType());
        int points = data != null ? data.getAttributePoints() : 0;

        // Q : arme tenue avec une capacite (Ability1)
        String weapon = null;
        InventoryComponent.Hotbar hotbar = store.getComponent(ref, InventoryComponent.Hotbar.getComponentType());
        ItemStack held = hotbar != null ? hotbar.getActiveItem() : null;
        if (held != null && !held.isEmpty()) {
            var item = held.getItem();
            if (item != null && item.getInteractions() != null && item.getInteractions().containsKey(InteractionType.Ability1))
                weapon = held.getItemId();
        }
        float energy = 0f;
        if (weapon != null) {
            var st = statMap != null ? statMap.get(DefaultEntityStatTypes.getSignatureEnergy()) : null;
            if (st != null && st.getMax() > 0) energy = Math.max(0f, Math.min(1f, st.get() / st.getMax()));
        }

        // E et R : runes des cases 0 et 3, soutiens
        InventoryComponent.AbilitySlots slots = store.getComponent(ref, InventoryComponent.AbilitySlots.getComponentType());
        ItemContainer c = slots != null ? slots.getInventory() : null;
        String[] ids = new String[6];
        for (short s = 0; s < 6; s++) {
            ItemStack st = c != null && s < c.getCapacity() ? c.getItemStack(s) : null;
            ids[s] = st != null && !st.isEmpty() ? st.getItemId() : null;
        }
        String runeT = com.eldanior.system.skills.runes.Competences.skillT(ref, store, data);   // competence 3 (touche T)
        long now = System.currentTimeMillis();
        float[] left = new float[3];
        int[] secs = new int[3];
        String[] cores = {ids[0], ids[3], runeT};
        for (int i = 0; i < 3; i++) {                                         // recharge de la competence posee sur la touche
            long[] cd = entry(me, cores[i]);
            if (cd == null || cd[0] <= now || cd[1] <= 0) continue;
            long rest = cd[0] - now;
            left[i] = Math.round((float) rest / cd[1] * 40) / 40f;             // pas de 2,5 % : moins d'envois
            secs[i] = (int) Math.ceil(rest / 1000.0);
        }

        String key = weapon + "|" + Math.round(energy * 40) + "|" + String.join(",", java.util.Arrays.stream(ids).map(String::valueOf).toList())
                + "|" + left[0] + "|" + secs[0] + "|" + left[1] + "|" + secs[1] + "|" + runeT + "|" + left[2] + "|" + secs[2]
                + "|" + (int) hp[0] + "/" + (int) hp[1] + "|" + (int) mana[0] + "/" + (int) mana[1] + "|" + points
                + "|" + CombatState.inCombat(me);
        if (key.equals(state)) return null;
        state = key;

        UICommandBuilder ui = new UICommandBuilder();
        ui.set("#SkQIcon.Visible", weapon != null);
        if (weapon != null) ui.set("#SkQIcon.ItemId", weapon);
        ui.set("#SkQGauge.Value", energy);
        bar(ui, "Hp", hp);
        bar(ui, "Mana", mana);
        ui.set("#SkCombat.Visible", CombatState.inCombat(me));
        ui.set("#SkNotice.Visible", points > 0);
        if (points > 0) {
            ui.set("#SkNoticeCount.Text", String.valueOf(points));
            ui.set("#SkNoticeText.Text", points > 1 ? "Points de caractéristique disponibles" : "Point de caractéristique disponible");
        }
        slot(ui, "E", ids[0], ids[1], ids[2], left[0], secs[0]);
        slot(ui, "R", ids[3], ids[4], ids[5], left[1], secs[1]);
        slot(ui, "T", runeT, null, null, left[2], secs[2]);
        return ui;
    }

    /** {valeur, max} d'une stat ({0, 0} si absente). */
    private static float[] stat(EntityStatMap map, int index) {
        var st = map != null ? map.get(index) : null;
        return st != null ? new float[]{Math.max(0f, st.get()), Math.max(0f, st.getMax())} : new float[]{0f, 0f};
    }

    private static void bar(UICommandBuilder ui, String k, float[] v) {
        ui.set("#Sk" + k + "Bar.Value", v[1] > 0 ? Math.min(1f, v[0] / v[1]) : 0f);
        ui.set("#Sk" + k + "Text.Text", v[1] > 0 ? (int) Math.ceil(v[0]) + " / " + (int) v[1] : "");
    }

    private static void slot(UICommandBuilder ui, String k, String core, String sup0, String sup1, float left, int secs) {
        ui.set("#Sk" + k + "Icon.Visible", core != null);
        if (core != null) ui.set("#Sk" + k + "Icon.ItemId", com.eldanior.system.skills.runes.Competences.icon(core));
        ui.set("#Sk" + k + "Sup0.Visible", core != null && sup0 != null);
        if (core != null && sup0 != null) ui.set("#Sk" + k + "Sup0.ItemId", sup0);
        ui.set("#Sk" + k + "Sup1.Visible", core != null && sup1 != null);
        if (core != null && sup1 != null) ui.set("#Sk" + k + "Sup1.ItemId", sup1);
        ui.set("#Sk" + k + "Cd.Value", left);
        ui.set("#Sk" + k + "CdText.Text", left > 0 ? String.valueOf(secs) : "");
    }

    /** Pose la barre (et masque celle du jeu), puis la tient a jour toutes les ~0,25 s, seulement si elle a change. */
    public static class UpdateSystem extends EntityTickingSystem<EntityStore> {
        private final com.eldanior.system.util.TickGate gate = new com.eldanior.system.util.TickGate(5);   // par joueur (2026-12-15)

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
                var huds = player.getHudManager();
                CustomUIHud current = huds.getCustomHud(KEY);
                SkillBarHud hud;
                if (current instanceof SkillBarHud h) hud = h;
                else {
                    hud = new SkillBarHud(pr);
                    huds.addCustomHud(pr, hud);
                }
                var shown = huds.getVisibleHudComponents();                         // barres du jeu remplacees par celle-ci
                if (shown.contains(HudComponent.Abilities) || shown.contains(HudComponent.Health) || shown.contains(HudComponent.Mana))
                    huds.hideHudComponents(pr, HudComponent.Abilities, HudComponent.Health, HudComponent.Mana);
                UICommandBuilder ui = hud.render(ref, store, pr.getUuid());
                if (ui != null) hud.update(false, ui);
            } catch (Exception e) {
                EldaniorLogger.error("[SkillBarHud]", e);
            }
        }

        @Nonnull
        @Override
        public Query<EntityStore> getQuery() {
            return Player.getComponentType();
        }
    }
}
