package com.arcaneguilds.magic.client.fx;

import java.util.HashMap;
import java.util.Map;

/**
 * Procedural low-poly primitives for spell shapes. Long shapes point along local +Z (forward), with
 * +Y up and +X right, so a caller only supplies a position and an aim. Sizes are in blocks.
 */
public final class Primitives {
    private Primitives() {}

    private static final Map<String, FxMesh> CACHE = new HashMap<>();

    /** Shared, cached primitive (meshes are immutable). Key must describe every parameter. */
    static FxMesh cached(String key, java.util.function.Supplier<FxMesh> make) {
        synchronized (CACHE) {
            FxMesh m = CACHE.get(key);
            if (m == null) {
                m = make.get();
                CACHE.put(key, m);
            }
            return m;
        }
    }

    /**
     * Lathed solid: a ring of {@code sides} vertices at each (z, radius) profile point, closed by an
     * apex wherever the radius is zero.
     */
    static FxMesh lathe(int sides, double twist, double[]... profile) {
        var b = new FxMesh.Builder();
        int[][] rings = new int[profile.length][];
        for (int p = 0; p < profile.length; p++) {
            double z = profile[p][0], r = profile[p][1];
            if (r <= 0) {
                rings[p] = new int[] {b.vertex(0, 0, z)};
                continue;
            }
            rings[p] = new int[sides];
            for (int i = 0; i < sides; i++) {
                double a = (i + twist) * Math.PI * 2 / sides;
                rings[p][i] = b.vertex(Math.cos(a) * r, Math.sin(a) * r, z);
            }
        }
        for (int p = 0; p + 1 < profile.length; p++) {
            int[] s = rings[p], t = rings[p + 1];
            for (int i = 0; i < sides; i++) {
                int j = (i + 1) % sides;
                if (s.length == 1) b.face(s[0], t[i], t[j]);
                else if (t.length == 1) b.face(s[i], s[j], t[0]);
                else b.face(s[i], s[j], t[j], t[i]);
            }
        }
        if (rings[profile.length - 1].length > 1) capFaces(b, rings[profile.length - 1]);
        if (rings[0].length > 1) capFaces(b, rings[0]);
        return b.build();
    }

    // Fan a cap polygon into triangles (orientation is fixed by build()).
    private static void capFaces(FxMesh.Builder b, int[] ring) {
        for (int i = 1; i + 1 < ring.length; i++) b.face(ring[0], ring[i], ring[i + 1]);
    }

    /** The concept-art ice lance: a long six-sided crystal, widest a fifth of the way back. */
    public static FxMesh lance(double length, double radius, int sides, double back) {
        return cached(
                "lance" + length + "/" + radius + "/" + sides + "/" + back,
                () ->
                        lathe(
                                sides,
                                0.5,
                                new double[] {-length * back, 0},
                                new double[] {0, radius},
                                new double[] {length * 0.38, radius * 0.72},
                                new double[] {length * (1 - back), 0}));
    }

    /** A stubby crystal: hexagonal prism with pointed ends, base at z=0. */
    public static FxMesh crystal(double height, double radius, int sides) {
        return cached(
                "crystal" + height + "/" + radius + "/" + sides,
                () ->
                        lathe(
                                sides,
                                0,
                                new double[] {0, 0},
                                new double[] {height * 0.15, radius},
                                new double[] {height * 0.75, radius * 0.9},
                                new double[] {height, 0}));
    }

