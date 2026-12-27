package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.EldaniorSystem;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Effects.EffectsManager;
import com.eldanior.system.config.configs.Mobs.MobLevelData;
import com.eldanior.system.config.configs.Mobs.MobVirtualHPSystem;
import com.eldanior.system.util.NpcAttitudes;
import com.eldanior.system.util.WorldBlockUtil;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.asset.type.attitude.Attitude;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Boite a outils des runes de famille (Guerrier, Assassin, Archer, Marchand, Dompteur, Clerc, Barde ; 2026-12-14) :
 * geometrie (sphere, cone, ligne), coups, controles (ralenti, etourdi, provocation, perte de trace), buffs par effets
 * a duree choisie (OutgoingDamage / DamageResistance), et trois briques d'instance : {@link Timed} (sort qui dure,
 * impulsions regulieres), {@link Window} (fenetre qui reagit aux coups du lanceur), {@link Dots} (degats sur la duree)
 * et {@link Bolt} (projectile porte par un modele et deplace par le code).
 * Les effets Elda_Fam_* sont generes par scripts/runes/familles/gen_effets_familles.py.
 */
final class Kit {
    private Kit() {}

    // ===== Effets partages (Server/Entity/Effects/Eldanior/Familles) =====
    static final String SLOW = "Elda_Fam_Ralenti", SLOW_HARD = "Elda_Fam_Entrave", HASTE = "Elda_Fam_Hate", HASTE_HARD = "Elda_Fam_Hate_Forte";
    static final String INVIS = "Elda_InvisTotal", STUN = "Gaia_Etourdi";

    /** Effet "force" (+x % de degats infliges) : 10, 15, 20, 25, 30, 40 ou 50. */
    static String force(int pct) { return "Elda_Fam_Force_" + pct; }
    /** Effet "garde" (-x % de degats subis) : 10, 20, 30, 40, 50 ou 60. */
    static String guard(int pct) { return "Elda_Fam_Garde_" + pct; }

    // ===================================================================== geometrie

    static Vector3d chest(Vector3d p) { return new Vector3d(p).add(0, 1, 0); }

    static Vector3d chestOf(Ref<EntityStore> e, ComponentAccessor<EntityStore> store) {
        Vector3d p = SpellFx.position(e, store);
        return p == null ? null : chest(p);
    }

    /** Ennemis dont le torse est a moins de r du centre (invocations du lanceur exclues par isEnemy). */
    static List<Ref<EntityStore>> sphere(Ref<EntityStore> caster, Vector3d center, double r, Store<EntityStore> store) {
        List<Ref<EntityStore>> out = new ArrayList<>();
        for (Ref<EntityStore> e : SpellFx.enemiesAround(caster, center, r + 1.5, store)) {
            Vector3d p = SpellFx.position(e, store);
            if (p == null || RuneSpellRuntime.isSummon(e)) continue;
            if (Math.min(p.distance(center), chest(p).distance(center)) <= r) out.add(e);
        }
        return out;
    }

    /** Ennemis dans un cone horizontal (demi-angle en degres) devant origin, jusqu'a range blocs. */
    static List<Ref<EntityStore>> cone(Ref<EntityStore> caster, Vector3d origin, Vector3d dir, double range, double halfDeg, Store<EntityStore> store) {
        Vector3d fwd = new Vector3d(dir.x, 0, dir.z);
        if (fwd.lengthSquared() < 1e-6) fwd.set(0, 0, 1);
        fwd.normalize();
        double cos = Math.cos(Math.toRadians(halfDeg));
        List<Ref<EntityStore>> out = new ArrayList<>();
        for (Ref<EntityStore> e : SpellFx.enemiesAround(caster, origin, range + 1.5, store)) {
            Vector3d p = SpellFx.position(e, store);
            if (p == null || RuneSpellRuntime.isSummon(e) || Math.abs(p.y - origin.y) > 3.5) continue;
            Vector3d to = new Vector3d(p.x - origin.x, 0, p.z - origin.z);
            double d = to.length();
            if (d > range) continue;
            if (d < 1.2 || to.normalize().dot(fwd) >= cos) out.add(e);
        }
        return out;
    }

    /** Ennemis le long d'un segment (torse a moins de width de l'axe). */
    static List<Ref<EntityStore>> line(Ref<EntityStore> caster, Vector3d from, Vector3d dir, double len, double width, Store<EntityStore> store) {
        Vector3d to = new Vector3d(from).add(new Vector3d(dir).normalize().mul(len));
        Vector3d mid = new Vector3d(from).add(to).mul(0.5);
        List<Ref<EntityStore>> out = new ArrayList<>();
        for (Ref<EntityStore> e : SpellFx.enemiesAround(caster, mid, len / 2 + width + 1.5, store)) {
            Vector3d p = SpellFx.position(e, store);
            if (p == null || RuneSpellRuntime.isSummon(e)) continue;
            if (Math.min(SpellFx.distanceToSegment(p, from, to), SpellFx.distanceToSegment(chest(p), from, to)) <= width) out.add(e);
        }
        return out;
    }

