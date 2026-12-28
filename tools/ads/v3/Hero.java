import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Our own hero, an ember mage: ash-brown hair with copper tips, a long teal travelling coat, a satchel strap. Hero pack-folder preview.png */
public class Hero {
    static final BufferedImage im = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
    // ramps, dark to light: shadows lean cool, lights lean warm, the way a person paints them
    static final int[] SKIN = {0xA9684F, 0xC98663, 0xE3A67E, 0xF0BE97, 0xF9D2AE}, HAIR = {0x33211F, 0x4A2F28, 0x664234, 0x855841, 0xA87350}, TIP = {0xA8432A, 0xD2662F, 0xEE8E3F, 0xF9B45A},
            COAT = {0x11333D, 0x18464F, 0x215C63, 0x2E7576, 0x43908A}, TRIM = {0x8A5A22, 0xBF8430, 0xE5B04A, 0xF8D67F}, SHIRT = {0xA89F92, 0xCBC3B2, 0xE6DFCE, 0xF7F2E4},
            PANT = {0x241F2B, 0x322B3A, 0x41394A, 0x544A5C}, BOOT = {0x33201A, 0x4B3024, 0x654330, 0x83593D}, STRAP = {0x4E2D1D, 0x734428, 0x996038};

    static void p(int x, int y, int c) { im.setRGB(x, y, 0xFF000000 | c); }
    static int at(int[] r, double v) { return r[(int) Math.max(0, Math.min(r.length - 1, Math.round(v)))]; }

