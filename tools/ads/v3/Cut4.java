import java.awt.*;
import java.awt.font.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import javax.imageio.ImageIO;

/**
 * Cuts one story: Cut4 story.txt out.mp4            the whole video
 *                 Cut4 story.txt out.jpg 1.5,3,..   stills only
 * Story file:
 *   @ seed bpm key style              music
 *   > gap | words with *key* words    a narrated line, this long after the one before
 *   clip in speed fx mood [@n|+s] | extras     a shot of that line; @n starts it on the n-th word, +s that many seconds into the line
 * Extras, split by ";", first number is the second in the shot:
 *   panel:t:colour:small/BIG/small   bar:t:name:from:to[:when]   hearts:t:from:to:when   stamp:t:colour:TEXT   dmg:t:x:y:colour:TEXT
 *   count:t:from:to:label   watch:t:from:to   ring:t:x:y:r   flash:t   hurt:t   sound:t:name:volume   end:t
 */
public class Cut4 {
    static final String S = "D:/FairyCraft/workshop/", F = "C:/Users/bradl/AppData/Local/CapCut/Apps/9.7.0.4153/ffmpeg.exe";
    static final int W = 3840, H = 2160, R = 48000, FPS = 60;
    /** Lettering is laid out on an upright 1080 x 1920 sheet over the middle of the wide picture: cropping that out gives the upright video. */
    static final int VW = 1080, VH = 1920;
    static final double V = H / (double) VH;
    static final Color GOLD = new Color(0xFFC43A), WHITE = Color.WHITE, INK = new Color(0x0C0A12);

    record Word(String text, double from, double to, boolean key) {}
    record Line(double from, double to, float[] voice, List<Word> words) {}
    record Extra(String kind, double at, String[] a) {}
    static final class Shot { String clip, mood; double in, speed, at, dur; Set<String> fx; List<Extra> extras = new ArrayList<>(); }

    static final List<Shot> shots = new ArrayList<>();
    static final List<Line> lines = new ArrayList<>();
    static double total;
    static String name, work;

    // ------------------------------------------------------------------------------------------------ reading the story

    /** True for the version without a narrator: no captions, and the music carries it. */
    static boolean silent;
    static double weight(String w) { return 1.6 + w.replaceAll("[^A-Za-z]", "").length() * .55 + (w.matches(".*[.!?]\\*?$") ? 3 : w.matches(".*[,:]\\*?$") ? 1.8 : 0); }

    static void read(String file) throws Exception {
        double end = 0; Line line = null; boolean first = true;
        List<Shot> open = new ArrayList<>();
        for (String raw : Files.readAllLines(Path.of(file))) {
            if (raw.isBlank() || raw.startsWith("#") || raw.startsWith("@")) continue;
            String[] p = raw.split("\\|", -1);
            if (raw.startsWith(">")) {
                double gap = Double.parseDouble(p[0].substring(1).trim().split("\\s+")[0]), from = end + gap;
                String base = S + "voices3/" + name + "-" + lines.size();
                if (p.length > 2) {
                    double len = Double.parseDouble(p[2].trim()), sum = 0, at = from; String[] ws = p[1].trim().split("\\s+"); var spoken = new ArrayList<Word>();
                    for (String w : ws) sum += weight(w);
                    for (String w : ws) { double d = weight(w) / sum * len; spoken.add(new Word(w.replace("*", ""), at, at + d, w.contains("*"))); at += d; }
                    end = from + len; silent = true; lines.add(line = new Line(from, end, new float[0], spoken)); first = true;
                    continue;
                }
                float[] v = wav(base + ".wav");
                var words = new ArrayList<Word>(); String[] marked = p[1].trim().split("\\s+"); int i = 0;
                for (String w : Files.readAllLines(Path.of(base + ".words"))) {
                    String[] q = w.split("\t");
                    words.add(new Word(q[0], from + Double.parseDouble(q[1]), from + Double.parseDouble(q[2]), marked[i++].contains("*")));
                }
                end = from + v.length / (double) R;
                lines.add(line = new Line(from, end, v, words)); first = true;
                continue;
            }
            String[] h = p[0].trim().split("\\s+");
            var s = new Shot();
            s.clip = h[0]; s.in = Double.parseDouble(h[1]); s.speed = Double.parseDouble(h[2]); s.fx = new HashSet<>(Arrays.asList(h[3].split(","))); s.mood = h[4];
            s.at = shots.isEmpty() ? 0 : line.from - .10;
            if (h.length > 5) s.at = h[5].startsWith("@") ? line.words.get(Integer.parseInt(h[5].substring(1))).from - .05 : line.from + Double.parseDouble(h[5]);
            if (p.length > 1) for (String e : p[1].split(";")) if (!e.isBlank()) {
                String[] a = e.trim().split(":");
                s.extras.add(new Extra(a[0], Double.parseDouble(a[1]), Arrays.copyOfRange(a, 2, a.length)));
            }
            shots.add(s);
        }
        total = Math.round((end + 1.1) * FPS) / (double) FPS;
        for (int i = 0; i < shots.size(); i++) {
            var s = shots.get(i);
            s.at = Math.round(s.at * FPS) / (double) FPS;
        }
        for (int i = 0; i < shots.size(); i++) shots.get(i).dur = (i + 1 < shots.size() ? shots.get(i + 1).at : total) - shots.get(i).at;
        for (var s : shots) if (s.dur < .2) throw new RuntimeException("shot too short: " + s.clip + " at " + s.at + " for " + s.dur);
    }

    static float[] wav(String f) throws Exception {
        byte[] a = Files.readAllBytes(Path.of(f)); int i = 12; var b = ByteBuffer.wrap(a).order(ByteOrder.LITTLE_ENDIAN);
        while (!new String(a, i, 4, "US-ASCII").equals("data")) i += 8 + b.getInt(i + 4);
        int n = Math.min(a.length - i - 8, b.getInt(i + 4)) / 2; float[] x = new float[n];
        for (int k = 0; k < n; k++) x[k] = b.getShort(i + 8 + 2 * k) / 32768f;
        return x;
    }

    // ------------------------------------------------------------------------------------------------ drawing

