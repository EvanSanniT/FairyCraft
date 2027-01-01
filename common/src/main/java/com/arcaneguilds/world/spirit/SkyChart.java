package com.arcaneguilds.world.spirit;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The Spirit World's star chart (S1.2b): pure data, no game classes, so it is unit-tested and the client renderer
 * ({@code SpiritSky}) only draws it. Directions are unit vectors in sky space: +y is up, and the whole chart turns
 * once per Spirit Day about a tilted pole.
 *
 * <p>The twelve Zodiac constellations are simplified stick figures of their own (not star-accurate), spaced every
 * 30 degrees round a ring 42 degrees up, each traced in gold.
 */
public final class SkyChart {
    private SkyChart() {}

    /** One star: direction, size (sky units), colour (RGB), and a twinkle phase. */
    public record Star(float x, float y, float z, float size, int colour, float phase) {}

    /** A constellation: its sign, its stars' directions and the lines between them (pairs of indices). */
    public record Figure(String sign, float[][] stars, int[][] lines) {}

    /** The twelve signs, in order round the ring. */
    public static final List<String> SIGNS = List.of("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra",
            "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces");

    /** Stick figures: points in degrees (right, up) round the figure's centre, then lines. */
    static final float[][][] SHAPES = {
            {{0, 0}, {3, 1}, {5, 2}, {6, 4}},
            {{0, 0}, {2, 1}, {4, 2}, {2, -1}, {4, -2}, {7, 4}, {7, -3}},
            {{0, 0}, {1, 4}, {2, 8}, {3, 0}, {4, 4}, {5, 8}},
            {{0, 0}, {0, 3}, {-2, 6}, {2, 6}, {0, -3}},
            {{0, 0}, {1, 2}, {0, 4}, {1, 6}, {3, 7}, {6, 2}, {8, 0}, {6, -1}},
            {{0, 0}, {2, 1}, {4, 1}, {6, 0}, {3, 3}, {3, -2}, {5, -4}},
            {{0, 0}, {3, 2}, {6, 0}, {3, -2}, {1, -5}, {5, -5}},
            {{0, 0}, {1, 1}, {2, 0}, {3, -2}, {3, -4}, {4, -6}, {6, -7}, {7, -6}, {-1, 2}},
            {{0, 0}, {2, 0}, {3, 2}, {2, 4}, {0, 3}, {-1, 1}, {4, 1}, {5, 3}},
            {{0, 0}, {3, -3}, {6, -3}, {8, 0}, {4, 1}},
            {{0, 0}, {2, 2}, {4, 0}, {6, 2}, {8, 0}, {3, 4}, {5, 6}},
            {{0, 0}, {-3, 4}, {-6, 8}, {-7, 10}, {3, 2}, {6, 3}, {8, 2}, {9, 4}},
    };
    static final int[][][] LINES = {
            {{0, 1}, {1, 2}, {2, 3}},
            {{0, 1}, {1, 2}, {2, 5}, {0, 3}, {3, 4}, {4, 6}},
            {{0, 1}, {1, 2}, {3, 4}, {4, 5}, {2, 5}},
            {{0, 1}, {1, 2}, {1, 3}, {0, 4}},
            {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {1, 5}, {5, 6}, {6, 7}, {7, 0}},
            {{0, 1}, {1, 2}, {2, 3}, {1, 4}, {2, 5}, {5, 6}},
            {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {0, 4}, {2, 5}},
            {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {6, 7}, {0, 8}},
            {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 0}, {2, 6}, {6, 7}},
            {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 0}},
            {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {1, 5}, {5, 6}},
            {{0, 1}, {1, 2}, {2, 3}, {0, 4}, {4, 5}, {5, 6}, {6, 7}},
    };
    /** The room each figure may take, in degrees, and the ring's height above the horizon. */
    public static final float FIGURE_WIDTH = 17, FIGURE_HEIGHT = 15, RING_ELEVATION = 38;
    /** The signs' seals stand over their figures; the halo circles the pole above them. Degrees, sizes halved. */
    public static final float SEAL_ELEVATION = 58, SEAL_SIZE = 6.5f, HALO_ELEVATION = 76;
    /** One turn per Spirit Day (24000 ticks), about a pole tilted this far from straight up. */
    public static final float POLE_TILT = 18;

    private static final int[] STAR_COLOURS = {0xFFFFFF, 0xDDE8FF, 0xBFD4FF, 0xFFF1D6, 0xFFD9A8, 0xFFC8E8};

    /** A direction from azimuth and elevation, in degrees. */
    public static float[] dir(double azimuth, double elevation) {
        double a = Math.toRadians(azimuth), e = Math.toRadians(elevation);
        return new float[] {(float) (Math.cos(e) * Math.cos(a)), (float) Math.sin(e), (float) (Math.cos(e) * Math.sin(a))};
    }

    /** Where a sign stands round the ring, in degrees. */
    public static float azimuth(int sign) {
        return sign * 30 + 15;
    }

    /** The twelve constellations, placed round the ring, each as big as its room allows. */
    public static List<Figure> figures() {
        var out = new ArrayList<Figure>();
        for (int k = 0; k < 12; k++) {
            float[][] shape = SHAPES[k];
            float x0 = 99, x1 = -99, y0 = 99, y1 = -99;
            for (float[] p : shape) {
                x0 = Math.min(x0, p[0]);
                x1 = Math.max(x1, p[0]);
                y0 = Math.min(y0, p[1]);
                y1 = Math.max(y1, p[1]);
            }
            float scale = Math.min(FIGURE_WIDTH / (x1 - x0), FIGURE_HEIGHT / (y1 - y0)), az = azimuth(k), el = RING_ELEVATION;
            float[][] stars = new float[shape.length][];
            for (int i = 0; i < shape.length; i++) {
                float dx = (shape[i][0] - (x0 + x1) / 2) * scale, dy = (shape[i][1] - (y0 + y1) / 2) * scale;
                // spread the right-offset by 1/cos(elevation) so figures keep their shape up the dome
                stars[i] = dir(az + dx / Math.cos(Math.toRadians(el + dy)), el + dy);
            }
            out.add(new Figure(SIGNS.get(k), stars, LINES[k]));
        }
        return out;
    }

    /** The background stars: deterministic, thicker toward the nebula band, a few bright and coloured. */
    public static List<Star> stars(int count, long seed) {
        var rnd = new SplittableRandom(seed);
        var out = new ArrayList<Star>(count);
        float nx = 0, ny = (float) Math.cos(Math.toRadians(28)), nz = (float) Math.sin(Math.toRadians(28));
        while (out.size() < count) {
            double x = rnd.nextDouble(-1, 1), y = rnd.nextDouble(-1, 1), z = rnd.nextDouble(-1, 1);
            double l = Math.sqrt(x * x + y * y + z * z);
            if (l < 1e-3 || l > 1) continue;
            x /= l;
            y /= l;
            z /= l;
            if (y < -0.25) continue;                     // below the horizon nobody sees them
            double near = Math.exp(-Math.pow((x * nx + y * ny + z * nz) / .4, 2));
            if (rnd.nextDouble() > .45 + .55 * near) continue;
            double m = rnd.nextDouble();
            float size = (float) (0.35 + 1.4 * Math.pow(m, 6));
            int colour = STAR_COLOURS[m > .97 ? 3 + rnd.nextInt(3) : rnd.nextInt(3)];
            out.add(new Star((float) x, (float) y, (float) z, size, colour, (float) rnd.nextDouble(0, Math.PI * 2)));
        }
        return out;
    }

    /** How bright a star is this tick, 0.55..1: a slow, gentle twinkle. */
    public static float twinkle(float phase, float ticks, float size) {
        float speed = .05f + .03f * (phase % 1);
        float t = (float) Math.sin(ticks * speed + phase);
        return .78f + .22f * t * Math.min(1, size);
    }

    /** The chart's turn in degrees at a game time (one turn per Spirit Day). */
    public static float turn(double ticks) {
        return (float) ((ticks % SpiritRules.SPIRIT_DAY_TICKS) / SpiritRules.SPIRIT_DAY_TICKS * 360.0);
    }
}
