package com.arcaneguilds.magic.client.fx;

/**
 * L7: the other ten moves rebuilt on the toolkit to the hero-slice standard (cel bodies, ink
 * outlines, glow cores, trails). Pure geometry: every function draws in a {@link Frame}, a local
 * basis whose origin is relative to the camera (right, up, forward in world axes).
 */
public final class MoveShapes {
    private MoveShapes() {}

    /** A local basis: origin (camera-relative) and unit right, up and forward axes. */
    public static final class Frame {
        public double ox, oy, oz;
        public final double[] r = new double[3], u = new double[3], f = new double[3];

        public Frame set(double ox, double oy, double oz, double[] r, double[] u, double[] f) {
            this.ox = ox;
            this.oy = oy;
            this.oz = oz;
            System.arraycopy(r, 0, this.r, 0, 3);
            System.arraycopy(u, 0, this.u, 0, 3);
            System.arraycopy(f, 0, this.f, 0, 3);
            return this;
        }

        /** The point at local (x, y, z) into {@code out}. */
        public double[] at(double x, double y, double z, double[] out) {
            out[0] = ox + r[0] * x + u[0] * y + f[0] * z;
            out[1] = oy + r[1] * x + u[1] * y + f[1] * z;
            out[2] = oz + r[2] * x + u[2] * y + f[2] * z;
            return out;
        }

