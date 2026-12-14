package com.eldanior.system.territory.systems;

import com.eldanior.system.config.EldaniorLogger;
import com.eldanior.system.territory.ParcelData;
import com.eldanior.system.territory.ParcelManager;
import com.eldanior.system.territory.ParcelType;
import com.hypixel.hytale.builtin.worldgen.biome.Biome;
import com.hypixel.hytale.builtin.worldgen.chunk.ChunkGenerator;
import com.hypixel.hytale.builtin.worldgen.chunk.ZoneBiomeResult;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.worldmap.IWorldMap;
import com.hypixel.hytale.server.core.universe.world.worldmap.WorldMapManager;
import com.hypixel.hytale.server.core.work.WorkBand;
import com.hypixel.hytale.server.core.work.WorkItem;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.GZIPOutputStream;

/**
 * Export du terrain pour la carte du monde peinte (2026-12-13). Demande de l'utilisateur, d'apres la « World Map » d'un autre
 * serveur : une carte peinte, mais calculee depuis NOTRE monde, ou chaque region est un Marquisat.
 *
 * Le serveur lit le generateur de monde (comme l'esquisse MapSketch : aucun chunk cree) sur le rectangle des Marquisats, avec
 * une marge, un echantillon tous les {@link #STEP} blocs : hauteur du terrain, niveau de l'eau, biome. Il ecrit deux fichiers
 * dans le dossier du mod (eldanior_data/carte_monde) :
 *  - terrain.bin.gz : en-tete « ELDMAP1 », puis largeur, hauteur, pas, x0, z0 (int), puis pour chaque echantillon (ligne par
 *    ligne, du nord au sud) : hauteur (short), eau (short, -32768 sans eau), biome (short, id du jeu) ;
 *  - terrain.json : rectangle, graine, biomes (id, nom, zone, couleur de carte) et domaines (Marquisats, Hub, villes, royaume).
 * Le script scripts/carte_monde/gen_carte_monde.py les peint ensuite en image d'interface.
 *
 * Lance depuis le panneau d'administration (Tableau › Carte du royaume › Exporter le terrain). Pour un serveur isole sans joueur :
 * propriete Java -Deldanior.carteExport=1 (export du monde « default » des que le monde est pret).
 */
public final class WorldMapExport {

    private WorldMapExport() {}

    /** Un echantillon tous les STEP blocs. */
    public static final int STEP = 8;
    /** Marge autour des Marquisats, en part de la plus grande dimension. */
    private static final double MARGIN = 0.08;
    /** Lignes par tache (plusieurs taches en parallele sur la file de travail du plugin). */
    private static final int BAND = 24;
    private static final short NO_WATER = Short.MIN_VALUE;

    private static Path outDir;
    private static volatile boolean running;
    private static final AtomicLong DONE = new AtomicLong(), TOTAL = new AtomicLong();
    private static volatile String last = "";
    private static ScheduledFuture<?> autoTask;

    public static void init(Path pluginDataDir) {
        outDir = pluginDataDir.resolve("eldanior_data").resolve("carte_monde");
        if (System.getProperty("eldanior.carteExport") == null) return;
        autoTask = EldaniorLogger.SCHEDULER.scheduleAtFixedRate(() -> {
            try {
                World w = Universe.get().getWorld("default");
                if (w == null || running || !last.isEmpty()) return;
                EldaniorLogger.info("[CarteMonde] export automatique (-Deldanior.carteExport) : " + start(w));
                if (autoTask != null) autoTask.cancel(false);
            } catch (Exception e) { EldaniorLogger.error("[CarteMonde] export automatique", e); }
        }, 15, 5, TimeUnit.SECONDS);
    }

    public static boolean running() { return running; }

    /** {fait, total} en echantillons. */
    public static long[] progress() { return new long[]{DONE.get(), TOTAL.get()}; }

    /** Dernier resultat (chemin ecrit ou erreur), vide si aucun export depuis le demarrage. */
    public static String last() { return last; }

