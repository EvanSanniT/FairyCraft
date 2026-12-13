package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.MoveShapes.Frame;

/** Body overlays and held auras for the H slot. All shapes are original procedural meshes. */
public final class Step37Shapes {
    private Step37Shapes() {}

    private static final double TAU = Math.PI * 2;
    private static final FxPose POSE = new FxPose();
    private static final double[] A = new double[3], B = new double[3], DIR = new double[3];
    private static final FxMesh PLATE = Primitives.prism(5, 1), FLARE = Primitives.lance(1, .36, 6, .15),
            ORB = Primitives.sphere(1, 1), RING = Primitives.ring(1, .07, 26, 4),
            ARC = Primitives.crescent(.8, 1.12, .32, .18, 8);
    private static final int INK = 0x130D1A, ICE = 0x9FE8FF;
    // The same hooked marks used by the Mirror Demon. Segments run over face, chest and shoulder.
    private static final double[][] MARKS = {
            {-.24, 1.90, .242, -.12, 1.80, .262, .018}, {-.12, 1.80, .262, -.16, 1.66, .262, .018},
            {-.24, 1.72, .242, -.10, 1.60, .262, .016},
            {-.14, 1.50, .135, -.06, 1.28, .135, .024}, {-.06, 1.28, .135, .10, 1.12, .135, .022},
            {-.06, 1.28, .135, -.18, 1.04, .135, .022}, {.10, 1.12, .135, .06, .90, .135, .018},
            {-.26, 1.46, .115, -.42, 1.40, .06, .02}, {-.42, 1.40, .06, -.46, 1.22, .10, .018}
    };

    public static void draw(FxCanvas c, Frame frame, float[] limbs, String preset, String school,
                            double age, int tint, boolean low) {
        switch (preset) {
            case "arcaneguilds:dragon_force" -> {
                scales(c, frame, limbs, tint);
                aura(c, frame, age, tint, low ? 5 : 10, FLARE, false, 1);
                rings(c, frame, age, tint, 2);
            }
            case "arcaneguilds:white_drive" -> {
                drive(c, frame, age, tint, low ? 3 : 7, false);
                rings(c, frame, age, tint, 1);
            }
            case "arcaneguilds:shadow_drive" -> {
                drive(c, frame, age, tint, low ? 4 : 8, true);
                rings(c, frame, age, tint, 1);
            }
            case "arcaneguilds:demonization" -> {
                devilMarks(c, frame, limbs, 1, age);
                aura(c, frame, age, tint, low ? 3 : 7, FLARE, true, .65);
                rings(c, frame, age, tint, 1);
            }
            case "arcaneguilds:god_slayer_state" -> {
                FxMesh shape = school.endsWith("sky_god_slayer") ? ARC : FLARE;
                aura(c, frame, age, tint, low ? 5 : 10, shape, true, .95);
                rings(c, frame, age, tint, 2);
            }
            default -> aura(c, frame, age, tint, low ? 3 : 6, FLARE, false, .65);
        }
    }

    private static void scales(FxCanvas c, Frame frame, float[] limbs, int tint) {
        for (int side = -1; side <= 1; side += 2) {
            int arm = side < 0 ? MoveShapes.LEFT_ARM : MoveShapes.RIGHT_ARM;
            MoveShapes.limbPoint(limbs, arm, 0, 1, -2.8, A);
            MoveShapes.limbPoint(limbs, arm, 0, 9, -2.8, B);
            for (int n = 0; n < 5; n++) {
                double t = n / 5.0;
                frame.at(A[0] + (B[0] - A[0]) * t + side * (.02 + .02 * (n % 2)),
                        A[1] + (B[1] - A[1]) * t, A[2] + (B[2] - A[2]) * t, DIR);
                POSE.origin(DIR[0], DIR[1], DIR[2]).axes(frame.r, frame.u, frame.f)
                        .roll(side * .23).scale(.112, .12, .046);
                solid(c, PLATE, Materials.IRON, tint, .95f);
                glow(c, PLATE, tint, .23f);
            }
            for (int n = 0; n < 3; n++) {
                limb(frame, limbs, MoveShapes.HEAD, side * (2.9 + .27 * n), -5.3 + n * 1.35, -4.7, A);
                POSE.origin(A[0], A[1], A[2]).axes(frame.r, frame.u, frame.f).roll(side * .3).scale(.068, .077, .031);
                solid(c, PLATE, Materials.IRON, tint, 1f);
                glow(c, PLATE, tint, .34f);
            }
        }
    }

