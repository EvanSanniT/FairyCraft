package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.ElementFeel.Feel;
import com.arcaneguilds.magic.client.fx.ElementFeel.Sprite;
import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

import java.util.Map;

/**
 * What a show piece does while you wear it (Evan, Dec 24 2026: "add more items from the show and let them have random
 * and creative effects", "make the cosmetics go with the effects"). Each has an everyday effect that answers to what
 * the wearer is doing, and a trick with a random outcome. Looks only: nothing here touches a fight or a block.
 *
 * <p>Plain Java, so tests can draw it. Everything is placed in {@link Frame}: feet at the origin, Z the way the body
 * faces, in the camera's own space. Render thread only.
 */
public final class ShowPieceShapes {
    private ShowPieceShapes() {}

    /** Ticks a trick runs, and how long a footstep or a landing stays. */
    public static final int TRICK = 56, STEP = 50, LAND = 16;
    /** Feet kept per wearer. */
    public static final int STEPS = 10;

    /** How the wearer is doing this frame. Reused, so drawing allocates nothing. */
    public static final class Mood {
        public double age, moving, still, trick = -1, land = -1, drop;
        public int seed;
        public boolean raining, cold, wet, night, low, first;
        public int steps;
        /** Rows of x, y, z in the camera's space, then age. */
        public final double[] step = new double[STEPS * 4];
        public final int[] stepId = new int[STEPS];
    }

    private static final double TAU = Math.PI * 2;
    private static final double[] P = new double[3], Q = new double[3];

    private static double hash(long i, int salt) {
        return MoveShapes.hash(i, salt);
    }

    /** A random whole number below {@code n}, the same for everyone who sees this trick. */
    static int pick(Mood m, int salt, int n) {
        return Math.min(n - 1, (int) (hash(m.seed, salt) * n));
    }

    /** One of twenty Magic Power Finder tests hits the top of the scale, like Cana's did. */
    static int score(Mood m) {
        return hash(m.seed, 90) > .95 ? 9999 : 1 + (int) (Math.pow(hash(m.seed, 91), 2) * 9000);
    }

    static final int[] SPEEDS = {2, 18, 32, 64, 120};

    /** Draws everything {@code id} does this frame. */
    public static void draw(FxTarget out, Frame f, String id, Mood m) {
        double u = m.trick >= 0 && m.trick < TRICK ? m.trick / TRICK : -1;
        switch (id) {
            case "cape_natsu_cloak" -> natsu(out, f, m, u);
            case "cape_laxus_coat" -> laxus(out, f, m, u);
            case "cape_gildarts_cloak" -> gildarts(out, f, m, u);
            case "cape_mystogan_cloak" -> mystogan(out, f, m, u);
            case "outfit_zeref_robe" -> zeref(out, f, m, u);
            case "outfit_frosch_suit" -> frosch(out, f, m, u);
            case "acc_sound_pod" -> soundPod(out, f, m, u);
            case "acc_gale_glasses" -> glasses(out, f, m, u);
            case "acc_mavis_wings" -> mavis(out, f, m, u);
            case "acc_happy_bundle" -> happy(out, f, m, u);
            case "acc_rain_doll" -> rainDoll(out, f, m, u);
            case "acc_loke_shades" -> loke(out, f, m, u);
            case "acc_lucy_keys" -> lucy(out, f, m, u);
            case "acc_gray_necklace" -> gray(out, f, m, u);
            case "acc_mato_head" -> mato(out, f, m, u);
            default -> {}
        }
    }

    // ---- Sprites: digits are tones 1 to 5 of the palette they are drawn with ----

    private static final Sprite STEAM = ElementFeel.sprite("..4444..", ".455554.", "45555554", ".455554.", "..4334..");
    /** A small flame in few runs, for the many little fires that are on all the time; the big ones are Roar puffs. */
    private static final Sprite FLAME = ElementFeel.sprite("...2....", "..32..2.", "..332.3.", ".343332.", "23454332", "23455432", ".345543.", "..3443..");
    private static final Sprite PETAL = ElementFeel.sprite(".34.", "3454", "344.", ".3..");
    private static final Sprite NOTE = ElementFeel.sprite("..44", "..4.4", "..4..", "..4..", "444..", "444..");
    private static final Sprite NOTES = ElementFeel.sprite(".444444", ".4....4", ".4....4", ".4....4", "44...44", "44...44");
    private static final Sprite FLOWER = ElementFeel.sprite("..3.3..", ".34343.", "3445443", ".45554.", "3445443", ".34343.", "..3.3..");
    private static final Sprite FLY_OPEN = ElementFeel.sprite("44...44", "4541454", ".45154.", "..414..", ".44144.", ".4...4.");
    private static final Sprite FLY_SHUT = ElementFeel.sprite("..4.4..", "..414..", "..515..", "..414..", "..414..", "...1...");
    private static final Sprite FISH = ElementFeel.sprite("...3333...3", ".33444433.33", "31444444433", ".35555553.33", "...3333...3");
    private static final Sprite BONES = ElementFeel.sprite("444..4.4..4", "414444444.4", "4444444444.", "414444444.4", "444..4.4..4");
    private static final Sprite BOOT = ElementFeel.sprite("4444...", "2333...", "2333...", "233333.", "2333333", "1111111");
    private static final Sprite FROG = ElementFeel.sprite(".5..5..", "151151.", "4444444", "4111144", ".45554.", "44...44");
    private static final Sprite HEART = ElementFeel.sprite(".33.33.", "3543443", "3444443", ".34443.", "..343..", "...3...");
    private static final Sprite CONFETTI = ElementFeel.sprite("44", "43", "33");
    private static final Sprite CLOUD = ElementFeel.sprite("....3444.....", "..34555544...", ".345555554444", "3455555555554", "3344555554443", ".22333333322.");
    private static final Sprite SUN = ElementFeel.sprite("....4....", ".4.....4.", "...444...", "..45554..", "4.45554.4", "..45554..", "...444...", ".4.....4.", "....4....");
    private static final Sprite ZED = ElementFeel.sprite("4444", "..4.", ".4..", "4444");
    private static final Sprite WAVE = ElementFeel.sprite("4");
    private static final Sprite EX = ElementFeel.sprite("....", "4..4", ".44.", ".44.", "4..4");
    private static final Sprite[] DIGITS = {
            ElementFeel.sprite("444", "4.4", "4.4", "4.4", "444"), ElementFeel.sprite(".4.", "44.", ".4.", ".4.", "444"),
            ElementFeel.sprite("444", "..4", "444", "4..", "444"), ElementFeel.sprite("444", "..4", ".44", "..4", "444"),
            ElementFeel.sprite("4.4", "4.4", "444", "..4", "..4"), ElementFeel.sprite("444", "4..", "444", "..4", "444"),
            ElementFeel.sprite("444", "4..", "444", "4.4", "444"), ElementFeel.sprite("444", "..4", "..4", ".4.", ".4."),
            ElementFeel.sprite("444", "4.4", "444", "4.4", "444"), ElementFeel.sprite("444", "4.4", "444", "..4", "444")};