    /** A flat sword blade with a diamond cross-section, hilt edge at z=0 and point at +Z. */
    public static FxMesh blade(double length, double width, double thick) {
        return cached(
                "blade" + length + "/" + width + "/" + thick,
                () -> {
                    var b = new FxMesh.Builder();
                    double w = width / 2, t = thick / 2;
                    int[] base = {
                        b.vertex(w * .8, 0, 0), b.vertex(0, t, 0), b.vertex(-w * .8, 0, 0), b.vertex(0, -t, 0)
                    };
                    double s = length * 0.78;
                    int[] shoulder = {b.vertex(w, 0, s), b.vertex(0, t, s), b.vertex(-w, 0, s), b.vertex(0, -t, s)};
                    int tip = b.vertex(0, 0, length);
                    for (int i = 0; i < 4; i++) {
                        int j = (i + 1) % 4;
                        b.face(base[i], base[j], shoulder[j], shoulder[i]);
                        b.face(shoulder[i], shoulder[j], tip);
                    }
                    b.face(base[0], base[1], base[2], base[3]);
                    return b.build();
                });
    }

    /** A low-poly sphere: an icosahedron split {@code detail} times (20, 80 or 320 faces). */
    public static FxMesh sphere(double radius, int detail) {
        int d = Math.clamp(detail, 0, 2);
        return cached(
                "sphere" + radius + "/" + d,
                () -> {
                    double g = (1 + Math.sqrt(5)) / 2;
                    double[][] v = {
                        {-1, g, 0}, {1, g, 0}, {-1, -g, 0}, {1, -g, 0},
                        {0, -1, g}, {0, 1, g}, {0, -1, -g}, {0, 1, -g},
                        {g, 0, -1}, {g, 0, 1}, {-g, 0, -1}, {-g, 0, 1}
                    };
                    int[][] f = {
                        {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
                        {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
                        {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
                        {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}
                    };
                    var verts = new java.util.ArrayList<double[]>(java.util.List.of(v));
                    var faces = java.util.List.of(f);
                    for (int s = 0; s < d; s++) {
                        var mid = new HashMap<Long, Integer>();
                        var next = new java.util.ArrayList<int[]>();
                        for (int[] t : faces) {
                            int a = midpoint(verts, mid, t[0], t[1]);
                            int b2 = midpoint(verts, mid, t[1], t[2]);
                            int c = midpoint(verts, mid, t[2], t[0]);
                            next.add(new int[] {t[0], a, c});
                            next.add(new int[] {t[1], b2, a});
                            next.add(new int[] {t[2], c, b2});
                            next.add(new int[] {a, b2, c});
                        }
                        faces = next;
                    }
                    var b = new FxMesh.Builder();
                    for (double[] p : verts) {
                        double l = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
                        b.vertex(p[0] / l * radius, p[1] / l * radius, p[2] / l * radius);
                    }
                    for (int[] t : faces) b.face(t);
                    return b.build();
                });
    }

    private static int midpoint(java.util.List<double[]> verts, Map<Long, Integer> mid, int a, int b) {
        long key = Math.min(a, b) * 100000L + Math.max(a, b);
        Integer known = mid.get(key);
        if (known != null) return known;
        double[] p = verts.get(a), q = verts.get(b);
        verts.add(new double[] {(p[0] + q[0]) / 2, (p[1] + q[1]) / 2, (p[2] + q[2]) / 2});
        mid.put(key, verts.size() - 1);
        return verts.size() - 1;
    }

    /** A torus lying in the XY plane (it faces +Z), for shockwave rings and halos. */
    public static FxMesh ring(double radius, double tube, int segments, int tubeSides) {
        return cached(
                "ring" + radius + "/" + tube + "/" + segments + "/" + tubeSides,
                () -> {
                    var b = new FxMesh.Builder();
                    int[][] idx = new int[segments][tubeSides];
                    for (int i = 0; i < segments; i++) {
                        double a = i * Math.PI * 2 / segments;
                        for (int j = 0; j < tubeSides; j++) {
                            double t = j * Math.PI * 2 / tubeSides;
                            double r = radius + Math.cos(t) * tube;
                            idx[i][j] = b.vertex(Math.cos(a) * r, Math.sin(a) * r, Math.sin(t) * tube);
                        }
                    }
                    for (int i = 0; i < segments; i++)
                        for (int j = 0; j < tubeSides; j++) {
                            int i2 = (i + 1) % segments, j2 = (j + 1) % tubeSides;
                            b.face(idx[i][j], idx[i2][j], idx[i2][j2], idx[i][j2]);
                        }
                    // A torus is not convex: orient each quad against its own tube centre instead.
                    return orientTorus(b.buildAsIs(), radius, segments, tubeSides);
                });
    }

    private static FxMesh orientTorus(FxMesh m, double radius, int segments, int tubeSides) {
        var b = new FxMesh.Builder();
        for (int v = 0; v < m.vertexCount(); v++) b.vertex(m.pos[v * 3], m.pos[v * 3 + 1], m.pos[v * 3 + 2]);
        for (int[] f : m.faces) {
            double cx = 0, cy = 0, cz = 0;
            for (int v : f) {
                cx += m.pos[v * 3];
                cy += m.pos[v * 3 + 1];
                cz += m.pos[v * 3 + 2];
            }
            cx /= f.length;
            cy /= f.length;
            cz /= f.length;
            double a = Math.atan2(cy, cx);
            double tx = Math.cos(a) * radius, ty = Math.sin(a) * radius;
            // Normal of the quad as wound.
            int p0 = f[0] * 3, p1 = f[1] * 3, p2 = f[2] * 3;
            double ux = m.pos[p1] - m.pos[p0], uy = m.pos[p1 + 1] - m.pos[p0 + 1], uz = m.pos[p1 + 2] - m.pos[p0 + 2];
            double vx = m.pos[p2] - m.pos[p0], vy = m.pos[p2 + 1] - m.pos[p0 + 1], vz = m.pos[p2 + 2] - m.pos[p0 + 2];
            double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
            if (nx * (cx - tx) + ny * (cy - ty) + nz * cz < 0) b.face(f[3], f[2], f[1], f[0]);
            else b.face(f);
        }
        return b.buildAsIs();
    }

    /** A box, centred on X and Y, from z=-depth/2 to +depth/2. */
    public static FxMesh slab(double width, double height, double depth) {
        return cached(
                "slab" + width + "/" + height + "/" + depth,
                () -> {
                    var b = new FxMesh.Builder();
                    box(b, 0, 0, 0, width / 2, height / 2, depth / 2);
                    return b.build();
                });
    }

    private static void box(FxMesh.Builder b, double x, double y, double z, double hx, double hy, double hz) {
        int[] c = new int[8];
        for (int i = 0; i < 8; i++)
            c[i] = b.vertex(x + ((i & 1) == 0 ? -hx : hx), y + ((i & 2) == 0 ? -hy : hy), z + ((i & 4) == 0 ? -hz : hz));
        b.face(c[0], c[1], c[3], c[2]).face(c[4], c[5], c[7], c[6]);
        b.face(c[0], c[1], c[5], c[4]).face(c[2], c[3], c[7], c[6]);
        b.face(c[0], c[2], c[6], c[4]).face(c[1], c[3], c[7], c[5]);
        b.group();
    }

    /**
     * A rock or ice wall: a row of five-sided columns with pointed tops, standing on y=0, spread
     * along X and centred. Heights vary by a fixed seed so the same wall always looks the same.
     */
    public static FxMesh wall(double width, double height, double depth, int columns, long seed) {
        return cached(
                "wall" + width + "/" + height + "/" + depth + "/" + columns + "/" + seed,
                () -> {
                    var rnd = new java.util.Random(seed);
                    var b = new FxMesh.Builder();
                    double step = width / columns, r = Math.min(step * 0.62, depth / 2);
                    for (int i = 0; i < columns; i++) {
                        double x = -width / 2 + step * (i + 0.5);
                        double h = height * (0.78 + rnd.nextDouble() * 0.32);
                        double spin = rnd.nextDouble();
                        int[] lo = new int[5], hi = new int[5];
                        for (int k = 0; k < 5; k++) {
                            double a = (k + spin) * Math.PI * 2 / 5;
                            double rr = r * (0.9 + 0.2 * rnd.nextDouble());
                            lo[k] = b.vertex(x + Math.cos(a) * rr, 0, Math.sin(a) * rr);
                            hi[k] = b.vertex(x + Math.cos(a) * rr * 0.86, h, Math.sin(a) * rr * 0.86);
                        }
                        int top = b.vertex(x, h + r * 1.3, 0);
                        for (int k = 0; k < 5; k++) {
                            int j = (k + 1) % 5;
                            b.face(lo[k], lo[j], hi[j], hi[k]);
                            b.face(hi[k], hi[j], top);
                        }
                        b.face(lo[0], lo[1], lo[2]).face(lo[0], lo[2], lo[3]).face(lo[0], lo[3], lo[4]);
                        b.group();
                    }
                    return b.build();
                });
    }

    /**
     * A leaf-shaped petal in the XY plane pointing up (+Y), with a ridge of {@code thick} on both
     * faces. Shields fan several of these around their centre.
     */
    public static FxMesh petal(double length, double width, double thick) {
        return cached(
                "petal" + length + "/" + width + "/" + thick,
                () -> {
                    var b = new FxMesh.Builder();
                    int base = b.vertex(0, 0, 0), tip = b.vertex(0, length, 0);
                    int left = b.vertex(-width / 2, length * 0.45, 0), right = b.vertex(width / 2, length * 0.45, 0);
                    int front = b.vertex(0, length * 0.42, thick / 2), backV = b.vertex(0, length * 0.42, -thick / 2);
                    b.face(base, right, front).face(right, tip, front).face(tip, left, front).face(left, base, front);
                    b.face(base, backV, right).face(right, backV, tip).face(tip, backV, left).face(left, backV, base);
                    return b.build();
                });
    }

    /**
     * A crescent blade lying in the XZ plane: an arc of radius {@code radius} whose middle leads at
     * the origin (+Z is the way it flies) and whose tips sweep back {@code halfAngle} radians each
     * way. Diamond cross-section, widest ({@code width}) in the middle, {@code thick} tall, tapering
     * to points. Each segment is its own small solid so the winding stays right on the curve.
     */
    public static FxMesh crescent(double radius, double halfAngle, double width, double thick, int segments) {
        return cached(
                "crescent" + radius + "/" + halfAngle + "/" + width + "/" + thick + "/" + segments,
                () -> {
                    var b = new FxMesh.Builder();
                    double[][] ring = new double[segments + 1][];
                    for (int i = 0; i <= segments; i++) {
                        double t = -1 + 2.0 * i / segments, a = t * halfAngle;
                        double w = Math.max(.04, Math.pow(Math.cos(t * Math.PI / 2), .7));
                        double px = Math.sin(a) * radius, pz = (Math.cos(a) - 1) * radius;
                        double nx = Math.sin(a), nz = Math.cos(a);
                        ring[i] = new double[] {px, pz, nx, nz, w};
                    }
                    for (int i = 0; i < segments; i++) {
                        int[][] v = new int[2][4];
                        for (int e = 0; e < 2; e++) {
                            double[] q = ring[i + e];
                            double hw = width * q[4] / 2, ht = thick * q[4] / 2;
                            v[e][0] = b.vertex(q[0] + q[2] * hw, 0, q[1] + q[3] * hw); // leading edge
                            v[e][1] = b.vertex(q[0], ht, q[1]);
                            v[e][2] = b.vertex(q[0] - q[2] * hw * .6, 0, q[1] - q[3] * hw * .6); // back edge
                            v[e][3] = b.vertex(q[0], -ht, q[1]);
                        }
                        for (int k = 0; k < 4; k++) {
                            int j = (k + 1) % 4;
                            b.face(v[0][k], v[0][j], v[1][j], v[1][k]);
                        }
                        b.face(v[0][0], v[0][1], v[0][2], v[0][3]);
                        b.face(v[1][0], v[1][1], v[1][2], v[1][3]);
                        b.group();
                    }
                    return b.build();
                });
    }

    /**
     * A flat star in the XY plane, {@code points} tips at radius 1 and notches at {@code inner}, one unit thick
     * along Z (from -0.5 to 0.5): Heavenly Body's star disc and orbiting stars (step 2.20).
     */
    public static FxMesh star(int points, double inner) {
        return cached(
                "star" + points + "/" + inner,
                () -> {
                    var b = new FxMesh.Builder();
                    int n = points * 2;
                    int[] top = new int[n], bottom = new int[n];
                    for (int i = 0; i < n; i++) {
                        double a = Math.PI / 2 + i * Math.PI / points, r = i % 2 == 0 ? 1 : inner;
                        top[i] = b.vertex(Math.cos(a) * r, Math.sin(a) * r, .5);
                        bottom[i] = b.vertex(Math.cos(a) * r, Math.sin(a) * r, -.5);
                    }
                    int ct = b.vertex(0, 0, .5), cb = b.vertex(0, 0, -.5);
                    for (int i = 0; i < n; i++) {
                        int j = (i + 1) % n;
                        b.face(ct, top[i], top[j]);
                        b.face(cb, bottom[j], bottom[i]);
                        b.face(top[i], bottom[i], bottom[j], top[j]);
                    }
                    return b.build();
                });
    }

    /** A tapered prism along +Z from radius 1 at z=0 to {@code taper} at z=1 (legacy rods, beams). */
    public static FxMesh prism(int sides, double taper) {
        double t = Math.max(0.001, Math.round(taper * 64) / 64.0);
        return cached("prism" + sides + "/" + t, () -> lathe(sides, 0.5, new double[] {0, 1}, new double[] {1, t}));
    }

    /** Looks up a primitive by its JSON name with parameters from a model part. */
    public static FxMesh byName(String shape, java.util.function.ToDoubleBiFunction<String, Double> p) {
        return switch (shape) {
            case "lance" -> lance(p.applyAsDouble("length", 1.7), p.applyAsDouble("radius", .18),
                    (int) p.applyAsDouble("sides", 6.0), p.applyAsDouble("back", .22));
            case "crystal" -> crystal(p.applyAsDouble("length", 1.0), p.applyAsDouble("radius", .2),
                    (int) p.applyAsDouble("sides", 6.0));
            case "blade" -> blade(p.applyAsDouble("length", 1.2), p.applyAsDouble("width", .22),
                    p.applyAsDouble("thick", .05));
            case "sphere" -> sphere(p.applyAsDouble("radius", .3), (int) p.applyAsDouble("detail", 1.0));
            case "ring" -> ring(p.applyAsDouble("radius", 1.0), p.applyAsDouble("tube", .06),
                    (int) p.applyAsDouble("segments", 24.0), (int) p.applyAsDouble("sides", 4.0));
            case "slab" -> slab(p.applyAsDouble("width", 1.0), p.applyAsDouble("height", 1.0),
                    p.applyAsDouble("depth", .2));
            case "wall" -> wall(p.applyAsDouble("width", 3.0), p.applyAsDouble("height", 2.0),
                    p.applyAsDouble("depth", .9), (int) p.applyAsDouble("columns", 5.0),
                    (long) p.applyAsDouble("seed", 1.0));
            case "petal" -> petal(p.applyAsDouble("length", 1.4), p.applyAsDouble("width", .46),
                    p.applyAsDouble("thick", .06));
            case "prism" -> prism((int) p.applyAsDouble("sides", 4.0), p.applyAsDouble("taper", 1.0));
            default -> throw new IllegalArgumentException("Unknown spell shape " + shape);
        };
    }
}
