import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

/**
 * The excited narrator: takes a plain read (24 kHz wav) and gives it a livelier melody, the way Evan's videos do it:
 * a wider melody, a jump on the key words, a lift at the end of the line, key words a little louder.
 * Pitch-synchronous overlap-add, so the voice itself stays the same.
 * Hype in.wav out.wav "words with *key* words" [mid pitch, Hz]     also prints the time of every word
 * Hype measure in.wav [from to]                                    prints pitch figures
 */
public class Hype {
    static int sr;

    static double[] read(String f) throws IOException {
        ByteBuffer b = ByteBuffer.wrap(Files.readAllBytes(Path.of(f))).order(ByteOrder.LITTLE_ENDIAN);
        int at = 12; sr = b.getInt(24);
        while (b.getInt(at) != 0x61746164) at += 8 + b.getInt(at + 4);
        int n = Math.min(b.getInt(at + 4), b.capacity() - at - 8) / 2;
        double[] x = new double[n];
        for (int i = 0; i < n; i++) x[i] = b.getShort(at + 8 + 2 * i) / 32768.0;
        return x;
    }

    static void write(String f, double[] x) throws IOException {
        ByteBuffer b = ByteBuffer.allocate(44 + x.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + x.length * 2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
            .putInt(sr).putInt(sr * 2).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(x.length * 2);
        for (double v : x) b.putShort((short) Math.round(Math.max(-1, Math.min(1, v)) * 32767));
        Files.write(Path.of(f), b.array());
    }

    static final double HOP = 0.005;

    /** Pitch every 5 ms (0 = no voice): normalised autocorrelation, then the smoothest path through the best guesses. */
    static double[] pitch(double[] x, double lo, double hi) {
        int hop = (int) (HOP * sr), n = x.length / hop, win = (int) (0.030 * sr), a = (int) (sr / hi), z = (int) (sr / lo);
        int K = 6;
        double[][] f = new double[n][K + 1], c = new double[n][K + 1];
        double loud = 0;
        for (double v : x) loud = Math.max(loud, Math.abs(v));
        for (int t = 0; t < n; t++) {
            int s = t * hop - win / 2 - z / 2;
            double[] r = new double[z + 2];
            double e0 = 0;
            for (int i = 0; i < win; i++) e0 += g(x, s + i) * g(x, s + i);
            for (int l = a - 1; l <= z + 1; l++) {
                double d = 0, e = 0;
                for (int i = 0; i < win; i++) { double q = g(x, s + i + l); d += g(x, s + i) * q; e += q * q; }
                r[l] = d / Math.sqrt(e0 * e + 1e-6);
            }
            boolean quiet = Math.sqrt(e0 / win) < loud * 0.02;
            for (int k = 0; k < K; k++) {
                int best = -1;
                for (int l = a; l <= z; l++) if (r[l] > r[l - 1] && r[l] >= r[l + 1] && r[l] > 0.3 && (best < 0 || r[l] - 0.0004 * l > r[best] - 0.0004 * best)) best = l;
                if (best < 0 || quiet) { c[t][k] = 9; continue; }
                double p = r[best - 1], q = r[best + 1], off = (p - q) / (2 * (p - 2 * r[best] + q));
                f[t][k] = sr / (best + off); c[t][k] = 1 - r[best] + 0.0006 * best;
                for (int l = Math.max(a, best - 3); l <= Math.min(z, best + 3); l++) r[l] = 0;
            }
            c[t][K] = 0.50;
        }
        double[][] d = new double[n][K + 1]; int[][] from = new int[n][K + 1];
        d[0] = c[0].clone();
        for (int t = 1; t < n; t++) for (int k = 0; k <= K; k++) {
            double best = 1e9;
            for (int j = 0; j <= K; j++) {
                double jump = f[t][k] == 0 && f[t - 1][j] == 0 ? 0 : f[t][k] == 0 || f[t - 1][j] == 0 ? 0.12 : 1.2 * Math.abs(Math.log(f[t][k] / f[t - 1][j]) / Math.log(2)) ;
                double v = d[t - 1][j] + jump;
                if (v < best) { best = v; from[t][k] = j; }
            }
            d[t][k] = best + c[t][k];
        }
        int k = 0;
        for (int j = 1; j <= K; j++) if (d[n - 1][j] < d[n - 1][k]) k = j;
        double[] out = new double[n];
        for (int t = n - 1; t >= 0; t--) { out[t] = f[t][k]; k = from[t][k]; }
        return out;
    }

    static double g(double[] x, int i) { return i < 0 || i >= x.length ? 0 : x[i]; }

    static double median(double[] f) {
        double[] v = Arrays.stream(f).filter(q -> q > 0).sorted().toArray();
        return v.length == 0 ? 0 : v[v.length / 2];
    }

    static double[] smooth(double[] b, double s) {
        double[] o = new double[b.length];
        for (int i = 0; i < b.length; i++) {
            double w = 0;
            for (int j = (int) (-4 * s); j <= 4 * s; j++) if (i + j >= 0 && i + j < b.length) { double k = Math.exp(-.5 * j * j / s / s); o[i] += k * b[i + j]; w += k; }
            o[i] /= w;
        }
        return o;
    }

    /** How long a word takes to say, roughly: letters that sound, vowels count more. */
    static double weight(String w) {
        String s = w.toLowerCase().replaceAll("[^a-z0-9]", "").replaceAll("(.)\\1", "$1").replaceAll("e$", "").replaceAll("th|sh|ch|ck|ph|gh|wh|ng", "x");
        double n = 0.9;
        for (char c : s.toCharArray()) n += "aeiouy".indexOf(c) >= 0 ? 1.25 : 0.85;
        char e = w.charAt(w.length() - 1);
        return n + (e == '?' ? 1.0 : e == ',' || e == '.' || e == '!' ? 0.6 : 0);
    }

    public static void main(String[] a) throws Exception {
        if (a[0].equals("measure")) {
            double[] x = read(a[1]);
            if (a.length > 3) x = Arrays.copyOfRange(x, (int) (Double.parseDouble(a[2]) * sr), (int) (Double.parseDouble(a[3]) * sr));
            double[] f = Arrays.stream(pitch(x, 80, 420)).filter(q -> q > 0).sorted().toArray();
            System.out.printf("%s: length %.2f s, middle pitch %.0f Hz, low %.0f, high %.0f, melody range %.1f semitones%n", Path.of(a[1]).getFileName(), x.length / (double) sr,
                f[f.length / 2], f[f.length / 10], f[f.length * 9 / 10], 12 * Math.log(f[f.length * 9 / 10] / f[f.length / 10]) / Math.log(2));
            return;
        }
        double[] x = read(a[0]);
        double top = 0;
        for (double v : x) top = Math.max(top, Math.abs(v));
        // trim the quiet ends
        int s = 0, e = x.length - 1;
        while (s < e && Math.abs(x[s]) < top * .02) s++;
        while (e > s && Math.abs(x[e]) < top * .02) e--;
        x = Arrays.copyOfRange(x, Math.max(0, s - sr / 80), Math.min(x.length, e + sr / 25));
        double mid = a.length > 3 ? Double.parseDouble(a[3]) : 168;
        double[] f = pitch(x, 65, 420);
        int n = f.length;
        double med = median(f);
        String[] words = a[2].split("\\s+");
        double sum = 0; double[] at = new double[words.length + 1];
        for (int i = 0; i < words.length; i++) at[i + 1] = sum += weight(words[i]);
        double[] key = new double[n];
        for (int i = 0; i < words.length; i++) if (words[i].contains("*"))
            for (int t = (int) (at[i] / sum * n); t < (int) (at[i + 1] / sum * n); t++) key[t] = 1;
        key = smooth(key, 9);
        // the melody we want
        double[] want = new double[n];
        for (int t = 0; t < n; t++) if (f[t] > 0) {
            double st = 12 * Math.log(f[t] / med) / Math.log(2);
            st = st * 1.3 + 2.6 * key[t] + 1.2 * Math.pow(t / (double) n, 3);
            want[t] = mid * Math.pow(2, Math.max(-9, Math.min(15, st)) / 12);
        }
        // pitch marks: one at the loudest point of every cycle, breath gets even marks
        int hop = (int) (HOP * sr);
        List<Integer> marks = new ArrayList<>();
        int p = 0;
        while (p < x.length) {
            int t = Math.min(n - 1, p / hop);
            int per = f[t] > 0 ? (int) Math.round(sr / f[t]) : sr / 160;
            if (f[t] > 0) {
                int best = p, r = marks.isEmpty() || f[Math.max(0, t - 2)] == 0 ? per / 2 : Math.max(2, per / 6);
                for (int q = Math.max(marks.isEmpty() ? 0 : marks.getLast() + per / 2, p - r); q <= Math.min(x.length - 1, p + r); q++) if (x[q] > x[Math.min(best, x.length - 1)]) best = q;
                p = best;
            }
            marks.add(p);
            p += Math.max(20, per);
        }
        double[] y = new double[x.length + sr / 10], w = new double[y.length];
        double o = marks.get(0); int m = 0;
        while (o < x.length) {
            while (m + 1 < marks.size() && Math.abs(marks.get(m + 1) - o) <= Math.abs(marks.get(m) - o)) m++;
            int c = marks.get(m), t = Math.min(n - 1, (int) (o / hop));
            int left = m > 0 ? c - marks.get(m - 1) : sr / 160, right = m + 1 < marks.size() ? marks.get(m + 1) - c : sr / 160;
            left = Math.min(left, sr / 60); right = Math.min(right, sr / 60);
            double step = f[t] > 0 && want[t] > 0 ? sr / want[t] : (left + right) / 2.0;
            int base = (int) Math.floor(o); double fr = o - base;
            for (int i = -left; i <= right; i++) {
                double k = i < 0 ? .5 + .5 * Math.cos(Math.PI * i / left) : .5 + .5 * Math.cos(Math.PI * i / right);
                int q = base + i;
                if (q >= 0 && q < y.length) { y[q] += k * ((1 - fr) * g(x, c + i) + fr * g(x, c + i - 1)) ; w[q] += k; }
            }
            o += step;
        }
        // even loudness: closer pulses must not make it louder
        double max = 0;
        for (int i = 0; i < y.length; i++) {
            int t = Math.min(n - 1, i / hop);
            y[i] = y[i] / Math.max(.6, Math.sqrt(Math.max(w[i], .36))) * (1 + .55 * key[t]);
            max = Math.max(max, Math.abs(y[i]));
        }
        y = Arrays.copyOf(y, x.length);
        for (int i = 0; i < y.length; i++) y[i] *= .9 / max;
        for (int i = 0; i < 120; i++) { y[i] *= i / 120.0; y[y.length - 1 - i] *= i / 120.0; }
        write(a[1], y);
        StringBuilder sb = new StringBuilder();
        double d = y.length / (double) sr;
        for (int i = 0; i < words.length; i++) sb.append(String.format(Locale.ROOT, "%s\t%.3f\t%.3f%n", words[i].replace("*", ""), at[i] / sum * (d - .03), at[i + 1] / sum * (d - .03)));
        Files.writeString(Path.of(a[1].replace(".wav", ".words")), sb.toString());
    }
}
