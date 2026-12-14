package com.eldanior.system.titles.nobility;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.Effects.EffectsManager;
import com.eldanior.system.social.plaque.PlaqueNom;
import com.hypixel.hytale.component.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.nameplate.Nameplate;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import com.eldanior.system.util.Players;

public class PlayerNameplateSystem extends EntityTickingSystem<EntityStore> {

    private float updateTimer = 0;
    private boolean shouldUpdate = false;

    @Override
    public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk,
                     @Nonnull Store<EntityStore> store,
                     @Nonnull CommandBuffer<EntityStore> commandBuffer) {

        if (index == 0) {
            updateTimer += dt;
            if (updateTimer >= 2.0f) {
                shouldUpdate = true;
                updateTimer = 0;
            } else {
                shouldUpdate = false;
            }
        }
        if (!shouldUpdate) return;

        Ref<EntityStore> playerRef = chunk.getReferenceTo(index);
        if (!playerRef.isValid()) return;

        Player player = store.getComponent(playerRef, Player.getComponentType());
        if (player == null) return;

        ComponentType<EntityStore, PlayerLevelData> type = EldaniorSystem.get().getPlayerLevelDataType();
        PlayerLevelData data = store.getComponent(playerRef, type);
        if (data == null) return;

        // filet de securite du x2 de la rune Arkies Domini : une fiche reecrite apres l'arret de la rune le garderait
        if (data.getStatMultiplier() != 1f
                && !com.eldanior.system.skills.runes.spells.ArkiesDomini.isActive(Players.uuid(player))) {
            data.setStatMultiplier(1f);
            final PlayerLevelData statData = data;
            commandBuffer.run(s -> com.eldanior.system.Leveling.utils.StatCalculator.updatePlayerStats(playerRef, s, statData));
        }

        // 2026-12-07 (demande de l'utilisateur, capture d'un serveur de reference) : au-dessus du joueur, une plaque de nom 3D
        // (social/plaque/PlaqueNom) : embleme de sa classe de base (+ l'ecu a la couronne s'il est noble), « Pseudo [Guilde] »,
        // puis son titre dans la couleur de sa rarete. Le nom du jeu est alors vide. (Remplace le « juste son nom » du
        // 2026-12-01.) Rang, maison et statut PK restent dans le menu de la touche F.
        // Observateur (2026-11-16) : son nom d'emprunt remplace son pseudo pour ne rien trahir : ni plaque, ni guilde, ni titre.
        java.util.UUID uuid = Players.uuid(player);
        String username = Players.name(player);
        String alias = com.eldanior.system.classes.observateur.ObservateurManager.alias(uuid, data);
        // Sans Visage (2026-11-17) : sous l'apparence d'une creature et sans nom d'emprunt, aucun nom ne flotte au-dessus de lui
        String masked = com.eldanior.system.skills.runes.spells.SansVisage.nameplate(uuid);
        boolean disguised = alias != null || com.eldanior.system.skills.runes.spells.SansVisage.mask(uuid) != null;
        PlaqueNom.Spec spec = disguised || !PlaqueNom.enabled() ? null : spec(username, data);
        commandBuffer.run(s -> {
            clearOldEmblems(playerRef, s);
            PlaqueNom.show(playerRef, uuid, spec, s);
        });
        String nameplate = masked != null ? masked : alias != null ? alias : spec != null ? "" : oneLine(username, data);

        Nameplate current = store.getComponent(playerRef, Nameplate.getComponentType());
        if (current != null && nameplate.equals(current.getText())) return;

        commandBuffer.putComponent(playerRef, Nameplate.getComponentType(), new Nameplate(nameplate));
    }

    /** Contenu de la plaque d'un joueur : [guilde] (seulement avec une guilde) puis pseudo, &lt;titre affiche>, emblemes. */
    public static PlaqueNom.Spec spec(String username, PlayerLevelData data) {
        java.util.List<PlaqueNom.Seg> name = PlaqueNom.nameLine(username, guildName(data));
        java.util.List<PlaqueNom.Seg> title = null;
        String titleId = data.getCurrentTitle();
        com.eldanior.system.titles.models.TitleModel t =
                titleId != null && !titleId.isEmpty() ? com.eldanior.system.titles.TitleManager.get(titleId) : null;
        if (t != null) title = PlaqueNom.titleLine(t.getDisplayName(), t.getRarity());
        java.util.List<String> emblems = new java.util.ArrayList<>();
        String base = baseClass(data);
        if (base != null) emblems.add(base);
        if (isNoble(data)) emblems.add("Noble");
        return new PlaqueNom.Spec(name, title, emblems);
    }

    /** Nom du jeu quand les plaques sont eteintes (/es plaque off) : « [Guilde] Pseudo » (le jeu n'a qu'une ligne). */
    static String oneLine(String username, PlayerLevelData data) {
        String guild = guildName(data);
        return guild != null ? "[" + guild + "] " + username : username;
    }

    private static String guildName(PlayerLevelData data) {
        if (!data.hasGuild()) return null;
        com.eldanior.system.guild.Guild g = com.eldanior.system.guild.GuildManager.get(data.getGuildId());
        return g != null && g.getName() != null && !g.getName().isBlank() ? g.getName() : null;
    }

    /** Classe de base (5 emblemes) : Mousquetaire = evolution de l'Archer, Dragon Ancestral = voie du Guerrier. */
    static String baseClass(PlayerLevelData data) {
        String id = data.getPlayerClassId();
        com.eldanior.system.classes.models.ClassModel model =
                id == null || id.isEmpty() ? null : com.eldanior.system.classes.ClassManager.get(id);
        if (model == null || model.getType() == null) return null;
        return switch (model.getType()) {
            case WARRIOR, DRAGON -> "Guerrier";
            case MAGE -> "Mage";
            case ARCHER, MOUSQUETAIRE -> "Archer";
            case ASSASSIN -> "Assassin";
            case MERCHANT -> "Marchand";
            default -> null;                           // Novice ; Observateur : toujours masque de toute facon
        };
    }

    static boolean isNoble(PlayerLevelData data) {
        String rank = data.getNobilityRank();
        return rank != null && !rank.isEmpty() && !"ROTURIER".equalsIgnoreCase(rank);
    }

    // Emblemes v1 du 2026-12-07 (particule posee par un effet infini, restee invisible en jeu) : effets vides gardes pour que
    // ceux deja poses se chargent, puis retires ici. A supprimer avec Server/Entity/Effects/Eldanior/Emblemes/ plus tard.
    private static final java.util.List<String> OLD_EMBLEMS = new java.util.ArrayList<>();
    static {
        for (String b : new String[]{"Guerrier", "Mage", "Archer", "Assassin", "Marchand"}) {
            OLD_EMBLEMS.add("Eldanior_Embleme_" + b);
            OLD_EMBLEMS.add("Eldanior_Embleme_" + b + "_Noble");
        }
        OLD_EMBLEMS.add("Eldanior_Embleme_Noble");
    }

    /** Retire les anciens effets d'embleme. Hors d'un tick de systeme. */
    public static void clearOldEmblems(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (!ref.isValid()) return;
        for (String id : OLD_EMBLEMS) if (EffectsManager.hasEffect(ref, id, store)) EffectsManager.removeEffect(ref, id, store);
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return Player.getComponentType();
    }
}