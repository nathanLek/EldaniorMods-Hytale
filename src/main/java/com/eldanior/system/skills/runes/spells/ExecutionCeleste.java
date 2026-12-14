package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.classes.definitions.luo.VoieMartiale;
import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.config.Effects.EffectsManager;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.protocol.ChangeVelocityType;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.VelocityThresholdStyle;
import com.hypixel.hytale.protocol.packets.interface_.NotificationStyle;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAttachment;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.knockback.KnockbackComponent;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerSkinComponent;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.splitvelocity.VelocityConfig;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static com.eldanior.system.skills.runes.spells.ExecTrajectoires.HANDLE;
import static com.eldanior.system.skills.runes.spells.ExecTrajectoires.LEFT_HAND;
import static com.eldanior.system.skills.runes.spells.ExecTrajectoires.MID;
import static com.eldanior.system.skills.runes.spells.ExecTrajectoires.RIGHT_HAND;
import static com.eldanior.system.skills.runes.spells.ExecTrajectoires.TIP;
import static com.eldanior.system.skills.runes.spells.ExecTrajectoires.ms;
import com.eldanior.system.util.Inv;

/**
 * 1er Mouvement du Clan Luo : Execution Celeste, « Art du sabre — Voie du Iaijutsu ». Refait le 2026-11-29 d'apres la
 * description detaillee de l'utilisateur : un geste par rang martial, chaque phase (posture, concentration, degainage,
 * coupes, fin, rengainage) a sa propre animation (scripts/artefacts/execution_anims.py) et ses effets, declenches a
 * l'image exacte. Les trainees lumineuses suivent la vraie trajectoire de la lame (ExecTrajectoires).
 *
 *  1 Apprenti — Iaijutsu elementaire : une coupe horizontale de la hanche gauche vers la droite, cone court.
 *  2 Disciple — Iaijutsu renforce : deux coupes (horizontale, remontee en diagonale) qui forment une croix doree.
 *  3 Expert — Pas du sabre : ruee qui traverse la ligne, trois coupes pendant le deplacement, images remanentes.
 *  4 Maitre — Epees de Ki : deux epees derriere les epaules, ruee, la main gauche designe, des epees encerclent chaque ennemi
 *    traverse (trois hauteurs) et convergent au geste de fermeture.
 *  5 Grand Maitre — Pluie de lames celestes : degainage partiel, un arsenal de quatre rangees d'epees se materialise au-dessus
 *    de la zone visee, la lame levee le fige, abaissee il le fait tomber.
 *  6 Saint — Mille reflets du sabre : quelques centimetres de lame ; des projections du joueur (katana en main) entourent la
 *    zone, reliees par la foudre doree, et coupent toutes ensemble dans des directions differentes.
 *  7 Maitre Supreme — Jugement des mille lames : immobile, yeux fermes ; une immense lame de Ki se forme dans son dos, le
 *    domaine s'etend, le temps se suspend, toutes les coupes apparaissent au meme instant, la lame divine se dissipe.
 *  (8 : Dieu Martial, PNJ seulement : geste du Maitre Supreme.)
 *
 * Execution : un ennemi sous le seuil du rang (10 a 25 % de vie) apres la derniere coupe est decapite. Joueurs : degats
 * seulement. Gros monstres (2 000 PV et plus) : jamais executes, degats x2 a la place. Degats x la puissance du katana.
 */
public final class ExecutionCeleste implements RuneSpell {

    // ===== Reglages (equilibrage), indices = palier - 1 =====
    static final String[] NAMES = {"Exécution Céleste — Iaijutsu élémentaire", "Exécution Céleste — Iaijutsu renforcé",
            "Exécution Céleste — Pas du sabre", "Exécution Céleste — Épées de Ki", "Exécution Céleste — Pluie de lames célestes",
            "Exécution Céleste — Mille reflets du sabre", "Exécution Céleste — Jugement des mille lames",
            "Exécution Céleste — Jugement des mille lames"};
    /** Degats totaux d'un ennemi touche par tout le geste (avant la puissance du katana). */
    static final float[] DAMAGE = {40, 55, 80, 100, 125, 160, 200, 260};
    /** Portee (1-2 : cone, 3-4 : ruee) ou rayon de la zone (5-8). */
    static final double[] REACH = {3.5, 4.5, 8, 10, 8, 11, 15, 15};
    static final double[] CONE = {40, 35};
    static final int[] MAX_TARGETS = {0, 0, 0, 0, 10, 10, 64, 64};
    static final float[] EXECUTE = {0.10f, 0.12f, 0.15f, 0.15f, 0.18f, 0.20f, 0.22f, 0.25f};
    static final float BIG_HP = 2_000f;

    // ===== Assets =====
    static final String SET_DRAWN = "Tenryumaru_Degainee", SET_SHEATHED = "Tenryumaru_Fourreau";
    static final String GHOST_CARRIER = "Projectile_Config_Chronos_Ghost", GHOST_EFFECT = "Execution_Remanence";
    static final String ROOT_EFFECT = "Execution_Ancrage", MARK_EFFECT = "Execution_Cible", SUSPEND_EFFECT = "Execution_Suspension";
    // Particules choisies pour rester realistes (2026-11-29) : impacts d'epee vanilla, poussiere au sol, croissant d'air ;
    // plus d'anneau qui grandit, de colonne ni d'eclat lumineux autour du joueur.
    static final String FX_SLASH = "Impact_Sword_Charged", FX_HIT = "Impact_Sword_Basic_New", FX_CRIT = "Impact_Critical";
    static final String FX_DUST = "Block_Land_Hard_Dust", FX_AIR = "Daggers_Signature_Slash";
    static final String FX_GOLD = "Execution_Trainee", FX_WHITE = "Execution_Ki_Blanc", FX_SPARK = "Execution_Eclair_Or";
    static final String SFX_IMBUE = "SFX_Ability_Wind_Strike_Imbue", SFX_SLASH = "SFX_Ability_Wind_Strike_Slash",
            SFX_LUNGE = "SFX_Light_Melee_T2_Lunge", SFX_IMPACT = "SFX_Longsword_Special_Impact", SFX_HIT = "SFX_Sword_T2_Impact",
            SFX_THUNDER = "SFX_Global_Weather_Thunder", SFX_SUSPEND = "SFX_Void_Eviction", SFX_CRACK = "SFX_Ability_Charged_Shot_Crack",
            SFX_CLICK = "SFX_Skeleton_Elite_Dual_Sword_Equip";
    /** Coupes des projections (Saint, Maitre Supreme) : horizontale, revers, diagonale, remontee, verticale, croix. */
    static final String[] GHOST_CUTS = {"ExecApprentiCoupe", "LuoCoup1", "LuoCoup2", "LuoCoup3", "LuoCoup4", "ExecDiscipleCoupes"};

    @Override public String id() { return "ExecutionCeleste"; }

    @Override
    public Instance start(Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Vector3d pos = SpellFx.position(caster, store);
        if (pos == null) return null;
        LuoKatanas.Katana k = Percee.held(caster, store);
        if (k == null) {
            MartialKi.notify(caster, store, "<color:gray>L'Exécution Céleste se porte un katana du clan en main.</color>", NotificationStyle.Warning);
            return null;
        }
        int t = Math.clamp(BokkenSignature.tier(caster, store), 1, 8);
        MartialKi.notify(caster, store, "<color:gold>" + NAMES[t - 1] + "</color> <color:gray>— " + VoieMartiale.className(Math.min(t, 7)) + "</color>",
                NotificationStyle.Default);
        TenryumaruSystem.drawn(caster);                                          // pas de rengainage automatique pendant le geste
        SpellFx.protectFromFall(caster, 5_000, store);
        Cut cut = new Cut(caster, k, t, Percee.power(k), System.currentTimeMillis(), store);
        cut.plan(store);
        return cut;
    }

    // ===================================================================================================================

    /** Action programmee a un instant du geste. */
    interface Act { void run(long now, Store<EntityStore> s, CommandBuffer<EntityStore> b); }
    record Step(long at, Act act) {}

    /** Effet continu : avance a chaque tick, true quand il est fini. */
    interface Fx { boolean tick(long now, Store<EntityStore> s, CommandBuffer<EntityStore> b); }

    /** Image remanente : porteur habille du lanceur (katana en main), pose fixe, animation changeable. */
    static final class Ghost {
        final Ref<EntityStore> ref;
        final Vector3d pos, look;
        final Rotation3f rot;
        long until;
        String anim;
        boolean crouch, dressed;
        Ghost(Ref<EntityStore> ref, Vector3d pos, Vector3d look, long until, String anim) {
            this.ref = ref; this.pos = pos; this.look = look; this.rot = SpellFx.facing(look, false); this.until = until; this.anim = anim;
        }
    }

    /** Epee de Ki : apparait (particules qui se rassemblent), pivote puis se stabilise, et peut foncer vers un point. */
    static final class Sword {
        Vector3d pos, aim, curve, from;              // curve : decalage lateral de la trajectoire courbe (null : droite)
        Ref<EntityStore> target;                     // ennemi vise (degats a l'impact), sinon null
        long appearAt, moveAt = -1, moveMs = 150, freezeAt = -1;
        float scale = 1f, damage;
        boolean gathered, impacted, ground;
        Sword(Vector3d pos, Vector3d aim, long appearAt) { this.pos = pos; this.aim = aim; this.appearAt = appearAt; }
    }

    static final class Cut implements Instance {
        final Ref<EntityStore> caster;
        final LuoKatanas.Katana katana;
        final int tier, gesture;
        final float power;
        final long startAt;
        final Model model, armed;
        final com.hypixel.hytale.protocol.PlayerSkin skin;
        final List<Step> steps = new ArrayList<>();
        final List<Fx> fxs = new ArrayList<>();
        final List<Ghost> ghosts = new ArrayList<>();
        final List<Sword> swords = new ArrayList<>();
        final List<Ref<EntityStore>> victims = new ArrayList<>();
        final List<Ref<EntityStore>> hitOnce = new ArrayList<>();
        final Vector3d fwd, origin;
        Vector3d zone;
        long intangibleUntil, endAt;
        int tickCount;
        boolean sheatheAtEnd, rooted;
        long bladeFrom = -1, bladeTilt = -1, bladeSlash = -1, bladeFade = -1;   // lame divine du Maitre Supreme