    /** One face of a box: light from above and a little from the left, darker toward the edges. */
    static void face(int x, int y, int w, int h, int[] r, double base, double fall) {
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
            double v = base - fall * j / Math.max(1, h - 1);
            if (i == 0 || i == w - 1) v -= .7;
            if (i == 1 && w > 4) v += .35;
            p(x + i, y + j, at(r, v));
        }
    }

    /** A limb: right side, front, left side, back, each with its own light. */
    static void limb(int x, int y, int w, int h, int[] r, double base, double fall) {
        double[] side = {-.5, 0, -.9, -.6};
        for (int k = 0; k < 4; k++) face(x + k * w, y, w, h, r, base + side[k], fall);
    }

    public static void main(String[] a) throws Exception {
        // ---- head
        face(8, 0, 8, 8, HAIR, 3, .6); face(16, 0, 8, 8, SKIN, 1, 0);
        face(0, 8, 8, 8, SKIN, 2.6, .9); face(16, 8, 8, 8, SKIN, 2.2, .9); face(24, 8, 8, 8, HAIR, 2.4, 1.6);
        for (int j = 0; j < 8; j++) for (int i = 0; i < 8; i++) p(8 + i, 8 + j, at(SKIN, 3.4 - (j > 5 ? .9 : 0) - (i == 0 || i == 7 ? .9 : 0) + (j == 4 && i > 1 && i < 6 ? .4 : 0)));
        for (int i = 0; i < 8; i++) { p(8 + i, 8, at(HAIR, 1)); p(8 + i, 9, at(HAIR, 1 + i % 2)); if (i != 3 && i != 4 && i != 5) p(8 + i, 10, at(HAIR, i % 3)); }
        p(11, 10, at(SKIN, 2)); p(12, 10, at(SKIN, 2)); p(13, 10, at(SKIN, 2));
        for (int s : new int[] {0, 1}) { int o = s == 0 ? 9 : 13; p(o, 11, HAIR[1]); p(o + 1, 11, HAIR[0]); }
        p(9, 12, 0xF7F3EA); p(10, 12, 0x2F6F5C); p(9, 13, 0xE4DDD2); p(10, 13, 0x52A884); p(14, 12, 0xF7F3EA); p(13, 12, 0x2F6F5C); p(14, 13, 0xE4DDD2); p(13, 13, 0x52A884);
        p(11, 13, at(SKIN, 4)); p(12, 13, at(SKIN, 3)); p(11, 14, at(SKIN, 1.6)); p(8, 14, 0xE59C7C); p(15, 14, 0xDD9070); p(11, 15, 0x8F4A3C); p(12, 15, 0xA35A48); p(13, 14, 0xC07A5E);   // a small, crooked smile and a scar
        for (int side : new int[] {0, 16}) { for (int i = 0; i < 8; i++) { int n = side == 0 ? new int[] {7, 7, 6, 5, 3, 3, 4, 3}[i] : new int[] {3, 4, 3, 3, 5, 6, 7, 7}[i]; for (int j = 0; j < n; j++) p(side + i, 8 + j, at(HAIR, 2.6 - j * .25 + (i + j) % 2 * .5 - (j == n - 1 ? 1 : 0))); } }
        p(4, 12, at(SKIN, 4)); p(19, 12, at(SKIN, 4)); p(4, 13, 0xF8D67F);   // an ear-ring
        // ---- hair layer: locks that sweep to one side, copper where the light catches the ends
        for (int j = 0; j < 8; j++) for (int i = 0; i < 8; i++) if (!(i == 0 && j == 0 || i == 7 && j == 0)) p(40 + i, j, at(HAIR, 2.2 + ((i * 2 + j) % 5 == 0 ? 1.5 : (i + j * 2) % 4 == 0 ? -1 : 0)));
        int[] front = {5, 4, 3, 2, 1, 2, 3, 4}, right = {6, 7, 5, 6, 4, 5, 6, 5}, left = {4, 5, 6, 4, 5, 6, 7, 6}, back = {7, 6, 8, 7, 5, 8, 6, 7};
        int[][] all = {right, front, left, back};
        for (int k = 0; k < 4; k++) for (int i = 0; i < 8; i++) for (int j = 0; j < all[k][i]; j++) {
            int n = all[k][i]; double v = 3.1 - j * .3 + (i % 3 == 0 ? .8 : i % 3 == 1 ? 0 : -.8);
            p(32 + k * 8 + i, 8 + j, j >= n - 1 && n > 2 ? at(TIP, 1 + i % 2) : j == n - 2 && n > 4 && i % 2 == 0 ? at(TIP, 0) : at(HAIR, v));
        }
        // ---- body: open coat, laced shirt, strap across the chest
        face(20, 16, 8, 4, COAT, 3, .3); face(28, 16, 8, 4, PANT, 1, 0);
        face(16, 20, 4, 12, COAT, 2.2, 1.2); face(28, 20, 4, 12, COAT, 1.8, 1.2); face(32, 20, 8, 12, COAT, 2.8, 1.5); face(20, 20, 8, 12, COAT, 3, 1.2);
        for (int j = 0; j < 9; j++) for (int i = 22; i < 26; i++) p(i, 20 + j, at(SHIRT, 2.8 - j * .16 - (i == 22 ? 1 : i == 25 ? .6 : 0)));
        p(23, 20, at(SKIN, 3)); p(24, 20, at(SKIN, 2.6)); p(23, 21, at(SKIN, 2)); p(24, 22, 0x8B8172); p(23, 23, 0x8B8172); p(24, 24, 0x8B8172);
        for (int j = 0; j < 12; j++) { p(21, 20 + j, at(TRIM, 2.4 - j * .12)); p(26, 20 + j, at(TRIM, 1.8 - j * .1)); }
        for (int k = 0; k < 8; k++) { p(20 + k, 21 + k, at(STRAP, 2 - k % 3 * .6)); if (k < 7) p(20 + k, 22 + k, STRAP[0]); p(39 - k, 21 + k, at(STRAP, 1.6 - k % 3 * .5)); }
        p(24, 25, at(TRIM, 3)); p(24, 26, at(TRIM, 1));
        for (int i = 16; i < 40; i++) { p(i, 29, at(STRAP, i % 4 == 0 ? 1 : 2)); p(i, 30, STRAP[0]); } p(23, 29, at(TRIM, 3)); p(24, 29, at(TRIM, 2)); p(23, 30, at(TRIM, 1)); p(24, 30, at(TRIM, 1));
        // a flame on the back of the coat
        String[] flame = {"...1....", "...11...", "..121...", ".12211..", ".123321.", ".123321.", "..1331.."};
        for (int j = 0; j < 7; j++) for (int i = 0; i < 8; i++) if (flame[j].charAt(i) != '.') p(32 + i, 22 + j, at(TIP, flame[j].charAt(i) - '0'));
        // coat collar, on the outer layer
        for (int i = 16; i < 40; i++) if (i < 22 || i > 25) { p(i, 36, at(COAT, 3.6 - (i % 4 == 0 ? .8 : 0))); p(i, 37, at(TRIM, i % 3 == 0 ? 1 : 2)); }
        for (int i = 20; i < 28; i++) if (i < 22 || i > 25) p(i, 38, at(COAT, 2));
        // ---- arms: sleeves with a rolled cuff, glove on the casting hand
        for (int[] o : new int[][] {{40, 16, 1}, {32, 48, 0}}) {
            int x = o[0], y = o[1]; face(x + 4, y, 4, 4, COAT, 3.3, .3); face(x + 8, y, 4, 4, o[2] == 1 ? BOOT : SKIN, 1.6, 0);
            limb(x, y + 4, 4, 8, COAT, 3, 1.4); limb(x, y + 11, 4, 5, o[2] == 1 ? BOOT : SKIN, o[2] == 1 ? 2 : 3.2, 1);
            for (int i = 0; i < 16; i++) { p(x + i, y + 10, at(TRIM, i % 4 == 1 ? 3 : i % 4 == 3 ? 1 : 2)); p(x + i, y + 11, at(SHIRT, 2.6 - (i % 4 == 3 ? 1 : 0))); }
            for (int j = 0; j < 3; j++) p(x + 5 + j % 2, y + 6 + j, at(COAT, 1));     // folds at the elbow
        }
        // ---- legs, with the coat's tails on the outer layer
        for (int[] o : new int[][] {{0, 16, 0, 32}, {16, 48, 0, 48}}) {
            int x = o[0], y = o[1]; face(x + 4, y, 4, 4, PANT, 2, 0); face(x + 8, y, 4, 4, BOOT, .6, 0);
            limb(x, y + 4, 4, 7, PANT, 2.7, 1); limb(x, y + 10, 4, 6, BOOT, 2.6, 1.3);
            for (int i = 0; i < 16; i++) p(x + i, y + 10, at(STRAP, 1 + i % 2)); p(x + 5, y + 7, PANT[3]); p(x + 6, y + 8, PANT[0]); p(x + 5, y + 12, at(TRIM, 2));
            for (int j = 4; j < 10; j++) for (int i = 0; i < 16; i++) { boolean gap = i >= 4 && i < 8 && (o[0] == 0 ? i >= 6 : i < 6); if (!gap) p(o[2] + i, o[3] + j, j == 9 ? at(TRIM, 1 + i % 2) : at(COAT, 2.7 - (j - 4) * .28 - (i % 4 == 3 ? .8 : 0))); }
        }
        Path pack = Path.of(a[0]);
        for (String k : new String[] {"wide", "slim"}) for (String n : "alex ari efe kai makena noor steve sunny zuri".split(" ")) { Path f = pack.resolve("assets/minecraft/textures/entity/player/" + k + "/" + n + ".png"); Files.createDirectories(f.getParent()); ImageIO.write(im, "png", f.toFile()); }
        ImageIO.write(im, "png", new File(a[1]));
    }
}
