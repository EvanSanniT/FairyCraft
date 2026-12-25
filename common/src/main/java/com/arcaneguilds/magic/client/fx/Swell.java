package com.arcaneguilds.magic.client.fx;

/**
 * Slayer attacks are big (Evan, Dec 25 2026: "more expansive and just bigger ... they revert back to looking pretty
 * small"). While a Slayer's attack is being drawn, every flame and solid part of it is moved outward from the line
 * the spell travels along and drawn larger, and it keeps swelling until it burns out instead of shrinking away.
 * How far the spell reaches is left alone, so what a player sees still ends where the hit ends. Render thread only.
 */
public final class Swell {
    private Swell() {}

    /** Attacks along a line: the flames, and how far they stand off the line. */
    public static final double LINE = 1.75;
    /** A breath: its cone really is this wide (a Roar hits 24 degrees to each side). */
    public static final double CONE = 1.85;
    /** Attacks over an area: the flames and their height grow, the edge stays close to the true radius. */
    public static final double AREA = 1.5, AREA_EDGE = 1.12;
    /** Closer to the eye than this a mage's own flames keep their size, so they never hide the fight. */
    private static final double NEAR = 1.2, FAR = 3.6;
    private static final double BURN_OUT = .22;

    private static boolean on, own;
    private static double ox, oy, oz, ax, ay, az, out, along, size, last;

    /**
     * @param area true when the spell covers ground round a spot, false when it travels along the axis
     * @param ownView true for the mage's own spell seen through their own eyes: it grows less, and what is right in
     *     front of them is drawn smaller, because the foe has to stay in view
     * @param u how far the spell is through its time, 0 to 1
     */
    public static void begin(double x, double y, double z, double dx, double dy, double dz, boolean area, double grow,
                             double u, boolean ownView) {
        double l = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double open = Math.min(1, u * 1.6), swell = .8 + .3 * open * (2 - open);
        on = true;
        ox = x;
        oy = y;
        oz = z;
        ax = area ? 0 : dx / l;
        ay = area ? 1 : dy / l;
        az = area ? 0 : dz / l;
        own = ownView;
        if (own) grow = 1 + (grow - 1) * .4;
        size = Math.max(1, grow * swell);
        out = area ? AREA_EDGE : size;
        along = area ? size : 1;
        last = Math.clamp((1 - u) / BURN_OUT, 0, 1);
    }

    public static void end() {
        on = false;
    }

    /** Fade of the flames while the spell burns out. */
    static float fade() {
        return on ? (float) last : 1;
    }

    /** The soft light grows with the flames, but thinner, so it lights them up instead of washing them out. */
    static int light(int argb) {
        if (!on) return argb;
        int a = (int) ((argb >>> 24) * .45 * last);
        return a << 24 | argb & 0xFFFFFF;
    }

    /** Moves a camera-relative point to where it belongs in the bigger spell; returns how much larger to draw it. */
    static double place(double[] p) {
        if (!on) return 1;
        double far = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
        double k = Math.clamp((far - NEAR) / (FAR - NEAR), 0, 1);
        double x = p[0] - ox, y = p[1] - oy, z = p[2] - oz, t = x * ax + y * ay + z * az;
        double side = 1 + (out - 1) * k, up = t > 0 ? 1 + (along - 1) * k : 1;
        double sx = x - t * ax, sy = y - t * ay, sz = z - t * az;
        p[0] = ox + t * ax * up + sx * side;
        // What lies below the line stays above the floor it was drawn on.
        p[1] = oy + t * ay * up + (sy > 0 ? sy * side : sy);
        p[2] = oz + t * az * up + sz * side;
        return (1 + (size - 1) * k) * (own ? Math.clamp(far / 4, .5, 1) : 1);
    }

    private static final double[] AT = new double[3];

    /** Applies the same to every corner of a solid part whose own origin is at (x, y, z). */
    static void solid(double[] world, int corners, double x, double y, double z) {
        if (!on) return;
        AT[0] = x;
        AT[1] = y;
        AT[2] = z;
        double k = place(AT) * (.15 + .85 * last);
        if (own) k *= Math.clamp(Math.sqrt(x * x + y * y + z * z) / 6, .4, 1);
        for (int v = 0; v < corners; v++) {
            world[v * 3] = AT[0] + (world[v * 3] - x) * k;
            world[v * 3 + 1] = AT[1] + (world[v * 3 + 1] - y) * k;
            world[v * 3 + 2] = AT[2] + (world[v * 3 + 2] - z) * k;
        }
    }
}
