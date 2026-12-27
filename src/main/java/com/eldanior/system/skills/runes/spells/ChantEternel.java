package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.statuts.Statuts;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Rune du Chant Eternel (Lumiere, Unique ; Voix de l'Eternel) : 15 s, allies a 15 blocs (lanceur compris) +1 % de PV/s ;
 * toutes les 3 s un couplet, toujours dans le meme ordre : 1) purge et +8 % de PV, 2) 150 aux ennemis a 10 blocs,
 * 3) +20 % de degats 3 s. Cinq couplets en tout (purge, frappe, force, purge, frappe).
 * Fiche de conception : scripts/runes/specs/Rune_ChantEternel.json
 */
public final class ChantEternel implements RuneSpell {

    private static final double RADIUS = 15, STRIKE = 10;
    private static final long DURATION_MS = 15_000, EVERY_MS = 1_000;
    private static final int VERSE_EVERY = 3;
    private static final float REGEN = 0.01f, VERSE_HEAL = 0.08f, VERSE_DAMAGE = 150f, FORCE_SEC = 3f;
    private static final String CAUSE = "Elemental";
    private static final String FX_SONG = "Apollo_Heal_Pulse", FX_PURGE = "Bifrost_Divine", FX_STRIKE = "Apollo_Light_Rain", FX_FORCE = "Chronos_Gold";
    private static final String SFX_VERSE = "SFX_Divine_Respawn";

    @Override public String id() { return "ChantEternel"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        SpellFx.fx(FX_SONG, pos, 1.6f, store, cb);
        SpellFx.sound(SFX_VERSE, pos, cb);
        return new Active();
    }

    private static final class Active extends Kit.Timed {
        int n, verse;
        Active() { super(DURATION_MS, EVERY_MS); }

        @Override
        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            var allies = SpellFx.alliesAround(caster, pos, RADIUS, store);
            for (Ref<EntityStore> al : allies) Kit.healPct(al, REGEN, store);
            SpellFx.fx(FX_SONG, pos, 0.9f, store, cb);
            if (++n % VERSE_EVERY != 0) return false;
            SpellFx.sound(SFX_VERSE, pos, cb);
            switch (verse++ % 3) {
                case 0 -> {
                    for (Ref<EntityStore> al : allies) {
                        Statuts.purgeCombat(al, store);
                        Kit.healPct(al, VERSE_HEAL, store);
                        Vector3d c = Kit.chestOf(al, store);
                        if (c != null) SpellFx.fx(FX_PURGE, c, 0.8f, store, cb);
                    }
                }
                case 1 -> {
                    Kit.scatter(FX_STRIKE, pos, STRIKE * 0.6, 4, 0.8f, store, cb);
                    for (Ref<EntityStore> e : Kit.sphere(caster, pos, STRIKE, store)) Kit.hit(caster, e, CAUSE, VERSE_DAMAGE, null, FX_PURGE, null, store, cb);
                }
                default -> {
                    for (Ref<EntityStore> al : allies) {
                        Kit.buff(al, Kit.force(20), FORCE_SEC, store);
                        Vector3d c = Kit.chestOf(al, store);
                        if (c != null) SpellFx.fx(FX_FORCE, c, 0.8f, store, cb);
                    }
                }
            }
            return false;
        }
    }
}