    static Graphics2D g(BufferedImage i) {
        var g = i.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        return g;
    }

    static final Map<String, BufferedImage> made = new ConcurrentHashMap<>() {
        /** A picture may be made of other kept pictures, which the usual one refuses. */
        @Override public BufferedImage computeIfAbsent(String k, java.util.function.Function<? super String, ? extends BufferedImage> f) {
            var v = get(k); if (v == null) put(k, v = f.apply(k)); return v;
        }
    };

    /** Where players join: shown on the end card of every video. */
    static final String ADDRESS = "FairyCraft.apexmc.co";

    /** Thick rounded lettering with an outline, drawn once and kept. */
    static BufferedImage text(String t, float size, Color c, float edge, String font, double max) {
        return made.computeIfAbsent(t + size + c + edge + font, k -> {
            var f = new Font(font, Font.PLAIN, 100).deriveFont(size); var frc = new FontRenderContext(null, true, true);
            double w = new TextLayout(t, f, frc).getAdvance();
            if (w > max) f = f.deriveFont((float) (size * max / w));
            var l = new TextLayout(t, f, frc); var box = l.getBounds(); int pad = (int) (edge * 2 + 8);
            var im = new BufferedImage((int) box.getWidth() + pad * 2, (int) (l.getAscent() + l.getDescent()) + pad * 2, BufferedImage.TYPE_INT_ARGB);
            var g = g(im);
            var s = l.getOutline(AffineTransform.getTranslateInstance(pad - box.getX(), pad + l.getAscent()));
            if (edge > 0) {
                g.setStroke(new BasicStroke(edge * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(INK);
                g.draw(AffineTransform.getTranslateInstance(0, edge * .45).createTransformedShape(s)); g.draw(s);
            }
            g.setColor(c); g.fill(s); g.dispose();
            return im;
        });
    }

    static void put(Graphics2D g, BufferedImage im, double cx, double cy, double scale, double alpha, double turn) {
        if (alpha <= 0 || scale < .02) return;
        var old = g.getTransform(); var oc = g.getComposite();
        if (alpha < 1) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alpha));
        g.translate(cx, cy); if (turn != 0) g.rotate(turn); g.scale(scale, scale);
        g.drawImage(im, -im.getWidth() / 2, -im.getHeight() / 2, null);
        g.setTransform(old); g.setComposite(oc);
    }

    /** 0 to 1 with a little bounce. */
    static double pop(double t, double d) {
        if (t <= 0) return 0;
        if (t >= d) return 1;
        double x = t / d - 1;
        return 1 + 2.7 * x * x * x + 1.7 * x * x;
    }

    static final String FAT = "Segoe UI Black", UI = "Bahnschrift";

    static BufferedImage board(int w, int h, Color edge) {
        var im = new BufferedImage(w + 12, h + 16, BufferedImage.TYPE_INT_ARGB); var g = g(im);
        g.setColor(new Color(0, 0, 0, 110)); g.fillRoundRect(6, 12, w, h, 34, 34);
        g.setPaint(new GradientPaint(0, 0, new Color(34, 28, 48, 236), 0, h, new Color(16, 13, 24, 236))); g.fillRoundRect(6, 4, w, h, 34, 34);
        g.setColor(edge); g.setStroke(new BasicStroke(6)); g.drawRoundRect(9, 7, w - 6, h - 6, 30, 30); g.dispose();
        return im;
    }

    /** small/BIG/small in a dark card with a coloured edge */
    static BufferedImage panel(String t, Color c) {
        return made.computeIfAbsent("panel" + t + c, k -> {
            String[] r = t.split("/"); var rows = new ArrayList<BufferedImage>(); int w = 0, h = 34;
            for (int i = 0; i < r.length; i++) {
                boolean big = r.length == 1 || i == 1; var im = text(r[i], big ? 92 : 44, big ? WHITE : c, big ? 5 : 2, FAT, 860);
                rows.add(im); w = Math.max(w, im.getWidth()); h += im.getHeight() - 26;
            }
            var b = board(w + 60, h + 20, c); var g = g(b); int y = 18;
            for (var im : rows) { g.drawImage(im, (b.getWidth() - im.getWidth()) / 2, y, null); y += im.getHeight() - 26; }
            g.dispose();
            return b;
        });
    }

    static Color colour(String hex) { return new Color(Integer.parseInt(hex, 16)); }

    static void bar(Graphics2D g, String who, double hp, double trail, double show) {
        var b = made.computeIfAbsent("bar" + who, k -> { var im = board(880, 158, new Color(0xE0533A)); var q = g(im); var n = text(who.toUpperCase(), 50, WHITE, 3, FAT, 600); q.drawImage(n, 24, 0, null); q.dispose(); return im; });
        var im = new BufferedImage(b.getWidth(), b.getHeight(), BufferedImage.TYPE_INT_ARGB); var q = g(im); q.drawImage(b, 0, 0, null);
        int x = 40, y = 92, w = 824, h = 44;
        q.setColor(new Color(0x2B0C12)); q.fillRoundRect(x, y, w, h, 14, 14);
        q.setColor(new Color(0xFFE9B0)); q.fillRoundRect(x, y, (int) (w * trail), h, 14, 14);
        if (hp > 0) { q.setPaint(new GradientPaint(0, y, new Color(0xFF6A4E), 0, y + h, new Color(0xC21631))); q.fillRoundRect(x, y, Math.max(10, (int) (w * hp)), h, 14, 14); q.setColor(new Color(255, 255, 255, 80)); q.fillRoundRect(x + 5, y + 6, Math.max(0, (int) (w * hp) - 10), 9, 8, 8); }
        q.setColor(new Color(0, 0, 0, 70)); for (int i = 1; i < 10; i++) q.fillRect(x + i * w / 10, y, 3, h);
        var p = text(Math.round(hp * 100) + "%", 46, hp <= .15 ? new Color(0xFF6A5A) : WHITE, 3, FAT, 300); q.drawImage(p, 878 - p.getWidth(), 2, null); q.dispose();
        put(g, im, VW / 2.0, 255, show, 1, 0);
    }

