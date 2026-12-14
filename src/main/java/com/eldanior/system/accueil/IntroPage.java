package com.eldanior.system.accueil;

import com.eldanior.system.config.EldaniorLogger;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.Anchor;
import com.hypixel.hytale.server.core.ui.Value;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Ecran d'intro de la premiere connexion (2026-12-03), sur Accueil/Intro.ui (scripts/accueil/gen_intro_ui.py) :
 * fond noir et un seul bouton texte « Rejoindre le Serveur ». Au clic, le mini-film (~12 s) :
 *
 *   0 s      le bouton s'efface, les runes jaillissent du centre ou s'allument un peu partout ;
 *   ~1-6 s   tempete : 200 runes de 12 couleurs volent en tous sens (trajectoires courbes, ondulation, bords qui bouclent),
 *            un tourbillon autour du centre de l'ecran grandit peu a peu ;
 *   6-8,6 s  convergence : chaque rune spirale vers un halo autour du centre (la statue, que le joueur regarde) et ralentit
 *            jusqu'a s'arreter ;
 *   8,2 s    le noir s'eclaircit en 8 calques : la statue des classes apparait au milieu du halo, etincelles et son ;
 *   9,8 s    les runes s'eteignent une a une ;
 *   12 s     la fenetre de classe s'ouvre (Intro.afterFilm).
 *
 * Les runes sont deplacees par le serveur (#IR<i>.Anchor) 20 fois par seconde au plus : les proches a chaque image, les
 * moyennes une image sur deux, les lointaines (petites et lentes) une sur trois, et seulement si elles ont bouge.
 * Fenetre CantClose (sauf apercu admin) : on n'en sort que par la fin du film.
 */
public class IntroPage extends InteractiveCustomUIPage<IntroPage.Data> {

    // Doit correspondre a scripts/accueil/gen_intro_ui.py
    static final int FAR = 120, MID = 60, NEAR = 20, N = FAR + MID + NEAR, FADES = 8;
    private static final double CX = 960, CY = 540, W = 1920, H = 1080, MARGIN = 90;

    private static final long FRAME_MS = 50;
    private static final double T_CONV = 6.0, T_STOP = 8.6, T_REVEAL = 8.2, FADE_STEP = 0.16,
            T_DISSOLVE = 9.8, DISSOLVE_LEN = 1.3, T_END = 12.0;
    /** Halo final : ellipse plus large que haute autour de la statue. */
    private static final double HALO_FLAT = 0.72, OMEGA0 = 1.4;

    private static final String SFX_START = "SFX_Portal_Neutral_Open", SFX_CONV = "SFX_Avatar_Powers_Enable_Local",
            SFX_REVEAL = "SFX_MemoryRestored";
    private static final String[] REVEAL_PARTICLES = {"MemoryUnlock", "Magic_Sparks_Heavy_GS"};

    private final boolean preview;
    private final Random rng = new Random();

    // ---- etat des runes ----
    private final double[] x = new double[N], y = new double[N], heading = new double[N], speed = new double[N],
            curve = new double[N], wobW = new double[N], wobP = new double[N], birth = new double[N], hideAt = new double[N],
            haloR = new double[N], halo0 = new double[N], sx = new double[N], sy = new double[N], vx = new double[N], vy = new double[N];
    private final int[] size = new int[N], sentX = new int[N], sentY = new int[N];
    private final boolean[] burst = new boolean[N], shown = new boolean[N];
    private double spin = 1;                                   // sens du tourbillon (+1 ou -1)

    private volatile boolean started, finished;
    private long startNanos;
    private int frame, lastFade = -1;
    private boolean convSnap, convSound, revealDone, finalSent;
    private ScheduledFuture<?> task;
    private Ref<EntityStore> ref;

    public IntroPage(@Nonnull PlayerRef playerRef, boolean preview) {
        super(playerRef, preview ? CustomPageLifetime.CanDismiss : CustomPageLifetime.CantClose, Data.CODEC);
        this.preview = preview;
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events, @Nonnull Store<EntityStore> store) {
        this.ref = ref;
        ui.append("Accueil/Intro.ui");
        events.addEventBinding(CustomUIEventBindingType.Activating, "#IJoin", EventData.of("Action", "join"), false);
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull Data data) {
        try {
            if (!"join".equals(data.action) || started) return;
            started = true;
            this.ref = ref;
            setup();
            UICommandBuilder ui = new UICommandBuilder();
            ui.set("#IJoin.Visible", false);
            sendUpdate(ui);
            sound(SFX_START);
            World world = store.getExternalData().getWorld();
            startNanos = System.nanoTime();
            task = EldaniorLogger.SCHEDULER.scheduleAtFixedRate(() -> {
                if (finished) return;
                try { world.execute(this::frame); } catch (Exception e) { stop(); }
            }, FRAME_MS, FRAME_MS, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            EldaniorLogger.error("[Intro] lancement du film", e);
            end();
        }
    }

    @Override
    public void onDismiss(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        stop();
        if (preview) {                                                            // apercu ferme par Echap : HUD rendu
            try { Intro.restoreHud(store.getComponent(ref, Player.getComponentType()), playerRef); }
            catch (Exception e) { EldaniorLogger.error("[Intro] HUD apres apercu", e); }
        }
        super.onDismiss(ref, store);
    }

    // ==================== FILM ====================

    private void setup() {
        spin = rng.nextBoolean() ? 1 : -1;
        for (int i = 0; i < N; i++) {
            int tier = i < FAR ? 0 : i < FAR + MID ? 1 : 2;
            size[i] = switch (tier) { case 0 -> 14 + rng.nextInt(11); case 1 -> 26 + rng.nextInt(13); default -> 44 + rng.nextInt(19); };
            speed[i] = switch (tier) { case 0 -> 50 + rng.nextDouble() * 70; case 1 -> 120 + rng.nextDouble() * 120; default -> 240 + rng.nextDouble() * 180; };
            birth[i] = Math.pow(rng.nextDouble(), 1.6) * 1.5;                    // la plupart tot, quelques retardataires
            burst[i] = rng.nextDouble() < 0.45;                                   // jaillit du centre (la ou etait le bouton)
            heading[i] = rng.nextDouble() * Math.PI * 2;
            if (burst[i]) {
                x[i] = CX + rng.nextGaussian() * 30;
                y[i] = CY + rng.nextGaussian() * 18;
            } else {
                x[i] = rng.nextDouble() * W;
                y[i] = rng.nextDouble() * H;
            }
            curve[i] = (0.2 + rng.nextDouble() * 0.8) * (rng.nextBoolean() ? 1 : -1);
            wobW[i] = 1 + rng.nextDouble() * 2;
            wobP[i] = rng.nextDouble() * Math.PI * 2;
            haloR[i] = switch (tier) { case 0 -> 230 + rng.nextDouble() * 300; case 1 -> 250 + rng.nextDouble() * 260; default -> 300 + rng.nextDouble() * 240; };
            hideAt[i] = T_DISSOLVE + rng.nextDouble() * DISSOLVE_LEN;
            sentX[i] = sentY[i] = Integer.MIN_VALUE;
        }
    }

    private void frame() {
        if (finished) return;
        try {
            if (ref == null || !ref.isValid()) { stop(); return; }
            Store<EntityStore> store = ref.getStore();
            Player player = store.getComponent(ref, Player.getComponentType());
            if (player == null || player.getPageManager().getCustomPage() != this) { stop(); return; }

            double t = (System.nanoTime() - startNanos) / 1e9;
            if (t >= T_END) {
                stop();
                Intro.afterFilm(ref, store, preview);
                return;
            }
            double dt = FRAME_MS / 1000.0;
            frame++;
            UICommandBuilder ui = new UICommandBuilder();
            boolean any = false;

            if (t >= T_CONV && !convSnap) {                                       // debut de la convergence : photo des positions
                convSnap = true;
                for (int i = 0; i < N; i++) {
                    sx[i] = x[i];
                    sy[i] = y[i];
                    halo0[i] = Math.atan2((y[i] - CY) / HALO_FLAT, x[i] - CX);    // part de son angle actuel : spirale
                }
            }
            if (t >= T_CONV && !convSound) { convSound = true; sound(SFX_CONV); }

            boolean moving = t < T_STOP + 0.1;
            for (int i = 0; i < N; i++) {
                if (t < birth[i]) continue;
                if (t < T_CONV) fly(i, t, dt);
                else converge(i, t);
                boolean visible = t < hideAt[i];
                if (visible != shown[i]) {
                    shown[i] = visible;
                    ui.set("#IR" + i + ".Visible", visible);
                    any = true;
                }
                if (!visible) continue;
                int tier = i < FAR ? 0 : i < FAR + MID ? 1 : 2;
                boolean due = !moving ? !finalSent
                        : t >= T_CONV ? tier == 2 || (frame + i) % 2 == 0
                        : tier == 2 || (tier == 1 ? (frame + i) % 2 == 0 : (frame + i) % 3 == 0);
                if (due || sentX[i] == Integer.MIN_VALUE) any |= place(ui, i);
            }
            if (!moving) finalSent = true;

            // ---- fondu : noir plein, puis 8 calques de plus en plus clairs ----
            if (t >= T_REVEAL) {
                int f = (int) ((t - T_REVEAL) / FADE_STEP);                       // 0..FADES-1, puis plus rien
                if (f != lastFade && lastFade < FADES) {
                    if (lastFade < 0) ui.set("#IBlack.Visible", false);
                    else ui.set("#IFade" + lastFade + ".Visible", false);
                    if (f < FADES) ui.set("#IFade" + f + ".Visible", true);
                    lastFade = Math.min(f, FADES);
                    any = true;
                }
                if (!revealDone) {
                    revealDone = true;
                    sound(SFX_REVEAL);
                    sparks(store);
                }
            }
            if (any) sendUpdate(ui);
        } catch (Exception e) {
            EldaniorLogger.error("[Intro] image du film", e);
            end();
        }
    }

    /** Vol libre : cap courbe et ondulant, elan du jaillissement, tourbillon croissant autour du centre, bords qui bouclent. */
    private void fly(int i, double t, double dt) {
        double age = t - birth[i];
        heading[i] += (curve[i] + 0.6 * wobW[i] * Math.cos(wobW[i] * t + wobP[i])) * dt;
        double boost = burst[i] ? 1 + 2.2 * Math.exp(-age * 2.4) : 1;
        double v = speed[i] * boost;
        double dx = x[i] - CX, dy = y[i] - CY, r = Math.max(40, Math.hypot(dx, dy));
        double vort = Math.max(0, Math.min(1, (t - 2.5) / (T_CONV - 2.5))) * (90 + speed[i] * 0.6);
        vx[i] = Math.cos(heading[i]) * v + (-dy / r) * vort * spin;
        vy[i] = Math.sin(heading[i]) * v + (dx / r) * vort * spin;
        x[i] += vx[i] * dt;
        y[i] += vy[i] * dt;
        if (x[i] < -MARGIN) x[i] += W + 2 * MARGIN;
        else if (x[i] > W + MARGIN) x[i] -= W + 2 * MARGIN;
        if (y[i] < -MARGIN) y[i] += H + 2 * MARGIN;
        else if (y[i] > H + MARGIN) y[i] -= H + 2 * MARGIN;
    }

    /** Convergence : de sa position (avec un reste d'elan) vers sa place sur le halo, qui tourne de moins en moins vite. */
    private void converge(int i, double t) {
        double d = T_STOP - T_CONV, tau = t - T_CONV;
        double u = Math.min(1, tau / d);
        double angle = halo0[i] + spin * OMEGA0 * d * (u - u * u / 2);            // vitesse angulaire OMEGA0 -> 0 a l'arret
        double hx = CX + Math.cos(angle) * haloR[i], hy = CY + Math.sin(angle) * haloR[i] * HALO_FLAT;
        double drift = Math.min(tau, 0.7) * (1 - Math.min(tau, 0.7) / 1.4);       // l'elan s'eteint en 0,7 s
        double fx = sx[i] + vx[i] * drift, fy = sy[i] + vy[i] * drift;
        double k = Math.min(1, tau / (d - 0.3));
        k = k * k * (3 - 2 * k);
        x[i] = fx + (hx - fx) * k;
        y[i] = fy + (hy - fy) * k;
    }

    private boolean place(UICommandBuilder ui, int i) {
        int s = size[i];
        int left = (int) Math.round(x[i] - s / 2.0), top = (int) Math.round(y[i] - s / 2.0);
        if (left == sentX[i] && top == sentY[i]) return false;
        sentX[i] = left;
        sentY[i] = top;
        Anchor a = new Anchor();
        a.setLeft(Value.of(left));
        a.setTop(Value.of(top));
        a.setWidth(Value.of(s));
        a.setHeight(Value.of(s));
        ui.setObject("#IR" + i + ".Anchor", a);
        return true;
    }

    // ==================== SONS, ETINCELLES, FIN ====================

    private void sound(String id) {
        try {
            int index = SoundEvent.getAssetMap().getIndex(id);
            if (index != 0) SoundUtil.playSoundEvent2dToPlayer(playerRef, index, SoundCategory.SFX);
        } catch (Exception e) {
            EldaniorLogger.error("[Intro] son " + id, e);
        }
    }

    /** Etincelles devant le joueur, la ou apparait la statue (lui seul les voit). */
    private void sparks(Store<EntityStore> store) {
        try {
            Vector3d at = Intro.inFront(ref, store, 3.5);
            if (at == null) return;
            for (String p : REVEAL_PARTICLES)
                ParticleUtil.spawnParticleEffect(p, at.x, at.y, at.z, 0f, 0f, 0f, 1f, null, null, List.of(ref), store, 1.6f);
        } catch (Exception e) {
            EldaniorLogger.error("[Intro] etincelles", e);
        }
    }

    private void stop() {
        finished = true;
        ScheduledFuture<?> f = task;
        if (f != null) f.cancel(false);
    }

    /** Erreur pendant le film : on passe directement a la fenetre de classe plutot que de laisser le joueur bloque. */
    private void end() {
        stop();
        try {
            if (ref != null && ref.isValid()) Intro.afterFilm(ref, ref.getStore(), preview);
        } catch (Exception e) {
            EldaniorLogger.error("[Intro] fenetre de classe apres erreur", e);
        }
    }

    public static class Data {
        public static final BuilderCodec<Data> CODEC = BuilderCodec.builder(Data.class, Data::new)
                .append(new KeyedCodec<>("Action", Codec.STRING), (d, v) -> d.action = v, d -> d.action).add()
                .build();
        public String action;
    }
}
