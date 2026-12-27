package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.party.Party;
import com.eldanior.system.party.PartyManager;
import com.eldanior.system.statuts.StatutType;
import com.eldanior.system.statuts.Statuts;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Boite a outils des arts martiaux (2026-12-19, docs/plan-magic-emperor.md, scripts/runes/familles/arts.py) : gestes du jeu
 * d'animations Eldanior_Arts joues par le code, statuts du mod (vrais sur un joueur, imites sur un monstre : les statuts
 * n'ont qu'un visuel sur les monstres), coup dans le dos, boss, membres du groupe, vol de mana/endurance.
 */
final class Arts {
    private Arts() {}

    static final String SET = "Eldanior_Arts", SWORD = "Tenryumaru_Degainee";
    static final String FX_BLOOD = "Critical_Hit_Blood", FX_DUST = "Gaia_Dust_Burst", FX_HIT = "Impact_Critical";
    static final String FX_VOID = "Nyx_Void", FX_MIST = "Nyx_Mist", FX_DRAIN = "Nyx_Drain_Burst", FX_GOLD = "Chronos_Gold";
    static final String FX_BOLT = "Taranis_Bolt", FX_ZAP = "Taranis_Electric_Burst", FX_FIRE = "Impact_Fire";
    static final String SFX_HIT = "SFX_Sword_T2_Impact", SFX_HEAVY = "SFX_Golem_Earth_Slam_Impact", SFX_SLASH = "SFX_Daggers_T2_Slash_Impact";
    static final String SFX_ROAR = "SFX_Dragon_Void_Finale_Roar", SFX_THUNDER = "SFX_Global_Weather_Thunder", SFX_ZAP = "SFX_Emit_Goblin_Electric_Fence_Zap";
    static final String SFX_VOID = "SFX_Portal_Void";

    // ===================================================================== gestes

    /** Joue un geste (jeu d'animations set, cle key) sur le lanceur, par-dessus celui de l'incantation. */
    static void anim(Ref<EntityStore> caster, String set, String key, Store<EntityStore> store) {
        try { AnimationUtils.playAnimation(caster, AnimationSlot.Action, set, key, true, store); }
        catch (Exception e) { EldaniorLogger.error("Arts: geste " + set + "/" + key, e); }
    }

    static void anim(Ref<EntityStore> caster, String key, Store<EntityStore> store) { anim(caster, SET, key, store); }

    /** Coup de tonnerre (son stereo : joue en 2D aux joueurs a 32 blocs, pas en 3D). */
    static void thunder(Vector3d pos, Store<EntityStore> store) { SpellFx.sound2dNear(SFX_THUNDER, pos, 32, store); }

    // ===================================================================== statuts

    /**
     * Pose un statut du mod. Joueur : le vrai statut (passifs de contre, duree, cumuls). Monstre : le visuel du statut plus son
     * effet imite (saignement par dots, ralenti, peur = perd la trace et ralenti, aveugle = perd la trace, armure brisee /
     * expose / vulnerabilites = degats subis augmentes, desarme = court etourdissement). dots peut etre null.
     */
    static void status(Ref<EntityStore> caster, Ref<EntityStore> t, StatutType type, float sec, int stacks, Kit.Dots dots,
                       Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (!Kit.alive(t, store)) return;
        try { Statuts.apply(t, store, type, sec, stacks, caster); } catch (Exception e) { EldaniorLogger.error("Arts: statut " + type, e); }
        if (Kit.isPlayer(t, store)) return;
        long until = System.currentTimeMillis() + (long) (sec * 1000);
        switch (type) {
            case SAIGNEMENT -> {
                long now = System.currentTimeMillis();
                BLEEDS.merge(t, new long[]{Math.min(3, stacks), until},
                        (a, b) -> a[1] > now ? new long[]{Math.min(3, a[0] + b[0]), Math.max(a[1], b[1])} : b);
                if (dots != null) dots.add(t, Math.max(4f, Kit.maxHp(t, store) * 0.005f * stacks), Math.max(1, (int) (sec * 2)), "Physical", FX_BLOOD);
            }
            case RALENTI -> Kit.buff(t, stacks >= 2 ? Kit.SLOW_HARD : Kit.SLOW, sec, cb);
            case PEUR -> { Kit.lose(t, caster, sec, store); Kit.buff(t, Kit.SLOW_HARD, sec, cb); }
            case AVEUGLE -> Kit.lose(t, caster, sec, store);
            case ARMURE_BRISEE -> RuneSpellRuntime.expose(t, 1f + 0.08f * Math.min(3, stacks), until);
            case EXPOSE -> RuneSpellRuntime.expose(t, 1.2f, until);
            case VULN_FOUDRE, VULN_FEU, VULN_GLACE -> RuneSpellRuntime.expose(t, 1.1f, until);
            case DESARME -> Kit.stun(t, Math.min(800L, (long) (sec * 1000)), store, cb);
            default -> { }
        }
    }

