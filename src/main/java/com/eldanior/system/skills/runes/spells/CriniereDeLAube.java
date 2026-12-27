package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;

/**
 * Rune de la Criniere de l'Aube (Lumiere, Legendaire ; Lion de l'Aube) : invoque le Lion de l'Aube (PNJ
 * Eldanior_Summon_Tigre, 800 PV) pour 20 s : rugissement a l'arrivee, 400 et peur 4 s a 15 blocs ; tant qu'il vit, allies a
 * 15 blocs de lui +30 % de degats ; il frappe 120 chaque seconde, eclat de lumiere a 3 blocs.
 * Fiche de conception : scripts/runes/specs/Rune_CriniereDeLAube.json
 */
public final class CriniereDeLAube implements RuneSpell {

    private static final double ROAR = 15, AURA = 15, BURST = 3, HUNT = 25;
    private static final long DURATION_MS = 20_000, EVERY_MS = 1_000;
    private static final float HP = 800f, ROAR_DAMAGE = 400f, HIT = 120f, FEAR_SEC = 4f, REFRESH_SEC = 1.6f;
    private static final String CAUSE = "Elemental";

    private static final String ROLE = "Eldanior_Summon_Tigre";
    private static final String FX_ARRIVE = "Bifrost_Pillar", FX_ROAR = "Chaos_Shockwave", FX_AURA = "Gilgamesh_King_Aura", FX_BURST = "Bifrost_Divine",
            FX_GONE = "Divine_Smoke_Short";
    private static final String SFX_ROAR = "SFX_Bear_Voidtaken_Roar", SFX_ARRIVE = "SFX_Divine_Respawn", SFX_HIT = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "CriniereDeLAube"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Vector3d fwd = SpellFx.forward(caster, store);
        if (pos == null) return null;
        Vector3d at = new Vector3d(pos).add(new Vector3d(fwd).mul(2.5));
        Kit.Pack pack = new Kit.Pack(caster, FX_GONE, HUNT);
        pack.add(SpellFx.world(store), ROLE, at, new Vector3d(at).add(fwd), HP, null, HIT, 3.0, System.currentTimeMillis());
        SpellFx.fx(FX_ARRIVE, at, 1.2f, store, cb);
        SpellFx.fx(FX_ROAR, at, 1.4f, store, cb);
        SpellFx.sound(SFX_ARRIVE, at, cb);
        SpellFx.sound(SFX_ROAR, at, cb);
        SpellFx.shake(at, 20, "Impact_Strong", store);
        for (Ref<EntityStore> e : Kit.sphere(caster, at, ROAR, store)) {
            Kit.hit(caster, e, CAUSE, ROAR_DAMAGE, null, null, null, store, cb);
            Statuts.apply(e, store, StatutType.PEUR, FEAR_SEC, 1, caster);
        }
        return new Active(pack, at);
    }

    private static final class Active extends BeastInstance {
        final Vector3d spawn;
        Active(Kit.Pack pack, Vector3d spawn) { super(pack, DURATION_MS, EVERY_MS, CAUSE, FX_BURST, SFX_HIT); this.spawn = spawn; }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (pack.present(0)) {
                Vector3d lion = pack.pos(0, store);
                if (lion == null) lion = spawn;
                SpellFx.fx(FX_AURA, lion, 0.6f, store, cb);
                for (Ref<EntityStore> al : SpellFx.alliesAround(caster, lion, AURA, store)) Kit.buff(al, Kit.force(30), REFRESH_SEC, store);
            }
            return super.pulse(caster, now, store, cb);
        }

        @Override
        void onStrike(Ref<EntityStore> caster, int beast, Ref<EntityStore> target, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d c = Kit.chestOf(target, store);
            if (c == null) return;
            for (Ref<EntityStore> e : Kit.sphere(caster, c, BURST, store))
                if (!e.equals(target)) Kit.hit(caster, e, CAUSE, HIT, null, null, null, store, cb);
        }
    }
}
