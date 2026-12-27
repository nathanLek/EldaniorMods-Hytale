package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInteraction;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

/**
 * Interaction JSON generique { "Type": "RuneSpell", "Spell": "&lt;id>" } : lance le sort de rune enregistre sous cet id.
 * Le cout, la recharge et l'animation restent declares en JSON (StatsCondition / ChangeStat / TriggerCooldown).
 */
public class RuneSpellInteraction extends SimpleInteraction {

    private String spell;

    public RuneSpellInteraction() { super(); }

    public static final BuilderCodec<RuneSpellInteraction> CODEC =
            BuilderCodec.builder(RuneSpellInteraction.class, RuneSpellInteraction::new, SimpleInteraction.CODEC)
                    .append(new KeyedCodec<>("Spell", Codec.STRING), (obj, val) -> obj.spell = val, obj -> obj.spell)
                    .add()
                    .build();

    @Override
    protected void tick0(boolean firstRun, float time, @NonNullDecl InteractionType type,
                         @NonNullDecl InteractionContext context, @NonNullDecl CooldownHandler cooldownHandler) {
        if (!firstRun) return;
        var caster = context.getOwningEntity();
        if (caster == null || !caster.isValid()) return;
        // Rune lancee depuis son objet (capacite de l'objet) : passifs de rune ; cout en mana pour l'Economie Arcanique (2026-11-29)
        float manaCost = 0f;
        boolean rune = false;
        try {
            var ability = com.hypixel.hytale.server.core.modules.interaction.interaction.util.AbilityCastUtil.castAbility(context);
            if (ability != null) {
                rune = true;
                if (ability.getCostType() == com.hypixel.hytale.protocol.AbilityCostType.Mana) manaCost = ability.getCost();
                // barre de competences du HUD (2026-11-29) : recharge de ce lancer, soutiens compris (comme le moteur pour le cout) ;
                // notee par competence depuis le 2026-12-20 (elle suivait la touche)
                float cd = ability.getCooldownS();
                var mods = context.getMetaStore().getIfPresentMetaObject(
                        com.hypixel.hytale.server.core.modules.projectile.component.ImpactModifiers.CAST_SNAPSHOT);
                if (mods != null) cd = mods.getAttribute(
                        com.hypixel.hytale.server.core.modules.interaction.interaction.util.AbilityCastUtil.COOLDOWN_ATTRIBUTE, cd);
                var pr = context.getCommandBuffer().getComponent(caster,
                        com.hypixel.hytale.server.core.universe.PlayerRef.getComponentType());
                if (pr != null) com.eldanior.system.hud.SkillBarHud.onCast(pr.getUuid(), ability.getCastRootId(), cd);   // par competence, pas par touche
            } else {
                // touche T : le moteur ne voit pas la rune (hors cases -11) ; cout et recharge deja appliques par Competences
                var pr = context.getCommandBuffer().getComponent(caster,
                        com.hypixel.hytale.server.core.universe.PlayerRef.getComponentType());
                Float cost = pr != null ? RuneSpellRuntime.takeT(pr.getUuid(), spell) : null;
                if (cost != null && cost.isNaN()) return;                     // deja lance par le secours de T
                if (cost != null) { rune = true; manaCost = cost; }
            }
        } catch (Exception ignored) { }
        RuneSpellRuntime.queue(caster, spell, rune, manaCost);
    }
}
