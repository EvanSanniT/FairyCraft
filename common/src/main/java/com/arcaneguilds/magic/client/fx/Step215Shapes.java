package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Step 2.15 (Evan's pick 1 after step 2.13): own looks for the 8 full-form spells and the 15 item
 * spells, which used to borrow other moves' shapes (Darkness Wave drew Lyon's ice dragon). Each
 * shape keeps the frame of the preset it replaces, so it lines up with the server hit; colours come
 * from the move's JSON tint. Cel bodies with ink outlines and glow accents on the shared toolkit,
 * no allocation per frame.
 */
public final class Step215Shapes {
    private Step215Shapes() {}

    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], C = new double[3], D = new double[3],
            X = new double[3], Y = new double[3], Z = new double[3];
    private static final double[] RIB = new double[Trails.TRAIL_POINTS * 3];
    private static final double TAU = Math.PI * 2;

    // ---- helpers ----

    private static void cel(FxTarget out, FxMesh mesh, Materials.Material mat, int lit, int light, float alpha) {
        boolean clear = alpha < .999f || mat.alpha() < 1f;
        float a = Math.min(alpha, mat.alpha());
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(a, lit), Materials.argb(a, mat.shade()), light,
                clear ? out.translucent() : out.solid());
        if (alpha > .35f) MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    private static void glow(FxMesh mesh, float alpha, int rgb, FxTarget out) {
        if (alpha > .01f) MeshFx.glow(mesh, POSE, Materials.argb(Math.min(1f, alpha), rgb), out.glow());
    }

    private static float fadeAfter(double u, double from) {
        return (float) Math.clamp(1 - Math.max(0, u - from) / Math.max(.01, 1 - from), 0, 1);
    }

    private static double grow(double age, double ticks) {
        return HeroShapes.snap(age, ticks);
    }

    /** A fading ribbon trailing back from {@code head} along {@code -dir}. */
    private static void tail(FxTarget out, double[] head, double[] dir, double back, double width, int rgb, float alpha) {
        if (back < .05 || alpha <= .01f) return;
        int n = Trails.TRAIL_POINTS;
        for (int i = 0; i < n; i++)
            for (int k = 0; k < 3; k++) RIB[i * 3 + k] = head[k] - dir[k] * back * i / (n - 1);
        Trails.ribbon(RIB, n, width, rgb, alpha, out.glow());
    }

    /** Unit path direction a to b into Z, with side X and up Y; returns the length. */
    private static double basis(double[] a, double[] b) {
        for (int k = 0; k < 3; k++) Z[k] = b[k] - a[k];
        double len = Math.sqrt(Z[0] * Z[0] + Z[1] * Z[1] + Z[2] * Z[2]);
        if (len < 1e-6) {
            Z[0] = 0;
            Z[1] = 0;
            Z[2] = 1;
            len = 0;
        } else for (int k = 0; k < 3; k++) Z[k] /= len;
        X[0] = Z[2];
        X[1] = 0;
        X[2] = -Z[0];
        double xl = Math.sqrt(X[0] * X[0] + X[2] * X[2]);
        if (xl < 1e-6) {
            X[0] = 1;
            X[2] = 0;
            xl = 1;
        }
        X[0] /= xl;
        X[2] /= xl;
        Y[0] = Z[1] * X[2] - Z[2] * X[1];
        Y[1] = Z[2] * X[0] - Z[0] * X[2];
        Y[2] = Z[0] * X[1] - Z[1] * X[0];
        return len;
    }

    private static int lighten(int rgb, double t) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        r += (int) ((255 - r) * t);
        g += (int) ((255 - g) * t);
        b += (int) ((255 - b) * t);
        return (r << 16) | (g << 8) | b;
    }

    private static int darken(int rgb, double t) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        return ((int) (r * (1 - t)) << 16) | ((int) (g * (1 - t)) << 8) | (int) (b * (1 - t));
    }

    // ==== Requip: Heaven's Wheel Armor ====

    /** Trinity Sword: a dash that leaves a triangle of three sword cuts at the end of its path. */
    public static void trinitySword(FxTarget out, double[] start, double[] end, double age, int rgb, int light) {
        double len = basis(start, end);
        if (len < .05) return;
        float fade = (float) Math.clamp(1 - Math.max(0, age - 6) / 8, 0, 1);
        if (fade <= .02f) return;
        tail(out, end, Z, len, .32, rgb, .6f * fade);
        tail(out, end, Z, len, .1, 0xFFFFFF, .85f * fade);
        double r = .95 * grow(age, 3), spin = age * .05;
        FxMesh cut = Primitives.blade(1, .2, .035);
        for (int i = 0; i < 3; i++) {
            double a0 = spin + i * TAU / 3, a1 = spin + (i + 1) * TAU / 3;
            for (int k = 0; k < 3; k++) {
                A[k] = end[k] + (X[k] * Math.cos(a0) + Y[k] * Math.sin(a0)) * r;
                B[k] = end[k] + (X[k] * Math.cos(a1) + Y[k] * Math.sin(a1)) * r;
                D[k] = B[k] - A[k];
            }
            double side = Math.sqrt(D[0] * D[0] + D[1] * D[1] + D[2] * D[2]);
            // Each cut overshoots its corners a little, like three quick strokes.
            for (int k = 0; k < 3; k++) C[k] = A[k] - D[k] * .12;
            POSE.origin(C[0], C[1], C[2]).aim(D[0], D[1], D[2]).scale(1, 1, side * 1.24);
            cel(out, cut, Materials.STEEL, rgb, light, fade);
            glow(cut, .55f * fade, 0xFFFFFF, out);
        }
        POSE.origin(end[0], end[1], end[2]).aim(Z[0], Z[1], Z[2]).scale(r * 1.15);
        glow(Primitives.ring(1, .04, 24, 4), .5f * fade, rgb, out);
    }

    /** Heaven's Wheel: Sword Storm: a spinning ring of five swords flying point first. */
    public static void swordStorm(FxTarget out, Frame fr, double z, double age, int rgb, int light) {
        FxMesh sword = Primitives.blade(.95, .18, .04), guard = Primitives.slab(.36, .05, .07);
        double spin = age * .45;
        for (int i = 0; i < 5; i++) {
            double a = spin + i * TAU / 5, x = Math.cos(a) * .55, y = Math.sin(a) * .55;
            fr.at(x, y, z - .5, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(a).scale(1);
            cel(out, sword, Materials.STEEL, rgb, light, 1f);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(a).scale(1);
            cel(out, guard, Materials.STEEL, darken(rgb, .35), light, 1f);
            fr.dir(0, 0, 1, D);
            tail(out, A, D, 1.4, .1, rgb, .5f);
        }
        fr.at(0, 0, z - .1, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(-spin).scale(.7);
        glow(Primitives.ring(1, .05, 20, 4), .55f, lighten(rgb, .5), out);
    }

    // ==== Requip: Morning Star Armor ====

    /** Photon Slicer: two crossed crescents of light flying down the lane. */
    public static void photonSlicer(FxTarget out, Frame fr, double z, double age, int rgb, int light) {
        FxMesh moon = Primitives.crescent(1.2, Math.PI * .4, .32, .06, 14);
        for (int s = -1; s <= 1; s += 2) {
            fr.at(0, 0, z, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(Math.PI / 2 + s * .78).scale(1);
            cel(out, moon, Materials.SENSORY_RAY, rgb, MeshFx.FULL_BRIGHT, .9f);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(Math.PI / 2 + s * .78).scale(1.12);
            glow(moon, .45f, 0xFFFFFF, out);
        }
        fr.at(0, 0, z, A);
        fr.dir(0, 0, 1, D);
        tail(out, A, D, Math.min(z, 5), .7, rgb, .45f);
        tail(out, A, D, Math.min(z, 3.5), .2, 0xFFFFFF, .7f);
    }

    /** Morning Star: Light Burst: an eight-point star of light spikes bursting out round the mage. */
    public static void lightBurst(FxTarget out, Frame fr, double radius, boolean tell, double age, double duration,
                                  int rgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            FxMesh spark = Primitives.crystal(1, .4, 4);
            for (int i = 0; i < 8; i++) {
                double a = age * .3 + i * TAU / 8, r = .9 * (1 - .5 * u);
                fr.at(Math.cos(a) * r, 1.1 + .2 * Math.sin(age * .5 + i), Math.sin(a) * r, A);
                POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(.08, .08, .22);
                glow(spark, .5f + .4f * (float) u, lighten(rgb, .4), out);
            }
            return;
        }
        float fade = fadeAfter(u, .5);
        if (fade <= .02f) return;
        double reach = Math.max(1.5, radius) * grow(age, 4);
        FxMesh spike = Primitives.crystal(1, .22, 4);
        for (int i = 0; i < 8; i++) {
            double a = i * TAU / 8, l = reach * (i % 2 == 0 ? 1 : .6);
            fr.at(0, .9, 0, A);
            fr.dir(Math.cos(a), 0, Math.sin(a), D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.45, .45, l);
            cel(out, spike, Materials.SENSORY_RAY, rgb, MeshFx.FULL_BRIGHT, .85f * fade);
            glow(spike, .5f * fade, 0xFFFFFF, out);
        }
        fr.at(0, .9, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(.6 + .4 * (1 - u));
        glow(Primitives.sphere(1, 1), .7f * fade, 0xFFFFFF, out);
        fr.at(0, .08, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(reach);
        glow(Primitives.ring(1, .05, 32, 4), .6f * fade, rgb, out);
        fr.at(0, 0, 0, A);
        fr.at(0, 6 * grow(age, 3), 0, B);
        Trails.beam(A[0], A[1], A[2], B[0], B[1], B[2], .5 * fade, Materials.argb(.35f * fade, rgb), out.glow());
    }

    // ==== Guns: Bisca's Rifle and Alzack's Revolvers ====

    /** Target Lock: a slim blue round wrapped in two turning lock rings. */
    public static void targetLockShot(FxTarget out, Frame fr, double z, double age, int rgb, int light) {
        MoveShapes.tracer(out, fr, 0, 0, z, 1, rgb, light);
        FxMesh ring = Primitives.ring(1, .07, 16, 4);
        for (int i = 0; i < 2; i++) {
            fr.at(0, 0, z - .25 - i * .35, B);
            POSE.origin(B[0], B[1], B[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(age * (i == 0 ? .6 : -.6)).scale(.36 + i * .14);
            glow(ring, .8f - i * .25f, lighten(rgb, .3), out);
        }
    }

    /** Pierce Shot: a long tracer from the muzzle, a spinning round at its head and muzzle rings. */
    public static void pierceShot(FxTarget out, Frame fr, double z, double age, int rgb, int light) {
        float muzzle = (float) Math.max(0, 1 - age / 6);
        fr.at(0, 0, .4, A);
        fr.at(0, 0, z, B);
        Trails.layeredBeam(A[0], A[1], A[2], B[0], B[1], B[2], .08, lighten(rgb, .6), rgb, false, 0, 1, out.glow());
        POSE.origin(B[0], B[1], B[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(age * .9).scale(.11, .11, .7);
        cel(out, Primitives.lance(1, 1, 5, .15), Materials.GUN, rgb, light, 1f);
        fr.at(0, 0, z + .2, C);
        POSE.origin(C[0], C[1], C[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.35);
        glow(Primitives.ring(1, .06, 16, 4), .7f, 0xFFFFFF, out);
        if (muzzle > 0) {
            for (int i = 0; i < 3; i++) {
                fr.at(0, 0, .5 + i * .5, C);
                POSE.origin(C[0], C[1], C[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.25 + .2 * i + age * .08);
                glow(Primitives.ring(1, .05, 18, 4), .7f * muzzle, rgb, out);
            }
        }
    }

    /** Quick Draw: two rounds side by side, one from each revolver. */
    public static void quickDraw(FxTarget out, Frame fr, double z, double age, int rgb, int light) {
        for (int s = -1; s <= 1; s += 2) {
            MoveShapes.tracer(out, fr, s * .32, 0, Math.max(0, z - (s > 0 ? .9 : 0)), .85, rgb, light);
        }
    }

    /** Fan Shot (Weapon Art): three tracers side by side, the middle one leading. */
    public static void fanShot(FxTarget out, Frame fr, double z, int rgb, int light) {
        for (int i = -1; i <= 1; i++)
            MoveShapes.tracer(out, fr, i * .5, 0, Math.max(0, z - Math.abs(i) * .8), .8, rgb, light);
    }

    /** Charged Shot (Weapon Art): one heavy round with rings of pressed air sliding back along it. */
    public static void chargedShot(FxTarget out, Frame fr, double z, double age, int rgb, int light) {
        MoveShapes.tracer(out, fr, 0, 0, z, 1.5, rgb, light);
        FxMesh ring = Primitives.ring(1, .08, 18, 4);
        for (int i = 0; i < 3; i++) {
            double back = i * .8 + (age * .25) % .8;
            if (back > z) break;
            fr.at(0, 0, z - back, B);
            POSE.origin(B[0], B[1], B[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.35 + back * .3);
            glow(ring, (float) (.85 - back * .3), lighten(rgb, .4), out);
        }
    }

    /** Ricochet: a round with a zig-zag spark trail behind it, the bounce it is about to make. */
    public static void ricochet(FxTarget out, Frame fr, double z, double age, int rgb, int light) {
        fr.at(0, 0, z, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(age * .7).scale(.15, .15, .65);
        cel(out, Primitives.lance(1, 1, 5, .2), Materials.GUN, rgb, light, 1f);
        double back = Math.min(z, 5);
        for (int i = 0; i < 5; i++) {
            double z0 = z - back * i / 5, z1 = z - back * (i + 1) / 5;
            double s0 = (i % 2 == 0 ? 1 : -1) * .42 * (i == 0 ? 0 : 1), s1 = (i % 2 == 0 ? -1 : 1) * .42;
            fr.at(s0, s0 * .5, z0, B);
            fr.at(s1, s1 * .5, z1, C);
            float a = .8f * (1 - i / 5f);
            Trails.beam(B[0], B[1], B[2], C[0], C[1], C[2], .16, Materials.argb(a, lighten(rgb, .3)), out.glow());
        }
        fr.at(0, 0, z + .1, B);
        POSE.origin(B[0], B[1], B[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.26);
        glow(Primitives.sphere(1, 0), .7f, 0xFFF7D6, out);
    }

    // ==== Card Magic: The Lovers and the Lightning Card ====

    /** The Lovers: a pink heart over the target, a ribbon from the hand and little hearts circling. */
    public static void lovers(FxTarget out, double[] hand, double[] foe, double size, double age, double duration,
                              int rgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        float fade = fadeAfter(u, .75);
        if (fade <= .02f) return;
        basis(hand, foe);
        double reach = grow(age, 4);
        for (int k = 0; k < 3; k++) B[k] = hand[k] + (foe[k] - hand[k]) * reach;
        Trails.beam(hand[0], hand[1], hand[2], B[0], B[1], B[2], .12, Materials.argb(.55f * fade, rgb), out.glow());
        Trails.beam(hand[0], hand[1], hand[2], B[0], B[1], B[2], .04, Materials.argb(.8f * fade, 0xFFE6F0), out.glow());
        if (reach < .98) return;
        double r = Math.max(.6, size), beat = 1 + .08 * Math.sin(age * .6);
        heart(out, foe[0], foe[1] + r + .5, foe[2], .55 * beat, rgb, light, fade);
        for (int i = 0; i < 4; i++) {
            double a = age * .2 + i * TAU / 4;
            heart(out, foe[0] + Math.cos(a) * r, foe[1] + .2 * Math.sin(age * .3 + i), foe[2] + Math.sin(a) * r,
                    .2, lighten(rgb, .3), light, fade);
        }
    }

    private static void heart(FxTarget out, double x, double y, double z, double s, int rgb, int light, float fade) {
        // Two petals leaning apart make the lobes; the meeting point is the heart's tip.
        FxMesh lobe = Primitives.petal(1, .75, .2);
        for (int side = -1; side <= 1; side += 2) {
            POSE.origin(x, y - s * .55, z).aim(0, 0, 1).roll(side * .62).scale(s);
            cel(out, lobe, Materials.ANIMAL, rgb, MeshFx.FULL_BRIGHT, .95f * fade);
        }
        POSE.origin(x, y - s * .1, z).aim(0, 0, 1).scale(s * .9);
        glow(Primitives.sphere(1, 0), .22f * fade, rgb, out);
    }

    /** Summon Lightning: a big card hangs over the spot, glows, then drops its bolt. */
    public static void summonLightning(FxTarget out, Frame fr, double radius, double age, double fireAt, long stamp,
                                       int rgb, int light) {
        boolean fired = age >= fireAt;
        double after = age - fireAt;
        float fade = fired ? (float) Math.max(0, 1 - after / 12) : 1f;
        if (fade <= .02f) return;
        double h = 4.6 - (fired ? 0 : .6 * (1 - age / Math.max(1, fireAt)));
        fr.at(0, h, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], 0, fr.f[2]).roll(Math.sin(age * .2) * .15).scale(1);
        cel(out, Primitives.slab(1.1, 1.6, .06), Materials.CARD, 0xFFF3C4, light, fade);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], 0, fr.f[2]).roll(Math.sin(age * .2) * .15).scale(.55);
        cel(out, Primitives.crystal(1, .5, 4), Materials.LIGHTNING, rgb, MeshFx.FULL_BRIGHT, fade);
        float charge = fired ? fade : (float) Math.min(1, age / Math.max(1, fireAt));
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], 0, fr.f[2]).scale(1.2);
        glow(Primitives.ring(1, .05, 20, 4), .6f * charge, rgb, out);
        fr.at(0, .06, 0, B);
        POSE.origin(B[0], B[1], B[2]).aim(0, 1, 0).scale(Math.max(1, radius) * (fired ? 1 : .5 + .5 * charge));
        glow(Primitives.ring(1, .05, 28, 4), .55f * charge, rgb, out);
        if (fired && after < 8) {
            fr.at(0, h - .9, 0, A);
            fr.at(0, 0, 0, B);
            MoveShapes.bolt(out, A, B, .14, stamp * 7 + (long) (after / 2), lighten(rgb, .7), rgb, light);
        }
    }

    /** Card Storm: a whirl of cards spiralling round the line of flight. */
    public static void cardStorm(FxTarget out, Frame fr, double z, double age, long stamp, int rgb, int light) {
        FxMesh card = Primitives.slab(.3, .44, .03);
        for (int i = 0; i < 9; i++) {
            double a = age * .5 + i * TAU / 9, r = .35 + .25 * ((i * 7) % 3) / 2.0;
            fr.at(Math.cos(a) * r, Math.sin(a) * r, z - (i % 3) * .35, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(a + age * .3).scale(1);
            cel(out, card, Materials.CARD, i % 3 == 0 ? rgb : 0xFFF3C4, light, 1f);
        }
        fr.at(0, 0, z, A);
        fr.dir(0, 0, 1, D);
        tail(out, A, D, Math.min(z, 2.5), .45, rgb, .4f);
    }

    // ==== Celestial: Leo's and Aries's keys ====

    /** Regulus Impact: a golden fist of light at the end of the dash with a lion's-mane ray burst. */
    public static void regulusImpact(FxTarget out, double[] start, double[] end, double u, double age, int rgb,
                                     int light) {
        double len = basis(start, end);
        float fade = fadeAfter(u, .55);
        if (fade <= .02f || len < .05) return;
        tail(out, end, Z, len, .45, rgb, .55f * fade);
        tail(out, end, Z, len, .14, 0xFFFFFF, .8f * fade);
        double s = grow(age, 3);
        POSE.origin(end[0], end[1], end[2]).aim(Z[0], Z[1], Z[2]).scale(.42 * s);
        cel(out, Primitives.sphere(1, 1), Materials.CELESTIAL, rgb, MeshFx.FULL_BRIGHT, fade);
        POSE.origin(end[0], end[1], end[2]).aim(Z[0], Z[1], Z[2]).scale(.8 * s);
        glow(Primitives.sphere(1, 1), .35f * fade, lighten(rgb, .5), out);
        FxMesh ray = Primitives.crystal(1, .2, 4);
        for (int i = 0; i < 10; i++) {
            double a = i * TAU / 10 + age * .05, l = (i % 2 == 0 ? 1.4 : .9) * s;
            for (int k = 0; k < 3; k++) D[k] = X[k] * Math.cos(a) + Y[k] * Math.sin(a) + Z[k] * .25;
            POSE.origin(end[0], end[1], end[2]).aim(D[0], D[1], D[2]).scale(.35, .35, l);
            cel(out, ray, Materials.CELESTIAL, i % 2 == 0 ? rgb : 0xFFF8E1, MeshFx.FULL_BRIGHT, .9f * fade);
        }
    }

    /** Lion Brilliance: a blinding flash dome with a four-point star glint. */
    public static void lionBrilliance(FxTarget out, Frame fr, double radius, boolean tell, double age, double duration,
                                      int rgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            fr.at(0, 1.5, .4, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(.15 + .25 * u);
            glow(Primitives.sphere(1, 1), .5f + .4f * (float) u, lighten(rgb, .5), out);
            return;
        }
        float fade = fadeAfter(u, .35);
        if (fade <= .02f) return;
        double r = Math.max(1.5, radius) * grow(age, 3);
        fr.at(0, .9, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(r);
        glow(Primitives.sphere(1, 2), .35f * fade, rgb, out);
        POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(r * .45);
        glow(Primitives.sphere(1, 1), .6f * fade, 0xFFFFFF, out);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 4 + .3;
            double gl = r * (i % 2 == 0 ? 1.6 : 1.1);
            fr.dir(Math.cos(a) * gl, Math.sin(a) * gl, 0, D);
            Trails.beam(A[0] - D[0], A[1] - D[1], A[2] - D[2], A[0] + D[0], A[1] + D[1], A[2] + D[2],
                    .1 * fade, Materials.argb(.85f * fade, 0xFFFFFF), out.glow());
        }
        fr.at(0, .08, 0, B);
        POSE.origin(B[0], B[1], B[2]).aim(0, 1, 0).scale(r);
        glow(Primitives.ring(1, .05, 32, 4), .6f * fade, rgb, out);
    }

    private static void puff(FxTarget out, double x, double y, double z, double s, int rgb, int light, float alpha) {
        POSE.origin(x, y, z).aim(0, 0, 1).scale(s);
        cel(out, Primitives.sphere(1, 1), Materials.ANIMAL, rgb, light, alpha);
    }

    /** Wool Bomb: a pink wool cloud that swells over the spot, then pops into flying tufts. */
    public static void woolBomb(FxTarget out, Frame fr, double radius, double age, double fireAt, long stamp, int rgb,
                                int light) {
        boolean popped = age >= fireAt;
        double after = age - fireAt;
        double r = Math.max(1, radius);
        if (!popped) {
            double swell = .45 + .55 * Math.min(1, age / Math.max(1, fireAt));
            for (int i = 0; i < 7; i++) {
                double a = i * TAU / 7 + stamp, d = i == 0 ? 0 : r * .45;
                fr.at(Math.cos(a) * d, 1.0 + (i % 2) * .3, Math.sin(a) * d, A);
                puff(out, A[0], A[1], A[2], (i == 0 ? .7 : .5) * swell * (1 + .05 * Math.sin(age * .8 + i)),
                        i % 2 == 0 ? rgb : lighten(rgb, .4), light, 1f);
            }
            return;
        }
        float fade = (float) Math.max(0, 1 - after / 12);
        if (fade <= .02f) return;
        double fly = r * (.4 + 1.1 * grow(after, 4));
        for (int i = 0; i < 10; i++) {
            double a = i * TAU / 10 + stamp, up = .6 + .9 * MoveShapes.hash(stamp + i, 5);
            fr.at(Math.cos(a) * fly, up + after * .04, Math.sin(a) * fly, A);
            puff(out, A[0], A[1], A[2], .28 * (.6 + .4 * fade), i % 2 == 0 ? rgb : lighten(rgb, .4), light, fade);
        }
        fr.at(0, .08, 0, B);
        POSE.origin(B[0], B[1], B[2]).aim(0, 1, 0).scale(r);
        glow(Primitives.ring(1, .07, 28, 4), .6f * fade, lighten(rgb, .3), out);
    }

    /** Wool Wall: a soft wall of stacked wool puffs (the shape stands where the solid columns are). */
    public static void woolWall(FxTarget out, Frame fr, double halfWidth, double height, double age, double life,
                                int rgb, int light) {
        if (age >= life) return;
        double rise = grow(age, 4), sink = age > life - 8 ? Math.max(0, (life - age) / 8) : 1;
        double s = rise * sink;
        if (s <= .02) return;
        int cols = Math.max(3, (int) Math.round(halfWidth * 2 / .55));
        for (int row = 0; row < 3; row++) {
            int n = cols - (row == 2 ? 1 : 0);
            for (int i = 0; i < n; i++) {
                double x = -halfWidth + (i + .5 + (row == 2 ? .5 : 0)) * (halfWidth * 2 / cols);
                double y = .35 + row * (height - .5) / 2.2 + .04 * Math.sin(age * .3 + i + row);
                fr.at(x, y * s, 0, A);
                puff(out, A[0], A[1], A[2], (.4 - row * .03) * s, (i + row) % 2 == 0 ? rgb : lighten(rgb, .35), light,
                        1f);
            }
        }
    }

    // ==== Satan Soul (full form) ====

    /** Evil Spark: a crackling violet bolt down the lane with a spark ball at its head. */
    public static void evilSpark(FxTarget out, Frame fr, double z, double age, long stamp, int rgb, int light) {
        fr.at(0, 0, .4, A);
        fr.at(0, 0, Math.max(.8, z), B);
        MoveShapes.bolt(out, A, B, .09, stamp * 5 + (long) (age / 2), lighten(rgb, .55), darken(rgb, .55), light);
        POSE.origin(B[0], B[1], B[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(age * .4).scale(.3);
        cel(out, Primitives.crystal(1, .7, 5), Materials.DEMON, rgb, MeshFx.FULL_BRIGHT, 1f);
        POSE.origin(B[0], B[1], B[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.55);
        glow(Primitives.sphere(1, 1), .4f, rgb, out);
    }

    /** Darkness Wave: a tall dark wave of stacked crescents rolling down the lane, smoke behind. */
    public static void darknessWave(FxTarget out, Frame fr, double z, double age, int rgb, int light) {
        FxMesh wave = Primitives.crescent(1.6, Math.PI * .42, .5, .14, 14);
        for (int i = 0; i < 3; i++) {
            double y = -.75 + i * .6, lag = Math.abs(i - 1) * .3;
            fr.at(0, y, z - lag, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(Math.sin(age * .3 + i) * .08)
                    .scale(1 - Math.abs(i - 1) * .12);
            cel(out, wave, Materials.GRAVITY, i == 1 ? rgb : darken(rgb, .4), light, .85f);
            glow(wave, .2f, 0xF8C8FF, out);
        }
        fr.dir(0, 0, 1, D);
        for (int s = -1; s <= 1; s++) {
            fr.at(s * 1.1, -.2 + s * .3, z - .4, A);
            tail(out, A, D, Math.min(z, 3.5), .6, darken(rgb, .5), .45f);
        }
    }

    /** Demon Grip: a dark tether and four claws closing round the target. */
    public static void demonGrip(FxTarget out, double[] hand, double[] foe, double size, double age, double duration,
                                 int rgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        float fade = fadeAfter(u, .8);
        if (fade <= .02f) return;
        basis(hand, foe);
        double reach = grow(age, 4);
        for (int k = 0; k < 3; k++) B[k] = hand[k] + (foe[k] - hand[k]) * reach;
        Trails.beam(hand[0], hand[1], hand[2], B[0], B[1], B[2], .18, Materials.argb(.5f * fade, darken(rgb, .4)), out.glow());
        if (reach < .98) return;
        double r = Math.max(.7, size) * (1.25 - .45 * grow(age - 3, 5)), squeeze = .03 * Math.sin(age * .9);
        FxMesh claw = Primitives.blade(1.5, .28, .08);
        for (int i = 0; i < 4; i++) {
            double a = i * TAU / 4 + .4;
            A[0] = foe[0] + Math.cos(a) * (r + squeeze);
            A[1] = foe[1] - 1.0;
            A[2] = foe[2] + Math.sin(a) * (r + squeeze);
            D[0] = -Math.cos(a) * .55;
            D[1] = 1;
            D[2] = -Math.sin(a) * .55;
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).roll(a).scale(1);
            cel(out, claw, Materials.DEMON, i % 2 == 0 ? rgb : darken(rgb, .3), light, fade);
        }
        POSE.origin(foe[0], foe[1] - .95, foe[2]).aim(0, 1, 0).scale(r);
        glow(Primitives.ring(1, .06, 24, 4), .5f * fade, lighten(rgb, .3), out);
    }

    /** Demon Blast: a dark orb bursting round the demon with black spikes thrown out. */
    public static void demonBlast(FxTarget out, Frame fr, double radius, boolean tell, double age, double duration,
                                  int rgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            fr.at(0, 1.0, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(.3 + .4 * u);
            glow(Primitives.sphere(1, 1), .55f, rgb, out);
            return;
        }
        float fade = fadeAfter(u, .45);
        if (fade <= .02f) return;
        double r = Math.max(1.5, radius) * grow(age, 3);
        fr.at(0, .9, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(r * .8);
        cel(out, Primitives.sphere(1, 2), Materials.GRAVITY, rgb, light, .45f * fade);
        FxMesh spike = Primitives.crystal(1, .22, 5);
        for (int i = 0; i < 12; i++) {
            double a = i * TAU / 12, tilt = (i % 3 - 1) * .45;
            fr.dir(Math.cos(a), tilt, Math.sin(a), D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.5, .5, r * (i % 2 == 0 ? 1.1 : .8));
            cel(out, spike, Materials.DEMON, darken(rgb, .3), light, fade);
        }
        fr.at(0, .08, 0, B);
        POSE.origin(B[0], B[1], B[2]).aim(0, 1, 0).scale(r);
        glow(Primitives.ring(1, .06, 32, 4), .6f * fade, lighten(rgb, .4), out);
    }

    /**
     * Poison Mist (Dec 12, Evan: "fix that", it was too faint at night): a ring of glowing green puffs that
     * roll outward round the caster, a bright core and a ground ring. Glow parts ignore world light, so the
     * mist reads in the dark.
     */
    public static void poisonMist(FxTarget out, Frame fr, double radius, boolean tell, double age, double duration,
                                  int rgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            fr.at(0, 1.0, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(.35 + .45 * u);
            glow(Primitives.sphere(1, 1), .7f, rgb, out);
            return;
        }
        float fade = fadeAfter(u, .55);
        if (fade <= .02f) return;
        double r = Math.max(1.5, radius) * grow(age, 4);
        FxMesh puff = Primitives.sphere(1, 1);
        for (int i = 0; i < 10; i++) {
            double a = i * TAU / 10 + age * .05, d = r * (.35 + .3 * (i % 3));
            fr.at(Math.cos(a) * d, .45 + .35 * (i % 2) + .1 * Math.sin(age * .3 + i), Math.sin(a) * d, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(.55 + .25 * (i % 3) + .15 * u);
            glow(puff, .42f * fade, lighten(rgb, .1 * (i % 3)), out);
        }
        fr.at(0, .9, 0, A);
        POSE.origin(A[0], A[1], A[2]).aim(0, 0, 1).scale(r * .45);
        glow(Primitives.sphere(1, 2), .3f * fade, lighten(rgb, .3), out);
        fr.at(0, .08, 0, B);
        POSE.origin(B[0], B[1], B[2]).aim(0, 1, 0).scale(r);
        glow(Primitives.ring(1, .08, 32, 4), .8f * fade, lighten(rgb, .45), out);
    }

    // ==== Beast Soul (full form) ====

    /** Beast Soul: Rampage: three claw rakes torn diagonally across the space in front. */
    public static void rampage(FxTarget out, Frame fr, boolean tell, double reach, double age, double duration,
                               int rgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            FxMesh nail = Primitives.crystal(1, .3, 4);
            for (int i = 0; i < 3; i++) {
                fr.at(.45 + (i - 1) * .12, .25 + .1 * u, -.1, A);
                POSE.origin(A[0], A[1], A[2]).aim(fr.u[0], fr.u[1], fr.u[2]).scale(.1, .1, .3 + .2 * u);
                cel(out, nail, Materials.BONE, 0xF2EAD8, light, 1f);
            }
            return;
        }
        float fade = fadeAfter(u, .5);
        if (fade <= .02f) return;
        double z = Math.max(1.5, Math.min(reach, 4)) * .7, sweep = grow(age, 3);
        FxMesh rake = Primitives.crescent(1.3, Math.PI * .35, .2, .05, 12);
        for (int i = 0; i < 3; i++) {
            fr.at((i - 1) * .4, (i - 1) * .1, z, A);
            fr.dir(-.4, -1, .15, D);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(Math.PI / 2 - .6).scale(sweep);
            cel(out, rake, Materials.BEAST_SOUL, i == 1 ? lighten(rgb, .2) : rgb, light, fade);
            glow(rake, .35f * fade, 0xFFE8C4, out);
        }
    }

    /** Beast Soul: Roar: shock rings rolling out on the ground and sound arcs thrown forward. */
    public static void roar(FxTarget out, Frame fr, double radius, boolean tell, double age, double duration, int rgb,
                            int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            fr.at(0, 1.6, .5, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.25 + .2 * u);
            glow(Primitives.ring(1, .08, 16, 4), .5f, rgb, out);
            return;
        }
        float fade = fadeAfter(u, .4);
        if (fade <= .02f) return;
        double r = Math.max(2, radius);
        FxMesh ring = Primitives.ring(1, .06, 32, 4);
        for (int i = 0; i < 3; i++) {
            double t = Math.clamp((age - i * 2.5) / Math.max(1, duration * .7), 0, 1);
            if (t <= 0) continue;
            fr.at(0, .1 + i * .05, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(r * t);
            glow(ring, .7f * (float) (1 - t) * fade, i == 0 ? lighten(rgb, .4) : rgb, out);
        }
        FxMesh arc = Primitives.crescent(1, Math.PI * .35, .14, .05, 12);
        for (int i = 0; i < 3; i++) {
            double t = Math.clamp((age - i * 2) / Math.max(1, duration * .6), 0, 1);
            if (t <= 0 || t >= 1) continue;
            fr.at(0, 1.5, .6 + t * r, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(Math.PI / 2).scale(.6 + t * 1.6);
            glow(arc, .75f * (float) (1 - t) * fade, lighten(rgb, .3), out);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.6 + t * 1.6);
            glow(arc, .6f * (float) (1 - t) * fade, rgb, out);
        }
    }

    /** Iron Hide: 5 iron plates circle the beast for 3 s, vanishing one by one as hits land. */
    public static void ironHide(FxTarget out, Frame fr, double radius, boolean tell, double age, double duration,
                                int rgb, int light) {
        ironHide(out, fr, radius, tell, age, duration, 0, rgb, light);
    }

    public static void ironHide(FxTarget out, Frame fr, double radius, boolean tell, double age, double duration,
                                int hits, int rgb, int light) {
        double u = Math.min(1, age / Math.max(1, duration));
        if (tell) {
            fr.at(0, .06, 0, A);
            POSE.origin(A[0], A[1], A[2]).aim(0, 1, 0).scale(1.1 - .3 * u);
            glow(Primitives.ring(1, .05, 24, 4), .55f, rgb, out);
            return;
        }
        float fade = fadeAfter(u, .88);
        if (fade <= .02f) return;
        double close = 1 - grow(age, 4), r = .85 + 1.2 * close, spin = age * .14;
        FxMesh plate = Primitives.slab(.55, .5, .08);
        int left = Math.max(0, 5 - hits);
        for (int i = 0; i < 5; i++) {
            if (i >= left) continue;
            double a = i * TAU / 5 + spin + close * 1.2, y = .65 + (i % 2) * .45;
            fr.at(Math.cos(a) * r, y, Math.sin(a) * r, A);
            fr.dir(Math.cos(a), 0, Math.sin(a), D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(1);
            cel(out, plate, Materials.IRON, i % 2 == 0 ? rgb : lighten(rgb, .25), light, fade);
        }
        fr.at(0, .08, 0, B);
        POSE.origin(B[0], B[1], B[2]).aim(0, 1, 0).scale(Math.max(1.2, radius) * (.6 + .4 * grow(age, 3)));
        glow(Primitives.ring(1, .07, 28, 4), .55f * fade, lighten(rgb, .4), out);
    }

    /** Beast Soul: Charge: two great horns leading a rush, dust tearing up behind on the floor. */
    public static void charge(FxTarget out, Frame fr, boolean tell, double reach, double width, double age,
                              double duration, int rgb, int light) {
        double len = Math.max(2, reach);
        if (tell) {
            for (int side = -1; side <= 1; side += 2) {
                fr.at(side * width * .8, -.85, 0, A);
                fr.at(side * width * .8, -.85, len, B);
                Trails.beam(A[0], A[1], A[2], B[0], B[1], B[2], .07, Materials.argb(.45f, rgb), out.glow());
            }
            return;
        }
        double u = Math.min(1, age / Math.max(1, duration));
        float fade = fadeAfter(u, .6);
        if (fade <= .02f) return;
        double z = len * grow(age, 4);
        FxMesh horn = Primitives.crystal(1, .2, 5);
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .32, .35, z - .4, A);
            fr.dir(side * .55, .45, 1, D);
            POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.9, .9, 1.1);
            cel(out, horn, Materials.BONE, 0xF2EAD8, light, fade);
            fr.at(side * width * .7, -.8, z - .6, C);
            fr.dir(0, 0, 1, D);
            tail(out, C, D, Math.min(z, len * .9), .5, darken(rgb, .1), .55f * fade);
        }
        fr.at(0, 0, z, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(width * (.8 + .5 * u));
        glow(Primitives.ring(1, .07, 20, 4), .6f * fade, lighten(rgb, .4), out);
    }
}
