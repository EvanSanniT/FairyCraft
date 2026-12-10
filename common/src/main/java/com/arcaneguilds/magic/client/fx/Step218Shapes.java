package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/**
 * Step 2.18 (Evan, Dec 10 05:44 UTC): Animal Soul: Bird flies on its own feathered bird wings, not Satan Soul's bat
 * wings. Two wings of layered feathers (long flight feathers at the tip, short coverts near the shoulder) on a
 * light arm bone, and a fan of tail feathers. Folded and slowly breathing on the ground; spread wide and beating
 * while flying. Cel bodies with ink outlines, no allocation per frame.
 */
public final class Step218Shapes {
    private Step218Shapes() {}

    /** Cream feathers with warm brown shading. */
    public static final Materials.Material FEATHER = new Materials.Material(
            "feather", Materials.Tile.FUR, 0xF7F1E3, 0x9A7B5A, 0xFFFFFF, 1f, .02f);
    private static final int TIP_LIT = 0xC9A27A, BONE_LIT = 0xE8DDC8;

    private static final FxPose POSE = new FxPose();
    private static final double[] ROOT = new double[3], ELBOW = new double[3], TIP = new double[3],
            BASE = new double[3], END = new double[3], DIR = new double[3];
    private static final int FEATHERS = 8, TAIL_FEATHERS = 5;

    /**
     * Frame origin at the feet, forward = body facing. {@code flying}: wings spread and beat hard; otherwise they
     * rest half folded along the back.
     */
    public static void birdWings(FxTarget out, Frame fr, double age, boolean flying, int light) {
        double flap = flying ? .55 * Math.sin(age * .6) : .08 * Math.sin(age * .12);
        double open = flying ? 1 : .35;
        FxMesh blade = Primitives.slab(1, 1, 1);
        for (int side = -1; side <= 1; side += 2) {
            fr.at(side * .18, 1.38, -.18, ROOT);
            fr.at(side * (.25 + .45 * open), 1.5 + flap * .6, -.3 - .1 * (1 - open), ELBOW);
            fr.at(side * (.3 + 1.05 * open), 1.42 + flap * 1.2 - .35 * (1 - open), -.42 - .25 * (1 - open), TIP);
            bone(out, ROOT, ELBOW, light);
            bone(out, ELBOW, TIP, light);
            for (int i = 0; i < FEATHERS; i++) {
                double t = (i + .5) / FEATHERS;
                // Base point along the arm (root -> elbow -> tip).
                double u = t * 2;
                for (int k = 0; k < 3; k++)
                    BASE[k] = u < 1 ? ROOT[k] + (ELBOW[k] - ROOT[k]) * u : ELBOW[k] + (TIP[k] - ELBOW[k]) * (u - 1);
                // Feathers hang down and back, the outer ones longer and swept further out.
                double len = .32 + .42 * t * open + .1 * (1 - open);
                double outward = side * (.15 + .55 * t) * open, down = -(1 - .45 * t * open), back = -.45 - .25 * t;
                fr.dir(outward, down + flap * .25 * t, back, DIR);
                normalise(DIR);
                for (int k = 0; k < 3; k++) END[k] = BASE[k] + DIR[k] * len;
                POSE.origin((BASE[0] + END[0]) / 2, (BASE[1] + END[1]) / 2, (BASE[2] + END[2]) / 2)
                        .aim(DIR[0], DIR[1], DIR[2]).scale(.16 - .03 * t, .028, len);
                int lit = t > .7 ? TIP_LIT : FEATHER.lit();
                cel(out, blade, lit, light);
            }
        }
        // Tail fan.
        for (int i = 0; i < TAIL_FEATHERS; i++) {
            double s = (i - (TAIL_FEATHERS - 1) / 2.0) / ((TAIL_FEATHERS - 1) / 2.0);
            double sway = .05 * Math.sin(age * .2 + i);
            fr.at(s * .06, .92, -.2, BASE);
            fr.dir(s * .35 + sway, -.35, -1, DIR);
            normalise(DIR);
            double len = .42 - .08 * Math.abs(s);
            for (int k = 0; k < 3; k++) END[k] = BASE[k] + DIR[k] * len;
            POSE.origin((BASE[0] + END[0]) / 2, (BASE[1] + END[1]) / 2, (BASE[2] + END[2]) / 2)
                    .aim(DIR[0], DIR[1], DIR[2]).scale(.11, .025, len);
            cel(out, blade, Math.abs(s) > .6 ? TIP_LIT : FEATHER.lit(), light);
        }
    }

    private static void bone(FxTarget out, double[] a, double[] b, int light) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4) return;
        POSE.origin((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2).aim(dx, dy, dz).scale(.07, .07, len);
        cel(out, Primitives.slab(1, 1, 1), BONE_LIT, light);
    }

    private static void cel(FxTarget out, FxMesh mesh, int lit, int light) {
        MeshFx.body(mesh, POSE, FEATHER.tile(), Materials.argb(1f, lit), Materials.argb(1f, FEATHER.shade()), light,
                out.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(FEATHER.outline(), POSE), Materials.INK, out.ink());
    }

    private static void normalise(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (l < 1e-9) return;
        for (int k = 0; k < 3; k++) v[k] /= l;
    }
}
