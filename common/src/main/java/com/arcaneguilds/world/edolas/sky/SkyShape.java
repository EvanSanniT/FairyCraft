package com.arcaneguilds.world.edolas.sky;

/**
 * E3.5: the shape of a floating island, as pure maths so it can be tested. An island is a wobbly disc of
 * {@code radius} with a flat top (where the buildings stand), a soft rim that dips a few blocks, and an underside
 * that hangs down like an upturned cone, up to {@code depth} blocks below the top.
 *
 * <p>Offsets are from the island's centre on its top surface. {@link #top} and {@link #bottom} return
 * {@link #NONE} outside the island.
 */
public record SkyShape(int radius, int depth, long seed, int flat) {
    public static final int NONE = Integer.MIN_VALUE;

    /** An island with a flat top out to 85% of its radius. */
    public static SkyShape of(int radius, int depth, long seed) {
        return new SkyShape(radius, depth, seed, (int) (radius * 0.85));
    }

    /** The edge radius in the direction (dx, dz): the plain radius with a slow wobble, never below 80% of it. */
    public double edge(double dx, double dz) {
        double a = Math.atan2(dz, dx);
        double p = (seed % 997) * 0.01;
        return radius * (1 + 0.08 * Math.sin(3 * a + p) + 0.05 * Math.sin(7 * a + 2 * p) + 0.03 * Math.sin(13 * a + 3 * p));
    }

    /** How far out (dx, dz) is, from 0 at the centre to 1 at the edge; above 1 is outside. */
    public double reach(int dx, int dz) {
        if (dx == 0 && dz == 0) return 0;
        return Math.sqrt((double) dx * dx + (double) dz * dz) / edge(dx, dz);
    }

    /** The top surface's y offset at (dx, dz): 0 on the flat, dipping to -3 at the rim. */
    public int top(int dx, int dz) {
        double t = reach(dx, dz);
        if (t > 1) return NONE;
        double d = Math.sqrt((double) dx * dx + (double) dz * dz);
        if (d <= flat) return 0;
        double s = (t - flat / edge(dx, dz)) / Math.max(1e-6, 1 - flat / edge(dx, dz));
        return -(int) Math.round(3 * Math.max(0, Math.min(1, s)));
    }

    /** The lowest solid block's y offset at (dx, dz) (negative): a cone with lumps, at least 2 below the top. */
    public int bottom(int dx, int dz) {
        int top = top(dx, dz);
        if (top == NONE) return NONE;
        double t = reach(dx, dz);
        double cone = depth * Math.pow(Math.max(0, 1 - t), 1.4);
        double lump = 3 * noise(dx / 9.0, dz / 9.0) + 2 * noise(dx / 4.0 + 50, dz / 4.0 + 50);
        int b = top - 2 - (int) Math.round(Math.max(0, cone + lump * (1 - t)));
        return Math.min(b, top - 2);
    }

    /** Smooth value noise in [-1, 1]. */
    double noise(double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0;
        double sx = fx * fx * (3 - 2 * fx), sz = fz * fz * (3 - 2 * fz);
        double a = hash(x0, z0), b = hash(x0 + 1, z0), c = hash(x0, z0 + 1), d = hash(x0 + 1, z0 + 1);
        return (a + (b - a) * sx) + ((c + (d - c) * sx) - (a + (b - a) * sx)) * sz;
    }

    /** A stable hash of a cell, in [-1, 1]. */
    double hash(int x, int z) {
        long h = seed * 0x9E3779B97F4A7C15L + x * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return ((h >>> 11) * 0x1.0p-53) * 2 - 1;
    }

    /** A stable 0..n-1 pick for a column (ore, flowers, trees). */
    public int pick(int dx, int dz, int n) {
        return (int) Math.floor((hash(dx * 31 + 7, dz * 17 - 3) + 1) / 2 * n) % n;
    }
}