    /** Ennemi le plus proche de center (a moins de r), hors exclude. */
    static Ref<EntityStore> nearest(Ref<EntityStore> caster, Vector3d center, double r, Set<Ref<EntityStore>> exclude, Store<EntityStore> store) {
        Ref<EntityStore> best = null;
        double bestD = Double.MAX_VALUE;
        for (Ref<EntityStore> e : sphere(caster, center, r, store)) {
            if (exclude != null && exclude.contains(e)) continue;
            Vector3d p = SpellFx.position(e, store);
            double d = p == null ? Double.MAX_VALUE : p.distanceSquared(center);
            if (d < bestD) { bestD = d; best = e; }
        }
        return best;
    }

    /** Ennemi vise, sinon l'ennemi le plus proche devant le lanceur. */
    static Ref<EntityStore> target(Ref<EntityStore> caster, Store<EntityStore> store, double range) {
        Ref<EntityStore> t = SpellFx.targetEntity(caster, store, range);
        if (t != null) return t;
        Vector3d pos = SpellFx.position(caster, store);
        return pos == null ? null : SpellFx.nearestAhead(caster, pos, range, store);
    }

    /** Point au sol vise (bloc vise, sinon fallback blocs devant). */
    static Vector3d aim(Ref<EntityStore> caster, Store<EntityStore> store, double range) {
        return SpellFx.targetPoint(caster, store, range, Math.min(range, 10));
    }

    static boolean solid(World world, Vector3d p) {
        return world != null && WorldBlockUtil.isSolid(world, (int) Math.floor(p.x), (int) Math.floor(p.y), (int) Math.floor(p.z));
    }

    /** Dernier point libre (pieds et tete) sur le trajet from -> from + dir * dist, pour un bond ou un clignement. */
    static Vector3d freeAlong(World world, Vector3d from, Vector3d dir, double dist) {
        Vector3d d = new Vector3d(dir.x, 0, dir.z);
        if (d.lengthSquared() < 1e-6) return new Vector3d(from);
        d.normalize();
        Vector3d last = new Vector3d(from);
        for (double t = 0.5; t <= dist; t += 0.5) {
            Vector3d p = new Vector3d(from).add(new Vector3d(d).mul(t));
            if (solid(world, new Vector3d(p).add(0, 0.2, 0)) || solid(world, new Vector3d(p).add(0, 1.4, 0))) break;
            last = p;
        }
        return last;
    }

    // ===================================================================== etat des entites

    static boolean alive(Ref<EntityStore> e, ComponentAccessor<EntityStore> store) {
        return e != null && e.isValid() && store.getComponent(e, DeathComponent.getComponentType()) == null && !RuneSpellRuntime.isDying(e);
    }

    static boolean isPlayer(Ref<EntityStore> e, ComponentAccessor<EntityStore> store) {
        return e != null && e.isValid() && store.getComponent(e, Player.getComponentType()) != null;
    }

    static boolean crouching(Ref<EntityStore> e, ComponentAccessor<EntityStore> store) {
        var ms = e == null || !e.isValid() ? null : store.getComponent(e, com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent.getComponentType());
        return ms != null && ms.getMovementStates() != null && ms.getMovementStates().crouching;
    }

    static boolean onGround(Ref<EntityStore> e, ComponentAccessor<EntityStore> store) {
        var ms = e == null || !e.isValid() ? null : store.getComponent(e, com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent.getComponentType());
        return ms == null || ms.getMovementStates() == null || ms.getMovementStates().onGround;
    }

    /** Fraction des PV restants (0..1), 1 si inconnue. */
    static float hpFrac(Ref<EntityStore> e, ComponentAccessor<EntityStore> store) {
        try {
            EntityStatMap stats = store.getComponent(e, EntityStatsModule.get().getEntityStatMapComponentType());
            var h = stats != null ? stats.get(DefaultEntityStatTypes.getHealth()) : null;
            return h == null || h.getMax() <= 0 ? 1f : Math.max(0f, h.get() / h.getMax());
        } catch (Exception ex) { return 1f; }
    }

