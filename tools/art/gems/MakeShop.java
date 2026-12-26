import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Paints the gem shop's pictures: the crystal cave on top, a scene for each section and the big gem of the balance.
 * Two picture dots to one GUI dot, flat colours and ink lines. {@code java tools/art/gems/MakeShop.java}
 */
public class MakeShop {
    static final Path GUI = Path.of("common/src/main/resources/assets/arcaneguilds/textures/gui");
    static final int INK = 0x16121f;
    static Graphics2D g;
    static BufferedImage img;

    public static void main(String[] a) throws Exception {
        Files.createDirectories(GUI.resolve("gem_shop"));
        gem();
        cave();
        festival();
        meadow();
        road();
        hall();
    }

    // ---- brushes

    static void start(int w, int h) {
        img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        g = img.createGraphics();
    }

    static void save(String to) throws Exception {
        g.dispose();
        ImageIO.write(img, "png", GUI.resolve(to).toFile());
    }

    static void bands(int y0, int y1, int... c) {
        for (int i = 0; i < c.length; i++) rect(c[i], 0, y0 + (y1 - y0) * i / c.length, img.getWidth(), (y1 - y0) / c.length + 2);
    }

    static void rect(int c, int x, int y, int w, int h) {
        g.setColor(new Color(c));
        g.fillRect(x, y, w, h);
    }

    static void box(int c, int x, int y, int w, int h) {
        rect(INK, x - 2, y - 2, w + 4, h + 4);
        rect(c, x, y, w, h);
    }

    static Polygon shape(double... p) {
        var s = new Polygon();
        for (int i = 0; i < p.length; i += 2) s.addPoint((int) Math.round(p[i]), (int) Math.round(p[i + 1]));
        return s;
    }

    static void poly(int c, double... p) {
        g.setColor(new Color(c));
        g.fillPolygon(shape(p));
    }

    static void ink(double... p) {
        g.setColor(new Color(INK));
        g.setStroke(new BasicStroke(2));
        g.drawPolygon(shape(p));
    }

    static void ball(int c, int x, int y, int r) {
        g.setColor(new Color(c));
        g.fillOval(x - r, y - r, 2 * r, 2 * r);
    }

    static void glow(int c, int x, int y, int r, int strength) {
        for (int i = 4; i > 0; i--) {
            g.setColor(new Color(c >> 16 & 255, c >> 8 & 255, c & 255, strength));
            g.fillOval(x - r * i / 4, y - r * i / 4, r * i / 2, r * i / 2);
        }
    }

    static void star(int c, int x, int y, int r) {
        g.setColor(new Color(c));
        g.fillRect(x - r, y, 2 * r + 1, 1);
        g.fillRect(x, y - r, 1, 2 * r + 1);
        g.fillRect(x - 1, y - 1, 3, 3);
    }

    /** A hill line: filled below a slow wave. */
    static void hills(int c, int edge, double y, double high, double long_, double from) {
        for (int x = 0; x < img.getWidth(); x++) {
            int top = (int) (y - high * Math.sin(x / long_ + from) - high * .4 * Math.sin(x / long_ * 2.3 + from * 2));
            rect(c, x, top, 1, img.getHeight());
            rect(edge, x, top, 1, 3);
        }
    }

    static final int[] BLUE = {0xd8fbff, 0x8fe6f7, 0x49b4e0, 0x2a78b8}, PINK = {0xffe4fb, 0xf0a6ee, 0xb866d2, 0x74379e}, GREEN = {0xe0fff0, 0x92f0c6, 0x40bb95, 0x237a70};

    /** One pointed crystal standing at x, y and leaning. */
    static void crystal(int[] c, double x, double y, double w, double h, double lean) {
        double tx = x + lean, ty = y - h, k = h * .28, mx = lean * .72;
        poly(c[1], x - w, y, x - w + mx, y - h + k, tx, ty, x + mx - w * .15, y - h + k * 1.35, x - w * .15, y);
        poly(c[2], x - w * .15, y, x - w * .15 + mx, y - h + k * 1.35, x + w * .55 + mx, y - h + k * 1.2, x + w * .55, y);
        poly(c[3], x + w * .55, y, x + w * .55 + mx, y - h + k * 1.2, x + w + mx, y - h + k, x + w, y);
        poly(c[0], tx, ty, x + mx - w * .15, y - h + k * 1.35, x + w * .55 + mx, y - h + k * 1.2);
        poly(c[2], tx, ty, x + w * .55 + mx, y - h + k * 1.2, x + w + mx, y - h + k);
        poly(c[0], x - w * .75, y - 4, x - w * .75 + mx * .9, y - h + k + 5, x - w * .55 + mx * .9, y - h + k + 5, x - w * .55, y - 4);
        ink(x - w, y, x - w + mx, y - h + k, tx, ty, x + w + mx, y - h + k, x + w, y);
    }