    /** Cumuls de Saignement poses par les arts martiaux sur les monstres (les statuts n'y sont que visuels) : [cumuls, fin]. */
    private static final java.util.Map<Ref<EntityStore>, long[]> BLEEDS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Cumuls de Saignement d'une cible : statut du joueur, sinon cumuls des arts martiaux (1 si seul le visuel est la). */
    static int bleedStacks(Ref<EntityStore> t, Store<EntityStore> store) {
        if (!Kit.alive(t, store)) return 0;
        var data = MartialKi.data(t, store);
        if (Kit.isPlayer(t, store)) return data == null ? 0 : Statuts.stacks(data, StatutType.SAIGNEMENT);
        long[] b = BLEEDS.get(t);
        if (b != null && b[1] > System.currentTimeMillis()) return (int) b[0];
        if (b != null) BLEEDS.remove(t);
        return com.eldanior.system.config.Effects.EffectsManager.hasEffect(t, StatutType.SAIGNEMENT.def().effectId, store) ? 1 : 0;
    }

    /** Retire le Saignement (statut, visuel et cumuls des arts martiaux). */
    static void clearBleed(Ref<EntityStore> t, Store<EntityStore> store) {
        BLEEDS.remove(t);
        try { Statuts.remove(t, store, StatutType.SAIGNEMENT); } catch (Exception e) { EldaniorLogger.error("Arts: saignement", e); }
    }

    static void tell(Ref<EntityStore> caster, Store<EntityStore> store, String text) {
        MartialKi.notify(caster, store, text, com.hypixel.hytale.protocol.packets.interface_.NotificationStyle.Default);
    }

    /**
     * Bascule payee en PV (Sang Sauvage, Foudre Pourpre) : rallumer la rune l'eteint (stop) ; costPct des PV max par seconde ;
     * s'eteint seule sous 20 % de PV. second() chaque seconde (rafraichir les effets), off() a l'extinction.
     */
    abstract static class Toggle implements RuneSpell.Instance {
        static final float FLOOR = 0.20f;
        volatile boolean stop;
        final float costPct;
        long lastSecond;

        Toggle(float costPct) { this.costPct = costPct; this.lastSecond = System.currentTimeMillis() - 1_000; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (SpellFx.position(caster, store) == null) return true;
            if (stop || Kit.hpFrac(caster, store) < FLOOR) { off(caster, store, cb); return true; }
            if (now - lastSecond >= 1_000) {
                lastSecond = now;
                Kit.drainHp(caster, Kit.maxHp(caster, store) * costPct, store);
                second(caster, now, store, cb);
            }
            return frame(caster, now, store, cb);
        }

        void second(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {}

        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) { return false; }

        void off(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {}
    }

    /** Marques qui reagissent aux coups de N'IMPORTE QUI sur leur cible : cible -> rappel (attaquant), memoriser seulement. */
    static final java.util.Map<Ref<EntityStore>, java.util.function.Consumer<Ref<EntityStore>>> MARKS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Appele par RuneSpellRuntime.onDamageDealt pour chaque coup (pendant le traitement des degats). */
    static void onAnyHit(Ref<EntityStore> attacker, Ref<EntityStore> target) {
        if (MARKS.isEmpty() || target == null) return;
        var cb = MARKS.get(target);
        if (cb != null) cb.accept(attacker);
    }

