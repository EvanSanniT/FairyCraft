package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Step33Shapes.PixelRun;

import java.util.ArrayList;
import java.util.Map;

/**
 * The living pixel flames the Dragon Slayers' forms are made of (Evan, Jan 2 2027: the forms were "lack luster"). Every
 * element has a flame of its own shape as well as its own colours: fire licks, lightning forks, iron slides over itself
 * like scales, the sky curls, poison bubbles, light stands straight and shadow tears. Each flame comes in four sizes, so
 * its pixels stay about as large as the ones on a mage's skin however big it burns.
 */
final class DragonFlames {
    private DragonFlames() {}

    enum Kind { FIRE, BOLT, SCALE, GUST, VENOM, LIGHT, SHADE }

    /** One element: its flame, three palettes from the rim to the heart, its horns from root to point, its lively colour and how fast it burns. */
    record Element(Kind kind, int[] hot, int[] mid, int[] deep, int[] horn, int glow, double pace) {}

    static final Element FIRE = new Element(Kind.FIRE,
            new int[] {0xE0661A, 0xFF922A, 0xFFBE46, 0xFFE07A, 0xFFF6C8, 0xFFFFFF},
            new int[] {0xC22C10, 0xF05014, 0xFF7E1E, 0xFFAE34, 0xFFDE6C, 0xFFFAD2},
            new int[] {0x84180E, 0xB82812, 0xE04416, 0xFF6A20, 0xFF9838, 0xFFC86C},
            new int[] {0x1C1216, 0x2E1A1C, 0x4E2018, 0x9A2C12, 0xFF7A1E, 0xFFE48A}, 0xFF8A2A, 1);
    static final Element LIGHTNING = new Element(Kind.BOLT,
            new int[] {0xF2B21E, 0xFFD23A, 0xFFE566, 0xFFF29A, 0xFFFBD6, 0xFFFFFF},
            new int[] {0xC07A10, 0xF0A81A, 0xFFCE30, 0xFFE45E, 0xFFF4A8, 0xFFFFFF},
            new int[] {0x5B48B0, 0x7C6CE0, 0xA89CFF, 0xFFD84A, 0xFFF0A0, 0xFFFFFF},
            new int[] {0x2A2060, 0x3E3088, 0x5E4CB8, 0xC08A20, 0xFFD23A, 0xFFF8C8}, 0xFFE25A, 1.5);
    static final Element IRON = new Element(Kind.SCALE,
            new int[] {0x5A6678, 0x7E8CA0, 0xA2B0C4, 0xC6D2E0, 0xE6EEF6, 0xFFFFFF},
            new int[] {0x2C313C, 0x4A5262, 0x6E7A8E, 0x98A6BA, 0xC6D2E0, 0xF4FAFF},
            new int[] {0x1A1D25, 0x2A2F3A, 0x3E4654, 0x586374, 0x7E8B9E, 0xB4C0D0},
            new int[] {0x181B22, 0x262B35, 0x3A4150, 0x647084, 0xB6C4D6, 0xFFFFFF}, 0xB8CCE4, .55);
    static final Element SKY = new Element(Kind.GUST,
            new int[] {0x62D8CC, 0x8AEEDF, 0xB4FAEE, 0xD8FFF7, 0xF0FFFC, 0xFFFFFF},
            new int[] {0x2E9AA6, 0x4CC4C4, 0x7CE6D8, 0xAEF6E8, 0xDEFFF8, 0xFFFFFF},
            new int[] {0x1C5E8C, 0x2C86AE, 0x46AEC6, 0x74D2D8, 0xA8EEE8, 0xE2FFFA},
            new int[] {0x0E3E5C, 0x14587A, 0x1E7C9A, 0x3CB0BE, 0x9CF0E4, 0xFFFFFF}, 0x9CF5E4, .9);
    static final Element POISON = new Element(Kind.VENOM,
            new int[] {0x4E8A1C, 0x78B82A, 0xA2DC40, 0xC8F26A, 0xE6FFA6, 0xFAFFE2},
            new int[] {0x3A6418, 0x5C8E20, 0x84BC30, 0xACDC4A, 0xD2F47E, 0xF2FFC4},
            new int[] {0x3A1450, 0x5A2278, 0x7C38A0, 0x9C58C0, 0xC07EDE, 0xE4B4F6},
            new int[] {0x260C38, 0x3C1656, 0x5A2480, 0x4E7C1C, 0x9CD83C, 0xEEFFB0}, 0xB2EE4C, .7);
    static final Element WHITE = new Element(Kind.LIGHT,
            new int[] {0xE8D8A0, 0xF6EAC0, 0xFFF6DC, 0xFFFBEE, 0xFFFFFA, 0xFFFFFF},
            new int[] {0xB8B4E4, 0xD4D2F6, 0xE8E8FE, 0xF5F5FF, 0xFCFCFF, 0xFFFFFF},
            new int[] {0xC8912A, 0xE8B43C, 0xFFD25C, 0xFFE48E, 0xFFF2C4, 0xFFFCEC},
            new int[] {0x9C6A1C, 0xC08828, 0xE2AC40, 0xF8D478, 0xFFF2CC, 0xFFFFFF}, 0xFFF4C8, .6);
    static final Element GOLD = new Element(Kind.LIGHT,
            new int[] {0xE8B43C, 0xFFD25C, 0xFFE48E, 0xFFF2C4, 0xFFFCEC, 0xFFFFFF},
            new int[] {0xB87A1E, 0xDE9E2C, 0xFAC244, 0xFFDC74, 0xFFF0B4, 0xFFFCE6},
            new int[] {0x8E5A18, 0xB87A1E, 0xDE9E2C, 0xFAC244, 0xFFDC74, 0xFFF0B4},
            new int[] {0x8E5A18, 0xB87A1E, 0xDE9E2C, 0xFAD068, 0xFFF0C0, 0xFFFFFF}, 0xFFD868, .7);
    /** Shadow burns the other way round: a violet rim round a black heart. */
    static final Element SHADOW = new Element(Kind.SHADE,
            new int[] {0xD48CFF, 0xA85AE8, 0x7434B4, 0x461C78, 0x260E46, 0x12061F},
            new int[] {0x9A52DC, 0x6E34AE, 0x482078, 0x2A1248, 0x180A2A, 0x0C0514},
            new int[] {0x5A2E8C, 0x3C1C62, 0x26103E, 0x180A28, 0x0E0618, 0x07030C},
            new int[] {0x08040E, 0x120820, 0x1E0E34, 0x44207A, 0x9A52DC, 0xE6B0FF}, 0xB266F4, .65);