        Cut(Ref<EntityStore> caster, LuoKatanas.Katana katana, int tier, float power, long now, Store<EntityStore> s) {
            this.caster = caster; this.katana = katana; this.tier = tier; this.gesture = Math.min(tier, 7); this.power = power;
            this.startAt = now;
            ModelComponent mc = s.getComponent(caster, ModelComponent.getComponentType());
            PlayerSkinComponent sk = s.getComponent(caster, PlayerSkinComponent.getComponentType());
            this.model = mc != null ? mc.getModel() : null;
            this.armed = armedModel(model, katana);
            this.skin = sk != null ? sk.getPlayerSkin() : null;
            this.fwd = flat(SpellFx.lookDirection(caster, s));
            this.origin = SpellFx.position(caster, s);
            this.zone = new Vector3d(origin);
        }

        float dmg() { return DAMAGE[tier - 1] * power; }

        void at(long ms, Act a) { steps.add(new Step(startAt + ms, a)); }

        void later(long when, Act a) {
            steps.add(new Step(when, a));
            steps.sort(Comparator.comparingLong(Step::at));
        }

        // ===============================================================================================================
        // Chronologies
        // ===============================================================================================================
        void plan(Store<EntityStore> s) {
            switch (gesture) {
                case 1 -> apprenti();
                case 2 -> disciple();
                case 3 -> expert();
                case 4 -> maitre();
                case 5 -> grandMaitre(s);
                case 6 -> saint();
                default -> supreme();
            }
            steps.sort(Comparator.comparingLong(Step::at));
            endAt = steps.isEmpty() ? startAt : steps.get(steps.size() - 1).at();
        }

        // ----- 1. Apprenti : une coupe horizontale -----
        private void apprenti() {
            final long draw = ms(36);
            final int cut = ExecTrajectoires.event("ApprentiCut", 10), click = ExecTrajectoires.event("ApprentiClick", 64);
            at(0, (n, s, b) -> { root(b, draw + ms(click) + 100); play(s, "ExecApprentiPosture"); });
            for (long t = 300; t < draw; t += 100)                                // concentration : sobre
                at(t, (n, s, b) -> {
                    handFx("ExecApprentiPosture", 30, RIGHT_HAND, FX_WHITE, 0.35f, s, b);
                    handFx("ExecApprentiPosture", 30, HANDLE, FX_GOLD, 0.3f, s, b);
                });
            at(draw, (n, s, b) -> { drawBlade(s); play(s, "ExecApprentiCoupe"); bladeTrail("Apprenti", "ExecApprentiCoupe", n, 5, 14, s, b); });
            at(draw + ms(cut), (n, s, b) -> {
                Vector3d feet = feet(s);
                SpellFx.sound(SFX_SLASH, feet, b);
                for (Ref<EntityStore> e : cone(feet, fwd, REACH[0], CONE[0], s)) {
                    strike(e, dmg(), new Vector3d(fwd).mul(2.0).add(0, 0.4, 0), s, b);
                    hitFx(e, s, b);
                    victims.add(e);
                }
            });
            at(draw + ms(cut) + 30, (n, s, b) -> airCut(feet(s), 1.6, 0f, 0.8f, s, b));   // l'air fendu dans le sens de la coupe
            at(draw + ms(cut) + 100, (n, s, b) -> executions(s, b));
            at(draw + ms(click), (n, s, b) -> { SpellFx.sound(SFX_CLICK, feet(s), b); snapSheath(s); });
        }

        // ----- 2. Disciple : croix doree -----
        private void disciple() {
            final long draw = ms(33);
            final int c1 = ExecTrajectoires.event("DiscipleCuts", 0, 7), c2 = ExecTrajectoires.event("DiscipleCuts", 1, 16);
            final int click = ExecTrajectoires.event("DiscipleClick", 56);
            at(0, (n, s, b) -> { root(b, draw); play(s, "ExecDisciplePosture"); });
            for (long t = 160; t < draw; t += 90)                                 // Ki : bras blancs, or qui monte des pieds
                at(t, (n, s, b) -> {
                    handFx("ExecDisciplePosture", 30, RIGHT_HAND, FX_WHITE, 0.45f, s, b);
                    handFx("ExecDisciplePosture", 30, LEFT_HAND, FX_WHITE, 0.35f, s, b);
                    handFx("ExecDisciplePosture", 30, HANDLE, FX_GOLD, 0.4f, s, b);
                    var r = ThreadLocalRandom.current();
                    SpellFx.fx(FX_GOLD, new Vector3d(feet(s)).add(r.nextDouble(-0.4, 0.4), 0.1 + r.nextDouble(0.3), r.nextDouble(-0.4, 0.4)), 0.4f, s, b);
                });
            at(draw, (n, s, b) -> {
                unroot(b);
                drawBlade(s);
                play(s, "ExecDiscipleCoupes");
                bladeTrail("Disciple", "ExecDiscipleCoupes", n, 4, 21, s, b);
            });
            at(draw + ms(3), (n, s, b) -> {                                       // demi-pas : le pied arriere pousse le sol
                SpellFx.push(caster, new Vector3d(fwd).mul(4.0), false, b);
                SpellFx.fx(FX_DUST, new Vector3d(feet(s)).add(new Vector3d(fwd).mul(-0.3)), 0.5f, s, b);
            });
            at(draw + ms(c1), (n, s, b) -> discipleHit(0.5f, s, b));
            at(draw + ms(c2), (n, s, b) -> discipleHit(0.5f, s, b));
            at(draw + ms(21), (n, s, b) -> executions(s, b));                     // le ruban garde les deux arcs : une croix
            at(draw + ms(click), (n, s, b) -> {
                SpellFx.sound(SFX_CLICK, feet(s), b);
                snapSheath(s);
            });
        }

        private void discipleHit(float share, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
            Vector3d feet = feet(s);
            SpellFx.sound(SFX_SLASH, feet, b);
            for (Ref<EntityStore> e : cone(feet, fwd, REACH[1], CONE[1], s)) {
                strike(e, dmg() * share, new Vector3d(fwd).mul(1.2).add(0, 0.3, 0), s, b);
                hitFx(e, s, b);
                if (!big(e, s)) SpellFx.lockInPlace(e, 250, s);                  // les faibles sont interrompus
                if (!victims.contains(e)) victims.add(e);
            }
        }

        // ----- 3. Expert : pas du sabre -----
        private void expert() {
            final long go = ms(39);
            final int d0 = ExecTrajectoires.event("ExpertDash", 0, 4), d1 = ExecTrajectoires.event("ExpertDash", 1, 32);
            final int click = ExecTrajectoires.event("ExpertClick", 84);
            final Vector3d[] path = new Vector3d[2];
            at(0, (n, s, b) -> { root(b, go); play(s, "ExecExpertPosture"); });
            for (long t = 350; t < go; t += 80)                                   // le Ki remonte des pieds aux hanches
                at(t, (n, s, b) -> {
                    var r = ThreadLocalRandom.current();
                    Vector3d f = feet(s);
                    SpellFx.fx(FX_WHITE, new Vector3d(f).add(r.nextDouble(-0.35, 0.35), r.nextDouble(0.1, 0.9), r.nextDouble(-0.35, 0.35)), 0.5f, s, b);
                    SpellFx.fx(FX_DUST, new Vector3d(f).add(r.nextDouble(-0.4, 0.4), 0, r.nextDouble(-0.4, 0.4)), 0.2f, s, b);
                    SpellFx.arc(FX_SPARK, new Vector3d(f).add(0.2, 0.2, 0), new Vector3d(f).add(-0.2, 0.5, 0.1), 0.35f, s, b);
                    handFx("ExecExpertPosture", 39, HANDLE, FX_GOLD, 0.45f, s, b);
                });
            at(go - 40, (n, s, b) -> SpellFx.fx(FX_DUST, new Vector3d(feet(s)).add(new Vector3d(fwd).mul(-0.4)), 0.4f, s, b));   // pied arriere
            at(go, (n, s, b) -> {
                unroot(b);
                drawBlade(s);
                play(s, "ExecExpertRuee");
                Vector3d f = feet(s);
                SpellFx.fx(FX_DUST, new Vector3d(f).add(new Vector3d(fwd).mul(-0.3)), 0.9f, s, b);       // le sol s'arrache a la poussee
                ghost(f, fwd, n + 350, "ExecExpertPosture", false, s, b);                                 // une image du depart
                bladeTrail("Expert", "ExecExpertRuee", n, 6, 33, s, b);
            });
            at(go + ms(d0), (n, s, b) -> {                                         // ruee : constante, intouchable
                path[0] = feet(s);
                double len = rushLength(path[0], s);
                path[1] = new Vector3d(path[0]).add(new Vector3d(fwd).mul(len));
                long dash = ms(d1 - d0);
                intangibleUntil = n + dash + 200;
                velocity(new Vector3d(fwd).mul(len / (dash / 1000.0)), true, b);
                SpellFx.effect(caster, "Pas_Leger_Sillage_" + tier, b);
                SpellFx.sound(SFX_LUNGE, path[0], b);
                scheduleLine(path[0], len, n, dash, new int[]{ExecTrajectoires.event("ExpertCuts", 0, 11) - d0,
                        ExecTrajectoires.event("ExpertCuts", 1, 20) - d0, ExecTrajectoires.event("ExpertCuts", 2, 29) - d0}, 1.0f, s);
                fxs.add(bodyTrail(n + dash + 60));
            });
            at(go + ms(d1), (n, s, b) -> {                                         // il freine, le pied avant mord le sol
                velocity(new Vector3d(fwd).mul(3.0), false, b);
                SpellFx.fx(FX_DUST, new Vector3d(feet(s)).add(new Vector3d(fwd).mul(0.4)), 0.8f, s, b);
            });
            at(go + ms(40), (n, s, b) -> { if (path[0] != null) ghost(path[0], fwd, n + ms(click - 40), "ExecExpertPosture", false, s, b); });
            at(go + ms(d1) + 200, (n, s, b) -> executions(s, b));
            at(go + ms(click), (n, s, b) -> {
                SpellFx.sound(SFX_CLICK, feet(s), b);
                for (Ghost g : ghosts) g.until = n;                               // les images disparaissent
                if (path[0] != null && path[1] != null)                           // petit eclair dore sur la trajectoire
                    SpellFx.arc(FX_SPARK, new Vector3d(path[0]).add(0, 1.0, 0), new Vector3d(path[1]).add(0, 1.0, 0), 0.6f, s, b);
                snapSheath(s);
            });
        }

