package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.StatutType;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Ombre de Sang (Tenebres, Rare ; clan Kage, niv. 100) : coute 5 % des PV actuels (aucun mana). Une ombre de sang (double du
 * lanceur, 1 PV) court 40 blocs droit devant ; pendant 12 s, les ennemis a 15 blocs d'elle sont marques pour le lanceur seul
 * (particules qu'il est seul a voir) ; clic droit : echange de place avec l'ombre (une fois). Ombre detruite : lanceur Epuise.
 * Mise en scene enrichie le 2026-12-20 (geste Entaille : le lanceur s'entaille la paume) : le sang de la paume gicle et
 * tombe au sol, d'ou l'ombre se releve en gerbe de sang ; elle court en laissant des flaques de sang ; l'echange de place
 * avale les deux corps dans une brume de sang ; une ombre detruite eclate en sang.
 * Fiche : scripts/runes/specs/Rune_OmbreDeSang.json
 */
public final class OmbreDeSang implements RuneSpell {

    private static final double RUN = 40, SEE = 15;
    private static final float HP_COST = 0.05f, TIRED_SEC = 10f;
    private static final long DURATION_MS = 12_000, RUN_MS = 1_200, MARK_MS = 1_000;
    private static final String ROLE = "Eldanior_Doppel";

    @Override public String id() { return "OmbreDeSang"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        var world = SpellFx.world(store);
        if (pos == null || world == null) return null;
        Kit.bleedSelf(caster, HP_COST, store);
        Vector3d fwd = SpellFx.forward(caster, store);
        Vector3d end = Kit.freeAlong(world, pos, fwd, RUN);
        Vector3d g = SpellFx.ground(world, new Vector3d(end).add(0, 1.5, 0));
        if (g != null && Math.abs(g.y - end.y) < 4) end = g;
        long now = System.currentTimeMillis();
        CloneFx.Npc shadow = CloneFx.spawn(world, ROLE, caster, end, SpellFx.facing(fwd, false), CloneFx.Look.of(caster, store),
                null, 1f, null, false, now);
        Vector3d palm = Kit.chest(pos).add(new Vector3d(fwd).mul(0.6));
        SpellFx.fx(Arts.FX_BLOOD, palm, 0.9f, store, cb);                       // la paume entaillee
        SpellFx.fx(Arts.FX_BLOOD, new Vector3d(pos).add(new Vector3d(fwd).mul(0.8)), 1.2f, store, cb);
        SpellFx.fx(Arts.FX_MIST, new Vector3d(pos).add(new Vector3d(fwd).mul(0.8)), 0.8f, store, cb);
        SpellFx.sound("SFX_Daggers_T2_Stab_Impact", palm, cb);
        return new Active(caster, pos, end, shadow);
    }

    private static final class Active extends Kit.Timed {
        final Ref<EntityStore> caster;
        final Vector3d from, end;
        final CloneFx.Npc shadow;
        volatile boolean swap;
        boolean swapped, seen;
        long lastMark, lastTrail;

        Active(Ref<EntityStore> caster, Vector3d from, Vector3d end, CloneFx.Npc shadow) {
            super(DURATION_MS, 0); this.caster = caster; this.from = new Vector3d(from); this.end = new Vector3d(end); this.shadow = shadow;
        }

        @Override public boolean listensClicks() { return true; }

        @Override
        public void onClick(boolean left, Ref<EntityStore> target, Ref<EntityStore> casterRef, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (!left && !swapped) swap = true;
        }

        Vector3d shadowPos(Store<EntityStore> store) {
            Vector3d p = shadow.alive() ? SpellFx.position(shadow.ref, store) : null;
            return p != null ? p : end;
        }

        @Override
        boolean frame(Ref<EntityStore> c, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            long t = elapsed(now);
            if (t < RUN_MS && now - lastTrail >= 80) {                          // course de l'ombre : trainee de sang au sol
                lastTrail = now;
                Vector3d at = new Vector3d(from).lerp(end, t / (double) RUN_MS);
                SpellFx.fx(Arts.FX_BLOOD, new Vector3d(at).add(0, 0.3, 0), 0.6f, store, cb);
                SpellFx.fx("Block_Land_Hard_Dust", at, 0.4f, store, cb);
            }
            if (shadow.alive()) seen = true;
            else if (seen || shadow.failed) {                                   // ombre detruite : elle eclate en sang
                SpellFx.fx(Arts.FX_BLOOD, Kit.chest(shadowPos(store)), 1.4f, store, cb);
                Arts.status(caster, caster, StatutType.EPUISE, TIRED_SEC, 1, null, store, cb);
                Arts.tell(caster, store, "<color:red>Votre ombre de sang a été détruite.</color>");
                return true;
            }
            Vector3d sp = shadowPos(store);
            if (swap && !swapped) {
                swapped = true; swap = false;
                Vector3d me = SpellFx.position(caster, store);
                if (me != null) {
                    SpellFx.protectFromFall(caster, 2_000, store);
                    SpellFx.teleport(caster, sp, store, cb);
                    if (shadow.alive()) SpellFx.teleport(shadow.ref, me, store, cb);
                    SpellFx.fx(Arts.FX_BLOOD, Kit.chest(sp), 1.2f, store, cb);
                    SpellFx.fx(Arts.FX_MIST, Kit.chest(sp), 1.0f, store, cb);
                    SpellFx.fx(Arts.FX_BLOOD, Kit.chest(me), 1.2f, store, cb);
                    SpellFx.fx(Arts.FX_MIST, Kit.chest(me), 1.0f, store, cb);
                    SpellFx.sound("SFX_Portal_Void", sp, cb);
                }
            }
            if (now - lastMark >= MARK_MS) {
                lastMark = now;
                for (Ref<EntityStore> e : Kit.sphere(caster, sp, SEE, store)) {
                    Vector3d p = SpellFx.position(e, store);
                    if (p != null) SpellFx.fxFor("Critical_Hit_Blood", new Vector3d(p).add(0, 2.4, 0), 0.6f, caster, store);
                }
            }
            return false;
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { if (shadow.alive()) SpellFx.remove(shadow.ref, cb); }

        @Override public void abort() { if (shadow.alive()) RuneSpellRuntime.removeLater(shadow.ref); }
    }
}
