package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Foudre Pourpre (Foudre, Epic ; libre, niv. 200) : bascule (relancer = eteindre), 1,5 % des PV max par seconde, aucun mana.
 * Allumee : +20 % de degats (Elda_Fam_Force_20), vitesse accrue (Elda_Fam_Hate), chaque coup rend la cible Vulnerable a la
 * foudre 15 s ; s'eteint sous 20 % de PV. Fiche : scripts/runes/specs/Rune_FoudrePourpre.json
 * Mise en scene refaite le 2026-12-20 (geste Cri, a 0,47 s) : au cri, le ciel s'eclaire et la foudre tombe sur le lanceur
 * lui-meme (sans degats), qui la garde dans les bras ; ensuite des eclairs courent sur les avant-bras, et chaque coup donne
 * envoie un arc de foudre du poing a la cible.
 */
public final class FoudrePourpre implements RuneSpell {

    private static final float COST = 0.015f, VULN_SEC = 15f;

    @Override public String id() { return "FoudrePourpre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Active running = RuneSpellRuntime.find(SpellFx.uuid(caster, store), Active.class);
        if (running != null) { running.stop = true; return null; }
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.sound("SFX_Ability_Charged_Shot_Charge", pos, cb);
        Arts.tell(caster, store, "<color:light_purple>Foudre Pourpre</color> <color:gray>— +20 % de dégâts, 1,5 % des PV par seconde.</color>");
        return new Active();
    }

    static final class Active extends Arts.Toggle {
        final java.util.Queue<Ref<EntityStore>> hits = new java.util.concurrent.ConcurrentLinkedQueue<>();

        static final long STRIKE_AT = 470;
        final long startAt = System.currentTimeMillis();
        boolean struck;

        Active() { super(COST); }

        @Override
        public void onOwnerHit(Ref<EntityStore> target, float amount) { if (hits.size() < 16) hits.add(target); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            if (!struck && now - startAt >= STRIKE_AT) {                       // la foudre tombe sur le lanceur
                struck = true;
                SpellFx.fx("Taranis_Sky_Flash", new Vector3d(pos).add(0, 9, 0), 0.6f, store, cb);
                SpellFx.fx(Arts.FX_BOLT, pos, 0.9f, store, cb);
                SpellFx.fx(Arts.FX_ZAP, Kit.chest(pos), 1.1f, store, cb);
                SpellFx.fx("Block_Land_Hard_Dust", pos, 0.9f, store, cb);
                Arts.thunder(pos, store);
            }
            for (Ref<EntityStore> t = hits.poll(); t != null; t = hits.poll()) {
                if (RuneSpellRuntime.isSummon(t) || !SpellFx.isEnemy(caster, t, store)) continue;
                Arts.status(caster, t, StatutType.VULN_FOUDRE, VULN_SEC, 1, null, store, cb);
                Vector3d c = Kit.chestOf(t, store);
                Vector3d fwd = SpellFx.forward(caster, store);
                if (c != null) SpellFx.arc(Arts.FX_ZAP, new Vector3d(pos).add(0, 1.2, 0).add(new Vector3d(fwd).mul(0.6)), c, 0.25f, store, cb);
            }
            return false;
        }

        @Override
        void second(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Kit.buff(caster, Kit.force(20), 1.6f, cb);
            Kit.buff(caster, Kit.HASTE, 1.6f, cb);
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return;
            Vector3d fwd = SpellFx.forward(caster, store), side = new Vector3d(-fwd.z, 0, fwd.x).mul(0.35);
            SpellFx.fx(Arts.FX_ZAP, new Vector3d(pos).add(0, 1.0, 0).add(side), 0.15f, store, cb);
            SpellFx.fx(Arts.FX_ZAP, new Vector3d(pos).add(0, 1.0, 0).sub(side), 0.15f, store, cb);
        }

        @Override
        void off(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Kit.unbuff(caster, Kit.force(20), cb);
            Kit.unbuff(caster, Kit.HASTE, cb);
            Arts.tell(caster, store, "<color:gray>La foudre quitte vos bras.</color>");
        }
    }
}