    /** Arme tenue : epee, katana, bokken ou lame (techniques de l'Epee Celeste). */
    static boolean hasBlade(Ref<EntityStore> caster, Store<EntityStore> store) {
        var it = CloneFx.heldItem(caster, store);
        if (it == null) return false;
        String id = it.getItemId().toLowerCase(java.util.Locale.ROOT);
        for (String k : new String[]{"sword", "katana", "epee", "tenryumaru", "bokken", "kodachi", "lame", "blade"}) if (id.contains(k)) return true;
        return false;
    }

    /** Refus d'une technique faute d'epee : le mana deja paye est rendu. */
    static void noBlade(Ref<EntityStore> caster, float mana, Store<EntityStore> store) {
        addStat(caster, DefaultEntityStatTypes.getMana(), mana, store);
        tell(caster, store, "<color:orange>Il faut une épée en main pour cette technique.</color>");
    }

    // ===================================================================== cibles

    /** true si le lanceur frappe la cible dans le dos (il est derriere elle, par rapport a son regard). */
    static boolean fromBehind(Ref<EntityStore> caster, Ref<EntityStore> t, Store<EntityStore> store) {
        Vector3d cp = SpellFx.position(caster, store), tp = SpellFx.position(t, store);
        if (cp == null || tp == null) return false;
        Vector3d look = SpellFx.forward(t, store);
        Vector3d to = new Vector3d(cp.x - tp.x, 0, cp.z - tp.z);
        if (look == null || to.lengthSquared() < 1e-6) return false;
        return new Vector3d(look.x, 0, look.z).normalize().dot(to.normalize()) < -0.3;
    }

    static boolean isBoss(Ref<EntityStore> e, Store<EntityStore> store) { return SentenceSilencieuse.isBoss(e, store); }

    /** Membres du groupe du lanceur (lui exclu) a moins de r blocs de center. */
    static List<Ref<EntityStore>> partyAround(Ref<EntityStore> caster, Vector3d center, double r, Store<EntityStore> store) {
        List<Ref<EntityStore>> out = new ArrayList<>();
        UUID me = SpellFx.uuid(caster, store);
        Party party = me == null ? null : PartyManager.getParty(me);
        if (party == null) return out;
        for (Ref<EntityStore> ally : SpellFx.alliesAround(caster, center, r, store)) {
            if (ally.equals(caster)) continue;
            UUID id = SpellFx.uuid(ally, store);
            if (id != null && party.isMember(id)) out.add(ally);
        }
        return out;
    }

    /** true si attacker est dans le groupe du lanceur (et n'est pas lui). */
    static boolean partyMember(Ref<EntityStore> caster, Ref<EntityStore> other, Store<EntityStore> store) {
        if (other == null || other.equals(caster)) return false;
        UUID me = SpellFx.uuid(caster, store), id = SpellFx.uuid(other, store);
        Party party = me == null ? null : PartyManager.getParty(me);
        return party != null && id != null && party.isMember(id);
    }

    // ===================================================================== statistiques

    /** Valeur actuelle d'une statistique (mana, endurance...), 0 si inconnue. */
    static float stat(Ref<EntityStore> e, int statIndex, ComponentAccessor<EntityStore> store) {
        try {
            EntityStatMap stats = store.getComponent(e, EntityStatsModule.get().getEntityStatMapComponentType());
            var s = stats != null ? stats.get(statIndex) : null;
            return s == null ? 0f : s.get();
        } catch (Exception ex) { return 0f; }
    }

    /** Ajoute (ou retire, amount negatif) une valeur a une statistique. */
    static void addStat(Ref<EntityStore> e, int statIndex, float amount, ComponentAccessor<EntityStore> store) {
        try {
            EntityStatMap stats = store.getComponent(e, EntityStatsModule.get().getEntityStatMapComponentType());
            if (stats != null && stats.get(statIndex) != null) stats.addStatValue(statIndex, amount);
        } catch (Exception ex) { EldaniorLogger.error("Arts: statistique", ex); }
    }