    static Element of(String school) {
        String id = school.substring(school.indexOf(':') + 1);
        if (id.startsWith("lightning")) return LIGHTNING;
        if (id.startsWith("iron")) return IRON;
        if (id.startsWith("sky")) return SKY;
        if (id.startsWith("poison")) return POISON;
        if (id.startsWith("white")) return WHITE;
        if (id.startsWith("shadow")) return SHADOW;
        return FIRE;
    }

    static final int FRAMES = 8, SEEDS = 4;
    /** Columns and rows of the four sizes. */
    static final int[][] SIZES = {{12, 7}, {20, 11}, {32, 17}, {50, 23}};
    /** Blocks a pixel should be, a little under the skin's own. */
    private static final double PIXEL = .052;
    private static final Map<Kind, PixelRun[][][]> SPRITES = new java.util.EnumMap<>(Kind.class);

    /** The size whose pixels come out nearest the right size for a flame this long. */
    static int sizeFor(double length) {
        double columns = length / PIXEL;
        return columns < 15.5 ? 0 : columns < 25.5 ? 1 : columns < 40 ? 2 : 3;
    }

    static PixelRun[] sprite(Kind kind, int size, int seed, int frame) {
        var all = SPRITES.computeIfAbsent(kind, k -> new PixelRun[SIZES.length][SEEDS * FRAMES][]);
        int at = Math.floorMod(seed, SEEDS) * FRAMES + Math.floorMod(frame, FRAMES);
        if (all[size][at] == null) all[size][at] = grow(kind, SIZES[size][0], SIZES[size][1], at / FRAMES, (at % FRAMES) / (double) FRAMES);
        return all[size][at];
    }

    /** One frame of a flame along x, its root on the left. Every frame leads into the next and the last into the first. */
    private static PixelRun[] grow(Kind kind, int wide, int tall, int seed, double phase) {
        var runs = new ArrayList<PixelRun>();
        for (int row = 0; row < tall; row++) {
            int start = 0, last = -1;
            for (int col = 0; col <= wide; col++) {
                int tone = col == wide ? -1 : tone(kind, (col + .5) / wide, (row + .5) / tall * 2 - 1, seed, phase);
                if (tone != last) {
                    if (last >= 0) runs.add(new PixelRun(start - wide / 2, col - wide / 2, tall / 2 - row, last));
                    start = col;
                    last = tone;
                }
            }
        }
        return runs.toArray(PixelRun[]::new);
    }