        // ----- 4. Maitre : epees de Ki -----
        private void maitre() {
            final long go = ms(42);
            final int d0 = ExecTrajectoires.event("MaitreDash", 0, 4), raise = ExecTrajectoires.event("MaitreRaise", 30);
            final int close = ExecTrajectoires.event("MaitreClose", 68), click = ExecTrajectoires.event("MaitreClick", 114);
            final int d1 = 22;                                                     // arret : pied avant pose
            final Sword[] shoulders = new Sword[2];
            at(0, (n, s, b) -> { root(b, go); play(s, "ExecMaitrePosture"); });
            at(300, (n, s, b) -> {                                                 // aura, deux epees derriere les epaules
                for (int i = 0; i < 2; i++) {
                    Sword w = new Sword(new Vector3d(feet(s)).add(0, 2, 0), new Vector3d(feet(s)).add(0, 3, 0), n);
                    w.scale = 0.8f;
                    shoulders[i] = w;
                    swords.add(w);
                }
                fxs.add(shoulderSwords(shoulders, startAt + go + ms(raise)));
                fxs.add(swordField());
            });
            for (long t = 320; t < go; t += 100)
                at(t, (n, s, b) -> {
                    handFx("ExecMaitrePosture", 42, RIGHT_HAND, FX_GOLD, 0.4f, s, b);
                    handFx("ExecMaitrePosture", 42, LEFT_HAND, FX_WHITE, 0.4f, s, b);
                });
            at(go, (n, s, b) -> { unroot(b); drawBlade(s); play(s, "ExecMaitreRuee"); bladeTrail("Maitre", "ExecMaitreRuee", n, 6, 18, s, b); });
            at(go + ms(d0), (n, s, b) -> {
                Vector3d f = feet(s);
                double len = rushLength(f, s);
                long dash = ms(d1 - d0);
                intangibleUntil = n + dash + 200;
                velocity(new Vector3d(fwd).mul(len / (dash / 1000.0)), true, b);
                SpellFx.fx(FX_DUST, new Vector3d(f).add(new Vector3d(fwd).mul(-0.3)), 0.8f, s, b);
                SpellFx.sound(SFX_LUNGE, f, b);
                scheduleLine(f, len, n, dash, new int[]{ExecTrajectoires.event("MaitreCut", 12) - d0}, 0.35f, s);
                fxs.add(bodyTrail(n + dash + 60));
            });
            at(go + ms(d1), (n, s, b) -> {
                velocity(new Vector3d(fwd).mul(2.0), false, b);
                SpellFx.fx(FX_DUST, new Vector3d(feet(s)).add(new Vector3d(fwd).mul(0.4)), 0.7f, s, b);
            });
            at(go + ms(raise), (n, s, b) -> {                                      // la main gauche designe les cibles
                float[] fr = ExecTrajectoires.frame("ExecMaitreRuee", raise);
                Vector3d hand = fr != null ? ExecTrajectoires.world(feet(s), fwd, fr, LEFT_HAND) : new Vector3d(feet(s)).add(0, 1.4, 0);
                List<Ref<EntityStore>> targets = new ArrayList<>(victims);
                int per = Math.max(3, Math.min(6, 36 / Math.max(1, targets.size())));
                long t0 = n + 60;
                var rng = ThreadLocalRandom.current();
                for (int i = 0; i < targets.size(); i++) {
                    Vector3d c = chest(targets.get(i), s);
                    if (c == null) continue;
                    SpellFx.arc(FX_GOLD, hand, c, 0.5f, s, b);                   // l'impulsion part de la main gauche
                    double base = rng.nextDouble(Math.PI * 2);
                    for (int j = 0; j < per; j++) {                               // derriere, sur les cotes, a trois hauteurs
                        double a = base + j * Math.PI * 2 / per;
                        double h = j % 3 == 0 ? 1.0 : j % 3 == 1 ? 0.0 : -0.75;
                        Sword w = new Sword(new Vector3d(c).add(Math.cos(a) * 2.0, h, Math.sin(a) * 2.0), c, t0 + (long) (j * 300.0 / per) + i * 30L);
                        w.target = targets.get(i);
                        w.damage = dmg() * 0.65f / per;
                        swords.add(w);
                    }
                }
                for (int i = 0; i < 2; i++) {                                     // les deux premieres rejoignent le cercle
                    Sword w = shoulders[i];
                    if (w == null) continue;
                    if (targets.isEmpty()) { w.impacted = true; SpellFx.fx(FX_GOLD, w.pos, 0.6f, s, b); continue; }
                    Ref<EntityStore> e = targets.get(i % targets.size());
                    Vector3d c = chest(e, s);
                    if (c == null) { w.impacted = true; continue; }
                    w.from = new Vector3d(w.pos);
                    w.moveAt = n;
                    w.moveMs = 300;
                    w.pos = new Vector3d(c).add(i == 0 ? 2.0 : -2.0, 1.6, 0);
                    w.aim = c;
                }
            });
            at(go + ms(raise) + 320, (n, s, b) -> {                               // les epees des epaules ont fini leur vol
                for (Sword w : shoulders) {
                    if (w == null || w.impacted) continue;
                    w.moveAt = -1;
                    w.from = null;
                    Ref<EntityStore> best = null;                                   // elles visent l'ennemi le plus proche
                    for (Ref<EntityStore> e : victims) {
                        Vector3d c = chest(e, s);
                        if (c != null && (best == null || c.distanceSquared(w.pos) < chest(best, s).distanceSquared(w.pos))) best = e;
                    }
                    w.target = best;
                }
            });
            at(go + ms(close - 6), (n, s, b) -> {                                  // immobiles, plus lumineuses
                for (Sword w : swords) if (!w.impacted) { w.freezeAt = n; w.scale *= 1.3f; }
            });
            at(go + ms(close), (n, s, b) -> {                                      // fermeture : elles foncent toutes ensemble
                for (Sword w : swords) {
                    if (w.impacted || w.target == null) continue;
                    Vector3d c = chest(w.target, s);
                    if (c == null) { w.impacted = true; continue; }
                    w.from = new Vector3d(w.pos);
                    w.pos = c;
                    w.moveAt = n;
                    w.moveMs = 120;
                }
            });
            at(go + ms(close) + 300, (n, s, b) -> {                                // les dernieres se desagregent
                for (Sword w : swords) if (!w.impacted) { w.impacted = true; SpellFx.fx(FX_GOLD, w.pos, 0.6f, s, b); }
                executions(s, b);
            });
            at(go + ms(click), (n, s, b) -> {
                SpellFx.sound(SFX_CLICK, feet(s), b);
                snapSheath(s);
            });
        }

        // ----- 5. Grand Maitre : pluie de lames celestes -----
        private void grandMaitre(Store<EntityStore> s0) {
            final long open = ms(54), arsenal = 700, command = open + arsenal, fall = command + ms(30);
            final int click = ExecTrajectoires.event("GMClick", 86);
            final double r = REACH[gesture - 1];
            zone = SpellFx.targetPoint(caster, s0, 22, 7);
            at(0, (n, s, b) -> { root(b, fall + ms(click) + 100); drawBlade(s); play(s, "ExecGMOuverture"); });
            for (long t = 320; t < open; t += 90)                                  // or qui monte, eclairs autour du katana
                at(t, (n, s, b) -> {
                    var rng = ThreadLocalRandom.current();
                    SpellFx.fx(FX_GOLD, new Vector3d(feet(s)).add(rng.nextDouble(-0.5, 0.5), rng.nextDouble(0.1, 1.6), rng.nextDouble(-0.5, 0.5)), 0.45f, s, b);
                    float[] fr = ExecTrajectoires.frame("ExecGMOuverture", 40);
                    if (fr != null) {
                        Vector3d h = ExecTrajectoires.world(feet(s), fwd, fr, HANDLE);
                        SpellFx.arc(FX_SPARK, h, new Vector3d(h).add(rng.nextDouble(-0.3, 0.3), 0.3, rng.nextDouble(-0.3, 0.3)), 0.3f, s, b);
                    }
                });
            at(open, (n, s, b) -> {                                                 // impulsion de Ki vers le ciel, l'arsenal se forme
                Vector3d f = feet(s);
                for (int i = 0; i < 10; i++) SpellFx.fx(FX_WHITE, new Vector3d(f).add(0, 2.2 + i * 1.2, 0), 0.4f, s, b);   // fil de Ki vers le ciel
                SpellFx.sound(SFX_IMBUE, f, b);
                victims.addAll(nearest(zone, r, MAX_TARGETS[gesture - 1], s));
                buildArsenal(n, arsenal, r, s);
                fxs.add(swordField());
            });
            at(command, (n, s, b) -> {                                              // commandement : tout s'immobilise
                play(s, "ExecGMCommande");
                for (Sword w : swords) { w.freezeAt = n; w.scale *= 1.25f; }
                var rng = ThreadLocalRandom.current();
                for (int i = 0; i < 10 && swords.size() > 1; i++) {
                    Sword a = swords.get(rng.nextInt(swords.size())), c = swords.get(rng.nextInt(swords.size()));
                    if (a != c) SpellFx.arc(FX_SPARK, a.pos, c.pos, 0.6f, s, b);
                }
                SpellFx.sound2dNear(SFX_CRACK, zone, 40, s);
            });
            at(command + 120, (n, s, b) -> {                                        // onde lumineuse dans la formation
                for (Sword w : swords) if (w.scale > 1.5f) SpellFx.fx(FX_WHITE, w.pos, 0.8f, s, b);
            });
            at(fall, (n, s, b) -> {                                                 // il abaisse le katana : les epees plongent
                play(s, "ExecGMChute");
                bladeTrail("GMChute", "ExecGMChute", n, 0, 8, s, b);
                long t0 = n + ms(5);
                var rng = ThreadLocalRandom.current();
                for (Sword w : swords) {
                    double h = w.pos.y - zone.y;
                    int row = w.target != null ? 0 : h < 7 ? 1 : h < 12 ? 2 : 3;
                    w.from = new Vector3d(w.pos);
                    w.moveAt = t0 + row * 80L + rng.nextInt(40);
                    w.moveMs = 150 + row * 30L;
                    Vector3d c = w.target != null ? chest(w.target, s) : null;
                    w.pos = c != null ? c : new Vector3d(w.aim);
                }
            });
            at(fall + 700, (n, s, b) -> executions(s, b));
            at(fall + ms(52), (n, s, b) -> {                                        // les dernieres s'elevent en particules
                for (Sword w : swords) if (!w.impacted) { w.impacted = true; SpellFx.fx(FX_GOLD, new Vector3d(w.pos).add(0, 0.5, 0), 0.6f, s, b); }
            });
            at(fall + ms(click), (n, s, b) -> {
                SpellFx.sound(SFX_CLICK, feet(s), b);
                float[] fr = ExecTrajectoires.frame("ExecGMChute", click);
                if (fr != null) SpellFx.fx(FX_SPARK, ExecTrajectoires.world(feet(s), fwd, fr, LEFT_HAND), 0.8f, s, b);   // eclair sur le fourreau
                snapSheath(s);
            });
        }