    static void hearts(Graphics2D g, double full, double x) {
        for (int i = 0; i < 10; i++) {
            double f = Math.max(0, Math.min(1, full - i)); var s = new Path2D.Double(); double cx = x + i * 74, cy = 1610, r = 30;
            s.moveTo(cx, cy + r); s.curveTo(cx - r * 1.7, cy - r * .1, cx - r * .9, cy - r * 1.3, cx, cy - r * .45); s.curveTo(cx + r * .9, cy - r * 1.3, cx + r * 1.7, cy - r * .1, cx, cy + r); s.closePath();
            g.setColor(INK); g.setStroke(new BasicStroke(13, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(s); g.setColor(new Color(0x3B1A22)); g.fill(s);
            if (f > 0) { var clip = g.getClip(); g.clip(new Rectangle2D.Double(cx - r * 1.4, cy - r * 1.5, r * 2.8 * f, r * 3)); g.setPaint(new GradientPaint(0, (float) (cy - r), new Color(0xFF6070), 0, (float) (cy + r), new Color(0xD3122E))); g.fill(s); g.setColor(new Color(255, 255, 255, 150)); g.fill(new Ellipse2D.Double(cx - r * .72, cy - r * .7, r * .5, r * .4)); g.setClip(clip); }
        }
    }

    /** The magic bar under the hearts. It shakes and turns red when it is empty and shines when it fills up. */
    static void mana(Graphics2D g, double full, double x, boolean empty, boolean fed) {
        double shake = empty && x < 1.1 ? 9 * Math.sin(x * 70) * (1 - x / 1.1) : 0; int w = 700, h = 46, px = (int) (VW / 2.0 - w / 2.0 + shake), y = 1676;
        if (fed) { float k = (float) Math.max(0, .75 * (1 - x / 1.4)); if (k > 0) { g.setPaint(new RadialGradientPaint(new Point(VW / 2, y + h / 2), 560, new float[] {0, 1}, new Color[] {new Color(1f, .93f, .4f, k), new Color(1f, .85f, .2f, 0f)})); g.fillRect(VW / 2 - 600, y - 260, 1200, 560); } }
        g.setColor(INK); g.fillRoundRect(px - 8, y - 8, w + 16, h + 16, 30, 30);
        g.setColor(empty ? new Color(0x5A1420) : new Color(0x1B2440)); g.fillRoundRect(px, y, w, h, 22, 22);
        if (full > .005) { g.setPaint(new GradientPaint(0, y, new Color(0xFFF27A), 0, y + h, new Color(0xE8A80C))); g.fillRoundRect(px, y, Math.max(20, (int) (w * full)), h, 22, 22); g.setColor(new Color(255, 255, 255, 110)); g.fillRoundRect(px + 8, y + 7, Math.max(0, (int) (w * full) - 16), 9, 8, 8); }
        var t = text("MAGIC", 40, empty ? new Color(0xFF7A6A) : WHITE, 5, FAT, 400); g.drawImage(t, px + w / 2 - t.getWidth() / 2, y + h / 2 - t.getHeight() / 2, null);
    }

    static BufferedImage logo() {
        return made.computeIfAbsent("logo", k -> {
            var im = new BufferedImage(1040, 280, BufferedImage.TYPE_INT_ARGB); var g = g(im);
            var l = new TextLayout("FairyCraft", new Font(FAT, Font.PLAIN, 100).deriveFont(178f), g.getFontRenderContext()); double w = l.getAdvance(), z = Math.min(1, 960 / w);
            var at = AffineTransform.getTranslateInstance((1040 - w * z) / 2, 200); at.scale(z, z); var s = l.getOutline(at);
            g.setStroke(new BasicStroke(36, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(new Color(0x1A0E2E)); g.draw(s);
            g.setStroke(new BasicStroke(14, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(new Color(0x7A2E0A)); g.draw(s);
            g.setPaint(new LinearGradientPaint(0, 70, 0, 220, new float[] {0, .5f, .52f, 1}, new Color[] {new Color(0xFFF3B8), new Color(0xFFC93D), new Color(0xFF9A1F), new Color(0xFFD35A)})); g.fill(s); g.dispose();
            return im;
        });
    }

    static double ease(double t, double d) { double x = Math.max(0, Math.min(1, t / d)); return x * x * (3 - 2 * x); }

    /** Everything laid over the picture at second t of the video, u of the shot. */
    static void over(Graphics2D g, Shot s, double t, double u) {
        double left = s.dur - u;
        for (var e : s.extras) {
            double v = u - e.at; if (v < 0) continue; String[] a = e.a;
            double out = Math.min(1, left / .08);
            switch (e.kind) {
                case "hurt" -> { if (v < .5) { float k = (float) (.42 * (1 - v / .5) * Math.min(1, .3 + v / .08)); g.setPaint(new RadialGradientPaint(new Point(VW / 2, VH / 2), 1500, new float[] {.4f, 1}, new Color[] {new Color(255, 0, 20, 0), new Color(1f, 0f, .05f, k)})); g.fillRect(-1300, 0, 3700, VH); } }
                case "flash" -> { if (v < .22) { g.setColor(new Color(255, 255, 255, (int) (225 * (1 - v / .22)))); g.fillRect(-1300, 0, 3700, VH); } }
                case "panel" -> put(g, panel(a[1], colour(a[0])), VW / 2.0, s.extras.stream().anyMatch(x -> x.kind.equals("bar")) ? 480 : 430, pop(v, .22) * out, 1, 0);
                case "bar" -> { double from = Double.parseDouble(a[1]) / 100, to = Double.parseDouble(a[2]) / 100, when = a.length > 3 ? Double.parseDouble(a[3]) : 0, x = u - when; boolean hit = x >= 0; bar(g, a[0], hit ? to : from, hit ? from + (to - from) * ease(x - .15, .3) : from, a.length > 4 ? pop(v, .25) : 1); }
                case "hearts" -> { double from = Double.parseDouble(a[0]), to = Double.parseDouble(a[1]), x = u - Double.parseDouble(a[2]); hearts(g, x < 0 ? from : from + (to - from) * Math.min(1, x / .18), VW / 2.0 - 333 + (x > 0 && x < .5 ? 12 * Math.sin(x * 80) * (1 - x / .5) : 0)); }
                case "mana" -> { double from = Double.parseDouble(a[0]) / 100, to = Double.parseDouble(a[1]) / 100, when = a.length > 2 ? Double.parseDouble(a[2]) : 0, over = a.length > 3 ? Double.parseDouble(a[3]) : .25, x = u - when; mana(g, from + (to - from) * ease(x, over), x, to < .02 && x > over, to > .98 && from < .5 && x > 0); }
                case "stamp" -> { double z = 1 + 1.3 * Math.pow(Math.max(0, 1 - v / .13), 2); put(g, text(a[1], 410, colour(a[0]), 26, FAT, 1700), VW / 2.0, 800, z / 2, Math.min(1, v / .06), -.09); }
                case "dmg" -> { if (v < .85) put(g, text(a[3], 236, colour(a[2]), 18, FAT, 1400), Double.parseDouble(a[0]), Double.parseDouble(a[1]) - 150 * ease(v, .85), pop(v, .14) / 2, v < .55 ? 1 : (.85 - v) / .3, .05); }
                case "count" -> { int from = Integer.parseInt(a[0]), to = Integer.parseInt(a[1]); double k = ease(v, Math.min(1.1, s.dur * .8)); int n = (int) Math.round(from + (to - from) * k); put(g, panel(a[2] + "/" + n, GOLD), VW / 2.0, 430, pop(v, .2) * out, 1, 0); }
                case "watch" -> { double from = Double.parseDouble(a[0]), to = Double.parseDouble(a[1]), n = from + Math.min(Math.abs(to - from), v) * Math.signum(to - from); boolean done = v >= Math.abs(to - from); double z = pop(v, .2) * (done ? 1 + .06 * Math.max(0, 1 - (v - Math.abs(to - from)) / .15) : 1);
                    var c = new BufferedImage(330, 330, BufferedImage.TYPE_INT_ARGB); var q = g(c); q.setColor(new Color(16, 13, 24, 235)); q.fillOval(15, 15, 300, 300); q.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); q.setColor(new Color(0x3A3348)); q.drawOval(30, 30, 270, 270); q.setColor(done ? new Color(0xFF4A3D) : GOLD); q.drawArc(30, 30, 270, 270, 90, (int) (-360 * Math.min(1, v / Math.max(.01, Math.abs(to - from))))); var n1 = text(String.format(Locale.ROOT, "%.1f", n), 110, done ? new Color(0xFF6A5A) : WHITE, 4, FAT, 260); q.drawImage(n1, 165 - n1.getWidth() / 2, 140 - n1.getHeight() / 2, null); var n2 = text("SECONDS", 34, WHITE, 0, FAT, 260); q.drawImage(n2, 165 - n2.getWidth() / 2, 196, null); q.dispose(); put(g, c, VW / 2.0, 420, z * out, 1, 0); }
                case "ring" -> { double x = Double.parseDouble(a[0]), y = Double.parseDouble(a[1]), r = Double.parseDouble(a[2]) * (1 + .9 * Math.pow(Math.max(0, 1 - v / .25), 2)) * (1 + .04 * Math.sin(v * 9)); var c = new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r); g.setStroke(new BasicStroke(26)); g.setColor(INK); g.draw(c); g.setStroke(new BasicStroke(14)); g.setColor(new Color(0xFF3B30)); g.draw(c); }
                case "glow" -> {    // glow:t:x:y:r:colour[:x2:y2]: a soft light, drifting to x2 y2 by the end of the shot
                    double k = Math.min(1, v / Math.max(.1, s.dur - e.at)), x = Double.parseDouble(a[0]), y = Double.parseDouble(a[1]), r = Double.parseDouble(a[2]) * (1 + .06 * Math.sin(v * 7)), on = Math.min(1, v / .3);
                    if (a.length > 5) { x += (Double.parseDouble(a[4]) - x) * k; y += (Double.parseDouble(a[5]) - y) * k; }
                    var c = colour(a[3]); g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) r, new float[] {0, .16f, .45f, 1}, new Color[] {new Color(255, 255, 255, (int) (235 * on)), new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (190 * on)), new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (70 * on)), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
                    g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
                }
                case "end" -> {
                    put(g, logo(), VW / 2.0, 470, pop(v, .25), 1, 0);
                    if (v > .25) put(g, text("Your own magic. Your own guild.", 58, WHITE, 6, FAT, 960), VW / 2.0, 640, pop(v - .25, .2), 1, 0);
                    if (v > .55) { var b = made.computeIfAbsent("join", k -> { var im = new BufferedImage(780, 190, BufferedImage.TYPE_INT_ARGB); var q = g(im); var box = new RoundRectangle2D.Double(20, 20, 740, 140, 60, 60); q.setPaint(new GradientPaint(0, 20, new Color(0xFFB02E), 0, 160, new Color(0xF2660F))); q.fill(box); q.setColor(INK); q.setStroke(new BasicStroke(12)); q.draw(box); var x = text("JOIN THE SERVER", 74, WHITE, 6, FAT, 660); q.drawImage(x, 390 - x.getWidth() / 2, 90 - x.getHeight() / 2, null); q.dispose(); return im; }); put(g, b, VW / 2.0, 830, pop(v - .55, .22) * (1 + .025 * Math.sin(v * 7)), 1, 0); }
                    if (v > .3) put(g, panel(ADDRESS, GOLD), VW / 2.0, 1010, pop(v - .3, .22), 1, 0);
                    put(g, text("Minecraft Java 1.21.1  |  Not an official Minecraft product", 30, new Color(0xE6E0F2), 4, FAT, 980), VW / 2.0, 1850, 1, Math.min(1, v / .3), 0);
                }
                default -> { }
            }
        }
        if (!silent) for (var l : lines) for (int i = 0; i < l.words.size(); i++) {
            var w = l.words.get(i); double to = i + 1 < l.words.size() ? l.words.get(i + 1).from : Math.min(w.to + .22, nextLine(l));
            if (t < w.from || t >= to) continue;
            String x = w.text.replaceAll("[.,]$", "").toUpperCase();
            put(g, text(x, w.key ? 300 : 260, w.key ? GOLD : WHITE, 26, FAT, 1880), VW / 2.0, s.extras.stream().anyMatch(e -> e.kind.equals("end")) ? 1260 : 1395, .42 + .08 * pop(t - w.from, .1), 1, 0);
        }
    }

    static double nextLine(Line l) { int i = lines.indexOf(l); return i + 1 < lines.size() ? lines.get(i + 1).from : 1e9; }

    // ------------------------------------------------------------------------------------------------ picture

    static double length(String clip) throws Exception {
        var p = new ProcessBuilder(F, "-hide_banner", "-i", S + "film/clips/" + clip + ".mp4").redirectErrorStream(true).start();
        String o = new String(p.getInputStream().readAllBytes()); p.waitFor();
        var m = java.util.regex.Pattern.compile("Duration: (\\d+):(\\d+):([\\d.]+)").matcher(o);
        if (!m.find()) throw new FileNotFoundException("no clip " + clip);
        return Integer.parseInt(m.group(1)) * 3600 + Integer.parseInt(m.group(2)) * 60 + Double.parseDouble(m.group(3));
    }

    /** A little slower than asked where the clip would run out and the picture stand still. */
    static double pace(Shot s) throws Exception {
        double most = (length(s.clip) - s.in - .04) / s.dur;
        if (most < s.speed) System.out.printf(Locale.ROOT, "  %s at %.2f s needs %.2f s more: speed %.2f -> %.2f%n", s.clip, s.at, (s.speed - most) * s.dur, s.speed, most);
        return Math.min(s.speed, most);
    }

    static List<String> decoder(Shot s, double from, double speed) {
        var v = new StringBuilder("setpts=(PTS-STARTPTS)/" + speed);
        // clips have 120 pictures a second: two of them make the natural blur of a film camera
        if (speed >= .7) v.append(",tmix=frames=2:weights='1 1'");
        v.append(",fps=60:round=near,scale=in_color_matrix=bt601:in_range=tv:flags=lanczos+accurate_rnd+full_chroma_int,format=gbrp");
        if (s.fx.contains("grey")) v.append(",colorchannelmixer=.38:.42:.2:0:.34:.46:.2:0:.36:.42:.32:0");
        else if (s.fx.contains("red")) v.append(",colorchannelmixer=.95:.2:.1:0:.1:.5:.1:0:.1:.1:.5:0");
        else v.append(",colorchannelmixer=1.1260:-0.1144:-0.0116:0:-0.0340:1.0456:-0.0116:0:-0.0340:-0.1144:1.1484:0,lutrgb=r='clip((val-118)*1.06+118,0,255)':g='clip((val-118)*1.06+118,0,255)':b='clip((val-118)*1.06+118,0,255)'");
        // lifts people and floors out of a dark place and leaves the black sky black
        if (s.fx.contains("lift")) v.append(",lutrgb=r='clip(val+40*sin(PI*pow(clip((val-36)/219,0,1),0.62)),0,255)':g='clip(val+40*sin(PI*pow(clip((val-36)/219,0,1),0.62)),0,255)':b='clip(val+40*sin(PI*pow(clip((val-36)/219,0,1),0.62)),0,255)'");
        v.append(",unsharp=5:5:0.45:5:5:0");
        if (s.fx.contains("dark")) v.append(",colorchannelmixer=.6:0:0:0:0:.6:0:0:0:0:.68:0");
        if (s.fx.contains("mirror")) v.append(",hflip");
        v.append(",format=bgr0");
        return List.of(F, "-hide_banner", "-loglevel", "error", "-threads", "3", "-filter_threads", "3", "-ss", "" + (s.in + from * speed), "-i", S + "film/clips/" + s.clip + ".mp4", "-vf", v.toString(), "-f", "rawvideo", "-");
    }

    static boolean fill(InputStream in, byte[] b) throws IOException { return in.readNBytes(b, 0, b.length) == b.length; }

    /** For the upright cut of a duel (-Dupright=1): how far the picture slides sideways, so both fighters stand inside the middle. The wide video never moves. */
    static final Map<String, Double> PAN = Map.ofEntries(Map.entry("a1", .06), Map.entry("a3", -.045), Map.entry("b1", -.055), Map.entry("b3", .055), Map.entry("air", -.05),
            Map.entry("clash2", -.06), Map.entry("end", .055), Map.entry("end2", .05), Map.entry("low", .055));
    static double glide(double at, double from, double takes, double a, double b) { double k = Math.clamp((at - from) / takes, 0.0, 1.0); return a + (b - a) * k * k * (3 - 2 * k); }
    static double pan(Shot s, double u) {
        if (System.getProperty("upright") == null || !s.clip.matches("n1[5-9]-.*")) return 0;
        String take = s.clip.substring(4);
        double at = s.in + u * s.speed;
        // too far apart for one picture: from the one who changes or strikes first to the other one
        if (take.equals("up")) return W * glide(at, .85, .45, .105, .035);
        if (take.equals("b2")) return W * glide(at, .75, .35, -.10, .04);
        return W * PAN.getOrDefault(take, 0.0);
    }

    /** The finished picture: the clip, a punch-in on the cut, shakes, and everything over it. */
    static void paint(BufferedImage to, BufferedImage from, Shot s, double t, double u) {
        var g = g(to); double z = 1, dx = 0, dy = 0;
        if (!s.fx.contains("still")) z += .06 * Math.pow(Math.max(0, 1 - u / .2), 2);
        if (s.fx.contains("push")) z += .10 * u / s.dur;
        for (var e : s.extras) if (Set.of("dmg", "hurt", "stamp").contains(e.kind) && u >= e.at) { double q = u - e.at, k = Math.exp(-q * 9) * (e.kind.equals("stamp") ? 12 : 18) * Math.min(1, q / .05); dx += k * Math.sin(q * 38); dy += k * Math.sin(q * 31 + 1); z += .02 * Math.exp(-q * 9) * Math.min(1, q / .05); }
        z += (Math.abs(dx) + Math.abs(dy)) / 1000; double pan = pan(s, u); dx += pan;
        if (z > 1.0005 || pan != 0) { g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(from, new AffineTransform(z, 0, 0, z, W * (1 - z) / 2 + dx, H * (1 - z) / 2 + dy), null); }
        else g.drawImage(from, 0, 0, null);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        // darker at the very top and bottom, so the lettering reads
        g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 70), 0, 470, new Color(0, 0, 0, 0))); g.fillRect(0, 0, W, 470);
        g.translate((W - VW * V) / 2, 0); g.scale(V, V); over(g, s, t, u); g.dispose();
    }

    /** A local connection to the video program: far faster than a pipe, which matters at 4K. */
    static java.net.ServerSocket door() throws IOException { var d = new java.net.ServerSocket(); d.setReceiveBufferSize(1 << 23); d.bind(new java.net.InetSocketAddress("127.0.0.1", 0)); d.setSoTimeout(30000); return d; }

    static void video(Shot s, int n) throws Exception {
        double speed = pace(s); int frames = (int) (Math.round((s.at + s.dur) * FPS) - Math.round(s.at * FPS)); long f0 = Math.round(s.at * FPS);
        var inDoor = door(); var outDoor = door(); var reading = new ArrayList<>(decoder(s, 0, speed)); reading.set(reading.size() - 1, "tcp://127.0.0.1:" + inDoor.getLocalPort() + "?send_buffer_size=8388608");
        var dec = new ProcessBuilder(reading).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(new File(work + "d" + n + ".log")).start();
        var enc = new ProcessBuilder(F, "-hide_banner", "-loglevel", "error", "-y", "-f", "rawvideo", "-pix_fmt", "bgr0", "-s", W + "x" + H, "-r", "" + FPS, "-i", "tcp://127.0.0.1:" + outDoor.getLocalPort() + "?recv_buffer_size=8388608",
                "-vf", "scale=out_color_matrix=bt709:out_range=tv:flags=lanczos+accurate_rnd+full_chroma_int,format=yuv420p,setparams=colorspace=bt709:color_primaries=bt709:color_trc=bt709:range=tv",
                "-c:v", "h264_nvenc", "-preset", "p7", "-tune", "hq", "-profile:v", "high", "-rc", "vbr", "-multipass", "fullres", "-cq", "17", "-b:v", "0", "-maxrate", "140M", "-bufsize", "200M", "-spatial-aq", "1", "-temporal-aq", "1", "-rc-lookahead", "32", "-bf", "0", "-g", "60",
                "-colorspace", "bt709", "-color_primaries", "bt709", "-color_trc", "bt709", "-color_range", "tv", work + "v" + n + ".mp4").redirectError(new File(work + "e" + n + ".log")).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        var in = inDoor.accept().getInputStream(); var way = outDoor.accept(); way.setSendBufferSize(1 << 23); var out = way.getOutputStream(); byte[] raw = new byte[W * H * 4]; int held = 0;
        var from = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB); var to = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        int[] a = ((DataBufferInt) from.getRaster().getDataBuffer()).getData(), b = ((DataBufferInt) to.getRaster().getDataBuffer()).getData(); byte[] send = new byte[raw.length]; var sb = ByteBuffer.wrap(send).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();
        for (int i = 0; i < frames; i++) {
            if (fill(in, raw)) ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(a); else held++;
            paint(to, from, s, (f0 + i) / (double) FPS, i / (double) FPS);
            sb.rewind(); sb.put(b); out.write(send);
        }
        out.close(); dec.destroy(); inDoor.close(); outDoor.close();
        if (enc.waitFor() != 0) throw new RuntimeException("encoder " + n + ": " + Files.readString(Path.of(work + "e" + n + ".log")));
        if (held > 1) System.out.println("  " + s.clip + ": last picture held for " + held + " frames");
    }

    // ------------------------------------------------------------------------------------------------ sound

    static final Random rnd = new Random(7);
    static float[] tone(double d, java.util.function.DoubleUnaryOperator f) { float[] x = new float[(int) (d * R)]; for (int i = 0; i < x.length; i++) x[i] = (float) f.applyAsDouble(i / (double) R); return norm(x); }
    static float[] norm(float[] x) { float m = 1e-6f; for (float v : x) m = Math.max(m, Math.abs(v)); for (int i = 0; i < x.length; i++) x[i] /= m; return x; }
    /** Noise that moves from one brightness to another. */
    static float[] air(double d, double c0, double c1, java.util.function.DoubleUnaryOperator loud) { float[] x = new float[(int) (d * R)]; double y = 0, z = 0, q = 0; for (int i = 0; i < x.length; i++) { double u = i / (double) x.length, c = 1 - Math.exp(-2 * Math.PI * (c0 + (c1 - c0) * u) / R); y += c * (rnd.nextGaussian() - y); z += c * (y - z); q += .02 * (z - q); x[i] = (float) ((z - q) * loud.applyAsDouble(u)); } return norm(x); }
    static float[] fx(String n) {
        return switch (n) {
            case "whoosh" -> air(.38, 500, 4200, u -> Math.pow(Math.sin(Math.PI * u), 2));
            case "pop" -> { double[] p = {0}; yield tone(.11, t -> { p[0] += (430 + 520 * Math.exp(-t * 42)) / R; return Math.sin(2 * Math.PI * p[0]) * Math.exp(-t / .028); }); }
            case "tick" -> tone(.05, t -> Math.sin(2 * Math.PI * 1900 * t) * Math.exp(-t / .008));
            case "ding" -> tone(.8, t -> (Math.sin(2 * Math.PI * 1319 * t) + .8 * Math.sin(2 * Math.PI * 1976 * t)) * Math.exp(-t / .2));
            case "win" -> { float[] x = new float[(int) (1.3 * R)]; double[] f = {523, 659, 784, 1047}; for (int k = 0; k < 4; k++) for (int i = 0; i < R * .8; i++) { double t = i / (double) R; int o = (int) (k * .09 * R) + i; if (o < x.length) x[o] += (float) ((Math.sin(2 * Math.PI * f[k] * t) + .4 * Math.sin(4 * Math.PI * f[k] * t)) * Math.exp(-t / .25)); } yield norm(x); }
            case "sad" -> { float[] x = new float[(int) (1.3 * R)]; double[] f = {392, 349, 294}; double[] y = {0}; for (int k = 0; k < 3; k++) for (int i = 0; i < R * .6; i++) { double t = i / (double) R, s = Math.signum(Math.sin(2 * Math.PI * f[k] / 2 * t)); y[0] += .12 * (s - y[0]); int o = (int) (k * .2 * R) + i; if (o < x.length) x[o] += (float) (y[0] * Math.exp(-t / .2)); } yield norm(x); }
            case "hit" -> { double[] p = {0}, y = {0}; yield tone(.35, t -> { p[0] += (58 + 210 * Math.exp(-t * 30)) / R; y[0] += .35 * (rnd.nextGaussian() - y[0]); return Math.tanh(3 * Math.sin(2 * Math.PI * p[0]) * Math.exp(-t / .08)) + y[0] * 1.3 * Math.exp(-t / .045); }); }
            case "boom" -> { double[] p = {0}, y = {0}; yield tone(1.4, t -> { p[0] += (33 + 95 * Math.exp(-t * 9)) / R; y[0] += .06 * (rnd.nextGaussian() - y[0]); return Math.tanh(2.2 * Math.sin(2 * Math.PI * p[0]) * Math.exp(-t / .38)) + y[0] * 2.2 * Math.exp(-t / .2); }); }
            case "riser" -> air(1.2, 300, 9000, u -> u * u);
            case "stop" -> { double[] p = {0}; yield tone(.55, t -> { p[0] += Math.max(30, 420 * (1 - t / .55)) / R; return Math.signum(Math.sin(2 * Math.PI * p[0])) * .5 * (1 - t / .55); }); }
            default -> throw new IllegalArgumentException("no sound " + n);
        };
    }

    static void add(float[] l, float[] r, float[] x, double t, double g) { int o = (int) (t * R); for (int i = Math.max(0, -o); i < x.length && o + i < l.length; i++) { l[o + i] += x[i] * g; r[o + i] += x[i] * g; } }

    static final Map<String, float[]> snd = new HashMap<>();
    static float[] sound(String id) throws Exception {
        if (snd.containsKey(id)) return snd.get(id);
        var m = Cut.class.getDeclaredMethod("sound", String.class); m.setAccessible(true); float[] x = (float[]) m.invoke(null, id); snd.put(id, x); return x;
    }

    static void audio(String file, File wav) throws Exception {
        int n = (int) (total * R); float[] l = new float[n], r = new float[n], el = new float[n], er = new float[n];
        for (var s : shots) {
            var f = Path.of(S + "film/clips/" + s.clip + ".sounds.tsv"); if (!Files.exists(f) || s.fx.contains("mute")) continue; double end = s.at + s.dur, speed = pace(s);
            for (String line : Files.readAllLines(f)) {
                var a = line.split("\t"); double t = Double.parseDouble(a[0]); if (t < s.in - .02 || t > s.in + s.dur * speed) continue; if (a[1].contains("ambient") || a[7].equals("music") || a[1].contains("music/")) continue;
                double vol = Double.parseDouble(a[2]), pitch = Double.parseDouble(a[3]) * (s.speed < .7 ? .75 : 1), d = Double.parseDouble(a[4]), rg = Math.max(Double.parseDouble(a[5]), 16) * Math.max(1, vol), pan = Double.parseDouble(a[6]) * .6, g = Math.min(1, vol) * Math.max(0, 1 - Math.max(0, d - 4) / rg) * .75;
                if (g <= .01) continue; var x = sound(a[1]); int o = (int) ((s.at + (t - s.in) / speed) * R);
                for (int i = 0; ; i++) { double q = i * pitch; int j = (int) q; if (j + 1 >= x.length || o + i >= n) break; if (o + i < 0) continue; double e = (o + i) / (double) R - end, k = e > 0 ? Math.max(0, 1 - e / .3) : 1; if (k == 0) break; double y = (x[j] + (x[j + 1] - x[j]) * (q - j)) * g * k; l[o + i] += y * Math.min(1, 1 - pan); r[o + i] += y * Math.min(1, 1 + pan); }
            }
        }
        for (int i = 0; i < shots.size(); i++) { var s = shots.get(i); if (i > 0 && !s.fx.contains("quiet")) add(el, er, fx("whoosh"), s.at - .17, .22);
            for (var e : s.extras) { double t = s.at + e.at; switch (e.kind) { case "panel", "count" -> add(el, er, fx("pop"), t, .4); case "dmg" -> { add(el, er, fx("hit"), t, .8); } case "hurt" -> add(el, er, fx("boom"), t, .7); case "stamp" -> add(el, er, fx("boom"), t, .75); case "watch" -> { double len = Math.abs(Double.parseDouble(e.a[1]) - Double.parseDouble(e.a[0])); for (double q = 0; q < len; q += .25) add(el, er, fx("tick"), t + q, .3); } case "ring" -> add(el, er, fx("ding"), t, .5); case "sound" -> add(el, er, fx(e.a[0]), t, Double.parseDouble(e.a[1])); case "end" -> add(el, er, fx("pop"), t + .55, .5); default -> { } } } }
        String[] h = Files.readAllLines(Path.of(file)).stream().filter(x -> x.startsWith("@")).findFirst().orElseThrow().substring(1).trim().split("\\s+");
        var moods = new ArrayList<Object[]>(); for (var s : shots) { String mood = s.mood.equals("end") ? "calm" : s.mood; if (moods.isEmpty() || !moods.getLast()[1].equals(mood)) moods.add(new Object[] {s.at, mood}); }
        if (shots.getLast().mood.equals("end")) { double t = Math.max(shots.getLast().at, total - 3.6); while (moods.size() > 1 && (double) moods.getLast()[0] >= t - .5) moods.removeLast(); moods.add(new Object[] {t, "end"}); }    // the last chord rings out under the address
        float[][] m = new Music().make(total, moods, Long.parseLong(h[0]), Double.parseDouble(h[1]), Integer.parseInt(h[2]), h[3]);
        double sq = 0; for (int i = 0; i < n; i++) sq += m[0][i] * m[0][i]; double mg = (silent ? .088 : .058) / Math.sqrt(sq / n + 1e-9);
        float[] v = new float[n], speak = new float[n];
        for (var x : lines) { double e = 0; int c = 0; for (float q : x.voice) if (Math.abs(q) > .02) { e += q * q; c++; } double g = .2 / Math.sqrt(e / Math.max(1, c)); int o = (int) (x.from * R); for (int i = 0; i < x.voice.length && o + i < n; i++) v[o + i] += x.voice[i] * g; for (int i = Math.max(0, o - R / 20); i < o + x.voice.length + R / 12 && i < n; i++) speak[i] = 1; }
        float[] hush = new float[n]; Arrays.fill(hush, 1); for (var s : shots) for (var e : s.extras) if (e.kind.equals("hush")) { int from = (int) ((s.at + e.at) * R), to = from + (int) (Double.parseDouble(e.a[0]) * R); for (int i = Math.max(0, from); i < Math.min(n, to); i++) hush[i] = (float) Math.max(.03, 1 - (i - from) / (R * .12)); }
        for (int i = 0; i < n; i++) { m[0][i] *= hush[i]; m[1][i] *= hush[i]; l[i] *= hush[i]; r[i] *= hush[i]; }
        double talk = 0, lv = 0, lm = 0, ls = 0; var raw = ByteBuffer.allocate(n * 8).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < n; i++) { talk += (speak[i] - talk) * (speak[i] > talk ? .0009 : .00008); double dm = 1 - .45 * talk, ds = 1 - .4 * talk, fo = Math.min(1, (n - i) / (R * .4)); double a = Math.tanh((l[i] * .6 + el[i] * .5) * 1.4) / 1.4 * ds, b = Math.tanh((r[i] * .6 + er[i] * .5) * 1.4) / 1.4 * ds, x = m[0][i] * mg * dm, y = m[1][i] * mg * dm; lv += v[i] * v[i]; lm += x * x; ls += a * a; raw.putFloat((float) ((a + x + v[i]) * fo)).putFloat((float) ((b + y + v[i]) * fo)); }
        System.out.printf(Locale.ROOT, "  levels: voice %.1f dB, music %.1f dB, sounds %.1f dB%n", 10 * Math.log10(lv / n), 10 * Math.log10(lm / n), 10 * Math.log10(ls / n));
        Path f32 = Path.of(work + "mix.f32"); Files.write(f32, raw.array());
        String[] in = {F, "-hide_banner", "-nostats", "-y", "-f", "f32le", "-ar", "" + R, "-ac", "2", "-i", f32.toString()};
        String o = run(in, "-af", "ebur128=framelog=quiet", "-f", "null", "-"); double lufs = Double.parseDouble(o.substring(o.lastIndexOf("I:") + 2, o.indexOf("LUFS", o.lastIndexOf("I:"))).trim());
        run(in, "-af", String.format(Locale.ROOT, "volume=%.2fdB,aresample=192000,alimiter=limit=0.84:attack=3:release=60:level=0,aresample=48000", -13.6 - lufs), "-c:a", "pcm_s24le", wav.getPath());
    }

    static String run(String[] a, String... b) throws Exception {
        var c = new ArrayList<>(List.of(a)); c.addAll(List.of(b)); var p = new ProcessBuilder(c).redirectErrorStream(true).start(); String o = new String(p.getInputStream().readAllBytes());
        if (p.waitFor() != 0) throw new RuntimeException(o); return o;
    }

    // ------------------------------------------------------------------------------------------------

    public static void main(String[] a) { try { cut(a); System.exit(0); } catch (Throwable e) { e.printStackTrace(System.out); System.exit(1); } }

    static void cut(String[] a) throws Exception {
        name = Path.of(a[0]).getFileName().toString().replace(".txt", ""); work = S + "cutwork/" + name + "/"; new File(work).mkdirs(); read(a[0]);
        if (a.length > 2) {
            String[] ts = a[2].split(","); int c = Math.min(4, ts.length), w = 480, h = 270; var sheet = new BufferedImage(c * w, h * ((ts.length + c - 1) / c), BufferedImage.TYPE_INT_RGB); var gs = g(sheet); int i = 0;
            for (String x : ts) { double t = Double.parseDouble(x); Shot s = shots.getFirst(); for (var q : shots) if (q.at <= t) s = q; double u = t - s.at; var p = new ProcessBuilder(decoder(s, u, pace(s))).redirectError(ProcessBuilder.Redirect.DISCARD).start(); byte[] raw = new byte[W * H * 4]; var im = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB); if (fill(p.getInputStream(), raw)) ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(((DataBufferInt) im.getRaster().getDataBuffer()).getData()); p.destroy(); var to = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB); paint(to, im, s, t, u); gs.drawImage(to.getScaledInstance(w, h, Image.SCALE_AREA_AVERAGING), i % c * w, i / c * h, null); gs.setColor(new Color(255, 255, 255, 90)); gs.drawRect(i % c * w + 164, i / c * h, 152, h); i++; }
            ImageIO.write(sheet, "png", new File(a[1])); return;
        }
        for (var s : shots) System.out.printf(Locale.ROOT, "%6.2f %5.2f s  %s%n", s.at, s.dur, s.clip);
        var ex = Executors.newFixedThreadPool(3); var fs = new ArrayList<Future<?>>(); var wav = new File(work + "mix.wav");
        fs.add(ex.submit(() -> { audio(a[0], wav); return 0; })); for (int i = 0; i < shots.size(); i++) { int k = i; fs.add(ex.submit(() -> { video(shots.get(k), k); return 0; })); } for (var f : fs) f.get(); ex.shutdown();
        var sb = new StringBuilder(); for (int i = 0; i < shots.size(); i++) sb.append("file 'v" + i + ".mp4'\n"); Files.writeString(Path.of(work + "list.txt"), sb);
        run(new String[] {F, "-hide_banner", "-loglevel", "error", "-y", "-f", "concat", "-safe", "0", "-i", work + "list.txt", "-i", wav.getPath()}, "-map", "0:v", "-map", "1:a", "-c:v", "copy", "-c:a", "aac", "-b:a", "320k", "-ar", "48000", "-movflags", "+faststart", "-shortest", a[1]);
        System.out.printf("%s %.1f s, %d MB%n", name, total, new File(a[1]).length() / 1000000);
    }
}
