import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

/** Draws the gem of the balance and the Wayfarer's Lacrima: {@code java tools/art/gems/MakeGems.java}. */
public class MakeGems {
    static final Path OUT = Path.of("common/src/main/resources/assets/arcaneguilds/textures");
    static final int INK = 0xff1a1526;

    public static void main(String[] a) throws Exception {
        save(gem(), "gui/gem.png");
        save(lacrima(), "item/wayfarers_lacrima.png");
    }

    static void save(BufferedImage i, String to) throws Exception {
        Files.createDirectories(OUT.resolve(to).getParent());
        ImageIO.write(i, "png", OUT.resolve(to).toFile());
    }

    /** A cut stone seen from the front: flat top, facets, one bright corner. */
    static BufferedImage gem() {
        var img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int[] c = {0xffe6fbff, 0xff7fd8f0, 0xff43a9d6, 0xff2b74ad, 0xff205487};
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double u = Math.abs(x - 7.5), v = y - 2;
            if (v < 0 || y > 14) continue;
            double half = v < 4 ? 3.8 + v * .7 : 6.5 - (v - 4) * .8;
            if (u > half) continue;
            int s;
            if (v < 1) s = 1;
            else if (v < 4) s = u < 2.6 ? 0 : x < 8 ? 1 : 2;
            else s = u < 2.6 - (v - 4) * .3 ? 1 : x < 8 ? 2 : 3;
            if (v >= 4 && x >= 8 && u > half - 1.4) s = 4;
            img.setRGB(x, y, c[s]);
        }
        img.setRGB(5, 4, 0xffffffff);
        return ink(img);
    }

    /** A teardrop crystal with a light in it, held by a brass travelling case with a ring on top. */
    static BufferedImage lacrima() {
        var img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        int[] glass = {0xfff2feff, 0xffb4f0f6, 0xff6fd0e4, 0xff3f9fca, 0xff2d6ca4};
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            double u = x - 15.5, v = y - 18.5;
            double r = 7.6, half = v >= 0 ? Math.sqrt(Math.max(0, r * r - v * v)) : r * Math.pow(Math.max(0, 1 + v / 13.5), .72);
            if (Math.abs(u) > half || v < -13 || v > r) continue;
            double light = Math.hypot(u + .5, v - .5), side = (u * .8 + v * .5) / r;
            int s = light < 2.1 ? 0 : light < 3.8 ? 1 : side > .62 ? 4 : side > .15 ? 3 : 2;
            if (u < -2.5 && u > -5 && v > -4.5 && v < 1.5) s = 1;
            img.setRGB(x, y, glass[s]);
        }
        // the case: a cup under the drop, two arms and a ring
        int[] brass = {0xffffe39a, 0xffe0ac46, 0xffb27a2c, 0xff7d501f};
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            double u = x - 15.5, v = y - 18.5, d = Math.hypot(u, v);
            boolean cup = d > 6.6 && d < 9.3 && v > 2.4, arm = Math.abs(d - 8.6) < 1.05 && v > -5 && v <= 2.4 && Math.abs(u) > 4;
            boolean ring = Math.abs(Math.hypot(u, y - 4.5) - 2.6) < .95, foot = Math.abs(u) < 3.6 && y >= 27 && y <= 28;
            if (!cup && !arm && !ring && !foot) continue;
            double shade = (u + v) / 9;
            img.setRGB(x, y, brass[u < -2 && shade < .1 ? 0 : shade < .45 ? 1 : shade < .95 ? 2 : 3]);
        }
        return ink(img);
    }

    static BufferedImage ink(BufferedImage in) {
        int w = in.getWidth(), h = in.getHeight();
        var out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = in.getRGB(x, y);
            if (c >>> 24 == 0) for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = x + d[0], ny = y + d[1];
                if (nx >= 0 && ny >= 0 && nx < w && ny < h && in.getRGB(nx, ny) >>> 24 != 0) c = INK;
            }
            out.setRGB(x, y, c);
        }
        return out;
    }
}