        /** Arsenal du Grand Maitre : quatre rangees, pointes vers la zone, apparitions echelonnees sur span ms. */
        private void buildArsenal(long now, long span, double r, Store<EntityStore> s) {
            var rng = ThreadLocalRandom.current();
            List<Sword> out = new ArrayList<>();
            for (int i = 0; i < Math.min(victims.size(), 10); i++) {               // 1re rangee : autour des ennemis
                Vector3d c = chest(victims.get(i), s);
                if (c == null) continue;
                for (int j = 0; j < 2; j++) {
                    double a = rng.nextDouble(Math.PI * 2);
                    Sword w = new Sword(new Vector3d(c).add(Math.cos(a) * 1.5, 1.6, Math.sin(a) * 1.5), c, 0);
                    w.target = victims.get(i);
                    w.damage = dmg() / 2f;
                    out.add(w);
                }
            }
            Vector3d me = feet(s);
            for (int i = 0; i < 4; i++) {                                           // devant le personnage
                Vector3d p = new Vector3d(me).lerp(zone, 0.3 + i * 0.12).add(rng.nextDouble(-1.5, 1.5), 3.0, rng.nextDouble(-1.5, 1.5));
                Sword w = new Sword(p, ground(p, s), 0);
                w.ground = true;
                out.add(w);
            }
            for (int i = 0; i < 8; i++) {                                           // 2e rangee : hauteur des arbres
                double a = i * Math.PI / 4;
                Sword w = new Sword(new Vector3d(zone).add(Math.cos(a) * r * 0.7, 6.0, Math.sin(a) * r * 0.7),
                        new Vector3d(zone).add(Math.cos(a) * r * 0.35, 0, Math.sin(a) * r * 0.35), 0);
                w.ground = true;
                w.scale = 1.2f;
                out.add(w);
            }
            for (int i = 0; i < 8; i++) {                                           // 3e rangee : plusieurs metres au-dessus
                Vector3d p = new Vector3d(zone).add(rng.nextDouble(-r * 0.6, r * 0.6), 10.0, rng.nextDouble(-r * 0.6, r * 0.6));
                Sword w = new Sword(p, new Vector3d(p.x, zone.y, p.z), 0);
                w.ground = true;
                w.scale = 1.4f;
                if (rng.nextBoolean()) w.curve = new Vector3d(rng.nextDouble(-3, 3), 0, rng.nextDouble(-3, 3));   // trajectoire courbe
                out.add(w);
            }
            for (int i = 0; i < 12; i++) {                                          // couronne de grandes lames dans le ciel
                double a = i * Math.PI * 2 / 12;
                Sword w = new Sword(new Vector3d(zone).add(Math.cos(a) * r, 14.0, Math.sin(a) * r),
                        new Vector3d(zone).add(Math.cos(a) * r * 0.55, 0, Math.sin(a) * r * 0.55), 0);
                w.ground = true;
                w.scale = 1.9f;
                w.curve = new Vector3d(Math.cos(a + 1.2) * 2.5, 0, Math.sin(a + 1.2) * 2.5);
                out.add(w);
            }
            for (int i = 0; i < out.size(); i++) out.get(i).appearAt = now + 80 + (long) (span * 0.8 * i / out.size());
            swords.addAll(out);
        }

        // ----- 6. Saint : mille reflets du sabre -----
        private void saint() {
            final long appear = ms(75), sync = appear + 500, cut = sync + 200, impact = cut + 300, fade = impact + 400;
            final int click = ExecTrajectoires.event("SaintClick", 18);
            final double r = REACH[gesture - 1];
            at(0, (n, s, b) -> { root(b, fade + ms(click) + 200); drawBlade(s); play(s, "ExecSaintOuverture"); zone = feet(s); });
            for (long t = 360; t < ms(60); t += 70) {                               // l'aura blanche remonte le long du corps
                final double h = Math.min(1.8, (t - 360) / 250.0);
                at(t, (n, s, b) -> {
                    var rng = ThreadLocalRandom.current();
                    Vector3d f = feet(s);
                    SpellFx.fx(FX_WHITE, new Vector3d(f).add(rng.nextDouble(-0.35, 0.35), h, rng.nextDouble(-0.35, 0.35)), 0.5f, s, b);
                    SpellFx.fx(FX_GOLD, new Vector3d(f).add(rng.nextDouble(-0.9, 0.9), rng.nextDouble(0.3, 2.0), rng.nextDouble(-0.9, 0.9)), 0.35f, s, b);
                    SpellFx.fx(FX_WHITE, new Vector3d(f).add(new Vector3d(fwd).mul(-0.8)).add(rng.nextDouble(-0.5, 0.5), rng.nextDouble(0.5, 2.0), 0), 0.3f, s, b);
                });
            }
            at(ms(60), (n, s, b) -> handFx("ExecSaintOuverture", 60, HANDLE, FX_WHITE, 0.7f, s, b));   // ligne dans l'ouverture du fourreau
            at(appear, (n, s, b) -> {                                               // les projections apparaissent une a une
                Vector3d me = feet(s);
                victims.addAll(nearest(me, r, MAX_TARGETS[gesture - 1], s));
                List<Vector3d[]> spots = new ArrayList<>();                         // (position, point vise)
                Vector3d left = new Vector3d(fwd.z, 0, -fwd.x);
                spots.add(new Vector3d[]{new Vector3d(me).add(new Vector3d(fwd).mul(-1.6)), new Vector3d(me).add(new Vector3d(fwd).mul(3))});
                spots.add(new Vector3d[]{new Vector3d(me).add(new Vector3d(left).mul(1.8)), new Vector3d(me).add(new Vector3d(fwd).mul(3))});
                spots.add(new Vector3d[]{new Vector3d(me).add(new Vector3d(left).mul(-1.8)), new Vector3d(me).add(new Vector3d(fwd).mul(3))});
                var rng = ThreadLocalRandom.current();
                for (int i = 0; i < victims.size() && spots.size() < 10; i++) {
                    Vector3d c = SpellFx.position(victims.get(i), s);
                    if (c == null) continue;
                    double a = rng.nextDouble(Math.PI * 2);
                    spots.add(new Vector3d[]{new Vector3d(c).add(Math.cos(a) * 2.0, 0, Math.sin(a) * 2.0), c});
                }
                for (int i = spots.size(); i < 7; i++) {                            // peu d'ennemis : la zone est encerclee
                    double a = i * Math.PI * 2 / 7;
                    spots.add(new Vector3d[]{new Vector3d(me).add(Math.cos(a) * r * 0.6, 0, Math.sin(a) * r * 0.6), me});
                }
                for (int i = 0; i < spots.size(); i++) {
                    final int style = i % 3;                                        // debout, accroupie, suspendue
                    final Vector3d pos = style == 2 ? new Vector3d(spots.get(i)[0]).add(0, 1.3, 0) : spots.get(i)[0];
                    final Vector3d aim = spots.get(i)[1];
                    later(n + (long) (i * 450.0 / spots.size()), (n2, s2, b2) -> {
                        Ghost g = ghost(pos, flat(new Vector3d(aim).sub(pos)), n2 + 99_999, "ExecApprentiPosture", style == 1, s2, b2);
                        if (g != null) SpellFx.fx(FX_WHITE, new Vector3d(pos).add(0, 1.0, 0), 0.8f, s2, b2);
                    });
                }
            });
            at(sync, (n, s, b) -> {                                                 // synchronisation : reseau d'eclairs dores
                for (int i = 0; i < ghosts.size(); i++) {
                    Ghost g = ghosts.get(i), h = ghosts.get((i + 1) % ghosts.size());
                    SpellFx.arc(FX_SPARK, new Vector3d(g.pos).add(0, 1.2, 0), new Vector3d(h.pos).add(0, 1.2, 0), 0.6f, s, b);
                    SpellFx.fx(FX_GOLD, new Vector3d(g.pos).add(0, 0.9, 0), 0.6f, s, b);
                }
            });
            at(cut, (n, s, b) -> {                                                  // toutes les projections coupent ensemble
                play(s, "ExecSaintPoignet");
                var rng = ThreadLocalRandom.current();
                List<Vector3d[]> lines = new ArrayList<>();
                for (int i = 0; i < ghosts.size(); i++) {
                    Ghost g = ghosts.get(i);
                    ghostAnim(g, GHOST_CUTS[i % GHOST_CUTS.length], s);
                    lines.add(cutLine(new Vector3d(g.pos).add(new Vector3d(g.look).mul(2.0)).add(0, 1.1, 0), g.look, i % 5, 4.5));
                }
                for (Ref<EntityStore> e : victims) {                                 // plusieurs coupes distinctes sur chaque corps
                    Vector3d c = chest(e, s);
                    if (c == null) continue;
                    for (int k = 0; k < 3; k++) lines.add(cutLine(c, randomFlat(), rng.nextInt(5), 3.0));
                }
                for (int k = 0; k < 18; k++) {                                      // la zone est quadrillee
                    Vector3d p = new Vector3d(zone).add(rng.nextDouble(-r, r), rng.nextDouble(0.6, 2.2), rng.nextDouble(-r, r));
                    lines.add(cutLine(p, randomFlat(), rng.nextInt(5), 5.0));
                }
                for (int k = 0; k < lines.size(); k++) {
                    line(lines.get(k)[0], lines.get(k)[1], FX_GOLD, 0.45, 0.5f, s, b);
                    if (k > 0 && k % 2 == 0) SpellFx.arc(FX_SPARK, lines.get(k - 1)[1], lines.get(k)[0], 0.45f, s, b);
                }
                SpellFx.sound2dNear(SFX_SLASH, zone, 40, s);
            });
            at(impact, (n, s, b) -> {                                               // les degats a la fin des coupes
                for (Ref<EntityStore> e : nearest(zone, r, MAX_TARGETS[gesture - 1], s)) if (!victims.contains(e)) victims.add(e);
                var rng = ThreadLocalRandom.current();
                for (Ref<EntityStore> e : victims) {
                    Vector3d c = chest(e, s);
                    if (c == null) continue;
                    for (int k = 0; k < 3; k++) SpellFx.fx(FX_SLASH, c, (float) rng.nextDouble(0, 360), (float) rng.nextDouble(-50, 50), 1.0f, s, b);
                    hitFx(e, s, b);
                    Ghost g = nearestGhost(c);
                    if (g != null) SpellFx.arc(FX_SPARK, new Vector3d(g.pos).add(0, 1.2, 0), c, 0.6f, s, b);
                    if (!big(e, s)) SpellFx.lockInPlace(e, 300, s);
                    strike(e, dmg(), new Vector3d(0, 0.6, 0), s, b);
                }
                SpellFx.sound(SFX_IMPACT, zone, b);
                SpellFx.sound2dNear(SFX_THUNDER, zone, 40, s);
                SpellFx.shake(zone, 25, "Impact_Strong", s);
            });
            at(impact + 120, (n, s, b) -> executions(s, b));
            at(impact + 150, (n, s, b) -> { for (Ghost g : ghosts) ghostAnim(g, "Rengainer", s); });       // elles rengainent ensemble
            at(fade, (n, s, b) -> {                                                 // et se dissipent en particules dorees
                for (Ghost g : ghosts) {
                    g.until = n;
                    SpellFx.fx(FX_GOLD, new Vector3d(g.pos).add(0, 1.0, 0), 1.0f, s, b);
                    SpellFx.fx(FX_SPARK, new Vector3d(g.pos).add(0, 1.4, 0), 0.6f, s, b);
                }
                play(s, "ExecSaintFin");
            });
            at(fade + ms(click), (n, s, b) -> {                                     // dernier centimetre : eclair blanc, claquement
                handFx("ExecSaintFin", click, HANDLE, FX_WHITE, 0.9f, s, b);
                SpellFx.sound(SFX_CLICK, feet(s), b);
                snapSheath(s);
            });
        }

