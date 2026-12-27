package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Doigt du Tonnerre (technique de Ki peu commune, niv. 50), refaite le 2026-12-20.
 *
 * Deroule (geste DoigtTendu : index pointe a 0,2 s, pichenette a 0,35 s) :
 *  1. Appel (0 - 0,35 s) : des etincelles courent le long du bras jusqu'au bout du doigt ; le ciel s'eclaire au-dessus du
 *     point vise (eclair de nuage).
 *  2. Frappe (0,35 s) : la foudre tombe du ciel sur la cible (20 blocs) en meme temps qu'un arc jaillit du doigt jusqu'a
 *     elle ; tonnerre. La cible : 120 degats de foudre, Vulnerable a la foudre 15 s.
 * Sans cible : la foudre tombe au point vise (20 blocs) et frappe l'ennemi le plus proche a 1,5 bloc de l'impact.
 * Fiche : scripts/runes/specs/Rune_DoigtTonnerre.json
 */
public final class DoigtTonnerre implements RuneSpell {

    private static final double RANGE = 20, SPLASH = 1.5;
    private static final float DAMAGE = 120f, VULN_SEC = 15f;
    private static final long FLASH_AT = 200, STRIKE_AT = 350;

    @Override public String id() { return "DoigtTonnerre"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (SpellFx.position(caster, store) == null) return null;
        return new Active(Kit.target(caster, store, RANGE));
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> t;
        boolean flashed;
        long lastSpark;

        Active(Ref<EntityStore> t) { super(STRIKE_AT + 50, 0); this.t = t; }

        Vector3d spot(Ref<EntityStore> caster, Store<EntityStore> store) {
            if (Kit.alive(t, store)) return SpellFx.position(t, store);
            Vector3d a = Kit.aim(caster, store, RANGE);
            return a != null ? a : SpellFx.position(caster, store);
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            Vector3d look = SpellFx.lookDirection(caster, store);
            Vector3d finger = new Vector3d(pos).add(0, 1.45, 0).add(new Vector3d(look).mul(0.95));
            if (now - lastSpark >= 80) {                                     // etincelles le long du bras
                lastSpark = now;
                double k = Math.min(1, elapsed(now) / (double) STRIKE_AT);
                SpellFx.fx(Arts.FX_ZAP, new Vector3d(pos).add(0, 1.4, 0).add(new Vector3d(look).mul(0.3 + 0.65 * k)), 0.15f, store, cb);
            }
            Vector3d at = spot(caster, store);
            if (at == null) return true;
            if (!flashed && elapsed(now) >= FLASH_AT) {
                flashed = true;
                SpellFx.fx("Taranis_Sky_Flash", new Vector3d(at).add(0, 8, 0), 0.6f, store, cb);
            }
            if (elapsed(now) < STRIKE_AT) return false;
            SpellFx.fx(Arts.FX_BOLT, at, 1.0f, store, cb);
            Ref<EntityStore> hit = Kit.alive(t, store) ? t : Kit.nearest(caster, Kit.chest(at), SPLASH, null, store);
            Vector3d c = hit != null ? Kit.chestOf(hit, store) : Kit.chest(at);
            SpellFx.arc(Arts.FX_ZAP, finger, c, 0.35f, store, cb);
            SpellFx.fx(Arts.FX_ZAP, at, 0.9f, store, cb);
            SpellFx.fx("Block_Land_Hard_Dust", at, 0.6f, store, cb);
            Arts.thunder(at, store);
            if (hit != null) {
                Kit.hit(caster, hit, "Lightning", DAMAGE, null, Arts.FX_ZAP, Arts.SFX_ZAP, store, cb);
                Arts.status(caster, hit, StatutType.VULN_FOUDRE, VULN_SEC, 1, null, store, cb);
            }
            return true;
        }
    }
}
