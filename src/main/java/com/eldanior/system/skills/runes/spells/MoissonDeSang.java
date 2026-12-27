package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Moisson de Sang (technique de Ki epique, niv. 320), refaite le 2026-12-20.
 *
 * Deroule (geste Moisson : main levee en griffe 0,17 - 0,6 s, poing ramene vers le bas a 0,7 s) :
 *  1. Appel (0 - 0,7 s) : de chaque ennemi qui saigne a 10 blocs, des filets de sang montent vers la main levee ; une main
 *     de sang geante (2,6x) se forme au-dessus du lanceur, paume ouverte vers le ciel.
 *  2. Moisson (0,7 s) : le poing se referme : la main de sang plonge et se brise au sol ; chez chaque ennemi qui saignait, le
 *     sang explose : il perd ses cumuls de Saignement et subit 80 degats par cumul (240 au plus).
 *  3. Retour : le sang recolte revient au lanceur en filets ; il recupere 50 % du total (30 % de ses PV max au plus).
 * Sans ennemi qui saigne : la main se forme et se brise quand meme, et le lanceur en est averti.
 * Fiche : scripts/runes/specs/Rune_MoissonDeSang.json
 */
public final class MoissonDeSang implements RuneSpell {

    private static final double RANGE = 10;
    private static final float PER_STACK = 80f, MAX_EACH = 240f, HEAL = 0.5f, HEAL_CAP = 0.30f, SCALE = 2.6f;
    private static final long FORM_AT = 150, REAP_AT = 700, SLAM_MS = 180, RETURN_MS = 700;

    @Override public String id() { return "MoissonDeSang"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        return SpellFx.position(caster, store) == null ? null : new Active();
    }

    private static final class Active extends Kit.Timed {
        Figure hand;
        final List<Ref<EntityStore>> reaped = new ArrayList<>();
        long lastThread, reapedAt;
        boolean reaping, done;
        float total;

        Active() { super(REAP_AT + SLAM_MS + RETURN_MS + 200, 0); }

        Vector3d above(Vector3d pos) { return new Vector3d(pos).add(0, 3.4, 0); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            long el = elapsed(now);
            Vector3d fwd = SpellFx.forward(caster, store);
            Vector3d look = new Vector3d(fwd.x, 0, fwd.z).normalize();
            if (el < REAP_AT) {
                List<Ref<EntityStore>> bleeding = bleeding(caster, pos, store);
                if (hand == null && el >= FORM_AT) {
                    hand = Figure.spawn(Figure.MAIN_SANG, SCALE, above(pos), look, store, cb);
                    SpellFx.fx(Arts.FX_BLOOD, above(pos), 1.2f, store, cb);
                    SpellFx.sound("SFX_Bear_Voidtaken_Charge_Roar", pos, cb);
                }
                if (hand != null) hand.place(above(pos).add(0, 0.15 * Math.sin(el / 90.0), 0), look, 0, store);
                if (now - lastThread >= 120) {                            // filets de sang vers la main levee
                    lastThread = now;
                    for (Ref<EntityStore> e : bleeding) {
                        Vector3d c = Kit.chestOf(e, store);
                        if (c != null) Kit.trail(Arts.FX_BLOOD, c, above(pos), 1.2, 0.4f, store, cb);
                    }
                }
                return false;
            }
            if (!reaping) {                                               // le poing se referme : la main plonge
                reaping = true;
                reapedAt = now;
                reaped.addAll(bleeding(caster, pos, store));
            }
            long k = now - reapedAt;
            if (hand != null && k < SLAM_MS) {
                hand.place(new Vector3d(above(pos)).lerp(new Vector3d(pos).add(new Vector3d(look).mul(1.5)).add(0, 0.6, 0), k / (double) SLAM_MS), look, 0, store);
                return false;
            }
            if (!done) {
                done = true;
                Vector3d at = new Vector3d(pos).add(new Vector3d(look).mul(1.5));
                if (hand != null) { hand.remove(cb); hand = null; }
                SpellFx.fx(Arts.FX_BLOOD, at.add(0, 0.5, 0), 1.6f, store, cb);
                SpellFx.fx("Block_Land_Hard_Dust", at, 1.0f, store, cb);
                SpellFx.sound(Arts.SFX_HEAVY, at, cb);
                SpellFx.shake(pos, 8, "Impact_Light", store);
                for (Ref<EntityStore> e : reaped) {
                    if (!Kit.alive(e, store)) continue;
                    float dmg = Math.min(MAX_EACH, PER_STACK * Arts.bleedStacks(e, store));
                    Arts.clearBleed(e, store);
                    Vector3d c = Kit.chestOf(e, store);
                    if (c != null) SpellFx.fx(Arts.FX_BLOOD, c, 1.4f, store, cb);                 // le sang explose
                    Kit.hit(caster, e, "Elemental", Degats.effet(dmg), null, Arts.FX_BLOOD, "SFX_Daggers_T2_Stab_Impact", store, cb);
                    total += dmg;
                }
                if (total > 0) SpellFx.heal(caster, Math.min(total * HEAL, Kit.maxHp(caster, store) * HEAL_CAP), store);
                else Arts.tell(caster, store, "<color:gray>Aucun ennemi ne saigne autour de vous : la moisson est vide.</color>");
                return reaped.isEmpty();
            }
            if (now - lastThread >= 140) {                                // le sang recolte revient au lanceur
                lastThread = now;
                for (Ref<EntityStore> e : reaped) {
                    Vector3d c = Kit.chestOf(e, store);
                    if (c != null) Kit.trail(Arts.FX_BLOOD, c, Kit.chest(pos), 1.3, 0.35f, store, cb);
                }
            }
            return k >= SLAM_MS + RETURN_MS;
        }

        static List<Ref<EntityStore>> bleeding(Ref<EntityStore> caster, Vector3d pos, Store<EntityStore> store) {
            List<Ref<EntityStore>> out = new ArrayList<>();
            for (Ref<EntityStore> e : Kit.sphere(caster, Kit.chest(pos), RANGE, store)) if (Arts.bleedStacks(e, store) > 0) out.add(e);
            return out;
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (hand != null) hand.remove(cb); }

        @Override public void abort() { if (hand != null) hand.abort(); }
    }
}
