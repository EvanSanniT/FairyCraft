package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Tile;

/**
 * TrailRenderer and BeamRenderer: camera-facing ribbons drawn additive and full-bright.
 * A trail tapers from the projectile's head to nothing; a beam is two or three layered strips
 * (core, glow, haze), optionally jagged for lightning. Positions are camera-relative.
 */
public final class Trails {
    private Trails() {}

    public static final int TRAIL_POINTS = 8;

    /**
     * A ribbon through {@code n} points (xyz triples, head first), {@code width} wide at the head
     * and fading to zero width and alpha at the tail.
     */
    public static void ribbon(double[] pts, int n, double width, int rgb, float alpha, MeshFx.Sink out) {
        for (int i = 0; i + 1 < n; i++) {
            double t0 = i / (double) (n - 1), t1 = (i + 1) / (double) (n - 1);
            strip(pts, i, i + 1, width * (1 - t0), width * (1 - t1),
                    Materials.argb(alpha * (float) (1 - t0), rgb), Materials.argb(alpha * (float) (1 - t1), rgb), out);
        }
    }

    /** One straight beam layer from a to b. */
    public static void beam(double ax, double ay, double az, double bx, double by, double bz,
                            double width, int argb, MeshFx.Sink out) {
        double[] p = {ax, ay, az, bx, by, bz};
        strip(p, 0, 1, width, width, argb, argb, out);
    }

    private static final double[] JAG = new double[3 * 17];

    /**
     * A beam of core, glow and haze layers. With {@code jagged} the path zig-zags (lightning),
     * changing shape every {@code step} so it flickers; {@code segments} at most 16.
     */
    public static void layeredBeam(double ax, double ay, double az, double bx, double by, double bz,
                                   double width, int core, int glow, boolean jagged, long step, int segments,
                                   MeshFx.Sink out) {
        int n = Math.clamp(segments, 1, 16) + 1;
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        // A side direction perpendicular to the beam for the zig-zag.
        double sx = dz, sy = 0, sz = -dx;
        double sl = Math.sqrt(sx * sx + sz * sz);
        if (sl < 1e-6) {
            sx = 1;
            sz = 0;
            sl = 1;
        }
        long h = step * 0x9E3779B97F4A7C15L;
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1);
            double off = 0, offY = 0;
            if (jagged && i > 0 && i < n - 1) {
                h ^= h << 13;
                h ^= h >>> 7;
                h ^= h << 17;
                off = ((h & 0xffff) / 65535.0 - .5) * width * 6;
                offY = (((h >>> 16) & 0xffff) / 65535.0 - .5) * width * 6;
            }
            JAG[i * 3] = ax + dx * t + sx / sl * off;
            JAG[i * 3 + 1] = ay + dy * t + offY;
            JAG[i * 3 + 2] = az + dz * t + sz / sl * off;
        }
        double[][] layers = {{width * 4, .25}, {width * 2, .55}, {width, 1}};
        for (int l = 0; l < 3; l++) {
            int c = l == 2 ? core : glow;
            int argb = Materials.argb((float) layers[l][1], c);
            for (int i = 0; i + 1 < n; i++) strip(JAG, i, i + 1, layers[l][0], layers[l][0], argb, argb, out);
        }
    }

    private static void strip(double[] p, int i, int j, double w0, double w1, int c0, int c1, MeshFx.Sink out) {
        double x0 = p[i * 3], y0 = p[i * 3 + 1], z0 = p[i * 3 + 2];
        double x1 = p[j * 3], y1 = p[j * 3 + 1], z1 = p[j * 3 + 2];
        double tx = x1 - x0, ty = y1 - y0, tz = z1 - z0;
        // Side = tangent x (direction to the camera at the segment middle).
        double mx = -(x0 + x1) / 2, my = -(y0 + y1) / 2, mz = -(z0 + z1) / 2;
        double sx = ty * mz - tz * my, sy = tz * mx - tx * mz, sz = tx * my - ty * mx;
        double l = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (l < 1e-9) return;
        sx /= l;
        sy /= l;
        sz /= l;
        float u = Tile.WHITE.u(.5f), v = Tile.WHITE.v(.5f);
        double h0 = w0 / 2, h1 = w1 / 2;
        out.vertex((float) (x0 - sx * h0), (float) (y0 - sy * h0), (float) (z0 - sz * h0), c0, u, v, MeshFx.FULL_BRIGHT);
        out.vertex((float) (x1 - sx * h1), (float) (y1 - sy * h1), (float) (z1 - sz * h1), c1, u, v, MeshFx.FULL_BRIGHT);
        out.vertex((float) (x1 + sx * h1), (float) (y1 + sy * h1), (float) (z1 + sz * h1), c1, u, v, MeshFx.FULL_BRIGHT);
        out.vertex((float) (x0 + sx * h0), (float) (y0 + sy * h0), (float) (z0 + sz * h0), c0, u, v, MeshFx.FULL_BRIGHT);
    }
}
