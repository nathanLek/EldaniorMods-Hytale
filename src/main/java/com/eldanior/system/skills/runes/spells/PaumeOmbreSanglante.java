package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Paume de l'Ombre Sanglante (technique de Ki rare, niv. 140), refaite le 2026-12-20.
 *
 * Deroule (geste PaumeFrappe : main armee a la hanche, paume lancee a 0,3 s) :
 *  1. Pas glisse (0 - 0,3 s) : le lanceur glisse de 2 blocs, une brume de sang aux pieds.
 *  2. Paume (0,3 s) : au contact, l'empreinte de la paume jaillit en une main de sang geante (2,2x) qui traverse la cible
 *     et file 5 blocs derriere elle avant de se dissoudre ; le sang gicle dans le dos de la cible.
 *     La cible : 180 degats, Saignement x1, Sang Inverse 8 s.
 *  3. Sang Inverse (8 s) : la cible perle de sang ; chaque soin qu'elle recoit lui inflige la moitie du soin en degats
 *     (giclee de sang a chaque soin retourne).
 * Sans ennemi au contact : la main de sang file quand meme 5 blocs devant et frappe le premier ennemi sur sa route.
 * Fiche : scripts/runes/specs/Rune_PaumeOmbreSanglante.json
 */
public final class PaumeOmbreSanglante implements RuneSpell {

    private static final double REACH = 2.8, PALM_RUN = 5, PALM_SPEED = 26, HIT_R = 1.3;
    private static final float DAMAGE = 180f, REVERSE = 0.5f, BLEED_SEC = 8f, SCALE = 2.2f;
    private static final long STRIKE_MS = 300, REVERSE_MS = 8_000, DRIP_MS = 900;

    @Override public String id() { return "PaumeOmbreSanglante"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Kit.dash(caster, SpellFx.forward(caster, store), 9, 0.4, store, cb);
        SpellFx.fx(Arts.FX_BLOOD, pos, 0.6f, store, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        final Kit.Dots dots = new Kit.Dots();
        Ref<EntityStore> t;
        Figure palm;
        Vector3d dir;
        double ran;
        boolean struck;
        float lastHp = -1;
        long lastDrip;

        Active() { super(STRIKE_MS + REVERSE_MS, 0); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            if (!struck) {
                if (elapsed(now) < STRIKE_MS) return false;
                struck = true;
                Vector3d fwd = SpellFx.forward(caster, store);
                dir = new Vector3d(fwd.x, 0, fwd.z).normalize();
                Vector3d hand = Kit.chest(pos).add(new Vector3d(dir).mul(0.9));
                palm = Figure.spawn(Figure.MAIN_SANG, SCALE, hand, dir, store, cb);
                SpellFx.fx(Arts.FX_BLOOD, hand, 1.0f, store, cb);
                SpellFx.sound(Arts.SFX_HEAVY, hand, cb);
                Ref<EntityStore> e = Kit.nearest(caster, hand, REACH, null, store);
                if (e != null) strike(caster, e, pos, store, cb);
            }
            if (palm != null) {                                          // l'empreinte traverse et file derriere
                double step = PALM_SPEED * 0.05;
                palm.place(new Vector3d(palm.pos).add(new Vector3d(dir).mul(step)), dir, 0, store);
                ran += step;
                if (t == null) {
                    Ref<EntityStore> e = Kit.nearest(caster, palm.pos, HIT_R, null, store);
                    if (e != null) strike(caster, e, pos, store, cb);
                }
                if (now % 3 == 0) SpellFx.fx(Arts.FX_BLOOD, palm.pos, 0.4f, store, cb);
                if (ran >= PALM_RUN || Kit.solid(SpellFx.world(store), palm.pos)) {
                    SpellFx.fx(Arts.FX_BLOOD, palm.pos, 1.2f, store, cb);
                    palm.remove(cb);
                    palm = null;
                }
            }
            dots.tick(caster, now, store, cb);
            if (t == null) return palm == null;                           // rien touche : fini quand la main s'est dissoute
            if (!Kit.alive(t, store)) return palm == null;
            Vector3d c = Kit.chestOf(t, store);
            if (c != null && now - lastDrip >= DRIP_MS) { lastDrip = now; SpellFx.fx(Arts.FX_BLOOD, c, 0.35f, store, cb); }
            float hp = Arts.hp(t, store);
            if (lastHp >= 0 && hp > lastHp + 0.5f) {                     // soin retourne
                Kit.hit(caster, t, "Elemental", Degats.effet((hp - lastHp) * REVERSE), null, Arts.FX_BLOOD, "SFX_Daggers_T2_Stab_Impact", store, cb);
                hp -= (hp - lastHp) * REVERSE;
            }
            lastHp = hp;
            return false;
        }

        void strike(Ref<EntityStore> caster, Ref<EntityStore> e, Vector3d pos, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            t = e;
            Vector3d tp = SpellFx.position(e, store);
            Kit.hit(caster, e, "Physical", DAMAGE, tp != null ? Kit.away(pos, tp, 2, 2) : null, Arts.FX_BLOOD, Arts.SFX_HIT, store, cb);
            Arts.status(caster, e, StatutType.SAIGNEMENT, BLEED_SEC, 1, dots, store, cb);
            if (tp != null) SpellFx.fx(Arts.FX_BLOOD, Kit.chest(tp).add(new Vector3d(dir).mul(0.8)), 1.1f, store, cb);   // gicle dans le dos
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (palm != null) palm.remove(cb); }

        @Override public void abort() { if (palm != null) palm.abort(); }
    }
}