        // ----- 7. Maitre Supreme : jugement des mille lames -----
        private void supreme() {
            final int grip = ExecTrajectoires.event("SupremeGrip", 147), click = ExecTrajectoires.event("SupremeClick", 34);
            final long b0 = ms(27), c0 = ms(57), d0 = ms(ExecTrajectoires.event("SupremeOpen", 0, 84)), e0 = ms(114);
            final long judge = ms(grip) + 200, g0 = judge + 220, h0 = g0 + 200;
            final double r = REACH[gesture - 1];
            at(0, (n, s, b) -> { root(b, h0 + ms(click) + 200); play(s, "ExecSupremeVolonte"); zone = feet(s); });
            for (long t = b0; t < c0; t += 60) {                                    // onde au sol, aura qui monte, eclairs dores derriere
                final double k = (t - b0) / (double) (c0 - b0);
                at(t, (n, s, b) -> {
                    var rng = ThreadLocalRandom.current();
                    Vector3d f = feet(s);
                    SpellFx.fx(FX_WHITE, new Vector3d(f).add(rng.nextDouble(-0.35, 0.35), k * 1.8, rng.nextDouble(-0.35, 0.35)), 0.55f, s, b);
                    SpellFx.fx(FX_GOLD, new Vector3d(f).add(rng.nextDouble(-2.5, 2.5), rng.nextDouble(0.2, 2.5), rng.nextDouble(-2.5, 2.5)), 0.3f, s, b);
                    Vector3d back = new Vector3d(f).add(new Vector3d(fwd).mul(-0.9));
                    SpellFx.arc(FX_SPARK, new Vector3d(back).add(rng.nextDouble(-0.6, 0.6), rng.nextDouble(0.5, 2.2), 0),
                            new Vector3d(back).add(rng.nextDouble(-0.6, 0.6), rng.nextDouble(0.5, 2.2), 0), 0.35f, s, b);
                    double a = rng.nextDouble(Math.PI * 2), d = rng.nextDouble(1.2, 3.0);     // fissures lumineuses
                    SpellFx.fx(FX_SPARK, new Vector3d(f).add(Math.cos(a) * d, 0.05, Math.sin(a) * d), 0.4f, s, b);
                });
            }
            at(c0, (n, s, b) -> { bladeFrom = n; fxs.add(divineBlade()); SpellFx.sound(SFX_IMBUE, feet(s), b); });
            at(d0, (n, s, b) -> {                                                    // le domaine de l'epee s'etend
                victims.addAll(nearest(feet(s), r, MAX_TARGETS[gesture - 1], s));
                for (Ref<EntityStore> e : victims) SpellFx.effect(e, MARK_EFFECT, b);
            });
            at(d0 + 300, (n, s, b) -> {                                             // aura doree au sol, contours autour des ennemis
                var rng = ThreadLocalRandom.current();
                for (int i = 0; i < 24; i++) {
                    double a = rng.nextDouble(Math.PI * 2), d = rng.nextDouble(r);
                    SpellFx.fx(FX_GOLD, new Vector3d(zone).add(Math.cos(a) * d, 0.1, Math.sin(a) * d), 0.5f, s, b);
                }
                for (Ref<EntityStore> e : victims) {                                 // fil dore autour de chaque cible
                    Vector3d c = chest(e, s);
                    if (c != null) line(new Vector3d(c).add(-0.5, 0.9, 0), new Vector3d(c).add(0.5, 0.9, 0), FX_GOLD, 0.25, 0.35f, s, b);
                }
            });
            at(e0, (n, s, b) -> {                                                   // suspension du temps
                for (Ref<EntityStore> e : victims) {
                    SpellFx.stun(e, SUSPEND_EFFECT, 1_600, s, b);
                    Vector3d c = chest(e, s);
                    if (c != null) line(new Vector3d(c).add(0.6, 0.2, 0), new Vector3d(c).add(-0.6, -0.2, 0), FX_GOLD, 0.25, 0.4f, s, b);
                }
                SpellFx.sound2dNear(SFX_SUSPEND, zone, 50, s);
            });
            at(ms(grip), (n, s, b) -> bladeTilt = n);                                // la main sur la poignee : la lame s'incline
            at(judge, (n, s, b) -> {                                                 // le jugement : tout en un instant
                var rng = ThreadLocalRandom.current();
                Vector3d f = feet(s);
                List<Vector3d[]> lines = new ArrayList<>();
                for (Ref<EntityStore> e : victims) {
                    Vector3d c = chest(e, s);
                    if (c == null) continue;
                    for (int k = 0; k < 6; k++) lines.add(cutLine(c, randomFlat(), k % 5, 2.6));
                }
                for (int k = 0; k < 22; k++) {
                    Vector3d p = new Vector3d(zone).add(rng.nextDouble(-r, r), rng.nextDouble(0.4, 2.6), rng.nextDouble(-r, r));
                    lines.add(cutLine(p, randomFlat(), rng.nextInt(5), 5.5));
                }
                for (int k = 0; k < lines.size(); k++) {
                    line(lines.get(k)[0], lines.get(k)[1], k % 3 == 0 ? FX_WHITE : FX_GOLD, 0.5, 0.45f, s, b);
                    if (k % 3 == 0 && k > 0) SpellFx.arc(FX_SPARK, lines.get(k - 1)[1], lines.get(k)[0], 0.4f, s, b);
                }
                for (int k = 0; k < Math.min(6, Math.max(3, victims.size())); k++) {   // images qui coupent, un bref instant
                    Vector3d c = k < victims.size() ? SpellFx.position(victims.get(k), s) : null;
                    double a = rng.nextDouble(Math.PI * 2);
                    Vector3d at = c != null ? new Vector3d(c).add(Math.cos(a) * 1.8, 0, Math.sin(a) * 1.8)
                            : new Vector3d(zone).add(Math.cos(a) * r * 0.5, 0, Math.sin(a) * r * 0.5);
                    Vector3d aim = c != null ? c : zone;
                    ghost(at, flat(new Vector3d(aim).sub(at)), n + 500, GHOST_CUTS[k % GHOST_CUTS.length], false, s, b);
                }
                bladeSlash = n;                                                      // coupe descendante symbolique
                SpellFx.sound2dNear(SFX_SLASH, zone, 50, s);
            });
            at(g0, (n, s, b) -> {                                                   // resolution : marques, degats, onde finale
                var rng = ThreadLocalRandom.current();
                for (Ref<EntityStore> e : victims) {
                    Vector3d c = chest(e, s);
                    if (c == null) continue;
                    for (int k = 0; k < 4; k++) SpellFx.fx(FX_SLASH, c, (float) rng.nextDouble(0, 360), (float) rng.nextDouble(-50, 50), 1.4f, s, b);
                    hitFx(e, s, b);
                    strike(e, dmg(), new Vector3d(0, 1.2, 0), s, b);
                }
                SpellFx.sound(SFX_IMPACT, feet(s), b);
                SpellFx.sound2dNear(SFX_THUNDER, feet(s), 50, s);
                SpellFx.shake(feet(s), 35, "Impact_Strong", s);
            });
            at(g0 + 120, (n, s, b) -> executions(s, b));
            at(h0, (n, s, b) -> {                                                   // la lame divine se dissipe, il rengaine
                bladeFade = n;
                releaseVictims(b);
                drawBlade(s);
                play(s, "ExecSupremeFin");
            });
            at(h0 + ms(click), (n, s, b) -> {
                SpellFx.sound(SFX_CLICK, feet(s), b);
                handFx("ExecSupremeFin", click, HANDLE, FX_WHITE, 0.6f, s, b);
                snapSheath(s);
            });
        }

