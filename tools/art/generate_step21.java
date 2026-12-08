import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Generates Step 2.1 original geometric art for the four Misc magics:
 * - Expands assets/arcaneguilds/textures/fx/seals.png from 1024x1024 (8x8) to 1024x2048 (8x16),
 *   preserving tiles 0..63 verbatim and painting tiles 60..71 (4 schools x 3 layers).
 * - Writes tools/art/circles/{high_speed,teleport,titan,sensory_link}.svg (240x240).
 * - Writes assets/arcaneguilds/textures/gui/{high_speed,teleport,titan,sensory_link}.png (144x34 strips).
 */
public class generate_step21 {
    static final Path ASSETS = Path.of("common/src/main/resources/assets/arcaneguilds");
    static final Path CIRCLES = Path.of("tools/art/circles");
    static final int S = 128;
    static final int K = 4;
    static final Color INK = new Color(22, 18, 31, 255);

    record Spec(String id, int core, int primary, int edge, int sides, String style, int glyphs, String emblem) {}

    static final Spec[] MISC_SCHOOLS = {
            new Spec("high_speed", 0xE8FFF8, 0x2ECC71, 0x1E8449, 8, "dashed", 12, "falcon"),
            new Spec("teleport", 0xEBF5FB, 0x3498DB, 0x1B2631, -6, "double", 12, "warp"),
            new Spec("titan", 0xFEF9E7, 0xD35400, 0x512E15, 8, "thick", 8, "gauntlet"),
            new Spec("sensory_link", 0xE8FFFF, 0x16A085, 0x8E44AD, -6, "runes", 14, "blades")
    };

    public static void main(String[] args) throws Exception {
        expandSealsSheet();
        writeCircles();
        writeGuiStrips();
        System.out.println("Step 2.1 art generated successfully.");
    }