    /** PV maximum, virtuels pour un monstre a niveau (comme Effacement). */
    static float maxHp(Ref<EntityStore> e, ComponentAccessor<EntityStore> store) {
        try {
            EntityStatMap stats = store.getComponent(e, EntityStatsModule.get().getEntityStatMapComponentType());
            var h = stats != null ? stats.get(DefaultEntityStatTypes.getHealth()) : null;
            if (h == null || h.getMax() <= 0) return 100f;
            float max = h.getMax();
            MobLevelData mob = store.getComponent(e, EldaniorSystem.get().getMobLevelDataType());
            if (mob != null && mob.isStatsApplied()) max = MobVirtualHPSystem.getVirtualMaxHP(mob.getLevel(), max);
            return max;
        } catch (Exception ex) { return 100f; }
    }

    // ===================================================================== coups et soins

    /** Coup du lanceur : degats, recul optionnel, particule et son au torse de la cible. */
    static void hit(Ref<EntityStore> caster, Ref<EntityStore> e, String cause, float amount, Vector3d knockback, String fx, String sfx,
                    Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (!alive(e, store) || amount <= 0) { Degats.clear(); return; }    // nature du coup posee par Degats.zone/effet
        Vector3d c = chestOf(e, store);
        SpellFx.damage(caster, e, cause, amount, knockback, null, cb);
        if (c != null && fx != null) SpellFx.fx(fx, c, 1.0f, store, cb);
        if (c != null && sfx != null) SpellFx.sound(sfx, c, cb);
    }

    /** Coup "echo" (bonus d'un coup du lanceur) : marque pour ne pas etre recopie par les autres sorts. */
    static void echo(Ref<EntityStore> caster, Ref<EntityStore> e, String cause, float amount, CommandBuffer<EntityStore> cb) {
        if (e == null || !e.isValid() || amount < 0.5f) return;
        RuneSpellRuntime.markEcho(e, amount);
        SpellFx.damage(caster, e, cause, amount, null, null, cb);
    }

    /** Recul horizontal depuis from (force horizontale h, verticale up). */
    static Vector3d away(Vector3d from, Vector3d to, double h, double up) {
        Vector3d d = new Vector3d(to.x - from.x, 0, to.z - from.z);
        if (d.lengthSquared() < 1e-6) d.set(0, 0, 1);
        return d.normalize().mul(h).add(0, up, 0);
    }

    static void healPct(Ref<EntityStore> ref, float pct, ComponentAccessor<EntityStore> store) {
        SpellFx.restore(ref, DefaultEntityStatTypes.getHealth(), pct, store);
    }

    static void manaPct(Ref<EntityStore> ref, float pct, ComponentAccessor<EntityStore> store) {
        SpellFx.restore(ref, DefaultEntityStatTypes.getMana(), pct, store);
    }

    /** Retire un pourcentage des PV actuels (cout en vie d'une rune), sans jamais tuer. */
    static void bleedSelf(Ref<EntityStore> ref, float pctOfCurrent, ComponentAccessor<EntityStore> store) {
        try {
            EntityStatMap stats = store.getComponent(ref, EntityStatsModule.get().getEntityStatMapComponentType());
            var h = stats != null ? stats.get(DefaultEntityStatTypes.getHealth()) : null;
            if (h == null) return;
            float loss = Math.min(h.get() * pctOfCurrent, h.get() - 1f);
            if (loss > 0) stats.addStatValue(DefaultEntityStatTypes.getHealth(), -loss);
        } catch (Exception e) { EldaniorLogger.error("Kit: cout en vie", e); }
    }

    /** Remonte les PV a au moins pct des PV max (sauvetage d'un coup mortel). */
    static void hpAtLeast(Ref<EntityStore> ref, float pct, ComponentAccessor<EntityStore> store) {
        try {
            EntityStatMap stats = store.getComponent(ref, EntityStatsModule.get().getEntityStatMapComponentType());
            var h = stats != null ? stats.get(DefaultEntityStatTypes.getHealth()) : null;
            if (h != null) stats.setStatValue(DefaultEntityStatTypes.getHealth(), Math.max(h.get(), h.getMax() * pct));
        } catch (Exception e) { EldaniorLogger.error("Kit: sauvetage", e); }
    }

    /** Retire des PV sans source de degats (transfert d'un allie), jamais sous 1 PV. */
    static void drainHp(Ref<EntityStore> ref, float amount, ComponentAccessor<EntityStore> store) {
        try {
            EntityStatMap stats = store.getComponent(ref, EntityStatsModule.get().getEntityStatMapComponentType());
            var h = stats != null ? stats.get(DefaultEntityStatTypes.getHealth()) : null;
            if (h == null) return;
            float loss = Math.min(amount, h.get() - 1f);
            if (loss > 0) stats.addStatValue(DefaultEntityStatTypes.getHealth(), -loss);
        } catch (Exception e) { EldaniorLogger.error("Kit: transfert de degats", e); }
    }