    private static final int[] WHITE = {0x8E94A0, 0xAEB4C0, 0xCDD2DC, 0xE6EAF1, 0xFFFFFF},
            FIRE = {0x7A1C10, 0xC93A14, 0xF26A1B, 0xFFB02E, 0xFFF1B0},
            GREY = {0x26242C, 0x3C3944, 0x5B5763, 0x7F7A88, 0xA39EAC}, GOLD = {0x8A5A12, 0xC58A1E, 0xF0B93A, 0xFFDC6B, 0xFFF7CC},
            BLUE = {0x1B2036, 0x2F69A8, 0x3F8FD8, 0x62B4F2, 0xD8F0FF}, PINK = {0x7A2147, 0xC84A80, 0xF07AA8, 0xFFA8C8, 0xFFE4F0},
            GREEN = {0x15301C, 0x2E7A3C, 0x4FA854, 0x7ED07A, 0xF2F7C8}, LEATHER = {0x2B1B12, 0x5A3A24, 0x7E5636, 0xA3754C, 0xC99A6C},
            STORM = {0x3C4454, 0x525C70, 0x6E7A90, 0x8E9AB0, 0xB4BFD2}, RED = {0x5E1420, 0xA82436, 0xE0415A, 0xFF6F84, 0xFFC4CC};
    private static final int[][] PARTY = {RED, GOLD, GREEN, BLUE, PINK, WHITE};

    private static void sprite(FxTarget out, Sprite s, int[] tones, double[] at, double size, double angle, double alpha) {
        if (alpha > .06) ElementFeel.billboard(out.translucent(), s, tones, at[0], at[1], at[2], size, angle, (float) Math.min(1, alpha));
    }

    private static void sprite(FxTarget out, Frame f, Sprite s, int[] tones, double x, double y, double z, double size, double angle, double alpha) {
        sprite(out, s, tones, f.at(x, y, z, P), size, angle, alpha);
    }

    private static void bit(FxTarget out, Frame f, Feel feel, int tint, double x, double y, double z, double size, double angle, double alpha, int i) {
        if (alpha <= .06) return;
        f.at(x, y, z, P);
        ElementFeel.bit(out, feel, tint, P[0], P[1], P[2], size, angle, (float) Math.min(1, alpha), i);
    }

    private static void flame(FxTarget out, Frame f, String element, int tint, double x, double y, double z, double size, double alpha, int i) {
        if (size < .04 || alpha <= .06) return;
        f.at(x, y, z, P);
        Step33Shapes.risingPuff(out, element, tint, i % 3 == 0, P[0], P[1], P[2], size, Math.PI, (float) Math.min(1, alpha));
    }

    /** Rises quickly, then fades over the last part of a life {@code t} from 0 to 1. */
    private static double fade(double t) {
        return t <= 0 || t >= 1 ? 0 : Math.min(1, t * 6) * Math.min(1, (1 - t) * 3);
    }

    // ---- Marks lying on the ground ----

    private static void corner(MeshFx.Sink sink, double x, double y, double z, int argb) {
        sink.vertex((float) x, (float) y, (float) z, argb, Materials.Tile.WHITE.u(.5f), Materials.Tile.WHITE.v(.5f), MeshFx.FULL_BRIGHT);
    }

    /** A strip on the ground between two world-aligned points, {@code w} wide. Drawn from above and below. */
    private static void strip(FxTarget out, double x0, double z0, double x1, double z1, double y, double w, int rgb, double alpha) {
        double dx = x1 - x0, dz = z1 - z0, l = Math.hypot(dx, dz);
        if (l < 1e-4 || alpha <= .06) return;
        double nx = -dz / l * w / 2, nz = dx / l * w / 2;
        int argb = Materials.argb((float) Math.min(1, alpha), rgb);
        var sink = out.translucent();
        corner(sink, x0 - nx, y, z0 - nz, argb);
        corner(sink, x0 + nx, y, z0 + nz, argb);
        corner(sink, x1 + nx, y, z1 + nz, argb);
        corner(sink, x1 - nx, y, z1 - nz, argb);
        corner(sink, x1 - nx, y, z1 - nz, argb);
        corner(sink, x1 + nx, y, z1 + nz, argb);
        corner(sink, x0 + nx, y, z0 + nz, argb);
        corner(sink, x0 - nx, y, z0 - nz, argb);
    }

    /** A flat ring of straight pieces round a point, broken into dashes when {@code gap} is set. */
    private static void ring(FxTarget out, double x, double y, double z, double r, double w, int parts, double turn, boolean gap, int rgb, double alpha) {
        for (int i = 0; i < parts; i++) {
            if (gap && i % 2 == 1) continue;
            double a = turn + i * TAU / parts, b = turn + (i + 1) * TAU / parts;
            strip(out, x + Math.cos(a) * r, z + Math.sin(a) * r, x + Math.cos(b) * r, z + Math.sin(b) * r, y, w, rgb, alpha);
        }
    }

    /** A small cube of ground lifted off the floor. */
    private static void cube(FxTarget out, double x, double y, double z, double s, int rgb, double alpha) {
        var sink = out.translucent();
        double h = s / 2;
        int top = Materials.argb((float) alpha, Materials.lighten(rgb, .25f)), side = Materials.argb((float) alpha, rgb),
                dark = Materials.argb((float) alpha, Materials.darken(rgb, .7f));
        quad(sink, x - h, y + h, z - h, x - h, y + h, z + h, x + h, y + h, z + h, x + h, y + h, z - h, top);
        quad(sink, x - h, y - h, z + h, x + h, y - h, z + h, x + h, y + h, z + h, x - h, y + h, z + h, side);
        quad(sink, x + h, y - h, z - h, x - h, y - h, z - h, x - h, y + h, z - h, x + h, y + h, z - h, side);
        quad(sink, x + h, y - h, z + h, x + h, y - h, z - h, x + h, y + h, z - h, x + h, y + h, z + h, dark);
        quad(sink, x - h, y - h, z - h, x - h, y - h, z + h, x - h, y + h, z + h, x - h, y + h, z - h, dark);
    }

    private static void quad(MeshFx.Sink s, double ax, double ay, double az, double bx, double by, double bz,
                             double cx, double cy, double cz, double dx, double dy, double dz, int argb) {
        corner(s, ax, ay, az, argb);
        corner(s, bx, by, bz, argb);
        corner(s, cx, cy, cz, argb);
        corner(s, dx, dy, dz, argb);
    }