    /** Lance l'export du monde ; rend le message a afficher a l'admin. */
    public static String start(World world) {
        if (running) return "Un export est déjà en cours.";
        int[] box = bounds(world.getName());
        if (box == null) return "Aucun Marquisat dans ce monde : rien à exporter.";
        running = true;
        world.execute(() -> {
            try {
                WorldMapManager m = world.getWorldMapManager();
                IWorldMap map = m != null ? m.getGenerator() : null;
                if (map instanceof KingdomMap.Realm r) map = r.delegate;
                ChunkGenerator gen = MapSketch.generator(map);
                if (gen == null) { fail("générateur de monde introuvable"); return; }
                run(world, gen, box);
            } catch (Exception e) { fail(e.toString()); EldaniorLogger.error("[CarteMonde]", e); }
        });
        int w = (box[2] - box[0]) / STEP, h = (box[3] - box[1]) / STEP;
        return "Export du terrain lancé : " + w + " × " + h + " échantillons (" + (box[2] - box[0]) + " × " + (box[3] - box[1]) + " blocs).";
    }

    /** Rectangle {x0, z0, x1, z1} (blocs, multiples de STEP) des Marquisats du monde avec une marge ; null sans Marquisat. */
    static int[] bounds(String world) {
        int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (ParcelData p : ParcelManager.getByType(ParcelType.GRAND_TERRITORY)) {
            if (!world.equals(p.getWorld())) continue;
            x0 = Math.min(x0, p.getMinX()); z0 = Math.min(z0, p.getMinZ());
            x1 = Math.max(x1, p.getMaxX() + 1); z1 = Math.max(z1, p.getMaxZ() + 1);
        }
        if (x0 == Integer.MAX_VALUE) return null;
        int margin = (int) Math.round(Math.max(x1 - x0, z1 - z0) * MARGIN);
        x0 = Math.floorDiv(x0 - margin, STEP) * STEP; z0 = Math.floorDiv(z0 - margin, STEP) * STEP;
        x1 = Math.floorDiv(x1 + margin + STEP - 1, STEP) * STEP; z1 = Math.floorDiv(z1 + margin + STEP - 1, STEP) * STEP;
        return new int[]{x0, z0, x1, z1};
    }

    private static void run(World world, ChunkGenerator gen, int[] box) {
        int seed = (int) world.getWorldConfig().getSeed();
        int w = (box[2] - box[0]) / STEP, h = (box[3] - box[1]) / STEP;
        short[] height = new short[w * h], water = new short[w * h], biome = new short[w * h];
        Map<Integer, String[]> biomes = new ConcurrentHashMap<>();     // id -> {nom, zone, couleur}
        DONE.set(0); TOTAL.set((long) w * h);
        long t0 = System.currentTimeMillis();
        List<CompletableFuture<Void>> jobs = new ArrayList<>();
        for (int r0 = 0; r0 < h; r0 += BAND) {
            int from = r0, to = Math.min(h, r0 + BAND);
            WorkItem<Void> job = new WorkItem<>() {
                @Override
                protected Void run() {
                    return gen.callBound(() -> {
                        for (int j = from; j < to; j++) {
                            int z = box[1] + j * STEP + STEP / 2;
                            for (int i = 0; i < w; i++) {
                                int x = box[0] + i * STEP + STEP / 2, k = j * w + i;
                                try {
                                    int y = gen.getHeight(seed, x, z);
                                    height[k] = (short) y;
                                    ZoneBiomeResult res = gen.getZoneBiomeResultAt(seed, x, z);
                                    Biome b = res != null ? res.getBiome() : null;
                                    water[k] = NO_WATER;
                                    if (b != null) {
                                        biome[k] = (short) b.getId();
                                        biomes.computeIfAbsent(b.getId(), id -> new String[]{b.getName(),
                                                res.getZoneResult() != null && res.getZoneResult().getZone() != null
                                                        ? res.getZoneResult().getZone().name() : "",
                                                String.format("#%06x", b.getMapColor() & 0xffffff)});
                                        if (b.getWaterContainer() != null && b.getWaterContainer().hasEntries()) {
                                            int top = b.getWaterContainer().getMaxHeight(seed, x, z);
                                            if (top > y) water[k] = (short) top;
                                        }
                                    } else biome[k] = -1;
                                } catch (Exception e) { height[k] = 0; water[k] = NO_WATER; biome[k] = -1; }
                            }
                            DONE.addAndGet(w);
                        }
                        return null;
                    });
                }
            };
            job.setPriority(WorkBand.LOW, WorkItem.LOWEST_PRIORITY_COST);
            jobs.add(com.eldanior.system.EldaniorSystem.get().getWorkScope().submit(job));
        }
        CompletableFuture.allOf(jobs.toArray(CompletableFuture[]::new)).whenComplete((v, err) -> {
            try {
                if (err != null) { fail(err.toString()); return; }
                write(world, seed, box, w, h, height, water, biome, biomes);
                last = outDir.toString();
                EldaniorLogger.info("[CarteMonde] terrain " + w + "x" + h + " ecrit dans " + outDir + " en "
                        + (System.currentTimeMillis() - t0) / 1000 + " s (" + biomes.size() + " biomes)");
            } catch (Exception e) { fail(e.toString()); EldaniorLogger.error("[CarteMonde] ecriture", e); }
            finally { running = false; }
        });
    }

