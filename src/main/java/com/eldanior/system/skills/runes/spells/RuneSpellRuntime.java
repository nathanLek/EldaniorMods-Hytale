package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Moteur commun des sorts de rune : registre, file de lancement, instances actives par joueur.
 *
 * Garanties :
 *  - un sort qui leve une exception est arrete et nettoye, sans faire tomber le monde ;
 *  - un meme lancement n'est execute qu'une fois (file videe a chaque tick) ;
 *  - deconnexion : instances abandonnees et file videe ;
 *  - lanceur invalide : instances nettoyees.
 */
public final class RuneSpellRuntime {

    private RuneSpellRuntime() {}

    private static final Map<String, RuneSpell> spells = new ConcurrentHashMap<>();
    private static final Map<UUID, Queue<RuneSpell>> pending = new ConcurrentHashMap<>();
    private static final Map<UUID, List<RuneSpell.Instance>> active = new ConcurrentHashMap<>();
    /** Clics recus par l'evenement souris (thread reseau), livres au prochain tick du joueur. */
    private record Click(boolean left, Ref<EntityStore> target) {}
    private static final Map<UUID, Queue<Click>> clicks = new ConcurrentHashMap<>();
    /** Interactions deja vues par joueur (detection des nouveaux clics) et dernier clic livre par bouton (anti-doublon). */
    private static final Map<UUID, Set<Integer>> seenPrimary = new ConcurrentHashMap<>(), seenSecondary = new ConcurrentHashMap<>();
    private static final Map<UUID, long[]> lastClick = new ConcurrentHashMap<>();
    private static final long CLICK_DEDUP_MS = 250;
    private static final double CLICK_TARGET_RANGE = 30.0;
    /** Entites a retirer des qu'un CommandBuffer est disponible (sorts abandonnes a la deconnexion). */
    private static final Queue<Ref<EntityStore>> orphans = new ConcurrentLinkedQueue<>();

    public static void register(RuneSpell spell) {
        if (spells.putIfAbsent(spell.id(), spell) != null) EldaniorLogger.warn("[RuneSpell] Sort deja enregistre : " + spell.id());
    }

    public static RuneSpell get(String id) { return id == null ? null : spells.get(id); }

    // ------------------------------------------------------------------ touche T (2026-12-20)
    /** Lancer de T en attente : le moteur ne relit la rune que dans les cases -11 (AbilityCastUtil.castAbility), donc
     *  l'interaction RuneSpell de la chaine T la reconnait par cette attente (passifs de rune, cout deja paye par le mod). */
    private record TCast(String spell, float cost, long deadline) { }
    private static final Map<UUID, TCast> tCasts = new ConcurrentHashMap<>();

    /** Competences : la chaine de T vient de partir ; si son sort n'est pas lance avant deadline, voir {@link #expiredT}. */
    public static void expectT(UUID uuid, String spellId, float cost, long deadline) {
        if (uuid != null && spellId != null) tCasts.put(uuid, new TCast(spellId, cost, deadline));
    }

    public static boolean hasPendingT() { return !tCasts.isEmpty(); }

    /** Lancers T deja partis par le secours : la chaine arrivee en retard ne relance pas le sort. */
    private static final Map<UUID, TCast> tFired = new ConcurrentHashMap<>();

    /** RuneSpellInteraction : cout du lancer T attendu pour ce sort (et l'oublie) ; NaN si le secours l'a deja lance ; sinon null. */
    static Float takeT(UUID uuid, String spellId) {
        if (uuid == null) return null;
        TCast f = tFired.get(uuid);
        if (f != null && f.spell().equals(spellId) && System.currentTimeMillis() < f.deadline() && tFired.remove(uuid, f)) return Float.NaN;
        TCast t = tCasts.get(uuid);
        if (t == null || !t.spell().equals(spellId) || !tCasts.remove(uuid, t)) return null;
        return t.cost();
    }

