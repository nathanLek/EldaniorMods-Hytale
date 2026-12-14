package com.eldanior.system.skills.runes.spells;

import com.eldanior.system.config.EldaniorLogger;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Vector3d;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Trajectoire reelle de la lame dans les animations de l'Execution Celeste, image par image (60/s), et instants clefs
 * (coupes, claquement du rengainage). Genere par scripts/artefacts/execution_anims.py dans eldanior/execution_trajectoires.json.
 *
 * <p>Repere du modele : devant +Z, gauche +X, haut +Y, 64 unites par bloc, origine aux pieds. {@link #world} le place dans
 * le monde selon la position et le regard du joueur.
 */
public final class ExecTrajectoires {

    private ExecTrajectoires() {}

    /** Indices d'une image : poignee, milieu, pointe de la lame, main droite, main gauche (x, y, z chacun). */
    public static final int HANDLE = 1, MID = 4, TIP = 7, RIGHT_HAND = 10, LEFT_HAND = 13;
    public static final double UNITS = 64.0;

    private static Map<String, float[][]> anims;
    private static JsonObject events;

    private static synchronized void load() {
        if (anims != null) return;
        anims = new HashMap<>();
        events = new JsonObject();
        try (InputStream in = ExecTrajectoires.class.getResourceAsStream("/eldanior/execution_trajectoires.json")) {
            if (in == null) { EldaniorLogger.warn("[ExecutionCeleste] execution_trajectoires.json introuvable"); return; }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("events")) events = root.getAsJsonObject("events");
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("anims").entrySet()) {
                JsonArray frames = e.getValue().getAsJsonObject().getAsJsonArray("frames");
                float[][] out = new float[frames.size()][];
                for (int i = 0; i < frames.size(); i++) {
                    JsonArray f = frames.get(i).getAsJsonArray();
                    out[i] = new float[f.size()];
                    for (int j = 0; j < f.size(); j++) out[i][j] = f.get(j).getAsFloat();
                }
                anims.put(e.getKey(), out);
            }
        } catch (Exception ex) {
            EldaniorLogger.error("[ExecutionCeleste] lecture des trajectoires", ex);
        }
    }

    /** Image d'une animation la plus proche de frame (null si l'animation est inconnue). */
    public static float[] frame(String anim, double frame) {
        load();
        float[][] f = anims.get(anim);
        if (f == null || f.length == 0) return null;
        float[] best = f[0];
        for (float[] x : f) if (Math.abs(x[0] - frame) < Math.abs(best[0] - frame)) best = x;
        return best;
    }

    /** Images de l'animation entre deux instants (inclus). */
    public static java.util.List<float[]> range(String anim, double from, double to) {
        load();
        java.util.List<float[]> out = new java.util.ArrayList<>();
        float[][] f = anims.get(anim);
        if (f == null) return out;
        for (float[] x : f) if (x[0] > from && x[0] <= to) out.add(x);
        return out;
    }

    /** Image (60/s) d'un evenement du fichier (ex. "ApprentiClick"), sinon def. */
    public static int event(String name, int def) {
        load();
        JsonElement e = events.get(name);
        return e != null && e.isJsonPrimitive() ? e.getAsInt() : def;
    }

    public static int event(String name, int index, int def) {
        load();
        JsonElement e = events.get(name);
        return e != null && e.isJsonArray() && e.getAsJsonArray().size() > index ? e.getAsJsonArray().get(index).getAsInt() : def;
    }

    /** Point du repere du modele (x, y, z en unites) place dans le monde : pieds feet, regard horizontal fwd (normalise). */
    public static Vector3d world(Vector3d feet, Vector3d fwd, double x, double y, double z) {
        double lx = fwd.z, lz = -fwd.x;                                    // gauche = haut x devant (repere droit)
        return new Vector3d(feet.x + (lx * x + fwd.x * z) / UNITS, feet.y + y / UNITS, feet.z + (lz * x + fwd.z * z) / UNITS);
    }

    public static Vector3d world(Vector3d feet, Vector3d fwd, float[] f, int index) {
        return world(feet, fwd, f[index], f[index + 1], f[index + 2]);
    }

    /** Millisecondes d'une image a 60 images par seconde. */
    public static long ms(double frames) { return Math.round(frames * 1000.0 / 60.0); }
}