    private static void fail(String why) {
        running = false;
        last = "Échec : " + why;
        EldaniorLogger.warn("[CarteMonde] export impossible : " + why);
    }

    private static void write(World world, int seed, int[] box, int w, int h, short[] height, short[] water, short[] biome,
                              Map<Integer, String[]> biomes) throws IOException {
        Files.createDirectories(outDir);
        Path bin = outDir.resolve("terrain.bin.gz"), tmp = outDir.resolve("terrain.bin.gz.tmp");
        try (OutputStream fo = Files.newOutputStream(tmp); DataOutputStream out = new DataOutputStream(new GZIPOutputStream(fo, 1 << 16))) {
            out.write("ELDMAP1".getBytes(StandardCharsets.US_ASCII));
            out.writeInt(w); out.writeInt(h); out.writeInt(STEP); out.writeInt(box[0]); out.writeInt(box[1]);
            for (int k = 0; k < w * h; k++) { out.writeShort(height[k]); out.writeShort(water[k]); out.writeShort(biome[k]); }
        }
        Files.move(tmp, bin, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        StringBuilder js = new StringBuilder(4096);
        js.append("{\n  \"world\": ").append(q(world.getName())).append(",\n  \"seed\": ").append(seed)
                .append(",\n  \"step\": ").append(STEP).append(",\n  \"width\": ").append(w).append(",\n  \"height\": ").append(h)
                .append(",\n  \"x0\": ").append(box[0]).append(",\n  \"z0\": ").append(box[1])
                .append(",\n  \"x1\": ").append(box[2]).append(",\n  \"z1\": ").append(box[3]).append(",\n  \"biomes\": [");
        boolean first = true;
        for (var e : new TreeMap<>(biomes).entrySet()) {
            js.append(first ? "\n" : ",\n").append("    {\"id\": ").append(e.getKey()).append(", \"name\": ").append(q(e.getValue()[0]))
                    .append(", \"zone\": ").append(q(e.getValue()[1])).append(", \"color\": ").append(q(e.getValue()[2])).append('}');
            first = false;
        }
        js.append("\n  ],\n  \"domains\": [");
        first = true;
        for (ParcelData p : ParcelManager.getAll()) {
            ParcelType t = p.getType();
            if (!world.getName().equals(p.getWorld())) continue;
            if (t != ParcelType.KINGDOM && t != ParcelType.GRAND_TERRITORY && t != ParcelType.HUB && t != ParcelType.CITY
                    && t != ParcelType.TERRITORY) continue;
            js.append(first ? "\n" : ",\n").append("    {\"id\": ").append(q(p.getId())).append(", \"type\": ").append(q(t.name()))
                    .append(", \"name\": ").append(q(p.getName())).append(", \"parent\": ").append(q(p.getParentId()))
                    .append(", \"cylinder\": ").append(p.isCylinder())
                    .append(", \"minX\": ").append(p.getMinX()).append(", \"minZ\": ").append(p.getMinZ())
                    .append(", \"maxX\": ").append(p.getMaxX()).append(", \"maxZ\": ").append(p.getMaxZ()).append('}');
            first = false;
        }
        js.append("\n  ]\n}\n");
        Files.writeString(outDir.resolve("terrain.json"), js.toString(), StandardCharsets.UTF_8);
    }

    private static String q(String s) {
        if (s == null) return "\"\"";
        StringBuilder b = new StringBuilder(s.length() + 2).append('"');
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
        }
        return b.append('"').toString();
    }
}