    static void picture(String file, int x, int y, int size) throws Exception {
        g.drawImage(ImageIO.read(GUI.resolve(file).toFile()), x, y, size, size, null);
    }

    // ---- pictures

    static void gem() throws Exception {
        start(48, 48);
        double[] all = {13, 6, 35, 6, 45, 18, 24, 44, 3, 18};
        poly(0x2b74ad, all);
        poly(0xb8f3ff, 13, 6, 18, 18, 3, 18);
        poly(0xe8fdff, 13, 6, 24, 6, 18, 18);
        poly(0x8fe3f7, 24, 6, 30, 18, 18, 18);
        poly(0xc6f6ff, 24, 6, 35, 6, 30, 18);
        poly(0x5cbfe6, 35, 6, 45, 18, 30, 18);
        poly(0x6fd3f0, 3, 18, 18, 18, 24, 44);
        poly(0x47a9da, 18, 18, 30, 18, 24, 44);
        poly(0x2b74ad, 30, 18, 45, 18, 24, 44);
        poly(0x9fe9fa, 18, 18, 22, 18, 23, 38);
        g.setColor(new Color(0x2a6f9f));
        g.setStroke(new BasicStroke(1));
        g.drawLine(3, 18, 45, 18);
        g.setStroke(new BasicStroke(3));
        g.setColor(new Color(INK));
        g.drawPolygon(shape(all));
        star(0xffffff, 14, 13, 4);
        save("gem_large.png");
    }