    // ===================================================================== controles et buffs

    /** Pose un effet pour sec secondes (remplace celui en cours). */
    static void buff(Ref<EntityStore> e, String effectId, float sec, ComponentAccessor<EntityStore> cb) {
        if (e == null || !e.isValid()) return;
        try { EffectsManager.applyCustomEffect(e, effectId, sec, OverlapBehavior.OVERWRITE, cb); }
        catch (Exception ex) { EldaniorLogger.error("Kit: effet " + effectId, ex); }
    }

    static void unbuff(Ref<EntityStore> e, String effectId, ComponentAccessor<EntityStore> cb) {
        if (e == null || !e.isValid()) return;
        try { EffectsManager.removeEffect(e, effectId, cb); } catch (Exception ex) { EldaniorLogger.error("Kit: retrait " + effectId, ex); }
    }

    static void slow(Ref<EntityStore> e, float sec, ComponentAccessor<EntityStore> cb) { buff(e, SLOW, sec, cb); }

    static void stun(Ref<EntityStore> e, long ms, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (alive(e, store)) SpellFx.stun(e, STUN, ms, store, cb);
    }

    static void root(Ref<EntityStore> e, long ms, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (!alive(e, store)) return;
        buff(e, SLOW_HARD, ms / 1000f, cb);
        SpellFx.lockInPlace(e, ms, store);
    }

    /** Provocation : le monstre s'en prend a who (le lanceur ou une invocation). */
    static void taunt(Ref<EntityStore> e, Ref<EntityStore> who, double sec, Store<EntityStore> store) {
        if (!alive(e, store) || isPlayer(e, store)) return;
        NpcAttitudes.hostile(e, who, sec, store);
        CloneFx.mark(e, "LockedTarget", who, store);
    }

    /** Le monstre perd la trace du lanceur (comme le Voile de fumee). */
    static void lose(Ref<EntityStore> e, Ref<EntityStore> caster, double sec, Store<EntityStore> store) {
        if (!alive(e, store) || isPlayer(e, store)) return;
        if (NpcAttitudes.force(e, caster, Attitude.IGNORE, sec, store)) CloneFx.mark(e, "LockedTarget", null, store);
    }

    /** Bond ou ruee du lanceur : protection de chute et poussee. */
    static void dash(Ref<EntityStore> caster, Vector3d dir, double speed, double lift, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        SpellFx.protectFromFall(caster, 2_500, store);
        SpellFx.push(caster, new Vector3d(dir.x, 0, dir.z).normalize().mul(speed).add(0, lift, 0), false, cb);
    }

    /** Teleporte le lanceur en le tournant vers look (point regarde, peut etre null). */
    static void blink(Ref<EntityStore> caster, Vector3d to, Vector3d look, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        SpellFx.protectFromFall(caster, 2_000, store);
        var rot = look == null ? null : SpellFx.facing(new Vector3d(look).sub(to), false);
        SpellFx.teleport(caster, to, rot, store, cb);
    }

    /** Point juste derriere la cible (vu depuis from), ramene au sol si possible. */
    static Vector3d behind(Vector3d from, Vector3d target, double dist, World world) {
        Vector3d d = new Vector3d(target.x - from.x, 0, target.z - from.z);
        if (d.lengthSquared() < 1e-6) d.set(0, 0, 1);
        Vector3d p = new Vector3d(target).add(d.normalize().mul(dist));
        if (world != null && (solid(world, new Vector3d(p).add(0, 0.2, 0)) || solid(world, new Vector3d(p).add(0, 1.4, 0)))) return new Vector3d(target);
        return p;
    }

    // ===================================================================== visuels

    static void ring(String fx, Vector3d center, double r, int n, float scale, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        double off = ThreadLocalRandom.current().nextDouble(Math.PI);
        for (int i = 0; i < n; i++) {
            double a = off + i * Math.PI * 2 / n;
            SpellFx.fx(fx, new Vector3d(center).add(Math.cos(a) * r, 0.2, Math.sin(a) * r), scale, store, cb);
        }
    }

    /** Particules semees au hasard dans un disque. */
    static void scatter(String fx, Vector3d center, double r, int n, float scale, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        for (int i = 0; i < n; i++) {
            double a = rng.nextDouble(Math.PI * 2), d = r * Math.sqrt(rng.nextDouble());
            SpellFx.fx(fx, new Vector3d(center).add(Math.cos(a) * d, 0.3 + rng.nextDouble(1.2), Math.sin(a) * d), scale, store, cb);
        }
    }