    private interface Footstep {
        void draw(double x, double y, double z, double t, int id);
    }

    private static void steps(Mood m, Footstep each) {
        for (int i = 0; i < m.steps; i++) {
            double t = m.step[i * 4 + 3] / STEP;
            if (t > 0 && t < 1) each.draw(m.step[i * 4], m.step[i * 4 + 1], m.step[i * 4 + 2], t, m.stepId[i]);
        }
    }

    // ---- The pieces ----

    /** The heat he came back with: embers off the rags, burning footprints, steam off snow, rain and water. */
    private static void natsu(FxTarget out, Frame f, Mood m, double u) {
        steps(m, (x, y, z, t, id) -> {
            for (int i = 0; i < (m.low || t > .3 ? 1 : 3); i++) {
                double a = i * 2.1 + id, s = (.3 - .06 * i) * (1 - t) + .02;
                Q[0] = x + Math.cos(a) * .09 * i;
                Q[1] = y + s * .45 + .02 * Math.sin(m.age * .5 + i);
                Q[2] = z + Math.sin(a) * .09 * i;
                if (s > .05) sprite(out, FLAME, FIRE, Q, s, .12 * Math.sin(m.age * .4 + i * 2 + id), .95);
            }
            if (m.cold || m.raining) {
                Q[0] = x;
                Q[1] = y + .15 + t * .9;
                Q[2] = z;
                sprite(out, STEAM, WHITE, Q, .25 + .4 * t, 0, .5 * fade(t));
            }
        });
        if (!m.first) {
            int n = m.low ? 3 : 8;
            for (int i = 0; i < n; i++) {
                double life = 26, t = (m.age / life + i / (double) n) % 1, x = (hash(i, 1) - .5) * .8, back = -.22 - .75 * m.moving * t;
                if (i % 2 == 0) bit(out, f, Feel.FIRE, 0, x + .08 * Math.sin(m.age * .2 + i), .15 + 1.5 * t, back, .12, m.age * .1, fade(t), i);
                else sprite(out, f, FLAME, FIRE, x, .12 + .35 * t, back, .2 * (1 - t), .15 * Math.sin(m.age * .4 + i), fade(t));
            }
            if (m.raining || m.wet || m.cold)
                for (int i = 0; i < (m.low ? 2 : 5); i++) {
                    double t = (m.age / 34 + i * .2) % 1;
                    sprite(out, f, STEAM, WHITE, (hash(i, 3) - .5) * .7, 1.3 + .9 * t, (hash(i, 4) - .5) * .5, .25 + .35 * t, 0, .45 * fade(t));
                }
        }
        if (u < 0) return;
        int kind = pick(m, 1, 3), n = m.low ? 10 : 22;
        if (kind == 2) { // nothing but a cough of smoke
            for (int i = 0; i < 7; i++) {
                double t = u * 1.6 - i * .07;
                sprite(out, f, STEAM, GREY, .1 * Math.sin(i * 2.4) * (1 + 2 * t), 1.5 + .5 * t, .35 + .7 * t, .15 + .45 * t, 0, .8 * fade(t));
            }
            return;
        }
        for (int i = 0; i < n; i++) {
            double k = i / (double) n, t = kind == 0 ? u * 1.5 - k * .5 : (u * 2.2 + k) % 1, a = k * TAU * 2.6 + m.age * .28;
            double r = kind == 0 ? 1.0 - .35 * t : .55 + .15 * hash(i, 5), y = kind == 0 ? 2.5 * t : 3.0 * t;
            double end = Math.min(1, (1 - u) * 4);
            flame(out, f, "fire", 0, Math.cos(a) * r, y + .1, Math.sin(a) * r, .5 * (1 - .5 * t), fade(t) * end, i);
        }
    }

    /** Static in the fur. A real storm, or a landing, makes it worse. */
    private static void laxus(FxTarget out, Frame f, Mood m, double u) {
        boolean storm = m.raining;
        double beat = (m.age / 9) % 1;
        boolean crackle = storm || (int) (m.age / 9) % 3 == 0;
        if (!m.first && crackle)
            for (int i = 0; i < (m.low ? 2 : storm ? 7 : 4); i++) {
                int hop = (int) (m.age / 3) + i * 17;
                bit(out, f, Feel.LIGHTNING, 0, (hash(hop, 1) - .5) * 1.1, 1.25 + .4 * hash(hop, 2), (hash(hop, 3) - .6) * .6, .16 + .14 * hash(hop, 4), hop, storm ? 1 : 1 - beat * .6, i);
            }
        if (m.land >= 0 && m.land < LAND) burstRing(out, f, m, m.land / LAND, .5 + Math.min(1.2, m.drop * .35));
        if (u < 0) return;
        int kind = pick(m, 1, 3);
        double end = Math.min(1, (1 - u) * 4);
        if (kind == 0) { // he calls it down on himself
            if (u < .45)
                for (int i = 0; i < (m.low ? 8 : 16); i++) {
                    int hop = (int) (m.age / 2);
                    double y = i * .32, x = (hash(hop * 40L + i, 6) - .5) * .5 * Math.min(1, y);
                    flame(out, f, "lightning", 0, x, y + .1, 0, .6, 1, i);
                }
            burstRing(out, f, m, u * 1.6, 1.4);
        } else if (kind == 1) { // a ball of static round him
            for (int i = 0; i < (m.low ? 10 : 26); i++) {
                int hop = (int) (m.age / 2) + i * 31;
                double a = hash(hop, 7) * TAU, v = hash(hop, 8) * 2 - 1, r = Math.sqrt(1 - v * v);
                bit(out, f, Feel.LIGHTNING, 0, Math.cos(a) * r, 1 + v, Math.sin(a) * r, .22, hop, end, i);
            }
        } else for (int k = 0; k < 3; k++) burstRing(out, f, m, u * 1.8 - k * .28, 1.3);
    }