    static void cave() throws Exception {
        int w = 680, h = 88;
        start(w, h);
        var r = new Random(7);
        bands(0, h, 0x101a3a, 0x13234a, 0x172e5c, 0x1b396c, 0x20477c);
        for (int[] at : new int[][]{{70, 80, 150}, {610, 80, 150}, {340, 96, 190}}) glow(0x4fd0ff, at[0], at[1], at[2], 14);
        for (int i = 0; i < 26; i++) {        // rock teeth from the roof
            int x = i * 28 + r.nextInt(14) - 8, d = 8 + r.nextInt(12) + Math.abs(i - 13);
            poly(0x0c1230, x - 14, 0, x + 14, 0, x + r.nextInt(8) - 4, d);
        }
        for (int i = 0; i < 46; i++) star(i % 3 == 0 ? 0xffffff : 0x9fe9fa, r.nextInt(w), 14 + r.nextInt(62), i % 5 == 0 ? 3 : 1);
        hills(0x0d1534, 0x24457a, 80, 5, 48, 1);
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1, x = side == 0 ? 0 : w;
            crystal(PINK, x + s * 112, 90, 11, 38, s * 12);
            crystal(BLUE, x + s * 88, 92, 14, 58, s * 9);
            crystal(GREEN, x + s * 10, 92, 14, 52, -s * 5);
            crystal(BLUE, x + s * 60, 92, 18, 82, s * 2);
            crystal(PINK, x + s * 34, 92, 15, 64, -s * 7);
            crystal(GREEN, x + s * 134, 92, 8, 22, s * 8);
        }
        for (int i = 0; i < 9; i++) crystal(i % 3 == 0 ? PINK : i % 3 == 1 ? BLUE : GREEN, 190 + i * 38 + r.nextInt(12), 92, 5 + r.nextInt(3), 13 + r.nextInt(9), r.nextInt(9) - 4);
        save("gem_shop/header.png");
    }

    static void house(int x, int w, int top, int wall, int roof, int lit) {
        box(wall, x, top, w, 80);
        poly(roof, x - 6, top, x + w + 6, top, x + w - 8, top - 18, x + 8, top - 18);
        ink(x - 6, top, x + w + 6, top, x + w - 8, top - 18, x + 8, top - 18);
        rect(0x5a3524, x, top + 1, w, 3);
        rect(0x5a3524, x + w / 2 - 1, top, 3, 60);
        for (int i = 0; i < 2; i++) box(lit, x + 7 + i * (w / 2), top + 10, 9, 12);
    }

    static void burst(int c, int x, int y, int r) {
        glow(c, x, y, r + 8, 22);
        g.setStroke(new BasicStroke(2));
        for (int i = 0; i < 12; i++) {
            double t = i * Math.PI / 6;
            g.setColor(new Color(c));
            g.drawLine((int) (x + Math.cos(t) * r * .35), (int) (y + Math.sin(t) * r * .35), (int) (x + Math.cos(t) * r * .8), (int) (y + Math.sin(t) * r * .8));
            ball(0xffffff, (int) (x + Math.cos(t) * r), (int) (y + Math.sin(t) * r), 1);
        }
    }

    static void festival() throws Exception {
        int w = 640, h = 72;
        start(w, h);
        bands(0, h, 0x2a1d52, 0x47286a, 0x743a78, 0xa94e74, 0xdf7663, 0xf5a65a);
        var r = new Random(3);
        for (int i = 0; i < 26; i++) star(0xffe9c9, r.nextInt(w), r.nextInt(24), 1);
        burst(0xffd668, 236, 20, 15);
        burst(0x7fe6ff, 392, 17, 13);
        burst(0xff8fb8, 560, 19, 15);
        int[] walls = {0xe9d3a6, 0xdcb98a, 0xf0dfc0, 0xcfa679}, roofs = {0xa8423a, 0x3f6d8f, 0x7a4a8a, 0xb8683a};
        for (int i = 0, x = -10; x < w; i++) {
            int wide = 46 + r.nextInt(16);
            house(x, wide, 46 + r.nextInt(8), walls[i % 4], roofs[(i * 3 + 1) % 4], 0xffe27a);
            x += wide + 8 + r.nextInt(8);
        }
        int[] lamps = {0xff6a4d, 0xffd34f, 0x67d8a0, 0x6fc3ff};
        for (int s = 0; s < 4; s++) {
            int x0 = s * 160, px = x0, py = 30;
            for (int i = 0; i <= 160; i += 4) {
                int x = x0 + i, y = 30 + (int) (16 * Math.sin(i * Math.PI / 160));
                g.setColor(new Color(INK));
                g.setStroke(new BasicStroke(2));
                g.drawLine(px, py, x, y);
                px = x;
                py = y;
            }
            for (int i = 20; i < 160; i += 30) {
                int x = x0 + i, y = 36 + (int) (16 * Math.sin(i * Math.PI / 160));
                glow(0xffd98a, x, y + 2, 14, 24);
                ball(INK, x, y + 2, 7);
                ball(lamps[(i / 30 + s) % 4], x, y + 2, 5);
                rect(0xfff4cf, x - 2, y - 1, 2, 3);
            }
        }
        save("gem_shop/everyone.png");
    }

    static void tree(int x, int y, int r) {
        box(0x6d4429, x - 2, y - 10, 5, 12);
        ball(INK, x, y - 14 - r / 2, r + 2);
        ball(0x3f9a55, x, y - 14 - r / 2, r);
        ball(0x66c06a, x - r / 4, y - 16 - r / 2 - r / 5, r * 3 / 5);
    }

    static void meadow() throws Exception {
        int w = 640, h = 72;
        start(w, h);
        bands(0, 50, 0x7cc9ef, 0x95d8f3, 0xb3e6f4, 0xd3f1ee);
        ball(0xfff3b8, 300, 16, 11);
        ball(0xffe27a, 300, 16, 8);
        for (int[] c : new int[][]{{190, 14}, {368, 10}, {500, 16}}) for (int i = 0; i < 4; i++) ball(0xffffff, c[0] + i * 9, c[1] + (i % 3 == 0 ? 3 : 0), 6);
        hills(0x79bd7a, 0x94d18c, 38, 6, 60, 1);
        hills(0x58a860, 0x7cc873, 50, 4, 85, 3);
        for (int[] t : new int[][]{{176, 50, 9}, {200, 52, 7}, {330, 48, 8}, {628, 50, 10}}) tree(t[0], t[1], t[2]);
        var r = new Random(5);
        int[] petals = {0xffffff, 0xffd34f, 0xff9fc4};
        for (int i = 0; i < 50; i++) {
            int x = r.nextInt(w), y = 58 + r.nextInt(13);
            rect(petals[i % 3], x - 1, y, 3, 1);
            rect(petals[i % 3], x, y - 1, 1, 3);
        }
        String[] who = {"cat", "sprout", "rabbit", "fox", "drake", "snail"};
        for (int i = 0; i < who.length; i++) picture("pet/" + who[i] + ".png", 214 + i * 68 + (i > 1 ? 10 : 0), 24 - i % 2 * 3, 48);
        save("gem_shop/pets.png");
    }

    static void road() throws Exception {
        int w = 640, h = 72;
        start(w, h);
        bands(0, 56, 0x17264f, 0x1f3a6c, 0x2b5488, 0x3f77a4, 0x6aa5bd);
        var r = new Random(11);
        for (int i = 0; i < 60; i++) star(0xe8f6ff, r.nextInt(w), r.nextInt(34), i % 9 == 0 ? 2 : 0);
        glow(0xfff3c4, 262, 18, 26, 22);
        ball(0xfff6d2, 262, 18, 10);
        ball(0x1f3a6c, 267, 15, 8);
        for (int i = 0; i < 9; i++) {
            int x = 180 + i * 58, y = 14 + i * 7 % 12;
            poly(0x34567c, x - 44, 60, x, y, x + 44, 60);
            poly(0xdff0f7, x - 9, y + 11, x, y, x + 9, y + 11, x + 3, y + 8, x - 2, y + 13);
        }
        hills(0x2f6b5a, 0x458d6c, 48, 5, 66, 2);
        hills(0x24564c, 0x37775f, 60, 3, 90, 4);
        poly(0xc9a56c, 250, 74, 330, 74, 420, 58, 470, 55, 462, 52, 408, 54);
        poly(0xe2c48c, 268, 74, 300, 74, 410, 57, 460, 54, 455, 53, 405, 55);
        house(476, 44, 34, 0xe9d3a6, 0xa8423a, 0xffe27a);
        glow(0xffe27a, 498, 48, 34, 16);
        box(0x5a3524, 508, 8, 7, 12);
        for (int i = 0; i < 3; i++) ball(0xc8d6df, 514 + i * 6, 4 - i, 3);
        box(0x7a4f2c, 374, 30, 4, 34);
        poly(0xc58d4e, 352, 32, 396, 32, 404, 38, 396, 44, 352, 44);
        ink(352, 32, 396, 32, 404, 38, 396, 44, 352, 44);
        for (int i = 0; i < 3; i++) tree(560 + i * 30, 58 + i * 2, 9 + i);
        glow(0x8ff0ff, 320, 36, 30, 26);
        g.drawImage(ImageIO.read(GUI.resolveSibling("item/wayfarers_lacrima.png").toFile()), 300, 16, 40, 40, null);
        save("gem_shop/you.png");
    }

    static void banner(int x, int c, int light) {
        double[] p = {x, 10, x + 34, 10, x + 34, 50, x + 17, 60, x, 50};
        poly(c, p);
        poly(light, x + 4, 10, x + 9, 10, x + 9, 53, x + 4, 50);
        ink(p);
        poly(0xffe39a, x + 17, 20, x + 26, 30, x + 17, 44, x + 8, 30);
        poly(0xc98a34, x + 17, 20, x + 26, 30, x + 17, 44);
        ink(x + 17, 20, x + 26, 30, x + 17, 44, x + 8, 30);
        rect(INK, x - 4, 6, 42, 5);
        rect(0xe0ac46, x - 2, 7, 38, 2);
    }

    static void hall() throws Exception {
        int w = 640, h = 72;
        start(w, h);
        rect(0x6d4630, 0, 0, w, h);
        for (int x = 0; x < w; x += 32) {
            rect(x / 32 % 2 == 0 ? 0x7a5036 : 0x72492f, x, 0, 30, h);
            rect(0x4c2f20, x + 30, 0, 2, h);
        }
        box(0x3a2418, 0, 0, w, 6);
        for (int x = 160; x < w; x += 156) {
            box(0x4c2f20, x, 0, 12, 60);
            rect(0x6a4530, x + 2, 0, 3, 60);
            glow(0xffc864, x + 6, 26, 36, 22);
            box(0xe0ac46, x + 1, 28, 10, 5);
            poly(0xff9a3c, x + 1, 27, x + 11, 27, x + 6, 13);
            poly(0xffe27a, x + 3, 27, x + 9, 27, x + 6, 19);
        }
        banner(200, 0xa8323a, 0xcf5550);
        banner(260, 0x2f5f9c, 0x4f86c6);
        box(0x9cd8f0, 345, 12, 50, 38);
        poly(0xd6f3fb, 347, 48, 347, 30, 368, 14, 384, 14);
        rect(INK, 369, 12, 3, 38);
        rect(INK, 345, 30, 50, 3);
        banner(415, 0x3c7d4f, 0x5cab6c);
        box(0x7a4a2c, 508, 32, 38, 34);
        box(0x3a2418, 514, 26, 26, 7);
        ball(INK, 527, 49, 11);
        ball(0xe0ac46, 527, 49, 9);
        ball(0x2b1a12, 527, 49, 4);
        int[] notes = {0xffe39a, 0x8fe6f7, 0xf0a6ee};
        for (int i = 0; i < 3; i++) {
            int x = 556 + i * 24, y = 34 - i * 7 % 12;
            ball(notes[i], x, y, 4);
            rect(notes[i], x + 2, y - 14, 2, 14);
            rect(notes[i], x + 2, y - 14, 7, 3);
        }
        rect(0x3a2418, 0, 66, w, 6);
        rect(0x9a6a44, 0, 66, w, 2);
        save("gem_shop/guild.png");
    }
}