    /** Vole frac du mana et de l'endurance actuels de la cible au profit du lanceur ; renvoie le mana vole. */
    static float steal(Ref<EntityStore> caster, Ref<EntityStore> t, float frac, ComponentAccessor<EntityStore> store) {
        int mana = DefaultEntityStatTypes.getMana(), stamina = DefaultEntityStatTypes.getStamina();
        float m = stat(t, mana, store) * frac, s = stat(t, stamina, store) * frac;
        if (m > 0) { addStat(t, mana, -m, store); addStat(caster, mana, m, store); }
        if (s > 0) { addStat(t, stamina, -s, store); addStat(caster, stamina, s, store); }
        return m;
    }

    static float hp(Ref<EntityStore> e, ComponentAccessor<EntityStore> store) { return stat(e, DefaultEntityStatTypes.getHealth(), store); }

    /**
     * Coup qui passe garde, esquive et boucliers : sur un joueur, PV retires directement (jamais sous 1 PV) ; sur un
     * monstre, degats elementaires (l'armure physique ne s'applique pas).
     */
    static void unblockable(Ref<EntityStore> caster, Ref<EntityStore> t, float amount, String fx, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (!Kit.alive(t, store)) return;
        if (!Kit.isPlayer(t, store)) { Kit.hit(caster, t, "Elemental", amount, null, fx, null, store, cb); return; }
        Kit.drainHp(t, amount, store);
        Vector3d c = Kit.chestOf(t, store);
        if (c != null && fx != null) SpellFx.fx(fx, c, 1f, store, cb);
    }

    // ===================================================================== terrain

    /**
     * Flamme Doree : calcine l'herbe (Soil_Grass -> Soil_Dirt_Burnt) et brule les plantes (Plant_* -> vide) aux cases
     * (x, z) donnees, pres de la hauteur y ; tout est remis en place par TerrainRestore apres restoreMs. Hors zones protegees.
     */
    static void scorch(com.hypixel.hytale.server.core.universe.world.World world, List<int[]> cells, double y, long restoreMs) {
        if (world == null || cells.isEmpty()) return;
        world.execute(() -> {
            TerrainRestore.Restore batch = null;
            for (int[] c : cells) {
                try {
                    for (int yy = (int) Math.floor(y) + 1; yy >= (int) Math.floor(y) - 3; yy--) {
                        if (TerrainRestore.isProtectedArea(world.getName(), c[0], yy, c[1])) break;
                        var t = com.eldanior.system.util.WorldBlockUtil.getBlockType(world, c[0], yy, c[1]);
                        if (t == null || TerrainRestore.isEmpty(world, c[0], yy, c[1])) continue;
                        String id = t.getId();
                        if (TerrainRestore.isKept(world, id, c[0], yy, c[1])) break;
                        String placed = id.startsWith("Plant_") ? TerrainRestore.EMPTY : id.equals("Soil_Grass") ? "Soil_Dirt_Burnt" : null;
                        if (placed == null) { if (t.getMaterial() == com.hypixel.hytale.protocol.BlockMaterial.Solid) break; continue; }
                        if (batch == null) batch = TerrainRestore.open(world, System.currentTimeMillis() + restoreMs);
                        TerrainRestore.place(world, batch, c[0], yy, c[1], id, placed, 0);
                        if (!placed.equals(TerrainRestore.EMPTY)) break;
                    }
                } catch (Exception e) { EldaniorLogger.error("Arts: herbe brulee", e); }
            }
            if (batch != null) TerrainRestore.save();
        });
    }

    // ===================================================================== boucliers

    /** Retire les protections (Ward) et la Peau de Pierre d'une cible. */
    static void stripShields(Ref<EntityStore> t, CommandBuffer<EntityStore> cb) {
        RuneSpellRuntime.clearWard(t);
        Kit.unbuff(t, "Eld_Effet_Peau_Pierre", cb);
    }
}
