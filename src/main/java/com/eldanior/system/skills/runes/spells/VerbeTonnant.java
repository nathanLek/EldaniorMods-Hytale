package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import java.util.List;

/**
 * Rune du Verbe Tonnant (Foudre, Epic ; Prophete Absolu) : cone de 12 blocs (35 degres de part et d'autre) devant le
 * lanceur : 250 de foudre et Taranis_Foudroye 1,5 s ; 1 s apres, l'echo de la parole frappe les memes de 120.
 * Fiche de conception : scripts/runes/specs/Rune_VerbeTonnant.json
 */
public final class VerbeTonnant implements RuneSpell {

    private static final double RANGE = 12, HALF_DEG = 35;
    private static final long STUN_MS = 1_500, ECHO_MS = 1_000;
    private static final float DAMAGE = 250f, ECHO = 120f;
    private static final String CAUSE = "Lightning", STUN = "Taranis_Foudroye";
    private static final String FX_BOLT = "Taranis_Bolt", FX_BURST = "Taranis_Electric_Burst", FX_FLASH = "Taranis_Sky_Flash";
    private static final String SFX_WORD = "SFX_Emit_Goblin_Electric_Fence_Zap", SFX_THUNDER = "SFX_Longsword_Special_Impact";

    @Override public String id() { return "VerbeTonnant"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        Vector3d dir = SpellFx.lookDirection(caster, store);
        if (pos == null || dir == null) return null;
        Vector3d flat = new Vector3d(dir.x, 0, dir.z);
        if (flat.lengthSquared() < 1e-6) flat.set(0, 0, 1);
        flat.normalize();
        Vector3d mouth = Kit.chest(pos).add(0, 0.6, 0);
        for (int i = 1; i <= 4; i++) SpellFx.fx(FX_BURST, new Vector3d(flat).mul(i * RANGE / 4.0).add(mouth), 0.7f + i * 0.2f, store, cb);
        SpellFx.fx(FX_FLASH, new Vector3d(pos).add(0, 3, 0), 1.5f, store, cb);
        SpellFx.sound(SFX_WORD, pos, cb);
        SpellFx.sound(SFX_THUNDER, pos, cb);
        List<Ref<EntityStore>> struck = Kit.cone(caster, mouth, flat, RANGE, HALF_DEG, store);
        for (Ref<EntityStore> e : struck) {
            Vector3d p = SpellFx.position(e, store);
            if (p != null) SpellFx.fx(FX_BOLT, p, 0.35f, store, cb);
            Kit.hit(caster, e, CAUSE, DAMAGE, Kit.away(pos, p == null ? pos : p, 0.6, 0.2), FX_BURST, null, store, cb);
            if (Kit.alive(e, store)) SpellFx.stun(e, STUN, STUN_MS, store, cb);
        }
        SpellFx.shake(pos, 16, "Impact_Strong", store);
        return struck.isEmpty() ? null : new Echo(struck);
    }

    private static final class Echo extends Kit.Timed {
        final List<Ref<EntityStore>> struck;
        Echo(List<Ref<EntityStore>> struck) { super(ECHO_MS, 0); this.struck = struck; }

        @Override
        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Ref<EntityStore> e : struck) {
                Vector3d p = SpellFx.position(e, store);
                if (p == null || !Kit.alive(e, store)) continue;
                SpellFx.fx(FX_BOLT, p, 0.3f, store, cb);
                Kit.hit(caster, e, CAUSE, ECHO, null, FX_BURST, SFX_WORD, store, cb);
            }
        }
    }
}
