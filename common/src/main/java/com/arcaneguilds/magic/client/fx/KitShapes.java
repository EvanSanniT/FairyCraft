package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Step 1.3: the nine second moves (and new slot 1 moves) on the same toolkit as {@link MoveShapes}:
 * cel bodies, ink outlines, glow cores and trails. Pure geometry; every function draws in a
 * {@link Frame} (camera-relative origin, right, up and forward axes) or at camera-relative points.
 * Sizes match the server's hit areas (vfx-specs.md: "gameplay wins").
 */
public final class KitShapes {
    private KitShapes() {}

    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], C = new double[3], D = new double[3],
            X = new double[3], Y = new double[3], Z = new double[3];
    private static final double[] UP = {0, 1, 0};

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

    private static void cel(FxTarget out, FxMesh mesh, Materials.Material mat, int lit, int light, boolean clear) {
        float a = clear ? mat.alpha() : 1;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(a, lit), Materials.argb(a, mat.shade()), light,
                clear ? out.translucent() : out.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    private static void beam(FxTarget out, double[] a, double[] b, double width, int argb) {
        Trails.beam(a[0], a[1], a[2], b[0], b[1], b[2], width, argb, out.glow());
    }

    private static final double[] RIB = new double[Trails.TRAIL_POINTS * 3];

    /** A ribbon from head point h straight back along -dir (unit), {@code back} long. */
    private static void tail(FxTarget out, double[] h, double[] dir, double back, double width, int rgb, float alpha) {
        if (back < .05) return;
        int n = Trails.TRAIL_POINTS;
        for (int i = 0; i < n; i++)
            for (int k = 0; k < 3; k++) RIB[i * 3 + k] = h[k] - dir[k] * back * i / (n - 1);
        Trails.ribbon(RIB, n, width, rgb, alpha, out.glow());
    }

    // ---- Ice-Make: Lance ----

    /**
     * The tell: shards of ice spiralling in to the hands (frame at the hand, forward = aim) and a
     * frost glow growing between them.
     */
    public static void lanceTell(FxTarget out, Frame fr, double u, double age, int light) {
        FxMesh shard = Primitives.crystal(1, .45, 5);
        for (int i = 0; i < 6; i++) {
            double a = age * .35 + i * Math.PI / 3, r = .55 * (1 - u) + .12;
            fr.at(Math.cos(a) * r, Math.sin(a) * r, .1 + (i % 2) * .05, A);
            fr.dir(-Math.cos(a), -Math.sin(a), .3, Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).roll(i).scale(.06, .06, .18);
            cel(out, shard, Materials.ICE, Materials.ICE.lit(), light, false);
        }
        fr.at(0, 0, .12, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(.1 + .18 * u);
        MeshFx.glow(Primitives.sphere(1, 1), POSE, Materials.argb((float) (.25 + .4 * u), 0xE7FAFF), out.glow());
    }

    /**
     * Three tapered crystal lances in a slight spread that converge on the target at local z =
     * {@code len}; {@code s} (0..1) is how far they have flown. Frost ribbons trail them.
     */
    public static void lances(FxTarget out, Frame fr, double len, double s, int light) {
        FxMesh lance = Primitives.lance(1.25, .13, 6, .2);
        double z = len * s;
        for (int k = -1; k <= 1; k++) {
            double spread = .7 * k * (1 - s), lift = (k == 0 ? .35 : 0) * (1 - s);
            fr.at(spread, lift, z - Math.abs(k) * .3, A);
            // Each lance points at where it will meet the others: the target.
            fr.at(0, 0, len, B);
            for (int i = 0; i < 3; i++) Z[i] = B[i] - A[i];
            norm(Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).roll(k * .7).scale(1);
            cel(out, lance, Materials.ICE_GLASS, Materials.ICE_GLASS.lit(), light, true);
            MeshFx.glow(lance, POSE, Materials.argb(.3f, 0xE7FAFF), out.glow());
            tail(out, A, Z, Math.min(z, 1.6), .16, 0xBDEFFF, .7f);
        }
    }

    // ---- Water Lock ----

    /**
     * The sphere of water round the trapped foe (centre at its body): a glossy translucent bubble
     * with a turning caustic band and bubbles rising inside; it wobbles in, holds, then pops.
     */
    public static void waterSphere(FxTarget out, double cx, double cy, double cz, double radius, double age,
                                   double life, int light) {
        if (age >= life) return;
        double grow = HeroShapes.snap(age, 5), end = age > life - 4 ? Math.max(0, (life - age) / 4) : 1;
        double r = radius * grow * (end < 1 ? 1 + .25 * (1 - end) : 1);
        if (r < .05) return;
        double wobble = .04 * Math.sin(age * .7);
        FxMesh ball = Primitives.sphere(1, 2);
        POSE.origin(cx, cy, cz).aim(0, 0, 1).roll(age * .05).scale(r * (1 + wobble), r * (1 - wobble), r);
        MeshFx.body(ball, POSE, Materials.Tile.WATER, Materials.argb(.42f * (float) end, 0x7CCBFF),
                Materials.argb(.5f * (float) end, 0x2A6FC2), light, out.translucent());
        MeshFx.outline(ball, POSE, MeshFx.outlineWidth(.025f, POSE), Materials.INK, out.ink());
        POSE.scale(r * 1.06);
        MeshFx.glow(ball, POSE, Materials.argb(.12f * (float) end, 0xAAFCF0), out.glow());
        // A caustic band turning round the bubble.
        FxMesh band = Primitives.ring(1, .03, 24, 4);
        for (int i = 0; i < 2; i++) {
            double tilt = age * .09 + i * 1.6;
            Z[0] = Math.sin(tilt);
            Z[1] = Math.cos(tilt) * .6 + .4;
            Z[2] = Math.cos(tilt + i);
            norm(Z);
            POSE.origin(cx, cy, cz).aim(Z[0], Z[1], Z[2]).scale(r * .98);
            MeshFx.glow(band, POSE, Materials.argb(.35f * (float) end, 0xAAFCF0), out.glow());
        }
        // Bubbles rising inside.
        FxMesh bubble = Primitives.sphere(1, 0);
        for (int i = 0; i < 7; i++) {
            double t = ((age * .045 + MoveShapes.hash(i, 1)) % 1), a = MoveShapes.hash(i, 2) * Math.PI * 2;
            double rr = r * .55 * MoveShapes.hash(i, 3);
            POSE.origin(cx + Math.cos(a) * rr, cy - r * .7 + r * 1.4 * t, cz + Math.sin(a) * rr).aim(0, 0, 1)
                    .scale(.035 + .03 * MoveShapes.hash(i, 4));
            MeshFx.glow(bubble, POSE, Materials.argb(.7f * (float) end, 0xE6FBFF), out.glow());
        }
    }

    /** The ribbon of water whipping from the hand to the foe in the first ticks. */
    public static void waterWhip(FxTarget out, double[] hand, double[] target, double age, int light) {
        double s = Math.min(1, age / 3), fade = age < 4 ? 1 : Math.max(0, 1 - (age - 4) / 4);
        if (fade <= 0) return;
        for (int k = 0; k < 3; k++) B[k] = hand[k] + (target[k] - hand[k]) * s;
        for (int k = 0; k < 3; k++) Z[k] = B[k] - hand[k];
        double len = Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]);
        if (len < .05) return;
        norm(Z);
        tail(out, B, Z, len, .22, 0x7CCBFF, .85f * (float) fade);
        tail(out, B, Z, len, .09, 0xAAFCF0, (float) fade);
    }

    // ---- Purple Net ----

    /**
     * Purple Net round the caster (frame on the ground at the feet, up = world up): a ring of
     * violet flames at {@code radius}, a glowing net laced across the disc, and a distinct outer
     * violet ring marking the boundary.
     */
    public static void purpleNet(FxTarget out, Frame fr, double radius, double age, double life, int light) {
        purpleNet(out, fr, radius, age, life, light, NET_FLAME.lit(), 0xDC91FF, true);
    }

    public static void purpleNet(FxTarget out, Frame fr, double radius, double age, double life, int light,
                                 int flameRgb, int ringRgb) {
        // Stink Flame retains its original highlights as well as its own flame and ring.
        purpleNet(out, fr, radius, age, life, light, flameRgb, ringRgb, false);
    }

    public static final Materials.Material NET_FLAME = new Materials.Material("purple_flame",
            Materials.PURPLE_FLAME.tile(), 0xB04BFF, 0x632495, 0xEBC4FF, 1f, .03f);

    public static void purpleNet(FxTarget out, Frame fr, double radius, double age, double life, int light,
                                 int flameRgb, int ringRgb, boolean violet) {
        if (age >= life) return;
        double rise = HeroShapes.snap(age, 3), fade = age > life - 10 ? Math.max(0, (life - age) / 10) : 1;
        double flare = age > life - 10 ? 1 + .6 * Math.sin(Math.PI * (1 - fade)) : 1;
        FxMesh flame = Primitives.crystal(1, .5, 5);
        int glow = violet ? NET_FLAME.glow() : 0xFFDD92;
        int rim = violet ? ringRgb : 0xFF9944;
        int netRgb = violet ? ringRgb : flameRgb;
        Materials.Material flameMat = (violet ? NET_FLAME : Materials.PURPLE_FLAME).tinted(0xFF000000 | flameRgb);
        int n = 18;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n, h = (.55 + .35 * MoveShapes.hash(i, 1)
                    + .12 * Math.sin(age * .6 + i)) * rise * fade * flare;
            if (h < .03) continue;
            fr.at(Math.cos(a) * radius * .92, 0, Math.sin(a) * radius * .92, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).roll(a + age * .1).scale(.16, .16, h);
            cel(out, flame, flameMat, i % 2 == 0 ? flameMat.lit() : Materials.darken(flameRgb, .76f), light, false);
            POSE.scale(.24, .24, h * .7);
            MeshFx.glow(flame, POSE, Materials.argb(.35f * (float) fade, glow), out.glow());
        }
        // Distinct outer perimeter ring framing the purple barrier.
        float alpha = (float) (.85 * rise * fade);
        for (int i = 0; i < n * 2; i++) {
            double a0 = i * Math.PI / n, a1 = (i + 1) * Math.PI / n;
            fr.at(Math.cos(a0) * radius, .06, Math.sin(a0) * radius, A);
            fr.at(Math.cos(a1) * radius, .06, Math.sin(a1) * radius, B);
            beam(out, A, B, .11, Materials.argb(alpha, ringRgb));
            fr.at(Math.cos(a0) * (radius + .1), .05, Math.sin(a0) * (radius + .1), A);
            fr.at(Math.cos(a1) * (radius + .1), .05, Math.sin(a1) * (radius + .1), B);
            beam(out, A, B, .05, Materials.argb(alpha * .6f, rim));
        }
        // The net: two sets of lines laced across the disc, clipped to the circle.
        double step = radius / 3.2, spin = .35 + age * .01;
        for (int set = 0; set < 2; set++) {
            double ang = spin + set * Math.PI / 2.6, ca = Math.cos(ang), sa = Math.sin(ang);
            for (double o = -radius + step * .5; o < radius; o += step) {
                double half = Math.sqrt(Math.max(0, radius * radius - o * o)) * rise;
                if (half < .1) continue;
                fr.at(-sa * o + ca * -half, .06, ca * o + sa * -half, A);
                fr.at(-sa * o + ca * half, .06, ca * o + sa * half, B);
                beam(out, A, B, .05, Materials.argb(alpha * .7f, netRgb));
            }
        }
    }

    // ---- Storm Mail ----

    /**
     * Storm Mail round the body (frame at the feet, up = world up): two counter-rotating
     * translucent wind bands with streaks running round them. It winds up at the start and
     * unwinds and blows away over the last ticks.
     */
    public static void stormMail(FxTarget out, Frame fr, double age, double life, int light) {
        if (age >= life) return;
        double wind = HeroShapes.snap(age, 4), unwind = age > life - 6 ? Math.max(0, (life - age) / 6) : 1;
        double k = wind * unwind;
        if (k < .02) return;
        FxMesh band = Primitives.ring(1, .05, 28, 4);
        for (int b = 0; b < 2; b++) {
            double h = .55 + b * .75, r = (.62 + .08 * b) * (1 + (1 - unwind) * .8), dirn = b == 0 ? 1 : -1;
            double tilt = .18 * Math.sin(age * .2 + b);
            fr.dir(tilt, 1, -tilt * .5, Z);
            norm(Z);
            fr.at(0, h, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).roll(dirn * age * .35).scale(r, r, 1.6 * k);
            cel(out, band, Materials.WIND, Materials.WIND.lit(), light, true);
            MeshFx.glow(band, POSE, Materials.argb(.25f * (float) k, 0xE0FFAF), out.glow());
            // Streaks: short arcs running round the band.
            for (int sIdx = 0; sIdx < 3; sIdx++) {
                double a0 = dirn * age * .5 + sIdx * Math.PI * 2 / 3;
                int n = Trails.TRAIL_POINTS;
                for (int i = 0; i < n; i++) {
                    double a = a0 - dirn * i * .09;
                    fr.at(Math.cos(a) * (r + .08), h + .05 * Math.sin(a * 2), Math.sin(a) * (r + .08), A);
                    System.arraycopy(A, 0, RIB, i * 3, 3);
                }
                Trails.ribbon(RIB, n, .07, 0xE0FFAF, .7f * (float) k, out.glow());
            }
        }
    }

    // ---- Thunder Palace ----

    /**
     * Thunder Palace at the aimed spot (frame on the ground, up = world up): four lacrima orbs fade in
     * three blocks up on the {@code radius} ring while the ground marker pulses and sparks arc
     * between them; at {@code fireAt} all four strike into the ring, leaving a shockwave.
     */
    public static void thunderPalace(FxTarget out, Frame fr, double radius, double age, double fireAt, long stamp,
                                     int light) {
        boolean fired = age >= fireAt;
        double after = age - fireAt, fade = fired ? Math.max(0, 1 - after / 12) : 1;
        if (fade <= 0) return;
        double show = .28 + .72 * Math.min(1, age / Math.max(1, fireAt * .5));
        FxMesh orb = Primitives.sphere(1, 1);
        double[][] orbs = ORBS;
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            fr.at(Math.cos(a) * radius, 3 + .08 * Math.sin(age * .3 + i), Math.sin(a) * radius, orbs[i]);
            double r = .32 * show * (fired ? Math.max(.4, fade) : 1);
            POSE.origin(orbs[i][0], orbs[i][1], orbs[i][2]).aim(0, 0, 1).roll(age * .2 + i).scale(r);
            cel(out, orb, Materials.LIGHTNING, 0xFFF09B, MeshFx.FULL_BRIGHT, false);
            POSE.scale(r * 1.8);
            MeshFx.glow(orb, POSE, Materials.argb((float) (.35 + .2 * Math.sin(age * .9 + i)) * (float) fade,
                    0xFFE680), out.glow());
        }
        // Ground marker: the exact strike ring, pulsing faster as the strike nears.
        float pulse = (float) ((.45 + .35 * Math.sin(age * (fired ? .4 : .6 + age * .05))) * show * fade);
        int n = 32;
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            fr.at(Math.cos(a0) * radius, .05, Math.sin(a0) * radius, A);
            fr.at(Math.cos(a1) * radius, .05, Math.sin(a1) * radius, B);
            beam(out, A, B, .1, Materials.argb(pulse, 0xFFE680));
        }
        long step = stamp * 7 + (long) age;
        if (!fired) {
            // Sparks arcing between neighbouring orbs.
            if (age >= 1)
                for (int i = 0; i < 4; i++)
                    if (MoveShapes.hash(step, i) < .65)
                        MoveShapes.bolt(out, orbs[i].clone(), orbs[(i + 1) % 4].clone(), .035, step + i, 0xFFE680,
                                0xBCA0FF, light);
            return;
        }
        if (after < 4) {
            for (int i = 0; i < 4; i++) {
                double a = MoveShapes.hash(stamp, i) * Math.PI * 2, rr = radius * .7 * MoveShapes.hash(stamp, 10 + i);
                fr.at(Math.cos(a) * rr, 0, Math.sin(a) * rr, B);
                MoveShapes.bolt(out, orbs[i].clone(), B.clone(), .09, step + i * 5, 0xFFE680, 0xBCA0FF, light);
            }
            fr.at(0, 0, 0, B);
            for (int k = 0; k < 3; k++) C[k] = (orbs[0][k] + orbs[2][k]) / 2;
            MoveShapes.bolt(out, C.clone(), B.clone(), .12, step + 31, 0xFFFBEA, 0xFFE680, light);
        }
        // Shockwave ring along the ground.
        double wave = radius * Math.min(1, after / 6);
        FxMesh ring = Primitives.ring(1, .06, 32, 4);
        fr.at(0, .1, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).scale(Math.max(.05, wave));
        MeshFx.glow(ring, POSE, Materials.argb(.6f * (float) fade, 0xFFE680), out.glow());
    }

    private static final double[][] ORBS = new double[4][3];

    // ---- Iron Rock Wall ----

    /**
     * Iron Rock Wall (frame at the wall's bottom centre, right along the wall, up = world up,
     * forward = facing out): stone columns {@code 2 * halfWidth} wide and {@code height} tall rise
     * out of the ground, show ore-glint seams, crack as the time runs out and crumble downwards.
     */
    public static void rockWall(FxTarget out, Frame fr, double halfWidth, double height, double age, double life,
                                long seed, int light) {
        if (age >= life) return;
        double rise = HeroShapes.snap(age, 4), sink = age > life - 8 ? Math.max(0, (life - age) / 8) : 1;
        double k = rise * sink;
        if (k < .02) return;
        FxMesh wall = Primitives.wall(halfWidth * 2, height, .7, 7, seed & 7);
        fr.at(0, -height * (1 - k), 0, A);
        POSE.origin(A[0], A[1], A[2]).axes(fr.r, fr.u, fr.f).scale(1);
        cel(out, wall, Materials.EARTH, Materials.EARTH.lit(), light, false);
        // Ore-glint seams on the face, and cracks spreading once three quarters of its time has gone.
        float glint = (float) (.35 + .25 * Math.sin(age * .25));
        for (int i = 0; i < 4; i++) {
            double x = -halfWidth + halfWidth * 2 * (.15 + .7 * MoveShapes.hash(seed + i, 1));
            double y = height * (.2 + .6 * MoveShapes.hash(seed + i, 2)) - height * (1 - k);
            fr.at(x, y, .37, B);
            fr.at(x + .35 * (MoveShapes.hash(seed + i, 3) - .5), y + .25, .37, C);
            beam(out, B, C, .05, Materials.argb(glint * (float) k, 0xFFC861));
        }
        double crack = Math.max(0, (age / life - .75) / .25);
        if (crack > 0)
            for (int c = 0; c < 5; c++) {
                double x = -halfWidth * .8 + halfWidth * 1.6 * MoveShapes.hash(seed + c, 5), y = height * .9, len = 0;
                for (int s = 0; s < 4 && len < crack * height; s++) {
                    double ny = y - height * .22, nx = x + (MoveShapes.hash(seed + c * 7 + s, 6) - .5) * .5;
                    fr.at(x, y - height * (1 - k), .38, B);
                    fr.at(nx, ny - height * (1 - k), .38, C);
                    beam(out, B, C, .045, Materials.argb(.9f, 0x2B1A0E));
                    x = nx;
                    y = ny;
                    len += height * .22;
                }
            }
    }

    /** The tell: a glowing crack line tracing the wall's footprint on the ground. */
    public static void wallFootprint(FxTarget out, Frame fr, double halfWidth, double u, int rgb) {
        float a = (float) (.4 + .5 * u);
        double reach = halfWidth * Math.min(1, u * 1.4);
        fr.at(-reach, .04, 0, A);
        fr.at(reach, .04, 0, B);
        beam(out, A, B, .08, Materials.argb(a, rgb));
        for (int i = -2; i <= 2; i++) {
            double x = i * halfWidth / 2.5;
            if (Math.abs(x) > reach) continue;
            fr.at(x, .04, -.3, A);
            fr.at(x + .1, .04, .3, B);
            beam(out, A, B, .04, Materials.argb(a * .7f, rgb));
        }
    }

    // ---- Black Wing: Moon Flash ----

    /**
     * The dash and the cut: a dark winged afterimage streak from {@code start} to {@code target} that
     * fades fast, and a cross-shaped white and scarlet slash on the target that hangs, then breaks.
     */
    public static void moonFlash(FxTarget out, double[] start, double[] target, double age, int light) {
        for (int k = 0; k < 3; k++) Z[k] = target[k] - start[k];
        double len = Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]);
        if (len < .05) return;
        norm(Z);
        X[0] = Z[2];
        X[1] = 0;
        X[2] = -Z[0];
        norm(X);
        cross(Z, X, Y);
        float streak = (float) Math.max(0, 1 - age / 6);
        if (streak > 0) {
            tail(out, target, Z, len, .5, 0x1A0E24, .55f * streak);
            tail(out, target, Z, len, .16, 0xFF4A5A, .8f * streak);
            // Feathered afterimage: dark blades angled back along the path, like trailing wings.
            FxMesh feather = Primitives.blade(.7, .22, .03);
            for (int i = 1; i <= 4; i++) {
                double t = i / 5.0;
                for (int side = -1; side <= 1; side += 2) {
                    for (int k = 0; k < 3; k++) {
                        A[k] = start[k] + (target[k] - start[k]) * t;
                        D[k] = -Z[k] + X[k] * side * .9 + Y[k] * .35;
                    }
                    norm(D);
                    POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(1, 1, .6 + .5 * t);
                    MeshFx.body(feather, POSE, Materials.Tile.DEMON, Materials.argb(.8f * streak, 0x2A1530),
                            Materials.argb(.85f * streak, 0x0B0610), light, out.translucent());
                }
            }
        }
        // The cross: two crossed slashes centred on the target, slightly bowed in Z so side views read clearly.
        if (age >= 0 && age < 14) {
            double grow = Math.min(1, (age + 1) / 3.0), hold = age < 10 ? 1 : Math.max(0, (14 - age) / 4);
            double r = .95 * grow;
            for (int s = -1; s <= 1; s += 2) {
                for (int k = 0; k < 3; k++) {
                    A[k] = target[k] + (X[k] * s + Y[k] + Z[k] * s * .42) * r * .7;
                    B[k] = target[k] - (X[k] * s + Y[k] + Z[k] * s * .42) * r * .7;
                }
                beam(out, A, B, .26, Materials.argb(.55f * (float) hold, 0xFF4A5A));
                beam(out, A, B, .1, Materials.argb(.95f * (float) hold, 0xFFFFFF));
            }
        }
    }

    // ---- Explosion Cards ----

    /** The tell: five cards fanning out in a curve in front of the caster (frame at the hand). */
    public static void cardFan(FxTarget out, Frame fr, double u, double age, int light) {
        FxMesh card = Primitives.slab(1, 1, 1);
        int shown = Math.min(5, 1 + (int) (u * 5));
        for (int i = 0; i < shown; i++) {
            double a = (i - 2) * .38 * Math.min(1, u * 1.5);
            double x = Math.sin(a) * .7, y = .15 + .05 * Math.sin(age * .3 + i), z = .25 + Math.cos(a) * .25;
            fr.dir(Math.cos(a), 0, -Math.sin(a), X);
            norm(X);
            fr.at(x, y, z, A);
            POSE.origin(A[0], A[1], A[2]).axes(X, fr.u, fr.f).scale(.26, .4, .02);
            cel(out, card, Materials.CARD, 0xFFF3C4, light, false);
            POSE.scale(.32, .46, .03);
            MeshFx.glow(card, POSE, Materials.argb((float) (.2 + .45 * u), 0xFF9A3C), out.glow());
        }
    }

    /** The flame burst flying from the cards at the foe: an orange fireball, card embers trailing. */
    public static void cardBlast(FxTarget out, Frame fr, double z, double age, long stamp, int light) {
        if (age < 3) {
            float fade = (float) Math.max(0, 1 - age / 3);
            FxMesh ignited = Primitives.slab(1, 1, 1);
            for (int i = 0; i < 5; i++) {
                double a = (i - 2) * .38;
                fr.dir(Math.cos(a), 0, -Math.sin(a), X);
                norm(X);
                fr.at(Math.sin(a) * .7, -.05, .35 + Math.cos(a) * .25, B);
                POSE.origin(B[0], B[1], B[2]).axes(X, fr.u, fr.f).scale(.24 * fade, .36 * fade, .02);
                cel(out, ignited, Materials.CARD, 0xFFF3C4, light, false);
                POSE.scale(.3 * fade, .42 * fade, .03);
                MeshFx.glow(ignited, POSE, Materials.argb(.55f * fade, 0xFF9A3C), out.glow());
            }
        }
        fr.at(0, 0, z, A);
        fr.dir(0, 0, 1, Z);
        norm(Z);
        FxMesh ball = Primitives.sphere(1, 1);
        double r = .32 + .04 * Math.sin(age * 1.3);
        POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).roll(age * .4).scale(r);
        MeshFx.body(ball, POSE, Materials.Tile.FLAME, 0xFFFF8A2A, 0xFFB8341A, MeshFx.FULL_BRIGHT, out.solid());
        MeshFx.outline(ball, POSE, MeshFx.outlineWidth(.03f, POSE), Materials.INK, out.ink());
        POSE.scale(r * 1.7);
        MeshFx.glow(ball, POSE, Materials.argb(.45f, 0xFFD27A), out.glow());
        tail(out, A, Z, Math.min(z, 2.2), .35, 0xFF8A2A, .7f);
        FxMesh card = Primitives.slab(1, 1, 1);
        for (int i = 0; i < 4; i++) {
            double back = .5 + i * .45;
            if (back > z) break;
            double spin = age * .6 + i * 1.7;
            fr.at(Math.cos(spin) * .25, Math.sin(spin) * .25, z - back, B);
            POSE.origin(B[0], B[1], B[2]).aim(Math.cos(spin), 1, Math.sin(spin)).roll(spin).scale(.1, .15, .01);
            cel(out, card, Materials.CARD, 0xFFE0B0, light, false);
        }
    }

    // ---- Beast Soul: Lizardman ----

    private static final double[] T0 = new double[3], T1 = new double[3];

    /**
     * Lizardman on the body (frame at the feet, forward = facing, the renderer's torso pose): rows
     * of green-brown scale plates over back and shoulders, a crest of spines down the spine and a
     * thick swaying tail. Melee hits spark off the scales (drawn by the clash burst).
     */
    public static void lizardBody(FxTarget out, Frame fr, double age, int light) {
        Materials.Material skin = Materials.LIZARD;
        FxMesh scale = Primitives.petal(1, .9, .38);
        for (int row = 0; row < 3; row++) {
            double y = 1.42 - row * .22;
            for (int col = -1; col <= 1; col++) {
                double x = col * .15 + (row % 2) * .04;
                fr.at(x, y, -.14, A);
                fr.dir(0, -1, -.35, Z);
                norm(Z);
                POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).scale(.13, .13, .18);
                cel(out, scale, skin, (row + col) % 2 == 0 ? skin.lit() : 0x6E8E46, light, false);
            }
        }
        // Shoulder plates.
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .34, 1.45, 0, A);
            fr.dir(side, .5, 0, Z);
            norm(Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).scale(.22, .22, .16);
            cel(out, scale, skin, skin.lit(), light, false);
        }
        // Spines down the back.
        FxMesh spine = Primitives.crystal(1, .5, 4);
        for (int i = 0; i < 5; i++) {
            fr.at(0, 1.48 - i * .15, -.17, A);
            fr.dir(0, .4, -1, Z);
            norm(Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).scale(.07, .07, .18 - i * .015);
            cel(out, spine, skin, 0xD8C38A, light, false);
        }
        // Tail: thick, tapering, swaying, resting near the ground.
        double[] prev = fr.at(0, .8, -.16, T0);
        for (int i = 1; i <= 6; i++) {
            double t = i / 6.0, sway = Math.sin(age * .15 + t * 2.2) * .22 * t;
            double[] p = fr.at(sway, .8 - .7 * t + .1 * t * t, -.16 - .75 * t, i % 2 == 0 ? T0 : T1);
            MoveShapes.rod(out, prev, p, .12 - .015 * i, .1 - .014 * i, skin, i % 2 == 0 ? skin.lit() : 0x6E8E46,
                    light, false);
            prev = p;
        }
    }

    /** The scaled forearm with three claws (first person and the main arm): elbow to fist. */
    public static void lizardArm(FxTarget out, double[] elbow, double[] fist, double[] up, double age, int light) {
        for (int k = 0; k < 3; k++) Z[k] = fist[k] - elbow[k];
        double len = Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]);
        if (len < 1e-3) return;
        norm(Z);
        cross(up, Z, X);
        norm(X);
        cross(Z, X, Y);
        Materials.Material skin = Materials.LIZARD;
        FxMesh scale = Primitives.petal(1, .9, .38);
        for (int i = 0; i < 4; i++) {
            for (int s = -1; s <= 1; s++) {
                for (int k = 0; k < 3; k++)
                    A[k] = elbow[k] + Z[k] * len * (.1 + i * .22) + X[k] * s * .09 + Y[k] * .13;
                POSE.origin(A[0], A[1], A[2]).aim(Z[0] + Y[0] * .4, Z[1] + Y[1] * .4, Z[2] + Y[2] * .4).scale(.1, .1, .15);
                cel(out, scale, skin, (i + s) % 2 == 0 ? skin.lit() : 0x6E8E46, light, false);
            }
        }
        FxMesh claw = Primitives.crystal(1, .5, 4);
        for (int i = -1; i <= 1; i++) {
            for (int k = 0; k < 3; k++) A[k] = fist[k] + X[k] * i * .08 + Z[k] * .08;
            POSE.origin(A[0], A[1], A[2]).aim(Z[0] - Y[0] * .3, Z[1] - Y[1] * .3, Z[2] - Y[2] * .3)
                    .scale(.05, .05, .17);
            cel(out, claw, skin, 0xE8DCCB, light, false);
        }
    }

    // ---- Step 2.10 pick 3: Full-Body Take Over: Beast Soul ----

    /**
     * A shaggy fur mantle over the shoulders and back, a mane of tufts down the spine and a short heavy tail
     * (the player is also scaled up by the form's {@code "scale"}). Original geometry on the cel toolkit.
     */
    public static void beastSoulBody(FxTarget out, Frame fr, double age, int light) {
        Materials.Material fur = Materials.BEAST_SOUL;
        FxMesh tuft = Primitives.petal(1, .9, .38);
        double breathe = .02 * Math.sin(age * .12);
        // Mantle: three overlapping rows of big tufts across shoulders and upper back.
        for (int row = 0; row < 3; row++) {
            double y = 1.52 - row * .18 + breathe;
            for (int col = -2; col <= 2; col++) {
                double x = col * .17 + (row % 2) * .08;
                fr.at(x, y, -.12 - row * .02, A);
                fr.dir(x * .8, -1, -.5, Z);
                norm(Z);
                // Step 2.13 (Evan's pick 2): a bigger mantle that shows past the shoulders.
                POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).scale(.28, .25, .36);
                cel(out, tuft, fur, (row + col) % 2 == 0 ? fur.lit() : 0xB97C45, light, false);
            }
        }
        // Step 2.12: a collar of fur across the chest, so the look reads from the front too.
        for (int col = -2; col <= 2; col++) {
            double x = col * .1;
            fr.at(x, 1.42 + breathe - Math.abs(col) * .03, .15, A);
            fr.dir(x * 1.5, -1, .7, Z);
            norm(Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).scale(.2, .17, .27);
            cel(out, tuft, fur, col % 2 == 0 ? fur.lit() : 0xB97C45, light, false);
        }
        // Shoulder ruffs that make the frame read wider.
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .44, 1.52 + breathe, 0, A);
            fr.dir(side, .35, 0, Z);
            norm(Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).scale(.36, .32, .3);
            cel(out, tuft, fur, fur.lit(), light, false);
        }
        // Mane down the spine.
        for (int i = 0; i < 4; i++) {
            fr.at(0, 1.3 - i * .14, -.2, A);
            fr.dir(0, .3, -1, Z);
            norm(Z);
            POSE.origin(A[0], A[1], A[2]).aim(Z[0], Z[1], Z[2]).scale(.12, .12, .2 - i * .02);
            cel(out, tuft, fur, 0x8E5A2E, light, false);
        }
        // Short heavy tail.
        double[] prev = fr.at(0, .82, -.18, T0);
        for (int i = 1; i <= 4; i++) {
            double t = i / 4.0, sway = Math.sin(age * .18 + t * 2) * .12 * t;
            double[] p = fr.at(sway, .82 - .35 * t, -.18 - .45 * t, i % 2 == 0 ? T0 : T1);
            MoveShapes.rod(out, prev, p, .13 - .02 * i, .11 - .02 * i, fur, i % 2 == 0 ? fur.lit() : 0xB97C45,
                    light, false);
            prev = p;
        }
    }

    /** The furred forearm with three big claws: elbow to fist. */
    public static void beastSoulArm(FxTarget out, double[] elbow, double[] fist, double[] up, double age, int light) {
        for (int k = 0; k < 3; k++) Z[k] = fist[k] - elbow[k];
        double len = Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]);
        if (len < 1e-3) return;
        norm(Z);
        cross(up, Z, X);
        norm(X);
        cross(Z, X, Y);
        Materials.Material fur = Materials.BEAST_SOUL;
        FxMesh tuft = Primitives.petal(1, .9, .38);
        for (int i = 0; i < 4; i++) {
            for (int s = -1; s <= 1; s++) {
                for (int k = 0; k < 3; k++)
                    A[k] = elbow[k] + Z[k] * len * (.1 + i * .22) + X[k] * s * .11 + Y[k] * .14;
                POSE.origin(A[0], A[1], A[2]).aim(Z[0] + Y[0] * .5, Z[1] + Y[1] * .5, Z[2] + Y[2] * .5).scale(.13, .12, .18);
                cel(out, tuft, fur, (i + s) % 2 == 0 ? fur.lit() : 0xB97C45, light, false);
            }
        }
        FxMesh claw = Primitives.crystal(1, .5, 4);
        for (int i = -1; i <= 1; i++) {
            for (int k = 0; k < 3; k++) A[k] = fist[k] + X[k] * i * .1 + Z[k] * .1;
            POSE.origin(A[0], A[1], A[2]).aim(Z[0] - Y[0] * .3, Z[1] - Y[1] * .3, Z[2] - Y[2] * .3)
                    .scale(.065, .065, .24);
            cel(out, claw, fur, 0xEDE3CF, light, false);
        }
    }
}
