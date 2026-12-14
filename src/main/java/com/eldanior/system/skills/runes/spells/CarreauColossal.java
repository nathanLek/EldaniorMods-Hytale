package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.List;

/**
 * Rune de Carreau Colossal (Combat, Uncommon) : signature native de l'arbalete (BigArrow). Apres l'armement (animation JSON),
 * un carreau geant (modele Arrow_Crossbow_Signature porte par Projectile_Config_CarreauColossal, deplace par le code) file
 * droit devant a 80 b/s sur 60 blocs : il traverse jusqu'a 3 ennemis (120 chacun, recul marque) et eclate contre un mur.
 * Fiche de conception : scripts/runes/specs/Rune_CarreauColossal.json
 */
public final class CarreauColossal implements RuneSpell {

    // ===== Reglages (equilibrage) =====
    private static final double SPEED = 80.0, RANGE = 60.0, DROP = 1.0, HIT_RADIUS = 1.2;
    private static final int PIERCE = 3;
    private static final float DAMAGE = 120f;
    private static final double PUSH = 16.0, PUSH_UP = 3.0;

    // ===== Assets =====
    private static final String CARRIER = "Projectile_Config_CarreauColossal";
    private static final String FX_HIT = "Impact_Daggers_Signature", FX_WALL = "Explosion_Big";
    private static final String SFX_HIT = "SFX_Daggers_T2_Stab_Impact";

    @Override public String id() { return "CarreauColossal"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        Vector3d look = SpellFx.lookDirection(caster, store);
        Vector3d eye = new Vector3d(pos).add(0, 1.55, 0).add(new Vector3d(look).mul(0.8));
        SignatureStrikes.OnHit hit = (c, target, at, dir, st, b) -> {
            SpellFx.damage(c, target, "Projectile", DAMAGE, new Vector3d(dir.x, 0, dir.z).normalize().mul(PUSH).add(0, PUSH_UP, 0), "Impact_Strong", b);
            SpellFx.fx(FX_HIT, at, 1.5f, st, b);
            SpellFx.sound(SFX_HIT, at, b);
        };
        SignatureStrikes.Shot bolt = new SignatureStrikes.Shot(eye, look, SPEED, RANGE, DROP, HIT_RADIUS, PIERCE, CARRIER, hit, FX_WALL, 0.6f);
        return new SignatureStrikes.Flight(List.of(bolt), System.currentTimeMillis());
    }
}
