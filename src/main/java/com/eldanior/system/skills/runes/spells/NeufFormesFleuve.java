package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Neuf Formes du Fleuve (technique d'epee epique, niv. 280 ; epee requise), refaite le 2026-12-20 : on VOIT chaque taille.
 *
 * Neuf coups enchaines seuls en 2,5 s, gestes LuoCoup1-4, SwingLeft, SwingRight, SwingLeft, SpinLeftStabCharged puis
 * SwingDownStrong (jeu Tenryumaru_Degainee). Chaque forme laisse dans l'air, devant la lame, un croissant de Ki blanc
 * (0,9x) dans le sens de la taille (horizontal pour les revers, vertical pour les coups montants et abattus) qui file d'un
 * bloc et s'efface ; le lanceur avance de lui-meme vers la cible s'il la laisse filer (4 blocs au plus).
 * Formes 1 a 8 : 35 degats chacune a l'ennemi devant. 9e forme : un grand croissant vertical (1,8x) s'abat et traverse la
 * cible : 220, dont la moitie passe l'armure (110 physiques + 110 elementaires), projection.
 * Sans ennemi : les neuf formes se deroulent dans le vide et frappent ce qui entre a 4 blocs devant.
 * S'arrete si le lanceur est etourdi. Fiche : scripts/runes/specs/Rune_NeufFormesFleuve.json
 */
public final class NeufFormesFleuve implements RuneSpell {

    private static final double RANGE = 4;
    private static final float DAMAGE = 35f, FINAL = 220f, MANA = 300f;
    private static final long GAP_MS = 280, SLASH_MS = 200;
    private static final String[] FORMS = {"LuoCoup1", "LuoCoup2", "LuoCoup3", "LuoCoup4", "SwingLeft", "SwingRight", "SwingLeft",
            "SpinLeftStabCharged", "SwingDownStrong"};
    private static final boolean[] VERTICAL = {false, true, false, true, false, false, false, true, true};

    @Override public String id() { return "NeufFormesFleuve"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        if (!Arts.hasBlade(caster, store)) { Arts.noBlade(caster, MANA, store); return null; }
        return new Active(Kit.target(caster, store, RANGE));
    }

    private record Slash(Figure fig, Vector3d dir, long until) {}

    private static final class Active extends Kit.Timed {
        Ref<EntityStore> t;
        final List<Slash> slashes = new ArrayList<>();
        int done;

        Active(Ref<EntityStore> t) { super(GAP_MS * FORMS.length + 400, 0); this.t = t; }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (var it = slashes.iterator(); it.hasNext(); ) {                // les croissants filent et s'effacent
                Slash s = it.next();
                if (now >= s.until) { SpellFx.fx("Impact_Dagger_Slash", s.fig.pos, 0.4f, store, cb); s.fig.remove(cb); it.remove(); }
                else s.fig.place(new Vector3d(s.fig.pos).add(new Vector3d(s.dir).mul(0.25)), s.dir, 0.6, store);
            }
            if (done >= FORMS.length) return slashes.isEmpty();
            if (elapsed(now) < done * GAP_MS) return false;
            if (com.eldanior.system.config.Effects.EffectsManager.hasEffect(caster, Kit.STUN, store)) return true;
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            if (!Kit.alive(t, store)) t = Kit.target(caster, store, RANGE);
            Vector3d tp = t != null ? SpellFx.position(t, store) : null;
            Vector3d look = SpellFx.lookDirection(caster, store);
            Vector3d dir = tp != null ? new Vector3d(Kit.chest(tp)).sub(Kit.chest(pos)).normalize() : new Vector3d(look);
            Arts.anim(caster, Arts.SWORD, FORMS[done], store);
            if (tp != null) {
                double d = SpellFx.horizontalDistance(pos, tp);
                if (d > RANGE + 2) t = null;
                else if (d > 2.2) SpellFx.push(caster, Kit.away(pos, tp, Math.min(8, (d - 1.8) * 4), 0.3), false, cb);
            }
            boolean last = done == FORMS.length - 1;
            Vector3d at = Kit.chest(pos).add(new Vector3d(dir).mul(last ? 1.6 : 1.3));
            String model = VERTICAL[done] ? Figure.CROISSANT_BLANC_V : Figure.CROISSANT_BLANC;
            slashes.add(new Slash(Figure.spawn(model, last ? 1.8f : 0.9f, at, dir, store, cb), new Vector3d(dir), now + (last ? 380 : SLASH_MS)));
            SpellFx.sound(last ? "SFX_Longsword_Special_Swing" : "SFX_Sword_T2_Swing_Down", pos, cb);
            Ref<EntityStore> e = t != null && SpellFx.horizontalDistance(pos, tp) <= RANGE ? t
                    : Kit.nearest(caster, at, 1.8, null, store);
            done++;
            if (e == null) return false;
            Vector3d ep = SpellFx.position(e, store);
            if (last) {
                Kit.hit(caster, e, "Physical", FINAL / 2, ep != null ? Kit.away(pos, ep, 4, 3) : null, "Impact_Sword_Charged", "SFX_Longsword_Special_Impact", store, cb);
                Kit.echo(caster, e, "Elemental", FINAL / 2, cb);
                SpellFx.shake(pos, 6, "Impact_Light", store);
            } else Kit.hit(caster, e, "Physical", DAMAGE, null, "Impact_Dagger_Slash", "SFX_Sword_T2_Impact", store, cb);
            return false;
        }

        @Override public void cleanup(CommandBuffer<EntityStore> cb) { for (Slash s : slashes) s.fig.remove(cb); }

        @Override public void abort() { for (Slash s : slashes) s.fig.abort(); }
    }
}
