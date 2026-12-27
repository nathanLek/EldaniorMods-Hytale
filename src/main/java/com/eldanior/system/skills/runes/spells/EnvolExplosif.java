package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Envol Explosif (technique d'epee epique, niv. 320 ; epee requise), refaite le 2026-12-20.
 *
 * Deroule (geste tour sur soi puis estoc en ruee) :
 *  1. Tour (0 - 0,4 s) : le lanceur pivote sur lui-meme, le Ki tourbillonne autour de la lame (souffles de vent).
 *  2. Envol (0,4 s) : estoc ascendant en ruee de 4 blocs ; un croissant de Ki blanc vertical (1,4x) monte devant la pointe.
 *  3. Explosion : au premier ennemi touche, le croissant eclate (explosion, eclats) : 300 degats, la cible est projetee en
 *     l'air, interrompue (etourdie 0,4 s) et Desarmee 2 s.
 * Sans ennemi : le croissant s'eleve au bout de la ruee et explose dans le vide.
 * Le moteur ne dit pas si une cible incante : l'interruption s'applique a toute cible touchee.
 * Fiche : scripts/runes/specs/Rune_EnvolExplosif.json
 */
public final class EnvolExplosif implements RuneSpell {

    private static final double SPEED = 14, HIT_R = 1.6;
    private static final float DAMAGE = 300f, DISARM_SEC = 2f, MANA = 300f, SCALE = 1.4f;
    // 3e vague (2026-12-20) : le tour sur soi est joue par l'incantation en etapes (tourbillon du jeu) ; le sort part a l'estoc
    private static final long SPIN_MS = 0, RUSH_MS = 450, INTERRUPT_MS = 400;

    @Override public String id() { return "EnvolExplosif"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (SpellFx.position(caster, store) == null) return null;
        if (!Arts.hasBlade(caster, store)) { Arts.noBlade(caster, MANA, store); return null; }
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        boolean rushing;
        Figure arc;
        Vector3d dir;
        long lastFx;

        Active() { super(SPIN_MS + RUSH_MS, 0); }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            long el = elapsed(now);
            if (el < SPIN_MS) {                                                // le Ki tourbillonne autour de la lame
                if (now - lastFx >= 100) {
                    lastFx = now;
                    double a = el / 60.0;
                    SpellFx.fx("Fujin_Gust", new Vector3d(pos).add(Math.cos(a) * 1.1, 1.0, Math.sin(a) * 1.1), 0.35f, store, cb);
                }
                return false;
            }
            if (!rushing) {
                rushing = true;
                Vector3d fwd = SpellFx.forward(caster, store);
                dir = new Vector3d(fwd.x, 0, fwd.z).normalize();
                SpellFx.protectFromFall(caster, 2_000, store);
                SpellFx.push(caster, new Vector3d(dir).mul(SPEED).add(0, 4, 0), false, cb);
                SpellFx.sound("SFX_Light_Melee_T2_Lunge", pos, cb);
                arc = Figure.spawn(Figure.CROISSANT_BLANC_V, SCALE, tip(pos), dir, store, cb);
            }
            arc.place(tip(pos), new Vector3d(dir).add(0, 0.6, 0), 0.6, store);
            Ref<EntityStore> e = Kit.nearest(caster, Kit.chest(pos).add(new Vector3d(dir).mul(0.9)), HIT_R, null, store);
            if (e == null) return false;
            Vector3d p = SpellFx.position(e, store);
            explode(arc.pos, store, cb);
            Kit.hit(caster, e, "Physical", DAMAGE, p != null ? Kit.away(pos, p, 3, 7) : null, "Impact_Sword_Charged", "SFX_Longsword_Special_Impact", store, cb);
            Kit.stun(e, INTERRUPT_MS, store, cb);
            Arts.status(caster, e, StatutType.DESARME, DISARM_SEC, 1, null, store, cb);
            return true;
        }

        Vector3d tip(Vector3d pos) { return Kit.chest(pos).add(new Vector3d(dir).mul(1.3)).add(0, 0.3, 0); }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (arc != null && arc.shown()) explode(new Vector3d(arc.pos).add(0, 0.8, 0), store, cb);   // explose dans le vide
        }

        void explode(Vector3d at, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.fx("Explosion_Small", at, 0.8f, store, cb);
            SpellFx.fx("Impact_Sword_Charged", at, 1.0f, store, cb);
            SpellFx.sound("SFX_Explosion_Boomshroom", at, cb);
            SpellFx.shake(at, 8, "Impact_Light", store);
            if (arc != null) { arc.remove(cb); arc = null; }
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (arc != null) arc.remove(cb); }

        @Override public void abort() { if (arc != null) arc.abort(); }
    }
}
