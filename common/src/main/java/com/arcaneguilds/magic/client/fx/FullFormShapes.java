package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Full transformations look like a whole new body, not the partial form (Evan, Dec 11: "partial and full should be
 * noticeably different"). Drawn in the torso frame the form layer captures: origin at the feet, +Y up, +Z the way
 * the body faces, units in blocks. {@code limbs} is the captured model pose (for the head), or null for a frame with
 * no model, which puts the head in its rest place.
 * <ul>
 *   <li>Satan Soul (full body): wings half again as big, spiked shoulder plates, a chest plate with a glowing rune,
 *       scale plates hanging from the waist, glowing eyes and dark flames licking up round the body;</li>
 *   <li>Animal Soul: Harpy: great feathered wings, a feather mantle over the shoulders, feathered legs, a long tail
 *       of plumes, a crest on the head and taloned, feathered forearms.</li>
 * </ul>
 */
public final class FullFormShapes {
    private FullFormShapes() {}

    private static final FxPose POSE = new FxPose();
    private static final Frame BIG = new Frame();
    private static final double[] A = new double[3], B = new double[3], C = new double[3], R = new double[3],
            U = new double[3], F = new double[3], X = new double[3], Y = new double[3], SD = new double[3];
    private static final double TAU = Math.PI * 2;
    private static final FxMesh SLAB = Primitives.slab(1, 1, 1), SPIKE = Primitives.crystal(1, .45, 4),
            FLAME = Primitives.lance(1, .3, 6, .2), BALL = Primitives.sphere(1, 1);
    private static final int DEMON_DARK = 0x2A0B3E, DEMON_PLATE = 0x4A1766, RUNE_GLOW = 0xFF7BE6, EYE = 0xFFD2FF,
            CLAW = 0xE8DCCB, FEATHER_TIP = 0xC9A27A, FEATHER_PALE = 0xF4EBDD, TALON = 0x3B2E26, CREST = 0xD9653B;

    /** {@code fr} scaled by {@code s} about the local point (px, py, pz), so a part grows round its own root. */
    private static Frame scaled(Frame fr, double s, double px, double py, double pz) {
        for (int k = 0; k < 3; k++) {
            R[k] = fr.r[k] * s;
            U[k] = fr.u[k] * s;
            F[k] = fr.f[k] * s;
        }
        fr.at(px * (1 - s), py * (1 - s), pz * (1 - s), A);
        return BIG.set(A[0], A[1], A[2], R, U, F);
    }

    private static void cel(FxTarget out, FxMesh mesh, Materials.Material mat, int lit, int light, float alpha) {
        boolean clear = alpha < .999f;
        MeshFx.body(mesh, POSE, mat.tile(), Materials.argb(alpha, lit), Materials.argb(alpha, Materials.darken(lit, .55f)),
                light, clear ? out.translucent() : out.solid());
        if (alpha > .5f) MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    private static void glow(FxMesh mesh, float alpha, int rgb, FxTarget out) {
        if (alpha > .01f) MeshFx.glow(mesh, POSE, Materials.argb(Math.min(1f, alpha), rgb), out.glow());
    }

    /** A plate centred at local (x, y, z) facing local dir (dx, dy, dz), size (w, h, d). */
    private static void plate(FxTarget out, Frame fr, double x, double y, double z, double dx, double dy, double dz,
                              double w, double h, double d, Materials.Material mat, int lit, int light) {
        fr.at(x, y, z, A);
        fr.dir(dx, dy, dz, B);
        POSE.origin(A[0], A[1], A[2]).aim(B[0], B[1], B[2]).scale(w, h, d);
        cel(out, SLAB, mat, lit, light, 1f);
    }

    /** A feather from local (x, y, z) along local dir (dx, dy, dz). */
    private static void feather(FxTarget out, Frame fr, double x, double y, double z, double dx, double dy, double dz,
                                double len, double width, int lit, int light) {
        fr.at(x, y, z, A);
        fr.dir(dx, dy, dz, B);
        double l = Math.sqrt(B[0] * B[0] + B[1] * B[1] + B[2] * B[2]);
        if (l < 1e-6) return;
        for (int k = 0; k < 3; k++) B[k] /= l;
        POSE.origin(A[0] + B[0] * len / 2, A[1] + B[1] * len / 2, A[2] + B[2] * len / 2).aim(B[0], B[1], B[2])
                .scale(width, .026, len);
        cel(out, SLAB, Step218Shapes.FEATHER, lit, light, 1f);
    }

    private static double[] head(Frame fr, float[] limbs, double mx, double my, double mz, double rx, double ry,
                                 double rz, double[] out) {
        return limbs != null ? MoveShapes.hornPoint(fr, limbs, mx, my, mz, out) : fr.at(rx, ry, rz, out);
    }

    // ---- Satan Soul, full body ----

    public static void satanSoulFull(FxTarget out, Frame fr, float[] limbs, double age, boolean flying, int light) {
        Materials.Material demon = Materials.DEMON;
        // Wings, tail and aura half again as big, grown round the shoulder blades.
        MoveShapes.demonBody(out, scaled(fr, 1.55, 0, 1.38, -.2), age, flying, light);
        MoveShapes.demonHorns(out, fr, limbs, light);
        // A second, greater pair of horns sweeping back from the crown, like a full demon's.
        for (int side = -1; side <= 1; side += 2) {
            double[] h0 = head(fr, limbs, -side * 3.4, -7.4, 1.4, side * .2, 1.84, -.06, A);
            double[] h1 = head(fr, limbs, -side * 6.0, -9.6, 4.6, side * .36, 1.98, -.26, B);
            double[] h2 = head(fr, limbs, -side * 6.4, -13.2, 8.4, side * .38, 2.2, -.48, C);
            MoveShapes.rod(out, h0, h1, .07, .05, Materials.DEMON, DEMON_DARK, light, false);
            MoveShapes.rod(out, h1, h2, .05, .006, Materials.DEMON, CLAW, light, false);
        }
        // Spiked shoulder plates.
        for (int side = -1; side <= 1; side += 2) {
            plate(out, fr, side * .31, 1.42, 0, side * .5, 1, 0, .24, .26, .07, demon, DEMON_PLATE, light);
            plate(out, fr, side * .36, 1.33, 0, side * 1, .25, 0, .2, .22, .06, demon, DEMON_DARK, light);
            for (int s = 0; s < 3; s++) {
                fr.at(side * (.27 + s * .06), 1.5, -.06 + s * .06, A);
                fr.dir(side * (.5 + s * .2), 1, -.1, B);
                POSE.origin(A[0], A[1], A[2]).aim(B[0], B[1], B[2]).scale(.05, .05, .2 - s * .03);
                cel(out, SPIKE, Materials.BONE, CLAW, light, 1f);
            }
            // Scale plates down the flank.
            for (int s = 0; s < 3; s++)
                plate(out, fr, side * .24, 1.2 - s * .16, .02, side * 1, 0, .25, .14, .14, .04, demon,
                        s % 2 == 0 ? DEMON_PLATE : DEMON_DARK, light);
        }
        // Chest plate and its rune.
        plate(out, fr, 0, 1.15, .15, 0, 0, 1, .36, .3, .04, demon, DEMON_DARK, light);
        double pulse = .55 + .35 * Math.sin(age * .2);
        fr.at(0, 1.18, .18, A);
        POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).roll(Math.PI / 4).scale(.08, .08, .02);
        glow(SLAB, (float) pulse, RUNE_GLOW, out);
        // Scale plates hanging from the waist, front, sides and back.
        for (int i = 0; i < 6; i++) {
            double a = (i + .5) / 6 * TAU;
            double sx = Math.sin(a), sz = Math.cos(a);
            plate(out, fr, sx * .22, .66, sz * .15, sx, -.35, sz, .16, .26, .035, demon,
                    i % 2 == 0 ? DEMON_PLATE : DEMON_DARK, light);
        }
        // Glowing eyes.
        for (int side = -1; side <= 1; side += 2) {
            head(fr, limbs, -side * 1.8, -4.4, -4.3, side * .1, 1.62, .14, A);
            POSE.origin(A[0], A[1], A[2]).aim(fr.f[0], fr.f[1], fr.f[2]).scale(.05, .025, .02);
            glow(SLAB, .9f, EYE, out);
        }
        // Dark flames licking up round the body.
        for (int i = 0; i < 14; i++) {
            double k = (age * .04 + i / 14.0) % 1;
            double a = i * 2.4 + age * .03;
            double r = .38 + .06 * Math.sin(age * .3 + i);
            fr.at(Math.sin(a) * r, .1 + k * 1.6, Math.cos(a) * r * .7, A);
            fr.dir(-Math.sin(a) * .15, 1, -Math.cos(a) * .1, B);
            double len = .5 + .3 * Math.sin(i * 1.7 + age * .2);
            float alpha = (float) Math.min(1, Math.sin(k * Math.PI) * 1.6);
            POSE.origin(A[0], A[1], A[2]).aim(B[0], B[1], B[2]).scale(len * .32, len * .32, len);
            cel(out, FLAME, Materials.DEMON, i % 2 == 0 ? 0x7A2FC4 : 0x3E1158, light, alpha);
            glow(FLAME, alpha * .3f, 0xC77BFF, out);
        }
    }

    // ---- Animal Soul: Harpy ----

    public static void harpy(FxTarget out, Frame fr, float[] limbs, double age, boolean flying, int light) {
        // Great wings: the bird wings, 60% bigger round the shoulder blades.
        Step218Shapes.birdWings(out, scaled(fr, 1.6, 0, 1.38, -.18), age, flying, light);
        int lit = Step218Shapes.FEATHER.lit();
        // A mantle of feathers over the shoulders and chest, two layers.
        for (int layer = 0; layer < 2; layer++)
            for (int i = 0; i < 12; i++) {
                double a = (i + .5 * layer) / 12 * TAU;
                double sx = Math.sin(a), sz = Math.cos(a);
                double y = 1.5 - layer * .14;
                feather(out, fr, sx * (.2 + layer * .04), y, sz * (.12 + layer * .03), sx * .45, -1, sz * .45,
                        .3 + layer * .06, .1, layer == 0 ? FEATHER_PALE : i % 3 == 0 ? FEATHER_TIP : lit, light);
            }
        // Feathered legs: a skirt of long feathers from the hips.
        for (int i = 0; i < 12; i++) {
            double a = (i + .5) / 12 * TAU;
            double sx = Math.sin(a), sz = Math.cos(a);
            double sway = .05 * Math.sin(age * .15 + i);
            feather(out, fr, sx * .2, .78, sz * .13, sx * .3 + sway, -1, sz * .3, .48, .11,
                    i % 2 == 0 ? lit : FEATHER_TIP, light);
        }
        // A long tail of plumes, swaying.
        for (int i = 0; i < 7; i++) {
            double s = (i - 3) / 3.0, sway = .08 * Math.sin(age * .18 + i);
            feather(out, fr, s * .07, .86, -.14, s * .4 + sway, -.5, -1, .85 - .2 * Math.abs(s), .12,
                    Math.abs(s) > .6 ? FEATHER_TIP : FEATHER_PALE, light);
        }
        // A crest on the head, swept back.
        for (int i = 0; i < 3; i++) {
            double s = i - 1;
            head(fr, limbs, -s * 1.2, -8.2, .5, s * .06, 1.86, -.02, C);
            fr.dir(s * .2, .9 - Math.abs(s) * .2, -1, B);
            double l = Math.sqrt(B[0] * B[0] + B[1] * B[1] + B[2] * B[2]);
            double len = .34 - .08 * Math.abs(s);
            for (int k = 0; k < 3; k++) B[k] /= l;
            POSE.origin(C[0] + B[0] * len / 2, C[1] + B[1] * len / 2, C[2] + B[2] * len / 2).aim(B[0], B[1], B[2])
                    .scale(.07, .026, len);
            cel(out, SLAB, Step218Shapes.FEATHER, i == 1 ? CREST : FEATHER_TIP, light, 1f);
        }
    }

    /** The Harpy's forearm: feathers along it and three hooked talons at the hand. */
    public static void harpyArm(FxTarget out, double[] elbow, double[] fist, double[] up, double age, int light) {
        for (int k = 0; k < 3; k++) SD[k] = fist[k] - elbow[k];
        double len = Math.sqrt(SD[0] * SD[0] + SD[1] * SD[1] + SD[2] * SD[2]);
        if (len < 1e-3) return;
        for (int k = 0; k < 3; k++) SD[k] /= len;
        X[0] = up[1] * SD[2] - up[2] * SD[1];
        X[1] = up[2] * SD[0] - up[0] * SD[2];
        X[2] = up[0] * SD[1] - up[1] * SD[0];
        double xl = Math.sqrt(X[0] * X[0] + X[1] * X[1] + X[2] * X[2]);
        if (xl < 1e-6) return;
        for (int k = 0; k < 3; k++) X[k] /= xl;
        Y[0] = SD[1] * X[2] - SD[2] * X[1];
        Y[1] = SD[2] * X[0] - SD[0] * X[2];
        Y[2] = SD[0] * X[1] - SD[1] * X[0];
        // Feathers trailing back off the forearm.
        for (int i = 0; i < 4; i++) {
            double t = .15 + i * .2;
            for (int k = 0; k < 3; k++) {
                A[k] = elbow[k] + SD[k] * len * t + Y[k] * .08;
                B[k] = -SD[k] * .5 + Y[k] * .6 - X[k] * .2;
            }
            double bl = Math.sqrt(B[0] * B[0] + B[1] * B[1] + B[2] * B[2]);
            double fl = .3 + i * .03;
            for (int k = 0; k < 3; k++) B[k] /= bl;
            POSE.origin(A[0] + B[0] * fl / 2, A[1] + B[1] * fl / 2, A[2] + B[2] * fl / 2).aim(B[0], B[1], B[2])
                    .scale(.1, .026, fl);
            cel(out, SLAB, Step218Shapes.FEATHER, i % 2 == 0 ? Step218Shapes.FEATHER.lit() : FEATHER_TIP, light, 1f);
        }
        // Talons: three hooked claws past the knuckles.
        for (int i = -1; i <= 1; i++) {
            for (int k = 0; k < 3; k++) A[k] = fist[k] + X[k] * i * .07 + SD[k] * .06;
            POSE.origin(A[0], A[1], A[2]).aim(SD[0] - Y[0] * .35, SD[1] - Y[1] * .35, SD[2] - Y[2] * .35)
                    .scale(.045, .045, .2 + (i == 0 ? .04 : 0));
            cel(out, SPIKE, Materials.BONE, TALON, light, 1f);
        }
    }
}