        // ===============================================================================================================
        // Effets continus
        // ===============================================================================================================

        /** Trainee qui suit la vraie lame (milieu -> pointe) image par image ; white : trainee blanche en plus de l'or. */
        private void trail(String anim, long started, int f0, int f1, float scale, boolean white) {
            final double[] last = {f0 - 1};
            fxs.add((now, s, b) -> {
                double frame = (now - started) * 60.0 / 1000.0;
                if (frame < f0) return false;
                double upto = Math.min(frame, f1);
                Vector3d feet = feet(s);
                for (float[] fr : ExecTrajectoires.range(anim, last[0], upto)) {
                    Vector3d mid = ExecTrajectoires.world(feet, fwd, fr, MID), tip = ExecTrajectoires.world(feet, fwd, fr, TIP);
                    SpellFx.fx(FX_GOLD, tip, scale, s, b);
                    SpellFx.fx(FX_GOLD, new Vector3d(mid).lerp(tip, 0.5), scale * 0.8f, s, b);
                    if (white) SpellFx.fx(FX_WHITE, mid, scale * 0.8f, s, b);
                }
                last[0] = upto;
                return frame >= f1;
            });
        }

        /**
         * Ruban de trainee sur la lame tenue (interaction Root_Execution_Trainee_&lt;key> : Effects.Trails sur le noeud Handle de
         * l'objet en main, comme les coups d'epee vanilla). Si la chaine ne demarre pas, trainee fine de particules sur la vraie
         * trajectoire de la lame.
         */
        private void bladeTrail(String key, String anim, long started, int f0, int f1, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
            boolean ok = false;
            try {
                var root = com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction.getAssetMap()
                        .getAsset("Root_Execution_Trainee_" + key);
                var manager = s.getComponent(caster, com.hypixel.hytale.server.core.modules.interaction.InteractionModule.get().getInteractionManagerComponent());
                if (root != null && manager != null) {
                    var type = com.hypixel.hytale.protocol.InteractionType.Ability1;
                    var ctx = com.hypixel.hytale.server.core.entity.InteractionContext.forInteraction(manager, caster, type, s);
                    ok = manager.tryStartChain(caster, b, type, ctx, root);
                }
            } catch (Exception e) {
                EldaniorLogger.error("ExecutionCeleste: ruban de la lame", e);
            }
            if (!ok) trail(anim, started, f0, f1, 0.4f, false);
        }

        /** Impact d'epee sur une cible (eclats d'acier vanilla, oriente dans le sens de la coupe). */
        private void hitFx(Ref<EntityStore> e, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
            Vector3d c = chest(e, s);
            if (c != null) SpellFx.fx(FX_HIT, c, (float) Math.toDegrees(Math.atan2(fwd.x, fwd.z)), 0f, 1.0f, s, b);
        }

        /** L'air fendu : croissant vanilla devant le personnage, a hauteur du torse, dans le sens du regard. */
        private void airCut(Vector3d feet, double dist, float roll, float scale, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
            Vector3d at = new Vector3d(feet).add(new Vector3d(fwd).mul(dist)).add(0, 1.2, 0);
            SpellFx.fx(FX_AIR, at, (float) Math.toDegrees(Math.atan2(fwd.x, fwd.z)), roll, scale, s, b);
        }

        /** Ruee : la poussiere se souleve derriere les pieds (un nuage tous les 1,5 bloc parcouru). */
        private Fx bodyTrail(long until) {
            final Vector3d[] last = {null};
            return (now, s, b) -> {
                Vector3d p = SpellFx.position(caster, s);
                if (p == null) return true;
                if (last[0] == null || p.distance(last[0]) > 20) last[0] = p;
                else if (p.distance(last[0]) >= 1.5) {
                    SpellFx.fx(FX_DUST, new Vector3d(p), 0.45f, s, b);
                    last[0] = p;
                }
                return now >= until;
            };
        }

        /** Les deux epees derriere les epaules suivent le personnage jusqu'a leur envol. */
        private Fx shoulderSwords(Sword[] w, long release) {
            return (now, s, b) -> {
                if (now >= release) return true;
                Vector3d f = SpellFx.position(caster, s);
                if (f == null) return true;
                Vector3d look = flat(SpellFx.lookDirection(caster, s));
                for (int i = 0; i < 2; i++) {
                    if (w[i] == null) continue;
                    w[i].pos = ExecTrajectoires.world(f, look, i == 0 ? -26 : 26, 128, -34);
                    w[i].aim = new Vector3d(w[i].pos).add(new Vector3d(look).mul(2.0)).add(0, 1.2, 0);
                }
                return false;
            };
        }

        /** Toutes les epees de Ki : rassemblement, rotation lente, immobilite, deplacement, impact. Emises un tick sur deux. */
        private Fx swordField() {
            return (now, s, b) -> {
                boolean emit = (tickCount & 1) == 0;
                boolean alive = false;
                String fx = "Ki_Epee_Holo_T" + tier;
                for (Sword w : swords) {
                    if (w.impacted) continue;
                    alive = true;
                    if (now < w.appearAt - 120) continue;
                    if (now < w.appearAt) {                                          // les particules se rassemblent
                        if (!w.gathered) { w.gathered = true; SpellFx.fx(FX_GOLD, w.pos, 0.5f * w.scale, s, b); }
                        continue;
                    }
                    Vector3d at = w.pos, aim = w.aim;
                    if (w.moveAt > 0 && w.from != null) {
                        if (now < w.moveAt) { at = w.from; aim = w.pos; }
                        else {
                            double k = Math.min(1.0, (now - w.moveAt) / (double) w.moveMs);
                            at = new Vector3d(w.from).lerp(w.pos, k * k);
                            if (w.curve != null) at.add(new Vector3d(w.curve).mul(Math.sin(k * Math.PI)));
                            aim = new Vector3d(w.pos);
                            if (k >= 1.0) {
                                if (w.target == null && !w.ground) { w.moveAt = -1; w.from = null; }   // simple deplacement
                                else { impact(w, s, b); continue; }
                            }
                        }
                        if (at.distanceSquared(aim) < 1e-4) aim = new Vector3d(at).add(0, -1, 0);
                    } else if (w.freezeAt < 0) {                                     // rotation lente avant de se stabiliser
                        double k = Math.min(1.0, (now - w.appearAt) / 450.0);
                        double spin = (1 - k) * Math.PI * 0.6, cos = Math.cos(spin), sin = Math.sin(spin);
                        Vector3d d = new Vector3d(w.aim).sub(w.pos);
                        aim = new Vector3d(w.pos).add(d.x * cos - d.z * sin, d.y, d.x * sin + d.z * cos);
                    }
                    if (emit) sword(fx, at, aim, w.scale, s, b);
                }
                return !alive && now > endAt;
            };
        }

        private void impact(Sword w, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
            w.impacted = true;
            SpellFx.fx(FX_HIT, w.pos, 0.7f, s, b);
            if (w.ground) {
                SpellFx.fx(FX_DUST, w.pos, 0.5f * w.scale, s, b);                      // la lame se plante : poussiere
                if (w.scale > 1.8f) SpellFx.shake(w.pos, 12, "Impact_Strong", s);
                final Vector3d p = new Vector3d(w.pos);
                later(System.currentTimeMillis() + 200, (n, s2, b2) -> SpellFx.fx(FX_GOLD, new Vector3d(p).add(0, 0.4, 0), 0.5f, s2, b2));   // l'or reste suspendu
            }
            if (w.target != null && w.target.isValid()) {
                strike(w.target, w.damage, new Vector3d(0, -0.3, 0), s, b);
                if (!victims.contains(w.target)) victims.add(w.target);
                if (!hitOnce.contains(w.target)) { hitOnce.add(w.target); SpellFx.sound(SFX_HIT, w.pos, b); }
            }
        }

