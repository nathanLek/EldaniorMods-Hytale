package com.eldanior.system.skills.runes.spells;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.modules.physics.util.PhysicsMath;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

/**
 * Figure d'energie d'une technique martiale (2026-12-20) : phenix de feu, dragon de Ki spectral, dragon d'or, qilin.
 * Modeles animes du jeu retextures, avec flammes accrochees aux os et lumiere portee (scripts/runes/arts/gen_figures_martiales.py,
 * Server/Models/Projectiles/Arts/Arts_*.json). L'entite n'est qu'un modele (ni IA ni collisions), deplacee ici a chaque tick.
 *
 * Demande de l'utilisateur : une technique qui porte le nom d'une creature doit montrer cette creature pendant l'attaque.
 */
final class Figure {

    static final String PHENIX = "Arts_Phenix", DRAGON_SPECTRAL = "Arts_Dragon_Spectral", DRAGON_OR = "Arts_Dragon_Or",
            QILIN = "Arts_Qilin";
    // 2e vague (2026-12-20) : mains, masque, croissants, lance, aiguille, oeil, orbe, dragon-tempete
    static final String MAIN_OMBRE = "Arts_Main_Ombre", MAIN_SANG = "Arts_Main_Sang", MAIN_OR = "Arts_Main_Or",
            VISAGE_DEMON = "Arts_Visage_Demon", CROISSANT_BLANC = "Arts_Croissant_Blanc", CROISSANT_BLANC_V = "Arts_Croissant_Blanc_V",
            CROISSANT_SANG = "Arts_Croissant_Sang", CROISSANT_POURPRE = "Arts_Croissant_Pourpre", CROISSANT_OMBRE = "Arts_Croissant_Ombre",
            CROISSANT_OR_V = "Arts_Croissant_Or_V", LANCE_BLANCHE = "Arts_Lance_Blanche", AIGUILLE_VIDE = "Arts_Aiguille_Vide",
            OEIL_VIDE = "Arts_Oeil_Vide", ORBE_FOUDRE = "Arts_Orbe_Foudre", DRAGON_TEMPETE = "Arts_Dragon_Tempete";

    final Vector3d pos = new Vector3d(), dir = new Vector3d(0, 0, 1);
    Ref<EntityStore> ref;
    /** Etat d'animation demande avant que l'entite existe (elle nait au tick suivant le spawn). */
    private String wantAnim;
    private String playing = "Idle";

    // Etats d'animation des figures (AnimationSets ecrits par gen_figures_martiales.py)
    static final String A_VOL = "Idle", A_PLANE = "Plane", A_SURPLACE = "Surplace", A_CRI = "Cri", A_SECOUSSE = "Secousse",
            A_GALOP = "Galop", A_CHARGE = "Charge", A_IMPACT = "Impact", A_CABRE = "Cabre";

    private Figure() {}

    /** Fait apparaitre la figure a at, tournee vers dir. Ne renvoie jamais null (figure vide si le modele manque). */
    static Figure spawn(String model, float scale, Vector3d at, Vector3d dir, Store<EntityStore> store, CommandBuffer<EntityStore> cb) {
        Figure f = new Figure();
        f.pos.set(at);
        if (dir != null && dir.lengthSquared() > 1e-6) f.dir.set(dir).normalize();
        f.ref = SpellFx.spawnStatic(model, scale, at, rotation(f.dir, 0.6), store, cb);
        if (f.ref == null) com.eldanior.system.config.EldaniorLogger.error("[Figure] modele introuvable ou refuse : " + model);
        return f;
    }

    /** Change d'etat d'animation (A_PLANE, A_CRI...) ; un etat a sens unique se rejoue s'il est redemande apres un autre. */
    void anim(String set, Store<EntityStore> store) {
        if (set == null || set.equals(playing) && wantAnim == null) return;
        if (SpellFx.anim(ref, set, store)) { playing = set; wantAnim = null; } else wantAnim = set;
    }

    private void flushAnim(Store<EntityStore> store) {
        if (wantAnim != null && SpellFx.anim(ref, wantAnim, store)) { playing = wantAnim; wantAnim = null; }
    }

    /** Place la figure (tournee vers look ; tangage adouci par pitchK, 0 = a plat). */
    void place(Vector3d at, Vector3d look, double pitchK, Store<EntityStore> store) {
        flushAnim(store);
        pos.set(at);
        if (look != null && look.lengthSquared() > 1e-6) dir.set(look).normalize();
        SpellFx.hold(ref, pos, rotation(dir, pitchK), store);
    }

    /** Avance de dist blocs le long de dir, en ondulant (amplitude amp a la frequence waveHz) : vol vivant, pas une glissade. */
    void fly(double dist, double amp, double waveHz, long elapsedMs, Store<EntityStore> store) {
        flushAnim(store);
        Vector3d step = new Vector3d(dir).mul(dist);
        double t = elapsedMs / 1000.0;
        double bob = amp * Math.sin(t * waveHz * Math.PI * 2);
        Vector3d at = new Vector3d(pos).add(step);
        Vector3d shown = new Vector3d(at).add(0, bob, 0);
        pos.set(at);
        SpellFx.hold(ref, shown, rotation(new Vector3d(dir).add(0, amp * Math.cos(t * waveHz * Math.PI * 2) * 0.35, 0), 0.6), store);
    }

    /** Tourne progressivement vers la cible (k = part du virage par tick, 0..1). */
    void steer(Vector3d toward, double k) {
        if (toward == null) return;
        Vector3d want = new Vector3d(toward).sub(pos);
        if (want.lengthSquared() < 1e-6) return;
        dir.lerp(want.normalize(), Math.max(0, Math.min(1, k))).normalize();
    }

    /** Avance de dist blocs vers le point to (sans ondulation) ; true une fois arrivee. */
    boolean glide(Vector3d to, double dist, double pitchK, Store<EntityStore> store) {
        Vector3d d = new Vector3d(to).sub(pos);
        double len = d.length();
        if (len <= dist || len < 1e-6) { place(to, len > 1e-6 ? d : null, pitchK, store); return true; }
        d.mul(1 / len);
        place(new Vector3d(pos).add(new Vector3d(d).mul(dist)), d, pitchK, store);
        return false;
    }

    boolean shown() { return ref != null && ref.isValid(); }

    void remove(CommandBuffer<EntityStore> cb) {
        SpellFx.remove(ref, cb);
        ref = null;
    }

    /** Deconnexion : retiree au prochain tick d'un joueur du meme monde. */
    void abort() {
        RuneSpellRuntime.removeLater(ref);
        ref = null;
    }

    static Rotation3f rotation(Vector3d dir, double pitchK) {
        Rotation3f rot = new Rotation3f();
        rot.setYaw(PhysicsMath.normalizeTurnAngle(PhysicsMath.headingFromDirection(dir.x, dir.z)));
        rot.setPitch(PhysicsMath.pitchFromDirection(dir.x, dir.y * pitchK, dir.z));
        return rot;
    }
}
