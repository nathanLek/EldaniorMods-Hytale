package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Sang Sauvage (technique de renforcement epique, niv. 250) : bascule (relancer = eteindre), 1,5 % des PV max par seconde,
 * aucun mana. Allumee : +30 % de degats, et la vitesse d'attaque (+20 %) que le moteur ne permet pas de changer est rendue
 * en +10 % de degats (effet Elda_Fam_Force_40 en tout) ; s'eteint sous 20 % de PV ; a l'extinction, Epuise x2 15 s.
 * Mise en scene refaite le 2026-12-20 (geste Cri : inspiration puis cri, bras ouverts, a 0,47 s) : au cri, le sang bout et
 * jaillit du corps, le sol se fend de poussiere sous les pieds, l'ecran tremble alentour ; tant qu'elle brule, une vapeur de
 * sang s'echappe des epaules par bouffees et chaque coup donne fait gicler le sang de la cible.
 * Fiche : scripts/runes/specs/Rune_SangSauvage.json
 */
public final class SangSauvage implements RuneSpell {

    private static final float COST = 0.015f, TIRED_SEC = 15f;

    @Override public String id() { return "SangSauvage"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Active running = RuneSpellRuntime.find(SpellFx.uuid(caster, store), Active.class);
        if (running != null) { running.stop = true; return null; }
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound("SFX_Ability_Charged_Shot_Charge", pos, cb);
        Arts.tell(caster, store, "<color:red>Sang Sauvage</color> <color:gray>— +30 % de dégâts, 1,5 % des PV par seconde.</color>");
        return new Active();
    }

    static final class Active extends Arts.Toggle {
        static final long ROAR_AT = 470;
        final long startAt = System.currentTimeMillis();
        final java.util.Queue<Ref<EntityStore>> hits = new java.util.concurrent.ConcurrentLinkedQueue<>();
        boolean roared;
        long lastPuff;

        Active() { super(COST); }

        @Override
        public void onOwnerHit(Ref<EntityStore> target, float amount) { if (hits.size() < 16) hits.add(target); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            if (!roared && now - startAt >= ROAR_AT) {                         // le cri : le sang jaillit
                roared = true;
                SpellFx.fx(Arts.FX_BLOOD, Kit.chest(pos), 1.4f, store, cb);
                SpellFx.fx(Arts.FX_BLOOD, new Vector3d(pos).add(0, 1.9, 0), 1.0f, store, cb);
                SpellFx.fx("Block_Land_Hard_Dust", pos, 1.1f, store, cb);
                SpellFx.sound("SFX_Bear_Voidtaken_Roar", pos, cb);
                SpellFx.shake(pos, 10, "Impact_Light", store);
            }
            if (roared && now - lastPuff >= 700) {                              // vapeur de sang aux epaules
                lastPuff = now;
                Vector3d fwd = SpellFx.forward(caster, store), side = new Vector3d(-fwd.z, 0, fwd.x).mul(0.4);
                Vector3d sh = new Vector3d(pos).add(0, 1.5, 0).add((now / 700) % 2 == 0 ? side : new Vector3d(side).negate());
                SpellFx.fx(Arts.FX_BLOOD, sh, 0.35f, store, cb);
            }
            for (Ref<EntityStore> t = hits.poll(); t != null; t = hits.poll()) {
                Vector3d c = !RuneSpellRuntime.isSummon(t) ? Kit.chestOf(t, store) : null;
                if (c != null) SpellFx.fx(Arts.FX_BLOOD, c, 0.6f, store, cb);
            }
            return false;
        }

        @Override
        void second(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Kit.buff(caster, Kit.force(40), 1.6f, cb);
        }

        @Override
        void off(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Kit.unbuff(caster, Kit.force(40), cb);
            Arts.status(caster, caster, StatutType.EPUISE, TIRED_SEC, 2, null, store, cb);
            Arts.tell(caster, store, "<color:gray>Votre sang retombe. Vous êtes épuisé.</color>");
        }
    }
}