    static void expandSealsSheet() throws IOException {
        Path sealPath = ASSETS.resolve("textures/fx/seals.png");
        BufferedImage existing = ImageIO.read(sealPath.toFile());
        BufferedImage out = new BufferedImage(1024, 2048, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = out.createGraphics();
        sg.drawImage(existing, 0, 0, null);

        for (int idx = 0; idx < MISC_SCHOOLS.length; idx++) {
            Spec s = MISC_SCHOOLS[idx];
            int schoolOrdinal = 20 + idx; // matches SchoolFx enum order!
            Random rnd = new Random(s.id.hashCode());
            BufferedImage[] layers = { drawOuter(s, rnd), drawMiddle(s), drawEmblem(s) };
            for (int l = 0; l < 3; l++) {
                int tile = schoolOrdinal * 3 + l;
                int x = (tile % 8) * S;
                int y = (tile / 8) * S;
                sg.setComposite(AlphaComposite.Src);
                sg.setColor(new Color(0, 0, 0, 0));
                sg.fillRect(x, y, S, S);
                sg.setComposite(AlphaComposite.SrcOver);
                sg.drawImage(layers[l], x, y, S, S, null);
            }
        }
        sg.dispose();
        ImageIO.write(out, "png", sealPath.toFile());
    }

    static BufferedImage hiCanvas() {
        return new BufferedImage(S * K, S * K, BufferedImage.TYPE_INT_ARGB);
    }

    static Graphics2D setupHi(BufferedImage im) {
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    static float px(double u) { return (float) ((u * 0.94 + 1.0) * (S * K * 0.5)); }

    static void strokeCircle(Graphics2D g, double r, Color col, float w) {
        float x0 = px(-r), y0 = px(-r), d = px(r) - x0;
        g.setColor(col);
        g.setStroke(new BasicStroke(w * K, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Ellipse2D.Float(x0, y0, d, d));
    }

    static void inkWrap(BufferedImage im, Color col) {
        // Composite crisp dark ink border around opaque alpha regions.
        BufferedImage shadow = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int w = im.getWidth(), h = im.getHeight();
        int inkRgb = INK.getRGB() & 0x00FFFFFF;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = (im.getRGB(x, y) >>> 24);
                if (a > 20) {
                    for (int dy = -2; dy <= 2; dy++) {
                        int yy = y + dy;
                        if (yy < 0 || yy >= h) continue;
                        for (int dx = -2; dx <= 2; dx++) {
                            if (dx * dx + dy * dy > 5) continue;
                            int xx = x + dx;
                            if (xx >= 0 && xx < w && ((im.getRGB(xx, yy) >>> 24) < 128)) {
                                int oa = Math.min(220, a);
                                shadow.setRGB(xx, yy, (oa << 24) | inkRgb);
                            }
                        }
                    }
                }
            }
        }
        BufferedImage copy = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D cg = copy.createGraphics();
        cg.drawImage(shadow, 0, 0, null);
        cg.drawImage(im, 0, 0, null);
        cg.dispose();
        Graphics2D ig = im.createGraphics();
        ig.setComposite(AlphaComposite.Src);
        ig.drawImage(copy, 0, 0, null);
        ig.dispose();
    }

    static BufferedImage drawOuter(Spec s, Random rnd) {
        BufferedImage im = hiCanvas();
        Graphics2D g = setupHi(im);
        Color p = new Color(s.primary), c = new Color(s.core);
        strokeCircle(g, 0.96, p, 3.0f);
        if ("double".equals(s.style) || "runes".equals(s.style)) strokeCircle(g, 0.85, c, 1.8f);
        if ("thick".equals(s.style)) strokeCircle(g, 0.88, p, 4.8f);
        if ("dashed".equals(s.style)) {
            g.setColor(c);
            g.setStroke(new BasicStroke(2.4f * K, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            float x0 = px(-0.87), d = px(0.87) - x0;
            for (int i = 0; i < 24; i++) {
                g.draw(new Arc2D.Float(x0, x0, d, d, i * 15f, 8.2f, Arc2D.OPEN));
            }
        }
        g.setColor(c);
        g.setStroke(new BasicStroke(1.5f * K, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < s.glyphs; i++) {
            double a = (i + 0.5) * 2 * Math.PI / s.glyphs;
            double gx = Math.cos(a) * 0.74, gy = Math.sin(a) * 0.74;
            for (int k = 0; k < 2; k++) {
                int ax = rnd.nextInt(3) - 1, ay = rnd.nextInt(3) - 1;
                int bx = rnd.nextInt(3) - 1, by = rnd.nextInt(3) - 1;
                g.draw(new Line2D.Float(px(gx + ax * 0.035), px(gy + ay * 0.035),
                        px(gx + bx * 0.035), px(gy + by * 0.035)));
            }
        }
        strokeCircle(g, 0.63, p, 2.0f);
        g.dispose();
        inkWrap(im, INK);
        return im;
    }

    static BufferedImage drawMiddle(Spec s) {
        BufferedImage im = hiCanvas();
        Graphics2D g = setupHi(im);
        Color p = new Color(s.primary), c = new Color(s.core), e = new Color(s.edge);
        int n = Math.abs(s.sides);
        g.setStroke(new BasicStroke(2.3f * K, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (s.sides < 0) {
            Path2D path = new Path2D.Float();
            for (int step : new int[]{0, 2, 4, 0, 1, 3, 5, 1}) {
                // Two interlocking triangles / star polygon.
            }
            for (int off = 0; off < 2; off++) {
                Polygon poly = new Polygon();
                for (int i = 0; i < n / 2; i++) {
                    double a = (off + i * 2) * 2 * Math.PI / n - Math.PI / 2;
                    poly.addPoint(Math.round(px(Math.cos(a) * 0.60)), Math.round(px(Math.sin(a) * 0.60)));
                }
                g.setColor(off == 0 ? c : p);
                g.drawPolygon(poly);
            }
        } else {
            Polygon poly = new Polygon();
            for (int i = 0; i < n; i++) {
                double a = i * 2 * Math.PI / n - Math.PI / 8;
                poly.addPoint(Math.round(px(Math.cos(a) * 0.60)), Math.round(px(Math.sin(a) * 0.60)));
            }
            g.setColor(c);
            g.drawPolygon(poly);
            Polygon inner = new Polygon();
            for (int i = 0; i < n; i++) {
                double a = i * 2 * Math.PI / n;
                inner.addPoint(Math.round(px(Math.cos(a) * 0.45)), Math.round(px(Math.sin(a) * 0.45)));
            }
            g.setColor(p);
            g.drawPolygon(inner);
        }
        strokeCircle(g, 0.36, e, 1.5f);
        g.dispose();
        inkWrap(im, INK);
        return im;
    }

    static BufferedImage drawEmblem(Spec s) {
        BufferedImage im = hiCanvas();
        Graphics2D g = setupHi(im);
        Color p = new Color(s.primary), c = new Color(s.core), e = new Color(s.edge);
        g.setStroke(new BasicStroke(3.4f * K, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (s.emblem) {
            case "falcon" -> {
                // Twin swept falcon wings & central aerodynamic chevron.
                for (int side : new int[]{-1, 1}) {
                    Path2D wing = new Path2D.Float();
                    wing.moveTo(px(0), px(0.15));
                    wing.lineTo(px(side * 0.42), px(-0.18));
                    wing.lineTo(px(side * 0.30), px(0.08));
                    wing.lineTo(px(side * 0.14), px(0.28));
                    wing.closePath();
                    g.setColor(p);
                    g.fill(wing);
                    g.setColor(c);
                    g.draw(wing);
                }
                Path2D tip = new Path2D.Float();
                tip.moveTo(px(0), px(-0.44));
                tip.lineTo(px(0.16), px(0.10));
                tip.lineTo(px(0), px(-0.02));
                tip.lineTo(px(-0.16), px(0.10));
                tip.closePath();
                g.setColor(c);
                g.fill(tip);
                g.setColor(INK);
                g.draw(tip);
            }
            case "warp" -> {
                // Spatial warp diamond bisected by an instant vector line.
                Polygon dia = new Polygon();
                dia.addPoint(Math.round(px(0)), Math.round(px(-0.42)));
                dia.addPoint(Math.round(px(0.32)), Math.round(px(0)));
                dia.addPoint(Math.round(px(0)), Math.round(px(0.42)));
                dia.addPoint(Math.round(px(-0.32)), Math.round(px(0)));
                g.setColor(e);
                g.fillPolygon(dia);
                g.setColor(p);
                g.drawPolygon(dia);
                g.setColor(c);
                g.setStroke(new BasicStroke(4.0f * K, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Float(px(-0.38), px(0.24), px(0.38), px(-0.24)));
                g.fill(new Ellipse2D.Float(px(0.28), px(-0.34), 14 * K, 14 * K));
            }
            case "gauntlet" -> {
                // Chunky geometric armored fist crest.
                Path2D fist = new Path2D.Float();
                fist.moveTo(px(-0.28), px(-0.28));
                fist.lineTo(px(0.28), px(-0.28));
                fist.lineTo(px(0.32), px(0.10));
                fist.lineTo(px(0.16), px(0.38));
                fist.lineTo(px(-0.16), px(0.38));
                fist.lineTo(px(-0.32), px(0.10));
                fist.closePath();
                g.setColor(p);
                g.fill(fist);
                g.setColor(c);
                g.draw(fist);
                for (double kx : new double[]{-0.16, 0.0, 0.16}) {
                    g.setColor(new Color(0xF4D03F));
                    g.fill(new Rectangle2D.Float(px(kx - 0.05), px(-0.22), px(0.10) - px(0), px(0.14) - px(0)));
                }
            }
            case "blades" -> {
                // Crossed Maguilty teal blades + magenta link diamond at center.
                for (int side : new int[]{-1, 1}) {
                    Path2D blade = new Path2D.Float();
                    blade.moveTo(px(side * -0.34), px(0.34));
                    blade.lineTo(px(side * 0.36), px(-0.36));
                    blade.lineTo(px(side * 0.24), px(-0.14));
                    blade.lineTo(px(side * -0.22), px(0.38));
                    blade.closePath();
                    g.setColor(p);
                    g.fill(blade);
                    g.setColor(c);
                    g.draw(blade);
                }
                Polygon heart = new Polygon();
                heart.addPoint(Math.round(px(0)), Math.round(px(-0.14)));
                heart.addPoint(Math.round(px(0.14)), Math.round(px(0)));
                heart.addPoint(Math.round(px(0)), Math.round(px(0.18)));
                heart.addPoint(Math.round(px(-0.14)), Math.round(px(0)));
                g.setColor(e);
                g.fillPolygon(heart);
                g.setColor(c);
                g.drawPolygon(heart);
            }
        }
        g.dispose();
        inkWrap(im, INK);
        return im;
    }

    static void writeCircles() throws IOException {
        Files.createDirectories(CIRCLES);
        writeSvg("high_speed", "#2ecc71", "#e8fff8", 8, "falcon");
        writeSvg("teleport", "#3498db", "#ebf5fb", 6, "warp");
        writeSvg("titan", "#d35400", "#fef9e7", 8, "gauntlet");
        writeSvg("sensory_link", "#16a085", "#8e44ad", 6, "blades");
    }

    static void writeSvg(String id, String prim, String sec, int lobes, String emblem) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"240\" height=\"240\" viewBox=\"0 0 240 240\">")
          .append("<g fill=\"none\" stroke-linejoin=\"round\" stroke-linecap=\"round\">\n");
        sb.append(String.format("<circle cx=\"120\" cy=\"120\" r=\"102\" stroke=\"%s\" stroke-width=\"3.2\"/>\n", prim));
        sb.append(String.format("<circle cx=\"120\" cy=\"120\" r=\"72\" stroke=\"%s\" stroke-width=\"1.8\"/>\n", sec));
        for (int i = 0; i < lobes; i++) {
            double deg = i * 360.0 / lobes;
            String col = (i % 2 == 0) ? prim : sec;
            sb.append(String.format("<g transform=\"rotate(%.1f 120 120)\">\n", deg));
            sb.append(String.format("<path d=\"M125,24 A96,96 0 0 1 205,92\" stroke=\"%s\" stroke-width=\"2.8\"/>\n", prim));
            switch (emblem) {
                case "falcon" -> sb.append(String.format("<path d=\"M120,44 L132,76 L120,68 L108,76 Z\" stroke=\"%s\" stroke-width=\"2.2\"/>\n", col));
                case "warp" -> sb.append(String.format("<polygon points=\"120,44 132,68 120,92 108,68\" stroke=\"%s\" stroke-width=\"2.0\"/>\n", col));
                case "gauntlet" -> sb.append(String.format("<rect x=\"111\" y=\"48\" width=\"18\" height=\"22\" stroke=\"%s\" stroke-width=\"2.4\"/>\n", col));
                case "blades" -> sb.append(String.format("<path d=\"M112,50 L120,38 L128,50 L120,86 Z\" stroke=\"%s\" stroke-width=\"2.0\"/>\n", col));
            }
            sb.append(String.format("<circle cx=\"120\" cy=\"28\" r=\"3.0\" fill=\"%s\"/>\n", sec));
            sb.append("</g>\n");
        }
        sb.append("</g></svg>\n");
        Files.writeString(CIRCLES.resolve(id + ".svg"), sb.toString());
    }

    static void writeGuiStrips() throws IOException {
        Path guiDir = ASSETS.resolve("textures/gui");
        Files.createDirectories(guiDir);
        Color ink = new Color(0x1e1828), robe = new Color(0x2d3247), light = new Color(0xf4f7fb);
        Color[] cols = { new Color(0x2ECC71), new Color(0x3498DB), new Color(0xD35400), new Color(0x16A085) };
        for (int n = 0; n < MISC_SCHOOLS.length; n++) {
            BufferedImage sheet = new BufferedImage(144, 34, BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = sheet.createGraphics();
            Color col = cols[n];
            Color core = new Color(MISC_SCHOOLS[n].core);
            for (int beat = 0; beat < 3; beat++) {
                BufferedImage im = new BufferedImage(48, 34, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = im.createGraphics();
                g.setColor(new Color(0x17121f));
                g.fillRoundRect(0, 0, 48, 34, 4, 4);
                g.setColor(ink);
                g.drawRect(0, 0, 47, 33);
                g.setColor(new Color(0x222638));
                g.fillRect(2, 26, 44, 6);
                // Caster silhouette
                g.setColor(robe);
                g.fillRect(8, 15, 6, 11);
                g.fillOval(8, 9, 6, 6);
                g.setColor(ink);
                g.drawRect(8, 15, 6, 11);
                g.drawLine(12, 18, 16, 19 - beat);
                switch (n) {
                    case 0 -> { // High Speed: mint-green speed chevrons
                        g.setColor(col);
                        for (int k = 0; k <= beat; k++) g.drawPolyline(new int[]{18 + k * 7, 24 + k * 7, 18 + k * 7}, new int[]{11, 17, 23}, 3);
                        g.setColor(core);
                        if (beat >= 1) g.drawLine(16, 17, 34 + beat * 4, 17);
                    }
                    case 1 -> { // Teleport: azure warp rings & blink beam
                        g.setColor(col);
                        g.drawOval(16, 11, 7, 13);
                        if (beat >= 1) {
                            g.setColor(core);
                            g.drawLine(20, 17, 36, 17);
                            g.setColor(col);
                            g.drawOval(33, 11, 7, 13);
                        }
                    }
                    case 2 -> { // Titan: oversized amber fist & shockwave
                        g.setColor(col);
                        int fw = 6 + beat * 4;
                        g.fillRect(20, 12 - beat, fw, 7 + beat * 2);
                        g.setColor(core);
                        g.drawRect(20, 12 - beat, fw, 7 + beat * 2);
                        if (beat == 2) g.drawOval(22, 23, 18, 5);
                    }
                    case 3 -> { // Sensory Link: teal & yellow angled Maguilty blades
                        g.setColor(col);
                        for (int k = 0; k < 2 + beat; k++) g.drawLine(20 + k * 5, 22, 27 + k * 5, 9);
                        g.setColor(beat == 2 ? new Color(0xFFF176) : light);
                        if (beat >= 1) g.drawOval(24, 12, 14, 10);
                    }
                }
                g.dispose();
                sg.drawImage(im, beat * 48, 0, null);
            }
            sg.dispose();
            ImageIO.write(sheet, "png", guiDir.resolve(MISC_SCHOOLS[n].id + ".png").toFile());
        }
    }
}