    /** The colour at a point of a flame, 0 rim to 5 heart, or -1 for nothing. {@code t} root to tip, {@code y} -1 to 1. */
    static int tone(Kind kind, double t, double y, int seed, double phase) {
        double heat = switch (kind) {
            case FIRE -> lick(t, y, seed, phase, 1.02, .85, .7, 1);
            case SHADE -> lick(t, y, seed + 7, phase, 1.0, .7, 1.1, 1.15);
            case LIGHT -> {
                // A straight blade with a few slow beads of light running up it.
                double girth = Math.min(1, Math.sqrt(t * 9)) * Math.pow(1 - t, .6) * .82;
                yield girth - Math.abs(y) - .16 * noise(t * 4 - phase * 4, y + 5, seed + 60, 4) * (.3 + t);
            }
            case VENOM -> {
                // Thick and slow, with a bubble swelling in it and drops breaking off at the tip.
                double body = lick(t * 1.25, y, seed + 14, phase, .98, .55, .5, .75);
                if (t * 1.25 > 1) body = -1;
                double rise = (phase + seed * .25) % 1;
                double drop = .2 * (1 - .6 * rise) - Math.hypot((t - .62 - .36 * rise) * 1.3, y * .55 - .22 * Math.sin(seed * 2.1 + rise * 4));
                double hole = .13 - Math.hypot((t - .25 - .4 * rise) * 1.2, (y - .25 * (seed % 2 * 2 - 1)) * .5);
                yield Math.max(hole > 0 ? hole < .035 ? .55 : .12 : body, drop * 3.4);
            }
            case BOLT -> {
                // A forked bolt that jumps to a new path every other frame.
                int jump = (int) (phase * FRAMES / 2) + seed * 11;
                double line = zigzag(t, jump, 5), off = Math.abs(y - line * Math.min(1, t * 3)), thick = .42 * Math.pow(1 - t, .55) + .07;
                double heat1 = thick - off;
                if (t > .35) {
                    double branch = line + (jump % 2 == 0 ? 1 : -1) * (t - .35) * 1.5 + zigzag(t, jump + 5, 7) * .2;
                    heat1 = Math.max(heat1, .2 * (1 - t) + .05 - Math.abs(y - branch));
                }
                yield heat1 * 1.9;
            }
            case GUST -> {
                // Three curling streaks that run one after another.
                double best = -1;
                for (int i = -1; i <= 1; i++) {
                    double run = (t - phase + i * .31 + seed * .17 + 2) % 1, bend = .34 * Math.sin(t * 3.6 + seed * 1.7 + i * .5) * (i == 0 ? 1 : .8);
                    double thick = (i == 0 ? .36 : .24) * Math.sin(Math.PI * Math.min(1, t * .96 + .04)) * (.35 + .65 * Math.sin(Math.PI * run));
                    best = Math.max(best, thick - Math.abs(y - i * .52 - bend));
                }
                yield best * 2.1;
            }
            case SCALE -> {
                // Plates of metal sliding up over one another: a ridge down the middle, a lit side and a dark side.
                double girth = Math.min(1, Math.sqrt(t * 8)) * Math.pow(1 - t, .6) * .98;
                double slide = ((t * 3 + Math.abs(y) * .8 - phase) % 1 + 1) % 1;
                // A torn edge: each plate ends in a point of its own.
                double left = girth * (.84 + .22 * (1 - slide)) - Math.abs(y);
                if (left <= 0) yield -1;
                if (slide < .2) yield .06;
                if (slide > .86) yield .56;
                yield Math.abs(y) < .1 ? .44 : y < 0 ? .36 : .2;
            }
        };
        if (heat <= .02) return -1;
        double steps = kind == Kind.FIRE || kind == Kind.SHADE ? 10 - 3 * t : 10;
        return Math.clamp((int) (heat * steps), 0, 5);
    }

    private static double lick(double t, double y, int seed, double phase, double full, double taper, double sway, double torn) {
        if (t >= 1) return -1;
        double n = noise(t * 4 - phase * 4, y * 2.6 + 9, seed, 4) * .65 + noise(t * 8 - phase * 8, y * 5 + 3, seed + 20, 8) * .35;
        double girth = Math.min(1, Math.sqrt(t * 7)) * Math.pow(1 - t, taper) * full;
        return girth - Math.abs(y + (noise(t * 4 - phase * 4, .5, seed + 40, 4) - .5) * sway * t) - (n - .28) * (.25 + 1.25 * t) * torn;
    }

    private static double zigzag(double t, int seed, int bends) {
        double s = t * bends;
        int k = (int) s;
        double a = k == 0 ? 0 : MoveShapes.hash(k + seed * 31L, 220) * 1.3 - .65, b = MoveShapes.hash(k + 1 + seed * 31L, 220) * 1.3 - .65;
        return a + (b - a) * (s - k);
    }

    static double noise(double x, double y, int seed, int wrap) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double fx = x - xi, fy = y - yi;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = cell(xi, yi, seed, wrap), b = cell(xi + 1, yi, seed, wrap), c = cell(xi, yi + 1, seed, wrap),
                d = cell(xi + 1, yi + 1, seed, wrap);
        return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy;
    }

    private static double cell(int x, int y, int seed, int wrap) {
        return MoveShapes.hash(Math.floorMod(x, wrap) * 57L + y * 131L, 230 + seed);
    }
}