        /** Lame divine du Maitre Supreme : grandit de la garde a la pointe, s'incline, coupe, se dissout de la pointe vers la garde. */
        private Fx divineBlade() {
            return (now, s, b) -> {
                Vector3d f = SpellFx.position(caster, s);
                if (f == null) return true;
                Vector3d base = new Vector3d(f).add(new Vector3d(fwd).mul(-1.4)).add(0, 0.8, 0);
                double grow = Math.min(1.0, (now - bladeFrom) / 450.0);
                double pitch = 0;                                                     // 0 : pointe vers le ciel
                if (bladeTilt > 0) pitch = Math.min(1.0, (now - bladeTilt) / 200.0) * 35;
                if (bladeSlash > 0) pitch = 35 + Math.min(1.0, (now - bladeSlash) / 150.0) * 85;
                double fade = bladeFade > 0 ? Math.min(1.0, (now - bladeFade) / 500.0) : 0;
                if (fade >= 1.0) return true;
                double len = 4.5 * grow * (1 - fade);
                double rad = Math.toRadians(pitch);
                Vector3d dir = new Vector3d(fwd).mul(Math.sin(rad)).add(0, Math.cos(rad), 0).normalize();
                Vector3d tip = new Vector3d(base).add(new Vector3d(dir).mul(len));
                if ((tickCount & 1) == 0 && len > 0.2) sword("Ki_Epee_Holo_T" + tier, new Vector3d(base).lerp(tip, 0.55), tip, (float) (len * 0.95), s, b);
                if (grow < 1.0) SpellFx.fx(FX_WHITE, tip, 0.6f, s, b);               // la lame se forme de la garde a la pointe
                if (tickCount % 6 == 0 && fade == 0)                                 // eclairs autour de la garde
                    SpellFx.arc(FX_SPARK, new Vector3d(base).add(0.4, 0, 0), new Vector3d(base).add(-0.4, 0.3, 0), 0.35f, s, b);
                if (fade > 0) SpellFx.fx(FX_GOLD, new Vector3d(tip).add(0, 0.3, 0), 0.7f, s, b);    // la pointe disparait en premier
                return false;
            };
        }

        // ===============================================================================================================
        // Outils
        // ===============================================================================================================

        private void play(Store<EntityStore> s, String anim) {
            AnimationUtils.playAnimation(caster, AnimationSlot.Action, sheathed(s) ? SET_SHEATHED : SET_DRAWN, anim, true, s);
        }

        private boolean sheathed(Store<EntityStore> s) {
            Player p = s.getComponent(caster, Player.getComponentType());
            var it = p == null || Inv.of(p) == null ? null : Inv.of(p).getActiveHotbarItem();
            return it != null && LuoKatanas.isSheathed(it.getItemId());
        }

        /** La lame passe en main droite (objet au clair), a l'image ou la main tient la poignee. */
        private void drawBlade(Store<EntityStore> s) {
            if (sheathed(s) && Tenryumaru.swapActive(caster, katana.id(), katana.drawn(), s)) {
                TenryumaruSystem.drawn(caster);
                sheatheAtEnd = true;
            }
        }

        /** La lame est au fond du fourreau (claquement) : l'objet redevient le katana rengaine. */
        private void snapSheath(Store<EntityStore> s) {
            if (sheatheAtEnd || !sheathed(s)) Tenryumaru.swapActive(caster, katana.drawn(), katana.id(), s);
            sheatheAtEnd = false;
        }

        /** Le lanceur ne se deplace pas pendant les phases immobiles du geste. */
        private void root(CommandBuffer<EntityStore> b, long ms) {
            try {
                EffectsManager.applyCustomEffect(caster, ROOT_EFFECT, ms / 1000f,
                        com.hypixel.hytale.server.core.asset.type.entityeffect.config.OverlapBehavior.OVERWRITE, b);
                rooted = true;
            } catch (Exception e) {
                EldaniorLogger.error("ExecutionCeleste: ancrage", e);
            }
        }

        private void unroot(CommandBuffer<EntityStore> b) {
            if (!rooted) return;
            rooted = false;
            try { EffectsManager.removeEffect(caster, ROOT_EFFECT, b); } catch (Exception e) { EldaniorLogger.error("ExecutionCeleste: ancrage", e); }
        }

        /** Jamais d'ennemi laisse fige ou marque. */
        private void releaseVictims(CommandBuffer<EntityStore> b) {
            for (Ref<EntityStore> e : victims) {
                if (!e.isValid()) continue;
                try {
                    EffectsManager.removeEffect(e, SUSPEND_EFFECT, b);
                    EffectsManager.removeEffect(e, MARK_EFFECT, b);
                } catch (Exception ignored) { }
                SpellFx.unlock(e);
            }
        }

        /** Vitesse du lanceur ; constant : aucun freinage (ruee a distance fixe), sinon freinage de l'esquive vanilla. */
        private void velocity(Vector3d v, boolean constant, CommandBuffer<EntityStore> b) {
            try {
                KnockbackComponent kb = new KnockbackComponent();
                kb.setVelocity(v);
                kb.setVelocityType(ChangeVelocityType.Set);
                VelocityConfig vc = new VelocityConfig();
                vc.setGroundResistance(constant ? 1f : 0.94f);
                vc.setGroundResistanceMax(constant ? 1f : 0.82f);
                vc.setAirResistance(constant ? 1f : 0.97f);
                vc.setAirResistanceMax(constant ? 1f : 0.96f);
                vc.setThreshold(5.0f);
                vc.setStyle(VelocityThresholdStyle.Exp);
                kb.setVelocityConfig(vc);
                b.putComponent(caster, KnockbackComponent.getComponentType(), kb);
            } catch (Exception e) {
                EldaniorLogger.error("ExecutionCeleste: ruee", e);
            }
        }

        /** Longueur de la ruee : portee du rang, arretee avant un mur. */
        private double rushLength(Vector3d feet, Store<EntityStore> s) {
            double max = REACH[gesture - 1];
            double free = Percee.reach(SpellFx.world(s), new Vector3d(feet).add(0, 1.5, 0), new Vector3d(fwd), max, 0);
            return Math.max(1.0, Math.min(max, free - 0.6));
        }

        /**
         * Ennemis de la ligne de ruee : chacun est tranche quand le lanceur passe a sa hauteur, par la coupe en cours a cet
         * instant (cutFrames : images des coupes depuis le debut de la ruee).
         */
        private void scheduleLine(Vector3d from, double len, long now, long dashMs, int[] cutFrames, float share, Store<EntityStore> s) {
            for (Ref<EntityStore> e : Percee.line(caster, new Vector3d(from).add(0, 1.5, 0), fwd, len + 0.8, 1.4, s)) {
                Vector3d p = SpellFx.position(e, s);
                if (p == null) continue;
                double along = Math.clamp(new Vector3d(p).sub(from).dot(fwd) / len, 0, 1);
                long pass = now + Math.round(along * dashMs);
                long best = pass, bestGap = Long.MAX_VALUE;
                for (int f : cutFrames) {                                            // la coupe la plus proche du passage
                    long t = now + ms(f);
                    if (Math.abs(t - pass) < bestGap) { bestGap = Math.abs(t - pass); best = t; }
                }
                final long when = Math.max(pass, Math.min(best, pass + 120));
                later(when, (n, s2, b) -> {
                    if (!e.isValid()) return;
                    strike(e, dmg() * share, new Vector3d(fwd).mul(1.2).add(0, 0.5, 0), s2, b);
                    Vector3d c = chest(e, s2);
                    if (c != null) {
                        SpellFx.fx(FX_HIT, c, (float) Math.toDegrees(Math.atan2(fwd.x, fwd.z)) + (float) ThreadLocalRandom.current().nextDouble(-50, 50), 0f, 1.0f, s2, b);
                        SpellFx.sound(SFX_SLASH, c, b);
                    }
                });
                victims.add(e);
            }
        }

        /** Particules a une main (ou a la poignee) d'une image de l'animation, a la position actuelle du lanceur. */
        private void handFx(String anim, int frame, int index, String fx, float scale, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
            float[] fr = ExecTrajectoires.frame(anim, frame);
            if (fr == null) return;
            var rng = ThreadLocalRandom.current();
            SpellFx.fx(fx, ExecTrajectoires.world(feet(s), fwd, fr, index).add(rng.nextDouble(-0.08, 0.08), rng.nextDouble(-0.08, 0.08), rng.nextDouble(-0.08, 0.08)), scale, s, b);
        }

        private Vector3d feet(Store<EntityStore> s) {
            Vector3d p = SpellFx.position(caster, s);
            return p != null ? p : new Vector3d(origin);
        }

        private Ghost nearestGhost(Vector3d c) {
            Ghost best = null;
            for (Ghost g : ghosts) if (best == null || g.pos.distanceSquared(c) < best.pos.distanceSquared(c)) best = g;
            return best;
        }

        /** Ennemis dans le cone devant soi (demi-angle en degres). */
        private List<Ref<EntityStore>> cone(Vector3d feet, Vector3d f, double reach, double halfDeg, Store<EntityStore> s) {
            List<Ref<EntityStore>> out = new ArrayList<>();
            double limit = Math.toRadians(halfDeg);
            for (Ref<EntityStore> e : SpellFx.enemiesAround(caster, feet, reach + 0.5, s)) {
                Vector3d p = SpellFx.position(e, s);
                if (p == null) continue;
                Vector3d to = new Vector3d(p.x - feet.x, 0, p.z - feet.z);
                if (to.lengthSquared() > 1.0 && to.normalize().angle(f) > limit) continue;
                out.add(e);
            }
            return out;
        }

        private List<Ref<EntityStore>> nearest(Vector3d center, double radius, int max, Store<EntityStore> s) {
            List<Ref<EntityStore>> all = new ArrayList<>(SpellFx.enemiesAround(caster, center, radius, s));
            all.sort(Comparator.comparingDouble(e -> { Vector3d p = SpellFx.position(e, s); return p == null ? 1e9 : p.distanceSquared(center); }));
            return all.size() > max ? new ArrayList<>(all.subList(0, max)) : all;
        }

