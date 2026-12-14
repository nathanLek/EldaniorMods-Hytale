package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Rune de Volee (Combat, Uncommon) : signature native de l'arc court (Volley). Maintenir pour bander (Charging JSON a trois
 * paliers, comme la signature vanilla), relacher : trois fleches en eventail (modele Arrow_Shortbow_Signature porte par
 * Projectile_Config_Volee, deplace par le code). Palier 0 (ce sort) : 25 chacune ; 0,75 s ({@link VoleeBandee}) : 40 ;
 * 1,5 s ({@link VoleeTendue}) : 60. Chaque fleche s'arrete sur le premier ennemi ou bloc.
 * Fiche de conception : scripts/runes/specs/Rune_Volee.json
 */
public final class Volee implements RuneSpell {

    // ===== Reglages (equilibrage) : palier 0 =====
    private static final Level LEVEL = new Level(25f, 45.0, 25.0, 7.0, 4.0, 6.0);

    // ===== Assets =====
    static final String CARRIER = "Projectile_Config_Volee";
    private static final String FX_HIT = "Impact_Daggers_Signature", FX_WALL = "Block_Hit_Dust";
    private static final String SFX_HIT = "SFX_Daggers_T2_Stab_Impact";

    /** Reglages d'un palier : degats par fleche, vitesse (b/s), portee, ecart entre fleches (deg), recul, chute (b/s²). */
    record Level(float damage, double speed, double range, double spreadDeg, double push, double drop) {}

    @Override public String id() { return "Volee"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        return shoot(caster, LEVEL, store);
    }

    /** Trois fleches en eventail depuis les yeux du lanceur, dans la direction du regard. */
    static Instance shoot(Ref<EntityStore> caster, Level lv, Store<EntityStore> store) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d look = SpellFx.lookDirection(caster, store);
        Vector3d eye = new Vector3d(pos).add(0, 1.55, 0).add(new Vector3d(look).mul(0.8));
        SignatureStrikes.OnHit hit = (c, target, at, dir, st, cb) -> {
            SpellFx.damage(c, target, "Projectile", lv.damage(), new Vector3d(dir.x, 0, dir.z).normalize().mul(lv.push()).add(0, 2, 0), "Impact_Light", cb);
            SpellFx.fx(FX_HIT, at, 1.0f, st, cb);
            SpellFx.sound(SFX_HIT, at, cb);
        };
        List<SignatureStrikes.Shot> shots = new ArrayList<>();
        for (int i = -1; i <= 1; i++) {
            shots.add(new SignatureStrikes.Shot(eye, SignatureStrikes.yawed(look, i * lv.spreadDeg()), lv.speed(), lv.range(), lv.drop(),
                    0.9, 1, CARRIER, hit, FX_WALL, 0.5f));
        }
        return new SignatureStrikes.Flight(shots, System.currentTimeMillis());
    }

    /** Volee bandee (palier 0,75 s). */
    static final class VoleeBandee implements RuneSpell {
        private static final Level LEVEL = new Level(40f, 60.0, 35.0, 5.0, 7.0, 4.0);

        @Override public String id() { return "VoleeBandee"; }

        @Override
        public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            return Volee.shoot(caster, LEVEL, store);
        }
    }

    /** Volee tendue au maximum (palier 1,5 s). */
    static final class VoleeTendue implements RuneSpell {
        private static final Level LEVEL = new Level(60f, 75.0, 45.0, 3.0, 10.0, 2.0);

        @Override public String id() { return "VoleeTendue"; }

        @Override
        public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            return Volee.shoot(caster, LEVEL, store);
        }
    }
}