    /** Reused by TeacherFx for round two. Player cheek marks use the captured head transform. */
    public static void devilMarks(FxCanvas c, Frame frame, float[] limbs, double scale, double age) {
        float pulse = (float) (.62 + .17 * Math.sin(age * .16));
        for (int i = 0; i < MARKS.length; i++) {
            double[] k = MARKS[i];
            if (limbs != null && i < 3) {
                limb(frame, limbs, -16 * k[0], -16 * (k[1] - 1.48), -4.85, A);
                limb(frame, limbs, -16 * k[3], -16 * (k[4] - 1.48), -4.85, B);
            } else {
                double forward = limbs == null ? 0 : .04;
                frame.at(k[0], k[1], k[2] + forward, A);
                frame.at(k[3], k[4], k[5] + forward, B);
            }
            double dx = B[0] - A[0], dy = B[1] - A[1], dz = B[2] - A[2];
            double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double thick = k[6] * scale;
            POSE.origin((A[0] + B[0]) / 2, (A[1] + B[1]) / 2, (A[2] + B[2]) / 2)
                    .aim(dx, dy, dz).scale(thick, thick, length * 1.08);
            darkEdge(c, PLATE, ICE, pulse, (float) thick * .35f);
        }
    }

    private static void limb(Frame frame, float[] limbs, int part, double x, double y, double z, double[] result) {
        MoveShapes.limbPoint(limbs, part, x, y, z, result);
        frame.at(result[0], result[1], result[2], result);
    }

    private static void limb(Frame frame, float[] limbs, double x, double y, double z, double[] result) {
        limb(frame, limbs, MoveShapes.HEAD, x, y, z, result);
    }

    private static void aura(FxCanvas c, Frame f, double age, int tint, int n, FxMesh body, boolean dark, double strength) {
        for (int i = 0; i < n; i++) {
            double angle = TAU * i / n + age * .06;
            double breath = .5 + .5 * Math.sin(age * .15 + i * 2.1);
            double radius = .62 + .12 * breath;
            f.at(Math.cos(angle) * radius, .28 + i % 3 * .31, Math.sin(angle) * radius, A);
            f.dir(Math.cos(angle) * .23, 1, Math.sin(angle) * .23, DIR);
            POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(angle);
            POSE.scale(.33, .33, strength * (.72 + breath * .43));
            if (dark) darkEdge(c, body, tint, .86f, .025f);
            else {
                solid(c, body, Materials.RUNE, tint, .67f);
                glow(c, body, tint, .32f);
            }
        }
    }

    private static void rings(FxCanvas c, Frame f, double age, int tint, int count) {
        for (int i = 0; i < count; i++) {
            f.at(0, .12 + i * .36, 0, A);
            f.dir(0, 1, 0, DIR);
            POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(age * .12)
                    .scale(.67 + .13 * i + .035 * Math.sin(age * .18));
            glow(c, RING, tint, .69f - .17f * i);
        }
    }

    private static void drive(FxCanvas c, Frame f, double age, int tint, int count, boolean shadow) {
        for (int i = 0; i < count; i++) {
            double phase = (age / 16 + i * .21) % 1, side = i % 2 == 0 ? -1 : 1;
            f.at(side * (.2 + .42 * phase), .45 + i % 3 * .32 + phase * .28, -.25 - phase * .92, A);
            f.dir(side * .28, .15, -1, DIR);
            POSE.origin(A[0], A[1], A[2]).aim(DIR[0], DIR[1], DIR[2]).roll(age * .045 + i * .53)
                    .scale(.4 - .16 * phase, .3, shadow ? .5 : .83);
            if (shadow) {
                solid(c, ORB, Materials.DEMON, INK, (float) (.88 - .43 * phase));
                MeshFx.outline(ORB, POSE, MeshFx.outlineWidth(.009f, POSE),
                        Materials.argb((float) (.54 * (1 - phase * .65)), tint), c.ink());
            } else glow(c, FLARE, tint, (float) (.84 * (1 - phase * .62)));
        }
    }

    private static void darkEdge(FxCanvas c, FxMesh mesh, int edge, float alpha, float width) {
        MeshFx.body(mesh, POSE, Materials.DEMON.tile(), Materials.argb(1, INK), Materials.argb(1, 0x09070C),
                c.light(), c.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(width, POSE), Materials.argb(alpha, edge), c.ink());
    }

    private static void solid(FxCanvas c, FxMesh mesh, Materials.Material material, int rgb, float alpha) {
        MeshFx.body(mesh, POSE, material.tile(), Materials.argb(alpha, rgb), Materials.argb(alpha, Materials.darken(rgb, .54f)),
                c.light(), alpha > .97f ? c.solid() : c.translucent());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(.025f, POSE), Materials.INK, c.ink());
    }

    private static void glow(FxCanvas c, FxMesh mesh, int rgb, float alpha) {
        MeshFx.glow(mesh, POSE, Materials.argb(alpha, rgb), c.glow());
    }
}