    /** Lancer T dont la chaine n'a pas atteint son sort a temps : le lance directement (secours) et renvoie son id, sinon null. */
    public static String fireExpiredT(UUID uuid, Ref<EntityStore> caster) {
        TCast t = uuid != null ? tCasts.get(uuid) : null;
        if (t == null || System.currentTimeMillis() < t.deadline() || !tCasts.remove(uuid, t)) return null;
        tFired.put(uuid, new TCast(t.spell(), 0f, System.currentTimeMillis() + 3000));
        queue(caster, t.spell(), true, t.cost());
        return t.spell();
    }

    /** Joueurs reduits au silence (Silence du Neant) : leurs runes se dissipent jusqu'a l'echeance. */
    private static final Map<UUID, Long> silencedUntil = new ConcurrentHashMap<>();

    /** Interdit les runes du joueur jusqu'a until (ms) ; prolonge seulement. */
    static void silence(UUID uuid, long until) {
        if (uuid != null) silencedUntil.merge(uuid, until, Math::max);
    }

    /** Runes lancees depuis leur objet en attente de leur tick : cout en mana cumule (passifs de rune, 2026-11-29). */
    private static final Map<UUID, Float> runeCasts = new ConcurrentHashMap<>();
    /** Sorts deja lances depuis un objet de rune (les autres : mousquets, armes, duel...). */
    private static final Set<String> runeSpellIds = ConcurrentHashMap.newKeySet();
    /** Instances nees d'une rune (Affinite Runique sur leurs degats). */
    private static final Set<RuneSpell.Instance> runeInstances =
            java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));
    private static final ThreadLocal<Boolean> RUNE_CONTEXT = ThreadLocal.withInitial(() -> false);
    /** Ecole et lueur des techniques martiales en cours (Lumieres, 6e vague) ; faibles comme runeInstances. */
    private static final Map<RuneSpell.Instance, String> instanceEcole =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    /** Contexte des degats de chaque instance (rune ou arme tenue au lancement, Degats). */
    private static final Map<RuneSpell.Instance, Degats.Ctx> instanceSpell =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final Map<RuneSpell.Instance, Lumieres.Light> instanceGlow =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** true pendant le lancement ou le tick d'un sort ne d'une rune (SpellFx.damage : Affinite Runique). */
    static boolean inRune() { return RUNE_CONTEXT.get(); }

    /** Lancement d'une rune depuis son objet (RuneSpellInteraction) : comme queue, plus les passifs de rune au depart. */
    static void queue(Ref<EntityStore> caster, String spellId, boolean rune, float manaCost) {
        if (rune && statutSilenced(caster)) return;                               // Malediction du Silence (2026-11-29)
        if (!queue(caster, spellId) || !rune) return;
        runeSpellIds.add(spellId);
        UUID uuid = SpellFx.uuid(caster, caster.getStore());
        if (uuid != null) runeCasts.merge(uuid, Math.max(0f, manaCost), Float::sum);
    }

    /** Malediction du Silence : la rune se dissipe (le joueur est prevenu, au plus une fois par seconde). */
    private static final Map<UUID, Long> silenceNotice = new ConcurrentHashMap<>();

    private static boolean statutSilenced(Ref<EntityStore> caster) {
        try {
            var store = caster.getStore();
            var data = store.getComponent(caster, com.eldanior.system.EldaniorSystem.get().getPlayerLevelDataType());
            if (!com.eldanior.system.statuts.Statuts.silenced(data)) return false;
            UUID uuid = SpellFx.uuid(caster, store);
            long now = System.currentTimeMillis();
            Long last = uuid != null ? silenceNotice.get(uuid) : null;
            if (uuid != null && (last == null || now - last > 1000)) {
                silenceNotice.put(uuid, now);
                var pr = store.getComponent(caster, com.hypixel.hytale.server.core.universe.PlayerRef.getComponentType());
                if (pr != null) com.eldanior.system.Leveling.utils.NotificationHelper.sendWarning(pr, "Malédiction du Silence : la rune se dissipe.");
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Appele par l'interaction JSON : le sort part au prochain tick du lanceur. */
    static boolean queue(Ref<EntityStore> caster, String spellId) {
        RuneSpell spell = get(spellId);
        if (spell == null) { EldaniorLogger.warn("[RuneSpell] Sort inconnu : " + spellId + " (enregistre-le dans RuneSpells)"); return false; }
        UUID uuid = SpellFx.uuid(caster, caster.getStore());
        if (uuid == null) return false;
        Long silenced = silencedUntil.get(uuid);
        if (silenced != null) {
            if (System.currentTimeMillis() < silenced) return false;              // la rune se dissipe dans le silence
            silencedUntil.remove(uuid, silenced);
        }
        pending.computeIfAbsent(uuid, _ -> new ConcurrentLinkedQueue<>()).add(spell);
        return true;
    }

    /** Fait avancer une instance hors rune (ex. dash de l'esquive automatique) avec les sorts du joueur, des son prochain tick. */
    static void attach(UUID uuid, RuneSpell.Instance instance) {
        if (uuid != null && instance != null) active.computeIfAbsent(uuid, _ -> new CopyOnWriteArrayList<>()).add(instance);
    }

    /** A appeler depuis Instance.abort() : l'entite sera retiree au prochain tick d'un joueur du meme monde. */
    static void removeLater(Ref<EntityStore> ref) {
        if (ref != null) orphans.add(ref);
    }

    /** Evenement souris global (enregistre dans EldaniorSystem) : retenu seulement si un sort actif du joueur ecoute les clics. */
    public static void onMouseButton(com.hypixel.hytale.server.core.event.events.player.PlayerMouseButtonEvent e) {
        try {
            var mb = e.getMouseButton();
            if (mb == null || mb.state != com.hypixel.hytale.protocol.MouseButtonState.Pressed || e.getPlayerRefComponent() == null) return;
            boolean left = mb.mouseButtonType == com.hypixel.hytale.protocol.MouseButtonType.Left;
            if (!left && mb.mouseButtonType != com.hypixel.hytale.protocol.MouseButtonType.Right) return;
            UUID uuid = e.getPlayerRefComponent().getUuid();
            List<RuneSpell.Instance> list = uuid == null ? null : active.get(uuid);
            if (list == null || list.stream().noneMatch(RuneSpell.Instance::listensClicks)) return;
            clicks.computeIfAbsent(uuid, _ -> new ConcurrentLinkedQueue<>()).add(new Click(left, e.getTargetEntityRef()));
        } catch (Exception ex) {
            EldaniorLogger.error("[RuneSpell] clic", ex);
        }
    }

    /** Coups « echo » (rejoues par un sort) a ne pas renvoyer au sort : evite les boucles infinies de copie. */
    private record Echo(Ref<EntityStore> target, float amount, long until) {}
    private static final Queue<Echo> echoes = new ConcurrentLinkedQueue<>();

    /** A appeler juste avant d'infliger un coup copie : ce coup ne sera pas renvoye a onOwnerHit. */
    static void markEcho(Ref<EntityStore> target, float amount) {
        echoes.add(new Echo(target, amount, System.currentTimeMillis() + 1_000));
    }

    /** Invocations des sorts (clones, doubles) : leur lanceur, et si elles sont intouchables. */
    private record Summon(Ref<EntityStore> owner, boolean invulnerable) {}
    private static final Map<Ref<EntityStore>, Summon> summons = new ConcurrentHashMap<>();

    static void registerSummon(Ref<EntityStore> owner, Ref<EntityStore> summon, boolean invulnerable) {
        if (owner != null && summon != null) summons.put(summon, new Summon(owner, invulnerable));
    }

    static void unregisterSummon(Ref<EntityStore> summon) {
        if (summon != null) summons.remove(summon);
    }

    /** Invocations mortelles qui ont recu un coup fatal : le sort les dissipe au lieu de les laisser mourir (pas de butin). */
    private static final Set<Ref<EntityStore>> dying = ConcurrentHashMap.newKeySet();

    static boolean isSummon(Ref<EntityStore> ref) { return ref != null && summons.containsKey(ref); }

    /**
     * Role PNJ d'une invocation de sort (clones, double) : les systemes des monstres (niveau, PV virtuels, plaque de nom,
     * reduction de degats) doivent l'ignorer, sinon la copie trahit le lanceur et perd ses PV calcules par le sort.
     */
    public static boolean isSummonRole(String npcTypeId) {
        return npcTypeId != null && (npcTypeId.startsWith("Eldanior_Clone_") || npcTypeId.startsWith("Eldanior_Summon_") || npcTypeId.equals("Eldanior_Doppel")
                || npcTypeId.startsWith("Eldanior_Familier_")                       // familiers : PV, niveau et nom geres par FamilierManager
                || npcTypeId.equals(com.eldanior.system.dojo.Mannequins.ID)         // mannequin du dojo : vie, plaque geres par Mannequins
                || npcTypeId.equals(com.eldanior.system.corps.CorpsManager.ROLE));  // corps laisse a la mort (2026-11-29)
    }

    static boolean isDying(Ref<EntityStore> summon) { return summon != null && dying.contains(summon); }

    static void forgetSummon(Ref<EntityStore> summon) {
        unregisterSummon(summon);
        if (summon != null) dying.remove(summon);
    }

    /**
     * Appele par DivineDamageSystem : true si le coup doit etre annule (invocation intouchable, coup entre un lanceur et ses
     * propres invocations ou entre deux invocations du meme lanceur, ou coup fatal sur une invocation : elle se dissipe).
     */
    public static boolean blocksDamage(Ref<EntityStore> attacker, Ref<EntityStore> target, float amount, Store<EntityStore> store) {
        if (summons.isEmpty() || target == null) return false;
        Summon st = summons.get(target);
        if (st != null && (st.invulnerable() || dying.contains(target))) return true;
        Summon sa = attacker != null ? summons.get(attacker) : null;
        if (attacker != null && (sa != null || st != null)) {
            Ref<EntityStore> oa = sa != null ? sa.owner() : attacker, ot = st != null ? st.owner() : target;
            if (oa.equals(ot)) return true;
        }
        if (st == null) return false;
        try {
            var stats = store.getComponent(target, com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule.get().getEntityStatMapComponentType());
            var hp = stats != null ? stats.get(com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes.getHealth()) : null;
            if (hp != null && hp.get() - amount <= 1f) { dying.add(target); return true; }
        } catch (Exception e) {
            EldaniorLogger.error("[RuneSpell] vie d'une invocation", e);
        }
        return false;
    }

    /**
     * Appele par DivineDamageSystem pour chaque coup recu par une entite : si c'est un lanceur avec des sorts actifs, ses
     * instances peuvent reduire ou annuler le coup (onOwnerHurt) puis empecher un coup mortel (preventOwnerDeath).
     * Renvoie le montant a appliquer (0 = coup annule).
     */
    public static float onOwnerHurt(Ref<EntityStore> target, Ref<EntityStore> attacker, float amount, String causeId,
                                    Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        if (active.isEmpty() || target == null || !target.isValid()) return amount;
        UUID uuid = SpellFx.uuid(target, store);
        List<RuneSpell.Instance> list = uuid == null ? null : active.get(uuid);
        Ward ward = wards.get(target);
        if ((list == null || list.isEmpty()) && ward == null) return amount;
        if (list != null) for (RuneSpell.Instance instance : list) {
            try { amount = instance.onOwnerHurt(attacker, amount, causeId); } catch (Exception ex) { EldaniorLogger.error("[RuneSpell] coup recu", ex); }
            if (amount <= 0) return 0;
        }
        if (ward != null) {
            try { amount = ward.onHurt(target, attacker, amount); } catch (Exception ex) { EldaniorLogger.error("[RuneSpell] protection", ex); }
            if (amount <= 0) return 0;
        }
        try {
            var stats = store.getComponent(target, com.hypixel.hytale.server.core.modules.entitystats.EntityStatsModule.get().getEntityStatMapComponentType());
            var hp = stats != null ? stats.get(com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes.getHealth()) : null;
            if (hp == null || amount < hp.get()) return amount;
        } catch (Exception e) {
            EldaniorLogger.error("[RuneSpell] vie du lanceur", e);
            return amount;
        }
        if (list != null) for (RuneSpell.Instance instance : list) {
            try { if (instance.preventOwnerDeath(target, store, cb)) return 0; } catch (Exception ex) { EldaniorLogger.error("[RuneSpell] coup mortel", ex); }
        }
        if (ward != null) {
            try { if (ward.preventDeath(target, store, cb)) return 0; } catch (Exception ex) { EldaniorLogger.error("[RuneSpell] protection mortelle", ex); }
        }
        return amount;
    }

    /**
     * Protection posee par le sort d'un autre joueur sur une entite (allie beni) : memes crochets que onOwnerHurt et
     * preventOwnerDeath, mais pour une cible qui n'est pas le lanceur. Exemple : Resurrection.
     */
    interface Ward {
        default float onHurt(Ref<EntityStore> target, Ref<EntityStore> attacker, float amount) { return amount; }
        default boolean preventDeath(Ref<EntityStore> target, Store<EntityStore> store, CommandBuffer<EntityStore> cb) { return false; }
    }

    private static final Map<Ref<EntityStore>, Ward> wards = new ConcurrentHashMap<>();

    /** Pose (ou remplace) la protection d'une entite. */
    static void ward(Ref<EntityStore> target, Ward ward) { if (target != null && ward != null) wards.put(target, ward); }

    /** Retire toute protection posee sur cette entite (Lame Perce-Barriere, 2026-12-19). */
    static void clearWard(Ref<EntityStore> target) { if (target != null) wards.remove(target); }

    /** Retire la protection seulement si c'est encore celle-ci (un autre lanceur a pu la remplacer). */
    static void unward(Ref<EntityStore> target, Ward ward) { if (target != null) wards.remove(target, ward); }

    /** Vulnerabilites posees par les sorts (Revelation) : multiplicateur des degats subis et echeance. */
    private record Exposure(float multiplier, long until) {}
    private static final Map<Ref<EntityStore>, Exposure> exposures = new ConcurrentHashMap<>();

    /** La cible subit ses degats multiplies jusqu'a until (garde le plus fort multiplicateur en cours). */
    static void expose(Ref<EntityStore> target, float multiplier, long until) {
        if (target == null) return;
        exposures.merge(target, new Exposure(multiplier, until), (a, b) -> a.until() > System.currentTimeMillis() && a.multiplier() >= b.multiplier() ? new Exposure(a.multiplier(), Math.max(a.until(), b.until())) : b);
    }

    /** Appele par DivineDamageSystem : multiplicateur des degats subis par la cible (1 sans vulnerabilite). */
    public static float damageTakenMultiplier(Ref<EntityStore> target) {
        if (exposures.isEmpty() || target == null) return 1f;
        Exposure e = exposures.get(target);
        if (e == null) return 1f;
        if (System.currentTimeMillis() > e.until()) { exposures.remove(target, e); return 1f; }
        return e.multiplier();
    }

    /** Appele par DivineDamageSystem pour chaque coup inflige par une entite (montant brut). */
    public static void onDamageDealt(Ref<EntityStore> attacker, Ref<EntityStore> target, float amount) {
        if (active.isEmpty() || attacker == null || !attacker.isValid()) return;
        Arts.onAnyHit(attacker, target);                                     // marques des arts martiaux (Sceau des Deux Lunes)
        long now = System.currentTimeMillis();
        echoes.removeIf(e -> e.until() < now);
        for (Echo e : echoes) {
            if (e.target().equals(target) && Math.abs(e.amount() - amount) < 0.01f) { echoes.remove(e); return; }
        }
        UUID uuid = SpellFx.uuid(attacker, attacker.getStore());
        List<RuneSpell.Instance> list = uuid == null ? null : active.get(uuid);
        if (list == null) return;
        for (RuneSpell.Instance instance : list) {
            try { instance.onOwnerHit(target, amount); } catch (Exception ex) { EldaniorLogger.error("[RuneSpell] coup", ex); }
        }
    }

    /** Instance active de ce type pour ce joueur (sorts a bascule : Ki de l'Epee, Meditation martiale), sinon null. */
    static <T extends RuneSpell.Instance> T find(UUID uuid, Class<T> type) {
        List<RuneSpell.Instance> list = uuid == null ? null : active.get(uuid);
        if (list == null) return null;
        for (RuneSpell.Instance instance : list) if (type.isInstance(instance)) return type.cast(instance);
        return null;
    }

    /** Tick du lanceur (DivineSpellsSystem). */
    static void tick(UUID uuid, Ref<EntityStore> caster, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Lumieres.tick(store, cb);                                                    // lumieres des techniques (6e vague)
        for (int n = orphans.size(); n > 0; n--) {
            Ref<EntityStore> ref = orphans.poll();
            if (ref == null) break;
            if (!ref.isValid()) continue;
            if (ref.getStore() == store) SpellFx.remove(ref, cb); else orphans.add(ref);
        }
        Queue<RuneSpell> queue = pending.get(uuid);
        if (queue != null) {
            for (RuneSpell spell; (spell = queue.poll()) != null; ) {
                boolean rune = runeSpellIds.contains(spell.id());
                RUNE_CONTEXT.set(rune);
                try {
                    if (rune) Elixirs.onTechnique(uuid, spell.id());                          // Dissimulation coupee (2026-12-20)
                    String ecole = rune ? ArtsMartiaux.ecole("Rune_" + spell.id()) : null;   // technique martiale : sa lumiere
                    Lumieres.Light glow = Lumieres.glow(ecole, caster, store);
                    Lumieres.ECOLE.set(ecole);
                    Degats.Ctx dctx = Degats.ctxOf(spell.id(), rune, caster, store);         // bareme de rarete (2026-12-21)
                    Degats.enter(dctx);
                    RuneSpell.Instance instance;
                    try { instance = spell.start(caster, store, cb); } finally { Lumieres.ECOLE.remove(); Degats.exit(); }
                    if (instance != null && dctx != null) instanceSpell.put(instance, dctx);
                    if (instance != null && ecole != null) { instanceEcole.put(instance, ecole); if (glow != null) instanceGlow.put(instance, glow); }
                    else Lumieres.stop(glow);                                                  // instantanee : la lueur s'eteint apres le coup
                    if (rune && com.eldanior.system.skills.runes.spells.ArtsMartiaux.is("Rune_" + spell.id()))   // suivi en jeu (2026-12-20)
                        EldaniorLogger.info("[RuneSpell] technique " + spell.id() + (instance != null ? " lancee" : " jouee (instantanee ou sans cible)"));
                    com.eldanior.system.skills.runes.RuneStats.onCast(uuid, spell.id());   // statistiques admin
                    if (instance != null) {
                        if (rune) runeInstances.add(instance);
                        active.computeIfAbsent(uuid, _ -> new CopyOnWriteArrayList<>()).add(instance);
                    }
                } catch (Exception e) {
                    EldaniorLogger.error("[RuneSpell] " + spell.id() + " : lancement", e);
                } finally {
                    RUNE_CONTEXT.set(false);
                }
            }
            if (queue.isEmpty()) pending.remove(uuid);
        }
        Float runeCost = runeCasts.remove(uuid);
        if (runeCost != null) {
            try { com.eldanior.system.skills.skillsInteraction.PassiveHooks.onRuneCast(uuid, caster, store, runeCost); }
            catch (Exception e) { EldaniorLogger.error("[RuneSpell] passifs de rune", e); }
            try {                                    // Mana Fele : la rune coute plus (2026-11-29) ; bijoux : moins (2026-12-14)
                var data = store.getComponent(caster, com.eldanior.system.EldaniorSystem.get().getPlayerLevelDataType());
                float extra = runeCost * com.eldanior.system.statuts.Statuts.runeCostExtra(data);
                if (extra != 0f) {
                    var map = store.getComponent(caster, com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap.getComponentType());
                    int manaId = com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes.getMana();
                    var mana = map != null ? map.get(manaId) : null;
                    if (mana != null) map.setStatValue(manaId, Math.max(0f, Math.min(mana.getMax(), mana.get() - extra)));
                }
            } catch (Exception e) { EldaniorLogger.error("[RuneSpell] cout du Mana Fele", e); }
        }
        List<RuneSpell.Instance> list = active.get(uuid);
        Queue<Click> pendingClicks = clicks.remove(uuid);
        if (list == null) { seenPrimary.remove(uuid); seenSecondary.remove(uuid); return; }
        boolean listening = list.stream().anyMatch(RuneSpell.Instance::listensClicks);
        List<Click> all = new ArrayList<>();
        if (pendingClicks != null) all.addAll(pendingClicks);
        if (listening) pollInteractions(uuid, caster, store, all); else { seenPrimary.remove(uuid); seenSecondary.remove(uuid); }
        long nowClick = System.currentTimeMillis();
        long[] last = lastClick.computeIfAbsent(uuid, _ -> new long[]{0, 0});
        for (Click c : all) {
            int b = c.left() ? 0 : 1;
            if (nowClick - last[b] < CLICK_DEDUP_MS) continue;                                   // meme clic vu par les deux voies
            last[b] = nowClick;
            for (RuneSpell.Instance instance : list) {
                if (!instance.listensClicks()) continue;
                RUNE_CONTEXT.set(runeInstances.contains(instance));
                Degats.enter(instanceSpell.get(instance));
                try { instance.onClick(c.left(), c.target(), caster, store, cb); } catch (Exception e) { EldaniorLogger.error("[RuneSpell] clic", e); }
                finally { RUNE_CONTEXT.set(false); Degats.exit(); }
            }
        }
        long now = System.currentTimeMillis();
        for (RuneSpell.Instance instance : list) {
            boolean done;
            RUNE_CONTEXT.set(runeInstances.contains(instance));
            Lumieres.ECOLE.set(instanceEcole.get(instance));
            Degats.enter(instanceSpell.get(instance));
            try {
                done = !caster.isValid() || instance.tick(caster, now, store, cb);
            } catch (Exception e) {
                EldaniorLogger.error("[RuneSpell] sort interrompu sur erreur", e);
                done = true;
            } finally {
                RUNE_CONTEXT.set(false);
                Lumieres.ECOLE.remove();
                Degats.exit();
            }
            if (!done) continue;
            instanceEcole.remove(instance);
            instanceSpell.remove(instance);
            Lumieres.stop(instanceGlow.remove(instance));
            try { instance.cleanup(cb); } catch (Exception e) { EldaniorLogger.error("[RuneSpell] nettoyage", e); }
            list.remove(instance);
        }
        if (list.isEmpty()) active.remove(uuid);
    }

    /**
     * Nouveaux clics detectes par les chaines d'interaction (Primary = clic gauche, Secondary = clic droit) : fonctionne
     * meme quand l'evenement souris n'est pas emis (rune en main). La premiere lecture sert de reference (pas de clic).
     */
    private static void pollInteractions(UUID uuid, Ref<EntityStore> caster, Store<EntityStore> store, List<Click> out) {
        Set<Integer> primary = SpellFx.chains(caster, store, com.hypixel.hytale.protocol.InteractionType.Primary);
        Set<Integer> secondary = SpellFx.chains(caster, store, com.hypixel.hytale.protocol.InteractionType.Secondary);
        Set<Integer> oldP = seenPrimary.put(uuid, primary), oldS = seenSecondary.put(uuid, secondary);
        boolean left = oldP != null && primary.stream().anyMatch(id -> !oldP.contains(id));
        boolean right = oldS != null && secondary.stream().anyMatch(id -> !oldS.contains(id));
        if (!left && !right) return;
        Ref<EntityStore> target = SpellFx.targetLiving(caster, store, CLICK_TARGET_RANGE);
        if (left) out.add(new Click(true, target));
        if (right) out.add(new Click(false, target));
    }

    public static void handleDisconnect(UUID uuid) {
        pending.remove(uuid);
        tCasts.remove(uuid);
        tFired.remove(uuid);
        clicks.remove(uuid);
        seenPrimary.remove(uuid);
        seenSecondary.remove(uuid);
        lastClick.remove(uuid);
        List<RuneSpell.Instance> list = active.remove(uuid);
        if (list == null) return;
        for (RuneSpell.Instance instance : list) {
            try { instance.abort(); } catch (Exception e) { EldaniorLogger.error("[RuneSpell] abandon", e); }
        }
    }
}