    /** Trainee de particules le long d'un segment. */
    static void trail(String fx, Vector3d a, Vector3d b, double step, float scale, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        double len = a.distance(b);
        if (len < 1e-3) return;
        for (double t = 0; t <= len; t += step)
            SpellFx.fx(fx, new Vector3d(a).lerp(b, t / len), scale, store, cb);
    }

    // ===================================================================== briques d'instance

    /** Sort qui dure : pulse() toutes les everyMs (true = fini plus tot), done() a la fin normale. */
    abstract static class Timed implements RuneSpell.Instance {
        final long startAt, durationMs, everyMs;
        long lastPulse;

        Timed(long durationMs, long everyMs) {
            this.startAt = System.currentTimeMillis();
            this.durationMs = durationMs;
            this.everyMs = everyMs;
            this.lastPulse = everyMs > 0 ? startAt - everyMs : startAt;
        }

        long elapsed(long now) { return now - startAt; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (SpellFx.position(caster, store) == null) return true;
            if (now - startAt >= durationMs) { done(caster, store, cb); return true; }
            if (frame(caster, now, store, cb)) return true;
            if (everyMs > 0 && now - lastPulse >= everyMs) {
                lastPulse = now;
                if (pulse(caster, now, store, cb)) { done(caster, store, cb); return true; }
            }
            return false;
        }

        /** A chaque tick (true = fini plus tot, sans done()). */
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) { return false; }

        boolean pulse(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) { return false; }

        void done(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {}
    }

    /** Fenetre qui reagit aux coups du lanceur (memorises pendant les degats, traites au tick suivant). */
    abstract static class Window extends Timed {
        record Hit(Ref<EntityStore> target, float amount) {}
        private final Queue<Hit> hits = new ConcurrentLinkedQueue<>();

        Window(long durationMs, long everyMs) { super(durationMs, everyMs); }

        @Override
        public void onOwnerHit(Ref<EntityStore> target, float amount) {
            if (hits.size() < 32) hits.add(new Hit(target, amount));
        }

        @Override
        boolean frame(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            for (Hit h = hits.poll(); h != null; h = hits.poll()) {
                if (h.target != null && h.target.isValid() && onHit(caster, h.target, h.amount, now, store, cb)) return true;
            }
            return false;
        }

        /** Coup du lanceur (true = la fenetre se ferme). */
        boolean onHit(Ref<EntityStore> caster, Ref<EntityStore> target, float amount, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) { return false; }
    }

    /** Degats sur la duree (saignement, poison, brulure...) : une impulsion toutes les 0,5 s. */
    static final class Dots {
        static final class Dot {
            final Ref<EntityStore> target;
            float perTick;
            int left;
            final String cause, fx;
            Dot(Ref<EntityStore> target, float perTick, int left, String cause, String fx) {
                this.target = target; this.perTick = perTick; this.left = left; this.cause = cause; this.fx = fx;
            }
        }
        final List<Dot> list = new ArrayList<>();
        long last = System.currentTimeMillis();

        /** Ajoute ou rafraichit (garde le plus fort) les degats sur la duree d'une cible. */
        void add(Ref<EntityStore> target, float perTick, int ticks, String cause, String fx) {
            for (Dot d : list) if (d.target.equals(target)) { d.perTick = Math.max(d.perTick, perTick); d.left = Math.max(d.left, ticks); return; }
            list.add(new Dot(target, perTick, ticks, cause, fx));
        }

        boolean has(Ref<EntityStore> target) {
            for (Dot d : list) if (d.target.equals(target)) return true;
            return false;
        }

