package com.eldanior.system.Leveling.systems;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.classes.ClassManager;
import com.eldanior.system.classes.models.ClassModel;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Effects.EffectsManager;
import com.eldanior.system.config.Player.PlayerLevelData;
import com.eldanior.system.config.configs.StatConfig;
import com.eldanior.system.skills.skillsInteraction.PassiveSkill;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import org.joml.Vector3d;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.interaction.InteractionModule;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Esquive automatique des joueurs (refonte du 2026-11-25, docs/plan-equilibrage-stats.md).
 *
 * <p>Chance : {@link StatConfig#DODGE_CHANCE} (courbe de l'Agilite, 30 % vers 3 500 points, passifs Esquive compris,
 * plafond dur 30 %), puis ecart de niveau (dans les deux sens). Les coups dans le dos s'esquivent comme les autres
 * (la moitie de chance du 2026-11-25 a ete retiree le 2026-11-29 : de dos, l'esquive ne se declenchait presque jamais).
 *
 * <p>Jamais : chute, feu, poison, sorts elementaires (seulement coups physiques et projectiles d'une entite) ;
 * pendant sa propre attaque ou sa garde (l'animation d'attaque n'est plus coupee) ; etourdi ou immobilise ;
 * sans endurance ; moins de {@link #COOLDOWN_MS} ms apres la precedente ; contre un Spectre.
 *
 * <p>Reussite : le coup est annule, le joueur dashe a l'oppose de l'ennemi (ennemi a gauche -> a droite, devant -> en
 * arriere, derriere -> en avant, en diagonale pour ces deux-la) sur 8 blocs en laissant un hologramme ; la direction evite
 * murs et rebords et suit le deplacement du joueur (EsquiveDash.choose). Animation d'esquive gauche/droite,
 * trainee, son de roulade, secousse de camera. Coute de l'endurance comme l'esquive vanilla.
 */
public final class AutoDodge {

    private AutoDodge() {}

    /** Causes que l'on peut esquiver (ids des DamageCause vanilla). */
    private static final Set<String> DODGEABLE = Set.of("Physical", "Bludgeoning", "Slashing", "Projectile");
    /** Effets qui empechent d'esquiver. */
    private static final String[] BLOCKING_EFFECTS = {"Stun", "Root", "Hit_Interrupt_Stunned", "Bomb_Explode_Stun"};
    /** Classe dont les coups ne s'esquivent pas. */
    private static final String UNDODGEABLE_CLASS = "spectre_assassin";

    public static final long COOLDOWN_MS = 5000L;     // 2 s au premier essai : esquives en rafale sous 25 squelettes
    private static final float STAMINA_COST = 2f;     // comme l'esquive vanilla
    private static final String FX_LEFT = "Eldanior_Esquive_Gauche", FX_RIGHT = "Eldanior_Esquive_Droite";   // animation + trainee
    private static final String SFX = "SFX_Player_Roll";
    private static final String CAMERA = "Daggers_Dash_Side";
    /** Directions essayees (degres depuis « a l'oppose de l'ennemi »), par ordre de preference. */
    private static final double[] SIDE_ANGLES = {0, 30, -30, 60, -60, 90, -90};      // ennemi sur le cote
    private static final double[] DIAGONAL_ANGLES = {40, -40, 70, -70, 0, 90, -90};  // ennemi devant ou derriere

    private static final Map<UUID, Long> lastDodge = new ConcurrentHashMap<>();

    /** Le coup vient d'une entite (attaque, projectile) et sa cause peut s'esquiver. Sert aussi aux aventuriers. */
    public static boolean isDodgeable(Damage damage) {
        if (!(damage.getSource() instanceof Damage.EntitySource src) || !src.getRef().isValid()) return false;
        String cause = com.eldanior.system.util.DamageCauses.of(damage) != null ? com.eldanior.system.util.DamageCauses.of(damage).getId() : null;
        return cause != null && DODGEABLE.contains(cause);
    }

    /** Tente l'esquive ; true si le coup est annule. log (journal de combat, peut etre null) : la decision expliquee. */
    public static boolean tryDodge(Ref<EntityStore> victim, Store<EntityStore> store, Damage damage, CommandBuffer<EntityStore> cb,
                                   StringBuilder log) {
        PlayerLevelData data = store.getComponent(victim, EldaniorSystem.get().getPlayerLevelDataType());
        if (data == null) return false;
        if (!isDodgeable(damage)) return why(log, "impossible (cause " + (com.eldanior.system.util.DamageCauses.of(damage) != null ? com.eldanior.system.util.DamageCauses.of(damage).getId() : "?") + ")");
        Ref<EntityStore> attacker = ((Damage.EntitySource) damage.getSource()).getRef();
        if (attacker.equals(victim)) return false;

        // --- attaquant : niveau, classe ---
        int attackerLevel = -1;
        var mobType = EldaniorSystem.get().getMobLevelDataType();
        var mob = mobType != null ? store.getComponent(attacker, mobType) : null;
        if (mob != null) attackerLevel = mob.getLevel();
        PlayerLevelData attackerData = store.getComponent(attacker, EldaniorSystem.get().getPlayerLevelDataType());
        if (attackerData != null) {
            if (UNDODGEABLE_CLASS.equals(attackerData.getPlayerClassId())) return why(log, "impossible (Spectre)");
            if (attackerLevel < 0) attackerLevel = attackerData.getLevel();
        }

        // --- etat de la victime ---
        UUIDComponent uuidC = store.getComponent(victim, UUIDComponent.getComponentType());
        UUID uuid = uuidC != null ? uuidC.getUuid() : null;
        long now = System.currentTimeMillis();
        if (uuid != null) {
            Long last = lastDodge.get(uuid);
            long cooldown = com.eldanior.system.skills.skillsInteraction.PassiveHooks.dodgeCooldownMs(data, COOLDOWN_MS);   // Reflexes Aiguises
            if (last != null && now - last < cooldown)
                return why(log, "en attente (" + String.format("%.1f", (cooldown - (now - last)) / 1000f) + " s)");
        }
        if (isBusy(victim, store)) return why(log, "impossible (en attaque ou en garde)");
        for (String e : BLOCKING_EFFECTS) if (EffectsManager.hasEffect(victim, e, store)) return why(log, "impossible (" + e + ")");
        EntityStatMap stats = store.getComponent(victim, EntityStatMap.getComponentType());
        int stamina = DefaultEntityStatTypes.getStamina();
        if (stats == null || stats.get(stamina) == null || stats.get(stamina).get() < STAMINA_COST) return why(log, "impossible (endurance)");

        // --- chance ---
        ClassModel cls = ClassManager.get(data.getPlayerClassId());
        float chance = StatConfig.DODGE_CHANCE.getFinalValue(data, cls);
        if (chance <= 0f) return why(log, "0 %");
        if (attackerLevel >= 0) chance *= levelFactor(attackerLevel - data.getLevel());

        Vector3d pos = position(victim, store), ap = position(attacker, store);
        Vector3d fwd = forward(victim, store);
        Vector3d right = new Vector3d(-fwd.z, 0, fwd.x);                    // meme convention que ArkiesDomini / AiglesDuDesert
        double f = 1, r = 0;
        if (pos != null && ap != null) {
            Vector3d to = new Vector3d(ap).sub(pos);
            to.y = 0;
            if (to.lengthSquared() > 1e-6) {
                to.normalize();
                f = to.dot(fwd);
                r = to.dot(right);
            }
        }
        chance = Math.min(chance, StatConfig.DODGE_MAX);

        String pct = String.format("%.1f %%", chance) + (f < -0.5 ? " (dans le dos)" : "");
        if (ThreadLocalRandom.current().nextFloat() * 100f >= chance) return why(log, pct + " : ratée");
        why(log, pct + " : RÉUSSIE");

        // --- esquive reussie ---
        damage.setCancelled(true);
        if (uuid != null) lastDodge.put(uuid, now);
        stats.addStatValue(stamina, -STAMINA_COST);
        dash(victim, pos, ap, fwd, right, f, r, store, cb);
        com.eldanior.system.skills.skillsInteraction.PassiveHooks.onDodge(victim, store, data);   // passifs d'esquive (2026-11-29)
        creditPassives(victim, data, cb);
        com.eldanior.system.skills.skillsInteraction.PassiveNotifier.dodge(victim, store);   // « Esquive ! » en bas a droite
        return true;
    }

    private static boolean why(StringBuilder log, String text) {
        if (log != null) log.append("esquive ").append(text);
        return false;
    }

    /** Ecart de niveau (attaquant - victime) : au-dela de 5 niveaux, -5 % par niveau (mini x0,25) ; en dessous, +2 % (maxi x1,3). */
    private static float levelFactor(int gap) {
        if (gap > 5) return Math.max(0.25f, 1f - (gap - 5) * 0.05f);
        if (gap < -5) return Math.min(1.3f, 1f + (-gap - 5) * 0.02f);
        return 1f;
    }

    /** En pleine attaque (clic gauche) ou en garde / charge (clic droit) : pas d'esquive, l'animation n'est pas coupee. */
    private static boolean isBusy(Ref<EntityStore> ref, Store<EntityStore> store) {
        try {
            var manager = store.getComponent(ref, InteractionModule.get().getInteractionManagerComponent());
            if (manager == null) return false;
            for (var chain : manager.getChains().values()) {
                if (chain == null) continue;
                InteractionType t = chain.getType();
                if (t == InteractionType.Primary || t == InteractionType.Secondary) return true;
            }
        } catch (Exception e) {
            EldaniorLogger.error("AutoDodge: lecture des interactions", e);
        }
        return false;
    }

    /**
     * Dash a l'oppose de l'ennemi. f / r : position de l'ennemi dans le repere du regard (avant / droite).
     * Ennemi sur le cote : dash lateral. Devant ou derriere : dash arriere / avant, en diagonale (cote au hasard en
     * premier choix). EsquiveDash.choose ecarte les murs et les rebords et prefere le sens du deplacement du joueur.
     * L'animation est l'esquive gauche ou droite du jeu, du cote du deplacement lateral.
     */
    private static void dash(Ref<EntityStore> victim, Vector3d pos, Vector3d ap, Vector3d fwd, Vector3d right, double f, double r,
                             Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d away = pos != null && ap != null ? new Vector3d(pos).sub(ap) : new Vector3d(fwd).negate();
        away.y = 0;
        if (away.lengthSquared() < 1e-6) away.set(right);
        double[] angles = Math.abs(r) > Math.abs(f) ? SIDE_ANGLES : DIAGONAL_ANGLES.clone();
        if (angles != SIDE_ANGLES && ThreadLocalRandom.current().nextBoolean())
            for (int i = 0; i < angles.length; i++) angles[i] = -angles[i];          // diagonale d'un cote au hasard
        com.eldanior.system.skills.runes.spells.EsquiveDash.Path path = null;
        try {
            path = com.eldanior.system.skills.runes.spells.EsquiveDash.choose(victim, away, angles, store);
            com.eldanior.system.skills.runes.spells.EsquiveDash.start(victim, path, store, cb);
        } catch (Exception e) {
            EldaniorLogger.error("AutoDodge: dash", e);
        }
        double side = path != null ? path.dir().dot(right) : 1;
        // Retours visibles (2026-11-25, 2e version) : animation + trainee + particules a la 1re personne, son de roulade,
        // secousse laterale de la camera du joueur (sinon, a la 1re personne, le dash ressemble a une teleportation).
        // Plus d'invulnerabilite : le coup est deja annule, et l'attente de 5 s empeche les series.
        try {
            EffectsManager.applyEffect(victim, side > 0 ? FX_RIGHT : FX_LEFT, store);
            // son au point de depart (pos)
            int sfx = com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent.getAssetMap().getIndex(SFX);
            if (pos != null && sfx >= 0)
                com.hypixel.hytale.server.core.universe.world.SoundUtil.playSoundEvent3d(sfx,
                        com.hypixel.hytale.protocol.SoundCategory.SFX, pos, store);
            var camera = com.hypixel.hytale.server.core.asset.type.camera.CameraEffect.getAssetMap().getAsset(CAMERA);
            var player = store.getComponent(victim, com.hypixel.hytale.server.core.universe.PlayerRef.getComponentType());
            if (camera != null && player != null) player.getPacketHandler().writeNoCache(camera.createCameraShakePacket(1.0f));
        } catch (Exception e) {
            EldaniorLogger.error("AutoDodge: effets", e);
        }
    }

    /** Une esquive fait progresser la maitrise des passifs d'Esquive actifs (x5 avec Diligence, comme les autres passifs). */
    private static void creditPassives(Ref<EntityStore> victim, PlayerLevelData data, CommandBuffer<EntityStore> cb) {
        int weight = data.hasActivePassive(PassiveSkill.ANGE_DILIGENCE) ? 5 : 1;
        boolean changed = false;
        for (PlayerLevelData.ActivePassive a : data.getActivePassiveEntries()) {
            if (a.skill().getLogic().getFlatStatBonus(StatConfig.DODGE_CHANCE, a.rank(), false) <= 0f) continue;
            for (int i = 0; i < weight; i++) data.addSkillProc(a.skill().name());
            changed = true;
        }
        if (changed) cb.putComponent(victim, EldaniorSystem.get().getPlayerLevelDataType(), data);
    }

    private static Vector3d position(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (ref == null || !ref.isValid()) return null;
        TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
        return t != null ? new Vector3d(t.getPosition()) : null;
    }

    private static Vector3d forward(Ref<EntityStore> ref, Store<EntityStore> store) {
        HeadRotation head = store.getComponent(ref, HeadRotation.getComponentType());
        Vector3d d = head != null ? new Vector3d(head.getDirection()) : new Vector3d(0, 0, 1);
        d.y = 0;
        if (d.lengthSquared() < 1e-6) d.set(0, 0, 1);
        return d.normalize();
    }
}