        private boolean big(Ref<EntityStore> e, Store<EntityStore> s) {
            return s.getComponent(e, Player.getComponentType()) == null && CloneFx.maxHealth(e, s) >= BIG_HP;
        }

        /** Coup d'execution (degats x2 sur les gros monstres, jamais d'execution sur eux). */
        private void strike(Ref<EntityStore> e, float amount, Vector3d kb, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
            if (e == null || !e.isValid() || amount <= 0) return;
            SpellFx.damage(caster, e, "Physical", big(e, s) ? amount * 2 : amount, kb, "Impact_Strong", b);
        }

        /** Decapitation : un ennemi (ni joueur, ni gros monstre) sous le seuil du rang apres la derniere coupe. */
        private void executions(Store<EntityStore> s, CommandBuffer<EntityStore> b) {
            int health = DefaultEntityStatTypes.getHealth();
            int count = 0;
            for (Ref<EntityStore> e : victims) {
                if (!e.isValid() || RuneSpellRuntime.isDying(e) || s.getComponent(e, Player.getComponentType()) != null) continue;
                float max = CloneFx.maxHealth(e, s), hp = MartialKi.stat(e, health, s);
                if (max <= 0 || max >= BIG_HP || hp <= 0 || hp > max * EXECUTE[tier - 1]) continue;
                Vector3d p = SpellFx.position(e, s);
                if (p != null) {
                    SpellFx.fx(FX_CRIT, new Vector3d(p).add(0, 1.6, 0), 1.0f, s, b);
                    SpellFx.fx(FX_AIR, new Vector3d(p).add(0, 1.6, 0), (float) Math.toDegrees(Math.atan2(fwd.x, fwd.z)), 0f, 0.6f, s, b);
                }
                SpellFx.damage(caster, e, "Physical", max * 1_000f, new Vector3d(0, 2, 0), "Impact_Strong", b);
                count++;
            }
            if (count > 0) MartialKi.notify(caster, s, "<color:gold>Exécution !</color>" + (count > 1 ? " <color:gray>×" + count + "</color>" : ""),
                    NotificationStyle.Success);
        }

        /** Image remanente du lanceur, katana en main (s'il a pu etre attache). */
        private Ghost ghost(Vector3d at, Vector3d look, long until, String anim, boolean crouch, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
            Ref<EntityStore> ref = SpellFx.spawnModel(caster, GHOST_CARRIER, at, new Vector3d(0, 0, 1), b);
            if (ref == null) return null;
            SpellFx.notSaved(ref, s, b);
            Ghost g = new Ghost(ref, new Vector3d(at), look, until, anim);
            g.crouch = crouch;
            ghosts.add(g);
            return g;
        }

        private void ghostAnim(Ghost g, String anim, Store<EntityStore> s) {
            g.anim = anim;
            if (g.dressed && g.ref.isValid()) AnimationUtils.playAnimation(g.ref, AnimationSlot.Action, SET_DRAWN, anim, true, s);
        }

        private void tickGhosts(long now, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
            for (var it = ghosts.iterator(); it.hasNext(); ) {
                Ghost g = it.next();
                if (now >= g.until) { SpellFx.remove(g.ref, b); it.remove(); continue; }
                if (!g.ref.isValid()) continue;                                      // valide au tick suivant
                if (!g.dressed) {
                    g.dressed = true;
                    Model m = armed != null ? armed : model;
                    if (m != null) b.putComponent(g.ref, ModelComponent.getComponentType(), new ModelComponent(m));
                    if (skin != null) b.putComponent(g.ref, PlayerSkinComponent.getComponentType(), new PlayerSkinComponent(skin));
                    MovementStatesComponent ms = new MovementStatesComponent();
                    if (g.crouch) {
                        MovementStates st = new MovementStates();
                        st.crouching = true;
                        st.onGround = true;
                        ms.setMovementStates(st);
                    }
                    b.putComponent(g.ref, MovementStatesComponent.getComponentType(), ms);
                    SpellFx.effect(g.ref, GHOST_EFFECT, b);
                    AnimationUtils.playAnimation(g.ref, AnimationSlot.Action, SET_DRAWN, g.anim, true, s);
                }
                SpellFx.hold(g.ref, g.pos, g.rot, s);
            }
        }

        // ===============================================================================================================

        @Override
        public float onOwnerHurt(Ref<EntityStore> attacker, float amount, String causeId) {
            return System.currentTimeMillis() < intangibleUntil ? 0f : amount;    // intouchable pendant la ruee
        }

        @Override
        public boolean tick(Ref<EntityStore> c, long now, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
            if (RuneSpellRuntime.isDying(c)) return true;                       // mort : le geste s'interrompt (cleanup libere tout)
            tickCount++;
            while (!steps.isEmpty() && steps.get(0).at() <= now) {
                Step st = steps.remove(0);
                try { st.act().run(now, s, b); } catch (Exception e) { EldaniorLogger.error("ExecutionCeleste: etape", e); }
            }
            for (var it = fxs.iterator(); it.hasNext(); ) {
                Fx f = it.next();
                boolean done;
                try { done = f.tick(now, s, b); } catch (Exception e) { EldaniorLogger.error("ExecutionCeleste: effet", e); done = true; }
                if (done) it.remove();
            }
            tickGhosts(now, s, b);
            return steps.isEmpty() && fxs.isEmpty() && ghosts.isEmpty() && now > endAt;
        }

        @Override
        public void cleanup(CommandBuffer<EntityStore> cb) {
            for (Ghost g : ghosts) SpellFx.remove(g.ref, cb);
            ghosts.clear();
            swords.clear();
            unroot(cb);
            releaseVictims(cb);
        }

        @Override
        public void abort() {
            for (Ghost g : ghosts) RuneSpellRuntime.removeLater(g.ref);
            ghosts.clear();
        }
    }

    // ===================================================================================================================

    /** Coupe droite (deux extremites) centree sur c, dans le plan perpendiculaire a look : 0 horizontale, 1 verticale,
     * 2 et 3 diagonales, 4 remontante. */
    static Vector3d[] cutLine(Vector3d c, Vector3d look, int style, double length) {
        Vector3d side = new Vector3d(look.z, 0, -look.x);
        Vector3d d = switch (style) {
            case 0 -> new Vector3d(side);
            case 1 -> new Vector3d(0, 1, 0);
            case 2 -> new Vector3d(side).add(0, 1, 0);
            case 3 -> new Vector3d(side).mul(-1).add(0, 1, 0);
            default -> new Vector3d(side).add(0, -0.5, 0);
        };
        d.normalize().mul(length / 2);
        return new Vector3d[]{new Vector3d(c).sub(d), new Vector3d(c).add(d)};
    }

    /** Ligne lumineuse droite de a vers c (un point tous les step blocs, 24 au plus). */
    static void line(Vector3d a, Vector3d c, String fx, double step, float scale, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
        int n = (int) Math.min(24, Math.max(2, a.distance(c) / step));
        for (int i = 0; i <= n; i++) SpellFx.fx(fx, new Vector3d(a).lerp(c, i / (double) n), scale, s, b);
    }

    /** Une epee de Ki en at, la pointe tournee vers aim. */
    static void sword(String fx, Vector3d at, Vector3d aim, float scale, Store<EntityStore> s, CommandBuffer<EntityStore> b) {
        Vector3d to = new Vector3d(aim).sub(at);
        float yaw = (float) Math.toDegrees(Math.atan2(to.x, to.z));
        float pitch = (float) Math.toDegrees(Math.atan2(-to.y, Math.sqrt(to.x * to.x + to.z * to.z)));
        SpellFx.fx(fx, at, yaw, pitch, scale, s, b);
    }

    static Vector3d chest(Ref<EntityStore> e, Store<EntityStore> s) {
        Vector3d p = e != null && e.isValid() ? SpellFx.position(e, s) : null;
        return p == null ? null : new Vector3d(p).add(0, 1.1, 0);
    }

    static Vector3d ground(Vector3d p, Store<EntityStore> s) {
        return SpellFx.ground(SpellFx.world(s), new Vector3d(p.x, p.y - 2, p.z));
    }

    static Vector3d randomFlat() {
        var r = ThreadLocalRandom.current();
        return flat(new Vector3d(r.nextDouble(-1, 1), 0, r.nextDouble(-1, 1)));
    }

    /** Modele du lanceur avec le katana au clair en main droite et le fourreau vide en main gauche (images remanentes). */
    static Model armedModel(Model m, LuoKatanas.Katana k) {
        if (m == null || k == null) return null;
        try {
            List<ModelAttachment> atts = new ArrayList<>();
            if (m.getAttachments() != null) java.util.Collections.addAll(atts, m.getAttachments());
            for (String id : new String[]{k.drawn(), k.sheathEmpty()}) {
                Item it = Item.getAssetMap().getAsset(id);
                if (it != null && it.getModel() != null) atts.add(new ModelAttachment(it.getModel(), it.getTexture(), null, null, 1));
            }
            return new Model(m.getModelAssetId(), m.getScale(), m.getRandomAttachmentIds(), atts.toArray(new ModelAttachment[0]),
                    m.getBoundingBox(), m.getModel(), m.getTexture(), m.getGradientSet(), m.getGradientId(), m.getEyeHeight(),
                    m.getCrouchOffset(), m.getSittingOffset(), m.getSleepingOffset(), m.getAnimationSetMap(), m.getCamera(), m.getLight(),
                    m.getParticles(), m.getTrails(), m.getBlockCollisionEffects(), m.getPhysicsValues(), m.getDetailBoxes(), m.getPhobia(), m.getPhobiaModelAssetId());
        } catch (Exception e) {
            EldaniorLogger.error("ExecutionCeleste: katana des images", e);
            return null;
        }
    }

    static Vector3d flat(Vector3d v) {
        Vector3d f = new Vector3d(v.x, 0, v.z);
        return f.lengthSquared() < 1e-6 ? new Vector3d(0, 0, 1) : f.normalize();
    }
}
