import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Recompression SANS PERTE des PNG du mod (2026-12-23).
 *
 * Les generateurs Python ecrivent leurs PNG sans filtre de ligne (filtre 0). Cet outil decode chaque PNG 8 bits non
 * entrelace, essaie plusieurs strategies de filtrage (meilleur filtre par ligne, ou un filtre unique pour toute
 * l'image) avec la compression maximale, garde la plus petite, VERIFIE que les pixels redecodes sont identiques octet
 * pour octet, et ne reecrit le fichier que s'il retrecit. Le format (type de couleur, palette, transparence) ne change
 * jamais ; seuls les morceaux de texte et de date (tEXt, zTXt, iTXt, tIME) sont retires.
 *
 * Usage : java scripts/outils/OptimPng.java [dossier ...]   (defaut : src/main/resources)
 * A relancer apres un generateur qui ecrit des PNG : un fichier deja optimal n'est pas touche.
 */
public class OptimPng {

    private static final byte[] SIG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'};

    public static void main(String[] args) throws IOException {
        List<Path> roots = new ArrayList<>();
        for (String a : args) roots.add(Path.of(a));
        if (roots.isEmpty()) roots.add(Path.of("src/main/resources"));
        List<Path> files = new ArrayList<>();
        for (Path root : roots) {
            try (Stream<Path> s = Files.walk(root)) {
                s.filter(p -> p.toString().endsWith(".png") && Files.isRegularFile(p)).forEach(files::add);
            }
        }
        AtomicLong before = new AtomicLong(), after = new AtomicLong(), changed = new AtomicLong(), skipped = new AtomicLong();
        files.parallelStream().forEach(p -> {
            try {
                byte[] in = Files.readAllBytes(p);
                byte[] out = optimize(in);
                before.addAndGet(in.length);
                if (out != null && out.length < in.length) {
                    Files.write(p, out);
                    after.addAndGet(out.length);
                    changed.incrementAndGet();
                } else {
                    after.addAndGet(in.length);
                    if (out == null) skipped.incrementAndGet();
                }
            } catch (Exception e) {
                System.err.println("ERREUR " + p + " : " + e);
            }
        });
        System.out.printf("%d PNG, %d reecrits, %d ignores (format non gere) : %.1f Mo -> %.1f Mo (-%.1f %%)%n",
                files.size(), changed.get(), skipped.get(), before.get() / 1048576.0, after.get() / 1048576.0,
                100.0 * (before.get() - after.get()) / Math.max(1, before.get()));
    }

    /** PNG optimise, ou null si le format n'est pas gere (le fichier reste tel quel). */
    static byte[] optimize(byte[] png) throws Exception {
        if (png.length < 33 || !Arrays.equals(Arrays.copyOf(png, 8), SIG)) return null;
        ByteBuffer bb = ByteBuffer.wrap(png);
        bb.position(8);
        List<String> types = new ArrayList<>();
        List<byte[]> datas = new ArrayList<>();
        ByteArrayOutputStream idat = new ByteArrayOutputStream();
        byte[] ihdr = null;
        while (bb.remaining() >= 12) {
            int len = bb.getInt();
            byte[] t = new byte[4];
            bb.get(t);
            String type = new String(t, "ISO-8859-1");
            if (len < 0 || len > bb.remaining() - 4) return null;
            byte[] d = new byte[len];
            bb.get(d);
            bb.getInt();   // CRC
            if (type.equals("IHDR")) ihdr = d;
            if (type.equals("IDAT")) idat.write(d);
            types.add(type);
            datas.add(d);
            if (type.equals("IEND")) break;
        }
        if (ihdr == null || ihdr.length != 13) return null;
        ByteBuffer h = ByteBuffer.wrap(ihdr);
        int w = h.getInt(), hgt = h.getInt();
        int depth = ihdr[8] & 0xff, color = ihdr[9] & 0xff, inter = ihdr[12] & 0xff;
        if (depth != 8 || inter != 0) return null;
        int channels = switch (color) { case 0 -> 1; case 2 -> 3; case 3 -> 1; case 4 -> 2; case 6 -> 4; default -> -1; };
        if (channels < 0 || w <= 0 || hgt <= 0) return null;
        int bpp = channels, stride = w * bpp;

        byte[] raw = unfilter(inflate(idat.toByteArray(), (long) (stride + 1) * hgt), w, hgt, bpp);
        if (raw == null) return null;

        byte[] best = null;
        for (int strategy = -1; strategy <= 4; strategy++) {   // -1 = meilleur filtre par ligne ; 0..4 = filtre unique
            byte[] z = deflate(filter(raw, hgt, stride, bpp, strategy));
            if (best == null || z.length < best.length) best = z;
        }
        // verification : les pixels redecodes doivent etre identiques
        byte[] check = unfilter(inflate(best, (long) (stride + 1) * hgt), w, hgt, bpp);
        if (check == null || !Arrays.equals(check, raw)) return null;

        ByteArrayOutputStream out = new ByteArrayOutputStream(best.length + 256);
        out.write(SIG);
        boolean idatWritten = false;
        for (int i = 0; i < types.size(); i++) {
            String type = types.get(i);
            if (type.equals("tEXt") || type.equals("zTXt") || type.equals("iTXt") || type.equals("tIME")) continue;
            if (type.equals("IDAT")) {
                if (!idatWritten) { chunk(out, "IDAT", best); idatWritten = true; }
                continue;
            }
            chunk(out, type, datas.get(i));
        }
        return out.toByteArray();
    }

    static byte[] inflate(byte[] z, long expected) throws Exception {
        if (expected > Integer.MAX_VALUE) return null;
        Inflater inf = new Inflater();
        inf.setInput(z);
        byte[] out = new byte[(int) expected];
        int n = 0;
        while (n < out.length && !inf.finished()) {
            int r = inf.inflate(out, n, out.length - n);
            if (r == 0 && (inf.needsInput() || inf.needsDictionary())) break;
            n += r;
        }
        inf.end();
        return n == out.length ? out : null;
    }

    static byte[] deflate(byte[] data) {
        Deflater d = new Deflater(Deflater.BEST_COMPRESSION);
        d.setInput(data);
        d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(data.length / 4 + 64);
        byte[] buf = new byte[65536];
        while (!d.finished()) out.write(buf, 0, d.deflate(buf));
        d.end();
        return out.toByteArray();
    }

    /** Lignes filtrees (octet de filtre en tete) -> pixels bruts ; null si un filtre est invalide. */
    static byte[] unfilter(byte[] f, int w, int hgt, int bpp) {
        if (f == null) return null;
        int stride = w * bpp;
        byte[] raw = new byte[stride * hgt];
        for (int y = 0; y < hgt; y++) {
            int ft = f[y * (stride + 1)] & 0xff, src = y * (stride + 1) + 1, dst = y * stride, prev = dst - stride;
            for (int x = 0; x < stride; x++) {
                int a = x >= bpp ? raw[dst + x - bpp] & 0xff : 0;
                int b = y > 0 ? raw[prev + x] & 0xff : 0;
                int c = x >= bpp && y > 0 ? raw[prev + x - bpp] & 0xff : 0;
                int v = f[src + x] & 0xff;
                raw[dst + x] = (byte) switch (ft) {
                    case 0 -> v;
                    case 1 -> v + a;
                    case 2 -> v + b;
                    case 3 -> v + ((a + b) >> 1);
                    case 4 -> v + paeth(a, b, c);
                    default -> -1;
                };
                if (ft > 4) return null;
            }
        }
        return raw;
    }

    static byte[] filter(byte[] raw, int hgt, int stride, int bpp, int strategy) {
        byte[] out = new byte[(stride + 1) * hgt];
        byte[] row = new byte[stride];
        for (int y = 0; y < hgt; y++) {
            int bestType = strategy;
            if (strategy < 0) {
                long bestSum = Long.MAX_VALUE;
                for (int t = 0; t <= 4; t++) {
                    long sum = 0;
                    for (int x = 0; x < stride; x++) {
                        int v = filtered(raw, y, x, stride, bpp, t);
                        sum += v < 128 ? v : 256 - v;
                    }
                    if (sum < bestSum) { bestSum = sum; bestType = t; }
                }
            }
            for (int x = 0; x < stride; x++) row[x] = (byte) filtered(raw, y, x, stride, bpp, bestType);
            out[y * (stride + 1)] = (byte) bestType;
            System.arraycopy(row, 0, out, y * (stride + 1) + 1, stride);
        }
        return out;
    }

    static int filtered(byte[] raw, int y, int x, int stride, int bpp, int t) {
        int i = y * stride + x;
        int v = raw[i] & 0xff;
        int a = x >= bpp ? raw[i - bpp] & 0xff : 0;
        int b = y > 0 ? raw[i - stride] & 0xff : 0;
        int c = x >= bpp && y > 0 ? raw[i - stride - bpp] & 0xff : 0;
        return switch (t) {
            case 1 -> v - a;
            case 2 -> v - b;
            case 3 -> v - ((a + b) >> 1);
            case 4 -> v - paeth(a, b, c);
            default -> v;
        } & 0xff;
    }

    static int paeth(int a, int b, int c) {
        int p = a + b - c, pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
        return pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
    }

    static void chunk(ByteArrayOutputStream out, String type, byte[] data) throws IOException {
        byte[] t = type.getBytes("ISO-8859-1");
        out.write(ByteBuffer.allocate(4).putInt(data.length).array());
        out.write(t);
        out.write(data);
        CRC32 crc = new CRC32();
        crc.update(t);
        crc.update(data);
        out.write(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
    }
}
