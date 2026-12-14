package com.eldanior.system.statuts;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.math.shape.Box;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;

import java.util.HashMap;
import java.util.Map;

/**
 * Modeles de pose (2026-11-29) : copies du modele d'un joueur ou d'un PNJ humain auxquelles on ajoute les jeux d'animations du
 * modele porteur Eldanior_Soumission (scripts/statuts/gen_soumission_anims.py). Une emote ne s'applique pas a un PNJ (vu en
 * jeu le 2026-11-29 : corps reste debout) ; une animation du modele, si.
 *  - corpse : toutes les animations du modele (repos, marche, chute...) deviennent la pose couchee ; hitbox basse et large.
 *  - withSubmission : le modele garde ses animations et gagne Soumission_1..7 (jouees dans l'emplacement Status).
 */
public final class PoseModels {

    private PoseModels() {}

    public static final String ASSET = "Eldanior_Soumission";
    public static final String CORPSE_SET = "Corps";
    public static final String EYES_CLOSED_SET = "CorpsYeux";

    private static Map<String, ModelAsset.AnimationSet> sets() {
        ModelAsset a = ModelAsset.getAssetMap().getAsset(ASSET);
        return a != null ? a.getAnimationSetMap() : null;
    }

    /** Modele du joueur ("Player") si aucun modele n'est connu (corps recharge, mort hors ligne). */
    public static Model playerDefault() {
        ModelAsset a = ModelAsset.getAssetMap().getAsset("Player");
        return a != null ? Model.createUnitScaleModel(a) : null;
    }

    public static boolean hasSubmission(Model m) {
        return m != null && m.getAnimationSetMap() != null && m.getAnimationSetMap().containsKey("Soumission_4");
    }

    public static Model withSubmission(Model base) {
        Map<String, ModelAsset.AnimationSet> extra = sets();
        if (base == null || extra == null) return base;
        Map<String, ModelAsset.AnimationSet> map = new HashMap<>(base.getAnimationSetMap() != null ? base.getAnimationSetMap() : Map.of());
        map.putAll(extra);
        return copy(base, map, base.getBoundingBox());
    }

    public static Model corpse(Model base) {
        Map<String, ModelAsset.AnimationSet> extra = sets();
        if (base == null) base = playerDefault();
        if (base == null || extra == null || !extra.containsKey(CORPSE_SET)) {
            EldaniorLogger.warn("[Poses] modele " + ASSET + " introuvable : corps debout");
            return base;
        }
        ModelAsset.AnimationSet lying = extra.get(CORPSE_SET);
        Map<String, ModelAsset.AnimationSet> map = new HashMap<>();
        if (base.getAnimationSetMap() != null) for (String k : base.getAnimationSetMap().keySet()) map.put(k, lying);
        map.put("Idle", lying);
        map.putAll(extra);
        return copy(base, map, new Box(-0.9, 0.0, -0.9, 0.9, 0.5, 0.9));
    }

    private static Model copy(Model m, Map<String, ModelAsset.AnimationSet> anims, Box box) {
        return new Model(m.getModelAssetId(), m.getScale(), m.getRandomAttachmentIds(), m.getAttachments(), box, m.getModel(),
                m.getTexture(), m.getGradientSet(), m.getGradientId(), m.getEyeHeight(), m.getCrouchOffset(), m.getSittingOffset(),
                m.getSleepingOffset(), anims, m.getCamera(), m.getLight(), m.getParticles(), m.getTrails(), m.getBlockCollisionEffects(), m.getPhysicsValues(),
                m.getDetailBoxes(), m.getPhobia(), m.getPhobiaModelAssetId());
    }
}