        /** Avance ; renvoie true s'il ne reste rien. onKill (optionnel) : cible tuee par la DoT. */
        boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (now - last < 500) return list.isEmpty();
            last = now;
            for (Iterator<Dot> it = list.iterator(); it.hasNext(); ) {
                Dot d = it.next();
                if (d.left-- <= 0 || !alive(d.target, store)) { it.remove(); continue; }
                Vector3d c = chestOf(d.target, store);
                SpellFx.damage(caster, d.target, d.cause, Degats.effet(d.perTick), null, null, cb);
                if (c != null && d.fx != null) SpellFx.fx(d.fx, c, 0.7f, store, cb);
            }
            return list.isEmpty();
        }
    }

    /** Instance qui ne fait que porter des degats sur la duree. */
    static final class DotOnly implements RuneSpell.Instance {
        final Dots dots;
        DotOnly(Dots dots) { this.dots = dots; }
        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            return dots.tick(caster, now, store, cb);
        }
    }

    /**
     * Charge du lanceur droit devant (poussee entretenue, comme la Ruee) : chaque ennemi rencontre est frappe une fois
     * (onHit) ; s'arrete apres range blocs, contre un mur, ou au premier ennemi si stopOnHit.
     */
    abstract static class Charge implements RuneSpell.Instance {
        final Vector3d origin, dir, last;
        final double range, speed, hitRadius;
        final boolean stopOnHit;
        final Set<Ref<EntityStore>> hit = new HashSet<>();
        final long startAt = System.currentTimeMillis();
        long lastMoved = startAt, lastFx;

        Charge(Vector3d origin, Vector3d dir, double range, double speed, double hitRadius, boolean stopOnHit) {
            this.origin = new Vector3d(origin); this.dir = new Vector3d(dir.x, 0, dir.z).normalize(); this.last = new Vector3d(origin);
            this.range = range; this.speed = speed; this.hitRadius = hitRadius; this.stopOnHit = stopOnHit;
        }

        /** A appeler dans start : protection de chute et premiere poussee. */
        Charge launch(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            SpellFx.protectFromFall(caster, 2_500, store);
            SpellFx.push(caster, new Vector3d(dir).mul(speed).add(0, 1.2, 0), false, cb);
            return this;
        }

        abstract void onHit(Ref<EntityStore> caster, Ref<EntityStore> e, Vector3d at, Store<EntityStore> store, CommandBuffer<EntityStore> cb);

        void onEnd(Ref<EntityStore> caster, Vector3d at, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {}

        String trailFx() { return "Gaia_Dust_Burst"; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            Vector3d pos = SpellFx.position(caster, store);
            if (pos == null) return true;
            boolean over = now - startAt > (long) (range / speed * 1000) + 600 || SpellFx.horizontalDistance(pos, origin) >= range;
            if (SpellFx.horizontalDistance(pos, last) >= 0.05) lastMoved = now;
            else if (now - lastMoved >= 200 && now - startAt > 150) over = true;
            last.set(pos);
            if (now - lastFx >= 80) { lastFx = now; SpellFx.fx(trailFx(), pos, 0.45f, store, cb); }
            Vector3d front = chest(pos).add(new Vector3d(dir).mul(0.8));
            for (Ref<EntityStore> e : sphere(caster, front, hitRadius, store)) {
                if (!hit.add(e)) continue;
                onHit(caster, e, pos, store, cb);
                if (stopOnHit) over = true;
            }
            if (over) {
                SpellFx.push(caster, new Vector3d(dir).mul(1.0), false, cb);
                onEnd(caster, pos, store, cb);
                return true;
            }
            if (now - startAt >= 120) SpellFx.push(caster, new Vector3d(dir).mul(speed).add(0, -1.5, 0), false, cb);
            return false;
        }
    }

    /** Projectile porte par un modele (Projectile_Config_*) et deplace par le code. */
    static final class Bolt {
        interface OnHit { boolean hit(Ref<EntityStore> target, Vector3d at, Store<EntityStore> store, CommandBuffer<EntityStore> cb); }
        interface OnEnd { void end(Vector3d at, Store<EntityStore> store, CommandBuffer<EntityStore> cb); }

        final Vector3d pos, dir;
        final double speed, hitRadius;
        double left;
        final String carrier, trailFx;
        final Set<Ref<EntityStore>> touched = new HashSet<>();
        OnHit onHit;
        OnEnd onEnd;
        Ref<EntityStore> model;
        Ref<EntityStore> homing;
        boolean done, stopAtWalls = true;
        long lastTrail;

        Bolt(String carrier, Vector3d from, Vector3d dir, double speed, double range, double hitRadius, String trailFx) {
            this.carrier = carrier; this.pos = new Vector3d(from); this.dir = new Vector3d(dir).normalize();
            this.speed = speed; this.left = range; this.hitRadius = hitRadius; this.trailFx = trailFx;
        }

        /** Avance de dt secondes ; renvoie true quand le projectile est fini. */
        boolean step(Ref<EntityStore> caster, double dt, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (done) return true;
            if (model == null && carrier != null) {
                model = SpellFx.spawnModel(caster, carrier, pos, dir, cb);
                SpellFx.notSaved(model, store, cb);
            }
            if (homing != null) {
                Vector3d c = chestOf(homing, store);
                if (c != null && alive(homing, store)) dir.lerp(new Vector3d(c).sub(pos).normalize(), Math.min(1.0, dt * 6)).normalize();
            }
            double move = Math.min(left, speed * dt);
            World world = SpellFx.world(store);
            int n = Math.max(1, (int) Math.ceil(move / 0.5));
            for (int i = 0; i < n; i++) {
                pos.add(new Vector3d(dir).mul(move / n));
                left -= move / n;
                if (stopAtWalls && solid(world, pos)) return finish(store, cb);
                for (Ref<EntityStore> e : SpellFx.enemiesAround(caster, pos, hitRadius + 1.5, store)) {
                    if (touched.contains(e) || RuneSpellRuntime.isSummon(e)) continue;
                    Vector3d p = SpellFx.position(e, store);
                    if (p == null || SpellFx.distanceToSegment(pos, p, new Vector3d(p).add(0, 1.8, 0)) > hitRadius) continue;
                    touched.add(e);
                    if (onHit == null || onHit.hit(e, new Vector3d(pos), store, cb)) return finish(store, cb);
                }
            }
            long now = System.currentTimeMillis();
            if (trailFx != null && now - lastTrail >= 60) { lastTrail = now; SpellFx.fx(trailFx, pos, 0.5f, store, cb); }
            if (model != null) SpellFx.hold(model, pos, SpellFx.facing(dir, true), store);
            return left <= 0 ? finish(store, cb) : false;
        }

        private boolean finish(Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            done = true;
            if (onEnd != null) onEnd.end(new Vector3d(pos), store, cb);
            SpellFx.remove(model, cb);
            model = null;
            return true;
        }

        void remove(CommandBuffer<EntityStore> cb) { SpellFx.remove(model, cb); model = null; done = true; }

        void abort() { RuneSpellRuntime.removeLater(model); }
    }

    /**
     * Meute de betes invoquees (vrais PNJ Eldanior_Summon_*, pilotes par SummonPack) avec frappes commandees : la rune
     * garde la main sur les degats (strike) au lieu de dependre de l'attaque vanilla de la bete.
     */
    static final class Pack {
        final SummonPack pack;
        final double range;
        final List<Float> damage = new ArrayList<>();
        final List<Double> reach = new ArrayList<>();
        Ref<EntityStore> focus;
        long lastDrive;

        Pack(Ref<EntityStore> caster, String fxGone, double range) { this.pack = new SummonPack(caster, fxGone); this.range = range; }

        /** Invoque une bete (role) a at, tournee vers look ; elle frappe pour dmg a reach blocs (strike). */
        SummonPack.Member add(World world, String role, Vector3d at, Vector3d look, float maxHp, String effectId, float dmg, double reachBlocks, long now) {
            Vector3d g = SpellFx.ground(world, new Vector3d(at).add(0, 1.5, 0));
            Vector3d p = g != null ? g : new Vector3d(at);
            Vector3d dir = look != null ? new Vector3d(look).sub(p) : new Vector3d(0, 0, 1);
            damage.add(dmg);
            reach.add(reachBlocks);
            return pack.spawn(world, role, p, SpellFx.facing(dir.lengthSquared() > 1e-4 ? dir : new Vector3d(0, 0, 1), false), maxHp, effectId, now);
        }

        /** Pilote la meute (toutes les 0,5 s) autour de center ; renvoie le nombre de betes encore la. */
        int drive(Vector3d center, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            if (now - lastDrive < 500) return alive();
            lastDrive = now;
            if (focus != null && Kit.alive(focus, store)) for (SummonPack.Member m : pack.members) if (m.target == null) m.target = focus;
            return pack.tick(center, range, now, store, cb);
        }

        int alive() { int n = 0; for (SummonPack.Member m : pack.members) if (!m.gone) n++; return n; }

        /** Frappes commandees : chaque bete au contact de sa cible la frappe ; onStrike (optionnel) recoit (bete, cible). */
        int strike(Ref<EntityStore> caster, String cause, String fx, String sfx, java.util.function.BiConsumer<Integer, Ref<EntityStore>> onStrike,
                   Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            int n = 0;
            for (int i = 0; i < pack.members.size(); i++) {
                SummonPack.Member m = pack.members.get(i);
                Ref<EntityStore> t = m.target;
                if (m.gone || m.ref() == null || damage.get(i) <= 0 || !Kit.alive(t, store)) continue;
                Vector3d bp = SpellFx.position(m.ref(), store), tp = SpellFx.position(t, store);
                if (bp == null || tp == null || bp.distance(tp) > reach.get(i) + 1.0) continue;
                hit(caster, t, cause, damage.get(i), null, fx, n == 0 ? sfx : null, store, cb);
                if (onStrike != null) onStrike.accept(i, t);
                n++;
            }
            return n;
        }

        /** Position de la bete i (null si absente). */
        Vector3d pos(int i, Store<EntityStore> store) {
            SummonPack.Member m = pack.members.get(i);
            return m.gone ? null : SpellFx.position(m.ref(), store);
        }

        boolean present(int i) { SummonPack.Member m = pack.members.get(i); return !m.gone && m.ref() != null && m.ref().isValid(); }

        void cleanup(CommandBuffer<EntityStore> cb) { pack.cleanup(cb); }

        void abort() { pack.abort(); }
    }

    /**
     * Bete volante invoquee (faucon, wyverne) : modele deplace par le code, qui tournoie au-dessus d'un point d'ancrage
     * et pique sur une proie quand on le lui demande (dive) ; tick renvoie la proie au moment ou elle est atteinte.
     */
    static final class Flyer {
        static final long DIVE_MS = 450, BACK_MS = 500;
        final Ref<EntityStore> model;
        final Vector3d pos, from = new Vector3d();
        final double height, radius;
        Ref<EntityStore> prey;
        long diveStart = -1;
        boolean struck;

        Flyer(String modelId, float scale, Vector3d at, double height, double radius, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            this.pos = new Vector3d(at).add(0, height, 0);
            this.height = height;
            this.radius = radius;
            this.model = SpellFx.spawnStatic(modelId, scale, pos, null, store, cb);
        }

        /** Lance un pique sur prey (ignore s'il pique deja). */
        boolean dive(Ref<EntityStore> target, long now) {
            if (diveStart >= 0 || target == null) return false;
            prey = target; diveStart = now; struck = false; from.set(pos);
            return true;
        }

        /** Avance ; renvoie la proie a l'instant ou le pique l'atteint (une fois par pique), sinon null. */
        Ref<EntityStore> tick(Vector3d anchor, long now, Store<EntityStore> store) {
            Ref<EntityStore> reached = null;
            Vector3d goal;
            if (diveStart < 0) {
                double a = now / 700.0;
                goal = new Vector3d(anchor).add(Math.cos(a) * radius, height, Math.sin(a) * radius);
                goal = new Vector3d(pos).lerp(goal, 0.2);
            } else {
                long t = now - diveStart;
                Vector3d c = chestOf(prey, store);
                if (c == null) { diveStart = -1; return null; }
                if (t < DIVE_MS) goal = new Vector3d(from).lerp(c, t / (double) DIVE_MS);
                else {
                    if (!struck) { struck = true; reached = prey; from.set(c); }
                    if (t < DIVE_MS + BACK_MS) goal = new Vector3d(from).lerp(new Vector3d(anchor).add(0, height, 0), (t - DIVE_MS) / (double) BACK_MS);
                    else { diveStart = -1; goal = new Vector3d(pos); }
                }
            }
            Vector3d dir = new Vector3d(goal).sub(pos);
            pos.set(goal);
            SpellFx.hold(model, pos, dir.lengthSquared() > 1e-4 ? SpellFx.facing(dir, true) : null, store);
            return reached;
        }

        void remove(CommandBuffer<EntityStore> cb) { SpellFx.remove(model, cb); }

        void abort() { RuneSpellRuntime.removeLater(model); }
    }

    /** Fait avancer une liste de projectiles ; renvoie true s'il en reste en vol. */
    static boolean stepAll(List<Bolt> bolts, Ref<EntityStore> caster, double dt, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        boolean flying = false;
        for (int i = 0; i < bolts.size(); i++) {
            Bolt b = bolts.get(i);
            if (b.done) continue;
            b.step(caster, dt, store, cb);
            flying |= !b.done;
        }
        return flying;
    }

    /** Volee de projectiles (lances d'un coup ou echelonnes) geree comme une instance. */
    static class Volley implements RuneSpell.Instance {
        final List<Bolt> bolts = new ArrayList<>();
        final List<Long> launchAt = new ArrayList<>();
        final Dots dots = new Dots();
        long last = System.currentTimeMillis();
        final long maxMs;
        final long startAt = last;

        Volley(long maxMs) { this.maxMs = maxMs; }

        Volley add(Bolt b, long delayMs) { bolts.add(b); launchAt.add(startAt + delayMs); return this; }

        @Override
        public boolean tick(Ref<EntityStore> caster, long now, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
            double dt = Math.min(0.2, (now - last) / 1000.0);
            last = now;
            boolean pending = false;
            for (int i = 0; i < bolts.size(); i++) {
                Bolt b = bolts.get(i);
                if (b.done) continue;
                pending = true;
                if (now < launchAt.get(i)) continue;
                b.step(caster, dt, store, cb);
            }
            boolean dotsDone = dots.tick(caster, now, store, cb);
            return (!pending && dotsDone) || now - startAt > maxMs;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) { for (Bolt b : bolts) b.remove(cb); }

        @Override
        public void abort() { for (Bolt b : bolts) b.abort(); }
    }
}