        /** The direction of local (x, y, z) into {@code out} (not normalised). */
        public double[] dir(double x, double y, double z, double[] out) {
            out[0] = r[0] * x + u[0] * y + f[0] * z;
            out[1] = r[1] * x + u[1] * y + f[1] * z;
            out[2] = r[2] * x + u[2] * y + f[2] * z;
            return out;
        }
    }

    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], X = new double[3], Y = new double[3],
            Z = new double[3];

    /** A fixed pseudo-random number in [0, 1) for (index, salt). */
    public static double hash(long i, int salt) {
        long h = (i * 31L + salt) * 0x9E3779B97F4A7C15L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return ((h >>> 11) & 0xFFFFF) / (double) 0x100000;
    }

    private static void norm(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l < 1e-9) return;
        v[0] /= l;
        v[1] /= l;
        v[2] /= l;
    }

    private static void cross(double[] a, double[] b, double[] out) {
        double x = a[1] * b[2] - a[2] * b[1], y = a[2] * b[0] - a[0] * b[2], z = a[0] * b[1] - a[1] * b[0];
        out[0] = x;
        out[1] = y;
        out[2] = z;
    }

    // Cel body + ink for a mesh already placed in POSE.
    private static void cel(FxTarget out, FxMesh mesh, Materials.Material mat, int light, boolean clear) {
        MeshFx.body(mesh, POSE, mat, light, clear ? out.translucent() : out.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    private static void cel(FxTarget out, FxMesh mesh, Materials.Material mat, int lit, int light, boolean clear) {
        float a = clear ? mat.alpha() : 1;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(a, lit), Materials.argb(a, mat.shade()), light,
                clear ? out.translucent() : out.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    /** A tapered cel rod between two camera-relative points. */
    static void rod(FxTarget out, double[] a, double[] b, double radius, double tip, Materials.Material mat, int lit,
                    int light, boolean clear) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4) return;
        POSE.origin(a[0], a[1], a[2]).aim(dx, dy, dz).scale(radius, radius, len);
        cel(out, Primitives.prism(5, Math.max(tip, .002) / radius), mat, lit, light, clear);
    }

    /** Faceted breath expanding along the cast cone, with coiling hot edges and a bright inner core. */
    public static void dragonRoar(FxTarget out, Frame fr, double range, double halfAngle, double progress,
                                  int tint, Materials.Material material, int light) {
        double front = range * Math.min(1, .16 + progress * 2.4);
        double tail = front * Math.max(0, (progress - .5) * 1.9);
        double width = Math.tan(Math.toRadians(halfAngle));
        fr.at(0, 0, tail, A);
        fr.at(0, 0, front, B);
        rod(out, A, B, .16 + tail * width * .26, .2 + front * width * .32, material, tint, light, true);
        for (int i = 0; i < 5; i++) {
            double angle = i * Math.TAU / 5 + progress * Math.TAU;
            double r = front * width * .73;
            fr.at(Math.cos(angle) * r, Math.sin(angle) * r, front * (.82 + i * .035), B);
            fr.at(Math.cos(angle - .7) * tail * width * .42,
                    Math.sin(angle - .7) * tail * width * .42, tail, A);
            rod(out, A, B, .16, Math.max(.04, r * .17), material, tint, light, true);
        }
        fr.at(0, 0, front * .54, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(front * width * .33, front * width * .33, front * .44);
        MeshFx.glow(Primitives.prism(5, 1.8), POSE, Materials.argb(.4f, tint), out.glow());
    }

    /** Three staggered bands of iron plates roll from the shins to the shoulders. */
    public static void ironDragonScales(FxTarget out, Frame fr, double age, double duration, int light) {
        var mat = Materials.IRON;
        var plate = Primitives.prism(6, .48);
        for (int row = 0; row < 3; row++) {
            double pop = Math.clamp(Math.min((age - row * 2) / 4, (duration - age + row) / 5), 0, 1);
            if (pop <= 0) continue;
            double radius = .39 + row * .095;
            for (int i = 0; i < 6; i++) {
                double angle = (i + .5 * row) * Math.TAU / 6;
                double x = Math.cos(angle), z = Math.sin(angle);
                fr.at(x * radius, .48 + row * .49, z * radius, A);
                fr.dir(x, -.55, z, B);
                POSE.origin(A[0], A[1], A[2]).aim(B[0], B[1], B[2]).scale(.18 * pop, .24 * pop, .12 * pop);
                int lit = (i + row) % 3 == 0 ? 0xDEE5F5 : mat.lit();
                cel(out, plate, mat, lit, light, false);
            }
        }
    }

    // ---- Water Slicer ----

    /**
     * Three low crescent water blades sweeping down the lane at local {@code z}, each with a bright
     * leading edge and a spray ribbon behind it.
     */
    public static void waterSlicer(FxTarget out, Frame fr, double z, double age, int light) {
        for (int k = -1; k <= 1; k++) {
            double x = k * .9, y = -.95 + .05 * Math.sin(age * .8 + k), zz = z - Math.abs(k) * .25;
            if (zz < .2) continue;
            fr.at(x, y, zz, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.8, 1, .8);
            ElementFeel.stream(out, ElementFeel.Feel.WATER, POSE, ElementFeel.Flow.ARC, 0, 1.25, .26, .2, 0x3A9CF0, k == 0, age, k + 2, false);
            ribbon(out, fr, x, y, zz, Math.min(zz, 1.4), .5, 0x3FAAFF, .6f);
        }
    }

    // A ribbon straight back along local -z from (x, y, z).
    private static final double[] RIB = new double[Trails.TRAIL_POINTS * 3];

    private static void ribbon(FxTarget out, Frame fr, double x, double y, double z, double back, double width,
                               int rgb, float alpha) {
        if (back < .05) return;
        int n = Trails.TRAIL_POINTS;
        for (int i = 0; i < n; i++) {
            fr.at(x, y, z - back * i / (n - 1), A);
            System.arraycopy(A, 0, RIB, i * 3, 3);
        }
        Trails.ribbon(RIB, n, width, rgb, alpha, out.glow());
    }

    /** A lane marker on the ground: two glowing edge lines and faint cross ticks, local y {@code y}. */
    public static void laneMarker(FxTarget out, Frame fr, double halfWidth, double from, double to, double y, int rgb,
                                  float alpha) {
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * halfWidth, y, from, A);
            fr.at(side * halfWidth, y, to, B);
            Trails.beam(A[0], A[1], A[2], B[0], B[1], B[2], .06, Materials.argb(alpha, rgb), out.glow());
        }
        for (double z = from + 1; z < to; z += 1.5) {
            fr.at(-halfWidth, y, z, A);
            fr.at(halfWidth, y, z, B);
            Trails.beam(A[0], A[1], A[2], B[0], B[1], B[2], .03, Materials.argb(alpha * .45f, rgb), out.glow());
        }
    }

    /** A small crescent spinning in front of the hand while a blade move charges. */
    public static void handCrescent(FxTarget out, Frame fr, Materials.Material mat, int glowRgb, double age,
                                    int light) {
        fr.at(0, 0, .15, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(age * .6).scale(.45);
        FxMesh blade = Primitives.crescent(.5, 1.15, .24, .07, 10);
        cel(out, blade, mat, light, true);
        MeshFx.glow(blade, POSE, Materials.argb(.35f, glowRgb), out.glow());
    }

    /** Satan Soul in first person: three dark claws over the hand with a violet glow. */
    private static final Frame CLAW_FRAME = new Frame();

    public static void demonHand(FxTarget out, double[] elbow, double[] fist, double[] front, double age, int light) {
        for (int k = 0; k < 3; k++) SD[k] = fist[k] - elbow[k];
        norm(SD);
        cross(front, SD, X);
        norm(X);
        cross(SD, X, Y);
        demonClaw(out, CLAW_FRAME.set(fist[0], fist[1], fist[2], X, Y, SD), age, light);
    }

    public static void demonClaw(FxTarget out, Frame fr, double age, int light) {
        FxMesh claw = Primitives.crystal(1, .5, 4);
        double pulse = .3 + .2 * Math.sin(age * .3);
        for (int i = -1; i <= 1; i++) {
            fr.at(i * .07, .02, .1, A);
            fr.dir(i * .15, .1, 1, Z);
            norm(Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).scale(.045, .045, .2);
            cel(out, claw, Materials.DEMON, 0x2A0B3E, light, false);
            MeshFx.glow(claw, POSE, Materials.argb((float) pulse, 0xC77BFF), out.glow());
        }
    }

    // ---- Storm Shred ----

    /**
     * Upright pale-green wind crescents ({@code blades} of them, each a little behind the last) with
     * streaks off the tips. The server sends Storm Shred's two pulses as two strikes, so one each.
     */
    public static void stormShred(FxTarget out, Frame fr, double z, double age, int blades, int light) {
        FxMesh blade = Primitives.crescent(1.15, 1.2, .22, .09, 10);
        for (int k = 0; k < blades; k++) {
            double zz = z - k * 1.1;
            if (zz < .25) continue;
            double s = k == 0 ? 1 : .8, roll = 1.25 + k * .5;
            fr.at(0, -.1, zz, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(roll).scale(1.15 * s, 1, 1.15 * s); // the air it drags
            ElementFeel.stream(out, ElementFeel.Feel.WIND, POSE, ElementFeel.Flow.ARC, 0, 1.3, .34 * s, .26 * s, 0xBDE8D0, false, age, k * 2, false);
            fr.at(0, -.1, zz + .22 * s, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(roll).scale(s); // and the hard edge in front of it
            cel(out, blade, Materials.WIND, 0xEAFBEF, light, true);
            for (int tip = -1; tip <= 1; tip += 2) {
                double tx = Math.cos(roll) * tip * .45 * s, ty = -Math.sin(roll) * tip * .45 * s;
                ribbon(out, fr, tx, -.1 + ty, zz - .25 * s, Math.min(zz, 1.1), .1, 0xC4EBCC, .7f);
            }
        }
    }

    // ---- Tornado Shot ----

    private static final double[] HELIX = new double[Trails.TRAIL_POINTS * 3];

    /**
     * A travelling whirlwind cone (narrow end back) of spinning wind hoops with gold streaks
     * spiralling round it and a gold slug at its point.
     */
    public static void tornadoShot(FxTarget out, Frame fr, double z, double age, int light) {
        Materials.Material wind = Materials.WIND;
        FxMesh hoop = Primitives.ring(1, .07, 20, 5);
        for (int i = 0; i < 5; i++) {
            double zz = z - i * .3;
            if (zz < -1.2) break;
            double rad = .62 - i * .1;
            fr.at(0, 0, zz, A);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(age * .9 + i * .7).scale(rad, rad * .92, rad);
            cel(out, hoop, wind, i % 2 == 0 ? wind.lit() : 0xF3E2A6, light, true);
        }
        int n = Trails.TRAIL_POINTS;
        for (int s = 0; s < 3; s++) {
            for (int i = 0; i < n; i++) {
                double t = i / (double) (n - 1), zz = z - t * 1.3, rad = .6 - t * .45;
                double a = age * 1.1 + s * Math.PI * 2 / 3 + t * 4;
                fr.at(Math.cos(a) * rad, Math.sin(a) * rad, zz, A);
                System.arraycopy(A, 0, HELIX, i * 3, 3);
            }
            Trails.ribbon(HELIX, n, .09, s == 0 ? 0xFFE7A8 : 0xE0FFAF, .8f, out.glow());
        }
        bullet(out, fr, z + .1, light);
    }

    /** A gold slug pointing along the frame's forward, with a white-hot core. */
    private static void bullet(FxTarget out, Frame fr, double z, int light) {
        round(out, fr, 0, 0, z, 1, 0xFFCF7A, light);
    }

    /** A round big enough to follow with the eye: the slug, a white-hot nose and a soft halo in {@code rgb}. */
    private static void round(FxTarget out, Frame fr, double x, double y, double z, double size, int rgb, int light) {
        fr.at(x, y, z, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(.13 * size, .13 * size, .48 * size);
        cel(out, Primitives.lance(1, .5, 6, .3), Materials.GUN, light, false);
        fr.at(x, y, z + .13 * size, A);
        POSE.origin(A[0], A[1], A[2]).scale(.13 * size);
        MeshFx.glow(Primitives.sphere(1, 1), POSE, Materials.argb(1, 0xFFF7D6), out.glow());
        POSE.scale(.24 * size);
        MeshFx.glow(Primitives.sphere(1, 1), POSE, Materials.argb(.25f, rgb), out.glow());
    }

    /**
     * A shot that reads from across a field: a round at local {@code z} pulling a long bright streak, with a muzzle
     * burst while it is still near the gun. {@code x} and {@code y} shift it off the aim line.
     */
    public static void tracer(FxTarget out, Frame fr, double x, double y, double z, double size, int rgb, int light) {
        double back = Math.min(z, 4.5 * size);
        ribbon(out, fr, x, y, z, back, .3 * size, rgb, .85f);
        ribbon(out, fr, x, y, z, back * .7, .12 * size, 0xFFF7D6, 1f);
        round(out, fr, x, y, z, size, rgb, light);
        float muzzle = (float) (1 - z / 5);
        if (muzzle <= 0) return;
        fr.at(x, y, .45, A);
        for (int i = 0; i < 2; i++) {
            double r = (i == 0 ? .75 : .4) * size * (.6 + z * .12);
            POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(i * .4).scale(r, r, .05);
            MeshFx.glow(MUZZLE, POSE, Materials.argb(muzzle * (i == 0 ? .6f : .95f), i == 0 ? rgb : 0xFFF7D6), out.glow());
        }
    }

    private static final FxMesh MUZZLE = Primitives.star(6, .4);

    // ---- Homing Shot ----

    /** The bullet at local z with a gold tracer. */
    public static void homingShot(FxTarget out, Frame fr, double z, int light) {
        tracer(out, fr, 0, 0, z, 1, 0xFFCF7A, light);
    }

    /** The lock-on reticle: a spinning gold ring with four ticks, at local z. */
    public static void reticle(FxTarget out, Frame fr, double z, double age, double size, int light) {
        fr.at(0, 0, z, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).roll(age * .2).scale(size);
        FxMesh ring = Primitives.ring(1, .05, 24, 4);
        cel(out, ring, Materials.GUN, light, false);
        MeshFx.glow(ring, POSE, Materials.argb(.4f, 0xFFF7D6), out.glow());
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + age * .2, c = Math.cos(a), s = Math.sin(a);
            fr.at(c * size * 1.35, s * size * 1.35, z, A);
            fr.at(c * size * .75, s * size * .75, z, B);
            rod(out, A, B, .035 * size / .3, .012, Materials.GUN, Materials.GUN.lit(), light, false);
        }
    }

    // ---- Lightning ----

    private static final double[] PTS = new double[3 * 12], FORK = new double[3];

    /**
     * A jagged cel lightning bolt between two camera-relative points that re-rolls its zig-zag every
     * {@code step}, with two short forks and glowing ends. {@code core} and {@code edge} colour it.
     */
    public static void bolt(FxTarget out, double[] a, double[] b, double width, long step, int core, int edge,
                            int light) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < .1) return;
        int n = Math.max(3, Math.min(11, (int) (len * 1.4)));
        Z[0] = dx / len;
        Z[1] = dy / len;
        Z[2] = dz / len;
        X[0] = Z[2];
        X[1] = 0;
        X[2] = -Z[0];
        if (Math.abs(X[0]) + Math.abs(X[2]) < 1e-6) X[0] = 1;
        norm(X);
        cross(Z, X, Y);
        double amp = Math.min(.45, .12 + len * .03);
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, env = Math.sin(Math.PI * t);
            double ox = (hash(step * 13 + i, 1) - .5) * 2 * amp * env, oy = (hash(step * 13 + i, 2) - .5) * 2 * amp * env;
            for (int k = 0; k < 3; k++) PTS[i * 3 + k] = a[k] + (b[k] - a[k]) * t + X[k] * ox + Y[k] * oy;
        }
        Materials.Material mat = Materials.LIGHTNING;
        for (int i = 0; i < n; i++) {
            System.arraycopy(PTS, i * 3, A, 0, 3);
            System.arraycopy(PTS, i * 3 + 3, B, 0, 3);
            rod(out, A, B, width, width * .8, mat, core, MeshFx.FULL_BRIGHT, false);
        }
        Trails.layeredBeam(a[0], a[1], a[2], b[0], b[1], b[2], width * 1.6, core, edge, true, step, Math.min(16, n + 2),
                out.glow());
        for (int f = 0; f < 2; f++) {
            int at = 1 + (int) (hash(step, 10 + f) * (n - 2));
            double fl = .35 + .4 * hash(step, 20 + f);
            for (int k = 0; k < 3; k++) {
                A[k] = PTS[at * 3 + k];
                FORK[k] = Z[k] * fl * .6 + X[k] * (f == 0 ? fl : -fl) + Y[k] * (hash(step, 30 + f) - .5) * fl;
                B[k] = A[k] + FORK[k];
            }
            rod(out, A, B, width * .55, width * .2, mat, edge, MeshFx.FULL_BRIGHT, false);
        }
        FxMesh ball = Primitives.sphere(1, 1);
        for (double[] p : new double[][] {a, b}) {
            POSE.origin(p[0], p[1], p[2]).aim(0, 0, 1).scale(width * 2.2);
            MeshFx.glow(ball, POSE, Materials.argb(.9f, 0xFFFBEA), out.glow());
            POSE.scale(width * 4.5);
            MeshFx.glow(ball, POSE, Materials.argb(.3f, edge), out.glow());
        }
    }

    /** Sparks crawling round the hand while Lightning Magic charges: three tiny bolts. */
    public static void handSparks(FxTarget out, Frame fr, double age, long step, int light) {
        for (int i = 0; i < 3; i++) {
            double a = age * .7 + i * 2.1;
            fr.at(Math.cos(a) * .22, Math.sin(a) * .22, .1, A);
            fr.at(Math.cos(a + 1.4) * .2, Math.sin(a + 1.4) * .2, .25, B);
            double[] a2 = A.clone(), b2 = B.clone();
            bolt(out, a2, b2, .025, step + i * 7, 0xFFE680, 0xBCA0FF, light);
        }
    }

    // ---- Thunderbolt's Fate ----

    /** Card faces: Lightning, Reverse Tower, Lovers (original simple glyphs). */
    public static final int[] CARD_FACES = {0xFFD4B562, 0xFFBE816D, 0xFFA97998};

    /**
     * The three cards floating overhead, fanned at first and stacking as {@code u} goes to 1,
     * each with a glyph and a glowing edge.
     */
    public static void fateCards(FxTarget out, Frame fr, double u, double age, int light) {
        FxMesh card = Primitives.slab(1, 1, 1);
        int shown = Math.min(3, 1 + (int) (u * 3));
        for (int i = 0; i < shown; i++) {
            double spread = (i - 1) * .55 * (1 - u), bob = .05 * Math.sin(age * .25 + i);
            double x = spread, y = .95 + bob + i * .04, z = .35 + i * .03;
            double[] r = fr.dir(Math.cos((i - 1) * .3 * (1 - u)), Math.sin((i - 1) * .3 * (1 - u)), 0, X);
            norm(r);
            cross(r, fr.f, Y);
            fr.at(x, y, z, A);
            POSE.origin(A[0], A[1], A[2]).axes(r, Y, fr.f).scale(.42, .64, .03);
            cel(out, card, Materials.CARD, light, false);
            // The coloured face and its glyph on both sides, so everyone around sees them.
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 0; k < 3; k++) B[k] = A[k] + fr.f[k] * side * .018;
                POSE.origin(B[0], B[1], B[2]).axes(r, Y, fr.f).scale(.32, .52, .01);
                MeshFx.body(card, POSE, Materials.Tile.CARD, CARD_FACES[i],
                        Materials.darken(CARD_FACES[i] & 0xFFFFFF, .7f) | 0xFF000000, light, out.solid());
                for (int k = 0; k < 3; k++) B[k] = A[k] + fr.f[k] * side * .03;
                glyph(out, i, B, r, Y, light);
            }
            POSE.origin(A[0], A[1], A[2]).axes(r, Y, fr.f).scale(.5, .72, .02);
            MeshFx.glow(card, POSE, Materials.argb((float) (.15 + .25 * u), 0xFFE680), out.glow());
        }
    }

    private static final double[] G1 = new double[3], G2 = new double[3];

    // A simple ink glyph on card i at centre c (camera-relative), card axes r, up: bolt, tower, heart.
    private static void glyph(FxTarget out, int i, double[] c, double[] r, double[] up, int light) {
        double[][] seg = switch (i) {
            case 0 -> new double[][] {{.05, .18, -.04, 0}, {-.04, 0, .05, 0}, {.05, 0, -.04, -.18}};
            case 1 -> new double[][] {{-.07, -.18, -.07, .1}, {.07, -.18, .07, .1}, {-.1, .1, .1, .1}, {0, .1, 0, .2}};
            default -> new double[][] {{0, -.16, -.12, .02}, {-.12, .02, 0, .1}, {0, .1, .12, .02}, {.12, .02, 0, -.16}};
        };
        for (double[] s : seg) {
            for (int k = 0; k < 3; k++) {
                G1[k] = c[k] + r[k] * s[0] + up[k] * s[1];
                G2[k] = c[k] + r[k] * s[2] + up[k] * s[3];
            }
            rod(out, G1, G2, .018, .018, Materials.CARD, 0x3A2A22, light, false);
        }
    }

    // ---- Iron Rock Spikes ----

    /**
     * Stone spikes bursting up around the target (frame origin on the ground, up = world up),
     * leaning in to pin it, then sinking back as the hold ends. {@code age} in ticks, {@code life}
     * the hold.
     */
    public static void rockSpikes(FxTarget out, Frame fr, double age, double life, int light) {
        // Evan (2026-12-07): taller, bigger spikes that stand longer. They cage a 1.6-block ring up
        // to 3 blocks high, matching the server's hit area (SpellGeometry.SPIKES_*).
        double rise = HeroShapes.snap(age, 4), sink = age < life - 6 ? 1 : Math.max(0, (life - age) / 6);
        double k = rise * sink;
        if (k <= .01) return;
        FxMesh spike = Primitives.crystal(1, .5, 5);
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9 + hash(i, 1) * .35, rad = 1.25 + .3 * hash(i, 2);
            double h = (2.1 + 1.1 * hash(i, 3)) * k, w = .5 + .2 * hash(i, 4);
            fr.at(Math.cos(a) * rad, -.2, Math.sin(a) * rad, A);
            // Lean inward over the target.
            fr.dir(-Math.cos(a) * .4, 1, -Math.sin(a) * .4, Z);
            norm(Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).roll(hash(i, 5) * 6).scale(w, w * .85, h);
            cel(out, spike, Materials.EARTH, i % 2 == 0 ? Materials.EARTH.lit() : 0xB98252, light, false);
        }
        // Rubble chunks at the base.
        FxMesh chunk = Primitives.sphere(1, 0);
        for (int i = 0; i < 7; i++) {
            double a = i * 1.3 + .4, rad = .8 + .8 * hash(i, 6), s = (.16 + .12 * hash(i, 7)) * k;
            fr.at(Math.cos(a) * rad, -.05, Math.sin(a) * rad, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).roll(i).scale(s);
            cel(out, chunk, Materials.EARTH, 0x8E6A44, light, false);
        }
    }

    /** The tell: glowing cracks running out across the ground under the target. */
    public static void groundCracks(FxTarget out, Frame fr, double u, long seed, int glowRgb) {
        for (int c = 0; c < 6; c++) {
            double a = c * Math.PI / 3 + hash(seed + c, 1) * .5, x = 0, z = 0, reach = .3 + 1.1 * u;
            for (int s = 0; s < 4; s++) {
                double step = reach / 4;
                double na = a + (hash(seed + c * 7 + s, 2) - .5) * .9;
                double nx = x + Math.cos(na) * step, nz = z + Math.sin(na) * step;
                fr.at(x, .03, z, A);
                fr.at(nx, .03, nz, B);
                Trails.beam(A[0], A[1], A[2], B[0], B[1], B[2], .05 * (1 - s * .18),
                        Materials.argb((float) (.5 + .5 * u), glowRgb), out.glow());
                x = nx;
                z = nz;
            }
        }
    }

    // ---- Heaven's Wheel: Blumenblatt ----

    /** One sword: steel blade along +z from the hilt at (local) point, gold guard and dark grip. */
    private static void sword(FxTarget out, double[] hilt, double[] dir, double[] up, double length, int light) {
        norm(dir);
        cross(up, dir, X);
        norm(X);
        cross(dir, X, Y);
        POSE.origin(hilt[0], hilt[1], hilt[2]).axes(X, Y, dir).scale(1);
        FxMesh blade = Primitives.blade(length, .13, .035);
        cel(out, blade, Materials.STEEL, light, false);
        MeshFx.glow(blade, POSE, Materials.argb(.18f, 0xFFFFFF), out.glow());
        // Guard across the blade and a short grip behind it.
        POSE.origin(hilt[0], hilt[1], hilt[2]).axes(X, Y, dir).scale(.26, .04, .04);
        cel(out, Primitives.slab(1, 1, 1), Materials.STEEL, 0xD8B25A, light, false);
        for (int k = 0; k < 3; k++) B[k] = hilt[k] - dir[k] * .16;
        rod(out, hilt, B, .03, .03, Materials.STEEL, 0x4A3A44, light, false);
    }

    private static final double[] SD = new double[3], SU = new double[3], SH = new double[3];

    /**
     * The tell: a wheel of twelve swords behind the caster's back (frame at the eye), spinning
     * into place, blades pointing out like spokes.
     */
    public static void swordWheel(FxTarget out, Frame fr, double u, double age, int light) {
        double settle = HeroShapes.snap(u * 8, 8), radius = .55 + .45 * settle, spin = age * .12 + (1 - settle) * 2;
        int shown = Math.max(3, (int) Math.round(12 * Math.min(1, u * 1.6)));
        for (int i = 0; i < shown; i++) {
            double a = spin + i * Math.PI * 2 / 12, c = Math.cos(a), s = Math.sin(a);
            fr.at(c * radius * .45, .1 + s * radius * .45, -.75, SH);
            fr.dir(c, s, 0, SD);
            fr.dir(0, 0, 1, SU);
            sword(out, SH, SD, SU, .55 + .25 * settle, light);
        }
    }

    /** The strike: three swords fanning down the lane at local z, each with a white streak. */
    /** Blumenblatt's flying blades: Evan (Dec 11) wanted more of them, six instead of three. */
    public static final int SWORD_FAN_BLADES = 6;

    public static void swordFan(FxTarget out, Frame fr, double z, int light) {
        for (int i = 0; i < SWORD_FAN_BLADES; i++) {
            // Six blades in a V: offsets -2.5 .. 2.5, the outer ones trailing, alternately high and low.
            double k = i - (SWORD_FAN_BLADES - 1) / 2.0;
            double zz = z - Math.abs(k) * .28, x = k * .3 * Math.min(1, zz), y = (i % 2 == 0 ? .12 : -.08) + .04 * k;
            if (zz < .15) continue;
            fr.at(x, y, zz - .6, SH);
            fr.dir(k * .09, 0, 1, SD);
            fr.dir(0, 1, 0, SU);
            sword(out, SH, SD, SU, .75, light);
            ribbon(out, fr, x, y, zz - .6, Math.min(zz, 1.4), .14, 0xE6ECF4, .65f);
        }
    }

    // ---- Limbs (form parts that follow the player model) ----

    /** Offsets into a limbs array: per part, pivot x, y, z (model units) then xRot, yRot, zRot. */
    public static final int RIGHT_ARM = 0, LEFT_ARM = 6, HEAD = 12, BODY = 18, LIMB_FLOATS = 24;
    /** Players are drawn at 15/16 scale; the model's origin sits 1.501 blocks up, y pointing down. */
    public static final double PLAYER_SCALE = .9375, MODEL_Y = 1.501;

    /**
     * Where a point given in a model part's own space (model units, y down, -z forward) ends up in
     * the body frame (right, up, forward, in blocks from the feet), using the part's pivot and
     * rotation as captured this frame. Same order as vanilla: rotate X, then Y, then Z, then move to
     * the pivot.
     */
    public static double[] limbPoint(float[] limbs, int part, double lx, double ly, double lz, double[] out) {
        double a = limbs[part + 3], b = limbs[part + 4], c = limbs[part + 5];
        double ca = Math.cos(a), sa = Math.sin(a), cb = Math.cos(b), sb = Math.sin(b), cc = Math.cos(c),
                sc = Math.sin(c);
        double y1 = ly * ca - lz * sa, z1 = ly * sa + lz * ca;
        double x2 = lx * cb + z1 * sb, z2 = -lx * sb + z1 * cb;
        double x3 = x2 * cc - y1 * sc, y3 = x2 * sc + y1 * cc;
        double mx = x3 + limbs[part], my = y3 + limbs[part + 1], mz = z2 + limbs[part + 2];
        out[0] = -PLAYER_SCALE * mx / 16;
        out[1] = PLAYER_SCALE * (MODEL_Y - my / 16);
        out[2] = -PLAYER_SCALE * mz / 16;
        return out;
    }

    private static final double[] LP = new double[3];

    /** Gauntlet points on the given arm: elbow, fist and a point in front of the elbow (camera-relative). */
    public static void armPoints(Frame fr, float[] limbs, boolean leftArm, double[] elbow, double[] fist,
                                 double[] front) {
        int part = leftArm ? LEFT_ARM : RIGHT_ARM;
        double x = leftArm ? 1 : -1;
        limbPoint(limbs, part, x, 3.5, 0, LP);
        fr.at(LP[0], LP[1], LP[2], elbow);
        limbPoint(limbs, part, x, 9.5, 0, LP);
        fr.at(LP[0], LP[1], LP[2], fist);
        limbPoint(limbs, part, x, 3.5, -3, LP);
        fr.at(LP[0], LP[1], LP[2], front);
    }

    // ---- Forms ----

    /**
     * Beast Arm: Iron Bull's gauntlet. {@code elbow} and {@code fist} are camera-relative points
     * along the arm; plates overlap down the forearm, three horns jut from the knuckles and a ready
     * glow pulses on them.
     */
    public static void ironGauntlet(FxTarget out, double[] elbow, double[] fist, double[] up, double age, int light) {
        for (int k = 0; k < 3; k++) SD[k] = fist[k] - elbow[k];
        double len = Math.sqrt(SD[0] * SD[0] + SD[1] * SD[1] + SD[2] * SD[2]);
        if (len < 1e-3) return;
        norm(SD);
        cross(up, SD, X);
        norm(X);
        cross(SD, X, Y);
        FxMesh plate = Primitives.prism(6, .85);
        for (int i = 0; i < 3; i++) {
            double t = i / 3.0, r = .2 + i * .025;
            for (int k = 0; k < 3; k++) A[k] = elbow[k] + SD[k] * len * t;
            POSE.origin(A[0], A[1], A[2]).axes(X, Y, SD).scale(r, r * .9, len * .42);
            cel(out, plate, Materials.IRON, i % 2 == 0 ? Materials.IRON.lit() : 0x8C8EA0, light, false);
        }
        // Fist block and knuckle horns.
        POSE.origin(fist[0], fist[1], fist[2]).axes(X, Y, SD).scale(.34, .3, .24);
        cel(out, Primitives.slab(1, 1, 1), Materials.IRON, light, false);
        FxMesh horn = Primitives.crystal(1, .5, 4);
        double pulse = .35 + .25 * Math.sin(age * .3);
        for (int i = -1; i <= 1; i++) {
            for (int k = 0; k < 3; k++) A[k] = fist[k] + X[k] * i * .1 + SD[k] * .1 + Y[k] * .06;
            POSE.origin(A[0], A[1], A[2]).aim(SD[0] + Y[0] * .15, SD[1] + Y[1] * .15, SD[2] + Y[2] * .15)
                    .scale(.07, .07, .2 + (i == 0 ? .06 : 0));
            cel(out, horn, Materials.IRON, 0xDED5AA, light, false);
            MeshFx.glow(horn, POSE, Materials.argb((float) pulse, 0xFFE0A0), out.glow());
        }
    }

    /**
     * Satan Soul: bat wings (bones and translucent membranes) flapping slowly, two curved horns and
     * a spade-tipped tail. Frame origin at the feet, forward = body facing.
     */
    public static void satanSoul(FxTarget out, Frame fr, double age, int light) {
        demonBody(out, fr, age, light);
        demonHorns(out, fr, null, light);
    }

    // Reused on the render thread. Four transformed players should cost the same storage as one.
    private static final double[] ROOT = new double[3], WAIST = new double[3];
    private static final double[][] TIPS = new double[3][3], HORN = new double[3][3], TAIL = new double[2][3];
    private static final double[] UNIT_X = {1, 0, 0}, UNIT_Y = {0, 1, 0}, UNIT_Z = {0, 0, 1};

    /** Wings, tail and aura share the renderer's animated torso transform. */
    public static void demonBody(FxTarget out, Frame fr, double age, int light) {
        demonBody(out, fr, age, false, light);
    }

    /**
     * {@code flying}: the wings carry the mage (Satan Soul flight), so they open wide and beat
     * hard and fast instead of the slow idle flap.
     */
    public static void demonBody(FxTarget out, Frame fr, double age, boolean flying, int light) {
        Materials.Material demon = Materials.DEMON;
        double flap = flying ? .6 * Math.sin(age * .55) : .25 * Math.sin(age * .15);
        double open = flying ? .35 : 0;
        FxMesh plate = Primitives.slab(1, 1, 1);
        for (int side = -1; side <= 1; side += 2) {
            double[] root = fr.at(side * .2, 1.35, -.2, ROOT);
            for (int b = 0; b < 3; b++) {
                double spread = .55 + open + b * (.35 + open), lift = .65 - b * .45 + flap * (1 + b * .3);
                fr.at(side * (.3 + spread), 1.35 + lift, -.35 - .25 * b - .1 * Math.abs(flap), TIPS[b]);
                rod(out, root, TIPS[b], .05 - b * .008, .012, demon, 0x2A0B3E, light, false);
            }
            // Membranes between the bones (and from the last bone down to the waist).
            double[] waist = fr.at(side * .25, .95, -.25, WAIST);
            membrane(out, root, TIPS[0], TIPS[1], light);
            membrane(out, root, TIPS[1], TIPS[2], light);
            membrane(out, root, TIPS[2], waist, light);
        }
        // Tail: a swaying chain of segments ending in a spade.
        double[] prev = fr.at(0, .95, -.18, TAIL[0]);
        for (int i = 1; i <= 5; i++) {
            double t = i / 5.0, sway = Math.sin(age * .2 + t * 2.5) * .18 * t;
            double[] p = fr.at(sway, .95 - .55 * t + .35 * t * t, -.18 - .55 * t, TAIL[i % 2]);
            rod(out, prev, p, .06 - .008 * i, .045 - .006 * i, demon, demon.lit(), light, false);
            prev = p;
        }
        fr.dir(0, .3, -1, Z);
        norm(Z);
        POSE.origin(prev[0], prev[1], prev[2]).aim(Z[0], Z[1], Z[2]).roll(Math.PI / 4).scale(.14, .14, .03);
        cel(out, plate, demon, 0x2A0B3E, light, false);
        // Aura flicker round the shoulders.
        fr.at(0, 1.4, -.1, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(.6 + .03 * Math.sin(age * .5), .7, .45);
        MeshFx.glow(Primitives.sphere(1, 1), POSE, Materials.argb(.08f, 0xC77BFF), out.glow());
    }

    public static void demonHorns(FxTarget out, Frame fr, float[] limbs, int light) {
        demonHorns(out, fr, limbs, light, Materials.DEMON);
    }

    /** Step 2.12: the same horns with another material's shading (Beast Soul's are bone over brown, not purple). */
    public static void demonHorns(FxTarget out, Frame fr, float[] limbs, int light, Materials.Material demon) {
        for (int side = -1; side <= 1; side += 2) {
            // Horn: three segments curving up and back.
            double[] h0, h1, h2;
            if (limbs != null) {
                // Model x is the player's left, so the right horn (side +1) sits at model -x.
                h0 = hornPoint(fr, limbs, -side * 2.6, -7.6, -1.2, HORN[0]);
                h1 = hornPoint(fr, limbs, -side * 4.2, -10.4, -.2, HORN[1]);
                h2 = hornPoint(fr, limbs, -side * 3.9, -12.6, 2.6, HORN[2]);
            } else {
                h0 = fr.at(side * .16, 1.85, .02, HORN[0]);
                h1 = fr.at(side * .26, 2.05, -.05, HORN[1]);
                h2 = fr.at(side * .24, 2.22, -.2, HORN[2]);
            }
            rod(out, h0, h1, .055, .04, demon, 0xE8DCCB, light, false);
            rod(out, h1, h2, .04, .008, demon, 0xE8DCCB, light, false);
        }
    }

    static double[] hornPoint(Frame fr, float[] limbs, double x, double y, double z, double[] out) {
        limbPoint(limbs, HEAD, x, y, z, LP);
        return fr.at(LP[0], LP[1], LP[2], out);
    }

    private static final FxMesh.Plate WING = new FxMesh.Plate();

    // One translucent membrane triangle (as a thin plate) with an ink edge.
    private static void membrane(FxTarget out, double[] a, double[] b, double[] c, int light) {
        for (int k = 0; k < 3; k++) A[k] = (b[k] + c[k]) / 2 * .96 + a[k] * .04;
        POSE.origin(0, 0, 0).axes(UNIT_X, UNIT_Y, UNIT_Z).scale(1);
        FxMesh m = WING.set(a, b, A, c, .02);
        MeshFx.body(m, POSE, Materials.Tile.DEMON, Materials.argb(.78f, 0x5A1F7A), Materials.argb(.85f, 0x2A0B3E), light,
                out.translucent());
        MeshFx.outline(m, POSE, MeshFx.outlineWidth(.02f, POSE), Materials.INK, out.ink());
    }
}
