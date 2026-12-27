package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Formation des Quatre Points Cardinaux (technique de renforcement epique, niv. 300) : poing contre paume ; si au moins trois
 * autres membres du groupe sont a 12 blocs, le lanceur et les trois plus proches gagnent 15 s : +15 % de degats
 * (Elda_Fam_Force_15) et -10 % de degats subis (Elda_Fam_Garde_10, palier d'effet le plus proche des 15 % prevus).
 * Sinon rien : le mana est rendu (la recharge, posee par l'objet de rune, s'applique quand meme).
 * Mise en scene refaite le 2026-12-20 (geste Salut) : au salut, une main d'or (1,1x) se leve au-dessus de chacun des quatre,
 * paume ouverte, pendant 1,2 s ; des fils d'or relient les quatre en un carre qui se referme, puis chaque main se resorbe
 * dans son porteur (eclat d'or). Fiche : scripts/runes/specs/Rune_FormationQuatrePoints.json
 */
public final class FormationQuatrePoints implements RuneSpell {

    private static final double RANGE = 12;
    private static final float DURATION_S = 15f, MANA = 300f, SCALE = 1.1f;
    private static final int NEEDED = 3;
    private static final long SHOW_MS = 1_200;

    @Override public String id() { return "FormationQuatrePoints"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        List<Ref<EntityStore>> mates = Arts.partyAround(caster, pos, RANGE, store);
        if (mates.size() < NEEDED) {
            Arts.addStat(caster, com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes.getMana(), MANA, store);
            Arts.tell(caster, store, "<color:orange>Il faut trois membres de votre groupe à 12 blocs.</color> <color:gray>Mana rendu.</color>");
            return null;
        }
        mates.sort(Comparator.comparingDouble(m -> { Vector3d p = SpellFx.position(m, store); return p == null ? 1e9 : p.distanceSquared(pos); }));
        List<Ref<EntityStore>> four = new ArrayList<>(mates.subList(0, NEEDED));
        four.add(0, caster);
        List<Figure> hands = new ArrayList<>();
        for (Ref<EntityStore> m : four) {
            Kit.buff(m, Kit.force(15), DURATION_S, cb);
            Kit.buff(m, Kit.guard(10), DURATION_S, cb);
            Vector3d p = SpellFx.position(m, store);
            Vector3d face = p != null ? new Vector3d(p).sub(pos) : null;
            if (face == null || face.lengthSquared() < 0.01) face = SpellFx.forward(caster, store);
            if (p != null) hands.add(Figure.spawn(Figure.MAIN_OR, SCALE, new Vector3d(p).add(0, 2.6, 0), face, store, cb));
        }
        SpellFx.sound("SFX_Gobliterator_Arena_Horn", pos, cb);
        return new Active(four, hands);
    }

    private static final class Active extends Kit.Timed {
        final List<Ref<EntityStore>> four;
        final List<Figure> hands;
        long lastThread;

        Active(List<Ref<EntityStore>> four, List<Figure> hands) { super(SHOW_MS, 0); this.four = four; this.hands = hands; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            List<Vector3d> pts = new ArrayList<>();
            for (int i = 0; i < four.size() && i < hands.size(); i++) {
                Vector3d p = SpellFx.position(four.get(i), store);
                if (p == null) continue;
                Vector3d at = new Vector3d(p).add(0, 2.6 + 0.1 * Math.sin(elapsed(now) / 120.0), 0);
                hands.get(i).place(at, hands.get(i).dir, 0, store);
                pts.add(Kit.chest(p));
            }
            if (now - lastThread >= 160 && pts.size() > 1) {               // le carre de fils d'or
                lastThread = now;
                double k = Math.min(1, elapsed(now) / (SHOW_MS * 0.6));
                for (int i = 0; i < pts.size(); i++) {
                    Vector3d a = pts.get(i), b = pts.get((i + 1) % pts.size());
                    Kit.trail(Arts.FX_GOLD, a, new Vector3d(a).lerp(b, k), 1.4, 0.3f, store, cb);
                }
            }
            return false;
        }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Ref<EntityStore> m : four) {
                Vector3d c = Kit.chestOf(m, store);
                if (c != null) SpellFx.fx(Arts.FX_GOLD, c, 0.7f, store, cb);
            }
            for (Figure h : hands) h.remove(cb);
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { for (Figure h : hands) h.remove(cb); }

        @Override public void abort() { for (Figure h : hands) h.abort(); }
    }
}