    private static void burstRing(FxTarget out, Frame f, Mood m, double t, double reach) {
        if (t <= 0 || t >= 1) return;
        int n = m.low ? 8 : 18;
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n + m.seed, r = .3 + reach * Math.sqrt(t);
            bit(out, f, Feel.LIGHTNING, 0, Math.cos(a) * r, .12 + .15 * hash(i + (int) m.age, 9), Math.sin(a) * r, .24, a + (int) (m.age / 2), 1 - t, i);
        }
        f.at(0, .03, 0, Q);
        ring(out, Q[0], Q[1], Q[2], .3 + reach * Math.sqrt(t), .07, 16, 0, false, 0xFFE25A, .8 * (1 - t));
    }

    private static final int DIRT = 0x8A6A48, CRACK = 0x17141C;

    /** His magic takes things apart in tidy squares, even when he isn't looking. Only a picture: nothing breaks. */
    private static void gildarts(FxTarget out, Frame f, Mood m, double u) {
        steps(m, (x, y, z, t, id) -> {
            if (id % 2 == 0) grid(out, x, y + .02, z, 1, .22, Math.min(1, t * 10), .75 * Math.min(1, (1 - t) * 2), id);
        });
        if (m.land >= 0 && m.land < LAND) {
            f.at(0, .025, 0, Q);
            double t = m.land / LAND;
            grid(out, Q[0], Q[1], Q[2], m.drop > 2.5 ? 3 : 2, .26, Math.min(1, t * 4), Math.min(1, (1 - t) * 2), m.seed);
        }
        if (u < 0) return;
        f.at(0, .025, 0, Q);
        double x = Q[0], y = Q[1], z = Q[2], end = Math.min(1, (1 - u) * 5);
        int reach = m.low ? 2 : 3;
        grid(out, x, y, z, reach, .3, Math.min(1, u * 6), end, m.seed);
        int style = pick(m, 1, 3); // a wave outwards, all at once, or one by one
        for (int i = -reach; i < reach; i++)
            for (int j = -reach; j < reach; j++) {
                if (Math.hypot(i + .5, j + .5) > reach || Math.hypot(i + .5, j + .5) < .9) continue;
                int id = (i + 8) * 17 + j;
                double late = switch (style) {
                    case 0 -> Math.hypot(i, j) * .09;
                    case 1 -> 0;
                    default -> hash(id + m.seed, 11) * .4;
                };
                double t = (u - .1 - late) / .5;
                if (t <= 0 || t >= 1) continue;
                double up = Math.sin(Math.PI * t) * (.35 + .55 * hash(id, 12));
                cube(out, x + (i + .5) * .3, y + .1 + up, z + (j + .5) * .3, .24, hash(id, 13) > .5 ? DIRT : 0x77716A, 1);
            }
    }

    /** Square cracks: {@code reach} cells each way, missing pieces at the rim. */
    private static void grid(FxTarget out, double x, double y, double z, int reach, double cell, double grow, double alpha, int id) {
        for (int i = -reach; i <= reach; i++)
            for (int j = -reach; j < reach; j++) {
                double d = Math.hypot(i, j + .5);
                if (d > reach * grow + .3 || (d > reach * .6 && hash(id * 7L + i * 31L + j, 14) > .7)) continue;
                strip(out, x + i * cell, z + j * cell, x + i * cell, z + (j + 1) * cell, y, .035, CRACK, alpha);
                strip(out, x + j * cell, z + i * cell, x + (j + 1) * cell, z + i * cell, y, .035, CRACK, alpha);
            }
    }

    private static final int[] CIRCLES = {0x6FB8FF, 0xB48CFF, 0x7CF0D0, 0xFFD36B, 0xFF8FB4};

    /** Mystogan puts the whole guild to sleep before he walks in. */
    private static void mystogan(FxTarget out, Frame f, Mood m, double u) {
        int n = m.low ? 4 : 9;
        for (int i = 0; i < n; i++) {
            double t = (m.age / 60 + i / (double) n) % 1, a = i * 2.4 + m.age * .015, r = .35 + .5 * t;
            sprite(out, f, STEAM, STORM, Math.cos(a) * r, .12 + .1 * t, Math.sin(a) * r - .5 * m.moving * t, .35 + .3 * t, 0, .4 * fade(t));
        }
        if (u < 0) return;
        double end = Math.min(1, (1 - u) * 4);
        switch (pick(m, 1, 3)) {
            case 0 -> { // the five-layered magic circle, one above the other
                for (int k = 0; k < 5; k++) {
                    double t = Math.clamp(u * 5 - k * .5, 0, 1);
                    f.at(0, .05 + k * .62, 0, Q);
                    double r = (.95 - .08 * k) * t, a = end * t;
                    ring(out, Q[0], Q[1], Q[2], r, .06, 24, m.age * .04, false, CIRCLES[k], a);
                    ring(out, Q[0], Q[1], Q[2], r * .78, .1, 16, -m.age * .06, true, CIRCLES[k], a);
                    for (int s = 0; s < 5; s++) {
                        double b = s * TAU / 5 + m.age * .04, c = (s + 2) * TAU / 5 + m.age * .04;
                        strip(out, Q[0] + Math.cos(b) * r * .7, Q[2] + Math.sin(b) * r * .7, Q[0] + Math.cos(c) * r * .7, Q[2] + Math.sin(c) * r * .7, Q[1], .035, 0xFFFFFF, .8 * a);
                    }
                }
            }
            case 1 -> { // walks out of a wall of fog
                for (int i = 0; i < (m.low ? 12 : 34); i++) {
                    double a = i * 2.39996, r = .3 + .9 * Math.sqrt(hash(i, 15)) * Math.min(1, u * 3), y = 1.9 * hash(i, 16);
                    sprite(out, f, STEAM, STORM, Math.cos(a + m.age * .02) * r, y + .1, Math.sin(a + m.age * .02) * r, .8, 0, .55 * end * Math.min(1, u * 6));
                }
            }
            default -> { // sleep
                for (int i = 0; i < 6; i++) {
                    double t = u * 1.7 - i * .14;
                    sprite(out, f, ZED, WHITE, .3 + .5 * t + .08 * Math.sin(t * 9), 1.8 + 1.0 * t, 0, .14 + .22 * t, .2, fade(t));
                }
            }
        }
    }

    /** The contradictory curse: nothing lives long beside him. */
    private static void zeref(FxTarget out, Frame f, Mood m, double u) {
        steps(m, (x, y, z, t, id) -> {
            for (int i = 0; i < (m.low ? 1 : 2); i++) {
                double a = id * 1.7 + i * 2.6;
                Q[0] = x + Math.cos(a) * .22;
                Q[1] = y + .05 + .5 * Math.max(0, .5 - t);
                Q[2] = z + Math.sin(a) * .22;
                sprite(out, PETAL, GREY, Q, .16, a + Math.min(t, .5) * 7, fade(t));
            }
            ring(out, x, y + .02, z, .1 + .2 * t, .06, 8, id, true, 0x17121E, .6 * (1 - t));
        });
        int n = m.low ? 2 : 5;
        if (!m.first)
            for (int i = 0; i < n; i++) {
                double t = (m.age / 44 + i / (double) n) % 1, a = i * 2.4 + m.age * .025, r = .42 + .2 * t;
                flame(out, f, "dark", 0x3A2A4C, Math.cos(a) * r, .1 + 1.3 * t, Math.sin(a) * r - .5 * m.moving * t, .28 * (1 - .5 * t), .75 * fade(t), i);
            }
        if (u < 0) return;
        double end = Math.min(1, (1 - u) * 4);
        switch (pick(m, 1, 3)) {
            case 0 -> { // the wave
                for (int k = 0; k < 2; k++) {
                    double t = u * 1.35 - k * .22;
                    if (t <= 0 || t >= 1) continue;
                    double r = 2.6 * Math.sqrt(t);
                    f.at(0, .04, 0, Q);
                    ring(out, Q[0], Q[1], Q[2], r, .22, 28, 0, false, 0x120C18, .85 * (1 - t));
                    for (int i = 0; i < (m.low ? 6 : 9); i++) {
                        double a = i * TAU / (m.low ? 6 : 9) + k;
                        flame(out, f, "dark", 0x2A1C3A, Math.cos(a) * r, .18, Math.sin(a) * r, .45 * (1 - t) + .1, 1 - t, i);
                    }
                }
            }
            case 1 -> { // the souls that follow him
                for (int i = 0; i < 6; i++) {
                    double a = i * TAU / 6 + m.age * .09;
                    bit(out, f, Feel.SOULS, 0xBBB4D0, Math.cos(a) * 1.1, 1.0 + .5 * Math.sin(m.age * .08 + i * 2), Math.sin(a) * 1.1, .42, 0, .9 * end * Math.min(1, u * 6), i);
                }
            }
            default -> {
                for (int i = 0; i < (m.low ? 14 : 40); i++) {
                    double t = (u * 1.4 + hash(i, 17)) % 1, a = i * 2.39996 + m.age * .13, r = .5 + .9 * hash(i, 18);
                    sprite(out, f, PETAL, GREY, Math.cos(a) * r, 2.3 * t, Math.sin(a) * r, .18, a * 2, fade(t) * end);
                }
            }
        }
    }

    /** A frog's day: puddles everywhere. */
    private static void frosch(FxTarget out, Frame f, Mood m, double u) {
        steps(m, (x, y, z, t, id) -> {
            for (int k = 0; k < 2; k++) {
                double s = t * 1.6 - k * .3;
                if (s > 0 && s < 1) ring(out, x, y + .03, z, .08 + .42 * s, .04, 12, 0, false, 0x9BDCF5, .8 * (1 - s));
            }
        });
        if (m.land >= 0 && m.land < LAND) {
            double t = m.land / LAND;
            f.at(0, .03, 0, Q);
            for (int k = 0; k < 3; k++) ring(out, Q[0], Q[1], Q[2], .2 + (1.1 - k * .3) * t, .05, 18, 0, false, 0x9BDCF5, .9 * (1 - t));
            for (int i = 0; i < (m.low ? 4 : 10); i++) {
                double a = i * TAU / 10;
                bit(out, f, Feel.WATER, 0x58B0E0, Math.cos(a) * (.3 + .6 * t), .1 + 1.4 * t - 1.6 * t * t, Math.sin(a) * (.3 + .6 * t), .14, 0, 1 - t, i);
            }
        }
        if (u < 0) return;
        for (int k = 0; k < 3; k++) { // the croak
            double t = u * 3 - k * .3;
            if (t <= 0 || t >= 1) continue;
            for (int i = -2; i <= 2; i++)
                sprite(out, f, WAVE, PINK, i * (.08 + .16 * t), 1.5 + .04 * (4 - i * i), .4 + .6 * t, .07, 0, 1 - t);
        }
        int frogs = 1 + pick(m, 1, m.low ? 4 : 7); // how many answer
        for (int i = 0; i < frogs; i++) {
            double a = i * TAU / frogs + m.seed % 7, hop = (u * 5 + hash(i, 19)) % 1, r = .7 + .25 * Math.floor(u * 5 + hash(i, 19));
            double go = Math.min(1, u * 8) * Math.min(1, (1 - u) * 6);
            sprite(out, f, FROG, i % 4 == 3 ? PINK : GREEN, Math.cos(a) * (r + .25 * hop), .13 + .4 * Math.sin(Math.PI * hop), Math.sin(a) * (r + .25 * hop), .28 * go, 0, go);
        }
    }

    /** The music is loud enough to see. */
    private static void soundPod(FxTarget out, Frame f, Mood m, double u) {
        if (u < 0) {
            if (m.first || m.still < 30) return;
            for (int i = 0; i < (m.low ? 1 : 3); i++) {
                double t = (m.age / 54 + i / 3.0) % 1, side = i % 2 == 0 ? 1 : -1;
                sprite(out, f, i == 1 ? NOTES : NOTE, GOLD, side * (.38 + .25 * t), 1.65 + .6 * t, .05 * Math.sin(m.age * .1 + i), .2, .25 * Math.sin(m.age * .12 + i), fade(t));
            }
            return;
        }
        int n = m.low ? 6 : 14, tune = m.seed;
        for (int i = 0; i < n; i++) {
            double t = u * 1.8 - i * .8 / n, a = i * 2.39996 + tune;
            sprite(out, f, i % 3 == 0 ? NOTES : NOTE, PARTY[(i + (tune & 3)) % PARTY.length], Math.cos(a) * (.5 + .7 * t), 1.5 + 1.1 * t + .1 * Math.sin(m.age * .3 + i), Math.sin(a) * (.5 + .7 * t), .3, .3 * Math.sin(m.age * .2 + i), fade(t));
        }
        f.at(0, .04, 0, Q);
        for (int k = 0; k < 2; k++) {
            double t = (m.age / 10 + k * .5) % 1;
            ring(out, Q[0], Q[1], Q[2], .3 + .9 * t, .05, 20, 0, true, 0xFFD25A, .7 * (1 - t) * Math.min(1, (1 - u) * 4));
        }
    }

    /** Levy's glasses, made with Wind Magic: reading at up to 120 times the speed. */
    private static void glasses(FxTarget out, Frame f, Mood m, double u) {
        double busy = u >= 0 ? 1 : m.still > 30 ? .4 : 0;
        if (busy == 0 || m.first && u < 0) return;
        int speed = SPEEDS[pick(m, 1, SPEEDS.length)], n = u < 0 ? (m.low ? 2 : 5) : m.low ? 8 : 12 + speed / 10;
        double turn = m.age * (u < 0 ? .05 : .08 + speed * .0025), end = u < 0 ? .85 : Math.min(1, u * 8) * Math.min(1, (1 - u) * 5);
        for (int i = 0; i < n; i++) {
            double a = i * TAU / n + turn, r = (u < 0 ? .62 : .75) + .16 * Math.sin(i * 2.3), y = u < 0 ? 1.55 + .2 * Math.sin(i * 1.9 + m.age * .05) : .9 + 1.2 * ((i * .618 + m.age * .02) % 1);
            bit(out, f, i % 3 == 0 ? Feel.MEMORY : i % 3 == 1 ? Feel.LETTERS : Feel.RUNES, i % 3 == 0 ? 0xE8D9B0 : 0xF09A4C, Math.cos(a) * r, y, Math.sin(a) * r, i % 3 == 0 ? .24 : .17, i % 3 == 0 ? a : .2 * Math.sin(a), end, i);
        }
        if (u >= 0) number(out, f, speed, true, 2.35, .3, GOLD, end);
    }

    /** A number hanging over the wearer's head, always facing whoever looks. */
    private static void number(FxTarget out, Frame f, int value, boolean times, double y, double size, int[] tones, double alpha) {
        String digits = Integer.toString(value);
        int n = digits.length() + (times ? 1 : 0);
        f.at(0, y, 0, Q);
        double x = Q[0], h = Q[1], z = Q[2], flat = Math.max(1e-4, Math.hypot(x, z)), rx = -z / flat, rz = x / flat;
        for (int i = 0; i < n; i++) {
            double at = (i - (n - 1) / 2.0) * size * .8;
            Q[0] = x + rx * at;
            Q[1] = h;
            Q[2] = z + rz * at;
            Sprite s = i < digits.length() ? DIGITS[digits.charAt(i) - '0'] : EX;
            sprite(out, s, GREY, new double[] {Q[0] * 1.004 + .02 * rx, Q[1] - .02, Q[2] * 1.004 + .02 * rz}, size * 1.06, 0, alpha * .9);
            sprite(out, s, tones, Q, size, 0, alpha);
        }
    }

    /** The first Master's ghost walks barefoot, and the ground is glad of it. */
    private static void mavis(FxTarget out, Frame f, Mood m, double u) {
        steps(m, (x, y, z, t, id) -> {
            Q[0] = x;
            Q[1] = y + .1 + .04 * Math.sin(m.age * .1 + id);
            Q[2] = z;
            sprite(out, FLOWER, id % 3 == 0 ? GOLD : id % 3 == 1 ? PINK : WHITE, Q, .26 * Math.min(1, t * 8), id, Math.min(1, (1 - t) * 3));
        });
        if (!m.first)
            for (int i = 0; i < (m.low ? 2 : 5); i++) {
                double t = (m.age / 70 + i / 5.0) % 1, a = i * 2.4 + m.age * .02;
                bit(out, f, Feel.STARS, 0xFFDF7A, Math.cos(a) * .55, .3 + 1.6 * t, Math.sin(a) * .55, .14, 0, .8 * fade(t), i);
            }
        if (u < 0) return;
        double end = Math.min(1, (1 - u) * 4), grow = Math.min(1, u * 5);
        switch (pick(m, 1, 3)) {
            case 0 -> {
                for (int i = 0; i < (m.low ? 5 : 12); i++) {
                    double a = i * 2.39996 + m.age * .05 * (i % 2 == 0 ? 1 : -1), r = .6 + .5 * hash(i, 20) + .3 * u;
                    boolean open = (int) (m.age / 3 + i) % 2 == 0;
                    sprite(out, f, open ? FLY_OPEN : FLY_SHUT, PARTY[1 + i % 5], Math.cos(a) * r, .6 + 1.4 * hash(i, 21) + .15 * Math.sin(m.age * .25 + i) + .5 * u, Math.sin(a) * r, .22, 0, end * grow);
                }
            }
            case 1 -> { // a fairy ring
                f.at(0, .04, 0, Q);
                double x = Q[0], y = Q[1], z = Q[2];
                ring(out, x, y, z, 1.2 * grow, .05, 28, m.age * .03, false, 0xFFE27A, end);
                ring(out, x, y, z, 1.0 * grow, .09, 24, -m.age * .05, true, 0xFFF7CC, end);
                for (int i = 0; i < 12; i++) {
                    double a = i * TAU / 12 + m.age * .03, up = (m.age / 24 + hash(i, 22)) % 1;
                    bit(out, f, Feel.STARS, 0xFFDF7A, Math.cos(a) * 1.2 * grow, .1 + 1.6 * up, Math.sin(a) * 1.2 * grow, .22, 0, end * (1 - up), i);
                }
            }
            default -> {
                for (int i = 0; i < (m.low ? 10 : 26); i++) {
                    double a = i * 2.39996, r = .3 + 1.3 * Math.sqrt(hash(i, 23)), t = u * 2 - r * .4;
                    if (t > 0) sprite(out, f, FLOWER, PARTY[i % 2 == 0 ? 4 : i % 3 == 0 ? 1 : 5], Math.cos(a) * r, .1, Math.sin(a) * r, .28 * Math.min(1, t * 3), a, end);
                }
            }
        }
    }

    /** There is always a fish in there. Usually. */
    private static void happy(FxTarget out, Frame f, Mood m, double u) {
        if (u < 0) {
            double t = (m.age % 220) / 24;
            if (!m.first && t < 1) sprite(out, f, FISH, BLUE, .1, 1.5 + .45 * Math.sin(Math.PI * t), -.38, .3, 1.2 + .5 * Math.sin(m.age), Math.min(1, Math.sin(Math.PI * t) * 3));
            return;
        }
        double roll = hash(m.seed, 1), t = Math.min(1, u * 1.25);
        Sprite what = roll < .55 ? FISH : roll < .7 ? FISH : roll < .85 ? BONES : BOOT;
        int[] tones = roll < .55 ? BLUE : roll < .7 ? GOLD : roll < .85 ? WHITE : LEATHER;
        boolean gold = roll >= .55 && roll < .7;
        double y = 1.3 + 4.4 * t - 5.2 * t * t, z = -.4 + 1.5 * t;
        double show = Math.min(1, (1 - u) * 5);
        sprite(out, f, what, tones, .2 * Math.sin(t * 5), Math.max(.2, y), z, gold ? .75 : .55, u < .8 ? m.age * .35 : .15 * Math.sin(m.age), show);
        for (int i = 0; i < (m.low ? 3 : 9); i++) {
            double d = u * 1.6 - i * .03, a = i * 2.4;
            if (gold) bit(out, f, Feel.STARS, 0xFFDF7A, .2 * Math.sin(t * 5) + Math.cos(a) * .5, Math.max(.2, y) + Math.sin(a) * .4, z, .2, 0, show * Math.abs(Math.sin(m.age * .3 + i)), i);
            else if (what != BOOT) bit(out, f, Feel.WATER, 0x58B0E0, Math.cos(a) * .7 * d, 1.3 + 1.6 * d - 2.4 * d * d, -.4 + Math.sin(a) * .6 * d, .13, 0, fade(d), i);
        }
    }

    /** Juvia brings the rain; the doll was made to chase it away. */
    private static void rainDoll(FxTarget out, Frame f, Mood m, double u) {
        double end = u < 0 ? 0 : Math.min(1, u * 6) * Math.min(1, (1 - u) * 5);
        int kind = u < 0 ? -1 : pick(m, 1, 3);
        double top = 2.75 + .05 * Math.sin(m.age * .06);
        if (m.raining && kind != 2 || kind == 1) { // everyone else gets wet
            double s = kind == 1 ? 1 + .8 * end : 1;
            sprite(out, f, SUN, GOLD, 0, top, 0, .6 * s, m.age * .02, 1);
            for (int i = 0; i < (m.low ? 3 : 7); i++) {
                double t = (m.age / 30 + i / 7.0) % 1, a = i * 2.4;
                bit(out, f, Feel.STARS, 0xFFE58A, Math.cos(a) * .4, top - .3 - 1.8 * t, Math.sin(a) * .4, .1 + .1 * end, 0, fade(t), i);
            }
        } else {
            boolean angry = kind == 2;
            int[] tones = angry ? GREY : STORM;
            sprite(out, f, CLOUD, tones, 0, top, 0, angry ? 1.2 : .85, 0, .95);
            sprite(out, f, CLOUD, tones, .2, top + .08, .12, angry ? .9 : .6, 0, .9);
            int n = m.low ? 4 : angry ? 18 : 9;
            for (int i = 0; i < n; i++) {
                double t = (m.age / 14 + hash(i, 24)) % 1, a = i * 2.39996, r = .38 * Math.sqrt(hash(i, 25)) * (angry ? 1.4 : 1);
                if (m.first && !angry && i % 2 == 0) continue;
                bit(out, f, Feel.WATER, 0x58A8E8, Math.cos(a) * r, top - .15 - (top - .2) * t, Math.sin(a) * r, .09, 0, Math.min(1, (1 - t) * 5), i);
            }
            if (angry && (int) (m.age / 4) % 3 == 0)
                for (int i = 0; i < 7; i++)
                    flame(out, f, "lightning", 0, .35 * (hash((int) (m.age / 4) * 9L + i, 26) - .5) + .45, top - .2 - i * .34, .3, .35, 1, i);
        }
        if (kind == 0) rainbow(out, f, m, end, u);
    }

    private static final int[] BOW = {0xF0525A, 0xF79A3E, 0xF8DC4E, 0x5CC46A, 0x4A9CF0, 0x8E62D8};

    /** From one shoulder to the other, over the head. */
    private static void rainbow(FxTarget out, Frame f, Mood m, double alpha, double u) {
        int n = m.low ? 14 : 26, bands = BOW.length;
        double reach = Math.min(1, u * 3);
        int[] tone = new int[5];
        for (int b = 0; b < bands; b++) {
            java.util.Arrays.fill(tone, BOW[b]);
            for (int i = 0; i <= n * reach; i++) {
                double a = Math.PI * i / n, r = 1.65 - b * .1;
                sprite(out, f, WAVE, tone, Math.cos(a) * r, .55 + Math.sin(a) * r * 1.2, -.55, .16, 0, .85 * alpha);
            }
        }
    }

    /** Leader of the Zodiac, and he knows it. */
    private static void loke(FxTarget out, Frame f, Mood m, double u) {
        double blink = (m.age % 70) / 12;
        if (!m.first && blink < 1) bit(out, f, Feel.STARS, 0xBFE4FF, .13, 1.63, .34, .42 * Math.sin(Math.PI * blink), blink, 1, 0);
        if (!m.first)
            for (int i = 0; i < (m.low ? 1 : 3); i++) {
                double t = (m.age / 46 + i / 3.0) % 1;
                bit(out, f, Feel.STARS, 0xFFD25A, (hash(i, 27) - .5) * .8, .4 + .9 * t, -.3 - .8 * m.moving * t, .13, 0, .8 * fade(t), i);
            }
        if (u < 0) return;
        double end = Math.min(1, (1 - u) * 4);
        switch (pick(m, 1, 3)) {
            case 0 -> {
                for (int i = 0; i < (m.low ? 6 : 14); i++) {
                    double t = u * 1.6 - hash(i, 28) * .5, a = i * 2.39996;
                    sprite(out, f, HEART, i % 3 == 0 ? PINK : RED, Math.cos(a) * (.4 + .5 * t), 1.1 + 1.4 * t, Math.sin(a) * (.4 + .5 * t), .24, .2 * Math.sin(m.age * .2 + i), fade(t));
                }
            }
            case 1 -> { // Regulus: light from the ring hand
                for (int k = 0; k < 10; k++) {
                    double a = k * TAU / 10 + m.age * .03;
                    for (int i = 1; i < (m.low ? 4 : 8); i++)
                        sprite(out, f, WAVE, GOLD, Math.cos(a) * i * .17 * Math.min(1, u * 4), 1.15 + Math.sin(a) * i * .17 * Math.min(1, u * 4), .45, .15 - .012 * i, a, end);
                }
                bit(out, f, Feel.STARS, 0xFFE58A, 0, 1.15, .5, .8 * end, 0, 1, 0);
            }
            default -> { // a mane of light
                for (int i = 0; i < (m.low ? 9 : 22); i++) {
                    double a = i * TAU / (m.low ? 9 : 22), r = .5 + .1 * Math.sin(m.age * .4 + i * 2);
                    f.at(Math.cos(a) * r, 1.65 + Math.sin(a) * r, -.12, P);
                    Step33Shapes.flowPuff(out, "gold", 0xFFD25A, i % 3 == 0, P[0], P[1], P[2], .36 * Math.min(1, u * 5) * end, 1.1,
                            f.r[0] * Math.cos(a) + f.u[0] * Math.sin(a), f.r[1] * Math.cos(a) + f.u[1] * Math.sin(a), f.r[2] * Math.cos(a) + f.u[2] * Math.sin(a), (float) end);
                }
            }
        }
    }

    /** The twelve golden keys: the stars of each sign on a 10 by 10 sheet, then the lines between them. */
    static final Map<Integer, String> SIGNS = Map.ofEntries(
            Map.entry(0, "0,4 3,6 7,7 9,6|01 12 23"), // Aries
            Map.entry(1, "0,9 3,5 5,4 7,5 9,9 5,1 3,0|01 12 23 34 25 56"), // Taurus
            Map.entry(2, "2,9 7,9 2,5 7,5 1,0 3,0 6,0 8,0|01 02 13 23 24 25 36 37"), // Gemini
            Map.entry(3, "4,9 5,6 5,4 1,1 9,2|01 12 23 24"), // Cancer
            Map.entry(4, "8,9 6,9 5,7 6,5 8,4 2,4 0,1 7,1|01 12 23 34 35 56 47 57"), // Leo
            Map.entry(5, "0,8 3,7 5,5 8,6 9,9 4,2 7,1|01 12 23 34 25 36"), // Virgo
            Map.entry(6, "5,9 1,6 9,6 2,1 8,2|01 02 12 13 24"), // Libra
            Map.entry(7, "9,9 9,7 8,5 7,6 5,4 4,2 2,0 0,1 0,3|01 12 23 24 45 56 67 78"), // Scorpio
            Map.entry(8, "0,5 3,8 5,5 3,2 9,4 9,7 7,1|01 12 23 30 24 45 46"), // Sagittarius
            Map.entry(9, "0,8 3,7 9,8 7,3 5,0 2,3|01 12 23 34 45 50"), // Capricorn
            Map.entry(10, "0,6 2,8 4,6 6,8 8,6 1,2 3,4 5,2 7,4 9,2|01 12 23 34 56 67 78 89"), // Aquarius
            Map.entry(11, "0,9 1,6 5,1 8,4 9,7 7,9|01 12 23 34 45 53")); // Pisces

    /** Celestial Spirit keys: the sky answers. */
    private static void lucy(FxTarget out, Frame f, Mood m, double u) {
        int n = (m.low ? 1 : 3) + (m.night ? 5 : 0);
        for (int i = 0; i < n; i++) {
            double t = (m.age / 40 + i / (double) n) % 1, a = hash(i, 29) * TAU, r = i < 3 ? .18 : .7;
            if (m.first && i < 3) continue;
            bit(out, f, Feel.STARS, 0xFFE27A, (i < 3 ? .42 : 0) + Math.cos(a) * r, (i < 3 ? .75 : .5) + (i < 3 ? .3 : 1.4) * hash(i, 30) + .1 * t, Math.sin(a) * r, .15, 0, fade(t) * (.5 + .5 * Math.sin(m.age * .3 + i)), i);
        }
        if (u < 0) return;
        String[] sign = SIGNS.get(pick(m, 1, 12)).split("\\|");
        String[] stars = sign[0].split(" ");
        double end = Math.min(1, (1 - u) * 4), size = .22;
        for (String link : sign[1].split(" ")) {
            String[] a = stars[link.charAt(0) - '0'].split(","), b = stars[link.charAt(1) - '0'].split(",");
            double x0 = Integer.parseInt(a[0]), y0 = Integer.parseInt(a[1]), x1 = Integer.parseInt(b[0]), y1 = Integer.parseInt(b[1]);
            double l = Math.hypot(x1 - x0, y1 - y0);
            int dots = (int) (l * (m.low ? 1 : 2.2));
            for (int i = 1; i < dots; i++) {
                double k = i / (double) dots;
                if (k < u * 4) sprite(out, f, WAVE, WHITE, (x0 + (x1 - x0) * k - 4.5) * size, 1.2 + (y0 + (y1 - y0) * k) * size, -.7, .045, 0, .85 * end);
            }
        }
        for (int i = 0; i < stars.length; i++) {
            String[] a = stars[i].split(",");
            double in = Math.clamp(u * 14 - i, 0, 1);
            bit(out, f, Feel.STARS, 0xFFE27A, (Integer.parseInt(a[0]) - 4.5) * size, 1.2 + Integer.parseInt(a[1]) * size, -.7, .36 * in * (.85 + .15 * Math.sin(m.age * .3 + i * 2)), 0, end, i);
        }
    }

    /** Trained in the snow in his underwear. */
    private static void gray(FxTarget out, Frame f, Mood m, double u) {
        steps(m, (x, y, z, t, id) -> {
            double a = Math.min(1, (1 - t) * 3);
            for (int k = 0; k < 3; k++) {
                double b = id + k * Math.PI / 3, r = .22 * Math.min(1, t * 8);
                strip(out, x - Math.cos(b) * r, z - Math.sin(b) * r, x + Math.cos(b) * r, z + Math.sin(b) * r, y + .02 + k * .001, .035, 0xCFF0FF, .85 * a);
            }
        });
        if (!m.first)
            for (int i = 0; i < (m.low ? 3 : 7); i++) {
                double t = (m.age / 60 + i / 7.0) % 1, a = i * 2.4 + m.age * .02;
                bit(out, f, Feel.ICE, 0, Math.cos(a) * .6, 1.9 - 1.6 * t, Math.sin(a) * .6 - .4 * m.moving * t, .13, m.age * .05 + i, .9 * fade(t), i);
            }
        if (u < 0) return;
        for (int i = 0; i < (m.low ? 12 : 36); i++) { // off come the clothes in a flurry
            double t = Math.min(1, u * 2.2) - .15 * hash(i, 31), a = i * 2.39996, r = .3 + 1.1 * Math.sqrt(Math.max(0, t));
            if (i % 4 == 0) sprite(out, f, STEAM, WHITE, Math.cos(a) * r * .6, .3 + 1.3 * hash(i, 32), Math.sin(a) * r * .6, .7, 0, .6 * fade(t));
            else bit(out, f, Feel.ICE, 0, Math.cos(a) * r, .2 + 1.7 * hash(i, 32), Math.sin(a) * r, .22, m.age * .1 + i, fade(t), i);
        }
    }

    /** The mascot of the Grand Magic Games keeps score. */
    private static void mato(FxTarget out, Frame f, Mood m, double u) {
        if (m.land >= 0 && m.land < LAND) confetti(out, f, m, m.land / LAND, m.low ? 4 : 10, .6);
        if (u < 0) return;
        confetti(out, f, m, u, m.low ? 14 : 40, 1.5);
        int score = score(m);
        boolean rolling = u < .45;
        int shown = rolling ? (int) (hash((long) (m.age / 2), 33) * 9999) : score;
        double end = Math.min(1, (1 - u) * 5), pop = rolling ? 1 : 1 + .35 * Math.max(0, 1 - (u - .45) * 9);
        number(out, f, Math.max(1, shown), false, 3.05, .36 * pop, score == 9999 && !rolling ? PARTY[(int) (m.age / 3) % PARTY.length] : rolling ? WHITE : GOLD, end);
    }

    private static void confetti(FxTarget out, Frame f, Mood m, double t, int n, double reach) {
        for (int i = 0; i < n; i++) {
            double a = i * 2.39996 + m.seed, r = reach * (.25 + .75 * hash(i, 34)) * Math.sqrt(t), y = 2.4 + 1.6 * t * hash(i, 35) - 2.2 * t * t;
            sprite(out, f, CONFETTI, PARTY[i % PARTY.length], Math.cos(a) * r, Math.max(.05, y), Math.sin(a) * r, .1, m.age * .25 + i, Math.min(1, (1 - t) * 4));
        }
    }
}
